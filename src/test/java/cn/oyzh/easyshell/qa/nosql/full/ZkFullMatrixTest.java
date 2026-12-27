package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.zk.ShellZKHistoryData;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.query.zk.ShellZKQueryParam;
import cn.oyzh.easyshell.query.zk.ShellZKQueryResult;
import cn.oyzh.easyshell.terminal.zk2.ZKTerminalPane;
import cn.oyzh.easyshell.util.zk.ShellZKACLUtil;
import cn.oyzh.easyshell.util.zk.ShellZKDataUtil;
import cn.oyzh.easyshell.zk.ShellZKClient;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.KeeperException;
import org.apache.zookeeper.ZooDefs;
import org.apache.zookeeper.data.ACL;
import org.apache.zookeeper.data.Stat;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.nosql.full.NoSqlFullSupport.*;

/**
 * ZooKeeper 完整矩阵：终端 → 数据 → 查询 → 业务 四维覆盖真实 ZK 服务。
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ZkFullMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static List<ShellConnect> CONNECTS;

    private static boolean available;

    private static final String[] SCENARIOS = {
            "terminal.eval-crud", "terminal.eval-metadata", "terminal.pane-name",
            "data.node-crud", "data.hierarchy", "data.ephemeral-sequential", "data.versioned-binary",
            "query.get-set", "query.ls-stat", "query.create-delete", "query.unsupported",
            "biz.conn-metadata", "biz.acl", "biz.quota", "biz.history", "biz.fork-client",
            "biz.four-letter"
    };

    @BeforeClass
    public static void setUp() throws Exception {
        ensureFx();
        CONNECTS = loadExports();
        available = reachable(System.getProperty("zk.host", "127.0.0.1:2181"));
        if (!available) {
            for (String s : SCENARIOS) {
                skip(ZK, MATRIX, s, "connection", "ZK 端点不可达");
            }
        }
    }

    @AfterClass
    public static void finish() {
        finishMatrix("ZK 完整矩阵", MATRIX);
    }

    private static ShellZKClient open() {
        Assume.assumeTrue("ZK 不可达", available);
        ShellZKClient client = new ShellZKClient(zk(CONNECTS));
        client.start(5000);
        return client;
    }

    private static String root(ShellZKClient client) throws Exception {
        String path = "/qa-zk-full-" + UUID.randomUUID();
        client.createIncludeParents(path, new byte[0], CreateMode.PERSISTENT);
        return path;
    }

    private static void deleteTree(ShellZKClient client, String path) {
        try {
            if (client.exists(path)) {
                client.delete(path, null, true);
            }
        } catch (Exception ignored) {
        }
    }

    // ==================== 终端维度 ====================

    @Test
    public void terminalEvalCrud() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        String node = root + "/t";
        try {
            String out = eval(() -> {
                ZKTerminalPane pane = new ZKTerminalPane();
                pane.init(client);
                TerminalExecuteResult c = pane.eval("create " + node + " zkfull-value");
                if (c == null || c.getException() != null) {
                    throw new AssertionError("create 失败", c == null ? null : c.getException());
                }
                return pane.eval("get " + node);
            });
            check(ZK, MATRIX, "terminal.eval-crud", "终端 eval create/get 回读真值",
                    () -> org.junit.Assert.assertTrue("终端应回读 zkfull-value: " + out, out.contains("zkfull-value")));
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void terminalEvalMetadata() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        try {
            String out = eval(() -> {
                ZKTerminalPane pane = new ZKTerminalPane();
                pane.init(client);
                return pane.eval("ls " + root);
            });
            check(ZK, MATRIX, "terminal.eval-metadata", "终端 eval ls 元数据命令",
                    () -> org.junit.Assert.assertTrue("终端 ls 应有输出", out != null));
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void terminalPaneName() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        try {
            String name = runOnFx(() -> new ZKTerminalPane().terminalName());
            check(ZK, MATRIX, "terminal.pane-name", "终端面板可构造且有名称",
                    () -> org.junit.Assert.assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.close();
        }
    }

    // ==================== 数据维度 ====================

    @Test
    public void dataNodeCrud() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        String node = root + "/a";
        try {
            check(ZK, MATRIX, "data.node-crud", "create/exists/getData/setData/delete", () -> {
                eq(node, client.create(node, "v1", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false), "create");
                org.junit.Assert.assertTrue("exists", client.exists(node));
                eq("v1", client.getDataString(node), "getDataString");
                org.junit.Assert.assertNotNull("setData", client.setData(node, "v2"));
                eq("v2", client.getDataString(node), "更新后回读 v2");
                client.delete(node);
                org.junit.Assert.assertFalse("删除后不存在", client.exists(node));
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void dataHierarchy() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        try {
            check(ZK, MATRIX, "data.hierarchy", "多层子节点与 getChildren", () -> {
                client.createIncludeParents(root + "/c1/g1", "1".getBytes(), CreateMode.PERSISTENT);
                client.createIncludeParents(root + "/c2/g2", "2".getBytes(), CreateMode.PERSISTENT);
                List<String> children = client.getChildren(root);
                org.junit.Assert.assertTrue("含 c1", children.contains("c1"));
                org.junit.Assert.assertTrue("含 c2", children.contains("c2"));
                eq(2, children.size(), "子节点数 2");
                org.junit.Assert.assertTrue("孙节点存在", client.exists(root + "/c1/g1"));
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void dataEphemeralSequential() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        try {
            check(ZK, MATRIX, "data.ephemeral-sequential", "临时/顺序/容器节点语义", () -> {
                String eph = client.create(root + "/e", "e", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL, false);
                Stat ephStat = client.checkExists(eph);
                org.junit.Assert.assertTrue("临时节点标记", ephStat != null && ephStat.getEphemeralOwner() != 0);
                String c = client.create(root + "/c", "c", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.CONTAINER, false);
                org.junit.Assert.assertTrue("容器节点存在", client.exists(c));
                String s1 = client.create(root + "/s-", "s", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT_SEQUENTIAL, false);
                String s2 = client.create(root + "/s-", "s", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT_SEQUENTIAL, false);
                org.junit.Assert.assertFalse("顺序路径不同", s1.equals(s2));
                org.junit.Assert.assertTrue("顺序自增", s2.compareTo(s1) > 0);
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void dataVersionedBinary() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        String node = root + "/bin";
        byte[] raw = new byte[]{0, 1, 2, (byte) 0xFF, (byte) 0x80, 10, 13, 9, 0};
        try {
            check(ZK, MATRIX, "data.versioned-binary", "带 version 更新 + 二进制回读 + 陈旧版本拒绝", () -> {
                client.create(node, raw, ZooDefs.Ids.OPEN_ACL_UNSAFE, null, CreateMode.PERSISTENT, false);
                org.junit.Assert.assertArrayEquals("二进制逐字节一致", raw, client.getData(node));
                int version = client.checkExists(node).getVersion();
                org.junit.Assert.assertNotNull("版本匹配更新", client.setData(node, "中文😀".getBytes(StandardCharsets.UTF_8), version));
                eq("中文😀", client.getDataString(node), "Unicode 回读");
                try {
                    client.setData(node, "stale".getBytes(StandardCharsets.UTF_8), version);
                    throw new AssertionError("陈旧版本应被拒绝");
                } catch (KeeperException.BadVersionException expected) {
                    // 预期：版本冲突
                }
                eq("中文😀", client.getDataString(node), "被拒更新不应改数据");
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    // ==================== 查询维度 ====================

    @Test
    public void queryGetSet() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        String node = root + "/q";
        try {
            check(ZK, MATRIX, "query.get-set", "query() create/get/set 命令回读", () -> {
                ShellZKQueryParam c = new ShellZKQueryParam();
                c.setContent("create " + node + " qv");
                ShellZKQueryResult cr = client.query(c);
                org.junit.Assert.assertTrue("create 查询成功: " + cr.getMessage(), cr.isSuccess());
                ShellZKQueryParam g = new ShellZKQueryParam();
                g.setContent("get " + node);
                ShellZKQueryResult gr = client.query(g);
                org.junit.Assert.assertTrue("get 查询成功", gr.isSuccess());
                eq("qv", new String(gr.asData(), StandardCharsets.UTF_8), "get 回读");
                ShellZKQueryParam s = new ShellZKQueryParam();
                s.setContent("set " + node + " qv2");
                org.junit.Assert.assertTrue("set 查询成功", client.query(s).isSuccess());
                eq("qv2", client.getDataString(node), "set 后回读");
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void queryLsStat() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        try {
            check(ZK, MATRIX, "query.ls-stat", "query() ls/stat 返回节点与 stat", () -> {
                client.create(root + "/n", "v", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false);
                ShellZKQueryParam ls = new ShellZKQueryParam();
                ls.setContent("ls " + root);
                ShellZKQueryResult lr = client.query(ls);
                org.junit.Assert.assertTrue("ls 查询成功", lr.isSuccess());
                org.junit.Assert.assertTrue("ls 含 n", lr.asNode().contains("n"));
                ShellZKQueryParam stat = new ShellZKQueryParam();
                stat.setContent("stat " + root);
                ShellZKQueryResult sr = client.query(stat);
                org.junit.Assert.assertTrue("stat 查询成功", sr.isSuccess());
                org.junit.Assert.assertNotNull("stat 带 Stat", sr.getStat());
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void queryCreateDelete() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        String node = root + "/cd";
        try {
            check(ZK, MATRIX, "query.create-delete", "query() create -e 与 delete 命令", () -> {
                ShellZKQueryParam c = new ShellZKQueryParam();
                c.setContent("create -e " + node + " tmp");
                ShellZKQueryResult cr = client.query(c);
                org.junit.Assert.assertTrue("create -e 查询成功: " + cr.getMessage(), cr.isSuccess());
                Stat st = client.checkExists(node);
                org.junit.Assert.assertTrue("临时节点", st != null && st.getEphemeralOwner() != 0);
                ShellZKQueryParam d = new ShellZKQueryParam();
                d.setContent("delete " + node);
                org.junit.Assert.assertTrue("delete 查询成功", client.query(d).isSuccess());
                org.junit.Assert.assertFalse("删除后不存在", client.exists(node));
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void queryUnsupported() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        try {
            check(ZK, MATRIX, "query.unsupported", "无法识别命令 query 返回 success=false", () -> {
                ShellZKQueryParam p = new ShellZKQueryParam();
                p.setContent("definitely_not_a_zk_command arg");
                ShellZKQueryResult r = client.query(p);
                org.junit.Assert.assertFalse("未知命令应失败", r.isSuccess());
                org.junit.Assert.assertTrue("失败带消息", r.getMessage() != null && !r.getMessage().isBlank());
            });
        } finally {
            client.close();
        }
    }

    // ==================== 业务维度 ====================

    @Test
    public void bizConnMetadata() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        try {
            check(ZK, MATRIX, "biz.conn-metadata", "连接状态/会话 ID/connectName", () -> {
                org.junit.Assert.assertTrue("已连接", client.isConnected());
                org.junit.Assert.assertTrue("会话 ID 非 0", client.getZooKeeper().getSessionId() != 0);
                org.junit.Assert.assertTrue("connectName 非空", client.connectName() != null && !client.connectName().isBlank());
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void bizAcl() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        try {
            check(ZK, MATRIX, "biz.acl", "ACL 解析/回读/设置", () -> {
                List<ACL> parsed = ShellZKACLUtil.parseAcl("world:anyone:cdrwa");
                org.junit.Assert.assertFalse("ACL 解析非空", parsed.isEmpty());
                List<ACL> acls = client.getACL(root);
                org.junit.Assert.assertFalse("ACL 回读非空", acls == null || acls.isEmpty());
                org.junit.Assert.assertNotNull("setACL 返回 Stat", client.setACL(root, ZooDefs.Ids.OPEN_ACL_UNSAFE));
                eq(ZooDefs.Ids.OPEN_ACL_UNSAFE.size(), client.getACL(root).size(), "ACL 数量一致");
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void bizQuota() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String root = root(client);
        try {
            check(ZK, MATRIX, "biz.quota", "createQuota/listQuota/delQuota", () -> {
                org.junit.Assert.assertTrue("createQuota", client.createQuota(root, 1024, 10));
                org.junit.Assert.assertNotNull("listQuota", client.listQuota(root));
                org.junit.Assert.assertTrue("delQuota", client.delQuota(root, true, true));
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    @Test
    public void bizHistory() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        String path = "/qa-zk-full-hist-" + suffix();
        try {
            check(ZK, MATRIX, "biz.history", "ShellZKDataUtil addHistory/listHistory/getHistory/deleteHistory", () -> {
                ShellZKDataUtil.addHistory(path, "中文😀hist".getBytes(StandardCharsets.UTF_8), client);
                List<ShellZKHistoryData> list = ShellZKDataUtil.listHistory(path, client);
                org.junit.Assert.assertFalse("历史非空", list.isEmpty());
                long saveTime = list.getFirst().getSaveTime();
                byte[] data = ShellZKDataUtil.getHistory(path, saveTime, client);
                eq("中文😀hist", new String(data, StandardCharsets.UTF_8), "历史数据回读");
                org.junit.Assert.assertTrue("删除历史", ShellZKDataUtil.deleteHistory(path, saveTime, client));
                org.junit.Assert.assertTrue("删空后无历史", ShellZKDataUtil.deleteHistory(path, client));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void bizForkClient() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        final ShellZKClient[] holder = new ShellZKClient[1];
        try {
            check(ZK, MATRIX, "biz.fork-client", "forkClient 独立会话可用", () -> {
                ShellZKClient fork = client.forkClient();
                holder[0] = fork;
                org.junit.Assert.assertTrue("分支客户端已连接", fork.isConnected());
                org.junit.Assert.assertTrue("分支会话 ID 不同",
                        fork.getZooKeeper().getSessionId() != client.getZooKeeper().getSessionId());
                org.junit.Assert.assertTrue("分支根目录可读", fork.exists("/"));
            });
        } finally {
            if (holder[0] != null) holder[0].close();
            client.close();
        }
    }

    @Test
    public void bizFourLetter() throws Throwable {
        if (!available) return;
        ShellZKClient client = open();
        try {
            String conf = client.conf();
            String stat = client.stat();
            boolean usable = (conf != null && !conf.isBlank() && !conf.toLowerCase().contains("whitelist"))
                    || (stat != null && !stat.isBlank() && !stat.toLowerCase().contains("whitelist"));
            if (!usable) {
                skip(ZK, MATRIX, "biz.four-letter", "capability", "四字命令被服务端白名单限制");
                return;
            }
            check(ZK, MATRIX, "biz.four-letter", "conf/stat 四字命令回读", () -> {
                org.junit.Assert.assertTrue("conf 有内容", conf != null && conf.contains("="));
                org.junit.Assert.assertNotNull("stat 非 null", stat);
            });
        } finally {
            client.close();
        }
    }
}
