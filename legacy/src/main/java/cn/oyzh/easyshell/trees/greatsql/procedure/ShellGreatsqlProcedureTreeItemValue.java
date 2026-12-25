// 已停用：本节点值已由公共 ShellDBProcedureTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.greatsql.procedure;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ProcedureSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * greatsql过程节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDBProcedureTreeItem<ShellGreatsqlClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造过程节点值
//     *
//     * @param item 过程节点
//     */
//    public ShellDBProcedureTreeItem<ShellGreatsqlClient>Value(ShellDBProcedureTreeItem<ShellGreatsqlClient> item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellDBProcedureTreeItem<ShellGreatsqlClient> item() {
//        return (ShellDBProcedureTreeItem<ShellGreatsqlClient>) super.item();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new ProcedureSVGGlyph());
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String name() {
//        return this.item().procedureName();
//    }
//}
