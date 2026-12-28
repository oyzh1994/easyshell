package cn.oyzh.easyshell.trees.mqtt;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSubscription;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.tabs.mqtt.ShellMqttTabPane;
import cn.oyzh.easyshell.trees.mqtt.root.ShellMqttRootTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.mqtt.ShellMqttViewFactory;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeCell;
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
 * MQTT客户端树视图
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTreeView extends RichTreeView implements NodeLifeCycle {

    /**
     * MQTT客户端
     */
    private ShellMqttClient client;

    /**
     * 标签页面板
     */
    private ShellMqttTabPane tabPane;

    /**
     * 设置MQTT客户端
     *
     * @param client 客户端
     */
    public void client(ShellMqttClient client) {
        this.client = client;
        FXUtil.runWait(() -> {
            if (!(super.root() instanceof ShellMqttRootTreeItem)) {
                this.setRoot(new ShellMqttRootTreeItem(this));
            }
        });
    }

    /**
     * 获取MQTT客户端
     *
     * @return 客户端
     */
    public ShellMqttClient client() {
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
    public ShellMqttTabPane getTabPane() {
        return this.tabPane;
    }

    /**
     * 设置标签页面板
     *
     * @param tabPane 标签页面板
     */
    public void setTabPane(ShellMqttTabPane tabPane) {
        this.tabPane = tabPane;
    }

    @Override
    protected void initTreeView() {
        this.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) param -> new RichTreeCell<>());
        super.initTreeView();
    }

    @Override
    public ShellMqttTreeItemFilter getItemFilter() {
        if (this.itemFilter == null) {
            this.itemFilter = new ShellMqttTreeItemFilter();
        }
        return (ShellMqttTreeItemFilter) this.itemFilter;
    }

    @Override
    public ShellMqttRootTreeItem root() {
        return (ShellMqttRootTreeItem) super.root();
    }

    /**
     * 加载树
     */
    public void loadItems() {
        FXUtil.runWait(this::disable);
        try {
            this.root().loadChild();
            this.root().expend();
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
            ShellMqttRootTreeItem root = this.root();
            if (root == null) {
                return;
            }
            root.reloadChild();
            FXUtil.runWait(root::expend);
        } finally {
            FXUtil.runWait(this::enable);
        }
    }

    /**
     * 异步重新加载树
     */
    public void reloadAllAsync() {
        BackgroundService.submit(() -> {
            try {
                this.reloadAll();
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
     * 打开主题列表页签
     */
    public void openTopics() {
        if (this.tabPane != null) {
            this.tabPane.openTopics();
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
     * 打开消息页签
     */
    public void openMessages() {
        if (this.tabPane != null) {
            this.tabPane.openMessages();
        }
    }

    /**
     * 刷新消息页签
     */
    public void refreshMessages() {
        if (this.tabPane != null) {
            this.tabPane.refreshMessages();
        }
    }

    /**
     * 打开服务器页签
     */
    public void openServer() {
        if (this.tabPane != null) {
            this.tabPane.openServer();
        }
    }

    /**
     * 刷新服务器信息
     */
    public void refreshServer() {
        if (this.client != null) {
            this.client.refreshBrokerInfo();
        }
        this.openServer();
    }

    /**
     * 新增订阅
     */
    public void addSubscription() {
        if (this.client == null || !this.client.isConnected()) {
            return;
        }
        StageAdapter adapter = ShellMqttViewFactory.addSubscription(this.client);
        if (adapter == null) {
            return;
        }
        MessageBox.okToast(ShellI18nHelper.mqttOperationSuccess(), this.getWindow());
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
                ShellMqttSubscription subscription = this.client.getSubscription(topic);
                if (subscription == null) {
                    this.client.subscribe(new ShellMqttSubscription(topic, 0));
                    FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttSubscribed() + ": " + topic, this.getWindow()));
                } else {
                    this.client.unsubscribe(topic);
                    FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttUnsubscribed() + ": " + topic, this.getWindow()));
                }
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
                FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttOperationSuccess(), this.getWindow()));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }
}