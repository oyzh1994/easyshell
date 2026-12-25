// package cn.oyzh.easyshell.controller.connect.ipmi;
//
// import cn.oyzh.common.log.JulLog;
// import cn.oyzh.common.util.ResourceUtil;
// import cn.oyzh.easyshell.domain.ShellConnect;
// import cn.oyzh.easyshell.domain.ShellGroup;
// import cn.oyzh.easyshell.ipmi.IpmiBatchAction;
// import cn.oyzh.easyshell.ipmi.IpmiBatchResult;
// import cn.oyzh.easyshell.ipmi.IpmiBatchService;
// import cn.oyzh.easyshell.store.ShellConnectStore;
// import cn.oyzh.easyshell.store.ShellGroupStore;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.plus.FXConst;
// import cn.oyzh.fx.plus.controls.box.FXVBox;
// import cn.oyzh.fx.plus.controls.button.FXButton;
// import cn.oyzh.fx.plus.controls.button.FXCheckBox;
// import cn.oyzh.fx.plus.controls.combo.FXComboBox;
// import cn.oyzh.fx.plus.controls.label.FXLabel;
// import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
// import cn.oyzh.fx.plus.controller.StageController;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.util.FXUtil;
// import cn.oyzh.fx.plus.window.FXStageStyle;
// import cn.oyzh.fx.plus.window.StageAttribute;
// import cn.oyzh.fx.plus.window.StageManager;
// import javafx.fxml.FXML;
// import javafx.scene.Scene;
// import javafx.scene.input.MouseEvent;
// import javafx.stage.Modality;
// import javafx.stage.WindowEvent;
//
// import java.util.ArrayList;
// import java.util.Comparator;
// import java.util.LinkedHashMap;
// import java.util.LinkedHashSet;
// import java.util.List;
// import java.util.Locale;
// import java.util.Map;
// import java.util.Set;
//
// /**
//  * IPMI 多主机批量操作窗口：选择多台已保存的 IPMI 连接，批量刷新状态或执行电源操作。
//  *
//  * @author oyzh
//  * @since 2026-12-18
//  */
// @StageAttribute(
//         stageStyle = FXStageStyle.EXTENDED,
//         modality = Modality.APPLICATION_MODAL,
//         value = FXConst.FXML_PATH + "connect/ipmi/shellIpmiBatch.fxml"
// )
// public class ShellIpmiBatchController extends StageController {
//
//     /**
//      * 批量操作类型顺序（与下拉框一致）
//      */
//     private static final IpmiBatchAction[] ACTIONS = {
//             IpmiBatchAction.REFRESH_STATUS, IpmiBatchAction.POWER_ON, IpmiBatchAction.SOFT_SHUTDOWN,
//             IpmiBatchAction.POWER_OFF, IpmiBatchAction.POWER_CYCLE, IpmiBatchAction.HARD_RESET
//     };
//
//     /**
//      * 操作下拉框
//      */
//     @FXML
//     private FXComboBox<String> actionCombo;
//
//     /**
//      * 分组筛选下拉框
//      */
//     @FXML
//     private FXComboBox<String> groupCombo;
//
//     /**
//      * 全选复选框
//      */
//     @FXML
//     private FXCheckBox selectAllCheck;
//
//     /**
//      * 目标设备容器
//      */
//     @FXML
//     private FXVBox connBox;
//
//     /**
//      * 执行结果
//      */
//     @FXML
//     private FXTextArea resultArea;
//
//     /**
//      * 执行按钮
//      */
//     @FXML
//     private FXButton runButton;
//
//     /**
//      * 结果摘要
//      */
//     @FXML
//     private FXLabel summaryLabel;
//
//     /**
//      * 目标连接复选框
//      */
//     private final List<FXCheckBox> targetBoxes = new ArrayList<>();
//
//     /**
//      * 当前筛选出的目标连接
//      */
//     private final List<ShellConnect> targets = new ArrayList<>();
//
//     /**
//      * 全部已保存的 IPMI 连接
//      */
//     private final List<ShellConnect> allTargets = new ArrayList<>();
//
//     /**
//      * 分组下拉项对应的分组 ID（首项为 null 表示全部分组）
//      */
//     private final List<String> groupIds = new ArrayList<>();
//
//     /**
//      * 控件是否已初始化
//      */
//     private boolean controlsInitialized;
//
//     /**
//      * 正在更新分组下拉框
//      */
//     private boolean updatingGroups;
//
//     /**
//      * 正在执行标志
//      */
//     private volatile boolean running;
//
//     /**
//      * 初始化控件
//      */
//     private void initControls() {
//         if (this.controlsInitialized) {
//             return;
//         }
//         this.controlsInitialized = true;
//         if (this.actionCombo != null && this.actionCombo.getItems().isEmpty()) {
//             this.actionCombo.addItems(List.of(
//                     ShellI18nHelper.ipmiBatchRefresh(),
//                     ShellI18nHelper.ipmiBatchPowerOn(),
//                     ShellI18nHelper.ipmiBatchSoftShutdown(),
//                     ShellI18nHelper.ipmiBatchPowerOff(),
//                     ShellI18nHelper.ipmiBatchPowerCycle(),
//                     ShellI18nHelper.ipmiBatchHardReset()));
//             this.actionCombo.getSelectionModel().select(0);
//         }
//         if (this.groupCombo != null) {
//             this.groupCombo.getSelectionModel().selectedIndexProperty().addListener(
//                     (observable, oldValue, newValue) -> {
//                         if (!this.updatingGroups) {
//                             this.loadTargets();
//                         }
//                     });
//         }
//         if (this.selectAllCheck != null) {
//             this.selectAllCheck.selectedProperty().addListener((observable, oldValue, newValue) -> {
//                 for (FXCheckBox box : this.targetBoxes) {
//                     box.setSelected(Boolean.TRUE.equals(newValue));
//                 }
//             });
//         }
//     }
//
//     @Override
//     public void onWindowShown(WindowEvent event) {
//         super.onWindowShown(event);
//         this.applyStyle();
//         this.initControls();
//         this.loadGroups();
//         this.loadTargets();
//     }
//
//     /**
//      * 加载已保存的 IPMI 连接与分组选项
//      */
//     private void loadGroups() {
//         this.allTargets.clear();
//         this.groupIds.clear();
//         List<ShellConnect> all = ShellConnectStore.INSTANCE.load();
//         if (all != null) {
//             for (ShellConnect connect : all) {
//                 if (connect != null && connect.isIpmiType()) {
//                     this.allTargets.add(connect);
//                 }
//             }
//         }
//         this.allTargets.sort(Comparator.comparing(
//                 connect -> connect.getName() == null ? "" : connect.getName()));
//         Map<String, String> groupNames = new LinkedHashMap<>();
//         try {
//             List<ShellGroup> groups = ShellGroupStore.INSTANCE.load();
//             if (groups != null) {
//                 for (ShellGroup group : groups) {
//                     if (group != null && group.getGid() != null) {
//                         groupNames.put(group.getGid(),
//                                 group.getName() == null ? group.getGid() : group.getName());
//                     }
//                 }
//             }
//         } catch (Throwable ex) {
//             JulLog.debug("load IPMI groups failed: {}", ex.getMessage());
//         }
//         List<String> labels = new ArrayList<>();
//         this.groupIds.add(null);
//         labels.add(ShellI18nHelper.ipmiBatchAllGroups());
//         Set<String> usedIds = new LinkedHashSet<>();
//         boolean hasUngrouped = false;
//         for (ShellConnect connect : this.allTargets) {
//             String gid = connect.getGroupId();
//             if (gid == null || gid.isBlank()) {
//                 hasUngrouped = true;
//             } else {
//                 usedIds.add(gid);
//             }
//         }
//         for (String gid : usedIds) {
//             this.groupIds.add(gid);
//             labels.add(groupNames.getOrDefault(gid, gid));
//         }
//         if (hasUngrouped) {
//             this.groupIds.add(IpmiBatchService.GROUP_UNGROUPED);
//             labels.add(ShellI18nHelper.ipmiBatchUngrouped());
//         }
//         if (this.groupCombo != null) {
//             this.updatingGroups = true;
//             this.groupCombo.getItems().setAll(labels);
//             this.groupCombo.getSelectionModel().select(0);
//             this.updatingGroups = false;
//         }
//     }
//
//     /**
//      * 加载当前分组下的目标设备列表
//      */
//     private void loadTargets() {
//         this.targetBoxes.clear();
//         this.targets.clear();
//         if (this.connBox != null) {
//             this.connBox.getChildren().clear();
//         }
//         String groupId = null;
//         if (this.groupCombo != null) {
//             int index = this.groupCombo.getSelectionModel().getSelectedIndex();
//             if (index >= 0 && index < this.groupIds.size()) {
//                 groupId = this.groupIds.get(index);
//             }
//         }
//         this.targets.addAll(IpmiBatchService.filterTargets(this.allTargets, groupId));
//         for (ShellConnect connect : this.targets) {
//             String name = connect.getName() == null || connect.getName().isBlank()
//                     ? connect.getId() : connect.getName();
//             FXCheckBox box = new FXCheckBox(name + " (" + connect.getHost() + ")", true);
//             this.targetBoxes.add(box);
//             if (this.connBox != null) {
//                 this.connBox.getChildren().add(box);
//             }
//         }
//         if (this.selectAllCheck != null) {
//             this.selectAllCheck.setSelected(true);
//         }
//     }
//
//     /**
//      * 执行批量操作
//      *
//      * @param event 事件
//      */
//     @FXML
//     private void run(MouseEvent event) {
//         if (this.running) {
//             return;
//         }
//         List<ShellConnect> selected = new ArrayList<>();
//         for (int i = 0; i < this.targetBoxes.size() && i < this.targets.size(); i++) {
//             if (this.targetBoxes.get(i).isSelected()) {
//                 selected.add(this.targets.get(i));
//             }
//         }
//         if (selected.isEmpty()) {
//             MessageBox.warn(ShellI18nHelper.ipmiBatchNoTarget(), this.getWindow());
//             return;
//         }
//         int actionIndex = 0;
//         String actionLabel = ShellI18nHelper.ipmiBatchRefresh();
//         if (this.actionCombo != null) {
//             int selectedIndex = this.actionCombo.getSelectionModel().getSelectedIndex();
//             actionIndex = Math.max(0, Math.min(ACTIONS.length - 1, selectedIndex));
//             String selectedItem = this.actionCombo.getSelectionModel().getSelectedItem();
//             if (selectedItem != null && !selectedItem.isBlank()) {
//                 actionLabel = selectedItem;
//             }
//         }
//         IpmiBatchAction action = ACTIONS[actionIndex];
//         if (action.isPowerAction() && !MessageBox.confirm(
//                 ShellI18nHelper.ipmiBatchConfirm(selected.size(), actionLabel), this.getWindow())) {
//             return;
//         }
//         this.running = true;
//         if (this.runButton != null) {
//             this.runButton.setDisable(true);
//         }
//         if (this.resultArea != null) {
//             this.resultArea.clear();
//         }
//         if (this.summaryLabel != null) {
//             this.summaryLabel.setText(ShellI18nHelper.ipmiBatchRunning());
//         }
//         List<ShellConnect> batchTargets = new ArrayList<>(selected);
//         StageManager.showMask(this.getWindow(), () -> {
//             try {
//                 List<IpmiBatchResult> results = new ArrayList<>();
//                 for (ShellConnect connect : batchTargets) {
//                     IpmiBatchResult result = IpmiBatchService.execute(connect, action, 0);
//                     results.add(result);
//                     String line = String.format(Locale.ROOT, "[%s] %s: %s (%dms)%n",
//                             result.isSuccess() ? "OK" : "FAIL",
//                             result.getName(), result.getMessage(), result.getElapsedMs());
//                     FXUtil.runWait(() -> {
//                         if (this.resultArea != null) {
//                             this.resultArea.appendText(line);
//                         }
//                     });
//                 }
//                 long success = results.stream().filter(IpmiBatchResult::isSuccess).count();
//                 long failed = results.size() - success;
//                 String summary = ShellI18nHelper.ipmiBatchSummary(success, failed);
//                 FXUtil.runWait(() -> {
//                     if (this.summaryLabel != null) {
//                         this.summaryLabel.setText(summary);
//                     }
//                     if (failed > 0) {
//                         MessageBox.warn(summary, this.getWindow());
//                     } else {
//                         MessageBox.okToast(summary, this.getWindow());
//                     }
//                 });
//             } catch (Throwable ex) {
//                 JulLog.warn("IPMI batch operation error: {}", ex.getMessage());
//                 FXUtil.runWait(() -> MessageBox.exception(ex, this.getWindow()));
//             } finally {
//                 this.running = false;
//                 FXUtil.runWait(() -> {
//                     if (this.runButton != null) {
//                         this.runButton.setDisable(false);
//                     }
//                 });
//             }
//         });
//     }
//
//     /**
//      * 加载 IPMI 样式表
//      */
//     private void applyStyle() {
//         if (this.getWindow() == null) {
//             return;
//         }
//         Scene scene = this.getWindow().getScene();
//         if (scene == null) {
//             return;
//         }
//         java.net.URL css = ResourceUtil.getResource("/css/ipmi/ipmi.css");
//         if (css != null && !scene.getStylesheets().contains(css.toExternalForm())) {
//             scene.getStylesheets().add(css.toExternalForm());
//         }
//     }
// }
