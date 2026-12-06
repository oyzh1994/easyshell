// 已停用：序列节点与序列分组已由 trees/db/object/ShellDBSequenceTreeItem 与 trees/db/group/ShellDBSequenceGroupTreeItem 统一实现，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.h2.sequence;
//
// import cn.oyzh.easyshell.h2.ShellH2Client;
// import cn.oyzh.easyshell.db.info.ShellInfoSequence;
// import cn.oyzh.easyshell.h2.sequence.H2Sequence;
// import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
// import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.fx.plus.information.MessageBox;
//
// /**
//  * H2 序列节点。
//  *
//  * @author oyzh
//  * @since 2026-12-02
//  */
// public class ShellDBSequenceTreeItem<ShellH2Client> extends ShellDBSequenceTreeItem<ShellDBObjectTreeItemValue, H2Sequence, ShellH2Client, ShellDBSequenceGroupTreeItem<ShellH2Client>> {
//
//     /**
//      * 构造序列节点
//      *
//      * @param sequence 序列
//      * @param treeView 树视图
//      */
//     public ShellDBSequenceTreeItem<ShellH2Client>(H2Sequence sequence, RichTreeView treeView) {
//         super(treeView, sequence);
//         super.setFilterable(true);
//         this.setValue(new ShellDBObjectTreeItemValue(this, this::sequenceName, SequenceSVGGlyph::new));
//     }
//
//     @Override
//     protected boolean infoSupported() {
//         return false;
//     }
//
//     /**
//      * 克隆序列实际业务
//      */
//     @Override
//     protected void doCloneSequence() {
//         try {
//             String cloneName = this.sequenceName() + DBUtil.genCloneName();
//             this.client().cloneSequence(this.dbName(), this.schema(), this.sequenceName(), cloneName);
//             this.parent().reloadChild();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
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
//     /**
//      * 获取所属模式节点
//      *
//      * @return 模式节点
//      */
//     public ShellH2SchemaTreeItem schemaItem() {
//         return this.scopeItem();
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
//     //        this.schemaItem().parent().tabPane().openSequenceDesign(this.value(), this.parent());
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
//     //        this.client().dropSequence(this.value());
//     //    }
//
//     // 已由 ShellDBSequenceTreeItem 父类的统一实现取代，原文注释保留待清理。
// //    @Override
// //    protected void onDropped() {
// //        this.schemaItem().parent().tabPane().closeSequenceDesignTabs(this.schema(), this.sequenceName());
// //    }
//
//     // 旧实现：直接关闭设计页且包含无效的名称回写，已由父类 ShellDBSequenceTreeItem 的统一实现取代（关闭设计页改由重命名事件处理），原文注释保留待清理。
// //    @Override
// //    protected void renameObject(String oldName, String newName) {
// //        this.client().renameSequence(this.dbName(), this.schema(), oldName, newName);
// //        H2Sequence sequence = this.value();
// //        this.schemaItem().parent().tabPane().closeSequenceDesignTabs(this.schema(), oldName);
// //        this.value().setName(sequence.getName());
// //    }
//
//     // 已由 ShellDBSequenceTreeItem 父类的统一实现取代，原文注释保留待清理。
// //    @Override
// //    protected void onRenamed(String oldName, String newName) {
// //        this.parent().reloadChild();
// //    }
//
//     /**
//      * 加载序列信息
//      * <p>
//      * H2 序列节点不支持信息页（{@link #infoSupported()} 返回 false），故返回 null。
//      *
//      * @return 序列信息
//      */
//     @Override
//     protected ShellInfoSequence loadSequenceInfo() {
//         return null;
//     }
//
//     // 旧实现：已由父类 ShellDBSequenceTreeItem 统一实现，原文注释保留待清理。
//     //    @Override
//     //    public void cloneObject() {
//     //        StageManager.showMask(this.getWindow(), () -> {
//     //            try {
//     //                String cloneName = this.sequenceName() + DBUtil.genCloneName();
//     //                this.client().cloneSequence(this.dbName(), this.schema(), this.sequenceName(), cloneName);
//     //                this.parent().reloadChild();
//     //            } catch (Exception ex) {
//     //                MessageBox.exception(ex, this.getWindow());
//     //            }
//     //        });
//     //    }
// }
//