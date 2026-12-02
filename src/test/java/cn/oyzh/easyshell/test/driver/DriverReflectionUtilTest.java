package cn.oyzh.easyshell.test.driver;

import cn.oyzh.easyshell.util.driver.ShellDriverReflectionUtil;
import org.junit.Test;

import java.sql.SQLException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

/**
 * 动态驱动反射访问测试。
 */
public class DriverReflectionUtilTest {

    /**
     * 驱动包装类往往不是public，但方法是public，反射调用前应主动授权。
     */
    @Test
    public void invokesPublicMethodOfNonPublicClass() throws Exception {
        Object target = new HiddenDriverObject();

        Object result = ShellDriverReflectionUtil.invoke(target, "echo", "ok");

        assertEquals("ok", result);
    }

    /**
     * 非public驱动类的public构造器同样需要授权。
     */
    @Test
    public void constructsNonPublicClass() throws Exception {
        Object result = ShellDriverReflectionUtil.construct(
                HiddenDriverObject.class.getClassLoader(),
                HiddenDriverObject.class.getName(),
                new Class<?>[0]);

        assertNotNull(result);
    }

    /**
     * null参数不能按null.getClass()匹配方法，否则动态驱动调用会失败。
     */
    @Test
    public void matchesNullArgument() throws Exception {
        Object result = ShellDriverReflectionUtil.invoke(new HiddenDriverObject(), "nullable", (Object) null);

        assertEquals("null", result);
    }

    /**
     * 驱动方法抛出的受检异常应原样返回给调用方。
     */
    @Test
    public void unwrapsInvocationCause() throws Exception {
        try {
            ShellDriverReflectionUtil.invoke(new HiddenDriverObject(), "fail");
            fail("expected SQLException");
        } catch (ReflectiveOperationException ex) {
            assertEquals(java.lang.reflect.InvocationTargetException.class, ex.getClass());
            assertEquals(SQLException.class, ex.getCause().getClass());
            assertEquals("boom", ex.getCause().getMessage());
        }
    }

    /**
     * 模拟OraclePreparedStatementWrapper：类非public，方法public。
     */
    static class HiddenDriverObject {

        public HiddenDriverObject() {
        }

        public String echo(String value) {
            return value;
        }

        public String nullable(String value) {
            return value == null ? "null" : value;
        }

        public String fail() throws SQLException {
            throw new SQLException("boom");
        }
    }
}
