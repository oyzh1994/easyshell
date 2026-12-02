package cn.oyzh.easyshell.sqlite.view;

import cn.oyzh.easyshell.db.param.ShellViewAlertParam;

/**
 * SQLite 修改视图参数。
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class SQLiteAlertViewParam extends ShellViewAlertParam<SQLiteView> {

    /**
     * 构造修改参数
     */
    public SQLiteAlertViewParam() {
        this.setDbName("main");
    }

    /**
     * 构造修改参数
     *
     * @param view 视图
     */
    public SQLiteAlertViewParam(SQLiteView view) {
        super(view);
        this.setDbName("main");
    }
}
