package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.fx.plus.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

/**
 * 数据库树Functions节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBFunctionsTreeItemValue extends RichTreeItemValue {

    /**
     * 数量颜色
     */
    public static final Color SIZE_COLOR = Color.valueOf("#228B22");

    /**
     * 构造数据库树Functions节点值
     *
     * @param item Functions节点
     */
    public ShellDBFunctionsTreeItemValue(ShellDBFunctionsTreeItem<?> item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        this.setRichMode(true);
    }

    @Override
    public ShellDBFunctionsTreeItem<?> item() {
        return (ShellDBFunctionsTreeItem<?>) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.function();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new FunctionSVGGlyph());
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
        Integer size = this.item().getFunctionSize();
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
