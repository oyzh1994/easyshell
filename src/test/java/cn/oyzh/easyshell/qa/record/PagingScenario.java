package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * 分页场景：首页/跳页/末页、边界、空表、limit 变化。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class PagingScenario implements RecordScenario {

    @Override
    public String name() {
        return "paging-record";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_PAGE";
        driver.dropTable(table);
        driver.createTable(table, driver.primaryKeyColumnDdl() + ", \"NAME\" VARCHAR(64)");
        for (int i = 1; i <= 7; i++) {
            driver.exec("INSERT INTO " + driver.qualified(table) + " VALUES (" + i + ", 'n" + i + "')");
        }
        ShellRecordTarget target = driver.tableTarget(table);

        // 1) 首页 / 下一页 / 末页顺序与 limit
        RecordAssert.check(driver, matrix, name(), "page-sequence", () -> {
            Paging<DBRecord> p0 = RecordOps.page(target, 0, 3, List.of());
            RecordAssert.equals(7L, p0.count(), "总数");
            RecordAssert.equals(3, p0.dataList().size(), "首页条数");
            Paging<DBRecord> p1 = RecordOps.page(target, 1, 3, List.of());
            RecordAssert.equals(3, p1.dataList().size(), "第二页条数");
            Paging<DBRecord> p2 = RecordOps.page(target, 2, 3, List.of());
            RecordAssert.equals(1, p2.dataList().size(), "末页余数");
            RecordAssert.equals("7", String.valueOf(p2.dataList().getFirst().getValue("ID")), "末页内容");
        });

        // 2) 各页无重复无遗漏
        RecordAssert.check(driver, matrix, name(), "no-overlap", () -> {
            List<String> seen = new ArrayList<>();
            for (long p = 0; p < 3; p++) {
                for (DBRecord r : RecordOps.page(target, p, 3, List.of()).dataList()) {
                    seen.add(String.valueOf(r.getValue("ID")));
                }
            }
            RecordAssert.equals("7", String.valueOf(seen.size()), "分页去重后总数");
            java.util.Set<String> unique = new java.util.LinkedHashSet<>(seen);
            RecordAssert.equals(7, unique.size(), "各页不应有重复行");
        });

        // 3) limit 边界：1 / =总数 / >总数
        RecordAssert.check(driver, matrix, name(), "limit-boundaries", () -> {
            RecordAssert.equals(1, RecordOps.page(target, 0, 1, List.of()).dataList().size(), "limit=1");
            RecordAssert.equals(7, RecordOps.page(target, 0, 7, List.of()).dataList().size(), "limit=总数");
            RecordAssert.equals(7, RecordOps.page(target, 0, 100, List.of()).dataList().size(), "limit>总数");
        });

        // 4) 空表分页
        RecordAssert.check(driver, matrix, name(), "empty-table", () -> {
            String empty = "QA_PAGE_EMPTY";
            driver.dropTable(empty);
            driver.createTable(empty, driver.primaryKeyColumnDdl());
            ShellRecordTarget et = driver.tableTarget(empty);
            Paging<DBRecord> page = RecordOps.page(et, 0, 10, List.of());
            RecordAssert.equals(0L, page.count(), "空表总数");
            RecordAssert.isTrue(page.dataList().isEmpty(), "空表应无数据");
            driver.dropTable(empty);
        });

        driver.dropTable(table);
    }
}
