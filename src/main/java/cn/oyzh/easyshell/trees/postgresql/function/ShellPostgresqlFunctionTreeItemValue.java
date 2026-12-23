// 已停用：本节点值已由公共 ShellDBFunctionTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.function;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.FunctionSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * PostgreSQL数据库树函数节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDBFunctionTreeItem<ShellPostgresqlClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造PostgreSQL数据库树函数节点值
//     *
//     * @param item 函数节点
//     */
//    public ShellDBFunctionTreeItem<ShellPostgresqlClient>Value(ShellDBFunctionTreeItem<ShellPostgresqlClient> item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellDBFunctionTreeItem<ShellPostgresqlClient> item() {
//        return (ShellDBFunctionTreeItem<ShellPostgresqlClient>) super.item();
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
