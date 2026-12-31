package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbExecuteResult;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Hsqldb 业务辅助工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellHsqldbHelper {

    /**
     * 标准 Hsqldb 脚本首行的库唯一名前缀。
     */
    private static final String SCRIPT_UNIQUE_NAME_PREFIX = "SET DATABASE UNIQUE NAME";

    /**
     * 构造ShellHsqldbHelper实例
     */
    private ShellHsqldbHelper() {
    }

    /**
     * 使用来源表元数据补齐查询结果字段信息。
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表
     * @param columns    查询结果字段
     * @throws SQLException 异常
     */
    public static void enrichColumnMetadata(Connection connection, String schema, String tableName,
                                            List<HsqldbColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(tableName)
                || CollectionUtil.isEmpty(columns)) {
            return;
        }
        String sql = """
                SELECT COLUMN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, NUMERIC_PRECISION,
                       NUMERIC_SCALE, COLUMN_DEFAULT, IS_NULLABLE, IS_IDENTITY,
                       IS_GENERATED, GENERATION_EXPRESSION
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = ?
                  AND TABLE_NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    HsqldbColumn column = findColumn(columns, resultSet.getString("COLUMN_NAME"));
                    if (column == null) {
                        continue;
                    }
                    String type = resultSet.getString("DATA_TYPE");
                    if (StringUtil.isNotBlank(type)) {
                        column.setType(type);
                    }
                    Integer size = number(resultSet.getObject("CHARACTER_MAXIMUM_LENGTH"));
                    if (size == null) {
                        size = number(resultSet.getObject("NUMERIC_PRECISION"));
                    }
                    column.setSize(size);
                    column.setDigits(number(resultSet.getObject("NUMERIC_SCALE")));
                    column.setNullable(!"NO".equalsIgnoreCase(resultSet.getString("IS_NULLABLE")));
                    column.setDefaultValue(resultSet.getString("COLUMN_DEFAULT"));
                    column.setAutoIncrement("YES".equalsIgnoreCase(resultSet.getString("IS_IDENTITY")));
                    boolean generated = "ALWAYS".equalsIgnoreCase(
                            resultSet.getString("IS_GENERATED"));
                    column.setGenerated(generated);
                    if (generated) {
                        column.setGeneratedExpression(
                                resultSet.getString("GENERATION_EXPRESSION"));
                    }
                }
            }
        }
    }

    /**
     * 查找列
     *
     * @param columns 参数
     * @param name 名称
     * @return 处理结果
     */
    private static HsqldbColumn findColumn(List<HsqldbColumn> columns, String name) {
        for (HsqldbColumn column : columns) {
            if (StringUtil.equalsIgnoreCase(column.getName(), name)) {
                return column;
            }
        }
        return null;
    }

    /**
     * 获取数值
     *
     * @param value 值
     * @return 处理结果
     */
    private static Integer number(Object value) {
        if (!(value instanceof Number number)) {
            return null;
        }
        long result = number.longValue();
        return result < Integer.MIN_VALUE || result > Integer.MAX_VALUE
                ? null : (int) result;
    }

    /**
     * 创建 Hsqldb 连接配置。host 语义按 urlMode 分派：file=文件路径，mem=库名，tcp=主机名。
     *
     * @param connect shell连接
     * @return Hsqldb 连接配置
     */
    public static ShellHsqldbConnConfig connConfig(ShellConnect connect) {
        ShellHsqldbConnConfig config = new ShellHsqldbConnConfig();
        ShellDBProviderConfig.apply(config, connect, "Hsqldb");
        Properties environment = parseEnvironment(connect.getEnvironment());
        String urlMode = environment.getProperty("urlMode",
                environment.getProperty("url_mode", "file"));
        config.setUrlMode(urlMode);
        if ("tcp".equalsIgnoreCase(urlMode) || "hsql".equalsIgnoreCase(urlMode)
                || "hsqls".equalsIgnoreCase(urlMode) || "server".equalsIgnoreCase(urlMode)) {
            // 远程模式下 host 可能为 host:port 合并格式
            config.setHost(connect.hostIp());
            int port = connect.hostPort();
            config.setPort(port > 0 ? port : null);
            config.setUseSSL(connect.isSSLMode());
            config.setDatabase(connect.getDatabase());
        } else {
            // 文件模式 host 为路径，内存模式 host 为库名
            config.setHost(connect.getHost());
        }
        config.setUser(connect.getUser());
        config.setPassword(connect.getPassword());
        config.setReadOnly(connect.isReadonly());
        config.setUrlMode(environment.getProperty("urlMode",
                environment.getProperty("url_mode", "file")));
        config.setCreateIfMissing(parseBoolean(environment.getProperty("createIfMissing",
                environment.getProperty("create_if_missing", "false"))));
        config.setEnv(connect.getEnvironment());
        return config;
    }

    /**
     * 获取默认连接环境。
     *
     * @return 环境内容
     */
    public static String defaultEnvironment() {
        return """
                urlMode=file
                createIfMissing=false
                """;
    }

    /**
     * 将用户输入的文件路径转换为 Hsqldb 数据库基名。支持直接传入并剥离 .script/.properties 后缀。
     *
     * @param filePath 文件路径
     * @return 数据库基名
     */
    public static Path databasePath(String filePath) {
        if (StringUtil.isBlank(filePath)) {
            throw new IllegalArgumentException("Database file path is empty");
        }
        String path = filePath.trim();
        String lower = path.toLowerCase(Locale.ROOT);
        for (String suffix : new String[]{".script", ".properties", ".lck", ".log", ".lobs", ".data", ".backup", ".temp"}) {
            if (lower.endsWith(suffix)) {
                path = path.substring(0, path.length() - suffix.length());
                break;
            }
        }
        return Path.of(path).toAbsolutePath().normalize();
    }

    /**
     * 判断路径是否指向 Hsqldb 脚本或属性文件。
     *
     * @param filePath 文件路径
     * @return 是否为数据库文件
     */
    public static boolean isDatabaseFile(String filePath) {
        if (filePath == null) {
            return false;
        }
        String lower = filePath.trim().toLowerCase(Locale.ROOT);
        return lower.endsWith(".script") || lower.endsWith(".properties");
    }

    /**
     * 判断数据库基名是否存在任意 Hsqldb 数据库文件。
     *
     * @param databasePath 数据库基名
     * @return 是否存在
     */
    public static boolean databaseExists(Path databasePath) {
        return Files.isRegularFile(actualFile(databasePath))
                || Files.isRegularFile(Path.of(databasePath + ".properties"));
    }

    /**
     * 获取数据库基名对应的脚本文件。
     *
     * @param databasePath 数据库基名
     * @return 实际文件路径
     */
    public static Path actualFile(Path databasePath) {
        return Path.of(databasePath + ".script");
    }

    /**
     * 判断脚本文件是否为空文件或未初始化的残缺脚本。
     * <p>标准 Hsqldb 脚本首行为 {@code SET DATABASE UNIQUE NAME <库唯一名>}，唯一名不应为空。
     * 空文件、仅空白文件，以及唯一名为空的脚本会让 Hsqldb 误判为已有数据库：因找不到用户报
     * {@code not found: SA}，或再次打开时报 {@code unexpected end of statement}，
     * 且失败后仍会把残缺状态回写脚本，因此必须在连接前识别并拦截。</p>
     *
     * @param scriptFile 脚本文件
     * @return 是否为空或未初始化的脚本
     */
    public static boolean isInvalidScript(Path scriptFile) {
        if (scriptFile == null || !Files.isRegularFile(scriptFile)) {
            return false;
        }
        try {
            if (Files.size(scriptFile) == 0L) {
                return true;
            }
            try (BufferedReader reader = Files.newBufferedReader(scriptFile, StandardCharsets.ISO_8859_1)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String text = line.trim();
                    if (text.isEmpty()) {
                        continue;
                    }
                    if (text.startsWith(SCRIPT_UNIQUE_NAME_PREFIX)) {
                        return text.substring(SCRIPT_UNIQUE_NAME_PREFIX.length()).isBlank();
                    }
                    return false;
                }
            }
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * 判断基名下的脚本缺失或未初始化时是否可以作为残文件安全重置。
     * <p>仅当脚本不存在、为空或未初始化，且不存在数据、备份、Lob 文件时允许重置，
     * 避免误删可能含有数据的数据库文件。</p>
     *
     * @param databasePath 数据库基名
     * @return 是否可重置
     */
    public static boolean canReinitialize(Path databasePath) {
        Path script = actualFile(databasePath);
        if (Files.exists(script) && !isInvalidScript(script)) {
            return false;
        }
        for (String suffix : new String[]{".data", ".backup", ".lobs"}) {
            if (Files.exists(Path.of(databasePath + suffix))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 清理未初始化数据库基名下的 Hsqldb 文件，供驱动按新建库重新初始化。
     *
     * @param databasePath 数据库基名
     */
    public static void resetInvalidDatabase(Path databasePath) {
        for (String suffix : new String[]{".script", ".properties", ".lck", ".log", ".tmp"}) {
            Path file = Path.of(databasePath + suffix);
            try {
                Files.deleteIfExists(file);
            } catch (IOException ex) {
                throw new IllegalArgumentException("Failed to reset invalid Hsqldb database file: " + file, ex);
            }
        }
    }

    /**
     * 获取环境布尔值。
     *
     * @param env          环境内容
     * @param key          键
     * @param defaultValue 默认值
     * @return 值
     */
    public static boolean environmentBoolean(String env, String key, boolean defaultValue) {
        String value = parseEnvironment(env).getProperty(key);
        return value == null ? defaultValue : parseBoolean(value);
    }

    /**
     * 设置环境参数，保留原有注释与顺序。
     *
     * @param env   环境内容
     * @param key   键
     * @param value 值
     * @return 新环境内容
     */
    public static String setEnvironmentValue(String env, String key, String value) {
        if (StringUtil.isBlank(key) || value == null) {
            return env == null ? "" : env;
        }
        String[] lines = (env == null ? "" : env).split("\\R", -1);
        boolean replaced = false;
        StringBuilder builder = new StringBuilder();
        for (String line : lines) {
            String trimmed = line.trim();
            int index = trimmed.indexOf('=');
            if (!replaced && index > 0 && key.equals(trimmed.substring(0, index).trim())) {
                builder.append(key).append('=').append(value);
                replaced = true;
            } else {
                builder.append(line);
            }
            builder.append(System.lineSeparator());
        }
        if (!replaced) {
            builder.append(key).append('=').append(value).append(System.lineSeparator());
        }
        return builder.toString();
    }

    /**
     * 删除环境参数。
     *
     * @param env 环境内容
     * @param key 键
     * @return 新环境内容
     */
    public static String removeEnvironmentValue(String env, String key) {
        if (StringUtil.isBlank(env) || StringUtil.isBlank(key)) {
            return env == null ? "" : env;
        }
        StringBuilder builder = new StringBuilder();
        for (String line : env.split("\\R", -1)) {
            String trimmed = line.trim();
            int index = trimmed.indexOf('=');
            if (index > 0 && key.equals(trimmed.substring(0, index).trim())) {
                continue;
            }
            builder.append(line).append(System.lineSeparator());
        }
        return builder.toString();
    }

    /**
     * 解析环境参数。
     *
     * @param env 环境内容
     * @return JDBC属性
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
                throw new IllegalArgumentException("Invalid Hsqldb environment line: " + line);
            }
            String key = value.substring(0, index).trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException("Invalid Hsqldb environment line: " + line);
            }
            properties.setProperty(key, value.substring(index + 1).trim());
        }
        return properties;
    }

    /**
     * 解析布尔配置，兼容0/1写法。
     *
     * @param value 值
     * @return 结果
     */
    private static boolean parseBoolean(String value) {
        return "1".equals(value) || Boolean.parseBoolean(value)
                || "yes".equalsIgnoreCase(value) || "on".equalsIgnoreCase(value);
    }

    /**
     * 是否显式事务控制语句。
     *
     * @param sql SQL
     * @return 结果
     */
    public static boolean isTransactionControl(String sql) {
        return transactionCommand(sql) != null;
    }

    /**
     * 获取显式事务控制命令。
     *
     * @param sql SQL
     * @return 命令，非事务语句返回null
     */
    public static String transactionCommand(String sql) {
        if (sql == null) {
            return null;
        }
        String content = stripLeadingComments(sql).trim().toUpperCase(Locale.ROOT);
        if (isCommand(content, "ROLLBACK") && rollbackToSavepoint(content)) {
            return "ROLLBACK_TO";
        }
        for (String command : new String[]{"BEGIN", "COMMIT", "END", "ROLLBACK", "SAVEPOINT", "RELEASE"}) {
            if (isCommand(content, command)) {
                return command;
            }
        }
        return null;
    }

    /**
     * 判断是否为命令
     *
     * @param content 参数
     * @param command 命令
     * @return 是否满足条件
     */
    private static boolean isCommand(String content, String command) {
        if (!content.startsWith(command)) {
            return false;
        }
        if (content.length() == command.length()) {
            return true;
        }
        char next = content.charAt(command.length());
        return Character.isWhitespace(next) || next == ';';
    }

    /**
     * 将rollback转换为Savepoint
     *
     * @param content 参数
     * @return 是否满足条件
     */
    private static boolean rollbackToSavepoint(String content) {
        String value = content.substring("ROLLBACK".length()).trim();
        if (value.startsWith("TRANSACTION")) {
            value = value.substring("TRANSACTION".length()).trim();
        }
        return value.startsWith("TO");
    }

    /**
     * 获取stripLeadingComments
     *
     * @param sql SQL
     * @return 结果字符串
     */
    private static String stripLeadingComments(String sql) {
        int index = 0;
        while (index < sql.length()) {
            while (index < sql.length() && Character.isWhitespace(sql.charAt(index))) {
                index++;
            }
            if (index + 1 < sql.length() && sql.charAt(index) == '-' && sql.charAt(index + 1) == '-') {
                int lineEnd = sql.indexOf('\n', index + 2);
                index = lineEnd < 0 ? sql.length() : lineEnd + 1;
                continue;
            }
            if (index + 1 < sql.length() && sql.charAt(index) == '/' && sql.charAt(index + 1) == '*') {
                int blockEnd = sql.indexOf("*/", index + 2);
                if (blockEnd < 0) {
                    return sql.substring(index);
                }
                index = blockEnd + 2;
                continue;
            }
            break;
        }
        return sql.substring(index);
    }

    /**
     * 包装Hsqldb标识符。
     *
     * @param name 名称
     * @return 标识符
     */
    public static String quote(String name) {
        return DBUtil.wrap(name, DBDialect.HSQLDB);
    }

    /**
     * 格式化显示值。
     *
     * @param value 值
     * @return 文本
     */
    public static String displayValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof byte[] bytes) {
            StringBuilder builder = new StringBuilder("X'");
            for (byte item : bytes) {
                builder.append(String.format(Locale.ROOT, "%02X", item));
            }
            return builder.append("'").toString();
        }
        return String.valueOf(value);
    }

    /**
     * 格式化终端结果。
     *
     * @param result 查询结果
     * @return 文本表格
     */
    public static String formatResult(ShellHsqldbExecuteResult result) {
        if (result == null) {
            return "";
        }
        if (result.getColumns().isEmpty()) {
            return "OK";
        }
        List<String> headers = result.getColumns().stream().map(column -> displayValue(column.getName())).toList();
        List<List<String>> rows = new ArrayList<>();
        List<HsqldbRecord> records = result.getRecords();
        for (HsqldbRecord record : records) {
            List<String> row = new ArrayList<>();
            for (HsqldbColumn column : result.getColumns()) {
                row.add(displayValue(record.getValue(column)));
            }
            rows.add(row);
        }
        int columnCount = headers.size();
        int[] widths = new int[columnCount];
        for (int index = 0; index < columnCount; index++) {
            widths[index] = headers.get(index).length();
            for (List<String> row : rows) {
                widths[index] = Math.max(widths[index], row.get(index).length());
            }
        }
        StringBuilder builder = new StringBuilder();
        appendRow(builder, headers, widths);
        for (int index = 0; index < columnCount; index++) {
            builder.append("-".repeat(widths[index])).append("  ");
        }
        builder.append(System.lineSeparator());
        for (List<String> row : rows) {
            appendRow(builder, row, widths);
        }
        builder.append("#").append(result.getCount()).append(" row(s) in set");
        if (result.getUsedMs() > 0) {
            builder.append(" (").append(result.getUsedMs()).append(" ms)");
        }
        return builder.toString();
    }

    /**
     * 格式化多语句结果。
     *
     * @param results 结果集合
     * @return 文本
     */
    public static String formatResults(DBQueryResults<ShellHsqldbExecuteResult> results) {
        if (results == null) {
            return "";
        }
        if (!results.isSuccess()) {
            return "ERROR: " + results.getErrMsg();
        }
        StringBuilder builder = new StringBuilder();
        List<ShellHsqldbExecuteResult> resultItems = results.getResults() == null ? List.of() : results.getResults();
        for (ShellHsqldbExecuteResult result : resultItems) {
            if (StringUtil.isNotEmpty(builder)) {
                builder.append(System.lineSeparator());
            }
            if (!result.isSuccess()) {
                builder.append("ERROR: ").append(result.getMsg());
            } else if (result.getUpdateCount() > 0) {
                builder.append("Query OK, ").append(result.getUpdateCount()).append(" rows affected");
                if (result.getUsedMs() > 0) {
                    builder.append(" (").append(result.getUsedMs()).append(" ms)");
                }
            } else {
                builder.append(formatResult(result));
            }
        }
        return builder.toString();
    }

    /**
     * 追加行
     *
     * @param builder 构建器
     * @param values 值列表
     * @param widths 参数
     */
    private static void appendRow(StringBuilder builder, List<String> values, int[] widths) {
        for (int index = 0; index < values.size(); index++) {
            builder.append(String.format(Locale.ROOT, "%-" + (widths[index] + 2) + "s", values.get(index)));
        }
        builder.append(System.lineSeparator());
    }

    /**
     * 生成例程参数或返回值的类型定义。
     *
     * @param param 参数
     * @return 类型定义
     */
    public static String routineType(DBRoutineParam param) {
        String type = param.getType();
        if (StringUtil.isBlank(type)) {
            return "";
        }
        type = type.trim();
        if (type.contains("(")) {
            return type;
        }
        Integer size = param.getSize();
        if (size == null && DBColumnFieldManager.supportSize(DBDialect.HSQLDB, type)) {
            size = DBColumnFieldManager.suggestSize(DBDialect.HSQLDB, type);
        }
        if (DBColumnFieldManager.supportSize(DBDialect.HSQLDB, type)) {
            if (size == null) {
                size = type.toUpperCase(Locale.ROOT).contains("VARYING") ? 255 : 1;
            }
            StringBuilder builder = new StringBuilder(type).append('(').append(size);
            if (DBColumnFieldManager.supportDigits(DBDialect.HSQLDB, type) && param.getDigits() != null) {
                builder.append(',').append(param.getDigits());
            }
            return builder.append(')').toString();
        }
        if (size != null && DBColumnFieldManager.supportDigits(DBDialect.HSQLDB, type)) {
            return type + "(" + size + ")";
        }
        return type;
    }
}
