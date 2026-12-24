package cn.oyzh.easyshell.trees.etcd.query;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

/**
 * etcd查询分类节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueriesTreeItemValue extends RichTreeItemValue {

    /**
     * 构造查询分类节点值
     *
     * @param item 查询分类节点
     */
    public ShellEtcdQueriesTreeItemValue(ShellEtcdQueriesTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdQueriesTreeItem item() {
        return (ShellEtcdQueriesTreeItem) super.item();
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