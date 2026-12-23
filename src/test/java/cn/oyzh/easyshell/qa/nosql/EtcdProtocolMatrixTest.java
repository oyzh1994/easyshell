package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcd 协议真服务矩阵：走真实 {@link ShellEtcdClient}，覆盖连接元数据、KV CRUD、
 * 前缀扫描与删除、租约生命周期与过期、只读拦截以及认证流程。
 *
 * <p>无认证端点通过 -Detcd.host 覆盖（默认 127.0.0.1:2379）；认证端点通过
 * -Detcd.auth.host 覆盖（默认 127.0.0.1:2381，root/123456）。端点不可达时显式 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class EtcdProtocolMatrixTest {

    private static final String ID = "etcd";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "kv-crud", "prefix-scan", "prefix-boundary", "delete-prefix", "pagination",
            "lease-lifecycle", "lease-expire", "readonly-guard", "auth-flow"
    };

    /**
     * 无认证端点
     */
    private static String host;

    /**
     * 认证端点
     */
    private static String authHost;

    /**
     * 无认证端点是否可用
     */
    private static boolean available;

    /**
     * 认证端点是否可用
     */
    private static boolean authAvailable;

    /**
     * 初始化测试环境
     */
    @BeforeClass
    public static void setUp() {
        host = System.getProperty("etcd.host", "127.0.0.1:2379");
        authHost = System.getProperty("etcd.auth.host", "127.0.0.1:2381");
        available = NoSqlSupport.reachable(host);
        authAvailable = NoSqlSupport.reachable(authHost);
        if (!available) {
            for (String s : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, s, "etcd 端点不可达: " + host);
            }
        }
    }

    /**
     * 输出矩阵
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("etcd 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 打开无认证客户端
     *
     * @return 客户端
     */
    private static ShellEtcdClient open() {
        Assume.assumeTrue("etcd 端点不可达", available);
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("qa-etcd-protocol");
        connect.setHost(host);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(10);
        connect.setReadonly(false);
        ShellEtcdClient client = new ShellEtcdClient(connect);
        client.start(5000);
        return client;
    }

    /**
     * 打开认证客户端
     *
     * @param user     用户名
     * @param password 密码
     * @return 客户端
     */
    private static ShellEtcdClient openAuth(String user, String password) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("qa-etcd-auth");
        connect.setHost(authHost);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(10);
        connect.setReadonly(false);
        ShellEtcdClient client = new ShellEtcdClient(connect);
        client.start(5000);
        return client;
    }

    /**
     * 生成测试前缀
     *
     * @return 前缀
     */
    private static String prefix() {
        return "qa-etcd-" + NoSqlSupport.suffix() + "/";
    }

    /**
     * 清理测试前缀
     *
     * @param client 客户端
     * @param prefix 前缀
     */
    private static void clean(ShellEtcdClient client, String prefix) {
        try {
            if (client.isConnected()) {
                client.deletePrefix(prefix);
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
        ShellEtcdClient client = open();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、版本、status、members、alarms", () -> {
                assertTrue("应已连接", client.isConnected());
                assertTrue("connectName 不应为空", client.connectName() != null && !client.connectName().isBlank());
                ShellEtcdVersion version = client.version();
                assertNotNull("版本信息不应为空", version);
                assertFalse("服务端版本不应为空", version.getServerVersion().isBlank());
                assertFalse("集群版本不应为空", version.getClusterVersion().isBlank());
                ShellEtcdStatus status = client.status();
                assertNotNull("端点状态不应为空", status);
                assertNotNull("响应头不应为空", status.getHeader());
                assertFalse("成员 ID 不应为空", status.getHeader().getMemberId().isBlank());
                assertFalse("集群 ID 不应为空", status.getHeader().getClusterId().isBlank());
                assertEquals("单节点 leader 应等于自身成员 ID", status.getHeader().getMemberId(), status.getLeader());
                assertTrue("dbSize 应大于 0", status.getDbSize() > 0);
                assertTrue("dbSizeInUse 应大于 0", status.getDbSizeInUse() > 0);
                List<ShellEtcdMember> members = client.members();
                assertFalse("集群成员不应为空", members.isEmpty());
                ShellEtcdMember member = members.get(0);
                assertNotNull("成员名称不应为空", member.getName());
                assertTrue("成员 clientURL 应包含测试端口", member.primaryClientURL() != null
                        && member.primaryClientURL().contains(host.substring(host.lastIndexOf(':') + 1)));
                assertTrue("成员应标记为 leader", member.isLeader(status.getLeader()));
                assertFalse("默认端点不应开启认证", client.authEnabled());
                List<ShellEtcdAlarm> alarms = client.alarms();
                assertNotNull("告警列表不应为空", alarms);
            });
        } finally {
            client.close();
        }
    }

    /**
     * 测试键值增删改查
     */
    @Test
    public void kvCrud() throws Throwable {
        if (!available) {
            return;
        }
        ShellEtcdClient client = open();
        String prefix = prefix();
        String key = prefix + "app/config";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "kv-crud", "put/get/覆盖写入/delete/不存在键", () -> {
                client.put(key, "hello".getBytes(StandardCharsets.UTF_8), null);
                ShellEtcdKV kv = client.get(key);
                assertNotNull("写入后应可回读", kv);
                assertEquals("键名应回读一致", key, kv.keyText());
                assertEquals("值应回读一致", "hello", kv.valueText());
                assertEquals("首次写入版本应为 1", 1, kv.getVersion());
                assertTrue("创建版本应大于 0", kv.getCreateRevision() > 0);
                assertEquals("首次写入创建版本与修改版本应一致", kv.getCreateRevision(), kv.getModRevision());
                assertNull("不存在的键应返回 null", client.get(prefix + "not-exists"));
                // 覆盖写入
                client.put(key, "hello2".getBytes(StandardCharsets.UTF_8), null);
                kv = client.get(key);
                assertNotNull("覆盖写入后应可回读", kv);
                assertEquals("覆盖写入后值应更新", "hello2", kv.valueText());
                assertEquals("覆盖写入后版本应递增", 2, kv.getVersion());
                assertTrue("覆盖写入后修改版本应大于创建版本", kv.getModRevision() > kv.getCreateRevision());
                // 删除
                assertEquals("删除已存在键应返回 1", 1, client.delete(key));
                assertNull("删除后键不应存在", client.get(key));
                assertEquals("删除不存在键应返回 0", 0, client.delete(key));
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
    }

    /**
     * 测试前缀扫描与计数
     */
    @Test
    public void prefixScan() throws Throwable {
        if (!available) {
            return;
        }
        ShellEtcdClient client = open();
        String prefix = prefix();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "prefix-scan", "keys 前缀扫描/排序/子前缀/count", () -> {
                client.put(prefix + "app/config", "1".getBytes(StandardCharsets.UTF_8), null);
                client.put(prefix + "app/db/url", "2".getBytes(StandardCharsets.UTF_8), null);
                client.put(prefix + "app/db/user", "3".getBytes(StandardCharsets.UTF_8), null);
                client.put(prefix + "z", "4".getBytes(StandardCharsets.UTF_8), null);
                List<ShellEtcdKV> keys = client.keys(prefix);
                assertEquals("前缀扫描应返回 4 个键", 4, keys.size());
                assertEquals("键应按字典序返回", prefix + "app/config", keys.get(0).keyText());
                assertEquals("键应按字典序返回", prefix + "app/db/url", keys.get(1).keyText());
                assertEquals("键应按字典序返回", prefix + "app/db/user", keys.get(2).keyText());
                assertEquals("键应按字典序返回", prefix + "z", keys.get(3).keyText());
                assertTrue("keys_only 扫描不应回读值", keys.get(0).valueText().isEmpty());
                assertEquals("前缀计数应一致", 4L, client.count(prefix));
                List<ShellEtcdKV> dbKeys = client.keys(prefix + "app/db/");
                assertEquals("子前缀扫描应返回 2 个键", 2, dbKeys.size());
                assertEquals("子前缀计数应一致", 2L, client.count(prefix + "app/db/"));
                assertEquals("不存在前缀计数应为 0", 0L, client.count(prefix + "none/"));
                assertTrue("全量扫描应包含测试键", client.keys("").stream().anyMatch(kv -> (prefix + "z").equals(kv.keyText())));
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
    }

    /**
     * 测试前缀边界语义
     */
    @Test
    public void prefixBoundary() throws Throwable {
        if (!available) {
            return;
        }
        ShellEtcdClient client = open();
        String prefix = prefix();
        String base = prefix + "bnd/";
        try {
            client.put(base + "a", "1".getBytes(StandardCharsets.UTF_8), null);
            client.put(base + "ab", "2".getBytes(StandardCharsets.UTF_8), null);
            client.put(base + "a/b", "3".getBytes(StandardCharsets.UTF_8), null);
            client.put(base + "b", "4".getBytes(StandardCharsets.UTF_8), null);
            NoSqlSupport.checkThrows(ID, MATRIX, "prefix-boundary", "keys/deletePrefix 按 [prefix, prefixEnd) 语义区分兄弟键", () -> {
                List<ShellEtcdKV> keys = client.keys(base + "a");
                assertEquals("前缀 a 应命中 [a, b) 内的 3 个键", 3, keys.size());
                assertEquals("前缀 a 应包含 a", base + "a", keys.get(0).keyText());
                assertEquals("前缀 a 应包含 a/b", base + "a/b", keys.get(1).keyText());
                assertEquals("前缀 a 应包含 ab", base + "ab", keys.get(2).keyText());
                assertEquals("前缀 a 计数应为 3", 3L, client.count(base + "a"));
                List<ShellEtcdKV> subKeys = client.keys(base + "a/");
                assertEquals("子前缀 a/ 只应命中 a/b", 1, subKeys.size());
                assertEquals("子前缀 a/ 计数应为 1", 1L, client.count(base + "a/"));
                assertEquals("删除 a/ 只应删除 a/b", 1, client.deletePrefix(base + "a/"));
                assertNotNull("a 应保留", client.get(base + "a"));
                assertNotNull("ab 应保留", client.get(base + "ab"));
                assertNotNull("兄弟键 b 应保留", client.get(base + "b"));
                assertNull("a/b 应被删除", client.get(base + "a/b"));
                assertEquals("删除 a 应删除 a 与 ab 两个键", 2, client.deletePrefix(base + "a"));
                assertEquals("前缀 a 不应再有键", 0L, client.count(base + "a"));
                assertEquals("兄弟键 b 不应被误删", 1L, client.count(base + "b"));
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
    }

    /**
     * 测试超过单页大小的键空间分页扫描
     */
    @Test
    public void pagination() throws Throwable {
        if (!available) {
            return;
        }
        ShellEtcdClient client = open();
        String prefix = prefix();
        String base = prefix + "page/";
        int total = 1003;
        try {
            List<String> expected = new ArrayList<>(total);
            for (int i = 0; i < total; i++) {
                String key = base + String.format(Locale.ROOT, "%04d", i);
                expected.add(key);
                client.put(key, String.valueOf(i).getBytes(StandardCharsets.UTF_8), null);
            }
            NoSqlSupport.checkThrows(ID, MATRIX, "pagination", "keys 跨页扫描完整、有序、无重复", () -> {
                List<ShellEtcdKV> keys = client.keys(base);
                assertEquals("跨页扫描应返回全部键", total, keys.size());
                Set<String> unique = new HashSet<>();
                for (int i = 0; i < total; i++) {
                    String key = keys.get(i).keyText();
                    unique.add(key);
                    assertEquals("跨页扫描应保持字典序且无遗漏", expected.get(i), key);
                }
                assertEquals("跨页扫描不应有重复键", total, unique.size());
                assertEquals("分页扫描不影响计数", (long) total, client.count(base));
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
    }

    /**
     * 测试按前缀删除
     */
    @Test
    public void deletePrefixScenario() throws Throwable {
        if (!available) {
            return;
        }
        ShellEtcdClient client = open();
        String prefix = prefix();
        String other = prefix + "other/key";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "delete-prefix", "deletePrefix 只删指定前缀且返回数量正确", () -> {
                client.put(prefix + "a/1", "1".getBytes(StandardCharsets.UTF_8), null);
                client.put(prefix + "a/2", "2".getBytes(StandardCharsets.UTF_8), null);
                client.put(prefix + "b/3", "3".getBytes(StandardCharsets.UTF_8), null);
                client.put(other, "o".getBytes(StandardCharsets.UTF_8), null);
                assertEquals("按前缀删除应返回数量", 2, client.deletePrefix(prefix + "a/"));
                assertEquals("前缀下剩余键数应为 0", 0L, client.count(prefix + "a/"));
                assertNotNull("同父前缀的其他键应保留", client.get(prefix + "b/3"));
                assertNotNull("前缀之外的键应保留", client.get(other));
                assertEquals("删除整个测试前缀应返回剩余数量", 2, client.deletePrefix(prefix));
                assertEquals("测试前缀下不应再有键", 0L, client.count(prefix));
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
    }

    /**
     * 测试租约生命周期
     */
    @Test
    public void leaseLifecycle() throws Throwable {
        if (!available) {
            return;
        }
        ShellEtcdClient client = open();
        String prefix = prefix();
        String key = prefix + "ttl/key";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "lease-lifecycle", "grantLease/put带租约/timeToLive/leases/keepAlive/revokeLease", () -> {
                ShellEtcdLease lease = client.grantLease(60);
                assertNotNull("租约 ID 不应为空", lease.getId());
                assertEquals("授予的 TTL 应一致", 60, lease.getTtl());
                client.put(key, "temp".getBytes(StandardCharsets.UTF_8), lease.getId());
                ShellEtcdKV kv = client.get(key);
                assertNotNull("带租约写入后应可回读", kv);
                assertEquals("键应绑定租约 ID", lease.getId(), kv.getLease());
                ShellEtcdLease ttl = client.timeToLive(lease.getId(), true);
                assertNotNull("租约查询结果不应为空", ttl);
                assertEquals("租约 ID 应一致", lease.getId(), ttl.getId());
                assertTrue("剩余 TTL 应在 (0, 60]", ttl.getTtl() > 0 && ttl.getTtl() <= 60);
                assertEquals("授予 TTL 应回读一致", 60, ttl.getGrantedTtl());
                assertEquals("租约应关联 1 个键", 1, ttl.getKeys().size());
                assertEquals("关联键应为 base64 编码", ShellEtcdUtil.encode(ShellEtcdUtil.bytes(key)), ttl.getKeys().get(0));
                List<ShellEtcdLease> leases = client.leases();
                assertTrue("租约列表应包含新租约", leases.stream().anyMatch(l -> lease.getId().equals(l.getId())));
                ShellEtcdLease kept = client.keepAlive(lease.getId());
                assertNotNull("续期结果不应为空", kept);
                assertEquals("续期租约 ID 应一致", lease.getId(), kept.getId());
                assertEquals("续期后 TTL 应重置为 60", 60, kept.getTtl());
                client.revokeLease(lease.getId());
                assertNull("撤销租约后关联键应被删除", client.get(key));
                ShellEtcdLease revoked = client.timeToLive(lease.getId(), false);
                assertTrue("已撤销租约 TTL 应 <= 0", revoked.getTtl() <= 0);
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
    }

    /**
     * 测试租约到期后键自动过期
     */
    @Test
    public void leaseExpire() throws Throwable {
        if (!available) {
            return;
        }
        ShellEtcdClient client = open();
        String prefix = prefix();
        String key = prefix + "expire/key";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "lease-expire", "短 TTL 租约到期后键自动消失", () -> {
                ShellEtcdLease lease = client.grantLease(2);
                client.put(key, "expire".getBytes(StandardCharsets.UTF_8), lease.getId());
                assertNotNull("租约有效期内键应存在", client.get(key));
                long deadline = System.currentTimeMillis() + 15000;
                while (client.get(key) != null && System.currentTimeMillis() < deadline) {
                    Thread.sleep(300);
                }
                assertNull("租约到期后键应自动消失", client.get(key));
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
    }

    /**
     * 测试只读模式拦截写操作
     */
    @Test
    public void readonlyGuard() throws Throwable {
        if (!available) {
            return;
        }
        ShellEtcdClient client = open();
        String prefix = prefix();
        String key = prefix + "ro";
        try {
            client.put(key, "v".getBytes(StandardCharsets.UTF_8), null);
            client.getShellConnect().setReadonly(true);
            NoSqlSupport.checkThrows(ID, MATRIX, "readonly-guard", "put/delete/deletePrefix/grantLease/revokeLease/keepAlive 均被拦截，读操作正常", () -> {
                try {
                    client.put(key, "v2".getBytes(StandardCharsets.UTF_8), null);
                    throw new AssertionError("只读模式 put 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    client.delete(key);
                    throw new AssertionError("只读模式 delete 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    client.deletePrefix(prefix);
                    throw new AssertionError("只读模式 deletePrefix 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    client.grantLease(10);
                    throw new AssertionError("只读模式 grantLease 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    client.revokeLease("1");
                    throw new AssertionError("只读模式 revokeLease 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    client.keepAlive("1");
                    throw new AssertionError("只读模式 keepAlive 应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                ShellEtcdKV kv = client.get(key);
                assertNotNull("只读模式读操作应不受影响", kv);
                assertEquals("只读模式读取值应一致", "v", kv.valueText());
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
    }

    /**
     * 测试认证流程（开启认证的端点）
     */
    @Test
    public void authFlow() throws Throwable {
        if (!available) {
            return;
        }
        if (!authAvailable) {
            ScenarioAssert.skip(ID, MATRIX, "auth-flow", "connection", "认证 etcd 端点不可达: " + authHost);
            return;
        }
        ShellEtcdClient client = openAuth("root", "123456");
        String prefix = prefix();
        String key = prefix + "auth/key";
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "auth-flow", "认证连接/读写/未认证被拒/错误密码提示", () -> {
                assertTrue("认证连接应成功", client.isConnected());
                assertTrue("认证端点应报告已开启认证", client.authEnabled());
                client.put(key, "secret".getBytes(StandardCharsets.UTF_8), null);
                ShellEtcdKV kv = client.get(key);
                assertNotNull("认证连接应可回读键值", kv);
                assertEquals("认证连接回读值应一致", "secret", kv.valueText());
                assertEquals("认证连接应可删除键", 1, client.delete(key));
            });
        } finally {
            clean(client, prefix);
            client.close();
        }
        // 未认证客户端写操作应被服务端拒绝
        ShellConnect anonymous = new ShellConnect();
        anonymous.setType(ShellPrototype.ETCD);
        anonymous.setName("qa-etcd-anonymous");
        anonymous.setHost(authHost);
        anonymous.setConnectTimeOut(5);
        anonymous.setExecuteTimeOut(10);
        ShellEtcdClient anonymousClient = new ShellEtcdClient(anonymous);
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "auth-flow", "未认证客户端写操作应返回错误", () -> {
                anonymousClient.start(5000);
                try {
                    anonymousClient.put(prefix + "anonymous", "x".getBytes(StandardCharsets.UTF_8), null);
                    throw new AssertionError("未认证写操作应被拒绝");
                } catch (ShellException expected) {
                    assertNotNull("未认证错误信息不应为空", expected.getMessage());
                }
            });
        } finally {
            anonymousClient.close();
        }
        // 错误密码应携带 etcd 的错误说明
        NoSqlSupport.checkThrows(ID, MATRIX, "auth-flow", "错误密码连接应失败并返回 authentication failed", () -> {
            ShellEtcdClient badClient = null;
            try {
                badClient = openAuth("root", "bad-password-wrong");
                throw new AssertionError("错误密码连接应失败");
            } catch (ShellException expected) {
                assertNotNull("错误密码错误信息不应为空", expected.getMessage());
                assertTrue("错误密码错误信息应包含 authentication failed: " + expected.getMessage(),
                        expected.getMessage().contains("authentication failed"));
            } finally {
                if (badClient != null) {
                    badClient.close();
                }
            }
        });
    }
}