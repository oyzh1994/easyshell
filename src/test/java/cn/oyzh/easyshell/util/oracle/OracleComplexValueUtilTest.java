package cn.oyzh.easyshell.util.oracle;

import org.junit.Test;

import java.lang.reflect.Proxy;
import java.sql.Array;
import java.sql.Connection;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

/**
 * Oracle集合值绑定测试。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class OracleComplexValueUtilTest {

    /**
     * Oracle JDBC不支持标准createArrayOf，必须走驱动专用的createOracleArray。
     */
    @Test
    public void createArrayUsesOracleDriverApi() throws Exception {
        Object[] values = {"a", "b"};
        Array expected = arrayProxy();
        OracleDriverStub driver = new OracleDriverStub(expected, false);
        Connection connection = connectionProxy(driver);

        Array actual = ShellOracleComplexValueUtil.createOracleArray(connection, "SCOTT.STR_TAB", values);

        assertSame(expected, actual);
        assertEquals("SCOTT.STR_TAB", driver.typeName);
        assertSame(values, driver.values);
    }

    /**
     * 老版本驱动只有createARRAY时也能正常创建集合。
     */
    @Test
    public void createArrayFallsBackToCreateARRAY() throws Exception {
        Object[] values = new Object[]{1, 2};
        Array expected = arrayProxy();
        OracleDriverStub driver = new OracleDriverStub(expected, true);
        Connection connection = connectionProxy(driver);

        Array actual = ShellOracleComplexValueUtil.createOracleArray(connection, "SCOTT.NUM_TAB", values);

        assertSame(expected, actual);
        assertEquals("SCOTT.NUM_TAB", driver.typeName);
        assertSame(values, driver.values);
    }

    /**
     * 获取连接Proxy
     *
     * @param driver 参数
     * @return 处理结果
     */
    private static Connection connectionProxy(OracleDriverStub driver) {
        return (Connection) Proxy.newProxyInstance(
                OracleComplexValueUtilTest.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "unwrap" -> driver;
                    case "createArrayOf" -> {
                        fail("Oracle driver does not support createArrayOf");
                        yield null;
                    }
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "FakeConnection";
                    default -> defaultValue(method.getReturnType());
                });
    }

    /**
     * 获取数组Proxy
     *
     * @return 处理结果
     */
    private static Array arrayProxy() {
        return (Array) Proxy.newProxyInstance(
                OracleComplexValueUtilTest.class.getClassLoader(),
                new Class<?>[]{Array.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "FakeArray";
                    default -> defaultValue(method.getReturnType());
                });
    }

    /**
     * 获取默认值值
     *
     * @param type 类型
     * @return 处理结果
     */
    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == char.class) {
            return '\0';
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
        if (type == double.class) {
            return 0D;
        }
        return null;
    }

    /**
     * 模拟Oracle驱动连接；老版本只有createARRAY。
     */
    public static class OracleDriverStub {

        private final Array array;

        private final boolean legacy;

        private String typeName;

        private Object values;

        /**
         * 构造OracleDriverStub实例
         *
         * @param array 数组
         * @param legacy 参数
         */
        private OracleDriverStub(Array array, boolean legacy) {
            this.array = array;
            this.legacy = legacy;
        }

        /**
         * 创建Oracle数组
         *
         * @param typeName 类型名称
         * @param values 值列表
         * @return 处理结果
         * @throws NoSuchMethodException 异常
         */
        public Array createOracleArray(String typeName, Object values) throws NoSuchMethodException {
            if (this.legacy) {
                throw new NoSuchMethodException("createOracleArray");
            }
            this.typeName = typeName;
            this.values = values;
            return this.array;
        }

        /**
         * 创建数组
         *
         * @param typeName 类型名称
         * @param values 值列表
         * @return 处理结果
         */
        public Array createARRAY(String typeName, Object values) {
            this.typeName = typeName;
            this.values = values;
            return this.array;
        }
    }
}
