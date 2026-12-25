// package cn.oyzh.easyshell.controller.postgresql.database;
//
// import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
// import cn.oyzh.easyshell.postgresql.object.PostgresqlDatabase;
// import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
// import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
// import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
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
//  * 编辑PostgreSQL库业务
//  *
//  * @author oyzh
//  * @since 2026-12-03
//  */
// @StageAttribute(
//         stageStyle = FXStageStyle.EXTENDED,
//         modality = Modality.APPLICATION_MODAL,
//         value = FXConst.FXML_PATH + "postgresql/database/shellPostgresqlDatabaseUpdate.fxml"
// )
// public class ShellPostgresqlDatabaseUpdateController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ReadOnlyTextField name;
//
//     /**
//      * 所有者
//      */
//     @FXML
//     private ClearableTextField owner;
//
//     /**
//      * 编码
//      */
//     @FXML
//     private ReadOnlyTextField encoding;
//
//     /**
//      * 注释
//      */
//     @FXML
//     private ClearableTextField comment;
//
//     /**
//      * 库对象
//      */
//     private PostgresqlDatabase database;
//
//     /**
//      * 数据库节点
//      */
//     private ShellPostgresqlDatabaseTreeItem dbItem;
//
//     /**
//      * 编辑库
//      */
//     @FXML
//     private void save() {
//         try {
//             PostgresqlDatabase database = new PostgresqlDatabase();
//             database.setName(this.database.getName());
//             // 保留原始快照，便于增量生成修改语句
//             database.originalData().putAll(this.database.originalData());
//             database.setOriginalName(this.database.originalName());
//             database.setOwner(this.owner.getText());
//             database.setComment(this.comment.getText());
//             // 修改库
//             if (this.dbItem.alterDatabase(database)) {
//                 // 回写最新数据
//                 this.database.setOwner(database.getOwner());
//                 this.database.setComment(database.getComment());
//                 this.database.commitCurrentData();
//                 ShellDBDatabaseEventUtil.databaseUpdated(this.dbItem, this.database);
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
//         this.database = this.getProp("database");
//         this.dbItem = this.getProp("dbItem");
//         // 库名
//         this.name.setText(this.database.getName());
//         // 所有者
//         this.owner.setText(this.database.getOwner());
//         // 编码
//         this.encoding.setText(this.database.getEncoding());
//         // 注释
//         this.comment.setText(this.database.getComment());
//         super.onWindowShown(event);
//         this.stage.switchOnTab();
//         this.stage.hideOnEscape();
//     }
//
//     @Override
//     public String getViewTitle() {
//         return I18nHelper.updateDatabase();
//     }
// }
