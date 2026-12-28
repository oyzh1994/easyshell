package cn.oyzh.easyshell.tabs.mqtt.messages;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttClientListener;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.easyshell.fx.mqtt.ShellMqttMessageTableView;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.mqtt.ShellMqttUtil;
import cn.oyzh.easyshell.tabs.mqtt.ShellMqttTabPane;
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
 * MQTT 消息标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttMessagesTabController extends RichTabController {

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
    private ShellMqttMessageTableView messageTable;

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
        ShellMqttUtil.applyStyle(this.getTabContent());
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
        String all = ShellI18nHelper.mqttFilterAll();
        if (this.packetTypeFilter != null) {
            this.packetTypeFilter.addItems(this.packetTypeOptions(all, true));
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
            this.retainFilter.addItems(new String[]{all, ShellI18nHelper.mqttMsgRetain(),
                    ShellI18nHelper.mqttFilterNotRetain()});
            this.retainFilter.getSelectionModel().select(0);
            this.retainFilter.selectedItemChanged((observable, oldValue, newValue) -> this.reload());
        }
    }

    /**
     * 构建报文类型过滤选项
     *
     * @param all 全部选项文本
     * @param v5  是否MQTT v5
     * @return 选项列表
     */
    private List<String> packetTypeOptions(String all, boolean v5) {
        List<String> options = new ArrayList<>();
        options.add(all);
        for (String packetType : ShellMqttMessage.PACKET_TYPES) {
            if (!v5 && ShellMqttMessage.PACKET_TYPE_AUTH.equals(packetType)) {
                continue;
            }
            options.add(packetType);
        }
        return options;
    }

    /**
     * 按协议版本刷新报文类型过滤选项
     *
     * @param v5 是否MQTT v5
     */
    private void refreshPacketTypeFilter(boolean v5) {
        if (this.packetTypeFilter == null) {
            return;
        }
        this.packetTypeFilter.getItems().clear();
        this.packetTypeFilter.addItems(this.packetTypeOptions(ShellI18nHelper.mqttFilterAll(), v5));
        this.packetTypeFilter.getSelectionModel().select(0);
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
        this.refreshPacketTypeFilter(client.supportsV5Features());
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
        List<ShellMqttMessage> all = this.client.getMessages();
        List<ShellMqttMessage> filtered = new ArrayList<>();
        for (ShellMqttMessage message : all) {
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
    private void showMessage(ShellMqttMessage message) {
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
            String props = ShellMqttUtil.propertiesSummary(message);
            this.propertiesLabel.setText(props == null ? "" : props);
        }
        String format = ShellMqttUtil.detectFormat(message.getPayload());
        String text;
        try {
            text = ShellMqttUtil.formatPayload(message.getPayload(), format);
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
            this.infoLabel.setText(ShellI18nHelper.mqttSubCountText(total, shown));
        }
    }

    /**
     * 消息是否匹配当前过滤条件
     *
     * @param message 消息
     * @return 结果
     */
    private boolean matches(ShellMqttMessage message) {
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
        return ShellMqttUtil.topicMatches(filter, message.getTopic());
    }

    /**
     * 打开发布消息页（自由输入主题）
     */
    @FXML
    private void publishMessage() {
        if (this.client == null) {
            return;
        }
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttTabPane tabPane) {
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
        if (!MessageBox.confirm(ShellI18nHelper.mqttConfirmClearMessages(), this.getWindow())) {
            return;
        }
        this.client.clearMessages();
        this.reload();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttClientListener {

        @Override
        public void onMessage(ShellMqttMessage message) {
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
            FXUtil.runLater(ShellMqttMessagesTabController.this::reload);
        }
    }
}