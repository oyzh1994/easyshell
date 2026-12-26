package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.security.TrustAllX509TrustManager;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Alarm;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Header;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3HistoryData;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3HistoryResult;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Member;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Metrics;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Permission;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Role;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3User;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.Client;
import io.etcd.jetcd.ClientBuilder;
import io.etcd.jetcd.KeyValue;
import io.etcd.jetcd.Watch;
import io.etcd.jetcd.Response;
import io.etcd.jetcd.auth.AuthRoleGetResponse;
import io.etcd.jetcd.auth.AuthRoleListResponse;
import io.etcd.jetcd.auth.AuthUserGetResponse;
import io.etcd.jetcd.auth.AuthUserListResponse;
import io.etcd.jetcd.auth.Permission;
import io.etcd.jetcd.cluster.Member;
import io.etcd.jetcd.cluster.MemberListResponse;
import io.etcd.jetcd.common.exception.CompactedException;
import io.etcd.jetcd.common.exception.EtcdException;
import io.etcd.jetcd.kv.DeleteResponse;
import io.etcd.jetcd.kv.GetResponse;
import io.etcd.jetcd.kv.PutResponse;
import io.etcd.jetcd.lease.LeaseGrantResponse;
import io.etcd.jetcd.lease.LeaseKeepAliveResponse;
import io.etcd.jetcd.lease.LeaseTimeToLiveResponse;
import io.etcd.jetcd.maintenance.AlarmMember;
import io.etcd.jetcd.maintenance.AlarmResponse;
import io.etcd.jetcd.maintenance.StatusResponse;
import io.etcd.jetcd.options.DeleteOption;
import io.etcd.jetcd.options.GetOption;
import io.etcd.jetcd.options.LeaseOption;
import io.etcd.jetcd.options.PutOption;
import io.etcd.jetcd.options.WatchOption;
import io.etcd.jetcd.watch.WatchEvent;
import io.etcd.jetcd.watch.WatchResponse;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * etcdv3客户端（jetcd gRPC）
 *
 * <p>etcdv3 协议属于外置驱动协议：jetcd 及其中间件不随发行包提供，连接前由
 * {@code ShellProtocolDriverGuard} 校验驱动安装与版本，运行时类库由驱动包提供。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3Client implements ShellBaseClient {

    /**
     * 分页单页大小
     */
    private final static int PAGE_SIZE = 1000;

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
     * jetcd客户端
     */
    private volatile Client client;

    /**
     * 端点地址（实际连接地址，可能是跳板机/代理隧道的本地回环地址）
     */
    private volatile String endpoint;

    /**
     * 跳板转发器
     */
    private volatile SSHJumpForwarder jumpForwarder;

    /**
     * 代理隧道（jetcd 无代理配置入口，先经本地隧道把流量交给代理）
     */
    private volatile ShellDBProxyTunnel proxyTunnel;

    /**
     * 服务端版本（连接探测时读取）
     */
    private volatile String serverVersion;

    /**
     * 构造etcdv3客户端
     *
     * @param shellConnect 连接
     */
    public ShellEtcdV3Client(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public void start(int timeout) {
        if (this.isConnected()) {
            return;
        }
        this.setState(ShellConnState.CONNECTING);
        try {
            this.endpoint = this.initEndpoint(timeout);
            Client newClient = this.buildClient(timeout);
            this.client = newClient;
            // 探测连通性并读取服务端版本（Maintenance.Status 不要求认证，先确认端点确实提供 etcdv3 服务）
            StatusResponse status = this.await(newClient.getMaintenanceClient().statusMember(this.endpoint),
                    "connect", timeout);
            this.serverVersion = status.getVersion();
            // 配置了用户时校验凭据：jetcd 在首次调用时自动认证
            String user = this.shellConnect.getUser();
            if (StringUtil.isNotBlank(user)) {
                this.verifyCredentials(newClient, timeout);
            }
            JulLog.info("etcdv3 client connected, endpoint: {}, version: {}", this.endpoint, this.serverVersion);
            this.setState(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Exception ex) {
            this.closeInner();
            if (this.state.get() != ShellConnState.FAILED) {
                this.setState(ShellConnState.FAILED);
            }
            JulLog.warn("etcdv3 client start error", ex);
            if (ex instanceof ShellException se) {
                throw se;
            }
            String message = ex.getMessage();
            if (StringUtil.isBlank(message)) {
                message = ex.getClass().getSimpleName();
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
        return this.getState() == ShellConnState.CONNECTED;
    }

    @Override
    public void close() {
        this.closeInner();
        this.setState(ShellConnState.CLOSED);
    }

    /**
     * 关闭内部资源
     */
    private void closeInner() {
        ShellClientChecker.remove(this);
        Client current = this.client;
        this.client = null;
        if (current != null) {
            try {
                current.close();
            } catch (Exception ex) {
                JulLog.warn("etcdv3 client close error", ex);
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
        this.serverVersion = null;
    }

    /**
     * 初始化端点地址
     *
     * @param timeout 连接超时（毫秒）
     * @return 端点地址
     */
    private String initEndpoint(int timeout) {
        String host = this.shellConnect.hostIp();
        int port = this.shellConnect.hostPort();
        // 初始化跳板转发（复用 ZK 的做法）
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
        // 初始化代理隧道（jetcd 不支持代理配置，用本地隧道转接）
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
                    throw new ShellException("Unable to start etcdv3 proxy tunnel: " + ShellEtcdV3Client.message(ex), ex);
                }
                host = "127.0.0.1";
            }
        } else if (this.proxyTunnel != null) {
            IOUtil.close(this.proxyTunnel);
            this.proxyTunnel = null;
        }
        // 兼容IPv6地址
        if (host != null && host.contains(":") && !host.startsWith("[")) {
            host = "[" + host + "]";
        }
        String scheme = this.shellConnect.isSSLMode() ? "https" : "http";
        return scheme + "://" + host + ":" + port;
    }

    /**
     * 构建jetcd客户端
     *
     * @param timeout 连接超时（毫秒）
     * @return jetcd客户端
     * @throws Exception 异常
     */
    private Client buildClient(int timeout) throws Exception {
        ClientBuilder builder = Client.builder()
                .endpoints(this.endpoint)
                .connectTimeout(Duration.ofMillis(Math.max(timeout, 1000)));
        String user = this.shellConnect.getUser();
        String password = this.shellConnect.getPassword();
        if (StringUtil.isNotBlank(user)) {
            builder.user(ByteSequence.from(user, StandardCharsets.UTF_8));
            builder.password(ByteSequence.from(StringUtil.blankToDefault(password, ""), StandardCharsets.UTF_8));
        }
        if (this.shellConnect.isSSLMode()) {
            // 与其它协议保持一致：信任全部证书（不做主机名校验）
            builder.sslContext(ssl -> ssl.trustManager(InsecureTrustManagerFactory.INSTANCE));
        }
        return builder.build();
    }

    /**
     * 校验凭据
     *
     * @param newClient jetcd客户端
     * @param timeout   超时（毫秒）
     */
    private void verifyCredentials(Client newClient, int timeout) {
        try {
            // 开启认证时该接口需要管理员权限，但无论返回用户列表还是权限不足，都说明凭据已被服务端接受
            this.await(newClient.getAuthClient().userList(), "authenticate", timeout);
        } catch (ShellException ex) {
            if (this.isPermissionDenied(ex)) {
                return;
            }
            throw ex;
        }
    }

    /**
     * 是否为权限不足错误
     *
     * @param throwable 异常
     * @return 结果
     */
    private boolean isPermissionDenied(Throwable throwable) {
        return this.chainMessage(throwable).contains("permission denied");
    }

    /**
     * 是否与认证状态相关（认证失败/未认证/无权限）
     *
     * @param throwable 异常
     * @return 结果
     */
    private boolean isAuthRelated(Throwable throwable) {
        String message = this.chainMessage(throwable);
        return message.contains("authentication failed")
                || message.contains("user name is empty")
                || message.contains("invalid auth token")
                || message.contains("permission denied")
                || message.contains("unauthenticated")
                || message.contains("auth: ")
                || message.contains("authentication is not enabled");
    }

    /**
     * 拼接异常链消息（小写）
     *
     * @param throwable 异常
     * @return 消息文本
     */
    private String chainMessage(Throwable throwable) {
        StringBuilder builder = new StringBuilder();
        Throwable current = throwable;
        while (current != null) {
            if (StringUtil.isNotBlank(current.getMessage())) {
                builder.append(current.getMessage()).append(' ');
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return builder.toString().toLowerCase(Locale.ROOT);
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
     * @return jetcd客户端
     */
    private Client requireClient() {
        Client current = this.client;
        if (current == null) {
            throw new ShellException("etcdv3 client is not connected");
        }
        return current;
    }

    /**
     * 等待请求结果（使用执行超时）
     *
     * @param future 请求future
     * @param action 动作描述
     * @param <T>    响应类型
     * @return 响应
     */
    private <T> T await(CompletableFuture<T> future, String action) {
        return this.await(future, action, this.executeTimeout());
    }

    /**
     * 等待请求结果
     *
     * @param future    请求future
     * @param action    动作描述
     * @param timeoutMs 超时时间（毫秒）
     * @param <T>       响应类型
     * @return 响应
     */
    private <T> T await(CompletableFuture<T> future, String action, long timeoutMs) {
        if (future == null) {
            throw new ShellException("etcdv3 client is not connected");
        }
        try {
            return future.get(Math.max(timeoutMs, 1), TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new ShellException("etcdv3 request timed out: " + action, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ShellException("etcdv3 request interrupted", ex);
        } catch (CancellationException ex) {
            throw new ShellException("etcdv3 request cancelled: " + action, ex);
        } catch (ExecutionException ex) {
            throw this.requestException(action, ex.getCause());
        }
    }

    /**
     * 转换请求异常
     *
     * @param action 动作描述
     * @param cause  原因
     * @return 客户端异常
     */
    private ShellException requestException(String action, Throwable cause) {
        String message = null;
        Throwable current = cause;
        while (current != null) {
            if (current instanceof EtcdException && StringUtil.isNotBlank(current.getMessage())) {
                message = current.getMessage();
                break;
            }
            Throwable next = current.getCause();
            current = next == current ? null : next;
        }
        if (StringUtil.isBlank(message)) {
            Throwable root = cause;
            while (root != null && root.getCause() != null && root.getCause() != root) {
                root = root.getCause();
            }
            message = root == null ? null : root.getMessage();
        }
        if (StringUtil.isBlank(message)) {
            message = "etcdv3 request failed: " + action;
            return new ShellException(message, cause);
        }
        String lower = message.toLowerCase(Locale.ROOT);
        if (lower.contains("connection refused") || lower.contains("unavailable") || lower.contains("unable to resolve")) {
            return new ShellException("Unable to connect to etcdv3 endpoint: " + this.endpoint + " (" + message + ")", cause);
        }
        return new ShellException(message, cause);
    }

    /**
     * 获取版本信息
     *
     * <p>gRPC 的端点状态只提供服务端版本（etcdserver），集群版本（etcdcluster）仅有 HTTP 的
     * <code>/version</code> 提供；优先走 <code>/version</code> 取完整版本，失败时回退 gRPC 状态。</p>
     *
     * @return 版本信息
     */
    public ShellEtcdV3Version version() {
        ShellEtcdV3Version version = this.httpVersion();
        if (version != null) {
            return version;
        }
        Client current = this.requireClient();
        StatusResponse status = this.await(current.getMaintenanceClient().statusMember(this.endpoint), "version");
        return ShellEtcdV3Version.from(status);
    }

    /**
     * 读取服务端/version（读取失败返回null）
     *
     * @return 版本信息
     */
    private ShellEtcdV3Version httpVersion() {
        String body = this.httpGet("/version", this.executeTimeout());
        if (body == null) {
            return null;
        }
        try {
            return ShellEtcdV3Version.parse(JSON.parseObject(body));
        } catch (Exception ex) {
            JulLog.debug("etcdv3 http version parse failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 读取运行时监控指标（读取失败返回null）
     *
     * @return 监控指标
     */
    public ShellEtcdV3Metrics metrics() {
        if (!this.isConnected()) {
            return null;
        }
        String body = this.httpGet("/metrics", Math.min(this.executeTimeout(), 2000));
        if (StringUtil.isBlank(body)) {
            return null;
        }
        try {
            ShellEtcdV3Metrics metrics = ShellEtcdV3Metrics.from(body);
            return metrics.isAvailable() ? metrics : null;
        } catch (Exception ex) {
            JulLog.debug("etcdv3 metrics parse failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 读取服务端HTTP文本（失败返回null）
     *
     * @param path    路径
     * @param timeout 超时（毫秒）
     * @return 响应文本
     */
    private String httpGet(String path, long timeout) {
        HttpResponse<String> response = this.httpRequest("GET", path, null, timeout);
        if (response == null) {
            return null;
        }
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return response.body();
        }
        return null;
    }

    /**
     * 发送etcdv3 HTTP网关请求（失败返回null）
     *
     * @param method  请求方法（GET/POST）
     * @param path    路径
     * @param body    请求体（GET时为null）
     * @param timeout 超时（毫秒）
     * @return 响应，请求失败返回null
     */
    private HttpResponse<String> httpRequest(String method, String path, String body, long timeout) {
        String endpoint = this.endpoint;
        if (endpoint == null) {
            return null;
        }
        try {
            HttpClient.Builder builder = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .connectTimeout(Duration.ofMillis(timeout))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .proxy(ProxySelector.of(null));
            if (this.shellConnect.isSSLMode()) {
                SSLContext context = SSLContext.getInstance("TLS");
                context.init(null, new TrustManager[]{TrustAllX509TrustManager.INSTANCE}, new SecureRandom());
                SSLParameters parameters = new SSLParameters();
                parameters.setEndpointIdentificationAlgorithm("");
                builder.sslContext(context);
                builder.sslParameters(parameters);
            }
            try (HttpClient httpClient = builder.build()) {
                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(URI.create(endpoint + path))
                        .timeout(Duration.ofMillis(timeout));
                if ("POST".equals(method)) {
                    requestBuilder.header("Content-Type", "application/json");
                    requestBuilder.POST(HttpRequest.BodyPublishers.ofString(body == null ? "{}" : body, StandardCharsets.UTF_8));
                } else {
                    requestBuilder.GET();
                }
                return httpClient.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            JulLog.debug("etcdv3 http request interrupted: {}", path);
        } catch (Exception ex) {
            JulLog.debug("etcdv3 http request failed: {} ({})", path, ex.getMessage());
        }
        return null;
    }

    /**
     * 获取端点状态
     *
     * @return 端点状态
     */
    public ShellEtcdV3Status status() {
        Client current = this.requireClient();
        StatusResponse status = this.await(current.getMaintenanceClient().statusMember(this.endpoint), "status");
        return ShellEtcdV3Status.from(status);
    }

    /**
     * 获取集群成员
     *
     * @return 集群成员
     */
    public List<ShellEtcdV3Member> members() {
        Client current = this.requireClient();
        MemberListResponse response = this.await(current.getClusterClient().listMember(), "members");
        List<ShellEtcdV3Member> members = new ArrayList<>();
        for (Member member : response.getMembers()) {
            ShellEtcdV3Member item = ShellEtcdV3Member.from(member);
            if (item != null) {
                members.add(item);
            }
        }
        return members;
    }

    /**
     * 获取告警
     *
     * @return 告警列表
     */
    public List<ShellEtcdV3Alarm> alarms() {
        Client current = this.requireClient();
        AlarmResponse response = this.await(current.getMaintenanceClient().listAlarms(), "alarms");
        List<ShellEtcdV3Alarm> alarms = new ArrayList<>();
        for (AlarmMember member : response.getAlarms()) {
            ShellEtcdV3Alarm alarm = ShellEtcdV3Alarm.from(member);
            if (alarm != null) {
                alarms.add(alarm);
            }
        }
        return alarms;
    }

    /**
     * 认证是否启用
     *
     * <p>优先通过HTTP网关的 <code>/v3/auth/status</code> 判断：认证未启用时匿名请求直接返回（无 enabled 字段）；
     * 认证启用后该接口需要认证，匿名请求返回 <code>user name is empty</code> 等认证相关错误。
     * HTTP 网关不可用时回退到用户列表接口推断（jetcd 0.8.8 未生成 AuthStatus RPC）。</p>
     *
     * @return 是否启用
     */
    public boolean authEnabled() {
        Client current = this.requireClient();
        Boolean enabled = this.httpAuthEnabled();
        if (enabled != null) {
            return enabled;
        }
        try {
            AuthUserListResponse response = this.await(current.getAuthClient().userList(), "auth status");
            List<String> users = response.getUsers();
            return users != null && !users.isEmpty();
        } catch (ShellException ex) {
            if (this.isAuthRelated(ex)) {
                return true;
            }
            throw ex;
        }
    }

    /**
     * 通过HTTP网关读取认证状态（无法判断时返回null）
     *
     * @return 认证是否启用，无法判断返回null
     */
    private Boolean httpAuthEnabled() {
        HttpResponse<String> response = this.httpRequest("POST", "/v3/auth/status", "{}", Math.min(this.executeTimeout(), 3000));
        if (response == null) {
            return null;
        }
        String body = response.body();
        if (StringUtil.isBlank(body)) {
            return null;
        }
        try {
            JSONObject json = JSON.parseObject(body);
            if (json == null) {
                return null;
            }
            if (json.containsKey("enabled")) {
                return json.getBooleanValue("enabled");
            }
            String error = json.getString("error");
            if (StringUtil.isNotBlank(error)) {
                String message = json.getString("message");
                message = StringUtil.isBlank(message) ? error : message;
                String lower = message.toLowerCase(Locale.ROOT);
                if (lower.contains("authentication is not enabled")) {
                    return Boolean.FALSE;
                }
                if (lower.contains("authentication failed") || lower.contains("user name is empty")
                        || lower.contains("invalid auth token") || lower.contains("unauthenticated")
                        || lower.contains("permission denied") || lower.contains("auth: ")) {
                    return Boolean.TRUE;
                }
                return null;
            }
            // proto3 JSON 省略默认值：返回header但没有 enabled 字段表示认证未开启
            return json.containsKey("header") ? Boolean.FALSE : null;
        } catch (Exception ex) {
            JulLog.debug("etcdv3 auth status parse failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 启用认证
     *
     * <p>etcdv3 要求先创建 root 用户并授予 root 角色，且调用方需具有 root 权限。</p>
     */
    public void authEnable() {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().authEnable(), "auth enable");
    }

    /**
     * 关闭认证
     */
    public void authDisable() {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().authDisable(), "auth disable");
    }

    /**
     * 获取用户名列表
     *
     * @return 用户名列表
     */
    public List<String> userNames() {
        Client current = this.requireClient();
        AuthUserListResponse response = this.await(current.getAuthClient().userList(), "user list");
        List<String> users = response.getUsers();
        return users == null ? new ArrayList<>() : new ArrayList<>(users);
    }

    /**
     * 获取用户（包含已授予的角色）
     *
     * @param name 用户名
     * @return 用户
     */
    public ShellEtcdV3User user(String name) {
        Client current = this.requireClient();
        AuthUserGetResponse response = this.await(current.getAuthClient().userGet(utf8(name)), "user get");
        return ShellEtcdV3User.from(name, response);
    }

    /**
     * 获取全部用户（包含已授予的角色）
     *
     * @return 用户列表
     */
    public List<ShellEtcdV3User> users() {
        List<ShellEtcdV3User> users = new ArrayList<>();
        for (String name : this.userNames()) {
            users.add(this.user(name));
        }
        return users;
    }

    /**
     * 添加用户
     *
     * @param user     用户名
     * @param password 密码
     */
    public void userAdd(String user, String password) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().userAdd(utf8(user), utf8(StringUtil.blankToDefault(password, ""))), "user add");
    }

    /**
     * 删除用户
     *
     * @param user 用户名
     */
    public void userDelete(String user) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().userDelete(utf8(user)), "user delete");
    }

    /**
     * 修改用户密码
     *
     * @param user     用户名
     * @param password 新密码
     */
    public void userChangePassword(String user, String password) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().userChangePassword(utf8(user), utf8(StringUtil.blankToDefault(password, ""))), "user change password");
    }

    /**
     * 授予用户角色
     *
     * @param user 用户名
     * @param role 角色名
     */
    public void userGrantRole(String user, String role) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().userGrantRole(utf8(user), utf8(role)), "user grant role");
    }

    /**
     * 撤销用户角色
     *
     * @param user 用户名
     * @param role 角色名
     */
    public void userRevokeRole(String user, String role) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().userRevokeRole(utf8(user), utf8(role)), "user revoke role");
    }

    /**
     * 获取角色名列表（不含内置root角色）
     *
     * @return 角色名列表
     */
    public List<String> roleNames() {
        Client current = this.requireClient();
        AuthRoleListResponse response = this.await(current.getAuthClient().roleList(), "role list");
        List<String> roles = response.getRoles();
        return roles == null ? new ArrayList<>() : new ArrayList<>(roles);
    }

    /**
     * 获取角色（包含权限），内置root角色返回全部键的读写权限
     *
     * @param name 角色名
     * @return 角色
     */
    public ShellEtcdV3Role role(String name) {
        if (ShellEtcdV3Role.isRoot(name)) {
            return ShellEtcdV3Role.root();
        }
        Client current = this.requireClient();
        AuthRoleGetResponse response = this.await(current.getAuthClient().roleGet(utf8(name)), "role get");
        return ShellEtcdV3Role.from(name, response);
    }

    /**
     * 获取全部角色（包含内置root角色与权限）
     *
     * @return 角色列表
     */
    public List<ShellEtcdV3Role> roles() {
        List<ShellEtcdV3Role> roles = new ArrayList<>();
        roles.add(ShellEtcdV3Role.root());
        for (String name : this.roleNames()) {
            if (ShellEtcdV3Role.isRoot(name)) {
                continue;
            }
            roles.add(this.role(name));
        }
        return roles;
    }

    /**
     * 添加角色
     *
     * @param role 角色名
     */
    public void roleAdd(String role) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().roleAdd(utf8(role)), "role add");
    }

    /**
     * 删除角色
     *
     * @param role 角色名
     */
    public void roleDelete(String role) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().roleDelete(utf8(role)), "role delete");
    }

    /**
     * 授予角色权限
     *
     * @param role     角色名
     * @param key      键
     * @param prefix   是否前缀匹配（true为前缀下全部键，false为单个键）
     * @param permType 权限类型（READ / WRITE / READWRITE）
     */
    public void roleGrantPermission(String role, String key, boolean prefix, String permType) {
        byte[] keyBytes = ShellEtcdV3Util.bytes(key);
        byte[] rangeEnd = prefix ? ShellEtcdV3Util.prefixEnd(keyBytes) : new byte[0];
        this.roleGrantPermission(role, keyBytes, rangeEnd, permType);
    }

    /**
     * 授予角色权限
     *
     * @param role     角色名
     * @param key      键（原始字节）
     * @param rangeEnd 键范围结束值（原始字节，空表示单个键）
     * @param permType 权限类型（READ / WRITE / READWRITE）
     */
    public void roleGrantPermission(String role, byte[] key, byte[] rangeEnd, String permType) {
        this.checkWritable();
        String type = ShellEtcdV3Permission.normalizeType(permType);
        if (type == null) {
            throw new ShellException("Invalid permission type: " + permType);
        }
        Permission.Type permissionType = switch (type) {
            case ShellEtcdV3Permission.READ -> Permission.Type.READ;
            case ShellEtcdV3Permission.WRITE -> Permission.Type.WRITE;
            default -> Permission.Type.READWRITE;
        };
        Client current = this.requireClient();
        this.await(current.getAuthClient().roleGrantPermission(utf8(role),
                ByteSequence.from(key == null ? new byte[0] : key),
                ByteSequence.from(rangeEnd == null ? new byte[0] : rangeEnd), permissionType), "role grant permission");
    }

    /**
     * 撤销角色权限
     *
     * @param role     角色名
     * @param key      键（原始字节）
     * @param rangeEnd 键范围结束值（原始字节，空表示单个键）
     */
    public void roleRevokePermission(String role, byte[] key, byte[] rangeEnd) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getAuthClient().roleRevokePermission(utf8(role),
                ByteSequence.from(key == null ? new byte[0] : key),
                ByteSequence.from(rangeEnd == null ? new byte[0] : rangeEnd)), "role revoke permission");
    }

    /**
     * 文本转UTF-8字节序列
     *
     * @param text 文本
     * @return 字节序列
     */
    private static ByteSequence utf8(String text) {
        return ByteSequence.from(ShellEtcdV3Util.bytes(text));
    }

    /**
     * 获取键列表（仅键与元数据，不含值）
     *
     * @param prefix 键前缀（空表示全部）
     * @return 键列表
     */
    public List<ShellEtcdV3KV> keys(String prefix) {
        Client current = this.requireClient();
        List<ShellEtcdV3KV> result = new ArrayList<>();
        boolean all = StringUtil.isEmpty(prefix);
        byte[] start = all ? ShellEtcdV3Util.ALL_KEY : ShellEtcdV3Util.bytes(prefix);
        byte[] end = all ? ShellEtcdV3Util.ALL_KEY : ShellEtcdV3Util.prefixEnd(start);
        byte[] key = start;
        while (true) {
            GetOption option = GetOption.newBuilder()
                    .withRange(ByteSequence.from(end))
                    .withKeysOnly(true)
                    .withLimit(PAGE_SIZE)
                    .build();
            GetResponse response = this.await(current.getKVClient().get(ByteSequence.from(key), option), "keys");
            List<KeyValue> kvs = response.getKvs();
            if (kvs == null || kvs.isEmpty()) {
                break;
            }
            for (KeyValue kv : kvs) {
                ShellEtcdV3KV item = ShellEtcdV3KV.from(kv);
                if (item != null) {
                    result.add(item);
                }
            }
            if (kvs.size() < PAGE_SIZE) {
                break;
            }
            byte[] last = result.get(result.size() - 1).getKey();
            key = ShellEtcdV3Util.nextKey(last);
            // 超出前缀范围则结束
            if (!Arrays.equals(end, ShellEtcdV3Util.ALL_KEY) && Arrays.compareUnsigned(key, end) >= 0) {
                break;
            }
        }
        return result;
    }

    /**
     * 获取键值列表（包含值）
     *
     * @param prefix 键前缀（空表示全部）
     * @param limit  最大数量（小于等于0表示不限制）
     * @return 键值列表
     */
    public List<ShellEtcdV3KV> entries(String prefix, int limit) {
        Client current = this.requireClient();
        boolean all = StringUtil.isEmpty(prefix);
        byte[] start = all ? ShellEtcdV3Util.ALL_KEY : ShellEtcdV3Util.bytes(prefix);
        byte[] end = all ? ShellEtcdV3Util.ALL_KEY : ShellEtcdV3Util.prefixEnd(start);
        GetOption.Builder builder = GetOption.newBuilder()
                .withRange(ByteSequence.from(end));
        if (limit > 0) {
            builder.withLimit(limit);
        }
        GetResponse response = this.await(current.getKVClient().get(ByteSequence.from(start), builder.build()), "get");
        List<ShellEtcdV3KV> result = new ArrayList<>();
        List<KeyValue> kvs = response.getKvs();
        if (kvs != null) {
            for (KeyValue kv : kvs) {
                ShellEtcdV3KV item = ShellEtcdV3KV.from(kv);
                if (item != null) {
                    result.add(item);
                }
            }
        }
        return result;
    }

    /**
     * 获取实际连接端点
     *
     * @return 端点地址
     */
    public String endpoint() {
        return this.endpoint;
    }

    /**
     * 按键前缀计数
     *
     * @param prefix 键前缀（空表示全部）
     * @return 键数量
     */
    public long count(String prefix) {
        Client current = this.requireClient();
        boolean all = StringUtil.isEmpty(prefix);
        byte[] start = all ? ShellEtcdV3Util.ALL_KEY : ShellEtcdV3Util.bytes(prefix);
        byte[] end = all ? ShellEtcdV3Util.ALL_KEY : ShellEtcdV3Util.prefixEnd(start);
        GetOption option = GetOption.newBuilder()
                .withRange(ByteSequence.from(end))
                .withCountOnly(true)
                .build();
        GetResponse response = this.await(current.getKVClient().get(ByteSequence.from(start), option), "count");
        return response.getCount();
    }

    /**
     * 获取键值
     *
     * @param key 键
     * @return 键值，不存在返回null
     */
    public ShellEtcdV3KV get(String key) {
        Client current = this.requireClient();
        GetResponse response = this.await(current.getKVClient().get(ByteSequence.from(ShellEtcdV3Util.bytes(key))), "get");
        List<KeyValue> kvs = response.getKvs();
        if (kvs == null || kvs.isEmpty()) {
            return null;
        }
        return ShellEtcdV3KV.from(kvs.get(0));
    }

    /**
     * 获取键的历史版本（基于etcdv3 MVCC版本历史，通过watch历史回放读取）
     *
     * @param key 键
     * @return 历史版本结果
     */
    public ShellEtcdV3HistoryResult keyHistory(String key) {
        Client current = this.requireClient();
        ByteSequence keySequence = ByteSequence.from(ShellEtcdV3Util.bytes(key));
        // 先取当前revision作为快照上限，避免读取过程中新产生的变更混入本次历史
        GetResponse response = this.await(current.getKVClient().get(keySequence, GetOption.newBuilder().withKeysOnly(true).build()), "key history");
        long endRevision = response.getHeader().getRevision();
        long startRevision = 1;
        boolean compacted = false;
        long compactedRevision = 0;
        for (int attempt = 0; attempt < 3; attempt++) {
            HistoryWatchResult result = this.watchHistory(current, keySequence, startRevision, endRevision);
            if (result.compactedRevision > 0) {
                compacted = true;
                compactedRevision = result.compactedRevision;
                startRevision = compactedRevision + 1;
                // 全部历史均已被压缩
                if (startRevision > endRevision) {
                    return new ShellEtcdV3HistoryResult(new ArrayList<>(), false, compactedRevision);
                }
                continue;
            }
            return new ShellEtcdV3HistoryResult(result.histories, compacted && isHistoryTruncated(result.histories, compactedRevision), compactedRevision);
        }
        return new ShellEtcdV3HistoryResult(new ArrayList<>(), false, compactedRevision);
    }

    /**
     * 历史版本是否确实被压缩截断（最早可用版本的创建版本不晚于压缩点）
     *
     * @param histories         历史版本（revision倒序）
     * @param compactedRevision 压缩点版本
     * @return 结果
     */
    private static boolean isHistoryTruncated(List<ShellEtcdV3HistoryData> histories, long compactedRevision) {
        if (histories == null || histories.isEmpty()) {
            return false;
        }
        ShellEtcdV3HistoryData earliest = histories.get(histories.size() - 1);
        return earliest.getCreateRevision() <= compactedRevision;
    }

    /**
     * 通过watch历史回放读取键的历史事件
     *
     * @param current       客户端
     * @param keySequence   键
     * @param startRevision 起始版本
     * @param endRevision   快照上限版本
     * @return watch结果
     */
    private HistoryWatchResult watchHistory(Client current, ByteSequence keySequence, long startRevision, long endRevision) {
        BlockingQueue<Object> queue = new LinkedBlockingQueue<>();
        Object completed = new Object();
        Watch.Listener listener = new Watch.Listener() {
            @Override
            public void onNext(WatchResponse response) {
                queue.offer(response);
            }

            @Override
            public void onError(Throwable throwable) {
                queue.offer(throwable == null ? completed : throwable);
            }

            @Override
            public void onCompleted() {
                queue.offer(completed);
            }
        };
        Watch.Watcher watcher = current.getWatchClient().watch(keySequence,
                WatchOption.newBuilder().withRevision(startRevision).withCreateNotify(true).build(), listener);
        try {
            List<WatchEvent> events = new ArrayList<>();
            boolean created = false;
            // 创建watch响应的等待上限
            long deadline = System.currentTimeMillis() + this.executeTimeout();
            // 首个历史事件回放响应的空闲等待时间
            long idleTimeout = 800;
            while (true) {
                long wait = created ? idleTimeout : Math.max(deadline - System.currentTimeMillis(), 0);
                if (wait <= 0) {
                    break;
                }
                Object item = queue.poll(wait, TimeUnit.MILLISECONDS);
                if (item == null || item == completed) {
                    break;
                }
                if (item instanceof Throwable throwable) {
                    CompactedException compacted = findCompacted(throwable);
                    HistoryWatchResult result = new HistoryWatchResult();
                    if (compacted != null) {
                        result.compactedRevision = compacted.getCompactedRevision();
                        return result;
                    }
                    throw this.requestException("key history", throwable);
                }
                WatchResponse watchResponse = (WatchResponse) item;
                if (watchResponse.isCreatedNotify()) {
                    created = true;
                    continue;
                }
                List<WatchEvent> watchEvents = watchResponse.getEvents();
                if (watchEvents != null && !watchEvents.isEmpty()) {
                    events.addAll(watchEvents);
                    created = true;
                    // 历史事件回放通常在一个响应中返回，短暂等待后续分片响应
                    idleTimeout = 150;
                }
            }
            List<ShellEtcdV3HistoryData> histories = new ArrayList<>(events.size());
            for (WatchEvent event : events) {
                KeyValue kv = event.getKeyValue();
                if (kv == null || kv.getModRevision() > endRevision) {
                    continue;
                }
                ShellEtcdV3HistoryData history = new ShellEtcdV3HistoryData();
                history.setRevision(kv.getModRevision());
                history.setCreateRevision(kv.getCreateRevision());
                history.setVersion(kv.getVersion());
                history.setLease(kv.getLease() == 0 ? null : Long.toUnsignedString(kv.getLease()));
                boolean deleted = event.getEventType() == WatchEvent.EventType.DELETE;
                history.setDeleted(deleted);
                history.setData(deleted ? null : (kv.getValue() == null ? new byte[0] : kv.getValue().getBytes()));
                histories.add(history);
            }
            // 最新版本在前
            histories.sort((left, right) -> Long.compare(right.getRevision(), left.getRevision()));
            HistoryWatchResult result = new HistoryWatchResult();
            result.histories = histories;
            return result;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ShellException("etcdv3 request interrupted", ex);
        } finally {
            try {
                watcher.close();
            } catch (Exception ex) {
                JulLog.debug("etcdv3 history watcher close failed: {}", ex.getMessage());
            }
        }
    }

    /**
     * 查找异常链中的压缩异常
     *
     * @param throwable 异常
     * @return 压缩异常，不存在返回null
     */
    private static CompactedException findCompacted(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof CompactedException compacted) {
                return compacted;
            }
            Throwable cause = current.getCause();
            current = cause == current ? null : cause;
        }
        return null;
    }

    /**
     * 写入键值
     *
     * @param key     键
     * @param value   值
     * @param leaseId 租约id（空或0表示不附加租约）
     * @return 响应头
     */
    public ShellEtcdV3Header put(String key, byte[] value, String leaseId) {
        this.checkWritable();
        Client current = this.requireClient();
        PutOption.Builder builder = PutOption.newBuilder();
        if (StringUtil.isNotBlank(leaseId) && !"0".equals(leaseId)) {
            builder.withLeaseId(this.parseLeaseId(leaseId));
        }
        ByteSequence keySequence = ByteSequence.from(ShellEtcdV3Util.bytes(key));
        ByteSequence valueSequence = ByteSequence.from(value == null ? new byte[0] : value);
        PutResponse response = this.await(current.getKVClient().put(keySequence, valueSequence, builder.build()), "put");
        Response.Header header = response.getHeader();
        return ShellEtcdV3Header.from(header);
    }

    /**
     * 删除键
     *
     * @param key 键
     * @return 删除数量
     */
    public long delete(String key) {
        this.checkWritable();
        Client current = this.requireClient();
        DeleteResponse response = this.await(current.getKVClient().delete(ByteSequence.from(ShellEtcdV3Util.bytes(key))), "delete");
        return response.getDeleted();
    }

    /**
     * 按前缀删除
     *
     * @param prefix 键前缀
     * @return 删除数量
     */
    public long deletePrefix(String prefix) {
        this.checkWritable();
        Client current = this.requireClient();
        boolean all = StringUtil.isEmpty(prefix);
        byte[] start = all ? ShellEtcdV3Util.ALL_KEY : ShellEtcdV3Util.bytes(prefix);
        byte[] end = all ? ShellEtcdV3Util.ALL_KEY : ShellEtcdV3Util.prefixEnd(start);
        DeleteOption option = DeleteOption.newBuilder()
                .withRange(ByteSequence.from(end))
                .build();
        DeleteResponse response = this.await(current.getKVClient().delete(ByteSequence.from(start), option), "delete prefix");
        return response.getDeleted();
    }

    /**
     * 授予租约
     *
     * @param ttl 存活时间（秒）
     * @return 租约
     */
    public ShellEtcdV3Lease grantLease(long ttl) {
        this.checkWritable();
        Client current = this.requireClient();
        LeaseGrantResponse response = this.await(current.getLeaseClient().grant(ttl), "grant lease");
        return ShellEtcdV3Lease.fromGrant(response);
    }

    /**
     * 撤销租约
     *
     * @param leaseId 租约id
     */
    public void revokeLease(String leaseId) {
        this.checkWritable();
        Client current = this.requireClient();
        this.await(current.getLeaseClient().revoke(this.parseLeaseId(leaseId)), "revoke lease");
    }

    /**
     * 查询租约存活时间
     *
     * @param leaseId 租约id
     * @param keys    是否包含关联键
     * @return 租约
     */
    public ShellEtcdV3Lease timeToLive(String leaseId, boolean keys) {
        Client current = this.requireClient();
        LeaseOption option = keys ? LeaseOption.newBuilder().withAttachedKeys().build() : LeaseOption.DEFAULT;
        LeaseTimeToLiveResponse response = this.await(current.getLeaseClient().timeToLive(this.parseLeaseId(leaseId), option), "time to live");
        return ShellEtcdV3Lease.fromTimeToLive(response);
    }

    /**
     * 续期租约
     *
     * @param leaseId 租约id
     * @return 租约
     */
    public ShellEtcdV3Lease keepAlive(String leaseId) {
        this.checkWritable();
        Client current = this.requireClient();
        LeaseKeepAliveResponse response = this.await(current.getLeaseClient().keepAliveOnce(this.parseLeaseId(leaseId)), "keep alive");
        return ShellEtcdV3Lease.fromKeepAlive(response);
    }

    // 获取租约列表已由 jetcd 0.8.8 的能力范围取代：jetcd 未生成 LeaseLeases RPC，
    // 客户端不再提供 leases() 方法（界面未使用；HTTP/JSON 网关的旧实现见
    // legacy/src/main/java/cn/oyzh/easyshell/etcd/ShellEtcdClient.java）。

    /**
     * 解析租约id
     *
     * @param leaseId 租约id文本
     * @return 租约id
     */
    private long parseLeaseId(String leaseId) {
        try {
            return Long.parseUnsignedLong(StringUtil.blankToDefault(leaseId, "").trim());
        } catch (NumberFormatException ex) {
            throw new ShellException("Invalid lease ID: " + leaseId, ex);
        }
    }

    /**
     * 提取异常消息
     *
     * @param throwable 异常
     * @return 消息
     */
    private static String message(Throwable throwable) {
        if (throwable == null) {
            return "unknown error";
        }
        String message = throwable.getMessage();
        return StringUtil.isBlank(message) ? throwable.getClass().getSimpleName() : message;
    }

    /**
     * watch历史回放结果
     */
    private static class HistoryWatchResult {

        /**
         * 历史版本
         */
        private List<ShellEtcdV3HistoryData> histories = new ArrayList<>();

        /**
         * 压缩点版本（大于0表示起始版本已被压缩）
         */
        private long compactedRevision;
    }
}
