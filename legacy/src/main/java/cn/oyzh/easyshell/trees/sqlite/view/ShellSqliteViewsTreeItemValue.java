// 已停用：本节点值已由公共 ShellDBViewTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.sqlite.view;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.scene.paint.Color;
//
///**
// * SQLite视图类型节点值
// *
// * @author oyzh
// * @since 2026-11-02
// */
//public class ShellDBViewsTreeItem<ShellSqliteClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造视图类型节点值
//     *
//     * @param item 视图类型节点
//     */
//    public ShellDBViewsTreeItem<ShellSqliteClient>Value(ShellDBViewsTreeItem<ShellSqliteClient> item) {
//        super(item);
//    }
//
//    @Override
//    public ShellDBViewsTreeItem<ShellSqliteClient> item() {
//        return (ShellDBViewsTreeItem<ShellSqliteClient>) super.item();
//    }
//
//    @Override
//    public String name() {
//        return I18nHelper.view();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new ViewSVGGlyph());
//            super.graphic().disableTheme();
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String extra() {
//        Integer size = this.item().getViewSize();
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
//
//    @Override
//    public Color graphicColor() {
//        if (!this.item().isChildEmpty()) {
//            return Color.GREEN;
//        }
//        return super.graphicColor();
//    }
//}
