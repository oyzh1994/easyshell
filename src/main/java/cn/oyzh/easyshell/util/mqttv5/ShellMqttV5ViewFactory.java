package cn.oyzh.easyshell.util.mqttv5;

import cn.oyzh.easyshell.controller.mqttv5.ShellMqttV5PublishController;
import cn.oyzh.easyshell.controller.mqttv5.ShellMqttV5SubscriptionController;
import cn.oyzh.easyshell.controller.mqttv5.ShellMqttV5TopicController;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * MQTT v5 视图工厂
 *
 * @author oyzh
 * @since 2026-12-26
 */
public final class ShellMqttV5ViewFactory {

    /**
     * 私有构造
     */
    private ShellMqttV5ViewFactory() {
    }

    /**
     * 新增订阅弹窗
     *
     * @param client 客户端
     * @return 窗口适配器
     */
    public static StageAdapter addSubscription(ShellMqttV5Client client) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMqttV5SubscriptionController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("subscription", null);
            adapter.showAndWait();
            Boolean changed = adapter.getProp("changed");
            return Boolean.TRUE.equals(changed) ? adapter : null;
        } catch (Exception ex) {
            ex.printStackTrace();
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
    public static StageAdapter editSubscription(ShellMqttV5Client client, ShellMqttV5Subscription subscription) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMqttV5SubscriptionController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("subscription", subscription);
            adapter.showAndWait();
            Boolean changed = adapter.getProp("changed");
            return Boolean.TRUE.equals(changed) ? adapter : null;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
            return null;
        }
    }

    /**
     * 打开主题详情独立窗口
     *
     * @param client 客户端
     * @param topic  主题
     * @param info   主题信息
     */
    public static void openTopic(ShellMqttV5Client client, String topic, ShellMqttV5TopicInfo info) {
        if (client == null) {
            return;
        }
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMqttV5TopicController.class);
            adapter.setProp("client", client);
            adapter.setProp("topic", topic == null ? "" : topic);
            if (info != null) {
                adapter.setProp("info", info);
            }
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 打开发布消息独立窗口
     *
     * @param client      客户端
     * @param topic       预填主题
     * @param topicLocked 是否锁定主题
     */
    public static void publish(ShellMqttV5Client client, String topic, boolean topicLocked) {
        if (client == null) {
            return;
        }
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMqttV5PublishController.class);
            adapter.setProp("client", client);
            adapter.setProp("topic", topic == null ? "" : topic);
            adapter.setProp("topicLocked", topicLocked);
            adapter.showAndWait();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
