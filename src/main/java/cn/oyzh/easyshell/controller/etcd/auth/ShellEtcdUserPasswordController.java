package cn.oyzh.easyshell.controller.etcd.auth;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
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
 * etcd用户修改密码业务
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcd/auth/shellEtcdUserPassword.fxml"
)
public class ShellEtcdUserPasswordController extends StageController {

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
     * etcd客户端
     */
    private ShellEtcdClient client;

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
                MessageBox.tipMsg(ShellI18nHelper.etcdPasswordMismatch(), this.confirmPassword);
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
        return ShellI18nHelper.etcdUserPasswordTitle();
    }
}