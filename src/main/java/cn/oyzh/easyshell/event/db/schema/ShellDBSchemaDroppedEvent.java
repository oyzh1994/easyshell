package cn.oyzh.easyshell.event.db.schema;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库模式已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBSchemaDroppedEvent extends Event<ShellDBTreeItem<?, ?>> implements ShellDBObjectChangedEvent {

    @Override
    public DBDialect getDialect() {
        return this.data() == null ? null : this.data().getDialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.SCHEMA;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.DROPPED;
    }
}
