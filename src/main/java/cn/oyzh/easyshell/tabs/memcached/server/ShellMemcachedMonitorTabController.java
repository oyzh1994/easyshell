package cn.oyzh.easyshell.tabs.memcached.server;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedInfo;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.chart.ChartHelper;
import cn.oyzh.fx.plus.controls.chart.FXLineChart;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import javafx.fxml.FXML;
import javafx.scene.chart.XYChart;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * memcached实时监控图表标签页控制器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedMonitorTabController extends SubTabController {

    /**
     * 内存图表
     */
    @FXML
    private FXLineChart<String, Number> memoryChart;

    /**
     * 连接数图表
     */
    @FXML
    private FXLineChart<String, Number> connectionChart;

    /**
     * 缓存项图表
     */
    @FXML
    private FXLineChart<String, Number> itemChart;

    /**
     * 命中率图表
     */
    @FXML
    private FXLineChart<String, Number> hitChart;

    /**
     * 日期格式化
     */
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);

    /**
     * 使用最新服务端信息刷新图表
     *
     * @param info 服务端信息
     */
    public void update(ShellMemcachedInfo info) {
        if (info == null) {
            return;
        }
        String time = this.dateFormat.format(new Date());
        this.updateMemoryChart(info, time);
        this.updateConnectionChart(info, time);
        this.updateItemChart(info, time);
        this.updateHitChart(info, time);
    }

    /**
     * 更新内存图表
     *
     * @param info 服务端信息
     * @param time 时间文本
     */
    private void updateMemoryChart(ShellMemcachedInfo info, String time) {
        XYChart.Series<String, Number> usedData = this.memoryChart.getChartData(0);
        XYChart.Series<String, Number> limitData = this.memoryChart.getChartData(1);
        if (usedData == null) {
            usedData = new XYChart.Series<>();
            usedData.setName(ShellI18nHelper.memcachedServerMemory());
            limitData = new XYChart.Series<>();
            limitData.setName(ShellI18nHelper.memcachedServerMemoryLimit());
            this.memoryChart.setChartData(List.of(usedData, limitData));
        }
        double used = info.bytes() / 1024.0 / 1024;
        double limit = info.limitMaxBytes() / 1024.0 / 1024;
        ChartHelper.addOrUpdateData(usedData, time, used, 12);
        ChartHelper.addOrUpdateData(limitData, time, limit, 12);
    }

    /**
     * 更新连接数图表
     *
     * @param info 服务端信息
     * @param time 时间文本
     */
    private void updateConnectionChart(ShellMemcachedInfo info, String time) {
        XYChart.Series<String, Number> currData = this.connectionChart.getChartData(0);
        XYChart.Series<String, Number> totalData = this.connectionChart.getChartData(1);
        if (currData == null) {
            currData = new XYChart.Series<>();
            currData.setName(ShellI18nHelper.memcachedServerCurrConnections());
            totalData = new XYChart.Series<>();
            totalData.setName(ShellI18nHelper.memcachedServerTotalConnections());
            this.connectionChart.setChartData(List.of(currData, totalData));
        }
        ChartHelper.addOrUpdateData(currData, time, info.currConnections(), 12);
        ChartHelper.addOrUpdateData(totalData, time, info.totalConnections(), 12);
    }

    /**
     * 更新缓存项图表
     *
     * @param info 服务端信息
     * @param time 时间文本
     */
    private void updateItemChart(ShellMemcachedInfo info, String time) {
        XYChart.Series<String, Number> currData = this.itemChart.getChartData(0);
        XYChart.Series<String, Number> totalData = this.itemChart.getChartData(1);
        if (currData == null) {
            currData = new XYChart.Series<>();
            currData.setName(ShellI18nHelper.memcachedServerCurrItems());
            totalData = new XYChart.Series<>();
            totalData.setName(ShellI18nHelper.memcachedServerTotalItems());
            this.itemChart.setChartData(List.of(currData, totalData));
        }
        ChartHelper.addOrUpdateData(currData, time, info.currItems(), 12);
        ChartHelper.addOrUpdateData(totalData, time, info.totalItems(), 12);
    }

    /**
     * 更新命中率图表
     *
     * @param info 服务端信息
     * @param time 时间文本
     */
    private void updateHitChart(ShellMemcachedInfo info, String time) {
        XYChart.Series<String, Number> data = this.hitChart.getChartData(0);
        if (data == null) {
            data = new XYChart.Series<>();
            data.setName(ShellI18nHelper.memcachedServerHitRate());
            this.hitChart.addChartData(data);
        }
        ChartHelper.addOrUpdateData(data, time, info.hitRate(), 12);
    }
}
