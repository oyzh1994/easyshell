package cn.oyzh.easyshell.duckdb;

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
 * DuckDB 连接辅助工具。
 * <p>
 * 负责文件路径/内存库识别、DuckDB JDBC URL 拼装、环境参数解析与连接配置构建。
 * 环境参数为每行 {@code key=value}：{@code createIfMissing} 与 {@code readOnly}
 * 为应用层控制项；其余参数按 DuckDB JDBC 连接属性透传（如
 * {@code duckdb.read_only}、{@code duckdb.allow_unsigned_extensions}）。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public final class ShellDuckdbHelper {

    /**
     * DuckDB JDBC URL 前缀，文件库追加绝对路径，内存库保持前缀
     */
    public static final String URL_PREFIX = "jdbc:duckdb:";

    /**
     * 环境参数：文件不存在时创建
     */
    public static final String ENV_CREATE_IF_MISSING = "createIfMissing";

    /**
     * 环境参数：只读（应用层控制项，实际落到 duckdb.read_only）
     */
    public static final String ENV_READ_ONLY = "readOnly";

    /**
     * DuckDB JDBC 只读属性名
     */
    public static final String PROP_READ_ONLY = "duckdb.read_only";

    /**
     * 内存库名称
     */
    public static final String MEMORY_NAME = "memory";

    /**
     * 内存库标识
     */
    public static final String MEMORY_PATH = ":memory:";

    private ShellDuckdbHelper() {
    }

    /**
     * 规范化连接上的文件路径；空值/内存标识返回 null。
     *
     * @param connect 连接
     * @return 绝对路径，内存库返回 null
     */
    public static String filePath(ShellConnect connect) {
        if (connect == null) {
            return null;
        }
        return filePath(connect.getHost());
    }

    /**
     * 规范化文件路径；空值/内存标识返回 null。
     *
     * @param path 路径文本
     * @return 绝对路径或 null
     */
    public static String filePath(String path) {
        if (StringUtil.isBlank(path)) {
            return null;
        }
        String value = path.trim();
        if (isMemory(value)) {
            return null;
        }
        return normalizePath(value);
    }

    /**
     * 判断路径是否为内存库标识。
     *
     * @param path 路径文本
     * @return 内存库返回 true
     */
    public static boolean isMemory(String path) {
        if (StringUtil.isBlank(path)) {
            return true;
        }
        String lower = path.trim().toLowerCase(Locale.ROOT);
        return MEMORY_PATH.equals(lower) || MEMORY_NAME.equals(lower);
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
        String value = path.trim();
        if (value.startsWith("~")) {
            value = System.getProperty("user.home") + value.substring(1);
        }
        return Path.of(value).toAbsolutePath().normalize().toString();
    }

    /**
     * 是否为 DuckDB 数据库文件名（.duckdb / .ddb / .db）
     *
     * @param path 路径
     * @return 结果
     */
    public static boolean isDuckdbFile(String path) {
        if (StringUtil.isBlank(path)) {
            return false;
        }
        String lower = path.trim().toLowerCase(Locale.ROOT);
        return lower.endsWith(".duckdb") || lower.endsWith(".ddb") || lower.endsWith(".db");
    }

    /**
     * 按文件路径推导数据库（catalog）名称
     *
     * @param filePath 文件路径
     * @return 数据库名称，内存库返回 memory
     */
    public static String databaseName(String filePath) {
        if (StringUtil.isBlank(filePath)) {
            return MEMORY_NAME;
        }
        String name = Path.of(filePath).getFileName().toString();
        int index = name.lastIndexOf('.');
        if (index > 0) {
            name = name.substring(0, index);
        }
        return StringUtil.isBlank(name) ? MEMORY_NAME : name;
    }

    /**
     * 构建基础 JDBC URL（不含参数）
     *
     * @param filePath 文件路径，null 表示内存库
     * @return JDBC URL
     */
    public static String jdbcUrl(String filePath) {
        if (StringUtil.isBlank(filePath)) {
            return URL_PREFIX;
        }
        return URL_PREFIX + filePath.replace('\\', '/');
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
                throw new IllegalArgumentException("Invalid DuckDB environment line: " + line);
            }
            String key = value.substring(0, index).trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException("Invalid DuckDB environment line: " + line);
            }
            properties.setProperty(key, value.substring(index + 1).trim());
        }
        return properties;
    }

    /**
     * 解析透传给驱动的连接参数（排除应用层控制项）
     *
     * @param env 环境文本
     * @return 驱动参数
     */
    public static Properties driverEnvironment(String env) {
        Properties source = parseEnvironment(env);
        Properties target = new Properties();
        for (String key : source.stringPropertyNames()) {
            if (ENV_CREATE_IF_MISSING.equalsIgnoreCase(key) || ENV_READ_ONLY.equalsIgnoreCase(key)) {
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
     * 构建 DuckDB 连接配置
     *
     * @param connect 连接
     * @return 连接配置
     */
    public static ShellDuckdbConnConfig connConfig(ShellConnect connect) {
        ShellDuckdbConnConfig config = new ShellDuckdbConnConfig();
        String filePath = filePath(connect);
        String env = connect == null ? null : connect.getEnvironment();
        boolean memory = filePath == null;
        config.setFilePath(filePath);
        config.setMemory(memory);
        config.setDatabaseName(databaseName(filePath));
        config.setUrl(jdbcUrl(filePath));
        if (connect != null) {
            config.setHost(connect.getHost());
            config.setDatabase(connect.getDatabase());
            config.setUser(connect.getUser());
            config.setPassword(connect.getPassword());
            config.setEnv(env);
            config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
            boolean readOnly = connect.isReadonly() || environmentBoolean(env, ENV_READ_ONLY, false);
            config.setReadOnly(readOnly);
            config.setCreateIfMissing(environmentBoolean(env, ENV_CREATE_IF_MISSING, true));
            ShellDBProviderConfig.apply(config, connect, ShellPrototype.DUCKDB);
        } else {
            config.setEnv(env);
            config.setReadOnly(false);
            config.setCreateIfMissing(true);
        }
        return config;
    }

    /**
     * 构建连接属性：透传驱动环境参数，并按只读配置写入 duckdb.read_only
     *
     * @param config 连接配置
     * @return 连接属性
     */
    public static Properties connectionProperties(ShellDuckdbConnConfig config) {
        Properties properties = driverEnvironment(config.getEnv());
        if (config.isReadOnly()) {
            properties.setProperty(PROP_READ_ONLY, "true");
        }
        return properties;
    }

    /**
     * 文件格式描述
     */
    public static String fileFormat(String path) {
        if (StringUtil.isBlank(path)) {
            return "";
        }
        if (isMemory(path)) {
            return "Memory";
        }
        String lower = path.trim().toLowerCase(Locale.ROOT);
        if (lower.endsWith(".duckdb")) {
            return "DuckDB (.duckdb)";
        }
        if (lower.endsWith(".ddb")) {
            return "DuckDB (.ddb)";
        }
        if (lower.endsWith(".db")) {
            return "DuckDB (.db)";
        }
        return "DuckDB";
    }
}