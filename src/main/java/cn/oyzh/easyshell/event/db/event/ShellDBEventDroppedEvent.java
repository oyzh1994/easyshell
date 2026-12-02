package cn.oyzh.easyshell.event.db.event;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBEventTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库事件已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBEventDroppedEvent extends Event<ShellDBEventTreeItem<?, ?, ?, ?>> {
    /**
     * 获取事件名称
     *
     * @return 事件名称
     */
    public String eventName() {
        return this.data() == null ? null : this.data().objectName();
    }

    /**
     * 获取数据库节点
     *
     * @return 数据库节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBTreeItem<?, ?> getDbItem() {
        return this.data() == null ? null : ((ShellDBTreeItem) this.data()).scopeItem();
    }
}
