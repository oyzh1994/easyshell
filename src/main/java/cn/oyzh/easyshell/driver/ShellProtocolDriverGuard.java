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
 * 校验分两处触发：启动时汇总一次写日志；发起连接时按协议校验，未安装则直接打开安装页
 * （与 JDBC 缺失驱动的处理一致），不重复弹窗。是否阻断由清单里的 {@code strict} 决定，
 * 默认只提示。</p>
 *
 * <p>「未安装」不在启动时汇总：用户可能根本不使用该协议，逐个提示只会造成噪音；
 * 真要用到它时会在发起连接那一步引导安装。</p>
 *
 * @author oyzh
 * @since 2026-12-07
 */
public final class ShellProtocolDriverGuard {

    /**
     * 严格模式的系统属性名。
     *
     * <p>开启后不再把「构建类路径上已有协议类库」视为可用，用来在开发环境验收
     * 外置驱动的完整链路（缺驱动 → 引导安装 → 装完生效）。</p>
     */
    private static final String STRICT_PROPERTY = "easyshell.driver.strict";

    /**
     * LLM 运行库在驱动清单里的伪协议标识。
     */
    private static final String LLM_PROTOCOL = "llm";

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
            // 已装但当前进程还没接上 jar（装驱动前就启动了，或本次是恢复的会话）：
            // 这里补一次，发行包里（可追加的应用类加载器）立即生效；接不上的情况
            // 只写日志，不拦连接——业务侧自然会报缺类，日志能说清原因
            if (check != null && !classpathAvailable(key)) {
                ShellDriverClassLoaders.append(
                        ShellProtocolDriverRegistry.INSTANCE.activeDriver(key));
                if (!classpathAvailable(key)) {
                    JulLog.warn("protocol driver installed but not loadable in this process: "
                            + key + "; the driver jars must be on the application classpath "
                            + "(restart after making them visible to the running class loader)");
                }
            }
            VERIFIED.add(key);
            return true;
        }
        // 未安装：协议类库已经外置（发行包不携带），应用类路径上没有这些类，
        // 先请用户装驱动再发起连接。开发态协议类库随构建类路径提供（pom 里是 compile
        // 作用域），这类环境可以直接用，所以再确认一次类是否真的加载不到，避免把能跑
        // 的连接挡在门外；要验收「缺驱动」这条真实链路，加 -Deasyshell.driver.strict=true。
        if (check.status() == DriverVersionStatus.MISSING) {
            if (devFallback(key)) {
                VERIFIED.add(key);
                return true;
            }
            DriverVersionCheck missing = check;
            FXUtil.runLater(() -> reportMissing(key, missing));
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
     * 未安装驱动时直接打开安装页。
     *
     * <p>与 JDBC 缺失驱动的处理保持一致：不弹提示，直接把安装页打开并预选该驱动、
     * 版本落在清单声明值上；连接则先不发起。用户关掉安装页后又点连接，还能再回到安装页。</p>
     *
     * @param protocol 协议标识
     * @param check    结论
     */
    private static void reportMissing(String protocol, DriverVersionCheck check) {
        JulLog.warn("protocol driver missing: " + check.describe());
        openInstall(check.driverId());
    }

    /**
     * 打开聊天面板前校验 LLM 运行库。
     *
     * <p>LLM 与连接协议共用一套外置驱动设施（清单里的 id=llm 声明），但没有连接、
     * 也就没有 connect.getType() 可归一。这里的规则比连接前更严：只认驱动目录里
     * 真的装过，不认「开发态构建类路径里还有 langchain4j」这条兜底——未装驱动时
     * 一律不展开聊天面板，先打开安装页预选 llm，装好后由安装流程接进应用类路径。
     * 已装但锚点类在本进程加载不到（jar 缺失/损坏、没 append 成功）同样不展开。</p>
     *
     * @return 允许继续返回 true；未装、加载不到或被阻断返回 false
     */
    public static boolean verifyBeforeChat() {
        if (!llmInstalled(ShellProtocolDriverRegistry.INSTANCE)) {
            DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(LLM_PROTOCOL);
            FXUtil.runLater(() -> reportMissing(LLM_PROTOCOL, check));
            return false;
        }
        // 已装：沿用连接前校验，处理「本进程还没 append jar」与版本不一致
        if (!verifyBeforeConnect(LLM_PROTOCOL, null)) {
            return false;
        }
        // 连接前校验对「装了但 jar 加载不上」只记日志不拦截；聊天面板一旦加载 FXML
        // 就会真的用到 langchain4j，所以这里必须确认锚点类可加载，否则仍然不展开。
        if (!classpathAvailable(LLM_PROTOCOL)) {
            JulLog.warn("llm driver installed but not loadable in this process; chat stays collapsed");
            FXUtil.runLater(() -> openInstall(LLM_PROTOCOL));
            return false;
        }
        return true;
    }

    /**
     * 聊天面板的唯一放行条件：驱动目录里确实装过 LLM 驱动。
     *
     * <p>刻意不把「构建类路径能加载 langchain4j」算进来，避免开发态未装驱动也能展开。</p>
     *
     * @param registry 驱动注册表
     * @return 已安装返回 true
     */
    static boolean llmInstalled(ShellProtocolDriverRegistry registry) {
        return registry.installed(LLM_PROTOCOL);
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
     * 严格模式：不认「构建类路径已带协议库」这条逃生通道。
     *
     * <p>开发态协议类库随构建类路径提供（pom 里是 compile 作用域），所以驱动目录没装
     * 也能直接连，这会让「缺驱动 → 引导安装 → 装完生效」这条真实链路在开发环境永远
     * 走不到。启动参数加 {@code -Deasyshell.driver.strict=true} 关掉逃生通道，按发行包
     * 的判定走一遍，即可在开发环境验收外置驱动的完整流程。</p>
     *
     * @return 严格模式返回 true
     */
    public static boolean strict() {
        return Boolean.getBoolean(STRICT_PROPERTY);
    }

    /**
     * 是否允许「构建类路径上已有类库」作为兜底。
     *
     * @param protocol 协议标识
     * @return 允许兜底且类路径确实能加载返回 true
     */
    static boolean devFallback(String protocol) {
        return !strict() && classpathAvailable(protocol);
    }

    /**
     * 判断协议的类库是否还在应用类路径上。
     *
     * <p>发行包里协议类库不随包，正常返回 false；开发态（pom 里是 compile 作用域，
     * 类库本来就在构建类路径上）返回 true，此时驱动目录没有记录也能连。</p>
     *
     * @param protocol 协议标识
     * @return 类路径上有入口类返回 true
     */
    static boolean classpathAvailable(String protocol) {
        return classpathAvailable(ShellProtocolDriverRegistry.INSTANCE.activeDriver(protocol));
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
