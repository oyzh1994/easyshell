package cn.oyzh.easyshell.trees.mongo.bucket;

import cn.oyzh.fx.plus.gui.svg.glyph.BucketSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.paint.Color;

/**
 * mongodb树存储桶类型值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoBucketsTreeItemValue extends RichTreeItemValue {

    /**
     * 构造存储桶类型节点值
     *
     * @param item 存储桶类型节点
     */
    public ShellMongoBucketsTreeItemValue(ShellMongoBucketsTreeItem item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        this.setRichMode(true);
    }

    @Override
    public ShellMongoBucketsTreeItem item() {
        return (ShellMongoBucketsTreeItem) super.item();
    }

    @Override
    public String name() {
        return "GridFS";
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new BucketSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

    @Override
    public String extra() {
        Integer size = this.item().getBucketsSize();
        if (size != null) {
            return "(" + size + ")";
        }
        return super.extra();
    }

    //    /**
    //     * 旧实现：数量着色为绿色 #228B22；已改为对齐主页数量的 DARKGREY，待清理。
    //     */
    //    @Override
    //    public Color extraColor() {
    //        return Color.valueOf("#228B22");
    //    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

}
