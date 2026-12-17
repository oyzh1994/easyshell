package cn.oyzh.easyshell.postgresql.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * PostgreSQL 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护；
 * 触发器函数创建定义是 PostgreSQL 特有属性。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class PostgresqlTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<PostgresqlTrigger> {

    /**
     * 构造触发器
     */
    public PostgresqlTrigger() {
        super(DBDialect.POSTGRESQL);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public PostgresqlTrigger(String name) {
        this();
        this.setName(name);
    }

    /**
     * 获取触发器函数创建定义
     *
     * @return 创建定义
     */
    public String getFunctionDefinition() {
        return this.getDataString("functionDefinition");
    }

    /**
     * 设置触发器函数创建定义
     *
     * @param functionDefinition 创建定义
     */
    public void setFunctionDefinition(String functionDefinition) {
        this.putData("functionDefinition", functionDefinition);
    }

    /**
     * 触发器函数创建定义是否变更
     *
     * @return 变更结果
     */
    public boolean isFunctionDefinitionChanged() {
        return this.checkOriginalData("functionDefinition", this.getFunctionDefinition());
    }

    @Override
    public void copy(PostgresqlTrigger trigger) {
        if (trigger == null) {
            return;
        }
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
        this.setFunctionDefinition(trigger.getFunctionDefinition());
    }
}
