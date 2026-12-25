// package cn.oyzh.easyshell.controller.postgresql.schema;
//
// import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaEventUtil;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
// import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.controller.StageController;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.window.FXStageStyle;
// import cn.oyzh.fx.plus.window.StageAttribute;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.fxml.FXML;
// import javafx.stage.Modality;
// import javafx.stage.WindowEvent;
//
// /**
//  * 编辑db库业务
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// @StageAttribute(
//         modality = Modality.APPLICATION_MODAL,
//         stageStyle = FXStageStyle.EXTENDED,
//         value = FXConst.FXML_PATH + "postgresql/schema/shellPostgresqlSchemaUpdate.fxml"
// )
// public class ShellPostgresqlSchemaUpdateController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ClearableTextField name;
//
//     /**
//      * db模式
//      */
//     private PostgresqlSchema schema;
//
//     /**
//      * 数据库节点
//      */
//     private ShellPostgresqlDatabaseTreeItem dbItem;
//
//     /**
//      * 编辑模式
//      */
//     @FXML
//     private void save() {
//         try {
//             // 检查名称
//             if (!this.name.validate()) {
//                 return;
//             }
//             String newName = this.name.getText();
//             String oldName = this.schema.getName();
//             // 名称未变更，直接关闭
//             if (StringUtil.equals(newName, oldName)) {
//                 this.closeWindow();
//                 return;
//             }
//             // 检查模式是否存在
//             if (this.dbItem.existSchema(newName)) {
//                 MessageBox.warn(ShellI18nHelper.alreadyExists(newName), this.getWindow());
//                 return;
//             }
//             PostgresqlSchema schema = new PostgresqlSchema();
//             schema.setName(newName);
//             schema.setDbName(this.dbItem.dbName());
//             // 记录原始名称，供客户端生成重命名语句
//             schema.setOriginalName(oldName);
//             // 修改模式
//             if (this.dbItem.alterSchema(schema)) {
//                 // 同步树节点显示的名称
//                 this.schema.setName(newName);
//                 this.schema.commitCurrentData();
//                 this.dbItem.refreshSchema(newName);
//                 this.setProp("schemaName", newName);
//                 this.setProp("oldSchemaName", oldName);
//                 ShellDBSchemaEventUtil.schemaUpdated(this.dbItem, schema);
//                 this.closeWindow();
//             } else {
//                 MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     @Override
//     public void onWindowShown(WindowEvent event) {
//         this.schema = this.getProp("database");
//         this.dbItem = this.getProp("dbItem");
//         // 模式名
//         this.name.setText(this.schema.getName());
//         super.onWindowShown(event);
//         this.stage.switchOnTab();
//         this.stage.hideOnEscape();
//     }
//
//     @Override
//     public String getViewTitle() {
//         return I18nHelper.updateSchema();
//     }
// }
