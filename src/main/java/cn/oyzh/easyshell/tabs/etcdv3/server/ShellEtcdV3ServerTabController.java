package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ExecutorUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Alarm;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Member;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Metrics;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.fx.etcdv3.ShellEtcdV3ServerMonitorPane;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.toggle.SwitchToggleSwitch;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * etcdv3服务端监控标签页控制器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3ServerTabController extends ParentTabController {

    /**
     * 刷新间隔（毫秒）
     */
    private static final long REFRESH_INTERVAL = 3_000;

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 自动刷新开关
     */
    @FXML
    private SwitchToggleSwitch refreshBtn;

    /**
     * 端点地址标签
     */
    @FXML
    private FXLabel endpointLabel;

    /**
     * 最后更新标签
     */
    @FXML
    private FXLabel updatedLabel;

    /**
     * 标签面板
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 指标卡面板
     */
    @FXML
    private ShellEtcdV3ServerMonitorPane monitorPane;

    /**
     * 实时监控子标签页
     */
    @FXML
    private ShellEtcdV3MonitorTabController monitorController;

    /**
     * 端点基本信息子标签页
     */
    @FXML
    private ShellEtcdV3InfoTabController infoBasicController;

    /**
     * 端点存储与版本子标签页
     */
    @FXML
    private ShellEtcdV3InfoTabController infoStorageController;

    /**
     * 端点Raft与集群子标签页
     */
    @FXML
    private ShellEtcdV3InfoTabController infoRaftController;

    /**
     * 端点运行时指标子标签页
     */
    @FXML
    private ShellEtcdV3InfoTabController infoRuntimeController;

    /**
     * 集群成员子标签页
     */
    @FXML
    private ShellEtcdV3ClusterTabController clusterController;

    /**
     * 告警子标签页
     */
    @FXML
    private ShellEtcdV3AlarmTabController alarmsController;

    /**
     * 刷新任务
     */
    private Future<?> refreshTask;

    /**
     * 是否正在采样
     */
    private final AtomicBoolean refreshing = new AtomicBoolean(false);

    /**
     * 缓存的版本信息
     */
    private ShellEtcdV3Version cachedVersion;

    /**
     * 缓存的认证状态
     */
    private Boolean cachedAuth;

    /**
     * 采样次数
     */
    private long sampleCount;

    /**
     * 指标读取冷却周期数
     */
    private int metricsCooldown;

    /**
     * 上一次指标
     */
    private ShellEtcdV3Metrics previousMetrics;

    /**
     * 上一次指标时间
     */
    private long previousMetricsTime;

    /**
     * 日期格式化
     */
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);

    /**
     * 是否已销毁
     */
    private volatile boolean destroyed;

    /**
     * 初始化
     *
     * @param client etcdv3客户端
     */
    public void init(ShellEtcdV3Client client) {
        this.client = client;
        if (this.endpointLabel != null && client != null) {
            this.endpointLabel.text(ShellI18nHelper.etcdv3Meta(ShellI18nHelper.etcdv3Endpoint(), client.endpoint()));
        }
        if (this.getTab() != null && this.getTab().isSelected()) {
            this.initRefreshTask();
        }
    }

    /**
     * 异步手动刷新
     */
    public void refreshAsync() {
        if (this.client == null || !this.client.isConnected()) {
            return;
        }
        BackgroundService.submit(this::renderPane);
    }

    /**
     * 手动刷新
     */
    @FXML
    private void refresh() {
        this.refreshAsync();
    }

    /**
     * 初始化自动刷新任务
     */
    private void initRefreshTask() {
        if (this.refreshTask != null) {
            return;
        }
        try {
            this.refreshTask = ExecutorUtil.start(this::renderPane, 0, REFRESH_INTERVAL);
            if (JulLog.isDebugEnabled()) {
                JulLog.debug("etcdv3 server refresh task started.");
            }
        } catch (Exception ex) {
            JulLog.error("init etcdv3 server refresh task error", ex);
        }
    }

    /**
     * 关闭自动刷新任务
     */
    public void closeRefreshTask() {
        try {
            ExecutorUtil.cancel(this.refreshTask);
            this.refreshTask = null;
            if (JulLog.isDebugEnabled()) {
                JulLog.debug("etcdv3 server refresh task closed.");
            }
        } catch (Exception ex) {
            JulLog.error("close etcdv3 server refresh task error", ex);
        }
    }

    /**
     * 采样并渲染服务端监控
     */
    private void renderPane() {
        if (this.destroyed || this.client == null || !this.client.isConnected()) {
            return;
        }
        if (!this.refreshing.compareAndSet(false, true)) {
            return;
        }
        try {
            ShellEtcdV3ServerSnapshot snapshot = this.collectSnapshot();
            FXUtil.runWait(() -> this.applySnapshot(snapshot));
        } catch (Exception ex) {
            if (JulLog.isDebugEnabled()) {
                JulLog.debug("collect etcdv3 server monitor failed: {}", ex.getMessage());
            }
        } finally {
            this.refreshing.set(false);
        }
    }

    /**
     * 采集服务端监控快照
     *
     * @return 快照
     */
    private ShellEtcdV3ServerSnapshot collectSnapshot() {
        ShellEtcdV3ServerSnapshot snapshot = new ShellEtcdV3ServerSnapshot();
        snapshot.setEndpoint(this.client.endpoint());
        // 状态接口同时用于测量接口延迟
        long start = System.nanoTime();
        ShellEtcdV3Status status = this.client.status();
        long elapsed = System.nanoTime() - start;
        snapshot.setStatus(status);
        snapshot.setStatusLatencyMillis(elapsed / 1_000_000.0);
        // 版本信息读取成本较高且变化少，成功一次后缓存
        if (this.cachedVersion == null) {
            try {
                this.cachedVersion = this.client.version();
            } catch (Exception ex) {
                JulLog.debug("read etcdv3 version failed: {}", ex.getMessage());
            }
        }
        snapshot.setVersion(this.cachedVersion);
        List<ShellEtcdV3Member> members = this.client.members();
        snapshot.setMembers(members);
        try {
            List<ShellEtcdV3Alarm> alarms = this.client.alarms();
            snapshot.setAlarms(alarms);
        } catch (Exception ex) {
            JulLog.debug("read etcdv3 alarms failed: {}", ex.getMessage());
            snapshot.setAlarms(new ArrayList<>());
        }
        // 认证状态变化较少，降低查询频率
        this.sampleCount++;
        if (this.cachedAuth == null || this.sampleCount % 5 == 0) {
            try {
                this.cachedAuth = this.client.authEnabled();
            } catch (Exception ex) {
                JulLog.debug("read etcdv3 auth status failed: {}", ex.getMessage());
                if (this.cachedAuth == null) {
                    this.cachedAuth = false;
                }
            }
        }
        snapshot.setAuthEnabled(Boolean.TRUE.equals(this.cachedAuth));
        // 运行时指标读取失败时短暂冷却，避免阻塞采样
        ShellEtcdV3Metrics metrics = null;
        if (this.metricsCooldown <= 0) {
            metrics = this.client.metrics();
            if (metrics == null) {
                this.metricsCooldown = 4;
            }
        } else {
            this.metricsCooldown--;
        }
        snapshot.setMetrics(metrics);
        long now = System.currentTimeMillis();
        snapshot.setTimestamp(now);
        this.calculateRates(snapshot, metrics, now);
        if (metrics != null) {
            this.previousMetrics = metrics;
            this.previousMetricsTime = now;
        }
        return snapshot;
    }

    /**
     * 计算速率指标
     *
     * @param snapshot 快照
     * @param metrics  当前指标
     * @param now      当前时间
     */
    private void calculateRates(ShellEtcdV3ServerSnapshot snapshot, ShellEtcdV3Metrics metrics, long now) {
        snapshot.setAppliedRate(0);
        snapshot.setFailedRate(0);
        snapshot.setCpuPercent(null);
        if (metrics == null || this.previousMetrics == null || this.previousMetricsTime <= 0) {
            return;
        }
        double seconds = (now - this.previousMetricsTime) / 1000.0;
        if (seconds <= 0) {
            return;
        }
        Long applied = metrics.getProposalsApplied();
        Long previousApplied = this.previousMetrics.getProposalsApplied();
        if (applied != null && previousApplied != null) {
            snapshot.setAppliedRate(Math.max(0, applied - previousApplied) / seconds);
        }
        Long failed = metrics.getProposalsFailed();
        Long previousFailed = this.previousMetrics.getProposalsFailed();
        if (failed != null && previousFailed != null) {
            snapshot.setFailedRate(Math.max(0, failed - previousFailed) / seconds);
        }
        Double cpu = metrics.getProcessCpuSeconds();
        Double previousCpu = this.previousMetrics.getProcessCpuSeconds();
        if (cpu != null && previousCpu != null) {
            snapshot.setCpuPercent(Math.max(0, (cpu - previousCpu) / seconds * 100));
        }
    }

    /**
     * 应用快照到界面
     *
     * @param snapshot 快照
     */
    private void applySnapshot(ShellEtcdV3ServerSnapshot snapshot) {
        if (snapshot == null || this.destroyed) {
            return;
        }
        if (this.monitorPane != null) {
            this.monitorPane.update(snapshot);
        }
        if (this.monitorController != null) {
            this.monitorController.update(snapshot);
        }
        if (this.infoBasicController != null) {
            this.infoBasicController.update(snapshot);
        }
        if (this.infoStorageController != null) {
            this.infoStorageController.update(snapshot);
        }
        if (this.infoRaftController != null) {
            this.infoRaftController.update(snapshot);
        }
        if (this.infoRuntimeController != null) {
            this.infoRuntimeController.update(snapshot);
        }
        if (this.clusterController != null) {
            this.clusterController.update(snapshot);
        }
        if (this.alarmsController != null) {
            this.alarmsController.update(snapshot);
        }
        if (this.endpointLabel != null) {
            this.endpointLabel.text(ShellI18nHelper.etcdv3Meta(ShellI18nHelper.etcdv3Endpoint(), snapshot.getEndpoint()));
        }
        if (this.updatedLabel != null) {
            String time = this.timeFormat.format(new Date(snapshot.getTimestamp()));
            String cost = String.format(Locale.ROOT, "%.0f", snapshot.getStatusLatencyMillis());
            this.updatedLabel.text(ShellI18nHelper.etcdv3LastUpdated(time, cost));
        }
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.selectedProperty().subscribe((oldValue, newValue) -> {
            if (newValue) {
                if (this.refreshBtn == null || this.refreshBtn.isSelected()) {
                    this.initRefreshTask();
                } else {
                    this.refreshAsync();
                }
            } else {
                this.closeRefreshTask();
            }
        });
        if (this.refreshBtn != null) {
            this.refreshBtn.selectedChanged((observable, oldValue, newValue) -> {
                if (newValue) {
                    if (tab.isSelected()) {
                        this.initRefreshTask();
                    }
                } else {
                    this.closeRefreshTask();
                }
            });
        }
    }

    @Override
    public void onTabClosed(Event event) {
        this.closeRefreshTask();
        super.onTabClosed(event);
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(this.monitorController, this.infoBasicController, this.infoStorageController,
                this.infoRaftController, this.infoRuntimeController, this.clusterController, this.alarmsController);
    }

    @Override
    public void destroy() {
        this.destroyed = true;
        this.closeRefreshTask();
        super.destroy();
    }

    /**
     * 获取etcdv3客户端
     *
     * @return 客户端
     */
    public ShellEtcdV3Client getClient() {
        return this.client;
    }
}