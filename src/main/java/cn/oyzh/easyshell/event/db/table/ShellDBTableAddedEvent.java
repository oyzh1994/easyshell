package cn.oyzh.easyshell.event.db.table;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.table.DBTable;

/**
 * 数据库表已新增事件
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBTableAddedEvent extends Event<DBTable> implements ShellDBObjectChangedEvent {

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

    @Override
    public DBDialect getDialect() {
        return this.dbItem == null ? null : this.dbItem.getDialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.TABLE;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.ADDED;
    }
}
