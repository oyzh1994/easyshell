package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;

import java.util.ArrayList;
import java.util.List;

/**
 * 外键场景：覆盖外键新增、引用约束行为、删除策略修改（级联）、删除。
 *
 * <p>父表先建并插入主键行，子表引用之。改策略在 UI 中按对象变更处理，此处
 * 用「删旧建新」表达。SQLite 每次保存都回读全量外键传回（load→save 语义）。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ForeignKeyScenario implements Scenario {

    private static final String NAME = "foreign-key";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String parent = context.table("FK_PARENT");
        String child = context.table("FK_CHILD");
        driver.dropTableIfExists(child);
        driver.dropTableIfExists(parent);
        try {
            createParent(driver, parent);
            driver.execute("INSERT INTO " + driver.quote(parent) + "(\"id\") VALUES (1)");
            lifecycle(driver, matrix, parent, child);
        } finally {
            driver.dropTableIfExists(child);
            driver.dropTableIfExists(parent);
        }
    }

    private void createParent(DbDriver driver, String parent) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        driver.saveCreate(driver.createParam(parent, null, new ArrayList<>(List.of(id))));
    }

    private List<DBColumn> childColumns(DbDriver driver) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        DBColumn pid = driver.newColumn("parent_id");
        pid.setType("INTEGER");
        return new ArrayList<>(List.of(id, pid));
    }

    private void lifecycle(DbDriver driver, CoverageMatrix matrix, String parent, String child) {
        List<DBColumn> columns = childColumns(driver);
        DBForeignKey fk = driver.newForeignKey("fk_child_parent", "parent_id", parent, "id", "NO ACTION");

        ScenarioAssert.check(driver, matrix, NAME, "create-execute", () ->
                driver.saveCreate(driver.createParam(child, null, columns,
                        List.of(), List.of(), List.of(), List.of(fk))));
        ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
            List<DBForeignKey> loaded = driver.readForeignKeys(child);
            ScenarioAssert.isTrue(ScenarioAssert.findForeignKey(loaded, "fk_child_parent") != null,
                    "建表后回读缺少外键 fk_child_parent");
        });

        // 引用约束：合法父键可插入，非法父键被拒。
        ScenarioAssert.check(driver, matrix, NAME, "reference-behavior", () -> {
            String q = driver.quote(child);
            ScenarioAssert.assertAccepted(driver,
                    "INSERT INTO " + q + "(\"id\",\"parent_id\") VALUES (1,1)");
            ScenarioAssert.assertRejected(driver,
                    "INSERT INTO " + q + "(\"id\",\"parent_id\") VALUES (2,99999)");
        });

        // 改删除策略：删除 NO ACTION 外键，新建 CASCADE 外键。
        ScenarioAssert.check(driver, matrix, NAME, "change-policy-execute", () -> {
            List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(child));
            DBForeignKey old = ScenarioAssert.findForeignKey(fks, "fk_child_parent");
            ScenarioAssert.isTrue(old != null, "改策略前回读缺少外键");
            if (old != null) {
                old.setDeleted(true);
            }
            fks.add(driver.newForeignKey("fk_child_parent_cascade", "parent_id", parent, "id", "CASCADE"));
            driver.saveAlter(driver.alertParam(child, columns, List.of(), List.of(), List.of(), fks), child);
        });
        ScenarioAssert.check(driver, matrix, NAME, "change-policy-behavior", () -> {
            List<DBForeignKey> loaded = driver.readForeignKeys(child);
            ScenarioAssert.isTrue(ScenarioAssert.findForeignKey(loaded, "fk_child_parent_cascade") != null,
                    "改策略后回读缺少级联外键");
            String pq = driver.quote(parent);
            long before = ScenarioAssert.queryLong(driver,
                    "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(child));
            driver.execute("DELETE FROM " + pq + " WHERE \"id\"=1");
            long after = ScenarioAssert.queryLong(driver,
                    "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(child));
            ScenarioAssert.equals(before - 1, after, "CASCADE 删除父行未级联删除子行");
        });

        // 删除外键：删后非法父键可插入。
        ScenarioAssert.check(driver, matrix, NAME, "drop-execute", () -> {
            driver.execute("INSERT INTO " + driver.quote(parent) + "(\"id\") VALUES (2)");
            List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(child));
            DBForeignKey target = ScenarioAssert.findForeignKey(fks, "fk_child_parent_cascade");
            ScenarioAssert.isTrue(target != null, "删外键前回读缺少级联外键");
            if (target != null) {
                target.setDeleted(true);
            }
            driver.saveAlter(driver.alertParam(child, columns, List.of(), List.of(), List.of(), fks), child);
        });
        ScenarioAssert.check(driver, matrix, NAME, "drop-behavior", () -> {
            ScenarioAssert.isTrue(driver.readForeignKeys(child).stream()
                            .noneMatch(item -> "fk_child_parent_cascade".equalsIgnoreCase(item.getName())),
                    "删外键后仍存在 fk_child_parent_cascade");
            ScenarioAssert.assertAccepted(driver,
                    "INSERT INTO " + driver.quote(child) + "(\"id\",\"parent_id\") VALUES (9,99999)");
        });
    }
}
