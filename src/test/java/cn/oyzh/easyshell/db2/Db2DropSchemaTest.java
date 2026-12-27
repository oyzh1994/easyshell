package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.sql.Statement;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 删除含对象模式的真库测试。
 *
 * <p>DB2 的 DROP SCHEMA 只支持 RESTRICT，客户端必须先清空模式内对象
 * （含 EXPLAIN 自动生成的 ADVISE_* 表），否则报 SQLCODE=-478。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class Db2DropSchemaTest {

    private static final String HOST = System.getProperty("db2.host", "127.0.0.1");
    private static final int PORT = Integer.parseInt(System.getProperty("db2.port", "15000"));
    private static final String USER = System.getProperty("db2.user", "db2inst1");
    private static final String PASSWORD = System.getProperty("db2.password", "easyshell");
    private static final String DATABASE = System.getProperty("db2.database", "TESTDB");
    private static final String SCHEMA = "QA_DROP_SCHEMA";

    private static ShellDb2Client client;

    @BeforeClass
    public static void setUp() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DB2);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        client = new ShellDb2Client(connect);
        client.start(15000);
        quietDrop();
    }

    @AfterClass
    public static void tearDown() {
        quietDrop();
        if (client != null) {
            client.close();
        }
    }

    @Test
    public void dropSchemaWithObjectsSucceeds() throws Throwable {
        sql("CREATE SCHEMA " + SCHEMA);
        // 模拟用户报错场景中的 DB2 EXPLAIN 自动表 + 普通表 + 视图 + 函数重载
        sql("CREATE TABLE " + SCHEMA + ".ADVISE_INDEX (ID INTEGER)");
        sql("CREATE TABLE " + SCHEMA + ".QA_EMP (ID INTEGER, NAME VARCHAR(20))");
        sql("CREATE VIEW " + SCHEMA + ".QA_V_EMP AS SELECT * FROM " + SCHEMA + ".QA_EMP");
        sql("CREATE FUNCTION " + SCHEMA + ".QA_FN(\"X\" INTEGER) RETURNS INTEGER "
                + "SPECIFIC QA_FN_INT LANGUAGE SQL RETURN \"X\" + 1");
        sql("CREATE FUNCTION " + SCHEMA + ".QA_FN(\"X\" VARCHAR(10)) RETURNS INTEGER "
                + "SPECIFIC QA_FN_STR LANGUAGE SQL RETURN 100");
        assertTrue("schema 应存在", client.existSchema(SCHEMA));

        boolean dropped = client.dropSchema(null, SCHEMA);
        assertTrue("含对象的 schema 应删除成功", dropped);
        assertFalse("删除后 schema 不应存在", client.existSchema(SCHEMA));
    }

    private static void sql(String sql) throws Exception {
        try (Statement statement = client.connection(null, null).createStatement()) {
            statement.execute(sql);
        }
    }

    private static void quietDrop() {
        try {
            if (client.existSchema(SCHEMA)) {
                client.dropSchema(null, SCHEMA);
            }
        } catch (Exception ignored) {
        }
    }
}
