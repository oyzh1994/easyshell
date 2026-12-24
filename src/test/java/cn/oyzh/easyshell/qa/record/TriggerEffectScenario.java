package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 触发器对记录新增/编辑/删除的副作用。
 *
 * <p>SQLite 与 PostgreSQL 用纯 SQL 触发器写入审计表，验证记录页的 insert/update/delete
 * 确实触发数据库侧逻辑；H2 需要 Java 触发器类，显式 SKIP 而非静默跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class TriggerEffectScenario implements RecordScenario {

    private static final String BASE = "QA_TRIGGER_BASE";
    private static final String AUDIT = "QA_TRIGGER_AUDIT";

    @Override
    public String name() {
        return "trigger-effects";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsSqlTrigger()) {
            RecordAssert.skip(driver, matrix, name(), "trigger-side-effects",
                    "当前方言需要 Java 触发器类，不在纯 SQL 触发器 lane");
            return;
        }
        this.dropAll(driver);
        driver.createTable(BASE, driver.autoIncrementColumnDdl() + ", \"NAME\" VARCHAR(64)");
        driver.createTable(AUDIT, driver.autoIncrementColumnDdl()
                + ", \"ACTION\" VARCHAR(16), \"NAME\" VARCHAR(64)");
        this.createTriggers(driver);

        try {
            RecordAssert.check(driver, matrix, name(), "trigger-on-insert", () -> {
                ShellRecordTarget target = driver.tableTarget(BASE);
                RecordOps.insert(target, RecordOps.record(target, "NAME", "alpha"));
                RecordAssert.equals(1L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(AUDIT)), "新增应触发审计写入");
                RecordAssert.equals("I", this.latest(driver, "ACTION"), "新增触发动作应为 I");
            });

            RecordAssert.check(driver, matrix, name(), "trigger-on-update", () -> {
                ShellRecordTarget target = driver.tableTarget(BASE);
                DBRecord record = this.firstBase(target);
                RecordOps.update(target, record, "NAME", "beta");
                RecordAssert.equals(2L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(AUDIT)), "编辑应触发审计写入");
                RecordAssert.equals("U", this.latest(driver, "ACTION"), "编辑触发动作应为 U");
                RecordAssert.equals("beta", this.latest(driver, "NAME"), "审计应记录新值");
            });

            RecordAssert.check(driver, matrix, name(), "trigger-on-delete", () -> {
                ShellRecordTarget target = driver.tableTarget(BASE);
                RecordOps.delete(target, this.firstBase(target));
                RecordAssert.equals(3L, driver.count("SELECT COUNT(*) AS v FROM "
                        + driver.qualified(AUDIT)), "删除应触发审计写入");
                RecordAssert.equals("D", this.latest(driver, "ACTION"), "删除触发动作应为 D");
                RecordAssert.equals("beta", this.latest(driver, "NAME"), "删除审计应记录旧值");
            });
        } finally {
            this.dropAll(driver);
        }
    }

    /**
     * 按方言创建 INSERT/UPDATE/DELETE 触发器。
     */
    private void createTriggers(RecordDriver driver) {
        if ("sqlite".equals(driver.id())) {
            driver.exec("CREATE TRIGGER \"QA_TRG_I\" AFTER INSERT ON " + driver.qualified(BASE)
                    + " BEGIN INSERT INTO " + driver.qualified(AUDIT)
                    + "(\"ACTION\",\"NAME\") VALUES('I',NEW.\"NAME\"); END");
            driver.exec("CREATE TRIGGER \"QA_TRG_U\" AFTER UPDATE ON " + driver.qualified(BASE)
                    + " BEGIN INSERT INTO " + driver.qualified(AUDIT)
                    + "(\"ACTION\",\"NAME\") VALUES('U',NEW.\"NAME\"); END");
            driver.exec("CREATE TRIGGER \"QA_TRG_D\" AFTER DELETE ON " + driver.qualified(BASE)
                    + " BEGIN INSERT INTO " + driver.qualified(AUDIT)
                    + "(\"ACTION\",\"NAME\") VALUES('D',OLD.\"NAME\"); END");
            return;
        }
        String schema = driver.db().schema();
        driver.exec("CREATE FUNCTION \"" + schema + "\".qa_trigger_fn() RETURNS trigger AS $qa$\n"
                + "BEGIN\n"
                + "  IF (TG_OP = 'DELETE') THEN\n"
                + "    INSERT INTO " + driver.qualified(AUDIT)
                + "(\"ACTION\",\"NAME\") VALUES('D', OLD.\"NAME\");\n"
                + "    RETURN OLD;\n"
                + "  END IF;\n"
                + "  INSERT INTO " + driver.qualified(AUDIT)
                + "(\"ACTION\",\"NAME\") VALUES(CASE TG_OP WHEN 'INSERT' THEN 'I' ELSE 'U' END, NEW.\"NAME\");\n"
                + "  RETURN NEW;\n"
                + "END;\n"
                + "$qa$ LANGUAGE plpgsql");
        driver.exec("CREATE TRIGGER \"QA_TRG\" AFTER INSERT OR UPDATE OR DELETE ON "
                + driver.qualified(BASE)
                + " FOR EACH ROW " + driver.triggerExecuteKeyword() + " \"" + schema + "\".qa_trigger_fn()");
    }

    /**
     * 清理触发器、函数与夹具表。
     */
    private void dropAll(RecordDriver driver) {
        if ("sqlite".equals(driver.id())) {
            driver.exec("DROP TRIGGER IF EXISTS \"QA_TRG_I\"");
            driver.exec("DROP TRIGGER IF EXISTS \"QA_TRG_U\"");
            driver.exec("DROP TRIGGER IF EXISTS \"QA_TRG_D\"");
        } else if (driver.supportsSqlTrigger()) {
            String schema = driver.db().schema();
            try {
                driver.exec("DROP TRIGGER IF EXISTS \"QA_TRG\" ON " + driver.qualified(BASE));
            } catch (RuntimeException ignored) {
                // 基表尚不存在时 openGauss 的 DROP TRIGGER IF EXISTS ... ON 仍会报错，清理阶段忽略
            }
            driver.exec("DROP FUNCTION IF EXISTS \"" + schema + "\".qa_trigger_fn()");
        }
        driver.dropTable(BASE);
        driver.dropTable(AUDIT);
    }

    /**
     * 最新一条审计记录的指定列。
     */
    private String latest(RecordDriver driver, String column) {
        return driver.scalar("SELECT \"" + column + "\" AS v FROM " + driver.qualified(AUDIT)
                + " ORDER BY \"ID\" DESC LIMIT 1");
    }

    /**
     * 取基表第一条记录（保留属性用于编辑/删除）。
     */
    private DBRecord firstBase(ShellRecordTarget target) {
        List<DBRecord> records = RecordOps.page(target, 0, 10, List.of()).dataList();
        if (records.isEmpty()) {
            throw new AssertionError("基表没有记录");
        }
        return records.get(0);
    }
}
