package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.db.ShellDBParamModeUtil;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Hsqldb 专用协议接入架构与资源完整性测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbIntegrationArchitectureTest {

    @Test
    public void resourcesAndWiring() throws Exception {
        assertEquals("hsqldb", ShellPrototype.HSQLDB.toLowerCase(Locale.ROOT));
        assertEquals(DBDialect.HSQLDB, DBDialect.valueOf("HSQLDB"));
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.stream().anyMatch(t -> t.equalsIgnoreCase("HSQLDB")));
        Class.forName("cn.oyzh.fx.plus.gui.svg.glyph.database.HSqlDBSVGGlyph");
        Class.forName("cn.oyzh.easyshell.hsqldb.ShellHsqldbClient");
        Class.forName("cn.oyzh.easyshell.hsqldb.ShellHsqldbLLMTools");
        Class.forName("cn.oyzh.easyshell.tabs.hsqldb.ShellHsqldbTab");

        String drivers = resource("/driver/drivers.json");
        assertTrue(drivers.contains("\"id\": \"hsqldb-jdbc\"") || drivers.contains("\"id\":\"hsqldb-jdbc\""));
        assertTrue(drivers.contains("org.hsqldb.jdbc.JDBCDriver"));

        String llmTools = resource("/llm/hsqldb_tool.txt");
        assertTrue(llmTools.contains("hsqldb_"));
        assertTrue(llmTools.contains("SQL/PSM"));
        assertFalse(llmTools.toUpperCase(Locale.ROOT).contains("CREATE ALIAS"));
        assertFalse(llmTools.toLowerCase(Locale.ROOT).contains("mvstore"));

        List<String> fxmls = List.of(
                "/fxml/connect/hsqldb/shellAddHsqldbConnect.fxml",
                "/fxml/connect/hsqldb/shellUpdateHsqldbConnect.fxml",
                "/tabs/hsqldb/shellHsqldbTab.fxml",
                "/tabs/hsqldb/home/shellHsqldbHomeTab.fxml",
                "/tabs/hsqldb/routine/shellHsqldbRoutineAdvanced.fxml",
                "/tabs/hsqldb/table/shellHsqldbTableColumnExtra.fxml",
                "/tabs/hsqldb/table/shellHsqldbTableOptions.fxml");
        for (String fxml : fxmls) {
            try (InputStream in = getClass().getResourceAsStream(fxml)) {
                assertNotNull("missing " + fxml, in);
                DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in);
            }
        }
        String guid = resource("/fxml/connect/shellAddConnectGuid.fxml");
        assertEquals(1, countOccurrences(guid, "userData=\"hsqldb\""));
        assertTrue(countOccurrences(guid, "cn.oyzh.fx.plus.gui.svg.glyph.database.HSqlDBSVGGlyph") >= 1);
        assertTrue(guid.contains("<HSqlDBSVGGlyph"));

        String guideController = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/controller/connect/ShellAddConnectGuidController.java"),
                StandardCharsets.UTF_8);
        assertTrue(guideController.contains("ShellViewFactory.addHsqldbConnect(group)"));
        String tabPane = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/ShellTabPane.java"), StandardCharsets.UTF_8);
        assertTrue(tabPane.contains("connect.isHsqldbType()"));
        assertTrue(tabPane.contains("ShellHsqldbTab.of(connect)"));

        assertEquals(ShellPrototype.HSQLDB, ShellDataAdapters.prototypeOf(DBDialect.HSQLDB));
        assertEquals(List.of("IN", "OUT", "INOUT"),
                ShellDBParamModeUtil.items(DBDialect.HSQLDB, false, false));
        assertEquals(List.of("IN"), ShellDBParamModeUtil.items(DBDialect.HSQLDB, true, true));

        String terminal = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/db/terminal/ShellDBTerminalCompleteHandler.java"),
                StandardCharsets.UTF_8);
        assertTrue(terminal.contains("case \"hsqldb\" ->"));
        String connectTextField = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/fx/connect/ShellConnectTextField.java"),
                StandardCharsets.UTF_8);
        assertTrue(connectTextField.contains("ShellPrototype.HSQLDB"));
        String addController = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/controller/connect/hsqldb/ShellAddHsqldbConnectController.java"),
                StandardCharsets.UTF_8);
        String updateController = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/controller/connect/hsqldb/ShellUpdateHsqldbConnectController.java"),
                StandardCharsets.UTF_8);
        assertTrue(addController.contains("connect.setUser(this.user.getTextTrim());"));
        assertTrue(addController.contains("connect.setPassword(this.password.getPassword());"));
        assertFalse(addController.contains("connect.setUser(null);"));
        assertFalse(addController.contains("connect.setPassword(null);"));
        assertTrue(updateController.contains("this.user.setText(this.shellConnect.getUser());"));
        assertTrue(updateController.contains("this.password.setText(this.shellConnect.getPassword());"));
        assertTrue(updateController.contains("this.shellConnect.setUser(this.user.getTextTrim());"));
        assertTrue(updateController.contains("this.shellConnect.setPassword(this.password.getPassword());"));
        assertFalse(updateController.contains("this.shellConnect.setUser(null);"));
        assertFalse(updateController.contains("this.shellConnect.setPassword(null);"));
    }

    @Test
    public void clientUsesHsqldbUrlAndHasNoH2Residue() throws Exception {
        String client = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/hsqldb/ShellHsqldbClient.java"), StandardCharsets.UTF_8);
        String conn = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/hsqldb/ShellHsqldbConnManager.java"), StandardCharsets.UTF_8);
        assertTrue(conn.contains("jdbc:hsqldb:"));
        assertFalse(conn.contains("jdbc:h2:"));
        assertFalse(client.contains(".mv.db"));
        assertFalse(client.contains("printStackTrace"));
    }

    private String resource(String path) throws Exception {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            assertNotNull("missing " + path, in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private int countOccurrences(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }
}
