package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * 深度字段场景：一次建表覆盖 UI 字段页可编辑的大多数属性组合。
 *
 * <p>覆盖自增、主键、精度/小数位、定长/变长、大对象、日期时间、布尔、
 * 默认值、注释、排序规则、生成列，以及一次改表同时修改长度/精度/注释/可空性。
 * 使用特殊字符与边界数据验证真实落库行为。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class DeepColumnScenario implements Scenario {

    private static final String NAME = "deep-columns";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("DEEP_COL");
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> columns = this.columns(driver);
            var createParam = driver.createParam(table, null, columns);
            ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
                String sql = driver.previewCreate(createParam).toUpperCase();
                if (driver.supportsColumnSizeReadback()) {
                    ScenarioAssert.isTrue(sql.contains("DECIMAL(30, 10)") || sql.contains("DECIMAL(30,10)"),
                            "高精度字段未进入建表 SQL: " + sql);
                }
                ScenarioAssert.isTrue(sql.contains("BLOB") && sql.contains("TIMESTAMP") && sql.contains("BOOLEAN"),
                        "复杂类型字段未进入建表 SQL: " + sql);
                if (driver.supportsAutoIncrement()) {
                    ScenarioAssert.isTrue(sql.contains("AUTOINCREMENT") || sql.contains("IDENTITY"),
                            "自增属性未进入建表 SQL: " + sql);
                }
                if (driver.supportsColumnCollation()) {
                    ScenarioAssert.isTrue(sql.contains("COLLATE"), "字段排序规则未进入建表 SQL: " + sql);
                }
                if (driver.supportsGeneratedColumn()) {
                    ScenarioAssert.isTrue(sql.contains("GENERATED"), "生成列未进入建表 SQL: " + sql);
                }
            });
            driver.saveCreate(createParam);

            ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
                List<DBColumn> loaded = driver.readColumns(table);
                DBColumn decimal = ScenarioAssert.findColumn(loaded, "c_decimal");
                ScenarioAssert.isTrue(decimal != null, "高精度字段缺失");
                if (driver.supportsColumnSizeReadback() && decimal != null) {
                    ScenarioAssert.equals(30, decimal.getSize(), "字段长度回读不一致");
                    ScenarioAssert.equals(10, decimal.getDigits(), "字段小数位回读不一致");
                }
                if (driver.supportsAutoIncrement() && ScenarioAssert.findColumn(loaded, "id") != null) {
                    ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "id").isAutoIncrement(),
                            "自增标记未回读");
                }
                if (driver.supportsColumnComment() && ScenarioAssert.findColumn(loaded, "c_varchar") != null) {
                    ScenarioAssert.equals("备注：中文 😀",
                            ScenarioAssert.findColumn(loaded, "c_varchar").getComment(), "字段注释未回读");
                }
            });

            String q = driver.quote(table);
            ScenarioAssert.check(driver, matrix, NAME, "data-behavior", () -> {
                driver.execute("INSERT INTO " + q
                        + "(\"c_decimal\",\"c_varchar\",\"c_char\",\"c_bool\",\"c_note\") VALUES "
                        + "(1234567890.1234567890,'第一行：中文-😀','ABCD',TRUE,'quote '' double \" slash \\')");
                driver.execute("INSERT INTO " + q
                        + "(\"c_decimal\",\"c_varchar\",\"c_char\",\"c_bool\",\"c_note\") VALUES "
                        + "(-9999999999.9999999999,'第二行','wxyz',FALSE,NULL)");
                String value = ScenarioAssert.queryString(driver,
                        "SELECT \"c_varchar\" AS \"value\" FROM " + q + " WHERE TRIM(\"c_char\")='ABCD'");
                ScenarioAssert.equals("第一行：中文-😀", value, "特殊字符数据回读不一致");
            });

            // 一次改表：同时改长度、精度、注释、可空性、默认值。
            ScenarioAssert.check(driver, matrix, NAME, "alter-execute", () -> {
                // 收紧为 NOT NULL 前先补齐历史 NULL，与 UI 保存前需处理脏数据一致。
                driver.execute("UPDATE " + driver.quote(table) + " SET \"c_note\"='filled' WHERE \"c_note\" IS NULL");
                List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
                DBColumn decimal = ScenarioAssert.findColumn(loaded, "c_decimal");
                DBColumn varchar = ScenarioAssert.findColumn(loaded, "c_varchar");
                DBColumn note = ScenarioAssert.findColumn(loaded, "c_note");
                ScenarioAssert.isTrue(decimal != null && varchar != null && note != null, "改表前回读字段缺失");
                if (driver.supportsColumnSizeReadback() && driver.supportsColumnTypeAlter()) {
                    decimal.setSize(38);
                    decimal.setDigits(12);
                }
                varchar.setSize(300);
                if (driver.supportsColumnComment()) {
                    varchar.setComment("新备注：改后");
                }
                note.setNullable(false);
                note.setDefaultValue("'N/A'");
                driver.saveAlter(driver.alertParam(table, loaded), table);
            });
            ScenarioAssert.check(driver, matrix, NAME, "alter-behavior", () -> {
                driver.execute("INSERT INTO " + q
                        + "(\"c_decimal\",\"c_varchar\",\"c_char\",\"c_bool\") VALUES "
                        + "(1,'第三行','EFGH',TRUE)");
                String note = ScenarioAssert.queryString(driver,
                        "SELECT \"c_note\" AS \"value\" FROM " + q + " WHERE TRIM(\"c_char\")='EFGH'");
                ScenarioAssert.equals("N/A", note, "改表后默认值未生效");
            });

            // 不合理属性：空类型/空名称应在 UI 校验层被识别为无效，不进入保存参数。
            ScenarioAssert.check(driver, matrix, NAME, "invalid-attributes", () -> {
                DBColumn blank = driver.newColumn("");
                blank.setType("VARCHAR");
                DBColumn noType = driver.newColumn("bad_type");
                noType.setType("");
                ScenarioAssert.isTrue(blank.isInvalid(), "空字段名未标记为无效");
                ScenarioAssert.isTrue(noType.isInvalid(), "空字段类型未标记为无效");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    private List<DBColumn> columns(DbDriver driver) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        if (driver.supportsAutoIncrement()) {
            driver.configureAutoIncrement(id, true);
        }

        DBColumn decimal = driver.newColumn("c_decimal");
        decimal.setType("DECIMAL");
        decimal.setSize(30);
        decimal.setDigits(10);

        DBColumn varchar = driver.newColumn("c_varchar");
        varchar.setType("VARCHAR");
        varchar.setSize(200);
        varchar.setNullable(false);
        if (driver.supportsColumnComment()) {
            varchar.setComment("备注：中文 😀");
        }
        if (driver.supportsColumnCollation()) {
            driver.configureColumnCollation(varchar, "NOCASE");
        }

        DBColumn fixed = driver.newColumn("c_char");
        fixed.setType("CHAR");
        fixed.setSize(20);

        DBColumn big = driver.newColumn("c_big");
        big.setType("BIGINT");

        DBColumn blob = driver.newColumn("c_blob");
        blob.setType("BLOB");

        DBColumn date = driver.newColumn("c_date");
        date.setType("DATE");

        DBColumn timestamp = driver.newColumn("c_ts");
        timestamp.setType("TIMESTAMP");

        DBColumn bool = driver.newColumn("c_bool");
        bool.setType("BOOLEAN");

        DBColumn note = driver.newColumn("c_note");
        note.setType("VARCHAR");
        note.setSize(100);
        note.setNullable(true);

        List<DBColumn> columns = new ArrayList<>(List.of(
                id, decimal, varchar, fixed, big, blob, date, timestamp, bool, note));
        if (driver.supportsGeneratedColumn()) {
            DBColumn generated = driver.newColumn("c_upper");
            generated.setType("VARCHAR");
            generated.setSize(200);
            driver.configureGenerated(generated, "UPPER(\"c_varchar\")",
                    driver.supportsGeneratedAlter() ? "VIRTUAL" : null);
            columns.add(generated);
        }
        return columns;
    }
}
