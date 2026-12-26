package cn.oyzh.easyshell.tabs.mqttv5.topics;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.fx.mqttv5.ShellMqttV5TopicActionTableColumn;
import cn.oyzh.easyshell.fx.mqttv5.ShellMqttV5TopicStateTableColumn;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.tabs.mqttv5.ShellMqttV5TabPane;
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
 * MQTT v5 主题列表标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicsTabController extends RichTabController {

    /**
     * 客户端
     */
    private ShellMqttV5Client client;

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
    private final ShellMqttV5ClientListener clientListener = new ClientListener();

    /**
     * 搜索关键字
     */
    @FXML
    private ClearableTextField searchFilter;

    /**
     * 状态列
     */
    @FXML
    private ShellMqttV5TopicStateTableColumn stateColumn;

    /**
     * 操作列
     */
    @FXML
    private ShellMqttV5TopicActionTableColumn actionColumn;

    /**
     * 主题表格
     */
    @FXML
    private FXTableView<ShellMqttV5TopicInfo> topicTable;

    /**
     * 统计信息
     */
    @FXML
    private FXLabel infoLabel;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        ShellMqttV5Util.applyStyle(this.getTabContent());
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        if (this.searchFilter != null) {
            this.searchFilter.textProperty().addListener((observable, oldValue, newValue) -> this.reload());
        }
        if (this.actionColumn != null) {
            this.actionColumn.setDetailAction(this::openDetail);
            this.actionColumn.setPublishAction(this::publishTopic);
        }
        if (this.stateColumn != null) {
            this.stateColumn.setSubscribeAction(this::toggleSubscribe);
        }
        if (this.topicTable != null) {
            this.topicTable.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2) {
                    this.openDetail(this.selectedTopic());
                }
            });
        }
    }

    /**
     * 初始化
     *
     * @param client 客户端
     */
    public void init(ShellMqttV5Client client) {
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
        ShellMqttV5TopicInfo selected = this.selectedTopic();
        if (selected != null) {
            selectedTopic = selected.getTopic();
        }
        String kw = this.searchFilter == null ? "" : this.searchFilter.getTextTrim().toLowerCase(Locale.ROOT);
        List<ShellMqttV5TopicInfo> all = this.client.getTopicList();
        List<ShellMqttV5TopicInfo> filtered = new ArrayList<>();
        for (ShellMqttV5TopicInfo info : all) {
            String topic = info.getTopic() == null ? "" : info.getTopic().toLowerCase(Locale.ROOT);
            if (StringUtil.isEmpty(kw) || topic.contains(kw)) {
                filtered.add(info);
            }
        }
        this.topicTable.getItems().setAll(filtered);
        if (StringUtil.isNotEmpty(selectedTopic) && this.topicTable.getItems() != null) {
            for (ShellMqttV5TopicInfo info : this.topicTable.getItems()) {
                if (StringUtil.equals(selectedTopic, info.getTopic())) {
                    this.topicTable.getSelectionModel().select(info);
                    break;
                }
            }
        }
        if (this.infoLabel != null) {
            this.infoLabel.setText(ShellI18nHelper.mqttv5SubCountText(all.size(), filtered.size()));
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
    private void toggleSubscribe(ShellMqttV5TopicInfo selected, boolean subscribed) {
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
    private void subscribeTopic(ShellMqttV5TopicInfo selected) {
        String topic = selected.getTopic();
        BackgroundService.submit(() -> {
            try {
                this.client.subscribe(new ShellMqttV5Subscription(topic, 0));
                FXUtil.runLater(() -> {
                    this.reload();
                    MessageBox.okToast(ShellI18nHelper.mqttv5Subscribed() + ": " + topic, this.getWindow());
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
    private void unsubscribeTopic(ShellMqttV5TopicInfo selected) {
        String topic = selected.getTopic();
        BackgroundService.submit(() -> {
            try {
                this.client.unsubscribe(topic);
                FXUtil.runLater(() -> {
                    this.reload();
                    MessageBox.okToast(ShellI18nHelper.mqttv5Unsubscribed() + ": " + topic, this.getWindow());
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
     * 打开主题详情
     *
     * @param selected 主题
     */
    private void openDetail(ShellMqttV5TopicInfo selected) {
        if (this.client == null || selected == null || StringUtil.isEmpty(selected.getTopic())) {
            return;
        }
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttV5TabPane tabPane) {
            String topic = selected.getTopic();
            tabPane.openTopic(topic, this.client.getTopicInfo(topic));
        }
    }

    /**
     * 发布到指定主题（主题不可修改）
     *
     * @param selected 主题
     */
    private void publishTopic(ShellMqttV5TopicInfo selected) {
        if (this.client == null || selected == null || StringUtil.isEmpty(selected.getTopic())) {
            return;
        }
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttV5TabPane tabPane) {
            tabPane.openPublishFixed(selected.getTopic());
        }
    }

    /**
     * 打开发布消息页（自由输入主题）
     */
    @FXML
    private void publishMessage() {
        if (this.client == null) {
            return;
        }
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttV5TabPane tabPane) {
            tabPane.openPublish("");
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
    private ShellMqttV5TopicInfo selectedTopic() {
        return this.topicTable == null ? null : this.topicTable.getSelectedItem();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onMessage(ShellMqttV5Message message) {
            ShellMqttV5TopicsTabController.this.scheduleReload();
        }

        @Override
        public void onSubscriptionsChanged() {
            ShellMqttV5TopicsTabController.this.scheduleReload();
        }

        @Override
        public void onMessagesCleared() {
            ShellMqttV5TopicsTabController.this.scheduleReload();
        }
    }
}