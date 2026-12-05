package cn.oyzh.easyshell.util.driver;

import cn.oyzh.common.util.ReflectUtil;

/**
 * 动态加载驱动类型的反射入口。
 *
 * <p>应用代码不能静态引用非内置 JDBC 驱动的类型，否则驱动未随应用打包时，
 * 类验证阶段就会抛 {@link NoClassDefFoundError}。具体的类型加载、构造器授权、
 * 方法匹配与异常还原已统一沉淀到 {@link ReflectUtil}，本类保留作为驱动场景的兼容入口。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class ShellDriverReflectionUtil {

    /**
     * 构造ShellDriverReflectionUtil实例
     */
    private ShellDriverReflectionUtil() {
    }

    /**
     * 判断对象是否为指定类型或其子类、子接口。
     *
     * @param value 值
     * @param classNames 类Names
     */
    public static boolean isType(Object value, String... classNames) {
        return ReflectUtil.isType(value, classNames);
    }

    /**
     * 调用对象方法，自动匹配参数、授权非public方法并还原原始异常。
     *
     * @param target 目标
     * @param methodName 方法名称
     * @param arguments 参数
     */
    public static Object invoke(Object target, String methodName, Object... arguments)
            throws ReflectiveOperationException {
        return ReflectUtil.invokeChecked(target, methodName, arguments);
    }

    /**
     * 按指定构造参数创建动态驱动类型。
     *
     * @param classLoader 类Loader
     * @param className 类名称
     * @param parameterTypes parameterTypes
     * @param arguments 参数
     */
    public static Object construct(ClassLoader classLoader, String className,
                                   Class<?>[] parameterTypes, Object... arguments)
            throws ReflectiveOperationException {
        return ReflectUtil.newInstance(className, classLoader, parameterTypes, arguments);
    }
}
