package cn.oyzh.easyshell.controller.etcdv3.auth;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Permission;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * etcdv3新增角色业务
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcdv3/auth/shellEtcdV3RoleAdd.fxml"
)
/**
 * Etcd V 3 Role Add 控制器。
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3RoleAddController extends StageController {

    /**
     * 角色名
     */
    @FXML
    private ClearableTextField role;

    /**
     * 初始权限键
     */
    @FXML
    private ClearableTextField key;

    /**
     * 键类型
     */
    @FXML
    private FXComboBox<String> keyType;

    /**
     * 权限类型
     */
    @FXML
    private FXComboBox<String> permType;

    /**
     * 生效范围预览
     */
    @FXML
    private FXLabel preview;

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 已有角色名
     */
    private List<String> roleNames;

    /**
     * 新增角色（可同时授予初始权限）
     */
    @FXML
    private void addRole() {
        String roleName = this.role.getText() == null ? "" : this.role.getText().trim();
        if (StringUtil.isBlank(roleName)) {
            MessageBox.tipMsg(I18nHelper.nameCanNotEmpty(), this.role);
            return;
        }
        if (this.roleNames != null && this.roleNames.contains(roleName)) {
            MessageBox.warn(ShellI18nHelper.etcdv3RoleExists(roleName), this.getWindow());
            return;
        }
        String key = this.key.getText() == null ? "" : this.key.getText().trim();
        String keyType = this.selectedKeyType();
        String permType = this.selectedPermType();
        // 键类型为所有Key时直接授予全部键权限，其余情况填写了键才授予初始权限
        boolean grantPermission = ShellEtcdV3Permission.KEY_ALL.equals(keyType) || StringUtil.isNotBlank(key);
        try {
            this.client.roleAdd(roleName);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
            return;
        }
        if (grantPermission) {
            try {
                if (ShellEtcdV3Permission.KEY_ALL.equals(keyType)) {
                    this.client.roleGrantPermission(roleName, new byte[]{0}, new byte[]{0}, permType);
                } else {
                    this.client.roleGrantPermission(roleName, key, ShellEtcdV3Permission.KEY_PREFIX.equals(keyType), permType);
                }
            } catch (Exception ex) {
                // 角色已创建成功，刷新列表并提示权限授予失败
                this.setProp("role", roleName);
                this.setProp("changed", true);
                MessageBox.exception(ex, this.getWindow());
                this.closeWindow();
                return;
            }
        }
        this.setProp("role", roleName);
        this.setProp("changed", true);
        this.closeWindow();
    }

    /**
     * 获取选中的键类型
     *
     * @return 键类型
     */
    private String selectedKeyType() {
        int index = this.keyType.getSelectionModel().getSelectedIndex();
        String[] types = ShellEtcdV3Permission.keyTypes();
        return index >= 0 && index < types.length ? types[index] : ShellEtcdV3Permission.KEY_EXACT;
    }

    /**
     * 获取选中的权限类型
     *
     * @return 权限类型
     */
    private String selectedPermType() {
        int index = this.permType.getSelectionModel().getSelectedIndex();
        String[] types = ShellEtcdV3Permission.types();
        return index >= 0 && index < types.length ? types[index] : ShellEtcdV3Permission.READWRITE;
    }

    /**
     * 刷新初始权限范围预览
     */
    private void updatePreview() {
        if (this.preview == null || this.key == null || this.keyType == null) {
            return;
        }
        String keyType = this.selectedKeyType();
        this.key.setDisable(ShellEtcdV3Permission.KEY_ALL.equals(keyType));
        if (ShellEtcdV3Permission.KEY_ALL.equals(keyType)) {
            this.preview.setText(ShellI18nHelper.etcdv3PermPreview(ShellI18nHelper.etcdv3PermAllKeys()));
            return;
        }
        String key = this.key.getText() == null ? "" : this.key.getText().trim();
        if (StringUtil.isBlank(key)) {
            this.preview.setText(ShellI18nHelper.etcdv3PermPreview("-"));
            return;
        }
        byte[] keyBytes = ShellEtcdV3Util.bytes(key);
        ShellEtcdV3Permission permission = new ShellEtcdV3Permission();
        permission.setPermType(this.selectedPermType());
        permission.setKey(keyBytes);
        permission.setRangeEnd(ShellEtcdV3Permission.KEY_PREFIX.equals(keyType) ? ShellEtcdV3Util.prefixEnd(keyBytes) : new byte[0]);
        this.preview.setText(ShellI18nHelper.etcdv3PermPreview(permission.getRangeText()));
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.key.addTextChangeListener((observable, oldValue, newValue) -> this.updatePreview());
        this.keyType.selectedItemChanged((observable, oldValue, newValue) -> this.updatePreview());
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.client = this.getProp("client");
        this.roleNames = this.getProp("roleNames");
        this.permType.addItems(ShellEtcdV3Permission.typeLabels());
        this.permType.value(ShellEtcdV3Permission.typeLabels()[0]);
        this.keyType.addItems(ShellEtcdV3Permission.keyTypeLabels());
        this.keyType.value(ShellEtcdV3Permission.keyTypeLabel(ShellEtcdV3Permission.KEY_EXACT));
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        this.updatePreview();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.etcdv3RoleCreateTitle();
    }
}