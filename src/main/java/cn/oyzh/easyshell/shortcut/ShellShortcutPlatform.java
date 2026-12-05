package cn.oyzh.easyshell.shortcut;

import cn.oyzh.common.system.OSUtil;

/**
 * Platforms with independent built-in shortcut defaults.
 *
 * @author oyzh
 * @since 2026-11-10
 */
public enum ShellShortcutPlatform {

    MACOS("macos"),

    WINDOWS_LINUX("windows-linux");

    private final String id;

    /**
     * 构造ShellShortcutPlatform实例
     *
     * @param id 标识
     */
    ShellShortcutPlatform(String id) {
        this.id = id;
    }

    /**
     * 获取标识
     *
     * @return 结果字符串
     */
    public String id() {
        return this.id;
    }

    /**
     * 获取当前
     *
     * @return 处理结果
     */
    public static ShellShortcutPlatform current() {
        return OSUtil.isMacOS() ? MACOS : WINDOWS_LINUX;
    }

    /**
     * 从标识
     *
     * @param id 标识
     * @return 处理结果
     */
    public static ShellShortcutPlatform fromId(String id) {
        if (MACOS.id.equalsIgnoreCase(id)) {
            return MACOS;
        }
        return WINDOWS_LINUX;
    }
}
