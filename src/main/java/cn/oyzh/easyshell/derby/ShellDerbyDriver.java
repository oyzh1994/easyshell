package cn.oyzh.easyshell.derby;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Derby 门面驱动。
 * <p>
 * Derby 的嵌入式驱动与网络客户端驱动是两个不同的驱动类：
 * 嵌入式使用 org.apache.derby.iapi.jdbc.AutoloadedDriver，仅接受 jdbc:derby:&lt;path&gt;；
 * 网络客户端使用 org.apache.derby.client.ClientAutoloadedDriver，接受 jdbc:derby://host:port/db。
 * EasyShell 的驱动加载器只会实例化清单中声明的一个驱动类，因此这里提供一个门面驱动，
 * 按 URL 前缀把连接请求委派给对应的驱动实现。
 * <p>
 * 两个 Derby 驱动类通过反射加载，避免在主工程编译期强依赖 Derby 驱动 jar。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDerbyDriver implements Driver {

    /**
     * 网络客户端 URL 前缀
     */
    private static final String NETWORK_PREFIX = "jdbc:derby://";

    /**
     * Derby URL 前缀
     */
    private static final String DERBY_PREFIX = "jdbc:derby:";

    /**
     * 嵌入式驱动类名
     */
    private static final String EMBEDDED_DRIVER_CLASS = "org.apache.derby.iapi.jdbc.AutoloadedDriver";

    /**
     * 网络客户端驱动类名
     */
    private static final String CLIENT_DRIVER_CLASS = "org.apache.derby.client.ClientAutoloadedDriver";

    static {
        try {
            DriverManager.registerDriver(new ShellDerbyDriver());
        } catch (Throwable ignored) {
        }
    }

    /**
     * 反射加载驱动。
     *
     * @param className 类名
     * @param message   错误信息
     * @return 驱动
     * @throws SQLException 异常
     */
    private static Driver loadDriver(String className, String message) throws SQLException {
        try {
            // 驱动 jar 由隔离的 DriverClassLoader 加载，门面类本身在主类加载器中，
            // 必须优先使用当前线程上下文类加载器（JdbcDriverManager 在连接前已设置），
            // 否则拿不到隔离加载器里的 Derby 驱动实现。
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            if (loader == null) {
                loader = ShellDerbyDriver.class.getClassLoader();
            }
            Class<?> clazz;
            try {
                clazz = Class.forName(className, true, loader);
            } catch (ClassNotFoundException ex) {
                clazz = Class.forName(className, true, ShellDerbyDriver.class.getClassLoader());
            }
            return (Driver) clazz.getDeclaredConstructor().newInstance();
        } catch (Throwable ex) {
            throw new SQLException(message + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * 获取嵌入式驱动。
     *
     * @return 嵌入式驱动
     * @throws SQLException 异常
     */
    private Driver embeddedDriver() throws SQLException {
        return loadDriver(EMBEDDED_DRIVER_CLASS, "Derby embedded driver is not available");
    }

    /**
     * 获取网络客户端驱动。
     *
     * @return 网络客户端驱动
     * @throws SQLException 异常
     */
    private Driver clientDriver() throws SQLException {
        return loadDriver(CLIENT_DRIVER_CLASS, "Derby network client driver is not available");
    }

    /**
     * 是否为网络模式 URL。
     *
     * @param url URL
     * @return 结果
     */
    private boolean isNetworkUrl(String url) {
        return url != null && url.regionMatches(true, 0, NETWORK_PREFIX, 0, NETWORK_PREFIX.length());
    }

    @Override
    public boolean acceptsURL(String url) throws SQLException {
        if (url == null || !url.regionMatches(true, 0, DERBY_PREFIX, 0, DERBY_PREFIX.length())) {
            return false;
        }
        return this.isNetworkUrl(url) ? this.clientDriver().acceptsURL(url) : this.embeddedDriver().acceptsURL(url);
    }

    @Override
    public Connection connect(String url, Properties info) throws SQLException {
        if (url == null || !url.regionMatches(true, 0, DERBY_PREFIX, 0, DERBY_PREFIX.length())) {
            return null;
        }
        return this.isNetworkUrl(url)
                ? this.clientDriver().connect(url, info)
                : this.embeddedDriver().connect(url, info);
    }

    @Override
    public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) throws SQLException {
        if (this.isNetworkUrl(url)) {
            try {
                return this.clientDriver().getPropertyInfo(url, info);
            } catch (Throwable ignored) {
            }
        }
        try {
            return this.embeddedDriver().getPropertyInfo(url, info);
        } catch (Throwable ignored) {
            return new DriverPropertyInfo[0];
        }
    }

    @Override
    public int getMajorVersion() {
        try {
            return this.embeddedDriver().getMajorVersion();
        } catch (Throwable ex) {
            return -1;
        }
    }

    @Override
    public int getMinorVersion() {
        try {
            return this.embeddedDriver().getMinorVersion();
        } catch (Throwable ex) {
            return -1;
        }
    }

    @Override
    public boolean jdbcCompliant() {
        try {
            return this.embeddedDriver().jdbcCompliant();
        } catch (Throwable ex) {
            return false;
        }
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        try {
            return this.embeddedDriver().getParentLogger();
        } catch (Throwable ex) {
            throw new SQLFeatureNotSupportedException();
        }
    }
}
