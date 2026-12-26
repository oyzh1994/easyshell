package cn.oyzh.easyshell.tabs.mqttv5.messages;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.fx.mqttv5.ShellMqttV5MessageTableView;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.tabs.mqttv5.ShellMqttV5TabPane;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.information.MessageBox;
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
     * 报文类型过滤
     */
    @FXML
    private FXComboBox<String> packetTypeFilter;

    /**
     * QoS过滤
     */
    @FXML
    private FXComboBox<String> qosFilter;

    /**
     * 方向过滤
     */
    @FXML
    private FXComboBox<String> dirFilter;

    /**
     * 保留过滤
     */
    @FXML
    private FXComboBox<String> retainFilter;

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

    /**
     * 负载时间
     */
    @FXML
    private FXLabel payloadTime;

    /**
     * 扩展属性文本
     */
    @FXML
    private FXLabel propertiesLabel;

    /**
     * 负载内容
     */
    @FXML
    private FXTextArea payloadArea;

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
        if (this.messageTable != null) {
            this.messageTable.selectedItemChanged((observable, oldValue, newValue) -> this.showMessage(newValue));
        }
        this.initFilterCombos();
    }

    /**
     * 初始化过滤下拉框
     */
    private void initFilterCombos() {
        String all = ShellI18nHelper.mqttv5FilterAll();
        if (this.packetTypeFilter != null) {
            List<String> options = new ArrayList<>();
            options.add(all);
            for (String packetType : ShellMqttV5Message.PACKET_TYPES) {
                options.add(packetType);
            }
            this.packetTypeFilter.addItems(options);
            this.packetTypeFilter.getSelectionModel().select(0);
            this.packetTypeFilter.selectedItemChanged((observable, oldValue, newValue) -> this.reload());
        }
        if (this.qosFilter != null) {
            this.qosFilter.addItems(new String[]{all, "QoS 0", "QoS 1", "QoS 2"});
            this.qosFilter.getSelectionModel().select(0);
            this.qosFilter.selectedItemChanged((observable, oldValue, newValue) -> this.reload());
        }
        if (this.dirFilter != null) {
            this.dirFilter.addItems(new String[]{all, "RX", "TX"});
            this.dirFilter.getSelectionModel().select(0);
            this.dirFilter.selectedItemChanged((observable, oldValue, newValue) -> this.reload());
        }
        if (this.retainFilter != null) {
            this.retainFilter.addItems(new String[]{all, ShellI18nHelper.mqttv5MsgRetain(),
                    ShellI18nHelper.mqttv5FilterNotRetain()});
            this.retainFilter.getSelectionModel().select(0);
            this.retainFilter.selectedItemChanged((observable, oldValue, newValue) -> this.reload());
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
     * 按主题过滤消息并回填搜索框
     *
     * @param topic 主题
     */
    public void filterByTopic(String topic) {
        if (this.packetTypeFilter != null) {
            this.packetTypeFilter.getSelectionModel().select(0);
        }
        if (this.qosFilter != null) {
            this.qosFilter.getSelectionModel().select(0);
        }
        if (this.dirFilter != null) {
            this.dirFilter.getSelectionModel().select(0);
        }
        if (this.retainFilter != null) {
            this.retainFilter.getSelectionModel().select(0);
        }
        if (this.searchMsg != null) {
            this.searchMsg.setText(topic == null ? "" : topic);
        }
        this.reload();
    }

    /**
     * 重新加载消息列表
     */
    public void reload() {
        if (this.client == null || this.messageTable == null) {
            return;
        }
        List<ShellMqttV5Message> all = this.client.getMessages();
        List<ShellMqttV5Message> filtered = new ArrayList<>();
        for (ShellMqttV5Message message : all) {
            if (this.matches(message)) {
                filtered.add(message);
            }
        }
        this.messageTable.setMessagesDesc(filtered);
        this.showMessage(this.messageTable.getSelectedItem());
        this.refreshInfo(all.size(), filtered.size());
    }

    /**
     * 展示消息负载
     *
     * @param message 消息
     */
    private void showMessage(ShellMqttV5Message message) {
        if (this.payloadArea == null) {
            return;
        }
        if (message == null) {
            if (this.payloadTime != null) {
                this.payloadTime.setText("");
            }
            if (this.propertiesLabel != null) {
                this.propertiesLabel.setText("");
            }
            this.payloadArea.text("");
            return;
        }
        if (this.payloadTime != null) {
            this.payloadTime.setText(message.getDateTimeText());
        }
        if (this.propertiesLabel != null) {
            String props = ShellMqttV5Util.propertiesSummary(message);
            this.propertiesLabel.setText(props == null ? "" : props);
        }
        String format = ShellMqttV5Util.detectFormat(message.getPayload());
        String text;
        try {
            text = ShellMqttV5Util.formatPayload(message.getPayload(), format);
        } catch (Exception ex) {
            text = message.payloadText();
        }
        this.payloadArea.text(text == null ? "" : text);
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
     * 消息是否匹配当前过滤条件
     *
     * @param message 消息
     * @return 结果
     */
    private boolean matches(ShellMqttV5Message message) {
        int packetTypeIndex = this.packetTypeFilter == null ? 0 : this.packetTypeFilter.getSelectionModel().getSelectedIndex();
        if (packetTypeIndex > 0) {
            String packetType = this.packetTypeFilter.getSelectedItem();
            if (packetType == null || !packetType.equals(message.getPacketType())) {
                return false;
            }
        }
        int qosIndex = this.qosFilter == null ? 0 : this.qosFilter.getSelectionModel().getSelectedIndex();
        if (qosIndex > 0 && message.getQos() != qosIndex - 1) {
            return false;
        }
        int dirIndex = this.dirFilter == null ? 0 : this.dirFilter.getSelectionModel().getSelectedIndex();
        if (dirIndex == 1 && message.isOutbound()) {
            return false;
        }
        if (dirIndex == 2 && !message.isOutbound()) {
            return false;
        }
        int retainIndex = this.retainFilter == null ? 0 : this.retainFilter.getSelectionModel().getSelectedIndex();
        if (retainIndex == 1 && !message.isRetained()) {
            return false;
        }
        if (retainIndex == 2 && message.isRetained()) {
            return false;
        }
        String kw = this.searchKw();
        if (StringUtil.isEmpty(kw)) {
            return true;
        }
        String topic = message.getTopic() == null ? "" : message.getTopic().toLowerCase(Locale.ROOT);
        String payload = message.payloadText() == null ? "" : message.payloadText().toLowerCase(Locale.ROOT);
        if (topic.contains(kw) || payload.contains(kw)) {
            return true;
        }
        // 通配符主题过滤器（含共享订阅）按 MQTT 主题匹配规则过滤
        String filter = this.searchMsg == null ? "" : this.searchMsg.getTextTrim();
        return ShellMqttV5Util.topicMatches(filter, message.getTopic());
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
     * 清空消息
     */
    @FXML
    private void clearMessages() {
        if (this.client == null) {
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.mqttv5ConfirmClearMessages(), this.getWindow())) {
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
                if (message != null && messageTable != null && matches(message)) {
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