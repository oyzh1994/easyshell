// 已停用：表/视图分组已由 trees/db/group/ShellDBTableGroupTreeItem 与 ShellDBViewGroupTreeItem 统一实现，
// 全方言共用同一份代码，具体表/视图节点类与模型类由所属作用域节点的工厂方法回答。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.sqlserver.view;
//
// import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
// import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
// import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * SqlServer数据库树视图类型节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDBViewGroupTreeItem<ShellSqlServerClient> extends ShellDBViewGroupTreeItem<ShellDBObjectGroupTreeItemValue, SqlServerView, ShellSqlServerClient, ShellSqlServerSchemaTreeItem> {
//
//     /**
//      * 构造SqlServer数据库树视图类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBViewGroupTreeItem<ShellSqlServerClient>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::view, ViewSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<SqlServerView> selectItems() {
//         // 父节点为模式节点：dbName() 取所属库名，schema() 取模式名
//         return this.client().selectViewsSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBViewTreeItem<?, SqlServerView, ShellSqlServerClient, ?> createItemNode(SqlServerView item) {
//         return new ShellSqlServerViewTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBViewTreeItem<?, SqlServerView, ShellSqlServerClient, ?> node, SqlServerView item) {
//         if (node instanceof ShellSqlServerViewTreeItem viewItem) {
//             viewItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBViewGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addView(this::addView);
//     //    }
//
//
//     /**
//      * 新增视图
//      */
//     @Override
//     protected void addView() {
//         SqlServerView view = new SqlServerView();
//         view.setDbName(this.parent().dbName());
//         view.setDbName(this.dbName());
//         view.setSchema(this.schema());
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
//     //     * 新增视图并刷新排序
//     //     *
//     //     * @param view 视图对象
//     //     */
//     //    public void addView(SqlServerView view) {
//     //        this.addItem(view);
//     //        ShellDBViewEventUtil.viewAdded(view, this.parent());
//     //    }
// }
//