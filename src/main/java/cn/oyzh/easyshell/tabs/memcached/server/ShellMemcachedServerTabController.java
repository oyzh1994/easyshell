package cn.oyzh.easyshell.tabs.memcached.server;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ExecutorUtil;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedInfo;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.memcached.ShellMemcachedUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.toggle.SwitchToggleSwitch;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * memcached服务端监控标签页控制器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedServerTabController extends ParentTabController {

    /**
     * 刷新间隔（毫秒）
     */
    private static final long REFRESH_INTERVAL = 3_000;

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 自动刷新开关
     */
    @FXML
    private SwitchToggleSwitch refreshBtn;

    /**
     * 端点地址标签
     */
    @FXML
    private FXLabel endpointLabel;

    /**
     * 最后更新标签
     */
    @FXML
    private FXLabel updatedLabel;

    /**
     * 实时监控子标签页
     */
    @FXML
    private ShellMemcachedMonitorTabController monitorController;

    /**
     * 概览表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> generalTable;

    /**
     * 设置表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> settingsTable;

    /**
     * 缓存项表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> itemsTable;

    /**
     * 内存块表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> slabsTable;

    /**
     * 尺寸表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> sizesTable;

    /**
     * 刷新任务
     */
    private Future<?> refreshTask;

    /**
     * 是否正在采样
     */
    private final AtomicBoolean refreshing = new AtomicBoolean(false);

    /**
     * 日期格式化
     */
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);

    /**
     * 是否已销毁
     */
    private volatile boolean destroyed;

    /**
     * 初始化
     *
     * @param client memcached客户端
     */
    public void init(ShellMemcachedClient client) {
        this.client = client;
        if (this.endpointLabel != null && client != null) {
            this.endpointLabel.text(ShellI18nHelper.memcachedServerEndpoint() + ": " + client.endpoint());
        }
        if (this.getTab() != null && this.getTab().isSelected()) {
            this.initRefreshTask();
        }
    }

    /**
     * 异步手动刷新
     */
    public void refreshAsync() {
        if (this.client == null || !this.client.isConnected()) {
            return;
        }
        BackgroundService.submit(this::renderPane);
    }

    /**
     * 手动刷新
     */
    @FXML
    private void refresh() {
        this.refreshAsync();
    }

    /**
     * 初始化自动刷新任务
     */
    private void initRefreshTask() {
        if (this.refreshTask != null) {
            return;
        }
        try {
            this.refreshTask = ExecutorUtil.start(this::renderPane, 0, REFRESH_INTERVAL);
            if (JulLog.isDebugEnabled()) {
                JulLog.debug("memcached server refresh task started.");
            }
        } catch (Exception ex) {
            JulLog.error("init memcached server refresh task error", ex);
        }
    }

    /**
     * 关闭自动刷新任务
     */
    public void closeRefreshTask() {
        try {
            ExecutorUtil.cancel(this.refreshTask);
            this.refreshTask = null;
            if (JulLog.isDebugEnabled()) {
                JulLog.debug("memcached server refresh task closed.");
            }
        } catch (Exception ex) {
            JulLog.error("close memcached server refresh task error", ex);
        }
    }

    /**
     * 采样并渲染服务端监控
     */
    private void renderPane() {
        if (this.destroyed || this.client == null || !this.client.isConnected()) {
            return;
        }
        if (!this.refreshing.compareAndSet(false, true)) {
            return;
        }
        try {
            long start = System.currentTimeMillis();
            ShellMemcachedInfo info = this.client.info();
            long cost = System.currentTimeMillis() - start;
            Map<String, String> settings = this.safeStats("settings");
            Map<String, String> items = this.safeStats("items");
            Map<String, String> slabs = this.safeStats("slabs");
            Map<String, String> sizes = this.safeStats("sizes");
            long timestamp = System.currentTimeMillis();
            FXUtil.runWait(() -> this.applyData(info, settings, items, slabs, sizes, timestamp, cost));
        } catch (Exception ex) {
            if (JulLog.isDebugEnabled()) {
                JulLog.debug("collect memcached server monitor failed: {}", ex.getMessage());
            }
        } finally {
            this.refreshing.set(false);
        }
    }

    /**
     * 安全读取统计信息
     *
     * @param arg 统计分类
     * @return 统计数据
     */
    private Map<String, String> safeStats(String arg) {
        try {
            return this.client.stats(arg);
        } catch (Exception ex) {
            JulLog.debug("read memcached stats prefix={} failed: {}", arg, ex.getMessage());
            return null;
        }
    }

    /**
     * 应用数据到界面
     *
     * @param info     服务端信息
     * @param settings 设置统计
     * @param items    缓存项统计
     * @param slabs    内存块统计
     * @param sizes    尺寸统计
     * @param time     采样时间
     * @param cost     采样耗时（毫秒）
     */
    private void applyData(ShellMemcachedInfo info, Map<String, String> settings, Map<String, String> items,
                           Map<String, String> slabs, Map<String, String> sizes, long time, long cost) {
        if (this.destroyed) {
            return;
        }
        // 概览
        List<KeyValueProperty<String, Object>> general = new ArrayList<>();
        if (info != null) {
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerVersion(), value(info.getVersion())));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerUptime(), ShellMemcachedUtil.formatUptime(info.uptime())));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerCurrConnections(), info.currConnections()));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerTotalConnections(), info.totalConnections()));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerCurrItems(), info.currItems()));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerTotalItems(), info.totalItems()));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerMemory(),
                    ShellI18nHelper.memcachedServerMemoryValue(ShellMemcachedUtil.formatSize(info.bytes()),
                            ShellMemcachedUtil.formatSize(info.limitMaxBytes()))));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerHitsMisses(),
                    ShellI18nHelper.memcachedServerHitsMissesValue(info.getHits(), info.getMisses())));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerHitRate(),
                    String.format(Locale.ROOT, "%.2f%%", info.hitRate())));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerCmdGetSet(),
                    ShellI18nHelper.memcachedServerCmdGetSetValue(info.cmdGet(), info.cmdSet())));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerEvictions(), info.evictions()));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerThreads(), info.threads()));
            general.add(KeyValueProperty.of(ShellI18nHelper.memcachedServerEndpoint(), value(this.client.endpoint())));
        }
        render(this.generalTable, general);
        if (this.monitorController != null && info != null) {
            this.monitorController.update(info);
        }
        render(this.settingsTable, toRows(settings));
        render(this.itemsTable, toRows(items));
        render(this.slabsTable, toRows(slabs));
        render(this.sizesTable, toRows(sizes));
        if (this.endpointLabel != null) {
            this.endpointLabel.text(ShellI18nHelper.memcachedServerEndpoint() + ": " + this.client.endpoint());
        }
        if (this.updatedLabel != null) {
            String timeText = this.timeFormat.format(new Date(time));
            this.updatedLabel.text(ShellI18nHelper.memcachedServerUpdatedAt(timeText, cost));
        }
    }

    /**
     * 统计映射转为表格行
     *
     * @param stats 统计数据
     * @return 表格行
     */
    private static List<KeyValueProperty<String, Object>> toRows(Map<String, String> stats) {
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        if (stats != null) {
            stats.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> rows.add(KeyValueProperty.of(entry.getKey(), entry.getValue())));
        }
        return rows;
    }

    /**
     * 渲染表格内容
     *
     * @param table 表格
     * @param rows  数据行
     */
    private static void render(FXTableView<KeyValueProperty<String, Object>> table, List<KeyValueProperty<String, Object>> rows) {
        if (table == null) {
            return;
        }
        ObservableList<KeyValueProperty<String, Object>> items = table.getItems();
        if (items.size() != rows.size()) {
            items.setAll(rows);
            return;
        }
        boolean changed = false;
        for (int i = 0; i < rows.size(); i++) {
            KeyValueProperty<String, Object> item = items.get(i);
            KeyValueProperty<String, Object> row = rows.get(i);
            if (!Objects.equals(item.getKey(), row.getKey())) {
                items.setAll(rows);
                return;
            }
            if (!Objects.equals(item.getValue(), row.getValue())) {
                item.setValue(row.getValue());
                changed = true;
            }
        }
        if (changed) {
            table.refresh();
        }
    }

    /**
     * 获取值为空时文本
     *
     * @param text 文本
     * @return 结果
     */
    private static String value(String text) {
        return text == null || text.isEmpty() ? "—" : text;
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.selectedProperty().subscribe((oldValue, newValue) -> {
            if (newValue) {
                if (this.refreshBtn == null || this.refreshBtn.isSelected()) {
                    this.initRefreshTask();
                } else {
                    this.refreshAsync();
                }
            } else {
                this.closeRefreshTask();
            }
        });
        if (this.refreshBtn != null) {
            this.refreshBtn.selectedChanged((observable, oldValue, newValue) -> {
                if (newValue) {
                    if (tab.isSelected()) {
                        this.initRefreshTask();
                    }
                } else {
                    this.closeRefreshTask();
                }
            });
        }
    }

    @Override
    public void onTabClosed(Event event) {
        this.closeRefreshTask();
        super.onTabClosed(event);
    }

    @Override
    public void destroy() {
        this.destroyed = true;
        this.closeRefreshTask();
        super.destroy();
    }

    /**
     * 获取memcached客户端
     *
     * @return 客户端
     */
    public ShellMemcachedClient getClient() {
        return this.client;
    }
}
