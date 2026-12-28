package cn.oyzh.easyshell.controller.connect.etcd;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.etcd.ShellEtcdProtocolVersion;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.jump.ShellJumpProviderPane;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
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
 * etcd连接新增业务
 *
 * @author oyzh
 * @since 2026-12-24
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/etcd/shellAddEtcdConnect.fxml"
)
public class ShellAddEtcdConnectController extends StageController {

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
     * 协议版本
     */
    @FXML
    private FXComboBox<ShellEtcdProtocolVersion> protocolVersion;

    /**
     * 代理面板
     */
    @FXML
    private FXTab proxyTab;

    /**
     * 分组
     */
    private ShellGroup group;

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
     * 认证面板
     */
    @FXML
    private FXTab authTab;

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

    // 已由 v3 gRPC / v2 HTTP API 直连取代：不再需要 HTTP/JSON 网关前缀
    // /**
    //  * 网关前缀
    //  */
    // @FXML
    // private ClearableTextField apiPrefix;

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
     * 创建测试连接
     *
     * @param host 连接地址
     * @return 连接
     */
    private ShellConnect createTestConnect(String host) {
        ShellConnect shellConnect = new ShellConnect();
        this.selectedVersion().storeTo(shellConnect);
        shellConnect.setHost(host);
        shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
        shellConnect.setUser(this.userName.getTextTrim());
        shellConnect.setPassword(this.password.getPassword());
        shellConnect.setSSLMode(this.enableSSL.isSelected());
        // ShellEtcdOptions.setApiPrefix(shellConnect, this.apiPrefix.getTextTrim());
        // 跳板机配置
        shellConnect.setJumpConfigs(this.jumpPane.getItems());
        // 代理配置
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
        // 外置驱动门控：v3 需驱动，v2 使用内置 HTTP 客户端无需驱动
        ShellEtcdProtocolVersion version = this.selectedVersion();
        if (!version.isV2() && !ShellProtocolDriverGuard.verifyBeforeConnect(version.getProtocol(), this.getWindow())) {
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
            ShellConnect shellConnect = new ShellConnect();
            shellConnect.setName(this.name.getTextTrim());
            shellConnect.setOsType(this.osType.getSelectedItem());
            shellConnect.setRemark(this.remark.getTextTrim());
            shellConnect.setHost(host.trim());
            // 超时设置
            shellConnect.setExecuteTimeOut(this.executeTimOut.getIntValue());
            shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
            // 只读模式
            shellConnect.setReadonly(this.readonlyMode.isSelected());
            // SSL
            shellConnect.setSSLMode(this.enableSSL.isSelected());
            // 认证
            shellConnect.setUser(this.userName.getTextTrim());
            shellConnect.setPassword(this.password.getPassword());
            // 扩展项
            // ShellEtcdOptions.setApiPrefix(shellConnect, this.apiPrefix.getTextTrim());
            // 跳板机配置
            shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // 代理配置
            shellConnect.setProxyConfig(this.proxyPane.getConfig(null));
            shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            // 分组及类型
            this.selectedVersion().storeTo(shellConnect);
            shellConnect.setGroupId(this.group == null ? null : this.group.getGid());
            // 保存数据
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

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 连接地址处理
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
        if (this.protocolVersion != null) {
            for (ShellEtcdProtocolVersion version : ShellEtcdProtocolVersion.values()) {
                this.protocolVersion.addItem(version);
            }
            this.protocolVersion.value(ShellEtcdProtocolVersion.V3);
        }
    }

    /**
     * 获取当前选择的协议版本
     *
     * @return 协议版本
     */
    private ShellEtcdProtocolVersion selectedVersion() {
        ShellEtcdProtocolVersion version = this.protocolVersion == null ? null : this.protocolVersion.value();
        return version == null ? ShellEtcdProtocolVersion.V3 : version;
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.group = this.getProp("group");
        this.osType.selectType(ShellPrototype.ETCD);
        if (this.protocolVersion != null) {
            this.protocolVersion.value(ShellEtcdProtocolVersion.V3);
        }
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectAddTitle();
    }
}