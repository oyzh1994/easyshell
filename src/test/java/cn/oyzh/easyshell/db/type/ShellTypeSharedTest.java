package cn.oyzh.easyshell.db.type;

import cn.oyzh.easyshell.db.ShellTargetTestClient;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeRenamedEvent;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.tabs.db.ShellDBTypeDesignTabController;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBTypeTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.type.DBTypeBase;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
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
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengTypeDefinition;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeDesignEvent;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeDroppedEvent;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleTypeDefinition;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTypeDefinition;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTypeDefinition;
import cn.oyzh.easyshell.tabs.dameng.ShellDamengTabPane;
import cn.oyzh.easyshell.tabs.oracle.ShellOracleTabPane;
import cn.oyzh.easyshell.tabs.postgresql.ShellPostgresqlTabPane;
import cn.oyzh.easyshell.tabs.sqlserver.ShellSqlServerTabPane;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * 公共自定义类型实现测试。
 * <p>
 * 支持自定义类型的数据库共用同一套类型树节点与设计页面，这里校验展示、懒加载数量、页面装载与语句解析。
 *
 * @since 2026-11-28
 *
 * @author oyzh
 */
public class ShellTypeSharedTest {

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
     * 测试用类型
     */
    private static class TestType extends DBTypeBase implements DBType {

        private String name;

        private String objectType;

        private String createDefinition;

        /**
         * 构造TestType实例
         *
         * @param name 名称
         * @param objectType 对象类型
         */
        TestType(String name, String objectType) {
            super(DBDialect.MYSQL);
            this.name = name;
            this.objectType = objectType;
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
        public String getObjectType() {
            return objectType;
        }

        @Override
        public void setObjectType(String objectType) {
            this.objectType = objectType;
        }

        @Override
        public String getCreateDefinition() {
            return createDefinition;
        }

        @Override
        public void setCreateDefinition(String createDefinition) {
            this.createDefinition = createDefinition;
        }
    }

    /**
     * 测试用类型目标
     */
    private static class TestTarget implements ShellTypeTarget {

        private final ShellTargetTestClient client = new ShellTargetTestClient(DBDialect.ORACLE);

        @Override
        public DBDialect getDialect() {
            return DBDialect.ORACLE;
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
        public String typeScope() {
            return "DEMO";
        }

        @Override
        public String typeDbName() {
            return null;
        }

        @Override
        public List<? extends DBType> selectTypes() {
            return List.of(new TestType("T_ADDRESS", "OBJECT"));
        }

        @Override
        public String showCreateType(String typeName) {
            return "CREATE TYPE T_ADDRESS AS OBJECT (CITY VARCHAR2(100))";
        }

        @Override
        public void executeTypeSql(List<String> sqlList) {
        }

        @Override
        public boolean existType(String typeName) {
            return false;
        }

        @Override
        public void dropType(String typeName, String objectType) {
        }

        @Override
        public DBType newType() {
            return new TestType(null, null);
        }

        @Override
        public void reloadTypes() {
        }
    }

    /**
     * 执行类型节点Shows名称对象类型处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void typeNodeShowsNameAndObjectType() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellOracleTreeView();
            ShellTypeTarget target = new TestTarget();
            ShellDBTypeTreeItem item = new ShellDBTypeTreeItem(new TestType("T_ADDRESS", "OBJECT"), view, target);
            // 类型不隶属于表，直接展示名称
            assertEquals("T_ADDRESS", item.getValue().name());
            assertEquals(" (OBJECT)", item.getValue().extra());
            assertEquals("T_ADDRESS", item.typeName());
            assertEquals("OBJECT", item.objectType());
            // 无对象类型时不展示附加信息
            ShellDBTypeTreeItem item1 = new ShellDBTypeTreeItem(new TestType("T_ADDRESS", null), view, target);
            assertNull(item1.getValue().extra());
        });
    }

    /**
     * 执行类型列表节点KeepsLazy数量处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void typeListNodeKeepsLazyCount() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellOracleTreeView();
            ShellDBTypesTreeItem item = new ShellDBTypesTreeItem(view, new TestTarget());
            // 未加载时不展示数量，也不访问数据库
            assertNull(item.getTypeSize());
            assertNull(item.getValue().extra());
            assertEquals("DEMO", item.scope());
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
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/type/shellDBTypeDesignTab.fxml");
                assertNotNull(result.getNode());
                ShellDBTypeDesignTabController controller =
                        (ShellDBTypeDesignTabController) result.getController();
                assertNotNull(controller);
                // 只提供一个定义编辑器
                Field field = ShellDBTypeDesignTabController.class.getDeclaredField("definition");
                field.setAccessible(true);
                assertTrue(field.get(controller) instanceof ShellDBEditor);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("type design FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("type design FXML load failed", error.get());
        }
    }

    /**
     * 解析类型名称AcrossDialects
     */
    @Test
    public void parseTypeNameAcrossDialects() {
        assertEquals("T_ADDRESS", ShellTypeHelper.parseTypeName(
                "CREATE TYPE T_ADDRESS AS OBJECT (CITY VARCHAR2(100));"));
        assertEquals("MOOD", ShellTypeHelper.parseTypeName(
                "CREATE TYPE \"DEMO\".\"MOOD\" AS ENUM ('sad', 'ok', 'happy');"));
        assertEquals("T_POSITIVE", ShellTypeHelper.parseTypeName(
                "CREATE DOMAIN T_POSITIVE AS INTEGER CHECK (VALUE > 0);"));
        assertEquals("T_ADDRESS", ShellTypeHelper.parseTypeName(
                "CREATE OR REPLACE EDITIONABLE TYPE T_ADDRESS AS OBJECT (CITY VARCHAR2(100));"));
        assertEquals("T_ADDR_BODY", ShellTypeHelper.parseTypeName(
                "CREATE TYPE BODY T_ADDR_BODY AS MEMBER FUNCTION f RETURN NUMBER IS BEGIN RETURN 1; END;"));
        assertEquals("MyType", ShellTypeHelper.parseTypeName(
                "CREATE TYPE [dbo].[MyType] AS TABLE (ID INT);"));
        assertEquals("T_NUMBERS", ShellTypeHelper.parseTypeName(
                "ALTER TYPE T_NUMBERS ADD ATTRIBUTE (N NUMBER);"));
        assertEquals("T_DM_CLASS", ShellTypeHelper.parseTypeName(
                "CREATE OR REPLACE CLASS T_DM_CLASS AS OBJECT (N NUMBER);"));
        assertNull(ShellTypeHelper.parseTypeName("DROP TYPE T_ADDRESS"));
        assertNull(ShellTypeHelper.parseTypeName(null));
    }

    /**
     * 执行detect类型Statements处理
     */
    @Test
    public void detectTypeStatements() {
        assertTrue(ShellTypeHelper.isCreateTypeSql("CREATE TYPE T_ADDRESS AS OBJECT (CITY VARCHAR2(100))"));
        assertTrue(ShellTypeHelper.isCreateTypeSql("  create or replace type T_ADDRESS as object (CITY VARCHAR2(100))"));
        assertTrue(ShellTypeHelper.isCreateTypeSql("CREATE DOMAIN T_POSITIVE AS INTEGER"));
        assertTrue(ShellTypeHelper.isCreateTypeSql("CREATE TYPE BODY T_ADDRESS AS BEGIN END;"));
        assertTrue(ShellTypeHelper.isCreateTypeSql("ALTER TYPE T_ADDRESS ADD ATTRIBUTE (N NUMBER)"));
        assertTrue(ShellTypeHelper.isCreateTypeSql("CREATE CLASS T_DM AS OBJECT (N NUMBER)"));
        assertTrue(!ShellTypeHelper.isCreateTypeSql("DROP TYPE T_ADDRESS"));
        assertTrue(!ShellTypeHelper.isCreateTypeSql(null));
        assertTrue(ShellTypeHelper.isDropTypeSql("DROP TYPE T_ADDRESS"));
        assertTrue(ShellTypeHelper.isDropTypeSql("DROP DOMAIN IF EXISTS T_POSITIVE"));
        assertTrue(ShellTypeHelper.isDropTypeSql("DROP TYPE BODY T_ADDRESS"));
        assertTrue(ShellTypeHelper.isDropTypeSql("DROP CLASS T_DM"));
        assertTrue(!ShellTypeHelper.isDropTypeSql("CREATE TYPE T_ADDRESS AS OBJECT (CITY VARCHAR2(100))"));
        assertTrue(!ShellTypeHelper.isDropTypeSql(null));
    }

    /**
     * 替换类型Statements
     */
    @Test
    public void replaceTypeStatements() {
        // OR REPLACE / ALTER 为原地修改，保存时不应先删除原类型
        assertTrue(ShellTypeHelper.isReplaceTypeSql("CREATE OR REPLACE TYPE T_ADDRESS AS OBJECT (CITY VARCHAR2(100))"));
        assertTrue(ShellTypeHelper.isReplaceTypeSql("ALTER TYPE T_ADDRESS ADD ATTRIBUTE (N NUMBER)"));
        assertTrue(ShellTypeHelper.isReplaceTypeSql("CREATE OR REPLACE EDITIONABLE TYPE T_ADDRESS AS OBJECT (N NUMBER)"));
        assertTrue(ShellTypeHelper.isReplaceTypeSql("CREATE OR REPLACE CLASS T_DM AS OBJECT (N NUMBER)"));
        assertTrue(!ShellTypeHelper.isReplaceTypeSql("CREATE TYPE T_ADDRESS AS OBJECT (CITY VARCHAR2(100))"));
        assertTrue(!ShellTypeHelper.isReplaceTypeSql("DROP TYPE T_ADDRESS"));
        assertTrue(!ShellTypeHelper.isReplaceTypeSql(null));
    }

    /**
     * 执行stripTerminator处理
     */
    @Test
    public void stripTerminator() {
        assertEquals("CREATE TYPE T_A AS OBJECT (N NUMBER)",
                ShellTypeHelper.stripTerminator("CREATE TYPE T_A AS OBJECT (N NUMBER);"));
        assertEquals("CREATE TYPE T_A AS OBJECT (N NUMBER)",
                ShellTypeHelper.stripTerminator("CREATE TYPE T_A AS OBJECT (N NUMBER);  "));
        assertEquals("SELECT 1", ShellTypeHelper.stripTerminator("SELECT 1"));
        assertNull(ShellTypeHelper.stripTerminator(null));
    }

    /**
     * 执行all类型ModelsImplement数据库类型Definition处理
     */
    @Test
    public void allTypeModelsImplementDBTypeDefinition() {
        List<DBType> types = List.of(
                new OracleTypeDefinition(),
                new PostgresqlTypeDefinition(),
                new SqlServerTypeDefinition(),
                new DamengTypeDefinition()
        );
        for (DBType type : types) {
            type.setName("T_ADDRESS");
            type.setObjectType("OBJECT");
            type.setCreateDefinition("CREATE TYPE T_ADDRESS AS OBJECT (N NUMBER)");
            assertEquals(type.getClass().getSimpleName(), "T_ADDRESS", type.getName());
            assertEquals(type.getClass().getSimpleName(), "OBJECT", type.getObjectType());
            assertEquals(type.getClass().getSimpleName(), "CREATE TYPE T_ADDRESS AS OBJECT (N NUMBER)",
                    type.getCreateDefinition());
        }
    }

    /**
     * 执行allClientsExposeShared类型Contracts处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allClientsExposeSharedTypeContracts() throws NoSuchMethodException {
        // DBClient 提供公共类型契约，不支持的数据库使用默认空实现
        List<Class<?>> clients = List.of(
                ShellOracleClient.class,
                ShellDb2Client.class,
                ShellPostgresqlClient.class,
                ShellSqlServerClient.class,
                ShellDamengClient.class
        );
        assertNotNull(DBClient.class.getMethod("selectTypes", DBTypeSelectParam.class));
        assertNotNull(DBClient.class.getMethod("showCreateType", DBType.class));
        assertNotNull(DBClient.class.getMethod("existType", DBType.class));
        assertNotNull(DBClient.class.getMethod("dropType", DBType.class));
        assertNotNull(DBClient.class.getMethod("dropTypeIfExists", DBType.class));
        for (Class<?> client : clients) {
            assertNotNull(client.getSimpleName(),
                    client.getDeclaredMethod("selectTypes", DBTypeSelectParam.class));
            assertThrows(client.getSimpleName() + " 不应保留多参数 showCreateType",
                    NoSuchMethodException.class, () ->
                            client.getMethod("showCreateType", String.class, String.class, String.class));
            assertThrows(client.getSimpleName() + " 不应再声明 selectTypeDefinition",
                    NoSuchMethodException.class, () ->
                            client.getMethod("selectTypeDefinition", String.class, String.class, String.class));
            assertThrows(client.getSimpleName() + " 不应保留多参数 existType",
                    NoSuchMethodException.class, () ->
                            client.getMethod("existType", String.class, String.class, String.class));
            assertThrows(client.getSimpleName() + " 不应保留多参数 dropType",
                    NoSuchMethodException.class, () ->
                            client.getMethod("dropType", String.class, String.class, String.class, String.class));
            assertNotNull(client.getSimpleName(),
                    client.getMethod("executeTypeSql", String.class, String.class, List.class));
        }
    }

    /**
     * 执行allSchemaNodesSupport类型目标处理
     */
    @Test
    public void allSchemaNodesSupportTypeTarget() {
        List<Class<?>> nodes = List.of(
                ShellOracleSchemaTreeItem.class,
                ShellPostgresqlSchemaTreeItem.class,
                ShellSqlServerSchemaTreeItem.class,
                ShellDamengSchemaTreeItem.class
        );
        for (Class<?> node : nodes) {
            assertTrue(node.getSimpleName(), ShellTypeTarget.class.isAssignableFrom(node));
        }
    }

    /**
     * 执行allTabPanesHandle类型Events处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allTabPanesHandleTypeEvents() throws NoSuchMethodException {
        List<Class<?>> panes = List.of(
                ShellOracleTabPane.class,
                ShellPostgresqlTabPane.class,
                ShellSqlServerTabPane.class,
                ShellDamengTabPane.class
        );
        for (Class<?> pane : panes) {
            assertNotNull(pane.getSimpleName(),
                    pane.getDeclaredMethod("onTypeDesign",
                            ShellDBTypeDesignEvent.class));
            assertNotNull(pane.getSimpleName(),
                    pane.getDeclaredMethod("onTypeDropped",
                            ShellDBTypeDroppedEvent.class));
        }
    }

    /**
     * 查询类型参数Bean
     */
    @Test
    public void selectTypeParamBean() {
        DBTypeSelectParam param = new DBTypeSelectParam("SCOPE", "SCOPE", "T_ADDRESS");
        assertEquals("SCOPE", param.getScope());
        assertEquals("T_ADDRESS", param.getTypeName());
        DBTypeSelectParam all = new DBTypeSelectParam("SCOPE", "SCOPE", null);
        assertEquals("SCOPE", all.getScope());
        assertNull(all.getTypeName());
        DBTypeSelectParam bean = new DBTypeSelectParam("PUBLIC", null, "MOOD");
        assertEquals("PUBLIC", bean.getScope());
        assertEquals("MOOD", bean.getTypeName());
    }

    /**
     * 在JavaFX线程执行任务并等待完成
     *
     */
    @Test
    public void typeMenuOrderMatchesFunctionAndView() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            ShellDBTypeTreeItem item = new ShellDBTypeTreeItem(new TestType("T_OLD", "OBJECT"), view, new TestTarget());
            List<MenuItem> items = item.getMenuItems();
            assertEquals(8, items.size());
            assertEquals(ShellI18nHelper.designType(), items.get(0).getText());
            assertEquals(ShellI18nHelper.renameType(), items.get(1).getText());
            assertTrue(items.get(3) instanceof SeparatorMenuItem);
            assertEquals(ShellI18nHelper.cloneType(), items.get(4).getText());
            assertEquals(I18nHelper.typeInfo(), items.get(5).getText());
            assertTrue(items.get(6) instanceof SeparatorMenuItem);
            assertEquals(I18nHelper.copy(), items.get(7).getText());
        });
    }

    /**
     * 执行all类型TargetsSupport重命名Clone处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allTypeTargetsSupportRenameAndClone() throws NoSuchMethodException {
        List<Class<?>> nodes = List.of(
                ShellOracleSchemaTreeItem.class,
                ShellPostgresqlSchemaTreeItem.class,
                ShellSqlServerSchemaTreeItem.class,
                ShellDamengSchemaTreeItem.class);
        for (Class<?> node : nodes) {
            assertNotNull(node.getSimpleName(),
                    node.getMethod("renameType", String.class, String.class, String.class));
            assertNotNull(node.getSimpleName(),
                    node.getMethod("cloneType", String.class, String.class, String.class));
        }
    }

    /**
     * 执行allTabPanesHandle类型Renamed处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allTabPanesHandleTypeRenamed() throws NoSuchMethodException {
        List<Class<?>> panes = List.of(
                ShellOracleTabPane.class,
                ShellPostgresqlTabPane.class,
                ShellSqlServerTabPane.class,
                ShellDamengTabPane.class);
        for (Class<?> pane : panes) {
            assertNotNull(pane.getSimpleName(),
                    pane.getDeclaredMethod("onTypeRenamed", ShellDBTypeRenamedEvent.class));
        }
    }

    /**
     * 执行类型重命名DefinitionKeeps内容Qualifiers处理
     */
    @Test
    public void typeRenameDefinitionKeepsBodyAndQualifiers() {
        assertEquals("CREATE TYPE T_NEW AS OBJECT (N NUMBER)",
                ShellTypeHelper.renameDefinition("CREATE TYPE T_OLD AS OBJECT (N NUMBER)", "T_NEW"));
        String definition = "CREATE TYPE \"S\".\"T_OLD\" AS OBJECT (N NUMBER)\n"
                + "CREATE TYPE BODY \"S\".\"T_OLD\" AS END;";
        assertEquals("CREATE TYPE \"S\".\"T_NEW\" AS OBJECT (N NUMBER)\n"
                        + "CREATE TYPE BODY \"S\".\"T_NEW\" AS END;",
                ShellTypeHelper.renameDefinition(definition, "T_NEW"));
    }

    /**
     * 执行类型Renamed事件Keeps旧名称处理
     */
    @Test
    public void typeRenamedEventKeepsOldName() {
        ShellDBTypeRenamedEvent event = new ShellDBTypeRenamedEvent();
        TestType type = new TestType("T_OLD", "OBJECT");
        event.data(type);
        event.setOldName(type.getName());
        event.setNewName("T_NEW");
        type.setName("T_NEW");
        assertEquals("T_OLD", event.typeName());
        assertEquals("T_NEW", event.newTypeName());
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
}
