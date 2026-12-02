package cn.oyzh.easyshell.db.info;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;

/**
 * 定义型对象信息页展示数据
 * <p>
 * 视图、函数、过程、事件信息页的字段均为名称、定义、注释和创建定义，
 * 各页面共用本模型，但页面与控制器各自独立。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBDefinitionInfoData {

    /**
     * 数据库方言
     */
    private final DBDialect dialect;

    /**
     * 对象名称
     */
    private final String name;

    /**
     * 定义文本
     */
    private String definition;

    /**
     * 注释
     */
    private String comment;

    /**
     * 创建定义（DDL）
     */
    private String createDefinition;

    /**
     * 构造定义型对象信息数据
     *
     * @param dialect 数据库方言
     * @param name    对象名称
     */
    public ShellDBDefinitionInfoData(DBDialect dialect, String name) {
        this.dialect = dialect;
        this.name = name;
    }

    /**
     * 创建定义型对象信息数据
     *
     * @param dialect 数据库方言
     * @param name    对象名称
     * @return 信息数据
     */
    public static ShellDBDefinitionInfoData of(DBDialect dialect, String name) {
        return new ShellDBDefinitionInfoData(dialect, name);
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
     * 获取对象名称
     *
     * @return 对象名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 获取定义文本
     *
     * @return 定义文本
     */
    public String getDefinition() {
        return this.definition;
    }

    /**
     * 设置定义文本
     *
     * @param definition 定义文本
     * @return 当前数据
     */
    public ShellDBDefinitionInfoData definition(String definition) {
        this.definition = definition;
        return this;
    }

    /**
     * 获取注释
     *
     * @return 注释
     */
    public String getComment() {
        return this.comment;
    }

    /**
     * 设置注释
     *
     * @param comment 注释
     * @return 当前数据
     */
    public ShellDBDefinitionInfoData comment(String comment) {
        this.comment = comment;
        return this;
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
    public ShellDBDefinitionInfoData createDefinition(String createDefinition) {
        this.createDefinition = createDefinition;
        return this;
    }

    /**
     * 是否存在定义
     *
     * @return 结果
     */
    public boolean hasDefinition() {
        return StringUtil.isNotBlank(this.definition);
    }

    /**
     * 是否存在注释
     *
     * @return 结果
     */
    public boolean hasComment() {
        return StringUtil.isNotBlank(this.comment);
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
