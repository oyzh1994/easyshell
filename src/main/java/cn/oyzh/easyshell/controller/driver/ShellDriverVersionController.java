package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstalledActionTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstalledTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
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
        this.bindTitle();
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
     */
    private void bindTitle() {
        if (this.driverItem == null) {
            return;
        }
        this.driverLabel.text(this.driverItem.getName());
        String meta = String.join("/", this.driverItem.getTags())
                + "  ·  " + ShellI18nHelper.driverCurrentVersion() + " " + this.driverItem.getRequiredText();
        this.driverMetaLabel.text(meta);
    }

    /**
     * 重新加载已安装版本。
     */
    private void reload() {
        List<ShellDriverVersionItem> items = new ArrayList<>();
        if (this.driverItem != null) {
            if (this.driverItem.isProtocol()) {
                DriverPackage driverPackage = this.driverItem.getDriverPackage();
                for (ShellProtocolDriverRegistry.ExternalVersion external :
                        ShellProtocolDriverRegistry.INSTANCE.installedVersions(driverPackage)) {
                    items.add(new ShellDriverVersionItem(driverPackage, external));
                }
            } else {
                JdbcDriver driver = this.driverItem.getDriver();
                for (JdbcDriverVersion version : driver.getVersions()) {
                    if (version.isInstalled()) {
                        items.add(new ShellDriverVersionItem(driver, version));
                    }
                }
            }
        }
        this.versionTable.setItem(items);
        // 没装过也允许打开列表：空表本身就是结论，不放警告、不关窗
        this.versionTable.setPlaceholder(items.isEmpty() && this.driverItem != null
                ? new FXLabel(ShellI18nHelper.driverNotInstalled(this.driverItem.getName())) : null);
    }

    /**
     * 打开版本目录。
     *
     * @param item 版本行
     */
    private void openVersion(ShellDriverVersionItem item) {
        if (item == null) {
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
        if (item == null) {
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
        if (item == null) {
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
