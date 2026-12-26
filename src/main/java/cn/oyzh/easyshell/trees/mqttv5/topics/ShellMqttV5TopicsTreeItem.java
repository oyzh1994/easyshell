package cn.oyzh.easyshell.trees.mqttv5.topics;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeItem;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.easyshell.trees.mqttv5.topic.ShellMqttV5TopicFolderTreeItem;
import cn.oyzh.easyshell.trees.mqttv5.topic.ShellMqttV5TopicTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.SendSVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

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
     * 是否正在等待重载
     */
    private final AtomicBoolean reloadScheduled = new AtomicBoolean(false);

    /**
     * 构造主题分类节点
     *
     * @param treeView 树视图
     */
    public ShellMqttV5TopicsTreeItem(ShellMqttV5TreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellMqttV5TopicsTreeItemValue(this));
        // 展开时异步加载主题空间
        this.expandedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue && !this.isLoaded() && !this.isLoading()) {
                BackgroundService.submit(() -> {
                    try {
                        this.loadChild();
                    } catch (Exception ex) {
                        FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
                    }
                });
            }
        });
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
    public void loadChild() {
        if (this.isLoading() || this.isLoaded()) {
            return;
        }
        try {
            this.setLoading(true);
            Map<String, ShellMqttV5TopicInfo> infos = new HashMap<>();
            List<ShellMqttV5TopicInfo> topicInfos = this.client().getTopicInfos();
            if (topicInfos != null) {
                for (ShellMqttV5TopicInfo info : topicInfos) {
                    if (info != null && StringUtil.isNotEmpty(info.getTopic())) {
                        infos.put(info.getTopic(), info);
                    }
                }
            }
            for (String topic : this.client().getTopics()) {
                if (StringUtil.isNotEmpty(topic) && !infos.containsKey(topic)) {
                    ShellMqttV5TopicInfo info = new ShellMqttV5TopicInfo();
                    info.setTopic(topic);
                    infos.put(topic, info);
                }
            }
            ShellMqttV5TreeView treeView = this.getTreeView();
            List<TreeItem<?>> rootItems = new ArrayList<>();
            Map<String, ShellMqttV5TopicFolderTreeItem> folders = new HashMap<>();
            // 1. 先创建全部目录节点
            for (String topic : infos.keySet()) {
                int from = 0;
                while (true) {
                    int idx = topic.indexOf('/', from);
                    if (idx <= from) {
                        break;
                    }
                    String prefix = topic.substring(0, idx + 1);
                    if (!folders.containsKey(prefix)) {
                        ShellMqttV5TopicFolderTreeItem folder = new ShellMqttV5TopicFolderTreeItem(treeView, prefix);
                        folders.put(prefix, folder);
                        this.attachFolder(folder, rootItems, folders);
                    }
                    from = idx + 1;
                }
            }
            // 2. 挂载主题节点，主题与目录路径重合时合并到目录节点
            for (Map.Entry<String, ShellMqttV5TopicInfo> entry : infos.entrySet()) {
                String topic = entry.getKey();
                ShellMqttV5TopicInfo info = entry.getValue();
                if (folders.containsKey(topic + "/")) {
                    folders.get(topic + "/").info(info);
                    continue;
                }
                ShellMqttV5TopicTreeItem topicItem = new ShellMqttV5TopicTreeItem(treeView, topic, info);
                int idx = topic.lastIndexOf('/');
                if (idx > 0) {
                    ShellMqttV5TopicFolderTreeItem parent = folders.get(topic.substring(0, idx + 1));
                    if (parent != null) {
                        parent.getChildren().add(topicItem);
                        continue;
                    }
                }
                rootItems.add(topicItem);
            }
            // 3. 合并目录的直接子节点并排序
            this.mergeAndSort(rootItems, folders);
            this.topicCount = infos.size();
            FXUtil.runWait(() -> {
                this.setChild(rootItems);
                this.refresh();
            });
            this.setLoaded(true);
        } finally {
            this.setLoading(false);
        }
    }

    /**
     * 挂载目录节点
     *
     * @param folder    目录节点
     * @param rootItems 根节点列表
     * @param folders   目录映射
     */
    private void attachFolder(ShellMqttV5TopicFolderTreeItem folder, List<TreeItem<?>> rootItems,
                              Map<String, ShellMqttV5TopicFolderTreeItem> folders) {
        String path = folder.path();
        String parentPath = path.substring(0, path.length() - 1);
        int idx = parentPath.lastIndexOf('/');
        if (idx > 0) {
            ShellMqttV5TopicFolderTreeItem parent = folders.get(parentPath.substring(0, idx + 1));
            if (parent != null) {
                parent.getChildren().add(folder);
                return;
            }
        }
        rootItems.add(folder);
    }

    /**
     * 合并目录的直接子节点并排序
     *
     * @param rootItems 根节点列表
     * @param folders   目录映射
     */
    private void mergeAndSort(List<TreeItem<?>> rootItems, Map<String, ShellMqttV5TopicFolderTreeItem> folders) {
        for (ShellMqttV5TopicFolderTreeItem folder : folders.values()) {
            List<TreeItem<?>> children = new ArrayList<>(folder.getChildren());
            this.sortTopicItems(children);
            folder.setChild(children);
        }
        this.sortTopicItems(rootItems);
    }

    /**
     * 排序主题节点
     *
     * @param items 节点列表
     */
    private void sortTopicItems(List<TreeItem<?>> items) {
        items.sort((a, b) -> {
            String nameA = a instanceof ShellMqttV5TreeItem<?> item ? item.filterText() : "";
            String nameB = b instanceof ShellMqttV5TreeItem<?> item ? item.filterText() : "";
            return CharSequence.compare(nameA == null ? "" : nameA, nameB == null ? "" : nameB);
        });
    }

    /**
     * 更新主题节点信息，不存在时延迟重载主题树
     *
     * @param topic 主题
     * @param info  主题信息
     */
    public void updateTopic(String topic, ShellMqttV5TopicInfo info) {
        if (StringUtil.isEmpty(topic) || info == null || !this.isLoaded()) {
            return;
        }
        ShellMqttV5TreeItem<?> item = this.findTopicItem(topic);
        if (item instanceof ShellMqttV5TopicTreeItem topicItem) {
            topicItem.info(info);
            topicItem.refresh();
            return;
        }
        if (item instanceof ShellMqttV5TopicFolderTreeItem folderItem) {
            folderItem.info(info);
            folderItem.refresh();
            return;
        }
        this.scheduleReload();
    }

    /**
     * 查找主题节点
     *
     * @param topic 主题
     * @return 主题节点
     */
    public ShellMqttV5TreeItem<?> findTopicItem(String topic) {
        return this.findTopicItem(topic, this.getChildren());
    }

    /**
     * 递归查找主题节点
     *
     * @param topic 主题
     * @param items 子节点
     * @return 主题节点
     */
    private ShellMqttV5TreeItem<?> findTopicItem(String topic, List<TreeItem<?>> items) {
        for (TreeItem<?> child : items) {
            if (child instanceof ShellMqttV5TopicTreeItem topicItem && topic.equals(topicItem.topic())) {
                return topicItem;
            }
            if (child instanceof ShellMqttV5TopicFolderTreeItem folderItem) {
                if (topic.equals(folderItem.topic()) && folderItem.hasInfo()) {
                    return folderItem;
                }
                ShellMqttV5TreeItem<?> found = this.findTopicItem(topic, folderItem.getChildren());
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * 延迟重载主题树
     */
    private void scheduleReload() {
        if (!this.reloadScheduled.compareAndSet(false, true)) {
            return;
        }
        TaskManager.startDelay(() -> {
            this.reloadScheduled.set(false);
            BackgroundService.submit(() -> {
                try {
                    FXUtil.runWait(this::reloadChild);
                } catch (Exception ex) {
                    FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
                }
            });
        }, 400);
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (!this.isLoaded() && !this.isLoading()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(6);
        FXMenuItem addSubscription = MenuItemHelper.add(this::addSubscription);
        items.add(addSubscription);
        MenuItem publish = MenuItemHelper.menuItem(ShellI18nHelper.mqttv5PublishMessage(),
                new SendSVGGlyph(), this::publishMessage);
        items.add(publish);
        items.add(MenuItemHelper.separator());
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().reloadAllAsync());
        items.add(refresh);
        FXMenuItem expandAll = MenuItemHelper.expandAll(() -> this.expandAll(this));
        items.add(expandAll);
        FXMenuItem collapseAll = MenuItemHelper.collapseAll(() -> this.collapseAll(this));
        items.add(collapseAll);
        return items;
    }

    /**
     * 新增订阅
     */
    private void addSubscription() {
        this.getTreeView().addSubscription();
    }

    /**
     * 发布消息
     */
    private void publishMessage() {
        this.getTreeView().openPublish("");
    }
}