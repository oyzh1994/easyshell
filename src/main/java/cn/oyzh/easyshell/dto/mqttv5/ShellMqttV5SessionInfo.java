package cn.oyzh.easyshell.dto.mqttv5;

/**
 * MQTT v5 会话与连接能力信息（来自 CONNECT 设置与 CONNACK 协商结果）
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5SessionInfo {

    /**
     * 实际客户端ID
     */
    private String clientId;

    /**
     * 请求的客户端ID
     */
    private String requestedClientId;

    /**
     * 服务端地址
     */
    private String serverUri;

    /**
     * 协议版本
     */
    private String protocolVersion = "5.0";

    /**
     * 服务端是否恢复已有会话
     */
    private boolean sessionPresent;

    /**
     * Clean Start
     */
    private boolean cleanStart;

    /**
     * 会话过期时间（秒）
     */
    private long sessionExpiryInterval;

    /**
     * Keep Alive（秒）
     */
    private int keepAlive;

    /**
     * 服务端分配的客户端ID
     */
    private String assignedClientId;

    /**
     * 服务端 Keep Alive（秒）
     */
    private Integer serverKeepAlive;

    /**
     * 接收最大值
     */
    private Integer receiveMaximum;

    /**
     * 服务端最大 QoS
     */
    private Integer maximumQos;

    /**
     * 服务端是否支持 Retain
     */
    private Boolean retainAvailable;

    /**
     * 最大报文大小
     */
    private Long maximumPacketSize;

    /**
     * 主题别名最大值
     */
    private Integer topicAliasMaximum;

    /**
     * 是否支持通配符订阅
     */
    private Boolean wildcardSubscriptionAvailable;

    /**
     * 是否支持订阅标识符
     */
    private Boolean subscriptionIdentifiersAvailable;

    /**
     * 是否支持共享订阅
     */
    private Boolean sharedSubscriptionAvailable;

    /**
     * 响应信息
     */
    private String responseInformation;

    /**
     * 服务端引用
     */
    private String serverReference;

    /**
     * 连接时间
     */
    private long connectedAt;

    /**
     * 重连次数
     */
    private int reconnectCount;

    /**
     * 是否启用自动重连
     */
    private boolean autoReconnect;

    /**
     * 获取实际客户端ID
     *
     * @return 客户端ID
     */
    public String getClientId() {
        return clientId;
    }

    /**
     * 设置实际客户端ID
     *
     * @param clientId 客户端ID
     */
    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    /**
     * 获取请求的客户端ID
     *
     * @return 请求的客户端ID
     */
    public String getRequestedClientId() {
        return requestedClientId;
    }

    /**
     * 设置请求的客户端ID
     *
     * @param requestedClientId 请求的客户端ID
     */
    public void setRequestedClientId(String requestedClientId) {
        this.requestedClientId = requestedClientId;
    }

    /**
     * 获取服务端地址
     *
     * @return 服务端地址
     */
    public String getServerUri() {
        return serverUri;
    }

    /**
     * 设置服务端地址
     *
     * @param serverUri 服务端地址
     */
    public void setServerUri(String serverUri) {
        this.serverUri = serverUri;
    }

    /**
     * 获取协议版本
     *
     * @return 协议版本
     */
    public String getProtocolVersion() {
        return protocolVersion;
    }

    /**
     * 设置协议版本
     *
     * @param protocolVersion 协议版本
     */
    public void setProtocolVersion(String protocolVersion) {
        this.protocolVersion = protocolVersion;
    }

    /**
     * 服务端是否恢复已有会话
     *
     * @return 结果
     */
    public boolean isSessionPresent() {
        return sessionPresent;
    }

    /**
     * 设置服务端是否恢复已有会话
     *
     * @param sessionPresent 是否恢复
     */
    public void setSessionPresent(boolean sessionPresent) {
        this.sessionPresent = sessionPresent;
    }

    /**
     * 是否 Clean Start
     *
     * @return 结果
     */
    public boolean isCleanStart() {
        return cleanStart;
    }

    /**
     * 设置是否 Clean Start
     *
     * @param cleanStart 是否 Clean Start
     */
    public void setCleanStart(boolean cleanStart) {
        this.cleanStart = cleanStart;
    }

    /**
     * 获取会话过期时间（秒）
     *
     * @return 会话过期时间
     */
    public long getSessionExpiryInterval() {
        return sessionExpiryInterval;
    }

    /**
     * 设置会话过期时间（秒）
     *
     * @param sessionExpiryInterval 会话过期时间
     */
    public void setSessionExpiryInterval(long sessionExpiryInterval) {
        this.sessionExpiryInterval = sessionExpiryInterval;
    }

    /**
     * 获取 Keep Alive（秒）
     *
     * @return Keep Alive
     */
    public int getKeepAlive() {
        return keepAlive;
    }

    /**
     * 设置 Keep Alive（秒）
     *
     * @param keepAlive Keep Alive
     */
    public void setKeepAlive(int keepAlive) {
        this.keepAlive = keepAlive;
    }

    /**
     * 获取服务端分配的客户端ID
     *
     * @return 服务端分配的客户端ID
     */
    public String getAssignedClientId() {
        return assignedClientId;
    }

    /**
     * 设置服务端分配的客户端ID
     *
     * @param assignedClientId 服务端分配的客户端ID
     */
    public void setAssignedClientId(String assignedClientId) {
        this.assignedClientId = assignedClientId;
    }

    /**
     * 获取服务端 Keep Alive（秒）
     *
     * @return 服务端 Keep Alive
     */
    public Integer getServerKeepAlive() {
        return serverKeepAlive;
    }

    /**
     * 设置服务端 Keep Alive（秒）
     *
     * @param serverKeepAlive 服务端 Keep Alive
     */
    public void setServerKeepAlive(Integer serverKeepAlive) {
        this.serverKeepAlive = serverKeepAlive;
    }

    /**
     * 获取接收最大值
     *
     * @return 接收最大值
     */
    public Integer getReceiveMaximum() {
        return receiveMaximum;
    }

    /**
     * 设置接收最大值
     *
     * @param receiveMaximum 接收最大值
     */
    public void setReceiveMaximum(Integer receiveMaximum) {
        this.receiveMaximum = receiveMaximum;
    }

    /**
     * 获取服务端最大 QoS
     *
     * @return 服务端最大 QoS
     */
    public Integer getMaximumQos() {
        return maximumQos;
    }

    /**
     * 设置服务端最大 QoS
     *
     * @param maximumQos 服务端最大 QoS
     */
    public void setMaximumQos(Integer maximumQos) {
        this.maximumQos = maximumQos;
    }

    /**
     * 服务端是否支持 Retain
     *
     * @return 结果
     */
    public Boolean getRetainAvailable() {
        return retainAvailable;
    }

    /**
     * 设置服务端是否支持 Retain
     *
     * @param retainAvailable 是否支持 Retain
     */
    public void setRetainAvailable(Boolean retainAvailable) {
        this.retainAvailable = retainAvailable;
    }

    /**
     * 获取最大报文大小
     *
     * @return 最大报文大小
     */
    public Long getMaximumPacketSize() {
        return maximumPacketSize;
    }

    /**
     * 设置最大报文大小
     *
     * @param maximumPacketSize 最大报文大小
     */
    public void setMaximumPacketSize(Long maximumPacketSize) {
        this.maximumPacketSize = maximumPacketSize;
    }

    /**
     * 获取主题别名最大值
     *
     * @return 主题别名最大值
     */
    public Integer getTopicAliasMaximum() {
        return topicAliasMaximum;
    }

    /**
     * 设置主题别名最大值
     *
     * @param topicAliasMaximum 主题别名最大值
     */
    public void setTopicAliasMaximum(Integer topicAliasMaximum) {
        this.topicAliasMaximum = topicAliasMaximum;
    }

    /**
     * 是否支持通配符订阅
     *
     * @return 结果
     */
    public Boolean getWildcardSubscriptionAvailable() {
        return wildcardSubscriptionAvailable;
    }

    /**
     * 设置是否支持通配符订阅
     *
     * @param wildcardSubscriptionAvailable 是否支持通配符订阅
     */
    public void setWildcardSubscriptionAvailable(Boolean wildcardSubscriptionAvailable) {
        this.wildcardSubscriptionAvailable = wildcardSubscriptionAvailable;
    }

    /**
     * 是否支持订阅标识符
     *
     * @return 结果
     */
    public Boolean getSubscriptionIdentifiersAvailable() {
        return subscriptionIdentifiersAvailable;
    }

    /**
     * 设置是否支持订阅标识符
     *
     * @param subscriptionIdentifiersAvailable 是否支持订阅标识符
     */
    public void setSubscriptionIdentifiersAvailable(Boolean subscriptionIdentifiersAvailable) {
        this.subscriptionIdentifiersAvailable = subscriptionIdentifiersAvailable;
    }

    /**
     * 是否支持共享订阅
     *
     * @return 结果
     */
    public Boolean getSharedSubscriptionAvailable() {
        return sharedSubscriptionAvailable;
    }

    /**
     * 设置是否支持共享订阅
     *
     * @param sharedSubscriptionAvailable 是否支持共享订阅
     */
    public void setSharedSubscriptionAvailable(Boolean sharedSubscriptionAvailable) {
        this.sharedSubscriptionAvailable = sharedSubscriptionAvailable;
    }

    /**
     * 获取响应信息
     *
     * @return 响应信息
     */
    public String getResponseInformation() {
        return responseInformation;
    }

    /**
     * 设置响应信息
     *
     * @param responseInformation 响应信息
     */
    public void setResponseInformation(String responseInformation) {
        this.responseInformation = responseInformation;
    }

    /**
     * 获取服务端引用
     *
     * @return 服务端引用
     */
    public String getServerReference() {
        return serverReference;
    }

    /**
     * 设置服务端引用
     *
     * @param serverReference 服务端引用
     */
    public void setServerReference(String serverReference) {
        this.serverReference = serverReference;
    }

    /**
     * 获取连接时间
     *
     * @return 连接时间
     */
    public long getConnectedAt() {
        return connectedAt;
    }

    /**
     * 设置连接时间
     *
     * @param connectedAt 连接时间
     */
    public void setConnectedAt(long connectedAt) {
        this.connectedAt = connectedAt;
    }

    /**
     * 获取重连次数
     *
     * @return 重连次数
     */
    public int getReconnectCount() {
        return reconnectCount;
    }

    /**
     * 设置重连次数
     *
     * @param reconnectCount 重连次数
     */
    public void setReconnectCount(int reconnectCount) {
        this.reconnectCount = reconnectCount;
    }

    /**
     * 是否启用自动重连
     *
     * @return 结果
     */
    public boolean isAutoReconnect() {
        return autoReconnect;
    }

    /**
     * 设置是否启用自动重连
     *
     * @param autoReconnect 是否启用自动重连
     */
    public void setAutoReconnect(boolean autoReconnect) {
        this.autoReconnect = autoReconnect;
    }
}