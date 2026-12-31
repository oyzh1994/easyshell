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
import cn.oyzh.easyshell.trees.tdengine.table.ShellTdengineTableTreeItem;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
        for (String fxml : List.of(
                "src/main/resources/fxml/connect/tdengine/shellAddTdengineConnect.fxml",
                "src/main/resources/fxml/connect/tdengine/shellUpdateTdengineConnect.fxml")) {
            String content = Files.readString(Path.of(fxml));
            assertFalse("连接表单不应预填默认密码: " + fxml, content.contains("text=\"taosdata\""));
        }
        String helper = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/tdengine/ShellTdengineHelper.java"));
        assertFalse(helper.contains("DEFAULT_PASSWORD"));
        assertFalse(helper.contains("taosdata"));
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
        TdengineColumn valueNoSize = new TdengineColumn("name");
        valueNoSize.setType("VARCHAR");
        TdengineColumn tagNoSize = new TdengineColumn("region");
        tagNoSize.setType("VARCHAR");
        tagNoSize.setTag(true);
        String defaultSizeSql = TdengineDdlUtil.tableDefinition("st_default", stable,
                List.of(ts, valueNoSize, tagNoSize));
        assertTrue(defaultSizeSql, defaultSizeSql.contains("`name` VARCHAR(100)"));
        assertTrue(defaultSizeSql, defaultSizeSql.contains("TAGS (`region` VARCHAR(100))"));
        try {
            TdengineDdlUtil.tableDefinition("st_no_value", stable, List.of(ts, tag));
            throw new AssertionError("超级表缺少数据列应被拒绝");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains("data column"));
        }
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
        assertEquals("CREATE TABLE `demo`.`copy` (`ts` TIMESTAMP, `val` INT)",
                TdengineDdlUtil.replaceCreateObjectName(
                        "CREATE TABLE `t_ddl` (`ts` TIMESTAMP, `val` INT);", "`demo`.`copy`"));
        assertEquals("CREATE STABLE `demo`.`st_copy` (`ts` TIMESTAMP) TAGS (`grp` VARCHAR(16))",
                TdengineDdlUtil.replaceCreateObjectName(
                        "CREATE STABLE `st_ddl` (`ts` TIMESTAMP) TAGS (`grp` VARCHAR(16))",
                        "`demo`.`st_copy`"));
        assertEquals("CREATE TABLE `ch` USING `demo`.`st_copy` (`grp`) TAGS (\"t_ddl\")",
                TdengineDdlUtil.replaceUsingStableName(
                        "CREATE TABLE `ch` USING `st` (`grp`) TAGS (\"t_ddl\")", "`demo`.`st_copy`"));
        assertEquals("CREATE TABLE `copy` (`ts` TIMESTAMP) COMMENT 't_ddl copy'",
                TdengineDdlUtil.replaceCreateObjectName(
                        "CREATE TABLE `t_ddl` (`ts` TIMESTAMP) COMMENT 't_ddl copy'", "`copy`"));
        assertNotNull(TdengineTableCreateSqlGenerator.class);
        assertNotNull(TdengineTableAlertSqlGenerator.class);
    }

    @Test
    public void tagToggleGeneratesConversionSql() {
        TdengineColumn ts = new TdengineColumn("ts");
        ts.setType("TIMESTAMP");
        ts.setPrimaryKey(true);
        TdengineTable stable = new TdengineTable("s1");
        stable.setDbName("demo");
        stable.setType(TdengineTable.TYPE_STABLE);
        TdengineColumn a = new TdengineColumn("a");
        a.setType("VARCHAR");
        a.setSize(100);
        a.setTag(false);
        TdengineColumn v = new TdengineColumn("v");
        v.setType("VARCHAR");
        v.setSize(100);
        v.setTag(false);
        TdengineColumn c = new TdengineColumn("c");
        c.setType("VARCHAR");
        c.setSize(100);
        c.setTag(true);
        a.setTag(true);
        DBTableAlertParam<TdengineTable> dataToTagParam = new DBTableAlertParam<>(stable);
        dataToTagParam.setColumns(TdengineColumn.toColumns(List.of(ts, a, v, c)));
        String dataToTagSql = new TdengineTableAlertSqlGenerator().generateSingle(dataToTagParam);
        assertTrue(dataToTagSql, dataToTagSql.contains("ALTER STABLE `demo`.`s1` DROP COLUMN `a`"));
        assertTrue(dataToTagSql, dataToTagSql.contains("ALTER STABLE `demo`.`s1` ADD TAG `a` VARCHAR(100)"));
        TdengineColumn a2 = new TdengineColumn("a");
        a2.setType("VARCHAR");
        a2.setSize(100);
        a2.setTag(false);
        TdengineColumn v2 = new TdengineColumn("v");
        v2.setType("VARCHAR");
        v2.setSize(100);
        v2.setTag(true);
        TdengineColumn c2 = new TdengineColumn("c");
        c2.setType("VARCHAR");
        c2.setSize(100);
        c2.setTag(true);
        c2.setTag(false);
        DBTableAlertParam<TdengineTable> tagToDataParam = new DBTableAlertParam<>(stable);
        tagToDataParam.setColumns(TdengineColumn.toColumns(List.of(ts, a2, v2, c2)));
        String tagToDataSql = new TdengineTableAlertSqlGenerator().generateSingle(tagToDataParam);
        assertTrue(tagToDataSql, tagToDataSql.contains("ALTER STABLE `demo`.`s1` DROP TAG `c`"));
        assertTrue(tagToDataSql, tagToDataSql.contains("ALTER STABLE `demo`.`s1` ADD COLUMN `c` VARCHAR(100)"));
        TdengineColumn v3 = new TdengineColumn("v");
        v3.setType("VARCHAR");
        v3.setSize(100);
        v3.setTag(true);
        v3.setTag(false);
        DBTableAlertParam<TdengineTable> noTagParam = new DBTableAlertParam<>(stable);
        noTagParam.setColumns(TdengineColumn.toColumns(List.of(ts, a2, v3)));
        try {
            new TdengineTableAlertSqlGenerator().generateSingle(noTagParam);
            throw new AssertionError("超级表缺少标签列应被拒绝");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("tag column"));
        }
        TdengineColumn a4 = new TdengineColumn("a");
        a4.setType("VARCHAR");
        a4.setSize(100);
        a4.setTag(false);
        a4.setTag(true);
        TdengineColumn v4 = new TdengineColumn("v");
        v4.setType("VARCHAR");
        v4.setSize(100);
        v4.setTag(true);
        DBTableAlertParam<TdengineTable> noDataParam = new DBTableAlertParam<>(stable);
        noDataParam.setColumns(TdengineColumn.toColumns(List.of(ts, a4, v4)));
        try {
            new TdengineTableAlertSqlGenerator().generateSingle(noDataParam);
            throw new AssertionError("超级表缺少数据列应被拒绝");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("data column"));
        }
    }

    @Test
    public void indexRequiresStableTagColumn() {
        TdengineColumn ts = new TdengineColumn("ts");
        ts.setType("TIMESTAMP");
        ts.setPrimaryKey(true);
        TdengineColumn a = new TdengineColumn("a");
        a.setType("INT");
        a.setTag(false);
        TdengineTable normal = new TdengineTable("t1");
        normal.setDbName("demo");
        normal.setType(TdengineTable.TYPE_NORMAL);
        TdengineIndex normalIndex = new TdengineIndex("idx_a");
        normalIndex.setCreated(true);
        normalIndex.setColumns(List.of(new DBIndexColumn("a")));
        DBTableAlertParam<TdengineTable> normalParam = new DBTableAlertParam<>(normal);
        normalParam.setColumns(TdengineColumn.toColumns(List.of(ts, a)));
        normalParam.setIndexes(new DBIndexs<>(List.of(normalIndex)));
        try {
            new TdengineTableAlertSqlGenerator().generateSingle(normalParam);
            throw new AssertionError("普通表索引应被拒绝");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("only supported by stable"));
        }
        TdengineTable stable = new TdengineTable("s1");
        stable.setDbName("demo");
        stable.setType(TdengineTable.TYPE_STABLE);
        TdengineColumn v = new TdengineColumn("v");
        v.setType("VARCHAR");
        v.setSize(100);
        v.setTag(true);
        TdengineIndex dataIndex = new TdengineIndex("idx_a");
        dataIndex.setCreated(true);
        dataIndex.setColumns(List.of(new DBIndexColumn("a")));
        DBTableAlertParam<TdengineTable> stableParam = new DBTableAlertParam<>(stable);
        stableParam.setColumns(TdengineColumn.toColumns(List.of(ts, a, v)));
        stableParam.setIndexes(new DBIndexs<>(List.of(dataIndex)));
        try {
            new TdengineTableAlertSqlGenerator().generateSingle(stableParam);
            throw new AssertionError("数据列索引应被拒绝");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("must be a tag column"));
        }
        TdengineIndex tagIndex = new TdengineIndex("idx_v");
        tagIndex.setCreated(true);
        tagIndex.setColumns(List.of(new DBIndexColumn("v")));
        DBTableAlertParam<TdengineTable> tagParam = new DBTableAlertParam<>(stable);
        tagParam.setColumns(TdengineColumn.toColumns(List.of(ts, a, v)));
        tagParam.setIndexes(new DBIndexs<>(List.of(tagIndex)));
        String tagSql = new TdengineTableAlertSqlGenerator().generateSingle(tagParam);
        assertTrue(tagSql, tagSql.contains("CREATE INDEX `idx_v` ON `demo`.`s1` (`v`)"));
        TdengineIndex existingTagIndex = new TdengineIndex("v_s1");
        existingTagIndex.setColumns(List.of(new DBIndexColumn("v")));
        DBTableAlertParam<TdengineTable> duplicateParam = new DBTableAlertParam<>(stable);
        duplicateParam.setColumns(TdengineColumn.toColumns(List.of(ts, a, v)));
        duplicateParam.setIndexes(new DBIndexs<>(List.of(existingTagIndex, tagIndex)));
        try {
            new TdengineTableAlertSqlGenerator().generateSingle(duplicateParam);
            throw new AssertionError("同一标签列重复索引应被拒绝");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("already has an index"));
        }
        DBTableCreateParam<TdengineTable> createParam = new DBTableCreateParam<>(stable);
        createParam.setColumns(TdengineColumn.toColumns(List.of(ts, a, v)));
        createParam.setIndexes(new DBIndexs<>(List.of(tagIndex)));
        try {
            new TdengineTableCreateSqlGenerator().generateSingle(createParam);
            throw new AssertionError("建表时首个标签列已有自动索引，应被拒绝");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("indexed automatically"));
        }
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
            FXCheckBox tagControl = (FXCheckBox) extraLoader.getNamespace().get("tag");
            assertNotNull("缺少标签勾选框", tagControl);
            assertFalse(tagControl.isSelected());
            tagControl.setSelected(true);
            assertTrue("勾选标签后应写回字段模型", column.isTag());
            assertTrue("勾选标签后应标记字段已变更", column.isChanged());
            tagControl.setSelected(false);
            assertFalse("取消标签后应写回字段模型", column.isTag());
            TdengineColumn tagSource = new TdengineColumn();
            tagSource.setName("grp");
            tagSource.setType("INT");
            tagSource.setTag(true);
            TdengineColumn tagColumn = new TdengineColumn();
            tagColumn.copy(tagSource);
            extra.init(tagColumn, null);
            assertTrue(tagColumn.isTag());
            assertFalse(tagColumn.isChanged());

            // 子表建表定义：USING 超级表 + TAGS 标签值，留空生成 NULL，数值标签校验格式
            TdengineColumn grpTag = new TdengineColumn("grp");
            grpTag.setType("VARCHAR");
            grpTag.setSize(16);
            grpTag.setTag(true);
            TdengineColumn siteTag = new TdengineColumn("site");
            siteTag.setType("INT");
            siteTag.setTag(true);
            TdengineTable childTable = new TdengineTable("ch_new");
            childTable.setType(TdengineTable.TYPE_CHILD);
            childTable.setStableName("st_order");
            childTable.setTagColumns(List.of(grpTag, siteTag));
            childTable.setTagValues(Map.of("grp", "g1", "site", "3"));
            String childSql = TdengineDdlUtil.createTableDefinition("ch_new", childTable, null);
            assertEquals("CREATE TABLE `ch_new` USING `st_order` (`grp`, `site`) TAGS ('g1', 3)", childSql);
            Map<String, String> nullValues = new LinkedHashMap<>();
            nullValues.put("grp", null);
            nullValues.put("site", "");
            childTable.setTagValues(nullValues);
            assertTrue(TdengineDdlUtil.createTableDefinition("ch_new", childTable, null)
                    .contains("TAGS (NULL, NULL)"));
            Map<String, String> invalidValues = new LinkedHashMap<>();
            invalidValues.put("grp", "g1");
            invalidValues.put("site", "abc");
            childTable.setTagValues(invalidValues);
            boolean invalidRejected = false;
            try {
                TdengineDdlUtil.createTableDefinition("ch_new", childTable, null);
            } catch (IllegalArgumentException ex) {
                invalidRejected = ex.getMessage().contains("numeric tag value");
            }
            assertTrue("数值标签非法值应校验拒绝", invalidRejected);
            // 非子表仍按普通表定义生成
            TdengineColumn tsForDdl = new TdengineColumn("ts");
            tsForDdl.setType("TIMESTAMP");
            TdengineTable normalForDdl = new TdengineTable("n_new");
            normalForDdl.setType(TdengineTable.TYPE_NORMAL);
            boolean singleColumnRejected = false;
            try {
                TdengineDdlUtil.createTableDefinition("n_new", normalForDdl, List.of(tsForDdl));
            } catch (IllegalArgumentException ex) {
                singleColumnRejected = ex.getMessage().contains("data column");
            }
            assertTrue("TDengine 表仅有 TIMESTAMP 列应被拒绝", singleColumnRejected);
            TdengineColumn valForDdl = new TdengineColumn("val");
            valForDdl.setType("INT");
            assertEquals("CREATE TABLE `n_new` (`ts` TIMESTAMP, `val` INT)", TdengineDdlUtil.createTableDefinition(
                    "n_new", normalForDdl, List.of(tsForDdl, valForDdl)));

            TdengineMenuTableTreeItem menuTableItem = new TdengineMenuTableTreeItem(new TdengineTable("td_menu"));
            assertTrue("TDengine 应提供重命名表入口", menuTableItem.supportsRename());
            assertFalse("TDengine 应隐藏清空表入口", menuTableItem.supportsClear());
            assertFalse("TDengine 应隐藏截断表入口", menuTableItem.supportsTruncate());
            assertTrue("TDengine 应提供克隆表入口", menuTableItem.supportsClone());
        });
    }

    private static class TdengineMenuTableTreeItem extends ShellTdengineTableTreeItem {

        TdengineMenuTableTreeItem(TdengineTable table) {
            super(table, null);
        }

        boolean supportsRename() {
            return this.renameSupported();
        }

        boolean supportsClear() {
            return this.clearSupported();
        }

        boolean supportsTruncate() {
            return this.truncateSupported();
        }

        boolean supportsClone() {
            return this.cloneSupported();
        }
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
