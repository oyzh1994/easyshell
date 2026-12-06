// 已停用：本节点值已由公共 ShellDBObjectTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.sequence;
//
//import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.scene.paint.Color;
//
///**
// * PostgreSQL数据库树序列类型节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDBSequenceGroupTreeItem<ShellPostgresqlClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造PostgreSQL数据库树序列类型节点值
//     *
//     * @param item 序列类型节点
//     */
//    public ShellDBSequenceGroupTreeItem<ShellPostgresqlClient>Value(ShellDBSequenceGroupTreeItem<ShellPostgresqlClient> item) {
//        super(item);
//    }
//
//    @Override
//    public ShellDBSequenceGroupTreeItem<ShellPostgresqlClient> item() {
//        return (ShellDBSequenceGroupTreeItem<ShellPostgresqlClient>) super.item();
//    }
//
//    @Override
//    public String name() {
//        return I18nHelper.sequence();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new SequenceSVGGlyph());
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
//        Integer size = this.item().getSequenceSize();
//        if (size != null) {
//            return " (" + size + ")";
//        }
//        return super.extra();
//    }
//
//    @Override
//    public Color extraColor() {
//        return Color.valueOf("#2EA62E");
//    }
//}
