// 已停用：本通用抽象节点值已由 ShellDBTableTreeItemValue / ShellDBViewTreeItemValue / ShellDBFunctionTreeItemValue / ShellDBProcedureTreeItemValue / ShellDBEventTreeItemValue / ShellDBSequenceTreeItemValue / ShellDBQueryTreeItemValue / ShellDBTerminalTreeItemValue 取代，原文注释保留待清理。
// package cn.oyzh.easyshell.trees.db.value;
//
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeItem;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//
// import java.util.function.Supplier;
//
// /**
//  * 数据库树对象节点值
//  * <p>
//  * 统一对象节点的名称与图标展示，替代各数据库重复的对象节点值类。
//  *
//  * @author oyzh
//  * @since 2026-12-02
//  */
// public class ShellDBObjectTreeItemValue extends RichTreeItemValue {
//
//     /**
//      * 名称供应商
//      */
//     private final Supplier<String> nameSupplier;
//
//     /**
//      * 图标供应商
//      */
//     private final Supplier<SVGGlyph> glyphSupplier;
//
//     /**
//      * 构造数据库树对象节点值
//      *
//      * @param item          所属节点
//      * @param nameSupplier  名称供应商
//      * @param glyphSupplier 图标供应商
//      */
//     public ShellDBObjectTreeItemValue(RichTreeItem<?> item, Supplier<String> nameSupplier, Supplier<SVGGlyph> glyphSupplier) {
//         super(item);
//         this.nameSupplier = nameSupplier;
//         this.glyphSupplier = glyphSupplier;
//         this.setRichMode(true);
//     }
//
//     @Override
//     public String name() {
//         return this.nameSupplier == null ? null : this.nameSupplier.get();
//     }
//
//     @Override
//     public SVGGlyph graphic() {
//         if (super.graphic() == null && this.glyphSupplier != null) {
//             SVGGlyph glyph = this.glyphSupplier.get();
//             super.graphic(glyph);
//         }
//         return super.graphic();
//     }
// }
