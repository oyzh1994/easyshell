package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.util.dameng.ShellDamengDataUtil;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * 达梦二进制空值绑定测试。
 * <p>
 * 达梦对 RAW/BINARY/VARBINARY 列不接受 {@code setBytes(index, new byte[0])}，
 * 会抛「数据类型不匹配」。数据页清空单元格时传入空 byte[]，必须在绑定前归一化为 NULL，
 * 与 SQL 字面量路径（parameterizedForSql）语义一致。
 */
public class DamengEmptyBinaryBindTest {

    /**
     * 空 byte[] 归一化为 setNull，而非 setBytes。
     */
    @Test
    public void emptyByteArrayBindsAsNull() throws Throwable {
        RecordingStatement recorder = new RecordingStatement();
        ShellDamengDataUtil.setVal(recorder.proxy(), new byte[0], 1);
        assertEquals(1, recorder.calls.size());
        assertEquals("setNull", recorder.calls.get(0).method);
        assertEquals(1, recorder.calls.get(0).index);
    }

    /**
     * 非空 byte[] 仍走 setBytes，保留原始字节。
     */
    @Test
    public void nonEmptyByteArrayStillBindsAsBytes() throws Throwable {
        RecordingStatement recorder = new RecordingStatement();
        byte[] value = new byte[]{0, 1, 2, (byte) 0xFF};
        ShellDamengDataUtil.setVal(recorder.proxy(), value, 2);
        assertEquals(1, recorder.calls.size());
        assertEquals("setBytes", recorder.calls.get(0).method);
        assertEquals(2, recorder.calls.get(0).index);
        assertArrayEquals(value, (byte[]) recorder.calls.get(0).value);
    }

    /**
     * null 值仍走 setNull（不因归一化改变行为）。
     */
    @Test
    public void nullValueBindsAsNull() throws Throwable {
        RecordingStatement recorder = new RecordingStatement();
        ShellDamengDataUtil.setVal(recorder.proxy(), null, 3);
        assertEquals(1, recorder.calls.size());
        assertEquals("setNull", recorder.calls.get(0).method);
        assertEquals(3, recorder.calls.get(0).index);
    }

    /**
     * 非二进制值（如整数、字符串）绑定行为不变。
     */
    @Test
    public void nonBinaryValueBindingUnchanged() throws Throwable {
        RecordingStatement recorder = new RecordingStatement();
        ShellDamengDataUtil.setVal(recorder.proxy(), "hello", 4);
        assertEquals(1, recorder.calls.size());
        assertEquals("setString", recorder.calls.get(0).method);
        assertEquals("hello", recorder.calls.get(0).value);
    }

    /**
     * 记录绑定调用的动态代理。
     */
    private static class RecordingStatement implements InvocationHandler {
        private final List<Call> calls = new ArrayList<>();

        /**
         * 创建代理
         *
         * @return 语句代理
         */
        private PreparedStatement proxy() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class}, this);
        }

        /**
         * 拦截调用
         *
         * @param proxy  代理
         * @param method 方法
         * @param args   参数
         * @return 结果
         */
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method.getName();
            if (name.startsWith("set")) {
                int index = args != null && args.length > 0 && args[0] instanceof Integer i ? i : -1;
                Object value = args != null && args.length > 1 ? args[1] : null;
                calls.add(new Call(name, index, value));
            } else if ("toString".equals(name)) {
                return "RecordingStatement";
            } else if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            } else if ("equals".equals(name)) {
                return proxy == args[0];
            }
            return null;
        }
    }

    /**
     * 绑定调用记录
     *
     * @param method 方法名
     * @param index  下标
     * @param value  值
     */
    private record Call(String method, int index, Object value) {
    }
}
