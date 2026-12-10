package cn.oyzh.easyshell.event.db.view;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;

import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.view.DBView;

/**
 * 数据库view对象事件工具
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBViewEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBViewEventUtil() {
    }

    /**
     * 删除view事件
     *
     * @param treeItem 树节点
     */
    public static void dropView(ShellDBViewTreeItem<?, ?, ?, ?> treeItem) {
        ShellDBViewDroppedEvent event = new ShellDBViewDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 重命名view事件
     *
     * @param oldName  原名称
     * @param newName  新名称
     * @param treeItem 树节点
     */
    public static void viewRenamed(String oldName, String newName, ShellDBViewTreeItem<?, ?, ?, ?> treeItem) {
        ShellDBViewRenamedEvent event = new ShellDBViewRenamedEvent();
        event.setDbItem(treeItem.scopeItem());
        event.data(oldName);
        event.setNewViewName(newName);
        // 树节点随后会把对象名改为 newName，必须同步派发，否则按旧名定位的 tab 关不掉
        EventUtil.postSync(event);
    }

    /**
     * 视图打开事件
     *
     * @param item   视图节点
     * @param dbItem 数据库节点
     */
    public static void viewOpen(ShellDBViewTreeItem<?, ?, ?, ?> item, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBViewOpenEvent event = new ShellDBViewOpenEvent();
        event.data(item);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 视图结构变更事件
     *
     * @param viewName 视图名称
     * @param dbItem   数据库节点
     */
    public static void viewAlerted(String viewName, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBViewAlertedEvent event = new ShellDBViewAlertedEvent();
        event.data(viewName);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 视图设计事件
     *
     * @param view   视图对象
     * @param dbItem 数据库节点
     */
    public static void designView(DBView view, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBViewDesignEvent event = new ShellDBViewDesignEvent();
        event.data(view);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }


    /**
     * 新增视图事件
     *
     * @param view   视图对象
     * @param dbItem 数据库节点
     */
    public static void viewAdded(DBView view, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBViewAddedEvent event = new ShellDBViewAddedEvent();
        event.data(view);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }
}
