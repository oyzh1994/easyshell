package cn.oyzh.easyshell.phoenix;

import cn.oyzh.common.db.PhoenixSqlDialect;
import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlDialects;
import cn.oyzh.easyshell.controller.connect.phoenix.ShellAddPhoenixConnectController;
import cn.oyzh.easyshell.controller.connect.phoenix.ShellUpdatePhoenixConnectController;
import cn.oyzh.easyshell.data.phoenix.ShellPhoenixDataSqlUtil;
import cn.oyzh.easyshell.db.data.adapter.PhoenixDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcConnConfig;
import cn.oyzh.easyshell.jdbc.ShellJdbcConnManager;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.ShellPhoenixConnConfig;
import cn.oyzh.easyshell.phoenix.ShellPhoenixConnManager;
import cn.oyzh.easyshell.phoenix.ShellPhoenixHelper;
import cn.oyzh.easyshell.phoenix.ShellPhoenixLLMTools;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.fx.db.DBConnectionScope;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import dev.langchain4j.agent.tool.Tool;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Types;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Phoenix 专用协议架构与资源完整性守卫测试。
 * <p>
 * 覆盖 base 方言、fx-db 方言标志、专用客户端/配置/管理器（非通用 JDBC）、驱动上下文、
 * 数据适配器、入口接线、FXML/控制器/8 语言 i18n、LLM 工具与内部协议说明资源。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixProtocolArchitectureTest {

    private static final List<String> LOCALES = List.of(
            "en", "zh_CN", "zh_TW", "de", "fr_FR", "it_IT", "ja_JP", "ko_KR");

    private static final List<String> PHOENIX_I18N_KEYS = List.of(
            "shell.phoenix.column.kind", "shell.phoenix.expression",
            "shell.phoenix.immutableRows", "shell.phoenix.saltBuckets",
            "shell.phoenix.defaultColumnFamily", "shell.phoenix.disableWal",
            "shell.phoenix.updateCacheFrequency");

    @BeforeClass
    public static void setUpClass() {
        ShellPhoenixColumnUtil.init();
    }

    /**
     * base 方言、类型解析与 DDL 基础工具
     */
    @Test
    public void testBaseDialectAndDdlHelpers() {
        assertEquals(SqlDatabase.PHOENIX, SqlDialects.parse("PHOENIX"));
        assertEquals(SqlDatabase.PHOENIX, SqlDialects.parse("phoenix"));
        assertEquals(SqlDatabase.PHOENIX, SqlDialects.parse(" phoenix "));
        assertTrue(SqlDialects.get(SqlDatabase.PHOENIX) instanceof PhoenixSqlDialect);
        assertTrue(SqlAnalyzer.isQuery("SELECT 1 FROM SYSTEM.CATALOG", SqlDatabase.PHOENIX));
        assertFalse(SqlAnalyzer.isQuery("UPSERT INTO t VALUES (1)", SqlDatabase.PHOENIX));

        assertEquals("INTEGER ARRAY", PhoenixDdlUtil.displayType(3004, null, null, null, null));
        assertEquals("BIGINT ARRAY", PhoenixDdlUtil.displayType(2995, null, null, null, null));
        assertEquals("VARCHAR ARRAY", PhoenixDdlUtil.displayType(3012, null, null, null, null));
        assertEquals("VARCHAR(32)", PhoenixDdlUtil.displayType(null, "VARCHAR", 32, null, null));
        assertEquals("DECIMAL(10, 2)", PhoenixDdlUtil.displayType(null, "DECIMAL", 10, 2, null));
        assertEquals("FLOAT", PhoenixDdlUtil.displayType(null, "REAL", null, null, null));
        assertEquals("FLOAT", PhoenixDdlUtil.displayType(Types.FLOAT, null, null, null, null));
        PhoenixColumn floatColumn = new PhoenixColumn("c_float");
        floatColumn.setType("REAL");
        assertEquals("FLOAT", PhoenixDdlUtil.ddlType(floatColumn));
        floatColumn.setType("FLOAT4");
        assertEquals("FLOAT", PhoenixDdlUtil.ddlType(floatColumn));
        floatColumn.setType("TINYINT");
        assertTrue(floatColumn.supportInteger());
        assertTrue(PhoenixColumn.isIntegerType("TINYINT"));
        assertEquals("\"S\".\"T\"", PhoenixDdlUtil.qualified("S", "T"));
        assertEquals("\"a\"\"b\"", PhoenixDdlUtil.quote("a\"b"));
        assertEquals("a\"b", PhoenixDdlUtil.unquote("\"a\"\"b\""));
        assertEquals("'it''s'", PhoenixDdlUtil.literal("it's"));
        assertEquals("UPSERT INTO \"T\" VALUES (1)", PhoenixDdlUtil.stripSemicolon(" UPSERT INTO \"T\" VALUES (1); "));
        assertTrue(PhoenixDdlUtil.isDefaultSchema("DEFAULT"));
        assertTrue(PhoenixDdlUtil.isSystemSchema("SYSTEM"));
        assertFalse(PhoenixDdlUtil.isSystemSchema("PHX_ARCH"));
        assertFalse(PhoenixDdlUtil.isGenerated("ALWAYS"));

        assertEquals("DECIMAL", ShellPhoenixColumnUtil.normalizeType(" decimal(18,4) "));
        assertEquals("INTEGER ARRAY", ShellPhoenixColumnUtil.normalizeType(" integer[] "));
        assertEquals("INTEGER", ShellPhoenixColumnUtil.normalizeDriverType("INT"));
        assertEquals("BOOLEAN", ShellPhoenixColumnUtil.normalizeDriverType("BOOL"));
        assertEquals("TINYINT", ShellPhoenixColumnUtil.normalizeDriverType("BYTE"));
        assertEquals("DOUBLE", ShellPhoenixColumnUtil.normalizeDriverType("DOUBLE PRECISION"));
        assertEquals("CHARACTER", ShellPhoenixColumnUtil.normalizeDriverType("CHAR"));
        assertEquals("INTEGER", ShellPhoenixColumnUtil.arrayBaseType("INTEGER ARRAY"));
        assertEquals(Integer.valueOf(18), ShellPhoenixColumnUtil.parseSize("DECIMAL(18,4)"));
        assertEquals(Integer.valueOf(4), ShellPhoenixColumnUtil.parseDigits("DECIMAL(18,4)"));
        assertEquals("12.50", ShellPhoenixDataSqlUtil.literal(new BigDecimal("12.50")));
        assertEquals("NULL", ShellPhoenixDataSqlUtil.literal(null));

        PhoenixColumn column = new PhoenixColumn("amount");
        column.setType("DECIMAL(18,4)");
        assertTrue(column.supportDigits());
        assertFalse(column.supportAutoIncrement());
        assertFalse(column.supportGenerated());
        column.setType("VARCHAR");
        assertTrue(column.supportString());
        assertTrue(column.supportSize());
        column.setType("BOOLEAN");
        assertTrue(column.supportBoolean());
    }

    /**
     * fx-db 方言标志、专用客户端/配置/管理器、适配器与驱动上下文
     */
    @Test
    public void testDedicatedClientAndAdapterNotGenericJdbc() {
        assertEquals(DBConnectionScope.SINGLE, DBDialect.PHOENIX.connectionScope());
        assertEquals(DBScopeLevel.SCHEMA, DBDialect.PHOENIX.scopeLevel());
        assertTrue(DBDialect.PHOENIX.connectSingle());
        assertFalse(DBDialect.PHOENIX.supportDatabase());
        assertTrue(DBDialect.PHOENIX.supportSchema());
        assertFalse(DBDialect.PHOENIX.indexDropOnTable());

        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.PHOENIX);
        connect.setHost("127.0.0.1:18765");
        connect.setUser("phoenix");
        connect.setPassword("secret");
        assertTrue(connect.isPhoenixType());
        assertFalse(connect.isJdbcType());

        ShellPhoenixClient client = (ShellPhoenixClient) ShellClientUtil.newClient(connect);
        assertNotNull(client);
        assertTrue(client.getConnManager() instanceof ShellPhoenixConnManager);
        assertTrue(((ShellPhoenixConnManager) client.getConnManager()).getConfig() instanceof ShellPhoenixConnConfig);
        // 专用协议客户端，不继承通用 JDBC 客户端及其连接配置/管理器
        assertFalse(ShellJdbcClient.class.isInstance(client));
        assertFalse(ShellJdbcConnManager.class.isAssignableFrom(ShellPhoenixConnManager.class));
        assertFalse(ShellJdbcConnConfig.class.isAssignableFrom(ShellPhoenixConnConfig.class));

        String url = "jdbc:phoenix:thin:url=http://127.0.0.1:18765;serialization=PROTOBUF";
        assertEquals(url, ShellPhoenixHelper.jdbcUrl(connect));
        assertEquals("", ShellPhoenixHelper.defaultEnvironment());
        assertEquals(url, ShellPhoenixHelper.connConfig(connect).getUrl());
        assertEquals(url + ";phoenix.query.timeoutMs=60000",
                ShellPhoenixHelper.appendEnvironment(url, "# comment\nphoenix.query.timeoutMs=60000"));
        assertEquals("DEFAULT", ShellPhoenixHelper.connConfig(connect).getDefaultSchema());
        assertEquals("phoenix", ShellPhoenixHelper.connConfig(connect).getDatabase());

        ShellDataAdapter adapter = ShellDataAdapters.of(DBDialect.PHOENIX);
        assertNotNull("Phoenix 数据工作流适配器必须注册", adapter);
        assertTrue(adapter instanceof PhoenixDataAdapter);
        assertEquals(DBDialect.PHOENIX, adapter.getDialect());
        assertEquals(ShellPrototype.PHOENIX, ShellDataAdapters.prototypeOf(DBDialect.PHOENIX));
        assertNotNull(ShellDataAdapters.of(client));
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.stream()
                .anyMatch(type -> type.equalsIgnoreCase("PHOENIX")));
    }

    /**
     * 各功能入口接线
     */
    @Test
    public void testEntryPointsAndFeatureWiring() throws Exception {
        String app = this.sourceText("cn/oyzh/easyshell/EasyShellApp.java");
        assertTrue(app.contains("DBColumnFieldManager.registerInitializer(DBDialect.PHOENIX, ShellPhoenixColumnUtil::init)"));
        assertTrue(app.contains("ShellPhoenixConditionUtil.ensureRegistered()"));
        String clientUtil = this.sourceText("cn/oyzh/easyshell/util/ShellClientUtil.java");
        assertTrue(clientUtil.contains("connect.isPhoenixType()"));
        assertTrue(clientUtil.contains("new ShellPhoenixClient(connect)"));
        String guide = this.sourceText("cn/oyzh/easyshell/controller/connect/ShellAddConnectGuidController.java");
        assertTrue(guide.contains("ShellViewFactory.addPhoenixConnect(group)"));
        String store = this.sourceText("cn/oyzh/easyshell/store/ShellConnectStore.java");
        assertTrue(store.contains("public List<ShellConnect> loadPhoenixType()"));
        String connectField = this.sourceText("cn/oyzh/easyshell/fx/connect/ShellConnectTextField.java");
        assertTrue(connectField.contains("ShellPrototype.PHOENIX.equalsIgnoreCase(this.filterMode)"));
        assertTrue(connectField.contains("store.loadPhoenixType()"));
        String osType = this.sourceText("cn/oyzh/easyshell/fx/ShellOsTypeComboBox.java");
        assertTrue(osType.contains("this.addItem(ShellPrototype.PHOENIX)"));
        assertTrue(osType.contains("case \"phoenix\" -> new PhoenixSVGGlyph();"));
        String tabPane = this.sourceText("cn/oyzh/easyshell/tabs/ShellTabPane.java");
        assertTrue(tabPane.contains("connect.isPhoenixType()"));
        assertTrue(tabPane.contains("tab = ShellPhoenixTab.of(connect);"));
        String connectItem = this.sourceText("cn/oyzh/easyshell/trees/connect/ShellConnectTreeItem.java");
        assertTrue(connectItem.contains("ShellPhoenixViewFactory.transportData(this.value)"));
        assertTrue(connectItem.contains("ShellViewFactory.updatePhoenixConnect(this.value)"));
        String connectItemValue = this.sourceText("cn/oyzh/easyshell/trees/connect/ShellConnectTreeItemValue.java");
        assertTrue(connectItemValue.contains("#F58220"));
        String driverGroup = this.sourceText("cn/oyzh/easyshell/fx/driver/ShellDriverInstallGroup.java");
        assertTrue(driverGroup.contains("Map.entry(\"PHOENIX\", \"Apache Phoenix\")"));
        String typeMapper = this.sourceText("cn/oyzh/easyshell/data/internal/ShellExternalTypeMapper.java");
        assertTrue(typeMapper.contains("Map.entry(\"phoenix\", new TypeSpec(ShellPrototype.PHOENIX, 8765))"));
        String capabilities = this.sourceText("cn/oyzh/easyshell/db/data/ShellDataCapabilitiesRegistry.java");
        assertTrue(capabilities.contains("PHOENIX_OBJECTS"));
        assertTrue(capabilities.contains("map.put(DBDialect.PHOENIX, new ShellDataCapabilities(DBDialect.PHOENIX,"));
        String ddlHelper = this.sourceText("cn/oyzh/easyshell/db/ShellDdlHelper.java");
        assertTrue(ddlHelper.contains("PHOENIX"));
        String terminal = this.sourceText("cn/oyzh/easyshell/db/terminal/ShellDBTerminalCompleteHandler.java");
        assertTrue(terminal.contains("case \"phoenix\" -> ShellPhoenixQueryUtil.updateIndex((ShellPhoenixClient) client);"));
        assertTrue(terminal.contains("case \"phoenix\" -> combine("));
        String indexDesign = this.sourceText("cn/oyzh/easyshell/tabs/db/ShellDBIndexDesignTabController.java");
        assertTrue(indexDesign.contains("this.getDialect() == DBDialect.PHOENIX"));
        String dbTreeItem = this.sourceText("cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java");
        assertTrue(dbTreeItem.contains("case PHOENIX -> \"/tabs/phoenix/table/shellPhoenixTableOptions.fxml\";"));
        assertTrue(dbTreeItem.contains("case PHOENIX -> \"/tabs/phoenix/table/shellPhoenixTableColumnExtra.fxml\";"));
        assertTrue(dbTreeItem.contains("case PHOENIX -> new PhoenixTable();"));
        assertTrue(dbTreeItem.contains("case PHOENIX -> new PhoenixColumn();"));
        String queryTargets = this.sourceText("cn/oyzh/easyshell/db/query/ShellQueryTargets.java");
        assertTrue(queryTargets.contains("DBDialect.PHOENIX"));
        assertTrue(queryTargets.contains("ShellPhoenixClient"));
        String recordTargets = this.sourceText("cn/oyzh/easyshell/db/record/ShellRecordTargets.java");
        assertTrue(recordTargets.contains("case PHOENIX -> new PhoenixRecord(columns(columns));"));
        assertTrue(recordTargets.contains("case PHOENIX -> new PhoenixRecordFilter();"));
    }

    /**
     * 连接控制器注解、FXML、SVG 与 8 语言 i18n 完整性
     */
    @Test
    public void testFxmlControllersSvgAndI18n() throws Exception {
        StageAttribute add = ShellAddPhoenixConnectController.class.getAnnotation(StageAttribute.class);
        StageAttribute update = ShellUpdatePhoenixConnectController.class.getAnnotation(StageAttribute.class);
        assertNotNull(add);
        assertNotNull(update);
        assertTrue(add.value().endsWith("connect/phoenix/shellAddPhoenixConnect.fxml"));
        assertTrue(update.value().endsWith("connect/phoenix/shellUpdatePhoenixConnect.fxml"));
        assertEquals(FXStageStyle.EXTENDED, add.stageStyle());
        assertEquals(FXStageStyle.EXTENDED, update.stageStyle());
        assertEquals(StageController.class, ShellAddPhoenixConnectController.class.getSuperclass());
        assertEquals(StageController.class, ShellUpdatePhoenixConnectController.class.getSuperclass());

        String[][] pages = {
                {"/fxml/connect/phoenix/shellAddPhoenixConnect.fxml", "ShellAddPhoenixConnectController"},
                {"/fxml/connect/phoenix/shellUpdatePhoenixConnect.fxml", "ShellUpdatePhoenixConnectController"},
                {"/tabs/phoenix/shellPhoenixTab.fxml", "ShellPhoenixTabController"},
                {"/tabs/phoenix/home/shellPhoenixHomeTab.fxml", "ShellPhoenixHomeTabController"},
                {"/tabs/phoenix/table/shellPhoenixTableOptions.fxml", "ShellPhoenixTableOptionsController"},
                {"/tabs/phoenix/table/shellPhoenixTableColumnExtra.fxml", "ShellPhoenixTableColumnExtraController"}
        };
        for (String[] page : pages) {
            String content = this.resourceText(page[0]);
            assertTrue(page[0] + " 缺少控制器 " + page[1], content.contains(page[1]));
            assertTrue(page[0] + " 缺少 fx:controller", content.contains("fx:controller="));
        }
        String addFxml = this.resourceText("/fxml/connect/phoenix/shellAddPhoenixConnect.fxml");
        for (String id : List.of("name", "hostIp", "hostPort", "userName", "password",
                "sslMode", "osType", "connectTimeOut", "env", "remark", "driverPane", "proxyPane", "jumpPane")) {
            assertTrue("Phoenix 连接页缺少控件: " + id, addFxml.contains("fx:id=\"" + id + "\""));
        }
        assertTrue(addFxml.contains("value=\"8765\""));
        assertTrue(addFxml.contains("text=\"phoenix\""));
        String options = this.resourceText("/tabs/phoenix/table/shellPhoenixTableOptions.fxml");
        for (String id : List.of("immutableRows", "saltBuckets", "defaultColumnFamily",
                "disableWal", "updateCacheFrequency")) {
            assertTrue("Phoenix 表选项缺少控件: " + id, options.contains("fx:id=\"" + id + "\""));
        }
        String extra = this.resourceText("/tabs/phoenix/table/shellPhoenixTableColumnExtra.fxml");
        assertTrue(extra.contains("fx:id=\"defaultValue\""));
        assertTrue(extra.contains("fx:id=\"columnKind\""));
        String guide = this.resourceText("/fxml/connect/shellAddConnectGuid.fxml");
        int phoenixCard = guide.indexOf("userData=\"phoenix\"");
        assertTrue(phoenixCard > 0);
        assertTrue(guide.substring(phoenixCard).contains("PhoenixSVGGlyph"));

        String svg = this.resourceText("/fx-svg/database/Phoenix.svg");
        assertTrue(svg.contains("<path "));
        assertFalse(svg.contains("<rect"));
        assertFalse(svg.contains("<defs"));
        assertFalse(svg.contains("style="));

        Set<String> english = this.phoenixKeys("/i18n_en.properties");
        assertEquals(Set.copyOf(PHOENIX_I18N_KEYS), english);
        for (String locale : LOCALES) {
            Set<String> keys = this.phoenixKeys("/i18n_" + locale + ".properties");
            assertEquals("missing Phoenix keys in i18n_" + locale, english, keys);
            Properties properties = this.loadProperties("/i18n_" + locale + ".properties");
            for (String key : english) {
                assertFalse(locale + " 中 " + key + " 为空", properties.getProperty(key).isBlank());
            }
        }
    }

    /**
     * LLM 工具声明、工具说明与内部协议资源
     */
    @Test
    public void testLlmToolContractsAndInternalResources() throws Exception {
        Set<String> toolNames = Arrays.stream(ShellPhoenixLLMTools.class.getMethods())
                .map(method -> method.getAnnotation(Tool.class))
                .filter(Objects::nonNull)
                .map(Tool::name)
                .collect(Collectors.toSet());
        assertTrue(toolNames.containsAll(List.of(
                "phoenix_get_server_version", "phoenix_get_current_scope",
                "phoenix_execute_sql", "phoenix_execute_sql_default_schema",
                "phoenix_execute_sql_raw", "phoenix_execute_sql_raw_default_schema",
                "phoenix_list_schemas", "phoenix_list_tables", "phoenix_list_views",
                "phoenix_show_create_table", "phoenix_show_create_view",
                "phoenix_list_indexes", "phoenix_explain_sql", "phoenix_explain_sql_default_schema")));
        Method toolText = ShellPhoenixLLMTools.class.getDeclaredMethod("toolText");
        toolText.setAccessible(true);
        assertEquals("phoenix_tool.txt", toolText.invoke(new ShellPhoenixLLMTools()));
        String toolResource = this.resourceText("/llm/phoenix_tool.txt");
        assertTrue(toolResource.contains("phoenix_list_schemas"));
        assertTrue(toolResource.contains("phoenix_explain_sql"));
        assertTrue(this.resourceText("/llm/internal_capabilities.txt").contains("Phoenix"));
        assertTrue(this.resourceText("/llm/internal_protocols.txt").contains("Phoenix"));
        assertTrue(this.resourceText("/llm/internal_tool.txt").contains("Phoenix"));

        String llmTools = this.sourceText("cn/oyzh/easyshell/internal/ShellLLMTools.java");
        assertTrue(llmTools.contains("case \"phoenix\", \"apachephoenix\" -> \"phoenix\";"));
        assertTrue(llmTools.contains("client instanceof ShellPhoenixClient"));
        assertTrue(llmTools.contains("phoenixClient.selectVersion()"));
        String llmUtil = this.sourceText("cn/oyzh/easyshell/llm/LLMDBToolsUtil.java");
        assertTrue(llmUtil.contains("result instanceof ShellPhoenixQueryResult"));
    }

    /**
     * 数据导入数组列文本值需转换为 ARRAY 字面量
     */
    @Test
    public void testImportArrayColumnTextValue() {
        PhoenixColumn column = new PhoenixColumn();
        column.setType("INTEGER ARRAY");
        Object jsonValue = ShellPhoenixDataSqlUtil.normalizeValue(column, "[1, 2, 3]");
        assertTrue("JSON 数组文本应解析为列表", jsonValue instanceof List<?>);
        assertEquals("ARRAY[1, 2, 3]", ShellPhoenixDataSqlUtil.literal(jsonValue, column));
        Object prefixedValue = ShellPhoenixDataSqlUtil.normalizeValue(column, "ARRAY[4, 5]");
        assertEquals("ARRAY[4, 5]", ShellPhoenixDataSqlUtil.literal(prefixedValue, column));
        Object stringValue = ShellPhoenixDataSqlUtil.normalizeValue(column, "[\"a\", \"b\"]");
        assertEquals("ARRAY['a', 'b']", ShellPhoenixDataSqlUtil.literal(stringValue, column));
    }

    private Set<String> phoenixKeys(String resource) throws Exception {
        Properties properties = this.loadProperties(resource);
        return properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith("shell.phoenix."))
                .collect(Collectors.toSet());
    }

    private Properties loadProperties(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream input = this.getClass().getResourceAsStream(resource)) {
            assertNotNull("Missing i18n resource: " + resource, input);
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        return properties;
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
}
