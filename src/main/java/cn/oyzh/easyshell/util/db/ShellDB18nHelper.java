package cn.oyzh.easyshell.util.db;

import cn.oyzh.i18n.I18nResourceBundle;

/**
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDB18nHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDB18nHelper() {
    }

    /**
     * 获取表Tip2
     *
     * @return 结果字符串
     */
    public static String tableTip2() {
        return I18nResourceBundle.i18nString("shell.db.table.tip2");
    }

    /**
     * 获取表Tip3
     *
     * @return 结果字符串
     */
    public static String tableTip3() {
        return I18nResourceBundle.i18nString("shell.db.table.tip3");
    }

    /**
     * 获取表Tip4
     *
     * @return 结果字符串
     */
    public static String tableTip4() {
        return I18nResourceBundle.i18nString("shell.db.table.tip4");
    }

}
