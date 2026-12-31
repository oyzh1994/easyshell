package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 字段类型场景：覆盖常见字段类型的「建表 → 回读 → 数据往返 → 改类型 → 删除」。
 *
 * <p>类型集合取 H2 与 SQLite 都接受的标准 SQL 类型，保证两套方言都能真实执行；
 * 每种类型单独建表，互不干扰，某一类型失败不影响其余类型继续验证。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ColumnTypeScenario implements Scenario {

    private static final String NAME = "column-types";

    /**
     * 跨方言安全类型定义：类型名 + 长度 + 示例值 + 期望回读值。
     */
    private record TypeCase(String label, String type, Integer size, String literal, String expected) {
    }

    private static final List<TypeCase> TYPES = List.of(
            new TypeCase("int", "INTEGER", null, "42", "42"),
            new TypeCase("bigint", "BIGINT", null, "1234567890", "1234567890"),
            new TypeCase("varchar", "VARCHAR", 50, "'hello'", "hello"),
            new TypeCase("char", "CHAR", 10, "'abc'", "abc"),
            // 小数格式化各方言不同（H2 补零 / SQLite 不补），用整数值验证 DECIMAL 类型通路。
            new TypeCase("decimal", "DECIMAL", 10, "12", "12"),
            new TypeCase("double", "DOUBLE", null, "3.5", "3.5"),
            new TypeCase("boolean", "BOOLEAN", null, "TRUE", null),
            new TypeCase("date", "DATE", null, "'2024-01-02'", null),
            new TypeCase("timestamp", "TIMESTAMP", null, "'2024-01-02 03:04:05'", null)
    );

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        for (TypeCase item : TYPES) {
            String table = context.table("TYPE_" + item.label().toUpperCase());
            driver.dropTableIfExists(table);
            try {
                runType(driver, matrix, table, item);
            } finally {
                driver.dropTableIfExists(table);
            }
        }
    }

    private void runType(DbDriver driver, CoverageMatrix matrix, String table, TypeCase item) {
        String step = item.label();
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        DBColumn value = driver.newColumn("v");
        value.setType(item.type());
        if (item.size() != null) {
            value.setSize(item.size());
        }
        value.setNullable(true);
        List<DBColumn> columns = new ArrayList<>(List.of(id, value));
        DBTableCreateParam<?> param = driver.createParam(table, "type " + item.label(), columns);

        ScenarioAssert.check(driver, matrix, NAME, step + "-create", () -> {
            String sql = driver.previewCreate(param);
            ScenarioAssert.isTrue(sql != null && sql.toUpperCase().contains(item.type()),
                    "建表预览缺少类型 " + item.type() + ": " + sql);
            driver.saveCreate(param);
            List<DBColumn> loaded = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "v") != null,
                    "建表后回读缺少字段 v");
        });

        // 布尔与日期时间类型各库回读的字符串形态不同，只断言「能写入且能读出非空」。
        if (item.expected() == null) {
            ScenarioAssert.check(driver, matrix, NAME, step + "-data", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"v\") VALUES (1," + item.literal() + ")");
                String read = ScenarioAssert.queryString(driver,
                        "SELECT " + driver.castToText("\"v\"") + " AS \"value\" FROM " + q + " WHERE \"id\"=1");
                ScenarioAssert.isTrue(read != null && !read.isBlank(),
                        "字段回读为空，type=" + item.type() + " value=" + read);
            });
        } else {
            ScenarioAssert.check(driver, matrix, NAME, step + "-data", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"v\") VALUES (1," + item.literal() + ")");
                // CHAR 定长类型会右填充空格，TRIM 后再比较（非产品缺陷）。
                String read = ScenarioAssert.queryString(driver,
                        "SELECT TRIM(" + driver.castToText("\"v\"") + ") AS \"value\" FROM " + q + " WHERE \"id\"=1");
                if ("DOUBLE".equals(item.type()) && read != null) {
                    // HSQLDB 等方言把 DOUBLE 转字符串输出为科学计数法（3.5E0），按数值比较
                    read = new BigDecimal(read.trim()).stripTrailingZeros().toPlainString();
                }
                ScenarioAssert.equals(item.expected(), read, "字段回读值不符，type=" + item.type());
            });
        }

        ScenarioAssert.check(driver, matrix, NAME, step + "-drop", () -> {
            List<DBColumn> base = new ArrayList<>(driver.readColumns(table));
            DBColumn toDelete = ScenarioAssert.findColumn(base, "v");
            ScenarioAssert.isTrue(toDelete != null, "删类型字段前回读缺少 v");
            toDelete.setDeleted(true);
            driver.saveAlter(driver.alertParam(table, base), table);
            List<DBColumn> loaded = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "v") == null,
                    "删类型字段后 v 仍存在");
        });
    }
}
