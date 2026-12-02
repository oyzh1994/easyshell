package cn.oyzh.easyshell.h2.view;

import cn.oyzh.easyshell.db.param.ShellViewCreateParam;

/**
 * H2 创建视图参数。
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class H2CreateViewParam extends ShellViewCreateParam<H2View> {

    /**
     * 构造创建参数
     */
    public H2CreateViewParam() {
        this.setDbName("main");
    }

    /**
     * 构造创建参数
     *
     * @param view 视图
     */
    public H2CreateViewParam(H2View view) {
        super(view);
        this.setDbName("main");
    }
}
