package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * 驱动管理页的类型过滤选项：JDBC 驱动与协议驱动。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public enum ShellDriverTypeFilter {

    /**
     * 全部类型。
     */
    ALL,
    /**
     * 仅 JDBC 驱动。
     */
    JDBC,
    /**
     * 仅协议驱动。
     */
    PROTOCOL;

    /**
     * 是否匹配该驱动行。
     *
     * @param item 驱动行
     * @return 匹配返回 true
     */
    public boolean matches(ShellDriverItem item) {
        if (this == ALL) {
            return true;
        }
        if (item == null) {
            return false;
        }
        return this == JDBC ? !item.isProtocol() : item.isProtocol();
    }

    @Override
    public String toString() {
        return switch (this) {
            case ALL -> ShellI18nHelper.driverTypeFilter("all");
            case JDBC -> ShellI18nHelper.driverTypeFilter("jdbc");
            case PROTOCOL -> ShellI18nHelper.driverTypeFilter("protocol");
        };
    }
}
