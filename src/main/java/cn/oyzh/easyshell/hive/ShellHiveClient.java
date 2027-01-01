package cn.oyzh.easyshell.hive;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.hive.generator.HiveDdlUtil;
import cn.oyzh.easyshell.hive.generator.table.HiveTableCreateSqlGenerator;
import cn.oyzh.easyshell.hive.generator.view.HiveViewCreateSqlGenerator;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveDatabase;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.easyshell.hive.object.HiveRecordPrimaryKey;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.easyshell.hive.object.HiveViewUpdateMapping;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.hive.ShellHiveExecuteResult;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryResult;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.easyshell.util.hive.ShellHiveDataUtil;
import cn.oyzh.easyshell.util.hive.ShellHiveViewUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.sql.DBBaseSqlParser;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Hive 专用协议客户端。
 * <p>
 * 不经过通用 JDBC 兼容客户端：直接通过 HiveServer2 JDBC 驱动执行 {@code SHOW}/{@code DESCRIBE}、
 * {@code SHOW CREATE TABLE} 与 DDL，并按 Hive 的 database 作用域（database 即 schema 层级）、
 * 分区表（PARTITIONED BY）、存储格式（STORED AS）、表属性（TBLPROPERTIES）语义建模；
 * Hive 默认（非 ACID 事务表）不支持行级 UPDATE/DELETE，记录按只读 + 追加（INSERT）处理。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveClient implements ShellBaseClient, DBClient {

    /**
     * 内部表参数键（不进入可编辑的表属性）
     */
    private static final List<String> INTERNAL_TABLE_PARAMETERS = List.of(
            "EXTERNAL", "TRANSLATED_TO_EXTERNAL", "bucketing_version", "transient_lastDdlTime",
            "COLUMN_STATS_ACCURATE", "numFiles", "numPartitions", "numRows", "rawDataSize", "totalSize",
            "last_modified_time", "last_modified_user", "comment");

    private final ShellConnect shellConnect;

    protected volatile ShellHiveConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    /**
     * 构造客户端
     *
     * @param shellConnect 连接对象
     */
    public ShellHiveClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.HIVE;
    }

    @Override
    public Connection connection(String database, String schema) throws Exception {
        return DBClient.super.connection(this.databaseName(database), null);
    }

    @Override
    public synchronized ShellHiveConnManager getConnManager() {
        ShellHiveConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellHiveHelper.connConfig(this.shellConnect));
            this.connManager = manager;
        }
        return manager;
    }

    /**
     * 创建连接管理器
     *
     * @return 连接管理器
     */
    protected ShellHiveConnManager createConnManager() {
        return new ShellHiveConnManager();
    }

    @Override
    public Map<String, Object> getProperties() {
        if (this.properties == null) {
            this.properties = new LinkedHashMap<>();
        }
        return this.properties;
    }

    @Override
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    private void registerStateListener() {
        if (!this.stateListenerRegistered) {
            this.addStateListener(this.stateListener);
            this.stateListenerRegistered = true;
        }
    }

    @Override
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.connManager.connection();
            return connection != null && !connection.isClosed() && this.connManager.isValid(connection);
        } catch (Throwable ex) {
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
            Connection connection = this.connection(null, null);
            if (connection == null || connection.isClosed()) {
                throw new ShellException("Hive connection is invalid");
            }
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            if (this.connManager != null) {
                try {
                    this.connManager.close();
                } catch (Exception ignored) {
                }
                this.connManager = null;
            }
            JulLog.warn("Hive client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("Hive client close error", ex);
        } finally {
            this.connManager = null;
            this.state.set(ShellConnState.CLOSED);
            ShellClientChecker.remove(this);
            this.removeStateListener(this.stateListener);
            this.stateListenerRegistered = false;
        }
    }

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.getDialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    /**
     * 解析作用域数据库名
     *
     * @param database 数据库名（可为空/连接名）
     * @return 数据库名
     */
    public String databaseName(String database) {
        if (StringUtil.isNotBlank(database)) {
            String value = database.trim();
            if (!StringUtil.equalsIgnoreCase(value, this.connectName())) {
                return value;
            }
        }
        String recorded = this.connManager == null ? null : this.connManager.currentDatabase();
        if (StringUtil.isNotBlank(recorded)) {
            return recorded;
        }
        return ShellHiveHelper.databaseName(this.shellConnect);
    }

    @Override
    public String scopeOf(String database, String schema) {
        return this.databaseName(database);
    }

    @Override
    public String currentDatabase() {
        return this.databaseName(null);
    }

    @Override
    public String defaultSchema(String database) {
        return null;
    }

    private static String quote(String name) {
        return ShellHiveHelper.quote(name);
    }

    private String tableQualified(String database, String tableName) {
        return ShellHiveHelper.qualify(this.databaseName(database), tableName);
    }

    private void checkWritable() {
        if (this.isReadonly()) {
            throw new ShellException("Hive connection is read-only");
        }
    }

    // ===== 数据库 =====

    @Override
    public <T extends DBDatabase> List<T> selectDatabases() {
        List<T> databases = new ArrayList<>();
        try (Statement statement = this.connection(null, null).createStatement();
             ResultSet rs = statement.executeQuery("SHOW DATABASES")) {
            while (rs.next()) {
                String name = rs.getString(1);
                if (StringUtil.isBlank(name)) {
                    continue;
                }
                HiveDatabase database = new HiveDatabase();
                database.setName(name.trim());
                this.fillDatabaseInfo(database);
                databases.add((T) database);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return databases;
    }

    /**
     * 读取数据库注释、位置与所有者（DESCRIBE DATABASE EXTENDED）
     *
     * @param database 数据库
     */
    private void fillDatabaseInfo(HiveDatabase database) {
        String sql = "DESCRIBE DATABASE EXTENDED " + quote(database.getName());
        try (Statement statement = this.connection(null, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            if (rs.next()) {
                database.setComment(this.safeString(rs, "comment"));
                database.setLocation(this.safeString(rs, "location"));
                database.setOwner(this.safeString(rs, "owner_name"));
            }
        } catch (Exception ex) {
            JulLog.debug("Read Hive database info failed: {}", ex.getMessage());
        }
    }

    @Override
    public List<String> databaseNames() {
        List<String> names = new ArrayList<>();
        for (DBDatabase database : this.selectDatabases()) {
            names.add(database.getName());
        }
        return names;
    }

    /**
     * 获取数据库对象
     *
     * @param name 数据库名称
     * @return 数据库
     */
    public HiveDatabase database(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        for (DBDatabase database : this.selectDatabases()) {
            if (StringUtil.equals(database.getName(), name)) {
                return (HiveDatabase) database;
            }
        }
        return null;
    }

    @Override
    public boolean existDatabase(String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        for (String database : this.databaseNames()) {
            if (StringUtil.equalsIgnoreCase(database, name.trim())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public DBDatabase newDatabase() {
        return new HiveDatabase();
    }

    @Override
    public boolean supportDatabaseComment() {
        return true;
    }

    @Override
    public boolean supportDatabaseCommentUpdate() {
        return false;
    }

    @Override
    public void createDatabase(DBDatabase database) {
        this.checkWritable();
        if (database == null || StringUtil.isBlank(database.getName())) {
            throw new IllegalArgumentException("Hive database name is empty");
        }
        StringBuilder sql = new StringBuilder("CREATE DATABASE ").append(quote(database.getName().trim()));
        if (StringUtil.isNotBlank(database.getComment())) {
            sql.append(" COMMENT ").append(ShellHiveHelper.stringLiteral(database.getComment()));
        }
        String location = database instanceof HiveDatabase hiveDatabase ? hiveDatabase.getLocation() : null;
        if (StringUtil.isNotBlank(location)) {
            sql.append(" LOCATION ").append(ShellHiveHelper.stringLiteral(location.trim()));
        }
        String current = this.connManager == null ? null : this.connManager.currentDatabase();
        this.executeSqlSimple(ShellHiveHelper.DEFAULT_DATABASE, null, sql.toString());
        if (StringUtil.isNotBlank(current)) {
            this.getConnManager().recordScope(current, null);
        }
    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        throw new ShellException("Hive does not support altering databases");
    }

    @Override
    public boolean dropDatabase(String database) {
        this.checkWritable();
        if (StringUtil.isBlank(database)) {
            throw new IllegalArgumentException("Hive database name is empty");
        }
        if (StringUtil.equalsIgnoreCase(database, ShellHiveHelper.DEFAULT_DATABASE)) {
            throw new ShellException("Hive does not allow dropping the default database");
        }
        String current = this.connManager == null ? null : this.connManager.currentDatabase();
        String target = StringUtil.equalsIgnoreCase(current, database) ? ShellHiveHelper.DEFAULT_DATABASE : current;
        this.executeSqlSimple(StringUtil.blankToDefault(target, ShellHiveHelper.DEFAULT_DATABASE), null,
                "DROP DATABASE IF EXISTS " + quote(database) + " CASCADE");
        if (StringUtil.isNotBlank(current) && !StringUtil.equalsIgnoreCase(current, database)) {
            this.getConnManager().recordScope(current, null);
        }
        return true;
    }

    // ===== 表 =====

    @Override
    public <T extends DBTable> T selectTable(DBTableSelectParam param) {
        List<T> tables = this.selectTables(param);
        if (CollectionUtil.isEmpty(tables)) {
            return null;
        }
        if (param != null && StringUtil.isNotBlank(param.getTableName())) {
            for (T table : tables) {
                if (StringUtil.equalsIgnoreCase(table.getName(), param.getTableName())) {
                    if (table instanceof HiveTable hiveTable && (param == null || !param.isFull())) {
                        this.loadTableDetails(hiveTable);
                    }
                    return table;
                }
            }
        }
        T selected = tables.getFirst();
        if (selected instanceof HiveTable hiveTable && (param == null || !param.isFull())) {
            this.loadTableDetails(hiveTable);
        }
        return selected;
    }

    @Override
    public <T extends DBTable> List<T> selectTables(DBTableSelectParam param) {
        String database = this.databaseName(param == null ? null : param.getDbName());
        String tableName = param == null ? null : param.getTableName();
        List<T> tables = new ArrayList<>();
        try {
            DatabaseMetaData metaData = this.connection(database, null).getMetaData();
            try (ResultSet rs = metaData.getTables(null, database, "%", null)) {
                while (rs.next()) {
                    String type = this.safeString(rs, "TABLE_TYPE");
                    if (StringUtil.equalsIgnoreCase(type, "VIEW")) {
                        continue;
                    }
                    String name = rs.getString("TABLE_NAME");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(tableName) && !StringUtil.equalsIgnoreCase(tableName, name)) {
                        continue;
                    }
                    HiveTable table = new HiveTable(name);
                    table.setDbName(database);
                    table.setComment(this.safeString(rs, "REMARKS"));
                    if (param != null && param.isFull()) {
                        this.loadTableDetails(table);
                    }
                    tables.add((T) table);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        if (tables.isEmpty() && StringUtil.isNotBlank(tableName)) {
            // 某些 Hive 版本 getTables 对带模式通配的过滤不稳定，按名称存在性兜底
            HiveTable table = this.selectTableByName(database, tableName);
            if (table != null) {
                if (param != null && param.isFull()) {
                    this.loadTableDetails(table);
                }
                tables.add((T) table);
            }
        }
        return tables;
    }

    /**
     * 按名称读取表（不存在或为视图返回 null）
     *
     * @param database  数据库
     * @param tableName 表名
     * @return 表
     */
    private HiveTable selectTableByName(String database, String tableName) {
        try {
            DatabaseMetaData metaData = this.connection(database, null).getMetaData();
            try (ResultSet rs = metaData.getTables(null, database, tableName, null)) {
                while (rs.next()) {
                    String type = this.safeString(rs, "TABLE_TYPE");
                    String name = rs.getString("TABLE_NAME");
                    if (StringUtil.equalsIgnoreCase(type, "VIEW") || !StringUtil.equalsIgnoreCase(name, tableName)) {
                        continue;
                    }
                    HiveTable table = new HiveTable(name);
                    table.setDbName(database);
                    table.setComment(this.safeString(rs, "REMARKS"));
                    return table;
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Resolve Hive table failed: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 读取表的完整信息（DESCRIBE FORMATTED），填充字段、存储格式、位置与表属性
     *
     * @param table 表
     */
    private void loadTableDetails(HiveTable table) {
        String database = this.databaseName(table.getDbName());
        table.setDbName(database);
        List<String[]> rows = this.describeFormatted(database, table.getName());
        DescribeInfo info = this.parseDescribeInfo(rows);
        table.setExternal(info.external);
        table.setStoredAs(info.storedAs);
        table.setLocation(info.location);
        if (StringUtil.isNotBlank(info.comment)) {
            table.setComment(info.comment);
        }
        table.setTblProperties(HiveDdlUtil.formatTblProperties(info.tblProperties));
        List<HiveColumn> columns = this.parseColumnsFromDescribe(database, table.getName(), rows);
        table.setColumns(new DBColumns<>(columns));
    }

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        String database = this.databaseName(param.getDbName());
        List<String[]> rows = this.describeFormatted(database, param.getTableName());
        List<HiveColumn> columns = this.parseColumnsFromDescribe(database, param.getTableName(), rows);
        return (List<T>) columns;
    }

    @Override
    public String showCreateTable(DBTable table) {
        if (table == null) {
            return null;
        }
        String database = this.databaseName(table.getDbName());
        String definition = this.showCreate(database, table.getName());
        if (StringUtil.isNotBlank(definition)) {
            return definition;
        }
        List<HiveColumn> columns = this.<HiveColumn>selectColumns(new DBColumnSelectParam(database, null, table.getName()));
        HiveTable hiveTable = table instanceof HiveTable value ? value : null;
        return HiveTableCreateSqlGenerator.createTable(database, table.getName(), columns, hiveTable);
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("Hive table create parameter is empty");
        }
        DBTable table = param.getTable();
        String database = this.databaseName(StringUtil.blankToDefault(param.dbName(), table.getDbName()));
        String tableName = StringUtil.blankToDefault(param.tableName(), table.getName());
        List<? extends DBColumn> columns = param.getColumns();
        if (columns == null && table instanceof HiveTable hiveTable) {
            columns = hiveTable.getColumns();
        }
        HiveTable hiveTable = table instanceof HiveTable value ? value : null;
        String sql = HiveTableCreateSqlGenerator.createTable(database, tableName, columns, hiveTable);
        this.executeSqlSimple(database, null, sql);
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("Hive table alter parameter is empty");
        }
        HiveTable table = param.getTable() instanceof HiveTable hiveTable ? hiveTable : null;
        if (table == null) {
            throw new ShellException("Hive table alter requires a Hive table model");
        }
        String database = this.databaseName(StringUtil.blankToDefault(param.dbName(), table.getDbName()));
        String originalName = StringUtil.blankToDefault(table.originalName(), table.getName());
        String newName = StringUtil.blankToDefault(param.tableName(), table.getName());
        List<? extends DBColumn> columns = param.getColumns();
        if (columns == null || columns.isEmpty()) {
            columns = table.getColumns();
        }
        HiveTable original = this.originalOf(table);
        List<String> statements = HiveDdlUtil.alterTableStatements(database, originalName, newName,
                columns, table, original);
        if (!statements.isEmpty()) {
            this.executeSqlList(database, null, statements);
        }
    }

    /**
     * 从表对象的原始数据快照还原原始模型
     *
     * @param table 表对象
     * @return 原始模型
     */
    private HiveTable originalOf(HiveTable table) {
        HiveTable original = new HiveTable();
        original.setName(StringUtil.blankToDefault(table.originalName(), table.getName()));
        original.setDbName(table.getDbName());
        original.setComment(table.originalComment());
        original.setExternal(Boolean.TRUE.equals(table.getOriginalData("external")));
        original.setStoredAs(table.getOriginalDataString("storedAs"));
        original.setLocation(table.getOriginalDataString("location"));
        original.setTblProperties(table.getOriginalDataString("tblProperties"));
        return original;
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        this.executeSqlSimple(database, null, "ALTER TABLE " + ShellHiveHelper.qualify(database, param.getName())
                + " RENAME TO " + ShellHiveHelper.qualify(database, param.getNewName()));
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        this.executeSqlSimple(database, null, "CREATE TABLE " + ShellHiveHelper.qualify(database, param.getNewName())
                + " LIKE " + ShellHiveHelper.qualify(database, param.getName()));
        return param.getNewName();
    }

    @Override
    public void clearTable(DBTable object) {
        throw new ShellException("Hive does not support deleting rows; use TRUNCATE TABLE instead");
    }

    @Override
    public void truncateTable(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "TRUNCATE TABLE " + ShellHiveHelper.qualify(database, object.getName()));
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "DROP TABLE " + ShellHiveHelper.qualify(database, object.getName()));
    }

    @Override
    public void dropTableIfExists(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "DROP TABLE IF EXISTS " + ShellHiveHelper.qualify(database, object.getName()));
    }

    @Override
    public boolean existTable(DBTable object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return false;
        }
        String database = this.databaseName(object.getDbName());
        return this.objectExists(database, object.getName(), false);
    }

    // ===== 视图 =====

    @Override
    public <T extends DBView> T selectView(DBViewSelectParam param) {
        List<T> views = this.selectViews(param);
        if (CollectionUtil.isEmpty(views)) {
            return null;
        }
        T selected = null;
        if (param != null && StringUtil.isNotBlank(param.getViewName())) {
            for (T view : views) {
                if (StringUtil.equalsIgnoreCase(view.getName(), param.getViewName())) {
                    selected = view;
                    break;
                }
            }
        }
        if (selected == null) {
            selected = views.getFirst();
        }
        if (selected instanceof HiveView hiveView && (param == null || !param.isFull())) {
            this.loadViewDetails(hiveView);
        }
        return selected;
    }

    @Override
    public <T extends DBView> List<T> selectViews(DBViewSelectParam param) {
        String database = this.databaseName(param == null ? null : param.getDbName());
        String viewName = param == null ? null : param.getViewName();
        List<T> views = new ArrayList<>();
        try {
            DatabaseMetaData metaData = this.connection(database, null).getMetaData();
            try (ResultSet rs = metaData.getTables(null, database, "%", null)) {
                while (rs.next()) {
                    String type = this.safeString(rs, "TABLE_TYPE");
                    if (!StringUtil.equalsIgnoreCase(type, "VIEW")) {
                        continue;
                    }
                    String name = rs.getString("TABLE_NAME");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(viewName) && !StringUtil.equalsIgnoreCase(viewName, name)) {
                        continue;
                    }
                    HiveView view = new HiveView(name);
                    view.setDbName(database);
                    view.setComment(this.safeString(rs, "REMARKS"));
                    if (param != null && param.isFull()) {
                        this.loadViewDetails(view);
                    }
                    views.add((T) view);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        if (views.isEmpty() && StringUtil.isNotBlank(viewName)) {
            HiveView view = this.selectViewByName(database, viewName);
            if (view != null) {
                if (param != null && param.isFull()) {
                    this.loadViewDetails(view);
                }
                views.add((T) view);
            }
        }
        return views;
    }

    /**
     * 按名称读取视图
     *
     * @param database 数据库
     * @param viewName 视图名
     * @return 视图
     */
    private HiveView selectViewByName(String database, String viewName) {
        try {
            DatabaseMetaData metaData = this.connection(database, null).getMetaData();
            try (ResultSet rs = metaData.getTables(null, database, viewName, null)) {
                while (rs.next()) {
                    String type = this.safeString(rs, "TABLE_TYPE");
                    String name = rs.getString("TABLE_NAME");
                    if (!StringUtil.equalsIgnoreCase(type, "VIEW") || !StringUtil.equalsIgnoreCase(name, viewName)) {
                        continue;
                    }
                    HiveView view = new HiveView(name);
                    view.setDbName(database);
                    view.setComment(this.safeString(rs, "REMARKS"));
                    return view;
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Resolve Hive view failed: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 读取视图完整信息（字段与原始查询定义）
     *
     * @param view 视图
     */
    private void loadViewDetails(HiveView view) {
        String database = this.databaseName(view.getDbName());
        view.setDbName(database);
        List<String[]> rows = this.describeFormatted(database, view.getName());
        DescribeInfo info = this.parseDescribeInfo(rows);
        String definition = this.resolveViewDefinition(database, view.getName(), info);
        if (StringUtil.isNotBlank(definition)) {
            view.setDefinition(definition);
        }
        List<HiveColumn> columns = this.parseColumnsFromDescribe(database, view.getName(), rows);
        DBColumns<HiveColumn> columnSet = new DBColumns<>(columns);
        view.setColumns(columnSet);
        view.setUpdateMapping(this.resolveViewUpdateMapping(database, view.getDefinition(), columnSet));
    }

    /**
     * 解析视图定义
     *
     * @param database 数据库
     * @param viewName 视图名
     * @param info     DESCRIBE FORMATTED 附加信息
     * @return 视图定义
     */
    private String resolveViewDefinition(String database, String viewName, DescribeInfo info) {
        if (info != null && StringUtil.isNotBlank(info.viewOriginalQuery)) {
            return HiveDdlUtil.stripSemicolon(info.viewOriginalQuery);
        }
        String create = this.showCreate(database, viewName);
        if (StringUtil.isBlank(create)) {
            return null;
        }
        return this.extractViewQuery(create);
    }

    /**
     * 解析视图到基表的更新映射
     * <p>
     * Hive 视图不能直接作为 INSERT 目标，只有单个基表纯字段投影的简单视图可以映射到基表
     * 追加记录；连接、聚合、去重、子查询、计算列或跨库引用的视图返回 null，记录页保持只读。
     *
     * @param dbName   库名
     * @param viewName 视图名
     * @param columns  视图字段
     * @return 更新映射；非简单可更新视图返回 null
     */
    public HiveViewUpdateMapping viewUpdateMapping(String dbName, String viewName, DBColumns<?> columns) {
        try {
            String database = this.databaseName(dbName);
            List<String[]> rows = this.describeFormatted(database, viewName);
            DescribeInfo info = this.parseDescribeInfo(rows);
            String definition = this.resolveViewDefinition(database, viewName, info);
            return this.resolveViewUpdateMapping(database, definition, columns);
        } catch (Exception ex) {
            JulLog.debug("Resolve Hive view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    private HiveViewUpdateMapping resolveViewUpdateMapping(String database, String definition, DBColumns<?> viewColumns) {
        if (StringUtil.isBlank(database) || StringUtil.isBlank(definition) || CollectionUtil.isEmpty(viewColumns)) {
            return null;
        }
        ShellHiveViewUtil.ViewQuery query = ShellHiveViewUtil.parseSimpleView(definition);
        if (query == null || StringUtil.isBlank(query.table())) {
            return null;
        }
        String sourceDatabase = StringUtil.blankToDefault(query.database(), database);
        if (!StringUtil.equalsIgnoreCase(sourceDatabase, database)) {
            return null;
        }
        if (!this.objectExists(database, query.table(), false)) {
            return null;
        }
        List<HiveColumn> sourceColumns = this.<HiveColumn>selectColumns(
                new DBColumnSelectParam(database, null, query.table()));
        if (CollectionUtil.isEmpty(sourceColumns)) {
            return null;
        }
        Map<String, String> mappings = new LinkedHashMap<>();
        List<String> projections = query.projections();
        if (projections.size() == 1 && ShellHiveViewUtil.isWildcardProjection(projections.get(0))) {
            if (sourceColumns.size() != viewColumns.size()) {
                return null;
            }
            for (int i = 0; i < sourceColumns.size(); i++) {
                DBColumn viewColumn = viewColumns.get(i);
                HiveColumn sourceColumn = sourceColumns.get(i);
                if (!StringUtil.equalsIgnoreCase(viewColumn.getName(), sourceColumn.getName())) {
                    return null;
                }
                mappings.put(viewColumn.getName(), sourceColumn.getName());
            }
        } else {
            if (projections.size() != viewColumns.size()) {
                return null;
            }
            for (int i = 0; i < projections.size(); i++) {
                DBColumn viewColumn = viewColumns.get(i);
                String sourceName = ShellHiveViewUtil.projectionSourceColumn(projections.get(i));
                HiveColumn sourceColumn = findColumn(sourceColumns, sourceName);
                if (sourceColumn == null) {
                    return null;
                }
                if (containsKeyIgnoreCase(mappings, viewColumn.getName())
                        || containsValueIgnoreCase(mappings, sourceColumn.getName())) {
                    return null;
                }
                mappings.put(viewColumn.getName(), sourceColumn.getName());
            }
        }
        if (mappings.size() != viewColumns.size()) {
            return null;
        }
        return new HiveViewUpdateMapping(query.table(), mappings);
    }

    private static HiveColumn findColumn(List<HiveColumn> columns, String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return columns.stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), name))
                .findFirst()
                .orElse(null);
    }

    private static boolean containsKeyIgnoreCase(Map<String, String> values, String key) {
        if (StringUtil.isBlank(key)) {
            return false;
        }
        return values.keySet().stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, key));
    }

    private static boolean containsValueIgnoreCase(Map<String, String> values, String value) {
        if (StringUtil.isBlank(value)) {
            return false;
        }
        return values.values().stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, value));
    }

    @Override
    public List<? extends DBColumn> viewColumns(DBColumnSelectParam param) {
        return this.selectColumns(param);
    }

    @Override
    public String showCreateView(DBView view) {
        if (view == null) {
            return null;
        }
        String database = this.databaseName(view.getDbName());
        String definition = this.showCreate(database, view.getName());
        if (StringUtil.isNotBlank(definition)) {
            return definition;
        }
        return StringUtil.isBlank(view.getDefinition()) ? null
                : HiveViewCreateSqlGenerator.createView(database, view.getName(), view.getDefinition());
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        HiveView view = param.getView() instanceof HiveView hiveView ? hiveView : null;
        String database = this.databaseName(StringUtil.blankToDefault(param.getDbName(), view == null ? null : view.getDbName()));
        String name = StringUtil.blankToDefault(param.getViewName(), view == null ? null : view.getName());
        String definition = view == null ? null : view.getDefinition();
        this.executeSqlSimple(database, null, HiveDdlUtil.createViewSql(database, name, definition));
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        HiveView view = param.getView() instanceof HiveView hiveView ? hiveView : null;
        if (view == null) {
            throw new ShellException("Hive view is empty");
        }
        String database = this.databaseName(view.getDbName());
        String name = StringUtil.blankToDefault(view.getName(), view.originalName());
        String originalName = StringUtil.blankToDefault(view.originalName(), name);
        List<String> statements = new ArrayList<>();
        if (!StringUtil.equalsIgnoreCase(originalName, name)) {
            statements.add("ALTER VIEW " + ShellHiveHelper.qualify(database, originalName)
                    + " RENAME TO " + ShellHiveHelper.qualify(database, name));
        }
        statements.add(HiveDdlUtil.replaceViewSql(database, name, view.getDefinition()));
        this.executeSqlList(database, null, statements);
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        this.executeSqlSimple(database, null, "ALTER VIEW " + ShellHiveHelper.qualify(database, param.getName())
                + " RENAME TO " + ShellHiveHelper.qualify(database, param.getNewName()));
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        HiveView source = null;
        DBViewSelectParam selectParam = new DBViewSelectParam(database, null, param.getName());
        selectParam.setFull(true);
        source = this.selectView(selectParam);
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("Hive view does not exist: " + param.getName());
        }
        this.executeSqlSimple(database, null,
                HiveDdlUtil.createViewSql(database, param.getNewName(), source.getDefinition()));
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        String database = this.databaseName(view.getDbName());
        this.executeSqlSimple(database, null, "DROP VIEW " + ShellHiveHelper.qualify(database, view.getName()));
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "DROP VIEW IF EXISTS " + ShellHiveHelper.qualify(database, object.getName()));
    }

    @Override
    public boolean existView(DBView object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return false;
        }
        String database = this.databaseName(object.getDbName());
        return this.objectExists(database, object.getName(), true);
    }

    /**
     * 判断指定数据库下表/视图是否存在
     *
     * @param database  数据库
     * @param name      对象名
     * @param view      是否视图
     * @return 结果
     */
    private boolean objectExists(String database, String name, boolean view) {
        try {
            DatabaseMetaData metaData = this.connection(database, null).getMetaData();
            try (ResultSet rs = metaData.getTables(null, database, name, null)) {
                while (rs.next()) {
                    String type = this.safeString(rs, "TABLE_TYPE");
                    String tableName = rs.getString("TABLE_NAME");
                    if (!StringUtil.equalsIgnoreCase(tableName, name)) {
                        continue;
                    }
                    boolean isView = StringUtil.equalsIgnoreCase(type, "VIEW");
                    if (view == isView) {
                        return true;
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Check Hive object exists failed: {}", ex.getMessage());
        }
        return false;
    }

    // ===== 不支持的数据库对象 =====

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return false;
    }

    @Override
    public <T extends DBIndex> List<T> selectIndexes(DBIndexSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBCheck> List<T> selectChecks(DBCheckSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBForeignKey> List<T> selectForeignKeys(DBForeignKeySelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBTrigger> List<T> selectTriggers(DBTriggerSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBSequence> List<T> selectSequences(DBSequenceSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBFunction> List<T> selectFunctions(DBFunctionSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBProcedure> List<T> selectProcedures(DBProcedureSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBType> List<T> selectTypes(DBTypeSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBEvent> List<T> selectEvents(DBEventSelectParam param) {
        return List.of();
    }

    // ===== 记录（append-only） =====

    @Override
    public List<HiveRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        String database = this.databaseName(param.getDbName());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.<HiveColumn>selectColumns(
                    new DBColumnSelectParam(database, null, param.getTableName())));
            param.columns(columns);
        }
        List<HiveRecord> records = new ArrayList<>();
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(ShellHiveHelper.qualify(database, param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            long start = param.hasPageControl() && param.getStart() != null ? Math.max(0L, param.getStart()) : 0L;
            long limit = param.hasPageControl() && param.getLimit() != null ? param.getLimit() : -1L;
            if ((limit >= 0 || start > 0) && !columns.isEmpty()) {
                // Hive 分区/分片读取默认无稳定顺序，分页必须显式排序，否则跨页会重复或遗漏记录
                List<String> orderColumns = new ArrayList<>();
                for (DBColumn column : columns) {
                    String base = ShellHiveColumnUtil.normalizeType(column.getType());
                    if ("ARRAY".equals(base) || "MAP".equals(base) || "STRUCT".equals(base) || "UNIONTYPE".equals(base)) {
                        continue;
                    }
                    orderColumns.add(ShellHiveHelper.quote(column.getName()));
                }
                if (!orderColumns.isEmpty()) {
                    builder.append(" ORDER BY ").append(String.join(", ", orderColumns)).append(" ASC");
                }
            }
            if (limit >= 0) {
                builder.append(" LIMIT ").append(limit);
                if (start > 0) {
                    builder.append(" OFFSET ").append(start);
                }
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = this.connection(database, null).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                long index = 0;
                while (rs.next()) {
                    if (limit < 0 && index < start) {
                        index++;
                        continue;
                    }
                    HiveRecord record = new HiveRecord(new DBColumns<>(columns), true);
                    this.fillRecord(record, rs, columns);
                    records.add(record);
                    index++;
                }
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private void fillRecord(HiveRecord record, ResultSet rs, List<DBColumn> columns) throws Exception {
        for (int i = 0; i < columns.size(); i++) {
            DBColumn column = columns.get(i);
            Object value = null;
            try {
                value = rs.getObject(column.getName());
            } catch (Exception ex) {
                try {
                    Integer position = column.getPosition();
                    value = rs.getObject(position != null && position >= 1 ? position : i + 1);
                } catch (Exception ignored) {
                    value = null;
                }
            }
            record.putValue(column, ShellHiveDataUtil.valueStandardization(value));
        }
    }

    @Override
    public HiveRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        String database = this.databaseName(param.getDbName());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.<HiveColumn>selectColumns(
                    new DBColumnSelectParam(database, null, param.getTableName())));
            param.columns(columns);
        }
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isBlank(filter)) {
                return null;
            }
            String sql = "SELECT * FROM " + ShellHiveHelper.qualify(database, param.getTableName())
                    + " WHERE " + filter + " LIMIT 1";
            this.printSql(sql);
            try (Statement statement = this.connection(database, null).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                if (!rs.next()) {
                    return null;
                }
                HiveRecord record = new HiveRecord(new DBColumns<>(columns), true);
                this.fillRecord(record, rs, columns);
                return record;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> param) {
        String database = this.databaseName(param.getDbName());
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ")
                .append(ShellHiveHelper.qualify(database, param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = this.connection(database, null).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private String buildCondition(List<? extends DBRecordFilter> filters) throws Exception {
        if (CollectionUtil.isEmpty(filters)) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        String nextJoin = null;
        for (DBRecordFilter filter : filters) {
            if (filter == null || !filter.isEnabled()) {
                continue;
            }
            Object condition = filter.condition();
            if (condition == null) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ').append(StringUtil.blankToDefault(nextJoin, "AND")).append(' ');
            }
            builder.append(quote(filter.columnName())).append(' ').append(condition);
            nextJoin = filter.getJoinSymbol();
        }
        return builder.toString();
    }

    /**
     * 按查询结果的可写入目标追加记录
     * <p>
     * 单表查询直接写入来源表；简单视图查询按视图字段到基表字段的映射写入基表。
     *
     * @param result     查询结果
     * @param recordData 记录数据（按查询结果字段）
     * @return 影响行数
     */
    public long insertQueryRecord(ShellHiveQueryResult result, DBRecordData recordData) {
        if (result == null || recordData == null) {
            throw new ShellException("Hive query result does not support inserting records");
        }
        String database = this.databaseName(result.dbName());
        String tableName = result.getUpdatableTable();
        if (StringUtil.isBlank(tableName)) {
            throw new ShellException("Hive query result does not support inserting records");
        }
        DBRecordData data = recordData;
        HiveViewUpdateMapping mapping = result.getUpdateMapping();
        if (mapping != null) {
            tableName = mapping.getTableName();
            List<HiveColumn> sourceColumns = this.<HiveColumn>selectColumns(
                    new DBColumnSelectParam(database, null, tableName));
            data = new DBRecordData();
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                if (entry.getKey() == null) {
                    continue;
                }
                String sourceName = mapping.sourceColumn(entry.getKey().getName());
                if (StringUtil.isBlank(sourceName)) {
                    continue;
                }
                HiveColumn sourceColumn = sourceColumns.stream()
                        .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                        .findFirst()
                        .orElse(null);
                if (sourceColumn != null) {
                    data.put(sourceColumn, entry.getValue());
                }
            }
        }
        DBRecordInsertParam<HiveRecordPrimaryKey> param = new DBRecordInsertParam<>(database, null);
        param.setRecord(data);
        param.setDbName(database);
        param.setTableName(tableName);
        return this.insertRecord(param);
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        try {
            String database = this.databaseName(param.getDbName());
            String tableName = param.getTableName();
            List<String> normalColumns = new ArrayList<>();
            List<String> values = new ArrayList<>();
            Map<String, String> partitionValues = new LinkedHashMap<>();
            List<String> allColumns = new ArrayList<>();
            List<String> allValues = new ArrayList<>();
            List<DBColumn> skippedNullComplexColumns = new ArrayList<>();
            for (Map.Entry<DBColumn, Object> entry : param.getRecord().entrySet()) {
                DBColumn column = entry.getKey();
                Object value = ShellHiveDataUtil.valueStandardization(entry.getValue());
                // Hive 4 的 VALUES 不接受复杂类型列显式写 NULL，省略这类列由 Hive 按 NULL 填充
                if (ShellHiveDataUtil.isNullComplexValue(value, column)) {
                    skippedNullComplexColumns.add(column);
                    continue;
                }
                String literal = ShellHiveDataUtil.literal(value, column);
                allColumns.add(quote(column.getName()));
                allValues.add(literal);
                if (column instanceof HiveColumn hiveColumn && hiveColumn.isPartition()) {
                    partitionValues.put(column.getName(), literal);
                } else {
                    normalColumns.add(quote(column.getName()));
                    values.add(literal);
                }
            }
            if (allColumns.isEmpty() && skippedNullComplexColumns.isEmpty()) {
                return 0;
            }
            Connection connection = this.connection(database, null);
            String qualified = ShellHiveHelper.qualify(database, tableName);
            boolean staticPartition = !partitionValues.isEmpty() && !partitionValues.containsValue("NULL");
            String partitionClause = null;
            if (staticPartition) {
                List<String> partitions = new ArrayList<>();
                for (Map.Entry<String, String> entry : partitionValues.entrySet()) {
                    partitions.add(quote(entry.getKey()) + "=" + entry.getValue());
                }
                partitionClause = "PARTITION (" + String.join(", ", partitions) + ")";
            }
            String execSql;
            if (staticPartition) {
                if (normalColumns.isEmpty()) {
                    if (skippedNullComplexColumns.isEmpty()) {
                        throw new ShellException("Hive INSERT requires at least one non-partition column");
                    }
                    execSql = ShellHiveDataUtil.nullComplexSelectInsert(qualified,
                            skippedNullComplexColumns.getFirst(), partitionClause);
                } else {
                    execSql = "INSERT INTO " + qualified + " " + partitionClause
                            + " (" + String.join(", ", normalColumns) + ") VALUES ("
                            + String.join(", ", values) + ")";
                }
            } else if (allColumns.isEmpty()) {
                execSql = ShellHiveDataUtil.nullComplexSelectInsert(qualified,
                        skippedNullComplexColumns.getFirst(), null);
            } else {
                if (!partitionValues.isEmpty()) {
                    // 分区列值为 NULL 时走动态分区写入
                    try (Statement statement = connection.createStatement()) {
                        statement.execute("SET hive.exec.dynamic.partition.mode=nonstrict");
                    }
                }
                execSql = "INSERT INTO " + qualified
                        + " (" + String.join(", ", allColumns) + ") VALUES ("
                        + String.join(", ", allValues) + ")";
            }
            this.printSql(execSql);
            try (Statement statement = connection.createStatement()) {
                int count = statement.executeUpdate(execSql);
                return Math.max(count, 1);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        throw new ShellException("Hive does not support UPDATE on non-transactional tables");
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        throw new ShellException("Hive does not support DELETE on non-transactional tables");
    }

    // ===== SQL 执行 =====

    @Override
    public ShellHiveExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (DBQueryResult result : results.getResults()) {
            if (result instanceof ShellHiveExecuteResult hiveResult) {
                return hiveResult;
            }
        }
        return null;
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        String db = this.databaseName(database);
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        if (this.isReadonly()) {
            for (String item : sqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.HIVE)) {
                    DBQueryResults<ShellHiveExecuteResult> results = new DBQueryResults<>();
                    results.setErrMsg("Hive connection is read-only: " + item.trim());
                    return results;
                }
            }
        }
        this.printSql(sql);
        DBQueryResults<ShellHiveExecuteResult> results = new DBQueryResults<>();
        String failedSql = null;
        try {
            Connection connection = this.connection(db, null);
            for (String item : sqlList) {
                if (StringUtil.isBlank(item)) {
                    continue;
                }
                String execSql = item.trim();
                failedSql = execSql;
                ShellHiveExecuteResult result = new ShellHiveExecuteResult();
                result.setContent(execSql);
                long startTime = System.nanoTime();
                try {
                    try (Statement statement = connection.createStatement()) {
                        boolean hasResult = statement.execute(execSql);
                        if (hasResult) {
                            try (ResultSet rs = statement.getResultSet()) {
                                result.parseResult(rs, connection, this.isReadonly());
                                result.setFullColumn(new DBBaseSqlParser(execSql, this.getDialect()).isFullColumn(execSql));
                                for (DBColumn column : result.getColumns()) {
                                    if (StringUtil.isBlank(column.getDbName())) {
                                        column.setDbName(db);
                                    }
                                }
                            }
                            this.resolveQueryWriteTarget(result, db);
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
        } catch (Exception ex) {
            String message = ex.getMessage();
            if (StringUtil.isBlank(message)) {
                message = ex.getClass().getSimpleName();
            }
            if (failedSql != null) {
                message = message + " [SQL: " + failedSql + "]";
            }
            results.parseError(new RuntimeException(message, ex));
        }
        return results;
    }

    /**
     * 解析查询结果的可写入目标
     * <p>
     * Hive 非 ACID 表 append-only：只有完整字段的单表查询（结果字段与表字段按顺序一致）可以直接追加记录；
     * 简单单表投影视图查询按视图写入映射追加到基表；连接、聚合、表达式等其他查询保持不可追加。
     *
     * @param result    查询结果
     * @param defaultDb 默认数据库
     */
    private void resolveQueryWriteTarget(ShellHiveExecuteResult result, String defaultDb) {
        if (result == null || result.isReadonly() || !result.isFullColumn() || StringUtil.isBlank(result.tableName())) {
            return;
        }
        String tableName = result.tableName();
        List<DBColumn> columns = result.columnList();
        if (CollectionUtil.isEmpty(columns)) {
            return;
        }
        for (DBColumn column : columns) {
            if (StringUtil.isBlank(column.getTableName())
                    || !StringUtil.equalsIgnoreCase(column.getTableName(), tableName)) {
                return;
            }
        }
        String database = this.databaseName(StringUtil.blankToDefault(result.dbName(), defaultDb));
        if (this.objectExists(database, tableName, false)) {
            List<String> tableColumns = this.queryColumnNames(database, tableName);
            if (sameQueryColumns(columns, tableColumns)) {
                result.setUpdatableTarget(tableName, null);
            }
            return;
        }
        if (this.objectExists(database, tableName, true)) {
            HiveViewUpdateMapping mapping = this.viewUpdateMapping(database, tableName, result.getColumns());
            if (mapping != null) {
                result.setUpdatableTarget(mapping.getTableName(), mapping);
            }
        }
    }

    /**
     * 读取表字段名列表
     *
     * @param database  数据库
     * @param tableName 表名
     * @return 字段名列表
     */
    private List<String> queryColumnNames(String database, String tableName) {
        List<String> names = new ArrayList<>();
        try {
            DatabaseMetaData metaData = this.connection(database, null).getMetaData();
            try (ResultSet rs = metaData.getColumns(null, database, tableName, null)) {
                while (rs.next()) {
                    String name = rs.getString("COLUMN_NAME");
                    if (StringUtil.isNotBlank(name)) {
                        names.add(name);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load Hive table columns failed: {}", ex.getMessage());
        }
        if (names.isEmpty()) {
            List<HiveColumn> tableColumns = this.<HiveColumn>selectColumns(
                    new DBColumnSelectParam(database, null, tableName));
            if (CollectionUtil.isNotEmpty(tableColumns)) {
                for (HiveColumn column : tableColumns) {
                    names.add(column.getName());
                }
            }
        }
        return names;
    }

    private static boolean sameQueryColumns(List<DBColumn> queryColumns, List<String> tableColumns) {
        if (CollectionUtil.isEmpty(queryColumns) || CollectionUtil.isEmpty(tableColumns)
                || queryColumns.size() != tableColumns.size()) {
            return false;
        }
        for (int i = 0; i < queryColumns.size(); i++) {
            if (!StringUtil.equalsIgnoreCase(queryColumns.get(i).getName(), tableColumns.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(database, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    @Override
    public void executeSqlList(String database, String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        for (String sql : sqlList) {
            if (StringUtil.isNotBlank(sql)) {
                this.executeSqlSimple(database, schema, sql);
            }
        }
    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList) {
        return this.insertBatch(database, schema, sqlList, false);
    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return 0;
        }
        String db = this.databaseName(database);
        int count = 0;
        try {
            Connection connection = this.connection(db, null);
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String statementSql = HiveDdlUtil.stripSemicolon(sql.trim());
                if (StringUtil.isBlank(statementSql)) {
                    continue;
                }
                try (Statement statement = connection.createStatement()) {
                    count += Math.max(0, statement.executeUpdate(statementSql));
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return count;
    }

    @Override
    public DBQueryResults<ShellHiveExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellHiveExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String trimmed = statement.trim();
            String explain = trimmed.toUpperCase(Locale.ROOT).startsWith("EXPLAIN")
                    ? trimmed : "EXPLAIN " + trimmed;
            DBQueryResults<? extends DBQueryResult> one = this.executeSql(dbName, schema, explain);
            if (one.getResults() != null) {
                for (DBQueryResult result : one.getResults()) {
                    result.setContent(statement);
                    if (result instanceof ShellHiveExecuteResult hiveResult) {
                        results.addResult(hiveResult);
                    }
                }
            }
            if (!one.isSuccess()) {
                results.setErrMsg(one.getErrMsg());
                break;
            }
        }
        return results;
    }

    @Override
    public DBRawQueryResults executeSqlRaw(String name, String sql) throws Exception {
        DBRawQueryResults results = new DBRawQueryResults();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String execSql : sqlList) {
            if (StringUtil.isBlank(execSql)) {
                continue;
            }
            Statement statement = this.connection(null, null).createStatement();
            boolean hasResult = statement.execute(execSql);
            results.add(statement, hasResult ? statement.getResultSet() : null);
        }
        return results;
    }

    @Override
    public DBRawQueryResults executeSqlRaw(String sql) throws Exception {
        return this.executeSqlRaw(null, sql);
    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        }
    }

    @Override
    public String selectClientCharacter() {
        return "UTF-8";
    }

    @Override
    public String selectProduct() {
        try {
            DatabaseMetaData metaData = this.connection(null, null).getMetaData();
            String product = metaData.getDatabaseProductName();
            return StringUtil.blankToDefault(product, "Apache Hive");
        } catch (Exception ex) {
            return "Apache Hive";
        }
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version;
        try (Statement statement = this.connection(null, null).createStatement();
             ResultSet rs = statement.executeQuery("SELECT version()")) {
            version = rs.next() ? rs.getString(1) : "Apache Hive";
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        this.putProperty("version", version);
        return version;
    }

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        // Hive 无外键检查开关
    }

    @Override
    public String connectName() {
        return this.shellConnect.getName();
    }

    // ===== Hive 元数据解析 =====

    /**
     * 执行 DESCRIBE FORMATTED 并返回三列原始行
     *
     * @param database 数据库
     * @param name     表/视图名称
     * @return 结果行
     */
    private List<String[]> describeFormatted(String database, String name) {
        List<String[]> rows = new ArrayList<>();
        String sql = "DESCRIBE FORMATTED " + ShellHiveHelper.qualify(this.databaseName(database), name);
        try (Statement statement = this.connection(database, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            int count = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                String[] row = new String[3];
                for (int i = 0; i < 3; i++) {
                    row[i] = i < count ? rs.getString(i + 1) : null;
                }
                rows.add(row);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return rows;
    }

    /**
     * 执行 SHOW CREATE TABLE 并拼接多行结果为完整定义
     *
     * @param database 数据库
     * @param name     对象名（表/视图）
     * @return 定义文本
     */
    private String showCreate(String database, String name) {
        String sql = "SHOW CREATE TABLE " + ShellHiveHelper.qualify(this.databaseName(database), name);
        try (Statement statement = this.connection(database, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            StringBuilder builder = new StringBuilder();
            while (rs.next()) {
                String line = rs.getString(1);
                if (line == null) {
                    continue;
                }
                if (!builder.isEmpty()) {
                    builder.append('\n');
                }
                builder.append(stripTrailing(line));
            }
            String definition = builder.toString().trim();
            if (definition.isEmpty()) {
                return null;
            }
            definition = HiveDdlUtil.normalizeShowCreateTable(definition);
            if (!definition.endsWith(";")) {
                definition = definition + ";";
            }
            return definition;
        } catch (Exception ex) {
            JulLog.debug("Read Hive create definition failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 从 CREATE VIEW 语句中提取 AS 之后的查询定义
     *
     * @param create CREATE VIEW 语句
     * @return 查询定义
     */
    private String extractViewQuery(String create) {
        if (StringUtil.isBlank(create)) {
            return null;
        }
        String text = create.trim();
        int index = -1;
        String lower = text.toLowerCase(Locale.ROOT);
        int from = lower.indexOf(" view ");
        if (from >= 0) {
            index = lower.indexOf(" as ", from);
        }
        if (index < 0) {
            index = lower.indexOf(" as ");
        }
        if (index < 0) {
            return null;
        }
        return HiveDdlUtil.stripSemicolon(text.substring(index + 4).trim());
    }

    private static String stripTrailing(String text) {
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }

    /**
     * 解析 DESCRIBE FORMATTED 的字段段、分区段与默认约束段
     *
     * @param database  数据库
     * @param tableName 表名
     * @param rows      行
     * @return 字段列表
     */
    private List<HiveColumn> parseColumnsFromDescribe(String database, String tableName, List<String[]> rows) {
        List<HiveColumn> columns = new ArrayList<>();
        Map<String, HiveColumn> byName = new LinkedHashMap<>();
        int position = 1;
        int index = 0;
        // 普通字段段：从首行到空行/第一个 # 段
        while (index < rows.size()) {
            String name = trim(rows.get(index)[0]);
            if (name.isEmpty() || name.startsWith("#")) {
                break;
            }
            HiveColumn column = this.newColumn(database, tableName, name, trim(rows.get(index)[1]),
                    trim(rows.get(index)[2]), position++, false);
            columns.add(column);
            byName.put(name.toLowerCase(Locale.ROOT), column);
            index++;
        }
        boolean partitionSection = false;
        boolean defaultsSection = false;
        String pendingDefaultColumn = null;
        for (; index < rows.size(); index++) {
            String first = trim(rows.get(index)[0]);
            String second = trim(rows.get(index)[1]);
            if (first.startsWith("#")) {
                String marker = first.toLowerCase(Locale.ROOT);
                if (marker.contains("partition information")) {
                    partitionSection = true;
                    defaultsSection = false;
                } else if (marker.contains("default constraints")) {
                    partitionSection = false;
                    defaultsSection = true;
                } else if (marker.contains("detailed table") || marker.contains("storage information")
                        || marker.contains("view information") || marker.contains("sort columns")
                        || marker.contains("general information")) {
                    partitionSection = false;
                    defaultsSection = false;
                }
                pendingDefaultColumn = null;
                continue;
            }
            if (first.isEmpty() && second.isEmpty()) {
                pendingDefaultColumn = null;
                continue;
            }
            if (partitionSection) {
                if (first.isEmpty()) {
                    continue;
                }
                String lower = first.toLowerCase(Locale.ROOT);
                HiveColumn column = byName.get(lower);
                if (column == null) {
                    column = this.newColumn(database, tableName, first, second, trim(rows.get(index)[2]),
                            position++, true);
                    columns.add(column);
                    byName.put(lower, column);
                } else {
                    column.setPartition(true);
                }
                continue;
            }
            if (defaultsSection) {
                String firstLower = first.toLowerCase(Locale.ROOT);
                String secondLower = second.toLowerCase(Locale.ROOT);
                if (firstLower.startsWith("column name:")) {
                    pendingDefaultColumn = first.substring("Column Name:".length()).trim();
                    if (secondLower.startsWith("default value:")) {
                        String value = second.substring("Default Value:".length()).trim();
                        this.applyDefaultValue(byName, pendingDefaultColumn, value);
                        pendingDefaultColumn = null;
                    }
                } else if (firstLower.startsWith("default value:")) {
                    String value = first.substring("Default Value:".length()).trim();
                    this.applyDefaultValue(byName, pendingDefaultColumn, value);
                    pendingDefaultColumn = null;
                } else if (secondLower.startsWith("default value:")) {
                    String value = second.substring("Default Value:".length()).trim();
                    this.applyDefaultValue(byName, pendingDefaultColumn, value);
                    pendingDefaultColumn = null;
                }
                continue;
            }
            // 其它段（Detailed Table Information / Storage Information 等）
            if (first.toLowerCase(Locale.ROOT).startsWith("column name:")) {
                pendingDefaultColumn = first.substring("Column Name:".length()).trim();
                if (second.toLowerCase(Locale.ROOT).startsWith("default value:")) {
                    String value = second.substring("Default Value:".length()).trim();
                    this.applyDefaultValue(byName, pendingDefaultColumn, value);
                    pendingDefaultColumn = null;
                }
            } else if (second.toLowerCase(Locale.ROOT).startsWith("default value:") && pendingDefaultColumn != null) {
                // 部分 Hive 版本将默认约束直接排在 Constraints 段
                String value = second.substring("Default Value:".length()).trim();
                HiveColumn column = byName.get(pendingDefaultColumn.toLowerCase(Locale.ROOT));
                if (column != null && StringUtil.isNotBlank(value)) {
                    column.setDefaultValue(value);
                }
                pendingDefaultColumn = null;
            }
        }
        return columns;
    }

    private void applyDefaultValue(Map<String, HiveColumn> byName, String columnName, String value) {
        if (StringUtil.isBlank(columnName) || StringUtil.isBlank(value)) {
            return;
        }
        HiveColumn column = byName.get(columnName.toLowerCase(Locale.ROOT));
        if (column != null) {
            column.setDefaultValue(value);
        }
    }

    private HiveColumn newColumn(String database, String tableName, String name, String typeName,
                                 String comment, int position, boolean partition) {
        HiveColumn column = new HiveColumn(name);
        column.setDbName(database);
        column.setTableName(tableName);
        column.setPosition(position);
        ShellHiveColumnUtil.applyType(column, typeName);
        column.setComment(StringUtil.isBlank(comment) ? null : comment);
        column.setNullable(true);
        column.setAutoIncrement(false);
        column.setPrimaryKey(false);
        column.setGenerated(false);
        column.setPartition(partition);
        return column;
    }

    /**
     * 表/视图的 DESCRIBE FORMATTED 附加信息
     */
    private static final class DescribeInfo {

        private boolean external;

        private String location;

        private String storedAs;

        private String comment;

        private String viewOriginalQuery;

        private final Map<String, String> tblProperties = new LinkedHashMap<>();
    }

    /**
     * 解析 DESCRIBE FORMATTED 的详细信息段（表类型、位置、存储格式、表参数、视图原始查询）
     *
     * @param rows 行
     * @return 附加信息
     */
    private DescribeInfo parseDescribeInfo(List<String[]> rows) {
        DescribeInfo info = new DescribeInfo();
        String section = "";
        boolean inTableParameters = false;
        String serde = null;
        String inputFormat = null;
        for (String[] row : rows) {
            String first = trim(row[0]);
            String second = trim(row[1]);
            String third = trim(row[2]);
            if (first.startsWith("#")) {
                section = first.toLowerCase(Locale.ROOT);
                inTableParameters = false;
                continue;
            }
            if (first.isEmpty() && second.isEmpty() && third.isEmpty()) {
                inTableParameters = false;
                continue;
            }
            if (inTableParameters) {
                if (first.isEmpty() && !second.isEmpty()) {
                    info.tblProperties.put(second, third);
                } else {
                    inTableParameters = false;
                }
            }
            if (first.equalsIgnoreCase("Table Parameters:")) {
                inTableParameters = true;
                continue;
            }
            if (first.equalsIgnoreCase("Table Type:")) {
                info.external = "EXTERNAL_TABLE".equalsIgnoreCase(second);
            } else if (first.equalsIgnoreCase("Location:")) {
                info.location = second;
            } else if (first.equalsIgnoreCase("SerDe Library:")) {
                serde = second;
            } else if (first.equalsIgnoreCase("InputFormat:")) {
                inputFormat = second;
            } else if (first.equalsIgnoreCase("Original Query:") && section.contains("view")) {
                info.viewOriginalQuery = second;
            }
        }
        info.storedAs = HiveDdlUtil.storageFormatOf(serde, inputFormat);
        info.comment = info.tblProperties.get("comment");
        Map<String, String> editable = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : info.tblProperties.entrySet()) {
            String key = entry.getKey();
            if (INTERNAL_TABLE_PARAMETERS.contains(key)) {
                continue;
            }
            editable.put(key, entry.getValue());
        }
        info.tblProperties.clear();
        info.tblProperties.putAll(editable);
        return info;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String safeString(ResultSet rs, String column) {
        try {
            String value = rs.getString(column);
            return StringUtil.isBlank(value) ? null : value.trim();
        } catch (Exception ex) {
            return null;
        }
    }
}
