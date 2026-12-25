// package cn.oyzh.easyshell.controller.polardb.database;
//
// import cn.oyzh.common.thread.ThreadUtil;
// import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
// import cn.oyzh.fx.db.ui.DBCharsetComboBox;
// import cn.oyzh.easyshell.fx.polardb.ShellPolardbCollationComboBox;
// import cn.oyzh.easyshell.polardb.object.PolardbDatabase;
// import cn.oyzh.easyshell.trees.polardb.root.ShellPolardbRootTreeItem;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import cn.oyzh.fx.plus.gui.button.SubmitButton;
// import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.controller.StageController;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.util.FXUtil;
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
//  * @since 2025-11-06
//  */
// @StageAttribute(
//         stageStyle = FXStageStyle.EXTENDED,
//         modality = Modality.APPLICATION_MODAL,
//         value = FXConst.FXML_PATH + "polardb/database/shellPolardbDatabaseAdd.fxml"
// )
// public class ShellPolardbDatabaseAddController extends StageController {
//
//     /**
//      * 名称
//      */
//     @FXML
//     private ClearableTextField name;
//
//     /**
//      * 字符集
//      */
//     @FXML
//     private DBCharsetComboBox charset;
//
//     /**
//      * 排序方式
//      */
//     @FXML
//     private ShellPolardbCollationComboBox collation;
//
//     /**
//      * 提交按钮
//      */
//     @FXML
//     private SubmitButton addButton;
//
//     /**
//      * db连接节点
//      */
//     private ShellPolardbRootTreeItem connectItem;
//
//     /**
//      * 是否正在创建
//      */
//     private boolean creating;
//
//     /**
//      * 添加db库
//      */
//     @FXML
//     private void add() {
//         if (this.creating) {
//             return;
//         }
//         try {
//             // 检查库名称
//             if (!this.name.validate()) {
//                 return;
//             }
//             // 检查字段是否存在
//             String dbName = this.name.getText();
//             if (this.connectItem.existDatabase(dbName)) {
//                 MessageBox.warn(ShellI18nHelper.databaseAlreadyExists(dbName), this.getWindow());
//                 return;
//             }
//             PolardbDatabase database = new PolardbDatabase();
//             database.setName(dbName);
//             if (!this.charset.isItemEmpty()) {
//                 database.setCharset(this.charset.getSelectedItem());
//                 database.setCollation(this.collation.getSelectedItem());
//             }
//             // PolarDB-X 的建库 DDL 可能耗时数十秒，放到后台执行，避免阻塞界面
//             this.creating = true;
//             this.addButton.setDisable(true);
//             if (this.addButton.getGraphic() instanceof SVGGlyph glyph) {
//                 glyph.startWaiting();
//             }
//             ThreadUtil.startVirtual(() -> {
//                 try {
//                     this.connectItem.createDatabase(database);
//                     FXUtil.runLater(() -> {
//                         this.creating = false;
//                         ShellDBDatabaseEventUtil.databaseAdded(this.connectItem, database);
//                         this.closeWindow();
//                     });
//                 } catch (Exception ex) {
//                     FXUtil.runLater(() -> {
//                         this.resetAddState();
//                         MessageBox.exception(ex, this.getWindow());
//                     });
//                 }
//             });
//         } catch (Exception ex) {
//             this.resetAddState();
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 恢复添加按钮状态
//      */
//     private void resetAddState() {
//         this.creating = false;
//         this.addButton.setDisable(false);
//         if (this.addButton.getGraphic() instanceof SVGGlyph glyph) {
//             glyph.stopWaiting();
//         }
//     }
//
//     @Override
//     protected void bindListeners() {
//         super.bindListeners();
//         // 字符集选中事件
//         this.charset.selectedItemChanged((observable, oldValue, newValue) -> {
//             if (newValue != null) {
//                 this.collation.init(newValue, this.connectItem.client());
//                 this.collation.select(0);
//                 this.collation.enable();
//             } else {
//                 this.collation.clearItems();
//                 this.collation.disable();
//             }
//         });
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
//
//         // 初始化字符集和排序
//         this.charset.init(this.connectItem.client());
//         this.charset.enable();
//         this.collation.disable();
//
//         super.onWindowShown(event);
//         this.stage.switchOnTab();
//         this.stage.hideOnEscape();
//     }
// }
