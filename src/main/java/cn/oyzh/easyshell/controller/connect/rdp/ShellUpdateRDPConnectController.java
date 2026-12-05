package cn.oyzh.easyshell.controller.connect.rdp;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.proxy.ShellProxyAuthTypeComboBox;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProtocolComboBox;
import cn.oyzh.easyshell.fx.rdp.ShellRdpColorComboBox;
import cn.oyzh.easyshell.fx.rdp.ShellRdpMethodComboBox;
import cn.oyzh.easyshell.rdp.ShellRDPUtil;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.gui.text.field.NumberTextField;
import cn.oyzh.fx.gui.text.field.PasswordTextField;
import cn.oyzh.fx.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * rdp连接修改业务
 *
 * @author oyzh
 * @since 2025-04-24
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/rdp/shellUpdateRDPConnect.fxml"
)
public class ShellUpdateRDPConnectController extends StageController {

    /**
     * 用户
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
     * 系统类型
     */
    @FXML
    private ShellOsTypeComboBox osType;

    /**
     * 分辨率
     */
    @FXML
    private ClearableTextField resolution;

    /**
     * 域
     */
    @FXML
    private ClearableTextField domain;

    /**
     * 颜色
     */
    @FXML
    private ShellRdpColorComboBox color;

    /**
     * 方式
     */
    @FXML
    private ShellRdpMethodComboBox method;

    /**
     * ssl模式
     */
    @FXML
    private FXCheckBox sslMode;

    /**
     * 远程音频
     */
    @FXML
    private FXCheckBox remoteAudio;

    /**
     * 剪贴板同步
     */
    @FXML
    private FXCheckBox redirectClipboard;

    /**
     * 启用壁纸
     */
    @FXML
    private FXCheckBox enableWallpaper;

    /**
     * 代理面板
     */
    @FXML
    private FXTab proxyTab;

    /**
     * 开启代理
     */
    @FXML
    private FXToggleSwitch enableProxy;

    /**
     * 代理协议
     */
    @FXML
    private ShellProxyProtocolComboBox proxyProtocol;

    /**
     * 代理地址
     */
    @FXML
    private ClearableTextField proxyHost;

    /**
     * 代理端口
     */
    @FXML
    private NumberTextField proxyPort;

    /**
     * 代理认证方式
     */
    @FXML
    private ShellProxyAuthTypeComboBox proxyAuthType;

    /**
     * 代理认证信息
     */
    @FXML
    private FXHBox proxyAuthInfoBox;

    /**
     * 代理用户
     */
    @FXML
    private ClearableTextField proxyUser;

    /**
     * 代理密码
     */
    @FXML
    private PasswordTextField proxyPassword;

    /**
     * ssh连接储存对象
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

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
     * 获取Proxy配置
     *
     * @return 获取到的Proxy配置
     */
    private ShellProxyConfig getProxyConfig() {
        ShellProxyConfig config = new ShellProxyConfig();
        config.setHost(this.proxyHost.getTextTrim());
        config.setPort(this.proxyPort.getIntValue());
        config.setUser(this.proxyAuthType.isPasswordAuth() ? this.proxyUser.getTextTrim() : null);
        config.setPassword(this.proxyAuthType.isPasswordAuth() ? this.proxyPassword.getPassword() : null);
        config.setAuthType(this.proxyAuthType.getAuthType());
        config.setProtocol(this.proxyProtocol.getSelectedItem());
        return config;
    }

    /**
     * 校验Proxy
     *
     * @return 是否满足条件
     */
    private boolean validateProxy() {
        if (!this.enableProxy.isSelected()) {
            return true;
        }
        if (!this.proxyHost.validate() || !this.proxyPort.validate()) {
            this.tabPane.select(this.proxyTab);
            return false;
        }
        if (this.proxyAuthType.isPasswordAuth() && (!this.proxyUser.validate() || !this.proxyPassword.validate())) {
            this.tabPane.select(this.proxyTab);
            return false;
        }
        return true;
    }

    /**
     * 测试连接
     */
    @FXML
    private void testConnect() {
        if (!this.validateProxy()) {
            return;
        }
        // 检查连接地址
        String host = this.getHost();
        if (StringUtil.isBlank(host) || StringUtil.isBlank(host.split(":")[0])) {
            //            MessageBox.warn(I18nHelper.contentCanNotEmpty());
        } else {
            // 创建ssh信息
            ShellConnect shellConnect = new ShellConnect();
            shellConnect.setType("rdp");
            shellConnect.setHost(host);
            //            shellConnect.setConnectTimeOut(3);
            // 认证信息
            shellConnect.setUser(this.userName.getTextTrim());
            shellConnect.setDomain(this.domain.getTextTrim());
            shellConnect.setSSLMode(this.sslMode.isSelected());
            shellConnect.setPassword(this.password.getPassword());
            // 扩展信息
            int color = this.color.getColor();
            int method = this.method.getMethod();
            boolean remoteAudio = this.remoteAudio.isSelected();
            boolean redirectClipboard = this.redirectClipboard.isSelected();
            boolean enableWallpaper = this.enableWallpaper.isSelected();
            shellConnect.putExtra("color", color);
            shellConnect.putExtra("method", method);
            shellConnect.putExtra("remoteAudio", remoteAudio);
            shellConnect.putExtra("redirectClipboard", redirectClipboard);
            shellConnect.putExtra(ShellRDPUtil.EXTRA_ENABLE_WALLPAPER, enableWallpaper);
            shellConnect.setProxyConfig(this.getProxyConfig());
            shellConnect.setEnableProxy(this.enableProxy.isSelected());
            ShellConnectUtil.testConnect(this.stage, shellConnect, 3000);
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
        if (!this.validateProxy()) {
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
            String userName = this.userName.getTextTrim();
            String password = this.password.getPassword();
            String domain = this.domain.getTextTrim();
            int color = this.color.getColor();
            int method = this.method.getMethod();
            boolean sslMode = this.sslMode.isSelected();
            String resolution = this.resolution.getTextTrim();
            boolean remoteAudio = this.remoteAudio.isSelected();
            boolean redirectClipboard = this.redirectClipboard.isSelected();
            boolean enableWallpaper = this.enableWallpaper.isSelected();

            this.shellConnect.setName(name);
            this.shellConnect.setDomain(domain);
            this.shellConnect.setOsType(osType);
            this.shellConnect.setRemark(remark);
            this.shellConnect.setSSLMode(sslMode);
            this.shellConnect.setHost(host.trim());
            this.shellConnect.putExtra("color", color);
            this.shellConnect.putExtra("method", method);
            this.shellConnect.putExtra("resolution", resolution);
            this.shellConnect.putExtra("remoteAudio", remoteAudio);
            this.shellConnect.putExtra("redirectClipboard", redirectClipboard);
            this.shellConnect.putExtra(ShellRDPUtil.EXTRA_ENABLE_WALLPAPER, enableWallpaper);
            // 认证信息
            this.shellConnect.setUser(userName);
            this.shellConnect.setPassword(password.trim());
            this.shellConnect.setProxyConfig(this.getProxyConfig());
            this.shellConnect.setEnableProxy(this.enableProxy.isSelected());
            // 保存数据
            if (this.connectStore.replace(this.shellConnect)) {
                ShellEventUtil.connectUpdated(this.shellConnect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            ex.printStackTrace();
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
                    ex.printStackTrace();
                }
            }
        });
        this.enableProxy.selectedChanged((observable, oldValue, newValue) -> {
            if (newValue) {
                NodeGroupUtil.enable(this.proxyTab, "proxy");
                if (this.proxyAuthType.isPasswordAuth()) {
                    this.proxyAuthInfoBox.enable();
                } else {
                    this.proxyAuthInfoBox.disable();
                }
            } else {
                NodeGroupUtil.disable(this.proxyTab, "proxy");
            }
        });
        this.proxyAuthType.selectedIndexChanged((observable, oldValue, newValue) -> {
            if (this.proxyAuthInfoBox == null) {
                return;
            }
            if (this.proxyAuthType.isPasswordAuth() && this.enableProxy.isSelected()) {
                this.proxyAuthInfoBox.enable();
            } else {
                this.proxyAuthInfoBox.disable();
            }
        });
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.shellConnect = this.getProp("shellConnect");
        this.name.setText(this.shellConnect.getName());
        this.hostIp.setText(this.shellConnect.hostIp());
        this.remark.setText(this.shellConnect.getRemark());
        this.osType.selectType(this.shellConnect.getOsType());
        this.hostPort.setValue(this.shellConnect.hostPort());
        // 认证处理
        this.domain.setValue(this.shellConnect.getDomain());
        this.userName.setValue(this.shellConnect.getUser());
        this.password.setText(this.shellConnect.getPassword());
        this.sslMode.setSelected(this.shellConnect.isSSLMode());
        // 扩展信息
        if (this.shellConnect.containsExtra("resolution")) {
            this.resolution.setValue(this.shellConnect.getExtra("resolution"));
        }
        if (this.shellConnect.containsExtra("color")) {
            this.color.selectColor(this.shellConnect.getExtra("color"));
        }
        if (this.shellConnect.containsExtra("method")) {
            this.method.selectMethod(this.shellConnect.getExtra("method"));
        }
        if (this.shellConnect.containsExtra("remoteAudio")) {
            this.remoteAudio.setSelected(this.shellConnect.getExtra("remoteAudio"));
        }
        if (this.shellConnect.containsExtra("redirectClipboard")) {
            this.redirectClipboard.setSelected(this.shellConnect.getExtra("redirectClipboard"));
        }
        this.enableWallpaper.setSelected(ShellRDPUtil.isWallpaperEnabled(this.shellConnect));
        this.enableProxy.setSelected(this.shellConnect.isEnableProxy());
        ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
        if (proxyConfig != null) {
            this.proxyHost.setValue(proxyConfig.getHost());
            this.proxyPort.setValue(proxyConfig.getPort());
            this.proxyProtocol.select(proxyConfig.getProtocol());
            this.proxyAuthType.select(proxyConfig.isPasswordAuth() ? 1 : 0);
            this.proxyUser.setValue(proxyConfig.getUser());
            this.proxyPassword.setValue(proxyConfig.getPassword());
        }
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }
}
