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
import cn.oyzh.fx.plus.gui.text.field.DisabledTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * etcd角色授予权限业务
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcd/auth/shellEtcdPermissionAdd.fxml"
)
public class ShellEtcdPermissionAddController extends StageController {

    /**
     * 角色
     */
    @FXML
    private DisabledTextField role;

    /**
     * 权限类型
     */
    @FXML
    private FXComboBox<String> permType;

    /**
     * 键类型
     */
    @FXML
    private FXComboBox<String> keyType;

    /**
     * 键
     */
    @FXML
    private ClearableTextField key;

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
     * 角色名
     */
    private String roleName;

    /**
     * 授予权限
     */
    @FXML
    private void grantPermission() {
        try {
            String keyType = this.selectedKeyType();
            String key = this.key.getText() == null ? "" : this.key.getText().trim();
            if (!ShellEtcdPermission.KEY_ALL.equals(keyType) && StringUtil.isBlank(key)) {
                MessageBox.tipMsg(ShellI18nHelper.etcdPermKeyEmpty(), this.key);
                return;
            }
            String permType = this.selectedPermType();
            if (ShellEtcdPermission.KEY_ALL.equals(keyType)) {
                this.client.roleGrantPermission(this.roleName, new byte[]{0}, new byte[]{0}, permType);
            } else {
                this.client.roleGrantPermission(this.roleName, key, ShellEtcdPermission.KEY_PREFIX.equals(keyType), permType);
            }
            this.setProp("changed", true);
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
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
     * 刷新生效范围预览
     */
    private void updatePreview() {
        if (this.preview == null || this.permType == null || this.key == null || this.keyType == null) {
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
        ShellEtcdPermission permission = new ShellEtcdPermission();
        permission.setPermType(this.selectedPermType());
        byte[] keyBytes = ShellEtcdUtil.bytes(key);
        permission.setKey(keyBytes);
        permission.setRangeEnd(ShellEtcdPermission.KEY_PREFIX.equals(keyType) ? ShellEtcdUtil.prefixEnd(keyBytes) : new byte[0]);
        this.preview.setText(ShellI18nHelper.etcdPermPreview(permission.getRangeText()));
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.key.addTextChangeListener((observable, oldValue, newValue) -> this.updatePreview());
        this.keyType.selectedItemChanged((observable, oldValue, newValue) -> this.updatePreview());
        this.permType.selectedItemChanged((observable, oldValue, newValue) -> this.updatePreview());
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.client = this.getProp("client");
        this.roleName = this.getProp("role");
        this.role.setText(this.roleName);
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
        return ShellI18nHelper.etcdPermGrantTitle();
    }
}