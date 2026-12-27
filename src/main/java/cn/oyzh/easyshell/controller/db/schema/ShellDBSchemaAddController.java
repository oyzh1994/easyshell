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
 * 统一新增模式页面。
 * <p>按 {@link DBClient} 暴露的方言能力动态展示模式用户密码、模式所有者等属性，
 * 替代各方言独立的模式新增页面。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "db/schema/shellDBSchemaAdd.fxml"
)
/**
 * DB Schema Add 控制器。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellDBSchemaAddController extends StageController {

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

    private ShellDBTreeItem<?, ?> connectItem;

    private DBClient client;

    /**
     * 添加模式
     */
    @FXML
    private void add() {
        try {
            // 检查模式名称
            if (!this.name.validate()) {
                return;
            }
            String schemaName = this.name.getTextTrim();
            if (StringUtil.isBlank(schemaName)) {
                MessageBox.warn(I18nHelper.pleaseInputName(), this.getWindow());
                return;
            }
            // 检查模式是否存在
            if (this.client.existSchema(this.connectItem.dbName(), schemaName)) {
                MessageBox.warn(ShellI18nHelper.alreadyExists(schemaName), this.getWindow());
                return;
            }
            DBSchema schema = this.client.newSchema();
            if (schema == null) {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                return;
            }
            schema.setName(schemaName);
            String dbName = this.connectItem.dbName();
            if (StringUtil.isNotBlank(dbName)) {
                schema.setDbName(dbName);
            }
            // 模式密码
            if (this.client.supportSchemaPassword()) {
                if (!this.password.validate()) {
                    return;
                }
                schema.setPassword(this.password.getPassword());
            }
            this.client.createSchema(schema);
            this.setProp("databaseName", schemaName);
            this.setProp("schemaName", schemaName);
            ShellDBSchemaEventUtil.schemaAdded(this.connectItem, schema);
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.addSchema();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        Object item = this.getProp("dbItem");
        if (item == null) {
            item = this.getProp("connectItem");
        }
        this.connectItem = (ShellDBTreeItem<?, ?>) item;
        this.client = this.connectItem.client();

        // 模式密码
        if (this.client.supportSchemaPassword()) {
            this.passwordBox.setManaged(true);
            this.passwordBox.setVisible(true);
        }
        // 模式所有者
        if (this.client.supportSchemaOwner()) {
            this.ownerBox.setManaged(true);
            this.ownerBox.setVisible(true);
            this.owner.setText(StringUtil.blankToDefault(this.client.schemaDefaultOwner(), ""));
        }

        super.onWindowShown(event);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }
}