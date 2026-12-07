package cn.oyzh.easyshell.event.db.schema;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBSequence;

/**
 * 数据库模式已更新事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBSchemaUpdatedEvent extends Event<DBSchema> implements ShellDBObjectChangedEvent {
    /**
     * 连接节点
     */
    private ShellDBTreeItem<?, ?> connectItem;

    /**
     * 获取连接节点
     *
     * @return 连接节点
     */
    public ShellDBTreeItem<?, ?> getConnectItem() {
        return connectItem;
    }

    /**
     * 设置ConnectItem
     *
     * @param connectItem connectItem
     */
    public void setConnectItem(ShellDBTreeItem<?, ?> connectItem) {
        this.connectItem = connectItem;
    }

    @Override
    public DBDialect getDialect() {
        return this.connectItem == null ? null : this.connectItem.getDialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.SCHEMA;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.ALTERED;
    }
}
