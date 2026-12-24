package cn.oyzh.easyshell.oceanbase.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * OceanBase 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<OceanbaseTrigger> {

    /**
     * 构造触发器
     */
    public OceanbaseTrigger() {
        super(DBDialect.OCEANBASE);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public OceanbaseTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(OceanbaseTrigger trigger) {
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
    }
}
