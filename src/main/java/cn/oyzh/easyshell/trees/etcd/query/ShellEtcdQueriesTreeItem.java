package cn.oyzh.easyshell.trees.etcd.query;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeItem;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd查询分类节点
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueriesTreeItem extends ShellEtcdTreeItem<ShellEtcdQueriesTreeItemValue> {

    /**
     * 查询数量缓存
     */
    private Integer querySize;

    /**
     * 构造查询分类节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdQueriesTreeItem(ShellEtcdTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        this.setValue(new ShellEtcdQueriesTreeItemValue(this));
        // 展开时加载查询
        this.expandedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue && !this.isLoaded() && !this.isLoading()) {
                this.loadChild();
            }
        });
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem addQuery = MenuItemHelper.addQuery(this::addQuery);
        items.add(addQuery);
        FXMenuItem reload = MenuItemHelper.refreshData(this::reloadChild);
        items.add(reload);
        return items;
    }

    /**
     * 新增查询
     */
    private void addQuery() {
        this.getTreeView().openNewQuery(this);
    }

    @Override
    public void loadChild() {
        if (!this.isLoading() && !this.isLoaded()) {
            Task task = TaskBuilder.newBuilder()
                    .onStart(() -> {
                        this.setLoaded(true);
                        this.setLoading(true);
                        List<TreeItem<?>> list = new ArrayList<>();
                        for (ShellQuery query : this.queries()) {
                            list.add(new ShellEtcdQueryTreeItem(query, this.getTreeView()));
                        }
                        this.setChild(list);
                    })
                    .onSuccess(this::expend)
                    .onError(ex -> {
                        this.setLoaded(false);
                        MessageBox.exception(ex, this.getWindow());
                    })
                    .onFinish(() -> {
                        this.setLoading(false);
                        this.doFilter();
                    })
                    .build();
            this.startWaiting(task);
        }
    }

    @Override
    public void reloadChild() {
        this.clearQuerySize();
        super.reloadChild();
    }

    /**
     * 获取查询列表
     *
     * @return 查询列表
     */
    private List<ShellQuery> queries() {
        try {
            List<ShellQuery> queries = ShellQueryStore.INSTANCE.list(this.client().iid());
            return queries == null ? List.of() : queries;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return List.of();
    }

    /**
     * 新增查询子节点
     *
     * @param query 查询对象
     */
    public void addQuery(ShellQuery query) {
        this.addChild(new ShellEtcdQueryTreeItem(query, this.getTreeView()));
        this.sortChild(this.isSortAsc());
        this.clearQuerySize();
        this.refresh();
    }

    @Override
    public void onPrimaryDoubleClick() {
        // JavaFX TreeCell 默认会在双击时切换展开/收起，这里只处理未加载时的加载
        if (!this.isLoaded()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }

    /**
     * 获取查询数量
     *
     * @return 查询数量
     */
    public int querySize() {
        return this.queries().size();
    }

    /**
     * 获取查询数量（带缓存）
     *
     * @return 查询数量
     */
    public Integer getQuerySize() {
        if (this.querySize == null) {
            this.querySize = this.querySize();
        }
        return this.querySize;
    }

    /**
     * 清空查询数量缓存
     */
    public void clearQuerySize() {
        this.querySize = null;
    }

    /**
     * 获取etcd客户端
     *
     * @return etcd客户端
     */
    public ShellEtcdClient client() {
        return this.getTreeView().client();
    }

    /**
     * 获取etcd连接信息
     *
     * @return etcd连接信息
     */
    public ShellConnect connect() {
        return this.getTreeView().connect();
    }
}