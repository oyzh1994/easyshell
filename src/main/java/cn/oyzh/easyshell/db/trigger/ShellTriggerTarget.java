package cn.oyzh.easyshell.db.trigger;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.object.DBDialectObject;

import java.util.List;

/**
 * 触发器设计目标（模式节点或数据库节点）
 * <p>
 * 各数据库只需在模式/数据库树节点上实现本接口，即可复用触发器树节点与触发器设计页面。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public interface ShellTriggerTarget extends DBDialectObject {

    /**
     * 获取数据库客户端
     * <p>
     * 重命名/重建等 DDL 编排统一委托给 {@link DBClient} 的对象级能力完成。
     *
     * @return 客户端
     */
    DBClient client();

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    String connectName();

    /**
     * 获取触发器所属范围（模式名称或数据库名称）
     *
     * @return 范围名称
     */
    String triggerScope();

    /**
     * 查询触发器列表（包含所属表名称）
     *
     * @return 触发器列表
     */
    List<? extends DBTrigger> selectTriggers();

    /**
     * 查询触发器定义（已去除语句终止符，便于编辑器展示与改写）
     *
     * @param trigger 触发器
     * @return 触发器定义
     */
    String triggerDefinition(DBTrigger trigger);

    /**
     * 执行触发器相关SQL
     *
     * @param sqlList SQL列表
     */
    void executeTriggerSql(List<String> sqlList);

    /**
     * 判断触发器是否存在
     *
     * @param triggerName 触发器名称
     * @return 是否存在
     */
    boolean existTrigger(String triggerName);

    /**
     * 删除触发器
     *
     * @param trigger 触发器
     */
    void dropTrigger(DBTrigger trigger);

    /**
     * 创建一个新的触发器对象
     *
     * @return 触发器对象
     */
    DBTrigger newTrigger();

    /**
     * 把当前作用域写入触发器对象
     * <p>
     * {@code selectTriggers} 只回填触发器名称与所属表，库/模式字段在 MySQL、MariaDB 等
     * 方言里是空的；而查询定义、删除、重命名都要按触发器对象自身的库与模式建立连接或拼 SQL。
     * 缺失时连接没有默认库，{@code SHOW CREATE TRIGGER `name`} 会直接报
     * {@code No database selected}。这里按方言的作用域层级补齐，只填空值，
     * 不覆盖方言已经填好的字段。
     *
     * @param trigger 触发器
     */
    default void applyTriggerScope(DBTrigger trigger) {
        if (trigger == null) {
            return;
        }
        String scope = this.triggerScope();
        if (StringUtil.isBlank(scope)) {
            return;
        }
        DBScopeLevel level = this.getDialect().scopeLevel();
        if (StringUtil.isBlank(trigger.getDbName())) {
            trigger.setDbName(level.database(scope));
        }
        if (StringUtil.isBlank(trigger.getSchema())) {
            trigger.setSchema(level.schema(scope));
        }
    }

    /**
     * 刷新触发器树节点
     */
    void reloadTriggers();

    /**
     * 重命名触发器
     *
     * @param trigger 触发器
     * @param newName 新触发器名称
     */
    default void renameTrigger(DBTrigger trigger, String newName) {
        String definition = this.triggerDefinition(trigger);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Trigger definition not found: " + trigger.getName());
        }
        String newDefinition = ShellTriggerHelper.renameDefinition(definition, newName);
        // Oracle/达梦的 PL/SQL 块在目录回读时会丢掉 END 后的分号，执行前补回
        newDefinition = ShellTriggerHelper.ensureTerminator(newDefinition, this.getDialect());
        // 客户端按对象自带的库/模式拼 SQL，重命名前补全作用域
        this.applyTriggerScope(trigger);
        // DDL 编排统一委托给客户端：先建后删 + 失败补偿
        this.client().rebuildTrigger(trigger, newName, newDefinition);
    }

    /**
     * 克隆触发器
     *
     * @param trigger 触发器
     * @param newName 新触发器名称
     */
    default void cloneTrigger(DBTrigger trigger, String newName) {
        String definition = this.triggerDefinition(trigger);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Trigger definition not found: " + trigger.getName());
        }
        String newDefinition = ShellTriggerHelper.renameDefinition(definition, newName);
        newDefinition = ShellTriggerHelper.ensureTerminator(newDefinition, this.getDialect());
        this.executeTriggerSql(ShellIndexHelper.parseSqlList(newDefinition, this.getDialect()));
    }
}
