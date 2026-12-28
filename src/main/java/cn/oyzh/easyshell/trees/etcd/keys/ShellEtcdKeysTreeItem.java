package cn.oyzh.easyshell.trees.etcd.keys;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeItem;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.trees.etcd.folder.ShellEtcdFolderTreeItem;
import cn.oyzh.easyshell.trees.etcd.key.ShellEtcdKeyTreeItem;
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
 * etcd键空间分类节点
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdKeysTreeItem extends ShellEtcdTreeItem<ShellEtcdKeysTreeItemValue> {

    /**
     * 键总数
     */
    private int keyCount;

    /**
     * 构造键空间分类节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdKeysTreeItem(ShellEtcdTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellEtcdKeysTreeItemValue(this));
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
            ShellEtcdTreeView treeView = this.getTreeView();
            // 全量扫描键空间
            List<ShellEtcdKV> kvs = this.client().keys("");
            this.keyCount = kvs.size();
            // 在后台线程构造节点关系
            List<TreeItem<?>> rootItems = new ArrayList<>(kvs.size());
            Map<ShellEtcdTreeItem<?>, List<TreeItem<?>>> childrenMap = new IdentityHashMap<>();
            Map<String, ShellEtcdFolderTreeItem> folders = new HashMap<>();
            // 1. 先创建全部目录节点
            for (ShellEtcdKV kv : kvs) {
                String key = kv.keyText();
                ShellEtcdFolderTreeItem parent = null;
                int from = 0;
                while (true) {
                    int idx = key.indexOf('/', from);
                    if (idx < 0) {
                        break;
                    }
                    String prefix = key.substring(0, idx + 1);
                    ShellEtcdFolderTreeItem folder = folders.get(prefix);
                    if (folder == null) {
                        folder = new ShellEtcdFolderTreeItem(treeView, prefix);
                        folders.put(prefix, folder);
                        this.addBuildChild(parent, folder, rootItems, childrenMap);
                    }
                    parent = folder;
                    from = idx + 1;
                }
            }
            // 2. 挂载键节点，键名与目录路径重合时合并到目录节点（与zookeeper节点一致，避免同名重复节点）
            for (ShellEtcdKV kv : kvs) {
                String key = kv.keyText();
                int idx = key.lastIndexOf('/');
                // 以 "/" 结尾的键（包含根键 "/"）合并到同路径目录节点，避免出现空名称节点
                if (idx >= 0 && idx == key.length() - 1) {
                    ShellEtcdFolderTreeItem folder = folders.get(key);
                    if (folder != null) {
                        folder.kv(kv);
                        continue;
                    }
                }
                String parentPrefix = idx < 0 ? null : key.substring(0, idx + 1);
                ShellEtcdFolderTreeItem parent = parentPrefix == null ? null : folders.get(parentPrefix);
                String name = idx < 0 ? key : key.substring(idx + 1);
                String folderPrefix = (parentPrefix == null ? "" : parentPrefix) + name + "/";
                ShellEtcdFolderTreeItem merged = name.isEmpty() ? null : folders.get(folderPrefix);
                if (merged != null) {
                    merged.kv(kv);
                } else {
                    ShellEtcdKeyTreeItem keyItem = new ShellEtcdKeyTreeItem(treeView, kv);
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
    private void addBuildChild(ShellEtcdTreeItem<?> parent, TreeItem<?> child, List<TreeItem<?>> rootItems,
                               Map<ShellEtcdTreeItem<?>, List<TreeItem<?>>> childrenMap) {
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
    private int countKeys(TreeItem<?> item, Map<ShellEtcdTreeItem<?>, List<TreeItem<?>>> childrenMap) {
        if (item instanceof ShellEtcdKeyTreeItem) {
            return 1;
        }
        if (item instanceof ShellEtcdFolderTreeItem folder) {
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
    private void sortItems(List<TreeItem<?>> items, Map<ShellEtcdTreeItem<?>, List<TreeItem<?>>> childrenMap) {
        items.sort((a, b) -> {
            String nameA = a instanceof ShellEtcdTreeItem<?> item ? item.displayName() : "";
            String nameB = b instanceof ShellEtcdTreeItem<?> item ? item.displayName() : "";
            return CharSequence.compare(nameA == null ? "" : nameA, nameB == null ? "" : nameB);
        });
        for (TreeItem<?> item : items) {
            if (item instanceof ShellEtcdFolderTreeItem folder) {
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
    private void attachChildren(List<TreeItem<?>> items, Map<ShellEtcdTreeItem<?>, List<TreeItem<?>>> childrenMap) {
        for (TreeItem<?> item : items) {
            List<TreeItem<?>> children = childrenMap.get(item);
            if (children != null && item instanceof ShellEtcdFolderTreeItem folder) {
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