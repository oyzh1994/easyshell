package cn.oyzh.easyshell.ui.mqtt;

import cn.oyzh.easyshell.controller.connect.mqtt.ShellAddMqttConnectController;
import cn.oyzh.easyshell.controller.connect.mqtt.ShellUpdateMqttConnectController;
import cn.oyzh.easyshell.controller.mqtt.ShellMqttPublishController;
import cn.oyzh.easyshell.controller.mqtt.ShellMqttSubscriptionController;
import cn.oyzh.easyshell.tabs.mqtt.ShellMqttTabController;
import cn.oyzh.easyshell.tabs.mqtt.home.ShellMqttHomeTabController;
import cn.oyzh.easyshell.tabs.mqtt.messages.ShellMqttMessagesTabController;
import cn.oyzh.easyshell.tabs.mqtt.server.ShellMqttMonitorTabController;
import cn.oyzh.easyshell.tabs.mqtt.server.ShellMqttServerInfoTabController;
import cn.oyzh.easyshell.tabs.mqtt.server.ShellMqttServerTabController;
import cn.oyzh.easyshell.tabs.mqtt.subscriptions.ShellMqttSubscriptionsTabController;
import cn.oyzh.easyshell.tabs.mqtt.topics.ShellMqttTopicsTabController;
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
 * MQTT 界面 FXML 加载测试。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttFxmlTest {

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
                "sessionExpiryLabel", "sessionExpiryRow", "willDelayLabel", "willDelayRow",
                "protocolVersion",
                "proxyPane", "jumpPane", "tabPane"};
        verify("/fxml/connect/mqtt/shellAddMqttConnect.fxml", ShellAddMqttConnectController.class, fields);
        verify("/fxml/connect/mqtt/shellUpdateMqttConnect.fxml", ShellUpdateMqttConnectController.class, fields);
    }

    @Test
    public void mainTabLoads() throws Throwable {
        verify("/tabs/mqtt/shellMqttTab.fxml", ShellMqttTabController.class,
                "root", "tabPane", "treeView", "filterKW");
    }

    @Test
    public void homeTabLoads() throws Throwable {
        verify("/tabs/mqtt/home/shellMqttHomeTab.fxml", ShellMqttHomeTabController.class,
                "version", "serverName", "clientId", "messageCount");
    }

    @Test
    public void topicsTabLoads() throws Throwable {
        verify("/tabs/mqtt/topics/shellMqttTopicsTab.fxml", ShellMqttTopicsTabController.class,
                "searchFilter", "stateColumn", "actionColumn", "topicTable", "infoLabel");
    }

    @Test
    public void publishWindowLoads() throws Throwable {
        verify("/fxml/mqtt/shellMqttPublish.fxml", ShellMqttPublishController.class,
                "tabPane", "advancedTab", "root", "topic", "format", "qos",
                "retain", "payloadFormat", "contentType", "responseTopic",
                "correlationData", "expiry", "userProps", "payload");
    }

    @Test
    public void subscriptionsTabLoads() throws Throwable {
        verify("/tabs/mqtt/subscriptions/shellMqttSubscriptionsTab.fxml", ShellMqttSubscriptionsTabController.class,
                "searchFilter", "actionColumn", "subTable", "infoLabel");
    }

    @Test
    public void serverTabLoads() throws Throwable {
        verify("/tabs/mqtt/server/shellMqttServerTab.fxml", ShellMqttServerTabController.class,
                "refreshBtn", "updatedLabel", "emptyLabel", "tabPane", "monitorController", "infoController");
    }

    @Test
    public void serverMonitorTabLoads() throws Throwable {
        verify("/tabs/mqtt/server/shellMqttMonitorTab.fxml", ShellMqttMonitorTabController.class,
                "clientChart", "messageChart", "trafficChart", "subscriptionChart");
    }

    @Test
    public void serverInfoTabLoads() throws Throwable {
        verify("/tabs/mqtt/server/shellMqttServerInfoTab.fxml", ShellMqttServerInfoTabController.class,
                "infoTable");
    }

    @Test
    public void messagesTabLoads() throws Throwable {
        verify("/tabs/mqtt/messages/shellMqttMessagesTab.fxml", ShellMqttMessagesTabController.class,
                "searchMsg", "packetTypeFilter", "qosFilter", "dirFilter", "retainFilter", "infoLabel", "messageTable", "payloadTime",
                "propertiesLabel", "payloadArea");
    }

    @Test
    public void subscriptionDialogLoads() throws Throwable {
        verify("/fxml/mqtt/shellMqttSubscription.fxml", ShellMqttSubscriptionController.class,
                "topicFilter", "qos", "noLocal", "rap", "v5OptionsRow", "retainHandlingLabel", "retainHandling",
                "subscriptionIdLabel", "subscriptionId");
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