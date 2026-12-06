package cn.oyzh.easyshell.event.db.event;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBEvent;
import cn.oyzh.fx.db.DBName;

/**
 * 数据库事件设计事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBEventDesignEvent extends Event<DBEvent> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 获取事件名称
     *
     * @return 事件名称
     */
    public String eventName() {
        return this.data() == null ? null : this.data().getName();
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
