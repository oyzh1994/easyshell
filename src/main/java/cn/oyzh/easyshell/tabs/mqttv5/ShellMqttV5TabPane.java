package cn.oyzh.easyshell.tabs.mqttv5;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.tabs.mqttv5.broker.ShellMqttV5BrokerTab;
import cn.oyzh.easyshell.tabs.mqttv5.home.ShellMqttV5HomeTab;
import cn.oyzh.easyshell.tabs.mqttv5.publish.ShellMqttV5PublishTab;
import cn.oyzh.easyshell.tabs.mqttv5.subscriptions.ShellMqttV5SubscriptionsTab;
import cn.oyzh.easyshell.tabs.mqttv5.topic.ShellMqttV5TopicTab;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5标签页面板，负责各类功能标签的打开、查找与去重
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TabPane extends RichTabPane {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellMqttV5Client> clientProperty;

    /**
     * 客户端树
     */
    private ShellMqttV5TreeView treeView;

    /**
     * 是否正在关闭
     */
    private boolean closing;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellMqttV5Client client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellMqttV5Client getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 客户端属性
     *
     * @return 属性
     */
    public SimpleObjectProperty<ShellMqttV5Client> clientProperty() {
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
    public void setTreeView(ShellMqttV5TreeView treeView) {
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
    public ShellMqttV5HomeTab getHomeTab() {
        return super.getTab(ShellMqttV5HomeTab.class);
    }

    /**
     * 初始化主页标签
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellMqttV5HomeTab());
        }
    }

    /**
     * 关闭主页标签
     */
    public void closeHomeTab() {
        super.closeTab(ShellMqttV5HomeTab.class);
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
        ShellMqttV5SubscriptionsTab tab = this.getTab(ShellMqttV5SubscriptionsTab.class);
        if (tab == null) {
            tab = new ShellMqttV5SubscriptionsTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }

    /**
     * 打开主题详情标签页
     *
     * @param topic 主题
     * @param info  主题信息
     */
    public void openTopic(String topic, ShellMqttV5TopicInfo info) {
        if (this.getClient() == null || StringUtil.isBlank(topic)) {
            return;
        }
        ShellMqttV5TopicTab tab = this.getTopicTab(topic);
        if (tab == null) {
            tab = new ShellMqttV5TopicTab();
            this.addTab(tab);
            tab.init(this.getClient(), topic, info);
        } else if (info != null) {
            tab.updateInfo(info);
        }
        this.select(tab);
    }

    /**
     * 获取主题标签页
     *
     * @param topic 主题
     * @return 标签页
     */
    private ShellMqttV5TopicTab getTopicTab(String topic) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMqttV5TopicTab topicTab && StringUtil.equals(topic, topicTab.topic())) {
                return topicTab;
            }
        }
        return null;
    }

    /**
     * 打开发布消息标签页
     *
     * @param topic 预填主题（可为空）
     */
    public void openPublish(String topic) {
        if (this.getClient() == null) {
            return;
        }
        ShellMqttV5PublishTab tab = this.getTab(ShellMqttV5PublishTab.class);
        if (tab == null) {
            tab = new ShellMqttV5PublishTab();
            this.addTab(tab);
            tab.init(this.getClient(), topic);
        } else if (StringUtil.isNotEmpty(topic)) {
            tab.setTopic(topic);
        }
        this.select(tab);
    }

    /**
     * 打开Broker监控标签页
     */
    public void openBroker() {
        if (this.getClient() == null) {
            return;
        }
        ShellMqttV5BrokerTab tab = this.getTab(ShellMqttV5BrokerTab.class);
        if (tab == null) {
            tab = new ShellMqttV5BrokerTab();
            this.addTab(tab);
            tab.init(this.getClient());
        }
        this.select(tab);
    }
}