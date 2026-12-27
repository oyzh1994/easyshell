package cn.oyzh.easyshell.data.duckdb;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.duckdb.object.DuckdbCheck;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Duckdb 数据导入 / 转储 SQL 转换工具。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class ShellDuckdbDataSqlUtil {

    /**
     * 日期时间格式
     */
    private static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /**
     * 日期格式
     */
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    /**
     * 时间格式
     */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_TIME;

    /**
     * 日期时间格式，保留秒以下精度
     */
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    /**
     * 带时区偏移的日期时间格式
     */
    private static final DateTimeFormatter OFFSET_DATE_TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private ShellDuckdbDataSqlUtil() {
    }

    /**
     * 转换为插入 SQL 列表
     *
     * @param tableName 表名称
     * @param columns   字段列表
     * @param records   记录列表
     * @return 插入 SQL 列表
     */
    public static List<String> toInsertSql(String tableName, List<? extends DBColumn> columns,
                                           List<Map<String, Object>> records) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Duckdb insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("Duckdb insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        for (Map<String, Object> record : records) {
            List<DBColumn> insertColumns = insertColumns(columns, record);
            if (insertColumns.isEmpty()) {
                sqlList.add("INSERT INTO " + DBUtil.wrap(tableName, DBDialect.DUCKDB) + " DEFAULT VALUES;");
                continue;
            }
            Map<String, Object> normalized = normalize(columns, record);
            StringBuilder sql = new StringBuilder("INSERT INTO ")
                    .append(DBUtil.wrap(tableName, DBDialect.DUCKDB)).append(" (");
            for (int index = 0; index < insertColumns.size(); index++) {
                if (index > 0) {
                    sql.append(", ");
                }
                sql.append(DBUtil.wrap(insertColumns.get(index).getName(), DBDialect.DUCKDB));
            }
            sql.append(") VALUES (");
            for (int index = 0; index < insertColumns.size(); index++) {
                if (index > 0) {
                    sql.append(", ");
                }
                DBColumn column = insertColumns.get(index);
                sql.append(literal(normalized.get(column.getName()), column));
            }
            sqlList.add(sql.append(");").toString());
        }
        return sqlList;
    }

    /**
     * 转换单条记录为插入 SQL
     *
     * @param tableName 表名称
     * @param columns   字段列表
     * @param record    记录
     * @return 插入 SQL
     */
    public static String toInsertSql(String tableName, List<? extends DBColumn> columns,
                                     Map<String, Object> record) {
        return toInsertSql(tableName, columns, List.of(record)).getFirst();
    }

    /**
     * 生成 SQL 字面量
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String literal(Object value) {
        return literal(value, null);
    }

    /**
     * 按列类型生成 SQL 字面量。
     *
     * @param value  值
     * @param column 目标列
     * @return SQL 字面量
     */
    public static String literal(Object value, DBColumn column) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (isCompoundValue(value)) {
            return compoundLiteral(value, isMapColumn(column));
        }
        value = ShellDuckdbDataUtil.valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof java.sql.Date date) {
            return ShellDuckdbDataUtil.literal(DATE_FORMATTER.format(date.toLocalDate()));
        }
        if (value instanceof java.sql.Time time) {
            return ShellDuckdbDataUtil.literal(TIME_FORMATTER.format(time.toLocalTime()));
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return ShellDuckdbDataUtil.literal(formatDateTime(timestamp.toLocalDateTime()));
        }
        if (value instanceof Date date) {
            return ShellDuckdbDataUtil.literal(DateUtil.format(date, DATE_TIME_PATTERN));
        }
        if (value instanceof LocalDate date) {
            return ShellDuckdbDataUtil.literal(DATE_FORMATTER.format(date));
        }
        if (value instanceof LocalTime time) {
            return ShellDuckdbDataUtil.literal(TIME_FORMATTER.format(time));
        }
        if (value instanceof LocalDateTime date) {
            return ShellDuckdbDataUtil.literal(formatDateTime(date));
        }
        if (value instanceof OffsetDateTime date) {
            return ShellDuckdbDataUtil.literal(formatOffsetDateTime(date));
        }
        if (value instanceof Temporal temporal) {
            return ShellDuckdbDataUtil.literal(formatTemporal(temporal));
        }
        return ShellDuckdbDataUtil.literal(value);
    }

    /**
     * 是否为列表、结构、映射或数组等复合值。
     *
     * @param value 值
     * @return true 表示需要按复合类型字面量输出
     */
    private static boolean isCompoundValue(Object value) {
        if (value instanceof Map<?, ?> || value instanceof Collection<?>
                || value instanceof java.sql.Struct || value instanceof java.sql.Array) {
            return true;
        }
        return value != null && value.getClass().isArray() && !(value instanceof byte[]);
    }

    /**
     * 判断目标列是否为 MAP 类型。
     *
     * @param column 列
     * @return true 表示 MAP 列
     */
    private static boolean isMapColumn(DBColumn column) {
        return column != null && column.getType() != null
                && column.getType().toUpperCase(Locale.ROOT).contains("MAP");
    }

    /**
     * 生成复合类型字面量。
     *
     * @param value   复合值
     * @param mapType 目标是否为 MAP 类型
     * @return SQL 字面量
     */
    private static String compoundLiteral(Object value, boolean mapType) {
        if (value instanceof Map<?, ?> map) {
            return mapLiteral(map, mapType);
        }
        if (value instanceof Collection<?> collection) {
            return listLiteral(collection);
        }
        if (value instanceof java.sql.Array array) {
            try {
                return compoundLiteral(array.getArray(), mapType);
            } catch (java.sql.SQLException ex) {
                throw new ShellException(ex);
            }
        }
        if (value instanceof java.sql.Struct struct) {
            return structLiteral(struct);
        }
        if (value != null && value.getClass().isArray()) {
            int length = java.lang.reflect.Array.getLength(value);
            List<String> items = new ArrayList<>(length);
            for (int index = 0; index < length; index++) {
                items.add(literal(java.lang.reflect.Array.get(value, index)));
            }
            return "[" + String.join(", ", items) + "]";
        }
        return ShellDuckdbDataUtil.literal(String.valueOf(value));
    }

    /**
     * 生成 MAP/STRUCT 字典字面量。
     *
     * @param map     键值数据
     * @param mapType 是否输出为 MAP
     * @return SQL 字面量
     */
    private static String mapLiteral(Map<?, ?> map, boolean mapType) {
        List<String> entries = new ArrayList<>(map.size());
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            entries.add(literal(String.valueOf(entry.getKey())) + ": " + literal(entry.getValue()));
        }
        return (mapType ? "MAP " : "") + "{" + String.join(", ", entries) + "}";
    }

    /**
     * 生成 LIST 字面量。
     *
     * @param collection 集合
     * @return SQL 字面量
     */
    private static String listLiteral(Collection<?> collection) {
        List<String> items = new ArrayList<>(collection.size());
        for (Object item : collection) {
            items.add(literal(item));
        }
        return "[" + String.join(", ", items) + "]";
    }

    /**
     * 生成 JDBC STRUCT 的位置参数行字面量。
     *
     * @param struct JDBC 结构
     * @return SQL 字面量
     */
    private static String structLiteral(java.sql.Struct struct) {
        try {
            Object[] attributes = struct.getAttributes();
            List<String> items = new ArrayList<>(attributes.length);
            for (Object attribute : attributes) {
                items.add(literal(attribute));
            }
            return "ROW(" + String.join(", ", items) + ")";
        } catch (java.sql.SQLException ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 格式化日期时间，输出 DuckDB 可识别的空格分隔形式。
     *
     * @param dateTime 日期时间
     * @return 格式化文本
     */
    private static String formatDateTime(LocalDateTime dateTime) {
        return DATE_TIME_FORMATTER.format(dateTime).replace('T', ' ');
    }

    /**
     * 格式化带偏移量的日期时间。
     *
     * @param dateTime 日期时间
     * @return 格式化文本
     */
    private static String formatOffsetDateTime(OffsetDateTime dateTime) {
        return OFFSET_DATE_TIME_FORMATTER.format(dateTime).replace('T', ' ');
    }

    /**
     * 按时间对象实际支持的字段格式化，避免日期对象缺少时分秒字段时强行按日期时间输出。
     *
     * @param temporal 时间对象
     * @return 格式化文本
     */
    private static String formatTemporal(Temporal temporal) {
        boolean dateSupported = temporal.isSupported(ChronoField.EPOCH_DAY);
        boolean timeSupported = temporal.isSupported(ChronoField.NANO_OF_DAY);
        if (dateSupported && timeSupported) {
            if (temporal.isSupported(ChronoField.OFFSET_SECONDS)) {
                return OFFSET_DATE_TIME_FORMATTER.format(temporal).replace('T', ' ');
            }
            return DATE_TIME_FORMATTER.format(temporal).replace('T', ' ');
        }
        if (dateSupported) {
            return DATE_FORMATTER.format(temporal);
        }
        if (timeSupported) {
            return TIME_FORMATTER.format(temporal);
        }
        return temporal.toString();
    }

    /**
     * 过滤需要插入的字段
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 字段列表
     */
    private static List<DBColumn> insertColumns(List<? extends DBColumn> columns, Map<String, Object> record) {
        return columns.stream()
                .filter(column -> !column.isGenerated())
                .filter(column -> record != null && record.containsKey(column.getName()))
                .map(column -> (DBColumn) column)
                .toList();
    }

    /**
     * 规范化记录中的值
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 规范化后的记录
     */
    private static Map<String, Object> normalize(List<? extends DBColumn> columns, Map<String, Object> record) {
        Map<String, Object> values = new HashMap<>(record);
        for (DBColumn column : columns) {
            if (column.isGenerated()) {
                values.remove(column.getName());
                continue;
            }
            if (values.containsKey(column.getName())) {
                values.put(column.getName(), normalizeValue(column, values.get(column.getName())));
            }
        }
        return values;
    }

    /**
     * 按字段类型规范化导入值
     *
     * @param column 列
     * @param value  值
     * @return 处理结果
     */
    public static Object normalizeValue(DBColumn column, Object value) {
        if (isCompoundValue(value)) {
            return value;
        }
        value = ShellDuckdbDataUtil.valueStandardization(value);
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof CharSequence text && text.isEmpty()) {
            return "";
        }
        String type = column == null || column.getType() == null
                ? "" : column.getType().trim().toUpperCase(Locale.ROOT);
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return "";
        }
        if (type.contains("COUNTER") || type.contains("INT") || type.equals("LONG")
                || type.equals("BYTE")) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (type.equals("CURRENCY") || type.contains("DECIMAL") || type.contains("NUMERIC")) {
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (type.equals("DOUBLE") || type.equals("FLOAT") || type.equals("REAL") || type.equals("SINGLE")) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (type.equals("BIT") || type.equals("BOOLEAN") || type.equals("YESNO") || type.equals("LOGICAL")) {
            if ("1".equalsIgnoreCase(text) || "true".equalsIgnoreCase(text)) {
                return Boolean.TRUE;
            }
            if ("0".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text)) {
                return Boolean.FALSE;
            }
            return value;
        }
        if (type.equals("BINARY") || type.equals("VARBINARY") || type.equals("LONGBINARY")
                || type.equals("OLE") || type.equals("IMAGE")) {
            byte[] bytes = parseBinary(text);
            return bytes == null ? value : bytes;
        }
        return value;
    }

    /**
     * 解析二进制字面量
     *
     * @param text 文本
     * @return 字节数组
     */
    private static byte[] parseBinary(String text) {
        String hex = null;
        if (text.length() >= 3 && (text.startsWith("X'") || text.startsWith("x'")) && text.endsWith("'")) {
            hex = text.substring(2, text.length() - 1);
        } else if (text.length() > 2 && (text.startsWith("0x") || text.startsWith("0X"))) {
            hex = text.substring(2);
        }
        if (hex == null || (hex.length() & 1) != 0 || !hex.matches("[0-9a-fA-F]*")) {
            return null;
        }
        try {
            return HexFormat.of().parseHex(hex);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /**
     * 将 DuckdbColumn 列表转换为 DBColumn 列表（避免泛型通配冲突）
     *
     * @param columns 字段列表
     * @return 字段列表
     */
    public static List<DBColumn> asDbColumns(List<? extends DuckdbColumn> columns) {
        return columns == null ? List.of() : new ArrayList<>(columns);
    }

    /**
     * 生成表结构 SQL（含主键、外键与唯一约束，不含普通索引）
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellDuckdbClient client, String tableName) {
        return tableCreateSql(client, null, tableName);
    }

    /**
     * 生成表结构 SQL（含自增序列、主键、检查约束与外键，不含普通索引）
     * <p>
     * 对象名不限定 schema，供转储文件/传输在当前目标 schema 作用域执行。
     *
     * @param client    客户端
     * @param schema    源 schema
     * @param tableName 表名称
     * @return 建表 SQL（可能包含多条以分号分隔的语句）
     */
    public static String tableCreateSql(ShellDuckdbClient client, String schema, String tableName) {
        List<DuckdbColumn> columns = client.selectColumns(new DBColumnSelectParam(null, schema, tableName));
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Duckdb table does not exist or has no columns: " + tableName);
        }
        List<DuckdbCheck> checks = client.selectChecks(new DBCheckSelectParam(null, schema, tableName));
        List<DBForeignKey> foreignKeys = new ArrayList<>(
                client.selectForeignKeys(new DBForeignKeySelectParam(null, schema, tableName)));
        List<String> uniqueConstraintSql = new ArrayList<>(
                client.uniqueConstraintDefinitions(schema, tableName, columns));
        for (DBIndex index : client.selectIndexes(client.indexesParam(null, schema, tableName))) {
            if (DuckdbDdlUtil.isUniqueConstraintIndex(index)) {
                uniqueConstraintSql.add(DuckdbDdlUtil.uniqueConstraintDefinition(index));
            }
        }
        List<String> uniqueConstraints = DuckdbDdlUtil.distinctConstraints(uniqueConstraintSql);
        List<String> statements = DuckdbDdlUtil.tableCreateStatements(null, tableName, columns, checks,
                foreignKeys, uniqueConstraints);
        return statements.stream()
                .map(DuckdbDdlUtil::stripSemicolon)
                .collect(java.util.stream.Collectors.joining(";\n"));
    }

    /**
     * 生成自增序列同步语句：把序列推进到表中当前最大值，避免恢复/传输后新增记录撞主键
     *
     * @param tableName 表名称
     * @param columns   字段列表
     * @return setval 语句列表
     */
    public static List<String> autoIncrementSequenceSyncSqls(String tableName, List<? extends DuckdbColumn> columns) {
        List<String> sqls = new ArrayList<>();
        if (CollectionUtil.isEmpty(columns)) {
            return sqls;
        }
        for (DuckdbColumn column : columns) {
            if (column == null || !column.isAutoIncrement() || column.isGenerated()) {
                continue;
            }
            String seqName = DuckdbDdlUtil.sequenceName(column, tableName);
            String sql = "SELECT setval(" + DuckdbDdlUtil.literal(seqName) + ", COALESCE((SELECT MAX("
                    + DuckdbDdlUtil.quote(column.getName()) + ") FROM " + DuckdbDdlUtil.quote(tableName) + "), 1))";
            if (!sqls.contains(sql)) {
                sqls.add(sql);
            }
        }
        return sqls;
    }

    /**
     * 查询表的普通索引定义（唯一索引已内联进表结构 UNIQUE 约束，不重复输出）
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 索引定义列表
     */
    public static List<String> plainIndexDefinitions(ShellDuckdbClient client, String tableName) {
        return plainIndexDefinitions(client, null, tableName);
    }

    /**
     * 执行 plainIndexDefinitions 操作。
     *
     * @param client 客户端。
     * @param schema 模式。
     * @param tableName 表名称。
     * @return 处理结果。
     */
    public static List<String> plainIndexDefinitions(ShellDuckdbClient client, String schema, String tableName) {
        List<String> definitions = new ArrayList<>();
        for (DBIndex index : client.selectIndexes(client.indexesParam(null, schema, tableName))) {
            if (index == null || index.isDeleted() || DuckdbDdlUtil.isUniqueConstraintIndex(index)) {
                continue;
            }
            String definition = DuckdbDdlUtil.indexDefinition(index, tableName);
            if (StringUtil.isNotBlank(definition)) {
                definitions.add(definition);
            }
        }
        return definitions;
    }

    /**
     * 按外键依赖对表排序（被引用表在前），保证转储/运行 SQL 时外键引用目标已存在
     *
     * @param client     客户端
     * @param tableNames 表名列表
     * @return 排序后的表名列表
     */
    public static List<String> sortByForeignKey(ShellDuckdbClient client, List<String> tableNames) {
        return sortByForeignKey(client, null, tableNames);
    }

    /**
     * 执行 sortByForeignKey 操作。
     *
     * @param client 客户端。
     * @param schema 模式。
     * @param tableNames 表名称列表。
     * @return 处理结果。
     */
    public static List<String> sortByForeignKey(ShellDuckdbClient client, String schema, List<String> tableNames) {
        if (CollectionUtil.isEmpty(tableNames)) {
            return new ArrayList<>();
        }
        Map<String, String> canonical = new LinkedHashMap<>();
        for (String name : tableNames) {
            canonical.put(name.toLowerCase(Locale.ROOT), name);
        }
        Map<String, Set<String>> references = new HashMap<>();
        for (String tableName : tableNames) {
            Set<String> targets = new LinkedHashSet<>();
            try {
                for (DBForeignKey foreignKey : client.selectForeignKeys(
                        new DBForeignKeySelectParam(null, schema, tableName))) {
                    if (foreignKey == null || StringUtil.isBlank(foreignKey.getReferencedTable())) {
                        continue;
                    }
                    String target = canonical.get(foreignKey.getReferencedTable().toLowerCase(Locale.ROOT));
                    if (target != null && !StringUtil.equalsIgnoreCase(target, tableName)) {
                        targets.add(target);
                    }
                }
            } catch (Exception ignored) {
                // 外键元数据读取失败不影响排序，按原顺序输出
            }
            references.put(tableName, targets);
        }
        List<String> ordered = new ArrayList<>();
        Set<String> visiting = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        for (String tableName : tableNames) {
            visitTable(tableName, references, visiting, visited, ordered);
        }
        return ordered;
    }

    /**
     * 深度优先访问表依赖
     *
     * @param tableName  表名称
     * @param references 依赖关系
     * @param visiting   访问中集合
     * @param visited    已访问集合
     * @param ordered    输出顺序
     */
    private static void visitTable(String tableName, Map<String, Set<String>> references,
                                   Set<String> visiting, Set<String> visited, List<String> ordered) {
        if (visited.contains(tableName) || visiting.contains(tableName)) {
            return;
        }
        visiting.add(tableName);
        for (String target : references.getOrDefault(tableName, Set.of())) {
            visitTable(target, references, visiting, visited, ordered);
        }
        visiting.remove(tableName);
        visited.add(tableName);
        ordered.add(tableName);
    }

    /**
     * 分页读取表记录为值映射
     *
     * @param client    客户端
     * @param tableName 表名称
     * @param columns   字段列表
     * @param offset    起始位置
     * @param limit     返回数量
     * @return 记录值映射列表
     */
    public static List<Map<String, Object>> selectRecordValues(ShellDuckdbClient client, String tableName,
                                                               List<? extends DuckdbColumn> columns,
                                                               long offset, int limit) {
        return selectRecordValues(client, null, tableName, columns, offset, limit);
    }

    /**
     * 查询Record值列表。
     *
     * @param client 客户端。
     * @param schema 模式。
     * @param tableName 表名称。
     * @param columns 列列表。
     * @param offset 偏移量。
     * @param limit 限制数量。
     * @return 处理结果。
     */
    public static List<Map<String, Object>> selectRecordValues(ShellDuckdbClient client, String schema, String tableName,
                                                               List<? extends DuckdbColumn> columns,
                                                               long offset, int limit) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Duckdb select columns are empty: " + tableName);
        }
        String sql = "SELECT * FROM " + DuckdbDdlUtil.qualified(schema, tableName);
        if (limit > 0) {
            sql += " LIMIT " + limit + " OFFSET " + Math.max(offset, 0L);
        }
        List<Map<String, Object>> values = new ArrayList<>();
        try {
            java.sql.Connection connection = client.connection(null, schema);
            try (java.sql.Statement statement = connection.createStatement();
                 java.sql.ResultSet resultSet = statement.executeQuery(sql)) {
                while (resultSet.next()) {
                    Map<String, Object> record = new LinkedHashMap<>();
                    for (DuckdbColumn column : columns) {
                        Object value;
                        try {
                            value = resultSet.getObject(column.getName());
                        } catch (Exception ex) {
                            Integer position = column.getPosition();
                            if (position == null || position < 1) {
                                throw ex;
                            }
                            value = resultSet.getObject(position);
                        }
                        record.put(column.getName(), ShellDuckdbDataUtil.lobStandardization(value));
                    }
                    values.add(record);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return values;
    }
}
