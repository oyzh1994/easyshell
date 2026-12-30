package cn.oyzh.easyshell.data.iris.file;

import java.sql.Time;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.iris.ShellIrisDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Iris数据文件格式化器
 * <p>
 * 由 ShellIrisTypeFileWriter/ShellIrisSqlTypeFileWriter 的方言逻辑合并而来。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.IRIS;
    }

    @Override
    public Object parameterized(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        IrisColumn column = (IrisColumn) dbColumn;
        if (value == null) {
            return null;
        }
        value = ShellIrisDataUtil.valueStandardization(value);
        if (column.isDateType() || column.supportTimestamp() || column.isTimeType()) {
            String date = this.formatTemporal(value, config);
            if (date != null) {
                return date;
            }
        }
        if (column.supportJson()) {
            return value.toString();
        }
        if (column.supportBinary() && value instanceof byte[]) {
            return new String((byte[]) value, StandardCharsets.ISO_8859_1);
        }
        if (column.supportBoolean()) {
            if (value instanceof Boolean b) {
                return b ? "1" : "0";
            }
            return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y") ? "1" : "0";
        }
        if (column.supportBit()) {
            if (value instanceof Boolean b) {
                return b ? "1" : "0";
            }
            return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y") ? "1" : "0";
        }
        if (column.supportString()) {
            return value.toString();
        }
        if (column.supportInteger() || column.supportDigits()) {
            return value;
        }
        return value.toString();
    }

    @Override
    public Object parameterizedSql(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        IrisColumn column = (IrisColumn) dbColumn;
        if (value == null) {
            return "NULL";
        }
        value = ShellIrisDataUtil.valueStandardization(value);
        if (column.isDateType() || column.supportTimestamp() || column.isTimeType()) {
            String date = this.formatTemporal(value, config);
            if (date != null) {
                return "'" + date + "'";
            }
        }
        if (column.supportBinary()) {
            byte[] bytes = value instanceof byte[] b ? b : value.toString().getBytes(StandardCharsets.ISO_8859_1);
            return ShellIrisHelper.binaryLiteral(bytes);
        }
        if (column.supportBoolean()) {
            if (value instanceof Boolean b) {
                return b ? "1" : "0";
            }
            return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y") ? "1" : "0";
        }
        if (column.supportBit()) {
            if (value instanceof Boolean b) {
                return b ? "1" : "0";
            }
            return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y") ? "1" : "0";
        }
        if (column.supportInteger() || column.supportDigits() || value instanceof Number) {
            return value.toString();
        }
        return ShellIrisHelper.sqlLiteral(value);
    }

    @Override
    public String tableReference(DBColumns<? extends DBColumn> columns) {
        return StringUtil.isBlank(columns.schema())
                ? DBUtil.wrap(columns.tableName(), DBDialect.IRIS)
                : DBUtil.wrap(columns.schema(), columns.tableName(), DBDialect.IRIS);
    }

    @Override
    public List<String> tailLines(DBColumns<? extends DBColumn> columns, String table) {
        List<String> lines = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(columns)) {
            lines.addAll(ShellIrisDataImportHelper.buildSequenceResetSql((DBColumns<IrisColumn>) columns, columns.schema()));
        }
        return lines;
    }

    /**
     * 格式化日期时间
     *
     * @param value  值
     * @param config 导出配置
     * @return 格式化后的日期时间
     */
    private String formatTemporal(Object value, DBDataExportConfig config) {
        String pattern = config.getDateFormat();
        if (StringUtil.isBlank(pattern)) {
            pattern = "yyyy-MM-dd HH:mm:ss";
        }
        if (value instanceof LocalDateTime date) {
            return DateUtil.format(date, pattern);
        }
        if (value instanceof LocalDate date) {
            return date.toString();
        }
        if (value instanceof LocalTime time) {
            return time.toString();
        }
        if (value instanceof Time time) {
            return DateUtil.format(time, "HH:mm:ss");
        }
        if (value instanceof Date date) {
            return DateUtil.format(date, pattern);
        }
        return null;
    }
}
