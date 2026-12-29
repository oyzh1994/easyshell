package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverClassLoaders;
import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.easyshell.driver.ShellJdbcDriverDefaults;
import cn.oyzh.easyshell.driver.ShellProtocolDriverInstallFlow;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverActionTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusFilter;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusFilterComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverTagFilter;
import cn.oyzh.easyshell.fx.driver.ShellDriverTagFilterComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeFilter;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeFilterComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverUnifiedTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellProcessUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.FXProgressBar;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.util.FXUtil;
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
 * 清单要求的版本与当前默认版本，状态直接落在已安装 / 未安装 / 需升级三档上。行内动作：
 * 安装或升级（装清单声明的那个版本）、列表（看已安装版本，在那里打开 / 验证 / 移除）。
 * 顶部工具栏提供「一键安装」与「一键升级」：「一键安装」批量安装当前未安装、需升级或失效
 * 且能从仓库下载的驱动；「一键升级」批量升级当前已安装且需要升级的外置协议驱动，JDBC 驱动
 * 允许按服务端版本自行选择，不纳入批量升级。</p>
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
/**
 * Driver 控制器。
 *
 * @author oyzh
 * @since 2026-11-29
 */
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
    private ShellDriverTypeFilterComboBox typeFilter;

    @FXML
    private ShellDriverStatusFilterComboBox statusFilter;

    @FXML
    private ShellDriverTagFilterComboBox tagFilter;

    @FXML
    private FXButton importButton;

    @FXML
    private FXButton installButton;

    @FXML
    private FXButton quickInstallButton;

    @FXML
    private FXButton quickUpgradeButton;

    @FXML
    private FXButton refreshButton;

    @FXML
    private FXVBox upgradeProgressCard;

    @FXML
    private FXLabel upgradeProgressLabel;

    @FXML
    private FXProgressBar upgradeProgressBar;

    @FXML
    private FXLabel totalCountLabel;

    @FXML
    private FXLabel installedCountLabel;

    @FXML
    private FXLabel occupiedSizeLabel;

    private final JdbcDriverManager driverManager = ShellJdbcDriverContext.MANAGER;

    private List<ShellDriverItem> allItems = new ArrayList<>();

    /**
     * 占用空间异步计算的代次，用于丢弃过期的后台结果。
     */
    private long occupiedSizeGeneration;

    /**
     * 是否正在执行批量一键安装或一键升级。
     */
    private boolean batchUpgrading;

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
            // 行内「升级」/ 使用拦截进入时页面标题与主按钮切为「升级」；
            // 工具栏「安装」和未安装驱动保持默认的「安装」
            adapter.setProp(ShellDriverInstallController.PROP_DRIVER_UPGRADE,
                    item != null && (item.isUpgrade() || item.isInvalid()));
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
            if (StringUtil.isBlank(source) && !versions.isEmpty()) {
                // 失效记录没有完好版本可作代表，来源取第一条已有记录，列表不至于空白
                source = ShellProtocolDriverRegistry.sourceOf(versions.getFirst());
            }
            items.add(ShellDriverItem.of(driverPackage, registry.check(driverPackage),
                    values, source, ShellDriverClassLoaders.activeVersion(driverPackage),
                    registry.representativeVersion(driverPackage), registry.invalid(driverPackage)));
        }
        // 数据库驱动在前、协议驱动在后，同组内按类型与名称排序
        items.sort(Comparator.comparing(ShellDriverItem::getSortKey,
                Comparator.nullsLast(String::compareTo)));
        this.allItems = items;
        this.applyFilter();
        this.updateOccupiedSizeAsync(items);
    }

    /**
     * 异步统计全部已安装驱动占用的磁盘空间并回填统计卡片。
     *
     * <p>需要逐个读磁盘文件，放在 FX 线程会卡住页面；后台只算字节数并用
     * base-common 的 {@link NumberUtil#formatSize(double, Integer)} 格式化，
     * 再回到 FX 线程写入。代次校验保证刷新后迟到的旧任务不会覆盖新结果。</p>
     *
     * @param items 当前驱动行
     */
    private void updateOccupiedSizeAsync(List<ShellDriverItem> items) {
        if (this.occupiedSizeLabel == null) {
            return;
        }
        long generation = ++this.occupiedSizeGeneration;
        this.occupiedSizeLabel.text("--");
        ThreadUtil.start(() -> {
            long size = ShellDriverVersionItem.totalInstalledSize(items);
            String text = NumberUtil.formatSize(size, 2);
            FXUtil.runLater(() -> {
                if (generation == this.occupiedSizeGeneration) {
                    this.occupiedSizeLabel.text(text);
                }
            });
        });
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.searchField.textProperty().addListener((observable, oldValue, newValue) -> this.applyFilter());
        if (this.typeFilter != null) {
            this.typeFilter.selectedItemChanged((observable, oldValue, newValue) -> this.applyFilter());
        }
        if (this.statusFilter != null) {
            this.statusFilter.selectedItemChanged((observable, oldValue, newValue) -> this.applyFilter());
        }
        if (this.tagFilter != null) {
            this.tagFilter.selectedItemChanged((observable, oldValue, newValue) -> this.applyFilter());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        ShellDriverActionTableColumn.setInstallAction(this::installItem);
        ShellDriverActionTableColumn.setListAction(this::openVersionList);
        this.installButton.setDisable(false);
        this.quickInstallButton.setDisable(true);
        this.quickUpgradeButton.setDisable(true);
        if (this.upgradeProgressCard != null) {
            this.upgradeProgressCard.setVisible(false);
            this.upgradeProgressCard.setManaged(false);
        }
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
     * 更新Overview：显示全部驱动与已安装驱动数量，并刷新批量操作按钮状态。
     */
    private void updateOverview() {
        if (this.totalCountLabel != null) {
            this.totalCountLabel.text(String.valueOf(this.allItems.size()));
        }
        if (this.installedCountLabel != null) {
            long installed = this.allItems.stream().filter(ShellDriverItem::isInstalled).count();
            this.installedCountLabel.text(String.valueOf(installed));
        }
        this.updateQuickInstallButton();
        this.updateQuickUpgradeButton();
    }

    /**
     * 刷新顶部一键安装按钮：没有可自动安装的驱动或正在批量处理时禁用。
     */
    private void updateQuickInstallButton() {
        if (this.quickInstallButton == null) {
            return;
        }
        boolean available = this.allItems.stream().anyMatch(ShellDriverItem::isPendingInstall);
        this.quickInstallButton.setDisable(this.batchUpgrading || !available);
    }

    /**
     * 刷新顶部一键升级按钮：没有「已安装且需要升级的外置协议驱动」或正在升级时禁用。
     */
    private void updateQuickUpgradeButton() {
        if (this.quickUpgradeButton == null) {
            return;
        }
        boolean available = this.allItems.stream().anyMatch(ShellDriverItem::isProtocolUpgrade);
        this.quickUpgradeButton.setDisable(this.batchUpgrading || !available);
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
        ShellDriverTypeFilter type = this.typeFilter == null ? ShellDriverTypeFilter.ALL : this.typeFilter.value();
        if (type == null) {
            type = ShellDriverTypeFilter.ALL;
        }
        ShellDriverStatusFilter status = this.statusFilter == null ? ShellDriverStatusFilter.ALL : this.statusFilter.value();
        if (status == null) {
            status = ShellDriverStatusFilter.ALL;
        }
        ShellDriverTagFilter tag = this.tagFilter == null ? ShellDriverTagFilter.ALL : this.tagFilter.value();
        if (tag == null) {
            tag = ShellDriverTagFilter.ALL;
        }
        ShellDriverItem selected = this.driverTable == null ? null : this.driverTable.getSelectedItem();
        ShellDriverTypeFilter finalType = type;
        ShellDriverStatusFilter finalStatus = status;
        ShellDriverTagFilter finalTag = tag;
        List<ShellDriverItem> filtered = this.allItems.stream()
                .filter(item -> finalType.matches(item) && finalStatus.matches(item) && finalTag.matches(item))
                .filter(item -> lower.isEmpty() || this.matchesKeyword(item, lower))
                .toList();
        this.driverTable.setItem(filtered);
        if (selected != null && filtered.contains(selected)) {
            this.driverTable.getSelectionModel().select(selected);
        }
        this.updateOverview();
    }

    /**
     * 判断驱动行是否命中搜索关键字。
     *
     * @param item  驱动行
     * @param lower 已转小写的关键字
     * @return 命中返回 true
     */
    private boolean matchesKeyword(ShellDriverItem item, String lower) {
        return contains(item.getType(), lower)
                || contains(item.getName(), lower)
                || contains(item.getInstalledText(), lower)
                || contains(item.getRequiredText(), lower)
                || item.getDeclaredVersions().stream().anyMatch(version -> contains(version, lower))
                || contains(item.getDriverClass(), lower)
                || contains(item.getMaven(), lower)
                || item.getTags().stream().anyMatch(tag -> contains(tag, lower))
                || item.getTagIds().stream().anyMatch(tag -> contains(tag, lower))
                || item.getVendors().stream().anyMatch(vendor -> contains(vendor, lower))
                || item.getAliases().stream().anyMatch(alias -> contains(alias, lower));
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

    /**
     * 顶部「一键安装」：批量安装当前未安装、需升级或失效且能从仓库下载的驱动。
     *
     * <p>JDBC 驱动安装清单声明版本，协议驱动走与安装页相同的公共收尾流程；逐个顺序下载，
     * 避免多个协议同时写入共享类库池。安装期间禁用列表与工具栏按钮，完成后刷新列表；
     * 有协议驱动换了实际生效的 jar 时统一提示一次重启。</p>
     */
    @FXML
    private void quickInstallAll() {
        if (this.batchUpgrading) {
            return;
        }
        List<ShellDriverItem> targets = this.allItems.stream()
                .filter(ShellDriverItem::isPendingInstall)
                .toList();
        if (targets.isEmpty()) {
            this.updateQuickInstallButton();
            return;
        }
        this.runBatch(true, targets);
    }

    /**
     * 顶部「一键升级」：批量升级当前已安装且需要升级的外置协议驱动。
     *
     * <p>只处理后端为外置协议的驱动（{@link ShellDriverItem#isProtocolUpgrade()}），
     * JDBC 驱动允许按服务端版本自行选择，不在这里强制升级。逐个顺序下载并切换到清单
     * 要求的版本，避免多个协议同时写入共享类库池；协议升级走与安装页相同的收尾流程
     * （清守卫缓存、接类路径、自检、写默认版本）。升级期间禁用列表与工具栏按钮，
     * 完成后刷新列表；有成功的驱动换了 jar 时统一提示一次重启。</p>
     */
    @FXML
    private void quickUpgradeAll() {
        if (this.batchUpgrading) {
            return;
        }
        List<ShellDriverItem> targets = this.allItems.stream()
                .filter(ShellDriverItem::isProtocolUpgrade)
                .filter(item -> item.getDriverPackage() != null
                        && StringUtil.isNotBlank(item.getRequired()))
                .toList();
        if (targets.isEmpty()) {
            this.updateQuickUpgradeButton();
            return;
        }
        this.runBatch(false, targets);
    }

    /**
     * 执行批量一键安装 / 一键升级。
     *
     * @param installing 是否一键安装；false 表示一键升级
     * @param targets    待处理的驱动行
     */
    private void runBatch(boolean installing, List<ShellDriverItem> targets) {
        int total = targets.size();
        this.setBatchUpgrading(true);
        if (this.upgradeProgressBar != null) {
            this.upgradeProgressBar.progress(0);
        }
        if (this.upgradeProgressLabel != null) {
            this.upgradeProgressLabel.text(
                    progressText(installing, targets.getFirst().getName(), 1, total));
        }
        ThreadUtil.start(() -> {
            List<String> failures = new ArrayList<>();
            boolean switched = false;
            for (int i = 0; i < total; i++) {
                ShellDriverItem item = targets.get(i);
                String version = item.getRequired();
                String name = item.getName();
                int position = i + 1;
                int index = i;
                FXUtil.runLater(() -> {
                    if (this.upgradeProgressBar != null) {
                        this.upgradeProgressBar.progress((double) index / total);
                    }
                    if (this.upgradeProgressLabel != null) {
                        this.upgradeProgressLabel.text(
                                progressText(installing, name, position, total));
                    }
                });
                try {
                    Consumer<String> progress = text -> {
                        double fraction = parseProgress(text);
                        double overall = Math.min(1.0, (index + fraction) / total);
                        FXUtil.runLater(() -> {
                            if (this.upgradeProgressBar != null) {
                                this.upgradeProgressBar.progress(overall);
                            }
                            if (this.upgradeProgressLabel != null) {
                                String suffix = StringUtil.isBlank(text) ? "" : "  " + text;
                                this.upgradeProgressLabel.text(
                                        progressText(installing, name, position, total) + suffix);
                            }
                        });
                    };
                    if (item.isProtocol()) {
                        ShellProtocolDriverInstallFlow.Result result =
                                ShellProtocolDriverInstallFlow.install(
                                        item.getDriverPackage(), version, progress);
                        switched = switched || result.switched();
                    } else {
                        JdbcDriver driver = item.getDriver();
                        this.driverManager.install(driver, version, progress);
                        ShellDriverInstallController.applyUpgradeDefault(
                                ShellJdbcDriverDefaults.driversDir(), driver, version,
                                item.isUpgrade() || item.isInvalid());
                    }
                } catch (Exception ex) {
                    JulLog.warn((installing ? "batch install driver failed: "
                            : "quick upgrade protocol driver failed: ") + item.getId(), ex);
                    failures.add(name + ": " + message(ex));
                }
            }
            boolean needRestart = switched;
            FXUtil.runLater(() -> {
                if (this.upgradeProgressBar != null) {
                    this.upgradeProgressBar.progress(1);
                }
                this.setBatchUpgrading(false);
                this.refresh();
                if (failures.isEmpty()) {
                    MessageBox.okToast(ShellI18nHelper.driverInstallSuccess(), this.getWindow());
                } else {
                    MessageBox.error(ShellI18nHelper.driverInstallFail(
                            String.join("\n", failures)), this.getWindow());
                }
                if (needRestart) {
                    this.offerUpgradeRestart();
                }
            });
        });
    }

    /**
     * 批量进度文案：按当前是一键安装还是一键升级选择对应文案。
     *
     * @param installing 是否一键安装
     * @param name       驱动名称
     * @param position   当前序号（从 1 开始）
     * @param total      总数
     * @return 进度文案
     */
    private static String progressText(boolean installing, String name,
                                       int position, int total) {
        return installing
                ? ShellI18nHelper.driverInstallProgress(name, position, total)
                : ShellI18nHelper.driverUpgradeProgress(name, position, total);
    }

    /**
     * 切换批量一键安装 / 一键升级期间的界面状态。
     *
     * <p>处理期间禁用表格、过滤控件（搜索框与三个下拉）、导入、刷新、安装、一键安装、
     * 一键升级按钮，并显示进度卡片，避免下载过程中用户改筛选条件、重复触发或误操作；
     * 结束后恢复。</p>
     *
     * @param upgrading 是否正在批量处理
     */
    private void setBatchUpgrading(boolean upgrading) {
        this.batchUpgrading = upgrading;
        if (this.searchField != null) {
            this.searchField.setDisable(upgrading);
        }
        if (this.typeFilter != null) {
            this.typeFilter.setDisable(upgrading);
        }
        if (this.statusFilter != null) {
            this.statusFilter.setDisable(upgrading);
        }
        if (this.tagFilter != null) {
            this.tagFilter.setDisable(upgrading);
        }
        if (this.importButton != null) {
            this.importButton.setDisable(upgrading);
        }
        if (this.installButton != null) {
            this.installButton.setDisable(upgrading);
        }
        if (this.refreshButton != null) {
            this.refreshButton.setDisable(upgrading);
        }
        if (this.driverTable != null) {
            this.driverTable.setDisable(upgrading);
        }
        if (this.quickInstallButton != null) {
            if (upgrading) {
                this.quickInstallButton.setDisable(true);
            } else {
                this.updateQuickInstallButton();
            }
        }
        if (this.quickUpgradeButton != null) {
            if (upgrading) {
                this.quickUpgradeButton.setDisable(true);
            } else {
                this.updateQuickUpgradeButton();
            }
        }
        if (this.upgradeProgressCard != null) {
            this.upgradeProgressCard.setVisible(upgrading);
            this.upgradeProgressCard.setManaged(upgrading);
        }
        if (!upgrading) {
            if (this.upgradeProgressBar != null) {
                this.upgradeProgressBar.progress(0);
            }
            if (this.upgradeProgressLabel != null) {
                this.upgradeProgressLabel.clear();
            }
        }
    }

    /**
     * 解析安装器回传的百分比文本。
     *
     * @param text 进度文本
     * @return 0~1 之间的小数
     */
    private static double parseProgress(String text) {
        if (StringUtil.isBlank(text)) {
            return 0;
        }
        String value = text.trim();
        if (value.endsWith("%")) {
            value = value.substring(0, value.length() - 1);
        }
        try {
            return Math.max(0, Math.min(100, Double.parseDouble(value))) / 100.0;
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    /**
     * 批量升级后提示重启：协议驱动换了另一套 jar，重启后才会真正使用新版本。
     */
    private void offerUpgradeRestart() {
        boolean restart = MessageBox.confirm(
                ShellI18nHelper.driverUpgradeRestartTip(), this.getWindow());
        if (restart) {
            ShellProcessUtil.restartApplication();
        }
    }

    // 已由「打开安装页」取代：行内安装不再就地下载，统一走安装页确认版本；以下旧实现保留备查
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
