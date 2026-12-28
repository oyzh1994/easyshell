package cn.oyzh.easyshell.mqttv3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.security.TrustAllX509TrustManager;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttBrokerInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttClientListener;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttPublishRequest;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSessionInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSubscription;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttTopicInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttUserProperty;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.mqtt.ShellMqttUtil;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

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
 * MQTT v3 客户端（Eclipse Paho MQTTv3，原生 MQTT 3.1/3.1.1 协议）
 *
 * <p>MQTT v3 属于外置驱动协议：Paho 客户端库不随发行包提供，连接前由
 * {@code ShellProtocolDriverGuard} 校验驱动安装与版本，运行时类库由驱动包提供。</p>
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellMqttV3Client implements ShellMqttClient {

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
            (observable, oldValue, newValue) -> ShellMqttClient.super.onStateChanged(newValue);

    /**
     * 事件监听器
     */
    private final CopyOnWriteArrayList<ShellMqttClientListener> listeners = new CopyOnWriteArrayList<>();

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
    private volatile ShellMqttSessionInfo sessionInfo;

    /**
     * Broker 信息
     */
    private volatile ShellMqttBrokerInfo brokerInfo = new ShellMqttBrokerInfo();

    /**
     * 订阅表（按订阅顺序）
     */
    private final Map<String, ShellMqttSubscription> subscriptions = new LinkedHashMap<>();

    /**
     * 订阅锁
     */
    private final Object subscriptionLock = new Object();

    /**
     * 全局消息历史
     */
    private final Deque<ShellMqttMessage> globalMessages = new ArrayDeque<>();

    /**
     * 主题消息历史
     */
    private final Map<String, Deque<ShellMqttMessage>> topicMessages = new LinkedHashMap<>();

    /**
     * 主题消息计数
     */
    private final Map<String, Long> topicCounts = new HashMap<>();

    /**
     * 主题最近消息
     */
    private final Map<String, ShellMqttMessage> topicLast = new HashMap<>();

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
     * 构造MQTT v3客户端
     *
     * @param shellConnect 连接
     */
    public ShellMqttV3Client(ShellConnect shellConnect) {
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
            String clientId = ShellMqttV3Options.resolveClientId(this.shellConnect);
            MqttAsyncClient newClient = new MqttAsyncClient(uri, clientId, new MemoryPersistence());
            MqttConnectOptions options = this.buildOptions(timeout);
            newClient.setCallback(new ClientCallback());
            this.client = newClient;
            IMqttToken token = newClient.connect(options);
            token.waitForCompletion(Math.max(timeout, 1000));
            // 采集连接握手报文
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_CONNECT, true, 0, null, 0);
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_CONNACK, false, 0, null, 0);
            // 记录会话与 CONNACK 协商信息
            this.sessionInfo = this.buildSessionInfo(clientId, uri, token, options);
            this.setState(ShellConnState.CONNECTED);
            JulLog.info("mqttv3 client connected, endpoint: {}, clientId: {}, protocolVersion: {}, sessionPresent: {}",
                    uri, clientId, options.getMqttVersion() == MqttConnectOptions.MQTT_VERSION_3_1 ? "3.1" : "3.1.1",
                    this.sessionInfo.isSessionPresent());
            ShellClientChecker.push(this);
            this.notifySessionChanged();
            this.notifyConnected(false);
            // 开启 $SYS 监控（只读操作，失败不影响连接）
            ThreadUtil.start(() -> {
                try {
                    this.subscribeSystemMonitor();
                } catch (Exception ex) {
                    JulLog.warn("mqttv3 subscribe $SYS/# error", ex);
                }
            });
        } catch (Exception ex) {
            this.closeInner();
            if (this.state.get() != ShellConnState.FAILED) {
                this.setState(ShellConnState.FAILED);
            }
            String message = this.errorMessage(ex);
            JulLog.warn("mqttv3 client start error: {}", message, ex);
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
                    this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_DISCONNECT, true, 0, null, 0);
                }
            } catch (Exception ex) {
                JulLog.warn("mqttv3 disconnect error", ex);
            }
            try {
                current.close();
            } catch (Exception ex) {
                JulLog.warn("mqttv3 client close error", ex);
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
                    throw new ShellException("Unable to start mqtt proxy tunnel: " + ShellMqttV3Client.message(ex), ex);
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
    private MqttConnectOptions buildOptions(int timeout) throws Exception {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(ShellMqttV3Options.isCleanSession(this.shellConnect));
        options.setKeepAliveInterval(ShellMqttV3Options.getKeepAlive(this.shellConnect));
        options.setConnectionTimeout(Math.max(1, timeout / 1000));
        boolean autoReconnect = ShellMqttV3Options.isAutoReconnect(this.shellConnect);
        options.setAutomaticReconnect(autoReconnect);
        if (autoReconnect) {
            options.setMaxReconnectDelay(30_000);
        }
        String version = ShellMqttV3Options.getProtocolVersion(this.shellConnect);
        if (ShellMqttV3Options.PROTOCOL_VERSION_3_1.equals(version)) {
            options.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1);
        } else {
            options.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1_1);
        }
        String user = this.shellConnect.getUser();
        if (StringUtil.isNotBlank(user)) {
            options.setUserName(user.trim());
            String password = this.shellConnect.getPassword();
            options.setPassword(StringUtil.isBlank(password) ? new char[0] : password.toCharArray());
        }
        if (this.shellConnect.isSSLMode()) {
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{new TrustAllX509TrustManager()}, new SecureRandom());
            options.setSocketFactory(sslContext.getSocketFactory());
            options.setHttpsHostnameVerificationEnabled(false);
            options.setSSLHostnameVerifier((hostname, session) -> true);
        }
        // 遗嘱消息
        if (ShellMqttV3Options.isWillEnabled(this.shellConnect)) {
            String willTopic = ShellMqttV3Options.getWillTopic(this.shellConnect);
            if (!ShellMqttUtil.isValidTopicName(willTopic)) {
                throw new ShellException("Invalid MQTT will topic: " + willTopic);
            }
            String willPayload = ShellMqttV3Options.getWillPayload(this.shellConnect);
            byte[] payload = willPayload == null ? new byte[0] : willPayload.getBytes(StandardCharsets.UTF_8);
            options.setWill(willTopic, payload, ShellMqttV3Options.getWillQos(this.shellConnect),
                    ShellMqttV3Options.isWillRetain(this.shellConnect));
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
    private ShellMqttSessionInfo buildSessionInfo(String clientId, String uri, IMqttToken token,
                                                    MqttConnectOptions options) {
        ShellMqttSessionInfo info = new ShellMqttSessionInfo();
        info.setRequestedClientId(clientId);
        info.setClientId(clientId);
        info.setServerUri(uri);
        info.setProtocolVersion(options.getMqttVersion() == MqttConnectOptions.MQTT_VERSION_3_1 ? "3.1" : "3.1.1");
        info.setSessionPresent(token.getSessionPresent());
        info.setCleanStart(options.isCleanSession());
        info.setSessionExpiryInterval(0);
        info.setKeepAlive(options.getKeepAliveInterval());
        info.setAutoReconnect(options.isAutomaticReconnect());
        info.setConnectedAt(System.currentTimeMillis());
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
                String reason = ShellMqttV3Util.reasonCodeText(reasonCode);
                String msg = mqttEx.getMessage();
                return StringUtil.isBlank(msg) ? reason : reason + " (" + msg + ")";
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return ShellMqttV3Client.message(ex);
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

    @Override
    public void addListener(ShellMqttClientListener listener) {
        if (listener != null) {
            this.listeners.addIfAbsent(listener);
        }
    }

    @Override
    public void removeListener(ShellMqttClientListener listener) {
        if (listener != null) {
            this.listeners.remove(listener);
        }
    }

    /**
     * 通知消息
     *
     * @param message 消息
     */
    private void notifyMessage(ShellMqttMessage message) {
        for (ShellMqttClientListener listener : this.listeners) {
            try {
                listener.onMessage(message);
            } catch (Exception ex) {
                JulLog.warn("mqttv3 listener onMessage error", ex);
            }
        }
    }

    /**
     * 通知订阅变化
     */
    private void notifySubscriptionsChanged() {
        for (ShellMqttClientListener listener : this.listeners) {
            try {
                listener.onSubscriptionsChanged();
            } catch (Exception ex) {
                JulLog.warn("mqttv3 listener onSubscriptionsChanged error", ex);
            }
        }
    }

    /**
     * 通知会话变化
     */
    private void notifySessionChanged() {
        ShellMqttSessionInfo info = this.sessionInfo;
        if (info == null) {
            return;
        }
        for (ShellMqttClientListener listener : this.listeners) {
            try {
                listener.onSessionChanged(info);
            } catch (Exception ex) {
                JulLog.warn("mqttv3 listener onSessionChanged error", ex);
            }
        }
    }

    /**
     * 通知 Broker 信息变化
     */
    private void notifyBrokerInfoChanged() {
        ShellMqttBrokerInfo info = this.brokerInfo;
        for (ShellMqttClientListener listener : this.listeners) {
            try {
                listener.onBrokerInfoChanged(info);
            } catch (Exception ex) {
                JulLog.warn("mqttv3 listener onBrokerInfoChanged error", ex);
            }
        }
    }

    /**
     * 通知连接恢复
     *
     * @param reconnect 是否重连
     */
    private void notifyConnected(boolean reconnect) {
        for (ShellMqttClientListener listener : this.listeners) {
            try {
                listener.onConnected(reconnect);
            } catch (Exception ex) {
                JulLog.warn("mqttv3 listener onConnected error", ex);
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
        for (ShellMqttClientListener listener : this.listeners) {
            try {
                listener.onDisconnected(reasonCode, reason);
            } catch (Exception ex) {
                JulLog.warn("mqttv3 listener onDisconnected error", ex);
            }
        }
    }

    // ======================== 订阅管理 ========================

    @Override
    public ShellMqttSubscription subscribe(ShellMqttSubscription subscription) {
        if (subscription == null) {
            throw new ShellException("Subscription is empty");
        }
        ShellMqttUtil.validateTopicFilter(subscription.getTopicFilter());
        this.validateSubscriptionOptions(subscription);
        this.doSubscribe(subscription, true);
        return subscription;
    }

    /**
     * 校验订阅选项
     *
     * @param subscription 订阅
     */
    private void validateSubscriptionOptions(ShellMqttSubscription subscription) {
        int qos = subscription.getQos();
        if (qos < 0 || qos > 2) {
            throw new ShellException("Invalid MQTT QoS: " + qos);
        }
    }

    /**
     * 执行订阅
     *
     * @param subscription 订阅
     * @param updateState  是否更新状态并通知
     */
    private void doSubscribe(ShellMqttSubscription subscription, boolean updateState) {
        MqttAsyncClient current = this.requireClient();
        try {
            IMqttToken token = current.subscribe(subscription.getTopicFilter(), subscription.getQos());
            token.waitForCompletion(this.executeTimeout());
            int packetId = token.getMessageId();
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_SUBSCRIBE, true,
                    packetId, subscription.getTopicFilter(), subscription.getQos());
            int[] grantedQos = token.getGrantedQos();
            int subackQos = subscription.getQos();
            if (grantedQos != null && grantedQos.length > 0) {
                subackQos = grantedQos[0];
            }
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_SUBACK, false,
                    packetId, subscription.getTopicFilter(), subackQos);
            if (subackQos >= 0x80) {
                throw new ShellException("Subscribe failed: " + ShellMqttV3Util.reasonCodeText(subackQos));
            }
            subscription.setGrantedQos(subackQos);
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

    @Override
    public void unsubscribe(String topicFilter) {
        if (StringUtil.isBlank(topicFilter)) {
            return;
        }
        MqttAsyncClient current = this.requireClient();
        try {
            IMqttToken token = current.unsubscribe(topicFilter);
            token.waitForCompletion(this.executeTimeout());
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_UNSUBSCRIBE, true, token.getMessageId(), topicFilter, 0);
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_UNSUBACK, false, token.getMessageId(), topicFilter, 0);
            synchronized (this.subscriptionLock) {
                this.subscriptions.remove(topicFilter);
            }
            if (ShellMqttUtil.SYS_FILTER.equals(topicFilter)) {
                this.systemSubscribed = false;
            }
            this.notifySubscriptionsChanged();
        } catch (MqttException ex) {
            throw new ShellException(this.errorMessage(ex), ex);
        }
    }

    @Override
    public ShellMqttSubscription resubscribe(ShellMqttSubscription subscription) {
        if (subscription == null) {
            throw new ShellException("Subscription is empty");
        }
        ShellMqttUtil.validateTopicFilter(subscription.getTopicFilter());
        this.validateSubscriptionOptions(subscription);
        this.doSubscribe(subscription, true);
        return subscription;
    }

    @Override
    public List<ShellMqttSubscription> getSubscriptions() {
        synchronized (this.subscriptionLock) {
            return new ArrayList<>(this.subscriptions.values());
        }
    }

    @Override
    public ShellMqttSubscription getSubscription(String topicFilter) {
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
            IMqttToken token = current.subscribe(SYS_FILTER, 0);
            token.waitForCompletion(Math.min(this.executeTimeout(), 5000));
            this.systemSubscribed = true;
        } catch (Exception ex) {
            JulLog.warn("mqttv3 subscribe $SYS/# error", ex);
        }
    }

    /**
     * 重连后恢复订阅
     */
    private void restoreSubscriptions() {
        List<ShellMqttSubscription> snapshot;
        synchronized (this.subscriptionLock) {
            snapshot = new ArrayList<>(this.subscriptions.values());
        }
        for (ShellMqttSubscription subscription : snapshot) {
            if (!subscription.isActive()) {
                continue;
            }
            try {
                this.doSubscribe(subscription, false);
            } catch (Exception ex) {
                subscription.setActive(false);
                JulLog.warn("mqttv3 restore subscription error, filter: {}", subscription.getTopicFilter(), ex);
            }
        }
        this.subscribeSystemMonitor();
        this.notifySubscriptionsChanged();
    }

    // ======================== 发布 ========================

    @Override
    public ShellMqttMessage publish(ShellMqttPublishRequest request) {
        if (request == null) {
            throw new ShellException("Publish request is empty");
        }
        this.checkWritable();
        ShellMqttUtil.validateTopicName(request.getTopic());
        if (request.getQos() < 0 || request.getQos() > 2) {
            throw new ShellException("Invalid MQTT QoS: " + request.getQos());
        }
        MqttAsyncClient current = this.requireClient();
        byte[] payload = request.getPayload() == null ? new byte[0] : request.getPayload();
        MqttMessage message = new MqttMessage(payload);
        message.setQos(request.getQos());
        message.setRetained(request.isRetained());
        try {
            IMqttToken token = current.publish(request.getTopic(), message);
            token.waitForCompletion(this.executeTimeout());
            ShellMqttMessage outbound = new ShellMqttMessage();
            outbound.setId(this.messageSeq.incrementAndGet());
            outbound.setPacketType(ShellMqttMessage.PACKET_TYPE_PUBLISH);
            outbound.setTopic(request.getTopic());
            outbound.setPayload(payload);
            outbound.setQos(request.getQos());
            outbound.setRetained(request.isRetained());
            outbound.setOutbound(true);
            outbound.setTimestamp(System.currentTimeMillis());
            outbound.setPacketId(token.getMessageId());
            outbound.setPayloadFormat(ShellMqttMessage.PAYLOAD_FORMAT_UNSPECIFIED);
            this.publishedCount.incrementAndGet();
            this.recordMessage(outbound);
            this.notifyMessage(outbound);
            this.recordPublishAckPackets(outbound.getPacketId(), request.getQos(), true);
            return outbound;
        } catch (MqttException ex) {
            throw new ShellException(this.errorMessage(ex), ex);
        }
    }

    @Override
    public void clearRetained(String topic) {
        this.checkWritable();
        ShellMqttPublishRequest request = new ShellMqttPublishRequest();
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
    private void recordMessage(ShellMqttMessage message) {
        String topic = message.getTopic();
        synchronized (this.historyLock) {
            this.globalMessages.addLast(message);
            while (this.globalMessages.size() > MAX_GLOBAL_MESSAGES) {
                this.globalMessages.removeFirst();
            }
            Deque<ShellMqttMessage> deque = this.topicMessages.get(topic);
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
    private ShellMqttMessage recordControlPacket(String packetType, boolean outbound, int packetId, String topic, int qos) {
        ShellMqttMessage message = new ShellMqttMessage();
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
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_PUBACK, !outbound, packetId, null, 0);
        } else if (qos == 2) {
            // QoS 2：PUBREC -> PUBREL -> PUBCOMP，发送方与接收方方向相反
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_PUBREC, !outbound, packetId, null, 0);
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_PUBREL, outbound, packetId, null, 0);
            this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_PUBCOMP, !outbound, packetId, null, 0);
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
        if (ShellMqttUtil.isSystemTopic(topic)) {
            String value = new String(payload, StandardCharsets.UTF_8);
            ShellMqttUtil.applySystemTopic(this.brokerInfo, topic, value);
            this.notifyBrokerInfoChanged();
            return;
        }
        ShellMqttMessage msg = new ShellMqttMessage();
        msg.setId(this.messageSeq.incrementAndGet());
        msg.setPacketType(ShellMqttMessage.PACKET_TYPE_PUBLISH);
        msg.setTopic(topic);
        msg.setPayload(payload);
        msg.setQos(message.getQos());
        msg.setRetained(message.isRetained());
        msg.setDuplicate(message.isDuplicate());
        msg.setPacketId(message.getId());
        msg.setTimestamp(System.currentTimeMillis());
        msg.setOutbound(false);
        msg.setPayloadFormat(ShellMqttMessage.PAYLOAD_FORMAT_UNSPECIFIED);
        this.receivedCount.incrementAndGet();
        this.recordMessage(msg);
        // 更新订阅统计
        boolean changed = false;
        synchronized (this.subscriptionLock) {
            for (ShellMqttSubscription subscription : this.subscriptions.values()) {
                if (subscription.isActive() && ShellMqttUtil.topicMatches(subscription.getTopicFilter(), topic)) {
                    subscription.setMessageCount(subscription.getMessageCount() + 1);
                    subscription.setLastMessageAt(msg.getTimestamp());
                    subscription.setLastTopic(topic);
                    subscription.setLastPayloadPreview(ShellMqttUtil.payloadPreview(payload, 80));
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

    @Override
    public List<ShellMqttMessage> getMessages() {
        synchronized (this.historyLock) {
            return new ArrayList<>(this.globalMessages);
        }
    }

    @Override
    public List<ShellMqttMessage> getTopicMessages(String topic) {
        if (topic == null) {
            return new ArrayList<>();
        }
        synchronized (this.historyLock) {
            Deque<ShellMqttMessage> deque = this.topicMessages.get(topic);
            return deque == null ? new ArrayList<>() : new ArrayList<>(deque);
        }
    }

    @Override
    public List<ShellMqttTopicInfo> getTopicInfos() {
        List<ShellMqttTopicInfo> infos = new ArrayList<>();
        synchronized (this.historyLock) {
            for (Map.Entry<String, Long> entry : this.topicCounts.entrySet()) {
                String topic = entry.getKey();
                ShellMqttTopicInfo info = new ShellMqttTopicInfo();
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

    @Override
    public ShellMqttTopicInfo getTopicInfo(String topic) {
        if (StringUtil.isBlank(topic)) {
            return null;
        }
        synchronized (this.historyLock) {
            if (!this.topicCounts.containsKey(topic) && !this.topicLast.containsKey(topic) && !this.retainedTopics.contains(topic)) {
                return null;
            }
            ShellMqttTopicInfo info = new ShellMqttTopicInfo();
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

    @Override
    public List<ShellMqttTopicInfo> getTopicList() {
        Map<String, ShellMqttTopicInfo> infos = new LinkedHashMap<>();
        for (ShellMqttTopicInfo info : this.getTopicInfos()) {
            if (info != null && StringUtil.isNotEmpty(info.getTopic())) {
                infos.put(info.getTopic(), info);
            }
        }
        for (ShellMqttSubscription subscription : this.getSubscriptions()) {
            if (subscription == null || !subscription.isActive()) {
                continue;
            }
            String filter = subscription.getTopicFilter();
            if (!ShellMqttUtil.isConcreteTopicFilter(filter)) {
                continue;
            }
            ShellMqttTopicInfo info = infos.get(filter);
            if (info == null) {
                info = new ShellMqttTopicInfo();
                info.setTopic(filter);
                infos.put(filter, info);
            }
            info.setSubscribed(true);
        }
        List<ShellMqttTopicInfo> list = new ArrayList<>(infos.values());
        list.sort((a, b) -> CharSequence.compare(a.getTopic() == null ? "" : a.getTopic(),
                b.getTopic() == null ? "" : b.getTopic()));
        return list;
    }

    @Override
    public void refreshBrokerInfo() {
        if (!this.isConnected()) {
            return;
        }
        this.systemSubscribed = false;
        this.subscribeSystemMonitor();
        this.notifyBrokerInfoChanged();
    }

    @Override
    public long getTopicMessageCount(String topic) {
        synchronized (this.historyLock) {
            Long count = this.topicCounts.get(topic);
            return count == null ? 0 : count;
        }
    }

    @Override
    public boolean isRetained(String topic) {
        synchronized (this.historyLock) {
            return this.retainedTopics.contains(topic);
        }
    }

    @Override
    public void clearMessages() {
        synchronized (this.historyLock) {
            this.globalMessages.clear();
            this.topicMessages.clear();
            this.topicCounts.clear();
            this.topicLast.clear();
            this.topicLastTime.clear();
            this.retainedTopics.clear();
        }
        for (ShellMqttClientListener listener : this.listeners) {
            try {
                listener.onMessagesCleared();
            } catch (Exception ex) {
                JulLog.warn("mqttv3 listener onMessagesCleared error", ex);
            }
        }
    }

    @Override
    public long getReceivedCount() {
        return this.receivedCount.get();
    }

    @Override
    public long getPublishedCount() {
        return this.publishedCount.get();
    }

    @Override
    public ShellMqttSessionInfo getSessionInfo() {
        return this.sessionInfo;
    }

    @Override
    public ShellMqttBrokerInfo getBrokerInfo() {
        return this.brokerInfo;
    }

    @Override
    public String getEndpoint() {
        return this.endpoint;
    }

    @Override
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    /**
     * 客户端回调
     */
    private class ClientCallback implements MqttCallbackExtended {

        @Override
        public void connectionLost(Throwable cause) {
            if (ShellMqttV3Client.this.closing) {
                return;
            }
            String reason = ShellMqttV3Client.this.errorMessage(cause);
            JulLog.warn("mqttv3 client disconnected, reason: {}", reason);
            if (ShellMqttV3Client.this.getState() == ShellConnState.CONNECTED) {
                ShellMqttV3Client.this.setState(ShellConnState.INTERRUPTED);
            }
            ShellMqttV3Client.this.notifyDisconnected(-1, reason);
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            try {
                ShellMqttV3Client.this.handleIncomingMessage(topic, message);
            } catch (Exception ex) {
                JulLog.warn("mqttv3 handle message error, topic: {}", topic, ex);
            }
        }

        @Override
        public void deliveryComplete(IMqttDeliveryToken token) {
            // 发布完成无需额外处理
        }

        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            if (!reconnect) {
                return;
            }
            ShellMqttV3Client.this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_CONNECT, true, 0, null, 0);
            ShellMqttV3Client.this.recordControlPacket(ShellMqttMessage.PACKET_TYPE_CONNACK, false, 0, null, 0);
            JulLog.info("mqttv3 client reconnected, serverURI: {}", serverURI);
            ThreadUtil.start(() -> {
                try {
                    if (!ShellMqttV3Client.this.isConnected() && ShellMqttV3Client.this.closing) {
                        return;
                    }
                    ShellMqttSessionInfo info = ShellMqttV3Client.this.sessionInfo;
                    if (info != null) {
                        info.setConnectedAt(System.currentTimeMillis());
                        info.setReconnectCount(info.getReconnectCount() + 1);
                    }
                    ShellMqttV3Client.this.setState(ShellConnState.CONNECTED);
                    ShellMqttV3Client.this.restoreSubscriptions();
                    ShellMqttV3Client.this.notifySessionChanged();
                    ShellMqttV3Client.this.notifyConnected(true);
                } catch (Exception ex) {
                    JulLog.warn("mqttv3 reconnect restore error", ex);
                }
            });
        }
    }

    @Override
    public ShellMqttMessage getLastMessage(String topic) {
        if (topic == null) {
            return null;
        }
        synchronized (this.historyLock) {
            return this.topicLast.get(topic);
        }
    }

    @Override
    public Collection<String> getTopics() {
        synchronized (this.historyLock) {
            return new ArrayList<>(this.topicCounts.keySet());
        }
    }

    @Override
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
    public static String userPropertiesText(ShellMqttMessage message) {
        if (message == null || message.getUserProperties() == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (ShellMqttUserProperty property : message.getUserProperties()) {
            if (builder.length() > 0) {
                builder.append("\n");
            }
            builder.append(property.toString());
        }
        return builder.toString();
    }
}