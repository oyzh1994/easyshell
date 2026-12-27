package cn.oyzh.easyshell.controller.connect.ipmi;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.login.ShellLoginScriptProviderPane;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.login.ShellLoginScriptOptions;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.fx.plus.gui.combobox.CharsetComboBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * IPMI连接修改业务
 *
 * @author oyzh
 * @since 2026-12-17
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/ipmi/shellUpdateIpmiConnect.fxml"
)
/**
 * Ipmi 编辑连接控制器。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellUpdateIpmiConnectController extends StageController {

    /**
     * 登录脚本面板
     */
    @FXML
    private ShellLoginScriptProviderPane loginScriptPane;

    /**
     * 代理配置面板
     */
    @FXML
    private ShellProxyProviderPane proxyPane;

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
     * tab组件
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * IPMI信息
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
     * 局域网发现按钮
     */
    @FXML
    private FXButton discoverButton;

    /**
     * 连接主机
     */
    @FXML
    private ClearableTextField hostIp;

    /**
     * 连接端口
     */
    @FXML
    private PortTextField hostPort;

    /**
     * 字符集
     */
    @FXML
    private CharsetComboBox charset;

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
     * 加密套件
     */
    @FXML
    private FXComboBox<Integer> cipherSuiteCombo;

    /**
     * 特权级别
     */
    @FXML
    private FXComboBox<String> privilegeCombo;

    /**
     * 消息超时（毫秒）
     */
    @FXML
    private NumberTextField messageTimeout;

    /**
     * 重试次数
     */
    @FXML
    private NumberTextField retries;

    /**
     * 代理面板
     */
    @FXML
    private FXTab proxyTab;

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
        this.tabPane.select(0);
        if (!this.hostPort.validate()) {
            this.tabPane.select(0);
            return null;
        }
        if (!this.hostIp.validate()) {
            this.tabPane.select(0);
            return null;
        }
        return formatHost(this.hostIp.getTextTrim(), this.hostPort.getIntValue());
    }

    /**
     * 格式化连接地址（host:port，IPv6 使用方括号包裹）
     *
     * @param host 主机
     * @param port 端口
     * @return 连接地址
     */
    private static String formatHost(String host, int port) {
        if (host.indexOf(':') >= 0 && !host.startsWith("[")) {
            return "[" + host + "]:" + port;
        }
        return host + ":" + port;
    }

    /**
     * 局域网发现 IPMI 设备，选中后回填主机地址与端口
     */
    @FXML
    private void discover() {
        ShellIpmiDiscoveryController.open(this.getWindow(), (host, port) -> {
            this.hostIp.setText(host);
            this.hostPort.setValue(port);
        });
    }

    /**
     * 测试连接
     */
    @FXML
    private void testConnect() {
        // 检查连接地址
        String host = this.getHost();
        if (StringUtil.isBlank(host) || StringUtil.isBlank(host.split(":")[0])) {
//            MessageBox.warn(I18nHelper.contentCanNotEmpty());
        } else {
            int timeout = this.connectTimeOut.getIntValue();
            // 创建IPMI信息
            ShellConnect shellConnect = new ShellConnect();
            shellConnect.setType(ShellPrototype.IPMI);
            shellConnect.setHost(host);
            shellConnect.setConnectTimeOut(timeout);
            shellConnect.setId(this.shellConnect.getId());
            // 认证信息
            shellConnect.setUser(this.userName.getTextTrim());
            shellConnect.setPassword(this.password.getPassword());
            // 代理
            shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
            shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            // 高级选项（加密套件、特权级别、消息超时、重试次数）存入 extras
            ShellIpmiConnectSupport.applyOptions(shellConnect, this.cipherSuiteCombo, this.privilegeCombo,
                    this.messageTimeout, this.retries);
            // 取代说明：原调用通用 ShellConnectUtil.testConnect，失败统一弹异常对话框；现由 IPMI 连接支持按诊断类别提示
            // ShellConnectUtil.testConnect(this.stage, shellConnect, timeout * 1000);
            ShellIpmiConnectSupport.testConnect(this.stage, shellConnect, timeout * 1000);
        }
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
        String userName = this.userName.getTextTrim();
        if (!this.userName.validate()) {
            return;
        }
        String password = this.password.getPassword();
        // 检查代理配置
        if (!this.proxyPane.validate()) {
            this.tabPane.select(this.proxyTab);
            return;
        }
        // 名称未填，则直接以host为名称
        if (StringUtil.isBlank(this.name.getTextTrim())) {
            this.name.setText(host.replace(":", "_"));
        }
        try {
            String name = this.name.getTextTrim();
            String remark = this.remark.getTextTrim();
            String osType = this.osType.getSelectedItem();
            String charset = this.charset.getCharsetName();
            int connectTimeOut = this.connectTimeOut.getIntValue();

            this.shellConnect.setName(name);
            this.shellConnect.setOsType(osType);
            this.shellConnect.setRemark(remark);
            this.shellConnect.setCharset(charset);
            this.shellConnect.setHost(host.trim());
            this.shellConnect.setConnectTimeOut(connectTimeOut);
            // 认证信息
            this.shellConnect.setUser(userName.trim());
            this.shellConnect.setPassword(password.trim());
            // 代理配置
            this.shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
            this.shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            // 高级选项（加密套件、特权级别、消息超时、重试次数）存入 extras
            ShellIpmiConnectSupport.applyOptions(this.shellConnect, this.cipherSuiteCombo, this.privilegeCombo,
                    this.messageTimeout, this.retries);
            // 登录脚本
            ShellLoginScriptOptions.setScripts(this.shellConnect, this.loginScriptPane.getItems());
            // 保存数据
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

    @Override
    protected void bindListeners() {
        super.bindListeners();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.shellConnect = this.getProp("shellConnect");
        this.loginScriptPane.setItems(ShellLoginScriptOptions.getScripts(this.shellConnect));
        this.name.setText(this.shellConnect.getName());
        this.hostIp.setText(this.shellConnect.hostIp());
        int hostPort = this.shellConnect.hostPort();
        this.hostPort.setValue(hostPort > 0 ? hostPort : 623);
        this.remark.setText(this.shellConnect.getRemark());
        this.osType.selectType(this.shellConnect.getOsType());
        this.charset.setValue(this.shellConnect.getCharset());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        // 认证处理
        this.userName.setText(this.shellConnect.getUser());
        this.password.setText(this.shellConnect.getPassword());
        // 代理配置
        this.proxyPane.configure(this.shellConnect);
        // 高级选项回填
        ShellIpmiConnectSupport.initOptions(this.cipherSuiteCombo, this.privilegeCombo);
        ShellIpmiConnectSupport.loadOptions(this.shellConnect, this.cipherSuiteCombo, this.privilegeCombo,
                this.messageTimeout, this.retries);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }
}
