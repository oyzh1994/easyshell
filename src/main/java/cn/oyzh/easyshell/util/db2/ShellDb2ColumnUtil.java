package cn.oyzh.easyshell.util.db2;


import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;

import java.util.Locale;

/**
 * DB2 字段类型定义与工具
 * <p>
 * 类型清单按 DB2 LUW 的内置数据类型组织，不使用 Oracle 的 NUMBER/VARCHAR2 等类型。
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2ColumnUtil {

    private static boolean initialized;

    /**
     * 初始化
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        // ===== 字符类型 =====
        DBColumnField varcharField = new DBColumnField("VARCHAR");
        varcharField.suggestSize = 255;
        varcharField.supportSize = true;
        varcharField.supportString = true;
        varcharField.supportDefaultValue = true;

        DBColumnField charField = new DBColumnField("CHAR");
        charField.suggestSize = 1;
        charField.supportSize = true;
        charField.supportString = true;
        charField.supportDefaultValue = true;

        DBColumnField longVarcharField = new DBColumnField("LONG VARCHAR");
        longVarcharField.supportText = true;
        longVarcharField.supportString = true;

        DBColumnField clobField = new DBColumnField("CLOB");
        clobField.supportText = true;
        clobField.supportString = true;

        DBColumnField graphicField = new DBColumnField("GRAPHIC");
        graphicField.suggestSize = 1;
        graphicField.supportSize = true;
        graphicField.supportString = true;
        graphicField.supportDefaultValue = true;

        DBColumnField vargraphicField = new DBColumnField("VARGRAPHIC");
        vargraphicField.suggestSize = 255;
        vargraphicField.supportSize = true;
        vargraphicField.supportString = true;
        vargraphicField.supportDefaultValue = true;

        DBColumnField dbclobField = new DBColumnField("DBCLOB");
        dbclobField.supportText = true;
        dbclobField.supportString = true;

        // ===== 数值类型 =====
        // DB2 仅允许精确数值类型（SMALLINT/INTEGER/BIGINT/DECIMAL）声明为 IDENTITY
        DBColumnField smallintField = new DBColumnField("SMALLINT");
        smallintField.supportInteger = true;
        smallintField.supportDefaultValue = true;
        smallintField.supportAutoIncrement = true;

        DBColumnField intField = new DBColumnField("INTEGER");
        intField.alias = "INT";
        intField.supportInteger = true;
        intField.supportDefaultValue = true;
        intField.supportAutoIncrement = true;

        DBColumnField bigintField = new DBColumnField("BIGINT");
        bigintField.supportInteger = true;
        bigintField.supportDefaultValue = true;
        bigintField.supportAutoIncrement = true;

        DBColumnField decimalField = new DBColumnField("DECIMAL");
        decimalField.alias = "DEC";
        decimalField.suggestSize = 20;
        decimalField.supportSize = true;
        decimalField.supportDigits = true;
        decimalField.supportDefaultValue = true;
        decimalField.supportAutoIncrement = true;

        DBColumnField decfloatField = new DBColumnField("DECFLOAT");
        decfloatField.suggestSize = 16;
        decfloatField.supportSize = true;
        decfloatField.supportDigits = true;
        decfloatField.supportDefaultValue = true;
        decfloatField.exampleValue = "DECFLOAT(16)";

        DBColumnField realField = new DBColumnField("REAL");
        realField.supportDigits = true;
        realField.supportDefaultValue = true;

        DBColumnField doubleField = new DBColumnField("DOUBLE");
        doubleField.alias = "DOUBLE PRECISION";
        doubleField.supportDigits = true;
        doubleField.supportDefaultValue = true;

        // ===== 日期时间类型 =====
        DBColumnField dateField = new DBColumnField("DATE");
        dateField.supportDefaultValue = true;

        DBColumnField timeField = new DBColumnField("TIME");
        timeField.supportDefaultValue = true;

        DBColumnField timestampField = new DBColumnField("TIMESTAMP");
        timestampField.supportTimestamp = true;
        timestampField.supportDefaultValue = true;

        // ===== 二进制类型 =====
        DBColumnField binaryField = new DBColumnField("BINARY");
        binaryField.suggestSize = 16;
        binaryField.supportSize = true;
        binaryField.supportBinary = true;
        binaryField.supportDefaultValue = true;

        DBColumnField varbinaryField = new DBColumnField("VARBINARY");
        varbinaryField.suggestSize = 255;
        varbinaryField.supportSize = true;
        varbinaryField.supportBinary = true;
        varbinaryField.supportDefaultValue = true;

        DBColumnField blobField = new DBColumnField("BLOB");
        blobField.supportBinary = true;

        // ===== 其他类型 =====
        DBColumnField xmlField = new DBColumnField("XML");
        xmlField.supportText = true;
        xmlField.supportString = true;

        DBColumnField booleanField = new DBColumnField("BOOLEAN");
        booleanField.supportBoolean = true;
        booleanField.supportDefaultValue = true;

        // ===== 注册到列表 =====

        // 常用类型优先
        putFiled(intField);
        putFiled(bigintField);
        putFiled(smallintField);
        putFiled(varcharField);
        putFiled(decimalField);
        putFiled(timestampField);
        putFiled(dateField);
        putFiled(clobField);
        putFiled(blobField);
        putFiled(charField);

        // 其他常用类型
        putFiled(decfloatField);
        putFiled(realField);
        putFiled(doubleField);
        putFiled(timeField);
        putFiled(xmlField);
        putFiled(booleanField);
        putFiled(varbinaryField);
        putFiled(binaryField);

        // 低频与兼容类型
        putFiled(longVarcharField);
        putFiled(graphicField);
        putFiled(vargraphicField);
        putFiled(dbclobField);
    }

    private static void putFiled(DBColumnField columnField) {
        DBColumnFieldManager.putFiled(DBDialect.DB2, columnField);
    }

    public static Object defaultValue(String type) {
        if (DBColumnFieldManager.supportDefaultValue(DBDialect.DB2, type)) {
            if (DBColumnFieldManager.supportDigits(DBDialect.DB2, type)) {
                return 0.0;
            }
            if (DBColumnFieldManager.supportInteger(DBDialect.DB2, type)) {
                return 0;
            }
            if (DBColumnFieldManager.supportString(DBDialect.DB2, type)) {
                return "";
            }
            if (DBColumnFieldManager.supportJson(DBDialect.DB2, type)) {
                return "{'a':1}";
            }
            if (DBColumnFieldManager.supportBinary(DBDialect.DB2, type)) {
                return new byte[]{};
            }
        }
        return null;
    }

    /**
     * 获取 DB2 中省略长度时必须补写的默认长度。
     *
     * @param type 字段类型
     * @return 默认长度，无须长度时返回null
     */
    public static Integer requiredSize(String type) {
        if (type == null) {
            return null;
        }
        String normalized = type.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "CHAR", "VARCHAR", "GRAPHIC", "VARGRAPHIC", "BINARY", "VARBINARY" -> 255;
            case "DECFLOAT" -> 16;
            default -> null;
        };
    }

    public static boolean isYearType(String type) {
        return "YEAR".equalsIgnoreCase(type);
    }

    public static boolean isDateType(String type) {
        return "DATE".equalsIgnoreCase(type);
    }

    public static boolean isDateTimeType(String type) {
        if (type == null) {
            return false;
        }
        String normalized = type.trim().toUpperCase(Locale.ROOT);
        return normalized.startsWith("TIMESTAMP") || "DATETIME".equals(normalized);
    }

    public static boolean isTimeType(String type) {
        return "TIME".equalsIgnoreCase(type);
    }
}
