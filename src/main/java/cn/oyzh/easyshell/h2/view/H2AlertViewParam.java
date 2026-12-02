package cn.oyzh.easyshell.h2.view;

import cn.oyzh.easyshell.db.param.ShellViewAlertParam;

/**
 * H2 修改视图参数。
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class H2AlertViewParam extends ShellViewAlertParam<H2View> {

    /**
     * 构造修改参数
     */
    public H2AlertViewParam() {
        this.setDbName("main");
    }

    /**
     * 构造修改参数
     *
     * @param view 视图
     */
    public H2AlertViewParam(H2View view) {
        super(view);
        this.setDbName("main");
    }
}
