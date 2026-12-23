package cn.oyzh.easyshell.trees.mongo.bucket;

import cn.oyzh.fx.plus.gui.svg.glyph.BucketSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * mongodb树存储桶节点值
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoBucketTreeItemValue extends RichTreeItemValue {

    /**
     * 构造存储桶节点值
     *
     * @param item 存储桶节点
     */
    public ShellMongoBucketTreeItemValue(ShellMongoBucketTreeItem item) {
        super(item);
        super.setRichMode(true);
    }

    @Override
    public ShellMongoBucketTreeItem item() {
        return (ShellMongoBucketTreeItem) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new BucketSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().bucketName();
    }
}
