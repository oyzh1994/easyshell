package cn.oyzh.easyshell.event.db.database;


import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.DBDatabase;

/**
 * 数据库节点事件工具
 * <p>
 * 库维度事件统一在此发出，方言无需各自复制一份相同实现。
 * 库与模式是两个独立维度，库事件不得借用模式事件类型，否则监听方按模式节点过滤时会丢弃库事件。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellDBDatabaseEventUtil {

    /**
     * 私有构造，禁止实例化
     */
    private ShellDBDatabaseEventUtil() {
    }

    /**
     * 数据库关闭事件
     *
     * @param dbItem 数据库节点
     */
    public static void databaseClosed(ShellDBTreeItem<?, ?> dbItem) {
        ShellDBDatabaseClosedEvent event = new ShellDBDatabaseClosedEvent();
        event.data(dbItem);
        EventUtil.post(event);
    }

    /**
     * 数据库删除事件
     *
     * @param dbItem 数据库节点
     */
    public static void databaseDropped(ShellDBTreeItem<?, ?> dbItem) {
        ShellDBDatabaseDroppedEvent event = new ShellDBDatabaseDroppedEvent();
        event.data(dbItem);
        EventUtil.post(event);
    }

    /**
     * 数据库新增事件
     *
     * @param connectItem 连接节点
     * @param database    数据库对象
     */
    public static void databaseAdded(ShellDBTreeItem<?, ?> connectItem, DBDatabase database) {
        ShellDBDatabaseAddedEvent event = new ShellDBDatabaseAddedEvent();
        event.data(database);
        event.setConnectItem(connectItem);
        EventUtil.post(event);
    }

    /**
     * 数据库更新事件
     *
     * @param connectItem 连接节点
     * @param database    数据库对象
     */
    public static void databaseUpdated(ShellDBTreeItem<?, ?> connectItem, DBDatabase database) {
        ShellDBDatabaseUpdatedEvent event = new ShellDBDatabaseUpdatedEvent();
        event.data(database);
        event.setConnectItem(connectItem);
        EventUtil.post(event);
    }

}
