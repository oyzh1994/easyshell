package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellDriverClassLoaders;
import cn.oyzh.easyshell.driver.ShellDriverDefaults;
import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellJdbcDriverDefaults;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
/**
 * Driver Version 控制器。
 *
 * @author oyzh
 * @since 2026-12-08
 */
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
     * <p>只列**已安装**的版本：这一页是「已装了哪些、逐版本管理」，还没装的版本
     * 由主列表的安装按钮引导，列在这里只会占满未安装的空行。协议驱动受类加载器
     * 限制一个进程只接一套 jar，装哪个版本在主列表/安装页决定。</p>
     */
    private void reload() {
        List<ShellDriverVersionItem> items = new ArrayList<>();
        if (this.driverItem != null) {
            if (this.driverItem.isProtocol()) {
                this.reloadProtocol(items);
            } else {
                // 主列表已经把同类型的版本线合并成一行，这里按原始声明逐条展开：
                // 只有这一页（和安装页）还能区分 MySQL 5.x / 6+ 这类分裂版本。
                // 必须用 registry 重读的最新版本线，不能用打开弹窗时传入的 driverItem 快照：
                // 移除只是删磁盘目录，快照里 JdbcDriverVersion.installed 仍是 true，
                // 用它渲染会让刚删掉的版本继续显示"已安装/默认"，再次点移除又因记录已不存在失败。
                items.addAll(buildJdbcVersionItems(this.freshJdbcLines()));
            }
        }
        this.bindTitle();
        this.versionTable.setItem(items);
        this.fillSizeTextAsync(items);
        // 没装过也允许打开列表：空表本身就是结论，不放警告、不关窗
        this.versionTable.setPlaceholder(items.isEmpty() && this.driverItem != null
                ? new FXLabel(ShellI18nHelper.driverNotInstalled(this.driverItem.getName())) : null);
    }

    /**
     * 异步计算已安装版本的文件大小并回填展示文本。
     *
     * <p>统计大小要逐个读磁盘文件（协议驱动的类库在共享池里，JDBC 版本在各自目录里），
     * 放在 FX 线程会卡住弹窗；后台计算字节数并格式化，属性回写回到 FX 线程。
     * 每次 reload 都生成新的行对象，旧任务即使迟到也只会改旧行的属性，不会覆盖当前列表。</p>
     *
     * @param items 版本行
     */
    static void fillSizeTextAsync(List<ShellDriverVersionItem> items) {
        if (items.isEmpty()) {
            return;
        }
        ThreadUtil.start(() -> {
            Map<ShellDriverVersionItem, String> sizes = new LinkedHashMap<>();
            for (ShellDriverVersionItem item : items) {
                long size = item.fileSize();
                sizes.put(item, size > 0 ? NumberUtil.formatSize(size, 2) : "");
            }
            FXUtil.runLater(() -> {
                for (Map.Entry<ShellDriverVersionItem, String> entry : sizes.entrySet()) {
                    entry.getKey().setSizeText(entry.getValue());
                }
            });
        });
    }

    /**
     * 从注册表重读当前驱动（按类型匹配）的版本线，拿到反映磁盘真实状态的对象。
     *
     * <p>{@code driverItem.getJdbcLines()} 是打开弹窗那一刻的快照，移除版本只删磁盘目录，
     * 快照里的 {@code JdbcDriverVersion.installed} 不会跟着变。每次 reload 都按驱动类型
     * 重新 load，才能拿到 installed 标志已刷新的版本线。同一类型的分裂版本线（如 MySQL
     * 5.x / 6+）在主列表被合并成一行，这里按类型整组取回，保证逐条展开仍然完整。</p>
     *
     * @return 最新的版本线列表，找不到返回空列表
     */
    List<JdbcDriver> freshJdbcLines() {
        List<JdbcDriver> lines = new ArrayList<>();
        if (this.driverItem == null || this.driverItem.isProtocol()) {
            return lines;
        }
        String type = this.driverItem.getType();
        for (JdbcDriver driver : this.driverManager.list()) {
            if (StringUtil.equals(type, driver.getType())) {
                lines.add(driver);
            }
        }
        return lines;
    }

    /**
     * 把版本线展开成已安装版本行。
     *
     * <p>只列 installed 为 true 的版本——移除后 registry 重读会把该标志刷成 false，
     * 对应行随之消失；传进来的必须是重读后的对象，旧快照会让已删版本继续显示。</p>
     *
     * @param lines 版本线
     * @return 已安装版本行
     */
    static List<ShellDriverVersionItem> buildJdbcVersionItems(List<JdbcDriver> lines) {
        List<ShellDriverVersionItem> items = new ArrayList<>();
        for (JdbcDriver driver : lines) {
            // 用户指定过默认版本就按它标记，否则跟清单/已装版本走（不显示默认标记）
            JdbcDriverVersion preferred = ShellJdbcDriverDefaults.preferredVersion(driver);
            for (JdbcDriverVersion version : driver.getVersions()) {
                if (version.isInstalled()) {
                    items.add(new ShellDriverVersionItem(driver, version,
                            preferred != null && preferred == version));
                }
            }
        }
        return items;
    }

    /**
     * 组织协议驱动的版本行：只列已安装的版本。
     *
     * @param items 结果列表
     */
    private void reloadProtocol(List<ShellDriverVersionItem> items) {
        DriverPackage driverPackage = this.driverItem.getDriverPackage();
        List<ShellProtocolDriverRegistry.ExternalVersion> installed =
                ShellProtocolDriverRegistry.INSTANCE.installedVersions(driverPackage);
        String active = ShellDriverClassLoaders.activeVersion(driverPackage);
        // 同一协议理论上可能拆成多条驱动线，只有当前驱动线才真正生效，
        // 否则两条线各自报自己的版本，看起来像两个都默认
        boolean activeLine = ShellProtocolDriverRegistry.INSTANCE.isActiveLine(driverPackage);
        // 已装版本逐个列出；清单没声明但用户自己导入过的版本也在这里，一样可管理
        for (ShellProtocolDriverRegistry.ExternalVersion external : installed) {
            String version = external.version();
            boolean isDefault = activeLine && active != null
                    && DriverVersions.compare(version, active) == 0;
            items.add(new ShellDriverVersionItem(driverPackage, version, external, isDefault));
        }
    }

    // 已由 ShellDriverVersionController#reloadProtocol 取代：版本页只列已安装版本，
    // 不再按清单声明逐个补装缺失行，也不需要查重；以下旧实现保留备查。
    // private static ShellProtocolDriverRegistry.ExternalVersion find(
    //         List<ShellProtocolDriverRegistry.ExternalVersion> installed, String version) {
    //     for (ShellProtocolDriverRegistry.ExternalVersion external : installed) {
    //         if (DriverVersions.compare(external.version(), version) == 0) {
    //             return external;
    //         }
    //     }
    //     return null;
    // }
    //
    // private static ShellDriverVersionItem findItem(List<ShellDriverVersionItem> items, String version) {
    //     for (ShellDriverVersionItem item : items) {
    //         if (DriverVersions.compare(item.getVersionText(), version) == 0) {
    //             return item;
    //         }
    //     }
    //     return null;
    // }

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
        if (item == null || !item.isInstalled() || item.isInvalid()) {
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
        String protocol = item.isProtocol() && !item.getDriverPackage().getProtocols().isEmpty()
                ? item.getDriverPackage().getProtocols().getFirst() : null;
        // 协议类库接进应用 ClassLoader 后撤不回来；删掉当前生效版本要提醒重启。
        String previousActive = protocol == null ? null
                : ShellProtocolDriverRegistry.INSTANCE.activeVersion(protocol);
        try {
            boolean removed;
            if (item.isProtocol()) {
                removed = ShellProtocolDriverRegistry.INSTANCE.remove(
                        item.getDriverPackage(), item.getVersionText());
                for (String itemProtocol : item.getDriverPackage().getProtocols()) {
                    ShellProtocolDriverGuard.forget(itemProtocol);
                }
            } else {
                removed = this.driverManager.removeVersion(item.getDriver(),
                        item.getVersion().getVersion(), item.getVersion().getSource());
            }
            if (!removed) {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                return;
            }
            if (item.isProtocol()) {
                String activeAfter = protocol == null ? null
                        : ShellProtocolDriverRegistry.INSTANCE.activeVersion(protocol);
                if (previousActive != null && !sameVersion(previousActive, activeAfter)) {
                    this.offerRestart(item.getDriverPackage(),
                            activeAfter == null ? item.getVersionText() : activeAfter);
                }
            } else {
                String preferred = ShellDriverDefaults.versionOf(
                        ShellJdbcDriverDefaults.driversDir(), item.getDriver().getId());
                if (StringUtil.isNotBlank(preferred)
                        && DriverVersions.compare(preferred, item.getVersion().getVersion()) == 0) {
                    ShellDriverDefaults.clearVersion(
                            ShellJdbcDriverDefaults.driversDir(), item.getDriver().getId());
                }
            }
            this.reloadChanged();
        } catch (Exception ex) {
            JulLog.warn("remove driver version failed", ex);
            MessageBox.error(this.message(ex), this.getWindow());
        }
    }

    /**
     * 把某个版本设为默认。
     *
     * <p>两种驱动的差别只在「什么时候生效」：</p>
     *
     * <ul>
     *   <li><b>JDBC</b>：每套 jar 有自己的类加载器，默认版本只影响之后新开的连接，立刻生效，
     *       不打断正在用的连接。</li>
     *   <li><b>协议</b>：类库是接进应用类路径的，一个 JVM 只装得下一套，换版本必须重启才换得
     *       过来——弹窗问一句，用户可以选稍后自己重启。</li>
     * </ul>
     *
     * @param item 版本行
     */
    private void setDefault(ShellDriverVersionItem item) {
        if (item == null || item.isDefault() || !item.isInstalled() || item.isInvalid()) {
            return;
        }
        if (item.isProtocol()) {
            this.applyProtocolDefault(item.getDriverPackage(), item.getVersionText());
        } else {
            this.applyJdbcDefault(item.getDriver(), item.getVersion());
        }
    }

    /**
     * 写入 JDBC 驱动的默认版本：不重启，下一个连接就按它挑 jar。
     *
     * @param driver  驱动
     * @param version 版本
     */
    private void applyJdbcDefault(JdbcDriver driver, JdbcDriverVersion version) {
        ShellJdbcDriverDefaults.setVersion(driver, version.getVersion());
        // 默认标记与状态由本页行直接反映，不再弹成功提示
        this.reloadChanged();
    }

    /**
     * 写入协议驱动的默认版本，并在需要时提示重启。
     *
     * @param driverPackage 协议驱动
     * @param version       版本号
     */
    private void applyProtocolDefault(DriverPackage driverPackage, String version) {
        // 先取切换前真正在用的版本：一个协议只有一条驱动线在跑，跨线切换也要提示重启
        String active = ShellProtocolDriverRegistry.INSTANCE.activeVersion(
                driverPackage.getProtocols().getFirst());
        boolean changed = active != null && DriverVersions.compare(active, version) != 0;
        // 同一协议的多条驱动线只能生效一条，记录写在这里的同时清掉其它线的
        ShellProtocolDriverRegistry.INSTANCE.setDefaultVersion(driverPackage, version);
        this.reloadChanged();
        if (changed) {
            this.offerRestart(driverPackage, version);
        }
    }

    /**
     * 版本文本是否表示同一版本；缺省按「不同」处理。
     *
     * @param left  左版本
     * @param right 右版本
     * @return 相同返回 true
     */
    private static boolean sameVersion(String left, String right) {
        if (StringUtil.isBlank(left) || StringUtil.isBlank(right)) {
            return StringUtil.isBlank(left) && StringUtil.isBlank(right);
        }
        return DriverVersions.compare(left, right) == 0;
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
