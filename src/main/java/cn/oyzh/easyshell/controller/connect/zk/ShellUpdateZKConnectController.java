package cn.oyzh.easyshell.controller.connect.zk;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.zk.ShellZKSASLConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.zk.ShellZKAuthMethodComboBox;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.easyshell.zk.ShellZKSASLUtil;
import cn.oyzh.easyshell.fx.jump.ShellJumpProviderPane;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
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
 * zk连接修改业务
 *
 * @author oyzh
 * @since 2025-04-24
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/zk/shellUpdateZKConnect.fxml"
)
/**
 * ZK 编辑连接控制器。
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellUpdateZKConnectController extends StageController {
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
     * 代理面板
     */
    @FXML
    private FXTab proxyTab;

    /**
     * 只读模式
     */
    @FXML
    private FXCheckBox readonlyMode;

    /**
     * 认证方式
     */
    @FXML
    private ShellZKAuthMethodComboBox authMethod;

    /**
     * 认证用户
     */
    @FXML
    private ClearableTextField authUser;

    /**
     * 认证密码
     */
    @FXML
    private PasswordTextField authPassword;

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
     * 获取认证用户
     *
     * @return 认证用户
     */
    private String getAuthUser() {
        return this.authUser.getTextTrim();
    }

    /**
     * 获取认证密码
     *
     * @return 认证密码
     */
    private String getAuthPassword() {
        return this.authPassword.getPassword();
    }

    /**
     * 校验认证配置
     *
     * @return 结果
     */
    private boolean validateAuth() {
        String user = this.getAuthUser();
        String password = this.getAuthPassword();
        if (this.authMethod.isSaslAuth() || StringUtil.isNotBlank(user) || StringUtil.isNotBlank(password)) {
            if (StringUtil.isBlank(user)) {
                MessageBox.tipMsg(I18nHelper.userNameCanNotEmpty(), this.authUser);
                return false;
            }
            if (StringUtil.isBlank(password)) {
                MessageBox.tipMsg(I18nHelper.passwordCanNotEmpty(), this.authPassword);
                return false;
            }
        }
        return true;
    }

    /**
     * 填充认证配置
     *
     * @param connect 连接
     */
    private void applyAuth(ShellConnect connect) {
        connect.setZkAuthMethod(this.authMethod.getAuthMethod());
        connect.setUser(this.getAuthUser());
        connect.setPassword(this.getAuthPassword());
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
            if (!this.validateAuth()) {
                return;
            }
            int timeout = this.connectTimeOut.getIntValue();
            // 创建ssh信息
            ShellConnect shellConnect = new ShellConnect();
            shellConnect.setType("Zookeeper");
            shellConnect.setHost(host);
            shellConnect.setConnectTimeOut(timeout);
            shellConnect.setId(this.shellConnect.getId());
            // 跳板机配置
            shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // 认证配置
            this.applyAuth(shellConnect);
            // 代理
            shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
            shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            // 移除认证缓存
            ShellZKSASLUtil.removeSasl(this.shellConnect.getId());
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
        // 检查代理配置
        if (!this.proxyPane.validate()) {
            this.tabPane.select(this.proxyTab);
            return;
        }
        if (!this.validateAuth()) {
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
            int executeTimOut = this.executeTimOut.getIntValue();
            int connectTimeOut = this.connectTimeOut.getIntValue();

            this.shellConnect.setName(name);
            this.shellConnect.setOsType(osType);
            this.shellConnect.setRemark(remark);
            this.shellConnect.setHost(host.trim());
            // 超时设置
            this.shellConnect.setExecuteTimeOut(executeTimOut);
            this.shellConnect.setConnectTimeOut(connectTimeOut);
            // 只读模式
            this.shellConnect.setReadonly(this.readonlyMode.isSelected());
            // 跳板机配置
            this.shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // 代理配置
            this.shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
            this.shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            // 认证配置
            this.applyAuth(this.shellConnect);
            // 保存数据
            if (this.connectStore.replace(this.shellConnect)) {
                // 移除认证缓存
                ShellZKSASLUtil.removeSasl(this.shellConnect.getId());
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
        this.executeTimOut.setValue(this.shellConnect.getExecuteTimeOut());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        // 代理配置
        this.proxyPane.configure(this.shellConnect);
        // 跳板机配置
        this.jumpPane.setConnect(this.shellConnect);
        this.jumpPane.setDeleteFromStore(true);
        this.jumpPane.setItems(this.shellConnect.getJumpConfigs());
        // 认证配置
        String zkAuthMethod = this.shellConnect.zkAuthMethod();
        this.authMethod.selectAuthMethod(zkAuthMethod);
        String user = this.shellConnect.getUser();
        String password = this.shellConnect.getPassword();
        if (ShellConnect.ZK_AUTH_SASL.equals(zkAuthMethod)) {
            ShellZKSASLConfig saslConfig = this.shellConnect.zkSaslConfig();
            if (saslConfig != null) {
                user = saslConfig.getUserName();
                password = saslConfig.getPassword();
            }
        }
        this.authUser.setText(user == null ? "" : user);
        this.authPassword.setText(password == null ? "" : password);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }

}
