package cn.oyzh.easyshell.trees.etcd.query;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * etcd查询节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcd查询节点值
     *
     * @param item 查询节点
     */
    public ShellEtcdQueryTreeItemValue(ShellEtcdQueryTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdQueryTreeItem item() {
        return (ShellEtcdQueryTreeItem) super.item();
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