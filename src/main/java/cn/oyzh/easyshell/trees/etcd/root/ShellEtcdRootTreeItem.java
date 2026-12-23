package cn.oyzh.easyshell.trees.etcd.root;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeItem;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.trees.etcd.folder.ShellEtcdFolderTreeItem;
import cn.oyzh.easyshell.trees.etcd.key.ShellEtcdKeyTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * etcd键空间根节点
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdRootTreeItem extends ShellEtcdTreeItem<ShellEtcdRootTreeItemValue> {

    /**
     * 键总数
     */
    private int keyCount;

    /**
     * 构造etcd键空间根节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdRootTreeItem(ShellEtcdTreeView treeView) {
        super(treeView);
        this.setValue(new ShellEtcdRootTreeItemValue(this));
    }

    /**
     * 获取键总数
     *
     * @return 键总数
     */
    public int getKeyCount() {
        return keyCount;
    }

    @Override
    public boolean isRootItem() {
        return true;
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public void loadChild() {
        try {
            this.setLoading(true);
            // 全量扫描键空间
            List<ShellEtcdKV> kvs = this.client().keys("");
            this.keyCount = kvs.size();
            // 在后台线程构造节点关系
            List<TreeItem<?>> rootItems = new ArrayList<>(kvs.size());
            Map<ShellEtcdTreeItem<?>, List<TreeItem<?>>> childrenMap = new IdentityHashMap<>();
            Map<String, ShellEtcdFolderTreeItem> folders = new HashMap<>();
            for (ShellEtcdKV kv : kvs) {
                String key = kv.keyText();
                ShellEtcdTreeItem<?> parent = null;
                int from = 0;
                while (true) {
                    int idx = key.indexOf('/', from);
                    if (idx < 0) {
                        break;
                    }
                    String prefix = key.substring(0, idx + 1);
                    ShellEtcdFolderTreeItem folder = folders.get(prefix);
                    if (folder == null) {
                        folder = new ShellEtcdFolderTreeItem(this.getTreeView(), prefix);
                        folders.put(prefix, folder);
                        if (parent == null) {
                            rootItems.add(folder);
                        } else {
                            childrenMap.computeIfAbsent(parent, k -> new ArrayList<>()).add(folder);
                        }
                    }
                    parent = folder;
                    from = idx + 1;
                }
                ShellEtcdKeyTreeItem keyItem = new ShellEtcdKeyTreeItem(this.getTreeView(), kv);
                if (parent == null) {
                    rootItems.add(keyItem);
                } else {
                    childrenMap.computeIfAbsent(parent, k -> new ArrayList<>()).add(keyItem);
                }
            }
            // 在FX线程一次性挂载节点
            FXUtil.runWait(() -> {
                this.attachChildren(rootItems, childrenMap);
                this.setChild(rootItems);
            });
            this.setLoaded(true);
        } finally {
            this.setLoading(false);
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
        FXMenuItem refresh = MenuItemHelper.refreshData(this::reloadChild);
        items.add(refresh);
        FXMenuItem expandAll = MenuItemHelper.expandAll(this::expandAllChildren);
        items.add(expandAll);
        FXMenuItem collapseAll = MenuItemHelper.collapseAll(this::collapseAllChildren);
        items.add(collapseAll);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (this.isExpanded()) {
            this.collapse();
        } else {
            this.expend();
        }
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
        String key = this.getTreeView().promptAddKey(null);
        if (key != null) {
            this.getTreeView().addKey(key);
        }
    }
}