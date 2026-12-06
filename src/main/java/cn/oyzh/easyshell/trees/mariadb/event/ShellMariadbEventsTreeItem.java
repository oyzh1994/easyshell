// 已停用：事件节点与事件分组已由 trees/db/object/ShellDBEventTreeItem 与 trees/db/group/ShellDBEventGroupTreeItem 统一实现，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.mariadb.event;
//
// import cn.oyzh.easyshell.event.db.event.ShellDBEventEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBEventTreeItem;
// import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
// import cn.oyzh.easyshell.mariadb.event.MariadbEvent;
// import cn.oyzh.easyshell.trees.db.group.ShellDBEventGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
// import cn.oyzh.fx.gui.menu.MenuItemHelper;
// import cn.oyzh.fx.gui.svg.glyph.database.EventSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.scene.control.MenuItem;
//
// import java.util.List;
//
// /**
//  * mariadb事件类型节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellMariadbEventsTreeItem extends ShellDBEventGroupTreeItem<ShellDBObjectGroupTreeItemValue, MariadbEvent, ShellMariadbClient, ShellMariadbDatabaseTreeItem> {
//
//     /**
//      * 构造事件类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellMariadbEventsTreeItem(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::event, EventSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<MariadbEvent> selectItems() {
//         return this.client().selectEventsSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBEventTreeItem<?, MariadbEvent, ShellMariadbClient, ?> createItemNode(MariadbEvent item) {
//         return new ShellMariadbEventTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBEventTreeItem<?, MariadbEvent, ShellMariadbClient, ?> node, MariadbEvent item) {
//         if (node instanceof ShellMariadbEventTreeItem eventItem) {
//             eventItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBEventGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addEvent(this::add);
//     //    }
//
//
//     // 旧方法名 add()：已更名为 addEvent() 以覆写父类模板接口，原文注释保留待清理
//     /**
//      * 新增事件
//      */
//     @Override
//     protected void addEvent() {
//         MariadbEvent event = new MariadbEvent();
//         event.setDbName(this.dbName());
//         ShellDBEventEventUtil.designEvent(event, this.parent());
//     }
//
//     /**
//      * 获取事件数量
//      *
//      * @return 事件数量
//      */
//     public Integer getEventSize() {
//         return this.getObjectSize();
//     }
//
//     // 旧实现：已由父类 ShellDBEventGroupTreeItem#addEvent 统一实现（挂载节点 + 发布新增事件），原文注释保留待清理。
//     //    /**
//     //     * 新增事件
//     //     *
//     //     * @param event 事件对象
//     //     */
//     //    public void addEvent(MariadbEvent event) {
//     //        this.addItem(event);
//     //        ShellDBEventEventUtil.eventAdded(event, this.parent());
//     //    }
// }
//