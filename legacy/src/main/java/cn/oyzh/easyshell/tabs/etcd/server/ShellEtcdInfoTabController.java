package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdMetrics;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdServerSnapshot;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.label.SystemLabel;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import javafx.fxml.FXML;

import java.util.Locale;

/**
 * etcd端点信息标签页控制器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdInfoTabController extends SubTabController {

    /**
     * 服务端版本
     */
    @FXML
    private SystemLabel infoVersion;

    /**
     * 集群版本
     */
    @FXML
    private SystemLabel infoClusterVersion;

    /**
     * 集群id
     */
    @FXML
    private SystemLabel infoClusterId;

    /**
     * 成员id
     */
    @FXML
    private SystemLabel infoMemberId;

    /**
     * 端点地址
     */
    @FXML
    private SystemLabel infoEndpoint;

    /**
     * 认证状态
     */
    @FXML
    private SystemLabel infoAuth;

    /**
     * revision
     */
    @FXML
    private SystemLabel infoRevision;

    /**
     * 键数量
     */
    @FXML
    private SystemLabel infoKeys;

    /**
     * 数据库已用
     */
    @FXML
    private SystemLabel infoDbUsed;

    /**
     * 数据库总大小
     */
    @FXML
    private SystemLabel infoDbTotal;

    /**
     * 已用占比
     */
    @FXML
    private SystemLabel infoDbRatio;

    /**
     * 领导者
     */
    @FXML
    private SystemLabel infoLeader;

    /**
     * 成员数量
     */
    @FXML
    private SystemLabel infoMemberCount;

    /**
     * 学习者
     */
    @FXML
    private SystemLabel infoLearner;

    /**
     * raft任期
     */
    @FXML
    private SystemLabel infoRaftTerm;

    /**
     * raft索引
     */
    @FXML
    private SystemLabel infoRaftIndex;

    /**
     * 已应用raft索引
     */
    @FXML
    private SystemLabel infoRaftApplied;

    /**
     * raft延迟
     */
    @FXML
    private SystemLabel infoRaftLag;

    /**
     * 接口延迟
     */
    @FXML
    private SystemLabel infoLatency;

    /**
     * WAL落盘P99
     */
    @FXML
    private SystemLabel infoWalFsync;

    /**
     * 磁盘提交P99
     */
    @FXML
    private SystemLabel infoBackendCommit;

    /**
     * 进程内存
     */
    @FXML
    private SystemLabel infoMemory;

    /**
     * CPU使用
     */
    @FXML
    private SystemLabel infoCpu;

    /**
     * 告警数量
     */
    @FXML
    private SystemLabel infoAlarms;

    @Override
    public ShellEtcdServerTabController parent() {
        return (ShellEtcdServerTabController) super.parent();
    }

    /**
     * 使用最新快照刷新端点信息
     *
     * @param snapshot 快照
     */
    public void update(ShellEtcdServerSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        ShellEtcdVersion versionInfo = snapshot.getVersion();
        ShellEtcdStatus status = snapshot.getStatus();
        ShellEtcdMetrics metrics = snapshot.getMetrics();
        String serverVersion = status != null && status.getVersion() != null ? status.getVersion()
                : (versionInfo == null ? null : versionInfo.getServerVersion());
        String clusterVersion = versionInfo == null ? null : versionInfo.getClusterVersion();
        String clusterId = status == null || status.getHeader() == null ? null : status.getHeader().getClusterId();
        String memberId = status == null || status.getHeader() == null ? null : status.getHeader().getMemberId();

        this.infoVersion.text(value(serverVersion));
        this.infoClusterVersion.text(value(clusterVersion));
        this.infoClusterId.text(value(clusterId));
        this.infoMemberId.text(value(memberId));
        this.infoEndpoint.text(value(snapshot.getEndpoint()));
        this.infoAuth.text(snapshot.isAuthEnabled() ? ShellI18nHelper.etcdEnabled() : ShellI18nHelper.etcdDisabled());

        this.infoRevision.text(String.valueOf(snapshot.getRevision()));
        Long keys = snapshot.getKeyCount();
        this.infoKeys.text(keys == null ? "—" : String.valueOf(keys));
        long dbUsed = snapshot.getDbSizeInUse();
        long dbTotal = snapshot.getDbSize();
        this.infoDbUsed.text(ShellEtcdUtil.formatSize(dbUsed));
        this.infoDbTotal.text(ShellEtcdUtil.formatSize(dbTotal));
        this.infoDbRatio.text(dbTotal <= 0 ? "—" : String.format(Locale.ROOT, "%.1f%%", dbUsed * 100.0 / dbTotal));

        this.infoLeader.text(value(snapshot.getLeaderName()));
        this.infoMemberCount.text(String.valueOf(snapshot.getMembers().size()));
        if (status == null) {
            this.infoLearner.text("—");
        } else {
            this.infoLearner.text(status.isLearner() ? ShellI18nHelper.etcdYes() : ShellI18nHelper.etcdNo());
        }
        if (status == null) {
            this.infoRaftTerm.text("—");
            this.infoRaftIndex.text("—");
            this.infoRaftApplied.text("—");
            this.infoRaftLag.text("—");
        } else {
            this.infoRaftTerm.text(String.valueOf(status.getRaftTerm()));
            this.infoRaftIndex.text(String.valueOf(status.getRaftIndex()));
            this.infoRaftApplied.text(String.valueOf(status.getRaftAppliedIndex()));
            this.infoRaftLag.text(ShellI18nHelper.etcdRaftLagCount(snapshot.getApplyLag()));
        }

        this.infoLatency.text(formatMillis(snapshot.getStatusLatencyMillis()));
        if (metrics == null) {
            this.infoWalFsync.text("—");
            this.infoBackendCommit.text("—");
            this.infoMemory.text("—");
            this.infoCpu.text("—");
        } else {
            this.infoWalFsync.text(metrics.getWalFsyncP99Millis() == null ? "—" : formatMillis(metrics.getWalFsyncP99Millis()));
            this.infoBackendCommit.text(metrics.getBackendCommitP99Millis() == null ? "—" : formatMillis(metrics.getBackendCommitP99Millis()));
            this.infoMemory.text(metrics.getProcessResidentMemory() == null ? "—"
                    : ShellEtcdUtil.formatSize(metrics.getProcessResidentMemory().longValue()));
            Double cpu = snapshot.getCpuPercent();
            this.infoCpu.text(cpu == null || !Double.isFinite(cpu) ? "—" : String.format(Locale.ROOT, "%.2f%%", cpu));
        }
        this.infoAlarms.text(String.valueOf(snapshot.getAlarms().size()));
    }

    /**
     * 获取值为空时文本
     *
     * @param text 文本
     * @return 结果
     */
    private static String value(String text) {
        return text == null || text.isEmpty() ? "—" : text;
    }

    /**
     * 格式化毫秒
     *
     * @param value 毫秒
     * @return 文本
     */
    private static String formatMillis(double value) {
        if (!Double.isFinite(value)) {
            return "—";
        }
        if (Math.abs(value) >= 100) {
            return String.format(Locale.ROOT, "%.0f ms", value);
        }
        if (Math.abs(value) >= 10) {
            return String.format(Locale.ROOT, "%.1f ms", value);
        }
        return String.format(Locale.ROOT, "%.2f ms", value);
    }
}