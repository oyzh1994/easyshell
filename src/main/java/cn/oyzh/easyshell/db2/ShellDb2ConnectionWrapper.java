package cn.oyzh.easyshell.db2;

import cn.oyzh.common.util.ReflectUtil;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;

/**
 * Db2连接包装器，用于在连接关闭时同步释放本地代理隧道。
 *
 * @author oyzh
 * @since 2026-11-18
 */
public final class ShellDb2ConnectionWrapper implements InvocationHandler {

    private final Connection connection;

    private final AutoCloseable tunnel;

    private Connection proxy;

    /**
     * 构造ShellDb2ConnectionWrapper实例
     *
     * @param connection 连接
     * @param tunnel 参数
     */
    private ShellDb2ConnectionWrapper(Connection connection, AutoCloseable tunnel) {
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
        ShellDb2ConnectionWrapper handler = new ShellDb2ConnectionWrapper(connection, tunnel);
        handler.proxy = (Connection) Proxy.newProxyInstance(
                connection.getClass().getClassLoader(),
                new Class<?>[]{Connection.class},
                handler
        );
        return handler.proxy;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String name = method.getName();
        if (method.getDeclaringClass() == Object.class) {
            return switch (name) {
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "Db2ConnectionProxy(" + this.connection + ")";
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
