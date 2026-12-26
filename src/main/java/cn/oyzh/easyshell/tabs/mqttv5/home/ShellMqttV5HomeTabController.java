package cn.oyzh.easyshell.tabs.mqttv5.home;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5SessionInfo;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.tabs.mqttv5.ShellMqttV5TabPane;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.event.Event;
import javafx.fxml.FXML;

/**
 * MQTT v5 主页标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5HomeTabController extends RichTabController {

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
     * 版本
     */
    @FXML
    private FXLabel version;

    /**
     * 服务名称
     */
    @FXML
    private FXLabel serverName;

    /**
     * 客户端ID
     */
    @FXML
    private FXLabel clientId;

    /**
     * 消息数量
     */
    @FXML
    private FXLabel messageCount;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.tabPaneProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellMqttV5TabPane tabPane) {
                if (tabPane.getClient() != null) {
                    this.attachClient(tabPane.getClient());
                } else {
                    tabPane.clientProperty().addListener((observable1, oldValue1, newValue1) -> {
                        if (newValue1 != null) {
                            this.attachClient(newValue1);
                        }
                    });
                }
            }
        });
        super.flushTab();
    }

    /**
     * 绑定客户端
     *
     * @param client 客户端
     */
    private void attachClient(ShellMqttV5Client client) {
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
     * 刷新全部信息
     */
    private void refreshAll() {
        this.refreshServer(this.client == null ? null : this.client.getBrokerInfo());
        this.refreshClientId();
        this.refreshMessageCount();
    }

    /**
     * 刷新客户端ID
     */
    private void refreshClientId() {
        ShellMqttV5SessionInfo session = this.client == null ? null : this.client.getSessionInfo();
        String clientId = null;
        if (session != null) {
            if (StringUtil.isNotBlank(session.getClientId())) {
                clientId = session.getClientId();
            } else if (StringUtil.isNotBlank(session.getAssignedClientId())) {
                clientId = session.getAssignedClientId();
            } else if (StringUtil.isNotBlank(session.getRequestedClientId())) {
                clientId = session.getRequestedClientId();
            }
        }
        this.clientId.text(StringUtil.isBlank(clientId) ? "-" : clientId);
    }

    /**
     * 刷新服务器信息
     *
     * @param info Broker信息
     */
    private void refreshServer(ShellMqttV5BrokerInfo info) {
        String version = info == null ? null : info.getVersion();
        String name = info == null ? null : info.getName();
        this.version.text(StringUtil.isBlank(version) ? "-" : version);
        this.serverName.text(StringUtil.isBlank(name) ? "-" : name);
    }

    /**
     * 刷新消息数量
     */
    private void refreshMessageCount() {
        if (this.client == null) {
            return;
        }
        long count = this.client.getReceivedCount() + this.client.getPublishedCount();
        this.messageCount.text(Long.toString(count));
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onMessage(ShellMqttV5Message message) {
            FXUtil.runLater(ShellMqttV5HomeTabController.this::refreshMessageCount);
        }

        @Override
        public void onBrokerInfoChanged(ShellMqttV5BrokerInfo brokerInfo) {
            FXUtil.runLater(() -> refreshServer(brokerInfo));
        }

        @Override
        public void onConnected(boolean reconnect) {
            FXUtil.runLater(ShellMqttV5HomeTabController.this::refreshAll);
        }

        @Override
        public void onMessagesCleared() {
            FXUtil.runLater(ShellMqttV5HomeTabController.this::refreshMessageCount);
        }
    }
}