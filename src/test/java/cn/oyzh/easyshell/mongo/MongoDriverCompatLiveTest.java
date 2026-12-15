package cn.oyzh.easyshell.mongo;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mongo.bucket.MongoBucket;
import cn.oyzh.easyshell.mongo.bucket.MongoBucketFile;
import cn.oyzh.easyshell.mongo.collection.MongoCollectionOptions;
import cn.oyzh.easyshell.mongo.index.MongoIndex;
import cn.oyzh.easyshell.mongo.user.MongoUser;
import cn.oyzh.easyshell.mongo.user.MongoUserRole;
import cn.oyzh.easyshell.mongo.view.MongoView;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.mongo.record.MongoRecordPrimaryKey;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * MongoDB 驱动与服务端版本兼容性的真机回归。
 *
 * <p>MongoDB 的 Java 驱动有三条版本线，服务端下限分别是 2.6 / 3.6 / 4.2（见
 * {@link ShellMongoDriverCompat}）。应用侧共用同一份 {@code MongoClient} 调用，所以这里不碰
 * JavaFX 记录编辑链路，只用「同一个客户端对象」把服务端能力跑一遍，确认当前驱动版本能连当前服务端。</p>
 *
 * <p>更老的服务端（2.6~3.4）用 {@code MongoLegacyServerLiveTest} 验，代理用 {@code MongoProxyLiveTest} 验。</p>
 *
 * <p>受环境影响（连不上、缺权限）时自动跳过；要跑真机就指定
 * {@code -Dmongo.host=... -Dmongo.port=... -Dmongo.user=... -Dmongo.password=...}。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class MongoDriverCompatLiveTest {

    private static final String HOST = property("mongo.host", "MONGO_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("mongo.port", "MONGO_PORT", "27017"));

    private static final String USER = property("mongo.user", "MONGO_USER", "admin");

    private static final String PASSWORD = property("mongo.password", "MONGO_PASSWORD", "mongo@2026");

    private static final String AUTH_DB = property("mongo.authDatabase", "MONGO_AUTH_DB", "admin");

    /**
     * 测试库，测完即删。
     */
    private static final String DB = "easyshell_mongo_driver_compat";

    private static ShellMongoClient client;

    /**
     * 初始化客户端
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("MongoDB endpoint is not reachable: " + HOST + ":" + PORT,
                isReachable(HOST, PORT));
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MONGO);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setMongoAuthDatabase(AUTH_DB);
        connect.setConnectTimeOut(5);
        client = new ShellMongoClient(connect);
        client.start(5000);
        assertTrue("MongoDB 连接失败", client.isConnected());
        // 环境准备：清掉历史残留
        if (client.existDatabase(DB)) {
            client.dropDatabase(DB);
        }
        client.createDatabase(DB);
    }

    /**
     * 清理客户端与测试库
     */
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
     * 服务端版本与基础信息：连上就能读到 buildInfo/hostInfo，并支持 ping。
     */
    @Test
    public void reportsServerVersionAndInfo() {
        String version = client.serverVersion();
        assertNotNull(version);
        assertFalse(version.isBlank());
        assertEquals(version, client.selectVersion());
        Map<?, ?> hostInfo = client.selectHostInfo();
        assertNotNull(hostInfo);
        assertFalse(hostInfo.isEmpty());
        assertTrue(client.ping(DB));
    }

    /**
     * 库级能力：列举、创建、判断存在、删除。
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
     * 集合与文档：建集合、读写、计数、统计、重命名、清空、删除。
     *
     * @throws Exception 异常
     */
    @Test
    public void managesCollectionsAndDocuments() throws Exception {
        String collectionName = "compat_doc";
        if (client.existCollection(DB, collectionName)) {
            client.dropCollection(DB, collectionName);
        }
        client.createCollection(DB, collectionName);
        assertTrue(client.existCollection(DB, collectionName));
        assertTrue(client.listCollectionNames(DB).contains(collectionName));
        assertTrue(client.listCollections(DB).stream()
                .anyMatch(collection -> collectionName.equals(collection.getName())));

        insertDocuments(collectionName, List.of(
                new Document("name", "a").append("n", 1),
                new Document("name", "b").append("n", 2)));

        assertEquals(2, client.collectionCount(DB, collectionName));
        assertEquals(2, client.selectCollectionRecordCount(selectParam(collectionName)));
        List<MongoRecord> records = client.selectCollectionRecords(selectParam(collectionName));
        assertEquals(2, records.size());
        assertNotNull(records.getFirst().getValue("name"));

        Document stats = client.collectionStats(DB, collectionName);
        assertNotNull(stats);
        assertEquals(collectionName, stats.get("ns").toString().split("\\.")[1]);

        String renamed = "compat_doc_renamed";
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
     * 索引：建索引（含唯一/稀疏/部分过滤）、列举、删除。
     */
    @Test
    public void managesIndexes() {
        String collectionName = "compat_index";
        if (client.existCollection(DB, collectionName)) {
            client.dropCollection(DB, collectionName);
        }
        client.createCollection(DB, collectionName);
        insertDocuments(collectionName, List.of(new Document("name", "a"), new Document("name", "b")));

        MongoIndex index = new MongoIndex();
        index.setName("idx_compat_name");
        index.setKeys(new Document("name", 1));
        index.setUnique(true);
        index.setPartialFilterExpression(new Document("name", new Document("$exists", true)));
        client.createIndex(DB, collectionName, index);

        List<MongoIndex> indexes = client.listCollectionIndexes(DB, collectionName);
        assertTrue(indexes.stream().anyMatch(MongoIndex::isIdIndex));
        MongoIndex created = indexes.stream()
                .filter(item -> "idx_compat_name".equals(item.getName()))
                .findFirst().orElse(null);
        assertNotNull("索引未创建成功", created);
        assertEquals(1, created.getKeys().get("name"));
        assertTrue(created.isUnique());

        client.dropIndex(DB, collectionName, "idx_compat_name");
        assertFalse(client.listCollectionIndexes(DB, collectionName).stream()
                .anyMatch(item -> "idx_compat_name".equals(item.getName())));
        client.dropCollection(DB, collectionName);
    }

    /**
     * 集合选项：读取、写校验器（collMod）、回读。
     */
    @Test
    public void managesCollectionOptions() {
        String collectionName = "compat_options";
        if (client.existCollection(DB, collectionName)) {
            client.dropCollection(DB, collectionName);
        }
        client.createCollection(DB, collectionName);

        MongoCollectionOptions options = client.selectCollectionOptions(DB, collectionName);
        assertEquals(collectionName, options.getName());
        assertFalse(options.isCapped());

        Document validator = new Document("$jsonSchema", new Document("bsonType", "object")
                .append("required", List.of("name"))
                .append("properties", new Document("name", new Document("bsonType", "string"))));
        options.setValidator(validator);
        options.setValidationLevel("strict");
        options.setValidationAction("error");
        Document result = client.updateCollectionOptions(DB, options);
        assertNotNull(result);

        MongoCollectionOptions updated = client.selectCollectionOptions(DB, collectionName);
        assertNotNull(updated.getValidator());
        assertEquals(validator.get("$jsonSchema"), updated.getValidator().get("$jsonSchema"));
        // 校验器生效：缺必填字段写入被拒（insert 命令把失败放在 writeErrors 里，ok 仍是 1）
        Document rejected = insertDocuments(collectionName, List.of(new Document("n", 1)));
        List<Document> writeErrors = rejected.getList("writeErrors", Document.class);
        assertNotNull("校验器未生效", writeErrors);
        assertEquals(121, ((Number) writeErrors.getFirst().get("code")).intValue());
        client.dropCollection(DB, collectionName);
    }

    /**
     * 视图：建视图、列举、查询、修改、删除。
     */
    @Test
    public void managesViews() {
        String collectionName = "compat_view_source";
        String viewName = "compat_view";
        if (client.existCollection(DB, viewName)) {
            client.dropView(DB, viewName);
        }
        if (client.existCollection(DB, collectionName)) {
            client.dropCollection(DB, collectionName);
        }
        client.createCollection(DB, collectionName);
        insertDocuments(collectionName, List.of(new Document("n", 1), new Document("n", 2)));

        MongoView view = new MongoView();
        view.setDbName(DB);
        view.setName(viewName);
        view.setViewOn(collectionName);
        view.setPipeline(List.of(new Document("$match", new Document("n", new Document("$gte", 2)))));
        client.createView(view);

        assertTrue(client.listViews(DB).stream().anyMatch(item -> viewName.equals(item.getName())));
        MongoView selected = client.selectView(DB, viewName);
        assertEquals(collectionName, selected.getViewOn());
        assertEquals(1, client.collectionCount(DB, viewName));

        client.dropView(DB, viewName);
        assertFalse(client.listViews(DB).stream().anyMatch(item -> viewName.equals(item.getName())));
        client.dropCollection(DB, collectionName);
    }

    /**
     * GridFS：建桶、上传、查询、下载、删除、清空、删桶。
     *
     * @throws Exception 异常
     */
    @Test
    public void managesBuckets() throws Exception {
        String bucketName = "compat_bucket";
        if (client.existBucket(DB, bucketName)) {
            client.dropBucket(DB, bucketName);
        }
        MongoBucket bucket = new MongoBucket();
        bucket.setDbName(DB);
        bucket.setName(bucketName);
        client.createBucket(bucket);
        assertTrue(client.existBucket(DB, bucketName));
        // 列举返回的是底层集合名（<桶名>.files），桶本身按「存在 .files 集合」判定
        assertTrue(client.listBucketNames(DB).contains(bucketName + ".files"));

        byte[] content = "easyshell gridfs compat".getBytes(StandardCharsets.UTF_8);
        ObjectId id = client.uploadBucketRecord(DB, bucketName, "compat.txt",
                new ByteArrayInputStream(content));
        assertNotNull(id);

        List<MongoBucketFile> files = client.selectBucketRecords(bucketParam(bucketName));
        assertEquals(1, files.size());
        assertEquals("compat.txt", files.getFirst().getFileName());
        assertEquals(content.length, files.getFirst().getLength());

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        client.downloadBucketRecord(DB, bucketName, id, output);
        assertEquals(new String(content, StandardCharsets.UTF_8),
                output.toString(StandardCharsets.UTF_8));

        assertTrue(client.deleteBucketRecord(DB, bucketName, id) > 0);
        client.clearBucket(DB, bucketName);
        client.dropBucket(DB, bucketName);
        assertFalse(client.existBucket(DB, bucketName));
    }

    /**
     * 用户：创建、列举、删除。服务端开了鉴权才有意义，权限不足时跳过。
     */
    @Test
    public void managesUsers() {
        String userName = "easyshell_compat_user";
        try {
            client.dropUser(DB, userName);
        } catch (Exception ignore) {
            // 用户不存在
        }
        MongoUser user = new MongoUser();
        user.setDb(DB);
        user.setUser(userName);
        user.setPassword("compat_pass");
        MongoUserRole role = new MongoUserRole();
        role.setDb(DB);
        role.setRole("readWrite");
        user.setRoles(List.of(role));
        try {
            assertTrue(client.createUser(DB, user));
            assertTrue(client.listUsers(DB).stream()
                    .anyMatch(item -> userName.equals(item.getUser())));
            assertTrue(client.userSize(DB) > 0);
            assertTrue(client.dropUser(DB, userName));
            assertFalse(client.listUsers(DB).stream()
                    .anyMatch(item -> userName.equals(item.getUser())));
        } catch (com.mongodb.MongoCommandException ex) {
            Assume.assumeTrue("当前账号无权管理用户: " + ex.getMessage(), false);
        }
    }

    /**
     * 命令执行：任意命令走 runCommand，错误命令抛 {@code MongoCommandException}。
     */
    @Test
    public void runsCommands() {
        Document ping = client.runCommand(DB, new Document("ping", 1));
        assertEquals(1.0, ((Number) ping.get("ok")).doubleValue(), 0.0001);
        Document dbStats = client.runCommand(DB, new Document("dbStats", 1));
        assertEquals(DB, dbStats.get("db"));
        Document listDatabases = client.runCommand("admin", new Document("listDatabases", 1));
        assertNotNull(listDatabases.get("databases"));
        try {
            client.runCommand(DB, new Document("noSuchCommandCompat", 1));
            throw new AssertionError("非法命令应当抛异常");
        } catch (com.mongodb.MongoCommandException expected) {
            assertTrue(expected.getErrorCode() > 0);
        }
    }

    /**
     * 脚本引擎：本地 nashorn 求值，不依赖服务端 JS。
     */
    @Test
    public void runsScripts() throws Exception {
        Object value = client.eval(DB, "1 + 1");
        assertEquals(2, ((Number) value).intValue());
    }

    /**
     * 插入文档（经 runCommand，避免直接依赖驱动的集合对象）
     *
     * @param collectionName 集合名称
     * @param documents      文档
     */
    private static Document insertDocuments(String collectionName, List<Document> documents) {
        return client.runCommand(DB, new Document("insert", collectionName).append("documents", documents));
    }

    /**
     * 桶查询参数
     *
     * @param bucketName 桶名称
     * @return 查询参数
     */
    private static DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> bucketParam(String bucketName) {
        DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param = new DBRecordSelectParam<>(DB, null);
        param.setDbName(DB);
        param.setCollectionName(bucketName);
        param.setStart(0L);
        param.setLimit(100L);
        return param;
    }

    /**
     * 记录查询参数
     *
     * @param collectionName 集合名称
     * @return 查询参数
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
     * 读取配置
     *
     * @param key          系统属性键
     * @param envKey       环境变量键
     * @param defaultValue 默认值
     * @return 配置值
     */
    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

    /**
     * 端口是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 结果
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
