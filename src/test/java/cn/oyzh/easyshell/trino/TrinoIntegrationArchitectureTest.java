package cn.oyzh.easyshell.trino;

import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlDialects;
import cn.oyzh.common.db.SqlLexicalProfile;
import cn.oyzh.common.db.TrinoSqlDialect;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Trino 专用协议接入架构守护测试。
 * <p>
 * 校验 shared 方言层（base/fx-db/fx-plus）、驱动清单、关于页、连接入口、专用包与 FXML 资源、
 * LLM 提示资源，以及 Trino 作为 catalog/schema 两级作用域的专用协议接线
 * （禁止落入通用 JDBC 兜底实现）。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoIntegrationArchitectureTest {

    private static final Path RESOURCES = Path.of("src", "main", "resources");

    private static final Path MAIN = Path.of("src", "main", "java", "cn", "oyzh", "easyshell");

    @Test
    public void sharedDialectLayer() {
        assertEquals(SqlDatabase.TRINO, SqlDatabase.valueOf("TRINO"));
        assertTrue(SqlDialects.get("trino") instanceof TrinoSqlDialect);
        assertTrue(SqlDialects.get("TRINO") instanceof TrinoSqlDialect);
        assertTrue(SqlDialects.get("presto") instanceof TrinoSqlDialect);
        assertFalse("Trino 字符串反斜杠不是转义符", SqlLexicalProfile.TRINO.isBackslashEscaped());
        assertFalse("Trino 标识符使用双引号而不是反引号", SqlLexicalProfile.TRINO.isBacktickIdentifier());
        assertFalse(SqlLexicalProfile.TRINO.isHashComment());

        assertEquals("TRINO", DBDialect.TRINO.name());
        assertTrue(DBDialect.TRINO.supportDatabase());
        assertTrue(DBDialect.TRINO.supportSchema());
        assertFalse("Trino 连接 URL 需同时携带 catalog 与 schema，不走单库连接模式", DBDialect.TRINO.connectByDatabase());
        assertEquals("\"col\"", DBUtil.wrap("col", DBDialect.TRINO));
        assertTrue(JdbcDriverUtil.guessUrlPatterns("TRINO").stream().anyMatch(p -> p.contains("jdbc:trino://")));
        assertEquals("TRINO", JdbcDriverUtil.inferType("trino-jdbc-484.jar", "io.trino.jdbc.TrinoDriver"));
        assertEquals("TRINO", JdbcDriverUtil.inferType("custom.jar", "io.trino.jdbc.TrinoDriver"));
    }

    @Test
    public void protocolEntryAndGlyph() {
        assertEquals("Trino", ShellPrototype.TRINO);
        ShellConnect connect = new ShellConnect();
        connect.setType("Trino");
        assertTrue(connect.isTrinoType());
        connect.setType("trino");
        assertTrue(connect.isTrinoType());
        connect.setType("mysql");
        assertFalse(connect.isTrinoType());
        Class<?> glyph = glyphClass();
        assertNotNull("TrinoSVGGlyph 必须存在", glyph);
        try (InputStream stream = glyph.getResourceAsStream("/fx-svg/database/trino.svg")) {
            assertNotNull("Trino SVG 图标资源必须存在", stream);
            assertTrue("Trino SVG 应为纯 path 图标", new String(stream.readAllBytes(), StandardCharsets.UTF_8).contains("<path"));
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }

    private static Class<?> glyphClass() {
        try {
            return Class.forName("cn.oyzh.fx.plus.gui.svg.glyph.database.TrinoSVGGlyph");
        } catch (ClassNotFoundException ex) {
            throw new AssertionError("缺少 TrinoSVGGlyph", ex);
        }
    }

    @Test
    public void driverManifestIsStandardNotGenericJdbc() throws Exception {
        String drivers = Files.readString(RESOURCES.resolve("driver/drivers.json"), StandardCharsets.UTF_8);
        int index = drivers.indexOf("\"id\": \"trino-jdbc\"");
        assertTrue("drivers.json 必须包含 trino-jdbc 驱动", index >= 0);
        String block = drivers.substring(index, Math.min(drivers.length(), index + 900));
        assertTrue(block, block.contains("\"type\": \"TRINO\""));
        assertTrue("Trino 驱动必须声明为 standard 专用协议", block.contains("\"standard\""));
        assertFalse("Trino 驱动不得残留 compat 通用 JDBC 标记", block.contains("\"compat\""));
        assertTrue(block, block.contains("io.trino:trino-jdbc:484"));
        assertTrue(block, block.contains("io.trino.jdbc.TrinoDriver"));
        assertTrue(block, block.contains("jdbc:trino://{host}:{port}/{database}"));
        assertTrue(block, block.contains("\"defaultPort\": 8080"));
        assertTrue(block, block.contains("\"license\": \"Apache-2.0\""));

        String about = Files.readString(RESOURCES.resolve("fxml/about.fxml"), StandardCharsets.UTF_8);
        assertTrue("关于页必须包含 Trino Client 依赖", about.contains("Trino Client"));
        assertTrue("关于页必须链接 Trino 仓库", about.contains("trino.io") || about.contains("github.com/trinodb/trino"));
    }

    @Test
    public void connectEntryAndResources() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        String guideFxml = Files.readString(RESOURCES.resolve("fxml/connect/shellAddConnectGuid.fxml"), StandardCharsets.UTF_8);
        assertTrue(guideFxml.contains("TrinoSVGGlyph"));
        assertTrue(guideFxml.contains("userData=\"trino\""));
        assertTrue(guideFxml.contains("text=\"Trino\""));
        String guideController = text("controller/connect/ShellAddConnectGuidController.java");
        assertTrue(guideController.contains("ShellViewFactory.addTrinoConnect(group)"));
        String connectFxml = Files.readString(RESOURCES.resolve("fxml/connect/trino/shellAddTrinoConnect.fxml"), StandardCharsets.UTF_8);
        assertTrue("Trino 默认端口应为 8080", connectFxml.contains("value=\"8080\""));
        assertTrue("Trino 默认作用域应为 memory/default", connectFxml.contains("text=\"memory/default\""));
        assertTrue(Files.isRegularFile(RESOURCES.resolve("fxml/connect/trino/shellUpdateTrinoConnect.fxml")));
        for (String resource : List.of(
                "tabs/trino/shellTrinoTab.fxml",
                "tabs/trino/home/shellTrinoHomeTab.fxml",
                "tabs/trino/table/shellTrinoTableOptions.fxml",
                "tabs/trino/table/shellTrinoTableColumnExtra.fxml",
                "llm/trino_tool.txt")) {
            assertTrue("缺少 Trino 资源: " + resource, Files.isRegularFile(RESOURCES.resolve(resource)));
        }
    }

    @Test
    public void dedicatedProtocolWiringWithoutGenericJdbcFallback() throws Exception {
        for (String clazz : List.of(
                "trino/ShellTrinoClient.java",
                "trino/ShellTrinoConnManager.java",
                "trino/ShellTrinoHelper.java",
                "trino/ShellTrinoLLMTools.java",
                "trino/generator/TrinoDdlUtil.java",
                "trino/generator/table/TrinoTableCreateSqlGenerator.java",
                "trino/generator/table/TrinoTableAlertSqlGenerator.java",
                "trino/generator/view/TrinoViewCreateSqlGenerator.java",
                "trino/generator/view/TrinoViewAlertSqlGenerator.java",
                "query/trino/ShellTrinoQueryUtil.java",
                "query/trino/ShellTrinoQueryEditor.java",
                "query/trino/ShellTrinoQueryResult.java",
                "query/trino/ShellTrinoExecuteResult.java",
                "tabs/trino/ShellTrinoTab.java",
                "tabs/trino/ShellTrinoTabPane.java",
                "terminal/trino/ShellTrinoTerminalPane.java",
                "terminal/trino/ShellTrinoTerminalManager.java",
                "trees/trino/root/ShellTrinoRootTreeItem.java",
                "trees/trino/database/ShellTrinoDatabaseTreeItem.java",
                "trees/trino/schema/ShellTrinoSchemaTreeItem.java",
                "trees/trino/table/ShellTrinoTableTreeItem.java",
                "trees/trino/view/ShellTrinoViewTreeItem.java",
                "trees/trino/terminal/ShellTrinoTerminalTreeItem.java",
                "trees/trino/ShellTrinoTreeView.java",
                "util/trino/ShellTrinoViewFactory.java",
                "util/trino/ShellTrinoViewUtil.java",
                "db/data/adapter/TrinoDataAdapter.java",
                "data/trino/ShellTrinoDataSqlUtil.java",
                "controller/connect/trino/ShellAddTrinoConnectController.java",
                "controller/connect/trino/ShellUpdateTrinoConnectController.java")) {
            assertTrue("缺少 Trino 专用类: " + clazz, Files.isRegularFile(MAIN.resolve(clazz)));
        }
        // 客户端业务层不得引用通用 JDBC 兼容客户端，也不得使用反引号标识符
        String client = text("trino/ShellTrinoClient.java");
        assertFalse(client.contains("ShellJdbcClient"));
        assertFalse(client.contains("jdbcCompat"));
        assertFalse(client.contains("`"));
        assertTrue(client.contains("SHOW CATALOGS"));
        assertTrue(client.contains("SHOW SCHEMAS FROM"));
        assertTrue(client.contains("information_schema"));
        assertTrue(client.contains("DESCRIBE "));
        assertTrue(client.contains("SHOW CREATE TABLE"));
        assertTrue(client.contains("SHOW CREATE VIEW"));

        String root = text("trees/trino/root/ShellTrinoRootTreeItem.java");
        assertTrue(root.contains("ShellTrinoDatabaseTreeItem"));
        String database = text("trees/trino/database/ShellTrinoDatabaseTreeItem.java");
        assertTrue(database.contains("ShellTrinoSchemaTreeItem"));
        String schema = text("trees/trino/schema/ShellTrinoSchemaTreeItem.java");
        assertTrue(schema.contains("ShellDBTablesTreeItem"));
        assertTrue(schema.contains("ShellDBViewsTreeItem"));
        assertTrue(schema.contains("ShellDBQueriesTreeItem"));
        assertTrue(schema.contains("ShellTrinoTerminalTreeItem"));
        assertFalse("Trino schema 不挂载索引分组", schema.contains("ShellDBIndexesTreeItem"));

        String capabilities = text("db/data/ShellDataCapabilitiesRegistry.java");
        assertTrue(capabilities.contains("DBDialect.TRINO"));
        String adapters = text("db/data/adapter/ShellDataAdapters.java");
        assertTrue(adapters.contains("TRINO = new TrinoDataAdapter()"));
        String records = text("db/record/ShellRecordTargets.java");
        assertTrue(records.contains("case TRINO -> new TrinoRecord"));
        String queryTargets = text("db/query/ShellQueryTargets.java");
        assertTrue(queryTargets.contains("source instanceof ShellTrinoSchemaTreeItem"));
        String terminalTargets = text("db/terminal/ShellTerminalTargets.java");
        assertTrue(terminalTargets.contains("ShellTrinoTerminalPane"));
        String complete = text("db/terminal/ShellDBTerminalCompleteHandler.java");
        assertTrue(complete.contains("case \"trino\""));
        String llm = text("internal/ShellLLMTools.java");
        assertTrue(llm.contains("SchemaTrinoClient") || llm.contains("ShellTrinoClient"));
        String llmUtil = text("llm/LLMDBToolsUtil.java");
        assertTrue(llmUtil.contains("ShellTrinoExecuteResult"));
        String viewTarget = text("db/view/ShellViewTarget.java");
        assertTrue(viewTarget.contains("TrinoViewCreateSqlGenerator"));
        assertTrue(viewTarget.contains("TrinoViewAlertSqlGenerator"));
        String easyShell = text("EasyShellApp.java");
        assertTrue(easyShell.contains("ShellTrinoColumnUtil") || easyShell.contains("ShellTrinoColumnUtil::init"));
        String viewFactory = text("util/ShellViewFactory.java");
        assertTrue(viewFactory.contains("addTrinoConnect"));
        assertTrue(viewFactory.contains("updateTrinoConnect"));
        int trinoUpdateStart = viewFactory.indexOf("public static void updateTrinoConnect");
        int trinoUpdateEnd = viewFactory.indexOf("\n    }", trinoUpdateStart);
        assertTrue("Trino修改连接入口必须传递控制器读取的 shellConnect 属性",
                trinoUpdateStart >= 0 && trinoUpdateEnd > trinoUpdateStart
                        && viewFactory.substring(trinoUpdateStart, trinoUpdateEnd).contains("setProp(\"shellConnect\", connect)"));

        String llmText = Files.readString(RESOURCES.resolve("llm/trino_tool.txt"), StandardCharsets.UTF_8);
        assertTrue(llmText, llmText.contains("catalog/schema"));
        assertTrue(llmText, llmText.contains("Trino"));
        assertFalse("Trino LLM 提示不得残留 Hive 描述", llmText.contains("Hive"));
        String llmTools = text("trino/ShellTrinoLLMTools.java");
        assertFalse("Trino LLM 工具不应暴露不存在的索引工具", llmTools.contains("trino_list_indexes"));
    }

    @Test
    public void dataLayerUsesCatalogSchemaScopeWithoutHivePartitionSyntax() throws Exception {
        String adapter = text("db/data/adapter/TrinoDataAdapter.java");
        assertTrue(adapter.contains("SCOPE_SEPARATOR = \"/\""));
        assertTrue(adapter.contains("scopeName"));
        assertTrue(adapter.contains("scopeDatabase"));
        assertTrue(adapter.contains("scopeSchema"));
        String sqlUtil = text("data/trino/ShellTrinoDataSqlUtil.java");
        assertFalse("Trino 数据 SQL 工具不得残留 Hive 分区", sqlUtil.toUpperCase().contains("PARTITION"));
        assertFalse("Trino 数据 SQL 工具不得残留 Hive SET 参数", sqlUtil.contains("SET trino.exec"));
        assertFalse(sqlUtil.contains("`"));
        String dump = text("data/trino/handler/ShellTrinoDataDumpHandler.java");
        assertTrue(dump.contains("showCreateTable"));
        assertTrue(dump.contains("TrinoViewCreateSqlGenerator.createView"));
        assertFalse(dump.contains("new DBTableSelectParam(database, null)"));
        String export = text("data/trino/handler/ShellTrinoDataExportHandler.java");
        assertTrue(export.contains("schemaName"));
        String transport = text("data/trino/handler/ShellTrinoDataTransportHandler.java");
        assertTrue(transport.contains("schemaName"));
        assertFalse(transport.contains("`"));

        String formatter = text("data/trino/file/ShellTrinoDataFormatter.java");
        assertFalse("Trino 不支持 unhex，应使用标准字面量", formatter.contains("unhex"));
        String viewUtil = text("util/trino/ShellTrinoViewUtil.java");
        assertFalse("Trino 视图解析不得把反引号作为标识符", viewUtil.contains("'`'"));
    }

    private static String text(String relative) throws Exception {
        return Files.readString(MAIN.resolve(relative), StandardCharsets.UTF_8);
    }
}
