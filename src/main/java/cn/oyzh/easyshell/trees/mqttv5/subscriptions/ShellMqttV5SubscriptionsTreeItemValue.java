package cn.oyzh.easyshell.trees.mqttv5.subscriptions;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.ChatSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * MQTT v5订阅分类节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5SubscriptionsTreeItemValue extends RichTreeItemValue {

    /**
     * 构造订阅分类节点值
     *
     * @param item 订阅分类节点
     */
    public ShellMqttV5SubscriptionsTreeItemValue(ShellMqttV5SubscriptionsTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttV5SubscriptionsTreeItem item() {
        return (ShellMqttV5SubscriptionsTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.mqttv5SubscriptionsTitle();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new ChatSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}