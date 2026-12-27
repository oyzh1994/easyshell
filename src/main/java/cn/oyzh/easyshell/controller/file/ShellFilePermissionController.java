package cn.oyzh.easyshell.controller.file;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileClient;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * shell文件权限业务
 *
 * @author oyzh
 * @since 2025-03-28
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "file/shellFilePermission.fxml"
)
/**
 * File Permission 控制器。
 *
 * @author oyzh
 * @since 2025-05-13
 */
public class ShellFilePermissionController extends StageController {

    /**
     * 远程文件
     */
    private ShellFile file;

    /**
     * ssh客户端
     */
    private ShellFileClient client;

    // /**
    //  * 文件名称
    //  */
    // @FXML
    // private ReadOnlyTextField fileName;

    /**
     * 拥有者名称
     */
    @FXML
    private ReadOnlyTextField ownerName;

    /**
     * 分组名称
     */
    @FXML
    private ReadOnlyTextField groupName;

    /**
     * 拥有者读取
     */
    @FXML
    private FXCheckBox ownerR;

    /**
     * 拥有者写入
     */
    @FXML
    private FXCheckBox ownerW;

    /**
     * 拥有者执行
     */
    @FXML
    private FXCheckBox ownerE;

    /**
     * 分组读取
     */
    @FXML
    private FXCheckBox groupsR;

    /**
     * 分组写入
     */
    @FXML
    private FXCheckBox groupsW;

    /**
     * 分组执行
     */
    @FXML
    private FXCheckBox groupsE;

    /**
     * 其他读取
     */
    @FXML
    private FXCheckBox othersR;

    /**
     * 其他写入
     */
    @FXML
    private FXCheckBox othersW;

    /**
     * 其他执行
     */
    @FXML
    private FXCheckBox othersE;

    /**
     * 包含子目录
     */
    @FXML
    private FXCheckBox includeSub;

    /**
     * 权限
     */
    @FXML
    private FXLabel perms;

    /**
     * 预览
     */
    @FXML
    private FXLabel preview;

    /**
     * 保存文件
     */
    @FXML
    private void save() {
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String perms = this.getPerms();
                int permission = ShellFileUtil.toPermissionInt(perms);
                if (this.includeSub.isSelected()) {
                    if (this.client.chmodRecursive(permission, this.file)) {
                        this.file.setPermissions(perms);
                        this.closeWindow();
                    } else {
                        MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                    }
                } else {
                    if (this.client.chmod(permission, this.file.getFilePath())) {
                        this.file.setPermissions(perms);
                        this.closeWindow();
                    } else {
                        MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                    }
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    @Override
    protected void bindListeners() {
        this.ownerR.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        this.ownerW.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        this.ownerE.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        this.groupsR.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        this.groupsW.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        this.groupsE.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        this.othersR.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        this.othersW.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        this.othersE.selectedChanged((observableValue, aBoolean, t1) -> this.flushPerms());
        super.bindListeners();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        this.file = this.getProp("file");
        this.client = this.getProp("client");
        // this.fileName.setText(this.file.getFileName());
        this.ownerName.setText(this.file.getOwner());
        this.groupName.setText(this.file.getGroup());
        if (this.file.hasOwnerReadPermission()) {
            this.ownerR.setSelected(true);
        }
        if (this.file.hasOwnerWritePermission()) {
            this.ownerW.setSelected(true);
        }
        if (this.file.hasOwnerExecutePermission()) {
            this.ownerE.setSelected(true);
        }
        if (this.file.hasGroupsReadPermission()) {
            this.groupsR.setSelected(true);
        }
        if (this.file.hasGroupsWritePermission()) {
            this.groupsW.setSelected(true);
        }
        if (this.file.hasGroupsExecutePermission()) {
            this.groupsE.setSelected(true);
        }
        if (this.file.hasOthersReadPermission()) {
            this.othersR.setSelected(true);
        }
        if (this.file.hasOthersWritePermission()) {
            this.othersW.setSelected(true);
        }
        if (this.file.hasOthersExecutePermission()) {
            this.othersE.setSelected(true);
        }
        // 目录
        if(this.file.isDirectory()){
            this.includeSub.enable();
        }
        this.appendTitle("-" + this.file.getFileName());
        this.flushPerms();
    }

    /**
     * 获取权限
     *
     * @return 权限
     */
    private String getPerms() {
        StringBuilder perms = new StringBuilder();
        if (this.ownerR.isSelected()) {
            perms.append("r");
        } else {
            perms.append("-");
        }
        if (this.ownerW.isSelected()) {
            perms.append("w");
        } else {
            perms.append("-");
        }
        if (this.ownerE.isSelected()) {
            perms.append("x");
        } else {
            perms.append("-");
        }
        if (this.groupsR.isSelected()) {
            perms.append("r");
        } else {
            perms.append("-");
        }
        if (this.groupsW.isSelected()) {
            perms.append("w");
        } else {
            perms.append("-");
        }
        if (this.groupsE.isSelected()) {
            perms.append("x");
        } else {
            perms.append("-");
        }
        if (this.othersR.isSelected()) {
            perms.append("r");
        } else {
            perms.append("-");
        }
        if (this.othersW.isSelected()) {
            perms.append("w");
        } else {
            perms.append("-");
        }
        if (this.othersE.isSelected()) {
            perms.append("x");
        } else {
            perms.append("-");
        }
        return perms.toString();
    }

    /**
     * 刷新权限
     */
    private void flushPerms() {
        String perms = this.getPerms();
        String permission = ShellFileUtil.rwxToOctal(perms);
        this.perms.setText(perms);
        this.preview.setText(permission.substring(1));
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.filePermission();
    }
}
