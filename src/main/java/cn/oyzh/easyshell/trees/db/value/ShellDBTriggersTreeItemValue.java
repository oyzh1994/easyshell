package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TriggerSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.paint.Color;

/**
 * 数据库树触发器类型节点值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBTriggersTreeItemValue extends RichTreeItemValue {

    /**
     * 数量颜色
     */
    public static final Color SIZE_COLOR = Color.valueOf("#228B22");

    /**
     * 构造数据库树触发器类型节点值
     *
     * @param item 触发器类型节点
     */
    public ShellDBTriggersTreeItemValue(ShellDBTriggersTreeItem item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        this.setRichMode(true);
    }

    @Override
    public ShellDBTriggersTreeItem item() {
        return (ShellDBTriggersTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.triggers();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new TriggerSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

    @Override
    public Color graphicColor() {
        if (!this.item().isChildEmpty()) {
            return Color.GREEN;
        }
        return super.graphicColor();
    }

    @Override
    public String extra() {
        Integer size = this.item().getTriggerSize();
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
