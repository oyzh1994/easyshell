package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL 克隆表（含记录）遇到生成列时的真实链路测试。
 *
 * <p>`CREATE TABLE ... (LIKE ... INCLUDING ALL)` 会把生成列表达式一起复制，
 * 再用 `INSERT INTO clone SELECT * FROM source` 复制数据时，
 * PostgreSQL 报 "cannot insert a non-DEFAULT value into column"，
 * 因此数据复制必须按列清单进行并跳过生成列。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class PostgresqlCloneTableGeneratedColumnIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));

    private static final String USER = property("pg.user", "PG_USER", "postgres");

    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");

    private static final String SCHEMA = "easyshell_pg_clone_it";

    private static final String SOURCE = "t_src";

    private static final String CLONE = "t_src_clone";

    private static ShellPostgresqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        Assume.assumeFalse("PostgreSQL password was not provided", PASSWORD.isBlank());
        ShellJdbcDriverContext.initialize();
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + SOURCE + "\" ("
                + "\"id\" serial NOT NULL PRIMARY KEY,"
                + "\"price\" numeric(10,2) NOT NULL,"
                + "\"qty\" integer NOT NULL,"
                + "\"total\" numeric(14,2) GENERATED ALWAYS AS (\"price\" * \"qty\") STORED,"
                + "\"label\" varchar(32) NOT NULL,"
                + "\"label_upper\" varchar(32) GENERATED ALWAYS AS (upper(\"label\")) STORED)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + SOURCE
                + "\"(\"price\", \"qty\", \"label\") VALUES (2.50, 4, 'abc'), (10.00, 3, 'def'), (1.25, 8, 'ghi')");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
            }
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 含生成列的表带记录克隆：不能把生成列写进 INSERT，克隆表数据与生成值必须正确
     */
    @Test
    public void cloneWithRecordsSkipsGeneratedColumns() {
        List<PostgresqlColumn> sourceColumns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, SOURCE));
        assertTrue("source table must expose generated columns",
                sourceColumns.stream().anyMatch(PostgresqlColumn::isGenerated));

        client.cloneTable(new DBCloneParam(null, SCHEMA, SOURCE, CLONE, true));

        DBTableSelectParam selectParam = new DBTableSelectParam(null, SCHEMA);
        selectParam.setTableName(CLONE);
        assertNotNull(client.selectTable(selectParam));
        assertEquals("3", queryValue("SELECT COUNT(*) FROM \"" + SCHEMA + "\".\"" + CLONE + "\""));
        // 生成列在克隆表里仍是生成列，且值是算出来的
        List<PostgresqlColumn> cloneColumns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, CLONE));
        assertEquals(2, cloneColumns.stream().filter(PostgresqlColumn::isGenerated).count());
        assertEquals("10.00", queryValue("SELECT \"total\" FROM \"" + SCHEMA + "\".\"" + CLONE
                + "\" WHERE \"label\" = 'abc'"));
        assertEquals("ABC", queryValue("SELECT \"label_upper\" FROM \"" + SCHEMA + "\".\"" + CLONE
                + "\" WHERE \"label\" = 'abc'"));
        // 克隆表仍可正常写入，生成列继续按表达式计算
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + CLONE
                + "\"(\"price\", \"qty\", \"label\") VALUES (3.00, 2, 'xyz')");
        assertEquals("6.00", queryValue("SELECT \"total\" FROM \"" + SCHEMA + "\".\"" + CLONE
                + "\" WHERE \"label\" = 'xyz'"));
    }

    /**
     * 查询单值
     *
     * @param sql SQL
     * @return 值
     */
    private static String queryValue(String sql) {
        try (Statement statement = client.connection(null, null).createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue("no row returned: " + sql, resultSet.next());
            return resultSet.getString(1);
        } catch (Exception ex) {
            throw new AssertionError("query failed: " + sql, ex);
        }
    }

    /**
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient shellClient = new ShellPostgresqlClient(connect);
        shellClient.start(5000);
        return shellClient;
    }

    /**
     * 判断端点是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 结果
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 800);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 读取配置
     *
     * @param key          属性键
     * @param envKey       环境变量键
     * @param defaultValue 默认值
     * @return 处理结果
     */
    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
