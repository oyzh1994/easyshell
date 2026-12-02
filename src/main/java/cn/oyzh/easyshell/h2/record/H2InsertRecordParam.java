package cn.oyzh.easyshell.h2.record;

import cn.oyzh.easyshell.db.param.ShellRecordInsertParam;

/**
 * H2新增记录参数
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class H2InsertRecordParam extends ShellRecordInsertParam<H2RecordPrimaryKey> {

    /**
     * 构造插入参数
     */
    public H2InsertRecordParam() {
        this.setDbName("main");
    }
}
