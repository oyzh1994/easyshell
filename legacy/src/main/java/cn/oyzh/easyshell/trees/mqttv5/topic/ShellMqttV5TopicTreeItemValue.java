package cn.oyzh.easyshell.trees.mqttv5.topic;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.MessageSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * MQTT v5主题节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicTreeItemValue extends RichTreeItemValue {

    /**
     * 构造主题节点值
     *
     * @param item 主题节点
     */
    public ShellMqttV5TopicTreeItemValue(ShellMqttV5TopicTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttV5TopicTreeItem item() {
        return (ShellMqttV5TopicTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().displayName();
    }

    @Override
    public String extra() {
        ShellMqttV5TopicInfo info = this.item().info();
        StringBuilder sb = new StringBuilder();
        if (info != null && info.getMessageCount() > 0) {
            sb.append(' ').append(info.getMessageCount());
        }
        if (info != null && info.isRetained()) {
            sb.append(" R");
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    @Override
    public Color extraColor() {
        ShellMqttV5TopicInfo info = this.item().info();
        if (info != null && info.isRetained()) {
            return Color.web("#DB2777");
        }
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

    @Override
    public Color graphicColor() {
        return this.item().isSubscribed() ? Color.web("#7C3AED") : Color.web("#64748B");
    }
}