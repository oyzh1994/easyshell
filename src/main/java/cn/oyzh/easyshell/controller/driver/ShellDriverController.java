package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
// import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstalledActionTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstalledTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.awt.Desktop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * JDBC 已安装驱动管理页。
 *
 * @author oyzh
 * @since 2026-11-29
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        cssUrls = "/css/driver/driver.css",
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "driver/shellDriver.fxml"
)
public class ShellDriverController extends StageController {

//    /**
//     * 打开页面时需要提示的缺失驱动名称。
//     */
//    public static final String PROP_MISSING_DRIVER = "missingDriver";
//
//    /**
//     * 打开页面时缺失驱动的数据库类型。
//     */
//    public static final String PROP_MISSING_DRIVER_TYPE = "missingDriverType";

    @FXML
    private ShellDriverInstalledTableView driverTable;

    @FXML
    private ClearableTextField searchField;

    @FXML
    private FXButton installButton;

    @FXML
    private FXLabel installedCountLabel;

    private final JdbcDriverManager driverManager = ShellJdbcDriverContext.MANAGER;

    private List<ShellDriverVersionItem> allItems = new ArrayList<>();

//    /**
//     * 当前缺失驱动类型，仅用于下一次安装页预选。
//     */
//    private String missingDriverType;

    /**
     * 打开驱动导入页面。
     */
    @FXML
    private void importJar() {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDriverImportController.class, this.getWindow());
            adapter.setProp("onImported", (Consumer<JdbcDriver>) driver -> {
                this.refresh();
                this.select(driver);
            });
            adapter.display();
        } catch (Exception ex) {
            JulLog.debug("open driver import page failed", ex);
            MessageBox.error(ShellI18nHelper.driverImportFail(this.message(ex)), this.getWindow());
        }
    }

    /**
     * 打开驱动类型与版本选择页面。
     */
    @FXML
    private void install() {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDriverInstallController.class, this.getWindow());
            adapter.setProp("onInstalled", (Consumer<Object>) value -> this.refresh());
//            if (StringUtil.isNotBlank(this.missingDriverType)) {
//                adapter.setProp(
//                        ShellDriverInstallController.PROP_DRIVER_TYPE,
//                        this.missingDriverType);
//            }
            adapter.display();
        } catch (Exception ex) {
            JulLog.debug("open driver install page failed", ex);
            MessageBox.error(ShellI18nHelper.driverInstallFail(this.message(ex)), this.getWindow());
        }
    }

    /**
     * 打开版本
     *
     * @param item 参数
     */
    private void openVersion(ShellDriverVersionItem item) {
        Path versionDir = item == null ? null
                : ShellJdbcDriverContext.REGISTRY.versionDir(item.getDriver(), item.getVersion());
        if (versionDir == null) {
            return;
        }
        try {
            Desktop.getDesktop().open(versionDir.toFile());
        } catch (Exception ex) {
            JulLog.debug("open driver directory failed", ex);
            MessageBox.error(ShellI18nHelper.driverOpenDirFail(this.message(ex)), this.getWindow());
        }
    }

    /**
     * 刷新已安装驱动列表。
     */
    @FXML
    private void refresh() {
        List<ShellDriverVersionItem> items = new ArrayList<>();
        for (JdbcDriver driver : this.driverManager.list()) {
            for (JdbcDriverVersion version : driver.getVersions()) {
                if (version.isInstalled()) {
                    items.add(new ShellDriverVersionItem(driver, version));
                }
            }
        }
        items.sort(Comparator.comparing(ShellDriverVersionItem::getType,
                        Comparator.nullsLast(String::compareTo))
                .thenComparing(ShellDriverVersionItem::getName, Comparator.nullsLast(String::compareTo))
                .thenComparing(ShellDriverVersionItem::getVersionText,
                        Comparator.nullsLast(String::compareTo)));
        this.allItems = items;
        this.applyFilter();
        this.updateOverview();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.searchField.textProperty().addListener((observable, oldValue, newValue) -> this.applyFilter());
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
//        this.missingDriverType = this.getProp(PROP_MISSING_DRIVER_TYPE);
        ShellDriverInstalledActionTableColumn.setRemoveAction(this::removeVersion);
        ShellDriverInstalledActionTableColumn.setVerifyAction(this::verifyVersion);
        ShellDriverInstalledActionTableColumn.setOpenAction(this::openVersion);
        this.installButton.setDisable(false);
        this.refresh();
//        FXUtil.runLater(this::showPendingDriverTip);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

//    /**
//     * 消费打开页面时附带的缺失驱动属性。
//     */
//    public void showPendingDriverTip() {
//        this.missingDriverType = this.removeProp(PROP_MISSING_DRIVER_TYPE);
//        String missingDriver = this.removeProp(PROP_MISSING_DRIVER);
//        if (StringUtil.isNotBlank(missingDriver)) {
//            MessageBox.warn(ShellI18nHelper.driverNotInstalled(missingDriver), this.getWindow());
//        }
//    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.driverTitle();
    }

    /**
     * 更新Overview
     */
    private void updateOverview() {
        if (this.installedCountLabel != null) {
            this.installedCountLabel.text(String.valueOf(this.allItems.size()));
        }
    }

    /**
     * 应用Filter
     */
    private void applyFilter() {
        String keyword = this.searchField == null ? "" : this.searchField.getText();
        String lower = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        ShellDriverVersionItem selected = this.driverTable == null ? null : this.driverTable.getSelectedItem();
        List<ShellDriverVersionItem> filtered;
        if (lower.isEmpty()) {
            filtered = new ArrayList<>(this.allItems);
        } else {
            filtered = this.allItems.stream().filter(item ->
                    contains(item.getType(), lower)
                            || contains(item.getName(), lower)
                            || contains(item.getVersionText(), lower)
                            || contains(item.getDriverClass(), lower)
                            || contains(item.getDriver().getMaven(), lower)
                            || item.getDriver().getAliases().stream()
                            .anyMatch(alias -> contains(alias, lower))).toList();
        }
        this.driverTable.setItem(filtered);
        if (selected != null && filtered.contains(selected)) {
            this.driverTable.getSelectionModel().select(selected);
        }
        this.updateOverview();
    }

    /**
     * 判断是否操作
     *
     * @param value 值
     * @param keyword 参数
     * @return 是否满足条件
     */
    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    /**
     * 查询
     *
     * @param driver 参数
     */
    private void select(JdbcDriver driver) {
        if (driver == null) {
            return;
        }
        for (ShellDriverVersionItem item : this.allItems) {
            if (driver.getId().equals(item.getDriver().getId())) {
                this.driverTable.getSelectionModel().select(item);
                return;
            }
        }
    }

    /**
     * 删除版本
     *
     * @param item 参数
     */
    private void removeVersion(ShellDriverVersionItem item) {
        if (item == null) {
            return;
        }
        String label = item.getName() + " " + item.getVersionText();
        int activeConnections = this.driverManager.activeConnectionCount(
                item.getDriver().getId(), item.getVersion().getSource(),
                item.getVersion().getVersion());
        if (activeConnections > 0) {
            MessageBox.warn(ShellI18nHelper.driverInUse(activeConnections), this.getWindow());
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.driverConfirmRemove(label), this.getWindow())) {
            return;
        }
        if (this.driverManager.removeVersion(item.getDriver(), item.getVersion().getVersion(),
                item.getVersion().getSource())) {
            this.refresh();
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    /**
     * 验证版本
     *
     * @param item 参数
     */
    private void verifyVersion(ShellDriverVersionItem item) {
        if (item == null) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                JdbcDriverManager.VerifyResult result = this.driverManager.verify(
                        item.getDriver(), item.getVersion().getVersion(),
                        item.getVersion().getSource());
                FXUtil.runLater(() -> {
                    if (result.success()) {
                        MessageBox.info(ShellI18nHelper.driverVerifySuccess(result.message()), this.getWindow());
                    } else {
                        MessageBox.error(ShellI18nHelper.driverVerifyFail(result.message()), this.getWindow());
                    }
                });
            } catch (Exception ex) {
                JulLog.debug("verify driver version failed", ex);
                FXUtil.runLater(() -> MessageBox.error(
                        ShellI18nHelper.driverVerifyFail(message(ex)), this.getWindow()));
            }
        });
    }

    /**
     * 获取消息
     *
     * @param ex 异常
     * @return 结果字符串
     */
    private static String message(Throwable ex) {
        if (ex == null) {
            return "";
        }
        String message = ex.getMessage();
        return message == null || message.isBlank() ? ex.getClass().getSimpleName() : message;
    }
}
