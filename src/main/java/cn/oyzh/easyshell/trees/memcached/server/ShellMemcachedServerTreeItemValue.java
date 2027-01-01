package cn.oyzh.easyshell.trees.memcached.server;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;

/**
 * memcached服务节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedServerTreeItemValue extends RichTreeItemValue {

    /**
     * 构造memcached服务节点值
     *
     * @param item 服务节点
     */
    public ShellMemcachedServerTreeItemValue(ShellMemcachedServerTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMemcachedServerTreeItem item() {
        return (ShellMemcachedServerTreeItem) super.item();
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