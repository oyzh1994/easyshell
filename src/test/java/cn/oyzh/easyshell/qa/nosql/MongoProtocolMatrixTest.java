package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.util.mongo.ShellMongoColumnUtil;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import com.mongodb.BasicDBObject;
import org.bson.Document;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * MongoDB 协议真服务矩阵：走真实 {@link ShellMongoClient}，覆盖连接元数据、
 * 数据库/集合生命周期、文档 CRUD、索引、视图、脚本执行与协议命令。
 *
 * <p>端点通过 -Dmongo.host / -Dmongo.user / -Dmongo.password 覆盖；
 * 连不上时全部场景显式 SKIP。</p>
 *
 * @author oyzh
 */
public class MongoProtocolMatrixTest {

    private static final String ID = "mongo";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "run-command", "collection-lifecycle",
            "document-crud", "index-lifecycle", "view-lifecycle", "script-exec"
    };

    private static String host;

    private static String user;

    private static String password;

    private static String authDb;

    private static boolean available;

    private static String db;

    /**
     * 初始化测试环境
     */
    @BeforeClass
    public static void setUp() {
        host = System.getProperty("mongo.host", "127.0.0.1:27017");
        user = System.getProperty("mongo.user", "admin");
        password = System.getProperty("mongo.password", "mongo@2026");
        authDb = System.getProperty("mongo.authDatabase", "admin");
        db = "qa_mongo_protocol_" + UUID.randomUUID().toString().substring(0, 8);
        available = NoSqlSupport.reachable(host);
        if (!available) {
            for (String s : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, s, "MongoDB 端点不可达: " + host);
            }
        }
    }

    /**
     * 输出矩阵
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("MongoDB 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellMongoClient open() throws Throwable {
        Assume.assumeTrue("MongoDB 端点不可达", available);
        ShellMongoColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-mongo-protocol");
        connect.setType(ShellPrototype.MONGO);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setMongoAuthDatabase(authDb);
        connect.setConnectTimeOut(5);
        ShellMongoClient client = new ShellMongoClient(connect);
        client.start(5000);
        return client;
    }

    private static void dropDb(ShellMongoClient client) {
        try {
            client.dropDatabase(db);
        } catch (Exception ignored) {
            // 清理失败不影响断言
        }
    }

    /**
     * 测试连接与元数据
     */
    @Test
    public void connMetadata() throws Throwable {
        if (!available) {
            return;
        }
        ShellMongoClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、版本、主机信息、ping", () -> {
                assertTrue("应已连接", client.isConnected());
                assertTrue("版本不应为空", client.serverVersion() != null && !client.serverVersion().isBlank());
                assertTrue("主机信息不应为空", client.selectHostInfo() != null && !client.selectHostInfo().isEmpty());
                assertTrue("ping 应为真", client.ping(db));
                assertTrue("库列表应可枚举", client.listDatabaseNames() != null);
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试协议命令
     */
    @Test
    public void runCommand() throws Throwable {
        if (!available) {
            return;
        }
        ShellMongoClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "run-command", "buildInfo/ping 命令返回 realtime Document", () -> {
                Document buildInfo = client.runCommand("admin", new BasicDBObject("buildInfo", 1));
                assertTrue("buildInfo 应含 version", buildInfo.containsKey("version"));
                Document ping = client.runCommand(db, new BasicDBObject("ping", 1));
                NoSqlSupport.equals(1.0, ((Number) ping.get("ok")).doubleValue(), "ping ok 应为 1");
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试集合生命周期
     */
    @Test
    public void collectionLifecycle() throws Throwable {
        if (!available) {
            return;
        }
        ShellMongoClient client = open();
        String collection = "qa_coll";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "collection-lifecycle", "create/exist/list/count/drop", () -> {
                client.createDatabase(db);
                assertTrue("库应存在", client.existDatabase(db));
                client.createCollection(db, collection);
                assertTrue("集合应存在", client.existCollection(db, collection));
                List<String> names = client.listCollectionNames(db);
                assertTrue("集合列表应含新集合", names != null && names.contains(collection));
                NoSqlSupport.equals(0L, client.collectionCount(db, collection), "新集合应为空");
                client.dropCollection(db, collection);
                assertFalse("删除后集合不应存在", client.existCollection(db, collection));
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    /**
     * 测试文档 CRUD（走脚本 + runCommand count 回读）
     */
    @Test
    public void documentCrud() throws Throwable {
        if (!available) {
            return;
        }
        ShellMongoClient client = open();
        String collection = "qa_docs";
        try {
            client.createCollection(db, collection);
            NoSqlSupport.checkThrows(ID, MATRIX, "document-crud", "脚本 insert/find/update/delete + count 回读", () -> {
                String coll = "db.getCollection('" + collection + "')";
                assertTrue("insert 脚本应成功",
                        client.executeSingleScript(db, coll + ".insertOne({_id:'qa1', name:'中文😀', n:1})").isSuccess());
                Document cnt1 = client.runCommand(db, new BasicDBObject("count", collection));
                NoSqlSupport.equals(1.0, ((Number) cnt1.get("n")).doubleValue(), "插入后应有 1 条");

                assertTrue("update 脚本应成功",
                        client.executeSingleScript(db, coll + ".updateOne({_id:'qa1'},{$set:{n:2}})").isSuccess());
                Object obj = client.eval(db, coll + ".findOne({_id:'qa1'}).n");
                NoSqlSupport.equals(2, ((Number) obj).intValue(), "更新后 n 应为 2");

                assertTrue("delete 脚本应成功",
                        client.executeSingleScript(db, coll + ".deleteOne({_id:'qa1'})").isSuccess());
                Document cnt0 = client.runCommand(db, new BasicDBObject("count", collection));
                NoSqlSupport.equals(0.0, ((Number) cnt0.get("n")).doubleValue(), "删除后应为 0 条");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    /**
     * 测试索引生命周期
     */
    @Test
    public void indexLifecycle() throws Throwable {
        if (!available) {
            return;
        }
        ShellMongoClient client = open();
        String collection = "qa_idx";
        try {
            client.createCollection(db, collection);
            NoSqlSupport.checkThrows(ID, MATRIX, "index-lifecycle", "createIndex/listIndexes/dropIndex", () -> {
                String coll = "db.getCollection('" + collection + "')";
                assertTrue("插入脚本应成功",
                        client.executeSingleScript(db, coll + ".insertMany([{k:1},{k:2},{k:2}])").isSuccess());
                NoSqlSupport.equals(1, client.listCollectionIndexes(db, collection).size(), "默认应有 1 个 _id 索引");
                assertTrue("createIndex 脚本应成功",
                        client.executeSingleScript(db, coll + ".createIndex({k:1},{name:'qa_k_idx'})").isSuccess());
                NoSqlSupport.equals(2, client.listCollectionIndexes(db, collection).size(), "创建后应有 2 个索引");
                client.dropIndex(db, collection, "qa_k_idx");
                NoSqlSupport.equals(1, client.listCollectionIndexes(db, collection).size(), "删除后应回到 1 个索引");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    /**
     * 测试视图生命周期
     */
    @Test
    public void viewLifecycle() throws Throwable {
        if (!available) {
            return;
        }
        ShellMongoClient client = open();
        String collection = "qa_v_src";
        String view = "qa_v";
        try {
            client.createCollection(db, collection);
            String insert = "db.getCollection('" + collection + "').insertOne({x:1})";
            client.executeSingleScript(db, insert);
            NoSqlSupport.checkThrows(ID, MATRIX, "view-lifecycle", "createView/listViews/dropView", () -> {
                String script = "db.createView('" + view + "','" + collection + "',[])";
                assertTrue("createView 脚本应成功", client.executeSingleScript(db, script).isSuccess());
                assertTrue("视图列表应含新视图", client.listViews(db).stream().anyMatch(v -> view.equals(v.getName())));
                client.dropView(db, view);
                assertTrue("删除后视图列表不应含该视图", client.listViews(db).stream().noneMatch(v -> view.equals(v.getName())));
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    /**
     * 测试脚本执行
     */
    @Test
    public void scriptExec() throws Throwable {
        if (!available) {
            return;
        }
        ShellMongoClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "script-exec", "eval 表达式与单脚本执行成功标记", () -> {
                Object v = client.eval(db, "1 + 1");
                NoSqlSupport.equals(2, v, "eval 应返回 2");
                assertTrue("正确脚本应成功", client.executeSingleScript(db, "1+1").isSuccess());
                assertFalse("错误脚本应标记失败", client.executeSingleScript(db, "this.is.not.a.function(").isSuccess());
            });
        } finally {
            client.close();
        }
    }
}
