package cn.oyzh.easyshell.dto.etcd;

import cn.oyzh.common.util.StringUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd服务端监控采样快照
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdServerSnapshot {

    /**
     * 端点地址
     */
    private String endpoint;

    /**
     * 版本信息
     */
    private ShellEtcdVersion version;

    /**
     * 端点状态
     */
    private ShellEtcdStatus status;

    /**
     * 集群成员
     */
    private List<ShellEtcdMember> members = new ArrayList<>();

    /**
     * 活跃告警
     */
    private List<ShellEtcdAlarm> alarms = new ArrayList<>();

    /**
     * 认证是否启用
     */
    private boolean authEnabled;

    /**
     * 运行时指标（可能为空）
     */
    private ShellEtcdMetrics metrics;

    /**
     * 状态接口耗时（毫秒）
     */
    private double statusLatencyMillis;

    /**
     * 应用提案速率（每秒）
     */
    private double appliedRate;

    /**
     * 失败提案速率（每秒）
     */
    private double failedRate;

    /**
     * 进程CPU使用率（百分比，可能为空）
     */
    private Double cpuPercent;

    /**
     * 采样时间
     */
    private long timestamp;

    /**
     * 获取leader成员id
     *
     * @return 成员id
     */
    public String getLeaderId() {
        return this.status == null ? null : this.status.getLeader();
    }

    /**
     * 获取leader成员
     *
     * @return 成员
     */
    public ShellEtcdMember getLeaderMember() {
        String leaderId = this.getLeaderId();
        if (StringUtil.isBlank(leaderId) || "0".equals(leaderId)) {
            return null;
        }
        for (ShellEtcdMember member : this.members) {
            if (member != null && leaderId.equals(member.getId())) {
                return member;
            }
        }
        return null;
    }

    /**
     * 获取leader名称
     *
     * @return 名称，未匹配时返回id
     */
    public String getLeaderName() {
        String leaderId = this.getLeaderId();
        if (StringUtil.isBlank(leaderId) || "0".equals(leaderId)) {
            return null;
        }
        ShellEtcdMember member = this.getLeaderMember();
        if (member != null && StringUtil.isNotBlank(member.getName())) {
            return member.getName();
        }
        return leaderId;
    }

    /**
     * 是否存在leader
     *
     * @return 结果
     */
    public boolean hasLeader() {
        String leaderId = this.getLeaderId();
        return StringUtil.isNotBlank(leaderId) && !"0".equals(leaderId);
    }

    /**
     * 集群是否健康
     *
     * @return 结果
     */
    public boolean isHealthy() {
        return this.status != null && this.hasLeader();
    }

    /**
     * 获取raft应用延迟
     *
     * @return 条数
     */
    public long getApplyLag() {
        if (this.status == null) {
            return 0;
        }
        return Math.max(0, this.status.getRaftIndex() - this.status.getRaftAppliedIndex());
    }

    /**
     * 获取键数量
     *
     * @return 键数量，未知返回null
     */
    public Long getKeyCount() {
        return this.metrics == null ? null : this.metrics.getKeysTotal();
    }

    /**
     * 获取数据库已用大小（字节）
     *
     * @return 大小
     */
    public long getDbSizeInUse() {
        if (this.status != null && this.status.getDbSizeInUse() > 0) {
            return this.status.getDbSizeInUse();
        }
        Long value = this.metrics == null ? null : this.metrics.getDbSizeInUse();
        return value == null ? 0 : value;
    }

    /**
     * 获取数据库总大小（字节）
     *
     * @return 大小
     */
    public long getDbSize() {
        if (this.status != null && this.status.getDbSize() > 0) {
            return this.status.getDbSize();
        }
        Long value = this.metrics == null ? null : this.metrics.getDbSize();
        return value == null ? 0 : value;
    }

    /**
     * 获取revision
     *
     * @return revision
     */
    public long getRevision() {
        ShellEtcdHeader header = this.status == null ? null : this.status.getHeader();
        return header == null ? 0 : header.getRevision();
    }

    /**
     * 获取学习者数量
     *
     * @return 数量
     */
    public int getLearnerCount() {
        int count = 0;
        for (ShellEtcdMember member : this.members) {
            if (member != null && member.isLearner()) {
                count++;
            }
        }
        return count;
    }

    /**
     * 获取端点地址
     *
     * @return 端点地址
     */
    public String getEndpoint() {
        return endpoint;
    }

    /**
     * 设置端点地址
     *
     * @param endpoint 端点地址
     */
    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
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
        this.members = members == null ? new ArrayList<>() : members;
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
        this.alarms = alarms == null ? new ArrayList<>() : alarms;
    }

    /**
     * 认证是否启用
     *
     * @return 结果
     */
    public boolean isAuthEnabled() {
        return authEnabled;
    }

    /**
     * 设置认证是否启用
     *
     * @param authEnabled 结果
     */
    public void setAuthEnabled(boolean authEnabled) {
        this.authEnabled = authEnabled;
    }

    /**
     * 获取运行时指标
     *
     * @return 运行时指标
     */
    public ShellEtcdMetrics getMetrics() {
        return metrics;
    }

    /**
     * 设置运行时指标
     *
     * @param metrics 运行时指标
     */
    public void setMetrics(ShellEtcdMetrics metrics) {
        this.metrics = metrics;
    }

    /**
     * 获取状态接口耗时
     *
     * @return 毫秒
     */
    public double getStatusLatencyMillis() {
        return statusLatencyMillis;
    }

    /**
     * 设置状态接口耗时
     *
     * @param statusLatencyMillis 毫秒
     */
    public void setStatusLatencyMillis(double statusLatencyMillis) {
        this.statusLatencyMillis = statusLatencyMillis;
    }

    /**
     * 获取应用提案速率
     *
     * @return 每秒
     */
    public double getAppliedRate() {
        return appliedRate;
    }

    /**
     * 设置应用提案速率
     *
     * @param appliedRate 每秒
     */
    public void setAppliedRate(double appliedRate) {
        this.appliedRate = appliedRate;
    }

    /**
     * 获取失败提案速率
     *
     * @return 每秒
     */
    public double getFailedRate() {
        return failedRate;
    }

    /**
     * 设置失败提案速率
     *
     * @param failedRate 每秒
     */
    public void setFailedRate(double failedRate) {
        this.failedRate = failedRate;
    }

    /**
     * 获取CPU使用率
     *
     * @return 百分比，未知返回null
     */
    public Double getCpuPercent() {
        return cpuPercent;
    }

    /**
     * 设置CPU使用率
     *
     * @param cpuPercent 百分比
     */
    public void setCpuPercent(Double cpuPercent) {
        this.cpuPercent = cpuPercent;
    }

    /**
     * 获取采样时间
     *
     * @return 时间戳
     */
    public long getTimestamp() {
        return timestamp;
    }

    /**
     * 设置采样时间
     *
     * @param timestamp 时间戳
     */
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}