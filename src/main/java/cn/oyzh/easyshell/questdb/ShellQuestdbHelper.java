package cn.oyzh.easyshell.questdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * QuestDB 连接辅助工具。
 * <p>
 * QuestDB 通过 PostgreSQL 线协议对外提供 JDBC 访问，驱动复用 {@code org.postgresql.Driver}，
 * 但 SQL 方言与时序语义与 PostgreSQL 有明显差异，因此在这里统一处理 URL 拼装、
 * 标识符/字面量转义与实测约束（如 simple 查询模式）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellQuestdbHelper {

    /**
     * QuestDB JDBC URL 前缀（PostgreSQL 线协议）
     */
    public static final String URL_PREFIX = "jdbc:postgresql://";

    /**
     * QuestDB PostgreSQL 线协议默认端口
     */
    public static final int DEFAULT_PORT = 8812;

    /**
     * QuestDB HTTP 控制台默认端口
     */
    public static final int DEFAULT_HTTP_PORT = 9000;

    /**
     * QuestDB 默认数据库名称（线协议不校验库名，未填时使用该默认值）
     */
    public static final String DEFAULT_DATABASE = "qdb";

    /**
     * QuestDB 默认用户
     */
    public static final String DEFAULT_USER = "admin";

    /**
     * QuestDB 默认密码
     */
    public static final String DEFAULT_PASSWORD = "quest";

    /**
     * QuestDB 标识符最大长度（实测 {@code SHOW max_identifier_length} 为 63）
     */
    public static final int MAX_IDENTIFIER_LENGTH = 63;

    /**
     * 默认连接参数（simple 查询模式：QuestDB 的扩展协议绑定参数存在兼容问题）
     */
    public static final String DEFAULT_PARAMS = "preferQueryMode=simple";

    /**
     * 私有构造，禁止实例化
     */
    private ShellQuestdbHelper() {
    }

    /**
     * 构造 QuestDB 连接配置。
     *
     * @param connect 连接对象
     * @return 连接配置
     */
    public static ShellQuestdbConnConfig connConfig(ShellConnect connect) {
        ShellQuestdbConnConfig config = new ShellQuestdbConnConfig();
        ShellDBProviderConfig.apply(config, connect, "QUESTDB");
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
     *
     * @param config 连接配置
     * @return JDBC URL
     */
    public static String connectionUrl(ShellQuestdbConnConfig config) {
        if (config == null) {
            return null;
        }
        if (StringUtil.isNotBlank(config.getUrl())) {
            return config.getUrl();
        }
        String host = StringUtil.blankToDefault(config.getHost(), "127.0.0.1").trim();
        int port = config.getPort() == null || config.getPort() <= 0 ? DEFAULT_PORT : config.getPort();
        String database = StringUtil.blankToDefault(config.getDatabase(), DEFAULT_DATABASE).trim();
        return URL_PREFIX + host + ":" + port + "/" + database + "?" + DEFAULT_PARAMS;
    }

    /**
     * 默认环境参数（QuestDB 无需额外 JDBC 参数，simple 查询模式已固定在 URL 中）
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
        return "\"" + name.replace("\"", "\"\"") + "\"";
    }

    /**
     * 转义字符串字面量（单引号内部单引号翻倍）。
     *
     * @param value 字符串
     * @return 字面量内容（不含两侧单引号）
     */
    public static String escapeLiteral(String value) {
        if (value == null) {
            return null;
        }
        return value.replace("'", "''");
    }

    /**
     * 是否为 QuestDB 保留关键字（用于标识符判断）。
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
                 "BY", "LIMIT", "OFFSET", "AND", "OR", "NOT", "NULL", "TRUE", "FALSE", "AS", "JOIN",
                 "ON", "UNION", "ALL", "DISTINCT", "CASE", "WHEN", "THEN", "ELSE", "END", "IN", "IS",
                 "LIKE", "BETWEEN", "EXISTS", "CREATE", "DROP", "ALTER", "INSERT", "UPDATE", "DELETE",
                 "VALUES", "INTO", "SET", "WITH", "ASC", "DESC", "SAMPLE", "LATEST", "PARTITION",
                 "RENAME", "TRUNCATE", "VIEW", "SYMBOL", "STRING", "LONG", "INT", "SHORT", "BYTE",
                 "FLOAT", "DOUBLE", "BOOLEAN", "CHAR", "DATE", "UUID", "BINARY", "TABLE_TYPE", "TYPE" -> true;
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
     * 读取结果集首列首行字符串
     *
     * @param resultSet 结果集
     * @return 值，无数据返回 null
     */
    public static String firstString(ResultSet resultSet) throws SQLException {
        if (resultSet != null && resultSet.next()) {
            return resultSet.getString(1);
        }
        return null;
    }

    /**
     * 读取结果集首列首行长整数
     *
     * @param resultSet 结果集
     * @return 值，无数据返回 null
     */
    public static Long firstLong(ResultSet resultSet) throws SQLException {
        if (resultSet != null && resultSet.next()) {
            long value = resultSet.getLong(1);
            return resultSet.wasNull() ? null : value;
        }
        return null;
    }

    /**
     * 读取结果集列标签列表
     *
     * @param resultSet 结果集
     * @return 列标签列表
     */
    public static List<String> columnLabels(ResultSet resultSet) throws SQLException {
        List<String> labels = new ArrayList<>();
        if (resultSet != null) {
            ResultSetMetaData metaData = resultSet.getMetaData();
            for (int index = 1; index <= metaData.getColumnCount(); index++) {
                String label = metaData.getColumnLabel(index);
                labels.add(StringUtil.isBlank(label) ? metaData.getColumnName(index) : label);
            }
        }
        return labels;
    }
}
