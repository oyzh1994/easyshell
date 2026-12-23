package cn.oyzh.easyshell.trees.snippet;

import cn.oyzh.fx.plus.gui.svg.glyph.SnippetSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.paint.Color;

/**
 * shell片段节点值
 *
 * @author oyzh
 * @since 2025-06-11
 */
public class ShellSnippetTreeItemValue extends RichTreeItemValue {

    /**
     * 构造片段节点值
     *
     * @param item 片段节点
     */
    public ShellSnippetTreeItemValue(ShellSnippetTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellSnippetTreeItem item() {
        return (ShellSnippetTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().value().getName();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new SnippetSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String extra() {
        if (this.item().isUnsaved()) {
            return " *";
        }
        return super.extra();
    }

    @Override
    public Color extraColor() {
        if (this.item().isUnsaved()) {
            return Color.RED;
        }
        return super.extraColor();
    }
}
