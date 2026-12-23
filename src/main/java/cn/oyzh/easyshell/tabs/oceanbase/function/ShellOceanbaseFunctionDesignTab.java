// 已停用：函数/过程设计页统一到 cn.oyzh.easyshell.tabs.db.routine 下的统一页。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellFunctionTarget/ShellProcedureTarget 提供。
// package cn.oyzh.easyshell.tabs.oceanbase.function;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseFunction;
// import cn.oyzh.easyshell.tabs.oceanbase.ShellOceanbaseBaseTab;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.FunctionSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
//
// /**
//  * OceanBase 函数设计标签页
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseFunctionDesignTab extends ShellOceanbaseBaseTab {
//
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "oceanbase/function/shellOceanbaseFunctionDesignTab.fxml";
//     }
//
//     @Override
//     public void flushGraphic() {
//         FunctionSVGGlyph graphic = (FunctionSVGGlyph) this.getGraphic();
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
//             name = I18nHelper.unnamedFunction();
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
//      * 获取函数名称
//      *
//      * @return 函数名称
//      */
//     public String functionName() {
//         return this.controller().getFunction().getName();
//     }
//
//     @Override
//     public ShellOceanbaseDatabaseTreeItem dbItem() {
//         return this.controller().getDbItem();
//     }
//
//     // public String dbName() {
//     //     return this.dbItem().dbName();
//     // }
//     //
//     // public String connectName() {
//     //     return this.dbItem().connectName();
//     // }
//
//     /**
//      * 初始化
//      *
//      * @param function 函数对象
//      * @param item     数据库树节点
//      */
//     public void init(OceanbaseFunction function, ShellOceanbaseDatabaseTreeItem item) {
//         this.controller().init(function, item);
//         // 刷新tab
//         this.flush();
//     }
//
//     @Override
//     public ShellOceanbaseFunctionDesignTabController controller() {
//         return (ShellOceanbaseFunctionDesignTabController) super.controller();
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
//
