// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.h2.function;
//
// import cn.oyzh.fx.plus.database.glyph.svg.gui.FunctionSVGGlyph;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.ProcedureSVGGlyph;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import cn.oyzh.easyshell.trees.db.value.ShellDBFunctionTreeItemValue;
//
// /**
//  * H2 例程节点值
//  * <p>
//  * H2 函数与过程共用同一模型，图标按分组类型区分。
//  *
//  * @author oyzh
//  * @since 2026-12-07
//  */
// public class ShellH2RoutineTreeItemValue extends ShellDBFunctionTreeItemValue {
//
//     /**
//      * 构造 H2 例程节点值
//      *
//      * @param item 例程节点
//      */
//     public ShellH2RoutineTreeItemValue(ShellH2RoutineTreeItem item) {
//         super(item);
//     }
//
//     @Override
//     public ShellH2RoutineTreeItem item() {
//         return (ShellH2RoutineTreeItem) super.item();
//     }
//
//     @Override
//     public SVGGlyph graphic() {
//         SVGGlyph graphic = super.graphic();
//         boolean procedure = this.item().isProcedure();
//         // 父类 graphic() 缺省补函数图标；过程节点必须纠正回过程图标。
//         boolean matched = procedure
//                 ? graphic instanceof ProcedureSVGGlyph
//                 : graphic instanceof FunctionSVGGlyph;
//         if (!matched) {
//             super.graphic(procedure ? new ProcedureSVGGlyph() : new FunctionSVGGlyph());
//         }
//         return super.graphic();
//     }
// }
