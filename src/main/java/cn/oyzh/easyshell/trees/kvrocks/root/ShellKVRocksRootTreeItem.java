package cn.oyzh.easyshell.trees.kvrocks.root;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.trees.kvrocks.ShellKVRocksTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.ShellKVRocksTreeView;
import cn.oyzh.easyshell.trees.kvrocks.database.ShellKVRocksDatabaseTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksKeysTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.server.ShellKVRocksServerTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.subscribe.ShellKVRocksSubscribeTreeItem;
import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.thread.BackgroundService;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * redis树根节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksRootTreeItem extends ShellKVRocksTreeItem<ShellKVRocksRootTreeItemValue> {

    /**
     * 构造redis树根节点
     *
     * @param treeView 树视图
     */
    public ShellKVRocksRootTreeItem(ShellKVRocksTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellKVRocksRootTreeItemValue(this));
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
        ShellKVRocksViewFactory.importData(this.shellConnect(), null);
    }

    /**
     * 导出redis键
     */
    public void exportData() {
        ShellKVRocksViewFactory.exportData(this.shellConnect(), null);
    }

    /**
     * 获取当前键节点数量
     *
     * @return 当前键节点
     */
    public int keyChildrenSize() {
        int size = 0;
        for (ShellKVRocksDatabaseTreeItem dbItem : this.dbItems()) {
            ShellKVRocksKeysTreeItem keysItem = dbItem.getKeysChild();
            if (keysItem != null) {
                size += keysItem.keyChildrenSize();
            }
        }
        return size;
    }

    @Override
    public void loadChild() {
        if (!this.isLoading() && !this.isLoaded()) {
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
            items.add(new ShellKVRocksDatabaseTreeItem(null, this.getTreeView()));
        } else if (this.client().isSentinelMode()) {
            items.add(new ShellKVRocksDatabaseTreeItem(0, this.getTreeView()));
        } else {
            Integer databases = this.client().databases();
            if (databases == null) {
                databases = 16;
            }
            for (int dbIndex = 0; dbIndex < databases; dbIndex++) {
                items.add(new ShellKVRocksDatabaseTreeItem(dbIndex, this.getTreeView()));
            }
        }
        // 订阅、服务器信息
        items.add(new ShellKVRocksSubscribeTreeItem(this.getTreeView()));
        items.add(new ShellKVRocksServerTreeItem(this.getTreeView()));
        this.setChild(items);
        this.expend();
        // 异步更新键数量
        BackgroundService.submit(() -> {
            for (TreeItem<?> child : items) {
                if (child instanceof ShellKVRocksDatabaseTreeItem dbItem) {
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
    public List<ShellKVRocksDatabaseTreeItem> dbItems() {
        List<ShellKVRocksDatabaseTreeItem> items = new ArrayList<>();
        for (RichTreeItem<?> item : this.richChildren()) {
            if (item instanceof ShellKVRocksDatabaseTreeItem dbItem) {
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
    public ShellKVRocksSubscribeTreeItem getSubscribeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellKVRocksSubscribeTreeItem item) {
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
    public ShellKVRocksServerTreeItem getServerChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellKVRocksServerTreeItem item) {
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
    public ShellKVRocksClient client() {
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
