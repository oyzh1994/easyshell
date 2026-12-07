package cn.oyzh.easyshell.event.db.trigger;

import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;

/**
 * 触发器已删除事件
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellDBTriggerDroppedEvent extends Event<DBTrigger> implements ShellDBObjectChangedEvent {

    /**
     * 触发器设计目标
     */
    private ShellTriggerTarget target;

    /**
     * 获取触发器名称
     *
     * @return 触发器名称
     */
    public String triggerName() {
        return this.data() == null ? null : this.data().getName();
    }

    /**
     * 获取触发器所属范围
     *
     * @return 范围名称
     */
    public String scope() {
        return this.target == null ? null : this.target.triggerScope();
    }

    /**
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    @Override
    public DBDialect getDialect() {
        return this.target == null ? null : this.target.getDialect();
    }

    /**
     * 获取触发器设计目标
     *
     * @return 触发器设计目标
     */
    public ShellTriggerTarget getTarget() {
        return target;
    }

    /**
     * 设置触发器设计目标
     *
     * @param target 触发器设计目标
     */
    public void setTarget(ShellTriggerTarget target) {
        this.target = target;
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.TRIGGER;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.DROPPED;
    }
}
