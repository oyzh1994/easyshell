// 已停用：本节点值已由公共 ShellDBQueryTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oceanbase.query;
//
//import cn.oyzh.fx.plus.glyph.svg.gui.QuerySVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.scene.paint.Color;
//
///**
// * OceanBase查询类型节点值
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseQueriesTreeItemValue extends RichTreeItemValue {
//
//    /**
//     * 构造查询类型节点值
//     *
//     * @param item 查询类型节点
//     */
//    public ShellOceanbaseQueriesTreeItemValue(ShellOceanbaseQueriesTreeItem item) {
//        super(item);
//    }
//
//    @Override
//    public ShellOceanbaseQueriesTreeItem item() {
//        return (ShellOceanbaseQueriesTreeItem) super.item();
//    }
//
//    @Override
//    public String name() {
//        return I18nHelper.queries();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new QuerySVGGlyph());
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
//        Integer size = this.item().getQuerySize();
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
