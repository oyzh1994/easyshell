package cn.oyzh.easyshell.data.cockroachdb.file;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * CockroachDB数据文件格式化器
 * <p>
 * 由 ShellCockroachDBTypeFileWriter/ShellCockroachDBSqlTypeFileWriter 的方言逻辑合并而来。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.COCKROACHDB;
    }

    @Override
    public Object parameterized(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        CockroachDBColumn column = (CockroachDBColumn) dbColumn;
        if (value == null) {
            return null;
        }
        value = ShellCockroachDBDataUtil.valueStandardization(value);
        //        if (column.supportGeometry()) {
        //            return "ST_GeomFromText('" + value + "')";
        //        }
        if (column.isDateType() || column.supportTimestamp() || column.isTimeType()) {
            String date = this.formatTemporal(value, config);
            if (date != null) {
                return date;
            }
        }
        if (column.supportJson()) {
            return value.toString();
        }
        if (column.supportBinary()) {
            // 二进制文本表示：bytea 为 \x...，binary/varbinary 为 0x...
            return ShellCockroachDBDataUtil.binaryText(column, value);
        }
        if (column.supportBoolean()) {
            // CockroachDB布尔值为true/false
            if (value instanceof Boolean b) {
                return b ? "true" : "false";
            }
            return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y") ? "true" : "false";
        }
        if (column.supportBit()) {
            // CockroachDB位串使用B'...'格式，文件输出只保留位串内容
            return this.bitString(value);
        }
        //        if (column.supportEnum()) {
        //            return value.toString();
        //        }
        if (column.supportString()) {
            return value.toString();
        }
        if (column.supportInteger() || column.supportDigits()) {
            return value;
        }
        return value.toString();
    }

    @Override
    public Object jsonRawValue(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        if (value != null && dbColumn instanceof CockroachDBColumn column && column.supportJson()) {
            return ShellCockroachDBDataUtil.valueStandardization(value);
        }
        return super.jsonRawValue(dbColumn, value, config);
    }

    @Override
    public Object parameterizedSql(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        CockroachDBColumn column = (CockroachDBColumn) dbColumn;
        if (value == null) {
            return "NULL";
        }
        value = ShellCockroachDBDataUtil.valueStandardization(value);
        if (column.isDateType() || column.supportTimestamp() || column.isTimeType()) {
            String date = this.formatTemporal(value, config);
            if (date != null) {
                return "'" + date + "'";
            }
        }
        if (column.supportBinary()) {
            // CockroachDB 二进制字面量：bytea 为十六进制 bytea 字面量，binary/varbinary 为 0x 字面量
            return ShellCockroachDBDataUtil.binaryLiteral(column, value);
        }
        if (column.supportBoolean()) {
            if (value instanceof Boolean b) {
                return b ? "TRUE" : "FALSE";
            }
            return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y") ? "TRUE" : "FALSE";
        }
        if (column.supportBit()) {
            return "B'" + this.bitString(value) + "'";
        }
        //        if (column.supportEnum()) {
        //            return "'" + value + "'";
        //        }
        if (column.supportInteger() || column.supportDigits() || value instanceof Number) {
            return value.toString();
        }
        // 字符串、json、uuid等统一使用单引号字面量
        return ShellCockroachDBDataImportHelper.sqlStringLiteral(value.toString());
    }

    @Override
    public String tableReference(DBColumns<? extends DBColumn> columns) {
        // CockroachDB使用"schema"."table"定位表
        return StringUtil.isBlank(columns.schema())
                ? DBUtil.wrap(columns.tableName(), DBDialect.COCKROACHDB)
                : DBUtil.wrap(columns.schema(), columns.tableName(), DBDialect.COCKROACHDB);
    }

    @Override
    public List<String> tailLines(DBColumns<? extends DBColumn> columns, String table) {
        // CockroachDB序列值重置，保证后续插入不会与已导入的自增值冲突
        List<String> lines = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(columns)) {
            lines.addAll(ShellCockroachDBDataImportHelper.buildSequenceResetSql((DBColumns<CockroachDBColumn>) columns, columns.schema()));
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
        if (value instanceof java.sql.Time time) {
            return DateUtil.format(time, "HH:mm:ss");
        }
        if (value instanceof Date date) {
            return DateUtil.format(date, pattern);
        }
        return null;
    }

    /**
     * 转换为位串
     *
     * @param value 值
     * @return 位串
     */
    private String bitString(Object value) {
        if (value instanceof byte[] bytes) {
            return TextUtil.byteToBitStr(bytes);
        }
        if (value instanceof Boolean b) {
            return b ? "1" : "0";
        }
        return value.toString().replaceAll("[^01]", "");
    }
}
