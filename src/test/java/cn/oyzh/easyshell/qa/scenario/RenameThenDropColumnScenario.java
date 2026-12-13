package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 表编辑场景：同一次保存里把列改名后立即删除。
 *
 * <p>用户实测 Oracle：t1_id → t1_id1（改名未单独保存）后再删除，
 * 旧生成器按模型里的新名生成 {@code DROP COLUMN "t1_id1"}，而库里仍是
 * t1_id，报 ORA-00904 "t1_id1": 标识符无效。未保存的改名不应进入任何 DDL，
 * 删除必须按库中仍存在的原名执行。</p>
 *
 * <p>此场景通过真实 client 保存并回读目录，验证改名+删除的整条链路：</p>
 * <ol>
 *   <li>建表并插一行；</li>
 *   <li>同一列对象上 setName + setDeleted，生成预览不得出现新名；</li>
 *   <li>真实 alertTable 保存成功；</li>
 *   <li>回读旧名与新名都消失，主键列与行数据仍在。</li>
 * </ol>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class RenameThenDropColumnScenario implements Scenario {

    private static final String NAME = "rename-then-drop-column";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("RENAME_DROP");
        driver.dropTableIfExists(table);
        try {
            createAndInsert(driver, matrix, table);
            renameThenDrop(driver, matrix, table);
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 建表并插入一行，返回可继续编辑的列集合。
     */
    private List<DBColumn> createAndInsert(DbDriver driver, CoverageMatrix matrix, String table) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        DBColumn note = driver.newColumn("note");
        note.setType("VARCHAR");
        note.setSize(40);
        note.setNullable(true);
        List<DBColumn> columns = new ArrayList<>(List.of(id, note));
        driver.saveCreate(driver.createParam(table, null, columns));
        ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "id") != null, "建表后缺少 id");
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "note") != null, "建表后缺少 note");
        });
        ScenarioAssert.check(driver, matrix, NAME, "insert", () -> {
            driver.execute("INSERT INTO " + driver.quote(table) + "(\"id\",\"note\") VALUES (1,'keep')");
        });
        return new ArrayList<>(driver.readColumns(table));
    }

    /**
     * 同一列对象上改名并删除：预览与真实保存都不得使用未保存的新名。
     */
    private void renameThenDrop(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> base = new ArrayList<>(driver.readColumns(table));
        DBColumn note = ScenarioAssert.findColumn(base, "note");
        ScenarioAssert.isTrue(note != null, "改名删除前回读缺少 note 列");
        note.setName("note_new");
        note.setDeleted(true);
        DBTableAlertParam<?> param = driver.alertParam(table, base);

        ScenarioAssert.check(driver, matrix, NAME, "preview-no-new-name", () -> {
            String sql = driver.previewAlter(param);
            ScenarioAssert.isTrue(sql != null && !sql.isBlank(), "改名后删除的预览 SQL 为空");
            ScenarioAssert.isTrue(!sql.contains("note_new"),
                    "未保存的新列名不得进入删列 DDL: " + sql);
        });

        ScenarioAssert.check(driver, matrix, NAME, "alter-execute", () -> {
            driver.saveAlter(param, table);
        });

        ScenarioAssert.check(driver, matrix, NAME, "alter-readback", () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "note") == null,
                    "改名后删除：旧名 note 仍存在");
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "note_new") == null,
                    "改名后删除：新名 note_new 被建出");
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "id") != null,
                    "改名后删除：主键列 id 丢失");
        });

        ScenarioAssert.check(driver, matrix, NAME, "data-preserved", () -> {
            // note 列已删除，用保留的主键列证明行本身仍在。
            ScenarioAssert.equals("1", ScenarioAssert.queryString(driver,
                    "SELECT \"id\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1"),
                    "改名后删除：行数据丢失");
        });
    }
}
