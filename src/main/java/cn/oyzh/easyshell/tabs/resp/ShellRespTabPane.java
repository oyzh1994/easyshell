package cn.oyzh.easyshell.tabs.resp;

import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.easyshell.tabs.resp.home.ShellRespHomeTab;
import cn.oyzh.easyshell.tabs.resp.key.ShellRespKeyTab;
import cn.oyzh.easyshell.tabs.resp.query.ShellRespQueryTab;
import cn.oyzh.easyshell.tabs.resp.server.ShellRespServerTab;
import cn.oyzh.easyshell.tabs.resp.subscribe.ShellRespSubscribeTab;
import cn.oyzh.easyshell.tabs.resp.terminal.ShellRespTerminalTab;
import cn.oyzh.easyshell.trees.resp.database.ShellRespDatabaseTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.query.ShellRespQueryTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.event.FXEventListener;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;

/**
 * redis标签页面板，负责各类功能标签的打开、查找及主页标签维护
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespTabPane extends RichTabPane implements FXEventListener {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellRespClient> clientProperty;

    /**
     * 是否正在关闭
     */
    private boolean closing;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellRespClient client) {
        this.clientProperty().set(client);
        ShellRespHomeTab homeTab = this.getHomeTab();
        if (homeTab != null) {
            homeTab.flushGraphic();
        }
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellRespClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 客户端属性
     *
     * @return 结果
     */
    public SimpleObjectProperty<ShellRespClient> clientProperty() {
        if (this.clientProperty == null) {
            clientProperty = new SimpleObjectProperty<>();
        }
        return clientProperty;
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
        if (this.closing || this.getClient() == null
                || this.getClient().getState() == ShellConnState.CLOSED) {
            return;
        }
        if (this.tabsEmpty()) {
            this.initHomeTab();
        } else if (this.tabsSize() > 1) {
            this.closeHomeTab();
        }
    }

    /**
     * 获取主页tab
     *
     * @return 主页tab
     */
    public ShellRespHomeTab getHomeTab() {
        return super.getTab(ShellRespHomeTab.class);
    }

    /**
     * 初始化主页tab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellRespHomeTab());
        }
    }

    /**
     * 关闭主页tab
     */
    public void closeHomeTab() {
        super.closeTab(ShellRespHomeTab.class);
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
    public void openKey(ShellRespKeyTreeItem item) {
        ShellRespKeyTab tab = this.getKeyTab(item);
        if (tab == null) {
            tab = new ShellRespKeyTab();
            this.addTab(tab);
            tab.init(item);
        }
        this.select(tab);
    }

    /**
     * 获取键标签页
     *
     * @param item 键节点
     * @return 键标签页
     */
    private ShellRespKeyTab getKeyTab(ShellRespKeyTreeItem item) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellRespKeyTab keyTab
                    && keyTab.dbIndex() == item.dbIndex()
                    && StringUtil.equals(keyTab.key(), item.key())) {
                return keyTab;
            }
        }
        return null;
    }

    /**
     * 关闭键标签页
     *
     * @param dbIndex 数据库索引
     * @param key     键名称
     */
    public void closeKeyTab(int dbIndex, String key) {
        for (Tab tab : new ArrayList<>(this.getTabs())) {
            if (tab instanceof ShellRespKeyTab keyTab
                    && keyTab.dbIndex() == dbIndex
                    && StringUtil.equals(keyTab.key(), key)) {
                keyTab.closeTab();
                break;
            }
        }
    }

    /**
     * 打开查询标签页
     *
     * @param item 查询节点
     */
    public void openQuery(ShellRespQueryTreeItem item) {
        ShellQuery query = item.value();
        ShellRespQueryTab tab = this.getQueryTab(query.getUid());
        if (tab == null) {
            tab = new ShellRespQueryTab();
            this.addTab(tab);
            tab.init(query, item.dbItem());
        }
        this.select(tab);
    }

    /**
     * 新增查询标签页
     *
     * @param dbItem 数据库节点
     */
    public void openNewQuery(ShellRespDatabaseTreeItem dbItem) {
        ShellQuery query = new ShellQuery();
        ShellRespQueryTab tab = new ShellRespQueryTab();
        this.addTab(tab);
        tab.init(query, dbItem);
        this.select(tab);
    }

    /**
     * 获取查询标签页
     *
     * @param queryId 查询id
     * @return 查询标签页
     */
    private ShellRespQueryTab getQueryTab(String queryId) {
        if (StringUtil.isBlank(queryId)) {
            return null;
        }
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellRespQueryTab queryTab && StringUtil.equals(queryId, queryTab.queryId())) {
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
        ShellRespQueryTab tab = this.getQueryTab(queryId);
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
        ShellRespQueryTab tab = this.getQueryTab(queryId);
        if (tab != null) {
            tab.closeTab();
        }
    }

    /**
     * 打开终端标签页
     *
     * @param dbItem 数据库节点
     */
    public void openTerminal(ShellRespDatabaseTreeItem dbItem) {
        ShellRespTerminalTab tab = this.getTerminalTab(dbItem);
        if (tab == null) {
            tab = new ShellRespTerminalTab();
            this.addTab(tab);
            tab.init(dbItem);
        }
        this.select(tab);
    }

    /**
     * 获取终端标签页
     *
     * @param dbItem 数据库节点
     * @return 终端标签页
     */
    private ShellRespTerminalTab getTerminalTab(ShellRespDatabaseTreeItem dbItem) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellRespTerminalTab terminalTab && terminalTab.dbIndex() == dbItem.dbIndex()) {
                return terminalTab;
            }
        }
        return null;
    }

    /**
     * 打开订阅标签页
     */
    public void openSubscribe() {
        if (this.getClient() == null) {
            return;
        }
        ShellRespSubscribeTab tab = this.getTab(ShellRespSubscribeTab.class);
        if (tab == null) {
            tab = new ShellRespSubscribeTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }

    /**
     * 打开服务器信息标签页
     */
    public void openServer() {
        if (this.getClient() == null) {
            return;
        }
        ShellRespServerTab tab = this.getTab(ShellRespServerTab.class);
        if (tab == null) {
            tab = new ShellRespServerTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }
}
