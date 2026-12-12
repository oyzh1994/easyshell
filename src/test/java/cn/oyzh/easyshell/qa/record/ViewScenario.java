package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBBetweenCondition;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordFilter;

import java.util.List;

/**
 * 视图记录场景：视图只读判定、视图查询与过滤分页走同一路径。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class ViewScenario implements RecordScenario {

    @Override
    public String name() {
        return "view-record";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String base = "QA_VIEW_BASE";
        String view = "QA_VIEW_R";
        driver.dropView(view);
        driver.dropTable(base);
        driver.createTable(base, driver.primaryKeyColumnDdl() + ", \"NAME\" VARCHAR(64), \"AGE\" INT");
        driver.exec("INSERT INTO " + driver.qualified(base)
                + " VALUES (1,'a',20),(2,'b',30),(3,'c',40)");
        driver.createView(view, "SELECT \"ID\", \"NAME\", \"AGE\" FROM " + driver.qualified(base));

        // 1) 视图 target 可构造且 columns 正确
        RecordAssert.check(driver, matrix, name(), "view-target-columns", () -> {
            ShellRecordTarget target = driver.viewTarget(view);
            RecordAssert.isTrue(target != null, "视图 target 应构造成功");
            RecordAssert.isTrue(target.view(), "应标记为视图记录");
            RecordAssert.equals(3, target.columns().size(), "视图列数");
        });

        // 2) 视图分页查询
        RecordAssert.check(driver, matrix, name(), "view-paging", () -> {
            ShellRecordTarget target = driver.viewTarget(view);
            Paging<DBRecord> p0 = RecordOps.page(target, 0, 2, List.of());
            RecordAssert.equals(3L, p0.count(), "视图总数");
            RecordAssert.equals(2, p0.dataList().size(), "视图首页 limit");
            Paging<DBRecord> p1 = RecordOps.page(target, 1, 2, List.of());
            RecordAssert.equals(1, p1.dataList().size(), "视图末页余数");
        });

        // 3) 视图过滤走与表记录相同的条件拼接
        RecordAssert.check(driver, matrix, name(), "view-filter", () -> {
            ShellRecordTarget target = driver.viewTarget(view);
            DBColumn age = RecordOps.column(target, "AGE");
            DBRecordFilter f = driver.newFilter(age, DBBetweenCondition.of(driver.db().dialect()),
                    List.of(20, 40));
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of(f));
            RecordAssert.equals(3L, page.count(), "视图 BETWEEN 过滤总数");
        });

        // 4) 视图只读方言：editable=false，UI 隐藏写按钮
        RecordAssert.check(driver, matrix, name(), "view-readonly", () -> {
            ShellRecordTarget target = driver.viewTarget(view);
            if (!driver.supportsUpdatableView()) {
                RecordAssert.isTrue(!target.editable(), "只读视图应 editable=false");
            } else {
                // 可更新视图：editable 为真，且通过视图改列落到基表
                RecordAssert.isTrue(target.editable(), "可更新视图应 editable=true");
                Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
                DBRecord row = page.dataList().stream()
                        .filter(r -> RecordOps.sameId(r.getValue("ID"), 1)).findFirst().orElseThrow();
                RecordOps.update(target, row, "NAME", "a2");
                RecordAssert.equals("a2", driver.scalar("SELECT \"NAME\" AS v FROM "
                        + driver.qualified(base) + " WHERE \"ID\"=1"), "可更新视图改动应落基表");
            }
        });

        // 5) 可更新视图：经视图新增/删除应落到基表；只读方言记 SKIP
        if (driver.supportsUpdatableView()) {
            RecordAssert.check(driver, matrix, name(), "view-insert-delete", () -> {
                ShellRecordTarget target = driver.viewTarget(view);
                RecordOps.insert(target, RecordOps.record(target,
                        "ID", 4, "NAME", "d", "AGE", 50));
                RecordAssert.equals("d", driver.scalar("SELECT \"NAME\" AS v FROM "
                        + driver.qualified(base) + " WHERE \"ID\"=4"), "经视图新增应落基表");
                DBRecord row = RecordOps.page(target, 0, 10, List.of()).dataList().stream()
                        .filter(r -> RecordOps.sameId(r.getValue("ID"), 4))
                        .findFirst().orElseThrow();
                long affected = RecordOps.delete(target, row);
                RecordAssert.isTrue(affected >= 1, "经视图删除应命中至少一行，实际=" + affected);
                RecordAssert.equals(0L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(base) + " WHERE \"ID\"=4"), "经视图删除应落基表");
            });
        } else {
            RecordAssert.skip(driver, matrix, name(), "view-insert-delete", "只读视图不支持写入");
        }

        driver.dropView(view);
        driver.dropTable(base);
    }
}
