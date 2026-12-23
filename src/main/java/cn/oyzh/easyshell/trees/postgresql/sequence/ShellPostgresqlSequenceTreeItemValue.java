// 已停用：本节点值已由公共 ShellDBSequenceTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.sequence;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.SequenceSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * PostgreSQL数据库树序列节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDBSequenceTreeItem<ShellPostgresqlClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造PostgreSQL数据库树序列节点值
//     *
//     * @param item 序列节点
//     */
//    public ShellDBSequenceTreeItem<ShellPostgresqlClient>Value(ShellDBSequenceTreeItem<ShellPostgresqlClient> item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellDBSequenceTreeItem<ShellPostgresqlClient> item() {
//        return (ShellDBSequenceTreeItem<ShellPostgresqlClient>) super.item();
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
