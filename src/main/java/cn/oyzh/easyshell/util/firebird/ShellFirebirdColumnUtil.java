package cn.oyzh.easyshell.util.firebird;

import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;

/**
 * Firebird列类型定义
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdColumnUtil {

    /**
     * 私有构造，禁止实例化
     */
    private ShellFirebirdColumnUtil() {
    }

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
        charField.suggestSize = 255;
        charField.supportSize = true;
        charField.supportString = true;
        charField.supportDefaultValue = true;

        DBColumnField textBlobField = new DBColumnField("BLOB SUB_TYPE TEXT");
        textBlobField.supportText = true;
        textBlobField.supportString = true;
        textBlobField.supportDefaultValue = true;

        // ===== 数值类型 =====
        DBColumnField smallintField = new DBColumnField("SMALLINT");
        smallintField.supportInteger = true;
        smallintField.supportDefaultValue = true;
        smallintField.supportAutoIncrement = true;

        DBColumnField integerField = new DBColumnField("INTEGER");
        integerField.supportInteger = true;
        integerField.supportDefaultValue = true;
        integerField.supportAutoIncrement = true;

        DBColumnField bigintField = new DBColumnField("BIGINT");
        bigintField.supportInteger = true;
        bigintField.supportDefaultValue = true;
        bigintField.supportAutoIncrement = true;

        DBColumnField int128Field = new DBColumnField("INT128");
        int128Field.supportInteger = true;
        int128Field.supportDefaultValue = true;
        int128Field.supportAutoIncrement = true;

        DBColumnField decimalField = new DBColumnField("DECIMAL");
        decimalField.suggestSize = 18;
        decimalField.supportSize = true;
        decimalField.supportDigits = true;
        decimalField.supportDefaultValue = true;

        DBColumnField numericField = new DBColumnField("NUMERIC");
        numericField.suggestSize = 18;
        numericField.supportSize = true;
        numericField.supportDigits = true;
        numericField.supportDefaultValue = true;

        DBColumnField floatField = new DBColumnField("FLOAT");
        floatField.supportDigits = true;
        floatField.supportDefaultValue = true;

        DBColumnField doubleField = new DBColumnField("DOUBLE PRECISION");
        doubleField.supportDigits = true;
        doubleField.supportDefaultValue = true;

        DBColumnField decfloat16Field = new DBColumnField("DECFLOAT(16)");
        decfloat16Field.supportDigits = true;
        decfloat16Field.supportDefaultValue = true;

        DBColumnField decfloat34Field = new DBColumnField("DECFLOAT(34)");
        decfloat34Field.supportDigits = true;
        decfloat34Field.supportDefaultValue = true;

        // ===== 日期时间类型 =====
        DBColumnField dateField = new DBColumnField("DATE");
        dateField.supportDefaultValue = true;

        DBColumnField timeField = new DBColumnField("TIME");
        timeField.supportTimestamp = true;
        timeField.supportDefaultValue = true;

        DBColumnField timestampField = new DBColumnField("TIMESTAMP");
        timestampField.supportTimestamp = true;
        timestampField.supportDefaultValue = true;

        DBColumnField timeTzField = new DBColumnField("TIME WITH TIME ZONE");
        timeTzField.supportTimestamp = true;
        timeTzField.supportDefaultValue = true;

        DBColumnField timestampTzField = new DBColumnField("TIMESTAMP WITH TIME ZONE");
        timestampTzField.supportTimestamp = true;
        timestampTzField.supportDefaultValue = true;

        // ===== 二进制类型 =====
        DBColumnField blobField = new DBColumnField("BLOB");
        blobField.supportBinary = true;
        blobField.supportDefaultValue = true;

        // ===== 布尔类型 =====
        DBColumnField booleanField = new DBColumnField("BOOLEAN");
        booleanField.supportBoolean = true;
        booleanField.supportDefaultValue = true;

        // ===== 注册到列表 =====
        putFiled(integerField);
        putFiled(bigintField);
        putFiled(varcharField);
        putFiled(decimalField);
        putFiled(dateField);
        putFiled(timestampField);
        putFiled(charField);
        putFiled(textBlobField);
        putFiled(blobField);
        putFiled(smallintField);
        putFiled(int128Field);
        putFiled(numericField);
        putFiled(floatField);
        putFiled(doubleField);
        putFiled(timeField);
        putFiled(booleanField);
        putFiled(timeTzField);
        putFiled(timestampTzField);
        putFiled(decfloat16Field);
        putFiled(decfloat34Field);
    }

    /**
     * 放入Filed
     *
     * @param columnField 列字段
     */
    private static void putFiled(DBColumnField columnField) {
        DBColumnFieldManager.putFiled(DBDialect.FIREBIRD, columnField);
    }

    /**
     * 获取默认值值
     *
     * @param type 类型
     * @return 处理结果
     */
    public static Object defaultValue(String type) {
        if (DBColumnFieldManager.supportDefaultValue(DBDialect.FIREBIRD, type)) {
            if (DBColumnFieldManager.supportDigits(DBDialect.FIREBIRD, type)) {
                return 0.0;
            }
            if (DBColumnFieldManager.supportInteger(DBDialect.FIREBIRD, type)) {
                return 0;
            }
            if (DBColumnFieldManager.supportString(DBDialect.FIREBIRD, type)) {
                return "";
            }
            if (DBColumnFieldManager.supportJson(DBDialect.FIREBIRD, type)) {
                return "{'a':1}";
            }
            if (DBColumnFieldManager.supportBinary(DBDialect.FIREBIRD, type)) {
                return new byte[]{};
            }
        }
        return null;
    }
}