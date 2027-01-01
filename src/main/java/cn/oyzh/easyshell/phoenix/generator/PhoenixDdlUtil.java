package cn.oyzh.easyshell.phoenix.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.object.PhoenixIndex;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;

import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Apache Phoenix DDL 工具。
 * <p>
 * Phoenix 使用标准双引号标识符；标识符与列名保持大小写敏感。默认模式没有名称，
 * 界面以 {@code DEFAULT} 表示，生成 SQL 时不输出模式前缀。表必须有主键，
 * 表选项直接以 {@code KEY=value} 列在列定义括号之后。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class PhoenixDdlUtil {

    /**
     * 默认模式伪名称
     */
    public static final String DEFAULT_SCHEMA = "DEFAULT";

    /**
     * Phoenix 系统模式
     */
    public static final String SYSTEM_SCHEMA = "SYSTEM";

    private static final Pattern INDEX_STATEMENT = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(LOCAL\\s+|GLOBAL\\s+)?INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?" +
                    "(\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)\\s+ON\\s+" +
                    "((?:\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)(?:\\s*\\.\\s*(?:\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*))?)" +
                    "\\s*\\(([^)]*)\\)" +
                    "(?:\\s+INCLUDE\\s*\\(([^)]*)\\))?" +
                    "(?:\\s+(ASYNC))?" +
                    "(?:\\s+WHERE\\s+(.+?))?" +
                    "\\s*;?\\s*$");

    /**
     * 列定义关键字
     */
    private static final Pattern COLUMN_ATTRIBUTE = Pattern.compile(
            "(?i)\\s+(GENERATED|DEFAULT|NOT\\s+NULL|NULL|PRIMARY\\s+KEY|CONSTRAINT|REFERENCES|CHECK|UNIQUE)");

    private PhoenixDdlUtil() {
    }

    /**
     * 判断是否为默认模式伪名称
     *
     * @param schema 模式
     * @return 结果
     */
    public static boolean isDefaultSchema(String schema) {
        return StringUtil.isBlank(schema) || DEFAULT_SCHEMA.equalsIgnoreCase(schema.trim());
    }

    /**
     * 判断是否为系统模式
     *
     * @param schema 模式
     * @return 结果
     */
    public static boolean isSystemSchema(String schema) {
        return StringUtil.isNotBlank(schema) && SYSTEM_SCHEMA.equalsIgnoreCase(schema.trim());
    }

    /**
     * 包装标识符
     *
     * @param identifier 标识符
     * @return 处理结果
     */
    public static String quote(String identifier) {
        String value = StringUtil.blankToDefault(identifier, "").trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    /**
     * 去处标识符包装
     *
     * @param identifier 标识符
     * @return 处理结果
     */
    public static String unquote(String identifier) {
        String value = StringUtil.blankToDefault(identifier, "").trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        return value;
    }

    /**
     * 生成限定对象名，默认模式不输出模式前缀
     *
     * @param schema 模式
     * @param name   对象名
     * @return 处理结果
     */
    public static String qualified(String schema, String name) {
        if (isDefaultSchema(schema)) {
            return quote(name);
        }
        return quote(schema) + "." + quote(name);
    }

    /**
     * 生成字符串字面量
     *
     * @param value 值
     * @return 处理结果
     */
    public static String literal(String value) {
        return "'" + StringUtil.blankToDefault(value, "").replace("'", "''") + "'";
    }

    /**
     * 校验名称非空
     *
     * @param name 名称
     */
    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Phoenix object name must not be empty");
        }
    }

    /**
     * 去除语句末尾分号
     *
     * @param sql SQL
     * @return 处理结果
     */
    public static String stripSemicolon(String sql) {
        if (sql == null) {
            return null;
        }
        String value = sql.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }

    /**
     * 有效字段集合
     *
     * @param columns 字段集合
     * @return 处理结果
     */
    public static List<DBColumn> effectiveColumns(List<? extends DBColumn> columns) {
        List<DBColumn> list = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null && !column.isDeleted()) {
                    list.add(column);
                }
            }
        }
        return list;
    }

    /**
     * 字段定义（用于 CREATE TABLE / ALTER TABLE ADD）
     *
     * @param column 字段
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column) {
        if (column == null) {
            throw new IllegalArgumentException("Phoenix column must not be null");
        }
        if (column.isGenerated()) {
            throw new IllegalArgumentException("Phoenix does not support generated columns: " + column.getName());
        }
        StringBuilder sql = new StringBuilder(quote(column.getName())).append(' ').append(ddlType(column));
        String defaultSql = defaultValueSql(column.getDefaultValue());
        if (StringUtil.isNotBlank(defaultSql)) {
            sql.append(" DEFAULT ").append(defaultSql);
        }
        return sql.toString();
    }

    /**
     * 生成字段类型 DDL
     *
     * @param column 字段
     * @return 处理结果
     */
    public static String ddlType(DBColumn column) {
        String raw = column == null || column.getType() == null ? "" : column.getType().trim();
        if (raw.isEmpty()) {
            return "VARCHAR";
        }
        String upperRaw = raw.toUpperCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
        Matcher arrayMatcher = Pattern.compile("(?i)^ARRAY\\s*\\((.+)\\)$").matcher(upperRaw);
        if (arrayMatcher.matches()) {
            return arrayMatcher.group(1).trim() + " ARRAY";
        }
        if (upperRaw.endsWith(" ARRAY")) {
            return upperRaw;
        }
        if (upperRaw.endsWith("[]")) {
            return upperRaw.substring(0, upperRaw.length() - 2).trim() + " ARRAY";
        }
        String base = raw;
        String params = "";
        int index = raw.indexOf('(');
        if (index > 0) {
            base = raw.substring(0, index).trim();
            params = raw.substring(index).trim().replaceAll("\\s+", "");
        }
        String upper = base.toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        switch (upper) {
            case "INT", "INT4", "INTEGER", "MEDIUMINT":
                return "INTEGER";
            case "INT8", "BIGINT", "LONG":
                return "BIGINT";
            case "INT2", "SMALLINT", "SHORT":
                return "SMALLINT";
            case "TINYINT", "BYTE":
                return "TINYINT";
            case "BOOL", "BOOLEAN":
                return "BOOLEAN";
            case "FLOAT", "FLOAT4", "REAL":
                return "FLOAT";
            case "FLOAT8", "DOUBLE", "DOUBLE PRECISION":
                return "DOUBLE";
            case "DECIMAL", "NUMERIC", "NUMBER", "DEC": {
                Integer size = column.getSize();
                Integer digits = column.getDigits();
                if (size != null && size > 0) {
                    int scale = digits != null && digits >= 0 ? Math.min(digits, size) : 0;
                    return "DECIMAL(" + size + ", " + scale + ")";
                }
                if (params.matches("\\(\\d+(,\\d+)?\\)")) {
                    return "DECIMAL" + params.replace(",", ", ");
                }
                return "DECIMAL";
            }
            case "VARCHAR", "CHARACTER VARYING", "NVARCHAR", "STRING", "TEXT", "CLOB":
                if (params.matches("\\(\\d+\\)")) {
                    return "VARCHAR" + params;
                }
                Integer varcharSize = column.getSize();
                if (varcharSize != null && varcharSize > 0) {
                    return "VARCHAR(" + varcharSize + ")";
                }
                return "VARCHAR";
            case "CHAR", "CHARACTER", "NCHAR":
                if (params.matches("\\(\\d+\\)")) {
                    return "CHAR" + params;
                }
                Integer charSize = column.getSize();
                if (charSize != null && charSize > 0) {
                    return "CHAR(" + charSize + ")";
                }
                return "CHAR";
            case "DATETIME", "TIMESTAMP", "TIMESTAMP WITHOUT TIME ZONE":
                return "TIMESTAMP";
            case "TIMESTAMPTZ", "TIMESTAMP WITH TIME ZONE":
                return "TIMESTAMP WITH TIME ZONE";
            case "DATE":
                return "DATE";
            case "TIME":
                return "TIME";
            case "BINARY":
                return params.matches("\\(\\d+\\)") ? "BINARY" + params : "BINARY";
            case "VARBINARY", "BYTEA", "BLOB":
                return params.matches("\\(\\d+\\)") ? "VARBINARY" + params : "VARBINARY";
            default:
                return upper + (params.isEmpty() ? "" : params);
        }
    }

    /**
     * 默认值转 SQL 字面量
     *
     * @param value 值
     * @return 处理结果
     */
    public static String defaultValueSql(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        String text = value.toString().trim();
        if (text.isEmpty() || text.equalsIgnoreCase("NULL")) {
            return null;
        }
        String upper = text.toUpperCase(Locale.ROOT);
        if (upper.equals("TRUE") || upper.equals("FALSE")
                || text.matches("[-+]?\\d+(\\.\\d+)?")
                || (text.startsWith("'") && text.endsWith("'") && text.length() >= 2)
                || text.matches("(?i)^[A-Z_][A-Z0-9_.]*\\(.*\\)$")
                || text.matches("(?i)^(CURRENT_DATE|CURRENT_TIME|CURRENT_TIMESTAMP|SYSDATE)$")) {
            return text;
        }
        return literal(text);
    }

    /**
     * 检查约束定义（Phoenix 不支持 CHECK，仅保留兼容签名）
     *
     * @param check 检查约束
     * @return 始终返回 null
     */
    public static String checkDefinition(DBCheck check) {
        return null;
    }

    /**
     * 生成索引定义语句
     *
     * @param index  索引
     * @param schema 模式
     * @param table  表
     * @return 处理结果
     */
    public static String indexStatement(DBIndex index, String schema, String table) {
        if (index == null || index.isDeleted() || StringUtil.isBlank(index.getName())) {
            return null;
        }
        List<String> columns = indexColumnNames(index.getColumns());
        if (columns.isEmpty()) {
            return null;
        }
        String method = StringUtil.blankToDefault(index.getMethod(), "").trim().toUpperCase(Locale.ROOT);
        boolean local = method.contains("LOCAL");
        boolean async = method.contains("ASYNC");
        StringBuilder sql = new StringBuilder("CREATE ");
        if (local) {
            sql.append("LOCAL ");
        }
        sql.append("INDEX ").append(quote(index.getName())).append(" ON ")
                .append(qualified(schema, table)).append(" (");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append(quote(columns.get(i)));
        }
        sql.append(')');
        List<String> includeColumns = index instanceof PhoenixIndex phoenixIndex
                ? phoenixIndex.getIncludeColumns() : null;
        if (CollectionUtil.isNotEmpty(includeColumns)) {
            sql.append(" INCLUDE (");
            for (int i = 0; i < includeColumns.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                }
                sql.append(quote(includeColumns.get(i)));
            }
            sql.append(')');
        }
        if (async) {
            sql.append(" ASYNC");
        }
        String where = StringUtil.blankToDefault(index.getWhere(), "").trim();
        if (!where.isEmpty()) {
            sql.append(" WHERE ").append(where);
        }
        return sql.toString() + ";";
    }

    /**
     * 解析索引定义语句
     *
     * @param sql SQL
     * @return 处理结果，无法解析返回 null
     */
    public static IndexStatement parseIndexStatement(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = INDEX_STATEMENT.matcher(stripSemicolon(sql));
        if (!matcher.matches()) {
            return null;
        }
        String scope = matcher.group(1) == null ? "" : matcher.group(1).trim().toUpperCase(Locale.ROOT);
        String name = unquote(matcher.group(2));
        String tableToken = matcher.group(3).trim();
        String schema = null;
        String table;
        int dot = tableToken.indexOf('.');
        if (dot > 0) {
            schema = unquote(tableToken.substring(0, dot));
            table = unquote(tableToken.substring(dot + 1));
        } else {
            table = unquote(tableToken);
        }
        List<String> columns = parseIdentifierList(matcher.group(4));
        List<String> includeColumns = parseIdentifierList(matcher.group(5));
        boolean async = matcher.group(6) != null;
        String method = scope + (async ? (scope.isEmpty() ? "ASYNC" : " ASYNC") : "");
        String where = matcher.group(7) == null ? null : matcher.group(7).trim().replaceAll("\\s+", " ");
        if (StringUtil.isBlank(name) || StringUtil.isBlank(table) || columns.isEmpty()) {
            return null;
        }
        return new IndexStatement(name, schema, table, method, columns, includeColumns, async, where);
    }

    /**
     * 解析建表语句中的索引（Phoenix 索引独立创建，始终为空）
     *
     * @param ddl DDL
     * @return 空列表
     */
    public static List<ParsedIndex> parseIndexes(String ddl) {
        return new ArrayList<>();
    }

    /**
     * 解析检查约束（Phoenix 不支持，始终为空）
     *
     * @param ddl DDL
     * @return 空列表
     */
    public static List<ParsedCheck> parseChecks(String ddl) {
        return new ArrayList<>();
    }

    /**
     * 解析字段类型
     *
     * @param ddl DDL
     * @return 字段映射
     */
    public static Map<String, ParsedColumn> parseColumns(String ddl) {
        Map<String, ParsedColumn> columns = new LinkedHashMap<>();
        for (String item : tableBodyItems(ddl)) {
            String trimmed = item.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String upperItem = trimmed.toUpperCase(Locale.ROOT);
            if (upperItem.startsWith("CONSTRAINT") || upperItem.startsWith("PRIMARY KEY")) {
                continue;
            }
            String name;
            String rest;
            if (trimmed.startsWith("\"")) {
                int end = 1;
                while (end < trimmed.length()) {
                    if (trimmed.charAt(end) == '"') {
                        if (end + 1 < trimmed.length() && trimmed.charAt(end + 1) == '"') {
                            end += 2;
                            continue;
                        }
                        break;
                    }
                    end++;
                }
                if (end >= trimmed.length()) {
                    continue;
                }
                name = unquote(trimmed.substring(0, end + 1));
                rest = trimmed.substring(end + 1).trim();
            } else {
                int split = trimmed.indexOf(' ');
                if (split < 0) {
                    continue;
                }
                name = trimmed.substring(0, split);
                rest = trimmed.substring(split + 1).trim();
            }
            int cut = rest.length();
            Matcher attribute = COLUMN_ATTRIBUTE.matcher(rest);
            int depth = 0;
            boolean single = false;
            for (int i = 0; i < rest.length(); i++) {
                char c = rest.charAt(i);
                if (single) {
                    if (c == '\'' && i + 1 < rest.length() && rest.charAt(i + 1) == '\'') {
                        i++;
                    } else if (c == '\'') {
                        single = false;
                    }
                    continue;
                }
                if (c == '\'') {
                    single = true;
                } else if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                } else if (depth == 0 && Character.isWhitespace(c)) {
                    attribute.region(i, rest.length());
                    if (attribute.lookingAt()) {
                        cut = i;
                        break;
                    }
                }
            }
            String type = rest.substring(0, cut).trim();
            columns.put(name, new ParsedColumn(name, type, trimmed));
        }
        return columns;
    }

    /**
     * 解析括号内的字段/标识符列表
     *
     * @param text 文本
     * @return 处理结果
     */
    public static List<String> parseIdentifierList(String text) {
        List<String> list = new ArrayList<>();
        if (StringUtil.isBlank(text)) {
            return list;
        }
        StringBuilder current = new StringBuilder();
        boolean quote = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"') {
                if (quote && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    current.append("\"\"");
                    i++;
                } else {
                    quote = !quote;
                    current.append(c);
                }
            } else if (c == ',' && !quote) {
                String item = unquote(current.toString().trim());
                if (!item.isEmpty()) {
                    list.add(item);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        String item = unquote(current.toString().trim());
        if (!item.isEmpty()) {
            list.add(item);
        }
        return list;
    }

    /**
     * 解析系统目录数据类型为 Phoenix 展示类型
     *
     * @param dataType  DATA_TYPE
     * @param typeName  TYPE_NAME
     * @param size      COLUMN_SIZE
     * @param precision DECIMAL_DIGITS 或精度
     * @param scale     小数位
     * @return 展示类型
     */
    public static String displayType(Integer dataType, String typeName, Integer size, Integer precision, Integer scale) {
        String named = StringUtil.blankToDefault(typeName, "").trim();
        String upperName = named.toUpperCase(Locale.ROOT);
        if (!upperName.isEmpty() && !"UNKNOWN".equals(upperName)) {
            if (upperName.endsWith(" ARRAY") || upperName.startsWith("ARRAY")) {
                return upperName;
            }
            if (upperName.equals("REAL") || upperName.equals("FLOAT4")) {
                return "FLOAT";
            }
            if (upperName.startsWith("VARCHAR")) {
                return size != null && size > 0 ? "VARCHAR(" + size + ")" : "VARCHAR";
            }
            if (upperName.startsWith("CHAR") || upperName.equals("CHARACTER")) {
                return size != null && size > 0 ? "CHAR(" + size + ")" : "CHAR";
            }
            if (upperName.startsWith("DECIMAL") || upperName.startsWith("NUMERIC")) {
                if (size != null && size > 0) {
                    return "DECIMAL(" + size + ", " + (precision == null || precision < 0 ? 0 : precision) + ")";
                }
                return "DECIMAL";
            }
            if (upperName.startsWith("BINARY") || upperName.startsWith("VARBINARY")) {
                return size != null && size > 0 ? named + "(" + size + ")" : named;
            }
            if (!upperName.equals("OTHER")) {
                return named;
            }
        }
        if (dataType == null) {
            return "VARCHAR";
        }
        if (dataType >= 2995 && dataType <= 3200) {
            int baseType = dataType - 3000;
            String base = displayType(baseType, null, null, null, scale);
            if (!"VARCHAR".equals(base) || baseType == Types.VARCHAR) {
                return base + " ARRAY";
            }
        }
        return switch (dataType) {
            case Types.BOOLEAN, Types.BIT -> "BOOLEAN";
            case Types.TINYINT -> "TINYINT";
            case Types.SMALLINT -> "SMALLINT";
            case Types.INTEGER -> "INTEGER";
            case Types.BIGINT -> "BIGINT";
            case Types.FLOAT, Types.REAL -> "FLOAT";
            case Types.DOUBLE -> "DOUBLE";
            case Types.NUMERIC, Types.DECIMAL -> size != null && size > 0
                    ? "DECIMAL(" + size + ", " + (scale == null ? 0 : scale) + ")" : "DECIMAL";
            case Types.CHAR, Types.NCHAR -> size != null && size > 0 ? "CHAR(" + size + ")" : "CHAR";
            case Types.VARCHAR, Types.NVARCHAR, Types.LONGVARCHAR -> size != null && size > 0
                    ? "VARCHAR(" + size + ")" : "VARCHAR";
            case Types.DATE -> "DATE";
            case Types.TIME -> "TIME";
            case Types.TIMESTAMP -> "TIMESTAMP";
            case Types.TIMESTAMP_WITH_TIMEZONE -> "TIMESTAMP WITH TIME ZONE";
            case Types.BINARY -> size != null && size > 0 ? "BINARY(" + size + ")" : "BINARY";
            case Types.VARBINARY, Types.LONGVARBINARY -> size != null && size > 0
                    ? "VARBINARY(" + size + ")" : "VARBINARY";
            case Types.ARRAY -> "ARRAY";
            default -> "VARCHAR";
        };
    }

    /**
     * 解析信息模式数据类型为展示类型（兼容旧签名）
     *
     * @param dataType  data_type
     * @param size      字符长度
     * @param precision 精度
     * @param scale     小数位
     * @return 处理结果
     */
    public static String displayType(String dataType, Integer size, Integer precision, Integer scale) {
        return displayType(null, dataType, size, precision, scale);
    }

    /**
     * 判断 generated 标记是否为生成列（Phoenix 不支持，始终返回 false）
     *
     * @param value 标记
     * @return 结果
     */
    public static boolean isGenerated(String value) {
        return false;
    }

    /**
     * 解析建表语句的字段列表
     *
     * @param ddl DDL
     * @return 处理结果
     */
    public static List<String> tableBodyItems(String ddl) {
        List<String> items = new ArrayList<>();
        if (StringUtil.isBlank(ddl)) {
            return items;
        }
        int open = -1;
        boolean quote = false;
        for (int i = 0; i < ddl.length(); i++) {
            char c = ddl.charAt(i);
            if (c == '"') {
                if (quote && i + 1 < ddl.length() && ddl.charAt(i + 1) == '"') {
                    i++;
                } else {
                    quote = !quote;
                }
            } else if (c == '(' && !quote) {
                open = i;
                break;
            }
        }
        if (open < 0) {
            return items;
        }
        int depth = 0;
        int start = open + 1;
        quote = false;
        boolean single = false;
        for (int i = open; i < ddl.length(); i++) {
            char c = ddl.charAt(i);
            if (single) {
                if (c == '\'' && i + 1 < ddl.length() && ddl.charAt(i + 1) == '\'') {
                    i++;
                } else if (c == '\'') {
                    single = false;
                }
                continue;
            }
            if (quote) {
                if (c == '"' && i + 1 < ddl.length() && ddl.charAt(i + 1) == '"') {
                    i++;
                } else if (c == '"') {
                    quote = false;
                }
                continue;
            }
            if (c == '\'') {
                single = true;
            } else if (c == '"') {
                quote = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    String part = ddl.substring(start, i).trim();
                    if (!part.isEmpty()) {
                        items.add(part);
                    }
                    break;
                }
            } else if (c == ',' && depth == 1) {
                String part = ddl.substring(start, i).trim();
                if (!part.isEmpty()) {
                    items.add(part);
                }
                start = i + 1;
            }
        }
        return items;
    }

    /**
     * 解析建表语句尾部表选项
     *
     * @param ddl DDL
     * @return 处理结果
     */
    public static String tableTail(String ddl) {
        if (StringUtil.isBlank(ddl)) {
            return "";
        }
        int open = -1;
        boolean quote = false;
        for (int i = 0; i < ddl.length(); i++) {
            char c = ddl.charAt(i);
            if (c == '"') {
                quote = !quote;
            } else if (c == '(' && !quote) {
                open = i;
                break;
            }
        }
        if (open < 0) {
            return "";
        }
        int depth = 0;
        quote = false;
        boolean single = false;
        for (int i = open; i < ddl.length(); i++) {
            char c = ddl.charAt(i);
            if (single) {
                if (c == '\'' && i + 1 < ddl.length() && ddl.charAt(i + 1) == '\'') {
                    i++;
                } else if (c == '\'') {
                    single = false;
                }
                continue;
            }
            if (quote) {
                if (c == '"' && i + 1 < ddl.length() && ddl.charAt(i + 1) == '"') {
                    i++;
                } else if (c == '"') {
                    quote = false;
                }
                continue;
            }
            if (c == '\'') {
                single = true;
            } else if (c == '"') {
                quote = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return stripSemicolon(ddl.substring(i + 1).trim());
                }
            }
        }
        return "";
    }

    /**
     * 解析 Phoenix 表选项
     *
     * @param ddl 完整 DDL
     * @return 表选项
     */
    public static TableOptions parseTableOptions(String ddl) {
        String tail = tableTail(ddl);
        String immutableRows = "";
        String saltBuckets = "";
        String defaultColumnFamily = "";
        String disableWal = "";
        String updateCacheFrequency = "";
        String rawOptions = "";
        if (StringUtil.isNotBlank(tail)) {
            List<String> options = splitTopLevel(tail);
            List<String> leftovers = new ArrayList<>();
            for (String item : options) {
                String part = item.trim();
                if (part.isEmpty()) {
                    continue;
                }
                int eq = part.indexOf('=');
                if (eq < 0) {
                    leftovers.add(part);
                    continue;
                }
                String key = part.substring(0, eq).trim().toUpperCase(Locale.ROOT);
                String value = unquoteValue(part.substring(eq + 1).trim());
                switch (key) {
                    case "IMMUTABLE_ROWS" -> immutableRows = value;
                    case "SALT_BUCKETS" -> saltBuckets = value;
                    case "DEFAULT_COLUMN_FAMILY" -> defaultColumnFamily = value;
                    case "DISABLE_WAL" -> disableWal = value;
                    case "UPDATE_CACHE_FREQUENCY" -> updateCacheFrequency = value;
                    default -> leftovers.add(part);
                }
            }
            rawOptions = String.join(", ", leftovers);
        }
        return new TableOptions(immutableRows, saltBuckets, defaultColumnFamily, disableWal,
                updateCacheFrequency, rawOptions);
    }

    /**
     * 构造 Phoenix 表选项尾部子句
     *
     * @param immutableRows      不可变行表
     * @param saltBuckets        盐桶数量
     * @param defaultColumnFamily 默认列族
     * @param disableWal         禁用 WAL
     * @param updateCacheFrequency 缓存刷新频率
     * @param rawOptions         额外原始选项
     * @return 尾部子句
     */
    public static String tableOptionsTail(String immutableRows, String saltBuckets, String defaultColumnFamily,
                                          String disableWal, String updateCacheFrequency, String rawOptions) {
        List<String> options = new ArrayList<>();
        String immutable = StringUtil.blankToDefault(immutableRows, "").trim();
        if (!immutable.isEmpty()) {
            if (!immutable.equalsIgnoreCase("true") && !immutable.equalsIgnoreCase("false")) {
                throw new IllegalArgumentException("Phoenix IMMUTABLE_ROWS must be true or false");
            }
            options.add("IMMUTABLE_ROWS=" + immutable.toLowerCase(Locale.ROOT));
        }
        String salt = StringUtil.blankToDefault(saltBuckets, "").trim();
        if (!salt.isEmpty()) {
            if (!salt.matches("\\d+") || Integer.parseInt(salt) <= 1) {
                throw new IllegalArgumentException("Phoenix SALT_BUCKETS must be an integer greater than 1");
            }
            options.add("SALT_BUCKETS=" + salt);
        }
        String family = StringUtil.blankToDefault(defaultColumnFamily, "").trim();
        if (!family.isEmpty()) {
            options.add("DEFAULT_COLUMN_FAMILY=" + literal(family));
        }
        String wal = StringUtil.blankToDefault(disableWal, "").trim();
        if (!wal.isEmpty()) {
            if (!wal.equalsIgnoreCase("true") && !wal.equalsIgnoreCase("false")) {
                throw new IllegalArgumentException("Phoenix DISABLE_WAL must be true or false");
            }
            options.add("DISABLE_WAL=" + wal.toLowerCase(Locale.ROOT));
        }
        String cache = StringUtil.blankToDefault(updateCacheFrequency, "").trim();
        if (!cache.isEmpty()) {
            if (!cache.matches("\\d+") && !cache.equalsIgnoreCase("NEVER") && !cache.equalsIgnoreCase("ALWAYS")) {
                throw new IllegalArgumentException("Phoenix UPDATE_CACHE_FREQUENCY must be an integer, NEVER or ALWAYS");
            }
            options.add("UPDATE_CACHE_FREQUENCY=" + cache);
        }
        String raw = StringUtil.blankToDefault(rawOptions, "").trim();
        if (!raw.isEmpty()) {
            options.add(raw);
        }
        return String.join(", ", options);
    }

    /**
     * 拆分顶层逗号项
     *
     * @param text 文本
     * @return 项列表
     */
    private static List<String> splitTopLevel(String text) {
        List<String> items = new ArrayList<>();
        int depth = 0;
        boolean single = false;
        boolean quote = false;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (single) {
                if (c == '\'' && i + 1 < text.length() && text.charAt(i + 1) == '\'') {
                    i++;
                } else if (c == '\'') {
                    single = false;
                }
                continue;
            }
            if (quote) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    i++;
                } else if (c == '"') {
                    quote = false;
                }
                continue;
            }
            if (c == '\'') {
                single = true;
            } else if (c == '"') {
                quote = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (c == ',' && depth == 0) {
                items.add(text.substring(start, i).trim());
                start = i + 1;
            }
        }
        items.add(text.substring(start).trim());
        return items;
    }

    /**
     * 去除单/双引号包裹
     *
     * @param value 值
     * @return 处理结果
     */
    private static String unquoteValue(String value) {
        String item = StringUtil.blankToDefault(value, "").trim();
        if (item.length() >= 2 && ((item.startsWith("'") && item.endsWith("'"))
                || (item.startsWith("\"") && item.endsWith("\"")))) {
            return item.substring(1, item.length() - 1).replace("''", "'");
        }
        return item;
    }

    /**
     * 提取索引列名
     *
     * @param columns 索引列
     * @return 列名列表
     */
    private static List<String> indexColumnNames(List<DBIndexColumn> columns) {
        List<String> list = new ArrayList<>();
        if (columns != null) {
            for (DBIndexColumn column : columns) {
                if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                    list.add(column.getColumnName());
                }
            }
        }
        return list;
    }

    /**
     * 可建索引的列
     *
     * @param columns 表字段
     * @param indexColumns 索引字段
     * @return 可建索引列
     */
    public static List<DBColumn> indexableColumns(List<? extends DBColumn> columns, List<DBIndexColumn> indexColumns) {
        return effectiveColumns(columns);
    }

    /**
     * 检查索引是否合法
     *
     * @param columns 表字段
     * @param index   索引
     * @return 错误消息，合法返回 null
     */
    public static String invalidIndexMessage(List<? extends DBColumn> columns, DBIndex index) {
        if (index == null) {
            return null;
        }
        List<DBColumn> effective = effectiveColumns(columns);
        if (CollectionUtil.isEmpty(index.getColumns())) {
            return "Phoenix index \"" + StringUtil.blankToDefault(index.getName(), "<unnamed>")
                    + "\" requires at least one column";
        }
        for (DBIndexColumn indexColumn : index.getColumns()) {
            if (indexColumn == null || StringUtil.isBlank(indexColumn.getColumnName())) {
                return "Phoenix index \"" + StringUtil.blankToDefault(index.getName(), "<unnamed>")
                        + "\" contains an empty column";
            }
            boolean found = false;
            for (DBColumn column : effective) {
                if (StringUtil.equalsIgnoreCase(column.getName(), indexColumn.getColumnName())) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return "Phoenix index \"" + index.getName() + "\" references unknown column \""
                        + indexColumn.getColumnName() + "\"";
            }
        }
        return null;
    }

    /**
     * 提取字段定义
     *
     * @param ddl        DDL
     * @param columnName 字段名
     * @return 处理结果
     */
    public static String columnRawDefinition(String ddl, String columnName) {
        ParsedColumn column = parseColumns(ddl).get(columnName);
        return column == null ? null : column.item();
    }

    /**
     * 解析索引内联子句
     */
    public record ParsedIndex(String name, String method, List<String> columns, String withClause, String clause) {
    }

    /**
     * 解析检查约束内联子句
     */
    public record ParsedCheck(String name, String clause) {
    }

    /**
     * 解析字段定义
     */
    public record ParsedColumn(String name, String type, String item) {
    }

    /**
     * 解析索引设计语句
     */
    public record IndexStatement(String name, String schema, String table, String method,
                                 List<String> columns, List<String> includeColumns, boolean async, String where) {
    }

    /**
     * Phoenix 表选项
     */
    public record TableOptions(String immutableRows, String saltBuckets, String defaultColumnFamily,
                               String disableWal, String updateCacheFrequency, String rawOptions) {
    }
}
