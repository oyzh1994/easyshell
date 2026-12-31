package cn.oyzh.easyshell.db.index;

import cn.oyzh.easyshell.db.ShellTargetTestClient;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexRenamedEvent;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTabController;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.i18n.I18nHelper;
import javafx.application.Platform;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.object.MariadbIndex;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlIndex;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.easyshell.tabs.dameng.ShellDamengTabPane;
import cn.oyzh.easyshell.tabs.h2.ShellH2TabPane;
import cn.oyzh.easyshell.tabs.mariadb.ShellMariadbTabPane;
import cn.oyzh.easyshell.tabs.mysql.ShellMysqlTabPane;
import cn.oyzh.easyshell.tabs.oracle.ShellOracleTabPane;
import cn.oyzh.easyshell.tabs.postgresql.ShellPostgresqlTabPane;
import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTabPane;
import cn.oyzh.easyshell.tabs.sqlserver.ShellSqlServerTabPane;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * 公共索引实现测试。
 * <p>
 * 各数据库共用同一套索引树节点与索引设计页面，这里校验展示、懒加载数量、页面装载与语句解析。
 *
 * @since 2026-11-28
 *
 * @author oyzh
 */
public class ShellIndexSharedTest {

    /**
     * 初始化测试环境
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void setUp() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 测试用索引
     */
    private static class TestIndex extends DBObject implements DBIndex {

        private String name;

        private String tableName;

        private boolean unique;

        private DBDialect dialect = DBDialect.MYSQL;

        /**
         * 构造TestIndex实例
         *
         * @param name 名称
         * @param tableName 表名称
         */
        TestIndex(String name, String tableName) {
            this.name = name;
            this.tableName = tableName;
        }

        /**
         * 构造TestIndex实例
         *
         * @param name 名称
         * @param tableName 表名称
         * @param dialect 方言
         */
        TestIndex(String name, String tableName, DBDialect dialect) {
            this(name, tableName);
            this.dialect = dialect;
        }

        @Override
        public DBDialect getDialect() {
            return this.dialect;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public void setName(String name) {
            this.name = name;
        }

        @Override
        public String getTableName() {
            return tableName;
        }

        @Override
        public void setTableName(String tableName) {
            this.tableName = tableName;
        }

        @Override
        public boolean isUnique() {
            return this.unique;
        }

        @Override
        public void setUnique(boolean unique) {
            this.unique = unique;
        }
    }

    /**
     * 测试用索引目标
     */
    private static class TestTarget implements ShellIndexTarget {

        private final DBDialect dialect;

        private final String scope;

        private final ShellTargetTestClient client;

        private DBIndex definitionIndex;

        private List<DBIndex> indexes = List.of(new TestIndex("IDX_NAME", "T_USER"));

        private final List<String> executedSql = new ArrayList<>();

        TestTarget() {
            this(DBDialect.MYSQL, "demo");
        }

        TestTarget(DBDialect dialect, String scope) {
            this.dialect = dialect;
            this.scope = scope;
            this.client = new ShellTargetTestClient(dialect);
            this.client.indexDefinition = index -> "CREATE INDEX IDX_NAME ON T_USER (C1)";
        }

        /**
         * 让客户端的删建动作写入调用记录，验证重命名顺序。
         *
         * @param calls 调用记录
         */
        void recordInto(List<String> calls) {
            this.client.indexDropper = index -> calls.add("DROP " + index.getName());
            this.client.sqlExecutor = (database, schema, sqlList) -> calls.addAll(sqlList);
        }

        @Override
        public DBDialect getDialect() {
            return this.dialect;
        }

        @Override
        public DBClient client() {
            return this.client;
        }

        @Override
        public String connectName() {
            return "local";
        }

        @Override
        public String indexScope() {
            return this.scope;
        }

        @Override
        public List<? extends DBIndex> selectIndexes() {
            return this.indexes;
        }

        /**
         * 设置索引列表
         *
         * @param indexes 索引列表
         */
        void indexes(List<DBIndex> indexes) {
            this.indexes = indexes;
        }

        /**
         * 设置字段列表
         *
         * @param columns 字段列表
         */
        void columns(TdengineColumn... columns) {
            this.client.columnsSelector = param -> new ArrayList<>(List.of(columns));
        }

        @Override
        public String selectIndexDefinition(DBIndex index) {
            this.definitionIndex = index;
            return "CREATE INDEX IDX_NAME ON T_USER (C1)";
        }

        @Override
        public void executeIndexSql(List<String> sqlList) {
            this.executedSql.addAll(sqlList);
        }

        @Override
        public boolean existIndex(String indexName) {
            return false;
        }

        @Override
        public void dropIndex(DBIndex index) {
        }

        @Override
        public DBIndex newIndex() {
            return new TestIndex(null, null);
        }

        @Override
        public void reloadIndexes() {
        }
    }

    /**
     * 索引对象进入树节点时按方言补齐作用域
     * <p>
     * selectIndexes 只回填名称与表名，删除/重命名按索引对象拼 SQL，
     * 缺作用域就会得到 {@code ON null.`t`} 这种非法语句。
     *
     * @throws Throwable 异常
     */
    @Test
    public void indexNodeStampsScope() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            // 库级方言：作用域落到库名，模式保持为空
            DBIndex dbIndex = new TestIndex("IDX_NAME", "T_USER");
            new ShellDBIndexTreeItem(dbIndex, view, new TestTarget(DBDialect.MYSQL, "demo"));
            assertEquals("demo", dbIndex.getDbName());
            assertNull(dbIndex.getSchema());
            // 模式级方言：作用域落到模式，库名保持为空
            DBIndex schemaIndex = new TestIndex("IDX_NAME", "T_USER", DBDialect.POSTGRESQL);
            new ShellDBIndexTreeItem(schemaIndex, view, new TestTarget(DBDialect.POSTGRESQL, "public"));
            assertEquals("public", schemaIndex.getSchema());
            assertNull(schemaIndex.getDbName());
            // 方言已经填好的字段不被覆盖
            DBIndex filled = new TestIndex("IDX_NAME", "T_USER", DBDialect.ORACLE);
            filled.setSchema("scott");
            new ShellDBIndexTreeItem(filled, view, new TestTarget(DBDialect.ORACLE, "other"));
            assertEquals("scott", filled.getSchema());
        });
    }

    /**
     * 重命名索引先创建后删除，创建失败时原索引必须还在
     *
     * @throws Throwable 异常
     */
    @Test
    public void renameIndexCreatesBeforeDrop() throws Throwable {
        List<String> calls = new ArrayList<>();
        TestTarget target = new TestTarget();
        target.recordInto(calls);
        target.renameIndex(new TestIndex("IDX_OLD", "T_USER"), "IDX_NEW");
        assertEquals(2, calls.size());
        assertEquals("CREATE INDEX IDX_NEW ON T_USER (C1)", calls.get(0));
        assertEquals("DROP IDX_OLD", calls.get(1));
    }

    /**
     * 克隆前必须补全作用域并保留所属表名，避免按同名索引回查到其他表。
     */
    @Test
    public void cloneIndexStampsScopeAndKeepsTableName() {
        TestTarget target = new TestTarget(DBDialect.MYSQL, "demo");
        TestIndex index = new TestIndex("IDX_NAME", "T_USER");

        target.cloneIndex(index, "IDX_CLONE");

        assertSame(index, target.definitionIndex);
        assertEquals("demo", target.definitionIndex.getDbName());
        assertEquals("T_USER", target.definitionIndex.getTableName());
        assertEquals(1, target.executedSql.size());
        assertTrue(target.executedSql.get(0), target.executedSql.get(0).contains("IDX_CLONE"));
        assertFalse(target.executedSql.get(0), target.executedSql.get(0).contains("IDX_NAME "));
    }

    /**
     * TDengine 索引克隆：树节点提供克隆入口；同一标签列仅允许一个索引，
     * 克隆必须保留原索引并把定义落到同一超级表的空闲标签列上。
     *
     * @throws Throwable 异常
     */
    @Test
    public void tdengineIndexCloneKeepsSourceAndUsesFreeTagColumn() throws Throwable {
        TestTarget target = new TestTarget(DBDialect.TDENGINE, "demo");
        TestIndex source = new TestIndex("GRP_ST_PROBE", "st_probe", DBDialect.TDENGINE);
        source.addColumn("grp");
        // TDengine 会为第一个标签列自动建索引
        TestIndex regionIndex = new TestIndex("REGION_ST_PROBE", "st_probe", DBDialect.TDENGINE);
        regionIndex.addColumn("region");
        target.indexes(List.of(regionIndex, source));
        TdengineColumn region = new TdengineColumn("region");
        region.setTag(true);
        TdengineColumn grp = new TdengineColumn("grp");
        grp.setTag(true);
        TdengineColumn loc = new TdengineColumn("loc");
        loc.setTag(true);
        TdengineColumn dataColumn = new TdengineColumn("val");
        target.columns(region, grp, loc, dataColumn);

        target.cloneIndex(source, "GRP_ST_PROBE_CLONE");

        assertSame("克隆前应补全作用域并查询定义", source, target.definitionIndex);
        assertEquals("demo", source.getDbName());
        assertEquals("st_probe", source.getTableName());
        assertEquals("克隆应只新增索引，不应重建或删除原索引", 1, target.executedSql.size());
        String sql = target.executedSql.get(0);
        assertTrue("应使用新索引名: " + sql, sql.contains("`GRP_ST_PROBE_CLONE`"));
        assertTrue("应落到空闲标签列 loc: " + sql, sql.contains("(`loc`)"));
        assertFalse("不应改动原索引: " + sql, sql.contains("`GRP_ST_PROBE`"));
        assertFalse("不应落到已建索引或数据列: " + sql, sql.contains("grp") || sql.contains("region") || sql.contains("val"));

        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            ShellDBIndexTreeItem tdengineItem = new ShellDBIndexTreeItem(
                    new TestIndex("GRP_ST_PROBE", "st_probe", DBDialect.TDENGINE), view,
                    new TestTarget(DBDialect.TDENGINE, "demo"));
            List<MenuItem> tdengineItems = tdengineItem.getMenuItems();
            assertEquals(8, tdengineItems.size());
            assertEquals(ShellI18nHelper.cloneIndex(), tdengineItems.get(4).getText());
            ShellDBIndexTreeItem mysqlItem = new ShellDBIndexTreeItem(
                    new TestIndex("IDX_NAME", "T_USER"), view, new TestTarget());
            List<MenuItem> mysqlItems = mysqlItem.getMenuItems();
            assertEquals(8, mysqlItems.size());
            assertEquals(ShellI18nHelper.cloneIndex(), mysqlItems.get(4).getText());
        });
    }

    /**
     * TDengine 超级表所有标签列都已有索引时，克隆必须在执行 DDL 前明确拒绝，不能破坏原索引。
     *
     * @throws Throwable 异常
     */
    @Test
    public void tdengineIndexCloneRejectedWhenNoFreeTagColumn() throws Throwable {
        TestTarget target = new TestTarget(DBDialect.TDENGINE, "demo");
        TestIndex grpIndex = new TestIndex("GRP_ST_PROBE", "st_probe", DBDialect.TDENGINE);
        grpIndex.addColumn("grp");
        TestIndex locIndex = new TestIndex("LOC_ST_PROBE", "st_probe", DBDialect.TDENGINE);
        locIndex.addColumn("loc");
        target.indexes(List.of(grpIndex, locIndex));
        TdengineColumn grp = new TdengineColumn("grp");
        grp.setTag(true);
        TdengineColumn loc = new TdengineColumn("loc");
        loc.setTag(true);
        target.columns(grp, loc);

        Exception ex = assertThrows(Exception.class,
                () -> target.cloneIndex(grpIndex, "GRP_ST_PROBE_CLONE"));
        assertTrue("应给出无空闲标签列提示: " + ex.getMessage(), ex.getMessage().contains("no free tag column"));
        assertTrue("拒绝后不应执行任何索引 DDL", target.executedSql.isEmpty());
        assertEquals("原索引不应被删除", 2, target.selectIndexes().size());
    }

    /**
     * 执行索引节点Shows表Qualified名称处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void indexNodeShowsTableQualifiedName() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            ShellIndexTarget target = new TestTarget();
            // 有表名时展示“表名.索引名”
            ShellDBIndexTreeItem item = new ShellDBIndexTreeItem(new TestIndex("IDX_NAME", "T_USER"), view, target);
            assertEquals("T_USER.IDX_NAME", item.getValue().name());
            // 无表名时只展示索引名称
            ShellDBIndexTreeItem item1 = new ShellDBIndexTreeItem(new TestIndex("IDX_NAME", null), view, target);
            assertEquals("IDX_NAME", item1.getValue().name());
            // 空表名同样只展示索引名称
            ShellDBIndexTreeItem item2 = new ShellDBIndexTreeItem(new TestIndex("IDX_NAME", ""), view, target);
            assertEquals("IDX_NAME", item2.getValue().name());
        });
    }

    /**
     * 执行类型节点KeepsLazy数量处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void typeNodeKeepsLazyCount() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            ShellDBIndexesTreeItem item = new ShellDBIndexesTreeItem(view, new TestTarget());
            // 未加载时不展示数量，也不访问数据库
            assertNull(item.getIndexSize());
            assertEquals("demo", item.scope());
        });
    }

    /**
     * 执行designTabLoadsDefinitionEditor处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void designTabLoadsWithDefinitionEditor() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/index/shellDBIndexDesignTab.fxml");
                assertNotNull(result.getNode());
                ShellDBIndexDesignTabController controller =
                        (ShellDBIndexDesignTabController) result.getController();
                assertNotNull(controller);
                // 只提供一个定义编辑器
                Field field = ShellDBIndexDesignTabController.class.getDeclaredField("definition");
                field.setAccessible(true);
                assertTrue(field.get(controller) instanceof ShellDBEditor);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("index design FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("index design FXML load failed", error.get());
        }
    }

    /**
     * 解析索引名称AcrossDialects
     */
    @Test
    public void parseIndexNameAcrossDialects() {
        assertEquals("IDX_A", ShellIndexHelper.parseIndexName("CREATE INDEX IDX_A ON T_A (C1)"));
        assertEquals("IDX_B", ShellIndexHelper.parseIndexName("CREATE UNIQUE INDEX \"DEMO\".\"IDX_B\" ON \"DEMO\".\"T_B\" (\"C1\")"));
        assertEquals("IDX_C", ShellIndexHelper.parseIndexName("CREATE INDEX IF NOT EXISTS `IDX_C` ON `t` (`c`)"));
        assertEquals("IDX_D", ShellIndexHelper.parseIndexName("CREATE NONCLUSTERED INDEX [IDX_D] ON [t] ([c])"));
        assertEquals("IDX_E", ShellIndexHelper.parseIndexName("CREATE BITMAP INDEX IDX_E ON T_E (C1)"));
        assertEquals("IDX_F", ShellIndexHelper.parseIndexName("CREATE FULLTEXT INDEX IDX_F ON T_F (C1)"));
        assertEquals("IDX_G", ShellIndexHelper.parseIndexName("CREATE HASH INDEX IDX_G ON T_G (C1)"));
        assertEquals("IDX_H", ShellIndexHelper.parseIndexName(
                "CREATE UNIQUE HASH INDEX \"DEMO\".\"IDX_H\" ON \"DEMO\".\"T_H\" (\"C1\")"));
        assertEquals("IDX_R", ShellIndexHelper.parseIndexName(
                "CREATE OR REPLACE  INDEX \"DEMO\".\"IDX_R\" ON \"DEMO\".\"T_R\" (\"C1\")"));
        // 达梦聚集索引：CLUSTER 是达梦关键字（SQLServer 才是 CLUSTERED），
        // 修复前该定义无法解析，克隆时名称不会被替换 → 原地 REPLACE 静默失败。
        assertEquals("IDX_CLUSTER", ShellIndexHelper.parseIndexName(
                "CREATE OR REPLACE CLUSTER INDEX \"DEMO\".\"IDX_CLUSTER\" ON \"DEMO\".\"T\" (\"C1\" ASC) STORAGE(ON \"MAIN\", CLUSTERBTR)"));
        assertEquals("IDX_CLUSTER2", ShellIndexHelper.parseIndexName(
                "CREATE UNIQUE CLUSTER INDEX \"DEMO\".\"IDX_CLUSTER2\" ON \"DEMO\".\"T\" (\"C1\")"));
        assertNull(ShellIndexHelper.parseIndexName("DROP INDEX IDX_A"));
        assertNull(ShellIndexHelper.parseIndexName(null));
    }

    /**
     * 执行detect索引Statements处理
     */
    @Test
    public void detectIndexStatements() {
        assertTrue(ShellIndexHelper.isCreateIndexSql("CREATE INDEX IDX_A ON T_A (C1)"));
        assertTrue(ShellIndexHelper.isCreateIndexSql("  create unique index IDX_A on T_A (C1)"));
        assertTrue(ShellIndexHelper.isCreateIndexSql("CREATE CLUSTERED INDEX IDX_A ON T_A (C1)"));
        assertTrue(ShellIndexHelper.isCreateIndexSql("CREATE OR REPLACE CLUSTER INDEX IDX_A ON T_A (C1)"));
        assertTrue(ShellIndexHelper.isCreateIndexSql("CREATE SPATIAL INDEX IDX_A ON T_A (C1)"));
        assertTrue(ShellIndexHelper.isCreateIndexSql("CREATE HASH INDEX IDX_A ON T_A (C1)"));
        assertTrue(ShellIndexHelper.isCreateIndexSql("CREATE UNIQUE HASH INDEX IDX_A ON T_A (C1)"));
        assertTrue(ShellIndexHelper.isCreateIndexSql("CREATE OR REPLACE INDEX IDX_A ON T_A (C1)"));
        assertTrue(!ShellIndexHelper.isCreateIndexSql("DROP INDEX IDX_A"));
        assertTrue(!ShellIndexHelper.isCreateIndexSql(null));
        assertTrue(ShellIndexHelper.isDropIndexSql("DROP INDEX IDX_A"));
        assertTrue(!ShellIndexHelper.isDropIndexSql("CREATE INDEX IDX_A ON T_A (C1)"));
        assertTrue(!ShellIndexHelper.isDropIndexSql(null));
    }

    /**
     * 执行renamedHash索引Drops原始值Before创建处理
     */
    @Test
    public void renamedHashIndexDropsOriginalBeforeCreate() {
        assertTrue(ShellIndexHelper.requiresDropBeforeCreate(List.of(
                "CREATE HASH INDEX IDX_NEW ON T_A (C1)")));
        assertTrue(ShellIndexHelper.requiresDropBeforeCreate(List.of(
                "CREATE UNIQUE HASH INDEX IDX_NEW ON T_A (C1)")));
        assertTrue(!ShellIndexHelper.requiresDropBeforeCreate(List.of(
                "DROP INDEX IDX_OLD",
                "CREATE HASH INDEX IDX_NEW ON T_A (C1)")));
        assertTrue(!ShellIndexHelper.requiresDropBeforeCreate(List.of(
                "DROP INDEX IDX_OLD")));
    }

    /**
     * 达梦聚集索引克隆必须显式提示，不能静默原地替换。
     * <p>
     * 截图缺陷：达梦 CLUSTER 索引克隆时，CREATE_INDEX_PATTERN 不识别 CLUSTER 关键字，
     * 名称不被替换，执行的是 CREATE OR REPLACE 原索引 → 既不报错也没有新索引。
     * 修复后 CLUSTER 定义可解析，且克隆前显式拦截提示。
     */
    @Test
    public void damengClusterIndexCloneRejectedWithMessage() {
        String definition = "CREATE OR REPLACE CLUSTER INDEX \"DEMO\".\"IDX_CLONE_NAME\" "
                + "ON \"DEMO\".\"T_CLONE_INDEX\" (\"NAME\" ASC) STORAGE(ON \"MAIN\", CLUSTERBTR)";

        // 聚集索引定义可正确解析并改名（修复前 renameDefinition 原样返回，无新名称）
        assertTrue("应识别达梦聚集索引定义",
                ShellIndexHelper.isDamengClusterIndexDefinition(definition));
        String renamed = ShellIndexHelper.renameDefinition(definition, "IDX_CLONE_NAME_COPY");
        assertTrue("改名后必须出现新索引名: " + renamed,
                renamed.contains("\"IDX_CLONE_NAME_COPY\""));
        assertFalse("改名后不应残留旧索引名",
                renamed.contains("\"IDX_CLONE_NAME\""));

        // 达梦必须拦截并提示；其余方言不拦截
        String message = ShellIndexHelper.damengClusterCloneMessage(definition, DBDialect.DAMENG);
        assertNotNull("达梦聚集索引克隆必须给出提示", message);
        assertTrue("提示应说明聚集索引限制: " + message, message.contains("clustered index"));
        assertNull("普通索引不应拦截",
                ShellIndexHelper.damengClusterCloneMessage(
                        "CREATE INDEX IDX_A ON T_A (C1)", DBDialect.DAMENG));
        assertNull("SQLServer CLUSTERED 不应被达梦规则误伤",
                ShellIndexHelper.damengClusterCloneMessage(
                        "CREATE CLUSTERED INDEX IDX_A ON T_A (C1)", DBDialect.MYSQL));
        for (DBDialect dialect : DBDialect.values()) {
            if (dialect != DBDialect.DAMENG) {
                assertNull("非达梦方言不应拦截聚集索引克隆: " + dialect,
                        ShellIndexHelper.damengClusterCloneMessage(definition, dialect));
            }
        }
    }

    /**
     * 执行stripTerminator处理
     */
    @Test
    public void stripTerminator() {
        assertEquals("CREATE INDEX IDX_A ON T_A (C1)", ShellIndexHelper.stripTerminator("CREATE INDEX IDX_A ON T_A (C1);"));
        assertEquals("CREATE INDEX IDX_A ON T_A (C1)", ShellIndexHelper.stripTerminator("CREATE INDEX IDX_A ON T_A (C1);  "));
        assertEquals("SELECT 1", ShellIndexHelper.stripTerminator("SELECT 1"));
        assertNull(ShellIndexHelper.stripTerminator(null));
    }

    /**
     * 在JavaFX线程执行任务并等待完成
     *
     */
    @Test
    public void indexMenuOrderMatchesFunctionAndView() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            ShellDBIndexTreeItem item = new ShellDBIndexTreeItem(new TestIndex("IDX_NAME", "T_USER"), view, new TestTarget());
            List<MenuItem> items = item.getMenuItems();
            assertEquals(8, items.size());
            assertEquals(ShellI18nHelper.designIndex(), items.get(0).getText());
            assertEquals(ShellI18nHelper.renameIndex(), items.get(1).getText());
            assertTrue(items.get(3) instanceof SeparatorMenuItem);
            assertEquals(ShellI18nHelper.cloneIndex(), items.get(4).getText());
            assertEquals(I18nHelper.indexInfo(), items.get(5).getText());
            assertTrue(items.get(6) instanceof SeparatorMenuItem);
            assertEquals(I18nHelper.copy(), items.get(7).getText());
        });
    }

    /**
     * 执行all索引TargetsSupport重命名Clone处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allIndexTargetsSupportRenameAndClone() throws NoSuchMethodException {
        List<Class<?>> nodes = List.of(
                ShellOracleSchemaTreeItem.class,
                ShellMysqlDatabaseTreeItem.class,
                ShellMariadbDatabaseTreeItem.class,
                ShellPostgresqlSchemaTreeItem.class,
                ShellSqlServerSchemaTreeItem.class,
                ShellDamengSchemaTreeItem.class,
                ShellSqliteRootTreeItem.class,
                ShellH2SchemaTreeItem.class);
        for (Class<?> node : nodes) {
            assertNotNull(node.getSimpleName(),
                    node.getMethod("renameIndex", DBIndex.class, String.class));
            assertNotNull(node.getSimpleName(),
                    node.getMethod("cloneIndex", DBIndex.class, String.class));
            assertThrows(node.getSimpleName() + " 不应再声明 renameIndex(name, newName, table)",
                    NoSuchMethodException.class, () -> node.getMethod(
                            "renameIndex", String.class, String.class, String.class));
            assertThrows(node.getSimpleName() + " 不应再声明 cloneIndex(name, newName, table)",
                    NoSuchMethodException.class, () -> node.getMethod(
                            "cloneIndex", String.class, String.class, String.class));
        }
    }

    /**
     * 执行allTabPanesHandle索引Renamed处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allTabPanesHandleIndexRenamed() throws NoSuchMethodException {
        List<Class<?>> panes = List.of(
                ShellOracleTabPane.class,
                ShellMysqlTabPane.class,
                ShellMariadbTabPane.class,
                ShellPostgresqlTabPane.class,
                ShellSqlServerTabPane.class,
                ShellDamengTabPane.class,
                ShellSqliteTabPane.class,
                ShellH2TabPane.class);
        for (Class<?> pane : panes) {
            assertNotNull(pane.getSimpleName(),
                    pane.getDeclaredMethod("onIndexRenamed", ShellDBIndexRenamedEvent.class));
        }
    }

    /**
     * 执行索引重命名DefinitionKeepsQualifiers处理
     */
    @Test
    public void indexRenameDefinitionKeepsQualifiers() {
        assertEquals("CREATE INDEX IDX_NEW ON T_USER (C1)",
                ShellIndexHelper.renameDefinition("CREATE INDEX IDX_OLD ON T_USER (C1)", "IDX_NEW"));
        assertEquals("CREATE UNIQUE INDEX \"S\".\"IDX_NEW\" ON \"S\".\"T_USER\" (\"C1\")",
                ShellIndexHelper.renameDefinition(
                        "CREATE UNIQUE INDEX \"S\".\"IDX_OLD\" ON \"S\".\"T_USER\" (\"C1\")", "IDX_NEW"));
        assertEquals("CREATE INDEX IF NOT EXISTS `IDX_NEW` ON `t` (`c`)",
                ShellIndexHelper.renameDefinition("CREATE INDEX IF NOT EXISTS `IDX_OLD` ON `t` (`c`)", "IDX_NEW"));
        assertEquals("CREATE OR REPLACE  INDEX \"S\".\"IDX_NEW\" ON \"S\".\"T_USER\" (\"C1\")",
                ShellIndexHelper.renameDefinition(
                        "CREATE OR REPLACE  INDEX \"S\".\"IDX_OLD\" ON \"S\".\"T_USER\" (\"C1\")", "IDX_NEW"));
        assertEquals("DROP INDEX IDX_OLD",
                ShellIndexHelper.renameDefinition("DROP INDEX IDX_OLD", "IDX_NEW"));
    }

    /**
     * 执行索引Renamed事件Keeps旧名称处理
     */
    @Test
    public void indexRenamedEventKeepsOldName() {
        ShellDBIndexRenamedEvent event = new ShellDBIndexRenamedEvent();
        TestIndex index = new TestIndex("IDX_OLD", "T_USER");
        event.data(index);
        event.setOldName(index.getName());
        event.setNewName("IDX_NEW");
        index.setName("IDX_NEW");
        assertEquals("IDX_OLD", event.indexName());
        assertEquals("IDX_NEW", event.newIndexName());
    }

    /**
     * 运行OnFx
     *
     * @param task 任务
     * @throws Throwable 异常
     */
    private static void runOnFx(Runnable task) throws Throwable {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                errorRef.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("JavaFX task timed out", latch.await(20, TimeUnit.SECONDS));
        if (errorRef.get() != null) {
            throw errorRef.get();
        }
    }

    /**
     * 执行oracleSchemaSupports索引目标处理
     */
    @Test
    public void oracleSchemaSupportsIndexTarget() {
        // Oracle 模式节点复用公共索引实现，不再保留独立的索引树节点与设计页面
        assertTrue(ShellIndexTarget.class.isAssignableFrom(ShellOracleSchemaTreeItem.class));
        assertTrue(!java.lang.reflect.Modifier.isAbstract(ShellOracleSchemaTreeItem.class.getModifiers()));
    }

    /**
     * 执行allClientsExposeShared索引Contracts处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allClientsExposeSharedIndexContracts() throws NoSuchMethodException {
        // DBClient 提供公共索引契约，对象级查询统一走对象/Param 入参
        List<Class<?>> clients = List.of(
                ShellOracleClient.class,
                ShellMysqlClient.class,
                ShellMariadbClient.class,
                ShellDb2Client.class,
                ShellPostgresqlClient.class,
                ShellSqlServerClient.class,
                ShellDamengClient.class,
                ShellH2Client.class,
                ShellSqliteClient.class
        );
        assertNotNull(DBClient.class.getMethod(
                "selectIndexes", DBIndexSelectParam.class));
        assertNotNull(DBClient.class.getMethod(
                "selectIndexDefinition", DBIndex.class));
        assertThrows("DBClient 不应保留多参数 selectIndexes", NoSuchMethodException.class,
                () -> DBClient.class.getMethod(
                        "selectIndexes", String.class, String.class, String.class));
        assertNotNull(DBClient.class.getMethod(
                "executeIndexSql", String.class, String.class, List.class));
        for (Class<?> client : clients) {
            assertTrue(client.getSimpleName(),
                    DBClient.class.isAssignableFrom(client));
            assertThrows(client.getSimpleName() + " 不应保留多参数 selectIndexes",
                    NoSuchMethodException.class, () ->
                            client.getMethod("selectIndexes", String.class, String.class, String.class));
            assertNotNull(client.getSimpleName(),
                    client.getDeclaredMethod("selectIndexes", DBIndexSelectParam.class));
        }
    }

    /**
     * 查询索引参数Bean
     */
    @Test
    public void selectIndexParamBean() {
        DBIndexSelectParam param = new DBIndexSelectParam("SCOPE", "SCOPE", "IDX_NAME");
        assertEquals("SCOPE", param.getScope());
        assertEquals("IDX_NAME", param.getIndexName());
        DBIndexSelectParam all = new DBIndexSelectParam("SCOPE", "SCOPE", null);
        assertEquals("SCOPE", all.getScope());
        assertNull(all.getIndexName());
        DBIndexSelectParam bean = new DBIndexSelectParam("DB", null, "IDX");
        assertEquals("DB", bean.getScope());
        assertEquals("IDX", bean.getIndexName());
    }

    /**
     * 执行all索引ModelsImplementShell索引处理
     */
    @Test
    public void allIndexModelsImplementShellIndex() {
        List<DBIndex> indexes = List.of(
                new OracleIndex(),
                new MysqlIndex(),
                new MariadbIndex(),
                new PostgresqlIndex(),
                new SqlServerIndex(),
                new DamengIndex(),
                new SQLiteIndex()
        );
        for (DBIndex index : indexes) {
            index.setName("IDX_NAME");
            index.setTableName("T_USER");
            assertEquals(index.getClass().getSimpleName(), "IDX_NAME", index.getName());
            assertEquals(index.getClass().getSimpleName(), "T_USER", index.getTableName());
        }
    }
}
