package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverClassLoaders;
import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverActionTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverUnifiedTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 驱动管理页：JDBC 驱动与各协议驱动在同一张列表里管理。
 *
 * <p>列表列出清单里的全部驱动（不是只列已安装的），每行给出已安装的全部版本、
 * 清单要求的版本与当前默认版本，状态直接落在已安装 / 未安装 / 需升级三档上。行内两个动作：
 * 安装或升级（装清单声明的那个版本）、列表（看已安装版本，在那里打开 / 验证 / 移除）。</p>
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

    /**
     * 打开页面时预填搜索框的关键字（连接表单「管理」按钮带过来的协议/数据库类型）。
     */
    public static final String PROP_KEYWORD = "driverKeyword";

    @FXML
    private ShellDriverUnifiedTableView driverTable;

    @FXML
    private ClearableTextField searchField;

    @FXML
    private FXButton installButton;

    @FXML
    private FXLabel installedCountLabel;

    private final JdbcDriverManager driverManager = ShellJdbcDriverContext.MANAGER;

    private List<ShellDriverItem> allItems = new ArrayList<>();

    /**
     * 打开驱动导入页面。
     */
    @FXML
    private void importJar() {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDriverImportController.class, this.getWindow());
            adapter.setProp("onImported", (Consumer<Object>) value -> this.refresh());
            adapter.display();
        } catch (Exception ex) {
            JulLog.debug("open driver import page failed", ex);
            MessageBox.error(ShellI18nHelper.driverImportFail(this.message(ex)), this.getWindow());
        }
    }

    /**
     * 打开驱动类型与版本选择页面（工具栏「安装」）。
     */
    @FXML
    private void install() {
        this.openInstall(this.driverTable.getSelectedItem());
    }

    /**
     * 打开安装页，并预选指定的驱动。
     *
     * <p>行内「安装 / 升级」与工具栏「安装」都走这里：安装页默认选中当前这一行的驱动，
     * 版本默认取清单声明的版本（JDBC 可再挑仓库里的其它版本，协议只列声明的版本）。</p>
     *
     * @param item 预选驱动行，可为空
     */
    private void openInstall(ShellDriverItem item) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDriverInstallController.class, this.getWindow());
            if (item != null) {
                adapter.setProp(ShellDriverInstallController.PROP_DRIVER_ID, item.getId());
                adapter.setProp(ShellDriverInstallController.PROP_DRIVER_TYPE, item.getType());
            }
            adapter.setProp("onInstalled", (Consumer<Object>) value -> this.refresh());
            adapter.display();
        } catch (Exception ex) {
            JulLog.debug("open driver install page failed", ex);
            MessageBox.error(ShellI18nHelper.driverInstallFail(this.message(ex)), this.getWindow());
        }
    }

    /**
     * 刷新驱动列表：同一种数据库类型的 JDBC 版本线合并成一行，协议驱动各占一行。
     *
     * <p>MySQL 5.x / 6+、H2 1.x / 2.x / 2.5+ 这类分裂声明在主列表里只看作一个驱动，
     * 具体版本线仍由行里保留的声明带到版本列表页，安装页则通过「服务器版本」区分。</p>
     */
    @FXML
    private void refresh() {
        List<ShellDriverItem> items = new ArrayList<>();
        Map<String, List<JdbcDriver>> byType = new LinkedHashMap<>();
        for (JdbcDriver driver : this.driverManager.list()) {
            byType.computeIfAbsent(driver.getType(), key -> new ArrayList<>()).add(driver);
        }
        for (List<JdbcDriver> lines : byType.values()) {
            items.add(ShellDriverItem.ofJdbcGroup(lines));
        }
        ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
        for (DriverPackage driverPackage : registry.drivers()) {
            List<ShellProtocolDriverRegistry.ExternalVersion> versions =
                    registry.installedVersions(driverPackage);
            List<String> values = new ArrayList<>();
            for (ShellProtocolDriverRegistry.ExternalVersion version : versions) {
                values.add(version.version());
            }
            String source = versions.isEmpty() ? null
                    : ShellProtocolDriverRegistry.sourceOf(registry.installedVersion(driverPackage));
            items.add(ShellDriverItem.of(driverPackage, registry.check(driverPackage),
                    values, source, ShellDriverClassLoaders.activeVersion(driverPackage),
                    registry.representativeVersion(driverPackage)));
        }
        // 数据库驱动在前、协议驱动在后，同组内按类型与名称排序
        items.sort(Comparator.comparing(ShellDriverItem::getSortKey,
                Comparator.nullsLast(String::compareTo)));
        this.allItems = items;
        this.applyFilter();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.searchField.textProperty().addListener((observable, oldValue, newValue) -> this.applyFilter());
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        ShellDriverActionTableColumn.setInstallAction(this::installItem);
        ShellDriverActionTableColumn.setListAction(this::openVersionList);
        this.installButton.setDisable(false);
        this.driverTable.setOnMouseClicked(mouseEvent -> {
            if (mouseEvent.getClickCount() == 2) {
                ShellDriverItem item = this.driverTable.getSelectedItem();
                if (item != null) {
                    this.openVersionList(item);
                }
            }
        });
        this.applyKeyword(this.getProp(PROP_KEYWORD));
        this.refresh();
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.driverTitle();
    }

    /**
     * 更新Overview：只统计已安装且版本一致的驱动。
     */
    private void updateOverview() {
        if (this.installedCountLabel != null) {
            long installed = this.allItems.stream().filter(ShellDriverItem::isInstalled).count();
            this.installedCountLabel.text(String.valueOf(installed));
        }
    }

    /**
     * 设置搜索框关键字，随后由 listeners 或 refresh 触发过滤。
     *
     * @param keyword 关键字，为空表示清空过滤
     */
    public void applyKeyword(String keyword) {
        if (this.searchField != null) {
            this.searchField.setText(keyword == null ? "" : keyword);
        }
    }

    /**
     * 应用Filter
     */
    private void applyFilter() {
        String keyword = this.searchField == null ? "" : this.searchField.getText();
        String lower = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        ShellDriverItem selected = this.driverTable == null ? null : this.driverTable.getSelectedItem();
        List<ShellDriverItem> filtered;
        if (lower.isEmpty()) {
            filtered = new ArrayList<>(this.allItems);
        } else {
            filtered = this.allItems.stream().filter(item ->
                    contains(item.getType(), lower)
                            || contains(item.getName(), lower)
                            || contains(item.getInstalledText(), lower)
                            || contains(item.getRequiredText(), lower)
                            || item.getDeclaredVersions().stream()
                            .anyMatch(version -> contains(version, lower))
                            || contains(item.getDriverClass(), lower)
                            || contains(item.getMaven(), lower)
                            || item.getTags().stream().anyMatch(tag -> contains(tag, lower))
                            || item.getVendors().stream().anyMatch(vendor -> contains(vendor, lower))
                            || item.getAliases().stream()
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
     * 行内「安装 / 升级」：打开安装页并预选该驱动。
     *
     * <p>安装动作不在这里就地做——安装页会把默认版本落在清单声明的版本上，
     * 用户能看到坐标与版本再确认一次。</p>
     *
     * @param item 驱动行
     */
    private void installItem(ShellDriverItem item) {
        if (item == null) {
            return;
        }
        this.openInstall(item);
    }

    // 已由「打开安装页」取代：行内安装不再就地下载，统一走安装页确认版本，待清理
    //
    // /**
    //  * 安装或升级 JDBC 驱动。
    //  *
    //  * @param item 驱动行
    //  */
    // private void installJdbc(ShellDriverItem item) {
    //     String version = item.getRequired();
    //     if (StringUtil.isBlank(version) || item.getDriver() == null) {
    //         return;
    //     }
    //     this.driverTable.setDisable(true);
    //     ThreadUtil.start(() -> {
    //         try {
    //             this.driverManager.install(item.getDriver(), version, null);
    //             FXUtil.runLater(() -> {
    //                 this.refresh();
    //                 this.driverTable.setDisable(false);
    //                 MessageBox.okToast(ShellI18nHelper.driverInstallSuccess(), this.getWindow());
    //             });
    //         } catch (Exception ex) {
    //             JulLog.warn("install jdbc driver failed: " + item.getId(), ex);
    //             FXUtil.runLater(() -> {
    //                 this.driverTable.setDisable(false);
    //                 MessageBox.error(ShellI18nHelper.driverInstallFail(this.message(ex)),
    //                         this.getWindow());
    //             });
    //         }
    //     });
    // }
    //
    // /**
    //  * 安装或升级协议驱动。
    //  *
    //  * @param item 驱动行
    //  */
    // private void installProtocol(ShellDriverItem item) {
    //     DriverPackage driverPackage = item.getDriverPackage();
    //     String version = item.getRequired();
    //     if (driverPackage == null || StringUtil.isBlank(version)) {
    //         return;
    //     }
    //     this.driverTable.setDisable(true);
    //     ThreadUtil.start(() -> {
    //         try {
    //             DriverPackageInstaller.Installed installed =
    //                     ShellProtocolDriverRegistry.INSTANCE.install(driverPackage, version, null);
    //             // 装完驱动要让连接前的校验重新判定，否则本次会话仍用旧结论
    //             for (String protocol : driverPackage.getProtocols()) {
    //                 ShellProtocolDriverGuard.forget(protocol);
    //             }
    //             FXUtil.runLater(() -> {
    //                 this.refresh();
    //                 this.driverTable.setDisable(false);
    //                 MessageBox.okToast(ShellI18nHelper.driverProtocolInstallDone(
    //                         driverPackage.displayName(), installed.version()), this.getWindow());
    //             });
    //         } catch (Exception ex) {
    //             JulLog.warn("install protocol driver failed: " + driverPackage.getId(), ex);
    //             FXUtil.runLater(() -> {
    //                 this.driverTable.setDisable(false);
    //                 MessageBox.error(ShellI18nHelper.driverInstallFail(this.message(ex)),
    //                         this.getWindow());
    //             });
    //         }
    //     });
    // }

    /**
     * 打开该驱动的已安装版本列表。
     *
     * @param item 驱动行
     */
    private void openVersionList(ShellDriverItem item) {
        if (item == null) {
            return;
        }
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellDriverVersionController.class, this.getWindow());
            adapter.setProp(ShellDriverVersionController.PROP_DRIVER_ITEM, item);
            adapter.setProp("onChanged", (Consumer<Object>) value -> this.refresh());
            adapter.display();
        } catch (Exception ex) {
            JulLog.debug("open driver version page failed", ex);
            MessageBox.error(this.message(ex), this.getWindow());
        }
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
        return StringUtil.isBlank(message) ? ex.getClass().getSimpleName() : message;
    }
}
