package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcQueryPromptItem;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcQueryToken;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcQueryUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.db.table.DBTable;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 补全索引实库测试（PostgreSQL）。
 * <p>
 * 验证「库+模式」作用域下索引加载表、视图、函数、过程与模式列表，并验证补全分析器
 * 能把表、视图等对象作为候选返回；执行 SQL 后的刷新可读到新增对象。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcQueryIndexLiveTest {

    /**
     * 判断端口是否可达
     *
     * @param port 端口
     * @return 是否可达
     */
    private static boolean reachable(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 打开通用 JDBC 客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("query-index-it");
        connect.setUser("postgres");
        connect.setPassword("postgres@2026");
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellJdbcHelper.setUrl(connect, "jdbc:postgresql://127.0.0.1:15432/postgres");
        ShellDBProviderConfig.select(connect, "postgresql-42", "42.7.15", "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
    }

    /**
     * 轮询等待索引加载完成
     *
     * @param client 客户端
     * @param scope  作用域
     * @throws Exception 超时异常
     */
    private static void awaitReady(ShellJdbcClient client, String scope) throws Exception {
        long deadline = System.currentTimeMillis() + 10000;
        while (!ShellJdbcQueryUtil.isIndexReady(client, scope)) {
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("JDBC 补全索引加载超时: " + scope);
            }
            Thread.sleep(50);
        }
    }

    /**
     * 轮询等待索引中出现指定表
     *
     * @param client    客户端
     * @param scope     作用域
     * @param tableName 表名称
     * @throws Exception 超时异常
     */
    private static void awaitTable(ShellJdbcClient client, String scope, String tableName) throws Exception {
        long deadline = System.currentTimeMillis() + 10000;
        while (true) {
            boolean found = ShellJdbcQueryUtil.getTables(client.iid(), scope).stream()
                    .anyMatch(table -> tableName.equalsIgnoreCase(table.getName()));
            if (found) {
                return;
            }
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("JDBC 补全索引未读到表: " + tableName);
            }
            Thread.sleep(50);
        }
    }

    /**
     * 作用域字符串的编解码
     */
    @Test
    public void scopeNameParsing() {
        String scope = ShellJdbcQueryUtil.scopeName("demo", "public");
        assertEquals("demo.public", scope);
        assertEquals("demo", ShellJdbcQueryUtil.scopeDatabase(scope));
        assertEquals("public", ShellJdbcQueryUtil.scopeSchema(scope));

        String schemaOnly = ShellJdbcQueryUtil.scopeName(null, "public");
        assertEquals("public", ShellJdbcQueryUtil.scopeSchema(schemaOnly));
        assertNull(ShellJdbcQueryUtil.scopeDatabase(schemaOnly));

        String databaseOnly = ShellJdbcQueryUtil.scopeName("demo", null);
        assertEquals("demo", ShellJdbcQueryUtil.scopeDatabase(databaseOnly));
        assertNull(ShellJdbcQueryUtil.scopeSchema(databaseOnly));
    }

    /**
     * PostgreSQL：索引加载、表名补全与执行后刷新。
     *
     * @throws Throwable 异常
     */
    @Test
    public void postgresqlCompletionIndex() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        String table = "jdbc_idx_probe_t";
        String view = "jdbc_idx_probe_v";
        String function = "jdbc_idx_probe_fn";
        String table2 = "jdbc_idx_probe_t2";
        String scope = ShellJdbcQueryUtil.scopeName("postgres", "public");
        ShellJdbcClient client = open();
        try {
            client.executeSqlSimple("postgres", "public", "DROP VIEW IF EXISTS public." + view);
            client.executeSqlSimple("postgres", "public", "DROP TABLE IF EXISTS public." + table);
            client.executeSqlSimple("postgres", "public", "DROP FUNCTION IF EXISTS public." + function + "(integer)");
            client.executeSqlSimple("postgres", "public", "DROP TABLE IF EXISTS public." + table2);
            client.executeSqlSimple("postgres", "public",
                    "CREATE TABLE public." + table + " (id integer, name varchar(32))");
            client.executeSqlSimple("postgres", "public",
                    "CREATE VIEW public." + view + " AS SELECT id FROM public." + table);
            client.executeSqlSimple("postgres", "public",
                    "CREATE FUNCTION public." + function + "(a integer) RETURNS integer LANGUAGE sql AS $$ SELECT a + 1 $$");

            ShellJdbcQueryUtil.activateIndex(client, scope);
            awaitReady(client, scope);

            assertTrue(ShellJdbcQueryUtil.getTables(client.iid(), scope).stream()
                    .map(DBTable::getName).anyMatch(table::equalsIgnoreCase));
            assertTrue(ShellJdbcQueryUtil.getViews(client.iid(), scope).stream()
                    .anyMatch(item -> view.equalsIgnoreCase(item.getName())));
            assertTrue(ShellJdbcQueryUtil.getFunctions(client.iid(), scope).stream()
                    .anyMatch(item -> function.equalsIgnoreCase(item.getName())));
            assertTrue(ShellJdbcQueryUtil.getSchemas(client.iid()).stream()
                    .anyMatch(schema -> "public".equalsIgnoreCase(schema.getName())));

            // 模拟 SELECT * FROM jdbc_idx_pro 的补全：表对象应作为候选出现
            ShellJdbcQueryTokenAnalyzer analyzer = new ShellJdbcQueryTokenAnalyzer();
            analyzer.context(client.iid(), scope);
            String sql = "SELECT * FROM jdbc_idx_pro";
            ShellJdbcQueryToken token = analyzer.currentToken(sql, sql.length());
            List<ShellJdbcQueryPromptItem> prompts = analyzer.initPrompts(token, 0.3f);
            assertTrue("表名补全缺失", prompts.stream()
                    .anyMatch(item -> item.isTableType() && table.equalsIgnoreCase(item.getContent())));

            // 执行 DDL 后刷新索引，新表应出现在候选中
            client.executeSqlSimple("postgres", "public",
                    "CREATE TABLE public." + table2 + " (id integer)");
            ShellJdbcQueryUtil.refreshIndex(client, scope);
            awaitTable(client, scope, table2);
        } finally {
            try {
                client.executeSqlSimple("postgres", "public", "DROP VIEW IF EXISTS public." + view);
                client.executeSqlSimple("postgres", "public", "DROP TABLE IF EXISTS public." + table);
                client.executeSqlSimple("postgres", "public", "DROP FUNCTION IF EXISTS public." + function + "(integer)");
                client.executeSqlSimple("postgres", "public", "DROP TABLE IF EXISTS public." + table2);
            } catch (Exception ignored) {
            }
            ShellJdbcQueryUtil.release(client);
            client.close();
        }
    }
}
