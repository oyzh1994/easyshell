package cn.oyzh.easyshell.data.questdb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.questdb.generator.table.QuestdbTableCreateSqlGenerator;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * QuestDB 数据导入 / 转储 SQL 转换工具。
 * <p>
 * QuestDB 不支持外键、默认值和二级索引定义，数据迁移按“建表（含 SYMBOL INDEX）+ INSERT”完成，
 * 时间戳统一输出为 UTC ISO-8601 文本，布尔值输出 TRUE/FALSE。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellQuestdbDataSqlUtil {

    /**
     * 时间戳格式
     */
    private static final DateTimeFormatter TIMESTAMP_FORMAT = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd'T'HH:mm:ss")
            .optionalStart()
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
            .optionalEnd()
            .appendLiteral('Z')
            .toFormatter(Locale.ROOT)
            .withZone(ZoneOffset.UTC);

    private ShellQuestdbDataSqlUtil() {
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
            throw new IllegalArgumentException("QuestDB insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("QuestDB insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        for (Map<String, Object> record : records) {
            List<DBColumn> insertColumns = insertColumns(columns, record);
            if (insertColumns.isEmpty()) {
                sqlList.add("INSERT INTO " + DBUtil.wrap(tableName, DBDialect.QUESTDB) + " DEFAULT VALUES;");
                continue;
            }
            Map<String, Object> normalized = normalize(columns, record);
            StringBuilder sql = new StringBuilder("INSERT INTO ")
                    .append(DBUtil.wrap(tableName, DBDialect.QUESTDB)).append(" (");
            for (int index = 0; index < insertColumns.size(); index++) {
                if (index > 0) {
                    sql.append(", ");
                }
                sql.append(DBUtil.wrap(insertColumns.get(index).getName(), DBDialect.QUESTDB));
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
     * 按字段类型生成 SQL 字面量（DECIMAL 列按 CAST 处理）
     *
     * @param value  值
     * @param column 列
     * @return SQL 字面量
     */
    public static String literal(Object value, DBColumn column) {
        return ShellQuestdbDataUtil.literal(value, column);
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
        value = ShellQuestdbDataUtil.valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Date date) {
            return ShellQuestdbDataUtil.literal(Instant.ofEpochMilli(date.getTime()));
        }
        if (value instanceof LocalDateTime dateTime) {
            return ShellQuestdbDataUtil.literal(dateTime.toInstant(ZoneOffset.UTC));
        }
        if (value instanceof OffsetDateTime dateTime) {
            return ShellQuestdbDataUtil.literal(dateTime.toInstant());
        }
        if (value instanceof TemporalAccessor temporal) {
            return ShellQuestdbDataUtil.literal(TIMESTAMP_FORMAT.format(temporal));
        }
        return ShellQuestdbDataUtil.literal(value);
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
        value = ShellQuestdbDataUtil.valueStandardization(value);
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value;
        }
        String type = column == null || column.getType() == null
                ? "" : column.getType().trim().toUpperCase(Locale.ROOT);
        String text = String.valueOf(value).trim();
        if (type.equals("BYTE") || type.equals("TINYINT") || type.equals("SHORT")
                || type.equals("SMALLINT") || type.equals("INT") || type.equals("INTEGER")
                || type.equals("LONG") || type.equals("BIGINT")) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (type.contains("DECIMAL") || type.contains("NUMERIC")) {
            return text;
        }
        if (type.equals("DOUBLE") || type.equals("FLOAT") || type.equals("REAL")) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (type.equals("BOOLEAN") || type.equals("BOOL")) {
            if ("1".equalsIgnoreCase(text) || "true".equalsIgnoreCase(text)) {
                return Boolean.TRUE;
            }
            if ("0".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text)) {
                return Boolean.FALSE;
            }
            return value;
        }
        return value;
    }

    /**
     * 将 QuestdbColumn 列表转换为 DBColumn 列表
     *
     * @param columns 字段列表
     * @return 字段列表
     */
    public static List<DBColumn> asDbColumns(List<? extends QuestdbColumn> columns) {
        return columns == null ? List.of() : new ArrayList<>(columns);
    }

    /**
     * 生成表结构 SQL
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellQuestdbClient client, String tableName) {
        List<QuestdbColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, tableName));
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("QuestDB table does not exist or has no columns: " + tableName);
        }
        DBTableSelectParam tableParam = new DBTableSelectParam(null, null);
        tableParam.setTableName(tableName);
        QuestdbTable table = client.selectTable(tableParam);
        return QuestdbTableCreateSqlGenerator.createTable(tableName, columns, table);
    }

    /**
     * 查询表需要单独输出的索引定义
     * <p>
     * QuestDB 仅支持 SYMBOL 列索引且索引内联在建表列定义中，因此不单独输出。
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 恒为空表
     */
    public static List<String> plainIndexDefinitions(ShellQuestdbClient client, String tableName) {
        return List.of();
    }

    /**
     * 对表名排序
     * <p>
     * QuestDB 不支持外键，数据迁移按表名原顺序输出。
     *
     * @param client     客户端
     * @param tableNames 表名列表
     * @return 排序后的表名列表
     */
    public static List<String> sortByForeignKey(ShellQuestdbClient client, List<String> tableNames) {
        if (CollectionUtil.isEmpty(tableNames)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(tableNames);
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
    public static List<Map<String, Object>> selectRecordValues(ShellQuestdbClient client, String tableName,
                                                               List<? extends QuestdbColumn> columns,
                                                               long offset, int limit) {
        DBRecordSelectParam<QuestdbColumn, QuestdbRecordPrimaryKey> param =
                new DBRecordSelectParam<>(null, null, tableName);
        param.setColumns(new ArrayList<>(columns));
        param.setStart(offset);
        param.setLimit((long) limit);
        param.setReadonly(true);
        List<Map<String, Object>> values = new ArrayList<>();
        for (QuestdbRecord record : client.selectRecords(param)) {
            values.add(record.getValues());
        }
        return values;
    }
}
