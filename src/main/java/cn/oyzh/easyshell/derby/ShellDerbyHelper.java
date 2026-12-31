package cn.oyzh.easyshell.derby;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.query.derby.ShellDerbyExecuteResult;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyRecord;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.IOException;
import java.nio.file.DirectoryStream;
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
 * Derby 业务辅助工具。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public final class ShellDerbyHelper {

    /**
     * Derby 数据库目录标志文件。
     */
    public static final String SERVICE_PROPERTIES = "service.properties";

    /**
     * 构造ShellDerbyHelper实例
     */
    private ShellDerbyHelper() {
    }

    /**
     * 使用来源表元数据补齐查询结果字段信息。
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表
     * @param columns    查询结果字段
     * @throws SQLException 异常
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
                                            List<DerbyColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(tableName)
                || CollectionUtil.isEmpty(columns)) {
            return;
        }
        String sql = """
                SELECT C.COLUMNNAME, C.COLUMNDATATYPE, C.COLUMNDEFAULT, C.AUTOINCREMENTSTART, C.AUTOINCREMENTINC
                FROM SYS.SYSCOLUMNS C
                JOIN SYS.SYSTABLES T ON C.REFERENCEID = T.TABLEID
                JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?)
                  AND UPPER(T.TABLENAME) = UPPER(?)
                ORDER BY C.COLUMNNUMBER
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    DerbyColumn column = findColumn(columns, resultSet.getString("COLUMNNAME"));
                    if (column == null) {
                        continue;
                    }
                    applyColumnDataType(column, resultSet.getString("COLUMNDATATYPE"));
                    Object start = resultSet.getObject("AUTOINCREMENTSTART");
                    applyColumnDefault(column, resultSet.getString("COLUMNDEFAULT"), start != null);
                    if (start instanceof Number number) {
                        column.setIdentityStart(number.longValue());
                    }
                    Object increment = resultSet.getObject("AUTOINCREMENTINC");
                    if (increment instanceof Number number) {
                        column.setIdentityIncrement(number.longValue());
                    }
                }
            }
        }
    }

    /**
     * 解析 Derby 系统目录中的字段类型文本，填充字段类型、长度、精度与可空性。
     *
     * <p>例如 {@code VARCHAR(64) NOT NULL}、{@code DECIMAL(10,2)}、{@code INTEGER NOT NULL}。
     * Derby 会把 NOT NULL 附加在 COLUMNDATATYPE 文本末尾。</p>
     *
     * @param column   字段
     * @param dataType 目录中的类型文本
     */
    public static void applyColumnDataType(DerbyColumn column, String dataType) {
        if (StringUtil.isBlank(dataType)) {
            return;
        }
        String value = dataType.trim();
        boolean notNull = false;
        String upper = value.toUpperCase(Locale.ROOT);
        if (upper.endsWith(" NOT NULL")) {
            notNull = true;
            value = value.substring(0, value.length() - " NOT NULL".length()).trim();
        }
        column.setNullable(!notNull);
        // Derby 二进制定长/变长类型在目录中表现为 CHAR(n) FOR BIT DATA / VARCHAR(n) FOR BIT DATA，
        // 必须保留 FOR BIT DATA 标记，否则会退化成普通字符类型导致数据写入类型不匹配。
        String bitDataSuffix = " FOR BIT DATA";
        boolean bitData = value.toUpperCase(Locale.ROOT).endsWith(bitDataSuffix);
        if (bitData) {
            value = value.substring(0, value.length() - bitDataSuffix.length()).trim();
        }
        String base = value;
        String args = null;
        int left = value.indexOf('(');
        int right = value.lastIndexOf(')');
        if (left > 0 && right > left) {
            base = value.substring(0, left).trim();
            args = value.substring(left + 1, right).trim();
        }
        base = base.replaceAll("\\s+", " ").trim().toUpperCase(Locale.ROOT);
        if (bitData) {
            base = base + bitDataSuffix;
        }
        column.setType(base);
        if (StringUtil.isNotBlank(args)) {
            String[] parts = args.split(",");
            try {
                column.setSize(Integer.parseInt(parts[0].trim()));
            } catch (NumberFormatException ignore) {
            }
            if (parts.length > 1) {
                try {
                    column.setDigits(Integer.parseInt(parts[1].trim()));
                } catch (NumberFormatException ignore) {
                }
            }
        }
    }

    /**
     * 解析 Derby 系统目录中的默认值文本，识别生成列表达式与自增列。
     *
     * @param column       字段
     * @param defaultValue COLUMNDEFAULT 文本
     * @param identity     是否为自增/标识列
     */
    public static void applyColumnDefault(DerbyColumn column, String defaultValue, boolean identity) {
        column.setAutoIncrement(identity);
        // Derby 的自增列在 COLUMNDEFAULT 中存 GENERATED_BY_DEFAULT/GENERATED_ALWAYS，
        // 它不是 DEFAULT 子句，不能输出成 DEFAULT GENERATED_BY_DEFAULT。
        if (identity) {
            column.setDefaultValue(null);
            return;
        }
        if (StringUtil.isBlank(defaultValue)) {
            // 显式写入空默认值，固定原始快照，后续改默认值才能被识别为变更
            column.setDefaultValue(null);
            return;
        }
        String value = defaultValue.trim();
        String upperValue = value.toUpperCase(Locale.ROOT);
        if ("GENERATED_BY_DEFAULT".equals(upperValue) || "GENERATED_ALWAYS".equals(upperValue)) {
            column.setDefaultValue(null);
            return;
        }
        if (upperValue.startsWith("GENERATED ALWAYS AS")) {
            int left = value.indexOf('(');
            int right = value.lastIndexOf(')');
            String expression = left >= 0 && right > left
                    ? value.substring(left + 1, right).trim()
                    : value.substring("GENERATED ALWAYS AS".length()).trim();
            column.setGenerated(true);
            column.setGeneratedExpression(expression);
        } else {
            column.setDefaultValue(value);
        }
    }

    /**
     * 查找列
     *
     * @param columns 参数
     * @param name 名称
     * @return 处理结果
     */
    private static DerbyColumn findColumn(List<DerbyColumn> columns, String name) {
        for (DerbyColumn column : columns) {
            if (StringUtil.equalsIgnoreCase(column.getName(), name)) {
                return column;
            }
        }
        return null;
    }

    /**
     * 创建 Derby 连接配置。host 语义按 urlMode 分派：file=嵌入式数据库目录，mem=内存库，tcp=主机名。
     *
     * @param connect shell连接
     * @return Derby 连接配置
     */
    public static ShellDerbyConnConfig connConfig(ShellConnect connect) {
        ShellDerbyConnConfig config = new ShellDerbyConnConfig();
        ShellDBProviderConfig.apply(config, connect, "Derby");
        Properties environment = parseEnvironment(connect.getEnvironment());
        String urlMode = environment.getProperty("urlMode",
                environment.getProperty("url_mode", "file"));
        config.setUrlMode(urlMode);
        if ("tcp".equalsIgnoreCase(urlMode)) {
            // 网络模式下 host 可能为 host:port 合并格式
            config.setHost(connect.hostIp());
            int port = connect.hostPort();
            config.setPort(port > 0 ? port : null);
            config.setUseSSL(connect.isSSLMode());
            config.setDatabase(connect.getDatabase());
        } else {
            // 嵌入式模式 host 为数据库目录，内存模式 host 为库名
            config.setHost(connect.getHost());
        }
        config.setUser(connect.getUser());
        config.setPassword(connect.getPassword());
        config.setReadOnly(connect.isReadonly());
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
     * 将用户输入的路径规范化为 Derby 嵌入式数据库目录。
     * Derby 嵌入式库本身是一个目录，不需要追加任何文件后缀。
     *
     * @param filePath 目录路径
     * @return 数据库目录
     */
    public static Path databasePath(String filePath) {
        if (StringUtil.isBlank(filePath)) {
            throw new IllegalArgumentException("Derby database path is empty");
        }
        return Path.of(filePath.trim()).toAbsolutePath().normalize();
    }

    /**
     * 判断目录是否已经是 Derby 数据库目录。
     *
     * @param directory 目录
     * @return 是否为 Derby 数据库目录
     */
    public static boolean isDatabaseDirectory(Path directory) {
        return directory != null && Files.isDirectory(directory)
                && Files.isRegularFile(directory.resolve(SERVICE_PROPERTIES));
    }

    /**
     * 判断目录是否为空目录。
     *
     * @param directory 目录
     * @return 是否为空目录
     */
    public static boolean isEmptyDirectory(Path directory) {
        if (directory == null || !Files.isDirectory(directory)) {
            return false;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            return !stream.iterator().hasNext();
        } catch (IOException ex) {
            return false;
        }
    }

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
                throw new IllegalArgumentException("Invalid Derby environment line: " + line);
            }
            String key = value.substring(0, index).trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException("Invalid Derby environment line: " + line);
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
     * 从 SAVEPOINT / RELEASE SAVEPOINT / ROLLBACK TO SAVEPOINT 语句中提取保存点名称。
     *
     * <p>Derby 不支持 SQL 层的 SAVEPOINT 语法，只能通过 JDBC Savepoint API 实现，
     * 因此需要在执行前解析出名称并转交连接对象。</p>
     *
     * @param sql SQL 语句
     * @return 保存点名称，非相关语句返回 null
     */
    public static String savepointName(String sql) {
        if (sql == null) {
            return null;
        }
        String content = stripLeadingComments(sql).trim().replaceAll(";\\s*$", "").trim();
        String upper = content.toUpperCase(Locale.ROOT);
        String rest;
        if (isCommand(upper, "SAVEPOINT")) {
            rest = content.substring("SAVEPOINT".length()).trim();
            if (rest.toUpperCase(Locale.ROOT).startsWith("IDENTIFIER")) {
                rest = rest.substring("IDENTIFIER".length()).trim();
            }
        } else if (isCommand(upper, "RELEASE")) {
            rest = content.substring("RELEASE".length()).trim();
            if (rest.toUpperCase(Locale.ROOT).startsWith("SAVEPOINT")) {
                rest = rest.substring("SAVEPOINT".length()).trim();
            }
        } else if (isCommand(upper, "ROLLBACK")) {
            rest = content.substring("ROLLBACK".length()).trim();
            if (rest.toUpperCase(Locale.ROOT).startsWith("TRANSACTION")) {
                rest = rest.substring("TRANSACTION".length()).trim();
            }
            if (rest.toUpperCase(Locale.ROOT).startsWith("TO")) {
                rest = rest.substring(2).trim();
            }
            if (rest.toUpperCase(Locale.ROOT).startsWith("SAVEPOINT")) {
                rest = rest.substring("SAVEPOINT".length()).trim();
            }
        } else {
            return null;
        }
        if (rest.isEmpty()) {
            return null;
        }
        if ((rest.startsWith("\"") && rest.endsWith("\"")) || (rest.startsWith("`") && rest.endsWith("`"))
                || (rest.startsWith("[") && rest.endsWith("]"))) {
            return rest.substring(1, rest.length() - 1);
        }
        return rest;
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
     * 包装Derby标识符。
     *
     * @param name 名称
     * @return 标识符
     */
    public static String quote(String name) {
        return DBUtil.wrap(name, DBDialect.DERBY);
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
    public static String formatResult(ShellDerbyExecuteResult result) {
        if (result == null) {
            return "";
        }
        if (result.getColumns().isEmpty()) {
            return "OK";
        }
        List<String> headers = result.getColumns().stream().map(column -> displayValue(column.getName())).toList();
        List<List<String>> rows = new ArrayList<>();
        List<DerbyRecord> records = result.getRecords();
        for (DerbyRecord record : records) {
            List<String> row = new ArrayList<>();
            for (DerbyColumn column : result.getColumns()) {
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
    public static String formatResults(DBQueryResults<ShellDerbyExecuteResult> results) {
        if (results == null) {
            return "";
        }
        if (!results.isSuccess()) {
            return "ERROR: " + results.getErrMsg();
        }
        StringBuilder builder = new StringBuilder();
        List<ShellDerbyExecuteResult> resultItems = results.getResults() == null ? List.of() : results.getResults();
        for (ShellDerbyExecuteResult result : resultItems) {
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
}
