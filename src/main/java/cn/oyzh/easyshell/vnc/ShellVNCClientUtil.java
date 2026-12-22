package cn.oyzh.easyshell.vnc;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import io.netty.handler.proxy.HttpProxyHandler;
import io.netty.handler.proxy.ProxyHandler;
import io.netty.handler.proxy.Socks5ProxyHandler;

import java.net.InetSocketAddress;

/**
 * VNC 专用的 netty 代理处理器构造工具。
 *
 * <p>刻意不放在共用 {@code ShellProxyUtil} 里：netty 已按 id=jfxvnc 外置，发行包不携带，
 * 共用工具类的类方法签名一旦出现 netty 类型，ftp/telnet/redis/数据库隧道等首次加载该类
 * 就会抛 NoClassDefFoundError。本类只被 VNC 连接（校验门控放行后）加载，持有 netty 类型是安全的。</p>
 *
 * @author oyzh
 * @since 2026-12-22
 */
public final class ShellVNCClientUtil {

    /**
     * 私有构造，禁止实例化
     */
    private ShellVNCClientUtil() {
    }

    /**
     * 初始化 netty 代理处理器，供 VNC pipeline 前置注入。
     *
     * @param proxyConfig 代理配置
     * @return 代理处理器
     */
    public static ProxyHandler initProxy(ShellProxyConfig proxyConfig) {
        if (proxyConfig == null) {
            return null;
        }
        int port = proxyConfig.getPort();
        String host = proxyConfig.getHost();
        String user = StringUtil.isBlank(proxyConfig.getUser()) ? null : proxyConfig.getUser();
        String pwd = StringUtil.isBlank(proxyConfig.getPassword()) ? null : proxyConfig.getPassword();
        InetSocketAddress proxyAddr = new InetSocketAddress(host, port);
        ProxyHandler proxyHandler;
        if (proxyConfig.isHttpProxy()) {
            if (user == null || pwd == null) {
                proxyHandler = new HttpProxyHandler(proxyAddr);
            } else {
                proxyHandler = new HttpProxyHandler(proxyAddr, user, pwd);
            }
        } else {
            if (user == null || pwd == null) {
                proxyHandler = new Socks5ProxyHandler(proxyAddr);
            } else {
                proxyHandler = new Socks5ProxyHandler(proxyAddr, user, pwd);
            }
        }
        return proxyHandler;
    }
}
