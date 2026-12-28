package cn.oyzh.easyshell.tabs.mqtt.server;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ExecutorUtil;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttBrokerInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttClientListener;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSessionInfo;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.mqtt.ShellMqttUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.toggle.SwitchToggleSwitch;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * MQTT 服务器标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttServerTabController extends ParentTabController {

    /**
     * 刷新间隔（毫秒）
     */
    private static final long REFRESH_INTERVAL = 3_000;

    /**
     * 客户端
     */
    private ShellMqttClient client;

    /**
     * 是否已监听客户端
     */
    private boolean attached;

    /**
     * 客户端监听器
     */
    private final ShellMqttClientListener clientListener = new ClientListener();

    /**
     * 自动刷新开关
     */
    @FXML
    private SwitchToggleSwitch refreshBtn;

    /**
     * 最后更新标签
     */
    @FXML
    private FXLabel updatedLabel;

    /**
     * 空状态提示
     */
    @FXML
    private FXLabel emptyLabel;

    /**
     * 标签面板
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 监控图表子页
     */
    @FXML
    private ShellMqttMonitorTabController monitorController;

    /**
     * 服务信息子页
     */
    @FXML
    private ShellMqttServerInfoTabController infoController;

    /**
     * 刷新任务
     */
    private Future<?> refreshTask;

    /**
     * 是否正在刷新
     */
    private final AtomicBoolean refreshing = new AtomicBoolean(false);

    /**
     * 是否已销毁
     */
    private volatile boolean destroyed;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        ShellMqttUtil.applyStyle(this.getTabContent());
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

    /**
     * 初始化
     *
     * @param client 客户端
     */
    public void init(ShellMqttClient client) {
        if (client == null) {
            return;
        }
        if (this.client != null && this.client != client) {
            this.client.removeListener(this.clientListener);
            this.attached = false;
        }
        this.client = client;
        if (!this.attached) {
            client.addListener(this.clientListener);
            this.attached = true;
        }
        this.refreshAll();
        if (this.getTab() != null && this.getTab().isSelected() && (this.refreshBtn == null || this.refreshBtn.isSelected())) {
            this.initRefreshTask();
        }
    }

    @Override
    public void onTabClosed(Event event) {
        this.closeRefreshTask();
        if (this.client != null && this.attached) {
            this.client.removeListener(this.clientListener);
            this.attached = false;
        }
        super.onTabClosed(event);
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(this.monitorController, this.infoController);
    }

    @Override
    public void destroy() {
        this.destroyed = true;
        this.closeRefreshTask();
        super.destroy();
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
                JulLog.debug("mqtt server refresh task started.");
            }
        } catch (Exception ex) {
            JulLog.error("init mqtt server refresh task error", ex);
        }
    }

    /**
     * 关闭自动刷新任务
     */
    private void closeRefreshTask() {
        try {
            ExecutorUtil.cancel(this.refreshTask);
            this.refreshTask = null;
            if (JulLog.isDebugEnabled()) {
                JulLog.debug("mqtt server refresh task closed.");
            }
        } catch (Exception ex) {
            JulLog.error("close mqtt server refresh task error", ex);
        }
    }

    /**
     * 异步刷新
     */
    private void refreshAsync() {
        if (this.client == null) {
            return;
        }
        BackgroundService.submit(this::renderPane);
    }

    /**
     * 后台刷新并更新界面
     */
    private void renderPane() {
        if (this.destroyed || this.client == null) {
            return;
        }
        if (!this.refreshing.compareAndSet(false, true)) {
            return;
        }
        try {
            if (this.client.isConnected()) {
                this.client.refreshBrokerInfo();
            }
            FXUtil.runWait(this::refreshAll);
        } catch (Exception ex) {
            if (JulLog.isDebugEnabled()) {
                JulLog.debug("refresh mqtt server info failed: {}", ex.getMessage());
            }
        } finally {
            this.refreshing.set(false);
        }
    }

    /**
     * 刷新全部展示
     */
    private void refreshAll() {
        this.refreshHeader();
        ShellMqttSessionInfo session = this.client == null ? null : this.client.getSessionInfo();
        this.refreshSession(session);
        this.refreshCounters();
        this.refreshBroker(this.client == null ? null : this.client.getBrokerInfo());
    }

    /**
     * 刷新头部信息
     */
    private void refreshHeader() {
        if (this.infoController != null) {
            this.infoController.updateHeader(this.client);
        }
    }

    /**
     * 刷新会话信息
     *
     * @param session 会话信息
     */
    private void refreshSession(ShellMqttSessionInfo session) {
        if (this.infoController != null) {
            this.infoController.updateSession(session);
        }
    }

    /**
     * 刷新客户端计数器
     */
    private void refreshCounters() {
        if (this.infoController != null) {
            this.infoController.updateCounters(this.client);
        }
    }

    /**
     * 刷新Broker信息
     *
     * @param info Broker信息
     */
    private void refreshBroker(ShellMqttBrokerInfo info) {
        boolean empty = info == null || info.getUpdatedAt() <= 0;
        this.emptyLabel.setVisible(empty);
        this.emptyLabel.setManaged(empty);
        this.emptyLabel.setText(empty ? ShellI18nHelper.mqttBrokerEmpty() : "");
        if (empty) {
            this.updatedLabel.setText("");
        } else {
            String time = ShellMqttUtil.formatDateTime(info.getUpdatedAt());
            this.updatedLabel.setText(I18nResourceBundle.i18nString("shell.mqtt.broker.updatedAt") + ": " + time);
        }
        if (this.infoController != null) {
            this.infoController.updateBroker(info);
        }
        if (this.monitorController != null) {
            this.monitorController.update(info);
        }
    }

    /**
     * 刷新数据
     */
    @FXML
    private void refreshData() {
        this.refreshAsync();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttClientListener {

        @Override
        public void onMessage(ShellMqttMessage message) {
            FXUtil.runLater(ShellMqttServerTabController.this::refreshCounters);
        }

        @Override
        public void onSubscriptionsChanged() {
            FXUtil.runLater(() -> {
                refreshCounters();
                refreshHeader();
            });
        }

        @Override
        public void onSessionChanged(ShellMqttSessionInfo sessionInfo) {
            FXUtil.runLater(() -> {
                refreshHeader();
                refreshSession(sessionInfo);
            });
        }

        @Override
        public void onBrokerInfoChanged(ShellMqttBrokerInfo brokerInfo) {
            FXUtil.runLater(() -> refreshBroker(brokerInfo));
        }

        @Override
        public void onConnected(boolean reconnect) {
            FXUtil.runLater(ShellMqttServerTabController.this::refreshHeader);
        }

        @Override
        public void onDisconnected(int reasonCode, String reason) {
            FXUtil.runLater(ShellMqttServerTabController.this::refreshHeader);
        }

        @Override
        public void onMessagesCleared() {
            FXUtil.runLater(ShellMqttServerTabController.this::refreshCounters);
        }
    }
}