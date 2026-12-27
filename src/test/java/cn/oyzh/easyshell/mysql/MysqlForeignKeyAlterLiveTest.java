package cn.oyzh.easyshell.mysql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.mysql.object.MysqlForeignKey;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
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
 * MySQL 外键策略变更的真实链路测试。
 *
 * <p>通过 {@link ShellMysqlClient#alertTable} 执行设计页生成的两条语句，
 * 证明同名外键可以先删后加，不会报 Duplicate foreign key constraint name。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class MysqlForeignKeyAlterLiveTest {

    private static final String HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "33306"));

    private static final String USER = property("mysql.user", "MYSQL_USER", "root");

    private static final String PASSWORD = property("mysql.password", "MYSQL_PASSWORD", "mysql@2026");

    private static final String DATABASE = "easyshell_mysql_fk_alter_it";

    private static ShellMysqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellMysqlColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        MysqlDatabase database = new MysqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        // 父表与子表，外键列类型必须与父表主键一致
        client.createTable(MysqlForeignKeyAlterLiveTest.table("fk_parent", true));
        client.createTable(MysqlForeignKeyAlterLiveTest.table("fk_child", false));
        // 先建一个级联外键
        MysqlForeignKey foreignKey = new MysqlForeignKey();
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
        client.alertTable(MysqlForeignKeyAlterLiveTest.alertParam(foreignKey));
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
        MysqlForeignKey current = MysqlForeignKeyAlterLiveTest.foreignKey();
        // 模拟设计页复制目录读出的外键：归属库要补写，且不能算用户变更
        MysqlForeignKey changed = new MysqlForeignKey();
        changed.copy(current);
        changed.setDbName(DATABASE);
        changed.setSchema(null);
        assertFalse(changed.isChanged());
        changed.setDeletePolicy("NO ACTION");
        assertTrue(changed.isChanged());

        client.alertTable(MysqlForeignKeyAlterLiveTest.alertParam(changed));

        MysqlForeignKey reloaded = MysqlForeignKeyAlterLiveTest.foreignKey();
        assertEquals("fk_child_parent", reloaded.getName());
        assertEquals("NO ACTION", reloaded.getDeletePolicy());
        assertEquals("CASCADE", reloaded.getUpdatePolicy());
    }

    /**
     * 查询子表外键
     *
     * @return 外键
     */
    private static MysqlForeignKey foreignKey() {
        List<MysqlForeignKey> foreignKeys = client.selectForeignKeys(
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
    private static DBTableAlertParam<MysqlTable> alertParam(MysqlForeignKey foreignKey) {
        MysqlTable table = new MysqlTable();
        table.setDbName(DATABASE);
        table.setName("fk_child");
        DBTableAlertParam<MysqlTable> param = new DBTableAlertParam<>(table);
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
    private static DBTableCreateParam<MysqlTable> table(String tableName, boolean parent) {
        MysqlTable table = new MysqlTable();
        table.setDbName(DATABASE);
        table.setName(tableName);
        List<MysqlColumn> columns = new ArrayList<>();
        MysqlColumn id = new MysqlColumn("id");
        id.setType("BIGINT");
        id.setNullable(false);
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        columns.add(id);
        if (!parent) {
            MysqlColumn parentId = new MysqlColumn("parent_id");
            parentId.setType("BIGINT");
            parentId.setNullable(true);
            columns.add(parentId);
        }
        DBTableCreateParam<MysqlTable> param = new DBTableCreateParam<>(table);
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
    private static ShellMysqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MYSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellMysqlClient shellClient = new ShellMysqlClient(connect);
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
