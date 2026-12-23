package cn.oyzh.easyshell.trees.mongo.collection;

import cn.oyzh.fx.plus.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * mongodb集合节点值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoCollectionTreeItemValue extends RichTreeItemValue {

    /**
     * 构造集合节点值
     *
     * @param item 集合节点
     */
    public ShellMongoCollectionTreeItemValue(ShellMongoCollectionTreeItem item) {
        super(item);
        super.setRichMode(true);
    }

    @Override
    public ShellMongoCollectionTreeItem item() {
        return (ShellMongoCollectionTreeItem) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new TableSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().collectionName();
    }
}
