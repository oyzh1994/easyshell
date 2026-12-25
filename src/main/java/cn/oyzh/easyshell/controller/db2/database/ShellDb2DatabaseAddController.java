// package cn.oyzh.easyshell.controller.db2.database;
//
// import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
// import cn.oyzh.easyshell.db2.object.Db2Database;
// import cn.oyzh.easyshell.trees.db2.root.ShellDb2RootTreeItem;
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
//  * 添加Db2库业务
//  * <p>
//  * DB2 的 CREATE DATABASE 只能在实例级通过命令行执行，此页面保留入口，操作时会给出明确的提示。
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// @StageAttribute(
//         stageStyle = FXStageStyle.EXTENDED,
//         modality = Modality.APPLICATION_MODAL,
//         value = FXConst.FXML_PATH + "db2/database/shellDb2DatabaseAdd.fxml"
// )
// public class ShellDb2DatabaseAddController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ClearableTextField name;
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
//     private ShellDb2RootTreeItem connectItem;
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
//             Db2Database database = new Db2Database();
//             database.setName(dbName);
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
