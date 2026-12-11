package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * 生成列/虚拟列场景：覆盖 UI 表设计页建表时定义生成列、生成值落库、
 * 修改表达式以及生成列与普通列互相切换。
 *
 * <p>表达式按方言由适配器提供：H2 使用 UPPER/LOWER，SQLite 使用字符串拼接。
 * 不支持生成列修改的方言仍验证建表与生成值，修改步骤显式记 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class GeneratedColumnScenario implements Scenario {

    private static final String NAME = "generated-column";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        if (!driver.supportsGeneratedColumn()) {
            ScenarioAssert.skip(driver, matrix, NAME, "capability",
                    driver.id() + " 不支持生成列");
            return;
        }
        String table = context.table("GENERATED");
        driver.dropTableIfExists(table);
        try {
            String firstExpression = this.expression(driver, 0);
            String secondExpression = this.expression(driver, 1);

            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setNullable(false);
            DBColumn source = driver.newColumn("source");
            source.setType("VARCHAR");
            source.setSize(80);
            source.setNullable(true);
            DBColumn calculated = driver.newColumn("calculated");
            calculated.setType("VARCHAR");
            calculated.setSize(160);
            calculated.setNullable(true);
            driver.configureGenerated(calculated, firstExpression, "VIRTUAL");

            List<DBColumn> columns = new ArrayList<>(List.of(id, source, calculated));
            var createParam = driver.createParam(table, null, columns);
            ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
                String sql = driver.previewCreate(createParam);
                ScenarioAssert.isTrue(sql.toUpperCase().contains("GENERATED ALWAYS AS"),
                        "建表 SQL 未包含生成列定义: " + sql);
            });
            driver.saveCreate(createParam);

            this.assertGeneratedValue(driver, matrix, table, "create-value", 1,
                    "alpha", this.expected(driver, 0, "alpha"));

            if (driver.supportsGeneratedReadback()) {
                ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
                    DBColumn loaded = ScenarioAssert.findColumn(driver.readColumns(table), "calculated");
                    ScenarioAssert.isTrue(loaded != null && loaded.isGenerated(),
                            "回读未标记生成列");
                    ScenarioAssert.isTrue(loaded.getGeneratedExpression() != null
                                    && !loaded.getGeneratedExpression().isBlank(),
                            "回读生成表达式为空");
                });
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "create-readback",
                        driver.id() + " 目录不回读生成列元数据，已用生成值验证");
            }

            if (!driver.supportsGeneratedAlter()) {
                ScenarioAssert.skip(driver, matrix, NAME, "alter-expression",
                        driver.id() + " 不支持已建表生成列修改");
                return;
            }

            List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
            DBColumn loadedCalculated = ScenarioAssert.findColumn(loaded, "calculated");
            driver.configureGenerated(loadedCalculated, secondExpression, "VIRTUAL");
            driver.saveAlter(driver.alertParam(table, loaded), table);
            this.assertGeneratedValue(driver, matrix, table, "alter-expression", 2,
                    "bravo", this.expected(driver, 1, "bravo"));

            List<DBColumn> toNormal = new ArrayList<>(driver.readColumns(table));
            driver.configureGenerated(ScenarioAssert.findColumn(toNormal, "calculated"), null, null);
            driver.saveAlter(driver.alertParam(table, toNormal), table);
            ScenarioAssert.check(driver, matrix, NAME, "alter-to-normal", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"source\",\"calculated\") VALUES (3,'charlie','MANUAL')");
                String value = ScenarioAssert.queryString(driver,
                        "SELECT \"calculated\" AS \"value\" FROM " + q + " WHERE \"id\"=3");
                ScenarioAssert.equals("MANUAL", value, "生成列还原为普通列后写入失败");
            });
            if (driver.supportsGeneratedReadback()) {
                ScenarioAssert.check(driver, matrix, NAME, "alter-to-normal-readback", () -> {
                    DBColumn column = ScenarioAssert.findColumn(driver.readColumns(table), "calculated");
                    ScenarioAssert.isTrue(column != null && !column.isGenerated(),
                            "生成列还原后仍标记为生成列");
                });
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "alter-to-normal-readback",
                        driver.id() + " 目录不回读生成列元数据");
            }
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 生成方言相关的表达式。
     */
    private String expression(DbDriver driver, int variant) {
        if ("sqlite".equals(driver.id())) {
            return variant == 0 ? "(\"source\" || '-gen')" : "(\"source\" || '!')";
        }
        return variant == 0 ? "UPPER(\"source\")" : "LOWER(\"source\")";
    }

    /**
     * 方言相关的期望生成值。
     */
    private String expected(DbDriver driver, int variant, String source) {
        if ("sqlite".equals(driver.id())) {
            return variant == 0 ? source + "-gen" : source + "!";
        }
        return variant == 0 ? source.toUpperCase() : source.toLowerCase();
    }

    /**
     * 插入基础行并断言生成列值。
     */
    private void assertGeneratedValue(DbDriver driver, CoverageMatrix matrix, String table,
                                      String step, int id, String source, String expected) {
        ScenarioAssert.check(driver, matrix, NAME, step, () -> {
            String q = driver.quote(table);
            driver.execute("INSERT INTO " + q + "(\"id\",\"source\") VALUES (" + id + ",'" + source + "')");
            String value = ScenarioAssert.queryString(driver,
                    "SELECT \"calculated\" AS \"value\" FROM " + q + " WHERE \"id\"=" + id);
            ScenarioAssert.equals(expected, value, "生成列值不符合表达式");
        });
    }
}
