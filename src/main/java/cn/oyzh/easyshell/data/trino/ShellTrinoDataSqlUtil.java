package cn.oyzh.easyshell.data.trino;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.generator.table.TrinoTableCreateSqlGenerator;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.easyshell.trino.object.TrinoRecordPrimaryKey;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.easyshell.util.trino.ShellTrinoDataUtil;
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
 * Trino 数据导入 / 转储 SQL 转换工具。
 * <p>
 * Trino 使用双引号标识符与标准 SQL 字面量，不提供分区子句或动态分区参数；
 * 作用域参数统一为 {@code catalog/schema}，生成 {@code "catalog"."schema"."table"} 限定名。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellTrinoDataSqlUtil {

    private ShellTrinoDataSqlUtil() {
    }

    /**
     * 生成作用域 + 对象限定名
     *
     * @param scope 作用域（catalog/schema）
     * @param name  对象名
     * @return 限定名
     */
    private static String qualify(String scope, String name) {
        return ShellTrinoHelper.qualify(ShellTrinoHelper.catalogOf(scope), ShellTrinoHelper.schemaOf(scope), name);
    }

    /**
     * 转换为插入 SQL 列表
     *
     * @param database  作用域（catalog/schema）
     * @param tableName 表名称
     * @param columns   字段列表
     * @param records   记录列表
     * @return 插入 SQL 列表
     */
    public static List<String> toInsertSql(String database, String tableName, List<? extends DBColumn> columns,
                                           List<Map<String, Object>> records) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Trino insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("Trino insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        String qualified = qualify(database, tableName);
        for (Map<String, Object> record : records) {
            Map<String, Object> normalized = normalize(columns, record);
            List<DBColumn> presentColumns = new ArrayList<>();
            for (DBColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (record != null && record.containsKey(column.getName())) {
                    presentColumns.add(column);
                }
            }
            if (presentColumns.isEmpty()) {
                throw new IllegalArgumentException("Trino insert has no columns: " + tableName);
            }
            sqlList.add(buildPlainInsert(qualified, presentColumns, normalized));
        }
        return sqlList;
    }

    private static String buildPlainInsert(String qualified, List<DBColumn> insertColumns, Map<String, Object> record) {
        StringBuilder sql = new StringBuilder("INSERT INTO ").append(qualified).append(" (");
        for (int index = 0; index < insertColumns.size(); index++) {
            if (index > 0) {
                sql.append(", ");
            }
            sql.append(ShellTrinoHelper.quote(insertColumns.get(index).getName()));
        }
        sql.append(") VALUES (");
        for (int index = 0; index < insertColumns.size(); index++) {
            if (index > 0) {
                sql.append(", ");
            }
            DBColumn column = insertColumns.get(index);
            sql.append(ShellTrinoDataUtil.literal(record.get(column.getName()), column));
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
        return ShellTrinoDataUtil.literal(value, column);
    }

    /**
     * 转换单条记录为插入 SQL
     *
     * @param database  作用域（catalog/schema）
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
        value = ShellTrinoDataUtil.valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Date date) {
            return ShellTrinoDataUtil.literal(date.toInstant());
        }
        if (value instanceof LocalDateTime dateTime) {
            return ShellTrinoDataUtil.literal(dateTime.atZone(ZoneId.systemDefault()).toInstant());
        }
        if (value instanceof OffsetDateTime dateTime) {
            return ShellTrinoDataUtil.literal(dateTime.toInstant());
        }
        if (value instanceof TemporalAccessor temporal) {
            return ShellTrinoDataUtil.literal(Instant.from(temporal));
        }
        return ShellTrinoDataUtil.literal(value);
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
        value = ShellTrinoDataUtil.valueStandardization(value);
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value;
        }
        String base = column == null ? "" : ShellTrinoColumnUtil.normalizeType(column.getType());
        String text = String.valueOf(value).trim();
        if (ShellTrinoColumnUtil.isIntegerType(base)) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (ShellTrinoColumnUtil.isDecimalType(base)) {
            return text;
        }
        if ("DOUBLE".equals(base) || "FLOAT".equals(base)) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (ShellTrinoColumnUtil.isBooleanType(base)) {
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
     * 将 TrinoColumn 列表转换为 DBColumn 列表
     *
     * @param columns 字段列表
     * @return 字段列表
     */
    public static List<DBColumn> asDbColumns(List<? extends TrinoColumn> columns) {
        return columns == null ? List.of() : new ArrayList<>(columns);
    }

    /**
     * 生成表结构 SQL
     *
     * @param client    客户端
     * @param database  作用域（catalog/schema）
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellTrinoClient client, String database, String tableName) {
        String catalog = client.databaseName(database);
        String schema = client.schemaName(database, null);
        List<TrinoColumn> columns = client.selectColumns(new DBColumnSelectParam(catalog, schema, tableName));
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Trino table does not exist or has no columns: " + tableName);
        }
        DBTableSelectParam tableParam = new DBTableSelectParam(catalog, schema);
        tableParam.setTableName(tableName);
        tableParam.setFull(true);
        TrinoTable table = client.selectTable(tableParam);
        return TrinoTableCreateSqlGenerator.createTable(catalog, schema, tableName, columns, table);
    }

    /**
     * 查询表需要单独输出的索引定义
     *
     * @param client    客户端
     * @param database  作用域（catalog/schema）
     * @param tableName 表名称
     * @return 恒为空表
     */
    public static List<String> plainIndexDefinitions(ShellTrinoClient client, String database, String tableName) {
        return List.of();
    }

    /**
     * 对表名排序
     *
     * @param client     客户端
     * @param tableNames 表名列表
     * @return 排序后的表名列表
     */
    public static List<String> sortByForeignKey(ShellTrinoClient client, List<String> tableNames) {
        if (CollectionUtil.isEmpty(tableNames)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(tableNames);
    }

    /**
     * 分页读取表记录为值映射
     *
     * @param client    客户端
     * @param database  作用域（catalog/schema）
     * @param tableName 表名称
     * @param columns   字段列表
     * @param offset    起始位置
     * @param limit     返回数量
     * @return 记录值映射列表
     */
    public static List<Map<String, Object>> selectRecordValues(ShellTrinoClient client, String database, String tableName,
                                                               List<? extends DBColumn> columns,
                                                               long offset, int limit) {
        String catalog = client.databaseName(database);
        String schema = client.schemaName(database, null);
        DBRecordSelectParam<DBColumn, TrinoRecordPrimaryKey> param = new DBRecordSelectParam<>(catalog, schema, tableName);
        param.setColumns(new ArrayList<>(columns));
        param.setStart(offset);
        param.setLimit((long) limit);
        param.setReadonly(true);
        List<Map<String, Object>> values = new ArrayList<>();
        for (TrinoRecord record : client.selectRecords(param)) {
            values.add(record.getValues());
        }
        return values;
    }
}
