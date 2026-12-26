package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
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
 * etcdv3实时监控图表标签页控制器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3MonitorTabController extends SubTabController {

    /**
     * 数据库大小图表
     */
    @FXML
    private FXLineChart<String, Number> dbChart;

    /**
     * revision图表
     */
    @FXML
    private FXLineChart<String, Number> revisionChart;

    /**
     * raft同步图表
     */
    @FXML
    private FXLineChart<String, Number> raftChart;

    /**
     * 写入吞吐图表
     */
    @FXML
    private FXLineChart<String, Number> writeChart;

    /**
     * 日期格式化
     */
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);

    @Override
    public ShellEtcdV3ServerTabController parent() {
        return (ShellEtcdV3ServerTabController) super.parent();
    }

    /**
     * 使用最新快照刷新图表
     *
     * @param snapshot 快照
     */
    public void update(ShellEtcdV3ServerSnapshot snapshot) {
        if (snapshot == null || snapshot.getStatus() == null) {
            return;
        }
        String time = this.dateFormat.format(new Date(snapshot.getTimestamp()));
        this.updateDbChart(snapshot, time);
        this.updateRevisionChart(snapshot, time);
        this.updateRaftChart(snapshot, time);
        this.updateWriteChart(snapshot, time);
    }

    /**
     * 更新数据库大小图表
     *
     * @param snapshot 快照
     * @param time     时间
     */
    private void updateDbChart(ShellEtcdV3ServerSnapshot snapshot, String time) {
        XYChart.Series<String, Number> totalData = this.dbChart.getChartData(0);
        XYChart.Series<String, Number> usedData = this.dbChart.getChartData(1);
        if (totalData == null) {
            totalData = new XYChart.Series<>();
            totalData.setName(ShellI18nHelper.etcdv3ChartDbTotal());
            usedData = new XYChart.Series<>();
            usedData.setName(ShellI18nHelper.etcdv3ChartDbUsed());
            this.dbChart.setChartData(List.of(totalData, usedData));
        }
        double total = snapshot.getDbSize() / 1024.0 / 1024;
        double used = snapshot.getDbSizeInUse() / 1024.0 / 1024;
        ChartHelper.addOrUpdateData(totalData, time, total, 12);
        ChartHelper.addOrUpdateData(usedData, time, used, 12);
    }

    /**
     * 更新revision图表
     *
     * @param snapshot 快照
     * @param time     时间
     */
    private void updateRevisionChart(ShellEtcdV3ServerSnapshot snapshot, String time) {
        XYChart.Series<String, Number> data = this.revisionChart.getChartData(0);
        if (data == null) {
            data = new XYChart.Series<>();
            data.setName(ShellI18nHelper.etcdv3ChartRevision());
            this.revisionChart.addChartData(data);
        }
        ChartHelper.addOrUpdateData(data, time, snapshot.getRevision(), 12);
    }

    /**
     * 更新raft图表
     *
     * @param snapshot 快照
     * @param time     时间
     */
    private void updateRaftChart(ShellEtcdV3ServerSnapshot snapshot, String time) {
        XYChart.Series<String, Number> indexData = this.raftChart.getChartData(0);
        XYChart.Series<String, Number> appliedData = this.raftChart.getChartData(1);
        if (indexData == null) {
            indexData = new XYChart.Series<>();
            indexData.setName(ShellI18nHelper.etcdv3ChartRaftIndex());
            appliedData = new XYChart.Series<>();
            appliedData.setName(ShellI18nHelper.etcdv3ChartRaftApplied());
            this.raftChart.setChartData(List.of(indexData, appliedData));
        }
        ChartHelper.addOrUpdateData(indexData, time, snapshot.getStatus().getRaftIndex(), 12);
        ChartHelper.addOrUpdateData(appliedData, time, snapshot.getStatus().getRaftAppliedIndex(), 12);
    }

    /**
     * 更新写入吞吐图表
     *
     * @param snapshot 快照
     * @param time     时间
     */
    private void updateWriteChart(ShellEtcdV3ServerSnapshot snapshot, String time) {
        if (snapshot.getMetrics() == null) {
            return;
        }
        XYChart.Series<String, Number> appliedData = this.writeChart.getChartData(0);
        XYChart.Series<String, Number> failedData = this.writeChart.getChartData(1);
        if (appliedData == null) {
            appliedData = new XYChart.Series<>();
            appliedData.setName(ShellI18nHelper.etcdv3ChartWriteApplied());
            failedData = new XYChart.Series<>();
            failedData.setName(ShellI18nHelper.etcdv3ChartWriteFailed());
            this.writeChart.setChartData(List.of(appliedData, failedData));
        }
        ChartHelper.addOrUpdateData(appliedData, time, snapshot.getAppliedRate(), 12);
        ChartHelper.addOrUpdateData(failedData, time, snapshot.getFailedRate(), 12);
    }
}