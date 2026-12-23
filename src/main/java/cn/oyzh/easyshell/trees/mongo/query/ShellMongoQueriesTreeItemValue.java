package cn.oyzh.easyshell.trees.mongo.query;

import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

/**
 * mongodb树查询类型值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoQueriesTreeItemValue extends RichTreeItemValue {

    /**
     * 构造查询类型节点值
     *
     * @param item 查询类型节点
     */
    public ShellMongoQueriesTreeItemValue(ShellMongoQueriesTreeItem item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        this.setRichMode(true);
    }

    @Override
    public ShellMongoQueriesTreeItem item() {
        return (ShellMongoQueriesTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.queries();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new QuerySVGGlyph())  ;
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

//    @Override
//    public Color graphicColor() {
//        if (!this.item().isChildEmpty()) {
//            return Color.GREEN;
//        }
//        return super.graphicColor();
//    }

    @Override
    public String extra() {
        Integer size = this.item().getQuerySize();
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
