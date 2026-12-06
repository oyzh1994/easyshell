package cn.oyzh.easyshell.event.db.procedure;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;

import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.event.EventUtil;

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
    public static void dropProcedure(ShellDBProcedureTreeItem<?, ?, ?, ?> treeItem) {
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
    @SuppressWarnings("unchecked")
    public static void procedureRenamed(String oldName, String newName, ShellDBProcedureTreeItem<?, ?, ?, ?> treeItem) {
        ShellDBProcedureRenamedEvent event = new ShellDBProcedureRenamedEvent();
        event.setDbItem((cn.oyzh.easyshell.trees.db.ShellDBTreeItem<?, ?>) ((cn.oyzh.easyshell.trees.db.ShellDBTreeItem) treeItem).scopeItem());
        event.data(oldName);
        event.setNewProcedureName(newName);
        EventUtil.post(event);
    }
    /**
     * 过程设计事件
     *
     * @param procedure 过程对象
     * @param dbItem 数据库节点
     */
    public static void designProcedure(cn.oyzh.fx.db.DBName procedure, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBProcedureDesignEvent event = new ShellDBProcedureDesignEvent();
        event.data(procedure);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

}
