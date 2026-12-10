package cn.oyzh.easyshell.event.db.procedure;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.routine.DBRoutineSchema;

/**
 * 数据库存储过程已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBProcedureDroppedEvent extends Event<ShellDBProcedureTreeItem<?>> implements ShellDBObjectChangedEvent {
    /**
     * 获取存储过程名称
     *
     * @return 存储过程名称
     */
    public String procedureName() {
        return this.data() == null ? null : this.data().objectName();
    }

    /**
     * 获取具体名称（DB2 重载过程用 SPECIFICNAME 唯一标识）
     *
     * @return 具体名称
     */
    public String specificName() {
        return this.data() != null && this.data().value() instanceof DBRoutineSchema routine
                ? routine.getSpecificName() : null;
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

    @Override
    public DBDialect getDialect() {
        return this.getDbItem() == null ? null : this.getDbItem().getDialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.PROCEDURE;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.DROPPED;
    }
}
