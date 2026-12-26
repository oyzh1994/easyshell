package cn.oyzh.easyshell.dto.etcdv3;

import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * etcdv3运行时监控指标（从 /metrics 解析）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3Metrics {

    /**
     * 分位数标签匹配
     */
    private static final Pattern LE_PATTERN = Pattern.compile("le=\"([^\"]+)\"");

    /**
     * 是否解析到可用指标
     */
    private boolean available;

    /**
     * 是否存在leader
     */
    private Boolean hasLeader;

    /**
     * leader变更次数
     */
    private Long leaderChanges;

    /**
     * 数据库总大小（字节）
     */
    private Long dbSize;

    /**
     * 数据库已用大小（字节）
     */
    private Long dbSizeInUse;

    /**
     * 键数量
     */
    private Long keysTotal;

    /**
     * 已应用提案总数
     */
    private Long proposalsApplied;

    /**
     * 已提交提案总数
     */
    private Long proposalsCommitted;

    /**
     * 失败提案总数
     */
    private Long proposalsFailed;

    /**
     * 慢应用总数
     */
    private Long slowApply;

    /**
     * 进程常驻内存（字节）
     */
    private Double processResidentMemory;

    /**
     * 进程CPU累计时间（秒）
     */
    private Double processCpuSeconds;

    /**
     * WAL fsync P99耗时（毫秒）
     */
    private Double walFsyncP99Millis;

    /**
     * 后端提交 P99耗时（毫秒）
     */
    private Double backendCommitP99Millis;

    /**
     * 解析Prometheus文本指标
     *
     * @param text 指标文本
     * @return 监控指标
     */
    public static ShellEtcdV3Metrics from(String text) {
        ShellEtcdV3Metrics metrics = new ShellEtcdV3Metrics();
        if (text == null || text.isEmpty()) {
            return metrics;
        }
        Map<Double, Double> walBuckets = new TreeMap<>();
        Map<Double, Double> commitBuckets = new TreeMap<>();
        for (String line : text.split("\n")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int spaceIndex = line.indexOf(' ');
            if (spaceIndex <= 0) {
                continue;
            }
            String head = line.substring(0, spaceIndex).trim();
            String rest = line.substring(spaceIndex + 1).trim();
            if (rest.isEmpty()) {
                continue;
            }
            int valueEnd = rest.indexOf(' ');
            String valueText = valueEnd < 0 ? rest : rest.substring(0, valueEnd);
            double value;
            try {
                value = Double.parseDouble(valueText);
            } catch (NumberFormatException ex) {
                continue;
            }
            int braceIndex = head.indexOf('{');
            String name = braceIndex < 0 ? head : head.substring(0, braceIndex);
            String labels = braceIndex < 0 ? "" : head.substring(braceIndex + 1);
            switch (name) {
                case "etcd_server_has_leader":
                    metrics.hasLeader = value > 0;
                    metrics.available = true;
                    break;
                case "etcd_server_leader_changes_seen_total":
                    metrics.leaderChanges = (long) value;
                    metrics.available = true;
                    break;
                case "etcd_mvcc_db_total_size_in_bytes":
                    metrics.dbSize = (long) value;
                    metrics.available = true;
                    break;
                case "etcd_mvcc_db_total_size_in_use_in_bytes":
                    metrics.dbSizeInUse = (long) value;
                    metrics.available = true;
                    break;
                case "etcd_debugging_mvcc_keys_total":
                    metrics.keysTotal = (long) value;
                    metrics.available = true;
                    break;
                case "etcd_server_proposals_applied_total":
                    metrics.proposalsApplied = (long) value;
                    metrics.available = true;
                    break;
                case "etcd_server_proposals_committed_total":
                    metrics.proposalsCommitted = (long) value;
                    metrics.available = true;
                    break;
                case "etcd_server_proposals_failed_total":
                    metrics.proposalsFailed = (long) value;
                    metrics.available = true;
                    break;
                case "etcd_server_slow_apply_total":
                    metrics.slowApply = (long) value;
                    metrics.available = true;
                    break;
                case "process_resident_memory_bytes":
                    metrics.processResidentMemory = value;
                    metrics.available = true;
                    break;
                case "process_cpu_seconds_total":
                    metrics.processCpuSeconds = value;
                    metrics.available = true;
                    break;
                case "etcd_disk_wal_fsync_duration_seconds_bucket": {
                    Double le = parseLe(labels);
                    if (le != null) {
                        walBuckets.put(le, value);
                        metrics.available = true;
                    }
                    break;
                }
                case "etcd_disk_backend_commit_duration_seconds_bucket": {
                    Double le = parseLe(labels);
                    if (le != null) {
                        commitBuckets.put(le, value);
                        metrics.available = true;
                    }
                    break;
                }
                default:
                    break;
            }
        }
        metrics.walFsyncP99Millis = percentile(walBuckets);
        metrics.backendCommitP99Millis = percentile(commitBuckets);
        return metrics;
    }

    /**
     * 解析le标签
     *
     * @param labels 标签文本
     * @return 上界（秒），非数字返回null
     */
    private static Double parseLe(String labels) {
        Matcher matcher = LE_PATTERN.matcher(labels);
        if (!matcher.find()) {
            return null;
        }
        String text = matcher.group(1);
        if ("+Inf".equals(text) || "Inf".equals(text)) {
            return Double.POSITIVE_INFINITY;
        }
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 根据累计直方图桶估算P99（毫秒）
     *
     * @param buckets 桶数据（秒）
     * @return P99毫秒，无数据返回null
     */
    private static Double percentile(Map<Double, Double> buckets) {
        if (buckets.isEmpty()) {
            return null;
        }
        double total = buckets.getOrDefault(Double.POSITIVE_INFINITY, 0D);
        if (total <= 0) {
            for (Double value : buckets.values()) {
                total = value == null ? 0 : value;
            }
        }
        if (total <= 0) {
            return 0D;
        }
        double target = total * 0.99;
        Double previousFinite = null;
        for (Map.Entry<Double, Double> entry : buckets.entrySet()) {
            double le = entry.getKey();
            if (le == Double.POSITIVE_INFINITY) {
                return previousFinite == null ? 0D : previousFinite * 1000;
            }
            previousFinite = le;
            if (entry.getValue() >= target) {
                return le * 1000;
            }
        }
        return previousFinite == null ? 0D : previousFinite * 1000;
    }

    /**
     * 是否可用
     *
     * @return 结果
     */
    public boolean isAvailable() {
        return available;
    }

    /**
     * 获取是否存在leader
     *
     * @return 结果
     */
    public Boolean getHasLeader() {
        return hasLeader;
    }

    /**
     * 获取leader变更次数
     *
     * @return 次数
     */
    public Long getLeaderChanges() {
        return leaderChanges;
    }

    /**
     * 获取数据库总大小
     *
     * @return 字节数
     */
    public Long getDbSize() {
        return dbSize;
    }

    /**
     * 获取数据库已用大小
     *
     * @return 字节数
     */
    public Long getDbSizeInUse() {
        return dbSizeInUse;
    }

    /**
     * 获取键数量
     *
     * @return 键数量
     */
    public Long getKeysTotal() {
        return keysTotal;
    }

    /**
     * 获取已应用提案总数
     *
     * @return 提案数
     */
    public Long getProposalsApplied() {
        return proposalsApplied;
    }

    /**
     * 获取已提交提案总数
     *
     * @return 提案数
     */
    public Long getProposalsCommitted() {
        return proposalsCommitted;
    }

    /**
     * 获取失败提案总数
     *
     * @return 提案数
     */
    public Long getProposalsFailed() {
        return proposalsFailed;
    }

    /**
     * 获取慢应用总数
     *
     * @return 次数
     */
    public Long getSlowApply() {
        return slowApply;
    }

    /**
     * 获取进程常驻内存
     *
     * @return 字节数
     */
    public Double getProcessResidentMemory() {
        return processResidentMemory;
    }

    /**
     * 获取进程CPU累计时间
     *
     * @return 秒数
     */
    public Double getProcessCpuSeconds() {
        return processCpuSeconds;
    }

    /**
     * 获取WAL fsync P99耗时
     *
     * @return 毫秒
     */
    public Double getWalFsyncP99Millis() {
        return walFsyncP99Millis;
    }

    /**
     * 获取后端提交P99耗时
     *
     * @return 毫秒
     */
    public Double getBackendCommitP99Millis() {
        return backendCommitP99Millis;
    }
}