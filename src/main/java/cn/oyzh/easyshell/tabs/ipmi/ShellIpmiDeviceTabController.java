package cn.oyzh.easyshell.tabs.ipmi;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.ResourceUtil;
// 暂隐藏（2026-12-18）：批量操作入口与 UI 形态待重新设计，先注释 import，确定形态后恢复。
// 取代说明：openBatch 已整段注释，不再引用 ShellIpmiBatchController。
// import cn.oyzh.easyshell.controller.connect.ipmi.ShellIpmiBatchController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.ipmi.IpmiBootDevice;
import cn.oyzh.easyshell.ipmi.IpmiBootSetting;
import cn.oyzh.easyshell.ipmi.IpmiDcmiCapabilities;
import cn.oyzh.easyshell.ipmi.IpmiDcmiPowerReading;
import cn.oyzh.easyshell.ipmi.IpmiDcmiTemperature;
import cn.oyzh.easyshell.ipmi.IpmiFruRow;
import cn.oyzh.easyshell.ipmi.IpmiLanConfig;
import cn.oyzh.easyshell.ipmi.IpmiPohInfo;
import cn.oyzh.easyshell.ipmi.IpmiSelRow;
import cn.oyzh.easyshell.ipmi.IpmiSelfTestResult;
import cn.oyzh.easyshell.ipmi.IpmiSensorRow;
import cn.oyzh.easyshell.ipmi.IpmiSensorTrend;
import cn.oyzh.easyshell.ipmi.IpmiUserAccount;
import cn.oyzh.easyshell.ipmi.IpmiUserRow;
import cn.oyzh.easyshell.ipmi.IpmiWatchdog;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.ipmi.ShellIpmiFormatter;
import cn.oyzh.easyshell.store.ipmi.ShellIpmiRawHistoryStore;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.gui.tabs.SubTabController;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.chart.FXLineChart;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.TableRow;
import javafx.scene.chart.XYChart;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;
import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Fru;
import org.metricshub.ipmi.client.RawResponse;
import org.metricshub.ipmi.client.SelEntry;
import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.core.coding.commands.chassis.PowerCommand;
import org.metricshub.ipmi.core.coding.commands.fru.record.BoardInfo;
import org.metricshub.ipmi.core.coding.commands.fru.record.ChassisInfo;
import org.metricshub.ipmi.core.coding.commands.fru.record.ProductInfo;

import java.io.File;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * IPMI 服务器子标签页控制器：设备信息概览、机箱状态与电源控制、传感器/FRU/事件日志、
 * 启动与维护、原始命令以及巡检报告导出。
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
     * 原始命令模板对应命令
     */
    private static final String[] RAW_TEMPLATE_COMMANDS = {"06 01", "00 01", "0A 40", "0A 48"};

    // 取代说明：原始命令历史改为本地持久化存储（ShellIpmiRawHistoryStore），上限与驱逐逻辑由存储层统一维护，原内存上限 10 废止
    // /**
    //  * 原始命令历史上限
    //  */
    // private static final int MAX_RAW_HISTORY = 10;

    /**
     * 启动设备下拉顺序（与 {@link #BOOT_DEVICES} 一致）
     */
    private static final IpmiBootDevice[] BOOT_DEVICES = {
            IpmiBootDevice.NONE, IpmiBootDevice.HDD, IpmiBootDevice.PXE, IpmiBootDevice.CDROM, IpmiBootDevice.BIOS
    };

    /**
     * 看门狗用途代码顺序（与下拉框一致）
     */
    private static final int[] WATCHDOG_USES = {
            IpmiWatchdog.USE_BIOS_FRB2, IpmiWatchdog.USE_BIOS_POST, IpmiWatchdog.USE_OS_LOAD,
            IpmiWatchdog.USE_SMS_OS, IpmiWatchdog.USE_OEM
    };

    /**
     * 看门狗超时动作代码顺序（与下拉框一致）
     */
    private static final int[] WATCHDOG_ACTIONS = {
            IpmiWatchdog.ACTION_NONE, IpmiWatchdog.ACTION_HARD_RESET,
            IpmiWatchdog.ACTION_POWER_DOWN, IpmiWatchdog.ACTION_POWER_CYCLE
    };

    /**
     * 时间格式
     */
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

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
     * 开机时长
     */
    @FXML
    private FXLabel pohValue;

    /**
     * 上次重启原因
     */
    @FXML
    private FXLabel restartCauseValue;

    /**
     * BMC 时间
     */
    @FXML
    private FXLabel bmcTimeValue;

    /**
     * 电源控制按钮
     */
    @FXML
    private FXButton powerOnButton;
    @FXML
    private FXButton powerOffButton;
    @FXML
    private FXButton softShutdownButton;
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
     * 导出报告按钮
     */
    @FXML
    private FXButton reportButton;

    /**
     * 传感器搜索框
     */
    @FXML
    private ClearableTextField sensorSearchField;

    /**
     * 传感器筛选（全部/仅异常）
     */
    @FXML
    private FXComboBox<String> sensorFilterCombo;

    /**
     * 传感器摘要
     */
    @FXML
    private FXLabel sensorSummary;

    /**
     * 自动刷新周期
     */
    @FXML
    private FXComboBox<String> autoRefreshCombo;

    /**
     * 传感器表格
     */
    @FXML
    private FXTableView<IpmiSensorRow> sensorTable;

    /**
     * FRU 摘要
     */
    @FXML
    private FXLabel fruSummary;

    /**
     * FRU 表格
     */
    @FXML
    private FXTableView<IpmiFruRow> fruTable;

    /**
     * 事件日志搜索框
     */
    @FXML
    private ClearableTextField selSearchField;

    /**
     * 事件方向筛选
     */
    @FXML
    private FXComboBox<String> selDirectionCombo;

    /**
     * 事件日志摘要
     */
    @FXML
    private FXLabel selSummary;

    /**
     * 事件日志表格
     */
    @FXML
    private FXTableView<IpmiSelRow> selTable;

    /**
     * 清空日志按钮
     */
    @FXML
    private FXButton clearSelButton;

    /**
     * 当前启动设备
     */
    @FXML
    private FXLabel bootCurrentValue;

    /**
     * 启动设备下拉
     */
    @FXML
    private FXComboBox<String> bootDeviceCombo;

    /**
     * 启动选项生效方式下拉
     */
    @FXML
    private FXComboBox<String> bootOptionCombo;

    /**
     * 应用启动设备按钮
     */
    @FXML
    private FXButton bootApplyButton;

    /**
     * SEL 时间
     */
    @FXML
    private FXLabel selTimeValue;

    /**
     * 本机时间
     */
    @FXML
    private FXLabel localTimeValue;

    /**
     * 同步 BMC 时间按钮
     */
    @FXML
    private FXButton syncTimeButton;

    /**
     * 执行 BMC 自检按钮
     */
    @FXML
    private FXButton selfTestButton;

    /**
     * BMC 自检结果
     */
    @FXML
    private FXLabel selfTestValue;

    /**
     * BMC 冷复位按钮
     */
    @FXML
    private FXButton coldResetButton;

    /**
     * BMC 热复位按钮
     */
    @FXML
    private FXButton warmResetButton;

    /**
     * 看门狗状态
     */
    @FXML
    private FXLabel watchdogStatusValue;

    /**
     * 看门狗用途下拉框
     */
    @FXML
    private FXComboBox<String> watchdogUseCombo;

    /**
     * 看门狗超时动作下拉框
     */
    @FXML
    private FXComboBox<String> watchdogActionCombo;

    /**
     * 看门狗超时时间（秒）
     */
    @FXML
    private NumberTextField watchdogTimeoutField;

    /**
     * 应用看门狗设置按钮
     */
    @FXML
    private FXButton watchdogApplyButton;

    /**
     * 停止看门狗按钮
     */
    @FXML
    private FXButton watchdogStopButton;

    /**
     * 重置看门狗倒计时按钮
     */
    @FXML
    private FXButton watchdogResetButton;

    /**
     * 趋势传感器下拉框
     */
    @FXML
    private FXComboBox<String> trendSensorCombo;

    /**
     * 趋势摘要标签
     */
    @FXML
    private FXLabel trendSummaryLabel;

    /**
     * 传感器趋势折线图
     */
    @FXML
    private FXLineChart<String, Number> trendChart;

    /**
     * 原始命令输入框
     */
    @FXML
    private ClearableTextField rawField;

    /*
     * 批量操作按钮
     * 暂隐藏（2026-12-18）：批量操作入口与 UI 形态待重新设计，先注释原入口字段，确定形态后恢复。
     * 取代说明：FXML 中的 batchButton 已整段注释，控制器不再注入该字段；openBatch 入口同步注释。
     */
    // @FXML
    // private FXButton batchButton;

    /**
     * 网络与用户子页
     */
    @FXML
    private FXTab networkUsersTab;

    /**
     * 网络摘要
     */
    @FXML
    private FXLabel networkSummary;

    /**
     * 通道介质/协议
     */
    @FXML
    private FXLabel networkChannelValue;

    /**
     * MAC 地址
     */
    @FXML
    private FXLabel networkMacValue;

    /**
     * IP 地址
     */
    @FXML
    private FXLabel networkIpValue;

    /**
     * 子网掩码
     */
    @FXML
    private FXLabel networkMaskValue;

    /**
     * 默认网关
     */
    @FXML
    private FXLabel networkGatewayValue;

    /**
     * VLAN
     */
    @FXML
    private FXLabel networkVlanValue;

    /**
     * 用户摘要
     */
    @FXML
    private FXLabel userSummary;

    /**
     * 用户表格
     */
    @FXML
    private FXTableView<IpmiUserRow> userTable;

    /**
     * DCMI 版本
     */
    @FXML
    private FXLabel dcmiVersionValue;

    /**
     * DCMI 支持能力
     */
    @FXML
    private FXLabel dcmiCapabilityValue;

    /**
     * DCMI 温度读数
     */
    @FXML
    private FXLabel dcmiTempValue;

    /**
     * DCMI 当前功耗
     */
    @FXML
    private FXLabel dcmiCurrentValue;

    /**
     * DCMI 平均功耗
     */
    @FXML
    private FXLabel dcmiAvgValue;

    /**
     * DCMI 最小功耗
     */
    @FXML
    private FXLabel dcmiMinValue;

    /**
     * DCMI 最大功耗
     */
    @FXML
    private FXLabel dcmiMaxValue;

    /**
     * DCMI 功耗趋势摘要
     */
    @FXML
    private FXLabel dcmiTrendSummary;

    /**
     * DCMI 功耗趋势图
     */
    @FXML
    private FXLineChart<String, Number> dcmiPowerChart;

    /**
     * DCMI 功耗趋势采样键（与传感器编号空间隔离）
     */
    private static final int POWER_TREND_KEY = -1;

    /**
     * 网络与用户列表数据
     */
    private final List<IpmiUserRow> userRows = new ArrayList<>();

    /**
     * DCMI 功耗趋势采样
     */
    private final IpmiSensorTrend powerTrend = new IpmiSensorTrend();

    /**
     * DCMI 功耗时间格式
     */
    private final SimpleDateFormat powerTimeFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);

    /**
     * 网络与用户是否已加载
     */
    private boolean networkLoaded;

    /**
     * 原始命令模板下拉
     */
    @FXML
    private FXComboBox<String> rawTemplateCombo;

    /**
     * 原始命令历史下拉
     */
    @FXML
    private FXComboBox<String> rawHistoryCombo;

    /**
     * 原始命令执行按钮
     */
    @FXML
    private FXButton executeRawButton;

    /**
     * 原始命令复制结果按钮
     */
    @FXML
    private FXButton copyRawButton;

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
     * 是否已订阅顶层标签页选中事件
     */
    private boolean hostTabSubscribed;

    /**
     * 是否正在刷新
     */
    private final AtomicBoolean refreshing = new AtomicBoolean(false);

    /**
     * 传感器原始行
     */
    private final List<IpmiSensorRow> sensorRows = new ArrayList<>();

    /**
     * FRU 原始行
     */
    private final List<IpmiFruRow> fruRows = new ArrayList<>();

    /**
     * 事件日志原始行
     */
    private final List<IpmiSelRow> selRows = new ArrayList<>();

    /**
     * 原始命令历史（最新在前）
     */
    private final Deque<String> rawHistory = new ArrayDeque<>();

    /**
     * 自动刷新定时器
     */
    private Timeline autoRefreshTimeline;

    /**
     * 自动刷新失败是否已记录告警
     */
    private volatile boolean autoRefreshErrorShown;

    /**
     * 最近一次设备信息
     */
    private DeviceId lastDevice;

    /**
     * 最近一次机箱状态
     */
    private ChassisStatus lastChassis;

    /**
     * 最近一次开机时长
     */
    private IpmiPohInfo lastPoh;

    /**
     * 最近一次重启原因
     */
    private String lastRestartCause;

    /**
     * 最近一次 SEL 时间
     */
    private Instant lastSelTime;

    /**
     * 最近一次启动选项
     */
    private IpmiBootSetting lastBootSetting;

    /**
     * 传感器读数趋势采样（内存环形缓冲）
     */
    private final IpmiSensorTrend sensorTrend = new IpmiSensorTrend();

    /**
     * 趋势时间格式
     */
    private final SimpleDateFormat trendTimeFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);

    /**
     * 趋势下拉框与传感器编号对应列表
     */
    private final List<Integer> trendSensorNumbers = new ArrayList<>();

    /**
     * 趋势下拉框更新中标志
     */
    private boolean trendRefreshing;

    /**
     * 看门狗下拉框已按当前状态同步标志
     */
    private boolean watchdogSynced;

    /**
     * 获取IPMI客户端
     *
     * @return IPMI客户端
     */
    public ShellIpmiClient getClient() {
        return this.client;
    }

    /**
     * 顶层标签页初始化：订阅其选中状态，切换出当前 IPMI 标签时暂停自动刷新
     *
     * @param tab 标签页
     */
    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        if (tab != null && !this.hostTabSubscribed) {
            this.hostTabSubscribed = true;
            tab.selectedProperty().addListener((observable, oldValue, newValue) -> this.updateAutoRefreshState());
        }
        this.updateAutoRefreshState();
    }

    /**
     * 初始化设备子标签页（须在 JavaFX 线程调用）
     *
     * @param client IPMI客户端
     */
    public void init(ShellIpmiClient client) {
        this.client = client;
        this.networkLoaded = false;
        this.userRows.clear();
        this.powerTrend.clear();
        this.loadRawHistory();
        this.applyStyle();
        this.updateConnectionBadge();
        if (!this.selectionSubscribed && this.root != null) {
            this.selectionSubscribed = true;
            this.root.selectedProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue) {
                    this.requestRefresh();
                }
                this.updateAutoRefreshState();
            });
        }
        if (this.root != null && this.root.isSelected()) {
            this.requestRefresh();
        }
        this.updateAutoRefreshState();
    }

    /**
     * 替换客户端（终端重连后同步）
     *
     * @param client 新客户端
     */
    public void replaceClient(ShellIpmiClient client) {
        this.client = client;
        this.sensorTrend.clear();
        this.trendSensorNumbers.clear();
        this.powerTrend.clear();
        this.networkLoaded = false;
        this.userRows.clear();
        this.watchdogSynced = false;
        FXUtil.runWait(() -> {
            this.updateConnectionBadge();
            if (this.root != null && this.root.isSelected()) {
                this.requestRefresh();
            }
            this.updateAutoRefreshState();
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
                    this.setOnMouseClicked(event -> {
                        if (event.getClickCount() == 2 && !this.isEmpty() && this.getItem() != null) {
                            showSensorDetail(this.getItem());
                        }
                    });
                }
            });
        }
        if (this.fruTable != null) {
            this.fruTable.setRowFactory(tv -> new TableRow<>() {
                @Override
                protected void updateItem(IpmiFruRow item, boolean empty) {
                    super.updateItem(item, empty);
                    this.setOnMouseClicked(event -> {
                        if (event.getClickCount() == 2 && !this.isEmpty() && this.getItem() != null) {
                            showFruDetail(this.getItem());
                        }
                    });
                }
            });
        }
        if (this.networkUsersTab != null) {
            this.networkUsersTab.selectedProperty().addListener((observable, oldValue, newValue) -> {
                if (Boolean.TRUE.equals(newValue) && this.client != null && !this.networkLoaded) {
                    this.requestRefresh();
                }
            });
        }
        this.initCombos();
    }

    /**
     * 初始化下拉与搜索控件
     */
    private void initCombos() {
        if (this.sensorFilterCombo != null) {
            this.sensorFilterCombo.addItems(List.of(
                    ShellI18nHelper.ipmiFilterAll(),
                    ShellI18nHelper.ipmiOnlyAbnormal()));
            this.sensorFilterCombo.getSelectionModel().select(0);
            this.sensorFilterCombo.getSelectionModel().selectedIndexProperty()
                    .addListener((obs, oldValue, newValue) -> this.applySensorFilter());
        }
        if (this.sensorSearchField != null) {
            this.sensorSearchField.textProperty().addListener((obs, oldValue, newValue) -> this.applySensorFilter());
        }
        if (this.autoRefreshCombo != null) {
            this.autoRefreshCombo.addItems(List.of(
                    ShellI18nHelper.ipmiAutoRefreshOff(),
                    ShellI18nHelper.ipmiAutoRefresh5s(),
                    ShellI18nHelper.ipmiAutoRefresh10s(),
                    ShellI18nHelper.ipmiAutoRefresh30s()));
            this.autoRefreshCombo.getSelectionModel().select(0);
            this.autoRefreshCombo.getSelectionModel().selectedIndexProperty()
                    .addListener((obs, oldValue, newValue) -> this.applyAutoRefresh());
        }
        if (this.selDirectionCombo != null) {
            this.selDirectionCombo.addItems(List.of(
                    ShellI18nHelper.ipmiFilterAll(),
                    ShellI18nHelper.ipmiAssertion(),
                    ShellI18nHelper.ipmiDeassertion()));
            this.selDirectionCombo.getSelectionModel().select(0);
            this.selDirectionCombo.getSelectionModel().selectedIndexProperty()
                    .addListener((obs, oldValue, newValue) -> this.applySelFilter());
        }
        if (this.selSearchField != null) {
            this.selSearchField.textProperty().addListener((obs, oldValue, newValue) -> this.applySelFilter());
        }
        if (this.bootDeviceCombo != null) {
            this.bootDeviceCombo.addItems(Arrays.stream(BOOT_DEVICES)
                    .map(ShellIpmiDeviceTabController::bootDeviceLabel)
                    .collect(Collectors.toList()));
            this.bootDeviceCombo.getSelectionModel().select(0);
        }
        if (this.bootOptionCombo != null) {
            this.bootOptionCombo.addItems(List.of(
                    ShellI18nHelper.ipmiBootOptionsNext(),
                    ShellI18nHelper.ipmiBootOptionsPersistent()));
            this.bootOptionCombo.getSelectionModel().select(0);
        }
        if (this.rawTemplateCombo != null) {
            this.rawTemplateCombo.addItems(List.of(
                    ShellI18nHelper.ipmiRawTplDeviceId(),
                    ShellI18nHelper.ipmiRawTplChassisStatus(),
                    ShellI18nHelper.ipmiRawTplSelInfo(),
                    ShellI18nHelper.ipmiRawTplSelTime()));
            this.rawTemplateCombo.getSelectionModel().selectedIndexProperty().addListener((obs, oldValue, newValue) -> {
                int index = newValue == null ? -1 : newValue.intValue();
                if (index < 0 || index >= RAW_TEMPLATE_COMMANDS.length) {
                    return;
                }
                this.rawField.setText(RAW_TEMPLATE_COMMANDS[index]);
                Platform.runLater(() -> this.rawTemplateCombo.getSelectionModel().clearSelection());
            });
        }
        if (this.rawHistoryCombo != null) {
            this.rawHistoryCombo.getSelectionModel().selectedIndexProperty().addListener((obs, oldValue, newValue) -> {
                int index = newValue == null ? -1 : newValue.intValue();
                if (index < 0 || index >= this.rawHistory.size()) {
                    return;
                }
                this.rawField.setText(new ArrayList<>(this.rawHistory).get(index));
                Platform.runLater(() -> this.rawHistoryCombo.getSelectionModel().clearSelection());
            });
        }
        if (this.watchdogUseCombo != null) {
            this.watchdogUseCombo.addItems(List.of(
                    ShellI18nHelper.ipmiWatchdogUseBiosFrb2(),
                    ShellI18nHelper.ipmiWatchdogUseBiosPost(),
                    ShellI18nHelper.ipmiWatchdogUseOsLoad(),
                    ShellI18nHelper.ipmiWatchdogUseSmsOs(),
                    ShellI18nHelper.ipmiWatchdogUseOem()));
            this.watchdogUseCombo.getSelectionModel().select(3);
        }
        if (this.watchdogActionCombo != null) {
            this.watchdogActionCombo.addItems(List.of(
                    ShellI18nHelper.ipmiWatchdogNoAction(),
                    ShellI18nHelper.ipmiWatchdogHardReset(),
                    ShellI18nHelper.ipmiWatchdogPowerDown(),
                    ShellI18nHelper.ipmiWatchdogPowerCycle()));
            this.watchdogActionCombo.getSelectionModel().select(1);
        }
        if (this.trendSensorCombo != null) {
            this.trendSensorCombo.getSelectionModel().selectedIndexProperty().addListener((obs, oldValue, newValue) -> {
                if (!this.trendRefreshing) {
                    this.renderTrend();
                }
            });
        }
    }

    @Override
    public void onTabClosed(Event event) {
        this.stopAutoRefresh();
        super.onTabClosed(event);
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
     * 请求异步刷新（显示遮罩）
     */
    private void requestRefresh() {
        this.requestRefresh(false);
    }

    /**
     * 请求异步刷新
     *
     * @param silent true 为自动刷新（不显示遮罩与错误弹窗）
     */
    private void requestRefresh(boolean silent) {
        if (this.client == null || !this.refreshing.compareAndSet(false, true)) {
            return;
        }
        if (silent) {
            ThreadUtil.start(() -> {
                try {
                    this.refreshData(true);
                } catch (Throwable ex) {
                    JulLog.warn("IPMI auto refresh error: {}", ex.getMessage());
                } finally {
                    this.refreshing.set(false);
                }
            });
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                this.refreshData(false);
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 采集设备数据并更新界面
     *
     * @param silent 是否静默刷新（自动刷新）
     */
    private void refreshData(boolean silent) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        DeviceId device = null;
        ChassisStatus chassis = null;
        List<Sensor> sensors = Collections.emptyList();
        List<Fru> frus = Collections.emptyList();
        List<SelEntry> sel = Collections.emptyList();
        IpmiPohInfo poh = null;
        String restartCause = null;
        Instant selTime = null;
        IpmiBootSetting boot = null;
        IpmiWatchdog watchdog = null;
        IpmiLanConfig lanConfig = null;
        List<IpmiUserAccount> userAccounts = null;
        boolean loadNetwork = false;
        IpmiDcmiCapabilities dcmiCapabilities = null;
        IpmiDcmiPowerReading dcmiPower = null;
        List<IpmiDcmiTemperature> dcmiTemperatures = new ArrayList<>();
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
        try {
            poh = current.poh();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        try {
            restartCause = current.restartCause();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        try {
            selTime = current.selTime();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        try {
            boot = current.bootSetting();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        try {
            watchdog = current.watchdog();
        } catch (Throwable ex) {
            errors.add(message(ex));
        }
        // 网络与用户：手动刷新或首次进入该子页时采集；已加载后自动刷新不重复拉取用户列表
        if (this.networkUsersTab != null && this.networkUsersTab.isSelected()
                && (!silent || !this.networkLoaded)) {
            loadNetwork = true;
            try {
                lanConfig = current.lanConfig();
            } catch (Throwable ex) {
                errors.add(message(ex));
            }
            try {
                userAccounts = current.users();
            } catch (Throwable ex) {
                errors.add(message(ex));
            }
        }
        // DCMI 能力、功耗与温度读数（BMC 不支持时返回 null/空集合，界面显示不支持）
        try {
            dcmiCapabilities = current.dcmiCapabilities();
            if (dcmiCapabilities != null) {
                dcmiPower = current.dcmiPowerReading();
                if (dcmiCapabilities.isTemperatureSupported()) {
                    for (int entityId : new int[]{0x40, 0x41, 0x42}) {
                        dcmiTemperatures.addAll(current.dcmiTemperatureReadings(entityId));
                    }
                }
            }
        } catch (Throwable ex) {
            JulLog.debug("IPMI DCMI query failed: {}", ex.getMessage());
        }
        // 传感器读数趋势采样：仅记录具有数值读数的传感器
        long sampleTime = System.currentTimeMillis();
        for (Sensor sensor : sensors) {
            OptionalDouble reading = sensor.reading();
            if (reading != null && reading.isPresent()) {
                this.sensorTrend.record(sensor.number(), reading.getAsDouble(), sampleTime);
            }
        }
        if (dcmiPower != null) {
            this.powerTrend.record(POWER_TREND_KEY, dcmiPower.getCurrentPower(), sampleTime);
        }
        DeviceId finalDevice = device;
        ChassisStatus finalChassis = chassis;
        List<Sensor> finalSensors = sensors;
        List<Fru> finalFrus = frus;
        List<SelEntry> finalSel = sel;
        IpmiPohInfo finalPoh = poh;
        String finalRestartCause = restartCause;
        Instant finalSelTime = selTime;
        IpmiBootSetting finalBoot = boot;
        IpmiWatchdog finalWatchdog = watchdog;
        IpmiLanConfig finalLanConfig = lanConfig;
        List<IpmiUserAccount> finalUserAccounts = userAccounts;
        boolean finalLoadNetwork = loadNetwork;
        IpmiDcmiCapabilities finalDcmiCapabilities = dcmiCapabilities;
        IpmiDcmiPowerReading finalDcmiPower = dcmiPower;
        List<IpmiDcmiTemperature> finalDcmiTemperatures = dcmiTemperatures;
        FXUtil.runWait(() -> {
            // 刷新期间终端重连替换了客户端时，丢弃旧客户端的采集结果，避免覆盖新状态
            if (this.client == null || this.client != current) {
                return;
            }
            this.lastDevice = finalDevice;
            this.lastChassis = finalChassis;
            this.lastPoh = finalPoh;
            this.lastRestartCause = finalRestartCause;
            this.lastSelTime = finalSelTime;
            this.lastBootSetting = finalBoot;
            this.renderDevice(finalDevice);
            this.renderChassis(finalChassis);
            this.renderChassisExtras(finalPoh, finalRestartCause, finalSelTime);
            this.sensorRows.clear();
            this.sensorRows.addAll(IpmiSensorRow.from(finalSensors));
            this.fruRows.clear();
            this.fruRows.addAll(IpmiFruRow.from(finalFrus));
            this.selRows.clear();
            this.selRows.addAll(IpmiSelRow.from(finalSel));
            this.selRows.sort(Comparator.comparingInt(
                    (IpmiSelRow row) -> row.getEntry() == null ? 0 : row.getEntry().id()).reversed());
            this.fruTable.setItem(new ArrayList<>(this.fruRows));
            if (this.fruSummary != null) {
                this.fruSummary.setText(ShellI18nHelper.ipmiFruSummary(this.fruRows.size()));
            }
            this.applySensorFilter();
            this.applySelFilter();
            this.renderBootSetting(finalBoot);
            this.renderWatchdog(finalWatchdog);
            this.syncTrendSensors(finalSensors);
            this.renderTrend();
            this.renderDcmi(finalDcmiCapabilities, finalDcmiPower, finalDcmiTemperatures);
            if (finalLoadNetwork) {
                this.renderNetwork(finalLanConfig, finalUserAccounts);
                this.networkLoaded = true;
            }
            this.updateConnectionBadge();
        });
        if (errors.isEmpty()) {
            this.autoRefreshErrorShown = false;
        } else if (!silent) {
            // 客户端未连接等场景下多个区块会给出同一条错误，去重后再提示
            String text = String.join("\n", new LinkedHashSet<>(errors));
            // 取代说明：原直接拼接全部错误，客户端未连接时会连续显示 5 条相同提示。
            // String text = String.join("\n", errors);
            FXUtil.runWait(() -> MessageBox.warn(text, this.getWindow()));
        } else if (!this.autoRefreshErrorShown) {
            this.autoRefreshErrorShown = true;
            JulLog.warn("IPMI silent refresh error: {}", errors);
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
            this.softShutdownButton.setDisable(false);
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
        this.softShutdownButton.setDisable(!powerOn);
        this.powerCycleButton.setDisable(!powerOn);
        this.hardResetButton.setDisable(!powerOn);
        this.restorePolicyValue.setText(chassis.powerRestorePolicy() == null
                ? "-" : chassis.powerRestorePolicy().name());
        this.identifyStateValue.setText(chassis.identifyState().map(state -> state.name()).orElse("-"));
        if (chassis.lastPowerEvents() == null || chassis.lastPowerEvents().isEmpty()) {
            this.lastPowerEventValue.setText("-");
        } else {
            this.lastPowerEventValue.setText(chassis.lastPowerEvents().stream()
                    .map(Enum::name).collect(Collectors.joining(", ")));
        }
        List<String> faults = faults(chassis);
        if (faults.isEmpty()) {
            this.setBadge(this.faultsBadge, ShellI18nHelper.ipmiNoFault(), "ipmi-badge-ok");
            this.faultsValue.setText(ShellI18nHelper.ipmiNoFault());
        } else {
            this.setBadge(this.faultsBadge, ShellI18nHelper.ipmiAbnormal(), "ipmi-badge-error");
            this.faultsValue.setText(String.join(", ", faults));
        }
    }

    /**
     * 获取机箱故障明细
     *
     * @param chassis 机箱状态
     * @return 故障列表
     */
    private static List<String> faults(ChassisStatus chassis) {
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
        return faults;
    }

    /**
     * 渲染机箱扩展信息（开机时长/重启原因/BMC 时间）
     *
     * @param poh          开机时长
     * @param restartCause 上次重启原因
     * @param selTime      SEL 时间
     */
    private void renderChassisExtras(IpmiPohInfo poh, String restartCause, Instant selTime) {
        if (this.pohValue != null) {
            this.pohValue.setText(poh == null ? ShellI18nHelper.ipmiUnsupported() : poh.formatText());
        }
        if (this.restartCauseValue != null) {
            this.restartCauseValue.setText(restartCause == null ? ShellI18nHelper.ipmiUnsupported() : restartCause);
        }
        if (this.bmcTimeValue != null) {
            this.bmcTimeValue.setText(selTime == null ? "-" : TIME_FORMATTER.format(selTime));
        }
        if (this.selTimeValue != null) {
            this.selTimeValue.setText(selTime == null ? "-" : TIME_FORMATTER.format(selTime));
        }
        if (this.localTimeValue != null) {
            this.localTimeValue.setText(TIME_FORMATTER.format(Instant.now()));
        }
    }

    /**
     * 渲染启动选项
     *
     * @param setting 启动选项
     */
    private void renderBootSetting(IpmiBootSetting setting) {
        if (this.bootCurrentValue != null) {
            this.bootCurrentValue.setText(setting == null
                    ? ShellI18nHelper.ipmiUnsupported()
                    : bootDeviceLabel(setting.getDevice()));
        }
        if (this.bootDeviceCombo != null) {
            this.bootDeviceCombo.setDisable(setting == null);
            if (setting != null) {
                int index = 0;
                for (int i = 0; i < BOOT_DEVICES.length; i++) {
                    if (BOOT_DEVICES[i] == setting.getDevice()) {
                        index = i;
                        break;
                    }
                }
                this.bootDeviceCombo.getSelectionModel().select(index);
            }
        }
        if (this.bootOptionCombo != null) {
            this.bootOptionCombo.setDisable(setting == null);
            if (setting != null) {
                this.bootOptionCombo.getSelectionModel().select(setting.isPersistent() ? 1 : 0);
            }
        }
        if (this.bootApplyButton != null) {
            this.bootApplyButton.setDisable(setting == null);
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
     * 关机（强制断电）
     *
     * @param event 事件
     */
    @FXML
    private void powerOff(MouseEvent event) {
        this.executePower(PowerCommand.PowerDown, ShellI18nHelper.ipmiConfirmPowerOff());
    }

    /**
     * 软关机（通知操作系统正常关机）
     *
     * @param event 事件
     */
    @FXML
    private void softShutdown(MouseEvent event) {
        this.executePower(PowerCommand.SoftShutdown, ShellI18nHelper.ipmiSoftShutdown());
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
                this.refreshData(false);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
                try {
                    this.refreshData(false);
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
                this.refreshData(false);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 应用启动设备设置
     *
     * @param event 事件
     */
    @FXML
    private void applyBootDevice(MouseEvent event) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        int deviceIndex = this.bootDeviceCombo.getSelectionModel().getSelectedIndex();
        if (deviceIndex < 0 || deviceIndex >= BOOT_DEVICES.length) {
            return;
        }
        IpmiBootDevice device = BOOT_DEVICES[deviceIndex];
        boolean persistent = this.bootOptionCombo.getSelectionModel().getSelectedIndex() == 1;
        if (!MessageBox.confirm(ShellI18nHelper.ipmiConfirmBootDevice(), this.getWindow())) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                current.setBootDevice(device, persistent);
                this.refreshData(false);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 同步 BMC 时间
     *
     * @param event 事件
     */
    @FXML
    private void syncBmcTime(MouseEvent event) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.ipmiConfirmSyncBmcTime(), this.getWindow())) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                current.syncSelTime();
                this.refreshData(false);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 执行 BMC 自检（Get Self Test Results）
     *
     * @param event 事件
     */
    @FXML
    private void runSelfTest(MouseEvent event) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                IpmiSelfTestResult result = current.selfTest();
                String text = selfTestText(result);
                FXUtil.runWait(() -> {
                    if (this.selfTestValue != null) {
                        this.selfTestValue.setText(text);
                    }
                });
                if (result == null) {
                    MessageBox.warn(ShellI18nHelper.ipmiUnsupported(), this.getWindow());
                } else if (result.isPassed()) {
                    MessageBox.okToast(text, this.getWindow());
                } else {
                    MessageBox.warn(text, this.getWindow());
                }
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 转换 BMC 自检结果文本
     *
     * @param result 自检结果
     * @return 文本
     */
    private static String selfTestText(IpmiSelfTestResult result) {
        if (result == null) {
            return ShellI18nHelper.ipmiUnsupported();
        }
        String base;
        if (result.isPassed()) {
            base = ShellI18nHelper.ipmiSelfTestPassed();
        } else if (result.isNotImplemented()) {
            base = ShellI18nHelper.ipmiSelfTestNotImplemented();
        } else if (result.isCorrupted()) {
            base = ShellI18nHelper.ipmiSelfTestCorrupted();
        } else if (result.isFatal()) {
            base = ShellI18nHelper.ipmiSelfTestFatal();
        } else {
            base = String.format(Locale.ROOT, "0x%02X", result.getResult());
        }
        List<String> problems = result.problems();
        if (!problems.isEmpty()) {
            base += " (" + String.join(", ", problems) + ")";
        }
        return base;
    }

    /**
     * BMC 冷复位
     *
     * @param event 事件
     */
    @FXML
    private void coldReset(MouseEvent event) {
        this.confirmBmcReset(true);
    }

    /**
     * BMC 热复位
     *
     * @param event 事件
     */
    @FXML
    private void warmReset(MouseEvent event) {
        this.confirmBmcReset(false);
    }

    /**
     * 确认并执行 BMC 复位
     *
     * @param cold true 冷复位，false 热复位
     */
    private void confirmBmcReset(boolean cold) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        String confirm = cold ? ShellI18nHelper.ipmiConfirmColdReset() : ShellI18nHelper.ipmiConfirmWarmReset();
        if (!MessageBox.confirm(confirm, this.getWindow())) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                if (cold) {
                    current.coldReset();
                } else {
                    current.warmReset();
                }
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (UnsupportedOperationException ex) {
                MessageBox.warn(ShellI18nHelper.ipmiUnsupported() + "\n" + message(ex), this.getWindow());
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 应用看门狗设置（Set Watchdog Timer）
     *
     * @param event 事件
     */
    @FXML
    private void applyWatchdog(MouseEvent event) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        int useIndex = this.selectedIndex(this.watchdogUseCombo, 3);
        int use = WATCHDOG_USES[Math.max(0, Math.min(WATCHDOG_USES.length - 1, useIndex))];
        int actionIndex = this.selectedIndex(this.watchdogActionCombo, 1);
        int action = WATCHDOG_ACTIONS[Math.max(0, Math.min(WATCHDOG_ACTIONS.length - 1, actionIndex))];
        int seconds = this.watchdogTimeoutField == null ? 0 : this.watchdogTimeoutField.getIntValue();
        if (seconds <= 0) {
            MessageBox.warn(I18nHelper.contentCanNotEmpty(), this.getWindow());
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                current.setWatchdog(use, action, seconds);
                this.refreshData(false);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (UnsupportedOperationException ex) {
                MessageBox.warn(ShellI18nHelper.ipmiUnsupported() + "\n" + message(ex), this.getWindow());
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 停止看门狗
     *
     * @param event 事件
     */
    @FXML
    private void stopWatchdog(MouseEvent event) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                current.stopWatchdog();
                this.refreshData(false);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (UnsupportedOperationException ex) {
                MessageBox.warn(ShellI18nHelper.ipmiUnsupported() + "\n" + message(ex), this.getWindow());
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 重置看门狗倒计时
     *
     * @param event 事件
     */
    @FXML
    private void resetWatchdog(MouseEvent event) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                current.resetWatchdog();
                this.refreshData(false);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
            } catch (UnsupportedOperationException ex) {
                MessageBox.warn(ShellI18nHelper.ipmiUnsupported() + "\n" + message(ex), this.getWindow());
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /*
     * 打开批量操作窗口
     * 暂隐藏（2026-12-18）：批量操作入口与 UI 形态待重新设计，先注释入口方法，确定形态后恢复。
     * 取代说明：原 batchButton 的 onMousePrimaryClicked="#openBatch" 已整段注释，批量窗口 ShellIpmiBatchController 保留待重新接入。
     *
     * @param event 事件
     */
    // @FXML
    // private void openBatch(MouseEvent event) {
    //     try {
    //         var adapter = StageManager.parseStage(ShellIpmiBatchController.class, this.getWindow());
    //         if (adapter != null) {
    //             adapter.showAndWait();
    //         }
    //     } catch (Exception ex) {
    //         ex.printStackTrace();
    //         MessageBox.exception(ex, this.getWindow());
    //     }
    // }

    /**
     * 渲染网络与用户列表
     *
     * @param config   网络配置（不可用为 null）
     * @param accounts 用户账号列表
     */
    private void renderNetwork(IpmiLanConfig config, List<IpmiUserAccount> accounts) {
        if (config == null) {
            if (this.networkSummary != null) {
                this.networkSummary.setText(ShellI18nHelper.ipmiNetworkUnsupported());
            }
            this.setText(this.networkChannelValue, "-");
            this.setText(this.networkMacValue, "-");
            this.setText(this.networkIpValue, "-");
            this.setText(this.networkMaskValue, "-");
            this.setText(this.networkGatewayValue, "-");
            this.setText(this.networkVlanValue, "-");
        } else {
            if (this.networkSummary != null) {
                this.networkSummary.setText(config.isChannelInfoAvailable()
                        ? String.format(Locale.ROOT, "Vendor 0x%X", config.getVendorId()) : "");
            }
            this.setText(this.networkChannelValue, config.isChannelInfoAvailable()
                    ? config.getMediumName() + " / " + config.getProtocolName() : "-");
            this.setText(this.networkMacValue, config.getMacAddress());
            this.setText(this.networkIpValue, config.getIpAddress());
            this.setText(this.networkMaskValue, config.getSubnetMask());
            this.setText(this.networkGatewayValue, config.getGateway());
            if (config.getVlanId() >= 0) {
                String vlan = String.valueOf(config.getVlanId());
                if (config.getVlanPriority() >= 0) {
                    vlan += " / P" + config.getVlanPriority();
                }
                this.setText(this.networkVlanValue, vlan);
            } else {
                this.setText(this.networkVlanValue, "-");
            }
        }
        this.userRows.clear();
        this.userRows.addAll(IpmiUserRow.from(accounts));
        if (this.userTable != null) {
            this.userTable.setItem(new ArrayList<>(this.userRows));
        }
        if (this.userSummary != null) {
            this.userSummary.setText(accounts == null
                    ? "-" : ShellI18nHelper.ipmiUserCount(this.userRows.size()));
        }
    }

    /**
     * 设置文本（控件为空时忽略）
     *
     * @param label 标签
     * @param text  文本
     */
    private void setText(FXLabel label, String text) {
        if (label != null) {
            label.setText(text);
        }
    }

    /**
     * 渲染 DCMI 功耗与温度信息
     *
     * @param capabilities 能力信息（不可用为 null）
     * @param power        功耗读数
     * @param temperatures 温度读数列表
     */
    private void renderDcmi(IpmiDcmiCapabilities capabilities, IpmiDcmiPowerReading power,
                            List<IpmiDcmiTemperature> temperatures) {
        if (this.dcmiVersionValue == null) {
            return;
        }
        if (capabilities == null) {
            this.dcmiVersionValue.setText("-");
            this.dcmiCapabilityValue.setText(ShellI18nHelper.ipmiDcmiUnsupported());
            this.dcmiCurrentValue.setText("-");
            this.dcmiAvgValue.setText("-");
            this.dcmiMinValue.setText("-");
            this.dcmiMaxValue.setText("-");
            this.dcmiTempValue.setText("-");
            this.renderDcmiTrend(false);
            return;
        }
        this.dcmiVersionValue.setText(capabilities.getVersionText());
        List<String> caps = new ArrayList<>();
        if (capabilities.isPowerManagementSupported()) {
            caps.add(ShellI18nHelper.ipmiDcmiPowerCapability());
        }
        if (capabilities.isTemperatureSupported()) {
            caps.add(ShellI18nHelper.ipmiDcmiTempCapability());
        }
        this.dcmiCapabilityValue.setText(caps.isEmpty() ? "-" : String.join(" · ", caps));
        if (power == null) {
            this.dcmiCurrentValue.setText("-");
            this.dcmiAvgValue.setText("-");
            this.dcmiMinValue.setText("-");
            this.dcmiMaxValue.setText("-");
        } else {
            this.dcmiCurrentValue.setText(power.getCurrentPower() + " W");
            this.dcmiAvgValue.setText(power.getAveragePower() + " W");
            this.dcmiMinValue.setText(power.getMinimumPower() + " W");
            this.dcmiMaxValue.setText(power.getMaximumPower() + " W");
        }
        if (!capabilities.isTemperatureSupported() || temperatures == null || temperatures.isEmpty()) {
            this.dcmiTempValue.setText("-");
        } else {
            List<String> parts = new ArrayList<>();
            for (IpmiDcmiTemperature temperature : temperatures) {
                parts.add(temperature.getEntityName() + "#" + temperature.getInstance()
                        + ": " + temperature.getTemperature() + "°C");
            }
            this.dcmiTempValue.setText(String.join(", ", parts));
        }
        this.renderDcmiTrend(true);
    }

    /**
     * 绘制 DCMI 功耗趋势
     *
     * @param supported BMC 是否支持 DCMI
     */
    private void renderDcmiTrend(boolean supported) {
        if (this.dcmiPowerChart == null) {
            return;
        }
        List<IpmiSensorTrend.Sample> samples = supported
                ? this.powerTrend.samples(POWER_TREND_KEY) : List.of();
        XYChart.Series<String, Number> series = this.dcmiPowerChart.getChartData(0);
        if (series == null) {
            series = new XYChart.Series<>();
            series.setName(ShellI18nHelper.ipmiDcmiPowerTrend());
            this.dcmiPowerChart.addChartData(series);
        }
        series.getData().clear();
        for (IpmiSensorTrend.Sample sample : samples) {
            series.getData().add(new XYChart.Data<>(
                    this.powerTimeFormat.format(new Date(sample.getTimestamp())), sample.getValue()));
        }
        if (this.dcmiTrendSummary != null) {
            if (!supported) {
                this.dcmiTrendSummary.setText(ShellI18nHelper.ipmiDcmiUnsupported());
            } else if (samples.isEmpty()) {
                this.dcmiTrendSummary.setText(ShellI18nHelper.ipmiTrendNoData());
            } else {
                this.dcmiTrendSummary.setText(ShellI18nHelper.ipmiDcmiSampled(
                        samples.size(), IpmiSensorTrend.MAX_SAMPLES));
            }
        }
    }

    /**
     * 渲染看门狗状态
     *
     * @param watchdog 看门狗状态
     */
    private void renderWatchdog(IpmiWatchdog watchdog) {
        if (this.watchdogStatusValue == null) {
            return;
        }
        if (watchdog == null) {
            this.watchdogStatusValue.setText(ShellI18nHelper.ipmiWatchdogUnsupported());
            return;
        }
        if (!watchdog.isRunning()) {
            this.watchdogStatusValue.setText(ShellI18nHelper.ipmiWatchdogNotConfigured());
            return;
        }
        String status = String.format(Locale.ROOT, "%s · %s · %s · %s %.1fs / %.1fs",
                ShellI18nHelper.ipmiWatchdogRunning(),
                watchdogUseName(watchdog.getTimerUse()),
                watchdogActionName(watchdog.getTimeoutAction()),
                ShellI18nHelper.ipmiWatchdogTimeout(),
                watchdog.getPresentCountdownSeconds(),
                watchdog.getInitialCountdownSeconds());
        this.watchdogStatusValue.setText(status);
        if (!this.watchdogSynced) {
            this.watchdogSynced = true;
            int useIndex = 0;
            for (int i = 0; i < WATCHDOG_USES.length; i++) {
                if (WATCHDOG_USES[i] == watchdog.getTimerUse()) {
                    useIndex = i;
                    break;
                }
            }
            if (this.watchdogUseCombo != null) {
                this.watchdogUseCombo.getSelectionModel().select(useIndex);
            }
            int actionIndex = 0;
            for (int i = 0; i < WATCHDOG_ACTIONS.length; i++) {
                if (WATCHDOG_ACTIONS[i] == watchdog.getTimeoutAction()) {
                    actionIndex = i;
                    break;
                }
            }
            if (this.watchdogActionCombo != null) {
                this.watchdogActionCombo.getSelectionModel().select(actionIndex);
            }
            if (this.watchdogTimeoutField != null && watchdog.getInitialCountdownSeconds() > 0) {
                this.watchdogTimeoutField.setValue((int) Math.max(1,
                        Math.round(watchdog.getInitialCountdownSeconds())));
            }
        }
    }

    /**
     * 看门狗用途文本
     *
     * @param use 用途代码
     * @return 文本
     */
    private static String watchdogUseName(int use) {
        return switch (use) {
            case IpmiWatchdog.USE_BIOS_FRB2 -> ShellI18nHelper.ipmiWatchdogUseBiosFrb2();
            case IpmiWatchdog.USE_BIOS_POST -> ShellI18nHelper.ipmiWatchdogUseBiosPost();
            case IpmiWatchdog.USE_OS_LOAD -> ShellI18nHelper.ipmiWatchdogUseOsLoad();
            case IpmiWatchdog.USE_SMS_OS -> ShellI18nHelper.ipmiWatchdogUseSmsOs();
            case IpmiWatchdog.USE_OEM -> ShellI18nHelper.ipmiWatchdogUseOem();
            default -> "-";
        };
    }

    /**
     * 看门狗超时动作文本
     *
     * @param action 动作代码
     * @return 文本
     */
    private static String watchdogActionName(int action) {
        return switch (action) {
            case IpmiWatchdog.ACTION_NONE -> ShellI18nHelper.ipmiWatchdogNoAction();
            case IpmiWatchdog.ACTION_HARD_RESET -> ShellI18nHelper.ipmiWatchdogHardReset();
            case IpmiWatchdog.ACTION_POWER_DOWN -> ShellI18nHelper.ipmiWatchdogPowerDown();
            case IpmiWatchdog.ACTION_POWER_CYCLE -> ShellI18nHelper.ipmiWatchdogPowerCycle();
            default -> "-";
        };
    }

    /**
     * 同步趋势传感器下拉项
     *
     * @param sensors 传感器列表
     */
    private void syncTrendSensors(List<Sensor> sensors) {
        if (this.trendSensorCombo == null) {
            return;
        }
        List<Integer> numbers = new ArrayList<>();
        List<String> items = new ArrayList<>();
        if (sensors != null) {
            for (Sensor sensor : sensors) {
                OptionalDouble reading = sensor.reading();
                if (reading != null && reading.isPresent()) {
                    numbers.add(sensor.number());
                    String name = sensor.name();
                    if (name == null || name.isBlank()) {
                        name = "#" + sensor.number();
                    }
                    items.add(sensor.number() + " - " + name);
                }
            }
        }
        if (numbers.equals(this.trendSensorNumbers) && this.trendSensorCombo.getItems() != null
                && this.trendSensorCombo.getItems().size() == items.size()) {
            return;
        }
        Integer selected = this.selectedTrendSensorNumber();
        this.trendRefreshing = true;
        try {
            this.trendSensorNumbers.clear();
            this.trendSensorNumbers.addAll(numbers);
            this.trendSensorCombo.getItems().setAll(items);
            int index = selected == null ? -1 : this.trendSensorNumbers.indexOf(selected);
            if (index < 0 && !this.trendSensorNumbers.isEmpty()) {
                index = 0;
            }
            if (index >= 0) {
                this.trendSensorCombo.getSelectionModel().select(index);
            } else {
                this.trendSensorCombo.getSelectionModel().clearSelection();
            }
        } finally {
            this.trendRefreshing = false;
        }
    }

    /**
     * 获取当前选中的趋势传感器编号
     *
     * @return 传感器编号，未选中返回 null
     */
    private Integer selectedTrendSensorNumber() {
        if (this.trendSensorCombo == null) {
            return null;
        }
        Number index = this.trendSensorCombo.getSelectionModel().getSelectedIndex();
        int i = index == null ? -1 : index.intValue();
        return i >= 0 && i < this.trendSensorNumbers.size() ? this.trendSensorNumbers.get(i) : null;
    }

    /**
     * 绘制选中传感器的历史趋势
     */
    private void renderTrend() {
        if (this.trendChart == null) {
            return;
        }
        Integer sensorNumber = this.selectedTrendSensorNumber();
        List<IpmiSensorTrend.Sample> samples = sensorNumber == null
                ? List.of() : this.sensorTrend.samples(sensorNumber);
        XYChart.Series<String, Number> series = this.trendChart.getChartData(0);
        if (series == null) {
            series = new XYChart.Series<>();
            series.setName(ShellI18nHelper.ipmiSensorTrend());
            this.trendChart.addChartData(series);
        }
        series.getData().clear();
        for (IpmiSensorTrend.Sample sample : samples) {
            series.getData().add(new XYChart.Data<>(
                    this.trendTimeFormat.format(new Date(sample.getTimestamp())), sample.getValue()));
        }
        if (this.trendSummaryLabel != null) {
            this.trendSummaryLabel.setText(samples.isEmpty()
                    ? ShellI18nHelper.ipmiTrendNoData()
                    : ShellI18nHelper.ipmiTrendSummary(samples.size(), IpmiSensorTrend.MAX_SAMPLES));
        }
    }

    /**
     * 获取下拉框选中下标
     *
     * @param combo    下拉框
     * @param fallback 兜底下标
     * @return 下标
     */
    private int selectedIndex(FXComboBox<?> combo, int fallback) {
        if (combo == null) {
            return fallback;
        }
        Number index = combo.getSelectionModel().getSelectedIndex();
        return index == null ? fallback : index.intValue();
    }

    /**
     * 应用传感器过滤条件
     */
    private void applySensorFilter() {
        if (this.sensorTable == null) {
            return;
        }
        String keyword = this.sensorSearchField == null
                ? "" : this.sensorSearchField.getTextTrim().toLowerCase(Locale.ROOT);
        boolean abnormalOnly = this.sensorFilterCombo != null
                && this.sensorFilterCombo.getSelectionModel().getSelectedIndex() == 1;
        List<IpmiSensorRow> filtered = new ArrayList<>();
        int abnormalCount = 0;
        for (IpmiSensorRow row : this.sensorRows) {
            boolean abnormal = isAbnormal(row);
            if (abnormal) {
                abnormalCount++;
            }
            if (abnormalOnly && !abnormal) {
                continue;
            }
            if (!keyword.isEmpty() && !containsKeyword(keyword,
                    row.getNumber(), row.getName(), row.getType(), row.getEntity(),
                    row.getReading(), row.getThreshold(), row.getStatus(), row.getProblem())) {
                continue;
            }
            filtered.add(row);
        }
        this.sensorTable.setItem(filtered);
        if (this.sensorSummary != null) {
            this.sensorSummary.setText(ShellI18nHelper.ipmiSensorSummary(this.sensorRows.size(), abnormalCount));
        }
    }

    /**
     * 判断传感器是否异常
     *
     * @param row 传感器行
     * @return 异常返回 true
     */
    private static boolean isAbnormal(IpmiSensorRow row) {
        String status = row.getStatus();
        if ("CRITICAL".equals(status) || "NON_CRITICAL".equals(status) || "NON_RECOVERABLE".equals(status)) {
            return true;
        }
        String problem = row.getProblem();
        return problem != null && !"-".equals(problem);
    }

    /**
     * 应用事件日志过滤与方向筛选
     */
    private void applySelFilter() {
        if (this.selTable == null) {
            return;
        }
        String keyword = this.selSearchField == null
                ? "" : this.selSearchField.getTextTrim().toLowerCase(Locale.ROOT);
        int directionIndex = this.selDirectionCombo == null
                ? 0 : this.selDirectionCombo.getSelectionModel().getSelectedIndex();
        List<IpmiSelRow> filtered = new ArrayList<>();
        for (IpmiSelRow row : this.selRows) {
            if (directionIndex == 1 && !"Assertion".equalsIgnoreCase(row.getDirection())) {
                continue;
            }
            if (directionIndex == 2 && !"Deassertion".equalsIgnoreCase(row.getDirection())) {
                continue;
            }
            if (!keyword.isEmpty() && !containsKeyword(keyword,
                    row.getId(), row.getTime(), row.getType(), row.getSensor(),
                    row.getDirection(), row.getDescription())) {
                continue;
            }
            filtered.add(row);
        }
        this.selTable.setItem(filtered);
        if (this.selSummary != null) {
            this.selSummary.setText(ShellI18nHelper.ipmiSelSummary(this.selRows.size(), filtered.size()));
        }
    }

    /**
     * 关键字匹配
     *
     * @param keyword 小写关键字
     * @param values  候选字段
     * @return 匹配返回 true
     */
    private static boolean containsKeyword(String keyword, String... values) {
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 应用自动刷新设置
     */
    private void applyAutoRefresh() {
        int index = 0;
        if (this.autoRefreshCombo != null) {
            Integer selected = this.autoRefreshCombo.getSelectionModel().getSelectedIndex();
            index = selected == null ? 0 : selected;
        }
        long seconds = switch (index) {
            case 1 -> 5L;
            case 2 -> 10L;
            case 3 -> 30L;
            default -> 0L;
        };
        this.stopAutoRefresh();
        if (seconds <= 0) {
            return;
        }
        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(seconds), event -> this.autoRefreshTick()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        this.autoRefreshTimeline = timeline;
        this.updateAutoRefreshState();
    }

    /**
     * 停止自动刷新
     */
    private void stopAutoRefresh() {
        if (this.autoRefreshTimeline != null) {
            this.autoRefreshTimeline.stop();
            this.autoRefreshTimeline = null;
        }
    }

    /**
     * 根据当前标签页选中状态启停自动刷新
     */
    private void updateAutoRefreshState() {
        Timeline timeline = this.autoRefreshTimeline;
        if (timeline == null) {
            return;
        }
        // 仅在设备子标签与顶层 IPMI 标签均处于选中状态时运行自动刷新
        boolean active = this.root != null && this.root.isSelected()
                && (this.getTab() == null || this.getTab().isSelected())
                && this.client != null && this.client.isConnected();
        if (active) {
            if (timeline.getStatus() != Animation.Status.RUNNING) {
                timeline.play();
            }
        } else {
            timeline.stop();
        }
    }

    /**
     * 自动刷新触发
     */
    private void autoRefreshTick() {
        if (this.root == null || !this.root.isSelected() || this.client == null) {
            return;
        }
        if (this.getTab() != null && !this.getTab().isSelected()) {
            return;
        }
        this.requestRefresh(true);
    }

    /**
     * 查看传感器详情
     *
     * @param event 事件
     */
    @FXML
    private void sensorDetail(MouseEvent event) {
        if (this.sensorTable == null) {
            return;
        }
        IpmiSensorRow row = this.sensorTable.getSelectionModel().getSelectedItem();
        if (row == null && !this.sensorTable.getItems().isEmpty()) {
            row = this.sensorTable.getItems().get(0);
        }
        if (row != null) {
            showSensorDetail(row);
        }
    }

    /**
     * 显示传感器详情
     *
     * @param row 传感器行
     */
    private void showSensorDetail(IpmiSensorRow row) {
        StringBuilder sb = new StringBuilder();
        sb.append(ShellI18nHelper.ipmiSensorDetail()).append("\n\n");
        appendDetailLine(sb, I18nHelper.name(), row.getName());
        appendDetailLine(sb, ShellI18nHelper.ipmiNumber(), row.getNumber());
        appendDetailLine(sb, I18nHelper.type(), row.getType());
        appendDetailLine(sb, i18n("shell.ipmi.entity"), row.getEntity());
        appendDetailLine(sb, ShellI18nHelper.ipmiReading(), row.getReading());
        appendDetailLine(sb, ShellI18nHelper.ipmiThreshold(), row.getThreshold());
        appendDetailLine(sb, I18nHelper.status(), row.getStatus());
        appendDetailLine(sb, i18n("shell.ipmi.problem"), row.getProblem());
        Sensor sensor = row.getSensor();
        if (sensor != null) {
            if (sensor.states() != null && !sensor.states().isEmpty()) {
                appendDetailLine(sb, ShellI18nHelper.ipmiStates(), String.join(", ", sensor.states()));
            }
            if (sensor.rawReading().isPresent()) {
                appendDetailLine(sb, ShellI18nHelper.ipmiRawReading(),
                        String.format("0x%02X", sensor.rawReading().getAsInt()));
            }
        }
        MessageBox.info(sb.toString(), this.getWindow());
    }

    /**
     * 查看 FRU 详情
     *
     * @param event 事件
     */
    @FXML
    private void fruDetail(MouseEvent event) {
        if (this.fruTable == null) {
            return;
        }
        IpmiFruRow row = this.fruTable.getSelectionModel().getSelectedItem();
        if (row == null && !this.fruTable.getItems().isEmpty()) {
            row = this.fruTable.getItems().get(0);
        }
        if (row != null) {
            showFruDetail(row);
        }
    }

    /**
     * 显示 FRU 详情
     *
     * @param row FRU 行
     */
    private void showFruDetail(IpmiFruRow row) {
        StringBuilder sb = new StringBuilder();
        sb.append(ShellI18nHelper.ipmiFruDetail()).append("\n\n");
        appendDetailLine(sb, "ID", row.getId());
        appendDetailLine(sb, I18nHelper.name(), row.getName());
        appendDetailLine(sb, i18n("shell.ipmi.entity"), row.getEntity());
        appendDetailLine(sb, i18n("base.vendor"), row.getVendor());
        appendDetailLine(sb, i18n("base.model"), row.getModel());
        appendDetailLine(sb, i18n("shell.ipmi.serialNumber"), row.getSerialNumber());
        appendDetailLine(sb, i18n("shell.ipmi.partNumber"), row.getPartNumber());
        Fru fru = row.getFru();
        if (fru != null) {
            fru.product().ifPresent(product -> {
                sb.append('\n').append('[').append(ShellI18nHelper.ipmiFruProduct()).append("]\n");
                appendDetailLine(sb, i18n("base.vendor"), value(product.getManufacturerName()));
                appendDetailLine(sb, I18nHelper.name(), value(product.getProductName()));
                appendDetailLine(sb, i18n("base.model"), value(product.getProductModelNumber()));
                appendDetailLine(sb, i18n("base.version"), value(product.getProductVersion()));
                appendDetailLine(sb, i18n("shell.ipmi.serialNumber"), value(product.getProductSerialNumber()));
                appendDetailLine(sb, ShellI18nHelper.ipmiAssetTag(), value(product.getAssetTag()));
            });
            fru.board().ifPresent(board -> {
                sb.append('\n').append('[').append(ShellI18nHelper.ipmiFruBoard()).append("]\n");
                appendDetailLine(sb, i18n("base.vendor"), value(board.getBoardManufacturer()));
                appendDetailLine(sb, I18nHelper.name(), value(board.getBoardProductName()));
                appendDetailLine(sb, i18n("shell.ipmi.serialNumber"), value(board.getBoardSerialNumber()));
                appendDetailLine(sb, i18n("shell.ipmi.partNumber"), value(board.getBoardPartNumber()));
                appendDetailLine(sb, ShellI18nHelper.ipmiMfgDate(), formatDate(board.getMfgDate()));
            });
            fru.chassis().ifPresent(chassis -> {
                sb.append('\n').append('[').append(ShellI18nHelper.ipmiFruChassis()).append("]\n");
                appendDetailLine(sb, I18nHelper.type(), chassis.getChassisType() == null
                        ? "-" : chassis.getChassisType().name());
                appendDetailLine(sb, i18n("shell.ipmi.partNumber"), value(chassis.getChassisPartNumber()));
                appendDetailLine(sb, i18n("shell.ipmi.serialNumber"), value(chassis.getChassisSerialNumber()));
            });
            if (!fru.problems().isEmpty()) {
                sb.append('\n').append('[').append(i18n("shell.ipmi.problem")).append("]\n");
                for (String problem : fru.problems()) {
                    sb.append("- ").append(problem).append('\n');
                }
            }
        }
        MessageBox.info(sb.toString(), this.getWindow());
    }

    /**
     * 追加详情行
     *
     * @param sb    缓冲区
     * @param label 标签
     * @param value 值
     */
    private static void appendDetailLine(StringBuilder sb, String label, String value) {
        sb.append(label).append(": ").append(value == null || value.isBlank() ? "-" : value).append('\n');
    }

    /**
     * 格式化日期
     *
     * @param date 日期
     * @return 文本
     */
    private static String formatDate(Date date) {
        return date == null ? "-" : new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    /**
     * 复制所选 FRU
     *
     * @param event 事件
     */
    @FXML
    private void copyFru(MouseEvent event) {
        if (this.fruTable == null) {
            return;
        }
        IpmiFruRow row = this.fruTable.getSelectionModel().getSelectedItem();
        if (row == null) {
            return;
        }
        ClipboardUtil.setStringAndTip(String.join("\t", row.getId(), row.getName(), row.getEntity(),
                row.getVendor(), row.getModel(), row.getSerialNumber(), row.getPartNumber()));
    }

    /**
     * 导出 FRU CSV
     *
     * @param event 事件
     */
    @FXML
    private void exportFru(MouseEvent event) {
        try {
            StringBuilder csv = new StringBuilder();
            csv.append(csvLine(i18n("base.id"), i18n("base.name"), i18n("shell.ipmi.entity"),
                    i18n("base.vendor"), i18n("base.model"), i18n("shell.ipmi.serialNumber"),
                    i18n("shell.ipmi.partNumber")));
            for (IpmiFruRow row : this.fruRows) {
                csv.append(csvLine(row.getId(), row.getName(), row.getEntity(), row.getVendor(),
                        row.getModel(), row.getSerialNumber(), row.getPartNumber()));
            }
            this.saveCsv("ipmi-fru.csv", csv.toString());
        } catch (Throwable ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 复制所选事件日志
     *
     * @param event 事件
     */
    @FXML
    private void copySel(MouseEvent event) {
        if (this.selTable == null) {
            return;
        }
        IpmiSelRow row = this.selTable.getSelectionModel().getSelectedItem();
        if (row == null) {
            return;
        }
        ClipboardUtil.setStringAndTip(String.join("\t", row.getId(), row.getTime(), row.getType(),
                row.getSensor(), row.getDirection(), row.getDescription()));
    }

    /**
     * 导出事件日志 CSV（按当前筛选结果）
     *
     * @param event 事件
     */
    @FXML
    private void exportSel(MouseEvent event) {
        try {
            StringBuilder csv = new StringBuilder();
            csv.append(csvLine(i18n("base.id"), i18n("base.time"), i18n("base.type"),
                    i18n("shell.ipmi.sensor"), i18n("shell.ipmi.direction"), i18n("shell.ipmi.description")));
            List<IpmiSelRow> rows = this.selTable == null ? this.selRows : this.selTable.getItems();
            for (IpmiSelRow row : rows) {
                csv.append(csvLine(row.getId(), row.getTime(), row.getType(), row.getSensor(),
                        row.getDirection(), row.getDescription()));
            }
            this.saveCsv("ipmi-sel.csv", csv.toString());
        } catch (Throwable ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 清空 SEL
     *
     * @param event 事件
     */
    @FXML
    private void clearSel(MouseEvent event) {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.ipmiConfirmClearSel(), this.getWindow())) {
            return;
        }
        this.refreshing.set(true);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                current.clearSel();
                this.refreshData(false);
                FXUtil.runWait(() -> MessageBox.okToast(ShellI18nHelper.ipmiSelCleared(), this.getWindow()));
            } catch (Throwable ex) {
                this.showIpmiOperationFailure(ex);
            } finally {
                this.refreshing.set(false);
            }
        });
    }

    /**
     * 导出巡检报告（HTML）
     *
     * @param event 事件
     */
    @FXML
    private void exportReport(MouseEvent event) {
        try {
            ShellConnect connect = this.client == null ? null : this.client.getShellConnect();
            String host = connect == null ? "ipmi" : value(connect.getHost());
            String safeHost = host.replaceAll("[^A-Za-z0-9._-]", "_");
            String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now());
            File file = FXChooserHelper.save(I18nHelper.saveFile(),
                    "ipmi-report-" + safeHost + "-" + timestamp + ".html",
                    FXChooserHelper.htmlExtensionFilter(), this.getWindow());
            if (file == null) {
                return;
            }
            FileUtil.writeUtf8String(this.buildReportHtml(connect), file);
            MessageBox.okToast(ShellI18nHelper.ipmiReportExported(), this.getWindow());
        } catch (Throwable ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 构建巡检报告 HTML
     *
     * @param connect 连接
     * @return HTML 文本
     */
    private String buildReportHtml(ShellConnect connect) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>IPMI Report</title>")
                .append("<style>body{font-family:Arial,'Microsoft YaHei',sans-serif;margin:24px;color:#222}")
                .append("h1{font-size:20px}h2{font-size:15px;margin-top:22px;border-bottom:1px solid #ccc;padding-bottom:4px}")
                .append("table{border-collapse:collapse;width:100%;font-size:12px;margin-top:8px}")
                .append("th,td{border:1px solid #ddd;padding:4px 6px;text-align:left}th{background:#f5f5f5}")
                .append(".kv td:first-child{width:220px;color:#666}</style></head><body>");
        sb.append("<h1>IPMI Report</h1><table class=\"kv\">");
        appendHtmlRow(sb, i18n("shell.ipmi.reportHost"),
                connect == null ? "-" : value(connect.getName()) + " [" + value(connect.getHost()) + "]");
        appendHtmlRow(sb, i18n("shell.ipmi.reportGenerated"), TIME_FORMATTER.format(Instant.now()));
        sb.append("</table>");

        // 设备信息
        sb.append("<h2>").append(escapeHtml(i18n("shell.ipmi.device"))).append("</h2><table class=\"kv\">");
        DeviceId device = this.lastDevice;
        if (device == null) {
            appendHtmlRow(sb, "-", i18n("shell.ipmi.noData"));
        } else {
            appendHtmlRow(sb, i18n("shell.ipmi.deviceId"), String.format("0x%02X", device.id()));
            appendHtmlRow(sb, i18n("shell.ipmi.firmware"), value(device.firmwareRevision()));
            appendHtmlRow(sb, i18n("shell.ipmi.auxFirmware"), hexBytes(device.auxiliaryFirmwareRevision()));
            appendHtmlRow(sb, i18n("shell.ipmi.ipmiVersion"), value(device.ipmiVersion()));
            appendHtmlRow(sb, i18n("shell.ipmi.manufacturerId"), String.format("0x%04X", device.manufacturerId()));
            appendHtmlRow(sb, i18n("shell.ipmi.productId"), String.format("0x%04X", device.productId()));
        }
        sb.append("</table>");

        // 机箱状态
        sb.append("<h2>").append(escapeHtml(i18n("shell.ipmi.chassis"))).append("</h2><table class=\"kv\">");
        ChassisStatus chassis = this.lastChassis;
        if (chassis == null) {
            appendHtmlRow(sb, "-", i18n("shell.ipmi.noData"));
        } else {
            appendHtmlRow(sb, i18n("shell.ipmi.powerState"),
                    chassis.powerOn() ? ShellI18nHelper.ipmiPoweredOn() : ShellI18nHelper.ipmiPoweredOff());
            appendHtmlRow(sb, i18n("shell.ipmi.restorePolicy"),
                    chassis.powerRestorePolicy() == null ? "-" : chassis.powerRestorePolicy().name());
            appendHtmlRow(sb, i18n("shell.ipmi.lastPowerEvent"),
                    chassis.lastPowerEvents() == null || chassis.lastPowerEvents().isEmpty() ? "-"
                            : chassis.lastPowerEvents().stream().map(Enum::name).collect(Collectors.joining(", ")));
            List<String> faults = faults(chassis);
            appendHtmlRow(sb, i18n("shell.ipmi.faults"),
                    faults.isEmpty() ? ShellI18nHelper.ipmiNoFault() : String.join(", ", faults));
            appendHtmlRow(sb, i18n("shell.ipmi.identifyState"),
                    chassis.identifyState().map(Enum::name).orElse("-"));
            appendHtmlRow(sb, i18n("shell.ipmi.poh"),
                    this.lastPoh == null ? ShellI18nHelper.ipmiUnsupported() : this.lastPoh.formatText());
            appendHtmlRow(sb, i18n("shell.ipmi.restartCause"),
                    this.lastRestartCause == null ? ShellI18nHelper.ipmiUnsupported() : this.lastRestartCause);
            appendHtmlRow(sb, i18n("shell.ipmi.bmcTime"),
                    this.lastSelTime == null ? "-" : TIME_FORMATTER.format(this.lastSelTime));
        }
        sb.append("</table>");

        // 传感器
        sb.append("<h2>").append(escapeHtml(i18n("shell.ipmi.sensors"))).append("</h2>");
        List<String[]> sensorData = new ArrayList<>();
        for (IpmiSensorRow row : this.sensorRows) {
            sensorData.add(new String[]{row.getNumber(), row.getName(), row.getType(), row.getEntity(),
                    row.getReading(), row.getThreshold(), row.getStatus(), row.getProblem()});
        }
        appendHtmlTable(sb, new String[]{i18n("shell.ipmi.number"), i18n("base.name"), i18n("base.type"),
                i18n("shell.ipmi.entity"), i18n("shell.ipmi.reading"), i18n("shell.ipmi.threshold"),
                i18n("base.status"), i18n("shell.ipmi.problem")}, sensorData);

        // FRU
        sb.append("<h2>").append(escapeHtml(i18n("shell.ipmi.fru"))).append("</h2>");
        List<String[]> fruData = new ArrayList<>();
        for (IpmiFruRow row : this.fruRows) {
            fruData.add(new String[]{row.getId(), row.getName(), row.getEntity(), row.getVendor(),
                    row.getModel(), row.getSerialNumber(), row.getPartNumber()});
        }
        appendHtmlTable(sb, new String[]{i18n("base.id"), i18n("base.name"), i18n("shell.ipmi.entity"),
                i18n("base.vendor"), i18n("base.model"), i18n("shell.ipmi.serialNumber"),
                i18n("shell.ipmi.partNumber")}, fruData);

        // 事件日志
        sb.append("<h2>").append(escapeHtml(i18n("shell.ipmi.sel"))).append("</h2>");
        List<String[]> selData = new ArrayList<>();
        for (IpmiSelRow row : this.selRows) {
            selData.add(new String[]{row.getId(), row.getTime(), row.getType(), row.getSensor(),
                    row.getDirection(), row.getDescription()});
        }
        appendHtmlTable(sb, new String[]{i18n("base.id"), i18n("base.time"), i18n("base.type"),
                i18n("shell.ipmi.sensor"), i18n("shell.ipmi.direction"), i18n("shell.ipmi.description")}, selData);
        sb.append("</body></html>");
        return sb.toString();
    }

    /**
     * 追加 HTML 键值行
     *
     * @param sb    缓冲区
     * @param key   键
     * @param value 值
     */
    private static void appendHtmlRow(StringBuilder sb, String key, String value) {
        sb.append("<tr><td>").append(escapeHtml(key)).append("</td><td>")
                .append(escapeHtml(value == null ? "-" : value)).append("</td></tr>");
    }

    /**
     * 追加 HTML 表格
     *
     * @param sb      缓冲区
     * @param headers 表头
     * @param rows    数据行
     */
    private static void appendHtmlTable(StringBuilder sb, String[] headers, List<String[]> rows) {
        sb.append("<table><thead><tr>");
        for (String header : headers) {
            sb.append("<th>").append(escapeHtml(header)).append("</th>");
        }
        sb.append("</tr></thead><tbody>");
        if (rows.isEmpty()) {
            sb.append("<tr><td colspan=\"").append(headers.length).append("\">")
                    .append(escapeHtml(ShellI18nHelper.ipmiNoData())).append("</td></tr>");
        } else {
            for (String[] row : rows) {
                sb.append("<tr>");
                for (String cell : row) {
                    sb.append("<td>").append(escapeHtml(cell == null || cell.isBlank() ? "-" : cell)).append("</td>");
                }
                sb.append("</tr>");
            }
        }
        sb.append("</tbody></table>");
    }

    /**
     * HTML 转义
     *
     * @param text 文本
     * @return 转义文本
     */
    private static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    /**
     * 保存 CSV 文件
     *
     * @param defaultName 默认文件名
     * @param csv         内容
     * @throws Exception 异常
     */
    private void saveCsv(String defaultName, String csv) throws Exception {
        File file = FXChooserHelper.save(I18nHelper.saveFile(), defaultName,
                FXChooserHelper.csvExtensionFilter(), this.getWindow());
        if (file == null) {
            return;
        }
        // 带 BOM 便于 Excel 正确识别 UTF-8
        FileUtil.writeUtf8String("\uFEFF" + csv, file);
        MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
    }

    /**
     * 构建 CSV 行
     *
     * @param cells 字段
     * @return CSV 行
     */
    private static String csvLine(String... cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(csvCell(cells[i]));
        }
        return sb.append('\n').toString();
    }

    /**
     * 转义 CSV 字段
     *
     * @param value 字段值
     * @return 转义后文本
     */
    private static String csvCell(String value) {
        String text = value == null ? "" : value;
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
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
        final String commandText = text.trim();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                RawResponse response = current.raw(netFn, command, data);
                String formatted = ShellIpmiFormatter.formatRaw(response);
                FXUtil.runWait(() -> {
                    this.rawResult.setText(formatted);
                    this.addRawHistory(commandText);
                });
            } catch (Throwable ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 从本地存储加载原始命令历史（按当前连接隔离）
     */
    private void loadRawHistory() {
        List<String> commands;
        try {
            commands = ShellIpmiRawHistoryStore.INSTANCE.loadCommands(this.rawHistoryIid());
        } catch (Exception ex) {
            JulLog.warn("load IPMI raw history failed", ex);
            commands = Collections.emptyList();
        }
        this.rawHistory.clear();
        this.rawHistory.addAll(commands);
        if (this.rawHistoryCombo != null) {
            this.rawHistoryCombo.getItems().setAll(this.rawHistory);
        }
    }

    /**
     * 获取原始命令历史的作用域（当前连接id）
     *
     * @return 连接id，未关联连接时返回空串
     */
    private String rawHistoryIid() {
        ShellIpmiClient current = this.client;
        ShellConnect connect = current == null ? null : current.getShellConnect();
        if (connect == null || connect.getId() == null) {
            return "";
        }
        return connect.getId();
    }

    /**
     * 追加原始命令历史
     *
     * @param command 命令文本
     */
    private void addRawHistory(String command) {
        if (command == null || command.isBlank()) {
            return;
        }
        try {
            ShellIpmiRawHistoryStore.INSTANCE.saveCommand(this.rawHistoryIid(), command);
        } catch (Exception ex) {
            JulLog.warn("save IPMI raw history failed", ex);
        }
        this.rawHistory.remove(command);
        this.rawHistory.addFirst(command);
        while (this.rawHistory.size() > ShellIpmiRawHistoryStore.MAX_SIZE) {
            this.rawHistory.removeLast();
        }
        if (this.rawHistoryCombo != null) {
            this.rawHistoryCombo.getItems().setAll(this.rawHistory);
        }
        // 旧实现：仅内存保存，最多 10 条且重启丢失
        // if (command == null || command.isBlank()) {
        //     return;
        // }
        // this.rawHistory.remove(command);
        // this.rawHistory.addFirst(command);
        // while (this.rawHistory.size() > MAX_RAW_HISTORY) {
        //     this.rawHistory.removeLast();
        // }
        // if (this.rawHistoryCombo != null) {
        //     this.rawHistoryCombo.getItems().setAll(this.rawHistory);
        // }
    }

    /**
     * 复制原始命令结果
     *
     * @param event 事件
     */
    @FXML
    private void copyRawResult(MouseEvent event) {
        if (this.rawResult == null) {
            return;
        }
        String text = this.rawResult.getText();
        if (text == null || text.isBlank()) {
            return;
        }
        ClipboardUtil.setStringAndTip(text);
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
        // 严格校验 1~2 位十六进制，拒绝 +1/-1 等 Integer.parseInt 可接受的格式
        if (hex.isEmpty() || !hex.matches("[0-9a-fA-F]{1,2}")) {
            throw new IllegalArgumentException(value);
        }
        return Integer.parseInt(hex, 16);
    }

    /**
     * 转换启动设备显示文本
     *
     * @param device 启动设备
     * @return 文本
     */
    private static String bootDeviceLabel(IpmiBootDevice device) {
        if (device == null) {
            return ShellI18nHelper.ipmiBootDeviceNone();
        }
        return switch (device) {
            case HDD -> ShellI18nHelper.ipmiBootDeviceHdd();
            case PXE -> ShellI18nHelper.ipmiBootDevicePxe();
            case CDROM -> ShellI18nHelper.ipmiBootDeviceCdrom();
            case BIOS -> ShellI18nHelper.ipmiBootDeviceBios();
            default -> ShellI18nHelper.ipmiBootDeviceNone();
        };
    }

    /**
     * 读取国际化文本
     *
     * @param key 键
     * @return 文本
     */
    private static String i18n(String key) {
        return I18nResourceBundle.i18nString(key);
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

    /**
     * 把 BMC 操作的 completion code 失败转为可读提示；非 completion code 异常返回 null（仍走异常弹窗）
     *
     * @param ex 异常
     * @return 友好提示，非 completion code 失败返回 null
     */
    static String ipmiFailureMessage(Throwable ex) {
        if (ex == null) {
            return null;
        }
        String msg = message(ex);
        String lower = msg.toLowerCase(Locale.ROOT);
        if (!lower.contains("completion code")) {
            return null;
        }
        String hint = ShellI18nHelper.ipmiOperationFailed(msg);
        if (lower.contains("0xcc")) {
            hint = hint + "\n" + ShellI18nHelper.ipmiInvalidDataHint();
        }
        return hint;
    }

    /**
     * 展示 BMC 操作失败提示：completion code 失败显示可读文案，避免直接弹出堆栈；其它异常保留异常弹窗
     *
     * @param ex 异常
     */
    private void showIpmiOperationFailure(Throwable ex) {
        String hint = ipmiFailureMessage(ex);
        if (hint != null) {
            MessageBox.warn(hint, this.getWindow());
            return;
        }
        MessageBox.exception(ex, this.getWindow());
    }
}
