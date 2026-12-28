package cn.oyzh.easyshell.trees.mqtt.root;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.MqttSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * MQTT树根节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttRootTreeItemValue extends RichTreeItemValue {

    /**
     * 构造MQTT树根节点值
     *
     * @param item 根节点
     */
    public ShellMqttRootTreeItemValue(ShellMqttRootTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttRootTreeItem item() {
        return (ShellMqttRootTreeItem) super.item();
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