package cn.oyzh.easyshell.llm.tool;

import cn.oyzh.fx.db.DBClient;
import org.junit.Test;

import java.lang.reflect.Proxy;

import static org.junit.Assert.assertEquals;

/**
 * 固化 9 个 JDBC LLMTools 抽象后各校验分支的返回文案，
 * 确保与改造前各库的原文案一致（大小写、分别判断/组合判断）。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class JdbcLLMToolsMessageTest {

    /**
     * 构造一个非 null 的 DBClient 代理：校验分支在调用数据库前即返回，
     * 不会真正触发代理方法。
     */
    private static DBClient newClient() {
        return (DBClient) Proxy.newProxyInstance(
                JdbcLLMToolsMessageTest.class.getClassLoader(),
                new Class<?>[]{DBClient.class},
                (proxy, method, args) -> null);
    }

    /**
     * database 型桩：默认 scopeLabel=database / display=Database / scopeRequired=true
     */
    private static class DatabaseTools extends AbstractJdbcLLMTools<DBClient> {
        DatabaseTools() {
            this.setClient(newClient());
        }

        @Override
        protected String toolText() {
            return "";
        }
    }

    /**
     * schema 型桩：display=Schema
     */
    private static class SchemaTools extends DatabaseTools {
        @Override
        protected String scopeLabel() {
            return "schema";
        }

        @Override
        protected String scopeLabelDisplay() {
            return "Schema";
        }
    }

    /**
     * file 型桩：scopeRequired=false，无作用域展示名
     */
    private static class FileTools extends DatabaseTools {
        @Override
        protected boolean scopeRequired() {
            return false;
        }
    }

    /**
     * 执行databaseValidationMessagesMatchOriginal处理
     */
    @Test
    public void databaseValidationMessagesMatchOriginal() {
        DatabaseTools tools = new DatabaseTools();
        assertEquals("Database is required.", tools.toolExecuteSql(null, "select 1"));
        assertEquals("SQL is required.", tools.toolExecuteSql("db", null));
        assertEquals("Database and SQL are required.", tools.toolExecuteSqlRaw(null, "select 1"));
        assertEquals("Database and SQL are required.", tools.toolExecuteSqlRaw("db", null));
        assertEquals("Database and table are required.", tools.toolShowCreateTable(null, "t"));
        assertEquals("Database and view are required.", tools.toolShowCreateView(null, "v"));
        assertEquals("Database and table are required.", tools.toolListIndexes(null, "t"));
        assertEquals("Database and SQL are required.", tools.toolExplainSql(null, "select 1"));
    }

    /**
     * 执行schemaValidationMessagesMatchOriginal处理
     */
    @Test
    public void schemaValidationMessagesMatchOriginal() {
        SchemaTools tools = new SchemaTools();
        assertEquals("Schema is required.", tools.toolExecuteSql(null, "select 1"));
        assertEquals("SQL is required.", tools.toolExecuteSql("s", null));
        assertEquals("Schema and SQL are required.", tools.toolExecuteSqlRaw(null, "select 1"));
        assertEquals("Schema and table are required.", tools.toolShowCreateTable(null, "t"));
        assertEquals("Schema and view are required.", tools.toolShowCreateView(null, "v"));
        assertEquals("Schema and SQL are required.", tools.toolExplainSql(null, "select 1"));
    }

    /**
     * 执行fileValidationMessagesMatchOriginal处理
     */
    @Test
    public void fileValidationMessagesMatchOriginal() {
        FileTools tools = new FileTools();
        assertEquals("Table is required.", tools.toolShowCreateTable(null, null));
        assertEquals("View is required.", tools.toolShowCreateView(null, null));
        assertEquals("Table is required.", tools.toolListIndexes(null, null));
        assertEquals("SQL is required.", tools.toolExecuteSql(null, null));
    }
}
