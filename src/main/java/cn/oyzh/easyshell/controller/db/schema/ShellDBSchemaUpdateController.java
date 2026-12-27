package cn.oyzh.easyshell.controller.db.schema;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaEventUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * 统一编辑模式页面。
 * <p>按 {@link DBClient} 暴露的方言能力动态展示模式名称、模式用户密码、模式所有者等属性；
 * 仅提交发生变更的能力项。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "db/schema/shellDBSchemaUpdate.fxml"
)
/**
 * DB Schema Update 控制器。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellDBSchemaUpdateController extends StageController {

    @FXML
    private ClearableTextField name;

    @FXML
    private FXVBox passwordBox;

    @FXML
    private FXVBox ownerBox;

    @FXML
    private PasswordTextField password;

    @FXML
    private ReadOnlyTextField owner;

    private DBSchema schema;

    private ShellDBTreeItem<?, ?> dbItem;

    private DBClient client;

    /**
     * 保存模式
     */
    @FXML
    private void save() {
        try {
            String oldName = this.schema.getName();
            String newName = oldName;
            boolean rename = false;
            if (this.client.supportSchemaRename()) {
                if (!this.name.validate()) {
                    return;
                }
                newName = this.name.getTextTrim();
                if (StringUtil.isBlank(newName)) {
                    MessageBox.warn(I18nHelper.pleaseInputName(), this.getWindow());
                    return;
                }
                if (!StringUtil.equalsIgnoreCase(newName, oldName)) {
                    if (this.client.existSchema(this.dbItem.dbName(), newName)) {
                        MessageBox.warn(ShellI18nHelper.alreadyExists(newName), this.getWindow());
                        return;
                    }
                    rename = true;
                } else {
                    newName = oldName;
                }
            }
            String newPassword = null;
            if (this.client.supportSchemaPassword()) {
                String text = this.password.getPassword();
                if (StringUtil.isNotBlank(text)) {
                    newPassword = text;
                }
            }
            // 无变更
            if (!rename && newPassword == null) {
                this.closeWindow();
                return;
            }
            DBSchema target = this.client.newSchema();
            if (target == null) {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                return;
            }
            target.setName(newName);
            target.setOriginalName(oldName);
            String dbName = StringUtil.isBlank(this.schema.getDbName()) ? this.dbItem.dbName() : this.schema.getDbName();
            if (StringUtil.isNotBlank(dbName)) {
                target.setDbName(dbName);
            }
            if (newPassword != null) {
                target.setPassword(newPassword);
            }
            if (this.client.alterSchema(target)) {
                if (rename) {
                    // 同步节点对象名称
                    this.schema.setName(newName);
                    if (newPassword != null) {
                        this.schema.setPassword(newPassword);
                    }
                    this.schema.commitCurrentData();
                    this.dbItem.schemaRenamed(oldName, newName);
                    this.setProp("schemaName", newName);
                    this.setProp("oldSchemaName", oldName);
                    ShellDBSchemaEventUtil.schemaUpdated(this.dbItem, target);
                } else if (newPassword != null) {
                    this.schema.setPassword(newPassword);
                    ShellDBSchemaEventUtil.schemaUpdated(this.dbItem, target);
                }
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.updateSchema();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.schema = this.getProp("database");
        Object item = this.getProp("dbItem");
        if (item == null) {
            item = this.getProp("connectItem");
        }
        this.dbItem = (ShellDBTreeItem<?, ?>) item;
        this.client = this.dbItem.client();

        // 模式名称
        this.name.setText(this.schema.getName());
        if (!this.client.supportSchemaRename()) {
            this.name.setDisable(true);
        }
        // 模式密码
        if (this.client.supportSchemaPassword()) {
            this.passwordBox.setManaged(true);
            this.passwordBox.setVisible(true);
        }
        // 模式所有者
        if (this.client.supportSchemaOwner()) {
            this.ownerBox.setManaged(true);
            this.ownerBox.setVisible(true);
            String owner = StringUtil.blankToDefault(this.schema.getOwner(), this.client.schemaDefaultOwner());
            this.owner.setText(StringUtil.blankToDefault(owner, ""));
        }

        super.onWindowShown(event);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }
}