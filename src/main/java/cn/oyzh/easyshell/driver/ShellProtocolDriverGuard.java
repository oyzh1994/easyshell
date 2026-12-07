package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersionCheck;
import cn.oyzh.common.driver.DriverVersionStatus;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.controller.driver.ShellDriverInstallController;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 协议驱动版本一致性守护。
 *
 * <p>协议类库与应用编译期版本强绑定，升级应用后用户手里的驱动可能过期。
 * 校验分两处触发：启动时汇总一次写日志并缓存结论；发起连接时按协议提示一次，
 * 不重复打扰。是否阻断由清单里的 {@code strict} 决定，默认只提示。</p>
 *
 * <p>「未安装」不在启动时汇总：用户可能根本不使用该协议，逐个提示只会造成噪音；
 * 真要用到它时会在发起连接那一步提示。</p>
 *
 * @author oyzh
 * @since 2026-12-07
 */
public final class ShellProtocolDriverGuard {

    /**
     * 本次会话已提示过的协议，避免反复弹窗。
     */
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    /**
     * 本次会话已校验通过（或已提示过）的协议，避免每次打开连接都扫驱动目录。
     */
    private static final Set<String> VERIFIED = ConcurrentHashMap.newKeySet();

    /**
     * 启动时发现的问题，供主界面汇总提示。
     */
    private static volatile List<DriverVersionCheck> startupProblems = List.of();

    /**
     * 构造ShellProtocolDriverGuard实例
     */
    private ShellProtocolDriverGuard() {
    }

    /**
     * 启动时校验全部协议驱动，结论写入日志并缓存。
     */
    public static void verifyAtStartup() {
        List<DriverVersionCheck> problems = new ArrayList<>();
        try {
            for (DriverVersionCheck check : ShellProtocolDriverRegistry.INSTANCE.checks()) {
                // 只汇总「装了但版本对不上」的情况：版本偏低、无法识别，
                // 以及高于期望（说明当前应用该升级了）
                if (check == null || !mismatch(check.status())) {
                    continue;
                }
                problems.add(check);
                JulLog.warn("protocol driver mismatch: " + check.describe());
            }
        } catch (Exception ex) {
            JulLog.warn("verify protocol drivers failed", ex);
        }
        startupProblems = List.copyOf(problems);
    }

    /**
     * 是否为「已安装但与清单版本不一致」。
     *
     * @param status 结论状态
     * @return 不一致返回 true
     */
    private static boolean mismatch(DriverVersionStatus status) {
        return status == DriverVersionStatus.OUTDATED
                || status == DriverVersionStatus.NEWER
                || status == DriverVersionStatus.UNKNOWN_VERSION;
    }

    /**
     * 启动时发现的不一致结论。
     *
     * @return 结论列表
     */
    public static List<DriverVersionCheck> startupProblems() {
        return startupProblems;
    }

    /**
     * 判断协议驱动是否被阻断使用。
     *
     * @param protocol 协议标识
     * @return 阻断返回 true
     */
    public static boolean isBlocked(String protocol) {
        DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(
                ShellProtocolDriverRegistry.protocolOf(protocol));
        return check != null && check.isBlocking();
    }

    /**
     * 发起连接前校验协议驱动，不一致时提示一次。
     *
     * @param protocol 协议标识
     * @param owner    提示窗口的 owner，可为空
     * @return 允许继续返回 true；被阻断返回 false
     */
    public static boolean verifyBeforeConnect(String protocol, Window owner) {
        if (protocol == null) {
            return true;
        }
        // 连接类型先归一到协议：S3/MinIO/COS/OSS/OBS 共用 s3 协议驱动
        String key = ShellProtocolDriverRegistry.protocolOf(protocol)
                .toLowerCase(java.util.Locale.ROOT);
        // 打开连接是高频动作，校验结论按会话缓存，装完驱动后再失效
        if (VERIFIED.contains(key)) {
            return true;
        }
        DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(key);
        if (check == null || !check.needsUpgrade()) {
            VERIFIED.add(key);
            return true;
        }
        // 未安装：协议类库已经外置（pom 为 provided、打包排除），应用类路径上没有这些类，
        // 先请用户装驱动再发起连接。开发态或仍把类库打在发行包里的环境可以直接用，
        // 所以这里再确认一次类是否真的加载不到，避免把能跑的连接挡在门外。
        if (check.status() == DriverVersionStatus.MISSING) {
            if (classpathAvailable(key)) {
                VERIFIED.add(key);
                return true;
            }
            DriverVersionCheck missing = check;
            FXUtil.runLater(() -> reportMissing(key, missing, owner));
            return false;
        }
        if (check.isBlocking()) {
            MessageBox.warn(mismatchMessage(check), owner);
            return false;
        }
        // 「建议升级」这种软提示先不在主界面弹窗，具体提示方式待定；
        // 结论写日志，驱动页的状态列已经是可视化入口
        // if (WARNED.add(key)) {
        //     MessageBox.warn(mismatchMessage(check), owner);
        // }
        WARNED.add(key);
        JulLog.warn("protocol driver suggestion: " + check.describe());
        VERIFIED.add(key);
        return true;
    }

    /**
     * 未安装驱动时的提示与安装引导。
     *
     * <p>提示每会话只弹一次，安装页每次都会打开或前置：用户关掉安装页后又点了连接，
     * 应该还能直接回到安装页，而不是只看到「被拦下」。</p>
     *
     * @param protocol 协议标识
     * @param check    结论
     * @param owner    提示窗口的 owner，可为空
     */
    private static void reportMissing(String protocol, DriverVersionCheck check, Window owner) {
        if (WARNED.add(protocol)) {
            MessageBox.warn(ShellI18nHelper.driverProtocolMissing(check.name(), check.expected()), owner);
        }
        JulLog.warn("protocol driver missing: " + check.describe());
        openInstall(check.driverId());
    }

    /**
     * 打开驱动安装页，默认选中指定驱动并落在清单声明的版本上。
     *
     * @param driverId 驱动标识（协议驱动即协议标识）
     */
    public static void openInstall(String driverId) {
        if (StringUtil.isBlank(driverId)) {
            return;
        }
        try {
            StageAdapter stage = StageManager.parseStage(ShellDriverInstallController.class);
            stage.setProp(ShellDriverInstallController.PROP_DRIVER_TYPE, driverId);
            stage.setProp(ShellDriverInstallController.PROP_DRIVER_ID, driverId);
            if (stage.isShowing()) {
                stage.front();
                if (stage.controller() instanceof ShellDriverInstallController controller) {
                    controller.applyDriver(driverId);
                }
            } else {
                stage.display();
            }
        } catch (Exception ex) {
            JulLog.warn("open driver install page failed", ex);
        }
    }

    /**
     * 判断协议的类库是否还在应用类路径上。
     *
     * <p>类库已从发行包移出，正常发行版里这里是 false；开发态（IDE 把 provided 依赖
     * 放进运行类路径）或临时仍打包类库的构建里是 true，此时驱动目录没有记录也能连。</p>
     *
     * @param protocol 协议标识
     * @return 类路径上有入口类返回 true
     */
    static boolean classpathAvailable(String protocol) {
        return classpathAvailable(ShellProtocolDriverRegistry.INSTANCE.findByProtocol(protocol));
    }

    /**
     * 判断协议驱动声明的入口类是否可加载。
     *
     * @param driverPackage 协议驱动，可为空
     * @return 入口类可加载返回 true
     */
    static boolean classpathAvailable(DriverPackage driverPackage) {
        if (driverPackage == null || StringUtil.isBlank(driverPackage.getDriverClass())) {
            return false;
        }
        try {
            Class.forName(driverPackage.getDriverClass(), false,
                    ShellProtocolDriverGuard.class.getClassLoader());
            return true;
        } catch (Throwable ex) {
            // 入口类不在类路径上，或它的传递依赖缺了，都按「类库不可用」处理
            return false;
        }
    }

    /**
     * 失效一个协议的校验结论，安装或更新驱动后调用。
     *
     * @param protocol 协议标识
     */
    public static void forget(String protocol) {
        if (protocol != null) {
            String key = ShellProtocolDriverRegistry.protocolOf(protocol)
                    .toLowerCase(java.util.Locale.ROOT);
            VERIFIED.remove(key);
            WARNED.remove(key);
        }
    }

    /**
     * 版本不一致的提示文案。
     *
     * @param check 结论
     * @return 提示文案
     */
    public static String mismatchMessage(DriverVersionCheck check) {
        String installed = check.installed() == null || check.installed().isBlank()
                ? statusText(check.status()) : check.installed();
        return ShellI18nHelper.driverProtocolMismatch(
                check.name(), check.expected(), installed);
    }

    /**
     * 状态文案。
     *
     * @param status 结论状态
     * @return 文案
     */
    public static String statusText(DriverVersionStatus status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case MATCH -> ShellI18nHelper.driverProtocolStatusMatch();
            case OUTDATED -> ShellI18nHelper.driverProtocolStatusOutdated();
            case NEWER -> ShellI18nHelper.driverProtocolStatusNewer();
            case MISSING -> ShellI18nHelper.driverProtocolStatusMissing();
            case UNKNOWN_VERSION -> ShellI18nHelper.driverProtocolStatusUnknown();
            case UNCHECKED -> ShellI18nHelper.driverProtocolStatusUnchecked();
        };
    }

    /**
     * 在主界面显示启动汇总提示。
     *
     * <p>主界面不再弹升级建议（提示方式待定），结论已在启动时写入日志，
     * 驱动页的状态列是可视化入口。</p>
     */
    public static void reportStartupProblems() {
        List<DriverVersionCheck> problems = startupProblems;
        if (problems == null || problems.isEmpty()) {
            return;
        }
        // MessageBox.warn(ShellI18nHelper.driverProtocolStartupTip(problems.size()));
        JulLog.info("protocol driver startup problems: " + problems.size());
    }

    /**
     * 判断是否需要关注。
     *
     * @param check 结论
     * @return 需要关注返回 true
     */
    public static boolean needsAttention(DriverVersionCheck check) {
        return check != null && check.needsUpgrade();
    }

}
