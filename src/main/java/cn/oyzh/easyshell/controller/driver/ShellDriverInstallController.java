package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverPackageInstaller;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverClassLoaders;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallChoice;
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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 驱动选择与安装页面：JDBC 驱动与协议驱动在同一个下拉里选择。
 *
 * <p>JDBC 驱动可以从仓库挑任意可用版本；协议驱动只能安装清单绑定的版本，
 * 因此选中协议后版本一栏直接给出绑定版本，不再异步查询仓库。</p>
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

    /**
     * 需要预选的驱动标识（驱动页选中行的标识），可为空。
     */
    public static final String PROP_DRIVER_ID = "driverId";

    private static final Pattern DRIVER_NAME = Pattern.compile(
            "^(.+?)\\s+(\\d+(?:\\.\\d+)*(?:\\.x)?)$");

    @FXML
    private FXComboBox<ShellDriverInstallChoice> driverCombo;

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

    private ShellDriverInstallChoice choice;

    private JdbcDriver driver;

    private DriverPackage protocolDriver;

    private Consumer<Object> onInstalled;

    private int versionRequestId;

    private final JdbcDriverManager driverManager = ShellJdbcDriverContext.MANAGER;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.onInstalled = this.getProp("onInstalled");
        this.progressBar.progress(0);
        this.progressLabel.text(ShellI18nHelper.driverSelectVersion());
        this.initDriverCombo(this.getProp(PROP_DRIVER_TYPE), this.getProp(PROP_DRIVER_ID));
        this.versionCombo.valueProperty().addListener((observable, oldValue, newValue) ->
                this.updateInstallButton());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    /**
     * 初始化DriverCombo
     *
     * @param driverType driver类型
     * @param driverId   预选驱动标识，可为空
     */
    private void initDriverCombo(String driverType, String driverId) {
        List<ShellDriverInstallChoice> choices = new ArrayList<>();
        for (JdbcDriver target : this.driverManager.list()) {
            if (target.isCustom() || !target.isAutoDownload()
                    || StringUtil.isBlank(target.getMaven())) {
                continue;
            }
            choices.add(ShellDriverInstallChoice.ofJdbc(target, driverComboText(target)));
        }
        // 协议驱动同样从仓库安装，只允许清单绑定的版本；一个协议一条声明，
        // 名称本身就是协议，下拉里不再拼「名称 · 协议」这类冗余后缀
        for (DriverPackage protocol : ShellProtocolDriverRegistry.INSTANCE.drivers()) {
            if (!protocol.isAutoDownload()) {
                continue;
            }
            choices.add(ShellDriverInstallChoice.ofProtocol(protocol, protocol.displayName()));
        }
        this.driverCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(ShellDriverInstallChoice choice) {
                return choice == null ? "" : choice.label();
            }

            @Override
            public ShellDriverInstallChoice fromString(String text) {
                return null;
            }
        });
        this.driverCombo.getItems().setAll(choices);
        this.driverCombo.valueProperty().addListener((observable, oldValue, newValue) ->
                this.switchChoice(newValue));
        if (choices.isEmpty()) {
            this.installButton.setDisable(true);
            MessageBox.warn(ShellI18nHelper.driverNoVersions(), this.getWindow());
            return;
        }
        ShellDriverInstallChoice initial = initialChoice(choices, driverType, driverId);
        this.driverCombo.value(initial);
        // 下拉已有初值时属性监听不会触发，这里显式同步一次
        this.switchChoice(initial);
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
        ShellDriverInstallChoice selected = initialChoice(this.driverCombo.getItems(), driverType);
        if (selected != null) {
            this.driverCombo.value(selected);
            this.switchChoice(selected);
        }
    }

    /**
     * 页面已打开时按驱动标识重新预选，避免缺失驱动弹窗停留在旧选择。
     *
     * <p>协议驱动的类型就是协议标识，按类型匹配不到协议选项，所以连接前拦截、
     * 驱动页行内安装这类「知道具体是哪一条驱动」的入口走这个重载。</p>
     *
     * @param driverId 驱动标识，可为空
     */
    public void applyDriver(String driverId) {
        if (StringUtil.isBlank(driverId) || this.driverCombo == null) {
            return;
        }
        ShellDriverInstallChoice selected = initialChoice(this.driverCombo.getItems(), null, driverId);
        if (selected != null) {
            this.driverCombo.value(selected);
            this.switchChoice(selected);
        }
    }

    /**
     * 选择安装页初始驱动：优先匹配缺失类型，再优先该类型的默认驱动线。
     *
     * @param choices    可安装驱动
     * @param driverType 期望数据库类型，可为空
     * @return 初始驱动
     */
    static ShellDriverInstallChoice initialChoice(List<ShellDriverInstallChoice> choices, String driverType) {
        return initialChoice(choices, driverType, null);
    }

    /**
     * 选择安装页初始驱动：指定标识优先，其次匹配缺失类型与默认驱动线。
     *
     * @param choices    可安装驱动
     * @param driverType 期望数据库类型，可为空
     * @param driverId   期望驱动标识，可为空
     * @return 初始驱动
     */
    static ShellDriverInstallChoice initialChoice(List<ShellDriverInstallChoice> choices,
                                                  String driverType, String driverId) {
        if (CollectionUtil.isEmpty(choices)) {
            return null;
        }
        // 从驱动页带过来的选中行优先，省得再选一次
        if (StringUtil.isNotBlank(driverId)) {
            for (ShellDriverInstallChoice choice : choices) {
                if (driverId.trim().equalsIgnoreCase(choiceId(choice))) {
                    return choice;
                }
            }
        }
        if (StringUtil.isBlank(driverType)) {
            return choices.getFirst();
        }
        ShellDriverInstallChoice matched = null;
        for (ShellDriverInstallChoice choice : choices) {
            if (choice.isProtocol() || !driverType.trim()
                    .equalsIgnoreCase(choice.driver().getType())) {
                continue;
            }
            if (matched == null) {
                matched = choice;
            }
            if (choice.driver().isDefault()) {
                return choice;
            }
        }
        return matched == null ? choices.getFirst() : matched;
    }

    /**
     * 安装选项的标识：JDBC 取驱动标识，协议取协议声明标识。
     *
     * @param choice 安装选项
     * @return 标识
     */
    static String choiceId(ShellDriverInstallChoice choice) {
        if (choice == null) {
            return null;
        }
        return choice.isProtocol() ? choice.protocol().getId() : choice.driver().getId();
    }

    /**
     * 切换选中驱动：JDBC 走仓库版本查询，协议直接用绑定版本。
     *
     * @param choice 选中的驱动
     */
    private void switchChoice(ShellDriverInstallChoice choice) {
        this.choice = choice;
        this.driver = null;
        this.protocolDriver = null;
        this.versionCombo.getItems().clear();
        this.versionCombo.setDisable(true);
        this.installButton.setDisable(true);
        if (choice == null) {
            this.driverLabel.clear();
            this.driverMetaLabel.clear();
            return;
        }
        if (choice.isProtocol()) {
            this.switchProtocol(choice.protocol());
            return;
        }
        this.switchJdbc(choice.driver());
    }

    /**
     * 切换到协议驱动：版本来自清单声明的版本列表。
     *
     * <p>协议驱动只允许安装清单声明过的版本，所以版本一栏是清单声明的集合，
     * 不是仓库里有什么就列什么。副标题与进度区不预先写字。</p>
     *
     * @param protocol 协议驱动
     */
    private void switchProtocol(DriverPackage protocol) {
        this.protocolDriver = protocol;
        this.driverLabel.text(protocol.displayName());
        this.driverMetaLabel.clear();
        List<String> versions = protocol.declaredVersions();
        this.versionCombo.getItems().setAll(versions);
        this.versionCombo.value(versions.isEmpty() ? null : versions.getFirst());
        this.versionCombo.setDisable(versions.isEmpty());
        // 进度区只在真正开始下载时写文案，选中阶段保持空白
        this.progressLabel.clear();
        this.updateInstallButton();
    }

    /**
     * 切换到 JDBC 驱动：异步加载仓库可用版本。
     *
     * @param driver JDBC 驱动
     */
    private void switchJdbc(JdbcDriver driver) {
        this.driver = driver;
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
        List<String> versions = new ArrayList<>();
        if (target != null && StringUtil.isNotBlank(target.getLatestVersion())) {
            versions.add(target.getLatestVersion());
        }
        return versions;
    }

    /**
     * 应用Versions：清单声明的版本排在最前并作为默认选中项。
     *
     * <p>JDBC 可以挑仓库里的其它版本，但默认必须是清单声明的那个版本——
     * 与驱动页「要求版本」一致，避免安装页默认装到别的版本。</p>
     *
     * @param target 目标
     * @param versions 参数
     */
    private void applyVersions(JdbcDriver target, List<String> versions) {
        if (target != this.driver || CollectionUtil.isEmpty(versions)) {
            return;
        }
        List<String> ordered = new ArrayList<>();
        String declared = target.version();
        if (StringUtil.isNotBlank(declared)) {
            ordered.add(declared);
        }
        for (String version : versions) {
            if (StringUtil.isNotBlank(version) && !ordered.contains(version)) {
                ordered.add(version);
            }
        }
        String selected = this.versionCombo.value();
        this.versionCombo.getItems().setAll(ordered);
        if (selected == null || !ordered.contains(selected)) {
            selected = ordered.getFirst();
        }
        this.versionCombo.value(selected);
        this.versionCombo.setDisable(false);
        this.updateInstallButton();
    }

    /**
     * 更新InstallButton
     */
    private void updateInstallButton() {
        this.installButton.setDisable(this.choice == null
                || this.versionCombo.isDisable()
                || StringUtil.isBlank(this.versionCombo.value()));
    }

    /**
     * 安装选中驱动。
     */
    @FXML
    private void install() {
        if (this.choice == null) {
            MessageBox.warn(ShellI18nHelper.driverSelectVersion(), this.getWindow());
            return;
        }
        if (this.choice.isProtocol()) {
            this.installProtocol(this.protocolDriver);
            return;
        }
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
                    // 失败后不能留着「正在下载」的文案与 0 进度条，否则看着像还在装
                    this.progressBar.progress(0);
                    this.progressLabel.clear();
                    MessageBox.error(ShellI18nHelper.driverInstallFail(message(ex)), this.getWindow());
                });
            }
        });
    }

    /**
     * 安装协议驱动：装清单声明的版本，jar 落到共享类库池。
     *
     * @param protocol 协议驱动
     */
    private void installProtocol(DriverPackage protocol) {
        if (protocol == null) {
            return;
        }
        String version = this.versionCombo.value();
        if (StringUtil.isBlank(version)) {
            version = protocol.getVersion();
        }
        String selectedVersion = version;
        this.driverCombo.setDisable(true);
        this.versionCombo.setDisable(true);
        this.installButton.setDisable(true);
        this.progressBar.progress(0);
        this.progressLabel.text(ShellI18nHelper.driverProtocolInstalling(protocol.displayName()));
        ThreadUtil.start(() -> {
            try {
                DriverPackageInstaller.Installed installed =
                        ShellProtocolDriverRegistry.INSTANCE.install(protocol, selectedVersion,
                                text -> FXUtil.runLater(() -> {
                                    this.progressBar.progress(this.parseProgress(text));
                                    this.progressLabel.text(ShellI18nHelper.driverProtocolInstalling(
                                            protocol.displayName()) + "  " + text);
                                }));
                // 装完驱动要让连接前的校验重新判定，否则本次会话仍用旧结论
                for (String item : protocol.getProtocols()) {
                    ShellProtocolDriverGuard.forget(item);
                }
                // 协议业务代码在编译期就引用了这些类库，jar 必须接进应用类路径才用得上
                ShellDriverClassLoaders.append(protocol);
                // 自检刚装好的这套 jar：能脱离构建类路径加载出入口类，才算装对了
                ShellDriverClassLoaders.DriverJarCheck check =
                        ShellDriverClassLoaders.selfCheck(protocol);
                if (!check.loadable()) {
                    JulLog.warn("protocol driver self-check after install: " + check.describe());
                }
                FXUtil.runLater(() -> {
                    this.progressBar.progress(1);
                    if (this.onInstalled != null) {
                        this.onInstalled.accept(installed.version());
                    }
                    // 安装成功提示与 JDBC 一致，不再带版本号
                    MessageBox.okToast(ShellI18nHelper.driverInstallSuccess(), this.getWindow());
                    this.closeWindow();
                });
            } catch (Exception ex) {
                JulLog.warn("install protocol driver failed: " + protocol.getId(), ex);
                FXUtil.runLater(() -> {
                    this.driverCombo.setDisable(false);
                    this.versionCombo.setDisable(false);
                    this.updateInstallButton();
                    // 失败后不能留着「正在安装」的文案与 0 进度条，否则看着像还在装
                    this.progressBar.progress(0);
                    this.progressLabel.clear();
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
