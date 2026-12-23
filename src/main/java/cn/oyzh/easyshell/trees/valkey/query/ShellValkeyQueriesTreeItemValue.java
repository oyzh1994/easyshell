package cn.oyzh.easyshell.trees.valkey.query;

import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

/**
 * redis查询类型节点值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellValkeyQueriesTreeItemValue extends RichTreeItemValue {

    /**
     * 构造查询类型节点值
     *
     * @param item 查询类型节点
     */
    public ShellValkeyQueriesTreeItemValue(ShellValkeyQueriesTreeItem item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        this.setRichMode(true);
    }

    @Override
    public ShellValkeyQueriesTreeItem item() {
        return (ShellValkeyQueriesTreeItem) super.item();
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

    //    /**
    //     * 旧实现：富文本模式下数量为绿色且与名称间有 7px 间距；
    //     * 已改为对齐主页的富文本 + DARKGREY，待清理。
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
