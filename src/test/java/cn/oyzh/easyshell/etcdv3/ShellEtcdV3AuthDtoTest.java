package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.etcd.ShellEtcdUtil;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdPermission;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import com.google.protobuf.ByteString;
import io.etcd.jetcd.auth.AuthRoleGetResponse;
import io.etcd.jetcd.auth.AuthUserGetResponse;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3认证DTO单元测试
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3AuthDtoTest {

    /**
     * 构造proto权限
     *
     * @param type     权限类型
     * @param key      键
     * @param rangeEnd 范围结束键
     * @return proto权限
     */
    private static io.etcd.jetcd.api.Permission proto(io.etcd.jetcd.api.Permission.Type type, byte[] key, byte[] rangeEnd) {
        io.etcd.jetcd.api.Permission.Builder builder = io.etcd.jetcd.api.Permission.newBuilder().setPermType(type);
        if (key != null) {
            builder.setKey(ByteString.copyFrom(key));
        }
        if (rangeEnd != null) {
            builder.setRangeEnd(ByteString.copyFrom(rangeEnd));
        }
        return builder.build();
    }

    /**
     * 校验角色权限解析：前缀、单键、全部键
     */
    @Test
    public void parsesRolePermissions() {
        byte[] prefix = "/app/".getBytes(StandardCharsets.UTF_8);
        byte[] single = "/app/config".getBytes(StandardCharsets.UTF_8);
        io.etcd.jetcd.api.AuthRoleGetResponse proto = io.etcd.jetcd.api.AuthRoleGetResponse.newBuilder()
                .addPerm(proto(io.etcd.jetcd.api.Permission.Type.READWRITE, prefix, ShellEtcdUtil.prefixEnd(prefix)))
                .addPerm(proto(io.etcd.jetcd.api.Permission.Type.READ, single, new byte[0]))
                .addPerm(proto(io.etcd.jetcd.api.Permission.Type.READWRITE, new byte[]{0}, new byte[]{0}))
                .build();
        ShellEtcdRole role = ShellEtcdV3Mapper.role("ops", new AuthRoleGetResponse(proto));
        assertEquals("ops", role.getName());
        assertFalse(role.isRoot());
        assertFalse(role.isBuiltin());
        assertEquals(3, role.getPermissionCount());
        assertEquals(ShellI18nHelper.etcdNo(), role.getBuiltinText());

        ShellEtcdPermission prefixPerm = role.getPermissions().get(0);
        assertEquals(ShellEtcdPermission.READWRITE, prefixPerm.getPermType());
        assertEquals("/app/", prefixPerm.getKeyText());
        assertTrue(prefixPerm.isPrefix());
        assertFalse(prefixPerm.isSingleKey());
        assertFalse(prefixPerm.isAllRange());
        assertEquals(ShellI18nHelper.etcdPermPrefix("/app/"), prefixPerm.getRangeText());

        ShellEtcdPermission singlePerm = role.getPermissions().get(1);
        assertEquals(ShellEtcdPermission.READ, singlePerm.getPermType());
        assertTrue(singlePerm.isSingleKey());
        assertFalse(singlePerm.isPrefix());
        assertFalse(singlePerm.isAllRange());
        assertEquals(ShellI18nHelper.etcdPermSingleKey(), singlePerm.getRangeText());

        ShellEtcdPermission allPerm = role.getPermissions().get(2);
        assertTrue(allPerm.isAllRange());
        assertFalse(allPerm.isSingleKey());
        assertFalse(allPerm.isPrefix());
        assertEquals(ShellI18nHelper.etcdPermAllKeys(), allPerm.getRangeText());
        assertEquals("READWRITE · \\0 · " + ShellI18nHelper.etcdPermAllKeys(), allPerm.summary());
    }

    /**
     * 校验自定义范围权限的展示文本
     */
    @Test
    public void formatsCustomRangePermission() {
        ShellEtcdPermission permission = new ShellEtcdPermission();
        permission.setPermType(ShellEtcdPermission.WRITE);
        permission.setKey("a".getBytes(StandardCharsets.UTF_8));
        permission.setRangeEnd("z".getBytes(StandardCharsets.UTF_8));
        assertFalse(permission.isPrefix());
        assertFalse(permission.isSingleKey());
        assertFalse(permission.isAllRange());
        assertEquals(ShellI18nHelper.etcdPermRange("a", "z"), permission.getRangeText());
        assertEquals("WRITE · a · " + ShellI18nHelper.etcdPermRange("a", "z"), permission.summary());
    }

    /**
     * 校验权限类型规范化
     */
    @Test
    public void normalizesPermissionTypes() {
        assertArrayEquals(new String[]{ShellEtcdPermission.READWRITE, ShellEtcdPermission.READ, ShellEtcdPermission.WRITE}, ShellEtcdPermission.types());
        assertEquals(ShellEtcdPermission.READWRITE, ShellEtcdPermission.normalizeType(" readwrite "));
        assertEquals(ShellEtcdPermission.READ, ShellEtcdPermission.normalizeType("read"));
        assertEquals(ShellEtcdPermission.WRITE, ShellEtcdPermission.normalizeType("Write"));
        assertNull(ShellEtcdPermission.normalizeType("delete"));
        assertNull(ShellEtcdPermission.normalizeType(null));
    }

    /**
     * 校验内置root角色
     */
    @Test
    public void buildsBuiltinRootRole() {
        assertTrue(ShellEtcdRole.isRoot("root"));
        assertFalse(ShellEtcdRole.isRoot("ops"));
        assertFalse(ShellEtcdRole.isRoot(null));

        ShellEtcdRole root = ShellEtcdRole.root();
        assertEquals(ShellEtcdRole.ROOT, root.getName());
        assertTrue(root.isRoot());
        assertTrue(root.isBuiltin());
        assertEquals(1, root.getPermissionCount());
        assertEquals(ShellI18nHelper.etcdYes(), root.getBuiltinText());
        ShellEtcdPermission permission = root.getPermissions().get(0);
        assertTrue(permission.isAllRange());
        assertEquals(ShellEtcdPermission.READWRITE, permission.getPermType());
        assertTrue(Arrays.equals(new byte[]{0}, permission.getKeyBytes()));
        assertTrue(Arrays.equals(new byte[]{0}, permission.getRangeEndBytes()));
    }

    /**
     * 校验用户解析与角色判断
     */
    @Test
    public void parsesUserRoles() {
        io.etcd.jetcd.api.AuthUserGetResponse proto = io.etcd.jetcd.api.AuthUserGetResponse.newBuilder()
                .addRoles("root")
                .addRoles("ops")
                .build();
        ShellEtcdUser user = ShellEtcdV3Mapper.user("alice", new AuthUserGetResponse(proto));
        assertEquals("alice", user.getName());
        assertEquals(2, user.getRoles().size());
        assertTrue(user.hasRole("root"));
        assertTrue(user.hasRole("ops"));
        assertFalse(user.hasRole("dev"));
        assertFalse(user.hasRole(null));
        assertTrue(user.getRolesText().contains("root"));
        assertTrue(user.getRolesText().contains("ops"));

        ShellEtcdUser empty = ShellEtcdV3Mapper.user("bob", null);
        assertEquals("bob", empty.getName());
        assertNotNull(empty.getRoles());
        assertTrue(empty.getRoles().isEmpty());
        assertEquals("", empty.getRolesText());
    }

    /**
     * 校验字节展示：可打印UTF-8直显，不可打印转义
     */
    @Test
    public void displaysBinaryBytes() {
        assertEquals("中文/key", ShellEtcdUtil.display("中文/key".getBytes(StandardCharsets.UTF_8)));
        assertEquals("\\0", ShellEtcdUtil.display(new byte[]{0}));
        assertEquals("a\\x01b", ShellEtcdUtil.display(new byte[]{'a', 1, 'b'}));
        assertEquals("", ShellEtcdUtil.display(new byte[0]));
    }

    /**
     * 校验字节数组相等
     *
     * @param expected 期望
     * @param actual   实际
     */
    private static void assertArrayEquals(String[] expected, String[] actual) {
        assertEquals(expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i]);
        }
    }
}