package cn.oyzh.easyshell.sqlite.record;

import cn.oyzh.easyshell.db.param.ShellRecordDeleteParam;

/**
 * SQLite删除记录参数
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class SQLiteDeleteRecordParam extends ShellRecordDeleteParam<SQLiteRecordPrimaryKey> {

    /**
     * 构造删除参数
     */
    public SQLiteDeleteRecordParam() {
        this.setDbName("main");
    }
}
