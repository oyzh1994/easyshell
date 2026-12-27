package cn.oyzh.easyshell.zk;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.domain.zk.ShellZKSASLConfig;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.ZooKeeper;
import org.apache.zookeeper.client.ZKClientConfig;

import java.util.function.Consumer;

/**
 * zk工厂
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKFactory {

    /**
     * 连接
     */
    private final ShellConnect connect;

    /**
     * zookeeper对象回调
     */
    private Consumer<ZooKeeper> callback;

    /**
     * 构造函数
     *
     * @param connect  连接
     * @param callback zookeeper对象回调
     */
    public ShellZKFactory(ShellConnect connect, Consumer<ZooKeeper> callback) {
        this.connect = connect;
        this.callback = callback;
    }

    /**
     * 创建原生 ZooKeeper 客户端。
     *
     * <p>已由原生 API 取代 curator 的 ZookeeperFactory 接口实现：连接参数、SASL、代理、
     * socket 实现全部落在 {@link ZKClientConfig} 里，与原来交给 curator 时一致。</p>
     *
     * @param connectString 连接串
     * @param sessionTimeout 会话超时
     * @param watcher 监听器
     * @param canBeReadOnly 是否允许只读
     * @return ZooKeeper 客户端
     * @throws Exception 异常
     */
    public ZooKeeper newZooKeeper(String connectString, int sessionTimeout,
                                  Watcher watcher, boolean canBeReadOnly) throws Exception {
        ZKClientConfig clientConfig = new ZKClientConfig();
        String iid = StringUtil.isNotBlank(this.connect.getId())
                ? this.connect.getId()
                : "zk-sasl-" + System.identityHashCode(this.connect);
        // sasl配置，优先使用连接凭据，兼容旧sasl配置
        ShellZKSASLConfig saslConfig = this.connect.zkSaslConfig();
        // 判断是否开启sasl配置
        if (ShellZKSASLUtil.isNeedSasl(iid, saslConfig)) {
            JulLog.info("Connection {} performing SASL authentication", iid);
            clientConfig.setProperty(ZKClientConfig.ENABLE_CLIENT_SASL_KEY, "true");
            clientConfig.setProperty(ZKClientConfig.LOGIN_CONTEXT_NAME_KEY, iid);
        } else {// 重置sasl配置
            JulLog.debug("Connection {} does not require SASL authentication", iid);
            clientConfig.setProperty(ZKClientConfig.ENABLE_CLIENT_SASL_KEY, "false");
            clientConfig.setProperty(ZKClientConfig.LOGIN_CONTEXT_NAME_KEY, ZKClientConfig.LOGIN_CONTEXT_NAME_KEY_DEFAULT);
        }
        // 设置socket实现
        clientConfig.setProperty(ZKClientConfig.ZOOKEEPER_CLIENT_CNXN_SOCKET,
                org.apache.zookeeper.ShellZKClientCnxnSocketNIO.class.getName());
        // 设置代理
        ShellProxyConfig proxyConfig = this.connect.getProxyConfig();
        if (this.connect.isEnableProxy() && proxyConfig != null) {
            ShellZKClientUtil.setProxyConfig(clientConfig, proxyConfig);
        }
        ZooKeeper zooKeeper = new ZooKeeper(connectString, sessionTimeout, watcher, canBeReadOnly, clientConfig);
        // 此zooKeeper对象回调
        if (this.callback != null) {
            this.callback.accept(zooKeeper);
            this.callback = null;
        }
        return zooKeeper;
    }
}
