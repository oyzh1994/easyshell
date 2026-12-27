package cn.oyzh.easyshell.controller.etcdv3.auth;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Role;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3User;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.fx.etcdv3.ShellEtcdV3RoleListView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.DisabledTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3用户角色授权业务（勾选授予角色，取消勾选撤销角色）
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcdv3/auth/shellEtcdV3UserRole.fxml"
)
/**
 * Etcd V 3 User Role 控制器。
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3UserRoleController extends StageController {

    /**
     * 用户名
     */
    @FXML
    private DisabledTextField user;

    /**
     * 角色复选列表
     */
    @FXML
    private ShellEtcdV3RoleListView roleList;

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 用户
     */
    private ShellEtcdV3User targetUser;

    /**
     * 全部角色
     */
    private List<ShellEtcdV3Role> roles;

    /**
     * 保存角色授权
     */
    @FXML
    private void saveRoles() {
        try {
            List<String> grants = new ArrayList<>();
            List<String> revokes = new ArrayList<>();
            for (ShellEtcdV3Role role : this.roles) {
                String roleName = role.getName();
                boolean owned = this.targetUser.hasRole(roleName);
                boolean checked = this.roleList.isChecked(roleName);
                if (checked && !owned) {
                    grants.add(roleName);
                } else if (!checked && owned) {
                    revokes.add(roleName);
                }
            }
            if (grants.isEmpty() && revokes.isEmpty()) {
                this.closeWindow();
                return;
            }
            String errorMessage = null;
            boolean changed = false;
            for (String role : grants) {
                try {
                    this.client.userGrantRole(this.targetUser.getName(), role);
                    changed = true;
                } catch (Exception ex) {
                    errorMessage = ex.getMessage();
                    break;
                }
            }
            if (errorMessage == null) {
                for (String role : revokes) {
                    try {
                        this.client.userRevokeRole(this.targetUser.getName(), role);
                        changed = true;
                    } catch (Exception ex) {
                        errorMessage = ex.getMessage();
                        break;
                    }
                }
            }
            this.setProp("changed", changed);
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
        this.roleList.setRoles(this.roles, this.targetUser == null ? null : this.targetUser.getRoles());
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.client = this.getProp("client");
        this.targetUser = this.getProp("user");
        this.roles = this.getProp("roles");
        if (this.targetUser != null) {
            this.user.setText(this.targetUser.getName());
        }
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        this.initRoles();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.etcdv3UserRolesTitle();
    }
}