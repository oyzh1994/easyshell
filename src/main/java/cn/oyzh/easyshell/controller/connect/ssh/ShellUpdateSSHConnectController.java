package cn.oyzh.easyshell.controller.connect.ssh;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.common.system.RuntimeUtil;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellTunnelingConfig;
import cn.oyzh.easyshell.domain.ShellX11Config;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.key.ShellKeyComboBox;
import cn.oyzh.easyshell.fx.login.ShellLoginScriptProviderPane;
import cn.oyzh.easyshell.fx.ssh.ShellSSHAuthTypeComboBox;
import cn.oyzh.easyshell.fx.term.ShellTermBackspaceTypeCombobox;
import cn.oyzh.easyshell.fx.term.ShellTermTypeComboBox;
import cn.oyzh.easyshell.fx.tunneling.ShellTunnelingTableView;
import cn.oyzh.easyshell.login.ShellLoginScriptOptions;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.ssh.ShellSSHUtil;
import cn.oyzh.easyshell.store.ShellTunnelingConfigStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.easyshell.x11.ShellX11Manager;
import cn.oyzh.fx.plus.gui.combobox.CharsetComboBox;
import cn.oyzh.fx.plus.gui.text.field.ChooseFileTextField;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.validator.ValidatorUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.fx.jump.ShellJumpProviderPane;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;
import cn.oyzh.ssh.jsch.JSchAgentDescriptors;

/**
 * ssh连接修改业务
 *
 * @author oyzh
 * @since 2025-03-03
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/ssh/shellUpdateSSHConnect.fxml"
)
/**
 * SSH 编辑连接控制器。
 *
 * @author oyzh
 * @since 2025-06-14
 */
public class ShellUpdateSSHConnectController extends StageController {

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
     * 跳板机配置面板
     */
    @FXML
    private ShellJumpProviderPane jumpPane;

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
     * 证书
     */
    @FXML
    private ChooseFileTextField certificate;

    /**
     * 证书密码
     */
    @FXML
    private PasswordTextField certificatePwd;

    /**
     * ssh代理
     */
    @FXML
    private ReadOnlyTextField sshAgent;

    /**
     * 密钥
     */
    @FXML
    private ShellKeyComboBox key;

    /**
     * tab组件
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * ssh信息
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
     * 字符集
     */
    @FXML
    private CharsetComboBox charset;

    /**
     * 终端类型
     */
    @FXML
    private ShellTermTypeComboBox termType;

    /**
     * 终端退格类型
     */
    @FXML
    private ShellTermBackspaceTypeCombobox backspaceType;

    /**
     * alt修饰
     */
    @FXML
    private FXCheckBox altSendsEscape;

    /**
     * 连接超时时间
     */
    @FXML
    private NumberTextField connectTimeOut;

    /**
     * 心跳间隔
     */
    @FXML
    private NumberTextField heartbeatInterval;

    /**
     * x11转发
     */
    @FXML
    private FXToggleSwitch x11forwarding;

    /**
     * x11面板
     */
    @FXML
    private FXTab x11Tab;

    /**
     * x11地址
     */
    @FXML
    private ClearableTextField x11Host;

    /**
     * x11端口
     */
    @FXML
    private PortTextField x11Port;

    /**
     * x11认证信息
     */
    @FXML
    private ClearableTextField x11Cookie;

    /**
     * x11 cookie加载按钮
     */
    @FXML
    private FXButton x11CookieBth;

    /**
     * 环境
     */
    @FXML
    private FXTextArea env;

    /**
     * 认证方式
     */
    @FXML
    private ShellSSHAuthTypeComboBox authMethod;

    /**
     * 系统类型
     */
    @FXML
    private ShellOsTypeComboBox osType;

//    /**
//     * 开启背景
//     */
//    @FXML
//    private FXToggleSwitch enableBackground;
//
//    /**
//     * 背景面板
//     */
//    @FXML
//    private FXTab backgroundTab;
//
//    /**
//     * 背景图片
//     */
//    @FXML
//    private ChooseFileTextField backgroundImage;

    /**
     * 代理面板
     */
    @FXML
    private FXTab proxyTab;

    /**
     * 隧道配置
     */
    @FXML
    private ShellTunnelingTableView tunnelingTableView;

    /**
     * 启用压缩
     */
    @FXML
    private FXCheckBox enableCompress;

    /**
     * 启用ZModem
     */
    @FXML
    private FXCheckBox enableZModem;

    /**
     * 转发ssh代理
     */
    @FXML
    private FXCheckBox forwardAgent;

    /**
     * 启用OSC工作目录上报
     */
    @FXML
    private FXCheckBox enableOscWorkerDir;

    /**
     * ssh连接储存对象
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * ssh隧道转发储存对象
     */
    private final ShellTunnelingConfigStore tunnelingConfigStore = ShellTunnelingConfigStore.INSTANCE;

    /**
     * 获取连接地址
     *
     * @return 连接地址
     */
    private String getHost() {
        String hostText;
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
        hostText = hostIp + ":" + this.hostPort.getValue();
        return hostText;
    }

    /**
     * 获取x11配置信息
     *
     * @return x11配置信息
     */
    private ShellX11Config getX11Config() {
        ShellX11Config config = this.shellConnect.getX11Config();
        if (config == null) {
            config = new ShellX11Config();
            config.setIid(this.shellConnect.getId());
        }
        config.setHost(this.x11Host.getText());
        config.setPort(this.x11Port.getIntValue());
        config.setCookie(this.x11Cookie.getText());
        return config;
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
            // 创建ssh信息
            ShellConnect shellConnect = new ShellConnect();
            shellConnect.setType("ssh");
            shellConnect.setHost(host);
            shellConnect.setConnectTimeOut(timeout);
            ShellSSHUtil.setHeartbeatInterval(shellConnect, this.heartbeatInterval.getIntValue());
            ShellSSHUtil.setEnableOscWorkerDir(shellConnect, this.enableOscWorkerDir.isSelected());
            shellConnect.setId(this.shellConnect.getId());
            // 认证信息
            shellConnect.setKeyId(this.key.getKeyId());
            shellConnect.setUser(this.userName.getTextTrim());
            shellConnect.setPassword(this.password.getPassword());
            shellConnect.setAuthMethod(this.authMethod.getAuthType());
            shellConnect.setCertificate(this.certificate.getTextTrim());
            shellConnect.setCertificatePwd(this.certificatePwd.getPassword());
            // 跳板机配置
            shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // 客户端转发
            shellConnect.setForwardAgent(this.forwardAgent.isSelected());
            // 代理
            shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
            shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            ShellConnectUtil.testConnect(this.stage, shellConnect, timeout * 1000);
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
        if (this.authMethod.isPasswordAuth() && StringUtil.isBlank(password)) {
            ValidatorUtil.validFail(this.password);
            return;
        }
        String certificate = this.certificate.getTextTrim();
        if (this.authMethod.isCertificateAuth() && StringUtil.isBlank(certificate)) {
            ValidatorUtil.validFail(this.certificate);
            return;
        }
        String keyId = this.key.getKeyId();
        if (this.authMethod.isManagerAuth() && StringUtil.isBlank(keyId)) {
            ValidatorUtil.validFail(this.key);
            return;
        }
        // 检查背景配置
        if (this.x11forwarding.isSelected()) {
            if (!this.x11Host.validate() || !this.x11Port.validate()) {
                this.tabPane.select(this.x11Tab);
                return;
            }
        }
//        // 检查背景配置
//        if (this.enableBackground.isSelected()) {
//            if (!this.backgroundImage.validate()) {
//                this.tabPane.select(this.backgroundTab);
//                return;
//            }
//        }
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
            String environment = this.env.getTextTrim();
            String osType = this.osType.getSelectedItem();
            String charset = this.charset.getCharsetName();
            String termType = this.termType.getSelectedItem();
            boolean forwardAgent = this.forwardAgent.isSelected();
            boolean enableZModem = this.enableZModem.isSelected();
            int connectTimeOut = this.connectTimeOut.getIntValue();
//            String backgroundImage = this.backgroundImage.getText();
            int backspaceType = this.backspaceType.getSelectedIndex();
            boolean enableCompress = this.enableCompress.isSelected();
            String certificatePwd = this.certificatePwd.getPassword();
            boolean altSendsEscape = this.altSendsEscape.isSelected();
//            boolean enableBackground = this.enableBackground.isSelected();

            this.shellConnect.setName(name);
            this.shellConnect.setOsType(osType);
            this.shellConnect.setRemark(remark);
            this.shellConnect.setCharset(charset);
            this.shellConnect.setHost(host.trim());
            this.shellConnect.setTermType(termType);
            this.shellConnect.setEnvironment(environment);
            this.shellConnect.setBackspaceType(backspaceType);
            this.shellConnect.setAltSendsEscape(altSendsEscape);
            this.shellConnect.setConnectTimeOut(connectTimeOut);
            ShellSSHUtil.setHeartbeatInterval(this.shellConnect, this.heartbeatInterval.getIntValue());
            ShellSSHUtil.setEnableOscWorkerDir(this.shellConnect, this.enableOscWorkerDir.isSelected());
            // 客户端转发
            this.shellConnect.setForwardAgent(forwardAgent);
            // 启用ZModem
            this.shellConnect.setEnableZModem(enableZModem);
            // 启用压缩
            this.shellConnect.setEnableCompress(enableCompress);
            // 认证信息
            this.shellConnect.setKeyId(keyId);
            this.shellConnect.setUser(userName);
            this.shellConnect.setPassword(password);
            this.shellConnect.setCertificate(certificate);
            this.shellConnect.setCertificatePwd(certificatePwd);
            this.shellConnect.setAuthMethod(this.authMethod.getAuthType());
            // 跳板机配置
            this.shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // 隧道配置
            this.shellConnect.setTunnelingConfigs(this.tunnelingTableView.getItems());
//            // 背景配置
//            this.shellConnect.setBackgroundImage(backgroundImage);
//            this.shellConnect.setEnableBackground(enableBackground);
            // x11配置
            this.shellConnect.setX11Config(this.getX11Config());
            this.shellConnect.setX11forwarding(this.x11forwarding.isSelected());
            // 代理配置
            this.shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
            this.shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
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
        // 连接ip处理
        this.hostIp.addTextChangeListener((observableValue, s, t1) -> {
            // 内容包含“:”，则直接切割字符为ip端口
            if (t1 != null && t1.contains(":")) {
                try {
                    this.hostIp.setText(t1.split(":")[0]);
                    this.hostPort.setValue(Integer.parseInt(t1.split(":")[1]));
                } catch (Exception ex) {
                    JulLog.error("Exception caught", ex);
                }
            }
        });
        // 认证方式
        this.authMethod.selectedIndexChanged((observable, oldValue, newValue) -> {
            if (this.authMethod.isPasswordAuth()) {
                NodeGroupUtil.display(this.tabPane, "password");
                NodeGroupUtil.disappear(this.tabPane, "sshKey");
                NodeGroupUtil.disappear(this.tabPane, "sshAgent");
                NodeGroupUtil.disappear(this.tabPane, "certificate");
            } else if (this.authMethod.isCertificateAuth()) {
                NodeGroupUtil.display(this.tabPane, "certificate");
                NodeGroupUtil.disappear(this.tabPane, "sshKey");
                NodeGroupUtil.disappear(this.tabPane, "sshAgent");
                NodeGroupUtil.disappear(this.tabPane, "password");
            } else if (this.authMethod.isSSHAgentAuth()) {
                NodeGroupUtil.display(this.tabPane, "sshAgent");
                NodeGroupUtil.disappear(this.tabPane, "sshKey");
                NodeGroupUtil.disappear(this.tabPane, "password");
                NodeGroupUtil.disappear(this.tabPane, "certificate");
            } else {
                NodeGroupUtil.display(this.tabPane, "sshKey");
                NodeGroupUtil.disappear(this.tabPane, "sshAgent");
                NodeGroupUtil.disappear(this.tabPane, "password");
                NodeGroupUtil.disappear(this.tabPane, "certificate");
            }
        });
//        // 背景配置
//        this.enableBackground.selectedChanged((observable, oldValue, newValue) -> {
//            if (newValue) {
//                NodeGroupUtil.enable(this.backgroundTab, "background");
//            } else {
//                NodeGroupUtil.disable(this.backgroundTab, "background");
//            }
//        });
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.shellConnect = this.getProp("shellConnect");
        this.loginScriptPane.setItems(ShellLoginScriptOptions.getScripts(this.shellConnect));
        this.name.setText(this.shellConnect.getName());
        this.hostIp.setText(this.shellConnect.hostIp());
        this.remark.setText(this.shellConnect.getRemark());
        this.osType.selectType(this.shellConnect.getOsType());
        this.env.setText(this.shellConnect.getEnvironment());
        this.hostPort.setValue(this.shellConnect.hostPort());
        this.charset.setValue(this.shellConnect.getCharset());
        this.termType.select(this.shellConnect.getTermType());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        this.heartbeatInterval.setValue(ShellSSHUtil.getHeartbeatInterval(this.shellConnect));
        this.enableOscWorkerDir.setSelected(ShellSSHUtil.isEnableOscWorkerDir(this.shellConnect));
        // 认证处理
        this.userName.setText(this.shellConnect.getUser());
        this.password.setText(this.shellConnect.getPassword());
        if (this.shellConnect.isPasswordAuth()) {
            this.authMethod.selectFirst();
        } else if (this.shellConnect.isCertificateAuth()) {
            this.authMethod.select(1);
            this.certificate.setText(this.shellConnect.getCertificate());
            this.certificatePwd.setText(this.shellConnect.getCertificatePwd());
        } else if (this.shellConnect.isSSHAgentAuth()) {
            this.authMethod.select(2);
        } else if (this.shellConnect.isManagerAuth()) {
            this.authMethod.selectLast();
            // 选中密钥
            this.key.selectById(this.shellConnect.getKeyId());
        }
        // 退格
        this.backspaceType.selectType(this.shellConnect.getBackspaceType());
        // alt修饰
        this.altSendsEscape.setSelected(this.shellConnect.isAltSendsEscape());
        // 客户端转发
        this.forwardAgent.setSelected(this.shellConnect.isForwardAgent());
        // 启用ZModem
        this.enableZModem.setSelected(this.shellConnect.isEnableZModem());
        // 启用压缩
        this.enableCompress.setSelected(this.shellConnect.isEnableCompress());
//        // 背景配置
//        this.backgroundImage.setText(this.shellConnect.getBackgroundImage());
//        this.enableBackground.setSelected(this.shellConnect.isEnableBackground());
        // 跳板机配置
        this.jumpPane.setConnect(this.shellConnect);
        this.jumpPane.setDeleteFromStore(true);
        this.jumpPane.setItems(this.shellConnect.getJumpConfigs());
        // 隧道配置
        this.tunnelingTableView.setItem(this.shellConnect.getTunnelingConfigs());
        // x11配置
        this.x11forwarding.setSelected(this.shellConnect.isX11forwarding());
        ShellX11Config x11Config = this.shellConnect.getX11Config();
        if (x11Config != null) {
            this.x11Host.setValue(x11Config.getHost());
            this.x11Port.setValue(x11Config.getPort());
            this.x11Cookie.setValue(x11Config.getCookie());
        }
        // 代理配置
        this.proxyPane.configure(this.shellConnect);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public void onStageInitialize(StageAdapter stage) {
        super.onStageInitialize(stage);
        this.x11Host.disableProperty().bind(this.x11forwarding.selectedProperty().not());
        this.x11Port.disableProperty().bind(this.x11forwarding.selectedProperty().not());
        this.x11Cookie.disableProperty().bind(this.x11forwarding.selectedProperty().not());
        this.x11CookieBth.disableProperty().bind(this.x11forwarding.selectedProperty().not());
        if (OSUtil.isWindows()) {
            this.sshAgent.setText(JSchAgentDescriptors.PAGEANT_IDENTITY_AGENT);
        } else {
            this.sshAgent.setText(JSchAgentDescriptors.UNIX_IDENTITY_AGENT);
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }

//    /**
//     * 下载或者开启x11服务
//     */
//    @FXML
//    private void downloadX11() {
//        String url = "";
//        if (OSUtil.isWindows()) {
//            url = "https://sourceforge.net/projects/vcxsrv/";
//        } else if (OSUtil.isMacOS()) {
//            url = "https://www.xquartz.org/";
//        } else if (OSUtil.isLinux()) {
//            url = this.getClass().getResource("/doc/enable_x11.txt").toExternalForm();
//        }
//        FXUtil.showDocument(url);
//    }

    /**
     * 加载x11的cookie
     */
    @FXML
    private void loadX11Cookie() {
        if (ShellX11Manager.isBuilt_in(this.getX11Config())) {
            this.x11Cookie.setText(ShellX11Manager.getX11Cookie());
        } else if (OSUtil.isLinux()) {
            String str = RuntimeUtil.execForStr("xauth list");
            if (StringUtil.isNotBlank(str)) {
                String[] arr = str.split("\n")[0].split("\\s+");
                this.x11Cookie.setText(ArrayUtil.last(arr));
            } else {
                this.x11Cookie.clear();
            }
        }
    }

    ///**
    // * 选择证书
    // */
    //@FXML
    // private void chooseCertificate() {
    //    File file = FXChooserHelper.choose(I18nHelper.pleaseSelectFile(), FXChooserHelper.allExtensionFilter());
    //    if (file != null) {
    //        this.certificate.setText(file.getPath());
    //    }
    //}

    // /**
    //  * 选择背景图片
    //  */
    // @FXML
    // private void chooseBackgroundImage() {
    //     File file = FXChooserHelper.choose(I18nHelper.pleaseSelectFile(), new FileExtensionFilter("Types", "*.jpeg", "*.jpg", "*.png", "*.gif"));
    //     if (file != null) {
    //         this.backgroundImage.setText(file.getPath());
    //     }
    // }

    /**
     * 添加隧道
     */
    @FXML
    private void addTunneling() {
        StageAdapter adapter = ShellViewFactory.addTunneling();
        if (adapter == null) {
            return;
        }
        ShellTunnelingConfig tunnelingConfig = adapter.getProp("tunnelingConfig");
        if (tunnelingConfig != null) {
            this.tunnelingTableView.addItem(tunnelingConfig);
        }
    }

    /**
     * 编辑隧道
     */
    @FXML
    private void updateTunneling() {
        ShellTunnelingConfig config = this.tunnelingTableView.getSelectedItem();
        if (config == null) {
            return;
        }
        StageAdapter adapter = ShellViewFactory.updateTunneling(config);
        if (adapter == null) {
            return;
        }
        ShellTunnelingConfig tunnelingConfig = adapter.getProp("tunnelingConfig");
        if (tunnelingConfig != null) {
            this.tunnelingTableView.refresh();
        }
    }

    /**
     * 删除隧道
     */
    @FXML
    private void deleteTunneling() {
        ShellTunnelingConfig config = this.tunnelingTableView.getSelectedItem();
        if (MessageBox.confirm(ShellI18nHelper.confirmDeleteTunneling(config.getName()), this.getWindow())) {
            this.tunnelingTableView.removeSelectedItem();
            this.tunnelingConfigStore.delete(config);
        }
    }
}
