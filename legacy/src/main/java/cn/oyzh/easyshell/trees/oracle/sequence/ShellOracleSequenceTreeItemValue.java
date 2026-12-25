// 已停用：本节点值已由公共 ShellDBSequenceTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oracle.sequence;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.SequenceSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * Oracle数据库树序列节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDBSequenceTreeItem<ShellOracleClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造Oracle数据库树序列节点值
//     *
//     * @param item 序列节点
//     */
//    public ShellDBSequenceTreeItem<ShellOracleClient>Value(ShellDBSequenceTreeItem<ShellOracleClient> item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellDBSequenceTreeItem<ShellOracleClient> item() {
//        return (ShellDBSequenceTreeItem<ShellOracleClient>) super.item();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new SequenceSVGGlyph());
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String name() {
//        return this.item().sequenceName();
//    }
//}
