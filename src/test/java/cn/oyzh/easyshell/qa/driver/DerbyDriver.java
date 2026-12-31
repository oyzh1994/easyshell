package cn.oyzh.easyshell.qa.driver;

import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.generator.table.DerbyTableAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.table.DerbyTableCreateSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyCheck;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyForeignKey;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.domain.ShellConnect;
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
import java.util.stream.Stream;

/**
 * Derby 嵌入式文件模式方言适配器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyDriver implements DbDriver {

    private ShellDerbyClient client;
    private Path workDirectory;

    @Override
    public String id() {
        return "derby";
    }

    @Override
    public DBDialect dialect() {
        return DBDialect.DERBY;
    }

    @Override
    public void open() throws Throwable {
        DbDriverSupport.initializeDriverContext();
        this.workDirectory = Files.createTempDirectory("easyshell-qa-derby-");
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-derby");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(this.workDirectory.resolve("qa").toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        this.client = new ShellDerbyClient(connect);
        this.client.start(5);
    }

    @Override
    public ShellDerbyClient client() {
        return this.client;
    }

    @Override
    public String dbName() {
        return null;
    }

    @Override
    public String schema() {
        return "APP";
    }

    @Override
    public boolean supportsColumnComment() {
        return false;
    }

    @Override
    public boolean supportsColumnSizeReadback() {
        return true;
    }

    @Override
    public boolean supportsTableComment() {
        return false;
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
        if (column instanceof DerbyColumn derbyColumn) {
            derbyColumn.normalizeGeneratedAttributes();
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
    public boolean supportsColumnTypeAlter() {
        // Derby 仅允许 VARCHAR/CLOB/BLOB 调整长度，不支持基类型转换与精度/小数位变更
        return false;
    }

    @Override
    public boolean supportsColumnSizeShrink() {
        // Derby 的 SET DATA TYPE 只允许增大 VARCHAR/CLOB/BLOB 长度，不能缩短
        return false;
    }

    @Override
    public boolean supportsAutoIncrementAlter() {
        // Derby 的 IDENTITY 属性建表后不可取消或新增
        return false;
    }

    @Override
    public boolean supportsBeforeTriggerDml() {
        // Derby 的 BEFORE 触发器不允许包含 INSERT/UPDATE/DELETE 动作
        return false;
    }

    @Override
    public boolean supportsTableConstraints() {
        return true;
    }

    @Override
    public void setTableConstraints(DBTable table, String constraints) {
        if (table instanceof DerbyTable derbyTable) {
            derbyTable.setConstraints(constraints);
        }
    }

    @Override
    public boolean supportsColumnUnique() {
        return true;
    }

    @Override
    public void setColumnUnique(DBColumn column, boolean unique) {
        if (column instanceof DerbyColumn derbyColumn) {
            derbyColumn.setUnique(unique);
        }
    }

    @Override
    public boolean supportsColumnCheck() {
        return true;
    }

    @Override
    public void setColumnCheck(DBColumn column, String clause) {
        if (column instanceof DerbyColumn derbyColumn) {
            derbyColumn.setCheck(clause);
        }
    }

    @Override
    public DBTable newTable(String name) {
        DerbyTable table = new DerbyTable(name);
        table.setSchema(this.schema());
        table.setDbName(this.schema());
        return table;
    }

    @Override
    public DBColumn newColumn(String name) {
        DerbyColumn column = new DerbyColumn(name);
        column.setSchema(this.schema());
        column.setDbName(this.schema());
        return column;
    }

    @Override
    public DBIndex newIndex(String tableName, String name, String column, boolean unique) {
        DerbyIndex index = new DerbyIndex(name);
        index.setTableName(tableName);
        index.setSchema(this.schema());
        index.setDbName(this.schema());
        String cols = column == null || column.isBlank() ? "" : DerbyGeneratorUtil.quote(column);
        String def = "CREATE " + (unique ? "UNIQUE " : "") + "INDEX " + DerbyGeneratorUtil.quote(name)
                + " ON " + DerbyGeneratorUtil.qualified(this.schema(), tableName) + " (" + cols + ");";
        index.setDefinition(def);
        index.setOriginalDefinition(def);
        index.setCreated(true);
        return index;
    }

    @Override
    public String triggerBody(String logTable, String event) {
        // Derby 触发器体仅支持单条 SQL 语句，日志表与列按引号标识符写入
        return "INSERT INTO " + DerbyGeneratorUtil.qualified(this.schema(), logTable)
                + "(\"event\") VALUES ('" + event + "')";
    }

    @Override
    public DBTrigger newTrigger(String tableName, String name, String policy, String definition) {
        DerbyTrigger trigger = new DerbyTrigger(name);
        trigger.setTableName(tableName);
        trigger.setSchema(this.schema());
        trigger.setDbName(this.schema());
        trigger.setPolicy(policy);
        trigger.setDefinition(definition);
        trigger.setOriginalDefinition(definition);
        trigger.setCreated(true);
        return trigger;
    }

    @Override
    public DBCheck newCheck(String name, String clause) {
        DerbyCheck check = new DerbyCheck(name);
        check.setSchema(this.schema());
        check.setDbName(this.schema());
        check.setClause(clause);
        check.setCreated(true);
        return check;
    }

    @Override
    public DBForeignKey newForeignKey(String name, String column, String refTable,
                                      String refColumn, String deletePolicy) {
        DerbyForeignKey fk = new DerbyForeignKey(name);
        fk.setSchema(this.schema());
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
        DerbyTable table = (DerbyTable) this.newTable(tableName);
        if (comment != null) {
            table.setComment(comment);
        }
        List<DerbyColumn> typed = DbDriverSupport.cast(columns, DerbyColumn.class);
        for (DerbyColumn column : typed) {
            column.setTableName(tableName);
        }
        DBTableCreateParam<DerbyTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(typed));
        param.setIndexes(DBIndexs.of(DbDriverSupport.castAny(indexes, DerbyIndex.class)));
        param.setTriggers(DBTriggers.of(DbDriverSupport.castAny(triggers, DerbyTrigger.class)));
        param.setChecks(DBChecks.of(DbDriverSupport.castAny(checks, DerbyCheck.class)));
        param.setForeignKeys(DBForeignKeys.of(DbDriverSupport.castAny(foreignKeys, DerbyForeignKey.class)));
        return param;
    }

    @Override
    public DBTableAlertParam<?> alertParam(String tableName, List<DBColumn> columns,
                                           List<DBIndex> indexes, List<DBTrigger> triggers,
                                           List<DBCheck> checks, List<DBForeignKey> foreignKeys) {
        DerbyTable table = (DerbyTable) this.newTable(tableName);
        table.setOriginalName(tableName);
        List<DerbyColumn> typed = DbDriverSupport.cast(columns, DerbyColumn.class);
        for (DerbyColumn column : typed) {
            column.setTableName(tableName);
        }
        DBTableAlertParam<DerbyTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(typed));
        param.setIndexes(DBIndexs.of(DbDriverSupport.castAny(indexes, DerbyIndex.class)));
        param.setTriggers(DBTriggers.of(DbDriverSupport.castAny(triggers, DerbyTrigger.class)));
        param.setChecks(DBChecks.of(DbDriverSupport.castAny(checks, DerbyCheck.class)));
        param.setForeignKeys(DBForeignKeys.of(DbDriverSupport.castAny(foreignKeys, DerbyForeignKey.class)));
        DerbyTable probe = new DerbyTable(tableName);
        probe.setSchema(this.schema());
        probe.setDbName(this.schema());
        param.setPrimaryKeys(this.client.selectPrimaryKeys(probe));
        return param;
    }

    @Override
    public String previewCreate(DBTableCreateParam<?> param) {
        return DBTableCreateSqlGenerator.generateSqlSingle(param, DerbyTableCreateSqlGenerator.class);
    }

    @Override
    public String previewAlter(DBTableAlertParam<?> param) {
        return DBTableAlertSqlGenerator.generateSqlSingle(param, DerbyTableAlertSqlGenerator.class);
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
            this.execute("DROP TABLE " + DerbyGeneratorUtil.qualified(this.schema(), tableName));
        } catch (Exception ignored) {
            // 表不存在时忽略
        }
    }

    @Override
    public String quote(String name) {
        return "\"" + name + "\"";
    }

    @Override
    public String castToText(String expr) {
        // Derby 不支持 INTEGER/DECIMAL 直接 CAST 到 VARCHAR，使用 CHAR() 转换；
        // CHAR() 会按列宽补空格，TRIM 去掉填充空格保证文本比较稳定
        return "TRIM(CHAR(" + expr + "))";
    }

    @Override
    public boolean supportsDuplicateIndexRejection() {
        // Derby 允许重复创建同名索引
        return false;
    }

    @Override
    public void close() {
        try {
            if (this.client != null) {
                this.client.close();
            }
        } finally {
            if (this.workDirectory != null && Files.exists(this.workDirectory)) {
                try (Stream<Path> paths = Files.walk(this.workDirectory)) {
                    paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }
}
