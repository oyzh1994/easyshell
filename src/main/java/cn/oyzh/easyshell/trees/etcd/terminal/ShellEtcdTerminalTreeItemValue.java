package cn.oyzh.easyshell.trees.etcd.terminal;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcd终端节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdTerminalTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcd终端节点值
     *
     * @param item 终端节点
     */
    public ShellEtcdTerminalTreeItemValue(ShellEtcdTerminalTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdTerminalTreeItem item() {
        return (ShellEtcdTerminalTreeItem) super.item();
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