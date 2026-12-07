package cn.oyzh.easyshell.fx.driver;

/**
 * 驱动导入时可选的目标类型。
 *
 * <p>JDBC 驱动的版本可以自由选择，所以 {@code kind} 为 {@link Kind#JDBC}，
 * 允许导入任意版本；协议驱动只能使用清单声明的版本，{@code kind} 为
 * {@link Kind#PROTOCOL}，导入时会做版本校验。</p>
 *
 * @param kind  类型种类
 * @param value 数据库类型或协议标识
 * @param label 显示文本
 * @author oyzh
 * @since 2026-12-08
 */
public record ShellDriverTypeChoice(Kind kind, String value, String label) {

    /**
     * 目标种类。
     */
    public enum Kind {
        /**
         * JDBC 驱动。
         */
        JDBC,
        /**
         * 协议驱动。
         */
        PROTOCOL
    }

    /**
     * 是否协议驱动。
     *
     * @return 协议驱动返回 true
     */
    public boolean isProtocol() {
        return this.kind == Kind.PROTOCOL;
    }

    @Override
    public String toString() {
        return this.label;
    }
}
