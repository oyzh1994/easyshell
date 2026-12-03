package cn.oyzh.easyshell.oracle.table;

import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.oracle.column.OracleColumns;
import cn.oyzh.easyshell.oracle.check.OracleCheck;
import cn.oyzh.easyshell.oracle.index.OracleIndex;
import cn.oyzh.easyshell.oracle.trigger.OracleTrigger;
import cn.oyzh.easyshell.oracle.foreignKey.OracleForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * Oracle创建表参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleCreateTableParam extends ShellTableCreateParam<OracleTable, OracleColumn, OracleColumns, OracleCheck, DBObjects<OracleCheck>, OracleIndex, DBObjects<OracleIndex>, OracleTrigger, DBObjects<OracleTrigger>, OracleForeignKey, DBObjects<OracleForeignKey>> {
    /**
     * 构造参数
     *
     * @param table 表
     */
    public OracleCreateTableParam(OracleTable table) {
        super(table);
    }

}
