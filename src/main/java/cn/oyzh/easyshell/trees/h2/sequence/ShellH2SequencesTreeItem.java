import cn.oyzh.fx.db.param.DBSequenceSelectParam;
// 已停用：序列节点与序列分组已由 trees/db/object/ShellDBSequenceTreeItem 与 trees/db/group/ShellDBSequenceGroupTreeItem 统一实现，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.h2.sequence;
//
// import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.h2.ShellH2Client;
// import cn.oyzh.easyshell.h2.sequence.H2Sequence;
// import cn.oyzh.easyshell.trees.db.group.ShellDBSequenceGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
// import cn.oyzh.fx.db.param.DBSequenceSelectParam;
//
// /**
//  * H2 序列分组节点。
//  *
//  * @author oyzh
//  * @since 2026-11-29
//  */
// public class ShellDBSequenceGroupTreeItem<ShellH2Client> extends ShellDBSequenceGroupTreeItem<ShellDBObjectGroupTreeItemValue, H2Sequence, ShellH2Client, ShellH2SchemaTreeItem> {
//
//     /**
//      * 构造序列分组节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBSequenceGroupTreeItem<ShellH2Client>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::sequence, SequenceSVGGlyph::new, this::getObjectSize));
//     }
//
//     // 旧实现：把库名当模式名（分层方言错、Oracle/达梦直接 null），
//     // 模式名已由 ShellDBSchemaTreeItem#schema() 沿父链提供，原文注释保留待清理
// //    /**
// //     * 获取模式名称
// //     *
// //     * @return 模式名称
// //     */
// //    public String schema() {
// //        return this.dbName();
// //    }
//
//     @Override
//     protected List<H2Sequence> selectItems() {
//         return this.client().selectSequences(new DBSequenceSelectParam(this.dbName(), this.schema(), null));
//     }
//
//     @Override
//     protected ShellDBSequenceTreeItem<?, H2Sequence, ShellH2Client, ?> createItemNode(H2Sequence item) {
//         return new ShellDBSequenceTreeItem<ShellH2Client>(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBSequenceTreeItem<?, H2Sequence, ShellH2Client, ?> node, H2Sequence item) {
//         if (node instanceof ShellDBSequenceTreeItem<ShellH2Client> sequenceItem) {
//             sequenceItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBSequenceGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addSequence(this::addSequence);
//     //    }
//
//
//     /**
//      * 新增序列
//      */
//     @Override
//     protected void addSequence() {
//         H2Sequence sequence = new H2Sequence();
//         sequence.setDbName(this.dbName());
//         sequence.setSchema(this.schema());
//         // 旧实现：直接调用 tabPane 打开设计页，已统一改为发布 db 层设计事件，原文注释保留待清理
// //        this.parent().parent().tabPane().openSequenceDesign(sequence, this);
//         ShellDBSequenceEventUtil.designSequence(sequence, this.parent());
//     }
//
//     /**
//      * 获取序列数量
//      *
//      * @return 序列数量
//      */
//     public Integer getSequenceSize() {
//         return this.getObjectSize();
//     }
//
//     @Override
//     /**
//      * 新增序列并刷新排序
//      *
//      * @param sequence 序列对象
//      */
//     public void addSequence(H2Sequence sequence) {
//         if (sequence == null || StringUtil.isBlank(sequence.getName())) {
//             return;
//         }
//         for (var child : this.richChildren()) {
//             if (child instanceof ShellDBSequenceTreeItem<ShellH2Client> item
//                     && StringUtil.equalsIgnoreCase(item.sequenceName(), sequence.getName())) {
//                 return;
//             }
//         }
//         this.addItem(sequence);
//         ShellDBSequenceEventUtil.sequenceAdded(sequence, this.parent());
//         this.expend();
//     }
// }
//