package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.List;

/**
 * 深度约束场景：复合外键 + 多检查 + 索引 + 触发器的一次性组合保存。
 *
 * <p>以 UI 表设计页「多个页签同时修改后点保存」为基准，构造父表/子表、
 * 复合外键、唯一索引、检查约束和触发审计，再在一次 alertTable 中同时替换
 * 全部四类对象，验证真实库行为。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class DeepConstraintScenario implements Scenario {

    private static final String NAME = "deep-constraints";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String parent = context.table("DEEP_PARENT");
        String child = context.table("DEEP_CHILD");
        String log = context.table("DEEP_LOG");
        driver.dropTableIfExists(child);
        driver.dropTableIfExists(parent);
        driver.dropTableIfExists(log);
        try {
            this.createParent(driver, parent);
            this.createLog(driver, log);
            this.createChild(driver, matrix, parent, child, log);
            this.verifyInitial(driver, matrix, parent, child, log);
            this.combineAlter(driver, matrix, parent, child, log);
        } finally {
            driver.dropTableIfExists(child);
            driver.dropTableIfExists(parent);
            driver.dropTableIfExists(log);
        }
    }

    private void createParent(DbDriver driver, String parent) {
        DBColumn tenant = driver.newColumn("tenant_id");
        tenant.setType("INTEGER");
        tenant.setNullable(false);
        DBColumn code = driver.newColumn("code");
        code.setType("VARCHAR");
        code.setSize(32);
        code.setNullable(false);
        DBColumn name = driver.newColumn("name");
        name.setType("VARCHAR");
        name.setSize(64);
        DBColumn amount = driver.newColumn("amount");
        amount.setType("DECIMAL");
        amount.setSize(12);
        amount.setDigits(2);
        List<DBCheck> checks = new ArrayList<>();
        if (driver.supportsCheck()) {
            checks.add(driver.newCheck("ck_deep_amount", "\"amount\" >= 0"));
        }
        var parentParam = driver.createParam(parent, null,
                new ArrayList<>(List.of(tenant, code, name, amount)),
                List.of(driver.newIndex(parent, "uq_deep_parent_name", "name", true)),
                List.of(), checks, List.of());
        // 与 UI 一致：复合主键用表级约束表达，而非给两列都打 column-level PRIMARY KEY。
        String tablePk = "PRIMARY KEY (\"tenant_id\", \"code\")";
        if ("sqlite".equals(driver.id())) {
            String current = "sqlite".equals(driver.id()) && parentParam.getTable() instanceof SQLiteTable sqliteTable
                    ? sqliteTable.getConstraints() : null;
            driver.setTableConstraints(parentParam.getTable(), tablePk
                    + (current == null || current.isBlank() ? "" : ",\n" + current));
        } else {
            driver.setTableConstraints(parentParam.getTable(), tablePk);
        }
        driver.saveCreate(parentParam);
        driver.execute("INSERT INTO " + driver.quote(parent)
                + "(\"tenant_id\",\"code\",\"name\",\"amount\") VALUES (1,'ROOT','root',10)");
    }

    private void createLog(DbDriver driver, String log) {
        DBColumn event = driver.newColumn("event");
        event.setType("VARCHAR");
        event.setSize(20);
        driver.saveCreate(driver.createParam(log, null, new ArrayList<>(List.of(event))));
    }

    private List<DBColumn> childColumns(DbDriver driver) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        DBColumn tenant = driver.newColumn("tenant_id");
        tenant.setType("INTEGER");
        DBColumn code = driver.newColumn("parent_code");
        code.setType("VARCHAR");
        code.setSize(32);
        DBColumn label = driver.newColumn("label");
        label.setType("VARCHAR");
        label.setSize(40);
        DBColumn score = driver.newColumn("score");
        score.setType("INTEGER");
        return new ArrayList<>(List.of(id, tenant, code, label, score));
    }

    private DBForeignKey compositeFk(DbDriver driver, String child, String parent, String name, String policy) {
        DBForeignKey fk = driver.newForeignKey(name, "tenant_id", parent, "tenant_id", policy);
        fk.setColumns(List.of("tenant_id", "parent_code"));
        fk.setReferencedColumns(List.of("tenant_id", "code"));
        fk.setTableName(child);
        return fk;
    }

    private void createChild(DbDriver driver, CoverageMatrix matrix,
                             String parent, String child, String log) {
        List<DBColumn> columns = this.childColumns(driver);
        List<DBCheck> checks = driver.supportsCheck()
                ? List.of(driver.newCheck("ck_deep_score", "\"score\" >= 0"))
                : List.of();
        List<DBForeignKey> fks = driver.supportsForeignKey()
                ? List.of(this.compositeFk(driver, child, parent, "fk_deep_parent", "CASCADE"))
                : List.of();
        List<DBIndex> indexes = List.of(driver.newIndex(child, "idx_deep_label", "label", false));
        List<DBTrigger> triggers = driver.supportsTriggerPolicy()
                ? List.of(driver.newTrigger(child, "trg_deep_ai", "AFTER INSERT", driver.triggerBody(log, "OLD")))
                : List.of();
        var param = driver.createParam(child, null, columns, indexes, triggers, checks, fks);
        ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
            String sql = driver.previewCreate(param).toUpperCase();
            ScenarioAssert.isTrue(sql.contains("FOREIGN KEY") || !driver.supportsForeignKey(),
                    "复合外键未进入建表 SQL: " + sql);
            ScenarioAssert.isTrue(sql.contains("CHECK") || !driver.supportsCheck(),
                    "检查约束未进入建表 SQL: " + sql);
            ScenarioAssert.isTrue(sql.contains("INDEX") && sql.contains("TRIGGER"),
                    "索引或触发器未进入建表 SQL: " + sql);
        });
        driver.saveCreate(param);

        ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
            ScenarioAssert.isTrue(ScenarioAssert.findForeignKey(driver.readForeignKeys(child), "fk_deep_parent") != null
                            || !driver.supportsForeignKey(),
                    "回读缺少复合外键");
            ScenarioAssert.isTrue(ScenarioAssert.findCheck(driver.readChecks(child), "ck_deep_score") != null
                            || !driver.supportsCheck(),
                    "回读缺少检查约束");
        });
    }

    private void verifyInitial(DbDriver driver, CoverageMatrix matrix,
                               String parent, String child, String log) {
        String q = driver.quote(child);
        ScenarioAssert.check(driver, matrix, NAME, "initial-behavior", () -> {
            driver.execute("INSERT INTO " + q
                    + "(\"id\",\"tenant_id\",\"parent_code\",\"label\",\"score\") VALUES (1,1,'ROOT','one',10)");
            if (driver.supportsForeignKey()) {
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q
                                + "(\"id\",\"tenant_id\",\"parent_code\",\"label\",\"score\") VALUES (2,1,'MISSING','two',10)");
            }
            if (driver.supportsCheck()) {
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q
                                + "(\"id\",\"tenant_id\",\"parent_code\",\"label\",\"score\") VALUES (3,1,'ROOT','three',-1)");
            }
            if (driver.supportsTriggerPolicy()) {
                String event = ScenarioAssert.queryString(driver,
                        "SELECT \"event\" AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='OLD'");
                ScenarioAssert.equals("OLD", event, "初始触发器未触发");
            }
        });
    }

    private void combineAlter(DbDriver driver, CoverageMatrix matrix,
                              String parent, String child, String log) {
        ScenarioAssert.check(driver, matrix, NAME, "combine-execute", () -> {
            List<DBColumn> columns = new ArrayList<>(driver.readColumns(child));
            DBColumn label = ScenarioAssert.findColumn(columns, "label");
            ScenarioAssert.isTrue(label != null, "组合改表前回读字段缺失");
            label.setSize(80);

            List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(child));
            DBIndex oldIndex = ScenarioAssert.findIndex(indexes, "idx_deep_label");
            if (oldIndex != null) {
                oldIndex.setDeleted(true);
            }
            indexes.add(driver.newIndex(child, "uq_deep_label", "label", true));

            List<DBCheck> checks = new ArrayList<>(driver.readChecks(child));
            DBCheck oldCheck = ScenarioAssert.findCheck(checks, "ck_deep_score");
            if (oldCheck != null) {
                oldCheck.setDeleted(true);
            }
            if (driver.supportsCheck()) {
                checks.add(driver.newCheck("ck_deep_score_range", "\"score\" <= 1000"));
            }

            List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(child));
            DBTrigger oldTrigger = ScenarioAssert.findTrigger(triggers, "trg_deep_ai");
            if (oldTrigger != null) {
                oldTrigger.setDeleted(true);
            }
            if (driver.supportsTriggerPolicy()) {
                triggers.add(driver.newTrigger(child, "trg_deep_ai_new", "AFTER INSERT", driver.triggerBody(log, "NEW")));
            }

            List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(child));
            DBForeignKey oldFk = ScenarioAssert.findForeignKey(fks, "fk_deep_parent");
            if (oldFk != null) {
                oldFk.setDeleted(true);
            }
            if (driver.supportsForeignKey()) {
                fks.add(this.compositeFk(driver, child, parent, "fk_deep_parent_noaction", "NO ACTION"));
            }

            driver.saveAlter(driver.alertParam(child, columns, indexes, triggers, checks, fks), child);
        });

        ScenarioAssert.check(driver, matrix, NAME, "combine-readback", () -> {
            ScenarioAssert.isTrue(ScenarioAssert.findIndex(driver.readIndexes(child), "uq_deep_label") != null,
                    "组合改表后唯一索引缺失");
            ScenarioAssert.isTrue(ScenarioAssert.findIndex(driver.readIndexes(child), "idx_deep_label") == null,
                    "组合改表后旧索引仍存在");
            if (driver.supportsCheck()) {
                ScenarioAssert.isTrue(ScenarioAssert.findCheck(driver.readChecks(child), "ck_deep_score_range") != null,
                        "组合改表后新检查约束缺失");
            }
            if (driver.supportsForeignKey()) {
                ScenarioAssert.isTrue(ScenarioAssert.findForeignKey(driver.readForeignKeys(child),
                        "fk_deep_parent_noaction") != null, "组合改表后新外键缺失");
            }
            if (driver.supportsTriggerPolicy()) {
                ScenarioAssert.isTrue(ScenarioAssert.findTrigger(driver.readTriggers(child), "trg_deep_ai_new") != null,
                        "组合改表后新触发器缺失");
                ScenarioAssert.isTrue(ScenarioAssert.findTrigger(driver.readTriggers(child), "trg_deep_ai") == null,
                        "组合改表后旧触发器仍存在");
            }
        });

        ScenarioAssert.check(driver, matrix, NAME, "combine-behavior", () -> {
            String q = driver.quote(child);
            driver.execute("DELETE FROM " + driver.quote(log));
            ScenarioAssert.assertRejected(driver,
                    "INSERT INTO " + q
                            + "(\"id\",\"tenant_id\",\"parent_code\",\"label\",\"score\") VALUES (4,1,'ROOT','one',10)");
            if (driver.supportsCheck()) {
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q
                                + "(\"id\",\"tenant_id\",\"parent_code\",\"label\",\"score\") VALUES (5,1,'ROOT','two',2000)");
            }
            if (driver.supportsForeignKey()) {
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q
                                + "(\"id\",\"tenant_id\",\"parent_code\",\"label\",\"score\") VALUES (6,1,'MISSING','three',10)");
            }
            if (driver.supportsTriggerPolicy()) {
                // 先插入一条合法数据，否则前面三条被拒绝的 INSERT 不会触发 AFTER INSERT。
                ScenarioAssert.assertAccepted(driver,
                        "INSERT INTO " + q
                                + "(\"id\",\"tenant_id\",\"parent_code\",\"label\",\"score\") VALUES (7,1,'ROOT','new-label',50)");
                String event = ScenarioAssert.queryString(driver,
                        "SELECT \"event\" AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='NEW'");
                ScenarioAssert.equals("NEW", event, "组合改表后新触发器未触发");
                long oldCount = ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='OLD'");
                ScenarioAssert.equals(0L, oldCount, "组合改表后旧触发器仍在触发");
            }
        });
    }
}
