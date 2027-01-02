package cn.oyzh.easyshell.resp;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.resp.ShellRespInfoProp;
import cn.oyzh.easyshell.internal.ShellPrototype;

import java.util.Locale;
import java.util.Map;

/**
 * RESP 兼容协议的公共协议描述。
 * <p>
 * 六种协议共用页面、处理器、模型和 Jedis 驱动实现，仅把数据库数量、版本字段、
 * 命令探测、COPY/OBJECT 等真实协议差异集中收敛在这里，避免在各协议目录重复维护。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public enum ShellRespProtocol {

    /**
     * Redis
     */
    REDIS("redis", "Redis", ShellPrototype.REDIS, true, false, false, false, false, CopyMode.STANDARD, ObjectMode.STANDARD),
    /**
     * Valkey（保留自身 io.valkey 驱动）
     */
    VALKEY("valkey", "Valkey", ShellPrototype.VALKEY, false, false, false, false, false, CopyMode.STANDARD, ObjectMode.STANDARD),
    /**
     * Tendis
     */
    TENDIS("tendis", "Tendis", ShellPrototype.TENDIS, true, true, false, false, false, CopyMode.STANDARD, ObjectMode.STANDARD),
    /**
     * Apache Kvrocks
     */
    KVROCKS("kvrocks", "KVRocks", ShellPrototype.KVROCKS, true, true, true, false, true, CopyMode.SAME_DB_ONLY, ObjectMode.NULL_ON_UNSUPPORTED),
    /**
     * Microsoft Garnet
     */
    GARNET("garnet", "Garnet", ShellPrototype.GARNET, true, true, false, true, false, CopyMode.STANDARD, ObjectMode.STANDARD),
    /**
     * Dragonfly
     */
    DRAGONFLY("dragonfly", "Dragonfly", ShellPrototype.DRAGONFLY, true, false, false, false, false, CopyMode.DUMP_RESTORE, ObjectMode.ALWAYS_NULL),
    /**
     * Redka
     */
    REDKA("redka", "Redka", ShellPrototype.REDKA, true, true, false, false, false, CopyMode.STANDARD, ObjectMode.ALWAYS_NULL);

    /**
     * COPY 行为
     */
    public enum CopyMode {
        /**
         * 标准 COPY，跨库传 DB 参数
         */
        STANDARD,
        /**
         * 仅支持同库 COPY，跨库时按版本能力拒绝
         */
        SAME_DB_ONLY,
        /**
         * 不支持 COPY，使用 DUMP + RESTORE 模拟
         */
        DUMP_RESTORE
    }

    /**
     * OBJECT/MEMORY 信息能力
     */
    public enum ObjectMode {
        /**
         * 标准实现
         */
        STANDARD,
        /**
         * 不支持时返回 null
         */
        NULL_ON_UNSUPPORTED,
        /**
         * 始终返回 null
         */
        ALWAYS_NULL
    }

    /**
     * KVRocks 不支持的命令/子命令（Redis 命令表未细分或标记为可用）
     */
    private static final Map<String, String> KVROCKS_UNSUPPORTED_COMMANDS = Map.of(
            "command list", "99.0.0",
            "command docs", "99.0.0",
            "object encoding", "99.0.0",
            "object idletime", "99.0.0",
            "object refcount", "99.0.0",
            "object freq", "99.0.0",
            "copy db", "99.0.0"
    );

    /**
     * Garnet 不支持的命令/子命令（Redis 命令表可能未包含或标记为可用）
     */
    private static final Map<String, String> GARNET_UNSUPPORTED_COMMANDS = Map.of(
            "json.get", "99.0.0",
            "json.set", "99.0.0",
            "object freq", "99.0.0"
    );

    /**
     * Redka 不支持的命令/子命令
     */
    private static final Map<String, String> REDKA_UNSUPPORTED_COMMANDS = Map.ofEntries(
            Map.entry("role", "99.0.0"),
            Map.entry("copy", "99.0.0"),
            Map.entry("move", "99.0.0"),
            Map.entry("dump", "99.0.0"),
            Map.entry("restore", "99.0.0"),
            Map.entry("object encoding", "99.0.0"),
            Map.entry("object idletime", "99.0.0"),
            Map.entry("object refcount", "99.0.0"),
            Map.entry("object freq", "99.0.0"),
            Map.entry("memory usage", "99.0.0"),
            Map.entry("json.get", "99.0.0"),
            Map.entry("json.set", "99.0.0"),
            Map.entry("json.del", "99.0.0"),
            Map.entry("json.type", "99.0.0"),
            Map.entry("eval", "99.0.0"),
            Map.entry("eval_ro", "99.0.0"),
            Map.entry("evalsha", "99.0.0"),
            Map.entry("evalsha_ro", "99.0.0"),
            Map.entry("script", "99.0.0"),
            Map.entry("function", "99.0.0"),
            Map.entry("fcall", "99.0.0"),
            Map.entry("fcall_ro", "99.0.0"),
            Map.entry("command", "99.0.0"),
            Map.entry("command info", "99.0.0"),
            Map.entry("command list", "99.0.0"),
            Map.entry("command docs", "99.0.0"),
            Map.entry("command getkeys", "99.0.0"),
            Map.entry("client list", "99.0.0"),
            Map.entry("client id", "99.0.0"),
            Map.entry("client getname", "99.0.0"),
            Map.entry("client setname", "99.0.0"),
            Map.entry("config get", "99.0.0"),
            Map.entry("slowlog get", "99.0.0"),
            Map.entry("lpushx", "99.0.0"),
            Map.entry("rpushx", "99.0.0"),
            Map.entry("pfadd", "99.0.0"),
            Map.entry("pfcount", "99.0.0"),
            Map.entry("pfmerge", "99.0.0"),
            Map.entry("setbit", "99.0.0"),
            Map.entry("getbit", "99.0.0"),
            Map.entry("bitcount", "99.0.0"),
            Map.entry("bitop", "99.0.0"),
            Map.entry("getrange", "99.0.0"),
            Map.entry("setrange", "99.0.0"),
            Map.entry("append", "99.0.0"),
            Map.entry("strlen", "99.0.0"),
            Map.entry("geoadd", "99.0.0"),
            Map.entry("geopos", "99.0.0"),
            Map.entry("publish", "99.0.0"),
            Map.entry("subscribe", "99.0.0"),
            Map.entry("xadd", "99.0.0"),
            Map.entry("xrange", "99.0.0"),
            Map.entry("expiretime", "99.0.0"),
            Map.entry("pexpiretime", "99.0.0"),
            Map.entry("zmscore", "99.0.0")
    );

    /**
     * 协议标识
     */
    private final String key;

    /**
     * 协议显示名称
     */
    private final String displayName;

    /**
     * 连接原型
     */
    private final String prototype;

    /**
     * 是否使用 Jedis 公共驱动
     */
    private final boolean jedisDriver;

    /**
     * ROLE 不可用时是否回退解析 INFO replication
     */
    private final boolean roleFallback;

    /**
     * 多库 dbSize 是否通过 SCAN 精确统计
     */
    private final boolean dbSizeScan;

    /**
     * COMMAND 返回的命令名是否统一转小写
     */
    private final boolean lowercaseCommandName;

    /**
     * 配置数据库数量时是否优先读取 kvrocks-databases
     */
    private final boolean kvrocksDatabaseConfig;

    /**
     * COPY 行为
     */
    private final CopyMode copyMode;

    /**
     * OBJECT/MEMORY 行为
     */
    private final ObjectMode objectMode;

    ShellRespProtocol(String key, String displayName, String prototype, boolean jedisDriver,
                      boolean roleFallback, boolean dbSizeScan, boolean lowercaseCommandName,
                      boolean kvrocksDatabaseConfig, CopyMode copyMode, ObjectMode objectMode) {
        this.key = key;
        this.displayName = displayName;
        this.prototype = prototype;
        this.jedisDriver = jedisDriver;
        this.roleFallback = roleFallback;
        this.dbSizeScan = dbSizeScan;
        this.lowercaseCommandName = lowercaseCommandName;
        this.kvrocksDatabaseConfig = kvrocksDatabaseConfig;
        this.copyMode = copyMode;
        this.objectMode = objectMode;
    }

    public String key() {
        return this.key;
    }

    public String displayName() {
        return this.displayName;
    }

    public String prototype() {
        return this.prototype;
    }

    public boolean isJedisDriver() {
        return this.jedisDriver;
    }

    public boolean isRoleFallback() {
        return this.roleFallback;
    }

    public boolean isDbSizeScan() {
        return this.dbSizeScan;
    }

    public boolean isLowercaseCommandName() {
        return this.lowercaseCommandName;
    }

    public boolean isKvrocksDatabaseConfig() {
        return this.kvrocksDatabaseConfig;
    }

    public CopyMode copyMode() {
        return this.copyMode;
    }

    public ObjectMode objectMode() {
        return this.objectMode;
    }

    /**
     * 获取协议显式禁用的命令版本
     *
     * @param command 命令
     * @return 禁用版本，未显式禁用时返回 null
     */
    public String unsupportedCommandVersion(String command) {
        if (command == null) {
            return null;
        }
        String normalized = command.trim().toLowerCase(Locale.ROOT);
        if (this == KVROCKS) {
            return KVROCKS_UNSUPPORTED_COMMANDS.get(normalized);
        }
        if (this == GARNET) {
            return GARNET_UNSUPPORTED_COMMANDS.get(normalized);
        }
        if (this == REDKA) {
            return REDKA_UNSUPPORTED_COMMANDS.get(normalized);
        }
        return null;
    }

    /**
     * 内存占用查询是否对服务端不支持异常容错返回 null
     *
     * @return 结果
     */
    public boolean isMemoryUsageTolerant() {
        return this == TENDIS || this == KVROCKS || this == GARNET;
    }

    /**
     * 是否支持 COMMAND LIST
     *
     * @return 结果
     */
    public boolean supportsCommandList() {
        return this != DRAGONFLY;
    }

    /**
     * 是否支持 COMMAND DOCS
     *
     * @return 结果
     */
    public boolean supportsCommandDocs() {
        return this != DRAGONFLY;
    }

    /**
     * 是否支持 COMMAND GETKEYS
     *
     * @return 结果
     */
    public boolean supportsCommandGetKeys() {
        return this != DRAGONFLY;
    }

    /**
     * 是否使用无参数 COMMAND 获取全量命令信息
     *
     * @return 结果
     */
    public boolean usesRawCommandForAll() {
        return this == TENDIS || this == KVROCKS || this == GARNET || this == DRAGONFLY;
    }

    /**
     * 获取命令校验使用的兼容 Redis 版本
     *
     * @param infoProp 服务信息
     * @return 版本
     */
    public String serverVersion(ShellRespInfoProp infoProp) {
        if (this == VALKEY) {
            String version = infoProp.getProp("server", "valkey_version");
            return StringUtil.isBlank(version) ? infoProp.getRedisVersion() : version;
        }
        if (this == REDKA) {
            // Redka 未实现 INFO/ROLE/COMMAND，以 Redis 7.2 语义作为命令能力基线
            return "7.2.0";
        }
        if (this == DRAGONFLY) {
            String version = infoProp.getRedisVersion();
            if (StringUtil.isBlank(version)) {
                version = infoProp.getProp("server", "dragonfly_version");
                if (version != null && version.startsWith("df-v")) {
                    version = version.substring(4);
                }
            }
            return version;
        }
        return infoProp.getRedisVersion();
    }

    /**
     * 获取展示给用户的实际服务版本
     *
     * @param infoProp 服务信息
     * @return 版本
     */
    public String displayVersion(ShellRespInfoProp infoProp) {
        return infoProp.getDisplayVersion();
    }

    /**
     * 根据连接获取协议
     *
     * @param connect 连接
     * @return 协议，非 RESP 连接返回 null
     */
    public static ShellRespProtocol of(ShellConnect connect) {
        return connect == null ? null : of(connect.getType());
    }

    /**
     * 根据连接类型获取协议
     *
     * @param type 连接类型
     * @return 协议，非 RESP 类型返回 null
     */
    public static ShellRespProtocol of(String type) {
        if (StringUtil.isBlank(type)) {
            return null;
        }
        String normalized = type.toLowerCase(Locale.ROOT);
        for (ShellRespProtocol protocol : values()) {
            if (protocol.key.equals(normalized) || protocol.prototype.equalsIgnoreCase(type) || protocol.displayName.equalsIgnoreCase(type)) {
                return protocol;
            }
        }
        return null;
    }

    /**
     * 判断连接类型是否为 RESP 兼容协议
     *
     * @param type 连接类型
     * @return 结果
     */
    public static boolean isRespType(String type) {
        return of(type) != null;
    }
}
