package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 约束对新增/编辑/删除的影响。
 *
 * <p>覆盖外键拒绝非法新增、外键与 CHECK 拒绝非法编辑、父行删除受限、
 * UNIQUE 拒绝重复、ON DELETE CASCADE 级联删除，以及父表记录的失败原子性。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class ConstraintEffectScenario implements RecordScenario {

    private static final String PARENT = "QA_CONSTRAINT_PARENT";
    private static final String CHILD = "QA_CONSTRAINT_CHILD";
    private static final String CASCADE_PARENT = "QA_CASCADE_PARENT";
    private static final String CASCADE_CHILD = "QA_CASCADE_CHILD";

    @Override
    public String name() {
        return "constraint-effects";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        this.dropAll(driver);
        if ("sqlite".equals(driver.id())) {
            driver.exec("PRAGMA foreign_keys = ON");
        }
        driver.createTable(PARENT, driver.primaryKeyColumnDdl() + ", \"CODE\" VARCHAR(16) NOT NULL UNIQUE");
        boolean mysqlFamily = "mysql-live".equals(driver.id())
                || "mariadb-live".equals(driver.id())
                || "tdsql-live".equals(driver.id());
        if (mysqlFamily) {
            // MySQL 协议族会解析但忽略列级 REFERENCES，必须显式声明表级 FOREIGN KEY 才能建立外键约束。
            driver.createTable(CHILD, driver.autoIncrementColumnDdl()
                    + ", \"PARENT_ID\" INT, "
                    + "\"AMT\" INT CHECK (\"AMT\" > 0), "
                    + "\"NAME\" VARCHAR(32) DEFAULT 'anon', "
                    + "FOREIGN KEY (\"PARENT_ID\") REFERENCES " + driver.qualified(PARENT) + "(\"ID\")");
        } else {
            driver.createTable(CHILD, driver.autoIncrementColumnDdl()
                    + ", \"PARENT_ID\" INT REFERENCES " + driver.qualified(PARENT) + "(\"ID\"), "
                    + "\"AMT\" INT CHECK (\"AMT\" > 0), "
                    + "\"NAME\" VARCHAR(32) DEFAULT 'anon'");
        }
        driver.createTable(CASCADE_PARENT, driver.primaryKeyColumnDdl());
        if (mysqlFamily) {
            driver.createTable(CASCADE_CHILD, driver.autoIncrementColumnDdl()
                    + ", \"PARENT_ID\" INT, "
                    + "FOREIGN KEY (\"PARENT_ID\") REFERENCES " + driver.qualified(CASCADE_PARENT)
                    + "(\"ID\") ON DELETE CASCADE");
        } else {
            driver.createTable(CASCADE_CHILD, driver.autoIncrementColumnDdl()
                    + ", \"PARENT_ID\" INT REFERENCES " + driver.qualified(CASCADE_PARENT)
                    + "(\"ID\") ON DELETE CASCADE");
        }

        try {
            ShellRecordTarget parentTarget = driver.tableTarget(PARENT);
            RecordOps.insert(parentTarget, RecordOps.record(parentTarget, "ID", 1, "CODE", "P1"));
            RecordOps.insert(parentTarget, RecordOps.record(parentTarget, "ID", 2, "CODE", "P2"));

            RecordAssert.check(driver, matrix, name(), "foreign-key-insert", () -> {
                ShellRecordTarget target = driver.tableTarget(CHILD);
                RecordOps.insert(target, RecordOps.record(target,
                        "PARENT_ID", 1, "AMT", 10));
                RecordAssert.equals(1L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(CHILD)), "合法外键新增应成功");
                RecordAssert.equals("anon", driver.scalar("SELECT \"NAME\" AS v FROM "
                        + driver.qualified(CHILD) + " WHERE \"PARENT_ID\"=1"), "未赋值列仍应走默认值");
            });

            RecordAssert.check(driver, matrix, name(), "foreign-key-insert-rejected", () -> {
                ShellRecordTarget target = driver.tableTarget(CHILD);
                long before = driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(CHILD));
                DBRecord bad = RecordOps.record(target, "PARENT_ID", 999, "AMT", 20);
                RecordAssert.rejects(() -> RecordOps.insert(target, bad), "不存在的父键应被拒绝");
                RecordAssert.equals(before, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(CHILD)), "失败新增不应改变行数");
            });

            RecordAssert.check(driver, matrix, name(), "check-update-rejected", () -> {
                ShellRecordTarget target = driver.tableTarget(CHILD);
                DBRecord record = this.firstChild(target);
                RecordAssert.rejects(() -> RecordOps.update(target, record, "AMT", -1),
                        "CHECK 拒绝非法金额");
                RecordAssert.equalsNumber(10, driver.scalar("SELECT \"AMT\" AS v FROM "
                        + driver.qualified(CHILD) + " WHERE \"PARENT_ID\"=1"), "失败更新应保持原值");
            });

            RecordAssert.check(driver, matrix, name(), "foreign-key-update-rejected", () -> {
                ShellRecordTarget target = driver.tableTarget(CHILD);
                DBRecord record = this.firstChild(target);
                RecordAssert.rejects(() -> RecordOps.update(target, record, "PARENT_ID", 999),
                        "外键应拒绝非法编辑");
                RecordAssert.equals(1L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(CHILD) + " WHERE \"PARENT_ID\"=1"), "失败编辑应保持父键");
            });

            RecordAssert.check(driver, matrix, name(), "parent-delete-restricted", () -> {
                ShellRecordTarget target = driver.tableTarget(PARENT);
                DBRecord parent = this.recordById(target, 1);
                RecordAssert.rejects(() -> RecordOps.delete(target, parent), "被引用的父行不应可删");
                RecordAssert.equals(1L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(PARENT) + " WHERE \"ID\"=1"), "失败删除后父行仍在");
            });

            RecordAssert.check(driver, matrix, name(), "unique-rejected", () -> {
                ShellRecordTarget target = driver.tableTarget(PARENT);
                DBRecord duplicate = RecordOps.record(target, "ID", 3, "CODE", "P1");
                RecordAssert.rejects(() -> RecordOps.insert(target, duplicate), "UNIQUE 应拒绝重复编码");
                RecordAssert.equals(2L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(PARENT)), "失败新增不应改变父表行数");
            });

            RecordAssert.check(driver, matrix, name(), "cascade-delete", () -> {
                ShellRecordTarget parent = driver.tableTarget(CASCADE_PARENT);
                ShellRecordTarget child = driver.tableTarget(CASCADE_CHILD);
                RecordOps.insert(parent, RecordOps.record(parent, "ID", 1));
                RecordOps.insert(child, RecordOps.record(child, "PARENT_ID", 1));
                RecordAssert.equals(1L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(CASCADE_CHILD)), "级联子表记录应写入");
                RecordOps.delete(parent, this.recordById(parent, 1));
                RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(CASCADE_CHILD)), "删除父行应级联删除子行");
            });
        } finally {
            this.dropAll(driver);
        }
    }

    /**
     * 清理全部夹具表，按子表优先顺序删除。
     */
    private void dropAll(RecordDriver driver) {
        driver.dropTable(CASCADE_CHILD);
        driver.dropTable(CASCADE_PARENT);
        driver.dropTable(CHILD);
        driver.dropTable(PARENT);
    }

    /**
     * 取子表第一条记录（保留属性用于编辑）。
     */
    private DBRecord firstChild(ShellRecordTarget target) {
        List<DBRecord> records = RecordOps.page(target, 0, 10, List.of()).dataList();
        if (records.isEmpty()) {
            throw new AssertionError("子表没有记录");
        }
        return records.get(0);
    }

    /**
     * 按主键取父表记录。
     */
    private DBRecord recordById(ShellRecordTarget target, int id) {
        for (DBRecord record : RecordOps.page(target, 0, 50, List.of()).dataList()) {
            if (RecordOps.sameId(record.getValue("ID"), id)) {
                return record;
            }
        }
        throw new AssertionError("父表记录不存在: ID=" + id);
    }
}
