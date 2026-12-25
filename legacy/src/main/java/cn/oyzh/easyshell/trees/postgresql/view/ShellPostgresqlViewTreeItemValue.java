// 已停用：本节点值已由公共 ShellDBViewTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.view;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * PostgreSQL数据库树视图节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellPostgresqlViewTreeItemValue extends RichTreeItemValue {
//
//    /**
//     * 构造PostgreSQL数据库树视图节点值
//     *
//     * @param item 视图节点
//     */
//    public ShellPostgresqlViewTreeItemValue(ShellPostgresqlViewTreeItem item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellPostgresqlViewTreeItem item() {
//        return (ShellPostgresqlViewTreeItem) super.item();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new ViewSVGGlyph());
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String name() {
//        return this.item().viewName();
//    }
//}
