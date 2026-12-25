// 已停用：H2 函数/过程设计页已由 tabs/db/routine 下的公共设计页取代。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
//
// package cn.oyzh.easyshell.tabs.h2.function;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.h2.object.H2Routine;
// import cn.oyzh.easyshell.tabs.h2.ShellH2BaseTab;
// import cn.oyzh.easyshell.trees.h2.function.ShellH2FunctionsTreeItem;
// import cn.oyzh.easyshell.trees.h2.function.ShellH2RoutinesTreeItem;
// import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.FunctionSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
//
// /**
//  * H2 函数设计标签页。
//  *
//  * @since 2026-11-29
//  */
// public class ShellH2FunctionDesignTab extends ShellH2BaseTab {
//
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "h2/function/shellH2FunctionDesignTab.fxml";
//     }
//
//     @Override
//     public void flushGraphic() {
//         SVGGlyph graphic = (SVGGlyph) this.getGraphic();
//         if (graphic == null) {
//             graphic = new FunctionSVGGlyph();
//             graphic.setCursor(Cursor.DEFAULT);
//             this.setGraphic(graphic);
//         }
//     }
//
//     @Override
//     public void flushTitle() {
//         String name = this.functionName();
//         if (StringUtil.isBlank(name)) {
//             name = this.controller().isProcedure()
//                     ? I18nHelper.unnamedProcedure() : I18nHelper.unnamedFunction();
//         }
//         String title = name + "@" + this.schema() + "(" + this.connectName() + ")";
//         this.text(this.isUnsaved() ? "* " + title : title);
//     }
//
//     /**
//      * 初始化
//      *
//      * @param function 参数
//      * @param group 组
//      */
//     public void init(H2Routine function, ShellH2RoutinesTreeItem group) {
//         this.controller().init(function, group);
//         this.flush();
//     }
//
//     /** 重命名后原地刷新（不关闭 tab）。 */
//     public void reloadRenamed(String newName) {
//         this.controller().reloadRenamed(newName);
//         this.flush();
//     }
//
//     /**
//      * 获取function名称
//      *
//      * @return 结果字符串
//      */
//     public String functionName() {
//         return this.controller().functionName();
//     }
//
//     /**
//      * 获取原始值名称
//      *
//      * @return 结果字符串
//      */
//     public String originalName() {
//         return this.controller().originalName();
//     }
//
//     /**
//      * 判断是否为New数据
//      *
//      * @return 是否满足条件
//      */
//     public boolean isNewData() {
//         return this.controller().isNewData();
//     }
//
//     /**
//      * 判断是否为Procedure
//      *
//      * @return 是否满足条件
//      */
//     public boolean isProcedure() {
//         return this.controller().isProcedure();
//     }
//
//     /**
//      * 判断是否为Unsaved
//      *
//      * @return 是否满足条件
//      */
//     public boolean isUnsaved() {
//         return this.controller().isUnsaved();
//     }
//
//     /**
//      * 获取schema
//      *
//      * @return 结果字符串
//      */
//     public String schema() {
//         return this.controller().schema();
//     }
//
//     @Override
//     public ShellH2RootTreeItem dbItem() {
//         return this.controller().getDbItem();
//     }
//
//     @Override
//     public ShellH2FunctionDesignTabController controller() {
//         return (ShellH2FunctionDesignTabController) super.controller();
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
