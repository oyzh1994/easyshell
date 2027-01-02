package cn.oyzh.easyshell.ui.redis;

import cn.oyzh.easyshell.controller.resp.key.ShellRespKeyAddController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.resp.ShellRespKeyTypeComboBox;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.resp.ShellJedisRespClient;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Redis 向量类型 GUI 入口测试（新增键表单与类型下拉能力开关）。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespVectorUiTest {

    private static final String HOST = System.getProperty("redis.vector.host", "127.0.0.1:16386");

    private static final String PASSWORD = System.getProperty("redis.vector.password", "123456");

    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    private static boolean reachable() {
        String[] hostPort = HOST.split(":");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(hostPort[0], Integer.parseInt(hostPort[1])), 1000);
            return true;
        } catch (Exception ignore) {
            return false;
        }
    }

    /**
     * 新增键表单应能按能力显隐 VECTOR 类型，并通过 GUI 入口写入真实向量键
     */
    @Test
    public void keyAddVectorEntry() throws Throwable {
        FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/fxml/resp/key/shellRespKeyAdd.fxml"));
        assertTrue(result.getController() instanceof ShellRespKeyAddController);
        ShellRespKeyAddController controller = (ShellRespKeyAddController) result.getController();
        Field typeField = ShellRespKeyAddController.class.getDeclaredField("type");
        typeField.setAccessible(true);
        ShellRespKeyTypeComboBox typeCombo = (ShellRespKeyTypeComboBox) typeField.get(controller);
        runOnFx(() -> {
            typeCombo.values(Locale.CHINA);
            assertTrue("键类型下拉框应始终包含 VECTOR 类型", typeCombo.getItems().contains("VECTOR"));
            assertEquals("VECTOR 类型应位于 JSON 后面", "VECTOR",
                    typeCombo.getItems().get(typeCombo.getItems().indexOf("JSON") + 1));
            typeCombo.values(Locale.CHINA);
            assertTrue("刷新键类型后仍应包含 VECTOR 类型", typeCombo.getItems().contains("VECTOR"));
            return null;
        });

        Assume.assumeTrue("Redis 向量测试端点不可达", reachable());
        ShellConnect connect = new ShellConnect();
        connect.setType("redis");
        connect.setHost(HOST);
        connect.setUser("default");
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(3);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        ShellJedisRespClient client = new ShellJedisRespClient(connect);
        client.startDatabase(0);
        String key = "qa:vector:ui:" + System.nanoTime();
        try {
            Field clientField = ShellRespKeyAddController.class.getDeclaredField("client");
            clientField.setAccessible(true);
            clientField.set(controller, client);
            Field memberField = ShellRespKeyAddController.class.getDeclaredField("vectorMember");
            memberField.setAccessible(true);
            Field vectorField = ShellRespKeyAddController.class.getDeclaredField("vectorValue");
            vectorField.setAccessible(true);
            Field attrField = ShellRespKeyAddController.class.getDeclaredField("vectorAttributes");
            attrField.setAccessible(true);
            Method addVectorNode = ShellRespKeyAddController.class.getDeclaredMethod("addVectorNode", int.class, String.class);
            addVectorNode.setAccessible(true);
            Boolean added = runOnFx(() -> {
                ((Editor) memberField.get(controller)).text("ui-member");
                ((Editor) vectorField.get(controller)).text("1, 0, 0");
                ((Editor) attrField.get(controller)).text("{\"from\":\"ui\"}");
                return (Boolean) addVectorNode.invoke(controller, 0, key);
            });
            assertTrue("GUI新增向量键应成功", added);
            assertEquals("vectorset", client.type(0, key));
            assertEquals(1, client.vcard(0, key));
            assertEquals("{\"from\":\"ui\"}", client.vgetattr(0, key, "ui-member"));
        } finally {
            client.del(0, key);
            client.close();
            runOnFx(() -> {
                controller.destroy();
                return null;
            });
        }
    }
}
