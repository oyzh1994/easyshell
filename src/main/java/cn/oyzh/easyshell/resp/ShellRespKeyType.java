package cn.oyzh.easyshell.resp;
import java.util.Locale;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * redis键类型
 *
 * @author oyzh
 * @since 2027-01-01
 */
public enum ShellRespKeyType {
    /**
     * 字符串
     */
    STRING(),
    /**
     * 集合
     */
    SET(),
    /**
     * 有序集合
     */
    ZSET(),
    /**
     * 列表
     */
    LIST(),
    /**
     * 哈希表
     */
    HASH(),
    /**
     * 流
     */
    STREAM(),
    /**
     * json
     */
    JSON(),
    /**
     * 向量集合
     */
    VECTOR();

    /**
     * 获取描述
     *
     * @return 描述
     */
    public String desc() {
        // if (I18nManager.currentLocale() == Locale.SIMPLIFIED_CHINESE) {
        return switch (this) {
            case STRING -> I18nHelper.string();
            case LIST -> I18nHelper.list();
            case SET -> I18nHelper.set1();
            case ZSET -> I18nHelper.zset();
            case HASH -> I18nHelper.hash();
            case STREAM -> I18nHelper.stream();
            case JSON -> I18nHelper.json();
            case VECTOR -> ShellI18nHelper.vector();
        };
        // } else if (I18nManager.currentLocale() == Locale.TRADITIONAL_CHINESE) {
        //     return switch (this) {
        //         case STRING -> "字符串";
        //         case SET -> "集合";
        //         case ZSET -> "有序集合";
        //         case LIST -> "列表";
        //         case HASH -> "哈希表";
        //         case STREAM -> "流";
        //     };
        // } else {
        //     return switch (this) {
        //         case STRING -> "String";
        //         case SET -> "Set";
        //         case ZSET -> "ZSet";
        //         case LIST -> "List";
        //         case HASH -> "Hash";
        //         case STREAM -> "Stream";
        //     };
        // }
    }

    /**
     * 构造方法
     */
    ShellRespKeyType() {
    }

    /**
     * 根据字符串获取键类型
     *
     * @param type 类型字符串
     * @return 键类型
     */
    public static ShellRespKeyType valueOfType(String type) {
        if (StringUtil.isNotBlank(type)) {
            return switch (type.toLowerCase(Locale.ROOT)) {
                case "string", "bitmap", "hyperloglog", "hylog" -> STRING;
                case "set" -> SET;
                case "zset", "geo" -> ZSET;
                case "list" -> LIST;
                case "hash" -> HASH;
                case "stream" -> STREAM;
                case "rejson-rl", "json" -> JSON;
                case "vectorset", "vector" -> VECTOR;
                default -> null;
            };
        }
        return null;
    }

    /**
     * 跟字符串比较
     *
     * @param type 字符串类型
     * @return 结果
     */
    public boolean equalsString(String type) {
        // 原实现只判断「是不是已知类型」，任何已知类型都能匹配，导致按类型筛选键时形同虚设
        return this == valueOfType(type);
    }

    /**
     * 枚举长度
     *
     * @return 长度
     */
    public static int length() {
        return ShellRespKeyType.values().length;
    }
}
