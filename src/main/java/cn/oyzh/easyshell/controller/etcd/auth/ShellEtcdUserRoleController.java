package cn.oyzh.easyshell.controller.etcd.auth;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.fx.etcd.ShellEtcdRoleListView;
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
 * etcd用户角色授权业务（勾选授予角色，取消勾选撤销角色）
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcd/auth/shellEtcdUserRole.fxml"
)
public class ShellEtcdUserRoleController extends StageController {

    /**
     * 用户名
     */
    @FXML
    private DisabledTextField user;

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
     * 用户
     */
    private ShellEtcdUser targetUser;

    /**
     * 全部角色
     */
    private List<ShellEtcdRole> roles;

    /**
     * 保存角色授权
     */
    @FXML
    private void saveRoles() {
        try {
            List<String> grants = new ArrayList<>();
            List<String> revokes = new ArrayList<>();
            for (ShellEtcdRole role : this.roles) {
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
        return ShellI18nHelper.etcdUserRolesTitle();
    }
}