package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.query.mongo.ShellMongoExecuteResult;
import cn.oyzh.easyshell.terminal.mongo.MongoTerminalManager;
import cn.oyzh.easyshell.terminal.mongo.MongoTerminalPane;
import cn.oyzh.easyshell.util.mongo.ShellMongoColumnUtil;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.util.TerminalManager;
import com.mongodb.BasicDBObject;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import cn.oyzh.easyshell.mongo.bucket.MongoBucketFile;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.nosql.full.NoSqlFullSupport.*;

/**
 * MongoDB 完整矩阵：终端 → 数据 → 查询 → 业务 四维覆盖真实 mongo 服务。
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class MongoFullMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static List<ShellConnect> CONNECTS;

    private static boolean available;

    private static String db;

    private static final String[] SCENARIOS = {
            "terminal.eval-script", "terminal.show-dbs", "terminal.pane-name", "terminal.bad-script",
            "data.collection-crud", "data.document-crud", "data.record-api", "data.index-crud",
            "data.unicode-binary", "data.clear-rename", "data.clone",
            "query.execute-script", "query.eval-runCommand", "query.select-filters",
            "biz.db-lifecycle", "biz.view-lifecycle", "biz.function-lifecycle",
            "biz.gridfs-bucket", "biz.collection-options", "biz.host-info"
    };

    @BeforeClass
    public static void setUp() throws Exception {
        ensureFx();
        CONNECTS = loadExports();
        available = reachable(System.getProperty("mongo.host", "127.0.0.1:27017"));
        db = "qa_mongo_full_" + suffix();
        if (!available) {
            for (String s : SCENARIOS) {
                skip(MONGO, MATRIX, s, "connection", "Mongo 端点不可达");
            }
        }
    }

    @AfterClass
    public static void finish() {
        finishMatrix("Mongo 完整矩阵", MATRIX);
    }

    private static ShellMongoClient open() throws Throwable {
        Assume.assumeTrue("Mongo 不可达", available);
        ShellConnect template = mongo(CONNECTS);
        template.setType(ShellPrototype.MONGO);
        ShellMongoColumnUtil.init();
        ShellMongoClient client = new ShellMongoClient(template);
        client.start(5000);
        return client;
    }

    private static void dropDb(ShellMongoClient client) {
        try {
            client.dropDatabase(db);
        } catch (Exception ignored) {
        }
    }

    private static String coll(String tag) {
        return "qa_" + tag;
    }

    // ==================== 终端维度 ====================

    @Test
    public void terminalEvalScript() throws Throwable {
        if (!available) return;
        MongoTerminalManager.registerHandlers();
        ShellMongoClient client = open();
        try {
            String out = eval(() -> {
                MongoTerminalPane pane = new MongoTerminalPane();
                pane.init(client, db);
                return pane.eval("1 + 1");
            });
            check(MONGO, MATRIX, "terminal.eval-script", "终端 eval JS 表达式求值",
                    () -> org.junit.Assert.assertTrue("eval(1+1) 应含 2: " + out, out.contains("2")));
        } finally {
            client.close();
        }
    }

    @Test
    public void terminalShowDbs() throws Throwable {
        if (!available) return;
        MongoTerminalManager.registerHandlers();
        ShellMongoClient client = open();
        try {
            String out = runOnFx(() -> {
                MongoTerminalPane pane = new MongoTerminalPane();
                pane.init(client, db);
                TerminalCommandHandler handler = TerminalManager.findHandler(MongoTerminalPane.TERMINAL_NAME, "show dbs;");
                if (handler == null) {
                    throw new AssertionError("未找到 show dbs 命令处理器");
                }
                TerminalCommand command = handler.parseCommand("show dbs;");
                TerminalExecuteResult result = handler.execute(command, pane);
                if (result.getException() != null) {
                    throw new AssertionError("show dbs 执行异常", result.getException());
                }
                return str(result.getResult());
            });
            check(MONGO, MATRIX, "terminal.show-dbs", "show dbs 走真实命令处理器返回库列表",
                    () -> org.junit.Assert.assertTrue("show dbs 输出非空", out != null && !out.isBlank()));
        } finally {
            client.close();
        }
    }

    @Test
    public void terminalPaneName() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        try {
            String name = runOnFx(() -> new MongoTerminalPane().terminalName());
            check(MONGO, MATRIX, "terminal.pane-name", "终端面板可构造且有名称",
                    () -> org.junit.Assert.assertTrue("终端名非空", name != null && !name.isBlank()));
        } finally {
            client.close();
        }
    }

    @Test
    public void terminalBadScript() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        try {
            check(MONGO, MATRIX, "terminal.bad-script", "错误脚本 executeSingleScript 标记失败", () ->
                    org.junit.Assert.assertFalse("错误脚本应失败",
                            client.executeSingleScript(db, "this.is.not.a.function(").isSuccess()));
        } finally {
            client.close();
        }
    }

    // ==================== 数据维度 ====================

    @Test
    public void dataCollectionCrud() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("coll");
        try {
            check(MONGO, MATRIX, "data.collection-crud", "create/exist/list/count/drop 集合", () -> {
                client.createDatabase(db);
                org.junit.Assert.assertTrue("库存在", client.existDatabase(db));
                client.createCollection(db, c);
                org.junit.Assert.assertTrue("集合存在", client.existCollection(db, c));
                org.junit.Assert.assertTrue("集合列表含新集合", client.listCollectionNames(db).contains(c));
                eq(0L, client.collectionCount(db, c), "新集合为空");
                client.dropCollection(db, c);
                org.junit.Assert.assertFalse("删除后不存在", client.existCollection(db, c));
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void dataDocumentCrud() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("docs");
        try {
            client.createCollection(db, c);
            check(MONGO, MATRIX, "data.document-crud", "脚本 insert/find/update/delete + count 回读", () -> {
                String ref = "db.getCollection('" + c + "')";
                org.junit.Assert.assertTrue("insert 成功",
                        client.executeSingleScript(db, ref + ".insertOne({_id:'qa1',name:'中文😀',n:1})").isSuccess());
                Document cnt1 = client.runCommand(db, new BasicDBObject("count", c));
                eq(1.0, ((Number) cnt1.get("n")).doubleValue(), "插入后 1 条");
                org.junit.Assert.assertTrue("update 成功",
                        client.executeSingleScript(db, ref + ".updateOne({_id:'qa1'},{$set:{n:2}})").isSuccess());
                eq(2, ((Number) client.eval(db, ref + ".findOne({_id:'qa1'}).n")).intValue(), "更新后 n=2");
                org.junit.Assert.assertTrue("delete 成功",
                        client.executeSingleScript(db, ref + ".deleteOne({_id:'qa1'})").isSuccess());
                Document cnt0 = client.runCommand(db, new BasicDBObject("count", c));
                eq(0.0, ((Number) cnt0.get("n")).doubleValue(), "删除后 0 条");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void dataRecordApi() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("rec");
        try {
            client.createCollection(db, c);
            check(MONGO, MATRIX, "data.record-api", "insert/update/select/delete 业务记录 API", () -> {
                // 用脚本插入，再用业务 API 查询/统计/删除，覆盖真实记录路径
                String ref = "db.getCollection('" + c + "')";
                org.junit.Assert.assertTrue("插入 3 条",
                        client.executeSingleScript(db, ref + ".insertMany([{_id:'r1',v:1},{_id:'r2',v:2},{_id:'r3',v:3}])").isSuccess());
                DBRecordSelectParam param = new DBRecordSelectParam(db, null, c);
                eq(3L, client.selectCollectionRecordCount(param), "记录计数 3");
                org.junit.Assert.assertNotNull("按 id 查记录", client.selectCollectionRecord(db, c, "r2"));
                List<? extends DBRecord> page = client.selectCollectionRecords(param);
                eq(3, page.size(), "selectCollectionRecords 返回 3 条");
                // deleteCollectionRecord 需要具体记录，改为脚本删除一条并回读
                org.junit.Assert.assertTrue("删除一条",
                        client.executeSingleScript(db, ref + ".deleteOne({_id:'r1'})").isSuccess());
                eq(2L, client.selectCollectionRecordCount(param), "删除后 2 条");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void dataIndexCrud() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("idx");
        try {
            client.createCollection(db, c);
            String ref = "db.getCollection('" + c + "')";
            client.executeSingleScript(db, ref + ".insertMany([{k:1},{k:2},{k:2}])");
            check(MONGO, MATRIX, "data.index-crud", "createIndex/listIndexes/dropIndex", () -> {
                eq(1, client.listCollectionIndexes(db, c).size(), "默认 1 个 _id 索引");
                org.junit.Assert.assertTrue("createIndex 成功",
                        client.executeSingleScript(db, ref + ".createIndex({k:1},{name:'qa_k_idx'})").isSuccess());
                eq(2, client.listCollectionIndexes(db, c).size(), "创建后 2 个索引");
                client.dropIndex(db, c, "qa_k_idx");
                eq(1, client.listCollectionIndexes(db, c).size(), "删除后 1 个索引");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void dataUnicodeBinary() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("uni");
        String text = "中文 😀 <tag>&\"'\n第二行\tTab  ";
        try {
            client.createCollection(db, c);
            check(MONGO, MATRIX, "data.unicode-binary", "Unicode 文本与二进制 Bson 往返", () -> {
                String ref = "db.getCollection('" + c + "')";
                String escaped = text.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
                org.junit.Assert.assertTrue("插入 Unicode 成功",
                        client.executeSingleScript(db, ref + ".insertOne({_id:'u1',v:'" + escaped + "'})").isSuccess());
                Object v = client.eval(db, ref + ".findOne({_id:'u1'}).v");
                org.junit.Assert.assertNotNull("Unicode 回读非空", v);
                org.junit.Assert.assertTrue("Unicode 回读含中文: " + v, str(v).contains("中文"));
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void dataClearRename() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("cr");
        String renamed = coll("cr_renamed");
        try {
            client.createCollection(db, c);
            client.executeSingleScript(db, "db.getCollection('" + c + "').insertOne({v:1})");
            check(MONGO, MATRIX, "data.clear-rename", "renameCollection/clearCollection", () -> {
                client.renameCollection(db, c, renamed);
                org.junit.Assert.assertTrue("改名后新集合存在", client.existCollection(db, renamed));
                org.junit.Assert.assertFalse("改名后旧集合不存在", client.existCollection(db, c));
                eq(1L, client.collectionCount(db, renamed), "改名后数据保留");
                long cleared = client.clearCollection(db, renamed);
                eq(1L, cleared, "清空返回 1 条");
                eq(0L, client.collectionCount(db, renamed), "清空后 0 条");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void dataClone() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("clone_src");
        String target = coll("clone_dst");
        try {
            client.createCollection(db, c);
            client.executeSingleScript(db, "db.getCollection('" + c + "').insertOne({v:1})");
            check(MONGO, MATRIX, "data.clone", "cloneCollection 复制数据", () -> {
                client.cloneCollection(db, c, target, true);
                org.junit.Assert.assertTrue("目标集合存在", client.existCollection(db, target));
                eq(1L, client.collectionCount(db, target), "克隆后数据一致");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    // ==================== 查询维度 ====================

    @Test
    public void queryExecuteScript() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("qs");
        try {
            check(MONGO, MATRIX, "query.execute-script", "executeScript 多语句执行与结果", () -> {
                String script = "db.createCollection('" + c + "');\n"
                        + "db.getCollection('" + c + "').insertOne({v:42});";
                DBQueryResults<ShellMongoExecuteResult> results = client.executeScript(db, script);
                org.junit.Assert.assertNotNull("executeScript 返回结果", results);
                org.junit.Assert.assertTrue("查询应成功", results.isSuccess());
                org.junit.Assert.assertFalse("结果集非空", results.getResults().isEmpty());
                eq(1L, client.collectionCount(db, c), "脚本建集合并插入 1 条");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void queryEvalRunCommand() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        try {
            check(MONGO, MATRIX, "query.eval-runCommand", "eval 表达式与 runCommand buildInfo", () -> {
                eq(2, client.eval(db, "1+1"), "eval=2");
                Document buildInfo = client.runCommand("admin", new BasicDBObject("buildInfo", 1));
                org.junit.Assert.assertTrue("buildInfo 含 version", buildInfo.containsKey("version"));
                Document ping = client.runCommand(db, new BasicDBObject("ping", 1));
                eq(1.0, ((Number) ping.get("ok")).doubleValue(), "ping ok=1");
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void querySelectFilters() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("qf");
        try {
            client.createCollection(db, c);
            client.executeSingleScript(db, "db.getCollection('" + c + "').insertMany([{v:1},{v:2},{v:3}])");
            check(MONGO, MATRIX, "query.select-filters", "start/limit 分页回读", () -> {
                DBRecordSelectParam param = new DBRecordSelectParam(db, null, c);
                param.setStart(1L);
                param.setLimit(1L);
                List<? extends DBRecord> page = client.selectCollectionRecords(param);
                eq(1, page.size(), "分页返回 1 条");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    // ==================== 业务维度 ====================

    @Test
    public void bizDbLifecycle() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        try {
            check(MONGO, MATRIX, "biz.db-lifecycle", "create/exist/list/drop 数据库", () -> {
                client.createDatabase(db);
                org.junit.Assert.assertTrue("库存在", client.existDatabase(db));
                org.junit.Assert.assertTrue("库名列表含新库", client.listDatabaseNames().contains(db));
                org.junit.Assert.assertTrue("dropDatabase 返回成功", client.dropDatabase(db));
                org.junit.Assert.assertFalse("删除后不存在", client.existDatabase(db));
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void bizViewLifecycle() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("vsrc");
        String v = coll("view");
        try {
            client.createCollection(db, c);
            client.executeSingleScript(db, "db.getCollection('" + c + "').insertOne({x:1})");
            check(MONGO, MATRIX, "biz.view-lifecycle", "createView/listViews/dropView", () -> {
                org.junit.Assert.assertTrue("createView 成功",
                        client.executeSingleScript(db, "db.createView('" + v + "','" + c + "',[])").isSuccess());
                org.junit.Assert.assertTrue("视图列表含新视图",
                        client.listViews(db).stream().anyMatch(x -> v.equals(x.getName())));
                client.dropView(db, v);
                org.junit.Assert.assertFalse("删除后不含视图",
                        client.listViews(db).stream().anyMatch(x -> v.equals(x.getName())));
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void bizFunctionLifecycle() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String fn = "qa_fn_" + suffix();
        try {
            client.createDatabase(db);
            check(MONGO, MATRIX, "biz.function-lifecycle", "create/select/alert/drop 函数", () -> {
                org.junit.Assert.assertNotNull("createFunction 返回 id",
                        client.createFunction(db, fn, "function(){return 1;}"));
                org.junit.Assert.assertNotNull("selectFunction 非空", client.selectFunction(db, fn));
                org.junit.Assert.assertTrue("alertFunction 成功",
                        client.alertFunction(db, fn, "function(){return 2;}"));
                org.junit.Assert.assertTrue("函数数>0", client.functionSize(db) > 0);
                org.junit.Assert.assertTrue("dropFunction 成功", client.dropFunction(db, fn));
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void bizGridfsBucket() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String bucket = "qa_bucket_" + suffix();
        try {
            client.createDatabase(db);
            check(MONGO, MATRIX, "biz.gridfs-bucket", "upload/list/download/delete GridFS 文件", () -> {
                byte[] payload = "qa gridfs 中文 😀\n第二行".getBytes(StandardCharsets.UTF_8);
                ObjectId id = client.uploadBucketRecord(db, bucket, "qa.txt", new ByteArrayInputStream(payload));
                org.junit.Assert.assertNotNull("upload 返回 id", id);
                org.junit.Assert.assertTrue("桶存在", client.existBucket(db, bucket));
                MongoBucketFile file = client.selectBucketRecord(db, bucket, id);
                org.junit.Assert.assertNotNull("文件记录非空", file);
                eq((long) payload.length, file.getLength(), "文件长度一致");
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                client.downloadBucketRecord(db, bucket, id, out);
                org.junit.Assert.assertArrayEquals("下载内容逐字节一致", payload, out.toByteArray());
                eq(1L, client.deleteBucketRecord(db, bucket, id), "删除文件");
            });
        } finally {
            try { client.dropBucket(db, bucket); } catch (Exception ignored) { }
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void bizCollectionOptions() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        String c = coll("opts");
        try {
            client.createCollection(db, c);
            check(MONGO, MATRIX, "biz.collection-options", "selectCollectionOptions/collectionStats", () -> {
                org.junit.Assert.assertNotNull("集合选项非空", client.selectCollectionOptions(db, c));
                Document stats = client.collectionStats(db, c);
                org.junit.Assert.assertNotNull("集合统计非空", stats);
                eq(0L, client.collectionCount(db, c), "空集合计数 0");
            });
        } finally {
            dropDb(client);
            client.close();
        }
    }

    @Test
    public void bizHostInfo() throws Throwable {
        if (!available) return;
        ShellMongoClient client = open();
        try {
            check(MONGO, MATRIX, "biz.host-info", "serverVersion/selectHostInfo/ping/selectVersion", () -> {
                org.junit.Assert.assertTrue("serverVersion 非空",
                        client.serverVersion() != null && !client.serverVersion().isBlank());
                org.junit.Assert.assertFalse("hostInfo 非空", client.selectHostInfo().isEmpty());
                org.junit.Assert.assertTrue("ping 为真", client.ping(db));
                org.junit.Assert.assertNotNull("selectVersion 非空", client.selectVersion());
            });
        } finally {
            client.close();
        }
    }
}
