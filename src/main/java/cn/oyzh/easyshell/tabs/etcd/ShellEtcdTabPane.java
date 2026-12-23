package cn.oyzh.easyshell.tabs.etcd;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.tabs.etcd.home.ShellEtcdHomeTab;
import cn.oyzh.easyshell.tabs.etcd.node.ShellEtcdKeyTab;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdServerTab;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.trees.etcd.key.ShellEtcdKeyTreeItem;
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
     * @param item 键节点
     */
    public void openKey(ShellEtcdKeyTreeItem item) {
        ShellEtcdKeyTab tab = this.getKeyTab(item.key());
        if (tab == null) {
            tab = new ShellEtcdKeyTab();
            this.addTab(tab);
            tab.init(item.client(), item.key(), this.treeView);
        }
        this.select(tab);
    }

    /**
     * 打开新键标签页
     *
     * @param key 键
     */
    public void openNewKey(String key) {
        ShellEtcdKeyTab tab = this.getKeyTab(key);
        if (tab == null) {
            tab = new ShellEtcdKeyTab();
            this.addTab(tab);
            tab.init(this.getClient(), key, this.treeView);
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
}