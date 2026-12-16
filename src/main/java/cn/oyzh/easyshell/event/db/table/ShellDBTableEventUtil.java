package cn.oyzh.easyshell.event.db.table;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;

import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.table.DBTable;

/**
 * 数据库table对象事件工具
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBTableEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBTableEventUtil() {
    }

    /**
     * 删除table事件
     *
     * @param treeItem 树节点
     */
    public static void tableDropped(ShellDBTableTreeItem<?, ?, ?, ?> treeItem) {
        ShellDBTableDroppedEvent event = new ShellDBTableDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 重命名table事件
     *
     * @param oldName  原名称
     * @param newName  新名称
     * @param treeItem 树节点
     */
    public static void tableRenamed(String oldName, String newName, ShellDBTableTreeItem<?, ?, ?, ?> treeItem) {
        ShellDBTableRenamedEvent event = new ShellDBTableRenamedEvent();
        event.setDbItem(treeItem.scopeItem());
        event.data(oldName);
        event.setNewTableName(newName);
        // 树节点随后会把对象名改为 newName，必须同步派发，否则按旧名定位的 tab 关不掉
        EventUtil.postSync(event);
    }
    /**
     * 表打开事件
     *
     * @param item   表节点
     * @param dbItem 数据库节点
     */
    public static void tableOpen(ShellDBTableTreeItem<?, ?, ?, ?> item, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBTableOpenEvent event = new ShellDBTableOpenEvent();
        event.data(item);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 表结构变更事件
     *
     * @param tableName 表名称
     * @param dbItem    数据库节点
     */
    public static void tableAlerted(String tableName, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBTableAlertedEvent event = new ShellDBTableAlertedEvent();
        event.data(tableName);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 表清空事件
     *
     * @param tableItem 表节点
     * @param dbItem    数据库节点
     */
    public static void tableCleared(ShellDBTableTreeItem<?, ?, ?, ?> tableItem, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBTableClearedEvent event = new ShellDBTableClearedEvent();
        event.data(tableItem);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 表截断事件
     *
     * @param tableItem 表节点
     * @param dbItem    数据库节点
     */
    public static void tableTruncated(ShellDBTableTreeItem<?, ?, ?, ?> tableItem, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBTableTruncatedEvent event = new ShellDBTableTruncatedEvent();
        event.data(tableItem);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 表设计事件
     *
     * @param table  表对象
     * @param dbItem 数据库节点
     */
    public static void designTable(DBTable table, ShellDBTreeItem<?, ?> dbItem) {
        designTable(table, dbItem, null, null);
    }

    /**
     * 表设计事件（可指定需要选中的页签与子对象）
     *
     * @param table  表对象
     * @param dbItem 数据库节点
     * @param tabId  需要选中的表设计页签标识
     * @param itemName 需要选中的子对象名称
     */
    public static void designTable(DBTable table, ShellDBTreeItem<?, ?> dbItem, String tabId, String itemName) {
        ShellDBTableDesignEvent event = new ShellDBTableDesignEvent();
        event.data(table);
        event.setDbItem(dbItem);
        event.setSubTabId(tabId);
        event.setItemName(itemName);
        EventUtil.post(event);
    }

    /**
     * 新增表事件
     *
     * @param table  表对象
     * @param dbItem 数据库节点
     */
    public static void tableAdded(DBTable table, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBTableAddedEvent event = new ShellDBTableAddedEvent();
        event.data(table);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }
}
