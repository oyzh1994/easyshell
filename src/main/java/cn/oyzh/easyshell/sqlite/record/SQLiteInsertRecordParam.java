package cn.oyzh.easyshell.sqlite.record;

import cn.oyzh.easyshell.db.param.ShellRecordInsertParam;

/**
 * SQLite新增记录参数
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class SQLiteInsertRecordParam extends ShellRecordInsertParam<SQLiteRecordPrimaryKey> {

    /**
     * 构造插入参数
     */
    public SQLiteInsertRecordParam() {
        this.setDbName("main");
    }
}
