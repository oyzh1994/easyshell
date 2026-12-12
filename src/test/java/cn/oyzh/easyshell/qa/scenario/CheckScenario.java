package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * 检查约束场景：覆盖检查新增、约束行为、改定义（收紧边界）、删除。
 *
 * <p>H2 走 param 的 checks 集合，SQLite 走表级 constraints，差异由适配器封装。
 * 改定义用「删旧建新」表达，与 UI 保存一致。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class CheckScenario implements Scenario {

    private static final String NAME = "check";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("CHK_AGE");
        driver.dropTableIfExists(table);
        try {
            lifecycle(driver, matrix, table);
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    private List<DBColumn> columns(DbDriver driver) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        DBColumn age = driver.newColumn("age");
        age.setType("INTEGER");
        return new ArrayList<>(List.of(id, age));
    }

    private void lifecycle(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> columns = columns(driver);
        DBCheck check = driver.newCheck("chk_age_positive", "\"age\" > 0");

        ScenarioAssert.check(driver, matrix, NAME, "create-execute", () ->
                driver.saveCreate(driver.createParam(table, null, columns,
                        List.of(), List.of(), List.of(check), List.of())));
        ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
            List<DBCheck> loaded = driver.readChecks(table);
            ScenarioAssert.isTrue(ScenarioAssert.findCheck(loaded, "chk_age_positive") != null,
                    "建表后回读缺少检查约束 chk_age_positive");
        });

        // 约束行为：正数可插入，零/负数被拒。
        ScenarioAssert.check(driver, matrix, NAME, "constraint-behavior", () -> {
            String q = driver.quote(table);
            ScenarioAssert.assertAccepted(driver,
                    "INSERT INTO " + q + "(\"id\",\"age\") VALUES (1,5)");
            ScenarioAssert.assertRejected(driver,
                    "INSERT INTO " + q + "(\"id\",\"age\") VALUES (2,0)");
        });

        // 改定义：收紧为 age > 10。先清理不满足新约束的旧数据，
        // 否则重建表/ALTER 时现存 age=5 会违反新约束（与 UI 需先处理数据一致）。
        ScenarioAssert.check(driver, matrix, NAME, "change-definition-execute", () -> {
            driver.execute("DELETE FROM " + driver.quote(table) + " WHERE \"age\" <= 10");
            List<DBCheck> checks = new ArrayList<>(driver.readChecks(table));
            DBCheck old = ScenarioAssert.findCheck(checks, "chk_age_positive");
            ScenarioAssert.isTrue(old != null, "改定义前回读缺少检查约束");
            if (old != null) {
                old.setDeleted(true);
            }
            checks.add(driver.newCheck("chk_age_gt10", "\"age\" > 10"));
            driver.saveAlter(driver.alertParam(table, columns, List.of(), List.of(), checks, List.of()), table);
        });
        ScenarioAssert.check(driver, matrix, NAME, "change-definition-behavior", () -> {
            String q = driver.quote(table);
            ScenarioAssert.isTrue(ScenarioAssert.findCheck(driver.readChecks(table), "chk_age_gt10") != null,
                    "改定义后回读缺少 chk_age_gt10");
            ScenarioAssert.assertRejected(driver,
                    "INSERT INTO " + q + "(\"id\",\"age\") VALUES (3,5)");
            ScenarioAssert.assertAccepted(driver,
                    "INSERT INTO " + q + "(\"id\",\"age\") VALUES (4,20)");
        });

        // 删除检查约束：删后原被拒的值可插入。
        ScenarioAssert.check(driver, matrix, NAME, "drop-execute", () -> {
            List<DBCheck> checks = new ArrayList<>(driver.readChecks(table));
            DBCheck target = ScenarioAssert.findCheck(checks, "chk_age_gt10");
            ScenarioAssert.isTrue(target != null, "删检查约束前回读缺少 chk_age_gt10");
            if (target != null) {
                target.setDeleted(true);
            }
            driver.saveAlter(driver.alertParam(table, columns, List.of(), List.of(), checks, List.of()), table);
        });
        ScenarioAssert.check(driver, matrix, NAME, "drop-behavior", () -> {
            ScenarioAssert.isTrue(driver.readChecks(table).stream()
                            .noneMatch(c -> "chk_age_gt10".equalsIgnoreCase(c.getName())),
                    "删检查约束后仍存在 chk_age_gt10");
            ScenarioAssert.assertAccepted(driver,
                    "INSERT INTO " + driver.quote(table) + "(\"id\",\"age\") VALUES (5,-1)");
        });
    }
}
