package cn.oyzh.easyshell.postgresql.table;

import cn.oyzh.easyshell.db.param.ShellTableAlertParam;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumns;
import cn.oyzh.easyshell.postgresql.check.PostgresqlCheck;
import cn.oyzh.easyshell.postgresql.index.PostgresqlIndex;
import cn.oyzh.easyshell.postgresql.trigger.PostgresqlTrigger;
import cn.oyzh.easyshell.postgresql.foreignKey.PostgresqlForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * PostgreSQL修改表参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlAlertTableParam extends ShellTableAlertParam<PostgresqlTable, PostgresqlColumn, PostgresqlColumns, PostgresqlCheck, DBObjects<PostgresqlCheck>, PostgresqlIndex, DBObjects<PostgresqlIndex>, PostgresqlTrigger, DBObjects<PostgresqlTrigger>, PostgresqlForeignKey, DBObjects<PostgresqlForeignKey>> {
}
