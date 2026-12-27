package cn.oyzh.easyshell.controller.connect.postgresql;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.driver.ShellDriverProviderPane;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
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
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * postgresql连接新增业务
 *
 * @author oyzh
 * @since 2025-04-24
 */
@StageAttribute(stageStyle = FXStageStyle.EXTENDED, modality = Modality.APPLICATION_MODAL, value = FXConst.FXML_PATH + "connect/postgresql/shellAddPostgresqlConnect.fxml")
public class ShellAddPostgresqlConnectController extends StageController {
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

    @FXML
    private ShellDriverProviderPane driverPane;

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
     * 名称
     */
    @FXML
    private ClearableTextField name;

    /**
     * 环境
     */
    @FXML
    private FXTextArea env;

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
     * 数据库
     */
    @FXML
    private ClearableTextField database;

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
     * 分组
     */
    private ShellGroup group;

    /**
     * ssl模式
     */
    @FXML
    private FXCheckBox sslMode;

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
        if (!this.database.validate()) {
            this.tabPane.select(0);
            return null;
        }
        hostText = hostIp + ":" + this.hostPort.getValue();
        return hostText;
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
            this.driverPane.applyTo(shellConnect);
            shellConnect.setType(ShellPrototype.POSTGRESQL);
            shellConnect.setHost(host);
            shellConnect.setDatabase(this.database.getTextTrim());
            shellConnect.setConnectTimeOut(timeout);
            // 环境
            shellConnect.setEnvironment(this.env.getTextTrim());
            // ssl模式
            shellConnect.setSSLMode(this.sslMode.isSelected());
            // 认证信息
            shellConnect.setUser(this.userName.getTextTrim());
            shellConnect.setPassword(this.password.getPassword());
            // 跳板机配置
            shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // 代理
            shellConnect.setProxyConfig(this.proxyPane.getConfig(null));
            shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            ShellConnectUtil.testConnect(this.stage, shellConnect, timeout * 1000);
        }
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
        String userName = this.userName.getTextTrim();
        if (!this.userName.validate()) {
            return;
        }
        String password = this.password.getPassword();
        if (!this.password.validate()) {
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
            this.driverPane.applyTo(shellConnect);
            String env = this.env.getTextTrim();
            String name = this.name.getTextTrim();
            String remark = this.remark.getTextTrim();
            boolean sslMode = this.sslMode.isSelected();
            String osType = this.osType.getSelectedItem();
            int connectTimeOut = this.connectTimeOut.getIntValue();

            shellConnect.setName(name);
            shellConnect.setOsType(osType);
            shellConnect.setRemark(remark);
            shellConnect.setHost(host.trim());
            shellConnect.setDatabase(this.database.getTextTrim());
            shellConnect.setConnectTimeOut(connectTimeOut);
            // 环境
            shellConnect.setEnvironment(env);
            // ssl模式
            shellConnect.setSSLMode(sslMode);
            // 认证信息
            shellConnect.setUser(userName.trim());
            shellConnect.setPassword(password.trim());
            // 跳板机配置
            shellConnect.setJumpConfigs(this.jumpPane.getItems());
            // 代理配置
            shellConnect.setProxyConfig(this.proxyPane.getConfig(null));
            shellConnect.setEnableProxy(this.proxyPane.isEnabledProxy());
            // 分组及类型
            shellConnect.setType(ShellPrototype.POSTGRESQL);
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
        this.driverPane.setType("POSTGRESQL");
        this.group = this.getProp("group");
        this.osType.selectType(ShellPrototype.POSTGRESQL);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectAddTitle();
    }

    @Override
    public void onStageInitialize(StageAdapter stage) {
        super.onStageInitialize(stage);
        this.env.setText(ShellPostgresqlHelper.defaultEnvironment());
    }
}
