package cn.oyzh.easyshell.oracle.table;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.oracle.column.OracleColumns;
import cn.oyzh.easyshell.oracle.check.OracleCheck;
import cn.oyzh.easyshell.oracle.index.OracleIndex;
import cn.oyzh.easyshell.oracle.trigger.OracleTrigger;
import cn.oyzh.easyshell.oracle.foreignKey.OracleForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * Oracle修改表参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleAlertTableParam extends ShellTableAlertParam<OracleTable, OracleColumn, OracleColumns, OracleCheck, DBObjects<OracleCheck>, OracleIndex, DBObjects<OracleIndex>, OracleTrigger, DBObjects<OracleTrigger>, OracleForeignKey, DBObjects<OracleForeignKey>> {
    /**
     * 构造参数
     *
     * @param table 表
     */
    public OracleAlertTableParam(OracleTable table) {
        super(table);
    }

}
