package cn.oyzh.easyshell.db.info;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;

/**
 * 索引信息页展示数据
 * <p>
 * 索引类型、字段、注释与创建定义由树节点从索引对象与定义查询汇总。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellInfoIndex {

    /**
     * 数据库方言
     */
    private final DBDialect dialect;

    /**
     * 索引名称
     */
    private final String name;

    /**
     * 所属表
     */
    private String tableName;

    /**
     * 索引类型
     */
    private String type;

    /**
     * 访问方式
     */
    private String method;

    /**
     * 索引字段
     */
    private String columns;

    /**
     * 注释
     */
    private String comment;

    /**
     * 创建定义（DDL）
     */
    private String createDefinition;

    /**
     * 构造索引信息数据
     *
     * @param dialect 数据库方言
     * @param name    索引名称
     */
    public ShellInfoIndex(DBDialect dialect, String name) {
        this.dialect = dialect;
        this.name = name;
    }

    /**
     * 创建索引信息数据
     *
     * @param dialect 数据库方言
     * @param name    索引名称
     * @return 信息数据
     */
    public static ShellInfoIndex of(DBDialect dialect, String name) {
        return new ShellInfoIndex(dialect, name);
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
     * 获取索引名称
     *
     * @return 索引名称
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
    public ShellInfoIndex tableName(String tableName) {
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
     * 获取索引类型
     *
     * @return 索引类型
     */
    public String getType() {
        return this.type;
    }

    /**
     * 设置索引类型
     *
     * @param type 索引类型
     * @return 当前数据
     */
    public ShellInfoIndex type(String type) {
        this.type = type;
        return this;
    }

    /**
     * 是否存在索引类型
     *
     * @return 结果
     */
    public boolean hasType() {
        return StringUtil.isNotBlank(this.type);
    }

    /**
     * 获取访问方式
     *
     * @return 访问方式
     */
    public String getMethod() {
        return this.method;
    }

    /**
     * 设置访问方式
     *
     * @param method 访问方式
     * @return 当前数据
     */
    public ShellInfoIndex method(String method) {
        this.method = method;
        return this;
    }

    /**
     * 是否存在访问方式
     *
     * @return 结果
     */
    public boolean hasMethod() {
        return StringUtil.isNotBlank(this.method);
    }

    /**
     * 获取索引字段
     *
     * @return 索引字段
     */
    public String getColumns() {
        return this.columns;
    }

    /**
     * 设置索引字段
     *
     * @param columns 索引字段
     * @return 当前数据
     */
    public ShellInfoIndex columns(String columns) {
        this.columns = columns;
        return this;
    }

    /**
     * 是否存在索引字段
     *
     * @return 结果
     */
    public boolean hasColumns() {
        return StringUtil.isNotBlank(this.columns);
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
    public ShellInfoIndex comment(String comment) {
        this.comment = comment;
        return this;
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
    public ShellInfoIndex createDefinition(String createDefinition) {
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
