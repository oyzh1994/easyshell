package cn.oyzh.easyshell.util.influxdb;

import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

/**
 * InfluxDB 字段类型工具。
 * <p>
 * InfluxDB 的列类型固定为 TIMESTAMP（time）、TAG（标签）、FLOAT/INTEGER/UNSIGNED/STRING/BOOLEAN（字段），
 * 类型由写入数据点决定，不能通过 ALTER 修改；这里按真实类型登记字段能力，
 * 数值/布尔/时间列不能被标记为文本类型，否则记录页会退化成文本控件。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellInfluxdbColumnUtil {

    /**
     * InfluxDB 方言是否已初始化
     */
    private static boolean initialized;

    /**
     * 构造ShellInfluxdbColumnUtil实例
     */
    private ShellInfluxdbColumnUtil() {
    }

    /**
     * 注册 InfluxDB 方言的标准类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.INFLUXDB);
    }

    /**
     * 注册 InfluxDB 方言的标准类型能力
     *
     * @param dialect 方言
     */
    private static void register(DBDialect dialect) {
        DBColumnField timestamp = new DBColumnField("TIMESTAMP");
        timestamp.alias = "TIME";
        timestamp.supportTimestamp = true;

        DBColumnField tag = new DBColumnField("TAG");
        tag.supportText = true;
        tag.supportString = true;

        DBColumnField string = new DBColumnField("STRING");
        string.supportText = true;
        string.supportString = true;

        DBColumnField floatType = new DBColumnField("FLOAT");
        floatType.alias = "DOUBLE";
        floatType.supportDigits = true;

        DBColumnField integerType = new DBColumnField("INTEGER");
        integerType.alias = "INT";
        integerType.supportInteger = true;
        integerType.maxValue = Long.MAX_VALUE;
        integerType.minValue = Long.MIN_VALUE;

        DBColumnField unsignedType = new DBColumnField("UNSIGNED");
        unsignedType.supportInteger = true;
        unsignedType.supportBigInteger = true;
        unsignedType.minValue = 0L;

        DBColumnField bool = new DBColumnField("BOOLEAN");
        bool.alias = "BOOL";
        bool.supportBoolean = true;
        bool.supportDefaultValue = true;

        DBColumnFieldManager.putFiled(dialect, timestamp);
        DBColumnFieldManager.putFiled(dialect, tag);
        DBColumnFieldManager.putFiled(dialect, string);
        DBColumnFieldManager.putFiled(dialect, floatType);
        DBColumnFieldManager.putFiled(dialect, integerType);
        DBColumnFieldManager.putFiled(dialect, unsignedType);
        DBColumnFieldManager.putFiled(dialect, bool);
    }

    /**
     * 规范化类型名
     *
     * @param type 类型名
     * @return 规范化后的类型名
     */
    public static String normalizeType(String type) {
        return ShellInfluxdbHelper.normalizeType(type);
    }

    /**
     * 是否时间类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isDateTimeType(String type) {
        return ShellInfluxdbHelper.isDateTimeType(type);
    }

    /**
     * 是否文本类型（TAG/STRING 允许空字符串）
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isTextType(String type) {
        String value = normalizeType(type);
        return "STRING".equals(value) || "TAG".equals(value);
    }

    /**
     * 是否数值类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isNumberType(String type) {
        return ShellInfluxdbHelper.isNumberType(type);
    }

    /**
     * 是否布尔类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isBooleanType(String type) {
        return "BOOLEAN".equals(normalizeType(type));
    }

    /**
     * 是否标签类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isTagType(String type) {
        return ShellInfluxdbHelper.isTagType(type);
    }
}
