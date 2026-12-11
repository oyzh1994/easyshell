package cn.oyzh.easyshell.event.db.event;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;

import cn.oyzh.easyshell.trees.db.object.ShellDBEventTreeItem;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.event.DBEvent;

/**
 * 数据库event对象事件工具
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBEventEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBEventEventUtil() {
    }

    /**
     * 删除event事件
     *
     * @param treeItem 树节点
     */
    public static void dropEvent(ShellDBEventTreeItem<?> treeItem) {
        ShellDBEventDroppedEvent event = new ShellDBEventDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 重命名event事件
     *
     * @param oldName  原名称
     * @param newName  新名称
     * @param treeItem 树节点
     */
    public static void eventRenamed(String oldName, String newName, ShellDBEventTreeItem<?> treeItem) {
        ShellDBEventRenamedEvent event = new ShellDBEventRenamedEvent();
        event.setDbItem(treeItem.scopeItem());
        event.data(oldName);
        event.setNewEventName(newName);
        // 树节点随后会把对象名改为 newName，必须同步派发，否则按旧名定位的 tab 关不掉
        EventUtil.postSync(event);
    }
    /**
     * 事件设计事件
     *
     * @param dbEvent 事件对象
     * @param dbItem 数据库节点
     */
    public static void designEvent(DBEvent dbEvent, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBEventDesignEvent event = new ShellDBEventDesignEvent();
        event.data(dbEvent);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }


    /**
     * 新增事件对象事件
     *
     * @param dbEvent 事件对象
     * @param dbItem  数据库节点
     */
    public static void eventAdded(DBEvent dbEvent, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBEventAddedEvent event = new ShellDBEventAddedEvent();
        event.data(dbEvent);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 事件对象结构变更事件
     *
     * @param dbEvent 事件对象
     * @param dbItem  数据库节点
     */
    public static void eventAlerted(DBEvent dbEvent, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBEventAlertedEvent event = new ShellDBEventAlertedEvent();
        event.data(dbEvent);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }
}
