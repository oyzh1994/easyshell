package cn.oyzh.easyshell.trees.memcached.query;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * memcached查询节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryTreeItemValue extends RichTreeItemValue {

    /**
     * 构造memcached查询节点值
     *
     * @param item 查询节点
     */
    public ShellMemcachedQueryTreeItemValue(ShellMemcachedQueryTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMemcachedQueryTreeItem item() {
        return (ShellMemcachedQueryTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().queryName();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new QuerySVGGlyph());
        }
        return super.graphic();
    }
}