package cn.oyzh.easyshell.data.greatsql.file;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * Greatsql数据文件格式化器
 * <p>
 * 由 ShellGreatsqlTypeFileWriter/ShellGreatsqlSqlTypeFileWriter 的方言逻辑合并而来。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellGreatsqlDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.GREATSQL;
    }

    @Override
    public Object parameterized(DBColumn dbColumn, Object value, DBDataExportConfig config) {
        GreatsqlColumn column = (GreatsqlColumn) dbColumn;
        if (value == null) {
            return null;
        }
        value = ShellGreatsqlDataUtil.valueStandardization(column, value);
        if (column.supportGeometry()) {
            return "ST_GeomFromText('" + value + "')";
        }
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
        if (column.supportBit()) {
            if (value instanceof Boolean bool) {
                return bool ? "b'1'" : "b'0'";
            }
            byte[] bytes = (byte[]) value;
            if (ArrayUtil.isEmpty(bytes)) {
                return "";
            }
            String bits = TextUtil.byteToBitStr(bytes);
            if (column.getSize() != null && bits.length() > column.getSize()) {
                bits = bits.substring(bits.length() - column.getSize());
            }
            return "b'" + bits + "'";
        }
        if (column.supportEnum()) {
            return value.toString();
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
        GreatsqlColumn column = (GreatsqlColumn) dbColumn;
        if (value == null) {
            return "NULL";
        }
        value = ShellGreatsqlDataUtil.valueStandardization(column, value);
        if (column.supportGeometry()) {
            return "ST_GeomFromText('" + value + "')";
        }
        if (column.isYearType()) {
            String text = value.toString();
            if (text.matches("\\d{4}.*")) {
                return text.substring(0, 4);
            }
        }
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
        if (column.supportBit()) {
            if (value instanceof Boolean bool) {
                return bool ? "b'1'" : "b'0'";
            }
            byte[] bytes = (byte[]) value;
            if (ArrayUtil.isEmpty(bytes)) {
                return "NULL";
            }
            String bits = TextUtil.byteToBitStr(bytes);
            if (column.getSize() != null && bits.length() > column.getSize()) {
                bits = bits.substring(bits.length() - column.getSize());
            }
            return "b'" + bits + "'";
        }
        //        if (column.supportEnum()) {
        //            return "'" + value + "'";
        //        }
//        if (column.supportString()) {
//            value = DBDataUtil.escapeQuotes((String) value, DBDialect.GREATSQL);
//            return "'" + value + "'";
//        }
        return DBUtil.wrapData(value, DBDialect.GREATSQL);
    }
}
