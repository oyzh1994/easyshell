// 已停用：本节点值已由公共 ShellDBViewTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.h2.view;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * H2视图节点值
// *
// * @author oyzh
// * @since 2026-11-02
// */
//public class ShellH2ViewTreeItemValue extends RichTreeItemValue {
//
//    /**
//     * 构造视图节点值
//     *
//     * @param item 视图节点
//     */
//    public ShellH2ViewTreeItemValue(ShellH2ViewTreeItem item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellH2ViewTreeItem item() {
//        return (ShellH2ViewTreeItem) super.item();
//    }
//
//    @Override
//    public String name() {
//        return this.item().viewName();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new ViewSVGGlyph());
//        }
//        return super.graphic();
//    }
//}
