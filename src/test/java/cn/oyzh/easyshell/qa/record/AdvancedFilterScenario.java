package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBBetweenCondition;
import cn.oyzh.fx.db.condition.DBInListCondition;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordFilter;

import java.util.List;

/**
 * 高级过滤场景：OR 连接、BETWEEN、IN 列表、混合条件、过滤后 count。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class AdvancedFilterScenario implements RecordScenario {

    @Override
    public String name() {
        return "advanced-filter";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_ADV_FILTER";
        driver.dropTable(table);
        driver.createTable(table, driver.primaryKeyColumnDdl() + ", \"NAME\" VARCHAR(64), \"AGE\" INT");
        driver.exec("INSERT INTO " + driver.qualified(table)
                + " VALUES (1,'a',10),(2,'b',20),(3,'c',30),(4,'d',40),(5,'e',50)");
        ShellRecordTarget target = driver.tableTarget(table);
        DBColumn age = RecordOps.column(target, "AGE");

        // 1) BETWEEN
        RecordAssert.check(driver, matrix, name(), "between", () -> {
            DBRecordFilter f = driver.newFilter(age, DBBetweenCondition.of(driver.db().dialect()),
                    List.of(20, 40));
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f));
            RecordAssert.equals(3L, page.count(), "BETWEEN 20-40 命中数");
        });

        // 2) IN 列表
        RecordAssert.check(driver, matrix, name(), "in-list", () -> {
            DBRecordFilter f = driver.newFilter(age, DBInListCondition.of(driver.db().dialect()), "10,50");
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f));
            RecordAssert.equals(2L, page.count(), "IN (10,50) 命中数");
        });

        // 3) OR 连接：AGE=10 OR AGE=50
        RecordAssert.check(driver, matrix, name(), "or-join", () -> {
            cn.oyzh.fx.db.condition.DBCondition eq = cn.oyzh.fx.db.condition.DBEqCondition.of(driver.db().dialect());
            DBRecordFilter f1 = driver.newFilter(age, eq, 10);
            DBRecordFilter f2 = driver.newFilter(age, eq, 50);
            // DBUtil.buildCondition 在拼接完当前条件后读取其 joinSymbol，作为与下一条条件的连接符；
            // 因此 OR 必须设在前一条（f1）上，设在 f2 上不会影响 f1 与 f2 之间。
            f1.setJoinSymbol("OR");
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f1, f2));
            RecordAssert.equals(2L, page.count(), "OR 连接命中数");
        });

        // 4) OR / AND 混合优先级：AGE=10 OR AGE=30 AND AGE=30
        RecordAssert.check(driver, matrix, name(), "or-and-precedence", () -> {
            cn.oyzh.fx.db.condition.DBCondition eq = cn.oyzh.fx.db.condition.DBEqCondition.of(driver.db().dialect());
            DBRecordFilter f1 = driver.newFilter(age, eq, 10);
            DBRecordFilter f2 = driver.newFilter(age, eq, 30);
            DBRecordFilter f3 = driver.newFilter(age, eq, 30);
            f1.setJoinSymbol("OR");
            f2.setJoinSymbol("AND");
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f1, f2, f3));
            RecordAssert.equals(2L, page.count(), "OR/AND 混合命中数");
        });

        // 5) 空连接符按 AND 处理
        RecordAssert.check(driver, matrix, name(), "blank-join-defaults-and", () -> {
            cn.oyzh.fx.db.condition.DBCondition eq = cn.oyzh.fx.db.condition.DBEqCondition.of(driver.db().dialect());
            DBRecordFilter f1 = driver.newFilter(age, eq, 10);
            DBRecordFilter f2 = driver.newFilter(age, eq, 50);
            f1.setJoinSymbol(null);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f1, f2));
            RecordAssert.equals(0L, page.count(), "空连接符应默认 AND，互斥条件命中 0");
        });

        // 6) 过滤 count 与分页数据一致
        RecordAssert.check(driver, matrix, name(), "filtered-count-consistency", () -> {
            DBRecordFilter f = driver.newFilter(age, DBBetweenCondition.of(driver.db().dialect()),
                    List.of(20, 40));
            Paging<DBRecord> p0 = RecordOps.page(target, 0, 2, List.of(f));
            Paging<DBRecord> p1 = RecordOps.page(target, 1, 2, List.of(f));
            RecordAssert.equals(3L, p0.count(), "过滤总数");
            RecordAssert.equals(3L, p1.count(), "各页 count 应一致");
            RecordAssert.equals(2, p0.dataList().size(), "过滤首页条数");
            RecordAssert.equals(1, p1.dataList().size(), "过滤次页余数");
        });

        driver.dropTable(table);
    }
}
