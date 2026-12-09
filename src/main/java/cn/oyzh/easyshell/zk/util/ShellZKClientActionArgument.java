package cn.oyzh.easyshell.zk.util;


/**
 * @author oyzh
 * @since 2025-09-05
 */
public class ShellZKClientActionArgument {

    private Object value;

    private String argument;

    /**
     * 获取值
     *
     * @return 获取到的值
     */
    public Object getValue() {
        return value;
    }

    /**
     * 设置值
     *
     * @param value 值
     */
    public void setValue(Object value) {
        this.value = value;
    }

    /**
     * 获取Argument
     *
     * @return 获取到的Argument
     */
    public String getArgument() {
        return argument;
    }

    /**
     * 设置Argument
     *
     * @param argument 参数
     */
    public void setArgument(String argument) {
        this.argument = argument;
    }

    /**
     * 构造ShellZKClientActionArgument实例
     *
     * @param argument 参数
     * @param value 值
     */
    public ShellZKClientActionArgument(String argument, Object value) {
        this.argument = argument;
        this.value = value;
    }

    /**
     * 构造ShellZKClientActionArgument实例
     *
     * @param argument 参数
     */
    public ShellZKClientActionArgument(String argument) {
        this.argument = argument;
    }

    /**
     * 构造ShellZKClientActionArgument实例
     *
     * @param value 值
     */
    public ShellZKClientActionArgument(Object value) {
        this.value = value;
    }

    /**
     * 获取Argument
     *
     * @param value 值
     * @return 处理结果
     */
    public static ShellZKClientActionArgument ofArgument(Object value) {
        return new ShellZKClientActionArgument(value);
    }

    /**
     * 获取Argument
     *
     * @param argument 参数
     * @return 处理结果
     */
    public static ShellZKClientActionArgument ofArgument(String argument) {
        return new ShellZKClientActionArgument(argument);
    }

    /**
     * 获取Argument
     *
     * @param arg 参数
     * @param value 值
     * @return 处理结果
     */
    public static ShellZKClientActionArgument ofArgument(String arg, Object value) {
        return new ShellZKClientActionArgument(arg, value);
    }

}
