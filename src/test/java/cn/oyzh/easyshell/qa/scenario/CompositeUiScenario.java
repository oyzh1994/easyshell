package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.List;

/**
 * UI 表设计页多页签组合保存场景。
 *
 * <p>第一次保存：删字段 + 改字段长度 + 加外键 + 改检查 + 加唯一索引 +
 * 加触发器 + 改表注释。第二次保存：删索引/外键/检查/触发器 + 加生成列 +
 * 加默认值字段 + 再加新检查与新索引。用于暴露各生成器在多种变更叠加时的顺序与回读问题。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class CompositeUiScenario implements Scenario {

    private static final String NAME = "composite-ui";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String parent = context.table("UI_PARENT");
        String log = context.table("UI_LOG");
        String table = context.table("UI_MAIN");
        driver.dropTableIfExists(table);
        driver.dropTableIfExists(log);
        driver.dropTableIfExists(parent);
        try {
            DBColumn parentId = driver.newColumn("id");
            parentId.setType("INTEGER");
            parentId.setPrimaryKey(true);
            driver.saveCreate(driver.createParam(parent, null, new ArrayList<>(List.of(parentId))));
            driver.execute("INSERT INTO " + driver.quote(parent) + "(\"id\") VALUES (1)");
            driver.execute("INSERT INTO " + driver.quote(parent) + "(\"id\") VALUES (2)");
            DBColumn event = driver.newColumn("event");
            event.setType("VARCHAR");
            event.setSize(20);
            driver.saveCreate(driver.createParam(log, null, new ArrayList<>(List.of(event))));

            this.createMain(driver, matrix, table);
            this.combineFirst(driver, matrix, table, parent, log);
            this.combineSecond(driver, matrix, table, parent);
        } finally {
            driver.dropTableIfExists(table);
            driver.dropTableIfExists(log);
            driver.dropTableIfExists(parent);
        }
    }

    private void createMain(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> columns = new ArrayList<>();
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        columns.add(id);
        columns.add(this.varchar(driver, "a", 30));
        DBColumn b = driver.newColumn("b");
        b.setType("INTEGER");
        columns.add(b);
        columns.add(this.varchar(driver, "old", 20));
        DBColumn score = driver.newColumn("score");
        score.setType("INTEGER");
        columns.add(score);
        DBCheck check = driver.newCheck("chk_ui_score", "\"score\" >= 0");
        DBIndex index = driver.newIndex(table, "idx_ui_a", "a", false);
        DBTrigger trigger = driver.newTrigger(table, "trg_ui_init", "AFTER INSERT",
                driver.triggerBody(this.logName(table), "INIT"));
        ScenarioAssert.check(driver, matrix, NAME, "create-execute", () ->
                driver.saveCreate(driver.createParam(table, "before", columns,
                        List.of(index), List.of(trigger), List.of(check), List.of())));
        ScenarioAssert.check(driver, matrix, NAME, "create-data", () ->
                driver.execute("INSERT INTO " + driver.quote(table)
                        + "(\"id\",\"a\",\"b\",\"old\",\"score\") VALUES (1,'keep',1,'drop me',20)"));
    }

    private void combineFirst(DbDriver driver, CoverageMatrix matrix,
                              String table, String parent, String log) {
        ScenarioAssert.check(driver, matrix, NAME, "first-save", () -> {
            List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
            DBColumn old = ScenarioAssert.findColumn(columns, "old");
            ScenarioAssert.isTrue(old != null, "组合保存前缺少待删除字段 old");
            if (old != null) {
                old.setDeleted(true);
            }
            DBColumn a = ScenarioAssert.findColumn(columns, "a");
            ScenarioAssert.isTrue(a != null, "组合保存前缺少字段 a");
            if (a != null) {
                a.setSize(80);
            }
            DBColumn c = this.varchar(driver, "c", 40);
            c.setCreated(true);
            columns.add(c);

            List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
            indexes.add(driver.newIndex(table, "idx_ui_c_unique", "c", true));

            List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(table));
            triggers.add(driver.newTrigger(table, "trg_ui_upd", "AFTER UPDATE",
                    driver.triggerBody(log, "UPD")));

            List<DBCheck> checks = new ArrayList<>(driver.readChecks(table));
            DBCheck oldCheck = ScenarioAssert.findCheck(checks, "chk_ui_score");
            ScenarioAssert.isTrue(oldCheck != null, "组合保存前缺少检查 chk_ui_score");
            if (oldCheck != null) {
                oldCheck.setDeleted(true);
            }
            checks.add(driver.newCheck("chk_ui_score_gt10", "\"score\" >= 10"));

            List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(table));
            fks.add(driver.newForeignKey("fk_ui_parent", "b", parent, "id", "NO ACTION"));

            var param = driver.alertParam(table, columns, indexes, triggers, checks, fks);
            driver.setAlertComment(param, "after combination");
            driver.saveAlter(param, table);
        });

        ScenarioAssert.check(driver, matrix, NAME, "first-structure", () -> {
            List<DBColumn> columns = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(columns, "old") == null, "删除字段 old 仍存在");
            DBColumn a = ScenarioAssert.findColumn(columns, "a");
            if (driver.supportsColumnSizeReadback()) {
                ScenarioAssert.isTrue(a != null && a.getSize() != null && a.getSize() == 80,
                        "字段长度修改未生效");
            } else {
                ScenarioAssert.isTrue(a != null, "字段 a 缺失");
            }
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(columns, "c") != null, "新增字段 c 缺失");
            ScenarioAssert.isTrue(ScenarioAssert.findIndex(driver.readIndexes(table), "idx_ui_c_unique") != null,
                    "新增唯一索引缺失");
            ScenarioAssert.isTrue(ScenarioAssert.findCheck(driver.readChecks(table), "chk_ui_score_gt10") != null,
                    "修改后的检查约束缺失");
            ScenarioAssert.isTrue(ScenarioAssert.findForeignKey(driver.readForeignKeys(table), "fk_ui_parent") != null,
                    "新增外键缺失");
            ScenarioAssert.isTrue(ScenarioAssert.findTrigger(driver.readTriggers(table), "trg_ui_upd") != null,
                    "新增触发器缺失");
        });
        if (driver.supportsTableComment()) {
            ScenarioAssert.check(driver, matrix, NAME, "first-comment", () ->
                    ScenarioAssert.equals("after combination", driver.readTableComment(table),
                            "组合保存中表注释未生效"));
        } else {
            ScenarioAssert.skip(driver, matrix, NAME, "first-comment", driver.id() + " 目录不回读表注释");
        }
        ScenarioAssert.check(driver, matrix, NAME, "first-behavior", () -> {
            String q = driver.quote(table);
            ScenarioAssert.equals("keep", ScenarioAssert.queryString(driver,
                    "SELECT \"a\" AS \"value\" FROM " + q + " WHERE \"id\"=1"), "组合保存后原数据丢失");
            ScenarioAssert.assertRejected(driver,
                    "INSERT INTO " + q + "(\"id\",\"a\",\"b\",\"score\") VALUES (2,'x',999,20)");
            ScenarioAssert.assertRejected(driver,
                    "INSERT INTO " + q + "(\"id\",\"a\",\"b\",\"score\") VALUES (3,'x',1,5)");
            driver.execute("UPDATE " + q + " SET \"a\"='updated' WHERE \"id\"=1");
            driver.execute("INSERT INTO " + q + "(\"id\",\"a\",\"c\") VALUES (4,'first','dupe')");
            ScenarioAssert.assertRejected(driver,
                    "INSERT INTO " + q + "(\"id\",\"a\",\"c\") VALUES (5,'second','dupe')");
            String event = ScenarioAssert.queryString(driver,
                    "SELECT \"event\" AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='UPD'");
            ScenarioAssert.equals("UPD", event, "组合保存中新增的触发器未触发");
        });
    }

    private void combineSecond(DbDriver driver, CoverageMatrix matrix, String table, String parent) {
        ScenarioAssert.check(driver, matrix, NAME, "second-save", () -> {
            List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
            DBColumn a = ScenarioAssert.findColumn(columns, "a");
            ScenarioAssert.isTrue(a != null, "第二次组合保存前缺少字段 a");
            if (a != null) {
                a.setSize(100);
            }
            if (driver.supportsGeneratedColumn()) {
                DBColumn generated = driver.newColumn("gen");
                generated.setType("VARCHAR");
                generated.setSize(200);
                driver.configureGenerated(generated, this.generatedExpression(driver), "VIRTUAL");
                generated.setCreated(true);
                columns.add(generated);
            }
            DBColumn withDefault = driver.newColumn("with_default");
            withDefault.setType("VARCHAR");
            withDefault.setSize(20);
            withDefault.setDefaultValue("'D'");
            withDefault.setCreated(true);
            columns.add(withDefault);

            List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
            for (DBIndex item : indexes) {
                item.setDeleted(true);
            }
            indexes.add(driver.newIndex(table, "idx_ui_b", "b", false));

            List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(table));
            for (DBTrigger item : triggers) {
                item.setDeleted(true);
            }

            List<DBCheck> checks = new ArrayList<>(driver.readChecks(table));
            for (DBCheck item : checks) {
                item.setDeleted(true);
            }
            checks.add(driver.newCheck("chk_ui_b_positive", "\"b\" > 0"));

            List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(table));
            for (DBForeignKey item : fks) {
                item.setDeleted(true);
            }
            driver.saveAlter(driver.alertParam(table, columns, indexes, triggers, checks, fks), table);
        });
        ScenarioAssert.check(driver, matrix, NAME, "second-structure", () -> {
            List<DBIndex> indexes = driver.readIndexes(table);
            ScenarioAssert.isTrue(ScenarioAssert.findIndex(indexes, "idx_ui_c_unique") == null,
                    "删除的旧唯一索引仍存在");
            ScenarioAssert.isTrue(ScenarioAssert.findIndex(indexes, "idx_ui_b") != null, "新增索引缺失");
            ScenarioAssert.isTrue(driver.readForeignKeys(table).stream()
                    .noneMatch(item -> "fk_ui_parent".equalsIgnoreCase(item.getName())), "删除的外键仍存在");
            ScenarioAssert.isTrue(driver.readTriggers(table).stream()
                    .noneMatch(item -> item.getName() != null && item.getName().startsWith("trg_ui")),
                    "删除的触发器仍存在");
            ScenarioAssert.isTrue(ScenarioAssert.findCheck(driver.readChecks(table), "chk_ui_b_positive") != null,
                    "第二次组合保存的检查约束缺失");
        });
        ScenarioAssert.check(driver, matrix, NAME, "second-behavior", () -> {
            String q = driver.quote(table);
            ScenarioAssert.assertAccepted(driver,
                    "INSERT INTO " + q + "(\"id\",\"a\",\"b\",\"score\") VALUES (6,'x',999,5)");
            ScenarioAssert.assertRejected(driver,
                    "INSERT INTO " + q + "(\"id\",\"a\",\"b\",\"score\") VALUES (7,'x',0,5)");
            ScenarioAssert.equals("D", ScenarioAssert.queryString(driver,
                    "SELECT \"with_default\" AS \"value\" FROM " + q + " WHERE \"id\"=6"),
                    "新增字段默认值未生效");
        });
        if (driver.supportsGeneratedColumn()) {
            ScenarioAssert.check(driver, matrix, NAME, "second-generated", () -> {
                String q = driver.quote(table);
                String value = ScenarioAssert.queryString(driver,
                        "SELECT \"gen\" AS \"value\" FROM " + q + " WHERE \"id\"=1");
                ScenarioAssert.equals(this.generatedExpected(driver, "updated"), value, "组合保存中生成的列值不符");
            });
        } else {
            ScenarioAssert.skip(driver, matrix, NAME, "second-generated", driver.id() + " 不支持生成列");
        }
    }

    private DBColumn varchar(DbDriver driver, String name, int size) {
        DBColumn column = driver.newColumn(name);
        column.setType("VARCHAR");
        column.setSize(size);
        column.setNullable(true);
        return column;
    }

    private String logName(String table) {
        return table.replace("_UI_MAIN", "_UI_LOG");
    }

    private String generatedExpression(DbDriver driver) {
        return "sqlite".equals(driver.id()) ? "(\"a\" || '!')" : "UPPER(\"a\")";
    }

    private String generatedExpected(DbDriver driver, String value) {
        return "sqlite".equals(driver.id()) ? value + "!" : value.toUpperCase();
    }
}
