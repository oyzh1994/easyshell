package cn.oyzh.easyshell.sqlite.record;

import cn.oyzh.easyshell.db.param.ShellRecordUpdateParam;

/**
 * SQLite更新记录参数
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class SQLiteUpdateRecordParam extends ShellRecordUpdateParam<SQLiteRecordPrimaryKey> {

    /**
     * 构造更新参数
     */
    public SQLiteUpdateRecordParam() {
        this.setDbName("main");
    }
}
