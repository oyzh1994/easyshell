package cn.oyzh.easyshell.trees.mqttv5.server;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;

/**
 * MQTT v5 服务节点值
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5ServerTreeItemValue extends RichTreeItemValue {

    /**
     * 构造服务节点值
     *
     * @param item 服务节点
     */
    public ShellMqttV5ServerTreeItemValue(ShellMqttV5ServerTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMqttV5ServerTreeItem item() {
        return (ShellMqttV5ServerTreeItem) super.item();
    }

    @Override
    public String name() {
        return I18nHelper.server();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new ServerSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}