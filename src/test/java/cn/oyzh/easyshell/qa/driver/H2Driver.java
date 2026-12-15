package cn.oyzh.easyshell.qa.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableCreateSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Check;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ForeignKey;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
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
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * H2 文件型方言适配器。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class H2Driver implements DbDriver {

    private ShellH2Client client;
    private Path workDirectory;

    @Override
    public String id() {
        return "h2";
    }

    @Override
    public DBDialect dialect() {
        return DBDialect.H2;
    }

    @Override
    public void open() throws Throwable {
        DbDriverSupport.initializeDriverContext();
        this.workDirectory = Files.createTempDirectory("easyshell-qa-h2-");
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-h2");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(this.workDirectory.resolve("qa.db").toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        this.client = new ShellH2Client(connect);
        this.client.start(5);
    }

    @Override
    public ShellH2Client client() {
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
    public boolean supportsColumnComment() {
        return true;
    }

    @Override
    public boolean supportsTableComment() {
        return true;
    }

    @Override
    public String readTableComment(String tableName) {
        DBTableSelectParam param = new DBTableSelectParam(this.schema(), null);
        param.setTableName(tableName);
        H2Table table = this.client.selectTable(param);
        return table == null ? null : table.getComment();
    }

    @Override
    public void setAlertComment(DBTableAlertParam<?> param, String comment) {
        // alertParam 每次新建表对象：先固定原始快照，再写入新注释，isCommentChanged() 才能识别变更。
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
        if (column instanceof H2Column h2Column) {
            h2Column.normalizeGeneratedAttributes();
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
        if (table instanceof H2Table h2Table) {
            h2Table.setConstraints(constraints);
        }
    }

    @Override
    public boolean supportsColumnUnique() {
        return true;
    }

    @Override
    public void setColumnUnique(DBColumn column, boolean unique) {
        if (column instanceof H2Column h2Column) {
            h2Column.setUnique(unique);
        }
    }

    @Override
    public boolean supportsColumnCheck() {
        return true;
    }

    @Override
    public void setColumnCheck(DBColumn column, String clause) {
        if (column instanceof H2Column h2Column) {
            h2Column.setCheck(clause);
        }
    }

    @Override
    public boolean supportsIndexType() {
        return true;
    }

    @Override
    public void setIndexType(DBIndex index, String type) {
        if (index instanceof H2Index h2Index) {
            h2Index.setIndexType(type);
            h2Index.setChanged(true);
        }
    }

    @Override
    public DBTable newTable(String name) {
        H2Table table = new H2Table(name);
        table.setDbName(this.schema());
        return table;
    }

    @Override
    public DBColumn newColumn(String name) {
        H2Column column = new H2Column(name);
        column.setDbName(this.schema());
        return column;
    }

    @Override
    public DBIndex newIndex(String tableName, String name, String column, boolean unique) {
        H2Index index = new H2Index(name);
        index.setTableName(tableName);
        index.setDbName(this.schema());
        String cols = column == null || column.isBlank() ? "" : H2GeneratorUtil.quote(column);
        String def = "CREATE " + (unique ? "UNIQUE " : "") + "INDEX " + H2GeneratorUtil.quote(name)
                + " ON " + H2GeneratorUtil.quote(tableName) + " (" + cols + ");";
        index.setDefinition(def);
        index.setOriginalDefinition(def);
        index.setCreated(true);
        return index;
    }

    @Override
    public String triggerBody(String logTable, String event) {
        // H2 触发器体为单条 SQL 语句。
        return "INSERT INTO " + this.quote(logTable) + "(\"event\") VALUES ('" + event + "');";
    }

    @Override
    public DBTrigger newTrigger(String tableName, String name, String policy, String definition) {
        H2Trigger trigger = new H2Trigger(name);
        trigger.setTableName(tableName);
        trigger.setDbName(this.schema());
        trigger.setPolicy(policy);
        trigger.setDefinition(definition);
        trigger.setOriginalDefinition(definition);
        trigger.setCreated(true);
        return trigger;
    }

    @Override
    public DBCheck newCheck(String name, String clause) {
        H2Check check = new H2Check(name);
        check.setDbName(this.schema());
        check.setClause(clause);
        check.setCreated(true);
        return check;
    }

    @Override
    public DBForeignKey newForeignKey(String name, String column, String refTable,
                                      String refColumn, String deletePolicy) {
        H2ForeignKey fk = new H2ForeignKey(name);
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
        H2Table table = (H2Table) this.newTable(tableName);
        table.setComment(comment);
        List<H2Column> typed = DbDriverSupport.cast(columns, H2Column.class);
        for (H2Column column : typed) {
            column.setTableName(tableName);
        }
        DBTableCreateParam<H2Table> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(typed));
        param.setIndexes(DBIndexs.of(DbDriverSupport.castAny(indexes, H2Index.class)));
        param.setTriggers(DBTriggers.of(DbDriverSupport.castAny(triggers, H2Trigger.class)));
        param.setChecks(DBChecks.of(DbDriverSupport.castAny(checks, H2Check.class)));
        param.setForeignKeys(DBForeignKeys.of(DbDriverSupport.castAny(foreignKeys, H2ForeignKey.class)));
        return param;
    }

    @Override
    public DBTableAlertParam<?> alertParam(String tableName, List<DBColumn> columns,
                                           List<DBIndex> indexes, List<DBTrigger> triggers,
                                           List<DBCheck> checks, List<DBForeignKey> foreignKeys) {
        H2Table table = (H2Table) this.newTable(tableName);
        table.setOriginalName(tableName);
        List<H2Column> typed = DbDriverSupport.cast(columns, H2Column.class);
        for (H2Column column : typed) {
            column.setTableName(tableName);
        }
        DBTableAlertParam<H2Table> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(typed));
        param.setIndexes(DBIndexs.of(DbDriverSupport.castAny(indexes, H2Index.class)));
        param.setTriggers(DBTriggers.of(DbDriverSupport.castAny(triggers, H2Trigger.class)));
        param.setChecks(DBChecks.of(DbDriverSupport.castAny(checks, H2Check.class)));
        param.setForeignKeys(DBForeignKeys.of(DbDriverSupport.castAny(foreignKeys, H2ForeignKey.class)));
        param.setPrimaryKeys(this.client.selectPrimaryKeys(
                this.client.table(this.dbName(), this.schema(), tableName)));
        return param;
    }

    @Override
    public String previewCreate(DBTableCreateParam<?> param) {
        return DBTableCreateSqlGenerator.generateSqlSingle(param, H2TableCreateSqlGenerator.class);
    }

    @Override
    public String previewAlter(DBTableAlertParam<?> param) {
        return DBTableAlertSqlGenerator.generateSqlSingle(param, H2TableAlertSqlGenerator.class);
    }

    @Override
    public void saveCreate(DBTableCreateParam<?> param) {
        this.client.createTable(param);
    }

    @Override
    public void saveAlter(DBTableAlertParam<?> param, String originalName) {
        // H2 的 alertTable 生成器已覆盖字段/索引/触发器/检查/外键四类变更，
        // 与 UI 表设计页保存落到的 client.alertTable 为同一入口。
        this.client.alertTable(param);
    }

    @Override
    public List<DBColumn> readColumns(String tableName) {
        return new ArrayList<>(this.client.selectColumns(
                new DBColumnSelectParam(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public List<DBIndex> readIndexes(String tableName) {
        return new ArrayList<>(this.client.selectIndexes(
                this.client.indexesParam(this.dbName(), this.schema(), tableName)));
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
            this.execute("DROP TABLE IF EXISTS " + this.quote(tableName));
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
