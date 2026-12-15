package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverLibrary;
import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverPackages;
import cn.oyzh.common.log.JulLog;

import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 协议驱动类库与应用类路径的桥接。
 *
 * <p>JDBC 驱动可以「用哪个加载器由自己指定」（{@code Class.forName(name, true, loader)}），
 * 所以装好的 jar 放在驱动目录里就能用。协议驱动不行：业务代码在编译期就
 * {@code import} 了第三方类库（jedis、minio、smbj……），运行期解析这些依赖的是
 * 「定义业务类的加载器」，另起一个子加载器只会得到同一个类的两份副本
 * （业务侧一强转就 ClassCastException）。</p>
 *
 * <p>因此这里做的事情是：把某个协议「代表版本」的那套 jar 接进应用类路径。</p>
 *
 * <ul>
 *   <li>版本选择：用户指定的默认版本优先（{@link ShellDriverDefaults}），没指定才按
 *       清单策略挑（{@link DriverPackages#chooseInstalled}）；多版本并存时也只接一套，
 *       避免同名类先命中者胜的随机性。</li>
 *   <li>jar 来源：版本目录的 {@code meta.json} 里 {@code files} 引用清单
 *       （{@link DriverLibrary#installedJars}），老格式目录回落成「目录里的 jar」。</li>
 *   <li>生效范围：发行包用可追加的 {@code LauncherClassLoader} 启动，运行期可以追加，
 *       装完驱动无需重启；开发态（IDE 直跑、命令行跑）应用加载器是 JDK 的
 *       {@code AppClassLoader}，JDK 9+ 起不可追加（也不是 {@code URLClassLoader}），
 *       所以协议类库在 pom 里保持 compile 作用域，构建类路径本身就带它们，开发态不追加
 *       也能跑。两条路径的差异只在于「类库从哪来」，判定入口
 *       {@link #appenderAvailable()} 与 {@link #selfCheck(DriverPackage)} 都对两者有效。</li>
 * </ul>
 *
 * <p>要在开发环境验收「类库真的来自驱动目录」这条发行包链路，用
 * {@code -Deasyshell.driver.strict=true} 关掉构建类路径的兜底（见
 * {@code ShellProtocolDriverGuard#strict()}），再配 {@link #selfCheck(DriverPackage)}
 * 的隔离加载结论一起看。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public final class ShellDriverClassLoaders {

    /**
     * 压缩启动器的类加载器类名。
     *
     * <p>启动器不在主源码的依赖里（{@code base-pkg} 是 test 作用域，且启动器只会被
     * 注入发行包），所以按类名约定识别、按方法名反射调用，避免编译期耦合。</p>
     */
    private static final String LAUNCHER_CLASS_LOADER = "cn.oyzh.pkg.compact.LauncherClassLoader";

    /**
     * 已接进应用类路径的 jar 绝对路径，避免重复追加。
     */
    private static final Set<String> APPENDED = ConcurrentHashMap.newKeySet();

    /**
     * 应用类加载器是否支持运行期追加。不支持时（IDE 直接运行、系统类加载器）
     * 装完驱动必须重启才能加载到新类库。
     */
    private static volatile Boolean appenderAvailable;

    /**
     * 构造ShellDriverClassLoaders实例
     */
    private ShellDriverClassLoaders() {
    }

    /**
     * 启动时把已安装协议驱动的代表版本接进应用类路径。
     *
     * <p>启动器新建的类加载器不含用户驱动目录，所以每次启动都要补一次；
     * 补上之后 {@link ShellProtocolDriverGuard} 的连接前校验才判得准。</p>
     *
     * <p>同一个协议只能接一套类库：多版本是在同一条驱动声明内部挑一个（代表版本），
     * 真有多条驱动线时也只接当前那条。两条线是同一批全限定名（{@code org.apache.zookeeper.*}），
     * 接两套等于让先命中者胜，用户设的默认版本就白设了。</p>
     *
     * @return 本次接进类路径的 jar 数量
     */
    public static int appendInstalled() {
        int count = 0;
        try {
            for (DriverPackage driverPackage : appendableDrivers(ShellProtocolDriverRegistry.INSTANCE)) {
                count += append(driverPackage);
            }
        } catch (Exception ex) {
            JulLog.warn("append protocol driver jars at startup failed", ex);
        }
        return count;
    }

    /**
     * 启动时要接进应用类路径的驱动声明：每个协议只留当前驱动线。
     *
     * @param registry 协议驱动注册表
     * @return 驱动声明列表
     */
    static List<DriverPackage> appendableDrivers(ShellProtocolDriverRegistry registry) {
        List<DriverPackage> result = new ArrayList<>();
        if (registry == null) {
            return result;
        }
        for (DriverPackage driverPackage : registry.drivers()) {
            if (!registry.isActiveLine(driverPackage)) {
                JulLog.info("protocol driver line skipped (not the active line for its protocol): "
                        + driverPackage.getId());
                continue;
            }
            result.add(driverPackage);
        }
        return result;
    }

    /**
     * 把某个协议驱动代表版本的 jar 接进应用类路径。
     *
     * @param driverPackage 协议驱动
     * @return 本次接进类路径的 jar 数量
     */
    public static int append(DriverPackage driverPackage) {
        List<Path> jars = jars(driverPackage);
        if (jars.isEmpty()) {
            return 0;
        }
        List<Path> fresh = new ArrayList<>();
        for (Path jar : jars) {
            if (Files.isRegularFile(jar)) {
                String key = jar.toAbsolutePath().normalize().toString();
                if (!APPENDED.contains(key)) {
                    fresh.add(jar);
                }
            }
        }
        if (fresh.isEmpty()) {
            return 0;
        }
        int added = appendToAppLoader(fresh);
        for (int i = 0; i < added; i++) {
            APPENDED.add(fresh.get(i).toAbsolutePath().normalize().toString());
        }
        if (added > 0) {
            JulLog.info("protocol driver jars appended: " + driverPackage.getId()
                    + ", jars=" + added);
        }
        return added;
    }

    /**
     * 应用类加载器是否支持运行期追加。
     *
     * <p>为 false 时说明装完驱动得重启：应用类加载器不是压缩启动器创建的那个
     * 可追加实现，jar 无法接进去。</p>
     *
     * @return 支持追加返回 true
     */
    public static boolean appenderAvailable() {
        Boolean available = appenderAvailable;
        return available != null && available;
    }

    /**
     * 某个协议驱动代表版本的 jar 列表。
     *
     * @param driverPackage 协议驱动
     * @return jar 列表，未安装返回空列表
     */
    public static List<Path> jars(DriverPackage driverPackage) {
        return jars(ShellProtocolDriverRegistry.INSTANCE, driverPackage);
    }

    /**
     * 某个协议驱动代表版本的 jar 列表。
     *
     * @param registry      协议驱动注册表
     * @param driverPackage 协议驱动
     * @return jar 列表，未安装返回空列表
     */
    static List<Path> jars(ShellProtocolDriverRegistry registry, DriverPackage driverPackage) {
        Path versionDir = versionDir(registry, driverPackage);
        if (versionDir == null) {
            return List.of();
        }
        return DriverLibrary.installedJars(registry.driversDir(), versionDir);
    }

    /**
     * 某个协议驱动实际生效的版本。
     *
     * <p>「多版本并存」不等于「多版本同时可用」：驱动 jar 是在应用启动时接进
     * 应用类路径的，同一个 JVM 里只接得下一套（同名类先命中者胜），所以必须
     * 明确「当前生效的是哪一个」。判定统一收在
     * {@link ShellProtocolDriverRegistry#representativeVersion}：用户指定的默认版本优先，
     * 没指定（或指定的版本已被移除）才按清单策略挑。</p>
     *
     * @param driverPackage 协议驱动
     * @return 生效版本号，未安装返回 null
     */
    public static String activeVersion(DriverPackage driverPackage) {
        return activeVersion(ShellProtocolDriverRegistry.INSTANCE, driverPackage);
    }

    /**
     * 某个协议驱动实际生效的版本。
     *
     * @param registry      协议驱动注册表
     * @param driverPackage 协议驱动
     * @return 生效版本号，未安装返回 null
     */
    static String activeVersion(ShellProtocolDriverRegistry registry, DriverPackage driverPackage) {
        if (registry == null || driverPackage == null) {
            return null;
        }
        return registry.representativeVersion(driverPackage);
    }

    /**
     * 某个协议驱动代表版本的目录。
     *
     * <p>与版本判定同源：清单声明版本优先，否则取最高的已装版本。多版本并存时
     * 只接一套，避免同名类先命中者胜的随机性。</p>
     *
     * @param driverPackage 协议驱动
     * @return 版本目录，未安装返回 null
     */
    static Path versionDir(DriverPackage driverPackage) {
        return versionDir(ShellProtocolDriverRegistry.INSTANCE, driverPackage);
    }

    /**
     * 某个协议驱动代表版本的目录。
     *
     * @param registry      协议驱动注册表
     * @param driverPackage 协议驱动
     * @return 版本目录，未安装返回 null
     */
    static Path versionDir(ShellProtocolDriverRegistry registry, DriverPackage driverPackage) {
        if (registry == null || driverPackage == null) {
            return null;
        }
        List<ShellProtocolDriverRegistry.ExternalVersion> versions =
                registry.installedVersions(driverPackage);
        if (versions.isEmpty()) {
            return null;
        }
        String chosen = activeVersion(registry, driverPackage);
        for (ShellProtocolDriverRegistry.ExternalVersion version : versions) {
            if (version.version().equals(chosen)) {
                return version.dir();
            }
        }
        return versions.getFirst().dir();
    }

    /**
     * 把 jar 接进「定义本类的那一个」类加载器。
     *
     * <p>只看本类的加载器：业务类由它定义，它看不到的类库，业务类也解析不了。</p>
     *
     * @param jars jar 列表
     * @return 实际接进去的数量
     */
    private static int appendToAppLoader(List<Path> jars) {
        ClassLoader loader = ShellDriverClassLoaders.class.getClassLoader();
        List<URL> urls = toUrls(jars);
        // TODO(reflect): 发行包启动器的 appendAll 与标准 URLClassLoader.addURL 都不是公共 API，
        //     只能在运行期按加载器实际类型反射调用；追加失败时沿用构建类路径已有依赖，不视为致命错误。
        if (loader != null && LAUNCHER_CLASS_LOADER.equals(loader.getClass().getName())) {
            try {
                Method appendAll = loader.getClass().getMethod("appendAll", Collection.class);
                Object count = appendAll.invoke(loader, urls);
                appenderAvailable = true;
                if (count instanceof Integer value) {
                    return value;
                }
                return urls.size();
            } catch (Throwable ex) {
                JulLog.debug("append driver jars to launcher class loader failed", ex);
            }
        }
        // 非压缩启动器创建的标准 URLClassLoader（某些 IDE 运行配置就是它）：
        // addURL 是 protected，需要 --add-opens java.base/java.net
        if (loader instanceof URLClassLoader urlLoader) {
            try {
                Method addUrl = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
                addUrl.setAccessible(true);
                int count = 0;
                for (URL url : urls) {
                    addUrl.invoke(urlLoader, url);
                    count++;
                }
                appenderAvailable = true;
                return count;
            } catch (Throwable ex) {
                JulLog.debug("append driver jars to url class loader failed", ex);
            }
        }
        appenderAvailable = false;
        // 不是可追加的加载器：IDE 直跑、命令行跑都走这里。协议类库在 pom 里是 compile
        // 作用域，构建类路径本来就有它们，所以开发态不追加也能跑（装完驱动也不用重启）；
        // 发行包才是「类库不在路径上、靠追加生效」，由压缩启动器提供可追加加载器。
        JulLog.debug("driver jars not appended: application class loader ("
                + (loader == null ? "bootstrap" : loader.getClass().getName())
                + ") is not appendable; development builds resolve the protocol libraries "
                + "from the build classpath");
        return 0;
    }

    /**
     * 文件路径转 URL。
     *
     * @param jars jar 列表
     * @return URL 列表
     */
    private static List<URL> toUrls(List<Path> jars) {
        List<URL> urls = new ArrayList<>(jars.size());
        for (Path jar : jars) {
            try {
                urls.add(jar.toUri().toURL());
            } catch (Exception ex) {
                JulLog.debug("convert driver jar to url failed: " + jar, ex);
            }
        }
        return urls;
    }

    /**
     * 驱动包自检结论。
     *
     * @param driverId 驱动标识
     * @param version  清单声明的版本
     * @param jars     版本目录里的 jar 数量
     * @param anchor   清单声明的入口类
     * @param loadable 入口类能否在隔离加载器里加载
     * @param error    不可加载时的失败原因
     */
    public record DriverJarCheck(String driverId, String version, int jars,
                                 String anchor, boolean loadable, String error) {

        /**
         * 结论描述，用于日志。
         *
         * @return 描述文案
         */
        public String describe() {
            if (this.loadable) {
                return this.driverId + " " + this.version + ": self-contained, jars=" + this.jars;
            }
            return this.driverId + " " + this.version + ": NOT self-contained, jars=" + this.jars
                    + ", anchor=" + this.anchor + ", error=" + this.error;
        }
    }

    /**
     * 自检单个协议驱动目录里的 jar 是否自洽。
     *
     * <p>只把驱动目录里的 jar 接进一个父加载器为 platform 的临时加载器，应用类路径上的
     * 东西一概不可见。入口类能加载出来，说明这套 jar 自己是完整的（不靠构建类路径兜底），
     * 这正是发行包里「首次追加」要达到的效果——所以开发环境也能跑这条校验，不用打发行包
     * 就能确认「驱动目录里的 jar 足以支撑该协议」。</p>
     *
     * <p>注意它只验证入口类可加载，不触发静态初始化：传递依赖缺失仍要等业务真正用到
     * 那行代码才会暴露，这里不制造无谓的副作用。</p>
     *
     * @param driverPackage 协议驱动
     * @return 自检结论，未安装时 {@code loadable=false}
     */
    public static DriverJarCheck selfCheck(DriverPackage driverPackage) {
        return selfCheck(ShellProtocolDriverRegistry.INSTANCE, driverPackage);
    }

    /**
     * 自检某个协议驱动目录里的 jar 是否自洽。
     *
     * @param registry      协议驱动注册表
     * @param driverPackage 协议驱动
     * @return 自检结论，未安装时 {@code loadable=false}
     */
    static DriverJarCheck selfCheck(ShellProtocolDriverRegistry registry,
                                    DriverPackage driverPackage) {
        String id = driverPackage == null ? "" : driverPackage.getId();
        String version = driverPackage == null ? "" : driverPackage.getVersion();
        String anchor = driverPackage == null ? "" : driverPackage.getDriverClass();
        List<Path> jars = jars(registry, driverPackage);
        if (jars.isEmpty()) {
            return new DriverJarCheck(id, version, 0, anchor, false, "driver not installed");
        }
        URL[] urls = toUrls(jars).toArray(new URL[0]);
        try (URLClassLoader isolated = new URLClassLoader("driver-self-check-" + id, urls,
                ClassLoader.getPlatformClassLoader())) {
            Class.forName(anchor, false, isolated);
            return new DriverJarCheck(id, version, jars.size(), anchor, true, null);
        } catch (Throwable ex) {
            return new DriverJarCheck(id, version, jars.size(), anchor, false, ex.toString());
        }
    }

    /**
     * 自检全部已安装协议驱动，结论写日志。
     *
     * <p>启动时跑一次：驱动目录里的 jar 缺件（比如老格式目录、下载中断）会在这里暴露，
     * 而不是等用户点连接时报一个看不懂的缺类错误。</p>
     *
     * @return 自检结论列表
     */
    public static List<DriverJarCheck> selfCheckInstalled() {
        List<DriverJarCheck> checks = new ArrayList<>();
        try {
            for (DriverPackage driverPackage : ShellProtocolDriverRegistry.INSTANCE.drivers()) {
                DriverJarCheck check = selfCheck(driverPackage);
                if (check.jars() == 0) {
                    continue;
                }
                checks.add(check);
                if (check.loadable()) {
                    JulLog.info("protocol driver self-check: " + check.describe());
                } else {
                    JulLog.warn("protocol driver self-check: " + check.describe());
                }
            }
        } catch (Exception ex) {
            JulLog.warn("self-check protocol driver jars failed", ex);
        }
        return checks;
    }
}
