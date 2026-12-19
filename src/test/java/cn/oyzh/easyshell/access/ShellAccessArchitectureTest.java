package cn.oyzh.easyshell.access;

import cn.oyzh.common.db.AccessSqlDialect;
import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlDialects;
import cn.oyzh.common.db.SqlLexicalProfile;
import cn.oyzh.easyshell.controller.connect.access.ShellAddAccessConnectController;
import cn.oyzh.easyshell.controller.connect.access.ShellUpdateAccessConnectController;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.access.AccessDatabaseFileField;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallGroup;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessRecord;
import cn.oyzh.easyshell.access.object.AccessRecordFilter;
import cn.oyzh.easyshell.access.object.AccessRecordPrimaryKey;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.terminal.access.ShellAccessTerminalPane;
import cn.oyzh.easyshell.trees.connect.ShellConnectTreeItem;
import cn.oyzh.easyshell.trees.access.ShellAccessTreeView;
import cn.oyzh.easyshell.trees.access.root.ShellAccessRootTreeItem;
import cn.oyzh.easyshell.trees.access.table.ShellAccessTableTreeItem;
import cn.oyzh.easyshell.trees.access.terminal.ShellAccessTerminalTreeItem;
import cn.oyzh.easyshell.trees.access.view.ShellAccessViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.access.ShellAccessColumnUtil;
import cn.oyzh.fx.db.DBConnectionScope;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.db.util.DBColumnUtil;
import cn.oyzh.fx.db.util.DBDataUtil;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBViewBase;
import cn.oyzh.fx.gui.svg.glyph.database.AccessSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nResourceBundle;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.paint.Color;
import org.junit.BeforeClass;
import org.junit.Test;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Microsoft Access 接入的架构、UI 显隐、驱动清单与方言完整性测试。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellAccessArchitectureTest {

    /**
     * 连接表单 FXML 资源
     */
    private static final String ADD_FXML = "/fxml/connect/access/shellAddAccessConnect.fxml";
    private static final String UPDATE_FXML = "/fxml/connect/access/shellUpdateAccessConnect.fxml";

    /**
     * 8 种语言资源
     */
    private static final List<String> LOCALES = List.of(
            "en", "zh_CN", "zh_TW", "de", "fr_FR", "it_IT", "ja_JP", "ko_KR");

    /**
     * Access 新增的全部 i18n 键
     */
    private static final List<String> ACCESS_I18N_KEYS = List.of(
            "shell.access.file", "shell.access.fileTip", "shell.access.openFileTitle",
            "shell.access.selectFile", "shell.access.fileNotExist", "shell.access.pathNotFile",
            "shell.access.invalidExtension", "shell.access.createIfMissing",
            "shell.access.connectTimeout", "shell.access.readOnly",
            "shell.access.fileFormat", "shell.access.fileSize", "shell.access.modifiedTime",
            "shell.access.tableDescription");

    @BeforeClass
    public static void setUpClass() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 客户端按连接类型正确分派，数据工作流适配器已注册
     */
    @Test
    public void testClientTypeRoutingAndDataAdapters() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ACCESS);
        connect.setHost("sample.accdb");
        assertTrue(connect.isAccessType());
        assertFalse(connect.isJdbcType());
        assertTrue(ShellClientUtil.newClient(connect) instanceof ShellAccessClient);
        cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter adapter = ShellDataAdapters.of(DBDialect.ACCESS);
        assertNotNull("Access 数据工作流适配器必须注册", adapter);
        assertEquals(DBDialect.ACCESS, adapter.getDialect());
        assertNotNull("Access 数据能力必须注册", adapter.capabilities());
        assertTrue(adapter.capabilities().supportExportFormat("sql"));
        assertTrue(adapter.capabilities().supportExportFormat("csv"));
        assertTrue(adapter.capabilities().supportImportFormat("csv"));
        // 导出页第一步按能力隐藏不支持的格式，Access 不得出现 MongoDB 的 js 格式
        assertFalse("Access 导出格式不应包含 js", adapter.capabilities().supportExportFormat("js"));
        assertEquals("sql", adapter.capabilities().defaultExportFormat());
        assertTrue(adapter.capabilities().exportFormats().stream().noneMatch("js"::equalsIgnoreCase));
        assertEquals(ShellPrototype.ACCESS, ShellDataAdapters.prototypeOf(DBDialect.ACCESS));
    }

    /**
     * Access 客户端使用专用连接管理器与连接配置
     */
    @Test
    public void testClientUsesDedicatedConnectionManagerAndConfig() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ACCESS);
        connect.setHost("sample.accdb");
        ShellAccessClient client = new ShellAccessClient(connect);
        assertTrue(client.getConnManager() instanceof ShellAccessConnManager);
        assertTrue(((ShellAccessConnManager) client.getConnManager()).getConfig() instanceof ShellAccessConnConfig);
        // 原生协议：不继承通用 JDBC 客户端及其连接配置/管理器
        assertFalse(cn.oyzh.easyshell.jdbc.ShellJdbcClient.class.isInstance(client));
        assertFalse(cn.oyzh.easyshell.jdbc.ShellJdbcConnManager.class.isAssignableFrom(ShellAccessConnManager.class));
        assertFalse(cn.oyzh.easyshell.jdbc.ShellJdbcConnConfig.class.isAssignableFrom(ShellAccessConnConfig.class));
    }

    /**
     * base-common 与 fx-db 的 Access 方言实现
     */
    @Test
    public void testBaseDialectAndUtilities() {
        assertEquals(SqlDatabase.ACCESS, SqlDialects.parse("ACCESS"));
        assertEquals(SqlDatabase.ACCESS, SqlDialects.parse("UCANACCESS"));
        assertEquals(SqlDatabase.ACCESS, SqlDialects.parse("MSACCESS"));
        assertEquals(SqlDatabase.ACCESS, SqlDialects.parse(" microsoft access "));
        assertTrue(SqlDialects.get(SqlDatabase.ACCESS) instanceof AccessSqlDialect);
        assertTrue(SqlLexicalProfile.ACCESS.isBracketIdentifier());
        assertTrue(SqlAnalyzer.isQuery("SELECT 1 FROM t", SqlDatabase.ACCESS));
        assertFalse(SqlAnalyzer.isQuery("CREATE TABLE t (id LONG)", SqlDatabase.ACCESS));
        assertFalse(SqlAnalyzer.isQuery("INSERT INTO t VALUES (1)", SqlDatabase.ACCESS));

        assertEquals(DBConnectionScope.SINGLE, DBDialect.ACCESS.connectionScope());
        assertEquals(DBScopeLevel.DATABASE, DBDialect.ACCESS.scopeLevel());
        assertTrue(DBDialect.ACCESS.connectSingle());
        assertFalse(DBDialect.ACCESS.supportSchema());
        assertFalse(DBDialect.ACCESS.indexDropOnTable());

        assertEquals("`tbl`", DBUtil.wrap("tbl", DBDialect.ACCESS));
        assertEquals("`tbl`", DBUtil.wrap("`tbl`", DBDialect.ACCESS));
        assertEquals("`a``b`", DBUtil.wrap("a`b", DBDialect.ACCESS));
        assertTrue(DBColumnUtil.isDateTimeType(DBDialect.ACCESS, "DATETIME"));
        assertTrue(DBColumnUtil.isDateTimeType(DBDialect.ACCESS, "TIMESTAMP"));
        assertFalse(DBColumnUtil.isDateTimeType(DBDialect.ACCESS, "DATE"));
        assertEquals("a''b", DBDataUtil.escapeQuotes("a'b", DBDialect.ACCESS));
    }

    /**
     * 驱动清单条目完整，Access 模板不进入通用 JDBC 兼容模板
     */
    @Test
    public void testDriverManifestEntryAndRegistry() throws Exception {
        JSONObject root;
        try (InputStream input = this.getClass().getResourceAsStream("/driver/drivers.json")) {
            assertNotNull("missing drivers.json", input);
            root = JSON.parseObject(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
        JSONArray drivers = root.getJSONArray("drivers");
        JSONObject access = null;
        for (int i = 0; i < drivers.size(); i++) {
            JSONObject driver = drivers.getJSONObject(i);
            if ("ucanaccess".equals(driver.getString("id"))) {
                access = driver;
                break;
            }
        }
        assertNotNull("ucanaccess driver missing", access);
        assertEquals("Microsoft Access (UCanAccess)", access.getString("name"));
        assertEquals("ACCESS", access.getString("type"));
        assertEquals(List.of("jdbc"), access.getJSONArray("protocols").toJavaList(String.class));
        assertEquals("io.github.spannm:ucanaccess:5.4.0@uber", access.getString("maven"));
        assertEquals("5.4.0", access.getString("latestVersion"));
        assertEquals("ucanaccess-5.4.0-uber.jar", access.getString("jarFile"));
        assertEquals("net.ucanaccess.jdbc.UcanaccessDriver", access.getString("driverClass"));
        assertEquals("declared", access.getString("dependencyMode"));
        assertTrue(access.getBooleanValue("autoDownload"));
        assertEquals(List.of("jdbc:ucanaccess://{path}"),
                access.getJSONArray("urlPatterns").toJavaList(String.class));
        assertFalse(access.containsKey("tags"));
        assertTrue(access.getJSONArray("aliases").contains("accdb"));
        assertTrue(access.getJSONArray("aliases").contains("mdb"));

        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.contains("ACCESS"));
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.indexOf("ACCESS")
                < ShellJdbcDriverContext.SUPPORTED_TYPES.indexOf("JDBC"));
        ShellJdbcDriverContext.initialize();
        List<JdbcDriver> installed = ShellJdbcDriverContext.MANAGER.list();
        JdbcDriver driver = JdbcDriverRegistryAccess.findById(installed, "ucanaccess");
        assertNotNull("ucanaccess should be loaded from manifest", driver);
        assertEquals("ACCESS", driver.getType());
        assertEquals("Microsoft Access", ShellDriverInstallGroup.typeLabel(driver));
        assertTrue(ShellJdbcHelper.templates().stream()
                .noneMatch(item -> "ucanaccess".equals(item.getId())));
        assertTrue(ShellJdbcDriverContext.MANAGER.matchDrivers("jdbc:ucanaccess:///tmp/a.accdb").stream()
                .anyMatch(item -> "ucanaccess".equals(item.getId())));
    }

    /**
     * 主页信息字段：文件格式/大小/修改时间齐全且格式判定正确
     */
    @Test
    public void testHomeTabInfoFields() throws Exception {
        String homeFxml = this.resourceText("/tabs/access/home/shellAccessHomeTab.fxml");
        for (String id : List.of("type", "version", "filePath", "fileFormat", "fileSize", "modifiedTime", "readOnly")) {
            assertTrue("Access 主页缺少字段: " + id, homeFxml.contains("fx:id=\"" + id + "\""));
        }
        assertTrue(homeFxml.contains("%shell.access.fileFormat"));
        assertTrue(homeFxml.contains("%shell.access.fileSize"));
        assertTrue(homeFxml.contains("%shell.access.modifiedTime"));
        assertEquals("ACE (.accdb)", ShellAccessHelper.fileFormat("/tmp/demo.accdb"));
        assertEquals("Jet (.mdb)", ShellAccessHelper.fileFormat("/tmp/demo.mdb"));
        assertEquals("", ShellAccessHelper.fileFormat("/tmp/demo.db"));
        assertEquals("", ShellAccessHelper.fileFormat(""));
    }

    /**
     * 8 种语言都包含 Access 全部文案
     */
    @Test
    public void testI18nKeysAcrossAllLocales() throws Exception {
        Set<String> english = this.accessKeys("/i18n_en.properties");
        assertEquals(Set.copyOf(ACCESS_I18N_KEYS), english);
        for (String locale : LOCALES) {
            Set<String> keys = this.accessKeys("/i18n_" + locale + ".properties");
            assertEquals("missing Access keys in i18n_" + locale, english, keys);
        }
        // 中文文案确实转为中文而非保留英文键值
        Properties zh = new Properties();
        try (InputStream input = this.getClass().getResourceAsStream("/i18n_zh_CN.properties")) {
            assertNotNull(input);
            zh.load(input);
        }
        assertTrue(zh.getProperty("shell.access.file").contains("数据库"));
    }

    /**
     * 连接控制器注解、FXML 资源与引导页卡片
     */
    @Test
    public void testConnectionControllersAndFxmlResources() throws Exception {
        StageAttribute add = ShellAddAccessConnectController.class.getAnnotation(StageAttribute.class);
        StageAttribute update = ShellUpdateAccessConnectController.class.getAnnotation(StageAttribute.class);
        assertNotNull(add);
        assertNotNull(update);
        assertEquals(ADD_FXML, add.value());
        assertEquals(UPDATE_FXML, update.value());
        assertEquals(FXStageStyle.EXTENDED, add.stageStyle());
        assertEquals(FXStageStyle.EXTENDED, update.stageStyle());
        assertEquals(javafx.stage.Modality.APPLICATION_MODAL, add.modality());
        assertEquals(StageController.class, ShellAddAccessConnectController.class.getSuperclass());
        assertEquals(StageController.class, ShellUpdateAccessConnectController.class.getSuperclass());
        assertTrue(StageController.class.isAssignableFrom(ShellUpdateAccessConnectController.class));
        assertTrue(AccessDatabaseFileField.class.isAssignableFrom(
                Class.forName("cn.oyzh.easyshell.fx.access.AccessDatabaseFileField")));
        assertEquals("cn.oyzh.easyshell.fx.access", AccessDatabaseFileField.class.getPackageName());

        // FXML 内容与控件
        for (String resource : List.of(ADD_FXML, UPDATE_FXML)) {
            String content = this.resourceText(resource);
            assertTrue(content.contains("fx:controller=\"cn.oyzh.easyshell.controller.connect.access."
                    + (resource.equals(ADD_FXML) ? "ShellAddAccessConnectController" : "ShellUpdateAccessConnectController")
                    + "\""));
            assertTrue(content.contains("AccessDatabaseFileField fx:id=\"filePath\""));
            assertTrue(content.contains("fx:id=\"readOnly\""));
            assertTrue(content.contains("fx:id=\"createIfMissing\""));
            assertTrue(content.contains("fx:id=\"connectTimeOut\""));
            assertTrue(content.contains("fx:id=\"osType\""));
            assertTrue(content.contains("fx:id=\"env\""));
            assertTrue(content.contains("fx:id=\"remark\""));
            assertTrue(content.contains("ShellDriverProviderPane fx:id=\"driverPane\""));
            assertTrue(content.contains("%shell.access.file"));
            assertTrue(content.contains("%shell.access.fileTip"));
            assertTrue(content.contains("%shell.access.createIfMissing"));
            assertTrue(content.contains("%shell.access.connectTimeout"));
            assertTrue(content.contains("%shell.access.readOnly"));
            assertFalse(content.contains("fx:id=\"password\""));
            assertFalse(content.contains("fx:id=\"host\""));
        }
        assertTrue(this.resourceText(ADD_FXML).contains("onAction=\"#add\""));
        assertTrue(this.resourceText(UPDATE_FXML).contains("onAction=\"#update\""));
        // DOM 格式正确
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        for (String resource : List.of(ADD_FXML, UPDATE_FXML)) {
            Document document = factory.newDocumentBuilder().parse(
                    new java.io.ByteArrayInputStream(this.resourceText(resource).getBytes(StandardCharsets.UTF_8)));
            assertNotNull(document.getDocumentElement());
        }
        // 引导页卡片
        String guide = this.resourceText("/fxml/connect/shellAddConnectGuid.fxml");
        assertTrue(guide.contains("userData=\"access\""));
        int card = guide.indexOf("userData=\"access\"");
        int cardEnd = guide.indexOf("</FXRadioButton>", card);
        String accessCard = guide.substring(card, cardEnd);
        assertTrue(accessCard.contains("AccessSVGGlyph"));
        assertTrue(accessCard.contains("text=\"Access\""));
        // 路由与查询过滤引用
        String guideController = this.sourceText(
                "cn/oyzh/easyshell/controller/connect/ShellAddConnectGuidController.java");
        assertTrue(guideController.contains("ShellPrototype.ACCESS.equalsIgnoreCase(userData)"));
        assertTrue(guideController.contains("ShellViewFactory.addAccessConnect(group)"));
        String connectItem = this.sourceText("cn/oyzh/easyshell/trees/connect/ShellConnectTreeItem.java");
        assertTrue(connectItem.contains("ShellViewFactory.updateAccessConnect(this.value)"));
        String connectField = this.sourceText("cn/oyzh/easyshell/fx/connect/ShellConnectTextField.java");
        assertTrue(connectField.contains("store.loadAccessType()"));
        String connectStore = this.sourceText("cn/oyzh/easyshell/store/ShellConnectStore.java");
        assertTrue(connectStore.contains("public List<ShellConnect> loadAccessType()"));
        // i18n 辅助方法
        assertNotNull(ShellI18nHelper.shellAccessOpenFileTitle());
        assertFalse(ShellI18nHelper.shellAccessOpenFileTitle().isBlank());
        assertFalse("shell.access.openFileTitle".equals(ShellI18nHelper.shellAccessOpenFileTitle()));
        assertFalse(ShellI18nHelper.shellAccessSelectFile().isBlank());
        assertFalse(ShellI18nHelper.shellAccessFileNotExist().isBlank());
        assertFalse(ShellI18nHelper.shellAccessPathNotFile().isBlank());
        assertFalse(ShellI18nHelper.shellAccessInvalidExtension().isBlank());
    }

    /**
     * 连接引导控件：Access 图标与连接节点颜色
     */
    @Test
    public void testAccessGlyphAndConnectTreeColor() throws Exception {
        // Access 图标必须是 SVGLoader 可解析的单色路径（渐变/defs/rect/style 会被忽略导致渲染成色块）
        String accessSvg = this.resourceText("/fx-svg/database/access.svg");
        assertTrue(accessSvg.contains("<path "));
        assertFalse(accessSvg.contains("gradient"));
        assertFalse(accessSvg.contains("<defs"));
        assertFalse(accessSvg.contains("<rect"));
        assertFalse(accessSvg.contains("style="));
        this.runFx(() -> {
            SVGGlyph glyph = ShellOsTypeComboBox.getGlyph("access");
            assertTrue(glyph instanceof AccessSVGGlyph);
            ShellConnect connect = new ShellConnect();
            connect.setId("access-color");
            connect.setName("color.accdb");
            connect.setType(ShellPrototype.ACCESS);
            ShellConnectTreeItem item = new ShellConnectTreeItem(connect, null);
            assertTrue(item.isAccessType());
            assertEquals(Color.valueOf("#A4373A"), item.getValue().extraColor());
        });
        // 新增/修改连接控件使用该专用文件选择框
        this.runFx(() -> {
            AccessDatabaseFileField field = new AccessDatabaseFileField();
            field.initNode();
            assertTrue(field.isEditable());
        });
    }

    /**
     * JS / JavaFX 连接表单可加载
     */
    @Test
    public void testFxmlResourcesLoadWithControllers() throws Exception {
        this.runFx(() -> {
            // 本地 base-i18n 快照可能缺少较新的 base.protocolType，仅在本测试中回退为键名，
            // 仍按项目真实资源包解析 Access 文案
            java.util.ResourceBundle resources = new java.util.ResourceBundle() {
                @Override
                protected Object handleGetObject(String key) {
                    try {
                        return I18nResourceBundle.INSTANCE.getString(key);
                    } catch (java.util.MissingResourceException ex) {
                        return key;
                    }
                }

                @Override
                public boolean containsKey(String key) {
                    return true;
                }

                @Override
                public java.util.Enumeration<String> getKeys() {
                    return I18nResourceBundle.INSTANCE.getKeys();
                }
            };
            for (String resource : List.of(ADD_FXML, UPDATE_FXML)) {
                URL url = this.getClass().getResource(resource);
                assertNotNull("Missing resource: " + resource, url);
                FXMLLoader loader = new FXMLLoader(url);
                loader.setResources(resources);
                Object root = loader.load();
                assertNotNull(root);
                assertNotNull(loader.getController());
            }
        });
    }

    /**
     * Access 树功能对齐：表/视图/索引/查询/终端五组，表与视图具备完整设计入口，
     * 触发器/函数/过程分组依旧隐藏。
     */
    @Test
    public void testAccessTreeGroupsAndHiddenMenus() throws Throwable {
        Path dir = Files.createTempDirectory("easyshell-access-arch-");
        Path file = dir.resolve("arch.accdb");
        ShellConnect connect = new ShellConnect();
        connect.setId("access-arch-test");
        connect.setName("arch.accdb");
        connect.setType(ShellPrototype.ACCESS);
        connect.setOsType(ShellPrototype.ACCESS);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("createIfMissing=true");
        ShellAccessClient client = new ShellAccessClient(connect);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE arch_tbl (id COUNTER PRIMARY KEY, v TEXT(20))");
            this.runFx(() -> {
                ShellAccessTreeView treeView = new ShellAccessTreeView();
                treeView.setClient(client);
                ShellAccessRootTreeItem root = treeView.root();
                assertTrue(root.getValue().graphic() instanceof AccessSVGGlyph);
                root.loadChild();
                assertTrue(root instanceof cn.oyzh.easyshell.db.index.ShellIndexTarget);
                assertTrue(root instanceof cn.oyzh.easyshell.db.table.ShellTableTarget<?>);
                assertEquals(5, root.getChildren().size());
                assertTrue(root.getChildren().get(0) instanceof ShellDBTablesTreeItem);
                assertTrue(root.getChildren().get(1) instanceof ShellDBViewsTreeItem);
                assertTrue(root.getChildren().get(2) instanceof ShellDBIndexesTreeItem);
                assertTrue(root.getChildren().get(3) instanceof ShellDBQueriesTreeItem);
                assertTrue(root.getChildren().get(4) instanceof ShellAccessTerminalTreeItem);
                for (var child : root.getChildren()) {
                    assertFalse(child instanceof ShellDBTriggersTreeItem);
                    assertFalse(child instanceof ShellDBFunctionsTreeItem);
                    assertFalse(child instanceof ShellDBProceduresTreeItem);
                }

                // 表节点复用公共完整菜单（打开/设计/重命名/清空/截断/删除/转储/导出/克隆/信息）
                ShellDBTablesTreeItem<?> tableGroup =
                        (ShellDBTablesTreeItem<?>) root.getChildren().get(0);
                tableGroup.loadChildSync();
                assertEquals(1, tableGroup.unfilteredChildrenSize());
                ShellAccessTableTreeItem tableItem = (ShellAccessTableTreeItem) tableGroup.unfilteredChildren().getFirst();
                assertTrue(tableItem.tableName().equalsIgnoreCase("arch_tbl"));
                List<MenuItem> tableMenu = tableItem.getMenuItems();
                assertTrue(tableMenu.size() >= 10);
                String tableSource = this.sourceText(
                        "cn/oyzh/easyshell/trees/access/table/ShellAccessTableTreeItem.java");
                assertFalse(tableSource.contains("public List<MenuItem> getMenuItems"));
                assertTrue(tableSource.contains("loadTableInfo"));

                // 视图节点复用公共完整菜单（打开/设计/重命名/删除/导出/克隆/信息），记录只读
                cn.oyzh.easyshell.access.object.AccessView accessView =
                        new cn.oyzh.easyshell.access.object.AccessView();
                accessView.setName("v1");
                ShellAccessViewTreeItem viewItem = new ShellAccessViewTreeItem(accessView, treeView);
                List<MenuItem> viewMenu = viewItem.getMenuItems();
                assertTrue(viewMenu.size() >= 7);
                Method readonly = ShellAccessViewTreeItem.class.getDeclaredMethod("recordReadonly");
                readonly.setAccessible(true);
                assertEquals(Boolean.TRUE, readonly.invoke(viewItem));
                String viewSource = this.sourceText(
                        "cn/oyzh/easyshell/trees/access/view/ShellAccessViewTreeItem.java");
                assertFalse(viewSource.contains("public List<MenuItem> getMenuItems"));
                assertTrue(viewSource.contains("renameObject"));
                assertTrue(viewSource.contains("dropObject"));

                // 设计页与选项面板资源存在
                assertNotNull(this.getClass().getResource("/tabs/access/table/shellAccessTableOptions.fxml"));
                assertNotNull(this.getClass().getResource("/tabs/access/table/shellAccessTableColumnExtra.fxml"));
                String tabPaneSource = this.sourceText("cn/oyzh/easyshell/tabs/access/ShellAccessTabPane.java");
                assertTrue(tabPaneSource.contains("openTableDesign"));
                assertTrue(tabPaneSource.contains("openViewDesign"));
                assertTrue(tabPaneSource.contains("onTableDesign"));
                assertTrue(tabPaneSource.contains("onViewDesign"));

                // 查询目标使用 Access 方言，结果作用域取库名
                ShellQueryTarget queryTarget = ShellQueryTargets.of(root);
                assertNotNull(queryTarget);
                assertEquals(DBDialect.ACCESS, queryTarget.getDialect());
                assertEquals(connect.getName(), queryTarget.scope());
                DBColumnBase scopeColumn = new DBColumnBase(DBDialect.ACCESS);
                scopeColumn.setDbName("SCOPE_DB");
                DBQueryResult queryResult = new DBQueryResult() {
                    @Override
                    public void parseResult(ResultSet resultSet, Connection connection, boolean readonly) {
                    }
                };
                queryResult.setColumns(DBColumns.of(List.of(scopeColumn)));
                assertEquals("SCOPE_DB", queryTarget.scope(queryResult));
                // 查询结果页导出必须绑定导出操作，否则点击导出无任何反应
                java.lang.reflect.Field exportOp = queryTarget.getClass().getDeclaredField("exportOp");
                exportOp.setAccessible(true);
                assertNotNull("Access 查询目标必须绑定导出操作", exportOp.get(queryTarget));

                // 终端目标按 Access 原生分支创建 Access 终端
                ShellTerminalTarget terminalTarget = ShellTerminalTargets.of(root);
                assertNotNull(terminalTarget);
                assertEquals(DBDialect.ACCESS, terminalTarget.getDialect());
                DBTerminalPane pane = terminalTarget.newTerminalPane();
                assertTrue(pane instanceof ShellAccessTerminalPane);
                assertSame(client, ((ShellAccessTerminalPane) pane).getClient());
            });
        } finally {
            client.close();
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
    }

    /**
     * 记录目标对 Access 使用原生 Access 记录实现
     */
    @Test
    public void testRecordTargetsUseJdbcObjects() throws Exception {
        DBColumnBase id = new DBColumnBase(DBDialect.ACCESS);
        id.setName("id");
        id.setPrimaryKey(true);
        DBColumnBase name = new DBColumnBase(DBDialect.ACCESS);
        name.setName("name");
        var record = ShellRecordTargets.createRecord(DBDialect.ACCESS, List.of(id, name));
        assertTrue(record instanceof AccessRecord);
        Object key = ShellRecordTargets.createKey(id, record);
        assertTrue(key instanceof AccessRecordPrimaryKey);
        Method createFilter = ShellRecordTargets.class.getDeclaredMethod("createFilter", DBDialect.class);
        createFilter.setAccessible(true);
        assertTrue(createFilter.invoke(null, DBDialect.ACCESS) instanceof AccessRecordFilter);
        assertNull(createFilter.invoke(null, DBDialect.MONGODB));
    }

    /**
     * 列初始化器与 Access 方言注册存在
     */
    @Test
    public void testColumnInitializerRegistered() throws Exception {
        String app = this.sourceText("cn/oyzh/easyshell/EasyShellApp.java");
        assertTrue(app.contains("DBColumnFieldManager.registerInitializer(DBDialect.ACCESS, ShellAccessColumnUtil::init)"));
        ShellAccessColumnUtil.init();
    }

    /**
     * 列类型能力按强类型登记：数值/布尔/日期不得退化为文本或字符串样式
     */
    @Test
    public void testColumnTypeCapabilitiesMatchRealType() {
        ShellAccessColumnUtil.init();
        // 整数
        AccessColumn integer = new AccessColumn();
        integer.setType("INTEGER");
        assertTrue(integer.supportInteger());
        assertFalse(integer.supportText());
        assertFalse(integer.supportString());
        assertEquals(Color.valueOf("#D7EED0"), DBNodeUtil.getNodeBackground(integer));
        // 小数
        AccessColumn decimal = new AccessColumn();
        decimal.setType("DECIMAL");
        assertTrue(decimal.supportDigits());
        assertFalse(decimal.supportText());
        assertFalse(decimal.supportString());
        assertEquals(Color.valueOf("#CDECFA"), DBNodeUtil.getNodeBackground(decimal));
        // 布尔
        AccessColumn bool = new AccessColumn();
        bool.setType("BOOLEAN");
        assertTrue(bool.supportBoolean());
        assertFalse(bool.supportText());
        assertFalse(bool.supportString());
        assertEquals(Color.valueOf("#FAE1E4"), DBNodeUtil.getNodeBackground(bool));
        // 日期时间
        AccessColumn timestamp = new AccessColumn();
        timestamp.setType("TIMESTAMP");
        assertTrue(timestamp.supportTimestamp());
        assertFalse(timestamp.supportText());
        assertEquals(Color.valueOf("#F1E1F5"), DBNodeUtil.getNodeBackground(timestamp));
        AccessColumn date = new AccessColumn();
        date.setType("DATE");
        assertFalse(date.supportText());
        assertTrue(date.isDateType());
        AccessColumn time = new AccessColumn();
        time.setType("TIME");
        assertFalse(time.supportText());
        assertTrue(time.isTimeType());
        // 文本类保持文本样式
        AccessColumn varchar = new AccessColumn();
        varchar.setType("VARCHAR");
        assertTrue(varchar.supportText());
        assertTrue(varchar.supportString());
        assertEquals(Color.valueOf("#A1C9D1"), DBNodeUtil.getNodeBackground(varchar));
        AccessColumn memo = new AccessColumn();
        memo.setType("LONGVARCHAR");
        assertTrue(memo.supportText());
        assertEquals(Color.valueOf("#A1C9D1"), DBNodeUtil.getNodeBackground(memo));
        // COUNTER 是整数自增主键，不能按文本处理
        AccessColumn counter = new AccessColumn();
        counter.setType("COUNTER");
        assertFalse(counter.supportText());
        assertFalse(counter.supportString());
    }

    /**
     * 读取 i18n 中 Access 相关键
     */
    private Set<String> accessKeys(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream input = this.getClass().getResourceAsStream(resource)) {
            assertNotNull("Missing i18n resource: " + resource, input);
            properties.load(input);
        }
        return properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith("shell.access."))
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * 读取 classpath 资源文本
     */
    private String resourceText(String resource) throws Exception {
        try (InputStream input = this.getClass().getResourceAsStream(resource)) {
            assertNotNull("Missing resource: " + resource, input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 读取主源码文本
     */
    private String sourceText(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java", relative), StandardCharsets.UTF_8);
    }

    /**
     * 在 JavaFX 线程执行断言，并回传异常
     */
    private void runFx(ThrowingRunnable action) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            if (error.get() instanceof AssertionError assertionError) {
                throw assertionError;
            }
            throw new AssertionError("JavaFX action failed", error.get());
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    /**
     * 避免直接依赖 registry 的私有查找实现：按 id 获取驱动
     */
    private static final class JdbcDriverRegistryAccess {
        private JdbcDriverRegistryAccess() {
        }

        static JdbcDriver findById(List<JdbcDriver> drivers, String id) {
            for (JdbcDriver driver : drivers) {
                if (id.equals(driver.getId())) {
                    return driver;
                }
            }
            return null;
        }
    }
}
