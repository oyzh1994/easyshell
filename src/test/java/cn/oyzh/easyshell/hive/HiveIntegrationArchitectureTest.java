package cn.oyzh.easyshell.hive;

import cn.oyzh.common.db.HiveSqlDialect;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlDialects;
import cn.oyzh.common.db.SqlLexicalProfile;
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
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Hive 专用协议接入架构守护测试。
 * <p>
 * 校验 shared 方言层（base/fx-db/fx-plus）、驱动清单、关于页依赖、连接入口、
 * 专用包与资源、i18n 8 语言键、LLM 提示资源与专用 UI/服务类接线，确保 Hive 作为专用协议接入
 * 而不是落入通用 JDBC 兜底实现。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveIntegrationArchitectureTest {

    private static final Path RESOURCES = Path.of("src", "main", "resources");

    @Test
    public void sharedDialectLayer() {
        assertEquals(SqlDatabase.HIVE, SqlDatabase.valueOf("HIVE"));
        assertTrue(SqlDialects.get("hive") instanceof HiveSqlDialect);
        assertTrue(SqlDialects.get("HIVE") instanceof HiveSqlDialect);
        assertTrue(SqlLexicalProfile.HIVE.isBackslashEscaped());
        assertTrue(SqlLexicalProfile.HIVE.isBacktickIdentifier());
        assertFalse(SqlLexicalProfile.HIVE.isHashComment());

        assertEquals("HIVE", DBDialect.HIVE.name());
        assertTrue(DBDialect.HIVE.supportDatabase());
        assertFalse(DBDialect.HIVE.supportSchema());
        assertTrue(DBDialect.HIVE.connectByDatabase());
        assertEquals("`col`", DBUtil.wrap("col", DBDialect.HIVE));
        assertTrue(JdbcDriverUtil.guessUrlPatterns("HIVE").stream().anyMatch(p -> p.contains("jdbc:hive2://")));
        assertEquals("HIVE", JdbcDriverUtil.inferType("hive-jdbc-4.0.1-standalone.jar", "org.apache.hive.jdbc.HiveDriver"));
        assertEquals("HIVE", JdbcDriverUtil.inferType("custom.jar", "org.apache.hive.jdbc.HiveDriver"));
    }

    @Test
    public void protocolEntryAndGlyph() {
        assertEquals("Hive", ShellPrototype.HIVE);
        ShellConnect connect = new ShellConnect();
        connect.setType("Hive");
        assertTrue(connect.isHiveType());
        connect.setType("hive");
        assertTrue(connect.isHiveType());
        connect.setType("mysql");
        assertFalse(connect.isHiveType());
        assertNotNull("HiveSVGGlyph 必须存在", glyphClass());
        try (InputStream stream = glyphClass().getResourceAsStream("/fx-svg/database/hive.svg")) {
            assertNotNull("Hive SVG 图标资源必须存在", stream);
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
    }

    private static Class<?> glyphClass() {
        try {
            return Class.forName("cn.oyzh.fx.plus.gui.svg.glyph.database.HiveSVGGlyph");
        } catch (ClassNotFoundException ex) {
            throw new AssertionError("缺少 HiveSVGGlyph", ex);
        }
    }

    @Test
    public void driverManifestAndAboutPage() throws Exception {
        String drivers = Files.readString(RESOURCES.resolve("driver/drivers.json"), StandardCharsets.UTF_8);
        int index = drivers.indexOf("\"id\": \"hive-jdbc\"");
        assertTrue("drivers.json 必须包含 hive-jdbc 驱动", index >= 0);
        String block = drivers.substring(index, Math.min(drivers.length(), index + 1400));
        assertTrue(block.contains("\"name\": \"Apache Hive\""));
        assertTrue(block.contains("\"type\": \"HIVE\""));
        assertTrue(block.contains("\"protocols\":"));
        assertTrue(block.contains("\"jdbc\""));
        assertTrue(block.contains("org.apache.hive:hive-jdbc:4.0.1@standalone"));
        assertTrue(block.contains("org.apache.hive.jdbc.HiveDriver"));
        assertTrue(block.contains("hive-jdbc-4.0.1-standalone.jar"));
        assertTrue(block.contains("jdbc:hive2://{host}:{port}/{database}"));
        assertTrue(block.contains("\"defaultPort\": 10000"));
        assertTrue(block.contains("\"license\": \"Apache-2.0\""));
        assertFalse("Hive 不得标记为 generic 协议", block.contains("\"generic\""));

        String about = Files.readString(RESOURCES.resolve("fxml/about.fxml"), StandardCharsets.UTF_8);
        assertTrue("关于页必须包含 Hive Client 依赖", about.contains("Hive Client"));
        assertTrue("关于页必须链接 Hive 仓库", about.contains("https://github.com/apache/hive"));
    }

    @Test
    public void connectEntryAndResources() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        String guideFxml = Files.readString(RESOURCES.resolve("fxml/connect/shellAddConnectGuid.fxml"), StandardCharsets.UTF_8);
        assertTrue(guideFxml.contains("HiveSVGGlyph"));
        assertTrue(guideFxml.contains("userData=\"hive\""));
        assertTrue(guideFxml.contains("Apache Hive"));
        assertTrue(Files.isRegularFile(RESOURCES.resolve("fxml/connect/hive/shellAddHiveConnect.fxml")));
        assertTrue(Files.isRegularFile(RESOURCES.resolve("fxml/connect/hive/shellUpdateHiveConnect.fxml")));
        for (String resource : List.of(
                "tabs/hive/shellHiveTab.fxml",
                "tabs/hive/home/shellHiveHomeTab.fxml",
                "tabs/hive/table/shellHiveTableOptions.fxml",
                "tabs/hive/table/shellHiveTableColumnExtra.fxml",
                "llm/hive_tool.txt")) {
            assertTrue("缺少 Hive 资源: " + resource, Files.isRegularFile(RESOURCES.resolve(resource)));
        }

        for (String className : List.of(
                "cn.oyzh.easyshell.hive.ShellHiveClient",
                "cn.oyzh.easyshell.hive.ShellHiveConnConfig",
                "cn.oyzh.easyshell.hive.ShellHiveConnManager",
                "cn.oyzh.easyshell.hive.ShellHiveHelper",
                "cn.oyzh.easyshell.hive.ShellHiveLLMTools",
                "cn.oyzh.easyshell.hive.generator.table.HiveTableCreateSqlGenerator",
                "cn.oyzh.easyshell.hive.generator.table.HiveTableAlertSqlGenerator",
                "cn.oyzh.easyshell.hive.generator.view.HiveViewCreateSqlGenerator",
                "cn.oyzh.easyshell.hive.generator.view.HiveViewAlertSqlGenerator",
                "cn.oyzh.easyshell.trees.hive.ShellHiveTreeView",
                "cn.oyzh.easyshell.trees.hive.root.ShellHiveRootTreeItem",
                "cn.oyzh.easyshell.trees.hive.database.ShellHiveDatabaseTreeItem",
                "cn.oyzh.easyshell.trees.hive.table.ShellHiveTableTreeItem",
                "cn.oyzh.easyshell.trees.hive.view.ShellHiveViewTreeItem",
                "cn.oyzh.easyshell.tabs.hive.ShellHiveTab",
                "cn.oyzh.easyshell.tabs.hive.ShellHiveTabController",
                "cn.oyzh.easyshell.tabs.hive.ShellHiveTabPane",
                "cn.oyzh.easyshell.query.hive.ShellHiveQueryEditor",
                "cn.oyzh.easyshell.query.hive.ShellHiveQueryResult",
                "cn.oyzh.easyshell.terminal.hive.ShellHiveTerminalPane",
                "cn.oyzh.easyshell.data.hive.handler.ShellHiveDataExportHandler",
                "cn.oyzh.easyshell.data.hive.handler.ShellHiveDataImportHandler",
                "cn.oyzh.easyshell.data.hive.handler.ShellHiveDataDumpHandler",
                "cn.oyzh.easyshell.data.hive.handler.ShellHiveDataRunSqlFileHandler",
                "cn.oyzh.easyshell.data.hive.handler.ShellHiveDataTransportHandler",
                "cn.oyzh.easyshell.db.data.adapter.HiveDataAdapter",
                "cn.oyzh.easyshell.controller.connect.hive.ShellAddHiveConnectController",
                "cn.oyzh.easyshell.controller.connect.hive.ShellUpdateHiveConnectController")) {
            assertNotNull("缺少 Hive 专用类: " + className, Class.forName(className));
        }
    }

    @Test
    public void i18nAndLlmResources() throws Exception {
        List<String> languages = List.of("en", "zh_CN", "zh_TW", "ja_JP", "ko_KR", "de", "fr_FR", "it_IT");
        List<String> keys = List.of("shell.hive.external", "shell.hive.storedAs", "shell.hive.location",
                "shell.hive.tblProperties", "shell.hive.columnPartition");
        for (String language : languages) {
            String content = Files.readString(RESOURCES.resolve("i18n_" + language + ".properties"), StandardCharsets.UTF_8);
            for (String key : keys) {
                assertTrue("语言包 " + language + " 缺少键: " + key,
                        content.contains(key + "="));
            }
        }
        String llmTool = Files.readString(RESOURCES.resolve("llm/hive_tool.txt"), StandardCharsets.UTF_8);
        assertFalse(llmTool.isBlank());
        for (String file : List.of("llm/internal_capabilities.txt", "llm/internal_protocols.txt", "llm/internal_tool.txt")) {
            String content = Files.readString(RESOURCES.resolve(file), StandardCharsets.UTF_8);
            assertTrue(file + " 应包含 Hive", content.toLowerCase(Locale.ROOT).contains("hive"));
        }
    }

    @Test
    public void hiveSourcesHaveNoLegacyTemplateResidue() throws Exception {
        List<Path> roots = List.of(
                Path.of("src/main/java/cn/oyzh/easyshell/hive"),
                Path.of("src/main/java/cn/oyzh/easyshell/trees/hive"),
                Path.of("src/main/java/cn/oyzh/easyshell/tabs/hive"),
                Path.of("src/main/java/cn/oyzh/easyshell/terminal/hive"),
                Path.of("src/main/java/cn/oyzh/easyshell/query/hive"),
                Path.of("src/main/java/cn/oyzh/easyshell/util/hive"),
                Path.of("src/main/java/cn/oyzh/easyshell/data/hive"),
                Path.of("src/main/java/cn/oyzh/easyshell/controller/connect/hive"),
                Path.of("src/main/resources/tabs/hive"));
        int checked = 0;
        for (Path root : roots) {
            try (Stream<Path> stream = Files.walk(root)) {
                for (Path file : stream.filter(Files::isRegularFile).toList()) {
                    String name = file.getFileName().toString();
                    if (!name.endsWith(".java") && !name.endsWith(".fxml")) {
                        continue;
                    }
                    checked++;
                    String content = Files.readString(file, StandardCharsets.UTF_8);
                    assertFalse(file + " 含模板残留 ClickHouse", content.toLowerCase(Locale.ROOT).contains("clickhouse"));
                    assertFalse(file + " 含模板残留 Hive/Jet", content.contains("Hive/Jet"));
                    assertFalse(file + " 的 @since 未更新", content.contains("@since 2026"));
                }
            }
        }
        assertTrue("应检查到 Hive 源码文件", checked >= 50);
    }
}
