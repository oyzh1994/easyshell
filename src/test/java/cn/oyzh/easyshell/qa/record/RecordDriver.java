package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * 记录页测试方言适配器。
 *
 * <p>在表设计用的 {@link DbDriver} 之上叠加「记录页」能力：构造与 UI 相同的真实树节点
 * target（表/视图），并提供方言差异的能力开关。场景用与方言无关的写法描述增删改查、
 * 过滤与分页行为。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public interface RecordDriver {

    /**
     * 底层表设计驱动（复用真实库/执行/回读）。
     *
     * @return 驱动
     */
    DbDriver db();

    /**
     * 方言标识（矩阵行名）。
     *
     * @return 标识
     */
    String id();

    /**
     * 建表夹具：创建一张带指定列定义的表。DDL 由场景给出，方言只负责执行。
     *
     * @param tableName 表名
     * @param columnsDef 列定义片段（含类型/约束）
     */
    void createTable(String tableName, String columnsDef);

    /**
     * 建视图夹具。
     *
     * @param viewName 视图名
     * @param selectSql SELECT 语句（不含 CREATE VIEW ... AS）
     */
    void createView(String viewName, String selectSql);

    /**
     * 删除表（若存在）。
     *
     * @param tableName 表名
     */
    void dropTable(String tableName);

    /**
     * 删除视图（若存在）。
     *
     * @param viewName 视图名
     */
    void dropView(String viewName);

    /**
     * 构造表记录 target（真实树节点，与 UI 一致）。
     *
     * @param tableName 表名
     * @return target
     */
    ShellRecordTarget tableTarget(String tableName);

    /**
     * 构造视图记录 target（真实树节点，与 UI 一致）。
     *
     * @param viewName 视图名
     * @return target
     */
    ShellRecordTarget viewTarget(String viewName);

    /**
     * 回读：执行标量查询（SQL 需含别名 value）。
     *
     * @param sql SQL
     * @return 字符串值
     */
    String scalar(String sql);

    /**
     * 回读：执行计数查询。
     *
     * @param sql SQL
     * @return 计数值
     */
    long count(String sql);

    /**
     * 执行 DDL/DML（失败抛异常）。
     *
     * @param sql SQL
     */
    void exec(String sql);

    /**
     * 限定表名（用于手写回读 SQL）。
     *
     * @param name 对象名
     * @return 限定名
     */
    String qualified(String name);

    /**
     * 构造一个记录过滤条件（方言具体类型）。
     *
     * @param column    字段
     * @param condition 条件（如 {@code DBEqCondition.of(dialect())}）
     * @param value     值
     * @return 过滤器
     */
    DBRecordFilter newFilter(DBColumn column, DBCondition condition, Object value);

    /**
     * 自增主键列的 DDL 片段（含列名、类型、PRIMARY KEY）。
     *
     * @return DDL 片段
     */
    String autoIncrementColumnDdl();

    /**
     * 普通主键列的 DDL 片段（含列名、类型、PRIMARY KEY）。
     *
     * <p>DB2 要求主键列显式 NOT NULL，其余方言由 PRIMARY KEY 隐式约束即可。</p>
     *
     * @return DDL 片段
     */
    default String primaryKeyColumnDdl() {
        return "\"ID\" INT PRIMARY KEY";
    }

    /**
     * 该方言是否原生支持简单视图写入。
     * <p>
     * 除 SQLite 等原生只读视图的方言外，简单单表视图默认应可直接新增、编辑、删除；
     * 矩阵按此默认能力要求视图记录页可编辑，仅原生不支持的方言显式覆写为 false。</p>
     *
     * @return 支持返回 true
     */
    default boolean supportsUpdatableView() {
        return true;
    }

    /**
     * 该方言是否允许直接更新主键列。
     *
     * @return 支持返回 true
     */
    default boolean supportsUpdatePrimaryKey() {
        return true;
    }

    /**
     * 该方言是否支持 UUID 字面量。
     *
     * @return 支持返回 true
     */
    default boolean supportsUuidLiteral() {
        return false;
    }

    /**
     * 该方言是否支持 JSON 字面量。
     *
     * @return 支持返回 true
     */
    default boolean supportsJsonLiteral() {
        return false;
    }

    /**
     * 该方言是否可用纯 SQL 建触发器（无需 Java 触发器类）。
     *
     * @return 支持返回 true
     */
    default boolean supportsSqlTrigger() {
        return false;
    }

    /**
     * 创建 SQL 触发器时调用触发器函数的执行关键字。
     *
     * @return EXECUTE FUNCTION 或 EXECUTE PROCEDURE
     */
    default String triggerExecuteKeyword() {
        return "EXECUTE FUNCTION";
    }

    /**
     * 该方言是否支持生成列（GENERATED ALWAYS AS）的表达式回读与写入过滤。
     *
     * @return 支持返回 true
     */
    default boolean supportsGeneratedColumns() {
        return this.supportsGeneratedColumn();
    }

    /**
     * 该方言是否支持外键与 CHECK 约束（含级联删除）。
     *
     * @return 支持返回 true
     */
    default boolean supportsReferentialConstraints() {
        return true;
    }

    /**
     * TIMESTAMP 列是否允许显式写入 NULL。
     * MySQL 在 explicit_defaults_for_timestamp=OFF 时 TIMESTAMP 隐式为 NOT NULL DEFAULT CURRENT_TIMESTAMP。
     *
     * @return 允许返回 true
     */
    default boolean supportsNullableTimestamp() {
        return true;
    }

    /**
     * 字符串列类型。SQLServer 必须用 NVARCHAR 才能原样往返中文/emoji。
     *
     * @param length 长度
     * @return 列类型片段
     */
    default String stringType(int length) {
        return "VARCHAR(" + length + ")";
    }

    /**
     * 布尔列类型。不含布尔原生类型的方言用数值列承载，断言按布尔语义比较。
     *
     * @return 列类型片段
     */
    default String booleanType() {
        return "BOOLEAN";
    }

    /**
     * 日期时间列类型。SQLServer 的 TIMESTAMP 是 rowversion，不能用作普通日期列。
     *
     * @return 列类型片段
     */
    default String timestampType() {
        return "TIMESTAMP";
    }

    /**
     * 长整数列类型。Oracle 没有 BIGINT，需映射为 NUMBER(19)。
     *
     * @return 列类型片段
     */
    default String bigIntType() {
        return "BIGINT";
    }

    /**
     * 日期时间字面量。Oracle DATE 默认格式不接受 'YYYY-MM-DD HH24:MI:SS'。
     *
     * @param value 日期时间文本
     * @return 方言字面量
     */
    default String dateLiteral(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    /**
     * 绑定到日期时间列的值对象。Oracle 绑定字符串会触发 ORA-01843。
     *
     * @param text 日期时间文本
     * @return 可绑定值
     */
    default Object timestampValue(String text) {
        return text;
    }

    /**
     * 方言是否支持生成列/计算列。
     *
     * @return 支持返回 true
     */
    default boolean supportsGeneratedColumn() {
        return true;
    }

    /**
     * 生成列 DDL。各方言语法不同（计算列无类型、STORED/VIRTUAL/PERSISTED 后缀）。
     *
     * @param name       列名
     * @param type       数据类型（计算列方言可忽略）
     * @param expression 表达式（不含外层括号）
     * @return 列定义片段
     */
    default String generatedColumnDdl(String name, String type, String expression) {
        return name + " " + type + " GENERATED ALWAYS AS (" + expression + ")";
    }

    /**
     * 是否允许 INSERT 显式给自增/identity 列赋值。
     * SQLServer/达梦需要 IDENTITY_INSERT，DB2 GENERATED ALWAYS 直接拒绝。
     *
     * @return 支持返回 true
     */
    default boolean supportsExplicitIdentityInsert() {
        return true;
    }
}
