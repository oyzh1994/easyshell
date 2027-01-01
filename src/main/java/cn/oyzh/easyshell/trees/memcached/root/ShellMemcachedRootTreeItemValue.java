package cn.oyzh.easyshell.trees.memcached.root;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.MemcachedSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * memcached树根节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedRootTreeItemValue extends RichTreeItemValue {

    /**
     * 构造memcached树根节点值
     *
     * @param item 根节点
     */
    public ShellMemcachedRootTreeItemValue(ShellMemcachedRootTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMemcachedRootTreeItem item() {
        return (ShellMemcachedRootTreeItem) super.item();
    }

    @Override
    public String name() {
        try {
            ShellConnect connect = this.item().connect();
            if (connect != null) {
                return connect.getName();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new MemcachedSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}
