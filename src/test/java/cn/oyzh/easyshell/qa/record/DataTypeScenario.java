package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

/**
 * 数据类型往返场景：整数、长整数、小数、布尔、文本、日期时间，特殊字符与 NULL。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class DataTypeScenario implements RecordScenario {

    @Override
    public String name() {
        return "data-types";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_TYPES";
        driver.dropTable(table);
        driver.createTable(table, driver.primaryKeyColumnDdl() + ", \"I\" INT, \"L\" " + driver.bigIntType() + ", "
                + "\"D\" DECIMAL(18,4), \"B\" " + driver.booleanType() + ", \"S\" "
                + driver.stringType(200) + ", \"DT\" " + driver.timestampType());

        // 1) 多类型插入原样往返
        RecordAssert.check(driver, matrix, name(), "typed-insert", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            RecordOps.insert(target, RecordOps.record(target,
                    "ID", 1, "I", -7, "L", 9000000000L, "D", 12.34, "B", true,
                    "S", "中文-😀-quote'-slash\\-comma,",
                    "DT", driver.timestampValue("2024-01-02 03:04:05")));
            RecordAssert.equals("-7", driver.scalar("SELECT \"I\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "负整数回读");
            RecordAssert.equals("9000000000", driver.scalar("SELECT \"L\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "长整数回读");
            RecordAssert.equalsNumber("12.34", driver.scalar("SELECT \"D\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "小数回读");
            RecordAssert.equalsBoolean(true, driver.scalar("SELECT \"B\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "布尔回读");
            RecordAssert.equals("中文-😀-quote'-slash\\-comma,", driver.scalar("SELECT \"S\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "特殊字符回读");
            String dt = driver.scalar("SELECT \"DT\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1");
            RecordAssert.isTrue(dt != null && dt.contains("2024-01-02"), "日期时间回读应包含日期: " + dt);
        });

        // 2) 多类型改写与清空
        RecordAssert.check(driver, matrix, name(), "typed-update", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            DBRecord row = RecordOps.page(target, 0, 10, java.util.List.of())
                    .dataList().stream()
                    .filter(r -> RecordOps.sameId(r.getValue("ID"), 1))
                    .findFirst().orElseThrow();
            RecordOps.update(target, row,
                    "I", 0, "L", -1L, "D", 0.5, "B", false, "S", null, "DT", null);
            RecordAssert.equals("0", driver.scalar("SELECT \"I\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "改写整数");
            RecordAssert.equals("-1", driver.scalar("SELECT \"L\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "改写长整数");
            RecordAssert.equalsNumber("0.5", driver.scalar("SELECT \"D\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "改写小数");
            RecordAssert.equalsBoolean(false, driver.scalar("SELECT \"B\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "改写布尔");
            RecordAssert.equals(null, driver.scalar("SELECT \"S\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "清空文本");
        });

        // 3) 日期时间列写入 NULL：TIMESTAMP 隐式 NOT NULL DEFAULT CURRENT_TIMESTAMP 的方言显式 SKIP
        if (!driver.supportsNullableTimestamp()) {
            RecordAssert.skip(driver, matrix, name(), "timestamp-null-update",
                    "当前服务端 TIMESTAMP 隐式 NOT NULL DEFAULT CURRENT_TIMESTAMP，无法写入 NULL");
        } else {
            RecordAssert.check(driver, matrix, name(), "timestamp-null-update", () -> {
                ShellRecordTarget target = driver.tableTarget(table);
                DBRecord row = RecordOps.page(target, 0, 10, java.util.List.of())
                        .dataList().stream()
                        .filter(r -> RecordOps.sameId(r.getValue("ID"), 1))
                        .findFirst().orElseThrow();
                RecordOps.update(target, row, "DT", null);
                RecordAssert.equals(null, driver.scalar("SELECT \"DT\" AS v FROM "
                        + driver.qualified(table) + " WHERE \"ID\"=1"), "清空日期时间");
            });
        }

        driver.dropTable(table);
    }
}
