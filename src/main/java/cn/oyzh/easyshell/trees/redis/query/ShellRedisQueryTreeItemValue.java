package cn.oyzh.easyshell.trees.redis.query;

import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * redis查询节点值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellRedisQueryTreeItemValue extends RichTreeItemValue {

    /**
     * 构造查询节点值
     *
     * @param item 查询节点
     */
    public ShellRedisQueryTreeItemValue(ShellRedisQueryTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellRedisQueryTreeItem item() {
        return (ShellRedisQueryTreeItem) super.item();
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
