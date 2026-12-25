//package cn.oyzh.easyshell.oceanbase;

/*
 * 已由 cn.oyzh.easyshell.util.db.ShellDBProxyTunnel 替代。
 * 原实现保留在注释中，便于需要时直接回退。
 *
 * import cn.oyzh.easyshell.domain.ShellProxyConfig;
 * import cn.oyzh.easyshell.util.ShellProxyUtil;
 * import org.oceanbase.jdbc.Configuration;
 * import org.oceanbase.jdbc.HostAddress;
 * import org.oceanbase.jdbc.util.ConfigurableSocketFactory;
 *
 * import java.io.IOException;
 * import java.net.InetAddress;
 * import java.net.Socket;
 * import java.util.List;
 * import java.util.Properties;
 *
 * public class ShellOceanbaseProxySocketFactory extends ConfigurableSocketFactory {
 *
 *     private Configuration configuration;
 *
 *     private String targetHost;
 *
 *     @Override
 *     public void setConfiguration(Configuration configuration, String host) {
 *         this.configuration = configuration;
 *         this.targetHost = host;
 *     }
 *
 *     @Override
 *     public Socket createSocket() throws IOException {
 *         HostAddress target = this.targetAddress();
 *         return this.createProxySocket(target.host, target.port);
 *     }
 *
 *     @Override
 *     public Socket createSocket(String host, int port) throws IOException {
 *         return this.createProxySocket(host, port);
 *     }
 *
 *     @Override
 *     public Socket createSocket(InetAddress host, int port) throws IOException {
 *         return this.createProxySocket(host.getHostAddress(), port);
 *     }
 *
 *     @Override
 *     public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
 *         return this.createProxySocket(host, port);
 *     }
 *
 *     @Override
 *     public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
 *         return this.createProxySocket(address.getHostAddress(), port);
 *     }
 *
 *     private Socket createProxySocket(String host, int port) throws IOException {
 *         try {
 *             Properties properties = this.configuration.nonMappedOptions();
 *             ShellProxyConfig proxyConfig = new ShellProxyConfig();
 *             proxyConfig.setHost(properties.getProperty("_proxyHost"));
 *             proxyConfig.setUser(properties.getProperty("_proxyUser"));
 *             proxyConfig.setProtocol(properties.getProperty("_proxyType"));
 *             proxyConfig.setPassword(properties.getProperty("_proxyPassword"));
 *             proxyConfig.setPort(Integer.parseInt(properties.getProperty("_proxyPort")));
 *             return ShellProxyUtil.createSocket(proxyConfig, host, port, this.configuration.connectTimeout());
 *         } catch (Exception ex) {
 *             throw new IOException(ex);
 *         }
 *     }
 *
 *     private HostAddress targetAddress() {
 *         List<HostAddress> addresses = this.configuration.addresses();
 *         if (addresses == null || addresses.isEmpty()) {
 *             throw new IllegalStateException("OceanBase target address is not configured");
 *         }
 *         for (HostAddress address : addresses) {
 *             if (address.host.equals(this.targetHost)) {
 *                 return address;
 *             }
 *         }
 *         return addresses.get(0);
 *     }
 * }
 */
