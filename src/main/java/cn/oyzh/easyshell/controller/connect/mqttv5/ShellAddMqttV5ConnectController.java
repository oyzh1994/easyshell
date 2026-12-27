package cn.oyzh.easyshell.controller.connect.mqttv5;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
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
 * MQTT v5连接新增业务
 *
 * @author oyzh
 * @since 2026-12-26
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/mqttv5/shellAddMqttV5Connect.fxml"
)
/**
 * MqttV5 新增连接控制器。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellAddMqttV5ConnectController extends StageController {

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
     * 分组
     */
    private ShellGroup group;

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
     * @param shellConnect 连接
     */
    private void applyOptions(ShellConnect shellConnect) {
        ShellMqttV5Options.setClientId(shellConnect, this.clientId.getTextTrim());
        ShellMqttV5Options.setCleanStart(shellConnect, this.cleanStart.isSelected());
        ShellMqttV5Options.setSessionExpiry(shellConnect, this.sessionExpiry.getIntValue());
        ShellMqttV5Options.setKeepAlive(shellConnect, this.keepAlive.getIntValue());
        ShellMqttV5Options.setAutoReconnect(shellConnect, this.autoReconnect.isSelected());
        ShellMqttV5Options.setWillEnabled(shellConnect, this.willEnabled.isSelected());
        ShellMqttV5Options.setWillTopic(shellConnect, this.willTopic.getTextTrim());
        ShellMqttV5Options.setWillPayload(shellConnect, this.willPayload.text());
        Integer willQosValue = this.willQos.value();
        ShellMqttV5Options.setWillQos(shellConnect, willQosValue == null ? 0 : willQosValue);
        ShellMqttV5Options.setWillRetain(shellConnect, this.willRetain.isSelected());
        ShellMqttV5Options.setWillDelay(shellConnect, this.willDelay.getIntValue());
    }

    /**
     * 创建测试连接
     *
     * @param host 连接地址
     * @return 连接
     */
    private ShellConnect createTestConnect(String host) {
        ShellConnect shellConnect = new ShellConnect();
        shellConnect.setType(ShellPrototype.MQTTV5);
        shellConnect.setHost(host);
        shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
        shellConnect.setUser(this.userName.getTextTrim());
        shellConnect.setPassword(this.password.getPassword());
        shellConnect.setSSLMode(this.enableSSL.isSelected());
        this.applyOptions(shellConnect);
        shellConnect.setJumpConfigs(this.jumpPane.getItems());
        shellConnect.setProxyConfig(this.proxyPane.getConfig(null));
        shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
        return shellConnect;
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
        ShellConnect shellConnect = this.createTestConnect(host);
        ShellConnectUtil.testConnect(this.stage, shellConnect, timeout * 1000);
    }

    /**
     * 添加信息
     */
    @FXML
    private void add() {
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
            ShellConnect shellConnect = new ShellConnect();
            shellConnect.setName(this.name.getTextTrim());
            shellConnect.setOsType(this.osType.getSelectedItem());
            shellConnect.setRemark(this.remark.getTextTrim());
            shellConnect.setHost(host.trim());
            shellConnect.setExecuteTimeOut(this.executeTimOut.getIntValue());
            shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
            shellConnect.setReadonly(this.readonlyMode.isSelected());
            shellConnect.setSSLMode(this.enableSSL.isSelected());
            shellConnect.setUser(this.userName.getTextTrim());
            shellConnect.setPassword(this.password.getPassword());
            this.applyOptions(shellConnect);
            shellConnect.setJumpConfigs(this.jumpPane.getItems());
            shellConnect.setProxyConfig(this.proxyPane.getConfig(null));
            shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            shellConnect.setType(ShellPrototype.MQTTV5);
            shellConnect.setGroupId(this.group == null ? null : this.group.getGid());
            if (this.connectStore.insert(shellConnect)) {
                ShellEventUtil.connectAdded(shellConnect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.setProp("connect", shellConnect);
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
        this.group = this.getProp("group");
        this.osType.selectType(ShellPrototype.MQTTV5);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectAddTitle();
    }
}