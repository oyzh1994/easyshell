package cn.oyzh.easyshell.controller.connect.ipmi;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ResourceUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.ipmi.IpmiDiscoveredDevice;
import cn.oyzh.easyshell.ipmi.IpmiLanDiscovery;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.input.MouseEvent;
import javafx.stage.Modality;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * IPMI 局域网发现窗口：通过 RMCP 认证能力探测扫描局域网内的 IPMI BMC，
 * 选择设备后回填主机地址与端口。
 *
 * @author oyzh
 * @since 2026-12-18
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/ipmi/shellIpmiDiscovery.fxml"
)
/**
 * Ipmi Discovery 控制器。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellIpmiDiscoveryController extends StageController {

    /**
     * 扫描目标输入框
     */
    @FXML
    private ClearableTextField targetField;

    /**
     * 端口输入框
     */
    @FXML
    private NumberTextField portField;

    /**
     * 超时输入框
     */
    @FXML
    private NumberTextField timeoutField;

    /**
     * 扫描按钮
     */
    @FXML
    private FXButton scanButton;

    /**
     * 状态标签
     */
    @FXML
    private FXLabel statusLabel;

    /**
     * 发现设备表格
     */
    @FXML
    private FXTableView<IpmiDiscoveredDevice> deviceTable;

    /**
     * 选中回调
     */
    private BiConsumer<String, Integer> selector;

    /**
     * 正在扫描标志
     */
    private boolean scanning;

    /**
     * 窗口关闭标志
     */
    private boolean closed;

    /**
     * 打开局域网发现窗口
     *
     * @param owner    父窗口
     * @param onSelect 选中设备回调（host, port）
     */
    public static void open(Window owner, BiConsumer<String, Integer> onSelect) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellIpmiDiscoveryController.class, owner);
            if (adapter == null) {
                return;
            }
            adapter.setProp("onSelect", onSelect);
            adapter.showAndWait();
        } catch (Exception ex) {
            JulLog.warn("open IPMI discovery window failed: {}", ex.getMessage());
            MessageBox.exception(ex, owner);
        }
    }

    /**
     * 初始化控件
     */
    private void initControls() {
        if (this.targetField != null && this.targetField.getTextTrim().isEmpty()) {
            this.targetField.setText(IpmiLanDiscovery.suggestLocalTarget());
        }
        if (this.portField != null) {
            this.portField.setValue(IpmiLanDiscovery.DEFAULT_PORT);
        }
        if (this.timeoutField != null) {
            this.timeoutField.setValue(IpmiLanDiscovery.DEFAULT_TIMEOUT_MS);
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.closed = false;
        this.applyStyle();
        this.initControls();
        Object prop = this.getProp("onSelect");
        if (prop instanceof BiConsumer<?, ?> consumer) {
            @SuppressWarnings("unchecked")
            BiConsumer<String, Integer> callback = (BiConsumer<String, Integer>) consumer;
            this.selector = callback;
        }
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        this.closed = true;
        super.onWindowHidden(event);
    }

    /**
     * 开始扫描
     *
     * @param event 事件
     */
    @FXML
    private void scan(MouseEvent event) {
        if (this.scanning) {
            return;
        }
        String target = this.targetField == null ? "" : this.targetField.getTextTrim();
        if (target.isEmpty()) {
            MessageBox.warn(I18nHelper.contentCanNotEmpty(), this.getWindow());
            return;
        }
        int port = this.portField == null ? IpmiLanDiscovery.DEFAULT_PORT : this.portField.getIntValue();
        if (port <= 0 || port > 65535) {
            port = IpmiLanDiscovery.DEFAULT_PORT;
        }
        int timeout = this.timeoutField == null ? IpmiLanDiscovery.DEFAULT_TIMEOUT_MS : this.timeoutField.getIntValue();
        timeout = Math.max(200, Math.min(timeout <= 0 ? IpmiLanDiscovery.DEFAULT_TIMEOUT_MS : timeout, 5000));
        final int scanPort = port;
        final int scanTimeout = timeout;
        this.scanning = true;
        if (this.scanButton != null) {
            this.scanButton.setDisable(true);
        }
        if (this.statusLabel != null) {
            this.statusLabel.setText(ShellI18nHelper.ipmiDiscoverScanning());
        }
        if (this.deviceTable != null) {
            this.deviceTable.setItem(new ArrayList<>());
        }
        ThreadUtil.start(() -> {
            try {
                List<IpmiDiscoveredDevice> devices = IpmiLanDiscovery.discover(target, scanPort, scanTimeout);
                FXUtil.runWait(() -> {
                    this.scanning = false;
                    if (this.closed) {
                        return;
                    }
                    if (this.deviceTable != null) {
                        this.deviceTable.setItem(new ArrayList<>(devices));
                    }
                    if (this.statusLabel != null) {
                        this.statusLabel.setText(devices.isEmpty()
                                ? ShellI18nHelper.ipmiDiscoverEmpty()
                                : ShellI18nHelper.ipmiDiscoverSummary(devices.size()));
                    }
                    if (this.scanButton != null) {
                        this.scanButton.setDisable(false);
                    }
                });
            } catch (Throwable ex) {
                JulLog.warn("IPMI discovery error: {}", ex.getMessage());
                String message = ex.getMessage() == null || ex.getMessage().isBlank()
                        ? ex.getClass().getSimpleName() : ex.getMessage();
                FXUtil.runWait(() -> {
                    this.scanning = false;
                    if (this.closed) {
                        return;
                    }
                    if (this.statusLabel != null) {
                        this.statusLabel.setText(message);
                    }
                    if (this.scanButton != null) {
                        this.scanButton.setDisable(false);
                    }
                });
            }
        });
    }

    /**
     * 使用选中设备
     *
     * @param event 事件
     */
    @FXML
    private void useSelected(MouseEvent event) {
        IpmiDiscoveredDevice device = this.deviceTable == null
                ? null : this.deviceTable.getSelectionModel().getSelectedItem();
        if (device == null) {
            MessageBox.warn(ShellI18nHelper.ipmiDiscoverSelect(), this.getWindow());
            return;
        }
        if (this.selector != null) {
            this.selector.accept(device.getHost(), device.getPort());
        }
        this.closeWindow();
    }

    /**
     * 加载 IPMI 样式表
     */
    private void applyStyle() {
        if (this.getWindow() == null) {
            return;
        }
        Scene scene = this.getWindow().getScene();
        if (scene == null) {
            return;
        }
        java.net.URL css = ResourceUtil.getResource("/css/ipmi/ipmi.css");
        if (css != null && !scene.getStylesheets().contains(css.toExternalForm())) {
            scene.getStylesheets().add(css.toExternalForm());
        }
    }
}
