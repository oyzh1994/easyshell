package cn.oyzh.easyshell.util.oceanbase;

import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;

/**
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOceanbaseColumnUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellOceanbaseColumnUtil() {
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

        DBColumnField charField = new DBColumnField("CHAR");
        charField.suggestSize = 255;
        charField.supportSize = true;
        charField.supportString = true;
        charField.supportKeySize = true;
        charField.supportCharset = true;
        charField.supportDefaultValue = true;

        DBColumnField varcharField = new DBColumnField("VARCHAR");
        varcharField.suggestSize = 255;
        varcharField.supportSize = true;
        varcharField.supportString = true;
        varcharField.supportCharset = true;
        varcharField.supportKeySize = true;
        varcharField.supportDefaultValue = true;

        DBColumnField intField = new DBColumnField("INT");
        intField.suggestSize = 11;
        intField.supportSize = true;
        intField.supportInteger = true;
        intField.supportUnsigned = true;
        intField.supportZeroFill = true;
        intField.supportDefaultValue = true;
        intField.supportAutoIncrement = true;

        DBColumnField bigintFiled = new DBColumnField("BIGINT");
        bigintFiled.suggestSize = 20;
        bigintFiled.supportSize = true;
        bigintFiled.supportInteger = true;
        bigintFiled.supportUnsigned = true;
        bigintFiled.supportZeroFill = true;
        bigintFiled.supportDefaultValue = true;
        bigintFiled.supportAutoIncrement = true;

        DBColumnField mediumintField = new DBColumnField("MEDIUMINT");
        mediumintField.suggestSize = 10;
        mediumintField.supportSize = true;
        mediumintField.supportInteger = true;
        mediumintField.supportUnsigned = true;
        mediumintField.supportZeroFill = true;
        mediumintField.supportDefaultValue = true;
        mediumintField.supportAutoIncrement = true;

        DBColumnField tinyintField = new DBColumnField("TINYINT");
        tinyintField.suggestSize = 4;
        tinyintField.supportSize = true;
        tinyintField.supportInteger = true;
        tinyintField.supportUnsigned = true;
        tinyintField.supportZeroFill = true;
        tinyintField.supportDefaultValue = true;
        tinyintField.supportAutoIncrement = true;

        DBColumnField smallintFiled = new DBColumnField("SMALLINT");
        smallintFiled.suggestSize = 6;
        smallintFiled.supportSize = true;
        smallintFiled.supportInteger = true;
        smallintFiled.supportUnsigned = true;
        smallintFiled.supportZeroFill = true;
        smallintFiled.supportDefaultValue = true;
        smallintFiled.supportAutoIncrement = true;

        DBColumnField integerField = new DBColumnField("INTEGER");
        integerField.suggestSize = 11;
        integerField.supportSize = true;
        integerField.supportInteger = true;
        integerField.supportZeroFill = true;
        integerField.supportDefaultValue = true;
        integerField.supportAutoIncrement = true;

        DBColumnField datetimeField = new DBColumnField("DATETIME");
        datetimeField.suggestSize = 6;
        datetimeField.supportTimestamp = true;
        datetimeField.supportDefaultValue = true;

        DBColumnField timestampField = new DBColumnField("TIMESTAMP");
        timestampField.suggestSize = 6;
        timestampField.supportTimestamp = true;
        timestampField.supportDefaultValue = true;

        DBColumnField dateField = new DBColumnField("DATE");
        dateField.supportDefaultValue = true;

        DBColumnField yearField = new DBColumnField("YEAR");
        yearField.suggestSize = 4;
        yearField.supportDefaultValue = true;

        DBColumnField timeField = new DBColumnField("TIME");
        timeField.suggestSize = 6;
        timeField.supportDefaultValue = true;

        DBColumnField textField = new DBColumnField("TEXT");
        textField.supportCharset = true;
        textField.supportText = true;
        textField.supportString = true;
        textField.supportKeySize = true;

        DBColumnField mediumtextField = new DBColumnField("MEDIUMTEXT");
        mediumtextField.supportText = true;
        mediumtextField.supportString = true;
        mediumtextField.supportKeySize = true;
        mediumtextField.supportCharset = true;

        DBColumnField longtextField = new DBColumnField("LONGTEXT");
        longtextField.supportText = true;
        longtextField.supportString = true;
        longtextField.supportKeySize = true;
        longtextField.supportCharset = true;

        DBColumnField tinytextFiled = new DBColumnField("TINYTEXT");
        tinytextFiled.supportText = true;
        tinytextFiled.supportString = true;
        tinytextFiled.supportKeySize = true;
        tinytextFiled.supportCharset = true;

        DBColumnField floatField = new DBColumnField("FLOAT");
        floatField.suggestSize = 11;
        floatField.supportSize = true;
        floatField.supportDigits = true;
        floatField.supportUnsigned = true;
        floatField.supportZeroFill = true;
        floatField.supportDefaultValue = true;
        floatField.supportAutoIncrement = true;

        DBColumnField doubleField = new DBColumnField("DOUBLE");
        doubleField.supportSize = true;
        doubleField.suggestSize = 20;
        doubleField.supportDigits = true;
        doubleField.supportUnsigned = true;
        doubleField.supportZeroFill = true;
        doubleField.supportDefaultValue = true;
        doubleField.supportAutoIncrement = true;

        DBColumnField decimalField = new DBColumnField("DECIMAL");
        decimalField.suggestSize = 20;
        decimalField.supportSize = true;
        decimalField.supportDigits = true;
        decimalField.supportZeroFill = true;
        decimalField.supportUnsigned = true;
        decimalField.supportDefaultValue = true;
        decimalField.supportAutoIncrement = true;

        DBColumnField bitFiled = new DBColumnField("BIT");
        bitFiled.minValue = 0L;
        bitFiled.maxValue = 1L;
        bitFiled.suggestSize = 1;
        bitFiled.supportBit = true;
        bitFiled.supportSize = true;

        DBColumnField jsonField = new DBColumnField("JSON");
        // jsonField.supportSize = true;
        jsonField.supportJson = true;

        DBColumnField booleanField = new DBColumnField("BOOLEAN");
        booleanField.supportBoolean = true;
        booleanField.supportDefaultValue = true;

        DBColumnField boolField = new DBColumnField("BOOL");
        boolField.supportBoolean = true;
        boolField.supportDefaultValue = true;

        DBColumnField enumField = new DBColumnField("ENUM");
        enumField.supportEnum = true;
        enumField.supportValue = true;
        enumField.supportCharset = true;
        enumField.supportDefaultValue = true;

        DBColumnField setField = new DBColumnField("SET");
        setField.supportEnum = true;
        setField.supportValue = true;
        setField.supportDefaultValue = true;

        DBColumnField binaryField = new DBColumnField("BINARY");
        binaryField.suggestSize = 255;
        binaryField.supportSize = true;
        binaryField.supportBinary = true;
        binaryField.supportDefaultValue = true;

        DBColumnField varbinaryField = new DBColumnField("VARBINARY");
        varbinaryField.suggestSize = 65535;
        varbinaryField.supportSize = true;
        varbinaryField.supportBinary = true;
        varbinaryField.supportDefaultValue = true;

        DBColumnField blobField = new DBColumnField("BLOB");
        blobField.supportBinary = true;
        blobField.supportDefaultValue = true;

        DBColumnField longblobField = new DBColumnField("LONGBLOB");
        longblobField.supportBinary = true;
        longblobField.supportDefaultValue = true;

        DBColumnField tinyblobField = new DBColumnField("TINYBLOB");
        tinyblobField.supportBinary = true;
        tinyblobField.supportDefaultValue = true;

        DBColumnField mediumblobField = new DBColumnField("MEDIUMBLOB");
        mediumblobField.supportBinary = true;
        mediumblobField.supportDefaultValue = true;

        DBColumnField geometryField = new DBColumnField("GEOMETRY");
        geometryField.exampleValue = "POINT(0 0)";
        geometryField.supportGeometry = true;

        DBColumnField pointField = new DBColumnField("POINT");
        pointField.exampleValue = "POINT(0 0)";
        pointField.supportGeometry = true;

        DBColumnField multipointField = new DBColumnField("MULTIPOINT");
        multipointField.exampleValue = "MULTIPOINT((0 0), (1 1))";
        multipointField.supportGeometry = true;

        DBColumnField polygonField = new DBColumnField("POLYGON");
        polygonField.exampleValue = "POLYGON((0 0,5 0,5 5,0 5,0 0))";
        polygonField.supportGeometry = true;

        DBColumnField multipolygonField = new DBColumnField("MULTIPOLYGON");
        multipolygonField.exampleValue = "MULTIPOLYGON(((0 0,5 0,5 5,0 5,0 0)), ((0 0,10 0,10 10,0 10,0 0)))";
        multipolygonField.supportGeometry = true;

        DBColumnField linestringField = new DBColumnField("LINESTRING");
        linestringField.exampleValue = "LINESTRING(0 0,1 1,2 2)";
        linestringField.supportGeometry = true;

        DBColumnField multilinestringField = new DBColumnField("MULTILINESTRING");
        multilinestringField.exampleValue = "MULTILINESTRING((0 0,1 1,2 2), (3 3,4 4,5 5))";
        multilinestringField.supportGeometry = true;

        DBColumnField geometrycollectionField = new DBColumnField("GEOMETRYCOLLECTION");
        geometrycollectionField.alias = "GEOMCOLLECTION";
        geometrycollectionField.exampleValue = "GEOMETRYCOLLECTION(POINT(0 0),LINESTRING(0 0,1 1,2 2),POLYGON((5 5, 6 5, 6 6, 5 6, 5 5)))";
        geometrycollectionField.supportGeometry = true;

        // 常用类型优先
        putFiled(intField);
        putFiled(bigintFiled);
        putFiled(varcharField);
        putFiled(charField);
        putFiled(decimalField);
        putFiled(bitFiled);
        putFiled(datetimeField);
        putFiled(dateField);
        putFiled(timestampField);
        putFiled(tinyintField);
        putFiled(smallintFiled);
        putFiled(textField);
        putFiled(doubleField);
        putFiled(floatField);
        putFiled(booleanField);
        putFiled(jsonField);
        putFiled(boolField);

        // 其他常用类型
        putFiled(mediumintField);
        putFiled(integerField);
        putFiled(timeField);
        putFiled(yearField);
        putFiled(longtextField);
        putFiled(tinytextFiled);
        putFiled(mediumtextField);

        // 集合
        putFiled(enumField);
        putFiled(setField);

        // 二进制
        putFiled(binaryField);
        putFiled(varbinaryField);
        putFiled(blobField);
        putFiled(longblobField);
        putFiled(mediumblobField);
        putFiled(tinyblobField);

        // 空间
        putFiled(geometryField);
        putFiled(pointField);
        putFiled(multipointField);
        putFiled(polygonField);
        putFiled(multipolygonField);
        putFiled(linestringField);
        putFiled(multilinestringField);
        putFiled(geometrycollectionField);
    }

    /**
     * 放入Filed
     *
     * @param columnField 列字段
     */
    private static void putFiled(DBColumnField columnField) {
        DBColumnFieldManager.putFiled(DBDialect.OCEANBASE, columnField);
    }

    /**
     * 判断是否为Polygon类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    public static boolean isPolygonType(String type) {
        return "POLYGON".equalsIgnoreCase(type);
    }

    /**
     * 判断是否为MultiPolygon类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    public static boolean isMultiPolygonType(String type) {
        return "MULTIPOLYGON".equalsIgnoreCase(type);
    }

    /**
     * 判断是否为点类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    public static boolean isPointType(String type) {
        return "Point".equalsIgnoreCase(type);
    }

    /**
     * 判断是否为Multi点类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    public static boolean isMultiPointType(String type) {
        return "MultiPoint".equalsIgnoreCase(type);
    }

    /**
     * 判断是否为行字符串类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    public static boolean isLineStringType(String type) {
        return "LineString".equalsIgnoreCase(type);
    }

    /**
     * 判断是否为Multi行字符串类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    public static boolean isMultiLineStringType(String type) {
        return "MultiLineString".equalsIgnoreCase(type);
    }

    /**
     * 判断是否为GeomCollection类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    public static boolean isGeomCollectionType(String type) {
        return "GeomCollection".equalsIgnoreCase(type);
    }

    /**
     * 获取默认值值
     *
     * @param type 类型
     * @return 处理结果
     */
    public static Object defaultValue(String type) {
        if (DBColumnFieldManager.supportDefaultValue(DBDialect.OCEANBASE, type)) {
            if (DBColumnFieldManager.supportDigits(DBDialect.OCEANBASE, type)) {
                return 0.0;
            }
            if (DBColumnFieldManager.supportInteger(DBDialect.OCEANBASE, type)) {
                return 0;
            }
            if (DBColumnFieldManager.supportString(DBDialect.OCEANBASE, type)) {
                return "";
            }
            if (DBColumnFieldManager.supportJson(DBDialect.OCEANBASE, type)) {
                return "{'a':1}";
            }
            if (DBColumnFieldManager.supportBinary(DBDialect.OCEANBASE, type)) {
                return new byte[]{};
            }
        }
        return null;
    }
}
