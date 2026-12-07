package cn.oyzh.easyshell.llm.mcp;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;
import java.util.Objects;

/**
 * MCP Server 配置。
 *
 * @author oyzh
 * @since 2026-11-20
 */
@Table("t_llm_mcp_server")
public class LLMMcpServer implements Serializable {

    @Column
    @PrimaryKey
    private String uid;

    @Column
    private String name;

    /**
     * 传输方式序号，见 {@link LLMMcpTransport}。
     */
    @Column
    private Integer transportType = LLMMcpTransport.STDIO.ordinal();

    /**
     * stdio 启动命令，支持引号参数。
     */
    @Column
    private String commandText;

    /**
     * stdio 进程工作目录。
     */
    @Column
    private String workingDirectory;

    /**
     * stdio 环境变量，每行一个 KEY=VALUE。
     */
    @Column
    private String environmentText;

    /**
     * HTTP/WebSocket 服务地址。
     */
    @Column
    private String url;

    /**
     * HTTP/WebSocket 请求头，每行一个 Name: Value。
     */
    @Column
    private String headersText;

    /**
     * 工具白名单，每行一个原始工具名；为空时启用全部工具。
     */
    @Column
    private String toolNamesText;

    /**
     * 初始化与工具调用超时秒数。
     */
    @Column
    private Integer timeoutSeconds = 60;

    @Column
    private Boolean enabled = true;

    @JSONField(serialize = false, deserialize = false)
    private transient LLMMcpConnectionState connectionState = LLMMcpConnectionState.UNKNOWN;

    @JSONField(serialize = false, deserialize = false)
    private transient String connectionMessage;

    @JSONField(serialize = false, deserialize = false)
    private transient int toolCount;

    @JSONField(serialize = false, deserialize = false)
    private transient boolean enabling;

    @JSONField(serialize = false, deserialize = false)
    private transient boolean checking;

    /**
     * 获取Uid
     *
     * @return 获取到的Uid
     */
    public String getUid() {
        return uid;
    }

    /**
     * 设置Uid
     *
     * @param uid 参数
     */
    public void setUid(String uid) {
        this.uid = uid;
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取Transport类型
     *
     * @return 获取到的Transport类型
     */
    public int getTransportType() {
        return LLMMcpTransport.fromOrdinal(
                this.transportType == null
                        ? LLMMcpTransport.STDIO.ordinal()
                        : this.transportType).ordinal();
    }

    /**
     * 设置Transport类型
     *
     * @param transportType transport类型
     */
    public void setTransportType(int transportType) {
        this.transportType = LLMMcpTransport.fromOrdinal(transportType).ordinal();
    }

    /**
     * 获取Transport
     *
     * @return 获取到的Transport
     */
    @JSONField(serialize = false, deserialize = false)
    public LLMMcpTransport getTransport() {
        return LLMMcpTransport.fromOrdinal(this.getTransportType());
    }

    /**
     * 设置Transport
     *
     * @param transport 参数
     */
    @JSONField(serialize = false, deserialize = false)
    public void setTransport(LLMMcpTransport transport) {
        this.transportType = (transport == null ? LLMMcpTransport.STDIO : transport).ordinal();
    }

    /**
     * 获取Transport名称
     *
     * @return 获取到的Transport名称
     */
    public String getTransportName() {
        return this.getTransport().getDisplayName();
    }

    /**
     * 获取命令文本
     *
     * @return 获取到的命令文本
     */
    public String getCommandText() {
        return commandText;
    }

    /**
     * 设置命令文本
     *
     * @param commandText 命令文本
     */
    public void setCommandText(String commandText) {
        this.commandText = commandText;
    }

    /**
     * 获取Working目录
     *
     * @return 获取到的Working目录
     */
    public String getWorkingDirectory() {
        return workingDirectory;
    }

    /**
     * 设置Working目录
     *
     * @param workingDirectory working目录
     */
    public void setWorkingDirectory(String workingDirectory) {
        this.workingDirectory = workingDirectory;
    }

    /**
     * 获取Environment文本
     *
     * @return 获取到的Environment文本
     */
    public String getEnvironmentText() {
        return environmentText;
    }

    /**
     * 设置Environment文本
     *
     * @param environmentText environment文本
     */
    public void setEnvironmentText(String environmentText) {
        this.environmentText = environmentText;
    }

    /**
     * 获取URL
     *
     * @return 获取到的URL
     */
    public String getUrl() {
        return url;
    }

    /**
     * 设置URL
     *
     * @param url URL
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * 获取Headers文本
     *
     * @return 获取到的Headers文本
     */
    public String getHeadersText() {
        return headersText;
    }

    /**
     * 设置Headers文本
     *
     * @param headersText headers文本
     */
    public void setHeadersText(String headersText) {
        this.headersText = headersText;
    }

    /**
     * 获取ToolNames文本
     *
     * @return 获取到的ToolNames文本
     */
    public String getToolNamesText() {
        return toolNamesText;
    }

    /**
     * 设置ToolNames文本
     *
     * @param toolNamesText toolNames文本
     */
    public void setToolNamesText(String toolNamesText) {
        this.toolNamesText = toolNamesText;
    }

    /**
     * 获取超时时间Seconds
     *
     * @return 获取到的超时时间Seconds
     */
    public int getTimeoutSeconds() {
        if (this.timeoutSeconds == null) {
            return 60;
        }
        return Math.max(1, Math.min(this.timeoutSeconds, 3600));
    }

    /**
     * 设置超时时间Seconds
     *
     * @param timeoutSeconds 超时时间Seconds
     */
    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = Math.max(1, Math.min(timeoutSeconds, 3600));
    }

    /**
     * 判断是否为Enabled
     *
     * @return 是否满足条件
     */
    public boolean isEnabled() {
        return BooleanUtil.isTrue(this.enabled);
    }

    /**
     * 设置Enabled
     *
     * @param enabled 参数
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取连接状态
     *
     * @return 获取到的连接状态
     */
    @JSONField(serialize = false, deserialize = false)
    public LLMMcpConnectionState getConnectionState() {
        return this.connectionState == null ? LLMMcpConnectionState.UNKNOWN : this.connectionState;
    }

    /**
     * 设置连接状态
     *
     * @param connectionState 连接状态
     * @param toolCount tool数量
     * @param connectionMessage 连接消息
     */
    @JSONField(serialize = false, deserialize = false)
    public void setConnectionState(LLMMcpConnectionState connectionState, int toolCount, String connectionMessage) {
        this.connectionState = connectionState == null ? LLMMcpConnectionState.UNKNOWN : connectionState;
        this.toolCount = toolCount;
        this.connectionMessage = connectionMessage;
    }

    /**
     * 设置连接状态
     *
     * @param connectionState 连接状态
     */
    @JSONField(serialize = false, deserialize = false)
    public void setConnectionState(LLMMcpConnectionState connectionState) {
        this.setConnectionState(connectionState, 0, null);
    }

    /**
     * 获取连接状态文本
     *
     * @return 获取到的连接状态文本
     */
    @JSONField(serialize = false, deserialize = false)
    public String getConnectionStatusText() {
        return this.getConnectionState().getDisplayText(this.toolCount);
    }

    /**
     * 获取连接消息
     *
     * @return 获取到的连接消息
     */
    @JSONField(serialize = false, deserialize = false)
    public String getConnectionMessage() {
        return this.connectionMessage;
    }

    /**
     * 判断是否为Enabling
     *
     * @return 是否满足条件
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isEnabling() {
        return this.enabling;
    }

    /**
     * 设置Enabling
     *
     * @param enabling 参数
     */
    @JSONField(serialize = false, deserialize = false)
    public void setEnabling(boolean enabling) {
        this.enabling = enabling;
    }

    /**
     * 判断是否为Checking
     *
     * @return 是否满足条件
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isChecking() {
        return this.checking;
    }

    /**
     * 设置Checking
     *
     * @param checking 参数
     */
    @JSONField(serialize = false, deserialize = false)
    public void setChecking(boolean checking) {
        this.checking = checking;
    }

    /**
     * 表格展示用的连接目标。
     *
     * @return 连接目标
     */
    public String getEndpointText() {
        String value = this.getTransport() == LLMMcpTransport.STDIO
                ? this.commandText
                : this.url;
        if (StringUtil.isBlank(value)) {
            return "";
        }
        return value.trim();
    }

    /**
     * 判断是否包含ToolFilter
     *
     * @return 是否满足条件
     */
    public boolean hasToolFilter() {
        return StringUtil.isNotBlank(this.toolNamesText);
    }

    /**
     * 获取ToolFilter文本
     *
     * @return 获取到的ToolFilter文本
     */
    public String getToolFilterText() {
        if (!this.hasToolFilter()) {
            return "";
        }
        return String.join(", ", LLMMcpConfigParser.parseToolNames(this.toolNamesText));
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof LLMMcpServer that)) {
            return false;
        }
        return Objects.equals(this.uid, that.uid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.uid);
    }

    @Override
    public String toString() {
        return this.name == null ? "" : this.name;
    }
}
