package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.fx.plus.gui.svg.glyph.database.EventSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

/**
 * 数据库树Events节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBEventsTreeItemValue extends RichTreeItemValue {

    /**
     * 数量颜色
     */
    public static final Color SIZE_COLOR = Color.valueOf("#228B22");

    /**
     * 构造数据库树Events节点值
     *
     * @param item Events节点
     */
    public ShellDBEventsTreeItemValue(ShellDBEventsTreeItem<?> item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        this.setRichMode(true);
    }

    @Override
    public ShellDBEventsTreeItem<?> item() {
        return (ShellDBEventsTreeItem<?>) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.event();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new EventSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

    @Override
    public Color graphicColor() {
        if (this.item() != null && !this.item().isChildEmpty()) {
            return Color.GREEN;
        }
        return super.graphicColor();
    }

    @Override
    public String extra() {
        Integer size = this.item().getEventSize();
        if (size != null) {
            return "(" + size + ")";
        }
        return super.extra();
    }

    //    /**
    //     * 旧实现：数量着色为绿色 SIZE_COLOR(#228B22)；已改为对齐主页数量的 DARKGREY，待清理。
    //     */
    //    @Override
    //    public Color extraColor() {
    //        return SIZE_COLOR;
    //    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

}
