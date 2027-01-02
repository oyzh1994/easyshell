package cn.oyzh.easyshell.influxdb;

import cn.oyzh.common.db.InfluxdbSqlDialect;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlDialects;
import cn.oyzh.common.db.SqlLexicalProfile;
import cn.oyzh.easyshell.controller.connect.influxdb.ShellAddInfluxdbConnectController;
import cn.oyzh.easyshell.controller.connect.influxdb.ShellUpdateInfluxdbConnectController;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallGroup;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordFilter;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcConnConfig;
import cn.oyzh.easyshell.jdbc.ShellJdbcConnManager;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbColumnUtil;
import cn.oyzh.fx.db.DBConnectionScope;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.svg.glyph.database.InfluxDBSVGGlyph;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import dev.langchain4j.agent.tool.Tool;
import javafx.stage.Modality;
import org.junit.BeforeClass;
import org.junit.Test;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * InfluxDB 专用协议接入架构与资源完整性测试。
 * <p>
 * 覆盖 base 方言、fx-db 方言标志、专用客户端（基于外置 JDBC 驱动，非通用 JDBC 兼容模式）、连接配置、图标、连接引导卡片、
 * 表单 FXML/控制器、i18n 通道、数据适配器、LLM 工具与提示词，以及各入口接线。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbIntegrationArchitectureTest {

    private static final String ADD_FXML = "/fxml/connect/influxdb/shellAddInfluxdbConnect.fxml";
    private static final String UPDATE_FXML = "/fxml/connect/influxdb/shellUpdateInfluxdbConnect.fxml";
    private static final String TAB_FXML = "/tabs/influxdb/shellInfluxdbTab.fxml";
    private static final String HOME_FXML = "/tabs/influxdb/home/shellInfluxdbHomeTab.fxml";

    @BeforeClass
    public static void setUpClass() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void testBaseDialectAndLexicalProfile() {
        assertEquals(SqlDatabase.INFLUXDB, SqlDialects.parse("INFLUXDB"));
        assertEquals(SqlDatabase.INFLUXDB, SqlDialects.parse("influxdb"));
        assertEquals(SqlDatabase.INFLUXDB, SqlDialects.parse("INFLUX"));
        assertEquals(SqlDatabase.INFLUXDB, SqlDialects.parse("INFLUXQL"));
        assertEquals(SqlDatabase.INFLUXDB, SqlDialects.parse(" influxql "));
        assertTrue(SqlDialects.get(SqlDatabase.INFLUXDB) instanceof InfluxdbSqlDialect);
        SqlLexicalProfile profile = SqlLexicalProfile.INFLUXDB;
        assertTrue("InfluxQL 使用反斜杠转义", profile.isBackslashEscaped());
        assertFalse(profile.isHashComment());
        assertFalse(profile.isBacktickIdentifier());
        assertFalse(profile.isBracketIdentifier());
        assertFalse(profile.isDollarQuote());
        assertFalse(profile.isOracleQuote());
    }

    @Test
    public void testDialectClientAndAdapterWiring() throws Exception {
        assertEquals(DBConnectionScope.DATABASE, DBDialect.INFLUXDB.connectionScope());
        assertEquals(DBScopeLevel.DATABASE, DBDialect.INFLUXDB.scopeLevel());
        assertTrue(DBDialect.INFLUXDB.supportDatabase());
        assertFalse(DBDialect.INFLUXDB.supportSchema());
        assertFalse(DBDialect.INFLUXDB.connectSingle());
        assertFalse(DBDialect.INFLUXDB.indexDropOnTable());

        assertEquals("InfluxDB", ShellPrototype.INFLUXDB);
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.INFLUXDB);
        connect.setHost("127.0.0.1:8086");
        connect.setDatabase("demo");
        connect.setUser("admin");
        connect.setPassword("");
        assertTrue(connect.isInfluxdbType());
        assertFalse(connect.isJdbcType());
        assertFalse(connect.isQuestdbType());

        ShellInfluxdbClient client = (ShellInfluxdbClient) ShellClientUtil.newClient(connect);
        assertNotNull(client);
        assertTrue(client.getConnManager() instanceof ShellInfluxdbConnManager);
        assertTrue(((ShellInfluxdbConnManager) client.getConnManager()).getConfig() instanceof ShellInfluxdbConnConfig);
        // InfluxDB 仍为专用协议客户端，不继承通用 JDBC 兼容模式的客户端/连接配置/连接管理器
        assertFalse(ShellJdbcClient.class.isInstance(client));
        assertFalse(ShellJdbcConnManager.class.isAssignableFrom(ShellInfluxdbConnManager.class));
        assertFalse(ShellJdbcConnConfig.class.isAssignableFrom(ShellInfluxdbConnConfig.class));

        assertEquals("jdbc:influxdb:http://127.0.0.1:8086",
                ShellInfluxdbHelper.connectionUrl(ShellInfluxdbHelper.connConfig(connect)));
        assertEquals("jdbc:influxdb:https://db.example.com:8086",
                ShellInfluxdbHelper.normalizeJdbcUrl("https://db.example.com:8086"));
        assertTrue(ShellInfluxdbHelper.jdbcCompatibleSql("SELECT * FROM \"object_test\" LIMIT 2")
                .contains("WHERE time >= '1700-01-01T00:00:00Z'"));
        assertEquals("SELECT * FROM \"object_test\" WHERE host = 'a' ORDER BY time DESC",
                ShellInfluxdbHelper.jdbcCompatibleSql("SELECT * FROM \"object_test\" WHERE host = 'a' ORDER BY time DESC"));
        String clientSource = this.sourceText("cn/oyzh/easyshell/influxdb/ShellInfluxdbClient.java");
        assertFalse(clientSource.contains("java.net.http"));
        assertFalse(clientSource.contains("HttpClient"));
        assertFalse(clientSource.contains("/query"));
        assertFalse(clientSource.contains("/write"));
        assertFalse(clientSource.contains("/ping"));
        assertTrue(clientSource.contains("connection.createStatement()"));
        assertTrue(clientSource.contains("statement.executeQuery("));
        assertEquals("", ShellInfluxdbHelper.defaultEnvironment());
        assertEquals("\"a\\\"b\"", ShellInfluxdbHelper.quote("a\"b"));
        assertEquals("\"demo\".\"sp ace\"",
                ShellDBCopyHelper.qualifiedName(DBDialect.INFLUXDB, "demo", null, "sp ace"));
        String tableItemSource = this.sourceText("cn/oyzh/easyshell/trees/influxdb/table/ShellInfluxdbTableTreeItem.java");
        assertFalse("measurement 菜单应复用基类模板方法", tableItemSource.contains("public List<MenuItem> getMenuItems"));
        assertTrue(tableItemSource.contains("protected boolean designSupported()"));
        assertTrue(tableItemSource.contains("protected boolean cloneStructureSupported()"));
        String tablesItemSource = this.sourceText("cn/oyzh/easyshell/trees/influxdb/table/ShellInfluxdbTablesTreeItem.java");
        assertFalse("表分组应复用基类新增表入口", tablesItemSource.contains("createAddMenuItem"));
        String designTabSource = this.sourceText("cn/oyzh/easyshell/tabs/db/table/ShellDBTableDesignTabController.java");
        assertTrue("表设计页应兼容无方言选项面板的方言", designTabSource.contains("StringUtil.isNotBlank(optionsFxml)"));
        assertTrue(designTabSource.contains("StringUtil.isNotBlank(extraFxml)"));
        assertEquals(8086, ShellInfluxdbHelper.DEFAULT_PORT);
        InfluxdbTable table = new InfluxdbTable("cpu");
        assertEquals("measurement", table.getType());
        InfluxdbDatabase database = new InfluxdbDatabase("demo");
        assertEquals("demo", database.getName());
        InfluxdbColumn time = new InfluxdbColumn("time", "TIMESTAMP", false, true);
        assertTrue(time.isPrimaryKey());
        InfluxdbColumn host = new InfluxdbColumn("host", "TAG", true, false);
        assertTrue(host.isTag());

        ShellJdbcDriverContext.initialize();
        List<JdbcDriver> drivers = ShellJdbcDriverContext.MANAGER.list();
        JdbcDriver influxDriver = drivers.stream()
                .filter(driver -> "INFLUXDB".equalsIgnoreCase(driver.getType()))
                .findFirst().orElse(null);
        assertNotNull("InfluxDB JDBC 驱动必须登记到驱动清单", influxDriver);
        assertEquals("influxdb-jdbc", influxDriver.getId());
        assertEquals("net.suteren.jdbc.influxdb.InfluxDbDriver", influxDriver.getDriverClass());
        assertEquals("net.suteren.jdbc.influxdb:influxdb-jdbc:0.2.6", influxDriver.getMaven());
        assertTrue(influxDriver.isAutoDownload());
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.stream()
                .anyMatch(type -> "INFLUXDB".equalsIgnoreCase(type)));
        assertEquals("InfluxDB", ShellDriverInstallGroup.typeLabel(influxDriver));
        String about = this.resourceText("/fxml/about.fxml");
        assertTrue(about.contains("InfluxDB Client"));
        assertTrue(about.contains("https://github.com/konikvranik/jdbc-influxdb"));
    }

    @Test
    public void testGlyphAndGuideCard() throws Exception {
        String svg = this.resourceText("/fx-svg/database/influxdb.svg");
        assertTrue(svg.contains("<path "));
        assertFalse(svg.contains("gradient"));
        assertFalse(svg.contains("<defs"));
        assertFalse(svg.contains("<rect"));
        assertFalse(svg.contains("style="));
        assertNotNull(new InfluxDBSVGGlyph());
        assertNotNull(new InfluxDBSVGGlyph("22,22"));
        assertTrue(ShellOsTypeComboBox.getGlyph("influxdb") instanceof InfluxDBSVGGlyph);
        assertTrue(ShellOsTypeComboBox.getGlyph("INFLUXDB") instanceof InfluxDBSVGGlyph);
        assertTrue(ShellOsTypeComboBox.getGlyph("InfluxDB") instanceof InfluxDBSVGGlyph);

        String guide = this.resourceText("/fxml/connect/ShellAddConnectGuid.fxml");
        assertTrue(guide.contains("userData=\"influxdb\""));
        int card = guide.indexOf("userData=\"influxdb\"");
        int cardEnd = guide.indexOf("</FXRadioButton>", card);
        assertTrue(cardEnd > card);
        String influxCard = guide.substring(card, cardEnd);
        assertTrue(influxCard.contains("<InfluxDBSVGGlyph"));
        assertTrue(influxCard.contains("text=\"InfluxDB\""));
        assertEquals(1, countOccurrences(guide,
                "cn.oyzh.fx.plus.gui.svg.glyph.database.InfluxDBSVGGlyph"));
        assertTrue(this.sourceText("cn/oyzh/easyshell/controller/connect/ShellAddConnectGuidController.java")
                .contains("ShellViewFactory.addInfluxdbConnect(group)"));
        assertTrue(this.sourceText("cn/oyzh/easyshell/util/ShellViewFactory.java")
                .contains("updateInfluxdbConnect"));
    }

    @Test
    public void testControllersAndFxml() throws Exception {
        StageAttribute add = ShellAddInfluxdbConnectController.class.getAnnotation(StageAttribute.class);
        StageAttribute update = ShellUpdateInfluxdbConnectController.class.getAnnotation(StageAttribute.class);
        assertNotNull(add);
        assertNotNull(update);
        assertTrue(add.value().endsWith("connect/influxdb/shellAddInfluxdbConnect.fxml"));
        assertTrue(update.value().endsWith("connect/influxdb/shellUpdateInfluxdbConnect.fxml"));
        assertEquals(FXStageStyle.EXTENDED, add.stageStyle());
        assertEquals(FXStageStyle.EXTENDED, update.stageStyle());
        assertEquals(Modality.APPLICATION_MODAL, add.modality());
        assertEquals(StageController.class, ShellAddInfluxdbConnectController.class.getSuperclass());
        assertEquals(StageController.class, ShellUpdateInfluxdbConnectController.class.getSuperclass());

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        for (String resource : List.of(ADD_FXML, UPDATE_FXML, TAB_FXML, HOME_FXML)) {
            String content = this.resourceText(resource);
            assertNotNull(resource, factory.newDocumentBuilder().parse(
                    new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8))).getDocumentElement());
            if (resource.equals(ADD_FXML) || resource.equals(UPDATE_FXML)) {
                boolean addResource = resource.equals(ADD_FXML);
                assertTrue(content.contains("fx:controller=\"cn.oyzh.easyshell.controller.connect.influxdb."
                        + (addResource ? "ShellAddInfluxdbConnectController" : "ShellUpdateInfluxdbConnectController")
                        + "\""));
                for (String id : List.of("name", "hostIp", "hostPort", "database", "userName", "password",
                        "sslMode", "osType", "connectTimeOut", "env", "remark", "driverPane", "tabPane",
                        "proxyPane", "jumpPane")) {
                    assertTrue(resource + " 缺少控件: " + id, content.contains("fx:id=\"" + id + "\""));
                }
                assertTrue(content.contains("value=\"8086\""));
                assertTrue(content.contains("text=\"demo\""));
                assertTrue(content.contains("text=\"admin\""));
                assertTrue(content.contains("%base.host"));
                assertTrue(content.contains("%base.database"));
                assertTrue(content.contains("%base.userName"));
                assertTrue(content.contains("%base.password"));
                assertTrue(content.contains("%base.connectTimeout"));
                assertTrue(content.contains("%base.env"));
                assertTrue(content.contains("%base.remark"));
                assertTrue(content.contains(addResource ? "onAction=\"#add\"" : "onAction=\"#update\""));
                assertTrue(content.contains("onAction=\"#testConnect\""));
                // 无认证 InfluxDB 允许空密码：PasswordTextField 不应设 require="true"
                int passwordId = content.indexOf("fx:id=\"password\"");
                int passwordTagStart = content.lastIndexOf('<', passwordId);
                int passwordTagEnd = content.indexOf('>', passwordId);
                String passwordTag = content.substring(passwordTagStart, passwordTagEnd + 1);
                assertFalse("密码输入框不应要求必填: " + passwordTag, passwordTag.contains("require=\"true\""));
            }
        }
        String tab = this.resourceText(TAB_FXML);
        assertTrue(tab.contains("ShellInfluxdbTreeView"));
        assertTrue(tab.contains("ShellInfluxdbTabPane"));
        assertTrue(tab.contains("ShellInfluxdbTabController"));
        String home = this.resourceText(HOME_FXML);
        for (String id : List.of("type", "version", "url", "database", "readOnly")) {
            assertTrue("InfluxDB 主页缺少字段: " + id, home.contains("fx:id=\"" + id + "\""));
        }
        assertTrue(home.contains("%base.product"));
        assertTrue(home.contains("%base.version"));
        assertTrue(home.contains("%base.url"));
        assertTrue(home.contains("%base.database"));
    }

    @Test
    public void testDataAdapterAndColumnCapabilities() {
        ShellDataAdapter adapter = ShellDataAdapters.of(DBDialect.INFLUXDB);
        assertNotNull("InfluxDB 数据适配器必须注册", adapter);
        assertEquals(DBDialect.INFLUXDB, adapter.getDialect());
        assertEquals(ShellPrototype.INFLUXDB, ShellDataAdapters.prototypeOf(DBDialect.INFLUXDB));
        assertTrue(adapter.capabilities().supportTransportObject(ShellDataObjectType.TABLE));
        assertFalse(adapter.capabilities().supportTransportObject(ShellDataObjectType.VIEW));
        assertFalse(adapter.capabilities().supportTransportObject(ShellDataObjectType.FUNCTION));
        ShellInfluxdbColumnUtil.init();
        assertTrue(ShellInfluxdbColumnUtil.isTagType("TAG"));
        assertTrue(ShellInfluxdbColumnUtil.isTextType("STRING"));
        assertTrue(ShellInfluxdbColumnUtil.isNumberType("FLOAT"));
        assertTrue(ShellInfluxdbColumnUtil.isNumberType("INTEGER"));
        assertTrue(ShellInfluxdbColumnUtil.isBooleanType("BOOLEAN"));
        assertTrue(ShellInfluxdbColumnUtil.isDateTimeType("TIMESTAMP"));
        assertEquals("FLOAT", ShellInfluxdbColumnUtil.normalizeType("float"));
        assertEquals("INTEGER", ShellInfluxdbColumnUtil.normalizeType("integer"));
        assertEquals("BOOLEAN", ShellInfluxdbColumnUtil.normalizeType("boolean"));
        // InfluxDB 不支持的能力
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.INFLUXDB);
        connect.setHost("127.0.0.1:8086");
        ShellInfluxdbClient client = new ShellInfluxdbClient(connect);
        for (DBFeature feature : DBFeature.values()) {
            assertFalse("InfluxDB 不应支持特性: " + feature, client.isSupportFeature(feature));
        }
    }

    @Test
    public void testLlmToolsAndPrompts() throws Exception {
        String toolText = this.resourceText("/llm/influxdb_tool.txt");
        for (String tool : List.of("influxdb_list_databases", "influxdb_list_tables",
                "influxdb_describe_measurement", "influxdb_write_line_protocol",
                "influxdb_explain_sql", "influxdb_execute_sql")) {
            assertTrue("LLM 提示词缺少工具: " + tool, toolText.contains(tool));
        }
        assertFalse(toolText.contains("influxdb_list_views"));
        assertFalse(toolText.contains("influxdb_show_create_view"));
        assertTrue(toolText.contains("InfluxQL"));
        assertTrue(toolText.contains("不支持标准 SQL 的 INSERT、UPDATE"));
        Set<String> toolNames = Arrays.stream(ShellInfluxdbLLMTools.class.getMethods())
                .map(method -> method.getAnnotation(Tool.class))
                .filter(Objects::nonNull)
                .map(Tool::name)
                .collect(Collectors.toSet());
        assertTrue(toolNames.containsAll(List.of(
                "influxdb_get_server_version", "influxdb_get_current_scope",
                "influxdb_execute_sql", "influxdb_execute_sql_raw",
                "influxdb_list_databases", "influxdb_list_tables",
                "influxdb_describe_measurement", "influxdb_write_line_protocol",
                "influxdb_explain_sql")));
        assertFalse(toolNames.stream().anyMatch(name -> name.contains("view") || name.contains("index")));
        Method toolTextMethod = ShellInfluxdbLLMTools.class.getDeclaredMethod("toolText");
        toolTextMethod.setAccessible(true);
        assertEquals("influxdb_tool.txt", toolTextMethod.invoke(new ShellInfluxdbLLMTools()));

        String capabilities = this.resourceText("/llm/internal_capabilities.txt");
        assertTrue(capabilities.contains("InfluxDB"));
        String protocols = this.resourceText("/llm/internal_protocols.txt");
        assertTrue(protocols.contains("InfluxDB"));
        String internalTool = this.resourceText("/llm/internal_tool.txt");
        assertTrue(internalTool.contains("InfluxDB"));
        String llmTools = this.sourceText("cn/oyzh/easyshell/internal/ShellLLMTools.java");
        assertTrue(llmTools.contains("client instanceof ShellInfluxdbClient"));
        assertTrue(llmTools.contains("influxdbClient.selectVersion()"));
        assertTrue(llmTools.contains("case \"influxdb\", \"influx\", \"influxql\" -> \"influxdb\";"));
        assertTrue(llmTools.contains("influxdb"));
        String llmUtil = this.sourceText("cn/oyzh/easyshell/llm/LLMDBToolsUtil.java");
        assertTrue(llmUtil.contains("result instanceof ShellInfluxdbQueryResult"));
    }

    @Test
    public void testIntegrationEntryPoints() throws Exception {
        String app = this.sourceText("cn/oyzh/easyshell/EasyShellApp.java");
        assertTrue(app.contains("DBColumnFieldManager.registerInitializer(DBDialect.INFLUXDB, ShellInfluxdbColumnUtil::init)"));
        assertTrue(app.contains("ShellInfluxdbConditionUtil.ensureRegistered()"));
        String store = this.sourceText("cn/oyzh/easyshell/store/ShellConnectStore.java");
        assertTrue(store.contains("public List<ShellConnect> loadInfluxdbType()"));
        assertTrue(store.contains("isInfluxdbType()"));
        String connectField = this.sourceText("cn/oyzh/easyshell/fx/connect/ShellConnectTextField.java");
        assertTrue(connectField.contains("store.loadInfluxdbType()"));
        String osType = this.sourceText("cn/oyzh/easyshell/fx/ShellOsTypeComboBox.java");
        assertTrue(osType.contains("this.addItem(ShellPrototype.INFLUXDB)"));
        assertTrue(osType.contains("new InfluxDBSVGGlyph()"));
        String clientUtil = this.sourceText("cn/oyzh/easyshell/util/ShellClientUtil.java");
        assertTrue(clientUtil.contains("connect.isInfluxdbType()"));
        assertTrue(clientUtil.contains("new ShellInfluxdbClient(connect)"));
        String tabPane = this.sourceText("cn/oyzh/easyshell/tabs/ShellTabPane.java");
        assertTrue(tabPane.contains("connect.isInfluxdbType()"));
        assertTrue(tabPane.contains("ShellInfluxdbTab.of(connect)"));
        String connectItem = this.sourceText("cn/oyzh/easyshell/trees/connect/ShellConnectTreeItem.java");
        assertTrue(connectItem.contains("isInfluxdbType()"));
        assertTrue(connectItem.contains("ShellInfluxdbViewFactory.transportData(this.value)"));
        assertTrue(this.sourceText("cn/oyzh/easyshell/trees/connect/ShellConnectTreeItemValue.java").contains("#22ADF6"));
        String dbTreeItem = this.sourceText("cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java");
        assertTrue(dbTreeItem.contains("case INFLUXDB"));
        String recordTargets = this.sourceText("cn/oyzh/easyshell/db/record/ShellRecordTargets.java");
        assertTrue(recordTargets.contains("new InfluxdbRecord"));
        assertTrue(recordTargets.contains("new InfluxdbRecordFilter"));
        assertTrue(recordTargets.contains("new InfluxdbRecordPrimaryKey"));
        assertTrue(ShellRecordTargetProbe.createRecord() instanceof InfluxdbRecord);
        assertTrue(ShellRecordTargetProbe.createFilter() instanceof InfluxdbRecordFilter);
        String queryTargets = this.sourceText("cn/oyzh/easyshell/db/query/ShellQueryTargets.java");
        assertTrue(queryTargets.contains("builder(item, DBDialect.INFLUXDB, item.connectName(), item.dbName())"));
        assertTrue(queryTargets.contains("ShellInfluxdbQueryEditor::new"));
        String terminalTargets = this.sourceText("cn/oyzh/easyshell/db/terminal/ShellTerminalTargets.java");
        assertTrue(terminalTargets.contains("DBDialect.INFLUXDB"));
        assertTrue(terminalTargets.contains("new ShellInfluxdbTerminalPane()"));
        String terminalComplete = this.sourceText("cn/oyzh/easyshell/db/terminal/ShellDBTerminalCompleteHandler.java");
        assertTrue(terminalComplete.contains("ShellInfluxdbQueryUtil.updateIndex"));
        String viewTarget = this.sourceText("cn/oyzh/easyshell/db/view/ShellViewTarget.java");
        assertTrue(viewTarget.contains("INFLUXDB"));
        String tableTarget = this.sourceText("cn/oyzh/easyshell/db/table/ShellTableTarget.java");
        assertTrue(tableTarget.contains("INFLUXDB"));
        String typeMapper = this.sourceText("cn/oyzh/easyshell/data/internal/ShellExternalTypeMapper.java");
        assertTrue(typeMapper.contains("Map.entry(\"influxdb\", new TypeSpec(ShellPrototype.INFLUXDB, 8086))"));
        String driverGroup = this.sourceText("cn/oyzh/easyshell/fx/driver/ShellDriverInstallGroup.java");
        assertTrue(driverGroup.contains("Map.entry(\"INFLUXDB\", \"InfluxDB\")"));
        String driverColumn = this.sourceText("cn/oyzh/easyshell/fx/driver/ShellDriverInfoTableColumn.java");
        assertTrue(driverColumn.contains("INFLUXDB"));
        assertTrue(Files.isRegularFile(Path.of(
                "src/main/java/cn/oyzh/easyshell/trees/influxdb/root/ShellInfluxdbRootTreeItem.java")));
        assertTrue(Files.isRegularFile(Path.of(
                "src/main/java/cn/oyzh/easyshell/terminal/influxdb/ShellInfluxdbTerminalPane.java")));
        assertTrue(Files.isRegularFile(Path.of(
                "src/main/java/cn/oyzh/easyshell/query/influxdb/ShellInfluxdbQueryEditor.java")));
    }

    @Test
    public void testInfluxSqlDistinctFromStandardSql() {
        // 专有语法差异由 InfluxdbSqlDialect + InfluxQL 客户端/辅助类承担，不得使用 JDBC 模板 SQL 生成器
        assertThrows(Exception.class, () -> {
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.INFLUXDB);
            connect.setHost("127.0.0.1:8086");
            ShellInfluxdbClient client = new ShellInfluxdbClient(connect);
            client.createTable(new DBTableCreateParam<>(new InfluxdbTable("x")));
        });
        assertEquals("TAG", ShellInfluxdbHelper.normalizeType("tag"));
        assertTrue(ShellInfluxdbHelper.isTagType("TAG"));
        assertFalse(ShellInfluxdbHelper.isNumberType("TAG"));
    }

    private static final class ShellRecordTargetProbe {

        static Object createRecord() {
            InfluxdbColumn column = new InfluxdbColumn("host", "TAG", true, false);
            return ShellRecordTargets.createRecord(DBDialect.INFLUXDB, List.of(column));
        }

        static Object createFilter() {
            try {
                Method method = ShellRecordTargets.class.getDeclaredMethod("createFilter", DBDialect.class);
                method.setAccessible(true);
                return method.invoke(null, DBDialect.INFLUXDB);
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        }
    }

    private String resourceText(String resource) throws Exception {
        try (InputStream input = this.getClass().getResourceAsStream(resource)) {
            assertNotNull("missing resource: " + resource, input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String sourceText(String relativePath) throws Exception {
        return Files.readString(Path.of("src/main/java/" + relativePath), StandardCharsets.UTF_8);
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
}
