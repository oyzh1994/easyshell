package cn.oyzh.easyshell.event.db.view;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库视图已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBViewDroppedEvent extends Event<ShellDBViewTreeItem<?, ?, ?, ?>> {
    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String viewName() {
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
