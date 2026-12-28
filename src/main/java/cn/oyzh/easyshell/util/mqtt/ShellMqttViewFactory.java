package cn.oyzh.easyshell.util.mqtt;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.mqtt.ShellMqttPublishController;
import cn.oyzh.easyshell.controller.mqtt.ShellMqttSubscriptionController;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSubscription;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * MQTT 视图工厂
 *
 * @author oyzh
 * @since 2026-12-26
 */
public final class ShellMqttViewFactory {

    /**
     * 私有构造
     */
    private ShellMqttViewFactory() {
    }

    /**
     * 新增订阅弹窗
     *
     * @param client 客户端
     * @return 窗口适配器
     */
    public static StageAdapter addSubscription(ShellMqttClient client) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMqttSubscriptionController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("subscription", null);
            adapter.showAndWait();
            Boolean changed = adapter.getProp("changed");
            return Boolean.TRUE.equals(changed) ? adapter : null;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
            return null;
        }
    }

    /**
     * 编辑订阅弹窗
     *
     * @param client       客户端
     * @param subscription 订阅
     * @return 窗口适配器
     */
    public static StageAdapter editSubscription(ShellMqttClient client, ShellMqttSubscription subscription) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMqttSubscriptionController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("subscription", subscription);
            adapter.showAndWait();
            Boolean changed = adapter.getProp("changed");
            return Boolean.TRUE.equals(changed) ? adapter : null;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
            return null;
        }
    }

    /**
     * 打开发布消息独立窗口
     *
     * @param client      客户端
     * @param topic       预填主题
     * @param topicLocked 是否锁定主题
     */
    public static void publish(ShellMqttClient client, String topic, boolean topicLocked) {
        if (client == null) {
            return;
        }
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMqttPublishController.class);
            adapter.setProp("client", client);
            adapter.setProp("topic", topic == null ? "" : topic);
            adapter.setProp("topicLocked", topicLocked);
            adapter.showAndWait();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
