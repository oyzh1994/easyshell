// 已停用：本节点值已由公共 ShellDBObjectTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.root;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.SchemaSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//
//
///**
// * PostgreSQL数据库树根节点值
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellPostgresqlRootTreeItemValue extends RichTreeItemValue {
//
//    @Override
//    public String name() {
//        return I18nHelper.schema();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new SchemaSVGGlyph());
//        }
//        return super.graphic();
//    }
//}
