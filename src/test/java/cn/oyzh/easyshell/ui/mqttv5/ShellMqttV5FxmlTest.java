package cn.oyzh.easyshell.ui.mqttv5;

import cn.oyzh.easyshell.controller.connect.mqttv5.ShellAddMqttV5ConnectController;
import cn.oyzh.easyshell.controller.connect.mqttv5.ShellUpdateMqttV5ConnectController;
import cn.oyzh.easyshell.controller.mqttv5.ShellMqttV5PublishController;
import cn.oyzh.easyshell.controller.mqttv5.ShellMqttV5SubscriptionController;
import cn.oyzh.easyshell.controller.mqttv5.ShellMqttV5TopicController;
import cn.oyzh.easyshell.tabs.mqttv5.ShellMqttV5TabController;
import cn.oyzh.easyshell.tabs.mqttv5.home.ShellMqttV5HomeTabController;
import cn.oyzh.easyshell.tabs.mqttv5.messages.ShellMqttV5MessagesTabController;
import cn.oyzh.easyshell.tabs.mqttv5.server.ShellMqttV5MonitorTabController;
import cn.oyzh.easyshell.tabs.mqttv5.server.ShellMqttV5ServerInfoTabController;
import cn.oyzh.easyshell.tabs.mqttv5.server.ShellMqttV5ServerTabController;
import cn.oyzh.easyshell.tabs.mqttv5.subscriptions.ShellMqttV5SubscriptionsTabController;
import cn.oyzh.easyshell.tabs.mqttv5.topics.ShellMqttV5TopicsTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * MQTT v5 界面 FXML 加载测试。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5FxmlTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                startup.countDown();
            });
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        if (!startup.await(20, TimeUnit.SECONDS)) {
            throw new IllegalStateException("JavaFX startup timeout");
        }
    }

    @Test
    public void connectFormsLoad() throws Throwable {
        String[] fields = {"name", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType", "readonlyMode",
                "enableSSL", "userName", "password", "clientId", "cleanStart", "sessionExpiry", "keepAlive",
                "autoReconnect", "willEnabled", "willTopic", "willPayload", "willQos", "willRetain", "willDelay",
                "proxyPane", "jumpPane", "tabPane"};
        verify("/fxml/connect/mqttv5/shellAddMqttV5Connect.fxml", ShellAddMqttV5ConnectController.class, fields);
        verify("/fxml/connect/mqttv5/shellUpdateMqttV5Connect.fxml", ShellUpdateMqttV5ConnectController.class, fields);
    }

    @Test
    public void mainTabLoads() throws Throwable {
        verify("/tabs/mqttv5/shellMqttV5Tab.fxml", ShellMqttV5TabController.class,
                "root", "tabPane", "treeView", "filterKW");
    }

    @Test
    public void homeTabLoads() throws Throwable {
        verify("/tabs/mqttv5/home/shellMqttV5HomeTab.fxml", ShellMqttV5HomeTabController.class,
                "version", "serverName", "messageCount");
    }

    @Test
    public void topicsTabLoads() throws Throwable {
        verify("/tabs/mqttv5/topics/shellMqttV5TopicsTab.fxml", ShellMqttV5TopicsTabController.class,
                "searchFilter", "stateColumn", "actionColumn", "topicTable", "infoLabel");
    }

    @Test
    public void topicWindowLoads() throws Throwable {
        verify("/fxml/mqttv5/shellMqttV5Topic.fxml", ShellMqttV5TopicController.class,
                "root", "topicTitle", "stateChip", "retainChip", "countChip", "payloadTime", "propertiesLabel",
                "payloadArea", "historyTable");
    }

    @Test
    public void publishWindowLoads() throws Throwable {
        verify("/fxml/mqttv5/shellMqttV5Publish.fxml", ShellMqttV5PublishController.class,
                "root", "topic", "format", "qos", "retain", "payloadFormat", "contentType", "responseTopic",
                "correlationData", "expiry", "userProps", "payload");
    }

    @Test
    public void subscriptionsTabLoads() throws Throwable {
        verify("/tabs/mqttv5/subscriptions/shellMqttV5SubscriptionsTab.fxml", ShellMqttV5SubscriptionsTabController.class,
                "searchFilter", "actionColumn", "subTable", "infoLabel");
    }

    @Test
    public void serverTabLoads() throws Throwable {
        verify("/tabs/mqttv5/server/shellMqttV5ServerTab.fxml", ShellMqttV5ServerTabController.class,
                "refreshBtn", "updatedLabel", "emptyLabel", "tabPane", "monitorController", "infoController");
    }

    @Test
    public void serverMonitorTabLoads() throws Throwable {
        verify("/tabs/mqttv5/server/shellMqttV5MonitorTab.fxml", ShellMqttV5MonitorTabController.class,
                "clientChart", "messageChart", "trafficChart", "subscriptionChart");
    }

    @Test
    public void serverInfoTabLoads() throws Throwable {
        verify("/tabs/mqttv5/server/shellMqttV5ServerInfoTab.fxml", ShellMqttV5ServerInfoTabController.class,
                "infoTable");
    }

    @Test
    public void messagesTabLoads() throws Throwable {
        verify("/tabs/mqttv5/messages/shellMqttV5MessagesTab.fxml", ShellMqttV5MessagesTabController.class,
                "searchMsg", "qosFilter", "dirFilter", "retainFilter", "infoLabel", "messageTable");
    }

    @Test
    public void subscriptionDialogLoads() throws Throwable {
        verify("/fxml/mqttv5/shellMqttV5Subscription.fxml", ShellMqttV5SubscriptionController.class,
                "topicFilter", "qos", "noLocal", "rap", "retainHandling", "subscriptionId");
    }

    private static void verify(String fxml, Class<?> controller, String... fields) throws Throwable {
        AtomicReference<FXMLResult> ref = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ref.set(FXMLLoaderExt.loadFromUrl(fxml));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(20, TimeUnit.SECONDS)) {
            throw new AssertionError("FXML加载超时：" + fxml);
        }
        if (error.get() != null) {
            throw error.get();
        }
        FXMLResult result = ref.get();
        if (result == null) {
            throw new AssertionError("FXML加载失败：" + fxml);
        }
        if (!(result.getNode() instanceof Parent || result.getNode() instanceof FXTab)) {
            throw new AssertionError("根节点类型错误：" + fxml + ", 实际节点=" + result.getNode());
        }
        if (!controller.isInstance(result.getController())) {
            throw new AssertionError("控制器类型错误：" + fxml + ", 实际=" + result.getController());
        }
        for (String fieldName : fields) {
            Field field = findField(controller, fieldName);
            if (field == null) {
                throw new AssertionError("控制器缺少字段：" + fieldName);
            }
            field.setAccessible(true);
            if (field.get(result.getController()) == null) {
                throw new AssertionError("FXML未注入字段：" + fxml + "#" + fieldName);
            }
        }
    }

    private static Field findField(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ex) {
                current = current.getSuperclass();
            }
        }
        return null;
    }
}