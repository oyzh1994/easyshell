package cn.oyzh.easyshell.controller.connect.jdbc;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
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
 * 通用 JDBC 连接新增控制器。
 *
 * @author oyzh
 * @since 2026-12-16
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/jdbc/shellAddJdbcConnect.fxml"
)
/**
 * Jdbc 新增连接控制器。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellAddJdbcConnectController extends StageController {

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

    private ShellGroup group;

    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.driverPane.setType(ShellPrototype.JDBC);
        this.osType.selectType(ShellPrototype.JDBC);
        // 地址跟随驱动选择：从「驱动」页选中的驱动生成 URL 模板
        this.driverPane.setOnSelectionChanged(selection -> {
            if (selection == null || selection.isAuto()) {
                return;
            }
            String templateUrl = ShellJdbcHelper.templateUrl(selection.driver());
            if (StringUtil.isNotBlank(templateUrl)) {
                this.url.setText(templateUrl);
            }
        });
        this.group = this.getProp("group");
        this.connectTimeOut.setValue(5);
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
     * 添加
     */
    @FXML
    private void add() {
        ShellConnect connect = this.buildConnect();
        if (connect == null) {
            return;
        }
        connect.setGroupId(this.group == null ? null : this.group.getGid());
        try {
            if (this.connectStore.insert(connect)) {
                ShellEventUtil.connectAdded(connect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.setProp("connect", connect);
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
            ShellConnect connect = new ShellConnect();
            this.driverPane.applyTo(connect);
            connect.setType(ShellPrototype.JDBC);
            connect.setName(nameText);
            connect.setOsType(this.osType.getSelectedItem());
            connect.setConnectTimeOut(this.connectTimeOut.getIntValue());
            connect.setReadonly(this.readOnly.isSelected());
            connect.setEnvironment(environmentText);
            connect.setUser(this.user.getTextTrim());
            connect.setPassword(this.password.getPassword());
            connect.setRemark(this.remark.getTextTrim());
            ShellJdbcHelper.setUrl(connect, urlText);
            return connect;
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
            return null;
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectAddTitle();
    }
}
