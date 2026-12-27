package cn.oyzh.easyshell.controller.etcdv3.auth;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.DisabledTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * etcdv3用户修改密码业务
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcdv3/auth/shellEtcdV3UserPassword.fxml"
)
/**
 * Etcd V 3 User Password 控制器。
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3UserPasswordController extends StageController {

    /**
     * 用户名
     */
    @FXML
    private DisabledTextField user;

    /**
     * 新密码
     */
    @FXML
    private PasswordTextField password;

    /**
     * 确认密码
     */
    @FXML
    private PasswordTextField confirmPassword;

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 用户名
     */
    private String userName;

    /**
     * 修改密码
     */
    @FXML
    private void changePassword() {
        try {
            String password = this.password.getPassword();
            if (StringUtil.isBlank(password)) {
                MessageBox.tipMsg(I18nHelper.passwordCanNotEmpty(), this.password);
                return;
            }
            if (!StringUtil.equals(password, this.confirmPassword.getPassword())) {
                MessageBox.tipMsg(ShellI18nHelper.etcdv3PasswordMismatch(), this.confirmPassword);
                return;
            }
            this.client.userChangePassword(this.userName, password);
            this.setProp("changed", true);
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.client = this.getProp("client");
        this.userName = this.getProp("user");
        this.user.setText(this.userName);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.etcdv3UserPasswordTitle();
    }
}