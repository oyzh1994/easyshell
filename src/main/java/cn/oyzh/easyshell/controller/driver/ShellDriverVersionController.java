package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverClassLoaders;
import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverDefaults;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstalledActionTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstalledTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellProcessUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.awt.Desktop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 驱动已安装版本列表：一个驱动装过哪些版本，逐版本打开 / 验证 / 移除。
 *
 * @author oyzh
 * @since 2026-12-08
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        cssUrls = "/css/driver/driver.css",
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "driver/shellDriverVersion.fxml"
)
public class ShellDriverVersionController extends StageController {

    /**
     * 需要展示的驱动行。
     */
    public static final String PROP_DRIVER_ITEM = "driverItem";

    @FXML
    private ShellDriverInstalledTableView versionTable;

    @FXML
    private FXLabel driverLabel;

    @FXML
    private FXLabel driverMetaLabel;

    private ShellDriverItem driverItem;

    private Consumer<Object> onChanged;

    private final JdbcDriverManager driverManager = ShellJdbcDriverContext.MANAGER;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.driverItem = this.getProp(PROP_DRIVER_ITEM);
        this.onChanged = this.getProp("onChanged");
        ShellDriverInstalledActionTableColumn.setOpenAction(this::openVersion);
        ShellDriverInstalledActionTableColumn.setVerifyAction(this::verifyVersion);
        ShellDriverInstalledActionTableColumn.setRemoveAction(this::removeVersion);
        ShellDriverInstalledActionTableColumn.setDefaultAction(this::setDefault);
        this.reload();
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.driverVersionListTitle();
    }

    /**
     * 写入标题与副标题。
     *
     * <p>副标题直接点明「现在生效的是哪个版本」：协议驱动一次只接一套 jar，
     * 装了几个版本都不重要，重要的是这个。</p>
     */
    private void bindTitle() {
        if (this.driverItem == null) {
            return;
        }
        this.driverLabel.text(this.driverItem.getName());
        String current = this.driverItem.isProtocol()
                ? ShellDriverClassLoaders.activeVersion(this.driverItem.getDriverPackage())
                : this.driverItem.getRequiredText();
        String meta = String.join("/", this.driverItem.getTags())
                + "  ·  " + ShellI18nHelper.driverCurrentVersion() + " "
                + (StringUtil.isBlank(current) ? "--" : current);
        this.driverMetaLabel.text(meta);
    }

    /**
     * 重新加载版本列表。
     *
     * <p>协议驱动把清单声明的版本全列出来（装没装都列）：一个协议只有一套 jar 能生效，
     * 「从几个版本里选一个」才是用户真正要做的决定，只列已安装的反而把选择藏起来了。</p>
     */
    private void reload() {
        List<ShellDriverVersionItem> items = new ArrayList<>();
        if (this.driverItem != null) {
            if (this.driverItem.isProtocol()) {
                this.reloadProtocol(items);
            } else {
                JdbcDriver driver = this.driverItem.getDriver();
                for (JdbcDriverVersion version : driver.getVersions()) {
                    if (version.isInstalled()) {
                        items.add(new ShellDriverVersionItem(driver, version));
                    }
                }
            }
        }
        this.bindTitle();
        this.versionTable.setItem(items);
        // 没装过也允许打开列表：空表本身就是结论，不放警告、不关窗
        this.versionTable.setPlaceholder(items.isEmpty() && this.driverItem != null
                ? new FXLabel(ShellI18nHelper.driverNotInstalled(this.driverItem.getName())) : null);
    }

    /**
     * 组织协议驱动的版本行。
     *
     * @param items 结果列表
     */
    private void reloadProtocol(List<ShellDriverVersionItem> items) {
        DriverPackage driverPackage = this.driverItem.getDriverPackage();
        List<ShellProtocolDriverRegistry.ExternalVersion> installed =
                ShellProtocolDriverRegistry.INSTANCE.installedVersions(driverPackage);
        String active = ShellDriverClassLoaders.activeVersion(driverPackage);
        List<String> declared = driverPackage.declaredVersions();
        if (declared.isEmpty()) {
            // 清单没声明版本（历史配置）：退回只列已安装的
            for (ShellProtocolDriverRegistry.ExternalVersion external : installed) {
                items.add(new ShellDriverVersionItem(driverPackage, external));
            }
            return;
        }
        for (String version : declared) {
            ShellProtocolDriverRegistry.ExternalVersion external = find(installed, version);
            boolean isDefault = active != null && DriverVersions.compare(version, active) == 0;
            items.add(new ShellDriverVersionItem(driverPackage, version, external, isDefault));
        }
        // 清单没声明但用户自己导入过的版本也要看得见，否则「移不掉、也选不了」
        for (ShellProtocolDriverRegistry.ExternalVersion external : installed) {
            if (findItem(items, external.version()) == null) {
                items.add(new ShellDriverVersionItem(driverPackage, external));
            }
        }
    }

    /**
     * 在已安装版本里找指定版本。
     *
     * @param installed 已安装版本
     * @param version   版本号
     * @return 版本目录信息，未安装返回 null
     */
    private static ShellProtocolDriverRegistry.ExternalVersion find(
            List<ShellProtocolDriverRegistry.ExternalVersion> installed, String version) {
        for (ShellProtocolDriverRegistry.ExternalVersion external : installed) {
            if (DriverVersions.compare(external.version(), version) == 0) {
                return external;
            }
        }
        return null;
    }

    /**
     * 在版本行里找指定版本。
     *
     * @param items   版本行
     * @param version 版本号
     * @return 命中返回该行，没有返回 null
     */
    private static ShellDriverVersionItem findItem(List<ShellDriverVersionItem> items, String version) {
        for (ShellDriverVersionItem item : items) {
            if (DriverVersions.compare(item.getVersionText(), version) == 0) {
                return item;
            }
        }
        return null;
    }

    /**
     * 打开版本目录。
     *
     * @param item 版本行
     */
    private void openVersion(ShellDriverVersionItem item) {
        if (item == null || !item.isInstalled()) {
            return;
        }
        Path dir;
        if (item.isProtocol()) {
            dir = item.getExternal().dir();
        } else {
            dir = ShellJdbcDriverContext.REGISTRY.versionDir(item.getDriver(), item.getVersion());
        }
        if (dir == null) {
            return;
        }
        try {
            Desktop.getDesktop().open(dir.toFile());
        } catch (Exception ex) {
            JulLog.debug("open driver directory failed", ex);
            MessageBox.error(ShellI18nHelper.driverOpenDirFail(this.message(ex)), this.getWindow());
        }
    }

    /**
     * 验证单个版本。
     *
     * @param item 版本行
     */
    private void verifyVersion(ShellDriverVersionItem item) {
        if (item == null || !item.isInstalled()) {
            return;
        }
        if (item.isProtocol()) {
            for (String protocol : item.getDriverPackage().getProtocols()) {
                if (!ShellProtocolDriverGuard.verifyBeforeConnect(protocol, this.getWindow())) {
                    return;
                }
            }
            MessageBox.info(ShellI18nHelper.driverVerifySuccess(item.getVersionText()),
                    this.getWindow());
            return;
        }
        ThreadUtil.start(() -> {
            try {
                JdbcDriverManager.VerifyResult result = this.driverManager.verify(
                        item.getDriver(), item.getVersion().getVersion(),
                        item.getVersion().getSource());
                FXUtil.runLater(() -> {
                    if (result.success()) {
                        MessageBox.info(ShellI18nHelper.driverVerifySuccess(result.message()),
                                this.getWindow());
                    } else {
                        MessageBox.error(ShellI18nHelper.driverVerifyFail(result.message()),
                                this.getWindow());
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
     * 移除单个版本。
     *
     * @param item 版本行
     */
    private void removeVersion(ShellDriverVersionItem item) {
        if (item == null || !item.isInstalled()) {
            return;
        }
        String label = item.getName() + " " + item.getVersionText();
        if (!MessageBox.confirm(ShellI18nHelper.driverConfirmRemove(label), this.getWindow())) {
            return;
        }
        try {
            boolean removed;
            if (item.isProtocol()) {
                removed = ShellProtocolDriverRegistry.INSTANCE.remove(
                        item.getDriverPackage(), item.getVersionText());
                for (String protocol : item.getDriverPackage().getProtocols()) {
                    ShellProtocolDriverGuard.forget(protocol);
                }
            } else {
                removed = this.driverManager.removeVersion(item.getDriver(),
                        item.getVersion().getVersion(), item.getVersion().getSource());
            }
            if (!removed) {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                return;
            }
            this.reloadChanged();
        } catch (Exception ex) {
            JulLog.warn("remove driver version failed", ex);
            MessageBox.error(this.message(ex), this.getWindow());
        }
    }

    /**
     * 把某个版本设为默认（生效）版本。
     *
     * <p>协议类库是接进应用类路径生效的，一个 JVM 只装得下一套，所以「换版本」等价于
     * 「换默认 + 重启」。没装的版本先下载，装完再设——用户的心智模型是「我要用这个」，
     * 不该逼他先去安装页再来这里。</p>
     *
     * @param item 版本行
     */
    private void setDefault(ShellDriverVersionItem item) {
        if (item == null || !item.isProtocol() || item.isDefault()) {
            return;
        }
        DriverPackage driverPackage = item.getDriverPackage();
        String version = item.getVersionText();
        if (item.isInstalled()) {
            this.applyDefault(driverPackage, version);
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.driverDefaultInstallConfirm(
                driverPackage.displayName(), version), this.getWindow())) {
            return;
        }
        this.installAndSetDefault(driverPackage, version);
    }

    /**
     * 下载安装指定版本，装完设为默认。
     *
     * @param driverPackage 协议驱动
     * @param version       版本号
     */
    private void installAndSetDefault(DriverPackage driverPackage, String version) {
        this.versionTable.setDisable(true);
        ThreadUtil.start(() -> {
            try {
                ShellProtocolDriverRegistry.INSTANCE.install(driverPackage, version, text -> {
                });
                for (String protocol : driverPackage.getProtocols()) {
                    ShellProtocolDriverGuard.forget(protocol);
                }
                // 之前一个版本都没装时，这一步就能生效；已经跑着另一套时必须重启才换得过来
                ShellDriverClassLoaders.append(driverPackage);
                FXUtil.runLater(() -> {
                    this.versionTable.setDisable(false);
                    this.applyDefault(driverPackage, version);
                });
            } catch (Exception ex) {
                JulLog.warn("install protocol driver version failed", ex);
                FXUtil.runLater(() -> {
                    this.versionTable.setDisable(false);
                    MessageBox.error(ShellI18nHelper.driverInstallFail(message(ex)), this.getWindow());
                });
            }
        });
    }

    /**
     * 写入默认版本记录，并在需要时提示重启。
     *
     * @param driverPackage 协议驱动
     * @param version       版本号
     */
    private void applyDefault(DriverPackage driverPackage, String version) {
        // 先取切换前的生效版本：装第一个版本时它已经是新版本，不需要重启
        String active = ShellDriverClassLoaders.activeVersion(driverPackage);
        boolean changed = active == null || DriverVersions.compare(active, version) != 0;
        ShellProtocolDriverDefaults.setVersion(ShellProtocolDriverRegistry.INSTANCE.driversDir(),
                driverPackage.getId(), version);
        this.reloadChanged();
        if (changed) {
            this.offerRestart(driverPackage, version);
        }
    }

    /**
     * 提示重启：切换只在下次启动时生效，但不强制用户立刻重启。
     *
     * @param driverPackage 协议驱动
     * @param version       版本号
     */
    private void offerRestart(DriverPackage driverPackage, String version) {
        boolean restart = MessageBox.confirm(ShellI18nHelper.driverDefaultRestartTip(
                driverPackage.displayName(), version), this.getWindow());
        if (restart) {
            ShellProcessUtil.restartApplication();
        }
    }

    /**
     * 刷新本页并通知调用方。
     */
    private void reloadChanged() {
        if (this.onChanged != null) {
            this.onChanged.accept(true);
        }
        this.reload();
    }

    /**
     * 关闭页面。
     */
    @FXML
    private void close() {
        this.closeWindow();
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
