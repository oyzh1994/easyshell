package cn.oyzh.easyshell.sqlserver.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * SqlServer 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护；
 * 触发器函数创建定义是 SqlServer 特有属性。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class SqlServerTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<SqlServerTrigger> {

    /**
     * 构造触发器
     */
    public SqlServerTrigger() {
        super(DBDialect.SQLSERVER);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public SqlServerTrigger(String name) {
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
    public void copy(SqlServerTrigger trigger) {
        if (trigger == null) {
            return;
        }
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
        this.setFunctionDefinition(trigger.getFunctionDefinition());
    }
}
