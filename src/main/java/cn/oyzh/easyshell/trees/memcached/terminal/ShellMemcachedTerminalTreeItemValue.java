package cn.oyzh.easyshell.trees.memcached.terminal;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;

/**
 * memcached终端节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedTerminalTreeItemValue extends RichTreeItemValue {

    /**
     * 构造memcached终端节点值
     *
     * @param item 终端节点
     */
    public ShellMemcachedTerminalTreeItemValue(ShellMemcachedTerminalTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMemcachedTerminalTreeItem item() {
        return (ShellMemcachedTerminalTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.terminal();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new TerminalSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}