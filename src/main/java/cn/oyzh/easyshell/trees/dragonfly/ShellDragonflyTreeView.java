package cn.oyzh.easyshell.trees.dragonfly;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.dragonfly.ShellDragonflyKeyFlushedEvent;
import cn.oyzh.easyshell.event.dragonfly.ShellDragonflyKeysCopiedEvent;
import cn.oyzh.easyshell.event.dragonfly.ShellDragonflyKeysMovedEvent;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.tabs.dragonfly.ShellDragonflyTabPane;
import cn.oyzh.easyshell.trees.dragonfly.database.ShellDragonflyDatabaseTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeysTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.query.ShellDragonflyQueryTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.root.ShellDragonflyRootTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.event.FXEventListener;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.util.Callback;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * dragonfly树视图
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyTreeView extends RichTreeView implements FXEventListener {

    /**
     * dragonfly客户端
     */
    private ShellDragonflyClient client;

    /**
     * 标签页面板
     */
    private ShellDragonflyTabPane tabPane;

    /**
     * 设置dragonfly客户端
     *
     * @param client dragonfly客户端
     */
    public void setClient(ShellDragonflyClient client) {
        this.client = client;
        FXUtil.runWait(() -> this.setRoot(new ShellDragonflyRootTreeItem(this)));
    }

    /**
     * 获取dragonfly客户端
     *
     * @return dragonfly客户端
     */
    public ShellDragonflyClient getClient() {
        return this.client;
    }

    /**
     * 获取标签页面板
     *
     * @return 标签页面板
     */
    public ShellDragonflyTabPane getTabPane() {
        return tabPane;
    }

    /**
     * 设置标签页面板
     *
     * @param tabPane 标签页面板
     */
    public void setTabPane(ShellDragonflyTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取shell连接信息
     *
     * @return shell连接信息
     */
    public ShellConnect shellConnect() {
        return this.client.shellConnect();
    }

    @Override
    protected void initTreeView() {
        this.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) param -> new RichTreeCell<>());
        super.initTreeView();
    }

    @Override
    public ShellDragonflyTreeItemFilter getItemFilter() {
        try {
            // 初始化过滤器
            if (this.itemFilter == null) {
                this.itemFilter = new ShellDragonflyTreeItemFilter();
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyTreeView.", ex);
        }
        return (ShellDragonflyTreeItemFilter) this.itemFilter;
    }

    @Override
    public ShellDragonflyRootTreeItem root() {
        return (ShellDragonflyRootTreeItem) super.root();
    }

    /**
     * 获取数据库节点列表
     *
     * @return 数据库节点列表
     */
    public List<ShellDragonflyDatabaseTreeItem> dbItems() {
        List<TreeItem<?>> list = this.root().getChildren();
        List<ShellDragonflyDatabaseTreeItem> items = new ArrayList<>();
        for (TreeItem<?> item : list) {
            if (item instanceof ShellDragonflyDatabaseTreeItem dbItem) {
                items.add(dbItem);
            }
        }
        return items;
    }

    /**
     * 打开键标签页
     *
     * @param item 键节点
     */
    public void openKey(ShellDragonflyKeyTreeItem item) {
        if (this.tabPane != null) {
            this.tabPane.openKey(item);
        }
    }

    /**
     * 关闭键标签页
     *
     * @param dbIndex 数据库索引
     * @param key     键名称
     */
    public void closeKeyTab(int dbIndex, String key) {
        if (this.tabPane != null) {
            this.tabPane.closeKeyTab(dbIndex, key);
        }
    }

    /**
     * 打开查询标签页
     *
     * @param item 查询节点
     */
    public void openQuery(ShellDragonflyQueryTreeItem item) {
        if (this.tabPane != null) {
            this.tabPane.openQuery(item);
        }
    }

    /**
     * 新增查询标签页
     *
     * @param dbItem 数据库节点
     */
    public void openNewQuery(ShellDragonflyDatabaseTreeItem dbItem) {
        if (this.tabPane != null) {
            this.tabPane.openNewQuery(dbItem);
        }
    }

    /**
     * 重命名查询标签页
     *
     * @param queryId 查询id
     * @param name    查询名称
     */
    public void renameQueryTab(String queryId, String name) {
        if (this.tabPane != null) {
            this.tabPane.renameQueryTab(queryId, name);
        }
    }

    /**
     * 关闭查询标签页
     *
     * @param queryId 查询id
     */
    public void closeQueryTab(String queryId) {
        if (this.tabPane != null) {
            this.tabPane.closeQueryTab(queryId);
        }
    }

    /**
     * 打开终端标签页
     *
     * @param dbItem 数据库节点
     */
    public void openTerminal(ShellDragonflyDatabaseTreeItem dbItem) {
        if (this.tabPane != null) {
            this.tabPane.openTerminal(dbItem);
        }
    }

    /**
     * 打开订阅标签页
     */
    public void openSubscribe() {
        if (this.tabPane != null) {
            this.tabPane.openSubscribe();
        }
    }

    /**
     * 打开服务器信息标签页
     */
    public void openServer() {
        if (this.tabPane != null) {
            this.tabPane.openServer();
        }
    }

    /**
     * 键刷新事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onKeyFlushed(ShellDragonflyKeyFlushedEvent event) {
        if (event.getConnect() != this.shellConnect()) {
            return;
        }
        for (ShellDragonflyDatabaseTreeItem item : this.dbItems()) {
            if (Objects.equals(item.dbIndex(), event.data())) {
                this.reloadKeys(item);
                break;
            }
        }
    }

    /**
     * 重载键节点
     *
     * @param dbItem 数据库节点
     */
    private void reloadKeys(ShellDragonflyDatabaseTreeItem dbItem) {
        ShellDragonflyKeysTreeItem keysItem = dbItem.getKeysChild();
        if (keysItem == null) {
            return;
        }
        if (keysItem.isLoaded()) {
            keysItem.reloadChild();
        } else {// 未加载时仅刷新键数量
            BackgroundService.submit(() -> {
                keysItem.flushDbSize();
                keysItem.refresh();
            });
        }
    }

    /**
     * 键复制事件
     *
     * @param dbIndex 目标库
     */
    public void keyCopied(int dbIndex) {
        for (ShellDragonflyDatabaseTreeItem item : this.dbItems()) {
            if (dbIndex == item.dbIndex()) {
                this.reloadKeys(item);
                break;
            }
        }
    }

    /**
     * 键移动事件
     *
     * @param dbIndex 目标库
     */
    public void keyMoved(int dbIndex) {
        for (ShellDragonflyDatabaseTreeItem item : this.dbItems()) {
            if (dbIndex == item.dbIndex()) {
                this.reloadKeys(item);
                break;
            }
        }
    }

    /**
     * 多个键复制事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onKeysCopied(ShellDragonflyKeysCopiedEvent event) {
        // 检查连接
        if (event.getConnect() != this.shellConnect()) {
            return;
        }
        // 目标库刷新节点
        for (ShellDragonflyDatabaseTreeItem item : this.dbItems()) {
            if (event.getTargetDB() == item.dbIndex()) {
                this.reloadKeys(item);
                break;
            }
        }
    }

    /**
     * 多个键移动事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onKeysMoved(ShellDragonflyKeysMovedEvent event) {
        // 检查连接
        if (event.getConnect() != this.shellConnect()) {
            return;
        }
        // 来源库、目标库刷新节点
        for (ShellDragonflyDatabaseTreeItem item : this.dbItems()) {
            if (event.getTargetDB() == item.dbIndex() || event.getSourceDB() == item.dbIndex()) {
                this.reloadKeys(item);
            }
        }
    }

    /**
     * 加载节点
     */
    public void loadItems() {
        this.disable();
        try {
            this.root().loadChild();
        } finally {
            this.enable();
        }
    }

    @Override
    public synchronized void sortAsc() {
        RichTreeItem<?> item = this.getSelectedItem();
        for (ShellDragonflyDatabaseTreeItem dbItem : this.dbItems()) {
            ShellDragonflyKeysTreeItem keysItem = dbItem.getKeysChild();
            if (keysItem != null) {
                keysItem.sortAsc();
            }
        }
        if (item != null) {
            this.select(item);
        }
        this.refresh();
    }

    @Override
    public synchronized void sortDesc() {
        RichTreeItem<?> item = this.getSelectedItem();
        for (ShellDragonflyDatabaseTreeItem dbItem : this.dbItems()) {
            ShellDragonflyKeysTreeItem keysItem = dbItem.getKeysChild();
            if (keysItem != null) {
                keysItem.sortDesc();
            }
        }
        if (item != null) {
            this.select(item);
        }
        this.refresh();
    }
}
