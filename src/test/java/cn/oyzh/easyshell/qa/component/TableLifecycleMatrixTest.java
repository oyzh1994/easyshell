package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbySchema;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSchema;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.derby.ShellDerbyTreeView;
import cn.oyzh.easyshell.trees.derby.schema.ShellDerbySchemaTreeItem;
import cn.oyzh.easyshell.trees.derby.table.ShellDerbyTableTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.ShellHsqldbTreeView;
import cn.oyzh.easyshell.trees.hsqldb.schema.ShellHsqldbSchemaTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.table.ShellHsqldbTableTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTableTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.application.Platform;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.db.table.ShellTableTarget;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 组件生命周期矩阵 · 表对象。
 *
 * <p>从 UI 层出发：表设计页构建新增/改表参数，数据库树节点触发删除/重命名/克隆；
 * 每个操作后用真实目录与数据回读验证，而不是只检查 SQL 是否生成。</p>
 *
 * <p>弹窗（确认删除、输入名称、遮罩）无法在无头环境稳定驱动，因此直接调用同一个
 * 树节点上承载菜单动作的 protected 业务方法，与设计页保存跳过弹窗外壳的既有做法一致。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TableLifecycleMatrixTest {

    private static final String TABLE = "QA_COMP_TABLE";
    private static final String RENAMED = "QA_COMP_TABLE_RENAMED";
    private static final String CLONE_STRUCT = "QA_COMP_CLONE_STRUCT";
    private static final String CLONE_DATA = "QA_COMP_CLONE_DATA";
    private static final String CREATED = "QA_COMP_CREATED";
    private static final String COMPLEX = "QA_COMP_COMPLEX";
    private static final String COMPLEX_CLONE = "QA_COMP_COMPLEX_CLONE";

    @BeforeClass
    public static void startJavaFx() {
        ShellJdbcDriverContext.initialize();
        JavaFxToolkitSupport.ensureStarted();
    }

    private DbDriver driver;
    private UiContext ui;
    private String lastAlterPreview;

    @After
    public void tearDown() {
        if (this.ui != null) {
            this.ui.close();
            this.ui = null;
        }
        if (this.driver != null) {
            this.driver.close();
            this.driver = null;
        }
    }

    @Test
    public void tableLifecycleMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver())) {
            this.driver = d;
            d.open();
            this.cleanup();
            this.ui = new UiContext(d);
            try {
                this.runScenarios(d, matrix);
            } finally {
                this.ui.close();
                this.ui = null;
                this.cleanup();
                d.close();
                this.driver = null;
            }
        }
        System.out.println(matrix.render());
        assertFalse("表生命周期矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private void runScenarios(DbDriver d, CoverageMatrix matrix) throws Throwable {
        String id = d.id();
        this.prepareSourceTable(d);

        ScenarioAssert.check(d, matrix, "table-ui-menu-wiring", "树节点菜单包含设计/重命名/删除/双克隆入口", () -> {
            TreeTableHandle handle = this.ui.tableHandle(TABLE, "QA_UNUSED_CLONE");
            List<MenuItem> items = runOnFx(handle::getMenuItems);
            assertTrue("表节点菜单为空", items != null && !items.isEmpty());
            long cloneMenus = items.stream().filter(Menu.class::isInstance).count();
            assertTrue("表节点缺少克隆子菜单: " + items.size(), cloneMenus >= 1);
            Menu cloneMenu = (Menu) items.stream().filter(Menu.class::isInstance).findFirst().orElseThrow();
            assertTrue("克隆菜单缺少带数据/仅结构两个入口: " + cloneMenu.getItems().size(),
                    cloneMenu.getItems().size() >= 2);
        });

        ScenarioAssert.check(d, matrix, "table-clone-structure", "仅结构克隆建表且不带历史数据", () -> {
            TreeTableHandle handle = this.ui.tableHandle(TABLE, CLONE_STRUCT);
            runOnFx(() -> {
                handle.uiClone(false);
                return null;
            });
            assertTrue("仅结构克隆未建表", exists(d, CLONE_STRUCT));
            assertFalse("仅结构克隆不应带数据", count(d, CLONE_STRUCT) > 0);
            List<DBColumn> source = d.readColumns(TABLE);
            List<DBColumn> cloned = d.readColumns(CLONE_STRUCT);
            assertTrue("克隆表字段数不一致: " + source.size() + " vs " + cloned.size(),
                    source.size() == cloned.size());
            for (DBColumn c : source) {
                DBColumn other = ScenarioAssert.findColumn(cloned, c.getName());
                assertTrue("克隆表缺少字段 " + c.getName(), other != null);
                if (c.isPrimaryKey()) {
                    assertTrue("克隆表字段主键标记丢失: " + c.getName(), other.isPrimaryKey());
                }
            }
        });

        ScenarioAssert.check(d, matrix, "table-clone-with-data", "带数据克隆保留行数与字段值", () -> {
            TreeTableHandle handle = this.ui.tableHandle(TABLE, CLONE_DATA);
            runOnFx(() -> {
                handle.uiClone(true);
                return null;
            });
            assertTrue("带数据克隆未建表", exists(d, CLONE_DATA));
            ScenarioAssert.equals(count(d, TABLE), count(d, CLONE_DATA), "克隆后行数不一致");
            Object name = scalar(d, "SELECT \"NAME\" AS \"V\" FROM \"" + CLONE_DATA + "\" WHERE \"ID\"=1");
            ScenarioAssert.equals("中文-😀", name, "克隆后中文字段值丢失");
            Object memo = scalar(d, "SELECT \"MEMO\" AS \"V\" FROM \"" + CLONE_DATA + "\" WHERE \"ID\"=2");
            ScenarioAssert.equals(null, memo, "克隆后 NULL 值被改写");
        });

        ScenarioAssert.check(d, matrix, "table-clone-complex-structure", "克隆带索引与检查约束的表", () -> {
            this.prepareComplexTable(d);
            TreeTableHandle handle = this.ui.tableHandle(COMPLEX, COMPLEX_CLONE);
            runOnFx(() -> {
                handle.uiClone(true);
                return null;
            });
            assertTrue("复杂表克隆未建表", exists(d, COMPLEX_CLONE));
            ScenarioAssert.equals(2L, count(d, COMPLEX_CLONE), "复杂表克隆行数不一致");
            assertTrue("克隆表索引丢失: " + d.readIndexes(COMPLEX_CLONE),
                    !d.readIndexes(COMPLEX_CLONE).isEmpty());
            assertTrue("克隆表检查约束丢失: " + d.readChecks(COMPLEX_CLONE),
                    !d.readChecks(COMPLEX_CLONE).isEmpty());
            assertTrue("克隆表检查约束未生效", !d.executeResult(
                    "INSERT INTO \"" + COMPLEX_CLONE + "\" (\"ID\", \"QTY\") VALUES (4, -2)").isSuccess());
        });

        ScenarioAssert.check(d, matrix, "table-rename", "树节点重命名保留表数据与字段", () -> {
            TreeTableHandle handle = this.ui.tableHandle(TABLE, "QA_UNUSED_RENAME");
            runOnFx(() -> {
                handle.uiRename(TABLE, RENAMED);
                return null;
            });
            assertFalse("重命名后旧表仍存在", exists(d, TABLE));
            assertTrue("重命名后新表不存在", exists(d, RENAMED));
            ScenarioAssert.equals(3L, count(d, RENAMED), "重命名后行数变化");
            assertTrue("重命名后字段丢失",
                    ScenarioAssert.findColumn(d.readColumns(RENAMED), "MEMO") != null);
        });

        ScenarioAssert.check(d, matrix, "table-drop", "树节点删除表后目录与数据都消失", () -> {
            TreeTableHandle handle = this.ui.tableHandle(RENAMED, "QA_UNUSED_DROP");
            runOnFx(() -> {
                handle.uiDrop();
                return null;
            });
            assertFalse("删除后表仍存在", exists(d, RENAMED));
        });

        ScenarioAssert.check(d, matrix, "table-create-from-design", "设计页新增表落库并可写入数据", () -> {
            this.createFromDesignUnchecked(CREATED);
            assertTrue("设计页新增表未落库", exists(d, CREATED));
            List<DBColumn> columns = d.readColumns(CREATED);
            assertTrue("设计页新增表字段数不正确: " + columns.size(), columns.size() >= 2);
            assertTrue("设计页新增表缺少 ID",
                    ScenarioAssert.findColumn(columns, "ID") != null);
            d.execute("INSERT INTO \"" + CREATED + "\" (\"ID\", \"NAME\") VALUES (9, 'ui-created')");
            ScenarioAssert.equals("ui-created",
                    scalar(d, "SELECT \"NAME\" AS \"V\" FROM \"" + CREATED + "\" WHERE \"ID\"=9"),
                    "设计页新增表写入回读失败");
        });

        ScenarioAssert.check(d, matrix, "table-alter-content-from-design", "设计页改字段长度与空值约束后数据保持", () -> {
            DBTableAlertParam<?> param = this.alterFromDesignUnchecked(CREATED);
            assertTrue("改表参数为空", param != null);
            runOnFx(() -> {
                ((ShellTableTarget) this.ui.scopeItem)
                        .alterTableDesign(CREATED, param);
                return null;
            });
            List<DBColumn> columns = d.readColumns(CREATED);
            DBColumn name = ScenarioAssert.findColumn(columns, "NAME");
            assertTrue("改表后 NAME 字段丢失", name != null);
            if (d.supportsColumnSizeReadback()) {
                assertTrue("设计页预览 SQL 未反映字段长度: " + this.lastAlterPreview,
                        this.lastAlterPreview != null && this.lastAlterPreview.toUpperCase().contains("(80)"));
                ScenarioAssert.equals(80, name.getSize(), "设计页字段长度未落库");
            } else {
                ScenarioAssert.skip(d, matrix, "table-alter-content-from-design",
                        "length-readback", "方言目录不回读 VARCHAR 长度，改用空值约束行为验证");
                d.execute("INSERT INTO \"" + CREATED + "\" (\"ID\", \"NAME\") VALUES (10, NULL)");
                ScenarioAssert.equals(null,
                        scalar(d, "SELECT \"NAME\" AS \"V\" FROM \"" + CREATED + "\" WHERE \"ID\"=10"),
                        "设计页放宽非空约束未落库");
            }
            ScenarioAssert.equals("ui-created",
                    scalar(d, "SELECT \"NAME\" AS \"V\" FROM \"" + CREATED + "\" WHERE \"ID\"=9"),
                    "改表后历史数据被改写");
        });

        ScenarioAssert.check(d, matrix, "table-clone-after-alter", "克隆改表后的表保留新结构与数据", () -> {
            TreeTableHandle handle = this.ui.tableHandle(CREATED, "QA_COMP_CLONE_AFTER_ALTER");
            runOnFx(() -> {
                handle.uiClone(true);
                return null;
            });
            assertTrue("改表后克隆未建表", exists(d, "QA_COMP_CLONE_AFTER_ALTER"));
            DBColumn name = ScenarioAssert.findColumn(d.readColumns("QA_COMP_CLONE_AFTER_ALTER"), "NAME");
            assertTrue("改表后克隆字段丢失", name != null);
            if (d.supportsColumnSizeReadback()) {
                ScenarioAssert.equals(80, name.getSize(), "改表后克隆未保留新长度");
            } else {
                ScenarioAssert.skip(d, matrix, "table-clone-after-alter",
                        "length-readback", "方言目录不回读 VARCHAR 长度");
            }
            ScenarioAssert.equals("ui-created",
                    scalar(d, "SELECT \"NAME\" AS \"V\" FROM \"QA_COMP_CLONE_AFTER_ALTER\" WHERE \"ID\"=9"),
                    "改表后克隆数据不一致");
        });

        // 方言不支持的能力显式记 SKIP，不静默跳过
        if (!d.supportsColumnComment()) {
            ScenarioAssert.skip(d, matrix, "table-comment-edit", "comment", "方言不支持字段注释回读");
        }
    }

    /** 建一张带检查约束与索引的源表，用于验证克隆是否复制完整结构。 */
    private void prepareComplexTable(DbDriver d) {
        d.dropTableIfExists(COMPLEX);
        d.dropTableIfExists(COMPLEX_CLONE);
        d.execute("CREATE TABLE \"" + COMPLEX + "\" (\"ID\" INT PRIMARY KEY, \"QTY\" INT, "
                + "CONSTRAINT \"CK_QA_COMP_QTY\" CHECK (\"QTY\" >= 0))");
        d.execute("CREATE INDEX \"IDX_QA_COMP_QTY\" ON \"" + COMPLEX + "\" (\"QTY\")");
        d.execute("INSERT INTO \"" + COMPLEX + "\" (\"ID\", \"QTY\") VALUES (1, 10), (2, 20)");
    }

    /** 建一张带两行、含 NULL 与中文 emoji 的源表。 */
    private void prepareSourceTable(DbDriver d) {
        d.dropTableIfExists(TABLE);
        d.dropTableIfExists(RENAMED);
        d.dropTableIfExists(CLONE_STRUCT);
        d.dropTableIfExists(CLONE_DATA);
        d.execute("CREATE TABLE \"" + TABLE + "\" (\"ID\" INT PRIMARY KEY, "
                + "\"NAME\" VARCHAR(40) NOT NULL, \"MEMO\" VARCHAR(100))");
        d.execute("INSERT INTO \"" + TABLE + "\" (\"ID\", \"NAME\", \"MEMO\") VALUES "
                + "(1, '中文-😀', 'first'), (2, 'second', NULL), (3, 'third', 'third-memo')");
    }

    private void cleanup() {
        DbDriver d = this.driver;
        if (d == null) {
            return;
        }
        for (String table : List.of(TABLE, RENAMED, CLONE_STRUCT, CLONE_DATA, CREATED,
                COMPLEX, COMPLEX_CLONE, "QA_COMP_CLONE_AFTER_ALTER")) {
            d.dropTableIfExists(table);
        }
    }

    private void createFromDesignUnchecked(String tableName) {
        try {
            this.createFromDesign(tableName);
        } catch (Throwable ex) {
            throw rethrow(ex);
        }
    }

    private DBTableAlertParam<?> alterFromDesignUnchecked(String tableName) {
        try {
            return this.alterFromDesign(tableName);
        } catch (Throwable ex) {
            throw rethrow(ex);
        }
    }

    private static RuntimeException rethrow(Throwable ex) {
        if (ex instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        if (ex instanceof Error error) {
            throw error;
        }
        throw new AssertionError(ex);
    }

    /** 设计页新增表：填 UI 字段表格 → createParam → target.createTableDesign。 */
    private void createFromDesign(String tableName) throws Throwable {
        ShellDBTableDesignTabController controller = this.openDesign(tableName, true);
        runOnFx(() -> {
            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            view.itemList().add(newUiColumn(this.ui, "ID", "INT", true, 10, false));
            view.itemList().add(newUiColumn(this.ui, "NAME", "VARCHAR", false, 40, false));
            return null;
        });
        DBTableCreateParam<?> param = runOnFx(() -> (DBTableCreateParam<?>) invoke(controller, "createParam"));
        runOnFx(() -> {
            ((ShellTableTarget) this.ui.scopeItem).createTableDesign(param);
            return null;
        });
    }

    /** 设计页改表：把 NAME 长度从 40 改到 80，并保留原有行的值。 */
    private DBTableAlertParam<?> alterFromDesign(String tableName) throws Throwable {
        ShellDBTableDesignTabController controller = this.openDesign(tableName, false);
        runOnFx(() -> {
            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            DBColumn name = findColumn(itemsOf(view), "NAME");
            assertTrue("设计页未回读 NAME 字段", name != null);
            name.setSize(80);
            // 同时放宽非空约束：SQLite 不回读长度，但空值约束变更可用真实写入行为验证
            name.setNullable(true);
            return null;
        });
        DBTableAlertParam<?> param = runOnFx(() -> (DBTableAlertParam<?>) invoke(controller, "alertParam"));
        this.lastAlterPreview = runOnFx(() -> {
            invoke(controller, "initPreview");
            Object preview = getField(controller, "preview");
            return (String) invoke(preview, "getTextTrim");
        });
        return param;
    }

    private ShellDBTableDesignTabController openDesign(String tableName, boolean newData) throws Throwable {
        AtomicReference<ShellDBTableDesignTabController> ref = new AtomicReference<>();
        runOnFx(() -> {
            TestableTab tab = new TestableTab();
            tab.loadForTest();
            ShellDBTableDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", this.ui.scopeItem);
            setField(controller, "tableName", tableName);
            setField(controller, "originalName", newData ? null : tableName);
            setField(controller, "newData", newData);
            if (newData && this.ui.scopeItem instanceof ShellTableTarget target) {
                DBTable newTable = target.newTable();
                // tableName() 优先读 table 对象名，新建模型默认是 Unnamed_Table，
                // 必须同步写入目标表名，否则 createParam 会按默认名建表。
                newTable.setName(tableName);
                setField(controller, "table", newTable);
            }
            ref.set(controller);
            return null;
        });
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread loader = new Thread(() -> {
            try {
                invoke(ref.get(), "doInit");
            } catch (Throwable ex) {
                error.set(ex);
            }
        }, "component-design-init");
        loader.start();
        loader.join(30_000);
        assertFalse("设计页初始化线程超时", loader.isAlive());
        if (error.get() != null) {
            throw error.get();
        }
        return ref.get();
    }

    private static DBColumn newUiColumn(UiContext ui, String name, String type,
                                        boolean pk, Integer size, boolean nullable) {
        DBColumn column = (DBColumn) ((ShellTableTarget) ui.scopeItem).newColumn();
        column.setName(name);
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(pk);
        column.setNullable(nullable);
        column.setCreated(true);
        return column;
    }

    private static List<DBColumn> itemsOf(DBStatusTableView view) {
        List<DBColumn> result = new ArrayList<>();
        for (Object item : view.getItems()) {
            if (item instanceof DBColumn column) {
                result.add(column);
            }
        }
        return result;
    }

    private static DBColumn findColumn(List<DBColumn> columns, String name) {
        return columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElse(null);
    }

    private static boolean exists(DbDriver d, String table) {
        DBQueryResults<? extends DBQueryResult> results = d.executeResult(
                "SELECT COUNT(*) AS \"V\" FROM \"" + table + "\"");
        return results.isSuccess() && !results.getResults().isEmpty();
    }

    private static long count(DbDriver d, String table) {
        Object value = scalar(d, "SELECT COUNT(*) AS \"V\" FROM \"" + table + "\"");
        return value == null ? -1L : ((Number) value).longValue();
    }

    private static Object scalar(DbDriver d, String sql) {
        DBQueryResults<? extends DBQueryResult> results = d.executeResult(sql);
        assertTrue("SQL 查询失败: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        assertTrue("SQL 查询没有结果: " + sql, results.getResults() != null && !results.getResults().isEmpty());
        DBQueryResult result = results.getResults().get(0);
        assertTrue("SQL 查询没有记录: " + sql, result.getRecords() != null && !result.getRecords().isEmpty());
        return result.getRecords().get(0).getValue("V");
    }

    /** 真实 JavaFX 树上下文，表节点通过菜单背后同一个业务方法操作。 */
    private static final class UiContext implements AutoCloseable {
        private final DbDriver driver;
        private final RichTreeView treeView;
        private final ShellDBTreeItem scopeItem;

        private UiContext(DbDriver driver) throws Throwable {
            this.driver = driver;
            if ("h2".equals(driver.id())) {
                ShellH2TreeView view = new ShellH2TreeView();
                view.setClient((ShellH2Client) driver.client());
                H2Schema schema = ((ShellH2Client) driver.client()).schema(null, "PUBLIC");
                ShellH2SchemaTreeItem schemaItem = new ShellH2SchemaTreeItem(schema, view);
                view.root().addChild(schemaItem);
                this.treeView = view;
                this.scopeItem = schemaItem;
            } else if ("hsqldb".equals(driver.id())) {
                ShellHsqldbTreeView view = new ShellHsqldbTreeView();
                view.setClient((ShellHsqldbClient) driver.client());
                HsqldbSchema schema = ((ShellHsqldbClient) driver.client()).schema(null, "PUBLIC");
                ShellHsqldbSchemaTreeItem schemaItem = new ShellHsqldbSchemaTreeItem(schema, view);
                view.root().addChild(schemaItem);
                this.treeView = view;
                this.scopeItem = schemaItem;
            } else if ("derby".equals(driver.id())) {
                ShellDerbyTreeView view = new ShellDerbyTreeView();
                view.setClient((ShellDerbyClient) driver.client());
                DerbySchema schema = ((ShellDerbyClient) driver.client()).schema(null, "APP");
                ShellDerbySchemaTreeItem schemaItem = new ShellDerbySchemaTreeItem(schema, view);
                view.root().addChild(schemaItem);
                this.treeView = view;
                this.scopeItem = schemaItem;
            } else {
                ShellSqliteTreeView view = new ShellSqliteTreeView();
                view.setClient((ShellSqliteClient) driver.client());
                this.treeView = view;
                this.scopeItem = view.root();
            }
        }

        private TreeTableHandle tableHandle(String tableName, String cloneName) {
            AtomicReference<TreeTableHandle> ref = new AtomicReference<>();
            runOnFx(() -> {
                if ("h2".equals(this.driver.id())) {
                    H2Table table = ((ShellH2Client) this.driver.client()).selectTable(
                            ((ShellH2Client) this.driver.client()).tableParam(null, "PUBLIC", tableName));
                    TestH2TableTreeItem item = new TestH2TableTreeItem(table, this.treeView, cloneName);
                    this.scopeItem.addChild(item);
                    ref.set(new TreeTableHandle(item));
                } else if ("hsqldb".equals(this.driver.id())) {
                    HsqldbTable table = ((ShellHsqldbClient) this.driver.client()).selectTable(
                            ((ShellHsqldbClient) this.driver.client()).tableParam(null, "PUBLIC", tableName));
                    TestHsqldbTableTreeItem item = new TestHsqldbTableTreeItem(table, this.treeView, cloneName);
                    this.scopeItem.addChild(item);
                    ref.set(new TreeTableHandle(item));
                } else if ("derby".equals(this.driver.id())) {
                    ShellDerbyClient client = (ShellDerbyClient) this.driver.client();
                    DerbyTable table = client.selectTable(client.tableParam(null, "APP", tableName));
                    TestDerbyTableTreeItem item = new TestDerbyTableTreeItem(table, this.treeView, cloneName);
                    this.scopeItem.addChild(item);
                    ref.set(new TreeTableHandle(item));
                } else {
                    SQLiteTable table = ((ShellSqliteClient) this.driver.client()).selectTable(
                            ((ShellSqliteClient) this.driver.client()).tableParam("main", null, tableName));
                    TestSqliteTableTreeItem item = new TestSqliteTableTreeItem(table, this.treeView, cloneName);
                    this.scopeItem.addChild(item);
                    ref.set(new TreeTableHandle(item));
                }
                return null;
            });
            return ref.get();
        }

        @Override
        public void close() {
            // 树节点只持有测试内临时客户端，测试结束后随 driver 一起释放；无须额外 UI 清理。
        }
    }

    /** 把树节点菜单背后的保护方法暴露给无头测试，跳过确认弹窗但保留真实业务调用。 */
    private interface TableActions {
        void uiClone(boolean includeRecord);

        void uiDrop();

        void uiRename(String oldName, String newName);
    }

    private static final class TreeTableHandle implements TableActions {
        private final TableActions delegate;
        private final ShellDBTableTreeItem item;

        private TreeTableHandle(TableActions delegate) {
            this.delegate = delegate;
            this.item = (ShellDBTableTreeItem) delegate;
        }

        private List<MenuItem> getMenuItems() {
            return new ArrayList<>(this.item.getMenuItems());
        }

        @Override
        public void uiClone(boolean includeRecord) {
            this.delegate.uiClone(includeRecord);
        }

        @Override
        public void uiDrop() {
            this.delegate.uiDrop();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.delegate.uiRename(oldName, newName);
        }
    }

    private static final class TestH2TableTreeItem extends ShellH2TableTreeItem implements TableActions {
        private final String cloneName;

        private TestH2TableTreeItem(H2Table table, RichTreeView treeView, String cloneName) {
            super(table, treeView);
            this.cloneName = cloneName;
        }

        @Override
        protected String cloneName() {
            return this.cloneName;
        }

        @Override
        public void uiClone(boolean includeRecord) {
            this.doCloneTable(includeRecord);
        }

        @Override
        public void uiDrop() {
            this.dropObject();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static final class TestHsqldbTableTreeItem extends ShellHsqldbTableTreeItem implements TableActions {
        private final String cloneName;

        private TestHsqldbTableTreeItem(HsqldbTable table, RichTreeView treeView, String cloneName) {
            super(table, treeView);
            this.cloneName = cloneName;
        }

        @Override
        protected String cloneName() {
            return this.cloneName;
        }

        @Override
        public void uiClone(boolean includeRecord) {
            this.doCloneTable(includeRecord);
        }

        @Override
        public void uiDrop() {
            this.dropObject();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static final class TestDerbyTableTreeItem extends ShellDerbyTableTreeItem implements TableActions {
        private final String cloneName;

        private TestDerbyTableTreeItem(DerbyTable table, RichTreeView treeView, String cloneName) {
            super(table, treeView);
            this.cloneName = cloneName;
        }

        @Override
        protected String cloneName() {
            return this.cloneName;
        }

        @Override
        public void uiClone(boolean includeRecord) {
            this.doCloneTable(includeRecord);
        }

        @Override
        public void uiDrop() {
            this.dropObject();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static final class TestSqliteTableTreeItem extends ShellSqliteTableTreeItem implements TableActions {
        private final String cloneName;

        private TestSqliteTableTreeItem(SQLiteTable table, RichTreeView treeView, String cloneName) {
            super(table, treeView);
            this.cloneName = cloneName;
        }

        @Override
        protected String cloneName() {
            return this.cloneName;
        }

        @Override
        public void uiClone(boolean includeRecord) {
            this.doCloneTable(includeRecord);
        }

        @Override
        public void uiDrop() {
            this.dropObject();
        }

        @Override
        public void uiRename(String oldName, String newName) {
            this.renameObject(oldName, newName);
        }
    }

    private static <T> T runOnFx(java.util.concurrent.Callable<T> task) {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        try {
            assertTrue("JavaFX UI 任务超时", done.await(30, TimeUnit.SECONDS));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError("JavaFX UI 任务被中断", ex);
        }
        if (error.get() != null) {
            Throwable ex = error.get();
            if (ex instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (ex instanceof Error assertionError) {
                throw assertionError;
            }
            throw new AssertionError("JavaFX UI 任务失败: " + ex, ex);
        }
        return result.get();
    }

    private static Object getField(Object target, String name) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                // 继续向父类查找
            }
        }
        throw new NoSuchFieldException(target.getClass().getName() + "." + name);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                // 继续向父类查找
            }
        }
        throw new NoSuchFieldException(target.getClass().getName() + "." + name);
    }

    private static Object invoke(Object target, String name) throws Exception {
        Method method = findMethod(target.getClass(), name);
        method.setAccessible(true);
        try {
            return method.invoke(target);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(cause);
        }
    }

    private static Method findMethod(Class<?> type, String name) throws NoSuchMethodException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredMethod(name);
            } catch (NoSuchMethodException ignored) {
                // 继续在父类中查找
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name);
    }

    private static final class TestableTab extends ShellDBTableDesignTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBTableDesignTabController controllerForTest() {
            return this.controller();
        }
    }
}
