package cn.oyzh.easyshell.trees.mqtt.subscriptions;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.ChatSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * MQTT订阅分类节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttSubscriptionsTreeItemValue extends RichTreeItemValue {

    /**
     * 构造订阅分类节点值
     *
     * @param item 订阅分类节点
     */
    public ShellMqttSubscriptionsTreeItemValue(ShellMqttSubscriptionsTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttSubscriptionsTreeItem item() {
        return (ShellMqttSubscriptionsTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.mqttSubscriptionsTitle();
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