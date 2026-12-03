package cn.oyzh.easyshell.oracle.record;

import cn.oyzh.fx.db.param.ShellRecordUpdateParam;

/**
 * Oracle更新记录参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleUpdateRecordParam extends ShellRecordUpdateParam<OracleRecordPrimaryKey> {
    /**
     * 构造参数
     *
     * @param dbName 库名称
     * @param schema 模式名称
     */
    public OracleUpdateRecordParam(String dbName, String schema) {
        super(dbName, schema);
    }

}
