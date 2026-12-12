package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 表编辑场景（第一批）：列生命周期。
 *
 * <p>用与方言无关的写法覆盖最容易出问题的列变更链路：</p>
 * <ol>
 *   <li>建表（主键 + 普通列）+ SQL 预览断言；</li>
 *   <li>加可空列与带默认值列，回读目录确认；</li>
 *   <li>插入一行，验证默认值生效；</li>
 *   <li>改列类型与长度，回读确认结构变更；</li>
 *   <li>改列注释（方言不支持则记 SKIP）；</li>
 *   <li>删列，回读确认列消失、其余列数据保留。</li>
 * </ol>
 *
 * <p>所有结构操作都经 {@code client.createTable / alertTable}（即 UI 入口最终
 * 落到的同一层），回读走目录 API，数据行为走真实 SQL。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ColumnLifecycleScenario implements Scenario {

    private static final String NAME = "column-lifecycle";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("COL_LIFE");
        driver.dropTableIfExists(table);
        try {
            createTableWithPreview(driver, matrix, table);
            addColumns(driver, matrix, table);
            verifyDefaultAndData(driver, matrix, table);
            changeTypeAndSize(driver, matrix, table);
            changeComment(driver, matrix, table);
            dropColumnAndKeepData(driver, matrix, table);
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 建表并断言预览 SQL 含关键片段。
     */
    private void createTableWithPreview(DbDriver driver, CoverageMatrix matrix, String table) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setNullable(false);
        id.setPrimaryKey(true);
        DBColumn name = driver.newColumn("name");
        name.setType("VARCHAR");
        name.setSize(40);
        name.setNullable(true);
        List<DBColumn> columns = new ArrayList<>(List.of(id, name));
        DBTableCreateParam<?> param = driver.createParam(table, "column lifecycle", columns);

        ScenarioAssert.check(driver, matrix, NAME, "create-preview", () -> {
            String sql = driver.previewCreate(param);
            ScenarioAssert.isTrue(sql != null && !sql.isBlank(), "建表预览 SQL 为空");
            ScenarioAssert.isTrue(sql.toUpperCase().contains("CREATE TABLE"),
                    "建表预览缺少 CREATE TABLE: " + sql);
            ScenarioAssert.isTrue(sql.contains(table), "建表预览缺少表名: " + sql);
        });

        ScenarioAssert.check(driver, matrix, NAME, "create-execute", () -> {
            driver.client().createTable(param);
        });

        ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "id") != null, "回读缺少 id 列");
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "name") != null, "回读缺少 name 列");
        });
    }

    /**
     * 增加两列：可空列 + 带默认值列。
     */
    private void addColumns(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> base = new ArrayList<>(driver.readColumns(table));
        DBColumn note = driver.newColumn("note");
        note.setType("VARCHAR");
        note.setSize(60);
        note.setNullable(true);
        note.setCreated(true);
        DBColumn status = driver.newColumn("status");
        status.setType("VARCHAR");
        status.setSize(20);
        status.setNullable(true);
        status.setDefaultValue("'NEW'");
        status.setCreated(true);
        base.add(note);
        base.add(status);
        DBTableAlertParam<?> param = driver.alertParam(table, base);

        ScenarioAssert.check(driver, matrix, NAME, "add-preview", () -> {
            String sql = driver.previewAlter(param);
            ScenarioAssert.isTrue(sql != null && sql.contains("note"), "改表预览缺少新增列 note: " + sql);
            ScenarioAssert.isTrue(sql.contains("status"), "改表预览缺少新增列 status: " + sql);
        });

        ScenarioAssert.check(driver, matrix, NAME, "add-execute", () -> {
            driver.client().alertTable(param);
        });

        ScenarioAssert.check(driver, matrix, NAME, "add-readback", () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "note") != null, "回读缺少新增列 note");
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "status") != null, "回读缺少新增列 status");
        });
    }

    /**
     * 插入一行，验证 status 默认值生效，id 主键可写。
     */
    private void verifyDefaultAndData(DbDriver driver, CoverageMatrix matrix, String table) {
        ScenarioAssert.check(driver, matrix, NAME, "insert-default", () -> {
            String q = driver.quote(table);
            driver.execute("INSERT INTO " + q + "(\"id\",\"name\") VALUES (1,'alice')");
            String status = ScenarioAssert.queryString(driver,
                    "SELECT \"status\" AS \"value\" FROM " + q + " WHERE \"id\"=1");
            ScenarioAssert.isTrue("NEW".equals(status), "默认值未生效，status=" + status);
        });
    }

    /**
     * 改 name 的长度（40 → 80），回读确认。
     */
    private void changeTypeAndSize(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> base = new ArrayList<>(driver.readColumns(table));
        DBColumn name = ScenarioAssert.findColumn(base, "name");
        ScenarioAssert.isTrue(name != null, "改类型前回读缺少 name 列");
        name.setSize(80);
        DBTableAlertParam<?> param = driver.alertParam(table, base);

        ScenarioAssert.check(driver, matrix, NAME, "alter-type-preview", () -> {
            String sql = driver.previewAlter(param);
            ScenarioAssert.isTrue(sql != null && !sql.isBlank(), "改类型预览 SQL 为空");
            ScenarioAssert.isTrue(sql.toUpperCase().contains("ALTER") || sql.toUpperCase().contains("CREATE TABLE"),
                    "改类型预览 SQL 形态异常: " + sql);
        });

        ScenarioAssert.check(driver, matrix, NAME, "alter-type-execute", () -> {
            driver.client().alertTable(param);
        });

        ScenarioAssert.check(driver, matrix, NAME, "alter-type-readback", () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            DBColumn nameCol = ScenarioAssert.findColumn(loaded, "name");
            ScenarioAssert.isTrue(nameCol != null, "改类型后回读缺少 name 列");
            if (driver.supportsColumnSizeReadback()) {
                Integer size = nameCol.getSize();
                ScenarioAssert.isTrue(size != null && size == 80,
                        "改长度未生效，回读 size=" + size);
            } else {
                // SQLite 等动态类型方言不回读长度：改类型通过「重建表 + 数据保留」证明。
                String nameVal = ScenarioAssert.queryString(driver,
                        "SELECT \"name\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1");
                ScenarioAssert.isTrue("alice".equals(nameVal),
                        "改类型重建后数据丢失，name=" + nameVal);
            }
        });
    }

    /**
     * 改列注释；方言不回读注释则记 SKIP。
     */
    private void changeComment(DbDriver driver, CoverageMatrix matrix, String table) {
        if (!driver.supportsColumnComment()) {
            ScenarioAssert.skip(driver, matrix, NAME, "alter-comment",
                    driver.id() + " 目录不回读列注释");
            return;
        }
        List<DBColumn> base = new ArrayList<>(driver.readColumns(table));
        DBColumn note = ScenarioAssert.findColumn(base, "note");
        ScenarioAssert.isTrue(note != null, "改注释前回读缺少 note 列");
        note.setComment("lifecycle note");
        DBTableAlertParam<?> param = driver.alertParam(table, base);

        ScenarioAssert.check(driver, matrix, NAME, "alter-comment-execute", () -> {
            driver.client().alertTable(param);
        });

        ScenarioAssert.check(driver, matrix, NAME, "alter-comment-readback", () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            DBColumn noteCol = ScenarioAssert.findColumn(loaded, "note");
            ScenarioAssert.isTrue(noteCol != null, "改注释后回读缺少 note 列");
            ScenarioAssert.isTrue("lifecycle note".equals(noteCol.getComment()),
                    "列注释未生效，回读 comment=" + noteCol.getComment());
        });
    }

    /**
     * 删除 note 列，确认列消失且 name 数据仍在。
     */
    private void dropColumnAndKeepData(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> base = new ArrayList<>(driver.readColumns(table));
        DBColumn note = ScenarioAssert.findColumn(base, "note");
        ScenarioAssert.isTrue(note != null, "删列前回读缺少 note 列");
        note.setDeleted(true);
        DBTableAlertParam<?> param = driver.alertParam(table, base);

        ScenarioAssert.check(driver, matrix, NAME, "drop-preview", () -> {
            String sql = driver.previewAlter(param);
            ScenarioAssert.isTrue(sql != null && !sql.isBlank(), "删列预览 SQL 为空");
            ScenarioAssert.isTrue(sql.toUpperCase().contains("DROP") || sql.toUpperCase().contains("CREATE TABLE"),
                    "删列预览 SQL 形态异常: " + sql);
        });

        ScenarioAssert.check(driver, matrix, NAME, "drop-execute", () -> {
            driver.client().alertTable(param);
        });

        ScenarioAssert.check(driver, matrix, NAME, "drop-readback", () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "note") == null, "删列后 note 列仍存在");
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "name") != null, "删列后 name 列丢失");
        });

        ScenarioAssert.check(driver, matrix, NAME, "drop-data-preserved", () -> {
            String nameVal = ScenarioAssert.queryString(driver,
                    "SELECT \"name\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1");
            ScenarioAssert.isTrue("alice".equals(nameVal), "删列后数据丢失，name=" + nameVal);
        });
    }
}
