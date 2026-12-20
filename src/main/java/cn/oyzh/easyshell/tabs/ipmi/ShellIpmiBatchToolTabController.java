package cn.oyzh.easyshell.tabs.ipmi;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.connect.ShellConnectMultiSelectTextField;
import cn.oyzh.easyshell.ipmi.IpmiBatchAction;
import cn.oyzh.easyshell.ipmi.IpmiBatchResult;
import cn.oyzh.easyshell.ipmi.IpmiBatchService;
import cn.oyzh.easyshell.module.ModuleLease;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controller.SubStageController;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 工具箱 IPMI 批量操作标签页业务：选择目标 IPMI 连接（多选下拉复选框）并批量刷新状态或执行电源操作。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellIpmiBatchToolTabController extends SubStageController {

    /**
     * 批量操作类型顺序（与下拉框一致）
     */
    private static final IpmiBatchAction[] ACTIONS = {
            IpmiBatchAction.REFRESH_STATUS, IpmiBatchAction.POWER_ON, IpmiBatchAction.SOFT_SHUTDOWN,
            IpmiBatchAction.POWER_OFF, IpmiBatchAction.POWER_CYCLE, IpmiBatchAction.HARD_RESET
    };

    /**
     * 操作下拉框
     */
    @FXML
    private FXComboBox<String> actionCombo;

    /**
     * 目标连接多选输入框
     */
    @FXML
    private ShellConnectMultiSelectTextField targetField;

    /**
     * 已选数量标签
     */
    @FXML
    private FXLabel targetCountLabel;

    /**
     * 执行结果
     */
    @FXML
    private FXTextArea resultArea;

    /**
     * 执行按钮
     */
    @FXML
    private FXButton runButton;

    /**
     * 结果摘要
     */
    @FXML
    private FXLabel summaryLabel;

    /**
     * 所属标签页
     */
    private ShellIpmiBatchToolTab toolTab;

    /**
     * 模块租约
     */
    private ModuleLease moduleLease;

    /**
     * 控件是否已初始化
     */
    private boolean initialized;

    /**
     * 正在执行标志
     */
    private volatile boolean running;

    /**
     * 标签页窗口是否已关闭（执行中关闭时停止处理后续主机且不再更新界面/弹窗）
     */
    private volatile boolean closed;

    /**
     * 设置所属标签页
     *
     * @param toolTab 标签页
     */
    public void setToolTab(ShellIpmiBatchToolTab toolTab) {
        this.toolTab = toolTab;
    }

    /**
     * 设置模块租约
     *
     * @param moduleLease 模块租约
     */
    public void setModuleLease(ModuleLease moduleLease) {
        this.moduleLease = moduleLease;
    }

    /**
     * 初始化控件
     */
    private void initControls() {
        if (this.initialized) {
            return;
        }
        this.initialized = true;
        if (this.actionCombo != null && this.actionCombo.getItems().isEmpty()) {
            this.actionCombo.addItems(List.of(
                    ShellI18nHelper.ipmiBatchRefresh(),
                    ShellI18nHelper.ipmiBatchPowerOn(),
                    ShellI18nHelper.ipmiBatchSoftShutdown(),
                    ShellI18nHelper.ipmiBatchPowerOff(),
                    ShellI18nHelper.ipmiBatchPowerCycle(),
                    ShellI18nHelper.ipmiBatchHardReset()));
            this.actionCombo.getSelectionModel().select(0);
        }
        if (this.targetField != null) {
            this.targetField.setSelectedChanged(selected -> this.updateTargetCount());
        }
    }

    /**
     * 加载目标 IPMI 连接（参考连接存储的类型过滤方案）
     */
    private void loadTargets() {
        List<ShellConnect> connects = ShellConnectStore.INSTANCE.loadIpmiType();
        if (connects == null) {
            connects = new ArrayList<>();
        } else {
            connects = new ArrayList<>(connects);
        }
        connects.sort(Comparator.comparing(connect -> connect.getName() == null ? "" : connect.getName()));
        if (this.targetField == null) {
            return;
        }
        this.targetField.setItems(connects);
        // 仅保留仍然存在的已选连接：连接被删除后重新打开窗口不残留失效项
        this.targetField.setSelectedItems(retainExistingSelected(connects, this.targetField.getSelectedItems()));
        this.updateTargetCount();
    }

    /**
     * 从已选连接中筛出仍存在于可选列表的连接（按 ID 对齐最新的连接对象）
     *
     * @param available 可选连接（含最新数据）
     * @param selected  原已选连接
     * @return 仍存在的已选连接，按可选列表顺序
     */
    static List<ShellConnect> retainExistingSelected(List<ShellConnect> available, List<ShellConnect> selected) {
        List<ShellConnect> retained = new ArrayList<>();
        if (available == null || selected == null || selected.isEmpty()) {
            return retained;
        }
        Set<String> selectedIds = new HashSet<>();
        for (ShellConnect item : selected) {
            if (item != null && item.getId() != null) {
                selectedIds.add(item.getId());
            }
        }
        if (selectedIds.isEmpty()) {
            return retained;
        }
        for (ShellConnect candidate : available) {
            if (candidate != null && candidate.getId() != null && selectedIds.contains(candidate.getId())) {
                retained.add(candidate);
            }
        }
        return retained;
    }

    /**
     * 更新已选数量提示
     */
    private void updateTargetCount() {
        if (this.targetCountLabel == null) {
            return;
        }
        int count = this.targetField == null ? 0 : this.targetField.getSelectedItems().size();
        this.targetCountLabel.setText(ShellI18nHelper.ipmiBatchSelected(count));
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.closed = false;
        // 上次执行中关闭窗口时可能跳过了按钮恢复，重新显示时兜底复原
        if (this.runButton != null && !this.running) {
            this.runButton.setDisable(false);
        }
        this.initControls();
        this.loadTargets();
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        // 先标记关闭：后台批量执行据此停止处理剩余主机，且不再更新控件或弹提示
        this.closed = true;
        try {
            super.onWindowHidden(event);
        } finally {
            ModuleLease lease = this.moduleLease;
            this.moduleLease = null;
            if (lease != null) {
                lease.close();
            }
        }
    }

    /**
     * 执行批量操作
     */
    @FXML
    private void run() {
        if (this.running) {
            return;
        }
        List<ShellConnect> selected = this.targetField == null ? List.of() : this.targetField.getSelectedItems();
        if (selected.isEmpty()) {
            MessageBox.warn(ShellI18nHelper.ipmiBatchNoTarget(), this.getWindow());
            return;
        }
        int actionIndex = 0;
        String actionLabel = ShellI18nHelper.ipmiBatchRefresh();
        if (this.actionCombo != null) {
            int selectedIndex = this.actionCombo.getSelectionModel().getSelectedIndex();
            actionIndex = Math.max(0, Math.min(ACTIONS.length - 1, selectedIndex));
            String selectedItem = this.actionCombo.getSelectionModel().getSelectedItem();
            if (selectedItem != null && !selectedItem.isBlank()) {
                actionLabel = selectedItem;
            }
        }
        IpmiBatchAction action = ACTIONS[actionIndex];
        if (action.isPowerAction() && !MessageBox.confirm(
                ShellI18nHelper.ipmiBatchConfirm(selected.size(), actionLabel), this.getWindow())) {
            return;
        }
        this.running = true;
        if (this.runButton != null) {
            this.runButton.setDisable(true);
        }
        if (this.resultArea != null) {
            this.resultArea.clear();
        }
        if (this.summaryLabel != null) {
            this.summaryLabel.setText(ShellI18nHelper.ipmiBatchRunning());
        }
        List<ShellConnect> batchTargets = new ArrayList<>(selected);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                List<IpmiBatchResult> results = IpmiBatchService.executeBatch(batchTargets, action,
                        () -> this.closed, result -> {
                            String line = String.format(Locale.ROOT, "[%s] %s: %s (%dms)%n",
                                    result.isSuccess() ? "OK" : "FAIL",
                                    result.getName(), result.getMessage(), result.getElapsedMs());
                            FXUtil.runWait(() -> {
                                if (this.closed || this.resultArea == null) {
                                    return;
                                }
                                this.resultArea.appendText(line);
                            });
                        });
                if (this.closed) {
                    JulLog.info("IPMI batch tool tab closed, skip summary; executed=" + results.size());
                    return;
                }
                long success = results.stream().filter(IpmiBatchResult::isSuccess).count();
                long failed = results.size() - success;
                String summary = ShellI18nHelper.ipmiBatchSummary(success, failed);
                FXUtil.runWait(() -> {
                    if (this.closed) {
                        return;
                    }
                    if (this.summaryLabel != null) {
                        this.summaryLabel.setText(summary);
                    }
                    if (failed > 0) {
                        MessageBox.warn(summary, this.getWindow());
                    } else {
                        MessageBox.okToast(summary, this.getWindow());
                    }
                });
            } catch (Throwable ex) {
                JulLog.warn("IPMI batch tool operation error: {}", ex.getMessage());
                if (!this.closed) {
                    FXUtil.runWait(() -> {
                        if (!this.closed) {
                            MessageBox.exception(ex, this.getWindow());
                        }
                    });
                }
            } finally {
                this.running = false;
                FXUtil.runWait(() -> {
                    if (!this.closed && this.runButton != null) {
                        this.runButton.setDisable(false);
                    }
                });
            }
        });
    }
}
