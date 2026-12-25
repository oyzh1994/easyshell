// package cn.oyzh.easyshell.controller.db2.database;
//
// import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
// import cn.oyzh.easyshell.db2.object.Db2Database;
// import cn.oyzh.easyshell.trees.db2.database.ShellDb2DatabaseTreeItem;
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
//  * 编辑Db2库业务
//  * <p>
//  * DB2 的库属性在创建后不可修改，重命名与删除同样属于实例级操作，此页面保留入口，
//  * 操作时会给出明确的提示。
//  *
//  * @author oyzh
//  * @since 2026-12-03
//  */
// @StageAttribute(
//         stageStyle = FXStageStyle.EXTENDED,
//         modality = Modality.APPLICATION_MODAL,
//         value = FXConst.FXML_PATH + "db2/database/shellDb2DatabaseUpdate.fxml"
// )
// public class ShellDb2DatabaseUpdateController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ReadOnlyTextField name;
//
//     /**
//      * 注释
//      */
//     @FXML
//     private ReadOnlyTextField comment;
//
//     /**
//      * 库对象
//      */
//     private Db2Database database;
//
//     /**
//      * 数据库节点
//      */
//     private ShellDb2DatabaseTreeItem dbItem;
//
//     /**
//      * 编辑库
//      */
//     @FXML
//     private void save() {
//         try {
//             Db2Database database = new Db2Database();
//             database.setName(this.database.getName());
//             // 保留原始快照，便于增量生成修改语句
//             database.originalData().putAll(this.database.originalData());
//             database.setOriginalName(this.database.originalName());
//             // 修改库
//             if (this.dbItem.alterDatabase(database)) {
//                 // 回写最新数据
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
