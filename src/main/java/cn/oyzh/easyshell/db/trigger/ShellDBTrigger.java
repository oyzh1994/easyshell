package cn.oyzh.easyshell.db.trigger;

import cn.oyzh.fx.db.trigger.DBTrigger;

/**
 * Shell 触发器模型扩展接口。
 * <p>
 * 触发器启用状态不是所有数据库方言都支持实际 DDL，但统一在模型上保留该状态：
 * 支持的方言在保存时生成启用/禁用语句，不支持的方言仅保存界面状态、不生成 SQL。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public interface ShellDBTrigger extends DBTrigger {

    /**
     * 获取当前是否启用
     *
     * @return 是否启用
     */
    boolean isEnabled();

    /**
     * 设置当前是否启用
     *
     * @param enabled 是否启用
     */
    void setEnabled(boolean enabled);

    /**
     * 获取原始是否启用（数据库加载时的状态）
     *
     * @return 原始是否启用
     */
    boolean originalEnabled();

    /**
     * 设置原始是否启用
     *
     * @param enabled 原始是否启用
     */
    void setOriginalEnabled(boolean enabled);

    /**
     * 启用状态是否已变更
     *
     * @return 是否已变更
     */
    default boolean isEnabledChanged() {
        return this.isEnabled() != this.originalEnabled();
    }
}
