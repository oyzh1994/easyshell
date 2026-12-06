// 已停用：序列节点与序列分组已由 trees/db/object/ShellDBSequenceTreeItem 与 trees/db/group/ShellDBSequenceGroupTreeItem 统一实现，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.postgresql.sequence;
//
// import cn.oyzh.easyshell.db.info.ShellInfoSequence;
// import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
// import cn.oyzh.easyshell.postgresql.sequence.PostgresqlSequence;
// import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
// import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
// import cn.oyzh.fx.db.DBDialect;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.fx.plus.information.MessageBox;
//
// /**
//  * Postgresql数据库树序列节点
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// public class ShellDBSequenceTreeItem<ShellPostgresqlClient> extends ShellDBSequenceTreeItem<ShellDBObjectTreeItemValue, PostgresqlSequence, ShellPostgresqlClient, ShellDBSequenceGroupTreeItem<ShellPostgresqlClient>> {
//
//     /**
//      * 构造Postgresql数据库树序列节点
//      *
//      * @param sequence 序列
//      * @param treeView 树视图
//      */
//     public ShellDBSequenceTreeItem<ShellPostgresqlClient>(PostgresqlSequence sequence, RichTreeView treeView) {
//         super(treeView, sequence);
//         this.setValue(new ShellDBObjectTreeItemValue(this, this::sequenceName, SequenceSVGGlyph::new));
//     }
//
//     // 旧实现：已由父类 ShellDBSequenceTreeItem 统一实现，原文注释保留待清理。
//     //    /**
//     //     * 获取序列名称
//     //     *
//     //     * @return 序列名称
//     //     */
//     //    public String sequenceName() {
//     //        return this.objectName();
//     //    }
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
//     // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
// //    /**
// //     * 获取连接信息
// //     *
// //     * @return 连接信息
// //     */
// //    public ShellConnect info() {
// //        return this.parent().info();
// //    }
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
//
//     /**
//      * 获取所属模式节点
//      *
//      * @return 模式节点
//      */
//     @Override
//     public ShellPostgresqlSchemaTreeItem dbItem() {
//         return this.parent().parent();
//     }
//
//     // 旧实现：已由父类 ShellDBSequenceTreeItem#open/#design 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    public void open() {
//     //        this.design();
//     //    }
//
//     // 旧实现：已由父类 ShellDBSequenceTreeItem#open/#design 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    public void design() {
//     //        ShellDBSequenceEventUtil.designSequence(this.value(), this.dbItem());
//     //    }
//
//     // 旧实现：已由父类 ShellDBSequenceTreeItem#confirmDeleteMessage 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected String confirmDeleteMessage() {
//     //        return ShellI18nHelper.confirmDeleteSequence(this.sequenceName());
//     //    }
//
//     // 旧实现：已由父类 ShellDBSequenceTreeItem#dropObject 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void dropObject() throws Exception {
//     //        this.dbItem().dropSequence(this.value());
//     //    }
//
//     // 已由 ShellDBSequenceTreeItem 父类的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    @Override
// //    protected void onDropped() {
// //        ShellPostgresqlEventUtil.dropSequence(this);
// //    }
//
//     // 旧实现：已由父类 ShellDBSequenceTreeItem#renameObject 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void renameObject(String oldName, String newName) {
//     //        this.dbItem().renameSequence(oldName, newName);
//     //    }
//
//     // 已由 ShellDBSequenceTreeItem 父类的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    @Override
// //    protected void onRenamed(String oldName, String newName) {
// //        ShellPostgresqlEventUtil.sequenceRenamed(oldName, newName, this.dbItem());
// //    }
//
//     // 旧实现：已由父类 ShellDBSequenceTreeItem 统一实现，原文注释保留待清理。
//     //    @Override
//     //    public void cloneObject() {
//     //        StageManager.showMask(this.getWindow(), this::doCloneSequence);
//     //    }
//
//     /**
//      * 执行克隆序列
//      */
//     @Override
//     protected void doCloneSequence() {
//         try {
//             String cloneSequence = this.sequenceName() + DBUtil.genCloneName();
//             this.dbItem().cloneSequence(this.sequenceName(), cloneSequence);
//             PostgresqlSequence sequence = this.dbItem().selectSequence(cloneSequence);
//             this.parent().addSequence(sequence);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     // 已由 ShellDBSequenceTreeItem 父类的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    @Override
// //    public void showInfo() {
// //        ShellInfoViewFactory.sequenceInfo(this::loadSequenceInfo);
// //    }
//
//     /**
//      * 加载序列信息
//      *
//      * @return 序列信息
//      */
//     @Override
//     protected ShellInfoSequence loadSequenceInfo() {
//         PostgresqlSequence sequence = this.dbItem().selectSequence(this.sequenceName());
//         if (sequence == null) {
//             return null;
//         }
//         ShellInfoSequence data = ShellInfoSequence.of(DBDialect.POSTGRESQL, sequence.getName())
//                 .createDefinition(sequence.getCreateDefinition());
//         if (sequence.getMinVal() != null) { data.minVal(sequence.getMinVal() + ""); }
//         if (sequence.getMaxVal() != null) { data.maxVal(sequence.getMaxVal() + ""); }
//         if (sequence.getCurrentVal() != null) { data.currentVal(sequence.getCurrentVal() + ""); }
//         if (sequence.getIncrementBy() != null) { data.incrementBy(sequence.getIncrementBy() + ""); }
//         data.order(sequence.isOrder() ? "Y" : "N")
//                 .cycle(sequence.isCycle() ? "Y" : "N");
//         return data;
//     }
// }
//