package cn.oyzh.easyshell.tabs.mqttv5.subscriptions;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.fx.mqttv5.ShellMqttV5SubscriptionActionTableColumn;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.tabs.mqttv5.ShellMqttV5TabPane;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.mqttv5.ShellMqttV5ViewFactory;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * MQTT v5 订阅管理标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5SubscriptionsTabController extends RichTabController {

    /**
     * 客户端
     */
    private ShellMqttV5Client client;

    /**
     * 是否已监听客户端
     */
    private boolean attached;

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
     * 操作列
     */
    @FXML
    private ShellMqttV5SubscriptionActionTableColumn actionColumn;

    /**
     * 订阅表格
     */
    @FXML
    private FXTableView<ShellMqttV5Subscription> subTable;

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
            this.actionColumn.setViewAction(this::viewMessages);
            this.actionColumn.setPublishAction(this::publishSubscription);
        }
        if (this.subTable != null) {
            this.subTable.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2) {
                    this.editSubscription();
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
     * 刷新订阅列表
     */
    private void reload() {
        if (this.client == null || this.subTable == null) {
            return;
        }
        String kw = this.searchFilter == null ? "" : this.searchFilter.getTextTrim().toLowerCase(Locale.ROOT);
        List<ShellMqttV5Subscription> all = this.client.getSubscriptions();
        List<ShellMqttV5Subscription> filtered = new ArrayList<>();
        for (ShellMqttV5Subscription subscription : all) {
            String filter = subscription.getTopicFilter() == null ? "" : subscription.getTopicFilter().toLowerCase(Locale.ROOT);
            if (StringUtil.isEmpty(kw) || filter.contains(kw)) {
                filtered.add(subscription);
            }
        }
        this.subTable.getItems().setAll(filtered);
        if (this.infoLabel != null) {
            this.infoLabel.setText(ShellI18nHelper.mqttv5SubCountText(all.size(), filtered.size()));
        }
    }

    /**
     * 新增订阅
     */
    @FXML
    private void addSubscription() {
        if (this.client == null) {
            return;
        }
        StageAdapter adapter = ShellMqttV5ViewFactory.addSubscription(this.client);
        if (adapter != null) {
            this.reload();
        }
    }

    /**
     * 编辑订阅
     */
    @FXML
    private void editSubscription() {
        if (this.client == null) {
            return;
        }
        ShellMqttV5Subscription subscription = this.selectedSubscription();
        if (subscription == null) {
            return;
        }
        StageAdapter adapter = ShellMqttV5ViewFactory.editSubscription(this.client, subscription);
        if (adapter != null) {
            this.reload();
        }
    }

    /**
     * 取消订阅
     */
    @FXML
    private void deleteSubscription() {
        if (this.client == null) {
            return;
        }
        ShellMqttV5Subscription subscription = this.selectedSubscription();
        if (subscription == null) {
            return;
        }
        String filter = subscription.getTopicFilter();
        if (!MessageBox.confirm(ShellI18nHelper.mqttv5UnsubscribeConfirm(filter), this.getWindow())) {
            return;
        }
        BackgroundService.submit(() -> {
            try {
                this.client.unsubscribe(filter);
                FXUtil.runLater(() -> {
                    this.reload();
                    MessageBox.okToast(ShellI18nHelper.mqttv5Unsubscribed(), this.getWindow());
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 查看订阅主题的消息
     *
     * @param selected 订阅
     */
    private void viewMessages(ShellMqttV5Subscription selected) {
        if (this.client == null || selected == null || StringUtil.isEmpty(selected.getTopicFilter())) {
            return;
        }
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttV5TabPane tabPane) {
            tabPane.openMessages(selected.getTopicFilter());
        }
    }

    /**
     * 发布到订阅主题（合法发布主题时固定主题，含通配符时预填可编辑）
     *
     * @param selected 订阅
     */
    private void publishSubscription(ShellMqttV5Subscription selected) {
        if (this.client == null || selected == null || StringUtil.isEmpty(selected.getTopicFilter())) {
            return;
        }
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttV5TabPane tabPane) {
            String filter = selected.getTopicFilter();
            if (ShellMqttV5Util.isValidTopicName(filter)) {
                tabPane.openPublishFixed(filter);
            } else {
                tabPane.openPublish(filter);
            }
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
     * 获取选中订阅
     *
     * @return 订阅
     */
    private ShellMqttV5Subscription selectedSubscription() {
        return this.subTable == null ? null : this.subTable.getSelectedItem();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onSubscriptionsChanged() {
            FXUtil.runLater(ShellMqttV5SubscriptionsTabController.this::reload);
        }
    }
}