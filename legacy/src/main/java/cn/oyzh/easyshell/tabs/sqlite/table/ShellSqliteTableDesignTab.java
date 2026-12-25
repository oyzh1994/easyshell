// 已停用：表设计页统一到 cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab
// 与 cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellTableTarget 及方言选项面板提供。
// package cn.oyzh.easyshell.tabs.sqlite.table;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
// import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteBaseTab;
// import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
// import cn.oyzh.fx.plus.glyph.svg.gui.EditSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.window.StageManager;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
//
// /**
//  * SQLite 表设计标签页
//  *
//  * @author oyzh
//  * @since 2026-11-03
//  */
// public class ShellSqliteTableDesignTab extends ShellSqliteBaseTab {
//
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "sqlite/table/shellSqliteTableDesignTab.fxml";
//     }
//
//     @Override
//     public void flushGraphic() {
//         SVGGlyph graphic = (SVGGlyph) this.getGraphic();
//         if (graphic == null) {
//             graphic = new EditSVGGlyph();
//             graphic.setCursor(Cursor.DEFAULT);
//             this.setGraphic(graphic);
//         }
//     }
//
//     @Override
//     public void flushTitle() {
//         String name = this.tableName();
//         if (StringUtil.isBlank(name)) {
//             name = I18nHelper.unnamedTable();
//         }
//         if (this.isUnsaved()) {
//             this.text("* " + name + "@" + this.dbName() + "(" + this.connectName() + ")");
//         } else {
//             this.text(name + "@" + this.dbName() + "(" + this.connectName() + ")");
//         }
//     }
//
//     /**
//      * 获取表名称
//      *
//      * @return 表名称
//      */
//     public String tableName() {
//         return this.controller().tableName();
//     }
//
//     /**
//      * 初始化
//      *
//      * @param table  表对象
//      * @param dbItem 数据库树节点
//      */
//     public void init(SQLiteTable table, ShellSqliteRootTreeItem dbItem) {
//         StageManager.showMask(this.getWindow(), () -> {
//             try {
//                 this.controller().init(table, dbItem);
//                 this.flush();
//             } catch (Exception ex) {
//                 MessageBox.exception(ex, this.getWindow());
//             }
//         });
//     }
//
//     /**
//      * 是否未保存
//      *
//      * @return 是否未保存
//      */
//     public boolean isUnsaved() {
//         return this.controller().isUnsaved();
//     }
//
//     @Override
//     protected void onTabCloseRequest(Event event) {
//         if (this.isUnsaved() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
//             event.consume();
//         } else {
//             this.closeTab();
//         }
//     }
//
//     @Override
//     public ShellSqliteTableDesignTabController controller() {
//         return (ShellSqliteTableDesignTabController) super.controller();
//     }
//
//     @Override
//     public ShellSqliteRootTreeItem dbItem() {
//         return this.controller().getDbItem();
//     }
// }
