package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTypeDefinition;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import cn.oyzh.fx.db.param.DBTypeSelectParam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 用户自定义类型重命名失败回归测试。
 *
 * <p>对应用户报告：重命名类型 {@code PHONE_LIS1T_clone_...} 失败——
 * {@code Create new type ... failed; The specified schema name "EASYSHELL_SRC" either does not exist
 * or you do not have permission to use it.}。</p>
 *
 * <p>根因：{@code ShellTypeTarget.renameType} 用 {@code DBScopeLevel.database(scope)} 反推库名，
 * 而 SQLServer 的 {@code scope} 是模式名（如 {@code EASYSHELL_SRC}），不能当库名；库名为空导致
 * DDL 连接落到默认库 master，在 master 下找不到该 schema。</p>
 *
 * <p>修复：由类型目标直接提供 {@code typeDbName()}（模式树节点的真实库名），
 * 模式仍从方言作用域层级解析。</p>
 *
 * <p>反向验证：把匿名 target 的 {@code typeDbName()} 改为返回 {@code null} 后，
 * {@link #renameTypeCreatesTypeInCurrentDatabase()} 无法在新库找到类型，精确失败。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerTypeRenameScopeIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_TYPE_RENAME_SCOPE";
    private static final String OLD_TYPE = "PHONE_LIST";
    private static final String NEW_TYPE = "PHONE_LIST_RENAMED";

    /** 不指定 database 的连接：模拟用户连到服务器默认库后浏览其他库的场景。 */
    private static ShellSqlServerClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA ' + '" + wrap(SCHEMA) + "')");
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                for (String type : new String[]{OLD_TYPE, NEW_TYPE}) {
                    client.executeSqlSimple(DATABASE, null,
                            "IF TYPE_ID('" + qualified(type) + "') IS NOT NULL DROP TYPE " + qualified(type));
                }
                client.executeSqlSimple(DATABASE, null,
                        "IF SCHEMA_ID('" + SCHEMA + "') IS NOT NULL EXEC('DROP SCHEMA ' + '" + wrap(SCHEMA) + "')");
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 重命名类型必须在目标库的目标 schema 下完成：旧类型消失、新类型存在且定义可读。
     */
    @Test
    public void renameTypeCreatesTypeInCurrentDatabase() {
        ShellTypeTarget target = newTypeTarget();
        target.renameType(OLD_TYPE, NEW_TYPE, SqlServerTypeDefinition.OBJECT_TYPE_ALIAS);

        assertNull("旧类型应已删除", findType(OLD_TYPE));
        DBType renamed = findType(NEW_TYPE);
        assertNotNull("新类型应在目标库中存在: " + NEW_TYPE, renamed);
        assertEquals(DATABASE, renamed.getDbName());
        assertEquals(SCHEMA, renamed.getSchema());
        String definition = client.showCreateType(renamed);
        assertNotNull("新类型定义不应为空", definition);
        assertTrue("定义应指向新类型名: " + definition, definition.contains(NEW_TYPE));
    }

    /**
     * 类型目标构造的对象必须携带真实库名与模式名，不能把模式当库或让库名留空。
     */
    @Test
    public void targetProvidesFullScope() {
        ShellTypeTarget target = newTypeTarget();
        assertEquals(DATABASE, target.typeDbName());
        assertEquals(SCHEMA, target.typeScope());
        DBType type = target.newType();
        assertEquals(DATABASE, type.getDbName());
        assertEquals(SCHEMA, type.getSchema());
    }

    // ===== 辅助方法 =====

    private static ShellTypeTarget newTypeTarget() {
        return new ShellTypeTarget() {
            @Override
            public DBDialect getDialect() {
                return DBDialect.SQLSERVER;
            }

            @Override
            public DBClient client() {
                return client;
            }

            @Override
            public String connectName() {
                return "sqlserver-test";
            }

            @Override
            public String typeScope() {
                return SCHEMA;
            }

            @Override
            public String typeDbName() {
                return DATABASE;
            }

            @Override
            public List<? extends DBType> selectTypes() {
                return client.selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA));
            }

            @Override
            public String showCreateType(String typeName) {
                return client.showCreateType(client.type(DATABASE, SCHEMA, typeName));
            }

            @Override
            public void executeTypeSql(List<String> sqlList) {
                client.executeTypeSql(DATABASE, SCHEMA, sqlList);
            }

            @Override
            public boolean existType(String typeName) {
                return client.existType(client.type(DATABASE, SCHEMA, typeName));
            }

            @Override
            public void dropType(String typeName, String objectType) {
                DBType type = client.type(DATABASE, SCHEMA, typeName);
                type.setObjectType(objectType);
                client.dropType(type);
            }

            @Override
            public DBType newType() {
                return client.type(DATABASE, SCHEMA, OLD_TYPE);
            }

            @Override
            public void reloadTypes() {
            }
        };
    }

    private static DBType findType(String name) {
        List<SqlServerTypeDefinition> types = client.selectTypes(
                new DBTypeSelectParam(DATABASE, SCHEMA, name));
        if (types == null || types.isEmpty()) {
            return null;
        }
        return types.stream()
                .filter(item -> name.equals(item.getName()))
                .findFirst()
                .orElse(null);
    }

    private static void prepareFixture() throws Exception {
        for (String type : new String[]{OLD_TYPE, NEW_TYPE}) {
            client.executeSqlSimple(DATABASE, null,
                    "IF TYPE_ID('" + qualified(type) + "') IS NOT NULL DROP TYPE " + qualified(type));
        }
        client.executeSqlSimple(DATABASE, null,
                "CREATE TYPE " + qualified(OLD_TYPE) + " FROM NVARCHAR(50) NOT NULL");
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key, System.getenv(env));
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /** 不设置 database，模拟默认库连接。 */
    private static ShellSqlServerClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        ShellSqlServerClient c = new ShellSqlServerClient(connect);
        c.start(10000);
        Assume.assumeTrue("client not connected", c.isConnected());
        return c;
    }

    private static String qualified(String name) {
        return wrap(SCHEMA) + "." + wrap(name);
    }

    private static String wrap(String name) {
        return "[" + name + "]";
    }
}
