package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlIndex;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import cn.oyzh.fx.db.DBClient;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * GreatSQL 索引重命名的真实链路测试。
 *
 * <p>索引树里的索引对象只带名称与表名，库/模式字段是空的。删除索引会按对象
 * 自身的库拼 SQL，缺库时曾生成 {@code DROP INDEX `idx` ON null.`t1`} 而报语法错误。
 * 这里验证补齐作用域后能正常重命名，并验证创建失败时原索引不会被删掉。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlIndexRenameLiveTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));

    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");

    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");

    private static final String DATABASE = "easyshell_greatsql_index_rename_it";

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
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE t_user (id INT PRIMARY KEY AUTO_INCREMENT, c1 INT, c2 VARCHAR(20))");
        client.executeSqlSimple(DATABASE, null,
                "CREATE INDEX idx_old ON t_user (c1)");
        client.executeSqlSimple(DATABASE, null,
                "CREATE INDEX idx_a ON t_user (c1)");
        client.executeSqlSimple(DATABASE, null,
                "CREATE INDEX idx_b ON t_user (c2)");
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
     * 索引树里的索引对象要补齐库名，重命名才能拼出带库名的 SQL
     */
    @Test
    public void renameIndexUsesQualifiedTable() {
        GreatsqlIndex index = index("idx_old");
        // 客户端查询只回填名称与表名，库名是空的
        assertNull(index.getDbName());
        // 树节点构造时会做的事
        target().applyIndexScope(index);
        assertEquals(DATABASE, index.getDbName());
        assertNull(index.getSchema());

        target().renameIndex(index, "idx_new");

        assertNull("原索引应已删除", index("idx_old"));
        GreatsqlIndex renamed = index("idx_new");
        assertNotNull("新索引应已创建", renamed);
        assertEquals("t_user", renamed.getTableName());
        List<String> columns = renamed.getColumns().stream()
                .map(DBIndexColumn::getColumnName).toList();
        assertEquals(List.of("c1"), columns);
    }

    /**
     * 新名称已被占用时创建失败，原索引必须保留
     */
    @Test
    public void renameIndexKeepsOldIndexWhenCreateFails() {
        GreatsqlIndex index = index("idx_a");
        target().applyIndexScope(index);
        // idx_b 已存在，用同名创建必然失败
        assertThrows(Exception.class, () -> target().renameIndex(index, "idx_b"));
        assertNotNull("创建失败时原索引不能被删除", index("idx_a"));
        assertNotNull(index("idx_b"));
    }

    /**
     * 构造索引设计目标（等价于库节点）
     *
     * @return 索引设计目标
     */
    private static ShellIndexTarget target() {
        return new ShellIndexTarget() {
            @Override
            public DBDialect getDialect() {
                return DBDialect.GREATSQL;
            }

            @Override
            public DBClient client() {
                return client;
            }

            @Override
            public String connectName() {
                return "local";
            }

            @Override
            public String indexScope() {
                return DATABASE;
            }

            @Override
            public List<? extends DBIndex> selectIndexes() {
                return indexes();
            }

            @Override
            public String selectIndexDefinition(DBIndex index) {
                return client.selectIndexDefinition(client.index(DATABASE, null, index.getName()));
            }

            @Override
            public void executeIndexSql(List<String> sqlList) {
                client.executeIndexSql(DATABASE, null, sqlList);
            }

            @Override
            public boolean existIndex(String indexName) {
                return client.existIndex(client.index(DATABASE, null, indexName));
            }

            @Override
            public void dropIndex(DBIndex index) {
                client.dropIndex(index);
            }

            @Override
            public DBIndex newIndex() {
                return new GreatsqlIndex();
            }

            @Override
            public void reloadIndexes() {
            }
        };
    }

    /**
     * 查询索引列表（等价于索引树的数据来源）
     *
     * @return 索引列表
     */
    private static List<GreatsqlIndex> indexes() {
        return client.selectIndexes(client.indexesParam(DATABASE, null, "t_user"));
    }

    /**
     * 按名称查找索引
     *
     * @param name 索引名称
     * @return 索引
     */
    private static GreatsqlIndex index(String name) {
        return indexes().stream()
                .filter(item -> name.equalsIgnoreCase(item.getName()))
                .findFirst().orElse(null);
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
            socket.connect(new InetSocketAddress(host, port), 2000);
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
