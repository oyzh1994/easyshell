package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.adapter.JdbcDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 兼容模式运行 SQL 文件测试。
 * <p>
 * 运行 SQL 文件与具体数据库方言关系不大：复用统一数据工作流页面，
 * 由 {@link JdbcDataAdapter} 提供作用域与文件执行处理器。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcRunSqlFileLiveTest {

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
        connect.setName("runfile-jdbc-it-" + driverId);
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
     * 执行 SQL 文件
     *
     * @param handler  处理器
     * @param content  SQL 内容
     * @param continueOnError 出错是否继续
     * @return 消息列表
     * @throws Exception 异常
     */
    private static List<String> runFile(DBDataRunFileHandler<?> handler, String content,
                                        boolean continueOnError) throws Exception {
        Path file = Files.createTempFile("jdbc-runfile-", ".sql");
        List<String> messages = new ArrayList<>();
        try {
            Files.writeString(file, content, StandardCharsets.UTF_8);
            handler.file(file.toFile());
            handler.setContinueWithErrors(continueOnError);
            handler.setMessageHandler(messages::add);
            handler.doAction();
            return messages;
        } finally {
            try {
                Files.deleteIfExists(file);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 读取指定表的全部记录
     *
     * @param client   客户端
     * @param database 库名
     * @param schema   模式名
     * @param table    表名
     * @return 记录列表
     */
    private static List<JdbcRecord> records(ShellJdbcClient client, String database,
                                            String schema, String table) {
        DBRecordSelectParam<cn.oyzh.fx.db.column.DBColumn, cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey> param =
                new DBRecordSelectParam<>(database, schema, table);
        param.columns(client.selectColumns(new DBColumnSelectParam(database, schema, table)));
        return client.selectRecords(param);
    }

    /**
     * 适配器注册与能力位。
     */
    @Test
    public void adapterRegistration() {
        ShellDataAdapter adapter = ShellDataAdapters.of(DBDialect.JDBC);
        assertNotNull("通用 JDBC 应注册数据适配器", adapter);
        assertTrue("适配器应为 JdbcDataAdapter", adapter instanceof JdbcDataAdapter);
        ShellDataCapabilities capabilities = ShellDataCapabilitiesRegistry.of(DBDialect.JDBC);
        assertNotNull("通用 JDBC 应注册数据能力", capabilities);
        assertEquals("sql", capabilities.runFileExtension());
        assertFalse("通用 JDBC 不是文件数据库", capabilities.fileDatabase());
    }

    /**
     * 运行 SQL 文件应使用运行时客户端解析到的适配器（同一实例）。
     */
    @Test
    public void adapterResolvedByClient() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        ShellJdbcClient client = new ShellJdbcClient(connect);
        assertSame(ShellDataAdapters.of(DBDialect.JDBC), ShellDataAdapters.of(client));
    }

    /**
     * MySQL：库名作用域执行 SQL 文件，遇到错误继续时后续语句仍执行。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mysqlRunSqlFile() throws Throwable {
        Assume.assumeTrue("MySQL not reachable", reachable(33306));
        String database = "easyshell_jdbc_runfile_it";
        String table = "t_run";
        try (ShellJdbcClient client = open("mysql-6-or-later", "26.10.0",
                "jdbc:mysql://127.0.0.1:33306/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8",
                "root", "mysql@2026", database)) {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
            try {
                client.executeSqlSimple(database, null,
                        "CREATE TABLE `" + table + "` (`id` INT PRIMARY KEY, `name` VARCHAR(32))");
                ShellDataAdapter adapter = ShellDataAdapters.of(client);
                assertNotNull(adapter);
                assertTrue("默认作用域应非空", adapter.defaultScope(client) != null);
                assertTrue("作用域列表应包含当前库",
                        adapter.scopes(client).contains(database));

                String sql = "INSERT INTO `" + table + "` VALUES (1, 'a');\n"
                        + "INSERT INTO `" + table + "` VALUES (1, 'dup');\n"
                        + "INSERT INTO `" + table + "` VALUES (2, 'b');\n";
                DBDataRunFileHandler<?> handler =
                        (DBDataRunFileHandler<?>) adapter.createRunFileHandler(client, database);
                List<String> messages = runFile(handler, sql, true);
                assertTrue("消息应包含结束提示: " + messages, messages.contains("Run SQL File Finished"));
                assertTrue("应上报重复主键错误: " + messages,
                        messages.stream().anyMatch(m -> m != null && m.toLowerCase()
                                .matches(".*(duplicate|exception|error).*")));

                List<JdbcRecord> records = records(client, database, null, table);
                assertEquals("错误后续语句应继续执行，最终应有 2 行", 2, records.size());
                assertEquals("b", records.get(1).getValue("name"));
            } finally {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * PostgreSQL：库+模式作用域执行 DDL/DML 文件。
     *
     * @throws Throwable 异常
     */
    @Test
    public void postgresqlRunSqlFile() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        String database = "postgres";
        String schema = "jdbc_runfile_it";
        String table = "t_run";
        String scope = database + "." + schema;
        try (ShellJdbcClient client = open("postgresql-42", "42.7.15",
                "jdbc:postgresql://127.0.0.1:15432/postgres", "postgres", "postgres@2026", database)) {
            client.executeSqlSimple(database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            client.executeSqlSimple(database, null, "CREATE SCHEMA " + schema);
            try {
                ShellDataAdapter adapter = ShellDataAdapters.of(client);
                assertNotNull(adapter);
                String defaultScope = adapter.defaultScope(client);
                assertNotNull("PostgreSQL 默认作用域应非空", defaultScope);
                assertTrue("默认作用域应为库.模式形式: " + defaultScope, defaultScope.contains("."));

                String sql = "CREATE TABLE " + schema + "." + table
                        + " (id INT PRIMARY KEY, name VARCHAR(32));\n"
                        + "INSERT INTO " + schema + "." + table + " VALUES (1, 'x');\n"
                        + "INSERT INTO " + schema + "." + table + " VALUES (2, 'y');\n"
                        + "UPDATE " + schema + "." + table + " SET name = 'yy' WHERE id = 2;\n";
                DBDataRunFileHandler<?> handler =
                        (DBDataRunFileHandler<?>) adapter.createRunFileHandler(client, scope);
                List<String> messages = runFile(handler, sql, false);
                assertTrue("消息应包含结束提示: " + messages, messages.contains("Run SQL File Finished"));
                assertFalse("执行成功不应有异常消息: " + messages,
                        messages.stream().anyMatch(m -> m != null && m.contains("Exception")));

                List<JdbcRecord> records = records(client, database, schema, table);
                assertEquals("应执行出 2 行", 2, records.size());
                assertEquals("yy", records.get(1).getValue("name"));
            } finally {
                try {
                    client.executeSqlSimple(database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
                } catch (Exception ignored) {
                }
            }
        }
    }
}
