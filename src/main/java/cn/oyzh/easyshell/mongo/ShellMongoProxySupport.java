package cn.oyzh.easyshell.mongo;

import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.mongodb.proxy.MongoProxyConfig;
import cn.oyzh.mongodb.proxy.MongoProxySupport;
import cn.oyzh.mongodb.proxy.MongoProxyTlsUnsupportedException;
import com.mongodb.MongoClientSettings;

/**
 * MongoDB 代理接入的适配层。
 * <p>
 * 「怎么在不同驱动版本上挂代理」属于驱动适配范畴，实现在 {@code base-mongodb} 的
 * {@link MongoProxySupport}（那里同时被其它 base 系项目复用）；本类只做两件桌面端的事：
 * <ol>
 *     <li>把 {@link ShellProxyConfig} 映射成中立的 {@link MongoProxyConfig}；</li>
 *     <li>把「老驱动不支持 TLS + 代理」的异常翻译成带操作指引的界面文案。</li>
 * </ol>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellMongoProxySupport {

    /**
     * 私有构造，禁止实例化
     */
    private ShellMongoProxySupport() {
    }

    /**
     * 运行期驱动是否有官方代理能力（4.11 起有 {@code ProxySettings}）
     *
     * @return 结果
     */
    public static boolean hasNativeProxy() {
        return MongoProxySupport.hasNativeProxy();
    }

    /**
     * 通过官方 {@code ProxySettings} 注入代理
     *
     * @param socketSettingsBuilder SocketSettings.Builder 实例
     * @param proxyConfig           代理配置
     */
    public static void applyNative(Object socketSettingsBuilder, ShellProxyConfig proxyConfig) {
        MongoProxySupport.applyNative(socketSettingsBuilder, toProxyConfig(proxyConfig));
    }

    /**
     * 通过自定义 {@code StreamFactoryFactory} 注入代理（4.11 之前的驱动）
     *
     * @param builder     客户端设置
     * @param proxyConfig 代理配置
     * @param host        目标主机
     * @param port        目标端口
     * @param timeoutMs   连接超时
     */
    public static void applyLegacy(MongoClientSettings.Builder builder, ShellProxyConfig proxyConfig,
                                   String host, int port, int timeoutMs) {
        MongoProxySupport.applyLegacy(builder, toProxyConfig(proxyConfig), host, port, timeoutMs);
    }

    /**
     * 把桌面端的代理配置映射成驱动适配层的中立配置
     *
     * @param proxyConfig 代理配置
     * @return 中立配置，入参为空时返回 null
     */
    public static MongoProxyConfig toProxyConfig(ShellProxyConfig proxyConfig) {
        if (proxyConfig == null) {
            return null;
        }
        MongoProxyConfig config = MongoProxyConfig.of(proxyConfig.getHost(), proxyConfig.getPort(), proxyConfig.getProtocol());
        config.setAuthType(proxyConfig.getAuthType());
        config.setUser(proxyConfig.getUser());
        config.setPassword(proxyConfig.getPassword());
        return config;
    }

    /**
     * 老驱动不支持「TLS + 代理」时的提示文案
     *
     * @param throwable 连接异常
     * @return 文案，不是该场景时返回 null
     */
    public static String tlsUnsupportedMessage(Throwable throwable) {
        Throwable current = throwable;
        for (int i = 0; current != null && i < 16; i++) {
            if (current instanceof MongoProxyTlsUnsupportedException) {
                // 一并给出该驱动线支持的服务端范围，用户能判断换了会不会连不上手头的服务端
                return ShellI18nHelper.mongoProxyTlsUnsupported(
                        ShellMongoDriverCompat.withServerRange(ShellMongoDriverCompat.proxyCapableVersion()));
            }
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
        }
        return null;
    }
}
