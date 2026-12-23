package cn.oyzh.easyshell.trees.mongo.user;

import cn.oyzh.fx.plus.gui.svg.glyph.UserSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * mongodb用户节点值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoUserTreeItemValue extends RichTreeItemValue {

    /**
     * 构造ShellMongoUserTreeItemValue实例
     *
     * @param item 参数
     */
    public ShellMongoUserTreeItemValue(ShellMongoUserTreeItem item) {
        super(item);
        super.setRichMode(true);
    }

    @Override
    public ShellMongoUserTreeItem item() {
        return (ShellMongoUserTreeItem) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new UserSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().userName();
    }
}
