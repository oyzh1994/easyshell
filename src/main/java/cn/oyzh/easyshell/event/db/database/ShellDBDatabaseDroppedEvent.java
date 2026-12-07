package cn.oyzh.easyshell.event.db.database;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库已删除事件
 * <p>
 * 与模式删除事件区分：数据库节点删除时发出，data 为数据库节点本身。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellDBDatabaseDroppedEvent extends Event<ShellDBTreeItem<?, ?>> implements ShellDBObjectChangedEvent {

    @Override
    public DBDialect getDialect() {
        return this.data() == null ? null : this.data().getDialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.DATABASE;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.DROPPED;
    }
}
