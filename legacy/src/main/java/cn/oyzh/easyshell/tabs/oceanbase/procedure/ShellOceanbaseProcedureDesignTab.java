// 已停用：函数/过程设计页统一到 cn.oyzh.easyshell.tabs.db.routine 下的统一页。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellFunctionTarget/ShellProcedureTarget 提供。
// package cn.oyzh.easyshell.tabs.oceanbase.procedure;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseProcedure;
// import cn.oyzh.easyshell.tabs.oceanbase.ShellOceanbaseBaseTab;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.ProcedureSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
//
// /**
//  * OceanBase 存储过程设计标签页
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseProcedureDesignTab extends ShellOceanbaseBaseTab {
//
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "oceanbase/procedure/shellOceanbaseProcedureDesignTab.fxml";
//     }
//
//     @Override
//     public void flushGraphic() {
//         ProcedureSVGGlyph graphic = (ProcedureSVGGlyph) this.getGraphic();
//         if (graphic == null) {
//             graphic = new ProcedureSVGGlyph();
//             graphic.setCursor(Cursor.DEFAULT);
//             this.setGraphic(graphic);
//         }
//     }
//
//     @Override
//     public void flushTitle() {
//         String name = this.procedureName();
//         if (StringUtil.isBlank(name)) {
//             name = I18nHelper.unnamedProcedure();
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
//      * 获取过程对象
//      *
//      * @return 过程对象
//      */
//     public OceanbaseProcedure procedure() {
//         return this.controller().getProcedure();
//     }
//
//     /**
//      * 获取过程名称
//      *
//      * @return 过程名称
//      */
//     public String procedureName() {
//         return this.procedure().getName();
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
//      * @param procedure 过程对象
//      * @param item      数据库树节点
//      */
//     public void init(OceanbaseProcedure procedure, ShellOceanbaseDatabaseTreeItem item) {
//         this.controller().init(procedure, item);
//         // 刷新tab
//         this.flush();
//     }
//
//     @Override
//     public ShellOceanbaseProcedureDesignTabController controller() {
//         return (ShellOceanbaseProcedureDesignTabController) super.controller();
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
