package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlForeignKey;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * GreatSQL 外键策略变更的真实链路测试。
 *
 * <p>通过 {@link ShellGreatsqlClient#alertTable} 执行设计页生成的两条语句，
 * 证明同名外键可以先删后加，不会报 Duplicate foreign key constraint name。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlForeignKeyAlterLiveTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));

    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");

    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");

    private static final String DATABASE = "easyshell_greatsql_fk_alter_it";

    private static ShellGreatsqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("GreatSQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellGreatsqlColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        GreatsqlDatabase database = new GreatsqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        // 父表与子表，外键列类型必须与父表主键一致
        client.createTable(GreatsqlForeignKeyAlterLiveTest.table("fk_parent", true));
        client.createTable(GreatsqlForeignKeyAlterLiveTest.table("fk_child", false));
        // 先建一个级联外键
        GreatsqlForeignKey foreignKey = new GreatsqlForeignKey();
        foreignKey.setName("fk_child_parent");
        foreignKey.setDbName(DATABASE);
        foreignKey.setTableName("fk_child");
        foreignKey.setColumns(new ArrayList<>(List.of("parent_id")));
        foreignKey.setReferencedDatabase(DATABASE);
        foreignKey.setReferencedTable("fk_parent");
        foreignKey.setReferencedColumns(new ArrayList<>(List.of("id")));
        foreignKey.setDeletePolicy("CASCADE");
        foreignKey.setUpdatePolicy("CASCADE");
        foreignKey.setCreated(true);
        client.alertTable(GreatsqlForeignKeyAlterLiveTest.alertParam(foreignKey));
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 修改外键删除策略时先删后加，不报同名约束重复
     */
    @Test
    public void changingForeignKeyPolicySucceeds() {
        GreatsqlForeignKey current = GreatsqlForeignKeyAlterLiveTest.foreignKey();
        // 模拟设计页复制目录读出的外键：归属库要补写，且不能算用户变更
        GreatsqlForeignKey changed = new GreatsqlForeignKey();
        changed.copy(current);
        changed.setDbName(DATABASE);
        changed.setSchema(null);
        assertFalse(changed.isChanged());
        changed.setDeletePolicy("NO ACTION");
        assertTrue(changed.isChanged());

        client.alertTable(GreatsqlForeignKeyAlterLiveTest.alertParam(changed));

        GreatsqlForeignKey reloaded = GreatsqlForeignKeyAlterLiveTest.foreignKey();
        assertEquals("fk_child_parent", reloaded.getName());
        assertEquals("NO ACTION", reloaded.getDeletePolicy());
        assertEquals("CASCADE", reloaded.getUpdatePolicy());
    }

    /**
     * 查询子表外键
     *
     * @return 外键
     */
    private static GreatsqlForeignKey foreignKey() {
        List<GreatsqlForeignKey> foreignKeys = client.selectForeignKeys(
                new DBForeignKeySelectParam(DATABASE, null, "fk_child"));
        assertEquals(foreignKeys.toString(), 1, foreignKeys.size());
        return foreignKeys.get(0);
    }

    /**
     * 构造修改表参数
     *
     * @param foreignKey 外键
     * @return 参数
     */
    private static DBTableAlertParam<GreatsqlTable> alertParam(GreatsqlForeignKey foreignKey) {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName(DATABASE);
        table.setName("fk_child");
        DBTableAlertParam<GreatsqlTable> param = new DBTableAlertParam<>(table);
        param.setForeignKeys(DBForeignKeys.of(List.of(foreignKey)));
        return param;
    }

    /**
     * 构造建表参数
     *
     * @param tableName 表名
     * @param parent    是否父表
     * @return 参数
     */
    private static DBTableCreateParam<GreatsqlTable> table(String tableName, boolean parent) {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName(DATABASE);
        table.setName(tableName);
        List<GreatsqlColumn> columns = new ArrayList<>();
        GreatsqlColumn id = new GreatsqlColumn("id");
        id.setType("BIGINT");
        id.setNullable(false);
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        columns.add(id);
        if (!parent) {
            GreatsqlColumn parentId = new GreatsqlColumn("parent_id");
            parentId.setType("BIGINT");
            parentId.setNullable(true);
            columns.add(parentId);
        }
        DBTableCreateParam<GreatsqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    /**
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellGreatsqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.GREATSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellGreatsqlClient shellClient = new ShellGreatsqlClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    /**
     * 测试数据库端口是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 结果
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 读取配置
     *
     * @param key          系统属性名
     * @param env          环境变量名
     * @param defaultValue 默认值
     * @return 配置值
     */
    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
