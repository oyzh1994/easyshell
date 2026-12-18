package cn.oyzh.easyshell.ipmi;

import java.util.Locale;

/**
 * BMC 看门狗状态（Get Watchdog Timer，App 0x06/0x25）。
 *
 * <p>响应布局（IPMI 2.0 §22.25）：</p>
 * <ul>
 *     <li>byte0：bits 0-2 定时器用途；bit6 运行标志；bit7 禁止记录日志标志</li>
 *     <li>byte1：bits 0-2 超时动作；bits 4-6 预超时中断类型</li>
 *     <li>byte2：预超时中断间隔（秒）</li>
 *     <li>byte3：定时器用途过期标志位</li>
 *     <li>byte4-5：初始倒计时（小端，单位 100ms）</li>
 *     <li>byte6-7：当前剩余倒计时（小端，单位 100ms，部分实现如 ipmi_sim 只返回 6 字节）</li>
 * </ul>
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class IpmiWatchdog {

    /**
     * 定时器用途：BIOS FRB2
     */
    public static final int USE_BIOS_FRB2 = 1;

    /**
     * 定时器用途：BIOS POST
     */
    public static final int USE_BIOS_POST = 2;

    /**
     * 定时器用途：OS Load
     */
    public static final int USE_OS_LOAD = 3;

    /**
     * 定时器用途：SMS/OS
     */
    public static final int USE_SMS_OS = 4;

    /**
     * 定时器用途：OEM
     */
    public static final int USE_OEM = 5;

    /**
     * Timer Use 字节的运行标志位（bit6）：Set Watchdog 时置位启动计时器，停止时不置位
     */
    public static final int USE_FLAG_RUNNING = 0x40;

    /**
     * 超时动作：无动作
     */
    public static final int ACTION_NONE = 0;

    /**
     * 超时动作：硬复位
     */
    public static final int ACTION_HARD_RESET = 1;

    /**
     * 超时动作：下电
     */
    public static final int ACTION_POWER_DOWN = 2;

    /**
     * 超时动作：电源循环
     */
    public static final int ACTION_POWER_CYCLE = 3;

    /**
     * 预超时中断：无
     */
    public static final int PRE_NONE = 0;

    /**
     * 预超时中断：SMI
     */
    public static final int PRE_SMI = 1;

    /**
     * 预超时中断：NMI/诊断中断
     */
    public static final int PRE_NMI = 2;

    /**
     * 预超时中断：消息
     */
    public static final int PRE_MESSAGING = 3;

    /**
     * 原始用途/运行标志字节
     */
    private final int useFlags;

    /**
     * 原始动作/中断字节
     */
    private final int actionFlags;

    /**
     * 预超时中断间隔（秒）
     */
    private final int preTimeoutInterval;

    /**
     * 过期标志位图
     */
    private final int expirationFlags;

    /**
     * 初始倒计时（秒）
     */
    private final double initialCountdownSeconds;

    /**
     * 当前剩余倒计时（秒）
     */
    private final double presentCountdownSeconds;

    /**
     * 是否正在运行
     */
    private final boolean running;

    /**
     * 构造看门狗状态
     *
     * @param useFlags                用途/运行标志
     * @param actionFlags             动作/中断标志
     * @param preTimeoutInterval      预超时间隔
     * @param expirationFlags         过期标志
     * @param initialCountdownSeconds 初始倒计时
     * @param presentCountdownSeconds 当前剩余倒计时
     * @param running                 是否运行
     */
    public IpmiWatchdog(int useFlags, int actionFlags, int preTimeoutInterval, int expirationFlags,
                        double initialCountdownSeconds, double presentCountdownSeconds, boolean running) {
        this.useFlags = useFlags & 0xFF;
        this.actionFlags = actionFlags & 0xFF;
        this.preTimeoutInterval = preTimeoutInterval & 0xFF;
        this.expirationFlags = expirationFlags & 0xFF;
        this.initialCountdownSeconds = Math.max(0, initialCountdownSeconds);
        this.presentCountdownSeconds = Math.max(0, presentCountdownSeconds);
        this.running = running;
    }

    /**
     * 解析 Get Watchdog Timer 响应数据
     *
     * @param data 响应数据
     * @return 看门狗状态，数据不足返回 null
     */
    public static IpmiWatchdog parse(byte[] data) {
        if (data == null || data.length < 6) {
            return null;
        }
        int useFlags = data[0] & 0xFF;
        int actionFlags = data[1] & 0xFF;
        int preTimeoutInterval = data[2] & 0xFF;
        int expirationFlags = data[3] & 0xFF;
        double initial = readTenths(data, 4);
        double present = data.length >= 8 ? readTenths(data, 6) : initial;
        // 规范用 byte0 bit6 表示运行中；ipmi_sim 不置该位，以初始倒计时大于 0 作为兼容回退
        boolean running = (useFlags & USE_FLAG_RUNNING) != 0 || initial > 0;
        return new IpmiWatchdog(useFlags, actionFlags, preTimeoutInterval, expirationFlags,
                initial, present, running);
    }

    /**
     * 读取小端 16 位倒计时（100ms 单位）并转换为秒
     *
     * @param data  数据
     * @param index 起始下标
     * @return 秒数
     */
    private static double readTenths(byte[] data, int index) {
        int raw = (data[index] & 0xFF) | ((data[index + 1] & 0xFF) << 8);
        return raw / 10.0;
    }

    /**
     * 获取定时器用途
     *
     * @return 用途代码（1-5）
     */
    public int getTimerUse() {
        return useFlags & 0x07;
    }

    /**
     * 获取定时器用途技术名称
     *
     * @return 名称
     */
    public String getTimerUseName() {
        return switch (getTimerUse()) {
            case USE_BIOS_FRB2 -> "BIOS FRB2";
            case USE_BIOS_POST -> "BIOS/POST";
            case USE_OS_LOAD -> "OS Load";
            case USE_SMS_OS -> "SMS/OS";
            case USE_OEM -> "OEM";
            default -> "Reserved";
        };
    }

    /**
     * 是否记录日志
     *
     * @return 记录日志返回 true（未设置不记录标志）
     */
    public boolean isLogging() {
        return (useFlags & 0x80) == 0;
    }

    /**
     * 是否正在运行
     *
     * @return 运行中返回 true
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * 获取超时动作
     *
     * @return 动作代码（0-3）
     */
    public int getTimeoutAction() {
        return actionFlags & 0x07;
    }

    /**
     * 获取超时动作技术名称
     *
     * @return 名称
     */
    public String getTimeoutActionName() {
        return switch (getTimeoutAction()) {
            case ACTION_NONE -> "No action";
            case ACTION_HARD_RESET -> "Hard reset";
            case ACTION_POWER_DOWN -> "Power down";
            case ACTION_POWER_CYCLE -> "Power cycle";
            default -> "Reserved";
        };
    }

    /**
     * 获取预超时中断类型
     *
     * @return 中断类型代码
     */
    public int getPreTimeoutInterrupt() {
        return (actionFlags >> 4) & 0x07;
    }

    /**
     * 获取预超时中断类型技术名称
     *
     * @return 名称
     */
    public String getPreTimeoutInterruptName() {
        return switch (getPreTimeoutInterrupt()) {
            case PRE_NONE -> "None";
            case PRE_SMI -> "SMI";
            case PRE_NMI -> "NMI/Diagnostic";
            case PRE_MESSAGING -> "Messaging";
            default -> "Reserved";
        };
    }

    /**
     * 获取预超时中断间隔（秒）
     *
     * @return 秒数
     */
    public int getPreTimeoutInterval() {
        return preTimeoutInterval;
    }

    /**
     * 获取过期标志位图
     *
     * @return 位图
     */
    public int getExpirationFlags() {
        return expirationFlags;
    }

    /**
     * 获取初始倒计时（秒）
     *
     * @return 秒数
     */
    public double getInitialCountdownSeconds() {
        return initialCountdownSeconds;
    }

    /**
     * 获取当前剩余倒计时（秒）
     *
     * @return 秒数
     */
    public double getPresentCountdownSeconds() {
        return presentCountdownSeconds;
    }

    /**
     * 格式化状态摘要
     *
     * @return 状态文本
     */
    public String summary() {
        return String.format(Locale.ROOT, "%s, use=%s, action=%s, pre-timeout=%ds, initial=%.1fs, present=%.1fs",
                running ? "Running" : "Stopped", getTimerUseName(), getTimeoutActionName(),
                preTimeoutInterval, initialCountdownSeconds, presentCountdownSeconds);
    }
}
