package cn.oyzh.easyshell.h2.record;

import cn.oyzh.easyshell.db.param.ShellRecordUpdateParam;

/**
 * H2更新记录参数
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class H2UpdateRecordParam extends ShellRecordUpdateParam<H2RecordPrimaryKey> {

    /**
     * 构造更新参数
     */
    public H2UpdateRecordParam() {
        this.setDbName("main");
    }
}
