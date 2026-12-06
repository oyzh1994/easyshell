// 已停用：本节点值已由公共 ShellDBObjectTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.table;
//
//import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.scene.paint.Color;
//
///**
// * PostgreSQL数据库树表类型节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDBTableGroupTreeItem<ShellPostgresqlClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造PostgreSQL数据库树表类型节点值
//     *
//     * @param item 表类型节点
//     */
//    public ShellDBTableGroupTreeItem<ShellPostgresqlClient>Value(ShellDBTableGroupTreeItem<ShellPostgresqlClient> item) {
//        super(item);
//    }
//
//    @Override
//    public ShellDBTableGroupTreeItem<ShellPostgresqlClient> item() {
//        return (ShellDBTableGroupTreeItem<ShellPostgresqlClient>) super.item();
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
//    public Color graphicColor() {
//        if (!this.item().isChildEmpty()) {
//            return Color.GREEN;
//        }
//        return super.graphicColor();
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
//}
