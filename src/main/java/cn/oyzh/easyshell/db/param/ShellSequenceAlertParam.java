package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.DBName;

/**
 * 序列修改参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellSequenceAlertParam<T extends DBName> extends ShellSequenceCreateParam<T> {

    /**
     * 原序列
     */
    private T originalSequence;

    /**
     * 获取原序列
     *
     * @return 原序列
     */
    public T getOriginalSequence() {
        return this.originalSequence;
    }

    /**
     * 设置原序列
     *
     * @param originalSequence 原序列
     */
    public void setOriginalSequence(T originalSequence) {
        this.originalSequence = originalSequence;
    }
}
