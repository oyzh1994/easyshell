package cn.oyzh.easyshell.dameng.table;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.dameng.column.DamengColumns;
import cn.oyzh.easyshell.dameng.check.DamengCheck;
import cn.oyzh.easyshell.dameng.index.DamengIndex;
import cn.oyzh.easyshell.dameng.trigger.DamengTrigger;
import cn.oyzh.easyshell.dameng.foreignKey.DamengForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * 达梦修改表参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DamengAlertTableParam extends ShellTableAlertParam<DamengTable, DamengColumn, DamengColumns, DamengCheck, DBObjects<DamengCheck>, DamengIndex, DBObjects<DamengIndex>, DamengTrigger, DBObjects<DamengTrigger>, DamengForeignKey, DBObjects<DamengForeignKey>> {
    /**
     * 构造参数
     *
     * @param table 表
     */
    public DamengAlertTableParam(DamengTable table) {
        super(table);
    }

}
