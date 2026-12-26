package cn.oyzh.easyshell.trees.etcdv3.server;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcdv3服务节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3ServerTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcdv3服务节点值
     *
     * @param item 服务节点
     */
    public ShellEtcdV3ServerTreeItemValue(ShellEtcdV3ServerTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdV3ServerTreeItem item() {
        return (ShellEtcdV3ServerTreeItem) super.item();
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