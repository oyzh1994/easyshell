package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 默认值与显式值场景。
 *
 * <p>记录页新增行会把所有字段放空；数据库 DEFAULT 必须在列未赋值时生效，
 * 用户显式值必须覆盖 DEFAULT。自增列显式赋值是 identity/serial 的重要边界。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class DefaultValueScenario implements RecordScenario {

    private static final String TABLE = "QA_DEFAULT_VALUE";
    private static final String IDENTITY_TABLE = "QA_DEFAULT_IDENTITY";

    @Override
    public String name() {
        return "default-value";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        driver.dropTable(TABLE);
        driver.createTable(TABLE, driver.primaryKeyColumnDdl() + ", "
                + "\"CODE\" " + driver.stringType(32) + " DEFAULT 'NA', "
                + "\"QTY\" INT DEFAULT 7, "
                + "\"NOTE\" " + driver.stringType(64));
        driver.dropTable(IDENTITY_TABLE);
        driver.createTable(IDENTITY_TABLE, driver.autoIncrementColumnDdl() + ", \"NAME\" VARCHAR(64)");

        try {
            RecordAssert.check(driver, matrix, name(), "defaults-applied-on-insert", () -> {
                ShellRecordTarget target = driver.tableTarget(TABLE);
                RecordOps.insert(target, RecordOps.record(target, "ID", 1));
                RecordAssert.equals("NA", driver.scalar("SELECT \"CODE\" AS v FROM "
                        + driver.qualified(TABLE) + " WHERE \"ID\"=1"), "未赋值列应使用默认值");
                RecordAssert.equalsNumber(7, driver.scalar("SELECT \"QTY\" AS v FROM "
                        + driver.qualified(TABLE) + " WHERE \"ID\"=1"), "数值默认值");
                RecordAssert.equals(null, driver.scalar("SELECT \"NOTE\" AS v FROM "
                        + driver.qualified(TABLE) + " WHERE \"ID\"=1"), "无默认值的可空列保持 null");
            });

            RecordAssert.check(driver, matrix, name(), "explicit-overrides-default", () -> {
                ShellRecordTarget target = driver.tableTarget(TABLE);
                RecordOps.insert(target, RecordOps.record(target, "ID", 2, "CODE", "XX", "QTY", 0));
                RecordAssert.equals("XX", driver.scalar("SELECT \"CODE\" AS v FROM "
                        + driver.qualified(TABLE) + " WHERE \"ID\"=2"), "显式值应覆盖默认值");
                RecordAssert.equalsNumber(0, driver.scalar("SELECT \"QTY\" AS v FROM "
                        + driver.qualified(TABLE) + " WHERE \"ID\"=2"), "显式 0 不应被 DEFAULT 覆盖");
            });

            RecordAssert.check(driver, matrix, name(), "clear-value-on-update", () -> {
                ShellRecordTarget target = driver.tableTarget(TABLE);
                DBRecord record = this.recordById(target, 2);
                RecordOps.update(target, record, "CODE", null);
                RecordAssert.equals(null, driver.scalar("SELECT \"CODE\" AS v FROM "
                        + driver.qualified(TABLE) + " WHERE \"ID\"=2"), "编辑清空应写入 null");
            });

            if (!driver.supportsExplicitIdentityInsert()) {
                RecordAssert.skip(driver, matrix, name(), "explicit-identity-value",
                        "方言不允许普通 INSERT 显式写 identity（需 IDENTITY_INSERT 或 GENERATED ALWAYS）");
            } else {
                RecordAssert.check(driver, matrix, name(), "explicit-identity-value", () -> {
                    ShellRecordTarget target = driver.tableTarget(IDENTITY_TABLE);
                    RecordOps.insert(target,
                            RecordOps.record(target, "ID", 100, "NAME", "manual-identity"));
                    RecordAssert.equals(1L, driver.count("SELECT COUNT(*) AS v FROM "
                            + driver.qualified(IDENTITY_TABLE) + " WHERE \"ID\"=100"),
                            "自增/identity 列显式赋值应保留");
                });
            }
        } finally {
            driver.dropTable(TABLE);
            driver.dropTable(IDENTITY_TABLE);
        }
    }

    /**
     * 从分页结果中按主键取记录（保持字段属性用于编辑）。
     */
    private DBRecord recordById(ShellRecordTarget target, int id) {
        for (DBRecord record : RecordOps.page(target, 0, 50, List.of()).dataList()) {
            if (RecordOps.sameId(record.getValue("ID"), id)) {
                return record;
            }
        }
        throw new AssertionError("记录不存在: ID=" + id);
    }
}
