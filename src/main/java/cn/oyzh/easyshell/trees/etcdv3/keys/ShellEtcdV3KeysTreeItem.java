package cn.oyzh.easyshell.trees.etcdv3.keys;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeItem;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.easyshell.trees.etcdv3.folder.ShellEtcdV3FolderTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.key.ShellEtcdV3KeyTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * etcdv3键空间分类节点
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3KeysTreeItem extends ShellEtcdV3TreeItem<ShellEtcdV3KeysTreeItemValue> {

    /**
     * 键总数
     */
    private int keyCount;

    /**
     * 构造键空间分类节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdV3KeysTreeItem(ShellEtcdV3TreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellEtcdV3KeysTreeItemValue(this));
        // 展开时异步加载键空间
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
     * 获取键总数
     *
     * @return 键总数
     */
    public int getKeyCount() {
        return this.keyCount;
    }

    /**
     * 调整键总数
     *
     * @param delta 变化数量
     */
    public void changeKeyCount(int delta) {
        this.keyCount = Math.max(0, this.keyCount + delta);
        this.refresh();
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
            ShellEtcdV3TreeView treeView = this.getTreeView();
            // 全量扫描键空间
            List<ShellEtcdV3KV> kvs = this.client().keys("");
            this.keyCount = kvs.size();
            // 在后台线程构造节点关系
            List<TreeItem<?>> rootItems = new ArrayList<>(kvs.size());
            Map<ShellEtcdV3TreeItem<?>, List<TreeItem<?>>> childrenMap = new IdentityHashMap<>();
            Map<String, ShellEtcdV3FolderTreeItem> folders = new HashMap<>();
            // 1. 先创建全部目录节点
            for (ShellEtcdV3KV kv : kvs) {
                String key = kv.keyText();
                ShellEtcdV3FolderTreeItem parent = null;
                int from = 0;
                while (true) {
                    int idx = key.indexOf('/', from);
                    if (idx < 0) {
                        break;
                    }
                    String prefix = key.substring(0, idx + 1);
                    ShellEtcdV3FolderTreeItem folder = folders.get(prefix);
                    if (folder == null) {
                        folder = new ShellEtcdV3FolderTreeItem(treeView, prefix);
                        folders.put(prefix, folder);
                        this.addBuildChild(parent, folder, rootItems, childrenMap);
                    }
                    parent = folder;
                    from = idx + 1;
                }
            }
            // 2. 挂载键节点，键名与目录路径重合时合并到目录节点（与zookeeper节点一致，避免同名重复节点）
            for (ShellEtcdV3KV kv : kvs) {
                String key = kv.keyText();
                int idx = key.lastIndexOf('/');
                // 以 "/" 结尾的键（包含根键 "/"）合并到同路径目录节点，避免出现空名称节点
                if (idx >= 0 && idx == key.length() - 1) {
                    ShellEtcdV3FolderTreeItem folder = folders.get(key);
                    if (folder != null) {
                        folder.kv(kv);
                        continue;
                    }
                }
                String parentPrefix = idx < 0 ? null : key.substring(0, idx + 1);
                ShellEtcdV3FolderTreeItem parent = parentPrefix == null ? null : folders.get(parentPrefix);
                String name = idx < 0 ? key : key.substring(idx + 1);
                String folderPrefix = (parentPrefix == null ? "" : parentPrefix) + name + "/";
                ShellEtcdV3FolderTreeItem merged = name.isEmpty() ? null : folders.get(folderPrefix);
                if (merged != null) {
                    merged.kv(kv);
                } else {
                    ShellEtcdV3KeyTreeItem keyItem = new ShellEtcdV3KeyTreeItem(treeView, kv);
                    this.addBuildChild(parent, keyItem, rootItems, childrenMap);
                }
            }
            // 3. 统计各目录键数量并排序
            for (TreeItem<?> item : rootItems) {
                this.countKeys(item, childrenMap);
            }
            this.sortItems(rootItems, childrenMap);
            // 在FX线程一次性挂载节点
            FXUtil.runWait(() -> {
                this.attachChildren(rootItems, childrenMap);
                this.setChild(rootItems);
                this.refresh();
            });
            this.setLoaded(true);
        } finally {
            this.setLoading(false);
        }
    }

    /**
     * 添加构建期子节点
     *
     * @param parent      父节点
     * @param child       子节点
     * @param rootItems   根节点列表
     * @param childrenMap 子节点映射
     */
    private void addBuildChild(ShellEtcdV3TreeItem<?> parent, TreeItem<?> child, List<TreeItem<?>> rootItems,
                               Map<ShellEtcdV3TreeItem<?>, List<TreeItem<?>>> childrenMap) {
        if (parent == null) {
            rootItems.add(child);
        } else {
            childrenMap.computeIfAbsent(parent, k -> new ArrayList<>()).add(child);
        }
    }

    /**
     * 统计目录下的键总数
     *
     * @param item        节点
     * @param childrenMap 子节点映射
     * @return 键数量
     */
    private int countKeys(TreeItem<?> item, Map<ShellEtcdV3TreeItem<?>, List<TreeItem<?>>> childrenMap) {
        if (item instanceof ShellEtcdV3KeyTreeItem) {
            return 1;
        }
        if (item instanceof ShellEtcdV3FolderTreeItem folder) {
            int count = folder.hasKey() ? 1 : 0;
            List<TreeItem<?>> children = childrenMap.get(folder);
            if (children != null) {
                for (TreeItem<?> child : children) {
                    count += this.countKeys(child, childrenMap);
                }
            }
            folder.setKeyCount(count);
            return count;
        }
        return 0;
    }

    /**
     * 递归排序节点（按显示名称）
     *
     * @param items       节点列表
     * @param childrenMap 子节点映射
     */
    private void sortItems(List<TreeItem<?>> items, Map<ShellEtcdV3TreeItem<?>, List<TreeItem<?>>> childrenMap) {
        items.sort((a, b) -> {
            String nameA = a instanceof ShellEtcdV3TreeItem<?> item ? item.displayName() : "";
            String nameB = b instanceof ShellEtcdV3TreeItem<?> item ? item.displayName() : "";
            return CharSequence.compare(nameA == null ? "" : nameA, nameB == null ? "" : nameB);
        });
        for (TreeItem<?> item : items) {
            if (item instanceof ShellEtcdV3FolderTreeItem folder) {
                List<TreeItem<?>> children = childrenMap.get(folder);
                if (children != null) {
                    this.sortItems(children, childrenMap);
                }
            }
        }
    }

    /**
     * 递归挂载子节点
     *
     * @param items       节点列表
     * @param childrenMap 子节点映射
     */
    private void attachChildren(List<TreeItem<?>> items, Map<ShellEtcdV3TreeItem<?>, List<TreeItem<?>>> childrenMap) {
        for (TreeItem<?> item : items) {
            List<TreeItem<?>> children = childrenMap.get(item);
            if (children != null && item instanceof ShellEtcdV3FolderTreeItem folder) {
                folder.setChild(children);
                this.attachChildren(children, childrenMap);
            }
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(6);
        FXMenuItem addKey = MenuItemHelper.addKey(this::addKey);
        items.add(addKey);
        items.add(MenuItemHelper.separator());
        FXMenuItem refresh = MenuItemHelper.refreshData(this::refreshAsync);
        items.add(refresh);
        FXMenuItem expandAll = MenuItemHelper.expandAll(this::expandAllChildren);
        items.add(expandAll);
        FXMenuItem collapseAll = MenuItemHelper.collapseAll(this::collapseAllChildren);
        items.add(collapseAll);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        // JavaFX TreeCell 默认会在双击时切换展开/收起，这里不能再手动切换，否则会相互抵消
        if (!this.isLoaded() && !this.isLoading()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }

    /**
     * 异步刷新键空间
     */
    private void refreshAsync() {
        this.getTreeView().reloadAllAsync();
    }

    /**
     * 展开全部子节点
     */
    private void expandAllChildren() {
        this.expandAll(this);
    }

    /**
     * 收缩全部子节点
     */
    private void collapseAllChildren() {
        this.collapseAll(this);
    }

    /**
     * 新增键
     */
    private void addKey() {
        this.getTreeView().addKey(null);
    }
}