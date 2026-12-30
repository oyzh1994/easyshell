package cn.oyzh.easyshell.tdengine;

import cn.oyzh.easyshell.controller.connect.tdengine.ShellAddTdengineConnectController;
import cn.oyzh.easyshell.controller.connect.tdengine.ShellUpdateTdengineConnectController;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.tabs.tdengine.table.ShellTdengineTableColumnExtraController;
import cn.oyzh.easyshell.tabs.tdengine.table.ShellTdengineTableOptionsController;
import cn.oyzh.easyshell.tdengine.generator.TdengineDdlUtil;
import cn.oyzh.easyshell.tdengine.generator.table.TdengineTableAlertSqlGenerator;
import cn.oyzh.easyshell.tdengine.generator.table.TdengineTableCreateSqlGenerator;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineIndex;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import cn.oyzh.fx.db.param.DBTableCreateParam;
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
 * TDengine 专用协议接入的静态契约、资源与注册测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineProtocolArchitectureTest {

    private static final List<String> LOCALES = List.of(
            "zh_CN", "zh_TW", "en", "ja_JP", "de", "ko_KR", "fr_FR", "it_IT"
    );

    private static final List<String> TDENGINE_FXMLS = List.of(
            "/fxml/connect/tdengine/shellAddTdengineConnect.fxml",
            "/fxml/connect/tdengine/shellUpdateTdengineConnect.fxml",
            "/tabs/tdengine/shellTdengineTab.fxml",
            "/tabs/tdengine/home/shellTdengineHomeTab.fxml",
            "/tabs/tdengine/table/shellTdengineTableColumnExtra.fxml",
            "/tabs/tdengine/table/shellTdengineTableOptions.fxml"
    );

    private static final Pattern FXML_RESOURCE_KEY = Pattern.compile("%([^%\\s\"'{}<>]+)");

    @BeforeClass
    public static void setUpClass() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void dialectCapabilitiesAndRouting() {
        DBDialect dialect = DBDialect.TDENGINE;
        assertEquals("TDENGINE", dialect.name());
        assertTrue("TDengine 应支持数据库层级连接", dialect.supportDatabase());
        assertFalse("TDengine 不应有独立模式层级", dialect.supportSchema());

        ShellDataCapabilities capabilities = ShellDataCapabilitiesRegistry.of(dialect);
        assertNotNull("TDengine 数据能力必须注册", capabilities);
        assertTrue(capabilities.supportExportFormat("sql"));
        assertTrue(capabilities.supportImportFormat("json"));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.TABLE));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.VIEW));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.SEQUENCE));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.FUNCTION));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.PROCEDURE));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.TRIGGER));
        assertFalse(capabilities.supportTransportObject(ShellDataObjectType.EVENT));

        assertNotNull("TDengine 数据工作流适配器必须注册", ShellDataAdapters.of(dialect));
        assertEquals(dialect, ShellDataAdapters.of(dialect).getDialect());
        assertEquals(ShellPrototype.TDENGINE, ShellDataAdapters.prototypeOf(dialect));
        assertEquals("TDengine", ShellPrototype.TDENGINE);
        assertTrue("TDengine 必须进入 JDBC 驱动上下文支持列表",
                ShellJdbcDriverContext.SUPPORTED_TYPES.contains("TDENGINE"));
        assertEquals(255, ShellDdlHelper.maxIdentifierLength(dialect));
    }

    @Test
    public void driverManifestDefaults() throws Exception {
        JSONObject root;
        try (InputStream stream = this.getClass().getResourceAsStream("/driver/drivers.json")) {
            assertNotNull("drivers.json 资源缺失", stream);
            root = JSON.parseObject(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
        JSONArray drivers = root.getJSONArray("drivers");
        assertNotNull(drivers);
        JSONObject tdengine = null;
        for (int i = 0; i < drivers.size(); i++) {
            JSONObject item = drivers.getJSONObject(i);
            if ("taos-jdbcdriver".equals(item.getString("id"))) {
                tdengine = item;
                break;
            }
        }
        assertNotNull("drivers.json 缺少 taos-jdbcdriver 条目", tdengine);
        assertEquals("TDENGINE", tdengine.getString("type"));
        assertEquals(Integer.valueOf(6041), tdengine.getInteger("defaultPort"));
        assertEquals("com.taosdata.jdbc.ws.WebSocketDriver", tdengine.getString("driverClass"));
        assertEquals(List.of("jdbc:TAOS-WS://{host}:{port}/{database}"),
                tdengine.getList("urlPatterns", String.class));
        assertEquals(List.of("standard"), tdengine.getList("tags", String.class));
        List<String> aliases = tdengine.getList("aliases", String.class);
        assertTrue(aliases.contains("tdengine"));
        assertTrue(aliases.contains("taos"));
        assertEquals(List.of("jdbc:TAOS-WS://{host}:{port}/{database}"),
                JdbcDriverUtil.guessUrlPatterns("TDENGINE"));
    }

    @Test
    public void fxmlKeysExistInEveryLocale() throws Exception {
        Set<String> keys = new TreeSet<>();
        for (String fxml : TDENGINE_FXMLS) {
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

    @Test
    public void connectFxmlLoadsStrictly() throws Exception {
        this.runFx(() -> {
            for (String fxml : List.of(
                    "/fxml/connect/tdengine/shellAddTdengineConnect.fxml",
                    "/fxml/connect/tdengine/shellUpdateTdengineConnect.fxml",
                    "/tabs/tdengine/table/shellTdengineTableOptions.fxml",
                    "/tabs/tdengine/table/shellTdengineTableColumnExtra.fxml")) {
                URL url = getClass().getResource(fxml);
                assertNotNull("Missing resource: " + fxml, url);
                FXMLLoader loader = new FXMLLoader(url);
                loader.setResources(I18nResourceBundle.INSTANCE);
                Object root = loader.load();
                assertNotNull(root);
                assertNotNull(loader.getController());
            }
        });
        assertTrue(ShellAddTdengineConnectController.class.getAnnotation(StageAttribute.class).value()
                .endsWith("fxml/connect/tdengine/shellAddTdengineConnect.fxml"));
        assertTrue(ShellUpdateTdengineConnectController.class.getAnnotation(StageAttribute.class).value()
                .endsWith("fxml/connect/tdengine/shellUpdateTdengineConnect.fxml"));
    }

    @Test
    public void columnInitializerRegistered() throws Exception {
        String app = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/EasyShellApp.java"));
        assertTrue(app.contains("DBColumnFieldManager.registerInitializer(DBDialect.TDENGINE, ShellTdengineColumnUtil::init)"));
        ShellTdengineColumnUtil.init();
        assertFalse(DBColumnFieldManager.fieldNames(DBDialect.TDENGINE).isEmpty());
        assertTrue(DBColumnFieldManager.supportInteger(DBDialect.TDENGINE, "INT"));
        assertTrue(DBColumnFieldManager.supportString(DBDialect.TDENGINE, "VARCHAR"));
        assertFalse(DBColumnFieldManager.supportString(DBDialect.TDENGINE, "INT"));
    }

    @Test
    public void columnTypeCanonicalization() {
        ShellTdengineColumnUtil.init();
        assertEquals("INT", ShellTdengineColumnUtil.canonicalType("integer"));
        assertEquals("INT UNSIGNED", ShellTdengineColumnUtil.canonicalType("uint"));
        assertEquals("BIGINT UNSIGNED", ShellTdengineColumnUtil.canonicalType("ubigint"));
        assertEquals("BOOL", ShellTdengineColumnUtil.canonicalType("boolean"));
        assertEquals("TIMESTAMP", ShellTdengineColumnUtil.canonicalType("DATETIME"));
        assertEquals("VARCHAR", ShellTdengineColumnUtil.normalizeType("varchar(64)"));
        assertEquals(Integer.valueOf(64), ShellTdengineColumnUtil.parseSize("VARCHAR(64)"));
    }

    @Test
    public void ddlGeneratorsUseTdengineSyntax() {
        TdengineTable table = new TdengineTable("t_ddl");
        table.setDbName("demo");
        TdengineColumn ts = new TdengineColumn();
        ts.setName("ts");
        ts.setType("TIMESTAMP");
        ts.setPrimaryKey(true);
        TdengineColumn value = new TdengineColumn();
        value.setName("val");
        value.setType("INT");
        TdengineColumn tag = new TdengineColumn();
        tag.setName("grp");
        tag.setType("VARCHAR");
        tag.setSize(32);
        tag.setTag(true);
        String normal = TdengineDdlUtil.tableDefinition("t_ddl", new TdengineTable("t_ddl"),
                List.of(ts, value));
        assertEquals("CREATE TABLE `t_ddl` (`ts` TIMESTAMP, `val` INT)", normal);
        assertFalse("TDengine 首列 TIMESTAMP 隐式主键，不应生成 PRIMARY KEY 关键字", normal.contains("PRIMARY KEY"));
        TdengineTable stable = new TdengineTable("st_ddl");
        stable.setType(TdengineTable.TYPE_STABLE);
        String stableSql = TdengineDdlUtil.tableDefinition("st_ddl", stable, List.of(ts, value, tag));
        assertTrue(stableSql, stableSql.startsWith("CREATE STABLE `st_ddl`"));
        assertTrue(stableSql, stableSql.contains(" TAGS (`grp` VARCHAR(32))"));
        try {
            TdengineDdlUtil.tableDefinition("bad", new TdengineTable("bad"), List.of(ts, tag));
            throw new AssertionError("普通表带标签应被拒绝");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("tags"));
        }

        assertEquals("ALTER STABLE `demo`.`st` COMMENT 'cmt'",
                TdengineDdlUtil.commentDefinition("demo", "st", true, "cmt"));
        assertEquals("ALTER TABLE `demo`.`tb` COMMENT 'cmt'",
                TdengineDdlUtil.commentDefinition("demo", "tb", false, "cmt"));
        assertEquals("CREATE INDEX `idx` ON `demo`.`st` (`grp`)",
                TdengineDdlUtil.addIndexDefinition("demo", "st", TdengineDdlUtil.newIndex("idx", "grp")));
        assertTrue(TdengineDdlUtil.dropIndexDefinition("demo", "st", "idx").startsWith("DROP INDEX"));
        assertNotNull(TdengineTableCreateSqlGenerator.class);
        assertNotNull(TdengineTableAlertSqlGenerator.class);
    }

    @Test
    public void tableOptionsAndColumnExtraControllers() throws Exception {
        ShellTdengineColumnUtil.init();
        this.runFx(() -> {
            FXMLLoader optionsLoader = new FXMLLoader(
                    getClass().getResource("/tabs/tdengine/table/shellTdengineTableOptions.fxml"));
            optionsLoader.setResources(I18nResourceBundle.INSTANCE);
            optionsLoader.load();
            ShellTdengineTableOptionsController options = optionsLoader.getController();
            TdengineTable newTable = new TdengineTable("new_table");
            newTable.setDbName("demo");
            options.init(null, newTable, true);
            options.apply(newTable);
            assertTrue(newTable.isNormal());
            // 超级表分组新建默认选中超级表类型
            TdengineTable newStable = new TdengineTable("new_stable");
            newStable.setType(TdengineTable.TYPE_STABLE);
            options.init(null, newStable, true);
            options.apply(newStable);
            assertTrue(newStable.isStable());

            FXMLLoader extraLoader = new FXMLLoader(
                    getClass().getResource("/tabs/tdengine/table/shellTdengineTableColumnExtra.fxml"));
            extraLoader.setResources(I18nResourceBundle.INSTANCE);
            extraLoader.load();
            ShellTdengineTableColumnExtraController extra = extraLoader.getController();
            TdengineColumn source = new TdengineColumn();
            source.setName("ts");
            source.setType("TIMESTAMP");
            source.setPrimaryKey(true);
            TdengineColumn column = new TdengineColumn();
            column.copy(source);
            extra.init(column, null);
            assertFalse("初始化字段扩展属性不应把已有字段标记为已变更", column.isChanged());
            TdengineColumn tagSource = new TdengineColumn();
            tagSource.setName("grp");
            tagSource.setType("INT");
            tagSource.setTag(true);
            TdengineColumn tagColumn = new TdengineColumn();
            tagColumn.copy(tagSource);
            extra.init(tagColumn, null);
            assertTrue(tagColumn.isTag());
            assertFalse(tagColumn.isChanged());
        });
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