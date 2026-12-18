package cn.oyzh.easyshell.ipmi;

/**
 * 多主机批量操作类型。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public enum IpmiBatchAction {

    /**
     * 刷新状态（读取设备信息、机箱电源状态与传感器异常数）
     */
    REFRESH_STATUS(false),

    /**
     * 开机
     */
    POWER_ON(true),

    /**
     * 软关机
     */
    SOFT_SHUTDOWN(true),

    /**
     * 关机（断电）
     */
    POWER_OFF(true),

    /**
     * 重启（电源循环）
     */
    POWER_CYCLE(true),

    /**
     * 强制重启（硬复位）
     */
    HARD_RESET(true);

    /**
     * 是否为电源操作（需二次确认）
     */
    private final boolean powerAction;

    /**
     * 构造批量操作类型
     *
     * @param powerAction 是否电源操作
     */
    IpmiBatchAction(boolean powerAction) {
        this.powerAction = powerAction;
    }

    /**
     * 是否为电源操作
     *
     * @return 电源操作返回 true
     */
    public boolean isPowerAction() {
        return this.powerAction;
    }
}
