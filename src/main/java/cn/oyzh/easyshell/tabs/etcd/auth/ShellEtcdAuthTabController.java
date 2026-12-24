package cn.oyzh.easyshell.tabs.etcd.auth;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdPermission;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.fx.etcd.ShellEtcdPermissionTableView;
import cn.oyzh.easyshell.fx.etcd.ShellEtcdRoleTableView;
import cn.oyzh.easyshell.fx.etcd.ShellEtcdUserTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.etcd.ShellEtcdViewFactory;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.fx.plus.gui.svg.glyph.AddSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.DeleteSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.LockSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.PermissionSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * etcd用户管理标签页控制器
 *
 * <p>入口与zk认证页签对齐：树节点「用户」打开本页签。etcd的用户/角色/权限保存在服务端，
 * 因此本页签直接通过etcd的认证接口读写：</p>
 * <ul>
 *     <li>用户：新增用户、修改密码、角色授权、删除用户</li>
 *     <li>角色：新增角色、删除角色、查看角色权限</li>
 *     <li>权限：授予权限（单键/前缀+READ/WRITE/READWRITE）、撤销权限</li>
 *     <li>认证开关：启用认证、关闭认证</li>
 * </ul>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdAuthTabController extends RichTabController {

    /**
     * 认证状态开关
     */
    @FXML
    private FXToggleSwitch authSwitch;

    /**
     * 用户搜索
     */
    @FXML
    private ClearableTextField userSearch;

    /**
     * 新增用户图标
     */
    @FXML
    private AddSVGGlyph addUserGlyph;

    /**
     * 删除用户图标
     */
    @FXML
    private DeleteSVGGlyph deleteUserGlyph;

    /**
     * 复制用户图标
     */
    @FXML
    private CopySVGGlyph copyUserGlyph;

    /**
     * 角色授权图标
     */
    @FXML
    private PermissionSVGGlyph rolesUserGlyph;

    /**
     * 修改密码图标
     */
    @FXML
    private LockSVGGlyph passwordUserGlyph;

    /**
     * 用户表
     */
    @FXML
    private ShellEtcdUserTableView userTable;

    /**
     * 角色搜索
     */
    @FXML
    private ClearableTextField roleSearch;

    /**
     * 新增角色图标
     */
    @FXML
    private AddSVGGlyph addRoleGlyph;

    /**
     * 删除角色图标
     */
    @FXML
    private DeleteSVGGlyph deleteRoleGlyph;

    /**
     * 角色表
     */
    @FXML
    private ShellEtcdRoleTableView roleTable;

    /**
     * 授予权限图标
     */
    @FXML
    private AddSVGGlyph grantPermGlyph;

    /**
     * 撤销权限图标
     */
    @FXML
    private DeleteSVGGlyph revokePermGlyph;

    /**
     * 权限表
     */
    @FXML
    private ShellEtcdPermissionTableView permTable;

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 认证是否开启
     */
    private Boolean authEnabled;

    /**
     * 是否正在同步认证开关状态
     */
    private boolean updatingAuthSwitch;

    /**
     * 全部用户
     */
    private List<ShellEtcdUser> allUsers = new ArrayList<>();

    /**
     * 全部角色
     */
    private List<ShellEtcdRole> allRoles = new ArrayList<>();

    /**
     * 当前选中的角色
     */
    private ShellEtcdRole selectedRole;

    /**
     * 是否正在加载
     */
    private final AtomicBoolean loading = new AtomicBoolean(false);

    /**
     * 初始化
     *
     * @param client etcd客户端
     */
    public void init(ShellEtcdClient client) {
        this.client = client;
        boolean readonly = this.isReadonly();
        this.userTable.setReadonly(readonly);
        this.roleTable.setReadonly(readonly);
        this.permTable.setReadonly(readonly);
        if (readonly) {
            this.addUserGlyph.disable();
            this.deleteUserGlyph.disable();
            this.copyUserGlyph.disable();
            this.rolesUserGlyph.disable();
            this.passwordUserGlyph.disable();
            this.addRoleGlyph.disable();
            this.deleteRoleGlyph.disable();
            this.grantPermGlyph.disable();
            this.revokePermGlyph.disable();
            this.authSwitch.setDisable(true);
        }
        // 用户表菜单与工具栏回调
        this.userTable.setOnAdd(this::addUser);
        this.userTable.setOnRoles(this::doManageRoles);
        this.userTable.setOnPassword(this::doChangePassword);
        this.userTable.setOnDelete(this::doDeleteUser);
        // 角色表菜单与工具栏回调
        this.roleTable.setOnAdd(this::addRole);
        this.roleTable.setOnDelete(this::doDeleteRole);
        this.roleTable.setOnRefresh(this::refresh);
        // 权限表菜单与工具栏回调
        this.permTable.setOnGrant(this::grantPermission);
        this.permTable.setOnRevoke(this::doRevokePermission);
        this.showPermissions(null);
        this.updateUserButtons();
        this.reloadAsync();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.userSearch.addTextChangeListener((observable, oldValue, newValue) -> this.filterUsers());
        this.roleSearch.addTextChangeListener((observable, oldValue, newValue) -> this.filterRoles(null));
        this.userTable.selectedItemChanged((observable, oldValue, newValue) -> this.updateUserButtons());
        this.roleTable.selectedItemChanged((observable, oldValue, newValue) -> this.showPermissions(newValue));
        this.permTable.selectedItemChanged((observable, oldValue, newValue) -> this.updatePermButtons());
        this.authSwitch.selectedChanged((observable, oldValue, newValue) -> this.onAuthSwitchChanged(newValue));
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.selectedProperty().subscribe((oldValue, newValue) -> {
            if (newValue && this.client != null) {
                this.reloadAsync();
            }
        });
    }

    /**
     * 是否只读连接
     *
     * @return 结果
     */
    private boolean isReadonly() {
        return this.client != null && this.client.getShellConnect().isReadonly();
    }

    /**
     * 只读连接时提示
     *
     * @return 是否只读
     */
    private boolean checkReadonly() {
        if (this.isReadonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return true;
        }
        return false;
    }

    /**
     * 刷新认证数据
     */
    @FXML
    private void refresh() {
        this.reloadAsync();
    }

    /**
     * 异步加载认证状态、用户与角色
     */
    private void reloadAsync() {
        if (this.client == null || !this.loading.compareAndSet(false, true)) {
            return;
        }
        BackgroundService.submit(() -> {
            try {
                if (!this.client.isConnected()) {
                    return;
                }
                boolean enabled = this.client.authEnabled();
                List<ShellEtcdUser> users;
                List<ShellEtcdRole> roles;
                try {
                    users = this.client.users();
                    roles = this.client.roles();
                } catch (Exception ex) {
                    // 已开启认证但当前连接未配置凭据：只展示认证状态并提示
                    if (enabled && StringUtil.isBlank(this.client.getShellConnect().getUser())) {
                        FXUtil.runWait(() -> {
                            this.applyData(true, null, null);
                            MessageBox.warn(ShellI18nHelper.etcdAuthNoCredentialTip(), this.getWindow());
                        });
                        return;
                    }
                    throw ex;
                }
                FXUtil.runWait(() -> this.applyData(enabled, users, roles));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            } finally {
                this.loading.set(false);
            }
        });
    }

    /**
     * 应用加载数据
     *
     * @param enabled 认证是否开启
     * @param users   用户列表
     * @param roles   角色列表
     */
    private void applyData(Boolean enabled, List<ShellEtcdUser> users, List<ShellEtcdRole> roles) {
        if (enabled != null) {
            this.applyAuthStatus(enabled);
        }
        String selectedRoleName = this.selectedRole == null ? null : this.selectedRole.getName();
        this.allUsers = users == null ? new ArrayList<>() : users;
        this.allRoles = roles == null ? new ArrayList<>() : roles;
        this.filterUsers();
        this.filterRoles(selectedRoleName);
    }

    /**
     * 应用认证状态
     *
     * @param enabled 认证是否开启
     */
    private void applyAuthStatus(boolean enabled) {
        this.authEnabled = enabled;
        this.updatingAuthSwitch = true;
        try {
            this.authSwitch.setSelectedText(ShellI18nHelper.etcdAuthStatus(ShellI18nHelper.etcdAuthStatusEnabled()));
            this.authSwitch.setUnselectedText(ShellI18nHelper.etcdAuthStatus(ShellI18nHelper.etcdAuthStatusDisabled()));
            this.authSwitch.setTipText(enabled ? ShellI18nHelper.etcdDisableAuth() : ShellI18nHelper.etcdEnableAuth());
            this.authSwitch.setSelected(enabled);
            this.authSwitch.setDisable(this.isReadonly());
        } finally {
            this.updatingAuthSwitch = false;
        }
    }

    /**
     * 认证开关切换
     *
     * @param enabled 切换后的状态（是否开启认证）
     */
    private void onAuthSwitchChanged(boolean enabled) {
        if (this.updatingAuthSwitch) {
            return;
        }
        if (this.checkReadonly() || this.authEnabled == null || this.authEnabled == enabled) {
            this.revertAuthSwitch();
            return;
        }
        if (enabled) {
            if (!MessageBox.confirm(ShellI18nHelper.etcdEnableAuthConfirm(), this.getWindow())) {
                this.revertAuthSwitch();
                return;
            }
            BackgroundService.submit(() -> {
                try {
                    this.client.authEnable();
                    boolean noCredential = StringUtil.isBlank(this.client.getShellConnect().getUser());
                    FXUtil.runWait(() -> {
                        MessageBox.okToast(ShellI18nHelper.etcdAuthEnabledToast(), this.getWindow());
                        if (noCredential) {
                            this.applyData(true, null, null);
                            MessageBox.warn(ShellI18nHelper.etcdAuthNoCredentialTip(), this.getWindow());
                        } else {
                            this.reloadAsync();
                        }
                    });
                } catch (Exception ex) {
                    FXUtil.runLater(() -> {
                        this.revertAuthSwitch();
                        MessageBox.exception(ex, this.getWindow());
                    });
                }
            });
        } else {
            if (!MessageBox.confirm(ShellI18nHelper.etcdDisableAuthConfirm(), this.getWindow())) {
                this.revertAuthSwitch();
                return;
            }
            BackgroundService.submit(() -> {
                try {
                    this.client.authDisable();
                    FXUtil.runWait(() -> {
                        MessageBox.okToast(ShellI18nHelper.etcdAuthDisabledToast(), this.getWindow());
                        this.reloadAsync();
                    });
                } catch (Exception ex) {
                    FXUtil.runLater(() -> {
                        this.revertAuthSwitch();
                        MessageBox.exception(ex, this.getWindow());
                    });
                }
            });
        }
    }

    /**
     * 还原认证开关状态
     */
    private void revertAuthSwitch() {
        if (this.authEnabled == null) {
            return;
        }
        this.updatingAuthSwitch = true;
        try {
            this.authSwitch.setSelected(this.authEnabled);
        } finally {
            this.updatingAuthSwitch = false;
        }
    }

    /**
     * 按关键字过滤用户
     */
    private void filterUsers() {
        String kw = this.userSearch.getText();
        List<ShellEtcdUser> list = new ArrayList<>();
        for (ShellEtcdUser user : this.allUsers) {
            if (StringUtil.isBlank(kw) || StringUtil.containsIgnoreCase(user.getName(), kw)
                    || StringUtil.containsIgnoreCase(user.getRolesText(), kw)) {
                list.add(user);
            }
        }
        this.userTable.setItem(list);
    }

    /**
     * 按关键字过滤角色并保持选中角色
     *
     * @param selectedRoleName 需要保持选中的角色名（可为null）
     */
    private void filterRoles(String selectedRoleName) {
        String kw = this.roleSearch.getText();
        List<ShellEtcdRole> list = new ArrayList<>();
        for (ShellEtcdRole role : this.allRoles) {
            if (StringUtil.isBlank(kw) || StringUtil.containsIgnoreCase(role.getName(), kw)) {
                list.add(role);
            }
        }
        this.roleTable.setItem(list);
        ShellEtcdRole selected = null;
        for (ShellEtcdRole role : list) {
            if (StringUtil.equals(role.getName(), selectedRoleName)) {
                selected = role;
                break;
            }
        }
        if (selected == null && !list.isEmpty()) {
            selected = list.get(0);
        }
        if (selected != null) {
            this.roleTable.getSelectionModel().select(selected);
        }
        this.showPermissions(selected);
    }

    /**
     * 展示角色权限
     *
     * @param role 角色（可为null）
     */
    private void showPermissions(ShellEtcdRole role) {
        this.selectedRole = role;
        List<ShellEtcdPermission> permissions = role == null ? new ArrayList<>() : new ArrayList<>(role.getPermissions());
        this.permTable.setItem(permissions);
        boolean builtin = role != null && role.isBuiltin();
        // 内置root角色为隐式全部键权限，保留按钮但禁用授权/撤销
        this.permTable.setBuiltinRole(builtin);
        this.updatePermButtons();
    }

    /**
     * 更新用户工具栏按钮状态
     */
    private void updateUserButtons() {
        boolean readonly = this.isReadonly();
        boolean none = this.userTable.getSelectedItem() == null;
        if (none) {
            this.copyUserGlyph.disable();
        } else {
            this.copyUserGlyph.enable();
        }
        if (readonly || none) {
            this.deleteUserGlyph.disable();
            this.rolesUserGlyph.disable();
            this.passwordUserGlyph.disable();
        } else {
            this.deleteUserGlyph.enable();
            this.rolesUserGlyph.enable();
            this.passwordUserGlyph.enable();
        }
    }

    /**
     * 更新权限工具栏按钮状态
     */
    private void updatePermButtons() {
        boolean editable = !this.isReadonly() && this.selectedRole != null && !this.selectedRole.isBuiltin();
        if (editable) {
            this.grantPermGlyph.enable();
        } else {
            this.grantPermGlyph.disable();
        }
        if (editable && this.permTable.getSelectedItem() != null) {
            this.revokePermGlyph.enable();
        } else {
            this.revokePermGlyph.disable();
        }
    }

    /**
     * 后台执行认证操作，成功后提示并刷新
     *
     * @param operation    操作
     * @param successToast 成功提示（可为null）
     */
    private void submitOperation(Runnable operation, String successToast) {
        BackgroundService.submit(() -> {
            try {
                operation.run();
                FXUtil.runLater(() -> {
                    if (successToast != null) {
                        MessageBox.okToast(successToast, this.getWindow());
                    }
                    this.reloadAsync();
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 新增用户
     */
    @FXML
    private void addUser() {
        if (this.checkReadonly()) {
            return;
        }
        StageAdapter adapter = ShellEtcdViewFactory.addUser(this.client, this.allRoles);
        if (adapter != null && adapter.getProp("changed") != null) {
            MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            this.reloadAsync();
        }
    }

    /**
     * 用户角色授权（工具栏）
     */
    @FXML
    private void manageRoles() {
        ShellEtcdUser user = this.userTable.getSelectedItem();
        if (user != null) {
            this.doManageRoles(user);
        }
    }

    /**
     * 用户角色授权
     *
     * @param user 用户
     */
    private void doManageRoles(ShellEtcdUser user) {
        if (user == null || this.checkReadonly()) {
            return;
        }
        StageAdapter adapter = ShellEtcdViewFactory.manageUserRoles(this.client, user, this.allRoles);
        if (adapter != null && adapter.getProp("changed") != null) {
            MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            this.reloadAsync();
        }
    }

    /**
     * 修改用户密码（工具栏）
     */
    @FXML
    private void changePassword() {
        ShellEtcdUser user = this.userTable.getSelectedItem();
        if (user != null) {
            this.doChangePassword(user);
        }
    }

    /**
     * 修改用户密码
     *
     * @param user 用户
     */
    private void doChangePassword(ShellEtcdUser user) {
        if (user == null || this.checkReadonly()) {
            return;
        }
        StageAdapter adapter = ShellEtcdViewFactory.changeUserPassword(this.client, user);
        if (adapter != null && adapter.getProp("changed") != null) {
            MessageBox.okToast(ShellI18nHelper.etcdPasswordChanged(), this.getWindow());
            this.reloadAsync();
        }
    }

    /**
     * 删除用户（工具栏）
     */
    @FXML
    private void deleteUser() {
        ShellEtcdUser user = this.userTable.getSelectedItem();
        if (user != null) {
            this.doDeleteUser(user);
        }
    }

    /**
     * 删除用户
     *
     * @param user 用户
     */
    private void doDeleteUser(ShellEtcdUser user) {
        if (user == null || this.checkReadonly()) {
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.etcdDeleteUserConfirm(user.getName()), this.getWindow())) {
            return;
        }
        this.submitOperation(() -> this.client.userDelete(user.getName()), I18nHelper.operationSuccess());
    }

    /**
     * 复制选中用户
     */
    @FXML
    private void copyUser() {
        this.userTable.copySelected();
    }

    /**
     * 新增角色
     */
    @FXML
    private void addRole() {
        if (this.checkReadonly()) {
            return;
        }
        List<String> roleNames = new ArrayList<>();
        for (ShellEtcdRole role : this.allRoles) {
            roleNames.add(role.getName());
        }
        StageAdapter adapter = ShellEtcdViewFactory.addRole(this.client, roleNames);
        if (adapter != null && adapter.getProp("changed") != null) {
            MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            this.reloadAsync();
        }
    }

    /**
     * 删除角色（工具栏）
     */
    @FXML
    private void deleteRole() {
        ShellEtcdRole role = this.roleTable.getSelectedItem();
        if (role != null) {
            this.doDeleteRole(role);
        }
    }

    /**
     * 删除角色
     *
     * @param role 角色
     */
    private void doDeleteRole(ShellEtcdRole role) {
        if (role == null || this.checkReadonly()) {
            return;
        }
        if (role.isBuiltin()) {
            MessageBox.warn(ShellI18nHelper.etcdRoleBuiltinTip(), this.getWindow());
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.etcdDeleteRoleConfirm(role.getName()), this.getWindow())) {
            return;
        }
        this.submitOperation(() -> this.client.roleDelete(role.getName()), I18nHelper.operationSuccess());
    }

    /**
     * 授予角色权限
     */
    @FXML
    private void grantPermission() {
        if (this.checkReadonly()) {
            return;
        }
        ShellEtcdRole role = this.selectedRole;
        if (role == null) {
            return;
        }
        if (role.isBuiltin()) {
            MessageBox.warn(ShellI18nHelper.etcdRoleBuiltinTip(), this.getWindow());
            return;
        }
        StageAdapter adapter = ShellEtcdViewFactory.grantPermission(this.client, role.getName());
        if (adapter != null && adapter.getProp("changed") != null) {
            MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            this.reloadAsync();
        }
    }

    /**
     * 撤销选中的角色权限
     */
    @FXML
    private void revokePermission() {
        this.doRevokePermission(this.permTable.getSelectedItem());
    }

    /**
     * 撤销角色权限
     *
     * @param permission 权限
     */
    private void doRevokePermission(ShellEtcdPermission permission) {
        if (permission == null || this.checkReadonly()) {
            return;
        }
        ShellEtcdRole role = this.selectedRole;
        if (role == null) {
            return;
        }
        if (role.isBuiltin()) {
            MessageBox.warn(ShellI18nHelper.etcdRoleBuiltinTip(), this.getWindow());
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.etcdPermRevokeConfirm(role.getName(), permission.summary()), this.getWindow())) {
            return;
        }
        this.submitOperation(() -> this.client.roleRevokePermission(role.getName(), permission.getKeyBytes(), permission.getRangeEndBytes()),
                I18nHelper.operationSuccess());
    }
}