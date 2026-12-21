package cn.oyzh.easyshell.background;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * 主窗口背景图片填充模式。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public enum ShellBackgroundFillMode {

    /**
     * 拉伸：不保持比例，直接铺满窗口
     */
    STRETCH("stretch"),

    /**
     * 适合：保持比例完整显示，窗口多余部分留白（默认）
     */
    FIT("fit"),

    /**
     * 居中：按图片原始像素尺寸居中显示，超出窗口部分裁剪
     */
    CENTER("center"),

    /**
     * 平铺：按图片原始像素尺寸重复平铺铺满窗口
     */
    TILE("tile");

    /**
     * 默认填充模式：适合
     */
    public static final String DEFAULT_ID = "fit";

    private final String id;

    ShellBackgroundFillMode(String id) {
        this.id = id;
    }

    /**
     * 获取填充模式标识
     *
     * @return 填充模式标识
     */
    public String id() {
        return this.id;
    }

    /**
     * 获取填充模式显示名称
     *
     * @return 显示名称
     */
    public String displayName() {
        return switch (this) {
            case STRETCH -> ShellI18nHelper.backgroundFillStretch();
            case CENTER -> ShellI18nHelper.backgroundFillCenter();
            case TILE -> ShellI18nHelper.backgroundFillTile();
            default -> ShellI18nHelper.backgroundFillFit();
        };
    }

    /**
     * 解析填充模式，空或未知值回退到默认模式（适合）
     *
     * @param id 填充模式标识
     * @return 填充模式
     */
    public static ShellBackgroundFillMode of(String id) {
        if (StringUtil.isNotBlank(id)) {
            for (ShellBackgroundFillMode mode : values()) {
                if (mode.id.equalsIgnoreCase(id)) {
                    return mode;
                }
            }
        }
        return FIT;
    }
}
