package cn.oyzh.easyshell.data.db2.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.data.db2.file.ShellDb2DataImportHelper;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.db2.ShellDb2ComplexValueUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2InsertSqlBuilder;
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
import java.util.Map;

/**
 * Db2数据文件格式化器
 * <p>
 * 由 ShellDb2TypeFileWriter/ShellDb2SqlTypeFileWriter 的方言逻辑合并而来。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDb2DataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect dialect() {
        return DBDialect.DB2;
    }

    @Override
    public Object parameterized(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        Db2Column column = (Db2Column) dbColumn;
        if (value == null) {
            return null;
        }
        value = ShellDb2DataUtil.valueStandardization(value);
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
            if (bytes.length == 0) {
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
            if (bytes.length == 0) {
                return "";
            }
            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
        }
        //        if (column.supportEnum()) {
        //            return value.toString();
        //        }
        if (column.supportString()) {
            return TextUtil.escape((String) value);
        }
        if (column.supportInteger() || column.supportDigits()) {
            return value;
        }
        return value.toString();
    }

    /**
     * XML 字段值处理
     * <p>
     * XML 的空元素无法区分 NULL 与空字符串（读取端只有一个空文本），
     * 导出时必须写入 {@link ShellDb2DataImportHelper#encodeXmlValue} 的显式标记，
     * 导入端的 {@code decodeXmlValue} 才能还原两者。
     *
     * @param dbColumn 字段
     * @param value    原始值
     * @param config   导出配置
     * @return 写入值
     */
    @Override
    public Object xmlValue(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        return ShellDb2DataImportHelper.encodeXmlValue(
                this.parameterized(dbColumn, value, config));
    }

    @Override
    public Object parameterizedSql(DBColumn dbColumn, Object value, DBDataExportConfig config) {        Db2Column column = (Db2Column) dbColumn;
        if (value == null) {
            return "NULL";
        }
        value = ShellDb2DataUtil.valueStandardization(value);
        if (column.isObjectType() || column.isCollectionType()) {
            return ShellDb2ComplexValueUtil.toSqlLiteral(column, value, false);
        }
        return ShellDb2DataUtil.parameterizedForSql(column, value);
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        return ShellDb2InsertSqlBuilder.build((DBColumns<Db2Column>) columns, object, includeTitle);
    }

    @Override
    public Object delimitValue(Object value) {
        return ShellDb2DataImportHelper.encodeDelimitedValue(value);
    }

    private static boolean isTimestampTz(Db2Column column) {
        String type = column.getType();
        return type != null
                && type.toUpperCase().contains("WITH TIME ZONE")
                && !type.toUpperCase().contains("LOCAL");
    }
}
