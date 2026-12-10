package cn.oyzh.easyshell.event.db.function;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;

import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBRoutineSchema;

/**
 * 数据库function对象事件工具
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBFunctionEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBFunctionEventUtil() {
    }

    /**
     * 删除function事件
     *
     * @param treeItem 树节点
     */
    public static void dropFunction(ShellDBFunctionTreeItem<?> treeItem) {
        ShellDBFunctionDroppedEvent event = new ShellDBFunctionDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 重命名function事件
     *
     * @param oldName  原名称
     * @param newName  新名称
     * @param treeItem 树节点
     */
    public static void functionRenamed(String oldName, String newName, ShellDBFunctionTreeItem<?> treeItem) {
        ShellDBFunctionRenamedEvent event = new ShellDBFunctionRenamedEvent();
        event.setDbItem(treeItem.scopeItem());
        event.data(oldName);
        event.setNewFunctionName(newName);
        if (treeItem.value() instanceof DBRoutineSchema routine) {
            event.setSpecificName(routine.getSpecificName());
        }
        // 树节点随后会把对象名改为 newName，必须同步派发，否则按旧名定位的 tab 关不掉
        EventUtil.postSync(event);
    }

    /**
     * 函数设计事件
     *
     * @param function 函数对象
     * @param dbItem 数据库节点
     */
    public static void designFunction(DBFunction function, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBFunctionDesignEvent event = new ShellDBFunctionDesignEvent();
        event.data(function);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 函数变更事件
     *
     * @param function 函数对象
     * @param dbItem   数据库节点
     */
    public static void functionAlerted(DBFunction function, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBFunctionAlertedEvent event = new ShellDBFunctionAlertedEvent();
        event.data(function);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }


    /**
     * 新增函数事件
     *
     * @param function 函数对象
     * @param dbItem   数据库节点
     */
    public static void functionAdded(DBFunction function, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBFunctionAddedEvent event = new ShellDBFunctionAddedEvent();
        event.data(function);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }
}
