package cn.oyzh.easyshell.event.db.procedure;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.routine.DBRoutineSchema;

/**
 * 数据库存储过程设计事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBProcedureDesignEvent extends Event<DBName> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 获取存储过程名称
     *
     * @return 存储过程名称
     */
    public String procedureName() {
        return this.data() == null ? null : this.data().getName();
    }

    /**
     * 获取具体名称（DB2 重载过程用 SPECIFICNAME 唯一标识）
     *
     * @return 具体名称
     */
    public String specificName() {
        return this.data() instanceof DBRoutineSchema routine ? routine.getSpecificName() : null;
    }

    /**
     * 获取数据库节点
     *
     * @return 数据库节点
     */
    public ShellDBTreeItem<?, ?> getDbItem() {
        return dbItem;
    }

    /**
     * 设置数据库Item
     *
     * @param dbItem 数据库Item
     */
    public void setDbItem(ShellDBTreeItem<?, ?> dbItem) {
        this.dbItem = dbItem;
    }
}
