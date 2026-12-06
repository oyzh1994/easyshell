// 已停用：序列节点与序列分组已由 trees/db/object/ShellDBSequenceTreeItem 与 trees/db/group/ShellDBSequenceGroupTreeItem 统一实现，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.sqlserver.sequence;
//
// import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
// import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
// import cn.oyzh.easyshell.sqlserver.sequence.SqlServerSequence;
// import cn.oyzh.easyshell.trees.db.group.ShellDBSequenceGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * SqlServer数据库树序列类型节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDBSequenceGroupTreeItem<ShellSqlServerClient> extends ShellDBSequenceGroupTreeItem<ShellDBObjectGroupTreeItemValue, SqlServerSequence, ShellSqlServerClient, ShellSqlServerSchemaTreeItem> {
//
//     /**
//      * 构造SqlServer数据库树序列类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBSequenceGroupTreeItem<ShellSqlServerClient>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::sequence, SequenceSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<SqlServerSequence> selectItems() {
//         // 父节点为模式节点：dbName() 取所属库名，schema() 取模式名
//         return this.client().selectSequencesSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBSequenceTreeItem<?, SqlServerSequence, ShellSqlServerClient, ?> createItemNode(SqlServerSequence item) {
//         return new ShellDBSequenceTreeItem<ShellSqlServerClient>(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBSequenceTreeItem<?, SqlServerSequence, ShellSqlServerClient, ?> node, SqlServerSequence item) {
//         if (node instanceof ShellDBSequenceTreeItem<ShellSqlServerClient> sequenceItem) {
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
//         SqlServerSequence sequence = new SqlServerSequence();
//         sequence.setDbName(this.parent().dbName());
//         sequence.setDbName(this.dbName());
//         sequence.setSchema(this.schema());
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
//     // 旧实现：挂载节点与新增事件已由分组父类统一实现，原文注释保留待清理。
//     //    /**
//     //     * 新增序列并刷新排序
//     //     *
//     //     * @param sequence 序列对象
//     //     */
//     //    public void addSequence(SqlServerSequence sequence) {
//     //        this.addItem(sequence);
//     //        ShellDBSequenceEventUtil.sequenceAdded(sequence, this.parent());
//     //    }
// }
//