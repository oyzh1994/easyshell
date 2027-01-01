package cn.oyzh.easyshell.util.dragonfly;

/**
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyCommand {

    private String desc;

    private String args;

    private String command;

    private String available;

    /**
     * 获取Desc
     *
     * @return 获取到的Desc
     */
    public String getDesc() {
        return desc;
    }

    /**
     * 设置Desc
     *
     * @param desc 参数
     */
    public void setDesc(String desc) {
        this.desc = desc;
    }

    /**
     * 获取参数
     *
     * @return 获取到的参数
     */
    public String getArgs() {
        return args;
    }

    /**
     * 设置参数
     *
     * @param args 参数
     */
    public void setArgs(String args) {
        this.args = args;
    }

    /**
     * 获取命令
     *
     * @return 获取到的命令
     */
    public String getCommand() {
        return command;
    }

    /**
     * 设置命令
     *
     * @param command 命令
     */
    public void setCommand(String command) {
        this.command = command;
    }

    /**
     * 获取Available
     *
     * @return 获取到的Available
     */
    public String getAvailable() {
        return available;
    }

    /**
     * 设置Available
     *
     * @param available 参数
     */
    public void setAvailable(String available) {
        this.available = available;
    }
}
