// 已停用：本通用抽象节点值已由 ShellDBTablesTreeItemValue / ShellDBViewsTreeItemValue / ShellDBFunctionsTreeItemValue / ShellDBProceduresTreeItemValue / ShellDBEventsTreeItemValue / ShellDBSequencesTreeItemValue / ShellDBQueriesTreeItemValue 取代，原文注释保留待清理。
// package cn.oyzh.easyshell.trees.db.value;
//
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeItem;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeItemValue;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import javafx.scene.paint.Color;
//
// import java.util.function.Supplier;
//
// /**
//  * 数据库树对象分组节点值
//  * <p>
//  * 统一名称、图标、懒加载数量与数量颜色的展示规则。
//  * 数量供应商在未加载时返回null，此时不显示数量，避免打开连接时触发数量查询。
//  *
//  * @author oyzh
//  * @since 2026-12-02
//  */
// public class ShellDBObjectGroupTreeItemValue extends RichTreeItemValue {
//
//     /**
//      * 数量颜色
//      */
//     public static final Color SIZE_COLOR = Color.valueOf("#228B22");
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
//      * 数量供应商
//      */
//     private final Supplier<Integer> sizeSupplier;
//
//     /**
//      * 构造数据库树对象分组节点值
//      *
//      * @param item          所属节点
//      * @param nameSupplier  名称供应商
//      * @param glyphSupplier 图标供应商
//      * @param sizeSupplier  数量供应商
//      */
//     public ShellDBObjectGroupTreeItemValue(RichTreeItem<?> item, Supplier<String> nameSupplier, Supplier<SVGGlyph> glyphSupplier,
//                                            Supplier<Integer> sizeSupplier) {
//         super(item);
//         this.nameSupplier = nameSupplier;
//         this.glyphSupplier = glyphSupplier;
//         this.sizeSupplier = sizeSupplier;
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
//             if (glyph != null) {
//                 glyph.disableTheme();
//             }
//             super.graphic(glyph);
//         }
//         return super.graphic();
//     }
//
//     @Override
//     public String extra() {
//         Integer size = this.sizeSupplier == null ? null : this.sizeSupplier.get();
//         if (size != null) {
//             return " (" + size + ")";
//         }
//         return super.extra();
//     }
//
//     @Override
//     public Color extraColor() {
//         return SIZE_COLOR;
//     }
//
//     @Override
//     public Color graphicColor() {
//         if (this.item() != null && !this.item().isChildEmpty()) {
//             return Color.GREEN;
//         }
//         return super.graphicColor();
//     }
// }
