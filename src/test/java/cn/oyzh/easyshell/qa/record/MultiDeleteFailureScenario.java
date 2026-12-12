package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * 多删中途失败场景：选中行在删除前被外部删除时，控制器会在首条失败后停止。
 *
 * <p>这里复刻 {@code ShellDBRecordTabController#deleteRecords(List)} 的逐条删除与提前退出语义，
 * 校验失败不会误删后续选中行，也不会改动未处理的行。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class MultiDeleteFailureScenario implements RecordScenario {

    @Override
    public String name() {
        return "multi-delete-failure";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_DELETE_FAIL";
        driver.dropTable(table);
        driver.createTable(table, driver.primaryKeyColumnDdl() + ", \"NAME\" VARCHAR(64)");
        for (int i = 1; i <= 5; i++) {
            driver.exec("INSERT INTO " + driver.qualified(table) + " VALUES (" + i + ", 'n" + i + "')");
        }

        RecordAssert.check(driver, matrix, name(), "stop-on-first-failure", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            List<DBRecord> selected = new ArrayList<>();
            for (DBRecord r : page.dataList()) {
                Object id = r.getValue("ID");
                if (RecordOps.sameId(id, 2) || RecordOps.sameId(id, 3)
                        || RecordOps.sameId(id, 4)) {
                    selected.add(r);
                }
            }
            RecordAssert.equals(3, selected.size(), "应选中三条记录");

            // 让选中列表中的第二条在删除前失效（模拟并发删除）。
            driver.exec("DELETE FROM " + driver.qualified(table) + " WHERE \"ID\"=3");

            long affected = 0;
            boolean success = true;
            for (DBRecord r : selected) {
                long n = RecordOps.delete(target, r);
                if (n != 1) {
                    success = false;
                    break;
                }
                affected += n;
            }
            RecordAssert.isTrue(!success, "中途失败应终止批量删除");
            RecordAssert.equals(1L, affected, "失败前只应删除第一条");

            RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=2"), "失败前第一条应删除成功");
            RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=3"), "并发删除的行应不存在");
            RecordAssert.equals(1L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=4"), "失败后后续选中行不应被删除");
            // 初始 5 行，外部并发删除掉 id=3，批量删除又成功删掉 id=2，故剩余 3 行。
            RecordAssert.equals(3L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table)), "批量失败后剩余行数");
        });

        driver.dropTable(table);
    }
}
