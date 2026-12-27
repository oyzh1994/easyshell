package cn.oyzh.easyshell.oracle;

import cn.oyzh.common.util.ReflectUtil;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * Oracle连接包装器，用于在连接关闭时同步释放本地代理隧道。
 *
 * @author oyzh
 * @since 2026-11-18
 */
public final class ShellOracleConnectionWrapper implements InvocationHandler {

    /**
     * 驱动侧连接接口名
     */
    private static final String ORACLE_CONNECTION = "oracle.jdbc.OracleConnection";

    private final Connection connection;

    private final AutoCloseable tunnel;

    private Connection proxy;

    /**
     * 构造ShellOracleConnectionWrapper实例
     *
     * @param connection 连接
     * @param tunnel 参数
     */
    private ShellOracleConnectionWrapper(Connection connection, AutoCloseable tunnel) {
        this.connection = connection;
        this.tunnel = tunnel;
    }

    /**
     * 包装
     *
     * @param connection 连接
     * @param tunnel 参数
     * @return 处理结果
     */
    public static Connection wrap(Connection connection, AutoCloseable tunnel) {
        ShellOracleConnectionWrapper handler = new ShellOracleConnectionWrapper(connection, tunnel);
        List<Class<?>> interfaces = new ArrayList<>();
        interfaces.add(Connection.class);
        // 代理必须同时实现驱动侧的 OracleConnection：
        // 驱动可能由独立类加载器加载，只实现 java.sql.Connection 时
        // unwrap(OracleConnection) 会抛 ORA-17177，集合/对象类型的绑定会连带失效。
        Class<?> oracleConnection = findOracleConnectionType(connection.getClass());
        if (oracleConnection != null) {
            interfaces.add(oracleConnection);
        }
        handler.proxy = (Connection) Proxy.newProxyInstance(
                connection.getClass().getClassLoader(),
                interfaces.toArray(new Class<?>[0]),
                handler
        );
        return handler.proxy;
    }

    /**
     * 在类型及其父类、父接口中查找驱动侧的 OracleConnection 接口
     *
     * @param type 类型
     * @return 找到的接口，未找到返回 {@code null}
     */
    private static Class<?> findOracleConnectionType(Class<?> type) {
        if (type == null) {
            return null;
        }
        for (Class<?> anInterface : type.getInterfaces()) {
            if (ORACLE_CONNECTION.equals(anInterface.getName())) {
                return anInterface;
            }
            Class<?> nested = findOracleConnectionType(anInterface);
            if (nested != null) {
                return nested;
            }
        }
        return findOracleConnectionType(type.getSuperclass());
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String name = method.getName();
        if (method.getDeclaringClass() == Object.class) {
            return switch (name) {
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "OracleConnectionProxy(" + this.connection + ")";
                default -> throw new UnsupportedOperationException(name);
            };
        }
        if (method.isDefault()) {
            return InvocationHandler.invokeDefault(proxy, method, args);
        }
        if ("unwrap".equals(name) && args != null && args.length == 1 && args[0] instanceof Class<?> type) {
            if (type.isInstance(proxy)) {
                return proxy;
            }
        }
        if ("isWrapperFor".equals(name) && args != null && args.length == 1 && args[0] instanceof Class<?> type) {
            return type.isInstance(proxy) || this.connection.isWrapperFor(type);
        }
        try {
            Object result = ReflectUtil.invokeChecked(this.connection, method, args);
            if (("close".equals(name) || "abort".equals(name)) && (args == null || args.length <= 1)) {
                this.closeTunnel();
            }
            return result;
        } catch (Throwable ex) {
            if ("close".equals(name) || "abort".equals(name)) {
                this.closeTunnel();
            }
            throw ex;
        }
    }

    /**
     * 关闭Tunnel
     */
    private void closeTunnel() {
        try {
            this.tunnel.close();
        } catch (Exception ignored) {
        }
    }
}
