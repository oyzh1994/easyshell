package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 无主键表场景：无主键时按原始值更新/删除，验证 record 页不依赖主键也能工作。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class NoPrimaryKeyScenario implements RecordScenario {

    @Override
    public String name() {
        return "no-primary-key";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_NO_PK";
        driver.dropTable(table);
        driver.createTable(table, "\"CODE\" VARCHAR(16), \"NAME\" VARCHAR(64), \"QTY\" INT");
        driver.exec("INSERT INTO " + driver.qualified(table)
                + " VALUES ('N1','n1',1),('N2','n2',2),('N3','n3',3)");

        // 1) 无主键更新：走 updateByOriginal，按原始行值定位
        RecordAssert.check(driver, matrix, name(), "update-by-original", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            DBRecord row = page.dataList().stream()
                    .filter(r -> "N1".equals(r.getValue("CODE")))
                    .findFirst().orElseThrow();
            RecordOps.update(target, row, "NAME", "n1-new", "QTY", 9);
            RecordAssert.equals("n1-new", driver.scalar("SELECT \"NAME\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"CODE\"='N1'"), "无主键更新姓名");
            RecordAssert.equals("9", driver.scalar("SELECT \"QTY\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"CODE\"='N1'"), "无主键更新数量");
            RecordAssert.equals("n2", driver.scalar("SELECT \"NAME\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"CODE\"='N2'"), "无主键更新不应波及其他行");
        });

        // 2) 无主键删除：按原始值删除，不影响其余行
        RecordAssert.check(driver, matrix, name(), "delete-by-original", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            DBRecord row = page.dataList().stream()
                    .filter(r -> "N2".equals(r.getValue("CODE")))
                    .findFirst().orElseThrow();
            long affected = RecordOps.delete(target, row);
            RecordAssert.isTrue(affected >= 1, "无主键删除应命中至少一行，实际=" + affected);
            RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table) + " WHERE \"CODE\"='N2'"), "无主键删除行应消失");
            RecordAssert.equals(2L, driver.count("SELECT COUNT(*) AS v FROM "
                    + driver.qualified(table)), "无主键删除后剩余行数");
        });

        driver.dropTable(table);
    }
}
