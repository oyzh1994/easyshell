package cn.oyzh.easyshell.db.query;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.dameng.record.DamengDeleteRecordParam;
import cn.oyzh.easyshell.dameng.record.DamengInsertRecordParam;
import cn.oyzh.easyshell.dameng.record.DamengRecord;
import cn.oyzh.easyshell.dameng.record.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.record.DamengUpdateRecordParam;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.h2.dto.H2DataExportTable;
import cn.oyzh.easyshell.data.sqlite.dto.SQLiteDataExportTable;
import cn.oyzh.easyshell.db.data.adapter.PostgresqlDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.fx.db.param.ShellRecordSelectParam;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.record.Db2DeleteRecordParam;
import cn.oyzh.easyshell.db2.record.Db2InsertRecordParam;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.record.Db2UpdateRecordParam;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.h2.column.H2Column;
import cn.oyzh.easyshell.h2.record.H2DeleteRecordParam;
import cn.oyzh.easyshell.h2.record.H2InsertRecordParam;
import cn.oyzh.easyshell.h2.record.H2Record;
import cn.oyzh.easyshell.h2.record.H2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.record.H2UpdateRecordParam;
import cn.oyzh.easyshell.mariadb.column.MariadbColumn;
import cn.oyzh.easyshell.mariadb.record.MariadbDeleteRecordParam;
import cn.oyzh.easyshell.mariadb.record.MariadbInsertRecordParam;
import cn.oyzh.easyshell.mariadb.record.MariadbRecord;
import cn.oyzh.easyshell.mariadb.record.MariadbRecordPrimaryKey;
import cn.oyzh.easyshell.mariadb.record.MariadbUpdateRecordParam;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.mysql.record.MysqlDeleteRecordParam;
import cn.oyzh.easyshell.mysql.record.MysqlInsertRecordParam;
import cn.oyzh.easyshell.mysql.record.MysqlRecord;
import cn.oyzh.easyshell.mysql.record.MysqlRecordPrimaryKey;
import cn.oyzh.easyshell.mysql.record.MysqlUpdateRecordParam;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.oracle.record.OracleDeleteRecordParam;
import cn.oyzh.easyshell.oracle.record.OracleInsertRecordParam;
import cn.oyzh.easyshell.oracle.record.OracleRecord;
import cn.oyzh.easyshell.oracle.record.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.oracle.record.OracleUpdateRecordParam;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.record.PostgresqlDeleteRecordParam;
import cn.oyzh.easyshell.postgresql.record.PostgresqlInsertRecordParam;
import cn.oyzh.easyshell.postgresql.record.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.record.PostgresqlRecordPrimaryKey;
import cn.oyzh.easyshell.postgresql.record.PostgresqlUpdateRecordParam;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryEditor;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryUtil;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryEditor;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryUtil;
import cn.oyzh.easyshell.query.h2.ShellH2QueryEditor;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryEditor;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryUtil;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryEditor;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryUtil;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryEditor;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryUtil;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryEditor;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryUtil;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryEditor;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryEditor;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryUtil;
import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.record.SQLiteDeleteRecordParam;
import cn.oyzh.easyshell.sqlite.record.SQLiteInsertRecordParam;
import cn.oyzh.easyshell.sqlite.record.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.record.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlite.record.SQLiteUpdateRecordParam;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.record.SqlServerDeleteRecordParam;
import cn.oyzh.easyshell.sqlserver.record.SqlServerInsertRecordParam;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.record.SqlServerUpdateRecordParam;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.easyshell.util.dameng.ShellDamengViewFactory;
import cn.oyzh.easyshell.util.db2.ShellDb2ViewFactory;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbViewFactory;
import cn.oyzh.easyshell.util.mysql.ShellMysqlViewFactory;
import cn.oyzh.easyshell.util.oracle.ShellOracleViewFactory;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlViewFactory;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteViewFactory;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;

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
 * @since 2026-12-05
 */
public final class ShellQueryTargets {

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
        if (source instanceof ShellDamengSchemaTreeItem item) {
            return builder(item, DBDialect.DAMENG, item.connectName(), item.schema())
                    .editor(ShellDamengQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.info().getId())
                    .index(() -> ShellDamengQueryUtil.useScope(item.client(), item.schema()))
                    .save(query -> {
                        query.setDbName(item.schema());
                        // 两级结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.info().getId());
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
                        DamengInsertRecordParam param = new DamengInsertRecordParam(null, result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(null, result.schema());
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
                        DamengUpdateRecordParam param = new DamengUpdateRecordParam(null, result.schema());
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
                            ShellRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            // 处理回显
                            ShellRecordUtil.copyValues(r, item.selectRecord(selectParam));
                        } else {// 主键不存在，则根据所有字段更新
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        DamengRecord r = (DamengRecord) record;
                        DamengRecordPrimaryKey key = (DamengRecordPrimaryKey) familyKey(result, r);
                        DamengDeleteRecordParam param = new DamengDeleteRecordParam(null, result.schema());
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
                    .infoId(() -> item.info().getId())
                    .index(() -> ShellDb2QueryUtil.useScope(item.client(), item.schema()))
                    .save(query -> {
                        query.setDbName(item.schema());
                        // 两级结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.info().getId());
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
                        Db2InsertRecordParam param = new Db2InsertRecordParam(null, result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<Db2Column, Db2RecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        Db2Record r = (Db2Record) record;
                        Db2RecordPrimaryKey key = (Db2RecordPrimaryKey) familyKey(result, r);
                        Db2UpdateRecordParam param = new Db2UpdateRecordParam(null, result.schema());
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
                            ShellRecordSelectParam<Db2Column, Db2RecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        Db2Record r = (Db2Record) record;
                        Db2RecordPrimaryKey key = (Db2RecordPrimaryKey) familyKey(result, r);
                        Db2DeleteRecordParam param = new Db2DeleteRecordParam(null, result.schema());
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
                    .infoId(() -> item.info().getId())
                    .index(() -> ShellOracleQueryUtil.useScope(item.client(), item.schema()))
                    .save(query -> {
                        query.setDbName(item.schema());
                        // 两级结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.info().getId());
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
                        OracleInsertRecordParam param = new OracleInsertRecordParam(null, result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        OracleRecord r = (OracleRecord) record;
                        OracleRecordPrimaryKey key = (OracleRecordPrimaryKey) familyKey(result, r);
                        OracleUpdateRecordParam param = new OracleUpdateRecordParam(null, result.schema());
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
                            ShellRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(null, result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        OracleRecord r = (OracleRecord) record;
                        OracleRecordPrimaryKey key = (OracleRecordPrimaryKey) familyKey(result, r);
                        OracleDeleteRecordParam param = new OracleDeleteRecordParam(null, result.schema());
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
                    .infoId(() -> item.info().getId())
                    .index(() -> ShellPostgresqlQueryUtil.useScope(item.client(),
                            PostgresqlDataAdapter.scopeName(item.databaseName(), item.schema())))
                    .save(query -> {
                        query.setDbName(item.databaseName());
                        query.setSchema(item.schema());
                        query.setIid(item.info().getId());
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
                        PostgresqlInsertRecordParam param = new PostgresqlInsertRecordParam(item.databaseName(), result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(item.databaseName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<PostgresqlColumn, PostgresqlRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(item.databaseName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.databaseName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        PostgresqlRecord r = (PostgresqlRecord) record;
                        PostgresqlRecordPrimaryKey key = (PostgresqlRecordPrimaryKey) familyKey(result, r);
                        PostgresqlUpdateRecordParam param = new PostgresqlUpdateRecordParam(item.databaseName(), result.schema());
                        param.setDbName(item.databaseName());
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
                            ShellRecordSelectParam<PostgresqlColumn, PostgresqlRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(item.databaseName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.databaseName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        PostgresqlRecord r = (PostgresqlRecord) record;
                        PostgresqlRecordPrimaryKey key = (PostgresqlRecordPrimaryKey) familyKey(result, r);
                        PostgresqlDeleteRecordParam param = new PostgresqlDeleteRecordParam(item.databaseName(), result.schema());
                        param.setDbName(item.databaseName());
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
                        ShellPostgresqlViewFactory.exportData(item.client(), PostgresqlDataAdapter.scopeName(item.databaseName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellSqlServerSchemaTreeItem item) {
            return builder(item, DBDialect.SQLSERVER, item.connectName(), item.schema())
                    .editor(ShellSqlServerQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.info().getId())
                    .index(() -> ShellSqlServerQueryUtil.useScope(item.client(),
                            SqlServerDataAdapter.scopeName(item.databaseName(), item.schema())))
                    .save(query -> {
                        query.setDbName(item.databaseName());
                        query.setSchema(item.schema());
                        query.setIid(item.info().getId());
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
                        SqlServerInsertRecordParam param = new SqlServerInsertRecordParam(item.databaseName(), result.schema());
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(item.databaseName());
                        param.setSchema(result.schema());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(item.databaseName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.databaseName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        SqlServerRecord r = (SqlServerRecord) record;
                        SqlServerRecordPrimaryKey key = (SqlServerRecordPrimaryKey) familyKey(result, r);
                        SqlServerUpdateRecordParam param = new SqlServerUpdateRecordParam(item.databaseName(), result.schema());
                        param.setDbName(item.databaseName());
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
                            ShellRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(item.databaseName(), result.schema());
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(item.databaseName());
                            selectParam.setSchema(result.schema());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        SqlServerRecord r = (SqlServerRecord) record;
                        SqlServerRecordPrimaryKey key = (SqlServerRecordPrimaryKey) familyKey(result, r);
                        SqlServerDeleteRecordParam param = new SqlServerDeleteRecordParam(item.databaseName(), result.schema());
                        param.setDbName(item.databaseName());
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
                        ShellSqlServerViewFactory.exportData(item.client(), SqlServerDataAdapter.scopeName(item.databaseName(), result.schema()), null, 1, exportTable);
                    });
        }
        if (source instanceof ShellMysqlDatabaseTreeItem item) {
            return builder(item, DBDialect.MYSQL, item.connectName(), item.dbName())
                    .editor(ShellMysqlQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.info().getId())
                    .index(() -> ShellMysqlQueryUtil.useScope(item.client(), item.dbName()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.info().getId());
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
                        MysqlInsertRecordParam param = new MysqlInsertRecordParam(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        MysqlRecord r = (MysqlRecord) record;
                        MysqlRecordPrimaryKey key = (MysqlRecordPrimaryKey) primaryKey(result, r);
                        MysqlUpdateRecordParam param = new MysqlUpdateRecordParam(result.dbName(), null);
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
                            ShellRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        MysqlRecord r = (MysqlRecord) record;
                        MysqlRecordPrimaryKey key = (MysqlRecordPrimaryKey) primaryKey(result, r);
                        MysqlDeleteRecordParam param = new MysqlDeleteRecordParam(result.dbName(), null);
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
        if (source instanceof ShellMariadbDatabaseTreeItem item) {
            return builder(item, DBDialect.MARIADB, item.connectName(), item.dbName())
                    .editor(ShellMariadbQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.info().getId())
                    .index(() -> ShellMariadbQueryUtil.useScope(item.client(), item.dbName()))
                    .save(query -> {
                        query.setDbName(item.dbName());
                        // 两层结构：数据库名称即模式名称，不单独记录模式
                        query.setSchema(null);
                        query.setIid(item.info().getId());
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
                        MariadbInsertRecordParam param = new MariadbInsertRecordParam(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        MariadbRecord r = (MariadbRecord) record;
                        MariadbRecordPrimaryKey key = (MariadbRecordPrimaryKey) primaryKey(result, r);
                        MariadbUpdateRecordParam param = new MariadbUpdateRecordParam(result.dbName(), null);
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
                            ShellRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            ShellRecordUtil.copyValues(r, item.selectRecord(selectParam));
                        } else {
                            param.setUpdateRecord(r.getChangedRecordData());
                            item.client().updateRecord(param);
                        }
                    })
                    .delete((record, result) -> {
                        MariadbRecord r = (MariadbRecord) record;
                        MariadbRecordPrimaryKey key = (MariadbRecordPrimaryKey) primaryKey(result, r);
                        MariadbDeleteRecordParam param = new MariadbDeleteRecordParam(result.dbName(), null);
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
        if (source instanceof ShellH2RootTreeItem item) {
            TargetBuilder target = builder(item, DBDialect.H2, item.connectName(), item.dbName());
            target.editor(ShellH2QueryEditor::new)
                    .executor(sql -> item.executeSql(item.client().schemaName(target.schema()), sql))
                    .explainer(sql -> item.explainSql(item.client().schemaName(target.schema()), sql))
                    .singleExecutor(sql -> item.executeSingleSql(item.client().schemaName(target.schema()), sql))
                    .infoId(() -> item.info().getId())
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(null);
                        query.setIid(item.info().getId());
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
                        H2Record r = (H2Record) record;
                        H2RecordPrimaryKey key = (H2RecordPrimaryKey) primaryKey(result, r);
                        H2InsertRecordParam param = new H2InsertRecordParam(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<H2Column, H2RecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(result.dbName(), null);
                            selectParam.setPrimaryKey(key);
                            selectParam.setDbName(result.dbName());
                            selectParam.setTableName(result.tableName());
                            selectParam.setColumns(result.columnList());
                            ShellRecordUtil.copyValues(r, item.client().selectRecord(selectParam));
                        }
                    })
                    .update((record, result) -> {
                        H2Record r = (H2Record) record;
                        H2RecordPrimaryKey key = (H2RecordPrimaryKey) primaryKey(result, r);
                        H2UpdateRecordParam param = new H2UpdateRecordParam(result.dbName(), null);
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
                            ShellRecordSelectParam<H2Column, H2RecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(result.dbName(), null);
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
                        H2Record r = (H2Record) record;
                        H2RecordPrimaryKey key = (H2RecordPrimaryKey) primaryKey(result, r);
                        H2DeleteRecordParam param = new H2DeleteRecordParam(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.client().deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        H2DataExportTable exportTable = new H2DataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName("query_result");
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(result.getRecords().stream().map(record -> {
                            Map<String, Object> values = new LinkedHashMap<>();
                            for (DBColumn column : result.getColumns()) {
                                values.put(column.getName(), record.getValue(column));
                            }
                            return values;
                        }).toList());
                        ShellH2ViewFactory.exportData(item.client(), item.client().schemaName(target.schema()), null, 1, exportTable);
                    });
            return target;
        }
        if (source instanceof ShellSqliteRootTreeItem item) {
            return builder(item, DBDialect.SQLITE, item.connectName(), item.dbName())
                    .editor(ShellSqliteQueryEditor::new)
                    .executor(item::executeSql)
                    .explainer(item::explainSql)
                    .singleExecutor(item::executeSingleSql)
                    .infoId(() -> item.info().getId())
                    .save(query -> {
                        query.setDbName(item.dbName());
                        query.setSchema(null);
                        query.setIid(item.info().getId());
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
                        SQLiteInsertRecordParam param = new SQLiteInsertRecordParam(result.dbName(), null);
                        param.setRecord(r.getRecordData());
                        param.setPrimaryKey(key);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        item.client().insertRecord(param);
                        if (key != null) {
                            ShellRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(result.dbName(), null);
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
                        SQLiteUpdateRecordParam param = new SQLiteUpdateRecordParam(result.dbName(), null);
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
                            ShellRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> selectParam = new ShellRecordSelectParam<>(result.dbName(), null);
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
                        SQLiteDeleteRecordParam param = new SQLiteDeleteRecordParam(result.dbName(), null);
                        param.setDbName(result.dbName());
                        param.setTableName(result.tableName());
                        param.setPrimaryKey(key);
                        param.setRecord(r.getOriginalRecordData());
                        return item.client().deleteRecord(param) == 1;
                    })
                    .export((result, name) -> {
                        SQLiteDataExportTable exportTable = new SQLiteDataExportTable();
                        exportTable.setSelected(true);
                        exportTable.setName("query_result");
                        exportTable.columns(result.columnList());
                        exportTable.setRecords(result.getRecords().stream().map(record -> {
                            Map<String, Object> values = new LinkedHashMap<>();
                            for (DBColumn column : result.getColumns()) {
                                values.put(column.getName(), record.getValue(column));
                            }
                            return values;
                        }).toList());
                        ShellSqliteViewFactory.exportData(item.client(), null, 1, exportTable);
                    });
        }
        return null;
    }

    private static TargetBuilder builder(Object source, DBDialect dialect, String connectName, String scope) {
        return new TargetBuilder(source, dialect, connectName, scope);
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
        private Supplier<ShellQueryEditor> editorSupplier;
        private Function<String, DBQueryResults<?>> executor;
        private Function<String, DBQueryResults<?>> explainer;
        private Function<String, DBQueryResult> singleExecutor;
        private Supplier<Object> infoIdSupplier;
        private Function<ShellQuery, Boolean> saveOp;
        private Runnable indexOp;
        private Function<List<? extends DBColumn>, DBRecord> recordOp;
        private BiConsumer<DBRecord, DBQueryResult> insertOp;
        private BiConsumer<DBRecord, DBQueryResult> updateOp;
        private BiPredicate<DBRecord, DBQueryResult> deleteOp;
        private BiConsumer<DBQueryResult, String> exportOp;
        /**
         * 绑定的查询对象（H2等方言使用）
         */
        private ShellQuery query;

        private TargetBuilder(Object source, DBDialect dialect, String connectName, String scope) {
            this.source = source;
            this.dialect = dialect;
            this.connectName = connectName;
            this.scope = scope;
        }

        private TargetBuilder editor(Supplier<ShellQueryEditor> supplier) {
            this.editorSupplier = supplier;
            return this;
        }

        private TargetBuilder executor(Function<String, DBQueryResults<?>> executor) {
            this.executor = executor;
            return this;
        }

        private TargetBuilder explainer(Function<String, DBQueryResults<?>> explainer) {
            this.explainer = explainer;
            return this;
        }

        private TargetBuilder singleExecutor(Function<String, DBQueryResult> singleExecutor) {
            this.singleExecutor = singleExecutor;
            return this;
        }

        private TargetBuilder infoId(Supplier<Object> supplier) {
            this.infoIdSupplier = supplier;
            return this;
        }

        private TargetBuilder save(Function<ShellQuery, Boolean> saveOp) {
            this.saveOp = saveOp;
            return this;
        }

        private TargetBuilder index(Runnable indexOp) {
            this.indexOp = indexOp;
            return this;
        }

        private TargetBuilder insert(BiConsumer<DBRecord, DBQueryResult> insertOp) {
            this.insertOp = insertOp;
            return this;
        }

        private TargetBuilder update(BiConsumer<DBRecord, DBQueryResult> updateOp) {
            this.updateOp = updateOp;
            return this;
        }

        private TargetBuilder delete(BiPredicate<DBRecord, DBQueryResult> deleteOp) {
            this.deleteOp = deleteOp;
            return this;
        }

        private TargetBuilder export(BiConsumer<DBQueryResult, String> exportOp) {
            this.exportOp = exportOp;
            return this;
        }

        private void query(ShellQuery query) {
            this.query = query;
        }

        @Override
        public Object source() {
            return this.source;
        }

        @Override
        public DBDialect dialect() {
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
        public String scope(DBQueryResult result) {
            return this.dialect == DBDialect.MYSQL || this.dialect == DBDialect.MARIADB
                    || this.dialect == DBDialect.H2 || this.dialect == DBDialect.SQLITE
                    ? result.dbName() : result.schema();
        }

        @Override
        public ShellQueryEditor newQueryEditor() {
            return this.editorSupplier == null ? null : this.editorSupplier.get();
        }

        @Override
        public void activateIndex() {
            if (this.indexOp != null) {
                this.indexOp.run();
            }
        }

        @Override
        public String schema() {
            if (this.dialect == DBDialect.H2 && this.query != null) {
                return this.query.getDbName();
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
        public void exportData(DBQueryResult result, String name) {
            if (this.exportOp != null) {
                this.exportOp.accept(result, name);
            }
        }
    }
}
