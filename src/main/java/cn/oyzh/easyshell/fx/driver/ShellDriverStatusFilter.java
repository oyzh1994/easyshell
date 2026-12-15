package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * 驱动管理页的状态过滤选项：已安装 / 未安装 / 需升级 / 失效。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public enum ShellDriverStatusFilter {

    /**
     * 全部状态。
     */
    ALL,
    /**
     * 已安装且版本一致。
     */
    INSTALLED,
    /**
     * 未安装。
     */
    MISSING,
    /**
     * 已安装但需要升级。
     */
    UPGRADE,
    /**
     * 有安装记录但驱动文件缺失、损坏，处于失效状态。
     */
    INVALID;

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
        return switch (this) {
            case INSTALLED -> item.getStatus() == ShellDriverItem.Status.INSTALLED;
            case MISSING -> item.getStatus() == ShellDriverItem.Status.MISSING;
            case UPGRADE -> item.getStatus() == ShellDriverItem.Status.UPGRADE;
            case INVALID -> item.getStatus() == ShellDriverItem.Status.INVALID;
            default -> false;
        };
    }

    @Override
    public String toString() {
        return switch (this) {
            case ALL -> ShellI18nHelper.driverStatusFilter("all");
            case INSTALLED -> ShellI18nHelper.driverStatus("installed");
            case MISSING -> ShellI18nHelper.driverStatus("missing");
            case UPGRADE -> ShellI18nHelper.driverStatus("upgrade");
            case INVALID -> ShellI18nHelper.driverStatus("invalid");
        };
    }
}
