package cn.oyzh.easyshell.tabs.memcached;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.tabs.memcached.home.ShellMemcachedHomeTab;
import cn.oyzh.easyshell.tabs.memcached.node.ShellMemcachedKeyTab;
import cn.oyzh.easyshell.tabs.memcached.query.ShellMemcachedQueryTab;
import cn.oyzh.easyshell.tabs.memcached.server.ShellMemcachedServerTab;
import cn.oyzh.easyshell.tabs.memcached.terminal.ShellMemcachedTerminalTab;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeItem;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.easyshell.trees.memcached.query.ShellMemcachedQueriesTreeItem;
import cn.oyzh.easyshell.trees.memcached.query.ShellMemcachedQueryTreeItem;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;

/**
 * memcached标签页面板，负责各类功能标签的打开、查找与去重
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedTabPane extends RichTabPane {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellMemcachedClient> clientProperty;

    /**
     * 键树
     */
    private ShellMemcachedTreeView treeView;

    /**
     * 是否正在关闭
     */
    private boolean closing;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellMemcachedClient client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellMemcachedClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 客户端属性
     *
     * @return 结果
     */
    public SimpleObjectProperty<ShellMemcachedClient> clientProperty() {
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
    public void setTreeView(ShellMemcachedTreeView treeView) {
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
    public ShellMemcachedHomeTab getHomeTab() {
        return super.getTab(ShellMemcachedHomeTab.class);
    }

    /**
     * 初始化主页tab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellMemcachedHomeTab());
        }
    }

    /**
     * 关闭主页tab
     */
    public void closeHomeTab() {
        super.closeTab(ShellMemcachedHomeTab.class);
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
     * @param item 键节点
     */
    public void openKey(ShellMemcachedTreeItem<?> item) {
        if (item == null || item.key() == null) {
            return;
        }
        ShellMemcachedKeyTab tab = this.getKeyTab(item.key());
        if (tab == null) {
            tab = new ShellMemcachedKeyTab();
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
    private ShellMemcachedKeyTab getKeyTab(String key) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMemcachedKeyTab keyTab && StringUtil.equals(key, keyTab.key())) {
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
        ShellMemcachedKeyTab tab = this.getKeyTab(key);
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
        ShellMemcachedKeyTab tab = this.getKeyTab(key);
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
        ShellMemcachedKeyTab tab = this.getKeyTab(key);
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
        ShellMemcachedServerTab tab = this.getTab(ShellMemcachedServerTab.class);
        if (tab == null) {
            tab = new ShellMemcachedServerTab();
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
        ShellMemcachedTerminalTab tab = this.getTab(ShellMemcachedTerminalTab.class);
        if (tab == null) {
            tab = new ShellMemcachedTerminalTab();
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
    public void openQuery(ShellMemcachedQueryTreeItem item) {
        ShellQuery query = item.value();
        ShellMemcachedQueryTab tab = this.getQueryTab(query.getUid());
        if (tab == null) {
            tab = new ShellMemcachedQueryTab();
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
    public void openNewQuery(ShellMemcachedQueriesTreeItem queriesItem) {
        ShellQuery query = new ShellQuery();
        ShellMemcachedQueryTab tab = new ShellMemcachedQueryTab();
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
    public ShellMemcachedQueryTab getQueryTab(String queryId) {
        if (StringUtil.isBlank(queryId)) {
            return null;
        }
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMemcachedQueryTab queryTab && StringUtil.equals(queryId, queryTab.queryId())) {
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
        ShellMemcachedQueryTab tab = this.getQueryTab(queryId);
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
        ShellMemcachedQueryTab tab = this.getQueryTab(queryId);
        if (tab != null) {
            tab.closeTab();
        }
    }
}
