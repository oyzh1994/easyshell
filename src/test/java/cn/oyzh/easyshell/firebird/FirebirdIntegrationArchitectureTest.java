package cn.oyzh.easyshell.firebird;

import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.firebird.object.FirebirdTrigger;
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
        String tabPane = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/tabs/ShellTabPane.java"), StandardCharsets.UTF_8);
        assertTrue(tabPane.contains("connect.isFirebirdType()"));
        assertTrue(tabPane.contains("tab = ShellFirebirdTab.of(connect);"));
        String treeItem = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/trees/connect/ShellConnectTreeItem.java"), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        assertTrue(treeItem.contains("ShellViewFactory.updateFirebirdConnect(this.value);"));
        assertTrue(treeItem.contains("FXMenuItem transportData = MenuItemHelper.transportData(() -> {"));
        assertTrue(treeItem.contains("                ShellFirebirdViewFactory.transportData(this.value, null);\n            });\n            items.add(transportData);"));
        assertFalse(treeItem.contains("} else if (this.isFirebirdType()) {\n            ShellFirebirdViewFactory.transportData(this.value, null);"));
        String dbTreeItem = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java"), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        assertTrue(dbTreeItem.contains("case FIREBIRD -> {\n                FirebirdForeignKey item = (FirebirdForeignKey) foreignKey;"));
        assertTrue(dbTreeItem.contains("item.setDbClient((ShellFirebirdClient) this.client());"));
        assertTrue(dbTreeItem.contains("} else if (param instanceof FirebirdRoutineParam p) {\n            p.setDbClient((ShellFirebirdClient) this.client());"));
        assertEquals(ShellPrototype.FIREBIRD, ShellDataAdapters.prototypeOf(DBDialect.FIREBIRD));
        String terminal = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/db/terminal/ShellDBTerminalCompleteHandler.java"), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        assertTrue(terminal.contains("case \"firebird\" -> {\n                ShellFirebirdClient c = (ShellFirebirdClient) client;"));
        assertTrue(terminal.contains("case \"firebird\" -> combine(\n                    names(ShellFirebirdQueryUtil.getSchemas(connectId)"));
        String connectTextField = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/fx/connect/ShellConnectTextField.java"), StandardCharsets.UTF_8);
        assertTrue(connectTextField.contains("ShellPrototype.FIREBIRD.equalsIgnoreCase(this.filterMode)"));
        assertTrue(connectTextField.contains("store.loadFirebirdType()"));
        String osTypeCombo = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/fx/ShellOsTypeComboBox.java"), StandardCharsets.UTF_8);
        assertTrue(osTypeCombo.contains("else if (StringUtil.equalsIgnoreCase(type, ShellPrototype.FIREBIRD))"));
        String triggerHelper = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/db/trigger/ShellTriggerHelper.java"), StandardCharsets.UTF_8);
        assertTrue(triggerHelper.contains("case FIREBIRD -> extractFirebirdTriggerDefinition(text);"));
        assertEquals("BEGIN\n    SUSPEND;\nEND", ShellFirebirdHelper.routineBody("BEGIN\n    SUSPEND;\nEND;\n"));
        assertEquals(List.of("IN", "OUT"), ShellDBParamModeUtil.items(DBDialect.FIREBIRD, false, false));
        assertEquals(List.of("IN"), ShellDBParamModeUtil.items(DBDialect.FIREBIRD, true, true));
        assertEquals("OUT", ShellDBParamModeUtil.normalizeProcedureMode(DBDialect.FIREBIRD, "INOUT"));
        String firebirdRootTree = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/trees/firebird/root/ShellFirebirdRootTreeItem.java"), StandardCharsets.UTF_8);
        assertFalse("Firebird 不应提供新增模式菜单", firebirdRootTree.contains("MenuItemHelper.addSchema"));
        String firebirdSchemaTree = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/trees/firebird/schema/ShellFirebirdSchemaTreeItem.java"), StandardCharsets.UTF_8);
        assertFalse("Firebird 模式节点不应提供模式编辑/删除菜单", firebirdSchemaTree.contains("MenuItemHelper.editSchema") || firebirdSchemaTree.contains("MenuItemHelper.deleteSchema"));
        String procedureTarget = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/db/routine/ShellProcedureTarget.java"), StandardCharsets.UTF_8);
        assertTrue(procedureTarget.contains("case FIREBIRD ->"));
        assertTrue(procedureTarget.contains("SUSPEND;"));
        String functionTarget = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/db/routine/ShellFunctionTarget.java"), StandardCharsets.UTF_8);
        assertTrue(functionTarget.contains("case FIREBIRD ->"));
        FirebirdTrigger trigger = new FirebirdTrigger("TRG_OBJECT_TEST");
        trigger.setDefinition("AS BEGIN END");
        String fullDefinition = ShellTriggerHelper.fullDefinition(trigger);
        assertTrue(fullDefinition, fullDefinition.contains("POSITION 0 AS BEGIN END"));
        assertEquals("AS BEGIN END", ShellTriggerHelper.extractDefinition(trigger, fullDefinition));
        trigger.setPolicy("BEFORE INSERT");
        String createSql = ShellFirebirdHelper.triggerCreateSql(trigger, "OBJECT_TEST");
        assertTrue(createSql, createSql.contains("POSITION 0 AS BEGIN END"));
        assertFalse(createSql, createSql.contains(" AS AS "));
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