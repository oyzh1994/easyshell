// 已停用：本节点值已由公共 ShellDBEventTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.polardb.event;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.EventSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * PolarDB事件节点值
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbEventTreeItemValue extends RichTreeItemValue {
//
//    /**
//     * 构造事件节点值
//     *
//     * @param item 事件节点
//     */
//    public ShellPolardbEventTreeItemValue(ShellPolardbEventTreeItem item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellPolardbEventTreeItem item() {
//        return (ShellPolardbEventTreeItem) super.item();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new EventSVGGlyph());
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String name() {
//        return this.item().eventName();
//    }
//}
