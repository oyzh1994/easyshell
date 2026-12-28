package cn.oyzh.easyshell.trees.mqtt.topics;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MessageSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * MQTT主题分类节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTopicsTreeItemValue extends RichTreeItemValue {

    /**
     * 构造主题分类节点值
     *
     * @param item 主题分类节点
     */
    public ShellMqttTopicsTreeItemValue(ShellMqttTopicsTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttTopicsTreeItem item() {
        return (ShellMqttTopicsTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.mqttTopicsTitle();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new MessageSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}