package cn.oyzh.easyshell.controller.etcd.auth;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdPermission;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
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
 * etcd新增角色业务
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcd/auth/shellEtcdRoleAdd.fxml"
)
public class ShellEtcdRoleAddController extends StageController {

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
     * etcd客户端
     */
    private ShellEtcdClient client;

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
            MessageBox.warn(ShellI18nHelper.etcdRoleExists(roleName), this.getWindow());
            return;
        }
        String key = this.key.getText() == null ? "" : this.key.getText().trim();
        String keyType = this.selectedKeyType();
        String permType = this.selectedPermType();
        // 键类型为所有Key时直接授予全部键权限，其余情况填写了键才授予初始权限
        boolean grantPermission = ShellEtcdPermission.KEY_ALL.equals(keyType) || StringUtil.isNotBlank(key);
        try {
            this.client.roleAdd(roleName);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
            return;
        }
        if (grantPermission) {
            try {
                if (ShellEtcdPermission.KEY_ALL.equals(keyType)) {
                    this.client.roleGrantPermission(roleName, new byte[]{0}, new byte[]{0}, permType);
                } else {
                    this.client.roleGrantPermission(roleName, key, ShellEtcdPermission.KEY_PREFIX.equals(keyType), permType);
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
        String[] types = ShellEtcdPermission.keyTypes();
        return index >= 0 && index < types.length ? types[index] : ShellEtcdPermission.KEY_EXACT;
    }

    /**
     * 获取选中的权限类型
     *
     * @return 权限类型
     */
    private String selectedPermType() {
        int index = this.permType.getSelectionModel().getSelectedIndex();
        String[] types = ShellEtcdPermission.types();
        return index >= 0 && index < types.length ? types[index] : ShellEtcdPermission.READWRITE;
    }

    /**
     * 刷新初始权限范围预览
     */
    private void updatePreview() {
        if (this.preview == null || this.key == null || this.keyType == null) {
            return;
        }
        String keyType = this.selectedKeyType();
        this.key.setDisable(ShellEtcdPermission.KEY_ALL.equals(keyType));
        if (ShellEtcdPermission.KEY_ALL.equals(keyType)) {
            this.preview.setText(ShellI18nHelper.etcdPermPreview(ShellI18nHelper.etcdPermAllKeys()));
            return;
        }
        String key = this.key.getText() == null ? "" : this.key.getText().trim();
        if (StringUtil.isBlank(key)) {
            this.preview.setText(ShellI18nHelper.etcdPermPreview("-"));
            return;
        }
        byte[] keyBytes = ShellEtcdUtil.bytes(key);
        ShellEtcdPermission permission = new ShellEtcdPermission();
        permission.setPermType(this.selectedPermType());
        permission.setKey(keyBytes);
        permission.setRangeEnd(ShellEtcdPermission.KEY_PREFIX.equals(keyType) ? ShellEtcdUtil.prefixEnd(keyBytes) : new byte[0]);
        this.preview.setText(ShellI18nHelper.etcdPermPreview(permission.getRangeText()));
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
        this.permType.addItems(ShellEtcdPermission.typeLabels());
        this.permType.value(ShellEtcdPermission.typeLabels()[0]);
        this.keyType.addItems(ShellEtcdPermission.keyTypeLabels());
        this.keyType.value(ShellEtcdPermission.keyTypeLabel(ShellEtcdPermission.KEY_EXACT));
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        this.updatePreview();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.etcdRoleCreateTitle();
    }
}