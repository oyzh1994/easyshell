// 已停用：本节点值已由公共 ShellDBObjectTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oceanbase.database;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.DatabaseSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.paint.Color;
//
///**
// * OceanBase数据库节点值
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseDatabaseTreeItemValue extends RichTreeItemValue {
//
//    /**
//     * 构造数据库节点值
//     *
//     * @param item 数据库节点
//     */
//    public ShellOceanbaseDatabaseTreeItemValue(ShellOceanbaseDatabaseTreeItem item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellOceanbaseDatabaseTreeItem item() {
//        return (ShellOceanbaseDatabaseTreeItem) super.item();
//    }
//
//    @Override
//    public String name() {
//        return this.item().dbName();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new DatabaseSVGGlyph());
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
//}
