package cn.oyzh.easyshell.util;

import cn.oyzh.common.system.SystemUtil;

/**
 * 内存模式应用工具。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellMemoryUtil {

    private ShellMemoryUtil() {
    }

    /**
     * 标准内存模式：不做内存页卸载，仅保留原有定期 GC
     */
    public static final int STANDARD_MODE = 0;

    /**
     * 压缩模式：尽量不走交换，只做内存压缩与冷页失活
     */
    public static final int COMPRESSION_MODE = 1;

    /**
     * 压缩+交换模式：定期将冷页卸载到系统内存压缩池或交换区
     */
    public static final int COMPRESSION_SWAP_MODE = 2;

    /**
     * 按模式索引获取 Tooltip 说明文案（纯文案映射，不加载 JavaFX 控件类）。
     *
     * @param index 模式索引（0 标准，1 压缩，2 压缩+交换）
     * @return 模式说明
     */
    public static String tipForIndex(int index) {
        if (index == STANDARD_MODE) {
            return ShellI18nHelper.memoryModeStandardTip();
        }
        if (index == COMPRESSION_MODE) {
            return ShellI18nHelper.memoryModeCompressionTip();
        }
        return ShellI18nHelper.memoryModeCompressionSwapTip();
    }

    /**
     * 启动时按持久化配置应用内存模式：标准不启动页卸载，压缩+交换走定期卸载，压缩走温和标冷/压缩。
     * 方案实际执行不可用时由 SystemUtil 打印警告、取消定期任务并回退到标准模式。
     *
     * @param memoryMode 内存模式
     * @param interval   定期卸载间隔
     * @param delay      延迟时间
     */
    public static void applyOnStartup(int memoryMode, int interval, int delay) {
        SystemUtil.stopTrimWorkingSetInterval();
        if (memoryMode == STANDARD_MODE) {
            return;
        }
        if (memoryMode == COMPRESSION_MODE) {
            SystemUtil.trimWorkingSetColdInterval(interval, delay);
            return;
        }
        SystemUtil.trimWorkingSetInterval(interval, delay);
    }
}
