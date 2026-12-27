package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.zk.ShellZKClient;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.ZooDefs;
import org.apache.zookeeper.data.Stat;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.UUID;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * ZooKeeper 协议真服务矩阵：走真实 {@link ShellZKClient}，覆盖连接、节点 CRUD、
 * 临时/顺序节点、层级遍历、版本化更新、ACL 与四字命令。
 *
 * <p>端点通过 -Dzk.host 覆盖；连不上时全部场景显式 SKIP。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public class ZookeeperProtocolMatrixTest {

    private static final String ID = "zk";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "node-crud", "hierarchy", "ephemeral-sequential",
            "versioned-update", "acl", "four-letter-commands"
    };

    private static String host;

    private static boolean available;

    /**
     * 初始化测试环境
     */
    @BeforeClass
    public static void setUp() {
        host = System.getProperty("zk.host", "127.0.0.1:2181");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            for (String s : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, s, "ZooKeeper 端点不可达: " + host);
            }
        }
    }

    /**
     * 输出矩阵
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("ZooKeeper 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellZKClient open() {
        Assume.assumeTrue("ZooKeeper 端点不可达", available);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-zk-protocol");
        connect.setHost(host);
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        ShellZKClient client = new ShellZKClient(connect);
        client.start(5000);
        return client;
    }

    private static String root(ShellZKClient client) throws Exception {
        String path = "/qa-zk-" + UUID.randomUUID();
        client.createIncludeParents(path, new byte[0], CreateMode.PERSISTENT);
        return path;
    }

    private static void deleteTree(ShellZKClient client, String path) {
        try {
            if (client.exists(path)) {
                client.delete(path, null, true);
            }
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
        ShellZKClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、connectName、会话 ID", () -> {
                assertTrue("应已连接", client.isConnected());
                assertTrue("connectName 不应为空", client.connectName() != null && !client.connectName().isBlank());
                assertTrue("会话 ID 不应为 0", client.getZooKeeper() != null && client.getZooKeeper().getSessionId() != 0);
                assertTrue("连接状态应为 CONNECTED", client.getZooKeeper().getState() == org.apache.zookeeper.ZooKeeper.States.CONNECTED);
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试节点 CRUD
     */
    @Test
    public void nodeCrud() throws Throwable {
        if (!available) {
            return;
        }
        ShellZKClient client = open();
        String root = root(client);
        String node = root + "/a";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "node-crud", "create/exists/getData/setData/delete", () -> {
                NoSqlSupport.equals(node, client.create(node, "v1", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false), "create 应返回节点路径");
                assertTrue("exists 应为真", client.exists(node));
                NoSqlSupport.equals("v1", client.getDataString(node), "getDataString 应回读");
                Stat stat = client.setData(node, "v2");
                assertTrue("setData 应回读新值", stat != null);
                NoSqlSupport.equals("v2", client.getDataString(node), "更新后应回读 v2");
                client.delete(node);
                assertFalse("删除后不应存在", client.exists(node));
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    /**
     * 测试层级遍历
     */
    @Test
    public void hierarchy() throws Throwable {
        if (!available) {
            return;
        }
        ShellZKClient client = open();
        String root = root(client);
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "hierarchy", "子节点创建与 getChildren", () -> {
                client.createIncludeParents(root + "/child1", "1".getBytes(), CreateMode.PERSISTENT);
                client.createIncludeParents(root + "/child2", "2".getBytes(), CreateMode.PERSISTENT);
                List<String> children = client.getChildren(root);
                assertTrue("应含 child1", children.contains("child1"));
                assertTrue("应含 child2", children.contains("child2"));
                NoSqlSupport.equals(2, children.size(), "应恰好有 2 个子节点");
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    /**
     * 测试临时与顺序节点
     */
    @Test
    public void ephemeralSequential() throws Throwable {
        if (!available) {
            return;
        }
        ShellZKClient client = open();
        String root = root(client);
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "ephemeral-sequential", "临时节点与顺序节点语义", () -> {
                String eph = client.create(root + "/eph", "e", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL, false);
                assertTrue("临时节点应存在", client.exists(eph));
                Stat ephStat = client.checkExists(eph);
                assertTrue("临时节点应标记 ephemeral", ephStat != null && ephStat.getEphemeralOwner() != 0);

                String seq1 = client.create(root + "/seq-", "s", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT_SEQUENTIAL, false);
                String seq2 = client.create(root + "/seq-", "s", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT_SEQUENTIAL, false);
                assertFalse("顺序节点路径应不同", seq1.equals(seq2));
                assertTrue("顺序节点应自增", seq2.compareTo(seq1) > 0);
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    /**
     * 测试版本化更新
     */
    @Test
    public void versionedUpdate() throws Throwable {
        if (!available) {
            return;
        }
        ShellZKClient client = open();
        String root = root(client);
        String node = root + "/ver";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "versioned-update", "带 version 的更新与陈旧版本拒绝", () -> {
                client.create(node, "v0", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, false);
                Stat s0 = client.checkExists(node);
                int version = s0.getVersion();
                client.setData(node, "v1", version);
                NoSqlSupport.equals("v1", client.getDataString(node), "版本匹配更新应成功");
                try {
                    client.setData(node, "stale", version);
                    throw new AssertionError("陈旧版本更新应被拒绝");
                } catch (org.apache.zookeeper.KeeperException.BadVersionException expected) {
                    // 版本冲突应抛出 BadVersionException
                }
                NoSqlSupport.equals("v1", client.getDataString(node), "被拒绝的更新不应改变数据");
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    /**
     * 测试 ACL
     */
    @Test
    public void acl() throws Throwable {
        if (!available) {
            return;
        }
        ShellZKClient client = open();
        String root = root(client);
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "acl", "ACL 回读与设置", () -> {
                List<org.apache.zookeeper.data.ACL> acls = client.getACL(root);
                assertTrue("新建节点应有 ACL", acls != null && !acls.isEmpty());
                Stat stat = client.setACL(root, ZooDefs.Ids.OPEN_ACL_UNSAFE);
                assertTrue("setACL 应返回 stat", stat != null);
                NoSqlSupport.equals(ZooDefs.Ids.OPEN_ACL_UNSAFE.size(), client.getACL(root).size(), "ACL 数量应一致");
            });
        } finally {
            deleteTree(client, root);
            client.close();
        }
    }

    /**
     * 测试四字命令（服务端可能限制白名单，空返回显式 SKIP）
     */
    @Test
    public void fourLetterCommands() throws Throwable {
        if (!available) {
            return;
        }
        ShellZKClient client = open();
        try {
            String conf = client.conf();
            String mntr = client.mntr();
            boolean anyUsable = (conf != null && !conf.isBlank() && !conf.toLowerCase().contains("whitelist"))
                    || (mntr != null && !mntr.isBlank() && !mntr.toLowerCase().contains("whitelist"));
            if (!anyUsable) {
                ScenarioAssert.skip(ID, MATRIX,
                        "four-letter-commands", "capability", "四字命令被服务端白名单限制，属环境能力差异");
                return;
            }
            NoSqlSupport.checkThrows(ID, MATRIX, "four-letter-commands", "conf/mntr 四字命令回读", () -> {
                assertTrue("conf 应回读配置内容", conf != null && !conf.isBlank() && conf.contains("="));
                assertTrue("mntr 应回读监控内容或空（视版本）", mntr != null);
            });
        } finally {
            client.close();
        }
    }
}
