// package cn.oyzh.easyshell.controller.db2.schema;
//
// import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaEventUtil;
// import cn.oyzh.easyshell.db2.object.Db2Schema;
// import cn.oyzh.easyshell.trees.db2.database.ShellDb2DatabaseTreeItem;
// import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
// import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.controller.StageController;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.window.FXStageStyle;
// import cn.oyzh.fx.plus.window.StageAttribute;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.fxml.FXML;
// import javafx.stage.Modality;
// import javafx.stage.WindowEvent;
//
// /**
//  * 添加db库业务
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// @StageAttribute(
//         stageStyle = FXStageStyle.EXTENDED,
//         modality = Modality.APPLICATION_MODAL,
//         value = FXConst.FXML_PATH + "db2/schema/shellDb2SchemaAdd.fxml"
// )
// public class ShellDb2SchemaAddController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ClearableTextField name;
//
//     /** 用户密码 */
//     @FXML
//     private PasswordTextField password;
//
//     /**
//      * db连接节点
//      */
//     private ShellDb2DatabaseTreeItem dbItem;
//
//     /**
//      * 添加模式
//      */
//     @FXML
//     private void add() {
//         try {
//             // 检查表单
//             if (!this.name.validate() || !this.password.validate()) {
//                 return;
//             }
//             // 检查模式是否存在
//             String schemaName = this.name.getText();
//             if (this.dbItem.existSchema(schemaName)) {
//                 MessageBox.warn(ShellI18nHelper.databaseAlreadyExists(schemaName), this.getWindow());
//                 return;
//             }
//             Db2Schema schema = new Db2Schema();
//             schema.setName(schemaName);
//             schema.setPassword(this.password.getPassword());
//             this.dbItem.createSchema(schema);
//             this.setProp("schemaName", schemaName);
//             ShellDBSchemaEventUtil.schemaAdded(this.dbItem, schema);
//             this.closeWindow();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     @Override
//     public String getViewTitle() {
//         return I18nHelper.addSchema();
//     }
//
//     @Override
//     public void onWindowShown(WindowEvent event) {
//         this.dbItem = this.getProp("dbItem");
//         super.onWindowShown(event);
//         this.stage.switchOnTab();
//         this.stage.hideOnEscape();
//     }
// }
