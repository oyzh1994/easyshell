package cn.oyzh.easyshell.trees.http.collection;

import cn.oyzh.fx.plus.gui.svg.glyph.file.FolderSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

/**
 * HTTP 请求集合分类节点值
 *
 * @author oyzh
 * @since 2026-11-08
 */
public class ShellHttpCollectionsTreeItemValue extends RichTreeItemValue {

    /**
     * 构造集合分类节点值
     *
     * @param item 集合分类节点
     */
    public ShellHttpCollectionsTreeItemValue(ShellHttpCollectionsTreeItem item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        this.setRichMode(true);
    }

    @Override
    public ShellHttpCollectionsTreeItem item() {
        return (ShellHttpCollectionsTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.collections();
    }

    @Override
    public String extra() {
        return "(" + this.item().workspace().getCollections().size() + ")";
    }

    //    /**
    //     * 旧实现：富文本模式下数量为绿色且与名称间有 7px 间距；
    //     * 已改为对齐主页的富文本 + DARKGREY，待清理。
    //     */
    //    @Override
    //    public Color extraColor() {
    //        return Color.FORESTGREEN;
    //    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new FolderSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

    @Override
    public Color graphicColor() {
        if (!this.item().workspace().getCollections().isEmpty()) {
            return Color.FORESTGREEN;
        }
        return super.graphicColor();
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

}
