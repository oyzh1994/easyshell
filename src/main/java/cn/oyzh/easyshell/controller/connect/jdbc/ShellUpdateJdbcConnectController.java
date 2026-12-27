package cn.oyzh.easyshell.controller.connect.jdbc;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverProviderPane;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * 通用 JDBC 连接修改控制器。
 *
 * @author oyzh
 * @since 2026-12-16
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/jdbc/shellUpdateJdbcConnect.fxml"
)
/**
 * Jdbc 编辑连接控制器。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellUpdateJdbcConnectController extends StageController {

    @FXML
    private ShellDriverProviderPane driverPane;

    @FXML
    private ShellOsTypeComboBox osType;

    @FXML
    private ClearableTextField name;

    @FXML
    private ClearableTextField url;

    @FXML
    private ClearableTextField user;

    @FXML
    private PasswordTextField password;

    @FXML
    private NumberTextField connectTimeOut;

    @FXML
    private FXCheckBox readOnly;

    @FXML
    private FXTextArea env;

    @FXML
    private FXTextArea remark;

    private ShellConnect shellConnect;

    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.shellConnect = this.getProp("shellConnect");
        this.driverPane.setType(ShellPrototype.JDBC);
        this.driverPane.configure(ShellPrototype.JDBC, this.shellConnect);
        this.osType.selectType(this.shellConnect.getOsType());
        this.name.setText(this.shellConnect.getName());
        this.url.setText(ShellJdbcHelper.url(this.shellConnect));
        // 地址跟随驱动选择：回显后再注册，切换驱动时按驱动模板重建 URL
        this.driverPane.setOnSelectionChanged(selection -> {
            if (selection == null || selection.isAuto()) {
                return;
            }
            String templateUrl = ShellJdbcHelper.templateUrl(selection.driver());
            if (StringUtil.isNotBlank(templateUrl)) {
                this.url.setText(templateUrl);
            }
        });
        this.user.setText(this.shellConnect.getUser());
        this.password.setText(this.shellConnect.getPassword());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        this.readOnly.setSelected(this.shellConnect.isReadonly());
        this.env.setText(this.shellConnect.getEnvironment());
        this.remark.setText(this.shellConnect.getRemark());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    /**
     * 测试连接
     */
    @FXML
    private void testConnect() {
        ShellConnect connect = this.buildConnect();
        if (connect != null) {
            ShellConnectUtil.testConnect(this.stage, connect, connect.connectTimeOutMs());
        }
    }

    /**
     * 更新
     */
    @FXML
    private void update() {
        ShellConnect connect = this.buildConnect();
        if (connect == null) {
            return;
        }
        try {
            if (this.connectStore.replace(connect)) {
                ShellEventUtil.connectUpdated(connect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 构建连接
     *
     * @return 连接
     */
    private ShellConnect buildConnect() {
        try {
            String urlText = this.url.getTextTrim();
            if (StringUtil.isBlank(urlText) || !urlText.toLowerCase().startsWith("jdbc:")) {
                MessageBox.warn("JDBC URL invalid: " + urlText, this.getWindow());
                return null;
            }
            String environmentText = this.env.getTextTrim();
            ShellJdbcHelper.parseEnvironment(environmentText);
            String nameText = this.name.getTextTrim();
            if (StringUtil.isBlank(nameText)) {
                nameText = urlText;
                this.name.setText(nameText);
            }
            this.driverPane.applyTo(this.shellConnect);
            this.shellConnect.setType(ShellPrototype.JDBC);
            this.shellConnect.setName(nameText);
            this.shellConnect.setOsType(this.osType.getSelectedItem());
            this.shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
            this.shellConnect.setReadonly(this.readOnly.isSelected());
            this.shellConnect.setEnvironment(environmentText);
            this.shellConnect.setUser(this.user.getTextTrim());
            this.shellConnect.setPassword(this.password.getPassword());
            this.shellConnect.setRemark(this.remark.getTextTrim());
            ShellJdbcHelper.setUrl(this.shellConnect, urlText);
            return this.shellConnect;
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
            return null;
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }
}
