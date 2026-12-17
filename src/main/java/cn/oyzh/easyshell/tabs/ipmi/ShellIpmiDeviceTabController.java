package cn.oyzh.easyshell.tabs.ipmi;

import cn.oyzh.common.util.ResourceUtil;
import cn.oyzh.easyshell.ipmi.IpmiFruRow;
import cn.oyzh.easyshell.ipmi.IpmiSelRow;
import cn.oyzh.easyshell.ipmi.IpmiSensorRow;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.ipmi.ShellIpmiFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.gui.tabs.SubTabController;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.TableRow;
import javafx.scene.input.MouseEvent;
import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Fru;
import org.metricshub.ipmi.client.RawResponse;
import org.metricshub.ipmi.client.SelEntry;
import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.core.coding.commands.chassis.PowerCommand;

import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * IPMI 设备子标签页控制器：设备信息概览、机箱状态与电源控制、传感器/FRU/事件日志表格及原始命令。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiDeviceTabController extends SubTabController {

    /**
     * 徽标样式类
     */
    private static final List<String> BADGE_STYLES = List.of(
            "ipmi-badge-on", "ipmi-badge-off", "ipmi-badge-ok",
            "ipmi-badge-error", "ipmi-badge-warn", "ipmi-badge-muted");

    /**
     * 标签页根节点
     */
    @FXML
    private FixedTab root;

    /**
     * 连接状态徽标
     */
    @FXML
    private FXLabel connectionBadge;

    /**
     * 设备 ID
     */
    @FXML
    private FXLabel deviceIdValue;

    /**
     * 固件版本
     */
    @FXML
    private FXLabel firmwareValue;

    /**
     * 附加固件版本
     */
    @FXML
    private FXLabel auxFirmwareValue;

    /**
     * IPMI 版本
     */
    @FXML
    private FXLabel ipmiVersionValue;

    /**
     * 厂商 ID
     */
    @FXML
    private FXLabel manufacturerValue;

    /**
     * 产品 ID
     */
    @FXML
    private FXLabel productValue;

    /**
     * 电源状态徽标
     */
    @FXML
    private FXLabel powerStateBadge;

    /**
     * 故障状态徽标
     */
    @FXML
    private FXLabel faultsBadge;

    /**
     * 识别灯状态
     */
    @FXML
    private FXLabel identifyStateValue;

    /**
     * 电源恢复策略
     */
    @FXML
    private FXLabel restorePolicyValue;

    /**
     * 上次电源事件
     */
    @FXML
    private FXLabel lastPowerEventValue;

    /**
     * 故障明细
     */
    @FXML
    private FXLabel faultsValue;

    /**
     * 电源控制按钮
     */
    @FXML
    private FXButton powerOnButton;
    @FXML
    private FXButton powerOffButton;
    @FXML
    private FXButton powerCycleButton;
    @FXML
    private FXButton hardResetButton;

    /**
     * 刷新按钮
     */
    @FXML
    private FXButton refreshButton;

    /**
     * 传感器表格
     */
    @FXML
    private FXTableView<IpmiSensorRow> sensorTable;

    /**
     * FRU 表格
     */
    @FXML
    private FXTableView<IpmiFruRow> fruTable;

    /**
     * 事件日志表格
     */
    @FXML
    private FXTableView<IpmiSelRow> selTable;

    /**
     * 原始命令输入框
     */
    @FXML
    private ClearableTextField rawField;

    /**
     * 原始命令执行按钮
     */
    @FXML
    private FXButton executeRawButton;

    /**
     * 原始命令结果
     */
    @FXML
    private FXTextArea rawResult;

    /**
     * IPMI客户端
     */
    private volatile ShellIpmiClient client;

    /**
     * 是否已订阅子标签页选中事件
     */
    private boolean selectionSubscribed;

    /**
     * 是否正在刷新
     */
    private final AtomicBoolean refreshing = new AtomicBoolean(false);

    /**
     * 获取IPMI客户端
     *
     * @return IPMI客户端
     */
    public ShellIpmiClient getClient() {
        return this.client;
    }

    /**
     * 初始化设备子标签页（须在 JavaFX 线程调用）
     *
     * @param client IPMI客户端
     */
    public void init(ShellIpmiClient client) {
        this.client = client;
        this.applyStyle();
        this.updateConnectionBadge();
        if (!this.selectionSubscribed && this.root != null) {
            this.selectionSubscribed = true;
            this.root.selectedProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue) {
                    this.requestRefresh();
                }
            });
        }
        if (this.root != null && this.root.isSelected()) {
            this.requestRefresh();
        }
    }

    /**
     * 替换客户端（终端重连后同步）
     *
     * @param client 新客户端
     */
    public void replaceClient(ShellIpmiClient client) {
        this.client = client;
        FXUtil.runWait(() -> {
            this.updateConnectionBadge();
            if (this.root != null && this.root.isSelected()) {
                this.requestRefresh();
            }
        });
    }

    /**
     * 加载样式
     */
    private void applyStyle() {
        if (this.root == null) {
            return;
        }
        Node content = this.root.getContent();
        if (!(content instanceof Parent parent)) {
            return;
        }
        URL css = ResourceUtil.getResource("/css/ipmi/ipmi.css");
        if (css != null && !parent.getStylesheets().contains(css.toExternalForm())) {
            parent.getStylesheets().add(css.toExternalForm());
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (this.sensorTable != null) {
            this.sensorTable.setRowFactory(tv -> new TableRow<>() {
                @Override
                protected void updateItem(IpmiSensorRow item, boolean empty) {
                    super.updateItem(item, empty);
                    this.getStyleClass().removeAll("ipmi-row-warning", "ipmi-row-critical", "ipmi-row-muted");
                    if (!empty && item != null) {
                        String status = item.getStatus();
                        if ("CRITICAL".equals(status) || "NON_RECOVERABLE".equals(status)) {
                            this.getStyleClass().add("ipmi-row-critical");
                        } else if ("NON_CRITICAL".equals(status)) {
                            this.getStyleClass().add("ipmi-row-warning");
                        } else if ("UNAVAILABLE".equals(status)) {
                            this.getStyleClass().add("ipmi-row-muted");
                        }
                    }
                }
            });
        }
    }

    /**
     * 更新连接状态徽标
     */
    private void updateConnectionBadge() {
        ShellIpmiClient current = this.client;
        boolean connected = current != null && current.isConnected();
        this.setBadge(this.connectionBadge,
                connected ? I18nHelper.connected() : I18nResourceBundle.i18nString("base.disconnected"),
                connected ? "ipmi-badge-ok" : "ipmi-badge-off");
    }

    /**
     * 刷新设备信息
     *
     * @param event 事件
     */
    @FXML
    private void refresh(MouseEvent event) {
        this.requestRefresh();
    }

    /**
     * 请求异步刷新
     */
    private void requestRefresh() {
        if (this.client == null || !this.refreshing.compareAndSet(false, true)) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                this.refreshData();
            } catch (Throwable ex) {
                MessageBox.exception(ex, this.getWindow());
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 采集设备数据并更新界面
     */
    private void refreshData() {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        DeviceId device = null;
        ChassisStatus chassis = null;
        List<Sensor> sensors = Collections.emptyList();
        List<Fru> frus = Collections.emptyList();
        List<SelEntry> sel = Collections.emptyList();
        List<String> errors = new ArrayList<>();
        try {
            device = current.deviceId();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        try {
            chassis = current.chassisStatus();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        try {
            sensors = current.sensors();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        try {
            frus = current.frus();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        try {
            sel = current.sel();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        DeviceId finalDevice = device;
        ChassisStatus finalChassis = chassis;
        List<Sensor> finalSensors = sensors;
        List<Fru> finalFrus = frus;
        List<SelEntry> finalSel = sel;
        FXUtil.runWait(() -> {
            // 刷新期间终端重连替换了客户端时，丢弃旧客户端的采集结果，避免覆盖新状态
            if (this.client == null || this.client != current) {
                return;
            }
            this.renderDevice(finalDevice);
            this.renderChassis(finalChassis);
            this.sensorTable.setItem(IpmiSensorRow.from(finalSensors));
            this.fruTable.setItem(IpmiFruRow.from(finalFrus));
            this.selTable.setItem(IpmiSelRow.from(finalSel));
            this.updateConnectionBadge();
        });
        if (!errors.isEmpty()) {
            // 客户端未连接等场景下多个区块会给出同一条错误，去重后再提示
            String text = String.join("\n", new java.util.LinkedHashSet<>(errors));
            // 取代说明：原直接拼接全部错误，客户端未连接时会连续显示 5 条相同提示。
            // String text = String.join("\n", errors);
            FXUtil.runWait(() -> MessageBox.warn(text, this.getWindow()));
        }
    }

    /**
     * 渲染设备信息
     *
     * @param device 设备信息
     */
    private void renderDevice(DeviceId device) {
        if (device == null) {
            this.deviceIdValue.setText("-");
            this.firmwareValue.setText("-");
            this.auxFirmwareValue.setText("-");
            this.ipmiVersionValue.setText("-");
            this.manufacturerValue.setText("-");
            this.productValue.setText("-");
            return;
        }
        this.deviceIdValue.setText(String.format("0x%02X", device.id()));
        this.firmwareValue.setText(value(device.firmwareRevision()));
        this.auxFirmwareValue.setText(hexBytes(device.auxiliaryFirmwareRevision()));
        this.ipmiVersionValue.setText(value(device.ipmiVersion()));
        this.manufacturerValue.setText(String.format("0x%04X", device.manufacturerId()));
        this.productValue.setText(String.format("0x%04X", device.productId()));
    }

    /**
     * 渲染机箱状态
     *
     * @param chassis 机箱状态
     */
    private void renderChassis(ChassisStatus chassis) {
        if (chassis == null) {
            this.setBadge(this.powerStateBadge, "-", null);
            this.setBadge(this.faultsBadge, "-", null);
            this.restorePolicyValue.setText("-");
            this.lastPowerEventValue.setText("-");
            this.faultsValue.setText("-");
            this.identifyStateValue.setText("-");
            this.powerOnButton.setDisable(false);
            this.powerOffButton.setDisable(false);
            this.powerCycleButton.setDisable(false);
            this.hardResetButton.setDisable(false);
            return;
        }
        boolean powerOn = chassis.powerOn();
        this.setBadge(this.powerStateBadge,
                powerOn ? ShellI18nHelper.ipmiPoweredOn() : ShellI18nHelper.ipmiPoweredOff(),
                powerOn ? "ipmi-badge-on" : "ipmi-badge-off");
        this.powerOnButton.setDisable(powerOn);
        this.powerOffButton.setDisable(!powerOn);
        this.powerCycleButton.setDisable(!powerOn);
        this.hardResetButton.setDisable(!powerOn);
        this.restorePolicyValue.setText(chassis.powerRestorePolicy() == null
                ? "-" : chassis.powerRestorePolicy().name());
        this.identifyStateValue.setText(chassis.identifyState().map(state -> state.name()).orElse("-"));
        if (chassis.lastPowerEvents() == null || chassis.lastPowerEvents().isEmpty()) {
            this.lastPowerEventValue.setText("-");
        } else {
            List<String> events = new ArrayList<>();
            chassis.lastPowerEvents().forEach(event -> events.add(event.name()));
            this.lastPowerEventValue.setText(String.join(", ", events));
        }
        List<String> faults = new ArrayList<>();
        if (chassis.powerFault()) {
            faults.add("Power Fault");
        }
        if (chassis.powerOverload()) {
            faults.add("Power Overload");
        }
        if (chassis.interlock()) {
            faults.add("Interlock");
        }
        if (chassis.powerControlFault()) {
            faults.add("Power Control Fault");
        }
        if (chassis.coolingFault()) {
            faults.add("Cooling Fault");
        }
        if (chassis.driveFault()) {
            faults.add("Drive Fault");
        }
        if (chassis.intrusion()) {
            faults.add("Intrusion");
        }
        if (chassis.frontPanelLockout()) {
            faults.add("Panel Lockout");
        }
        if (faults.isEmpty()) {
            this.setBadge(this.faultsBadge, ShellI18nHelper.ipmiNoFault(), "ipmi-badge-ok");
            this.faultsValue.setText(ShellI18nHelper.ipmiNoFault());
        } else {
            this.setBadge(this.faultsBadge, ShellI18nHelper.ipmiAbnormal(), "ipmi-badge-error");
            this.faultsValue.setText(String.join(", ", faults));
        }
    }

    /**
     * 设置徽标
     *
     * @param badge      徽标标签
     * @param text       文本
     * @param styleClass 样式类
     */
    private void setBadge(FXLabel badge, String text, String styleClass) {
        if (badge == null) {
            return;
        }
        badge.setText(text);
        badge.getStyleClass().removeAll(BADGE_STYLES);
        if (styleClass != null) {
            badge.getStyleClass().add(styleClass);
        }
    }

    /**
     * 开机
     *
     * @param event 事件
     */
    @FXML
    private void powerOn(MouseEvent event) {
        this.executePower(PowerCommand.PowerUp, ShellI18nHelper.ipmiConfirmPowerOn());
    }

    /**
     * 关机
     *
     * @param event 事件
     */
    @FXML
    private void powerOff(MouseEvent event) {
        this.executePower(PowerCommand.PowerDown, ShellI18nHelper.ipmiConfirmPowerOff());
    }

    /**
     * 重启（电源循环）
     *
     * @param event 事件
     */
    @FXML
    private void powerCycle(MouseEvent event) {
        this.executePower(PowerCommand.PowerCycle, ShellI18nHelper.ipmiConfirmPowerCycle());
    }

    /**
     * 强制重启
     *
     * @param event 事件
     */
    @FXML
    private void hardReset(MouseEvent event) {
        this.executePower(PowerCommand.HardReset, ShellI18nHelper.ipmiConfirmHardReset());
    }

    /**
     * 执行电源控制
     *
     * @param command     电源指令
     * @param confirmText 确认文本
     */
    private void executePower(PowerCommand command, String confirmText) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        if (!MessageBox.confirm(confirmText, this.getWindow())) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                current.chassisControl(command);
                if (command == PowerCommand.PowerCycle) {
                    this.awaitPowerCycle(current);
                }
                this.refreshData();
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (Throwable ex) {
                MessageBox.exception(ex, this.getWindow());
                try {
                    this.refreshData();
                } catch (Throwable ignore) {
                }
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 等待电源循环完成：部分 BMC（含 ipmi_sim）的 PowerCycle 会先下电、延迟约 1 秒再上电，
     * 命令返回后立即刷新会误显示为关机，因此先等待重新上电（最多 5 秒）再刷新界面。
     *
     * @param current 客户端
     */
    private void awaitPowerCycle(ShellIpmiClient current) {
        long begin = System.currentTimeMillis();
        boolean seenOff = false;
        while (System.currentTimeMillis() - begin < 5000) {
            try {
                boolean powerOn = current.chassisStatus().powerOn();
                if (!powerOn) {
                    seenOff = true;
                } else if (seenOff || System.currentTimeMillis() - begin >= 1200) {
                    return;
                }
            } catch (Throwable ignore) {
            }
            try {
                Thread.sleep(150);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /**
     * 开启识别灯
     *
     * @param event 事件
     */
    @FXML
    private void identifyOn(MouseEvent event) {
        this.executeIdentify(255);
    }

    /**
     * 关闭识别灯
     *
     * @param event 事件
     */
    @FXML
    private void identifyOff(MouseEvent event) {
        this.executeIdentify(0);
    }

    /**
     * 执行识别灯控制
     *
     * @param seconds 秒数，0 为关闭
     */
    private void executeIdentify(int seconds) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                current.chassisIdentify(seconds);
                this.refreshData();
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (Throwable ex) {
                MessageBox.exception(ex, this.getWindow());
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 执行原始命令
     *
     * @param event 事件
     */
    @FXML
    private void executeRaw(MouseEvent event) {
        String text = this.rawField.getTextTrim();
        if (text == null || text.isBlank()) {
            return;
        }
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        final int netFn;
        final int command;
        final int[] data;
        try {
            String[] parts = text.trim().split("[\\s,]+");
            if (parts.length < 2) {
                throw new IllegalArgumentException(text);
            }
            netFn = parseHex(parts[0]);
            command = parseHex(parts[1]);
            data = new int[parts.length - 2];
            for (int i = 2; i < parts.length; i++) {
                data[i - 2] = parseHex(parts[i]);
            }
        } catch (Exception ex) {
            MessageBox.warn(ShellI18nHelper.ipmiRawInvalid(text), this.getWindow());
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                RawResponse response = current.raw(netFn, command, data);
                String formatted = ShellIpmiFormatter.formatRaw(response);
                FXUtil.runWait(() -> this.rawResult.setText(formatted));
            } catch (Throwable ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 解析十六进制字节
     *
     * @param value 文本
     * @return 字节
     */
    private static int parseHex(String value) {
        String hex = value.trim();
        if (hex.startsWith("0x") || hex.startsWith("0X")) {
            hex = hex.substring(2);
        }
        int parsed = Integer.parseInt(hex, 16);
        if (parsed < 0 || parsed > 0xFF) {
            throw new IllegalArgumentException(value);
        }
        return parsed;
    }

    /**
     * 格式化字节数组
     *
     * @param bytes 字节数组
     * @return 十六进制文本
     */
    private static String hexBytes(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    /**
     * 空值兜底
     *
     * @param text 文本
     * @return 文本
     */
    private static String value(String text) {
        return text == null || text.isBlank() ? "-" : text;
    }

    /**
     * 异常文本
     *
     * @param ex 异常
     * @return 文本
     */
    private static String message(Throwable ex) {
        String msg = ex.getMessage();
        return msg == null || msg.isBlank() ? ex.getClass().getSimpleName() : msg;
    }
}
