package cn.oyzh.easyshell.llm.tool;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.Tool;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 当前作用域记录与暴露测试。
 * <p>
 * 覆盖连接管理器的最近一次作用域记录、DBClient 按方言暴露当前库/模式/作用域，
 * 以及 LLM 工具省略作用域时回退当前作用域并对外暴露当前作用域工具。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class CurrentScopeExposureTest {

    /**
     * 最小连接管理器桩
     */
    private static class TestConnManager extends DBConnManager {
        @Override
        public Connection initConnection(String name, String user, String password) {
            return null;
        }

        @Override
        public String getConnectionString() {
            return "jdbc:test";
        }
    }

    /**
     * 构造连接代理
     */
    private static Connection connection(String catalog, String schema, boolean closed) {
        return (Connection) Proxy.newProxyInstance(
                CurrentScopeExposureTest.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isClosed" -> closed;
                    case "getCatalog" -> catalog;
                    case "getSchema" -> schema;
                    default -> null;
                });
    }

    /**
     * 构造 DBClient 代理：方言与连接管理器由入参决定，默认方法按接口默认实现分派
     */
    private static DBClient newClient(DBDialect dialect, DBConnManager manager) {
        return (DBClient) Proxy.newProxyInstance(
                CurrentScopeExposureTest.class.getClassLoader(),
                new Class<?>[]{DBClient.class},
                (proxy, method, args) -> {
                    if ("getDialect".equals(method.getName())) {
                        return dialect;
                    }
                    if ("getConnManager".equals(method.getName())) {
                        return manager;
                    }
                    if (method.isDefault()) {
                        return InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    return null;
                });
    }

    /**
     * 记录当前作用域，省略作用域时回退当前作用域的 LLM 工具桩
     */
    private static class StubTools extends AbstractJdbcLLMTools<DBClient> {
        private Scope captured;

        StubTools(DBClient client) {
            this.setClient(client);
        }

        @Override
        protected String toolText() {
            return "";
        }

        @Override
        protected DBQueryResults<?> execSqlInScope(Scope scope, String sql) {
            this.captured = scope;
            return null;
        }

        String scopeInfoText() {
            return this.scopeInfo();
        }

        String currentScopeText() {
            return this.toolCurrentScope();
        }

        String promptText() {
            return this.connectionScopePrompt();
        }

        Scope scopeOf(String raw) {
            return this.scope(raw);
        }

        Scope capturedScope() {
            return this.captured;
        }
    }

    /**
     * 连接管理器记录最近一次作用域，空白值不覆盖，清空后回退配置默认库
     */
    @Test
    public void connManagerTracksLastUsedScope() {
        TestConnManager manager = new TestConnManager();
        DBConnConfig config = new DBConnConfig();
        config.setDatabase("cfgdb");
        manager.setConfig(config);

        assertNull(manager.recordedDatabase());
        assertEquals("cfgdb", manager.currentDatabase());
        assertNull(manager.currentSchema());
        assertEquals("cfgdb", manager.currentScope());

        manager.recordScope(" shop ", " sales ");
        assertEquals("shop", manager.recordedDatabase());
        assertEquals("sales", manager.recordedSchema());
        assertEquals("shop", manager.currentDatabase());
        assertEquals("sales", manager.currentSchema());
        assertEquals("shop.sales", manager.currentScope());

        manager.recordScope("", "   ");
        assertEquals("shop", manager.currentDatabase());
        assertEquals("sales", manager.currentSchema());

        manager.clearCurrentScope();
        assertNull(manager.recordedDatabase());
        assertEquals("cfgdb", manager.currentDatabase());
        assertNull(manager.currentSchema());
    }

    /**
     * 未记录时从已建立连接读取实际 catalog/schema，记录值优先
     */
    @Test
    public void connManagerFallsBackToLiveConnection() {
        TestConnManager manager = new TestConnManager();
        manager.setServerConnection(connection("live_db", "live_schema", false));
        assertEquals("live_db", manager.currentDatabase());
        assertEquals("live_schema", manager.currentSchema());
        assertEquals("live_db.live_schema", manager.currentScope());

        manager.recordScope("used_db", "used_schema");
        assertEquals("used_db", manager.currentDatabase());
        assertEquals("used_schema", manager.currentSchema());

        TestConnManager closed = new TestConnManager();
        closed.setServerConnection(connection("live_db", "live_schema", true));
        assertNull(closed.currentDatabase());
        assertNull(closed.currentSchema());
    }

    /**
     * DBClient 按方言层级暴露当前库/模式/作用域
     */
    @Test
    public void dbClientExposesScopeByDialect() {
        TestConnManager manager = new TestConnManager();
        manager.recordScope("shop", "sales");

        DBClient mysql = newClient(DBDialect.MYSQL, manager);
        assertEquals("shop", mysql.currentDatabase());
        assertNull(mysql.currentSchema());
        assertEquals("shop", mysql.currentScope());

        DBClient oracle = newClient(DBDialect.ORACLE, manager);
        assertNull(oracle.currentDatabase());
        assertEquals("sales", oracle.currentSchema());
        assertEquals("sales", oracle.currentScope());

        DBClient postgresql = newClient(DBDialect.POSTGRESQL, manager);
        assertEquals("shop", postgresql.currentDatabase());
        assertEquals("sales", postgresql.currentSchema());
        assertEquals("shop.sales", postgresql.currentScope());
    }

    /**
     * LLM 工具按方言暴露当前作用域，并支持省略作用域参数回退当前作用域
     */
    @Test
    public void toolExposesCurrentScopeAndFallsBack() {
        TestConnManager manager = new TestConnManager();
        manager.recordScope("shop", "sales");

        StubTools mysql = new StubTools(newClient(DBDialect.MYSQL, manager));
        assertEquals("database: shop\nscope: shop", mysql.scopeInfoText());
        assertEquals("database: shop\nscope: shop", mysql.currentScopeText());
        assertTrue(mysql.promptText().contains("Current connection scope:"));
        assertEquals("shop", mysql.scopeOf(null).database());

        StubTools oracle = new StubTools(newClient(DBDialect.ORACLE, manager)) {
            @Override
            protected Scope scope(String raw) {
                String value = trimToNull(raw);
                if (value == null) {
                    value = this.currentSchema();
                }
                return new Scope(null, value, value);
            }

            @Override
            protected String scopeLabel() {
                return "schema";
            }

            @Override
            protected String scopeLabelDisplay() {
                return "Schema";
            }
        };
        assertEquals("schema: sales\nscope: sales", oracle.scopeInfoText());
        assertEquals("sales", oracle.scopeOf(null).schema());

        // 省略作用域时回退记录的当前库
        StubTools execute = new StubTools(newClient(DBDialect.MYSQL, manager));
        assertEquals("No execution result.", execute.toolExecuteSql(null, "select 1"));
        assertNotNull(execute.capturedScope());
        assertEquals("shop", execute.capturedScope().database());
    }

    /**
     * 无任何可用作用域时必填校验保持原文案
     */
    @Test
    public void missingScopeValidationUnchanged() {
        TestConnManager manager = new TestConnManager();
        StubTools mysql = new StubTools(newClient(DBDialect.MYSQL, manager));
        assertEquals("database: (none)\nscope: (none)", mysql.scopeInfoText());
        assertEquals("Database is required.", mysql.toolExecuteSql(null, "select 1"));
        assertNull(mysql.capturedScope());

        StubTools schema = new StubTools(newClient(DBDialect.ORACLE, manager)) {
            @Override
            protected Scope scope(String raw) {
                String value = trimToNull(raw);
                if (value == null) {
                    value = this.currentSchema();
                }
                return new Scope(null, value, value);
            }

            @Override
            protected String scopeLabel() {
                return "schema";
            }

            @Override
            protected String scopeLabelDisplay() {
                return "Schema";
            }
        };
        assertEquals("schema: (none)\nscope: (none)", schema.scopeInfoText());
        assertEquals("Schema is required.", schema.toolExecuteSql(null, "select 1"));
    }

    /**
     * 全部数据库 LLM 工具均声明 <prefix>_get_current_scope 工具
     */
    @Test
    public void allDialectToolsExposeCurrentScopeTool() throws Exception {
        String[][] cases = {
                {"cn.oyzh.easyshell.mysql.ShellMysqlLLMTools", "mysql"},
                {"cn.oyzh.easyshell.mariadb.ShellMariadbLLMTools", "mariadb"},
                {"cn.oyzh.easyshell.postgresql.ShellPostgresqlLLMTools", "postgresql"},
                {"cn.oyzh.easyshell.oracle.ShellOracleLLMTools", "oracle"},
                {"cn.oyzh.easyshell.sqlserver.ShellSqlServerLLMTools", "sqlserver"},
                {"cn.oyzh.easyshell.db2.ShellDb2LLMTools", "db2"},
                {"cn.oyzh.easyshell.dameng.ShellDamengLLMTools", "dameng"},
                {"cn.oyzh.easyshell.sqlite.ShellSqliteLLMTools", "sqlite"},
                {"cn.oyzh.easyshell.h2.ShellH2LLMTools", "h2"},
{"cn.oyzh.easyshell.hsqldb.ShellHsqldbLLMTools", "hsqldb"},
                {"cn.oyzh.easyshell.access.ShellAccessLLMTools", "access"},
                {"cn.oyzh.easyshell.jdbc.ShellJdbcLLMTools", "jdbc"}
        };
        for (String[] item : cases) {
            Class<?> clazz = Class.forName(item[0]);
            String expected = item[1] + "_get_current_scope";
            boolean found = false;
            for (Method method : clazz.getDeclaredMethods()) {
                Tool tool = method.getAnnotation(Tool.class);
                if (tool != null && expected.equals(tool.name())) {
                    found = true;
                    break;
                }
            }
            assertTrue(item[0] + " 缺少工具 " + expected, found);
            Object tools = clazz.getDeclaredConstructor().newInstance();
            Object result = clazz.getMethod("getCurrentScope").invoke(tools);
            assertEquals("未绑定客户端应返回不可用提示", "Database client is unavailable.", result);
        }
    }
}
