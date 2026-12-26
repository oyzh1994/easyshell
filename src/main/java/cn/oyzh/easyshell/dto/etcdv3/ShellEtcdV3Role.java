package cn.oyzh.easyshell.dto.etcdv3;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import io.etcd.jetcd.auth.AuthRoleGetResponse;
import io.etcd.jetcd.auth.Permission;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3角色（包含授予的键权限列表）
 *
 * <p>etcdv3内置的root角色不会出现在roleList/roleGet中，由 {@link #root()} 构造。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3Role {

    /**
     * 内置root角色名
     */
    public static final String ROOT = "root";

    /**
     * 角色名
     */
    private String name;

    /**
     * 是否内置角色（仅root）
     */
    private boolean builtin;

    /**
     * 权限列表
     */
    private List<ShellEtcdV3Permission> permissions = new ArrayList<>();

    /**
     * 由角色查询结果转换
     *
     * @param name     角色名
     * @param response 角色查询响应
     * @return 角色
     */
    public static ShellEtcdV3Role from(String name, AuthRoleGetResponse response) {
        ShellEtcdV3Role role = new ShellEtcdV3Role();
        role.name = name;
        if (response != null && response.getPermissions() != null) {
            for (Permission permission : response.getPermissions()) {
                ShellEtcdV3Permission item = ShellEtcdV3Permission.from(permission);
                if (item != null) {
                    role.permissions.add(item);
                }
            }
        }
        return role;
    }

    /**
     * 构造内置root角色（拥有全部键的读写权限）
     *
     * @return root角色
     */
    public static ShellEtcdV3Role root() {
        ShellEtcdV3Role role = new ShellEtcdV3Role();
        role.name = ROOT;
        role.builtin = true;
        role.permissions.add(ShellEtcdV3Permission.all());
        return role;
    }

    /**
     * 是否为内置root角色名
     *
     * @param name 角色名
     * @return 结果
     */
    public static boolean isRoot(String name) {
        return ROOT.equals(name);
    }

    /**
     * 获取角色名
     *
     * @return 角色名
     */
    public String getName() {
        return name;
    }

    /**
     * 设置角色名
     *
     * @param name 角色名
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 是否内置角色
     *
     * @return 结果
     */
    public boolean isBuiltin() {
        return builtin;
    }

    /**
     * 设置是否内置角色
     *
     * @param builtin 是否内置角色
     */
    public void setBuiltin(boolean builtin) {
        this.builtin = builtin;
    }

    /**
     * 是否内置root角色
     *
     * @return 结果
     */
    public boolean isRoot() {
        return isRoot(this.name);
    }

    /**
     * 获取权限列表
     *
     * @return 权限列表
     */
    public List<ShellEtcdV3Permission> getPermissions() {
        return permissions;
    }

    /**
     * 设置权限列表
     *
     * @param permissions 权限列表
     */
    public void setPermissions(List<ShellEtcdV3Permission> permissions) {
        this.permissions = permissions;
    }

    /**
     * 获取权限数量
     *
     * @return 权限数量
     */
    public int getPermissionCount() {
        return this.permissions == null ? 0 : this.permissions.size();
    }

    /**
     * 获取是否内置展示文本
     *
     * @return 展示文本
     */
    public String getBuiltinText() {
        return this.builtin ? ShellI18nHelper.etcdv3Yes() : ShellI18nHelper.etcdv3No();
    }
}