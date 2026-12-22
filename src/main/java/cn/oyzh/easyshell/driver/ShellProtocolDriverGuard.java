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

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 协议驱动版本一致性守护。
 *
 * <p>协议类库与应用编译期版本强绑定，升级应用后用户手里的驱动可能过期。
 * 校验分两处触发：启动时只汇总一次写日志（不强制、不打断启动）；发起连接 / 聊天时
 * 按协议校验，未安装直接打开安装页，已安装但版本与应用绑定的要求不一致则直接打开
 * 驱动升级页并拦下这次使用——错版本类库可能缺类或缺方法，不能先放行再等业务报错。</p>
 *
 * <p>「未安装」与「版本不一致」不在启动时逐项处理：用户可能根本不使用该协议，
 * 逐个提示只会造成噪音；真要用到它时再引导安装或升级，用户关掉页面后再次使用仍会回来。</p>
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
     * Excel 导入导出运行库（POI）在驱动清单里的伪协议标识。
     */
    private static final String POI_PROTOCOL = "poi";

    /**
     * 本地/进程终端 PTY 运行库（pty4j）在驱动清单里的伪协议标识。
     */
    private static final String PTY_PROTOCOL = "pty4j";

    /**
     * 二维码显示运行库（ZXing）在驱动清单里的伪协议标识。
     */
    private static final String QR_PROTOCOL = "zxing";

    /**
     * VNC 运行库（jfxvnc + netty）在驱动清单里的伪协议标识。
     */
    private static final String VNC_PROTOCOL = "jfxvnc";

    /**
     * 本次会话已校验通过（版本一致或明确不校验）的协议，避免每次打开连接都扫驱动目录。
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
            ShellProtocolDriverRegistry registry = ShellProtocolDriverRegistry.INSTANCE;
            for (DriverPackage driverPackage : registry.drivers()) {
                if (registry.invalid(driverPackage)) {
                    JulLog.warn("protocol driver invalid: " + driverPackage.getId()
                            + ", " + registry.invalidReason(driverPackage));
                }
            }
            for (DriverVersionCheck check : registry.checks()) {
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
     * 判断协议驱动当前是否可用（用于工具箱等按驱动决定是否展示入口的场景）。
     *
     * <p>已安装：入口类能从当前类路径加载（未接进进程时先尝试追加驱动 jar）；
     * 未安装：沿用连接前校验的开发态兜底，严格模式下视为不可用。</p>
     *
     * @param protocol 协议标识或连接类型
     * @return 可用返回 true
     */
    public static boolean isProtocolAvailable(String protocol) {
        return isProtocolAvailable(ShellProtocolDriverRegistry.INSTANCE, protocol);
    }

    /**
     * 使用指定注册表判断协议驱动是否可用（供测试替换临时驱动目录）。
     *
     * @param registry 协议驱动注册表
     * @param protocol 协议标识或连接类型
     * @return 可用返回 true
     */
    static boolean isProtocolAvailable(ShellProtocolDriverRegistry registry, String protocol) {
        if (registry == null || protocol == null) {
            return false;
        }
        String key = ShellProtocolDriverRegistry.protocolOf(protocol).toLowerCase(java.util.Locale.ROOT);
        if (registry.installed(key)) {
            DriverPackage active = registry.activeDriver(key);
            if (classpathAvailable(active)) {
                return true;
            }
            try {
                ShellDriverClassLoaders.append(active);
            } catch (Exception ex) {
                JulLog.warn("append protocol driver jars failed: " + key, ex);
            }
            // 应用类加载器不可追加（如 IDE 直跑）或协议类库只随驱动目录提供时（IPMI 由模块加载器
            // 从驱动 jar 加载，provided 类库不在应用类路径上），按驱动 jar 能否加载入口类判定可用
            return classpathAvailable(active) || driverJarsLoadable(registry, active);
        }
        return devFallback(key);
    }

    /**
     * 判断驱动目录里的 jar 能否加载协议入口类。
     *
     * <p>模块隔离协议（如 IPMI）的类库由模块加载器从驱动目录加载，不依赖应用类路径。
     * 驱动未安装、文件缺失损坏或入口类加载不到都返回 false。</p>
     *
     * @param driverPackage 协议驱动，可为空
     * @return 入口类可从驱动 jar 加载返回 true
     */
    static boolean driverJarsLoadable(DriverPackage driverPackage) {
        return driverJarsLoadable(ShellProtocolDriverRegistry.INSTANCE, driverPackage);
    }

    /**
     * 判断指定驱动目录下的驱动 jar 能否加载协议入口类。
     *
     * @param registry      协议驱动注册表
     * @param driverPackage 协议驱动，可为空
     * @return 入口类可从驱动 jar 加载返回 true
     */
    static boolean driverJarsLoadable(ShellProtocolDriverRegistry registry, DriverPackage driverPackage) {
        if (driverPackage == null || StringUtil.isBlank(driverPackage.getDriverClass())) {
            return false;
        }
        List<Path> jars = ShellDriverClassLoaders.jars(registry, driverPackage);
        if (jars == null || jars.isEmpty()) {
            return false;
        }
        List<URL> urls = new ArrayList<>(jars.size());
        for (Path jar : jars) {
            if (jar != null && Files.isRegularFile(jar)) {
                try {
                    urls.add(jar.toUri().toURL());
                } catch (Exception ignored) {
                    // 路径非法直接忽略，最终按不可加载处理
                }
            }
        }
        if (urls.isEmpty()) {
            return false;
        }
        try (URLClassLoader loader = new URLClassLoader("protocol-driver-availability-"
                + driverPackage.getId(), urls.toArray(new URL[0]),
                ShellProtocolDriverGuard.class.getClassLoader())) {
            Class.forName(driverPackage.getDriverClass(), false, loader);
            return true;
        } catch (Throwable ex) {
            return false;
        }
    }

    /**
     * 已安装驱动在应用类路径和驱动 jar 均加载不到入口类时，才需要记录「本进程不可加载」告警。
     *
     * <p>与 {@link #isProtocolAvailable} 判定保持一致：模块隔离协议（IPMI）的类库由模块加载器
     * 从驱动目录 jar 加载，不在应用类路径上，但驱动 jar 可加载入口类时不应误报。</p>
     *
     * @param driverPackage 协议驱动，可为空
     * @return 需要告警返回 true
     */
    static boolean shouldWarnUnloadable(DriverPackage driverPackage) {
        return shouldWarnUnloadable(ShellProtocolDriverRegistry.INSTANCE, driverPackage);
    }

    /**
     * 判断指定驱动目录下的已安装驱动是否需要记录「本进程不可加载」告警。
     *
     * @param registry      协议驱动注册表
     * @param driverPackage 协议驱动，可为空
     * @return 需要告警返回 true
     */
    static boolean shouldWarnUnloadable(ShellProtocolDriverRegistry registry, DriverPackage driverPackage) {
        return !classpathAvailable(driverPackage) && !driverJarsLoadable(registry, driverPackage);
    }

    /**
     * 发起连接前校验协议驱动。
     *
     * <p>外部协议驱动通常与接入代码编译期强绑定，只有清单声明且版本一致的类库才能
     * 保证类和功能齐全。因此真实使用时遇到未安装或版本不一致都拦下本次连接，并直接
     * 打开安装页 / 升级页（不弹确认框，用户关掉页面后再次操作还会回到对应页面）。
     * 启动时的汇总只写日志，不在这里强制。</p>
     *
     * @param protocol 协议标识
     * @param owner    提示窗口的 owner，可为空（保留兼容）
     * @return 允许继续返回 true；被阻断返回 false
     */
    public static boolean verifyBeforeConnect(String protocol, Window owner) {
        return verifyBeforeConnect(ShellProtocolDriverRegistry.INSTANCE, protocol);
    }

    /**
     * 使用指定注册表校验连接（供测试替换临时驱动目录）。
     *
     * @param registry 协议驱动注册表
     * @param protocol 协议标识或连接类型
     * @return 允许继续返回 true；被阻断返回 false
     */
    static boolean verifyBeforeConnect(ShellProtocolDriverRegistry registry, String protocol) {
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
        // 有安装记录但驱动文件缺失/损坏：先于版本判断拦下并打开升级页重新安装，
        // 不能让坏文件被当成「已安装且版本一致」而放行。
        if (invalidProtocol(registry, key)) {
            DriverPackage active = registry.activeDriver(key);
            DriverVersionCheck broken = registry.checkByProtocol(key);
            FXUtil.runLater(() -> reportInvalid(registry, active, broken));
            return false;
        }
        DriverVersionCheck check = registry.checkByProtocol(key);
        if (check == null || check.status() == null || !check.status().needsAttention()) {
            // check == null：JDBC 连接类型（Mysql / PostgreSQL / Oracle 等）不在清单的 protocols 段，
            // 这里直接放行。JDBC 驱动不强制升级：同一应用可能连接不同版本的数据库服务器，
            // 驱动版本由用户按服务端选择；强制拦截只适用于与应用编译期绑定的外置协议驱动。
            // 已装且版本满足（或清单明确不做校验）：若当前进程还没接上 jar（装驱动前就启动了，
            // 或本次是恢复的会话），这里补一次，发行包里（可追加的应用类加载器）立即生效；
            // 接不上的情况只写日志，不拦连接——业务侧自然会报缺类，日志能说清原因
            if (check != null) {
                DriverPackage active = registry.activeDriver(key);
                if (active != null && !classpathAvailable(active)) {
                    ShellDriverClassLoaders.append(active);
                    // 模块隔离协议（IPMI）的类库由模块加载器从驱动目录 jar 加载，不在应用类路径上，
                    // 与 isProtocolAvailable 一致：驱动 jar 可加载入口类时不误报
                    if (shouldWarnUnloadable(registry, active)) {
                        JulLog.warn("protocol driver installed but not loadable in this process: "
                                + key + "; the driver jars must be on the application classpath "
                                + "(restart after making them visible to the running class loader)");
                    }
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
        // 已安装但版本与应用绑定的要求不一致（偏低 / 偏高 / 无法识别）：
        // 错版本类库可能缺类或缺方法，真实使用时直接跳转升级页并拦下本次操作。
        // 启动时已经只写日志汇总，不在这里再弹提示打断。
        if (requiresUpgradePage(check)) {
            DriverVersionCheck mismatch = check;
            FXUtil.runLater(() -> reportMismatch(key, mismatch));
            return false;
        }
        // 理论上不会走到：needsAttention 覆盖的状态都已处理；保守兜底只写日志放行，
        // 避免将来新增状态时把用户意外锁死。
        JulLog.warn("protocol driver needs attention: " + check.describe());
        VERIFIED.add(key);
        return true;
    }

    /**
     * 版本不一致是否需要打开升级页。
     *
     * <p>未安装走安装页（标题保持「安装」），已安装但偏低、偏高或无法识别才走升级页
     * （标题改为「升级」，引导用户装回清单要求的版本）。清单 policy=none 的 UNCHECKED
     * 与一致的 MATCH 都不需要升级。</p>
     *
     * @param check 结论
     * @return 需要打开升级页返回 true
     */
    static boolean requiresUpgradePage(DriverVersionCheck check) {
        if (check == null || check.status() == null) {
            return false;
        }
        return switch (check.status()) {
            case OUTDATED, NEWER, UNKNOWN_VERSION -> true;
            default -> false;
        };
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
        openInstall(check.driverId(), false);
    }

    /**
     * 版本不一致时直接打开升级页。
     *
     * <p>与引导安装一致：不弹提示，直接打开安装页并把标题、主按钮切到「升级」，
     * 默认选中该驱动与清单要求的版本；本次使用先拦下，装好后再次操作即可继续。</p>
     *
     * @param protocol 协议标识
     * @param check    结论
     */
    private static void reportMismatch(String protocol, DriverVersionCheck check) {
        JulLog.warn("protocol driver mismatch, open upgrade page: " + check.describe());
        openInstall(check.driverId(), true);
    }

    /**
     * 驱动文件缺失/损坏时直接打开升级页重新安装。
     *
     * @param registry      协议驱动注册表
     * @param driverPackage 驱动声明
     * @param check         结论（可能为 null）
     */
    private static void reportInvalid(ShellProtocolDriverRegistry registry,
                                      DriverPackage driverPackage,
                                      DriverVersionCheck check) {
        String reason = registry.invalidReason(driverPackage);
        JulLog.warn("protocol driver invalid, open upgrade page: " + driverPackage.getId()
                + ", " + reason + (check == null ? "" : ", " + check.describe()));
        openInstall(driverPackage.getId(), true);
    }

    /**
     * 判断指定协议的驱动是否处于失效状态。
     *
     * @param registry 协议驱动注册表
     * @param protocol 协议标识或连接类型
     * @return 失效返回 true
     */
    static boolean invalidProtocol(ShellProtocolDriverRegistry registry, String protocol) {
        if (registry == null || protocol == null) {
            return false;
        }
        DriverPackage active = registry.activeDriver(
                ShellProtocolDriverRegistry.protocolOf(protocol).toLowerCase(java.util.Locale.ROOT));
        return active != null && registry.invalid(active);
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
     * 导入/导出 Excel 前校验 POI 运行库。
     *
     * <p>POI 与 LLM 共用一套外置驱动设施（清单里的 id=poi 伪协议声明）：发行包不携带
     * POI 类库，首次导入/导出 Excel 时按需安装。规则与 {@link #verifyBeforeChat()} 一致：
     * 只认驱动目录里真的装过，未装一律先打开安装页预选 poi，装好后由安装流程接进应用类路径。
     * 已装但锚点类（Workbook）在本进程加载不到（jar 缺失/损坏、没 append 成功）同样拦下。</p>
     *
     * <p>调用方必须在 UI 线程调用：校验失败时会在 FX 线程弹安装页。业务类对 POI 类型
     * 都是惰性引用（无静态字段、无静态初始化），放行后立即使用不会触发提前加载。</p>
     *
     * @return 允许继续返回 true；未装、加载不到或被阻断返回 false
     */
    public static boolean verifyBeforeExcel() {
        if (!poiInstalled(ShellProtocolDriverRegistry.INSTANCE)) {
            DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(POI_PROTOCOL);
            FXUtil.runLater(() -> reportMissing(POI_PROTOCOL, check));
            return false;
        }
        // 已装：沿用连接前校验，处理「本进程还没 append jar」与版本不一致
        if (!verifyBeforeConnect(POI_PROTOCOL, null)) {
            return false;
        }
        // 导入导出真正 new Workbook 之前，必须确认锚点类可加载，否则拦下并引导安装
        if (!classpathAvailable(POI_PROTOCOL)) {
            JulLog.warn("poi driver installed but not loadable in this process; excel import/export blocked");
            FXUtil.runLater(() -> openInstall(POI_PROTOCOL));
            return false;
        }
        return true;
    }

    /**
     * Excel 运行库的唯一放行条件：驱动目录里确实装过 POI 驱动。
     *
     * @param registry 驱动注册表
     * @return 已安装返回 true
     */
    static boolean poiInstalled(ShellProtocolDriverRegistry registry) {
        return registry.installed(POI_PROTOCOL);
    }

    /**
     * 打开本地/进程终端前校验 PTY 运行库。
     *
     * <p>pty4j 类库已从发行包剪掉，按 id=pty4j 的伪协议驱动在首次打开终端时按需安装。
     * 与 POI 不同的是，pty4j 类型直接出现在终端 widget 的方法签名里（PtyProcess），
     * 缺少类库时反射加载 widget 或真正 new PtyProcessBuilder 都会抛 NoClassDefFoundError，
     * 因此调用方必须在构造终端 widget / 加载其 FXML 之前调用本方法，校验不通过立即放弃。
     * 规则与 {@link #verifyBeforeExcel()} 一致：只认驱动目录里真的装过，未装先打开安装页。</p>
     *
     * @return 允许继续返回 true；未装、加载不到或被阻断返回 false
     */
    public static boolean verifyBeforeTerminal() {
        if (!pty4jInstalled(ShellProtocolDriverRegistry.INSTANCE)) {
            DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(PTY_PROTOCOL);
            FXUtil.runLater(() -> reportMissing(PTY_PROTOCOL, check));
            return false;
        }
        if (!verifyBeforeConnect(PTY_PROTOCOL, null)) {
            return false;
        }
        // 真正构造 PtyProcessBuilder 前确认锚点类可加载，否则拦下并引导安装
        if (!classpathAvailable(PTY_PROTOCOL)) {
            JulLog.warn("pty4j driver installed but not loadable in this process; terminal blocked");
            FXUtil.runLater(() -> openInstall(PTY_PROTOCOL));
            return false;
        }
        return true;
    }

    /**
     * PTY 运行库的唯一放行条件：驱动目录里确实装过 pty4j 驱动。
     *
     * @param registry 驱动注册表
     * @return 已安装返回 true
     */
    static boolean pty4jInstalled(ShellProtocolDriverRegistry registry) {
        return registry.installed(PTY_PROTOCOL);
    }

    /**
     * 显示二维码前校验 ZXing 运行库。
     *
     * <p>ZXing 类库已从发行包剪掉，按 id=zxing 的伪协议驱动在首次显示二维码时按需安装。
     * QRCodeUtil 对 ZXing 是惰性引用（只在 createImage 方法体里用到 MultiFormatWriter），
     * 所以调用方在打开二维码弹窗 / 调 createImage 之前调用本方法即可，校验不通过立即放弃。
     * 规则与 {@link #verifyBeforeExcel()} 一致：只认驱动目录里真的装过。</p>
     *
     * @return 允许继续返回 true；未装、加载不到或被阻断返回 false
     */
    public static boolean verifyBeforeQRCode() {
        if (!zxingInstalled(ShellProtocolDriverRegistry.INSTANCE)) {
            DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(QR_PROTOCOL);
            FXUtil.runLater(() -> reportMissing(QR_PROTOCOL, check));
            return false;
        }
        if (!verifyBeforeConnect(QR_PROTOCOL, null)) {
            return false;
        }
        // 真正调用 QRCodeUtil.createImage 前确认锚点类可加载，否则拦下并引导安装
        if (!classpathAvailable(QR_PROTOCOL)) {
            JulLog.warn("zxing driver installed but not loadable in this process; qrcode blocked");
            FXUtil.runLater(() -> openInstall(QR_PROTOCOL));
            return false;
        }
        return true;
    }

    /**
     * ZXing 运行库的唯一放行条件：驱动目录里确实装过 zxing 驱动。
     *
     * @param registry 驱动注册表
     * @return 已安装返回 true
     */
    static boolean zxingInstalled(ShellProtocolDriverRegistry registry) {
        return registry.installed(QR_PROTOCOL);
    }

    /**
     * 打开 VNC 连接前校验 jfxvnc 运行库。
     *
     * <p>jfxvnc 与其独占的 netty 类库已从发行包剪掉，按 id=jfxvnc 的伪协议驱动在首次
     * 打开 VNC 连接时按需安装。与 pty4j 相同，VNC 页面的 FXML 直接声明 VncImageView，
     * 客户端 NO_OP 静态字段也会在类加载时实例化 jfxvnc 的渲染服务，发行包未装驱动时
     * 构造 tab 即抛 NoClassDefFoundError，因此调用方必须在构造 tab / 加载 FXML 之前
     * 调用本方法，校验不通过立即放弃。规则与 {@link #verifyBeforeTerminal()} 一致：
     * 只认驱动目录里真的装过，未装先打开安装页。</p>
     *
     * @return 允许继续返回 true；未装、加载不到或被阻断返回 false
     */
    public static boolean verifyBeforeVNC() {
        if (!vncInstalled(ShellProtocolDriverRegistry.INSTANCE)) {
            DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol(VNC_PROTOCOL);
            FXUtil.runLater(() -> reportMissing(VNC_PROTOCOL, check));
            return false;
        }
        if (!verifyBeforeConnect(VNC_PROTOCOL, null)) {
            return false;
        }
        // 真正构造 VNC tab 前确认锚点类可加载，否则拦下并引导安装
        if (!classpathAvailable(VNC_PROTOCOL)) {
            JulLog.warn("jfxvnc driver installed but not loadable in this process; vnc blocked");
            FXUtil.runLater(() -> openInstall(VNC_PROTOCOL));
            return false;
        }
        return true;
    }

    /**
     * VNC 运行库的唯一放行条件：驱动目录里确实装过 jfxvnc 驱动。
     *
     * @param registry 驱动注册表
     * @return 已安装返回 true
     */
    static boolean vncInstalled(ShellProtocolDriverRegistry registry) {
        return registry.installed(VNC_PROTOCOL);
    }

    /**
     * 打开驱动安装页，默认选中指定驱动并落在清单声明的版本上。
     *
     * @param driverId 驱动标识（协议驱动即协议标识）
     */
    public static void openInstall(String driverId) {
        openInstall(driverId, false);
    }

    /**
     * 打开驱动升级页，默认选中指定驱动并落在清单要求的版本上。
     *
     * @param driverId 驱动标识（协议驱动即协议标识）
     */
    public static void openUpgrade(String driverId) {
        openInstall(driverId, true);
    }

    /**
     * 打开驱动页并指定是安装还是升级。
     *
     * @param driverId 驱动标识（协议驱动即协议标识）
     * @param upgrade  版本不一致触发的升级页返回 true；未安装的安装页返回 false
     */
    static void openInstall(String driverId, boolean upgrade) {
        if (StringUtil.isBlank(driverId)) {
            return;
        }
        try {
            StageAdapter stage = StageManager.parseStage(ShellDriverInstallController.class);
            stage.setProp(ShellDriverInstallController.PROP_DRIVER_TYPE, driverId);
            stage.setProp(ShellDriverInstallController.PROP_DRIVER_ID, driverId);
            stage.setProp(ShellDriverInstallController.PROP_DRIVER_UPGRADE, upgrade);
            if (stage.isShowing()) {
                stage.front();
                if (stage.controller() instanceof ShellDriverInstallController controller) {
                    controller.applyUpgradeMode(upgrade);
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
     * 判断是否需要关注（含版本偏高需要降回要求版本的情况）。
     *
     * @param check 结论
     * @return 需要关注返回 true
     */
    public static boolean needsAttention(DriverVersionCheck check) {
        return check != null && check.status() != null && check.status().needsAttention();
    }

}
