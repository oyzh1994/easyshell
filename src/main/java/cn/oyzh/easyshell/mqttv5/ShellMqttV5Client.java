package cn.oyzh.easyshell.mqttv5;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.security.TrustAllX509TrustManager;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5PublishRequest;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5SessionInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5UserProperty;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.MqttSubscription;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.eclipse.paho.mqttv5.common.packet.UserProperty;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * MQTT v5 客户端（Eclipse Paho MQTTv5，原生 MQTT 5.0 协议）
 *
 * <p>MQTT v5 属于外置驱动协议：Paho 客户端库不随发行包提供，连接前由
 * {@code ShellProtocolDriverGuard} 校验驱动安装与版本，运行时类库由驱动包提供。</p>
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5Client implements ShellBaseClient {

    /**
     * 全局消息历史上限
     */
    public static final int MAX_GLOBAL_MESSAGES = 2000;

    /**
     * 单主题消息历史上限
     */
    public static final int MAX_TOPIC_MESSAGES = 200;

    /**
     * 主题历史上限
     */
    public static final int MAX_TOPICS = 500;

    /**
     * 系统监控订阅过滤器
     */
    public static final String SYS_FILTER = "$SYS/#";

    /**
     * 连接
     */
    private final ShellConnect shellConnect;

    /**
     * 连接状态
     */
    private final SimpleObjectProperty<ShellConnState> state =
            new SimpleObjectProperty<>(ShellConnState.NOT_INITIALIZED);

    /**
     * 状态监听
     */
    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    /**
     * 事件监听器
     */
    private final CopyOnWriteArrayList<ShellMqttV5ClientListener> listeners = new CopyOnWriteArrayList<>();

    /**
     * Paho 客户端
     */
    private volatile MqttAsyncClient client;

    /**
     * 实际连接端点（可能是跳板机/代理隧道的本地回环地址）
     */
    private volatile String endpoint;

    /**
     * 跳板转发器
     */
    private volatile SSHJumpForwarder jumpForwarder;

    /**
     * 代理隧道
     */
    private volatile ShellDBProxyTunnel proxyTunnel;

    /**
     * 会话信息
     */
    private volatile ShellMqttV5SessionInfo sessionInfo;

    /**
     * Broker 信息
     */
    private volatile ShellMqttV5BrokerInfo brokerInfo = new ShellMqttV5BrokerInfo();

    /**
     * 订阅表（按订阅顺序）
     */
    private final Map<String, ShellMqttV5Subscription> subscriptions = new LinkedHashMap<>();

    /**
     * 订阅锁
     */
    private final Object subscriptionLock = new Object();

    /**
     * 全局消息历史
     */
    private final Deque<ShellMqttV5Message> globalMessages = new ArrayDeque<>();

    /**
     * 主题消息历史
     */
    private final Map<String, Deque<ShellMqttV5Message>> topicMessages = new LinkedHashMap<>();

    /**
     * 主题消息计数
     */
    private final Map<String, Long> topicCounts = new HashMap<>();

    /**
     * 主题最近消息
     */
    private final Map<String, ShellMqttV5Message> topicLast = new HashMap<>();

    /**
     * 主题最近消息时间
     */
    private final Map<String, Long> topicLastTime = new HashMap<>();

    /**
     * 保留消息主题集合
     */
    private final Set<String> retainedTopics = new HashSet<>();

    /**
     * 消息历史锁
     */
    private final Object historyLock = new Object();

    /**
     * 消息序号
     */
    private final AtomicLong messageSeq = new AtomicLong();

    /**
     * 接收消息计数
     */
    private final AtomicLong receivedCount = new AtomicLong();

    /**
     * 发布消息计数
     */
    private final AtomicLong publishedCount = new AtomicLong();

    /**
     * 是否正在关闭（手动关闭时忽略断线回调）
     */
    private volatile boolean closing;

    /**
     * 是否已订阅系统监控主题
     */
    private volatile boolean systemSubscribed;

    /**
     * 构造MQTT v5客户端
     *
     * @param shellConnect 连接
     */
    public ShellMqttV5Client(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public void start(int timeout) {
        if (this.isConnected()) {
            return;
        }
        this.closing = false;
        this.setState(ShellConnState.CONNECTING);
        this.systemSubscribed = false;
        try {
            String uri = this.initEndpoint(timeout);
            this.endpoint = uri;
            String clientId = ShellMqttV5Options.resolveClientId(this.shellConnect);
            MqttAsyncClient newClient = new MqttAsyncClient(uri, clientId, new MemoryPersistence());
            MqttConnectionOptions options = this.buildOptions(timeout);
            newClient.setCallback(new ClientCallback());
            this.client = newClient;
            IMqttToken token = newClient.connect(options);
            token.waitForCompletion(Math.max(timeout, 1000));
            // 采集连接握手报文
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_CONNECT, true, 0, null, 0);
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_CONNACK, false, 0, null, 0);
            // 记录会话与 CONNACK 协商信息
            this.sessionInfo = this.buildSessionInfo(clientId, uri, token, options);
            int connectTimeout = Math.max(this.shellConnect.connectTimeOutMs(), 1000);
            // 初始化订阅表已有记录的原始状态后，恢复之前的订阅（仅当会话被恢复或用户主动重连时）
            this.setState(ShellConnState.CONNECTED);
            JulLog.info("mqttv5 client connected, endpoint: {}, clientId: {}, sessionPresent: {}",
                    uri, clientId, this.sessionInfo.isSessionPresent());
            ShellClientChecker.push(this);
            this.notifySessionChanged();
            this.notifyConnected(false);
            // 开启 $SYS 监控（只读操作，失败不影响连接）
            ThreadUtil.start(() -> {
                try {
                    this.subscribeSystemMonitor();
                } catch (Exception ex) {
                    JulLog.warn("mqttv5 subscribe $SYS/# error", ex);
                }
            });
        } catch (Exception ex) {
            this.closeInner();
            if (this.state.get() != ShellConnState.FAILED) {
                this.setState(ShellConnState.FAILED);
            }
            String message = this.errorMessage(ex);
            JulLog.warn("mqttv5 client start error: {}", message, ex);
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(message, ex);
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    @Override
    public boolean isConnected() {
        MqttAsyncClient current = this.client;
        return current != null && current.isConnected() && this.getState() == ShellConnState.CONNECTED;
    }

    @Override
    public void close() {
        this.closing = true;
        this.closeInner();
        this.setState(ShellConnState.CLOSED);
    }

    /**
     * 关闭内部资源
     */
    private void closeInner() {
        ShellClientChecker.remove(this);
        MqttAsyncClient current = this.client;
        this.client = null;
        this.systemSubscribed = false;
        if (current != null) {
            try {
                if (current.isConnected()) {
                    current.disconnect().waitForCompletion(Math.min(this.executeTimeout(), 3000));
                    this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_DISCONNECT, true, 0, null, 0);
                }
            } catch (Exception ex) {
                JulLog.warn("mqttv5 disconnect error", ex);
            }
            try {
                current.close();
            } catch (Exception ex) {
                JulLog.warn("mqttv5 client close error", ex);
            }
        }
        if (this.jumpForwarder != null) {
            IOUtil.close(this.jumpForwarder);
            this.jumpForwarder = null;
        }
        if (this.proxyTunnel != null) {
            IOUtil.close(this.proxyTunnel);
            this.proxyTunnel = null;
        }
        this.endpoint = null;
    }

    /**
     * 初始化端点地址
     *
     * @param timeout 连接超时（毫秒）
     * @return 端点URI
     */
    private String initEndpoint(int timeout) {
        String host = this.shellConnect.hostIp();
        int port = this.shellConnect.hostPort();
        // 跳板转发
        if (this.shellConnect.isEnableJump()) {
            if (this.jumpForwarder == null) {
                this.jumpForwarder = new SSHJumpForwarder();
            }
            List<ShellJumpConfig> jumpConfigs = this.shellConnect.getEnableJumpConfigs();
            SSHConnect target = new SSHConnect();
            target.setHost(host);
            target.setPort(port);
            int localPort = this.jumpForwarder.forward(jumpConfigs, target);
            host = "127.0.0.1";
            port = localPort;
        } else if (this.jumpForwarder != null) {
            IOUtil.close(this.jumpForwarder);
            this.jumpForwarder = null;
        }
        // 代理隧道
        if (this.shellConnect.isEnableProxy()) {
            ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
            if (proxyConfig == null) {
                throw new ShellException("Proxy is enabled but proxy config is empty");
            }
            if (!proxyConfig.isNoneProxy()) {
                if (StringUtil.isBlank(proxyConfig.getHost()) || proxyConfig.getPort() <= 0) {
                    throw new ShellException("Proxy host or port is invalid");
                }
                if (this.proxyTunnel != null) {
                    IOUtil.close(this.proxyTunnel);
                    this.proxyTunnel = null;
                }
                this.proxyTunnel = new ShellDBProxyTunnel(proxyConfig, host, port, Math.max(timeout, 1000));
                try {
                    port = this.proxyTunnel.start();
                } catch (Exception ex) {
                    throw new ShellException("Unable to start mqtt proxy tunnel: " + ShellMqttV5Client.message(ex), ex);
                }
                host = "127.0.0.1";
            }
        } else if (this.proxyTunnel != null) {
            IOUtil.close(this.proxyTunnel);
            this.proxyTunnel = null;
        }
        if (host == null || host.isEmpty() || port <= 0) {
            throw new ShellException("MQTT host or port is invalid");
        }
        // 兼容IPv6地址
        if (host.contains(":") && !host.startsWith("[")) {
            host = "[" + host + "]";
        }
        String scheme = this.shellConnect.isSSLMode() ? "ssl" : "tcp";
        return scheme + "://" + host + ":" + port;
    }

    /**
     * 构建连接选项
     *
     * @param timeout 连接超时（毫秒）
     * @return 连接选项
     * @throws Exception 异常
     */
    private MqttConnectionOptions buildOptions(int timeout) throws Exception {
        MqttConnectionOptions options = new MqttConnectionOptions();
        options.setCleanStart(ShellMqttV5Options.isCleanStart(this.shellConnect));
        options.setSessionExpiryInterval((long) ShellMqttV5Options.getSessionExpiry(this.shellConnect));
        options.setKeepAliveInterval(ShellMqttV5Options.getKeepAlive(this.shellConnect));
        options.setConnectionTimeout(Math.max(1, timeout / 1000));
        boolean autoReconnect = ShellMqttV5Options.isAutoReconnect(this.shellConnect);
        options.setAutomaticReconnect(autoReconnect);
        if (autoReconnect) {
            options.setAutomaticReconnectDelay(1, 30);
        }
        options.setUseSubscriptionIdentifiers(true);
        String user = this.shellConnect.getUser();
        if (StringUtil.isNotBlank(user)) {
            options.setUserName(user.trim());
            String password = this.shellConnect.getPassword();
            options.setPassword(StringUtil.isBlank(password) ? new byte[0] : password.getBytes(StandardCharsets.UTF_8));
        }
        if (this.shellConnect.isSSLMode()) {
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{new TrustAllX509TrustManager()}, new SecureRandom());
            options.setSocketFactory(sslContext.getSocketFactory());
            options.setHttpsHostnameVerificationEnabled(false);
            options.setSSLHostnameVerifier((hostname, session) -> true);
        }
        // 遗嘱消息
        if (ShellMqttV5Options.isWillEnabled(this.shellConnect)) {
            String willTopic = ShellMqttV5Options.getWillTopic(this.shellConnect);
            if (!ShellMqttV5Util.isValidTopicName(willTopic)) {
                throw new ShellException("Invalid MQTT will topic: " + willTopic);
            }
            String willPayload = ShellMqttV5Options.getWillPayload(this.shellConnect);
            MqttMessage willMessage = new MqttMessage(willPayload == null ? new byte[0] : willPayload.getBytes(StandardCharsets.UTF_8));
            willMessage.setQos(ShellMqttV5Options.getWillQos(this.shellConnect));
            willMessage.setRetained(ShellMqttV5Options.isWillRetain(this.shellConnect));
            options.setWill(willTopic, willMessage);
            MqttProperties willProperties = new MqttProperties();
            int willDelay = ShellMqttV5Options.getWillDelay(this.shellConnect);
            if (willDelay > 0) {
                willProperties.setWillDelayInterval((long) willDelay);
            }
            options.setWillMessageProperties(willProperties);
        }
        return options;
    }

    /**
     * 构建会话信息
     *
     * @param clientId 客户端ID
     * @param uri      服务端URI
     * @param token    连接令牌
     * @param options  连接选项
     * @return 会话信息
     */
    private ShellMqttV5SessionInfo buildSessionInfo(String clientId, String uri, IMqttToken token,
                                                    MqttConnectionOptions options) {
        ShellMqttV5SessionInfo info = new ShellMqttV5SessionInfo();
        info.setRequestedClientId(clientId);
        info.setClientId(clientId);
        info.setServerUri(uri);
        info.setSessionPresent(token.getSessionPresent());
        info.setCleanStart(options.isCleanStart());
        info.setSessionExpiryInterval(options.getSessionExpiryInterval() == null ? 0 : options.getSessionExpiryInterval());
        info.setKeepAlive(options.getKeepAliveInterval());
        info.setAutoReconnect(options.isAutomaticReconnect());
        info.setConnectedAt(System.currentTimeMillis());
        MqttProperties props = token.getResponseProperties();
        if (props != null) {
            if (props.getAssignedClientIdentifier() != null) {
                info.setAssignedClientId(props.getAssignedClientIdentifier());
            }
            info.setServerKeepAlive(props.getServerKeepAlive());
            info.setReceiveMaximum(props.getReceiveMaximum());
            info.setMaximumQos(props.getMaximumQoS());
            info.setRetainAvailable(props.isRetainAvailable());
            info.setMaximumPacketSize(props.getMaximumPacketSize());
            info.setTopicAliasMaximum(props.getTopicAliasMaximum());
            info.setWildcardSubscriptionAvailable(props.isWildcardSubscriptionsAvailable());
            info.setSubscriptionIdentifiersAvailable(props.isSubscriptionIdentifiersAvailable());
            info.setSharedSubscriptionAvailable(props.isSharedSubscriptionAvailable());
            info.setResponseInformation(props.getResponseInfo());
            info.setServerReference(props.getServerReference());
        }
        return info;
    }

    /**
     * 获取执行超时（毫秒）
     *
     * @return 执行超时
     */
    private long executeTimeout() {
        return Math.max(this.shellConnect.executeTimeOutMs(), 1000);
    }

    /**
     * 获取已连接的客户端
     *
     * @return 客户端
     */
    private MqttAsyncClient requireClient() {
        MqttAsyncClient current = this.client;
        if (current == null || !current.isConnected()) {
            throw new ShellException("MQTT client is not connected");
        }
        return current;
    }

    /**
     * 检查可写
     */
    private void checkWritable() {
        if (this.shellConnect.isReadonly()) {
            throw new ShellReadonlyOperationException();
        }
    }

    /**
     * 格式化异常消息
     *
     * @param ex 异常
     * @return 消息
     */
    private String errorMessage(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof MqttException mqttEx) {
                int reasonCode = mqttEx.getReasonCode();
                String reason = ShellMqttV5Util.reasonCodeText(reasonCode);
                String msg = mqttEx.getMessage();
                return StringUtil.isBlank(msg) ? reason : reason + " (" + msg + ")";
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return ShellMqttV5Client.message(ex);
    }

    /**
     * 获取异常消息
     *
     * @param ex 异常
     * @return 消息
     */
    private static String message(Throwable ex) {
        String message = ex == null ? null : ex.getMessage();
        if (StringUtil.isBlank(message)) {
            return ex == null ? "Unknown error" : ex.getClass().getSimpleName();
        }
        return message;
    }

    // ======================== 监听器 ========================

    /**
     * 添加监听器
     *
     * @param listener 监听器
     */
    public void addListener(ShellMqttV5ClientListener listener) {
        if (listener != null) {
            this.listeners.addIfAbsent(listener);
        }
    }

    /**
     * 移除监听器
     *
     * @param listener 监听器
     */
    public void removeListener(ShellMqttV5ClientListener listener) {
        if (listener != null) {
            this.listeners.remove(listener);
        }
    }

    /**
     * 通知消息
     *
     * @param message 消息
     */
    private void notifyMessage(ShellMqttV5Message message) {
        for (ShellMqttV5ClientListener listener : this.listeners) {
            try {
                listener.onMessage(message);
            } catch (Exception ex) {
                JulLog.warn("mqttv5 listener onMessage error", ex);
            }
        }
    }

    /**
     * 通知订阅变化
     */
    private void notifySubscriptionsChanged() {
        for (ShellMqttV5ClientListener listener : this.listeners) {
            try {
                listener.onSubscriptionsChanged();
            } catch (Exception ex) {
                JulLog.warn("mqttv5 listener onSubscriptionsChanged error", ex);
            }
        }
    }

    /**
     * 通知会话变化
     */
    private void notifySessionChanged() {
        ShellMqttV5SessionInfo info = this.sessionInfo;
        if (info == null) {
            return;
        }
        for (ShellMqttV5ClientListener listener : this.listeners) {
            try {
                listener.onSessionChanged(info);
            } catch (Exception ex) {
                JulLog.warn("mqttv5 listener onSessionChanged error", ex);
            }
        }
    }

    /**
     * 通知 Broker 信息变化
     */
    private void notifyBrokerInfoChanged() {
        ShellMqttV5BrokerInfo info = this.brokerInfo;
        for (ShellMqttV5ClientListener listener : this.listeners) {
            try {
                listener.onBrokerInfoChanged(info);
            } catch (Exception ex) {
                JulLog.warn("mqttv5 listener onBrokerInfoChanged error", ex);
            }
        }
    }

    /**
     * 通知连接恢复
     *
     * @param reconnect 是否重连
     */
    private void notifyConnected(boolean reconnect) {
        for (ShellMqttV5ClientListener listener : this.listeners) {
            try {
                listener.onConnected(reconnect);
            } catch (Exception ex) {
                JulLog.warn("mqttv5 listener onConnected error", ex);
            }
        }
    }

    /**
     * 通知连接断开
     *
     * @param reasonCode 原因码
     * @param reason     原因
     */
    private void notifyDisconnected(int reasonCode, String reason) {
        for (ShellMqttV5ClientListener listener : this.listeners) {
            try {
                listener.onDisconnected(reasonCode, reason);
            } catch (Exception ex) {
                JulLog.warn("mqttv5 listener onDisconnected error", ex);
            }
        }
    }

    // ======================== 订阅管理 ========================

    /**
     * 订阅主题
     *
     * @param subscription 订阅
     * @return 订阅结果（含授予QoS）
     */
    public ShellMqttV5Subscription subscribe(ShellMqttV5Subscription subscription) {
        if (subscription == null) {
            throw new ShellException("Subscription is empty");
        }
        ShellMqttV5Util.validateTopicFilter(subscription.getTopicFilter());
        this.validateSubscriptionOptions(subscription);
        this.doSubscribe(subscription, true);
        return subscription;
    }

    /**
     * 校验订阅选项
     *
     * @param subscription 订阅
     */
    private void validateSubscriptionOptions(ShellMqttV5Subscription subscription) {
        int qos = subscription.getQos();
        if (qos < 0 || qos > 2) {
            throw new ShellException("Invalid MQTT QoS: " + qos);
        }
        int retainHandling = subscription.getRetainHandling();
        if (retainHandling < 0 || retainHandling > 2) {
            throw new ShellException("Invalid MQTT retain handling: " + retainHandling);
        }
        Integer subId = subscription.getSubscriptionIdentifier();
        if (subId != null && (subId < 1 || subId > 268435455)) {
            throw new ShellException("Invalid MQTT subscription identifier: " + subId);
        }
    }

    /**
     * 执行订阅
     *
     * @param subscription 订阅
     * @param updateState  是否更新状态并通知
     */
    private void doSubscribe(ShellMqttV5Subscription subscription, boolean updateState) {
        MqttAsyncClient current = this.requireClient();
        MqttSubscription mqttSub = new MqttSubscription(subscription.getTopicFilter(), subscription.getQos());
        mqttSub.setNoLocal(subscription.isNoLocal());
        mqttSub.setRetainAsPublished(subscription.isRetainAsPublished());
        mqttSub.setRetainHandling(subscription.getRetainHandling());
        MqttProperties props = null;
        if (subscription.getSubscriptionIdentifier() != null) {
            props = new MqttProperties();
            props.setSubscriptionIdentifier(subscription.getSubscriptionIdentifier());
        }
        try {
            IMqttToken token = current.subscribe(new MqttSubscription[]{mqttSub}, null, null, props);
            token.waitForCompletion(this.executeTimeout());
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_SUBSCRIBE, true,
                    token.getMessageId(), subscription.getTopicFilter(), subscription.getQos());
            int[] reasonCodes = token.getReasonCodes();
            if (reasonCodes == null || reasonCodes.length == 0) {
                reasonCodes = token.getGrantedQos();
            }
            int grantedQos = subscription.getQos();
            int subackQos = grantedQos;
            if (reasonCodes != null && reasonCodes.length > 0) {
                subackQos = reasonCodes[0];
            }
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_SUBACK, false,
                    token.getMessageId(), subscription.getTopicFilter(), subackQos);
            if (reasonCodes != null && reasonCodes.length > 0 && subackQos >= 0x80) {
                throw new ShellException("Subscribe failed: " + ShellMqttV5Util.reasonCodeText(subackQos));
            }
            grantedQos = subackQos;
            subscription.setGrantedQos(grantedQos);
            subscription.setActive(true);
            subscription.setUpdatedAt(System.currentTimeMillis());
            synchronized (this.subscriptionLock) {
                this.subscriptions.put(subscription.getTopicFilter(), subscription);
            }
            if (updateState) {
                this.notifySubscriptionsChanged();
            }
        } catch (MqttException ex) {
            throw new ShellException(this.errorMessage(ex), ex);
        }
    }

    /**
     * 取消订阅
     *
     * @param topicFilter 主题过滤器
     */
    public void unsubscribe(String topicFilter) {
        if (StringUtil.isBlank(topicFilter)) {
            return;
        }
        MqttAsyncClient current = this.requireClient();
        try {
            IMqttToken token = current.unsubscribe(topicFilter);
            token.waitForCompletion(this.executeTimeout());
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_UNSUBSCRIBE, true, token.getMessageId(), topicFilter, 0);
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_UNSUBACK, false, token.getMessageId(), topicFilter, 0);
            synchronized (this.subscriptionLock) {
                this.subscriptions.remove(topicFilter);
            }
            if (ShellMqttV5Util.SYS_FILTER.equals(topicFilter)) {
                this.systemSubscribed = false;
            }
            this.notifySubscriptionsChanged();
        } catch (MqttException ex) {
            throw new ShellException(this.errorMessage(ex), ex);
        }
    }

    /**
     * 重新订阅（更新订阅选项/重新下发订阅）
     *
     * @param subscription 订阅
     * @return 订阅结果
     */
    public ShellMqttV5Subscription resubscribe(ShellMqttV5Subscription subscription) {
        if (subscription == null) {
            throw new ShellException("Subscription is empty");
        }
        ShellMqttV5Util.validateTopicFilter(subscription.getTopicFilter());
        this.validateSubscriptionOptions(subscription);
        this.doSubscribe(subscription, true);
        return subscription;
    }

    /**
     * 获取订阅列表
     *
     * @return 订阅列表
     */
    public List<ShellMqttV5Subscription> getSubscriptions() {
        synchronized (this.subscriptionLock) {
            return new ArrayList<>(this.subscriptions.values());
        }
    }

    /**
     * 获取订阅
     *
     * @param topicFilter 主题过滤器
     * @return 订阅
     */
    public ShellMqttV5Subscription getSubscription(String topicFilter) {
        if (topicFilter == null) {
            return null;
        }
        synchronized (this.subscriptionLock) {
            return this.subscriptions.get(topicFilter);
        }
    }

    /**
     * 订阅系统监控主题
     */
    private void subscribeSystemMonitor() {
        if (this.systemSubscribed || !this.isConnected()) {
            return;
        }
        MqttAsyncClient current = this.requireClient();
        try {
            IMqttToken token = current.subscribe(new MqttSubscription[]{new MqttSubscription(SYS_FILTER, 0)},
                    null, null, null);
            token.waitForCompletion(Math.min(this.executeTimeout(), 5000));
            this.systemSubscribed = true;
        } catch (Exception ex) {
            JulLog.warn("mqttv5 subscribe $SYS/# error", ex);
        }
    }

    /**
     * 重连后恢复订阅
     */
    private void restoreSubscriptions() {
        List<ShellMqttV5Subscription> snapshot;
        synchronized (this.subscriptionLock) {
            snapshot = new ArrayList<>(this.subscriptions.values());
        }
        for (ShellMqttV5Subscription subscription : snapshot) {
            if (!subscription.isActive()) {
                continue;
            }
            try {
                this.doSubscribe(subscription, false);
            } catch (Exception ex) {
                subscription.setActive(false);
                JulLog.warn("mqttv5 restore subscription error, filter: {}", subscription.getTopicFilter(), ex);
            }
        }
        this.subscribeSystemMonitor();
        this.notifySubscriptionsChanged();
    }

    // ======================== 发布 ========================

    /**
     * 发布消息
     *
     * @param request 发布请求
     * @return 发布记录
     */
    public ShellMqttV5Message publish(ShellMqttV5PublishRequest request) {
        if (request == null) {
            throw new ShellException("Publish request is empty");
        }
        this.checkWritable();
        ShellMqttV5Util.validateTopicName(request.getTopic());
        if (request.getQos() < 0 || request.getQos() > 2) {
            throw new ShellException("Invalid MQTT QoS: " + request.getQos());
        }
        if (request.getPayloadFormat() != null && request.getPayloadFormat() != 0 && request.getPayloadFormat() != 1) {
            throw new ShellException("Invalid MQTT payload format: " + request.getPayloadFormat());
        }
        MqttAsyncClient current = this.requireClient();
        byte[] payload = request.getPayload() == null ? new byte[0] : request.getPayload();
        MqttMessage message = new MqttMessage(payload);
        message.setQos(request.getQos());
        message.setRetained(request.isRetained());
        MqttProperties props = new MqttProperties();
        boolean hasProps = false;
        if (request.getPayloadFormat() != null) {
            props.setPayloadFormat(request.getPayloadFormat() == 1);
            hasProps = true;
        }
        if (StringUtil.isNotBlank(request.getContentType())) {
            props.setContentType(request.getContentType().trim());
            hasProps = true;
        }
        if (StringUtil.isNotBlank(request.getResponseTopic())) {
            ShellMqttV5Util.validateTopicName(request.getResponseTopic());
            props.setResponseTopic(request.getResponseTopic().trim());
            hasProps = true;
        }
        if (request.getCorrelationData() != null && request.getCorrelationData().length > 0) {
            props.setCorrelationData(request.getCorrelationData());
            hasProps = true;
        }
        if (request.getMessageExpiryInterval() != null) {
            if (request.getMessageExpiryInterval() < 0) {
                throw new ShellException("Invalid MQTT message expiry interval: " + request.getMessageExpiryInterval());
            }
            props.setMessageExpiryInterval(request.getMessageExpiryInterval());
            hasProps = true;
        }
        List<UserProperty> userProperties = ShellMqttV5Util.toPahoUserProperties(request.getUserProperties());
        if (!userProperties.isEmpty()) {
            props.setUserProperties(userProperties);
            hasProps = true;
        }
        if (hasProps) {
            message.setProperties(props);
        }
        try {
            IMqttToken token = current.publish(request.getTopic(), message);
            token.waitForCompletion(this.executeTimeout());
            ShellMqttV5Message outbound = new ShellMqttV5Message();
            outbound.setId(this.messageSeq.incrementAndGet());
            outbound.setPacketType(ShellMqttV5Message.PACKET_TYPE_PUBLISH);
            outbound.setTopic(request.getTopic());
            outbound.setPayload(payload);
            outbound.setQos(request.getQos());
            outbound.setRetained(request.isRetained());
            outbound.setOutbound(true);
            outbound.setTimestamp(System.currentTimeMillis());
            outbound.setPacketId(token.getMessageId());
            outbound.setPayloadFormat(request.getPayloadFormat() == null
                    ? ShellMqttV5Message.PAYLOAD_FORMAT_UNSPECIFIED : request.getPayloadFormat());
            outbound.setContentType(request.getContentType());
            outbound.setResponseTopic(request.getResponseTopic());
            outbound.setCorrelationData(request.getCorrelationData());
            outbound.setMessageExpiryInterval(request.getMessageExpiryInterval());
            outbound.setUserProperties(request.getUserProperties());
            this.publishedCount.incrementAndGet();
            this.recordMessage(outbound);
            this.notifyMessage(outbound);
            this.recordPublishAckPackets(outbound.getPacketId(), request.getQos(), true);
            return outbound;
        } catch (MqttException ex) {
            throw new ShellException(this.errorMessage(ex), ex);
        }
    }

    /**
     * 清除主题保留消息（发布空负载保留消息）
     *
     * @param topic 主题
     */
    public void clearRetained(String topic) {
        this.checkWritable();
        ShellMqttV5PublishRequest request = new ShellMqttV5PublishRequest();
        request.setTopic(topic);
        request.setPayload(new byte[0]);
        request.setQos(0);
        request.setRetained(true);
        this.publish(request);
    }

    // ======================== 消息记录 ========================

    /**
     * 记录消息
     *
     * @param message 消息
     */
    private void recordMessage(ShellMqttV5Message message) {
        String topic = message.getTopic();
        synchronized (this.historyLock) {
            this.globalMessages.addLast(message);
            while (this.globalMessages.size() > MAX_GLOBAL_MESSAGES) {
                this.globalMessages.removeFirst();
            }
            Deque<ShellMqttV5Message> deque = this.topicMessages.get(topic);
            if (deque == null) {
                if (this.topicMessages.size() >= MAX_TOPICS) {
                    String oldest = this.topicMessages.keySet().iterator().next();
                    this.topicMessages.remove(oldest);
                    this.topicCounts.remove(oldest);
                    this.topicLast.remove(oldest);
                    this.topicLastTime.remove(oldest);
                    this.retainedTopics.remove(oldest);
                }
                deque = new ArrayDeque<>();
                this.topicMessages.put(topic, deque);
            }
            deque.addLast(message);
            while (deque.size() > MAX_TOPIC_MESSAGES) {
                deque.removeFirst();
            }
            this.topicCounts.merge(topic, 1L, Long::sum);
            this.topicLast.put(topic, message);
            this.topicLastTime.put(topic, message.getTimestamp());
            // 保留消息标记：空负载的保留消息表示清除保留
            if (message.isRetained()) {
                if (message.payloadSize() == 0) {
                    this.retainedTopics.remove(topic);
                } else {
                    this.retainedTopics.add(topic);
                }
            }
        }
    }

    /**
     * 记录控制报文（只进入全局消息流，不参与主题/订阅统计）
     *
     * @param packetType 报文类型
     * @param outbound   是否客户端发出（true=TX）
     * @param packetId   报文标识
     * @param topic      主题（可为空）
     * @param qos        QoS
     * @return 报文记录
     */
    private ShellMqttV5Message recordControlPacket(String packetType, boolean outbound, int packetId, String topic, int qos) {
        ShellMqttV5Message message = new ShellMqttV5Message();
        message.setId(this.messageSeq.incrementAndGet());
        message.setPacketType(packetType);
        message.setOutbound(outbound);
        message.setPacketId(packetId);
        message.setTopic(topic == null ? "" : topic);
        message.setQos(qos);
        message.setPayload(new byte[0]);
        message.setTimestamp(System.currentTimeMillis());
        synchronized (this.historyLock) {
            this.globalMessages.addLast(message);
            while (this.globalMessages.size() > MAX_GLOBAL_MESSAGES) {
                this.globalMessages.removeFirst();
            }
        }
        this.notifyMessage(message);
        return message;
    }

    /**
     * 记录发布消息对应的确认报文（根据QoS与方向按协议时序补充）
     *
     * @param packetId 报文标识
     * @param qos      QoS
     * @param outbound 是否为客户端发出的PUBLISH
     */
    private void recordPublishAckPackets(int packetId, int qos, boolean outbound) {
        if (qos == 1) {
            // QoS 1：接收方回复 PUBACK
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_PUBACK, !outbound, packetId, null, 0);
        } else if (qos == 2) {
            // QoS 2：PUBREC -> PUBREL -> PUBCOMP，发送方与接收方方向相反
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_PUBREC, !outbound, packetId, null, 0);
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_PUBREL, outbound, packetId, null, 0);
            this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_PUBCOMP, !outbound, packetId, null, 0);
        }
    }

    /**
     * 处理接收消息
     *
     * @param topic   主题
     * @param message Paho消息
     */
    private void handleIncomingMessage(String topic, MqttMessage message) {
        if (message == null) {
            return;
        }
        byte[] payload = message.getPayload() == null ? new byte[0] : message.getPayload();
        // 系统主题：仅更新 Broker 信息与订阅统计
        if (ShellMqttV5Util.isSystemTopic(topic)) {
            String value = new String(payload, StandardCharsets.UTF_8);
            ShellMqttV5Util.applySystemTopic(this.brokerInfo, topic, value);
            this.notifyBrokerInfoChanged();
            return;
        }
        ShellMqttV5Message msg = new ShellMqttV5Message();
        msg.setId(this.messageSeq.incrementAndGet());
        msg.setPacketType(ShellMqttV5Message.PACKET_TYPE_PUBLISH);
        msg.setTopic(topic);
        msg.setPayload(payload);
        msg.setQos(message.getQos());
        msg.setRetained(message.isRetained());
        msg.setDuplicate(message.isDuplicate());
        msg.setPacketId(message.getId());
        msg.setTimestamp(System.currentTimeMillis());
        msg.setOutbound(false);
        MqttProperties props = message.getProperties();
        if (props != null) {
            if (props.getPayloadFormat()) {
                msg.setPayloadFormat(ShellMqttV5Message.PAYLOAD_FORMAT_UTF8);
            }
            msg.setContentType(props.getContentType());
            msg.setResponseTopic(props.getResponseTopic());
            msg.setCorrelationData(props.getCorrelationData());
            msg.setMessageExpiryInterval(props.getMessageExpiryInterval());
            msg.setSubscriptionIdentifiers(props.getSubscriptionIdentifiers());
            msg.setTopicAlias(props.getTopicAlias());
            List<UserProperty> userProperties = props.getUserProperties();
            if (userProperties != null && !userProperties.isEmpty()) {
                msg.setUserProperties(ShellMqttV5Util.fromPahoUserProperties(userProperties));
            }
        }
        this.receivedCount.incrementAndGet();
        this.recordMessage(msg);
        // 更新订阅统计
        boolean changed = false;
        synchronized (this.subscriptionLock) {
            for (ShellMqttV5Subscription subscription : this.subscriptions.values()) {
                if (subscription.isActive() && ShellMqttV5Util.topicMatches(subscription.getTopicFilter(), topic)) {
                    subscription.setMessageCount(subscription.getMessageCount() + 1);
                    subscription.setLastMessageAt(msg.getTimestamp());
                    subscription.setLastTopic(topic);
                    subscription.setLastPayloadPreview(ShellMqttV5Util.payloadPreview(payload, 80));
                    changed = true;
                }
            }
        }
        this.notifyMessage(msg);
        this.recordPublishAckPackets(msg.getPacketId(), msg.getQos(), false);
        if (changed) {
            this.notifySubscriptionsChanged();
        }
    }

    /**
     * 获取全部消息历史（按时间升序）
     *
     * @return 消息列表
     */
    public List<ShellMqttV5Message> getMessages() {
        synchronized (this.historyLock) {
            return new ArrayList<>(this.globalMessages);
        }
    }

    /**
     * 获取主题消息历史（按时间升序）
     *
     * @param topic 主题
     * @return 消息列表
     */
    public List<ShellMqttV5Message> getTopicMessages(String topic) {
        if (topic == null) {
            return new ArrayList<>();
        }
        synchronized (this.historyLock) {
            Deque<ShellMqttV5Message> deque = this.topicMessages.get(topic);
            return deque == null ? new ArrayList<>() : new ArrayList<>(deque);
        }
    }

    /**
     * 获取主题摘要列表
     *
     * @return 主题摘要列表
     */
    public List<ShellMqttV5TopicInfo> getTopicInfos() {
        List<ShellMqttV5TopicInfo> infos = new ArrayList<>();
        synchronized (this.historyLock) {
            for (Map.Entry<String, Long> entry : this.topicCounts.entrySet()) {
                String topic = entry.getKey();
                ShellMqttV5TopicInfo info = new ShellMqttV5TopicInfo();
                info.setTopic(topic);
                info.setMessageCount(entry.getValue());
                info.setRetained(this.retainedTopics.contains(topic));
                info.setSubscribed(this.getSubscription(topic) != null);
                info.setLastMessage(this.topicLast.get(topic));
                Long lastTime = this.topicLastTime.get(topic);
                info.setLastTime(lastTime == null ? 0 : lastTime);
                infos.add(info);
            }
        }
        infos.sort((a, b) -> CharSequence.compare(a.getTopic() == null ? "" : a.getTopic(),
                b.getTopic() == null ? "" : b.getTopic()));
        return infos;
    }

    /**
     * 获取主题信息
     *
     * @param topic 主题
     * @return 主题信息（不存在返回null）
     */
    public ShellMqttV5TopicInfo getTopicInfo(String topic) {
        if (StringUtil.isBlank(topic)) {
            return null;
        }
        synchronized (this.historyLock) {
            if (!this.topicCounts.containsKey(topic) && !this.topicLast.containsKey(topic) && !this.retainedTopics.contains(topic)) {
                return null;
            }
            ShellMqttV5TopicInfo info = new ShellMqttV5TopicInfo();
            info.setTopic(topic);
            Long count = this.topicCounts.get(topic);
            info.setMessageCount(count == null ? 0 : count);
            info.setRetained(this.retainedTopics.contains(topic));
            info.setSubscribed(this.getSubscription(topic) != null);
            info.setLastMessage(this.topicLast.get(topic));
            Long lastTime = this.topicLastTime.get(topic);
            info.setLastTime(lastTime == null ? 0 : lastTime);
            return info;
        }
    }

    /**
     * 获取主题列表（包含已接收消息的主题与已订阅的具体主题）
     *
     * @return 主题列表
     */
    public List<ShellMqttV5TopicInfo> getTopicList() {
        Map<String, ShellMqttV5TopicInfo> infos = new LinkedHashMap<>();
        for (ShellMqttV5TopicInfo info : this.getTopicInfos()) {
            if (info != null && StringUtil.isNotEmpty(info.getTopic())) {
                infos.put(info.getTopic(), info);
            }
        }
        for (ShellMqttV5Subscription subscription : this.getSubscriptions()) {
            if (subscription == null || !subscription.isActive()) {
                continue;
            }
            String filter = subscription.getTopicFilter();
            if (!ShellMqttV5Util.isConcreteTopicFilter(filter)) {
                continue;
            }
            ShellMqttV5TopicInfo info = infos.get(filter);
            if (info == null) {
                info = new ShellMqttV5TopicInfo();
                info.setTopic(filter);
                infos.put(filter, info);
            }
            info.setSubscribed(true);
        }
        List<ShellMqttV5TopicInfo> list = new ArrayList<>(infos.values());
        list.sort((a, b) -> CharSequence.compare(a.getTopic() == null ? "" : a.getTopic(),
                b.getTopic() == null ? "" : b.getTopic()));
        return list;
    }

    /**
     * 刷新 Broker 信息（重新订阅系统监控主题并通知监听器）
     */
    public void refreshBrokerInfo() {
        if (!this.isConnected()) {
            return;
        }
        this.systemSubscribed = false;
        this.subscribeSystemMonitor();
        this.notifyBrokerInfoChanged();
    }

    /**
     * 获取主题消息计数
     *
     * @param topic 主题
     * @return 消息计数
     */
    public long getTopicMessageCount(String topic) {
        synchronized (this.historyLock) {
            Long count = this.topicCounts.get(topic);
            return count == null ? 0 : count;
        }
    }

    /**
     * 主题是否为保留消息
     *
     * @param topic 主题
     * @return 结果
     */
    public boolean isRetained(String topic) {
        synchronized (this.historyLock) {
            return this.retainedTopics.contains(topic);
        }
    }

    /**
     * 清空本地消息
     */
    public void clearMessages() {
        synchronized (this.historyLock) {
            this.globalMessages.clear();
            this.topicMessages.clear();
            this.topicCounts.clear();
            this.topicLast.clear();
            this.topicLastTime.clear();
            this.retainedTopics.clear();
        }
        for (ShellMqttV5ClientListener listener : this.listeners) {
            try {
                listener.onMessagesCleared();
            } catch (Exception ex) {
                JulLog.warn("mqttv5 listener onMessagesCleared error", ex);
            }
        }
    }

    /**
     * 获取接收消息计数
     *
     * @return 接收消息计数
     */
    public long getReceivedCount() {
        return this.receivedCount.get();
    }

    /**
     * 获取发布消息计数
     *
     * @return 发布消息计数
     */
    public long getPublishedCount() {
        return this.publishedCount.get();
    }

    /**
     * 获取会话信息
     *
     * @return 会话信息
     */
    public ShellMqttV5SessionInfo getSessionInfo() {
        return this.sessionInfo;
    }

    /**
     * 获取 Broker 信息
     *
     * @return Broker 信息
     */
    public ShellMqttV5BrokerInfo getBrokerInfo() {
        return this.brokerInfo;
    }

    /**
     * 获取实际连接端点
     *
     * @return 端点
     */
    public String getEndpoint() {
        return this.endpoint;
    }

    /**
     * 是否只读
     *
     * @return 结果
     */
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    /**
     * 客户端回调
     */
    private class ClientCallback implements MqttCallback {

        @Override
        public void disconnected(MqttDisconnectResponse disconnectResponse) {
            int reasonCode = disconnectResponse == null ? -1 : disconnectResponse.getReturnCode();
            String reason = disconnectResponse == null ? null : disconnectResponse.getReasonString();
            if (ShellMqttV5Client.this.closing) {
                return;
            }
            JulLog.warn("mqttv5 client disconnected, reasonCode: {}, reason: {}", reasonCode, reason);
            if (ShellMqttV5Client.this.getState() == ShellConnState.CONNECTED) {
                ShellMqttV5Client.this.setState(ShellConnState.INTERRUPTED);
            }
            ShellMqttV5Client.this.notifyDisconnected(reasonCode, reason);
        }

        @Override
        public void mqttErrorOccurred(MqttException exception) {
            JulLog.warn("mqttv5 client error: {}", ShellMqttV5Client.this.errorMessage(exception));
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            try {
                ShellMqttV5Client.this.handleIncomingMessage(topic, message);
            } catch (Exception ex) {
                JulLog.warn("mqttv5 handle message error, topic: {}", topic, ex);
            }
        }

        @Override
        public void deliveryComplete(IMqttToken token) {
            // 发布完成无需额外处理
        }

        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            if (!reconnect) {
                return;
            }
            ShellMqttV5Client.this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_CONNECT, true, 0, null, 0);
            ShellMqttV5Client.this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_CONNACK, false, 0, null, 0);
            JulLog.info("mqttv5 client reconnected, serverURI: {}", serverURI);
            ThreadUtil.start(() -> {
                try {
                    if (!ShellMqttV5Client.this.isConnected() && ShellMqttV5Client.this.closing) {
                        return;
                    }
                    ShellMqttV5SessionInfo info = ShellMqttV5Client.this.sessionInfo;
                    if (info != null) {
                        info.setConnectedAt(System.currentTimeMillis());
                        info.setReconnectCount(info.getReconnectCount() + 1);
                    }
                    ShellMqttV5Client.this.setState(ShellConnState.CONNECTED);
                    ShellMqttV5Client.this.restoreSubscriptions();
                    ShellMqttV5Client.this.notifySessionChanged();
                    ShellMqttV5Client.this.notifyConnected(true);
                } catch (Exception ex) {
                    JulLog.warn("mqttv5 reconnect restore error", ex);
                }
            });
        }

        @Override
        public void authPacketArrived(int reasonCode, MqttProperties properties) {
            ShellMqttV5Client.this.recordControlPacket(ShellMqttV5Message.PACKET_TYPE_AUTH, false, 0, null, 0);
        }
    }

    /**
     * 获取主题最近消息
     *
     * @param topic 主题
     * @return 最近消息
     */
    public ShellMqttV5Message getLastMessage(String topic) {
        if (topic == null) {
            return null;
        }
        synchronized (this.historyLock) {
            return this.topicLast.get(topic);
        }
    }

    /**
     * 获取主题消息历史映射的只读快照（调试/测试用）
     *
     * @return 主题集合
     */
    public Collection<String> getTopics() {
        synchronized (this.historyLock) {
            return new ArrayList<>(this.topicCounts.keySet());
        }
    }

    /**
     * 解析URI主机（调试/测试用）
     *
     * @return 主机
     */
    public String getEndpointHost() {
        try {
            return URI.create(this.endpoint).getHost();
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 获取用户属性文本
     *
     * @param message 消息
     * @return 文本
     */
    public static String userPropertiesText(ShellMqttV5Message message) {
        if (message == null || message.getUserProperties() == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (ShellMqttV5UserProperty property : message.getUserProperties()) {
            if (builder.length() > 0) {
                builder.append("\n");
            }
            builder.append(property.toString());
        }
        return builder.toString();
    }
}