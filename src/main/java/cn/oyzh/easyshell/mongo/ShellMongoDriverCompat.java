package cn.oyzh.easyshell.mongo;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverTarget;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import com.mongodb.MongoIncompatibleDriverException;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MongoDB 驱动与服务端版本的兼容层。
 *
 * <p>MongoDB 的 Java 驱动没有「通吃」的版本，服务端下限被驱动抬过两次，而代理能力又在另一个
 * 门槛上才出现，三者交织出三条版本线：</p>
 * <ul>
 *     <li><b>4.7.2（老服务端线，可选安装）</b>：下限 MongoDB <b>2.6</b>（wire 2），
 *     4.7.2 是最后一条能把 3.0/3.2/3.4 这类老服务端连起来的驱动；没有官方代理。</li>
 *     <li><b>4.11.5（中间线，清单默认与编译目标）</b>：4.8.0 起下限抬到 MongoDB 3.6（wire 6），
 *     4.11.0 起才有官方 SOCKS5 代理（{@code ProxySettings}）。</li>
 *     <li><b>5.17.0（新线）</b>：下限 MongoDB 4.2（wire 8），对 8.x/9.0 特性完整；同时删掉了
 *     {@code streamFactoryFactory}，自定义 StreamFactory 的路子在 5.x 上不复存在。</li>
 * </ul>
 *
 * <p>三条线的业务调用面（{@code MongoClient}）一样，所以代码不区分版本（编译目标取默认的 4.11.5；
 * 老线缺失的类一律走运行期反射分派，不在编译期直接引用），只在「驱动连不上服务端」时把驱动的
 * 技术性异常翻译成可操作的提示，并按服务端 wire 版本推荐该换哪条线。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public final class ShellMongoDriverCompat {

    /**
     * 老服务端线：下限 MongoDB 2.6，可选安装（非默认）。
     */
    public static final String LEGACY_VERSION = "4.7.2";

    /**
     * 中间线：MongoDB 3.6 起，且从这条线开始才有官方 SOCKS5 代理。
     */
    public static final String COMPAT_VERSION = "4.11.5";

    /**
     * 新线：面向 MongoDB 4.2 及以上服务端，8.x/9.0 特性完整。
     */
    public static final String MODERN_VERSION = "5.17.0";

    /**
     * 驱动内嵌的版本常量类，三条版本线都有，用它读运行期真实版本。
     */
    private static final String VERSION_HOLDER = "com.mongodb.internal.build.MongoDriverVersion";

    /**
     * 从驱动异常里取服务端 wire 版本，形如 “reports wire version 3, but this version ...”
     */
    private static final Pattern WIRE_VERSION = Pattern.compile("reports wire version (\\d+)");

    /**
     * 协议标识，用于回查清单里的服务端范围声明。
     */
    private static final String PROTOCOL = "mongodb";

    /**
     * 清单里的协议显示名，用于拼「支持的服务端范围」提示。
     */
    private static final String PROTOCOL_DISPLAY_NAME = "MongoDB";

    /**
     * 构造ShellMongoDriverCompat实例
     */
    private ShellMongoDriverCompat() {
    }

    /**
     * 异常链里是否有「驱动不支持该服务端」。
     *
     * <p>驱动会把这个判定包装进 {@code ShellException}，所以要沿 cause 链找。</p>
     *
     * @param throwable 异常
     * @return 是则返回 true
     */
    public static boolean isIncompatible(Throwable throwable) {
        Throwable current = throwable;
        // 防御性限制层数，避免异常自引用导致死循环
        for (int i = 0; current != null && i < 16; i++) {
            if (current instanceof MongoIncompatibleDriverException) {
                return true;
            }
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * 运行期实际加载的驱动版本。
     *
     * <p>读的是类里的静态常量字段（反射取值），不能用编译期常量直接引用：
     * {@code static final String} 会被内联成编译时的值，装上新驱动也仍然报旧版本。</p>
     *
     * @return 版本号，读不到返回 null
     */
    public static String driverVersion() {
        try {
            Class<?> holder = Class.forName(VERSION_HOLDER);
            // TODO(reflect): 驱动版本常量没有稳定公开 API，按版本兼容只需读取 VERSION 公共静态字段；
            //     读取失败时降级为 null，不影响功能。
            Object version = holder.getField("VERSION").get(null);
            return version == null ? null : version.toString();
        } catch (Throwable ex) {
            JulLog.debug("read mongodb driver version failed", ex);
            return null;
        }
    }

    /**
     * 当前驱动属于新线（5.x 及以上）。
     *
     * @return 新线返回 true
     */
    public static boolean isModernDriver() {
        String version = driverVersion();
        if (version == null || version.isBlank()) {
            return false;
        }
        try {
            return Integer.parseInt(version.trim().split("\\.")[0]) >= 5;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 有官方代理能力的最低驱动版本。
     *
     * @return 版本号
     */
    public static String proxyCapableVersion() {
        return COMPAT_VERSION;
    }

    /**
     * 按服务端 wire 版本推荐该换哪条驱动线。
     *
     * <p>wire 6 是 MongoDB 3.6，也是 4.8.0 以后所有驱动的下限；比它更老的服务端只有 4.7.2 能连。</p>
     *
     * @param wireVersion 服务端 wire 版本，未知传 -1
     * @return 推荐的驱动版本
     */
    public static String suggestedVersion(int wireVersion) {
        if (wireVersion < 0) {
            // 读不到就推荐覆盖最广的那条
            return LEGACY_VERSION;
        }
        return wireVersion < 6 ? LEGACY_VERSION : COMPAT_VERSION;
    }

    /**
     * 从异常里取服务端 wire 版本。
     *
     * @param throwable 异常
     * @return wire 版本，取不到返回 -1
     */
    public static int incompatibleWireVersion(Throwable throwable) {
        Throwable current = throwable;
        for (int i = 0; current != null && i < 16; i++) {
            if (current instanceof MongoIncompatibleDriverException) {
                Matcher matcher = WIRE_VERSION.matcher(String.valueOf(current.getMessage()));
                if (matcher.find()) {
                    try {
                        return Integer.parseInt(matcher.group(1));
                    } catch (NumberFormatException ignored) {
                        return -1;
                    }
                }
                return -1;
            }
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
        }
        return -1;
    }

    /**
     * 把驱动不兼容异常翻译成给用户看的提示。
     *
     * <p>推荐的版本会带上它在清单里声明支持的服务端范围（如 {@code 4.7.2 (MongoDB 2.6+)}），
     * 让用户看得出「为什么该换这个版本」，而不是只看到一个版本号。</p>
     *
     * @param throwable 原始异常
     * @return 提示文案，非兼容类异常返回 null
     */
    public static String incompatibleMessage(Throwable throwable) {
        if (!isIncompatible(throwable)) {
            return null;
        }
        String version = driverVersion();
        String suggested = suggestedVersion(incompatibleWireVersion(throwable));
        return ShellI18nHelper.mongoDriverIncompatible(version == null ? "" : version,
                withServerRange(suggested));
    }

    /**
     * 给版本号补上清单声明的服务端范围。
     *
     * <p>范围只用版本号与符号表示，产品名是专有名词，所以不需要翻译；
     * 清单读不到时原样返回版本号，不影响提示可用性。</p>
     *
     * @param version 版本号
     * @return 形如 {@code 4.7.2 (MongoDB 2.6+)} 的文本
     */
    public static String withServerRange(String version) {
        String range = serverRangeOf(version);
        if (range.isEmpty()) {
            return version;
        }
        return version + " (" + PROTOCOL_DISPLAY_NAME + " " + range + ")";
    }

    /**
     * 从清单里取指定版本声明的服务端范围。
     *
     * @param version 版本号
     * @return 范围文本，未声明或清单不可用时为空串
     */
    private static String serverRangeOf(String version) {
        try {
            DriverPackage driverPackage = ShellProtocolDriverRegistry.INSTANCE.findByProtocol(PROTOCOL);
            DriverTarget target = driverPackage == null ? null : driverPackage.target(version);
            return target == null ? "" : target.serverRange();
        } catch (Throwable ex) {
            // 清单读取失败不该把「换驱动」这个主要提示一起拖垮
            JulLog.debug("read mongodb server range failed", ex);
            return "";
        }
    }
}
