package cn.oyzh.easyshell.dto.dragonfly;

import cn.oyzh.common.Const;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.i18n.I18nHelper;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.resps.Slowlog;

/**
 * dragonfly慢查日志项目
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflySlowlogItem {

    /**
     * 获取日志id
     */
    public long getLogId() {
        return logId;
    }

    /**
     * 设置日志id
     *
     * @param logId 日志标识
     */
    public void setLogId(long logId) {
        this.logId = logId;
    }

    /**
     * 获取指令
     */
    public String getCommand() {
        return command;
    }

    /**
     * 设置指令
     *
     * @param command 命令
     */
    public void setCommand(String command) {
        this.command = command;
    }

    /**
     * 获取发生时间
     */
    public String getTimeStamp() {
        return timeStamp;
    }

    /**
     * 设置发生时间
     *
     * @param timeStamp 时间Stamp
     */
    public void setTimeStamp(String timeStamp) {
        this.timeStamp = timeStamp;
    }

    /**
     * 获取客户端地址
     */
    public String getClientHost() {
        return clientHost;
    }

    /**
     * 获取客户端名称
     */
    public String getClientName() {
        return clientName;
    }

    /**
     * 设置客户端名称
     *
     * @param clientName 客户端名称
     */
    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    /**
     * 获取耗时
     */
    public long getExecutionTime() {
        return executionTime;
    }

    /**
     * 设置耗时
     *
     * @param executionTime execution时间
     */
    public void setExecutionTime(long executionTime) {
        this.executionTime = executionTime;
    }

    /**
     * id
     */
    private long logId;

    /**
     * 指令
     */
    private String command;

    /**
     * 发生时间
     */
    private String timeStamp;

    /**
     * 客户端地址
     */
    private String clientHost;

    /**
     * 客户端名称
     */
    private String clientName;

    /**
     * 耗时
     */
    private long executionTime;

    /**
     * 设置客户端地址
     *
     * @param clientHost 客户端主机
     */
    public void setClientHost(String clientHost) {
        this.clientHost = clientHost;
    }

    /**
     * 设置客户端地址（从地址端口对象）
     *
     * @param hostAndPort 主机端口
     */
    public void setClientHost(HostAndPort hostAndPort) {
        this.clientHost = hostAndPort == null ? I18nHelper.unknown() : hostAndPort.toString();
    }

    /**
     * 从慢查日志生成
     *
     * @param slowlog 慢查日志
     * @return 慢查日志键
     */
    public static ShellDragonflySlowlogItem from(Slowlog slowlog) {
        ShellDragonflySlowlogItem item = new ShellDragonflySlowlogItem();
        item.setLogId(slowlog.getId());
        item.setClientName(slowlog.getClientName());
        item.setExecutionTime(slowlog.getExecutionTime());
        item.setClientHost(slowlog.getClientIpPort());
        item.setCommand(StringUtil.join(" ", slowlog.getArgs()));
        item.setTimeStamp(Const.DATE_TIME_FORMAT.format(slowlog.getTimeStamp() * 1000));
        return item;
    }
}
