package cn.oyzh.easyshell.etcd;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.security.TrustAllX509TrustManager;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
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
import io.etcd.jetcd.Response;
import io.etcd.jetcd.auth.AuthUserListResponse;
import io.etcd.jetcd.cluster.Member;
import io.etcd.jetcd.cluster.MemberListResponse;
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
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * etcd客户端（jetcd gRPC）
 *
 * <p>etcd 协议属于外置驱动协议：jetcd 及其中间件不随发行包提供，连接前由
 * {@code ShellProtocolDriverGuard} 校验驱动安装与版本，运行时类库由驱动包提供。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdClient implements ShellBaseClient {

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
     * 构造etcd客户端
     *
     * @param shellConnect 连接
     */
    public ShellEtcdClient(ShellConnect shellConnect) {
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
            // 探测连通性并读取服务端版本（Maintenance.Status 不要求认证，先确认端点确实提供 etcd 服务）
            StatusResponse status = this.await(newClient.getMaintenanceClient().statusMember(this.endpoint),
                    "connect", timeout);
            this.serverVersion = status.getVersion();
            // 配置了用户时校验凭据：jetcd 在首次调用时自动认证
            String user = this.shellConnect.getUser();
            if (StringUtil.isNotBlank(user)) {
                this.verifyCredentials(newClient, timeout);
            }
            JulLog.info("etcd client connected, endpoint: {}, version: {}", this.endpoint, this.serverVersion);
            this.setState(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Exception ex) {
            this.closeInner();
            if (this.state.get() != ShellConnState.FAILED) {
                this.setState(ShellConnState.FAILED);
            }
            JulLog.warn("etcd client start error", ex);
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
                JulLog.warn("etcd client close error", ex);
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
                    throw new ShellException("Unable to start etcd proxy tunnel: " + ShellEtcdClient.message(ex), ex);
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
            throw new ShellException("etcd client is not connected");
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
            throw new ShellException("etcd client is not connected");
        }
        try {
            return future.get(Math.max(timeoutMs, 1), TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            throw new ShellException("etcd request timed out: " + action, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ShellException("etcd request interrupted", ex);
        } catch (CancellationException ex) {
            throw new ShellException("etcd request cancelled: " + action, ex);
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
            message = "etcd request failed: " + action;
            return new ShellException(message, cause);
        }
        String lower = message.toLowerCase(Locale.ROOT);
        if (lower.contains("connection refused") || lower.contains("unavailable") || lower.contains("unable to resolve")) {
            return new ShellException("Unable to connect to etcd endpoint: " + this.endpoint + " (" + message + ")", cause);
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
    public ShellEtcdVersion version() {
        ShellEtcdVersion version = this.httpVersion();
        if (version != null) {
            return version;
        }
        Client current = this.requireClient();
        StatusResponse status = this.await(current.getMaintenanceClient().statusMember(this.endpoint), "version");
        return ShellEtcdVersion.from(status);
    }

    /**
     * 读取服务端/version（读取失败返回null）
     *
     * @return 版本信息
     */
    private ShellEtcdVersion httpVersion() {
        String endpoint = this.endpoint;
        if (endpoint == null) {
            return null;
        }
        long timeout = this.executeTimeout();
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
                HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint + "/version"))
                        .timeout(Duration.ofMillis(timeout))
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int status = response.statusCode();
                String body = response.body();
                if (status >= 200 && status < 300 && StringUtil.isNotBlank(body)) {
                    return ShellEtcdVersion.parse(JSON.parseObject(body));
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            JulLog.debug("etcd http version read interrupted");
        } catch (Exception ex) {
            JulLog.debug("etcd http version read failed: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 获取端点状态
     *
     * @return 端点状态
     */
    public ShellEtcdStatus status() {
        Client current = this.requireClient();
        StatusResponse status = this.await(current.getMaintenanceClient().statusMember(this.endpoint), "status");
        return ShellEtcdStatus.from(status);
    }

    /**
     * 获取集群成员
     *
     * @return 集群成员
     */
    public List<ShellEtcdMember> members() {
        Client current = this.requireClient();
        MemberListResponse response = this.await(current.getClusterClient().listMember(), "members");
        List<ShellEtcdMember> members = new ArrayList<>();
        for (Member member : response.getMembers()) {
            ShellEtcdMember item = ShellEtcdMember.from(member);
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
    public List<ShellEtcdAlarm> alarms() {
        Client current = this.requireClient();
        AlarmResponse response = this.await(current.getMaintenanceClient().listAlarms(), "alarms");
        List<ShellEtcdAlarm> alarms = new ArrayList<>();
        for (AlarmMember member : response.getAlarms()) {
            ShellEtcdAlarm alarm = ShellEtcdAlarm.from(member);
            if (alarm != null) {
                alarms.add(alarm);
            }
        }
        return alarms;
    }

    /**
     * 认证是否启用
     *
     * <p>jetcd 0.8.8 未提供 AuthStatus 接口，这里用用户列表的返回/错误推断：
     * 认证未启用时任何客户端都能列出用户（空列表）；启用后该接口需要管理员权限，
     * 返回非空用户列表（至少有一个 root）或被拒绝（未认证/无权限）都说明认证已开启。</p>
     *
     * @return 是否启用
     */
    public boolean authEnabled() {
        Client current = this.requireClient();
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
     * 获取键列表（仅键与元数据，不含值）
     *
     * @param prefix 键前缀（空表示全部）
     * @return 键列表
     */
    public List<ShellEtcdKV> keys(String prefix) {
        Client current = this.requireClient();
        List<ShellEtcdKV> result = new ArrayList<>();
        boolean all = StringUtil.isEmpty(prefix);
        byte[] start = all ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.bytes(prefix);
        byte[] end = all ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.prefixEnd(start);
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
                ShellEtcdKV item = ShellEtcdKV.from(kv);
                if (item != null) {
                    result.add(item);
                }
            }
            if (kvs.size() < PAGE_SIZE) {
                break;
            }
            byte[] last = result.get(result.size() - 1).getKey();
            key = ShellEtcdUtil.nextKey(last);
            // 超出前缀范围则结束
            if (!Arrays.equals(end, ShellEtcdUtil.ALL_KEY) && Arrays.compareUnsigned(key, end) >= 0) {
                break;
            }
        }
        return result;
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
        byte[] start = all ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.bytes(prefix);
        byte[] end = all ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.prefixEnd(start);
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
    public ShellEtcdKV get(String key) {
        Client current = this.requireClient();
        GetResponse response = this.await(current.getKVClient().get(ByteSequence.from(ShellEtcdUtil.bytes(key))), "get");
        List<KeyValue> kvs = response.getKvs();
        if (kvs == null || kvs.isEmpty()) {
            return null;
        }
        return ShellEtcdKV.from(kvs.get(0));
    }

    /**
     * 写入键值
     *
     * @param key     键
     * @param value   值
     * @param leaseId 租约id（空或0表示不附加租约）
     * @return 响应头
     */
    public ShellEtcdHeader put(String key, byte[] value, String leaseId) {
        this.checkWritable();
        Client current = this.requireClient();
        PutOption.Builder builder = PutOption.newBuilder();
        if (StringUtil.isNotBlank(leaseId) && !"0".equals(leaseId)) {
            builder.withLeaseId(this.parseLeaseId(leaseId));
        }
        ByteSequence keySequence = ByteSequence.from(ShellEtcdUtil.bytes(key));
        ByteSequence valueSequence = ByteSequence.from(value == null ? new byte[0] : value);
        PutResponse response = this.await(current.getKVClient().put(keySequence, valueSequence, builder.build()), "put");
        Response.Header header = response.getHeader();
        return ShellEtcdHeader.from(header);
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
        DeleteResponse response = this.await(current.getKVClient().delete(ByteSequence.from(ShellEtcdUtil.bytes(key))), "delete");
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
        byte[] start = all ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.bytes(prefix);
        byte[] end = all ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.prefixEnd(start);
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
    public ShellEtcdLease grantLease(long ttl) {
        this.checkWritable();
        Client current = this.requireClient();
        LeaseGrantResponse response = this.await(current.getLeaseClient().grant(ttl), "grant lease");
        return ShellEtcdLease.fromGrant(response);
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
    public ShellEtcdLease timeToLive(String leaseId, boolean keys) {
        Client current = this.requireClient();
        LeaseOption option = keys ? LeaseOption.newBuilder().withAttachedKeys().build() : LeaseOption.DEFAULT;
        LeaseTimeToLiveResponse response = this.await(current.getLeaseClient().timeToLive(this.parseLeaseId(leaseId), option), "time to live");
        return ShellEtcdLease.fromTimeToLive(response);
    }

    /**
     * 续期租约
     *
     * @param leaseId 租约id
     * @return 租约
     */
    public ShellEtcdLease keepAlive(String leaseId) {
        this.checkWritable();
        Client current = this.requireClient();
        LeaseKeepAliveResponse response = this.await(current.getLeaseClient().keepAliveOnce(this.parseLeaseId(leaseId)), "keep alive");
        return ShellEtcdLease.fromKeepAlive(response);
    }

    // 获取租约列表已由 jetcd 0.8.8 的能力范围取代：jetcd 未生成 LeaseLeases RPC，
    // 客户端不再提供 leases() 方法（界面未使用；HTTP/JSON 网关的旧实现见
    // src/main/java-disabled/cn/oyzh/easyshell/etcd/ShellEtcdClient.java）。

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
}