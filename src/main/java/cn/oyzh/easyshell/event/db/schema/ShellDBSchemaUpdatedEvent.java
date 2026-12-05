package cn.oyzh.easyshell.event.db.schema;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.event.Event;

/**
 * 数据库模式已更新事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBSchemaUpdatedEvent extends Event<DBName> {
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
}
