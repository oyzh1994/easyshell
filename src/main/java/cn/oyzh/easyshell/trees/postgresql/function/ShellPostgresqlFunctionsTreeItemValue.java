// 已停用：本节点值已由公共 ShellDBObjectTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.function;
//
//import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.scene.paint.Color;
//
///**
// * PostgreSQL数据库树函数类型节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDBFunctionGroupTreeItem<ShellPostgresqlClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造PostgreSQL数据库树函数类型节点值
//     *
//     * @param item 函数类型节点
//     */
//    public ShellDBFunctionGroupTreeItem<ShellPostgresqlClient>Value(ShellDBFunctionGroupTreeItem<ShellPostgresqlClient> item) {
//        super(item);
//    }
//
//    @Override
//    public ShellDBFunctionGroupTreeItem<ShellPostgresqlClient> item() {
//        return (ShellDBFunctionGroupTreeItem<ShellPostgresqlClient>) super.item();
//    }
//
//    @Override
//    public String name() {
//        return I18nHelper.function();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new FunctionSVGGlyph()) ;
//            super.graphic().disableTheme();
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public Color graphicColor() {
//        if (!this.item().isChildEmpty()) {
//            return Color.GREEN;
//        }
//        return super.graphicColor();
//    }
//
//    @Override
//    public String extra() {
//        Integer size = this.item().getFunctionSize();
//        if (size != null) {
//            return " (" + size + ")";
//        }
//        return super.extra();
//    }
//
//    @Override
//    public Color extraColor() {
//        return Color.valueOf("#228B22");
//    }
//}
