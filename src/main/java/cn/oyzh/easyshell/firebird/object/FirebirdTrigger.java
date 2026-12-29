package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * Firebird触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<FirebirdTrigger> {

    /**
     * 构造触发器
     */
    public FirebirdTrigger() {
        super(DBDialect.FIREBIRD);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public FirebirdTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(FirebirdTrigger trigger) {
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
    }
}
