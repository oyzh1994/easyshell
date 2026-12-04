package cn.oyzh.easyshell.data.postgresql.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlDataUtil;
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
 * Postgresql数据文件格式化器
 * <p>
 * 由 ShellPostgresqlTypeFileWriter/ShellPostgresqlSqlTypeFileWriter 的方言逻辑合并而来。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellPostgresqlDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect dialect() {
        return DBDialect.POSTGRESQL;
    }

    @Override
    public Object parameterized(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        PostgresqlColumn column = (PostgresqlColumn) dbColumn;
        if (value == null) {
            return null;
        }
        value = ShellPostgresqlDataUtil.valueStandardization(value);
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
            return TextUtil.escape(value.toString());
        }
        if (column.supportBinary()) {
            // PostgreSQL bytea的十六进制文本格式
            if (value instanceof byte[] bytes) {
                if (bytes.length == 0) {
                    return "";
                }
                return "\\x" + HexUtil.encodeHexStr(bytes, false);
            }
        }
        if (column.supportBoolean()) {
            // PostgreSQL布尔值为true/false
            if (value instanceof Boolean b) {
                return b ? "true" : "false";
            }
            return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y") ? "true" : "false";
        }
        if (column.supportBit()) {
            // PostgreSQL位串使用B'...'格式，文件输出只保留位串内容
            return this.bitString(value);
        }
        //        if (column.supportEnum()) {
        //            return value.toString();
        //        }
        if (column.supportString()) {
            return TextUtil.escape(value.toString());
        }
        if (column.supportInteger() || column.supportDigits()) {
            return value;
        }
        return value.toString();
    }

    /**
     * JSON 导出前的原始值处理
     * <p>
     * {@link #parameterized} 会按文本语境转义 JSON 列（引号转成 {@code \"}），
     * 而 JSON 文件由 {@code jsonValue} 再次序列化，会导致反斜杠二次转义、
     * 导入端读出的值与原文不一致。因此 JSON 导出只做 PGobject 标准化。
     *
     * @param dbColumn 字段
     * @param value    值
     * @param config   导出配置
     * @return 处理后的值
     */
    @Override
    public Object jsonRawValue(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        if (value != null && dbColumn instanceof PostgresqlColumn column && column.supportJson()) {
            return ShellPostgresqlDataUtil.valueStandardization(value);
        }
        return super.jsonRawValue(dbColumn, value, config);
    }

    @Override
    public Object parameterizedSql(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        PostgresqlColumn column = (PostgresqlColumn) dbColumn;
        if (value == null) {
            return "NULL";
        }
        value = ShellPostgresqlDataUtil.valueStandardization(value);
        if (column.isDateType() || column.supportTimestamp() || column.isTimeType()) {
            String date = this.formatTemporal(value, config);
            if (date != null) {
                return "'" + date + "'";
            }
        }
        if (column.supportBinary()) {
            // PostgreSQL bytea十六进制字面量
            if (value instanceof byte[] bytes) {
                if (bytes.length == 0) {
                    return "NULL";
                }
                return "'\\x" + HexUtil.encodeHexStr(bytes, false) + "'::bytea";
            }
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
        return ShellPostgresqlDataImportHelper.sqlStringLiteral(value.toString());
    }

    @Override
    public String tableReference(DBColumns<? extends DBColumn> columns) {
        // PostgreSQL使用"schema"."table"定位表
        return StringUtil.isBlank(columns.schema())
                ? DBUtil.wrap(columns.tableName(), DBDialect.POSTGRESQL)
                : DBUtil.wrap(columns.schema(), columns.tableName(), DBDialect.POSTGRESQL);
    }

    @Override
    public List<String> tailLines(DBColumns<? extends DBColumn> columns, String table) {
        // PostgreSQL序列值重置，保证后续插入不会与已导入的自增值冲突
        List<String> lines = new ArrayList<>();
        if (columns != null && !columns.isEmpty()) {
            lines.addAll(ShellPostgresqlDataImportHelper.buildSequenceResetSql((DBColumns<PostgresqlColumn>) columns, columns.schema()));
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
