package cn.oyzh.easyshell.etcdv2;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHistoryResult;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdPermission;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdProtocolVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.etcd.ShellEtcdQueryResult;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandExecutor;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandResult;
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
 * etcd v2 客户端真实服务集成测试
 *
 * <p>默认连接 127.0.0.1:23790（无认证）与 127.0.0.1:23792（root/123456 认证），
 * 端点未运行则显式跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellEtcdV2ClientIntegrationTest {

    private static final String PREFIX = "easyshell-v2-test/";

    private static final String HOST = System.getProperty("etcd.v2.host", "127.0.0.1:23790");

    private static final String AUTH_HOST = System.getProperty("etcd.v2.auth.host", "127.0.0.1:23792");

    private ShellEtcdV2Client client;

    private final EtcdCommandExecutor executor = new EtcdCommandExecutor();

    private static boolean available(String host) {
        try {
            String[] parts = host.split(":");
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(parts[0], Integer.parseInt(parts[1])), 800);
                return true;
            }
        } catch (IOException ex) {
            return false;
        }
    }

    private static ShellConnect connect(String host, String user, String password) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("etcdv2-test");
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        ShellEtcdProtocolVersion.V2.storeTo(connect);
        return connect;
    }

    @Before
    public void setUp() {
        Assume.assumeTrue("本地 etcd v2(" + HOST + ") 未运行，跳过集成测试", available(HOST));
        this.client = new ShellEtcdV2Client(connect(HOST, null, null));
        this.client.start(3000);
        this.client.deletePrefix(PREFIX);
    }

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

    @Test
    public void testConnectAndMeta() {
        assertTrue(this.client.isConnected());
        assertFalse(this.client.supportsHistory());
        ShellEtcdVersion version = this.client.version();
        assertNotNull(version.getServerVersion());
        assertFalse(version.getServerVersion().isBlank());
        assertNotNull(version.getClusterVersion());
        ShellEtcdStatus status = this.client.status();
        assertNotNull(status);
        assertNotNull(status.getHeader());
        assertNotNull(status.getHeader().getMemberId());
        assertNotNull(status.getHeader().getClusterId());
        assertFalse(status.getHeader().getClusterId().isBlank());
        assertTrue(status.getHeader().getRevision() > 0);
        assertEquals(status.getHeader().getMemberId(), status.getLeader());
        assertNotNull(status.getVersion());
        assertFalse(status.isLearner());
        List<ShellEtcdMember> members = this.client.members();
        assertFalse(members.isEmpty());
        ShellEtcdMember member = members.get(0);
        assertNotNull(member.getName());
        assertNotNull(member.primaryClientURL());
        assertTrue(member.isLeader(status.getLeader()));
        assertFalse(this.client.authEnabled());
        assertTrue(this.client.alarms().isEmpty());
        ShellEtcdHistoryResult history = this.client.keyHistory(PREFIX + "missing");
        assertNotNull(history);
        assertTrue(history.getHistories().isEmpty());
        assertFalse(history.isCompacted());
    }

    @Test
    public void testKvCrudAndPrefix() {
        String key1 = PREFIX + "app/config";
        String key2 = PREFIX + "app/db/url";
        String key3 = PREFIX + "app/db/user";
        this.client.put(key1, "hello".getBytes(StandardCharsets.UTF_8), null);
        this.client.put(key2, "postgres://".getBytes(StandardCharsets.UTF_8), null);
        this.client.put(key3, "admin".getBytes(StandardCharsets.UTF_8), null);
        ShellEtcdKV kv = this.client.get(key1);
        assertNotNull(kv);
        assertEquals(key1, kv.keyText());
        assertEquals("hello", kv.valueText());
        // 输入带前导 "/" 时仍返回归一化键名
        ShellEtcdKV slashKv = this.client.get("/" + key1);
        assertNotNull(slashKv);
        assertEquals(key1, slashKv.keyText());
        assertEquals(1, kv.getVersion());
        assertTrue(kv.getCreateRevision() > 0);
        assertEquals(kv.getCreateRevision(), kv.getModRevision());
        assertNull(this.client.get(PREFIX + "not-exists"));
        // 覆盖写入（v2 无逐键版本号，仅校验修改索引增长）
        this.client.put(key1, "hello2".getBytes(StandardCharsets.UTF_8), null);
        kv = this.client.get(key1);
        assertNotNull(kv);
        assertEquals("hello2", kv.valueText());
        assertTrue(kv.getModRevision() > kv.getCreateRevision());
        // 空值可区分于不存在
        this.client.put(PREFIX + "empty", new byte[0], null);
        ShellEtcdKV empty = this.client.get(PREFIX + "empty");
        assertNotNull(empty);
        assertEquals(0, empty.getValue().length);
        // 前缀列表与字典序
        List<ShellEtcdKV> keys = this.client.keys(PREFIX);
        assertEquals(4, keys.size());
        assertEquals(key1, keys.get(0).keyText());
        assertEquals(PREFIX + "app/db/url", keys.get(1).keyText());
        assertEquals(PREFIX + "app/db/user", keys.get(2).keyText());
        assertEquals(PREFIX + "empty", keys.get(3).keyText());
        assertEquals(4, this.client.count(PREFIX));
        // 前缀带前导 "/" 时同样可匹配
        List<ShellEtcdKV> slashKeys = this.client.keys("/" + PREFIX);
        assertEquals(4, slashKeys.size());
        assertEquals(key1, slashKeys.get(0).keyText());
        assertEquals(2, this.client.entries(PREFIX + "app/db/", 10).size());
        assertEquals(1, this.client.entries(PREFIX + "app/db/", 1).size());
        // 单键与不存在删除
        assertEquals(1, this.client.delete(key3));
        assertEquals(0, this.client.delete(key3));
        assertNull(this.client.get(key3));
        // 前缀边界：a 匹配 a、ab、ax，但不匹配 b（etcd v2 为树形模型，不支持键与子目录同名）
        String base = PREFIX + "bnd/";
        this.client.put(base + "a", "1".getBytes(StandardCharsets.UTF_8), null);
        this.client.put(base + "ab", "2".getBytes(StandardCharsets.UTF_8), null);
        this.client.put(base + "ax", "3".getBytes(StandardCharsets.UTF_8), null);
        this.client.put(base + "b", "4".getBytes(StandardCharsets.UTF_8), null);
        List<ShellEtcdKV> bnd = this.client.keys(base + "a");
        assertEquals(3, bnd.size());
        assertEquals(3, this.client.deletePrefix(base + "a"));
        assertNull(this.client.get(base + "a"));
        assertNull(this.client.get(base + "ab"));
        assertNull(this.client.get(base + "ax"));
        assertNotNull(this.client.get(base + "b"));
        assertEquals(4, this.client.deletePrefix(PREFIX));
        assertEquals(0, this.client.count(PREFIX));
    }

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
        assertTrue(kv.hasLease());
        assertEquals(lease.getId(), kv.getLease());
        ShellEtcdLease ttl = this.client.timeToLive(lease.getId(), true);
        assertEquals(lease.getId(), ttl.getId());
        assertTrue(ttl.getTtl() > 0 && ttl.getTtl() <= 60);
        assertEquals(60, ttl.getGrantedTtl());
        assertEquals(1, ttl.getKeys().size());
        assertEquals(key, ttl.getKeys().get(0));
        ShellEtcdLease kept = this.client.keepAlive(lease.getId());
        assertEquals(lease.getId(), kept.getId());
        assertEquals(60, kept.getTtl());
        // 更新值保留当前租约
        this.client.put(key, "temp2".getBytes(StandardCharsets.UTF_8), kv.getLease());
        kv = this.client.get(key);
        assertNotNull(kv);
        assertTrue(kv.hasLease());
        assertEquals("temp2", kv.valueText());
        // 移除租约后键永久保留
        this.client.put(key, kv.getValue(), null);
        kv = this.client.get(key);
        assertNotNull(kv);
        assertFalse(kv.hasLease());
        // 重新授予租约后撤销，键被删除
        ShellEtcdLease second = this.client.grantLease(30);
        this.client.put(key, "temp3".getBytes(StandardCharsets.UTF_8), second.getId());
        this.client.revokeLease(second.getId());
        assertNull(this.client.get(key));
        ShellEtcdLease revoked = this.client.timeToLive(second.getId(), false);
        assertTrue(revoked.getTtl() <= 0);
        // 键 TTL 自然过期
        ShellEtcdLease shortLease = this.client.grantLease(1);
        this.client.put(PREFIX + "ttl/expire", "x".getBytes(StandardCharsets.UTF_8), shortLease.getId());
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline && this.client.get(PREFIX + "ttl/expire") != null) {
            try {
                Thread.sleep(200);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        assertNull(this.client.get(PREFIX + "ttl/expire"));
    }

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
        assertEquals(0, this.client.count(PREFIX));
    }

    @Test
    public void testAuthenticatedAccess() {
        Assume.assumeTrue("认证 etcd v2(" + AUTH_HOST + ") 未运行，跳过", available(AUTH_HOST));
        ShellEtcdV2Client authClient = new ShellEtcdV2Client(connect(AUTH_HOST, "root", "123456"));
        try {
            authClient.start(3000);
            assertTrue(authClient.isConnected());
            assertTrue(authClient.authEnabled());
            assertFalse(authClient.roleNames().isEmpty());
            assertFalse(authClient.userNames().contains("not-exist"));
            ShellEtcdRole root = authClient.role("root");
            assertNotNull(root);
            assertTrue(root.isBuiltin());
            ShellEtcdUser rootUser = authClient.user("root");
            assertNotNull(rootUser);
            assertFalse(rootUser.getRoles().isEmpty());
            String key = PREFIX + "auth/key";
            authClient.put(key, "secret".getBytes(StandardCharsets.UTF_8), null);
            ShellEtcdKV kv = authClient.get(key);
            assertNotNull(kv);
            assertEquals("secret", kv.valueText());
            assertEquals(1, authClient.delete(key));
            // 角色与权限：创建、授权 READWRITE 前缀、读取校验、撤销、删除
            String roleName = "v2-role-test";
            try {
                authClient.roleDelete(roleName);
            } catch (Exception ignored) {
            }
            authClient.roleAdd(roleName);
            String prefix = PREFIX + "role/";
            byte[] prefixBytes = ShellEtcdUtil.bytes(prefix);
            authClient.roleGrantPermission(roleName, prefixBytes, ShellEtcdUtil.prefixEnd(prefixBytes),
                    "READWRITE");
            ShellEtcdRole role = authClient.role(roleName);
            assertNotNull(role);
            assertEquals(1, role.getPermissionCount());
            assertTrue(role.getPermissions().get(0).isPrefix());
            assertEquals(prefix, role.getPermissions().get(0).getKeyText());
            assertEquals(ShellEtcdPermission.READWRITE, role.getPermissions().get(0).getPermType());
            // 用户创建、授权、查询、改密、删角色、删用户
            String userName = "v2-user-test";
            try {
                authClient.userDelete(userName);
            } catch (Exception ignored) {
            }
            authClient.userAdd(userName, "pw1");
            authClient.userGrantRole(userName, roleName);
            ShellEtcdUser user = authClient.user(userName);
            assertNotNull(user);
            assertTrue(user.hasRole(roleName));
            authClient.userChangePassword(userName, "pw2");
            authClient.userRevokeRole(userName, roleName);
            user = authClient.user(userName);
            assertNotNull(user);
            assertFalse(user.hasRole(roleName));
            authClient.userDelete(userName);
            authClient.roleRevokePermission(roleName, prefixBytes, ShellEtcdUtil.prefixEnd(prefixBytes));
            role = authClient.role(roleName);
            assertNotNull(role);
            assertEquals(0, role.getPermissionCount());
            authClient.roleDelete(roleName);
        } finally {
            authClient.close();
        }
        // 管理员错误密码应连接失败
        ShellEtcdV2Client badClient = new ShellEtcdV2Client(connect(AUTH_HOST, "root", "bad-password"));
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

    @Test
    public void testConnectFailureAndDisabledDriverGuard() {
        ShellConnect connect = connect("127.0.0.1:1", null, null);
        assertEquals(ShellPrototype.ETCD, connect.getType());
        assertEquals(ShellEtcdProtocolVersion.V2, ShellEtcdProtocolVersion.get(connect));
        ShellConnect v3Connect = new ShellConnect();
        assertEquals(ShellEtcdProtocolVersion.V3, ShellEtcdProtocolVersion.get(v3Connect));
        ShellEtcdProtocolVersion.V3.storeTo(v3Connect);
        assertEquals(ShellEtcdProtocolVersion.V3, ShellEtcdProtocolVersion.get(v3Connect));
        assertEquals(ShellPrototype.ETCD, v3Connect.getType());
        ShellEtcdV2Client badClient = new ShellEtcdV2Client(connect);
        try {
            badClient.start(1000);
            throw new AssertionError("connect to unreachable endpoint should fail");
        } catch (ShellException expected) {
            assertNotNull(expected.getMessage());
        } finally {
            badClient.close();
        }
    }

    @Test
    public void testCommandsAndQueryScript() throws Exception {
        String put = this.executor.execute(this.client, List.of("put", PREFIX + "cmd/a", "v1"));
        assertEquals("OK", put);
        String get = this.executor.execute(this.client, List.of("get", PREFIX + "cmd/a"));
        assertTrue(get, get.contains(PREFIX + "cmd/a"));
        assertTrue(get, get.contains("v1"));
        String ls = this.executor.execute(this.client, List.of("ls", PREFIX + "cmd/"));
        assertTrue(ls, ls.contains(PREFIX + "cmd/a"));
        EtcdCommandResult leasedPut = this.executor.executeResult(this.client,
                List.of("put", PREFIX + "cmd/t", "x", "--ttl", "30"));
        assertEquals("OK", leasedPut.getOutput());
        ShellEtcdKV leased = this.client.get(PREFIX + "cmd/t");
        assertNotNull(leased);
        assertTrue(leased.hasLease());
        String ttl = this.executor.execute(this.client, List.of("lease", "timetolive", leased.getLease()));
        assertTrue(ttl, ttl.contains("leaseID: " + leased.getLease()));
        assertTrue(ttl, ttl.contains(PREFIX + "cmd/t"));
        EtcdCommandResult status = this.executor.executeResult(this.client, List.of("status"));
        assertNotNull(status.getStatus());
        assertNotNull(status.getStatus().getVersion());
        EtcdCommandResult version = this.executor.executeResult(this.client, List.of("version"));
        assertNotNull(version.getVersion());
        assertNotNull(version.getVersion().getServerVersion());
        EtcdCommandResult members = this.executor.executeResult(this.client, List.of("member", "list"));
        assertNotNull(members.getMembers());
        assertFalse(members.getMembers().isEmpty());
        EtcdCommandResult alarms = this.executor.executeResult(this.client, List.of("alarm", "list"));
        assertNotNull(alarms.getAlarms());
        String revoke = this.executor.execute(this.client, List.of("lease", "revoke", leased.getLease()));
        assertTrue(revoke, revoke.contains("revoked"));
        assertNull(this.client.get(PREFIX + "cmd/t"));
        String del = this.executor.execute(this.client, List.of("del", PREFIX + "cmd/a"));
        assertEquals("Deleted keys: 1", del);
        // 查询脚本
        ShellEtcdQueryResult script = ShellEtcdQueryResult.execute(this.client,
                "put " + PREFIX + "q/v1 hello\nls " + PREFIX + "q/\nstatus\nversion\n");
        assertTrue(script.getMessage(), script.isSuccess());
        assertTrue(script.getOutput(), script.getOutput().contains("OK"));
        assertTrue(script.getOutput(), script.getOutput().contains(PREFIX + "q/v1"));
        assertEquals(4, script.getCommands().size());
        ShellEtcdQueryResult failed = ShellEtcdQueryResult.execute(this.client,
                "put " + PREFIX + "q/v2 world\nbad-command arg\n");
        assertFalse(failed.isSuccess());
        assertTrue(failed.getMessage(), failed.getMessage().startsWith("Line 2:"));
        assertNotNull(this.client.get(PREFIX + "q/v2"));
    }
}