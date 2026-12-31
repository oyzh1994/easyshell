package cn.oyzh.easyshell.util.questdb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * QuestDB 数据值规整与 DML 生成工具。
 * <p>
 * 标识符按 QuestDB 双引号规则包装，字符串字面量统一单引号转义；
 * 时间戳按 ISO-8601 文本输出（QuestDB 解析 TIMESTAMP 依赖 ISO 文本），二进制输出十六进制串。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellQuestdbDataUtil {

    /**
     * 构造ShellQuestdbDataUtil实例
     */
    private ShellQuestdbDataUtil() {
    }

    /**
     * 值规整化，处理 JDBC 返回的 LOB、XML 等扩展类型。
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof Clob clob) {
            try {
                return clob.getSubString(1, Math.toIntExact(clob.length()));
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        if (value instanceof Blob blob) {
            try {
                return blob.getBytes(1, Math.toIntExact(blob.length()));
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        if (value instanceof SQLXML sqlXml) {
            try {
                return sqlXml.getString();
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        if (value instanceof Array || value instanceof Struct || value instanceof Ref || value instanceof RowId) {
            return value.toString();
        }
        return value;
    }

    /**
     * 格式化值
     *
     * @param value  值
     * @param column 列
     * @return 结果字符串
     */
    public static String formatValue(Object value, DBColumn column) {
        value = valueStandardization(value);
        if (value == null) {
            return null;
        }
        if (value instanceof byte[] bytes) {
            return HexFormat.of().formatHex(bytes);
        }
        return String.valueOf(value);
    }

    /**
     * 生成 SQL 字面量
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String literal(Object value) {
        value = valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Boolean bool) {
            return bool ? "TRUE" : "FALSE";
        }
        if (value instanceof Number) {
            return String.valueOf(value);
        }
        if (value instanceof Timestamp timestamp) {
            return DBUtil.wrapString(timestamp.toInstant().toString(), DBDialect.QUESTDB);
        }
        if (value instanceof Date date) {
            return DBUtil.wrapString(date.toLocalDate().atStartOfDay().toInstant(ZoneOffset.UTC).toString(),
                    DBDialect.QUESTDB);
        }
        if (value instanceof LocalDateTime dateTime) {
            return DBUtil.wrapString(dateTime.toString(), DBDialect.QUESTDB);
        }
        if (value instanceof Instant instant) {
            return DBUtil.wrapString(instant.toString(), DBDialect.QUESTDB);
        }
        if (value instanceof byte[] bytes) {
            return DBUtil.wrapString(HexFormat.of().formatHex(bytes), DBDialect.QUESTDB);
        }
        return DBUtil.wrapString(String.valueOf(value), DBDialect.QUESTDB);
    }

    /**
     * 生成按字段类型的 SQL 字面量。
     * <p>
     * QuestDB 把未加修饰的小数字面量解析为 DOUBLE，直接写入 DECIMAL 列会报
     * {@code inconvertible types: DOUBLE -> DECIMAL}，而 DECIMAL 列与字符串比较也无匹配运算符；
     * 因此 DECIMAL/NUMERIC 列统一输出 {@code CAST('值' AS DECIMAL(p,s))}，插入、更新与条件比较均可使用。
     *
     * @param value  值
     * @param column 列
     * @return SQL 字面量
     */
    public static String literal(Object value, DBColumn column) {
        value = valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        String type = column == null || column.getType() == null ? ""
                : column.getType().trim().toUpperCase(Locale.ROOT);
        if (type.startsWith("DECIMAL") || type.startsWith("NUMERIC")) {
            String text = value instanceof BigDecimal decimal ? decimal.toPlainString() : String.valueOf(value);
            return "CAST(" + DBUtil.wrapString(text, DBDialect.QUESTDB) + " AS " + decimalType(column, type) + ")";
        }
        return literal(value);
    }

    /**
     * 解析 DECIMAL 类型声明（优先列精度/标度）
     *
     * @param column 列
     * @param type   类型文本
     * @return DECIMAL(p,s) / DECIMAL
     */
    private static String decimalType(DBColumn column, String type) {
        if (type.contains("(")) {
            return type;
        }
        Integer size = column == null ? null : column.getSize();
        Integer digits = column == null ? null : column.getDigits();
        if (size != null && digits != null) {
            return "DECIMAL(" + size + "," + digits + ")";
        }
        if (size != null) {
            return "DECIMAL(" + size + ",0)";
        }
        return "DECIMAL";
    }

    /**
     * 转换为插入 SQL
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 是否包含字段名
     * @return 插入 SQL
     */
    public static String toInsertSql(DBColumns<DBColumn> columns, QuestdbRecord record, boolean includeFields) {
        if (columns == null || record == null) {
            return null;
        }
        String tableName = columns.tableName();
        List<DBColumn> columnList = columns.sortOfPosition().stream()
                .filter(column -> !column.isGenerated())
                .toList();
        StringBuilder sql = new StringBuilder("INSERT INTO ")
                .append(DBUtil.wrap(tableName, DBDialect.QUESTDB));
        if (columnList.isEmpty()) {
            sql.append(" DEFAULT VALUES;");
            return sql.toString();
        }
        if (includeFields) {
            sql.append(" (");
            for (DBColumn column : columnList) {
                sql.append(DBUtil.wrap(column.getName(), DBDialect.QUESTDB)).append(", ");
            }
            sql.delete(sql.length() - 2, sql.length());
            sql.append(")");
        }
        sql.append(" VALUES (");
        for (DBColumn column : columnList) {
            Object value = valueStandardization(record.getValue(column.getName()));
            sql.append(literal(value, column)).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length());
        sql.append(");");
        return sql.toString();
    }

    /**
     * 转换为修改 SQL
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 修改 SQL
     */
    public static String toUpdateSql(DBColumns<DBColumn> columns, QuestdbRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        QuestdbRecordPrimaryKey primaryKey = QuestdbRecordPrimaryKeyUtil.init(columns, record);
        String tableName = columns.tableName();
        StringBuilder builder = new StringBuilder("UPDATE ")
                .append(DBUtil.wrap(tableName, DBDialect.QUESTDB))
                .append(" SET ");
        boolean doSet = false;
        for (DBColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (primaryKey != null && primaryKey.getColumn() == column) {
                continue;
            }
            Object value = valueStandardization(record.getValue(column.getName()));
            builder.append(DBUtil.wrap(column.getName(), DBDialect.QUESTDB))
                    .append(" = ")
                    .append(literal(value, column))
                    .append(", ");
            doSet = true;
        }
        if (doSet) {
            builder.delete(builder.length() - 2, builder.length());
        }
        builder.append(" WHERE ");
        if (primaryKey == null) {
            boolean first = true;
            for (DBColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                Object value = valueStandardization(record.getValue(column.getName()));
                builder.append(DBUtil.wrap(column.getName(), DBDialect.QUESTDB))
                        .append(value == null ? " IS NULL" : " = " + literal(value, column));
            }
        } else {
            Object value = valueStandardization(primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.QUESTDB))
                    .append(value == null ? " IS NULL" : " = " + literal(value, primaryKey.getColumn()));
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 转换为删除 SQL
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 删除 SQL
     */
    public static String toDeleteSql(DBColumns<DBColumn> columns, QuestdbRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        QuestdbRecordPrimaryKey primaryKey = QuestdbRecordPrimaryKeyUtil.init(columns, record);
        StringBuilder builder = new StringBuilder("DELETE FROM ")
                .append(DBUtil.wrap(columns.tableName(), DBDialect.QUESTDB))
                .append(" WHERE ");
        if (primaryKey != null) {
            Object value = valueStandardization(primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.QUESTDB))
                    .append(value == null ? " IS NULL" : " = " + literal(value, primaryKey.getColumn()));
        } else {
            boolean first = true;
            for (DBColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                Object value = valueStandardization(record.getValue(column.getName()));
                builder.append(DBUtil.wrap(column.getName(), DBDialect.QUESTDB))
                        .append(value == null ? " IS NULL" : " = " + literal(value, column));
            }
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 主键推导工具（避免与本类循环依赖单独收纳）。
     */
    private static final class QuestdbRecordPrimaryKeyUtil {

        /**
         * 推导主键
         *
         * @param columns 字段列表
         * @param record  记录
         * @return 主键
         */
        private static QuestdbRecordPrimaryKey init(DBColumns<DBColumn> columns, QuestdbRecord record) {
            if (columns == null || record == null) {
                return null;
            }
            DBColumn pk = null;
            for (DBColumn column : columns) {
                if (column.isPrimaryKey()) {
                    pk = column;
                    break;
                }
            }
            if (pk == null) {
                return null;
            }
            QuestdbRecordPrimaryKey key = new QuestdbRecordPrimaryKey();
            key.init(pk, record);
            return key;
        }
    }

    /**
     * 规整值列表
     *
     * @param values 值列表
     * @return 是否为空
     */
    public static boolean isEmpty(List<?> values) {
        return CollectionUtil.isEmpty(values);
    }

    /**
     * 字符串列表转数组
     *
     * @param values 字符串
     * @return 数组
     */
    public static List<String> asList(String... values) {
        List<String> list = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                list.add(value);
            }
        }
        return list;
    }
}
