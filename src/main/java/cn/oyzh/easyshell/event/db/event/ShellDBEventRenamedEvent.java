package cn.oyzh.easyshell.event.db.event;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库事件已重命名事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBEventRenamedEvent extends Event<String> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 新事件名称
     */
    private String newEventName;

    public String getNewEventName() {
        return newEventName;
    }

    public void setNewEventName(String newEventName) {
        this.newEventName = newEventName;
    }

    /**
     * 获取事件名称
     *
     * @return 事件名称
     */
    public String eventName() {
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

    public void setDbItem(ShellDBTreeItem<?, ?> dbItem) {
        this.dbItem = dbItem;
    }
}
