package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTabPane;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQLite TabPane 事件归属守卫测试。
 * <p>
 * 事件总线是全局的，同一事件会广播给所有已注册的 {@link ShellSqliteTabPane} 实例，
 * 其中包含 treeView 尚未绑定的残留实例。事件处理器必须先确认事件来源节点属于本树，
 * 并用事件携带的 dbItem 打开设计页，不能以 {@code this.treeView.root()} 为入口。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellSqliteTabPaneEventGuardTest {

    /**
     * 读取 TabPane 源码
     *
     * @return 源码文本
     * @throws Exception 读取异常
     */
    private String source() throws Exception {
        return Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/tabs/sqlite/ShellSqliteTabPane.java"),
                StandardCharsets.UTF_8);
    }

    /**
     * 截取指定方法体
     *
     * @param src        源码
     * @param signature  方法签名片段
     * @return 方法体文本
     */
    private String methodBody(String src, String signature) {
        int start = src.indexOf(signature);
        assertTrue("Missing method: " + signature, start > 0);
        int end = src.indexOf("\n    }", start);
        assertTrue("Unclosed method: " + signature, end > start);
        return src.substring(start, end);
    }

    /**
     * 事件处理器必须使用 owns 守卫并传入事件的 dbItem
     */
    @Test
    public void designEventHandlersUseOwnsGuardAndEventDbItem() throws Exception {
        String src = this.source();
        assertTrue(src.contains("private boolean owns(ShellDBTreeItem<?, ?> dbItem)"));
        assertTrue(src.contains("this.treeView != null && dbItem != null && dbItem.getTreeView() == this.treeView"));

        String tableDesign = this.methodBody(src, "private void onTableDesign(");
        // 表设计已统一到 ShellDBTableDesignTab：按方言守卫 + 事件携带的 target 初始化，
        // 不再走 openTableDesign(this.treeView.root()) 旧路径。
        assertTrue(tableDesign.contains("target.getDialect() != this.getDialect()"));
        assertTrue(tableDesign.contains("ShellDBTableDesignTabUtil.find("));
        assertTrue(tableDesign.contains("tab.init((DBTable) event.data(), target)"));
        assertFalse(tableDesign.contains("this.treeView.root()"));

        String viewDesign = this.methodBody(src, "private void onViewDesign(");
        assertTrue(viewDesign.contains("!this.owns(dbItem)"));
        assertTrue(viewDesign.contains("this.openViewDesign(event.viewName(), dbItem)"));

        String functionDesign = this.methodBody(src, "private void onFunctionDesign(");
        assertTrue(functionDesign.contains("!this.owns(dbItem)"));
        assertTrue(functionDesign.contains("this.openFunctionDesign(event.functionName(), dbItem)"));

        String terminalOpen = this.methodBody(src, "private void onTerminalOpen(");
        assertTrue(terminalOpen.contains("!this.owns(dbItem)"));
        assertTrue(terminalOpen.contains("this.openTerminal(dbItem)"));
    }

    /**
     * 查询新增事件必须被订阅，且用 owns 守卫本树事件
     */
    @Test
    public void queryAddEventSubscribedWithOwnsGuard() throws Exception {
        String src = this.source();
        String queryAdd = this.methodBody(src, "private void onQueryAdd(");
        assertTrue(queryAdd.contains("ShellDBQueryAddEvent event"));
        assertTrue(queryAdd.contains("!this.owns(dbItem)"));
        assertTrue(queryAdd.contains("new ShellDBQueryMainTab()"));
        assertTrue(queryAdd.contains("ShellQueryTargets.of(dbItem)"));
    }

    /**
     * 打开方法必须提供带 dbItem 的重载，且单参数版本对 treeView 做空值防御
     */
    @Test
    public void openMethodsHaveDbItemOverloadsAndNullGuards() throws Exception {
        assertNotNull(ShellSqliteTabPane.class.getMethod(
                "openTableDesign", String.class, ShellSqliteRootTreeItem.class));
        assertNotNull(ShellSqliteTabPane.class.getMethod(
                "openViewDesign", String.class, ShellSqliteRootTreeItem.class));
        assertNotNull(ShellSqliteTabPane.class.getMethod(
                "openFunctionDesign", String.class, ShellSqliteRootTreeItem.class));
        assertNotNull(ShellSqliteTabPane.class.getMethod(
                "openTerminal", ShellSqliteRootTreeItem.class));

        String src = this.source();
        String singleArgDesign = src.substring(
                src.indexOf("public void openTableDesign(String tableName)"),
                src.indexOf("public void openTableDesign(String tableName, "));
        assertTrue(singleArgDesign.contains("if (this.treeView == null)"));

        String singleArgTerminal = src.substring(
                src.indexOf("public void openTerminal()"),
                src.indexOf("public void openTerminal(ShellSqliteRootTreeItem"));
        assertTrue(singleArgTerminal.contains("if (this.treeView == null)"));
    }

    /**
     * 方言判定不得在未绑定 client 的实例上抛空指针
     */
    @Test
    public void getDialectToleratesMissingClient() throws Exception {
        String src = this.source();
        String dialect = this.methodBody(src, "public DBDialect getDialect()");
        assertTrue(dialect.contains("client == null ? null"));
    }
}
