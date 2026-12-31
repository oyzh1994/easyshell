package cn.oyzh.easyshell.derby;

/**
 * Derby 例程测试用的外部 Java 方法集合。
 *
 * <p>Derby 函数/过程必须绑定到 JVM classpath 上的 Java 方法，这里提供固定返回值的方法，
 * 用于验证新建、修改（换外部方法后返回值变化）、克隆、重命名与删除。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyRoutineFunctions {

    public static int one() {
        return 1;
    }

    public static int two() {
        return 2;
    }

    public static void noop() {
    }

    public static void noop2() {
    }
}
