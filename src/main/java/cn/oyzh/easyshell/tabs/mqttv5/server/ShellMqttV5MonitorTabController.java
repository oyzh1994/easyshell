package cn.oyzh.easyshell.tabs.mqttv5.server;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.fx.plus.controls.chart.ChartHelper;
import cn.oyzh.fx.plus.controls.chart.FXLineChart;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;
import javafx.scene.chart.XYChart;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * MQTT v5 服务监控图表标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5MonitorTabController extends SubTabController {

    /**
     * 客户端图表
     */
    @FXML
    private FXLineChart<String, Number> clientChart;

    /**
     * 消息图表
     */
    @FXML
    private FXLineChart<String, Number> messageChart;

    /**
     * 流量图表
     */
    @FXML
    private FXLineChart<String, Number> trafficChart;

    /**
     * 订阅与保留图表
     */
    @FXML
    private FXLineChart<String, Number> subscriptionChart;

    /**
     * 日期格式化
     */
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);

    @Override
    public ShellMqttV5ServerTabController parent() {
        return (ShellMqttV5ServerTabController) super.parent();
    }

    /**
     * 更新图表数据
     *
     * @param info Broker信息
     */
    public void update(ShellMqttV5BrokerInfo info) {
        if (info == null || info.getUpdatedAt() <= 0) {
            return;
        }
        String time = this.dateFormat.format(new Date(info.getUpdatedAt()));
        this.updateClientChart(info, time);
        this.updateMessageChart(info, time);
        this.updateTrafficChart(info, time);
        this.updateSubscriptionChart(info, time);
    }

    /**
     * 更新客户端图表
     *
     * @param info Broker信息
     * @param time 时间
     */
    private void updateClientChart(ShellMqttV5BrokerInfo info, String time) {
        XYChart.Series<String, Number> connectedData = this.clientChart.getChartData(0);
        XYChart.Series<String, Number> totalData = this.clientChart.getChartData(1);
        if (connectedData == null) {
            connectedData = new XYChart.Series<>();
            connectedData.setName(this.i18nText("shell.mqttv5.broker.clientsConnected"));
            totalData = new XYChart.Series<>();
            totalData.setName(this.i18nText("shell.mqttv5.broker.clientsTotal"));
            this.clientChart.setChartData(List.of(connectedData, totalData));
        }
        if (info.getClientsConnected() != null) {
            ChartHelper.addOrUpdateData(connectedData, time, info.getClientsConnected(), 12);
        }
        if (info.getClientsTotal() != null) {
            ChartHelper.addOrUpdateData(totalData, time, info.getClientsTotal(), 12);
        }
    }

    /**
     * 更新消息图表
     *
     * @param info Broker信息
     * @param time 时间
     */
    private void updateMessageChart(ShellMqttV5BrokerInfo info, String time) {
        XYChart.Series<String, Number> sentData = this.messageChart.getChartData(0);
        XYChart.Series<String, Number> receivedData = this.messageChart.getChartData(1);
        if (sentData == null) {
            sentData = new XYChart.Series<>();
            sentData.setName(this.i18nText("shell.mqttv5.broker.messagesSent"));
            receivedData = new XYChart.Series<>();
            receivedData.setName(this.i18nText("shell.mqttv5.broker.messagesReceived"));
            this.messageChart.setChartData(List.of(sentData, receivedData));
        }
        if (info.getMessagesSent() != null) {
            ChartHelper.addOrUpdateData(sentData, time, info.getMessagesSent(), 12);
        }
        if (info.getMessagesReceived() != null) {
            ChartHelper.addOrUpdateData(receivedData, time, info.getMessagesReceived(), 12);
        }
    }

    /**
     * 更新流量图表
     *
     * @param info Broker信息
     * @param time 时间
     */
    private void updateTrafficChart(ShellMqttV5BrokerInfo info, String time) {
        XYChart.Series<String, Number> sentData = this.trafficChart.getChartData(0);
        XYChart.Series<String, Number> receivedData = this.trafficChart.getChartData(1);
        if (sentData == null) {
            sentData = new XYChart.Series<>();
            sentData.setName(this.i18nText("shell.mqttv5.broker.bytesSent"));
            receivedData = new XYChart.Series<>();
            receivedData.setName(this.i18nText("shell.mqttv5.broker.bytesReceived"));
            this.trafficChart.setChartData(List.of(sentData, receivedData));
        }
        if (info.getBytesSent() != null) {
            double value = info.getBytesSent() / 1024.0 / 1024.0;
            ChartHelper.addOrUpdateData(sentData, time, value, 12);
        }
        if (info.getBytesReceived() != null) {
            double value = info.getBytesReceived() / 1024.0 / 1024.0;
            ChartHelper.addOrUpdateData(receivedData, time, value, 12);
        }
    }

    /**
     * 更新订阅与保留图表
     *
     * @param info Broker信息
     * @param time 时间
     */
    private void updateSubscriptionChart(ShellMqttV5BrokerInfo info, String time) {
        XYChart.Series<String, Number> subscriptionData = this.subscriptionChart.getChartData(0);
        XYChart.Series<String, Number> retainedData = this.subscriptionChart.getChartData(1);
        if (subscriptionData == null) {
            subscriptionData = new XYChart.Series<>();
            subscriptionData.setName(this.i18nText("shell.mqttv5.broker.subscriptions"));
            retainedData = new XYChart.Series<>();
            retainedData.setName(this.i18nText("shell.mqttv5.broker.retained"));
            this.subscriptionChart.setChartData(List.of(subscriptionData, retainedData));
        }
        if (info.getSubscriptionsCount() != null) {
            ChartHelper.addOrUpdateData(subscriptionData, time, info.getSubscriptionsCount(), 12);
        }
        if (info.getRetainedMessages() != null) {
            ChartHelper.addOrUpdateData(retainedData, time, info.getRetainedMessages(), 12);
        }
    }

    /**
     * 获取国际化文本
     *
     * @param key 键
     * @return 文本
     */
    private String i18nText(String key) {
        return I18nResourceBundle.i18nString(key);
    }
}