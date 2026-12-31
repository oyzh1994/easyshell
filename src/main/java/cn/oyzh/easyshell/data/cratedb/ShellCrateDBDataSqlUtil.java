package cn.oyzh.easyshell.data.cratedb;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.easyshell.cratedb.generator.table.CrateDBTableCreateSqlGenerator;
import cn.oyzh.easyshell.cratedb.object.CrateDBCheck;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBDataUtil;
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
 * CrateDB 数据导入 / 转储 SQL 转换工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellCrateDBDataSqlUtil {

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

    private ShellCrateDBDataSqlUtil() {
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
            throw new IllegalArgumentException("CrateDB insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("CrateDB insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        for (Map<String, Object> record : records) {
            List<DBColumn> insertColumns = insertColumns(columns, record);
            if (insertColumns.isEmpty()) {
                sqlList.add("INSERT INTO " + tableReference + " DEFAULT VALUES;");
                continue;
            }
            Map<String, Object> normalized = normalize(columns, record);
            StringBuilder sql = new StringBuilder("INSERT INTO ")
                    .append(tableReference).append(" (");
            for (int index = 0; index < insertColumns.size(); index++) {
                if (index > 0) {
                    sql.append(", ");
                }
                sql.append(DBUtil.wrap(insertColumns.get(index).getName(), DBDialect.CRATEDB));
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
            return DBUtil.wrap(tableName, DBDialect.CRATEDB);
        }
        return CrateDBDdlUtil.qualified(schema, tableName);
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
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (column != null && value != null) {
            String columnType = column.getType();
            if (ShellCrateDBColumnUtil.isGeoPointType(columnType)) {
                Object point = value instanceof CharSequence ? value : String.valueOf(value);
                Object wkt = ShellCrateDBDataUtil.toJdbcGeoPointValue(point, columnType);
                if (wkt instanceof CharSequence) {
                    return ShellCrateDBDataUtil.literal(wkt.toString());
                }
            }
            if (value instanceof CharSequence text
                    && ("OBJECT".equals(ShellCrateDBColumnUtil.normalizeType(columnType))
                    || ShellCrateDBColumnUtil.isGeoShapeType(columnType))) {
                Object parsed = ShellCrateDBDataUtil.parseLiteral(text.toString());
                if (isCompoundValue(parsed)) {
                    return compoundLiteral(parsed);
                }
            }
        }
        if (isCompoundValue(value)) {
            return compoundLiteral(value);
        }
        value = ShellCrateDBDataUtil.valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof Date date) {
            return ShellCrateDBDataUtil.literal(DATE_FORMATTER.format(date.toLocalDate()));
        }
        if (value instanceof Time time) {
            return ShellCrateDBDataUtil.literal(TIME_FORMATTER.format(time.toLocalTime()));
        }
        if (value instanceof Timestamp timestamp) {
            return ShellCrateDBDataUtil.literal(formatDateTime(timestamp.toLocalDateTime()));
        }
        if (value instanceof Date date) {
            return ShellCrateDBDataUtil.literal(DateUtil.format(date, DATE_TIME_PATTERN));
        }
        if (value instanceof LocalDate date) {
            return ShellCrateDBDataUtil.literal(DATE_FORMATTER.format(date));
        }
        if (value instanceof LocalTime time) {
            return ShellCrateDBDataUtil.literal(TIME_FORMATTER.format(time));
        }
        if (value instanceof LocalDateTime date) {
            return ShellCrateDBDataUtil.literal(formatDateTime(date));
        }
        if (value instanceof OffsetDateTime date) {
            return ShellCrateDBDataUtil.literal(formatOffsetDateTime(date));
        }
        if (value instanceof Temporal temporal) {
            return ShellCrateDBDataUtil.literal(formatTemporal(temporal));
        }
        return ShellCrateDBDataUtil.literal(value);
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
            return "[" + String.join(", ", items) + "]";
        }
        return ShellCrateDBDataUtil.literal(String.valueOf(value));
    }

    /**
     * 生成 CrateDB 对象字面量（{@code {"key" = value}}）。
     *
     * @param map 键值数据
     * @return SQL 字面量
     */
    private static String mapLiteral(Map<?, ?> map) {
        List<String> entries = new ArrayList<>(map.size());
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = CrateDBDdlUtil.quote(String.valueOf(entry.getKey()));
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
        return "[" + String.join(", ", items) + "]";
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
     * 格式化日期时间，输出 CrateDB 可识别的空格分隔形式。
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
        value = ShellCrateDBDataUtil.valueStandardization(value);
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
     * 将 CrateDBColumn 列表转换为 DBColumn 列表（避免泛型通配冲突）
     *
     * @param columns 字段列表
     * @return 字段列表
     */
    public static List<DBColumn> asDbColumns(List<? extends CrateDBColumn> columns) {
        return columns == null ? List.of() : new ArrayList<>(columns);
    }

    /**
     * 生成表结构 SQL（含主键、外键与唯一约束，不含普通索引）
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellCrateDBClient client, String tableName) {
        return tableCreateSql(client, null, tableName);
    }

    /**
     * 生成表结构 SQL（含主键、检查约束、索引与 CrateDB 特有尾部选项）
     * <p>
     * 表名按源 schema 限定；跨 schema 传输由调用方替换 schema。
     *
     * @param client    客户端
     * @param schema    源 schema
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellCrateDBClient client, String schema, String tableName) {
        List<CrateDBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, schema, tableName));
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("CrateDB table does not exist or has no columns: " + tableName);
        }
        List<CrateDBCheck> checks = client.selectChecks(new DBCheckSelectParam(null, schema, tableName));
        List<DBIndex> indexes = new ArrayList<>(client.selectIndexes(client.indexesParam(null, schema, tableName)));
        // CrateDB 的索引与检查约束内联在建表语句中，一次输出完整 CREATE TABLE
        return CrateDBTableCreateSqlGenerator.createTable(schema, tableName, columns, checks, indexes) + ";";
    }

    /**
     * 自增序列同步语句。
     * <p>
     * CrateDB 不支持序列与自增列，恒返回空列表。
     *
     * @param tableName 表名称
     * @param columns   字段列表
     * @return 空列表
     */
    public static List<String> autoIncrementSequenceSyncSqls(String tableName, List<? extends CrateDBColumn> columns) {
        return new ArrayList<>();
    }

    /**
     * 查询表的普通索引定义。
     * <p>
     * CrateDB 索引只能随建表语句内联创建，{@link #tableCreateSql} 已包含全部索引，因此不再单独输出。
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 空列表
     */
    public static List<String> plainIndexDefinitions(ShellCrateDBClient client, String tableName) {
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
    public static List<String> plainIndexDefinitions(ShellCrateDBClient client, String schema, String tableName) {
        return new ArrayList<>();
    }

    /**
     * 按外键依赖对表排序。
     * <p>
     * CrateDB 不支持外键约束，无需排序，按原顺序返回。
     *
     * @param client     客户端
     * @param tableNames 表名列表
     * @return 原表名列表
     */
    public static List<String> sortByForeignKey(ShellCrateDBClient client, List<String> tableNames) {
        return sortByForeignKey(client, null, tableNames);
    }

    /**
     * 按外键依赖对表排序（CrateDB 无外键，返回原顺序）。
     *
     * @param client 客户端
     * @param schema 模式
     * @param tableNames 表名列表
     * @return 原表名列表
     */
    public static List<String> sortByForeignKey(ShellCrateDBClient client, String schema, List<String> tableNames) {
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
    public static List<Map<String, Object>> selectRecordValues(ShellCrateDBClient client, String tableName,
                                                               List<? extends CrateDBColumn> columns,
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
    public static List<Map<String, Object>> selectRecordValues(ShellCrateDBClient client, String schema, String tableName,
                                                               List<? extends CrateDBColumn> columns,
                                                               long offset, int limit) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("CrateDB select columns are empty: " + tableName);
        }
        String sql = "SELECT * FROM " + CrateDBDdlUtil.qualified(schema, tableName);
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
                    for (CrateDBColumn column : columns) {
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
                        record.put(column.getName(), ShellCrateDBDataUtil.lobStandardization(value));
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
