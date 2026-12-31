package cn.oyzh.easyshell.data.cratedb.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.easyshell.data.cratedb.ShellCrateDBDataSqlUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * CrateDB 数据格式化器。
 * <p>
 * SQL 使用 CrateDB 标识符与字面量，文本值按通用规则输出。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBDataFormatter extends ShellDBDataFormatter {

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
    public ShellCrateDBDataFormatter config(DBDataExportConfig config) {
        this.config = config;
        return this;
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.CRATEDB;
    }

    @Override
    public Object parameterized(DBColumn column, Object value, DBDataExportConfig config) {
        value = ShellCrateDBDataUtil.valueStandardization(value);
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
        value = ShellCrateDBDataUtil.valueStandardization(value);
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (value != null && !(value instanceof Number) && !(value instanceof Boolean)) {
            Object normalized = this.normalizeTemporal(value, config);
            if (normalized != value) {
                value = normalized;
            }
        }
        return ShellCrateDBDataSqlUtil.literal(value, column);
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        List<? extends DBColumn> insertColumns = columns.stream()
                .filter(column -> !column.isGenerated())
                .toList();
        StringBuilder sql = new StringBuilder("INSERT INTO ")
                .append(DBUtil.wrap(columns.tableName(), DBDialect.CRATEDB));
        if (insertColumns.isEmpty()) {
            return sql.append(" DEFAULT VALUES;").toString();
        }
        sql.append(" (");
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
            sql.append(this.parameterizedSql(column, object.get(column.getName()), this.config));
        }
        return sql.append(");").toString();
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