package cn.oyzh.easyshell.tdsql.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * TDSQL 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TdsqlTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<TdsqlTrigger> {

    /**
     * 构造触发器
     */
    public TdsqlTrigger() {
        super(DBDialect.TDSQL);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public TdsqlTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(TdsqlTrigger trigger) {
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
    }
}
