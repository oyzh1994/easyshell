package cn.oyzh.easyshell.trino;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBDataUtil;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Trino 协议辅助工具。
 * <p>
 * 集中维护 Trino 专用协议的常量、连接 URL 拼装、标识符/字面量处理与结果集读取方法。
 * Trino 使用标准双引号定界标识符，字符串字面量以相邻单引号双写转义。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellTrinoHelper {

    /**
     * JDBC URL 前缀
     */
    public static final String URL_PREFIX = "jdbc:trino://";

    /**
     * 默认端口（Trino Coordinator HTTP 端口）
     */
    public static final int DEFAULT_PORT = 8080;

    /**
     * 默认 catalog
     */
    public static final String DEFAULT_CATALOG = "memory";

    /**
     * 默认模式
     */
    public static final String DEFAULT_SCHEMA = "default";

    /**
     * 默认数据库（catalog/schema）
     */
    public static final String DEFAULT_DATABASE = DEFAULT_CATALOG + "/" + DEFAULT_SCHEMA;

    /**
     * 默认用户
     */
    public static final String DEFAULT_USER = "trino";

    /**
     * 默认密码（Trino 默认 NONE 认证不校验密码）
     */
    public static final String DEFAULT_PASSWORD = "";

    /**
     * 标识符最大长度
     */
    public static final int MAX_IDENTIFIER_LENGTH = 128;

    /**
     * 内置系统模式（不展示为业务模式）
     */
    public static final List<String> SYSTEM_SCHEMAS = List.of("information_schema");

    /**
     * 私有构造，禁止实例化
     */
    private ShellTrinoHelper() {
    }

    /**
     * 构造 Trino 连接配置。
     *
     * @param connect 连接对象
     * @return 连接配置
     */
    public static ShellTrinoConnConfig connConfig(ShellConnect connect) {
        ShellTrinoConnConfig config = new ShellTrinoConnConfig();
        ShellDBProviderConfig.apply(config, connect, "TRINO");
        config.setHost(connect.hostIp());
        config.setPort(connect.hostPort());
        config.setUser(connect.getUser());
        config.setPassword(connect.getPassword());
        config.setDatabase(connect.getDatabase());
        config.setEnv(connect.getEnvironment());
        config.setUseSSL(connect.isSSLMode());
        config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
        return config;
    }

    /**
     * 解析 catalog 名称（连接配置中的 database 字段支持 catalog 或 catalog/schema）
     *
     * @param connect 连接
     * @return catalog 名称
     */
    public static String catalogName(ShellConnect connect) {
        if (connect == null || StringUtil.isBlank(connect.getDatabase())) {
            return DEFAULT_CATALOG;
        }
        String database = connect.getDatabase().trim();
        int index = database.indexOf('/');
        String catalog = index >= 0 ? database.substring(0, index).trim() : database;
        return StringUtil.blankToDefault(catalog, DEFAULT_CATALOG);
    }

    /**
     * 解析模式名称（连接配置中的 database 字段支持 catalog 或 catalog/schema）
     *
     * @param connect 连接
     * @return 模式名称
     */
    public static String schemaName(ShellConnect connect) {
        if (connect == null || StringUtil.isBlank(connect.getDatabase())) {
            return DEFAULT_SCHEMA;
        }
        String database = connect.getDatabase().trim();
        int index = database.indexOf('/');
        String schema = index >= 0 ? database.substring(index + 1).trim() : "";
        return StringUtil.blankToDefault(schema, DEFAULT_SCHEMA);
    }

    /**
     * 从输入值中解析 catalog（支持 catalog/schema 写法）
     *
     * @param database 输入值
     * @return catalog
     */
    public static String catalogOf(String database) {
        if (StringUtil.isBlank(database)) {
            return null;
        }
        String value = database.trim();
        int index = value.indexOf('/');
        String catalog = index >= 0 ? value.substring(0, index).trim() : value;
        return StringUtil.isBlank(catalog) ? null : catalog;
    }

    /**
     * 从输入值中解析模式（支持 catalog/schema 写法）
     *
     * @param database 输入值
     * @return 模式
     */
    public static String schemaOf(String database) {
        if (StringUtil.isBlank(database)) {
            return null;
        }
        String value = database.trim();
        int index = value.indexOf('/');
        if (index < 0) {
            return null;
        }
        String schema = value.substring(index + 1).trim();
        return StringUtil.isBlank(schema) ? null : schema;
    }

    /**
     * 构造默认连接配置的 JDBC URL。
     *
     * @param config 连接配置
     * @return JDBC URL
     */
    public static String connectionUrl(ShellTrinoConnConfig config) {
        if (config == null) {
            return null;
        }
        if (StringUtil.isNotBlank(config.getUrl())) {
            return config.getUrl();
        }
        String catalog = DEFAULT_CATALOG;
        String schema = DEFAULT_SCHEMA;
        if (StringUtil.isNotBlank(config.getDatabase())) {
            String database = config.getDatabase().trim();
            int index = database.indexOf('/');
            catalog = StringUtil.blankToDefault(index >= 0 ? database.substring(0, index).trim() : database, DEFAULT_CATALOG);
            schema = index >= 0 ? database.substring(index + 1).trim() : "";
        }
        return connectionUrl(config, catalog, StringUtil.isBlank(schema) ? null : schema);
    }

    /**
     * 构造指定 catalog / schema 的 JDBC URL。
     *
     * @param config  连接配置
     * @param catalog catalog 名称
     * @param schema  模式名称，可为空（仅指定 catalog）
     * @return JDBC URL
     */
    public static String connectionUrl(ShellTrinoConnConfig config, String catalog, String schema) {
        if (config == null) {
            return null;
        }
        if (StringUtil.isNotBlank(config.getUrl())) {
            return config.getUrl();
        }
        String host = StringUtil.blankToDefault(config.getHost(), "127.0.0.1").trim();
        int port = config.getPort() == null || config.getPort() <= 0 ? DEFAULT_PORT : config.getPort();
        StringBuilder url = new StringBuilder(URL_PREFIX);
        url.append(host).append(":").append(port);
        if (StringUtil.isNotBlank(catalog)) {
            url.append("/").append(encodePath(catalog.trim()));
            if (StringUtil.isNotBlank(schema)) {
                url.append("/").append(encodePath(schema.trim()));
            }
        }
        return url.toString();
    }

    /**
     * URL 路径段编码（保留常见安全字符）
     *
     * @param value 值
     * @return 编码后的值
     */
    private static String encodePath(String value) {
        try {
            return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
        } catch (Exception ex) {
            return value;
        }
    }

    /**
     * 默认环境参数
     *
     * @return 默认环境参数
     */
    public static String defaultEnvironment() {
        return "";
    }

    /**
     * 解析环境参数行（每行 {@code key=value}）。
     *
     * @param env 环境参数文本
     * @return 参数键值对列表，每项为长度 2 的数组
     */
    public static List<String[]> parseEnvironment(String env) {
        List<String[]> list = new ArrayList<>();
        if (StringUtil.isBlank(env)) {
            return list;
        }
        for (String line : env.lines().toList()) {
            if (StringUtil.isBlank(line)) {
                continue;
            }
            String[] split = line.split("=", 2);
            if (split.length == 2 && StringUtil.isNotBlank(split[0])) {
                list.add(new String[]{split[0].trim(), split[1].trim()});
            }
        }
        return list;
    }

    /**
     * 包装标识符（双引号，内部双引号翻倍）。
     *
     * @param name 名称
     * @return 包装后的名称
     */
    public static String quote(String name) {
        if (name == null) {
            return null;
        }
        if (name.length() > 1 && name.startsWith("\"") && name.endsWith("\"")) {
            return name;
        }
        return "\"" + name.replace("\"", "\"\"") + "\"";
    }

    /**
     * 包装限定名（{@code "catalog"."schema"."name"}、{@code "schema"."name"} 或 {@code "name"}）
     *
     * @param catalog  catalog，可为空
     * @param schema   模式，可为空
     * @param name     对象名
     * @return 限定名
     */
    public static String qualify(String catalog, String schema, String name) {
        StringBuilder builder = new StringBuilder();
        if (StringUtil.isNotBlank(catalog)) {
            builder.append(quote(catalog)).append('.');
        }
        if (StringUtil.isNotBlank(schema)) {
            builder.append(quote(schema)).append('.');
        }
        builder.append(quote(name));
        return builder.toString();
    }

    /**
     * 包装限定名（catalog/schema 两层）
     *
     * @param catalog catalog
     * @param name    对象名
     * @return 限定名
     */
    public static String qualify(String catalog, String name) {
        return qualify(catalog, null, name);
    }

    /**
     * 按 catalog/schema 作用域包装限定名
     *
     * @param scope 作用域（catalog/schema）
     * @param name  对象名
     * @return 限定名
     */
    public static String qualifyScope(String scope, String name) {
        return qualify(catalogOf(scope), schemaOf(scope), name);
    }

    /**
     * 转义字符串字面量内容（单引号双写，不含两侧单引号）。
     *
     * @param value 字符串
     * @return 字面量内容
     */
    public static String escapeLiteral(String value) {
        return DBDataUtil.escapeQuotes(value, DBDialect.TRINO);
    }

    /**
     * 包装字符串字面量（含两侧单引号）。
     *
     * @param value 字符串
     * @return 字符串字面量
     */
    public static String stringLiteral(String value) {
        return value == null ? "NULL" : "'" + escapeLiteral(value) + "'";
    }

    /**
     * 是否为 Trino 保留关键字（用于标识符判断）。
     *
     * @param name 名称
     * @return 结果
     */
    public static boolean isKeyword(String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        String value = name.trim().toUpperCase(Locale.ROOT);
        return switch (value) {
            case "SELECT", "FROM", "WHERE", "TABLE", "COLUMN", "INDEX", "TIMESTAMP", "ORDER", "GROUP",
                 "BY", "LIMIT", "AND", "OR", "NOT", "NULL", "TRUE", "FALSE", "AS", "JOIN", "ON",
                 "UNION", "ALL", "DISTINCT", "CASE", "WHEN", "THEN", "ELSE", "END", "IN", "IS",
                 "LIKE", "BETWEEN", "EXISTS", "CREATE", "DROP", "ALTER", "INSERT", "UPDATE", "DELETE",
                 "VALUES", "INTO", "SET", "WITH", "ASC", "DESC", "RENAME", "TRUNCATE", "VIEW",
                 "DATABASE", "SCHEMA", "CATALOG", "COMMENT", "ROW", "ARRAY", "MAP",
                 "DECIMAL", "INT", "INTEGER", "BIGINT", "SMALLINT", "TINYINT", "REAL", "DOUBLE",
                 "VARCHAR", "CHAR", "BOOLEAN", "VARBINARY", "DATE", "TIME",
                 "DEFAULT", "CONSTRAINT", "PRIMARY", "FOREIGN", "KEY", "REFERENCES", "CASCADE",
                 "RESTRICT", "IF", "SHOW", "DESCRIBE", "EXPLAIN", "OR REPLACE" -> true;
            default -> false;
        };
    }

    /**
     * 从结果集中安全读取字符串
     *
     * @param rs    结果集
     * @param label 列标签
     * @return 字符串或 null
     */
    public static String safeString(ResultSet rs, String label) {
        try {
            String value = rs.getString(label);
            return StringUtil.isBlank(value) ? null : value.trim();
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 从结果集中按位置安全读取字符串
     *
     * @param rs      结果集
     * @param index   列序号（从 1 开始）
     * @param columns 总列数
     * @return 字符串或 null
     */
    public static String safeString(ResultSet rs, int index, int columns) {
        try {
            if (index < 1 || index > columns) {
                return null;
            }
            String value = rs.getString(index);
            return StringUtil.isBlank(value) ? null : value.trim();
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 清理列标签中的表限定前缀（如 {@code memory.default.t.a} -> {@code a}）
     *
     * @param label 列标签
     * @return 清理后的列名
     */
    public static String cleanColumnLabel(String label) {
        if (label == null) {
            return null;
        }
        int index = label.lastIndexOf('.');
        if (index < 0 || index == label.length() - 1) {
            return stripQuotes(label);
        }
        return stripQuotes(label.substring(index + 1));
    }

    /**
     * 去除标识符两侧定界符
     *
     * @param name 名称
     * @return 处理后的名称
     */
    public static String stripQuotes(String name) {
        if (name == null) {
            return null;
        }
        String value = name.trim();
        if (value.length() > 1 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        return value;
    }

    /**
     * 检查结果集是否包含指定列
     *
     * @param meta 元数据
     * @param label 列标签
     * @return 是否包含
     */
    public static boolean hasColumn(ResultSetMetaData meta, String label) {
        try {
            int count = meta.getColumnCount();
            for (int i = 1; i <= count; i++) {
                if (StringUtil.equalsIgnoreCase(meta.getColumnLabel(i), label)
                        || StringUtil.equalsIgnoreCase(meta.getColumnName(i), label)) {
                    return true;
                }
            }
        } catch (SQLException ignored) {
        }
        return false;
    }

    /**
     * 是否为 Trino 系统级 catalog（system / jmx，仅用于元数据与监控，不参与业务对象遍历）
     *
     * @param name catalog 名称
     * @return 结果
     */
    public static boolean isSystemDatabase(String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(name, "system")
                || StringUtil.equalsIgnoreCase(name, "jmx")
                || StringUtil.equalsIgnoreCase(name, "information_schema");
    }
}
