package cn.oyzh.easyshell.tabs.mqttv5.messages;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.fx.mqttv5.ShellMqttV5MessageTableView;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * MQTT v5 消息标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5MessagesTabController extends RichTabController {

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
     * 消息搜索
     */
    @FXML
    private ClearableTextField searchMsg;

    /**
     * 消息数量信息
     */
    @FXML
    private FXLabel infoLabel;

    /**
     * 消息流表格
     */
    @FXML
    private ShellMqttV5MessageTableView messageTable;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        ShellMqttV5Util.applyStyle(this.getTabContent());
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        if (this.searchMsg != null) {
            this.searchMsg.textProperty().addListener((observable, oldValue, newValue) -> this.reload());
        }
    }

    /**
     * 初始化
     *
     * @param client 客户端
     */
    public void init(ShellMqttV5Client client) {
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
     * 重新加载消息列表
     */
    public void reload() {
        if (this.client == null || this.messageTable == null) {
            return;
        }
        String kw = this.searchKw();
        List<ShellMqttV5Message> all = this.client.getMessages();
        List<ShellMqttV5Message> filtered = new ArrayList<>();
        for (ShellMqttV5Message message : all) {
            if (this.matches(message, kw)) {
                filtered.add(message);
            }
        }
        this.messageTable.setMessagesDesc(filtered);
        this.refreshInfo(all.size(), filtered.size());
    }

    /**
     * 获取搜索关键字
     *
     * @return 小写关键字
     */
    private String searchKw() {
        return this.searchMsg == null ? "" : this.searchMsg.getTextTrim().toLowerCase(Locale.ROOT);
    }

    /**
     * 刷新数量信息
     *
     * @param total 总数
     * @param shown 显示数
     */
    private void refreshInfo(int total, int shown) {
        if (this.infoLabel != null) {
            this.infoLabel.setText(ShellI18nHelper.mqttv5SubCountText(total, shown));
        }
    }

    /**
     * 消息是否匹配关键字
     *
     * @param message 消息
     * @param kw      小写关键字
     * @return 结果
     */
    private boolean matches(ShellMqttV5Message message, String kw) {
        if (StringUtil.isEmpty(kw)) {
            return true;
        }
        String topic = message.getTopic() == null ? "" : message.getTopic().toLowerCase(Locale.ROOT);
        String payload = message.payloadText() == null ? "" : message.payloadText().toLowerCase(Locale.ROOT);
        return topic.contains(kw) || payload.contains(kw);
    }

    /**
     * 刷新数据
     */
    @FXML
    private void refreshData() {
        this.reload();
    }

    /**
     * 清空消息
     */
    @FXML
    private void clearMessages() {
        if (this.client == null) {
            return;
        }
        this.client.clearMessages();
        this.reload();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onMessage(ShellMqttV5Message message) {
            FXUtil.runLater(() -> {
                if (message != null && messageTable != null && matches(message, searchKw())) {
                    messageTable.addFirst(message);
                }
                if (messageTable != null) {
                    int total = client == null ? 0 : client.getMessages().size();
                    refreshInfo(total, messageTable.getItems().size());
                }
            });
        }

        @Override
        public void onMessagesCleared() {
            FXUtil.runLater(ShellMqttV5MessagesTabController.this::reload);
        }
    }
}