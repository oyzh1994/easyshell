package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 兼容模式 LLM 工具实库测试。
 * <p>
 * 验证 MySQL（无 schema 层级）与 PostgreSQL（库+模式层级）下，模型可通过
 * {@code jdbc_get_database_info} 获取实际数据库类型，并以对应作用域执行 SQL 与读取元数据。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcLLMToolsLiveTest {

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
     * @param driverId 驱动 ID
     * @param version  驱动版本
     * @param url      JDBC URL
     * @param user     用户
     * @param password 密码
     * @param database 默认库（可空）
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open(String driverId, String version, String url,
                                        String user, String password, String database) throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("llm-jdbc-it-" + driverId);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        if (database != null) {
            connect.setDatabase(database);
        }
        ShellJdbcHelper.setUrl(connect, url);
        ShellDBProviderConfig.select(connect, driverId, version, "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
    }

    /**
     * MySQL：识别数据库类型、作用域为库名、执行与只读工具可用。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mysqlTools() throws Throwable {
        Assume.assumeTrue("MySQL not reachable", reachable(33306));
        String database = "easyshell_jdbc_llm_it";
        String table = "t_llm";
        try (ShellJdbcClient client = open("mysql-6-or-later", "26.10.0",
                "jdbc:mysql://127.0.0.1:33306/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8",
                "root", "mysql@2026", database)) {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
            try {
                client.executeSqlSimple(database, null,
                        "CREATE TABLE `" + table + "` (`id` INT PRIMARY KEY, `name` VARCHAR(32))");
                client.executeSqlSimple(database, null,
                        "INSERT INTO `" + table + "` VALUES (1, 'n1')");
                ShellJdbcLLMTools tools = new ShellJdbcLLMTools();
                tools.setClient(client);

                String info = tools.getDatabaseInfo();
                assertTrue("应报告实际数据库类型 MySQL: " + info,
                        info.toLowerCase(Locale.ROOT).contains("databasetype: mysql"));
                assertTrue("MySQL 应无 schema 层级: " + info, info.contains("supportsSchemas: false"));
                assertTrue("作用域格式应为 database: " + info, info.contains("scopeFormat: database"));

                String scopes = tools.listScopes(null, 100);
                assertTrue("作用域列表应包含库名: " + scopes, scopes.contains(database));

                String tables = tools.listTables(database, table, 50);
                assertTrue("表列表应包含表: " + tables, tables.contains(table));

                String create = tools.showCreateTable(database, table);
                assertTrue("建表语句应包含 CREATE TABLE: " + create,
                        create.toLowerCase(Locale.ROOT).contains("create table"));

                String indexes = tools.listIndexes(database, table);
                assertFalse("索引查询不应失败: " + indexes, indexes.contains("Execution failed"));

                String explain = tools.explainSql(database, "SELECT * FROM `" + table + "`");
                assertFalse("执行计划查询不应失败: " + explain, explain.contains("Execution failed"));

                String executed = tools.executeSql(database,
                        "SELECT COUNT(*) AS `c` FROM `" + table + "`");
                assertFalse("SQL 执行不应失败: " + executed, executed.contains("Execution failed"));
                assertTrue("查询结果应包含统计值: " + executed, executed.contains("1"));

                String raw = tools.executeSqlRaw(database, "SELECT `name` FROM `" + table + "`");
                assertTrue("原始结果应包含查询值: " + raw, raw.contains("n1"));

                String version = tools.getServerVersion();
                assertTrue("版本信息应包含 MySQL: " + version,
                        version.toLowerCase(Locale.ROOT).contains("mysql"));

                String message = tools.systemMessage(LLMExecutionMode.SUGGEST);
                assertTrue("系统提示应附带实际数据库类型: " + message,
                        message.contains("databaseType=MySQL"));
            } finally {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * PostgreSQL：识别数据库类型、作用域为「库.模式」、带模式执行与只读工具可用。
     *
     * @throws Throwable 异常
     */
    @Test
    public void postgresqlTools() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        String database = "postgres";
        String schema = "jdbc_llm_it";
        String table = "t_llm";
        String scope = database + "." + schema;
        try (ShellJdbcClient client = open("postgresql-42", "42.7.15",
                "jdbc:postgresql://127.0.0.1:15432/postgres", "postgres", "postgres@2026", database)) {
            client.executeSqlSimple(database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            client.executeSqlSimple(database, null, "CREATE SCHEMA " + schema);
            try {
                client.executeSqlSimple(database, schema,
                        "CREATE TABLE " + schema + "." + table + " (id INT PRIMARY KEY, name VARCHAR(32))");
                client.executeSqlSimple(database, schema,
                        "INSERT INTO " + schema + "." + table + " VALUES (1, 'pg1')");
                ShellJdbcLLMTools tools = new ShellJdbcLLMTools();
                tools.setClient(client);

                String info = tools.getDatabaseInfo();
                assertTrue("应报告实际数据库类型 PostgreSQL: " + info,
                        info.toLowerCase(Locale.ROOT).contains("databasetype: postgresql"));
                assertTrue("PostgreSQL 应存在 schema 层级: " + info, info.contains("supportsSchemas: true"));
                assertTrue("作用域格式应为 database.schema: " + info,
                        info.contains("scopeFormat: database.schema"));

                String scopes = tools.listScopes(schema, 100);
                assertTrue("作用域列表应包含 库.模式: " + scopes, scopes.contains(scope));

                String tables = tools.listTables(scope, table, 50);
                assertTrue("带模式作用域的表列表应包含表: " + tables, tables.contains(table));

                String create = tools.showCreateTable(scope, table);
                assertTrue("带模式作用域的建表语句应包含 CREATE TABLE: " + create,
                        create.toLowerCase(Locale.ROOT).contains("create table"));

                String executed = tools.executeSql(scope, "SELECT name FROM " + schema + "." + table);
                assertFalse("带模式作用域执行不应失败: " + executed, executed.contains("Execution failed"));
                assertTrue("查询结果应包含查询值: " + executed, executed.contains("pg1"));

                String raw = tools.executeSqlRaw(scope, "SELECT name FROM " + schema + "." + table);
                assertTrue("带模式作用域的原始结果应包含查询值: " + raw, raw.contains("pg1"));

                String explain = tools.explainSql(scope, "SELECT * FROM " + schema + "." + table);
                assertFalse("执行计划查询不应失败: " + explain, explain.contains("Execution failed"));
            } finally {
                try {
                    client.executeSqlSimple(database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
                } catch (Exception ignored) {
                }
            }
        }
    }
}
