package cn.oyzh.easyshell.db;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 查询补全索引生命周期守卫测试。
 * <p>
 * SQL 方式执行 DDL 不经过设计页的对象变更事件，必须显式触发当前作用域索引刷新；
 * 关闭/删除库或模式时必须同时清理共用的查询、终端、记录标签页。
 * 本测试以源码守卫方式覆盖全部方言，避免新增方言时漏掉其中一条链路。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class QueryIndexRefreshArchitectureTest {

    /**
     * 全部 JDBC 方言的查询工具类名
     */
    private static final List<String> QUERY_UTILS = List.of(
            "ShellDamengQueryUtil", "ShellDb2QueryUtil", "ShellOracleQueryUtil", "ShellPostgresqlQueryUtil",
            "ShellSqlServerQueryUtil", "ShellMysqlQueryUtil", "ShellMariadbQueryUtil",
            "ShellH2QueryUtil", "ShellSqliteQueryUtil", "ShellIrisQueryUtil");

    /**
     * 需要补关共用标签页的方言目录
     */
    private static final List<String> SCOPE_TAB_DIALECTS = List.of(
            "postgresql", "sqlserver", "db2", "oracle", "dameng", "mysql", "mariadb");

    /**
     * 读取源码
     */
    private static String source(String relativePath) throws IOException {
        Path file = Path.of("src/main/java/cn/oyzh/easyshell", relativePath);
        assertTrue(file.toString(), Files.exists(file));
        return Files.readString(file);
    }

    /**
     * 九个方言的目标都绑定了强制刷新索引操作
     */
    @Test
    public void allDialectsBindRefreshIndex() throws Exception {
        String content = source("db/query/ShellQueryTargets.java");
        for (String util : QUERY_UTILS) {
            // H2 目标以 root 为作用域变量（root.client()），其余库/模式级目标以 item 为作用域变量；
            // 两者都必须在 refreshIndex 回调里绑定对应方言工具类，不能漏掉任何一个方言。
            String receiver = "ShellH2QueryUtil".equals(util) ? "root" : "item";
            assertTrue(util + " 未绑定 refreshIndex",
                    content.contains(".refreshIndex(() -> " + util + ".refreshIndex(" + receiver + ".client()))"));
        }
    }

    /**
     * 查询页只在 DDL 执行成功后刷新索引
     */
    @Test
    public void queryPageRefreshesIndexForDdlOnly() throws Exception {
        String content = source("tabs/db/query/ShellDBQueryMainTabController.java");
        assertTrue(content.contains("ShellDdlHelper.isDdl(sql)"));
        assertTrue(content.contains("this.target.refreshIndex()"));
        assertTrue("刷新必须在 DDL 判定之后",
                content.indexOf("isDdl(sql)") < content.indexOf("this.target.refreshIndex()"));
    }

    /**
     * 分层/库级方言的 refreshIndex 必须在刷新当前作用域后失效其它作用域。
     * <p>
     * SQL DDL 可能作用于非当前库/模式，只刷当前作用域会让其它作用域的补全索引陈旧，
     * 切回该作用域时对象「不出现」。H2/SQLite 是单作用域，不需要此保护。
     * </p>
     */
    @Test
    public void refreshIndexInvalidatesOtherScopes() throws Exception {
        // 目录名与工具类名并非简单大小写转换（如 sqlserver），用显式映射避免大小写不敏感系统掩盖问题
        String[][] lanes = {
                {"dameng", "ShellDamengQueryUtil"},
                {"db2", "ShellDb2QueryUtil"},
                {"oracle", "ShellOracleQueryUtil"},
                {"postgresql", "ShellPostgresqlQueryUtil"},
                {"sqlserver", "ShellSqlServerQueryUtil"},
                {"mysql", "ShellMysqlQueryUtil"},
                {"mariadb", "ShellMariadbQueryUtil"},
                {"iris", "ShellIrisQueryUtil"},
        };
        for (String[] lane : lanes) {
            String path = "query/" + lane[0] + "/" + lane[1] + ".java";
            String content = source(path);
            int start = content.indexOf("public static void refreshIndex(");
            assertTrue(path + " 缺少 refreshIndex", start >= 0);
            int end = content.indexOf("\n    }", start);
            String body = content.substring(start, end);
            assertTrue(path + " 的 refreshIndex 未失效其它作用域，跨库/模式 DDL 后补全会读到旧数据",
                    body.contains("invalidateOtherScopes(client)"));
        }
    }

    /**
     * 关闭与删除库/模式时都清理共用标签页
     */
    @Test
    public void scopeCloseCleansSharedTabs() throws Exception {
        for (String dialect : SCOPE_TAB_DIALECTS) {
            String content = source("tabs/" + dialect + "/Shell" + capitalize(dialect) + "TabPane.java");
            assertEquals(dialect + " 关闭/删除事件清理不完整",
                    2, count(content, "ShellDBScopeTabUtil.scopeTabs(this.getTabs()"));
        }
    }

    /**
     * H2 已有按作用域清理逻辑，不能被回退
     */
    @Test
    public void h2KeepsScopeCleanup() throws Exception {
        String content = source("tabs/h2/ShellH2TabPane.java");
        assertTrue(content.contains("closeSchemaTabs(dbItem.schema())"));
    }

    /**
     * 出现次数
     */
    private static int count(String text, String token) {
        int total = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            total++;
            index += token.length();
        }
        return total;
    }

    /**
     * 方言目录转类名片段
     */
    private static String capitalize(String dialect) {
        return switch (dialect) {
            case "sqlserver" -> "SqlServer";
            case "db2" -> "Db2";
            case "mysql" -> "Mysql";
            case "mariadb" -> "Mariadb";
            default -> Character.toUpperCase(dialect.charAt(0)) + dialect.substring(1);
        };
    }
}
