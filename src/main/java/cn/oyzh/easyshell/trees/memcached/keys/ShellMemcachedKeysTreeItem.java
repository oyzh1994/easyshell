package cn.oyzh.easyshell.trees.memcached.keys;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeItem;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.easyshell.trees.memcached.key.ShellMemcachedKeyTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * memcached键空间分类节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeysTreeItem extends ShellMemcachedTreeItem<ShellMemcachedKeysTreeItemValue> {

    /**
     * 键总数
     */
    private int keyCount;

    /**
     * 构造键空间分类节点
     *
     * @param treeView 树视图
     */
    public ShellMemcachedKeysTreeItem(ShellMemcachedTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellMemcachedKeysTreeItemValue(this));
        // 展开时异步加载键列表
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
            ShellMemcachedTreeView treeView = this.getTreeView();
            ShellMemcachedClient client = this.client();
            // 获取键列表（优先使用 metadump，便于展示 TTL）
            List<ShellMemcachedKeyItem> keys = client.keyList(0);
            keys.sort(Comparator.comparing(ShellMemcachedKeyItem::getKey, String.CASE_INSENSITIVE_ORDER));
            this.keyCount = keys.size();
            // 后台线程构造节点
            List<TreeItem<?>> items = new ArrayList<>(keys.size());
            for (ShellMemcachedKeyItem key : keys) {
                items.add(new ShellMemcachedKeyTreeItem(treeView, key));
            }
            // FX线程挂载
            FXUtil.runWait(() -> {
                this.setChild(items);
                this.refresh();
            });
            this.setLoaded(true);
        } finally {
            this.setLoading(false);
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(5);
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
        this.getTreeView().addKey();
    }
}
