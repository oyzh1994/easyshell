package cn.oyzh.easyshell.resp;

import java.util.List;

/**
 * RESP 慢查询日志（屏蔽驱动差异）
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespSlowlog {

    private final long id;
    private final long timeStamp;
    private final long executionTime;
    private final List<String> args;
    private final String clientIpPort;
    private final String clientName;

    public ShellRespSlowlog(long id, long timeStamp, long executionTime, List<String> args, String clientIpPort, String clientName) {
        this.id = id;
        this.timeStamp = timeStamp;
        this.executionTime = executionTime;
        this.args = args;
        this.clientIpPort = clientIpPort;
        this.clientName = clientName;
    }

    public long getId() {
        return id;
    }

    public long getTimeStamp() {
        return timeStamp;
    }

    public long getExecutionTime() {
        return executionTime;
    }

    public List<String> getArgs() {
        return args;
    }

    public String getClientIpPort() {
        return clientIpPort;
    }

    public String getClientName() {
        return clientName;
    }
}
