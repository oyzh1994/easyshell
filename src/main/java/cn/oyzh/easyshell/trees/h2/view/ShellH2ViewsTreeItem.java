// 已停用：表/视图分组已由 trees/db/group/ShellDBTableGroupTreeItem 与 ShellDBViewGroupTreeItem 统一实现，
// 全方言共用同一份代码，具体表/视图节点类与模型类由所属作用域节点的工厂方法回答。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.h2.view;
//
// import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.h2.ShellH2Client;
// import cn.oyzh.easyshell.h2.object.H2View;
// import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * H2视图类型节点
//  *
//  * @author oyzh
//  * @since 2026-11-03
//  */
// public class ShellDBViewGroupTreeItem<ShellH2Client> extends ShellDBViewGroupTreeItem<ShellDBObjectGroupTreeItemValue, H2View, ShellH2Client, ShellH2SchemaTreeItem> {
//
//     /**
//      * 构造视图类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBViewGroupTreeItem<ShellH2Client>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::view, ViewSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<H2View> selectItems() {
//         return this.client().selectViewsSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBViewTreeItem<?, H2View, ShellH2Client, ?> createItemNode(H2View item) {
//         return new ShellH2ViewTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBViewTreeItem<?, H2View, ShellH2Client, ?> node, H2View item) {
//         if (node instanceof ShellH2ViewTreeItem viewItem) {
//             viewItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBViewGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addView(() -> ShellDBViewEventUtil.designView(null, this.parent()));
//     //    }
//
//     /**
//      * 新增视图
//      */
//     @Override
//     protected void addView() {
//         ShellDBViewEventUtil.designView(null, this.parent());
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
//     @Override
//     /**
//      * 新增视图并刷新排序
//      *
//      * @param view 视图对象
//      */
//     public void addView(H2View view) {
//         if (view == null || StringUtil.isBlank(view.getName())) {
//             return;
//         }
//         for (var child : this.richChildren()) {
//             if (child instanceof ShellH2ViewTreeItem item
//                     && StringUtil.equals(item.viewName(), view.getName())) {
//                 this.refreshCount();
//                 return;
//             }
//         }
//         this.addItem(view);
//         ShellDBViewEventUtil.viewAdded(view, this.parent());
//         this.expend();
//         this.refreshCount();
//     }
//
//     /**
//      * 刷新视图数量
//      */
//     public void refreshCount() {
//         this.refresh();
//     }
// }
//