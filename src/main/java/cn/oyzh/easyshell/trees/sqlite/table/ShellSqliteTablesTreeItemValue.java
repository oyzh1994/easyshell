// 已停用：本节点值已由公共 ShellDBTableTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.sqlite.table;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.TableSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.scene.paint.Color;
//
///**
// * SQLite表类型节点值
// *
// * @author oyzh
// * @since 2026-11-02
// */
//public class ShellDBTablesTreeItem<ShellSqliteClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造表类型节点值
//     *
//     * @param item 表类型节点
//     */
//    public ShellDBTablesTreeItem<ShellSqliteClient>Value(ShellDBTablesTreeItem<ShellSqliteClient> item) {
//        super(item);
//    }
//
//    @Override
//    public ShellDBTablesTreeItem<ShellSqliteClient> item() {
//        return (ShellDBTablesTreeItem<ShellSqliteClient>) super.item();
//    }
//
//    @Override
//    public String name() {
//        return I18nHelper.table();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new TableSVGGlyph());
//            super.graphic().disableTheme();
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String extra() {
//        Integer size = this.item().getTableSize();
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
