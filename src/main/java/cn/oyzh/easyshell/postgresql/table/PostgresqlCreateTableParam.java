package cn.oyzh.easyshell.postgresql.table;

import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumns;
import cn.oyzh.easyshell.postgresql.check.PostgresqlCheck;
import cn.oyzh.easyshell.postgresql.index.PostgresqlIndex;
import cn.oyzh.easyshell.postgresql.trigger.PostgresqlTrigger;
import cn.oyzh.easyshell.postgresql.foreignKey.PostgresqlForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * PostgreSQL创建表参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class PostgresqlCreateTableParam extends ShellTableCreateParam<PostgresqlTable, PostgresqlColumn, PostgresqlColumns, PostgresqlCheck, DBObjects<PostgresqlCheck>, PostgresqlIndex, DBObjects<PostgresqlIndex>, PostgresqlTrigger, DBObjects<PostgresqlTrigger>, PostgresqlForeignKey, DBObjects<PostgresqlForeignKey>> {
    /**
     * 构造参数
     *
     * @param table 表
     */
    public PostgresqlCreateTableParam(PostgresqlTable table) {
        super(table);
    }

}
