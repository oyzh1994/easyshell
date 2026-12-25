// 已停用：函数/过程设计页统一到 cn.oyzh.easyshell.tabs.db.routine 下的统一页。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellFunctionTarget/ShellProcedureTarget 提供。
// package cn.oyzh.easyshell.tabs.sqlserver.procedure;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
// import cn.oyzh.easyshell.tabs.sqlserver.ShellSqlServerBaseTab;
// import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.ProcedureSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
//
// /**
//  * SqlServer存储过程设计标签页，负责过程信息的展示与设计维护
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellSqlServerProcedureDesignTab extends ShellSqlServerBaseTab {
//
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "sqlserver/procedure/shellSqlServerProcedureDesignTab.fxml";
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
//     public SqlServerProcedure procedure() {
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
//     public ShellSqlServerSchemaTreeItem dbItem() {
//         return this.controller().getDbItem();
//     }
//
//     /**
//      * 初始化
//      *
//      * @param procedure 查询对象
//      * @param item      db库树节点
//      */
//     public void init(SqlServerProcedure procedure, ShellSqlServerSchemaTreeItem item) {
//         this.controller().init(procedure, item);
//         // 刷新tab
//         this.flush();
//     }
//
//     @Override
//     public ShellSqlServerProcedureDesignTabController controller() {
//         return (ShellSqlServerProcedureDesignTabController) super.controller();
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
