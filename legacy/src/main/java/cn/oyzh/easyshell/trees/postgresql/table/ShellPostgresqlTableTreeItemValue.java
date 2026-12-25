// 已停用：本节点值已由公共 ShellDBTableTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.table;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.TableSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * PostgreSQL数据库树表节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellPostgresqlTableTreeItemValue extends RichTreeItemValue {
//
//    /**
//     * 构造PostgreSQL数据库树表节点值
//     *
//     * @param item 表节点
//     */
//    public ShellPostgresqlTableTreeItemValue(ShellPostgresqlTableTreeItem item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellPostgresqlTableTreeItem item() {
//        return (ShellPostgresqlTableTreeItem) super.item();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new TableSVGGlyph());
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String name() {
//        return this.item().tableName();
//    }
//}
