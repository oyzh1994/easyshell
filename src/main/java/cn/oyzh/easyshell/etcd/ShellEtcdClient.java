package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHistoryResult;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMetrics;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellConnState;
import javafx.beans.property.ObjectProperty;

import java.util.List;

/**
 * etcd 客户端接口（统一 v2/v3 公共能力）
 *
 * @author oyzh
 * @since 2026-12-28
 */
public interface ShellEtcdClient extends ShellBaseClient {

    /**
     * 获取连接
     *
     * @return 连接
     */
    @Override
    ShellConnect getShellConnect();

    /**
     * 获取状态属性
     *
     * @return 状态属性
     */
    @Override
    ObjectProperty<ShellConnState> stateProperty();

    /**
     * 是否已连接
     *
     * @return 结果
     */
    @Override
    boolean isConnected();

    /**
     * 关闭客户端
     */
    @Override
    void close();

    /**
     * 获取版本信息
     *
     * @return 版本信息
     */
    ShellEtcdVersion version();

    /**
     * 获取运行时监控指标
     *
     * @return 监控指标
     */
    ShellEtcdMetrics metrics();

    /**
     * 获取端点状态
     *
     * @return 状态
     */
    ShellEtcdStatus status();

    /**
     * 获取集群成员
     *
     * @return 集群成员
     */
    List<ShellEtcdMember> members();

    /**
     * 获取告警列表
     *
     * @return 告警列表
     */
    List<ShellEtcdAlarm> alarms();

    /**
     * 是否启用认证
     *
     * @return 结果
     */
    boolean authEnabled();

    /**
     * 启用认证
     */
    void authEnable();

    /**
     * 关闭认证
     */
    void authDisable();

    /**
     * 获取用户名列表
     *
     * @return 用户名列表
     */
    List<String> userNames();

    /**
     * 获取用户
     *
     * @param name 用户名
     * @return 用户
     */
    ShellEtcdUser user(String name);

    /**
     * 获取全部用户
     *
     * @return 用户列表
     */
    List<ShellEtcdUser> users();

    /**
     * 添加用户
     *
     * @param user     用户名
     * @param password 密码
     */
    void userAdd(String user, String password);

    /**
     * 删除用户
     *
     * @param user 用户名
     */
    void userDelete(String user);

    /**
     * 修改用户密码
     *
     * @param user     用户名
     * @param password 密码
     */
    void userChangePassword(String user, String password);

    /**
     * 授予用户角色
     *
     * @param user 用户名
     * @param role 角色名
     */
    void userGrantRole(String user, String role);

    /**
     * 撤销用户角色
     *
     * @param user 用户名
     * @param role 角色名
     */
    void userRevokeRole(String user, String role);

    /**
     * 获取角色名列表
     *
     * @return 角色名列表
     */
    List<String> roleNames();

    /**
     * 获取角色
     *
     * @param name 角色名
     * @return 角色
     */
    ShellEtcdRole role(String name);

    /**
     * 获取全部角色
     *
     * @return 角色列表
     */
    List<ShellEtcdRole> roles();

    /**
     * 添加角色
     *
     * @param role 角色名
     */
    void roleAdd(String role);

    /**
     * 删除角色
     *
     * @param role 角色名
     */
    void roleDelete(String role);

    /**
     * 授予角色权限
     *
     * @param role     角色名
     * @param key      键
     * @param prefix   是否前缀匹配
     * @param permType 权限类型
     */
    void roleGrantPermission(String role, String key, boolean prefix, String permType);

    /**
     * 授予角色权限
     *
     * @param role     角色名
     * @param key      键
     * @param rangeEnd 范围结束值
     * @param permType 权限类型
     */
    void roleGrantPermission(String role, byte[] key, byte[] rangeEnd, String permType);

    /**
     * 撤销角色权限
     *
     * @param role     角色名
     * @param key      键
     * @param rangeEnd 范围结束值
     */
    void roleRevokePermission(String role, byte[] key, byte[] rangeEnd);

    /**
     * 获取键列表
     *
     * @param prefix 前缀
     * @return 键列表
     */
    List<ShellEtcdKV> keys(String prefix);

    /**
     * 获取键值列表
     *
     * @param prefix 前缀
     * @param limit  最大数量
     * @return 键值列表
     */
    List<ShellEtcdKV> entries(String prefix, int limit);

    /**
     * 获取实际连接端点
     *
     * @return 端点地址
     */
    String endpoint();

    /**
     * 按键前缀计数
     *
     * @param prefix 前缀
     * @return 数量
     */
    long count(String prefix);

    /**
     * 获取键值
     *
     * @param key 键
     * @return 键值
     */
    ShellEtcdKV get(String key);

    /**
     * 获取键历史版本
     *
     * @param key 键
     * @return 历史结果
     */
    ShellEtcdHistoryResult keyHistory(String key);

    /**
     * 写入键值
     *
     * @param key     键
     * @param value   值
     * @param leaseId 租约id
     * @return 响应头
     */
    ShellEtcdHeader put(String key, byte[] value, String leaseId);

    /**
     * 删除键
     *
     * @param key 键
     * @return 删除数量
     */
    long delete(String key);

    /**
     * 按前缀删除
     *
     * @param prefix 前缀
     * @return 删除数量
     */
    long deletePrefix(String prefix);

    /**
     * 授予租约
     *
     * @param ttl 存活时间（秒）
     * @return 租约
     */
    ShellEtcdLease grantLease(long ttl);

    /**
     * 撤销租约
     *
     * @param leaseId 租约id
     */
    void revokeLease(String leaseId);

    /**
     * 查询租约存活时间
     *
     * @param leaseId 租约id
     * @param keys    是否包含键
     * @return 租约
     */
    ShellEtcdLease timeToLive(String leaseId, boolean keys);

    /**
     * 续期租约
     *
     * @param leaseId 租约id
     * @return 租约
     */
    ShellEtcdLease keepAlive(String leaseId);

    /**
     * 是否支持历史版本
     *
     * @return 结果
     */
    default boolean supportsHistory() {
        return true;
    }
}