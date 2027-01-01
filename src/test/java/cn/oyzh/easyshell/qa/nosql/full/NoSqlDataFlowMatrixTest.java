package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataExportCollection;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataImportFile;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoDataDumpHandler;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoDataExportHandler;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoDataImportHandler;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoDataTransportHandler;
import cn.oyzh.easyshell.data.mongo.handler.ShellMongoRunScriptFileHandler;
import cn.oyzh.easyshell.data.redis.handler.ShellRedisDataExportHandler;
import cn.oyzh.easyshell.data.redis.handler.ShellRedisDataImportHandler;
import cn.oyzh.easyshell.data.redis.handler.ShellRedisDataTransportHandler;
import cn.oyzh.easyshell.data.valkey.handler.ShellValkeyDataExportHandler;
import cn.oyzh.easyshell.data.valkey.handler.ShellValkeyDataImportHandler;
import cn.oyzh.easyshell.data.valkey.handler.ShellValkeyDataTransportHandler;
import cn.oyzh.easyshell.data.tendis.handler.ShellTendisDataExportHandler;
import cn.oyzh.easyshell.data.tendis.handler.ShellTendisDataImportHandler;
import cn.oyzh.easyshell.data.tendis.handler.ShellTendisDataTransportHandler;
import cn.oyzh.easyshell.data.kvrocks.handler.ShellKVRocksDataExportHandler;
import cn.oyzh.easyshell.data.kvrocks.handler.ShellKVRocksDataImportHandler;
import cn.oyzh.easyshell.data.kvrocks.handler.ShellKVRocksDataTransportHandler;
import cn.oyzh.easyshell.data.garnet.handler.ShellGarnetDataExportHandler;
import cn.oyzh.easyshell.data.garnet.handler.ShellGarnetDataImportHandler;
import cn.oyzh.easyshell.data.garnet.handler.ShellGarnetDataTransportHandler;
import cn.oyzh.easyshell.data.zk.handler.ShellZKDataExportHandler;
import cn.oyzh.easyshell.data.zk.handler.ShellZKDataImportHandler;
import cn.oyzh.easyshell.data.zk.handler.ShellZKDataTransportHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.record.MongoRecordPrimaryKey;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.util.mongo.ShellMongoColumnUtil;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.zk.ShellZKClient;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoClients;
import com.mongodb.client.model.Filters;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.ZooDefs;
import org.apache.zookeeper.ZooKeeper;
import org.apache.zookeeper.data.ACL;
import org.apache.zookeeper.data.Id;
import org.apache.zookeeper.data.Stat;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import cn.oyzh.easyshell.util.zk.ShellZKACLUtil;

import static cn.oyzh.easyshell.qa.nosql.full.NoSqlFullSupport.*;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.isTrue;

/**
 * 非 SQL 协议（Mongo / Redis / Valkey / Tendis / KVRocks / Garnet / ZK）数据流转矩阵：
 * <b>导入 / 导出 / 传输 / 转储 / 运行</b>五个维度覆盖真服务。
 *
 * <p>连接模板来自真实导出的连接文件，端点指向当前可达的 qa 容器。
 * 每个断言都落在真服务回读值上，连不上显式 SKIP（无静默跳过）。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class NoSqlDataFlowMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static List<ShellConnect> CONNECTS;

    private static boolean mongoUp, redisUp, valkeyUp, tendisUp, kvrocksUp, garnetUp, zkUp;

    private static Path WORK;

    private static final String[] SCENARIOS = {
            // Mongo
            "mongo.export-import-json", "mongo.export-import-csv", "mongo.export-import-txt",
            "mongo.transport", "mongo.dump-run", "mongo.boundary",
            // Redis
            "redis.export-import.json", "redis.export-import.csv", "redis.export-import.xml",
            "redis.export-import.excel", "redis.transport",
            // Valkey
            "valkey.export-import.json", "valkey.export-import.csv", "valkey.export-import.xml",
            "valkey.transport",
            // Tendis
            "tendis.export-import.json", "tendis.export-import.csv", "tendis.export-import.xml",
            "tendis.export-import.excel", "tendis.transport",
            // Garnet
            "garnet.export-import.json", "garnet.export-import.csv", "garnet.export-import.xml",
            "garnet.export-import.excel", "garnet.transport",
            // KVRocks
            "kvrocks.export-import.json", "kvrocks.export-import.csv", "kvrocks.export-import.xml",
            "kvrocks.export-import.excel", "kvrocks.transport",
            // ZK
            "zk.export-import.json", "zk.export-import.xml", "zk.export-import.excel",
            "zk.acl", "zk.transport", "zk.binary-text-limit"
    };

    @BeforeClass
    public static void setUp() throws Exception {
        ensureFx();
        CONNECTS = loadExports();
        WORK = Files.createTempDirectory("easyshell-nosql-dataflow-");
        mongoUp = reachable(System.getProperty("mongo.host", "127.0.0.1:27017"));
        redisUp = reachable(System.getProperty("redis.host", "127.0.0.1:16379"));
        valkeyUp = reachable(System.getProperty("valkey.host", "127.0.0.1:16380"));
        tendisUp = reachable(System.getProperty("tendis.host", "127.0.0.1:16381"));
        garnetUp = reachable(System.getProperty("garnet.host", "127.0.0.1:16383"));
        kvrocksUp = reachable(System.getProperty("kvrocks.host", "127.0.0.1:16382"));
        zkUp = reachable(System.getProperty("zk.host", "127.0.0.1:2181"));
        for (String s : SCENARIOS) {
            String proto = s.substring(0, s.indexOf('.'));
            boolean up = switch (proto) {
                case "mongo" -> mongoUp;
                case "redis" -> redisUp;
                case "valkey" -> valkeyUp;
                case "tendis" -> tendisUp;
                case "garnet" -> garnetUp;
                case "kvrocks" -> kvrocksUp;
                case "zk" -> zkUp;
                default -> false;
            };
            if (!up) {
                skip(proto.toUpperCase(java.util.Locale.ROOT), MATRIX, s, "connection", proto + " 端点不可达");
            }
        }
    }

    @AfterClass
    public static void finish() throws Exception {
        finishMatrix("非SQL四协议数据流转矩阵", MATRIX);
        if (WORK != null) {
            try (var paths = Files.walk(WORK)) {
                paths.sorted((a, b) -> b.getNameCount() - a.getNameCount()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }

    private static String tag() {
        return UUID.randomUUID().toString().substring(0, 8).replace("-", "_");
    }

    // ==================== Mongo ====================

    private static final class MongoCtx {
        ShellMongoClient client;
        MongoClient raw;
        String db;

        MongoCtx open() throws Throwable {
            ShellConnect tpl = mongo(CONNECTS);
            tpl.setType(ShellPrototype.MONGO);
            ShellMongoColumnUtil.init();
            this.client = new ShellMongoClient(tpl);
            this.client.start(5000);
            String[] hp = tpl.getHost().split(":");
            this.raw = MongoClients.create(MongoClientSettings.builder()
                    .applyToClusterSettings(b -> b.hosts(
                            List.of(new ServerAddress(hp[0], Integer.parseInt(hp[1])))))
                    .credential(MongoCredential.createCredential(
                            tpl.getUser(), tpl.getMongoAuthDatabase(), tpl.getPassword().toCharArray()))
                    .build());
            this.db = "qa_dmongo_" + tag();
            return this;
        }

        MongoCollection<Document> coll(String name) {
            return this.raw.getDatabase(this.db).getCollection(name);
        }

        void seed(String name) {
            MongoCollection<Document> c = coll(name);
            c.insertMany(List.of(
                    new Document("_id", new ObjectId()).append("name", "复杂文档1")
                            .append("num", 42).append("dec", Decimal128.parse("12.34"))
                            .append("nested", new Document("k", "v"))
                            .append("items", Arrays.asList(1, 2, 3)),
                    new Document("_id", new ObjectId()).append("name", "文档2")
                            .append("num", -7).append("dec", Decimal128.parse("0.5"))
                            .append("nested", new Document("k", "中文"))));
        }

        void close() {
            if (raw != null) {
                try {
                    raw.getDatabase(db).drop();
                } catch (Exception ignored) {
                }
                raw.close();
            }
            if (client != null) {
                client.close();
            }
        }
    }

    @Test
    public void mongoExportImportJson() throws Throwable {
        if (!mongoUp) return;
        MongoCtx ctx = new MongoCtx().open();
        try {
            ctx.seed("src_json");
            Path file = WORK.resolve("mongo_" + tag() + ".json");
            mongoExport(ctx, "src_json", "json", file, null);
            check(MONGO, MATRIX, "mongo.export-import-json", "JSON 导出文件非空且含扩展类型", () -> {
                String text = Files.readString(file);
                isTrue(file.toFile().length() > 0, "导出文件应非空");
                isTrue(text.contains("$oid"), "应含 $oid 扩展类型");
                isTrue(text.contains("$numberDecimal"), "应含 $numberDecimal 扩展类型");
            });
            String target = "tgt_json";
            ctx.coll(target).drop();
            mongoImport(ctx, "json", file, target);
            check(MONGO, MATRIX, "mongo.export-import-json", "导入回读 2 行且 BSON 类型保真", () -> {
                eq(2L, ctx.coll(target).countDocuments(), "导入行数");
                Document d = ctx.coll(target).find(Filters.eq("name", "复杂文档1")).first();
                isTrue(d != null, "应导回复杂文档1");
                isTrue(d.get("_id") instanceof ObjectId, "_id 应为 ObjectId");
                isTrue(d.get("dec") instanceof Decimal128, "dec 应为 Decimal128");
                isTrue(d.get("nested") instanceof Document, "nested 应为 Document");
            });
        } finally {
            ctx.close();
        }
    }

    @Test
    public void mongoExportImportCsvTxt() throws Throwable {
        if (!mongoUp) return;
        MongoCtx ctx = new MongoCtx().open();
        try {
            ctx.seed("src_flat");
            List<MongoColumn> flat = new ArrayList<>();
            for (MongoColumn c : ctx.client.selectColumns(selectMongoParam(ctx, "src_flat"))) {
                if (List.of("name", "num").contains(c.getName())) {
                    flat.add(c);
                }
            }
            for (String fmt : new String[]{"csv", "txt"}) {
                Path file = WORK.resolve("mongo_flat_" + fmt + "_" + tag() + "." + fmt);
                mongoExport(ctx, "src_flat", fmt, file, flat);
                String target = "tgt_" + fmt;
                ctx.coll(target).drop();
                mongoImport(ctx, fmt, file, target);
                final String f = fmt;
                check(MONGO, MATRIX, "mongo.export-import-" + f,
                        f.toUpperCase() + " 往返：2 行且标量列保真", () -> {
                            eq(2L, ctx.coll(target).countDocuments(), f + " 导入行数");
                            Document d = ctx.coll(target).find(Filters.eq("name", "复杂文档1")).first();
                            isTrue(d != null, f + " 应导回文档");
                            eq("42", String.valueOf(d.get("num")), f + " num 保真（文本格式字符串化比较）");
                        });
            }
        } finally {
            ctx.close();
        }
    }

    @Test
    public void mongoTransportAndDumpRun() throws Throwable {
        if (!mongoUp) return;
        MongoCtx ctx = new MongoCtx().open();
        try {
            ctx.seed("src_tr");
            // 传输：跨库
            ShellMongoDataTransportHandler transport = new ShellMongoDataTransportHandler();
            transport.setContinueWithErrors(false);
            transport.setSourceClient(ctx.client);
            transport.setTargetClient(ctx.client);
            transport.setSourceDatabase(ctx.db);
            transport.setTargetDatabase(ctx.db + "_t");
            DBDataTransportObject obj = new DBDataTransportObject();
            obj.setName("src_tr");
            transport.setTables(List.of(obj));
            transport.setDataType((byte) 0);
            transport.doAction();
            MongoCollection<Document> transported =
                    ctx.raw.getDatabase(ctx.db + "_t").getCollection("src_tr");
            check(MONGO, MATRIX, "mongo.transport", "跨库传输 2 行且 BSON 类型保真", () -> {
                eq(2L, transported.countDocuments(), "传输行数");
                Document d = transported.find(Filters.eq("name", "复杂文档1")).first();
                isTrue(d != null, "应传输复杂文档1");
                isTrue(d.get("dec") instanceof Decimal128, "dec 类型保真");
            });

            // 转储 -> 运行：dump 生成 JS 脚本，run 在目标库回放
            Path dump = WORK.resolve("mongo_dump_" + tag() + ".js");
            ShellMongoDataDumpHandler dumpHandler = new ShellMongoDataDumpHandler(ctx.client, ctx.db);
            dumpHandler.dumpFile(dump.toFile());
            dumpHandler.setDumpType((byte) 2);
            dumpHandler.setDataType((byte) 0);
            dumpHandler.setQueryLimit(100);
            dumpHandler.setTableName("src_tr");
            dumpHandler.doAction();
            check(MONGO, MATRIX, "mongo.dump-run", "转储 JS 文件非空且含 drop/insert", () -> {
                String js = Files.readString(dump);
                isTrue(dump.toFile().length() > 0, "转储文件应非空");
                isTrue(js.contains("db.getCollection('src_tr').drop()"), "应含 drop 语句");
                isTrue(js.contains("insert"), "应含 insert 语句");
            });
            String runDb = ctx.db + "_r";
            List<String> messages = new ArrayList<>();
            ShellMongoRunScriptFileHandler runHandler =
                    new ShellMongoRunScriptFileHandler(ctx.client, runDb);
            runHandler.setContinueWithErrors(true);
            runHandler.setFile(dump.toFile());
            runHandler.setMessageHandler(messages::add);
            runHandler.doAction();
            check(MONGO, MATRIX, "mongo.dump-run", "运行转储脚本零异常且 2 行还原", () -> {
                String errs = messages.toString();
                isTrue(!errs.contains("Exception") && !errs.contains("Error"), "运行脚本不应报错: " + errs);
                eq(2L, ctx.raw.getDatabase(runDb).getCollection("src_tr").countDocuments(), "还原行数");
            });
            try {
                ctx.raw.getDatabase(ctx.db + "_t").drop();
                ctx.raw.getDatabase(runDb).drop();
            } catch (Exception ignored) {
            }
        } finally {
            ctx.close();
        }
    }

    @Test
    public void mongoBoundary() throws Throwable {
        if (!mongoUp) return;
        MongoCtx ctx = new MongoCtx().open();
        try {
            ctx.seed("src_bound");
            // queryLimit=1 分批导出，验证分页不丢数据
            Path file = WORK.resolve("mongo_bound_" + tag() + ".json");
            ShellMongoDataExportHandler export =
                    new ShellMongoDataExportHandler(ctx.client, ctx.db);
            export.setFileType("json");
            export.setQueryLimit(1);
            ShellMongoDataExportCollection table = new ShellMongoDataExportCollection();
            table.setName("src_bound");
            table.setFilePath(file.toString());
            table.columns(new ArrayList<>(ctx.client.selectColumns(selectMongoParam(ctx, "src_bound"))));
            export.setTables(List.of(table));
            export.doAction();
            String target = "tgt_bound";
            ctx.coll(target).drop();
            mongoImport(ctx, "json", file, target);
            check(MONGO, MATRIX, "mongo.boundary", "queryLimit=1 分页导出导入不丢行", () ->
                    eq(2L, ctx.coll(target).countDocuments(), "分页往返行数"));
        } finally {
            ctx.close();
        }
    }

    private static DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> selectMongoParam(MongoCtx ctx, String coll) {
        DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> p =
                new DBRecordSelectParam<>(ctx.db, null);
        p.setDbName(ctx.db);
        p.setCollectionName(coll);
        p.setStart(0L);
        p.setLimit(100L);
        return p;
    }

    private static void mongoExport(MongoCtx ctx, String collection, String fmt, Path file,
                                    List<MongoColumn> columns) throws Exception {
        List<MongoColumn> cols = columns != null ? columns
                : new ArrayList<>(ctx.client.selectColumns(selectMongoParam(ctx, collection)));
        ShellMongoDataExportCollection table = new ShellMongoDataExportCollection();
        table.setName(collection);
        table.setFilePath(file.toString());
        table.columns(cols);
        ShellMongoDataExportHandler handler = new ShellMongoDataExportHandler(ctx.client, ctx.db);
        handler.setFileType(fmt);
        handler.setQueryLimit(2);
        handler.setTables(List.of(table));
        handler.doAction();
    }

    private static void mongoImport(MongoCtx ctx, String fmt, Path file, String target) throws Exception {
        ShellMongoDataImportFile f = new ShellMongoDataImportFile();
        f.setFile(file.toFile());
        f.setTargetTableName(target);
        ShellMongoDataImportHandler handler = new ShellMongoDataImportHandler(ctx.client, ctx.db);
        handler.setFileType(fmt);
        handler.setFiles(List.of(f));
        handler.importMode("2");
        handler.setContinueWithErrors(false);
        handler.doAction();
    }

    // ==================== Redis ====================

    private static final class RedisCtx {
        ShellRedisClientV2 client;
        String prefix;

        RedisCtx open() {
            this.client = new ShellRedisClientV2(redis(CONNECTS));
            this.client.startDatabase(0);
            this.prefix = "qa:dataflow:redis:" + tag() + ":";
            return this;
        }

        String k(String s) {
            return this.prefix + s;
        }

        /** 造全类型键，返回键后缀列表。 */
        List<String> seed() {
            List<String> keys = new ArrayList<>();
            client.set(0, k("str"), "中文 😀 <tag>&\"'\n第二行\tTab  ");
            keys.add("str");
            client.set(0, k("json_as_str"), "{\"中文\":\"值\"}");
            keys.add("json_as_str");
            client.lpush(0, k("list"), "a", "中文,逗号", "<tag>&", "");
            keys.add("list");
            client.sadd(0, k("set"), "s1", "中文", "a,b", "<x>");
            keys.add("set");
            Map<String, Double> scores = new LinkedHashMap<>();
            scores.put("中文", 1.5D);
            scores.put("a,b", -2D);
            client.zadd(0, k("zset"), scores);
            keys.add("zset");
            Map<String, String> hash = new LinkedHashMap<>();
            hash.put("字段", "值<>&\"'");
            hash.put("comma", "a,b;c");
            client.hmset(0, k("hash"), hash);
            keys.add("hash");
            client.set(0, k("ttl"), "with-ttl");
            client.expire(0, k("ttl"), 120, null);
            keys.add("ttl");
            return keys;
        }

        String snapshot(String suffix) {
            String key = k(suffix);
            String type = client.type(0, key);
            if (type == null) return null;
            if ("string".equalsIgnoreCase(type)) return "string|" + client.get(0, key);
            if ("hash".equalsIgnoreCase(type)) return "hash|" + client.hget(0, key, "字段");
            return type; // 其余类型只校验存在与类型
        }

        void clean() {
            for (int db : new int[]{0, 1}) {
                java.util.Set<String> keys = client.allKeys(db, prefix + "*");
                if (keys != null && !keys.isEmpty()) {
                    client.del(db, keys);
                }
            }
        }

        void close() {
            clean();
            client.close();
        }
    }

    @Test
    public void redisExportImportAndFormats() throws Throwable {
        if (!redisUp) return;
        RedisCtx ctx = new RedisCtx().open();
        try {
            List<String> keys = ctx.seed();
            Map<String, String> before = new LinkedHashMap<>();
            for (String s : keys) {
                before.put(s, ctx.snapshot(s));
            }
            for (String fmt : new String[]{"json", "csv", "xml", "excel"}) {
                String ext = "excel".equals(fmt) ? "xlsx" : fmt;
                Path file = WORK.resolve("redis_" + fmt + "_" + tag() + "." + ext);
                ShellRedisDataExportHandler export = new ShellRedisDataExportHandler();
                export.setClient(ctx.client);
                export.setDatabase(0);
                export.setPattern(ctx.prefix + "*");
                export.setKeyTypes(Arrays.asList("string", "list", "set", "zset", "hash"));
                export.setRetainTTL(true);
                export.setFileType(fmt);
                export.charset(StandardCharsets.UTF_8.name());
                export.includeTitle(true);
                export.setBatchSize(3);
                export.filePath(file.toString());
                export.doAction();
                final String f = fmt;
                check(REDIS, MATRIX, "redis.export-import." + f, f + " 导出文件非空", () ->
                        isTrue(file.toFile().exists() && file.toFile().length() > 0, f + " 导出文件应非空"));

                ctx.clean();
                ShellRedisDataImportHandler importHandler = new ShellRedisDataImportHandler();
                importHandler.setClient(ctx.client);
                importHandler.setFileType(fmt);
                importHandler.charset(StandardCharsets.UTF_8.name());
                importHandler.setRetainTTL(true);
                if ("excel".equals(fmt) || "csv".equals(fmt)) {
                    importHandler.dataRowStarts(2);
                }
                importHandler.filePath(file.toString());
                importHandler.doAction();
                check(REDIS, MATRIX, "redis.export-import." + f,
                        f + " 往返：全类型键重建且内容一致", () -> {
                            for (Map.Entry<String, String> e : before.entrySet()) {
                                isTrue(ctx.client.exists(0, ctx.k(e.getKey())), f + " 键应重建: " + e.getKey());
                                eq(e.getValue(), ctx.snapshot(e.getKey()), f + " 内容往返不一致: " + e.getKey());
                            }
                        });
                // 为下一格式造数
                if (!"excel".equals(fmt)) {
                    ctx.seed();
                }
            }
        } finally {
            ctx.close();
        }
    }

    @Test
    public void redisTransport() throws Throwable {
        if (!redisUp) return;
        RedisCtx ctx = new RedisCtx().open();
        try {
            ctx.client.set(0, ctx.k("tkey"), "transport-value");
            ShellRedisDataTransportHandler transport = new ShellRedisDataTransportHandler();
            transport.setSourceClient(ctx.client);
            transport.setTargetClient(ctx.client);
            transport.setSourceDatabase(0);
            transport.setTargetDatabase(1);
            transport.setKeyTypes(Arrays.asList("string"));
            transport.setPattern(ctx.prefix + "*");
            transport.setExistsPolicy("overwrite");
            transport.doAction();
            check(REDIS, MATRIX, "redis.transport", "跨库传输后目标库键可读", () -> {
                isTrue(ctx.client.exists(1, ctx.k("tkey")), "目标库应存在传输键");
                eq("transport-value", ctx.client.get(1, ctx.k("tkey")), "目标库键值");
            });
        } finally {
            ctx.close();
        }
    }

    // ==================== Valkey ====================

    private static final class ValkeyCtx {
        ShellValkeyClient client;
        String prefix;

        ValkeyCtx open() {
            this.client = new ShellValkeyClient(valkey(CONNECTS));
            this.client.startDatabase(0);
            this.prefix = "qa:dataflow:valkey:" + tag() + ":";
            return this;
        }

        String k(String s) {
            return prefix + s;
        }

        List<String> seed() {
            List<String> keys = new ArrayList<>();
            client.set(0, k("str"), "中文 😀 <tag>&\"'\n第二行\tTab  ");
            keys.add("str");
            client.set(0, k("json_as_str"), "{\"中文\":\"值\"}");
            keys.add("json_as_str");
            client.lpush(0, k("list"), "a", "中文,逗号", "");
            keys.add("list");
            client.sadd(0, k("set"), "s1", "中文", "a,b");
            keys.add("set");
            Map<String, String> hash = new LinkedHashMap<>();
            hash.put("字段", "值<>&\"'");
            client.hmset(0, k("hash"), hash);
            keys.add("hash");
            client.set(0, k("ttl"), "with-ttl");
            client.expire(0, k("ttl"), 120, null);
            keys.add("ttl");
            return keys;
        }

        String snapshot(String suffix) {
            String key = k(suffix);
            String type = client.type(0, key);
            if (type == null) return null;
            if ("string".equalsIgnoreCase(type)) return "string|" + client.get(0, key);
            if ("hash".equalsIgnoreCase(type)) return "hash|" + client.hget(0, key, "字段");
            return type;
        }

        void clean() {
            for (int db : new int[]{0, 1}) {
                java.util.Set<String> keys = client.allKeys(db, prefix + "*");
                if (keys != null && !keys.isEmpty()) {
                    client.del(db, keys);
                }
            }
        }

        void close() {
            clean();
            client.close();
        }
    }

    @Test
    public void valkeyExportImportAndFormats() throws Throwable {
        if (!valkeyUp) return;
        ValkeyCtx ctx = new ValkeyCtx().open();
        try {
            List<String> keys = ctx.seed();
            Map<String, String> before = new LinkedHashMap<>();
            for (String s : keys) before.put(s, ctx.snapshot(s));
            for (String fmt : new String[]{"json", "csv", "xml"}) {
                Path file = WORK.resolve("valkey_" + fmt + "_" + tag() + "." + fmt);
                ShellValkeyDataExportHandler export = new ShellValkeyDataExportHandler();
                export.setClient(ctx.client);
                export.setDatabase(0);
                export.setPattern(ctx.prefix + "*");
                export.setKeyTypes(Arrays.asList("string", "list", "set", "hash"));
                export.setRetainTTL(true);
                export.setFileType(fmt);
                export.charset(StandardCharsets.UTF_8.name());
                export.includeTitle(true);
                export.setBatchSize(3);
                export.filePath(file.toString());
                final String f = fmt;
                check(VALKEY, MATRIX, "valkey.export-import." + f, f + " 导出无异常且文件非空", () -> {
                    export.doAction();
                    isTrue(file.toFile().exists() && file.toFile().length() > 0, f + " 导出文件应非空");
                });

                ctx.clean();
                ShellValkeyDataImportHandler importHandler = new ShellValkeyDataImportHandler();
                importHandler.setClient(ctx.client);
                importHandler.setFileType(fmt);
                importHandler.charset(StandardCharsets.UTF_8.name());
                importHandler.setRetainTTL(true);
                if ("csv".equals(fmt)) importHandler.dataRowStarts(2);
                importHandler.filePath(file.toString());
                check(VALKEY, MATRIX, "valkey.export-import." + f, f + " 导入无异常", () ->
                        importHandler.doAction());
                check(VALKEY, MATRIX, "valkey.export-import." + f,
                        f + " 往返：全类型键重建且内容一致", () -> {
                            for (Map.Entry<String, String> e : before.entrySet()) {
                                isTrue(ctx.client.exists(0, ctx.k(e.getKey())), f + " 键应重建: " + e.getKey());
                                eq(e.getValue(), ctx.snapshot(e.getKey()), f + " 内容往返不一致: " + e.getKey());
                            }
                        });
                ctx.seed();
            }
        } finally {
            ctx.close();
        }
    }

    @Test
    public void valkeyTransport() throws Throwable {
        if (!valkeyUp) return;
        ValkeyCtx ctx = new ValkeyCtx().open();
        try {
            ctx.client.set(0, ctx.k("tkey"), "transport-value");
            ShellValkeyDataTransportHandler transport = new ShellValkeyDataTransportHandler();
            transport.setSourceClient(ctx.client);
            transport.setTargetClient(ctx.client);
            transport.setSourceDatabase(0);
            transport.setTargetDatabase(1);
            transport.setKeyTypes(Arrays.asList("string"));
            transport.setPattern(ctx.prefix + "*");
            transport.setExistsPolicy("overwrite");
            transport.doAction();
            check(VALKEY, MATRIX, "valkey.transport", "跨库传输后目标库键可读", () -> {
                isTrue(ctx.client.exists(1, ctx.k("tkey")), "目标库应存在传输键");
                eq("transport-value", ctx.client.get(1, ctx.k("tkey")), "目标库键值");
            });
        } finally {
            ctx.close();
        }
    }

    // ==================== Tendis ====================

    private static final class TendisCtx {
        ShellTendisClient client;
        String prefix;

        TendisCtx open() {
            this.client = new ShellTendisClient(tendis(CONNECTS));
            this.client.startDatabase(0);
            this.prefix = "qa:dataflow:tendis:" + tag() + ":";
            return this;
        }

        String k(String s) {
            return prefix + s;
        }

        List<String> seed() {
            List<String> keys = new ArrayList<>();
            client.set(0, k("str"), "中文 😀 <tag>&\"'\n第二行\tTab  ");
            keys.add("str");
            client.set(0, k("json_as_str"), "{\"中文\":\"值\"}");
            keys.add("json_as_str");
            client.lpush(0, k("list"), "a", "中文,逗号", "");
            keys.add("list");
            client.sadd(0, k("set"), "s1", "中文", "a,b");
            keys.add("set");
            Map<String, String> hash = new LinkedHashMap<>();
            hash.put("字段", "值<>&\"'");
            client.hmset(0, k("hash"), hash);
            keys.add("hash");
            client.set(0, k("ttl"), "with-ttl");
            client.expire(0, k("ttl"), 120, null);
            keys.add("ttl");
            return keys;
        }

        String snapshot(String suffix) {
            String key = k(suffix);
            String type = client.type(0, key);
            if (type == null) return null;
            if ("string".equalsIgnoreCase(type)) return "string|" + client.get(0, key);
            if ("hash".equalsIgnoreCase(type)) return "hash|" + client.hget(0, key, "字段");
            return type;
        }

        void clean() {
            for (int db : new int[]{0, 1}) {
                java.util.Set<String> keys = client.allKeys(db, prefix + "*");
                if (keys != null && !keys.isEmpty()) {
                    client.del(db, keys);
                }
            }
        }

        void close() {
            clean();
            client.close();
        }
    }

    @Test
    public void tendisExportImportAndFormats() throws Throwable {
        if (!tendisUp) return;
        TendisCtx ctx = new TendisCtx().open();
        try {
            List<String> keys = ctx.seed();
            Map<String, String> before = new LinkedHashMap<>();
            for (String s : keys) before.put(s, ctx.snapshot(s));
            for (String fmt : new String[]{"json", "csv", "xml", "excel"}) {
                String ext = "excel".equals(fmt) ? "xlsx" : fmt;
                Path file = WORK.resolve("tendis_" + fmt + "_" + tag() + "." + ext);
                ShellTendisDataExportHandler export = new ShellTendisDataExportHandler();
                export.setClient(ctx.client);
                export.setDatabase(0);
                export.setPattern(ctx.prefix + "*");
                export.setKeyTypes(Arrays.asList("string", "list", "set", "zset", "hash"));
                export.setRetainTTL(true);
                export.setFileType(fmt);
                export.charset(StandardCharsets.UTF_8.name());
                export.includeTitle(true);
                export.setBatchSize(3);
                export.filePath(file.toString());
                final String f = fmt;
                check(TENDIS, MATRIX, "tendis.export-import." + f, f + " 导出无异常且文件非空", () -> {
                    export.doAction();
                    isTrue(file.toFile().exists() && file.toFile().length() > 0, f + " 导出文件应非空");
                });

                ctx.clean();
                ShellTendisDataImportHandler importHandler = new ShellTendisDataImportHandler();
                importHandler.setClient(ctx.client);
                importHandler.setFileType(fmt);
                importHandler.charset(StandardCharsets.UTF_8.name());
                importHandler.setRetainTTL(true);
                if ("excel".equals(fmt) || "csv".equals(fmt)) {
                    importHandler.dataRowStarts(2);
                }
                importHandler.filePath(file.toString());
                importHandler.doAction();
                check(TENDIS, MATRIX, "tendis.export-import." + f,
                        f + " 往返：全类型键重建且内容一致", () -> {
                            for (Map.Entry<String, String> e : before.entrySet()) {
                                isTrue(ctx.client.exists(0, ctx.k(e.getKey())), f + " 键应重建: " + e.getKey());
                                eq(e.getValue(), ctx.snapshot(e.getKey()), f + " 内容往返不一致: " + e.getKey());
                            }
                        });
                ctx.seed();
            }
        } finally {
            ctx.close();
        }
    }

    @Test
    public void tendisTransport() throws Throwable {
        if (!tendisUp) return;
        TendisCtx ctx = new TendisCtx().open();
        try {
            ctx.client.set(0, ctx.k("tkey"), "transport-value");
            ShellTendisDataTransportHandler transport = new ShellTendisDataTransportHandler();
            transport.setSourceClient(ctx.client);
            transport.setTargetClient(ctx.client);
            transport.setSourceDatabase(0);
            transport.setTargetDatabase(1);
            transport.setKeyTypes(Arrays.asList("string"));
            transport.setPattern(ctx.prefix + "*");
            transport.setExistsPolicy("overwrite");
            transport.doAction();
            check(TENDIS, MATRIX, "tendis.transport", "跨库传输后目标库键可读", () -> {
                isTrue(ctx.client.exists(1, ctx.k("tkey")), "目标库应存在传输键");
                eq("transport-value", ctx.client.get(1, ctx.k("tkey")), "目标库键值");
            });
        } finally {
            ctx.close();
        }
    }

    // ==================== Garnet ====================

    private static final class GarnetCtx {
        ShellGarnetClient client;
        String prefix;

        GarnetCtx open() {
            this.client = new ShellGarnetClient(garnet(CONNECTS));
            this.client.startDatabase(0);
            this.prefix = "qa:dataflow:garnet:" + tag() + ":";
            return this;
        }

        String k(String s) {
            return prefix + s;
        }

        List<String> seed() {
            List<String> keys = new ArrayList<>();
            client.set(0, k("str"), "中文 😀 <tag>&\"'\n第二行\tTab  ");
            keys.add("str");
            client.set(0, k("json_as_str"), "{\"中文\":\"值\"}");
            keys.add("json_as_str");
            client.lpush(0, k("list"), "a", "中文,逗号", "");
            keys.add("list");
            client.sadd(0, k("set"), "s1", "中文", "a,b");
            keys.add("set");
            Map<String, String> hash = new LinkedHashMap<>();
            hash.put("字段", "值<>&\"'");
            client.hmset(0, k("hash"), hash);
            keys.add("hash");
            client.set(0, k("ttl"), "with-ttl");
            client.expire(0, k("ttl"), 120, null);
            keys.add("ttl");
            return keys;
        }

        String snapshot(String suffix) {
            String key = k(suffix);
            String type = client.type(0, key);
            if (type == null) return null;
            if ("string".equalsIgnoreCase(type)) return "string|" + client.get(0, key);
            if ("hash".equalsIgnoreCase(type)) return "hash|" + client.hget(0, key, "字段");
            return type;
        }

        void clean() {
            for (int db : new int[]{0, 1}) {
                java.util.Set<String> keys = client.allKeys(db, prefix + "*");
                if (keys != null && !keys.isEmpty()) {
                    client.del(db, keys);
                }
            }
        }

        void close() {
            clean();
            client.close();
        }
    }

    @Test
    public void garnetExportImportAndFormats() throws Throwable {
        if (!garnetUp) return;
        GarnetCtx ctx = new GarnetCtx().open();
        try {
            List<String> keys = ctx.seed();
            Map<String, String> before = new LinkedHashMap<>();
            for (String s : keys) before.put(s, ctx.snapshot(s));
            for (String fmt : new String[]{"json", "csv", "xml", "excel"}) {
                String ext = "excel".equals(fmt) ? "xlsx" : fmt;
                Path file = WORK.resolve("garnet_" + fmt + "_" + tag() + "." + ext);
                ShellGarnetDataExportHandler export = new ShellGarnetDataExportHandler();
                export.setClient(ctx.client);
                export.setDatabase(0);
                export.setPattern(ctx.prefix + "*");
                export.setKeyTypes(Arrays.asList("string", "list", "set", "zset", "hash"));
                export.setRetainTTL(true);
                export.setFileType(fmt);
                export.charset(StandardCharsets.UTF_8.name());
                export.includeTitle(true);
                export.setBatchSize(3);
                export.filePath(file.toString());
                final String f = fmt;
                check(GARNET, MATRIX, "garnet.export-import." + f, f + " 导出无异常且文件非空", () -> {
                    export.doAction();
                    isTrue(file.toFile().exists() && file.toFile().length() > 0, f + " 导出文件应非空");
                });

                ctx.clean();
                ShellGarnetDataImportHandler importHandler = new ShellGarnetDataImportHandler();
                importHandler.setClient(ctx.client);
                importHandler.setFileType(fmt);
                importHandler.charset(StandardCharsets.UTF_8.name());
                importHandler.setRetainTTL(true);
                if ("excel".equals(fmt) || "csv".equals(fmt)) {
                    importHandler.dataRowStarts(2);
                }
                importHandler.filePath(file.toString());
                importHandler.doAction();
                check(GARNET, MATRIX, "garnet.export-import." + f,
                        f + " 往返：全类型键重建且内容一致", () -> {
                            for (Map.Entry<String, String> e : before.entrySet()) {
                                isTrue(ctx.client.exists(0, ctx.k(e.getKey())), f + " 键应重建: " + e.getKey());
                                eq(e.getValue(), ctx.snapshot(e.getKey()), f + " 内容往返不一致: " + e.getKey());
                            }
                        });
                ctx.seed();
            }
        } finally {
            ctx.close();
        }
    }

    @Test
    public void garnetTransport() throws Throwable {
        if (!garnetUp) return;
        GarnetCtx ctx = new GarnetCtx().open();
        try {
            ctx.client.set(0, ctx.k("tkey"), "transport-value");
            ShellGarnetDataTransportHandler transport = new ShellGarnetDataTransportHandler();
            transport.setSourceClient(ctx.client);
            transport.setTargetClient(ctx.client);
            transport.setSourceDatabase(0);
            transport.setTargetDatabase(1);
            transport.setKeyTypes(Arrays.asList("string"));
            transport.setPattern(ctx.prefix + "*");
            transport.setExistsPolicy("overwrite");
            transport.doAction();
            check(GARNET, MATRIX, "garnet.transport", "跨库传输后目标库键可读", () -> {
                isTrue(ctx.client.exists(1, ctx.k("tkey")), "目标库应存在传输键");
                eq("transport-value", ctx.client.get(1, ctx.k("tkey")), "目标库键值");
            });
        } finally {
            ctx.close();
        }
    }

    // ==================== KVRocks ====================

    private static final class KVRocksCtx {
        ShellKVRocksClient client;
        String prefix;

        KVRocksCtx open() {
            this.client = new ShellKVRocksClient(kvrocks(CONNECTS));
            this.client.startDatabase(0);
            this.prefix = "qa:dataflow:kvrocks:" + tag() + ":";
            return this;
        }

        String k(String s) {
            return prefix + s;
        }

        List<String> seed() {
            List<String> keys = new ArrayList<>();
            client.set(0, k("str"), "中文 😀 <tag>&\"'\n第二行\tTab  ");
            keys.add("str");
            client.set(0, k("json_as_str"), "{\"中文\":\"值\"}");
            keys.add("json_as_str");
            client.lpush(0, k("list"), "a", "中文,逗号", "");
            keys.add("list");
            client.sadd(0, k("set"), "s1", "中文", "a,b");
            keys.add("set");
            Map<String, String> hash = new LinkedHashMap<>();
            hash.put("字段", "值<>&\"'");
            client.hmset(0, k("hash"), hash);
            keys.add("hash");
            client.set(0, k("ttl"), "with-ttl");
            client.expire(0, k("ttl"), 120, null);
            keys.add("ttl");
            return keys;
        }

        String snapshot(String suffix) {
            String key = k(suffix);
            String type = client.type(0, key);
            if (type == null) return null;
            if ("string".equalsIgnoreCase(type)) return "string|" + client.get(0, key);
            if ("hash".equalsIgnoreCase(type)) return "hash|" + client.hget(0, key, "字段");
            return type;
        }

        void clean() {
            for (int db : new int[]{0, 1}) {
                java.util.Set<String> keys = client.allKeys(db, prefix + "*");
                if (keys != null && !keys.isEmpty()) {
                    client.del(db, keys);
                }
            }
        }

        void close() {
            clean();
            client.close();
        }
    }

    @Test
    public void kvrocksExportImportAndFormats() throws Throwable {
        if (!kvrocksUp) return;
        KVRocksCtx ctx = new KVRocksCtx().open();
        try {
            List<String> keys = ctx.seed();
            Map<String, String> before = new LinkedHashMap<>();
            for (String s : keys) before.put(s, ctx.snapshot(s));
            for (String fmt : new String[]{"json", "csv", "xml", "excel"}) {
                String ext = "excel".equals(fmt) ? "xlsx" : fmt;
                Path file = WORK.resolve("kvrocks_" + fmt + "_" + tag() + "." + ext);
                ShellKVRocksDataExportHandler export = new ShellKVRocksDataExportHandler();
                export.setClient(ctx.client);
                export.setDatabase(0);
                export.setPattern(ctx.prefix + "*");
                export.setKeyTypes(Arrays.asList("string", "list", "set", "zset", "hash"));
                export.setRetainTTL(true);
                export.setFileType(fmt);
                export.charset(StandardCharsets.UTF_8.name());
                export.includeTitle(true);
                export.setBatchSize(3);
                export.filePath(file.toString());
                final String f = fmt;
                check(KVROCKS, MATRIX, "kvrocks.export-import." + f, f + " 导出无异常且文件非空", () -> {
                    export.doAction();
                    isTrue(file.toFile().exists() && file.toFile().length() > 0, f + " 导出文件应非空");
                });

                ctx.clean();
                ShellKVRocksDataImportHandler importHandler = new ShellKVRocksDataImportHandler();
                importHandler.setClient(ctx.client);
                importHandler.setFileType(fmt);
                importHandler.charset(StandardCharsets.UTF_8.name());
                importHandler.setRetainTTL(true);
                if ("excel".equals(fmt) || "csv".equals(fmt)) {
                    importHandler.dataRowStarts(2);
                }
                importHandler.filePath(file.toString());
                importHandler.doAction();
                check(KVROCKS, MATRIX, "kvrocks.export-import." + f,
                        f + " 往返：全类型键重建且内容一致", () -> {
                            for (Map.Entry<String, String> e : before.entrySet()) {
                                isTrue(ctx.client.exists(0, ctx.k(e.getKey())), f + " 键应重建: " + e.getKey());
                                eq(e.getValue(), ctx.snapshot(e.getKey()), f + " 内容往返不一致: " + e.getKey());
                            }
                        });
                ctx.seed();
            }
        } finally {
            ctx.close();
        }
    }

    @Test
    public void kvrocksTransport() throws Throwable {
        if (!kvrocksUp) return;
        KVRocksCtx ctx = new KVRocksCtx().open();
        try {
            ctx.client.set(0, ctx.k("tkey"), "transport-value");
            ShellKVRocksDataTransportHandler transport = new ShellKVRocksDataTransportHandler();
            transport.setSourceClient(ctx.client);
            transport.setTargetClient(ctx.client);
            transport.setSourceDatabase(0);
            transport.setTargetDatabase(1);
            transport.setKeyTypes(Arrays.asList("string"));
            transport.setPattern(ctx.prefix + "*");
            transport.setExistsPolicy("overwrite");
            transport.doAction();
            check(KVROCKS, MATRIX, "kvrocks.transport", "跨库传输后目标库键可读", () -> {
                isTrue(ctx.client.exists(1, ctx.k("tkey")), "目标库应存在传输键");
                eq("transport-value", ctx.client.get(1, ctx.k("tkey")), "目标库键值");
            });
        } finally {
            ctx.close();
        }
    }

    // ==================== ZK ====================

    private static final class ZkCtx {
        ShellZKClient client;
        String root;

        ZkCtx open() {
            this.client = new ShellZKClient(zk(CONNECTS));
            this.client.start(5000);
            this.root = "/qa_dataflow_" + tag();
            return this;
        }

        void close() {
            try {
                if (client != null && client.exists(root)) {
                    client.delete(root, null, true);
                }
            } catch (Exception ignored) {
            }
            if (client != null) client.close();
        }
    }

    @Test
    public void zkExportImportAndAcl() throws Throwable {
        if (!zkUp) return;
        ZkCtx ctx = new ZkCtx().open();
        try {
            Map<String, byte[]> data = new LinkedHashMap<>();
            data.put("chinese", "中文 值<>&".getBytes(StandardCharsets.UTF_8));
            data.put("text-special", "<tag>&\n第二行".getBytes(StandardCharsets.UTF_8));
            data.put("empty", new byte[0]);
            Map<String, String> before = new LinkedHashMap<>();
            for (String fmt : new String[]{"json", "xml", "excel"}) {
                String ns = ctx.root + "/rt_" + fmt;
                ctx.client.createIncludeParents(ns, new byte[0], CreateMode.PERSISTENT);
                for (Map.Entry<String, byte[]> e : data.entrySet()) {
                    ctx.client.createIncludeParents(ns + "/" + e.getKey(), e.getValue(), CreateMode.PERSISTENT);
                }
                before.clear();
                for (String key : data.keySet()) {
                    before.put(key, java.util.Base64.getEncoder().encodeToString(ctx.client.getData(ns + "/" + key)));
                }
                String ext = "excel".equals(fmt) ? "xlsx" : fmt;
                Path file = WORK.resolve("zk_" + fmt + "_" + tag() + "." + ext);
                ShellZKDataExportHandler export = new ShellZKDataExportHandler();
                export.setClient(ctx.client);
                export.setNodePath(ns);
                export.setFileType(fmt);
                export.charset(StandardCharsets.UTF_8.name());
                export.includeTitle(true);
                export.setBatchSize(3);
                export.filePath(file.toString());
                export.doAction();
                final String f = fmt;
                check(ZK, MATRIX, "zk.export-import." + f, f + " 导出文件非空", () ->
                        isTrue(file.toFile().exists() && file.toFile().length() > 0, f + " 导出文件应非空"));

                for (String child : ctx.client.getChildren(ns)) {
                    ctx.client.delete(ns + "/" + child, null, true);
                }
                ShellZKDataImportHandler handler = new ShellZKDataImportHandler();
                handler.setClient(ctx.client);
                handler.setFileType(fmt);
                handler.charset(StandardCharsets.UTF_8.name());
                if ("excel".equals(fmt) || "csv".equals(fmt)) handler.dataRowStarts(2);
                handler.filePath(file.toString());
                handler.doAction();
                check(ZK, MATRIX, "zk.export-import." + f, f + " 往返：子树节点数据一致", () -> {
                    for (Map.Entry<String, String> e : before.entrySet()) {
                        String path = ns + "/" + e.getKey();
                        isTrue(ctx.client.exists(path), f + " 节点应重建: " + path);
                        eq(e.getValue(), java.util.Base64.getEncoder().encodeToString(ctx.client.getData(path)),
                                f + " 数据往返不一致: " + path);
                    }
                });
            }
        } finally {
            ctx.close();
        }
    }

    @Test
    public void zkAclRoundTrip() throws Throwable {
        if (!zkUp) return;
        ZkCtx ctx = new ZkCtx().open();
        try {
            // ACL 导出导入往返
            String ns = ctx.root + "/acl";
            ctx.client.createIncludeParents(ns, new byte[0], CreateMode.PERSISTENT);
            ctx.client.createIncludeParents(ns + "/node", "v".getBytes(StandardCharsets.UTF_8), CreateMode.PERSISTENT);
            List<ACL> digestAcl = Arrays.asList(new ACL(ZooDefs.Perms.ALL,
                    new Id("digest", org.apache.zookeeper.server.auth.DigestAuthenticationProvider
                            .generateDigest("zkdata:secret"))));
            ctx.client.getZooKeeper().addAuthInfo("digest", "zkdata:secret".getBytes(StandardCharsets.UTF_8));
            ctx.client.setACL(ns + "/node", digestAcl);
            Path file = WORK.resolve("zk_acl_" + tag() + ".json");
            ShellZKDataExportHandler export = new ShellZKDataExportHandler();
            export.setClient(ctx.client);
            export.setNodePath(ns);
            export.setFileType("json");
            export.setIncludeACL(true);
            export.charset(StandardCharsets.UTF_8.name());
            export.includeTitle(true);
            export.filePath(file.toString());
            export.doAction();
            ctx.client.delete(ns + "/node");
            ShellZKDataImportHandler handler = new ShellZKDataImportHandler();
            handler.setClient(ctx.client);
            handler.setFileType("json");
            handler.setIncludeACL(true);
            handler.filePath(file.toString());
            handler.doAction();
            check(ZK, MATRIX, "zk.acl", "ACL 随导出导入往返保留", () -> {
                isTrue(ctx.client.exists(ns + "/node"), "ACL 节点应重建");
                eq(ShellZKACLUtil.toAclStr(digestAcl),
                        ShellZKACLUtil.toAclStr(ctx.client.getACL(ns + "/node")),
                        "ACL 字符串往返一致");
            });
        } finally {
            ctx.close();
        }
    }

    @Test
    public void zkTransport() throws Throwable {
        if (!zkUp) return;
        ZkCtx ctx = new ZkCtx().open();
        try {
            byte[] binary = new byte[]{0, 1, 2, (byte) 0xFF, (byte) 0x80, 10, 13, 0};
            String srcRoot = ctx.root + "/transport-src";
            ctx.client.createIncludeParents(srcRoot + "/binary", binary, CreateMode.PERSISTENT);
            ctx.client.createIncludeParents(srcRoot + "/text", "中文内容".getBytes(StandardCharsets.UTF_8), CreateMode.PERSISTENT);

            String targetChroot = ctx.root.substring(1) + "/transport-dst";
            // chroot 根节点必须先在服务端存在，否则 ZooKeeper 连接会被拒绝
            ctx.client.createIncludeParents("/" + targetChroot, new byte[0], CreateMode.PERSISTENT);
            String hostPort = System.getProperty("zk.host", "127.0.0.1:2181");
            try (ChrootZKClient target = new ChrootZKClient(hostPort + "/" + targetChroot)) {
                ShellZKDataTransportHandler transport = new ShellZKDataTransportHandler();
                transport.setSourceClient(ctx.client);
                transport.setTargetClient(target);
                transport.setNodePath(srcRoot);
                transport.setExistsPolicy("0");
                transport.setSourceCharset(StandardCharsets.UTF_8);
                transport.setTargetCharset(StandardCharsets.UTF_8);
                transport.doAction();
                check(ZK, MATRIX, "zk.transport", "跨子树传输：二进制字节级保留 + 文本一致", () -> {
                    isTrue(target.exists(srcRoot + "/binary"), "目标应创建二进制节点");
                    isTrue(java.util.Arrays.equals(binary, target.getData(srcRoot + "/binary")),
                            "二进制数据应字节级保留");
                    eq("中文内容", new String(target.getData(srcRoot + "/text"), StandardCharsets.UTF_8),
                            "文本内容应一致");
                });
            }
            // ZK 导入导出处理器按 charset 把节点字节当文本编解码，非 UTF-8 二进制无法在
            // JSON/CSV/XML/Excel 文件往返中保真（会变成替换字符），这是文本格式固有限制；
            // 二进制字节级保真由上面的 transport 路径覆盖。显式 SKIP，不静默跳过。
            skip(ZK, MATRIX, "zk.binary-text-limit", "导出导入文本格式",
                    "ZK 导入导出按 charset 文本编解码，非 UTF-8 二进制仅能经 transport 保真（已覆盖）");
        } finally {
            ctx.close();
        }
    }

    /** ZK chroot 目标客户端（复用现有 live 测试的成熟实现）。 */
    private static final class ChrootZKClient extends ShellZKClient implements AutoCloseable {
        private final ZooKeeper zooKeeper;

        ChrootZKClient(String connectString) throws Exception {
            super(new ShellConnect());
            this.zooKeeper = new ZooKeeper(connectString, 8000, (Watcher) event -> {
            });
            long deadline = System.currentTimeMillis() + 8000;
            while (this.zooKeeper.getState() != ZooKeeper.States.CONNECTED
                    && System.currentTimeMillis() < deadline) {
                Thread.sleep(50);
            }
            if (this.zooKeeper.getState() != ZooKeeper.States.CONNECTED) {
                throw new IllegalStateException("Failed to connect to target chroot: " + connectString);
            }
        }

        @Override
        public boolean exists(String path) {
            try {
                return this.zooKeeper.exists(path, false) != null;
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }

        @Override
        public Stat checkExists(String path) throws Exception {
            return this.zooKeeper.exists(path, false);
        }

        @Override
        public byte[] getData(String path) throws Exception {
            return this.zooKeeper.getData(path, false, new Stat());
        }

        @Override
        public List<String> getChildren(String path) throws Exception {
            return this.zooKeeper.getChildren(path, false);
        }

        @Override
        public Stat setData(String path, byte[] data) throws Exception {
            return this.zooKeeper.setData(path, data, -1);
        }

        @Override
        public String createIncludeParents(String path, byte[] data, CreateMode createMode) throws Exception {
            String[] parts = path.split("/");
            StringBuilder current = new StringBuilder();
            for (int i = 1; i < parts.length; i++) {
                if (parts[i].isEmpty()) {
                    continue;
                }
                current.append('/').append(parts[i]);
                boolean last = i == parts.length - 1;
                if (!this.exists(current.toString())) {
                    try {
                        this.zooKeeper.create(current.toString(), last ? data : new byte[0],
                                ZooDefs.Ids.OPEN_ACL_UNSAFE,
                                last && createMode != null ? createMode : CreateMode.PERSISTENT);
                    } catch (org.apache.zookeeper.KeeperException.NodeExistsException ignore) {
                    }
                }
            }
            return path;
        }

        @Override
        public void close() {
            try {
                this.zooKeeper.close();
            } catch (Exception ignore) {
            }
            super.close();
        }
    }
}
