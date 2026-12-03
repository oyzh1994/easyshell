package cn.oyzh.easyshell.sqlserver.table;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumns;
import cn.oyzh.easyshell.sqlserver.check.SqlServerCheck;
import cn.oyzh.easyshell.sqlserver.index.SqlServerIndex;
import cn.oyzh.easyshell.sqlserver.trigger.SqlServerTrigger;
import cn.oyzh.easyshell.sqlserver.foreignKey.SqlServerForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * SqlServer修改表参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerAlertTableParam extends ShellTableAlertParam<SqlServerTable, SqlServerColumn, SqlServerColumns, SqlServerCheck, DBObjects<SqlServerCheck>, SqlServerIndex, DBObjects<SqlServerIndex>, SqlServerTrigger, DBObjects<SqlServerTrigger>, SqlServerForeignKey, DBObjects<SqlServerForeignKey>> {
    /**
     * 构造参数
     *
     * @param table 表
     */
    public SqlServerAlertTableParam(SqlServerTable table) {
        super(table);
    }

}
