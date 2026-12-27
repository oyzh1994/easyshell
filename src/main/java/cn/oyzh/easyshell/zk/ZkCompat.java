package cn.oyzh.easyshell.zk;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.exception.ShellException;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.KeeperException;
import org.apache.zookeeper.ZkCompatSupport;
import org.apache.zookeeper.ZooKeeper;
import org.apache.zookeeper.client.FourLetterWordMain;
import org.apache.zookeeper.server.quorum.flexible.QuorumVerifier;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ZooKeeper 官方客户端包的版本兼容层。
 *
 * <p>核心 CRUD 在 3.4.x / 3.9.x 之间是互通的；高版本客户端连 3.4.x 服务端时，
 * 动态配置、容器节点、ephemerals、allChildrenNumber、addWatch 等命令不可用，
 * 强行下发会抛 Unimplemented 甚至导致 ConnectionLoss。这里按服务端版本做前置拦截。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public final class ZkCompat {

    /** 3.4.x 服务端不支持、但 3.9 客户端动态发现的 CLI 命令。 */
    private static final Set<String> LEGACY_UNSUPPORTED_COMMANDS = Set.of(
            "getconfig", "config", "reconfig", "getephemerals", "getallchildrennumber",
            "addwatch", "removewatches"
    );

    /** 服务端版本缓存，host:port -> 版本字符串（解析失败为空串）。 */
    private static final ConcurrentHashMap<String, String> SERVER_VERSIONS = new ConcurrentHashMap<>();

    private ZkCompat() {
    }

    /**
     * 读取服务端版本（通过 4lw srvr，3.4.x / 3.9.x 都支持）。
     *
     * @param host 地址
     * @param port 端口
     * @return 版本字符串，读取失败返回 null
     */
    public static String serverVersion(String host, int port) {
        String key = host + ":" + port;
        String version = SERVER_VERSIONS.get(key);
        if (version != null) {
            return version.isEmpty() ? null : version;
        }
        try {
            String response = FourLetterWordMain.send4LetterWord(host, port, "srvr");
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("(\\d+\\.\\d+\\.\\d+)").matcher(response);
            version = matcher.find() ? matcher.group(1) : "";
        } catch (Exception ex) {
            JulLog.debug("read zk server version failed: " + ex.getMessage());
            version = "";
        }
        SERVER_VERSIONS.put(key, version);
        return version.isEmpty() ? null : version;
    }

    /**
     * 是否为 3.4.x 老服务端。
     *
     * @param host 地址
     * @param port 端口
     * @return true 表示老服务端
     */
    public static boolean isLegacy(String host, int port) {
        String version = serverVersion(host, port);
        if (version == null) {
            return false;
        }
        String[] parts = version.split("\\.");
        try {
            int major = Integer.parseInt(parts[0]);
            int minor = Integer.parseInt(parts[1]);
            return major < 3 || (major == 3 && minor <= 4);
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 老服务端不支持的能力直接拦截，避免抛 Unimplemented 后断连。
     *
     * @param host    地址
     * @param port    端口
     * @param feature 能力名称
     */
    public static void requireSupported(String host, int port, String feature) {
        if (isLegacy(host, port)) {
            throw new ShellException("ZooKeeper " + serverVersion(host, port) + " does not support " + feature);
        }
    }

    /**
     * 创建节点模式校验：CONTAINER/TTL 节点在 3.4.x 上不可用。
     *
     * @param mode 创建模式
     * @param host 地址
     * @param port 端口
     */
    public static void requireCreateMode(CreateMode mode, String host, int port) {
        if (mode == null) {
            return;
        }
        String name = mode.name();
        if (name.contains("CONTAINER") || name.contains("TTL")) {
            requireSupported(host, port, name);
        }
    }

    /**
     * 动态发现的 CLI 命令在老服务端上是否可用。
     *
     * @param command 命令名
     * @param host    地址
     * @param port    端口
     * @return 可用返回 true
     */
    public static boolean cliSupported(String command, String host, int port) {
        if (command == null) {
            return true;
        }
        if (LEGACY_UNSUPPORTED_COMMANDS.contains(command.toLowerCase(java.util.Locale.ROOT))) {
            return !isLegacy(host, port);
        }
        return true;
    }

    /**
     * 创建配额。官方 3.9 的助手方法签名是 StatTrack，与 base-zookeeper 的重载不同。
     *
     * @param zk    客户端
     * @param path  路径
     * @param bytes 字节配额
     * @param num   节点数配额
     * @return 是否成功
     * @throws Exception 异常
     */
    public static boolean createQuota(ZooKeeper zk, String path, long bytes, int num) throws Exception {
        return ZkCompatSupport.createQuota(zk, path, bytes, num);
    }

    /**
     * 删除配额。
     *
     * @param zk     客户端
     * @param path   路径
     * @param bytes  删除字节配额
     * @param count  删除节点数配额
     * @return 是否成功
     * @throws Exception 异常
     */
    public static boolean delQuota(ZooKeeper zk, String path, boolean bytes, boolean count) throws Exception {
        return ZkCompatSupport.delQuota(zk, path, bytes, count);
    }

    /**
     * 解析动态配置。官方 3.9 是 5 参重载，base-zookeeper 是 4 参重载，这里兼容两者。
     *
     * @param data 动态配置字节
     * @return 集群配置
     */
    public static QuorumVerifier parseDynamicConfig(byte[] data) {
        return ZkCompatSupport.parseDynamicConfig(data);
    }

    /**
     * 关闭 SASL 登录。官方包未公开 shutdown，base-zookeeper 补丁公开了；这里两者都兼容。
     *
     * @param zk 客户端
     */
    public static void shutdownSasl(ZooKeeper zk) {
        ZkCompatSupport.shutdownSasl(zk);
    }

    /**
     * 高版本专属操作对老服务端的统一异常提示。
     *
     * @param feature 能力名称
     * @return 异常
     */
    public static ShellException unsupported(String feature) {
        return new ShellException("The current ZooKeeper server does not support " + feature);
    }

    /**
     * 判断异常是否为老服务端不支持的操作。
     *
     * @param ex 异常
     * @return true 表示不支持
     */
    public static boolean isUnimplemented(Exception ex) {
        return ex instanceof KeeperException.UnimplementedException;
    }
}
