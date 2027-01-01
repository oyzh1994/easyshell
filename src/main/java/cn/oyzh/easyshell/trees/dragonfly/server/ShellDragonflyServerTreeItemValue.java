package cn.oyzh.easyshell.trees.dragonfly.server;

import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * dragonfly服务器信息节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyServerTreeItemValue extends RichTreeItemValue {

    /**
     * 构造服务器信息节点值
     *
     * @param item 服务器信息节点
     */
    public ShellDragonflyServerTreeItemValue(ShellDragonflyServerTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDragonflyServerTreeItem item() {
        return (ShellDragonflyServerTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.server();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new ServerSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}
