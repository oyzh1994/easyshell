package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBContainsCondition;
import cn.oyzh.fx.db.condition.DBEqCondition;
import cn.oyzh.fx.db.condition.DBNotNullCondition;
import cn.oyzh.fx.db.condition.DBNullCondition;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordFilter;

import java.util.ArrayList;
import java.util.List;

/**
 * 过滤记录场景：等值、包含、NULL/非 NULL、多条件、禁用条件。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class FilterScenario implements RecordScenario {

    @Override
    public String name() {
        return "filter-record";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_FILTER";
        driver.dropTable(table);
        driver.createTable(table, driver.primaryKeyColumnDdl() + ", \"NAME\" VARCHAR(64), \"NOTE\" VARCHAR(64)");
        driver.exec("INSERT INTO " + driver.qualified(table)
                + " VALUES (1,'alpha',NULL),(2,'beta','ok'),(3,'alphabet',NULL),(4,'gamma','ok')");

        ShellRecordTarget target = driver.tableTarget(table);
        DBColumn nameCol = RecordOps.column(target, "NAME");
        DBColumn noteCol = RecordOps.column(target, "NOTE");

        // 1) 等值过滤
        RecordAssert.check(driver, matrix, name(), "eq-filter", () -> {
            DBRecordFilter f = driver.newFilter(nameCol, DBEqCondition.of(driver.db().dialect()), "beta");
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f));
            RecordAssert.equals(1L, page.count(), "等值过滤命中数");
            RecordAssert.equals("beta", String.valueOf(page.dataList().getFirst().getValue("NAME")), "等值过滤结果");
        });

        // 2) 包含（LIKE）过滤
        RecordAssert.check(driver, matrix, name(), "contains-filter", () -> {
            DBRecordFilter f = driver.newFilter(nameCol,
                    DBContainsCondition.of(driver.db().dialect()), "alpha");
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f));
            RecordAssert.equals(2L, page.count(), "包含过滤命中 alpha 与 alphabet");
        });

        // 3) NULL / NOT NULL
        RecordAssert.check(driver, matrix, name(), "null-filter", () -> {
            DBRecordFilter nullF = driver.newFilter(noteCol, DBNullCondition.of(driver.db().dialect()), null);
            Paging<DBRecord> nullPage = RecordOps.page(target, 0, 10, List.of(nullF));
            RecordAssert.equals(2L, nullPage.count(), "NULL 过滤命中数");
            DBRecordFilter notNullF = driver.newFilter(noteCol, DBNotNullCondition.of(driver.db().dialect()), null);
            Paging<DBRecord> notNullPage = RecordOps.page(target, 0, 10, List.of(notNullF));
            RecordAssert.equals(2L, notNullPage.count(), "NOT NULL 过滤命中数");
        });

        // 4) 多条件 AND
        RecordAssert.check(driver, matrix, name(), "and-filter", () -> {
            DBRecordFilter f1 = driver.newFilter(nameCol,
                    DBContainsCondition.of(driver.db().dialect()), "alpha");
            DBRecordFilter f2 = driver.newFilter(noteCol, DBNullCondition.of(driver.db().dialect()), null);
            f2.setJoinSymbol("AND");
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f1, f2));
            RecordAssert.equals(2L, page.count(), "AND 多条件命中 alpha/alphabet 且 NOTE 为空");
        });

        // 5) 禁用条件不生效（UI 的 enabledFilters() 会剔除 disabled；target 层原样透传）
        RecordAssert.check(driver, matrix, name(), "disabled-filter", () -> {
            DBRecordFilter f = driver.newFilter(nameCol, DBEqCondition.of(driver.db().dialect()), "beta");
            f.setEnabled(false);
            // 复刻 ShellDBRecordTabController.enabledFilters()：只传 enabled 的条件
            List<DBRecordFilter> enabled = java.util.stream.Stream.of(f)
                    .filter(DBRecordFilter::isEnabled).toList();
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, enabled);
            RecordAssert.equals(4L, page.count(), "禁用条件应被 enabledFilters 剔除，返回全部");
        });

        // 6) 过滤 + 分页组合
        RecordAssert.check(driver, matrix, name(), "filter-paging", () -> {
            DBRecordFilter f = driver.newFilter(nameCol,
                    DBContainsCondition.of(driver.db().dialect()), "alpha");
            Paging<DBRecord> p0 = RecordOps.page(target, 0, 1, List.of(f));
            RecordAssert.equals(2L, p0.count(), "过滤后总数");
            RecordAssert.equals(1, p0.dataList().size(), "过滤后首页 limit");
            Paging<DBRecord> p1 = RecordOps.page(target, 1, 1, List.of(f));
            RecordAssert.equals(1, p1.dataList().size(), "过滤后第二页 limit");
        });

        driver.dropTable(table);
    }
}
