package cn.oyzh.easyshell.postgresql.record;

import cn.oyzh.fx.db.param.ShellRecordUpdateParam;

/**
 * PostgreSQL更新记录参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class PostgresqlUpdateRecordParam extends ShellRecordUpdateParam<PostgresqlRecordPrimaryKey> {
    /**
     * 构造参数
     *
     * @param dbName 库名称
     * @param schema 模式名称
     */
    public PostgresqlUpdateRecordParam(String dbName, String schema) {
        super(dbName, schema);
    }

}
