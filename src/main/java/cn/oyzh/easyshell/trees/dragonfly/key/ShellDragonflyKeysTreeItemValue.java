package cn.oyzh.easyshell.trees.dragonfly.key;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.svg.glyph.dragonfly.KeysSVGGlyph;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

/**
 * dragonfly键列表节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyKeysTreeItemValue extends RichTreeItemValue {

    /**
     * 构造键列表节点值
     *
     * @param item 键列表节点
     */
    public ShellDragonflyKeysTreeItemValue(ShellDragonflyKeysTreeItem item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        this.setRichMode(true);
    }

    @Override
    public ShellDragonflyKeysTreeItem item() {
        return (ShellDragonflyKeysTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.keys();
    }

    //    /**
    //     * 曾改为把数量与过滤条件拼进 name()，与数据库分组节点 UI 不一致，已撤回，待清理。
    //     */
    //    private String countText() {
    //        try {
    //            Long size = this.item().dbSize();
    //            if (size != null) {
    //                return "(" + size + ")";
    //            }
    //            return "(" + this.item().keyChildrenSize() + ")";
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            return "";
    //        }
    //    }
    //
    //    private String filterText() {
    //        String filterPattern = this.item().getFilterPattern();
    //        return StringUtil.isNotBlank(filterPattern)
    //                ? "[" + ShellI18nHelper.label(I18nHelper.keyFilter(), filterPattern) + "]"
    //                : "";
    //    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new KeysSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

    //    /**
    //     * 旧实现：富文本模式下数量带绿色且与名称间有 7px 间距。
    //     * 已由下面的 extra() 取代（对齐主页的富文本 + DARKGREY），待清理。
    //     */
    //    @Override
    //    public Color extraColor() {
    //        return Color.FORESTGREEN;
    //    }

    @Override
    public String extra() {
        try {
            String extra;
            Long size = this.item().dbSize();
            if (size != null) {
                extra = "(" + size + ")";
            } else {
                extra = "(" + this.item().keyChildrenSize() + ")";
            }
            String filterPattern = this.item().getFilterPattern();
            if (StringUtil.isNotBlank(filterPattern)) {
                extra += "[" + ShellI18nHelper.label(I18nHelper.keyFilter(), filterPattern) + "]";
            }
            return extra;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyKeysTreeItemValue.", ex);
        }
        return super.extra();
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

}
