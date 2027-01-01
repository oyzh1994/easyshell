package cn.oyzh.easyshell.data.phoenix;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.easyshell.phoenix.generator.table.PhoenixTableCreateSqlGenerator;
import cn.oyzh.easyshell.phoenix.object.PhoenixCheck;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Struct;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Phoenix 数据导入 / 转储 SQL 转换工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellPhoenixDataSqlUtil {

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

    private ShellPhoenixDataSqlUtil() {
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
        return toInsertSql(null, tableName, columns, records);
    }

    /**
     * 转换为带 schema 限定的插入 SQL 列表
     *
     * @param schema    模式
     * @param tableName 表名称
     * @param columns   字段列表
     * @param records   记录列表
     * @return 插入 SQL 列表
     */
    public static List<String> toInsertSql(String schema, String tableName, List<? extends DBColumn> columns,
                                           List<Map<String, Object>> records) {
        return toInsertSqlInternal(tableReference(schema, tableName), columns, records);
    }

    /**
     * 生成插入 SQL 列表
     *
     * @param tableReference 表引用（已按需限定 schema）
     * @param columns        字段列表
     * @param records        记录列表
     * @return 插入 SQL 列表
     */
    private static List<String> toInsertSqlInternal(String tableReference, List<? extends DBColumn> columns,
                                                    List<Map<String, Object>> records) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Phoenix insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("Phoenix insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        for (Map<String, Object> record : records) {
            List<DBColumn> insertColumns = insertColumns(columns, record);
            if (insertColumns.isEmpty()) {
                continue;
            }
            Map<String, Object> normalized = normalize(columns, record);
            StringBuilder sql = new StringBuilder("UPSERT INTO ")
                    .append(tableReference).append(" (");
            for (int index = 0; index < insertColumns.size(); index++) {
                if (index > 0) {
                    sql.append(", ");
                }
                sql.append(DBUtil.wrap(insertColumns.get(index).getName(), DBDialect.PHOENIX));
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
     * 生成表引用 SQL
     *
     * @param schema    模式
     * @param tableName 表名称
     * @return 表引用
     */
    private static String tableReference(String schema, String tableName) {
        if (StringUtil.isBlank(schema)) {
            return DBUtil.wrap(tableName, DBDialect.PHOENIX);
        }
        return PhoenixDdlUtil.qualified(schema, tableName);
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
     * 转换单条记录为带 schema 限定的插入 SQL
     *
     * @param schema    模式
     * @param tableName 表名称
     * @param columns   字段列表
     * @param record    记录
     * @return 插入 SQL
     */
    public static String toInsertSql(String schema, String tableName, List<? extends DBColumn> columns,
                                     Map<String, Object> record) {
        return toInsertSql(schema, tableName, columns, List.of(record)).getFirst();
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
        value = ShellPhoenixDataUtil.valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (isCompoundValue(value)) {
            return compoundLiteral(value);
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof Date date) {
            return "DATE '" + DATE_FORMATTER.format(date.toLocalDate()) + "'";
        }
        if (value instanceof Time time) {
            return "TIME '" + TIME_FORMATTER.format(time.toLocalTime()) + "'";
        }
        if (value instanceof Timestamp timestamp) {
            return "TIMESTAMP '" + formatDateTime(timestamp.toLocalDateTime()) + "'";
        }
        if (value instanceof LocalDate date) {
            return "DATE '" + DATE_FORMATTER.format(date) + "'";
        }
        if (value instanceof LocalTime time) {
            return "TIME '" + TIME_FORMATTER.format(time) + "'";
        }
        if (value instanceof LocalDateTime date) {
            return "TIMESTAMP '" + formatDateTime(date) + "'";
        }
        if (value instanceof OffsetDateTime date) {
            return "TIMESTAMP '" + formatOffsetDateTime(date) + "'";
        }
        if (value instanceof Temporal temporal) {
            return ShellPhoenixDataUtil.literal(formatTemporal(temporal));
        }
        return ShellPhoenixDataUtil.literal(value);
    }

    /**
     * 是否为列表、结构、映射或数组等复合值。
     *
     * @param value 值
     * @return true 表示需要按复合类型字面量输出
     */
    private static boolean isCompoundValue(Object value) {
        if (value instanceof Map<?, ?> || value instanceof Collection<?>
                || value instanceof Struct || value instanceof Array) {
            return true;
        }
        return value != null && value.getClass().isArray() && !(value instanceof byte[]);
    }

    /**
     * 生成复合类型字面量。
     *
     * @param value 复合值
     * @return SQL 字面量
     */
    private static String compoundLiteral(Object value) {
        if (value instanceof Map<?, ?> map) {
            return mapLiteral(map);
        }
        if (value instanceof Collection<?> collection) {
            return listLiteral(collection);
        }
        if (value instanceof Array array) {
            try {
                return compoundLiteral(array.getArray());
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        if (value instanceof Struct struct) {
            return structLiteral(struct);
        }
        if (value instanceof Object[] objects) {
            List<String> items = new ArrayList<>(objects.length);
            for (Object item : objects) {
                items.add(literal(item));
            }
            return "ARRAY[" + String.join(", ", items) + "]";
        }
        return ShellPhoenixDataUtil.literal(String.valueOf(value));
    }

    /**
     * 生成 Phoenix 对象字面量（{@code {"key" = value}}）。
     *
     * @param map 键值数据
     * @return SQL 字面量
     */
    private static String mapLiteral(Map<?, ?> map) {
        List<String> entries = new ArrayList<>(map.size());
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = PhoenixDdlUtil.quote(String.valueOf(entry.getKey()));
            entries.add(key + " = " + literal(entry.getValue()));
        }
        return "{" + String.join(", ", entries) + "}";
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
        return "ARRAY[" + String.join(", ", items) + "]";
    }

    /**
     * 生成 JDBC STRUCT 的位置参数行字面量。
     *
     * @param struct JDBC 结构
     * @return SQL 字面量
     */
    private static String structLiteral(Struct struct) {
        try {
            Object[] attributes = struct.getAttributes();
            List<String> items = new ArrayList<>(attributes.length);
            for (Object attribute : attributes) {
                items.add(literal(attribute));
            }
            return "ROW(" + String.join(", ", items) + ")";
        } catch (SQLException ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 格式化日期时间，输出 Phoenix 可识别的空格分隔形式。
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
        value = ShellPhoenixDataUtil.valueStandardization(value);
        if (value == null) {
            return null;
        }
        String type = column == null ? null : column.getType();
        String normalized = ShellPhoenixColumnUtil.normalizeType(type);
        if (normalized.endsWith(" ARRAY") && value instanceof String text) {
            String raw = text.trim();
            if (raw.regionMatches(true, 0, "ARRAY", 0, 5)) {
                raw = raw.substring(5).trim();
            }
            if (raw.startsWith("[") && raw.endsWith("]")) {
                Object parsed = ShellPhoenixDataUtil.parseLiteral(raw);
                if (parsed instanceof List<?> list) {
                    return list;
                }
            }
        }
        return ShellPhoenixDataUtil.coerceScalar(value, type);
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
     * 将 PhoenixColumn 列表转换为 DBColumn 列表（避免泛型通配冲突）
     *
     * @param columns 字段列表
     * @return 字段列表
     */
    public static List<DBColumn> asDbColumns(List<? extends PhoenixColumn> columns) {
        return columns == null ? List.of() : new ArrayList<>(columns);
    }

    /**
     * 生成表结构 SQL（含主键、外键与唯一约束，不含普通索引）
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellPhoenixClient client, String tableName) {
        return tableCreateSql(client, null, tableName);
    }

    /**
     * 生成表结构 SQL（含主键、检查约束、索引与 Phoenix 特有尾部选项）
     * <p>
     * 表名按源 schema 限定；跨 schema 传输由调用方替换 schema。
     *
     * @param client    客户端
     * @param schema    源 schema
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellPhoenixClient client, String schema, String tableName) {
        List<PhoenixColumn> columns = client.selectColumns(new DBColumnSelectParam(null, schema, tableName));
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Phoenix table does not exist or has no columns: " + tableName);
        }
        List<PhoenixCheck> checks = client.selectChecks(new DBCheckSelectParam(null, schema, tableName));
        List<DBIndex> indexes = new ArrayList<>(client.selectIndexes(client.indexesParam(null, schema, tableName)));
        // Phoenix 的索引与检查约束内联在建表语句中，一次输出完整 CREATE TABLE
        return PhoenixTableCreateSqlGenerator.createTable(schema, tableName, columns, checks, indexes) + ";";
    }

    /**
     * 自增序列同步语句。
     * <p>
     * Phoenix 不支持序列与自增列，恒返回空列表。
     *
     * @param tableName 表名称
     * @param columns   字段列表
     * @return 空列表
     */
    public static List<String> autoIncrementSequenceSyncSqls(String tableName, List<? extends PhoenixColumn> columns) {
        return new ArrayList<>();
    }

    /**
     * 查询表的普通索引定义。
     * <p>
     * Phoenix 索引只能随建表语句内联创建，{@link #tableCreateSql} 已包含全部索引，因此不再单独输出。
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 空列表
     */
    public static List<String> plainIndexDefinitions(ShellPhoenixClient client, String tableName) {
        return new ArrayList<>();
    }

    /**
     * 查询表的普通索引定义。
     *
     * @param client 客户端
     * @param schema 模式
     * @param tableName 表名称
     * @return 空列表
     */
    public static List<String> plainIndexDefinitions(ShellPhoenixClient client, String schema, String tableName) {
        return new ArrayList<>();
    }

    /**
     * 按外键依赖对表排序。
     * <p>
     * Phoenix 不支持外键约束，无需排序，按原顺序返回。
     *
     * @param client     客户端
     * @param tableNames 表名列表
     * @return 原表名列表
     */
    public static List<String> sortByForeignKey(ShellPhoenixClient client, List<String> tableNames) {
        return sortByForeignKey(client, null, tableNames);
    }

    /**
     * 按外键依赖对表排序（Phoenix 无外键，返回原顺序）。
     *
     * @param client 客户端
     * @param schema 模式
     * @param tableNames 表名列表
     * @return 原表名列表
     */
    public static List<String> sortByForeignKey(ShellPhoenixClient client, String schema, List<String> tableNames) {
        return tableNames == null ? new ArrayList<>() : new ArrayList<>(tableNames);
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
    public static List<Map<String, Object>> selectRecordValues(ShellPhoenixClient client, String tableName,
                                                               List<? extends PhoenixColumn> columns,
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
    public static List<Map<String, Object>> selectRecordValues(ShellPhoenixClient client, String schema, String tableName,
                                                               List<? extends PhoenixColumn> columns,
                                                               long offset, int limit) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Phoenix select columns are empty: " + tableName);
        }
        String sql = "SELECT * FROM " + PhoenixDdlUtil.qualified(schema, tableName);
        if (limit > 0) {
            sql += " LIMIT " + limit + " OFFSET " + Math.max(offset, 0L);
        }
        List<Map<String, Object>> values = new ArrayList<>();
        try {
            Connection connection = client.connection(null, schema);
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                while (resultSet.next()) {
                    Map<String, Object> record = new LinkedHashMap<>();
                    for (PhoenixColumn column : columns) {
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
                        record.put(column.getName(), ShellPhoenixDataUtil.lobStandardization(value));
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
