package cn.oyzh.easyshell.qa.driver;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.List;

/**
 * 数据库测试工具：方言适配器。
 *
 * <p>把各方言当前测试类里重复出现的样板（连接构造、scope、对象工厂、目录回读、
 * SQL 执行、标识符引用）收敛到一个接口，让上层场景可以用与方言无关的写法描述
 * 表编辑行为。新增方言只需实现本接口并注册到 {@code Drivers}，所有场景自动复用。</p>
 *
 * <p>对应两层执行：{@link #previewCreate}/{@link #previewAlter} 是无需数据库的
 * SQL 预览层；{@link #saveCreate}/{@link #saveAlter} 是真实库层，对应 UI 表设计页
 * 保存最终落到的 {@code client.createTable / alertTable}。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public interface DbDriver extends AutoCloseable {

    @Override
    void close();

    /**
     * 方言标识（矩阵行名）
     *
     * @return 标识
     */
    String id();

    /**
     * 方言枚举
     *
     * @return 方言
     */
    DBDialect dialect();

    /**
     * 打开真实数据库（临时文件库或容器连接）。
     *
     * @throws Throwable 打开失败
     */
    void open() throws Throwable;

    /**
     * 获取底层客户端（真实库层入口）。
     *
     * @return 客户端
     */
    DBClient client();

    /**
     * 作用域库名（目录查询 / 参数注入用）。
     *
     * @return 库名，可为 null
     */
    String dbName();

    /**
     * 作用域模式名（目录查询 / 参数注入用）。
     *
     * @return 模式名，可为 null
     */
    String schema();

    // ------------------------------------------------------------------
    // 能力开关：区分「产品缺陷」与「数据库能力限制」，限制显式记 SKIP 而非静默跳过。
    // ------------------------------------------------------------------

    /**
     * 该方言目录是否回读并保留列注释。
     */
    default boolean supportsColumnComment() {
        return true;
    }

    /**
     * 该方言目录是否回读列长度（SQLite 动态类型不回读 VARCHAR 长度）。
     */
    default boolean supportsColumnSizeReadback() {
        return true;
    }

    /**
     * 该方言目录是否回读并保留表注释。
     */
    default boolean supportsTableComment() {
        return false;
    }

    /**
     * 读取表注释；不支持回读的方言返回 null。
     */
    default String readTableComment(String tableName) {
        return null;
    }

    /**
     * 在改表参数上写入表注释。方言需保证表对象的原始快照正确标记变更。
     */
    default void setAlertComment(DBTableAlertParam<?> param, String comment) {
        // 默认不支持，空实现。
    }

    /**
     * 该方言是否支持生成列/虚拟列。
     */
    default boolean supportsGeneratedColumn() {
        return false;
    }

    /**
     * 该方言是否支持已建表的生成列修改（表达式/生成属性切换）。
     */
    default boolean supportsGeneratedAlter() {
        return false;
    }

    /**
     * 该方言目录是否回读生成列标记与表达式。
     */
    default boolean supportsGeneratedReadback() {
        return false;
    }

    /**
     * 配置生成列；expression 为 null 时还原为普通列。
     */
    default void configureGenerated(DBColumn column, String expression, String storage) {
        if (expression == null || expression.isBlank()) {
            column.setGenerated(false);
            column.setGeneratedExpression(null);
            column.setGeneratedStorage(null);
        } else {
            column.setGenerated(true);
            column.setGeneratedExpression(expression);
            column.setGeneratedStorage(storage);
        }
    }

    /**
     * 该方言是否支持字段自增（UI 字段扩展面板的 autoIncrement）。
     */
    default boolean supportsAutoIncrement() {
        return false;
    }

    /**
     * 配置字段自增属性；UI 会按字段类型显示/隐藏该控件。
     */
    default void configureAutoIncrement(DBColumn column, boolean autoIncrement) {
        // 默认不支持。
    }

    /**
     * 该方言是否回读并按字段位置排序（UI 上移/下移按钮写入 position）。
     */
    default boolean supportsColumnPosition() {
        return false;
    }

    /**
     * 该方言是否支持字段级排序规则（SQLite 的 COLLATE、MySQL 的 collation 等）。
     */
    default boolean supportsColumnCollation() {
        return false;
    }

    /**
     * 配置字段级排序规则；null/空串表示不设置。
     */
    default void configureColumnCollation(DBColumn column, String collation) {
        // 默认不支持。
    }

    /**
     * 该方言是否支持「随当前时间戳更新」（UI currentTimestamp 复选框）。
     */
    default boolean supportsUpdateOnCurrentTimestamp() {
        return false;
    }

    /**
     * 将任意类型表达式转换为文本的 SQL 片段，供测试回读非字符列。
     *
     * @param expr 表达式
     * @return 转文本表达式
     */
    default String castToText(String expr) {
        return "CAST(" + expr + " AS VARCHAR(32672))";
    }

    /**
     * 重复执行同一唯一索引 DDL 是否会被数据库拒绝。
     *
     * @return 会被拒绝返回 true
     */
    default boolean supportsDuplicateIndexRejection() {
        return true;
    }

    /**
     * 该方言是否支持修改字段类型/精度（ALTER COLUMN SET DATA TYPE 覆盖类型转换与精度变更）。
     */
    default boolean supportsColumnTypeAlter() {
        return true;
    }

    /**
     * 该方言是否支持缩短字段长度（如 VARCHAR 长度由大变小时通过 ALTER 收缩）。
     */
    default boolean supportsColumnSizeShrink() {
        return true;
    }

    /**
     * 该方言是否支持在已建表上切换自增属性（创建后取消或开启自增）。
     */
    default boolean supportsAutoIncrementAlter() {
        return true;
    }

    /**
     * 该方言是否支持 BEFORE 触发器内执行 INSERT/UPDATE/DELETE 数据修改语句。
     */
    default boolean supportsBeforeTriggerDml() {
        return true;
    }

    /**
     * 配置「随当前时间戳更新」。
     */
    default void configureUpdateOnCurrentTimestamp(DBColumn column, boolean value) {
        // 默认不支持。
    }

    /**
     * 该方言选项面板是否支持表级约束文本域。
     */
    default boolean supportsTableConstraints() {
        return false;
    }

    /**
     * 写入表级约束文本（对应 H2/SQLite 选项面板的 constraints）。
     */
    default void setTableConstraints(DBTable table, String constraints) {
        // 默认不支持。
    }

    /**
     * SQLite WITHOUT ROWID 表选项。
     */
    default boolean supportsWithoutRowId() {
        return false;
    }

    default void setWithoutRowId(DBTable table, boolean value) {
        // 默认不支持。
    }

    /**
     * SQLite STRICT 表选项。
     */
    default boolean supportsStrictTable() {
        return false;
    }

    default void setStrictTable(DBTable table, boolean value) {
        // 默认不支持。
    }

    /**
     * 该方言是否支持列级唯一约束（而非独立唯一索引）。
     */
    default boolean supportsColumnUnique() {
        return false;
    }

    /**
     * 设置列级唯一约束。
     */
    default void setColumnUnique(DBColumn column, boolean unique) {
        // 默认不支持，空实现。
    }

    /**
     * 该方言是否支持列级检查约束。
     */
    default boolean supportsColumnCheck() {
        return false;
    }

    /**
     * 设置列级检查约束。
     */
    default void setColumnCheck(DBColumn column, String clause) {
        // 默认不支持，空实现。
    }

    /**
     * 该方言是否支持表级检查约束（SQLite/H2 均支持）。
     */
    default boolean supportsCheck() {
        return true;
    }

    /**
     * 该方言是否支持外键。
     */
    default boolean supportsForeignKey() {
        return true;
    }

    /**
     * 该方言索引是否支持唯一性。
     */
    default boolean supportsIndexUnique() {
        return true;
    }

    /**
     * 该方言索引是否支持类型（H2 有 NORMAL/HASH/SPATIAL；SQLite 仅 NORMAL）。
     */
    default boolean supportsIndexType() {
        return false;
    }

    /**
     * 设置索引类型（方言相关）。不支持的方言为空实现。
     *
     * @param index 索引对象
     * @param type  类型（如 H2 的 HASH）
     */
    default void setIndexType(DBIndex index, String type) {
        // 默认不支持，空实现。
    }

    /**
     * 该方言索引是否支持注释（H2/SQLite 均不支持，故默认 false）。
     */
    default boolean supportsIndexComment() {
        return false;
    }

    /**
     * 该方言触发器是否支持触发方式（BEFORE/AFTER + INSERT/UPDATE/DELETE）。
     */
    default boolean supportsTriggerPolicy() {
        return true;
    }

    // ------------------------------------------------------------------
    // 对象工厂：返回方言具体对象，场景只依赖通用接口。
    // ------------------------------------------------------------------

    /**
     * 新建方言表对象。
     */
    DBTable newTable(String name);

    /**
     * 新建方言列对象。
     */
    DBColumn newColumn(String name);

    /**
     * 新建方言索引对象（definition 驱动）。
     *
     * @param tableName 表名
     * @param name      索引名
     * @param column    索引列
     * @param unique    是否唯一
     */
    DBIndex newIndex(String tableName, String name, String column, boolean unique);

    /**
     * 新建方言触发器对象（definition 驱动）。
     *
     * @param tableName  表名
     * @param name       触发器名
     * @param policy     触发方式（如 AFTER INSERT）
     * @param definition 触发体 SQL
     */
    DBTrigger newTrigger(String tableName, String name, String policy, String definition);

    /**
     * 生成方言合法的触发器定义主体：向日志表写入一个事件标记。
     *
     * <p>H2 为单条 SQL 语句，SQLite 需 BEGIN...END 包裹，差异封装在适配器内。</p>
     *
     * @param logTable 日志表名
     * @param event    事件标记
     * @return 触发体定义
     */
    String triggerBody(String logTable, String event);

    /**
     * 新建方言检查约束对象。
     *
     * @param name   约束名
     * @param clause 约束子语句
     */
    DBCheck newCheck(String name, String clause);

    /**
     * 新建方言外键对象。
     *
     * @param name         约束名
     * @param column       本表列
     * @param refTable     引用表
     * @param refColumn    引用列
     * @param deletePolicy 删除策略（CASCADE / RESTRICT / NO ACTION）
     */
    DBForeignKey newForeignKey(String name, String column, String refTable,
                               String refColumn, String deletePolicy);

    // ------------------------------------------------------------------
    // 参数构造：全量版本可同时携带字段与四类约束对象。
    // ------------------------------------------------------------------

    /**
     * 构造建表参数（含 scope 注入）。
     */
    DBTableCreateParam<?> createParam(String tableName, String comment, List<DBColumn> columns,
                                      List<DBIndex> indexes, List<DBTrigger> triggers,
                                      List<DBCheck> checks, List<DBForeignKey> foreignKeys);

    /**
     * 构造改表参数（含 scope、原主键注入）。
     */
    DBTableAlertParam<?> alertParam(String tableName, List<DBColumn> columns,
                                    List<DBIndex> indexes, List<DBTrigger> triggers,
                                    List<DBCheck> checks, List<DBForeignKey> foreignKeys);

    /**
     * 仅字段的建表参数（兼容旧场景）。
     */
    default DBTableCreateParam<?> createParam(String tableName, String comment, List<DBColumn> columns) {
        return this.createParam(tableName, comment, columns,
                List.of(), List.of(), List.of(), List.of());
    }

    /**
     * 仅字段的改表参数（兼容旧场景）。
     */
    default DBTableAlertParam<?> alertParam(String tableName, List<DBColumn> columns) {
        return this.alertParam(tableName, columns,
                List.of(), List.of(), List.of(), List.of());
    }

    // ------------------------------------------------------------------
    // SQL 预览层（无需数据库）
    // ------------------------------------------------------------------

    String previewCreate(DBTableCreateParam<?> param);

    String previewAlter(DBTableAlertParam<?> param);

    // ------------------------------------------------------------------
    // 真实库层保存入口：对应 UI 表设计页保存最终落到的 client 方法。
    // ------------------------------------------------------------------

    /**
     * 保存建表（含索引/触发器/检查/外键）。
     */
    void saveCreate(DBTableCreateParam<?> param);

    /**
     * 保存改表（含字段与四类约束变更）。
     *
     * @param param        改表参数
     * @param originalName 原表名（改名场景使用，通常等于当前表名）
     */
    void saveAlter(DBTableAlertParam<?> param, String originalName);

    // ------------------------------------------------------------------
    // 目录回读
    // ------------------------------------------------------------------

    List<DBColumn> readColumns(String tableName);

    List<DBIndex> readIndexes(String tableName);

    List<DBTrigger> readTriggers(String tableName);

    List<DBCheck> readChecks(String tableName);

    List<DBForeignKey> readForeignKeys(String tableName);

    // ------------------------------------------------------------------
    // SQL 执行与清理
    // ------------------------------------------------------------------

    /**
     * 执行一条 SQL（数据行为 / 清理），失败抛异常。
     */
    void execute(String sql);

    /**
     * 执行 SQL 并返回结果（用于断言约束违反等失败场景）。
     */
    DBQueryResults<? extends DBQueryResult> executeResult(String sql);

    void dropTableIfExists(String tableName);

    String quote(String name);

    /**
     * 该方言是否可用（不可用时矩阵记为跳过，不静默假绿）。
     */
    default boolean available() {
        return true;
    }
}
