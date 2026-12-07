package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.FXProgressBar;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;
import javafx.util.StringConverter;

import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JDBC 驱动类型、版本选择与安装页面。
 *
 * @author oyzh
 * @since 2026-11-29
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        cssUrls = "/css/driver/driver.css",
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "driver/shellDriverInstall.fxml"
)
public class ShellDriverInstallController extends StageController {

    /**
     * 需要预选的数据库类型。
     */
    public static final String PROP_DRIVER_TYPE = "driverType";

    private static final Pattern DRIVER_NAME = Pattern.compile(
            "^(.+?)\\s+(\\d+(?:\\.\\d+)*(?:\\.x)?)$");

    @FXML
    private FXComboBox<JdbcDriver> driverCombo;

    @FXML
    private FXLabel driverLabel;

    @FXML
    private FXLabel driverMetaLabel;

    @FXML
    private FXComboBox<String> versionCombo;

    @FXML
    private FXProgressBar progressBar;

    @FXML
    private FXLabel progressLabel;

    @FXML
    private FXButton installButton;

    private JdbcDriver driver;

    private Consumer<Object> onInstalled;

    private int versionRequestId;

    private final JdbcDriverManager driverManager = ShellJdbcDriverContext.MANAGER;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.onInstalled = this.getProp("onInstalled");
        this.progressBar.progress(0);
        this.progressLabel.text(ShellI18nHelper.driverSelectVersion());
        this.initDriverCombo(this.getProp(PROP_DRIVER_TYPE));
        this.versionCombo.valueProperty().addListener((observable, oldValue, newValue) ->
                this.updateInstallButton());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    /**
     * 初始化DriverCombo
     *
     * @param driverType driver类型
     */
    private void initDriverCombo(String driverType) {
        List<JdbcDriver> drivers = this.driverManager.list().stream()
                .filter(driver -> !driver.isCustom())
                .filter(JdbcDriver::isAutoDownload)
                .filter(driver -> !StringUtil.isBlank(driver.getMaven()))
                .toList();
        this.driverCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(JdbcDriver driver) {
                return driver == null ? "" : driverComboText(driver);
            }

            @Override
            public JdbcDriver fromString(String text) {
                return null;
            }
        });
        this.driverCombo.getItems().setAll(drivers);
        this.driverCombo.valueProperty().addListener((observable, oldValue, newValue) ->
                this.switchDriver(newValue));
        if (drivers.isEmpty()) {
            this.installButton.setDisable(true);
            MessageBox.warn(ShellI18nHelper.driverNoVersions(), this.getWindow());
            return;
        }
        this.driverCombo.value(initialDriver(drivers, driverType));
    }

    /**
     * 页面已打开时重新应用预选驱动类型，避免缺失驱动弹窗停留在旧选择。
     *
     * @param driverType 期望数据库类型，可为空
     */
    public void applyDriverType(String driverType) {
        if (StringUtil.isBlank(driverType) || this.driverCombo == null) {
            return;
        }
        JdbcDriver selected = initialDriver(this.driverCombo.getItems(), driverType);
        if (selected != null) {
            this.driverCombo.value(selected);
        }
    }

    /**
     * 选择安装页初始驱动：优先匹配缺失类型，再优先该类型的默认驱动线。
     *
     * @param drivers    可安装驱动
     * @param driverType 期望数据库类型，可为空
     * @return 初始驱动
     */
    static JdbcDriver initialDriver(List<JdbcDriver> drivers, String driverType) {
        if (CollectionUtil.isEmpty(drivers)) {
            return null;
        }
        if (StringUtil.isBlank(driverType)) {
            return drivers.getFirst();
        }
        JdbcDriver matched = null;
        for (JdbcDriver driver : drivers) {
            if (!driverType.trim().equalsIgnoreCase(driver.getType())) {
                continue;
            }
            if (matched == null) {
                matched = driver;
            }
            if (driver.isDefault()) {
                return driver;
            }
        }
        return matched == null ? drivers.getFirst() : matched;
    }

    /**
     * 执行switchDriver处理
     *
     * @param driver 参数
     */
    private void switchDriver(JdbcDriver driver) {
        this.driver = driver;
        this.versionCombo.getItems().clear();
        this.versionCombo.setDisable(true);
        this.installButton.setDisable(true);
        if (driver == null) {
            this.driverLabel.clear();
            this.driverMetaLabel.clear();
            return;
        }
        this.driverLabel.text(driverComboText(driver));
        String meta = driver.getMaven() + "  ·  " + driver.getType();
        if (StringUtil.isNotBlank(driver.getJdkTarget())) {
            meta += "  ·  JDK " + driver.getJdkTarget();
        }
        if (!JdbcDriverUtil.isJdkCompatible(driver)) {
            meta += "  ·  " + ShellI18nHelper.driverJdkIncompatible(
                    driver.getJdkTarget(), Runtime.version().feature());
        }
        this.driverMetaLabel.text(meta);
        this.loadVersions(driver);
    }

    /**
     * 异步加载所选驱动的仓库可用版本。
     *
     * @param target 目标
     */
    private void loadVersions(JdbcDriver target) {
        int requestId = ++this.versionRequestId;
        this.progressLabel.text(ShellI18nHelper.driverSelectVersion());
        List<String> knownVersions = this.manifestVersions(target);
        if (!knownVersions.isEmpty()) {
            this.applyVersions(target, knownVersions);
        }
        ThreadUtil.start(() -> {
            try {
                List<String> versions = this.driverManager.availableVersions(target);
                FXUtil.runLater(() -> {
                    if (requestId != this.versionRequestId || target != this.driver) {
                        return;
                    }
                    if (!versions.isEmpty()) {
                        this.applyVersions(target, versions);
                    } else if (this.versionCombo.getItems().isEmpty()) {
                        MessageBox.warn(ShellI18nHelper.driverNoVersions(), this.getWindow());
                    }
                    this.updateInstallButton();
                });
            } catch (Exception ex) {
                JulLog.debug("load driver versions failed", ex);
                FXUtil.runLater(() -> {
                    if (requestId == this.versionRequestId) {
                        if (this.versionCombo.getItems().isEmpty()) {
                            MessageBox.error(ShellI18nHelper.driverVersionsFail(message(ex)), this.getWindow());
                        }
                    }
                });
            }
        });
    }

    /**
     * 获取manifestVersions
     *
     * @param target 目标
     * @return 结果字符串
     */
    private List<String> manifestVersions(JdbcDriver target) {
        List<String> versions = new java.util.ArrayList<>();
        if (target != null && StringUtil.isNotBlank(target.getLatestVersion())) {
            versions.add(target.getLatestVersion());
        }
        return versions;
    }

    /**
     * 应用Versions
     *
     * @param target 目标
     * @param versions 参数
     */
    private void applyVersions(JdbcDriver target, List<String> versions) {
        if (target != this.driver || CollectionUtil.isEmpty(versions)) {
            return;
        }
        String selected = this.versionCombo.value();
        this.versionCombo.getItems().setAll(versions);
        if (selected == null || !versions.contains(selected)) {
            selected = versions.getFirst();
        }
        this.versionCombo.value(selected);
        this.versionCombo.setDisable(false);
        this.updateInstallButton();
    }

    /**
     * 更新InstallButton
     */
    private void updateInstallButton() {
        this.installButton.setDisable(this.driver == null
                || this.versionCombo.isDisable()
                || StringUtil.isBlank(this.versionCombo.value()));
    }

    /**
     * 安装选中版本。
     */
    @FXML
    private void install() {
        String version = this.versionCombo.value();
        if (this.driver == null || StringUtil.isBlank(version)) {
            MessageBox.warn(ShellI18nHelper.driverSelectVersion(), this.getWindow());
            return;
        }
        this.driverCombo.setDisable(true);
        this.versionCombo.setDisable(true);
        this.installButton.setDisable(true);
        this.progressBar.progress(0);
        this.progressLabel.text(ShellI18nHelper.driverDownloading(this.driver.displayName()));
        ThreadUtil.start(() -> {
            try {
                this.driverManager.install(this.driver, version, text -> FXUtil.runLater(() -> {
                    this.progressBar.progress(this.parseProgress(text));
                    this.progressLabel.text(ShellI18nHelper.driverDownloading(this.driver.displayName())
                            + "  " + text);
                }));
                FXUtil.runLater(() -> {
                    this.progressBar.progress(1);
                    if (this.onInstalled != null) {
                        this.onInstalled.accept(version);
                    }
                    MessageBox.okToast(ShellI18nHelper.driverInstallSuccess(), this.getWindow());
                    this.closeWindow();
                });
            } catch (Exception ex) {
                JulLog.debug("install driver version failed", ex);
                FXUtil.runLater(() -> {
                    this.driverCombo.setDisable(false);
                    this.versionCombo.setDisable(false);
                    this.updateInstallButton();
                    MessageBox.error(ShellI18nHelper.driverInstallFail(message(ex)), this.getWindow());
                });
            }
        });
    }

    /**
     * 取消。
     */
    @FXML
    private void cancel() {
        this.closeWindow();
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.driverInstallTitle();
    }

    /**
     * 解析Progress
     *
     * @param text 文本
     * @return 处理结果
     */
    private double parseProgress(String text) {
        if (StringUtil.isBlank(text)) {
            return 0;
        }
        String value = text.trim();
        if (value.endsWith("%")) {
            value = value.substring(0, value.length() - 1);
        }
        try {
            return Math.max(0, Math.min(100, Double.parseDouble(value))) / 100;
        } catch (NumberFormatException ignored) {
            return 0;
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

    /**
     * 获取driverCombo文本
     *
     * @param driver 参数
     * @return 结果字符串
     */
    static String driverComboText(JdbcDriver driver) {
        if (driver == null) {
            return "";
        }
        String name = StringUtil.isBlank(driver.getName())
                ? driver.displayName() : driver.getName().trim();
        Matcher matcher = DRIVER_NAME.matcher(name);
        if (!matcher.matches()) {
            return name;
        }
        return matcher.group(1) + " (" + matcher.group(2) + ")";
    }
}
