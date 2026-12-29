package cn.oyzh.easyshell.firebird;

import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.*;

/**
 * Firebird 接入架构与资源完整性测试。
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdIntegrationArchitectureTest {

    @Test
    public void resourcesAndWiring() throws Exception {
        assertEquals("firebird", ShellPrototype.FIREBIRD.toLowerCase(Locale.ROOT));
        assertEquals(DBDialect.FIREBIRD, DBDialect.valueOf("FIREBIRD"));
        assertTrue(ShellJdbcDriverContext.SUPPORTED_TYPES.stream().anyMatch(t -> t.equalsIgnoreCase("FIREBIRD")));
        Class.forName("cn.oyzh.fx.plus.gui.svg.glyph.database.FirebirdSVGGlyph");
        Class.forName("cn.oyzh.easyshell.firebird.ShellFirebirdClient");
        Class.forName("cn.oyzh.easyshell.firebird.ShellFirebirdLLMTools");

        String drivers = resource("/driver/drivers.json");
        assertTrue(drivers.contains("\"id\" : \"firebird-jdbc\"") || drivers.contains("\"id\":\"firebird-jdbc\"") || drivers.contains("\"id\": \"firebird-jdbc\""));
        assertTrue(drivers.contains("org.firebirdsql.jdbc.FBDriver"));
        assertTrue(drivers.contains("jaybird"));

        String llmTools = resource("/llm/firebird_tool.txt");
        assertTrue(llmTools.contains("firebird_"));
        assertFalse(llmTools.contains("explain_sql"));
        assertFalse(llmTools.toUpperCase(Locale.ROOT).contains("DAMENG"));

        List<String> fxmls = List.of(
                "/fxml/connect/firebird/shellAddFirebirdConnect.fxml",
                "/fxml/connect/firebird/shellUpdateFirebirdConnect.fxml",
                "/tabs/firebird/shellFirebirdTab.fxml",
                "/tabs/firebird/home/shellFirebirdHomeTab.fxml",
                "/tabs/firebird/function/shellFirebirdFunctionAdvanced.fxml",
                "/tabs/firebird/procedure/shellFirebirdProcedureAdvanced.fxml",
                "/tabs/firebird/view/shellFirebirdViewAdvanced.fxml",
                "/tabs/firebird/table/shellFirebirdTableColumnExtra.fxml",
                "/tabs/firebird/table/shellFirebirdTableOptions.fxml");
        for (String fxml : fxmls) {
            try (InputStream in = getClass().getResourceAsStream(fxml)) {
                assertNotNull("missing " + fxml, in);
                DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in);
            }
        }
        String guid = resource("/fxml/connect/shellAddConnectGuid.fxml");
        assertTrue(guid.contains("userData=\"firebird\""));
        assertEquals(1, countOccurrences(guid, "cn.oyzh.fx.plus.gui.svg.glyph.database.FirebirdSVGGlyph"));
        String guideController = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/controller/connect/ShellAddConnectGuidController.java"), StandardCharsets.UTF_8);
        assertTrue(guideController.contains("addFirebirdConnect(group)"));
    }

    @Test
    public void clientHasNoDamengEndpointOrDeleteSyntax() throws Exception {
        String client = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/firebird/ShellFirebirdClient.java"), StandardCharsets.UTF_8);
        String conn = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/firebird/ShellFirebirdConnManager.java"), StandardCharsets.UTF_8);
        assertFalse(client.contains("jdbc:dm://"));
        assertFalse(conn.contains("jdbc:dm://"));
        assertTrue(conn.contains("jdbc:firebirdsql://"));
        assertFalse(client.contains("DROP PROCEDURE IF EXISTS"));
        assertFalse(client.contains("DROP FUNCTION IF EXISTS"));
        assertFalse(client.contains("DROP SEQUENCE IF EXISTS"));
        String dump = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/data/firebird/handler/ShellFirebirdDataDumpHandler.java"), StandardCharsets.UTF_8);
        assertFalse(dump.contains("SET IDENTITY_INSERT"));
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