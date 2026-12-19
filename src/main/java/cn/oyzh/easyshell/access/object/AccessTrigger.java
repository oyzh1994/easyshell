package cn.oyzh.easyshell.access.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;

/**
 * Microsoft Access 触发器（占位模型）。
 * <p>
 * Access 宏/事件驱动不属于标准数据库触发器，UCanAccess 也不提供触发器元数据与 DDL；
 * 表设计页会隐藏触发器页签，本类只用于满足公共模型工厂的类型约束。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<AccessTrigger> {

    /**
     * 构造 AccessTrigger 实例
     */
    public AccessTrigger() {
        super(DBDialect.ACCESS);
    }

    /**
     * 构造 AccessTrigger 实例
     *
     * @param name 名称
     */
    public AccessTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getDefinition());
    }

    @Override
    public void copy(AccessTrigger trigger) {
        if (trigger != null) {
            this.copyTrigger(trigger);
        }
    }
}
