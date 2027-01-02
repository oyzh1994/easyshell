package cn.oyzh.easyshell.data.influxdb.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.Date;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * InfluxDB 数据格式化器。
 * <p>
 * SQL 使用 InfluxDB 标识符与字面量，文本值按通用规则输出。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbDataFormatter extends ShellDBDataFormatter {

    /**
     * 导出配置，用于构建 INSERT 时的时间格式化
     */
    private DBDataExportConfig config;

    /**
     * 设置导出配置
     *
     * @param config 导出配置
     * @return 当前格式化器
     */
    public ShellInfluxdbDataFormatter config(DBDataExportConfig config) {
        this.config = config;
        return this;
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.INFLUXDB;
    }

    @Override
    public Object parameterized(DBColumn column, Object value, DBDataExportConfig config) {
        value = ShellInfluxdbDataUtil.valueStandardization(value);
        if (value == null) {
            return null;
        }
        if (value instanceof byte[] bytes) {
            return HexFormat.of().formatHex(bytes);
        }
        return this.normalizeTemporal(value, config);
    }

    @Override
    public Object parameterizedSql(DBColumn column, Object value, DBDataExportConfig config) {
        value = ShellInfluxdbDataUtil.valueStandardization(value);
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (value != null && !(value instanceof Number) && !(value instanceof Boolean)) {
            Object normalized = this.normalizeTemporal(value, config);
            if (normalized != value) {
                value = normalized;
            }
        }
        return ShellInfluxdbDataUtil.literal(value, column);
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        List<? extends DBColumn> insertColumns = columns.stream()
                .filter(column -> !column.isGenerated())
                .toList();
        if (insertColumns.isEmpty()) {
            return null;
        }
        String tableName = columns.tableName();
        if (tableName == null || tableName.isBlank()) {
            return null;
        }
        Map<String, Object> values = new LinkedHashMap<>(object);
        Object timeValue = values.remove("time");
        Long timestamp = timeValue == null ? null : ShellInfluxdbHelper.timestampNanos(timeValue);
        return ShellInfluxdbHelper.lineProtocol(tableName, insertColumns, values, timestamp);
    }

    /**
     * 时间值按日期格式转换
     *
     * @param value  值
     * @param config 导出配置
     * @return 转换后的值
     */
    private Object normalizeTemporal(Object value, DBDataExportConfig config) {
        String format = config == null ? null : config.getDateFormat();
        if (format == null) {
            return value;
        }
        if (value instanceof Date date) {
            return DateUtil.format(date, format);
        }
        if (value instanceof LocalDateTime date) {
            return DateUtil.format(date, format);
        }
        if (value instanceof OffsetDateTime date) {
            return DateTimeFormatter.ofPattern(format + "XXX", Locale.ROOT).format(date);
        }
        if (value instanceof Temporal temporal) {
            return DateTimeFormatter.ofPattern(format, Locale.ROOT).format(temporal);
        }
        return value;
    }
}