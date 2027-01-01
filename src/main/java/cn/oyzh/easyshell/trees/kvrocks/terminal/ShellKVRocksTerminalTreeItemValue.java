package cn.oyzh.easyshell.trees.kvrocks.terminal;

import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * redis终端节点值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksTerminalTreeItemValue extends RichTreeItemValue {

    /**
     * 构造终端节点值
     *
     * @param item 终端节点
     */
    public ShellKVRocksTerminalTreeItemValue(ShellKVRocksTerminalTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellKVRocksTerminalTreeItem item() {
        return (ShellKVRocksTerminalTreeItem) super.item();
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
