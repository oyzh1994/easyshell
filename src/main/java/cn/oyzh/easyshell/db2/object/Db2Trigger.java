package cn.oyzh.easyshell.db2.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * Db2 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2Trigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<Db2Trigger> {

    /**
     * 构造触发器
     */
    public Db2Trigger() {
        super(DBDialect.DB2);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public Db2Trigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(Db2Trigger trigger) {
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
    }
}
