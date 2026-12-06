// 已停用：本节点值已由公共 ShellDBObjectTreeItemValue / ShellDBObjectGroupTreeItemValue / ShellDBRootTreeItemValue / ShellDBScopeTreeItemValue 统一承载，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.mariadb.procedure;
//
//import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.scene.paint.Color;
//
///**
// * MariaDB过程类型节点值
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellDBProcedureGroupTreeItem<ShellMariadbClient>Value extends RichTreeItemValue {
//
//    /**
//     * 构造过程类型节点值
//     *
//     * @param item 过程类型节点
//     */
//    public ShellDBProcedureGroupTreeItem<ShellMariadbClient>Value(ShellDBProcedureGroupTreeItem<ShellMariadbClient> item) {
//        super(item);
//    }
//
//    @Override
//    public ShellDBProcedureGroupTreeItem<ShellMariadbClient> item() {
//        return (ShellDBProcedureGroupTreeItem<ShellMariadbClient>) super.item();
//    }
//
//    @Override
//    public String name() {
//        return I18nHelper.procedure();
//    }
//
//    @Override
//    public SVGGlyph graphic() {
//        if (super.graphic() == null) {
//            super.graphic(new ProcedureSVGGlyph());
//            super.graphic().disableTheme();
//        }
//        return super.graphic();
//    }
//
//    @Override
//    public String extra() {
//        Integer size = this.item().getProcedureSize();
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
