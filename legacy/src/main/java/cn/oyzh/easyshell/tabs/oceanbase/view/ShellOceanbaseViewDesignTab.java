// 已停用：视图设计页统一到 cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab
// 与 cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellViewTarget 的实现提供。
// package cn.oyzh.easyshell.tabs.oceanbase.view;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseView;
// import cn.oyzh.easyshell.tabs.oceanbase.ShellOceanbaseBaseTab;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.fx.plus.glyph.svg.gui.EditSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
//
// /**
//  * OceanBase 视图设计标签页
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseViewDesignTab extends ShellOceanbaseBaseTab {
//
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "oceanbase/view/shellOceanbaseViewDesignTab.fxml";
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
//         String name = this.viewName();
//         if (StringUtil.isBlank(name)) {
//             name = I18nHelper.unnamedView();
//         }
//         // 设置提示文本
//         if (this.isUnsaved()) {
//             this.text("* " + name + "@" + this.dbName() + "(" + this.connectName() + ")");
//         } else {
//             this.text(name + "@" + this.dbName() + "(" + this.connectName() + ")");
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
//     public ShellOceanbaseDatabaseTreeItem dbItem() {
//         return this.controller().getDbItem();
//     }
//
//     /**
//      * 初始化
//      *
//      * @param view 视图对象
//      * @param item 数据库树节点
//      */
//     public void init(OceanbaseView view, ShellOceanbaseDatabaseTreeItem item) {
//         this.controller().init(view, item);
//         // 刷新tab
//         this.flush();
//     }
//
//     @Override
//     public ShellOceanbaseViewDesignTabController controller() {
//         return (ShellOceanbaseViewDesignTabController) super.controller();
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
