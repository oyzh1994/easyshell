package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.generator.ClickhouseDdlUtil;
import cn.oyzh.easyshell.clickhouse.generator.view.ClickhouseViewCreateSqlGenerator;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseDatabase;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseIndex;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseViewUpdateMapping;
import cn.oyzh.easyshell.db.ShellViewDefinitionUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.clickhouse.ShellClickhouseExecuteResult;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseColumnUtil;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseDataUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.sql.DBBaseSqlParser;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * ClickHouse 原生专用客户端。
 * <p>
 * 不经过通用 JDBC 兼容客户端：直接通过 ClickHouse JDBC 驱动读取 {@code system.*} 元数据，
 * 作用域为数据库（database，无 schema 层级），DDL 按 ClickHouse 的 MergeTree、
 * 数据跳过索引（data skipping index）语义生成。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseClient implements ShellBaseClient, DBClient {

    private static final Pattern VIEW_AS_PATTERN = Pattern.compile("(?is)\\s+AS\\s+");

    private static final Pattern VIEW_ALIAS_PATTERN = Pattern.compile(
            "(?is)^(.*?)\\s+AS\\s+(`(?:``|[^`])++`|\"(?:\"\"|[^\"])++\"|[A-Za-z_][A-Za-z0-9_$]*)\\s*$");

    private static final Pattern VIEW_IMPLICIT_ALIAS_PATTERN = Pattern.compile(
            "(?is)^(.*?)\\s+(`(?:``|[^`])++`|\"(?:\"\"|[^\"])++\"|[A-Za-z_][A-Za-z0-9_$]*)\\s*$");

    private static final Pattern SIMPLE_IDENTIFIER_PATTERN = Pattern.compile(
            "^(?:`(?:``|[^`])++`|\"(?:\"\"|[^\"])++\"|[A-Za-z_][A-Za-z0-9_$]*)"
                    + "(?:\\s*\\.\\s*(?:`(?:``|[^`])++`|\"(?:\"\"|[^\"])++\"|[A-Za-z_][A-Za-z0-9_$]*))*+$");

    private final ShellConnect shellConnect;

    protected volatile ShellClickhouseConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    public ShellClickhouseClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.CLICKHOUSE;
    }

    @Override
    public Connection connection(String database, String schema) throws Exception {
        String db = this.databaseName(database);
        Connection connection = this.getConnManager().connection(db);
        if (connection == null || connection.isClosed()) {
            connection = this.getConnManager().newConnection(db);
        }
        this.getConnManager().recordScope(db, null);
        return connection;
    }

    @Override
    public synchronized ShellClickhouseConnManager getConnManager() {
        ShellClickhouseConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellClickhouseHelper.connConfig(this.shellConnect));
            this.connManager = manager;
        }
        return manager;
    }

    protected ShellClickhouseConnManager createConnManager() {
        return new ShellClickhouseConnManager();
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
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.connManager.connection();
            return connection != null && !connection.isClosed() && connection.isValid(1);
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
            if (connection == null || !connection.isValid(Math.max(1, timeout / 1000))) {
                throw new ShellException("ClickHouse connection is invalid");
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
            JulLog.warn("ClickHouse client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("ClickHouse client close error", ex);
        } finally {
            this.connManager = null;
            this.state.set(ShellConnState.CLOSED);
            ShellClientChecker.remove(this);
            this.removeStateListener(this.stateListener);
            this.stateListenerRegistered = false;
        }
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
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.getDialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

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
        return ShellClickhouseHelper.databaseName(this.shellConnect);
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
        return ClickhouseDdlUtil.quote(name);
    }

    private String tableQualified(String database, String tableName) {
        return ClickhouseDdlUtil.qualified(this.databaseName(database), tableName);
    }

    private void checkWritable() {
        if (this.isReadonly()) {
            throw new ShellException("ClickHouse connection is read-only");
        }
    }

    // ===== 数据库 =====

    @Override
    public <T extends DBDatabase> List<T> selectDatabases() {
        List<T> databases = new ArrayList<>();
        String sql = "SELECT name, comment FROM system.databases ORDER BY name";
        try (Statement statement = this.connection(null, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                ClickhouseDatabase database = new ClickhouseDatabase();
                database.setName(rs.getString("name"));
                database.setComment(getString(rs, "comment"));
                database.setEncoding("UTF-8");
                databases.add((T) database);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return databases;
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
    public ClickhouseDatabase database(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        for (DBDatabase database : this.selectDatabases()) {
            if (StringUtil.equals(database.getName(), name)) {
                return (ClickhouseDatabase) database;
            }
        }
        return null;
    }

    /**
     * 获取数据库排序规则（ClickHouse 无排序规则）
     *
     * @param dbName 数据库名称
     * @return 排序规则
     */
    public String databaseCollation(String dbName) {
        return null;
    }

    /**
     * 判断表是否存在主键
     *
     * @param table 表
     * @return 是否存在
     */
    public boolean existPrimaryKey(DBTable table) {
        if (table == null || StringUtil.isBlank(table.getName())) {
            return false;
        }
        String database = this.databaseName(table.getDbName());
        String sql = "SELECT count() FROM system.columns WHERE database = ? AND table = ? AND is_in_primary_key = 1";
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql)) {
            ps.setString(1, database);
            ps.setString(2, table.getName());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (Exception ex) {
            return false;
        }
    }
    @Override
    public boolean existDatabase(String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        String sql = "SELECT count() FROM system.databases WHERE name = ?";
        return this.queryLongSafe(sql, name.trim()) > 0;
    }

    @Override
    public DBDatabase newDatabase() {
        return new ClickhouseDatabase();
    }

    @Override
    public boolean supportDatabaseComment() {
        return true;
    }

    @Override
    public boolean supportDatabaseCommentUpdate() {
        return true;
    }

    @Override
    public void createDatabase(DBDatabase database) {
        this.checkWritable();
        if (database == null || StringUtil.isBlank(database.getName())) {
            throw new IllegalArgumentException("ClickHouse database name is empty");
        }
        StringBuilder sql = new StringBuilder("CREATE DATABASE ").append(quote(database.getName().trim()));
        if (StringUtil.isNotBlank(database.getComment())) {
            sql.append(" COMMENT ").append(ClickhouseDdlUtil.literal(database.getComment()));
        }
        String current = this.getConnManager().currentDatabase();
        this.executeSqlSimple(ShellClickhouseHelper.DEFAULT_DATABASE, null, sql.toString());
        if (StringUtil.isNotBlank(current)) {
            this.getConnManager().recordScope(current, null);
        }
    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        this.checkWritable();
        if (database == null || StringUtil.isBlank(database.getName())) {
            return false;
        }
        String original = StringUtil.blankToDefault(database.originalName(), database.getName());
        List<String> statements = new ArrayList<>();
        if (!StringUtil.equals(original, database.getName())) {
            statements.add("RENAME DATABASE " + quote(original) + " TO " + quote(database.getName()));
        }
        if (StringUtil.isNotBlank(database.getComment())) {
            statements.add("ALTER DATABASE " + quote(database.getName()) + " MODIFY COMMENT "
                    + ClickhouseDdlUtil.literal(database.getComment()));
        }
        if (!statements.isEmpty()) {
            String current = this.getConnManager().currentDatabase();
            this.executeSqlList(ShellClickhouseHelper.DEFAULT_DATABASE, null, statements);
            if (StringUtil.equalsIgnoreCase(current, original)) {
                this.getConnManager().recordScope(database.getName(), null);
            } else if (StringUtil.isNotBlank(current)) {
                this.getConnManager().recordScope(current, null);
            }
        }
        return true;
    }

    @Override
    public boolean dropDatabase(String database) {
        this.checkWritable();
        if (StringUtil.isBlank(database)) {
            throw new IllegalArgumentException("ClickHouse database name is empty");
        }
        String current = this.getConnManager().currentDatabase();
        this.executeSqlSimple(ShellClickhouseHelper.DEFAULT_DATABASE, null, "DROP DATABASE IF EXISTS " + quote(database));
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
        if (StringUtil.isNotBlank(param.getTableName())) {
            for (T table : tables) {
                if (StringUtil.equalsIgnoreCase(table.getName(), param.getTableName())) {
                    return table;
                }
            }
        }
        return tables.getFirst();
    }

    @Override
    public <T extends DBTable> List<T> selectTables(DBTableSelectParam param) {
        String database = this.databaseName(param == null ? null : param.getDbName());
        StringBuilder sql = new StringBuilder("SELECT name, engine, total_rows, comment, create_table_query, "
                + "sorting_key, partition_key, primary_key, sampling_key FROM system.tables "
                + "WHERE database = ? AND engine NOT IN ('View', 'MaterializedView', 'Dictionary')");
        if (param != null && StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND name = ?");
        }
        sql.append(" ORDER BY name");
        List<T> tables = new ArrayList<>();
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, database);
            if (param != null && StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(index, param.getTableName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClickhouseTable table = new ClickhouseTable();
                    String name = rs.getString("name");
                    table.setDbName(database);
                    table.setName(name);
                    String createSql = rs.getString("create_table_query");
                    table.setEngine(rs.getString("engine"));
                    table.setComment(getString(rs, "comment"));
                    table.setDefinition(ClickhouseDdlUtil.stripSemicolon(createSql));
                    table.setOrderBy(StringUtil.blankToDefault(rs.getString("sorting_key"),
                            ClickhouseDdlUtil.parseOrderBy(createSql)));
                    table.setPartitionBy(StringUtil.blankToDefault(rs.getString("partition_key"),
                            ClickhouseDdlUtil.parsePartitionBy(createSql)));
                    table.setPrimaryKeyExpression(rs.getString("primary_key"));
                    table.setSampleBy(rs.getString("sampling_key"));
                    table.setTtl(ClickhouseDdlUtil.parseTtl(createSql));
                    table.setSettings(ClickhouseDdlUtil.parseSettings(createSql));
                    table.setTotalRows(getLong(rs, "total_rows"));
                    if (param != null && param.isFull()) {
                        List<ClickhouseColumn> columns = this.selectColumns(
                                new DBColumnSelectParam(database, null, name));
                        table.setColumns(columns);
                    }
                    tables.add((T) table);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return tables;
    }

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        String database = this.databaseName(param.getDbName());
        StringBuilder sql = new StringBuilder("SELECT name, position, type, default_kind, default_expression, "
                + "comment, is_in_primary_key FROM system.columns WHERE database = ? AND table = ?");
        sql.append(" ORDER BY position");
        List<T> columns = new ArrayList<>();
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql.toString())) {
            ps.setString(1, database);
            ps.setString(2, param.getTableName());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClickhouseColumn column = new ClickhouseColumn();
                    String name = rs.getString("name");
                    String rawType = rs.getString("type");
                    column.setDbName(database);
                    column.setTableName(param.getTableName());
                    column.setName(name);
                    column.setPosition(getInt(rs, "position"));
                    column.setType(ShellClickhouseColumnUtil.normalizeType(rawType));
                    column.setNullable(ShellClickhouseColumnUtil.isNullableType(rawType));
                    column.setComment(getString(rs, "comment"));
                    String defaultKind = getString(rs, "default_kind");
                    String defaultExpression = getString(rs, "default_expression");
                    boolean generated = "MATERIALIZED".equalsIgnoreCase(defaultKind) || "ALIAS".equalsIgnoreCase(defaultKind);
                    column.setGenerated(generated);
                    if (generated) {
                        column.setGeneratedExpression(defaultExpression);
                    } else if ("DEFAULT".equalsIgnoreCase(defaultKind) && StringUtil.isNotBlank(defaultExpression)) {
                        column.setDefaultValue(defaultExpression);
                    }
                    column.setPrimaryKey(getInt(rs, "is_in_primary_key") != null && getInt(rs, "is_in_primary_key") == 1);
                    Integer size = ShellClickhouseColumnUtil.parseSize(rawType);
                    if (size != null) {
                        column.setSize(size);
                    }
                    columns.add((T) column);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        if (columns.isEmpty()) {
            return (List<T>) this.selectColumnsByQuery(database, param.getTableName());
        }
        return columns;
    }

    private List<DBColumn> selectColumnsByQuery(String database, String tableName) {
        List<DBColumn> columns = new ArrayList<>();
        String sql = "SELECT * FROM " + ClickhouseDdlUtil.qualified(database, tableName) + " LIMIT 0";
        try (Statement statement = this.connection(database, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            ResultSetMetaData metaData = rs.getMetaData();
            for (int i = 1; i <= metaData.getColumnCount(); i++) {
                ClickhouseColumn column = new ClickhouseColumn();
                String typeName = metaData.getColumnTypeName(i);
                column.setDbName(database);
                column.setTableName(tableName);
                column.setName(metaData.getColumnLabel(i));
                column.setPosition(i);
                column.setType(ShellClickhouseColumnUtil.normalizeType(typeName));
                column.setNullable(ShellClickhouseColumnUtil.isNullableType(typeName));
                columns.add(column);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return columns;
    }

    @Override
    public String showCreateTable(DBTable table) {
        if (table == null) {
            return null;
        }
        String database = this.databaseName(table.getDbName());
        String sql = "SELECT create_table_query FROM system.tables WHERE database = ? AND name = ?";
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql)) {
            ps.setString(1, database);
            ps.setString(2, table.getName());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String definition = ClickhouseDdlUtil.stripSemicolon(rs.getString(1));
                    if (StringUtil.isNotBlank(definition)) {
                        return definition + ";";
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read ClickHouse table DDL failed: {}", ex.getMessage());
        }
        List<ClickhouseColumn> columns = this.selectColumns(new DBColumnSelectParam(database, null, table.getName()));
        String engine = table instanceof ClickhouseTable clickhouseTable ? clickhouseTable.getEngine() : "MergeTree";
        String orderBy = table instanceof ClickhouseTable clickhouseTable ? clickhouseTable.getOrderBy() : null;
        return ClickhouseDdlUtil.tableDefinition(database, table.getName(), columns,
                engine, orderBy, null, null, null, null, null, table.getComment()) + ";";
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("ClickHouse table create parameter is empty");
        }
        DBTable table = param.getTable();
        String database = this.databaseName(param.getDbName());
        String tableName = StringUtil.blankToDefault(param.tableName(), table.getName());
        List<? extends DBColumn> columns = param.getColumns();
        ClickhouseTable clickhouseTable = table instanceof ClickhouseTable value ? value : null;
        String definition = ClickhouseDdlUtil.tableDefinition(database, tableName, columns,
                clickhouseTable == null ? null : clickhouseTable.getEngine(),
                clickhouseTable == null ? null : clickhouseTable.getOrderBy(),
                clickhouseTable == null ? null : clickhouseTable.getPartitionBy(),
                clickhouseTable == null ? null : clickhouseTable.getPrimaryKeyExpression(),
                clickhouseTable == null ? null : clickhouseTable.getSampleBy(),
                clickhouseTable == null ? null : clickhouseTable.getTtl(),
                clickhouseTable == null ? null : clickhouseTable.getSettings(),
                clickhouseTable == null ? null : clickhouseTable.getComment());
        this.executeSqlSimple(database, null, definition);
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String indexSql = ClickhouseDdlUtil.addIndexDefinition(database, tableName, index);
                if (StringUtil.isNotBlank(indexSql)) {
                    this.executeSqlSimple(database, null, indexSql);
                }
            }
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("ClickHouse table alter parameter is empty");
        }
        DBTable table = param.getTable();
        String database = this.databaseName(param.getDbName());
        String originalName = StringUtil.blankToDefault(table.originalName(), param.tableName());
        String newName = StringUtil.blankToDefault(param.tableName(), table.getName());
        if (StringUtil.isBlank(originalName)) {
            originalName = newName;
        }
        List<ClickhouseColumn> existing = this.selectColumns(new DBColumnSelectParam(database, null, originalName));
        Map<String, ClickhouseColumn> existingMap = new LinkedHashMap<>();
        for (ClickhouseColumn column : existing) {
            existingMap.put(column.getName().toLowerCase(Locale.ROOT), column);
        }
        String qualified = ClickhouseDdlUtil.qualified(database, originalName);
        List<String> statements = new ArrayList<>();
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column == null) {
                    continue;
                }
                String originalColumn = StringUtil.blankToDefault(column.originalName(), column.getName());
                if (column.isDeleted()) {
                    statements.add("ALTER TABLE " + qualified + " DROP COLUMN IF EXISTS " + quote(originalColumn));
                    continue;
                }
                // 重命名字段的数据库原名保存在 originalName，必须按原名匹配已有字段，不能按新名匹配
                ClickhouseColumn old = existingMap.get(originalColumn.toLowerCase(Locale.ROOT));
                if (old == null) {
                    old = existingMap.get(column.getName().toLowerCase(Locale.ROOT));
                }
                if (column.isCreated() || old == null) {
                    statements.add("ALTER TABLE " + qualified + " ADD COLUMN IF NOT EXISTS "
                            + ClickhouseDdlUtil.columnDefinition(column));
                    continue;
                }
                if (!StringUtil.equals(originalColumn, column.getName())) {
                    statements.add("ALTER TABLE " + qualified + " RENAME COLUMN "
                            + quote(originalColumn) + " TO " + quote(column.getName()));
                }
                if (this.columnDefinitionChanged(column, old)) {
                    statements.add("ALTER TABLE " + qualified + " MODIFY COLUMN "
                            + ClickhouseDdlUtil.columnDefinition(column));
                }
            }
        }
        if (param.hasIndex() && param.getIndexes() != null) {
            List<ClickhouseIndex> currentIndexes = this.selectIndexes(this.indexesParam(database, null, originalName));
            Map<String, ClickhouseIndex> currentIndexMap = new LinkedHashMap<>();
            for (ClickhouseIndex index : currentIndexes) {
                currentIndexMap.put(StringUtil.blankToDefault(index.getName(), "").toLowerCase(Locale.ROOT), index);
            }
            for (DBIndex index : param.getIndexes()) {
                if (index == null) {
                    continue;
                }
                String key = StringUtil.blankToDefault(index.originalName(), index.getName());
                if (index.isDeleted()) {
                    String drop = ClickhouseDdlUtil.dropIndexDefinition(database, originalName, key);
                    if (StringUtil.isNotBlank(drop)) {
                        statements.add(drop);
                    }
                    continue;
                }
                ClickhouseIndex old = currentIndexMap.remove(StringUtil.blankToDefault(key, "").toLowerCase(Locale.ROOT));
                if (old == null || index.isCreated() || index.isNameChanged() || index.isColumnsChanged()) {
                    if (old != null) {
                        String drop = ClickhouseDdlUtil.dropIndexDefinition(database, originalName, old.getName());
                        if (StringUtil.isNotBlank(drop)) {
                            statements.add(drop);
                        }
                    }
                    String add = ClickhouseDdlUtil.addIndexDefinition(database, originalName, index);
                    if (StringUtil.isNotBlank(add)) {
                        statements.add(add);
                    }
                }
            }
            for (ClickhouseIndex old : currentIndexMap.values()) {
                String drop = ClickhouseDdlUtil.dropIndexDefinition(database, originalName, old.getName());
                if (StringUtil.isNotBlank(drop)) {
                    statements.add(drop);
                }
            }
        }
        if (!StringUtil.equalsIgnoreCase(originalName, newName)) {
            statements.add("RENAME TABLE " + ClickhouseDdlUtil.qualified(database, originalName)
                    + " TO " + ClickhouseDdlUtil.qualified(database, newName));
        }
        String targetTable = StringUtil.equalsIgnoreCase(originalName, newName) ? originalName : newName;
        if (table instanceof ClickhouseTable clickhouseTable) {
            String ttlSql = ClickhouseDdlUtil.ttlDefinition(database, targetTable,
                    clickhouseTable.getOriginalDataString("ttl"), clickhouseTable.getTtl());
            if (StringUtil.isNotBlank(ttlSql)) {
                statements.add(ttlSql);
            }
            statements.addAll(ClickhouseDdlUtil.settingsDefinitions(database, targetTable,
                    clickhouseTable.getOriginalDataString("settings"), clickhouseTable.getSettings()));
        }
        if (table.isCommentChanged()) {
            statements.add(ClickhouseDdlUtil.commentDefinition(database, targetTable, table.getComment()));
        }
        this.executeSqlList(database, null, statements);
    }

    private boolean columnDefinitionChanged(DBColumn column, ClickhouseColumn old) {
        if (StringUtil.isBlank(column.originalName())) {
            return column.isColumnChanged();
        }
        return !StringUtil.equals(old.getName(), column.getName())
                || !StringUtil.equals(old.getType(), column.getType())
                || old.isNullable() != column.isNullable()
                || !StringUtil.equals(String.valueOf(old.getDefaultValue()), String.valueOf(column.getDefaultValue()))
                || !StringUtil.equals(old.getComment(), column.getComment())
                || old.isGenerated() != column.isGenerated();
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        this.executeSqlSimple(database, null, "RENAME TABLE "
                + ClickhouseDdlUtil.qualified(database, param.getName()) + " TO "
                + ClickhouseDdlUtil.qualified(database, param.getNewName()));
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        this.executeSqlSimple(database, null, "CREATE TABLE "
                + ClickhouseDdlUtil.qualified(database, param.getNewName()) + " AS "
                + ClickhouseDdlUtil.qualified(database, param.getName()));
        return param.getNewName();
    }

    @Override
    public void clearTable(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "ALTER TABLE "
                + ClickhouseDdlUtil.qualified(database, object.getName()) + " DELETE WHERE 1");
    }

    @Override
    public void truncateTable(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "TRUNCATE TABLE "
                + ClickhouseDdlUtil.qualified(database, object.getName()));
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "DROP TABLE "
                + ClickhouseDdlUtil.qualified(database, object.getName()));
    }

    @Override
    public void dropTableIfExists(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "DROP TABLE IF EXISTS "
                + ClickhouseDdlUtil.qualified(database, object.getName()));
    }

    @Override
    public boolean existTable(DBTable object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return false;
        }
        String database = this.databaseName(object.getDbName());
        String sql = "SELECT count() FROM system.tables WHERE database = ? AND name = ?";
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql)) {
            ps.setString(1, database);
            ps.setString(2, object.getName());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 视图 =====

    @Override
    public <T extends DBView> T selectView(DBViewSelectParam param) {
        List<T> views = this.selectViews(param);
        if (CollectionUtil.isEmpty(views)) {
            return null;
        }
        if (StringUtil.isNotBlank(param.getViewName())) {
            for (T view : views) {
                if (StringUtil.equalsIgnoreCase(view.getName(), param.getViewName())) {
                    return view;
                }
            }
        }
        return views.getFirst();
    }

    @Override
    public <T extends DBView> List<T> selectViews(DBViewSelectParam param) {
        String database = this.databaseName(param == null ? null : param.getDbName());
        StringBuilder sql = new StringBuilder("SELECT name, comment, engine, create_table_query FROM system.tables "
                + "WHERE database = ? AND engine IN ('View', 'MaterializedView')");
        if (param != null && StringUtil.isNotBlank(param.getViewName())) {
            sql.append(" AND name = ?");
        }
        sql.append(" ORDER BY name");
        List<T> views = new ArrayList<>();
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, database);
            if (param != null && StringUtil.isNotBlank(param.getViewName())) {
                ps.setString(index, param.getViewName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClickhouseView view = new ClickhouseView();
                    String name = rs.getString("name");
                    String createSql = rs.getString("create_table_query");
                    view.setDbName(database);
                    view.setName(name);
                    view.setComment(getString(rs, "comment"));
                    view.setEngine(getString(rs, "engine"));
                    view.setDefinition(unwrapViewSql(createSql));
                    view.setCreateDefinition(StringUtil.isBlank(createSql) ? null
                            : ClickhouseDdlUtil.stripSemicolon(createSql) + ";");
                    view.setUpdatable(false);
                    if (param != null && param.isFull()) {
                        try {
                            DBColumns<ClickhouseColumn> columns = new DBColumns<>(this.<ClickhouseColumn>selectColumns(
                                    new DBColumnSelectParam(database, null, name)));
                            view.setColumns(columns);
                            this.applyViewUpdateMapping(view, columns);
                        } catch (Exception ex) {
                            JulLog.warn("Load ClickHouse view columns failed: {}", ex.getMessage());
                        }
                    }
                    views.add((T) view);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return views;
    }

    /**
     * 解析简单视图到基表的更新映射
     *
     * @param dbName      数据库名称
     * @param viewName    视图名称
     * @param viewColumns 视图字段
     * @return 更新映射；复杂视图或解析失败返回 null
     */
    public ClickhouseViewUpdateMapping viewUpdateMapping(String dbName, String viewName,
                                                         DBColumns<?> viewColumns) {
        try {
            return this.resolveViewUpdateMapping(this.connection(dbName, null),
                    dbName, viewName, viewColumns);
        } catch (Exception ex) {
            JulLog.debug("Resolve clickhouse view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 应用视图更新映射并标记虚拟只读字段与主键
     *
     * @param view    视图
     * @param columns 视图字段
     */
    private void applyViewUpdateMapping(ClickhouseView view, DBColumns<ClickhouseColumn> columns) {
        try {
            ClickhouseViewUpdateMapping mapping = this.resolveViewUpdateMapping(
                    this.connection(view.getDbName(), null), view.getDbName(), view.getName(), columns);
            if (mapping != null) {
                view.setUpdateMapping(mapping);
                mapping.applyTo(columns);
            }
        } catch (Exception ex) {
            JulLog.debug("Apply clickhouse view update mapping failed: {}", ex.getMessage());
        }
    }

    /**
     * 解析单表纯字段投影视图到基表的字段映射
     * <p>
     * ClickHouse 普通视图不保存数据且不支持直接对视图执行 DML。
     * 仅单表、单 SELECT、MergeTree 系引擎且具备单列简单主键的纯字段投影
     * 视图允许写回基表，其余复杂视图保持只读。
     *
     * @param connection  数据库连接
     * @param dbName      数据库名称
     * @param viewName    视图名称
     * @param viewColumns 视图字段
     * @return 更新映射；不满足条件时返回 null
     * @throws Exception 查询元数据异常
     */
    private ClickhouseViewUpdateMapping resolveViewUpdateMapping(Connection connection, String dbName,
                                                                 String viewName, DBColumns<?> viewColumns)
            throws Exception {
        if (connection == null || StringUtil.isBlank(dbName) || StringUtil.isBlank(viewName)
                || CollectionUtil.isEmpty(viewColumns)) {
            return null;
        }
        String engine;
        String createSql;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT engine, create_table_query FROM system.tables WHERE database = ? AND name = ?")) {
            statement.setString(1, dbName);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                engine = resultSet.getString("engine");
                createSql = resultSet.getString("create_table_query");
            }
        }
        // 物化视图等非普通视图保持只读
        if (!"View".equalsIgnoreCase(engine)) {
            return null;
        }
        String definition = unwrapViewSql(createSql);
        if (StringUtil.isBlank(definition)) {
            return null;
        }
        String[] source = ShellViewDefinitionUtil.sourceTable(definition, dbName);
        if (source == null || StringUtil.isBlank(source[0]) || StringUtil.isBlank(source[1])) {
            return null;
        }
        String sourceDb = source[0];
        String sourceTable = source[1];
        // 记录页写入仍使用当前库名，跨库简单视图保守保持只读，避免写错目标
        if (!StringUtil.equalsIgnoreCase(sourceDb, dbName)) {
            return null;
        }
        String sourceEngine;
        String primaryKeyExpression;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT engine, primary_key FROM system.tables WHERE database = ? AND name = ?")) {
            statement.setString(1, sourceDb);
            statement.setString(2, sourceTable);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                sourceEngine = resultSet.getString("engine");
                primaryKeyExpression = resultSet.getString("primary_key");
            }
        }
        // 仅 MergeTree 系引擎支持 ALTER TABLE UPDATE/DELETE 变更
        if (sourceEngine == null || !sourceEngine.toLowerCase(Locale.ROOT).endsWith("mergetree")) {
            return null;
        }
        List<ClickhouseColumn> sourceColumns = this.selectColumns(
                new DBColumnSelectParam(sourceDb, null, sourceTable));
        List<ClickhouseColumn> primaryKeys = sourceColumns.stream()
                .filter(DBColumn::isPrimaryKey).toList();
        // 记录编辑页按单列主键定位，复合主键/无主键/表达式主键视图保持只读
        if (primaryKeys.size() != 1 || !isSimplePrimaryKey(primaryKeyExpression, primaryKeys.get(0).getName())) {
            return null;
        }
        ClickhouseColumn sourcePrimaryKey = primaryKeys.get(0);
        if (sourcePrimaryKey.isGenerated()) {
            return null;
        }
        List<String> expressions = ShellViewDefinitionUtil.selectExpressions(definition);
        if (expressions.isEmpty()) {
            return null;
        }
        Map<String, String> mappings = new LinkedHashMap<>();
        Map<String, String> virtualColumns = new LinkedHashMap<>();
        if (expressions.size() == 1 && isStarExpression(expressions.get(0))) {
            if (sourceColumns.size() != viewColumns.size()) {
                return null;
            }
            for (int index = 0; index < viewColumns.size(); index++) {
                ClickhouseColumn viewColumn = (ClickhouseColumn) viewColumns.get(index);
                ClickhouseColumn sourceColumn = sourceColumns.get(index);
                if (sourceColumn.isGenerated()) {
                    virtualColumns.put(viewColumn.getName(),
                            StringUtil.blankToDefault(sourceColumn.getGeneratedExpression(), sourceColumn.getName()));
                } else {
                    mappings.put(viewColumn.getName(), sourceColumn.getName());
                }
            }
        } else {
            if (expressions.size() != viewColumns.size()) {
                return null;
            }
            for (int index = 0; index < expressions.size(); index++) {
                String expression = expressions.get(index).trim();
                String sourceExpression = expression;
                String outputName = null;
                Matcher aliasMatcher = VIEW_ALIAS_PATTERN.matcher(expression);
                if (aliasMatcher.matches()) {
                    sourceExpression = aliasMatcher.group(1).trim();
                    outputName = lastIdentifier(aliasMatcher.group(2));
                } else {
                    Matcher implicitMatcher = VIEW_IMPLICIT_ALIAS_PATTERN.matcher(expression);
                    if (implicitMatcher.matches() && simpleColumnName(implicitMatcher.group(1)) != null) {
                        sourceExpression = implicitMatcher.group(1).trim();
                        outputName = lastIdentifier(implicitMatcher.group(2));
                    }
                }
                String sourceColumnName = simpleColumnName(sourceExpression);
                ClickhouseColumn sourceColumn = findColumn(sourceColumns, sourceColumnName);
                if (sourceColumn != null) {
                    String viewColumnName = StringUtil.blankToDefault(outputName, sourceColumn.getName());
                    ClickhouseColumn viewColumn = findColumn(viewColumns, viewColumnName);
                    if (viewColumn == null || containsKeyIgnoreCase(mappings, viewColumn.getName())
                            || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                        return null;
                    }
                    if (sourceColumn.isGenerated()) {
                        // 基表生成列在视图中仍不可写，按虚拟只读列处理
                        virtualColumns.put(viewColumn.getName(),
                                StringUtil.blankToDefault(sourceColumn.getGeneratedExpression(), sourceExpression));
                    } else if (containsValueIgnoreCase(mappings, sourceColumn.getName())) {
                        return null;
                    } else {
                        mappings.put(viewColumn.getName(), sourceColumn.getName());
                    }
                } else {
                    // 表达式列保留展示，但不参与写回
                    String viewColumnName = StringUtil.blankToDefault(outputName,
                            index < viewColumns.size() ? viewColumns.get(index).getName() : null);
                    ClickhouseColumn viewColumn = findColumn(viewColumns, viewColumnName);
                    if (viewColumn == null || containsKeyIgnoreCase(mappings, viewColumn.getName())
                            || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                        return null;
                    }
                    virtualColumns.put(viewColumn.getName(), sourceExpression);
                }
            }
        }
        if (mappings.size() + virtualColumns.size() != viewColumns.size()) {
            return null;
        }
        if (!containsValueIgnoreCase(mappings, sourcePrimaryKey.getName())) {
            return null;
        }
        return new ClickhouseViewUpdateMapping(sourceTable, mappings, virtualColumns,
                sourcePrimaryKey.getName());
    }

    /**
     * 判断主键表达式是否只是单个简单字段
     *
     * @param expression 主键表达式
     * @param columnName 字段名
     * @return 结果
     */
    private static boolean isSimplePrimaryKey(String expression, String columnName) {
        if (StringUtil.isBlank(expression) || StringUtil.isBlank(columnName)) {
            return false;
        }
        String value = expression.trim();
        if (!SIMPLE_IDENTIFIER_PATTERN.matcher(value).matches()) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(lastIdentifier(value), columnName);
    }

    /**
     * 判断投影表达式是否为全字段通配
     *
     * @param expression 表达式
     * @return 结果
     */
    private static boolean isStarExpression(String expression) {
        if (StringUtil.isBlank(expression)) {
            return false;
        }
        String value = expression.trim();
        return "*".equals(value) || value.matches(
                "(?:`(?:``|[^`])++`|\"(?:\"\"|[^\"])++\"|[A-Za-z_][A-Za-z0-9_$]*)\\s*\\.\\s*\\*");
    }

    /**
     * 判断字段名映射中是否包含指定键（忽略大小写）
     *
     * @param values 映射
     * @param key    键
     * @return 是否包含
     */
    private static boolean containsKeyIgnoreCase(Map<String, String> values, String key) {
        return values.keySet().stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, key));
    }

    /**
     * 判断字段名映射中是否包含指定值（忽略大小写）
     *
     * @param values 映射
     * @param value  值
     * @return 是否包含
     */
    private static boolean containsValueIgnoreCase(Map<String, String> values, String value) {
        return values.values().stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, value));
    }

    /**
     * 在字段列表中按名称查找字段
     *
     * @param columns 字段列表
     * @param name    字段名
     * @return 字段
     */
    private static ClickhouseColumn findColumn(List<? extends DBColumn> columns, String name) {
        if (columns == null || StringUtil.isBlank(name)) {
            return null;
        }
        return (ClickhouseColumn) columns.stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), name))
                .findFirst().orElse(null);
    }

    /**
     * 解析简单字段引用，仅接受 col、t.col、db.t.col 形式
     *
     * @param expression 表达式
     * @return 字段名；非简单字段返回 null
     */
    private static String simpleColumnName(String expression) {
        if (StringUtil.isBlank(expression)) {
            return null;
        }
        String value = expression.trim();
        if (!SIMPLE_IDENTIFIER_PATTERN.matcher(value).matches()) {
            return null;
        }
        return lastIdentifier(value);
    }

    /**
     * 获取标识符路径的最后一段并去掉引号
     *
     * @param value 标识符
     * @return 结果
     */
    private static String lastIdentifier(String value) {
        int start = 0;
        char quote = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (quote != 0) {
                if (current == quote) {
                    if (index + 1 < value.length() && value.charAt(index + 1) == quote) {
                        index++;
                    } else {
                        quote = 0;
                    }
                }
            } else if (current == '`' || current == '"') {
                quote = current;
            } else if (current == '.') {
                start = index + 1;
            }
        }
        return unquoteIdentifier(value.substring(start).trim());
    }

    /**
     * 去掉标识符两侧的引号
     *
     * @param value 标识符
     * @return 结果
     */
    private static String unquoteIdentifier(String value) {
        String result = value == null ? "" : value.trim();
        if (result.length() >= 2 && ((result.startsWith("`") && result.endsWith("`"))
                || (result.startsWith("\"") && result.endsWith("\"")))) {
            String quote = result.substring(0, 1);
            result = result.substring(1, result.length() - 1).replace(quote + quote, quote);
        }
        return result;
    }

    private static String unwrapViewSql(String sql) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        String text = ClickhouseDdlUtil.stripSemicolon(sql);
        int index = indexOfViewAs(text);
        if (index > 0) {
            return text.substring(index).trim();
        }
        return text;
    }

    private static int indexOfViewAs(String sql) {
        String upper = sql.toUpperCase(Locale.ROOT);
        int create = upper.indexOf("CREATE ");
        if (create < 0) {
            return -1;
        }
        Matcher matcher = VIEW_AS_PATTERN.matcher(sql);
        int from = Math.max(create, upper.contains(" VIEW ") ? upper.indexOf(" VIEW ", create) + 5 : create);
        if (matcher.find(from)) {
            return matcher.end();
        }
        return -1;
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
        String sql = "SELECT create_table_query FROM system.tables WHERE database = ? AND name = ?";
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql)) {
            ps.setString(1, database);
            ps.setString(2, view.getName());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String definition = rs.getString(1);
                    if (StringUtil.isNotBlank(definition)) {
                        return ClickhouseDdlUtil.stripSemicolon(definition) + ";";
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read ClickHouse view DDL failed: {}", ex.getMessage());
        }
        return StringUtil.isBlank(view.getDefinition()) ? null
                : ClickhouseViewCreateSqlGenerator.createView(database, view.getName(), view.getDefinition());
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        String name = param.getViewName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        this.executeSqlSimple(database, null, ClickhouseDdlUtil.viewDefinition(database, name, definition));
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        String database = param.getView() == null ? null : this.databaseName(param.getView().getDbName());
        String databaseName = StringUtil.isBlank(database) ? this.databaseName(null) : database;
        DBView view = param.getView();
        if (view == null) {
            throw new ShellException("ClickHouse view is empty");
        }
        this.executeSqlSimple(databaseName, null,
                ClickhouseDdlUtil.viewReplaceDefinition(databaseName, view.getName(), view.getDefinition()));
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        this.executeSqlSimple(database, null, "RENAME TABLE "
                + ClickhouseDdlUtil.qualified(database, param.getName()) + " TO "
                + ClickhouseDdlUtil.qualified(database, param.getNewName()));
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        ClickhouseView source = this.selectView(new DBViewSelectParam(database, null, param.getName()));
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("ClickHouse view does not exist: " + param.getName());
        }
        this.executeSqlSimple(database, null,
                ClickhouseDdlUtil.viewDefinition(database, param.getNewName(), source.getDefinition()));
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        String database = this.databaseName(view.getDbName());
        this.executeSqlSimple(database, null, "DROP VIEW "
                + ClickhouseDdlUtil.qualified(database, view.getName()));
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        this.executeSqlSimple(database, null, "DROP VIEW IF EXISTS "
                + ClickhouseDdlUtil.qualified(database, object.getName()));
    }

    // ===== 索引（data skipping index） =====

    @Override
    public <T extends DBIndex> List<T> selectIndexes(DBIndexSelectParam param) {
        String database = this.databaseName(param.getDbName());
        StringBuilder sql = new StringBuilder("SELECT i.name AS index_name, i.table AS table_name, i.expr, i.type, "
                + "i.granularity FROM system.data_skipping_indices i WHERE i.database = ?");
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND i.table = ?");
        }
        if (StringUtil.isNotBlank(param.getIndexName())) {
            sql.append(" AND i.name = ?");
        }
        sql.append(" ORDER BY i.table, i.name");
        List<T> indexes = new ArrayList<>();
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, database);
            if (StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(index++, param.getTableName());
            }
            if (StringUtil.isNotBlank(param.getIndexName())) {
                ps.setString(index, param.getIndexName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClickhouseIndex item = new ClickhouseIndex();
                    String indexName = rs.getString("index_name");
                    String tableName = rs.getString("table_name");
                    String expression = rs.getString("expr");
                    String indexType = rs.getString("type");
                    int granularity = getInt(rs, "granularity") == null ? 1 : getInt(rs, "granularity");
                    item.setDbName(database);
                    item.setName(indexName);
                    item.setTableName(tableName);
                    item.setType(DBIndex.TYPE_NORMAL);
                    item.setIndexType(indexType);
                    item.setGranularity(granularity);
                    List<DBIndexColumn> columns = new ArrayList<>();
                    if (StringUtil.isNotBlank(expression)) {
                        for (String part : expression.split(",")) {
                            if (StringUtil.isNotBlank(part)) {
                                columns.add(new DBIndexColumn(part.trim()));
                            }
                        }
                    }
                    item.setColumns(columns);
                    item.setDefinition(ClickhouseDdlUtil.addIndexDefinition(database, tableName, item));
                    indexes.add((T) item);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return indexes;
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        if (object == null) {
            return null;
        }
        String database = this.databaseName(object.getDbName());
        if (StringUtil.isNotBlank(object.getTableName()) && StringUtil.isNotBlank(object.getName())) {
            for (DBIndex current : this.selectIndexes(this.indexesParam(database, null, object.getTableName()))) {
                if (current != null && StringUtil.equalsIgnoreCase(current.getName(), object.getName())) {
                    String currentDefinition = ClickhouseDdlUtil.addIndexDefinition(database, object.getTableName(), current);
                    if (StringUtil.isNotBlank(currentDefinition)) {
                        return ClickhouseDdlUtil.stripSemicolon(currentDefinition) + ";";
                    }
                }
            }
        }
        String definition = ClickhouseDdlUtil.addIndexDefinition(database, object.getTableName(), object);
        return StringUtil.isBlank(definition) ? null : ClickhouseDdlUtil.stripSemicolon(definition) + ";";
    }

    @Override
    public String showCreateIndex(DBIndex index) {
        return this.selectIndexDefinition(index);
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.checkWritable();
        if (index == null || StringUtil.isBlank(index.getName())) {
            return;
        }
        String database = this.databaseName(index.getDbName());
        String sql = ClickhouseDdlUtil.dropIndexDefinition(database, index.getTableName(), index.getName());
        if (StringUtil.isNotBlank(sql)) {
            this.executeSqlSimple(database, null, sql);
        }
    }

    @Override
    public void dropIndexIfExists(DBIndex object) {
        this.dropIndex(object);
    }

    @Override
    public boolean existIndex(DBIndex index) {
        if (index == null || StringUtil.isBlank(index.getName())) {
            return false;
        }
        String database = this.databaseName(index.getDbName());
        boolean hasTable = StringUtil.isNotBlank(index.getTableName());
        String sql = "SELECT count() FROM system.data_skipping_indices WHERE database = ?"
                + (hasTable ? " AND table = ?" : "") + " AND name = ?";
        try (PreparedStatement ps = this.connection(database, null).prepareStatement(sql)) {
            int p = 1;
            ps.setString(p++, database);
            if (hasTable) {
                ps.setString(p++, index.getTableName());
            }
            ps.setString(p, index.getName());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        this.executeSqlList(database, null, sqlList);
    }

    // ===== 不支持的传统对象 =====

    @Override
    public <T extends DBCheck> List<T> selectChecks(DBCheckSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBForeignKey> List<T> selectForeignKeys(DBForeignKeySelectParam param) {
        return List.of();
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return false;
    }

    // ===== 记录 CRUD =====

    private String tableOf(DBRecordSelectParam<?, ?> param) {
        return this.tableQualified(param.getDbName(), param.getTableName());
    }

    @Override
    public List<ClickhouseRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        String database = this.databaseName(param.getDbName());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.<ClickhouseColumn>selectColumns(
                    new DBColumnSelectParam(database, null, param.getTableName())));
            param.columns(columns);
        }
        List<ClickhouseRecord> records = new ArrayList<>();
        StringBuilder builder = new StringBuilder("SELECT * FROM ").append(this.tableOf(param));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            long start = param.hasPageControl() && param.getStart() != null ? Math.max(0L, param.getStart()) : 0L;
            long limit = param.hasPageControl() && param.getLimit() != null ? param.getLimit() : -1L;
            try (Statement statement = this.connection(database, null).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                long index = 0;
                while (rs.next()) {
                    if (index < start) {
                        index++;
                        continue;
                    }
                    if (limit >= 0 && records.size() >= limit) {
                        break;
                    }
                    ClickhouseRecord record = new ClickhouseRecord(new DBColumns<>(columns), param.isReadonly());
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

    private void fillRecord(ClickhouseRecord record, ResultSet rs, List<DBColumn> columns) throws SQLException {
        for (DBColumn column : columns) {
            Object value = null;
            try {
                value = rs.getObject(column.getName());
            } catch (Exception ex) {
                Integer position = column.getPosition();
                if (position != null && position >= 1) {
                    value = rs.getObject(position);
                }
            }
            record.putValue(column, ShellClickhouseDataUtil.valueStandardization(value));
        }
    }

    @Override
    public ClickhouseRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        String database = this.databaseName(param.getDbName());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.<ClickhouseColumn>selectColumns(
                    new DBColumnSelectParam(database, null, param.getTableName())));
            param.columns(columns);
        }
        try {
            StringBuilder builder = new StringBuilder("SELECT * FROM ").append(this.tableOf(param)).append(" WHERE ");
            Object keyValue = null;
            boolean useKey = param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName());
            if (useKey) {
                keyValue = param.getPrimaryKey().data();
                builder.append(quote(param.getPrimaryKey().getColumnName()))
                        .append(keyValue == null ? " IS NULL" : " = ?");
            } else {
                String filter = this.buildCondition(param.getFilters());
                if (StringUtil.isBlank(filter)) {
                    return null;
                }
                builder.append(filter);
            }
            builder.append(" LIMIT 1");
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(database, null).prepareStatement(sql)) {
                if (useKey && keyValue != null) {
                    statement.setObject(1, keyValue);
                }
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    ClickhouseRecord record = new ClickhouseRecord(new DBColumns<>(columns), param.isReadonly());
                    this.fillRecord(record, rs, columns);
                    return record;
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> param) {
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ").append(this.tableOf(param));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = this.connection(param.getDbName(), null).createStatement();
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
            Object condition = filter.condition();
            if (condition == null) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ').append(StringUtil.blankToDefault(nextJoin, "AND")).append(' ');
            }
            builder.append(quote(filter.columnName())).append(' ').append(condition);
            nextJoin = filter.getJoinSymbol();
        }
        return builder.toString();
    }

    private record ClickhouseColumnValue(String column, Object value) {
    }

    private List<ClickhouseColumnValue> recordValues(DBRecordData recordData) {
        List<ClickhouseColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                values.add(new ClickhouseColumnValue(entry.getKey().getName(),
                        ShellClickhouseDataUtil.valueStandardization(entry.getValue())));
            }
        }
        return values;
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        try {
            List<ClickhouseColumnValue> values = this.recordValues(param.getRecord());
            if (values.isEmpty()) {
                return 0;
            }
            String database = this.databaseName(param.getDbName());
            String table = this.tableQualified(database, param.getTableName());
            String sql = "INSERT INTO " + table + " (" + values.stream().map(item -> quote(item.column()))
                    .collect(Collectors.joining(", ")) + ") VALUES ("
                    + String.join(", ", Collections.nCopies(values.size(), "?")) + ")";
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(database, null).prepareStatement(sql)) {
                int index = 1;
                for (ClickhouseColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                return statement.executeUpdate();
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getUpdateRecord())) {
            return 0;
        }
        List<ClickhouseColumnValue> values = this.recordValues(param.getUpdateRecord());
        if (values.isEmpty()) {
            return 0;
        }
        List<ClickhouseColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new ClickhouseColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("ClickHouse update condition is empty");
        }
        try {
            String database = this.databaseName(param.getDbName());
            String table = this.tableQualified(database, param.getTableName());
            long affected = this.countMutationRows(database, table, conditions);
            if (affected <= 0) {
                return 0;
            }
            StringBuilder builder = new StringBuilder("ALTER TABLE ").append(table).append(" UPDATE ");
            builder.append(values.stream().map(item -> quote(item.column()) + " = ?")
                    .collect(Collectors.joining(", ")));
            builder.append(" WHERE ");
            builder.append(this.conditionSql(conditions));
            builder.append(" SETTINGS mutations_sync = 1");
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(database, null).prepareStatement(sql)) {
                int index = 1;
                for (ClickhouseColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                for (ClickhouseColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        statement.setObject(index++, condition.value());
                    }
                }
                statement.executeUpdate();
            }
            return affected;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        this.checkWritable();
        if (param == null) {
            return 0;
        }
        List<ClickhouseColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new ClickhouseColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("ClickHouse delete condition is empty");
        }
        try {
            String database = this.databaseName(param.getDbName());
            String table = this.tableQualified(database, param.getTableName());
            long affected = this.countMutationRows(database, table, conditions);
            if (affected <= 0) {
                return 0;
            }
            StringBuilder builder = new StringBuilder("ALTER TABLE ").append(table).append(" DELETE WHERE ");
            builder.append(this.conditionSql(conditions));
            builder.append(" SETTINGS mutations_sync = 1");
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(database, null).prepareStatement(sql)) {
                int index = 1;
                for (ClickhouseColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        statement.setObject(index++, condition.value());
                    }
                }
                statement.executeUpdate();
            }
            return affected;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private String conditionSql(List<ClickhouseColumnValue> conditions) {
        return conditions.stream().map(item -> quote(item.column())
                        + (item.value() == null ? " IS NULL" : " = ?"))
                .collect(Collectors.joining(" AND "));
    }

    private long countMutationRows(String database, String table, List<ClickhouseColumnValue> conditions) throws Exception {
        String sql = "SELECT count() FROM " + table + " WHERE " + this.conditionSql(conditions);
        try (PreparedStatement statement = this.connection(database, null).prepareStatement(sql)) {
            int index = 1;
            for (ClickhouseColumnValue condition : conditions) {
                if (condition.value() != null) {
                    statement.setObject(index++, condition.value());
                }
            }
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    // ===== SQL 执行 =====

    @Override
    public ShellClickhouseExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (DBQueryResult result : results.getResults()) {
            if (result instanceof ShellClickhouseExecuteResult clickhouseResult) {
                return clickhouseResult;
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
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.CLICKHOUSE)) {
                    DBQueryResults<ShellClickhouseExecuteResult> results = new DBQueryResults<>();
                    results.setErrMsg("ClickHouse connection is read-only: " + item.trim());
                    return results;
                }
            }
        }
        this.printSql(sql);
        DBQueryResults<ShellClickhouseExecuteResult> results = new DBQueryResults<>();
        String failedSql = null;
        try {
            Connection connection = this.connection(db, null);
            for (String item : sqlList) {
                if (StringUtil.isBlank(item)) {
                    continue;
                }
                String execSql = item.trim();
                failedSql = execSql;
                ShellClickhouseExecuteResult result = new ShellClickhouseExecuteResult();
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
        String script = String.join(";\n", sqlList.stream().filter(StringUtil::isNotBlank).toList());
        this.executeSqlSimple(database, schema, script);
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
                try (Statement statement = connection.createStatement()) {
                    count += Math.max(0, statement.executeUpdate(sql));
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return count;
    }

    @Override
    public DBQueryResults<ShellClickhouseExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellClickhouseExecuteResult> results = new DBQueryResults<>();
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
                    if (result instanceof ShellClickhouseExecuteResult clickhouseResult) {
                        results.addResult(clickhouseResult);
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
            return StringUtil.blankToDefault(product, "ClickHouse");
        } catch (Exception ex) {
            return "ClickHouse";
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
            version = rs.next() ? rs.getString(1) : "ClickHouse";
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        this.putProperty("version", version);
        return version;
    }

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        // ClickHouse 无外键检查开关
    }

    @Override
    public String connectName() {
        return this.shellConnect.getName();
    }

    private long queryLongSafe(String sql, String parameter) {
        try (PreparedStatement ps = this.connection(null, null).prepareStatement(sql)) {
            ps.setString(1, parameter);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private static Integer getInt(ResultSet resultSet, String column) {
        try {
            int value = resultSet.getInt(column);
            return resultSet.wasNull() ? null : value;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Long getLong(ResultSet resultSet, String column) {
        try {
            long value = resultSet.getLong(column);
            return resultSet.wasNull() ? null : value;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String getString(ResultSet resultSet, String column) {
        try {
            return resultSet.getString(column);
        } catch (Exception ignored) {
            return null;
        }
    }
}