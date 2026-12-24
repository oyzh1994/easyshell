package cn.oyzh.easyshell.trees.etcd.server;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcd服务节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdServerTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcd服务节点值
     *
     * @param item 服务节点
     */
    public ShellEtcdServerTreeItemValue(ShellEtcdServerTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdServerTreeItem item() {
        return (ShellEtcdServerTreeItem) super.item();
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