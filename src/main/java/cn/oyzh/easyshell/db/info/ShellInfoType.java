package cn.oyzh.easyshell.db.info;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;

/**
 * 自定义类型信息页展示数据
 * <p>
 * 类型树节点只加载名称与对象类型，创建语句、类型体与依赖按需要查询补齐。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellInfoType {

    /**
     * 数据库方言
     */
    private final DBDialect dialect;

    /**
     * 类型名称
     */
    private final String name;

    /**
     * 对象类型（ENUM/DOMAIN/OBJECT 等）
     */
    private String objectType;

    /**
     * 创建语句
     */
    private String definition;

    /**
     * 类型体创建语句
     */
    private String bodyDefinition;

    /**
     * 依赖
     */
    private String dependencies;

    /**
     * 创建定义（DDL）
     */
    private String createDefinition;

    /**
     * 构造类型信息数据
     *
     * @param dialect 数据库方言
     * @param name    类型名称
     */
    public ShellInfoType(DBDialect dialect, String name) {
        this.dialect = dialect;
        this.name = name;
    }

    /**
     * 创建类型信息数据
     *
     * @param dialect 数据库方言
     * @param name    类型名称
     * @return 信息数据
     */
    public static ShellInfoType of(DBDialect dialect, String name) {
        return new ShellInfoType(dialect, name);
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
     * 获取类型名称
     *
     * @return 类型名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 获取对象类型
     *
     * @return 对象类型
     */
    public String getObjectType() {
        return this.objectType;
    }

    /**
     * 设置对象类型
     *
     * @param objectType 对象类型
     * @return 当前数据
     */
    public ShellInfoType objectType(String objectType) {
        this.objectType = objectType;
        return this;
    }

    /**
     * 是否存在对象类型
     *
     * @return 结果
     */
    public boolean hasObjectType() {
        return StringUtil.isNotBlank(this.objectType);
    }

    /**
     * 获取创建语句
     *
     * @return 创建语句
     */
    public String getDefinition() {
        return this.definition;
    }

    /**
     * 设置创建语句
     *
     * @param definition 创建语句
     * @return 当前数据
     */
    public ShellInfoType definition(String definition) {
        this.definition = definition;
        return this;
    }

    /**
     * 是否存在创建语句
     *
     * @return 结果
     */
    public boolean hasDefinition() {
        return StringUtil.isNotBlank(this.definition);
    }

    /**
     * 获取类型体创建语句
     *
     * @return 类型体创建语句
     */
    public String getBodyDefinition() {
        return this.bodyDefinition;
    }

    /**
     * 设置类型体创建语句
     *
     * @param bodyDefinition 类型体创建语句
     * @return 当前数据
     */
    public ShellInfoType bodyDefinition(String bodyDefinition) {
        this.bodyDefinition = bodyDefinition;
        return this;
    }

    /**
     * 是否存在类型体创建语句
     *
     * @return 结果
     */
    public boolean hasBodyDefinition() {
        return StringUtil.isNotBlank(this.bodyDefinition);
    }

    /**
     * 获取依赖
     *
     * @return 依赖
     */
    public String getDependencies() {
        return this.dependencies;
    }

    /**
     * 设置依赖
     *
     * @param dependencies 依赖
     * @return 当前数据
     */
    public ShellInfoType dependencies(String dependencies) {
        this.dependencies = dependencies;
        return this;
    }

    /**
     * 是否存在依赖
     *
     * @return 结果
     */
    public boolean hasDependencies() {
        return StringUtil.isNotBlank(this.dependencies);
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
    public ShellInfoType createDefinition(String createDefinition) {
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
