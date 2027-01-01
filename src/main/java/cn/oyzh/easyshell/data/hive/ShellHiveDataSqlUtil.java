package cn.oyzh.easyshell.data.hive;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.hive.generator.table.HiveTableCreateSqlGenerator;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.easyshell.hive.object.HiveRecordPrimaryKey;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.easyshell.util.hive.ShellHiveDataUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hive 数据导入 / 转储 SQL 转换工具。
 * <p>
 * Hive 建表与插入使用反引号标识符与 Hive 字面量；带分区列的表按静态/动态分区
 * （{@code PARTITION (...)}）生成 INSERT，分区值含空值时切换为动态分区。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellHiveDataSqlUtil {

    private ShellHiveDataSqlUtil() {
    }

    /**
     * 转换为插入 SQL 列表
     *
     * @param database  数据库名称
     * @param tableName 表名称
     * @param columns   字段列表
     * @param records   记录列表
     * @return 插入 SQL 列表
     */
    public static List<String> toInsertSql(String database, String tableName, List<? extends DBColumn> columns,
                                           List<Map<String, Object>> records) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Hive insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("Hive insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        boolean dynamicPartition = false;
        String qualified = ShellHiveHelper.qualify(database, tableName);
        for (Map<String, Object> record : records) {
            Map<String, Object> normalized = normalize(columns, record);
            List<DBColumn> partitionColumns = new ArrayList<>();
            List<DBColumn> normalColumns = new ArrayList<>();
            for (DBColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (column instanceof HiveColumn hiveColumn && hiveColumn.isPartition()) {
                    partitionColumns.add(column);
                } else {
                    normalColumns.add(column);
                }
            }
            if (partitionColumns.isEmpty()) {
                List<DBColumn> presentColumns = normalColumns.stream()
                        .filter(column -> record != null && record.containsKey(column.getName()))
                        .toList();
                List<DBColumn> insertColumns = presentColumns.stream()
                        .filter(column -> !ShellHiveDataUtil.isNullComplexValue(normalized.get(column.getName()), column))
                        .toList();
                if (insertColumns.isEmpty()) {
                    List<DBColumn> nullComplexColumns = presentColumns.stream()
                            .filter(column -> ShellHiveDataUtil.isNullComplexValue(normalized.get(column.getName()), column))
                            .toList();
                    if (!nullComplexColumns.isEmpty()) {
                        sqlList.add(ShellHiveDataUtil.nullComplexSelectInsert(qualified,
                                nullComplexColumns.getFirst(), null) + ";");
                        continue;
                    }
                    throw new IllegalArgumentException("Hive insert has no columns: " + tableName);
                }
                sqlList.add(buildPlainInsert(qualified, insertColumns, normalized));
                continue;
            }
            boolean staticPartition = true;
            for (DBColumn column : partitionColumns) {
                if (record == null || !record.containsKey(column.getName()) || normalized.get(column.getName()) == null) {
                    staticPartition = false;
                    break;
                }
            }
            if (staticPartition) {
                List<DBColumn> presentColumns = normalColumns.stream()
                        .filter(column -> record.containsKey(column.getName()))
                        .toList();
                List<DBColumn> insertColumns = presentColumns.stream()
                        .filter(column -> !ShellHiveDataUtil.isNullComplexValue(normalized.get(column.getName()), column))
                        .toList();
                StringBuilder partition = new StringBuilder("PARTITION (");
                for (int i = 0; i < partitionColumns.size(); i++) {
                    if (i > 0) {
                        partition.append(", ");
                    }
                    DBColumn column = partitionColumns.get(i);
                    partition.append(ShellHiveHelper.quote(column.getName())).append('=')
                            .append(ShellHiveDataUtil.literal(normalized.get(column.getName()), column));
                }
                partition.append(')');
                if (insertColumns.isEmpty()) {
                    List<DBColumn> nullComplexColumns = presentColumns.stream()
                            .filter(column -> ShellHiveDataUtil.isNullComplexValue(normalized.get(column.getName()), column))
                            .toList();
                    if (!nullComplexColumns.isEmpty()) {
                        sqlList.add(ShellHiveDataUtil.nullComplexSelectInsert(qualified,
                                nullComplexColumns.getFirst(), partition.toString()) + ";");
                        continue;
                    }
                    throw new IllegalArgumentException("Hive insert has no non-partition columns: " + tableName);
                }
                StringBuilder sql = new StringBuilder("INSERT INTO ").append(qualified).append(' ')
                        .append(partition).append(" (");
                for (int i = 0; i < insertColumns.size(); i++) {
                    if (i > 0) {
                        sql.append(", ");
                    }
                    sql.append(ShellHiveHelper.quote(insertColumns.get(i).getName()));
                }
                sql.append(") VALUES (");
                for (int i = 0; i < insertColumns.size(); i++) {
                    if (i > 0) {
                        sql.append(", ");
                    }
                    DBColumn column = insertColumns.get(i);
                    sql.append(ShellHiveDataUtil.literal(normalized.get(column.getName()), column));
                }
                sqlList.add(sql.append(");").toString());
            } else {
                dynamicPartition = true;
                StringBuilder sql = new StringBuilder("INSERT INTO ").append(qualified).append(" PARTITION (");
                for (int i = 0; i < partitionColumns.size(); i++) {
                    if (i > 0) {
                        sql.append(", ");
                    }
                    sql.append(ShellHiveHelper.quote(partitionColumns.get(i).getName()));
                }
                sql.append(") (");
                List<DBColumn> allColumns = new ArrayList<>();
                for (DBColumn column : normalColumns) {
                    if (!ShellHiveDataUtil.isNullComplexValue(normalized.get(column.getName()), column)) {
                        allColumns.add(column);
                    }
                }
                allColumns.addAll(partitionColumns);
                for (int i = 0; i < allColumns.size(); i++) {
                    if (i > 0) {
                        sql.append(", ");
                    }
                    sql.append(ShellHiveHelper.quote(allColumns.get(i).getName()));
                }
                sql.append(") VALUES (");
                for (int i = 0; i < allColumns.size(); i++) {
                    if (i > 0) {
                        sql.append(", ");
                    }
                    DBColumn column = allColumns.get(i);
                    sql.append(ShellHiveDataUtil.literal(normalized.get(column.getName()), column));
                }
                sqlList.add(sql.append(");").toString());
            }
        }
        if (dynamicPartition) {
            sqlList.addFirst("SET hive.exec.dynamic.partition.mode=nonstrict;");
        }
        return sqlList;
    }

    private static String buildPlainInsert(String qualified, List<DBColumn> insertColumns, Map<String, Object> record) {
        StringBuilder sql = new StringBuilder("INSERT INTO ").append(qualified).append(" (");
        for (int index = 0; index < insertColumns.size(); index++) {
            if (index > 0) {
                sql.append(", ");
            }
            sql.append(ShellHiveHelper.quote(insertColumns.get(index).getName()));
        }
        sql.append(") VALUES (");
        for (int index = 0; index < insertColumns.size(); index++) {
            if (index > 0) {
                sql.append(", ");
            }
            DBColumn column = insertColumns.get(index);
            sql.append(ShellHiveDataUtil.literal(record.get(column.getName()), column));
        }
        return sql.append(");").toString();
    }

    /**
     * 按字段类型生成 SQL 字面量
     *
     * @param value  值
     * @param column 列
     * @return SQL 字面量
     */
    public static String literal(Object value, DBColumn column) {
        return ShellHiveDataUtil.literal(value, column);
    }

    /**
     * 转换单条记录为插入 SQL
     *
     * @param database  数据库名称
     * @param tableName 表名称
     * @param columns   字段列表
     * @param record    记录
     * @return 插入 SQL
     */
    public static String toInsertSql(String database, String tableName, List<? extends DBColumn> columns,
                                     Map<String, Object> record) {
        List<String> sqlList = toInsertSql(database, tableName, columns, List.of(record));
        return sqlList.getLast();
    }

    /**
     * 生成 SQL 字面量
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String literal(Object value) {
        value = ShellHiveDataUtil.valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Date date) {
            return ShellHiveDataUtil.literal(date.toInstant());
        }
        if (value instanceof LocalDateTime dateTime) {
            return ShellHiveDataUtil.literal(dateTime.atZone(ZoneId.systemDefault()).toInstant());
        }
        if (value instanceof OffsetDateTime dateTime) {
            return ShellHiveDataUtil.literal(dateTime.toInstant());
        }
        if (value instanceof TemporalAccessor temporal) {
            return ShellHiveDataUtil.literal(Instant.from(temporal));
        }
        return ShellHiveDataUtil.literal(value);
    }

    /**
     * 规范化记录中的值
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 规范化后的记录
     */
    private static Map<String, Object> normalize(List<? extends DBColumn> columns, Map<String, Object> record) {
        Map<String, Object> values = new HashMap<>(record == null ? Map.of() : record);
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
        value = ShellHiveDataUtil.valueStandardization(value);
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value;
        }
        String base = column == null ? "" : ShellHiveColumnUtil.normalizeType(column.getType());
        String text = String.valueOf(value).trim();
        if (ShellHiveColumnUtil.isIntegerType(base)) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (ShellHiveColumnUtil.isDecimalType(base)) {
            return text;
        }
        if ("DOUBLE".equals(base) || "FLOAT".equals(base)) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (ShellHiveColumnUtil.isBooleanType(base)) {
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
     * 将 HiveColumn 列表转换为 DBColumn 列表
     *
     * @param columns 字段列表
     * @return 字段列表
     */
    public static List<DBColumn> asDbColumns(List<? extends HiveColumn> columns) {
        return columns == null ? List.of() : new ArrayList<>(columns);
    }

    /**
     * 生成表结构 SQL
     *
     * @param client    客户端
     * @param database  数据库名称
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellHiveClient client, String database, String tableName) {
        String db = StringUtil.isBlank(database) ? client.databaseName(null) : database;
        List<HiveColumn> columns = client.selectColumns(new DBColumnSelectParam(db, null, tableName));
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Hive table does not exist or has no columns: " + tableName);
        }
        DBTableSelectParam tableParam = new DBTableSelectParam(db, null);
        tableParam.setTableName(tableName);
        tableParam.setFull(true);
        HiveTable table = client.selectTable(tableParam);
        return HiveTableCreateSqlGenerator.createTable(db, tableName, columns, table);
    }

    /**
     * 查询表需要单独输出的索引定义
     *
     * @param client    客户端
     * @param database  数据库名称
     * @param tableName 表名称
     * @return 恒为空表
     */
    public static List<String> plainIndexDefinitions(ShellHiveClient client, String database, String tableName) {
        return List.of();
    }

    /**
     * 对表名排序
     *
     * @param client     客户端
     * @param tableNames 表名列表
     * @return 排序后的表名列表
     */
    public static List<String> sortByForeignKey(ShellHiveClient client, List<String> tableNames) {
        if (CollectionUtil.isEmpty(tableNames)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(tableNames);
    }

    /**
     * 分页读取表记录为值映射
     *
     * @param client    客户端
     * @param database  数据库名称
     * @param tableName 表名称
     * @param columns   字段列表
     * @param offset    起始位置
     * @param limit     返回数量
     * @return 记录值映射列表
     */
    public static List<Map<String, Object>> selectRecordValues(ShellHiveClient client, String database, String tableName,
                                                               List<? extends DBColumn> columns,
                                                               long offset, int limit) {
        String db = StringUtil.isBlank(database) ? client.databaseName(null) : database;
        DBRecordSelectParam<DBColumn, HiveRecordPrimaryKey> param = new DBRecordSelectParam<>(db, null, tableName);
        param.setColumns(new ArrayList<>(columns));
        param.setStart(offset);
        param.setLimit((long) limit);
        param.setReadonly(true);
        List<Map<String, Object>> values = new ArrayList<>();
        for (HiveRecord record : client.selectRecords(param)) {
            values.add(record.getValues());
        }
        return values;
    }
}
