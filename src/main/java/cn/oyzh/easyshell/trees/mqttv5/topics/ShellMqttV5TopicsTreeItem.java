package cn.oyzh.easyshell.trees.mqttv5.topics;

import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeItem;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.SendSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5主题分类节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicsTreeItem extends ShellMqttV5TreeItem<ShellMqttV5TopicsTreeItemValue> {

    /**
     * 主题总数
     */
    private int topicCount;

    /**
     * 构造主题分类节点
     *
     * @param treeView 树视图
     */
    public ShellMqttV5TopicsTreeItem(ShellMqttV5TreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMqttV5TopicsTreeItemValue(this));
        this.calCount();
    }

    /**
     * 计算主题数量
     */
    public void calCount() {
        try {
            this.topicCount = this.client() == null ? 0 : this.client().getTopicList().size();
        } catch (Exception ex) {
            this.topicCount = 0;
        }
        this.refresh();
    }

    /**
     * 获取主题总数
     *
     * @return 主题总数
     */
    public int getTopicCount() {
        return this.topicCount;
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openTopics();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(4);
        items.add(MenuItemHelper.menuItem(ShellI18nHelper.mqttv5OpenTopic(), new OpenSVGGlyph(),
                () -> this.getTreeView().openTopics()));
        items.add(MenuItemHelper.menuItem(ShellI18nHelper.mqttv5PublishMessage(), new SendSVGGlyph(),
                () -> this.getTreeView().openPublish("")));
        items.add(MenuItemHelper.separator());
        FXMenuItem refresh = MenuItemHelper.refreshData(this::calCount);
        items.add(refresh);
        return items;
    }
}