package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * 删除记录场景：单删、多删、删后计数、删除未落库记录。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class DeleteScenario implements RecordScenario {

    @Override
    public String name() {
        return "delete-record";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_DELETE";
        driver.dropTable(table);
        driver.createTable(table, driver.primaryKeyColumnDdl() + ", \"NAME\" VARCHAR(64)");
        for (int i = 1; i <= 5; i++) {
            driver.exec("INSERT INTO " + driver.qualified(table) + " VALUES (" + i + ", 'n" + i + "')");
        }

        // 1) 单删（按主键）
        RecordAssert.check(driver, matrix, name(), "single-delete", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            DBRecord row3 = page.dataList().stream()
                    .filter(r -> RecordOps.sameId(r.getValue("ID"), 3))
                    .findFirst().orElseThrow();
            RecordAssert.equals(1L, RecordOps.delete(target, row3), "单删影响行数");
            RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=3"), "被删行应消失");
            RecordAssert.equals(4L, driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(table)),
                    "单删后剩余行数");
        });

        // 2) 多删（批量选中，逐条删）
        RecordAssert.check(driver, matrix, name(), "multi-delete", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            List<DBRecord> chosen = new ArrayList<>();
            for (DBRecord r : page.dataList()) {
                Object id = r.getValue("ID");
                if (RecordOps.sameId(id, 1) || RecordOps.sameId(id, 5)) {
                    chosen.add(r);
                }
            }
            RecordAssert.equals(2, chosen.size(), "应选中两条待删记录");
            long affected = 0;
            for (DBRecord r : chosen) {
                affected += RecordOps.delete(target, r);
            }
            RecordAssert.equals(2L, affected, "多删影响行数合计");
            // 不依赖 GROUP_CONCAT：SQLServer/达梦/Oracle 均无该函数，逐条 count 才是可移植断言。
            RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "被删 id=1 应消失");
            RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=5"), "被删 id=5 应消失");
            RecordAssert.equals(2L, driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(table)),
                    "多删后剩余行数");
        });

        // 3) 删除未落库的 new 记录（created 行）不产生 DELETE
        RecordAssert.check(driver, matrix, name(), "delete-new-record", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            DBRecord fresh = RecordOps.record(target, "ID", 100, "NAME", "unsaved");
            fresh.setCreated(true);
            // UI deleteRecord 对 created 行直接返回成功；底层 delete 不针对未落库行。
            RecordAssert.isTrue(target.delete(fresh.getOriginalRecordData(), null) >= 0,
                    "删除未落库记录不应抛异常");
            RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=100"), "未落库行不应存在");
        });

        driver.dropTable(table);
    }
}
