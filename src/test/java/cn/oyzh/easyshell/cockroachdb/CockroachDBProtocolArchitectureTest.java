package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.common.db.CockroachDbSqlDialect;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlDialects;
import cn.oyzh.common.db.SqlLexicalProfile;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.db.ShellDBParamModeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.db.DBConnectionScope;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * CockroachDB 专用协议接入的静态接线与资源守卫测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBProtocolArchitectureTest {

    private static final List<String> I18N_FILES = List.of(
            "i18n_en.properties", "i18n_zh_CN.properties", "i18n_zh_TW.properties", "i18n_ja_JP.properties",
            "i18n_ko_KR.properties", "i18n_de.properties", "i18n_fr_FR.properties", "i18n_it_IT.properties");

    @Test
    public void prototypeDialectAndLexicalProfileWired() {
        assertEquals("CockroachDB", ShellPrototype.COCKROACHDB);
        DBDialect dialect = DBDialect.COCKROACHDB;
        assertTrue(dialect.supportDatabase());
        assertTrue(dialect.supportSchema());
        assertEquals(DBConnectionScope.DATABASE_SCHEMA, dialect.connectionScope());
        assertEquals(DBScopeLevel.SCHEMA, dialect.scopeLevel());
        assertEquals(SqlDatabase.COCKROACHDB, SqlDialects.parse("cockroachdb"));
        assertEquals(SqlDatabase.COCKROACHDB, SqlDialects.parse("cockroach"));
        assertEquals(SqlDatabase.COCKROACHDB, SqlDialects.parse("crdb"));
        assertTrue(SqlDialects.get(SqlDatabase.COCKROACHDB) instanceof CockroachDbSqlDialect);
        SqlLexicalProfile profile = SqlDialects.get(SqlDatabase.COCKROACHDB).getLexicalProfile();
        assertTrue("CockroachDB 支持 $$ 美元符引用", profile.isDollarQuote());
        assertTrue("CockroachDB 支持嵌套块注释", profile.isNestedBlockComment());
    }

    @Test
    public void driverEntryAndUrlInferenceWired() throws Exception {
        String drivers = readResource("driver/drivers.json");
        assertTrue(drivers.contains("\"id\": \"cockroachdb-jdbc\""));
        assertTrue(drivers.contains("\"type\": \"COCKROACHDB\""));
        assertTrue(drivers.contains("org.postgresql.Driver"));
        assertTrue(drivers.contains("jdbc:postgresql://{host}:{port}/{database}"));
        assertTrue(drivers.contains("\"defaultPort\": 26257"));
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.contains("COCKROACHDB"));
        assertEquals("COCKROACHDB", JdbcDriverUtil.inferType("cockroach-jdbc.jar", "org.postgresql.Driver"));
        assertEquals("COCKROACHDB", JdbcDriverUtil.inferType("crdb-driver.jar", "org.postgresql.Driver"));
        assertEquals("COCKROACHDB", JdbcDriverUtil.inferType("cockroachdb-driver.jar", "org.postgresql.Driver"));
    }

    @Test
    public void guideAndAboutResourcesWired() throws Exception {
        String guide = readResource("fxml/connect/shellAddConnectGuid.fxml");
        assertTrue(guide.contains("userData=\"cockroachdb\""));
        assertTrue(guide.contains("CockroachDBSVGGlyph"));
        String about = readResource("fxml/about.fxml");
        assertTrue(about.contains("CockroachDB Client"));
        assertTrue(about.contains("https://www.cockroachlabs.com/docs/"));
        String changelog = readResource("changelog.json");
        assertTrue(changelog.contains("新增CockroachDB协议支持"));
        for (String tab : List.of("tabs/cockroachdb/shellCockroachDBTab.fxml",
                "tabs/cockroachdb/home/shellCockroachDBHomeTab.fxml")) {
            assertNotNull("缺少资源 " + tab, getClass().getClassLoader().getResource(tab));
        }
        String prompt = readResource("llm/cockroachdb_tool.txt");
        assertTrue(prompt.contains("cockroachdb_list_tables"));
        assertFalse("CockroachDB 不支持触发器，提示词不应指导创建触发器", prompt.contains("触发器需先创建"));
    }

    @Test
    public void connectFormsUseCockroachDBDefaults() throws Exception {
        for (String path : List.of("fxml/connect/cockroachdb/shellAddCockroachDBConnect.fxml",
                "fxml/connect/cockroachdb/shellUpdateCockroachDBConnect.fxml")) {
            String fxml = readResource(path);
            assertTrue(path + " 端口默认值应为 26257", fxml.contains("value=\"26257\""));
            assertTrue(path + " 默认库应为 defaultdb", fxml.contains("text=\"defaultdb\""));
            assertTrue(path + " 默认用户应为 root", fxml.contains("text=\"root\""));
            assertFalse(path + " 不应残留 Kingbase 默认端口", fxml.contains("value=\"54321\""));
            assertFalse(path + " 不应残留 Kingbase 默认用户", fxml.contains("text=\"system\""));
            int passwordIndex = fxml.indexOf("fx:id=\"password\"");
            assertTrue(path + " 缺少密码输入框", passwordIndex >= 0);
            String passwordTag = fxml.substring(passwordIndex, fxml.indexOf('>', passwordIndex));
            assertFalse(path + " 密码为可选，不应设置 require", passwordTag.contains("require=\"true\""));
        }
    }

    @Test
    public void i18nKeysPresentInAllLanguages() throws Exception {
        for (String file : I18N_FILES) {
            String props = readResource(file);
            for (String key : List.of("shell.cockroachdb.column.kind",
                    "shell.cockroachdb.expression", "shell.cockroachdb.generatedStorage")) {
                assertTrue(file + " 缺少键 " + key, props.contains(key + "="));
            }
        }
    }

    @Test
    public void dataCapabilitiesAndParamModesMatchCockroachDBSupport() {
        ShellDataCapabilities capabilities = ShellDataCapabilitiesRegistry.of(DBDialect.COCKROACHDB);
        assertEquals(DBDialect.COCKROACHDB, capabilities.getDialect());
        List<ShellDataObjectType> objects = capabilities.transportObjects();
        assertTrue(objects.contains(ShellDataObjectType.TABLE));
        assertTrue(objects.contains(ShellDataObjectType.VIEW));
        assertTrue(objects.contains(ShellDataObjectType.SEQUENCE));
        assertTrue(objects.contains(ShellDataObjectType.CUSTOM_TYPE));
        assertFalse("CockroachDB 不支持触发器", objects.contains(ShellDataObjectType.TRIGGER));
        assertEquals(List.of("IN", "OUT", "INOUT"), ShellDBParamModeUtil.items(DBDialect.COCKROACHDB, true, false));
        assertEquals(List.of("IN", "OUT", "INOUT"), ShellDBParamModeUtil.items(DBDialect.COCKROACHDB, false, false));
        assertFalse(ShellDBParamModeUtil.inOutOnlyProcedure(DBDialect.COCKROACHDB, false));
        assertEquals("OUT", ShellDBParamModeUtil.normalizeProcedureMode(DBDialect.COCKROACHDB, "OUT"));
    }

    @Test
    public void triggerFeatureDisabledOnClient() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.COCKROACHDB);
        connect.setOsType(ShellPrototype.COCKROACHDB);
        connect.setHost("127.0.0.1:26257");
        connect.setUser("root");
        connect.setPassword("");
        connect.setDatabase("defaultdb");
        ShellCockroachDBClient client = new ShellCockroachDBClient(connect);
        assertFalse("CockroachDB 不支持触发器", client.isSupportTriggerFeature());
        assertTrue("CockroachDB 支持检查约束", client.isSupportFeature(DBFeature.CHECK));
        assertFalse("CockroachDB 不支持事件", client.isSupportFeature(DBFeature.EVENT));
        assertFalse("CockroachDB 不支持触发器", client.isSupportFeature(DBFeature.TRIGGER));
    }

    @Test
    public void routineAdvancedPanelsHideUnsupportedClauses() throws Exception {
        String functionFxml = stripXmlComments(readResource("tabs/cockroachdb/function/shellCockroachDBFunctionAdvanced.fxml"));
        // CockroachDB 不支持 PARALLEL SAFE/AGGREGATE/PIPELINED/DETERMINISTIC/RESULT_CACHE，界面只能保留支持的易变性与 STRICT
        assertFalse(functionFxml.contains("parallelEnable"));
        assertFalse(functionFxml.contains("PARALLEL_ENABLE"));
        assertFalse(functionFxml.contains("AGGREGATE"));
        assertFalse(functionFxml.contains("PIPELINED"));
        assertFalse(functionFxml.contains("DETERMINISTIC"));
        assertFalse(functionFxml.contains("RESULT_CACHE"));
        assertTrue(functionFxml.contains("fx:id=\"volatility\""));
        assertTrue(functionFxml.contains("fx:id=\"strict\""));
        assertTrue(functionFxml.contains("fx:id=\"securityType\""));

        String procedureFxml = stripXmlComments(readResource("tabs/cockroachdb/procedure/shellCockroachDBProcedureAdvanced.fxml"));
        assertFalse(procedureFxml.contains("parallelEnable"));
        assertFalse(procedureFxml.contains("PARALLEL_ENABLE"));
        assertTrue(procedureFxml.contains("fx:id=\"securityType\""));
    }

    private static String stripXmlComments(String fxml) {
        return fxml.replaceAll("(?s)<!--.*?-->", "");
    }

    private static String readResource(String path) throws Exception {
        try (InputStream stream = CockroachDBProtocolArchitectureTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull("缺少资源 " + path, stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
