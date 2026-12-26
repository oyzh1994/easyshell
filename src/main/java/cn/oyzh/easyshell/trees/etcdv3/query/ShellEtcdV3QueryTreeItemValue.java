package cn.oyzh.easyshell.trees.etcdv3.query;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * etcdv3查询节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcdv3查询节点值
     *
     * @param item 查询节点
     */
    public ShellEtcdV3QueryTreeItemValue(ShellEtcdV3QueryTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdV3QueryTreeItem item() {
        return (ShellEtcdV3QueryTreeItem) super.item();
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