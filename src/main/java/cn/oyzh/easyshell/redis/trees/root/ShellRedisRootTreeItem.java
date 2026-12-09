package cn.oyzh.easyshell.redis.trees.root;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.redis.trees.ShellRedisTreeItem;
import cn.oyzh.easyshell.redis.trees.ShellRedisTreeView;
import cn.oyzh.easyshell.redis.trees.database.ShellRedisDatabaseTreeItem;
import cn.oyzh.easyshell.redis.trees.key.ShellRedisKeysTreeItem;
import cn.oyzh.easyshell.redis.trees.server.ShellRedisServerTreeItem;
import cn.oyzh.easyshell.redis.trees.subscribe.ShellRedisSubscribeTreeItem;
import cn.oyzh.easyshell.redis.util.ShellRedisViewFactory;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.thread.BackgroundService;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * redis树根节点
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellRedisRootTreeItem extends ShellRedisTreeItem<ShellRedisRootTreeItemValue> {

    /**
     * 构造redis树根节点
     *
     * @param treeView 树视图
     */
    public ShellRedisRootTreeItem(ShellRedisTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellRedisRootTreeItemValue(this));
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        // 重载
        FXMenuItem reload = MenuItemHelper.reloadDatabase(this::reloadChild);
        // 导入数据
        FXMenuItem importData = MenuItemHelper.importData(this::importData);
        // 导出数据
        FXMenuItem exportData = MenuItemHelper.exportData(this::exportData);
        items.add(reload);
        items.add(importData);
        items.add(exportData);
        return items;
    }

    /**
     * 导入redis键
     */
    public void importData() {
        ShellRedisViewFactory.importData(this.shellConnect(), null);
    }

    /**
     * 导出redis键
     */
    public void exportData() {
        ShellRedisViewFactory.exportData(this.shellConnect(), null);
    }

    @Override
    public void reloadChild() {
        this.clearChild();
        this.setLoaded(false);
        this.loadChild();
    }

    /**
     * 获取当前键节点数量
     *
     * @return 当前键节点
     */
    public int keyChildrenSize() {
        int size = 0;
        for (ShellRedisDatabaseTreeItem dbItem : this.dbItems()) {
            ShellRedisKeysTreeItem keysItem = dbItem.getKeysChild();
            if (keysItem != null) {
                size += keysItem.keyChildrenSize();
            }
        }
        return size;
    }

    @Override
    public void loadChild() {
        if (!this.isLoading()) {
            Task task = TaskBuilder.newBuilder()
                    .onSuccess(this::refresh)
                    .onStart(this::loadDatabase)
                    .onError(ex -> MessageBox.exception(ex, this.getWindow()))
                    .onFinish(this::expend)
                    .build();
            this.startWaiting(task);
        }
    }

    /**
     * 加载数据库
     */
    protected void loadDatabase() {
        List<TreeItem<?>> items = new ArrayList<>();
        // 集群模式、哨兵模式只有一个数据库节点
        if (this.client().isClusterMode()) {
            items.add(new ShellRedisDatabaseTreeItem(null, this.getTreeView()));
        } else if (this.client().isSentinelMode()) {
            items.add(new ShellRedisDatabaseTreeItem(0, this.getTreeView()));
        } else {
            Integer databases = this.client().databases();
            if (databases == null) {
                databases = 16;
            }
            for (int dbIndex = 0; dbIndex < databases; dbIndex++) {
                items.add(new ShellRedisDatabaseTreeItem(dbIndex, this.getTreeView()));
            }
        }
        // 订阅、服务器信息
        items.add(new ShellRedisSubscribeTreeItem(this.getTreeView()));
        items.add(new ShellRedisServerTreeItem(this.getTreeView()));
        this.setChild(items);
        this.expend();
        // 异步更新键数量
        BackgroundService.submit(() -> {
            for (TreeItem<?> child : items) {
                if (child instanceof ShellRedisDatabaseTreeItem dbItem) {
                    dbItem.flushDbSize();
                    this.refresh();
                }
            }
        });
    }

    /**
     * 获取数据库节点列表
     *
     * @return 数据库节点列表
     */
    public List<ShellRedisDatabaseTreeItem> dbItems() {
        List<ShellRedisDatabaseTreeItem> items = new ArrayList<>();
        for (RichTreeItem<?> item : this.richChildren()) {
            if (item instanceof ShellRedisDatabaseTreeItem dbItem) {
                items.add(dbItem);
            }
        }
        return items;
    }

    /**
     * 获取订阅节点
     *
     * @return 订阅节点
     */
    public ShellRedisSubscribeTreeItem getSubscribeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellRedisSubscribeTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取服务器信息节点
     *
     * @return 服务器信息节点
     */
    public ShellRedisServerTreeItem getServerChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellRedisServerTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取shell连接信息
     *
     * @return shell连接信息
     */
    public ShellConnect shellConnect() {
        return this.getTreeView().shellConnect();
    }

    /**
     * 获取redis客户端
     *
     * @return redis客户端
     */
    public ShellRedisClientV2 client() {
        return this.getTreeView().getClient();
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (this.isLoaded()) {
            super.onPrimaryDoubleClick();
        } else {
            this.loadChild();
        }
    }
}
