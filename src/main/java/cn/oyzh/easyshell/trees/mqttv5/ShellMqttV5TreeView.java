package cn.oyzh.easyshell.trees.mqttv5;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.tabs.mqttv5.ShellMqttV5TabPane;
import cn.oyzh.easyshell.trees.mqttv5.root.ShellMqttV5RootTreeItem;
import cn.oyzh.easyshell.trees.mqttv5.topics.ShellMqttV5TopicsTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.mqttv5.ShellMqttV5ViewFactory;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeLifeCycle;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.util.Callback;

/**
 * MQTT v5客户端树视图
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TreeView extends RichTreeView implements NodeLifeCycle {

    /**
     * MQTT v5客户端
     */
    private ShellMqttV5Client client;

    /**
     * 标签页面板
     */
    private ShellMqttV5TabPane tabPane;

    /**
     * 客户端监听器
     */
    private final ShellMqttV5ClientListener clientListener = new ClientListener();

    /**
     * 设置MQTT v5客户端
     *
     * @param client 客户端
     */
    public void client(ShellMqttV5Client client) {
        if (this.client != null) {
            this.client.removeListener(this.clientListener);
        }
        this.client = client;
        if (client != null) {
            client.addListener(this.clientListener);
        }
        FXUtil.runWait(() -> {
            if (!(super.root() instanceof ShellMqttV5RootTreeItem)) {
                this.setRoot(new ShellMqttV5RootTreeItem(this));
            }
        });
    }

    /**
     * 获取MQTT v5客户端
     *
     * @return 客户端
     */
    public ShellMqttV5Client client() {
        return this.client;
    }

    /**
     * 获取shell连接信息
     *
     * @return 连接信息
     */
    public ShellConnect connect() {
        return this.client.getShellConnect();
    }

    /**
     * 获取标签页面板
     *
     * @return 标签页面板
     */
    public ShellMqttV5TabPane getTabPane() {
        return this.tabPane;
    }

    /**
     * 设置标签页面板
     *
     * @param tabPane 标签页面板
     */
    public void setTabPane(ShellMqttV5TabPane tabPane) {
        this.tabPane = tabPane;
    }

    @Override
    protected void initTreeView() {
        this.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) param -> new RichTreeCell<>());
        super.initTreeView();
    }

    @Override
    public ShellMqttV5TreeItemFilter getItemFilter() {
        if (this.itemFilter == null) {
            this.itemFilter = new ShellMqttV5TreeItemFilter();
        }
        return (ShellMqttV5TreeItemFilter) this.itemFilter;
    }

    @Override
    public ShellMqttV5RootTreeItem root() {
        return (ShellMqttV5RootTreeItem) super.root();
    }

    /**
     * 加载树
     */
    public void loadItems() {
        FXUtil.runWait(this::disable);
        try {
            this.root().loadChild();
            this.root().expend();
            ShellMqttV5TopicsTreeItem topicsItem = this.root().getTopicsChild();
            if (topicsItem != null) {
                topicsItem.loadChild();
            }
        } finally {
            FXUtil.runWait(this::enable);
        }
    }

    /**
     * 重新加载树
     */
    public void reloadAll() {
        FXUtil.runWait(this::disable);
        try {
            ShellMqttV5RootTreeItem root = this.root();
            if (root == null) {
                return;
            }
            root.reloadChild();
            FXUtil.runWait(root::expend);
            ShellMqttV5TopicsTreeItem topicsItem = root.getTopicsChild();
            if (topicsItem != null) {
                topicsItem.loadChild();
            }
        } finally {
            FXUtil.runWait(this::enable);
        }
    }

    /**
     * 异步重新加载树
     */
    public void reloadAllAsync() {
        this.reloadAllAsync(null);
    }

    /**
     * 异步重新加载树，并在完成后打开指定主题
     *
     * @param selectTopic 需要打开的主题（可为null）
     */
    public void reloadAllAsync(String selectTopic) {
        BackgroundService.submit(() -> {
            try {
                this.reloadAll();
                if (StringUtil.isNotEmpty(selectTopic)) {
                    this.openTopic(selectTopic, this.client.getTopicInfo(selectTopic));
                }
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    @Override
    public synchronized void filter() {
        if (StringUtil.isNotEmpty(this.getHighlight())) {
            this.expandAllItems();
        }
        super.filter();
    }

    /**
     * 展开全部节点
     */
    public void expandAllItems() {
        for (TreeItem<?> item : this.getAllItem()) {
            if (!item.isLeaf()) {
                item.setExpanded(true);
            }
        }
    }

    /**
     * 打开订阅管理页签
     */
    public void openSubscriptions() {
        if (this.tabPane != null) {
            this.tabPane.openSubscriptions();
        }
    }

    /**
     * 打开主题详情页签
     *
     * @param topic 主题
     * @param info  主题信息
     */
    public void openTopic(String topic, ShellMqttV5TopicInfo info) {
        if (this.tabPane != null) {
            this.tabPane.openTopic(topic, info);
        }
    }

    /**
     * 打开发布消息页签
     *
     * @param topic 预填主题（可为空）
     */
    public void openPublish(String topic) {
        if (this.tabPane != null) {
            this.tabPane.openPublish(topic);
        }
    }

    /**
     * 打开Broker监控页签
     */
    public void openBroker() {
        if (this.tabPane != null) {
            this.tabPane.openBroker();
        }
    }

    /**
     * 刷新Broker监控信息
     */
    public void refreshBroker() {
        if (this.client != null) {
            this.client.refreshBrokerInfo();
        }
        this.openBroker();
    }

    /**
     * 新增订阅
     */
    public void addSubscription() {
        if (this.client == null || !this.client.isConnected()) {
            return;
        }
        StageAdapter adapter = ShellMqttV5ViewFactory.addSubscription(this.client);
        if (adapter == null) {
            return;
        }
        this.refreshSubscriptionsNode();
        MessageBox.okToast(ShellI18nHelper.mqttv5OperationSuccess(), this.getWindow());
    }

    /**
     * 订阅或取消订阅主题
     *
     * @param topic 主题
     */
    public void toggleSubscribe(String topic) {
        if (this.client == null || StringUtil.isEmpty(topic)) {
            return;
        }
        BackgroundService.submit(() -> {
            try {
                ShellMqttV5Subscription subscription = this.client.getSubscription(topic);
                if (subscription == null) {
                    this.client.subscribe(new ShellMqttV5Subscription(topic, 0));
                    FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttv5Subscribed() + ": " + topic, this.getWindow()));
                } else {
                    this.client.unsubscribe(topic);
                    FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttv5Unsubscribed() + ": " + topic, this.getWindow()));
                }
                this.refreshTopicNodes();
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 清除主题的保留消息
     *
     * @param topic 主题
     */
    public void clearRetained(String topic) {
        if (this.client == null || StringUtil.isEmpty(topic)) {
            return;
        }
        if (this.connect().isReadonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        BackgroundService.submit(() -> {
            try {
                this.client.clearRetained(topic);
                FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttv5OperationSuccess(), this.getWindow()));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 刷新订阅分类节点
     */
    private void refreshSubscriptionsNode() {
        FXUtil.runWait(() -> {
            ShellMqttV5RootTreeItem root = this.root();
            if (root != null) {
                if (root.getSubscriptionsChild() != null) {
                    root.getSubscriptionsChild().calCount();
                }
                this.refreshTopicNodes();
            }
        });
    }

    /**
     * 刷新主题节点展示
     */
    private void refreshTopicNodes() {
        FXUtil.runWait(() -> {
            for (TreeItem<?> item : this.getAllItem()) {
                if (item instanceof RichTreeItem<?> richItem && item instanceof ShellMqttV5TreeItem<?>) {
                    richItem.refresh();
                }
            }
        });
    }

    @Override
    public void destroy() {
        if (this.client != null) {
            this.client.removeListener(this.clientListener);
        }
        super.destroy();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onMessage(ShellMqttV5Message message) {
            if (message == null) {
                return;
            }
            String topic = message.getTopic();
            if (ShellMqttV5Util.isSystemTopic(topic)) {
                return;
            }
            FXUtil.runLater(() -> {
                ShellMqttV5RootTreeItem root = ShellMqttV5TreeView.this.root();
                if (root == null) {
                    return;
                }
                ShellMqttV5TopicsTreeItem topicsItem = root.getTopicsChild();
                if (topicsItem != null) {
                    ShellMqttV5TopicInfo info = ShellMqttV5TreeView.this.client.getTopicInfo(topic);
                    topicsItem.updateTopic(topic, info);
                }
            });
        }

        @Override
        public void onSubscriptionsChanged() {
            FXUtil.runLater(() -> {
                ShellMqttV5RootTreeItem root = ShellMqttV5TreeView.this.root();
                if (root != null && root.getSubscriptionsChild() != null) {
                    root.getSubscriptionsChild().calCount();
                }
                ShellMqttV5TreeView.this.refreshTopicNodes();
            });
        }
    }
}