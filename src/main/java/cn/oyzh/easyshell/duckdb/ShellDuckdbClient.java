package cn.oyzh.easyshell.duckdb;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.duckdb.object.DuckdbCheck;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbForeignKey;
import cn.oyzh.easyshell.duckdb.object.DuckdbIndex;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecord;
import cn.oyzh.easyshell.duckdb.object.DuckdbSchema;
import cn.oyzh.easyshell.duckdb.object.DuckdbSequence;
import cn.oyzh.easyshell.duckdb.object.DuckdbTable;
import cn.oyzh.easyshell.duckdb.object.DuckdbTrigger;
import cn.oyzh.easyshell.duckdb.object.DuckdbView;
import cn.oyzh.easyshell.query.duckdb.ShellDuckdbExecuteResult;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.internal.ShellTriggerFeatureClient;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbDataUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBScope;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.sql.DBBaseSqlParser;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.math.BigInteger;
import java.sql.Array;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * DuckDB 原生客户端。
 * <p>
 * 与 SQLite / Access 一样是独立协议实现（不走通用 JDBC 兼容客户端）：直接访问
 * DuckDB JDBC 驱动，元数据全部读取 {@code duckdb_*} 表函数，作用域为 schema
 * （单文件单 catalog，默认模式 main）。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellDuckdbClient implements ShellBaseClient, DBClient, ShellTriggerFeatureClient {

    public static final String DEFAULT_SCHEMA = "main";

    public static final String DEFAULT_DB_NAME = "duckdb";

    private final ShellConnect shellConnect;

    protected volatile ShellDuckdbConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    public ShellDuckdbClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    // ===== 连接与属性 =====

    @Override
    public DBDialect getDialect() {
        return DBDialect.DUCKDB;
    }

    @Override
    public Connection connection(String database, String schema) throws Exception {
        Connection connection = this.connection();
        if (connection == null) {
            throw new ShellException("DuckDB connection is unavailable");
        }
        String scope = this.schemaName(database, schema);
        if (!StringUtil.equalsIgnoreCase(connection.getSchema(), scope)) {
            connection.setSchema(scope);
        }
        this.getConnManager().recordScope(this.currentCatalog(), scope);
        return connection;
    }

    @Override
    public synchronized ShellDuckdbConnManager getConnManager() {
        ShellDuckdbConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellDuckdbHelper.connConfig(this.shellConnect));
            this.connManager = manager;
        }
        return manager;
    }

    /**
     * 创建连接管理器。
     *
     * @return 处理结果。
     */
    protected ShellDuckdbConnManager createConnManager() {
        return new ShellDuckdbConnManager();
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
            Connection connection = this.connection();
            if (connection == null || !connection.isValid(Math.max(1, timeout / 1000))) {
                throw new ShellException("DuckDB connection is invalid");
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
            JulLog.warn("DuckDB client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("DuckDB client close error", ex);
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

    // ===== 标识符与作用域 =====

    /**
     * 获取作用域名称。
     *
     * @return 处理结果。
     */
    public String scopeName() {
        String name = this.shellConnect.getName();
        return StringUtil.isBlank(name) ? DEFAULT_DB_NAME : name;
    }

    /**
     * 执行 currentCatalog 操作。
     *
     * @return 处理结果。
     */
    public String currentCatalog() {
        return ShellDuckdbHelper.databaseName(ShellDuckdbHelper.filePath(this.shellConnect));
    }

    /**
     * 执行 defaultDatabaseName 操作。
     *
     * @return 处理结果。
     */
    public String defaultDatabaseName() {
        return this.currentCatalog();
    }

    /**
     * 执行 defaultSchema 操作。
     *
     * @param database 数据库。
     * @return 处理结果。
     */
    public String defaultSchema(String database) {
        return DEFAULT_SCHEMA;
    }

    /**
     * 解析模式：schema 优先，缺失时取最近使用模式 / 默认 main。
     * 兼容单作用域调用把模式放进 dbName 的情况（排除 catalog 名与 main）。
     */
    public String schemaName(String dbName, String schema) {
        if (StringUtil.isNotBlank(schema)) {
            return schema.trim();
        }
        if (StringUtil.isNotBlank(dbName)) {
            String value = dbName.trim();
            if (!value.equalsIgnoreCase(DEFAULT_SCHEMA)
                    && !value.equalsIgnoreCase(this.currentCatalog())
                    && !value.equalsIgnoreCase(this.connectName())) {
                return value;
            }
        }
        String recorded = this.connManager == null ? null : this.connManager.recordedSchema();
        return StringUtil.isBlank(recorded) ? DEFAULT_SCHEMA : recorded;
    }

    /**
     * 执行 schemaName 操作。
     *
     * @param scope 作用域。
     * @return 处理结果。
     */
    public String schemaName(String scope) {
        return this.schemaName(null, scope);
    }

    @Override
    public String scopeOf(String database, String schema) {
        return this.schemaName(database, schema);
    }

    @Override
    public void applyScope(DBScope param, String database, String schema) {
        param.setSchema(this.schemaName(database, schema));
    }

    /**
     * 获取作用域对应的目录名称。
     *
     * @param param 参数。
     * @return 处理结果。
     */
    protected String scopeCatalog(DBScope param) {
        return this.currentCatalog();
    }

    /**
     * 获取作用域对应的模式名称。
     *
     * @param param 参数。
     * @return 处理结果。
     */
    protected String scopeSchema(DBScope param) {
        return this.schemaName(param.getDbName(), param.getSchema());
    }

    /**
     * 限定名
     */
    protected String tableQualified(String dbName, String schema, String tableName) {
        return DuckdbDdlUtil.qualified(this.schemaName(dbName, schema), tableName);
    }

    private static String quote(String name) {
        return DuckdbDdlUtil.quote(name);
    }

    private static String qualified(String schema, String name) {
        return DuckdbDdlUtil.qualified(schema, name);
    }

    private static Integer getInt(ResultSet resultSet, String column) {
        try {
            int value = resultSet.getInt(column);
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

    private void checkWritable() {
        if (this.isReadonly()) {
            throw this.unsupported("write operation");
        }
    }

    /**
     * 构造不支持操作的异常。
     *
     * @param operation 操作类型。
     * @return 处理结果。
     */
    protected ShellException unsupported(String operation) {
        return new ShellException("DuckDB does not support " + operation);
    }

    // ===== 数据库与模式 =====

    @Override
    public <T extends DBDatabase> List<T> selectDatabases() {
        return List.of();
    }

    @Override
    public List<String> databaseNames() {
        return Collections.singletonList(this.currentCatalog());
    }

    /**
     * 执行 schema 操作。
     *
     * @return 处理结果。
     */
    public String schema() {
        String schema = this.getConnManager().recordedSchema();
        return StringUtil.isBlank(schema) ? DEFAULT_SCHEMA : schema;
    }

    /**
     * 查询模式列表。
     *
     * @return 处理结果。
     */
    public List<DuckdbSchema> selectSchemas() {
        List<DuckdbSchema> schemas = new ArrayList<>();
        for (DBSchema schema : this.selectSchemas(this.currentCatalog())) {
            if (schema instanceof DuckdbSchema duckdbSchema) {
                schemas.add(duckdbSchema);
            }
        }
        return schemas;
    }

    /**
     * 查找模式。
     *
     * @param name 名称。
     * @return 处理结果。
     */
    public DuckdbSchema findSchema(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        for (DBSchema schema : this.selectSchemas(this.currentCatalog())) {
            if (schema instanceof DuckdbSchema duckdbSchema && StringUtil.equalsIgnoreCase(schema.getName(), name.trim())) {
                return duckdbSchema;
            }
        }
        return null;
    }

    @Override
    public boolean existSchema(String database, String schema) {
        return this.existSchema(schema);
    }

    /**
     * 判断模式是否存在。
     *
     * @param name 名称。
     * @return 判断结果。
     */
    public boolean existSchema(String name) {
        return this.findSchema(name) != null;
    }

    @Override
    public <T extends DBSchema> List<T> selectSchemas(String database) {
        List<T> schemas = new ArrayList<>();
        String sql = "SELECT schema_name, comment FROM duckdb_schemas() WHERE database_name = current_database() "
                + "AND schema_name NOT IN ('information_schema', 'pg_catalog') ORDER BY schema_name";
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                DuckdbSchema schema = new DuckdbSchema();
                schema.setDbName(this.currentCatalog());
                schema.setName(rs.getString("schema_name"));
                schema.setComment(rs.getString("comment"));
                schemas.add((T) schema);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return schemas;
    }

    @Override
    public DBSchema newSchema() {
        return new DuckdbSchema();
    }

    @Override
    public boolean supportSchemaRename() {
        // DuckDB 不提供原生重命名模式语句，编辑页允许输入名称后由 alterSchema 给出明确的不支持提示
        return true;
    }

    @Override
    public void createSchema(DBSchema schema) {
        this.checkWritable();
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            throw new IllegalArgumentException("DuckDB schema name is empty");
        }
        this.executeSqlSimple(null, DEFAULT_SCHEMA, "CREATE SCHEMA " + this.quote(schema.getName().trim()));
    }

    @Override
    public boolean dropSchema(String database, String schema) {
        this.checkWritable();
        if (StringUtil.isBlank(schema)) {
            throw new IllegalArgumentException("DuckDB schema name is empty");
        }
        this.executeSqlSimple(null, DEFAULT_SCHEMA, "DROP SCHEMA " + this.quote(schema) + " CASCADE");
        return true;
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        this.checkWritable();
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            return false;
        }
        String original = schema.originalName();
        if (StringUtil.isBlank(original) || StringUtil.equalsIgnoreCase(original, schema.getName())) {
            return true;
        }
        throw new ShellException("DuckDB does not support renaming schemas; create a new schema and migrate objects instead");
    }

    // ===== 表元数据 =====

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
        List<T> tables = new ArrayList<>();
        String schema = this.scopeSchema(param);
        StringBuilder sql = new StringBuilder("SELECT table_name, comment, sql FROM duckdb_tables() "
                + "WHERE database_name = current_database() AND schema_name = ?");
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND table_name = ?");
        }
        sql.append(" ORDER BY table_name");
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, schema);
            if (StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(index, param.getTableName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DuckdbTable table = new DuckdbTable();
                    String name = rs.getString("table_name");
                    table.setDbName(param.getDbName());
                    table.setSchema(schema);
                    table.setName(name);
                    table.setComment(rs.getString("comment"));
                    table.setDefinition(rs.getString("sql"));
                    if (param.isFull()) {
                        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, name));
                        table.setColumns(new DBColumns<>((List) columns));
                        table.setCreateDefinition(this.buildCreateDefinition(schema, name, columns,
                                this.selectChecks(new DBCheckSelectParam(param.getDbName(), schema, name)),
                                this.selectForeignKeys(new DBForeignKeySelectParam(param.getDbName(), schema, name))));
                    }
                    tables.add((T) table);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return tables;
    }

    private String buildCreateDefinition(String schema, String tableName, List<? extends DBColumn> columns,
                                         List<? extends DBCheck> checks, List<? extends DBForeignKey> foreignKeys) {
        try {
            return String.join("\n", DuckdbDdlUtil.tableCreateStatements(schema, tableName, columns, checks, foreignKeys));
        } catch (Exception ex) {
            return null;
        }
    }

    @Override
    public String showCreateTable(DBTable table) {
        if (table == null) {
            return null;
        }
        String schema = this.schemaName(table.getDbName(), table.getSchema());
        String name = table.getName();
        List<DuckdbColumn> columns = this.selectColumns(new DBColumnSelectParam(null, schema, name));
        List<DuckdbCheck> checks = this.selectChecks(new DBCheckSelectParam(null, schema, name));
        List<DuckdbForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(null, schema, name));
        List<DuckdbIndex> indexes = this.selectIndexes(this.indexesParam(null, schema, name));
        List<String> uniqueConstraintSql = new ArrayList<>(this.uniqueConstraintDefinitions(schema, name, columns));
        for (DuckdbIndex index : indexes) {
            if (DuckdbDdlUtil.isUniqueConstraintIndex(index)) {
                uniqueConstraintSql.add(DuckdbDdlUtil.uniqueConstraintDefinition(index));
            }
        }
        List<String> uniqueConstraints = DuckdbDdlUtil.distinctConstraints(uniqueConstraintSql);
        List<String> statements = new ArrayList<>(DuckdbDdlUtil.tableCreateStatements(schema, name, columns, checks,
                foreignKeys, uniqueConstraints));
        statements.addAll(DuckdbDdlUtil.commentStatements(schema, name, table.getComment(), columns));
        for (DuckdbIndex index : indexes) {
            if (DuckdbDdlUtil.isUniqueConstraintIndex(index)) {
                continue;
            }
            String sql = this.selectIndexDefinition(index);
            if (StringUtil.isNotBlank(sql)) {
                statements.add(DuckdbDdlUtil.stripSemicolon(sql) + ";");
            }
        }
        return String.join("\n", statements);
    }

    // ===== 视图元数据 =====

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
        List<T> views = new ArrayList<>();
        String schema = this.scopeSchema(param);
        StringBuilder sql = new StringBuilder("SELECT view_name, sql, comment FROM duckdb_views() "
                + "WHERE database_name = current_database() AND schema_name = ? AND NOT internal");
        if (StringUtil.isNotBlank(param.getViewName())) {
            sql.append(" AND view_name = ?");
        }
        sql.append(" ORDER BY view_name");
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, schema);
            if (StringUtil.isNotBlank(param.getViewName())) {
                ps.setString(index, param.getViewName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DuckdbView view = new DuckdbView();
                    String name = rs.getString("view_name");
                    String createSql = rs.getString("sql");
                    view.setDbName(param.getDbName());
                    view.setSchema(schema);
                    view.setName(name);
                    view.setComment(rs.getString("comment"));
                    view.setDefinition(unwrapViewSql(createSql));
                    view.setCreateDefinition(extractCreateViewSql(createSql));
                    view.setUpdatable(false);
                    if (param.isFull()) {
                        try {
                            List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, name));
                            view.setColumns(new DBColumns<>((List) columns));
                        } catch (Exception ex) {
                            JulLog.warn("Load DuckDB view columns failed: {}", ex.getMessage());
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

    private static String unwrapViewSql(String sql) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        String text = DuckdbDdlUtil.stripSemicolon(sql);
        Matcher matcher = Pattern.compile("(?is)^\\s*CREATE\\s+(?:OR\\s+REPLACE\\s+)?(?:TEMP(?:ORARY)?\\s+)?VIEW\\s+.*?\\s+AS\\s+")
                .matcher(text);
        if (matcher.find()) {
            return text.substring(matcher.end()).trim();
        }
        return text;
    }

    private static String extractCreateViewSql(String sql) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        return DuckdbDdlUtil.stripSemicolon(sql) + ";";
    }

    @Override
    public String showCreateView(DBView view) {
        if (view == null) {
            return null;
        }
        String schema = this.schemaName(view.getDbName(), view.getSchema());
        StringBuilder sql = new StringBuilder("CREATE VIEW ").append(DuckdbDdlUtil.qualified(schema, view.getName()))
                .append(" AS\n").append(DuckdbDdlUtil.stripSemicolon(view.getDefinition())).append(";");
        if (StringUtil.isNotBlank(view.getComment())) {
            sql.append("\nCOMMENT ON VIEW ").append(DuckdbDdlUtil.qualified(schema, view.getName()))
                    .append(" IS ").append(DuckdbDdlUtil.literal(view.getComment())).append(";");
        }
        return sql.toString();
    }

    // ===== 列元数据 =====

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String objectName = param.getTableName();
        Set<String> primaryKeys = new HashSet<>();
        try {
            DuckdbTable pkTable = new DuckdbTable();
            pkTable.setName(objectName);
            pkTable.setDbName(param.getDbName());
            pkTable.setSchema(schema);
            for (String pk : this.selectPrimaryKeys(pkTable)) {
                primaryKeys.add(pk.toLowerCase(Locale.ROOT));
            }
        } catch (Exception ignored) {
        }
        String sql = "SELECT column_name, column_index, data_type, is_nullable, column_default, comment, "
                + "is_generated, generation_expression, numeric_precision, numeric_scale, character_maximum_length "
                + "FROM duckdb_columns() WHERE database_name = current_database() AND schema_name = ? AND table_name = ? "
                + "ORDER BY column_index";
        List<T> columns = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, objectName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DuckdbColumn column = new DuckdbColumn();
                    String name = rs.getString("column_name");
                    String dataType = rs.getString("data_type");
                    column.setDbName(this.currentCatalog());
                    column.setSchema(schema);
                    column.setTableName(objectName);
                    column.setName(name);
                    column.setPosition(getInt(rs, "column_index"));
                    column.setType(dataType);
                    column.setNullable(rs.getBoolean("is_nullable"));
                    String defaultValue = rs.getString("column_default");
                    column.setDefaultValue(defaultValue);
                    column.setComment(rs.getString("comment"));
                    Integer size = getInt(rs, "character_maximum_length");
                    if (size == null && dataType != null && dataType.contains("(")) {
                        size = DuckdbDdlUtil.parseSize(dataType);
                    }
                    column.setSize(size);
                    Integer digits = getInt(rs, "numeric_scale");
                    if (digits != null) {
                        column.setDigits(digits);
                    }
                    boolean generated = rs.getBoolean("is_generated");
                    column.setGenerated(generated);
                    if (generated) {
                        column.setGeneratedExpression(rs.getString("generation_expression"));
                    }
                    boolean autoIncrement = defaultValue != null
                            && defaultValue.toLowerCase(Locale.ROOT).contains("nextval(");
                    column.setAutoIncrement(autoIncrement);
                    column.setPrimaryKey(primaryKeys.contains(name.toLowerCase(Locale.ROOT)));
                    columns.add((T) column);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        if (columns.isEmpty()) {
            return (List<T>) this.selectColumnsByQuery(schema, objectName, param.getDbName());
        }
        return columns;
    }

    private List<DBColumn> selectColumnsByQuery(String schema, String objectName, String dbName) {
        List<DBColumn> columns = new ArrayList<>();
        String sql = "SELECT * FROM " + DuckdbDdlUtil.qualified(schema, objectName) + " LIMIT 0";
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            ResultSetMetaData metaData = rs.getMetaData();
            for (int i = 1; i <= metaData.getColumnCount(); i++) {
                DuckdbColumn column = new DuckdbColumn();
                column.setDbName(dbName);
                column.setSchema(schema);
                column.setTableName(objectName);
                column.setName(metaData.getColumnLabel(i));
                column.setPosition(i);
                column.setType(metaData.getColumnTypeName(i));
                column.setNullable(metaData.isNullable(i) != ResultSetMetaData.columnNoNulls);
                columns.add(column);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return columns;
    }

    @Override
    public List<? extends DBColumn> viewColumns(DBColumnSelectParam param) {
        return this.selectColumns(param);
    }

    // ===== 主键、索引、约束 =====

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        if (object == null) {
            return List.of();
        }
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        String sql = "SELECT constraint_column_names FROM duckdb_constraints() "
                + "WHERE database_name = current_database() AND schema_name = ? AND table_name = ? "
                + "AND constraint_type = 'PRIMARY KEY'";
        List<String> keys = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, object.getName());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    keys.addAll(readStringArray(rs.getObject(1)));
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read DuckDB primary keys failed: {}", ex.getMessage());
        }
        return keys;
    }

    @Override
    public <T extends DBIndex> List<T> selectIndexes(DBIndexSelectParam param) {
        String schema = this.scopeSchema(param);
        StringBuilder sql = new StringBuilder("SELECT index_name, table_name, is_unique, is_primary, expressions, sql, comment "
                + "FROM duckdb_indexes() WHERE database_name = current_database() AND schema_name = ?");
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND table_name = ?");
        }
        if (StringUtil.isNotBlank(param.getIndexName())) {
            sql.append(" AND index_name = ?");
        }
        sql.append(" ORDER BY index_name");
        List<T> indexes = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, schema);
            if (StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(index++, param.getTableName());
            }
            if (StringUtil.isNotBlank(param.getIndexName())) {
                ps.setString(index, param.getIndexName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DuckdbIndex item = new DuckdbIndex();
                    item.setDbName(param.getDbName());
                    item.setSchema(schema);
                    item.setName(rs.getString("index_name"));
                    item.setTableName(rs.getString("table_name"));
                    item.setUnique(rs.getBoolean("is_unique"));
                    item.setDefinition(rs.getString("sql"));
                    item.setComment(rs.getString("comment"));
                    item.setType(rs.getBoolean("is_unique") ? DBIndex.TYPE_UNIQUE : DBIndex.TYPE_NORMAL);
                    List<DBIndexColumn> columns = new ArrayList<>();
                    for (String expression : readExpressions(rs.getObject("expressions"))) {
                        columns.add(new DBIndexColumn(expression));
                    }
                    item.setColumns(columns);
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
        if (StringUtil.isNotBlank(object.getDefinition())) {
            String def = object.getDefinition().trim();
            if (!def.toUpperCase(Locale.ROOT).startsWith("CREATE ")) {
                def = DuckdbDdlUtil.indexDefinition(object, object.getTableName());
            }
            return StringUtil.isBlank(def) ? null : DuckdbDdlUtil.stripSemicolon(def) + ";";
        }
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        String sql = "SELECT table_name, is_unique, expressions, sql FROM duckdb_indexes() "
                + "WHERE database_name = current_database() AND schema_name = ? AND index_name = ?";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, object.getName());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String definition = rs.getString("sql");
                    if (StringUtil.isNotBlank(definition)) {
                        return DuckdbDdlUtil.stripSemicolon(definition) + ";";
                    }
                    // sql 列为空时按元数据重建定义，避免重命名时因取不到定义而失败
                    String tableName = rs.getString("table_name");
                    if (StringUtil.isBlank(tableName)) {
                        tableName = object.getTableName();
                    }
                    DuckdbIndex index = new DuckdbIndex(object.getName());
                    index.setDbName(object.getDbName());
                    index.setSchema(schema);
                    index.setTableName(tableName);
                    index.setUnique(rs.getBoolean("is_unique"));
                    List<DBIndexColumn> columns = new ArrayList<>();
                    for (String expression : readExpressions(rs.getObject("expressions"))) {
                        columns.add(new DBIndexColumn(expression));
                    }
                    index.setColumns(columns);
                    return DuckdbDdlUtil.indexDefinition(index, schema, tableName);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read DuckDB index definition failed: {}", ex.getMessage());
        }
        return DuckdbDdlUtil.indexDefinition(object, schema, object.getTableName());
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
        String schema = this.schemaName(index.getDbName(), index.getSchema());
        this.executeSqlSimple(null, schema, "DROP INDEX IF EXISTS " + DuckdbDdlUtil.qualified(schema, index.getName()));
    }

    @Override
    public void rebuildIndex(DBIndex index, String newName, String definition) {
        this.checkWritable();
        String targetDefinition = definition;
        if (StringUtil.isNotBlank(newName) && StringUtil.isNotBlank(targetDefinition)) {
            // 调用方可能传入从库中回读的旧 CREATE INDEX 文本；统一按目标名改写，避免改名不生效。
            targetDefinition = ShellIndexHelper.renameDefinition(targetDefinition, newName);
        }
        // DuckDB 不支持 ALTER INDEX RENAME；同一列组合上存在索引时先建新索引也可能失败，
        // 因此统一走「先删旧索引 -> 按新定义创建 -> 失败用旧定义恢复」的安全重建顺序。
        ShellDdlHelper.rebuildIndexDropFirst(this, index, targetDefinition);
    }

    @Override
    public boolean existIndex(DBIndex index) {
        if (index == null || StringUtil.isBlank(index.getName())) {
            return false;
        }
        String schema = this.schemaName(index.getDbName(), index.getSchema());
        if (index.getName() == null || index.getName().isEmpty()) {
            return false;
        }
        DBIndexSelectParam param = new DBIndexSelectParam(index.getDbName(), schema, index.getName());
        return !this.<DBIndex>selectIndexes(param).isEmpty();
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        for (String sql : sqlList) {
            if (StringUtil.isNotBlank(sql)) {
                this.executeSqlSimple(null, schema, sql);
            }
        }
    }

    @Override
    public <T extends DBCheck> List<T> selectChecks(DBCheckSelectParam param) {
        String schema = this.scopeSchema(param);
        StringBuilder sql = new StringBuilder("SELECT table_name, constraint_name, constraint_text FROM duckdb_constraints() "
                + "WHERE database_name = current_database() AND schema_name = ? AND constraint_type = 'CHECK'");
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND table_name = ?");
        }
        sql.append(" ORDER BY table_name, constraint_index");
        List<T> checks = new ArrayList<>();
        Map<String, Set<String>> usedNames = new HashMap<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            ps.setString(1, schema);
            if (StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(2, param.getTableName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String tableName = rs.getString("table_name");
                    // DuckDB 会忽略用户自定义的 CHECK 约束名并自动生成（如表名_列名_check），
                    // 且同一列上存在多个 CHECK 时引擎返回的名称也会重复；这里读取引擎实际名称并为重名补齐序号。
                    String constraintName = rs.getString("constraint_name");
                    String baseName = StringUtil.isNotBlank(constraintName) ? constraintName.trim()
                            : tableName + "_check";
                    Set<String> used = usedNames.computeIfAbsent(tableName.toLowerCase(Locale.ROOT), k -> new HashSet<>());
                    String name = baseName;
                    for (int seq = 2; !used.add(name.toLowerCase(Locale.ROOT)); seq++) {
                        name = baseName + "_" + seq;
                    }
                    DuckdbCheck check = new DuckdbCheck(name);
                    check.setDbName(param.getDbName());
                    check.setSchema(schema);
                    check.setTableName(tableName);
                    String text = rs.getString("constraint_text");
                    check.setClause(extractCheckClause(text));
                    checks.add((T) check);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read DuckDB checks failed: {}", ex.getMessage());
        }
        return checks;
    }

    private static String extractCheckClause(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        Matcher matcher = Pattern.compile("(?is)^CHECK\\s*\\((.*)\\)$").matcher(value);
        return matcher.find() ? matcher.group(1).trim() : value;
    }

    @Override
    public <T extends DBForeignKey> List<T> selectForeignKeys(DBForeignKeySelectParam param) {
        String schema = this.scopeSchema(param);
        String sql;
        if (StringUtil.isBlank(param.getTableName())) {
            List<T> all = new ArrayList<>();
            for (DBTable table : this.<DBTable>selectTablesSimple(param.getDbName(), schema)) {
                all.addAll(this.selectForeignKeys(new DBForeignKeySelectParam(param.getDbName(), schema, table.getName())));
            }
            return all;
        }
        sql = "SELECT table_name, constraint_name, constraint_column_names, referenced_table, referenced_column_names, constraint_text "
                + "FROM duckdb_constraints() WHERE database_name = current_database() AND schema_name = ? "
                + "AND constraint_type = 'FOREIGN KEY' AND table_name = ? ORDER BY constraint_index";
        List<T> foreignKeys = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, param.getTableName());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String tableName = rs.getString("table_name");
                    List<String> columns = readStringArray(rs.getObject("constraint_column_names"));
                    List<String> refColumns = readStringArray(rs.getObject("referenced_column_names"));
                    DuckdbForeignKey fk = new DuckdbForeignKey();
                    fk.setDbName(param.getDbName());
                    fk.setSchema(schema);
                    fk.setTableName(tableName);
                    String constraintName = rs.getString("constraint_name");
                    fk.setName(StringUtil.isNotBlank(constraintName) ? constraintName
                            : tableName + "_" + (columns.isEmpty() ? "fk" : columns.get(0)) + "_fkey");
                    fk.setColumns(columns);
                    fk.setReferencedTable(rs.getString("referenced_table"));
                    fk.setReferencedColumns(refColumns);
                    fillForeignKeyActions(fk, rs.getString("constraint_text"));
                    foreignKeys.add((T) fk);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return foreignKeys;
    }

    private static void fillForeignKeyActions(DBForeignKey fk, String text) {
        String upper = text == null ? "" : text.toUpperCase(Locale.ROOT);
        fk.setDeletePolicy(policyOf(upper, "ON DELETE"));
        fk.setUpdatePolicy(policyOf(upper, "ON UPDATE"));
    }

    private static String policyOf(String text, String keyword) {
        int index = text.indexOf(keyword);
        if (index < 0) {
            return "NO ACTION";
        }
        String rest = text.substring(index + keyword.length()).trim();
        for (String policy : List.of("SET DEFAULT", "SET NULL", "CASCADE", "RESTRICT", "NO ACTION")) {
            if (rest.startsWith(policy)) {
                return policy;
            }
        }
        return "NO ACTION";
    }

    private static List<String> readStringArray(Object value) {
        List<String> list = new ArrayList<>();
        if (value == null) {
            return list;
        }
        if (value instanceof Array sqlArray) {
            try {
                Object array = sqlArray.getArray();
                if (array instanceof Object[] objects) {
                    for (Object object : objects) {
                        if (object != null) {
                            list.add(unquoteIdentifier(String.valueOf(object)));
                        }
                    }
                }
            } catch (Exception ignored) {
            }
            return list;
        }
        if (value instanceof Object[] objects) {
            for (Object object : objects) {
                if (object != null) {
                    list.add(unquoteIdentifier(String.valueOf(object)));
                }
            }
            return list;
        }
        String text = value.toString().trim();
        if (text.startsWith("[") && text.endsWith("]")) {
            text = text.substring(1, text.length() - 1).trim();
        }
        if (text.isEmpty()) {
            return list;
        }
        for (String part : text.split(",")) {
            String item = part.trim();
            if (!item.isEmpty()) {
                list.add(unquoteIdentifier(item));
            }
        }
        return list;
    }

    private static List<String> readExpressions(Object value) {
        List<String> list = new ArrayList<>();
        if (value == null) {
            return list;
        }
        String text = value.toString().trim();
        if (text.startsWith("[") && text.endsWith("]")) {
            text = text.substring(1, text.length() - 1).trim();
        }
        if (text.isEmpty()) {
            return list;
        }
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\'') {
                if (quoted && i + 1 < text.length() && text.charAt(i + 1) == '\'') {
                    current.append('\'');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                String item = unquoteIndexExpression(current.toString().trim());
                if (!item.isEmpty()) {
                    list.add(item);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        String item = unquoteIndexExpression(current.toString().trim());
        if (!item.isEmpty()) {
            list.add(item);
        }
        return list;
    }

    /**
     * 去掉索引表达式外层多余的标识符引号（如 DuckDB 返回的 "name" -> name），
     * 复杂表达式（函数/运算）保持原样。
     *
     * @param expression 索引表达式
     * @return 规整后的表达式
     */
    private static String unquoteIndexExpression(String expression) {
        if (expression == null) {
            return "";
        }
        String item = expression.trim();
        if (item.length() >= 2 && item.startsWith("\"") && item.endsWith("\"")) {
            String inner = item.substring(1, item.length() - 1);
            if (inner.matches("[A-Za-z_][A-Za-z0-9_$]*")) {
                return inner;
            }
        }
        return item;
    }

    private static String unquoteIdentifier(String value) {
        String item = value.trim();
        if (item.length() >= 2 && item.startsWith("\"") && item.endsWith("\"")) {
            return item.substring(1, item.length() - 1).replace("\"\"", "\"");
        }
        return item;
    }

    @Override
    public <T extends DBTrigger> List<T> selectTriggers(DBTriggerSelectParam param) {
        String schema = this.scopeSchema(param);
        StringBuilder sql = new StringBuilder("SELECT trigger_name, table_name, action_timing, event_manipulation, "
                + "for_each, sql, comment FROM duckdb_triggers() "
                + "WHERE database_name = current_database() AND schema_name = ?");
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND table_name = ?");
        }
        if (StringUtil.isNotBlank(param.getTriggerName())) {
            sql.append(" AND trigger_name = ?");
        }
        sql.append(" ORDER BY table_name, trigger_name");
        List<T> triggers = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, schema);
            if (StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(index++, param.getTableName());
            }
            if (StringUtil.isNotBlank(param.getTriggerName())) {
                ps.setString(index, param.getTriggerName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String createSql = rs.getString("sql");
                    DuckdbTrigger trigger = new DuckdbTrigger(rs.getString("trigger_name"));
                    trigger.setDbName(param.getDbName());
                    trigger.setSchema(schema);
                    trigger.setTableName(rs.getString("table_name"));
                    trigger.setPolicy(rs.getString("action_timing") + " " + rs.getString("event_manipulation"));
                    trigger.setDefinition(DuckdbDdlUtil.extractTriggerBody(createSql));
                    trigger.setCreateDefinition(DuckdbDdlUtil.stripSemicolon(createSql) + ";");
                    if (!param.isFull()) {
                        trigger.setDefinition(null);
                        trigger.setOriginalDefinition(null);
                        trigger.setCreateDefinition(null);
                    }
                    triggers.add((T) trigger);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return triggers;
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.checkWritable();
        if (trigger == null || StringUtil.isBlank(trigger.getName())) {
            return;
        }
        String schema = this.schemaName(trigger.getDbName(), trigger.getSchema());
        String tableName = trigger.getTableName();
        if (StringUtil.isBlank(tableName)) {
            DBTrigger found = this.selectTriggers(new DBTriggerSelectParam(
                    trigger.getDbName(), schema, trigger.getName())).stream().findFirst().orElse(null);
            if (found != null) {
                tableName = found.getTableName();
            }
        }
        if (StringUtil.isBlank(tableName)) {
            throw new ShellException("DuckDB trigger table name is required: " + trigger.getName());
        }
        // DuckDB 触发器名不能带 schema 限定，但 ON 后的表名可以使用 schema 限定；连接会切换到对应 schema。
        String sql = "DROP TRIGGER IF EXISTS " + DuckdbDdlUtil.quote(trigger.getName())
                + " ON " + DuckdbDdlUtil.qualified(schema, tableName);
        this.executeSqlSimple(trigger.getDbName(), schema, sql);
    }

    // ===== 序列 =====

    @Override
    public DBSequence selectSequence(DBSequenceSelectParam param) {
        List<DuckdbSequence> list = this.selectSequences(param);
        if (list.isEmpty()) {
            return null;
        }
        if (StringUtil.isNotBlank(param.getSequenceName())) {
            return list.getFirst();
        }
        return null;
    }

    @Override
    public <T extends DBSequence> List<T> selectSequences(DBSequenceSelectParam param) {
        String schema = this.scopeSchema(param);
        StringBuilder sql = new StringBuilder("SELECT schema_name, sequence_name, start_value, min_value, max_value, "
                + "increment_by, cycle, comment, last_value, sql FROM duckdb_sequences() "
                + "WHERE database_name = current_database() AND schema_name = ?");
        if (StringUtil.isNotBlank(param.getSequenceName())) {
            sql.append(" AND sequence_name = ?");
        }
        sql.append(" ORDER BY sequence_name");
        List<T> sequences = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            ps.setString(1, schema);
            if (StringUtil.isNotBlank(param.getSequenceName())) {
                ps.setString(2, param.getSequenceName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DuckdbSequence sequence = new DuckdbSequence(rs.getString("sequence_name"));
                    sequence.setDbName(param.getDbName());
                    sequence.setSchema(rs.getString("schema_name"));
                    sequence.setCurrentVal(bigIntegerOf(rs.getObject("start_value")));
                    sequence.setMinVal(bigIntegerOf(rs.getObject("min_value")));
                    sequence.setMaxVal(bigIntegerOf(rs.getObject("max_value")));
                    sequence.setIncrementBy(bigIntegerOf(rs.getObject("increment_by")));
                    sequence.setCycle(rs.getBoolean("cycle"));
                    sequence.setComment(rs.getString("comment"));
                    sequence.setCreateDefinition(rs.getString("sql"));
                    sequences.add((T) sequence);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return sequences;
    }

    private static BigInteger bigIntegerOf(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigInteger big) {
            return big;
        }
        if (value instanceof Number number) {
            return BigInteger.valueOf(number.longValue());
        }
        try {
            return new BigInteger(value.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        this.checkWritable();
        DBSequence sequence = (DBSequence) param.getSequence();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String name = StringUtil.blankToDefault(param.getSequenceName(), sequence.getName());
        List<String> statements = new ArrayList<>();
        statements.add(this.sequenceCreateSql(sequence, schema, name));
        if (sequence instanceof DuckdbSequence duckdbSequence && StringUtil.isNotBlank(duckdbSequence.getComment())) {
            statements.add("COMMENT ON SEQUENCE " + DuckdbDdlUtil.qualified(schema, name)
                    + " IS " + DuckdbDdlUtil.literal(duckdbSequence.getComment()));
        }
        this.executeSqlList(null, schema, statements);
    }

    private String sequenceCreateSql(DBSequence sequence, String schema, String name) {
        StringBuilder sql = new StringBuilder("CREATE SEQUENCE ").append(qualified(schema, name));
        BigInteger increment = sequence.getIncrementBy();
        if (increment != null && !increment.equals(BigInteger.ONE)) {
            sql.append(" INCREMENT BY ").append(increment);
        }
        if (sequence.getMinVal() != null) {
            sql.append(" MINVALUE ").append(sequence.getMinVal());
        }
        if (sequence.getMaxVal() != null) {
            sql.append(" MAXVALUE ").append(sequence.getMaxVal());
        }
        if (sequence.getCurrentVal() != null) {
            sql.append(" START ").append(sequence.getCurrentVal());
        }
        if (sequence.isCycle()) {
            sql.append(" CYCLE");
        } else {
            sql.append(" NO CYCLE");
        }
        return sql.toString();
    }

    private record SequenceColumn(String table, String column, String defaultValue) {
    }

    private record SequenceTrigger(String name, String tableName, String createDefinition) {
    }

    private BigInteger sequenceNextStart(String schema, String sequenceName) {
        return this.sequenceNextStart(schema, sequenceName, null);
    }

    private BigInteger sequenceNextStart(String schema, String sequenceName, BigInteger overrideIncrement) {
        String sql = "SELECT last_value, increment_by, start_value FROM duckdb_sequences() "
                + "WHERE database_name = current_database() AND schema_name = ? AND sequence_name = ?";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, sequenceName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigInteger last = bigIntegerOf(rs.getObject("last_value"));
                    BigInteger increment = overrideIncrement != null
                            ? overrideIncrement : bigIntegerOf(rs.getObject("increment_by"));
                    if (last != null) {
                        return last.add(increment == null ? BigInteger.ONE : increment);
                    }
                    return bigIntegerOf(rs.getObject("start_value"));
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return null;
    }

    private List<SequenceColumn> sequenceDependents(String schema, String sequenceName) {
        List<SequenceColumn> list = new ArrayList<>();
        String sql = "SELECT table_name, column_name, column_default FROM duckdb_columns() "
                + "WHERE database_name = current_database() AND schema_name = ? AND column_default IS NOT NULL";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String defaultValue = rs.getString(3);
                    if (this.rewriteSequenceDefault(defaultValue, sequenceName, schema, sequenceName) != null) {
                        list.add(new SequenceColumn(rs.getString(1), rs.getString(2), defaultValue));
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    private List<SequenceTrigger> sequenceTriggers(String schema, String sequenceName) {
        List<SequenceTrigger> list = new ArrayList<>();
        List<DBTrigger> triggers = this.selectTriggers(new DBTriggerSelectParam(null, schema, null));
        for (DBTrigger trigger : triggers) {
            String createDefinition = trigger.getCreateDefinition();
            if (this.rewriteSequenceReference(createDefinition, sequenceName, schema, sequenceName) != null) {
                list.add(new SequenceTrigger(trigger.getName(), trigger.getTableName(), createDefinition));
            }
        }
        return list;
    }

    private String rewriteSequenceReference(String text, String oldName, String newSchema, String newName) {
        if (StringUtil.isBlank(text)) {
            return null;
        }
        Pattern nextvalPattern = Pattern.compile(
                "nextval\\s*\\(\\s*'((?:[^']|'')*)'\\s*\\)", Pattern.CASE_INSENSITIVE);
        Matcher nextvalMatcher = nextvalPattern.matcher(text);
        boolean changed = false;
        StringBuilder builder = new StringBuilder();
        while (nextvalMatcher.find()) {
            String ref = nextvalMatcher.group(1).replace("\"", "").trim();
            String leaf = ref;
            int dot = ref.lastIndexOf('.');
            if (dot >= 0) {
                leaf = ref.substring(dot + 1);
            }
            if (!leaf.equalsIgnoreCase(oldName)) {
                continue;
            }
            String replacement = "nextval('" + sequenceLiteral(newSchema, newName) + "')";
            nextvalMatcher.appendReplacement(builder, Matcher.quoteReplacement(replacement));
            changed = true;
        }
        nextvalMatcher.appendTail(builder);
        if (!changed) {
            return null;
        }
        return builder.toString();
    }

    private String rewriteSequenceDefault(String defaultValue, String oldName, String newSchema, String newName) {
        return this.rewriteSequenceReference(defaultValue, oldName, newSchema, newName);
    }

    private Long selectMaxLong(String schema, String table, String column) {
        String sql = "SELECT MAX(" + DuckdbDdlUtil.quote(column) + ") FROM "
                + DuckdbDdlUtil.qualified(schema, table);
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            if (rs.next()) {
                Object value = rs.getObject(1);
                if (value instanceof Number number) {
                    return number.longValue();
                }
                if (value != null) {
                    return Long.parseLong(value.toString());
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read DuckDB column max failed: {}", ex.getMessage());
        }
        return null;
    }

    private String sequenceSyncSql(String schema, String sequenceName, long max) {
        return "SELECT setval(" + DuckdbDdlUtil.literal(this.sequenceLiteral(schema, sequenceName))
                + ", " + max + ")";
    }
    private static String sequenceLiteral(String schema, String name) {
        String s = sequenceIdentifier(schema);
        String n = sequenceIdentifier(name);
        return s == null || n == null ? DuckdbDdlUtil.qualified(schema, name) : s + "." + n;
    }

    private static String sequenceIdentifier(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return name.matches("[A-Za-z_][A-Za-z0-9_$]*") ? name : DuckdbDdlUtil.quote(name);
    }

    private List<String> dropSequenceTriggers(String schema, List<SequenceTrigger> triggers) {
        List<String> statements = new ArrayList<>();
        for (SequenceTrigger trigger : triggers) {
            statements.add("DROP TRIGGER IF EXISTS " + DuckdbDdlUtil.quote(trigger.name())
                    + " ON " + DuckdbDdlUtil.qualified(schema, trigger.tableName()));
        }
        return statements;
    }

    private List<String> recreateSequenceTriggers(String schema, List<SequenceTrigger> triggers,
                                                   String oldName, String targetName) {
        List<String> statements = new ArrayList<>();
        for (SequenceTrigger trigger : triggers) {
            String definition = this.rewriteSequenceReference(trigger.createDefinition(), oldName, schema, targetName);
            if (StringUtil.isNotBlank(definition)) {
                statements.add(DuckdbDdlUtil.stripSemicolon(definition) + ";");
            }
        }
        return statements;
    }

    private List<String> rebindSequenceDefaults(String schema, List<SequenceColumn> dependents,
                                                String oldName, String targetName) {
        List<String> statements = new ArrayList<>();
        for (SequenceColumn dep : dependents) {
            String rewritten = this.rewriteSequenceDefault(dep.defaultValue(), oldName, schema, targetName);
            if (StringUtil.isNotBlank(rewritten)) {
                statements.add("ALTER TABLE " + DuckdbDdlUtil.qualified(schema, dep.table())
                        + " ALTER COLUMN " + DuckdbDdlUtil.quote(dep.column()) + " SET DEFAULT " + rewritten);
            }
        }
        return statements;
    }

    private static String sequenceTempName() {
        return "__es_tmp_seq_" + Long.toString(System.nanoTime(), 36);
    }

    private void appendSequenceComment(List<String> statements, DBSequence sequence, String schema, String name) {
        if (sequence instanceof DuckdbSequence duckdbSequence && StringUtil.isNotBlank(duckdbSequence.getComment())) {
            statements.add("COMMENT ON SEQUENCE " + DuckdbDdlUtil.qualified(schema, name)
                    + " IS " + DuckdbDdlUtil.literal(duckdbSequence.getComment()));
        }
    }

    private List<String> recreateSequenceStatements(DBSequence sequence, String schema, String originalName,
                                                    String targetName, boolean preserveComment) {
        List<String> statements = new ArrayList<>();
        List<SequenceColumn> dependents = this.sequenceDependents(schema, originalName);
        List<SequenceTrigger> triggers = this.sequenceTriggers(schema, originalName);
        if (StringUtil.equalsIgnoreCase(originalName, targetName)) {
            String tempName = sequenceTempName();
            statements.add(this.sequenceCreateSql(sequence, schema, tempName));
            statements.addAll(this.rebindSequenceDefaults(schema, dependents, originalName, tempName));
            statements.addAll(this.dropSequenceTriggers(schema, triggers));
            statements.add("DROP SEQUENCE " + DuckdbDdlUtil.qualified(schema, originalName));
            statements.add(this.sequenceCreateSql(sequence, schema, targetName));
            statements.addAll(this.rebindSequenceDefaults(schema, dependents, originalName, targetName));
            statements.addAll(this.recreateSequenceTriggers(schema, triggers, originalName, targetName));
            statements.add("DROP SEQUENCE " + DuckdbDdlUtil.qualified(schema, tempName));
        } else {
            statements.add(this.sequenceCreateSql(sequence, schema, targetName));
            statements.addAll(this.rebindSequenceDefaults(schema, dependents, originalName, targetName));
            statements.addAll(this.dropSequenceTriggers(schema, triggers));
            statements.add("DROP SEQUENCE " + DuckdbDdlUtil.qualified(schema, originalName));
            statements.addAll(this.recreateSequenceTriggers(schema, triggers, originalName, targetName));
        }
        if (preserveComment) {
            this.appendSequenceComment(statements, sequence, schema, targetName);
        }
        return statements;
    }
    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        this.checkWritable();
        DBSequence sequence = (DBSequence) param.getSequence();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String name = StringUtil.blankToDefault(param.getSequenceName(), sequence.getName());
        Object original = param.originalSequence();
        String originalName = null;
        if (original instanceof DBSequence originalSequence) {
            originalName = originalSequence.originalName();
            if (StringUtil.isBlank(originalName)) {
                originalName = originalSequence.getName();
            }
        }
        if (StringUtil.isBlank(originalName)) {
            originalName = name;
        }
        DuckdbSequence existing = (DuckdbSequence) this.selectSequence(
                new DBSequenceSelectParam(param.getDbName(), schema, originalName));
        if (existing == null) {
            List<String> statements = new ArrayList<>();
            statements.add(this.sequenceCreateSql(sequence, schema, name));
            this.appendSequenceComment(statements, sequence, schema, name);
            this.executeSqlList(null, schema, statements);
            return;
        }
        BigInteger originalCurrent = original instanceof DBSequence originalSequence ? originalSequence.getCurrentVal() : null;
        if (sequence.getCurrentVal() == null
                || (originalCurrent != null && originalCurrent.compareTo(sequence.getCurrentVal()) == 0)) {
            sequence.setCurrentVal(this.sequenceNextStart(schema, originalName, sequence.getIncrementBy()));
        }
        if (sequence instanceof DuckdbSequence duckdbSequence && StringUtil.isBlank(duckdbSequence.getComment())) {
            duckdbSequence.setComment(existing.getComment());
        }
        List<String> statements = this.recreateSequenceStatements(sequence, schema, originalName, name, true);
        this.executeSqlList(null, schema, statements);
    }
    @Override
    public void renameSequence(DBRenameParam param) {
        this.checkWritable();
        String schema = this.nameSchema(param);
        DuckdbSequence existing = (DuckdbSequence) this.selectSequence(
                new DBSequenceSelectParam(param.getDbName(), schema, param.getName()));
        if (existing == null) {
            throw new IllegalArgumentException("DuckDB sequence does not exist: " + param.getName());
        }
        existing.setCurrentVal(this.sequenceNextStart(schema, param.getName()));
        List<String> statements = this.recreateSequenceStatements(existing, schema,
                param.getName(), param.getNewName(), true);
        this.executeSqlList(null, schema, statements);
    }
    @Override
    public void cloneSequence(DBCloneParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        DuckdbSequence existing = (DuckdbSequence) this.selectSequence(
                new DBSequenceSelectParam(param.getDbName(), schema, param.getName()));
        if (existing == null) {
            throw new IllegalArgumentException("DuckDB sequence does not exist: " + param.getName());
        }
        this.executeSqlSimple(null, schema, this.sequenceCreateSql(existing, schema, param.getNewName()));
    }

    @Override
    public void dropSequence(DBSequence sequence) throws SQLException {
        this.checkWritable();
        String schema = this.schemaName(sequence.getDbName(), sequence.getSchema());
        List<SequenceTrigger> triggers = this.sequenceTriggers(schema, sequence.getName());
        List<String> statements = this.dropSequenceTriggers(schema, triggers);
        statements.add("DROP SEQUENCE " + DuckdbDdlUtil.qualified(schema, sequence.getName()));
        statements.addAll(this.recreateSequenceTriggers(schema, triggers, sequence.getName(), sequence.getName()));
        this.executeSqlList(null, schema, statements);
    }

    @Override
    public void dropSequenceIfExists(DBSequence object) throws SQLException {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        List<SequenceTrigger> triggers = this.sequenceTriggers(schema, object.getName());
        List<String> statements = this.dropSequenceTriggers(schema, triggers);
        statements.add("DROP SEQUENCE IF EXISTS " + DuckdbDdlUtil.qualified(schema, object.getName()));
        statements.addAll(this.recreateSequenceTriggers(schema, triggers, object.getName(), object.getName()));
        this.executeSqlList(null, schema, statements);
    }

    @Override
    public void restartSequence(DBSequenceRestartParam param) {
        this.checkWritable();
        String schema = this.scopeSchema(param);
        DuckdbSequence existing = (DuckdbSequence) this.selectSequence(
                new DBSequenceSelectParam(param.getDbName(), schema, param.getSequenceName()));
        if (existing == null) {
            throw new IllegalArgumentException("DuckDB sequence does not exist: " + param.getSequenceName());
        }
        BigInteger start = param.getNextValue() == null ? BigInteger.ONE : param.getNextValue();
        existing.setCurrentVal(start);
        List<String> statements = this.recreateSequenceStatements(existing, schema,
                param.getSequenceName(), param.getSequenceName(), true);
        this.executeSqlList(null, schema, statements);
    }
    @Override
    public String showCreateSequence(DBSequence sequence) {
        if (sequence == null) {
            return null;
        }
        String schema = this.schemaName(sequence.getDbName(), sequence.getSchema());
        String sql = this.sequenceCreateSql(sequence, schema, sequence.getName()) + ";";
        if (sequence instanceof DuckdbSequence duckdbSequence && StringUtil.isNotBlank(duckdbSequence.getComment())) {
            sql += "\nCOMMENT ON SEQUENCE " + DuckdbDdlUtil.qualified(schema, sequence.getName())
                    + " IS " + DuckdbDdlUtil.literal(duckdbSequence.getComment()) + ";";
        }
        return sql;
    }

    private String nameSchema(DBRenameParam param) {
        return this.schemaName(param.getDbName(), param.getSchema());
    }

    // ===== 表 DDL =====

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("DuckDB table create parameter is empty");
        }
        DBTable table = param.getTable();
        String tableName = StringUtil.blankToDefault(param.tableName(), table.getName());
        if (StringUtil.isBlank(tableName)) {
            throw new ShellException("DuckDB table name is empty");
        }
        String schema = this.schemaName(param.getDbName(), StringUtil.blankToDefault(table.getSchema(), param.getSchema()));
        List<? extends DBColumn> columns = param.getColumns();
        if (CollectionUtil.isEmpty(DuckdbDdlUtil.effectiveColumns(columns))) {
            throw new ShellException("DuckDB table requires at least one column: " + tableName);
        }
        List<DBColumn> effective = DuckdbDdlUtil.effectiveColumns(columns);
        Set<DuckdbIndex> createdIndexes = new LinkedHashSet<>();
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && !index.isDeleted()) {
                    createdIndexes.add(this.attachTable(index, schema, tableName));
                }
            }
        }
        List<String> uniqueConstraints = DuckdbDdlUtil.uniqueConstraintDefinitions(createdIndexes);
        List<String> statements = new ArrayList<>(DuckdbDdlUtil.tableCreateStatements(schema, tableName, effective,
                param.hasCheck() ? param.getChecks() : null,
                param.hasForeignKey() ? param.getForeignKeys() : null,
                uniqueConstraints));
        // 表/列注释
        String comment = this.tableComment(table);
        statements.addAll(DuckdbDdlUtil.commentStatements(schema, tableName, comment, effective));
        for (DuckdbIndex index : createdIndexes) {
            if (DuckdbDdlUtil.isUniqueConstraintIndex(index)) {
                continue;
            }
            String sql = DuckdbDdlUtil.indexDefinition(index, schema, tableName);
            if (StringUtil.isNotBlank(sql)) {
                statements.add(sql);
            }
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger == null || trigger.isDeleted()) {
                    continue;
                }
                trigger.setSchema(schema);
                trigger.setTableName(tableName);
                String sql = DuckdbDdlUtil.triggerDefinition(trigger, schema, tableName);
                if (StringUtil.isNotBlank(sql)) {
                    statements.add(DuckdbDdlUtil.stripSemicolon(sql));
                }
            }
        }
        this.executeSqlList(null, schema, statements);
    }

    private String tableComment(DBTable table) {
        if (table instanceof DuckdbTable duckdbTable && StringUtil.isNotBlank(duckdbTable.getDescription())
                && StringUtil.isBlank(table.getComment())) {
            return duckdbTable.getDescription();
        }
        return table.getComment();
    }

    private DuckdbIndex attachTable(DBIndex index, String schema, String tableName) {
        DuckdbIndex copy = new DuckdbIndex();
        copy.copyIndex(index);
        copy.setSchema(schema);
        copy.setTableName(tableName);
        return copy;
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("DuckDB table alert parameter is empty");
        }
        DBTable table = param.getTable();
        String schema = this.schemaName(param.getDbName(), StringUtil.blankToDefault(table.getSchema(), param.getSchema()));
        String originalName = StringUtil.blankToDefault(table.originalName(), StringUtil.blankToDefault(param.tableName(), table.getName()));
        String newName = StringUtil.blankToDefault(param.tableName(), table.getName());
        if (StringUtil.isBlank(originalName)) {
            throw new ShellException("DuckDB table original name is empty");
        }
        if (StringUtil.isBlank(newName)) {
            newName = originalName;
        }
        List<DBColumn> existingColumns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, originalName));
        if (CollectionUtil.isEmpty(existingColumns)) {
            throw new ShellException("DuckDB table does not exist: " + originalName);
        }
        boolean renamed = !StringUtil.equalsIgnoreCase(originalName, newName);
        boolean columnsChanged = param.getColumns() != null && this.columnsChanged(param.getColumns(), existingColumns);
        List<DuckdbCheck> existingChecks = this.selectChecks(new DBCheckSelectParam(param.getDbName(), schema, originalName));
        List<DuckdbForeignKey> existingFks = this.selectForeignKeys(new DBForeignKeySelectParam(param.getDbName(), schema, originalName));
        List<DuckdbIndex> existingIndexes = this.selectIndexes(this.indexesParam(param.getDbName(), schema, originalName));
        List<DBTrigger> existingTriggers = this.selectTriggers(DBTriggerSelectParam.of(param.getDbName(), schema, originalName));
        boolean checksChanged = param.hasCheck() && this.checksChanged(param.getChecks(), existingChecks);
        boolean fksChanged = param.hasForeignKey() && this.foreignKeysChanged(param.getForeignKeys(), existingFks);
        boolean indexesChanged = param.hasIndex() && this.indexesChanged(param.getIndexes(), existingIndexes);
        boolean commentChanged = table.isCommentChanged()
                || (table instanceof DuckdbTable duckdbTable && duckdbTable.isDescriptionChanged());
        if (!columnsChanged && !checksChanged && !fksChanged && !renamed) {
            // 仅注释/索引变更，无需重建
            List<String> statements = new ArrayList<>();
            if (commentChanged) {
                statements.add("COMMENT ON TABLE " + DuckdbDdlUtil.qualified(schema, originalName) + " IS "
                        + DuckdbDdlUtil.literal(StringUtil.blankToDefault(this.tableComment(table), null)));
            }
            if (param.getColumns() != null) {
                for (DBColumn column : param.getColumns()) {
                    if (column != null && column.isCommentChanged()) {
                        statements.add("COMMENT ON COLUMN " + DuckdbDdlUtil.qualified(schema, originalName) + "."
                                + DuckdbDdlUtil.quote(column.getName()) + " IS "
                                + DuckdbDdlUtil.literal(StringUtil.blankToDefault(column.getComment(), null)));
                    }
                }
            }
            if (indexesChanged) {
                this.appendIndexDiff(statements, schema, originalName, param.getIndexes(), existingIndexes);
            }
            if (param.hasTrigger()) {
                this.appendTriggerDiff(statements, schema, originalName, param.getTriggers());
            }
            this.executeSqlList(null, schema, statements);
            return;
        }
        if (columnsChanged || checksChanged || fksChanged || renamed) {
            List<DBColumn> columns = param.getColumns() != null
                    ? DuckdbDdlUtil.effectiveColumns(param.getColumns())
                    : new ArrayList<>(existingColumns);
            List<DBCheck> checks = param.hasCheck() ? new ArrayList<>(param.getChecks()) : new ArrayList<>(existingChecks);
            List<DBForeignKey> fks = param.hasForeignKey() ? new ArrayList<>(param.getForeignKeys()) : new ArrayList<>(existingFks);
            List<DBIndex> indexes = param.hasIndex() ? new ArrayList<>(param.getIndexes()) : new ArrayList<>(existingIndexes);
            // DROP TABLE 会自动删除表上的触发器，这里不要提前单独提交 DROP：
            // 否则后续重建失败时，触发器删除已提交而旧表仍保留，会造成触发器丢失。
            this.rebuildTable(schema, originalName, newName, columns, checks, fks, indexes, table);

            // 新表建成后按设计页当前集合恢复触发器。
            List<? extends DBTrigger> triggerSource = param.hasTrigger() ? param.getTriggers() : existingTriggers;
            List<String> triggerStatements = new ArrayList<>();
            this.appendTriggerCreates(triggerStatements, schema, originalName, newName, triggerSource);
            this.executeSqlList(param.getDbName(), schema, triggerStatements);
        }
    }

    private boolean columnsChanged(List<? extends DBColumn> columns, List<DBColumn> existing) {
        Map<String, DBColumn> oldMap = new LinkedHashMap<>();
        for (DBColumn column : existing) {
            oldMap.put(column.getName().toLowerCase(Locale.ROOT), column);
        }
        int retained = 0;
        for (DBColumn column : columns) {
            if (column == null) {
                continue;
            }
            if (column.isDeleted()) {
                if (oldMap.containsKey(column.getName().toLowerCase(Locale.ROOT))) {
                    return true;
                }
                continue;
            }
            retained++;
            DBColumn old = oldMap.get(column.getName().toLowerCase(Locale.ROOT));
            if (column.isCreated() || column.isNameChanged() || column.isTypeChanged() || column.isSizeChanged()
                    || column.isDigitsChanged() || column.isNullableChanged() || column.isDefaultValueChanged()
                    || column.isColumnChanged() || column.isGeneratedChanged()
                    || column.isGeneratedExpressionChanged() || column.isAutoIncrementChanged()
                    || column.isPrimaryKeyChanged() || column.isCommentChanged()) {
                return true;
            }
            if (old == null) {
                return true;
            }
        }
        return retained != oldMap.size();
    }

    private boolean checksChanged(List<? extends DBCheck> checks, List<DuckdbCheck> existing) {
        List<String> oldClauses = existing.stream().map(DBCheck::getClause).filter(StringUtil::isNotBlank)
                .map(DuckdbDdlUtil::normalizeCheckExpression).sorted().toList();
        List<String> newClauses = checks.stream()
                .filter(c -> c != null && !c.isDeleted() && StringUtil.isNotBlank(c.getClause()))
                .map(c -> DuckdbDdlUtil.normalizeCheckExpression(c.getClause())).sorted().toList();
        return !oldClauses.equals(newClauses);
    }

    private boolean foreignKeysChanged(List<? extends DBForeignKey> fks, List<DuckdbForeignKey> existing) {
        List<String> oldList = existing.stream().map(this::fkSignature).sorted().toList();
        List<String> newList = fks.stream().filter(f -> f != null && !f.isDeleted())
                .map(this::fkSignature).sorted().toList();
        return !oldList.equals(newList);
    }

    private String fkSignature(DBForeignKey fk) {
        List<String> cols = fk.getColumns() == null ? List.of() : fk.getColumns();
        List<String> refs = fk.getReferencedColumns() == null ? List.of() : fk.getReferencedColumns();
        return String.join(",", cols) + "->" + StringUtil.blankToDefault(fk.getReferencedTable(), "")
                + "(" + String.join(",", refs) + ")";
    }

    private boolean indexesChanged(List<? extends DBIndex> indexes, List<DuckdbIndex> existing) {
        Map<String, String> oldMap = new HashMap<>();
        for (DuckdbIndex index : existing) {
            oldMap.put(index.getName().toLowerCase(Locale.ROOT), this.indexSignature(index));
        }
        Map<String, String> newMap = new HashMap<>();
        for (DBIndex index : indexes) {
            if (index != null && !index.isDeleted()) {
                newMap.put(index.getName().toLowerCase(Locale.ROOT), this.indexSignature(index));
            }
        }
        return !oldMap.equals(newMap);
    }

    private String indexSignature(DBIndex index) {
        return (index.isUnique() ? "U:" : "N:") + (index.getColumns() == null ? "" : index.getColumns().stream()
                .map(column -> DuckdbDdlUtil.indexExpression(column.getColumnName()))
                .collect(Collectors.joining(",")));
    }

    /**
     * 追加触发器差异 SQL。DuckDB 不支持触发器重命名或在线替换定义，变更统一先 DROP 再 CREATE。
     */
    private void appendTriggerDiff(List<String> statements, String schema, String tableName,
                                   List<? extends DBTrigger> triggers) {
        if (CollectionUtil.isEmpty(triggers)) {
            return;
        }
        Set<String> dropped = new HashSet<>();
        for (DBTrigger trigger : triggers) {
            if (trigger == null) {
                continue;
            }
            String currentTable = StringUtil.blankToDefault(trigger.getTableName(), tableName);
            if (trigger.isDeleted()) {
                String oldName = StringUtil.blankToDefault(trigger.originalName(), trigger.getName());
                this.appendDropTrigger(statements, schema, currentTable, oldName, dropped);
                continue;
            }
            boolean changed = trigger.isCreated() || trigger.isNameChanged() || trigger.isPolicyChanged()
                    || trigger.isDefinitionChanged() || trigger.isTableNameChanged();
            if (!changed) {
                continue;
            }
            if (!trigger.isCreated()) {
                String oldName = StringUtil.blankToDefault(trigger.originalName(), trigger.getName());
                this.appendDropTrigger(statements, schema, currentTable, oldName, dropped);
            }
            trigger.setSchema(schema);
            trigger.setTableName(currentTable);
            String ddl = DuckdbDdlUtil.triggerDefinition(trigger, schema, currentTable);
            if (StringUtil.isNotBlank(ddl)) {
                statements.add(DuckdbDdlUtil.stripSemicolon(ddl));
            }
        }
    }

    /**
     * 整表重建后追加全部未删除触发器创建语句。
     */
    private void appendTriggerCreates(List<String> statements, String schema, String oldTableName,
                                      String newTableName, List<? extends DBTrigger> triggers) {
        if (CollectionUtil.isEmpty(triggers)) {
            return;
        }
        boolean renamed = StringUtil.isNotBlank(oldTableName)
                && !StringUtil.equalsIgnoreCase(oldTableName, newTableName);
        for (DBTrigger trigger : triggers) {
            if (trigger == null || trigger.isDeleted()) {
                continue;
            }
            if (renamed && StringUtil.isNotBlank(trigger.getDefinition())) {
                trigger.setDefinition(this.renameTableInSql(trigger.getDefinition(), schema, oldTableName, newTableName));
            }
            trigger.setSchema(schema);
            trigger.setTableName(newTableName);
            String ddl = DuckdbDdlUtil.triggerDefinition(trigger, schema, newTableName);
            if (StringUtil.isNotBlank(ddl)) {
                statements.add(DuckdbDdlUtil.stripSemicolon(ddl));
            }
        }
    }

    private void appendDropTrigger(List<String> statements, String schema, String tableName,
                                   String triggerName, Set<String> dropped) {
        if (StringUtil.isBlank(triggerName) || StringUtil.isBlank(tableName)) {
            return;
        }
        String key = (schema + "." + tableName + "." + triggerName).toLowerCase(Locale.ROOT);
        if (dropped != null && !dropped.add(key)) {
            return;
        }
        statements.add("DROP TRIGGER IF EXISTS " + DuckdbDdlUtil.quote(triggerName)
                + " ON " + DuckdbDdlUtil.qualified(schema, tableName));
    }

    private void appendIndexDiff(List<String> statements, String schema, String tableName,
                                 List<? extends DBIndex> newIndexes, List<DuckdbIndex> oldIndexes) {
        Map<String, DuckdbIndex> oldMap = new HashMap<>();
        for (DuckdbIndex index : oldIndexes) {
            oldMap.put(index.getName().toLowerCase(Locale.ROOT), index);
        }
        List<String> dropStatements = new ArrayList<>();
        List<String> createStatements = new ArrayList<>();
        Set<String> retainedOld = new HashSet<>();
        Set<String> droppedOld = new HashSet<>();
        Set<String> usedOld = new HashSet<>();

        for (DBIndex index : newIndexes) {
            if (index == null) {
                continue;
            }
            if (index.isDeleted()) {
                String oldName = StringUtil.blankToDefault(index.originalName(), index.getName());
                this.appendDropIndex(dropStatements, schema, oldName, droppedOld);
                continue;
            }

            DuckdbIndex old = this.findMatchingOldIndex(index, oldMap, oldIndexes, usedOld);
            if (old != null) {
                String oldKey = old.getName().toLowerCase(Locale.ROOT);
                retainedOld.add(oldKey);
                usedOld.add(oldKey);

                boolean renamed = !StringUtil.equalsIgnoreCase(old.getName(), index.getName());
                boolean structureChanged = !this.indexSignature(index).equals(this.indexSignature(old));
                if (renamed || structureChanged) {
                    this.appendDropIndex(dropStatements, schema, old.getName(), droppedOld);
                    this.appendCreateIndex(createStatements, schema, tableName, index, old);
                }
            } else {
                this.appendCreateIndex(createStatements, schema, tableName, index, null);
            }
        }

        for (DuckdbIndex old : oldIndexes) {
            String key = old.getName().toLowerCase(Locale.ROOT);
            if (!retainedOld.contains(key) && !droppedOld.contains(key)) {
                this.appendDropIndex(dropStatements, schema, old.getName(), droppedOld);
            }
        }

        // DuckDB 不允许同一组列上存在重复索引；改名/改列时必须先删全部旧索引，再创建新索引。
        statements.addAll(dropStatements);
        statements.addAll(createStatements);
    }

    private DuckdbIndex findMatchingOldIndex(DBIndex index, Map<String, DuckdbIndex> oldMap,
                                             List<DuckdbIndex> oldIndexes, Set<String> usedOld) {
        String currentKey = index.getName() == null ? null : index.getName().toLowerCase(Locale.ROOT);
        if (currentKey != null) {
            DuckdbIndex old = oldMap.get(currentKey);
            if (old != null) {
                return old;
            }
        }
        if (StringUtil.isNotBlank(index.originalName())) {
            DuckdbIndex old = oldMap.get(index.originalName().toLowerCase(Locale.ROOT));
            if (old != null) {
                return old;
            }
        }
        // 复制模型可能未保留 originalData；改名且列结构未变时，用表名+唯一性+索引列兜底匹配。
        if (!index.isCreated()) {
            String newSignature = this.indexSignature(index);
            for (DuckdbIndex old : oldIndexes) {
                String key = old.getName().toLowerCase(Locale.ROOT);
                if (usedOld.contains(key)) {
                    continue;
                }
                if (StringUtil.isNotBlank(index.getTableName()) && StringUtil.isNotBlank(old.getTableName())
                        && !StringUtil.equalsIgnoreCase(index.getTableName(), old.getTableName())) {
                    continue;
                }
                if (newSignature.equals(this.indexSignature(old))) {
                    return old;
                }
            }
        }
        return null;
    }

    private void appendDropIndex(List<String> statements, String schema, String indexName,
                                 Set<String> droppedNames) {
        if (StringUtil.isBlank(indexName)) {
            return;
        }
        String key = indexName.toLowerCase(Locale.ROOT);
        if (droppedNames.add(key)) {
            statements.add("DROP INDEX IF EXISTS " + DuckdbDdlUtil.qualified(schema, indexName));
        }
    }

    private void appendCreateIndex(List<String> statements, String schema, String tableName,
                                   DBIndex index, DuckdbIndex old) {
        String sql = DuckdbDdlUtil.structuredIndexDefinition(index, schema, tableName);
        if (StringUtil.isBlank(sql)) {
            String definition = StringUtil.blankToDefault(index.getDefinition(),
                    old == null ? null : old.getDefinition());
            if (StringUtil.isNotBlank(definition)) {
                sql = ShellIndexHelper.renameDefinition(definition, index.getName());
            }
        }
        if (StringUtil.isNotBlank(sql)) {
            statements.add(DuckdbDdlUtil.stripSemicolon(sql) + ";");
        }
    }

    /**
     * 整表重建：临时表 -> 拷贝数据 -> 删除依赖视图 -> 删旧表 -> 改名 -> 重建视图/索引/注释
     */
    private void rebuildTable(String schema, String originalName, String newName,
                              List<? extends DBColumn> columns, List<? extends DBCheck> checks,
                              List<? extends DBForeignKey> foreignKeys, List<? extends DBIndex> indexes,
                              DBTable table) {
        // 先清理此前重建失败遗留的临时表；它们可能仍通过外键引用原表，导致本次 DROP 原表被阻塞。
        this.dropStaleRebuildTables(schema, originalName);
        List<String> uniqueConstraints = this.uniqueConstraintDefinitions(schema, originalName, columns);
        List<DBForeignKey> normalizedFks = this.normalizeForeignKeys(schema, originalName, newName, foreignKeys);
        if (this.hasSelfReferencingForeignKey(normalizedFks, newName)) {
            this.rebuildSelfReferencingTable(schema, originalName, newName, columns, checks, normalizedFks, indexes, table, uniqueConstraints);
            return;
        }
        List<String> statements = new ArrayList<>();
        String tempName = "__easyshell_tmp_" + originalName;
        tempName = tempName.replaceAll("[^A-Za-z0-9_]", "_");
        if (tempName.length() > 50) {
            tempName = tempName.substring(0, 50);
        }
        statements.add("DROP TABLE IF EXISTS " + DuckdbDdlUtil.qualified(schema, tempName));
        // 用正式表名生成列定义（序列名基于正式表名）
        List<String> createStatements = DuckdbDdlUtil.tableCreateStatements(schema, newName, columns, checks, normalizedFks, uniqueConstraints);
        String officialCreate = "CREATE TABLE " + DuckdbDdlUtil.qualified(schema, newName);
        String tempCreate = "CREATE TABLE " + DuckdbDdlUtil.qualified(schema, tempName);
        for (String sql : createStatements) {
            if (sql.startsWith(officialCreate)) {
                statements.add(tempCreate + sql.substring(officialCreate.length()));
            } else {
                statements.add(sql);
            }
        }
        // 数据拷贝
        List<DBColumn> oldColumns = this.selectColumns(new DBColumnSelectParam(null, schema, originalName));
        List<DBColumn> newColumns = DuckdbDdlUtil.effectiveColumns(columns);
        List<String> targetCols = new ArrayList<>();
        List<String> sourceCols = new ArrayList<>();
        for (DBColumn column : newColumns) {
            if (column.isGenerated()) {
                continue;
            }
            String oldName = column.isNameChanged() && StringUtil.isNotBlank(column.originalName())
                    ? column.originalName() : column.getName();
            if (oldColumns.stream().anyMatch(c -> c.getName().equalsIgnoreCase(oldName))) {
                targetCols.add(DuckdbDdlUtil.quote(column.getName()));
                sourceCols.add(DuckdbDdlUtil.quote(oldName));
            }
        }
        if (!targetCols.isEmpty()) {
            statements.add("INSERT INTO " + DuckdbDdlUtil.qualified(schema, tempName) + " ("
                    + String.join(", ", targetCols) + ") SELECT " + String.join(", ", sourceCols)
                    + " FROM " + DuckdbDdlUtil.qualified(schema, originalName));
        }
        // 依赖视图先删后建
        for (DBColumn column : newColumns) {
            if (column.isAutoIncrement() && StringUtil.isNotBlank(column.getAutoIncrementSequenceName())) {
                String oldColumn = column.isNameChanged() && StringUtil.isNotBlank(column.originalName())
                        ? column.originalName() : column.getName();
                Long max = this.selectMaxLong(schema, originalName, oldColumn);
                if (max != null) {
                    statements.add(this.sequenceSyncSql(schema, column.getAutoIncrementSequenceName(), max));
                }
            }
        }
        List<String> views = this.dependentViewSqls(schema, originalName);
        for (String viewSql : views) {
            String viewName = this.viewNameOf(viewSql);
            if (viewName != null) {
                statements.add("DROP VIEW IF EXISTS " + DuckdbDdlUtil.qualified(schema, viewName));
            }
        }
        statements.add("DROP TABLE " + DuckdbDdlUtil.qualified(schema, originalName));
        statements.add("ALTER TABLE " + DuckdbDdlUtil.qualified(schema, tempName) + " RENAME TO "
                + DuckdbDdlUtil.quote(newName));
        // 视图重建（表改名时重写引用）
        for (String viewSql : views) {
            String sql = DuckdbDdlUtil.stripSemicolon(viewSql);
            if (!StringUtil.equalsIgnoreCase(originalName, newName)) {
                sql = this.renameTableInSql(sql, schema, originalName, newName);
            }
            statements.add(sql);
        }
        // 索引重建：必须按设计页当前名称/列生成，不能沿用对象上的旧 CREATE INDEX 文本。
        for (DBIndex index : indexes) {
            if (index == null || index.isDeleted()) {
                continue;
            }
            DuckdbIndex indexCopy = new DuckdbIndex();
            indexCopy.copyIndex(index);
            indexCopy.setTableName(newName);
            String sql = DuckdbDdlUtil.structuredIndexDefinition(indexCopy, schema, newName);
            if (StringUtil.isBlank(sql) && StringUtil.isNotBlank(index.getDefinition())) {
                sql = ShellIndexHelper.renameDefinition(index.getDefinition(), indexCopy.getName());
            }
            if (StringUtil.isNotBlank(sql)) {
                statements.add(DuckdbDdlUtil.stripSemicolon(sql) + ";");
            }
        }
        // 注释
        statements.addAll(DuckdbDdlUtil.commentStatements(schema, newName, this.tableComment(table), newColumns));
        try {
            this.executeSqlList(null, schema, statements);
        } catch (Exception ex) {
            String message = ex.getMessage() == null ? "" : ex.getMessage();
            if ((message.toLowerCase(Locale.ROOT).contains("foreign key constraint") || message.toLowerCase(Locale.ROOT).contains("main key table"))) {
                throw new ShellException("DuckDB table " + originalName + " is referenced by a foreign key from another table and cannot be rebuilt; drop the referencing foreign key first", ex);
            }
            throw ex instanceof ShellException shellException ? shellException : new ShellException(ex);
        }
    }

    /**
     * 清理此前 DuckDB 表重建失败后遗留的临时表。
     * <p>
     * DuckDB 的自引用外键表在旧重建流程中会先生成引用原表的临时表，随后 DROP 原表失败，
     * 临时表残留在库中并继续引用原表；不清理的话之后每次重建都会继续被它阻塞。
     */
    private void dropStaleRebuildTables(String schema, String originalName) {
        List<String> names = new ArrayList<>();
        String sql = "SELECT DISTINCT table_name FROM duckdb_constraints() WHERE database_name = current_database() "
                + "AND schema_name = ? AND constraint_type = 'FOREIGN KEY' AND lower(referenced_table) = lower(?) "
                + "AND table_name LIKE '__easyshell_tmp_%'";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, originalName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString(1);
                    if (StringUtil.isNotBlank(name) && !StringUtil.equalsIgnoreCase(name, originalName)) {
                        names.add(name);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Find stale DuckDB rebuild tables failed: {}", ex.getMessage());
        }
        // 残留临时表之间也可能存在引用，多轮尝试直到没有进展
        boolean progress = true;
        while (progress && !names.isEmpty()) {
            progress = false;
            for (int i = names.size() - 1; i >= 0; i--) {
                String name = names.get(i);
                try {
                    this.executeSqlSimple(null, schema, "DROP TABLE IF EXISTS " + DuckdbDdlUtil.qualified(schema, name));
                    names.remove(i);
                    progress = true;
                } catch (Exception ex) {
                    JulLog.debug("Drop stale DuckDB rebuild table {} failed: {}", name, ex.getMessage());
                }
            }
        }
    }

    /**
     * 读取原表的 UNIQUE 约束并转换为建表用的表级约束定义。
     * DuckDB 的列级 UNIQUE 约束不在 duckdb_indexes 中，重建表时必须从 duckdb_constraints 回读并保留，
     * 否则被外键引用的唯一列会丢失唯一约束导致重建后外键无法建立。
     */
    public List<String> uniqueConstraintDefinitions(String schema, String originalName,
                                                    List<? extends DBColumn> columns) {
        List<String> definitions = new ArrayList<>();
        List<DBColumn> effective = DuckdbDdlUtil.effectiveColumns(columns);
        String sql = "SELECT constraint_column_names FROM duckdb_constraints() WHERE database_name = current_database() "
                + "AND schema_name = ? AND table_name = ? AND constraint_type = 'UNIQUE' ORDER BY constraint_index";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, originalName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    List<String> oldNames = readStringArray(rs.getObject(1));
                    List<String> mappedNames = new ArrayList<>();
                    boolean valid = !oldNames.isEmpty();
                    for (String oldName : oldNames) {
                        DBColumn match = null;
                        for (DBColumn column : effective) {
                            if (column == null || column.isDeleted() || column.isGenerated()) {
                                continue;
                            }
                            String columnOldName = StringUtil.isNotBlank(column.originalName())
                                    ? column.originalName() : column.getName();
                            if (StringUtil.equalsIgnoreCase(column.getName(), oldName)
                                    || StringUtil.equalsIgnoreCase(columnOldName, oldName)) {
                                match = column;
                                break;
                            }
                        }
                        if (match == null) {
                            valid = false;
                            break;
                        }
                        mappedNames.add(DuckdbDdlUtil.quote(match.getName()));
                    }
                    if (valid) {
                        String definition = "UNIQUE (" + String.join(", ", mappedNames) + ")";
                        if (!definitions.contains(definition)) {
                            definitions.add(definition);
                        }
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read DuckDB unique constraints failed: {}", ex.getMessage());
        }
        return definitions;
    }

    /**
     * 复制外键列表，并把指向原表的外键（自引用）改写为指向目标表名。
     */
    private List<DBForeignKey> normalizeForeignKeys(String schema, String originalName, String newName,
                                                    List<? extends DBForeignKey> foreignKeys) {
        List<DBForeignKey> list = new ArrayList<>();
        if (foreignKeys == null) {
            return list;
        }
        for (DBForeignKey fk : foreignKeys) {
            if (fk == null) {
                continue;
            }
            DuckdbForeignKey copy = new DuckdbForeignKey();
            if (fk instanceof DuckdbForeignKey duckdbForeignKey) {
                copy.copy(duckdbForeignKey);
            } else {
                continue;
            }
            if (this.isSelfForeignKey(schema, originalName, copy)) {
                copy.setReferencedTable(newName);
            }
            list.add(copy);
        }
        return list;
    }

    private boolean isSelfForeignKey(String schema, String tableName, DBForeignKey fk) {
        if (fk == null || StringUtil.isBlank(tableName) || StringUtil.isBlank(fk.getReferencedTable())) {
            return false;
        }
        if (!StringUtil.equalsIgnoreCase(fk.getReferencedTable(), tableName)) {
            return false;
        }
        String refSchema = fk.getReferencedDatabase();
        return StringUtil.isBlank(refSchema) || StringUtil.equalsIgnoreCase(refSchema, schema);
    }

    private boolean hasSelfReferencingForeignKey(List<? extends DBForeignKey> foreignKeys, String tableName) {
        if (CollectionUtil.isEmpty(foreignKeys)) {
            return false;
        }
        for (DBForeignKey fk : foreignKeys) {
            if (fk == null || fk.isDeleted() || fk.isInvalid()) {
                continue;
            }
            if (StringUtil.equalsIgnoreCase(fk.getReferencedTable(), tableName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 自引用外键表的整表重建。
     * <p>
     * DuckDB 的自引用外键一旦先把表建成临时名再 RENAME，约束文本不会跟随改名，表会损坏；
     * 且带自引用外键的表不支持单条 INSERT 写入存在父子关系的多行数据。
     * 因此这里改为：无约束暂存表保存数据 → 删除原表 → 直接按正式表名建表（自引用指向正式名）
     * → 按自引用依赖分批写入数据。
     */
    private void rebuildSelfReferencingTable(String schema, String originalName, String newName,
                                             List<? extends DBColumn> columns, List<? extends DBCheck> checks,
                                             List<DBForeignKey> foreignKeys, List<? extends DBIndex> indexes,
                                             DBTable table, List<String> uniqueConstraints) {
        String stagingName = "__easyshell_tmp_" + originalName;
        stagingName = stagingName.replaceAll("[^A-Za-z0-9_]", "_");
        if (stagingName.length() > 50) {
            stagingName = stagingName.substring(0, 50);
        }
        List<DBColumn> oldColumns = this.selectColumns(new DBColumnSelectParam(null, schema, originalName));
        List<DBColumn> newColumns = DuckdbDdlUtil.effectiveColumns(columns);
        List<String> targetCols = new ArrayList<>();
        List<String> sourceCols = new ArrayList<>();
        for (DBColumn column : newColumns) {
            if (column.isGenerated()) {
                continue;
            }
            String oldName = column.isNameChanged() && StringUtil.isNotBlank(column.originalName())
                    ? column.originalName() : column.getName();
            if (oldColumns.stream().anyMatch(c -> c.getName().equalsIgnoreCase(oldName))) {
                targetCols.add(DuckdbDdlUtil.quote(column.getName()));
                sourceCols.add(DuckdbDdlUtil.quote(oldName));
            }
        }
        // 先生成建表语句：其中会为自增列回填序列名，后续同步序列最大值时依赖该名称
        List<String> createStatements = DuckdbDdlUtil.tableCreateStatements(schema, newName, columns, checks, foreignKeys, uniqueConstraints);
        List<String> sequenceSyncs = new ArrayList<>();
        for (DBColumn column : newColumns) {
            if (column.isAutoIncrement() && StringUtil.isNotBlank(column.getAutoIncrementSequenceName())) {
                String oldColumn = column.isNameChanged() && StringUtil.isNotBlank(column.originalName())
                        ? column.originalName() : column.getName();
                Long max = this.selectMaxLong(schema, originalName, oldColumn);
                if (max != null) {
                    sequenceSyncs.add(this.sequenceSyncSql(schema, column.getAutoIncrementSequenceName(), max));
                }
            }
        }
        List<String> views = this.dependentViewSqls(schema, originalName);
        List<String> pre = new ArrayList<>();
        pre.add("DROP TABLE IF EXISTS " + DuckdbDdlUtil.qualified(schema, stagingName));
        if (!targetCols.isEmpty()) {
            StringBuilder select = new StringBuilder();
            for (int i = 0; i < targetCols.size(); i++) {
                if (i > 0) {
                    select.append(", ");
                }
                select.append(sourceCols.get(i)).append(" AS ").append(targetCols.get(i));
            }
            pre.add("CREATE TABLE " + DuckdbDdlUtil.qualified(schema, stagingName) + " AS SELECT "
                    + select + " FROM " + DuckdbDdlUtil.qualified(schema, originalName));
        }
        for (String viewSql : views) {
            String viewName = this.viewNameOf(viewSql);
            if (viewName != null) {
                pre.add("DROP VIEW IF EXISTS " + DuckdbDdlUtil.qualified(schema, viewName));
            }
        }
        pre.add("DROP TABLE " + DuckdbDdlUtil.qualified(schema, originalName));
        pre.addAll(createStatements);
        pre.addAll(sequenceSyncs);
        try {
            this.executeSqlList(null, schema, pre);
        } catch (Exception ex) {
            this.throwRebuildException(originalName, ex);
        }
        try {
            if (!targetCols.isEmpty()) {
                this.copyStagingRows(schema, stagingName, newName, targetCols, foreignKeys);
            }
            List<String> after = new ArrayList<>();
            for (String viewSql : views) {
                String sql = DuckdbDdlUtil.stripSemicolon(viewSql);
                if (!StringUtil.equalsIgnoreCase(originalName, newName)) {
                    sql = this.renameTableInSql(sql, schema, originalName, newName);
                }
                after.add(sql);
            }
            for (DBIndex index : indexes) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                DuckdbIndex indexCopy = new DuckdbIndex();
                indexCopy.copyIndex(index);
                indexCopy.setTableName(newName);
                String sql = DuckdbDdlUtil.structuredIndexDefinition(indexCopy, schema, newName);
                if (StringUtil.isBlank(sql) && StringUtil.isNotBlank(index.getDefinition())) {
                    sql = ShellIndexHelper.renameDefinition(index.getDefinition(), indexCopy.getName());
                }
                if (StringUtil.isNotBlank(sql)) {
                    after.add(DuckdbDdlUtil.stripSemicolon(sql) + ";");
                }
            }
            after.addAll(DuckdbDdlUtil.commentStatements(schema, newName, this.tableComment(table), newColumns));
            this.executeSqlList(null, schema, after);
        } finally {
            try {
                this.executeSqlSimple(null, schema, "DROP TABLE IF EXISTS " + DuckdbDdlUtil.qualified(schema, stagingName));
            } catch (Exception ex) {
                JulLog.debug("Drop DuckDB rebuild staging table failed: {}", ex.getMessage());
            }
        }
    }

    /**
     * 把暂存表数据写入带自引用外键的新表。
     * DuckDB 不支持在单条 INSERT 中写入互相引用的行，这里每轮只写入其自引用父行已存在的记录。
     */
    private void copyStagingRows(String schema, String stagingName, String tableName,
                                 List<String> targetCols, List<DBForeignKey> foreignKeys) {
        List<String> conditions = new ArrayList<>();
        for (DBForeignKey fk : foreignKeys) {
            if (fk == null || fk.isDeleted() || fk.isInvalid()) {
                continue;
            }
            if (!StringUtil.equalsIgnoreCase(fk.getReferencedTable(), tableName)) {
                continue;
            }
            List<String> local = fk.getColumns();
            List<String> ref = fk.getReferencedColumns();
            if (CollectionUtil.isEmpty(local) || CollectionUtil.isEmpty(ref)) {
                continue;
            }
            int size = Math.min(local.size(), ref.size());
            List<String> nullChecks = new ArrayList<>();
            List<String> matches = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                nullChecks.add("s." + DuckdbDdlUtil.quote(local.get(i)) + " IS NULL");
                matches.add("p." + DuckdbDdlUtil.quote(ref.get(i)) + " = s." + DuckdbDdlUtil.quote(local.get(i)));
            }
            // MATCH SIMPLE 语义：任一外键列为 NULL 时该行不受此约束检查
            conditions.add("(" + String.join(" OR ", nullChecks) + " OR EXISTS (SELECT 1 FROM "
                    + DuckdbDdlUtil.qualified(schema, tableName) + " p WHERE "
                    + String.join(" AND ", matches) + "))");
        }
        String finalTable = DuckdbDdlUtil.qualified(schema, tableName);
        String stagingTable = DuckdbDdlUtil.qualified(schema, stagingName);
        String columnList = String.join(", ", targetCols);
        if (conditions.isEmpty()) {
            this.executeSqlSimple(null, schema, "INSERT INTO " + finalTable + " (" + columnList + ") SELECT "
                    + columnList + " FROM " + stagingTable);
            return;
        }
        String batchName = "__easyshell_rebuild_batch";
        String batchTable = DuckdbDdlUtil.quote(batchName);
        String predicate = String.join(" AND ", conditions);
        try {
            while (true) {
                this.executeSqlSimple(null, schema, "DROP TABLE IF EXISTS " + batchTable);
                this.executeSqlSimple(null, schema, "CREATE TEMP TABLE " + batchTable
                        + " AS SELECT rowid AS __easyshell_rid, s.* FROM " + stagingTable + " s WHERE " + predicate);
                long count = this.selectCountLong(null, batchName);
                if (count == 0) {
                    break;
                }
                this.executeSqlSimple(null, schema, "INSERT INTO " + finalTable + " (" + columnList + ") SELECT "
                        + columnList + " FROM " + batchTable);
                this.executeSqlSimple(null, schema, "DELETE FROM " + stagingTable
                        + " WHERE rowid IN (SELECT __easyshell_rid FROM " + batchTable + ")");
                this.executeSqlSimple(null, schema, "DROP TABLE " + batchTable);
            }
            if (this.selectCountLong(schema, stagingName) > 0) {
                throw new ShellException("DuckDB table " + tableName
                        + " has self-referencing foreign key data with cyclic references or rows that cannot be written in dependency order; rebuild did not complete");
            }
        } finally {
            try {
                this.executeSqlSimple(null, schema, "DROP TABLE IF EXISTS " + batchTable);
            } catch (Exception ex) {
                JulLog.debug("Drop DuckDB rebuild batch table failed: {}", ex.getMessage());
            }
        }
    }

    private long selectCountLong(String schema, String table) {
        String sql = "SELECT COUNT(*) FROM " + (StringUtil.isBlank(schema) ? "" : DuckdbDdlUtil.qualified(schema, table));
        if (StringUtil.isBlank(schema)) {
            sql = "SELECT COUNT(*) FROM " + DuckdbDdlUtil.quote(table);
        }
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            if (rs.next()) {
                Object value = rs.getObject(1);
                if (value instanceof Number number) {
                    return number.longValue();
                }
                if (value != null) {
                    return Long.parseLong(value.toString());
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read DuckDB table count failed: {}", ex.getMessage());
        }
        return 0;
    }

    private void throwRebuildException(String originalName, Exception ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        if ((message.toLowerCase(Locale.ROOT).contains("foreign key constraint") || message.toLowerCase(Locale.ROOT).contains("main key table"))) {
            throw new ShellException("DuckDB table " + originalName + " is referenced by a foreign key from another table and cannot be rebuilt; drop the referencing foreign key first", ex);
        }
        throw ex instanceof ShellException shellException ? shellException : new ShellException(ex);
    }

    /**
     * 执行 dependentViewNames 操作。
     *
     * @param tableName 表名称。
     * @return 处理结果。
     */
    public List<String> dependentViewNames(String tableName) {
        return this.dependentViewNames(this.schemaName(null, null), tableName);
    }

    /**
     * 执行 dependentViewNames 操作。
     *
     * @param schema 模式。
     * @param tableName 表名称。
     * @return 处理结果。
     */
    public List<String> dependentViewNames(String schema, String tableName) {
        schema = this.schemaName(null, schema);
        List<String> names = new ArrayList<>();
        for (String viewSql : this.dependentViewSqls(schema, tableName)) {
            String viewName = this.viewNameOf(viewSql);
            if (viewName != null) {
                names.add(viewName);
            }
        }
        return names;
    }

    private List<String> dependentViewSqls(String schema, String tableName) {
        List<String> views = new ArrayList<>();
        String sql = "SELECT sql FROM duckdb_views() WHERE database_name = current_database() "
                + "AND schema_name = ? AND NOT internal ORDER BY view_name";
        Pattern pattern = Pattern.compile("(?i)(?<![A-Za-z0-9_])(?:\"" + Pattern.quote(tableName) + "\"|" + Pattern.quote(tableName) + ")(?![A-Za-z0-9_])");
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String viewSql = rs.getString(1);
                    if (viewSql != null && pattern.matcher(viewSql).find()) {
                        views.add(viewSql);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Find DuckDB dependent views failed: {}", ex.getMessage());
        }
        return views;
    }

    private String viewNameOf(String createViewSql) {
        Matcher matcher = Pattern.compile("(?is)VIEW\\s+(?:(?:\"(?:[^\"]|\"\")+\"|[A-Za-z0-9_]+)\\s*\\.\\s*)?(\"(?:[^\"]|\"\")+\"|[A-Za-z0-9_]+)\\s+AS").matcher(createViewSql);
        if (matcher.find()) {
            return unquoteIdentifier(matcher.group(1));
        }
        return null;
    }

    private String renameTableInSql(String sql, String schema, String oldName, String newName) {
        String prefix = "";
        String body = sql;
        Matcher matcher = Pattern.compile("(?is)^(\\s*CREATE\\s+(?:OR\\s+REPLACE\\s+)?VIEW\\s+.*?\\s+AS\\b)(.*)$").matcher(sql);
        if (matcher.matches()) {
            prefix = matcher.group(1);
            body = matcher.group(2);
        }
        body = body.replace(DuckdbDdlUtil.qualified(schema, oldName), DuckdbDdlUtil.qualified(schema, newName));
        body = body.replaceAll("(?i)(?<![A-Za-z0-9_])(?:\"" + Pattern.quote(oldName) + "\"|" + Pattern.quote(oldName) + ")(?![A-Za-z0-9_])", Matcher.quoteReplacement(DuckdbDdlUtil.quote(newName)));
        return prefix + body;
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String oldName = param.getName();
        String newName = param.getNewName();
        List<String> statements = new ArrayList<>();
        // DuckDB 存在触发器依赖时 ALTER TABLE RENAME 会报 Dependency Error；先保留定义并删除，改名后重建。
        List<DBTrigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(param.getDbName(), schema, oldName));
        List<String> views = this.dependentViewSqls(schema, oldName);
        for (String viewSql : views) {
            String viewName = this.viewNameOf(viewSql);
            if (viewName != null) {
                statements.add("DROP VIEW IF EXISTS " + DuckdbDdlUtil.qualified(schema, viewName));
            }
        }
        // DuckDB 的索引在 catalog 中依赖所属表，存在索引时 ALTER TABLE RENAME 会报 Dependency Error；
        // 先删除表上的索引，重命名后再按原索引名和新表名重建
        List<DuckdbIndex> indexes = new ArrayList<>();
        DBIndexSelectParam indexParam = new DBIndexSelectParam(param.getDbName(), schema, null);
        indexParam.setTableName(oldName);
        for (DBIndex old : this.<DBIndex>selectIndexes(indexParam)) {
            DuckdbIndex copy = new DuckdbIndex();
            copy.copyIndex(old);
            copy.setSchema(schema);
            copy.setTableName(newName);
            copy.setDefinition(null);
            indexes.add(copy);
            statements.add("DROP INDEX IF EXISTS " + DuckdbDdlUtil.qualified(schema, old.getName()));
        }
        for (DBTrigger trigger : triggers) {
            if (trigger != null && StringUtil.isNotBlank(trigger.getName())) {
                statements.add("DROP TRIGGER IF EXISTS " + DuckdbDdlUtil.quote(trigger.getName())
                        + " ON " + DuckdbDdlUtil.qualified(schema, oldName));
            }
        }
        statements.add("ALTER TABLE " + DuckdbDdlUtil.qualified(schema, oldName) + " RENAME TO " + DuckdbDdlUtil.quote(newName));
        for (String viewSql : views) {
            statements.add(DuckdbDdlUtil.stripSemicolon(this.renameTableInSql(viewSql, schema, oldName, newName)));
        }
        for (DuckdbIndex index : indexes) {
            String sql = DuckdbDdlUtil.indexDefinition(index, schema, newName);
            if (StringUtil.isNotBlank(sql)) {
                statements.add(DuckdbDdlUtil.stripSemicolon(sql));
            }
        }
        for (DBTrigger trigger : triggers) {
            if (trigger == null || StringUtil.isBlank(trigger.getName())) {
                continue;
            }
            if (StringUtil.isNotBlank(trigger.getDefinition())) {
                trigger.setDefinition(this.renameTableInSql(trigger.getDefinition(), schema, oldName, newName));
            }
            trigger.setSchema(schema);
            trigger.setTableName(newName);
            String sql = DuckdbDdlUtil.triggerDefinition(trigger, schema, newName);
            if (StringUtil.isNotBlank(sql)) {
                statements.add(DuckdbDdlUtil.stripSemicolon(sql));
            }
        }
        this.executeSqlList(null, schema, statements);
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String sourceName = param.getName();
        String targetName = param.getNewName();
        if (StringUtil.isBlank(targetName)) {
            throw new IllegalArgumentException("DuckDB clone table name is empty");
        }
        List<DuckdbColumn> sourceColumns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, sourceName));
        if (CollectionUtil.isEmpty(sourceColumns)) {
            throw new IllegalArgumentException("DuckDB table does not exist: " + sourceName);
        }
        List<DuckdbCheck> checks = this.selectChecks(new DBCheckSelectParam(param.getDbName(), schema, sourceName));
        List<DuckdbForeignKey> fks = this.selectForeignKeys(new DBForeignKeySelectParam(param.getDbName(), schema, sourceName));
        List<String> uniqueConstraints = this.uniqueConstraintDefinitions(schema, sourceName, sourceColumns);
        List<DuckdbColumn> columns = new ArrayList<>();
        for (DuckdbColumn column : sourceColumns) {
            DuckdbColumn copy = new DuckdbColumn();
            copy.copyColumn(column);
            copy.setCreated(true);
            copy.setSchema(schema);
            copy.setTableName(targetName);
            copy.setAutoIncrementSequenceName(null);
            columns.add(copy);
        }
        List<String> statements = new ArrayList<>(DuckdbDdlUtil.tableCreateStatements(
                schema, targetName, columns, checks, fks, uniqueConstraints));
        if (param.isIncludeRecord()) {
            List<String> names = sourceColumns.stream().filter(c -> !c.isGenerated())
                    .map(c -> DuckdbDdlUtil.quote(c.getName())).toList();
            if (!names.isEmpty()) {
                statements.add("INSERT INTO " + DuckdbDdlUtil.qualified(schema, targetName) + " ("
                        + String.join(", ", names) + ") SELECT " + String.join(", ", names)
                        + " FROM " + DuckdbDdlUtil.qualified(schema, sourceName));
            }
            for (DuckdbColumn column : columns) {
                if (column.isAutoIncrement() && StringUtil.isNotBlank(column.getAutoIncrementSequenceName())) {
                    Long max = this.selectMaxLong(schema, sourceName, column.getName());
                    if (max != null) {
                        statements.add(this.sequenceSyncSql(schema, column.getAutoIncrementSequenceName(), max));
                    }
                }
            }
        }
        DBIndexSelectParam indexParam = new DBIndexSelectParam(param.getDbName(), schema, null);
        indexParam.setTableName(sourceName);
        for (DBIndex old : this.<DBIndex>selectIndexes(indexParam)) {
            DuckdbIndex copy = new DuckdbIndex();
            copy.copyIndex(old);
            copy.setSchema(schema);
            copy.setTableName(targetName);
            copy.setName(this.cloneIndexName(targetName, old.getName()));
            copy.setDefinition(null);
            String sql = DuckdbDdlUtil.indexDefinition(copy, schema, targetName);
            if (StringUtil.isNotBlank(sql)) {
                statements.add(sql);
            }
        }
        this.executeSqlList(null, schema, statements);
        return targetName;
    }

    /**
     * 生成克隆表的索引名。
     * <p>
     * DuckDB 的索引名在 schema 内唯一，且克隆链变长后“目标表名_源索引名”很容易超过长度上限；
     * 若直接截断，多个共享前缀的源索引会被截成同一个名字，导致 CREATE INDEX 报已存在。
     * 这里在超长时改为截断前缀并附加基于目标表名与源索引名的哈希后缀，保证唯一。
     *
     * @param targetName 目标表名
     * @param sourceIndexName 源索引名
     * @return 克隆后的索引名
     */
    private String cloneIndexName(String targetName, String sourceIndexName) {
        String name = targetName + "_" + StringUtil.blankToDefault(sourceIndexName, "idx");
        if (name.length() <= 60) {
            return name;
        }
        String suffix = "_" + Integer.toUnsignedString((targetName + ":" + sourceIndexName).hashCode(), 36);
        return name.substring(0, 60 - suffix.length()) + suffix;
    }

    @Override
    public void clearTable(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DELETE FROM " + DuckdbDdlUtil.qualified(schema, object.getName()));
    }

    @Override
    public void truncateTable(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DELETE FROM " + DuckdbDdlUtil.qualified(schema, object.getName()));
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        String name = object.getName();
        List<String> statements = new ArrayList<>();
        for (String viewSql : this.dependentViewSqls(schema, name)) {
            String viewName = this.viewNameOf(viewSql);
            if (viewName != null) {
                statements.add("DROP VIEW IF EXISTS " + DuckdbDdlUtil.qualified(schema, viewName));
            }
        }
        statements.add("DROP TABLE " + DuckdbDdlUtil.qualified(schema, name));
        try {
            this.executeSqlList(null, schema, statements);
        } catch (Exception ex) {
            String message = ex.getMessage() == null ? "" : ex.getMessage();
            if ((message.toLowerCase(Locale.ROOT).contains("foreign key constraint") || message.toLowerCase(Locale.ROOT).contains("main key table"))) {
                throw new ShellException("DuckDB table " + name + " is referenced by a foreign key from another table and cannot be dropped; drop the referencing foreign key first", ex);
            }
            throw ex instanceof ShellException shellException ? shellException : new ShellException(ex);
        }
    }

    @Override
    public void dropTableIfExists(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DROP TABLE IF EXISTS " + DuckdbDdlUtil.qualified(schema, object.getName()));
    }

    // ===== 视图 DDL =====

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        DBView view = param.getView();
        String schema = this.schemaName(param.getDbName(), StringUtil.blankToDefault(view.getSchema(), param.getSchema()));
        String name = StringUtil.blankToDefault(param.getViewName(), view.getName());
        String definition = DuckdbDdlUtil.stripSemicolon(view.getDefinition());
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("DuckDB view definition is empty");
        }
        List<String> statements = new ArrayList<>();
        statements.add("CREATE VIEW " + DuckdbDdlUtil.qualified(schema, name) + " AS " + definition);
        if (StringUtil.isNotBlank(view.getComment())) {
            statements.add("COMMENT ON VIEW " + DuckdbDdlUtil.qualified(schema, name)
                    + " IS " + DuckdbDdlUtil.literal(view.getComment()));
        }
        this.executeSqlList(null, schema, statements);
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        DBView view = param.getView();
        String schema = this.schemaName(param.getDbName(), StringUtil.blankToDefault(view.getSchema(), param.getSchema()));
        String originalName = StringUtil.blankToDefault(view.originalName(), view.getName());
        String name = StringUtil.blankToDefault(param.getViewName(), view.getName());
        String definition = DuckdbDdlUtil.stripSemicolon(view.getDefinition());
        List<String> statements = new ArrayList<>();
        if (!StringUtil.equalsIgnoreCase(originalName, name)) {
            statements.add("DROP VIEW IF EXISTS " + DuckdbDdlUtil.qualified(schema, originalName));
            statements.add("CREATE VIEW " + DuckdbDdlUtil.qualified(schema, name) + " AS " + definition);
        } else {
            statements.add("CREATE OR REPLACE VIEW " + DuckdbDdlUtil.qualified(schema, name) + " AS " + definition);
        }
        if (StringUtil.isNotBlank(view.getComment())) {
            statements.add("COMMENT ON VIEW " + DuckdbDdlUtil.qualified(schema, name)
                    + " IS " + DuckdbDdlUtil.literal(view.getComment()));
        } else if (view.isCommentChanged()) {
            statements.add("COMMENT ON VIEW " + DuckdbDdlUtil.qualified(schema, name) + " IS NULL");
        }
        this.executeSqlList(null, schema, statements);
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        String schema = this.nameSchema(param);
        this.executeSqlSimple(null, schema, "ALTER VIEW " + DuckdbDdlUtil.qualified(schema, param.getName())
                + " RENAME TO " + DuckdbDdlUtil.quote(param.getNewName()));
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        DuckdbView source = this.selectView(new DBViewSelectParam(param.getDbName(), schema, param.getName()));
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("DuckDB view does not exist: " + param.getName());
        }
        this.executeSqlSimple(null, schema, "CREATE VIEW " + DuckdbDdlUtil.qualified(schema, param.getNewName())
                + " AS " + DuckdbDdlUtil.stripSemicolon(source.getDefinition()));
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        String schema = this.schemaName(view.getDbName(), view.getSchema());
        this.executeSqlSimple(null, schema, "DROP VIEW " + DuckdbDdlUtil.qualified(schema, view.getName()));
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DROP VIEW IF EXISTS " + DuckdbDdlUtil.qualified(schema, object.getName()));
    }

    // ===== 记录 CRUD =====

    private String tableOf(DBRecordSelectParam<?, ?> param) {
        return this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
    }

    @Override
    public List<DuckdbRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName())));
            param.columns(columns);
        }
        List<DuckdbRecord> records = new ArrayList<>();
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
            try (Statement statement = this.connection().createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                Statement ignored = null;
                long index = 0;
                while (rs.next()) {
                    if (index < start) {
                        index++;
                        continue;
                    }
                    if (limit >= 0 && records.size() >= limit) {
                        break;
                    }
                    DuckdbRecord record = new DuckdbRecord(new DBColumns<>(columns), param.isReadonly());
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
                        record.putValue(column, ShellDuckdbDataUtil.valueStandardization(value));
                    }
                    records.add(record);
                    index++;
                }
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public DuckdbRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName())));
            param.columns(columns);
        }
        try {
            StringBuilder builder = new StringBuilder("SELECT * FROM ").append(this.tableOf(param)).append(" WHERE ");
            Object keyValue = null;
            boolean useKey = param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName());
            if (useKey) {
                keyValue = param.getPrimaryKey().data();
                builder.append(this.quote(param.getPrimaryKey().getColumnName()))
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
            try (PreparedStatement statement = this.connection().prepareStatement(sql)) {
                if (useKey && keyValue != null) {
                    statement.setObject(1, keyValue);
                }
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    DuckdbRecord record = new DuckdbRecord(new DBColumns<>(columns), param.isReadonly());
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
                        record.putValue(column, ShellDuckdbDataUtil.valueStandardization(value));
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
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ").append(this.tableOf(param));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = this.connection().createStatement();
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
            builder.append(this.quote(filter.columnName())).append(' ').append(condition);
            nextJoin = filter.getJoinSymbol();
        }
        return builder.toString();
    }

    private record DuckdbColumnValue(String column, Object value) {
    }

    private List<DuckdbColumnValue> recordValues(DBRecordData recordData) {
        List<DuckdbColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                values.add(new DuckdbColumnValue(entry.getKey().getName(),
                        ShellDuckdbDataUtil.valueStandardization(entry.getValue())));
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
            List<DuckdbColumnValue> values = this.recordValues(param.getRecord());
            String table = this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
            StringBuilder sql = new StringBuilder("INSERT INTO ").append(table);
            if (values.isEmpty()) {
                sql.append(" DEFAULT VALUES");
            } else {
                sql.append(" (").append(values.stream().map(item -> this.quote(item.column()))
                        .collect(Collectors.joining(", "))).append(") VALUES (")
                        .append(String.join(", ", Collections.nCopies(values.size(), "?"))).append(")");
            }
            boolean returnKey = param.getPrimaryKey() != null
                    && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())
                    && (param.getPrimaryKey().shouldReturnData() || param.getPrimaryKey().data() == null);
            if (returnKey) {
                sql.append(" RETURNING ").append(this.quote(param.getPrimaryKey().getColumnName()));
            }
            this.printSql(sql.toString());
            // 触发器主体、列默认表达式等可能使用未限定对象名，DML 前必须切换到表所在 schema，
            // 否则 DuckDB 会按连接当前 schema 解析并报 Catalog Error。
            try (PreparedStatement statement = this.connection(param.getDbName(), param.getSchema())
                    .prepareStatement(sql.toString())) {
                int index = 1;
                for (DuckdbColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                if (returnKey) {
                    try (ResultSet rs = statement.executeQuery()) {
                        Object key = rs.next() ? rs.getObject(1) : null;
                        // 主键未必是数值（如 UUID 默认值 gen_random_uuid()），只有数值才归一为 long，
                        // 其余类型保留原对象，避免回查时直接抛类型转换异常。
                        param.getPrimaryKey().setReturnData(key instanceof Number number ? number.longValue() : key);
                    }
                    return 1;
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
        List<DuckdbColumnValue> values = this.recordValues(param.getUpdateRecord());
        if (values.isEmpty()) {
            return 0;
        }
        List<DuckdbColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new DuckdbColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("DuckDB update condition is empty");
        }
        try {
            String table = this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
            StringBuilder builder = new StringBuilder("UPDATE ").append(table).append(" SET ");
            builder.append(values.stream().map(item -> this.quote(item.column()) + " = ?")
                    .collect(Collectors.joining(", ")));
            builder.append(" WHERE ");
            builder.append(conditions.stream().map(item -> this.quote(item.column())
                            + (item.value() == null ? " IS NULL" : " = ?"))
                    .collect(Collectors.joining(" AND ")));
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(param.getDbName(), param.getSchema())
                    .prepareStatement(sql)) {
                int index = 1;
                for (DuckdbColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                for (DuckdbColumnValue condition : conditions) {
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
        this.checkWritable();
        if (param == null) {
            return 0;
        }
        List<DuckdbColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new DuckdbColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("DuckDB delete condition is empty");
        }
        try {
            String table = this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
            StringBuilder builder = new StringBuilder("DELETE FROM ").append(table).append(" WHERE ");
            builder.append(conditions.stream().map(item -> this.quote(item.column())
                            + (item.value() == null ? " IS NULL" : " = ?"))
                    .collect(Collectors.joining(" AND ")));
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(param.getDbName(), param.getSchema())
                    .prepareStatement(sql)) {
                int index = 1;
                for (DuckdbColumnValue condition : conditions) {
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

    // ===== SQL 执行 =====

    private static boolean isTransactionControl(String sql) {
        String upper = sql == null ? "" : sql.trim().toUpperCase(Locale.ROOT);
        return upper.equals("BEGIN") || upper.startsWith("BEGIN ") || upper.startsWith("START TRANSACTION")
                || upper.equals("COMMIT") || upper.startsWith("COMMIT ")
                || upper.equals("ROLLBACK") || upper.startsWith("ROLLBACK ")
                || upper.equals("END") || upper.startsWith("END ")
                || upper.equals("ABORT") || upper.startsWith("ABORT ");
    }

    @Override
    public ShellDuckdbExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (DBQueryResult result : results.getResults()) {
            if (result instanceof ShellDuckdbExecuteResult duckResult) {
                return duckResult;
            }
        }
        return null;
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        String scope = this.schemaName(database, schema);
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        if (this.isReadonly()) {
            for (String item : sqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.DUCKDB)
                        && !isTransactionControl(item)) {
                    return this.readonlyError(item);
                }
            }
        }
        this.printSql(sql);
        DBQueryResults<ShellDuckdbExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        boolean oldAutoCommit = true;
        boolean transactional = false;
        boolean failed = false;
        String failedSql = null;
        try {
            connection = this.connection(database, scope);
            oldAutoCommit = connection.getAutoCommit();
            boolean containsTx = sqlList.stream().anyMatch(ShellDuckdbClient::isTransactionControl);
            transactional = oldAutoCommit && !containsTx;
            if (transactional) {
                connection.setAutoCommit(false);
            }
            for (String item : sqlList) {
                if (StringUtil.isBlank(item)) {
                    continue;
                }
                String execSql = item.trim();
                failedSql = execSql;
                ShellDuckdbExecuteResult result = new ShellDuckdbExecuteResult();
                result.setContent(execSql);
                long startTime = System.nanoTime();
                try {
                    String upper = execSql.toUpperCase(Locale.ROOT);
                    if (upper.equals("BEGIN") || upper.startsWith("BEGIN ") || upper.startsWith("START TRANSACTION")) {
                        connection.setAutoCommit(false);
                        result.setUpdateCount(0);
                    } else if (upper.equals("COMMIT") || upper.startsWith("COMMIT ") || upper.equals("END")) {
                        connection.commit();
                        connection.setAutoCommit(true);
                        result.setUpdateCount(0);
                    } else if (upper.equals("ROLLBACK") || upper.startsWith("ROLLBACK ") || upper.equals("ABORT")) {
                        connection.rollback();
                        connection.setAutoCommit(true);
                        result.setUpdateCount(0);
                    } else {
                        // DuckDB 语句失败后 Statement 会被驱动关闭，必须一条 SQL 新建一个 Statement
                        try (Statement statement = connection.createStatement()) {
                            boolean hasResult = statement.execute(execSql);
                            if (hasResult) {
                                try (ResultSet rs = statement.getResultSet()) {
                                    result.parseResult(rs, connection, this.isReadonly());
                                    result.setFullColumn(new DBBaseSqlParser(execSql, this.getDialect()).isFullColumn(execSql));
                                    for (DBColumn column : result.getColumns()) {
                                        if (StringUtil.isBlank(column.getDbName())) {
                                            column.setDbName(scope);
                                        }
                                    }
                                }
                            } else {
                                result.setUpdateCount(Math.max(0, statement.getUpdateCount()));
                            }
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
            if (transactional && connection != null) {
                try {
                    connection.rollback();
                } catch (Exception ignored) {
                }
            }
            String message = ex.getMessage();
            if (StringUtil.isBlank(message)) {
                message = ex.getClass().getSimpleName();
            }
            if (failedSql != null) {
                message = message + " [SQL: " + failedSql + "]";
            }
            results.parseError(new RuntimeException(message, ex));
        } finally {
            if (failed) {
                this.restoreAutoCommit(connection, true);
            } else if (transactional) {
                this.restoreAutoCommit(connection, oldAutoCommit);
            }
        }
        return results;
    }

    private DBQueryResults<? extends DBQueryResult> readonlyError(String sql) {
        DBQueryResults<ShellDuckdbExecuteResult> results = new DBQueryResults<>();
        results.setErrMsg("DuckDB connection is read-only: " + sql.trim());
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
        String scope = this.schemaName(database, schema);
        Connection connection = null;
        boolean oldAutoCommit = true;
        int count = 0;
        try {
            connection = this.connection(database, scope);
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                try (Statement statement = connection.createStatement()) {
                    count += Math.max(0, statement.executeUpdate(sql));
                }
            }
            connection.commit();
            return count;
        } catch (Exception ex) {
            if (connection != null) {
                try {
                    connection.rollback();
                } catch (Exception ignored) {
                }
            }
            throw new ShellException(ex);
        } finally {
            this.restoreAutoCommit(connection, oldAutoCommit);
        }
    }

    @Override
    public DBQueryResults<ShellDuckdbExecuteResult> explainSql(String dbName, String schema, String sql) {
        String scope = this.schemaName(dbName, schema);
        DBQueryResults<ShellDuckdbExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String trimmed = statement.trim();
            String explain = trimmed.toUpperCase(Locale.ROOT).startsWith("EXPLAIN")
                    ? trimmed : "EXPLAIN " + trimmed;
            DBQueryResults<? extends DBQueryResult> one = this.executeSql(dbName, scope, explain);
            if (one.getResults() != null) {
                for (DBQueryResult result : one.getResults()) {
                    result.setContent(statement);
                    if (result instanceof ShellDuckdbExecuteResult duckResult) {
                        results.addResult(duckResult);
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
            Statement statement = this.connection().createStatement();
            boolean hasResult = statement.execute(execSql);
            results.add(statement, hasResult ? statement.getResultSet() : null);
        }
        return results;
    }

    @Override
    public DBRawQueryResults executeSqlRaw(String sql) throws Exception {
        return this.executeSqlRaw(null, sql);
    }

    private void restoreAutoCommit(Connection connection, boolean autoCommit) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.setAutoCommit(autoCommit);
            }
        } catch (Exception ex) {
            JulLog.debug("Restore DuckDB auto commit failed: {}", ex.getMessage());
        }
    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        }
    }

    // ===== 元信息与特性 =====

    @Override
    public String selectClientCharacter() {
        return "UTF-8";
    }

    @Override
    public String selectProduct() {
        try {
            DatabaseMetaData metaData = this.connection().getMetaData();
            String product = metaData.getDatabaseProductName();
            return StringUtil.blankToDefault(product, "DuckDB");
        } catch (Exception ex) {
            return "DuckDB";
        }
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version;
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT version()")) {
            version = rs.next() ? rs.getString(1) : "DuckDB";
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        this.putProperty("version", version);
        return version;
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        if (feature == DBFeature.CHECK) {
            return true;
        }
        return false;
    }

    @Override
    public boolean isSupportTriggerFeature() {
        try {
            String version = this.selectVersion();
            Matcher matcher = Pattern.compile("(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?").matcher(version);
            if (!matcher.find()) {
                return false;
            }
            int major = Integer.parseInt(matcher.group(1));
            int minor = matcher.group(2) == null ? 0 : Integer.parseInt(matcher.group(2));
            int patch = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));
            return major > 2 || (major == 2 && (minor > 0 || patch >= 0));
        } catch (Exception ex) {
            JulLog.warn("Check DuckDB trigger feature failed: {}", ex.getMessage());
            return false;
        }
    }

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        // DuckDB 无会话级外键检查开关
    }

    @Override
    public String connectName() {
        return this.shellConnect.getName();
    }
}
