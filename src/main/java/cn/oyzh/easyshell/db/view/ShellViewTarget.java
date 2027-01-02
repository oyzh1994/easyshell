package cn.oyzh.easyshell.db.view;

import cn.oyzh.easyshell.query.cratedb.ShellCrateDBQueryEditor;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixQueryEditor;
import cn.oyzh.easyshell.phoenix.generator.view.PhoenixViewCreateSqlGenerator;
import cn.oyzh.easyshell.phoenix.generator.view.PhoenixViewAlertSqlGenerator;
import cn.oyzh.easyshell.cratedb.generator.view.CrateDBViewCreateSqlGenerator;
import cn.oyzh.easyshell.cratedb.generator.view.CrateDBViewAlertSqlGenerator;
import cn.oyzh.easyshell.access.generator.view.AccessViewAlertSqlGenerator;
import cn.oyzh.easyshell.access.generator.view.AccessViewCreateSqlGenerator;
import cn.oyzh.easyshell.clickhouse.generator.view.ClickhouseViewAlertSqlGenerator;
import cn.oyzh.easyshell.clickhouse.generator.view.ClickhouseViewCreateSqlGenerator;
import cn.oyzh.easyshell.duckdb.generator.view.DuckdbViewAlertSqlGenerator;
import cn.oyzh.easyshell.duckdb.generator.view.DuckdbViewCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.view.Db2ViewAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.view.Db2ViewCreateSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.view.FirebirdViewAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.view.FirebirdViewCreateSqlGenerator;
import cn.oyzh.easyshell.questdb.generator.view.QuestdbViewAlertSqlGenerator;
import cn.oyzh.easyshell.questdb.generator.view.QuestdbViewCreateSqlGenerator;
import cn.oyzh.easyshell.hive.generator.view.HiveViewCreateSqlGenerator;
import cn.oyzh.easyshell.hive.generator.view.HiveViewAlertSqlGenerator;
import cn.oyzh.easyshell.trino.generator.view.TrinoViewCreateSqlGenerator;
import cn.oyzh.easyshell.trino.generator.view.TrinoViewAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.view.IrisViewAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.view.IrisViewCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.view.DamengViewAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.view.DamengViewCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.view.H2ViewAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.view.DerbyViewAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.view.DerbyViewCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.view.H2ViewCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.view.HsqldbViewAlertSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.view.HsqldbViewCreateSqlGenerator;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.mariadb.generator.view.MariadbViewAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.generator.view.MariadbViewCreateSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.view.OceanbaseViewAlertSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.view.OceanbaseViewCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.view.PolardbxViewAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.view.PolardbxViewCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.view.MysqlViewAlertSqlGenerator;
import cn.oyzh.easyshell.tidb.generator.view.TidbViewAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.view.DoltViewAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.view.GreatsqlViewAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.view.MysqlViewCreateSqlGenerator;
import cn.oyzh.easyshell.tidb.generator.view.TidbViewCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.view.DoltViewCreateSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.view.GreatsqlViewCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.view.OracleViewAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.view.OracleViewCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.view.PostgresqlViewAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.view.OpenGaussViewAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.view.PostgresqlViewCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.view.OpenGaussViewCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.view.KingbaseViewAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.view.CockroachDBViewAlertSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.view.KingbaseViewCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.view.CockroachDBViewCreateSqlGenerator;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.access.ShellAccessQueryEditor;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryEditor;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdQueryEditor;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryEditor;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryEditor;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryEditor;
import cn.oyzh.easyshell.query.trino.ShellTrinoQueryEditor;
import cn.oyzh.easyshell.query.iris.ShellIrisQueryEditor;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryEditor;
import cn.oyzh.easyshell.query.duckdb.ShellDuckdbQueryEditor;
import cn.oyzh.easyshell.query.clickhouse.ShellClickhouseQueryEditor;
import cn.oyzh.easyshell.query.h2.ShellH2QueryEditor;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryEditor;
import cn.oyzh.easyshell.query.derby.ShellDerbyQueryEditor;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryEditor;
import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseQueryEditor;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxQueryEditor;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryEditor;
import cn.oyzh.easyshell.query.tidb.ShellTidbQueryEditor;
import cn.oyzh.easyshell.query.dolt.ShellDoltQueryEditor;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryEditor;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryEditor;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryEditor;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussQueryEditor;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryEditor;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBQueryEditor;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryEditor;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryEditor;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.view.SqlServerViewAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.view.SqlServerViewCreateSqlGenerator;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * 视图设计目标（数据库节点或模式节点）
 * <p>
 * 公共视图设计页只依赖本接口：视图的查询、创建、修改继续走 DBClient 统一入口；定义编辑器、
 * 补全绑定、高级特性面板与预览 SQL 等方言差异都收敛在本接口的默认实现里，按
 * {@link #getDialect()} 分派到各方言自己的编辑器与生成器。作用域节点只需声明实现本接口，
 * 即可复用公共视图设计页。
 * <p>
 * 视图 CRUD 方法与 {@code ShellDBScopeTarget} 同名以避免重复默认方法冲突，调用方使用
 * {@code design*} 前缀方法。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public interface ShellViewTarget<C extends ShellBaseClient & DBClient> extends DBDialectObject {

    /**
     * 获取数据库客户端
     *
     * @return 客户端
     */
    C client();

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
     * 获取视图分组树节点（新建成功后挂树用）
     *
     * @return 视图分组节点
     */
    ShellDBViewsTreeItem<?> getViewTypeChild();

    /**
     * 新建视图对象
     *
     * @return 视图对象
     */
    DBView newView();

    /**
     * 获取对应的树节点（发布结构变更事件用）
     *
     * @return 树节点
     */
    default ShellDBTreeItem<?, ?> treeItem() {
        return this instanceof ShellDBTreeItem<?, ?> item ? item : null;
    }

    /**
     * 查询视图
     *
     * @param viewName 视图名称
     * @param <V>      视图类型
     * @return 视图对象
     */
    @SuppressWarnings("unchecked")
    default <V extends DBView> V designSelectView(String viewName) {
        return (V) this.client().selectView(this.client().viewParam(this.dbName(), this.schema(), viewName));
    }

    /**
     * 创建视图
     *
     * @param view 视图对象
     * @param <V>  视图类型
     */
    default <V extends DBView> void designCreateView(V view) {
        DBViewCreateParam<V> param = new DBViewCreateParam<>(view);
        param.setView(view);
        this.client().applyScope(param, this.dbName(), this.schema());
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param view 视图对象
     * @param <V>  视图类型
     */
    default <V extends DBView> void designAlertView(V view) {
        DBViewAlertParam<V> param = new DBViewAlertParam<>(view);
        param.setView(view);
        this.client().applyScope(param, this.dbName(), this.schema());
        this.client().alertView(param);
    }

    /**
     * 创建视图定义编辑器
     *
     * @return 编辑器实例
     */
    default ShellQueryEditor newViewDefinitionEditor() {
        DBDialect dialect = this.getDialect();
        if (dialect == null) {
            return null;
        }
        return switch (dialect) {
            case MYSQL -> new ShellMysqlQueryEditor();
            case MARIADB -> new ShellMariadbQueryEditor();
            case TIDB -> new ShellTidbQueryEditor();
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
            case SQLITE -> new ShellSqliteQueryEditor();
            case ACCESS -> new ShellAccessQueryEditor();
            case DUCKDB -> new ShellDuckdbQueryEditor();
            case CLICKHOUSE -> new ShellClickhouseQueryEditor();
            case CRATEDB -> new ShellCrateDBQueryEditor();
            case QUESTDB -> new ShellQuestdbQueryEditor();
            case INFLUXDB -> new ShellInfluxdbQueryEditor();
            case PHOENIX -> new ShellPhoenixQueryEditor();
            case HIVE -> new ShellHiveQueryEditor();
            case TRINO -> new ShellTrinoQueryEditor();
            default -> null;
        };
    }

    /**
     * 绑定定义编辑器的补全上下文
     * <p>
     * 默认按统一查询目标绑定；方言作用域节点无法转换为查询目标时
     * （如 H2 模式节点），由该方言的 Target 覆写本方法。
     *
     * @param editor 定义编辑器
     */
    default void bindViewCompletion(ShellQueryEditor editor) {
        if (editor == null) {
            return;
        }
        editor.bindCompletion(this);
    }

    /**
     * 是否支持视图注释。
     * <p>
     * MySQL/MariaDB 的 {@code CREATE [OR REPLACE] VIEW} 语法没有 {@code COMMENT} 子句，
     * 视图本身也没有可持久化的注释，{@code information_schema.TABLES.TABLE_COMMENT} 恒为
     * {@code "VIEW"}；H2/SQLite 的视图 SQL 生成器同样不写注释。这些方言的视图设计页应隐藏
     * 注释页签，避免出现“能编辑却保存不上”的假象。
     *
     * @return 支持视图注释返回 true
     */
    default boolean supportViewComment() {
        DBDialect dialect = this.getDialect();
        if (dialect == null) {
            return false;
        }
        return switch (dialect) {
            case MYSQL, MARIADB, TIDB, DOLT, GREATSQL, H2, HSQLDB, DERBY, SQLITE, ACCESS, OCEANBASE, POLARDBX, CLICKHOUSE, IRIS, CRATEDB, COCKROACHDB, QUESTDB, PHOENIX, HIVE, TRINO, INFLUXDB -> false;
            default -> true;
        };
    }

    /**
     * 方言高级特性面板 FXML 路径，{@code null} 表示无高级特性、不展示高级特性 Tab
     *
     * @return FXML 路径
     */
    default String viewAdvancedFxml() {
        return switch (this.getDialect()) {
            case MYSQL -> "/tabs/mysql/view/shellMysqlViewAdvanced.fxml";
            case MARIADB -> "/tabs/mariadb/view/shellMariadbViewAdvanced.fxml";
            case TIDB -> "/tabs/tidb/view/shellTidbViewAdvanced.fxml";
            case DOLT -> "/tabs/dolt/view/shellDoltViewAdvanced.fxml";
            case GREATSQL -> "/tabs/greatsql/view/shellGreatsqlViewAdvanced.fxml";
            case OCEANBASE -> "/tabs/oceanbase/view/shellOceanbaseViewAdvanced.fxml";
            case POLARDBX -> "/tabs/polardbx/view/shellPolardbxViewAdvanced.fxml";
            case POSTGRESQL -> "/tabs/postgresql/view/shellPostgresqlViewAdvanced.fxml";
            case OPENGAUSS -> "/tabs/opengauss/view/shellOpenGaussViewAdvanced.fxml";
            case KINGBASE -> "/tabs/kingbase/view/shellKingbaseViewAdvanced.fxml";
            case COCKROACHDB -> "/tabs/cockroachdb/view/shellCockroachDBViewAdvanced.fxml";
            case ORACLE -> "/tabs/oracle/view/shellOracleViewAdvanced.fxml";
            case DAMENG -> "/tabs/dameng/view/shellDamengViewAdvanced.fxml";
            case FIREBIRD -> "/tabs/firebird/view/shellFirebirdViewAdvanced.fxml";
            default -> null;
        };
    }

    /**
     * 生成创建预览 SQL（由各方言调用自己的生成器）
     *
     * @param param 创建参数
     * @return SQL
     */
    default String createViewSql(DBViewCreateParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBViewCreateSqlGenerator.generateSqlSingle(param, MysqlViewCreateSqlGenerator.class);
            case MARIADB -> DBViewCreateSqlGenerator.generateSqlSingle(param, MariadbViewCreateSqlGenerator.class);
            case TIDB -> DBViewCreateSqlGenerator.generateSqlSingle(param, TidbViewCreateSqlGenerator.class);
            case DOLT -> DBViewCreateSqlGenerator.generateSqlSingle(param, DoltViewCreateSqlGenerator.class);
            case GREATSQL -> DBViewCreateSqlGenerator.generateSqlSingle(param, GreatsqlViewCreateSqlGenerator.class);
            case OCEANBASE -> DBViewCreateSqlGenerator.generateSqlSingle(param, OceanbaseViewCreateSqlGenerator.class);
            case POLARDBX -> DBViewCreateSqlGenerator.generateSqlSingle(param, PolardbxViewCreateSqlGenerator.class);
            case POSTGRESQL -> DBViewCreateSqlGenerator.generateSqlSingle(param, PostgresqlViewCreateSqlGenerator.class);
            case OPENGAUSS -> DBViewCreateSqlGenerator.generateSqlSingle(param, OpenGaussViewCreateSqlGenerator.class);
            case KINGBASE -> DBViewCreateSqlGenerator.generateSqlSingle(param, KingbaseViewCreateSqlGenerator.class);
            case COCKROACHDB -> DBViewCreateSqlGenerator.generateSqlSingle(param, CockroachDBViewCreateSqlGenerator.class);
            case ORACLE -> DBViewCreateSqlGenerator.generateSqlSingle(param, OracleViewCreateSqlGenerator.class);
            case SQLSERVER -> DBViewCreateSqlGenerator.generateSqlSingle(param, SqlServerViewCreateSqlGenerator.class);
            case DB2 -> DBViewCreateSqlGenerator.generateSqlSingle(param, Db2ViewCreateSqlGenerator.class);
            case DAMENG -> DBViewCreateSqlGenerator.generateSqlSingle(param, DamengViewCreateSqlGenerator.class);
            case FIREBIRD -> DBViewCreateSqlGenerator.generateSqlSingle(param, FirebirdViewCreateSqlGenerator.class);
            case IRIS -> DBViewCreateSqlGenerator.generateSqlSingle(param, IrisViewCreateSqlGenerator.class);
            // 旧实现走严格生成入口，空定义预览会抛 IllegalArgumentException，原文注释保留待清理
            // case H2 -> H2ViewCreateSqlGenerator.generateSqlSingle(param);
            case H2 -> H2ViewCreateSqlGenerator.createViewPreview(param);
            case HSQLDB -> HsqldbViewCreateSqlGenerator.createViewPreview(param);
            case DERBY -> DBViewCreateSqlGenerator.generateSqlSingle(param, DerbyViewCreateSqlGenerator.class);
            case SQLITE -> DBViewCreateSqlGenerator.generateSqlSingle(param, SQLiteViewCreateSqlGenerator.class);
            case ACCESS -> DBViewCreateSqlGenerator.generateSqlSingle(param, AccessViewCreateSqlGenerator.class);
            case DUCKDB -> DBViewCreateSqlGenerator.generateSqlSingle(param, DuckdbViewCreateSqlGenerator.class);
            case CLICKHOUSE -> DBViewCreateSqlGenerator.generateSqlSingle(param, ClickhouseViewCreateSqlGenerator.class);
            case CRATEDB -> DBViewCreateSqlGenerator.generateSqlSingle(param, CrateDBViewCreateSqlGenerator.class);
            case QUESTDB -> DBViewCreateSqlGenerator.generateSqlSingle(param, QuestdbViewCreateSqlGenerator.class);
            case PHOENIX -> DBViewCreateSqlGenerator.generateSqlSingle(param, PhoenixViewCreateSqlGenerator.class);
            case HIVE -> DBViewCreateSqlGenerator.generateSqlSingle(param, HiveViewCreateSqlGenerator.class);
            case TRINO -> DBViewCreateSqlGenerator.generateSqlSingle(param, TrinoViewCreateSqlGenerator.class);
            default -> throw new UnsupportedOperationException("View create preview is not supported by " + this.getDialect());
        };
    }

    /**
     * 生成修改预览 SQL（由各方言调用自己的生成器）
     *
     * @param param 修改参数
     * @return SQL
     */
    default String alertViewSql(DBViewAlertParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBViewAlertSqlGenerator.generateSqlSingle(param, MysqlViewAlertSqlGenerator.class);
            case MARIADB -> DBViewAlertSqlGenerator.generateSqlSingle(param, MariadbViewAlertSqlGenerator.class);
            case TIDB -> DBViewAlertSqlGenerator.generateSqlSingle(param, TidbViewAlertSqlGenerator.class);
            case DOLT -> DBViewAlertSqlGenerator.generateSqlSingle(param, DoltViewAlertSqlGenerator.class);
            case GREATSQL -> DBViewAlertSqlGenerator.generateSqlSingle(param, GreatsqlViewAlertSqlGenerator.class);
            case OCEANBASE -> DBViewAlertSqlGenerator.generateSqlSingle(param, OceanbaseViewAlertSqlGenerator.class);
            case POLARDBX -> DBViewAlertSqlGenerator.generateSqlSingle(param, PolardbxViewAlertSqlGenerator.class);
            case POSTGRESQL -> DBViewAlertSqlGenerator.generateSqlSingle(param, PostgresqlViewAlertSqlGenerator.class);
            case OPENGAUSS -> DBViewAlertSqlGenerator.generateSqlSingle(param, OpenGaussViewAlertSqlGenerator.class);
            case KINGBASE -> DBViewAlertSqlGenerator.generateSqlSingle(param, KingbaseViewAlertSqlGenerator.class);
            case COCKROACHDB -> DBViewAlertSqlGenerator.generateSqlSingle(param, CockroachDBViewAlertSqlGenerator.class);
            case ORACLE -> DBViewAlertSqlGenerator.generateSqlSingle(param, OracleViewAlertSqlGenerator.class);
            case SQLSERVER -> DBViewAlertSqlGenerator.generateSqlSingle(param, SqlServerViewAlertSqlGenerator.class);
            case DB2 -> DBViewAlertSqlGenerator.generateSqlSingle(param, Db2ViewAlertSqlGenerator.class);
            case DAMENG -> DBViewAlertSqlGenerator.generateSqlSingle(param, DamengViewAlertSqlGenerator.class);
            case FIREBIRD -> DBViewAlertSqlGenerator.generateSqlSingle(param, FirebirdViewAlertSqlGenerator.class);
            case IRIS -> DBViewAlertSqlGenerator.generateSqlSingle(param, IrisViewAlertSqlGenerator.class);
            // 旧实现走严格生成入口，空定义预览会抛 IllegalArgumentException，原文注释保留待清理
            // case H2 -> H2ViewAlertSqlGenerator.generateSqlSingle(param);
            case H2 -> H2ViewAlertSqlGenerator.alertViewPreview(param);
            case HSQLDB -> HsqldbViewAlertSqlGenerator.alertViewPreview(param);
            case DERBY -> DBViewAlertSqlGenerator.generateSqlSingle(param, DerbyViewAlertSqlGenerator.class);
            case SQLITE -> DBViewAlertSqlGenerator.generateSqlSingle(param, SQLiteViewAlertSqlGenerator.class);
            case ACCESS -> DBViewAlertSqlGenerator.generateSqlSingle(param, AccessViewAlertSqlGenerator.class);
            case DUCKDB -> DBViewAlertSqlGenerator.generateSqlSingle(param, DuckdbViewAlertSqlGenerator.class);
            case CLICKHOUSE -> DBViewAlertSqlGenerator.generateSqlSingle(param, ClickhouseViewAlertSqlGenerator.class);
            case CRATEDB -> DBViewAlertSqlGenerator.generateSqlSingle(param, CrateDBViewAlertSqlGenerator.class);
            case QUESTDB -> DBViewAlertSqlGenerator.generateSqlSingle(param, QuestdbViewAlertSqlGenerator.class);
            case PHOENIX -> DBViewAlertSqlGenerator.generateSqlSingle(param, PhoenixViewAlertSqlGenerator.class);
            case HIVE -> DBViewAlertSqlGenerator.generateSqlSingle(param, HiveViewAlertSqlGenerator.class);
            case TRINO -> DBViewAlertSqlGenerator.generateSqlSingle(param, TrinoViewAlertSqlGenerator.class);
            default -> throw new UnsupportedOperationException("View alert preview is not supported by " + this.getDialect());
        };
    }
}
