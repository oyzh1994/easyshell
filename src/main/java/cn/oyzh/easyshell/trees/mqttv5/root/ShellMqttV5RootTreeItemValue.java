package cn.oyzh.easyshell.trees.mqttv5.root;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.MqttSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * MQTT v5树根节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5RootTreeItemValue extends RichTreeItemValue {

    /**
     * 构造MQTT v5树根节点值
     *
     * @param item 根节点
     */
    public ShellMqttV5RootTreeItemValue(ShellMqttV5RootTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttV5RootTreeItem item() {
        return (ShellMqttV5RootTreeItem) super.item();
    }

    @Override
    public String name() {
        try {
            ShellConnect connect = this.item().connect();
            if (connect != null) {
                return connect.getName();
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new MqttSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}