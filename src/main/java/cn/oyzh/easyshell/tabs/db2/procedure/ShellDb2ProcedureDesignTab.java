// 已停用：函数/过程设计页统一到 cn.oyzh.easyshell.tabs.db.routine 下的统一页。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellFunctionTarget/ShellProcedureTarget 提供。
// package cn.oyzh.easyshell.tabs.db2.procedure;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.db2.object.Db2Procedure;
// import cn.oyzh.easyshell.tabs.db2.ShellDb2BaseTab;
// import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
// import cn.oyzh.fx.db.routine.DBRoutineSchema;
// import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
//
// /**
//  * Db2存储过程设计标签页，负责过程信息的展示与设计维护
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDb2ProcedureDesignTab extends ShellDb2BaseTab {
//
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "db2/procedure/shellDb2ProcedureDesignTab.fxml";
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
//         } else {
//             // DB2 同名重载靠 SPECIFICNAME 区分，标题带上以区分不同 tab
//             String specificName = this.specificName();
//             if (StringUtil.isNotBlank(specificName)) {
//                 name = name + "." + specificName;
//             }
//         }
//         // 设置提示文本
//         if (this.isUnsaved()) {
//             this.text("* " + name + "@" + this.schema() + "(" + this.connectName() + ")");
//         } else {
//             this.text(name + "@" + this.schema() + "(" + this.connectName() + ")");
//         }
//     }
//
//     /**
//      * 获取过程对象
//      *
//      * @return 过程对象
//      */
//     public Db2Procedure procedure() {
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
//     /**
//      * 获取具体名称（DB2 SPECIFICNAME）
//      *
//      * @return 具体名称
//      */
//     public String specificName() {
//         return this.procedure() instanceof DBRoutineSchema routine
//                 ? routine.getSpecificName() : null;
//     }
//
//     @Override
//     public ShellDb2SchemaTreeItem dbItem() {
//         return this.controller().getDbItem();
//     }
//
//     /**
//      * 初始化
//      *
//      * @param procedure 查询对象
//      * @param item      db库树节点
//      */
//     public void init(Db2Procedure procedure, ShellDb2SchemaTreeItem item) {
//         this.controller().init(procedure, item);
//         // 刷新tab
//         this.flush();
//     }
//
//     @Override
//     public ShellDb2ProcedureDesignTabController controller() {
//         return (ShellDb2ProcedureDesignTabController) super.controller();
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