package cn.oyzh.easyshell.util.iris;

import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.column.DBColumn;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * InterSystems IRIS数据值工具
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisDataUtil {

    private ShellIrisDataUtil() {
    }

    public static Object defaultValueData(Object definition) {
        if (definition == null) {
            return null;
        }
        if (!(definition instanceof CharSequence)) {
            return definition;
        }
        String text = stripOuterParentheses(definition.toString().trim());
        if (text.isEmpty() || text.startsWith("$i(") || StringUtil.equalsIgnoreCase(text, "NULL")) {
            return null;
        }
        if (text.length() >= 2 && text.charAt(0) == '\'' && text.endsWith("'")) {
            return text.substring(1, text.length() - 1).replace("''", "'");
        }
        if (text.matches("-?\\d+(\\.\\d+)?")) {
            try {
                if (text.indexOf('.') >= 0) {
                    return new BigDecimal(text);
                }
                return Long.parseLong(text);
            } catch (NumberFormatException ex) {
                return new BigDecimal(text);
            }
        }
        return text;
    }

    private static String stripOuterParentheses(String s) {
        String r = s;
        while (r.startsWith("(") && r.endsWith(")") && r.length() > 2) {
            r = r.substring(1, r.length() - 1).trim();
        }
        return r;
    }

    public static String escapeQuotes(String str) {
        return str == null ? null : str.replace("'", "''");
    }

    public static String toInsertSql(DBColumns<IrisColumn> columns, IrisRecord record, boolean includeFields) {
        List<String> list = toInsertSql(columns, List.of(record), includeFields);
        return CollectionUtil.getFirst(list);
    }

    public static List<String> toInsertSql(DBColumns<IrisColumn> columns, List<IrisRecord> records) {
        return toInsertSql(columns, records, false);
    }

    public static List<String> toInsertSql(DBColumns<IrisColumn> columns, List<IrisRecord> records, boolean includeFields) {
        List<String> list = new ArrayList<>();
        List<IrisColumn> columnList = columns.sortOfPosition();
        String sqlBase = "INSERT INTO " + tableFullName(columns);
        for (IrisRecord record : records) {
            StringBuilder sql = new StringBuilder(sqlBase);
            if (includeFields) {
                List<String> names = new ArrayList<>();
                for (IrisColumn col : columnList) {
                    if (!col.isGenerated()) {
                        names.add(ShellIrisHelper.quote(col.getName()));
                    }
                }
                sql.append(" (").append(String.join(", ", names)).append(")");
            }
            sql.append(" VALUES (");
            List<String> vals = new ArrayList<>();
            for (IrisColumn dbColumn : columnList) {
                if (dbColumn.isGenerated()) {
                    continue;
                }
                Object value = valueStandardization(record.getValue(dbColumn.getName()));
                vals.add(parameterizedForSql(dbColumn, value).toString());
            }
            sql.append(String.join(", ", vals)).append(");");
            list.add(sql.toString());
        }
        return list;
    }

    public static String toUpdateSql(DBColumns<IrisColumn> columns, IrisRecord record) {
        IrisRecordPrimaryKey primaryKey = ShellIrisUtil.initPrimaryKey(columns, record);
        StringBuilder builder = new StringBuilder("UPDATE ").append(tableFullName(columns)).append(" SET ");
        boolean doSet = false;
        for (IrisColumn column : columns) {
            if (column.isGenerated() || (primaryKey != null && column == primaryKey.getColumn())) {
                continue;
            }
            Object value = valueStandardization(record.getValue(column.getName()));
            builder.append(ShellIrisHelper.quote(column.getName())).append(" = ").append(parameterizedForSql(column, value)).append(", ");
            doSet = true;
        }
        if (!doSet) {
            return null;
        }
        builder.delete(builder.length() - 2, builder.length()).append(" WHERE ");
        if (primaryKey == null) {
            List<String> conds = new ArrayList<>();
            for (IrisColumn col : columns) {
                Object v = valueStandardization(record.getValue(col.getName()));
                if (v == null) {
                    conds.add(ShellIrisHelper.quote(col.getName()) + " IS NULL");
                } else {
                    conds.add(ShellIrisHelper.quote(col.getName()) + " = " + parameterizedForSql(col, v));
                }
            }
            builder.append(String.join(" AND ", conds));
        } else {
            builder.append(ShellIrisHelper.quote(primaryKey.getColumnName())).append(" = ")
                    .append(parameterizedForSql(primaryKey.getColumn(), primaryKey.originalData()));
        }
        return builder.toString();
    }

    public static String tableFullName(DBColumns<IrisColumn> columns) {
        return ShellIrisHelper.qualify(columns.schema(), columns.tableName());
    }

    public static Object parameterizedForSql(DBColumn column, Object value) {
        if (value == null) {
            return "NULL";
        }
        Object std = valueStandardization(value);
        if (std instanceof CharSequence seq && seq.isEmpty() && !column.supportString() && !column.supportText()) {
            return "NULL";
        }
        if (column.supportBit()) {
            String bit = formatBoolean(std);
            return bit != null ? bit : "0";
        }
        if (column.supportBinary() || std instanceof byte[]) {
            byte[] bytes = std instanceof byte[] b ? b : std.toString().getBytes(StandardCharsets.ISO_8859_1);
            return ShellIrisHelper.binaryLiteral(bytes);
        }
        if (column.supportBoolean()) {
            String bool = formatBoolean(std);
            return bool != null ? bool : ShellIrisHelper.sqlLiteral(std);
        }
        if (column.isDateType() || column.isTimeType() || column.supportTimestamp()) {
            return ShellIrisHelper.sqlLiteral(std);
        }
        if (column.supportText() || column.supportString()) {
            return "'" + escapeQuotes(std.toString()) + "'";
        }
        if (column.supportInteger() || column.supportDigits() || std instanceof Number) {
            return std;
        }
        return "'" + escapeQuotes(std.toString()) + "'";
    }

    public static String formatBoolean(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean b) {
            return b ? "1" : "0";
        }
        if (value instanceof Number n) {
            return n.intValue() == 0 ? "0" : "1";
        }
        String str = value.toString().trim();
        if (StringUtil.equalsAnyIgnoreCase(str, "TRUE", "T", "1", "YES", "Y", "ON")) {
            return "1";
        }
        if (StringUtil.equalsAnyIgnoreCase(str, "FALSE", "F", "0", "NO", "N", "OFF")) {
            return "0";
        }
        return null;
    }

    public static Object valueStandardization(Object value) {
        if (value == null) {
            return null;
        }
        try {
            if (value instanceof Clob clob) {
                return clob.getSubString(1, Math.toIntExact(clob.length()));
            }
            if (value instanceof Blob blob) {
                return blob.getBytes(1, Math.toIntExact(blob.length()));
            }
            if (value instanceof SQLXML sqlXml) {
                return sqlXml.getString();
            }
        } catch (SQLException ex) {
            throw new ShellException(ex);
        }
        return value;
    }

    public static Object valueStandardization(DBColumn column, Object value) {
        Object std = valueStandardization(value);
        if (column != null && column.supportBit()) {
            String bit = formatBoolean(std);
            if (bit != null) {
                return Integer.valueOf(bit);
            }
        }
        return std;
    }

    public static void setVal(PreparedStatement ps, DBColumn column, Object value, int index) throws SQLException {
        Object std = valueStandardization(column, value);
        if (std == null) {
            ps.setObject(index, null);
            return;
        }
        if (std instanceof byte[] bytes) {
            ps.setBytes(index, bytes);
            return;
        }
        if (column != null && (column.supportBit() || column.supportBoolean())) {
            String bit = formatBoolean(std);
            if (bit != null) {
                ps.setInt(index, Integer.parseInt(bit));
                return;
            }
        }
        if (std instanceof LocalDateTime dt) {
            ps.setTimestamp(index, Timestamp.valueOf(dt));
            return;
        }
        if (std instanceof LocalDate d) {
            ps.setDate(index, Date.valueOf(d));
            return;
        }
        if (std instanceof LocalTime t) {
            ps.setTime(index, Time.valueOf(t));
            return;
        }
        ps.setObject(index, std);
    }
}
