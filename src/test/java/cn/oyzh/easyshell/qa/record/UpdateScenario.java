package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 编辑记录场景：自增主键行更新、普通更新、清空列、数据类型改写。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class UpdateScenario implements RecordScenario {

    @Override
    public String name() {
        return "update-record";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_UPDATE";
        driver.dropTable(table);
        driver.createTable(table, driver.autoIncrementColumnDdl()
                + ", \"NAME\" VARCHAR(64), \"AGE\" INT, \"NOTE\" VARCHAR(128)");
        driver.exec("INSERT INTO " + driver.qualified(table) + " (\"NAME\",\"AGE\",\"NOTE\") VALUES ('alice',30,'memo')");
        driver.exec("INSERT INTO " + driver.qualified(table) + " (\"NAME\",\"AGE\",\"NOTE\") VALUES ('bob',31,'keep')");

        // 1) 自增主键行更新非主键列：只改变更列，主键不变
        RecordAssert.check(driver, matrix, name(), "auto-pk-row-update", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            DBRecord alice = page.dataList().stream()
                    .filter(r -> "alice".equals(r.getValue("NAME"))).findFirst().orElseThrow();
            Object idBefore = alice.getValue("ID");
            RecordOps.update(target, alice, "NAME", "alice2", "AGE", 33);
            RecordAssert.equals("alice2", driver.scalar("SELECT \"NAME\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=" + idBefore), "更新后姓名");
            RecordAssert.equals("33", driver.scalar("SELECT \"AGE\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=" + idBefore), "更新后年龄");
            RecordAssert.equals("memo", driver.scalar("SELECT \"NOTE\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=" + idBefore), "未变更列应保持不变");
        });

        // 2) 清空可空列为 null
        RecordAssert.check(driver, matrix, name(), "set-null", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            DBRecord bob = page.dataList().stream()
                    .filter(r -> "bob".equals(r.getValue("NAME"))).findFirst().orElseThrow();
            RecordOps.update(target, bob, "NOTE", null);
            RecordAssert.equals(null, driver.scalar("SELECT \"NOTE\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"NAME\"='bob'"), "可空列清空为 null");
        });

        // 3) 多次数据类型改写往返
        RecordAssert.check(driver, matrix, name(), "type-rewrite", () -> {
            String t2 = "QA_UPDATE_TYPES";
            driver.dropTable(t2);
            driver.createTable(t2, driver.primaryKeyColumnDdl() + ", \"V\" VARCHAR(64)");
            driver.exec("INSERT INTO " + driver.qualified(t2) + " VALUES (1, '123')");
            ShellRecordTarget target = driver.tableTarget(t2);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            DBRecord row = page.dataList().getFirst();
            RecordOps.update(target, row, "V", "abc");
            RecordAssert.equals("abc", driver.scalar("SELECT \"V\" AS v FROM "
                    + driver.qualified(t2) + " WHERE \"ID\"=1"), "字符串改写");
            Paging<DBRecord> page2 = RecordOps.page(target, 0, 10, List.of());
            RecordOps.update(target, page2.dataList().getFirst(), "V", "456");
            RecordAssert.equals("456", driver.scalar("SELECT \"V\" AS v FROM "
                    + driver.qualified(t2) + " WHERE \"ID\"=1"), "字符串→数字改写");
            driver.dropTable(t2);
        });

        // 4) 主键更新（方言支持时）
        if (driver.supportsUpdatePrimaryKey()) {
            RecordAssert.check(driver, matrix, name(), "primary-key-update", () -> {
                String t3 = "QA_UPDATE_PK";
                driver.dropTable(t3);
                driver.createTable(t3, driver.primaryKeyColumnDdl() + ", \"NAME\" VARCHAR(64)");
                driver.exec("INSERT INTO " + driver.qualified(t3) + " VALUES (1, 'x')");
                ShellRecordTarget target = driver.tableTarget(t3);
                Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
                DBRecord row = page.dataList().getFirst();
                RecordOps.update(target, row, "ID", 2);
                RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(t3) + " WHERE \"ID\"=1"), "旧主键行应不存在");
                RecordAssert.equals("x", driver.scalar("SELECT \"NAME\" AS v FROM "
                        + driver.qualified(t3) + " WHERE \"ID\"=2"), "新主键行应存在");
                driver.dropTable(t3);
            });
        } else {
            RecordAssert.skip(driver, matrix, name(), "primary-key-update", "方言不支持直接改主键");
        }

        driver.dropTable(table);
    }
}
