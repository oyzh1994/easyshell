package cn.oyzh.easyshell.tabs.dragonfly.server;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ExecutorUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflyInfoProp;
import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflyServerItem;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.List;
import java.util.concurrent.Future;

/**
 * dragonfly服务tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyServerTabController extends ParentTabController {

    /**
     * dragonfly客户端
     */
    private ShellDragonflyClient client;

    /**
     * 获取dragonfly客户端
     *
     * @return dragonfly客户端
     */
    public ShellDragonflyClient getClient() {
        return client;
    }

    /**
     * 发布及订阅tab
     */
    @FXML
    private FXTab pubsub;

    /**
     * 慢查日志tab
     */
    @FXML
    private FXTab slowlog;

    /**
     * 客户端信息tab
     */
    @FXML
    private FXTab clientInfo;

    /**
     * tab面板
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 订阅组件
     */
    @FXML
    private ShellDragonflyPubsubTabController pubsubController;

    /**
     * 慢查日志组件
     */
    @FXML
    private ShellDragonflySlowlogTabController slowlogController;

    /**
     * 服务信息组件
     */
    @FXML
    private ShellDragonflyServerInfoTabController serverInfoController;

    /**
     * 客户端信息组件
     */
    @FXML
    private ShellDragonflyClientInfoTabController clientInfoController;

    /**
     * 汇总组件
     */
    @FXML
    private ShellDragonflyAggregationTabController aggregationController;

    /**
     * 属性表格
     */
    @FXML
    private FXTableView<ShellDragonflyServerItem> propTable;

    /**
     * 刷新任务
     */
    private Future<?> refreshTask;

    /**
     * 设置dragonfly客户端
     *
     * @param client dragonfly客户端
     */
    public void init(ShellDragonflyClient client) {
        this.client = client;
        if (!client.isSentinelMode()) {
            this.pubsubController.init(client);
            this.slowlogController.init(client);
            this.clientInfoController.init(client);
        } else {
            this.tabPane.removeTab(this.pubsub);
            this.tabPane.removeTab(this.slowlog);
            this.tabPane.removeTab(this.clientInfo);
        }
        // 如果tab已被选中，则直接开始刷新
        if (this.getTab() != null && this.getTab().isSelected()) {
            this.initRefreshTask();
        }
    }

    /**
     * 初始化自动刷新任务
     */
    private void initRefreshTask() {
        try {
            if (this.refreshTask == null) {
                this.refreshTask = ExecutorUtil.start(this::renderPane, 0, 3_000);
                JulLog.debug("RefreshTask started.");
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyServerTabController.", ex);
            JulLog.error("initRefreshTask error", ex);
        }
    }

    /**
     * 关闭自动刷新任务
     */
    public void closeRefreshTask() {
        try {
            ExecutorUtil.cancel(this.refreshTask);
            this.refreshTask = null;
            JulLog.debug("RefreshTask closed.");
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyServerTabController.", ex);
            JulLog.error("closeRefreshTask error", ex);
        }
    }

    /**
     * 渲染主面板
     */
    private synchronized void renderPane() {
        try {
            JulLog.info("renderPane started.");
            if (this.client != null) {
                ShellDragonflyInfoProp infoProp = new ShellDragonflyInfoProp();
                infoProp.parse(this.client.info(null));
                ShellDragonflyServerItem serverItem;
                if (this.propTable.isItemEmpty()) {
                    serverItem = new ShellDragonflyServerItem();
                    serverItem.setServerVersion(infoProp.getDragonflyVersion());
                    try {
                        serverItem.setRole((String) CollectionUtil.getFirst(this.client.role()));
                    } catch (Exception ignored) {
                    }
                    this.propTable.addItem(serverItem);
                } else {
                    serverItem = (ShellDragonflyServerItem) this.propTable.getItem(0);
                }
                serverItem.init(infoProp);
                this.serverInfoController.init(infoProp);
                this.aggregationController.init(infoProp);
            }
            JulLog.info("renderPane finished.");
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyServerTabController.", ex);
            JulLog.error("renderPane error", ex);
        }
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.selectedProperty().subscribe((oldValue, newValue) -> {
            if (newValue) {
                this.initRefreshTask();
            } else {
                this.closeRefreshTask();
            }
        });
    }

    @Override
    public void onTabClosed(Event event) {
        this.closeRefreshTask();
        super.onTabClosed(event);
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(this.aggregationController,
                this.pubsubController,
                this.slowlogController,
                this.serverInfoController,
                this.clientInfoController);
    }

    @Override
    public void destroy() {
        this.closeRefreshTask();
        super.destroy();
    }
}
