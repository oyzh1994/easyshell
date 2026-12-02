package cn.oyzh.easyshell.event.db.procedure;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库存储过程已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBProcedureDroppedEvent extends Event<ShellDBProcedureTreeItem<?, ?, ?, ?>> {
    /**
     * 获取存储过程名称
     *
     * @return 存储过程名称
     */
    public String procedureName() {
        return this.data() == null ? null : this.data().objectName();
    }

    /**
     * 获取数据库节点
     *
     * @return 数据库节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBTreeItem<?, ?> getDbItem() {
        return this.data() == null ? null : ((ShellDBTreeItem) this.data()).scopeItem();
    }
}
