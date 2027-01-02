package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisRoutineParam;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.iris.object.IrisForeignKey;
import cn.oyzh.easyshell.iris.object.IrisTrigger;
import cn.oyzh.easyshell.iris.object.IrisCheck;
import cn.oyzh.easyshell.access.object.AccessCheck;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineIndex;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;

import cn.oyzh.easyshell.clickhouse.object.ClickhouseCheck;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseForeignKey;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseIndex;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTrigger;
import cn.oyzh.easyshell.duckdb.object.DuckdbCheck;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbForeignKey;
import cn.oyzh.easyshell.duckdb.object.DuckdbIndex;
import cn.oyzh.easyshell.duckdb.object.DuckdbTable;
import cn.oyzh.easyshell.duckdb.object.DuckdbTrigger;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.object.PhoenixCheck;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixForeignKey;
import cn.oyzh.easyshell.phoenix.object.PhoenixIndex;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.phoenix.object.PhoenixTrigger;
import cn.oyzh.easyshell.cratedb.object.CrateDBCheck;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBForeignKey;
import cn.oyzh.easyshell.cratedb.object.CrateDBIndex;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.cratedb.object.CrateDBTrigger;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessForeignKey;
import cn.oyzh.easyshell.access.object.AccessIndex;
import cn.oyzh.easyshell.access.object.AccessTable;
import cn.oyzh.easyshell.access.object.AccessTrigger;
import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.event.ShellEventTarget;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.firebird.object.FirebirdCheck;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.firebird.object.FirebirdForeignKey;
import cn.oyzh.easyshell.firebird.object.FirebirdIndex;
import cn.oyzh.easyshell.firebird.object.FirebirdRoutineParam;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.easyshell.firebird.object.FirebirdTrigger;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.mariadb.object.MariadbRoutineParam;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRoutineParam;
import cn.oyzh.easyshell.polardbx.object.PolardbxRoutineParam;
import cn.oyzh.easyshell.mysql.object.MysqlRoutineParam;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRoutineParam;
import cn.oyzh.easyshell.kingbase.object.KingbaseRoutineParam;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRoutineParam;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRoutineParam;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.easyshell.db.table.ShellDBTableDesignData;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.easyshell.h2.generator.table.H2TableCreateSqlGenerator;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbyCheck;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyForeignKey;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.derby.object.DerbyColumnDefinitionParser;
import cn.oyzh.easyshell.derby.object.DerbyRoutineParam;
import cn.oyzh.easyshell.h2.object.H2Check;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ForeignKey;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.generator.table.HsqldbTableCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbCheck;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutineParam;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumnDefinitionParser;
import cn.oyzh.easyshell.hsqldb.object.HsqldbForeignKey;
import cn.oyzh.easyshell.hsqldb.object.HsqldbIndex;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteCheck;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteForeignKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumnDefinitionParser;
import cn.oyzh.easyshell.mysql.object.MysqlCheck;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlForeignKey;
import cn.oyzh.easyshell.mysql.object.MysqlIndex;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.mysql.object.MysqlTrigger;
import cn.oyzh.easyshell.mariadb.object.MariadbCheck;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseCheck;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
import cn.oyzh.easyshell.mariadb.object.MariadbForeignKey;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseForeignKey;
import cn.oyzh.easyshell.mariadb.object.MariadbIndex;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseIndex;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.mariadb.object.MariadbTrigger;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTrigger;
import cn.oyzh.easyshell.polardbx.object.PolardbxCheck;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxForeignKey;
import cn.oyzh.easyshell.polardbx.object.PolardbxIndex;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.polardbx.object.PolardbxTrigger;
import cn.oyzh.easyshell.postgresql.object.PostgresqlCheck;
import cn.oyzh.easyshell.opengauss.object.OpenGaussCheck;
import cn.oyzh.easyshell.kingbase.object.KingbaseCheck;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBCheck;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.easyshell.kingbase.object.KingbaseColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlForeignKey;
import cn.oyzh.easyshell.opengauss.object.OpenGaussForeignKey;
import cn.oyzh.easyshell.kingbase.object.KingbaseForeignKey;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBForeignKey;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.opengauss.object.OpenGaussIndex;
import cn.oyzh.easyshell.kingbase.object.KingbaseIndex;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBIndex;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTrigger;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTrigger;
import cn.oyzh.easyshell.kingbase.object.KingbaseTrigger;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTrigger;
import cn.oyzh.easyshell.oracle.object.OracleCheck;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleForeignKey;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.sqlserver.object.SqlServerCheck;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerForeignKey;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
import cn.oyzh.easyshell.db2.object.Db2Check;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2ForeignKey;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.dameng.object.DamengCheck;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.tidb.object.TidbRoutineParam;
import cn.oyzh.easyshell.dolt.object.DoltRoutineParam;
import cn.oyzh.easyshell.tidb.object.TidbCheck;
import cn.oyzh.easyshell.dolt.object.DoltCheck;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.tidb.object.TidbForeignKey;
import cn.oyzh.easyshell.dolt.object.DoltForeignKey;
import cn.oyzh.easyshell.tidb.object.TidbIndex;
import cn.oyzh.easyshell.dolt.object.DoltIndex;
import cn.oyzh.easyshell.tidb.object.TidbTable;
import cn.oyzh.easyshell.dolt.object.DoltTable;
import cn.oyzh.easyshell.tidb.object.TidbTrigger;
import cn.oyzh.easyshell.dolt.object.DoltTrigger;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRoutineParam;
import cn.oyzh.easyshell.greatsql.object.GreatsqlCheck;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlForeignKey;
import cn.oyzh.easyshell.greatsql.object.GreatsqlIndex;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTrigger;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

// 旧实现（按具体基类逐层判定）依赖以下 import，随实现一并注释保留待清理：
// import cn.oyzh.easyshell.trees.db.scope.ShellDBDatabaseTreeItem;
// ShellDBSchemaTreeItem 已重新启用（closeScopeChildren 需要按模式节点关闭子作用域）

/**
 * 数据库树节点基类
 * <p>
 * 统一客户端、连接信息、方言与作用域的获取方式，替代各数据库重复的
 * {@code ShellXxxTreeItem} 强转代码。
 *
 * @param <V> 节点值类型
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBTreeItem<V extends RichTreeItemValue, C extends ShellBaseClient & DBClient> extends RichTreeItem<V> implements DBDialectObject, ShellFunctionTarget<C>, ShellProcedureTarget<C>, ShellTableTarget<C>, ShellEventTarget<C> {

    /**
     * 构造数据库树节点
     *
     * @param treeView 树视图
     */
    protected ShellDBTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    @SuppressWarnings("unchecked")
    public ShellDBTreeView<C> getTreeView() {
        return (ShellDBTreeView<C>) super.getTreeView();
    }

    /**
     * 获取数据库客户端
     *
     * @return 客户端
     */
    public C client() {
        ShellDBTreeView<C> treeView = this.getTreeView();
        return treeView == null ? null : treeView.getClient();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect connect() {
        C client = this.client();
        return client == null ? null : client.getShellConnect();
    }

    // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
//    /**
//     * 获取连接信息
//     *
//     * @return 连接信息
//     */
//    public ShellConnect info() {
//        return this.connect();
//    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        C client = this.client();
        return client == null ? null : client.connectName();
    }

    // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
//    /**
//     * 获取连接名称
//     *
//     * @return 连接名称
//     */
//    public String infoName() {
//        return this.connectName();
//    }

    @Override
    public DBDialect getDialect() {
        C client = this.client();
        return client == null ? null : client.getDialect();
    }

    @Override
    public boolean itemVisible() {
        return this.isVisible();
    }

    /**
     * 获取所属作用域名称（数据库名称或模式名称）
     * <p>
     * 沿父节点链查找最近的 {@link ShellDBScopeItem}；自身即作用域节点时由子类覆写自报名称，
     * 此处跳过以避免递归调用。
     *
     * @return 作用域名称，未找到时返回null
     */
    public String scopeName() {
        return this.scopeValue(ShellDBScopeItem::scopeName);
    }

    /**
     * 获取所属库名称
     * <p>
     * 没有独立数据库节点的方言（如 H2、SQLite）由根节点自报库名；模式节点自身没有库维度，
     * 会继续向上找到库节点或根节点。
     *
     * @return 库名称，未找到时返回null
     */
    public String dbName() {
        return this.scopeValue(ShellDBScopeItem::dbName);
    }

    /**
     * 获取所属模式名称
     * <p>
     * 没有独立模式节点的方言返回null，调用方按库维度处理。
     *
     * @return 模式名称，未找到时返回null
     */
    public String schema() {
        return this.scopeValue(ShellDBScopeItem::schema);
    }

    /**
     * 获取数据工作流作用域名称
     * <p>
     * 数据导入、导出、转储等页面按「作用域」定位对象：库级方言取库名，模式级方言取模式名，
     * 库与模式分层的方言（PostgreSQL、SQL Server）取「库.模式」。对象节点自身不拥有作用域维度，
     * 沿父链取最近 {@link ShellDBScopeItem} 的 {@code dataScope()}；作用域名称的方言差异由
     * 作用域节点自己的 {@code dataScope()} 覆写表达，对象节点不需要也不允许再各自拼装。
     *
     * @return 作用域名称，未找到作用域节点时回退到库名
     */
    public String dataScope() {
        ShellDBTreeItem<?, C> scope = this.scopeItem();
        return scope instanceof ShellDBScopeItem item ? item.dataScope() : this.dbName();
    }

    /**
     * 关闭下层作用域子节点
     * <p>
     * 分层方言（库下再分模式）关闭或删除库时，先关闭模式子节点，各标签页才能感知关闭；
     * 扁平方言（库即模式）没有模式子节点，调用无副作用。
     */
    public void closeScopeChildren() {
        for (TreeItem<?> item : this.unfilteredChildren()) {
            if (item instanceof ShellDBSchemaTreeItem<?, ?, ?, ?> schemaItem) {
                schemaItem.closeDB();
            }
        }
    }

    /**
     * 删除当前作用域（模板方法）
     * <p>
     * 删除的差异只在「删什么维度」这一处：节点自身带模式维度时删模式，否则删整个库。判定依据是
     * {@link #schema()}——模式节点自报模式名，库节点自身没有模式维度、会继续向父链查找，
     * 最终返回 null。
     * <p>
     * 方言节点因此不需要再各自实现「删库」或「删模式」：它们原先都只是把调用转发给父节点，
     * 而父节点最终也只是调用客户端的同名方法。
     *
     * @return 是否成功
     */
    protected boolean dropScope() {
        String schema = this.schema();
        if (schema == null) {
            return this.client().dropDatabase(this.dbName());
        }
        return this.client().dropSchema(this.dbName(), schema);
    }

    /**
     * 是否支持整库级数据操作（转储、传输）
     * <p>
     * 存在模式层级的方言（库-模式-对象）整库操作无法定位到对象，导出与传输都必须先选模式；
     * 只有库层级的方言（如 MySQL、MariaDB）才支持整库操作。判据直接取方言声明，
     * 避免各方言节点按类型各自判断。
     *
     * @return 结果
     */
    protected boolean supportWholeDatabase() {
        DBDialect dialect = this.getDialect();
        return dialect != null && !dialect.supportSchema();
    }

    /**
     * 构建整库转储菜单项
     * <p>
     * 存在模式层级的方言不支持整库转储，菜单项以禁用态保留，提示用户改在模式节点操作。
     *
     * @param action 转储动作
     * @return 菜单项
     */
    protected FXMenuItem wholeDatabaseDumpMenuItem(Runnable action) {
        return this.disableIfWholeDatabaseUnsupported(MenuItemHelper.dumpData(action));
    }

    /**
     * 构建整库传输菜单项
     * <p>
     * 与转储同理：模式层级的方言必须先选模式，整库传输项以禁用态保留。
     *
     * @param action 传输动作
     * @return 菜单项
     */
    protected FXMenuItem wholeDatabaseTransportMenuItem(Runnable action) {
        return this.disableIfWholeDatabaseUnsupported(MenuItemHelper.transportData(action));
    }

    /**
     * 整库操作不支持时置灰
     *
     * @param item 菜单项
     * @param <M>  菜单项类型
     * @return 菜单项
     */
    private <M extends MenuItem> M disableIfWholeDatabaseUnsupported(M item) {
        item.setDisable(!this.supportWholeDatabase());
        return item;
    }

    /**
     * 整库操作不支持的提示
     * <p>
     * 禁用态菜单项不会触发动作，此方法作为兜底：方言节点若手工调用整库操作，
     * 也会给出统一提示而不是静默失败。
     */
    protected void wholeDatabaseUnsupported() {
        MessageBox.warn(I18nHelper.operationNotSupport(), this.getWindow());
    }

    /**
     * 沿父节点链查找作用域维度
     *
     * @param getter 维度取值函数
     * @return 维度值，未找到时返回null
     */
    private String scopeValue(Function<ShellDBScopeItem, String> getter) {
        TreeItem<?> item = this.getParent();
        while (item != null) {
            if (item instanceof ShellDBScopeItem owner) {
                String value = getter.apply(owner);
                if (value != null) {
                    return value;
                }
            }
            item = item.getParent();
        }
        return null;
    }

    // 旧实现：三个方法各自沿父链按具体基类（ShellDBDatabaseTreeItem / ShellDBSchemaTreeItem）
    // 与标记接口分别判定，已由上面的 scopeValue 统一，原文注释保留待清理
//    public String scopeName() {
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBScopeItem owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }
//
//    public String dbName() {
//        //        return this.scopeName();
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBDatabaseTreeItem<?, ?, ?, ?> owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            // 无独立数据库节点时（如 H2 单库多模式）由标记接口提供库名称
//            if (item != this && item instanceof ShellDBDatabaseScopeItem owner) {
//                String scope = owner.databaseName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }
//
//    public String schema() {
//        //        return this.scopeName();
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBSchemaTreeItem<?, ?, ?, ?> owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }

    /**
     * 查找指定类型的子节点
     *
     * @param type 子节点类型
     * @param <T>  子节点类型
     * @return 子节点，未找到时返回null
     */
    @SuppressWarnings("unchecked")
    public <T> T child(Class<T> type) {
        for (RichTreeItem<?> item : this.richChildren()) {
            if (type.isInstance(item)) {
                return (T) item;
            }
        }
        return null;
    }

    /**
     * 数据库新增后的处理
     * <p>
     * 库维度新增只发生在连接根节点上，默认按其名称挂载库节点；
     * 无库层级的方言（H2、SQLite 等）{@link #addDatabase(String)} 为空实现，因此天然无副作用。
     *
     * @param database 数据库对象
     */
    public void databaseAdded(DBDatabase database) {
        if (database != null) {
            this.addDatabase(database.getName());
        }
    }

    /**
     * 数据库更新后的处理
     * <p>
     * 库属性（字符集、排序规则、备注等）变更后，节点使用的值对象已同步更新，
     * 此处只需刷新对应库节点的展示。
     *
     * @param database 数据库对象
     */
    public void databaseUpdated(DBDatabase database) {
        if (database == null) {
            return;
        }
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellDBTreeItem<?, ?> item && item instanceof ShellDBScopeItem scope
                    && StringUtil.equals(scope.scopeName(), database.getName())) {
                item.refresh();
                return;
            }
        }
    }

    /**
     * 模式重命名后的节点与页面同步
     * <p>默认按新名称刷新模式节点；存在额外副作用（如关闭旧模式页签、迁移查询）的方言覆写此方法。</p>
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    public void schemaRenamed(String oldName, String newName) {
        this.refreshSchema(newName);
    }

    /**
     * 刷新指定模式节点
     *
     * @param schemaName 模式名称
     */
    public void refreshSchema(String schemaName) {
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellDBTreeItem<?, ?> item && item instanceof ShellDBScopeItem scope
                    && StringUtil.equals(scope.schema(), schemaName)) {
                item.refresh();
                return;
            }
        }
    }

    /**
     * 新增库节点
     * <p>
     * 方言钩子：有库层级的方言按名称挂载库节点，无库层级的方言保持空实现。
     *
     * @param databaseName 数据库名称
     */
    public void addDatabase(String databaseName) {
    }

    /**
     * 创建方言的序列模型
     * <p>
     * 各方言的序列实现类不同，由库节点或模式节点提供；不支持序列的方言返回 null。
     *
     * @return 序列模型
     */
    public DBSequence newSequence() {
        return null;
    }

    /**
     * 是否支持对象编辑（设计、新增、重命名、删除、克隆）
     * <p>
     * 只读兼容模式（如通用 JDBC 兼容协议）覆写为 false，对象节点与分组节点据此
     * 裁剪编辑类菜单，只保留信息查看、复制与刷新。
     *
     * @return 结果
     */
    public boolean supportObjectEdit() {
        return true;
    }

    /**
     * 函数节点是否支持重命名
     * <p>
     * 不支持持久化函数的方言（如 SQLite 的内置函数）覆写为 false，公共菜单据此裁剪。
     *
     * @return 结果
     */
    public boolean supportFunctionRename() {
        return true;
    }

    /**
     * 函数节点是否支持删除
     *
     * @return 结果
     */
    public boolean supportFunctionDrop() {
        return true;
    }

    /**
     * 函数节点是否支持克隆
     *
     * @return 结果
     */
    public boolean supportFunctionClone() {
        return true;
    }

    /**
     * 创建方言的函数模型
     * <p>
     * 各方言的函数实现类不同，由库节点或模式节点提供；不支持持久化函数的方言返回 null。
     *
     * @return 函数模型
     */
    public DBFunction newFunction() {
        return null;
    }

    /**
     * 创建方言的过程模型
     * <p>
     * 各方言的过程实现类不同，由库节点或模式节点提供；不支持过程的方言返回 null。
     *
     * @return 过程模型
     */
    public DBProcedure newProcedure() {
        return null;
    }

    @Override
    public DBRoutineParam newRoutineParam(boolean functionParam) {
        return switch (this.getDialect()) {
            case MYSQL -> new MysqlRoutineParam();
            case MARIADB -> new MariadbRoutineParam();
            case TIDB -> new TidbRoutineParam();
            case DOLT -> new DoltRoutineParam();
            case GREATSQL -> new GreatsqlRoutineParam();
            case OCEANBASE -> new OceanbaseRoutineParam();
            case POLARDBX -> new PolardbxRoutineParam();
            case POSTGRESQL -> new PostgresqlRoutineParam();
            case OPENGAUSS -> new OpenGaussRoutineParam();
            case KINGBASE -> new KingbaseRoutineParam();
            case COCKROACHDB -> new CockroachDBRoutineParam();
            case ORACLE -> new OracleRoutineParam();
            case SQLSERVER -> new SqlServerRoutineParam();
            case DB2 -> new Db2RoutineParam();
            case DAMENG -> new DamengRoutineParam();
            case FIREBIRD -> new FirebirdRoutineParam();
            case IRIS -> new IrisRoutineParam();
            case HSQLDB -> new HsqldbRoutineParam();
            case DERBY -> new DerbyRoutineParam();
            default -> throw new UnsupportedOperationException("Routine param not supported by " + this.getDialect());
        };
    }

    @Override
    public void initRoutineParam(DBRoutineParam param, boolean functionParam) {
        if (param instanceof MysqlRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellMysqlClient) this.client());
        } else if (param instanceof MariadbRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellMariadbClient) this.client());
        } else if (param instanceof TidbRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellTidbClient) this.client());
        } else if (param instanceof DoltRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellDoltClient) this.client());
        } else if (param instanceof GreatsqlRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellGreatsqlClient) this.client());
        } else if (param instanceof OceanbaseRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellOceanbaseClient) this.client());
        } else if (param instanceof PolardbxRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellPolardbxClient) this.client());
        } else if (param instanceof IrisRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellIrisClient) this.client());
        } else if (param instanceof SqlServerRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellSqlServerClient) this.client());
        } else if (param instanceof Db2RoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellDb2Client) this.client());
        } else if (param instanceof PostgresqlRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellPostgresqlClient) this.client());
        } else if (param instanceof OpenGaussRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellOpenGaussClient) this.client());
        } else if (param instanceof KingbaseRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellKingbaseClient) this.client());
        } else if (param instanceof CockroachDBRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellCockroachDBClient) this.client());
        } else if (param instanceof OracleRoutineParam p) {
            p.setDbClient((ShellOracleClient) this.client());
        } else if (param instanceof DamengRoutineParam p) {
            p.setDbClient((ShellDamengClient) this.client());
        } else if (param instanceof FirebirdRoutineParam p) {
            p.setDbClient((ShellFirebirdClient) this.client());
        } else if (param instanceof HsqldbRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellHsqldbClient) this.client());
        } else if (param instanceof DerbyRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((ShellDerbyClient) this.client());
        }
    }

    // /**
    //  * 读取函数返回值参数（反射访问方言函数模型的 getReturnParam）
    //  */
    // @Override
    // public DBRoutineParam getReturnParam(DBFunction function) {
    //     try {
    //         Object value = function.getClass().getMethod("getReturnParam").invoke(function);
    //         return value instanceof DBRoutineParam p ? p : null;
    //     } catch (Exception ex) {
    //         return null;
    //     }
    // }

    // /**
    //  * 写入函数返回值参数（反射访问方言函数模型的 setReturnParam）
    //  */
    // @Override
    // public void setReturnParam(DBFunction function, DBRoutineParam returnParam) {
    //     try {
    //         java.lang.reflect.Method method = null;
    //         for (java.lang.reflect.Method m : function.getClass().getMethods()) {
    //             if (m.getName().equals("setReturnParam") && m.getParameterCount() == 1) {
    //                 method = m;
    //                 break;
    //             }
    //         }
    //         if (method != null) {
    //             method.invoke(function, returnParam);
    //         }
    //     } catch (Exception ignored) {
    //     }
    // }

    @Override
    public String functionAdvancedFxml() {
        return switch (this.getDialect()) {
            case MYSQL -> "/tabs/mysql/function/shellMysqlFunctionAdvanced.fxml";
            case MARIADB -> "/tabs/mariadb/function/shellMariadbFunctionAdvanced.fxml";
            case TIDB -> "/tabs/tidb/function/shellTidbFunctionAdvanced.fxml";
            case DOLT -> "/tabs/dolt/function/shellDoltFunctionAdvanced.fxml";
            case GREATSQL -> "/tabs/greatsql/function/shellGreatsqlFunctionAdvanced.fxml";
            case OCEANBASE -> "/tabs/oceanbase/function/shellOceanbaseFunctionAdvanced.fxml";
            case POLARDBX -> "/tabs/polardbx/function/shellPolardbxFunctionAdvanced.fxml";
            case POSTGRESQL -> "/tabs/postgresql/function/shellPostgresqlFunctionAdvanced.fxml";
            case OPENGAUSS -> "/tabs/opengauss/function/shellOpenGaussFunctionAdvanced.fxml";
            case KINGBASE -> "/tabs/kingbase/function/shellKingbaseFunctionAdvanced.fxml";
            case COCKROACHDB -> "/tabs/cockroachdb/function/shellCockroachDBFunctionAdvanced.fxml";
            case ORACLE -> "/tabs/oracle/function/shellOracleFunctionAdvanced.fxml";
            case SQLSERVER -> "/tabs/sqlserver/function/shellSqlServerFunctionAdvanced.fxml";
            case DB2 -> "/tabs/db2/function/shellDb2FunctionAdvanced.fxml";
            case DAMENG -> "/tabs/dameng/function/shellDamengFunctionAdvanced.fxml";
            case FIREBIRD -> "/tabs/firebird/function/shellFirebirdFunctionAdvanced.fxml";
            // IRIS SQL 例程不支持 SQL SECURITY 等高级属性，隐藏空高级页签
            // case IRIS -> "/tabs/iris/function/shellIrisFunctionAdvanced.fxml";
            case IRIS -> null;
            case H2 -> "/tabs/h2/routine/shellH2RoutineAdvanced.fxml";
            case HSQLDB -> "/tabs/hsqldb/routine/shellHsqldbRoutineAdvanced.fxml";
            case DERBY -> "/tabs/derby/routine/shellDerbyRoutineAdvanced.fxml";
            default -> null;
        };
    }

    @Override
    public String procedureAdvancedFxml() {
        return switch (this.getDialect()) {
            case MYSQL -> "/tabs/mysql/procedure/shellMysqlProcedureAdvanced.fxml";
            case MARIADB -> "/tabs/mariadb/procedure/shellMariadbProcedureAdvanced.fxml";
            case TIDB -> "/tabs/tidb/procedure/shellTidbProcedureAdvanced.fxml";
            case DOLT -> "/tabs/dolt/procedure/shellDoltProcedureAdvanced.fxml";
            case GREATSQL -> "/tabs/greatsql/procedure/shellGreatsqlProcedureAdvanced.fxml";
            case OCEANBASE -> "/tabs/oceanbase/procedure/shellOceanbaseProcedureAdvanced.fxml";
            case POLARDBX -> "/tabs/polardbx/procedure/shellPolardbxProcedureAdvanced.fxml";
            case POSTGRESQL -> "/tabs/postgresql/procedure/shellPostgresqlProcedureAdvanced.fxml";
            case OPENGAUSS -> "/tabs/opengauss/procedure/shellOpenGaussProcedureAdvanced.fxml";
            case KINGBASE -> "/tabs/kingbase/procedure/shellKingbaseProcedureAdvanced.fxml";
            case COCKROACHDB -> "/tabs/cockroachdb/procedure/shellCockroachDBProcedureAdvanced.fxml";
            case ORACLE -> "/tabs/oracle/procedure/shellOracleProcedureAdvanced.fxml";
            case SQLSERVER -> "/tabs/sqlserver/procedure/shellSqlServerProcedureAdvanced.fxml";
            case DB2 -> "/tabs/db2/procedure/shellDb2ProcedureAdvanced.fxml";
            case DAMENG -> "/tabs/dameng/procedure/shellDamengProcedureAdvanced.fxml";
            case FIREBIRD -> "/tabs/firebird/procedure/shellFirebirdProcedureAdvanced.fxml";
            // IRIS SQL 例程不支持 SQL SECURITY 等高级属性，隐藏空高级页签
            // case IRIS -> "/tabs/iris/procedure/shellIrisProcedureAdvanced.fxml";
            case IRIS -> null;
            case H2 -> "/tabs/h2/routine/shellH2RoutineAdvanced.fxml";
            case HSQLDB -> "/tabs/hsqldb/routine/shellHsqldbRoutineAdvanced.fxml";
            case DERBY -> "/tabs/derby/routine/shellDerbyRoutineAdvanced.fxml";
            default -> null;
        };
    }

    /**
     * 创建方言的视图模型
     * <p>
     * 各方言的视图实现类不同，由库节点、模式节点或根节点提供，
     * 视图分组据此生成「新建视图」的空白对象。
     *
     * @return 视图模型
     */
    public DBView newView() {
        return null;
    }

    /**
     * 创建表节点
     * <p>
     * 表分组不再各自声明方言节点类型，由所属作用域节点回答「用哪个表节点类」，
     * 这样分组本身可以做成全方言共用的单一实现。
     *
     * @param table 表对象
     * @return 表节点
     */
    public ShellDBTableTreeItem<?, ?, C, ?> newTableNode(DBTable table) {
        return null;
    }

    /**
     * 创建视图节点
     * <p>
     * 与 {@link #newTableNode(DBTable)} 同一约定，由所属作用域节点回答视图节点类型。
     *
     * @param view 视图对象
     * @return 视图节点
     */
    public ShellDBViewTreeItem<?, ?, C, ?> newViewNode(DBView view) {
        return null;
    }

    /**
     * 获取用户名
     * <p>
     * 库节点与模式节点都需要展示连接用户，统一在基类提供。
     *
     * @return 用户名
     */
    public String userName() {
        ShellConnect connect = this.connect();
        return connect == null ? null : connect.getUser();
    }

    // ===== 分组子节点 =====
    //
    // 库节点与模式节点的分组形态一致，只是分组集合不同（由 createGroupNodes 声明）。
    // 分组查找统一放在基类：分组类已全部收敛为公共实现，方言不再各写一份子类，
    // 因此这里可以直接返回带客户端泛型的节点，调用方无需再强转。

    /**
     * 获取表分组子节点
     *
     * @return 表分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBTablesTreeItem<C> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    /**
     * 获取视图分组子节点
     *
     * @return 视图分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBViewsTreeItem<C> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    /**
     * 获取函数分组子节点
     *
     * @return 函数分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBFunctionsTreeItem<C> getFunctionTypeChild() {
        return this.child(ShellDBFunctionsTreeItem.class);
    }

    /**
     * 获取过程分组子节点
     *
     * @return 过程分组子节点
     */
    public RichTreeItem<?> getProcedureTypeChild() {
        return this.child(ShellDBProceduresTreeItem.class);
    }

    /**
     * 获取序列分组子节点
     *
     * @return 序列分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBSequencesTreeItem<C> getSequenceTypeChild() {
        return this.child(ShellDBSequencesTreeItem.class);
    }

    /**
     * 获取事件分组子节点
     *
     * @return 事件分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBEventsTreeItem<C> getEventTypeChild() {
        return this.child(ShellDBEventsTreeItem.class);
    }

    /**
     * 获取查询分组子节点
     *
     * @return 查询分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBQueriesTreeItem<C> getQueryTypeChild() {
        return this.child(ShellDBQueriesTreeItem.class);
    }

    /**
     * 获取索引分组子节点
     *
     * @return 索引分组子节点
     */
    public ShellDBIndexesTreeItem getIndexTypeChild() {
        return this.child(ShellDBIndexesTreeItem.class);
    }

    /**
     * 获取触发器分组子节点
     *
     * @return 触发器分组子节点
     */
    public ShellDBTriggersTreeItem getTriggerTypeChild() {
        return this.child(ShellDBTriggersTreeItem.class);
    }

    /**
     * 获取类型分组子节点
     *
     * @return 类型分组子节点
     */
    public ShellDBTypesTreeItem getTypeListChild() {
        return this.child(ShellDBTypesTreeItem.class);
    }

    /**
     * 从分组节点下收集指定类型的子节点
     *
     * @param group 分组节点
     * @param type  子节点类型
     * @param <T>   子节点类型
     * @return 子节点列表
     */
    protected <T> List<T> childItems(Object group, Class<T> type) {
        List<T> list = new ArrayList<>();
        if (!(group instanceof RichTreeItem<?> item)) {
            return list;
        }
        for (RichTreeItem<?> child : item.richChildren()) {
            if (type.isInstance(child)) {
                list.add(type.cast(child));
            }
        }
        return list;
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    public List<?> getTableChild() {
        return this.childItems(this.getTableTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    public List<?> getViewChild() {
        return this.childItems(this.getViewTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取函数节点列表
     *
     * @return 函数节点列表
     */
    public List<?> getFunctionChild() {
        return this.childItems(this.getFunctionTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取过程节点列表
     *
     * @return 过程节点列表
     */
    public List<?> getProcedureChild() {
        return this.childItems(this.getProcedureTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取事件节点列表
     *
     * @return 事件节点列表
     */
    public List<?> getEventChild() {
        return this.childItems(this.getEventTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取索引节点列表
     *
     * @return 索引节点列表
     */
    public List<ShellDBIndexTreeItem> getIndexChild() {
        return this.childItems(this.getIndexTypeChild(), ShellDBIndexTreeItem.class);
    }

    /**
     * 获取所属作用域节点
     *
     * @param <S> 作用域节点类型
     * @return 作用域节点
     */
    @SuppressWarnings("unchecked")
    public <S extends ShellDBTreeItem<?, C>> S scopeItem() {
        TreeItem<?> item = this.getParent();
        while (item != null) {
            if (item instanceof ShellDBScopeItem) {
                return (S) item;
            }
            item = item.getParent();
        }
        return null;
    }

    // ===== 表设计统一页 =====

    @Override
    public String tableOptionsFxml() {
        return switch (this.getDialect()) {
            case MYSQL -> "/tabs/mysql/table/shellMysqlTableOptions.fxml";
            case MARIADB -> "/tabs/mariadb/table/shellMariadbTableOptions.fxml";
            case TIDB -> "/tabs/tidb/table/shellTidbTableOptions.fxml";
            case DOLT -> "/tabs/dolt/table/shellDoltTableOptions.fxml";
            case GREATSQL -> "/tabs/greatsql/table/shellGreatsqlTableOptions.fxml";
            case OCEANBASE -> "/tabs/oceanbase/table/shellOceanbaseTableOptions.fxml";
            case POLARDBX -> "/tabs/polardbx/table/shellPolardbxTableOptions.fxml";
            case POSTGRESQL -> "/tabs/postgresql/table/shellPostgresqlTableOptions.fxml";
            case OPENGAUSS -> "/tabs/opengauss/table/shellOpenGaussTableOptions.fxml";
            case KINGBASE -> "/tabs/kingbase/table/shellKingbaseTableOptions.fxml";
            case COCKROACHDB -> "/tabs/cockroachdb/table/shellCockroachDBTableOptions.fxml";
            case ORACLE -> "/tabs/oracle/table/shellOracleTableOptions.fxml";
            case SQLSERVER -> "/tabs/sqlserver/table/shellSqlServerTableOptions.fxml";
            case DB2 -> "/tabs/db2/table/shellDb2TableOptions.fxml";
            case DAMENG -> "/tabs/dameng/table/shellDamengTableOptions.fxml";
            case FIREBIRD -> "/tabs/firebird/table/shellFirebirdTableOptions.fxml";
            case IRIS -> "/tabs/iris/table/shellIrisTableOptions.fxml";
            case H2 -> "/tabs/h2/table/shellH2TableOptions.fxml";
            case HSQLDB -> "/tabs/hsqldb/table/shellHsqldbTableOptions.fxml";
            case DERBY -> "/tabs/derby/table/shellDerbyTableOptions.fxml";
            case SQLITE -> "/tabs/sqlite/table/shellSqliteTableOptions.fxml";
            case ACCESS -> "/tabs/access/table/shellAccessTableOptions.fxml";
            case DUCKDB -> "/tabs/duckdb/table/shellDuckdbTableOptions.fxml";
            case CLICKHOUSE -> "/tabs/clickhouse/table/shellClickhouseTableOptions.fxml";
            case HIVE -> "/tabs/hive/table/shellHiveTableOptions.fxml";
            case TRINO -> "/tabs/trino/table/shellTrinoTableOptions.fxml";
            case CRATEDB -> "/tabs/cratedb/table/shellCrateDBTableOptions.fxml";
            case TDENGINE -> "/tabs/tdengine/table/shellTdengineTableOptions.fxml";
            case QUESTDB -> "/tabs/questdb/table/shellQuestdbTableOptions.fxml";
            case INFLUXDB -> null;
            case PHOENIX -> "/tabs/phoenix/table/shellPhoenixTableOptions.fxml";
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    @Override
    public String tableColumnExtraFxml() {
        return switch (this.getDialect()) {
            case MYSQL -> "/tabs/mysql/table/shellMysqlTableColumnExtra.fxml";
            case MARIADB -> "/tabs/mariadb/table/shellMariadbTableColumnExtra.fxml";
            case TIDB -> "/tabs/tidb/table/shellTidbTableColumnExtra.fxml";
            case DOLT -> "/tabs/dolt/table/shellDoltTableColumnExtra.fxml";
            case GREATSQL -> "/tabs/greatsql/table/shellGreatsqlTableColumnExtra.fxml";
            case OCEANBASE -> "/tabs/oceanbase/table/shellOceanbaseTableColumnExtra.fxml";
            case POLARDBX -> "/tabs/polardbx/table/shellPolardbxTableColumnExtra.fxml";
            case POSTGRESQL -> "/tabs/postgresql/table/shellPostgresqlTableColumnExtra.fxml";
            case OPENGAUSS -> "/tabs/opengauss/table/shellOpenGaussTableColumnExtra.fxml";
            case KINGBASE -> "/tabs/kingbase/table/shellKingbaseTableColumnExtra.fxml";
            case COCKROACHDB -> "/tabs/cockroachdb/table/shellCockroachDBTableColumnExtra.fxml";
            case ORACLE -> "/tabs/oracle/table/shellOracleTableColumnExtra.fxml";
            case SQLSERVER -> "/tabs/sqlserver/table/shellSqlServerTableColumnExtra.fxml";
            case DB2 -> "/tabs/db2/table/shellDb2TableColumnExtra.fxml";
            case DAMENG -> "/tabs/dameng/table/shellDamengTableColumnExtra.fxml";
            case FIREBIRD -> "/tabs/firebird/table/shellFirebirdTableColumnExtra.fxml";
            case IRIS -> "/tabs/iris/table/shellIrisTableColumnExtra.fxml";
            case H2 -> "/tabs/h2/table/shellH2TableColumnExtra.fxml";
            case HSQLDB -> "/tabs/hsqldb/table/shellHsqldbTableColumnExtra.fxml";
            case DERBY -> "/tabs/derby/table/shellDerbyTableColumnExtra.fxml";
            case SQLITE -> "/tabs/sqlite/table/shellSqliteTableColumnExtra.fxml";
            case ACCESS -> "/tabs/access/table/shellAccessTableColumnExtra.fxml";
            case DUCKDB -> "/tabs/duckdb/table/shellDuckdbTableColumnExtra.fxml";
            case CLICKHOUSE -> "/tabs/clickhouse/table/shellClickhouseTableColumnExtra.fxml";
            case HIVE -> "/tabs/hive/table/shellHiveTableColumnExtra.fxml";
            case TRINO -> "/tabs/trino/table/shellTrinoTableColumnExtra.fxml";
            case CRATEDB -> "/tabs/cratedb/table/shellCrateDBTableColumnExtra.fxml";
            case TDENGINE -> "/tabs/tdengine/table/shellTdengineTableColumnExtra.fxml";
            case QUESTDB -> "/tabs/questdb/table/shellQuestdbTableColumnExtra.fxml";
            case INFLUXDB -> null;
            case PHOENIX -> "/tabs/phoenix/table/shellPhoenixTableColumnExtra.fxml";
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    @Override
    public DBTable newTable() {
        return switch (this.getDialect()) {
            case MYSQL -> new MysqlTable();
            case MARIADB -> new MariadbTable();
            case TIDB -> new TidbTable();
            case DOLT -> new DoltTable();
            case GREATSQL -> new GreatsqlTable();
            case OCEANBASE -> new OceanbaseTable();
            case POLARDBX -> new PolardbxTable();
            case POSTGRESQL -> new PostgresqlTable();
            case OPENGAUSS -> new OpenGaussTable();
            case KINGBASE -> new KingbaseTable();
            case COCKROACHDB -> new CockroachDBTable();
            case ORACLE -> new OracleTable();
            case SQLSERVER -> new SqlServerTable();
            case DB2 -> new Db2Table();
            case DAMENG -> new DamengTable();
            case FIREBIRD -> new FirebirdTable();
            case IRIS -> new IrisTable();
            case H2 -> new H2Table();
            case HSQLDB -> new HsqldbTable();
            case DERBY -> new DerbyTable();
            case SQLITE -> new SQLiteTable();
            case ACCESS -> new AccessTable();
            case DUCKDB -> new DuckdbTable();
            case CRATEDB -> new CrateDBTable();
            case CLICKHOUSE -> new ClickhouseTable();
            case HIVE -> new HiveTable();
            case TRINO -> new TrinoTable();
            case TDENGINE -> new TdengineTable();
            case QUESTDB -> new QuestdbTable();
            case INFLUXDB -> new InfluxdbTable();
            case PHOENIX -> new PhoenixTable();
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    @Override
    public DBColumn newColumn() {
        return switch (this.getDialect()) {
            case MYSQL -> new MysqlColumn();
            case MARIADB -> new MariadbColumn();
            case TIDB -> new TidbColumn();
            case DOLT -> new DoltColumn();
            case GREATSQL -> new GreatsqlColumn();
            case OCEANBASE -> new OceanbaseColumn();
            case POLARDBX -> new PolardbxColumn();
            case POSTGRESQL -> new PostgresqlColumn();
            case OPENGAUSS -> new OpenGaussColumn();
            case KINGBASE -> new KingbaseColumn();
            case COCKROACHDB -> new CockroachDBColumn();
            case ORACLE -> new OracleColumn();
            case SQLSERVER -> new SqlServerColumn();
            case DB2 -> new Db2Column();
            case DAMENG -> new DamengColumn();
            case FIREBIRD -> new FirebirdColumn();
            case IRIS -> new IrisColumn();
            case H2 -> new H2Column();
            case HSQLDB -> new HsqldbColumn();
            case DERBY -> new DerbyColumn();
            case SQLITE -> new SQLiteColumn();
            case ACCESS -> new AccessColumn();
            case DUCKDB -> new DuckdbColumn();
            case CRATEDB -> new CrateDBColumn();
            case CLICKHOUSE -> new ClickhouseColumn();
            case HIVE -> new HiveColumn();
            case TRINO -> new TrinoColumn();
            case TDENGINE -> new TdengineColumn();
            case QUESTDB -> new QuestdbColumn();
            case INFLUXDB -> new InfluxdbColumn();
            case PHOENIX -> new PhoenixColumn();
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    @Override
    public DBIndex newIndex() {
        return switch (this.getDialect()) {
            case MYSQL -> new MysqlIndex();
            case MARIADB -> new MariadbIndex();
            case TIDB -> new TidbIndex();
            case DOLT -> new DoltIndex();
            case GREATSQL -> new GreatsqlIndex();
            case OCEANBASE -> new OceanbaseIndex();
            case POLARDBX -> new PolardbxIndex();
            case POSTGRESQL -> new PostgresqlIndex();
            case OPENGAUSS -> new OpenGaussIndex();
            case KINGBASE -> new KingbaseIndex();
            case COCKROACHDB -> new CockroachDBIndex();
            case ORACLE -> new OracleIndex();
            case SQLSERVER -> new SqlServerIndex();
            case DB2 -> new Db2Index();
            case DAMENG -> new DamengIndex();
            case FIREBIRD -> new FirebirdIndex();
            case IRIS -> new IrisIndex();
            case H2 -> new H2Index();
            case HSQLDB -> new HsqldbIndex();
            case DERBY -> new DerbyIndex();
            case SQLITE -> new SQLiteIndex();
            case ACCESS -> new AccessIndex();
            case DUCKDB -> new DuckdbIndex();
            case CRATEDB -> new CrateDBIndex();
            case CLICKHOUSE -> new ClickhouseIndex();
            case HIVE -> new DBIndexBase(DBDialect.HIVE);
            case TRINO -> new DBIndexBase(DBDialect.TRINO);
            case TDENGINE -> new TdengineIndex();
            case QUESTDB -> new DBIndexBase(DBDialect.QUESTDB);
            case INFLUXDB -> new DBIndexBase(DBDialect.INFLUXDB);
            case PHOENIX -> new PhoenixIndex();
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    @Override
    public DBForeignKey newForeignKey() {
        return switch (this.getDialect()) {
            case MYSQL -> new MysqlForeignKey();
            case MARIADB -> new MariadbForeignKey();
            case TIDB -> new TidbForeignKey();
            case DOLT -> new DoltForeignKey();
            case GREATSQL -> new GreatsqlForeignKey();
            case OCEANBASE -> new OceanbaseForeignKey();
            case POLARDBX -> new PolardbxForeignKey();
            case POSTGRESQL -> new PostgresqlForeignKey();
            case OPENGAUSS -> new OpenGaussForeignKey();
            case KINGBASE -> new KingbaseForeignKey();
            case COCKROACHDB -> new CockroachDBForeignKey();
            case ORACLE -> new OracleForeignKey();
            case SQLSERVER -> new SqlServerForeignKey();
            case DB2 -> new Db2ForeignKey();
            case DAMENG -> new DamengForeignKey();
            case FIREBIRD -> new FirebirdForeignKey();
            case IRIS -> new IrisForeignKey();
            case H2 -> new H2ForeignKey();
            case HSQLDB -> new HsqldbForeignKey();
            case DERBY -> new DerbyForeignKey();
            case SQLITE -> new SQLiteForeignKey();
            case ACCESS -> new AccessForeignKey();
            case DUCKDB -> new DuckdbForeignKey();
            case CRATEDB -> new CrateDBForeignKey();
            case PHOENIX -> new PhoenixForeignKey();
            case CLICKHOUSE -> new ClickhouseForeignKey();
            case TDENGINE -> throw new UnsupportedOperationException("TDengine does not support foreign keys");
            case INFLUXDB -> throw new UnsupportedOperationException("InfluxDB does not support foreign keys");
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    @Override
    public DBTrigger newTrigger() {
        return switch (this.getDialect()) {
            case MYSQL -> new MysqlTrigger();
            case MARIADB -> new MariadbTrigger();
            case TIDB -> new TidbTrigger();
            case DOLT -> new DoltTrigger();
            case GREATSQL -> new GreatsqlTrigger();
            case OCEANBASE -> new OceanbaseTrigger();
            case POLARDBX -> new PolardbxTrigger();
            case POSTGRESQL -> new PostgresqlTrigger();
            case OPENGAUSS -> new OpenGaussTrigger();
            case KINGBASE -> new KingbaseTrigger();
            case COCKROACHDB -> new CockroachDBTrigger();
            case ORACLE -> new OracleTrigger();
            case SQLSERVER -> new SqlServerTrigger();
            case DB2 -> new Db2Trigger();
            case DAMENG -> new DamengTrigger();
            case FIREBIRD -> new FirebirdTrigger();
            case IRIS -> new IrisTrigger();
            case H2 -> new H2Trigger();
            case HSQLDB -> new HsqldbTrigger();
            case DERBY -> new DerbyTrigger();
            case SQLITE -> new SQLiteTrigger();
            case ACCESS -> new AccessTrigger();
            case DUCKDB -> new DuckdbTrigger();
            case CRATEDB -> new CrateDBTrigger();
            case PHOENIX -> new PhoenixTrigger();
            case CLICKHOUSE -> new ClickhouseTrigger();
            case TDENGINE -> throw new UnsupportedOperationException("TDengine does not support triggers");
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    @Override
    public DBCheck newCheck() {
        return switch (this.getDialect()) {
            case MYSQL -> new MysqlCheck();
            case MARIADB -> new MariadbCheck();
            case TIDB -> new TidbCheck();
            case DOLT -> new DoltCheck();
            case GREATSQL -> new GreatsqlCheck();
            case OCEANBASE -> new OceanbaseCheck();
            case POLARDBX -> new PolardbxCheck();
            case POSTGRESQL -> new PostgresqlCheck();
            case OPENGAUSS -> new OpenGaussCheck();
            case KINGBASE -> new KingbaseCheck();
            case COCKROACHDB -> new CockroachDBCheck();
            case ORACLE -> new OracleCheck();
            case SQLSERVER -> new SqlServerCheck();
            case DB2 -> new Db2Check();
            case DAMENG -> new DamengCheck();
            case FIREBIRD -> new FirebirdCheck();
            case IRIS -> new IrisCheck();
            case H2 -> new H2Check();
            case HSQLDB -> new HsqldbCheck();
            case DERBY -> new DerbyCheck();
            case SQLITE -> new SQLiteCheck();
            case ACCESS -> new AccessCheck();
            case DUCKDB -> new DuckdbCheck();
            case CRATEDB -> new CrateDBCheck();
            case PHOENIX -> new PhoenixCheck();
            case CLICKHOUSE -> new ClickhouseCheck();
            case TDENGINE -> throw new UnsupportedOperationException("TDengine does not support checks");
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    @Override
    public void initDesignIndex(DBIndex index, List<DBColumn> columns, String tableName) {
        // 此方法同时用于「新增索引」和「字段列表变化后刷新已有索引」。
        // 新增状态只能由新增入口（表设计页 doAdd）设置，这里只刷新上下文，
        // 否则增删字段会把库里已有的索引全部误标为新增，保存时重复 CREATE。
        index.setTableName(tableName);
        if (index instanceof ShellDBIndexBase base) {
            if (this.getDialect() == DBDialect.TDENGINE) {
                List<DBColumn> tagColumns = new ArrayList<>();
                if (columns != null) {
                    for (DBColumn column : columns) {
                        if (column != null && !column.isDeleted() && column instanceof TdengineColumn tag && tag.isTag()) {
                            tagColumns.add(column);
                        }
                    }
                }
                base.setColumnList(tagColumns);
            } else {
                base.setColumnList(columns);
            }
        }
    }

    @Override
    public void initDesignForeignKey(DBForeignKey foreignKey, List<DBColumn> columns, String tableName) {
        foreignKey.setTableName(tableName);
        switch (this.getDialect()) {
            case MYSQL -> {
                MysqlForeignKey item = (MysqlForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbName(this.dbName());
                item.setDbClient((ShellMysqlClient) this.client());
            }
            case MARIADB -> {
                MariadbForeignKey item = (MariadbForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbName(this.dbName());
                item.setDbClient((ShellMariadbClient) this.client());
            }
            case TIDB -> {
                TidbForeignKey item = (TidbForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbName(this.dbName());
                item.setDbClient((ShellTidbClient) this.client());
            }
            case DOLT -> {
                DoltForeignKey item = (DoltForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbName(this.dbName());
                item.setDbClient((ShellDoltClient) this.client());
            }
            case GREATSQL -> {
                GreatsqlForeignKey item = (GreatsqlForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbName(this.dbName());
                item.setDbClient((ShellGreatsqlClient) this.client());
            }
            case OCEANBASE -> {
                OceanbaseForeignKey item = (OceanbaseForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbName(this.dbName());
                item.setDbClient((ShellOceanbaseClient) this.client());
            }
            case POLARDBX -> {
                PolardbxForeignKey item = (PolardbxForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbName(this.dbName());
                item.setDbClient((ShellPolardbxClient) this.client());
            }
            case POSTGRESQL -> {
                PostgresqlForeignKey item = (PostgresqlForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellPostgresqlClient) this.client());
            }
            case OPENGAUSS -> {
                OpenGaussForeignKey item = (OpenGaussForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellOpenGaussClient) this.client());
            }
            case KINGBASE -> {
                KingbaseForeignKey item = (KingbaseForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellKingbaseClient) this.client());
            }
            case COCKROACHDB -> {
                CockroachDBForeignKey item = (CockroachDBForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellCockroachDBClient) this.client());
            }
            case ORACLE -> {
                OracleForeignKey item = (OracleForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellOracleClient) this.client());
            }
            case IRIS -> {
                IrisForeignKey item = (IrisForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellIrisClient) this.client());
                String schema = this.schema();
                if (StringUtil.isNotBlank(schema) && StringUtil.isBlank(item.explicitReferencedSchema())) {
                    item.setDbName(this.dbName());
                    item.setSchema(schema);
                    item.setReferencedDatabase(schema);
                }
            }
            case SQLSERVER -> {
                SqlServerForeignKey item = (SqlServerForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellSqlServerClient) this.client());
                // SQL Server 是「库+模式」方言，外键设计页“引用库/模式”列承载的是引用表所属模式。
                // 新增外键若不补写作用域，引用模式下拉会落到 SYS.SCHEMAS 的第一个系统角色（如 db_datareader），
                // 引用表下拉按该系统模式查询必然为空。按当前设计表所在模式补写，与 H2 同类修复对齐。
                // 仅处理尚未显式设置引用模式的新增外键，不覆盖库里回读出的已有引用模式。
                String schema = this.schema();
                if (StringUtil.isNotBlank(schema) && StringUtil.isBlank(item.explicitReferencedSchema())) {
                    item.setDbName(this.dbName());
                    item.setSchema(schema);
                    item.setReferencedDatabase(schema);
                }
            }
            case DB2 -> {
                Db2ForeignKey item = (Db2ForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellDb2Client) this.client());
            }
            case DAMENG -> {
                DamengForeignKey item = (DamengForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellDamengClient) this.client());
            }
            case FIREBIRD -> {
                FirebirdForeignKey item = (FirebirdForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellFirebirdClient) this.client());
            }
            case DERBY -> {
                DerbyForeignKey item = (DerbyForeignKey) foreignKey;
                item.setColumnList(columns);
                ShellDerbyClient derbyClient = (ShellDerbyClient) this.client();
                item.setDbClient(derbyClient);
                String schema = this.schema();
                if (StringUtil.isBlank(schema)) {
                    schema = derbyClient.schema();
                }
                item.setDbName(schema);
                if (StringUtil.isBlank(item.explicitReferencedSchema())) {
                    item.setReferencedDatabase(schema);
                }
            }
            case H2 -> {
                H2ForeignKey item = (H2ForeignKey) foreignKey;
                item.setColumnList(columns);
                ShellH2Client h2Client =
                        (ShellH2Client) this.client();
                item.setDbClient(h2Client);
                // H2 外键的“引用库/模式”列在设计页隐藏，新增外键必须按当前表所在模式定作用域，
                // 否则引用表下拉固定查询连接默认模式（PUBLIC），非默认模式下的父表全部不可见。
                String schema = this.schema();
                if (StringUtil.isBlank(schema)) {
                    schema = h2Client.schema();
                }
                item.setDbName(schema);
                if (StringUtil.isBlank(item.explicitReferencedSchema())) {
                    item.setReferencedDatabase(schema);
                }
            }
            case HSQLDB -> {
                HsqldbForeignKey item = (HsqldbForeignKey) foreignKey;
                item.setColumnList(columns);
                ShellHsqldbClient hsqldbClient = (ShellHsqldbClient) this.client();
                item.setDbClient(hsqldbClient);
                String schema = this.schema();
                if (StringUtil.isBlank(schema)) {
                    schema = hsqldbClient.schema();
                }
                item.setDbName(schema);
                if (StringUtil.isBlank(item.explicitReferencedSchema())) {
                    item.setReferencedDatabase(schema);
                }
            }
            case SQLITE -> {
                SQLiteForeignKey item = (SQLiteForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellSqliteClient) this.client());
            }
            case ACCESS -> {
                AccessForeignKey item = (AccessForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellAccessClient) this.client());
            }
            case DUCKDB -> {
                DuckdbForeignKey item = (DuckdbForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellDuckdbClient) this.client());
                if (StringUtil.isNotBlank(this.schema())) {
                    item.setDbName(this.dbName());
                    item.setSchema(this.schema());
                }
            }
            case CLICKHOUSE -> {
                ClickhouseForeignKey item = (ClickhouseForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellClickhouseClient) this.client());
            }
            case CRATEDB -> {
                CrateDBForeignKey item = (CrateDBForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setDbClient((ShellCrateDBClient) this.client());
            }
            case PHOENIX -> {
                PhoenixForeignKey item = (PhoenixForeignKey) foreignKey;
                item.setColumnList(columns);
                item.setSchema(this.schema());
            }
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        }
    }

    @Override
    public void initDesignTrigger(DBTrigger trigger, String tableName) {
        // 与 initDesignIndex 同理：新增状态由表设计页的新增入口设置，
        // 这里只负责刷新上下文，避免已有触发器被误标为新增。
        trigger.setTableName(tableName);
        if (this.getDialect() == DBDialect.DUCKDB) {
            trigger.setDbName(this.dbName());
            trigger.setSchema(this.schema());
        }
    }

    @Override
    public void loadDesignData(ShellDBTableDesignData data, String tableName) {
        if (this.getDialect() == DBDialect.H2) {
            this.loadH2DesignData(data, tableName);
            return;
        }
        if (this.getDialect() == DBDialect.HSQLDB) {
            this.loadHsqldbDesignData(data, tableName);
            return;
        }
        if (this.getDialect() == DBDialect.SQLITE) {
            this.loadSqliteDesignData(data, tableName);
            return;
        }
        DBTable table = this.selectTable(tableName);
        data.setTable(table);
        data.setComment(table == null ? null : table.getComment());
        data.getColumns().addAll(ShellDBModelUtil.copyList(this.columns(tableName)));
        data.getIndexes().addAll(ShellDBModelUtil.copyList(this.indexes(tableName)));
        if (this.supportForeignKey()) {
            data.getForeignKeys().addAll(ShellDBModelUtil.copyList(this.foreignKeys(tableName)));
        }
        if (this.supportTrigger()) {
            data.getTriggers().addAll(ShellDBModelUtil.copyList(this.triggers(tableName)));
        }
        if (this.supportCheck()) {
            data.getChecks().addAll(ShellDBModelUtil.copyList(this.checks(tableName)));
        }
    }

    private void loadH2DesignData(ShellDBTableDesignData data, String tableName) {
        H2Table table = this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
        data.setTable(table);
        data.setComment(table == null ? null : table.getComment());
        String createSql = ((ShellH2Client) this.client()).showCreate(this.schema(), tableName);
        if (table != null) {
            table.setConstraints(H2ColumnDefinitionParser.baseTableConstraints(createSql));
        }
        data.setConstraints(H2ColumnDefinitionParser.baseTableConstraints(createSql));
        data.getChecks().addAll(ShellDBModelUtil.<H2Check>copyList(
                H2ColumnDefinitionParser.checksExcludingColumns(createSql, this.columns(tableName))));
        data.getColumns().addAll(ShellDBModelUtil.<H2Column>copyList(this.columns(tableName)));
        data.getIndexes().addAll(ShellDBModelUtil.copyList(this.indexes(tableName).stream()
                .filter(item -> StringUtil.isNotBlank(item.getDefinition())).toList()));
        data.getTriggers().addAll(ShellDBModelUtil.copyList(this.triggers(tableName).stream()
                .filter(item -> StringUtil.isNotBlank(item.getDefinition())).toList()));
        data.getForeignKeys().addAll(ShellDBModelUtil.<H2ForeignKey>copyList(
                H2ColumnDefinitionParser.foreignKeys(createSql)));
    }

    private void loadHsqldbDesignData(ShellDBTableDesignData data, String tableName) {
        HsqldbTable table = this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
        data.setTable(table);
        data.setComment(table == null ? null : table.getComment());
        String createSql = ((ShellHsqldbClient) this.client()).showCreate(this.schema(), tableName);
        if (table != null) {
            table.setConstraints(HsqldbColumnDefinitionParser.baseTableConstraints(createSql));
        }
        data.setConstraints(HsqldbColumnDefinitionParser.baseTableConstraints(createSql));
        data.getChecks().addAll(ShellDBModelUtil.<HsqldbCheck>copyList(
                HsqldbColumnDefinitionParser.checksExcludingColumns(createSql, this.columns(tableName))));
        data.getColumns().addAll(ShellDBModelUtil.<HsqldbColumn>copyList(this.columns(tableName)));
        data.getIndexes().addAll(ShellDBModelUtil.copyList(this.indexes(tableName).stream()
                .filter(item -> StringUtil.isNotBlank(item.getDefinition())).toList()));
        data.getTriggers().addAll(ShellDBModelUtil.copyList(this.triggers(tableName).stream()
                .filter(item -> StringUtil.isNotBlank(item.getDefinition())).toList()));
        data.getForeignKeys().addAll(ShellDBModelUtil.<HsqldbForeignKey>copyList(
                HsqldbColumnDefinitionParser.foreignKeys(createSql)));
    }

    private void loadSqliteDesignData(ShellDBTableDesignData data, String tableName) {
        SQLiteTable table = this.client().selectTable(this.client().tableParam(this.dbName(), null, tableName));
        data.setTable(table);
        String createSql = ((ShellSqliteClient) this.client()).showCreate(tableName);
        if (table != null) {
            table.setConstraints(SQLiteColumnDefinitionParser.baseTableConstraints(createSql));
        }
        data.setConstraints(SQLiteColumnDefinitionParser.baseTableConstraints(createSql));
        data.getChecks().addAll(ShellDBModelUtil.<SQLiteCheck>copyList(
                SQLiteColumnDefinitionParser.checks(createSql)));
        data.getForeignKeys().addAll(ShellDBModelUtil.<SQLiteForeignKey>copyList(
                SQLiteColumnDefinitionParser.foreignKeys(createSql)));
        data.getColumns().addAll(ShellDBModelUtil.<SQLiteColumn>copyList(table == null ? List.of() : table.getColumns()));
        data.getIndexes().addAll(ShellDBModelUtil.copyList(this.indexes(tableName).stream()
                .filter(item -> StringUtil.isNotBlank(item.getDefinition())).toList()));
        data.getTriggers().addAll(ShellDBModelUtil.copyList(this.triggers(tableName).stream()
                .filter(item -> StringUtil.isNotBlank(item.getDefinition())).toList()));
    }

    @Override
    public DBTable createTableDesign(DBTableCreateParam<?> param) {
        DBTable created = ShellTableTarget.super.createTableDesign(param);
        // H2/HSQLDB/SQLite 的索引、触发器以定义 SQL 保存，普通 createTable 不会执行它们
        if (this.getDialect() == DBDialect.H2 || this.getDialect() == DBDialect.HSQLDB || this.getDialect() == DBDialect.SQLITE) {
            this.createChangedIndexes(param.getIndexes(), "", param.tableName());
            this.createChangedTriggers(param.getTriggers(), "", param.tableName());
        }
        return created;
    }

    @Override
    public DBTableCreateParam<?> createTableDesignParam(DBTable table, DBColumns<? extends DBColumn> columns,
                                                        DBIndexs<? extends DBIndex> indexes,
                                                        DBForeignKeys<? extends DBForeignKey> foreignKeys,
                                                        DBTriggers<? extends DBTrigger> triggers,
                                                        DBChecks<? extends DBCheck> checks) {
        if (this.getDialect() == DBDialect.SQLITE) {
            SQLiteTable sqlite = (SQLiteTable) table;
            sqlite.setColumns(this.sqliteColumns(columns));
            sqlite.setConstraints(this.buildSqliteConstraints(sqlite.getConstraints(), foreignKeys, checks));
            DBTableCreateParam<SQLiteTable> param = new DBTableCreateParam<>(sqlite);
            param.setColumns(columns);
            param.setIndexes(indexes);
            param.setForeignKeys(foreignKeys);
            param.setTriggers(triggers);
            param.setChecks(checks);
            return param;
        }
        DBTableCreateParam<?> param = ShellTableTarget.super.createTableDesignParam(table, columns, indexes, foreignKeys, triggers, checks);
        return param;
    }

    @Override
    public DBTableAlertParam<?> alterTableDesignParam(DBTable table, DBColumns<? extends DBColumn> columns,
                                                      DBIndexs<? extends DBIndex> indexes,
                                                      DBForeignKeys<? extends DBForeignKey> foreignKeys,
                                                      DBTriggers<? extends DBTrigger> triggers,
                                                      DBChecks<? extends DBCheck> checks) {
        if (this.getDialect() == DBDialect.SQLITE) {
            SQLiteTable sqlite = (SQLiteTable) table;
            sqlite.setColumns(this.sqliteColumns(columns));
            sqlite.setConstraints(this.buildSqliteConstraints(sqlite.getConstraints(), foreignKeys, checks));
            DBTableAlertParam<SQLiteTable> param = new DBTableAlertParam<>(sqlite);
            param.setColumns(columns);
            param.setIndexes(indexes);
            param.setForeignKeys(foreignKeys);
            param.setTriggers(triggers);
            param.setChecks(checks);
            this.client().applyScope(param, this.dbName(), this.schema());
            return param;
        }
        return ShellTableTarget.super.alterTableDesignParam(table, columns, indexes, foreignKeys, triggers, checks);
    }

    private List<SQLiteColumn> sqliteColumns(DBColumns<? extends DBColumn> columns) {
        List<SQLiteColumn> result = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column instanceof SQLiteColumn sqlite) {
                    result.add(sqlite);
                }
            }
        }
        return result;
    }

    private String buildSqliteConstraints(String base, DBForeignKeys<? extends DBForeignKey> foreignKeys,
                                          DBChecks<? extends DBCheck> checks) {
        List<String> definitions = new ArrayList<>();
        if (StringUtil.isNotBlank(base)) {
            definitions.add(base);
        }
        if (foreignKeys != null) {
            for (DBForeignKey item : foreignKeys) {
                if (item instanceof SQLiteForeignKey fk && !fk.isDeleted() && !fk.isInvalid()) {
                    definitions.add(fk.toConstraintSql());
                }
            }
        }
        if (checks != null) {
            for (DBCheck item : checks) {
                if (item instanceof SQLiteCheck check && !check.isDeleted() && !check.isInvalid()) {
                    definitions.add(check.toConstraintSql());
                }
            }
        }
        return String.join(",\n", definitions);
    }

    @Override
    public void alterTableDesign(String originalName, DBTableAlertParam<?> param) {
        DBDialect dialect = this.getDialect();
        if (dialect == DBDialect.H2 || dialect == DBDialect.HSQLDB) {
            // H2/HSQLDB 索引/触发器由表变更生成器在 alterTable 的同一批次内处理：
            // DROP 在改字段前、CREATE 在表改名后，并统一限定模式与最终表名。
            // 旧实现在此处单独 drop/create，与生成器重复执行（新建索引会 Index already exists，
            // 定义残留旧表名会 Table not found），故整段停用，改由生成器统一负责。
            // this.dropChangedIndexes(param.getIndexes());
            // this.dropChangedTriggers(param.getTriggers());
            // this.alterTable(param);
            // this.createChangedIndexes(param.getIndexes(), originalName, param.tableName());
            // this.createChangedTriggers(param.getTriggers(), originalName, param.tableName());
            this.alterTable(param);
        } else if (dialect == DBDialect.SQLITE) {
            // SQLite 重建表时会按库中现有定义重建索引/触发器；若保存后再单独 CREATE 设计页
            // 认为「已变更」的索引，就会与重建出的同名索引冲突（index xxx already exists）。
            // 因此把删除、重建、变更创建合并进 updateTable 的同一个事务，每个对象只创建一次。
            List<String> dropIndexNames = this.sqliteDropIndexNames(param.getIndexes());
            List<String> createIndexSql = this.sqliteCreateIndexSql(
                    param.getIndexes(), originalName, param.tableName());
            List<String> dropTriggerNames = this.sqliteDropTriggerNames(param.getTriggers());
            List<String> createTriggerSql = this.sqliteCreateTriggerSql(
                    param.getTriggers(), originalName, param.tableName());
            ((ShellSqliteClient) this.client()).updateTable(
                    this.dbName(), this.schema(), originalName, (SQLiteTable) param.getTable(),
                    dropIndexNames, createIndexSql, dropTriggerNames, createTriggerSql);
        } else {
            this.alterTable(param);
        }
        ShellDBTableEventUtil.tableAlerted(originalName, this);
    }

    private void dropChangedIndexes(DBIndexs<? extends DBIndex> indexes) {
        if (indexes == null) {
            return;
        }
        for (DBIndex index : indexes) {
            if (index.isDeleted() || (!index.isCreated() && index.isChangedDefinition())) {
                String name = StringUtil.blankToDefault(index.originalName(), index.getName());
                if (StringUtil.isNotBlank(name)) {
                    DBIndexBase target = new DBIndexBase(this.getDialect());
                    target.setName(name);
                    target.setDbName(this.dbName());
                    target.setSchema(this.schema());
                    this.client().dropIndex(target);
                }
            }
        }
    }

    private void dropChangedTriggers(DBTriggers<? extends DBTrigger> triggers) {
        if (triggers == null) {
            return;
        }
        for (DBTrigger trigger : triggers) {
            if (trigger.isDeleted() || (!trigger.isCreated() && trigger.isChangedDefinition())) {
                String name = StringUtil.blankToDefault(trigger.originalName(), trigger.getName());
                if (StringUtil.isNotBlank(name)) {
                    DBTriggerBase target = new DBTriggerBase(this.getDialect());
                    target.setName(name);
                    target.setDbName(this.dbName());
                    target.setSchema(this.schema());
                    target.setTableName(trigger.getTableName());
                    this.client().dropTrigger(target);
                }
            }
        }
    }

    /**
     * 收集 SQLite 重建表事务内需要先删除的索引名。
     * 仅删除、改名或定义变更的索引需要删除；新增索引没有旧对象。
     *
     * @param indexes 设计页索引集合
     * @return 待删除的索引名
     */
    static List<String> sqliteDropIndexNames(DBIndexs<? extends DBIndex> indexes) {
        List<String> names = new ArrayList<>();
        if (indexes == null) {
            return names;
        }
        for (DBIndex index : indexes) {
            if (index.isDeleted() || (!index.isCreated() && index.isChangedDefinition())) {
                String name = StringUtil.blankToDefault(index.originalName(), index.getName());
                if (StringUtil.isNotBlank(name) && !names.contains(name)) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    /**
     * 收集 SQLite 重建表事务内需要创建的索引 SQL。
     *
     * @param indexes      设计页索引集合
     * @param previousName 原表名
     * @param targetName   目标表名
     * @return 待创建的索引 SQL
     */
    static List<String> sqliteCreateIndexSql(DBIndexs<? extends DBIndex> indexes,
                                              String previousName, String targetName) {
        List<String> sqls = new ArrayList<>();
        if (indexes == null) {
            return sqls;
        }
        for (DBIndex item : indexes) {
            if (item instanceof SQLiteIndex index && !index.isDeleted()
                    && StringUtil.isNotBlank(index.getDefinition())
                    && (index.isCreated() || index.isChangedDefinition())) {
                sqls.add(index.normalizedDefinition(previousName, targetName));
            }
        }
        return sqls;
    }

    /**
     * 收集 SQLite 重建表事务内需要先删除的触发器名。
     *
     * @param triggers 设计页触发器集合
     * @return 待删除的触发器名
     */
    static List<String> sqliteDropTriggerNames(DBTriggers<? extends DBTrigger> triggers) {
        List<String> names = new ArrayList<>();
        if (triggers == null) {
            return names;
        }
        for (DBTrigger trigger : triggers) {
            if (trigger.isDeleted() || (!trigger.isCreated() && trigger.isChangedDefinition())) {
                String name = StringUtil.blankToDefault(trigger.originalName(), trigger.getName());
                if (StringUtil.isNotBlank(name) && !names.contains(name)) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    /**
     * 收集 SQLite 重建表事务内需要创建的触发器 SQL。
     *
     * @param triggers     设计页触发器集合
     * @param previousName 原表名
     * @param targetName   目标表名
     * @return 待创建的触发器 SQL
     */
    static List<String> sqliteCreateTriggerSql(DBTriggers<? extends DBTrigger> triggers,
                                                String previousName, String targetName) {
        List<String> sqls = new ArrayList<>();
        if (triggers == null) {
            return sqls;
        }
        for (DBTrigger item : triggers) {
            if (item instanceof SQLiteTrigger trigger && !trigger.isDeleted()
                    && StringUtil.isNotBlank(trigger.getDefinition())
                    && (trigger.isCreated() || trigger.isChangedDefinition())) {
                sqls.add(trigger.normalizedDefinition(previousName, targetName));
            }
        }
        return sqls;
    }

    private void createChangedIndexes(DBIndexs<? extends DBIndex> indexes, String previousName, String targetName) {
        if (indexes == null) {
            return;
        }
        for (DBIndex item : indexes) {
            if (item instanceof SQLiteIndex index && !index.isDeleted()
                    && StringUtil.isNotBlank(index.getDefinition())
                    && (index.isCreated() || index.isChangedDefinition())) {
                this.client().executeIndexSql(this.dbName(), this.schema(),
                        List.of(index.normalizedDefinition(previousName, targetName)));
            } else if (item instanceof H2Index index && !index.isDeleted()
                    && StringUtil.isNotBlank(index.getDefinition())
                    && (index.isCreated() || index.isChangedDefinition())) {
                this.client().executeIndexSql(this.dbName(), this.schema(),
                        List.of(index.normalizedDefinition(previousName, targetName)));
            } else if (item instanceof HsqldbIndex index && !index.isDeleted()
                    && StringUtil.isNotBlank(index.getDefinition())
                    && (index.isCreated() || index.isChangedDefinition())) {
                this.client().executeIndexSql(this.dbName(), this.schema(),
                        List.of(index.normalizedDefinition(previousName, targetName)));
            }
        }
    }

    private void createChangedTriggers(DBTriggers<? extends DBTrigger> triggers, String previousName, String targetName) {
        if (triggers == null) {
            return;
        }
        for (DBTrigger item : triggers) {
            if (item instanceof SQLiteTrigger trigger && !trigger.isDeleted()
                    && StringUtil.isNotBlank(trigger.getDefinition())
                    && (trigger.isCreated() || trigger.isChangedDefinition())) {
                this.client().executeTriggerSql(this.dbName(), this.schema(),
                        List.of(trigger.normalizedDefinition(previousName, targetName)));
            } else if (item instanceof H2Trigger trigger && !trigger.isDeleted()
                    && StringUtil.isNotBlank(trigger.getDefinition())
                    && (trigger.isCreated() || trigger.isChangedDefinition())) {
                this.client().executeTriggerSql(this.dbName(), this.schema(),
                        List.of(trigger.normalizedDefinition(previousName, targetName)));
            } else if (item instanceof HsqldbTrigger trigger && !trigger.isDeleted()
                    && StringUtil.isNotBlank(trigger.getDefinition())
                    && (trigger.isCreated() || trigger.isChangedDefinition())) {
                this.client().executeTriggerSql(this.dbName(), this.schema(),
                        List.of(trigger.normalizedDefinition(previousName, targetName)));
            }
        }
    }

    @Override
    public String createTableDesignSql(DBTableCreateParam<?> param) {
        if (this.getDialect() == DBDialect.H2) {
            return this.h2PreviewSql(param);
        }
        if (this.getDialect() == DBDialect.HSQLDB) {
            return this.hsqldbPreviewSql(param);
        }
        if (this.getDialect() == DBDialect.SQLITE) {
            return this.sqlitePreviewSql(param);
        }
        return ShellTableTarget.super.createTableDesignSql(param);
    }

    private String h2PreviewSql(DBTableCreateParam<?> param) {
        StringBuilder sql = new StringBuilder(DBTableCreateSqlGenerator.generateSqlSingle(param, H2TableCreateSqlGenerator.class));
        for (String commentSql : H2TableCreateSqlGenerator.commentSql(
                param.getTable().getSchema(), param.tableName(), param.getTable().getComment(), param.getColumns())) {
            sql.append('\n').append(commentSql).append(';');
        }
        String previous = StringUtil.blankToDefault(param.getTable().originalName(), "");
        String targetName = param.tableName();
        if (param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index instanceof H2Index h2 && !h2.isDeleted() && StringUtil.isNotBlank(h2.getDefinition())) {
                    sql.append('\n').append(h2.normalizedDefinition(previous, targetName));
                }
            }
        }
        if (param.getTriggers() != null) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger instanceof H2Trigger h2 && !h2.isDeleted() && StringUtil.isNotBlank(h2.getDefinition())) {
                    sql.append('\n').append(h2.normalizedDefinition(previous, targetName));
                }
            }
        }
        return sql.toString();
    }

    private String hsqldbPreviewSql(DBTableCreateParam<?> param) {
        StringBuilder sql = new StringBuilder(DBTableCreateSqlGenerator.generateSqlSingle(param, HsqldbTableCreateSqlGenerator.class));
        for (String commentSql : HsqldbTableCreateSqlGenerator.commentSql(
                param.getTable().getSchema(), param.tableName(), param.getTable().getComment(), param.getColumns())) {
            sql.append('\n').append(commentSql).append(';');
        }
        String previous = StringUtil.blankToDefault(param.getTable().originalName(), "");
        String targetName = param.tableName();
        if (param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index instanceof HsqldbIndex hsqldbIndex && !hsqldbIndex.isDeleted() && StringUtil.isNotBlank(hsqldbIndex.getDefinition())) {
                    sql.append('\n').append(hsqldbIndex.normalizedDefinition(previous, targetName));
                }
            }
        }
        if (param.getTriggers() != null) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger instanceof HsqldbTrigger hsqldbTrigger && !hsqldbTrigger.isDeleted() && StringUtil.isNotBlank(hsqldbTrigger.getDefinition())) {
                    sql.append('\n').append(hsqldbTrigger.normalizedDefinition(previous, targetName));
                }
            }
        }
        return sql.toString();
    }

    private String sqlitePreviewSql(DBTableCreateParam<?> param) {
        SQLiteTable table = (SQLiteTable) param.getTable();
        StringBuilder sql = new StringBuilder(SQLiteTableCreateSqlGenerator.createTable(
                param.tableName(), table.getColumns(), table.getConstraints(),
                table.isWithoutRowid(), table.isStrict()));
        String previous = StringUtil.blankToDefault(table.originalName(), "");
        String targetName = param.tableName();
        if (param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index instanceof SQLiteIndex sqlite && !sqlite.isDeleted()
                        && StringUtil.isNotBlank(sqlite.getDefinition())) {
                    sql.append('\n').append(sqlite.normalizedDefinition(previous, targetName));
                }
            }
        }
        if (param.getTriggers() != null) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger instanceof SQLiteTrigger sqlite && !sqlite.isDeleted()
                        && StringUtil.isNotBlank(sqlite.getDefinition())) {
                    sql.append('\n').append(sqlite.normalizedDefinition(previous, targetName));
                }
            }
        }
        return sql.toString();
    }

}
