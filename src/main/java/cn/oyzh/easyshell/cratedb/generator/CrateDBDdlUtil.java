package cn.oyzh.easyshell.cratedb.generator;

import java.util.LinkedHashMap;
import java.util.Map;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.object.CrateDBCheck;
import cn.oyzh.easyshell.cratedb.object.CrateDBIndex;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CrateDB DDL 工具。
 * <p>
 * CrateDB 的索引、检查约束与表选项都内联在 {@code CREATE TABLE} 中：
 * {@code INDEX "name" USING FULLTEXT/PLAIN ("col") [WITH (...)]}、
 * {@code CONSTRAINT name CHECK (...)}、{@code CLUSTERED BY/INTO ... SHARDS WITH (...)}。
 * 这里集中维护标识符引用、字段定义、内联子句、{@code SHOW CREATE TABLE} 解析与
 * 索引设计语句（{@code CREATE INDEX ... USING ...}，仅作为设计页定义文本，执行时转为重建表）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class CrateDBDdlUtil {

    /**
     * 索引内联子句
     */
    private static final Pattern INDEX_CLAUSE = Pattern.compile(
            "(?is)^INDEX\\s+(\"(?:[^\"]|\"\")*\"|\\S+)\\s+USING\\s+(FULLTEXT|PLAIN)\\s*\\((.*?)\\)\\s*(WITH\\s*\\(.*\\))?$");

    /**
     * 检查约束内联子句
     */
    private static final Pattern CHECK_CLAUSE = Pattern.compile(
            "(?is)^CONSTRAINT\\s+(\"(?:[^\"]|\"\")*\"|\\S+)\\s+CHECK\\s*\\((.*)\\)$");

    /**
     * 主键子句
     */
    private static final Pattern PRIMARY_KEY_CLAUSE = Pattern.compile("(?is)^PRIMARY\\s+KEY\\s*\\(.*\\)$");

    /**
     * 索引设计语句（设计页文本，非 CrateDB 服务端语法）
     */
    private static final Pattern INDEX_STATEMENT = Pattern.compile(
            "(?is)^CREATE\\s+INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?(\"(?:[^\"]|\"\")*\"|\\S+)\\s+ON\\s+((?:\"(?:[^\"]|\"\")*\"|\\S+)(?:\\.(?:\"(?:[^\"]|\"\")*\"|\\S+))?)\\s+"
                    + "(?:USING\\s+(FULLTEXT|PLAIN)\\s*)?\\((.*?)\\)\\s*(WITH\\s*\\(.*\\))?$");

    /**
     * 字段定义中属性的起始关键字
     */
    private static final Pattern COLUMN_ATTRIBUTE = Pattern.compile(
            "(?i)\\s+(NOT\\s+NULL|NULL|DEFAULT\\b|GENERATED\\b|PRIMARY\\s+KEY\\b|CHECK\\b|UNIQUE\\b)");

    private CrateDBDdlUtil() {
    }

    /**
     * 引用标识符
     *
     * @param name 名称
     * @return 处理结果
     */
    public static String quote(String name) {
        if (name == null) {
            return null;
        }
        return "\"" + name.replace("\"", "\"\"") + "\"";
    }

    /**
     * 限定名（schema.object）
     *
     * @param schema 模式
     * @param name   名称
     * @return 处理结果
     */
    public static String qualified(String schema, String name) {
        if (StringUtil.isBlank(schema)) {
            return quote(name);
        }
        return quote(schema) + "." + quote(name);
    }

    /**
     * 字符串字面量
     *
     * @param value 值
     * @return 处理结果
     */
    public static String literal(String value) {
        if (value == null) {
            return "NULL";
        }
        return "'" + value.replace("'", "''") + "'";
    }

    /**
     * 校验名称非空
     *
     * @param name 名称
     */
    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("CrateDB object name is empty");
        }
    }

    /**
     * 去掉末尾分号
     *
     * @param definition 定义
     * @return 处理结果
     */
    public static String stripSemicolon(String definition) {
        String text = StringUtil.blankToDefault(definition, "").trim();
        while (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        return text;
    }

    /**
     * 去除标识符包裹
     *
     * @param value 值
     * @return 处理结果
     */
    public static String unquote(String value) {
        if (value == null) {
            return null;
        }
        String item = value.trim();
        if (item.length() >= 2 && item.startsWith("\"") && item.endsWith("\"")) {
            return item.substring(1, item.length() - 1).replace("\"\"", "\"");
        }
        return item;
    }

    /**
     * 判断字段类型是否可作为 CrateDB 索引源列。
     * <p>
     * CrateDB 真库（6.5.4）实测：FULLTEXT/PLAIN 索引只接受无长度限制的字符串列，
     * 即 {@code TEXT} 或无长度参数的 {@code VARCHAR}；{@code VARCHAR(n)}、
     * {@code CHARACTER(n)}、数值/布尔/数组/对象等类型都会在建表时被服务端拒绝。
     * 这里按最终生成的 DDL 类型判断，兼容项目里 STRING/CLOB 等别名归一化。
     *
     * @param column 字段
     * @return 是否可作为索引源列
     */
    public static boolean isIndexableColumn(DBColumn column) {
        return column != null && isIndexableDdlType(ddlType(column));
    }

    /**
     * 判断规范化后的 DDL 类型是否可作为 CrateDB 索引源列。
     *
     * @param type DDL 类型
     * @return 是否可作为索引源列
     */
    public static boolean isIndexableDdlType(String type) {
        if (StringUtil.isBlank(type)) {
            return false;
        }
        String normalized = type.trim();
        return StringUtil.equalsIgnoreCase(normalized, "TEXT")
                || StringUtil.equalsIgnoreCase(normalized, "VARCHAR");
    }

    /**
     * 获取索引设计页可选字段。
     * <p>
     * 默认只列出可作为索引源列的无长度限制字符串列；若索引当前已选中非字符串列
     * （例如用户先建索引再把字段改成整数，或手工修改设计），保留该列用于回显，
     * 具体错误由保存前校验给出，避免弹窗里显示成空白。
     *
     * @param columns 表设计页字段集合
     * @param selected 索引当前已选字段
     * @return 可选字段集合
     */
    public static List<DBColumn> indexableColumns(Collection<? extends DBColumn> columns,
                                                  Collection<DBIndexColumn> selected) {
        List<DBColumn> result = new ArrayList<>();
        for (DBColumn column : effectiveColumns(columns == null ? null : new ArrayList<>(columns))) {
            if (isIndexableColumn(column) || containsIndexColumn(selected, column.getName())) {
                result.add(column);
            }
        }
        return result;
    }

    /**
     * 校验索引源列。
     * <p>
     * 在生成 CREATE TABLE/重建表 SQL 之前统一拦截，避免服务端在重建表阶段报错
     * （旧表尚未删除，也不会产生任何变更）。
     *
     * @param indexes 索引集合
     * @param columns 表设计页字段集合
     * @return 错误说明，全部合法时返回 null
     */
    public static String invalidIndexMessage(Collection<? extends DBIndex> indexes,
                                             Collection<? extends DBColumn> columns) {
        if (indexes == null) {
            return null;
        }
        List<DBColumn> effective = effectiveColumns(columns == null ? null : new ArrayList<>(columns));
        for (DBIndex index : indexes) {
            if (index == null || index.isDeleted()) {
                continue;
            }
            String indexName = StringUtil.blankToDefault(index.getName(), "<unnamed>");
            if (CollectionUtil.isEmpty(index.getColumns())) {
                return "CrateDB index \"" + indexName + "\" requires at least one source column";
            }
            for (DBIndexColumn indexColumn : index.getColumns()) {
                if (indexColumn == null || StringUtil.isBlank(indexColumn.getColumnName())) {
                    return "CrateDB index \"" + indexName + "\" contains an empty source column";
                }
                DBColumn column = findColumn(effective, indexColumn.getColumnName());
                if (column == null) {
                    return "CrateDB index \"" + indexName + "\" references unknown or deleted column \""
                            + indexColumn.getColumnName() + "\"";
                }
                if (!isIndexableColumn(column)) {
                    return "CrateDB index \"" + indexName + "\" cannot use column \""
                            + column.getName() + "\" (" + ddlType(column)
                            + ") as a source column; CrateDB FULLTEXT/PLAIN indexes only support unbounded string columns (TEXT or VARCHAR without length)";
                }
            }
        }
        return null;
    }

    private static boolean containsIndexColumn(Collection<DBIndexColumn> columns, String name) {
        if (columns == null || StringUtil.isBlank(name)) {
            return false;
        }
        for (DBIndexColumn column : columns) {
            if (column != null && StringUtil.equalsIgnoreCase(column.getColumnName(), name)) {
                return true;
            }
        }
        return false;
    }

    private static DBColumn findColumn(Collection<DBColumn> columns, String name) {
        for (DBColumn column : columns) {
            if (column != null && StringUtil.equalsIgnoreCase(column.getName(), name)) {
                return column;
            }
        }
        return null;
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
     * 字段定义（用于 CREATE TABLE / ALTER TABLE ADD COLUMN）
     *
     * @param column 字段
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column) {
        StringBuilder sql = new StringBuilder(quote(column.getName())).append(' ').append(ddlType(column));
        if (column.isGenerated()) {
            String expression = StringUtil.blankToDefault(column.getGeneratedExpression(), "").trim();
            if (StringUtil.isNotBlank(expression)) {
                sql.append(" GENERATED ALWAYS AS ").append(expression);
            }
            return sql.toString();
        }
        String defaultSql = defaultValueSql(column.getDefaultValue());
        if (StringUtil.isNotBlank(defaultSql)) {
            sql.append(" DEFAULT ").append(defaultSql);
        }
        if (column.isPrimaryKey() || !column.isNullable()) {
            sql.append(" NOT NULL");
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
            return "TEXT";
        }
        String base = raw;
        int index = raw.indexOf('(');
        if (index > 0) {
            base = raw.substring(0, index).trim();
        }
        String upper = base.toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        // ARRAY/OBJECT 等复合类型直接沿用原始文本，避免破坏嵌套结构
        if (upper.startsWith("ARRAY") || upper.startsWith("OBJECT")) {
            return raw;
        }
        String params = index >= 0 ? raw.substring(index).trim().replaceAll("\\s+", "") : "";
        switch (upper) {
            case "INT", "INT4", "INTEGER", "MEDIUMINT":
                return "INTEGER";
            case "INT8", "BIGINT", "LONG":
                return "BIGINT";
            case "INT2", "SMALLINT", "SHORT":
                return "SMALLINT";
            case "BOOL", "BOOLEAN":
                return "BOOLEAN";
            case "FLOAT", "REAL", "FLOAT4", "SINGLE":
                return "REAL";
            case "DOUBLE", "DOUBLE PRECISION", "FLOAT8":
                return "DOUBLE PRECISION";
            case "DECIMAL", "NUMERIC", "NUMBER", "DEC": {
                Integer size = column.getSize();
                Integer digits = column.getDigits();
                if (size != null && size > 0) {
                    int scale = digits != null && digits > 0 ? Math.min(digits, size) : 0;
                    return "NUMERIC(" + size + ", " + scale + ")";
                }
                if (params.matches("\\(\\d+(,\\d+)?\\)")) {
                    return "NUMERIC" + params.replace(",", ", ");
                }
                return "NUMERIC";
            }
            case "VARCHAR", "CHARACTER VARYING", "NVARCHAR", "STRING":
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
                    return "CHARACTER" + params;
                }
                Integer charSize = column.getSize();
                if (charSize != null && charSize > 0) {
                    return "CHARACTER(" + charSize + ")";
                }
                return "CHARACTER";
            case "TEXT", "CLOB", "MEMO", "LONGVARCHAR":
                return "TEXT";
            case "DATETIME", "TIMESTAMP":
                return "TIMESTAMP WITH TIME ZONE";
            case "TIMESTAMPTZ":
                return "TIMESTAMP WITH TIME ZONE";
            case "TIMESTAMP WITHOUT TIME ZONE":
                return "TIMESTAMP WITHOUT TIME ZONE";
            case "TIMESTAMP WITH TIME ZONE":
                return "TIMESTAMP WITH TIME ZONE";
            default:
                return upper;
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
                || text.matches("(?i)^(CURRENT_DATE|CURRENT_TIMESTAMP|CURRENT_TIME|NOW\\(\\))$")
                || text.startsWith("[")) {
            return text;
        }
        return literal(text);
    }

    /**
     * 检查约束定义
     *
     * @param check 检查约束
     * @return 处理结果
     */
    public static String checkDefinition(DBCheck check) {
        if (check == null || StringUtil.isBlank(check.getClause())) {
            return null;
        }
        String clause = "CHECK (" + check.getClause().trim() + ")";
        if (StringUtil.isBlank(check.getName())) {
            return clause;
        }
        return "CONSTRAINT " + quote(check.getName()) + " " + clause;
    }

    /**
     * 内联索引子句（CREATE TABLE 内）
     *
     * @param index 索引
     * @return 处理结果
     */
    public static String indexClause(DBIndex index) {
        if (index == null || index.isDeleted()) {
            return null;
        }
        String name = index.getName();
        String stored = index.getDefinition();
        if (StringUtil.isNotBlank(stored) && stored.trim().toUpperCase(Locale.ROOT).startsWith("INDEX ")) {
            return stored.trim();
        }
        List<String> columns = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(index.getColumns())) {
            for (DBIndexColumn column : index.getColumns()) {
                if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                    columns.add(quote(column.getColumnName()));
                }
            }
        }
        if (StringUtil.isBlank(name) || columns.isEmpty()) {
            return null;
        }
        String method = StringUtil.blankToDefault(index.getMethod(), "FULLTEXT").trim().toUpperCase(Locale.ROOT);
        if (!method.equals("FULLTEXT") && !method.equals("PLAIN")) {
            method = "FULLTEXT";
        }
        StringBuilder sql = new StringBuilder("INDEX ").append(quote(name)).append(" USING ").append(method)
                .append(" (").append(String.join(", ", columns)).append(")");
        String withClause = getIndexWithClause(index);
        if (StringUtil.isNotBlank(withClause)) {
            sql.append(' ').append(withClause.trim());
        }
        return sql.toString();
    }

    /**
     * 获取索引 WITH 子句
     *
     * @param index 索引
     * @return 处理结果
     */
    public static String getIndexWithClause(DBIndex index) {
        if (index instanceof CrateDBIndex cratedbIndex) {
            return cratedbIndex.getWithClause();
        }
        return null;
    }

    /**
     * 索引设计页定义语句
     *
     * @param index 索引
     * @param schema 模式
     * @param table  表
     * @return 处理结果
     */
    public static String indexStatement(DBIndex index, String schema, String table) {
        if (index == null || index.isDeleted() || StringUtil.isBlank(index.getName())) {
            return null;
        }
        List<String> columns = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(index.getColumns())) {
            for (DBIndexColumn column : index.getColumns()) {
                if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                    columns.add(quote(column.getColumnName()));
                }
            }
        }
        if (columns.isEmpty()) {
            return null;
        }
        String method = StringUtil.blankToDefault(index.getMethod(), "FULLTEXT").trim().toUpperCase(Locale.ROOT);
        if (!method.equals("FULLTEXT") && !method.equals("PLAIN")) {
            method = "FULLTEXT";
        }
        StringBuilder sql = new StringBuilder("CREATE INDEX ").append(quote(index.getName()))
                .append(" ON ").append(qualified(schema, table)).append(" USING ").append(method)
                .append(" (").append(String.join(", ", columns)).append(")");
        String withClause = getIndexWithClause(index);
        if (StringUtil.isNotBlank(withClause)) {
            sql.append(' ').append(withClause.trim());
        }
        return sql.toString() + ";";
    }

    /**
     * 解析索引设计语句
     *
     * @param sql SQL
     * @return 处理结果，无法解析返回 null
     */
    public static IndexStatement parseIndexStatement(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = INDEX_STATEMENT.matcher(stripSemicolon(sql));
        if (!matcher.find()) {
            return null;
        }
        String name = unquote(matcher.group(1));
        String tableToken = matcher.group(2);
        String schema = null;
        String table;
        int dot = tableToken.indexOf('.');
        if (dot > 0) {
            schema = unquote(tableToken.substring(0, dot));
            table = unquote(tableToken.substring(dot + 1));
        } else {
            table = unquote(tableToken);
        }
        String method = matcher.group(3) == null ? "FULLTEXT" : matcher.group(3).toUpperCase(Locale.ROOT);
        List<String> columns = parseIdentifierList(matcher.group(4));
        String withClause = matcher.group(5);
        if (StringUtil.isBlank(name) || StringUtil.isBlank(table) || columns.isEmpty()) {
            return null;
        }
        if (withClause != null) {
            withClause = withClause.trim().replaceAll("\\s+", " ");
        }
        return new IndexStatement(name, schema, table, method, columns, withClause);
    }

    /**
     * 解析 SHOW CREATE TABLE 的字段列表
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
     * 解析 SHOW CREATE TABLE 尾部（CLUSTERED BY / PARTITIONED BY / WITH）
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
                    return ddl.substring(i + 1).trim();
                }
            }
        }
        return "";
    }

    /**
     * 解析 SHOW CREATE TABLE 的索引内联子句
     *
     * @param ddl DDL
     * @return 处理结果
     */
    public static List<ParsedIndex> parseIndexes(String ddl) {
        List<ParsedIndex> indexes = new ArrayList<>();
        for (String item : tableBodyItems(ddl)) {
            Matcher matcher = INDEX_CLAUSE.matcher(item);
            if (matcher.find()) {
                String name = unquote(matcher.group(1));
                String method = matcher.group(2).toUpperCase(Locale.ROOT);
                List<String> columns = parseIdentifierList(matcher.group(3));
                String withClause = matcher.group(4);
                if (withClause != null) {
                    withClause = withClause.trim().replaceAll("\\s+", " ");
                }
                indexes.add(new ParsedIndex(name, method, columns, withClause, item.replaceAll("\\s+", " ").trim()));
            }
        }
        return indexes;
    }

    /**
     * 解析 SHOW CREATE TABLE 的检查约束（排除 NOT NULL 伪约束）
     *
     * @param ddl DDL
     * @return 处理结果
     */
    public static List<ParsedCheck> parseChecks(String ddl) {
        List<ParsedCheck> checks = new ArrayList<>();
        for (String item : tableBodyItems(ddl)) {
            Matcher matcher = CHECK_CLAUSE.matcher(item);
            if (matcher.find()) {
                String name = unquote(matcher.group(1));
                if (name.toLowerCase(Locale.ROOT).endsWith("_not_null")) {
                    continue;
                }
                String clause = matcher.group(2).trim();
                checks.add(new ParsedCheck(name, clause));
            }
        }
        return checks;
    }

    /**
     * 解析 SHOW CREATE TABLE 的字段类型
     *
     * @param ddl DDL
     * @return 字段名到类型定义的映射
     */
    public static Map<String, ParsedColumn> parseColumns(String ddl) {
        Map<String, ParsedColumn> columns = new LinkedHashMap<>();
        for (String item : tableBodyItems(ddl)) {
            String trimmed = item.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("\"") == false) {
                continue;
            }
            // 字段名是首个双引号标识符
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
            String name = unquote(trimmed.substring(0, end + 1));
            String rest = trimmed.substring(end + 1).trim();
            Matcher matcher = COLUMN_ATTRIBUTE.matcher(rest);
            int cut = rest.length();
            int depth = 0;
            boolean quote = false;
            boolean single = false;
            // 找到顶层属性关键字位置（跳过括号/引号内部）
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
                if (quote) {
                    if (c == '"' && i + 1 < rest.length() && rest.charAt(i + 1) == '"') {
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
                } else if (depth == 0 && Character.isWhitespace(c)) {
                    Matcher attribute = matcher;
                    attribute.region(i, rest.length());
                    if (attribute.lookingAt()) {
                        cut = i;
                        break;
                    }
                }
            }
            String type = rest.substring(0, cut).trim();
            // SHOW CREATE TABLE 会对 OBJECT(DYNAMIC) AS (...) 等嵌套定义换行缩进，
            // 字段类型需保持单行，否则记录表头和设计页会被多行类型文本撑高
            type = type.replaceAll("\\s*\\r?\\n\\s*", " ");
            columns.put(name, new ParsedColumn(name, type, trimmed));
        }
        return columns;
    }

    /**
     * 提取字段定义（SHOW CREATE TABLE 中该字段的原始定义文本）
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
     * 解析信息模式数据类型为展示类型（无 SHOW CREATE TABLE 时的兜底）
     *
     * @param dataType  data_type
     * @param size      字符长度
     * @param precision 精度
     * @param scale     小数位
     * @return 处理结果
     */
    public static String displayType(String dataType, Integer size, Integer precision, Integer scale) {
        if (StringUtil.isBlank(dataType)) {
            return "TEXT";
        }
        String type = dataType.trim().toLowerCase(Locale.ROOT);
        if (type.endsWith("_array")) {
            return "ARRAY(" + displayType(type.substring(0, type.length() - "_array".length()), null, null, null) + ")";
        }
        switch (type) {
            case "boolean":
                return "BOOLEAN";
            case "byte":
                return "BYTE";
            case "smallint":
                return "SMALLINT";
            case "integer":
                return "INTEGER";
            case "bigint":
                return "BIGINT";
            case "real":
                return "REAL";
            case "double precision":
                return "DOUBLE PRECISION";
            case "numeric":
                if (precision != null && precision > 0) {
                    return "NUMERIC(" + precision + ", " + (scale == null ? 0 : scale) + ")";
                }
                return "NUMERIC";
            case "text":
                if (size != null && size > 0) {
                    return "VARCHAR(" + size + ")";
                }
                return "TEXT";
            case "character":
                if (size != null && size > 0) {
                    return "CHARACTER(" + size + ")";
                }
                return "CHARACTER";
            case "object":
                return "OBJECT(DYNAMIC)";
            case "timestamp without time zone":
                return "TIMESTAMP WITHOUT TIME ZONE";
            case "timestamp with time zone":
                return "TIMESTAMP WITH TIME ZONE";
            case "date":
                return "DATE";
            case "ip":
                return "IP";
            case "geo_point":
                return "GEO_POINT";
            case "geo_shape":
                return "GEO_SHAPE";
            case "time":
                return "TIME";
            default:
                return dataType.trim().toUpperCase(Locale.ROOT);
        }
    }

    /**
     * 信息模式返回的 generated 标记是否为生成列
     *
     * @param value is_generated
     * @return 是否生成列
     */
    public static boolean isGenerated(String value) {
        return value != null && value.equalsIgnoreCase("ALWAYS");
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
                                 List<String> columns, String withClause) {
    }

    /**
     * 解析 CrateDB 表选项（CLUSTERED BY/INTO SHARDS/PARTITIONED BY/WITH）
     *
     * @param ddl 完整 DDL
     * @return 表选项
     */
    public static TableOptions parseTableOptions(String ddl) {
        String tail = tableTail(ddl);
        String clusteredBy = "";
        String shards = "";
        String partitionedBy = "";
        String columnPolicy = "";
        String replicas = "";
        Matcher cluster = Pattern.compile("(?is)CLUSTERED\\s+BY\\s*\\(([^)]*)\\)(?:\\s+INTO\\s+(\\d+)\\s+SHARDS)?").matcher(tail);
        if (cluster.find()) {
            clusteredBy = cluster.group(1).trim();
            if (cluster.group(2) != null) {
                shards = cluster.group(2).trim();
            }
        }
        Matcher partition = Pattern.compile("(?is)PARTITIONED\\s+BY\\s*\\(([^)]*)\\)").matcher(tail);
        if (partition.find()) {
            partitionedBy = partition.group(1).trim();
        }
        Matcher with = Pattern.compile("(?is)\\bWITH\\s*\\(([^)]*)\\)").matcher(tail);
        if (with.find()) {
            for (String item : with.group(1).split(",")) {
                String[] pair = item.split("=", 2);
                if (pair.length != 2) {
                    continue;
                }
                String key = pair[0].trim().toLowerCase(Locale.ROOT);
                String value = unquoteValue(pair[1].trim());
                switch (key) {
                    case "column_policy" -> columnPolicy = value;
                    case "number_of_replicas" -> replicas = value;
                    case "number_of_shards" -> {
                        if (StringUtil.isBlank(shards)) {
                            shards = value;
                        }
                    }
                    default -> {
                    }
                }
            }
        }
        return new TableOptions(clusteredBy, shards, partitionedBy, columnPolicy, replicas);
    }

    /**
     * 构造 CrateDB 表选项尾部子句
     *
     * @param clusteredBy    分片键表达式
     * @param shards         分片数
     * @param partitionedBy  分区键表达式
     * @param columnPolicy   列策略
     * @param numberOfReplicas 副本数
     * @return 表选项尾部子句
     */
    public static String tableOptionsTail(String clusteredBy, String shards, String partitionedBy,
                                          String columnPolicy, String numberOfReplicas) {
        List<String> lines = new ArrayList<>();
        String cluster = StringUtil.blankToDefault(clusteredBy, "").trim();
        String shard = StringUtil.blankToDefault(shards, "").trim();
        String partition = StringUtil.blankToDefault(partitionedBy, "").trim();
        String policy = StringUtil.blankToDefault(columnPolicy, "").trim();
        String replicas = StringUtil.blankToDefault(numberOfReplicas, "").trim();
        if (!shard.isEmpty() && !shard.matches("\\d+")) {
            throw new IllegalArgumentException("CrateDB number_of_shards must be a positive integer");
        }
        if (!replicas.isEmpty() && !replicas.matches("\\d+(-\\d+)?")) {
            throw new IllegalArgumentException("CrateDB number_of_replicas must be an integer or range like 0-1");
        }
        List<String> withItems = new ArrayList<>();
        if (!cluster.isEmpty()) {
            String line = "CLUSTERED BY (" + cluster + ")";
            if (!shard.isEmpty()) {
                line += " INTO " + shard + " SHARDS";
            }
            lines.add(line);
        } else if (!shard.isEmpty()) {
            withItems.add("number_of_shards = " + literal(shard));
        }
        if (!partition.isEmpty()) {
            lines.add("PARTITIONED BY (" + partition + ")");
        }
        if (!policy.isEmpty()) {
            if (!policy.matches("(?i)dynamic|strict|ignored")) {
                throw new IllegalArgumentException("CrateDB column_policy must be dynamic, strict or ignored");
            }
            withItems.add("column_policy = " + literal(policy.toLowerCase(Locale.ROOT)));
        }
        if (!replicas.isEmpty()) {
            withItems.add("number_of_replicas = " + literal(replicas));
        }
        if (!withItems.isEmpty()) {
            lines.add("WITH (" + String.join(", ", withItems) + ")");
        }
        return String.join("\n", lines);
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
            return item.substring(1, item.length() - 1);
        }
        return item;
    }

    /**
     * CrateDB 表选项
     *
     * @param clusteredBy 分片键
     * @param shards 分片数
     * @param partitionedBy 分区键
     * @param columnPolicy 列策略
     * @param numberOfReplicas 副本数
     */
    public record TableOptions(String clusteredBy, String shards, String partitionedBy,
                               String columnPolicy, String numberOfReplicas) {
    }
}