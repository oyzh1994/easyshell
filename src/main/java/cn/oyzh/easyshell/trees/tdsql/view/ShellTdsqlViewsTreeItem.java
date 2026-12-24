// 已停用：表/视图分组已由 trees/db/group/ShellDBTablesTreeItem 与 ShellDBViewsTreeItem 统一实现，
// 全方言共用同一份代码，具体表/视图节点类与模型类由所属作用域节点的工厂方法回答。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.tdsql.view;
//
// import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
// import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
// import cn.oyzh.easyshell.tdsql.object.TdsqlView;
// import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * tdsql视图类型节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDBViewsTreeItem<ShellTdsqlClient> extends ShellDBViewsTreeItem<ShellDBObjectGroupTreeItemValue, TdsqlView, ShellTdsqlClient, ShellTdsqlDatabaseTreeItem> {
//
//     /**
//      * 构造视图类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBViewsTreeItem<ShellTdsqlClient>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::view, ViewSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<TdsqlView> selectItems() {
//         return this.client().selectViewsSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBViewTreeItem<?, TdsqlView, ShellTdsqlClient, ?> createItemNode(TdsqlView item) {
//         return new ShellTdsqlViewTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBViewTreeItem<?, TdsqlView, ShellTdsqlClient, ?> node, TdsqlView item) {
//         if (node instanceof ShellTdsqlViewTreeItem viewItem) {
//             viewItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBViewsTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addView(this::add);
//     //    }
//
//
//     // 旧方法名 add()：已更名为 addView() 以覆写父类模板接口，原文注释保留待清理
//     /**
//      * 新增视图
//      */
//     @Override
//     protected void addView() {
//         TdsqlView view = new TdsqlView();
//         view.setDbName(this.dbName());
//         ShellDBViewEventUtil.designView(view, this.parent());
//     }
//
//     /**
//      * 获取视图数量
//      *
//      * @return 视图数量
//      */
//     public Integer getViewSize() {
//         return this.getObjectSize();
//     }
//
//     // 旧实现：挂载节点与新增事件已由分组父类统一实现，原文注释保留待清理。
//     //    /**
//     //     * 新增视图
//     //     *
//     //     * @param view 视图对象
//     //     */
//     //    public void addView(TdsqlView view) {
//     //        this.addItem(view);
//     //        ShellDBViewEventUtil.viewAdded(view, this.parent());
//     //    }
// }
//
