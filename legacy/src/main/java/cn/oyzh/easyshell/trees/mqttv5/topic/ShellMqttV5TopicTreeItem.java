package cn.oyzh.easyshell.trees.mqttv5.topic;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeItem;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.ChatSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.DeleteSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.SendSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5主题节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicTreeItem extends ShellMqttV5TreeItem<ShellMqttV5TopicTreeItemValue> {

    /**
     * 主题
     */
    private final String topic;

    /**
     * 主题信息
     */
    private volatile ShellMqttV5TopicInfo info;

    /**
     * 构造主题节点
     *
     * @param treeView 树视图
     * @param topic    主题
     * @param info     主题信息
     */
    public ShellMqttV5TopicTreeItem(ShellMqttV5TreeView treeView, String topic, ShellMqttV5TopicInfo info) {
        super(treeView);
        this.topic = topic;
        this.info = info;
        this.setValue(new ShellMqttV5TopicTreeItemValue(this));
    }

    /**
     * 获取主题
     *
     * @return 主题
     */
    public String topic() {
        return this.topic;
    }

    /**
     * 获取显示名称（主题最后一段）
     *
     * @return 显示名称
     */
    public String displayName() {
        int idx = this.topic.lastIndexOf('/');
        return idx < 0 ? this.topic : this.topic.substring(idx + 1);
    }

    /**
     * 获取主题信息
     *
     * @return 主题信息
     */
    public ShellMqttV5TopicInfo info() {
        return this.info;
    }

    /**
     * 设置主题信息
     *
     * @param info 主题信息
     */
    public void info(ShellMqttV5TopicInfo info) {
        this.info = info;
    }

    /**
     * 是否已订阅
     *
     * @return 结果
     */
    public boolean isSubscribed() {
        return this.client() != null && this.client().getSubscription(this.topic) != null;
    }

    @Override
    public String filterText() {
        return this.topic;
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openTopic(this.topic, this.info);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(7);
        MenuItem open = MenuItemHelper.menuItem(I18nHelper.open(), new OpenSVGGlyph(),
                () -> this.getTreeView().openTopic(this.topic, this.info));
        items.add(open);
        MenuItem publish = MenuItemHelper.menuItem(ShellI18nHelper.mqttv5PublishMessage(), new SendSVGGlyph(),
                () -> this.getTreeView().openPublish(this.topic));
        items.add(publish);
        MenuItem subscribe = MenuItemHelper.menuItem(this.isSubscribed() ? ShellI18nHelper.mqttv5Unsubscribe() : ShellI18nHelper.mqttv5Subscribe(),
                new ChatSVGGlyph(), () -> this.getTreeView().toggleSubscribe(this.topic));
        items.add(subscribe);
        items.add(MenuItemHelper.separator());
        FXMenuItem copy = MenuItemHelper.copyKey(() -> ClipboardUtil.setStringAndTip(this.topic));
        items.add(copy);
        MenuItem clearRetained = MenuItemHelper.menuItem(ShellI18nHelper.mqttv5ClearRetained(),
                new DeleteSVGGlyph(), this::clearRetained);
        clearRetained.setDisable(this.connect() == null || this.connect().isReadonly() || this.info == null || !this.info.isRetained());
        items.add(clearRetained);
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().reloadAllAsync());
        items.add(refresh);
        return items;
    }

    /**
     * 清除保留消息
     */
    private void clearRetained() {
        this.getTreeView().clearRetained(this.topic);
    }
}