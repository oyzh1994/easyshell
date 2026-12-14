package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBGtEqCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * 组合记录场景：一次会话内的新增→多删→编辑→过滤→分页端到端，带数据指纹与失败原子性。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class CompositeRecordScenario implements RecordScenario {

    @Override
    public String name() {
        return "composite-record";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_COMPOSITE";
        driver.dropTable(table);
        driver.createTable(table, driver.primaryKeyColumnDdl() + ", \"NAME\" "
                + driver.stringType(64) + " NOT NULL, "
                + "\"AMT\" DECIMAL(18,4), \"MEMO\" " + driver.stringType(200));

        // 1) 端到端组合：批量新增 → 多删 → 编辑 → 过滤 → 分页
        RecordAssert.check(driver, matrix, name(), "end-to-end", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            // 新增 12 行，混合特殊字符
            String[] names = {"alpha", "beta", "gamma", "中文-😀", "quote'", "slash\\", "delta", "epsilon",
                    "zeta", "eta", "theta", "iota"};
            for (int i = 0; i < names.length; i++) {
                RecordOps.insert(target, RecordOps.record(target,
                        "ID", i + 1, "NAME", names[i], "AMT", i * 1.5, "MEMO", "m" + i));
            }
            RecordAssert.equals(12L, driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(table)),
                    "批量新增后行数");

            // 多删：删 id 2、8；保留中文、引号、反斜杠行用于末尾数据指纹校验
            Paging<DBRecord> all = RecordOps.page(target, 0, 50, List.of());
            List<DBRecord> toDelete = new ArrayList<>();
            for (DBRecord r : all.dataList()) {
                Object id = r.getValue("ID");
                if (RecordOps.sameId(id, 2) || RecordOps.sameId(id, 8)) {
                    toDelete.add(r);
                }
            }
            for (DBRecord r : toDelete) {
                RecordAssert.equals(1L, RecordOps.delete(target, r), "组合多删影响行数");
            }
            RecordAssert.equals(10L, driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(table)),
                    "多删后行数");

            // 编辑：给 id 1 改金额和备注
            all = RecordOps.page(target, 0, 50, List.of());
            DBRecord row1 = all.dataList().stream()
                    .filter(r -> RecordOps.sameId(r.getValue("ID"), 1)).findFirst().orElseThrow();
            RecordOps.update(target, row1, "AMT", 99.75, "MEMO", "updated");
            RecordAssert.equalsNumber("99.75", driver.scalar("SELECT \"AMT\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "组合编辑金额");
            RecordAssert.equals("updated", driver.scalar("SELECT \"MEMO\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "组合编辑备注");

            // 过滤 + 分页：AMT >= 10 的按页取
            DBColumn amt = RecordOps.column(target, "AMT");
            var ge = DBGtEqCondition.of(driver.db().dialect());
            DBRecordFilterHolder holder = new DBRecordFilterHolder(driver, amt, ge, 10);
            Paging<DBRecord> p0 = RecordOps.page(target, 0, 3, List.of(holder.filter));
            RecordAssert.isTrue(p0.count() >= 3, "组合过滤分页总数");
            RecordAssert.isTrue(p0.dataList().size() <= 3, "组合过滤分页 limit");

            // 数据指纹：特殊字符行仍在且原样
            RecordAssert.equals("中文-😀", driver.scalar("SELECT \"NAME\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=4"), "中文 emoji 行原样");
            RecordAssert.equals("quote'", driver.scalar("SELECT \"NAME\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=5"), "引号行原样");
            RecordAssert.equals("slash\\", driver.scalar("SELECT \"NAME\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=6"), "反斜杠行原样");
        });

        // 2) 失败原子性：NOT NULL 行写入 null 失败后，受影响行与总数不变
        RecordAssert.check(driver, matrix, name(), "failed-update-atomicity", () -> {
            ShellRecordTarget target = driver.tableTarget(table);
            long before = driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(table));
            Paging<DBRecord> all = RecordOps.page(target, 0, 50, List.of());
            DBRecord row1 = all.dataList().stream()
                    .filter(r -> RecordOps.sameId(r.getValue("ID"), 1)).findFirst().orElseThrow();
            String nameBefore = driver.scalar("SELECT \"NAME\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1");
            // 把 NOT NULL 的 NAME 改成 null，同时改其它列，应整体失败
            row1.putValue("NAME", null);
            if (row1.getProperty("NAME") != null) {
                row1.getProperty("NAME").setChanged(true);
            }
            row1.putValue("MEMO", "should-not-apply");
            if (row1.getProperty("MEMO") != null) {
                row1.getProperty("MEMO").setChanged(true);
            }
            RecordAssert.rejects(() -> {
                DBColumn pk = target.primaryKey();
                Object key = target.createKey(pk, row1);
                target.update(row1.getChangedRecordData(), key);
            }, "NOT NULL 列写 null 应被拒绝");
            RecordAssert.equals(before, driver.count("SELECT COUNT(*) AS v FROM " + driver.qualified(table)),
                    "失败更新后行数不变");
            RecordAssert.equals(nameBefore, driver.scalar("SELECT \"NAME\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "失败更新后 NAME 不变");
            RecordAssert.equals("updated", driver.scalar("SELECT \"MEMO\" AS v FROM "
                    + driver.qualified(table) + " WHERE \"ID\"=1"), "失败更新后 MEMO 不变");
        });

        driver.dropTable(table);
    }

    /**
     * 过滤条件持有者（避免局部变量在 lambda 中的类型推断问题）。
     */
    private static final class DBRecordFilterHolder {
        final DBRecordFilter filter;

        DBRecordFilterHolder(RecordDriver driver, DBColumn column,
                             DBCondition condition, Object value) {
            this.filter = driver.newFilter(column, condition, value);
        }
    }
}
