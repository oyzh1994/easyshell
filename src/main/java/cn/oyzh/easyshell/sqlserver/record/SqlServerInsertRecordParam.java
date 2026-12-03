package cn.oyzh.easyshell.sqlserver.record;

import cn.oyzh.fx.db.param.ShellRecordInsertParam;

/**
 * SqlServer新增记录参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class SqlServerInsertRecordParam extends ShellRecordInsertParam<SqlServerRecordPrimaryKey> {
    /**
     * 构造参数
     *
     * @param dbName 库名称
     * @param schema 模式名称
     */
    public SqlServerInsertRecordParam(String dbName, String schema) {
        super(dbName, schema);
    }

}
