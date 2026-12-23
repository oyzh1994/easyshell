package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;

/**
 * DuckDB 触发器（占位模型）。
 * <p>
 * Duckdb 宏/事件驱动不属于标准数据库触发器，UCanDuckdb 也不提供触发器元数据与 DDL；
 * 表设计页会隐藏触发器页签，本类只用于满足公共模型工厂的类型约束。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<DuckdbTrigger> {

    /**
     * 构造 DuckdbTrigger 实例
     */
    public DuckdbTrigger() {
        super(DBDialect.DUCKDB);
    }

    /**
     * 构造 DuckdbTrigger 实例
     *
     * @param name 名称
     */
    public DuckdbTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getDefinition());
    }

    @Override
    public void copy(DuckdbTrigger trigger) {
        if (trigger != null) {
            this.copyTrigger(trigger);
        }
    }
}
