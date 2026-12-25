// 已停用：本节点值已由公共 ShellDBQueryTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.polardb.query;
//
//import cn.oyzh.fx.plus.glyph.svg.gui.QuerySVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * PolarDB查询节点值
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbQueryTreeItemValue extends RichTreeItemValue {
//
//    /**
//     * 构造查询节点值
//     *
//     * @param item 查询节点
//     */
//    public ShellPolardbQueryTreeItemValue(ShellPolardbQueryTreeItem item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellPolardbQueryTreeItem item() {
//        return (ShellPolardbQueryTreeItem) super.item();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new QuerySVGGlyph());
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String name() {
//        return this.item().queryName();
//    }
//}
