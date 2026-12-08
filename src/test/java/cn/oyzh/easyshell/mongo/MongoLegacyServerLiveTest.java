package cn.oyzh.easyshell.mongo;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.index.MongoIndex;
import cn.oyzh.easyshell.mongo.record.MongoRecordPrimaryKey;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import org.bson.Document;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 老服务端（MongoDB 2.6~3.4）的真机回归。
 *
 * <p>驱动的服务端下限被抬过：4.7.2 的下限是 MongoDB <b>2.6</b>（wire 2），而 4.8.0 起抬到
 * <b>3.6</b>（wire 6），4.11.5/5.16.0 分别在 3.6/4.2。所以「4.11.5 能不能替代 4.7.2」这件事
 * 必须拿真正的 3.0/3.2/3.4 服务端来验，3.6 不算老。</p>
 *
 * <p>这里只断言 2.6 就有的能力（库/集合/文档/索引/collStats），避免把「服务端没有该特性」
 * 误判成驱动不兼容。老服务端一般没开认证，所以用 {@code -Dmongo.authDatabase=} 置空跳过凭据。</p>
 *
 * <p>运行示例：
 * {@code mvn -o -Dtest=MongoLegacyServerLiveTest -Dmongo.port=27080 -Dmongo.authDatabase= test}</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class MongoLegacyServerLiveTest {

    private static final String HOST = property("mongo.host", "MONGO_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("mongo.port", "MONGO_PORT", "27080"));

    private static final String USER = property("mongo.user", "MONGO_USER", "");

    private static final String PASSWORD = property("mongo.password", "MONGO_PASSWORD", "");

    private static final String AUTH_DB = property("mongo.authDatabase", "MONGO_AUTH_DB", "");

    /**
     * 测试库，测完即删。
     */
    private static final String DB = "easyshell_mongo_legacy_server";

    private static ShellMongoClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("MongoDB endpoint is not reachable: " + HOST + ":" + PORT,
                isReachable(HOST, PORT));
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MONGO);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        // 老服务端多数组网不启用认证：authDatabase 为空时客户端不会下发凭据
        connect.setMongoAuthDatabase(AUTH_DB);
        connect.setConnectTimeOut(5);
        client = new ShellMongoClient(connect);
        client.start(5000);
        assertTrue("老服务端连接失败", client.isConnected());
        if (client.existDatabase(DB)) {
            client.dropDatabase(DB);
        }
        client.createDatabase(DB);
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            try {
                if (client.existDatabase(DB)) {
                    client.dropDatabase(DB);
                }
            } finally {
                client.close();
            }
        }
    }

    /**
     * 握手与版本信息：能连上就说明驱动的 wire 下限没拦住这个服务端。
     */
    @Test
    public void reportsServerVersion() {
        String version = client.serverVersion();
        assertNotNull("读不到服务端版本", version);
        assertFalse(version.isBlank());
        assertTrue("ping 失败", client.ping(DB));
    }

    /**
     * 库级能力。
     */
    @Test
    public void managesDatabases() {
        assertTrue(client.existDatabase(DB));
        assertTrue(client.listDatabaseNames().contains(DB));
        String tempDb = DB + "_temp";
        if (client.existDatabase(tempDb)) {
            client.dropDatabase(tempDb);
        }
        client.createDatabase(tempDb);
        assertTrue(client.existDatabase(tempDb));
        assertTrue(client.dropDatabase(tempDb));
        assertFalse(client.existDatabase(tempDb));
    }

    /**
     * 集合与文档：建、读写、计数、统计、重命名、清空、删除。
     *
     * @throws Exception 异常
     */
    @Test
    public void managesCollectionsAndDocuments() throws Exception {
        String collectionName = "legacy_doc";
        if (client.existCollection(DB, collectionName)) {
            client.dropCollection(DB, collectionName);
        }
        client.createCollection(DB, collectionName);
        assertTrue(client.existCollection(DB, collectionName));
        assertTrue(client.listCollectionNames(DB).contains(collectionName));

        insertDocuments(collectionName, List.of(
                new Document("name", "a").append("n", 1),
                new Document("name", "b").append("n", 2)));

        assertEquals(2, client.collectionCount(DB, collectionName));
        assertEquals(2, client.selectCollectionRecordCount(selectParam(collectionName)));

        Document stats = client.collectionStats(DB, collectionName);
        assertNotNull(stats);
        assertEquals(collectionName, stats.get("ns").toString().split("\\.")[1]);

        String renamed = "legacy_doc_renamed";
        if (client.existCollection(DB, renamed)) {
            client.dropCollection(DB, renamed);
        }
        client.renameCollection(DB, collectionName, renamed);
        assertTrue(client.existCollection(DB, renamed));
        assertEquals(2, client.collectionCount(DB, renamed));

        assertEquals(2, client.clearCollection(DB, renamed));
        assertEquals(0, client.collectionCount(DB, renamed));
        client.dropCollection(DB, renamed);
        assertFalse(client.existCollection(DB, renamed));
    }

    /**
     * 索引：建、列举、删。
     */
    @Test
    public void managesIndexes() {
        String collectionName = "legacy_index";
        if (client.existCollection(DB, collectionName)) {
            client.dropCollection(DB, collectionName);
        }
        client.createCollection(DB, collectionName);
        insertDocuments(collectionName, List.of(new Document("name", "a")));

        MongoIndex index = new MongoIndex();
        index.setName("idx_legacy_name");
        index.setKeys(new Document("name", 1));
        index.setUnique(true);
        client.createIndex(DB, collectionName, index);

        List<MongoIndex> indexes = client.listCollectionIndexes(DB, collectionName);
        MongoIndex created = indexes.stream()
                .filter(item -> "idx_legacy_name".equals(item.getName()))
                .findFirst().orElse(null);
        assertNotNull("索引未创建成功", created);
        assertTrue(created.isUnique());

        client.dropIndex(DB, collectionName, "idx_legacy_name");
        assertFalse(client.listCollectionIndexes(DB, collectionName).stream()
                .anyMatch(item -> "idx_legacy_name".equals(item.getName())));
        client.dropCollection(DB, collectionName);
    }

    /**
     * 构造记录查询参数（只用到计数，不需要列信息）
     *
     * @param collectionName 集合名
     * @return 参数
     */
    private static DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> selectParam(String collectionName) {
        DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param = new DBRecordSelectParam<>(DB, null);
        param.setDbName(DB);
        param.setCollectionName(collectionName);
        param.setStart(0L);
        param.setLimit(100L);
        return param;
    }

    /**
     * 写入走 runCommand，避开原生集合对象（老的驱动缺新版便捷方法）。
     *
     * @param collectionName 集合名
     * @param documents      文档
     * @return 结果
     */
    private static Document insertDocuments(String collectionName, List<Document> documents) {
        return client.runCommand(DB, new Document("insert", collectionName).append("documents", documents));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 800);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        value = System.getenv(env);
        return value == null ? defaultValue : value;
    }
}
