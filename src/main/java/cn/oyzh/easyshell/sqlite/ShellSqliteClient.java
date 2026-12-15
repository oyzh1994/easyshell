package cn.oyzh.easyshell.sqlite;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.sqlite.ShellSQLiteExecuteResult;
import cn.oyzh.easyshell.sqlite.object.SQLiteCheck;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumnDefinitionParser;
import cn.oyzh.easyshell.sqlite.object.SQLiteDatabase;
import cn.oyzh.easyshell.sqlite.object.SQLiteForeignKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteDataUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.sql.DBBaseSqlParser;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.util.DBUtil;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteColumnUtil;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * SQLite 数据库客户端。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellSqliteClient implements ShellBaseClient, DBClient {

    public static final String DEFAULT_DB_NAME = "main";

    // ===== 连接与属性 =====

    /**
     * ShellSqliteClient
     *
     * @param shellConnect 参数
     */
    public ShellSqliteClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLITE;
    }

    /**
     * 获取默认数据库名称。
     * <p>SQLite 连接打开的文件库即默认库，名称为 main。</p>
     *
     * @return 默认数据库名称
     */
    public String defaultDatabaseName() {
        return "main";
    }

    /**
     * 解析数据库名称。
     * <p>SQLite 归属库层级且没有模式层级，未指定库名时回退默认库 main。</p>
     *
     * @param dbName 库名称
     * @return 库名称
     */
    public String databaseName(String dbName) {
        return StringUtil.blankToDefault(dbName, this.defaultDatabaseName());
    }

    /**
     * 解析对象归属的库名称。
     * <p>库名优先；库名缺失时兼容旧调用把库名放在模式位置的写法。</p>
     *
     * @param database 库名称
     * @param schema   模式名称（SQLite 无模式层级，仅作旧调用兼容）
     * @return 库名称
     */
    public String databaseName(String database, String schema) {
        String value = StringUtil.blankToDefault(database, "").trim();
        if (value.isEmpty()) {
            value = StringUtil.blankToDefault(schema, "").trim();
        }
        return value.isEmpty() ? this.defaultDatabaseName() : value;
    }

    @Override
    public ShellSqliteConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellSqliteConnManager();
            this.connManager.setConfig(ShellSqliteHelper.connConfig(this.shellConnect));
        }
        return this.connManager;
    }

    @Override
    public Map<String, Object> getProperties() {
        if (this.properties == null) {
            this.properties = new HashMap<>();
        }
        return this.properties;
    }

    @Override
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("Sqlite client close error", ex);
        } finally {
            this.connManager = null;
            this.state.set(ShellConnState.CLOSED);
            ShellClientChecker.remove(this);
            this.removeStateListener(this.stateListener);
            this.stateListenerRegistered = false;
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.connManager.connection();
            return connection != null && !connection.isClosed() && connection.isValid(1);
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public synchronized void start(int timeout) throws Throwable {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        this.registerStateListener();
        this.state.set(ShellConnState.CONNECTING);
        try {
            this.getConnManager().setConnectTimeout(Math.max(1, timeout / 1000));
            Connection connection = this.connection();
            if (connection == null || !connection.isValid(Math.max(1, timeout / 1000))) {
                throw new ShellException("SQLite connection is invalid");
            }
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            IOUtil.close(this.connManager);
            this.connManager = null;
            JulLog.warn("Sqlite client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<SQLiteDatabase> selectDatabases() {
        return List.of(this.database(this.defaultDatabaseName()));
    }

    // 旧实现：database() 只是 database("main") 的便捷重载，已删除，调用方统一走契约方法 database(String)
//    /**
//     * 获取SQLite文件与连接信息。
//     *
//     * @return 数据库信息
//     */
//    public SQLiteDatabase database() {
//        return this.database("main");
//    }

    // 旧实现：databases() 与契约入口 selectDatabases() 完全重复，已并入 selectDatabases()，原文注释保留待清理
//    /**
//     * 查询数据库列表。SQLite 单文件数据库固定返回 main。
//     *
//     * @return 数据库列表
//     */
//    public List<SQLiteDatabase> databases() {
//        return List.of(this.database("main"));
//    }

    @Override
    public SQLiteDatabase database(String dbName) {
        try {
            SQLiteDatabase database = new SQLiteDatabase();
            database.setName(this.databaseName(dbName));
            database.setVersion(this.selectVersion());
            Path file = this.getConnManager().fileConfig().resolveFilePath();
            database.setFilePath(file.toString());
            database.setFileSize(Files.exists(file) ? Files.size(file) : 0L);
            database.setPageSize(this.count(null, null, "PRAGMA page_size"));
            database.setPageCount(this.queryLong(null, null, "PRAGMA page_count"));
            database.setEncoding(this.queryString("PRAGMA encoding"));
            database.setJournalMode(this.queryString("PRAGMA journal_mode"));
            database.setForeignKeys(this.count(null, null, "PRAGMA foreign_keys") == 1);
            database.setSynchronous(this.queryString("PRAGMA synchronous"));
            database.setReadOnly(this.isReadonly());
            return database;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("SQLite does not support dropping databases via a database connection");
    }

    private final ShellConnect shellConnect;

    private ShellSqliteConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =

            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    /**
     * 查询数据库名称列表。SQLite 单文件数据库固定返回 main。
     *
     * @return 数据库名称列表
     */
    public List<String> databaseNames() {
        return List.of("main");
    }

    // ===== 表 =====

    @Override
    public SQLiteTable selectTable(DBTableSelectParam entry) {
        String dbName = this.databaseName(entry.getDbName(), entry.getSchema());
        String sql = """
                SELECT
                    name, type, sql
                FROM
                    %s
                WHERE
                    type = 'table'
                AND
                    name = ? COLLATE NOCASE
                AND
                    name NOT LIKE 'sqlite_%%'
                """.formatted(this.sqliteMaster(dbName));
        SQLiteTable table = null;
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, entry.getTableName());
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        table = new SQLiteTable();
                        table.setDbName(dbName);
                        table.setName(resultSet.getString("name"));
                        table.setType(resultSet.getString("type"));
                        String definition = resultSet.getString("sql");
                        table.setDefinition(definition);
                        String options = definition == null ? "" : definition;
                        int bodyEnd = options.lastIndexOf(')');
                        if (bodyEnd >= 0) {
                            options = options.substring(bodyEnd + 1);
                        }
                        String upperOptions = options.toUpperCase(Locale.ROOT);
                        table.setWithoutRowid(upperOptions.contains("WITHOUT ROWID"));
                        table.setStrict(java.util.regex.Pattern.compile("\\bSTRICT\\b")
                                .matcher(upperOptions).find());
                    }
                }
            }
            if (table != null && entry.isFull()) {
                DBColumnSelectParam columnParam = new DBColumnSelectParam(dbName, dbName, table.getName());
                table.setColumns(this.selectColumns(columnParam));
                table.setConstraints(SQLiteColumnDefinitionParser.tableConstraints(table.getDefinition()));
            }
            return table;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    //    /**
    //     * 查询表列表(简要信息)
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @return 表列表
    //     */
    //    public List<SQLiteTable> selectTablesSimple(String database, String schema) {
    //        String dbName = this.databaseName(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectTables(param);
    //    }

    @Override
    public List<SQLiteTable> selectTables(DBTableSelectParam entry) {
        String dbName = this.databaseName(entry.getDbName(), entry.getSchema());
        String tableName = entry.getTableName();
        String sql = """
                SELECT
                    name, type, sql
                FROM
                    %s
                WHERE
                    type = 'table'
                AND
                    name NOT LIKE 'sqlite_%%'
                """.formatted(this.sqliteMaster(dbName));
        // 表名按参数可选收窄
        if (StringUtil.isNotBlank(tableName)) {
            sql += " AND name = ?";
        }
        sql += " ORDER BY name";
        List<SQLiteTable> tables = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (StringUtil.isNotBlank(tableName)) {
                    statement.setString(1, tableName);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    SQLiteTable table = new SQLiteTable();
                    table.setDbName(dbName);
                    table.setName(resultSet.getString("name"));
                    table.setType(resultSet.getString("type"));
                    String definition = resultSet.getString("sql");
                    table.setDefinition(definition);
                    String options = definition == null ? "" : definition;
                    int bodyEnd = options.lastIndexOf(')');
                    if (bodyEnd >= 0) {
                        options = options.substring(bodyEnd + 1);
                    }
                    String upperOptions = options.toUpperCase(Locale.ROOT);
                    table.setWithoutRowid(upperOptions.contains("WITHOUT ROWID"));
                    table.setStrict(java.util.regex.Pattern.compile("\\bSTRICT\\b")
                            .matcher(upperOptions).find());
                    if (entry.isFull()) {
                        table.setColumns(this.selectColumns(
                                new DBColumnSelectParam(dbName, dbName, table.getName())));
                        table.setConstraints(SQLiteColumnDefinitionParser.tableConstraints(table.getDefinition()));
                    }
                    tables.add(table);
                }
                }
            }
            return tables;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // 旧实现：createTable(SQLiteTable) 与契约入口 createTable(DBTableCreateParam) 作用重复且无调用方，已删除，原文注释保留待清理
//    /**
//     * 创建表。
//     *
//     * @param table 表定义
//     */
//    public void createTable(SQLiteTable table) {
//        this.executeSqlSimple(null, null, SQLiteTableCreateSqlGenerator.createTable(
//                table.getName(), table.getColumns(), table.getConstraints(),
//                table.isWithoutRowid(), table.isStrict()));
//    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, SQLiteTableCreateSqlGenerator.class);
        for (String sql : sqlList) {
            this.executeSqlSimple(null, null, sql);
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, SQLiteTableAlertSqlGenerator.class);
        if (StringUtil.isBlank(sql)) {
            return;
        }
        boolean foreignKeys = this.database(this.defaultDatabaseName()).isForeignKeys();
        this.executeSqlSimple(null, null, "PRAGMA foreign_keys=OFF");
        try {
            this.executeSqlSimple(null, null, sql);
        } finally {
            this.executeSqlSimple(null, null, "PRAGMA foreign_keys=" + (foreignKeys ? "ON" : "OFF"));
        }
    }

    @Override
    public void renameTable(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldName = entry.getName();
        String newName = entry.getNewName();
        String dbName = this.databaseName(database, schema);
        this.requireExistingObject(dbName, oldName, "table");
        this.requireAvailableName(dbName, newName, oldName);
        String renameSql = "ALTER TABLE " + SQLiteGeneratorUtil.qualified(dbName, oldName)
                + " RENAME TO " + SQLiteGeneratorUtil.quote(newName);
        try {
            this.executeSqlSimple(dbName, null, renameSql);
        } catch (ShellException ex) {
            // SQLite 重命名会重新解析全部视图与触发器，存在失效对象时需临时卸载再恢复
            if (!this.isBrokenSchemaRenameError(ex)) {
                throw ex;
            }
            this.renameTableWithBrokenSchema(dbName, oldName, newName, renameSql, ex);
        }
    }

    @Override
    public String cloneTable(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String sourceName = entry.getName();
        String targetName = entry.getNewName();
        boolean includeRecords = entry.isIncludeRecord();
        String dbName = this.databaseName(database, schema);
        SQLiteTable source = this.selectTable(this.tableParam(dbName, null, sourceName));
        if (source == null) {
            throw new IllegalArgumentException("SQLite table does not exist: " + sourceName);
        }
        if (StringUtil.isBlank(targetName)) {
            throw new IllegalArgumentException("SQLite table name is empty");
        }
        if (this.selectTable(this.tableParam(dbName, null, targetName)) != null
                || this.selectView(this.viewParam(dbName, null, targetName)) != null) {
            throw new IllegalArgumentException("SQLite object already exists: " + targetName);
        }
        String definition = SQLiteGeneratorUtil.replaceCreateObjectName(
                source.getDefinition(), targetName);
        StringBuilder script = new StringBuilder("BEGIN;\n").append(definition).append(";\n");
        if (includeRecords) {
            List<String> columns = this.selectColumns(new DBColumnSelectParam(dbName, null, sourceName)).stream()
                    .filter(column -> !column.isGenerated())
                    .map(column -> SQLiteGeneratorUtil.quote(column.getName()))
                    .toList();
            if (!columns.isEmpty()) {
                String columnSql = String.join(", ", columns);
                script.append("INSERT INTO ").append(SQLiteGeneratorUtil.quote(targetName))
                        .append(" (").append(columnSql).append(") SELECT ")
                        .append(columnSql).append(" FROM ")
                        .append(SQLiteGeneratorUtil.quote(sourceName)).append(";\n");
            }
        }
        for (SQLiteIndex index : this.selectIndexes(this.indexesParam(dbName, null, sourceName))) {
            if (StringUtil.isBlank(index.getDefinition())) {
                continue;
            }
            String cloneName = index.getName() + DBUtil.genCloneName();
            String indexSql = SQLiteGeneratorUtil.replaceCreateObjectName(
                    index.getDefinition(), cloneName);
            indexSql = SQLiteGeneratorUtil.replaceTableReference(
                    indexSql, sourceName, targetName);
            script.append(indexSql).append(";\n");
        }
        script.append("COMMIT;");
        this.executeScript(dbName, script.toString());
        return targetName;
    }

    @Override
    public void clearTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        String dbName = this.databaseName(database, schema);
        this.requireExistingObject(dbName, tableName, "table");
        this.executeSqlSimple(dbName, null,
                "DELETE FROM " + SQLiteGeneratorUtil.qualified(dbName, tableName));
    }

    @Override
    public void truncateTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        String dbName = this.databaseName(database, schema);
        this.requireExistingObject(dbName, tableName, "table");
        String script = "BEGIN;\nDELETE FROM "
                + SQLiteGeneratorUtil.qualified(dbName, tableName) + ";\n";
        if (this.hasInternalTable(dbName, "sqlite_sequence")) {
            script += "DELETE FROM " + SQLiteGeneratorUtil.qualified(dbName, "sqlite_sequence")
                    + " WHERE name = " + SQLiteGeneratorUtil.literal(tableName) + ";\n";
        }
        script += "COMMIT;";
        this.executeSqlSimple(dbName, null, script);
    }

    @Override
    public void dropTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        String dbName = this.databaseName(database, schema);
        this.requireExistingObject(dbName, tableName, "table");
        this.executeSqlSimple(dbName, null,
                "DROP TABLE " + SQLiteGeneratorUtil.qualified(dbName, tableName));
    }

    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        return this.showCreate(this.databaseName(database, schema), tableName);
    }

    @Override
    public int tableSize(String database, String schema) {
        String dbName = this.databaseName(database, schema);
        String sql = "SELECT COUNT(*) FROM " + this.sqliteMaster(dbName)
                + " WHERE type = 'table' AND name NOT LIKE 'sqlite_%'";
        return this.count(database, null, sql);
    }

    // ===== 视图 =====

    //        /**
    //     * 查询指定视图(简要信息)
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @param viewName 视图名称
    //     * @return 视图定义
    //     */
    //    public SQLiteView selectViewSimple(String database, String schema, String viewName) {
    //        String dbName = this.databaseName(database, schema);
    //        DBViewSelectParam param = new DBViewSelectParam(dbName, null, viewName);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectView(param);
    //    }

    @Override
    public SQLiteView selectView(DBViewSelectParam entry) {
        String dbName = this.databaseName(entry.getDbName(), entry.getSchema());
        String sql = """
                SELECT
                    name, sql
                FROM
                    %s
                WHERE
                    type = 'view'
                AND
                    name = ? COLLATE NOCASE
                AND
                    name NOT LIKE 'sqlite_%%'
                """.formatted(this.sqliteMaster(dbName));
        SQLiteView view = null;
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, entry.getViewName());
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        view = new SQLiteView();
                        view.setDbName(dbName);
                        view.setName(resultSet.getString("name"));
                        view.setDefinition(SQLiteViewCreateSqlGenerator.viewDefinition(resultSet.getString("sql")));
                    }
                }
            }
            if (view != null && entry.isFull()) {
                this.loadViewColumns(view, dbName);
            }
            return view;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 加载视图字段。视图依赖的表不存在时仍保留视图定义，供设计器修正 SQL。
     *
     * @param view   视图
     * @param dbName 库名称
     */
    private void loadViewColumns(SQLiteView view, String dbName) {
        try {
            view.setColumns(this.selectColumns(
                    new DBColumnSelectParam(dbName, dbName, view.getName())));
        } catch (Exception ex) {
            JulLog.warn("Load sqlite columns for view [{}] failed: {}", view.getName(), ex.getMessage());
        }
    }

    //
    //        /**
    //     * 查询视图列表(简要信息)
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @return 视图列表
    //     */
    //    public List<SQLiteView> selectViewsSimple(String database, String schema) {
    //        String dbName = this.databaseName(database, schema);
    //        DBViewSelectParam param = new DBViewSelectParam(dbName, null, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectViews(param);
    //    }

    @Override
    public List<SQLiteView> selectViews(DBViewSelectParam entry) {
        String dbName = this.databaseName(entry.getDbName(), entry.getSchema());
        String viewName = entry.getViewName();
        String sql = """
                SELECT
                    name, sql
                FROM
                    %s
                WHERE
                    type = 'view'
                AND
                    name NOT LIKE 'sqlite_%%'
                """.formatted(this.sqliteMaster(dbName));
        // 视图名按参数可选收窄
        if (StringUtil.isNotBlank(viewName)) {
            sql += " AND name = ?";
        }
        sql += " ORDER BY name";
        List<SQLiteView> views = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (StringUtil.isNotBlank(viewName)) {
                    statement.setString(1, viewName);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        SQLiteView view = new SQLiteView();
                        view.setDbName(dbName);
                        view.setName(resultSet.getString("name"));
                        view.setDefinition(SQLiteViewCreateSqlGenerator.viewDefinition(resultSet.getString("sql")));
                        if (entry.isFull()) {
                            this.loadViewColumns(view, dbName);
                        }
                        views.add(view);
                    }
                }
            }
            return views;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<SQLiteColumn> viewColumns(DBColumnSelectParam param) {
        String dbName = this.databaseName(param.getDbName(), param.getSchema());
        return this.selectColumns(new DBColumnSelectParam(dbName, dbName, param.getTableName()));
    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 查询视图字段
    //     *
    //     * @param dbName   库名称
    //     * @param viewName 视图名称
    //     * @return 字段列表
    //     */
    //    @Override
    //    public List<SQLiteColumn> viewColumns(String dbName, String viewName) {
    //        return this.viewColumns(dbName, null, viewName);
    //    }

    /**
     * 查询默认库中的对象定义。
     *
     * @param objectName 对象名称
     * @return SQL定义
     */
    public String showCreate(String objectName) {
        return this.showCreate(null, objectName);
    }

    /**
     * 查询对象定义。
     *
     * @param database   库名称
     * @param objectName 对象名称
     * @return SQL定义
     */
    public String showCreate(String database, String objectName) {
        String dbName = this.databaseName(database);
        try {
            Connection connection = this.connection();
            try (java.sql.PreparedStatement statement = connection.prepareStatement(
                    "SELECT sql FROM " + this.sqliteMaster(dbName) + " WHERE name = ?")) {
                statement.setString(1, objectName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? resultSet.getString(1) : null;
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 查询默认库中的记录数量。
     *
     * @param objectName 对象名称
     * @return 数量
     */
    public long selectRowCount(String objectName) {
        return this.selectRowCount(null, null, objectName, null);
    }

    /**
     * 查询默认库中的记录数量。
     *
     * @param objectName 对象名称
     * @param filter     过滤条件
     * @return 数量
     */
    public long selectRowCount(String objectName, String filter) {
        return this.selectRowCount(null, null, objectName, filter);
    }

    /**
     * 查询记录数量。
     *
     * @param database   库名称
     * @param schema     模式名称（SQLite 无模式层级，仅作旧调用兼容）
     * @param objectName 对象名称
     * @param filter     过滤条件
     * @return 数量
     */
    public long selectRowCount(String database, String schema, String objectName, String filter) {
        String dbName = this.databaseName(database, schema);
        return this.queryLong(null, null, "SELECT COUNT(*) FROM "
                + SQLiteGeneratorUtil.qualified(dbName, objectName) + whereSql(filter));
    }

    /**
     * whereSql
     *
     * @param filter 过滤条件
     * @return SQL
     */
    private static String whereSql(String filter) {
        return StringUtil.isBlank(filter) ? "" : " WHERE (" + filter.trim() + ")";
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<SQLiteRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        DBRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey> selectParam =
                (DBRecordSelectParam<SQLiteColumn, SQLiteRecordPrimaryKey>) param;
        selectParam.setColumns(this.viewColumns(new DBColumnSelectParam(param.getDbName(), null, param.getTableName())));
        selectParam.setReadonly(true);
        return this.selectRecords(selectParam);
    }

    @Override
    public boolean existView(DBView object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String viewName = object.getName();
        String dbName = this.databaseName(database, schema);
        return this.objectNames(dbName, "view").stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, viewName));
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.executeSqlSimple(null, null, DBViewCreateSqlGenerator.generateSqlSingle(param, SQLiteViewCreateSqlGenerator.class));
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        String name = StringUtil.blankToDefault(param.getView().originalName(), param.getView().getName());
        String dbName = this.databaseName(param.getView().getDbName(), param.getView().getSchema());
        SQLiteView existing = this.selectView(this.viewParam(dbName, null, name));
        String restoreDefinition = existing == null
                ? param.getView().originalDefinition() : existing.getDefinition();
        String script = "BEGIN;\n" + DBViewAlertSqlGenerator.generateSqlSingle(param, SQLiteViewAlertSqlGenerator.class) + "\nCOMMIT;";
        try {
            this.executeScript(dbName, script);
        } catch (Exception ex) {
            try {
                this.executeSqlSimple(dbName, null, "ROLLBACK");
            } catch (Exception ignored) {
                // 事务可能已随失败语句结束
            }
            if (StringUtil.isNotBlank(restoreDefinition)
                    && this.selectView(this.viewParam(dbName, null, name)) == null) {
                try {
                    this.executeSqlSimple(dbName, null,
                            SQLiteViewCreateSqlGenerator.createView(name, restoreDefinition));
                } catch (Exception restoreEx) {
                    ex.addSuppressed(restoreEx);
                }
            }
            throw ex instanceof ShellException shell ? shell : new ShellException(ex);
        }
    }

    @Override
    public void renameView(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldName = entry.getName();
        String newName = entry.getNewName();
        String dbName = this.databaseName(database, schema);
        SQLiteView source = this.selectView(this.viewParam(dbName, null, oldName));
        if (source == null) {
            throw new IllegalArgumentException("SQLite view does not exist: " + oldName);
        }
        if (!StringUtil.equalsIgnoreCase(oldName, newName)
                && this.selectView(this.viewParam(dbName, null, newName)) != null) {
            throw new IllegalArgumentException("SQLite view already exists: " + newName);
        }
        if (StringUtil.equals(oldName, newName)) {
            return;
        }
        Map<String, String> dependentViews = this.dependentViews(dbName, oldName);
        dependentViews.remove(oldName);
        // 被重命名视图自身的触发器同样需要卸载与恢复
        Set<String> viewNames = new LinkedHashSet<>();
        viewNames.add(oldName);
        viewNames.addAll(dependentViews.keySet());
        Map<String, String> triggers = this.viewTriggers(dbName, viewNames);
        StringBuilder script = new StringBuilder("BEGIN;\n");
        dependentViews.keySet().forEach(name -> script.append("DROP VIEW IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        triggers.keySet().forEach(name -> script.append("DROP TRIGGER IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        script.append("DROP VIEW IF EXISTS ").append(SQLiteGeneratorUtil.quote(oldName)).append(";\n");
        script.append(SQLiteViewCreateSqlGenerator.createView(newName, source.getDefinition())).append('\n');
        dependentViews.forEach((name, definition) -> script.append(
                SQLiteGeneratorUtil.replaceTableReference(
                        definition, oldName, newName)).append(";\n"));
        triggers.forEach((name, definition) -> script.append(
                SQLiteGeneratorUtil.replaceTableReference(
                        definition, oldName, newName)).append(";\n"));
        script.append("COMMIT;");
        this.executeScript(dbName, script.toString());
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        String dbName = this.databaseName(database, schema);
        SQLiteView source = this.selectView(this.viewParam(dbName, null, viewName));
        if (source == null) {
            throw new IllegalArgumentException("SQLite view does not exist: " + viewName);
        }
        if (this.selectView(this.viewParam(dbName, null, newViewName)) != null) {
            throw new IllegalArgumentException("SQLite view already exists: " + newViewName);
        }
        this.executeSqlSimple(dbName, null,
                SQLiteViewCreateSqlGenerator.createView(newViewName, source.getDefinition()));
    }

    @Override
    public void dropView(DBView view) {
        String dbName = this.databaseName(view.getDbName(), view.getSchema());
        this.requireExistingObject(dbName, view.getName(), "view");
        this.executeSqlSimple(dbName, null,
                "DROP VIEW " + SQLiteGeneratorUtil.qualified(dbName, view.getName()));
    }

    @Override
    public String showCreateView(DBView view) {
        String database = view.getDbName();
        String schema = view.getSchema();
        String viewName = view.getName();
        return this.showCreate(this.databaseName(database, schema), viewName);
    }

    @Override
    public int viewSize(String database, String schema) {
        String dbName = this.databaseName(database, schema);
        String sql = "SELECT COUNT(*) FROM " + this.sqliteMaster(dbName)
                + " WHERE type = 'view' AND name NOT LIKE 'sqlite_%'";
        return this.count(database, null, sql);
    }

    // ===== 字段 =====

    @Override
    public List<SQLiteColumn> selectColumns(DBColumnSelectParam param) {
        String dbName = this.databaseName(param.getDbName(), param.getSchema());
        String objectName = param.getTableName();
        String sql = "PRAGMA " + ShellSqliteHelper.quote(dbName)
                + ".table_xinfo(" + ShellSqliteHelper.quote(objectName) + ")";
        List<SQLiteColumn> columns = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                while (resultSet.next()) {
                    SQLiteColumn column = new SQLiteColumn();
                    column.setName(resultSet.getString("name"));
                    column.setDbName(dbName);
                    column.setTableName(objectName);
                    // table_xinfo 的 cid 是 0 基序号，记录页/设计页统一用 1 基 position。
                    column.setPosition(resultSet.getInt("cid") + 1);
                    //String type = resultSet.getString("type");
                    //column.setType(ShellSqliteColumnUtil.normalizeJdbcType(type));
                    column.setType(resultSet.getString("type"));
                    column.setSize(ShellSqliteColumnUtil.parseSize(column.getType()));
                    column.setNullable(resultSet.getInt("notnull") == 0);
                    column.setDefaultValue(resultSet.getString("dflt_value"));
                    column.setPrimaryKey(resultSet.getInt("pk") > 0);
                    int hidden = resultSet.getInt("hidden");
                    column.setHidden(hidden > 0);
                    columns.add(column);
                }
            }
            SQLiteColumnDefinitionParser.enrich(columns, this.showCreate(dbName, objectName));
            return columns;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 约束与键 =====

    //    /**
    //     * 查询触发器集合
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 触发器集合
    //     */
    //    public SQLiteTriggers selectTriggerList(String dbName, String tableName) {
    //        return new SQLiteTriggers(this.selectTriggers(dbName, tableName));
    //    }

    @Override
    public List<SQLiteCheck> selectChecks(DBCheckSelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String dbName = this.databaseName(database, schema);
        String checkName = param.getCheckName();
        String tableName = param.getTableName();
        DBObjects<SQLiteCheck> checks = new DBObjects<>();
        // SQLite 的检查约束需要从建表语句解析：表名为空时遍历作用域下所有表
        if (StringUtil.isBlank(tableName)) {
            for (DBTable table : this.<DBTable>selectTablesSimple(database, schema)) {
                checks.addAll(this.selectChecks(new DBCheckSelectParam(database, schema, table.getName())));
            }
        } else {
            for (SQLiteCheck check : SQLiteColumnDefinitionParser.checks(this.showCreate(tableName))) {
                check.setDbName(dbName);
                check.setTableName(tableName);
                checks.add(check);
            }
        }
        if (StringUtil.isNotBlank(checkName)) {
            return checks.stream()
                    .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), checkName))
                    .toList();
        }
        return checks;
    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 查询检查约束列表
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 检查约束列表
    //     */
    //    public List<SQLiteCheck> selectChecks(String dbName, String tableName) {
    //        return this.selectChecks(dbName, null, tableName);
    //    }

    //    /**
    //     * 查询检查约束集合
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 检查约束集合
    //     */
    //    public SQLiteChecks selectCheckList(String dbName, String tableName) {
    //        return new SQLiteChecks(this.selectChecks(dbName, tableName));
    //    }

    @Override
    public List<SQLiteForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String tableName = param.getTableName();
        String dbName = this.databaseName(database, schema);
        DBObjects<SQLiteForeignKey> foreignKeys = new DBObjects<>();
        // SQLite 的外键需要从建表语句解析：表名为空时遍历作用域下所有表
        if (StringUtil.isBlank(tableName)) {
            for (DBTable table : this.<DBTable>selectTablesSimple(database, schema)) {
                foreignKeys.addAll(this.selectForeignKeys(
                        new DBForeignKeySelectParam(database, schema, table.getName())));
            }
            return foreignKeys;
        }
        for (SQLiteForeignKey foreignKey : SQLiteColumnDefinitionParser.foreignKeys(this.showCreate(tableName))) {
            foreignKey.setDbName(dbName);
            foreignKey.setTableName(tableName);
            foreignKeys.add(foreignKey);
        }
        return foreignKeys;
    }

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        String dbName = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        return this.selectColumns(new DBColumnSelectParam(dbName, schema, tableName)).stream()
                .filter(SQLiteColumn::isPrimaryKey)
                .map(SQLiteColumn::getName)
                .toList();
    }

    // ===== 索引 =====

    //    /**
    //     * 查询索引列表
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @param tableName 表名称
    //     * @return 索引列表
    //     */
    //    public List<SQLiteIndex> selectIndexes(String database, String schema, String tableName) {
    //        String dbName = this.databaseName(database, schema);
    //        return this.loadIndexes().stream()
    //                .filter(item -> StringUtil.equalsIgnoreCase(item.getTableName(), tableName))
    //                .sorted(Comparator.comparing(SQLiteIndex::getName,
    //                        String.CASE_INSENSITIVE_ORDER))
    //                .toList();
    //    }

    //    /**
    //     * 查询索引列表
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 索引列表
    //     */
    //    public List<SQLiteIndex> indexes(String dbName, String tableName) {
    //        return this.selectIndexes(dbName, tableName);
    //    }
    //
    //    /**
    //     * 查询索引列表（数据库级别，包含所属表名称）
    //     *
    //     * @param param 查询参数，包含数据库名称与索引名称
    //     * @return 索引列表
    //     */
    //    public List<SQLiteIndex> selectIndexes(String database, String schema) {
    //        String dbName = this.databaseName(database, schema);
    //        return this.selectIndexes(this.indexesParam(dbName));
    //    }

    @Override
    public List<SQLiteIndex> selectIndexes(DBIndexSelectParam param) {
        // SQLite 为单文件数据库，直接在当前连接上查询
        String indexName = param.getIndexName();
        String tableName = param.getTableName();
        return this.loadIndexes().stream()
                .filter(item -> StringUtil.isBlank(tableName)
                        || StringUtil.equalsIgnoreCase(item.getTableName(), tableName))
                .filter(item -> StringUtil.isBlank(indexName)
                        || StringUtil.equalsIgnoreCase(item.getName(), indexName))
                .sorted(Comparator.comparing(SQLiteIndex::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * 是否自动创建的索引（由主键、唯一约束生成，不可单独删除）
     *
     * @param indexName 索引名称
     * @return 是否自动索引
     */
    private boolean isAutoIndex(String indexName) {
        return indexName != null && indexName.startsWith("sqlite_autoindex");
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String indexName = object.getName();
        String dbName = this.databaseName(database, schema);
        return ShellIndexHelper.stripTerminator(this.showCreate(indexName));
    }

    /**
     * 查询索引的创建语句
     *
     * @param index 索引
     * @return 创建语句
     */
    public String showCreateIndex(DBIndex index) {
        String database = index.getDbName();
        String schema = index.getSchema();
        String indexName = index.getName();
        return this.showCreate(this.databaseName(database, schema), indexName);
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        this.executeSqlSimple(null, null, String.join(";\n", sqlList));
    }

    // ===== 触发器 =====

    //    /**
    //     * 查询索引集合
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 索引集合
    //     */
    //    public SQLiteIndexes selectIndexList(String dbName, String tableName) {
    //        return new SQLiteIndexes(this.selectIndexes(dbName, tableName));
    //    }

    //    @Override
    //    public List<SQLiteTrigger> selectTriggers(String database, String schema, String tableName) {
    //        String dbName = this.databaseName(database, schema);
    //        DBTriggerSelectParam param = new DBTriggerSelectParam(dbName, null, null);
    //        param.setFull(true);
    //        param.setDbName(dbName);
    //        param.setTableName(tableName);
    //        return this.selectTriggers(param);
    //    }

    @Override
    public List<SQLiteTrigger> selectTriggers(DBTriggerSelectParam param) {
        DBObjects<SQLiteTrigger> triggers = new DBObjects<>();
        String dbName = this.databaseName(param.getDbName(), param.getSchema());
        for (SQLiteTrigger trigger : this.loadTriggers(dbName)) {
            if (StringUtil.isNotBlank(param.getTableName())
                    && !StringUtil.equalsIgnoreCase(trigger.getTableName(), param.getTableName())) {
                continue;
            }
            if (StringUtil.isNotBlank(param.getTriggerName())
                    && !StringUtil.equalsIgnoreCase(trigger.getName(), param.getTriggerName())) {
                continue;
            }
            if (!param.isFull()) {
                trigger.setDefinition(null);
                trigger.setOriginalDefinition(null);
                trigger.setCreateDefinition(null);
            }
            triggers.add(trigger);
        }
        return triggers;
    }

    /**
     * 判断索引是否存在
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 是否存在
     */
    /*
    public boolean existIndex(String database, String schema, String indexName) {
        String dbName = this.databaseName(database, schema);
        return this.loadIndexes().stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), indexName));
    }
    */

    //    /**
    //     * 删除索引
    //     *
    //     * @param database  库名称
    //     * @param schema    模式名称
    //     * @param indexName 索引名称
    //     * @param tableName 表名称
    //     */
    //    public void dropIndex(String database, String schema, String indexName, String tableName) {
    //        String dbName = this.databaseName(database, schema);
    //        String sql = "DROP INDEX " + DBUtil.wrap(indexName, this.getDialect());
    //        this.executeIndexSql(dbName, null, List.of(sql));
    //    }
    //
    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 删除索引
    //     *
    //     * @param dbName    数据库名称
    //     * @param indexName 索引名称
    //     * @param tableName 表名称
    //     */
    //    @Override
    //    public void dropIndex(String database, String schema, String indexName) {
    //        String dbName = this.databaseName(database, schema);
    //        String sql = "DROP INDEX " + DBUtil.wrap(indexName, this.getDialect());
    //        this.executeIndexSql(dbName, null, List.of(sql));
    //    }

    @Override
    public boolean existTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        String scope = this.databaseName(database, schema);
        return !this.selectTriggers(new DBTriggerSelectParam(scope, scope, triggerName)).isEmpty();
    }

    /**
     * 删除触发器
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @param tableName   所属表名称
     */
    // 已停用：零散参数不可控，删除触发器统一使用 dropTrigger(DBTrigger)
    //    public void dropTrigger(String database, String schema, String triggerName, String tableName) {
    //        String scope = this.databaseName(database, schema);
    //        String sql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(triggerName, this.getDialect());
    //        this.executeTriggerSql(scope, null, List.of(sql));
    //    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        String scope = this.databaseName(trigger.getDbName(), trigger.getSchema());
        String sql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(trigger.getName(), this.getDialect());
        this.executeTriggerSql(scope, null, List.of(sql));
    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        return this.showCreate(this.databaseName(database, schema), triggerName);
    }

    // ===== 序列 =====

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        // 该方言不提供序列修改能力
    }

    // ===== 例程（函数/过程） =====

    @Override
    public SQLiteFunction selectFunction(DBFunctionSelectParam entry) {
        return this.<SQLiteFunction>selectFunctionsSimple(entry.getDbName(), entry.getSchema()).stream()
                .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), entry.getFunctionName()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 查询当前连接可用的排序规则。
     *
     * @return 排序规则名称
     */
    public List<String> selectCollations() {
        List<String> collations = new ArrayList<>();
        for (String name : new String[]{"BINARY", "NOCASE", "RTRIM"}) {
            if (!collations.contains(name)) {
                collations.add(name);
            }
        }
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("PRAGMA collation_list")) {
                ResultSetMetaData metadata = resultSet.getMetaData();
                int nameIndex = findColumn(metadata, "name");
                if (nameIndex < 0) {
                    return collations;
                }
                while (resultSet.next()) {
                    String name = resultSet.getString(nameIndex);
                    if (StringUtil.isNotBlank(name)
                            && collations.stream().noneMatch(item -> StringUtil.equalsIgnoreCase(item, name))) {
                        collations.add(name);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("sqlite collation_list is unavailable", ex);
        }
        return collations;
    }

    /**
     * findColumn
     *
     * @param metadata 参数
     * @param label 参数
     * @return 结果
     */
    private static int findColumn(ResultSetMetaData metadata, String label) throws SQLException {
        for (int index = 1; index <= metadata.getColumnCount(); index++) {
            if (label.equalsIgnoreCase(metadata.getColumnLabel(index))) {
                return index;
            }
        }
        return -1;
    }

    /**
     * 查询 sqlite_master 中指定类型的对象名称。
     *
     * @param types 对象类型
     * @param dbName 数据库名称
     * @return 对象名称列表
     */
    private List<String> objectNames(String dbName, String... types) {
        List<String> names = new ArrayList<>();
        if (types == null || ArrayUtil.isEmpty(types)) {
            return names;
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(types.length, "?"));
        String sql = "SELECT name FROM " + this.sqliteMaster(dbName) + " WHERE type IN ("
                + placeholders + ") AND name NOT LIKE 'sqlite_%' ORDER BY type, name";
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (int index = 0; index < types.length; index++) {
                    statement.setString(index + 1, types[index]);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        names.add(resultSet.getString("name"));
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return names;
    }

    /**
     * 加载索引对象。
     *
     * @return 索引列表
     */
    private List<SQLiteIndex> loadIndexes() {
        List<SQLiteIndex> indexes = new ArrayList<>();
        String sql = "SELECT name, tbl_name, sql FROM sqlite_master"
                + " WHERE type = 'index' AND name NOT LIKE 'sqlite_%' ORDER BY name";
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                while (resultSet.next()) {
                    String indexName = resultSet.getString("name");
                    if (this.isAutoIndex(indexName)) {
                        continue;
                    }
                    SQLiteIndex index = new SQLiteIndex(indexName);
                    index.setTableName(resultSet.getString("tbl_name"));
                    index.setDefinition(resultSet.getString("sql"));
                    indexes.add(index);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return indexes;
    }

    /**
     * 加载触发器对象。
     *
     * @param dbName 库名称
     * @return 触发器列表
     */
    private List<SQLiteTrigger> loadTriggers(String dbName) {
        List<SQLiteTrigger> triggers = new ArrayList<>();
        String sql = "SELECT name, tbl_name, sql FROM " + this.sqliteMaster(dbName)
                + " WHERE type = 'trigger' AND name NOT LIKE 'sqlite_%' ORDER BY name";
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                while (resultSet.next()) {
                    triggers.add(SQLiteTrigger.of(resultSet.getString("name"),
                            resultSet.getString("tbl_name"), resultSet.getString("sql")));
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return triggers;
    }

    @Override
    public List<SQLiteFunction> selectFunctions(DBFunctionSelectParam entry) {
        List<SQLiteFunction> functions = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement("PRAGMA function_list");
                 ResultSet resultSet = statement.executeQuery()) {
                ResultSetMetaData metadata = resultSet.getMetaData();
                int nameIndex = findColumn(metadata, "name");
                int argumentIndex = findColumn(metadata, "narg");
                int flagsIndex = findColumn(metadata, "flags");
                int deterministicIndex = findColumn(metadata, "deterministic");
                int directOnlyIndex = findColumn(metadata, "direct_only");
                int finalIndex = findColumn(metadata, "final");
                while (resultSet.next()) {
                    SQLiteFunction function = new SQLiteFunction();
                    function.setDbName(this.databaseName(entry.getDbName(), entry.getSchema()));
                    function.setKind(SQLiteFunction.KIND_BUILTIN);
                    function.setName(resultSet.getString(nameIndex));
                    function.setArgumentCount(argumentIndex > 0 ? resultSet.getInt(argumentIndex) : -1);
                    int flags = flagsIndex > 0 ? resultSet.getInt(flagsIndex) : 0;
                    function.setDeterministic(deterministicIndex > 0
                            ? resultSet.getBoolean(deterministicIndex)
                            : (flags & 0x00000800) != 0);
                    function.setDirectOnly(directOnlyIndex > 0
                            ? resultSet.getBoolean(directOnlyIndex)
                            : (flags & 0x00080000) != 0);
                    function.setFinalFunction(finalIndex > 0 && resultSet.getBoolean(finalIndex));
                    functions.add(function);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("sqlite function_list is unavailable", ex);
        }
        // 函数名按参数可选收窄
        String functionName = entry.getFunctionName();
        if (StringUtil.isNotBlank(functionName)) {
            functions = functions.stream()
                    .filter(function -> StringUtil.equalsIgnoreCase(function.getName(), functionName))
                    .toList();
        }
        // 公共信息页从 full 对象读取定义与建对象语句，这里按 SQLite 的模型补齐
        if (entry.isFull()) {
            for (SQLiteFunction function : functions) {
                function.setDefinition(StringUtil.blankToDefault(function.getExpression(), function.getDefinition()));
                if (!SQLiteFunction.KIND_BUILTIN.equals(function.getKind())) {
                    function.setCreateDefinition(SQLiteFunctionCreateSqlGenerator.createFunction(function));
                }
            }
        }
        return functions;
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        SQLiteFunction.validate((SQLiteFunction) param.getFunction());
        this.executeSqlSimple(null, null, DBFunctionCreateSqlGenerator.generateSqlSingle(param, SQLiteFunctionCreateSqlGenerator.class));
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        SQLiteFunction.validate((SQLiteFunction) param.getFunction());
        this.executeSqlSimple(null, null, DBFunctionAlertSqlGenerator.generateSqlSingle(param, SQLiteFunctionAlertSqlGenerator.class));
    }

    /**
     * 修改表。SQLite 无完整 ALTER 支持，采用重建表再保留数据、索引、触发器与依赖视图的方式。
     *
     * @param database     库名称
     * @param schema       模式名称（SQLite 无模式层级，仅作旧调用兼容）
     * @param originalName 原表名
     * @param table        新表定义
     */
    public void updateTable(String database, String schema, String originalName, SQLiteTable table) {
        this.updateTable(database, schema, originalName, table,
                List.of(), List.of(), List.of(), List.of());
    }

    /**
     * 修改表，并在同一事务内完成索引/触发器的删除与重建。
     * 将 DROP 旧对象、重建表、重建未变更对象、CREATE 变更对象放进一个脚本事务，
     * 任一步失败整批回滚，避免先 DROP 后 CREATE 失败导致索引/触发器永久丢失。
     *
     * @param database         库名称
     * @param schema           模式名称（SQLite 无模式层级，仅作旧调用兼容）
     * @param originalName     原表名
     * @param table            新表定义
     * @param dropIndexNames   需要删除的旧索引名（被删除或定义变更的索引）
     * @param createIndexSql   需要创建的索引 SQL（新建或定义变更的索引）
     * @param dropTriggerNames 需要删除的旧触发器名
     * @param createTriggerSql 需要创建的触发器 SQL
     */
    public void updateTable(String database, String schema, String originalName, SQLiteTable table,
                            List<String> dropIndexNames, List<String> createIndexSql,
                            List<String> dropTriggerNames, List<String> createTriggerSql) {
        String dbName = this.databaseName(database, schema);
        if (StringUtil.isBlank(originalName)) {
            this.createTable(new DBTableCreateParam<>(table));
            if (!createIndexSql.isEmpty()) {
                this.executeIndexSql(dbName, null, createIndexSql);
            }
            if (!createTriggerSql.isEmpty()) {
                this.executeTriggerSql(dbName, null, createTriggerSql);
            }
            return;
        }
        SQLiteTable source = this.selectTable(this.tableParam(dbName, null, originalName));
        if (source == null) {
            throw new IllegalArgumentException("SQLite table does not exist: " + originalName);
        }
        List<SQLiteColumn> sourceColumns = this.selectColumns(new DBColumnSelectParam(dbName, null, originalName));
        Map<String, String> views = this.dependentViews(dbName, originalName);
        List<SQLiteIndex> indexes = this.selectIndexes(this.indexesParam(dbName, null, originalName));
        Collection<SQLiteTrigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(dbName, null, originalName));
        // 重命名临时表时 SQLite 会重新解析全部视图与触发器，库中失效对象会阻断修改；
        // 临时卸载与本表无关的对象，待重建完成后按原定义恢复并同步改写表名引用。
        Map<String, String> otherViews = this.dependentViews(dbName, null).entrySet().stream()
                .filter(entry -> !views.containsKey(entry.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (left, right) -> left, LinkedHashMap::new));
        Map<String, String> otherTriggers = new LinkedHashMap<>();
        for (SQLiteTrigger trigger : this.loadTriggers(dbName)) {
            if (StringUtil.equalsIgnoreCase(trigger.getTableName(), originalName)) {
                continue;
            }
            if (StringUtil.isNotBlank(trigger.getCreateDefinition())) {
                otherTriggers.put(trigger.getName(), trigger.getCreateDefinition());
            }
        }

        String temporaryName = "__easyshell_new_" + UUID.randomUUID().toString().replace("-", "");
        String createTemporary = SQLiteTableCreateSqlGenerator.createTable(
                temporaryName, table.getColumns(), table.getConstraints(),
                table.isWithoutRowid(), table.isStrict());
        List<String> copyTargetColumns = new ArrayList<>();
        List<String> copySourceColumns = new ArrayList<>();
        for (SQLiteColumn column : table.getColumns()) {
            // 改名后立即删除的字段仍会随 deleteItems 传入，建表定义已过滤，拷贝列表也需同步过滤
            if (column == null || column.isDeleted() || column.isGenerated()) {
                continue;
            }
            String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
            boolean matched = sourceColumns.stream()
                    .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), sourceName));
            if (!matched) {
                continue;
            }
            copyTargetColumns.add(SQLiteGeneratorUtil.quote(column.getName()));
            copySourceColumns.add(SQLiteGeneratorUtil.quote(sourceName));
        }
        StringBuilder script = new StringBuilder("BEGIN;\n");
        otherTriggers.keySet().forEach(name -> script.append("DROP TRIGGER IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        otherViews.keySet().forEach(name -> script.append("DROP VIEW IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        for (String name : dropIndexNames) {
            if (StringUtil.isNotBlank(name)) {
                script.append("DROP INDEX IF EXISTS ")
                        .append(SQLiteGeneratorUtil.qualified(dbName, name)).append(";\n");
            }
        }
        for (String name : dropTriggerNames) {
            if (StringUtil.isNotBlank(name)) {
                script.append("DROP TRIGGER IF EXISTS ")
                        .append(SQLiteGeneratorUtil.qualified(dbName, name)).append(";\n");
            }
        }
        script.append(createTemporary).append('\n');
        if (!copyTargetColumns.isEmpty()) {
            script.append("INSERT INTO ").append(SQLiteGeneratorUtil.quote(temporaryName))
                    .append(" (").append(String.join(", ", copyTargetColumns)).append(")\nSELECT ")
                    .append(String.join(", ", copySourceColumns)).append(" FROM ")
                    .append(SQLiteGeneratorUtil.quote(originalName)).append(";\n");
        }
        views.keySet().forEach(name -> script.append("DROP VIEW IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        script.append("DROP TABLE ").append(SQLiteGeneratorUtil.quote(originalName)).append(";\n");
        script.append("ALTER TABLE ").append(SQLiteGeneratorUtil.quote(temporaryName))
                .append(" RENAME TO ").append(SQLiteGeneratorUtil.quote(table.getName())).append(";\n");
        for (SQLiteIndex index : indexes) {
            if (containsName(dropIndexNames, index.getName())) {
                continue;
            }
            if (StringUtil.isNotBlank(index.getDefinition())) {
                script.append(SQLiteGeneratorUtil.replaceTableReference(
                        index.getDefinition(), originalName, table.getName())).append(";\n");
            }
        }
        for (SQLiteTrigger trigger : triggers) {
            if (containsName(dropTriggerNames, trigger.getName())) {
                continue;
            }
            String definition = trigger.getCreateDefinition();
            if (StringUtil.isNotBlank(definition)) {
                script.append(SQLiteGeneratorUtil.replaceTableReference(
                        definition, originalName, table.getName())).append(";\n");
            }
        }
        for (String sql : createIndexSql) {
            if (StringUtil.isNotBlank(sql)) {
                script.append(SQLiteGeneratorUtil.stripSemicolon(sql)).append(";\n");
            }
        }
        for (String sql : createTriggerSql) {
            if (StringUtil.isNotBlank(sql)) {
                script.append(SQLiteGeneratorUtil.stripSemicolon(sql)).append(";\n");
            }
        }
        views.forEach((name, definition) -> script.append(SQLiteGeneratorUtil.replaceTableReference(
                definition, originalName, table.getName())).append(";\n"));
        otherViews.forEach((name, definition) -> script.append(SQLiteGeneratorUtil.replaceTableReference(
                definition, originalName, table.getName())).append(";\n"));
        otherTriggers.forEach((name, definition) -> script.append(SQLiteGeneratorUtil.replaceTableReference(
                definition, originalName, table.getName())).append(";\n"));
        script.append("COMMIT;");
        this.executeScript(dbName, script.toString());
    }

    /**
     * 判断名称是否在列表中（忽略大小写）。
     *
     * @param names 名称列表
     * @param name  待判断名称
     * @return 是否包含
     */
    private static boolean containsName(List<String> names, String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        return names.stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, name));
    }

    /**
     * 保存视图。SQLite 无 CREATE OR REPLACE，采用卸载依赖后重建的方式。
     *
     * @param database     库名称
     * @param schema       模式名称（SQLite 无模式层级，仅作旧调用兼容）
     * @param originalName 原视图名，为空表示新建
     * @param view         视图定义
     */
    public void saveView(String database, String schema, String originalName, SQLiteView view) {
        String dbName = this.databaseName(database, schema);
        boolean created = StringUtil.isBlank(originalName);
        Map<String, String> dependencies = created
                ? new LinkedHashMap<>() : this.dependentViews(dbName, originalName);
        dependencies.remove(originalName);
        Map<String, String> triggers = created
                ? new LinkedHashMap<>() : this.viewTriggers(dbName, this.viewNames(originalName, dependencies));
        StringBuilder script = new StringBuilder("BEGIN;\n");
        triggers.keySet().forEach(name -> script.append("DROP TRIGGER IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        dependencies.keySet().forEach(name -> script.append("DROP VIEW IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        if (!created) {
            script.append("DROP VIEW IF EXISTS ")
                    .append(SQLiteGeneratorUtil.quote(originalName)).append(";\n");
        }
        script.append(SQLiteViewCreateSqlGenerator.createView(view.getName(), view.getDefinition()))
                .append('\n');
        dependencies.forEach((name, definition) -> script.append(
                SQLiteGeneratorUtil.replaceTableReference(
                        definition, originalName, view.getName())).append(";\n"));
        triggers.forEach((name, definition) -> script.append(
                SQLiteGeneratorUtil.replaceTableReference(
                        definition, originalName, view.getName())).append(";\n"));
        script.append("COMMIT;");
        this.executeScript(dbName, script.toString());
    }

    /**
     * 保存函数。SQLite 无服务端持久化函数，按函数种类分别落到视图、生成列或 SQL 表达式。
     *
     * @param database     库名称
     * @param schema       模式名称（SQLite 无模式层级，仅作旧调用兼容）
     * @param originalName 原函数名，为空表示新建
     * @param function     函数定义
     */
    public void saveFunction(String database, String schema, String originalName, SQLiteFunction function) {
        String dbName = this.databaseName(database, schema);
        SQLiteFunction.validate(function);
        String kind = StringUtil.blankToDefault(function.getKind(), SQLiteFunction.KIND_SQL_EXPRESSION);
        if (SQLiteFunction.KIND_TABLE_VIEW.equals(kind)) {
            SQLiteView view = new SQLiteView();
            view.setName(function.getName());
            view.setDefinition(function.getDefinition());
            this.saveView(dbName, null, originalName, view);
            return;
        }
        String sql = SQLiteFunctionCreateSqlGenerator.createFunction(function);
        if (SQLiteFunction.KIND_GENERATED_COLUMN.equals(kind)) {
            this.executeSqlSimple(dbName, null, sql);
            return;
        }
        this.executeSqlSimple(dbName, null, "EXPLAIN " + sql);
    }

    @Override
    public void cloneFunction(DBRenameParam entry) {
        throw new UnsupportedOperationException("SQLite does not support function cloning");
    }

    @Override
    public void cloneProcedure(DBRenameParam entry) {
        throw new UnsupportedOperationException("SQLite does not support procedure cloning");
    }

    /**
     * requireExistingObject
     *
     * @param dbName 库名称，可为空
     * @param name 名称
     * @param type 类型
     */
    private void requireExistingObject(String dbName, String name, String type) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("SQLite " + type + " name is empty");
        }
        boolean exists = this.objectNames(dbName, type).stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, name));
        if (!exists) {
            throw new IllegalArgumentException("SQLite " + type + " does not exist: " + name);
        }
    }

    /**
     * requireAvailableName
     *
     * @param dbName 库名称，可为空
     * @param name 名称
     * @param currentName 参数
     */
    private void requireAvailableName(String dbName, String name, String currentName) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("SQLite object name is empty");
        }
        if (StringUtil.equalsIgnoreCase(name, currentName)) {
            return;
        }
        boolean exists = this.objectNames(dbName, "table", "view").stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, name));
        if (exists) {
            throw new IllegalArgumentException("SQLite object already exists: " + name);
        }
    }

    /**
     * hasInternalTable
     *
     * @param dbName 库名称，可为空
     * @param tableName 表名称
     * @return 是否包含
     */
    private boolean hasInternalTable(String dbName, String tableName) {
        try {
            Connection connection = this.connection();
            try (java.sql.PreparedStatement statement = connection.prepareStatement(
                    "SELECT 1 FROM " + this.sqliteMaster(dbName) + " WHERE type = 'table' AND name = ?")) {
                statement.setString(1, tableName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next();
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateFunction(DBFunction function) {
        String database = function.getDbName();
        String schema = function.getSchema();
        String functionName = function.getName();
        String dbName = this.databaseName(database, schema);
        SQLiteFunction full = this.selectFunction(this.functionParam(dbName, null, functionName));
        return full == null ? null : full.getDefinition();
    }

    /**
     * 删除函数。
     * <p>
     * SQLite 没有服务端持久化函数，只有「生成列」与「表函数视图」两种以函数形式呈现的对象，
     * 因此按种类分派到对应的真实对象删除；内置函数与纯表达式模板无法持久化，明确拒绝。
     *
     * @param function 函数
     * @throws Exception 删除失败
     */
    @Override
    public void dropFunction(DBFunction function) throws Exception {
        if (function == null || StringUtil.isBlank(function.getName())) {
            return;
        }
        if (!(function instanceof SQLiteFunction value)) {
            throw new UnsupportedOperationException("SQLite requires a concrete function object to determine the drop target");
        }
        String kind = Objects.toString(value.getKind(), "");
        String functionName = value.getName();
        String dbName = this.databaseName(value.getDbName(), value.getSchema());
        if (SQLiteFunction.KIND_TABLE_VIEW.equals(kind)) {
            // 表函数视图本质是视图，走视图删除以复用既有的存在性校验
            this.requireExistingObject(dbName, functionName, "view");
            this.executeSqlSimple(dbName, null,
                    "DROP VIEW " + SQLiteGeneratorUtil.qualified(dbName, functionName));
            return;
        }
        if (SQLiteFunction.KIND_GENERATED_COLUMN.equals(kind)) {
            String tableName = value.getTargetTable();
            if (StringUtil.isBlank(tableName)) {
                throw new IllegalArgumentException("SQLite generated column is missing its owning table: " + functionName);
            }
            this.executeSqlSimple(dbName, null,
                    "ALTER TABLE " + SQLiteGeneratorUtil.qualified(dbName, tableName)
                            + " DROP COLUMN " + SQLiteGeneratorUtil.quote(functionName));
            return;
        }
        throw new UnsupportedOperationException(
                "SQLite built-in functions or expression templates cannot be dropped: " + functionName);
    }

    @Override
    public int functionSize(String database, String schema) {
        String dbName = this.databaseName(database, schema);
        return this.selectFunctions(dbName, null).size();
    }

    @Override
    public int procedureSize(String database, String schema) {
        String dbName = this.databaseName(database, schema);
        return 0;
    }

    // ===== 记录 =====

    @Override
    public SQLiteRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        String dbName = this.databaseName(param.getDbName(), param.getSchema());
        List<SQLiteColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(dbName, null, param.getTableName()));
            param.columns(columns);
        }
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(SQLiteGeneratorUtil.qualified(dbName, param.getTableName()))
                .append(" WHERE ");
        try {
            Object value;
            if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
                value = param.getPrimaryKey().data();
                builder.append(SQLiteGeneratorUtil.quote(param.getPrimaryKey().getColumnName()));
                builder.append(value == null ? " IS NULL" : " = ?");
            } else {
                String filter = DBUtil.buildCondition(param.getFilters());
                if (StringUtil.isBlank(filter)) {
                    return null;
                }
                builder.append(filter);
                value = null;
            }
            builder.append(" LIMIT 1");
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (value != null) {
                    statement.setObject(1, value);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return null;
                    }
                    SQLiteRecord record = new SQLiteRecord(columns, param.isReadonly());
                    for (SQLiteColumn column : columns) {
                        Object data = resultSet.getObject(column.getName());
                        record.putValue(column, ShellSqliteDataUtil.valueStandardization(column, data));
                    }
                    return record;
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> param) {
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ")
                .append(SQLiteGeneratorUtil.quote(param.getTableName()));
        try {
            String filter = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                return resultSet.next() ? resultSet.getLong(1) : 0L;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    //    /**
    //     * 查询外键集合
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 外键集合
    //     */
    //    public SQLiteForeignKeys selectForeignKeyList(String dbName, String tableName) {
    //        return new SQLiteForeignKeys(this.selectForeignKeys(dbName, tableName));
    //    }

    /**
     * 分页查询记录。
     *
     * @param database   库名称
     * @param schema     模式名称（SQLite 无模式层级，仅作旧调用兼容）
     * @param objectName 表或视图名称
     * @param columns    字段列表
     * @param offset     起始位置
     * @param limit      数量限制
     * @return 记录列表
     */
    public List<Map<String, Object>> selectRecords(String database, String schema, String objectName,
                                                   List<SQLiteColumn> columns, long offset, int limit) {
        return this.selectRecords(database, schema, objectName, columns, offset, limit, null);
    }

    /**
     * 分页查询记录。
     *
     * @param database   库名称
     * @param schema     模式名称（SQLite 无模式层级，仅作旧调用兼容）
     * @param objectName 表或视图名称
     * @param columns    字段列表
     * @param offset     起始位置
     * @param limit      数量限制
     * @param filter     过滤条件
     * @return 记录列表
     */
    public List<Map<String, Object>> selectRecords(String database, String schema, String objectName,
                                                   List<SQLiteColumn> columns, long offset, int limit,
                                                   String filter) {
        if (CollectionUtil.isEmpty(columns)) {
            return List.of();
        }
        String dbName = this.databaseName(database, schema);
        String columnSql = columns.stream()
                .map(column -> ShellSqliteHelper.quote(column.getName()))
                .collect(java.util.stream.Collectors.joining(", "));
        String sql = "SELECT " + columnSql + " FROM " + SQLiteGeneratorUtil.qualified(dbName, objectName)
                + whereSql(filter) + " LIMIT ? OFFSET ?";
        List<Map<String, Object>> records = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (java.sql.PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, Math.max(0, limit));
                statement.setLong(2, Math.max(0L, offset));
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        Map<String, Object> record = new HashMap<>();
                        for (int index = 0; index < columns.size(); index++) {
                            SQLiteColumn column = columns.get(index);
                            Object value = resultSet.getObject(index + 1);
                            record.put(column.getName(), ShellSqliteDataUtil.valueStandardization(column, value));
                        }
                        records.add(record);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return records;
    }

    @Override
    public List<SQLiteRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        String dbName = this.databaseName(param.getDbName(), param.getSchema());
        List<SQLiteColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(dbName, null, param.getTableName()));
            param.columns(columns);
        }
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(SQLiteGeneratorUtil.qualified(dbName, param.getTableName()));
        try {
            String filter = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            if (param.hasPageControl()) {
                builder.append(" LIMIT ? OFFSET ?");
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                if (param.hasPageControl()) {
                    statement.setLong(index++, Math.max(0L, param.getLimit()));
                    statement.setLong(index, Math.max(0L, param.getStart()));
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    List<SQLiteRecord> records = new ArrayList<>();
                    while (resultSet.next()) {
                        SQLiteRecord record = new SQLiteRecord(columns, param.isReadonly());
                        for (SQLiteColumn column : columns) {
                            Object value = resultSet.getObject(column.getName());
                            record.putValue(column, ShellSqliteDataUtil.valueStandardization(column, value));
                        }
                        records.add(record);
                    }
                    return records;
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        StringBuilder builder = new StringBuilder("INSERT INTO ")
                .append(SQLiteGeneratorUtil.quote(param.getTableName()))
                .append(" (");
        try {
            List<DBColumnValue> values = this.recordValues(param.getRecord());
            if (values.isEmpty()) {
                builder = new StringBuilder("INSERT INTO ")
                        .append(SQLiteGeneratorUtil.quote(param.getTableName()))
                        .append(" DEFAULT VALUES");
            } else {
                builder.append(values.stream().map(item -> SQLiteGeneratorUtil.quote(item.column()))
                        .collect(Collectors.joining(", ")));
                builder.append(") VALUES (");
                builder.append(String.join(", ", Collections.nCopies(values.size(), "?")));
                builder.append(')');
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                int index = 1;
                for (DBColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                int count = statement.executeUpdate();
                if (param.getPrimaryKey() != null && param.getPrimaryKey().shouldReturnData()) {
                    param.getPrimaryKey().setReturnData(this.getGeneratedKeys(statement));
                }
                return count;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        if (param == null || CollectionUtil.isEmpty(param.getUpdateRecord())) {
            return 0;
        }
        List<DBColumnValue> values = this.recordValues(param.getUpdateRecord());
        if (values.isEmpty()) {
            return 0;
        }
        StringBuilder builder = new StringBuilder("UPDATE ")
                .append(SQLiteGeneratorUtil.quote(param.getTableName())).append(" SET ");
        builder.append(values.stream().map(item -> SQLiteGeneratorUtil.quote(item.column()) + " = ?")
                .collect(java.util.stream.Collectors.joining(", ")));
        List<DBColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new DBColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("SQLite update condition is empty");
        }
        builder.append(" WHERE ");
        builder.append(conditions.stream().map(item -> SQLiteGeneratorUtil.quote(item.column())
                        + (item.value() == null ? " IS NULL" : " = ?"))
                .collect(Collectors.joining(" AND ")));
        String sql = builder.toString();
        this.printSql(sql);
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (DBColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                for (DBColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        statement.setObject(index++, condition.value());
                    }
                }
                return statement.executeUpdate();
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        if (param == null) {
            return 0;
        }
        List<DBColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new DBColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("SQLite delete condition is empty");
        }
        StringBuilder builder = new StringBuilder("DELETE FROM ")
                .append(SQLiteGeneratorUtil.quote(param.getTableName())).append(" WHERE ");
        builder.append(conditions.stream().map(item -> SQLiteGeneratorUtil.quote(item.column())
                        + (item.value() == null ? " IS NULL" : " = ?"))
                .collect(java.util.stream.Collectors.joining(" AND ")));
        String sql = builder.toString();
        this.printSql(sql);
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (DBColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        statement.setObject(index++, condition.value());
                    }
                }
                return statement.executeUpdate();
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * recordValues
     *
     * @param recordData 参数
     * @return 记录
     */
    private List<DBColumnValue> recordValues(DBRecordData recordData) {
        List<DBColumnValue> values = new ArrayList<>();
        for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
            values.add(new DBColumnValue(entry.getKey().getName(), entry.getValue()));
        }
        return values;
    }

    /**
     * DBColumnValue
     *
     * @param column 字段
     * @param value 值
     * @return 结果
     */
    private record DBColumnValue(String column, Object value) {
    }

    // ===== SQL 执行 =====

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return 0;
        }
        Connection connection = null;
        Statement statement = null;
        boolean oldAutoCommit = true;
        int result = 0;
        try {
            connection = this.connection();
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                result += statement.executeUpdate(sql);
            }
            connection.commit();
            return result;
        } catch (Exception ex) {
            if (connection != null) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
            this.restoreAutoCommit(connection, oldAutoCommit);
        }
    }

    @Override
    public ShellSQLiteExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellSQLiteExecuteResult> results =
                (DBQueryResults<ShellSQLiteExecuteResult>) this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (ShellSQLiteExecuteResult result : results.getResults()) {
            if (result.isSuccess()) {
                return result;
            }
        }
        return results.getResults().getFirst();
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        DBQueryResults<ShellSQLiteExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean oldAutoCommit = true;
        boolean transactional = true;
        boolean failed = false;
        String failedSql = null;
        try {
            this.printSql(sql);
            List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
            connection = this.connection(database, schema);
            oldAutoCommit = connection.getAutoCommit();
            transactional = oldAutoCommit
                    && sqlList.stream().noneMatch(ShellSqliteHelper::isTransactionControl)
                    && sqlList.stream().noneMatch(ShellSqliteHelper::isForeignKeysPragma);
            if (transactional) {
                connection.setAutoCommit(false);
            }
            statement = connection.createStatement();
            for (String execSql : sqlList) {
                failedSql = execSql;
                ShellSQLiteExecuteResult result = new ShellSQLiteExecuteResult();
                result.setContent(execSql);
                long startTime = System.nanoTime();
                try {
                    String transactionCommand = ShellSqliteHelper.transactionCommand(execSql);
                    if ("BEGIN".equals(transactionCommand)) {
                        connection.setAutoCommit(false);
                    } else if ("COMMIT".equals(transactionCommand) || "END".equals(transactionCommand)) {
                        connection.commit();
                        connection.setAutoCommit(true);
                    } else if ("ROLLBACK".equals(transactionCommand)) {
                        connection.rollback();
                        connection.setAutoCommit(true);
                    } else {
                        if ("SAVEPOINT".equals(transactionCommand) && connection.getAutoCommit()) {
                            connection.setAutoCommit(false);
                        }
                        boolean hasResult = statement.execute(execSql);
                        if (hasResult) {
                            try (ResultSet resultSet = statement.getResultSet()) {
                                result.parseResult(resultSet, connection, this.isReadonly());
                                this.enrichExecuteResult(result, execSql);
                            }
                        } else {
                            result.setUpdateCount(Math.max(0, statement.getUpdateCount()));
                        }
                    }
                    result.setSuccess(true);
                } finally {
                    result.setUsed(System.nanoTime() - startTime);
                }
                results.addResult(result);
                failedSql = null;
            }
            if (transactional) {
                connection.commit();
            }
        } catch (Exception ex) {
            failed = true;
            try {
                if (connection != null && !connection.getAutoCommit()) {
                    connection.rollback();
                }
            } catch (SQLException ignored) {
            }
            String message = ex.getMessage();
            if (failedSql != null) {
                message = message + " [SQL: " + failedSql + "]";
            }
            results.parseError(new RuntimeException(message, ex));
        } finally {
            IOUtil.close(statement);
            if (failed) {
                this.restoreAutoCommit(connection, true);
            } else if (transactional) {
                this.restoreAutoCommit(connection, oldAutoCommit);
            }
        }
        return results;
    }

    //    public DBQueryResults<? extends DBQueryResult> executeSql(String schema, String sql) {
    //        return this.executeSql(schema, null, sql);
    //    }

    //    public DBQueryResults<ShellSQLiteExecuteResult> executeSql(String sql) {
    //        DBQueryResults<ShellSQLiteExecuteResult> results = new DBQueryResults<>();
    //        Connection connection = null;
    //        Statement statement = null;
    //        boolean oldAutoCommit = true;
    //        boolean transactional = true;
    //        boolean failed = false;
    //        String failedSql = null;
    //        try {
    //            this.printSql(sql);
    //            List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
    //            connection = this.connection();
    //            oldAutoCommit = connection.getAutoCommit();
    //            transactional = oldAutoCommit
    //                    && sqlList.stream().noneMatch(ShellSqliteHelper::isTransactionControl)
    //                    && sqlList.stream().noneMatch(ShellSqliteHelper::isForeignKeysPragma);
    //            if (transactional) {
    //                connection.setAutoCommit(false);
    //            }
    //            statement = connection.createStatement();
    //            for (String execSql : sqlList) {
    //                failedSql = execSql;
    //                ShellSQLiteExecuteResult result = new ShellSQLiteExecuteResult();
    //                result.setContent(execSql);
    //                long startTime = System.nanoTime();
    //                try {
    //                    String transactionCommand = ShellSqliteHelper.transactionCommand(execSql);
    //                    if ("BEGIN".equals(transactionCommand)) {
    //                        connection.setAutoCommit(false);
    //                    } else if ("COMMIT".equals(transactionCommand) || "END".equals(transactionCommand)) {
    //                        connection.commit();
    //                        connection.setAutoCommit(true);
    //                    } else if ("ROLLBACK".equals(transactionCommand)) {
    //                        connection.rollback();
    //                        connection.setAutoCommit(true);
    //                    } else {
    //                        if ("SAVEPOINT".equals(transactionCommand) && connection.getAutoCommit()) {
    //                            connection.setAutoCommit(false);
    //                        }
    //                        boolean hasResult = statement.execute(execSql);
    //                        if (hasResult) {
    //                            try (ResultSet resultSet = statement.getResultSet()) {
    //                                result.parseResult(resultSet, connection, this.isReadonly());
    //                                this.enrichExecuteResult(result, execSql);
    //                            }
    //                        } else {
    //                            result.setUpdateCount(Math.max(0, statement.getUpdateCount()));
    //                        }
    //                    }
    //                    result.setSuccess(true);
    //                } finally {
    //                    result.setUsed(System.nanoTime() - startTime);
    //                }
    //                results.addResult(result);
    //                failedSql = null;
    //            }
    //            if (transactional) {
    //                connection.commit();
    //            }
    //        } catch (Exception ex) {
    //            failed = true;
    //            try {
    //                if (connection != null && !connection.getAutoCommit()) {
    //                    connection.rollback();
    //                }
    //            } catch (SQLException ignored) {
    //            }
    //            String message = ex.getMessage();
    //            if (failedSql != null) {
    //                message = message + " [SQL: " + failedSql + "]";
    //            }
    //            results.parseError(new RuntimeException(message, ex));
    //        } finally {
    //            IOUtil.close(statement);
    //            if (failed) {
    //                this.restoreAutoCommit(connection, true);
    //            } else if (transactional) {
    //                this.restoreAutoCommit(connection, oldAutoCommit);
    //            }
    //        }
    //        return results;
    //    }

    /**
     * 补充查询结果的可编辑信息
     *
     * @param result 查询结果
     * @param sql    SQL
     */
    private void enrichExecuteResult(ShellSQLiteExecuteResult result, String sql) {
        result.setFullColumn(new DBBaseSqlParser(sql, this.getDialect()).isFullColumn(sql));
        String tableName = result.tableName();
        if (StringUtil.isBlank(tableName)) {
            return;
        }
        try {
            // 只有真实表才允许按主键编辑，视图字段不参与可编辑判定。
            if (this.selectTableSimple(this.tableParam(result.dbName(), null, tableName, false)) == null) {
                return;
            }
            List<SQLiteColumn> tableColumns = this.selectColumns(
                    new DBColumnSelectParam(result.dbName(), result.dbName(), tableName));
            result.enrichColumns(tableColumns);
        } catch (Exception ex) {
            JulLog.warn("Failed to enrich SQLite query result columns: {}", ex.getMessage());
        }
    }

    @Override
    public DBRawQueryResults executeSqlRaw(String name, String sql) throws Exception {
        return this.executeSqlRaw(sql);
    }

    @Override
    public DBRawQueryResults executeSqlRaw(String sql) throws Exception {
        DBRawQueryResults results = new DBRawQueryResults();
        Connection connection = null;
        boolean oldAutoCommit = true;
        boolean transactional = true;
        boolean failed = false;
        try {
            this.printSql(sql);
            List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
            connection = this.connection();
            oldAutoCommit = connection.getAutoCommit();
            transactional = oldAutoCommit
                    && sqlList.stream().noneMatch(ShellSqliteHelper::isTransactionControl);
            if (transactional) {
                connection.setAutoCommit(false);
            }
            for (String execSql : sqlList) {
                Statement statement = connection.createStatement();
                String transactionCommand = ShellSqliteHelper.transactionCommand(execSql);
                if ("BEGIN".equals(transactionCommand)) {
                    connection.setAutoCommit(false);
                    statement.close();
                } else if ("COMMIT".equals(transactionCommand) || "END".equals(transactionCommand)) {
                    connection.commit();
                    connection.setAutoCommit(true);
                    statement.close();
                } else if ("ROLLBACK".equals(transactionCommand)) {
                    connection.rollback();
                    connection.setAutoCommit(true);
                    statement.close();
                } else {
                    if ("SAVEPOINT".equals(transactionCommand) && connection.getAutoCommit()) {
                        connection.setAutoCommit(false);
                    }
                    boolean hasResult = statement.execute(execSql);
                    results.add(statement, hasResult ? statement.getResultSet() : null);
                }
            }
            if (transactional) {
                connection.commit();
            }
            return results;
        } catch (Exception ex) {
            failed = true;
            results.close();
            if (connection != null && !connection.getAutoCommit()) {
                connection.rollback();
            }
            throw ex;
        } finally {
            if (failed) {
                this.restoreAutoCommit(connection, true);
            } else if (transactional) {
                this.restoreAutoCommit(connection, oldAutoCommit);
            }
        }
    }

    // 旧实现：executeSqlSimple(String) 是契约入口 executeSqlSimple(database, schema, sql) 的便捷重载，已删除，
    // 内部与调用方统一显式传入 (null, null)，原文注释保留待清理
//    /**
//     * 执行单条或脚本 SQL，失败时抛出异常。
//     *
//     * @param sql SQL
//     */
//    public void executeSqlSimple(String sql) {
//        this.executeSqlSimple(null, null, sql);
//    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(database, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    @Override
    public DBQueryResults<ShellSQLiteExecuteResult> explainSql(String dbName, String schema, String sql) {
        return this.explainSql(sql);
    }

    /**
     * explainSql
     *
     * @param sql SQL 语句
     * @return 执行结果
     */
    public DBQueryResults<ShellSQLiteExecuteResult> explainSql(String sql) {
        DBQueryResults<ShellSQLiteExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String explain = statement.trim().toUpperCase(Locale.ROOT).startsWith("EXPLAIN QUERY PLAN")
                    ? statement : "EXPLAIN QUERY PLAN " + statement;
            DBQueryResults<ShellSQLiteExecuteResult> one = (DBQueryResults<ShellSQLiteExecuteResult>) this.executeSql(explain);
            if (one.getResults() != null) {
                for (ShellSQLiteExecuteResult result : one.getResults()) {
                    result.setContent(statement);
                    results.addResult(result);
                }
            }
            if (!one.isSuccess()) {
                results.setErrMsg(one.getErrMsg());
                break;
            }
        }
        return results;
    }

    /**
     * 查询对象
     *
     * @param sql SQL 语句
     * @return 结果
     */
    private String queryString(String sql) {
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * restoreAutoCommit
     *
     * @param connection 连接
     * @param autoCommit 参数
     */
    private void restoreAutoCommit(Connection connection, boolean autoCommit) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException ex) {
            JulLog.warn("Restore sqlite auto commit failed", ex);
        }
    }

    /**
     * registerStateListener
     */
    private void registerStateListener() {
        if (!this.stateListenerRegistered) {
            this.addStateListener(this.stateListener);
            this.stateListenerRegistered = true;
        }
    }

    /**
     * 在存在失效视图或触发器时完成表重命名。
     * <p>
     * SQLite 重命名表会重新解析库中全部视图与触发器，任一对象存在失效引用
     * （如触发器引用了表中不存在的 NEW.id）都会阻断重命名；此处临时卸载全部
     * 视图与触发器，重命名完成后按原定义恢复并同步改写被引用的表名。
     *
     * @param dbName    库名称
     * @param oldName   原表名
     * @param newName   新表名
     * @param renameSql 重命名语句
     * @param cause     原始异常
     */
    private void renameTableWithBrokenSchema(String dbName, String oldName, String newName,
                                             String renameSql, ShellException cause) {
        Map<String, String> views = this.dependentViews(dbName, null);
        Map<String, String> triggers = this.schemaTriggers(dbName);
        if (views.isEmpty() && triggers.isEmpty()) {
            throw cause;
        }
        StringBuilder script = new StringBuilder("BEGIN;\n");
        triggers.keySet().forEach(name -> script.append("DROP TRIGGER IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        views.keySet().forEach(name -> script.append("DROP VIEW IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(name)).append(";\n"));
        script.append(renameSql).append(";\n");
        views.values().forEach(definition -> script.append(
                SQLiteGeneratorUtil.replaceTableReference(definition, oldName, newName)).append(";\n"));
        triggers.values().forEach(definition -> script.append(
                SQLiteGeneratorUtil.replaceTableReference(definition, oldName, newName)).append(";\n"));
        script.append("COMMIT;");
        this.executeScript(dbName, script.toString());
    }

    /**
     * 是否失效视图或触发器导致的表重命名错误。
     *
     * @param throwable 异常
     * @return 结果
     */
    private boolean isBrokenSchemaRenameError(Throwable throwable) {
        String message = this.errorMessage(throwable).toLowerCase(Locale.ROOT);
        return message.contains("error in view ") || message.contains("error in trigger ");
    }

    /**
     * 加载库中全部触发器定义。
     *
     * @param dbName 库名称
     * @return 触发器名称与创建语句
     */
    private Map<String, String> schemaTriggers(String dbName) {
        Map<String, String> triggers = new LinkedHashMap<>();
        for (SQLiteTrigger trigger : this.loadTriggers(dbName)) {
            String definition = trigger.getCreateDefinition();
            if (StringUtil.isNotBlank(definition)) {
                triggers.put(trigger.getName(), definition);
            }
        }
        return triggers;
    }

    /**
     * 汇总异常链消息。
     *
     * @param throwable 异常
     * @return 消息
     */
    private String errorMessage(Throwable throwable) {
        StringBuilder message = new StringBuilder();
        Throwable current = throwable;
        while (current != null) {
            if (current.getMessage() != null) {
                message.append(current.getMessage()).append('\n');
            }
            current = current.getCause();
        }
        return message.toString();
    }

    /**
     * 加载视图名称与原始定义。
     *
     * @param dbName    库名称
     * @param tableName 引用的表名称，为空表示全部视图
     * @return 视图名称与创建语句
     */
    private Map<String, String> dependentViews(String dbName, String tableName) {
        Map<String, String> views = new LinkedHashMap<>();
        for (SQLiteView view : this.<SQLiteView>selectViewsSimple(dbName, null)) {
            String definition = this.showCreate(dbName, view.getName());
            if (StringUtil.isBlank(definition)) {
                continue;
            }
            if (StringUtil.isNotBlank(tableName)
                    && !SQLiteGeneratorUtil.referencesTable(definition, tableName)) {
                continue;
            }
            views.put(view.getName(), definition);
        }
        return views;
    }

    /**
     * 汇总视图名称集合。
     *
     * @param viewName 视图名称
     * @param views    关联视图
     * @return 视图名称集合
     */
    private Set<String> viewNames(String viewName, Map<String, String> views) {
        Set<String> names = new LinkedHashSet<>();
        names.add(viewName);
        names.addAll(views.keySet());
        return names;
    }

    /**
     * 加载视图上的触发器定义。
     *
     * @param dbName    库名称
     * @param viewNames 视图名称集合
     * @return 触发器名称与创建语句
     */
    private Map<String, String> viewTriggers(String dbName, Collection<String> viewNames) {
        Map<String, String> triggers = new LinkedHashMap<>();
        if (CollectionUtil.isEmpty(viewNames)) {
            return triggers;
        }
        Set<String> names = new LinkedHashSet<>(viewNames);
        for (SQLiteTrigger trigger : this.loadTriggers(dbName)) {
            if (names.stream().noneMatch(name ->
                    StringUtil.equalsIgnoreCase(trigger.getTableName(), name))) {
                continue;
            }
            if (StringUtil.isNotBlank(trigger.getCreateDefinition())) {
                triggers.put(trigger.getName(), trigger.getCreateDefinition());
            }
        }
        return triggers;
    }

    /**
     * 执行脚本，执行期间关闭外键约束。
     *
     * @param dbName 库名称
     * @param script 脚本
     */
    private void executeScript(String dbName, String script) {
        boolean foreignKeys = this.database(dbName).isForeignKeys();
        this.executeSqlSimple(dbName, null, "PRAGMA foreign_keys=OFF");
        try {
            this.executeSqlSimple(dbName, null, script);
        } finally {
            this.executeSqlSimple(dbName, null, "PRAGMA foreign_keys=" + (foreignKeys ? "ON" : "OFF"));
        }
    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        }
    }

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.getDialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    /**
     * sqliteMaster
     *
     * @param dbName 库名称，可为空
     * @return 结果
     */
    private String sqliteMaster(String dbName) {
        return ShellSqliteHelper.quote(this.databaseName(dbName)) + ".sqlite_master";
    }

    // ===== 元信息 =====

    //    /**
    //     * 是否存在主键
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 是否存在
    //     */
    //    public boolean existPrimaryKey(String dbName, String tableName) {
    //        return !this.selectPrimaryKeys(dbName, tableName).isEmpty();
    //    }

    @Override
    public String selectClientCharacter() {
        return this.queryString("PRAGMA encoding");
    }

    @Override
    public String selectProduct() {
        return "SQLite " + this.selectVersion();
    }

    @Override
    public String selectVersion() {
        return this.queryString("SELECT sqlite_version()");
    }

    // ===== 特性 =====

    // 已下线：单作用域批量插入入口，统一使用 insertBatch(database, schema, sqlList, newConnection)

    /**
     * 开启/关闭外键检查。
     * <p>
     * SQLite 用 {@code PRAGMA foreign_keys} 表达与 MySQL {@code FOREIGN_KEY_CHECKS}
     * 等价的会话级开关；连接按 (database, schema) 缓存，因此开关对后续语句生效。
     *
     * @param database 库名称，可为空
     * @param enabled  是否启用
     */
    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        this.executeSqlSimple(database, null, "PRAGMA foreign_keys = " + (enabled ? "ON" : "OFF") + ";");
    }

    /**
     * 创建存储过程。SQLite 无存储过程，明确拒绝而不是静默成功。
     *
     * @param param 创建参数
     */
    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        throw new ShellException("SQLite does not support stored procedures");
    }

    /**
     * 修改存储过程。SQLite 无存储过程，明确拒绝。
     *
     * @param param 修改参数
     */
    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        throw new ShellException("SQLite does not support stored procedures");
    }

    /**
     * 重命名存储过程。SQLite 无存储过程，明确拒绝。
     *
     * @param entry 库名称；模式名称；原名称；新名称
     */
    @Override
    public void renameProcedure(DBRenameParam entry) {
        throw new ShellException("SQLite does not support stored procedures");
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return feature == DBFeature.CHECK;
    }

}
