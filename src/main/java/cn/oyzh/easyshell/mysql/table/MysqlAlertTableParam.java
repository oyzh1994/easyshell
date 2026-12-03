package cn.oyzh.easyshell.mysql.table;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.mysql.column.MysqlColumns;
import cn.oyzh.easyshell.mysql.check.MysqlCheck;
import cn.oyzh.easyshell.mysql.index.MysqlIndex;
import cn.oyzh.easyshell.mysql.trigger.MysqlTrigger;
import cn.oyzh.easyshell.mysql.foreignKey.MysqlForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * MySQL修改表参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlAlertTableParam extends ShellTableAlertParam<MysqlTable, MysqlColumn, MysqlColumns, MysqlCheck, DBObjects<MysqlCheck>, MysqlIndex, DBObjects<MysqlIndex>, MysqlTrigger, DBObjects<MysqlTrigger>, MysqlForeignKey, DBObjects<MysqlForeignKey>> {
    /**
     * 构造参数
     *
     * @param table 表
     */
    public MysqlAlertTableParam(MysqlTable table) {
        super(table);
    }

}
