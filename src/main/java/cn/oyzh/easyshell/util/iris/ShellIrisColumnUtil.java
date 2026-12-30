package cn.oyzh.easyshell.util.iris;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

/**
 * InterSystems IRIS列类型定义
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisColumnUtil {

    private static boolean initialized;

    private ShellIrisColumnUtil() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        DBColumnField varcharField = new DBColumnField("VARCHAR");
        varcharField.suggestSize = 255;
        varcharField.supportSize = true;
        varcharField.supportString = true;
        varcharField.supportDefaultValue = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, varcharField);
        DBColumnField charField = new DBColumnField("CHAR");
        charField.suggestSize = 255;
        charField.supportSize = true;
        charField.supportString = true;
        charField.supportDefaultValue = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, charField);
        DBColumnField longvarcharField = new DBColumnField("LONGVARCHAR");
        longvarcharField.supportText = true;
        longvarcharField.supportString = true;
        longvarcharField.supportDefaultValue = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, longvarcharField);
        DBColumnField varbinaryField = new DBColumnField("VARBINARY");
        varbinaryField.suggestSize = 255;
        varbinaryField.supportSize = true;
        varbinaryField.supportBinary = true;
        varbinaryField.supportDefaultValue = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, varbinaryField);
        DBColumnField longvarbinaryField = new DBColumnField("LONGVARBINARY");
        longvarbinaryField.supportBinary = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, longvarbinaryField);
        DBColumnField tinyintField = new DBColumnField("TINYINT");
        tinyintField.supportInteger = true;
        tinyintField.supportDefaultValue = true;
        tinyintField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, tinyintField);
        DBColumnField smallintField = new DBColumnField("SMALLINT");
        smallintField.supportInteger = true;
        smallintField.supportDefaultValue = true;
        smallintField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, smallintField);
        DBColumnField integerField = new DBColumnField("INTEGER");
        integerField.supportInteger = true;
        integerField.supportDefaultValue = true;
        integerField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, integerField);
        DBColumnField bigintField = new DBColumnField("BIGINT");
        bigintField.supportInteger = true;
        bigintField.supportDefaultValue = true;
        bigintField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, bigintField);
        DBColumnField numericField = new DBColumnField("NUMERIC");
        numericField.suggestSize = 16;
        numericField.supportSize = true;
        numericField.supportDigits = true;
        numericField.supportDefaultValue = true;
        numericField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, numericField);
        DBColumnField decimalField = new DBColumnField("DECIMAL");
        decimalField.suggestSize = 16;
        decimalField.supportSize = true;
        decimalField.supportDigits = true;
        decimalField.supportDefaultValue = true;
        decimalField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, decimalField);
        DBColumnField doubleField = new DBColumnField("DOUBLE");
        doubleField.supportDigits = true;
        doubleField.supportDefaultValue = true;
        doubleField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, doubleField);
        DBColumnField floatField = new DBColumnField("FLOAT");
        floatField.supportDigits = true;
        floatField.supportDefaultValue = true;
        floatField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, floatField);
        DBColumnField realField = new DBColumnField("REAL");
        realField.supportDigits = true;
        realField.supportDefaultValue = true;
        realField.supportAutoIncrement = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, realField);
        DBColumnField bitField = new DBColumnField("BIT");
        bitField.supportBit = true;
        bitField.supportDefaultValue = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, bitField);
        DBColumnField dateField = new DBColumnField("DATE");
        dateField.supportDefaultValue = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, dateField);
        DBColumnField timeField = new DBColumnField("TIME");
        timeField.supportDefaultValue = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, timeField);
        DBColumnField timestampField = new DBColumnField("TIMESTAMP");
        timestampField.supportTimestamp = true;
        timestampField.supportDefaultValue = true;
        DBColumnFieldManager.putFiled(DBDialect.IRIS, timestampField);
    }

    public static Object defaultValue(String type) {
        init();
        return DBColumnFieldManager.defaultValue(DBDialect.IRIS, type);
    }
}
