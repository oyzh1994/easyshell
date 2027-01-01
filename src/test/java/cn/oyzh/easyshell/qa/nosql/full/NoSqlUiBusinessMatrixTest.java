package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.resp.ShellRespProtocol;

import cn.oyzh.easyshell.util.resp.ShellRespCommandUtil;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.resp.ShellRespDBInfo;
import cn.oyzh.easyshell.dto.zk.ShellZKACL;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.query.zk.ShellZKQueryParam;
import cn.oyzh.easyshell.util.mongo.ShellMongoRecordUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.easyshell.util.zk.ShellZKACLUtil;
import cn.oyzh.easyshell.zk.ShellZKClient;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.ZooDefs;
import org.apache.zookeeper.data.ACL;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.UUID;

import static cn.oyzh.easyshell.qa.nosql.full.NoSqlFullSupport.*;

/**
 * 非 SQL UI 业务矩阵：验证各协议 UI 面板背后的实际业务逻辑。
 *
 * <p>既有四维矩阵覆盖 Client/终端，本矩阵聚焦 UI 层真正调用的工具与 DTO：
 * ZK 权限面板的 ACL 位运算与解析（关联本轮可变 ACL 修复）、
 * Redis/Valkey/Tendis/KVRocks/Garnet 命令补全面板与服务器信息页、Mongo 记录页字段类型与集合识别。
 * 纯逻辑场景无需 FX 弹窗，ZK ACL 做真服务端到端回读。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class NoSqlUiBusinessMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static List<ShellConnect> CONNECTS;

    private static boolean zkAvailable;

    private static final String[] SCENARIOS = {
            "zk.ui.acl-perm-bits", "zk.ui.acl-parse-roundtrip", "zk.ui.acl-dto-flags",
            "zk.ui.acl-check-ip", "zk.ui.query-acl-mutable", "zk.ui.acl-live-create",
            "redis.ui.command-meta", "redis.ui.dbinfo-parse",
            "valkey.ui.command-meta", "valkey.ui.dbinfo-parse",
            "tendis.ui.command-meta", "tendis.ui.dbinfo-parse",
            "garnet.ui.command-meta", "garnet.ui.dbinfo-parse",
            "kvrocks.ui.command-meta", "kvrocks.ui.dbinfo-parse",
            "mongo.ui.value-type", "mongo.ui.collection-bucket", "mongo.ui.id-value",
            "mongo.ui.column-copy"
    };

    @BeforeClass
    public static void setUp() throws Exception {
        CONNECTS = loadExports();
        zkAvailable = reachable(System.getProperty("zk.host", "127.0.0.1:2181"));
        if (!zkAvailable) {
            skip(ZK, MATRIX, "zk.ui.acl-live-create", "connection", "ZK 端点不可达");
        }
    }

    @AfterClass
    public static void finish() {
        finishMatrix("非 SQL UI 业务矩阵", MATRIX);
    }

    // ---------------- ZK：权限面板背后的 ACL 逻辑 ----------------

    @Test
    public void zkAclPermBits() {
        check(ZK, MATRIX, "zk.ui.acl-perm-bits", "权限位双向转换 awrcd / 大小写 / 非法值", () -> {
            int all = ShellZKACLUtil.toPermInt("awrcd");
            eq(31, all, "awrcd = ADMIN|WRITE|READ|CREATE|DELETE = 31");
            eq("adcwr", ShellZKACLUtil.toPermStr(all), "31 反解按位序 adcwr");
            eq(3, ShellZKACLUtil.toPermInt("rw"), "rw = READ|WRITE = 3");
            eq("wr", ShellZKACLUtil.toPermStr(3), "3 反解为 wr（按 awrcd 位序）");
            eq(ShellZKACLUtil.toPermInt("AWRCd"), all, "大小写不敏感");
            expectThrows("非法字符应抛异常",
                    () -> ShellZKACLUtil.toPermInt("xyz"));
        });
    }

    @Test
    public void zkAclParseRoundtrip() {
        check(ZK, MATRIX, "zk.ui.acl-parse-roundtrip", "ACL 字符串解析与序列化往返", () -> {
            List<ACL> world = ShellZKACLUtil.parseAcl("world:anyone:cdrwa");
            eq(1, world.size(), "world ACL 数量");
            eq("world", world.get(0).getId().getScheme(), "scheme=world");
            eq("world:anyone:adcwr", ShellZKACLUtil.toAclStr(world), "world ACL 序列化往返");

            List<ACL> digest = ShellZKACLUtil.parseAcl("digest:admin:secret:rw");
            eq(1, digest.size(), "digest ACL 数量");
            eq("digest", digest.get(0).getId().getScheme(), "scheme=digest");
            eq("admin:secret", digest.get(0).getId().getId(), "digest id 保留用户名:口令");
            eq(3, digest.get(0).getPerms(), "digest rw 权限位=3");

            List<ACL> ip = ShellZKACLUtil.parseAcl("ip:127.0.0.1:r");
            eq("ip", ip.get(0).getId().getScheme(), "scheme=ip");
            eq(1, ip.get(0).getPerms(), "ip r 权限位=1");
        });
    }

    @Test
    public void zkAclDtoFlags() {
        check(ZK, MATRIX, "zk.ui.acl-dto-flags", "ACL DTO 权限判定（UI 只读/摘要标识）", () -> {
            ShellZKACL world = new ShellZKACL(ShellZKACLUtil.parseAcl("world:anyone:rw").get(0));
            org.junit.Assert.assertTrue("world 标识", world.isWorldACL());
            org.junit.Assert.assertTrue("有读权限", world.hasReadPerm());
            org.junit.Assert.assertTrue("有写权限", world.hasWritePerm());
            org.junit.Assert.assertFalse("无管理权限", world.hasAdminPerm());

            ShellZKACL digest = new ShellZKACL(ShellZKACLUtil.parseAcl("digest:alice:pwd:r").get(0));
            org.junit.Assert.assertTrue("digest 标识", digest.isDigestACL());
            eq("alice", digest.digestUser(), "摘要用户名解析");
            org.junit.Assert.assertTrue("受限权限标识", digest.isReadOnly() || !digest.hasWritePerm());
        });
    }

    @Test
    public void zkAclCheckIp() {
        check(ZK, MATRIX, "zk.ui.acl-check-ip", "IP ACL 校验（合法/非法/CIDR）", () -> {
            ShellZKACLUtil.checkIP("127.0.0.1");
            ShellZKACLUtil.checkIP("10.0.0.0/8");
            expectThrows("非法 IPv4 应抛异常", () -> ShellZKACLUtil.checkIP("999.1.1.1"));
        });
    }

    @Test
    public void zkQueryAclMutable() {
        check(ZK, MATRIX, "zk.ui.query-acl-mutable", "query getACL 返回可变列表（ZK 3.10 NPE 修复）", () -> {
            ShellZKQueryParam param = new ShellZKQueryParam();
            param.setContent("create /qa-ui-mutable data world:anyone:rw");
            List<ACL> acl = param.getACL();
            org.junit.Assert.assertFalse("ACL 非空", acl.isEmpty());
            // 关键：不可变 List.of 会在 contains(null) 抛 NPE；可变列表正常
            org.junit.Assert.assertFalse("可变列表 contains(null) 不抛异常", acl.contains(null));
            acl.add(0, ZooDefs.Ids.OPEN_ACL_UNSAFE.get(0));
            eq(2, acl.size(), "ACL 列表可插入（可变）");
        });
    }

    @Test
    public void zkAclLiveCreate() {
        Assume.assumeTrue("ZK 不可达", zkAvailable);
        check(ZK, MATRIX, "zk.ui.acl-live-create", "UI ACL 解析结果真服务建节点并回读", () -> {
            ShellZKClient client = new ShellZKClient(zk(CONNECTS));
            client.start(5000);
            String path = "/qa-ui-acl-" + UUID.randomUUID();
            try {
                List<ACL> acl = ShellZKACLUtil.parseAcl("world:anyone:rw");
                // 用可变列表走真实 create（ZK 3.10 validateACL contains(null)）
                java.util.List<ACL> mutable = new java.util.ArrayList<>(acl);
                client.create(path, "ui-acl".getBytes(), mutable, null, CreateMode.PERSISTENT, false);
                List<ACL> readBack = client.getACL(path);
                eq(1, readBack.size(), "回读 ACL 数量");
                eq(3, readBack.get(0).getPerms(), "回读 rw 权限位=3");
                eq("world", readBack.get(0).getId().getScheme(), "回读 scheme=world");
            } finally {
                try {
                    client.delete(path, null, true);
                } catch (Exception ignored) {
                }
                client.close();
            }
        });
    }

    private static void expectThrows(String message, ThrowingRunnable body) {
        boolean threw = false;
        try {
            body.run();
        } catch (Throwable ex) {
            threw = true;
        }
        org.junit.Assert.assertTrue(message, threw);
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Throwable;
    }

    // ---------------- Redis：命令补全面板 + 服务器信息页 ----------------

    @Test
    public void redisUiCommandMeta() {
        check(REDIS, MATRIX, "redis.ui.command-meta", "命令元数据（补全/说明/参数/可用性）", () -> {
            org.junit.Assert.assertNotNull("GET 命令存在", ShellRespCommandUtil.getCommand(ShellRespProtocol.REDIS, "GET"));
            org.junit.Assert.assertNotNull("GET 命令存在（小写）", ShellRespCommandUtil.getCommand(ShellRespProtocol.REDIS, "get"));
            org.junit.Assert.assertFalse("命令总数非空", ShellRespCommandUtil.getCommands(ShellRespProtocol.REDIS).isEmpty());
            org.junit.Assert.assertNull("未知命令返回 null", ShellRespCommandUtil.getCommand(ShellRespProtocol.REDIS, "__QA_UNKNOWN__"));
            eq("", ShellRespCommandUtil.getCommandDesc(ShellRespProtocol.REDIS, "__QA_UNKNOWN__"), "未知命令说明为空串");
            org.junit.Assert.assertNotNull("GET 说明", ShellRespCommandUtil.getCommand(ShellRespProtocol.REDIS, "GET").getDesc());
        });
    }

    @Test
    public void redisUiDbInfoParse() {
        check(REDIS, MATRIX, "redis.ui.dbinfo-parse", "服务器信息页 db 统计解析", () -> {
            ShellRespDBInfo info = ShellRespDBInfo.parse("db0:keys=12,expires=3,avg_ttl=500");
            eq(0, info.getIndex(), "db 索引");
            eq(12, info.getKeys(), "keys 数");
            eq(3, info.getExpires(), "expires 数");
            org.junit.Assert.assertEquals("avg_ttl", 500.0, info.getAvgTTL(), 0.0001);
        });
    }

    // ---------------- Valkey：命令补全面板 + 服务器信息页 ----------------

    @Test
    public void valkeyUiCommandMeta() {
        check(VALKEY, MATRIX, "valkey.ui.command-meta", "命令元数据（补全/说明/参数/可用性）", () -> {
            org.junit.Assert.assertNotNull("GET 命令存在", ShellRespCommandUtil.getCommand(ShellRespProtocol.VALKEY, "GET"));
            org.junit.Assert.assertFalse("命令总数非空", ShellRespCommandUtil.getCommands(ShellRespProtocol.VALKEY).isEmpty());
            org.junit.Assert.assertNull("未知命令返回 null", ShellRespCommandUtil.getCommand(ShellRespProtocol.VALKEY, "__QA_UNKNOWN__"));
            eq("", ShellRespCommandUtil.getCommandArgs(ShellRespProtocol.VALKEY, "__QA_UNKNOWN__"), "未知命令参数为空串");
        });
    }

    @Test
    public void valkeyUiDbInfoParse() {
        check(VALKEY, MATRIX, "valkey.ui.dbinfo-parse", "服务器信息页 db 统计解析", () -> {
            ShellRespDBInfo info = ShellRespDBInfo.parse("db2:keys=7,expires=1,avg_ttl=88");
            eq(2, info.getIndex(), "db 索引");
            eq(7, info.getKeys(), "keys 数");
            eq(1, info.getExpires(), "expires 数");
        });
    }

    // ---------------- Tendis：命令补全面板 + 服务器信息页 ----------------

    @Test
    public void tendisUiCommandMeta() {
        check(TENDIS, MATRIX, "tendis.ui.command-meta", "命令元数据（补全/说明/参数/可用性）", () -> {
            org.junit.Assert.assertNotNull("GET 命令存在", ShellRespCommandUtil.getCommand(ShellRespProtocol.TENDIS, "GET"));
            org.junit.Assert.assertFalse("命令总数非空", ShellRespCommandUtil.getCommands(ShellRespProtocol.TENDIS).isEmpty());
            org.junit.Assert.assertNull("未知命令返回 null", ShellRespCommandUtil.getCommand(ShellRespProtocol.TENDIS, "__QA_UNKNOWN__"));
            eq("", ShellRespCommandUtil.getCommandArgs(ShellRespProtocol.TENDIS, "__QA_UNKNOWN__"), "未知命令参数为空串");
            eq("99.0.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.TENDIS, "MOVE").getAvailable(), "MOVE 在 Tendis 中标记为不可用");
            eq("2.8.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.TENDIS, "PFADD").getAvailable(), "PFADD 对 Tendis 2.8.0 可用");
        });
    }

    @Test
    public void tendisUiDbInfoParse() {
        check(TENDIS, MATRIX, "tendis.ui.dbinfo-parse", "服务器信息页 db 统计解析", () -> {
            ShellRespDBInfo info = ShellRespDBInfo.parse("db0:keys=3,expires=0,avg_ttl=0");
            eq(0, info.getIndex(), "db 索引");
            eq(3, info.getKeys(), "keys 数");
            eq(0, info.getExpires(), "expires 数");
        });
    }

    // ---------------- Garnet：命令补全面板 + 服务器信息页 ----------------

    @Test
    public void garnetUiCommandMeta() {
        check(GARNET, MATRIX, "garnet.ui.command-meta", "命令元数据（补全/说明/参数/可用性）", () -> {
            org.junit.Assert.assertNotNull("GET 命令存在", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "GET"));
            org.junit.Assert.assertNotNull("get 命令大小写不敏感", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "get"));
            org.junit.Assert.assertFalse("命令总数非空", ShellRespCommandUtil.getCommands(ShellRespProtocol.GARNET).isEmpty());
            org.junit.Assert.assertNull("未知命令返回 null", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "__QA_UNKNOWN__"));
            eq("", ShellRespCommandUtil.getCommandArgs(ShellRespProtocol.GARNET, "__QA_UNKNOWN__"), "未知命令参数为空串");
            eq("99.0.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "MOVE").getAvailable(), "Garnet 不支持 MOVE，标记为不可用");
            eq("99.0.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "COPY").getAvailable(), "Garnet 不支持 COPY，标记为不可用");
            eq("99.0.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "XADD").getAvailable(), "Garnet 不支持 Stream，XADD 标记为不可用");
            eq("2.8.9", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "PFADD").getAvailable(), "PFADD 可用");
            eq("3.2.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "GEOADD").getAvailable(), "GEOADD 可用");
            eq("2.6.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.GARNET, "EVAL").getAvailable(), "EVAL 在启用 Lua 的 Garnet 中可用");
        });
    }

    @Test
    public void garnetUiDbInfoParse() {
        check(GARNET, MATRIX, "garnet.ui.dbinfo-parse", "服务器信息页 db 统计解析", () -> {
            ShellRespDBInfo info = ShellRespDBInfo.parse("db0:keys=8,expires=2,avg_ttl=120");
            eq(0, info.getIndex(), "db 索引");
            eq(8, info.getKeys(), "keys 数");
            eq(2, info.getExpires(), "expires 数");
            org.junit.Assert.assertEquals("avg_ttl", 120.0, info.getAvgTTL(), 0.0001);
        });
    }

    // ---------------- KVRocks：命令补全面板 + 服务器信息页 ----------------

    @Test
    public void kvrocksUiCommandMeta() {
        check(KVROCKS, MATRIX, "kvrocks.ui.command-meta", "命令元数据（补全/说明/参数/可用性）", () -> {
            org.junit.Assert.assertNotNull("GET 命令存在", ShellRespCommandUtil.getCommand(ShellRespProtocol.KVROCKS, "GET"));
            org.junit.Assert.assertFalse("命令总数非空", ShellRespCommandUtil.getCommands(ShellRespProtocol.KVROCKS).isEmpty());
            org.junit.Assert.assertNull("未知命令返回 null", ShellRespCommandUtil.getCommand(ShellRespProtocol.KVROCKS, "__QA_UNKNOWN__"));
            eq("", ShellRespCommandUtil.getCommandArgs(ShellRespProtocol.KVROCKS, "__QA_UNKNOWN__"), "未知命令参数为空串");
            eq("99.0.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.KVROCKS, "MOVE").getAvailable(), "KVRocks 2.17 MOVE 实际不迁移，按不可用标记");
            eq("6.2.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.KVROCKS, "COPY").getAvailable(), "COPY 在 KVRocks 中可用");
            eq("2.8.9", ShellRespCommandUtil.getCommand(ShellRespProtocol.KVROCKS, "PFADD").getAvailable(), "PFADD 在 KVRocks 中可用");
            eq("99.0.0", ShellRespCommandUtil.getCommand(ShellRespProtocol.KVROCKS, "ACL").getAvailable(), "ACL 在 KVRocks 中标记为不可用");
        });
    }

    @Test
    public void kvrocksUiDbInfoParse() {
        check(KVROCKS, MATRIX, "kvrocks.ui.dbinfo-parse", "服务器信息页 db 统计解析（兼容 KVRocks 扩展字段）", () -> {
            ShellRespDBInfo info = ShellRespDBInfo.parse("db0:keys=3,expires=1,avg_ttl=88,expired=0");
            eq(0, info.getIndex(), "db 索引");
            eq(3, info.getKeys(), "keys 数");
            eq(1, info.getExpires(), "expires 数");
        });
    }

    // ---------------- Mongo：记录页字段类型 + 集合/存储桶识别 ----------------

    @Test
    public void mongoUiValueType() {
        check(MONGO, MATRIX, "mongo.ui.value-type", "记录页字段类型判定", () -> {
            eq("int", ShellMongoUtil.getType(1), "Integer → int");
            eq("long", ShellMongoUtil.getType(1L), "Long → long");
            eq("double", ShellMongoUtil.getType(1.5d), "Double → double");
            eq("string", ShellMongoUtil.getType("x"), "String → string");
            eq("boolean", ShellMongoUtil.getType(true), "Boolean → boolean");
            eq("list", ShellMongoUtil.getType(java.util.List.of(1, 2)), "List → list");
            eq("object", ShellMongoUtil.getType(new Document("k", "v")), "Document → object");
            eq("objectid", ShellMongoUtil.getType(new ObjectId()), "ObjectId → objectid");
            eq("binary", ShellMongoUtil.getType(new byte[]{1, 2}), "byte[] → binary");
            org.junit.Assert.assertTrue("Document 是复合类型", ShellMongoUtil.isPrimaryType(new Document("k", "v")));
            org.junit.Assert.assertFalse("string 非复合类型", ShellMongoUtil.isPrimaryType("x"));
        });
    }

    @Test
    public void mongoUiCollectionBucket() {
        check(MONGO, MATRIX, "mongo.ui.collection-bucket", "集合/存储桶识别", () -> {
            org.junit.Assert.assertTrue("普通集合", ShellMongoRecordUtil.isCollection("orders"));
            org.junit.Assert.assertFalse(".files 非集合", ShellMongoRecordUtil.isCollection("photos.files"));
            org.junit.Assert.assertFalse("system. 非集合", ShellMongoRecordUtil.isCollection("system.js"));
            org.junit.Assert.assertTrue(".files 是存储桶", ShellMongoRecordUtil.isBucket("photos.files"));
            org.junit.Assert.assertFalse(".chunks 非存储桶", ShellMongoRecordUtil.isBucket("photos.chunks"));
        });
    }

    @Test
    public void mongoUiIdValue() {
        check(MONGO, MATRIX, "mongo.ui.id-value", "_id 展示值格式化", () -> {
            ObjectId id = new ObjectId();
            eq(id.toHexString(), ShellMongoRecordUtil.idValue(id), "ObjectId → 十六进制串");
            eq(null, ShellMongoRecordUtil.idValue(null), "null → null");
            eq("abc", ShellMongoRecordUtil.idValue("abc"), "字符串原样");
        });
    }

    @Test
    public void mongoUiColumnCopy() {
        check(MONGO, MATRIX, "mongo.ui.column-copy", "记录表格列复制保留 name/type/库表/别名", () -> {
            MongoColumn source = new MongoColumn("_id");
            source.setType("objectid");
            source.setDbName("demo_complex");
            source.setTableName("complex_types");
            source.setAliasName("主键");

            MongoColumn copy = new MongoColumn();
            copy.copy(source);

            // UI updateColumns 用 copy 构建表格列；name 丢失会让 getProperty(null) 取不到值，
            // 表现为“共 N 条”但整表空白，新增记录 _idColumn() 也为 null。
            eq("_id", copy.getName(), "列名被复制");
            eq("objectid", copy.getType(), "列类型被复制");
            eq("demo_complex", copy.getDbName(), "库名被复制");
            eq("complex_types", copy.getTableName(), "集合名被复制");
            eq("主键", copy.getAliasName(), "别名被复制");
        });
    }
}
