package cn.oyzh.easyshell.controller.mqttv5;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * MQTT v5 新增/编辑订阅弹窗控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "mqttv5/shellMqttV5Subscription.fxml"
)
/**
 * Mqtt V 5 Subscription 控制器。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5SubscriptionController extends StageController {

    /**
     * 客户端
     */
    private ShellMqttV5Client client;

    /**
     * 编辑的订阅
     */
    private ShellMqttV5Subscription subscription;

    /**
     * 主题过滤器
     */
    @FXML
    private ClearableTextField topicFilter;

    /**
     * QoS
     */
    @FXML
    private FXComboBox<String> qos;

    /**
     * No Local
     */
    @FXML
    private FXCheckBox noLocal;

    /**
     * Retain As Published
     */
    @FXML
    private FXCheckBox rap;

    /**
     * 保留消息处理方式
     */
    @FXML
    private FXComboBox<String> retainHandling;

    /**
     * 订阅标识符
     */
    @FXML
    private ClearableTextField subscriptionId;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.client = this.getProp("client");
        this.subscription = this.getProp("subscription");
        // 下拉选项
        String qos0 = ShellI18nHelper.mqttv5Qos0();
        String qos1 = ShellI18nHelper.mqttv5Qos1();
        String qos2 = ShellI18nHelper.mqttv5Qos2();
        this.qos.addItems(new String[]{qos0, qos1, qos2});
        this.qos.value(qos0);
        String send = ShellI18nHelper.mqttv5RetainHandlingSend();
        String sendNew = ShellI18nHelper.mqttv5RetainHandlingSendNew();
        String noSend = ShellI18nHelper.mqttv5RetainHandlingDoNotSend();
        this.retainHandling.addItems(new String[]{send, sendNew, noSend});
        this.retainHandling.value(send);
        if (this.subscription != null) {
            this.topicFilter.setText(this.subscription.getTopicFilter());
            int qos = Math.max(0, Math.min(2, this.subscription.getQos()));
            this.qos.value(qos == 0 ? qos0 : qos == 1 ? qos1 : qos2);
            this.noLocal.setSelected(this.subscription.isNoLocal());
            this.rap.setSelected(this.subscription.isRetainAsPublished());
            int handling = this.subscription.getRetainHandling();
            if (handling == ShellMqttV5Util.RETAIN_HANDLING_SEND_NEW) {
                this.retainHandling.value(sendNew);
            } else if (handling == ShellMqttV5Util.RETAIN_HANDLING_DO_NOT_SEND) {
                this.retainHandling.value(noSend);
            } else {
                this.retainHandling.value(send);
            }
            Integer subId = this.subscription.getSubscriptionIdentifier();
            this.subscriptionId.setText(subId == null ? "" : subId.toString());
        }
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return this.subscription == null ? ShellI18nHelper.mqttv5SubDialogAdd() : ShellI18nHelper.mqttv5SubDialogEdit();
    }

    /**
     * 提交订阅
     */
    @FXML
    private void submit() {
        if (this.client == null) {
            return;
        }
        String filter = this.topicFilter.getTextTrim();
        if (StringUtil.isEmpty(filter)) {
            MessageBox.warn(ShellI18nHelper.mqttv5SubNeedFilter(), this.getWindow());
            this.topicFilter.requestFocus();
            return;
        }
        try {
            ShellMqttV5Util.validateTopicFilter(filter);
        } catch (ShellException ex) {
            MessageBox.warn(ex.getMessage(), this.getWindow());
            this.topicFilter.requestFocus();
            return;
        }
        int qosValue = this.qos.getSelectionModel().getSelectedIndex();
        if (qosValue < 0 || qosValue > 2) {
            qosValue = 0;
        }
        int handling = ShellMqttV5Util.RETAIN_HANDLING_SEND;
        String handlingText = this.retainHandling.value();
        if (ShellI18nHelper.mqttv5RetainHandlingSendNew().equals(handlingText)) {
            handling = ShellMqttV5Util.RETAIN_HANDLING_SEND_NEW;
        } else if (ShellI18nHelper.mqttv5RetainHandlingDoNotSend().equals(handlingText)) {
            handling = ShellMqttV5Util.RETAIN_HANDLING_DO_NOT_SEND;
        }
        Integer subId = null;
        String subIdText = this.subscriptionId.getTextTrim();
        if (StringUtil.isNotEmpty(subIdText)) {
            try {
                subId = Integer.parseInt(subIdText);
            } catch (NumberFormatException ignore) {
                subId = null;
            }
            if (subId == null || subId < 1 || subId > 268435455) {
                MessageBox.warn(ShellI18nHelper.mqttv5SubIdInvalid(), this.getWindow());
                this.subscriptionId.requestFocus();
                return;
            }
        }
        String oldFilter = this.subscription == null ? null : this.subscription.getTopicFilter();
        try {
            if (oldFilter != null && !oldFilter.equals(filter)) {
                this.client.unsubscribe(oldFilter);
            }
            ShellMqttV5Subscription target = new ShellMqttV5Subscription();
            target.setTopicFilter(filter);
            target.setQos(qosValue);
            target.setNoLocal(this.noLocal.isSelected());
            target.setRetainAsPublished(this.rap.isSelected());
            target.setRetainHandling(handling);
            target.setSubscriptionIdentifier(subId);
            target.setCreatedAt(this.subscription == null ? System.currentTimeMillis() : this.subscription.getCreatedAt());
            this.client.subscribe(target);
            this.setProp("changed", true);
            MessageBox.okToast(ShellI18nHelper.mqttv5OperationSuccess(), this.getWindow());
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }
}