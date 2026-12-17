package cn.oyzh.easyshell.ui.ipmi;

import cn.oyzh.easyshell.ipmi.ShellIpmiTermWidget;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiDeviceTabController;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiTabController;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiTermTabController;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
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

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * IPMI 标签页 FXML 装载测试：校验父控制器与终端/设备两个子标签页的控件绑定。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiTabFxmlTest {

    /**
     * 启动 JavaFX
     *
     * @throws Exception 异常
     */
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
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 加载 shellIpmiTab.fxml 并校验终端与设备两个子标签页控件绑定
     *
     * @throws Exception 异常
     */
    @Test
    public void ipmiTabLoadsWithTerminalAndDeviceTabs() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<FXMLResult> resultRef = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                resultRef.set(FXMLLoaderExt.loadFromUrl("/tabs/ipmi/shellIpmiTab.fxml"));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("加载 IPMI 标签页超时", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("加载 IPMI 标签页失败: " + error.get(), error.get());
        }
        FXMLResult result = resultRef.get();
        assertNotNull(result);
        assertTrue(result.getNode() instanceof Parent);
        assertTrue(result.getController() instanceof ShellIpmiTabController);

        Object controller = result.getController();
        Object termController = assertField(controller, "termTabController", ShellIpmiTermTabController.class);
        Object deviceController = assertField(controller, "deviceTabController", ShellIpmiDeviceTabController.class);

        // 终端子标签页
        assertField(termController, "root", FixedTab.class);
        assertField(termController, "widget", ShellIpmiTermWidget.class);
        assertField(termController, "termSize", FXText.class);
        assertField(termController, "solTip", FXLabel.class);

        // 设备子标签页：概览/机箱控制/表格/原始命令
        assertField(deviceController, "root", FixedTab.class);
        assertField(deviceController, "connectionBadge", FXLabel.class);
        assertField(deviceController, "deviceIdValue", FXLabel.class);
        assertField(deviceController, "firmwareValue", FXLabel.class);
        assertField(deviceController, "auxFirmwareValue", FXLabel.class);
        assertField(deviceController, "ipmiVersionValue", FXLabel.class);
        assertField(deviceController, "manufacturerValue", FXLabel.class);
        assertField(deviceController, "productValue", FXLabel.class);
        assertField(deviceController, "powerStateBadge", FXLabel.class);
        assertField(deviceController, "faultsBadge", FXLabel.class);
        assertField(deviceController, "identifyStateValue", FXLabel.class);
        assertField(deviceController, "restorePolicyValue", FXLabel.class);
        assertField(deviceController, "lastPowerEventValue", FXLabel.class);
        assertField(deviceController, "faultsValue", FXLabel.class);
        assertField(deviceController, "powerOnButton", FXButton.class);
        assertField(deviceController, "powerOffButton", FXButton.class);
        assertField(deviceController, "powerCycleButton", FXButton.class);
        assertField(deviceController, "hardResetButton", FXButton.class);
        assertField(deviceController, "sensorTable", FXTableView.class);
        assertField(deviceController, "fruTable", FXTableView.class);
        assertField(deviceController, "selTable", FXTableView.class);
        assertField(deviceController, "rawField", ClearableTextField.class);
        assertField(deviceController, "rawResult", FXTextArea.class);
    }

    /**
     * 校验控制器字段存在且类型匹配
     */
    private static Object assertField(Object controller, String name, Class<?> type) throws Exception {
        Field field = controller.getClass().getDeclaredField(name);
        field.setAccessible(true);
        Object value = field.get(controller);
        assertNotNull(name + " 不应为 null", value);
        assertTrue(name + " 应为 " + type.getSimpleName() + "，实际 " + value.getClass().getName(),
                type.isInstance(value));
        return value;
    }
}
