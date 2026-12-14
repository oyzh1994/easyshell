package cn.oyzh.easyshell.tabs.db;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 标签页业务身份判重守卫测试。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellDBTabIdentityTest {

    private static final String TAB_DIR = "src/main/java/cn/oyzh/easyshell/tabs/";

    private static final String[] PANES = {
            "mysql/ShellMysqlTabPane.java",
            "mariadb/ShellMariadbTabPane.java",
            "oracle/ShellOracleTabPane.java",
            "postgresql/ShellPostgresqlTabPane.java",
            "sqlserver/ShellSqlServerTabPane.java",
            "db2/ShellDb2TabPane.java",
            "dameng/ShellDamengTabPane.java",
            "h2/ShellH2TabPane.java",
            "sqlite/ShellSqliteTabPane.java"
    };

    @Test
    public void tabPanesDoNotCompareBusinessObjectsByIdentity() throws IOException {
        for (String pane : PANES) {
            String source = Files.readString(Path.of(TAB_DIR + pane));
            assertTrue(pane + " 未使用业务身份判重", source.contains("ShellDBTabIdentity"));
            assertFalse(pane + " 仍按 target 引用判重", source.contains("tab1.target() == target"));
            assertFalse(pane + " 仍按 dbItem 引用判重", source.contains("tab1.dbItem() == dbItem"));
            assertFalse(pane + " 仍按来源节点引用判重", source.contains("target().source() == dbItem"));
            assertFalse(pane + " 仍按 target 引用判重", source.contains("designTab.target() == target"));
            assertFalse(pane + " 仍按索引 target 引用判重", source.contains("tab1.target() == dbItem"));
        }
    }

    @Test
    public void mongoTabPaneDoesNotCompareDatabaseItemByIdentity() throws IOException {
        String source = Files.readString(Path.of(TAB_DIR + "mongo/ShellMongoTabPane.java"));
        assertTrue("Mongo 未使用业务身份判重", source.contains("sameMongoDatabase"));
        assertFalse("Mongo 仍按数据库节点引用判重", source.contains("tab1.dbItem() == dbItem"));
    }

    @Test
    public void identityHelpersRejectUnrelatedObjects() {
        assertFalse(ShellDBTabIdentity.sameScope(new Object(), new Object()));
        assertFalse(ShellDBTabIdentity.sameRecordSource(null, new Object(), "t"));
    }
}
