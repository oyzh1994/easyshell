package cn.oyzh.easyshell.tabs.etcd;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.tabs.etcd.auth.ShellEtcdAuthTab;
import cn.oyzh.easyshell.tabs.etcd.home.ShellEtcdHomeTab;
import cn.oyzh.easyshell.tabs.etcd.node.ShellEtcdKeyTab;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryTab;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdServerTab;
import cn.oyzh.easyshell.tabs.etcd.terminal.ShellEtcdTerminalTab;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeItem;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.trees.etcd.query.ShellEtcdQueriesTreeItem;
import cn.oyzh.easyshell.trees.etcd.query.ShellEtcdQueryTreeItem;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd标签页面板，负责各类功能标签的打开、查找与去重
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdTabPane extends RichTabPane {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellEtcdClient> clientProperty;

    /**
     * 键树
     */
    private ShellEtcdTreeView treeView;

    /**
     * 是否正在关闭
     */
    private boolean closing;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellEtcdClient client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellEtcdClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 客户端属性
     *
     * @return 结果
     */
    public SimpleObjectProperty<ShellEtcdClient> clientProperty() {
        if (this.clientProperty == null) {
            this.clientProperty = new SimpleObjectProperty<>();
        }
        return this.clientProperty;
    }

    /**
     * 设置键树
     *
     * @param treeView 键树
     */
    public void setTreeView(ShellEtcdTreeView treeView) {
        this.treeView = treeView;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.initHomeTab();
        // 监听tab
        this.getTabs().addListener((ListChangeListener<? super Tab>) (c) -> {
            while (c.next()) {
                if (c.wasAdded() || c.wasRemoved()) {
                    TaskManager.startDelay(this::flushHomeTab, 100);
                }
            }
        });
    }

    /**
     * 刷新主页标签
     */
    private void flushHomeTab() {
        if (this.closing) {
            return;
        }
        if (this.getTabs().isEmpty()) {
            this.initHomeTab();
        } else if (this.getTabs().size() > 1) {
            this.closeHomeTab();
        }
    }

    /**
     * 获取主页tab
     *
     * @return 主页tab
     */
    public ShellEtcdHomeTab getHomeTab() {
        return super.getTab(ShellEtcdHomeTab.class);
    }

    /**
     * 初始化主页tab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellEtcdHomeTab());
        }
    }

    /**
     * 关闭主页tab
     */
    public void closeHomeTab() {
        super.closeTab(ShellEtcdHomeTab.class);
    }

    /**
     * 关闭全部tab
     */
    public void closeAllTabs() {
        this.closing = true;
        List<Tab> tabs = new ArrayList<>(this.getTabs());
        for (Tab tab : tabs) {
            if (tab instanceof FXTab fxTab) {
                fxTab.closeTab();
            } else {
                this.removeTab(tab);
            }
        }
    }

    /**
     * 打开键标签页
     *
     * @param item 键节点（键节点或承载键的目录节点）
     */
    public void openKey(ShellEtcdTreeItem<?> item) {
        if (item == null || !item.hasKey()) {
            return;
        }
        ShellEtcdKeyTab tab = this.getKeyTab(item.key());
        if (tab == null) {
            tab = new ShellEtcdKeyTab();
            this.addTab(tab);
            tab.init(item.client(), item.key(), this.treeView);
        }
        this.select(tab);
    }

    /**
     * 获取键标签页
     *
     * @param key 键
     * @return 键标签页
     */
    private ShellEtcdKeyTab getKeyTab(String key) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellEtcdKeyTab keyTab && StringUtil.equals(key, keyTab.key())) {
                return keyTab;
            }
        }
        return null;
    }

    /**
     * 刷新键标签页的TTL展示
     *
     * @param key 键
     */
    public void refreshKeyTtl(String key) {
        ShellEtcdKeyTab tab = this.getKeyTab(key);
        if (tab != null && tab.controller() != null) {
            tab.controller().refreshTtl();
        }
    }

    /**
     * 重新加载键标签页的数据
     *
     * @param key 键
     */
    public void refreshKeyData(String key) {
        ShellEtcdKeyTab tab = this.getKeyTab(key);
        if (tab != null && tab.controller() != null) {
            tab.controller().reloadData(true);
        }
    }

    /**
     * 关闭键标签页
     *
     * @param key 键
     */
    public void closeKeyTab(String key) {
        ShellEtcdKeyTab tab = this.getKeyTab(key);
        if (tab != null) {
            tab.closeTab();
        }
    }

    /**
     * 打开服务端标签页
     */
    public void openServer() {
        if (this.getClient() == null) {
            return;
        }
        ShellEtcdServerTab tab = this.getTab(ShellEtcdServerTab.class);
        if (tab == null) {
            tab = new ShellEtcdServerTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }

    /**
     * 打开终端标签页
     */
    public void openTerminal() {
        if (this.getClient() == null) {
            return;
        }
        ShellEtcdTerminalTab tab = this.getTab(ShellEtcdTerminalTab.class);
        if (tab == null) {
            tab = new ShellEtcdTerminalTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }

    /**
     * 打开用户管理标签页
     */
    public void openAuth() {
        if (this.getClient() == null) {
            return;
        }
        ShellEtcdAuthTab tab = this.getTab(ShellEtcdAuthTab.class);
        if (tab == null) {
            tab = new ShellEtcdAuthTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }

    /**
     * 打开查询标签页
     *
     * @param item 查询节点
     */
    public void openQuery(ShellEtcdQueryTreeItem item) {
        ShellQuery query = item.value();
        ShellEtcdQueryTab tab = this.getQueryTab(query.getUid());
        if (tab == null) {
            tab = new ShellEtcdQueryTab();
            this.addTab(tab);
            tab.init(query, item.parent());
        }
        this.select(tab);
    }

    /**
     * 新增查询标签页
     *
     * @param queriesItem 查询分类节点
     */
    public void openNewQuery(ShellEtcdQueriesTreeItem queriesItem) {
        ShellQuery query = new ShellQuery();
        ShellEtcdQueryTab tab = new ShellEtcdQueryTab();
        this.addTab(tab);
        tab.init(query, queriesItem);
        this.select(tab);
    }

    /**
     * 获取查询标签页
     *
     * @param queryId 查询id
     * @return 查询标签页
     */
    public ShellEtcdQueryTab getQueryTab(String queryId) {
        if (StringUtil.isBlank(queryId)) {
            return null;
        }
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellEtcdQueryTab queryTab && StringUtil.equals(queryId, queryTab.queryId())) {
                return queryTab;
            }
        }
        return null;
    }

    /**
     * 重命名查询标签页
     *
     * @param queryId 查询id
     * @param name    查询名称
     */
    public void renameQueryTab(String queryId, String name) {
        ShellEtcdQueryTab tab = this.getQueryTab(queryId);
        if (tab != null) {
            tab.rename(name);
        }
    }

    /**
     * 关闭查询标签页
     *
     * @param queryId 查询id
     */
    public void closeQueryTab(String queryId) {
        ShellEtcdQueryTab tab = this.getQueryTab(queryId);
        if (tab != null) {
            tab.closeTab();
        }
    }
}