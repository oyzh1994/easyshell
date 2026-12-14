package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;

import java.util.ArrayList;
import java.util.List;

/**
 * 外键策略回显场景：把 CASCADE 外键改为 NO ACTION 后，回读必须仍是 NO ACTION。
 *
 * <p>H2 的 SCRIPT 会省略默认的 ON DELETE/UPDATE NO ACTION，若解析器把策略留空，
 * 设计页下拉会按首项 CASCADE 回显并写回模型，再次保存就把库中外键真的改成 CASCADE。
 * 本场景用「改策略 → 回读策略 → 验证约束行为」把这条链路固定进覆盖矩阵。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ForeignKeyPolicyEchoScenario implements Scenario {

    private static final String NAME = "foreign-key-policy-echo";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String parent = context.table("FK_POL_PARENT");
        String child = context.table("FK_POL_CHILD");
        driver.dropTableIfExists(child);
        driver.dropTableIfExists(parent);
        try {
            DBColumn parentId = driver.newColumn("id");
            parentId.setType("INTEGER");
            parentId.setPrimaryKey(true);
            driver.saveCreate(driver.createParam(parent, null, new ArrayList<>(List.of(parentId))));

            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            DBColumn pid = driver.newColumn("parent_id");
            pid.setType("INTEGER");
            List<DBColumn> columns = new ArrayList<>(List.of(id, pid));

            driver.execute("INSERT INTO " + driver.quote(parent) + "(\"id\") VALUES (1)");

            DBForeignKey cascade = driver.newForeignKey("fk_pol_echo", "parent_id", parent, "id", "CASCADE");
            ScenarioAssert.check(driver, matrix, NAME, "create-cascade", () ->
                    driver.saveCreate(driver.createParam(child, null, columns,
                            List.of(), List.of(), List.of(), List.of(cascade))));
            ScenarioAssert.check(driver, matrix, NAME, "readback-cascade", () -> {
                DBForeignKey loaded = ScenarioAssert.findForeignKey(driver.readForeignKeys(child), "fk_pol_echo");
                ScenarioAssert.isTrue(loaded != null, "建表后回读缺少外键 fk_pol_echo");
                ScenarioAssert.equals("CASCADE", loaded.getDeletePolicy(), "CASCADE 外键回读策略错误");
            });
            driver.execute("INSERT INTO " + driver.quote(child) + "(\"id\",\"parent_id\") VALUES (1,1)");

            // 与 UI 改策略一致：删旧建新，新外键显式 NO ACTION。
            ScenarioAssert.check(driver, matrix, NAME, "change-to-no-action", () -> {
                List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(child));
                DBForeignKey old = ScenarioAssert.findForeignKey(fks, "fk_pol_echo");
                ScenarioAssert.isTrue(old != null, "改策略前回读缺少外键");
                if (old != null) {
                    old.setDeleted(true);
                }
                fks.add(driver.newForeignKey("fk_pol_echo", "parent_id", parent, "id", "NO ACTION"));
                driver.saveAlter(driver.alertParam(child, columns, List.of(), List.of(), List.of(), fks), child);
            });
            ScenarioAssert.check(driver, matrix, NAME, "readback-no-action", () -> {
                DBForeignKey loaded = ScenarioAssert.findForeignKey(driver.readForeignKeys(child), "fk_pol_echo");
                ScenarioAssert.isTrue(loaded != null, "改策略后回读缺少外键 fk_pol_echo");
                ScenarioAssert.equals("NO ACTION", loaded.getDeletePolicy(), "NO ACTION 外键删除策略回错误成 CASCADE");
                ScenarioAssert.equals("NO ACTION", loaded.getUpdatePolicy(), "未声明的更新策略应回读 H2 默认 NO ACTION");
            });
            ScenarioAssert.check(driver, matrix, NAME, "no-action-behavior", () ->
                    ScenarioAssert.assertRejected(driver,
                            "DELETE FROM " + driver.quote(parent) + " WHERE \"id\"=1"));
        } finally {
            driver.dropTableIfExists(child);
            driver.dropTableIfExists(parent);
        }
    }
}
