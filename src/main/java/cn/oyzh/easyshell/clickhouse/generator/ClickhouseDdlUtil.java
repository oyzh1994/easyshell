package cn.oyzh.easyshell.clickhouse.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseIndex;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ClickHouse DDL 公共工具。
 * <p>
 * ClickHouse 标识符使用反引号（同时兼容双引号），列类型为原生类型（String、UInt64、
 * Decimal(p,s)、DateTime64(3)、Array(T)、Nullable(T) 等），表需指定 ENGINE 与 ORDER BY。
 * 无传统索引，数据跳过索引通过 {@code ALTER TABLE ... ADD/DROP INDEX} 维护。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public final class ClickhouseDdlUtil {

    private static final Pattern ENGINE_PATTERN = Pattern.compile("(?is)\\bENGINE\\s*=\\s*([A-Za-z0-9_]+(?:\\s*\\([^)]*\\))?)");

    private static final Pattern ORDER_BY_PATTERN = Pattern.compile("(?is)\\bORDER\\s+BY\\s+([^\\n]+?)(?=\\s+(?:PRIMARY\\s+KEY|PARTITION\\s+BY|SAMPLE\\s+BY|TTL|SETTINGS|COMMENT)\\b|$)");

    private static final Pattern PARTITION_PATTERN = Pattern.compile("(?is)\\bPARTITION\\s+BY\\s+([^\\n]+?)(?=\\s+(?:PRIMARY\\s+KEY|ORDER\\s+BY|SAMPLE\\s+BY|TTL|SETTINGS|COMMENT)\\b|$)");

    private static final Pattern TTL_PATTERN = Pattern.compile("(?is)\\bTTL\\s+([^\\n]+?)(?=\\s*\\n\\s*(?:SETTINGS|COMMENT)\\b|\\s*$)");

    private static final Pattern SETTINGS_PATTERN = Pattern.compile("(?is)\\bSETTINGS\\s+([^\\n]+?)(?=\\s*\\n\\s*COMMENT\\b|\\s*$)");


    /**
     * MergeTree 中只读、无法通过 ALTER TABLE MODIFY/RESET SETTING 修改的设置。
     */
    private static final java.util.Set<String> IMMUTABLE_MERGE_TREE_SETTINGS = java.util.Set.of(
            "add_minmax_index_for_block_number_column",
            "add_minmax_index_for_block_offset_column",
            "add_minmax_index_for_numeric_columns",
            "add_minmax_index_for_string_columns",
            "add_minmax_index_for_temporal_columns",
            "allow_tuple_element_aggregation",
            "enable_mixed_granularity_parts",
            "index_granularity",
            "index_granularity_bytes",
            "share_nested_offsets",
            "table_disk"
    );

    private ClickhouseDdlUtil() {
    }

    public static String quote(String name) {
        if (name == null) {
            return null;
        }
        return "`" + name.replace("`", "``") + "`";
    }

    public static String qualified(String database, String name) {
        if (StringUtil.isBlank(database)) {
            return quote(name);
        }
        return quote(database) + "." + quote(name);
    }

    public static String literal(String value) {
        if (value == null) {
            return "NULL";
        }
        return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("ClickHouse object name is empty");
        }
    }

    public static String stripSemicolon(String definition) {
        String text = StringUtil.blankToDefault(definition, "").trim();
        while (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        return text;
    }

    public static String baseType(DBColumn column) {
        String rawType = column == null || column.getType() == null ? "String" : column.getType().trim();
        return ShellClickhouseColumnUtil.standardType(rawType);
    }

    /**
     * ClickHouse 类型 SQL：按可空标记决定是否包 Nullable
     *
     * @param column 列
     * @return 类型 SQL
     */
    public static String ddlType(DBColumn column) {
        String raw = column == null || StringUtil.isBlank(column.getType()) ? "String" : column.getType().trim();
        raw = ShellClickhouseColumnUtil.canonicalType(raw);
        boolean nullable = column != null && column.isNullable();
        boolean wrapped = ShellClickhouseColumnUtil.isNullableType(raw)
                || raw.regionMatches(true, 0, "LowCardinality(Nullable(", 0, 23);
        if (nullable && !wrapped) {
            return "Nullable(" + raw + ")";
        }
        if (!nullable && raw.regionMatches(true, 0, "Nullable(", 0, 9) && raw.endsWith(")")) {
            return raw.substring(9, raw.length() - 1);
        }
        return raw;
    }

    /**
     * 默认值表达式
     *
     * @param column 列
     * @return 默认值 SQL 或 null
     */
    public static String defaultValueSql(DBColumn column) {
        if (column == null) {
            return null;
        }
        Object value = column.getDefaultValue();
        if (value == null) {
            return null;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        String text = value.toString().trim();
        if (text.isEmpty() || text.equalsIgnoreCase("NULL")) {
            return null;
        }
        return text;
    }

    /**
     * 字段定义
     *
     * @param column 列
     * @return 定义
     */
    public static String columnDefinition(DBColumn column) {
        StringBuilder sql = new StringBuilder(quote(column.getName())).append(' ').append(ddlType(column));
        if (column.isGenerated()) {
            String expression = StringUtil.blankToDefault(column.getGeneratedExpression(), "").trim();
            sql.append(" MATERIALIZED ").append(expression.isEmpty() ? "''" : expression);
        } else {
            String defaultSql = defaultValueSql(column);
            if (StringUtil.isNotBlank(defaultSql)) {
                sql.append(" DEFAULT ").append(defaultSql);
            }
        }
        if (StringUtil.isNotBlank(column.getComment())) {
            sql.append(" COMMENT ").append(literal(column.getComment()));
        }
        return sql.toString();
    }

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
     * 建表语句（不含分号）
     *
     * @param database  数据库
     * @param tableName 表名
     * @param columns   列
     * @param engine    引擎
     * @param orderBy   排序键
     * @param partitionBy 分区键
     * @param primaryKey 主键表达式
     * @param sampleBy  采样键
     * @param ttl       TTL
     * @param settings  设置
     * @param comment   表注释
     * @return 建表 SQL
     */
    public static String tableDefinition(String database, String tableName, List<? extends DBColumn> columns,
                                         String engine, String orderBy, String partitionBy, String primaryKey,
                                         String sampleBy, String ttl, String settings, String comment) {
        requireName(tableName);
        List<DBColumn> effective = effectiveColumns(columns);
        if (effective.isEmpty()) {
            throw new IllegalArgumentException("ClickHouse table requires at least one column");
        }
        List<String> definitions = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        for (DBColumn column : effective) {
            requireName(column.getName());
            definitions.add(columnDefinition(column));
            if (column.isPrimaryKey() && StringUtil.isBlank(orderBy) && StringUtil.isBlank(primaryKey)) {
                keys.add(quote(column.getName()));
            }
        }
        StringBuilder sql = new StringBuilder("CREATE TABLE ").append(qualified(database, tableName))
                .append(" (\n    ").append(String.join(",\n    ", definitions)).append("\n)\nENGINE = ")
                .append(StringUtil.isBlank(engine) ? "MergeTree" : engine.trim());
        String order = StringUtil.isBlank(orderBy)
                ? (keys.isEmpty() ? "tuple()" : String.join(", ", keys)) : orderBy.trim();
        if (StringUtil.isNotBlank(partitionBy)) {
            sql.append("\nPARTITION BY ").append(partitionBy.trim());
        }
        sql.append("\nORDER BY ").append(order);
        if (StringUtil.isNotBlank(primaryKey)) {
            sql.append("\nPRIMARY KEY ").append(primaryKey.trim());
        }
        if (StringUtil.isNotBlank(sampleBy)) {
            sql.append("\nSAMPLE BY ").append(sampleBy.trim());
        }
        if (StringUtil.isNotBlank(ttl)) {
            sql.append("\nTTL ").append(ttl.trim());
        }
        if (StringUtil.isNotBlank(settings)) {
            sql.append("\nSETTINGS ").append(settings.trim());
        }
        if (StringUtil.isNotBlank(comment)) {
            sql.append("\nCOMMENT ").append(literal(comment));
        }
        return sql.toString();
    }

    public static String viewDefinition(String database, String viewName, String definition) {
        requireName(viewName);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("ClickHouse view definition is empty");
        }
        return "CREATE VIEW " + qualified(database, viewName) + " AS\n" + stripSemicolon(definition);
    }

    public static String viewReplaceDefinition(String database, String viewName, String definition) {
        requireName(viewName);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("ClickHouse view definition is empty");
        }
        return "CREATE OR REPLACE VIEW " + qualified(database, viewName) + " AS\n" + stripSemicolon(definition);
    }

    /**
     * 数据跳过索引的表达式（取第一列表达式）
     *
     * @param index 索引
     * @return 表达式
     */
    public static String indexExpression(DBIndex index) {
        if (index == null || CollectionUtil.isEmpty(index.getColumns())) {
            return null;
        }
        List<String> expressions = new ArrayList<>();
        for (DBIndexColumn column : index.getColumns()) {
            if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                expressions.add(column.getColumnName().trim());
            }
        }
        return expressions.isEmpty() ? null : String.join(", ", expressions);
    }

    /**
     * 索引类型（ClickHouse 的跳过索引类型，如 minmax、set、bloom_filter）
     *
     * @param index 索引
     * @return 类型
     */
    public static String indexType(DBIndex index) {
        if (index == null) {
            return "minmax";
        }
        if (index instanceof ClickhouseIndex clickhouseIndex && StringUtil.isNotBlank(clickhouseIndex.getIndexType())) {
            return clickhouseIndex.getIndexType().trim();
        }
        String type = index.getType();
        if (StringUtil.isBlank(type) || "NORMAL".equalsIgnoreCase(type) || "UNIQUE".equalsIgnoreCase(type)) {
            return "minmax";
        }
        return type.trim();
    }

    /**
     * 索引粒度
     *
     * @param index 索引
     * @return 粒度
     */
    public static int indexGranularity(DBIndex index) {
        if (index instanceof ClickhouseIndex clickhouseIndex && clickhouseIndex.getGranularity() > 0) {
            return clickhouseIndex.getGranularity();
        }
        return 1;
    }

    public static String addIndexDefinition(String database, String tableName, DBIndex index) {
        String expression = indexExpression(index);
        if (StringUtil.isBlank(expression) || StringUtil.isBlank(index.getName())) {
            return null;
        }
        return "ALTER TABLE " + qualified(database, tableName) + " ADD INDEX IF NOT EXISTS "
                + quote(index.getName()) + " " + expression + " TYPE " + indexType(index)
                + " GRANULARITY " + indexGranularity(index);
    }

    public static String dropIndexDefinition(String database, String tableName, String indexName) {
        if (StringUtil.isBlank(indexName) || StringUtil.isBlank(tableName)) {
            return null;
        }
        return "ALTER TABLE " + qualified(database, tableName) + " DROP INDEX IF EXISTS " + quote(indexName);
    }

    /**
     * 从建表语句提取引擎
     *
     * @param createSql 建表 SQL
     * @return 引擎
     */
    public static String parseEngine(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return null;
        }
        Matcher matcher = ENGINE_PATTERN.matcher(createSql);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    /**
     * 从建表语句提取 ORDER BY
     *
     * @param createSql 建表 SQL
     * @return ORDER BY
     */
    public static String parseOrderBy(String createSql) {
        return matchClause(ORDER_BY_PATTERN, createSql);
    }

    /**
     * 从建表语句提取 PARTITION BY
     *
     * @param createSql 建表 SQL
     * @return PARTITION BY
     */
    public static String parsePartitionBy(String createSql) {
        return matchClause(PARTITION_PATTERN, createSql);
    }

    /**
     * 从建表语句提取 TTL
     *
     * @param createSql 建表 SQL
     * @return TTL
     */
    public static String parseTtl(String createSql) {
        return matchClause(TTL_PATTERN, createSql);
    }

    /**
     * 从建表语句提取 SETTINGS
     *
     * @param createSql 建表 SQL
     * @return SETTINGS
     */
    public static String parseSettings(String createSql) {
        String settings = matchClause(SETTINGS_PATTERN, createSql);
        if (StringUtil.isBlank(settings)) {
            return settings;
        }
        Map<String, String> map = parseSettingsMap(settings);
        map.keySet().removeIf(key -> IMMUTABLE_MERGE_TREE_SETTINGS.contains(key.toLowerCase(java.util.Locale.ROOT)));
        if (map.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, String> entry : map.entrySet()) {
            parts.add(entry.getKey() + " = " + entry.getValue());
        }
        return String.join(", ", parts);
    }

    /**
     * 修改表注释语句
     *
     * @param database  数据库
     * @param tableName 表名
     * @param comment   注释，空串表示清除
     * @return SQL
     */
    public static String commentDefinition(String database, String tableName, String comment) {
        return "ALTER TABLE " + qualified(database, tableName) + " MODIFY COMMENT "
                + literal(StringUtil.blankToDefault(comment, ""));
    }

    /**
     * 修改表 TTL 语句
     *
     * @param database  数据库
     * @param tableName 表名
     * @param oldTtl    原 TTL
     * @param newTtl    新 TTL
     * @return SQL，未变化返回 null
     */
    public static String ttlDefinition(String database, String tableName, String oldTtl, String newTtl) {
        String oldValue = StringUtil.blankToDefault(oldTtl, "").trim();
        String newValue = StringUtil.blankToDefault(newTtl, "").trim();
        if (Objects.equals(oldValue, newValue)) {
            return null;
        }
        if (newValue.isEmpty()) {
            return "ALTER TABLE " + qualified(database, tableName) + " REMOVE TTL";
        }
        return "ALTER TABLE " + qualified(database, tableName) + " MODIFY TTL " + newValue;
    }

    /**
     * 修改表 SETTINGS 语句
     *
     * @param database    数据库
     * @param tableName   表名
     * @param oldSettings 原 SETTINGS
     * @param newSettings 新 SETTINGS
     * @return SQL 列表
     */
    public static List<String> settingsDefinitions(String database, String tableName, String oldSettings, String newSettings) {
        Map<String, String> oldMap = parseSettingsMap(oldSettings);
        Map<String, String> newMap = parseSettingsMap(newSettings);
        List<String> modify = new ArrayList<>();
        List<String> reset = new ArrayList<>();
        for (Map.Entry<String, String> entry : newMap.entrySet()) {
            if (IMMUTABLE_MERGE_TREE_SETTINGS.contains(entry.getKey().toLowerCase(java.util.Locale.ROOT))) {
                continue;
            }
            if (!Objects.equals(oldMap.get(entry.getKey()), entry.getValue())) {
                modify.add(entry.getKey() + " = " + entry.getValue());
            }
        }
        for (String key : oldMap.keySet()) {
            if (!newMap.containsKey(key)
                    && !IMMUTABLE_MERGE_TREE_SETTINGS.contains(key.toLowerCase(java.util.Locale.ROOT))) {
                reset.add(key);
            }
        }
        List<String> statements = new ArrayList<>();
        if (!modify.isEmpty()) {
            statements.add("ALTER TABLE " + qualified(database, tableName)
                    + " MODIFY SETTING " + String.join(", ", modify));
        }
        if (!reset.isEmpty()) {
            statements.add("ALTER TABLE " + qualified(database, tableName)
                    + " RESET SETTING " + String.join(", ", reset));
        }
        return statements;
    }

    private static Map<String, String> parseSettingsMap(String settings) {
        Map<String, String> result = new LinkedHashMap<>();
        if (StringUtil.isBlank(settings)) {
            return result;
        }
        List<String> parts = new ArrayList<>();
        int depth = 0;
        char quote = 0;
        int start = 0;
        String text = settings.trim();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (c == '\\' && i + 1 < text.length()) {
                    i++;
                } else if (c == quote) {
                    quote = 0;
                }
                continue;
            }
            if (c == '\'' || c == '"' || c == '`') {
                quote = c;
            } else if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                depth = Math.max(0, depth - 1);
            } else if (c == ',' && depth == 0) {
                parts.add(text.substring(start, i));
                start = i + 1;
            }
        }
        parts.add(text.substring(start));
        for (String part : parts) {
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = part.substring(0, eq).trim();
            String value = part.substring(eq + 1).trim();
            if (StringUtil.isNotBlank(key)) {
                result.put(key, value);
            }
        }
        return result;
    }

    private static String matchClause(Pattern pattern, String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = pattern.matcher(sql);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    /**
     * 修改表是否需要无法在线完成的变更（此处仅供设计页预览）
     *
     * @param param 参数
     * @return 是否
     */
    public static boolean rebuildRequired(DBTableAlertParam<?> param) {
        return false;
    }

    public static Map<String, String> renamedColumns(List<? extends DBColumn> columns) {
        Map<String, String> result = new LinkedHashMap<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null) {
                    String original = StringUtil.blankToDefault(column.originalName(), column.getName());
                    if (StringUtil.isNotBlank(original) && !StringUtil.equals(original, column.getName())) {
                        result.put(original, column.getName());
                    }
                }
            }
        }
        return result;
    }

    public static String normalizeType(String type) {
        return ShellClickhouseColumnUtil.normalizeType(type);
    }

    public static String upper(String value) {
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }
}