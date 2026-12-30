package cn.oyzh.easyshell.qa.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.generator.table.HsqldbTableAlertSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.table.HsqldbTableCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbCheck;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbForeignKey;
import cn.oyzh.easyshell.hsqldb.object.HsqldbIndex;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * HSQLDB 文件型方言适配器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbDriver implements DbDriver {

    private ShellHsqldbClient client;
    private Path workDirectory;

    @Override
    public String id() {
        return "hsqldb";
    }

    @Override
    public DBDialect dialect() {
        return DBDialect.HSQLDB;
    }

    @Override
    public void open() throws Throwable {
        DbDriverSupport.initializeDriverContext();
        this.workDirectory = Files.createTempDirectory("easyshell-qa-hsqldb-");
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-hsqldb");
        connect.setType(ShellPrototype.HSQLDB);
        connect.setOsType(ShellPrototype.HSQLDB);
        connect.setHost(this.workDirectory.resolve("qa").toString());
        connect.setUser("SA");
        connect.setPassword("");
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        this.client = new ShellHsqldbClient(connect);
        this.client.start(5);
    }

    @Override
    public ShellHsqldbClient client() {
        return this.client;
    }

    @Override
    public String dbName() {
        return null;
    }

    @Override
    public String schema() {
        return "PUBLIC";
    }

    @Override
    public boolean supportsTableComment() {
        return true;
    }

    @Override
    public String readTableComment(String tableName) {
        DBTableSelectParam param = new DBTableSelectParam(null, this.schema());
        param.setTableName(tableName);
        HsqldbTable table = this.client.selectTable(param);
        return table == null ? null : table.getComment();
    }

    @Override
    public void setAlertComment(DBTableAlertParam<?> param, String comment) {
        DBTable table = param.getTable();
        table.setComment(null);
        table.commitCurrentData();
        table.setComment(comment);
    }

    @Override
    public boolean supportsGeneratedColumn() {
        return true;
    }

    @Override
    public boolean supportsGeneratedReadback() {
        return true;
    }

    @Override
    public void configureGenerated(DBColumn column, String expression, String storage) {
        if (expression == null || expression.isBlank()) {
            column.setGenerated(false);
            column.setGeneratedExpression(null);
            column.setGeneratedStorage(null);
        } else {
            column.setGenerated(true);
            column.setGeneratedExpression(expression);
        }
    }

    @Override
    public boolean supportsAutoIncrement() {
        return true;
    }

    @Override
    public void configureAutoIncrement(DBColumn column, boolean autoIncrement) {
        column.setAutoIncrement(autoIncrement);
    }

    @Override
    public boolean supportsColumnPosition() {
        return true;
    }

    @Override
    public boolean supportsTableConstraints() {
        return true;
    }

    @Override
    public void setTableConstraints(DBTable table, String constraints) {
        if (table instanceof HsqldbTable hsqldbTable) {
            hsqldbTable.setConstraints(constraints);
        }
    }

    @Override
    public boolean supportsColumnUnique() {
        return true;
    }

    @Override
    public void setColumnUnique(DBColumn column, boolean unique) {
        if (column instanceof HsqldbColumn hsqldbColumn) {
            hsqldbColumn.setUnique(unique);
        }
    }

    @Override
    public boolean supportsColumnCheck() {
        return true;
    }

    @Override
    public void setColumnCheck(DBColumn column, String clause) {
        if (column instanceof HsqldbColumn hsqldbColumn) {
            hsqldbColumn.setCheck(clause);
        }
    }

    @Override
    public boolean supportsBeforeTriggerDml() {
        return false;
    }

    @Override
    public DBTable newTable(String name) {
        HsqldbTable table = new HsqldbTable(name);
        table.setDbName(this.schema());
        return table;
    }

    @Override
    public DBColumn newColumn(String name) {
        HsqldbColumn column = new HsqldbColumn(name);
        column.setDbName(this.schema());
        return column;
    }

    @Override
    public DBIndex newIndex(String tableName, String name, String column, boolean unique) {
        HsqldbIndex index = new HsqldbIndex(name);
        index.setTableName(tableName);
        index.setDbName(this.schema());
        String cols = column == null || column.isBlank() ? "" : HsqldbGeneratorUtil.quote(column);
        String def = "CREATE " + (unique ? "UNIQUE " : "") + "INDEX " + HsqldbGeneratorUtil.quote(name)
                + " ON " + HsqldbGeneratorUtil.qualified(this.schema(), tableName) + " (" + cols + ");";
        index.setDefinition(def);
        index.setOriginalDefinition(def);
        index.setCreated(true);
        return index;
    }

    @Override
    public String triggerBody(String logTable, String event) {
        return "INSERT INTO " + HsqldbGeneratorUtil.qualified(this.schema(), logTable)
                + " (\"event\") VALUES ('" + event + "');";
    }

    @Override
    public DBTrigger newTrigger(String tableName, String name, String policy, String definition) {
        HsqldbTrigger trigger = new HsqldbTrigger(name);
        trigger.setTableName(tableName);
        trigger.setDbName(this.schema());
        trigger.setSchema(this.schema());
        trigger.setPolicy(policy);
        trigger.setOrientation("STATEMENT");
        trigger.setDefinition(definition);
        trigger.setOriginalDefinition(definition);
        trigger.setCreated(true);
        return trigger;
    }

    @Override
    public DBCheck newCheck(String name, String clause) {
        HsqldbCheck check = new HsqldbCheck(name);
        check.setDbName(this.schema());
        check.setClause(clause);
        check.setCreated(true);
        return check;
    }

    @Override
    public DBForeignKey newForeignKey(String name, String column, String refTable,
                                      String refColumn, String deletePolicy) {
        HsqldbForeignKey fk = new HsqldbForeignKey(name);
        fk.setDbName(this.schema());
        fk.setColumns(List.of(column));
        fk.setReferencedTable(refTable);
        fk.setReferencedColumns(List.of(refColumn));
        if (deletePolicy != null) {
            fk.setDeletePolicy(deletePolicy);
        }
        fk.setCreated(true);
        return fk;
    }

    @Override
    public DBTableCreateParam<?> createParam(String tableName, String comment, List<DBColumn> columns,
                                             List<DBIndex> indexes, List<DBTrigger> triggers,
                                             List<DBCheck> checks, List<DBForeignKey> foreignKeys) {
        HsqldbTable table = (HsqldbTable) this.newTable(tableName);
        table.setComment(comment);
        List<HsqldbColumn> typed = DbDriverSupport.cast(columns, HsqldbColumn.class);
        for (HsqldbColumn column : typed) {
            column.setTableName(tableName);
        }
        DBTableCreateParam<HsqldbTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(typed));
        param.setIndexes(DBIndexs.of(DbDriverSupport.castAny(indexes, HsqldbIndex.class)));
        param.setTriggers(DBTriggers.of(DbDriverSupport.castAny(triggers, HsqldbTrigger.class)));
        param.setChecks(DBChecks.of(DbDriverSupport.castAny(checks, HsqldbCheck.class)));
        param.setForeignKeys(DBForeignKeys.of(DbDriverSupport.castAny(foreignKeys, HsqldbForeignKey.class)));
        return param;
    }

    @Override
    public DBTableAlertParam<?> alertParam(String tableName, List<DBColumn> columns,
                                           List<DBIndex> indexes, List<DBTrigger> triggers,
                                           List<DBCheck> checks, List<DBForeignKey> foreignKeys) {
        HsqldbTable table = (HsqldbTable) this.newTable(tableName);
        table.setOriginalName(tableName);
        List<HsqldbColumn> typed = DbDriverSupport.cast(columns, HsqldbColumn.class);
        for (HsqldbColumn column : typed) {
            column.setTableName(tableName);
        }
        DBTableAlertParam<HsqldbTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(typed));
        param.setIndexes(DBIndexs.of(DbDriverSupport.castAny(indexes, HsqldbIndex.class)));
        param.setTriggers(DBTriggers.of(DbDriverSupport.castAny(triggers, HsqldbTrigger.class)));
        param.setChecks(DBChecks.of(DbDriverSupport.castAny(checks, HsqldbCheck.class)));
        param.setForeignKeys(DBForeignKeys.of(DbDriverSupport.castAny(foreignKeys, HsqldbForeignKey.class)));
        param.setPrimaryKeys(this.client.selectPrimaryKeys(
                this.client.table(this.dbName(), this.schema(), tableName)));
        return param;
    }

    @Override
    public String previewCreate(DBTableCreateParam<?> param) {
        return DBTableCreateSqlGenerator.generateSqlSingle(param, HsqldbTableCreateSqlGenerator.class);
    }

    @Override
    public String previewAlter(DBTableAlertParam<?> param) {
        return DBTableAlertSqlGenerator.generateSqlSingle(param, HsqldbTableAlertSqlGenerator.class);
    }

    @Override
    public void saveCreate(DBTableCreateParam<?> param) {
        this.client.createTable(param);
    }

    @Override
    public void saveAlter(DBTableAlertParam<?> param, String originalName) {
        this.client.alertTable(param);
    }

    @Override
    public List<DBColumn> readColumns(String tableName) {
        return new ArrayList<>(this.client.selectColumns(
                new DBColumnSelectParam(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public List<DBIndex> readIndexes(String tableName) {
        DBIndexSelectParam param = new DBIndexSelectParam(this.dbName(), this.schema(), null);
        param.setTableName(tableName);
        return new ArrayList<>(this.client.selectIndexes(param));
    }

    @Override
    public List<DBTrigger> readTriggers(String tableName) {
        return new ArrayList<>(this.client.selectTriggers(
                DBTriggerSelectParam.of(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public List<DBCheck> readChecks(String tableName) {
        return new ArrayList<>(this.client.selectChecks(
                new DBCheckSelectParam(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public List<DBForeignKey> readForeignKeys(String tableName) {
        return new ArrayList<>(this.client.selectForeignKeys(
                new DBForeignKeySelectParam(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public void execute(String sql) {
        this.client.executeSqlSimple(this.dbName(), this.schema(), sql);
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeResult(String sql) {
        return this.client.executeSql(this.dbName(), this.schema(), sql);
    }

    @Override
    public void dropTableIfExists(String tableName) {
        try {
            this.execute("DROP TABLE IF EXISTS " + HsqldbGeneratorUtil.qualified(this.schema(), tableName));
        } catch (Exception ignored) {
        }
    }

    @Override
    public String quote(String name) {
        return "\"" + name + "\"";
    }

    @Override
    public void close() {
        try {
            if (this.client != null) {
                this.client.close();
            }
        } finally {
            if (this.workDirectory != null && Files.exists(this.workDirectory)) {
                try (java.util.stream.Stream<Path> paths = Files.walk(this.workDirectory)) {
                    paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }
}
