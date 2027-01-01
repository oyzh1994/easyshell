package cn.oyzh.easyshell.trees.memcached.key;

import cn.oyzh.easyshell.memcached.ShellMemcachedUtil;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * memcached键节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeyTreeItemValue extends RichTreeItemValue {

    /**
     * 构造memcached键节点值
     *
     * @param item 节点
     */
    public ShellMemcachedKeyTreeItemValue(ShellMemcachedKeyTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMemcachedKeyTreeItem item() {
        return (ShellMemcachedKeyTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().key();
    }

    @Override
    public String extra() {
        Long ttl = this.item().item().getTtlSeconds();
        if (ttl == null) {
            return null;
        }
        return "(" + ShellMemcachedUtil.formatTtl(ttl) + ")";
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new KeySVGGlyph());
        }
        return super.graphic();
    }
}
