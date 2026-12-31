package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * UI 字段扩展面板全属性场景：自增、位数、注释、排序规则、列级检查、非空。
 *
 * <p>对照表设计页字段表格与字段额外信息面板逐项设置，并验证建表 SQL、
 * 目录回读与真实约束行为；改表阶段同时修改多项属性，验证组合变更。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ColumnAttributeScenario implements Scenario {

    private static final String NAME = "column-attributes";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("ATTR");
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> columns = this.columns(driver, true);
            var createParam = driver.createParam(table, null, columns);
            ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
                String sql = driver.previewCreate(createParam).toUpperCase();
                if (driver.supportsAutoIncrement()) {
                    ScenarioAssert.isTrue(sql.contains("AUTO_INCREMENT") || sql.contains("IDENTITY")
                                    || sql.contains("AUTOINCREMENT"),
                            "字段自增未体现在建表 SQL: " + sql);
                }
                if (driver.supportsColumnSizeReadback()) {
                    ScenarioAssert.isTrue(sql.matches("(?s).*DECIMAL\\s*\\(\\s*10\\s*,\\s*2\\s*\\).*"),
                            "字段小数位未体现在建表 SQL: " + sql);
                }
                if (driver.supportsColumnCollation()) {
                    ScenarioAssert.isTrue(sql.contains("COLLATE NOCASE"), "字段排序规则未体现在建表 SQL: " + sql);
                }
                if (driver.supportsColumnCheck()) {
                    ScenarioAssert.isTrue(sql.contains("CHECK"), "列级检查未体现在建表 SQL: " + sql);
                }
            });
            driver.saveCreate(createParam);

            ScenarioAssert.check(driver, matrix, NAME, "create-behavior", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"amount\",\"label\",\"score\") "
                        + "VALUES (1,12.34,'Alpha',20)");
                ScenarioAssert.equals("12.34",
                        ScenarioAssert.queryString(driver,
                                "SELECT " + driver.castToText("\"amount\"") + " AS \"value\" FROM " + q + " WHERE \"id\"=1"),
                        "金额写入与预期不符");
                if (driver.supportsColumnCheck()) {
                    ScenarioAssert.assertRejected(driver,
                            "INSERT INTO " + q + "(\"id\",\"amount\",\"label\",\"score\") VALUES (2,1,'Beta',-1)");
                }
            });
            if (driver.supportsColumnComment()) {
                ScenarioAssert.check(driver, matrix, NAME, "comment-readback", () -> {
                    DBColumn label = ScenarioAssert.findColumn(driver.readColumns(table), "label");
                    ScenarioAssert.isTrue(label != null, "回读缺少 label 字段");
                    if (label != null) {
                        ScenarioAssert.equals("label comment", label.getComment(), "字段注释回读不一致");
                    }
                });
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "comment-readback",
                        driver.id() + " 目录不回读列注释");
            }
            if (driver.supportsColumnCollation()) {
                ScenarioAssert.check(driver, matrix, NAME, "collation-behavior", () ->
                        ScenarioAssert.equals("Alpha", ScenarioAssert.queryString(driver,
                                "SELECT \"label\" AS \"value\" FROM " + driver.quote(table)
                                        + " WHERE \"label\"='alpha'"), "COLLATE NOCASE 未生效"));
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "collation-behavior",
                        driver.id() + " 不支持字段级排序规则");
            }

            ScenarioAssert.check(driver, matrix, NAME, "alter-sql", () -> {
                List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
                DBColumn id = ScenarioAssert.findColumn(loaded, "id");
                DBColumn amount = ScenarioAssert.findColumn(loaded, "amount");
                DBColumn label = ScenarioAssert.findColumn(loaded, "label");
                DBColumn score = ScenarioAssert.findColumn(loaded, "score");
                ScenarioAssert.isTrue(id != null && amount != null && label != null && score != null,
                        "改表前回读字段不完整");
                if (driver.supportsAutoIncrement() && driver.supportsAutoIncrementAlter() && id != null) {
                    driver.configureAutoIncrement(id, false);
                }
                if (amount != null && driver.supportsColumnTypeAlter()) {
                    amount.setSize(20);
                    amount.setDigits(4);
                }
                if (label != null) {
                    label.setNullable(false);
                    if (driver.supportsColumnComment()) {
                        label.setComment("label comment updated");
                    }
                }
                if (driver.supportsColumnCheck() && score != null) {
                    driver.setColumnCheck(score, "\"score\" >= 10");
                }
                String sql = driver.previewAlter(driver.alertParam(table, loaded)).toUpperCase();
                if (driver.supportsColumnSizeReadback() && driver.supportsColumnTypeAlter()) {
                    ScenarioAssert.isTrue(sql.matches("(?s).*(?:DECIMAL|NUMERIC)\\s*\\(\\s*20\\s*,\\s*4\\s*\\).*"),
                            "改表未体现新的字段长度/小数位: " + sql);
                }
            });

            ScenarioAssert.check(driver, matrix, NAME, "alter-execute", () -> {
                List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
                DBColumn id = ScenarioAssert.findColumn(loaded, "id");
                DBColumn amount = ScenarioAssert.findColumn(loaded, "amount");
                DBColumn label = ScenarioAssert.findColumn(loaded, "label");
                DBColumn score = ScenarioAssert.findColumn(loaded, "score");
                if (driver.supportsAutoIncrement() && driver.supportsAutoIncrementAlter() && id != null) {
                    driver.configureAutoIncrement(id, false);
                }
                if (amount != null && driver.supportsColumnTypeAlter()) {
                    amount.setSize(20);
                    amount.setDigits(4);
                }
                if (label != null) {
                    label.setNullable(false);
                    if (driver.supportsColumnComment()) {
                        label.setComment("label comment updated");
                    }
                }
                if (driver.supportsColumnCheck() && score != null) {
                    driver.setColumnCheck(score, "\"score\" >= 10");
                }
                // 收紧检查前清理不合规数据，与 UI 手工处理一致。
                driver.execute("DELETE FROM " + driver.quote(table) + " WHERE \"score\" < 10");
                driver.saveAlter(driver.alertParam(table, loaded), table);
            });
            ScenarioAssert.check(driver, matrix, NAME, "alter-behavior", () -> {
                String q = driver.quote(table);
                ScenarioAssert.equals("Alpha", ScenarioAssert.queryString(driver,
                        "SELECT \"label\" AS \"value\" FROM " + q + " WHERE \"id\"=1"), "组合改字段后数据丢失");
                if (driver.supportsColumnCheck()) {
                    ScenarioAssert.assertRejected(driver,
                            "INSERT INTO " + q + "(\"id\",\"amount\",\"label\",\"score\") VALUES (3,1,'Gamma',5)");
                    ScenarioAssert.assertAccepted(driver,
                            "INSERT INTO " + q + "(\"id\",\"amount\",\"label\",\"score\") VALUES (4,1,'Delta',20)");
                }
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"amount\",\"score\") VALUES (5,1,20)");
            });
            if (driver.supportsColumnComment()) {
                ScenarioAssert.check(driver, matrix, NAME, "alter-comment-readback", () -> {
                    DBColumn label = ScenarioAssert.findColumn(driver.readColumns(table), "label");
                    ScenarioAssert.isTrue(label != null, "改表后回读缺少 label 字段");
                    if (label != null) {
                        ScenarioAssert.equals("label comment updated", label.getComment(), "字段注释修改未回读");
                    }
                });
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "alter-comment-readback",
                        driver.id() + " 目录不回读列注释");
            }
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    private List<DBColumn> columns(DbDriver driver, boolean initial) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        if (initial && driver.supportsAutoIncrement()) {
            driver.configureAutoIncrement(id, true);
        }
        DBColumn amount = driver.newColumn("amount");
        amount.setType("DECIMAL");
        amount.setSize(10);
        amount.setDigits(2);
        amount.setNullable(false);
        DBColumn label = driver.newColumn("label");
        label.setType("VARCHAR");
        label.setSize(30);
        label.setNullable(true);
        if (initial && driver.supportsColumnComment()) {
            label.setComment("label comment");
        }
        if (initial && driver.supportsColumnCollation()) {
            driver.configureColumnCollation(label, "NOCASE");
        }
        DBColumn score = driver.newColumn("score");
        score.setType("INTEGER");
        score.setNullable(true);
        if (initial && driver.supportsColumnCheck()) {
            driver.setColumnCheck(score, "\"score\" >= 0");
        }
        return new ArrayList<>(List.of(id, amount, label, score));
    }
}
