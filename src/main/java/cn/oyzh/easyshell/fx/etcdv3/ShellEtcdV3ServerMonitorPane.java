package cn.oyzh.easyshell.fx.etcdv3;

import cn.oyzh.common.util.ResourceUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Metrics;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.FXProgressBar;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.pane.FXGridPane;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.OverrunStyle;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.Locale;

/**
 * etcdv3服务端监控指标卡面板
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3ServerMonitorPane extends FXGridPane {

    /**
     * 集群健康卡片
     */
    private final MetricCard healthCard = new MetricCard(ShellI18nHelper.etcdv3ClusterHealth(), false);

    /**
     * 数据库使用卡片
     */
    private final MetricCard dbCard = new MetricCard(ShellI18nHelper.etcdv3DbUsage(), true);

    /**
     * revision卡片
     */
    private final MetricCard revisionCard = new MetricCard(ShellI18nHelper.etcdv3Revision(), false);

    /**
     * raft同步卡片
     */
    private final MetricCard raftCard = new MetricCard(ShellI18nHelper.etcdv3RaftSync(), false);

    /**
     * 写入吞吐卡片
     */
    private final MetricCard writeCard = new MetricCard(ShellI18nHelper.etcdv3WriteRate(), false);

    /**
     * WAL落盘卡片
     */
    private final MetricCard fsyncCard = new MetricCard(ShellI18nHelper.etcdv3WalFsync(), false);

    /**
     * 内存卡片
     */
    private final MetricCard memoryCard = new MetricCard(ShellI18nHelper.etcdv3Memory(), false);

    /**
     * 服务端卡片
     */
    private final MetricCard serverCard = new MetricCard(ShellI18nHelper.etcdv3Server(), false);

    /**
     * 构造ShellEtcdV3ServerMonitorPane实例
     */
    public ShellEtcdV3ServerMonitorPane() {
        this.getStyleClass().add("etcdv3-monitor-pane");
        this.setHgap(8);
        this.setVgap(8);
        this.setMaxWidth(Double.MAX_VALUE);
        MetricCard[] cards = {this.healthCard, this.dbCard, this.revisionCard, this.raftCard,
                this.writeCard, this.fsyncCard, this.memoryCard, this.serverCard};
        for (int i = 0; i < cards.length; i++) {
            MetricCard card = cards[i];
            card.setResponsiveCard();
            this.add(card, i % 4, i / 4);
        }
        for (int i = 0; i < 4; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(25);
            column.setHgrow(Priority.ALWAYS);
            column.setFillWidth(true);
            this.getColumnConstraints().add(column);
        }
        URL css = ResourceUtil.getResource("/css/etcdv3/shell-etcdv3-monitor.css");
        if (css != null) {
            this.getStylesheets().add(css.toExternalForm());
        }
        this.clear();
    }

    /**
     * 使用最新快照刷新指标卡
     *
     * @param snapshot 快照
     */
    public void update(ShellEtcdV3ServerSnapshot snapshot) {
        if (snapshot == null) {
            this.clear();
            return;
        }
        this.updateHealthCard(snapshot);
        this.updateDbCard(snapshot);
        this.updateRevisionCard(snapshot);
        this.updateRaftCard(snapshot);
        this.updateWriteCard(snapshot);
        this.updateFsyncCard(snapshot);
        this.updateMemoryCard(snapshot);
        this.updateServerCard(snapshot);
    }

    /**
     * 重置为占位内容
     */
    public void clear() {
        this.healthCard.setState("normal");
        this.healthCard.setValue("—");
        this.healthCard.setSubtitle("—");
        this.healthCard.hideGauge();

        this.dbCard.setState("normal");
        this.dbCard.setValue("—");
        this.dbCard.setSubtitle("—");
        this.dbCard.hideGauge();

        this.revisionCard.setState("normal");
        this.revisionCard.setValue("—");
        this.revisionCard.setSubtitle("—");
        this.revisionCard.hideGauge();

        this.raftCard.setState("normal");
        this.raftCard.setValue("—");
        this.raftCard.setSubtitle("—");
        this.raftCard.hideGauge();

        this.writeCard.setState("normal");
        this.writeCard.setValue("—");
        this.writeCard.setSubtitle("—");
        this.writeCard.hideGauge();

        this.fsyncCard.setState("normal");
        this.fsyncCard.setValue("—");
        this.fsyncCard.setSubtitle("—");
        this.fsyncCard.hideGauge();

        this.memoryCard.setState("normal");
        this.memoryCard.setValue("—");
        this.memoryCard.setSubtitle("—");
        this.memoryCard.hideGauge();

        this.serverCard.setState("normal");
        this.serverCard.setValue("—");
        this.serverCard.setSubtitle("—");
        this.serverCard.hideGauge();
    }

    /**
     * 更新集群健康卡片
     *
     * @param snapshot 快照
     */
    private void updateHealthCard(ShellEtcdV3ServerSnapshot snapshot) {
        if (snapshot.isHealthy() && snapshot.getAlarms().isEmpty()) {
            this.healthCard.setState("success");
            this.healthCard.setValue(ShellI18nHelper.etcdv3Healthy());
        } else if (snapshot.isHealthy()) {
            this.healthCard.setState("warning");
            this.healthCard.setValue(ShellI18nHelper.etcdv3Warning());
        } else {
            this.healthCard.setState("danger");
            this.healthCard.setValue(ShellI18nHelper.etcdv3Unhealthy());
        }
        String leaderName = snapshot.getLeaderName();
        String subtitle;
        if (StringUtil.isBlank(leaderName)) {
            subtitle = ShellI18nHelper.etcdv3MemberCount(snapshot.getMembers().size());
        } else {
            subtitle = ShellI18nHelper.etcdv3HealthMeta(leaderName, snapshot.getMembers().size());
        }
        this.healthCard.setSubtitle(subtitle);
        this.healthCard.hideGauge();
    }

    /**
     * 更新数据库使用卡片
     *
     * @param snapshot 快照
     */
    private void updateDbCard(ShellEtcdV3ServerSnapshot snapshot) {
        long total = snapshot.getDbSize();
        long used = snapshot.getDbSizeInUse();
        this.dbCard.setState("accent");
        this.dbCard.setValue(ShellEtcdV3Util.formatSize(used));
        this.dbCard.setSubtitle(ShellI18nHelper.etcdv3DbTotal(ShellEtcdV3Util.formatSize(total)));
        if (total > 0) {
            this.dbCard.showGauge((double) used / total);
        } else {
            this.dbCard.setGauge(0);
        }
    }

    /**
     * 更新revision卡片
     *
     * @param snapshot 快照
     */
    private void updateRevisionCard(ShellEtcdV3ServerSnapshot snapshot) {
        this.revisionCard.setState("accent");
        this.revisionCard.setValue(String.valueOf(snapshot.getRevision()));
        Long keys = snapshot.getKeyCount();
        if (keys == null) {
            this.revisionCard.setSubtitle(ShellI18nHelper.etcdv3KeysTotal("—"));
        } else {
            this.revisionCard.setSubtitle(ShellI18nHelper.etcdv3KeysTotal(keys));
        }
        this.revisionCard.hideGauge();
    }

    /**
     * 更新raft同步卡片
     *
     * @param snapshot 快照
     */
    private void updateRaftCard(ShellEtcdV3ServerSnapshot snapshot) {
        long lag = snapshot.getApplyLag();
        ShellEtcdV3Status status = snapshot.getStatus();
        if (lag <= 10) {
            this.raftCard.setState("success");
        } else if (lag <= 100) {
            this.raftCard.setState("warning");
        } else {
            this.raftCard.setState("danger");
        }
        if (lag == 0) {
            this.raftCard.setValue(ShellI18nHelper.etcdv3RaftSynced());
        } else {
            this.raftCard.setValue(ShellI18nHelper.etcdv3RaftLag(lag));
        }
        if (status == null) {
            this.raftCard.setSubtitle("—");
        } else {
            this.raftCard.setSubtitle(ShellI18nHelper.etcdv3RaftMeta(status.getRaftTerm(), status.getRaftIndex()));
        }
        this.raftCard.hideGauge();
    }

    /**
     * 更新写入吞吐卡片
     *
     * @param snapshot 快照
     */
    private void updateWriteCard(ShellEtcdV3ServerSnapshot snapshot) {
        ShellEtcdV3Metrics metrics = snapshot.getMetrics();
        this.writeCard.setState("accent");
        if (metrics == null) {
            this.writeCard.setValue("—");
            this.writeCard.setSubtitle(ShellI18nHelper.etcdv3MetricsUnavailable());
        } else {
            this.writeCard.setValue(ShellI18nHelper.etcdv3PerSecond(formatNumber(snapshot.getAppliedRate())));
            long failed = metrics.getProposalsFailed() == null ? 0 : metrics.getProposalsFailed();
            this.writeCard.setSubtitle(ShellI18nHelper.etcdv3FailedTotal(failed));
            if (failed > 0) {
                this.writeCard.setState("warning");
            }
        }
        this.writeCard.hideGauge();
    }

    /**
     * 更新WAL落盘卡片
     *
     * @param snapshot 快照
     */
    private void updateFsyncCard(ShellEtcdV3ServerSnapshot snapshot) {
        ShellEtcdV3Metrics metrics = snapshot.getMetrics();
        if (metrics == null || metrics.getWalFsyncP99Millis() == null) {
            this.fsyncCard.setState("normal");
            this.fsyncCard.setValue("—");
            this.fsyncCard.setSubtitle(ShellI18nHelper.etcdv3MetricsUnavailable());
        } else {
            double p99 = metrics.getWalFsyncP99Millis();
            if (p99 >= 500) {
                this.fsyncCard.setState("danger");
            } else if (p99 >= 100) {
                this.fsyncCard.setState("warning");
            } else {
                this.fsyncCard.setState("success");
            }
            this.fsyncCard.setValue(formatMillis(p99));
            Double commit = metrics.getBackendCommitP99Millis();
            this.fsyncCard.setSubtitle(ShellI18nHelper.etcdv3BackendCommit(commit == null ? "—" : formatMillis(commit)));
        }
        this.fsyncCard.hideGauge();
    }

    /**
     * 更新内存卡片
     *
     * @param snapshot 快照
     */
    private void updateMemoryCard(ShellEtcdV3ServerSnapshot snapshot) {
        ShellEtcdV3Metrics metrics = snapshot.getMetrics();
        this.memoryCard.setState("accent");
        if (metrics == null || metrics.getProcessResidentMemory() == null) {
            this.memoryCard.setValue("—");
            this.memoryCard.setSubtitle(ShellI18nHelper.etcdv3MetricsUnavailable());
        } else {
            this.memoryCard.setValue(ShellEtcdV3Util.formatSize(metrics.getProcessResidentMemory().longValue()));
            Double cpu = snapshot.getCpuPercent();
            this.memoryCard.setSubtitle(ShellI18nHelper.etcdv3Cpu(cpu == null || !Double.isFinite(cpu) ? "—" : formatNumber(cpu) + "%"));
        }
        this.memoryCard.hideGauge();
    }

    /**
     * 更新服务端卡片
     *
     * @param snapshot 快照
     */
    private void updateServerCard(ShellEtcdV3ServerSnapshot snapshot) {
        ShellEtcdV3Status status = snapshot.getStatus();
        ShellEtcdV3Version version = snapshot.getVersion();
        String serverVersion = status != null && StringUtil.isNotBlank(status.getVersion()) ? status.getVersion()
                : (version == null ? null : version.getServerVersion());
        String clusterVersion = version == null ? null : version.getClusterVersion();
        this.serverCard.setState("accent");
        this.serverCard.setValue(serverVersion == null ? "—" : serverVersion);
        String auth = snapshot.isAuthEnabled() ? ShellI18nHelper.etcdv3Enabled() : ShellI18nHelper.etcdv3Disabled();
        String subtitle = ShellI18nHelper.etcdv3Meta(ShellI18nHelper.etcdv3ClusterVersion(), clusterVersion);
        this.serverCard.setSubtitle(subtitle + " · " + ShellI18nHelper.etcdv3Meta(ShellI18nHelper.etcdv3AuthStatus(), auth));
        this.serverCard.hideGauge();
    }

    /**
     * 格式化数字
     *
     * @param value 数字
     * @return 文本
     */
    private static String formatNumber(double value) {
        if (!Double.isFinite(value)) {
            return "—";
        }
        double abs = Math.abs(value);
        if (abs >= 100) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        if (abs >= 10) {
            return String.format(Locale.ROOT, "%.1f", value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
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

    /**
     * 单张监控指标卡
     */
    private static final class MetricCard extends VBox {

        /**
         * 数值
         */
        private final FXLabel valueLabel = new FXLabel();

        /**
         * 副标题
         */
        private final FXLabel subtitleLabel = new FXLabel();

        /**
         * 进度条
         */
        private final FXProgressBar gauge;

        /**
         * 构造MetricCard实例
         *
         * @param title     标题
         * @param withGauge 是否包含进度条
         */
        MetricCard(String title, boolean withGauge) {
            this.getStyleClass().add("etcdv3-metric-card");
            this.setSpacing(1);
            this.setPadding(new Insets(5, 10, 5, 8));
            this.setMinHeight(60);
            this.setPrefHeight(60);

            Region marker = new Region();
            marker.getStyleClass().add("etcdv3-metric-marker");
            marker.setMinWidth(3);
            marker.setPrefWidth(3);
            marker.setMaxWidth(3);
            marker.setMinHeight(22);
            marker.setPrefHeight(22);
            marker.setMaxHeight(22);

            FXLabel titleLabel = new FXLabel(title);
            titleLabel.getStyleClass().add("etcdv3-metric-title");
            titleLabel.setMinWidth(Region.USE_PREF_SIZE);
            this.valueLabel.getStyleClass().add("etcdv3-metric-value");
            this.valueLabel.setTextOverrun(OverrunStyle.ELLIPSIS);
            this.subtitleLabel.getStyleClass().add("etcdv3-metric-subtitle");
            this.subtitleLabel.setTextOverrun(OverrunStyle.ELLIPSIS);
            VBox text = new VBox(titleLabel, this.valueLabel, this.subtitleLabel);
            text.setSpacing(0);
            text.setAlignment(Pos.CENTER_LEFT);
            text.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(text, Priority.ALWAYS);
            HBox top = new HBox(7, marker, text);
            top.setAlignment(Pos.CENTER_LEFT);
            top.setMaxWidth(Double.MAX_VALUE);
            this.getChildren().add(top);

            if (withGauge) {
                this.gauge = new FXProgressBar();
                this.gauge.getStyleClass().add("etcdv3-metric-gauge");
                this.gauge.setFocusTraversable(false);
                this.gauge.setMinWidth(12);
                this.gauge.setMaxWidth(Double.MAX_VALUE);
                this.gauge.setProgress(0);
                VBox.setMargin(this.gauge, new Insets(2, 0, 0, 10));
                this.getChildren().add(this.gauge);
            } else {
                this.gauge = null;
            }
        }

        /**
         * 设置数值
         *
         * @param value 数值
         */
        void setValue(String value) {
            this.valueLabel.text(value == null ? "—" : value);
        }

        /**
         * 设置副标题
         *
         * @param subtitle 副标题
         */
        void setSubtitle(String subtitle) {
            this.subtitleLabel.text(subtitle == null ? "" : subtitle);
        }

        /**
         * 设置状态
         *
         * @param state 状态
         */
        void setState(String state) {
            this.getStyleClass().removeAll("state-success", "state-warning", "state-danger", "state-accent");
            if (state != null && !state.isEmpty() && !"normal".equals(state)) {
                this.getStyleClass().add("state-" + state);
            }
        }

        /**
         * 设置进度条
         *
         * @param value 进度（0-1）
         */
        void setGauge(double value) {
            if (this.gauge == null) {
                return;
            }
            this.gauge.setManaged(true);
            this.gauge.setVisible(true);
            if (!Double.isFinite(value)) {
                this.gauge.setProgress(0);
            } else {
                this.gauge.setProgress(Math.max(0, Math.min(1, value)));
            }
        }

        /**
         * 显示并设置进度条
         *
         * @param value 进度（0-1）
         */
        void showGauge(double value) {
            this.setGauge(value);
        }

        /**
         * 隐藏进度条
         */
        void hideGauge() {
            if (this.gauge != null) {
                this.gauge.setManaged(false);
                this.gauge.setVisible(false);
            }
        }

        /**
         * 设置为自适应宽度
         */
        void setResponsiveCard() {
            this.setMinWidth(0);
            this.setPrefWidth(1);
            this.setMaxWidth(Double.MAX_VALUE);
        }
    }
}