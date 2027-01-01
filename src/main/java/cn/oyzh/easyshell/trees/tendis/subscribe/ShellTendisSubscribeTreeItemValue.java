package cn.oyzh.easyshell.trees.tendis.subscribe;

import cn.oyzh.easyshell.fx.svg.glyph.SubscribeSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * redis订阅节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisSubscribeTreeItemValue extends RichTreeItemValue {

    /**
     * 构造订阅节点值
     *
     * @param item 订阅节点
     */
    public ShellTendisSubscribeTreeItemValue(ShellTendisSubscribeTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellTendisSubscribeTreeItem item() {
        return (ShellTendisSubscribeTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.subscribePublishSlash();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new SubscribeSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}
