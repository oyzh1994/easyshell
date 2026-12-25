// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.h2.function;
//
// import cn.oyzh.easyshell.trees.db.value.ShellDBFunctionsTreeItemValue;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.FunctionSVGGlyph;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.ProcedureSVGGlyph;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import cn.oyzh.i18n.I18nHelper;
//
// /**
//  * H2 例程分组节点值
//  * <p>
//  * H2 函数与过程共用同一分组类型，名称与图标按分组类型区分。
//  *
//  * @author oyzh
//  * @since 2026-12-07
//  */
// public class ShellH2RoutinesTreeItemValue extends ShellDBFunctionsTreeItemValue {
//
//     /**
//      * 构造 H2 例程分组节点值
//      *
//      * @param item 例程分组节点
//      */
//     public ShellH2RoutinesTreeItemValue(ShellH2RoutinesTreeItem item) {
//         super(item);
//     }
//
//     @Override
//     public ShellH2RoutinesTreeItem item() {
//         return (ShellH2RoutinesTreeItem) super.item();
//     }
//
//     @Override
//     public String name() {
//         return this.item().kind() == H2RoutineKind.FUNCTION
//                 ? I18nHelper.function() : I18nHelper.procedure();
//     }
//
//     @Override
//     public SVGGlyph graphic() {
//         SVGGlyph graphic = super.graphic();
//         boolean function = this.item().kind() == H2RoutineKind.FUNCTION;
//         // 父类 graphic() 缺省补函数图标；过程分组必须纠正回过程图标。
//         boolean matched = function
//                 ? graphic instanceof FunctionSVGGlyph
//                 : graphic instanceof ProcedureSVGGlyph;
//         if (!matched) {
//             SVGGlyph expected = function ? new FunctionSVGGlyph() : new ProcedureSVGGlyph();
//             expected.disableTheme();
//             super.graphic(expected);
//         }
//         return super.graphic();
//     }
// }
