package cn.oyzh.easyshell.hive;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.db.util.DBDataUtil;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hive 协议辅助工具。
 * <p>
 * 集中维护 Hive 专用协议的常量、连接 URL 拼装、标识符/字面量处理与结果集读取方法。
 * Hive 使用反引号定界标识符，字符串字面量只识别反斜杠转义（相邻单引号是字符串拼接）。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellHiveHelper {

    /**
     * JDBC URL 前缀
     */
    public static final String URL_PREFIX = "jdbc:hive2://";

    /**
     * 默认端口（HiveServer2 二进制端口）
     */
    public static final int DEFAULT_PORT = 10000;

    /**
     * 默认数据库
     */
    public static final String DEFAULT_DATABASE = "default";

    /**
     * 默认用户
     */
    public static final String DEFAULT_USER = "hive";

    /**
     * 默认密码（HiveServer2 默认 NONE 认证不校验密码）
     */
    public static final String DEFAULT_PASSWORD = "";

    /**
     * 标识符最大长度（Hive Metastore 与 HiveServer2 限制 128）
     */
    public static final int MAX_IDENTIFIER_LENGTH = 128;

    /**
     * Hive 支持的存储格式（CREATE TABLE ... STORED AS）
     */
    public static final List<String> STORAGE_FORMATS = List.of("TEXTFILE", "ORC", "PARQUET", "AVRO", "JSONFILE", "SEQUENCEFILE", "RCFILE");

    /**
     * 内置系统数据库（连接作用域内不再展示为业务库）
     */
    public static final List<String> SYSTEM_DATABASES = List.of("sys", "information_schema");

    /**
     * 私有构造，禁止实例化
     */
    private ShellHiveHelper() {
    }

    /**
     * 构造 Hive 连接配置。
     *
     * @param connect 连接对象
     * @return 连接配置
     */
    public static ShellHiveConnConfig connConfig(ShellConnect connect) {
        ShellHiveConnConfig config = new ShellHiveConnConfig();
        ShellDBProviderConfig.apply(config, connect, "HIVE");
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
     * 构造 JDBC URL。
     * <p>
     * Hive JDBC URL 形如 {@code jdbc:hive2://host:10000/database}，会话参数以
     * {@code ;key=value} 追加在数据库名之后（如 {@code ;hive.fetch.task.conversion=more}）。
     *
     * @param config 连接配置
     * @return JDBC URL
     */
    public static String connectionUrl(ShellHiveConnConfig config) {
        if (config == null) {
            return null;
        }
        if (StringUtil.isNotBlank(config.getUrl())) {
            return config.getUrl();
        }
        String host = StringUtil.blankToDefault(config.getHost(), "127.0.0.1").trim();
        int port = config.getPort() == null || config.getPort() <= 0 ? DEFAULT_PORT : config.getPort();
        String database = StringUtil.blankToDefault(config.getDatabase(), DEFAULT_DATABASE).trim();
        return connectionUrl(config, database);
    }

    /**
     * 获取默认数据库名称
     *
     * @param connect 连接
     * @return 数据库名称
     */
    public static String databaseName(ShellConnect connect) {
        if (connect == null || StringUtil.isBlank(connect.getDatabase())) {
            return DEFAULT_DATABASE;
        }
        return connect.getDatabase().trim();
    }

    /**
     * 构造指定数据库的 JDBC URL。
     *
     * @param config   连接配置
     * @param database 数据库名称
     * @return JDBC URL
     */
    public static String connectionUrl(ShellHiveConnConfig config, String database) {
        if (config == null) {
            return null;
        }
        if (StringUtil.isNotBlank(config.getUrl())) {
            return config.getUrl();
        }
        String host = StringUtil.blankToDefault(config.getHost(), "127.0.0.1").trim();
        int port = config.getPort() == null || config.getPort() <= 0 ? DEFAULT_PORT : config.getPort();
        String db = StringUtil.blankToDefault(database, DEFAULT_DATABASE).trim();
        StringBuilder url = new StringBuilder(URL_PREFIX);
        url.append(host).append(":").append(port).append("/").append(db);
        if (config.isUseSSL()) {
            url.append(";ssl=true");
        }
        for (String[] item : parseEnvironment(config.getEnv())) {
            url.append(";").append(item[0]).append("=").append(item[1]);
        }
        return url.toString();
    }

    /**
     * 默认环境参数（Hive 无需额外 JDBC 参数）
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
     * 包装标识符（反引号，内部反引号翻倍）。
     *
     * @param name 名称
     * @return 包装后的名称
     */
    public static String quote(String name) {
        if (name == null) {
            return null;
        }
        if (name.length() > 1 && name.startsWith("`") && name.endsWith("`")) {
            return name;
        }
        return "`" + name.replace("`", "``") + "`";
    }

    /**
     * 包装限定名（{@code `db`.`name`}）。
     *
     * @param database 数据库
     * @param name     对象名
     * @return 限定名
     */
    public static String qualify(String database, String name) {
        if (StringUtil.isBlank(database)) {
            return quote(name);
        }
        return quote(database) + "." + quote(name);
    }

    /**
     * 转义字符串字面量内容（反斜杠转义单引号、反斜杠、换行、回车，不含两侧单引号）。
     *
     * @param value 字符串
     * @return 字面量内容
     */
    public static String escapeLiteral(String value) {
        return DBDataUtil.escapeHive(value);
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
     * 是否为 Hive 保留关键字（用于标识符判断）。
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
                 "VALUES", "INTO", "SET", "WITH", "ASC", "DESC", "PARTITION", "PARTITIONED", "RENAME",
                 "TRUNCATE", "VIEW", "DATABASE", "SCHEMA", "COMMENT", "LOCATION", "STORED", "EXTERNAL",
                 "MANAGED", "ROW", "FORMAT", "FIELDS", "TERMINATED", "LINES", "TBLPROPERTIES", "DEC",
                 "DECIMAL", "INT", "BIGINT", "SMALLINT", "TINYINT", "FLOAT", "DOUBLE", "STRING",
                 "VARCHAR", "CHAR", "BOOLEAN", "BINARY", "DATE", "ARRAY", "MAP", "STRUCT", "UNIONTYPE",
                 "DEFAULT", "CONSTRAINT", "PRIMARY", "FOREIGN", "KEY", "REFERENCES", "ENABLE", "DISABLE",
                 "NOVALIDATE", "RELY", "CASCADE", "RESTRICT", "IF", "USE", "SHOW", "DESCRIBE", "EXPLAIN" -> true;
            default -> false;
        };
    }

    /**
     * 读取可空字符串列
     *
     * @param resultSet 结果集
     * @param column    列名
     * @return 值
     */
    public static String getString(ResultSet resultSet, String column) {
        try {
            return resultSet.getString(column);
        } catch (SQLException ex) {
            return null;
        }
    }

    /**
     * 读取可空整数列
     *
     * @param resultSet 结果集
     * @param column    列名
     * @return 值
     */
    public static Integer getInt(ResultSet resultSet, String column) {
        try {
            int value = resultSet.getInt(column);
            return resultSet.wasNull() ? null : value;
        } catch (SQLException ex) {
            return null;
        }
    }

    /**
     * 读取可空长整数列
     *
     * @param resultSet 结果集
     * @param column    列名
     * @return 值
     */
    public static Long getLong(ResultSet resultSet, String column) {
        try {
            long value = resultSet.getLong(column);
            return resultSet.wasNull() ? null : value;
        } catch (SQLException ex) {
            return null;
        }
    }

    /**
     * 读取可空布尔列
     *
     * @param resultSet 结果集
     * @param column    列名
     * @return 值
     */
    public static Boolean getBoolean(ResultSet resultSet, String column) {
        try {
            boolean value = resultSet.getBoolean(column);
            return resultSet.wasNull() ? null : value;
        } catch (SQLException ex) {
            return null;
        }
    }

    /**
     * 读取首行首列字符串
     *
     * @param resultSet 结果集
     * @return 值
     * @throws SQLException 异常
     */
    public static String firstString(ResultSet resultSet) throws SQLException {
        return resultSet.next() ? resultSet.getString(1) : null;
    }

    /**
     * 读取首行首列长整数
     *
     * @param resultSet 结果集
     * @return 值
     * @throws SQLException 异常
     */
    public static Long firstLong(ResultSet resultSet) throws SQLException {
        if (!resultSet.next()) {
            return null;
        }
        long value = resultSet.getLong(1);
        return resultSet.wasNull() ? null : value;
    }

    /**
     * 获取结果集列标签列表
     *
     * @param resultSet 结果集
     * @return 列标签列表
     * @throws SQLException 异常
     */
    public static List<String> columnLabels(ResultSet resultSet) throws SQLException {
        ResultSetMetaData metaData = resultSet.getMetaData();
        int count = metaData.getColumnCount();
        List<String> labels = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            labels.add(metaData.getColumnLabel(i));
        }
        return labels;
    }

    /**
     * 清理 Hive JDBC 返回的列标签。
     * <p>
     * Hive JDBC 在 {@code SELECT *} 等场景下返回带表限定的列标签（如 {@code t.col}），
     * 展示到结果表格时只保留列名部分。
     *
     * @param label 原始列标签
     * @return 清理后的列标签
     */
    public static String cleanColumnLabel(String label) {
        if (label == null) {
            return null;
        }
        int index = label.lastIndexOf('.');
        if (index < 0 || index == label.length() - 1) {
            return label;
        }
        String suffix = label.substring(index + 1);
        if (suffix.length() > 1 && suffix.startsWith("`") && suffix.endsWith("`")) {
            suffix = suffix.substring(1, suffix.length() - 1);
        }
        return suffix;
    }

    /**
     * 判断是否为系统数据库
     *
     * @param database 数据库名
     * @return 结果
     */
    public static boolean isSystemDatabase(String database) {
        return database != null && SYSTEM_DATABASES.contains(database.toLowerCase(Locale.ROOT));
    }
}
