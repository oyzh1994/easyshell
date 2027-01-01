package cn.oyzh.easyshell.trees.resp.query;

import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * redis查询节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespQueryTreeItemValue extends RichTreeItemValue {

    /**
     * 构造查询节点值
     *
     * @param item 查询节点
     */
    public ShellRespQueryTreeItemValue(ShellRespQueryTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellRespQueryTreeItem item() {
        return (ShellRespQueryTreeItem) super.item();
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
