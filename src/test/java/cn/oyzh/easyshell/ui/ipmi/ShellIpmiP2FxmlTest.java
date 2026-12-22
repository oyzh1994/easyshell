package cn.oyzh.easyshell.ui.ipmi;

import cn.oyzh.easyshell.controller.connect.ipmi.ShellIpmiDiscoveryController;
import cn.oyzh.easyshell.controller.tool.ShellToolController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.connect.ShellConnectMultiSelectTextField;
import cn.oyzh.easyshell.module.ShellProtocolModules;
import cn.oyzh.easyshell.popups.connect.ShellConnectMultiSelectPopupController;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiBatchToolTabController;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiDeviceTabController;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupManager;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.list.FXListView;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.input.MouseEvent;
import javafx.stage.WindowEvent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * IPMI P2 弹窗 FXML 装载测试：批量操作窗口与局域网发现窗口的控件绑定与动作方法。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellIpmiP2FxmlTest {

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

    // /**
    //  * 批量操作窗口：下拉框、全选框、目标容器、结果区域、执行按钮与摘要绑定
    //  *
    //  * @throws Exception 异常
    //  */
    // @Test
    // public void batchWindowLoadsWithControls() throws Exception {
    //     FXMLResult result = load("/fxml/connect/ipmi/shellIpmiBatch.fxml");
    //     Object controller = result.getController();
    //     assertTrue("controller should be ShellIpmiBatchController",
    //             controller instanceof ShellIpmiBatchController);
    //     assertField(controller, "actionCombo", FXComboBox.class);
    //     assertField(controller, "groupCombo", FXComboBox.class);
    //     assertField(controller, "selectAllCheck", FXCheckBox.class);
    //     assertField(controller, "connBox", FXVBox.class);
    //     assertField(controller, "resultArea", FXTextArea.class);
    //     assertField(controller, "runButton", FXButton.class);
    //     assertField(controller, "summaryLabel", FXLabel.class);
    //     // 动作方法存在
    //     assertNotNull("批量窗口应有 run 动作",
    //             controller.getClass().getDeclaredMethod("run", MouseEvent.class));
    //     String fxml = readResource("/fxml/connect/ipmi/shellIpmiBatch.fxml");
    //     assertTrue("批量窗口应包含动作绑定", fxml.contains("#run"));
    //     assertTrue("批量窗口应引用批量操作资源", fxml.contains("%shell.ipmi.batchAction"));
    //     assertTrue("批量窗口应引用目标设备资源", fxml.contains("%shell.ipmi.batchTargets"));
    //     assertTrue("批量窗口应引用全选资源", fxml.contains("%shell.ipmi.batchSelectAll"));
    //     assertTrue("批量窗口应引用开始执行资源", fxml.contains("%shell.ipmi.batchRun"));
    //     assertTrue("批量窗口应引用分组筛选资源", fxml.contains("%shell.ipmi.batchGroup"));
    //     assertTrue("批量窗口应绑定分组下拉框", fxml.contains("fx:id=\"groupCombo\""));
    // }

    /**
     * 工具箱 IPMI 批量操作标签页内容：操作下拉、目标多选下拉、结果区、执行按钮与摘要绑定
     *
     * @throws Exception 异常
     */
    @Test
    public void ipmiBatchToolTabLoadsWithControls() throws Exception {
        FXMLResult result = load("/fxml/tool/shellToolIpmiBatchTab.fxml");
        Object controller = result.getController();
        assertTrue("controller should be ShellIpmiBatchToolTabController",
                controller instanceof ShellIpmiBatchToolTabController);
        assertField(controller, "actionCombo", FXComboBox.class);
        assertField(controller, "targetField", ShellConnectMultiSelectTextField.class);
        assertField(controller, "targetCountLabel", FXLabel.class);
        assertField(controller, "resultArea", FXTextArea.class);
        assertField(controller, "runButton", FXButton.class);
        assertField(controller, "summaryLabel", FXLabel.class);
        assertNotNull("批量操作标签页应有 run 动作",
                controller.getClass().getDeclaredMethod("run"));
        String fxml = readResource("/fxml/tool/shellToolIpmiBatchTab.fxml");
        assertTrue("标签页应包含执行动作绑定", fxml.contains("#run"));
        assertTrue("标签页应引用批量操作资源", fxml.contains("%shell.ipmi.batchAction"));
        assertTrue("标签页应引用目标设备资源", fxml.contains("%shell.ipmi.batchTargets"));
        assertFalse("标签页执行按钮应使用 ExecuteButton 默认执行文案", fxml.contains("%shell.ipmi.batchRun"));
        assertTrue("标签页执行按钮应为标准 ExecuteButton", fxml.contains("<ExecuteButton fx:id=\"runButton\" onAction=\"#run\" realHeight=\"30\">"));
        assertTrue("目标输入框应与操作下拉/结果区等宽对齐",
                fxml.contains("<ShellConnectMultiSelectTextField fx:id=\"targetField\" realHeight=\"30\" flexWidth=\"100% - 180\">"));
        assertTrue("已选台数标签应与输入框同行并保持间距",
                fxml.contains("<FXLabel fx:id=\"targetCountLabel\">")
                        && fxml.contains("<Insets left=\"10\" top=\"10\"/>"));
        assertTrue("目标选择行应与上下表单控件左对齐", fxml.contains("<HBox.margin>"));
        assertFalse("批量操作标签页不应再有分组筛选", fxml.contains("groupCombo") || fxml.contains("batchGroup"));
    }

    /**
     * 工具箱 IPMI 批量操作标签页由 IPMI 模块加载器定义并可归还租约
     *
     * @throws Exception 异常
     */
    @Test
    public void ipmiBatchToolTabCreatedByModuleLoader() throws Exception {
        AtomicReference<Object> ref = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXTab tab = ShellProtocolModules.newToolTab(ShellProtocolModules.IPMI);
                assertNotNull("应能创建 IPMI 批量操作标签页", tab);
                assertTrue("标签页应为固定页签", tab instanceof FixedTab);
                assertTrue("标签页应由 IPMI 模块加载器定义",
                        tab.getClass().getClassLoader() != ShellIpmiP2FxmlTest.class.getClassLoader());
                assertEquals("标签页应为 IPMI 批量操作标签页", "cn.oyzh.easyshell.tabs.ipmi.ShellIpmiBatchToolTab",
                        tab.getClass().getName());
                Object controller = tab.getProp("_controller");
                assertNotNull("标签页应挂接控制器", controller);
                assertEquals("标签页控制器应为 IPMI 批量操作控制器",
                        "cn.oyzh.easyshell.tabs.ipmi.ShellIpmiBatchToolTabController",
                        controller.getClass().getName());
                assertTrue("标签页控制器应由同一模块加载器定义",
                        controller instanceof StageController
                                && controller.getClass().getClassLoader() == tab.getClass().getClassLoader());
                assertEquals("标签页标题应为协议名 IPMI", "IPMI", tab.getText());
                ref.set(tab);
                // 模拟工具窗口关闭：控制器归还租约
                ((StageController) controller).onWindowHidden(null);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("创建 IPMI 批量操作标签页超时", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("创建 IPMI 批量操作标签页失败: " + error.get(), error.get());
        }
        assertNotNull(ref.get());
        assertEquals("工具窗口关闭后应归还 IPMI 模块租约", 0,
                ShellProtocolModules.pool().activeCount(ShellProtocolModules.IPMI));
    }

    /**
     * 工具箱窗口动态加入 IPMI 批量操作标签页，且不引入分组筛选
     *
     * @throws Exception 异常
     */
    @Test
    public void toolWindowAddsIpmiBatchTab() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/tool/shellTool.fxml");
                Object controller = result.getController();
                assertTrue("工具窗口控制器应为 ShellToolController",
                        controller instanceof ShellToolController);
                String toolFxml = readResource("/fxml/tool/shellTool.fxml");
                assertFalse("工具窗口不应静态 include telnet 标签页（依赖驱动类库）",
                        toolFxml.contains("shellToolTelnetTab.fxml"));
                assertFalse("工具窗口不应静态 include zookeeper 标签页（依赖驱动类库）",
                        toolFxml.contains("shellToolZookeeperTab.fxml"));
                List<?> subControllers = ((ShellToolController) controller).getSubControllers();
                Object ipmiController = null;
                Object telnetController = null;
                Object zookeeperController = null;
                for (Object sub : subControllers) {
                    if (sub == null) {
                        continue;
                    }
                    String name = sub.getClass().getName();
                    if ("cn.oyzh.easyshell.tabs.ipmi.ShellIpmiBatchToolTabController".equals(name)) {
                        ipmiController = sub;
                    } else if ("cn.oyzh.easyshell.controller.tool.ShellToolTelnetTabController".equals(name)) {
                        telnetController = sub;
                    } else if ("cn.oyzh.easyshell.controller.tool.ShellToolZookeeperTabController".equals(name)) {
                        zookeeperController = sub;
                    }
                }
                assertNotNull("开发态类路径具备协议类库时应动态加载 telnet 标签页", telnetController);
                assertNotNull("开发态类路径具备协议类库时应动态加载 zookeeper 标签页", zookeeperController);
                assertNotNull("工具窗口应动态加入 IPMI 批量操作标签页控制器", ipmiController);
                assertTrue("IPMI 批量操作控制器应来自模块加载器",
                        ipmiController.getClass().getClassLoader() != ShellIpmiP2FxmlTest.class.getClassLoader());
                // 与 telnet、zookeeper 共用同一套驱动可用性加载流程，顺序：网络扫描、端口扫描、telnet、zookeeper、IPMI 批量操作、缓存
                FXTabPane tabPane = (FXTabPane) getField(controller, "tabPane");
                assertEquals("工具窗口应有 6 个标签页", 6, tabPane.getTabs().size());
                assertEquals("第 3 个标签页应为 Telnet", "Telnet", tabPane.getTabs().get(2).getText());
                assertEquals("第 4 个标签页应为 Zookeeper", "Zookeeper", tabPane.getTabs().get(3).getText());
                assertEquals("IPMI 标签页应紧跟在 zookeeper 之后、缓存之前", "IPMI",
                        tabPane.getTabs().get(4).getText());
                assertEquals("最后一个标签页应为缓存", "缓存", tabPane.getTabs().get(5).getText());
                // 模拟工具窗口关闭：控制器归还租约
                ((StageController) ipmiController).onWindowHidden(null);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("装载工具窗口超时", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("装载工具窗口失败: " + error.get(), error.get());
        }
        assertEquals("工具窗口关闭后应归还 IPMI 模块租约", 0,
                ShellProtocolModules.pool().activeCount(ShellProtocolModules.IPMI));
    }

    /**
     * 连接多选下拉控件与复选弹窗：选中回填文本与弹窗控件绑定
     *
     * @throws Exception 异常
     */
    @Test
    public void connectMultiSelectFieldAndPopupLoad() throws Exception {
        FXMLResult popupResult = load("/popups/connect/shellConnectMultiSelectPopup.fxml");
        Object popupController = popupResult.getController();
        assertNotNull("复选弹窗应有控制器", popupController);
        assertField(popupController, "selectAllCheck", FXCheckBox.class);
        assertField(popupController, "listView", FXListView.class);
        String popupFxml = readResource("/popups/connect/shellConnectMultiSelectPopup.fxml");
        assertTrue("复选弹窗应包含提交动作", popupFxml.contains("#submit"));
        assertTrue("复选弹窗应包含关闭动作", popupFxml.contains("#close"));
        assertTrue("复选弹窗应包含全选复选框", popupFxml.contains("selectAllCheck"));
        assertTrue("全选行应与列表项统一行高与垂直居中",
                popupFxml.contains("flexWidth=\"100%\" realHeight=\"25\" alignment=\"CENTER_LEFT\""));
        assertTrue("全选行应与列表项统一左缩进（列表边框 1 + 单元格内边距 8）",
                popupFxml.contains("<Insets left=\"9\" right=\"5\"/>"));

        AtomicReference<List<ShellConnect>> selectedRef = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellConnectMultiSelectTextField field = new ShellConnectMultiSelectTextField();
                ShellConnect connect1 = new ShellConnect();
                connect1.setId("1");
                connect1.setName("BMC-A");
                connect1.setHost("192.168.1.10");
                ShellConnect connect2 = new ShellConnect();
                connect2.setId("2");
                connect2.setName("BMC-B");
                connect2.setHost("192.168.1.11");
                field.setItems(List.of(connect1, connect2));
                field.setSelectedItems(List.of(connect1, connect2));
                selectedRef.set(field.getSelectedItems());
                assertEquals("选中的连接应回填为名称列表", "BMC-A, BMC-B", field.getText());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("连接多选控件测试超时", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("连接多选控件测试失败: " + error.get(), error.get());
        }
        assertEquals("应选中 2 个连接", 2, selectedRef.get().size());
    }

    /**
     * 连接多选弹窗：初始勾选、全选联动、取消不提交、提交回传、重新打开按已选恢复、空列表全选未选中
     *
     * @throws Exception 异常
     */
    @Test
    public void multiSelectPopupSelectionFlow() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellConnect a = connect("1", "BMC-A", "192.168.1.10");
                ShellConnect b = connect("2", "BMC-B", "192.168.1.11");
                ShellConnect c = connect("3", "BMC-C", "192.168.1.12");

                PopupAdapter popup = PopupManager.parsePopup(ShellConnectMultiSelectPopupController.class);
                Object controller = popup.getController();
                assertTrue(controller instanceof ShellConnectMultiSelectPopupController);
                List<ShellConnect> submitted = new ArrayList<>();
                popup.setProp("items", List.of(a, b, c));
                popup.setProp("selectedItems", List.of(a));
                popup.setProp("onSubmit", (Consumer<List<ShellConnect>>) submitted::addAll);
                controller.getClass().getMethod("onWindowShowing", WindowEvent.class)
                        .invoke(controller, (Object) null);

                FXListView<?> listView = (FXListView<?>) getField(controller, "listView");
                FXCheckBox selectAll = (FXCheckBox) getField(controller, "selectAllCheck");
                assertEquals("弹窗应列出全部候选连接", 3, listView.getItems().size());
                assertTrue("初始应勾选已选连接", checkBox(listView, 0).isSelected());
                assertFalse(checkBox(listView, 1).isSelected());
                assertFalse(checkBox(listView, 2).isSelected());
                assertFalse("部分勾选时全选不应选中", selectAll.isSelected());

                // 全选联动
                selectAll.setSelected(true);
                assertTrue(checkBox(listView, 0).isSelected());
                assertTrue(checkBox(listView, 1).isSelected());
                assertTrue(checkBox(listView, 2).isSelected());
                selectAll.setSelected(false);
                assertFalse(checkBox(listView, 0).isSelected());
                assertFalse(checkBox(listView, 1).isSelected());
                assertFalse(checkBox(listView, 2).isSelected());

                // 取消（关闭弹窗）不提交：已选项不变，回调未触发
                checkBox(listView, 2).setSelected(true);
                invokePrivate(controller, "close");
                assertTrue("关闭弹窗不应提交选择", submitted.isEmpty());

                // 提交：按列表顺序回传当前勾选的连接
                checkBox(listView, 0).setSelected(true);
                invokePrivate(controller, "submit");
                assertEquals("提交应回传勾选的连接", List.of(a, c), submitted);
                assertFalse("仅部分勾选时全选不应选中", selectAll.isSelected());

                // 重新打开：按传入的已选连接恢复勾选（不继承上次未提交的勾选）
                PopupAdapter reopened = PopupManager.parsePopup(ShellConnectMultiSelectPopupController.class);
                Object reopenedController = reopened.getController();
                reopened.setProp("items", List.of(a, b, c));
                reopened.setProp("selectedItems", List.of(b));
                reopenedController.getClass().getMethod("onWindowShowing", WindowEvent.class)
                        .invoke(reopenedController, (Object) null);
                FXListView<?> reopenedList = (FXListView<?>) getField(reopenedController, "listView");
                assertFalse(checkBox(reopenedList, 0).isSelected());
                assertTrue("重新打开应保留已选连接", checkBox(reopenedList, 1).isSelected());
                assertFalse(checkBox(reopenedList, 2).isSelected());
                assertFalse("部分勾选时全选不应选中",
                        ((FXCheckBox) getField(reopenedController, "selectAllCheck")).isSelected());

                // 空列表：全选复选框不应选中
                PopupAdapter emptyPopup = PopupManager.parsePopup(ShellConnectMultiSelectPopupController.class);
                Object emptyController = emptyPopup.getController();
                emptyPopup.setProp("items", List.of());
                emptyPopup.setProp("selectedItems", List.of());
                emptyController.getClass().getMethod("onWindowShowing", WindowEvent.class)
                        .invoke(emptyController, (Object) null);
                assertFalse("空列表全选不应选中",
                        ((FXCheckBox) getField(emptyController, "selectAllCheck")).isSelected());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("连接多选弹窗交互测试超时", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("连接多选弹窗交互测试失败: " + error.get(), error.get());
        }
    }

    /**
     * 目标连接已选失效：连接被删除后重新加载目标时只保留仍存在的连接，并按最新对象对齐
     *
     * @throws Exception 异常
     */
    @Test
    public void batchSelectionDropsRemovedConnects() throws Exception {
        ShellConnect a = connect("1", "BMC-A", "192.168.1.10");
        ShellConnect aOld = connect("1", "BMC-A-old", "192.168.1.9");
        ShellConnect b = connect("2", "BMC-B", "192.168.1.11");
        ShellConnect removed = connect("3", "BMC-C", "192.168.1.12");

        Method retain = ShellIpmiBatchToolTabController.class
                .getDeclaredMethod("retainExistingSelected", List.class, List.class);
        retain.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<ShellConnect> retained = (List<ShellConnect>) retain.invoke(null,
                List.of(a, b), List.of(aOld, removed));
        assertEquals("仅保留仍存在的已选连接", 1, retained.size());
        assertSame("应按 ID 对齐为最新连接对象", a, retained.get(0));

        @SuppressWarnings("unchecked")
        List<ShellConnect> none = (List<ShellConnect>) retain.invoke(null, List.of(a, b), List.of(removed));
        assertTrue("已选连接全部被删除后应清空", none.isEmpty());

        @SuppressWarnings("unchecked")
        List<ShellConnect> emptyAvailable = (List<ShellConnect>) retain.invoke(null, List.of(), List.of(a));
        assertTrue("无可用连接时应清空已选", emptyAvailable.isEmpty());

        @SuppressWarnings("unchecked")
        List<ShellConnect> nullSelected = (List<ShellConnect>) retain.invoke(null, List.of(a), null);
        assertTrue("原已选为空应返回空", nullSelected.isEmpty());

        @SuppressWarnings("unchecked")
        List<ShellConnect> nullIdSelected = (List<ShellConnect>) retain.invoke(null,
                List.of(a), List.of(connect(null, "no-id", "1.1.1.1")));
        assertTrue("无 ID 的旧选中项不应匹配", nullIdSelected.isEmpty());
    }

    /**
     * BMC 操作失败提示：completion code 失败转为可读文案（0xCC 附加看门狗动作提示），其它异常仍走异常弹窗
     *
     * @throws Exception 异常
     */
    @Test
    public void bmcFailureMessageFormatsCompletionCode() throws Exception {
        Method format = ShellIpmiDeviceTabController.class
                .getDeclaredMethod("ipmiFailureMessage", Throwable.class);
        format.setAccessible(true);

        Object watchdogHint = format.invoke(null,
                new IllegalStateException("Set Watchdog Timer failed, completion code 0xCC"));
        assertNotNull("completion code 失败应转为友好提示", watchdogHint);
        String text = watchdogHint.toString();
        assertTrue("提示应保留失败详情", text.contains("Set Watchdog Timer failed, completion code 0xCC"));
        assertTrue("0xCC 应附加无效字段/看门狗动作说明", text.contains("\n"));

        Object otherHint = format.invoke(null,
                new IllegalStateException("Get Device ID failed, completion code 0xC1"));
        assertNotNull(otherHint);
        assertFalse("非 0xCC 的 completion code 不应附加 0xCC 提示", otherHint.toString().contains("0xCC"));

        assertNull("非 completion code 异常应继续走异常弹窗",
                format.invoke(null, new IllegalArgumentException("bad argument")));
        assertNull("空异常不应转友好提示", format.invoke(null, new Object[]{null}));
    }

    /**
     * 局域网发现窗口：目标/端口/超时输入、扫描/使用按钮、状态标签与设备表格绑定
     *
     * @throws Exception 异常
     */
    @Test
    public void discoveryWindowLoadsWithControls() throws Exception {
        FXMLResult result = load("/fxml/connect/ipmi/shellIpmiDiscovery.fxml");
        Object controller = result.getController();
        assertTrue("controller should be ShellIpmiDiscoveryController",
                controller instanceof ShellIpmiDiscoveryController);
        assertField(controller, "targetField", ClearableTextField.class);
        Object port = assertField(controller, "portField", NumberTextField.class);
        assertEquals("默认发现端口应为 623", 623L, ((Number) ((NumberTextField) port).getValue()).longValue());
        Object timeout = assertField(controller, "timeoutField", NumberTextField.class);
        assertEquals("默认发现超时应为 800ms", 800L,
                ((Number) ((NumberTextField) timeout).getValue()).longValue());
        assertField(controller, "scanButton", FXButton.class);
        assertField(controller, "statusLabel", FXLabel.class);
        assertField(controller, "deviceTable", FXTableView.class);
        assertNotNull("发现窗口应有 scan 动作",
                controller.getClass().getDeclaredMethod("scan", MouseEvent.class));
        assertNotNull("发现窗口应有 useSelected 动作",
                controller.getClass().getDeclaredMethod("useSelected", MouseEvent.class));
        String fxml = readResource("/fxml/connect/ipmi/shellIpmiDiscovery.fxml");
        assertTrue("发现窗口应包含扫描动作绑定", fxml.contains("#scan"));
        assertTrue("发现窗口应包含使用设备动作绑定", fxml.contains("#useSelected"));
        assertTrue("发现窗口应引用扫描目标资源", fxml.contains("%shell.ipmi.discoverTarget"));
        assertTrue("发现窗口应包含版本列", fxml.contains("valueName=\"versionText\""));
        assertTrue("发现窗口应包含认证列", fxml.contains("valueName=\"authText\""));
    }

    /**
     * 读取类路径文本资源
     */
    private static String readResource(String path) throws IOException {
        try (InputStream input = ShellIpmiP2FxmlTest.class.getResourceAsStream(path)) {
            assertNotNull("应存在资源 " + path, input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 读取控制器字段值
     */
    private static Object getField(Object controller, String name) throws Exception {
        Field field = controller.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(controller);
    }

    /**
     * 校验控制器字段存在且类型匹配
     */
    private static Object assertField(Object controller, String name, Class<?> type) throws Exception {
        Field field = controller.getClass().getDeclaredField(name);
        field.setAccessible(true);
        Object value = field.get(controller);
        assertNotNull("控制器字段 " + name + " 不应为 null", value);
        assertTrue("控制器字段 " + name + " 类型应为 " + type.getSimpleName()
                + "，实际 " + value.getClass().getName(), type.isInstance(value));
        return value;
    }

    /**
     * 构造连接对象
     */
    private static ShellConnect connect(String id, String name, String host) {
        ShellConnect connect = new ShellConnect();
        connect.setId(id);
        connect.setName(name);
        connect.setHost(host);
        return connect;
    }

    /**
     * 取列表项复选框
     */
    private static FXCheckBox checkBox(FXListView<?> listView, int index) {
        return (FXCheckBox) listView.getItems().get(index);
    }

    /**
     * 调用控制器无参私有方法
     */
    private static Object invokePrivate(Object controller, String method) throws Exception {
        Method m = controller.getClass().getDeclaredMethod(method);
        m.setAccessible(true);
        return m.invoke(controller);
    }

    /**
     * 在 FX 线程加载 FXML
     */
    private static FXMLResult load(String url) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<FXMLResult> resultRef = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                resultRef.set(FXMLLoaderExt.loadFromUrl(url));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("加载超时: " + url, done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("加载失败: " + url + ", " + error.get(), error.get());
        }
        FXMLResult result = resultRef.get();
        assertNotNull(result);
        return result;
    }
}
