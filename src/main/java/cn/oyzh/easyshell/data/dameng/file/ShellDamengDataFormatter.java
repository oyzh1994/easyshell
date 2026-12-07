package cn.oyzh.easyshell.data.dameng.file;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.util.dameng.ShellDamengDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

/**
 * Dameng数据文件格式化器
 * <p>
 * 由 ShellDamengTypeFileWriter/ShellDamengSqlTypeFileWriter 的方言逻辑合并而来。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDamengDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DAMENG;
    }

    @Override
    public Object parameterized(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        DamengColumn column = (DamengColumn) dbColumn;
        if (value == null) {
            return null;
        }
        value = ShellDamengDataUtil.valueStandardization(column, value);
        //        if (column.supportGeometry()) {
        //            return "ST_GeomFromText('" + value + "')";
        //        }
        if (column.isDateType() || column.supportTimestamp()) {
            if (value instanceof LocalDateTime date) {
                return DateUtil.format(date, config.getDateFormat());
            }
            if (value instanceof Date date) {
                return DateUtil.format(date, config.getDateFormat());
            }
        }
        if (column.supportJson()) {
            return value.toString();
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
                return b ? "1" : "0";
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
            return value.toString();
        }
        if (column.supportInteger() || column.supportDigits()) {
            return value;
        }
        return value.toString();
    }

    @Override
    public Object parameterizedSql(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        DamengColumn column = (DamengColumn) dbColumn;
        if (value == null) {
            return "NULL";
        }
        String complexLiteral = ShellDamengDataUtil.complexLiteral(column, value);
        if (complexLiteral != null) {
            return complexLiteral;
        }
        value = ShellDamengDataUtil.valueStandardization(column, value);
        //        if (column.supportGeometry()) {
        //            return "ST_GeomFromText('" + value + "')";
        //        }
        if (column.isDateType() || column.supportTimestamp()) {
            if (value instanceof LocalDateTime date) {
                return "'" + DateUtil.format(date, config.getDateFormat()) + "'";
            }
            if (value instanceof Date date) {
                return "'" + DateUtil.format(date, config.getDateFormat()) + "'";
            }
        }
        //        if (column.supportJson()) {
        //            return "'" + value + "'";
        //        }
        if (column.supportBinary()) {
            byte[] bytes = (byte[]) value;
            if (ArrayUtil.isEmpty(bytes)) {
                return "NULL";
            }
            return "0x" + HexUtil.encodeHexStr(bytes, false);
        }
        if (column.supportBoolean()) {
            if (value instanceof Boolean b) {
                return b ? "1" : "0";
            }
        }
        if (column.supportBit()) {
            byte[] bytes = (byte[]) value;
            if (ArrayUtil.isEmpty(bytes)) {
                return "NULL";
            }
            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
        }
        //        if (column.supportEnum()) {
        //            return "'" + value + "'";
        //        }
        //        if (column.supportString()) {
        //            value = DBDataUtil.escapeQuotes((String) value, DBDialect.DAMENG);
        //            return "'" + str + "'";
        //        }
        return DBUtil.wrapData(value, DBDialect.DAMENG);
    }

    @Override
    public List<String> headerLines(DBColumns<? extends DBColumn> columns, String table) {
        if (table != null && columns.isIdentityAutoIncrementType()) {
            return List.of("SET IDENTITY_INSERT " + DBUtil.wrap(table, DBDialect.DAMENG) + " ON;");
        }
        return List.of();
    }

    @Override
    public List<String> tailLines(DBColumns<? extends DBColumn> columns, String table) {
        if (table != null && columns.isIdentityAutoIncrementType()) {
            return List.of("SET IDENTITY_INSERT " + DBUtil.wrap(table, DBDialect.DAMENG) + " OFF;");
        }
        return List.of();
    }
}
