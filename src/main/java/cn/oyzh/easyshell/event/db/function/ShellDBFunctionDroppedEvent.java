package cn.oyzh.easyshell.event.db.function;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.routine.DBRoutineSchema;

/**
 * 数据库函数已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBFunctionDroppedEvent extends Event<ShellDBFunctionTreeItem<?>> implements ShellDBObjectChangedEvent {
    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String functionName() {
        return this.data() == null ? null : this.data().objectName();
    }

    /**
     * 获取具体名称（DB2 重载函数用 SPECIFICNAME 唯一标识）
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
        return ShellDBObjectKind.FUNCTION;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.DROPPED;
    }
}
