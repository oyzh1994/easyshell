// package cn.oyzh.easyshell.controller.postgresql.database;
//
// import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
// import cn.oyzh.easyshell.postgresql.object.PostgresqlDatabase;
// import cn.oyzh.easyshell.trees.postgresql.root.ShellPostgresqlRootTreeItem;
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
//  * 添加PostgreSQL库业务
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// @StageAttribute(
//         stageStyle = FXStageStyle.EXTENDED,
//         modality = Modality.APPLICATION_MODAL,
//         value = FXConst.FXML_PATH + "postgresql/database/shellPostgresqlDatabaseAdd.fxml"
// )
// public class ShellPostgresqlDatabaseAddController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ClearableTextField name;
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
//     private ClearableTextField encoding;
//
//     /**
//      * 注释
//      */
//     @FXML
//     private ClearableTextField comment;
//
//     /**
//      * 连接节点
//      */
//     private ShellPostgresqlRootTreeItem connectItem;
//
//     /**
//      * 添加库
//      */
//     @FXML
//     private void add() {
//         try {
//             // 检查库名称
//             if (!this.name.validate()) {
//                 return;
//             }
//             String dbName = this.name.getText();
//             if (this.connectItem.existDatabase(dbName)) {
//                 MessageBox.warn(ShellI18nHelper.databaseAlreadyExists(dbName), this.getWindow());
//                 return;
//             }
//             PostgresqlDatabase database = new PostgresqlDatabase();
//             database.setName(dbName);
//             database.setOwner(this.owner.getText());
//             database.setEncoding(this.encoding.getText());
//             database.setComment(this.comment.getText());
//             this.connectItem.createDatabase(database);
//             ShellDBDatabaseEventUtil.databaseAdded(this.connectItem, database);
//             this.closeWindow();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     @Override
//     public String getViewTitle() {
//         return I18nHelper.addDatabase();
//     }
//
//     @Override
//     public void onWindowShown(WindowEvent event) {
//         this.connectItem = this.getProp("connectItem");
//         super.onWindowShown(event);
//         this.stage.switchOnTab();
//         this.stage.hideOnEscape();
//     }
// }
