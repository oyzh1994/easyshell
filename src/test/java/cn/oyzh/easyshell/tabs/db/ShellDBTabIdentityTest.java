package cn.oyzh.easyshell.tabs.db;

import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.fx.db.DBDialect;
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

    /**
     * 视图记录页按作用域节点查找时必须命中：视图打开事件携带的是模式/库节点，
     * 未携带视图节点本身，不能把它当成「表节点」而排除视图记录页。
     */
    @Test
    public void viewRecordTabMatchesScopeSource() {
        ShellRecordTarget target = viewTarget("conn", "DEMO", "V_EMP");
        FakeScopeTreeItem schema = new FakeScopeTreeItem("conn", "DEMO");
        assertTrue("视图记录页应命中模式节点", ShellDBTabIdentity.sameRecordSource(target, schema, "V_EMP"));
        assertTrue("视图记录页应命中视图节点",
                ShellDBTabIdentity.sameRecordSource(target, new FakeViewTreeItem("conn", "DEMO", "V_EMP"), "V_EMP"));
        assertFalse("视图记录页不能被表节点命中",
                ShellDBTabIdentity.sameRecordSource(target, new FakeTableTreeItem("conn", "DEMO", "V_EMP"), "V_EMP"));
        assertFalse("同名不同作用域不能命中",
                ShellDBTabIdentity.sameRecordSource(target, new FakeScopeTreeItem("conn", "OTHER"), "V_EMP"));
        assertFalse("名称不同不能命中", ShellDBTabIdentity.sameRecordSource(target, schema, "V_OTHER"));
    }

    /**
     * 表记录页原有判重行为不能被破坏：作用域节点与表节点命中，视图节点不命中。
     */
    @Test
    public void tableRecordTabMatchesScopeSourceButNotView() {
        ShellRecordTarget target = ShellRecordTargets.of(new FakeTableTreeItem("conn", "DEMO", "T_EMP"));
        FakeScopeTreeItem schema = new FakeScopeTreeItem("conn", "DEMO");
        assertTrue("表记录页应命中模式节点", ShellDBTabIdentity.sameRecordSource(target, schema, "T_EMP"));
        assertTrue("表记录页应命中表节点",
                ShellDBTabIdentity.sameRecordSource(target, new FakeTableTreeItem("conn", "DEMO", "T_EMP"), "T_EMP"));
        assertFalse("表记录页不能被视图节点命中",
                ShellDBTabIdentity.sameRecordSource(target, new FakeViewTreeItem("conn", "DEMO", "T_EMP"), "T_EMP"));
        assertFalse("表记录页不能被不同模式命中",
                ShellDBTabIdentity.sameRecordSource(target, new FakeScopeTreeItem("conn", "OTHER"), "T_EMP"));
    }

    private static ShellRecordTarget viewTarget(String connectName, String scopeName, String name) {
        return ShellRecordTargets.of(new FakeViewTreeItem(connectName, scopeName, name));
    }

    private static final class FakeScopeTreeItem extends ShellDBTreeItem<ShellDBViewTreeItemValue, ShellDb2Client> {
        private final String connectName;
        private final String scopeName;

        private FakeScopeTreeItem(String connectName, String scopeName) {
            super(null);
            this.connectName = connectName;
            this.scopeName = scopeName;
        }

        @Override
        public String connectName() {
            return this.connectName;
        }

        @Override
        public String scopeName() {
            return this.scopeName;
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.DB2;
        }

        @Override
        public ShellDb2Client client() {
            return null;
        }
    }

    private static final class FakeViewTreeItem
            extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, Db2View, ShellDb2Client, ShellDBViewsTreeItem<ShellDb2Client>> {
        private final String connectName;
        private final String scopeName;

        private FakeViewTreeItem(String connectName, String scopeName, String name) {
            super(null, view(name));
            this.connectName = connectName;
            this.scopeName = scopeName;
        }

        private static Db2View view(String name) {
            Db2View view = new Db2View();
            view.setName(name);
            return view;
        }

        @Override
        public String connectName() {
            return this.connectName;
        }

        @Override
        public String scopeName() {
            return this.scopeName;
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.DB2;
        }

        @Override
        public ShellDb2Client client() {
            return null;
        }

        @Override
        protected ShellInfoDefinition loadViewInfo() {
            return null;
        }
    }

    private static final class FakeTableTreeItem
            extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, Db2Table, ShellDb2Client, ShellDBTablesTreeItem<ShellDb2Client>> {
        private final String connectName;
        private final String scopeName;

        private FakeTableTreeItem(String connectName, String scopeName, String name) {
            super(null, table(name));
            this.connectName = connectName;
            this.scopeName = scopeName;
        }

        private static Db2Table table(String name) {
            Db2Table table = new Db2Table();
            table.setName(name);
            return table;
        }

        @Override
        public String connectName() {
            return this.connectName;
        }

        @Override
        public String scopeName() {
            return this.scopeName;
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.DB2;
        }

        @Override
        public ShellDb2Client client() {
            return null;
        }
    }
}
