package cn.oyzh.easyshell.db.info;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;

/**
 * 表信息页展示数据
 * <p>
 * 汇总各方言表信息页的字段，页面按字段是否有值决定显示或隐藏。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBTableInfoData {

    /**
     * 数据库方言
     */
    private final DBDialect dialect;

    /**
     * 表名称
     */
    private final String name;

    /**
     * 表注释
     */
    private String comment;

    /**
     * 创建定义（DDL）
     */
    private String createDefinition;

    /**
     * 存储引擎，用于 mysql、mariadb
     */
    private String engine;

    /**
     * 字符集，用于 mysql、mariadb
     */
    private String charset;

    /**
     * 排序方式，用于 mysql、mariadb
     */
    private String collation;

    /**
     * 行格式，用于 mysql、mariadb 的 InnoDB 表
     */
    private String rowFormat;

    /**
     * 自动递增，用于 mysql、mariadb 的自增表
     */
    private String autoIncrement;

    /**
     * 表空间，用于 oracle、postgresql、sqlserver、db2、dameng
     */
    private String tableSpace;

    /**
     * 表类型，用于 h2、sqlite
     */
    private String type;

    /**
     * 是否无 rowid，用于 sqlite
     */
    private String withoutRowid;

    /**
     * 是否严格表，用于 sqlite
     */
    private String strict;

    /**
     * 构造表信息数据
     *
     * @param dialect 数据库方言
     * @param name    表名称
     */
    public ShellDBTableInfoData(DBDialect dialect, String name) {
        this.dialect = dialect;
        this.name = name;
    }

    /**
     * 创建表信息数据
     *
     * @param dialect 数据库方言
     * @param name    表名称
     * @return 表信息数据
     */
    public static ShellDBTableInfoData of(DBDialect dialect, String name) {
        return new ShellDBTableInfoData(dialect, name);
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
     * 获取表名称
     *
     * @return 表名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 获取表注释
     *
     * @return 表注释
     */
    public String getComment() {
        return this.comment;
    }

    /**
     * 设置表注释
     *
     * @param comment 表注释
     * @return 当前数据
     */
    public ShellDBTableInfoData comment(String comment) {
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
    public ShellDBTableInfoData createDefinition(String createDefinition) {
        this.createDefinition = createDefinition;
        return this;
    }

    /**
     * 获取存储引擎
     *
     * @return 存储引擎
     */
    public String getEngine() {
        return this.engine;
    }

    /**
     * 设置存储引擎
     *
     * @param engine 存储引擎
     * @return 当前数据
     */
    public ShellDBTableInfoData engine(String engine) {
        this.engine = engine;
        return this;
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
    public ShellDBTableInfoData charset(String charset) {
        this.charset = charset;
        return this;
    }

    /**
     * 获取排序方式
     *
     * @return 排序方式
     */
    public String getCollation() {
        return this.collation;
    }

    /**
     * 设置排序方式
     *
     * @param collation 排序方式
     * @return 当前数据
     */
    public ShellDBTableInfoData collation(String collation) {
        this.collation = collation;
        return this;
    }

    /**
     * 获取行格式
     *
     * @return 行格式
     */
    public String getRowFormat() {
        return this.rowFormat;
    }

    /**
     * 设置行格式
     *
     * @param rowFormat 行格式
     * @return 当前数据
     */
    public ShellDBTableInfoData rowFormat(String rowFormat) {
        this.rowFormat = rowFormat;
        return this;
    }

    /**
     * 获取自动递增
     *
     * @return 自动递增
     */
    public String getAutoIncrement() {
        return this.autoIncrement;
    }

    /**
     * 设置自动递增
     *
     * @param autoIncrement 自动递增
     * @return 当前数据
     */
    public ShellDBTableInfoData autoIncrement(String autoIncrement) {
        this.autoIncrement = autoIncrement;
        return this;
    }

    /**
     * 获取表空间
     *
     * @return 表空间
     */
    public String getTableSpace() {
        return this.tableSpace;
    }

    /**
     * 设置表空间
     *
     * @param tableSpace 表空间
     * @return 当前数据
     */
    public ShellDBTableInfoData tableSpace(String tableSpace) {
        this.tableSpace = tableSpace;
        return this;
    }

    /**
     * 获取表类型
     *
     * @return 表类型
     */
    public String getType() {
        return this.type;
    }

    /**
     * 设置表类型
     *
     * @param type 表类型
     * @return 当前数据
     */
    public ShellDBTableInfoData type(String type) {
        this.type = type;
        return this;
    }

    /**
     * 获取是否无 rowid
     *
     * @return 是否无 rowid
     */
    public String getWithoutRowid() {
        return this.withoutRowid;
    }

    /**
     * 设置是否无 rowid
     *
     * @param withoutRowid 是否无 rowid
     * @return 当前数据
     */
    public ShellDBTableInfoData withoutRowid(String withoutRowid) {
        this.withoutRowid = withoutRowid;
        return this;
    }

    /**
     * 获取是否严格表
     *
     * @return 是否严格表
     */
    public String getStrict() {
        return this.strict;
    }

    /**
     * 设置是否严格表
     *
     * @param strict 是否严格表
     * @return 当前数据
     */
    public ShellDBTableInfoData strict(String strict) {
        this.strict = strict;
        return this;
    }

    /**
     * 是否存在表注释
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

    /**
     * 是否存在存储引擎
     *
     * @return 结果
     */
    public boolean hasEngine() {
        return StringUtil.isNotBlank(this.engine);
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
     * 是否存在排序方式
     *
     * @return 结果
     */
    public boolean hasCollation() {
        return StringUtil.isNotBlank(this.collation);
    }

    /**
     * 是否存在行格式
     *
     * @return 结果
     */
    public boolean hasRowFormat() {
        return StringUtil.isNotBlank(this.rowFormat);
    }

    /**
     * 是否存在自动递增
     *
     * @return 结果
     */
    public boolean hasAutoIncrement() {
        return StringUtil.isNotBlank(this.autoIncrement);
    }

    /**
     * 是否存在表空间
     *
     * @return 结果
     */
    public boolean hasTableSpace() {
        return StringUtil.isNotBlank(this.tableSpace);
    }

    /**
     * 是否存在表类型
     *
     * @return 结果
     */
    public boolean hasType() {
        return StringUtil.isNotBlank(this.type);
    }

    /**
     * 是否存在无 rowid 标识
     *
     * @return 结果
     */
    public boolean hasWithoutRowid() {
        return StringUtil.isNotBlank(this.withoutRowid);
    }

    /**
     * 是否存在严格表标识
     *
     * @return 结果
     */
    public boolean hasStrict() {
        return StringUtil.isNotBlank(this.strict);
    }
}
