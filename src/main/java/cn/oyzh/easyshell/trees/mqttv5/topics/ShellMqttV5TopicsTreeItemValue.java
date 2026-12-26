package cn.oyzh.easyshell.trees.mqttv5.topics;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MessageSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * MQTT v5主题分类节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicsTreeItemValue extends RichTreeItemValue {

    /**
     * 构造主题分类节点值
     *
     * @param item 主题分类节点
     */
    public ShellMqttV5TopicsTreeItemValue(ShellMqttV5TopicsTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttV5TopicsTreeItem item() {
        return (ShellMqttV5TopicsTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.mqttv5TopicsTitle();
    }

    @Override
    public String extra() {
        int count = this.item().getTopicCount();
        return count > 0 ? " (" + count + ")" : "";
    }

    @Override
    public Color extraColor() {
        return Color.web("#64748B");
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