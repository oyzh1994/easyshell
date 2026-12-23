package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcd客户端集成测试（需本地 127.0.0.1:2379 运行 etcd，未运行则跳过）
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdClientIntegrationTest {

    /**
     * 测试用键前缀
     */
    private final static String PREFIX = "/easyshell-test/";

    /**
     * 客户端
     */
    private ShellEtcdClient client;

    /**
     * 检查本地etcd是否可用
     *
     * @return 是否可用
     */
    private static boolean available(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 800);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * 初始化
     */
    @Before
    public void setUp() {
        Assume.assumeTrue("本地 etcd(127.0.0.1:2379) 未运行，跳过集成测试", available(2379));
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("etcd-test");
        connect.setHost("127.0.0.1:2379");
        this.client = new ShellEtcdClient(connect);
        this.client.start(3000);
        // 清理历史数据
        this.client.deletePrefix(PREFIX);
    }

    /**
     * 清理
     */
    @After
    public void tearDown() {
        if (this.client != null) {
            if (this.client.isConnected()) {
                try {
                    this.client.deletePrefix(PREFIX);
                } catch (Exception ignored) {
                }
            }
            this.client.close();
        }
    }

    /**
     * 连接应成功并读取版本、状态与成员信息
     */
    @Test
    public void testConnectAndMeta() {
        assertTrue(this.client.isConnected());
        ShellEtcdVersion version = this.client.version();
        assertNotNull(version.getServerVersion());
        assertFalse(version.getServerVersion().isBlank());
        assertNotNull(version.getClusterVersion());
        ShellEtcdStatus status = this.client.status();
        assertNotNull(status.getHeader());
        assertEquals(status.getHeader().getMemberId(), status.getLeader());
        assertNotNull(status.getVersion());
        assertTrue(status.getDbSize() > 0);
        assertFalse(status.isLearner());
        List<ShellEtcdMember> members = this.client.members();
        assertFalse(members.isEmpty());
        ShellEtcdMember member = members.get(0);
        assertNotNull(member.getName());
        assertNotNull(member.primaryClientURL());
        assertTrue(member.primaryClientURL().contains("2379"));
        assertTrue(member.isLeader(status.getLeader()));
        assertFalse(this.client.authEnabled());
        assertTrue(this.client.alarms().isEmpty());
    }

    /**
     * 键值增删改查与分页列表
     */
    @Test
    public void testKvCrud() {
        String key1 = PREFIX + "app/config";
        String key2 = PREFIX + "app/db/url";
        String key3 = PREFIX + "app/db/user";
        byte[] value1 = "hello".getBytes(StandardCharsets.UTF_8);
        this.client.put(key1, value1, null);
        this.client.put(key2, "postgres://".getBytes(StandardCharsets.UTF_8), null);
        this.client.put(key3, "admin".getBytes(StandardCharsets.UTF_8), null);
        // 单键查询
        ShellEtcdKV kv = this.client.get(key1);
        assertNotNull(kv);
        assertEquals(key1, kv.keyText());
        assertEquals("hello", kv.valueText());
        assertEquals(1, kv.getVersion());
        assertTrue(kv.getCreateRevision() > 0);
        assertEquals(kv.getCreateRevision(), kv.getModRevision());
        assertNull(this.client.get(PREFIX + "not-exists"));
        // 覆盖写入
        this.client.put(key1, "hello2".getBytes(StandardCharsets.UTF_8), null);
        kv = this.client.get(key1);
        assertNotNull(kv);
        assertEquals("hello2", kv.valueText());
        assertEquals(2, kv.getVersion());
        assertTrue(kv.getModRevision() > kv.getCreateRevision());
        // 前缀列表（键按字典序返回）
        List<ShellEtcdKV> keys = this.client.keys(PREFIX);
        assertEquals(3, keys.size());
        assertEquals(key1, keys.get(0).keyText());
        assertEquals(key2, keys.get(1).keyText());
        assertEquals(key3, keys.get(2).keyText());
        assertEquals(3, this.client.count(PREFIX));
        // 子前缀
        List<ShellEtcdKV> dbKeys = this.client.keys(PREFIX + "app/db/");
        assertEquals(2, dbKeys.size());
        // 单键删除
        assertEquals(1, this.client.delete(key3));
        assertNull(this.client.get(key3));
        assertEquals(2, this.client.count(PREFIX));
        // 前缀删除
        assertEquals(2, this.client.deletePrefix(PREFIX));
        assertEquals(0, this.client.count(PREFIX));
    }

    /**
     * 租约授予、查询、续期与撤销
     */
    @Test
    public void testLeaseLifecycle() {
        String key = PREFIX + "ttl/key";
        ShellEtcdLease lease = this.client.grantLease(60);
        assertNotNull(lease.getId());
        assertFalse(lease.getId().isEmpty());
        assertEquals(60, lease.getTtl());
        this.client.put(key, "temp".getBytes(StandardCharsets.UTF_8), lease.getId());
        ShellEtcdKV kv = this.client.get(key);
        assertNotNull(kv);
        assertEquals(lease.getId(), kv.getLease());
        // 存活时间与关联键
        ShellEtcdLease ttl = this.client.timeToLive(lease.getId(), true);
        assertEquals(lease.getId(), ttl.getId());
        assertTrue(ttl.getTtl() > 0 && ttl.getTtl() <= 60);
        assertEquals(60, ttl.getGrantedTtl());
        assertEquals(1, ttl.getKeys().size());
        assertEquals(ShellEtcdUtil.encode(ShellEtcdUtil.bytes(key)), ttl.getKeys().get(0));
        // 租约列表
        List<ShellEtcdLease> leases = this.client.leases();
        assertTrue(leases.stream().anyMatch(l -> lease.getId().equals(l.getId())));
        // 续期
        ShellEtcdLease kept = this.client.keepAlive(lease.getId());
        assertNotNull(kept);
        assertEquals(lease.getId(), kept.getId());
        assertEquals(60, kept.getTtl());
        // 撤销（关联键随之删除）
        this.client.revokeLease(lease.getId());
        assertNull(this.client.get(key));
        ShellEtcdLease revoked = this.client.timeToLive(lease.getId(), false);
        // 租约不存在时etcd返回TTL为-1
        assertTrue(revoked.getTtl() <= 0);
    }

    /**
     * 只读模式应拦截写操作
     */
    @Test
    public void testReadonlyGuard() {
        this.client.getShellConnect().setReadonly(true);
        try {
            this.client.put(PREFIX + "a", new byte[0], null);
            throw new AssertionError("readonly put should be rejected");
        } catch (ShellReadonlyOperationException expected) {
            // 预期异常
        }
        try {
            this.client.delete(PREFIX + "a");
            throw new AssertionError("readonly delete should be rejected");
        } catch (ShellReadonlyOperationException expected) {
            // 预期异常
        }
        try {
            this.client.grantLease(10);
            throw new AssertionError("readonly lease grant should be rejected");
        } catch (ShellReadonlyOperationException expected) {
            // 预期异常
        }
        // 读操作不受影响
        assertEquals(0, this.client.count(PREFIX));
    }

    /**
     * 开启认证的etcd应支持令牌认证与错误密码提示
     */
    @Test
    public void testAuthenticatedAccess() {
        Assume.assumeTrue("认证etcd(127.0.0.1:2381)未运行，跳过", available(2381));
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("etcd-auth-test");
        connect.setHost("127.0.0.1:2381");
        connect.setUser("root");
        connect.setPassword("123456");
        ShellEtcdClient authClient = new ShellEtcdClient(connect);
        try {
            authClient.start(3000);
            assertTrue(authClient.isConnected());
            assertTrue(authClient.authEnabled());
            String key = PREFIX + "auth/key";
            authClient.put(key, "secret".getBytes(StandardCharsets.UTF_8), null);
            ShellEtcdKV kv = authClient.get(key);
            assertNotNull(kv);
            assertEquals("secret", kv.valueText());
            assertEquals(1, authClient.delete(key));
        } finally {
            authClient.close();
        }
        // 错误密码应连接失败并携带etcd的错误说明
        ShellConnect badConnect = new ShellConnect();
        badConnect.setType(ShellPrototype.ETCD);
        badConnect.setName("etcd-auth-bad");
        badConnect.setHost("127.0.0.1:2381");
        badConnect.setUser("root");
        badConnect.setPassword("bad-password");
        ShellEtcdClient badClient = new ShellEtcdClient(badConnect);
        try {
            badClient.start(3000);
            throw new AssertionError("connect with wrong password should fail");
        } catch (ShellException expected) {
            assertNotNull(expected.getMessage());
            assertTrue(expected.getMessage().contains("authentication failed"));
        } finally {
            badClient.close();
        }
    }

    /**
     * 不可达端点连接应失败并抛出异常
     */
    @Test
    public void testConnectFailure() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("etcd-bad");
        connect.setHost("127.0.0.1:1");
        ShellEtcdClient badClient = new ShellEtcdClient(connect);
        try {
            badClient.start(1000);
            throw new AssertionError("connect to unreachable endpoint should fail");
        } catch (ShellException expected) {
            assertNotNull(expected.getMessage());
        } finally {
            badClient.close();
        }
    }
}