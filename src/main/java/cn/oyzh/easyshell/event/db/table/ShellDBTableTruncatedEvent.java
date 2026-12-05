package cn.oyzh.easyshell.event.db.table;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库表已截断事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBTableTruncatedEvent extends Event<ShellDBTableTreeItem<?, ?, ?, ?>> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.data() == null ? null : this.data().objectName();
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
