package cn.oyzh.easyshell.controller.connect.mqttv5;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.jump.ShellJumpProviderPane;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Options;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * MQTT v5连接修改业务
 *
 * @author oyzh
 * @since 2026-12-26
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/mqttv5/shellUpdateMqttV5Connect.fxml"
)
/**
 * MqttV5 编辑连接控制器。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellUpdateMqttV5ConnectController extends StageController {

    /**
     * 代理配置面板
     */
    @FXML
    private ShellProxyProviderPane proxyPane;

    /**
     * 跳板机配置面板
     */
    @FXML
    private ShellJumpProviderPane jumpPane;

    /**
     * tab组件
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 代理页签
     */
    @FXML
    private FXTab proxyTab;

    /**
     * 连接信息
     */
    private ShellConnect shellConnect;

    /**
     * 名称
     */
    @FXML
    private ClearableTextField name;

    /**
     * 备注
     */
    @FXML
    private FXTextArea remark;

    /**
     * 连接ip
     */
    @FXML
    private ClearableTextField hostIp;

    /**
     * 连接端口
     */
    @FXML
    private PortTextField hostPort;

    /**
     * 执行超时时间
     */
    @FXML
    private NumberTextField executeTimOut;

    /**
     * 连接超时时间
     */
    @FXML
    private NumberTextField connectTimeOut;

    /**
     * 系统类型
     */
    @FXML
    private ShellOsTypeComboBox osType;

    /**
     * 只读模式
     */
    @FXML
    private FXCheckBox readonlyMode;

    /**
     * 启用SSL
     */
    @FXML
    private FXCheckBox enableSSL;

    /**
     * 用户名
     */
    @FXML
    private ClearableTextField userName;

    /**
     * 密码
     */
    @FXML
    private PasswordTextField password;

    /**
     * 客户端ID
     */
    @FXML
    private ClearableTextField clientId;

    /**
     * Clean Start
     */
    @FXML
    private FXCheckBox cleanStart;

    /**
     * 会话过期时间
     */
    @FXML
    private NumberTextField sessionExpiry;

    /**
     * Keep Alive
     */
    @FXML
    private NumberTextField keepAlive;

    /**
     * 自动重连
     */
    @FXML
    private FXCheckBox autoReconnect;

    /**
     * 启用遗嘱消息
     */
    @FXML
    private FXCheckBox willEnabled;

    /**
     * 遗嘱主题
     */
    @FXML
    private ClearableTextField willTopic;

    /**
     * 遗嘱负载
     */
    @FXML
    private FXTextArea willPayload;

    /**
     * 遗嘱QoS
     */
    @FXML
    private FXComboBox<Integer> willQos;

    /**
     * 遗嘱保留
     */
    @FXML
    private FXCheckBox willRetain;

    /**
     * 遗嘱延迟
     */
    @FXML
    private NumberTextField willDelay;

    /**
     * 连接储存对象
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * 获取连接地址
     *
     * @return 连接地址
     */
    private String getHost() {
        String hostIp = this.hostIp.getTextTrim();
        this.tabPane.select(0);
        if (!this.hostPort.validate()) {
            this.tabPane.select(0);
            return null;
        }
        if (!this.hostIp.validate()) {
            this.tabPane.select(0);
            return null;
        }
        return hostIp + ":" + this.hostPort.getValue();
    }

    /**
     * 应用MQTT v5扩展选项
     *
     * @param connect 连接
     */
    private void applyOptions(ShellConnect connect) {
        ShellMqttV5Options.setClientId(connect, this.clientId.getTextTrim());
        ShellMqttV5Options.setCleanStart(connect, this.cleanStart.isSelected());
        ShellMqttV5Options.setSessionExpiry(connect, this.sessionExpiry.getIntValue());
        ShellMqttV5Options.setKeepAlive(connect, this.keepAlive.getIntValue());
        ShellMqttV5Options.setAutoReconnect(connect, this.autoReconnect.isSelected());
        ShellMqttV5Options.setWillEnabled(connect, this.willEnabled.isSelected());
        ShellMqttV5Options.setWillTopic(connect, this.willTopic.getTextTrim());
        ShellMqttV5Options.setWillPayload(connect, this.willPayload.text());
        Integer willQosValue = this.willQos.value();
        ShellMqttV5Options.setWillQos(connect, willQosValue == null ? 0 : willQosValue);
        ShellMqttV5Options.setWillRetain(connect, this.willRetain.isSelected());
        ShellMqttV5Options.setWillDelay(connect, this.willDelay.getIntValue());
    }

    /**
     * 测试连接
     */
    @FXML
    private void testConnect() {
        String host = this.getHost();
        if (StringUtil.isBlank(host) || StringUtil.isBlank(host.split(":")[0])) {
            return;
        }
        if (!ShellProtocolDriverGuard.verifyBeforeConnect(ShellPrototype.MQTTV5, this.getWindow())) {
            return;
        }
        int timeout = this.connectTimeOut.getIntValue();
        ShellConnect testConnect = new ShellConnect();
        testConnect.setId(this.shellConnect.getId());
        testConnect.setType(ShellPrototype.MQTTV5);
        testConnect.setHost(host);
        testConnect.setConnectTimeOut(timeout);
        testConnect.setUser(this.userName.getTextTrim());
        testConnect.setPassword(this.password.getPassword());
        testConnect.setSSLMode(this.enableSSL.isSelected());
        this.applyOptions(testConnect);
        testConnect.setJumpConfigs(this.jumpPane.getItems());
        testConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
        testConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
        ShellConnectUtil.testConnect(this.stage, testConnect, timeout * 1000);
    }

    /**
     * 修改信息
     */
    @FXML
    private void update() {
        String host = this.getHost();
        if (host == null) {
            return;
        }
        if (this.willEnabled.isSelected() && StringUtil.isBlank(this.willTopic.getTextTrim())) {
            MessageBox.warn(ShellI18nHelper.mqttv5WillTopicRequired(), this.getWindow());
            return;
        }
        if (!this.proxyPane.validate()) {
            this.tabPane.select(this.proxyTab);
            return;
        }
        if (StringUtil.isBlank(this.name.getTextTrim())) {
            this.name.setText(host.replace(":", "_"));
        }
        try {
            this.shellConnect.setName(this.name.getTextTrim());
            this.shellConnect.setOsType(this.osType.getSelectedItem());
            this.shellConnect.setRemark(this.remark.getTextTrim());
            this.shellConnect.setHost(host.trim());
            this.shellConnect.setExecuteTimeOut(this.executeTimOut.getIntValue());
            this.shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
            this.shellConnect.setReadonly(this.readonlyMode.isSelected());
            this.shellConnect.setSSLMode(this.enableSSL.isSelected());
            this.shellConnect.setUser(this.userName.getTextTrim());
            this.shellConnect.setPassword(this.password.getPassword());
            this.applyOptions(this.shellConnect);
            this.shellConnect.setJumpConfigs(this.jumpPane.getItems());
            this.shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
            this.shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            if (this.connectStore.replace(this.shellConnect)) {
                ShellEventUtil.connectUpdated(this.shellConnect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 刷新遗嘱字段启用状态
     */
    private void flushWillFields() {
        boolean enabled = this.willEnabled.isSelected();
        this.willTopic.setDisable(!enabled);
        this.willPayload.setDisable(!enabled);
        this.willQos.setDisable(!enabled);
        this.willRetain.setDisable(!enabled);
        this.willDelay.setDisable(!enabled);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.hostIp.addTextChangeListener((observableValue, s, t1) -> {
            if (t1 != null && t1.contains(":")) {
                try {
                    this.hostIp.setText(t1.split(":")[0]);
                    this.hostPort.setValue(Integer.parseInt(t1.split(":")[1]));
                } catch (Exception ex) {
                    JulLog.error("Exception caught", ex);
                }
            }
        });
        this.willQos.addItems(new Integer[]{0, 1, 2});
        this.willQos.value(0);
        this.willEnabled.selectedChanged((observable, oldValue, newValue) -> this.flushWillFields());
        this.flushWillFields();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.shellConnect = this.getProp("shellConnect");
        this.name.setText(this.shellConnect.getName());
        this.hostIp.setText(this.shellConnect.hostIp());
        this.remark.setText(this.shellConnect.getRemark());
        this.osType.select(this.shellConnect.getOsType());
        this.hostPort.setValue(this.shellConnect.hostPort());
        this.readonlyMode.setSelected(this.shellConnect.isReadonly());
        this.enableSSL.setSelected(this.shellConnect.isSSLMode());
        this.executeTimOut.setValue(this.shellConnect.getExecuteTimeOut());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        this.userName.setText(this.shellConnect.getUser());
        this.password.setText(this.shellConnect.getPassword());
        this.clientId.setText(ShellMqttV5Options.getClientId(this.shellConnect));
        this.cleanStart.setSelected(ShellMqttV5Options.isCleanStart(this.shellConnect));
        this.sessionExpiry.setValue(ShellMqttV5Options.getSessionExpiry(this.shellConnect));
        this.keepAlive.setValue(ShellMqttV5Options.getKeepAlive(this.shellConnect));
        this.autoReconnect.setSelected(ShellMqttV5Options.isAutoReconnect(this.shellConnect));
        this.willEnabled.setSelected(ShellMqttV5Options.isWillEnabled(this.shellConnect));
        this.willTopic.setText(ShellMqttV5Options.getWillTopic(this.shellConnect));
        this.willPayload.setText(ShellMqttV5Options.getWillPayload(this.shellConnect));
        this.willQos.value(ShellMqttV5Options.getWillQos(this.shellConnect));
        this.willRetain.setSelected(ShellMqttV5Options.isWillRetain(this.shellConnect));
        this.willDelay.setValue(ShellMqttV5Options.getWillDelay(this.shellConnect));
        this.flushWillFields();
        this.proxyPane.configure(this.shellConnect);
        this.jumpPane.setConnect(this.shellConnect);
        this.jumpPane.setDeleteFromStore(true);
        this.jumpPane.setItems(this.shellConnect.getJumpConfigs());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }
}