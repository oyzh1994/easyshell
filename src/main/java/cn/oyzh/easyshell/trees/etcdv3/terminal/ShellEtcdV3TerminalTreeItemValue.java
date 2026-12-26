package cn.oyzh.easyshell.trees.etcdv3.terminal;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcdv3终端节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3TerminalTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcdv3终端节点值
     *
     * @param item 终端节点
     */
    public ShellEtcdV3TerminalTreeItemValue(ShellEtcdV3TerminalTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdV3TerminalTreeItem item() {
        return (ShellEtcdV3TerminalTreeItem) super.item();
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