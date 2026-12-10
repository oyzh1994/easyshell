package cn.oyzh.easyshell.event.db.function;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBRoutineSchema;

/**
 * 数据库函数设计事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBFunctionDesignEvent extends Event<DBFunction> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String functionName() {
        return this.data() == null ? null : this.data().getName();
    }

    /**
     * 获取具体名称（DB2 重载函数用 SPECIFICNAME 唯一标识）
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
