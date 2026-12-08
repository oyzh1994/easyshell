package cn.oyzh.easyshell.zk;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.ZooKeeper;
import org.apache.zookeeper.client.ZKClientConfig;

import java.util.function.Consumer;

/**
 * zk客户端工具类
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKClientUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellZKClientUtil() {
    }

    // /**
    //  * 构建zk客户端（已由原生 build 取代，curator 重资产依赖移除，待清理）
    //  *
    //  * @param host              地址
    //  * @param connect           连接
    //  * @param retryPolicy       重试策略
    //  * @param authInfos         认证信息
    //  * @param zooKeeperCallback ZooKeeper回调
    //  * @return zk客户端
    //  */
    // public static CuratorFramework build(String host,
    //                                      ShellConnect connect,
    //                                      RetryPolicy retryPolicy,
    //                                      List<AuthInfo> authInfos,
    //                                      Consumer<ZooKeeper> zooKeeperCallback) {
    //     ExecutorService service = Executors.newCachedThreadPool();
    //     int connectionTimeoutMs = connect.connectTimeOutMs();
    //     int sessionTimeoutMs = connect.sessionTimeOutMs();
    //     // 构建builder
    //     CuratorFrameworkFactory.Builder builder = CuratorFrameworkFactory.builder()
    //             .connectString(host)
    //             .maxCloseWaitMs(500)
    //             .authorization(authInfos)
    //             .runSafeService(service)
    //             .retryPolicy(retryPolicy)
    //             .zk34CompatibilityMode(true)
    //             .threadFactory(ShellZKThread::new)
    //             .waitForShutdownTimeoutMs(500)
    //             // .zk34CompatibilityMode(compatibility)
    //             .zookeeperFactory(new ShellZKFactory(connect, zooKeeperCallback))
    //             .sessionTimeoutMs(sessionTimeoutMs)
    //             .connectionTimeoutMs(connectionTimeoutMs);
    //     return builder.build();
    // }

    /**
     * 构建原生 ZooKeeper 客户端。
     *
     * <p>连接参数、SASL、代理、socket 实现全部在 {@link ShellZKFactory#newZooKeeper} 里设置，
     * 认证信息由调用方通过 {@code addAuthInfo} 逐个添加，不再依赖 curator。</p>
     *
     * @param host              地址
     * @param connect           连接
     * @param watcher           连接状态监听器
     * @param zooKeeperCallback ZooKeeper 回调
     * @return zk客户端
     * @throws Exception 异常
     */
    public static ZooKeeper build(String host,
                                  ShellConnect connect,
                                  Watcher watcher,
                                  Consumer<ZooKeeper> zooKeeperCallback) throws Exception {
        int sessionTimeoutMs = connect.sessionTimeOutMs();
        return new ShellZKFactory(connect, zooKeeperCallback)
                .newZooKeeper(host, sessionTimeoutMs, watcher, true);
    }

    /**
     * 创建zk客户端
     *
     * @param zkConnect zk连接
     * @return zk客户端
     */
    public static ShellZKClient newClient(ShellConnect zkConnect) {
        return new ShellZKClient(zkConnect);
    }

    /**
     * 设置代理配置
     *
     * @param config      zk客户端配置
     * @param proxyConfig 代理配置
     */
    public static void setProxyConfig(ZKClientConfig config, ShellProxyConfig proxyConfig) {
        config.setProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_HOST, proxyConfig.getHost());
        config.setProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_PORT, proxyConfig.getPort() + "");
        config.setProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_PROTOCOL, proxyConfig.getProtocol());
        if (proxyConfig.isPasswordAuth()) {
            config.setProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_USER, proxyConfig.getUser());
            config.setProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_PASSWORD, proxyConfig.getPassword());
        }
    }

    /**
     * 获取代理配置
     *
     * @param config zk客户端配置
     * @return ShellProxyConfig
     */
    public static ShellProxyConfig getProxyConfig(ZKClientConfig config) {
        String proxyHost = config.getProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_HOST);
        if (proxyHost == null) {
            return null;
        }
        String proxyUser = config.getProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_USER);
        String proxyPort = config.getProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_PORT);
        String proxyPassword = config.getProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_PASSWORD);
        String proxyProtocol = config.getProperty(org.apache.zookeeper.ShellZKClientCnxnSocketNIO.PROXY_PROTOCOL);
        ShellProxyConfig proxyConfig = new ShellProxyConfig();
        proxyConfig.setHost(proxyHost);
        proxyConfig.setUser(proxyUser);
        proxyConfig.setPassword(proxyPassword);
        proxyConfig.setProtocol(proxyProtocol);
        proxyConfig.setPort(Integer.parseInt(proxyPort));
        return proxyConfig;
    }
}
