package cn.oyzh.easyshell.event.db.function;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBName;

/**
 * 数据库函数变更事件
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBFunctionAlertedEvent extends Event<DBName> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 获取函数对象
     *
     * @return 函数对象
     */
    public DBName function() {
        return this.data();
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
