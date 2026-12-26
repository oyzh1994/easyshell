package cn.oyzh.easyshell.terminal.etcdv3;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Alarm;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Member;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;

import java.util.List;

/**
 * etcdv3命令执行结果（包含文本输出与结构化数据，供查询结果页使用）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3CommandResult {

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
    private ShellEtcdV3KV kv;

    /**
     * 键列表查询结果
     */
    private List<ShellEtcdV3KV> kvs;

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
    private ShellEtcdV3Status status;

    /**
     * 版本信息
     */
    private ShellEtcdV3Version version;

    /**
     * 集群成员
     */
    private List<ShellEtcdV3Member> members;

    /**
     * 租约
     */
    private ShellEtcdV3Lease lease;

    /**
     * 告警
     */
    private List<ShellEtcdV3Alarm> alarms;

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
    public ShellEtcdV3KV getKv() {
        return kv;
    }

    /**
     * 设置单键查询结果
     *
     * @param kv 单键查询结果
     */
    public void setKv(ShellEtcdV3KV kv) {
        this.kv = kv;
    }

    /**
     * 获取键列表查询结果
     *
     * @return 键列表查询结果
     */
    public List<ShellEtcdV3KV> getKvs() {
        return kvs;
    }

    /**
     * 设置键列表查询结果
     *
     * @param kvs 键列表查询结果
     */
    public void setKvs(List<ShellEtcdV3KV> kvs) {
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
    public ShellEtcdV3Status getStatus() {
        return status;
    }

    /**
     * 设置端点状态
     *
     * @param status 端点状态
     */
    public void setStatus(ShellEtcdV3Status status) {
        this.status = status;
    }

    /**
     * 获取版本信息
     *
     * @return 版本信息
     */
    public ShellEtcdV3Version getVersion() {
        return version;
    }

    /**
     * 设置版本信息
     *
     * @param version 版本信息
     */
    public void setVersion(ShellEtcdV3Version version) {
        this.version = version;
    }

    /**
     * 获取集群成员
     *
     * @return 集群成员
     */
    public List<ShellEtcdV3Member> getMembers() {
        return members;
    }

    /**
     * 设置集群成员
     *
     * @param members 集群成员
     */
    public void setMembers(List<ShellEtcdV3Member> members) {
        this.members = members;
    }

    /**
     * 获取租约
     *
     * @return 租约
     */
    public ShellEtcdV3Lease getLease() {
        return lease;
    }

    /**
     * 设置租约
     *
     * @param lease 租约
     */
    public void setLease(ShellEtcdV3Lease lease) {
        this.lease = lease;
    }

    /**
     * 获取告警
     *
     * @return 告警
     */
    public List<ShellEtcdV3Alarm> getAlarms() {
        return alarms;
    }

    /**
     * 设置告警
     *
     * @param alarms 告警
     */
    public void setAlarms(List<ShellEtcdV3Alarm> alarms) {
        this.alarms = alarms;
    }
}