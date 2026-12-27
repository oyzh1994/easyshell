package cn.oyzh.easyshell.controller.connect.mongo;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellSSLConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.easyshell.fx.jump.ShellJumpProviderPane;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane;
import cn.oyzh.fx.plus.gui.text.field.ChooseFileTextField;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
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
 * MongoDB 连接修改业务
 *
 * @author oyzh
 * @since 2025-04-24
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/mongo/shellUpdateMongoConnect.fxml"
)
/**
 * MongoDB 编辑连接控制器。
 *
 * @author oyzh
 * @since 2026-06-30
 */
public class ShellUpdateMongoConnectController extends StageController {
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
     * tab组件
     */
    @FXML
    private FXTabPane tabPane;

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
     * 认证数据库
     */
    @FXML
    private ClearableTextField authDatabase;

    /**
     * 指定数据库
     */
    @FXML
    private ClearableTextField specifiedDatabase;

    /**
     * 代理面板
     */
    @FXML
    private FXTab proxyTab;

    /**
     * ssl模式
     */
    @FXML
    private FXToggleSwitch enableSSL;

    /**
     * ssl面板
     */
    @FXML
    private FXTab sslTab;

    /**
     * ssl 客户端密钥
     */
    @FXML
    private ChooseFileTextField sslClientKey;

    /**
     * ssl 客户端证书
     */
    @FXML
    private ChooseFileTextField sslClientCrt;

    /**
     * ssl 客户端密码
     */
    @FXML
    private PasswordTextField sslClientPwd;

    /**
     * ssl ca证书
     */
    @FXML
    private ChooseFileTextField sslCaCrt;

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
     * 获取ssl配置信息
     *
     * @return ssl配置信息
     */
    private ShellSSLConfig getSSLConfig() {
        ShellSSLConfig config = this.shellConnect.getSslConfig();
        if (config == null) {
            config = new ShellSSLConfig();
            config.setIid(this.shellConnect.getId());
        }
        config.setCaCrt(this.sslCaCrt.getText());
        config.setClientCrt(this.sslClientCrt.getText());
        config.setClientKey(this.sslClientKey.getText());
        config.setClientPwd(this.sslClientPwd.getPassword());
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
            // 创建连接信息
            ShellConnect shellConnect = new ShellConnect();
            shellConnect.setType(ShellPrototype.MONGO);
            shellConnect.setHost(host);
            shellConnect.setConnectTimeOut(timeout);
            shellConnect.setMongoSpecifiedDatabase(this.specifiedDatabase.getTextTrim());
            shellConnect.setId(this.shellConnect.getId());
            // 认证信息
            shellConnect.setUser(this.userName.getTextTrim());
            shellConnect.setPassword(this.password.getPassword());
            shellConnect.setMongoAuthDatabase(this.authDatabase.getTextTrim());
            // 跳板机配置
            shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // ssl配置
            shellConnect.setSslConfig(this.getSSLConfig());
            shellConnect.setSSLMode(this.enableSSL.isSelected());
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
        String authDatabase = this.authDatabase.getTextTrim();
        String userName = this.userName.getTextTrim();
        String password = this.password.getPassword();
        if (StringUtil.isNotBlank(authDatabase)) {
            if (!this.userName.validate()) {
                return;
            }
            if (!this.password.validate()) {
                return;
            }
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
            String name = this.name.getTextTrim();
            String remark = this.remark.getTextTrim();
            String osType = this.osType.getSelectedItem();
            int connectTimeOut = this.connectTimeOut.getIntValue();
            String secifiedDatabase = this.specifiedDatabase.getTextTrim();

            this.shellConnect.setName(name);
            this.shellConnect.setOsType(osType);
            this.shellConnect.setRemark(remark);
            this.shellConnect.setHost(host.trim());
            this.shellConnect.setConnectTimeOut(connectTimeOut);
            this.shellConnect.setMongoSpecifiedDatabase(secifiedDatabase);
            // 认证信息
            this.shellConnect.setUser(userName);
            this.shellConnect.setPassword(password);
            this.shellConnect.setMongoAuthDatabase(authDatabase);
            // 跳板机配置
            this.shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // 代理配置
            this.shellConnect.setProxyConfig(this.proxyPane.getConfig(this.shellConnect));
            this.shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            // ssl模式
            this.shellConnect.setSslConfig(this.getSSLConfig());
            this.shellConnect.setSSLMode(this.enableSSL.isSelected());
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
        // ssl配置
        this.enableSSL.selectedChanged((observable, oldValue, newValue) -> {
            if (newValue) {
                NodeGroupUtil.enable(this.sslTab, "ssl");
            } else {
                NodeGroupUtil.disable(this.sslTab, "ssl");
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
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        this.specifiedDatabase.setText(this.shellConnect.getMongoSpecifiedDatabase());
        // 认证处理
        this.userName.setText(this.shellConnect.getUser());
        this.password.setText(this.shellConnect.getPassword());
        this.authDatabase.setText(this.shellConnect.getMongoAuthDatabase());
        // 代理配置
        this.proxyPane.configure(this.shellConnect);
        // 跳板机配置
        this.jumpPane.setConnect(this.shellConnect);
        this.jumpPane.setDeleteFromStore(true);
        this.jumpPane.setItems(this.shellConnect.getJumpConfigs());
        // ssl配置
        this.enableSSL.setSelected(this.shellConnect.isSSLMode());
        ShellSSLConfig sslConfig = this.shellConnect.getSslConfig();
        if (sslConfig != null) {
            this.sslCaCrt.setValue(sslConfig.getCaCrt());
            this.sslClientCrt.setValue(sslConfig.getClientCrt());
            this.sslClientKey.setValue(sslConfig.getClientKey());
            this.sslClientPwd.setValue(sslConfig.getClientPwd());
        }
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }

}
