// 已停用：本节点值已由公共 ShellDBProcedureTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.postgresql.trees.procedure;
//
//import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
///**
// * PostgreSQL数据库树过程节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDBProcedureTreeItem<ShellPostgresqlClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造PostgreSQL数据库树过程节点值
//     *
//     * @param item 过程节点
//     */
//    public ShellDBProcedureTreeItem<ShellPostgresqlClient>Value(ShellDBProcedureTreeItem<ShellPostgresqlClient> item) {
//        super(item);
//        this.setRichMode(true);
//    }
//
//    @Override
//    public ShellDBProcedureTreeItem<ShellPostgresqlClient> item() {
//        return (ShellDBProcedureTreeItem<ShellPostgresqlClient>) super.item();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new ProcedureSVGGlyph());
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String name() {
//        return this.item().procedureName();
//    }
//}
