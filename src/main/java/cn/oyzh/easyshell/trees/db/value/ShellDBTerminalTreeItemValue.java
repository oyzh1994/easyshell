package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * 数据库树Terminal节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBTerminalTreeItemValue extends RichTreeItemValue {

    /**
     * 构造数据库树Terminal节点值
     *
     * @param item Terminal节点
     */
    public ShellDBTerminalTreeItemValue(RichTreeItem<?> item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new TerminalSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return I18nHelper.terminal();
    }
}
