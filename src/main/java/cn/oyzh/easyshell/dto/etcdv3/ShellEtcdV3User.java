package cn.oyzh.easyshell.dto.etcdv3;

import io.etcd.jetcd.auth.AuthUserGetResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3用户（包含已授予的角色列表）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3User {

    /**
     * 用户名
     */
    private String name;

    /**
     * 已授予的角色
     */
    private List<String> roles = new ArrayList<>();

    /**
     * 由用户查询结果转换
     *
     * @param name     用户名
     * @param response 用户查询响应
     * @return 用户
     */
    public static ShellEtcdV3User from(String name, AuthUserGetResponse response) {
        ShellEtcdV3User user = new ShellEtcdV3User();
        user.name = name;
        if (response != null && response.getRoles() != null) {
            user.roles = new ArrayList<>(response.getRoles());
        }
        return user;
    }

    /**
     * 获取用户名
     *
     * @return 用户名
     */
    public String getName() {
        return name;
    }

    /**
     * 设置用户名
     *
     * @param name 用户名
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取角色列表
     *
     * @return 角色列表
     */
    public List<String> getRoles() {
        return roles;
    }

    /**
     * 设置角色列表
     *
     * @param roles 角色列表
     */
    public void setRoles(List<String> roles) {
        this.roles = roles == null ? new ArrayList<>() : roles;
    }

    /**
     * 获取角色展示文本
     *
     * @return 角色展示文本
     */
    public String getRolesText() {
        return this.roles == null ? "" : String.join(", ", this.roles);
    }

    /**
     * 是否拥有指定角色
     *
     * @param role 角色名
     * @return 结果
     */
    public boolean hasRole(String role) {
        return this.roles != null && this.roles.contains(role);
    }
}