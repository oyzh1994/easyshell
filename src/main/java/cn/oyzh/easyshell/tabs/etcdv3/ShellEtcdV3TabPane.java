package cn.oyzh.easyshell.tabs.etcdv3;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.tabs.etcdv3.auth.ShellEtcdV3AuthTab;
import cn.oyzh.easyshell.tabs.etcdv3.home.ShellEtcdV3HomeTab;
import cn.oyzh.easyshell.tabs.etcdv3.node.ShellEtcdV3KeyTab;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryTab;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3ServerTab;
import cn.oyzh.easyshell.tabs.etcdv3.terminal.ShellEtcdV3TerminalTab;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeItem;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.easyshell.trees.etcdv3.query.ShellEtcdV3QueriesTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.query.ShellEtcdV3QueryTreeItem;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3标签页面板，负责各类功能标签的打开、查找与去重
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3TabPane extends RichTabPane {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellEtcdV3Client> clientProperty;

    /**
     * 键树
     */
    private ShellEtcdV3TreeView treeView;

    /**
     * 是否正在关闭
     */
    private boolean closing;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellEtcdV3Client client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellEtcdV3Client getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 客户端属性
     *
     * @return 结果
     */
    public SimpleObjectProperty<ShellEtcdV3Client> clientProperty() {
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
    public void setTreeView(ShellEtcdV3TreeView treeView) {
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
    public ShellEtcdV3HomeTab getHomeTab() {
        return super.getTab(ShellEtcdV3HomeTab.class);
    }

    /**
     * 初始化主页tab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellEtcdV3HomeTab());
        }
    }

    /**
     * 关闭主页tab
     */
    public void closeHomeTab() {
        super.closeTab(ShellEtcdV3HomeTab.class);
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
    public void openKey(ShellEtcdV3TreeItem<?> item) {
        if (item == null || !item.hasKey()) {
            return;
        }
        ShellEtcdV3KeyTab tab = this.getKeyTab(item.key());
        if (tab == null) {
            tab = new ShellEtcdV3KeyTab();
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
    private ShellEtcdV3KeyTab getKeyTab(String key) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellEtcdV3KeyTab keyTab && StringUtil.equals(key, keyTab.key())) {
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
        ShellEtcdV3KeyTab tab = this.getKeyTab(key);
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
        ShellEtcdV3KeyTab tab = this.getKeyTab(key);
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
        ShellEtcdV3KeyTab tab = this.getKeyTab(key);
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
        ShellEtcdV3ServerTab tab = this.getTab(ShellEtcdV3ServerTab.class);
        if (tab == null) {
            tab = new ShellEtcdV3ServerTab();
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
        ShellEtcdV3TerminalTab tab = this.getTab(ShellEtcdV3TerminalTab.class);
        if (tab == null) {
            tab = new ShellEtcdV3TerminalTab();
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
        ShellEtcdV3AuthTab tab = this.getTab(ShellEtcdV3AuthTab.class);
        if (tab == null) {
            tab = new ShellEtcdV3AuthTab();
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
    public void openQuery(ShellEtcdV3QueryTreeItem item) {
        ShellQuery query = item.value();
        ShellEtcdV3QueryTab tab = this.getQueryTab(query.getUid());
        if (tab == null) {
            tab = new ShellEtcdV3QueryTab();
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
    public void openNewQuery(ShellEtcdV3QueriesTreeItem queriesItem) {
        ShellQuery query = new ShellQuery();
        ShellEtcdV3QueryTab tab = new ShellEtcdV3QueryTab();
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
    public ShellEtcdV3QueryTab getQueryTab(String queryId) {
        if (StringUtil.isBlank(queryId)) {
            return null;
        }
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellEtcdV3QueryTab queryTab && StringUtil.equals(queryId, queryTab.queryId())) {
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
        ShellEtcdV3QueryTab tab = this.getQueryTab(queryId);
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
        ShellEtcdV3QueryTab tab = this.getQueryTab(queryId);
        if (tab != null) {
            tab.closeTab();
        }
    }
}