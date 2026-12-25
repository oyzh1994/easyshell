// 已停用：本节点值已由公共 ShellDBFunctionTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oceanbase.function;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.FunctionSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * OceanBase函数节点值
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellDBFunctionTreeItem<ShellOceanbaseClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造函数节点值
//     *
//     * @param item 函数节点
//     */
//    public ShellDBFunctionTreeItem<ShellOceanbaseClient>Value(ShellDBFunctionTreeItem<ShellOceanbaseClient> item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellDBFunctionTreeItem<ShellOceanbaseClient> item() {
//        return (ShellDBFunctionTreeItem<ShellOceanbaseClient>) super.item();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new FunctionSVGGlyph());
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String name() {
//        return this.item().functionName();
//    }
//}
