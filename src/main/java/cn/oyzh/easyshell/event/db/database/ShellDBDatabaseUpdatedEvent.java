package cn.oyzh.easyshell.event.db.database;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库已更新事件
 * <p>
 * 与模式更新事件区分：数据库属性（字符集、排序规则、备注等）变更时发出，
 * data 为数据库对象，连接节点用于定位所属树。
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBDatabaseUpdatedEvent extends Event<DBDatabase> implements ShellDBObjectChangedEvent {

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
     * 设置连接节点
     *
     * @param connectItem 连接节点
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
        return ShellDBObjectKind.DATABASE;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.ALTERED;
    }
}
