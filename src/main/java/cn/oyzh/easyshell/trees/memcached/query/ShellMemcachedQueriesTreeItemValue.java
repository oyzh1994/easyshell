package cn.oyzh.easyshell.trees.memcached.query;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

/**
 * memcached查询分类节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueriesTreeItemValue extends RichTreeItemValue {

    /**
     * 构造查询分类节点值
     *
     * @param item 查询分类节点
     */
    public ShellMemcachedQueriesTreeItemValue(ShellMemcachedQueriesTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMemcachedQueriesTreeItem item() {
        return (ShellMemcachedQueriesTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.queries();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new QuerySVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

    @Override
    public String extra() {
        Integer size = this.item().getQuerySize();
        if (size != null) {
            return "(" + size + ")";
        }
        return super.extra();
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }
}