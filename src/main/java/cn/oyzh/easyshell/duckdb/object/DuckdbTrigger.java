package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;

/**
 * DuckDB 触发器（占位模型）。
 * <p>
 * DuckDB 2.0 引擎已支持触发器，并可通过 {@code duckdb_triggers()} 查询元数据；
 * 但当前 EasyShell 适配器尚未完成专有 DDL 生成、删除重建和表设计保存链路。
 * 在适配完成前通过 {@code supportTrigger=false} 隐藏表设计入口，
 * 本类只用于满足公共模型工厂的类型约束。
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
