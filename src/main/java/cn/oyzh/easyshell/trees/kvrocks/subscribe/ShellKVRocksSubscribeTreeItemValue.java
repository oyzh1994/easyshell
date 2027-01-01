package cn.oyzh.easyshell.trees.kvrocks.subscribe;

import cn.oyzh.easyshell.fx.svg.glyph.SubscribeSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * redis订阅节点值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksSubscribeTreeItemValue extends RichTreeItemValue {

    /**
     * 构造订阅节点值
     *
     * @param item 订阅节点
     */
    public ShellKVRocksSubscribeTreeItemValue(ShellKVRocksSubscribeTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellKVRocksSubscribeTreeItem item() {
        return (ShellKVRocksSubscribeTreeItem) super.item();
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
