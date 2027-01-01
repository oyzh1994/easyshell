package cn.oyzh.easyshell.trees.garnet.database;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.trees.garnet.ShellGarnetTreeItem;
import cn.oyzh.easyshell.trees.garnet.ShellGarnetTreeView;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetKeysTreeItem;
import cn.oyzh.easyshell.trees.garnet.query.ShellGarnetQueriesTreeItem;
import cn.oyzh.easyshell.trees.garnet.terminal.ShellGarnetTerminalTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * redis数据库树节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetDatabaseTreeItem extends ShellGarnetTreeItem<ShellGarnetDatabaseTreeItemValue> {

    /**
     * 当前db索引
     */
    private final Integer dbIndex;

    /**
     * 获取当前db索引
     *
     * @return db索引
     */
    public Integer dbIndex() {
        return dbIndex;
    }

    /**
     * 当前值
     */
    private final String value;

    /**
     * 获取当前值
     *
     * @return 当前值
     */
    public String value() {
        return value;
    }

    /**
     * 键数量
     */
    private Long dbSize;

    /**
     * 获取键数量
     *
     * @return 键数量
     */
    public Long dbSize() {
        return dbSize;
    }

    /**
     * 刷新键数量
     */
    public synchronized void flushDbSize() {
        try {
            if (!this.isSentinelMode()) {
                this.dbSize = this.client().dbSize(this.dbIndex);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    /**
     * 构造redis数据库节点
     *
     * @param dbIndex  db索引
     * @param treeView 树视图
     */
    public ShellGarnetDatabaseTreeItem(Integer dbIndex, ShellGarnetTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(false);
        this.dbIndex = dbIndex == null ? 0 : dbIndex;
        this.value = dbIndex == null ? I18nHelper.cluster() : "db" + dbIndex;
        this.setValue(new ShellGarnetDatabaseTreeItemValue(this));
        // 展开时加载子节点
        this.expandedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue && !this.isLoaded() && !this.isLoading()) {
                this.loadChild();
            }
        });
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(1);
        FXMenuItem refresh = MenuItemHelper.refreshData(this::reloadChild);
        items.add(refresh);
        return items;
    }

    /**
     * 是否cluster集群模式
     *
     * @return 结果
     */
    public boolean isClusterMode() {
        return this.client().isClusterMode();
    }

    /**
     * 是否哨兵模式
     *
     * @return 结果
     */
    public boolean isSentinelMode() {
        return this.client().isSentinelMode();
    }

    /**
     * 获取redis客户端
     *
     * @return redis客户端
     */
    public ShellGarnetClient client() {
        return getTreeView().getClient();
    }

    /**
     * 获取redis信息
     *
     * @return redis信息
     */
    public ShellConnect shellConnect() {
        return this.client().shellConnect();
    }

    @Override
    public int compareTo(Object o) {
        if (o instanceof ShellGarnetDatabaseTreeItem item) {
            return Comparator.comparingInt(ShellGarnetDatabaseTreeItem::dbIndex).compare(this, item);
        }
        return super.compareTo(o);
    }

    @Override
    public void loadChild() {
        if (!this.isLoading() && !this.isLoaded()) {
            this.setLoaded(true);
            this.setLoading(true);
            Task task = TaskBuilder.newBuilder()
                    .onStart(() -> {
                        List<TreeItem<?>> childes = new ArrayList<>();
                        // 哨兵模式不支持键操作
                        if (!this.isSentinelMode()) {
                            childes.add(new ShellGarnetKeysTreeItem(this, this.getTreeView()));
                        }
                        childes.add(new ShellGarnetQueriesTreeItem(this, this.getTreeView()));
                        childes.add(new ShellGarnetTerminalTreeItem(this, this.getTreeView()));
                        super.setChild(childes);
                    })
                    .onSuccess(this::expend)
                    .onError(ex -> {
                        this.setLoaded(false);
                        MessageBox.exception(ex, this.getWindow());
                    })
                    .onFinish(() -> this.setLoading(false))
                    .build();
            super.startWaiting(task);
        }
    }

    /**
     * 获取键列表节点
     *
     * @return 键列表节点
     */
    public ShellGarnetKeysTreeItem getKeysChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellGarnetKeysTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取查询节点
     *
     * @return 查询节点
     */
    public ShellGarnetQueriesTreeItem getQueryChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellGarnetQueriesTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取终端节点
     *
     * @return 终端节点
     */
    public ShellGarnetTerminalTreeItem getTerminalChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellGarnetTerminalTreeItem item) {
                return item;
            }
        }
        return null;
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
