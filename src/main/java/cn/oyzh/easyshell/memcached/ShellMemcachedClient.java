package cn.oyzh.easyshell.memcached;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.security.TrustAllX509TrustManager;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedInfo;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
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

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * memcached 客户端（原生文本协议，基于 Java Socket 实现）
 *
 * <p>支持 get/gets/set/add/replace/append/prepend/cas/delete/incr/decr/touch、
 * stats/version/flush_all/verbosity、键空间枚举（优先 lru_crawler metadump，退化为 stats cachedump）与 meta 查询。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedClient implements ShellBaseClient {

    /**
     * 行结束符
     */
    private static final byte[] CRLF = {'\r', '\n'};

    /**
     * 单行最大长度（字节）
     */
    private static final int MAX_LINE_LENGTH = 4 * 1024 * 1024;

    /**
     * 连接配置
     */
    private final ShellConnect shellConnect;

    /**
     * 连接状态
     */
    private final ObjectProperty<ShellConnState> state = new SimpleObjectProperty<>(ShellConnState.NOT_INITIALIZED);

    /**
     * 状态监听器
     */
    private final ChangeListener<ShellConnState> stateListener = (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    /**
     * 请求锁
     */
    private final Object lock = new Object();

    /**
     * socket
     */
    private volatile Socket socket;

    /**
     * 输入流
     */
    private InputStream input;

    /**
     * 输出流
     */
    private OutputStream output;

    /**
     * 跳板转发
     */
    private SSHJumpForwarder jumpForwarder;

    /**
     * 代理隧道
     */
    private ShellDBProxyTunnel proxyTunnel;

    /**
     * 服务端是否支持 meta 协议（null表示未知）
     */
    private volatile Boolean metaSupported;

    /**
     * 连接超时（毫秒）
     */
    private int connectTimeout = 5000;

    /**
     * 构造函数
     *
     * @param shellConnect 连接配置
     */
    public ShellMemcachedClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.state.addListener(this.stateListener);
    }

    /**
     * 获取端点地址
     *
     * @return 端点地址
     */
    public String endpoint() {
        String host = this.shellConnect.hostIp();
        return (StringUtil.isBlank(host) ? "" : host) + ":" + this.shellConnect.hostPort();
    }

    /**
     * 获取连接iid
     *
     * @return 连接iid
     */
    public String iid() {
        return this.shellConnect.getId();
    }

    /**
     * 获取连接配置
     *
     * @return 连接配置
     */
    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    /**
     * 获取状态属性
     *
     * @return 状态属性
     */
    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    /**
     * 执行超时（毫秒）
     *
     * @return 超时
     */
    private int executeTimeout() {
        return Math.max(this.shellConnect.executeTimeOutMs(), 1000);
    }

    /**
     * 初始化端点地址（含跳板与代理）
     *
     * @param timeout 连接超时（毫秒）
     * @return 端点地址 [host, port]
     */
    private Object[] initEndpoint(int timeout) {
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
                    throw new ShellException("Unable to start memcached proxy tunnel: " + ex.getMessage(), ex);
                }
                host = "127.0.0.1";
            }
        } else if (this.proxyTunnel != null) {
            IOUtil.close(this.proxyTunnel);
            this.proxyTunnel = null;
        }
        if (StringUtil.isBlank(host) || port <= 0) {
            throw new ShellException("Memcached host or port is invalid");
        }
        return new Object[]{host, port};
    }

    /**
     * 开始连接
     *
     * @param connectTimeout 连接超时（毫秒）
     * @throws Throwable 异常
     */
    @Override
    public void start(int connectTimeout) throws Throwable {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        this.connectTimeout = connectTimeout <= 0 ? 5000 : connectTimeout;
        try {
            this.setState(ShellConnState.CONNECTING);
            this.initSocket(this.connectTimeout);
            // 连接后通过 version 命令校验服务可用
            String version = this.version();
            JulLog.info("memcached connected: {} version={}", this.shellConnect.hostIp() + ":" + this.shellConnect.hostPort(), version);
            this.setState(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Exception ex) {
            JulLog.warn("memcached client start error", ex);
            this.closeSocketQuietly();
            this.closeTunnels();
            this.setState(ShellConnState.FAILED);
            throw new ShellException(ex);
        }
    }

    /**
     * 初始化socket
     *
     * @param timeout 连接超时（毫秒）
     * @throws Exception 异常
     */
    private void initSocket(int timeout) throws Exception {
        Object[] endpoint = this.initEndpoint(timeout);
        String host = (String) endpoint[0];
        int port = (Integer) endpoint[1];
        Socket plain = new Socket();
        plain.setTcpNoDelay(true);
        plain.setKeepAlive(true);
        plain.connect(new InetSocketAddress(host, port), timeout);
        plain.setSoTimeout(this.executeTimeout());
        Socket target = plain;
        if (this.shellConnect.isSSLMode()) {
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{new TrustAllX509TrustManager()}, new SecureRandom());
            SSLSocket sslSocket = (SSLSocket) sslContext.getSocketFactory().createSocket(plain, host, port, true);
            sslSocket.setSoTimeout(this.executeTimeout());
            sslSocket.startHandshake();
            target = sslSocket;
        }
        this.socket = target;
        this.input = new BufferedInputStream(target.getInputStream());
        this.output = new BufferedOutputStream(target.getOutputStream());
    }

    /**
     * 关闭socket（静默）
     */
    private void closeSocketQuietly() {
        Socket current = this.socket;
        this.socket = null;
        this.input = null;
        this.output = null;
        if (current != null) {
            try {
                current.close();
            } catch (Exception ignore) {
            }
        }
    }

    /**
     * 关闭跳板与代理隧道
     */
    private void closeTunnels() {
        try {
            if (this.jumpForwarder != null) {
                IOUtil.close(this.jumpForwarder);
                this.jumpForwarder = null;
            }
        } catch (Exception ex) {
            JulLog.warn("memcached close jump error", ex);
        }
        try {
            if (this.proxyTunnel != null) {
                IOUtil.close(this.proxyTunnel);
                this.proxyTunnel = null;
            }
        } catch (Exception ex) {
            JulLog.warn("memcached close proxy error", ex);
        }
    }

    /**
     * 关闭客户端
     */
    @Override
    public void close() {
        try {
            // 尽量通知服务端关闭连接
            Socket current = this.socket;
            OutputStream currentOutput = this.output;
            if (current != null && !current.isClosed() && currentOutput != null && this.getState() == ShellConnState.CONNECTED) {
                try {
                    currentOutput.write("quit".getBytes(StandardCharsets.US_ASCII));
                    currentOutput.write(CRLF);
                    currentOutput.flush();
                } catch (Exception ignore) {
                }
            }
        } finally {
            ShellClientChecker.remove(this);
            this.closeSocketQuietly();
            this.closeTunnels();
            this.setState(ShellConnState.CLOSED);
        }
    }

    /**
     * 是否已连接
     *
     * @return 结果
     */
    @Override
    public boolean isConnected() {
        Socket current = this.socket;
        return this.getState() == ShellConnState.CONNECTED
                && current != null
                && current.isConnected()
                && !current.isClosed()
                && !current.isInputShutdown()
                && !current.isOutputShutdown();
    }

    /**
     * 检查连接状态
     */
    @Override
    public void checkState() {
        if (this.getState() != ShellConnState.CONNECTED) {
            return;
        }
        try {
            this.version();
        } catch (Exception ex) {
            JulLog.warn("memcached connection check failed: {}", ex.getMessage());
            this.closeSocketQuietly();
            if (this.getState() == ShellConnState.CONNECTED) {
                this.setState(ShellConnState.INTERRUPTED);
            }
        }
    }

    /* ==================== 基础读写 ==================== */

    /**
     * 校验可写
     */
    private void checkWritable() {
        if (this.shellConnect.isReadonly()) {
            throw new ShellReadonlyOperationException();
        }
    }

    /**
     * 校验连接可用
     */
    private void ensureConnected() {
        if (!this.isConnected()) {
            throw new ShellException("Memcached client is not connected");
        }
    }

    /**
     * 校验底层流可用
     */
    private void ensureOpen() {
        Socket current = this.socket;
        if (current == null || current.isClosed() || this.input == null || this.output == null) {
            throw new ShellException("Memcached client is not connected");
        }
    }

    /**
     * 写入一行命令（不含结尾CRLF）
     *
     * @param line 命令
     * @throws IOException 异常
     */
    private void writeLine(String line) throws IOException {
        this.output.write(line.getBytes(StandardCharsets.UTF_8));
        this.output.write(CRLF);
        this.output.flush();
    }

    /**
     * 读取一行响应
     *
     * @return 响应行（不含CRLF）
     * @throws IOException 异常
     */
    private String readLine() throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream(64);
        int b;
        boolean any = false;
        while ((b = this.input.read()) != -1) {
            any = true;
            if (b == '\n') {
                break;
            }
            if (b != '\r') {
                buffer.write(b);
            }
            if (buffer.size() > MAX_LINE_LENGTH) {
                throw new IOException("Protocol error: memcached response line too long");
            }
        }
        if (!any) {
            throw new IOException("Connection closed by memcached server");
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    /**
     * 读取指定长度的数据块及其结尾CRLF
     *
     * @param length 数据长度
     * @return 数据
     * @throws IOException 异常
     */
    private byte[] readData(int length) throws IOException {
        if (length < 0) {
            throw new IOException("Protocol error: negative data length");
        }
        byte[] data = new byte[length];
        int offset = 0;
        while (offset < length) {
            int read = this.input.read(data, offset, length - offset);
            if (read < 0) {
                throw new IOException("Connection closed by memcached server");
            }
            offset += read;
        }
        int cr = this.input.read();
        int lf = this.input.read();
        if (cr != '\r' || lf != '\n') {
            throw new IOException("Protocol error: expected CRLF after value data");
        }
        return data;
    }

    /**
     * 校验响应行是否为错误
     *
     * @param line 响应行
     */
    private static void checkErrorLine(String line) {
        if (line == null) {
            throw new ShellException("Empty response from memcached server");
        }
        if (ShellMemcachedUtil.isErrorLine(line)) {
            throw new ShellException(line);
        }
    }

    /* ==================== 基础命令 ==================== */

    /**
     * 获取服务端版本
     *
     * @return 版本
     */
    public String version() {
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine("version");
                String line = this.readLine();
                checkErrorLine(line);
                if (!line.startsWith("VERSION")) {
                    throw new ShellException("Unexpected response for version: " + line);
                }
                return line.length() > 8 ? line.substring(8).trim() : "";
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 获取服务端统计
     *
     * @return 统计
     */
    public Map<String, String> stats() {
        return this.stats(null);
    }

    /**
     * 获取服务端统计
     *
     * @param arg 统计分类（null表示默认，如 settings/items/slabs/sizes）
     * @return 统计
     */
    public Map<String, String> stats(String arg) {
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine(StringUtil.isBlank(arg) ? "stats" : "stats " + arg.trim());
                Map<String, String> map = new LinkedHashMap<>();
                while (true) {
                    String line = this.readLine();
                    if ("END".equals(line)) {
                        break;
                    }
                    checkErrorLine(line);
                    if (line.startsWith("STAT ")) {
                        String rest = line.substring(5);
                        int idx = rest.indexOf(' ');
                        if (idx < 0) {
                            map.put(rest, "");
                        } else {
                            map.put(rest.substring(0, idx), rest.substring(idx + 1).trim());
                        }
                    } else {
                        throw new ShellException("Unexpected response for stats: " + line);
                    }
                }
                return map;
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 重置统计
     */
    public void statsReset() {
        this.checkWritable();
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine("stats reset");
                String line = this.readLine();
                checkErrorLine(line);
                if (!"RESET".equals(line)) {
                    throw new ShellException("Unexpected response for stats reset: " + line);
                }
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 获取服务端信息（版本+默认统计）
     *
     * @return 服务端信息
     */
    public ShellMemcachedInfo info() {
        ShellMemcachedInfo info = new ShellMemcachedInfo();
        info.setVersion(this.version());
        info.setStats(this.stats());
        return info;
    }

    /**
     * 读取键值
     *
     * @param key 键
     * @return 键值，不存在返回null
     */
    public ShellMemcachedValue get(String key) {
        List<ShellMemcachedValue> values = this.getValues(List.of(key), true);
        return values.isEmpty() ? null : values.getFirst();
    }

    /**
     * 批量读取键值
     *
     * @param keys   键列表
     * @param withCas 是否使用gets（返回cas）
     * @return 键值列表（仅包含存在的键）
     */
    public List<ShellMemcachedValue> getValues(List<String> keys, boolean withCas) {
        if (keys == null || keys.isEmpty()) {
            return new ArrayList<>();
        }
        for (String key : keys) {
            ShellMemcachedUtil.validateKey(key);
        }
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                StringBuilder command = new StringBuilder(withCas ? "gets" : "get");
                for (String key : keys) {
                    command.append(' ').append(key);
                }
                this.writeLine(command.toString());
                List<ShellMemcachedValue> values = new ArrayList<>();
                while (true) {
                    String line = this.readLine();
                    if ("END".equals(line)) {
                        break;
                    }
                    checkErrorLine(line);
                    if (!line.startsWith("VALUE ")) {
                        throw new ShellException("Unexpected response for get: " + line);
                    }
                    String[] parts = line.split(" ");
                    if (parts.length < 4) {
                        throw new ShellException("Malformed VALUE response: " + line);
                    }
                    ShellMemcachedValue value = new ShellMemcachedValue();
                    value.setKey(parts[1]);
                    value.setFlags(Integer.parseInt(parts[2]));
                    int size = Integer.parseInt(parts[3]);
                    if (parts.length >= 5) {
                        value.setCas(Long.parseLong(parts[4]));
                    }
                    value.setValue(this.readData(size));
                    values.add(value);
                }
                return values;
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            } catch (NumberFormatException ex) {
                throw new ShellException("Malformed VALUE response", ex);
            }
        }
    }

    /**
     * 加载键值及其元数据（值、cas、TTL、过期时间）
     *
     * @param key 键
     * @return 键值，不存在返回null
     */
    public ShellMemcachedValue load(String key) {
        ShellMemcachedUtil.validateKey(key);
        ShellMemcachedValue value = this.get(key);
        if (value == null) {
            return null;
        }
        ShellMemcachedKeyItem meta = this.metaGet(key);
        if (meta != null) {
            value.setExpireAt(meta.getExpireAt());
            value.setTtlSeconds(meta.getTtlSeconds());
        } else if (Boolean.FALSE.equals(this.metaSupported)) {
            // 服务端不支持 meta 协议时退化为 metadump 查询
            try {
                List<ShellMemcachedKeyItem> items = this.keyList(0);
                for (ShellMemcachedKeyItem item : items) {
                    if (key.equals(item.getKey())) {
                        value.setExpireAt(item.getExpireAt());
                        value.setTtlSeconds(item.getTtlSeconds());
                        break;
                    }
                }
            } catch (Exception ex) {
                JulLog.warn("memcached load key ttl fallback error", ex);
            }
        }
        return value;
    }

    /**
     * 存储（set）
     *
     * @param key     键
     * @param value   值
     * @param flags   标志位
     * @param exptime 过期时间（秒，0表示永不过期）
     */
    public void set(String key, byte[] value, int flags, int exptime) {
        this.checkWritable();
        String response = this.store("set", key, value, flags, exptime, null);
        if ("STORED".equals(response)) {
            return;
        }
        throw new ShellException("Unexpected response for set: " + response);
    }

    /**
     * 新增（add）
     *
     * @param key     键
     * @param value   值
     * @param flags   标志位
     * @param exptime 过期时间（秒）
     * @return 是否存储成功
     */
    public boolean add(String key, byte[] value, int flags, int exptime) {
        this.checkWritable();
        return "STORED".equals(this.store("add", key, value, flags, exptime, null));
    }

    /**
     * 替换（replace）
     *
     * @param key     键
     * @param value   值
     * @param flags   标志位
     * @param exptime 过期时间（秒）
     * @return 是否存储成功
     */
    public boolean replace(String key, byte[] value, int flags, int exptime) {
        this.checkWritable();
        return "STORED".equals(this.store("replace", key, value, flags, exptime, null));
    }

    /**
     * 追加（append）
     *
     * @param key   键
     * @param value 值
     * @return 是否存储成功
     */
    public boolean append(String key, byte[] value) {
        this.checkWritable();
        return "STORED".equals(this.store("append", key, value, 0, 0, null));
    }

    /**
     * 前置追加（prepend）
     *
     * @param key   键
     * @param value 值
     * @return 是否存储成功
     */
    public boolean prepend(String key, byte[] value) {
        this.checkWritable();
        return "STORED".equals(this.store("prepend", key, value, 0, 0, null));
    }

    /**
     * cas存储
     *
     * @param key     键
     * @param value   值
     * @param flags   标志位
     * @param exptime 过期时间（秒）
     * @param cas     cas值
     * @return 是否存储成功
     */
    public boolean cas(String key, byte[] value, int flags, int exptime, long cas) {
        this.checkWritable();
        return "STORED".equals(this.store("cas", key, value, flags, exptime, cas));
    }

    /**
     * 执行存储类命令
     *
     * @param op      命令
     * @param key     键
     * @param value   值
     * @param flags   标志位
     * @param exptime 过期时间
     * @param cas     cas值（仅cas命令使用）
     * @return 响应行
     */
    private String store(String op, String key, byte[] value, int flags, int exptime, Long cas) {
        ShellMemcachedUtil.validateKey(key);
        if (exptime < 0) {
            throw new ShellException("Expire time must not be negative");
        }
        byte[] data = value == null ? new byte[0] : value;
        if ("cas".equals(op) && (cas == null || cas < 0)) {
            throw new ShellException("CAS value is required");
        }
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                long casValue = cas == null ? -1 : cas;
                StringBuilder header = new StringBuilder(op).append(' ').append(key);
                if ("cas".equals(op)) {
                    header.append(' ').append(flags).append(' ').append(exptime).append(' ').append(data.length).append(' ').append(casValue);
                } else {
                    header.append(' ').append(flags).append(' ').append(exptime).append(' ').append(data.length);
                }
                this.output.write(header.toString().getBytes(StandardCharsets.UTF_8));
                this.output.write(CRLF);
                this.output.write(data);
                this.output.write(CRLF);
                this.output.flush();
                String line = this.readLine();
                checkErrorLine(line);
                return line;
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 删除键
     *
     * @param key 键
     * @return 是否删除成功（键不存在返回false）
     */
    public boolean delete(String key) {
        this.checkWritable();
        ShellMemcachedUtil.validateKey(key);
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine("delete " + key);
                String line = this.readLine();
                checkErrorLine(line);
                if ("DELETED".equals(line)) {
                    return true;
                }
                if ("NOT_FOUND".equals(line)) {
                    return false;
                }
                throw new ShellException("Unexpected response for delete: " + line);
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 自增
     *
     * @param key   键
     * @param delta 增量（无符号64位）
     * @return 新值，键不存在返回null
     */
    public Long incr(String key, long delta) {
        return this.incrDecr("incr", key, delta);
    }

    /**
     * 自减
     *
     * @param key   键
     * @param delta 减量（无符号64位）
     * @return 新值，键不存在返回null
     */
    public Long decr(String key, long delta) {
        return this.incrDecr("decr", key, delta);
    }

    /**
     * 执行incr/decr
     *
     * @param op    命令
     * @param key   键
     * @param delta 数量
     * @return 新值，键不存在返回null
     */
    private Long incrDecr(String op, String key, long delta) {
        this.checkWritable();
        ShellMemcachedUtil.validateKey(key);
        if (delta < 0) {
            throw new ShellException("Delta must not be negative");
        }
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine(op + " " + key + " " + Long.toUnsignedString(delta));
                String line = this.readLine();
                checkErrorLine(line);
                if ("NOT_FOUND".equals(line)) {
                    return null;
                }
                try {
                    return Long.parseLong(line);
                } catch (NumberFormatException ex) {
                    throw new ShellException("Unexpected response for " + op + ": " + line);
                }
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 更新过期时间
     *
     * @param key     键
     * @param exptime 过期时间（秒，0表示永不过期）
     * @return 是否更新成功（键不存在返回false）
     */
    public boolean touch(String key, int exptime) {
        this.checkWritable();
        ShellMemcachedUtil.validateKey(key);
        if (exptime < 0) {
            throw new ShellException("Expire time must not be negative");
        }
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine("touch " + key + " " + exptime);
                String line = this.readLine();
                checkErrorLine(line);
                if ("TOUCHED".equals(line)) {
                    return true;
                }
                if ("NOT_FOUND".equals(line)) {
                    return false;
                }
                throw new ShellException("Unexpected response for touch: " + line);
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 清空全部数据
     *
     * @param delay 延迟秒数（0表示立即）
     * @return 是否成功
     */
    public boolean flushAll(int delay) {
        this.checkWritable();
        if (delay < 0) {
            throw new ShellException("Delay must not be negative");
        }
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine(delay > 0 ? "flush_all " + delay : "flush_all");
                String line = this.readLine();
                checkErrorLine(line);
                if ("OK".equals(line)) {
                    return true;
                }
                throw new ShellException("Unexpected response for flush_all: " + line);
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 设置日志级别
     *
     * @param level 级别
     */
    public void verbosity(int level) {
        this.checkWritable();
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine("verbosity " + level);
                String line = this.readLine();
                checkErrorLine(line);
                if (!"OK".equals(line)) {
                    throw new ShellException("Unexpected response for verbosity: " + line);
                }
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 获取单键元数据（优先 meta 协议 mg，服务端不支持时返回null）
     *
     * @param key 键
     * @return 键元数据，键不存在或服务端不支持返回null
     */
    public ShellMemcachedKeyItem metaGet(String key) {
        ShellMemcachedUtil.validateKey(key);
        if (Boolean.FALSE.equals(this.metaSupported)) {
            return null;
        }
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine("mg " + key + " s t f c l h");
                String line = this.readLine();
                if ("EN".equals(line)) {
                    this.metaSupported = true;
                    return null;
                }
                if (ShellMemcachedUtil.isErrorLine(line)) {
                    if ("ERROR".equals(line)) {
                        // 旧版本服务端不支持 meta 协议
                        this.metaSupported = false;
                        return null;
                    }
                    throw new ShellException(line);
                }
                if (!line.startsWith("HD ")) {
                    throw new ShellException("Unexpected response for mg: " + line);
                }
                long now = System.currentTimeMillis();
                ShellMemcachedKeyItem item = new ShellMemcachedKeyItem();
                item.setKey(key);
                for (String token : line.substring(3).trim().split(" ")) {
                    if (token.isEmpty()) {
                        continue;
                    }
                    String value = token.substring(1);
                    switch (token.charAt(0)) {
                        case 's' -> item.setSize(Long.parseLong(value));
                        case 't' -> {
                            long ttl = Long.parseLong(value);
                            item.setTtlSeconds(ttl);
                            if (ttl >= 0) {
                                item.setExpireAt(now + ttl * 1000);
                            }
                        }
                        case 'f' -> item.setFlags(Integer.parseInt(value));
                        case 'c' -> item.setCas(Long.parseLong(value));
                        case 'l' -> {
                            long ago = Long.parseLong(value);
                            item.setLastAccessAt(ago >= 0 ? now - ago * 1000 : -1);
                        }
                        case 'h' -> item.setFetched("1".equals(value));
                        default -> item.getExtras().put(token.substring(0, 1), value);
                    }
                }
                if (item.getTtlSeconds() == null) {
                    item.setTtlSeconds(-1L);
                }
                this.metaSupported = true;
                return item;
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            } catch (NumberFormatException ex) {
                throw new ShellException("Malformed mg response", ex);
            }
        }
    }

    /**
     * 获取键剩余存活时间
     *
     * @param key 键
     * @return 剩余秒数（-1表示永不过期，null表示键不存在或无法确定）
     */
    public Long ttl(String key) {
        ShellMemcachedValue value = this.get(key);
        if (value == null) {
            return null;
        }
        ShellMemcachedKeyItem meta = this.metaGet(key);
        if (meta != null) {
            return meta.getTtlSeconds() == null ? -1L : meta.getTtlSeconds();
        }
        if (Boolean.FALSE.equals(this.metaSupported)) {
            try {
                for (ShellMemcachedKeyItem item : this.keyList(0)) {
                    if (key.equals(item.getKey())) {
                        return item.getTtlSeconds() == null ? -1L : item.getTtlSeconds();
                    }
                }
            } catch (Exception ex) {
                JulLog.warn("memcached ttl fallback error", ex);
            }
        }
        return -1L;
    }

    /* ==================== 键空间枚举 ==================== */

    /**
     * 枚举键列表
     * <p>优先使用 lru_crawler metadump all，不支持或失败时退化为 stats items + stats cachedump</p>
     *
     * @param limit 最大数量（&lt;=0 表示不限制）
     * @return 键元数据列表
     */
    public List<ShellMemcachedKeyItem> keyList(int limit) {
        try {
            return this.metaDump(limit);
        } catch (Exception ex) {
            JulLog.warn("memcached metadump unavailable, fallback to cachedump: {}", ex.getMessage());
            try {
                return this.cachedump(limit);
            } catch (Exception fallbackEx) {
                throw new ShellException(fallbackEx.getMessage(), fallbackEx);
            }
        }
    }

    /**
     * 使用 lru_crawler metadump all 枚举键
     *
     * @param limit 最大数量
     * @return 键列表
     */
    private List<ShellMemcachedKeyItem> metaDump(int limit) {
        synchronized (this.lock) {
            this.ensureOpen();
            try {
                this.writeLine("lru_crawler metadump all");
                long now = System.currentTimeMillis();
                Map<String, ShellMemcachedKeyItem> items = new LinkedHashMap<>();
                boolean firstLine = true;
                while (true) {
                    String line = this.readLine();
                    if ("END".equals(line)) {
                        break;
                    }
                    if (ShellMemcachedUtil.isErrorLine(line) || line.startsWith("BUSY")) {
                        throw new ShellException(line);
                    }
                    // lru_crawler metadump 首行会回复 OK，随后逐行输出 key=... 元数据
                    if ("OK".equals(line)) {
                        firstLine = false;
                        continue;
                    }
                    if (line.startsWith("key=")) {
                        ShellMemcachedKeyItem item = ShellMemcachedUtil.parseMetaDumpLine(line, now);
                        if (item != null && (limit <= 0 || items.size() < limit) && !items.containsKey(item.getKey())) {
                            items.put(item.getKey(), item);
                        }
                    } else if (firstLine) {
                        throw new ShellException(line);
                    }
                    firstLine = false;
                }
                return this.sortKeys(items);
            } catch (IOException ex) {
                throw new ShellException(ex.getMessage(), ex);
            }
        }
    }

    /**
     * 使用 stats cachedump 枚举键（旧版本兼容路径）
     *
     * @param limit 最大数量
     * @return 键列表
     */
    private List<ShellMemcachedKeyItem> cachedump(int limit) {
        Map<String, String> itemsStats = this.stats("items");
        List<Integer> slabs = new ArrayList<>();
        for (String name : itemsStats.keySet()) {
            if (name.startsWith("items:") && name.endsWith(":number")) {
                String slab = name.substring("items:".length(), name.length() - ":number".length());
                try {
                    slabs.add(Integer.parseInt(slab));
                } catch (NumberFormatException ignore) {
                }
            }
        }
        slabs.sort(Integer::compareTo);
        Map<String, ShellMemcachedKeyItem> items = new LinkedHashMap<>();
        long now = System.currentTimeMillis();
        try {
            synchronized (this.lock) {
                for (Integer slab : slabs) {
                    if (limit > 0 && items.size() >= limit) {
                        break;
                    }
                    this.ensureOpen();
                    int slabLimit = limit > 0 ? Math.max(limit - items.size(), 1) : 0;
                    this.writeLine("stats cachedump " + slab + " " + slabLimit);
                    while (true) {
                        String line = this.readLine();
                        if ("END".equals(line)) {
                            break;
                        }
                        if (ShellMemcachedUtil.isErrorLine(line)) {
                            // 部分版本禁用 cachedump，跳过该 slab
                            break;
                        }
                        ShellMemcachedKeyItem item = ShellMemcachedUtil.parseCachedumpLine(line, now);
                        if (item != null && (limit <= 0 || items.size() < limit) && !items.containsKey(item.getKey())) {
                            item.setCls(slab);
                            items.put(item.getKey(), item);
                        }
                    }
                }
            }
        } catch (IOException ex) {
            throw new ShellException("Unable to enumerate memcached keys: " + ex.getMessage(), ex);
        }
        if (items.isEmpty() && slabs.isEmpty()) {
            throw new ShellException("Unable to enumerate memcached keys");
        }
        return this.sortKeys(items);
    }

    /**
     * 按键名排序
     *
     * @param items 键映射
     * @return 排序后的键列表
     */
    private List<ShellMemcachedKeyItem> sortKeys(Map<String, ShellMemcachedKeyItem> items) {
        List<ShellMemcachedKeyItem> list = new ArrayList<>(items.values());
        list.sort((a, b) -> CharSequence.compare(a.getKey() == null ? "" : a.getKey(), b.getKey() == null ? "" : b.getKey()));
        return list;
    }

    /**
     * 服务端是否支持 meta 协议（null表示尚未探测）
     *
     * @return 结果
     */
    public Boolean getMetaSupported() {
        return metaSupported;
    }
}
