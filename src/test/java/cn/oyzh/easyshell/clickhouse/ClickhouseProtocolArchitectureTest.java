package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.easyshell.clickhouse.generator.ClickhouseDdlUtil;
import cn.oyzh.easyshell.clickhouse.generator.table.ClickhouseTableAlertSqlGenerator;
import cn.oyzh.easyshell.clickhouse.generator.table.ClickhouseTableCreateSqlGenerator;
import cn.oyzh.easyshell.clickhouse.generator.view.ClickhouseViewAlertSqlGenerator;
import cn.oyzh.easyshell.clickhouse.generator.view.ClickhouseViewCreateSqlGenerator;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseIndex;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.controller.connect.clickhouse.ShellAddClickhouseConnectController;
import cn.oyzh.easyshell.controller.connect.clickhouse.ShellUpdateClickhouseConnectController;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.tabs.clickhouse.table.ShellClickhouseTableColumnExtraController;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nResourceBundle;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * ClickHouse 专用协议接入的静态契约、资源与注册测试。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseProtocolArchitectureTest {

    private static final List<String> LOCALES = List.of(
            "zh_CN", "zh_TW", "en", "ja_JP", "de", "ko_KR", "fr_FR", "it_IT"
    );

    private static final List<String> CLICKHOUSE_FXMLS = List.of(
            "/fxml/connect/clickhouse/shellAddClickhouseConnect.fxml",
            "/fxml/connect/clickhouse/shellUpdateClickhouseConnect.fxml",
            "/tabs/clickhouse/shellClickhouseTab.fxml",
            "/tabs/clickhouse/home/shellClickhouseHomeTab.fxml",
            "/tabs/clickhouse/table/shellClickhouseTableColumnExtra.fxml",
            "/tabs/clickhouse/table/shellClickhouseTableOptions.fxml"
    );

    private static final Pattern FXML_RESOURCE_KEY = Pattern.compile("%([^%\\s\"'{}<>]+)");

    @BeforeClass
    public static void setUpClass() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 方言能力与协议路由。
     */
    @Test
    public void dialectCapabilitiesAndRouting() {
        DBDialect dialect = DBDialect.CLICKHOUSE;
        assertEquals("CLICKHOUSE", dialect.name());
        assertTrue("ClickHouse 应支持数据库层级连接", dialect.supportDatabase());
        assertFalse("ClickHouse 不应有独立模式层级", dialect.supportSchema());

        ShellDataCapabilities capabilities = ShellDataCapabilitiesRegistry.of(dialect);
        assertNotNull("ClickHouse 数据能力必须注册", capabilities);
        assertTrue(capabilities.supportExportFormat("sql"));
        assertTrue(capabilities.supportImportFormat("json"));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.TABLE));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.VIEW));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.SEQUENCE));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.FUNCTION));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.TRIGGER));

        assertNotNull("ClickHouse 数据工作流适配器必须注册", ShellDataAdapters.of(dialect));
        assertEquals(dialect, ShellDataAdapters.of(dialect).getDialect());
        assertEquals(ShellPrototype.CLICKHOUSE, ShellDataAdapters.prototypeOf(dialect));
        assertEquals("Clickhouse", ShellPrototype.CLICKHOUSE);
        assertTrue("ClickHouse 必须进入 JDBC 驱动上下文支持列表",
                ShellJdbcDriverContext.SUPPORTED_TYPES.contains("CLICKHOUSE"));
        assertEquals(255, ShellDdlHelper.maxIdentifierLength(dialect));
    }

    /**
     * 驱动清单中的 ClickHouse 条目：标准专用协议而非通用 JDBC 兼容条目。
     */
    @Test
    public void driverManifestDefaults() throws Exception {
        JSONObject root;
        try (InputStream stream = this.getClass().getResourceAsStream("/driver/drivers.json")) {
            assertNotNull("drivers.json 资源缺失", stream);
            root = JSON.parseObject(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
        JSONArray drivers = root.getJSONArray("drivers");
        assertNotNull(drivers);
        JSONObject clickhouse = null;
        for (int i = 0; i < drivers.size(); i++) {
            JSONObject item = drivers.getJSONObject(i);
            if ("clickhouse-jdbc".equals(item.getString("id"))) {
                clickhouse = item;
                break;
            }
        }
        assertNotNull("drivers.json 缺少 clickhouse-jdbc 条目", clickhouse);
        assertEquals("CLICKHOUSE", clickhouse.getString("type"));
        assertEquals(Integer.valueOf(8123), clickhouse.getInteger("defaultPort"));
        assertEquals("com.clickhouse.jdbc.ClickHouseDriver", clickhouse.getString("driverClass"));
        assertEquals(List.of("jdbc:clickhouse://{host}:{port}/{database}?compress=0"),
                clickhouse.getList("urlPatterns", String.class));
        assertEquals(List.of("standard"), clickhouse.getList("tags", String.class));
        List<String> aliases = clickhouse.getList("aliases", String.class);
        assertTrue(aliases.contains("clickhouse"));
        assertTrue(aliases.contains("ch"));
        assertEquals(List.of("jdbc:clickhouse://{host}:{port}/{database}?compress=0"),
                JdbcDriverUtil.guessUrlPatterns("CLICKHOUSE"));
    }

    /**
     * FXML 引用文案在 8 种语言中完整存在。
     */
    @Test
    public void fxmlKeysExistInEveryLocale() throws Exception {
        Set<String> keys = new TreeSet<>();
        for (String fxml : CLICKHOUSE_FXMLS) {
            Path path = Path.of("src/main/resources" + fxml);
            assertTrue("Missing FXML: " + path, Files.exists(path));
            Matcher matcher = FXML_RESOURCE_KEY.matcher(Files.readString(path));
            while (matcher.find()) {
                keys.add(matcher.group(1));
            }
        }
        assertFalse(keys.isEmpty());
        for (String locale : LOCALES) {
            Properties i18n = this.loadProperties("/i18n_" + locale + ".properties");
            Properties baseI18n = this.loadProperties("/base_i18n_" + locale + ".properties");
            for (String key : keys) {
                Properties source = key.startsWith("base.") ? baseI18n : i18n;
                String value = source.getProperty(key);
                assertNotNull(locale + " missing FXML resource key: " + key, value);
                assertFalse(locale + " blank FXML resource key: " + key, value.isBlank());
            }
        }
    }

    /**
     * 连接 FXML 严格加载并匹配控制器注解路径。
     */
    @Test
    public void connectFxmlLoadsStrictly() throws Exception {
        this.runFx(() -> {
            for (String fxml : List.of(
                    "/fxml/connect/clickhouse/shellAddClickhouseConnect.fxml",
                    "/fxml/connect/clickhouse/shellUpdateClickhouseConnect.fxml")) {
                URL url = getClass().getResource(fxml);
                assertNotNull("Missing resource: " + fxml, url);
                FXMLLoader loader = new FXMLLoader(url);
                loader.setResources(I18nResourceBundle.INSTANCE);
                Object root = loader.load();
                assertNotNull(root);
                assertNotNull(loader.getController());
            }
        });
        assertTrue(ShellAddClickhouseConnectController.class.getAnnotation(StageAttribute.class).value()
                .endsWith("fxml/connect/clickhouse/shellAddClickhouseConnect.fxml"));
        assertTrue(ShellUpdateClickhouseConnectController.class.getAnnotation(StageAttribute.class).value()
                .endsWith("fxml/connect/clickhouse/shellUpdateClickhouseConnect.fxml"));
    }

    /**
     * 字段类型初始化器已登记。
     */
    @Test
    public void columnInitializerRegistered() throws Exception {
        String app = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/EasyShellApp.java"));
        assertTrue(app.contains("DBColumnFieldManager.registerInitializer(DBDialect.CLICKHOUSE, ShellClickhouseColumnUtil::init)"));
        ShellClickhouseColumnUtil.init();
        assertFalse(DBColumnFieldManager.fieldNames(DBDialect.CLICKHOUSE).isEmpty());
        assertTrue(DBColumnFieldManager.supportInteger(DBDialect.CLICKHOUSE, "UInt64"));
        assertTrue(DBColumnFieldManager.supportString(DBDialect.CLICKHOUSE, "String"));
        assertFalse(DBColumnFieldManager.supportString(DBDialect.CLICKHOUSE, "UInt64"));
    }

    /**
     * 界面类型候选统一大写展示，写回字段模型和生成 DDL 时必须还原 ClickHouse 标准类型大小写。
     */
    @Test
    public void columnTypeCanonicalizationForDdl() {
        ShellClickhouseColumnUtil.init();
        assertEquals("String", ShellClickhouseColumnUtil.canonicalType("STRING"));
        assertEquals("UInt64", ShellClickhouseColumnUtil.canonicalType("uint64"));
        assertEquals("Nullable(String)", ShellClickhouseColumnUtil.canonicalType("NULLABLE(STRING)"));
        assertEquals("Array(Nullable(String))",
                ShellClickhouseColumnUtil.canonicalType("array(nullable(string))"));
        assertEquals("LowCardinality(String)",
                ShellClickhouseColumnUtil.canonicalType("LOWCARDINALITY(STRING)"));
        assertEquals("Map(String, UInt64)",
                ShellClickhouseColumnUtil.canonicalType("MAP(STRING,UINT64)"));
        assertEquals("Decimal(18,4)", ShellClickhouseColumnUtil.canonicalType("DECIMAL(18,4)"));
        assertEquals("DateTime64(3)", ShellClickhouseColumnUtil.canonicalType("DATETIME64(3)"));
        assertEquals("Tuple(a String, b Nullable(UInt64))",
                ShellClickhouseColumnUtil.canonicalType("TUPLE(a STRING, b NULLABLE(UINT64))"));

        ClickhouseColumn column = new ClickhouseColumn();
        column.setName("aa");
        column.setType("STRING");
        assertEquals("模型类型应规范为 String", "String", column.getType());
        column.setNullable(true);
        assertEquals("Nullable(String)", ClickhouseDdlUtil.ddlType(column));
        column.setType("UINT64");
        column.setNullable(false);
        assertEquals("UInt64", ClickhouseDdlUtil.ddlType(column));
    }

    /**
     * ClickHouse 类型选择框应显示数据库原始大小写，而不是统一大写文本。
     */
    @Test
    public void typeControlDisplaysOriginalTypeCase() throws Exception {
        this.runFx(() -> {
            ClickhouseColumn column = new ClickhouseColumn();
            column.setName("id");
            column.setType("UInt64");
            column.setNullable(false);
            DBFiledTypeComboBox comboBox = column.getTypeControl();
            assertEquals("UInt64", comboBox.getText());
            assertFalse(column.isChanged());

            ClickhouseColumn decimal = new ClickhouseColumn();
            decimal.setName("amount");
            decimal.setType("Decimal(12, 2)");
            decimal.setNullable(false);
            assertEquals("Decimal(12, 2)", decimal.getTypeControl().getText());
            assertFalse(decimal.isChanged());
        });
    }

    /**
     * 打开表设计页初始化字段扩展属性时，不应把已有字段误标为已变更。
     */
    @Test
    public void columnExtraInitDoesNotMarkExistingColumnChanged() throws Exception {
        ShellClickhouseColumnUtil.init();
        this.runFx(() -> {
            URL url = getClass().getResource("/tabs/clickhouse/table/shellClickhouseTableColumnExtra.fxml");
            assertNotNull("Missing resource: /tabs/clickhouse/table/shellClickhouseTableColumnExtra.fxml", url);
            FXMLLoader loader = new FXMLLoader(url);
            loader.setResources(I18nResourceBundle.INSTANCE);
            Object root = loader.load();
            assertNotNull(root);
            ShellClickhouseTableColumnExtraController controller = loader.getController();
            ClickhouseColumn source = new ClickhouseColumn();
            source.setName("id");
            source.setType("UInt64");
            source.setNullable(false);
            source.setPrimaryKey(true);
            ClickhouseColumn column = new ClickhouseColumn();
            column.copy(source);
            controller.init(column, null);
            assertFalse("初始化字段扩展属性不应把已有字段标记为已变更", column.isChanged());
            assertFalse("初始化不应写入 autoIncrement 变更", column.isAutoIncrementChanged());
        });
    }

    /**
     * DDL 生成器按 ClickHouse 语法输出 ENGINE/ORDER BY 与索引语句。
     */
    @Test
    public void ddlGeneratorsUseClickHouseSyntax() {
        ClickhouseTable table = new ClickhouseTable();
        table.setName("t_ddl");
        table.setEngine("MergeTree");
        table.setOrderBy("id");
        ClickhouseColumn id = new ClickhouseColumn();
        id.setName("id");
        id.setType("UInt64");
        id.setNullable(false);
        ClickhouseColumn name = new ClickhouseColumn();
        name.setName("name");
        name.setType("String");
        name.setNullable(false);
        table.setColumns(List.of(id, name));
        String create = ClickhouseDdlUtil.tableDefinition("demo", "t_ddl", table.getColumns(),
                table.getEngine(), table.getOrderBy(), table.getPartitionBy(),
                table.getPrimaryKeyExpression(), table.getSampleBy(), table.getTtl(), table.getSettings(),
                table.getComment());
        assertNotNull(create);
        assertTrue(create, create.contains("ENGINE = MergeTree"));
        assertTrue(create, create.contains("ORDER BY id"));
        assertNotNull(ClickhouseTableCreateSqlGenerator.class);
        assertNotNull(ClickhouseTableAlertSqlGenerator.class);
        assertNotNull(ClickhouseViewCreateSqlGenerator.class);
        assertNotNull(ClickhouseViewAlertSqlGenerator.class);

        ClickhouseIndex index = new ClickhouseIndex();
        index.setName("idx_name");
        index.setTableName("t_ddl");
        DBIndexColumn indexColumn = new DBIndexColumn();
        indexColumn.setColumnName("name");
        index.setColumns(List.of(indexColumn));
        index.setIndexType("minmax");
        index.setGranularity(4);
        String add = ClickhouseDdlUtil.addIndexDefinition("demo", "t_ddl", index);
        assertTrue(add, add.contains("ADD INDEX"));
        assertTrue(add, add.contains("TYPE minmax"));
        assertTrue(add, add.contains("GRANULARITY 4"));
        String drop = ClickhouseDdlUtil.dropIndexDefinition("demo", "t_ddl", "idx_name");
        assertTrue(drop, drop.contains("DROP INDEX"));
    }

    private Properties loadProperties(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream stream = getClass().getResourceAsStream(resource)) {
            assertNotNull("Missing resource: " + resource, stream);
            properties.load(stream);
        }
        return properties;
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
            throw new AssertionError("JavaFX action failed", error.get());
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}