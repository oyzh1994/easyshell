package cn.oyzh.easyshell.db.query;

import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecord;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecordPrimaryKey;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixQueryEditor;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixQueryUtil;
import cn.oyzh.easyshell.trees.phoenix.root.ShellPhoenixRootTreeItem;
import cn.oyzh.easyshell.trees.phoenix.schema.ShellPhoenixSchemaTreeItem;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixViewFactory;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecord;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecordPrimaryKey;
import cn.oyzh.easyshell.query.cratedb.ShellCrateDBQueryEditor;
import cn.oyzh.easyshell.query.cratedb.ShellCrateDBQueryUtil;
import cn.oyzh.easyshell.trees.cratedb.root.ShellCrateDBRootTreeItem;
import cn.oyzh.easyshell.trees.cratedb.schema.ShellCrateDBSchemaTreeItem;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBViewFactory;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.easyshell.query.iris.ShellIrisQueryEditor;
import cn.oyzh.easyshell.query.iris.ShellIrisQueryUtil;
import cn.oyzh.easyshell.trees.iris.schema.ShellIrisSchemaTreeItem;
import cn.oyzh.easyshell.util.iris.ShellIrisViewFactory;
import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcScopeTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcViewFactory;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineRecord;
import cn.oyzh.easyshell.tdengine.object.TdengineRecordPrimaryKey;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineQueryEditor;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineQueryUtil;
import cn.oyzh.easyshell.trees.tdengine.database.ShellTdengineDatabaseTreeItem;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineViewFactory;

import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecordPrimaryKey;
import cn.oyzh.easyshell.query.clickhouse.ShellClickhouseQueryEditor;
import cn.oyzh.easyshell.query.clickhouse.ShellClickhouseQueryUtil;
import cn.oyzh.easyshell.trees.clickhouse.database.ShellClickhouseDatabaseTreeItem;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseViewFactory;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecord;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecordPrimaryKey;
import cn.oyzh.easyshell.query.duckdb.ShellDuckdbQueryEditor;
import cn.oyzh.easyshell.query.duckdb.ShellDuckdbQueryUtil;
import cn.oyzh.easyshell.trees.duckdb.root.ShellDuckdbRootTreeItem;
import cn.oyzh.easyshell.trees.duckdb.schema.ShellDuckdbSchemaTreeItem;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbViewFactory;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.object.AccessRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordPrimaryKey;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryEditor;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryUtil;
import cn.oyzh.easyshell.trees.influxdb.database.ShellInfluxdbDatabaseTreeItem;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbViewFactory;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey;
import cn.oyzh.easyshell.access.object.AccessRecordPrimaryKey;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengRecord;
import cn.oyzh.easyshell.dameng.object.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.util.access.ShellAccessViewFactory;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbViewFactory;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.easyshell.hive.object.HiveRecordPrimaryKey;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryEditor;
import cn.oyzh.easyshell.db.data.adapter.TrinoDataAdapter;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.easyshell.trino.object.TrinoRecordPrimaryKey;
import cn.oyzh.easyshell.query.trino.ShellTrinoQueryEditor;
import cn.oyzh.easyshell.query.trino.ShellTrinoExecuteResult;
import cn.oyzh.easyshell.query.trino.ShellTrinoQueryUtil;
import cn.oyzh.easyshell.trees.trino.schema.ShellTrinoSchemaTreeItem;
import cn.oyzh.easyshell.util.trino.ShellTrinoViewFactory;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryResult;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryUtil;
import cn.oyzh.easyshell.trees.hive.database.ShellHiveDatabaseTreeItem;
import cn.oyzh.easyshell.util.hive.ShellHiveViewFactory;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.db.data.adapter.PostgresqlDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.OpenGaussDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.KingbaseDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecordPrimaryKey;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyRecord;
import cn.oyzh.easyshell.derby.object.DerbyRecordPrimaryKey;
import cn.oyzh.easyshell.h2.object.H2Record;
import cn.oyzh.easyshell.h2.object.H2RecordPrimaryKey;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.mariadb.object.MariadbRecord;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecord;
import cn.oyzh.easyshell.mariadb.object.MariadbRecordPrimaryKey;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecord;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecordPrimaryKey;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecordPrimaryKey;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlRecord;
import cn.oyzh.easyshell.mysql.object.MysqlRecordPrimaryKey;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRecord;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRecordPrimaryKey;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryEditor;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryUtil;
import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlViewFactory;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.tidb.object.TidbRecord;
import cn.oyzh.easyshell.dolt.object.DoltRecord;
import cn.oyzh.easyshell.tidb.object.TidbRecordPrimaryKey;
import cn.oyzh.easyshell.dolt.object.DoltRecordPrimaryKey;
import cn.oyzh.easyshell.query.tidb.ShellTidbQueryEditor;
import cn.oyzh.easyshell.query.dolt.ShellDoltQueryEditor;
import cn.oyzh.easyshell.query.tidb.ShellTidbQueryUtil;
import cn.oyzh.easyshell.query.dolt.ShellDoltQueryUtil;
import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.dolt.database.ShellDoltDatabaseTreeItem;
import cn.oyzh.easyshell.util.tidb.ShellTidbViewFactory;
import cn.oyzh.easyshell.util.dolt.ShellDoltViewFactory;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.oracle.object.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecord;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordPrimaryKey;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordFilter;
import cn.oyzh.easyshell.trees.cockroachdb.schema.ShellCockroachDBSchemaTreeItem;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBQueryEditor;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBQueryUtil;
import cn.oyzh.easyshell.db.data.adapter.CockroachDBDataAdapter;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBViewFactory;
import cn.oyzh.easyshell.kingbase.object.KingbaseColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecord;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordPrimaryKey;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecordPrimaryKey;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecordPrimaryKey;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdQueryEditor;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdQueryUtil;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryEditor;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryUtil;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryEditor;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryUtil;
import cn.oyzh.easyshell.query.h2.ShellH2QueryEditor;
import cn.oyzh.easyshell.query.derby.ShellDerbyQueryEditor;
import cn.oyzh.easyshell.query.h2.ShellH2QueryUtil;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryEditor;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryUtil;
import cn.oyzh.easyshell.query.derby.ShellDerbyQueryUtil;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryEditor;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxQueryEditor;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryUtil;
import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseQueryEditor;
import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseQueryUtil;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxQueryUtil;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryEditor;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryUtil;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryEditor;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryUtil;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryEditor;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussQueryEditor;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryEditor;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryUtil;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussQueryUtil;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryUtil;
import cn.oyzh.easyshell.query.access.ShellAccessQueryEditor;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryEditor;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryResult;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryUtil;
import cn.oyzh.easyshell.query.access.ShellAccessQueryUtil;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryEditor;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryUtil;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryEditor;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.trees.firebird.schema.ShellFirebirdSchemaTreeItem;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.derby.root.ShellDerbyRootTreeItem;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.root.ShellHsqldbRootTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.schema.ShellHsqldbSchemaTreeItem;
import cn.oyzh.easyshell.trees.derby.schema.ShellDerbySchemaTreeItem;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.polardbx.database.ShellPolardbxDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;
import cn.oyzh.easyshell.trees.kingbase.schema.ShellKingbaseSchemaTreeItem;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcQueryEditor;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcQueryUtil;
import cn.oyzh.easyshell.trees.access.root.ShellAccessRootTreeItem;
import cn.oyzh.easyshell.trees.questdb.root.ShellQuestdbRootTreeItem;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdViewFactory;
import cn.oyzh.easyshell.util.dameng.ShellDamengViewFactory;
import cn.oyzh.easyshell.util.db2.ShellDb2ViewFactory;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbViewFactory;
import cn.oyzh.easyshell.util.derby.ShellDerbyViewFactory;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbViewFactory;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxViewFactory;
import cn.oyzh.easyshell.util.mysql.ShellMysqlViewFactory;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseViewFactory;
import cn.oyzh.easyshell.util.oracle.ShellOracleViewFactory;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlViewFactory;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussViewFactory;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseViewFactory;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteViewFactory;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;

import javafx.scene.control.TreeItem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 统一查询页目标适配。
 * <p>
 * 使用显式 instanceof 分支将 9 种数据库的树节点转换为
 * {@link ShellQueryTarget}，不删除、不修改旧树节点与旧查询页。
 * Mongo 查询页不在这里处理。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public final class ShellQueryTargets {

    /**
     * 构造ShellQueryTargets实例
     */
    private ShellQueryTargets() {
    }

    /**
     * 将树节点转换为统一查询页目标。
     *
     * @param source 树节点
     * @return 目标对象，不支持时返回 null
     */
    @SuppressWarnings("unchecked")
    public static ShellQueryTarget of(Object source) {
        if (source instanceof ShellFirebirdSchemaTreeItem item) {
            return builder(item, DBDialect.FIREBIRD, item.connectName(), item.schema())
                    .editor(ShellFirebirdQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellFirebirdQueryUtil.index(item.connect().getId()), item.schema()))
                    .index(() -> ShellFirebirdQueryUtil.useScope(item.client(), item.schema()))
                    .refreshIndex(() -> ShellFirebirdQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.schema());
                        // 两级结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        // 新增查询
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {// 修改查询
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        FirebirdRecord r = (FirebirdRecord) record;
                        FirebirdRecordPrimaryKey key = (FirebirdRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<FirebirdRecordPrimaryKey> param = new DBRecordInsertParam<>(null, result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            // 处理回显
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        FirebirdRecord r = (FirebirdRecord) record;
                        FirebirdRecordPrimaryKey key = (FirebirdRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<FirebirdRecordPrimaryKey> param = new DBRecordUpdateParam<>(null, result.schema());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        // 主键存在，则根据主键更新
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            // 如果主键未变更，则移除主键数据
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            // 更新行
                            item.client().updateRecord(param);
                            DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            // 处理回显
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {// 主键不存在，则根据所有字段更新
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        FirebirdRecord r = (FirebirdRecord) record;
                        FirebirdRecordPrimaryKey key = (FirebirdRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<FirebirdRecordPrimaryKey> param = new DBRecordDeleteParam<>(null, result.schema());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellFirebirdViewFactory.exportData(item.client(), result.schema(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellDamengSchemaTreeItem item) {
            return builder(item, DBDialect.DAMENG, item.connectName(), item.schema())
                    .editor(ShellDamengQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellDamengQueryUtil.index(item.connect().getId()), item.schema()))
                    .index(() -> ShellDamengQueryUtil.useScope(item.client(), item.schema()))
                    .refreshIndex(() -> ShellDamengQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.schema());
                        // 两级结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        // 新增查询
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {// 修改查询
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        DamengRecord r = (DamengRecord) record;
                        DamengRecordPrimaryKey key = (DamengRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<DamengRecordPrimaryKey> param = new DBRecordInsertParam<>(null, result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            // 处理回显
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        DamengRecord r = (DamengRecord) record;
                        DamengRecordPrimaryKey key = (DamengRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<DamengRecordPrimaryKey> param = new DBRecordUpdateParam<>(null, result.schema());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        // 主键存在，则根据主键更新
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            // 如果主键未变更，则移除主键数据
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            // 更新行
                            item.client().updateRecord(param);
                            DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            // 处理回显
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {// 主键不存在，则根据所有字段更新
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        DamengRecord r = (DamengRecord) record;
                        DamengRecordPrimaryKey key = (DamengRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<DamengRecordPrimaryKey> param = new DBRecordDeleteParam<>(null, result.schema());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellDamengViewFactory.exportData(item.client(), result.schema(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellDb2SchemaTreeItem item) {
            return builder(item, DBDialect.DB2, item.connectName(), item.schema())
                    .editor(ShellDb2QueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellDb2QueryUtil.index(item.connect().getId()), item.schema()))
                    .index(() -> ShellDb2QueryUtil.useScope(item.client(), item.schema()))
                    .refreshIndex(() -> ShellDb2QueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.schema());
                        // 两级结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        Db2Record r = (Db2Record) record;
                        Db2RecordPrimaryKey key = (Db2RecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<Db2RecordPrimaryKey> param = new DBRecordInsertParam<>(null, result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        Db2Record r = (Db2Record) record;
                        Db2RecordPrimaryKey key = (Db2RecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<Db2RecordPrimaryKey> param = new DBRecordUpdateParam<>(null, result.schema());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        Db2Record r = (Db2Record) record;
                        Db2RecordPrimaryKey key = (Db2RecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<Db2RecordPrimaryKey> param = new DBRecordDeleteParam<>(null, result.schema());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        String schema = StringUtil.isNotBlank(result.schema())
                                ? result.schema() : item.schema();
                        ShellDb2ViewFactory.exportData(item.client(), schema, null, 1, exportTable);
                    });
        }
        if (source instanceof ShellOracleSchemaTreeItem item) {
            return builder(item, DBDialect.ORACLE, item.connectName(), item.schema())
                    .editor(ShellOracleQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellOracleQueryUtil.index(item.connect().getId()), item.schema()))
                    .index(() -> ShellOracleQueryUtil.useScope(item.client(), item.schema()))
                    .refreshIndex(() -> ShellOracleQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.schema());
                        // 两级结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        OracleRecord r = (OracleRecord) record;
                        OracleRecordPrimaryKey key = (OracleRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<OracleRecordPrimaryKey> param = new DBRecordInsertParam<>(null, result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        OracleRecord r = (OracleRecord) record;
                        OracleRecordPrimaryKey key = (OracleRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<OracleRecordPrimaryKey> param = new DBRecordUpdateParam<>(null, result.schema());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        OracleRecord r = (OracleRecord) record;
                        OracleRecordPrimaryKey key = (OracleRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<OracleRecordPrimaryKey> param = new DBRecordDeleteParam<>(null, result.schema());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        String schema = StringUtil.isNotBlank(result.schema())
                                ? result.schema() : item.schema();
                        ShellOracleViewFactory.exportData(item.client(), schema, null, 1, exportTable);
                    });
        }
        if (source instanceof ShellPostgresqlSchemaTreeItem item) {
            return builder(item, DBDialect.POSTGRESQL, item.connectName(), item.schema())
                    .editor(ShellPostgresqlQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    // 补全索引按「库+模式」加载，编辑器的补全作用域必须与之相同
                    .indexScope(PostgresqlDataAdapter.scopeName(item.dbName(), item.schema()))
                    .indexReady(indexReady(() -> ShellPostgresqlQueryUtil.index(item.connect().getId()),
                            PostgresqlDataAdapter.scopeName(item.dbName(), item.schema())))
                    .index(() -> ShellPostgresqlQueryUtil.useScope(item.client(),
                            PostgresqlDataAdapter.scopeName(item.dbName(), item.schema())))
                    .refreshIndex(() -> ShellPostgresqlQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(item.schema());
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        PostgresqlRecord r = (PostgresqlRecord) record;
                        PostgresqlRecordPrimaryKey key = (PostgresqlRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<PostgresqlRecordPrimaryKey> param = new DBRecordInsertParam<>(item.dbName(), result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<PostgresqlColumn, PostgresqlRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        PostgresqlRecord r = (PostgresqlRecord) record;
                        PostgresqlRecordPrimaryKey key = (PostgresqlRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<PostgresqlRecordPrimaryKey> param = new DBRecordUpdateParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<PostgresqlColumn, PostgresqlRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        PostgresqlRecord r = (PostgresqlRecord) record;
                        PostgresqlRecordPrimaryKey key = (PostgresqlRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<PostgresqlRecordPrimaryKey> param = new DBRecordDeleteParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellPostgresqlViewFactory.exportData(item.client(), PostgresqlDataAdapter.scopeName(item.dbName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellOpenGaussSchemaTreeItem item) {
            return builder(item, DBDialect.OPENGAUSS, item.connectName(), item.schema())
                    .editor(ShellOpenGaussQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    // 补全索引按「库+模式」加载，编辑器的补全作用域必须与之相同
                    .indexScope(OpenGaussDataAdapter.scopeName(item.dbName(), item.schema()))
                    .indexReady(indexReady(() -> ShellOpenGaussQueryUtil.index(item.connect().getId()),
                            OpenGaussDataAdapter.scopeName(item.dbName(), item.schema())))
                    .index(() -> ShellOpenGaussQueryUtil.useScope(item.client(),
                            OpenGaussDataAdapter.scopeName(item.dbName(), item.schema())))
                    .refreshIndex(() -> ShellOpenGaussQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(item.schema());
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        OpenGaussRecord r = (OpenGaussRecord) record;
                        OpenGaussRecordPrimaryKey key = (OpenGaussRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<OpenGaussRecordPrimaryKey> param = new DBRecordInsertParam<>(item.dbName(), result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        OpenGaussRecord r = (OpenGaussRecord) record;
                        OpenGaussRecordPrimaryKey key = (OpenGaussRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<OpenGaussRecordPrimaryKey> param = new DBRecordUpdateParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        OpenGaussRecord r = (OpenGaussRecord) record;
                        OpenGaussRecordPrimaryKey key = (OpenGaussRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<OpenGaussRecordPrimaryKey> param = new DBRecordDeleteParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellOpenGaussViewFactory.exportData(item.client(), OpenGaussDataAdapter.scopeName(item.dbName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellKingbaseSchemaTreeItem item) {
            return builder(item, DBDialect.KINGBASE, item.connectName(), item.schema())
                    .editor(ShellKingbaseQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    // 补全索引按「库+模式」加载，编辑器的补全作用域必须与之相同
                    .indexScope(KingbaseDataAdapter.scopeName(item.dbName(), item.schema()))
                    .indexReady(indexReady(() -> ShellKingbaseQueryUtil.index(item.connect().getId()),
                            KingbaseDataAdapter.scopeName(item.dbName(), item.schema())))
                    .index(() -> ShellKingbaseQueryUtil.useScope(item.client(),
                            KingbaseDataAdapter.scopeName(item.dbName(), item.schema())))
                    .refreshIndex(() -> ShellKingbaseQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(item.schema());
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        KingbaseRecord r = (KingbaseRecord) record;
                        KingbaseRecordPrimaryKey key = (KingbaseRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<KingbaseRecordPrimaryKey> param = new DBRecordInsertParam<>(item.dbName(), result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<KingbaseColumn, KingbaseRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        KingbaseRecord r = (KingbaseRecord) record;
                        KingbaseRecordPrimaryKey key = (KingbaseRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<KingbaseRecordPrimaryKey> param = new DBRecordUpdateParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<KingbaseColumn, KingbaseRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        KingbaseRecord r = (KingbaseRecord) record;
                        KingbaseRecordPrimaryKey key = (KingbaseRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<KingbaseRecordPrimaryKey> param = new DBRecordDeleteParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellKingbaseViewFactory.exportData(item.client(), KingbaseDataAdapter.scopeName(item.dbName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellCockroachDBSchemaTreeItem item) {
            return builder(item, DBDialect.COCKROACHDB, item.connectName(), item.schema())
                    .editor(ShellCockroachDBQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    // 补全索引按「库+模式」加载，编辑器的补全作用域必须与之相同
                    .indexScope(CockroachDBDataAdapter.scopeName(item.dbName(), item.schema()))
                    .indexReady(indexReady(() -> ShellCockroachDBQueryUtil.index(item.connect().getId()),
                            CockroachDBDataAdapter.scopeName(item.dbName(), item.schema())))
                    .index(() -> ShellCockroachDBQueryUtil.useScope(item.client(),
                            CockroachDBDataAdapter.scopeName(item.dbName(), item.schema())))
                    .refreshIndex(() -> ShellCockroachDBQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(item.schema());
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        CockroachDBRecord r = (CockroachDBRecord) record;
                        CockroachDBRecordPrimaryKey key = (CockroachDBRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<CockroachDBRecordPrimaryKey> param = new DBRecordInsertParam<>(item.dbName(), result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        CockroachDBRecord r = (CockroachDBRecord) record;
                        CockroachDBRecordPrimaryKey key = (CockroachDBRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<CockroachDBRecordPrimaryKey> param = new DBRecordUpdateParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        CockroachDBRecord r = (CockroachDBRecord) record;
                        CockroachDBRecordPrimaryKey key = (CockroachDBRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<CockroachDBRecordPrimaryKey> param = new DBRecordDeleteParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellCockroachDBViewFactory.exportData(item.client(), CockroachDBDataAdapter.scopeName(item.dbName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellSqlServerSchemaTreeItem item) {
            return builder(item, DBDialect.SQLSERVER, item.connectName(), item.schema())
                    .editor(ShellSqlServerQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    // 补全索引按「库+模式」加载，编辑器的补全作用域必须与之相同
                    .indexScope(SqlServerDataAdapter.scopeName(item.dbName(), item.schema()))
                    .indexReady(indexReady(() -> ShellSqlServerQueryUtil.index(item.connect().getId()),
                            SqlServerDataAdapter.scopeName(item.dbName(), item.schema())))
                    .index(() -> ShellSqlServerQueryUtil.useScope(item.client(),
                            SqlServerDataAdapter.scopeName(item.dbName(), item.schema())))
                    .refreshIndex(() -> ShellSqlServerQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(item.schema());
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        SqlServerRecord r = (SqlServerRecord) record;
                        SqlServerRecordPrimaryKey key = (SqlServerRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<SqlServerRecordPrimaryKey> param = new DBRecordInsertParam<>(item.dbName(), result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        SqlServerRecord r = (SqlServerRecord) record;
                        SqlServerRecordPrimaryKey key = (SqlServerRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<SqlServerRecordPrimaryKey> param = new DBRecordUpdateParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        SqlServerRecord r = (SqlServerRecord) record;
                        SqlServerRecordPrimaryKey key = (SqlServerRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<SqlServerRecordPrimaryKey> param = new DBRecordDeleteParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellSqlServerViewFactory.exportData(item.client(), SqlServerDataAdapter.scopeName(item.dbName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellIrisSchemaTreeItem item) {
            return builder(item, DBDialect.IRIS, item.connectName(), item.schema())
                    .editor(ShellIrisQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    // 补全索引按「库+模式」加载，编辑器的补全作用域必须与之相同
                    .indexScope(IrisDataAdapter.scopeName(item.dbName(), item.schema()))
                    .indexReady(indexReady(() -> ShellIrisQueryUtil.index(item.connect().getId()),
                            IrisDataAdapter.scopeName(item.dbName(), item.schema())))
                    .index(() -> ShellIrisQueryUtil.useScope(item.client(),
                            IrisDataAdapter.scopeName(item.dbName(), item.schema())))
                    .refreshIndex(() -> ShellIrisQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(item.schema());
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        IrisRecord r = (IrisRecord) record;
                        IrisRecordPrimaryKey key = (IrisRecordPrimaryKey) familyKey(result, r);
                        DBRecordInsertParam<IrisRecordPrimaryKey> param = new DBRecordInsertParam<>(item.dbName(), result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        IrisRecord r = (IrisRecord) record;
                        IrisRecordPrimaryKey key = (IrisRecordPrimaryKey) familyKey(result, r);
                        DBRecordUpdateParam<IrisRecordPrimaryKey> param = new DBRecordUpdateParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(item.dbName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.dbName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        IrisRecord r = (IrisRecord) record;
                        IrisRecordPrimaryKey key = (IrisRecordPrimaryKey) familyKey(result, r);
                        DBRecordDeleteParam<IrisRecordPrimaryKey> param = new DBRecordDeleteParam<>(item.dbName(), result.schema());
                        param.setDbName(item.dbName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellIrisViewFactory.exportData(item.client(), IrisDataAdapter.scopeName(item.dbName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellMysqlDatabaseTreeItem item) {
            return builder(item, DBDialect.MYSQL, item.connectName(), item.dbName())
                    .editor(ShellMysqlQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellMysqlQueryUtil.index(item.connect().getId()), item.dbName()))
                    .index(() -> ShellMysqlQueryUtil.useScope(item.client(), item.dbName()))
                    .refreshIndex(() -> ShellMysqlQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        MysqlRecord r = (MysqlRecord) record;
                        MysqlRecordPrimaryKey key = (MysqlRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<MysqlRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        MysqlRecord r = (MysqlRecord) record;
                        MysqlRecordPrimaryKey key = (MysqlRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<MysqlRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        MysqlRecord r = (MysqlRecord) record;
                        MysqlRecordPrimaryKey key = (MysqlRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<MysqlRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellMysqlViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellTrinoSchemaTreeItem item) {
            String scope = TrinoDataAdapter.scopeName(item.dbName(), item.schema());
            return builder(item, DBDialect.TRINO, item.connectName(), scope)
                    .editor(ShellTrinoQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexScope(scope)
                    .indexReady(indexReady(() -> ShellTrinoQueryUtil.index(item.connect().getId()), scope))
                    .index(() -> ShellTrinoQueryUtil.useScope(item.client(), scope))
                    .refreshIndex(() -> ShellTrinoQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(item.schema());
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        TrinoRecord r = (TrinoRecord) record;
                        item.client().insertQueryRecord((ShellTrinoExecuteResult) result, r.getRecordData());
                    })
                    .update((record, result) -> {
                        throw new ShellException("Trino does not support updating records");
                    })
                    .delete((record, result) -> {
                        throw new ShellException("Trino does not support deleting records");
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellTrinoViewFactory.exportData(item.client(),
                                TrinoDataAdapter.scopeName(result.dbName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellHiveDatabaseTreeItem item) {
            return builder(item, DBDialect.HIVE, item.connectName(), item.dbName())
                    .editor(ShellHiveQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellHiveQueryUtil.index(item.connect().getId()), null))
                    .index(() -> ShellHiveQueryUtil.activateIndex(item.client()))
                    .refreshIndex(() -> ShellHiveQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        HiveRecord r = (HiveRecord) record;
                        if (result instanceof ShellHiveQueryResult hiveResult) {
                            item.client().insertQueryRecord(hiveResult, r.getRecordData());
                        } else {
                            DBRecordInsertParam<HiveRecordPrimaryKey> param = new DBRecordInsertParam<>(item.dbName(), null);
                            param.setRecord(r.getRecordData());
                            param.setDbName(result.dbName());
                            param.setTableName(result.tableName());
                            item.client().insertRecord(param);
                        }
                    })
                    .update((record, result) -> {
                        throw new ShellException("Hive does not support updating records");
                    })
                    .delete((record, result) -> {
                        throw new ShellException("Hive does not support deleting records");
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellHiveViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellClickhouseDatabaseTreeItem item) {
            return builder(item, DBDialect.CLICKHOUSE, item.connectName(), item.dbName())
                    .editor(ShellClickhouseQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellClickhouseQueryUtil.index(item.connect().getId()), null))
                    .index(() -> ShellClickhouseQueryUtil.activateIndex(item.client()))
                    .refreshIndex(() -> ShellClickhouseQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        ClickhouseRecord r = (ClickhouseRecord) record;
                        ClickhouseRecordPrimaryKey key = (ClickhouseRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<ClickhouseRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<ClickhouseColumn, ClickhouseRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        ClickhouseRecord r = (ClickhouseRecord) record;
                        ClickhouseRecordPrimaryKey key = (ClickhouseRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<ClickhouseRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<ClickhouseColumn, ClickhouseRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setRecord(r.getOriginalRecordData());
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        ClickhouseRecord r = (ClickhouseRecord) record;
                        ClickhouseRecordPrimaryKey key = (ClickhouseRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<ClickhouseRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellClickhouseViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }

        if (source instanceof ShellTdengineDatabaseTreeItem item) {
            return builder(item, DBDialect.TDENGINE, item.connectName(), item.dbName())
                    .editor(ShellTdengineQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellTdengineQueryUtil.index(item.connect().getId()), null))
                    .index(() -> ShellTdengineQueryUtil.activateIndex(item.client()))
                    .refreshIndex(() -> ShellTdengineQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        TdengineRecord r = (TdengineRecord) record;
                        TdengineRecordPrimaryKey key = (TdengineRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<TdengineRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<TdengineColumn, TdengineRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        TdengineRecord r = (TdengineRecord) record;
                        TdengineRecordPrimaryKey key = (TdengineRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<TdengineRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<TdengineColumn, TdengineRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setRecord(r.getOriginalRecordData());
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        TdengineRecord r = (TdengineRecord) record;
                        TdengineRecordPrimaryKey key = (TdengineRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<TdengineRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellTdengineViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellGreatsqlDatabaseTreeItem item) {
            return builder(item, DBDialect.GREATSQL, item.connectName(), item.dbName())
                    .editor(ShellGreatsqlQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellGreatsqlQueryUtil.index(item.connect().getId()), item.dbName()))
                    .index(() -> ShellGreatsqlQueryUtil.useScope(item.client(), item.dbName()))
                    .refreshIndex(() -> ShellGreatsqlQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        GreatsqlRecord r = (GreatsqlRecord) record;
                        GreatsqlRecordPrimaryKey key = (GreatsqlRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<GreatsqlRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<GreatsqlColumn, GreatsqlRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        GreatsqlRecord r = (GreatsqlRecord) record;
                        GreatsqlRecordPrimaryKey key = (GreatsqlRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<GreatsqlRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<GreatsqlColumn, GreatsqlRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        GreatsqlRecord r = (GreatsqlRecord) record;
                        GreatsqlRecordPrimaryKey key = (GreatsqlRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<GreatsqlRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellGreatsqlViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellTidbDatabaseTreeItem item) {
            return builder(item, DBDialect.TIDB, item.connectName(), item.dbName())
                    .editor(ShellTidbQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellTidbQueryUtil.index(item.connect().getId()), item.dbName()))
                    .index(() -> ShellTidbQueryUtil.useScope(item.client(), item.dbName()))
                    .refreshIndex(() -> ShellTidbQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        TidbRecord r = (TidbRecord) record;
                        TidbRecordPrimaryKey key = (TidbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<TidbRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<TidbColumn, TidbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        TidbRecord r = (TidbRecord) record;
                        TidbRecordPrimaryKey key = (TidbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<TidbRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<TidbColumn, TidbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        TidbRecord r = (TidbRecord) record;
                        TidbRecordPrimaryKey key = (TidbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<TidbRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellTidbViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellDoltDatabaseTreeItem item) {
            return builder(item, DBDialect.DOLT, item.connectName(), item.dbName())
                    .editor(ShellDoltQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellDoltQueryUtil.index(item.connect().getId()), item.dbName()))
                    .index(() -> ShellDoltQueryUtil.useScope(item.client(), item.dbName()))
                    .refreshIndex(() -> ShellDoltQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        DoltRecord r = (DoltRecord) record;
                        DoltRecordPrimaryKey key = (DoltRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<DoltRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        DoltRecord r = (DoltRecord) record;
                        DoltRecordPrimaryKey key = (DoltRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<DoltRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        DoltRecord r = (DoltRecord) record;
                        DoltRecordPrimaryKey key = (DoltRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<DoltRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellDoltViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellMariadbDatabaseTreeItem item) {
            return builder(item, DBDialect.MARIADB, item.connectName(), item.dbName())
                    .editor(ShellMariadbQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellMariadbQueryUtil.index(item.connect().getId()), item.dbName()))
                    .index(() -> ShellMariadbQueryUtil.useScope(item.client(), item.dbName()))
                    .refreshIndex(() -> ShellMariadbQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        MariadbRecord r = (MariadbRecord) record;
                        MariadbRecordPrimaryKey key = (MariadbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<MariadbRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        MariadbRecord r = (MariadbRecord) record;
                        MariadbRecordPrimaryKey key = (MariadbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<MariadbRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        MariadbRecord r = (MariadbRecord) record;
                        MariadbRecordPrimaryKey key = (MariadbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<MariadbRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellMariadbViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellOceanbaseDatabaseTreeItem item) {
            return builder(item, DBDialect.OCEANBASE, item.connectName(), item.dbName())
                    .editor(ShellOceanbaseQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellOceanbaseQueryUtil.index(item.connect().getId()), item.dbName()))
                    .index(() -> ShellOceanbaseQueryUtil.useScope(item.client(), item.dbName()))
                    .refreshIndex(() -> ShellOceanbaseQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        OceanbaseRecord r = (OceanbaseRecord) record;
                        OceanbaseRecordPrimaryKey key = (OceanbaseRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<OceanbaseRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<OceanbaseColumn, OceanbaseRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        OceanbaseRecord r = (OceanbaseRecord) record;
                        OceanbaseRecordPrimaryKey key = (OceanbaseRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<OceanbaseRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<OceanbaseColumn, OceanbaseRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        OceanbaseRecord r = (OceanbaseRecord) record;
                        OceanbaseRecordPrimaryKey key = (OceanbaseRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<OceanbaseRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellOceanbaseViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }

        if (source instanceof ShellPolardbxDatabaseTreeItem item) {
            return builder(item, DBDialect.POLARDBX, item.connectName(), item.dbName())
                    .editor(ShellPolardbxQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellPolardbxQueryUtil.index(item.connect().getId()), item.dbName()))
                    .index(() -> ShellPolardbxQueryUtil.useScope(item.client(), item.dbName()))
                    .refreshIndex(() -> ShellPolardbxQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        PolardbxRecord r = (PolardbxRecord) record;
                        PolardbxRecordPrimaryKey key = (PolardbxRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<PolardbxRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        PolardbxRecord r = (PolardbxRecord) record;
                        PolardbxRecordPrimaryKey key = (PolardbxRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<PolardbxRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        PolardbxRecord r = (PolardbxRecord) record;
                        PolardbxRecordPrimaryKey key = (PolardbxRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<PolardbxRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellPolardbxViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }

        if (source instanceof ShellPhoenixSchemaTreeItem item) {
            return phoenixTarget(item, item.parent(), item.dbName(), item.schema());
        }
        if (source instanceof ShellPhoenixRootTreeItem item) {
            return phoenixTarget(item, item, item.dbName(), item.schema());
        }
        if (source instanceof ShellCrateDBSchemaTreeItem item) {
            return crateTarget(item, item.parent(), item.dbName(), item.schema());
        }
        if (source instanceof ShellCrateDBRootTreeItem item) {
            return crateTarget(item, item, item.dbName(), item.schema());
        }
        if (source instanceof ShellDuckdbSchemaTreeItem item) {
            return duckdbTarget(item, item.parent(), item.dbName(), item.schema());
        }
        if (source instanceof ShellDuckdbRootTreeItem item) {
            return duckdbTarget(item, item, item.dbName(), item.schema());
        }
        if (source instanceof ShellDerbySchemaTreeItem item) {
            return derbyTarget(item, item.parent(), item.dbName(), item.schema());
        }
        if (source instanceof ShellDerbyRootTreeItem item) {
            return derbyTarget(item, item, item.dbName(), item.schema());
        }
        if (source instanceof ShellH2SchemaTreeItem item) {
            // 旧实现：return of(item.parent());（把模式节点降级为根节点，保存维度变成 (库,null)，
            // 与查询分组的 (库,模式) 回读维度不一致，原文注释保留待清理）
            // H2 查询分组挂在模式节点下，新增/打开查询事件传入的就是模式节点；
            // 这里直接按模式节点构建目标，保证保存、回读、节点回写都在同一模式维度。
            return h2Target(item, item.parent(), item.dbName(), item.schema());
        }
        if (source instanceof ShellH2RootTreeItem item) {
            // 旧实现：builder(item, DBDialect.H2, item.connectName(), item.dbName()) + query.setSchema(null)，
            // 根节点新建查询时同样写成 (库,null)；已改为统一走库+模式维度，原文关键行注释保留待清理。
            return h2Target(item, item, item.dbName(), item.schema());
        }
        if (source instanceof ShellHsqldbSchemaTreeItem item) {
            return hsqldbTarget(item, item.parent(), item.dbName(), item.schema());
        }
        if (source instanceof ShellHsqldbRootTreeItem item) {
            return hsqldbTarget(item, item, item.dbName(), item.schema());
        }
        if (source instanceof ShellJdbcScopeTreeItem scopeItem && source instanceof ShellDBTreeItem<?, ?> rawItem) {
            @SuppressWarnings("unchecked")
            ShellDBTreeItem<?, ShellJdbcClient> item = (ShellDBTreeItem<?, ShellJdbcClient>) rawItem;
            String scope = rawItem instanceof ShellDBScopeItem scopeNode ? scopeNode.scopeName() : scopeItem.dbName();
            // 补全索引按「库+模式」作用域隔离，与查询页显示范围分开保存
            String indexScope = ShellJdbcQueryUtil.scopeName(scopeItem.dbName(), scopeItem.schema());
            return builder(item, item.client().getDialect(), item.connectName(), scope)
                    .indexScope(indexScope)
                    .editor(ShellJdbcQueryEditor::new)
                    .executor(sql -> scopeItem.client().executeSql(scopeItem.dbName(), scopeItem.schema(), sql))
                    .explainer(sql -> scopeItem.client().explainSql(scopeItem.dbName(), scopeItem.schema(), sql))
                    .singleExecutor(sql -> scopeItem.client().executeSingleSql(scopeItem.dbName(), scopeItem.schema(), sql))
                    .infoId(() -> item.connect().getId())
                    .index(() -> ShellJdbcQueryUtil.activateIndex(scopeItem.client(), indexScope))
                    .indexReady(() -> ShellJdbcQueryUtil.isIndexReady(scopeItem.client(), indexScope))
                    .refreshIndex(() -> ShellJdbcQueryUtil.refreshIndex(scopeItem.client(), indexScope))
                    .save(query -> {
                        query.setDbName(scopeItem.dbName());
                        query.setSchema(scopeItem.schema());
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                ShellDBQueriesTreeItem<ShellJdbcClient> group = jdbcQueryGroup(item, query);
                                if (group != null) {
                                    group.addQuery(query);
                                }
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        JdbcRecord r = (JdbcRecord) record;
                        JdbcRecordPrimaryKey key = (JdbcRecordPrimaryKey) primaryKey(result, r);
                        String dbName = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : scopeItem.dbName();
                        String schema = StringUtil.isNotBlank(result.schema()) ? result.schema() : scopeItem.schema();
                        DBRecordInsertParam<JdbcRecordPrimaryKey> param = new DBRecordInsertParam<>(dbName, schema);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(dbName);
                        param.setSchema(schema);
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(dbName, schema);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(dbName);
                            selectParam.setSchema(schema);
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        JdbcRecord r = (JdbcRecord) record;
                        JdbcRecordPrimaryKey key = (JdbcRecordPrimaryKey) primaryKey(result, r);
                        String dbName = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : scopeItem.dbName();
                        String schema = StringUtil.isNotBlank(result.schema()) ? result.schema() : scopeItem.schema();
                        DBRecordUpdateParam<JdbcRecordPrimaryKey> param = new DBRecordUpdateParam<>(dbName, schema);
                        param.setDbName(dbName);
                        param.setSchema(schema);
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(dbName, schema);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(dbName);
                            selectParam.setSchema(schema);
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setRecord(r.getOriginalRecordData());
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        JdbcRecord r = (JdbcRecord) record;
                        JdbcRecordPrimaryKey key = (JdbcRecordPrimaryKey) primaryKey(result, r);
                        String dbName = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : scopeItem.dbName();
                        String schema = StringUtil.isNotBlank(result.schema()) ? result.schema() : scopeItem.schema();
                        DBRecordDeleteParam<JdbcRecordPrimaryKey> param = new DBRecordDeleteParam<>(dbName, schema);
                        param.setDbName(dbName);
                        param.setSchema(schema);
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.client().deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        String dbName = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : scopeItem.dbName();
                        String schema = StringUtil.isNotBlank(result.schema()) ? result.schema() : scopeItem.schema();
                        ShellJdbcViewFactory.exportData(item.client(),
                                ShellJdbcHelper.scopeName(dbName, schema), 1, exportTable);
                    });
        }
        if (source instanceof ShellSqliteRootTreeItem item) {
            return builder(item, DBDialect.SQLITE, item.connectName(), item.dbName())
                    .editor(ShellSqliteQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellSqliteQueryUtil.index(item.connect().getId()), null))
                    .index(() -> ShellSqliteQueryUtil.activateIndex(item.client()))
                    .refreshIndex(() -> ShellSqliteQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.upsertQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        SQLiteRecord r = (SQLiteRecord) record;
                        SQLiteRecordPrimaryKey key = (SQLiteRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<SQLiteRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        SQLiteRecord r = (SQLiteRecord) record;
                        SQLiteRecordPrimaryKey key = (SQLiteRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<SQLiteRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setRecord(r.getOriginalRecordData());
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        SQLiteRecord r = (SQLiteRecord) record;
                        SQLiteRecordPrimaryKey key = (SQLiteRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<SQLiteRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.client().deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellSqliteViewFactory.exportData(item.client(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellAccessRootTreeItem item) {
            return builder(item, DBDialect.ACCESS, item.connectName(), item.dbName())
                    .editor(ShellAccessQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellAccessQueryUtil.index(item.connect().getId()), null))
                    .index(() -> ShellAccessQueryUtil.activateIndex(item.client()))
                    .refreshIndex(() -> ShellAccessQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.upsertQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        AccessRecord r = (AccessRecord) record;
                        AccessRecordPrimaryKey key = (AccessRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<AccessRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<DBColumn, AccessRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        AccessRecord r = (AccessRecord) record;
                        AccessRecordPrimaryKey key = (AccessRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<AccessRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<DBColumn, AccessRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setRecord(r.getOriginalRecordData());
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        AccessRecord r = (AccessRecord) record;
                        AccessRecordPrimaryKey key = (AccessRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<AccessRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.client().deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellAccessViewFactory.exportData(item.client(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellInfluxdbDatabaseTreeItem item) {
            return builder(item, DBDialect.INFLUXDB, item.connectName(), item.dbName())
                    .editor(ShellInfluxdbQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellInfluxdbQueryUtil.index(item.connect().getId()), item.dbName()))
                    .index(() -> ShellInfluxdbQueryUtil.activateIndex(item.client(), item.dbName()))
                    .refreshIndex(() -> ShellInfluxdbQueryUtil.refreshIndex(item.client(), item.dbName()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.getQueryTypeChild().addQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        InfluxdbRecord r = (InfluxdbRecord) record;
                        InfluxdbRecordPrimaryKey key = (InfluxdbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<InfluxdbRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<DBColumn, InfluxdbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        InfluxdbRecord r = (InfluxdbRecord) record;
                        InfluxdbRecordPrimaryKey key = (InfluxdbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<InfluxdbRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setRecord(r.getOriginalRecordData());
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<DBColumn, InfluxdbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        InfluxdbRecord r = (InfluxdbRecord) record;
                        InfluxdbRecordPrimaryKey key = (InfluxdbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<InfluxdbRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.client().deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellInfluxdbViewFactory.exportData(item.client(), result.dbName(), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellQuestdbRootTreeItem item) {
            return builder(item, DBDialect.QUESTDB, item.connectName(), item.dbName())
                    .editor(ShellQuestdbQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.connect().getId())
                    .indexReady(indexReady(() -> ShellQuestdbQueryUtil.index(item.connect().getId()), null))
                    .index(() -> ShellQuestdbQueryUtil.activateIndex(item.client()))
                    .refreshIndex(() -> ShellQuestdbQueryUtil.refreshIndex(item.client()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(null);
                        query.setIid(item.connect().getId());
                        boolean result;
                        if (query.isNew()) {
                            result = ShellQueryStore.INSTANCE.insert(query);
                            if (result) {
                                item.upsertQuery(query);
                            }
                        } else {
                            result = ShellQueryStore.INSTANCE.update(query);
                        }
                        return result;
                    })
                    .insert((record, result) -> {
                        QuestdbRecord r = (QuestdbRecord) record;
                        QuestdbRecordPrimaryKey key = (QuestdbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordInsertParam<QuestdbRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(questdbTableName(result));
                        item.client().insertRecord(param);
                        if (key != null) {
                            DBRecordSelectParam<DBColumn, QuestdbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(questdbTableName(result));
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        QuestdbRecord r = (QuestdbRecord) record;
                        QuestdbRecordPrimaryKey key = (QuestdbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordUpdateParam<QuestdbRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(questdbTableName(result));
                        if (key != null) {
                            DBRecordData recordData = r.getChangedRecordData();
                            if (!r.isColumnChanged(key.getColumnName())) {
                                recordData.remove(key.getColumnName());
                            }
                            if (recordData.isEmpty()) {
                                return;
                            }
                            param.setUpdateRecord(recordData);
                            param.setPrimaryKey(key);
                            item.client().updateRecord(param);
                            DBRecordSelectParam<DBColumn, QuestdbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(questdbTableName(result));
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        } else {
                            param.setRecord(r.getOriginalRecordData());
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        QuestdbRecord r = (QuestdbRecord) record;
                        QuestdbRecordPrimaryKey key = (QuestdbRecordPrimaryKey) primaryKey(result, r);
                        DBRecordDeleteParam<QuestdbRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(questdbTableName(result));
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.client().deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(records(result));
                        ShellQuestdbViewFactory.exportData(item.client(), null, 1, exportTable);
                    });
        }

        return null;
    }

    /**
     * 构造 Phoenix 查询页目标。
     *
     * @param source 来源
     * @param root 根节点
     * @param dbName 数据库名称
     * @param schema 模式
     * @return 目标对象
     */
    private static ShellQueryTarget phoenixTarget(ShellDBTreeItem<?, ShellPhoenixClient> source,
                                                 ShellPhoenixRootTreeItem root,
                                                 String dbName,
                                                 String schema) {
        TargetBuilder target = builder(source, DBDialect.PHOENIX, root.connectName(), schema)
                .indexScope(null)
                .editor(ShellPhoenixQueryEditor::new)
                .executor(sql -> root.executeSql(schema, sql))
                .explainer(sql -> root.explainSql(schema, sql))
                .singleExecutor(sql -> root.executeSingleSql(schema, sql))
                .infoId(() -> root.connect().getId())
                .indexReady(indexReady(() -> ShellPhoenixQueryUtil.index(root.connect().getId()), null))
                .index(() -> ShellPhoenixQueryUtil.activateIndex(root.client()))
                .refreshIndex(() -> ShellPhoenixQueryUtil.refreshIndex(root.client()))
                .save(query -> {
                    query.setDbName(dbName);
                    query.setSchema(schema);
                    query.setIid(root.connect().getId());
                    boolean result;
                    if (query.isNew()) {
                        result = ShellQueryStore.INSTANCE.insert(query);
                        if (result) {
                            if (source instanceof ShellPhoenixSchemaTreeItem item) {
                                item.upsertQuery(query);
                            } else {
                                root.upsertQuery(query);
                            }
                        }
                    } else {
                        result = ShellQueryStore.INSTANCE.update(query);
                    }
                    return result;
                })
                .insert((record, result) -> {
                    PhoenixRecord r = (PhoenixRecord) record;
                    PhoenixRecordPrimaryKey key = (PhoenixRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordInsertParam<PhoenixRecordPrimaryKey> param = new DBRecordInsertParam<>(targetDb, targetSchema);
                    param.setRecord(r.getRecordData());
                    param.setPrimaryKey(key);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    root.client().insertRecord(param);
                    if (key != null) {
                        DBRecordSelectParam<PhoenixColumn, PhoenixRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(targetDb, targetSchema);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(targetDb);
                        selectParam.setSchema(targetSchema);
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    }
                })
                .update((record, result) -> {
                    PhoenixRecord r = (PhoenixRecord) record;
                    PhoenixRecordPrimaryKey key = (PhoenixRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordUpdateParam<PhoenixRecordPrimaryKey> param = new DBRecordUpdateParam<>(targetDb, targetSchema);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    if (key != null) {
                        DBRecordData recordData = r.getChangedRecordData();
                        if (!r.isColumnChanged(key.getColumnName())) {
                            recordData.remove(key.getColumnName());
                        }
                        if (recordData.isEmpty()) {
                            return;
                        }
                        param.setUpdateRecord(recordData);
                        param.setPrimaryKey(key);
                        root.client().updateRecord(param);
                        DBRecordSelectParam<PhoenixColumn, PhoenixRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(targetDb, targetSchema);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(targetDb);
                        selectParam.setSchema(targetSchema);
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    } else {
                        param.setRecord(r.getOriginalRecordData());
                        param.setUpdateRecord(r.getChangedRecordData());
                        root.client().updateRecord(param);
                    }
                })
                .delete((record, result) -> {
                    PhoenixRecord r = (PhoenixRecord) record;
                    PhoenixRecordPrimaryKey key = (PhoenixRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordDeleteParam<PhoenixRecordPrimaryKey> param = new DBRecordDeleteParam<>(targetDb, targetSchema);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    param.setPrimaryKey(key);
                    param.setRecord(r.getOriginalRecordData());
                    return root.client().deleteRecord(param) == 1;
                })
                .export((result, name) -> {
                    ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                    exportTable.setSelected(true);
                    exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                    exportTable.columns(result.columnList());
                    exportTable.setRecords(records(result));
                    ShellPhoenixViewFactory.exportData(root.client(), schema, null, 1, exportTable);
                });
        return target;
    }

    /**
     * 构造 CrateDB 查询页目标。
     *
     * @param source 来源
     * @param root 根节点
     * @param dbName 数据库名称
     * @param schema 模式
     * @return 目标对象
     */
    private static ShellQueryTarget crateTarget(ShellDBTreeItem<?, ShellCrateDBClient> source,
                                                ShellCrateDBRootTreeItem root,
                                                String dbName,
                                                String schema) {
        TargetBuilder target = builder(source, DBDialect.CRATEDB, root.connectName(), schema)
                .indexScope(null)
                .editor(ShellCrateDBQueryEditor::new)
                .executor(sql -> root.executeSql(schema, sql))
                .explainer(sql -> root.explainSql(schema, sql))
                .singleExecutor(sql -> root.executeSingleSql(schema, sql))
                .infoId(() -> root.connect().getId())
                .indexReady(indexReady(() -> ShellCrateDBQueryUtil.index(root.connect().getId()), null))
                .index(() -> ShellCrateDBQueryUtil.activateIndex(root.client()))
                .refreshIndex(() -> ShellCrateDBQueryUtil.refreshIndex(root.client()))
                .save(query -> {
                    query.setDbName(dbName);
                    query.setSchema(schema);
                    query.setIid(root.connect().getId());
                    boolean result;
                    if (query.isNew()) {
                        result = ShellQueryStore.INSTANCE.insert(query);
                        if (result) {
                            if (source instanceof ShellCrateDBSchemaTreeItem item) {
                                item.upsertQuery(query);
                            } else {
                                root.upsertQuery(query);
                            }
                        }
                    } else {
                        result = ShellQueryStore.INSTANCE.update(query);
                    }
                    return result;
                })
                .insert((record, result) -> {
                    CrateDBRecord r = (CrateDBRecord) record;
                    CrateDBRecordPrimaryKey key = (CrateDBRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordInsertParam<CrateDBRecordPrimaryKey> param = new DBRecordInsertParam<>(targetDb, targetSchema);
                    param.setRecord(r.getRecordData());
                    param.setPrimaryKey(key);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    root.client().insertRecord(param);
                    if (key != null) {
                        DBRecordSelectParam<CrateDBColumn, CrateDBRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(targetDb, targetSchema);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(targetDb);
                        selectParam.setSchema(targetSchema);
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    }
                })
                .update((record, result) -> {
                    CrateDBRecord r = (CrateDBRecord) record;
                    CrateDBRecordPrimaryKey key = (CrateDBRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordUpdateParam<CrateDBRecordPrimaryKey> param = new DBRecordUpdateParam<>(targetDb, targetSchema);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    if (key != null) {
                        DBRecordData recordData = r.getChangedRecordData();
                        if (!r.isColumnChanged(key.getColumnName())) {
                            recordData.remove(key.getColumnName());
                        }
                        if (recordData.isEmpty()) {
                            return;
                        }
                        param.setUpdateRecord(recordData);
                        param.setPrimaryKey(key);
                        root.client().updateRecord(param);
                        DBRecordSelectParam<CrateDBColumn, CrateDBRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(targetDb, targetSchema);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(targetDb);
                        selectParam.setSchema(targetSchema);
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    } else {
                        param.setRecord(r.getOriginalRecordData());
                        param.setUpdateRecord(r.getChangedRecordData());
                        root.client().updateRecord(param);
                    }
                })
                .delete((record, result) -> {
                    CrateDBRecord r = (CrateDBRecord) record;
                    CrateDBRecordPrimaryKey key = (CrateDBRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordDeleteParam<CrateDBRecordPrimaryKey> param = new DBRecordDeleteParam<>(targetDb, targetSchema);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    param.setPrimaryKey(key);
                    param.setRecord(r.getOriginalRecordData());
                    return root.client().deleteRecord(param) == 1;
                })
                .export((result, name) -> {
                    ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                    exportTable.setSelected(true);
                    exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                    exportTable.columns(result.columnList());
                    exportTable.setRecords(records(result));
                    ShellCrateDBViewFactory.exportData(root.client(), schema, null, 1, exportTable);
                });
        return target;
    }

    private static ShellQueryTarget duckdbTarget(ShellDBTreeItem<?, ShellDuckdbClient> source,
                                                 ShellDuckdbRootTreeItem root,
                                                 String dbName,
                                                 String schema) {
        TargetBuilder target = builder(source, DBDialect.DUCKDB, root.connectName(), schema)
                .indexScope(null)
                .editor(ShellDuckdbQueryEditor::new)
                .executor(sql -> root.executeSql(schema, sql))
                .explainer(sql -> root.explainSql(schema, sql))
                .singleExecutor(sql -> root.executeSingleSql(schema, sql))
                .infoId(() -> root.connect().getId())
                .indexReady(indexReady(() -> ShellDuckdbQueryUtil.index(root.connect().getId()), null))
                .index(() -> ShellDuckdbQueryUtil.activateIndex(root.client()))
                .refreshIndex(() -> ShellDuckdbQueryUtil.refreshIndex(root.client()))
                .save(query -> {
                    query.setDbName(dbName);
                    query.setSchema(schema);
                    query.setIid(root.connect().getId());
                    boolean result;
                    if (query.isNew()) {
                        result = ShellQueryStore.INSTANCE.insert(query);
                        if (result) {
                            if (source instanceof ShellDuckdbSchemaTreeItem item) {
                                item.upsertQuery(query);
                            } else {
                                root.upsertQuery(query);
                            }
                        }
                    } else {
                        result = ShellQueryStore.INSTANCE.update(query);
                    }
                    return result;
                })
                .insert((record, result) -> {
                    DuckdbRecord r = (DuckdbRecord) record;
                    DuckdbRecordPrimaryKey key = (DuckdbRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordInsertParam<DuckdbRecordPrimaryKey> param = new DBRecordInsertParam<>(targetDb, targetSchema);
                    param.setRecord(r.getRecordData());
                    param.setPrimaryKey(key);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    root.client().insertRecord(param);
                    if (key != null) {
                        DBRecordSelectParam<DuckdbColumn, DuckdbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(targetDb, targetSchema);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(targetDb);
                        selectParam.setSchema(targetSchema);
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    }
                })
                .update((record, result) -> {
                    DuckdbRecord r = (DuckdbRecord) record;
                    DuckdbRecordPrimaryKey key = (DuckdbRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordUpdateParam<DuckdbRecordPrimaryKey> param = new DBRecordUpdateParam<>(targetDb, targetSchema);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    if (key != null) {
                        DBRecordData recordData = r.getChangedRecordData();
                        if (!r.isColumnChanged(key.getColumnName())) {
                            recordData.remove(key.getColumnName());
                        }
                        if (recordData.isEmpty()) {
                            return;
                        }
                        param.setUpdateRecord(recordData);
                        param.setPrimaryKey(key);
                        root.client().updateRecord(param);
                        DBRecordSelectParam<DuckdbColumn, DuckdbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(targetDb, targetSchema);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(targetDb);
                        selectParam.setSchema(targetSchema);
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    } else {
                        param.setRecord(r.getOriginalRecordData());
                        param.setUpdateRecord(r.getChangedRecordData());
                        root.client().updateRecord(param);
                    }
                })
                .delete((record, result) -> {
                    DuckdbRecord r = (DuckdbRecord) record;
                    DuckdbRecordPrimaryKey key = (DuckdbRecordPrimaryKey) primaryKey(result, r);
                    String targetDb = StringUtil.isNotBlank(result.dbName()) ? result.dbName() : dbName;
                    String targetSchema = StringUtil.isNotBlank(result.schema()) ? result.schema() : schema;
                    DBRecordDeleteParam<DuckdbRecordPrimaryKey> param = new DBRecordDeleteParam<>(targetDb, targetSchema);
                    param.setDbName(targetDb);
                    param.setSchema(targetSchema);
                    param.setTableName(result.tableName());
                    param.setPrimaryKey(key);
                    param.setRecord(r.getOriginalRecordData());
                    return root.client().deleteRecord(param) == 1;
                })
                .export((result, name) -> {
                    ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                    exportTable.setSelected(true);
                    exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                    exportTable.columns(result.columnList());
                    exportTable.setRecords(records(result));
                    ShellDuckdbViewFactory.exportData(root.client(), schema, null, 1, exportTable);
                });
        return target;
    }

    /**
     * 构造 H2 查询页目标。
     * <p>
     * H2 是单库多模式方言：查询分组挂在模式节点下，保存、回读与节点回写必须统一按
     * {@code (dbName, schema)} 两个维度。根节点新建查询回退连接默认模式，模式节点
     * 新增/打开查询则使用节点自身模式。补全索引仍按连接单作用域缓存，因此
     * {@code indexScope} 固定为 null，与 {@link ShellH2QueryUtil} 保持一致。
     *
     * @param source 事件来源节点（模式节点或根节点）
     * @param root   连接根节点
     * @param dbName 库名称
     * @param schema 模式名称
     * @return 查询目标
     */
    private static ShellQueryTarget h2Target(ShellDBTreeItem<?, ShellH2Client> source,
                                             ShellH2RootTreeItem root,
                                             String dbName,
                                             String schema) {
        TargetBuilder target = builder(source, DBDialect.H2, root.connectName(), schema)
                .indexScope(null)
                .editor(ShellH2QueryEditor::new)
                .executor(sql -> root.executeSql(schema, sql))
                .explainer(sql -> root.explainSql(schema, sql))
                .singleExecutor(sql -> root.executeSingleSql(schema, sql))
                .infoId(() -> root.connect().getId())
                .indexReady(indexReady(() -> ShellH2QueryUtil.index(root.connect().getId()), null))
                .index(() -> ShellH2QueryUtil.activateIndex(root.client()))
                .refreshIndex(() -> ShellH2QueryUtil.refreshIndex(root.client()))
                .save(query -> {
                    query.setDbName(dbName);
                    query.setSchema(schema);
                    query.setIid(root.connect().getId());
                    boolean result;
                    if (query.isNew()) {
                        result = ShellQueryStore.INSTANCE.insert(query);
                        if (result) {
                            if (source instanceof ShellH2SchemaTreeItem item) {
                                item.upsertQuery(query);
                            } else {
                                root.upsertQuery(query);
                            }
                        }
                    } else {
                        result = ShellQueryStore.INSTANCE.update(query);
                    }
                    return result;
                })
                .insert((record, result) -> {
                    H2Record r = (H2Record) record;
                    H2RecordPrimaryKey key = (H2RecordPrimaryKey) primaryKey(result, r);
                    DBRecordInsertParam<H2RecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                    param.setRecord(r.getRecordData());
                    param.setPrimaryKey(key);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    root.client().insertRecord(param);
                    if (key != null) {
                        DBRecordSelectParam<H2Column, H2RecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(result.dbName());
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    }
                })
                .update((record, result) -> {
                    H2Record r = (H2Record) record;
                    H2RecordPrimaryKey key = (H2RecordPrimaryKey) primaryKey(result, r);
                    DBRecordUpdateParam<H2RecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    if (key != null) {
                        DBRecordData recordData = r.getChangedRecordData();
                        if (!r.isColumnChanged(key.getColumnName())) {
                            recordData.remove(key.getColumnName());
                        }
                        if (recordData.isEmpty()) {
                            return;
                        }
                        param.setUpdateRecord(recordData);
                        param.setPrimaryKey(key);
                        root.client().updateRecord(param);
                        DBRecordSelectParam<H2Column, H2RecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(result.dbName());
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    } else {
                        param.setRecord(r.getOriginalRecordData());
                        param.setUpdateRecord(r.getChangedRecordData());
                        root.client().updateRecord(param);
                    }
                })
                .delete((record, result) -> {
                    H2Record r = (H2Record) record;
                    H2RecordPrimaryKey key = (H2RecordPrimaryKey) primaryKey(result, r);
                    DBRecordDeleteParam<H2RecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    param.setPrimaryKey(key);
                    param.setRecord(r.getOriginalRecordData());
                    return root.client().deleteRecord(param) == 1;
                })
                .export((result, name) -> {
                    ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                    exportTable.setSelected(true);
                    exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                    exportTable.columns(result.columnList());
                    exportTable.setRecords(records(result));
                    ShellH2ViewFactory.exportData(root.client(), schema, null, 1, exportTable);
                });
        return target;
    }

    private static ShellQueryTarget derbyTarget(ShellDBTreeItem<?, ShellDerbyClient> source,
                                             ShellDerbyRootTreeItem root,
                                             String dbName,
                                             String schema) {
        TargetBuilder target = builder(source, DBDialect.DERBY, root.connectName(), schema)
                .indexScope(null)
                .editor(ShellDerbyQueryEditor::new)
                .executor(sql -> root.executeSql(schema, sql))
                .explainer(sql -> root.explainSql(schema, sql))
                .singleExecutor(sql -> root.executeSingleSql(schema, sql))
                .infoId(() -> root.connect().getId())
                .indexReady(indexReady(() -> ShellDerbyQueryUtil.index(root.connect().getId()), null))
                .index(() -> ShellDerbyQueryUtil.activateIndex(root.client()))
                .refreshIndex(() -> ShellDerbyQueryUtil.refreshIndex(root.client()))
                .save(query -> {
                    query.setDbName(dbName);
                    query.setSchema(schema);
                    query.setIid(root.connect().getId());
                    boolean result;
                    if (query.isNew()) {
                        result = ShellQueryStore.INSTANCE.insert(query);
                        if (result) {
                            if (source instanceof ShellDerbySchemaTreeItem item) {
                                item.upsertQuery(query);
                            } else {
                                root.upsertQuery(query);
                            }
                        }
                    } else {
                        result = ShellQueryStore.INSTANCE.update(query);
                    }
                    return result;
                })
                .insert((record, result) -> {
                    DerbyRecord r = (DerbyRecord) record;
                    DerbyRecordPrimaryKey key = (DerbyRecordPrimaryKey) primaryKey(result, r);
                    DBRecordInsertParam<DerbyRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                    param.setRecord(r.getRecordData());
                    param.setPrimaryKey(key);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    root.client().insertRecord(param);
                    if (key != null) {
                        DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(result.dbName());
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    }
                })
                .update((record, result) -> {
                    DerbyRecord r = (DerbyRecord) record;
                    DerbyRecordPrimaryKey key = (DerbyRecordPrimaryKey) primaryKey(result, r);
                    DBRecordUpdateParam<DerbyRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    if (key != null) {
                        DBRecordData recordData = r.getChangedRecordData();
                        if (!r.isColumnChanged(key.getColumnName())) {
                            recordData.remove(key.getColumnName());
                        }
                        if (recordData.isEmpty()) {
                            return;
                        }
                        param.setUpdateRecord(recordData);
                        param.setPrimaryKey(key);
                        root.client().updateRecord(param);
                        DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(result.dbName());
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    } else {
                        param.setRecord(r.getOriginalRecordData());
                        param.setUpdateRecord(r.getChangedRecordData());
                        root.client().updateRecord(param);
                    }
                })
                .delete((record, result) -> {
                    DerbyRecord r = (DerbyRecord) record;
                    DerbyRecordPrimaryKey key = (DerbyRecordPrimaryKey) primaryKey(result, r);
                    DBRecordDeleteParam<DerbyRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    param.setPrimaryKey(key);
                    param.setRecord(r.getOriginalRecordData());
                    return root.client().deleteRecord(param) == 1;
                })
                .export((result, name) -> {
                    ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                    exportTable.setSelected(true);
                    exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                    exportTable.columns(result.columnList());
                    exportTable.setRecords(records(result));
                    ShellDerbyViewFactory.exportData(root.client(), schema, null, 1, exportTable);
                });
        return target;
    }

    /**
     * 构造 Hsqldb 查询页目标。
     * <p>
     * Hsqldb 是单库多模式方言：查询分组挂在模式节点下，保存、回读与节点回写必须统一按
     * {@code (dbName, schema)} 两个维度。根节点新建查询回退连接默认模式，模式节点
     * 新增/打开查询则使用节点自身模式。补全索引仍按连接单作用域缓存，因此
     * {@code indexScope} 固定为 null，与 {@link ShellHsqldbQueryUtil} 保持一致。
     *
     * @param source 事件来源节点（模式节点或根节点）
     * @param root   连接根节点
     * @param dbName 库名称
     * @param schema 模式名称
     * @return 查询目标
     */
    private static ShellQueryTarget hsqldbTarget(ShellDBTreeItem<?, ShellHsqldbClient> source,
                                             ShellHsqldbRootTreeItem root,
                                             String dbName,
                                             String schema) {
        TargetBuilder target = builder(source, DBDialect.HSQLDB, root.connectName(), schema)
                .indexScope(null)
                .editor(ShellHsqldbQueryEditor::new)
                .executor(sql -> root.executeSql(schema, sql))
                .explainer(sql -> root.explainSql(schema, sql))
                .singleExecutor(sql -> root.executeSingleSql(schema, sql))
                .infoId(() -> root.connect().getId())
                .indexReady(indexReady(() -> ShellHsqldbQueryUtil.index(root.connect().getId()), null))
                .index(() -> ShellHsqldbQueryUtil.activateIndex(root.client()))
                .refreshIndex(() -> ShellHsqldbQueryUtil.refreshIndex(root.client()))
                .save(query -> {
                    query.setDbName(dbName);
                    query.setSchema(schema);
                    query.setIid(root.connect().getId());
                    boolean result;
                    if (query.isNew()) {
                        result = ShellQueryStore.INSTANCE.insert(query);
                        if (result) {
                            if (source instanceof ShellHsqldbSchemaTreeItem item) {
                                item.upsertQuery(query);
                            } else {
                                root.upsertQuery(query);
                            }
                        }
                    } else {
                        result = ShellQueryStore.INSTANCE.update(query);
                    }
                    return result;
                })
                .insert((record, result) -> {
                    HsqldbRecord r = (HsqldbRecord) record;
                    HsqldbRecordPrimaryKey key = (HsqldbRecordPrimaryKey) primaryKey(result, r);
                    DBRecordInsertParam<HsqldbRecordPrimaryKey> param = new DBRecordInsertParam<>(result.dbName(), null);
                    param.setRecord(r.getRecordData());
                    param.setPrimaryKey(key);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    root.client().insertRecord(param);
                    if (key != null) {
                        DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(result.dbName());
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    }
                })
                .update((record, result) -> {
                    HsqldbRecord r = (HsqldbRecord) record;
                    HsqldbRecordPrimaryKey key = (HsqldbRecordPrimaryKey) primaryKey(result, r);
                    DBRecordUpdateParam<HsqldbRecordPrimaryKey> param = new DBRecordUpdateParam<>(result.dbName(), null);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    if (key != null) {
                        DBRecordData recordData = r.getChangedRecordData();
                        if (!r.isColumnChanged(key.getColumnName())) {
                            recordData.remove(key.getColumnName());
                        }
                        if (recordData.isEmpty()) {
                            return;
                        }
                        param.setUpdateRecord(recordData);
                        param.setPrimaryKey(key);
                        root.client().updateRecord(param);
                        DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(result.dbName(), null);
                        selectParam.setPrimaryKey(key);
                        selectParam.setDbName(result.dbName());
                        selectParam.setTableName(result.tableName());
                        selectParam.setColumns(result.columnList());
                        ShellRecordUtil.copyValues(r, root.client().selectRecord(selectParam));
                    } else {
                        param.setRecord(r.getOriginalRecordData());
                        param.setUpdateRecord(r.getChangedRecordData());
                        root.client().updateRecord(param);
                    }
                })
                .delete((record, result) -> {
                    HsqldbRecord r = (HsqldbRecord) record;
                    HsqldbRecordPrimaryKey key = (HsqldbRecordPrimaryKey) primaryKey(result, r);
                    DBRecordDeleteParam<HsqldbRecordPrimaryKey> param = new DBRecordDeleteParam<>(result.dbName(), null);
                    param.setDbName(result.dbName());
                    param.setTableName(result.tableName());
                    param.setPrimaryKey(key);
                    param.setRecord(r.getOriginalRecordData());
                    return root.client().deleteRecord(param) == 1;
                })
                .export((result, name) -> {
                    ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
                    exportTable.setSelected(true);
                    exportTable.setName(StringUtil.isBlank(name) ? "query_result" : name);
                    exportTable.columns(result.columnList());
                    exportTable.setRecords(records(result));
                    ShellHsqldbViewFactory.exportData(root.client(), schema, null, 1, exportTable);
                });
        return target;
    }

    /**
     * 构造补全索引就绪判断，库/模式列表与当前作用域都加载完成后才提示
     *
     * @param indexSupplier 连接索引
     * @param scope         补全作用域
     * @return 就绪判断
     */
    private static Supplier<Boolean> indexReady(
            Supplier<ShellQueryIndex<?, ?, ?, ?, ?, ?, ?>> indexSupplier, String scope) {
        return () -> {
            ShellQueryIndex<?, ?, ?, ?, ?, ?, ?> index = indexSupplier.get();
            return index.isDatabasesLoaded() && index.scopeOf(scope).isLoaded();
        };
    }

    /**
     * 获取构建器
     *
     * @param source 来源
     * @param dialect 参数
     * @param connectName connect名称
     * @param scope 作用域
     * @return 处理结果
     */
    private static TargetBuilder builder(Object source, DBDialect dialect, String connectName, String scope) {
        return new TargetBuilder(source, dialect, connectName, scope);
    }

    /**
     * 获取 QuestDB 查询结果的可写入表名（简单单表查询视图映射回基础表）。
     *
     * @param result 执行结果
     * @return 表名
     */
    private static String questdbTableName(DBQueryResult result) {
        if (result instanceof ShellQuestdbQueryResult queryResult
                && StringUtil.isNotBlank(queryResult.getUpdatableTable())) {
            return queryResult.getUpdatableTable();
        }
        return result.tableName();
    }

    /**
     * 获取主键（不含序列回退）。
     *
     * @param result 执行结果
     * @param record 记录
     * @return 主键对象
     */
    private static Object primaryKey(DBQueryResult result, DBRecord record) {
        DBColumn column = result.getPrimaryKey();
        return column == null ? null : ShellRecordTargets.createKey(column, record);
    }

    /**
     * 获取主键（含序列回退，达梦家族方言）。
     *
     * @param result 执行结果
     * @param record 达梦记录
     * @return 主键对象
     */
    private static Object familyKey(DBQueryResult result, FirebirdRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    private static Object familyKey(DBQueryResult result, IrisRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    private static Object familyKey(DBQueryResult result, DamengRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    /**
     * 获取主键（含序列回退，DB2）。
     *
     * @param result 执行结果
     * @param record DB2记录
     * @return 主键对象
     */
    private static Object familyKey(DBQueryResult result, Db2Record record) {
        return sequenceKey(result, record, record.getColumns());
    }

    /**
     * 获取主键（含序列回退，Oracle）。
     *
     * @param result 执行结果
     * @param record Oracle记录
     * @return 主键对象
     */
    private static Object familyKey(DBQueryResult result, OracleRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    /**
     * 获取主键（含序列回退，PostgreSQL）。
     *
     * @param result 执行结果
     * @param record PostgreSQL记录
     * @return 主键对象
     */
    private static Object familyKey(DBQueryResult result, PostgresqlRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    /**
     * 获取主键（含序列回退，OpenGauss）。
     *
     * @param result 执行结果
     * @param record OpenGauss记录
     * @return 主键对象
     */
    private static Object familyKey(DBQueryResult result, OpenGaussRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    /**
     * 获取主键（含序列回退，Kingbase）。
     *
     * @param result 执行结果
     * @param record Kingbase记录
     * @return 主键对象
     */
    private static Object familyKey(DBQueryResult result, KingbaseRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    /**
     * 获取主键（含序列回退，CockroachDB）。
     *
     * @param result 执行结果
     * @param record CockroachDB记录
     * @return 主键对象
     */
    private static Object familyKey(DBQueryResult result, CockroachDBRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    /**
     * 获取主键（含序列回退，SqlServer）。
     *
     * @param result 执行结果
     * @param record SqlServer记录
     * @return 主键对象
     */
    private static Object familyKey(DBQueryResult result, SqlServerRecord record) {
        return sequenceKey(result, record, record.getColumns());
    }

    /**
     * 按主键或序列默认值推导主键并创建主键对象。
     *
     * @param result  执行结果
     * @param record  记录
     * @param columns 字段列表
     * @return 主键对象
     */
    private static Object sequenceKey(DBQueryResult result, DBRecord record, List<? extends DBColumn> columns) {
        DBColumn keyColumn = result.getPrimaryKey();
        // 序列
        if (keyColumn == null && columns != null) {
            for (DBColumn column : columns) {
                if (column.isDefaultValueSequence()) {
                    keyColumn = column;
                    break;
                }
            }
        }
        return keyColumn == null ? null : ShellRecordTargets.createKey(keyColumn, record);
    }

    /**
     * 获取方言记录列表。
     *
     * @param result 执行结果
     * @param <T>    记录类型
     * @return 记录列表
     */
    @SuppressWarnings("unchecked")
    private static <T> List<T> records(DBQueryResult result) {
        return (List<T>) result.getRecords();
    }

    /**
     * 目标构建器。
     */
    private static final class TargetBuilder implements ShellQueryTarget {

        private final Object source;

        private final DBDialect dialect;

        private final String connectName;

        private final String scope;

        /**
         * 补全索引作用域，分层方言为「库+模式」，默认与查询页作用域相同
         */
        private String indexScope;

        private Supplier<ShellQueryEditor> editorSupplier;

        private Function<String, DBQueryResults<?>> executor;

        private Function<String, DBQueryResults<?>> explainer;

        private Function<String, DBQueryResult> singleExecutor;

        private Supplier<Object> infoIdSupplier;

        private Function<ShellQuery, Boolean> saveOp;

        private Runnable indexOp;

        private Supplier<Boolean> indexReadyOp;

        private Runnable refreshIndexOp;

        private Function<List<? extends DBColumn>, DBRecord> recordOp;

        private BiConsumer<DBRecord, DBQueryResult> insertOp;

        private BiConsumer<DBRecord, DBQueryResult> updateOp;

        private BiPredicate<DBRecord, DBQueryResult> deleteOp;

        private BiConsumer<DBQueryResult, String> exportOp;

        private final boolean exportable;

        /**
         * 绑定的查询对象（H2等方言使用）
         */
        private ShellQuery query;

        /**
         * 构造TargetBuilder实例
         *
         * @param source 来源
         * @param dialect 参数
         * @param connectName connect名称
         * @param scope 作用域
         */
        private TargetBuilder(Object source, DBDialect dialect, String connectName, String scope) {
            this.source = source;
            this.dialect = dialect;
            this.connectName = connectName;
            this.scope = scope;
            this.indexScope = scope;
            // 旧实现：通用 JDBC 兼容模式没有导出适配器，按方言硬编码隐藏结果页导出按钮
            // this.exportable = dialect != DBDialect.JDBC;
            this.exportable = true;
        }

        /**
         * 获取editor
         *
         * @param supplier 参数
         * @return 处理结果
         */
        private TargetBuilder editor(Supplier<ShellQueryEditor> supplier) {
            this.editorSupplier = supplier;
            return this;
        }

        /**
         * 获取执行器
         *
         * @param executor 执行器
         * @return 处理结果
         */
        private TargetBuilder executor(Function<String, DBQueryResults<?>> executor) {
            this.executor = executor;
            return this;
        }

        /**
         * 获取explainer
         *
         * @param explainer 参数
         * @return 处理结果
         */
        private TargetBuilder explainer(Function<String, DBQueryResults<?>> explainer) {
            this.explainer = explainer;
            return this;
        }

        /**
         * 获取single执行器
         *
         * @param singleExecutor single执行器
         * @return 处理结果
         */
        private TargetBuilder singleExecutor(Function<String, DBQueryResult> singleExecutor) {
            this.singleExecutor = singleExecutor;
            return this;
        }

        /**
         * 获取信息标识
         *
         * @param supplier 参数
         * @return 处理结果
         */
        private TargetBuilder infoId(Supplier<Object> supplier) {
            this.infoIdSupplier = supplier;
            return this;
        }

        /**
         * 保存
         *
         * @param saveOp 保存操作
         * @return 处理结果
         */
        private TargetBuilder save(Function<ShellQuery, Boolean> saveOp) {
            this.saveOp = saveOp;
            return this;
        }

        /**
         * 设置补全索引作用域（与查询页作用域不同时使用）
         *
         * @param indexScope 补全索引作用域
         * @return 处理结果
         */
        private TargetBuilder indexScope(String indexScope) {
            this.indexScope = indexScope;
            return this;
        }

        /**
         * 获取索引
         *
         * @param indexOp 索引操作
         * @return 处理结果
         */
        private TargetBuilder index(Runnable indexOp) {
            this.indexOp = indexOp;
            return this;
        }

        /**
         * 设置补全索引就绪判断
         *
         * @param indexReadyOp 就绪判断
         * @return 处理结果
         */
        private TargetBuilder indexReady(Supplier<Boolean> indexReadyOp) {
            this.indexReadyOp = indexReadyOp;
            return this;
        }

        /**
         * 设置强制刷新补全索引操作
         *
         * @param refreshIndexOp 刷新操作
         * @return 处理结果
         */
        private TargetBuilder refreshIndex(Runnable refreshIndexOp) {
            this.refreshIndexOp = refreshIndexOp;
            return this;
        }

        /**
         * 插入
         *
         * @param insertOp 插入操作
         * @return 处理结果
         */
        private TargetBuilder insert(BiConsumer<DBRecord, DBQueryResult> insertOp) {
            this.insertOp = insertOp;
            return this;
        }

        /**
         * 更新
         *
         * @param updateOp 更新操作
         * @return 处理结果
         */
        private TargetBuilder update(BiConsumer<DBRecord, DBQueryResult> updateOp) {
            this.updateOp = updateOp;
            return this;
        }

        /**
         * 删除
         *
         * @param deleteOp 删除操作
         * @return 处理结果
         */
        private TargetBuilder delete(BiPredicate<DBRecord, DBQueryResult> deleteOp) {
            this.deleteOp = deleteOp;
            return this;
        }

        /**
         * 获取export
         *
         * @param exportOp export操作
         * @return 处理结果
         */
        private TargetBuilder export(BiConsumer<DBQueryResult, String> exportOp) {
            this.exportOp = exportOp;
            return this;
        }

        /**
         * 查询
         *
         * @param query 查询
         */
        private void query(ShellQuery query) {
            this.query = query;
        }

        @Override
        public Object source() {
            return this.source;
        }

        @Override
        public DBDialect getDialect() {
            return this.dialect;
        }

        @Override
        public String connectName() {
            return this.connectName;
        }

        @Override
        public String scope() {
            return this.scope;
        }

        @Override
        public String indexScope() {
            return this.indexScope;
        }

        @Override
        public String scope(DBQueryResult result) {
            // 通用 JDBC 可能是「库+模式」结构（PostgreSQL/Kingbase 等）：记录属性按
            // column.schema（空则 column.dbName）拼「作用域:表名」通知变更，这里必须
            // 保持同一规则；否则查询结果页修改单元格后 apply 按钮不会启用。
            if (this.dialect == DBDialect.JDBC) {
                return StringUtil.isNotBlank(result.schema()) ? result.schema() : result.dbName();
            }
            if (this.dialect == DBDialect.TRINO) {
                return TrinoDataAdapter.scopeName(result.dbName(), result.schema());
            }
            return this.dialect == DBDialect.MYSQL || this.dialect == DBDialect.MARIADB || this.dialect == DBDialect.TIDB || this.dialect == DBDialect.DOLT
                    || this.dialect == DBDialect.GREATSQL || this.dialect == DBDialect.POLARDBX
                    || this.dialect == DBDialect.H2 || this.dialect == DBDialect.HSQLDB || this.dialect == DBDialect.SQLITE
                    || this.dialect == DBDialect.JDBC || this.dialect == DBDialect.ACCESS || this.dialect == DBDialect.QUESTDB || this.dialect == DBDialect.HIVE || this.dialect == DBDialect.INFLUXDB
                    ? result.dbName() : result.schema();
        }

        @Override
        public ShellQueryEditor newQueryEditor() {
            if (this.editorSupplier == null) {
                return null;
            }
            ShellQueryEditor editor = this.editorSupplier.get();
            // 补全索引按连接隔离，编辑器只保存连接标识与作用域，不引用客户端
            editor.bindCompletion(this);
            return editor;
        }

        @Override
        public void activateIndex() {
            if (this.indexOp != null) {
                this.indexOp.run();
            }
        }

        @Override
        public boolean isIndexReady() {
            return this.indexReadyOp == null || Boolean.TRUE.equals(this.indexReadyOp.get());
        }

        @Override
        public void refreshIndex() {
            if (this.refreshIndexOp != null) {
                this.refreshIndexOp.run();
            }
        }

        @Override
        public String schema() {
            // 旧实现：H2 未绑定查询时恒返回 null，绑定后又误把库名当模式名。
            // H2 目标现在按「库+模式」构造，scope 即当前会话模式，原文注释保留待清理。
            if (this.dialect == DBDialect.H2 || this.dialect == DBDialect.HSQLDB) {
                return this.scope;
            }
            return null;
        }

        @Override
        public DBQueryResults<? extends DBQueryResult> executeSql(String sql) {
            return this.executor == null ? null : this.executor.apply(sql);
        }

        @Override
        public DBQueryResults<? extends DBQueryResult> explainSql(String sql) {
            return this.explainer == null ? null : this.explainer.apply(sql);
        }

        @Override
        public DBQueryResult executeSingleSql(String sql) {
            return this.singleExecutor == null ? null : this.singleExecutor.apply(sql);
        }

        @Override
        public Object infoId() {
            return this.infoIdSupplier == null ? null : this.infoIdSupplier.get();
        }

        @Override
        public boolean saveQuery(ShellQuery query) {
            return this.saveOp != null && this.saveOp.apply(query);
        }

        @Override
        public DBRecord createRecord(List<? extends DBColumn> columns) {
            return ShellRecordTargets.createRecord(this.dialect, columns);
        }

        @Override
        public void insertRecord(DBRecord record, DBQueryResult result) {
            if (this.insertOp != null) {
                this.insertOp.accept(record, result);
            }
        }

        @Override
        public void updateRecord(DBRecord record, DBQueryResult result) {
            if (this.updateOp != null) {
                this.updateOp.accept(record, result);
            }
        }

        @Override
        public boolean deleteRecord(DBRecord record, DBQueryResult result) {
            return this.deleteOp != null && this.deleteOp.test(record, result);
        }

        @Override
        public boolean exportable() {
            return this.exportable;
        }

        @Override
        public void exportData(DBQueryResult result, String name) {
            if (this.exportOp != null) {
                this.exportOp.accept(result, name);
            }
        }
    }

    /**
     * 获取 JDBC 作用域节点下的查询分组（分层树根节点未直接挂分组时按库/模式递归查找）
     *
     * @param item  作用域节点
     * @param query 查询
     * @return 查询分组
     */
    @SuppressWarnings("unchecked")
    private static ShellDBQueriesTreeItem<ShellJdbcClient> jdbcQueryGroup(ShellDBTreeItem<?, ShellJdbcClient> item, ShellQuery query) {
        ShellDBQueriesTreeItem<ShellJdbcClient> group = item.getQueryTypeChild();
        if (group != null) {
            return group;
        }
        return findJdbcQueryGroup(item, query.getDbName(), query.getSchema());
    }

    /**
     * 递归查找指定作用域的查询分组
     *
     * @param node   当前节点
     * @param dbName 库名称
     * @param schema 模式名称
     * @return 查询分组
     */
    @SuppressWarnings("unchecked")
    private static ShellDBQueriesTreeItem<ShellJdbcClient> findJdbcQueryGroup(TreeItem<?> node, String dbName, String schema) {
        if (node instanceof ShellDBQueriesTreeItem<?> group) {
            if (group.getParent() instanceof ShellDBTreeItem<?, ?> parent
                    && StringUtil.equals(parent.dbName(), dbName)
                    && StringUtil.equals(parent.schema(), schema)) {
                return (ShellDBQueriesTreeItem<ShellJdbcClient>) group;
            }
        }
        for (TreeItem<?> child : node.getChildren()) {
            ShellDBQueriesTreeItem<ShellJdbcClient> found = findJdbcQueryGroup(child, dbName, schema);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
