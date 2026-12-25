package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * PolarDB-X 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<PolardbxTrigger> {

    /**
     * 构造触发器
     */
    public PolardbxTrigger() {
        super(DBDialect.POLARDBX);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public PolardbxTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(PolardbxTrigger trigger) {
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
    }
}
