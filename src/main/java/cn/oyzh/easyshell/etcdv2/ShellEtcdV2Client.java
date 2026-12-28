package cn.oyzh.easyshell.etcdv2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHistoryResult;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMetrics;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdPermission;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.etcd.v2.EtcdV2Client;
import cn.oyzh.etcd.v2.model.EtcdV2Exception;
import cn.oyzh.etcd.v2.model.EtcdV2Member;
import cn.oyzh.etcd.v2.model.EtcdV2Node;
import cn.oyzh.etcd.v2.model.EtcdV2Role;
import cn.oyzh.etcd.v2.model.EtcdV2SelfStats;
import cn.oyzh.etcd.v2.model.EtcdV2User;
import cn.oyzh.etcd.v2.model.EtcdV2Version;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * etcd v2 客户端适配（基于 JDK HttpClient）
 *
 * <p>etcd v2 没有原生租约对象与逐键 MVCC 历史：TTL 按单键生效，这里使用本地合成的租约 ID
 * 映射到具体键与 TTL；历史版本返回空结果并由界面隐藏入口。</p>
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellEtcdV2Client implements ShellEtcdClient {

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
            (observable, oldValue, newValue) -> ShellEtcdClient.super.onStateChanged(newValue);

    /**
     * etcd v2 HTTP客户端
     */
    private volatile EtcdV2Client client;

    /**
     * 端点地址（实际连接地址，可能是跳板机/代理隧道的本地回环地址）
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
     * 服务端版本（连接探测时读取）
     */
    private volatile String serverVersion;

    /**
     * 租约相关锁
     */
    private final Object leaseLock = new Object();

    /**
     * 本地合成租约 ID 生成器
     */
    private final AtomicLong leaseSequence = new AtomicLong();

    /**
     * 已授予但尚未绑定到键的租约 TTL
     */
    private final Map<String, Long> pendingLeaseTtls = new LinkedHashMap<>();

    /**
     * 租约 ID 到键的映射
     */
    private final Map<String, String> leaseKeys = new LinkedHashMap<>();

    /**
     * 键到租约 ID 的映射
     */
    private final Map<String, String> keyLeases = new LinkedHashMap<>();

    /**
     * 租约 ID 到授予时 TTL 的映射
     */
    private final Map<String, Long> leaseGrantedTtls = new LinkedHashMap<>();

    /**
     * 构造etcd v2客户端
     *
     * @param shellConnect 连接
     */
    public ShellEtcdV2Client(ShellConnect shellConnect) {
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
            EtcdV2Client newClient = new EtcdV2Client(this.endpoint,
                    this.shellConnect.getUser(), this.shellConnect.getPassword(),
                    timeout, (int) this.executeTimeout(), this.shellConnect.isSSLMode());
            this.client = newClient;
            // 探测连通性并读取服务端版本
            EtcdV2Version version = newClient.version();
            this.serverVersion = version == null ? null : version.getServerVersion();
            // 读取自身状态确认 v2 API 可用
            newClient.statsSelf();
            this.verifyCredentials(newClient);
            JulLog.info("etcdv2 client connected, endpoint: {}, version: {}", this.endpoint, this.serverVersion);
            this.setState(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Exception ex) {
            this.closeInner();
            if (this.state.get() != ShellConnState.FAILED) {
                this.setState(ShellConnState.FAILED);
            }
            JulLog.warn("etcdv2 client start error", ex);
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
        EtcdV2Client current = this.client;
        this.client = null;
        if (current != null) {
            try {
                current.close();
            } catch (Exception ex) {
                JulLog.warn("etcdv2 client close error", ex);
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
        synchronized (this.leaseLock) {
            this.pendingLeaseTtls.clear();
            this.leaseKeys.clear();
            this.keyLeases.clear();
            this.leaseGrantedTtls.clear();
        }
    }

    /**
     * 校验凭据（root 用户可直接通过用户列表接口验证；受限普通用户无法列出用户，
     * 其凭据由后续按键权限请求校验）
     *
     * @param newClient 新建客户端
     */
    private void verifyCredentials(EtcdV2Client newClient) {
        String user = this.shellConnect.getUser();
        if (StringUtil.isBlank(user)) {
            return;
        }
        try {
            newClient.userNames();
        } catch (EtcdV2Exception ex) {
            int status = ex.getStatusCode();
            if (status == 401 || status == 403 || ex.getErrorCode() == 110) {
                if (ShellEtcdRole.ROOT.equals(user)) {
                    throw new ShellException("etcd v2 authentication failed: invalid username or password", ex);
                }
                return;
            }
            throw ex;
        }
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
                    throw new ShellException("Unable to start etcdv2 proxy tunnel: " + ShellEtcdV2Client.message(ex), ex);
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
     * @return etcd v2客户端
     */
    private EtcdV2Client requireClient() {
        EtcdV2Client current = this.client;
        if (current == null) {
            throw new ShellException("etcdv2 client is not connected");
        }
        return current;
    }

    @Override
    public ShellEtcdVersion version() {
        EtcdV2Client current = this.requireClient();
        EtcdV2Version version = current.version();
        return ShellEtcdVersion.of(version.getServerVersion(), version.getClusterVersion());
    }

    @Override
    public ShellEtcdMetrics metrics() {
        if (!this.isConnected() || this.client == null) {
            return null;
        }
        try {
            String body = this.client.metrics();
            if (StringUtil.isBlank(body)) {
                return null;
            }
            ShellEtcdMetrics metrics = ShellEtcdMetrics.from(body);
            return metrics.isAvailable() ? metrics : null;
        } catch (Exception ex) {
            JulLog.debug("etcdv2 metrics parse failed: {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public ShellEtcdStatus status() {
        EtcdV2Client current = this.requireClient();
        EtcdV2SelfStats stats = current.statsSelf();
        EtcdV2Version version = current.version();
        String server = version.getServerVersion();
        if (StringUtil.isBlank(server)) {
            server = this.serverVersion;
        }
        long raftIndex = current.lastRaftIndex();
        long raftTerm = current.lastRaftTerm();
        // stats/self 与 version 接口不返回集群ID与索引头，通过一次轻量键请求补齐
        try {
            current.get("/", false);
            raftIndex = current.lastRaftIndex();
            raftTerm = current.lastRaftTerm();
        } catch (Exception ignored) {
            // 无根键读取权限时保留已有元数据
        }
        ShellEtcdHeader header = ShellEtcdHeader.of(current.lastClusterId(), stats.getId(), current.lastIndex(), raftTerm);
        return ShellEtcdStatus.of(header, server, 0, 0, stats.getLeader(),
                raftIndex, raftTerm, raftIndex, false);
    }

    @Override
    public List<ShellEtcdMember> members() {
        EtcdV2Client current = this.requireClient();
        List<EtcdV2Member> members = current.members();
        List<ShellEtcdMember> result = new ArrayList<>(members.size());
        for (EtcdV2Member member : members) {
            result.add(ShellEtcdMember.of(member.getId(), member.getName(),
                    member.getPeerURLs(), member.getClientURLs(), false));
        }
        return result;
    }

    @Override
    public List<ShellEtcdAlarm> alarms() {
        // etcd v2 没有告警管理接口
        return new ArrayList<>();
    }

    @Override
    public boolean authEnabled() {
        EtcdV2Client current = this.requireClient();
        try {
            return current.authEnabled();
        } catch (EtcdV2Exception ex) {
            int status = ex.getStatusCode();
            String message = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();
            if (status == 401 || status == 403 || message.contains("auth")
                    || message.contains("user name is empty")) {
                return true;
            }
            throw ex;
        }
    }

    @Override
    public void authEnable() {
        this.checkWritable();
        this.requireClient().authEnable();
    }

    @Override
    public void authDisable() {
        this.checkWritable();
        this.requireClient().authDisable();
    }

    @Override
    public List<String> userNames() {
        return this.requireClient().userNames();
    }

    @Override
    public ShellEtcdUser user(String name) {
        EtcdV2User user = this.requireClient().user(name);
        return user == null ? null : ShellEtcdUser.of(user.getName(), user.getRoles());
    }

    @Override
    public List<ShellEtcdUser> users() {
        List<EtcdV2User> users = this.requireClient().users();
        List<ShellEtcdUser> result = new ArrayList<>(users.size());
        for (EtcdV2User user : users) {
            if (user != null) {
                result.add(ShellEtcdUser.of(user.getName(), user.getRoles()));
            }
        }
        return result;
    }

    @Override
    public void userAdd(String user, String password) {
        this.checkWritable();
        this.requireClient().userAdd(user, password);
    }

    @Override
    public void userDelete(String user) {
        this.checkWritable();
        this.requireClient().userDelete(user);
    }

    @Override
    public void userChangePassword(String user, String password) {
        this.checkWritable();
        this.requireClient().userChangePassword(user, password);
    }

    @Override
    public void userGrantRole(String user, String role) {
        this.checkWritable();
        this.requireClient().userGrantRole(user, role);
    }

    @Override
    public void userRevokeRole(String user, String role) {
        this.checkWritable();
        this.requireClient().userRevokeRole(user, role);
    }

    @Override
    public List<String> roleNames() {
        return this.requireClient().roleNames();
    }

    @Override
    public ShellEtcdRole role(String name) {
        if (ShellEtcdRole.isRoot(name)) {
            return ShellEtcdRole.root();
        }
        EtcdV2Role role = this.requireClient().role(name);
        return role == null ? null : ShellEtcdRole.of(name, toPermissions(role));
    }

    @Override
    public List<ShellEtcdRole> roles() {
        List<ShellEtcdRole> roles = new ArrayList<>();
        roles.add(ShellEtcdRole.root());
        for (String name : this.roleNames()) {
            if (ShellEtcdRole.isRoot(name)) {
                continue;
            }
            ShellEtcdRole role = this.role(name);
            if (role != null) {
                roles.add(role);
            }
        }
        return roles;
    }

    @Override
    public void roleAdd(String role) {
        this.checkWritable();
        this.requireClient().roleAdd(role);
    }

    @Override
    public void roleDelete(String role) {
        this.checkWritable();
        this.requireClient().roleDelete(role);
    }

    @Override
    public void roleGrantPermission(String role, String key, boolean prefix, String permType) {
        byte[] keyBytes = ShellEtcdUtil.bytes(key);
        byte[] rangeEnd = prefix ? ShellEtcdUtil.prefixEnd(keyBytes) : new byte[0];
        this.roleGrantPermission(role, keyBytes, rangeEnd, permType);
    }

    @Override
    public void roleGrantPermission(String role, byte[] key, byte[] rangeEnd, String permType) {
        this.checkWritable();
        String type = ShellEtcdPermission.normalizeType(permType);
        if (type == null) {
            throw new ShellException("Invalid permission type: " + permType);
        }
        String pattern = patternFromRange(key, rangeEnd);
        List<String> read = new ArrayList<>();
        List<String> write = new ArrayList<>();
        if (ShellEtcdPermission.READ.equals(type) || ShellEtcdPermission.READWRITE.equals(type)) {
            read.add(pattern);
        }
        if (ShellEtcdPermission.WRITE.equals(type) || ShellEtcdPermission.READWRITE.equals(type)) {
            write.add(pattern);
        }
        this.requireClient().roleGrant(role, read, write);
    }

    @Override
    public void roleRevokePermission(String role, byte[] key, byte[] rangeEnd) {
        this.checkWritable();
        String pattern = patternFromRange(key, rangeEnd);
        EtcdV2Client current = this.requireClient();
        EtcdV2Role currentRole = current.role(role);
        List<String> read = new ArrayList<>();
        List<String> write = new ArrayList<>();
        if (currentRole != null) {
            read.addAll(matchingPatterns(currentRole.getReadPatterns(), pattern));
            write.addAll(matchingPatterns(currentRole.getWritePatterns(), pattern));
        }
        if (read.isEmpty() && write.isEmpty()) {
            read.add(pattern);
            write.add(pattern);
        }
        current.roleRevoke(role, read, write);
    }

    @Override
    public List<ShellEtcdKV> keys(String prefix) {
        EtcdV2Client current = this.requireClient();
        return this.listKeys(current, prefix);
    }

    @Override
    public List<ShellEtcdKV> entries(String prefix, int limit) {
        List<ShellEtcdKV> kvs = this.keys(prefix);
        if (limit > 0 && kvs.size() > limit) {
            return new ArrayList<>(kvs.subList(0, limit));
        }
        return kvs;
    }

    @Override
    public String endpoint() {
        return this.endpoint;
    }

    @Override
    public long count(String prefix) {
        return this.keys(prefix).size();
    }

    @Override
    public ShellEtcdKV get(String key) {
        EtcdV2Client current = this.requireClient();
        EtcdV2Node node = current.get(key, false);
        if (node == null || node.isDir()) {
            return null;
        }
        return this.toKV(node);
    }

    @Override
    public ShellEtcdHistoryResult keyHistory(String key) {
        // etcd v2 没有逐键 MVCC 历史
        return new ShellEtcdHistoryResult(new ArrayList<>(), false, 0);
    }

    @Override
    public ShellEtcdHeader put(String key, byte[] value, String leaseId) {
        this.checkWritable();
        EtcdV2Client current = this.requireClient();
        String valueText = value == null ? "" : new String(value, StandardCharsets.UTF_8);
        EtcdV2Node existing = current.get(key, false);
        boolean exists = existing != null && !existing.isDir();
        boolean leaseRequested = StringUtil.isNotBlank(leaseId) && !"0".equals(leaseId);
        Integer ttl = null;
        boolean pending = false;
        if (leaseRequested) {
            synchronized (this.leaseLock) {
                Long pendingTtl = this.pendingLeaseTtls.get(leaseId);
                if (pendingTtl != null) {
                    ttl = pendingTtl.intValue();
                    pending = true;
                } else {
                    Long granted = this.leaseGrantedTtls.get(leaseId);
                    boolean bound = this.leaseKeys.containsKey(leaseId);
                    if (!bound && granted == null) {
                        throw new ShellException("Invalid lease ID: " + leaseId);
                    }
                    Long currentTtl = exists ? existing.getTtl() : null;
                    if (bound && currentTtl != null && currentTtl > 0) {
                        ttl = currentTtl.intValue();
                    } else if (granted != null && granted > 0) {
                        ttl = granted.intValue();
                    } else if (currentTtl != null && currentTtl > 0) {
                        ttl = currentTtl.intValue();
                    } else {
                        throw new ShellException("Invalid lease ID: " + leaseId);
                    }
                }
            }
        }
        if (leaseRequested) {
            if (exists) {
                current.setExisting(key, valueText, ttl);
            } else {
                current.put(key, valueText, ttl);
            }
        } else if (exists) {
            current.setExisting(key, valueText, null);
        } else {
            current.put(key, valueText, null);
        }
        if (leaseRequested) {
            String leaseKey = normalizeKey(key);
            synchronized (this.leaseLock) {
                Long pendingTtl = this.pendingLeaseTtls.remove(leaseId);
                if (pendingTtl != null) {
                    this.leaseGrantedTtls.put(leaseId, pendingTtl);
                }
                String oldLease = this.keyLeases.put(leaseKey, leaseId);
                if (oldLease != null && !oldLease.equals(leaseId)) {
                    this.leaseKeys.remove(oldLease);
                    this.leaseGrantedTtls.remove(oldLease);
                    this.pendingLeaseTtls.remove(oldLease);
                }
                this.leaseKeys.put(leaseId, leaseKey);
                if (ttl != null && ttl > 0 && !this.leaseGrantedTtls.containsKey(leaseId)) {
                    this.leaseGrantedTtls.put(leaseId, ttl.longValue());
                }
            }
        } else {
            this.cleanupKeyLease(key);
        }
        return ShellEtcdHeader.of(null, null, current.lastIndex(), current.lastRaftTerm());
    }

    @Override
    public long delete(String key) {
        this.checkWritable();
        EtcdV2Client current = this.requireClient();
        try {
            current.delete(key, false, false);
            this.cleanupKeyLease(key);
            return 1;
        } catch (EtcdV2Exception ex) {
            if (ex.getErrorCode() == 100 || ex.getStatusCode() == 404) {
                this.cleanupKeyLease(key);
                return 0;
            }
            throw ex;
        }
    }

    @Override
    public long deletePrefix(String prefix) {
        this.checkWritable();
        EtcdV2Client current = this.requireClient();
        List<ShellEtcdKV> kvs = this.listKeys(current, prefix);
        long deleted = 0;
        for (ShellEtcdKV kv : kvs) {
            String key = kv.keyText();
            try {
                current.delete(key, false, false);
                deleted++;
                this.cleanupKeyLease(key);
            } catch (EtcdV2Exception ex) {
                if (ex.getErrorCode() == 100 || ex.getStatusCode() == 404) {
                    this.cleanupKeyLease(key);
                    continue;
                }
                throw ex;
            }
        }
        return deleted;
    }

    @Override
    public ShellEtcdLease grantLease(long ttl) {
        this.checkWritable();
        this.requireClient();
        if (ttl <= 0) {
            throw new ShellException("Lease TTL must be greater than 0");
        }
        String leaseId;
        synchronized (this.leaseLock) {
            leaseId = String.valueOf(this.leaseSequence.incrementAndGet());
            this.pendingLeaseTtls.put(leaseId, ttl);
            this.leaseGrantedTtls.put(leaseId, ttl);
        }
        return ShellEtcdLease.of(leaseId, ttl, ttl, new ArrayList<>());
    }

    @Override
    public void revokeLease(String leaseId) {
        this.checkWritable();
        EtcdV2Client current = this.requireClient();
        String key = null;
        boolean pending = false;
        synchronized (this.leaseLock) {
            if (this.pendingLeaseTtls.containsKey(leaseId)) {
                pending = true;
                this.pendingLeaseTtls.remove(leaseId);
                this.leaseGrantedTtls.remove(leaseId);
            } else {
                key = this.leaseKeys.get(leaseId);
            }
        }
        if (pending) {
            return;
        }
        if (key == null) {
            throw new ShellException("Invalid lease ID: " + leaseId);
        }
        try {
            current.delete(key, false, false);
        } catch (EtcdV2Exception ex) {
            if (ex.getErrorCode() != 100 && ex.getStatusCode() != 404) {
                throw ex;
            }
        } finally {
            synchronized (this.leaseLock) {
                this.leaseKeys.remove(leaseId);
                this.keyLeases.remove(key, leaseId);
                this.leaseGrantedTtls.remove(leaseId);
            }
        }
    }

    @Override
    public ShellEtcdLease timeToLive(String leaseId, boolean keys) {
        EtcdV2Client current = this.requireClient();
        Long pendingTtl;
        String key;
        synchronized (this.leaseLock) {
            pendingTtl = this.pendingLeaseTtls.get(leaseId);
            key = this.leaseKeys.get(leaseId);
        }
        if (pendingTtl != null) {
            return ShellEtcdLease.of(leaseId, pendingTtl, pendingTtl, new ArrayList<>());
        }
        if (key == null) {
            if (StringUtil.isBlank(leaseId) || !leaseId.chars().allMatch(Character::isDigit)) {
                throw new ShellException("Invalid lease ID: " + leaseId);
            }
            return ShellEtcdLease.of(leaseId, -1, 0, new ArrayList<>());
        }
        EtcdV2Node node = current.get(key, false);
        if (node == null || node.isDir()) {
            this.cleanupKeyLease(key);
            return ShellEtcdLease.of(leaseId, -1, 0, new ArrayList<>());
        }
        long ttl = node.getTtl() == null ? -1 : node.getTtl();
        long granted;
        synchronized (this.leaseLock) {
            Long value = this.leaseGrantedTtls.get(leaseId);
            granted = value == null ? Math.max(ttl, 0) : value;
        }
        List<String> attached = new ArrayList<>();
        if (keys && ttl > 0) {
            attached.add(key);
        }
        return ShellEtcdLease.of(leaseId, ttl, granted, attached);
    }

    @Override
    public ShellEtcdLease keepAlive(String leaseId) {
        this.checkWritable();
        EtcdV2Client current = this.requireClient();
        Long pendingTtl;
        String key;
        long granted;
        synchronized (this.leaseLock) {
            pendingTtl = this.pendingLeaseTtls.get(leaseId);
            key = this.leaseKeys.get(leaseId);
            granted = this.leaseGrantedTtls.getOrDefault(leaseId, 0L);
        }
        if (pendingTtl != null) {
            return ShellEtcdLease.of(leaseId, pendingTtl, pendingTtl, new ArrayList<>());
        }
        if (key == null) {
            throw new ShellException("Invalid lease ID: " + leaseId);
        }
        if (granted <= 0) {
            EtcdV2Node node = current.get(key, false);
            if (node != null && node.getTtl() != null && node.getTtl() > 0) {
                granted = node.getTtl();
            }
        }
        if (granted <= 0) {
            throw new ShellException("Invalid lease TTL for lease ID: " + leaseId);
        }
        current.refreshTtl(key, (int) granted);
        return ShellEtcdLease.of(leaseId, granted, granted, new ArrayList<>());
    }

    @Override
    public boolean supportsHistory() {
        return false;
    }

    /**
     * 扫描键列表
     *
     * @param current 客户端
     * @param prefix  前缀
     * @return 键列表
     */
    private List<ShellEtcdKV> listKeys(EtcdV2Client current, String prefix) {
        List<ShellEtcdKV> result = new ArrayList<>();
        EtcdV2Node root = current.get("/", true);
        if (root != null) {
            this.collectKeys(root, prefix, result);
        }
        result.sort(Comparator.comparing(ShellEtcdKV::keyText));
        return result;
    }

    /**
     * 递归收集非目录键
     *
     * @param node   节点
     * @param prefix 前缀
     * @param result 结果列表
     */
    private void collectKeys(EtcdV2Node node, String prefix, List<ShellEtcdKV> result) {
        if (node == null) {
            return;
        }
        if (node.isDir()) {
            for (EtcdV2Node child : node.getNodes()) {
                this.collectKeys(child, prefix, result);
            }
            return;
        }
        String key = node.getKey();
        if (key == null) {
            return;
        }
        // 节点原始键带前导 "/"，前缀比较前同样补齐前导 "/"
        String rawPrefix = StringUtil.isEmpty(prefix) ? "" : (prefix.startsWith("/") ? prefix : "/" + prefix);
        if (StringUtil.isNotEmpty(rawPrefix) && !key.startsWith(rawPrefix)) {
            return;
        }
        result.add(this.toKV(node));
    }

    /**
     * 转换节点为键值对象
     *
     * @param node 节点
     * @return 键值对象
     */
    private ShellEtcdKV toKV(EtcdV2Node node) {
        // v2 以路径形式存储键（服务端返回的键总带前导 "/"），对外统一去掉前导 "/" 以对齐 v3 键显示
        String key = normalizeKey(node.getKey());
        String value = node.getValue();
        String lease = null;
        Long ttl = node.getTtl();
        if (ttl != null && ttl > 0) {
            lease = this.bindExistingLease(key, ttl);
        }
        return ShellEtcdKV.of(ShellEtcdUtil.bytes(key),
                value == null ? new byte[0] : ShellEtcdUtil.bytes(value),
                node.getCreatedIndex(), node.getModifiedIndex(), 1L, lease);
    }

    /**
     * 归一化对外键名（去掉 v2 路径键的前导 "/"）
     *
     * @param key 原始键名
     * @return 归一化键名
     */
    private static String normalizeKey(String key) {
        if (key == null) {
            return "";
        }
        int index = 0;
        while (index < key.length() && key.charAt(index) == '/') {
            index++;
        }
        return key.substring(index);
    }

    /**
     * 为已存在的 TTL 键绑定本地合成租约
     *
     * @param key 键
     * @param ttl 当前 TTL
     * @return 租约 ID
     */
    private String bindExistingLease(String key, long ttl) {
        key = normalizeKey(key);
        synchronized (this.leaseLock) {
            String leaseId = this.keyLeases.get(key);
            if (leaseId == null) {
                leaseId = String.valueOf(this.leaseSequence.incrementAndGet());
                this.keyLeases.put(key, leaseId);
                this.leaseKeys.put(leaseId, key);
                this.leaseGrantedTtls.put(leaseId, ttl);
            } else if (!this.leaseGrantedTtls.containsKey(leaseId)) {
                this.leaseGrantedTtls.put(leaseId, ttl);
            }
            return leaseId;
        }
    }

    /**
     * 清理键关联的租约映射
     *
     * @param key 键
     */
    private void cleanupKeyLease(String key) {
        key = normalizeKey(key);
        synchronized (this.leaseLock) {
            String leaseId = this.keyLeases.remove(key);
            if (leaseId != null) {
                this.leaseKeys.remove(leaseId);
                this.leaseGrantedTtls.remove(leaseId);
                this.pendingLeaseTtls.remove(leaseId);
            }
        }
    }

    /**
     * 转换角色权限为界面权限列表
     *
     * @param role etcd v2 角色
     * @return 权限列表
     */
    private static List<ShellEtcdPermission> toPermissions(EtcdV2Role role) {
        Map<String, String> patterns = new LinkedHashMap<>();
        for (String pattern : role.getReadPatterns()) {
            if (pattern != null) {
                patterns.put(pattern, ShellEtcdPermission.READ);
            }
        }
        for (String pattern : role.getWritePatterns()) {
            if (pattern == null) {
                continue;
            }
            String existing = patterns.get(pattern);
            if (existing == null) {
                patterns.put(pattern, ShellEtcdPermission.WRITE);
            } else if (ShellEtcdPermission.READ.equals(existing)) {
                patterns.put(pattern, ShellEtcdPermission.READWRITE);
            }
        }
        List<ShellEtcdPermission> permissions = new ArrayList<>(patterns.size());
        for (Map.Entry<String, String> entry : patterns.entrySet()) {
            String pattern = entry.getKey();
            if (isAllPattern(pattern)) {
                permissions.add(ShellEtcdPermission.of(entry.getValue(), new byte[]{0}, new byte[]{0}));
            } else if (pattern.endsWith("*")) {
                String prefix = pattern.substring(0, pattern.length() - 1);
                byte[] keyBytes = ShellEtcdUtil.bytes(prefix);
                byte[] rangeEnd = keyBytes.length == 0 ? new byte[]{0} : ShellEtcdUtil.prefixEnd(keyBytes);
                permissions.add(ShellEtcdPermission.of(entry.getValue(), keyBytes, rangeEnd));
            } else {
                permissions.add(ShellEtcdPermission.of(entry.getValue(),
                        ShellEtcdUtil.bytes(pattern), new byte[0]));
            }
        }
        return permissions;
    }

    /**
     * 转换键范围权限为 etcd v2 权限模式
     *
     * @param key      键
     * @param rangeEnd 范围结束值
     * @return 权限模式
     */
    private static String patternFromRange(byte[] key, byte[] rangeEnd) {
        byte[] keyBytes = key == null ? new byte[0] : key;
        byte[] endBytes = rangeEnd == null ? new byte[0] : rangeEnd;
        if (keyBytes.length == 1 && keyBytes[0] == 0 && endBytes.length == 1 && endBytes[0] == 0) {
            return "/*";
        }
        String keyText = new String(keyBytes, StandardCharsets.UTF_8);
        if (endBytes.length == 0) {
            return keyText;
        }
        if (Arrays.equals(ShellEtcdUtil.prefixEnd(keyBytes), endBytes)) {
            return keyText + "*";
        }
        return keyText + "*";
    }

    /**
     * 是否为全部键模式
     *
     * @param pattern 权限模式
     * @return 结果
     */
    private static boolean isAllPattern(String pattern) {
        return "*".equals(pattern) || "/*".equals(pattern);
    }

    /**
     * 找出角色中与目标模式等价的权限模式
     *
     * @param patterns 角色权限模式列表
     * @param target   目标模式
     * @return 匹配的模式列表
     */
    private static List<String> matchingPatterns(List<String> patterns, String target) {
        List<String> matches = new ArrayList<>();
        if (patterns == null) {
            return matches;
        }
        boolean all = isAllPattern(target);
        for (String pattern : patterns) {
            if (pattern == null) {
                continue;
            }
            if (all ? isAllPattern(pattern) : target.equals(pattern)) {
                matches.add(pattern);
            }
        }
        return matches;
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