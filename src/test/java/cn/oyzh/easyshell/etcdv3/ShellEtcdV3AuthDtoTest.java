package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Permission;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Role;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3User;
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
                .addPerm(proto(io.etcd.jetcd.api.Permission.Type.READWRITE, prefix, ShellEtcdV3Util.prefixEnd(prefix)))
                .addPerm(proto(io.etcd.jetcd.api.Permission.Type.READ, single, new byte[0]))
                .addPerm(proto(io.etcd.jetcd.api.Permission.Type.READWRITE, new byte[]{0}, new byte[]{0}))
                .build();
        ShellEtcdV3Role role = ShellEtcdV3Role.from("ops", new AuthRoleGetResponse(proto));
        assertEquals("ops", role.getName());
        assertFalse(role.isRoot());
        assertFalse(role.isBuiltin());
        assertEquals(3, role.getPermissionCount());
        assertEquals(ShellI18nHelper.etcdv3No(), role.getBuiltinText());

        ShellEtcdV3Permission prefixPerm = role.getPermissions().get(0);
        assertEquals(ShellEtcdV3Permission.READWRITE, prefixPerm.getPermType());
        assertEquals("/app/", prefixPerm.getKeyText());
        assertTrue(prefixPerm.isPrefix());
        assertFalse(prefixPerm.isSingleKey());
        assertFalse(prefixPerm.isAllRange());
        assertEquals(ShellI18nHelper.etcdv3PermPrefix("/app/"), prefixPerm.getRangeText());

        ShellEtcdV3Permission singlePerm = role.getPermissions().get(1);
        assertEquals(ShellEtcdV3Permission.READ, singlePerm.getPermType());
        assertTrue(singlePerm.isSingleKey());
        assertFalse(singlePerm.isPrefix());
        assertFalse(singlePerm.isAllRange());
        assertEquals(ShellI18nHelper.etcdv3PermSingleKey(), singlePerm.getRangeText());

        ShellEtcdV3Permission allPerm = role.getPermissions().get(2);
        assertTrue(allPerm.isAllRange());
        assertFalse(allPerm.isSingleKey());
        assertFalse(allPerm.isPrefix());
        assertEquals(ShellI18nHelper.etcdv3PermAllKeys(), allPerm.getRangeText());
        assertEquals("READWRITE · \\0 · " + ShellI18nHelper.etcdv3PermAllKeys(), allPerm.summary());
    }

    /**
     * 校验自定义范围权限的展示文本
     */
    @Test
    public void formatsCustomRangePermission() {
        ShellEtcdV3Permission permission = new ShellEtcdV3Permission();
        permission.setPermType(ShellEtcdV3Permission.WRITE);
        permission.setKey("a".getBytes(StandardCharsets.UTF_8));
        permission.setRangeEnd("z".getBytes(StandardCharsets.UTF_8));
        assertFalse(permission.isPrefix());
        assertFalse(permission.isSingleKey());
        assertFalse(permission.isAllRange());
        assertEquals(ShellI18nHelper.etcdv3PermRange("a", "z"), permission.getRangeText());
        assertEquals("WRITE · a · " + ShellI18nHelper.etcdv3PermRange("a", "z"), permission.summary());
    }

    /**
     * 校验权限类型规范化
     */
    @Test
    public void normalizesPermissionTypes() {
        assertArrayEquals(new String[]{ShellEtcdV3Permission.READWRITE, ShellEtcdV3Permission.READ, ShellEtcdV3Permission.WRITE}, ShellEtcdV3Permission.types());
        assertEquals(ShellEtcdV3Permission.READWRITE, ShellEtcdV3Permission.normalizeType(" readwrite "));
        assertEquals(ShellEtcdV3Permission.READ, ShellEtcdV3Permission.normalizeType("read"));
        assertEquals(ShellEtcdV3Permission.WRITE, ShellEtcdV3Permission.normalizeType("Write"));
        assertNull(ShellEtcdV3Permission.normalizeType("delete"));
        assertNull(ShellEtcdV3Permission.normalizeType(null));
    }

    /**
     * 校验内置root角色
     */
    @Test
    public void buildsBuiltinRootRole() {
        assertTrue(ShellEtcdV3Role.isRoot("root"));
        assertFalse(ShellEtcdV3Role.isRoot("ops"));
        assertFalse(ShellEtcdV3Role.isRoot(null));

        ShellEtcdV3Role root = ShellEtcdV3Role.root();
        assertEquals(ShellEtcdV3Role.ROOT, root.getName());
        assertTrue(root.isRoot());
        assertTrue(root.isBuiltin());
        assertEquals(1, root.getPermissionCount());
        assertEquals(ShellI18nHelper.etcdv3Yes(), root.getBuiltinText());
        ShellEtcdV3Permission permission = root.getPermissions().get(0);
        assertTrue(permission.isAllRange());
        assertEquals(ShellEtcdV3Permission.READWRITE, permission.getPermType());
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
        ShellEtcdV3User user = ShellEtcdV3User.from("alice", new AuthUserGetResponse(proto));
        assertEquals("alice", user.getName());
        assertEquals(2, user.getRoles().size());
        assertTrue(user.hasRole("root"));
        assertTrue(user.hasRole("ops"));
        assertFalse(user.hasRole("dev"));
        assertFalse(user.hasRole(null));
        assertTrue(user.getRolesText().contains("root"));
        assertTrue(user.getRolesText().contains("ops"));

        ShellEtcdV3User empty = ShellEtcdV3User.from("bob", null);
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
        assertEquals("中文/key", ShellEtcdV3Util.display("中文/key".getBytes(StandardCharsets.UTF_8)));
        assertEquals("\\0", ShellEtcdV3Util.display(new byte[]{0}));
        assertEquals("a\\x01b", ShellEtcdV3Util.display(new byte[]{'a', 1, 'b'}));
        assertEquals("", ShellEtcdV3Util.display(new byte[0]));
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