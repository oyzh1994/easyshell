package cn.oyzh.easyshell.mariadb.table;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.easyshell.mariadb.column.MariadbColumn;
import cn.oyzh.easyshell.mariadb.column.MariadbColumns;
import cn.oyzh.easyshell.mariadb.check.MariadbCheck;
import cn.oyzh.easyshell.mariadb.index.MariadbIndex;
import cn.oyzh.easyshell.mariadb.trigger.MariadbTrigger;
import cn.oyzh.easyshell.mariadb.foreignKey.MariadbForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * MariaDB修改表参数
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class MariadbAlertTableParam extends ShellTableAlertParam<MariadbTable, MariadbColumn, MariadbColumns, MariadbCheck, DBObjects<MariadbCheck>, MariadbIndex, DBObjects<MariadbIndex>, MariadbTrigger, DBObjects<MariadbTrigger>, MariadbForeignKey, DBObjects<MariadbForeignKey>> {
    /**
     * 构造参数
     *
     * @param table 表
     */
    public MariadbAlertTableParam(MariadbTable table) {
        super(table);
    }

}
