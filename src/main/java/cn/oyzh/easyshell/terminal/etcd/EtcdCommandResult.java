package cn.oyzh.easyshell.terminal.etcd;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;

import java.util.List;

/**
 * etcd命令执行结果（包含文本输出与结构化数据，供查询结果页使用）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdCommandResult {

    /**
     * 规范命令名
     */
    private String command;

    /**
     * 目标（键、前缀、租约id等）
     */
    private String target;

    /**
     * 文本输出
     */
    private String output = "";

    /**
     * 单键查询结果
     */
    private ShellEtcdKV kv;

    /**
     * 键列表查询结果
     */
    private List<ShellEtcdKV> kvs;

    /**
     * 是否只查询键名
     */
    private boolean keysOnly;

    /**
     * 键列表是否包含值
     */
    private boolean valuesLoaded;

    /**
     * 单键关联租约的剩余TTL（秒），小于0表示未获取或无租约
     */
    private long leaseTtl = -1;

    /**
     * 端点状态
     */
    private ShellEtcdStatus status;

    /**
     * 版本信息
     */
    private ShellEtcdVersion version;

    /**
     * 集群成员
     */
    private List<ShellEtcdMember> members;

    /**
     * 租约
     */
    private ShellEtcdLease lease;

    /**
     * 告警
     */
    private List<ShellEtcdAlarm> alarms;

    /**
     * 获取规范命令名
     *
     * @return 命令名
     */
    public String getCommand() {
        return command;
    }

    /**
     * 设置规范命令名
     *
     * @param command 命令名
     */
    public void setCommand(String command) {
        this.command = command;
    }

    /**
     * 获取目标
     *
     * @return 目标
     */
    public String getTarget() {
        return target;
    }

    /**
     * 设置目标
     *
     * @param target 目标
     */
    public void setTarget(String target) {
        this.target = target;
    }

    /**
     * 获取文本输出
     *
     * @return 文本输出
     */
    public String getOutput() {
        return output;
    }

    /**
     * 设置文本输出
     *
     * @param output 文本输出
     */
    public void setOutput(String output) {
        this.output = output;
    }

    /**
     * 获取单键查询结果
     *
     * @return 单键查询结果
     */
    public ShellEtcdKV getKv() {
        return kv;
    }

    /**
     * 设置单键查询结果
     *
     * @param kv 单键查询结果
     */
    public void setKv(ShellEtcdKV kv) {
        this.kv = kv;
    }

    /**
     * 获取键列表查询结果
     *
     * @return 键列表查询结果
     */
    public List<ShellEtcdKV> getKvs() {
        return kvs;
    }

    /**
     * 设置键列表查询结果
     *
     * @param kvs 键列表查询结果
     */
    public void setKvs(List<ShellEtcdKV> kvs) {
        this.kvs = kvs;
    }

    /**
     * 是否只查询键名
     *
     * @return 结果
     */
    public boolean isKeysOnly() {
        return keysOnly;
    }

    /**
     * 设置是否只查询键名
     *
     * @param keysOnly 是否只查询键名
     */
    public void setKeysOnly(boolean keysOnly) {
        this.keysOnly = keysOnly;
    }

    /**
     * 键列表是否包含值
     *
     * @return 结果
     */
    public boolean isValuesLoaded() {
        return valuesLoaded;
    }

    /**
     * 设置键列表是否包含值
     *
     * @param valuesLoaded 是否包含值
     */
    public void setValuesLoaded(boolean valuesLoaded) {
        this.valuesLoaded = valuesLoaded;
    }

    /**
     * 获取单键关联租约的剩余TTL（秒）
     *
     * @return 剩余TTL（秒），小于0表示未获取或无租约
     */
    public long getLeaseTtl() {
        return leaseTtl;
    }

    /**
     * 设置单键关联租约的剩余TTL（秒）
     *
     * @param leaseTtl 剩余TTL（秒）
     */
    public void setLeaseTtl(long leaseTtl) {
        this.leaseTtl = leaseTtl;
    }

    /**
     * 获取端点状态
     *
     * @return 端点状态
     */
    public ShellEtcdStatus getStatus() {
        return status;
    }

    /**
     * 设置端点状态
     *
     * @param status 端点状态
     */
    public void setStatus(ShellEtcdStatus status) {
        this.status = status;
    }

    /**
     * 获取版本信息
     *
     * @return 版本信息
     */
    public ShellEtcdVersion getVersion() {
        return version;
    }

    /**
     * 设置版本信息
     *
     * @param version 版本信息
     */
    public void setVersion(ShellEtcdVersion version) {
        this.version = version;
    }

    /**
     * 获取集群成员
     *
     * @return 集群成员
     */
    public List<ShellEtcdMember> getMembers() {
        return members;
    }

    /**
     * 设置集群成员
     *
     * @param members 集群成员
     */
    public void setMembers(List<ShellEtcdMember> members) {
        this.members = members;
    }

    /**
     * 获取租约
     *
     * @return 租约
     */
    public ShellEtcdLease getLease() {
        return lease;
    }

    /**
     * 设置租约
     *
     * @param lease 租约
     */
    public void setLease(ShellEtcdLease lease) {
        this.lease = lease;
    }

    /**
     * 获取告警
     *
     * @return 告警
     */
    public List<ShellEtcdAlarm> getAlarms() {
        return alarms;
    }

    /**
     * 设置告警
     *
     * @param alarms 告警
     */
    public void setAlarms(List<ShellEtcdAlarm> alarms) {
        this.alarms = alarms;
    }
}