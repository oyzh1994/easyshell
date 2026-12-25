// 已停用：事件设计页与事件控件统一到 tabs/db/event 与 fx/db/event 下的公共实现。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellEventTarget 提供。
// package cn.oyzh.easyshell.tabs.oceanbase.event;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseEvent;
// import cn.oyzh.easyshell.tabs.oceanbase.ShellOceanbaseBaseTab;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.EventSVGGlyph;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.scene.Cursor;
//
// /**
//  * OceanBase 事件设计标签页
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseEventDesignTab extends ShellOceanbaseBaseTab {
//
//     @Override
//     protected String url() {
//         return FXConst.TAB_PATH + "oceanbase/event/shellOceanbaseEventDesignTab.fxml";
//     }
//
//     @Override
//     public void flushGraphic() {
//         SVGGlyph graphic = (SVGGlyph) this.getGraphic();
//         if (graphic == null) {
//             graphic = new EventSVGGlyph();
//             graphic.setCursor(Cursor.DEFAULT);
//             this.setGraphic(graphic);
//         }
//     }
//
//     @Override
//     public void flushTitle() {
//         String name = this.eventName();
//         if (StringUtil.isBlank(name)) {
//             name = I18nHelper.unnamedEvent();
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
//      * 获取事件对象
//      *
//      * @return 事件对象
//      */
//     public OceanbaseEvent event() {
//         return this.controller().getEvent();
//     }
//
//     /**
//      * 获取事件名称
//      *
//      * @return 事件名称
//      */
//     public String eventName() {
//         return this.event().getName();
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
//      * @param event 事件对象
//      * @param item  db库树节点
//      */
//     public void init(OceanbaseEvent event, ShellOceanbaseDatabaseTreeItem item) {
//         this.controller().init(event, item);
//         // 刷新tab
//         this.flush();
//     }
//
//     /** 重命名后原地刷新（不关闭 tab），保持位置与选中态。 */
//     public void reloadRenamed(String newName) {
//         this.controller().reloadRenamed(newName);
//         this.flush();
//     }
//
//     @Override
//     public ShellOceanbaseEventDesignTabController controller() {
//         return (ShellOceanbaseEventDesignTabController) super.controller();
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
