package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.paint.Color;

import java.util.function.Supplier;

/**
 * 数据库树作用域节点值
 * <p>
 * 承载 database/schema 两种作用域的展示逻辑：名称、图标、展开后变绿。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBScopeTreeItemValue extends RichTreeItemValue {

    /**
     * 名称供应商
     */
    private final Supplier<String> nameSupplier;

    /**
     * 图标供应商
     */
    private final Supplier<SVGGlyph> glyphSupplier;

    /**
     * 构造数据库树作用域节点值
     *
     * @param item          所属节点
     * @param nameSupplier  名称供应商
     * @param glyphSupplier 图标供应商
     */
    public ShellDBScopeTreeItemValue(ShellDBTreeItem<?, ?> item, Supplier<String> nameSupplier, Supplier<SVGGlyph> glyphSupplier) {
        super(item);
        this.nameSupplier = nameSupplier;
        this.glyphSupplier = glyphSupplier;
        this.setRichMode(true);
    }

    @Override
    public String name() {
        return this.nameSupplier == null ? null : this.nameSupplier.get();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null && this.glyphSupplier != null) {
            SVGGlyph glyph = this.glyphSupplier.get();
            if (glyph != null) {
                glyph.disableTheme();
            }
            super.graphic(glyph);
        }
        return super.graphic();
    }

    @Override
    public Color graphicColor() {
        if (this.item() != null && !this.item().isChildEmpty()) {
            return Color.GREEN;
        }
        return super.graphicColor();
    }
}
