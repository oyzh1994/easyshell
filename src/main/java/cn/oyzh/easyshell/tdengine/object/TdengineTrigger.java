package cn.oyzh.easyshell.tdengine.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;

/**
 * TDengine 触发器模型（TDengine 不支持触发器对象，保留模型以兼容公共模型工厂）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<TdengineTrigger> {

    /**
     * 构造 TdengineTrigger 实例
     */
    public TdengineTrigger() {
        super(DBDialect.TDENGINE);
    }

    /**
     * 构造 TdengineTrigger 实例
     *
     * @param name 名称
     */
    public TdengineTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getDefinition());
    }

    @Override
    public void copy(TdengineTrigger trigger) {
        if (trigger != null) {
            this.copyTrigger(trigger);
        }
    }
}
