package cn.oyzh.easyshell.ui.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.ipmi.ShellIpmiTermWidget;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiDeviceTabController;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiTabController;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiTermTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.chart.FXLineChart;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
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

        // 顶层子标签顺序：服务器在前，终端在后
        assertTrue("根节点应为标签页面板", result.getNode() instanceof TabPane);
        TabPane tabPane = (TabPane) result.getNode();
        assertTrue("应包含服务器与终端两个顶层子标签", tabPane.getTabs().size() == 2);
        Tab firstTab = tabPane.getTabs().get(0);
        Tab secondTab = tabPane.getTabs().get(1);
        assertNotNull("第一个顶层子标签不应为 null", firstTab);
        assertNotNull("第二个顶层子标签不应为 null", secondTab);
        Parent rootNode = (Parent) result.getNode();
        List<?> subControllers = ((ShellIpmiTabController) controller).getSubControllers();
        assertTrue("子控制器应先设备后终端，实际 " + subControllers,
                subControllers.size() == 2 && subControllers.get(0) == deviceController && subControllers.get(1) == termController);
        FixedTab deviceRoot = (FixedTab) assertField(deviceController, "root", FixedTab.class);
        FixedTab termRoot = (FixedTab) assertField(termController, "root", FixedTab.class);
        assertNotNull("服务器标签文本应由资源解析", deviceRoot.getText());
        assertFalse("服务器标签文本不应为空", deviceRoot.getText().isBlank());
        assertNotNull("终端标签文本应由资源解析", termRoot.getText());
        String tabFxml = readResource("/tabs/ipmi/shellIpmiTab.fxml");
        assertTrue("shellIpmiTab.fxml 中 deviceTab 应排在 termTab 之前",
                tabFxml.indexOf("fx:id=\"deviceTab\"") >= 0
                        && tabFxml.indexOf("fx:id=\"termTab\"") > tabFxml.indexOf("fx:id=\"deviceTab\""));
        String deviceFxml = readResource("/tabs/ipmi/shellIpmiDeviceTab.fxml");
        assertTrue("设备页标签应引用 shell.ipmi.deviceTab 资源", deviceFxml.contains("%shell.ipmi.deviceTab"));

        // 终端子标签页：清屏与导出日志图标按钮
        assertField(termController, "root", FixedTab.class);
        assertField(termController, "widget", ShellIpmiTermWidget.class);
        assertField(termController, "termSize", FXText.class);
        assertField(termController, "solTip", FXLabel.class);
        assertNotNull("终端页应有清屏按钮", rootNode.lookup("#clearButton"));
        assertNotNull("终端页应有导出日志按钮", rootNode.lookup("#exportLogButton"));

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

        // 新增：导出报告/软关机/机箱扩展信息
        assertField(deviceController, "refreshButton", FXButton.class);
        assertField(deviceController, "reportButton", FXButton.class);
        assertField(deviceController, "softShutdownButton", FXButton.class);
        assertField(deviceController, "pohValue", FXLabel.class);
        assertField(deviceController, "restartCauseValue", FXLabel.class);
        assertField(deviceController, "bmcTimeValue", FXLabel.class);
        assertField(deviceController, "fruSummary", FXLabel.class);
        assertField(deviceController, "sensorSummary", FXLabel.class);
        assertField(deviceController, "selSummary", FXLabel.class);

        // 新增：传感器搜索/仅异常/自动刷新
        assertField(deviceController, "sensorSearchField", ClearableTextField.class);
        assertField(deviceController, "sensorFilterCombo", FXComboBox.class);
        assertField(deviceController, "autoRefreshCombo", FXComboBox.class);

        // 新增：SEL 搜索/方向/清空
        assertField(deviceController, "selSearchField", ClearableTextField.class);
        assertField(deviceController, "selDirectionCombo", FXComboBox.class);
        assertField(deviceController, "clearSelButton", FXButton.class);

        // 新增：启动与维护
        assertField(deviceController, "bootCurrentValue", FXLabel.class);
        assertField(deviceController, "bootDeviceCombo", FXComboBox.class);
        assertField(deviceController, "bootOptionCombo", FXComboBox.class);
        assertField(deviceController, "bootApplyButton", FXButton.class);
        assertField(deviceController, "selTimeValue", FXLabel.class);
        assertField(deviceController, "localTimeValue", FXLabel.class);
        assertField(deviceController, "syncTimeButton", FXButton.class);

        // 新增：原始命令模板/历史/复制
        assertField(deviceController, "rawTemplateCombo", FXComboBox.class);
        assertField(deviceController, "rawHistoryCombo", FXComboBox.class);
        assertField(deviceController, "executeRawButton", FXButton.class);
        assertField(deviceController, "copyRawButton", FXButton.class);

        // 新增：BMC 维护
        assertField(deviceController, "selfTestButton", FXButton.class);
        assertField(deviceController, "selfTestValue", FXLabel.class);
        assertField(deviceController, "coldResetButton", FXButton.class);
        assertField(deviceController, "warmResetButton", FXButton.class);
        assertField(deviceController, "watchdogStatusValue", FXLabel.class);
        assertField(deviceController, "watchdogUseCombo", FXComboBox.class);
        assertField(deviceController, "watchdogActionCombo", FXComboBox.class);
        assertField(deviceController, "watchdogTimeoutField", NumberTextField.class);
        assertField(deviceController, "watchdogApplyButton", FXButton.class);
        assertField(deviceController, "watchdogStopButton", FXButton.class);
        assertField(deviceController, "watchdogResetButton", FXButton.class);

        // 新增：传感器趋势
        assertField(deviceController, "trendSensorCombo", FXComboBox.class);
        assertField(deviceController, "trendSummaryLabel", FXLabel.class);
        assertField(deviceController, "trendChart", FXLineChart.class);

        // 新增：P2 批量操作入口 / 网络与用户 / DCMI
        // 暂隐藏（2026-12-18）：批量操作入口与 UI 形态待重新设计，先注释 batchButton 断言与对应字段。
        // 取代：改为校验设备页装载后不存在 #batchButton 节点。
        // assertField(deviceController, "batchButton", FXButton.class);
        assertFalse("批量操作入口暂隐藏，设备页不应存在 batchButton 节点",
                rootNode.lookupAll("#batchButton").iterator().hasNext());
        assertField(deviceController, "networkUsersTab", FXTab.class);
        assertField(deviceController, "networkSummary", FXLabel.class);
        assertField(deviceController, "networkChannelValue", FXLabel.class);
        assertField(deviceController, "networkMacValue", FXLabel.class);
        assertField(deviceController, "networkIpValue", FXLabel.class);
        assertField(deviceController, "networkMaskValue", FXLabel.class);
        assertField(deviceController, "networkGatewayValue", FXLabel.class);
        assertField(deviceController, "networkVlanValue", FXLabel.class);
        assertField(deviceController, "userSummary", FXLabel.class);
        assertField(deviceController, "userTable", FXTableView.class);
        assertField(deviceController, "dcmiVersionValue", FXLabel.class);
        assertField(deviceController, "dcmiCapabilityValue", FXLabel.class);
        assertField(deviceController, "dcmiCurrentValue", FXLabel.class);
        assertField(deviceController, "dcmiAvgValue", FXLabel.class);
        assertField(deviceController, "dcmiMinValue", FXLabel.class);
        assertField(deviceController, "dcmiMaxValue", FXLabel.class);
        assertField(deviceController, "dcmiTempValue", FXLabel.class);
        assertField(deviceController, "dcmiTrendSummary", FXLabel.class);
        assertField(deviceController, "dcmiPowerChart", FXLineChart.class);

        // 设备页内各子页动作按钮节点存在
        // 取代说明：批量操作入口暂隐藏，batchButton 从控件节点校验中移除，改为下方隐藏断言。
        for (String id : new String[]{"sensorDetailButton", "clearSelButton", "bootApplyButton",
                "syncTimeButton", "reportButton", "softShutdownButton", "selfTestButton",
                "coldResetButton", "warmResetButton", "watchdogApplyButton", "trendChart",
                "userTable", "dcmiPowerChart"}) {
            assertNotNull("设备页应包含控件 " + id, rootNode.lookup("#" + id));
        }
        // 取代说明：批量操作入口暂隐藏，openBatch 动作绑定已注释，从 handler 校验中移除。
        for (String handler : new String[]{"#fruDetail", "#copyFru", "#exportFru", "#copySel", "#exportSel",
                "#clearSel", "#exportReport", "#softShutdown", "#applyBootDevice", "#syncBmcTime",
                "#copyRawResult", "#executeRaw", "#runSelfTest", "#coldReset", "#warmReset",
                "#applyWatchdog", "#stopWatchdog", "#resetWatchdog"}) {
            assertTrue("设备页 FXML 应绑定动作 " + handler, deviceFxml.contains(handler));
        }
        assertTrue("设备页应包含 BMC 维护标签", deviceFxml.contains("%shell.ipmi.bmcMaintenance"));
        assertTrue("设备页应包含传感器趋势标签", deviceFxml.contains("%shell.ipmi.sensorTrend"));
        // 取代说明：批量操作入口暂隐藏，按钮定义保留在 XML 注释中，激活节点不应出现 batchButton/openBatch。
        String activeDeviceFxml = deviceFxml.replaceAll("(?s)<!--.*?-->", "");
        assertFalse("设备页激活内容不应包含批量操作按钮",
                activeDeviceFxml.contains("batchButton") || activeDeviceFxml.contains("%shell.ipmi.batchAction"));
        assertFalse("设备页激活内容不应绑定 openBatch", activeDeviceFxml.contains("#openBatch"));
        assertTrue("设备页应包含网络与用户标签", deviceFxml.contains("%shell.ipmi.networkUsers"));
        assertTrue("设备页应包含 DCMI 标签", deviceFxml.contains("%shell.ipmi.dcmi"));
        assertTrue("设备页应包含用户表列", deviceFxml.contains("%shell.ipmi.userPrivilege"));
        assertEquals("网络与用户", i18nValue("zh_CN", "shell.ipmi.networkUsers"));
        assertEquals("網路與使用者", i18nValue("zh_TW", "shell.ipmi.networkUsers"));
        assertEquals("Network & Users", i18nValue("en", "shell.ipmi.networkUsers"));
        assertEquals("批量操作", i18nValue("zh_CN", "shell.ipmi.batchAction"));
        assertEquals("局域网发现", i18nValue("zh_CN", "shell.ipmi.discoverButton"));

        // 8 语言标签文案：zh_CN=服务器，zh_TW=伺服器，en=Server
        assertEquals("服务器", i18nValue("zh_CN", "shell.ipmi.deviceTab"));
        assertEquals("伺服器", i18nValue("zh_TW", "shell.ipmi.deviceTab"));
        assertEquals("Server", i18nValue("en", "shell.ipmi.deviceTab"));
    }

    /**
     * SOL 不可用时终端页不应打开 JediTerm 会话（避免 emulator 线程读空输入流报 Exception running terminal），
     * 但须显示 SOL 不可用提示且保留手动刷新重试路径。
     */
    @Test
    public void solUnavailableSkipsTerminalSessionButShowsTip() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/ipmi/shellIpmiTermTab.fxml");
                Object controller = result.getController();
                assertTrue(controller instanceof ShellIpmiTermTabController);
                ShellIpmiTermTabController termController = (ShellIpmiTermTabController) controller;
                ShellIpmiTermWidget widget = (ShellIpmiTermWidget) assertField(termController, "widget", ShellIpmiTermWidget.class);
                FXLabel solTip = (FXLabel) assertField(termController, "solTip", FXLabel.class);
                // 未启动的客户端 SOL 控制台为空，isSolAvailable() 返回 false
                ShellIpmiClient client = new ShellIpmiClient(new ShellConnect());
                assertFalse("前置条件：未连接客户端的 SOL 应不可用", client.isSolAvailable());
                termController.init(client);
                // 核心断言：SOL 不可用时不应打开 JediTerm 会话（连接器未挂到 widget 上）
                assertNull("SOL 不可用不应打开终端会话", widget.getTtyConnector());
                assertTrue("SOL 不可用应显示提示", solTip.isVisible());
                assertTrue("SOL 不可用提示应被托管占位", solTip.isManaged());
                assertNotNull("SOL 不可用提示应有文本", solTip.getText());
                // runSnippet 在无会话时不应抛空指针
                termController.runSnippet("echo hi");
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("SOL 不可用降级测试超时", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("SOL 不可用降级测试失败: " + error.get(), error.get());
        }
    }

    /**
     * 读取类路径文本资源
     */
    private static String readResource(String path) throws IOException {
        try (InputStream input = ShellIpmiTabFxmlTest.class.getResourceAsStream(path)) {
            assertNotNull("应存在资源 " + path, input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 读取指定语言资源文件中的键值
     */
    private static String i18nValue(String locale, String key) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = ShellIpmiTabFxmlTest.class.getResourceAsStream("/i18n_" + locale + ".properties")) {
            assertNotNull("应存在资源文件 i18n_" + locale + ".properties", input);
            properties.load(new java.io.InputStreamReader(input, StandardCharsets.UTF_8));
        }
        return properties.getProperty(key);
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
