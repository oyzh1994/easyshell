package cn.oyzh.easyshell.trees.mqttv5.topic;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeItem;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.ChatSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.SendSVGGlyph;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5主题目录节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicFolderTreeItem extends ShellMqttV5TreeItem<ShellMqttV5TopicFolderTreeItemValue> {

    /**
     * 目录路径（以"/"结尾）
     */
    private final String path;

    /**
     * 主题信息（目录路径同时为主题时存在）
     */
    private ShellMqttV5TopicInfo info;

    /**
     * 构造主题目录节点
     *
     * @param treeView 树视图
     * @param path     目录路径
     */
    public ShellMqttV5TopicFolderTreeItem(ShellMqttV5TreeView treeView, String path) {
        super(treeView);
        this.path = path;
        this.setValue(new ShellMqttV5TopicFolderTreeItemValue(this));
    }

    /**
     * 获取目录路径
     *
     * @return 目录路径
     */
    public String path() {
        return this.path;
    }

    /**
     * 获取主题名称（目录路径去掉末尾"/"）
     *
     * @return 主题名称
     */
    public String topic() {
        return this.path.endsWith("/") ? this.path.substring(0, this.path.length() - 1) : this.path;
    }

    /**
     * 获取显示名称（路径最后一段）
     *
     * @return 显示名称
     */
    public String displayName() {
        String topic = this.topic();
        int idx = topic.lastIndexOf('/');
        return idx < 0 ? topic : topic.substring(idx + 1);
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
     * 是否承载主题信息
     *
     * @return 结果
     */
    public boolean hasInfo() {
        return this.info != null;
    }

    /**
     * 获取主题信息（不存在时创建）
     *
     * @return 主题信息
     */
    public ShellMqttV5TopicInfo topicInfo() {
        if (this.info == null) {
            this.info = new ShellMqttV5TopicInfo();
            this.info.setTopic(this.topic());
        }
        return this.info;
    }

    @Override
    public String filterText() {
        return this.path;
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openTopic(this.topic(), this.info);
    }

    /**
     * 订阅或取消订阅该主题
     */
    public void toggleSubscribe() {
        this.getTreeView().toggleSubscribe(this.topic());
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(5);
        items.add(MenuItemHelper.menuItem(I18nHelper.open(), new OpenSVGGlyph(), this::onPrimaryDoubleClick));
        items.add(MenuItemHelper.copyKey(() -> ClipboardUtil.setStringAndTip(this.topic())));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.menuItem(ShellI18nHelper.mqttv5PublishMessage(), new SendSVGGlyph(),
                () -> this.getTreeView().openPublish(this.topic())));
        items.add(MenuItemHelper.menuItem(ShellI18nHelper.mqttv5Subscribe(), new ChatSVGGlyph(), this::toggleSubscribe));
        return items;
    }
}