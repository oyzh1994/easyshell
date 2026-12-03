package cn.oyzh.easyshell.dameng.record;

import cn.oyzh.fx.db.param.ShellRecordUpdateParam;

/**
 * 达梦更新记录参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengUpdateRecordParam extends ShellRecordUpdateParam<DamengRecordPrimaryKey> {
    /**
     * 构造参数
     *
     * @param dbName 库名称
     * @param schema 模式名称
     */
    public DamengUpdateRecordParam(String dbName, String schema) {
        super(dbName, schema);
    }

}
