// 已停用：视图设计页统一到 cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab
// 与 cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellViewTarget 的实现提供。
// package cn.oyzh.easyshell.tabs.oracle.view;
// 
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.oracle.object.OracleView;
// import cn.oyzh.easyshell.tabs.oracle.ShellOracleBaseTab;
// import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
// 
// /**
//  * db视图设计tab
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOracleViewDesignTab extends ShellOracleBaseTab {
// 
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "oracle/view/shellOracleViewDesignTab.fxml";
//     }
// 
//     @Override
//     public void flushGraphic() {
//         ViewSVGGlyph graphic = (ViewSVGGlyph) this.getGraphic();
//         if (graphic == null) {
//             graphic = new ViewSVGGlyph();
//             graphic.setCursor(Cursor.DEFAULT);
//             this.setGraphic(graphic);
//         }
//     }
// 
//     @Override
//     public void flushTitle() {
//         String name = this.viewName();
//         if (StringUtil.isBlank(name)) {
//             name = I18nHelper.unnamedView();
//         }
//         // 设置提示文本
//         if (this.isUnsaved()) {
//             this.text("* " + this.schema() + "-" + name);
//         } else {
//             this.text(this.schema() + "-" + name);
//         }
//     }
// 
//     /**
//      * 获取视图名称
//      *
//      * @return 视图名称
//      */
//     public String viewName() {
//         return this.controller().viewName();
//     }
// 
//     @Override
//     public ShellOracleSchemaTreeItem dbItem() {
//         return this.controller().getDbItem();
//     }
// 
//     /**
//      * 初始化
//      *
//      * @param view 视图
//      * @param item 树键
//      */
//     public void init(OracleView view, ShellOracleSchemaTreeItem item) {
//         this.controller().init(view, item);
//         // 刷新tab
//         this.flush();
//     }
// 
//     @Override
//     public ShellOracleViewDesignTabController controller() {
//         return (ShellOracleViewDesignTabController) super.controller();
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
// }
