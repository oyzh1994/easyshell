// 已停用：事件节点与事件分组已由 trees/db/object/ShellDBEventTreeItem 与 trees/db/group/ShellDBEventsTreeItem 统一实现，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.oceanbase.event;
//
// import cn.oyzh.easyshell.event.db.event.ShellDBEventEventUtil;
// import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
// import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
// import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseEvent;
// import cn.oyzh.easyshell.trees.db.object.ShellDBEventTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBEventTreeItemValue;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.db.DBDialect;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.EventSVGGlyph;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
// import cn.oyzh.fx.plus.information.MessageBox;
//
// /**
//  * oceanbase事件节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseEventTreeItem extends ShellDBEventTreeItem<ShellDBEventTreeItemValue, OceanbaseEvent, ShellOceanbaseClient, ShellOceanbaseEventsTreeItem> {
//
//     /**
//      * 构造事件节点
//      *
//      * @param event    事件对象
//      * @param treeView 树视图
//      */
//     public ShellOceanbaseEventTreeItem(OceanbaseEvent event, RichTreeView treeView) {
//         super(treeView, event);
//         this.setValue(new ShellDBEventTreeItemValue(this));
//     }
//
//     /**
//      * 获取事件名称
//      *
//      * @return 事件名称
//      */
//     public String eventName() {
//         return this.objectName();
//     }
//
//     /**
//      * 获取所属数据库节点
//      *
//      * @return 数据库节点
//      */
//     @Override
//     public ShellOceanbaseDatabaseTreeItem dbItem() {
//         return this.parent().parent();
//     }
//
//     // 旧实现：已由父类 ShellDBEventTreeItem#open/#design 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    public void open() {
//     //        this.design();
//     //    }
//
//     // 旧实现：已由父类 ShellDBEventTreeItem#open/#design 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    public void design() {
//     //        ShellDBEventEventUtil.designEvent(this.value(), this.dbItem());
//     //    }
//
//     // 旧实现：已由父类 ShellDBEventTreeItem#confirmDeleteMessage 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected String confirmDeleteMessage() {
//     //        return ShellI18nHelper.confirmDeleteEvent(this.eventName());
//     //    }
//
//     @Override
//     protected void dropObject() {
//         this.dbItem().dropEvent(this.value());
//     }
//
//     // 已由父类 ShellDBEventTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onDropped() {
// //        ShellOceanbaseEventUtil.dropEvent(this);
// //    }
//
//     @Override
//     protected void renameObject(String oldName, String newName) {
//         this.dbItem().renameEvent(oldName, newName);
//     }
//
//     @Override
//     protected void setObjectName(String name) {
//         this.value().setName(name);
//     }
//
//     // 已由父类 ShellDBEventTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onRenamed(String oldName, String newName) {
// //        ShellOceanbaseEventUtil.eventRenamed(oldName, newName, this.dbItem());
// //    }
//
//     // 旧实现：遮罩已由父类 ShellDBEventTreeItem#cloneObject 统一提供，原文注释保留待清理。
// //    @Override
// //    public void cloneObject() {
// //        StageManager.showMask(this.getWindow(), this::doCloneEvent);
// //    }
//
//     /**
//      * 执行克隆事件
//      */
//     @Override
//     protected void doCloneEvent() {
//         try {
//             String cloneName = this.eventName() + DBUtil.genCloneName();
//             this.dbItem().cloneEvent(this.eventName(), cloneName);
//             OceanbaseEvent event = this.dbItem().selectEvent(cloneName);
//             this.dbItem().getEventTypeChild().addEvent(event);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     // 已由父类 ShellDBEventTreeItem 的统一实现取代，原文注释保留待清理。
// //    public void showInfo() {
// //        ShellInfoViewFactory.eventInfo(this::loadEventInfo);
// //    }
//
//     @Override
//     protected ShellInfoDefinition loadEventInfo() {
//         OceanbaseEvent event = this.dbItem().selectEvent(this.eventName());
//         if (event == null) {
//             return null;
//         }
//         return ShellInfoDefinition.of(DBDialect.OCEANBASE, event.getName())
//                 .comment(event.getComment())
//                 .definition(event.getDefinition())
//                 .createDefinition(event.getCreateDefinition());
//     }
//
//     // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
// //    /**
// //     * 获取连接名称
// //     *
// //     * @return 连接名称
// //     */
// //    public String infoName() {
// //        return this.parent().infoName();
// //    }
// }
//
