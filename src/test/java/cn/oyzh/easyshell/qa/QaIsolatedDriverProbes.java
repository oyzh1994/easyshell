package cn.oyzh.easyshell.qa;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * 隔离驱动污染探针（仅测试用，不是产品代码）。
 * <p>两个静态自注册的迷你 JDBC 驱动：探针类加载即向全局 {@link DriverManager} 注册自身副本。
 * 配合 {@link QaDefaultsDriverIsolationTest} 用独立 ClassLoader 加载「隔离副本」，精确复刻
 * {@code JdbcDriverManager} 的驱动加载行为，验证：</p>
 * <ol>
 *   <li>隔离副本污染后，裸 {@code DriverManager} 首次连接必报 No suitable driver（缺陷可被矩阵捕捉）；</li>
 *   <li>{@link QaDefaults#loadDriver} 的机制（应用类加载器 {@code Class.forName}）注册应用副本后，
 *       首次连接立即恢复（修复有效）。</li>
 * </ol>
 * <p>注意：测试代码严禁用 {@code .class} 字面量或 {@code new} 直接引用探针类，否则应用副本会在
 * 污染前初始化，无法复现缺陷；只能用类名字符串经 {@code Class.forName} 访问。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
final class QaIsolatedDriverProbes {

    private QaIsolatedDriverProbes() {
    }

    /**
     * 探针 A：接受 jdbc:qa-fake:a: 前缀，仅用于「复现缺陷」半场
     */
    public static final class ProbeA implements Driver {

        static {
            try {
                DriverManager.registerDriver(new ProbeA());
            } catch (SQLException ex) {
                throw new ExceptionInInitializerError(ex);
            }
        }

        @Override
        public Connection connect(String url, Properties info) {
            return acceptsURL(url) ? fakeConnection() : null;
        }

        @Override
        public boolean acceptsURL(String url) {
            return url != null && url.startsWith("jdbc:qa-fake:a:");
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
            return new DriverPropertyInfo[0];
        }

        @Override
        public int getMajorVersion() {
            return 1;
        }

        @Override
        public int getMinorVersion() {
            return 0;
        }

        @Override
        public boolean jdbcCompliant() {
            return false;
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            throw new SQLFeatureNotSupportedException();
        }
    }

    /**
     * 探针 B：接受 jdbc:qa-fake:b: 前缀，仅用于「验证修复」半场
     */
    public static final class ProbeB implements Driver {

        static {
            try {
                DriverManager.registerDriver(new ProbeB());
            } catch (SQLException ex) {
                throw new ExceptionInInitializerError(ex);
            }
        }

        @Override
        public Connection connect(String url, Properties info) {
            return acceptsURL(url) ? fakeConnection() : null;
        }

        @Override
        public boolean acceptsURL(String url) {
            return url != null && url.startsWith("jdbc:qa-fake:b:");
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
            return new DriverPropertyInfo[0];
        }

        @Override
        public int getMajorVersion() {
            return 1;
        }

        @Override
        public int getMinorVersion() {
            return 0;
        }

        @Override
        public boolean jdbcCompliant() {
            return false;
        }

        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException {
            throw new SQLFeatureNotSupportedException();
        }
    }

    /**
     * 构造一个最小假连接，只需非 null 且 close() 可用
     *
     * @return 假连接
     */
    static Connection fakeConnection() {
        InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
            case "close", "commit", "rollback" -> null;
            case "isClosed" -> false;
            case "getAutoCommit" -> true;
            case "toString" -> "QaFakeConnection";
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> defaultValue(method.getReturnType());
        };
        return (Connection) Proxy.newProxyInstance(QaIsolatedDriverProbes.class.getClassLoader(),
                new Class<?>[]{Connection.class}, handler);
    }

    /**
     * 按返回类型给出默认值，避免 boolean/int 拆箱 NPE
     *
     * @param type 返回类型
     * @return 默认值
     */
    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == void.class) {
            return null;
        }
        if (type == char.class) {
            return (char) 0;
        }
        if (type == byte.class) {
            return (byte) 0;
        }
        if (type == short.class) {
            return (short) 0;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == float.class) {
            return 0F;
        }
        return 0D;
    }
}
