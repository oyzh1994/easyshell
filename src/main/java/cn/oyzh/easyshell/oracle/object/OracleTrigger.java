package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * Oracle 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<OracleTrigger> {

    /**
     * 构造触发器
     */
    public OracleTrigger() {
        super(DBDialect.ORACLE);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public OracleTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(OracleTrigger trigger) {
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
    }
}
