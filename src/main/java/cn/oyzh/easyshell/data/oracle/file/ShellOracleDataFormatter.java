package cn.oyzh.easyshell.data.oracle.file;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.oracle.ShellOracleComplexValueUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleDataUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleInsertSqlBuilder;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBDataUtil;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * Oracle数据文件格式化器
 * <p>
 * 由 ShellOracleTypeFileWriter/ShellOracleSqlTypeFileWriter 的方言逻辑合并而来。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.ORACLE;
    }

    @Override
    public Object parameterized(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        OracleColumn column = (OracleColumn) dbColumn;
        if (value == null) {
            return null;
        }
        value = ShellOracleDataUtil.valueStandardization(value);
        //        if (column.supportGeometry()) {
        //            return "ST_GeomFromText('" + value + "')";
        //        }
        if (column.isDateType() || column.supportTimestamp()) {
            if (value instanceof OffsetDateTime date) {
                if (isTimestampTz(column)) {
                    return date.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                }
                return DateUtil.format(date.toLocalDateTime(), config.getDateFormat());
            }
            if (value instanceof Instant instant) {
                OffsetDateTime date = instant.atOffset(ZoneOffset.UTC);
                if (isTimestampTz(column)) {
                    return date.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                }
                return DateUtil.format(date.toLocalDateTime(), config.getDateFormat());
            }
            if (value instanceof LocalDateTime date) {
                return DateUtil.format(date, config.getDateFormat());
            }
            if (value instanceof Date date) {
                return DateUtil.format(date, config.getDateFormat());
            }
        }
        if (column.isObjectType() || column.isCollectionType()) {
            String json = value instanceof CharSequence sequence
                    ? sequence.toString() : JSONUtil.toJson(value);
            return DBDataUtil.normalizeJson(json);
        }
        if (column.supportJson()) {
            String json = DBDataUtil.normalizeJson(value instanceof CharSequence sequence
                    ? sequence.toString() : JSONUtil.toJson(value));
            return json;
        }
        if (column.supportBinary()) {
            byte[] bytes = (byte[]) value;
            if (ArrayUtil.isEmpty(bytes)) {
                return "";
            }
            return "0x" + HexUtil.encodeHexStr(bytes, false);
        }
        if (column.supportBoolean()) {
            if (value instanceof Boolean b) {
                return b ? "TRUE" : "FALSE";
            }
        }
        if (column.supportBit()) {
            byte[] bytes = (byte[]) value;
            if (ArrayUtil.isEmpty(bytes)) {
                return "";
            }
            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
        }
        //        if (column.supportEnum()) {
        //            return value.toString();
        //        }
        if (column.supportString()) {
            // CSV/TXT/JSON/XML/Excel 的文件格式各自负责转义，值模式不能再写入可见转义序列。
            return value.toString();
        }
        if (column.supportInteger() || column.supportDigits()) {
            return value;
        }
        return value.toString();
    }

    @Override
    public Object parameterizedSql(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        OracleColumn column = (OracleColumn) dbColumn;
        if (value == null) {
            return "NULL";
        }
        value = ShellOracleDataUtil.valueStandardization(value);
        //        if (column.supportGeometry()) {
        //            return "ST_GeomFromText('" + value + "')";
        //        }
        if (column.isObjectType() || column.isCollectionType()) {
            return ShellOracleComplexValueUtil.toSqlLiteral(column, value, false);
        }
        return ShellOracleDataUtil.parameterizedForSql(column, value);
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        return ShellOracleInsertSqlBuilder.build((DBColumns<OracleColumn>) columns, object, includeTitle);
    }

    /**
     * 判断是否为TimestampTz
     *
     * @param column 列
     * @return 是否满足条件
     */
    private static boolean isTimestampTz(OracleColumn column) {
        String type = column.getType();
        return type != null
                && type.toUpperCase(Locale.ROOT).contains("WITH TIME ZONE")
                && !type.toUpperCase(Locale.ROOT).contains("LOCAL");
    }
}
