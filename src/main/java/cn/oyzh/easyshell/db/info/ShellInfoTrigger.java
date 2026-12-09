package cn.oyzh.easyshell.db.info;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;

/**
 * 触发器信息页展示数据
 * <p>
 * 触发策略、所属表与触发器主体来自触发器树节点已加载的触发器对象。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellInfoTrigger {

    /**
     * 数据库方言
     */
    private final DBDialect dialect;

    /**
     * 触发器名称
     */
    private final String name;

    /**
     * 所属表
     */
    private String tableName;

    /**
     * 触发策略
     */
    private String policy;

    /**
     * 触发器主体
     */
    private String definition;

    /**
     * 创建定义（DDL）
     */
    private String createDefinition;

    /**
     * 构造触发器信息数据
     *
     * @param dialect 数据库方言
     * @param name    触发器名称
     */
    public ShellInfoTrigger(DBDialect dialect, String name) {
        this.dialect = dialect;
        this.name = name;
    }

    /**
     * 创建触发器信息数据
     *
     * @param dialect 数据库方言
     * @param name    触发器名称
     * @return 信息数据
     */
    public static ShellInfoTrigger of(DBDialect dialect, String name) {
        return new ShellInfoTrigger(dialect, name);
    }

    /**
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    public DBDialect getDialect() {
        return this.dialect;
    }

    /**
     * 获取触发器名称
     *
     * @return 触发器名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 获取所属表
     *
     * @return 所属表
     */
    public String getTableName() {
        return this.tableName;
    }

    /**
     * 设置所属表
     *
     * @param tableName 所属表
     * @return 当前数据
     */
    public ShellInfoTrigger tableName(String tableName) {
        this.tableName = tableName;
        return this;
    }

    /**
     * 是否存在所属表
     *
     * @return 结果
     */
    public boolean hasTableName() {
        return StringUtil.isNotBlank(this.tableName);
    }

    /**
     * 获取触发策略
     *
     * @return 触发策略
     */
    public String getPolicy() {
        return this.policy;
    }

    /**
     * 设置触发策略
     *
     * @param policy 触发策略
     * @return 当前数据
     */
    public ShellInfoTrigger policy(String policy) {
        this.policy = policy;
        return this;
    }

    /**
     * 是否存在触发策略
     *
     * @return 结果
     */
    public boolean hasPolicy() {
        return StringUtil.isNotBlank(this.policy);
    }

    /**
     * 获取触发器主体
     *
     * @return 触发器主体
     */
    public String getDefinition() {
        return this.definition;
    }

    /**
     * 设置触发器主体
     *
     * @param definition 触发器主体
     * @return 当前数据
     */
    public ShellInfoTrigger definition(String definition) {
        this.definition = definition;
        return this;
    }

    /**
     * 是否存在触发器主体
     *
     * @return 结果
     */
    public boolean hasDefinition() {
        return StringUtil.isNotBlank(this.definition);
    }

    /**
     * 获取创建定义
     *
     * @return 创建定义
     */
    public String getCreateDefinition() {
        return this.createDefinition;
    }

    /**
     * 设置创建定义
     *
     * @param createDefinition 创建定义
     * @return 当前数据
     */
    public ShellInfoTrigger createDefinition(String createDefinition) {
        this.createDefinition = createDefinition;
        return this;
    }

    /**
     * 是否存在创建定义
     *
     * @return 结果
     */
    public boolean hasCreateDefinition() {
        return StringUtil.isNotBlank(this.createDefinition);
    }
}
