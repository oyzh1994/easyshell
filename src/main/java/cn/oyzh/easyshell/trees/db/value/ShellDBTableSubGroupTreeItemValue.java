package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubGroupTreeItem;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CheckSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ColumnSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ForeignkeySVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.IndexSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TriggerSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.scene.paint.Color;

/**
 * 表节点子对象分组节点值
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellDBTableSubGroupTreeItemValue extends RichTreeItemValue {

    /**
     * 构造表节点子对象分组节点值
     *
     * @param item 分组节点
     */
    public ShellDBTableSubGroupTreeItemValue(ShellDBTableSubGroupTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDBTableSubGroupTreeItem item() {
        return (ShellDBTableSubGroupTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nResourceBundle.i18nString(this.item().kind().labelKey());
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            SVGGlyph glyph = switch (this.item().kind()) {
                case FIELD -> new ColumnSVGGlyph();
                case INDEX -> new IndexSVGGlyph();
                case FOREIGN_KEY -> new ForeignkeySVGGlyph();
                case TRIGGER -> new TriggerSVGGlyph();
                case CHECK -> new CheckSVGGlyph();
            };
            glyph.disableTheme();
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

    @Override
    public String extra() {
        Integer size = this.item().getObjectSize();
        if (size != null) {
            return "(" + size + ")";
        }
        return super.extra();
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }
}
