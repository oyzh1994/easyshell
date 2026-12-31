package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;

/**
 * CrateDB 触发器（占位模型）。
 * <p>
 * CrateDB 不提供触发器对象，触发器树与设计页签不启用，本类只用于满足公共模型工厂的类型约束。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<CrateDBTrigger> {

    /**
     * 构造 CrateDBTrigger 实例
     */
    public CrateDBTrigger() {
        super(DBDialect.CRATEDB);
    }

    /**
     * 构造 CrateDBTrigger 实例
     *
     * @param name 名称
     */
    public CrateDBTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getDefinition());
    }

    @Override
    public void copy(CrateDBTrigger trigger) {
        if (trigger != null) {
            this.copyTrigger(trigger);
        }
    }
}
