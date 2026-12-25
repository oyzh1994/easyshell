//package cn.oyzh.easyshell.greatsql;

/*
 * 已由 cn.oyzh.easyshell.util.db.ShellDBProxyTunnel 替代。
 * 原实现保留在注释中，便于需要时直接回退。
 *
 * import cn.oyzh.easyshell.domain.ShellProxyConfig;
 * import cn.oyzh.easyshell.util.ShellProxyUtil;
 * import com.mysql.cj.conf.PropertySet;
 * import com.mysql.cj.protocol.StandardSocketFactory;
 *
 * import java.io.IOException;
 * import java.net.Socket;
 * import java.util.Properties;
 *
 * public class ShellGreatsqlProxySocketFactory extends StandardSocketFactory {
 *
 *     private int connectTimeout;
 *
 *     @Override
 *     public Socket connect(String host, int portNumber, PropertySet props, int loginTimeout) throws IOException {
 *         this.host = host;
 *         this.port = portNumber;
 *         this.connectTimeout = loginTimeout <= 0 ? 5000 : loginTimeout * 1000;
 *         Socket socket = this.createSocket(props);
 *         super.configureSocket(socket, props);
 *         this.rawSocket = socket;
 *         this.sslSocket = socket;
 *         return this.rawSocket;
 *     }
 *
 *     @Override
 *     protected Socket createSocket(PropertySet props) {
 *         Socket socket;
 *         try {
 *             Properties properties = props.exposeAsProperties();
 *             String proxyHost = properties.getProperty("_proxyHost");
 *             String proxyType = properties.getProperty("_proxyType");
 *             String proxyUser = properties.getProperty("_proxyUser");
 *             String proxyPortVal = properties.getProperty("_proxyPort");
 *             String proxyPassword = properties.getProperty("_proxyPassword");
 *             ShellProxyConfig proxyConfig = new ShellProxyConfig();
 *             proxyConfig.setHost(proxyHost);
 *             proxyConfig.setUser(proxyUser);
 *             proxyConfig.setProtocol(proxyType);
 *             proxyConfig.setPassword(proxyPassword);
 *             proxyConfig.setPort(Integer.parseInt(proxyPortVal));
 *             socket = ShellProxyUtil.createSocket(proxyConfig, this.host, this.port, this.connectTimeout);
 *         } catch (Exception ex) {
 *             throw new RuntimeException(ex);
 *         }
 *         return socket;
 *     }
 * }
 */
