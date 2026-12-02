package cn.oyzh.easyshell.sqlite.view;

import cn.oyzh.easyshell.db.param.ShellViewCreateParam;

/**
 * SQLite 创建视图参数。
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class SQLiteCreateViewParam extends ShellViewCreateParam<SQLiteView> {

    /**
     * 构造创建参数
     */
    public SQLiteCreateViewParam() {
        this.setDbName("main");
    }

    /**
     * 构造创建参数
     *
     * @param view 视图
     */
    public SQLiteCreateViewParam(SQLiteView view) {
        super(view);
        this.setDbName("main");
    }
}
