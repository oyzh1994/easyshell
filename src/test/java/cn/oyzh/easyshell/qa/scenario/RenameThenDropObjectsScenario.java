package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.List;

/**
 * 表编辑场景：同一次保存里把索引/触发器/检查/外键改名后立即删除。
 *
 * <p>列的同类问题（Oracle ORA-00904）已由 {@link RenameThenDropColumnScenario}
 * 覆盖；这四类对象历史上各自使用 originalName 删除，本场景把它们纳入同一
 * 真库链路，防止后续改动退化为「按未保存的新名 DROP」：</p>
 * <ol>
 *   <li>建表时带上索引、检查、外键、触发器；</li>
 *   <li>回读对象后同时 setName(新名) + setDeleted；</li>
 *   <li>预览不得出现新名，真实 client 保存成功；</li>
 *   <li>回读旧名与新名都消失，表仍可用。</li>
 * </ol>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class RenameThenDropObjectsScenario implements Scenario {

    private static final String NAME = "rename-then-drop-objects";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        renameThenDropIndex(driver, matrix, context.table("RD_IDX"));
        renameThenDropCheck(driver, matrix, context.table("RD_CHK"));
        renameThenDropTrigger(driver, matrix, context.table("RD_TRG"), context.table("RD_TRG_LOG"));
        renameThenDropForeignKey(driver, matrix,
                context.table("RD_FK_PARENT"), context.table("RD_FK_CHILD"));
    }

    /**
     * 建表并返回一个带 id 主键 + name 列的可编辑列集合。
     */
    private List<DBColumn> columns(DbDriver driver) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        DBColumn name = driver.newColumn("name");
        name.setType("VARCHAR");
        name.setSize(40);
        name.setNullable(true);
        return new ArrayList<>(List.of(id, name));
    }

    /**
     * 通用断言：预览不含新名，保存成功，回读旧/新名都消失。
     */
    private void assertRenamedThenDropped(DbDriver driver, CoverageMatrix matrix, String table,
                                          String step, DBTableAlertParam<?> param,
                                          String oldName, String newName,
                                          java.util.function.BooleanSupplier oldExists,
                                          java.util.function.BooleanSupplier newExists) {
        ScenarioAssert.check(driver, matrix, NAME, step + "-preview", () -> {
            String sql = driver.previewAlter(param);
            ScenarioAssert.isTrue(sql != null && !sql.isBlank(), step + " 预览 SQL 为空");
            ScenarioAssert.isTrue(!sql.contains(newName),
                    step + " 未保存的新名不得进入 DDL: " + sql);
        });
        ScenarioAssert.check(driver, matrix, NAME, step + "-execute", () -> {
            driver.saveAlter(param, table);
        });
        ScenarioAssert.check(driver, matrix, NAME, step + "-readback", () -> {
            ScenarioAssert.isTrue(!oldExists.getAsBoolean(), step + " 旧名 " + oldName + " 仍存在");
            ScenarioAssert.isTrue(!newExists.getAsBoolean(), step + " 新名 " + newName + " 被建出");
        });
    }

    private void renameThenDropIndex(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> columns = columns(driver);
            DBIndex index = driver.newIndex(table, "idx_name", "name", false);
            driver.saveCreate(driver.createParam(table, null, columns,
                    List.of(index), List.of(), List.of(), List.of()));
            ScenarioAssert.check(driver, matrix, NAME, "idx-create-readback", () ->
                    ScenarioAssert.isTrue(
                            ScenarioAssert.findIndex(driver.readIndexes(table), "idx_name") != null,
                            "建表后回读缺少 idx_name"));

            List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
            DBIndex target = ScenarioAssert.findIndex(indexes, "idx_name");
            ScenarioAssert.isTrue(target != null, "改名删除前回读缺少 idx_name");
            if (target != null) {
                target.setName("idx_name_new");
                target.setDeleted(true);
            }
            DBTableAlertParam<?> param = driver.alertParam(table, columns, indexes,
                    List.of(), List.of(), List.of());
            assertRenamedThenDropped(driver, matrix, table, "idx", param, "idx_name", "idx_name_new",
                    () -> ScenarioAssert.findIndex(driver.readIndexes(table), "idx_name") != null,
                    () -> ScenarioAssert.findIndex(driver.readIndexes(table), "idx_name_new") != null);
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    private void renameThenDropCheck(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> columns = columns(driver);
            DBCheck check = driver.newCheck("chk_name", "\"name\" IS NOT NULL");
            driver.saveCreate(driver.createParam(table, null, columns,
                    List.of(), List.of(), List.of(check), List.of()));
            ScenarioAssert.check(driver, matrix, NAME, "chk-create-readback", () ->
                    ScenarioAssert.isTrue(
                            ScenarioAssert.findCheck(driver.readChecks(table), "chk_name") != null,
                            "建表后回读缺少 chk_name"));

            List<DBCheck> checks = new ArrayList<>(driver.readChecks(table));
            DBCheck target = ScenarioAssert.findCheck(checks, "chk_name");
            ScenarioAssert.isTrue(target != null, "改名删除前回读缺少 chk_name");
            if (target != null) {
                target.setName("chk_name_new");
                target.setDeleted(true);
            }
            DBTableAlertParam<?> param = driver.alertParam(table, columns,
                    List.of(), List.of(), checks, List.of());
            assertRenamedThenDropped(driver, matrix, table, "chk", param, "chk_name", "chk_name_new",
                    () -> ScenarioAssert.findCheck(driver.readChecks(table), "chk_name") != null,
                    () -> ScenarioAssert.findCheck(driver.readChecks(table), "chk_name_new") != null);
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    private void renameThenDropTrigger(DbDriver driver, CoverageMatrix matrix, String table, String log) {
        driver.dropTableIfExists(table);
        driver.dropTableIfExists(log);
        try {
            DBColumn event = driver.newColumn("event");
            event.setType("VARCHAR");
            event.setSize(20);
            driver.saveCreate(driver.createParam(log, null, new ArrayList<>(List.of(event))));

            List<DBColumn> columns = columns(driver);
            DBTrigger trigger = driver.newTrigger(table, "trg_rd", "AFTER INSERT",
                    driver.triggerBody(log, "RD"));
            driver.saveCreate(driver.createParam(table, null, columns,
                    List.of(), List.of(trigger), List.of(), List.of()));
            ScenarioAssert.check(driver, matrix, NAME, "trg-create-readback", () ->
                    ScenarioAssert.isTrue(
                            ScenarioAssert.findTrigger(driver.readTriggers(table), "trg_rd") != null,
                            "建表后回读缺少 trg_rd"));

            List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(table));
            DBTrigger target = ScenarioAssert.findTrigger(triggers, "trg_rd");
            ScenarioAssert.isTrue(target != null, "改名删除前回读缺少 trg_rd");
            if (target != null) {
                target.setName("trg_rd_new");
                target.setDeleted(true);
            }
            DBTableAlertParam<?> param = driver.alertParam(table, columns,
                    List.of(), triggers, List.of(), List.of());
            assertRenamedThenDropped(driver, matrix, table, "trg", param, "trg_rd", "trg_rd_new",
                    () -> ScenarioAssert.findTrigger(driver.readTriggers(table), "trg_rd") != null,
                    () -> ScenarioAssert.findTrigger(driver.readTriggers(table), "trg_rd_new") != null);
        } finally {
            driver.dropTableIfExists(table);
            driver.dropTableIfExists(log);
        }
    }

    private void renameThenDropForeignKey(DbDriver driver, CoverageMatrix matrix,
                                          String parent, String child) {
        driver.dropTableIfExists(child);
        driver.dropTableIfExists(parent);
        try {
            DBColumn parentId = driver.newColumn("id");
            parentId.setType("INTEGER");
            parentId.setPrimaryKey(true);
            driver.saveCreate(driver.createParam(parent, null, new ArrayList<>(List.of(parentId))));

            List<DBColumn> columns = columns(driver);
            DBForeignKey fk = driver.newForeignKey("fk_rd", "id", parent, "id", "NO ACTION");
            driver.saveCreate(driver.createParam(child, null, columns,
                    List.of(), List.of(), List.of(), List.of(fk)));
            ScenarioAssert.check(driver, matrix, NAME, "fk-create-readback", () ->
                    ScenarioAssert.isTrue(
                            ScenarioAssert.findForeignKey(driver.readForeignKeys(child), "fk_rd") != null,
                            "建表后回读缺少 fk_rd"));

            List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(child));
            DBForeignKey target = ScenarioAssert.findForeignKey(fks, "fk_rd");
            ScenarioAssert.isTrue(target != null, "改名删除前回读缺少 fk_rd");
            if (target != null) {
                target.setName("fk_rd_new");
                target.setDeleted(true);
            }
            DBTableAlertParam<?> param = driver.alertParam(child, columns,
                    List.of(), List.of(), List.of(), fks);
            assertRenamedThenDropped(driver, matrix, child, "fk", param, "fk_rd", "fk_rd_new",
                    () -> ScenarioAssert.findForeignKey(driver.readForeignKeys(child), "fk_rd") != null,
                    () -> ScenarioAssert.findForeignKey(driver.readForeignKeys(child), "fk_rd_new") != null);
        } finally {
            driver.dropTableIfExists(child);
            driver.dropTableIfExists(parent);
        }
    }
}
