package cn.oyzh.easyshell.controller.mqtt;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttPublishRequest;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttUserProperty;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.mqtt.ShellMqttUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT 发布消息窗口控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "mqtt/shellMqttPublish.fxml"
)
public class ShellMqttPublishController extends StageController {

    /**
     * 页签面板
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 高级页签（MQTT 专属）
     */
    @FXML
    private FixedTab advancedTab;

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * 客户端
     */
    private ShellMqttClient client;

    /**
     * 主题
     */
    @FXML
    private ClearableTextField topic;

    /**
     * 负载格式
     */
    @FXML
    private FXComboBox<String> format;

    /**
     * QoS等级
     */
    @FXML
    private FXComboBox<Integer> qos;

    /**
     * 保留消息
     */
    @FXML
    private FXCheckBox retain;

    /**
     * 负载格式标识（v5属性）
     */
    @FXML
    private FXComboBox<String> payloadFormat;

    /**
     * 内容类型
     */
    @FXML
    private ClearableTextField contentType;

    /**
     * 响应主题
     */
    @FXML
    private ClearableTextField responseTopic;

    /**
     * 关联数据（HEX）
     */
    @FXML
    private ClearableTextField correlationData;

    /**
     * 消息过期时间（秒）
     */
    @FXML
    private NumberTextField expiry;

    /**
     * 用户属性
     */
    @FXML
    private FXTextArea userProps;

    /**
     * 负载内容
     */
    @FXML
    private ShellDataEditor payload;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.client = this.getProp("client");
        if (this.advancedTab != null) {
            boolean v5 = this.client != null && this.client.supportsV5Features();
            if (v5) {
                // 保持高级页签
            } else if (this.tabPane != null) {
                this.tabPane.getTabs().remove(this.advancedTab);
            }
        }
        Boolean locked = this.getProp("topicLocked");
        String presetTopic = this.getProp("topic");
        if (this.root != null) {
            ShellMqttUtil.applyStyle(this.root);
        }
        if (this.topic != null) {
            this.topic.setText(presetTopic == null ? "" : presetTopic);
            boolean topicLocked = Boolean.TRUE.equals(locked);
            this.topic.setEditable(!topicLocked);
            this.topic.setDisable(topicLocked);
        }
        this.updateTitle();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        if (this.format != null) {
            this.format.addItems(new String[]{ShellMqttUtil.FORMAT_PLAIN, ShellMqttUtil.FORMAT_JSON,
                    ShellMqttUtil.FORMAT_HEX, ShellMqttUtil.FORMAT_BASE64});
            this.format.value(ShellMqttUtil.FORMAT_PLAIN);
            this.format.selectedItemChanged((observable, oldValue, newValue) -> this.refreshPayloadFormatType());
            this.refreshPayloadFormatType();
        }
        if (this.topic != null) {
            this.topic.textProperty().addListener((observable, oldValue, newValue) -> this.updateTitle());
        }
        if (this.qos != null) {
            this.qos.addItems(new Integer[]{0, 1, 2});
            this.qos.value(0);
        }
        if (this.payloadFormat != null) {
            this.payloadFormat.addItems(new String[]{ShellI18nHelper.mqttPublishFormatUnspecified(),
                    ShellI18nHelper.mqttPublishFormatUtf8()});
            this.payloadFormat.value(ShellI18nHelper.mqttPublishFormatUnspecified());
        }
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.mqttTabPublish();
    }

    /**
     * 更新窗口标题中的主题
     */
    private void updateTitle() {
        if (this.stage == null || this.topic == null) {
            return;
        }
        String name = this.topic.getTextTrim();
        String title = ShellI18nHelper.mqttTabPublish();
        if (StringUtil.isNotEmpty(name)) {
            if (name.length() > 24) {
                name = "…" + name.substring(name.length() - 23);
            }
            title = title + ": " + name;
        }
        this.setTitle(title);
    }

    /**
     * 根据负载格式设置编辑器格式处理器
     */
    private void refreshPayloadFormatType() {
        if (this.payload == null) {
            return;
        }
        String formatValue = this.format == null ? null : this.format.value();
        EditorFormatType formatType = ShellMqttUtil.FORMAT_JSON.equalsIgnoreCase(formatValue)
                ? EditorFormatType.JSON : EditorFormatType.RAW;
        this.payload.setFormatType(formatType);
    }

    /**
     * 发布消息
     */
    @FXML
    private void publish() {
        if (this.client == null) {
            return;
        }
        String topicName = this.topic == null ? "" : this.topic.getTextTrim();
        if (StringUtil.isEmpty(topicName)) {
            MessageBox.warn(ShellI18nHelper.mqttPublishNeedTopic(), this.getWindow());
            return;
        }
        try {
            ShellMqttUtil.validateTopicName(topicName);
        } catch (ShellException ex) {
            MessageBox.warn(ex.getMessage(), this.getWindow());
            return;
        }
        String formatValue = this.format == null || this.format.value() == null ? ShellMqttUtil.FORMAT_PLAIN : this.format.value();
        byte[] payloadBytes;
        try {
            payloadBytes = ShellMqttUtil.parsePayload(this.payload == null ? "" : this.payload.getText(), formatValue);
        } catch (Exception ex) {
            MessageBox.warn(ex.getMessage(), this.getWindow());
            return;
        }
        ShellMqttPublishRequest request = new ShellMqttPublishRequest();
        request.setTopic(topicName);
        request.setPayload(payloadBytes == null ? new byte[0] : payloadBytes);
        Integer qosValue = this.qos == null ? null : this.qos.value();
        request.setQos(qosValue == null ? 0 : qosValue);
        request.setRetained(this.retain != null && this.retain.isSelected());
        if (this.client.supportsV5Features()) {
            String contentTypeText = this.contentType == null ? "" : this.contentType.getTextTrim();
            if (StringUtil.isNotEmpty(contentTypeText)) {
                request.setContentType(contentTypeText);
            }
            String responseTopicText = this.responseTopic == null ? "" : this.responseTopic.getTextTrim();
            if (StringUtil.isNotEmpty(responseTopicText)) {
                try {
                    ShellMqttUtil.validateTopicName(responseTopicText);
                } catch (ShellException ex) {
                    MessageBox.warn(ex.getMessage(), this.getWindow());
                    return;
                }
                request.setResponseTopic(responseTopicText);
            }
            String correlationText = this.correlationData == null ? "" : this.correlationData.getTextTrim();
            if (StringUtil.isNotEmpty(correlationText)) {
                try {
                    request.setCorrelationData(ShellMqttUtil.fromHex(correlationText));
                } catch (Exception ex) {
                    MessageBox.warn(ex.getMessage(), this.getWindow());
                    return;
                }
            }
            int expiryValue = this.expiry == null ? 0 : this.expiry.getIntValue();
            if (expiryValue > 0) {
                request.setMessageExpiryInterval((long) expiryValue);
            }
            if (this.payloadFormat != null && ShellI18nHelper.mqttPublishFormatUtf8().equals(this.payloadFormat.value())) {
                request.setPayloadFormat(1);
            }
            request.setUserProperties(this.parseUserProperties());
        }
        try {
            this.client.publish(request);
            MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 解析用户属性（每行 key=value）
     *
     * @return 用户属性列表
     */
    private List<ShellMqttUserProperty> parseUserProperties() {
        List<ShellMqttUserProperty> list = new ArrayList<>();
        if (this.userProps == null) {
            return list;
        }
        String text = this.userProps.text();
        if (StringUtil.isEmpty(text)) {
            return list;
        }
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String item = line == null ? "" : line.trim();
            if (item.isEmpty()) {
                continue;
            }
            int idx = item.indexOf('=');
            String key = idx < 0 ? item : item.substring(0, idx).trim();
            String value = idx < 0 ? "" : item.substring(idx + 1).trim();
            if (!key.isEmpty()) {
                list.add(new ShellMqttUserProperty(key, value));
            }
        }
        return list;
    }

    /**
     * 清空表单
     */
    @FXML
    private void clearForm() {
        if (this.payload != null) {
            this.payload.clear();
        }
        if (this.userProps != null) {
            this.userProps.clear();
        }
    }
}
