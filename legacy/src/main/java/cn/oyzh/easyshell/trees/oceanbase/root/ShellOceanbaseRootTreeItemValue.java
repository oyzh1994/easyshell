// 已停用：本节点值已由公共 ShellDBObjectTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oceanbase.root;
//
//import cn.oyzh.fx.plus.database.glyph.svg.gui.DatabaseSVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//
//
///**
// * OceanBase 根节点值
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseRootTreeItemValue extends RichTreeItemValue {
//
//    //    public ShellOceanbaseRootTreeItemValue() {
//    //        this.flushGraphic();
//    //        this.flushText();
//    //    }
//
//    @Override
//    public String name() {
//        return I18nHelper.database();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new DatabaseSVGGlyph());
//        }
//        return super.graphic();
//    }
//}
