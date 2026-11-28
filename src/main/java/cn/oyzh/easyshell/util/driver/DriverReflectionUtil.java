package cn.oyzh.easyshell.util.driver;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 在运行期访问动态加载驱动类型的反射工具。
 *
 * <p>应用代码不能静态引用非内置 JDBC 驱动的类型，否则驱动未随应用打包时，
 * 类验证阶段就会抛 {@link NoClassDefFoundError}。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class DriverReflectionUtil {

    private DriverReflectionUtil() {
    }

    /**
     * 判断对象是否为指定类型或其子类。
     */
    public static boolean isType(Object value, String... classNames) {
        if (value == null || classNames == null) {
            return false;
        }
        for (Class<?> type = value.getClass(); type != null; type = type.getSuperclass()) {
            for (String className : classNames) {
                if (type.getName().equals(className)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 调用对象公开方法。
     */
    public static Object invoke(Object target, String methodName, Object... arguments)
            throws ReflectiveOperationException {
        if (target == null) {
            return null;
        }
        Object[] values = arguments == null ? new Object[0] : arguments;
        for (Method method : target.getClass().getMethods()) {
            if (!method.getName().equals(methodName)
                    || method.getParameterCount() != values.length
                    || !accepts(method, values)) {
                continue;
            }
            try {
                return method.invoke(target, values);
            } catch (InvocationTargetException ex) {
                Throwable cause = ex.getCause();
                if (cause instanceof ReflectiveOperationException reflectionException) {
                    throw reflectionException;
                }
                if (cause instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (cause instanceof Error error) {
                    throw error;
                }
                throw ex;
            }
        }
        throw new NoSuchMethodException(target.getClass().getName() + "." + methodName);
    }

    /**
     * 按指定构造参数创建动态驱动类型。
     */
    public static Object construct(ClassLoader classLoader, String className,
                                   Class<?>[] parameterTypes, Object... arguments)
            throws ReflectiveOperationException {
        Class<?> type = Class.forName(className, true, classLoader);
        Constructor<?> constructor = type.getConstructor(parameterTypes);
        try {
            return constructor.newInstance(arguments);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof ReflectiveOperationException reflectionException) {
                throw reflectionException;
            }
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw ex;
        }
    }

    private static boolean accepts(Method method, Object[] arguments) {
        Class<?>[] parameterTypes = method.getParameterTypes();
        for (int i = 0; i < parameterTypes.length; i++) {
            Object argument = arguments[i];
            if (argument == null) {
                if (parameterTypes[i].isPrimitive()) {
                    return false;
                }
            } else if (!wrap(parameterTypes[i]).isInstance(argument)) {
                return false;
            }
        }
        return true;
    }

    private static Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        return type;
    }
}
