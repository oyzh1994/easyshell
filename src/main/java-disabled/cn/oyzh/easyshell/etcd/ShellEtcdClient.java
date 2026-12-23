package cn.oyzh.easyshell.etcd;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.network.ProxyUtil;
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
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Authenticator;
import java.net.ConnectException;
import java.net.PasswordAuthentication;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * etcd客户端（v3 HTTP/JSON网关）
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
     * keepalive响应最大读取长度
     */
    private final static int KEEPALIVE_MAX_BYTES = 64 * 1024;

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
     * http客户端
     */
    private volatile HttpClient httpClient;

    /**
     * 网关基址
     */
    private volatile String baseUrl;

    /**
     * 网关前缀
     */
    private volatile String apiPrefix = ShellEtcdOptions.DEFAULT_API_PREFIX;

    /**
     * 认证令牌
     */
    private volatile String token;

    /**
     * 跳板转发器
     */
    private volatile SSHJumpForwarder jumpForwarder;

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
            // 初始化基址、网关前缀与http客户端
            this.baseUrl = this.initBaseUrl();
            this.apiPrefix = ShellEtcdOptions.getApiPrefix(this.shellConnect);
            this.httpClient = this.createHttpClient(timeout);
            this.token = null;
            // 探测连通性与版本
            ShellEtcdVersion version = this.version();
            JulLog.info("etcd client connected, endpoint: {}, version: {}", this.baseUrl, version.getServerVersion());
            // 认证
            String user = this.shellConnect.getUser();
            String password = this.shellConnect.getPassword();
            if (StringUtil.isNotBlank(user)) {
                this.authenticate(user, password == null ? "" : password);
            }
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
        HttpClient client = this.httpClient;
        this.httpClient = null;
        if (client != null) {
            try {
                client.close();
            } catch (Exception ex) {
                JulLog.warn("etcd http client close error", ex);
            }
        }
        if (this.jumpForwarder != null) {
            IOUtil.close(this.jumpForwarder);
            this.jumpForwarder = null;
        }
        this.token = null;
    }

    /**
     * 初始化网关基址
     *
     * @return 网关基址
     */
    private String initBaseUrl() {
        String host;
        int port = this.shellConnect.hostPort();
        // 初始化跳板转发
        if (this.shellConnect.isEnableJump()) {
            if (this.jumpForwarder == null) {
                this.jumpForwarder = new SSHJumpForwarder();
            }
            List<ShellJumpConfig> jumpConfigs = this.shellConnect.getEnableJumpConfigs();
            SSHConnect target = new SSHConnect();
            target.setHost(this.shellConnect.hostIp());
            target.setPort(port);
            int localPort = this.jumpForwarder.forward(jumpConfigs, target);
            host = "127.0.0.1";
            port = localPort;
        } else {
            if (this.jumpForwarder != null) {
                IOUtil.close(this.jumpForwarder);
                this.jumpForwarder = null;
            }
            host = this.shellConnect.hostIp();
        }
        // 兼容IPv6地址
        if (host != null && host.contains(":") && !host.startsWith("[")) {
            host = "[" + host + "]";
        }
        String scheme = this.shellConnect.isSSLMode() ? "https" : "http";
        return scheme + "://" + host + ":" + port;
    }

    /**
     * 创建http客户端
     *
     * @param timeout 连接超时（毫秒）
     * @return http客户端
     * @throws Exception 异常
     */
    private HttpClient createHttpClient(int timeout) throws Exception {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(Math.max(timeout, 1000)))
                .followRedirects(HttpClient.Redirect.NEVER)
                .proxy(this.proxySelector());
        Authenticator proxyAuthenticator = this.proxyAuthenticator();
        if (proxyAuthenticator != null) {
            builder.authenticator(proxyAuthenticator);
        }
        if (this.shellConnect.isSSLMode()) {
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new TrustManager[]{TrustAllX509TrustManager.INSTANCE}, new SecureRandom());
            SSLParameters parameters = new SSLParameters();
            parameters.setEndpointIdentificationAlgorithm("");
            builder.sslContext(context);
            builder.sslParameters(parameters);
        }
        return builder.build();
    }

    /**
     * 创建代理选择器
     *
     * @return 代理选择器
     */
    private ProxySelector proxySelector() {
        if (!this.shellConnect.isEnableProxy()) {
            return ProxySelector.of(null);
        }
        ShellProxyConfig config = this.shellConnect.getProxyConfig();
        if (config == null) {
            throw new ShellException("Proxy is enabled but proxy config is empty");
        }
        if (config.isNoneProxy()) {
            return ProxySelector.of(null);
        }
        if (StringUtil.isBlank(config.getHost()) || config.getPort() <= 0) {
            throw new ShellException("Proxy host or port is invalid");
        }
        if (config.isHttpProxy()) {
            return ProxyUtil.createHttpProxySelector(config.getHost(), config.getPort());
        }
        if (config.isSocksProxy()) {
            throw new ShellException("etcd protocol currently supports HTTP proxies only; SOCKS is not supported by JDK HttpClient");
        }
        return ProxySelector.of(null);
    }

    /**
     * 创建代理密码认证器
     *
     * @return 代理认证器
     */
    private Authenticator proxyAuthenticator() {
        ShellProxyConfig config = this.shellConnect.isEnableProxy()
                ? this.shellConnect.getProxyConfig() : null;
        if (config == null || !config.isPasswordAuth()) {
            return null;
        }
        String user = StringUtil.blankToDefault(config.getUser(), "");
        String password = StringUtil.blankToDefault(config.getPassword(), "");
        return new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                if (this.getRequestorType() == RequestorType.PROXY) {
                    return new PasswordAuthentication(user, password.toCharArray());
                }
                return null;
            }
        };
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
    private Duration requestTimeout() {
        return Duration.ofMillis(Math.max(this.shellConnect.executeTimeOutMs(), 1000));
    }

    /**
     * 发送GET请求并解析json
     *
     * @param path 网关路径（含前缀）
     * @return 响应json
     */
    private JSONObject getJson(String path) {
        String url = this.baseUrl + path;
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(this.requestTimeout())
                .GET();
        String token = this.token;
        if (StringUtil.isNotBlank(token)) {
            builder.header("Authorization", token);
        }
        HttpResponse<String> response = this.send(builder.build());
        return this.parseJson(response);
    }

    /**
     * 发送POST请求并解析json
     *
     * @param path 网关路径（不含前缀）
     * @param body 请求体
     * @return 响应json
     */
    private JSONObject post(String path, JSONObject body) {
        return this.post(path, body, true);
    }

    /**
     * 发送POST请求并解析json
     *
     * @param path         网关路径（不含前缀）
     * @param body         请求体
     * @param retryOnAuth  认证失效时是否重新认证并重试
     * @return 响应json
     */
    private JSONObject post(String path, JSONObject body, boolean retryOnAuth) {
        String url = this.baseUrl + this.apiPrefix + path;
        String text = body == null ? "{}" : body.toJSONString();
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(this.requestTimeout())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(text, StandardCharsets.UTF_8));
        String token = this.token;
        if (StringUtil.isNotBlank(token)) {
            builder.header("Authorization", token);
        }
        HttpResponse<String> response = this.send(builder.build());
        int status = response.statusCode();
        // 令牌失效时重新认证并重试一次
        if (retryOnAuth && status == 401 && StringUtil.isNotBlank(this.shellConnect.getUser())) {
            JulLog.info("etcd auth token invalid, re-authenticate and retry: {}", path);
            this.authenticate(this.shellConnect.getUser(), StringUtil.blankToDefault(this.shellConnect.getPassword(), ""));
            return this.post(path, body, false);
        }
        return this.parseJson(response);
    }

    /**
     * 发送http请求
     *
     * @param request 请求
     * @return 响应
     */
    private HttpResponse<String> send(HttpRequest request) {
        HttpClient client = this.httpClient;
        if (client == null) {
            throw new ShellException("etcd client is not connected");
        }
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException ex) {
            throw new ShellException("etcd request timed out: " + request.uri(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ShellException("etcd request interrupted", ex);
        } catch (ConnectException ex) {
            throw new ShellException("Unable to connect to etcd endpoint: " + request.uri(), ex);
        } catch (IOException ex) {
            String message = ex.getMessage();
            if (StringUtil.isBlank(message)) {
                message = ex.getClass().getSimpleName();
            }
            throw new ShellException("etcd request failed: " + message, ex);
        }
    }

    /**
     * 解析响应json
     *
     * @param response 响应
     * @return 响应json
     */
    private JSONObject parseJson(HttpResponse<String> response) {
        String body = response.body();
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            if (StringUtil.isBlank(body)) {
                return new JSONObject();
            }
            try {
                return JSON.parseObject(body);
            } catch (Exception ex) {
                throw new ShellException("Invalid response from etcd: " + ex.getMessage(), ex);
            }
        }
        throw new ShellException(this.errorMessage(status, body));
    }

    /**
     * 提取错误信息
     *
     * @param status http状态码
     * @param body   响应体
     * @return 错误信息
     */
    private String errorMessage(int status, String body) {
        if (StringUtil.isNotBlank(body)) {
            try {
                JSONObject json = JSON.parseObject(body);
                String message = json.getString("message");
                if (StringUtil.isBlank(message)) {
                    message = json.getString("error");
                }
                if (StringUtil.isNotBlank(message)) {
                    return message;
                }
            } catch (Exception ignored) {
            }
        }
        return "etcd request failed (HTTP " + status + ")";
    }

    /**
     * 认证
     *
     * @param user     用户名
     * @param password 密码
     */
    public void authenticate(String user, String password) {
        JSONObject body = new JSONObject();
        body.put("name", user);
        body.put("password", password);
        JSONObject json = this.post("/auth/authenticate", body, false);
        this.token = json.getString("token");
    }

    /**
     * 获取版本信息
     *
     * @return 版本信息
     */
    public ShellEtcdVersion version() {
        JSONObject json = this.getJson("/version");
        return ShellEtcdVersion.parse(json);
    }

    /**
     * 获取端点状态
     *
     * @return 端点状态
     */
    public ShellEtcdStatus status() {
        return ShellEtcdStatus.parse(this.post("/maintenance/status", null));
    }

    /**
     * 获取集群成员
     *
     * @return 集群成员
     */
    public List<ShellEtcdMember> members() {
        JSONObject json = this.post("/cluster/member/list", null);
        JSONArray array = json.getJSONArray("members");
        List<ShellEtcdMember> members = new ArrayList<>();
        if (array != null) {
            for (int i = 0; i < array.size(); i++) {
                ShellEtcdMember member = ShellEtcdMember.parse(array.getJSONObject(i));
                if (member != null) {
                    members.add(member);
                }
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
        JSONObject body = new JSONObject();
        body.put("action", "GET");
        JSONObject json = this.post("/maintenance/alarm", body);
        JSONArray array = json.getJSONArray("alarms");
        List<ShellEtcdAlarm> alarms = new ArrayList<>();
        if (array != null) {
            for (int i = 0; i < array.size(); i++) {
                ShellEtcdAlarm alarm = ShellEtcdAlarm.parse(array.getJSONObject(i));
                if (alarm != null) {
                    alarms.add(alarm);
                }
            }
        }
        return alarms;
    }

    /**
     * 认证是否启用
     *
     * @return 是否启用
     */
    public boolean authEnabled() {
        JSONObject json = this.post("/auth/status", null);
        return json.getBooleanValue("enabled");
    }

    /**
     * 获取键列表（仅键与元数据，不含值）
     *
     * @param prefix 键前缀（空表示全部）
     * @return 键列表
     */
    public List<ShellEtcdKV> keys(String prefix) {
        List<ShellEtcdKV> result = new ArrayList<>();
        byte[] start = StringUtil.isEmpty(prefix) ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.bytes(prefix);
        byte[] end = StringUtil.isEmpty(prefix) ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.prefixEnd(start);
        byte[] key = start;
        while (true) {
            JSONObject body = new JSONObject();
            body.put("key", ShellEtcdUtil.encode(key));
            body.put("range_end", ShellEtcdUtil.encode(end));
            body.put("keys_only", true);
            body.put("limit", String.valueOf(PAGE_SIZE));
            JSONObject json = this.post("/kv/range", body);
            JSONArray kvs = json.getJSONArray("kvs");
            if (kvs == null || kvs.isEmpty()) {
                break;
            }
            for (int i = 0; i < kvs.size(); i++) {
                ShellEtcdKV kv = ShellEtcdKV.parse(kvs.getJSONObject(i));
                if (kv != null) {
                    result.add(kv);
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
        byte[] start = StringUtil.isEmpty(prefix) ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.bytes(prefix);
        byte[] end = StringUtil.isEmpty(prefix) ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.prefixEnd(start);
        JSONObject body = new JSONObject();
        body.put("key", ShellEtcdUtil.encode(start));
        body.put("range_end", ShellEtcdUtil.encode(end));
        body.put("count_only", true);
        JSONObject json = this.post("/kv/range", body);
        return json.getLongValue("count");
    }

    /**
     * 获取键值
     *
     * @param key 键
     * @return 键值，不存在返回null
     */
    public ShellEtcdKV get(String key) {
        JSONObject body = new JSONObject();
        body.put("key", ShellEtcdUtil.encode(ShellEtcdUtil.bytes(key)));
        JSONObject json = this.post("/kv/range", body);
        JSONArray kvs = json.getJSONArray("kvs");
        if (kvs == null || kvs.isEmpty()) {
            return null;
        }
        return ShellEtcdKV.parse(kvs.getJSONObject(0));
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
        JSONObject body = new JSONObject();
        body.put("key", ShellEtcdUtil.encode(ShellEtcdUtil.bytes(key)));
        body.put("value", ShellEtcdUtil.encode(value));
        if (StringUtil.isNotBlank(leaseId) && !"0".equals(leaseId)) {
            body.put("lease", leaseId);
        }
        JSONObject json = this.post("/kv/put", body);
        return ShellEtcdHeader.parse(json.getJSONObject("header"));
    }

    /**
     * 删除键
     *
     * @param key 键
     * @return 删除数量
     */
    public long delete(String key) {
        this.checkWritable();
        JSONObject body = new JSONObject();
        body.put("key", ShellEtcdUtil.encode(ShellEtcdUtil.bytes(key)));
        JSONObject json = this.post("/kv/deleterange", body);
        return json.getLongValue("deleted");
    }

    /**
     * 按前缀删除
     *
     * @param prefix 键前缀
     * @return 删除数量
     */
    public long deletePrefix(String prefix) {
        this.checkWritable();
        byte[] start = StringUtil.isEmpty(prefix) ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.bytes(prefix);
        byte[] end = StringUtil.isEmpty(prefix) ? ShellEtcdUtil.ALL_KEY : ShellEtcdUtil.prefixEnd(start);
        JSONObject body = new JSONObject();
        body.put("key", ShellEtcdUtil.encode(start));
        body.put("range_end", ShellEtcdUtil.encode(end));
        JSONObject json = this.post("/kv/deleterange", body);
        return json.getLongValue("deleted");
    }

    /**
     * 授予租约
     *
     * @param ttl 存活时间（秒）
     * @return 租约
     */
    public ShellEtcdLease grantLease(long ttl) {
        this.checkWritable();
        JSONObject body = new JSONObject();
        body.put("TTL", String.valueOf(ttl));
        JSONObject json = this.post("/lease/grant", body);
        return ShellEtcdLease.parseGrant(json);
    }

    /**
     * 撤销租约
     *
     * @param leaseId 租约id
     */
    public void revokeLease(String leaseId) {
        this.checkWritable();
        JSONObject body = new JSONObject();
        body.put("ID", leaseId);
        this.post("/lease/revoke", body);
    }

    /**
     * 查询租约存活时间
     *
     * @param leaseId 租约id
     * @param keys    是否包含关联键
     * @return 租约
     */
    public ShellEtcdLease timeToLive(String leaseId, boolean keys) {
        JSONObject body = new JSONObject();
        body.put("ID", leaseId);
        body.put("keys", keys);
        JSONObject json = this.post("/lease/timetolive", body);
        return ShellEtcdLease.parseTimeToLive(json);
    }

    /**
     * 获取租约列表
     *
     * @return 租约列表
     */
    public List<ShellEtcdLease> leases() {
        JSONObject json = this.post("/lease/leases", null);
        JSONArray array = json.getJSONArray("leases");
        List<ShellEtcdLease> leases = new ArrayList<>();
        if (array != null) {
            for (int i = 0; i < array.size(); i++) {
                leases.add(ShellEtcdLease.parseGrant(array.getJSONObject(i)));
            }
        }
        return leases;
    }

    /**
     * 续期租约（取流式响应的首帧）
     *
     * @param leaseId 租约id
     * @return 租约
     */
    public ShellEtcdLease keepAlive(String leaseId) {
        this.checkWritable();
        String url = this.baseUrl + this.apiPrefix + "/lease/keepalive";
        JSONObject body = new JSONObject();
        body.put("ID", leaseId);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(this.requestTimeout())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toJSONString(), StandardCharsets.UTF_8));
        String token = this.token;
        if (StringUtil.isNotBlank(token)) {
            builder.header("Authorization", token);
        }
        HttpClient client = this.httpClient;
        if (client == null) {
            throw new ShellException("etcd client is not connected");
        }
        try {
            HttpResponse<InputStream> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
            InputStream input = response.body();
            try {
                int status = response.statusCode();
                if (status < 200 || status >= 300) {
                    String error = input == null ? null : new String(input.readAllBytes(), StandardCharsets.UTF_8);
                    throw new ShellException(this.errorMessage(status, error));
                }
                if (input == null) {
                    throw new ShellException("etcd lease keepalive returned empty response");
                }
                // stream响应的请求超时可能覆盖到响应体读取并直接关闭流，首帧读取使用略短于请求超时的有界等待，
                // 既保证服务端不发送数据时不会无限阻塞，也避免与HttpClient自身的超时取消产生竞争
                long timeoutMs = this.requestTimeout().toMillis();
                String text = readFirstObject(input, Math.max(timeoutMs * 3 / 4, 500));
                if (StringUtil.isBlank(text)) {
                    throw new ShellException("etcd lease keepalive returned empty response");
                }
                return ShellEtcdLease.parseKeepAlive(JSON.parseObject(text));
            } finally {
                if (input != null) {
                    try {
                        input.close();
                    } catch (IOException ex) {
                        JulLog.warn("etcd keepalive stream close error", ex);
                    }
                }
            }
        } catch (HttpTimeoutException ex) {
            throw new ShellException("etcd request timed out: " + url, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ShellException("etcd request interrupted", ex);
        } catch (IOException ex) {
            String message = ex.getMessage();
            if (StringUtil.isBlank(message)) {
                message = ex.getClass().getSimpleName();
            }
            throw new ShellException("etcd request failed: " + message, ex);
        }
    }

    /**
     * 读取流中的首个json对象（带超时）
     *
     * @param input     输入流
     * @param timeoutMs 超时时间（毫秒）
     * @return json文本
     */
    private static String readFirstObject(InputStream input, long timeoutMs) {
        if (timeoutMs <= 0) {
            try {
                return readFirstObject(input);
            } catch (IOException ex) {
                throw new ShellException("etcd request failed: " + ShellEtcdClient.message(ex), ex);
            }
        }
        ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "etcd-keepalive-reader");
            thread.setDaemon(true);
            return thread;
        });
        Future<String> future = executor.submit(() -> readFirstObject(input));
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException ex) {
            // 关闭底层流以释放读取线程
            IOUtil.close(input);
            throw new ShellException("etcd lease keepalive timed out waiting for response: " + timeoutMs + "ms", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            IOUtil.close(input);
            throw new ShellException("etcd request interrupted", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof ShellException se) {
                throw se;
            }
            throw new ShellException("etcd request failed: " + ShellEtcdClient.message(cause), cause);
        } finally {
            executor.shutdownNow();
        }
    }

    /**
     * 读取流中的首个json对象
     *
     * @param input 输入流
     * @return json文本
     * @throws IOException 异常
     */
    private static String readFirstObject(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int depth = 0;
        boolean started = false;
        // 字符串内的花括号不参与配平计数
        boolean inString = false;
        boolean escaped = false;
        int value;
        while ((value = input.read()) != -1) {
            output.write(value);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (value == '\\') {
                    escaped = true;
                } else if (value == '"') {
                    inString = false;
                }
            } else if (value == '"') {
                inString = true;
            } else if (value == '{') {
                depth++;
                started = true;
            } else if (value == '}') {
                depth--;
                if (started && depth <= 0) {
                    break;
                }
            }
            if (output.size() >= KEEPALIVE_MAX_BYTES) {
                break;
            }
        }
        return output.toString(StandardCharsets.UTF_8);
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