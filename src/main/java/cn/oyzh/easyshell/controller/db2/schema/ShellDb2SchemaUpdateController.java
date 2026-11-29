package cn.oyzh.easyshell.controller.db2.schema;

import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.trees.db2.root.ShellDb2RootTreeItem;
import cn.oyzh.fx.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * 编辑db库业务
 *
 * @author oyzh
 * @since 2026-09-02
 */
@StageAttribute(
        modality = Modality.APPLICATION_MODAL,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "db2/schema/shellDb2SchemaUpdate.fxml"
)
public class ShellDb2SchemaUpdateController extends StageController {

    /**
     * 名称
     */
    @FXML
    private ReadOnlyTextField name;

    /** 新用户密码，留空则不修改 */
    @FXML
    private PasswordTextField password;

    /**
     * db模式
     */
    private Db2Schema schema;

    /**
     * db连接节点
     */
    private ShellDb2RootTreeItem connectItem;

    /**
     * 编辑db库
     */
    @FXML
    private void save() {
        try {
            Db2Schema schema = new Db2Schema();
            schema.setName(this.name.getText());
            schema.setPassword(this.password.getPassword());
            // 修改数据库
            if (this.connectItem.alterSchema(schema)) {
                ShellDb2EventUtil.schemaUpdated(this.connectItem, schema);
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.schema = this.getProp("database");
        this.connectItem = this.getProp("connectItem");
        // 数据库名
        this.name.setText(this.schema.getName());
        super.onWindowShown(event);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.updateSchema();
    }
}
