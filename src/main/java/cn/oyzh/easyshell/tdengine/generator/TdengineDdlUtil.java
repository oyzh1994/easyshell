package cn.oyzh.easyshell.tdengine.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineIndex;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineColumnUtil;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineDataUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TDengine DDL 工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class TdengineDdlUtil {

    private static final Pattern CREATE_OBJECT_PATTERN =
            Pattern.compile("(?i)^\\s*CREATE\\s+(?:TABLE|STABLE)\\s+");

    private static final Pattern NUMERIC_PATTERN =
            Pattern.compile("^[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d+)?$");

    private TdengineDdlUtil() {
    }

    /**
     * 引用标识符
     *
     * @param name 名称
     * @return 引用后的名称
     */
    public static String quote(String name) {
        if (name == null) {
            return null;
        }
        return "`" + name.replace("`", "``") + "`";
    }

    /**
     * 限定对象名
     *
     * @param database 数据库
     * @param name     对象名
     * @return 限定名
     */
    public static String qualified(String database, String name) {
        if (StringUtil.isBlank(database)) {
            return quote(name);
        }
        return quote(database) + "." + quote(name);
    }

    /**
     * 生成字面量
     *
     * @param value 值
     * @return 字面量
     */
    public static String literal(Object value) {
        return ShellTdengineDataUtil.literal(value);
    }

    /**
     * 去除 SQL 结尾分号
     *
     * @param sql SQL
     * @return 结果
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
     * 替换建表语句中的对象名称。
     * <p>
     * 只替换 {@code CREATE TABLE/STABLE} 后的第一个对象名，保留字段、标签、注释等其余内容，
     * 避免表名恰好出现在注释或标签值中时被误替换。
     *
     * @param definition 原始建表语句
     * @param newName    新对象名（可带数据库限定）
     * @return 替换后的建表语句
     */
    public static String replaceCreateObjectName(String definition, String newName) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(newName)) {
            return definition;
        }
        String sql = stripSemicolon(definition);
        Matcher matcher = CREATE_OBJECT_PATTERN.matcher(sql);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Invalid TDengine create definition: " + definition);
        }
        int start = matcher.end();
        int end = objectNameEnd(sql, start);
        if (end <= start) {
            throw new IllegalArgumentException("Invalid TDengine create object name: " + definition);
        }
        return sql.substring(0, start) + newName + sql.substring(end);
    }

    /**
     * 替换子表建表语句中 {@code USING} 后的超级表名称。
     *
     * @param definition   建表语句
     * @param newStableName 新超级表名（可带数据库限定）
     * @return 替换后的建表语句
     */
    public static String replaceUsingStableName(String definition, String newStableName) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(newStableName)) {
            return definition;
        }
        String sql = stripSemicolon(definition);
        int keyword = indexOfKeyword(sql, "USING", 0);
        if (keyword < 0) {
            return sql;
        }
        int start = keyword + "USING".length();
        while (start < sql.length() && Character.isWhitespace(sql.charAt(start))) {
            start++;
        }
        int end = objectNameEnd(sql, start);
        if (end <= start) {
            return sql;
        }
        return sql.substring(0, start) + newStableName + sql.substring(end);
    }

    /**
     * 定位对象名结束位置（支持反引号、双引号及多段限定名）。
     *
     * @param sql   SQL
     * @param start 起始位置
     * @return 结束位置，未找到返回 -1
     */
    private static int objectNameEnd(String sql, int start) {
        int index = start;
        int length = sql.length();
        while (index < length) {
            char ch = sql.charAt(index);
            if (ch == '`' || ch == '"') {
                char quote = ch;
                index++;
                boolean closed = false;
                while (index < length) {
                    char current = sql.charAt(index);
                    if (current == quote) {
                        if (index + 1 < length && sql.charAt(index + 1) == quote) {
                            index += 2;
                            continue;
                        }
                        index++;
                        closed = true;
                        break;
                    }
                    index++;
                }
                if (!closed) {
                    return -1;
                }
            } else {
                int segmentStart = index;
                while (index < length && isIdentifierChar(sql.charAt(index))) {
                    index++;
                }
                if (index == segmentStart) {
                    return -1;
                }
            }
            int cursor = index;
            while (cursor < length && Character.isWhitespace(sql.charAt(cursor))) {
                cursor++;
            }
            if (cursor < length && sql.charAt(cursor) == '.') {
                index = cursor + 1;
                while (index < length && Character.isWhitespace(sql.charAt(index))) {
                    index++;
                }
                continue;
            }
            break;
        }
        return index;
    }

    private static boolean isIdentifierChar(char ch) {
        return Character.isLetterOrDigit(ch) || ch == '_' || ch == '$';
    }

    /**
     * 查找引号之外的指定关键字。
     *
     * @param sql       SQL
     * @param keyword   关键字
     * @param fromIndex 起始位置
     * @return 关键字起始位置，未找到返回 -1
     */
    private static int indexOfKeyword(String sql, String keyword, int fromIndex) {
        boolean backtick = false;
        boolean doubleQuote = false;
        boolean singleQuote = false;
        int length = sql.length();
        for (int i = fromIndex; i < length; i++) {
            char ch = sql.charAt(i);
            if (singleQuote) {
                if (ch == '\\' && i + 1 < length) {
                    i++;
                } else if (ch == '\'') {
                    if (i + 1 < length && sql.charAt(i + 1) == '\'') {
                        i++;
                    } else {
                        singleQuote = false;
                    }
                }
                continue;
            }
            if (backtick) {
                if (ch == '`') {
                    if (i + 1 < length && sql.charAt(i + 1) == '`') {
                        i++;
                    } else {
                        backtick = false;
                    }
                }
                continue;
            }
            if (doubleQuote) {
                if (ch == '"') {
                    doubleQuote = false;
                }
                continue;
            }
            if (ch == '\'') {
                singleQuote = true;
                continue;
            }
            if (ch == '`') {
                backtick = true;
                continue;
            }
            if (ch == '"') {
                doubleQuote = true;
                continue;
            }
            if (i + keyword.length() <= length
                    && sql.regionMatches(true, i, keyword, 0, keyword.length())
                    && (i == 0 || !isIdentifierChar(sql.charAt(i - 1)))
                    && (i + keyword.length() == length || !isIdentifierChar(sql.charAt(i + keyword.length())))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 字段定义
     *
     * @param column 字段
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column) {
        String type = ShellTdengineColumnUtil.canonicalType(column.getType());
        Integer size = resolveSize(column, type);
        StringBuilder builder = new StringBuilder(quote(column.getName())).append(' ').append(type);
        if (size != null && supportsSize(type)) {
            builder.append('(').append(size).append(')');
        }
        // TDengine 首列为 TIMESTAMP 时隐式作为主键，同时该版本不接受 ts TIMESTAMP PRIMARY KEY 语法
        if (column.isPrimaryKey() && !"TIMESTAMP".equals(type)) {
            builder.append(" PRIMARY KEY");
        }
        return builder.toString();
    }

    /**
     * 解析字段长度，缺失或非法时按类型缺省长度补齐
     *
     * @param column 字段
     * @param type   规范化类型
     * @return 长度
     */
    private static Integer resolveSize(DBColumn column, String type) {
        Integer size = column.getSize();
        if (size == null) {
            size = ShellTdengineColumnUtil.parseSize(column.getType());
        }
        if ((size == null || size <= 0) && supportsSize(type)) {
            size = ShellTdengineColumnUtil.defaultSize(type);
        }
        return size;
    }

    /**
     * 类型是否带长度
     *
     * @param type 类型
     * @return 结果
     */
    public static boolean supportsSize(String type) {
        String value = ShellTdengineColumnUtil.normalizeType(type);
        return "VARCHAR".equals(value) || "NCHAR".equals(value) || "BINARY".equals(value)
                || "VARBINARY".equals(value) || "GEOMETRY".equals(value);
    }

    /**
     * 生成表/超级表定义
     *
     * @param tableName 表名
     * @param table     表对象
     * @param columns   字段列表
     * @return 定义
     */
    public static String tableDefinition(String tableName, TdengineTable table, List<? extends DBColumn> columns) {
        List<DBColumn> columnList = new ArrayList<>();
        List<DBColumn> tagList = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                    tagList.add(column);
                } else {
                    columnList.add(column);
                }
            }
        }
        if (columnList.isEmpty()) {
            throw new IllegalArgumentException("TDengine table requires at least one column");
        }
        String firstType = ShellTdengineColumnUtil.normalizeType(columnList.getFirst().getType());
        if (!"TIMESTAMP".equals(firstType)) {
            throw new IllegalArgumentException("TDengine table first column must be TIMESTAMP");
        }
        boolean stable = table != null && table.isStable();
        if (!stable && !tagList.isEmpty()) {
            throw new IllegalArgumentException("TDengine tags are only supported by stable");
        }
        if (columnList.size() < 2) {
            throw new IllegalArgumentException("TDengine table requires at least one data column besides the timestamp column");
        }
        StringBuilder builder = new StringBuilder("CREATE ").append(stable ? "STABLE " : "TABLE ")
                .append(quote(tableName)).append(" (");
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : columnList) {
            definitions.add(columnDefinition(column));
        }
        builder.append(String.join(", ", definitions)).append(')');
        if (stable) {
            if (tagList.isEmpty()) {
                throw new IllegalArgumentException("TDengine stable requires at least one tag column");
            }
            List<String> tags = new ArrayList<>();
            for (DBColumn tag : tagList) {
                tags.add(columnDefinition(tag));
            }
            builder.append(" TAGS (").append(String.join(", ", tags)).append(')');
        }
        String comment = table == null ? null : table.getComment();
        if (!StringUtil.isBlank(comment)) {
            builder.append(" COMMENT ").append(ShellTdengineDataUtil.literal(comment));
        }
        return builder.toString();
    }

    /**
     * 生成建表定义（普通表、子表或超级表）
     *
     * @param tableName 表名
     * @param table     表对象
     * @param columns   字段列表
     * @return 建表定义
     */
    public static String createTableDefinition(String tableName, TdengineTable table, List<? extends DBColumn> columns) {
        if (table != null && table.isChild()) {
            return childTableDefinition(tableName, table.getStableName(), table.getTagColumns(), table.getTagValues());
        }
        return tableDefinition(tableName, table, columns);
    }

    /**
     * 生成子表建表定义
     * <p>
     * TDengine 子表继承超级表数据列，创建时只指定超级表与各标签值；标签值留空生成 NULL。
     *
     * @param tableName   子表名
     * @param stableName  超级表名
     * @param tagColumns  超级表标签列
     * @param tagValues   标签值映射
     * @return 建表定义
     */
    public static String childTableDefinition(String tableName, String stableName,
                                              List<TdengineColumn> tagColumns, Map<String, String> tagValues) {
        if (StringUtil.isBlank(stableName)) {
            throw new IllegalArgumentException("TDengine child table requires a super table");
        }
        if (CollectionUtil.isEmpty(tagColumns)) {
            throw new IllegalArgumentException("TDengine super table requires at least one tag column");
        }
        List<String> tagNames = new ArrayList<>();
        List<String> values = new ArrayList<>();
        for (TdengineColumn tag : tagColumns) {
            if (tag == null || StringUtil.isBlank(tag.getName())) {
                continue;
            }
            tagNames.add(quote(tag.getName()));
            values.add(tagValueLiteral(tag, tagValues == null ? null : tagValues.get(tag.getName())));
        }
        if (tagNames.isEmpty()) {
            throw new IllegalArgumentException("TDengine super table requires at least one tag column");
        }
        return "CREATE TABLE " + quote(tableName) + " USING " + quote(stableName.trim())
                + " (" + String.join(", ", tagNames) + ") TAGS (" + String.join(", ", values) + ")";
    }

    /**
     * 格式化子表标签值
     *
     * @param tag   标签列
     * @param value 标签值
     * @return SQL 字面量
     */
    private static String tagValueLiteral(TdengineColumn tag, String value) {
        if (StringUtil.isBlank(value)) {
            return "NULL";
        }
        String type = ShellTdengineColumnUtil.normalizeType(tag.getType());
        String trimmed = value.trim();
        if ("BOOL".equals(type) || "BOOLEAN".equals(type)) {
            if ("true".equalsIgnoreCase(trimmed) || "1".equals(trimmed)) {
                return "true";
            }
            if ("false".equalsIgnoreCase(trimmed) || "0".equals(trimmed)) {
                return "false";
            }
            throw new IllegalArgumentException("Invalid TDengine BOOL tag value for " + tag.getName() + ": " + value);
        }
        if (type.contains("INT") || "FLOAT".equals(type) || "DOUBLE".equals(type)) {
            if (!NUMERIC_PATTERN.matcher(trimmed).matches()) {
                throw new IllegalArgumentException("Invalid TDengine numeric tag value for " + tag.getName() + ": " + value);
            }
            return trimmed;
        }
        return ShellTdengineDataUtil.literal(value);
    }

    /**
     * 添加索引定义
     *
     * @param database  数据库
     * @param tableName 表名
     * @param index     索引
     * @return 定义
     */
    public static String addIndexDefinition(String database, String tableName, DBIndex index) {
        if (index == null || CollectionUtil.isEmpty(index.getColumns())) {
            return null;
        }
        return indexDefinition(database, tableName, index.getName(), index.getColumns().getFirst().getColumnName());
    }

    /**
     * 校验索引是否满足 TDengine 约束：仅超级表标签列支持索引
     *
     * @param table   表对象
     * @param index   索引
     * @param columns 最终字段列表
     */
    public static void validateIndex(TdengineTable table, DBIndex index, List<? extends DBColumn> columns) {
        if (index == null || index.isDeleted() || CollectionUtil.isEmpty(index.getColumns())) {
            return;
        }
        if (table == null || !table.isStable()) {
            throw new IllegalArgumentException("TDengine index is only supported by stable");
        }
        String columnName = index.getColumns().getFirst().getColumnName();
        if (StringUtil.isBlank(columnName) || columns == null) {
            return;
        }
        for (DBColumn column : columns) {
            if (column == null || column.isDeleted() || !StringUtil.equalsIgnoreCase(column.getName(), columnName)) {
                continue;
            }
            if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                return;
            }
            break;
        }
        throw new IllegalArgumentException("TDengine index column must be a tag column: " + columnName);
    }

    /**
     * 批量校验索引：仅超级表标签列支持索引，且同一标签列只能存在一个索引
     *
     * @param table   表对象
     * @param indexes 最终索引列表
     * @param columns 最终字段列表
     */
    public static void validateIndexes(TdengineTable table, List<? extends DBIndex> indexes, List<? extends DBColumn> columns) {
        if (CollectionUtil.isEmpty(indexes)) {
            return;
        }
        for (int i = 0; i < indexes.size(); i++) {
            DBIndex index = indexes.get(i);
            if (index == null || index.isDeleted() || CollectionUtil.isEmpty(index.getColumns())) {
                continue;
            }
            validateIndex(table, index, columns);
            String columnName = index.getColumns().getFirst().getColumnName();
            if (StringUtil.isBlank(columnName)) {
                continue;
            }
            for (int j = i + 1; j < indexes.size(); j++) {
                DBIndex other = indexes.get(j);
                if (other == null || other.isDeleted() || CollectionUtil.isEmpty(other.getColumns())) {
                    continue;
                }
                String otherColumn = other.getColumns().getFirst().getColumnName();
                if (StringUtil.equalsIgnoreCase(columnName, otherColumn)) {
                    throw new IllegalArgumentException("TDengine tag column already has an index: " + columnName);
                }
            }
        }
    }

    /**
     * 建表时校验索引：TDengine 创建超级表会自动为首个标签列建索引，不能再显式创建同列索引
     *
     * @param table   表对象
     * @param indexes 最终索引列表
     * @param columns 最终字段列表
     */
    public static void validateCreateIndexes(TdengineTable table, List<? extends DBIndex> indexes, List<? extends DBColumn> columns) {
        validateIndexes(table, indexes, columns);
        if (CollectionUtil.isEmpty(indexes) || columns == null) {
            return;
        }
        String firstTag = null;
        for (DBColumn column : columns) {
            if (column == null || column.isDeleted()) {
                continue;
            }
            if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                firstTag = column.getName();
                break;
            }
        }
        if (StringUtil.isBlank(firstTag)) {
            return;
        }
        for (DBIndex index : indexes) {
            if (index == null || index.isDeleted() || CollectionUtil.isEmpty(index.getColumns())) {
                continue;
            }
            String columnName = index.getColumns().getFirst().getColumnName();
            if (StringUtil.equalsIgnoreCase(firstTag, columnName)) {
                throw new IllegalArgumentException("TDengine first tag column is indexed automatically: " + firstTag);
            }
        }
    }

    /**
     * 生成索引定义
     *
     * @param database   数据库
     * @param tableName  表名
     * @param indexName  索引名称
     * @param columnName 标签列名称
     * @return 定义
     */
    public static String indexDefinition(String database, String tableName, String indexName, String columnName) {
        if (StringUtil.isBlank(indexName) || StringUtil.isBlank(columnName)) {
            return null;
        }
        return "CREATE INDEX " + quote(indexName) + " ON " + qualified(database, tableName)
                + " (" + quote(columnName) + ")";
    }

    /**
     * 删除索引定义
     *
     * @param database  数据库
     * @param tableName 表名
     * @param indexName 索引名
     * @return 定义
     */
    public static String dropIndexDefinition(String database, String tableName, String indexName) {
        if (StringUtil.isBlank(indexName)) {
            return null;
        }
        return "DROP INDEX " + qualified(database, indexName);
    }

    /**
     * 标签类型定义
     *
     * @param column 标签字段
     * @return 定义
     */
    public static String tagTypeDefinition(DBColumn column) {
        String type = ShellTdengineColumnUtil.canonicalType(column.getType());
        Integer size = resolveSize(column, type);
        if (size != null && supportsSize(type)) {
            return type + "(" + size + ")";
        }
        return type;
    }

    /**
     * 表注释定义
     *
     * @param database  数据库
     * @param tableName 表名
     * @param comment   注释
     * @return 定义
     */
    public static String commentDefinition(String database, String tableName, String comment) {
        return commentDefinition(database, tableName, false, comment);
    }

    /**
     * 表注释定义
     *
     * @param database  数据库
     * @param tableName 表名
     * @param stable    是否超级表
     * @param comment   注释
     * @return 定义
     */
    public static String commentDefinition(String database, String tableName, boolean stable, String comment) {
        String qualified = qualified(database, tableName);
        String action = stable ? "ALTER STABLE " : "ALTER TABLE ";
        if (StringUtil.isBlank(comment)) {
            return action + qualified + " COMMENT ''";
        }
        return action + qualified + " COMMENT " + ShellTdengineDataUtil.literal(comment);
    }

    /**
     * 表类型
     *
     * @param table 表对象
     * @param name  表名
     * @return 类型
     */
    public static TdengineIndex newIndex(String name, String columnName) {
        TdengineIndex index = new TdengineIndex(name);
        index.addColumn(columnName);
        return index;
    }
}
