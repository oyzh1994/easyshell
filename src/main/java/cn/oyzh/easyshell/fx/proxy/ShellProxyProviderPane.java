package cn.oyzh.easyshell.fx.proxy;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.fx.plus.gui.label.InfoLabel;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.gui.toggle.SwitchToggleSwitch;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.node.NodeGroup;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * 连接表单中的代理配置面板。
 *
 * <p>各协议的代理页签结构完全一致，差异只在默认协议和认证字段的写法；
 * 这里统一承载控件、启停、校验和配置读写，连接控制器只保留业务字段。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellProxyProviderPane extends FXVBox {

    /**
     * 分组标识，和旧 FXML 的 groupId="proxy" 保持一致。
     */
    private static final String GROUP = "proxy";

    private final SwitchToggleSwitch enableProxy = new SwitchToggleSwitch();

    private final ShellProxyProtocolComboBox proxyProtocol = new ShellProxyProtocolComboBox();

    private final ClearableTextField proxyHost = new ClearableTextField();

    private final PortTextField proxyPort = new PortTextField();

    private final ShellProxyAuthTypeComboBox proxyAuthType = new ShellProxyAuthTypeComboBox();

    private final ClearableTextField proxyUser = new ClearableTextField();

    private final PasswordTextField proxyPassword = new PasswordTextField();

    private final FXHBox proxyAuthInfoBox = new FXHBox();

    /**
     * RDP 之类协议在不使用密码认证时不保存用户名密码。
     */
    private boolean credentialsOnlyForPasswordAuth;

    /**
     * 构造ShellProxyProviderPane实例
     */
    public ShellProxyProviderPane() {
        this.setFlexWidth("100%");
        this.setFlexHeight("100%");

        this.proxyProtocol.setRequire(true);
        this.proxyProtocol.setRealHeight(30);
        this.proxyProtocol.setFlexWidth("100% - 180");
        this.proxyProtocol.setTipText(I18nResourceBundle.i18nString("base.hostTip"));
        this.proxyProtocol.setInitIndex(1);

        this.proxyHost.setTipText(I18nResourceBundle.i18nString("base.hostTip"));
        this.proxyHost.setRequire(true);
        this.proxyHost.setRealHeight(30);
        this.proxyHost.setFlexWidth("100% - 285");
        this.proxyHost.setMaxLen(1024L);
        this.proxyPort.setRequire(true);
        this.proxyPort.setRealWidth(100);
        this.proxyPort.setRealHeight(30);
        this.proxyPort.setValue(7890);
        FXHBox hostBox = new FXHBox();
        hostBox.setFlexWidth("100%");
        hostBox.getChildren().addAll(this.proxyHost, this.proxyPort);
        HBox.setMargin(this.proxyHost, new Insets(5, 0, 0, 30));
        HBox.setMargin(this.proxyPort, new Insets(5, 0, 0, 5));

        this.proxyAuthType.setRealHeight(30);
        this.proxyAuthType.setFlexWidth("100% - 180");
        this.proxyAuthType.setInitIndex(0);

        this.proxyUser.setTipText(I18nResourceBundle.i18nString("base.userNameTip"));
        this.proxyUser.setRequire(true);
        this.proxyUser.setRealHeight(30);
        this.proxyUser.setFlexWidth("50% - 90");
        this.proxyPassword.setTipText(I18nResourceBundle.i18nString("base.passwordTip"));
        this.proxyPassword.setRequire(true);
        this.proxyPassword.setRealHeight(30);
        this.proxyPassword.setFlexWidth("50% - 95");
        this.proxyAuthInfoBox.getChildren().addAll(this.proxyUser, this.proxyPassword);
        HBox.setMargin(this.proxyUser, new Insets(5, 0, 0, 30));
        HBox.setMargin(this.proxyPassword, new Insets(5, 0, 0, 5));

        for (NodeGroup group : new NodeGroup[]{this.proxyProtocol, hostBox,
                this.proxyAuthType, this.proxyAuthInfoBox, this.proxyUser, this.proxyPassword}) {
            group.setGroupId(GROUP);
        }
        this.enableProxy.selectedChanged((observable, oldValue, newValue) -> this.syncEnabled());
        this.proxyAuthType.selectedIndexChanged((observable, oldValue, newValue) -> this.syncAuthInfo());

        // 开关、协议、认证方式直接挂在 VBox 上，需要 left=30 与标签对齐；
        // hostBox / proxyAuthInfoBox 的内部子控件已各自设了 left=30，容器本身只留 top 边距
        VBox.setMargin(this.enableProxy, new Insets(5, 0, 0, 30));
        VBox.setMargin(this.proxyProtocol, new Insets(5, 0, 0, 30));
        VBox.setMargin(this.proxyAuthType, new Insets(5, 0, 0, 30));
        this.getChildren().addAll(
                this.label("base.enableProxy", 10),
                this.enableProxy,
                this.label("base.protocol", 10),
                this.proxyProtocol,
                this.label("base.host", 10),
                this.field(hostBox, 5),
                this.label("base.authMethod", 10),
                this.proxyAuthType,
                this.label("base.authInfo", 10),
                this.field(this.proxyAuthInfoBox, 5));
        // 未开启代理时，除开关外的控件全部禁用（要等控件挂到面板上再按分组查找）
        NodeGroupUtil.disable(this, GROUP);
        this.proxyAuthInfoBox.disable();
    }

    /**
     * 构造标签。
     *
     * @param key i18n键
     * @param top 上边距
     * @return 标签
     */
    private InfoLabel label(String key, double top) {
        InfoLabel label = new InfoLabel(I18nResourceBundle.i18nString(key));
        VBox.setMargin(label, new Insets(top, 0, 0, 30));
        return label;
    }

    /**
     * 设置控件的上边距。
     *
     * @param node 控件
     * @param top  上边距
     * @return 控件
     */
    private Node field(Node node, double top) {
        VBox.setMargin(node, new Insets(top, 0, 0, 0));
        return node;
    }

    /**
     * 是否开启代理。
     *
     * @return 开启返回true
     */
    public boolean isEnabledProxy() {
        return this.enableProxy.isSelected();
    }

    /**
     * 设置代理协议下拉项，HTTP 连接只允许 HTTP 代理。
     *
     * @param items 协议列表
     */
    public void setProtocolItems(String... items) {
        this.proxyProtocol.getItems().setAll(items);
        if (items.length > 0) {
            this.proxyProtocol.select(items[0]);
        }
    }

    /**
     * 设置代理协议默认选中项。
     *
     * @param index 索引
     */
    public void setProtocolIndex(int index) {
        this.proxyProtocol.setInitIndex(index);
    }

    /**
     * 代理协议默认选中项。
     *
     * @return 索引
     */
    public int getProtocolIndex() {
        return this.proxyProtocol.getInitIndex();
    }

    /**
     * 是否只在密码认证时保存认证信息。
     *
     * @param value 是否清空非密码认证下的认证信息
     */
    public void setCredentialsOnlyForPasswordAuth(boolean value) {
        this.credentialsOnlyForPasswordAuth = value;
    }

    /**
     * 是否只在密码认证时保存认证信息。
     *
     * @return 是否清空非密码认证下的认证信息
     */
    public boolean isCredentialsOnlyForPasswordAuth() {
        return this.credentialsOnlyForPasswordAuth;
    }

    /**
     * 从连接信息回填代理配置。
     *
     * @param connect 连接信息
     */
    public void configure(ShellConnect connect) {
        if (connect == null) {
            return;
        }
        this.enableProxy.setSelected(connect.isEnableProxy());
        ShellProxyConfig config = connect.getProxyConfig();
        if (config != null) {
            this.proxyHost.setValue(config.getHost());
            this.proxyPort.setValue(config.getPort());
            this.proxyUser.setValue(config.getUser());
            this.proxyPassword.setValue(config.getPassword());
            this.proxyProtocol.select(config.getProtocol());
            this.proxyAuthType.select(config.isPasswordAuth() ? 1 : 0);
        }
        this.syncEnabled();
    }

    /**
     * 校验代理必填项。
     *
     * @return 校验通过返回true
     */
    public boolean validate() {
        if (!this.enableProxy.isSelected()) {
            return true;
        }
        if (!this.proxyHost.validate() || !this.proxyPort.validate()) {
            return false;
        }
        return !this.proxyAuthType.isPasswordAuth()
                || this.proxyUser.validate() && this.proxyPassword.validate();
    }

    /**
     * 读取当前代理配置。
     *
     * @param connect 连接信息，更新连接时传入以保留配置id
     * @return 代理配置
     */
    public ShellProxyConfig getConfig(ShellConnect connect) {
        ShellProxyConfig config = connect == null ? null : connect.getProxyConfig();
        if (config == null) {
            config = new ShellProxyConfig();
            if (connect != null) {
                config.setIid(connect.getId());
            }
        }
        config.setHost(this.proxyHost.getText());
        config.setPort(this.proxyPort.getIntValue());
        boolean withCredential = !this.credentialsOnlyForPasswordAuth || this.proxyAuthType.isPasswordAuth();
        config.setUser(withCredential ? this.proxyUser.getTextTrim() : null);
        config.setPassword(withCredential ? this.proxyPassword.getPassword() : null);
        config.setAuthType(this.proxyAuthType.getAuthType());
        config.setProtocol(this.proxyProtocol.getSelectedItem());
        return config;
    }

    /**
     * 把代理配置写入连接。
     *
     * @param connect 连接信息
     */
    public void applyTo(ShellConnect connect) {
        if (connect == null) {
            return;
        }
        connect.setProxyConfig(this.getConfig(connect));
        connect.setEnableProxy(this.enableProxy.isSelected());
    }

    /**
     * 同步代理控件启用状态。
     */
    private void syncEnabled() {
        if (this.enableProxy.isSelected()) {
            NodeGroupUtil.enable(this, GROUP);
        } else {
            NodeGroupUtil.disable(this, GROUP);
        }
        this.syncAuthInfo();
    }

    /**
     * 同步认证信息启用状态。
     */
    private void syncAuthInfo() {
        if (this.proxyAuthType.isPasswordAuth() && this.enableProxy.isSelected()) {
            this.proxyAuthInfoBox.enable();
        } else {
            this.proxyAuthInfoBox.disable();
        }
    }
}
