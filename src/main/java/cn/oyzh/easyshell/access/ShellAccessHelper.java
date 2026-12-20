package cn.oyzh.easyshell.access;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Microsoft Access 连接辅助工具。
 * <p>
 * 负责文件路径规整、UCanAccess JDBC URL 拼装、环境参数解析与连接配置构建。
 * 环境参数为每行 {@code key=value}：{@code createIfMissing} 与 {@code readOnly}
 * 为应用层控制项，不写入驱动 URL；其余参数（如 {@code password}、
 * {@code newDatabaseVersion}、{@code jackcessOpener}）以 {@code ;key=value} 追加到 URL。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class ShellAccessHelper {

    /**
     * UCanAccess JDBC URL 前缀
     */
    public static final String URL_PREFIX = "jdbc:ucanaccess://";

    /**
     * 环境参数：文件不存在时创建
     */
    public static final String ENV_CREATE_IF_MISSING = "createIfMissing";

    /**
     * 环境参数：新库 Access 版本（V2010 / V2003）
     */
    public static final String ENV_NEW_DATABASE_VERSION = "newDatabaseVersion";

    /**
     * 默认新建版本（.accdb）
     */
    public static final String VERSION_ACC_DB = "V2010";

    /**
     * Access 2003 格式版本（.mdb）
     */
    public static final String VERSION_MDB = "V2003";

    /**
     * 构造ShellAccessHelper实例
     */
    private ShellAccessHelper() {
    }

    /**
     * 规范化连接上的文件路径
     *
     * @param connect 连接
     * @return 绝对路径，未配置返回 null
     */
    public static String filePath(ShellConnect connect) {
        if (connect == null || StringUtil.isBlank(connect.getHost())) {
            return null;
        }
        return normalizePath(connect.getHost());
    }

    /**
     * 规范化文件路径
     *
     * @param path 路径文本
     * @return 规范化后的绝对路径文本
     */
    public static String normalizePath(String path) {
        if (StringUtil.isBlank(path)) {
            return null;
        }
        return Path.of(path.trim()).toAbsolutePath().normalize().toString();
    }

    /**
     * 是否为 Access 数据库文件名（.accdb / .mdb）
     *
     * @param path 路径
     * @return 结果
     */
    public static boolean isAccessFile(String path) {
        if (StringUtil.isBlank(path)) {
            return false;
        }
        String lower = path.trim().toLowerCase(Locale.ROOT);
        return lower.endsWith(".accdb") || lower.endsWith(".mdb");
    }

    /**
     * 按文件扩展名选择新建数据库版本
     *
     * @param path 文件路径
     * @return Access 版本参数
     */
    public static String newDatabaseVersion(String path) {
        return path != null && path.toLowerCase(Locale.ROOT).endsWith(".mdb")
                ? VERSION_MDB : VERSION_ACC_DB;
    }

    /**
     * 按文件扩展名返回 Access 文件格式描述（Jet/ACE）
     *
     * @param path 文件路径
     * @return 格式描述，非 Access 文件返回空串
     */
    public static String fileFormat(String path) {
        if (StringUtil.isBlank(path)) {
            return "";
        }
        String lower = path.trim().toLowerCase(Locale.ROOT);
        if (lower.endsWith(".accdb")) {
            return "ACE (.accdb)";
        }
        if (lower.endsWith(".mdb")) {
            return "Jet (.mdb)";
        }
        return "";
    }

    /**
     * 构建基础 JDBC URL（不含参数）
     *
     * @param path 文件路径
     * @return JDBC URL
     */
    public static String jdbcUrl(String path) {
        return URL_PREFIX + path.replace('\\', '/');
    }

    /**
     * 默认环境参数
     *
     * @return 环境文本
     */
    public static String defaultEnvironment() {
        return ENV_CREATE_IF_MISSING + "=true";
    }

    /**
     * 解析环境参数（校验 key=value 格式）
     *
     * @param env 环境文本
     * @return 全部参数
     */
    public static Properties parseEnvironment(String env) {
        Properties properties = new Properties();
        if (StringUtil.isBlank(env)) {
            return properties;
        }
        for (String line : env.lines().toList()) {
            String value = line.trim();
            if (value.isEmpty() || value.startsWith("#")) {
                continue;
            }
            int index = value.indexOf('=');
            if (index <= 0) {
                throw new IllegalArgumentException("Invalid Access environment line: " + line);
            }
            String key = value.substring(0, index).trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException("Invalid Access environment line: " + line);
            }
            properties.setProperty(key, value.substring(index + 1).trim());
        }
        return properties;
    }

    /**
     * 解析追加到 URL 的驱动参数（排除应用层控制项）
     *
     * @param env 环境文本
     * @return 驱动参数
     */
    public static Properties driverEnvironment(String env) {
        Properties source = parseEnvironment(env);
        Properties target = new Properties();
        for (String key : source.stringPropertyNames()) {
            if (ENV_CREATE_IF_MISSING.equalsIgnoreCase(key) || "readOnly".equalsIgnoreCase(key)) {
                continue;
            }
            target.setProperty(key, source.getProperty(key));
        }
        return target;
    }

    /**
     * 读取布尔环境参数
     *
     * @param env          环境文本
     * @param key          参数名
     * @param defaultValue 默认值
     * @return 结果
     */
    public static boolean environmentBoolean(String env, String key, boolean defaultValue) {
        if (StringUtil.isBlank(env)) {
            return defaultValue;
        }
        for (String line : env.lines().toList()) {
            String value = line.trim();
            if (value.isEmpty() || value.startsWith("#")) {
                continue;
            }
            int index = value.indexOf('=');
            if (index <= 0) {
                continue;
            }
            if (key.equalsIgnoreCase(value.substring(0, index).trim())) {
                return Boolean.parseBoolean(value.substring(index + 1).trim());
            }
        }
        return defaultValue;
    }

    /**
     * 写入或更新环境参数
     *
     * @param env   环境文本
     * @param key   参数名
     * @param value 参数值
     * @return 更新后的环境文本
     */
    public static String setEnvironmentValue(String env, String key, String value) {
        List<String> lines = new ArrayList<>();
        boolean replaced = false;
        if (StringUtil.isNotBlank(env)) {
            for (String line : env.split("\\R")) {
                String item = line.trim();
                int index = item.indexOf('=');
                if (index > 0 && key.equalsIgnoreCase(item.substring(0, index).trim())) {
                    if (!replaced) {
                        lines.add(key + "=" + value);
                        replaced = true;
                    }
                    continue;
                }
                if (!item.isEmpty()) {
                    lines.add(item);
                }
            }
        }
        if (!replaced) {
            lines.add(key + "=" + value);
        }
        return String.join("\n", lines);
    }

    /**
     * 构建 Access 连接配置
     *
     * @param connect 连接
     * @return 连接配置
     */
    public static ShellAccessConnConfig connConfig(ShellConnect connect) {
        ShellAccessConnConfig config = new ShellAccessConnConfig();
        String filePath = filePath(connect);
        String env = connect.getEnvironment();
        config.setFilePath(filePath);
        config.setUrl(filePath == null ? null : jdbcUrl(filePath));
        config.setHost(connect.getHost());
        config.setDatabase(connect.getDatabase());
        config.setUser(connect.getUser());
        config.setPassword(connect.getPassword());
        config.setEnv(env);
        config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
        config.setCreateIfMissing(environmentBoolean(env, ENV_CREATE_IF_MISSING, true));
        config.setReadOnly(connect.isReadonly());
        ShellDBProviderConfig.apply(config, connect, ShellPrototype.ACCESS);
        return config;
    }

    /**
     * 组装最终连接 URL：基础 URL + 创建版本参数 + 驱动环境参数
     *
     * @param config  连接配置
     * @param created 是否为新建文件
     * @return 最终 URL
     */
    public static String connectionUrl(ShellAccessConnConfig config, boolean created) {
        StringBuilder url = new StringBuilder(config.getUrl());
        Properties properties = driverEnvironment(config.getEnv());
        String version = properties.getProperty(ENV_NEW_DATABASE_VERSION);
        if (StringUtil.isBlank(version) && created) {
            version = newDatabaseVersion(config.getFilePath());
        }
        if (StringUtil.isBlank(properties.getProperty("password"))
                && StringUtil.isNotBlank(config.getPassword())) {
            properties.setProperty("password", config.getPassword());
        }
        if (StringUtil.isNotBlank(version)) {
            url.append(';').append(ENV_NEW_DATABASE_VERSION).append('=').append(version);
        }
        for (String key : properties.stringPropertyNames()) {
            if (ENV_NEW_DATABASE_VERSION.equalsIgnoreCase(key)) {
                continue;
            }
            String value = properties.getProperty(key);
            if (StringUtil.isBlank(value)) {
                continue;
            }
            url.append(';').append(key).append('=').append(value);
        }
        return url.toString();
    }
}
