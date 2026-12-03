package cn.oyzh.easyshell.db2.table;

import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.column.Db2Columns;
import cn.oyzh.easyshell.db2.check.Db2Check;
import cn.oyzh.easyshell.db2.index.Db2Index;
import cn.oyzh.easyshell.db2.trigger.Db2Trigger;
import cn.oyzh.easyshell.db2.foreignKey.Db2ForeignKey;
import cn.oyzh.fx.db.object.DBObjects;

/**
 * Db2创建表参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2CreateTableParam extends ShellTableCreateParam<Db2Table, Db2Column, Db2Columns, Db2Check, DBObjects<Db2Check>, Db2Index, DBObjects<Db2Index>, Db2Trigger, DBObjects<Db2Trigger>, Db2ForeignKey, DBObjects<Db2ForeignKey>> {
    /**
     * 构造参数
     *
     * @param table 表
     */
    public Db2CreateTableParam(Db2Table table) {
        super(table);
    }

}
