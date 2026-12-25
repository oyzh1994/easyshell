// package cn.oyzh.easyshell.controller.opengauss.schema;
//
// import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaEventUtil;
// import cn.oyzh.easyshell.opengauss.object.OpenGaussSchema;
// import cn.oyzh.easyshell.trees.opengauss.database.ShellOpenGaussDatabaseTreeItem;
// import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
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
//         value = FXConst.FXML_PATH + "opengauss/schema/shellOpenGaussSchemaAdd.fxml"
// )
// public class ShellOpenGaussSchemaAddController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ClearableTextField name;
//
//     /**
//      * 数据库节点
//      */
//     private ShellOpenGaussDatabaseTreeItem dbItem;
//
//     /**
//      * 添加模式
//      */
//     @FXML
//     private void add() {
//         try {
//             // 检查模式名称
//             if (!this.name.validate()) {
//                 return;
//             }
//             // 检查模式是否存在
//             String schemaName = this.name.getText();
//             if (this.dbItem.existSchema(schemaName)) {
//                 MessageBox.warn(ShellI18nHelper.alreadyExists(schemaName), this.getWindow());
//                 return;
//             }
//             OpenGaussSchema schema = new OpenGaussSchema();
//             schema.setName(schemaName);
//             schema.setDbName(this.dbItem.dbName());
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
