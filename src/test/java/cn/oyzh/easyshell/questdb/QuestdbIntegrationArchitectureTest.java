package cn.oyzh.easyshell.questdb;

import cn.oyzh.common.db.QuestdbSqlDialect;
import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlDialects;
import cn.oyzh.common.db.SqlLexicalProfile;
import cn.oyzh.easyshell.controller.connect.questdb.ShellAddQuestdbConnectController;
import cn.oyzh.easyshell.controller.connect.questdb.ShellUpdateQuestdbConnectController;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallGroup;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.questdb.object.QuestdbRecordFilter;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.fx.db.DBConnectionScope;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.svg.glyph.database.QuestDBSVGGlyph;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nResourceBundle;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import org.junit.BeforeClass;
import org.junit.Test;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * QuestDB 接入架构与资源完整性测试。
 * <p>
 * 覆盖 base 方言、fx-db 方言标志、专用客户端与连接配置、驱动清单、图标、
 * FXML/控制器/8 语言 i18n、LLM 工具资源、字段类型能力与各入口接线。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbIntegrationArchitectureTest {

    private static final String ADD_FXML = "/fxml/connect/questdb/shellAddQuestdbConnect.fxml";
    private static final String UPDATE_FXML = "/fxml/connect/questdb/shellUpdateQuestdbConnect.fxml";
    private static final String TAB_FXML = "/tabs/questdb/shellQuestdbTab.fxml";
    private static final String HOME_FXML = "/tabs/questdb/home/shellQuestdbHomeTab.fxml";
    private static final String OPTIONS_FXML = "/tabs/questdb/table/shellQuestdbTableOptions.fxml";
    private static final String EXTRA_FXML = "/tabs/questdb/table/shellQuestdbTableColumnExtra.fxml";

    private static final List<String> LOCALES = List.of(
            "en", "zh_CN", "zh_TW", "de", "fr_FR", "it_IT", "ja_JP", "ko_KR");

    private static final List<String> QUESTDB_I18N_KEYS = List.of(
            "shell.questdb.designatedTimestamp", "shell.questdb.partitionBy",
            "shell.questdb.ttl", "shell.questdb.wal", "shell.questdb.walEnabled",
            "shell.questdb.dedup", "shell.questdb.columnIndexed",
            "shell.questdb.columnDesignated", "shell.questdb.columnUpsertKey");

    @BeforeClass
    public static void setUpClass() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * base 方言与词法配置
     */
    @Test
    public void testBaseDialectAndLexicalProfile() {
        assertEquals(SqlDatabase.QUESTDB, SqlDialects.parse("QUESTDB"));
        assertEquals(SqlDatabase.QUESTDB, SqlDialects.parse("questdb"));
        assertEquals(SqlDatabase.QUESTDB, SqlDialects.parse("QDB"));
        assertEquals(SqlDatabase.QUESTDB, SqlDialects.parse(" questdb "));
        assertTrue(SqlDialects.get(SqlDatabase.QUESTDB) instanceof QuestdbSqlDialect);

        SqlLexicalProfile profile = SqlLexicalProfile.QUESTDB;
        assertFalse(profile.isBackslashEscaped());
        assertFalse(profile.isHashComment());
        assertFalse(profile.isBacktickIdentifier());
        assertFalse(profile.isBracketIdentifier());
        assertFalse(profile.isDollarQuote());
        assertFalse(profile.isOracleQuote());

        assertTrue(SqlAnalyzer.isQuery("SELECT 1 FROM t", SqlDatabase.QUESTDB));
        assertFalse(SqlAnalyzer.isQuery("CREATE TABLE t (id LONG)", SqlDatabase.QUESTDB));
        assertFalse(SqlAnalyzer.isQuery("INSERT INTO t VALUES (1)", SqlDatabase.QUESTDB));
        assertFalse(SqlAnalyzer.isQuery("UPDATE t SET id = 2", SqlDatabase.QUESTDB));
    }

    /**
     * fx-db 方言标志、原型、专用客户端与适配器接线
     */
    @Test
    public void testDialectClientAndAdapterWiring() throws Exception {
        assertEquals(DBConnectionScope.SINGLE, DBDialect.QUESTDB.connectionScope());
        assertEquals(DBScopeLevel.DATABASE, DBDialect.QUESTDB.scopeLevel());
        assertTrue(DBDialect.QUESTDB.connectSingle());
        assertTrue(DBDialect.QUESTDB.supportDatabase());
        assertFalse(DBDialect.QUESTDB.supportSchema());
        assertFalse(DBDialect.QUESTDB.indexDropOnTable());

        assertEquals("QuestDB", ShellPrototype.QUESTDB);
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.QUESTDB);
        connect.setHost("127.0.0.1:18812");
        connect.setUser("easyshell");
        connect.setPassword("secret");
        connect.setDatabase("qdb");
        assertTrue(connect.isQuestdbType());
        assertFalse(connect.isJdbcType());

        ShellQuestdbClient client = (ShellQuestdbClient) cn.oyzh.easyshell.util.ShellClientUtil.newClient(connect);
        assertNotNull(client);
        assertTrue(client instanceof ShellQuestdbClient);
        assertTrue(client.getConnManager() instanceof ShellQuestdbConnManager);
        assertTrue(((ShellQuestdbConnManager) client.getConnManager()).getConfig() instanceof ShellQuestdbConnConfig);
        // 专用协议客户端，不继承通用 JDBC 客户端及其连接配置/管理器
        assertFalse(cn.oyzh.easyshell.jdbc.ShellJdbcClient.class.isInstance(client));
        assertFalse(cn.oyzh.easyshell.jdbc.ShellJdbcConnManager.class.isAssignableFrom(ShellQuestdbConnManager.class));
        assertFalse(cn.oyzh.easyshell.jdbc.ShellJdbcConnConfig.class.isAssignableFrom(ShellQuestdbConnConfig.class));

        String url = ShellQuestdbHelper.connectionUrl(ShellQuestdbHelper.connConfig(connect));
        assertEquals("jdbc:postgresql://127.0.0.1:18812/qdb?preferQueryMode=simple", url);
        assertEquals("", ShellQuestdbHelper.defaultEnvironment());
        assertEquals("\"a\"\"b\"", ShellQuestdbHelper.quote("a\"b"));
        assertEquals("it''s", ShellQuestdbHelper.escapeLiteral("it's"));

        ShellDataAdapter adapter = ShellDataAdapters.of(DBDialect.QUESTDB);
        assertNotNull("QuestDB 数据工作流适配器必须注册", adapter);
        assertEquals(DBDialect.QUESTDB, adapter.getDialect());
        assertEquals(ShellPrototype.QUESTDB, ShellDataAdapters.prototypeOf(DBDialect.QUESTDB));
        assertNotNull(ShellDataAdapters.of(client));
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.stream()
                .anyMatch(type -> type.equalsIgnoreCase("QUESTDB")));

        String guide = this.sourceText("cn/oyzh/easyshell/controller/connect/ShellAddConnectGuidController.java");
        assertTrue(guide.contains("ShellViewFactory.addQuestdbConnect(group)"));
        String clientUtil = this.sourceText("cn/oyzh/easyshell/util/ShellClientUtil.java");
        assertTrue(clientUtil.contains("connect.isQuestdbType()"));
        assertTrue(clientUtil.contains("new ShellQuestdbClient(connect)"));
    }

    /**
     * 驱动清单条目、图标与启动分组
     */
    @Test
    public void testDriverManifestGlyphAndGroup() throws Exception {
        JSONObject root;
        try (InputStream input = this.getClass().getResourceAsStream("/driver/drivers.json")) {
            assertNotNull("missing drivers.json", input);
            root = JSON.parseObject(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
        JSONArray drivers = root.getJSONArray("drivers");
        JSONObject questdb = null;
        for (int i = 0; i < drivers.size(); i++) {
            JSONObject driver = drivers.getJSONObject(i);
            if ("questdb-jdbc".equals(driver.getString("id"))) {
                questdb = driver;
                break;
            }
        }
        assertNotNull("questdb-jdbc driver missing", questdb);
        assertEquals("QuestDB", questdb.getString("name"));
        assertEquals("QUESTDB", questdb.getString("type"));
        assertEquals(List.of("jdbc"), questdb.getJSONArray("protocols").toJavaList(String.class));
        assertEquals(List.of("standard"), questdb.getJSONArray("tags").toJavaList(String.class));
        assertTrue(questdb.getJSONArray("aliases").contains("questdb"));
        assertTrue(questdb.getJSONArray("aliases").contains("qdb"));
        assertEquals("org.postgresql:postgresql:42.7.15", questdb.getString("maven"));
        assertEquals("42.7.15", questdb.getString("latestVersion"));
        assertEquals("postgresql-42.7.15.jar", questdb.getString("jarFile"));
        assertEquals("org.postgresql.Driver", questdb.getString("driverClass"));
        assertEquals(List.of("jdbc:postgresql://{host}:{port}/{database}"),
                questdb.getJSONArray("urlPatterns").toJavaList(String.class));
        assertEquals(Integer.valueOf(8812), questdb.getInteger("defaultPort"));
        assertTrue(questdb.getBooleanValue("autoDownload"));

        ShellJdbcDriverContext.initialize();
        List<JdbcDriver> installed = ShellJdbcDriverContext.MANAGER.list();
        JdbcDriver driver = installed.stream()
                .filter(item -> "questdb-jdbc".equals(item.getId()))
                .findFirst().orElse(null);
        assertNotNull("questdb-jdbc should be loaded from manifest", driver);
        assertEquals("QUESTDB", driver.getType());
        assertEquals("QuestDB", ShellDriverInstallGroup.typeLabel(driver));

        String svg = this.resourceText("/fx-svg/database/QuestDB.svg");
        assertTrue(svg.contains("<path "));
        assertFalse(svg.contains("gradient"));
        assertFalse(svg.contains("<defs"));
        assertFalse(svg.contains("<rect"));
        assertFalse(svg.contains("style="));
        this.runFx(() -> {
            assertTrue(ShellOsTypeComboBox.getGlyph("questdb") instanceof QuestDBSVGGlyph);
            assertTrue(ShellOsTypeComboBox.getGlyph("QuestDB") instanceof QuestDBSVGGlyph);
        });
        String guide = this.resourceText("/fxml/connect/shellAddConnectGuid.fxml");
        assertTrue(guide.contains("userData=\"questdb\""));
        int card = guide.indexOf("userData=\"questdb\"");
        int cardEnd = guide.indexOf("</FXRadioButton>", card);
        String questdbCard = guide.substring(card, cardEnd);
        assertTrue(questdbCard.contains("QuestDBSVGGlyph"));
        assertTrue(questdbCard.contains("text=\"QuestDB\""));
        assertEquals(1, countOccurrences(
                this.resourceText("/fxml/connect/shellAddConnectGuid.fxml"),
                "cn.oyzh.fx.plus.gui.svg.glyph.database.QuestDBSVGGlyph"));
    }

    /**
     * 连接控制器注解、FXML 与 8 语言 i18n 完整性
     */
    @Test
    public void testControllersFxmlAndI18n() throws Exception {
        StageAttribute add = ShellAddQuestdbConnectController.class.getAnnotation(StageAttribute.class);
        StageAttribute update = ShellUpdateQuestdbConnectController.class.getAnnotation(StageAttribute.class);
        assertNotNull(add);
        assertNotNull(update);
        assertTrue(add.value().endsWith("connect/questdb/shellAddQuestdbConnect.fxml"));
        assertTrue(update.value().endsWith("connect/questdb/shellUpdateQuestdbConnect.fxml"));
        assertEquals(FXStageStyle.EXTENDED, add.stageStyle());
        assertEquals(FXStageStyle.EXTENDED, update.stageStyle());
        assertEquals(javafx.stage.Modality.APPLICATION_MODAL, add.modality());
        assertEquals(StageController.class, ShellAddQuestdbConnectController.class.getSuperclass());
        assertEquals(StageController.class, ShellUpdateQuestdbConnectController.class.getSuperclass());

        for (String resource : List.of(ADD_FXML, UPDATE_FXML)) {
            String content = this.resourceText(resource);
            boolean addResource = resource.equals(ADD_FXML);
            assertTrue(content.contains("fx:controller=\"cn.oyzh.easyshell.controller.connect.questdb."
                    + (addResource ? "ShellAddQuestdbConnectController" : "ShellUpdateQuestdbConnectController")
                    + "\""));
            for (String id : List.of("name", "hostIp", "hostPort", "database", "userName", "password",
                    "sslMode", "osType", "connectTimeOut", "env", "remark", "driverPane", "tabPane")) {
                assertTrue(resource + " 缺少控件: " + id, content.contains("fx:id=\"" + id + "\""));
            }
            assertTrue(content.contains("fx:id=\"hostPort\""));
            assertTrue(content.contains("value=\"8812\""));
            assertTrue(content.contains("text=\"qdb\""));
            assertTrue(content.contains("text=\"admin\""));
            assertTrue(content.contains("%base.host"));
            assertTrue(content.contains("%base.database"));
            assertTrue(content.contains("%base.userName"));
            assertTrue(content.contains("%base.password"));
            assertTrue(content.contains("%base.protocolType"));
            assertTrue(content.contains("%base.connectTimeout"));
            assertTrue(content.contains("%base.env"));
            assertTrue(content.contains("%base.remark"));
            assertTrue(content.contains("%base.enableSSL"));
            assertTrue(content.contains(addResource ? "onAction=\"#add\"" : "onAction=\"#update\""));
            assertTrue(content.contains("onAction=\"#testConnect\""));
            assertFalse(content.contains("fx:id=\"filePath\""));
        }
        String addContent = this.resourceText(ADD_FXML);
        assertTrue(addContent.contains("ShellOsTypeComboBox fx:id=\"osType\""));
        assertTrue(addContent.contains("ShellDriverProviderPane fx:id=\"driverPane\""));
        assertTrue(addContent.contains("ShellProxyProviderPane fx:id=\"proxyPane\""));
        assertTrue(addContent.contains("ShellJumpProviderPane fx:id=\"jumpPane\""));

        // 其余页面 FXML
        String tab = this.resourceText(TAB_FXML);
        assertTrue(tab.contains("ShellQuestdbTreeView"));
        assertTrue(tab.contains("ShellQuestdbTabPane"));
        assertTrue(tab.contains("%base.searchKWTip"));
        String home = this.resourceText(HOME_FXML);
        for (String id : List.of("type", "version", "url", "database", "readOnly")) {
            assertTrue("QuestDB 主页缺少字段: " + id, home.contains("fx:id=\"" + id + "\""));
        }
        assertTrue(home.contains("%base.product"));
        assertTrue(home.contains("%base.version"));
        assertTrue(home.contains("%base.url"));
        assertTrue(home.contains("%base.database"));
        assertTrue(home.contains("%base.readonly"));
        String options = this.resourceText(OPTIONS_FXML);
        for (String id : List.of("designatedTimestamp", "partitionBy", "ttlValue", "ttlUnit", "walEnabled", "dedup")) {
            assertTrue("QuestDB 表选项缺少控件: " + id, options.contains("fx:id=\"" + id + "\""));
        }
        assertTrue(options.contains("%shell.questdb.designatedTimestamp"));
        assertTrue(options.contains("%shell.questdb.partitionBy"));
        assertTrue(options.contains("%shell.questdb.ttl"));
        assertTrue(options.contains("%shell.questdb.wal"));
        assertTrue(options.contains("%shell.questdb.walEnabled"));
        assertTrue(options.contains("%shell.questdb.dedup"));
        String extra = this.resourceText(EXTRA_FXML);
        for (String id : List.of("indexed", "designated", "upsertKey")) {
            assertTrue("QuestDB 列扩展缺少控件: " + id, extra.contains("fx:id=\"" + id + "\""));
        }
        assertTrue(extra.contains("%shell.questdb.columnIndexed"));
        assertTrue(extra.contains("%shell.questdb.columnDesignated"));
        assertTrue(extra.contains("%shell.questdb.columnUpsertKey"));

        // FXML 均为良构 XML
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        for (String resource : List.of(ADD_FXML, UPDATE_FXML, TAB_FXML, HOME_FXML, OPTIONS_FXML, EXTRA_FXML)) {
            var document = factory.newDocumentBuilder().parse(
                    new java.io.ByteArrayInputStream(this.resourceText(resource).getBytes(StandardCharsets.UTF_8)));
            assertNotNull(resource, document.getDocumentElement());
        }

        // 8 语言 questdb 键一致
        Set<String> english = this.questdbKeys("/i18n_en.properties");
        assertEquals(Set.copyOf(QUESTDB_I18N_KEYS), english);
        for (String locale : LOCALES) {
            Set<String> keys = this.questdbKeys("/i18n_" + locale + ".properties");
            assertEquals("missing QuestDB keys in i18n_" + locale, english, keys);
        }
        Properties zh = new Properties();
        try (InputStream input = this.getClass().getResourceAsStream("/i18n_zh_CN.properties")) {
            assertNotNull(input);
            zh.load(new java.io.InputStreamReader(input, StandardCharsets.UTF_8));
        }
        assertTrue(zh.getProperty("shell.questdb.designatedTimestamp").contains("时间戳"));
        assertTrue(zh.getProperty("shell.questdb.partitionBy").contains("分区"));
    }

    /**
     * 树、标签页、补全、终端、LLM 等入口接线
     */
    @Test
    public void testIntegrationEntryPoints() throws Exception {
        String app = this.sourceText("cn/oyzh/easyshell/EasyShellApp.java");
        assertTrue(app.contains("DBColumnFieldManager.registerInitializer(DBDialect.QUESTDB, ShellQuestdbColumnUtil::init)"));
        String store = this.sourceText("cn/oyzh/easyshell/store/ShellConnectStore.java");
        assertTrue(store.contains("public List<ShellConnect> loadQuestdbType()"));
        String connectField = this.sourceText("cn/oyzh/easyshell/fx/connect/ShellConnectTextField.java");
        assertTrue(connectField.contains("ShellPrototype.QUESTDB.equalsIgnoreCase(this.filterMode)"));
        assertTrue(connectField.contains("store.loadQuestdbType()"));
        String osType = this.sourceText("cn/oyzh/easyshell/fx/ShellOsTypeComboBox.java");
        assertTrue(osType.contains("this.addItem(ShellPrototype.QUESTDB)"));
        assertTrue(osType.contains("StringUtil.equalsIgnoreCase(type, ShellPrototype.QUESTDB)"));
        String tabPane = this.sourceText("cn/oyzh/easyshell/tabs/ShellTabPane.java");
        assertTrue(tabPane.contains("connect.isQuestdbType()"));
        assertTrue(tabPane.contains("tab = ShellQuestdbTab.of(connect);"));
        String connectItem = this.sourceText("cn/oyzh/easyshell/trees/connect/ShellConnectTreeItem.java");
        assertTrue(connectItem.contains("ShellQuestdbViewFactory.transportData(this.value)"));
        assertTrue(connectItem.contains("ShellViewFactory.updateQuestdbConnect(this.value)"));
        String dbTreeItem = this.sourceText("cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java");
        assertTrue(dbTreeItem.contains("case QUESTDB -> \"/tabs/questdb/table/shellQuestdbTableOptions.fxml\";"));
        assertTrue(dbTreeItem.contains("case QUESTDB -> \"/tabs/questdb/table/shellQuestdbTableColumnExtra.fxml\";"));
        assertTrue(dbTreeItem.contains("case QUESTDB -> new QuestdbTable();"));
        assertTrue(dbTreeItem.contains("case QUESTDB -> new QuestdbColumn();"));
        String queryTargets = this.sourceText("cn/oyzh/easyshell/db/query/ShellQueryTargets.java");
        assertTrue(queryTargets.contains("builder(item, DBDialect.QUESTDB, item.connectName(), item.dbName())"));
        String tableTarget = this.sourceText("cn/oyzh/easyshell/db/table/ShellTableTarget.java");
        assertTrue(tableTarget.contains("case QUESTDB -> DBTableCreateSqlGenerator.generateSqlSingle(param, QuestdbTableCreateSqlGenerator.class);"));
        assertTrue(tableTarget.contains("case QUESTDB -> DBTableAlertSqlGenerator.generateSqlSingle(param, QuestdbTableAlertSqlGenerator.class);"));
        String viewTarget = this.sourceText("cn/oyzh/easyshell/db/view/ShellViewTarget.java");
        assertTrue(viewTarget.contains("case QUESTDB -> new ShellQuestdbQueryEditor();"));
        String terminal = this.sourceText("cn/oyzh/easyshell/db/terminal/ShellDBTerminalCompleteHandler.java");
        assertTrue(terminal.contains("case \"questdb\" -> ShellQuestdbQueryUtil.updateIndex((ShellQuestdbClient) client);"));
        assertTrue(terminal.contains("case \"questdb\" -> combine("));
        String terminalTargets = this.sourceText("cn/oyzh/easyshell/db/terminal/ShellTerminalTargets.java");
        assertTrue(terminalTargets.contains("if (item.getDialect() == DBDialect.QUESTDB)"));
        String llmUtil = this.sourceText("cn/oyzh/easyshell/llm/LLMDBToolsUtil.java");
        assertTrue(llmUtil.contains("result instanceof ShellQuestdbQueryResult questdbResult"));
        String llmTools = this.sourceText("cn/oyzh/easyshell/internal/ShellLLMTools.java");
        assertTrue(llmTools.contains("case \"questdb\", \"qdb\" -> \"questdb\";"));
        assertTrue(llmTools.contains("client instanceof ShellQuestdbClient"));
        assertTrue(llmTools.contains("questdbClient.selectVersion()"));

        // LLM 工具资源与方法
        String toolText = this.resourceText("/llm/questdb_tool.txt");
        assertTrue(toolText.contains("questdb_list_databases"));
        assertTrue(toolText.contains("questdb_list_tables"));
        assertTrue(toolText.contains("questdb_list_views"));
        assertTrue(toolText.contains("questdb_explain_sql"));
        assertFalse(toolText.toUpperCase(Locale.ROOT).contains("DAMENG"));
        Set<String> toolNames = java.util.Arrays.stream(ShellQuestdbLLMTools.class.getMethods())
                .map(method -> method.getAnnotation(dev.langchain4j.agent.tool.Tool.class))
                .filter(java.util.Objects::nonNull)
                .map(dev.langchain4j.agent.tool.Tool::name)
                .collect(Collectors.toSet());
        assertTrue(toolNames.containsAll(List.of(
                "questdb_get_server_version", "questdb_get_current_scope",
                "questdb_execute_sql", "questdb_execute_sql_raw",
                "questdb_list_databases", "questdb_list_tables", "questdb_list_views",
                "questdb_show_create_table", "questdb_show_create_view",
                "questdb_list_indexes", "questdb_explain_sql")));
        Method toolTextMethod = ShellQuestdbLLMTools.class.getDeclaredMethod("toolText");
        toolTextMethod.setAccessible(true);
        assertEquals("questdb_tool.txt", toolTextMethod.invoke(new ShellQuestdbLLMTools()));

        String capabilities = this.resourceText("/llm/internal_capabilities.txt");
        assertTrue(capabilities.contains("QuestDB"));
        String protocols = this.resourceText("/llm/internal_protocols.txt");
        assertTrue(protocols.contains("QuestDB"));
        String internalTool = this.resourceText("/llm/internal_tool.txt");
        assertTrue(internalTool.contains("QuestDB"));

        String typeMapper = this.sourceText("cn/oyzh/easyshell/data/internal/ShellExternalTypeMapper.java");
        assertTrue(typeMapper.contains("Map.entry(\"questdb\", new TypeSpec(ShellPrototype.QUESTDB, 8812))"));
    }

    /**
     * 记录页目标与记录/过滤对象接线（新增行依赖 createRecord，否则点击新增行静默无响应）
     */
    @Test
    public void testRecordTargetsWiring() throws Exception {
        String recordTargets = this.sourceText("cn/oyzh/easyshell/db/record/ShellRecordTargets.java");
        assertTrue(recordTargets.contains("case QUESTDB -> new QuestdbRecord(columns(columns));"));
        assertTrue(recordTargets.contains("case QUESTDB -> new QuestdbRecordFilter();"));
        assertTrue(recordTargets.contains("record instanceof QuestdbRecord r && column instanceof QuestdbColumn c"));
        QuestdbColumn column = new QuestdbColumn();
        column.setName("id");
        DBRecord record = ShellRecordTargets.createRecord(DBDialect.QUESTDB, List.of(column));
        assertTrue(record instanceof QuestdbRecord);
        assertEquals(1, ((QuestdbRecord) record).getColumns().size());
        Method createFilter = ShellRecordTargets.class.getDeclaredMethod("createFilter", DBDialect.class);
        createFilter.setAccessible(true);
        Object filter = createFilter.invoke(null, DBDialect.QUESTDB);
        assertTrue(filter instanceof QuestdbRecordFilter);
        QuestdbColumn designated = new QuestdbColumn("ts");
        designated.setDesignated(true);
        QuestdbRecord newRecord = (QuestdbRecord) ShellRecordTargets.createRecord(DBDialect.QUESTDB, List.of(column, designated));
        newRecord.putValue(designated, null);
        assertNotNull(newRecord.getValue("ts"));
    }

    /**
     * 字段类型能力与数据类型工具
     */
    @Test
    public void testColumnTypesAndHelpers() {
        ShellQuestdbColumnUtil.init();
        // 整数
        QuestdbColumn longColumn = new QuestdbColumn();
        longColumn.setType("LONG");
        assertTrue(longColumn.supportInteger());
        assertFalse(longColumn.supportText());
        assertFalse(longColumn.supportString());
        // 数值
        QuestdbColumn decimal = new QuestdbColumn();
        decimal.setType("DECIMAL(18,4)");
        assertTrue(decimal.supportDigits());
        assertFalse(decimal.supportText());
        assertFalse(decimal.supportString());
        // 文本
        QuestdbColumn stringColumn = new QuestdbColumn();
        stringColumn.setType("STRING");
        assertTrue(stringColumn.supportText());
        assertTrue(stringColumn.supportString());
        QuestdbColumn symbol = new QuestdbColumn();
        symbol.setType("SYMBOL");
        assertTrue(symbol.supportText());
        assertTrue(symbol.isSymbol());
        // 布尔
        QuestdbColumn bool = new QuestdbColumn();
        bool.setType("BOOLEAN");
        assertTrue(bool.supportBoolean());
        assertFalse(bool.supportText());
        // 时间
        QuestdbColumn timestamp = new QuestdbColumn();
        timestamp.setType("TIMESTAMP");
        assertTrue(timestamp.supportTimestamp());
        assertFalse(timestamp.supportText());
        QuestdbColumn date = new QuestdbColumn();
        date.setType("DATE");
        assertTrue(date.supportTimestamp());

        assertEquals("DECIMAL", ShellQuestdbColumnUtil.normalizeType(" decimal(18,4) "));
        assertEquals(Integer.valueOf(18), ShellQuestdbColumnUtil.parseSize("DECIMAL(18,4)"));
        assertEquals(Integer.valueOf(4), ShellQuestdbColumnUtil.parseDigits("DECIMAL(18,4)"));
        assertTrue(ShellQuestdbColumnUtil.isDateTimeType("TIMESTAMP"));
        assertTrue(ShellQuestdbColumnUtil.isDateTimeType("DATE"));
        assertFalse(ShellQuestdbColumnUtil.isDateTimeType("LONG"));
        assertTrue(ShellQuestdbColumnUtil.isStringType("SYMBOL"));
        assertTrue(ShellQuestdbColumnUtil.isStringType("STRING"));
        assertFalse(ShellQuestdbColumnUtil.isStringType("LONG"));
        assertTrue(ShellQuestdbColumnUtil.isBinaryType("BINARY"));
    }

    /**
     * 建表时序子句与改表语句生成
     */
    @Test
    public void testTableDdlGeneration() {
        QuestdbColumn ts = new QuestdbColumn("ts");
        ts.setType("TIMESTAMP");
        QuestdbColumn id = new QuestdbColumn("id");
        id.setType("LONG");
        id.setUpsertKey(true);
        QuestdbColumn sym = new QuestdbColumn("sym");
        sym.setType("SYMBOL");
        sym.setIndexed(true);
        QuestdbColumn amount = new QuestdbColumn("amount");
        amount.setType("DOUBLE");
        amount.setIndexed(true); // 非 SYMBOL 列忽略索引

        // 关闭 WAL 时必须显式 BYPASS WAL（服务端 cairo.wal.enabled.default 可能为 true）
        QuestdbTable plain = new QuestdbTable("q_plain");
        plain.setDesignatedTimestamp("ts");
        plain.setPartitionBy("DAY");
        String plainSql = QuestdbDdlUtil.createTableSql("q_plain", List.of(ts, id, sym, amount), plain);
        assertTrue(plainSql, plainSql.contains("TIMESTAMP(\"ts\") PARTITION BY DAY BYPASS WAL"));
        assertFalse(plainSql, plainSql.contains(" WAL DEDUP"));
        assertTrue(plainSql, plainSql.contains("\"sym\" SYMBOL INDEX"));
        assertTrue(plainSql, plainSql.contains("\"amount\" DOUBLE"));
        assertFalse(plainSql, plainSql.contains("\"amount\" DOUBLE INDEX"));

        // WAL + DEDUP + TTL
        QuestdbTable wal = new QuestdbTable("q_wal");
        wal.setDesignatedTimestamp("ts");
        wal.setPartitionBy("DAY");
        wal.setWalEnabled(true);
        wal.setDedup(true);
        wal.setTtlValue(7L);
        wal.setTtlUnit("DAY");
        String walSql = QuestdbDdlUtil.createTableSql("q_wal", List.of(ts, id, sym, amount), wal);
        assertTrue(walSql, walSql.contains(
                "TIMESTAMP(\"ts\") PARTITION BY DAY TTL 7 DAYS WAL DEDUP UPSERT KEYS(\"ts\",\"id\")"));

        // 无指定时间戳列时不得附加时序子句
        QuestdbTable noTs = new QuestdbTable("q_no_ts");
        noTs.setPartitionBy("DAY");
        noTs.setWalEnabled(true);
        String noTsSql = QuestdbDdlUtil.createTableSql("q_no_ts", List.of(id, sym), noTs);
        assertFalse(noTsSql, noTsSql.contains("TIMESTAMP("));
        assertFalse(noTsSql, noTsSql.contains("PARTITION BY"));
        assertFalse(noTsSql, noTsSql.contains("BYPASS WAL"));

        // 改表：增列、删列、WAL 切换与表改名
        QuestdbColumn added = new QuestdbColumn("extra");
        added.setType("LONG");
        added.setCreated(true);
        QuestdbColumn deleted = new QuestdbColumn("old_col");
        deleted.setType("LONG");
        deleted.setDeleted(true);
        QuestdbTable original = new QuestdbTable("q");
        original.setDesignatedTimestamp("ts");
        original.setPartitionBy("DAY");
        QuestdbTable current = new QuestdbTable("q2");
        current.setDesignatedTimestamp("ts");
        current.setPartitionBy("DAY");
        current.setWalEnabled(true);
        List<String> statements = QuestdbDdlUtil.alterTableStatements("q", "q2",
                List.of(added, deleted), current, original);
        assertTrue(statements.toString(), statements.contains("ALTER TABLE \"q\" ADD COLUMN \"extra\" LONG"));
        assertTrue(statements.toString(), statements.contains("ALTER TABLE \"q\" DROP COLUMN \"old_col\""));
        assertTrue(statements.toString(), statements.contains("ALTER TABLE \"q\" SET TYPE WAL"));
        assertTrue(statements.toString(), statements.contains("RENAME TABLE \"q\" TO \"q2\""));
    }

    /**
     * DECIMAL 列字面量必须使用 CAST，避免 QuestDB 把小数字面量解析为 DOUBLE
     */
    @Test
    public void testDecimalLiteralFormatting() {
        QuestdbColumn price = new QuestdbColumn("price");
        price.setType("DECIMAL");
        price.setSize(12);
        price.setDigits(2);
        assertEquals("CAST('12.50' AS DECIMAL(12,2))",
                cn.oyzh.easyshell.util.questdb.ShellQuestdbDataUtil.literal(new java.math.BigDecimal("12.50"), price));
        assertEquals("CAST('12.5' AS DECIMAL(12,2))",
                cn.oyzh.easyshell.util.questdb.ShellQuestdbDataUtil.literal(12.5d, price));
        QuestdbColumn id = new QuestdbColumn("id");
        id.setType("LONG");
        assertEquals("1", cn.oyzh.easyshell.util.questdb.ShellQuestdbDataUtil.literal(1L, id));

        String insertSql = cn.oyzh.easyshell.data.questdb.ShellQuestdbDataSqlUtil.toInsertSql("t",
                List.of(price, id), List.of(new java.util.LinkedHashMap<>(java.util.Map.of(
                        "price", new java.math.BigDecimal("12.50"), "id", 1L)))).getFirst();
        assertTrue(insertSql, insertSql.contains("CAST('12.50' AS DECIMAL(12,2))"));
        assertTrue(insertSql, insertSql.contains("VALUES (CAST('12.50' AS DECIMAL(12,2)), 1)"));

        cn.oyzh.easyshell.data.questdb.file.ShellQuestdbDataFormatter formatter =
                new cn.oyzh.easyshell.data.questdb.file.ShellQuestdbDataFormatter();
        assertEquals("CAST('34.56' AS DECIMAL(12,2))",
                formatter.parameterizedSql(price, new java.math.BigDecimal("34.56"), null));
    }

    /**
     * 连接表单与页面 FXML 可加载
     */
    @Test
    public void testFxmlLoadWithControllers() throws Exception {
        this.runFx(() -> {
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
            for (String resource : List.of(ADD_FXML, UPDATE_FXML, OPTIONS_FXML, EXTRA_FXML, HOME_FXML)) {
                URL url = this.getClass().getResource(resource);
                assertNotNull("Missing resource: " + resource, url);
                FXMLLoader loader = new FXMLLoader(url);
                loader.setResources(resources);
                Object root = loader.load();
                assertNotNull(resource, root);
                assertNotNull("Missing controller: " + resource, loader.getController());
            }
        });
    }

    private Set<String> questdbKeys(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream input = this.getClass().getResourceAsStream(resource)) {
            assertNotNull("Missing i18n resource: " + resource, input);
            properties.load(input);
        }
        return properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith("shell.questdb."))
                .collect(Collectors.toSet());
    }

    private String resourceText(String resource) throws Exception {
        try (InputStream input = this.getClass().getResourceAsStream(resource)) {
            assertNotNull("Missing resource: " + resource, input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String sourceText(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java", relative), StandardCharsets.UTF_8);
    }

    private static int countOccurrences(String content, String token) {
        int count = 0;
        int index = 0;
        while ((index = content.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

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
}
