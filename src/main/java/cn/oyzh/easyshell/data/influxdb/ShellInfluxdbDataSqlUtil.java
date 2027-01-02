package cn.oyzh.easyshell.data.influxdb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordPrimaryKey;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbDataUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBRecordSelectParam;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * InfluxDB 数据导入 / 转储 / 传输工具。
 * <p>
 * InfluxDB 不支持标准 SQL 的 INSERT/UPDATE，也不支持视图、外键和二级索引，
 * 数据迁移统一通过行协议（line protocol）完成，这里负责把字段与记录转换为行协议文本。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellInfluxdbDataSqlUtil {

    /**
     * 构造ShellInfluxdbDataSqlUtil实例
     */
    private ShellInfluxdbDataSqlUtil() {
    }

    /**
     * 转换为行协议列表
     *
     * @param tableName 表（measurement）名称
     * @param columns   字段列表
     * @param records   记录列表
     * @return 行协议列表
     */
    public static List<String> toInsertSql(String tableName, List<? extends DBColumn> columns,
                                           List<Map<String, Object>> records) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("InfluxDB insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("InfluxDB insert records are null");
        }
        List<String> list = new ArrayList<>();
        for (Map<String, Object> record : records) {
            list.add(lineProtocol(tableName, columns, record));
        }
        return list;
    }

    /**
     * 转换单条记录为行协议
     *
     * @param tableName 表（measurement）名称
     * @param columns   字段列表
     * @param record    记录
     * @return 行协议
     */
    public static String toInsertSql(String tableName, List<? extends DBColumn> columns,
                                     Map<String, Object> record) {
        return lineProtocol(tableName, columns, record == null ? Map.of() : record);
    }

    /**
     * 转换单条记录为行协议
     *
     * @param tableName 表（measurement）名称
     * @param columns   字段列表
     * @param record    记录
     * @return 行协议
     */
    private static String lineProtocol(String tableName, List<? extends DBColumn> columns,
                                       Map<String, Object> record) {
        Map<String, Object> values = new LinkedHashMap<>();
        Object timestamp = null;
        for (DBColumn column : columns) {
            if (column == null || column.isGenerated()) {
                continue;
            }
            String name = column.getName();
            if (!record.containsKey(name)) {
                continue;
            }
            Object value = record.get(name);
            if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(name)) {
                timestamp = value;
            } else {
                values.put(name, ShellInfluxdbHelper.convertValue(column.getType(), value));
            }
        }
        return ShellInfluxdbHelper.lineProtocol(tableName, columns, values,
                ShellInfluxdbHelper.timestampNanos(timestamp));
    }

    /**
     * 按字段类型生成 InfluxQL 字面量
     *
     * @param value  值
     * @param column 字段
     * @return 字面量文本
     */
    public static String literal(Object value, DBColumn column) {
        return ShellInfluxdbDataUtil.literal(value, column);
    }

    /**
     * 生成无字段类型的 InfluxQL 字面量
     *
     * @param value 值
     * @return 字面量文本
     */
    public static String literal(Object value) {
        value = ShellInfluxdbDataUtil.valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        return ShellInfluxdbHelper.quoteString(String.valueOf(value));
    }

    /**
     * 分页查询 measurement 记录值
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName measurement 名称
     * @param columns   字段列表
     * @param offset    起始偏移
     * @param limit     每页条数
     * @return 记录值列表
     */
    public static List<Map<String, Object>> selectRecordValues(ShellInfluxdbClient client, String dbName,
                                                                String tableName, List<InfluxdbColumn> columns,
                                                                long offset, int limit) {
        DBRecordSelectParam<InfluxdbColumn, InfluxdbRecordPrimaryKey> param =
                new DBRecordSelectParam<>(dbName, null, tableName);
        param.setColumns(new ArrayList<>(columns));
        param.setStart(offset);
        param.setLimit((long) limit);
        param.setReadonly(true);
        List<InfluxdbRecord> records = client.selectRecords(param);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (InfluxdbRecord record : records) {
            rows.add(record.getValues());
        }
        return rows;
    }
}
