package cn.oyzh.easyshell.event.mongo.database;

import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * mongodb数据库已删除事件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoDatabaseDroppedEvent extends Event<ShellMongoDatabaseTreeItem> implements EventFormatter {

    @Override
    public String eventFormat() {
return ShellI18nHelper.eventDatabaseDeleted(this.data().dbName());
    }
}
