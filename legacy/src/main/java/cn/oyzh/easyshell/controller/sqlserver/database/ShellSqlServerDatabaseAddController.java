// package cn.oyzh.easyshell.controller.sqlserver.database;
//
// import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerDatabase;
// import cn.oyzh.easyshell.trees.sqlserver.root.ShellSqlServerRootTreeItem;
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
//  * 添加SqlServer库业务
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// @StageAttribute(
//         stageStyle = FXStageStyle.EXTENDED,
//         modality = Modality.APPLICATION_MODAL,
//         value = FXConst.FXML_PATH + "sqlserver/database/shellSqlServerDatabaseAdd.fxml"
// )
// public class ShellSqlServerDatabaseAddController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ClearableTextField name;
//
//     /**
//      * 排序规则
//      */
//     @FXML
//     private ClearableTextField collation;
//
//     /**
//      * 连接节点
//      */
//     private ShellSqlServerRootTreeItem connectItem;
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
//             SqlServerDatabase database = new SqlServerDatabase();
//             database.setName(dbName);
//             database.setCollation(this.collation.getText());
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
