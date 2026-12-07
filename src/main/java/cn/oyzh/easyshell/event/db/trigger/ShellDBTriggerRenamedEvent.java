package cn.oyzh.easyshell.event.db.trigger;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;

/**
 * 触发器已重命名事件
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDBTriggerRenamedEvent extends Event<DBTrigger> implements ShellDBObjectChangedEvent {

    /**
     * 触发器设计目标
     */
    private ShellTriggerTarget target;

    /**
     * 原触发器名称
     */
    private String oldName;

    /**
     * 新触发器名称
     */
    private String newName;

    /**
     * 获取原触发器名称
     *
     * @return 原触发器名称
     */
    public String triggerName() {
        if (StringUtil.isNotBlank(this.oldName)) {
            return this.oldName;
        }
        return this.data() == null ? null : this.data().getName();
    }

    /**
     * 获取新触发器名称
     *
     * @return 新触发器名称
     */
    public String newTriggerName() {
        return this.newName;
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

    /**
     * 获取原触发器名称
     *
     * @return 原触发器名称
     */
    public String getOldName() {
        return oldName;
    }

    /**
     * 设置原触发器名称
     *
     * @param oldName 原触发器名称
     */
    public void setOldName(String oldName) {
        this.oldName = oldName;
    }

    /**
     * 获取新触发器名称
     *
     * @return 新触发器名称
     */
    public String getNewName() {
        return newName;
    }

    /**
     * 设置新触发器名称
     *
     * @param newName 新触发器名称
     */
    public void setNewName(String newName) {
        this.newName = newName;
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.TRIGGER;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.RENAMED;
    }
}
