package cn.oyzh.easyshell.controller.etcd.auth;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.fx.etcd.ShellEtcdRoleListView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * etcd新增用户业务
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcd/auth/shellEtcdUserAdd.fxml"
)
public class ShellEtcdUserAddController extends StageController {

    /**
     * 用户名
     */
    @FXML
    private ClearableTextField user;

    /**
     * 密码
     */
    @FXML
    private PasswordTextField password;

    /**
     * 确认密码
     */
    @FXML
    private PasswordTextField confirmPassword;

    /**
     * 角色复选列表
     */
    @FXML
    private ShellEtcdRoleListView roleList;

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 可选角色
     */
    private List<ShellEtcdRole> roles;

    /**
     * 新增用户
     */
    @FXML
    private void addUser() {
        try {
            String userName = this.user.getText() == null ? "" : this.user.getText().trim();
            if (StringUtil.isBlank(userName)) {
                MessageBox.tipMsg(I18nHelper.userNameCanNotEmpty(), this.user);
                return;
            }
            String password = this.password.getPassword();
            if (StringUtil.isBlank(password)) {
                MessageBox.tipMsg(I18nHelper.passwordCanNotEmpty(), this.password);
                return;
            }
            if (!StringUtil.equals(password, this.confirmPassword.getPassword())) {
                MessageBox.tipMsg(ShellI18nHelper.etcdPasswordMismatch(), this.confirmPassword);
                return;
            }
            if (this.client.userNames().contains(userName)) {
                MessageBox.warn(ShellI18nHelper.etcdUserExists(userName), this.getWindow());
                return;
            }
            this.client.userAdd(userName, password);
            // 授予勾选的角色，失败时保留已创建的用户并提示原因
            String errorMessage = null;
            for (String role : this.roleList.getCheckedRoles()) {
                try {
                    this.client.userGrantRole(userName, role);
                } catch (Exception ex) {
                    errorMessage = ex.getMessage();
                    break;
                }
            }
            this.setProp("user", userName);
            this.setProp("changed", true);
            if (errorMessage != null) {
                MessageBox.warn(errorMessage, this.getWindow());
            }
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 初始化角色勾选列表
     */
    private void initRoles() {
        this.roleList.setRoles(this.roles, null);
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.client = this.getProp("client");
        this.roles = this.getProp("roles");
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        this.initRoles();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.etcdUserAddTitle();
    }
}