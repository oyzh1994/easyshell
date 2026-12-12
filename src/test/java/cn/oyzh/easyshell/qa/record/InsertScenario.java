package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

/**
 * 新增记录场景：全字段、自增留空、手工主键、失败回滚、特殊类型。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class InsertScenario implements RecordScenario {

    @Override
    public String name() {
        return "insert-record";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_INSERT";
        driver.dropTable(table);
        driver.createTable(table, driver.autoIncrementColumnDdl()
                + ", \"NAME\" VARCHAR(64) NOT NULL, \"AGE\" INT, \"NOTE\" VARCHAR(128)");

        // 1) 自增列留空：生成键回写且递增
        RecordAssert.check(driver, matrix, name(), "auto-increment-returned", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            DBRecord r1 = RecordOps.record(target, "NAME", "alice", "AGE", 30);
            Object key1 = RecordOps.insert(target, r1);
            RecordAssert.isTrue(key1 != null, "自增主键应回写生成值");
            DBRecord r2 = RecordOps.record(target, "NAME", "bob", "AGE", 31);
            Object key2 = RecordOps.insert(target, r2);
            RecordAssert.isTrue(key2 != null, "第二次自增主键应回写生成值");
            RecordAssert.isTrue(Long.parseLong(String.valueOf(key2)) > Long.parseLong(String.valueOf(key1)),
                    "自增主键应递增: " + key1 + " -> " + key2);
            String name = driver.scalar("SELECT \"NAME\" AS v FROM " + driver.qualified(table)
                    + " WHERE \"ID\"=" + key1);
            RecordAssert.equals("alice", name, "自增插入后按生成键回查姓名");
        });

        // 2) 手工主键插入 + 重复主键被拒
        RecordAssert.check(driver, matrix, name(), "manual-primary-key", () -> {
            String t2 = "QA_INSERT_PK";
            driver.dropTable(t2);
            driver.createTable(t2, "\"CODE\" VARCHAR(16) NOT NULL PRIMARY KEY, \"LABEL\" VARCHAR(64)");
            ShellRecordTarget target = driver.tableTarget(t2);
            RecordOps.insert(target, RecordOps.record(target, "CODE", "C1", "LABEL", "first"));
            RecordAssert.equals("first", driver.scalar("SELECT \"LABEL\" AS v FROM "
                    + driver.qualified(t2) + " WHERE \"CODE\"='C1'"), "手工主键插入回读");
            DBRecord dup = RecordOps.record(target, "CODE", "C1", "LABEL", "dup");
            RecordAssert.rejects(() -> RecordOps.insert(target, dup), "重复主键应被拒绝");
            RecordAssert.equals(1L, driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(t2)),
                    "重复主键失败后行数不变");
        });

        // 3) NOT NULL 缺值失败且不产生半截写入
        RecordAssert.check(driver, matrix, name(), "not-null-rejected", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            DBRecord bad = RecordOps.record(target, "AGE", 99); // NAME 为 null，违反 NOT NULL
            RecordAssert.rejects(() -> RecordOps.insert(target, bad), "NOT NULL 缺值应被拒绝");
            long c = driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(table));
            RecordAssert.isTrue(c == 2, "失败插入不应改变行数，实际=" + c);
        });

        // 4) 特殊数据类型原样往返
        RecordAssert.check(driver, matrix, name(), "special-types", () -> {
            String t3 = "QA_INSERT_TYPES";
            driver.dropTable(t3);
            driver.createTable(t3, driver.primaryKeyColumnDdl() + ", \"D\" DECIMAL(18,4), \"B\" "
                    + driver.booleanType() + ", \"TXT\" " + driver.stringType(200)
                    + ", \"DT\" " + driver.timestampType());
            ShellRecordTarget target = driver.tableTarget(t3);
            RecordOps.insert(target, RecordOps.record(target,
                    "ID", 1, "D", 12345.6789, "B", true,
                    "TXT", "中文-😀-quote'-slash\\-comma,",
                    "DT", driver.timestampValue("2024-01-02 03:04:05")));
            RecordAssert.equals("中文-😀-quote'-slash\\-comma,",
                    driver.scalar("SELECT \"TXT\" AS v FROM " + driver.qualified(t3) + " WHERE \"ID\"=1"),
                    "特殊字符原样往返");
            RecordAssert.equals("12345.6789",
                    driver.scalar("SELECT \"D\" AS v FROM " + driver.qualified(t3) + " WHERE \"ID\"=1"),
                    "小数值原样往返");
        });

        driver.dropTable(table);
        driver.dropTable("QA_INSERT_PK");
        driver.dropTable("QA_INSERT_TYPES");
    }
}
