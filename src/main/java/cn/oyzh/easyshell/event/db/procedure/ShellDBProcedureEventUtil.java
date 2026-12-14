package cn.oyzh.easyshell.event.db.procedure;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;

import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.DBName;

/**
 * 数据库procedure对象事件工具
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBProcedureEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBProcedureEventUtil() {
    }

    /**
     * 删除procedure事件
     *
     * @param treeItem 树节点
     */
    public static void dropProcedure(ShellDBProcedureTreeItem<?> treeItem) {
        ShellDBProcedureDroppedEvent event = new ShellDBProcedureDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 重命名procedure事件
     *
     * @param oldName  原名称
     * @param newName  新名称
     * @param treeItem 树节点
     */
    public static void procedureRenamed(String oldName, String newName, ShellDBProcedureTreeItem<?> treeItem) {
        ShellDBProcedureRenamedEvent event = new ShellDBProcedureRenamedEvent();
        event.setDbItem(treeItem.scopeItem());
        event.data(oldName);
        event.setNewProcedureName(newName);
        if (treeItem.value() instanceof DBRoutine routine) {
            event.setSpecificName(routine.getSpecificName());
        }
        // 树节点随后会把对象名改为 newName，必须同步派发，否则按旧名定位的 tab 关不掉
        EventUtil.postSync(event);
    }
    /**
     * 过程设计事件
     *
     * @param procedure 过程对象
     * @param dbItem 数据库节点
     */
    public static void designProcedure(DBName procedure, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBProcedureDesignEvent event = new ShellDBProcedureDesignEvent();
        event.data(procedure);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }


    /**
     * 新增存储过程事件
     *
     * @param procedure 存储过程对象
     * @param dbItem    数据库节点
     */
    public static void procedureAdded(DBProcedure procedure, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBProcedureAddedEvent event = new ShellDBProcedureAddedEvent();
        event.data(procedure);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 存储过程结构变更事件
     *
     * @param procedure 存储过程对象
     * @param dbItem    数据库节点
     */
    public static void procedureAlerted(DBProcedure procedure, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBProcedureAlertedEvent event = new ShellDBProcedureAlertedEvent();
        event.data(procedure);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }
}
