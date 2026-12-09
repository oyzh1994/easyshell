package cn.oyzh.easyshell.db.info;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库信息页展示数据
 * <p>
 * 汇总各方言库节点已有的属性，字段为空时页面不展示对应属性。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellInfoDatabase {

    /**
     * 数据库方言
     */
    private final DBDialect dialect;

    /**
     * 数据库名称
     */
    private final String name;

    /**
     * 字符集
     */
    private String charset;

    /**
     * 排序规则
     */
    private String collation;

    /**
     * 拥有者
     */
    private String owner;

    /**
     * 编码
     */
    private String encoding;

    /**
     * 注释
     */
    private String comment;

    /**
     * 版本
     */
    private String version;

    /**
     * 文件路径
     */
    private String filePath;

    /**
     * 文件大小
     */
    private String size;

    /**
     * 用户
     */
    private String user;

    /**
     * 模式
     */
    private String schema;

    /**
     * 产品
     */
    private String product;

    /**
     * 其它属性
     */
    private String details;

    /**
     * 创建定义（DDL）
     */
    private String createDefinition;

    /**
     * 构造数据库信息数据
     *
     * @param dialect 数据库方言
     * @param name    数据库名称
     */
    public ShellInfoDatabase(DBDialect dialect, String name) {
        this.dialect = dialect;
        this.name = name;
    }

    /**
     * 创建数据库信息数据
     *
     * @param dialect 数据库方言
     * @param name    数据库名称
     * @return 信息数据
     */
    public static ShellInfoDatabase of(DBDialect dialect, String name) {
        return new ShellInfoDatabase(dialect, name);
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
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 获取字符集
     *
     * @return 字符集
     */
    public String getCharset() {
        return this.charset;
    }

    /**
     * 设置字符集
     *
     * @param charset 字符集
     * @return 当前数据
     */
    public ShellInfoDatabase charset(String charset) {
        this.charset = charset;
        return this;
    }

    /**
     * 是否存在字符集
     *
     * @return 结果
     */
    public boolean hasCharset() {
        return StringUtil.isNotBlank(this.charset);
    }

    /**
     * 获取排序规则
     *
     * @return 排序规则
     */
    public String getCollation() {
        return this.collation;
    }

    /**
     * 设置排序规则
     *
     * @param collation 排序规则
     * @return 当前数据
     */
    public ShellInfoDatabase collation(String collation) {
        this.collation = collation;
        return this;
    }

    /**
     * 是否存在排序规则
     *
     * @return 结果
     */
    public boolean hasCollation() {
        return StringUtil.isNotBlank(this.collation);
    }

    /**
     * 获取拥有者
     *
     * @return 拥有者
     */
    public String getOwner() {
        return this.owner;
    }

    /**
     * 设置拥有者
     *
     * @param owner 拥有者
     * @return 当前数据
     */
    public ShellInfoDatabase owner(String owner) {
        this.owner = owner;
        return this;
    }

    /**
     * 是否存在拥有者
     *
     * @return 结果
     */
    public boolean hasOwner() {
        return StringUtil.isNotBlank(this.owner);
    }

    /**
     * 获取编码
     *
     * @return 编码
     */
    public String getEncoding() {
        return this.encoding;
    }

    /**
     * 设置编码
     *
     * @param encoding 编码
     * @return 当前数据
     */
    public ShellInfoDatabase encoding(String encoding) {
        this.encoding = encoding;
        return this;
    }

    /**
     * 是否存在编码
     *
     * @return 结果
     */
    public boolean hasEncoding() {
        return StringUtil.isNotBlank(this.encoding);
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
    public ShellInfoDatabase comment(String comment) {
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
     * 获取版本
     *
     * @return 版本
     */
    public String getVersion() {
        return this.version;
    }

    /**
     * 设置版本
     *
     * @param version 版本
     * @return 当前数据
     */
    public ShellInfoDatabase version(String version) {
        this.version = version;
        return this;
    }

    /**
     * 是否存在版本
     *
     * @return 结果
     */
    public boolean hasVersion() {
        return StringUtil.isNotBlank(this.version);
    }

    /**
     * 获取文件路径
     *
     * @return 文件路径
     */
    public String getFilePath() {
        return this.filePath;
    }

    /**
     * 设置文件路径
     *
     * @param filePath 文件路径
     * @return 当前数据
     */
    public ShellInfoDatabase filePath(String filePath) {
        this.filePath = filePath;
        return this;
    }

    /**
     * 是否存在文件路径
     *
     * @return 结果
     */
    public boolean hasFilePath() {
        return StringUtil.isNotBlank(this.filePath);
    }

    /**
     * 获取文件大小
     *
     * @return 文件大小
     */
    public String getSize() {
        return this.size;
    }

    /**
     * 设置文件大小
     *
     * @param size 文件大小
     * @return 当前数据
     */
    public ShellInfoDatabase size(String size) {
        this.size = size;
        return this;
    }

    /**
     * 是否存在文件大小
     *
     * @return 结果
     */
    public boolean hasSize() {
        return StringUtil.isNotBlank(this.size);
    }

    /**
     * 获取用户
     *
     * @return 用户
     */
    public String getUser() {
        return this.user;
    }

    /**
     * 设置用户
     *
     * @param user 用户
     * @return 当前数据
     */
    public ShellInfoDatabase user(String user) {
        this.user = user;
        return this;
    }

    /**
     * 是否存在用户
     *
     * @return 结果
     */
    public boolean hasUser() {
        return StringUtil.isNotBlank(this.user);
    }

    /**
     * 获取模式
     *
     * @return 模式
     */
    public String getSchema() {
        return this.schema;
    }

    /**
     * 设置模式
     *
     * @param schema 模式
     * @return 当前数据
     */
    public ShellInfoDatabase schema(String schema) {
        this.schema = schema;
        return this;
    }

    /**
     * 是否存在模式
     *
     * @return 结果
     */
    public boolean hasSchema() {
        return StringUtil.isNotBlank(this.schema);
    }

    /**
     * 获取产品
     *
     * @return 产品
     */
    public String getProduct() {
        return this.product;
    }

    /**
     * 设置产品
     *
     * @param product 产品
     * @return 当前数据
     */
    public ShellInfoDatabase product(String product) {
        this.product = product;
        return this;
    }

    /**
     * 是否存在产品
     *
     * @return 结果
     */
    public boolean hasProduct() {
        return StringUtil.isNotBlank(this.product);
    }

    /**
     * 获取其它属性
     *
     * @return 其它属性
     */
    public String getDetails() {
        return this.details;
    }

    /**
     * 设置其它属性
     *
     * @param details 其它属性
     * @return 当前数据
     */
    public ShellInfoDatabase details(String details) {
        this.details = details;
        return this;
    }

    /**
     * 是否存在其它属性
     *
     * @return 结果
     */
    public boolean hasDetails() {
        return StringUtil.isNotBlank(this.details);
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
    public ShellInfoDatabase createDefinition(String createDefinition) {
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
