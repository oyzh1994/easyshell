package cn.oyzh.easyshell.tabs.mqtt;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.tabs.mqtt.messages.ShellMqttMessagesTab;
import cn.oyzh.easyshell.tabs.mqtt.server.ShellMqttServerTab;
import cn.oyzh.easyshell.tabs.mqtt.home.ShellMqttHomeTab;
import cn.oyzh.easyshell.tabs.mqtt.subscriptions.ShellMqttSubscriptionsTab;
import cn.oyzh.easyshell.tabs.mqtt.topics.ShellMqttTopicsTab;
import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeView;
import cn.oyzh.easyshell.util.mqtt.ShellMqttViewFactory;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT标签页面板，负责各类功能标签的打开、查找与去重
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTabPane extends RichTabPane {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellMqttClient> clientProperty;

    /**
     * 客户端树
     */
    private ShellMqttTreeView treeView;

    /**
     * 是否正在关闭
     */
    private boolean closing;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellMqttClient client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellMqttClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 客户端属性
     *
     * @return 属性
     */
    public SimpleObjectProperty<ShellMqttClient> clientProperty() {
        if (this.clientProperty == null) {
            this.clientProperty = new SimpleObjectProperty<>();
        }
        return this.clientProperty;
    }

    /**
     * 设置客户端树
     *
     * @param treeView 客户端树
     */
    public void setTreeView(ShellMqttTreeView treeView) {
        this.treeView = treeView;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.initHomeTab();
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
     * 获取主页标签
     *
     * @return 主页标签
     */
    public ShellMqttHomeTab getHomeTab() {
        return super.getTab(ShellMqttHomeTab.class);
    }

    /**
     * 初始化主页标签
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellMqttHomeTab());
        }
    }

    /**
     * 关闭主页标签
     */
    public void closeHomeTab() {
        super.closeTab(ShellMqttHomeTab.class);
    }

    /**
     * 关闭全部标签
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
     * 打开订阅管理标签页
     */
    public void openSubscriptions() {
        if (this.getClient() == null) {
            return;
        }
        ShellMqttSubscriptionsTab tab = this.getTab(ShellMqttSubscriptionsTab.class);
        if (tab == null) {
            tab = new ShellMqttSubscriptionsTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }

    /**
     * 打开主题列表标签页
     */
    public void openTopics() {
        if (this.getClient() == null) {
            return;
        }
        ShellMqttTopicsTab tab = this.getTab(ShellMqttTopicsTab.class);
        if (tab == null) {
            tab = new ShellMqttTopicsTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }

    /**
     * 打开发布消息页面
     *
     * @param topic 预填主题（可为空）
     */
    public void openPublish(String topic) {
        if (this.getClient() == null) {
            return;
        }
        ShellMqttViewFactory.publish(this.getClient(), topic == null ? "" : topic, false);
    }

    /**
     * 打开固定主题的发布消息页面（主题不可修改）
     *
     * @param topic 主题
     */
    public void openPublishFixed(String topic) {
        if (this.getClient() == null || StringUtil.isBlank(topic)) {
            return;
        }
        ShellMqttViewFactory.publish(this.getClient(), topic, true);
    }

    /**
     * 打开消息标签页
     */
    public void openMessages() {
        this.openMessages(null);
    }

    /**
     * 打开消息标签页并回填过滤主题
     *
     * @param topic 过滤主题（可为空）
     */
    public void openMessages(String topic) {
        if (this.getClient() == null) {
            return;
        }
        ShellMqttMessagesTab tab = this.getTab(ShellMqttMessagesTab.class);
        if (tab == null) {
            tab = new ShellMqttMessagesTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
        if (StringUtil.isNotEmpty(topic)) {
            tab.controller().filterByTopic(topic);
        }
    }

    /**
     * 刷新消息标签页
     */
    public void refreshMessages() {
        ShellMqttMessagesTab tab = this.getTab(ShellMqttMessagesTab.class);
        if (tab != null) {
            tab.controller().reload();
        }
    }

    /**
     * 打开服务器标签页
     */
    public void openServer() {
        if (this.getClient() == null) {
            return;
        }
        ShellMqttServerTab tab = this.getTab(ShellMqttServerTab.class);
        if (tab == null) {
            tab = new ShellMqttServerTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }
}
