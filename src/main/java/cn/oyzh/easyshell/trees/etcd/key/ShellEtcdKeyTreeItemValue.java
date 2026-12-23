package cn.oyzh.easyshell.trees.etcd.key;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * etcd键节点值
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdKeyTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcd键节点值
     *
     * @param item 键节点
     */
    public ShellEtcdKeyTreeItemValue(ShellEtcdKeyTreeItem item) {
        super(item);
    }

    @Override
    public ShellEtcdKeyTreeItem item() {
        return (ShellEtcdKeyTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().displayName();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new KeySVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}