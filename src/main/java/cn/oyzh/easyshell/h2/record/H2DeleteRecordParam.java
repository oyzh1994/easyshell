package cn.oyzh.easyshell.h2.record;

import cn.oyzh.easyshell.db.param.ShellRecordDeleteParam;

/**
 * H2删除记录参数
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class H2DeleteRecordParam extends ShellRecordDeleteParam<H2RecordPrimaryKey> {

    /**
     * 构造删除参数
     */
    public H2DeleteRecordParam() {
        this.setDbName("main");
    }
}
