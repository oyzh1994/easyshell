package cn.oyzh.easyshell.db.routine;

import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdQueryEditor;
import cn.oyzh.easyshell.query.iris.ShellIrisQueryEditor;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryEditor;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryEditor;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryEditor;
import cn.oyzh.easyshell.query.h2.ShellH2QueryEditor;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryEditor;
import cn.oyzh.easyshell.query.derby.ShellDerbyQueryEditor;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryEditor;
import cn.oyzh.easyshell.query.dolt.ShellDoltQueryEditor;
import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseQueryEditor;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxQueryEditor;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryEditor;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryEditor;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryEditor;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussQueryEditor;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryEditor;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBQueryEditor;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryEditor;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.db.routine.DBRoutineParam;

/**
 * 存储例程（函数/过程）设计目标的公共契约。
 * <p>
 * 统一的函数/过程设计页只依赖本接口及其子接口：作用域信息、定义编辑器、补全绑定、
 * 高级特性面板 FXML 等共性都收敛在这里；函数/过程各自的 CRUD 与 SQL 预览由
 * {@link ShellFunctionTarget} / {@link ShellProcedureTarget} 声明。方言作用域节点实现
 * 子接口即可复用统一设计页。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public interface ShellRoutineTarget extends DBDialectObject {

    /**
     * 获取所属库名称
     *
     * @return 库名称
     */
    String dbName();

    /**
     * 获取所属模式名称
     *
     * @return 模式名称
     */
    String schema();

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    String connectName();

    /**
     * 创建函数/过程定义编辑器
     *
     * @return 编辑器实例
     */
    default ShellQueryEditor newDefinitionEditor() {
        DBDialect dialect = this.getDialect();
        if (dialect == null) {
            return null;
        }
        return switch (dialect) {
            case MYSQL -> new ShellMysqlQueryEditor();
            case MARIADB -> new ShellMariadbQueryEditor();
            case DOLT -> new ShellDoltQueryEditor();
            case GREATSQL -> new ShellGreatsqlQueryEditor();
            case OCEANBASE -> new ShellOceanbaseQueryEditor();
            case POLARDBX -> new ShellPolardbxQueryEditor();
            case POSTGRESQL -> new ShellPostgresqlQueryEditor();
            case OPENGAUSS -> new ShellOpenGaussQueryEditor();
            case KINGBASE -> new ShellKingbaseQueryEditor();
            case COCKROACHDB -> new ShellCockroachDBQueryEditor();
            case ORACLE -> new ShellOracleQueryEditor();
            case SQLSERVER -> new ShellSqlServerQueryEditor();
            case DB2 -> new ShellDb2QueryEditor();
            case DAMENG -> new ShellDamengQueryEditor();
            case FIREBIRD -> new ShellFirebirdQueryEditor();
            case IRIS -> new ShellIrisQueryEditor();
            case H2 -> new ShellH2QueryEditor();
            case HSQLDB -> new ShellHsqldbQueryEditor();
            case DERBY -> new ShellDerbyQueryEditor();
            default -> null;
        };
    }

    /**
     * 绑定定义编辑器的补全上下文。
     * <p>
     * 默认按统一查询目标绑定；无法转换为查询目标的方言节点由实现方覆写。
     *
     * @param editor 定义编辑器
     */
    default void bindRoutineCompletion(ShellQueryEditor editor) {
        if (editor == null) {
            return;
        }
        editor.bindCompletion(this);
    }

    /**
     * 新建方言例程参数对象
     *
     * @param functionParam 是否函数参数（函数参数模式只允许 IN）
     * @return 参数对象
     */
    DBRoutineParam newRoutineParam(boolean functionParam);

    /**
     * 新建方言返回值参数对象
     *
     * @return 返回值参数对象
     */
    default DBRoutineParam newReturnParam() {
        return this.newRoutineParam(true);
    }

    /**
     * 初始化方言参数对象（设置是否函数参数、绑定客户端等方言特化状态）
     *
     * @param param         参数对象
     * @param functionParam 是否函数参数
     */
    void initRoutineParam(DBRoutineParam param, boolean functionParam);

    /**
     * 是否支持例程注释。
     * <p>
     * 只有 MySQL/MariaDB 的 CREATE/ALTER FUNCTION/PROCEDURE 生成器写入 {@code COMMENT}，
     * 且 {@code INFORMATION_SCHEMA.ROUTINES.ROUTINE_COMMENT} 可回读注释；其余方言的例程
     * 生成与回读均未实现注释，设计页应移除注释页签，避免编辑后保存无效。
     *
     * @return 是否支持
     */
    default boolean supportRoutineComment() {
        DBDialect dialect = this.getDialect();
        return dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB || dialect == DBDialect.DOLT
                || dialect == DBDialect.GREATSQL || dialect == DBDialect.OCEANBASE || dialect == DBDialect.POLARDBX;
    }

    /**
     * 方言参数表是否展示 charset/collation 列（MySQL/MariaDB 为 true）
     *
     * @return 是否展示字符集列
     */
    default boolean showCharsetColumns() {
        DBDialect dialect = this.getDialect();
        return dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB || dialect == DBDialect.DOLT
                || dialect == DBDialect.GREATSQL || dialect == DBDialect.OCEANBASE || dialect == DBDialect.POLARDBX;
    }

    /**
     * 方言是否支持设计页的参数表。
     * <p>
     * H2 通过 Java 方法签名接收参数，SQLite 不支持例程参数表，统一设计页不应展示该页签。
     *
     * @return 是否支持参数表
     */
    default boolean supportRoutineParams() {
        DBDialect dialect = this.getDialect();
        return dialect != DBDialect.H2 && dialect != DBDialect.SQLITE;
    }

    /**
     * 方言是否支持设计页的定义编辑器（例程体/源码）。
     * <p>
     * Derby 的函数/过程只能绑定到 JVM classpath 上的 Java 方法（{@code EXTERNAL NAME}），
     * 不支持内联源码，方法名由高级面板维护；展示空定义页签只会误导用户输入源码。
     *
     * @return 是否支持定义编辑器
     */
    default boolean supportRoutineDefinition() {
        return this.getDialect() != DBDialect.DERBY;
    }

    ///**
    // * 读取方言例程的参数列表。
    // * <p>
    // * 参数列表的具体泛型由方言对象决定（如 {@code List<PostgresqlRoutineParam>}），
    // * 公共契约只按 {@link DBRoutineParam} 读取，避免把方言类型泄漏到统一设计页。
    // *
    // * @param routine 方言例程对象
    // * @return 参数列表，读取失败返回 {@code null}
    // */
    //@SuppressWarnings("unchecked")
    //default List<DBRoutineParam> routineParams(DBRoutine routine) {
    //    Object value = ShellRoutineTarget.readProperty(routine, "getParams");
    //    return value instanceof List<?> list ? (List<DBRoutineParam>) list : null;
    //}
    //
    ///**
    // * 将公共参数列表写回方言例程对象。
    // *
    // * @param routine 方言例程对象
    // * @param params  参数列表
    // */
    //default void setRoutineParams(DBRoutine routine, List<? extends DBRoutineParam> params) {
    //    ShellRoutineTarget.writeProperty(routine, "setParams", params);
    //}
    //
    ///**
    // * 读取 JavaBean 属性，供方言差异的统一适配使用。
    // *
    // * @param bean   对象
    // * @param getter getter 名称
    // * @return 属性值，读取失败返回 {@code null}
    // */
    //static Object readProperty(Object bean, String getter) {
    //    if (bean == null) {
    //        return null;
    //    }
    //    try {
    //        Method method = bean.getClass().getMethod(getter);
    //        return method.invoke(bean);
    //    } catch (Exception ignored) {
    //        return null;
    //    }
    //}
    //
    ///**
    // * 写入 JavaBean 属性，供方言差异的统一适配使用。
    // *
    // * @param bean   对象
    // * @param setter setter 名称
    // * @param value  属性值
    // */
    //static void writeProperty(Object bean, String setter, Object value) {
    //    if (bean == null) {
    //        return;
    //    }
    //    try {
    //        for (Method method : bean.getClass().getMethods()) {
    //            if (method.getName().equals(setter) && method.getParameterCount() == 1) {
    //                method.invoke(bean, value);
    //                return;
    //            }
    //        }
    //    } catch (Exception ignored) {
    //        // 方言对象没有该属性时跳过
    //    }
    //}
}
