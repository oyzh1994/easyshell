// 已停用：事件节点与事件分组已由 trees/db/object/ShellDBEventTreeItem 与 trees/db/group/ShellDBEventsTreeItem 统一实现，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.oceanbase.event;
//
// import cn.oyzh.easyshell.event.db.event.ShellDBEventEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBEventTreeItem;
// import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseEvent;
// import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.fx.plus.menu.gui.MenuItemHelper;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.EventSVGGlyph;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.scene.control.MenuItem;
//
// import java.util.List;
//
// /**
//  * oceanbase事件类型节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseEventsTreeItem extends ShellDBEventsTreeItem<ShellDBObjectGroupTreeItemValue, OceanbaseEvent, ShellOceanbaseClient, ShellOceanbaseDatabaseTreeItem> {
//
//     /**
//      * 构造事件类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellOceanbaseEventsTreeItem(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::event, EventSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<OceanbaseEvent> selectItems() {
//         return this.client().selectEventsSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBEventTreeItem<?, OceanbaseEvent, ShellOceanbaseClient, ?> createItemNode(OceanbaseEvent item) {
//         return new ShellOceanbaseEventTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBEventTreeItem<?, OceanbaseEvent, ShellOceanbaseClient, ?> node, OceanbaseEvent item) {
//         if (node instanceof ShellOceanbaseEventTreeItem eventItem) {
//             eventItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBEventsTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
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
//         OceanbaseEvent event = new OceanbaseEvent();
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
//     // 旧实现：已由父类 ShellDBEventsTreeItem#addEvent 统一实现（挂载节点 + 发布新增事件），原文注释保留待清理。
//     //    /**
//     //     * 新增事件
//     //     *
//     //     * @param event 事件对象
//     //     */
//     //    public void addEvent(OceanbaseEvent event) {
//     //        this.addItem(event);
//     //        ShellDBEventEventUtil.eventAdded(event, this.parent());
//     //    }
// }
//
