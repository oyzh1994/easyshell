package cn.oyzh.easyshell.event.mongo.database;

import cn.oyzh.easyshell.mongo.database.MongoDatabase;
import cn.oyzh.easyshell.trees.mongo.root.ShellMongoRootTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * mongodb数据库已更新事件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoDatabaseUpdatedEvent extends Event<MongoDatabase> implements EventFormatter {

    /**
     * 连接节点
     */
    private ShellMongoRootTreeItem connectItem;

    @Override
    public String eventFormat() {
return ShellI18nHelper.eventDatabaseUpdated(this.data().getName());
    }

    /**
     * 获取ConnectItem
     *
     * @return 获取到的ConnectItem
     */
    public ShellMongoRootTreeItem getConnectItem() {
        return connectItem;
    }

    /**
     * 设置ConnectItem
     *
     * @param connectItem connectItem
     */
    public void setConnectItem(ShellMongoRootTreeItem connectItem) {
        this.connectItem = connectItem;
    }
}
