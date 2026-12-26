package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Permission;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Role;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3User;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3认证用户管理集成测试
 *
 * <p>认证端点通过 -Detcd.auth.host 覆盖（默认 127.0.0.1:2381，root/123456），用于
 * 角色/用户/权限增删改查联调；无认证端点通过 -Detcd.host 覆盖（默认 127.0.0.1:2379），
 * 仅用于认证开关的开启/关闭往返验证，结束后恢复原状态。端点不可达时 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3AuthIntegrationTest {

    /**
     * 无认证端点
     */
    private static final String HOST = System.getProperty("etcdv3.host", "127.0.0.1:2379");

    /**
     * 认证端点
     */
    private static final String AUTH_HOST = System.getProperty("etcdv3.auth.host", "127.0.0.1:2381");

    /**
     * 认证端点管理员用户名
     */
    private static final String AUTH_USER = System.getProperty("etcdv3.auth.user", "root");

    /**
     * 认证端点管理员密码
     */
    private static final String AUTH_PASSWORD = System.getProperty("etcdv3.auth.password", "123456");

    /**
     * 无认证端点是否可达
     */
    private static boolean reachable;

    /**
     * 认证端点是否可达
     */
    private static boolean authReachable;

    /**
     * 初始化测试环境
     */
    @BeforeClass
    public static void setUp() {
        reachable = probe(HOST);
        authReachable = probe(AUTH_HOST);
    }

    /**
     * 探测端点是否可达
     *
     * @param host 主机与端口
     * @return 结果
     */
    private static boolean probe(String host) {
        String[] parts = host.split(":");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(parts[0], Integer.parseInt(parts[1])), 800);
            return true;
        } catch (IOException | NumberFormatException e) {
            return false;
        }
    }

    /**
     * 打开客户端
     *
     * @param host     主机与端口
     * @param user     用户名
     * @param password 密码
     * @return 客户端
     */
    private static ShellEtcdV3Client open(String host, String user, String password) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCDV3);
        connect.setName("it-etcdv3-auth");
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(10);
        connect.setReadonly(false);
        ShellEtcdV3Client client = new ShellEtcdV3Client(connect);
        client.start(5000);
        return client;
    }

    /**
     * 校验认证端点：认证状态、内置root角色与用户列表
     */
    @Test
    public void reportsAuthStatusAndBuiltinRoot() {
        Assume.assumeTrue("认证 etcdv3 端点不可达: " + AUTH_HOST, authReachable);
        ShellEtcdV3Client client = open(AUTH_HOST, AUTH_USER, AUTH_PASSWORD);
        try {
            assertTrue("认证端点应报告已开启认证", client.authEnabled());

            List<String> userNames = client.userNames();
            assertTrue("用户列表应包含管理员", userNames.contains(AUTH_USER));
            ShellEtcdV3User admin = client.user(AUTH_USER);
            assertNotNull(admin);
            assertEquals(AUTH_USER, admin.getName());
            assertTrue("管理员应拥有root角色", admin.hasRole(ShellEtcdV3Role.ROOT));

            List<ShellEtcdV3User> users = client.users();
            assertEquals(userNames.size(), users.size());

            List<String> roleNames = client.roleNames();
            List<ShellEtcdV3Role> roles = client.roles();
            assertFalse(roles.isEmpty());
            ShellEtcdV3Role first = roles.get(0);
            assertTrue("roles()应置顶内置root角色", first.isRoot());
            assertTrue(first.isBuiltin());
            assertTrue("内置root角色应拥有全部键读写权限", first.getPermissions().size() == 1 && first.getPermissions().get(0).isAllRange());
            assertEquals("内置root角色只应出现一次", 1, roles.stream().filter(ShellEtcdV3Role::isRoot).count());
            assertEquals("roles()应包含服务端全部角色与内置root", roleNames.size() + 1, roles.size());
            for (String roleName : roleNames) {
                assertTrue("roles()缺少角色: " + roleName, roles.stream().anyMatch(role -> roleName.equals(role.getName())));
            }
        } finally {
            client.close();
        }
    }

    /**
     * 校验角色、用户、权限、密码的完整增删改查流程
     */
    @Test
    public void managesRolesUsersAndPermissions() {
        Assume.assumeTrue("认证 etcdv3 端点不可达: " + AUTH_HOST, authReachable);
        ShellEtcdV3Client client = open(AUTH_HOST, AUTH_USER, AUTH_PASSWORD);
        String suffix = Long.toString(System.nanoTime(), 36);
        String role = "it_role_" + suffix;
        String user = "it_user_" + suffix;
        String prefixKey = "/it/" + suffix + "/";
        String singleKey = "/it/" + suffix + "/single";
        String initPassword = "init-pass-" + suffix;
        String nextPassword = "next-pass-" + suffix;
        try {
            // 角色：新增、查询
            client.roleAdd(role);
            assertTrue("角色列表应包含新增角色", client.roleNames().contains(role));
            ShellEtcdV3Role created = client.role(role);
            assertNotNull(created);
            assertEquals(role, created.getName());
            assertFalse(created.isRoot());
            assertFalse(created.isBuiltin());
            assertEquals("新增角色不应有权限", 0, created.getPermissionCount());

            // 权限：授予前缀权限与单键权限
            client.roleGrantPermission(role, prefixKey, true, ShellEtcdV3Permission.READWRITE);
            client.roleGrantPermission(role, singleKey, false, ShellEtcdV3Permission.READ);
            ShellEtcdV3Role granted = client.role(role);
            assertEquals("角色应有2条权限", 2, granted.getPermissionCount());
            ShellEtcdV3Permission prefixPerm = granted.getPermissions().stream().filter(ShellEtcdV3Permission::isPrefix).findFirst().orElse(null);
            assertNotNull("应包含前缀权限", prefixPerm);
            assertEquals(prefixKey, prefixPerm.getKeyText());
            assertEquals(ShellEtcdV3Permission.READWRITE, prefixPerm.getPermType());
            ShellEtcdV3Permission singlePerm = granted.getPermissions().stream().filter(ShellEtcdV3Permission::isSingleKey).findFirst().orElse(null);
            assertNotNull("应包含单键权限", singlePerm);
            assertEquals(singleKey, singlePerm.getKeyText());
            assertEquals(ShellEtcdV3Permission.READ, singlePerm.getPermType());

            // roles() 包含新增角色且内置root置顶
            List<ShellEtcdV3Role> roles = client.roles();
            assertTrue(roles.get(0).isRoot());
            assertTrue("roles()应包含新增角色", roles.stream().anyMatch(item -> role.equals(item.getName())));

            // 用户：新增、授予角色、查询
            client.userAdd(user, initPassword);
            assertTrue("用户列表应包含新增用户", client.userNames().contains(user));
            client.userGrantRole(user, role);
            ShellEtcdV3User added = client.user(user);
            assertNotNull(added);
            assertTrue("用户应拥有刚授予的角色", added.hasRole(role));

            // 新用户可用新密码连接并正确报告认证状态
            ShellEtcdV3Client userClient = open(AUTH_HOST, user, initPassword);
            try {
                assertTrue("普通用户连接应可用", userClient.isConnected());
                assertTrue("普通用户连接应报告已开启认证", userClient.authEnabled());
            } finally {
                userClient.close();
            }

            // 修改密码：旧密码失效，新密码可用
            client.userChangePassword(user, nextPassword);
            assertThrows("旧密码应失效", ShellException.class, () -> {
                ShellEtcdV3Client bad = open(AUTH_HOST, user, initPassword);
                bad.close();
            });
            ShellEtcdV3Client nextClient = open(AUTH_HOST, user, nextPassword);
            try {
                assertTrue("修改后的新密码应可连接", nextClient.isConnected());
            } finally {
                nextClient.close();
            }

            // 撤销角色
            client.userRevokeRole(user, role);
            ShellEtcdV3User revoked = client.user(user);
            assertFalse("用户角色应已被撤销", revoked.hasRole(role));

            // 删除用户
            client.userDelete(user);
            assertFalse("用户列表不应包含已删除用户", client.userNames().contains(user));

            // 撤销权限并删除角色
            byte[] prefixBytes = ShellEtcdV3Util.bytes(prefixKey);
            client.roleRevokePermission(role, prefixBytes, ShellEtcdV3Util.prefixEnd(prefixBytes));
            client.roleRevokePermission(role, ShellEtcdV3Util.bytes(singleKey), new byte[0]);
            assertEquals("权限应已全部撤销", 0, client.role(role).getPermissionCount());
            client.roleDelete(role);
            assertFalse("角色列表不应包含已删除角色", client.roleNames().contains(role));
        } finally {
            // 清理可能残留的测试对象
            try {
                ShellEtcdV3User remaining = client.user(user);
                if (remaining != null) {
                    client.userDelete(user);
                }
            } catch (Throwable ignored) {
            }
            try {
                ShellEtcdV3Role remaining = client.role(role);
                if (remaining != null) {
                    byte[] prefixBytes = ShellEtcdV3Util.bytes(prefixKey);
                    client.roleRevokePermission(role, prefixBytes, ShellEtcdV3Util.prefixEnd(prefixBytes));
                    client.roleRevokePermission(role, ShellEtcdV3Util.bytes(singleKey), new byte[0]);
                    client.roleDelete(role);
                }
            } catch (Throwable ignored) {
            }
            client.close();
        }
    }

    /**
     * 校验无认证端点上的认证开关往返：仅建root用户不开启认证时应仍报告关闭
     */
    @Test
    public void togglesAuthenticationOnNoAuthEndpoint() {
        Assume.assumeTrue("无认证 etcdv3 端点不可达: " + HOST, reachable);
        ShellEtcdV3Client client = open(HOST, null, null);
        String password = "it-root-" + Long.toString(System.nanoTime(), 36);
        boolean rootPrepared = false;
        try {
            assertFalse("无认证端点初始应报告未开启认证", client.authEnabled());
            Assume.assumeFalse("无认证端点已存在root用户，跳过认证开关往返测试", client.userNames().contains(ShellEtcdV3Role.ROOT));

            // 仅创建root用户并授予root角色，不开启认证
            client.userAdd(ShellEtcdV3Role.ROOT, password);
            rootPrepared = true;
            client.userGrantRole(ShellEtcdV3Role.ROOT, ShellEtcdV3Role.ROOT);
            assertFalse("仅存在root用户但未开启认证时应仍报告未开启", client.authEnabled());

            // 开启认证
            client.authEnable();
            assertTrue("开启认证后应报告已开启", client.authEnabled());

            // 使用root凭据连接，校验后可关闭认证
            ShellEtcdV3Client rootClient = open(HOST, ShellEtcdV3Role.ROOT, password);
            try {
                assertTrue(rootClient.isConnected());
                assertTrue("root连接应报告已开启认证", rootClient.authEnabled());
                assertTrue("root连接应可读取用户列表", rootClient.userNames().contains(ShellEtcdV3Role.ROOT));
                rootClient.authDisable();
            } finally {
                rootClient.close();
            }
            assertFalse("关闭认证后应恢复报告未开启", client.authEnabled());
        } finally {
            // 兜底恢复：若认证仍开启则用root凭据关闭，随后删除root用户
            try {
                if (rootPrepared && client.authEnabled()) {
                    ShellEtcdV3Client rootClient = open(HOST, ShellEtcdV3Role.ROOT, password);
                    try {
                        rootClient.authDisable();
                    } finally {
                        rootClient.close();
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                if (client.userNames().contains(ShellEtcdV3Role.ROOT)) {
                    client.userDelete(ShellEtcdV3Role.ROOT);
                }
            } catch (Throwable ignored) {
            }
            client.close();
        }
    }
}