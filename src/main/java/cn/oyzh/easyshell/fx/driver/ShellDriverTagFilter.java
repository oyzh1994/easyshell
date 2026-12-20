package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * 驱动管理页的标签过滤选项：全部标签 / 标准标签 / 兼容标签。
 *
 * <p>标签是驱动清单里的声明标记。标准（{@code standard}）表示原生级别支持的专属驱动，
 * 兼容（{@code compat}）表示用通用 JDBC 兼容协议接入的驱动；每个驱动要么标准、要么
 * 兼容，只有一个标签。</p>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public enum ShellDriverTagFilter {

    /**
     * 全部标签。
     */
    ALL,
    /**
     * 仅标准标签（standard，原生级别支持）。
     */
    STANDARD,
    /**
     * 仅兼容标签（compat）。
     */
    COMPAT;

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
        String expected = switch (this) {
            case STANDARD -> ShellJdbcHelper.TAG_STANDARD;
            case COMPAT -> ShellJdbcHelper.TAG_COMPAT;
            default -> null;
        };
        if (expected == null) {
            return true;
        }
        return item.getTagIds().stream()
                .anyMatch(tag -> expected.equalsIgnoreCase(tag));
    }

    @Override
    public String toString() {
        return switch (this) {
            case ALL -> ShellI18nHelper.driverTagFilter("all");
            case STANDARD -> ShellI18nHelper.driverTagFilter(ShellJdbcHelper.TAG_STANDARD);
            case COMPAT -> ShellI18nHelper.driverTagFilter(ShellJdbcHelper.TAG_COMPAT);
        };
    }
}
