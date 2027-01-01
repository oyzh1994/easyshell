package cn.oyzh.easyshell.dragonfly;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflyInfoProp;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.exception.dragonfly.ShellDragonflyClusterOperationException;
import cn.oyzh.easyshell.exception.dragonfly.ShellDragonflySentinelOperationException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryParam;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryResult;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandBuilder;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandDescriptor;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyCommandRegistry;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyVersionUtil;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import redis.clients.jedis.BuilderFactory;
import redis.clients.jedis.ClusterPipeline;
import redis.clients.jedis.CommandArguments;
import redis.clients.jedis.CommandObject;
import redis.clients.jedis.CommandObjects;
import redis.clients.jedis.Connection;
import redis.clients.jedis.ConnectionFactory;
import redis.clients.jedis.ConnectionPool;
import redis.clients.jedis.ConnectionPoolConfig;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.GeoCoordinate;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.JedisPubSub;
import redis.clients.jedis.Pipeline;
import redis.clients.jedis.Protocol;
import redis.clients.jedis.RedisClusterClient;
import redis.clients.jedis.RedisProtocol;
import redis.clients.jedis.Response;
import redis.clients.jedis.StreamEntryID;
import redis.clients.jedis.args.ExpiryOption;
import redis.clients.jedis.exceptions.JedisDataException;
import redis.clients.jedis.json.JsonProtocol;
import redis.clients.jedis.json.Path2;
import redis.clients.jedis.params.GeoAddParams;
import redis.clients.jedis.params.RestoreParams;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.params.XAddParams;
import redis.clients.jedis.resps.CommandDocument;
import redis.clients.jedis.resps.CommandInfo;
import redis.clients.jedis.resps.ScanResult;
import redis.clients.jedis.resps.Slowlog;
import redis.clients.jedis.resps.StreamEntry;
import redis.clients.jedis.util.SafeEncoder;

import javax.net.ssl.SSLSocketFactory;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * dragonfly客户端（Jedis 8.x）。
 * <p>
 * 只使用 Jedis 8 中未标记废弃的 API：
 * <ul>
 *     <li>{@link ConnectionPool} + {@link Connection}：单机连接池，替代已废弃的 JedisPool/Jedis；</li>
 *     <li>{@link CommandObjects}：把类型化调用包装成 {@link CommandObject}，替代 Jedis 上的海量命令方法；</li>
 *     <li>{@link RedisClusterClient}：集群模式，替代已废弃的 JedisCluster。</li>
 * </ul>
 * 终端/查询走 {@link #execCommand(Integer, CommandObject)} 动态执行，不再为每条命令单独声明方法。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyClient implements ShellBaseClient {

    /**
     * dragonfly连接信息
     */
    private final ShellConnect shellConnect;

    /**
     * 连接状态
     */
    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>(ShellConnState.NOT_INITIALIZED);

    /**
     * 当前状态监听器
     */
    private final ChangeListener<ShellConnState> stateListener = (state1, state2, state3) -> ShellBaseClient.super.onStateChanged(state3);

    /**
     * 连接资源管理器（单机连接池 + 按库复用的连接）
     */
    private final ShellDragonflyConnManager connectionManager = new ShellDragonflyConnManager();

    /**
     * 命令构建器
     */
    private CommandObjects commandObjects;

    /**
     * 集群客户端
     */
    private RedisClusterClient clusterClient;

    /**
     * ssh端口转发器
     */
    private SSHJumpForwarder jumpForwarder;

    /**
     * 当前连接角色
     */
    private String role;

    /**
     * 当前db索引
     */
    private int dbIndex = 0;

    /**
     * 数据库数量
     */
    private Integer databases;

    /**
     * 服务属性
     */
    private ShellDragonflyInfoProp infoProp;

    /**
     * 构造ShellDragonflyClient实例
     *
     * @param shellConnect dragonfly连接信息
     */
    public ShellDragonflyClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    /* ==================== 生命周期 ==================== */

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    /**
     * 获取dragonfly连接信息
     *
     * @return 连接信息
     */
    public ShellConnect shellConnect() {
        return this.shellConnect;
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    @Override
    public void start(int connectTimeout) {
        this.startDatabase(0, connectTimeout);
    }

    /**
     * 开始连接客户端
     *
     * @param dbIndex 默认db索引
     */
    public void startDatabase(int dbIndex) {
        this.startDatabase(dbIndex, this.shellConnect.connectTimeOutMs());
    }

    /**
     * 开始连接客户端
     *
     * @param dbIndex        默认db索引
     * @param connectTimeout 连接超时
     */
    public void startDatabase(int dbIndex, int connectTimeout) {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        try {
            // 初始化连接
            this.state.set(ShellConnState.CONNECTING);
            // 初始化客户端
            this.initClient(connectTimeout);
            // 初始化数据库
            if (!this.isClusterMode() && !this.isSentinelMode()) {
                this.select(dbIndex);
            }
            this.state.set(ShellConnState.CONNECTED);
            // 添加到状态监听器队列
            ShellClientChecker.push(this);
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyClient.", ex);
            this.state.set(ShellConnState.FAILED);
            JulLog.warn("Dragonfly client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void close() {
        try {
            // 销毁端口转发
            if (this.jumpForwarder != null) {
                IOUtil.close(this.jumpForwarder);
                this.jumpForwarder = null;
            }
            // 关闭集群客户端
            if (this.clusterClient != null) {
                this.clusterClient.close();
                this.clusterClient = null;
            }
            // 关闭连接池
            this.connectionManager.destroy();
            this.state.set(ShellConnState.CLOSED);
            // 重置变量
            this.role = null;
            this.databases = null;
            this.clearInfoProp();
            this.commandObjects = null;
            this.removeStateListener(this.stateListener);
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyClient.", ex);
            JulLog.warn("Dragonfly client close error.", ex);
        }
    }

    /**
     * 关闭客户端，静默模式
     */
    public void closeQuiet() {
        this.close();
    }

    /**
     * 重置客户端
     */
    public void reset() {
        this.state.set(ShellConnState.NOT_INITIALIZED);
    }

    @Override
    public boolean isConnected() {
        return this.connectionManager.isActive();
    }

    /* ==================== 连接初始化 ==================== */

    /**
     * 初始化连接地址（含跳板转发）
     *
     * @return 连接地址
     */
    private String initHost() {
        String host;
        // 初始化跳板转发
        if (this.shellConnect.isEnableJump()) {
            if (this.jumpForwarder == null) {
                this.jumpForwarder = new SSHJumpForwarder();
            }
            // 初始化跳板配置
            List<ShellJumpConfig> jumpConfigs = this.shellConnect.getEnableJumpConfigs();
            // 转换为目标连接
            SSHConnect target = new SSHConnect();
            target.setHost(this.shellConnect.hostIp());
            target.setPort(this.shellConnect.hostPort());
            // 执行连接
            int localPort = this.jumpForwarder.forward(jumpConfigs, target);
            // 连接信息
            host = "127.0.0.1:" + localPort;
        } else {// 直连
            if (this.jumpForwarder != null) {
                IOUtil.close(this.jumpForwarder);
                this.jumpForwarder = null;
            }
            // 连接信息
            host = this.shellConnect.hostIp() + ":" + this.shellConnect.hostPort();
        }
        return host;
    }

    /**
     * 初始化客户端
     *
     * @param connectTimeout connect超时时间
     */
    private void initClient(int connectTimeout) throws Exception {
        String hostAddr = this.initHost();
        String hostIp = hostAddr.split(":")[0];
        int port = Integer.parseInt(hostAddr.split(":")[1]);
        // 客户端配置
        DefaultJedisClientConfig clientConfig = ShellDragonflyHelper.newConfig(this.shellConnect, connectTimeout);
        // 命令构建器
        this.commandObjects = new CommandObjects(RedisProtocol.REDIS_SERVER_DEFAULT_PROTO);
        // 初始化连接池
        this.initPool(hostIp, port, clientConfig);
        try {
            // 获取当前角色
            this.role = (String) CollectionUtil.getFirst(this.role());
        } catch (ShellDragonflyClusterOperationException | JedisDataException ignored) {
        }
        // cluster集群模式
        if (this.isClusterMode()) {
            this.initCluster(hostIp, port, clientConfig);
        }
    }

    /**
     * 初始化连接池
     *
     * @param host         地址
     * @param port         端口
     * @param clientConfig 客户端配置
     */
    private void initPool(String host, int port, DefaultJedisClientConfig clientConfig) {
        // 连接池配置
        ConnectionPoolConfig poolConfig = new ConnectionPoolConfig();
        this.initPoolConfig(poolConfig);
        // ssl工厂
        SSLSocketFactory sslSocketFactory = this.shellConnect.isSSLMode() ? clientConfig.getSslSocketFactory() : null;
        // 代理配置
        ShellProxyConfig proxyConfig = this.shellConnect.isEnableProxy() ? this.shellConnect.getProxyConfig() : null;
        // 生成socket工厂（代理/ssl都在这里落地）
        ShellDragonflySocketFactory socketFactory = new ShellDragonflySocketFactory(
                sslSocketFactory,
                host,
                port,
                proxyConfig,
                clientConfig.getSocketTimeoutMillis()
        );
        // 连接工厂：显式指定socket工厂后不再使用jedis内置的默认工厂
        ConnectionFactory factory = ConnectionFactory.builder()
                .socketFactory(socketFactory)
                .clientConfig(clientConfig)
                .build();
        // 生成连接池
        this.connectionManager.setPool(new ConnectionPool(factory, poolConfig));
        this.connectionManager.setConnectName(this.connectName());
        // 预热连接
        this.connectionManager.initResource();
    }

    /**
     * 初始化连接池配置
     *
     * @param poolConfig 连接池配置
     */
    private void initPoolConfig(ConnectionPoolConfig poolConfig) {
        // 最小空闲
        poolConfig.setMinIdle(3);
        // 最大空闲
        poolConfig.setMaxIdle(16);
        // 最大连接
        poolConfig.setMaxTotal(50);
        // 创建时测试
        poolConfig.setTestOnCreate(true);
        // 获取时测试
        poolConfig.setTestOnBorrow(true);
        // 空闲时测试
        poolConfig.setTestWhileIdle(true);
        // 归还时测试
        poolConfig.setTestOnReturn(true);
        // 最大超时
        poolConfig.setMaxWait(Duration.ofSeconds(10));
    }

    /**
     * 初始化cluster集群
     *
     * @param host         地址
     * @param port         端口
     * @param clientConfig 客户端配置
     */
    private void initCluster(String host, int port, DefaultJedisClientConfig clientConfig) {
        // 集群连接池配置
        ConnectionPoolConfig clusterPoolConfig = new ConnectionPoolConfig();
        // 初始化连接池
        this.initPoolConfig(clusterPoolConfig);
        // 初始化cluster集群客户端
        this.clusterClient = RedisClusterClient.builder()
                .nodes(Set.of(new HostAndPort(host, port)))
                .clientConfig(clientConfig)
                .poolConfig(clusterPoolConfig)
                .maxAttempts(10)
                .build();
    }

    /* ==================== 模式判定 ==================== */

    /**
     * 是否cluster集群模式
     *
     * @return 结果
     */
    public boolean isClusterMode() {
        return Objects.equals(1, this.infoProp().getClusterEnabled());
    }

    /**
     * 是否哨兵模式
     *
     * @return 结果
     */
    public boolean isSentinelMode() {
        return StringUtil.equalsIgnoreCase("sentinel", this.role);
    }

    /**
     * 是否只读模式
     *
     * @return 结果
     */
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    /**
     * 如果集群连接不支持操作，则抛出异常
     */
    public void throwClusterException() {
        if (this.isClusterMode()) {
            throw new ShellDragonflyClusterOperationException();
        }
    }

    /**
     * 如果哨兵连接不支持操作，则抛出异常
     */
    public void throwSentinelException() {
        if (this.isSentinelMode()) {
            throw new ShellDragonflySentinelOperationException();
        }
    }

    /**
     * 如果只读模式不支持操作，则抛出异常
     */
    public void throwReadonlyException() {
        if (this.isReadonly()) {
            throw new ShellReadonlyOperationException();
        }
    }

    /**
     * 如果指令不支持操作，则抛出异常
     *
     * @param command 指令
     */
    public void throwCommandException(String command) {
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), command);
    }

    /**
     * 获取集群客户端
     *
     * @return 集群客户端
     */
    private RedisClusterClient clusterClient() {
        if (this.clusterClient == null) {
            throw new ShellDragonflyClusterOperationException();
        }
        return this.clusterClient;
    }

    /**
     * 获取cluster集群的连接池集合
     *
     * @return 连接池集合
     */
    private Collection<ConnectionPool> getClusterPools() {
        try {
            return this.clusterClient().getClusterNodes().values();
        } catch (Exception ex) {
            JulLog.warn("get cluster pools error", ex);
            return Collections.emptyList();
        }
    }

    /* ==================== 连接获取 ==================== */

    /**
     * 解析db索引（null表示当前默认库）
     *
     * @param dbIndex db索引
     * @return 有效的db索引
     */
    private int resolveDbIndex(Integer dbIndex) {
        if (dbIndex == null) {
            return this.dbIndex;
        }
        // 只在已缓存库数量时校验，避免与configGet递归
        Integer count = this.databases;
        if (count != null && (dbIndex < 0 || dbIndex >= count)) {
            throw new IllegalArgumentException("dbIndex in 0~" + (count - 1));
        }
        // 这里不回写 this.dbIndex：带库参数的读写（如键列表按库刷新）不应该改掉客户端默认库，
        // 默认库只由 select(库) 变更，否则终端等不传库的调用会跟随最后一次操作漂移
        return dbIndex;
    }

    /**
     * 借用一个连接
     *
     * @param dbIndex db索引
     * @return 连接
     */
    private Connection getResource(Integer dbIndex) {
        Connection connection = this.connectionManager.getConnection(this.resolveDbIndex(dbIndex));
        if (connection == null) {
            throw new IllegalStateException("Dragonfly connection is unavailable");
        }
        return connection;
    }

    /**
     * 返还连接
     *
     * @param connection 连接
     */
    private void returnResource(Connection connection) {
        this.connectionManager.returnConnection(connection);
    }

    /* ==================== 命令执行 ==================== */

    /**
     * 执行命令（自动选择集群/单机通道）
     *
     * @param dbIndex       db索引
     * @param commandObject 命令对象
     * @param <T>           返回类型
     * @return 执行结果
     */
    public <T> T execute(Integer dbIndex, CommandObject<T> commandObject) {
        if (commandObject == null) {
            return null;
        }
        // 集群模式由客户端负责槽位路由
        if (this.clusterClient != null) {
            return this.clusterClient.executeCommand(commandObject);
        }
        Connection connection = this.getResource(dbIndex);
        try {
            return connection.executeCommand(commandObject);
        } finally {
            this.returnResource(connection);
        }
    }

    /**
     * 执行命令
     *
     * @param dbIndex       库
     * @param commandObject 命令对象
     * @return 结果
     */
    public Object execCommand(Integer dbIndex, CommandObject<Object> commandObject) {
        if (this.clusterClient != null) {
            return this.execute(null, commandObject);
        }
        Connection connection = this.getResource(dbIndex);
        try {
            return connection.executeCommand(commandObject);
        } finally {
            this.returnResource(connection);
        }
    }

    /**
     * 执行命令
     *
     * @param commandObject 命令对象
     * @return 结果
     */
    public Object execCommand(CommandObject<Object> commandObject) {
        return this.execCommand(null, commandObject);
    }

    /**
     * 在指定连接池上执行命令（集群按节点处理时使用）
     *
     * @param pool          连接池
     * @param commandObject 命令对象
     * @param <T>           返回类型
     * @return 执行结果
     */
    private <T> T executeOnPool(ConnectionPool pool, CommandObject<T> commandObject) {
        Connection connection = pool.getResource();
        try {
            return connection.executeCommand(commandObject);
        } finally {
            pool.returnResource(connection);
        }
    }

    /**
     * 打开命令会话。非集群模式下复用同一个连接，保证 MULTI、WATCH、SELECT 等连接状态命令的语义。
     *
     * @param dbIndex 数据库索引
     * @return 命令会话
     */
    public ShellDragonflyCommandSession openCommandSession(Integer dbIndex) {
        if (this.clusterClient != null) {
            return new ShellDragonflyCommandSession(this, null, 0, this.clusterClient);
        }
        int db = this.resolveDbIndex(dbIndex);
        Connection connection = this.getResource(db);
        return new ShellDragonflyCommandSession(this, connection, db, null);
    }

    /**
     * 释放命令会话占用的连接
     *
     * @param connection 连接
     */
    void releaseCommandResource(Connection connection) {
        this.returnResource(connection);
    }

    /**
     * 校正连接所在的库（命令会话里执行过SELECT后需要同步）
     *
     * @param connection 连接
     * @param dbIndex    库索引
     */
    void syncConnectionDb(Connection connection, int dbIndex) {
        this.connectionManager.setConnectionDb(connection, dbIndex);
    }

    /* ==================== 服务信息 ==================== */

    /**
     * 获取服务端版本号（使用兼容的redis版本号，用于命令版本校验）
     *
     * @return 服务端版本号
     */
    public String getServerVersion() {
        String version = this.infoProp().getRedisVersion();
        if (StringUtil.isBlank(version)) {
            version = this.infoProp().getDragonflyVersion();
            if (version != null && version.startsWith("df-v")) {
                version = version.substring(4);
            }
        }
        return version;
    }

    /**
     * 获取dragonfly服务端版本号
     *
     * @return dragonfly版本号
     */
    public String getDragonflyVersion() {
        String version = this.infoProp().getDragonflyVersion();
        return StringUtil.isBlank(version) ? this.getServerVersion() : version;
    }

    /**
     * 获取info属性
     *
     * @return info属性
     */
    public ShellDragonflyInfoProp infoProp() {
        if (this.infoProp == null) {
            this.infoProp = new ShellDragonflyInfoProp();
        }
        if (this.infoProp.isEmpty()) {
            this.infoProp.parse(this.info(null));
        }
        return this.infoProp;
    }

    /**
     * 清理info属性
     */
    public void clearInfoProp() {
        if (this.infoProp != null) {
            this.infoProp = null;
        }
    }

    /**
     * 获取服务信息
     *
     * @param section 信息段
     * @return 结果
     */
    public String info(String section) {
        if (this.commandObjects == null) {
            return null;
        }
        CommandObject<String> command = section == null
                ? this.commandObjects.info()
                : this.commandObjects.info(section);
        return this.execute(null, command);
    }

    /**
     * 检测连接
     *
     * @return 结果
     */
    public String ping() {
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "ping");
        return this.execute(null, this.commandObjects.ping());
    }

    /**
     * 获取当前服务的角色
     *
     * @return 当前服务的角色
     */
    public List<Object> role() {
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "role");
        CommandArguments arguments = new CommandArguments(Protocol.Command.ROLE);
        return this.execute(null, new CommandObject<>(arguments, BuilderFactory.ENCODED_OBJECT_LIST));
    }

    /**
     * 获取配置
     *
     * @param pattern 配置模式
     * @return 配置
     */
    public Map<String, String> configGet(String pattern) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "config get");
        return this.execute(null, this.commandObjects.configGet(pattern));
    }

    /**
     * 获取db数量
     *
     * @return db数量
     */
    public Integer databases() {
        if (this.databases != null) {
            return this.databases;
        }
        try {
            if (!this.isClusterMode() && !this.isSentinelMode()) {
                Map<String, String> config = this.configGet("databases");
                if (CollectionUtil.isEmpty(config)) {
                    this.databases = 16;
                } else {
                    this.databases = Integer.parseInt(CollectionUtil.getFirst(config.values()));
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyClient.", ex);
            this.databases = 16;
        }
        return this.databases;
    }

    /**
     * 获取当前db索引
     *
     * @return db索引
     */
    public int getDB() {
        return this.dbIndex;
    }

    /**
     * 切换数据库
     *
     * @param dbIndex db索引
     * @return 结果
     */
    public String select(Integer dbIndex) {
        this.throwSentinelException();
        if (this.isClusterMode()) {
            throw new ShellDragonflyClusterOperationException();
        }
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "select");
        this.dbIndex = dbIndex;
        return "OK";
    }

    /**
     * 当前连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        return this.shellConnect.getName();
    }

    /**
     * 获取iid
     *
     * @return 结果字符串
     */
    public String iid() {
        return this.shellConnect.getId();
    }

    /* ==================== 服务管理命令 ==================== */

    /**
     * 获取客户端列表
     *
     * @return 客户端列表
     */
    public String clientList() {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "client list");
        CommandArguments arguments = new CommandArguments(Protocol.Command.CLIENT).add(Protocol.Keyword.LIST);
        return this.execute(null, new CommandObject<>(arguments, BuilderFactory.STRING));
    }

    /**
     * 获取慢日志
     *
     * @return 慢日志
     */
    public List<Slowlog> slowlogGet() {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "slowlog get");
        CommandArguments arguments = new CommandArguments(Protocol.Command.SLOWLOG).add(Protocol.Keyword.GET);
        List<Object> list = this.execute(null, new CommandObject<>(arguments, BuilderFactory.RAW_OBJECT_LIST));
        return list == null ? Collections.emptyList() : Slowlog.from(list);
    }

    /**
     * 获取慢日志
     *
     * @param entries 数量
     * @return 慢日志
     */
    public List<Slowlog> slowlogGet(long entries) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "slowlog get");
        CommandArguments arguments = new CommandArguments(Protocol.Command.SLOWLOG).add(Protocol.Keyword.GET).add(entries);
        List<Object> list = this.execute(null, new CommandObject<>(arguments, BuilderFactory.RAW_OBJECT_LIST));
        return list == null ? Collections.emptyList() : Slowlog.from(list);
    }

    /**
     * 获取命令列表
     *
     * @return 命令列表
     */
    public List<String> commandList() {
        this.throwSentinelException();
        List<String> result = new ArrayList<>();
        List<Object> raw = this.commandRaw();
        if (raw != null) {
            for (Object item : raw) {
                if (item instanceof List<?> detail && !detail.isEmpty()) {
                    result.add(this.commandText(detail.getFirst()));
                }
            }
        }
        return result;
    }

    /**
     * 获取命令原始文本
     *
     * @param value 原始值
     * @return 文本
     */
    private String commandText(Object value) {
        if (value instanceof byte[] bytes) {
            return SafeEncoder.encode(bytes);
        }
        return String.valueOf(value);
    }

    /**
     * 获取全部命令原始信息
     *
     * @return 原始命令信息
     */
    private List<Object> commandRaw() {
        CommandArguments arguments = new CommandArguments(Protocol.Command.COMMAND);
        return this.execute(null, new CommandObject<>(arguments, BuilderFactory.RAW_OBJECT_LIST));
    }

    /**
     * 构建单个命令信息
     *
     * @param item 原始命令信息
     * @return 命令信息
     */
    private CommandInfo buildCommandInfo(Object item) {
        if (!(item instanceof List<?>)) {
            return null;
        }
        return CommandInfo.COMMAND_INFO_BUILDER.build(item);
    }

    /**
     * 获取命令信息
     * <p>
     * Dragonfly 仅支持单命令 COMMAND INFO，多命令需逐个查询；无参数时使用 COMMAND 返回的全量命令信息。
     *
     * @param commands 命令
     * @return 命令信息
     */
    public Map<String, CommandInfo> commandInfo(String... commands) {
        this.throwSentinelException();
        Map<String, CommandInfo> result = new LinkedHashMap<>();
        if (commands == null || commands.length == 0) {
            List<Object> raw = this.commandRaw();
            if (raw != null) {
                for (Object item : raw) {
                    CommandInfo info = this.buildCommandInfo(item);
                    if (info != null && StringUtil.isNotBlank(info.getName())) {
                        result.put(info.getName().toLowerCase(Locale.ROOT), info);
                    }
                }
            }
            return result;
        }
        for (String command : commands) {
            if (StringUtil.isBlank(command)) {
                continue;
            }
            CommandArguments arguments = new CommandArguments(Protocol.Command.COMMAND).add(Protocol.Keyword.INFO).add(command);
            try {
                List<Object> raw = this.execute(null, new CommandObject<>(arguments, BuilderFactory.RAW_OBJECT_LIST));
                if (raw != null) {
                    for (Object item : raw) {
                        CommandInfo info = this.buildCommandInfo(item);
                        if (info != null && StringUtil.isNotBlank(info.getName())) {
                            result.put(info.getName().toLowerCase(Locale.ROOT), info);
                        }
                    }
                }
            } catch (JedisDataException ex) {
                JulLog.warn("Dragonfly command info error, command: " + command, ex);
            }
        }
        return result;
    }

    /**
     * 获取命令文档
     * <p>
     * Dragonfly 不支持 COMMAND DOCS，返回空文档集合。
     *
     * @param commands 命令
     * @return 命令文档
     */
    public Map<String, CommandDocument> commandDocs(String... commands) {
        this.throwSentinelException();
        CommandArguments arguments = new CommandArguments(Protocol.Command.COMMAND).add(Protocol.Keyword.DOCS);
        if (commands != null) {
            for (String command : commands) {
                arguments.add(command);
            }
        }
        try {
            Map<String, CommandDocument> docs = this.execute(null, new CommandObject<>(arguments, BuilderFactory.COMMAND_DOCS_RESPONSE));
            return docs == null ? Collections.emptyMap() : docs;
        } catch (RuntimeException ex) {
            // Dragonfly 对未实现的 COMMAND 子命令返回非数组结果或错误，统一降级为空文档
            return Collections.emptyMap();
        }
    }

    /**
     * 获取命令参数中的键
     * <p>
     * Dragonfly 不支持 COMMAND GETKEYS，返回空列表。
     *
     * @param command 命令
     * @return 键列表
     */
    public List<String> commandGetKeys(String... command) {
        return Collections.emptyList();
    }

    /**
     * 获取通道的订阅数量
     *
     * @param pattern 模式
     * @return 通道列表
     */
    public List<String> pubsubChannels(String pattern) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "pubsub channels");
        CommandArguments arguments = new CommandArguments(Protocol.Command.PUBSUB).add(Protocol.Keyword.CHANNELS);
        if (pattern != null) {
            arguments.add(pattern);
        }
        return this.execute(null, new CommandObject<>(arguments, BuilderFactory.STRING_LIST));
    }

    /**
     * 发布消息
     *
     * @param channel 通道
     * @param message 消息
     * @return 结果
     */
    public long publish(String channel, String message) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "publish");
        return this.execute(null, this.commandObjects.publish(channel, message));
    }

    /**
     * 订阅消息
     *
     * @param pubSub   消息订阅组件
     * @param patterns 订阅模式
     */
    public void psubscribe(JedisPubSub pubSub, String... patterns) {
        if (ArrayUtil.isEmpty(patterns)) {
            return;
        }
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "psubscribe");
        // 集群模式由集群客户端负责选节点
        if (this.clusterClient != null) {
            this.clusterClient.psubscribe(pubSub, patterns);
            return;
        }
        // 订阅会独占连接，结束后归还
        Connection connection = this.getResource(null);
        try {
            pubSub.proceedWithPatterns(connection, patterns);
        } finally {
            this.returnResource(connection);
        }
    }

    /* ==================== 键管理 ==================== */

    /**
     * 获取键类型
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 键类型
     */
    public String type(Integer dbIndex, String key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "type");
        return this.execute(dbIndex, this.commandObjects.type(key));
    }

    /**
     * 获取键类型，支持多个
     *
     * @param dbIndex db索引
     * @param keys    键列表
     * @return 键类型列表
     */
    public List<String> typeMulti(Integer dbIndex, Collection<String> keys) {
        if (CollectionUtil.isEmpty(keys)) {
            return Collections.emptyList();
        }
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "type");
        List<String> types = new ArrayList<>(keys.size());
        // cluster集群处理：按槽位分批管道
        if (this.clusterClient != null) {
            try (ClusterPipeline pipeline = (ClusterPipeline) this.clusterClient().pipelined()) {
                List<Response<String>> list = new ArrayList<>(keys.size());
                for (String key : keys) {
                    list.add(pipeline.type(key));
                }
                pipeline.sync();
                for (Response<String> response : list) {
                    types.add(response.get());
                }
            }
        } else {// 一般连接处理
            Connection connection = this.getResource(dbIndex);
            try (Pipeline pipeline = new Pipeline(connection)) {
                for (String key : keys) {
                    pipeline.type(key);
                }
                types = (List) pipeline.syncAndReturnAll();
            } finally {
                this.returnResource(connection);
            }
        }
        return types;
    }

    /**
     * 获取键数量
     *
     * @param dbIndex db索引
     * @return 键数量
     */
    public long dbSize(Integer dbIndex) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "dbSize");
        if (this.clusterClient != null) {
            long dbsize = 0;
            for (ConnectionPool pool : this.getClusterPools()) {
                dbsize += this.dbSize(pool);
            }
            return dbsize;
        }
        return this.execute(dbIndex, this.commandObjects.dbSize());
    }

    /**
     * 获取键数量
     *
     * @param pool 连接池
     * @return 键数量
     */
    private long dbSize(ConnectionPool pool) {
        return this.executeOnPool(pool, this.commandObjects.dbSize());
    }

    /**
     * 扫描键
     *
     * @param dbIndex db索引
     * @param cursor  光标
     * @param params  扫描参照
     * @return 扫描结果
     */
    public ScanResult<String> scan(int dbIndex, String cursor, ScanParams params) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "scan");
        if (cursor == null) {
            cursor = ScanParams.SCAN_POINTER_START;
        }
        // jedis 的2参重载会无条件写入参数，null 会导致空指针
        if (params == null) {
            return this.execute(dbIndex, this.commandObjects.scan(cursor));
        }
        return this.execute(dbIndex, this.commandObjects.scan(cursor, params));
    }

    /**
     * 列举键
     *
     * @param dbIndex db索引
     * @param pattern 查找模板
     * @return 键列表
     */
    public Set<String> keys(Integer dbIndex, String pattern) {
        return this.keys(dbIndex, pattern, null);
    }

    /**
     * 列举键
     *
     * @param pool    连接池
     * @param pattern 查找模板
     * @return 键列表
     */
    private Set<String> keys(ConnectionPool pool, String pattern) {
        return this.executeOnPool(pool, this.commandObjects.keys(pattern));
    }

    /**
     * 列举键
     *
     * @param dbIndex db索引
     * @param pattern 查找模板
     * @param type    键类型
     * @return 键列表
     */
    public Set<String> keys(Integer dbIndex, String pattern, ShellDragonflyKeyType type) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "keys");
        Set<String> keys;
        // 集群模式：合并各节点结果
        if (this.clusterClient != null) {
            keys = new HashSet<>();
            for (ConnectionPool pool : this.getClusterPools()) {
                keys.addAll(this.keys(pool, pattern));
            }
        } else {
            keys = this.execute(dbIndex, this.commandObjects.keys(pattern));
        }
        if (type != null && CollectionUtil.isNotEmpty(keys)) {
            Set<String> set = new HashSet<>();
            for (String key : keys) {
                if (type.equalsString(this.type(dbIndex, key))) {
                    set.add(key);
                }
            }
            return set;
        }
        return keys == null ? Collections.emptySet() : keys;
    }

    /**
     * 获取所有键
     *
     * @param dbIndex db索引
     * @param pattern 键模式
     * @return 键列表
     */
    public Set<String> allKeys(Integer dbIndex, String pattern) {
        return this.keys(dbIndex, pattern);
    }

    /**
     * 获取连接所有键
     *
     * @param pattern 键模式
     * @return 键列表
     */
    public Map<Integer, Set<String>> fullKeys(String pattern) {
        Map<Integer, Set<String>> keys = new HashMap<>();
        for (int i = 0; i < this.databases(); i++) {
            Set<String> set = this.keys(i, pattern);
            if (CollectionUtil.isNotEmpty(set)) {
                keys.put(i, set);
            }
        }
        return keys;
    }

    /**
     * 移动键
     *
     * @param key           键名称
     * @param formDBIndex   来源db索引
     * @param targetDBIndex 目标db索引
     * @return 结果
     */
    public long move(String key, Integer formDBIndex, int targetDBIndex) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "move");
        this.throwClusterException();
        Connection connection = this.getResource(formDBIndex);
        try {
            CommandArguments arguments = new CommandArguments(Protocol.Command.MOVE).key(key).add(targetDBIndex);
            return connection.executeCommand(new CommandObject<>(arguments, BuilderFactory.LONG));
        } finally {
            this.returnResource(connection);
        }
    }

    /**
     * 复制键
     *
     * @param dbIndex db索引
     * @param srcKey  源键
     * @param dstKey  目标键
     * @param db      目标db索引
     * @param replace 是否替换
     * @return 结果
     */
    public boolean copy(Integer dbIndex, String srcKey, String dstKey, Integer db, boolean replace) {
        this.throwSentinelException();
        this.throwReadonlyException();
        // Dragonfly 不支持 COPY，使用 DUMP + RESTORE 在字节层面模拟
        int sourceDb = this.resolveDbIndex(dbIndex);
        int targetDb = db == null ? sourceDb : this.resolveDbIndex(db);
        byte[] payload;
        try {
            payload = this.execute(sourceDb, this.commandObjects.dump(srcKey));
        } catch (JedisDataException ex) {
            throw ex;
        }
        if (payload == null) {
            return false;
        }
        long pttl = 0;
        try {
            Long value = this.execute(sourceDb, this.commandObjects.pttl(srcKey));
            if (value != null && value > 0) {
                pttl = value;
            }
        } catch (JedisDataException ignored) {
            pttl = 0;
        }
        try {
            if (replace) {
                this.execute(targetDb, this.commandObjects.restore(dstKey, pttl, payload, RestoreParams.restoreParams().replace()));
            } else {
                this.execute(targetDb, this.commandObjects.restore(dstKey, pttl, payload));
            }
            return true;
        } catch (JedisDataException ex) {
            String message = ex.getMessage();
            if (message != null && message.contains("BUSYKEY")) {
                return false;
            }
            throw ex;
        }
    }

    /**
     * 重命名键
     *
     * @param dbIndex db索引
     * @param key     键
     * @param newKey  新键名称
     * @return 结果
     */
    public String rename(Integer dbIndex, String key, String newKey) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "rename");
        return this.execute(dbIndex, this.commandObjects.rename(key, newKey));
    }

    /**
     * 删除键
     *
     * @param dbIndex db索引
     * @param keys    键
     * @return 结果
     */
    public long del(Integer dbIndex, String... keys) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "del");
        return this.execute(dbIndex, this.commandObjects.del(keys));
    }

    /**
     * 删除键
     *
     * @param dbIndex db索引
     * @param keys    键集合
     * @return 结果
     */
    public long del(Integer dbIndex, Collection<String> keys) {
        if (CollectionUtil.isEmpty(keys)) {
            return 0;
        }
        return this.del(dbIndex, keys.toArray(String[]::new));
    }

    /**
     * 判断键是否存在
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public boolean exists(Integer dbIndex, String key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "exists");
        return this.execute(dbIndex, this.commandObjects.exists(key));
    }

    /**
     * 判断键是否存在（多个）
     *
     * @param dbIndex db索引
     * @param keys    键
     * @return 存在的数量
     */
    public long exists(Integer dbIndex, String... keys) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "exists");
        return this.execute(dbIndex, this.commandObjects.exists(keys));
    }

    /**
     * 设置过期时间
     *
     * @param dbIndex db索引
     * @param key     键
     * @param seconds 秒
     * @param option  选项
     * @return 结果
     */
    public long expire(Integer dbIndex, String key, long seconds, ExpiryOption option) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "expire");
        // jedis 8 的3参重载会无条件写入选项参数，null 会导致空指针，这里按选项是否为空分流
        if (option == null) {
            return this.execute(dbIndex, this.commandObjects.expire(key, seconds));
        }
        return this.execute(dbIndex, this.commandObjects.expire(key, seconds, option));
    }

    /**
     * 移除过期时间
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public long persist(Integer dbIndex, String key) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "persist");
        return this.execute(dbIndex, this.commandObjects.persist(key));
    }

    /**
     * 获取剩余过期时间
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public long ttl(Integer dbIndex, String key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "ttl");
        return this.execute(dbIndex, this.commandObjects.ttl(key));
    }

    /**
     * 获取剩余过期时间（毫秒）
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public long pttl(Integer dbIndex, String key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "pttl");
        return this.execute(dbIndex, this.commandObjects.pttl(key));
    }

    /**
     * 清空当前库
     *
     * @param dbIndex db索引
     * @return 结果
     */
    public String flushDB(Integer dbIndex) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "flushDB");
        if (this.clusterClient != null) {
            String result = null;
            for (ConnectionPool pool : this.getClusterPools()) {
                result = this.executeOnPool(pool, this.commandObjects.flushDB());
            }
            return result;
        }
        return this.execute(dbIndex, this.commandObjects.flushDB());
    }

    /**
     * 获取键占用内存
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public Long memoryUsage(Integer dbIndex, String key) {
        this.throwSentinelException();
        // Dragonfly 不支持 MEMORY USAGE
        return null;
    }

    /**
     * 获取键的编码
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public String objectEncoding(Integer dbIndex, String key) {
        this.throwSentinelException();
        // Dragonfly 不支持 OBJECT ENCODING
        return null;
    }

    /**
     * 获取键的空闲时间
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public Long objectIdletime(Integer dbIndex, String key) {
        this.throwSentinelException();
        // Dragonfly 不支持 OBJECT IDLETIME
        return null;
    }

    /**
     * 获取键的引用计数
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public Long objectRefcount(Integer dbIndex, String key) {
        this.throwSentinelException();
        // Dragonfly 不支持 OBJECT REFCOUNT
        return null;
    }

    /* ==================== 字符串 ==================== */

    /**
     * 获取值
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public String get(Integer dbIndex, String key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "get");
        return this.execute(dbIndex, this.commandObjects.get(key));
    }

    /**
     * 获取值（二进制）
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public byte[] get(Integer dbIndex, byte[] key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "get");
        return this.execute(dbIndex, this.commandObjects.get(key));
    }

    /**
     * 设置值
     *
     * @param dbIndex db索引
     * @param key     键
     * @param value   值
     * @return 结果
     */
    public String set(Integer dbIndex, String key, String value) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "set");
        return this.execute(dbIndex, this.commandObjects.set(key, value));
    }

    /**
     * 设置值（二进制）
     *
     * @param dbIndex db索引
     * @param key     键
     * @param value   值
     * @return 结果
     */
    public String set(Integer dbIndex, byte[] key, byte[] value) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "set");
        return this.execute(dbIndex, this.commandObjects.set(key, value));
    }

    /**
     * 设置位值
     *
     * @param dbIndex db索引
     * @param key     键
     * @param offset  偏移
     * @param value   值
     * @return 结果
     */
    public boolean setbit(Integer dbIndex, String key, long offset, boolean value) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "setbit");
        return this.execute(dbIndex, this.commandObjects.setbit(key, offset, value));
    }

    /* ==================== 哈希 ==================== */

    /**
     * 获取hash字段值
     *
     * @param dbIndex db索引
     * @param key     键
     * @param field   字段
     * @return 结果
     */
    public String hget(Integer dbIndex, String key, String field) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "hget");
        return this.execute(dbIndex, this.commandObjects.hget(key, field));
    }

    /**
     * 获取hash所有字段及值
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public Map<String, String> hgetAll(Integer dbIndex, String key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "hgetAll");
        return this.execute(dbIndex, this.commandObjects.hgetAll(key));
    }

    /**
     * 设置hash字段值
     *
     * @param dbIndex db索引
     * @param key     键
     * @param field   字段
     * @param value   值
     * @return 结果
     */
    public long hset(Integer dbIndex, String key, String field, String value) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "hset");
        return this.execute(dbIndex, this.commandObjects.hset(key, field, value));
    }

    /**
     * 设置hash所有字段值
     *
     * @param dbIndex db索引
     * @param key     键
     * @param hash    字段值
     * @return 结果
     */
    public long hset(Integer dbIndex, String key, Map<String, String> hash) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "hset");
        return this.execute(dbIndex, this.commandObjects.hset(key, hash));
    }

    /**
     * 设置hash所有字段值（hmset）
     *
     * @param dbIndex db索引
     * @param key     键
     * @param hash    字段值
     * @return 结果
     */
    public String hmset(Integer dbIndex, String key, Map<String, String> hash) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "hmset");
        return this.execute(dbIndex, this.commandObjects.hmset(key, hash));
    }

    /**
     * 删除hash字段
     *
     * @param dbIndex db索引
     * @param key     键
     * @param fields  字段
     * @return 结果
     */
    public long hdel(Integer dbIndex, String key, String... fields) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "hdel");
        return this.execute(dbIndex, this.commandObjects.hdel(key, fields));
    }

    /**
     * 判断hash字段是否存在
     *
     * @param dbIndex db索引
     * @param key     键
     * @param field   字段
     * @return 结果
     */
    public boolean hexists(Integer dbIndex, String key, String field) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "hexists");
        return this.execute(dbIndex, this.commandObjects.hexists(key, field));
    }

    /* ==================== 列表 ==================== */

    /**
     * 获取列表指定位置的值
     *
     * @param dbIndex db索引
     * @param key     键
     * @param index   下标
     * @return 结果
     */
    public String lindex(Integer dbIndex, String key, long index) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "lindex");
        return this.execute(dbIndex, this.commandObjects.lindex(key, index));
    }

    /**
     * 获取列表范围
     *
     * @param dbIndex db索引
     * @param key     键
     * @param start   开始
     * @param end     结束
     * @return 结果
     */
    public List<String> lrange(Integer dbIndex, String key, long start, long end) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "lrange");
        return this.execute(dbIndex, this.commandObjects.lrange(key, start, end));
    }

    /**
     * 获取列表全部
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public List<String> lrange(int dbIndex, String key) {
        return this.lrange(dbIndex, key, 0, -1);
    }

    /**
     * 向列表头部插入
     *
     * @param dbIndex db索引
     * @param key     键
     * @param values  值
     * @return 结果
     */
    public long lpush(Integer dbIndex, String key, String... values) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "lpush");
        return this.execute(dbIndex, this.commandObjects.lpush(key, values));
    }

    /**
     * 向列表头部插入（键必须存在）
     *
     * @param dbIndex db索引
     * @param key     键
     * @param values  值
     * @return 结果
     */
    public long lpushx(Integer dbIndex, String key, String... values) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "lpushx");
        return this.execute(dbIndex, this.commandObjects.lpushx(key, values));
    }

    /**
     * 向列表尾部插入
     *
     * @param dbIndex db索引
     * @param key     键
     * @param values  值
     * @return 结果
     */
    public long rpush(Integer dbIndex, String key, String... values) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "rpush");
        return this.execute(dbIndex, this.commandObjects.rpush(key, values));
    }

    /**
     * 向列表尾部插入（键必须存在）
     *
     * @param dbIndex db索引
     * @param key     键
     * @param values  值
     * @return 结果
     */
    public long rpushx(Integer dbIndex, String key, String... values) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "rpushx");
        return this.execute(dbIndex, this.commandObjects.rpushx(key, values));
    }

    /**
     * 设置列表指定位置的值
     *
     * @param dbIndex db索引
     * @param key     键
     * @param index   下标
     * @param value   值
     * @return 结果
     */
    public String lset(Integer dbIndex, String key, int index, String value) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "lset");
        return this.execute(dbIndex, this.commandObjects.lset(key, index, value));
    }

    /**
     * 删除列表元素
     *
     * @param dbIndex db索引
     * @param key     键
     * @param count   数量
     * @param value   值
     * @return 结果
     */
    public long lrem(Integer dbIndex, String key, long count, String value) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "lrem");
        return this.execute(dbIndex, this.commandObjects.lrem(key, count, value));
    }

    /**
     * 删除列表元素
     *
     * @param dbIndex db索引
     * @param key     键
     * @param value   值
     * @return 结果
     */
    public long lrem(int dbIndex, String key, String value) {
        return this.lrem(dbIndex, key, 1, value);
    }

    /* ==================== 集合 ==================== */

    /**
     * 添加集合成员
     *
     * @param dbIndex db索引
     * @param key     键
     * @param members 成员
     * @return 结果
     */
    public long sadd(Integer dbIndex, String key, String... members) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "sadd");
        return this.execute(dbIndex, this.commandObjects.sadd(key, members));
    }

    /**
     * 删除集合成员
     *
     * @param dbIndex db索引
     * @param key     键
     * @param members 成员
     * @return 结果
     */
    public long srem(Integer dbIndex, String key, String... members) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "srem");
        return this.execute(dbIndex, this.commandObjects.srem(key, members));
    }

    /**
     * 判断集合成员是否存在
     *
     * @param dbIndex db索引
     * @param key     键
     * @param member  成员
     * @return 结果
     */
    public boolean sismember(Integer dbIndex, String key, String member) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "sismember");
        return this.execute(dbIndex, this.commandObjects.sismember(key, member));
    }

    /**
     * 获取集合所有成员
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public Set<String> smembers(Integer dbIndex, String key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "smembers");
        return this.execute(dbIndex, this.commandObjects.smembers(key));
    }

    /* ==================== 有序集合 ==================== */

    /**
     * 添加有序集合成员
     *
     * @param dbIndex db索引
     * @param key     键
     * @param score   分数
     * @param member  成员
     * @return 结果
     */
    public long zadd(Integer dbIndex, String key, double score, String member) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "zadd");
        return this.execute(dbIndex, this.commandObjects.zadd(key, score, member));
    }

    /**
     * 添加有序集合成员
     *
     * @param dbIndex      db索引
     * @param key          键
     * @param scoreMembers 分数成员
     * @return 结果
     */
    public long zadd(Integer dbIndex, String key, Map<String, Double> scoreMembers) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "zadd");
        return this.execute(dbIndex, this.commandObjects.zadd(key, scoreMembers));
    }

    /**
     * 获取有序集合范围
     *
     * @param dbIndex db索引
     * @param key     键
     * @param start   开始
     * @param end     结束
     * @return 结果
     */
    public List<String> zrange(Integer dbIndex, String key, long start, long end) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "zrange");
        return this.execute(dbIndex, this.commandObjects.zrange(key, start, end));
    }

    /**
     * 获取有序集合全部
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public List<String> zrange(int dbIndex, String key) {
        return this.zrange(dbIndex, key, 0, -1);
    }

    /**
     * 获取成员排名
     *
     * @param dbIndex db索引
     * @param key     键
     * @param member  成员
     * @return 结果
     */
    public Long zrank(Integer dbIndex, String key, String member) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "zrank");
        return this.execute(dbIndex, this.commandObjects.zrank(key, member));
    }

    /**
     * 获取成员分数
     *
     * @param dbIndex db索引
     * @param key     键
     * @param member  成员
     * @return 结果
     */
    public Double zscore(Integer dbIndex, String key, String member) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "zscore");
        return this.execute(dbIndex, this.commandObjects.zscore(key, member));
    }

    /**
     * 删除有序集合成员
     *
     * @param dbIndex db索引
     * @param key     键
     * @param members 成员
     * @return 结果
     */
    public long zrem(Integer dbIndex, String key, String... members) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "zrem");
        return this.execute(dbIndex, this.commandObjects.zrem(key, members));
    }

    /**
     * 获取多个成员分数
     *
     * @param dbIndex db索引
     * @param key     键
     * @param members 成员
     * @return 结果
     */
    public List<Double> zmscore(Integer dbIndex, String key, String... members) {
        if (ArrayUtil.isEmpty(members)) {
            return Collections.emptyList();
        }
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "zmscore");
        return this.execute(dbIndex, this.commandObjects.zmscore(key, members));
    }

    /**
     * 获取多个成员分数（兼容低版本服务端：不支持zmscore时退化为zscore）
     *
     * @param dbIndex db索引
     * @param key     键
     * @param members 成员
     * @return 结果
     */
    public List<Double> zmscore_ext(Integer dbIndex, String key, String... members) {
        if (ShellDragonflyVersionUtil.isSupported(this.getServerVersion(), ShellDragonflyVersionUtil.getSupportedVersion("zmscore"))) {
            return this.zmscore(dbIndex, key, members);
        }
        if (ArrayUtil.isEmpty(members)) {
            return Collections.emptyList();
        }
        List<Double> list = new ArrayList<>(members.length);
        for (String member : members) {
            list.add(this.zscore(dbIndex, key, member));
        }
        return list;
    }

    /* ==================== HyperLogLog ==================== */

    /**
     * 添加基数统计元素
     *
     * @param dbIndex  db索引
     * @param key      键
     * @param elements 元素
     * @return 结果
     */
    public long pfadd(Integer dbIndex, String key, String... elements) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "pfadd");
        return this.execute(dbIndex, this.commandObjects.pfadd(key, elements));
    }

    /**
     * 获取基数统计数量
     *
     * @param dbIndex db索引
     * @param keys    键
     * @return 结果
     */
    public long pfcount(Integer dbIndex, String... keys) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "pfcount");
        return this.execute(dbIndex, this.commandObjects.pfcount(keys));
    }

    /* ==================== 地理位置 ==================== */

    /**
     * 添加地理位置
     *
     * @param dbIndex   db索引
     * @param key       键
     * @param longitude 经度
     * @param latitude  纬度
     * @param member    成员
     * @return 结果
     */
    public long geoadd(Integer dbIndex, String key, double longitude, double latitude, String member) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "geoadd");
        return this.execute(dbIndex, this.commandObjects.geoadd(key, longitude, latitude, member));
    }

    /**
     * 添加地理位置
     *
     * @param dbIndex         db索引
     * @param key             键
     * @param params          参数
     * @param memberCoordinate 成员坐标
     * @return 结果
     */
    public long geoadd(Integer dbIndex, String key, GeoAddParams params, Map<String, GeoCoordinate> memberCoordinate) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "geoadd");
        return this.execute(dbIndex, this.commandObjects.geoadd(key, params, memberCoordinate));
    }

    /**
     * 获取地理位置
     *
     * @param dbIndex db索引
     * @param key     键
     * @param members 成员
     * @return 结果
     */
    public List<GeoCoordinate> geopos(Integer dbIndex, String key, String... members) {
        if (ArrayUtil.isEmpty(members)) {
            return Collections.emptyList();
        }
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "geopos");
        return this.execute(dbIndex, this.commandObjects.geopos(key, members));
    }

    /* ==================== 流 ==================== */

    /**
     * 添加流消息
     *
     * @param dbIndex db索引
     * @param key     键
     * @param hash    消息内容
     * @param params  参数
     * @return 消息id
     */
    public StreamEntryID xadd(Integer dbIndex, String key, Map<String, String> hash, XAddParams params) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "xadd");
        return this.execute(dbIndex, this.commandObjects.xadd(key, params, hash));
    }

    /**
     * 添加流消息
     *
     * @param dbIndex db索引
     * @param key     键
     * @param id      消息id
     * @param hash    消息内容
     * @return 消息id
     */
    public StreamEntryID xadd(Integer dbIndex, String key, StreamEntryID id, Map<String, String> hash) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "xadd");
        return this.execute(dbIndex, this.commandObjects.xadd(key, id, hash));
    }

    /**
     * 删除流消息
     *
     * @param dbIndex db索引
     * @param key     键
     * @param ids     消息id
     * @return 结果
     */
    public long xdel(Integer dbIndex, String key, StreamEntryID... ids) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "xdel");
        return this.execute(dbIndex, this.commandObjects.xdel(key, ids));
    }

    /**
     * 获取流消息
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public List<StreamEntry> xrange(Integer dbIndex, String key) {
        return this.xrange(dbIndex, key, null, null, null);
    }

    /**
     * 获取流消息
     *
     * @param dbIndex db索引
     * @param key     键
     * @param start   开始id
     * @return 结果
     */
    public List<StreamEntry> xrange(Integer dbIndex, String key, StreamEntryID start) {
        return this.xrange(dbIndex, key, start, null, null);
    }

    /**
     * 获取流消息
     *
     * @param dbIndex db索引
     * @param key     键
     * @param start   开始id
     * @param end     结束id
     * @param count   数量
     * @return 结果
     */
    public List<StreamEntry> xrange(Integer dbIndex, String key, StreamEntryID start, StreamEntryID end, Integer count) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "xrange");
        if (count == null) {
            return this.execute(dbIndex, this.commandObjects.xrange(key, start, end));
        }
        return this.execute(dbIndex, this.commandObjects.xrange(key, start, end, count));
    }

    /* ==================== JSON ==================== */

    /**
     * 获取json数据
     *
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public String jsonGet(Integer dbIndex, String key) {
        this.throwSentinelException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "json.get");
        CommandArguments arguments = new CommandArguments(JsonProtocol.JsonCommand.GET)
                .key(key)
                .add(Path2.ROOT_PATH.toString());
        byte[] bytes = this.execute(dbIndex, new CommandObject<>(arguments, BuilderFactory.BINARY));
        return bytes == null ? null : SafeEncoder.encode(bytes);
    }

    /**
     * 设置json数据
     *
     * @param dbIndex db索引
     * @param key     键
     * @param value   json内容（原样发送，不做序列化）
     * @return 结果
     */
    public String jsonSet(Integer dbIndex, String key, String value) {
        this.throwSentinelException();
        this.throwReadonlyException();
        ShellDragonflyVersionUtil.checkSupported(this.getServerVersion(), "json.set");
        CommandArguments arguments = new CommandArguments(JsonProtocol.JsonCommand.SET)
                .key(key)
                .add(Path2.ROOT_PATH.toString())
                .add(value);
        return this.execute(dbIndex, new CommandObject<>(arguments, BuilderFactory.STRING));
    }

    /* ==================== 查询 ==================== */

    /**
     * 执行查询
     *
     * @param param 查询参数
     * @return 查询结果
     */
    public ShellDragonflyQueryResult query(ShellDragonflyQueryParam param) {
        ShellDragonflyQueryResult result = new ShellDragonflyQueryResult();
        long start = System.currentTimeMillis();
        try {
            List<String> command = param.getParams();
            if (CollectionUtil.isEmpty(command)) {
                throw new IllegalArgumentException("No command entered");
            }
            List<String> keys;
            try {
                keys = this.commandGetKeys(command.toArray(String[]::new));
            } catch (Exception ignored) {
                keys = List.of();
            }
            DragonflyCommandDescriptor descriptor = null;
            try {
                descriptor = DragonflyCommandRegistry.from(this.commandInfo(command.getFirst())).find(command);
            } catch (Exception ignored) {
            }
            CommandObject<Object> object = DragonflyCommandBuilder.build(command, descriptor, keys);
            result.setResult(this.execCommand(param.getDbIndex(), object));
            result.setSuccess(true);
            result.setMessage("OK");
        } catch (Exception ex) {
            result.setSuccess(false);
            result.setMessage(ex.getMessage());
        }
        long end = System.currentTimeMillis();
        result.setCost(end - start);
        return result;
    }
}
