package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 生成列/虚拟列写入场景。
 *
 * <p>记录页不得把生成列当成普通字段写入；生成列值必须随基础列变化自动重算。
 * 同时验证数据库会拒绝直接 UPDATE 生成列，避免 UI 与数据库语义脱节。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class GeneratedColumnScenario implements RecordScenario {

    private static final String TABLE = "QA_GENERATED_VALUE";
    private static final String VIRTUAL_TABLE = "QA_GENERATED_VIRTUAL";

    @Override
    public String name() {
        return "generated-column";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsGeneratedColumns()) {
            for (String cell : List.of("generated-on-insert", "generated-recomputed-on-update",
                    "generated-column-not-writable", "virtual-generated-column")) {
                RecordAssert.skip(driver, matrix, name(), cell, "当前服务端不支持生成列（表达式按原样回读）");
            }
            return;
        }
        driver.dropTable(TABLE);
        driver.createTable(TABLE, driver.autoIncrementColumnDdl()
                + ", \"QTY\" INT, "
                + driver.generatedColumnDdl("\"TOTAL\"", "INT", "\"QTY\" * 2")
                + ", \"NOTE\" " + driver.stringType(64));

        try {
            RecordAssert.check(driver, matrix, name(), "generated-on-insert", () -> {
                ShellRecordTarget target = driver.tableTarget(TABLE);
                // 即使测试强行给生成列塞值，记录页也要过滤掉，由数据库按表达式计算。
                RecordOps.insert(target, RecordOps.record(target,
                        "QTY", 3, "TOTAL", 999, "NOTE", "first"));
                RecordAssert.equalsNumber(6, driver.scalar("SELECT \"TOTAL\" AS v FROM "
                        + driver.qualified(TABLE)), "新增时应按表达式计算生成列");
            });

            RecordAssert.check(driver, matrix, name(), "generated-recomputed-on-update", () -> {
                ShellRecordTarget target = driver.tableTarget(TABLE);
                DBRecord record = this.firstRecord(target);
                RecordOps.update(target, record,
                        "QTY", 5, "TOTAL", 888, "NOTE", "updated");
                RecordAssert.equalsNumber(10, driver.scalar("SELECT \"TOTAL\" AS v FROM "
                        + driver.qualified(TABLE)), "编辑基础列后生成列应重算");
                RecordAssert.equals("updated", driver.scalar("SELECT \"NOTE\" AS v FROM "
                        + driver.qualified(TABLE)), "普通列编辑仍应生效");
            });

            RecordAssert.check(driver, matrix, name(), "generated-column-not-writable", () -> {
                ShellRecordTarget target = driver.tableTarget(TABLE);
                RecordAssert.isTrue(!RecordOps.column(target, "TOTAL").isDmlWritable(),
                        "生成列 isDmlWritable 应为 false");
                RecordAssert.rejects(() -> driver.exec("UPDATE " + driver.qualified(TABLE)
                        + " SET \"TOTAL\"=999"), "数据库应拒绝直接写生成列");
                RecordAssert.equalsNumber(10, driver.scalar("SELECT \"TOTAL\" AS v FROM "
                        + driver.qualified(TABLE)), "失败写入不应改变生成列");
            });

            this.checkVirtual(driver, matrix);
        } finally {
            driver.dropTable(VIRTUAL_TABLE);
            driver.dropTable(TABLE);
        }
    }

    /**
     * SQLite 简写 VIRTUAL 生成列也要随基础列更新。
     */
    private void checkVirtual(RecordDriver driver, CoverageMatrix matrix) {
        if (!"sqlite".equals(driver.id())) {
            RecordAssert.skip(driver, matrix, name(), "virtual-generated-column",
                    "当前方言不在 VIRTUAL 生成列 lane");
            return;
        }
        driver.dropTable(VIRTUAL_TABLE);
        driver.createTable(VIRTUAL_TABLE,
                "\"ID\" INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "\"CODE\" TEXT, \"LEN\" INT AS (length(\"CODE\")) VIRTUAL");
        RecordAssert.check(driver, matrix, name(), "virtual-generated-column", () -> {
            ShellRecordTarget target = driver.tableTarget(VIRTUAL_TABLE);
            RecordOps.insert(target, RecordOps.record(target, "CODE", "abcd", "LEN", 99));
            RecordAssert.equalsNumber(4, driver.scalar("SELECT \"LEN\" AS v FROM "
                    + driver.qualified(VIRTUAL_TABLE)), "VIRTUAL 生成列新增时应计算");
            DBRecord record = this.firstRecord(target);
            RecordOps.update(target, record, "CODE", "abc");
            RecordAssert.equalsNumber(3, driver.scalar("SELECT \"LEN\" AS v FROM "
                    + driver.qualified(VIRTUAL_TABLE)), "VIRTUAL 生成列编辑时应重算");
        });
    }

    // 原 storageSuffix(driver) 按 driver.id() 硬编码 PG 的 STORED 后缀，
    // 已由 RecordDriver.generatedColumnDdl(...) 的方言实现取代，避免每个场景重复分支。

    /**
     * 取第一页第一条记录（保留字段属性用于编辑）。
     */
    private DBRecord firstRecord(ShellRecordTarget target) {
        List<DBRecord> records = RecordOps.page(target, 0, 10, List.of()).dataList();
        if (records.isEmpty()) {
            throw new AssertionError("没有可编辑记录");
        }
        return records.get(0);
    }
}
