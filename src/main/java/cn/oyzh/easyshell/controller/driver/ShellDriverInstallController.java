package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverTarget;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverDefaults;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellJdbcDriverDefaults;
import cn.oyzh.easyshell.driver.ShellProtocolDriverInstallFlow;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallChoice;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallGroup;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellProcessUtil;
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
/**
 * Driver Install 控制器。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverInstallController extends StageController {

    /**
     * 需要预选的数据库类型。
     */
    public static final String PROP_DRIVER_TYPE = "driverType";

    /**
     * 需要预选的驱动标识（驱动页选中行的标识），可为空。
     */
    public static final String PROP_DRIVER_ID = "driverId";

    /**
     * 是否为版本不一致触发的升级页：默认按安装页显示，必要时（真实使用拦截 / 驱动页
     * 行内「升级」）把标题与主按钮文案切到「升级」。
     */
    public static final String PROP_DRIVER_UPGRADE = "driverUpgrade";

    private static final Pattern DRIVER_NAME = Pattern.compile(
            "^(.+?)\\s+(\\d+(?:\\.\\d+)*(?:\\.x)?)$");

    @FXML
    private FXComboBox<ShellDriverInstallGroup> driverCombo;

    @FXML
    private FXComboBox<ShellDriverInstallGroup.Variant> serverCombo;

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

    private List<ShellDriverInstallGroup> groups = List.of();

    private ShellDriverInstallGroup group;

    private ShellDriverInstallGroup.Variant variant;

    private ShellDriverInstallChoice choice;

    private JdbcDriver driver;

    private DriverPackage protocolDriver;

    private Consumer<Object> onInstalled;

    private int versionRequestId;

    /**
     * 是否正在安装驱动，期间禁止切换任何选择项。
     */
    private boolean installing;

    private final JdbcDriverManager driverManager = ShellJdbcDriverContext.MANAGER;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.onInstalled = this.getProp("onInstalled");
        this.applyUpgradeMode(Boolean.TRUE.equals(this.getProp(PROP_DRIVER_UPGRADE)));
        this.progressBar.progress(0);
        this.progressLabel.clear();
        this.initDriverCombo(this.getProp(PROP_DRIVER_TYPE), this.getProp(PROP_DRIVER_ID));
        this.serverCombo.valueProperty().addListener((observable, oldValue, newValue) ->
                this.switchVariant(newValue));
        this.versionCombo.valueProperty().addListener((observable, oldValue, newValue) -> {
            this.updateProtocolMeta();
            this.updateInstallButton();
        });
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
        List<JdbcDriver> jdbc = this.driverManager.list();
        List<ShellDriverInstallChoice> choices = new ArrayList<>();
        for (JdbcDriver target : jdbc) {
            if (target.isCustom() || !target.isAutoDownload()
                    || StringUtil.isBlank(target.getMaven())) {
                continue;
            }
            choices.add(ShellDriverInstallChoice.ofJdbc(target, driverComboText(target)));
        }
        // 协议驱动同样从仓库安装，只允许清单绑定的版本；一个协议一条声明，
        // 名称本身就是协议，下拉里不再拼「名称 · 协议」这类冗余后缀
        List<ShellDriverInstallGroup> groups = new ArrayList<>(ShellDriverInstallGroup.ofJdbc(jdbc));
        for (DriverPackage protocol : ShellProtocolDriverRegistry.INSTANCE.drivers()) {
            if (!protocol.isAutoDownload()) {
                continue;
            }
            choices.add(ShellDriverInstallChoice.ofProtocol(protocol, protocol.displayName()));
            groups.add(ShellDriverInstallGroup.ofProtocol(protocol));
        }
        this.groups = groups;
        this.driverCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(ShellDriverInstallGroup item) {
                return item == null ? "" : item.label();
            }

            @Override
            public ShellDriverInstallGroup fromString(String text) {
                return null;
            }
        });
        this.driverCombo.getItems().setAll(groups);
        this.driverCombo.valueProperty().addListener((observable, oldValue, newValue) ->
                this.switchGroup(newValue, null));
        if (groups.isEmpty()) {
            this.installButton.setDisable(true);
            this.serverCombo.setDisable(true);
            MessageBox.warn(ShellI18nHelper.driverNoVersions(), this.getWindow());
            return;
        }
        ShellDriverInstallChoice initial = initialChoice(choices, driverType, driverId);
        ShellDriverInstallGroup initialGroup = this.findGroup(initial);
        if (initialGroup == null) {
            initialGroup = groups.getFirst();
        }
        this.driverCombo.value(initialGroup);
        // 下拉已有初值时属性监听不会触发，这里显式同步一次
        this.switchGroup(initialGroup, initial);
    }

    /**
     * 找到驱动声明所属的安装分组。
     *
     * @param choice 驱动声明，可为空
     * @return 所属分组，未找到返回 null
     */
    private ShellDriverInstallGroup findGroup(ShellDriverInstallChoice choice) {
        if (choice == null) {
            return null;
        }
        for (ShellDriverInstallGroup item : this.groups) {
            if (item.contains(choice)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 切换安装分组：同类型驱动合并为一项，服务端版本另起一个下拉。
     *
     * @param group     选中的分组
     * @param preferred 需要优先选中的驱动声明，可为空
     */
    private void switchGroup(ShellDriverInstallGroup group, ShellDriverInstallChoice preferred) {
        this.group = group;
        this.variant = null;
        this.choice = null;
        this.driver = null;
        this.protocolDriver = null;
        if (group == null) {
            this.serverCombo.getItems().clear();
            this.serverCombo.setDisable(true);
            this.versionCombo.getItems().clear();
            this.versionCombo.setDisable(true);
            this.installButton.setDisable(true);
            this.driverLabel.clear();
            this.driverMetaLabel.clear();
            return;
        }
        this.driverLabel.text(group.label());
        this.serverCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(ShellDriverInstallGroup.Variant item) {
                return item == null ? "" : item.serverVersion();
            }

            @Override
            public ShellDriverInstallGroup.Variant fromString(String text) {
                return null;
            }
        });
        this.serverCombo.getItems().setAll(group.variants());
        this.serverCombo.setDisable(this.installing || group.variants().isEmpty());
        ShellDriverInstallGroup.Variant initial = null;
        if (preferred != null) {
            for (ShellDriverInstallGroup.Variant item : group.variants()) {
                if (item.choice() == preferred) {
                    initial = item;
                    break;
                }
            }
        }
        if (initial == null) {
            initial = group.defaultVariant();
        }
        this.serverCombo.value(initial);
        // 下拉已有初值时属性监听不会触发，这里显式同步一次
        this.switchVariant(initial);
    }

    /**
     * 切换服务端版本：按范围确定用哪条驱动声明，再加载对应的版本列表。
     *
     * @param variant 选中的服务端版本，可为空
     */
    private void switchVariant(ShellDriverInstallGroup.Variant variant) {
        // 下拉赋值与显式同步会各触发一次，重复切会白跑一遍仓库版本查询
        if (variant != null && variant == this.variant && variant.choice() == this.choice) {
            return;
        }
        this.variant = variant;
        if (variant == null) {
            this.choice = null;
            this.driver = null;
            this.protocolDriver = null;
            this.versionCombo.getItems().clear();
            this.versionCombo.setDisable(true);
            this.installButton.setDisable(true);
            return;
        }
        this.choice = variant.choice();
        this.progressLabel.clear();
        if (variant.isProtocol()) {
            this.switchProtocol(variant.choice().protocol(), variant.versions());
            return;
        }
        this.switchJdbc(variant.choice().driver());
    }

    /**
     * 切换安装 / 升级模式：默认标题与主按钮叫「安装」，版本不一致触发时改叫「升级」。
     *
     * @param upgrade 升级模式返回 true
     */
    public void applyUpgradeMode(boolean upgrade) {
        this.setProp(PROP_DRIVER_UPGRADE, upgrade);
        if (this.installButton != null) {
            this.installButton.setText(upgrade
                    ? ShellI18nHelper.driverUpgrade() : ShellI18nHelper.driverInstall());
        }
        this.setTitle(upgrade ? ShellI18nHelper.driverUpgradeTitle()
                : ShellI18nHelper.driverInstallTitle());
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
        List<ShellDriverInstallChoice> choices = this.flatChoices();
        ShellDriverInstallChoice selected = initialChoice(choices, driverType);
        this.applySelected(selected);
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
        ShellDriverInstallChoice selected = initialChoice(this.flatChoices(), null, driverId);
        this.applySelected(selected);
    }

    /**
     * 全部驱动声明，按分组顺序展开。
     *
     * @return 驱动声明列表
     */
    private List<ShellDriverInstallChoice> flatChoices() {
        List<ShellDriverInstallChoice> result = new ArrayList<>();
        for (ShellDriverInstallGroup item : this.groups) {
            for (ShellDriverInstallGroup.Variant variant : item.variants()) {
                if (!result.contains(variant.choice())) {
                    result.add(variant.choice());
                }
            }
        }
        return result;
    }

    /**
     * 页面已打开时重新选中指定驱动：先定位分组，再定位服务端版本。
     *
     * @param selected 驱动声明，为空表示不处理
     */
    private void applySelected(ShellDriverInstallChoice selected) {
        if (selected == null) {
            return;
        }
        ShellDriverInstallGroup target = this.findGroup(selected);
        if (target == null) {
            return;
        }
        if (target == this.group) {
            for (ShellDriverInstallGroup.Variant item : target.variants()) {
                if (item.choice() == selected) {
                    this.serverCombo.value(item);
                    this.switchVariant(item);
                    return;
                }
            }
        }
        this.driverCombo.value(target);
        this.switchGroup(target, selected);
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

    // 已由 switchGroup/switchVariant 取代：驱动下拉现在选的是分组，服务端版本另起一个下拉，
    // 直接切换单条驱动声明会绕过范围筛选。整段注释保留，待确认无引用后清理。
//    private void switchChoice(ShellDriverInstallChoice choice) {
//        this.choice = choice;
//        this.driver = null;
//        this.protocolDriver = null;
//        this.versionCombo.getItems().clear();
//        this.versionCombo.setDisable(true);
//        this.installButton.setDisable(true);
//        if (choice == null) {
//            this.driverLabel.clear();
//            this.driverMetaLabel.clear();
//            this.driverMetaLabel.setTipText(null);
//            return;
//        }
//        if (choice.isProtocol()) {
//            this.switchProtocol(choice.protocol());
//            return;
//        }
//        this.switchJdbc(choice.driver());
//    }

    /**
     * 切换到协议驱动：版本来自清单声明的版本列表。
     *
     * <p>协议驱动只允许安装清单声明过的版本，所以版本一栏是清单声明的集合，
     * 不是仓库里有什么就列什么。同一协议的多个版本可能是「互不兼容的服务端线」
     * （MongoDB 4.7.2/4.11.5/5.17.0 的服务端下限分别是 2.6/3.6/4.2），
     * 因此版本项直接带上服务端范围，副标题给出当前版本的适用说明。</p>
     *
     * @param protocol 协议驱动
     * @param allowed  当前服务端版本范围允许的版本，为空时不过滤
     */
    private void switchProtocol(DriverPackage protocol, List<String> allowed) {
        this.protocolDriver = protocol;
        this.driverMetaLabel.clear();
        this.driverMetaLabel.setTipText(null);
        List<String> versions = allowed == null || allowed.isEmpty()
                ? protocol.declaredVersions() : allowed;
        this.versionCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(String version) {
                return version == null ? "" : versionText(protocol, version);
            }

            @Override
            public String fromString(String text) {
                return null;
            }
        });
        this.versionCombo.getItems().setAll(versions);
        String defaultVersion = protocol.getVersion();
        String initialVersion = StringUtil.isNotBlank(defaultVersion) && versions.contains(defaultVersion)
                ? defaultVersion : (versions.isEmpty() ? null : versions.getFirst());
        this.versionCombo.value(initialVersion);
        this.versionCombo.setDisable(versions.isEmpty());
        // 进度区只在真正开始下载时写文案，选中阶段保持空白
        this.progressLabel.clear();
        this.updateProtocolMeta();
        this.updateInstallButton();
    }

    /**
     * 版本项文本：版本号 + 该版本支持的服务端范围。
     *
     * <p>范围只由版本号与符号组成（如 {@code 2.6+}），不需要翻译；
     * 产品名直接用清单里的显示名。未声明范围的版本原样显示。</p>
     *
     * @param protocol 协议驱动
     * @param version  版本号
     * @return 版本项文本
     */
    static String versionText(DriverPackage protocol, String version) {
        DriverTarget target = protocol == null ? null : protocol.target(version);
        String range = target == null ? "" : target.serverRange();
        if (StringUtil.isBlank(range)) {
            return version;
        }
        return version + "  ·  " + protocol.displayName() + " "
                + ShellDriverInstallGroup.displayRange(range);
    }

    /**
     * 刷新副标题：显示选中协议版本的服务端范围。
     *
     * <p>范围就是全部说明，版本列表与驱动页用的都是它；清单若额外声明了说明才附加，
     * 当前清单不再声明（静态资源里的文案跟不上界面语言）。</p>
     *
     * <p>只在协议驱动下生效；JDBC 分支的副标题由 {@link #switchJdbc} 自己写。</p>
     */
    private void updateProtocolMeta() {
        if (this.protocolDriver == null) {
            return;
        }
        String version = this.versionCombo.value();
        DriverTarget target = this.protocolDriver.target(version);
        if (target == null || !target.hasServerRange()) {
            this.driverMetaLabel.clear();
            this.driverMetaLabel.setTipText(null);
            return;
        }
        String meta = this.protocolDriver.displayName() + " "
                + ShellDriverInstallGroup.displayRange(target.serverRange());
        if (StringUtil.isNotBlank(target.getNotes())) {
            meta += "  ·  " + target.getNotes();
        }
        // 副标题只有一行，说明文字长，用 tooltip 给全文
        this.driverMetaLabel.text(meta);
        this.driverMetaLabel.setTipText(meta);
    }

    /**
     * 切换到 JDBC 驱动：异步加载仓库可用版本。
     *
     * @param driver JDBC 驱动
     */
    private void switchJdbc(JdbcDriver driver) {
        this.driver = driver;
        // 协议驱动的转换器会拼上服务端范围，切回 JDBC 必须撤掉
        this.versionCombo.setConverter(null);
        if (driver == null) {
            this.driverLabel.clear();
            this.driverMetaLabel.clear();
            this.driverMetaLabel.setTipText(null);
            return;
        }
        // 标题显示合并后的分组名（MySQL 而不是 MySQL 5.x），代际由服务端版本下拉表达
        this.driverLabel.text(this.group == null ? driverComboText(driver) : this.group.label());
        String meta = driver.getMaven() + "  ·  " + driver.getType();
        if (StringUtil.isNotBlank(driver.getJdkTarget())) {
            meta += "  ·  JDK " + driver.getJdkTarget();
        }
        if (!JdbcDriverUtil.isJdkCompatible(driver)) {
            meta += "  ·  " + ShellI18nHelper.driverJdkIncompatible(
                    driver.getJdkTarget(), Runtime.version().feature());
        }
        this.driverMetaLabel.text(meta);
        this.driverMetaLabel.setTipText(meta);
        this.loadVersions(driver);
    }

    /**
     * 异步加载所选驱动的仓库可用版本。
     *
     * @param target 目标
     */
    private void loadVersions(JdbcDriver target) {
        int requestId = ++this.versionRequestId;
        // 选择版本阶段不再占位提示：协议驱动没有这句文案，JDBC 也保持一致，
        // 进度区只在真正下载时显示内容
        this.progressLabel.clear();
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
        this.versionCombo.setDisable(this.installing);
        this.updateInstallButton();
    }

    /**
     * 升级成功后把刚装的版本记为默认版本。
     *
     * <p>升级装的是清单声明版本——程序适配的最佳版本，装完即设为默认，避免下次新开连接
     * 仍按旧默认挑旧 jar。只有升级模式才写：普通安装由用户自己挑版本（例如按服务端版本
     * 选旧版），不该覆盖他既有的默认选择。协议驱动由公共安装流程写默认，不走这里。</p>
     *
     * @param driversDir 驱动根目录
     * @param driver     安装的 JDBC 驱动线
     * @param version    刚装的版本
     * @param upgrade    是否升级模式
     */
    static void applyUpgradeDefault(java.nio.file.Path driversDir, JdbcDriver driver,
                                    String version, boolean upgrade) {
        if (!upgrade || driver == null || StringUtil.isBlank(version)) {
            return;
        }
        ShellDriverDefaults.setVersion(driversDir, driver.getId(), version);
    }

    /**
     * 更新InstallButton
     */
    private void updateInstallButton() {
        this.installButton.setDisable(this.installing || this.choice == null
                || this.versionCombo.isDisable()
                || StringUtil.isBlank(this.versionCombo.value()));
    }

    /**
     * 切换安装期间的控件禁用状态：三个下拉与主按钮一起禁用，失败后按当前分组恢复。
     *
     * @param installing 是否正在安装
     */
    void setInstalling(boolean installing) {
        this.installing = installing;
        this.driverCombo.setDisable(installing);
        this.serverCombo.setDisable(installing || this.group == null
                || this.group.variants().isEmpty());
        this.versionCombo.setDisable(installing || this.versionCombo.getItems().isEmpty());
        this.updateInstallButton();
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
        this.setInstalling(true);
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
                    // 升级装的是清单声明版本（程序适配的最佳版本），装完即记为默认；
                    // 普通安装由用户自己挑版本，不覆盖既有默认。协议驱动由公共流程写默认。
                    applyUpgradeDefault(ShellJdbcDriverDefaults.driversDir(), this.driver, version,
                            Boolean.TRUE.equals(this.getProp(PROP_DRIVER_UPGRADE)));
                    if (this.onInstalled != null) {
                        this.onInstalled.accept(version);
                    }
                    MessageBox.okToast(ShellI18nHelper.driverInstallSuccess(), this.getWindow());
                    this.closeWindow();
                });
            } catch (Exception ex) {
                JulLog.debug("install driver version failed", ex);
                FXUtil.runLater(() -> {
                    this.setInstalling(false);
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
        this.setInstalling(true);
        this.progressBar.progress(0);
        this.progressLabel.text(ShellI18nHelper.driverProtocolInstalling(protocol.displayName()));
        ThreadUtil.start(() -> {
            try {
                // 下载、清守卫缓存、接类路径、写默认版本与判断是否换套都收在公共流程里，
                // 与驱动列表的一键升级共用，避免两条入口的收尾步骤走偏
                ShellProtocolDriverInstallFlow.Result result =
                        ShellProtocolDriverInstallFlow.install(protocol, selectedVersion,
                                text -> FXUtil.runLater(() -> {
                                    this.progressBar.progress(this.parseProgress(text));
                                    this.progressLabel.text(ShellI18nHelper.driverProtocolInstalling(
                                            protocol.displayName()) + "  " + text);
                                }));
                FXUtil.runLater(() -> {
                    this.progressBar.progress(1);
                    if (this.onInstalled != null) {
                        this.onInstalled.accept(result.version());
                    }
                    // 安装成功提示与 JDBC 一致，不再带版本号
                    MessageBox.okToast(ShellI18nHelper.driverInstallSuccess(), this.getWindow());
                    this.closeWindow();
                    // 从另一条版本线换过来的，jar 已经换了一套，重启才用得上
                    if (result.switched()) {
                        this.offerRestart(protocol, result.version());
                    }
                });
            } catch (Exception ex) {
                JulLog.warn("install protocol driver failed: " + protocol.getId(), ex);
                FXUtil.runLater(() -> {
                    this.setInstalling(false);
                    // 失败后不能留着「正在安装」的文案与 0 进度条，否则看着像还在装
                    this.progressBar.progress(0);
                    this.progressLabel.clear();
                    MessageBox.error(ShellI18nHelper.driverInstallFail(message(ex)), this.getWindow());
                });
            }
        });
    }

    /**
     * 提示重启：协议驱动换了另一套 jar，只有下次启动才会真正用上。
     *
     * @param protocol 协议驱动
     * @param version  版本号
     */
    private void offerRestart(DriverPackage protocol, String version) {
        boolean restart = MessageBox.confirm(ShellI18nHelper.driverDefaultRestartTip(
                protocol.displayName(), version), this.getWindow());
        if (restart) {
            ShellProcessUtil.restartApplication();
        }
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
        return Boolean.TRUE.equals(this.getProp(PROP_DRIVER_UPGRADE))
                ? ShellI18nHelper.driverUpgradeTitle() : ShellI18nHelper.driverInstallTitle();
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
