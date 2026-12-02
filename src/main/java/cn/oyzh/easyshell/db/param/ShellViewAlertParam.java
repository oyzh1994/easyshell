package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.DBName;

/**
 * 视图修改参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellViewAlertParam<T extends DBName> extends ShellViewCreateParam<T> {

    /**
     * 构造视图修改参数
     */
    public ShellViewAlertParam() {
    }

    /**
     * 构造视图修改参数
     *
     * @param view 视图
     */
    public ShellViewAlertParam(T view) {
        super(view);
    }
}
