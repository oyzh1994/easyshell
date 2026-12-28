package cn.oyzh.easyshell.tabs.mqtt.topics;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttClientListener;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSubscription;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttTopicInfo;
import cn.oyzh.easyshell.fx.mqtt.ShellMqttTopicActionTableColumn;
import cn.oyzh.easyshell.fx.mqtt.ShellMqttTopicStateTableColumn;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.mqtt.ShellMqttUtil;
import cn.oyzh.easyshell.tabs.mqtt.ShellMqttTabPane;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * MQTT 主题列表标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTopicsTabController extends RichTabController {

    /**
     * 客户端
     */
    private ShellMqttClient client;

    /**
     * 是否已监听客户端
     */
    private boolean attached;

    /**
     * 是否已调度刷新
     */
    private final AtomicBoolean reloadScheduled = new AtomicBoolean(false);

    /**
     * 客户端监听器
     */
    private final ShellMqttClientListener clientListener = new ClientListener();

    /**
     * 搜索关键字
     */
    @FXML
    private ClearableTextField searchFilter;

    /**
     * 状态列
     */
    @FXML
    private ShellMqttTopicStateTableColumn stateColumn;

    /**
     * 操作列
     */
    @FXML
    private ShellMqttTopicActionTableColumn actionColumn;

    /**
     * 主题表格
     */
    @FXML
    private FXTableView<ShellMqttTopicInfo> topicTable;

    /**
     * 统计信息
     */
    @FXML
    private FXLabel infoLabel;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        ShellMqttUtil.applyStyle(this.getTabContent());
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        if (this.searchFilter != null) {
            this.searchFilter.textProperty().addListener((observable, oldValue, newValue) -> this.reload());
        }
        if (this.actionColumn != null) {
            this.actionColumn.setViewAction(this::viewTopic);
            this.actionColumn.setPublishAction(this::publishTopic);
        }
        if (this.stateColumn != null) {
            this.stateColumn.setSubscribeAction(this::toggleSubscribe);
        }
        if (this.topicTable != null) {
            this.topicTable.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2) {
                    this.viewTopic(this.selectedTopic());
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
        this.client = client;
        if (!this.attached && client != null) {
            client.addListener(this.clientListener);
            this.attached = true;
        }
        this.reload();
    }

    @Override
    public void onTabClosed(Event event) {
        if (this.client != null && this.attached) {
            this.client.removeListener(this.clientListener);
            this.attached = false;
        }
        super.onTabClosed(event);
    }

    /**
     * 刷新主题列表
     */
    private void reload() {
        if (this.client == null || this.topicTable == null) {
            return;
        }
        String selectedTopic = null;
        ShellMqttTopicInfo selected = this.selectedTopic();
        if (selected != null) {
            selectedTopic = selected.getTopic();
        }
        String kw = this.searchFilter == null ? "" : this.searchFilter.getTextTrim().toLowerCase(Locale.ROOT);
        List<ShellMqttTopicInfo> all = this.client.getTopicList();
        List<ShellMqttTopicInfo> filtered = new ArrayList<>();
        for (ShellMqttTopicInfo info : all) {
            String topic = info.getTopic() == null ? "" : info.getTopic().toLowerCase(Locale.ROOT);
            if (StringUtil.isEmpty(kw) || topic.contains(kw)) {
                filtered.add(info);
            }
        }
        this.topicTable.getItems().setAll(filtered);
        if (StringUtil.isNotEmpty(selectedTopic) && this.topicTable.getItems() != null) {
            for (ShellMqttTopicInfo info : this.topicTable.getItems()) {
                if (StringUtil.equals(selectedTopic, info.getTopic())) {
                    this.topicTable.getSelectionModel().select(info);
                    break;
                }
            }
        }
        if (this.infoLabel != null) {
            this.infoLabel.setText(ShellI18nHelper.mqttSubCountText(all.size(), filtered.size()));
        }
    }

    /**
     * 调度刷新主题列表
     */
    private void scheduleReload() {
        if (!this.reloadScheduled.compareAndSet(false, true)) {
            return;
        }
        TaskManager.startDelay(() -> {
            this.reloadScheduled.set(false);
            FXUtil.runLater(this::reload);
        }, 120);
    }

    /**
     * 切换订阅状态
     *
     * @param selected   主题
     * @param subscribed 是否订阅
     */
    private void toggleSubscribe(ShellMqttTopicInfo selected, boolean subscribed) {
        if (this.client == null || selected == null || StringUtil.isEmpty(selected.getTopic())) {
            return;
        }
        if (subscribed) {
            this.subscribeTopic(selected);
        } else {
            this.unsubscribeTopic(selected);
        }
    }

    /**
     * 订阅主题
     *
     * @param selected 主题
     */
    private void subscribeTopic(ShellMqttTopicInfo selected) {
        String topic = selected.getTopic();
        BackgroundService.submit(() -> {
            try {
                this.client.subscribe(new ShellMqttSubscription(topic, 0));
                FXUtil.runLater(() -> {
                    this.reload();
                    MessageBox.okToast(ShellI18nHelper.mqttSubscribed() + ": " + topic, this.getWindow());
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> {
                    this.reload();
                    MessageBox.exception(ex, this.getWindow());
                });
            }
        });
    }

    /**
     * 取消订阅主题
     *
     * @param selected 主题
     */
    private void unsubscribeTopic(ShellMqttTopicInfo selected) {
        String topic = selected.getTopic();
        BackgroundService.submit(() -> {
            try {
                this.client.unsubscribe(topic);
                FXUtil.runLater(() -> {
                    this.reload();
                    MessageBox.okToast(ShellI18nHelper.mqttUnsubscribed() + ": " + topic, this.getWindow());
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> {
                    this.reload();
                    MessageBox.exception(ex, this.getWindow());
                });
            }
        });
    }

    /**
     * 查看主题消息
     *
     * @param selected 主题
     */
    private void viewTopic(ShellMqttTopicInfo selected) {
        if (this.client == null || selected == null || StringUtil.isEmpty(selected.getTopic())) {
            return;
        }
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttTabPane tabPane) {
            tabPane.openMessages(selected.getTopic());
        }
    }

    /**
     * 发布到指定主题（主题不可修改）
     *
     * @param selected 主题
     */
    private void publishTopic(ShellMqttTopicInfo selected) {
        if (this.client == null || selected == null || StringUtil.isEmpty(selected.getTopic())) {
            return;
        }
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttTabPane tabPane) {
            tabPane.openPublishFixed(selected.getTopic());
        }
    }

    /**
     * 刷新数据
     */
    @FXML
    private void refreshData() {
        this.reload();
    }

    /**
     * 获取选中主题
     *
     * @return 主题信息
     */
    private ShellMqttTopicInfo selectedTopic() {
        return this.topicTable == null ? null : this.topicTable.getSelectedItem();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttClientListener {

        @Override
        public void onMessage(ShellMqttMessage message) {
            ShellMqttTopicsTabController.this.scheduleReload();
        }

        @Override
        public void onSubscriptionsChanged() {
            ShellMqttTopicsTabController.this.scheduleReload();
        }

        @Override
        public void onMessagesCleared() {
            ShellMqttTopicsTabController.this.scheduleReload();
        }
    }
}