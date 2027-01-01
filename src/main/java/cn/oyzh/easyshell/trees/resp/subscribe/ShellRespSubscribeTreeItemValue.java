package cn.oyzh.easyshell.trees.resp.subscribe;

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
public class ShellRespSubscribeTreeItemValue extends RichTreeItemValue {

    /**
     * 构造订阅节点值
     *
     * @param item 订阅节点
     */
    public ShellRespSubscribeTreeItemValue(ShellRespSubscribeTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellRespSubscribeTreeItem item() {
        return (ShellRespSubscribeTreeItem) super.item();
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
