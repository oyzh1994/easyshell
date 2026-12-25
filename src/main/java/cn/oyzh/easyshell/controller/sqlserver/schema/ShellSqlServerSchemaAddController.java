// package cn.oyzh.easyshell.controller.sqlserver.schema;
//
// import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaEventUtil;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerSchema;
// import cn.oyzh.easyshell.trees.sqlserver.database.ShellSqlServerDatabaseTreeItem;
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
//         value = FXConst.FXML_PATH + "sqlserver/schema/shellSqlServerSchemaAdd.fxml"
// )
// public class ShellSqlServerSchemaAddController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ClearableTextField name;
//
//     /**
//      * db连接节点
//      */
//     private ShellSqlServerDatabaseTreeItem dbItem;
//
//     /**
//      * 添加db库
//      */
//     @FXML
//     private void add() {
//         try {
//             // 检查库名称
//             if (!this.name.validate()) {
//                 return;
//             }
//             // 检查字段是否存在
//             String dbName = this.name.getText();
//             if (this.dbItem.existSchema(dbName)) {
//                 MessageBox.warn(ShellI18nHelper.databaseAlreadyExists(dbName), this.getWindow());
//                 return;
//             }
//             SqlServerSchema schema = new SqlServerSchema();
//             schema.setName(dbName);
//             this.dbItem.createSchema(schema);
//             this.setProp("schemaName", dbName);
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
