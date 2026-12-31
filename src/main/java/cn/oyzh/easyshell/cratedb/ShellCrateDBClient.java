package cn.oyzh.easyshell.cratedb;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.easyshell.cratedb.generator.table.CrateDBTableCreateSqlGenerator;
import cn.oyzh.easyshell.cratedb.generator.view.CrateDBViewCreateSqlGenerator;
import cn.oyzh.easyshell.cratedb.object.CrateDBCheck;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBIndex;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecord;
import cn.oyzh.easyshell.cratedb.object.CrateDBSchema;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.easyshell.cratedb.object.CrateDBViewUpdateMapping;
import cn.oyzh.easyshell.cratedb.generator.table.CrateDBTableAlertSqlGenerator;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.cratedb.ShellCrateDBExecuteResult;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBDataUtil;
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
import cn.oyzh.fx.db.param.DBObjectParam;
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
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CrateDB 原生客户端。
 * <p>
 * 独立协议实现（不走通用 JDBC 兼容客户端）：通过 crate-jdbc 连接 CrateDB 的 PostgreSQL 线协议，
 * 单 catalog（crate）+ 多 schema（默认 doc）。元数据读取 information_schema 与
 * {@code SHOW CREATE TABLE}；索引与检查约束内联在建表语句中，不支持外键、触发器、序列、UNIQUE 约束；
 * 修改表/索引/检查约束统一采用临时表重建。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBClient implements ShellBaseClient, DBClient {

    /**
     * 默认模式
     */
    public static final String DEFAULT_SCHEMA = ShellCrateDBHelper.DEFAULT_SCHEMA;

    /**
     * 目录名称
     */
    public static final String DEFAULT_DB_NAME = ShellCrateDBHelper.DEFAULT_DATABASE;

    /**
     * 索引设计语句（CREATE INDEX ... ON table USING ...）
     */
    private static final Pattern INDEX_DESIGN = Pattern.compile(
            "(?is)^CREATE\\s+INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?(\"(?:[^\"]|\"\")*\"|\\S+)\\s+ON\\s+((?:\"(?:[^\"]|\"\")*\"|\\S+)(?:\\.(?:\"(?:[^\"]|\"\")*\"|\\S+))?)\\s+"
                    + "(?:USING\\s+(FULLTEXT|PLAIN)\\s*)?\\((.*?)\\)\\s*(WITH\\s*\\(.*\\))?$");

    private final ShellConnect shellConnect;

    protected volatile ShellCrateDBConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    public ShellCrateDBClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    // ===== 连接与属性 =====

    @Override
    public DBDialect getDialect() {
        return DBDialect.CRATEDB;
    }

    @Override
    public Connection connection(String database, String schema) throws Exception {
        Connection connection = this.connection();
        if (connection == null) {
            throw new ShellException("CrateDB connection is unavailable");
        }
        String scope = this.schemaName(database, schema);
        try {
            if (!StringUtil.equalsIgnoreCase(connection.getSchema(), scope)) {
                connection.setSchema(scope);
            }
        } catch (Exception ex) {
            JulLog.debug("Switch CrateDB schema failed: {}", ex.getMessage());
        }
        this.getConnManager().recordScope(this.currentCatalog(), scope);
        return connection;
    }

    @Override
    public synchronized ShellCrateDBConnManager getConnManager() {
        ShellCrateDBConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellCrateDBHelper.connConfig(this.shellConnect));
            this.connManager = manager;
        }
        return manager;
    }

    /**
     * 创建连接管理器。
     *
     * @return 连接管理器
     */
    protected ShellCrateDBConnManager createConnManager() {
        return new ShellCrateDBConnManager();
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
                throw new ShellException("CrateDB connection is invalid");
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
            JulLog.warn("CrateDB client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("CrateDB client close error", ex);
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
     * 获取连接展示名称
     *
     * @return 处理结果
     */
    public String scopeName() {
        String name = this.shellConnect.getName();
        return StringUtil.isBlank(name) ? DEFAULT_DB_NAME : name;
    }

    /**
     * 当前目录名称
     *
     * @return 处理结果
     */
    public String currentCatalog() {
        return DEFAULT_DB_NAME;
    }

    /**
     * 默认数据库名称
     *
     * @return 处理结果
     */
    public String defaultDatabaseName() {
        return this.currentCatalog();
    }

    @Override
    public String currentDatabase() {
        return DEFAULT_DB_NAME;
    }

    /**
     * 默认模式
     *
     * @param database 数据库
     * @return 处理结果
     */
    public String defaultSchema(String database) {
        return DEFAULT_SCHEMA;
    }

    /**
     * 解析模式：schema 优先，缺失时取最近使用模式，再回退默认模式 doc。
     *
     * @param dbName 库名或模式名
     * @param schema 模式
     * @return 模式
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
     * 解析模式
     *
     * @param scope 作用域
     * @return 处理结果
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

    @Override
    public String currentScope() {
        return this.schema();
    }

    @Override
    public String currentSchema() {
        return this.schema();
    }

    /**
     * 作用域对应模式
     *
     * @param param 参数
     * @return 处理结果
     */
    protected String scopeSchema(DBScope param) {
        return this.schemaName(param.getDbName(), param.getSchema());
    }

    /**
     * 限定名
     */
    protected String tableQualified(String dbName, String schema, String tableName) {
        return CrateDBDdlUtil.qualified(this.schemaName(dbName, schema), tableName);
    }

    private static String quote(String name) {
        return CrateDBDdlUtil.quote(name);
    }

    private static String qualified(String schema, String name) {
        return CrateDBDdlUtil.qualified(schema, name);
    }

    private static Integer getInt(ResultSet resultSet, String column) {
        try {
            int value = resultSet.getInt(column);
            return resultSet.wasNull() ? null : value;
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
        return new ShellException("CrateDB does not support " + operation);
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
     * 当前模式
     *
     * @return 处理结果
     */
    public String schema() {
        String schema = this.connManager == null ? null : this.connManager.recordedSchema();
        return StringUtil.isBlank(schema) ? DEFAULT_SCHEMA : schema;
    }

    /**
     * 查询模式列表
     *
     * @return 处理结果
     */
    public List<CrateDBSchema> selectSchemas() {
        List<CrateDBSchema> schemas = new ArrayList<>();
        for (DBSchema schema : this.selectSchemas(this.currentCatalog())) {
            if (schema instanceof CrateDBSchema cratedbSchema) {
                schemas.add(cratedbSchema);
            }
        }
        return schemas;
    }

    /**
     * 查找模式
     *
     * @param name 名称
     * @return 处理结果
     */
    public CrateDBSchema findSchema(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        for (CrateDBSchema schema : this.selectSchemas()) {
            if (StringUtil.equalsIgnoreCase(schema.getName(), name.trim())) {
                return schema;
            }
        }
        return null;
    }

    @Override
    public boolean existSchema(String database, String schema) {
        return this.existSchema(schema);
    }

    /**
     * 判断模式是否存在
     *
     * @param name 名称
     * @return 判断结果
     */
    public boolean existSchema(String name) {
        return this.findSchema(name) != null;
    }

    @Override
    public <T extends DBSchema> List<T> selectSchemas(String database) {
        List<T> schemas = new ArrayList<>();
        String sql = "SELECT schema_name FROM information_schema.schemata "
                + "WHERE schema_name NOT IN ('information_schema', 'pg_catalog', 'sys', 'blob') ORDER BY schema_name";
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                CrateDBSchema schema = new CrateDBSchema();
                schema.setDbName(this.currentCatalog());
                schema.setName(rs.getString("schema_name"));
                schemas.add((T) schema);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return schemas;
    }

    @Override
    public DBSchema newSchema() {
        return new CrateDBSchema();
    }

    @Override
    public boolean supportSchemaRename() {
        return false;
    }

    @Override
    public void createSchema(DBSchema schema) {
        this.checkWritable();
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            throw new IllegalArgumentException("CrateDB schema name is empty");
        }
        this.executeSqlSimple(null, DEFAULT_SCHEMA, "CREATE SCHEMA " + this.quote(schema.getName().trim()));
    }

    @Override
    public boolean dropSchema(String database, String schema) {
        this.checkWritable();
        if (StringUtil.isBlank(schema)) {
            throw new IllegalArgumentException("CrateDB schema name is empty");
        }
        this.executeSqlSimple(null, DEFAULT_SCHEMA, "DROP SCHEMA " + this.quote(schema));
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
        throw new ShellException("CrateDB does not support renaming schemas; create a new schema and migrate objects instead");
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
        StringBuilder sql = new StringBuilder("SELECT table_name FROM information_schema.tables "
                + "WHERE table_schema = ? AND table_type = 'BASE TABLE'");
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND table_name = ?");
        }
        sql.append(" ORDER BY table_name");
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, schema);
            if (StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(index, param.getTableName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("table_name");
                    CrateDBTable table = new CrateDBTable();
                    table.setDbName(dbName);
                    table.setSchema(schema);
                    table.setName(name);
                    if (param.isFull()) {
                        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(dbName, schema, name));
                        table.setColumns(new DBColumns<>((List) columns));
                        table.setDefinition(this.showCreateTable(table));
                    }
                    tables.add((T) table);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return tables;
    }

    /**
     * 查询建表语句（SHOW CREATE TABLE 返回的规范化 DDL）
     *
     * @param table 表
     * @return DDL
     */
    @Override
    public String showCreateTable(DBTable table) {
        if (table == null || StringUtil.isBlank(table.getName())) {
            return null;
        }
        String schema = this.schemaName(table.getDbName(), table.getSchema());
        String ddl = this.tryShowCreateTable(schema, table.getName());
        if (StringUtil.isBlank(ddl)) {
            return null;
        }
        return ddl;
    }

    /**
     * 执行 SHOW CREATE TABLE，失败时返回 null
     *
     * @param schema 模式
     * @param table  表
     * @return DDL
     */
    private String tryShowCreateTable(String schema, String table) {
        if (StringUtil.isBlank(schema) || StringUtil.isBlank(table)) {
            return null;
        }
        String sql = "SHOW CREATE TABLE " + CrateDBDdlUtil.qualified(schema, table);
        try {
            this.printSql(sql);
            try (Statement statement = this.connection(null, schema).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read CrateDB SHOW CREATE TABLE failed: {}", ex.getMessage());
        }
        return null;
    }

    @Override
    public String showCreateDdl(DBObjectParam param) {
        String type = param.getObjectType() == null ? "" : param.getObjectType().toUpperCase(Locale.ROOT);
        if (type.equals("TABLE")) {
            CrateDBTable table = new CrateDBTable();
            table.setDbName(param.getDbName());
            table.setSchema(param.getSchema());
            table.setName(param.getName());
            return this.showCreateTable(table);
        }
        if (type.equals("VIEW")) {
            CrateDBView view = new CrateDBView();
            view.setDbName(param.getDbName());
            view.setSchema(param.getSchema());
            view.setName(param.getName());
            return this.showCreateView(view);
        }
        return "";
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
        StringBuilder sql = new StringBuilder("SELECT table_name, view_definition FROM information_schema.views "
                + "WHERE table_schema = ?");
        if (StringUtil.isNotBlank(param.getViewName())) {
            sql.append(" AND table_name = ?");
        }
        sql.append(" ORDER BY table_name");
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = 1;
            ps.setString(index++, schema);
            if (StringUtil.isNotBlank(param.getViewName())) {
                ps.setString(index, param.getViewName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("table_name");
                    String definition = StringUtil.blankToDefault(rs.getString("view_definition"), "").trim();
                    CrateDBView view = new CrateDBView();
                    view.setDbName(dbName);
                    view.setSchema(schema);
                    view.setName(name);
                    view.setDefinition(definition);
                    view.setCreateDefinition(CrateDBViewCreateSqlGenerator.createViewPreview(schema, name, definition));
                    view.setUpdatable(false);
                    if (param.isFull()) {
                        try {
                            List<CrateDBColumn> columns = this.selectColumns(new DBColumnSelectParam(dbName, schema, name));
                            DBColumns<CrateDBColumn> columnSet = new DBColumns<>(columns);
                            this.applyViewUpdateMapping(view, definition, columnSet);
                            view.setColumns(columnSet);
                        } catch (Exception ex) {
                            JulLog.warn("Load CrateDB view columns failed: {}", ex.getMessage());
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
     * 解析简单视图到基表的更新映射。
     * <p>
     * CrateDB 视图不支持直接执行 INSERT/UPDATE/DELETE，只有单个基表纯字段投影
     * 的简单视图可以映射到基表编辑；连接、聚合、去重、子查询、计算主键或跨模式
     * 引用的视图返回 null，记录页保持只读。
     *
     * @param dbName      库名
     * @param schema      模式
     * @param viewName    视图名
     * @param viewColumns 视图字段
     * @return 更新映射；非简单可更新视图返回 null
     */
    public CrateDBViewUpdateMapping viewUpdateMapping(String dbName, String schema, String viewName, DBColumns<?> viewColumns) {
        try {
            String resolvedSchema = this.schemaName(dbName, schema);
            String definition = this.selectViewDefinition(resolvedSchema, viewName);
            return this.resolveViewUpdateMapping(resolvedSchema, definition, viewColumns);
        } catch (Exception ex) {
            JulLog.debug("Resolve CrateDB view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    private String selectViewDefinition(String schema, String viewName) throws Exception {
        String sql = "SELECT view_definition FROM information_schema.views WHERE table_schema = ? AND table_name = ?";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, viewName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? StringUtil.blankToDefault(rs.getString(1), "").trim() : null;
            }
        }
    }

    private void applyViewUpdateMapping(CrateDBView view, String definition, DBColumns<CrateDBColumn> columns) {
        try {
            CrateDBViewUpdateMapping mapping = this.resolveViewUpdateMapping(view.getSchema(), definition, columns);
            view.setUpdateMapping(mapping);
            if (mapping != null) {
                mapping.applyTo(columns);
            }
        } catch (Exception ex) {
            view.setUpdateMapping(null);
            JulLog.debug("Resolve CrateDB view update mapping failed: {}", ex.getMessage());
        }
    }

    private CrateDBViewUpdateMapping resolveViewUpdateMapping(String schema, String definition, DBColumns<?> viewColumns) {
        if (StringUtil.isBlank(schema) || StringUtil.isBlank(definition) || CollectionUtil.isEmpty(viewColumns)) {
            return null;
        }
        CrateDBSqlUtil.ViewQuery query = CrateDBSqlUtil.parseSimpleView(definition);
        if (query == null || StringUtil.isBlank(query.table())) {
            return null;
        }
        String sourceSchema = StringUtil.blankToDefault(query.schema(), schema);
        if (!StringUtil.equalsIgnoreCase(sourceSchema, schema)) {
            return null;
        }
        if (!this.isBaseTable(schema, query.table())) {
            return null;
        }
        List<CrateDBColumn> sourceColumns = this.selectColumns(new DBColumnSelectParam(null, schema, query.table()));
        if (CollectionUtil.isEmpty(sourceColumns)) {
            return null;
        }
        List<CrateDBColumn> primaryKeys = sourceColumns.stream()
                .filter(DBColumn::isPrimaryKey)
                .toList();
        // 当前记录编辑器按单主键定位，复合主键视图保持只读以避免误更新多行。
        if (primaryKeys.size() != 1 || primaryKeys.get(0).isGenerated()) {
            return null;
        }
        Map<String, String> mappings = new LinkedHashMap<>();
        Map<String, String> virtualColumns = new LinkedHashMap<>();
        List<String> expressions = query.projections();
        if (expressions.size() == 1 && CrateDBSqlUtil.isWildcardProjection(expressions.get(0))) {
            if (sourceColumns.size() != viewColumns.size()) {
                return null;
            }
            for (int i = 0; i < sourceColumns.size(); i++) {
                DBColumn viewColumn = viewColumns.get(i);
                CrateDBColumn sourceColumn = sourceColumns.get(i);
                if (!StringUtil.equalsIgnoreCase(viewColumn.getName(), sourceColumn.getName())) {
                    return null;
                }
                if (sourceColumn.isGenerated()) {
                    virtualColumns.put(viewColumn.getName(), StringUtil.blankToDefault(
                            sourceColumn.getGeneratedExpression(), sourceColumn.getName()));
                } else {
                    mappings.put(viewColumn.getName(), sourceColumn.getName());
                }
            }
        } else {
            if (expressions.size() != viewColumns.size()) {
                return null;
            }
            for (int i = 0; i < expressions.size(); i++) {
                DBColumn viewColumn = viewColumns.get(i);
                String expression = expressions.get(i).trim();
                String sourceName = CrateDBSqlUtil.projectionSourceColumn(expression);
                CrateDBColumn sourceColumn = findColumn(sourceColumns, sourceName);
                if (sourceColumn == null) {
                    if (containsKeyIgnoreCase(mappings, viewColumn.getName())
                            || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                        return null;
                    }
                    virtualColumns.put(viewColumn.getName(), expression);
                } else if (sourceColumn.isGenerated()) {
                    if (containsKeyIgnoreCase(mappings, viewColumn.getName())
                            || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                        return null;
                    }
                    virtualColumns.put(viewColumn.getName(), StringUtil.blankToDefault(
                            sourceColumn.getGeneratedExpression(), expression));
                } else if (containsKeyIgnoreCase(mappings, viewColumn.getName())
                        || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())
                        || containsValueIgnoreCase(mappings, sourceColumn.getName())) {
                    return null;
                } else {
                    mappings.put(viewColumn.getName(), sourceColumn.getName());
                }
            }
        }
        if (mappings.size() + virtualColumns.size() != viewColumns.size()) {
            return null;
        }
        if (!containsValueIgnoreCase(mappings, primaryKeys.get(0).getName())) {
            return null;
        }
        return new CrateDBViewUpdateMapping(query.table(), mappings, virtualColumns, primaryKeys.get(0).getName());
    }

    private boolean isBaseTable(String schema, String table) {
        String sql = "SELECT table_type FROM information_schema.tables WHERE table_schema = ? AND table_name = ?";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && "BASE TABLE".equalsIgnoreCase(rs.getString(1));
            }
        } catch (Exception ex) {
            return false;
        }
    }

    private static CrateDBColumn findColumn(List<CrateDBColumn> columns, String name) {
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
    public String showCreateView(DBView view) {
        if (view == null || StringUtil.isBlank(view.getName())) {
            return null;
        }
        String schema = this.schemaName(view.getDbName(), view.getSchema());
        String definition = view.getDefinition();
        if (StringUtil.isBlank(definition)) {
            DBViewSelectParam param = new DBViewSelectParam(view.getDbName(), schema, view.getName());
            param.setFull(true);
            DBView full = this.selectView(param);
            definition = full == null ? null : full.getDefinition();
        }
        if (StringUtil.isBlank(definition)) {
            return null;
        }
        return "CREATE VIEW " + CrateDBDdlUtil.qualified(schema, view.getName()) + " AS\n"
                + CrateDBDdlUtil.stripSemicolon(definition) + ";";
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        DBView view = param.getView();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String definition = view == null ? null : view.getDefinition();
        String sql = CrateDBViewCreateSqlGenerator.createView(schema, view.getName(), definition);
        this.executeSqlSimple(null, schema, sql);
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        DBView view = param.getView();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String definition = view == null ? null : view.getDefinition();
        String sql = CrateDBViewCreateSqlGenerator.createView(schema, view.getName(), definition);
        this.executeSqlSimple(null, schema, sql);
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        DBView view = new CrateDBView();
        view.setDbName(param.getDbName());
        view.setSchema(schema);
        view.setName(param.getName());
        DBViewSelectParam selectParam = new DBViewSelectParam(param.getDbName(), schema, param.getName());
        selectParam.setFull(true);
        DBView full = this.selectView(selectParam);
        if (full == null) {
            throw new ShellException("CrateDB view does not exist: " + param.getName());
        }
        // CrateDB 不支持 ALTER VIEW RENAME：先按新名称建视图，成功后再删旧视图
        String sql = CrateDBViewCreateSqlGenerator.createView(schema, param.getNewName(), full.getDefinition());
        this.executeSqlSimple(null, schema, sql);
        try {
            this.executeSqlSimple(null, schema, "DROP VIEW " + CrateDBDdlUtil.qualified(schema, param.getName()));
        } catch (Exception ex) {
            try {
                this.executeSqlSimple(null, schema, "DROP VIEW " + CrateDBDdlUtil.qualified(schema, param.getNewName()));
            } catch (Exception ignored) {
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        DBViewSelectParam selectParam = new DBViewSelectParam(param.getDbName(), schema, param.getName());
        selectParam.setFull(true);
        DBView full = this.selectView(selectParam);
        if (full == null) {
            throw new ShellException("CrateDB view does not exist: " + param.getName());
        }
        String sql = CrateDBViewCreateSqlGenerator.createView(schema, param.getNewName(), full.getDefinition());
        this.executeSqlSimple(null, schema, sql);
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        String schema = this.schemaName(view.getDbName(), view.getSchema());
        this.executeSqlSimple(null, schema, "DROP VIEW " + CrateDBDdlUtil.qualified(schema, view.getName()));
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DROP VIEW IF EXISTS " + CrateDBDdlUtil.qualified(schema, object.getName()));
    }

    // ===== 列元数据 =====

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String objectName = param.getTableName();
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        Set<String> primaryKeys = new HashSet<>();
        try {
            CrateDBTable pkTable = new CrateDBTable();
            pkTable.setName(objectName);
            pkTable.setDbName(dbName);
            pkTable.setSchema(schema);
            for (String pk : this.selectPrimaryKeys(pkTable)) {
                primaryKeys.add(pk.toLowerCase(Locale.ROOT));
            }
        } catch (Exception ignored) {
        }
        // SHOW CREATE TABLE 能提供原始类型文本（VARCHAR(n)/OBJECT(STRICT)/ARRAY(T) 等），信息模式仅作兜底
        String rawDdl = this.tryShowCreateTable(schema, objectName);
        Map<String, CrateDBDdlUtil.ParsedColumn> parsedColumns = CrateDBDdlUtil.parseColumns(rawDdl);
        String sql = "SELECT column_name, data_type, is_nullable, column_default, character_maximum_length, "
                + "numeric_precision, numeric_scale, is_generated, generation_expression, ordinal_position "
                + "FROM information_schema.columns WHERE table_schema = ? AND table_name = ? "
                + "AND column_name = column_details['name'] ORDER BY ordinal_position";
        List<T> columns = new ArrayList<>();
        try (PreparedStatement ps = this.connection(null, schema).prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, objectName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CrateDBColumn column = new CrateDBColumn();
                    String name = rs.getString("column_name");
                    String dataType = rs.getString("data_type");
                    column.setDbName(dbName);
                    column.setSchema(schema);
                    column.setTableName(objectName);
                    column.setName(name);
                    column.setPosition(getInt(rs, "ordinal_position"));
                    CrateDBDdlUtil.ParsedColumn parsed = parsedColumns.get(name);
                    if (parsed != null && StringUtil.isNotBlank(parsed.type())) {
                        column.setType(parsed.type());
                    } else {
                        column.setType(CrateDBDdlUtil.displayType(dataType, getInt(rs, "character_maximum_length"),
                                getInt(rs, "numeric_precision"), getInt(rs, "numeric_scale")));
                    }
                    String nullable = rs.getString("is_nullable");
                    column.setNullable(nullable == null || nullable.equalsIgnoreCase("YES"));
                    String defaultValue = rs.getString("column_default");
                    column.setDefaultValue(defaultValue);
                    Integer size = getInt(rs, "character_maximum_length");
                    if (size != null) {
                        column.setSize(size);
                    } else {
                        Integer precision = getInt(rs, "numeric_precision");
                        if (precision != null && dataType != null && dataType.toLowerCase(Locale.ROOT).startsWith("numeric")) {
                            column.setSize(precision);
                        }
                    }
                    Integer digits = getInt(rs, "numeric_scale");
                    if (digits != null && dataType != null && dataType.toLowerCase(Locale.ROOT).startsWith("numeric")) {
                        column.setDigits(digits);
                    }
                    boolean generated = CrateDBDdlUtil.isGenerated(rs.getString("is_generated"));
                    column.setGenerated(generated);
                    if (generated) {
                        column.setGeneratedExpression(stripOuterParentheses(rs.getString("generation_expression")));
                    }
                    column.setAutoIncrement(false);
                    column.setPrimaryKey(primaryKeys.contains(name.toLowerCase(Locale.ROOT)));
                    columns.add((T) column);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        if (columns.isEmpty()) {
            return (List<T>) this.selectColumnsByQuery(schema, objectName, dbName);
        }
        // CrateDB 的 information_schema.columns 对视图会把对象子列也按顶层列返回
        // （column_name 与 column_details['name'] 都是 "obj['sub']"，path 为空），
        // 数量多于 SELECT * 的实际结果列，需按真实结果集去掉嵌套子列；
        // 表的对象子列 column_details['name'] 是父列名，已被 SQL 相等条件过滤。
        if (columns.stream().anyMatch(column -> isNestedPathColumn(column.getName()))) {
            Set<String> labels = this.selectColumnLabels(schema, objectName);
            if (labels != null) {
                columns.removeIf(column -> !labels.contains(column.getName()));
            }
        }
        return columns;
    }

    private static boolean isNestedPathColumn(String name) {
        return name != null && name.contains("['") && name.endsWith("]");
    }

    private Set<String> selectColumnLabels(String schema, String objectName) {
        Set<String> labels = new LinkedHashSet<>();
        String sql = "SELECT * FROM " + CrateDBDdlUtil.qualified(schema, objectName) + " LIMIT 0";
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            ResultSetMetaData metaData = rs.getMetaData();
            for (int i = 1; i <= metaData.getColumnCount(); i++) {
                labels.add(metaData.getColumnLabel(i));
            }
            return labels;
        } catch (Exception ex) {
            JulLog.debug("Read CrateDB result labels failed: {}", ex.getMessage());
            return null;
        }
    }

    private static String stripOuterParentheses(String expression) {
        if (expression == null) {
            return null;
        }
        String value = expression.trim();
        while (value.startsWith("(") && value.endsWith(")") && balanced(value.substring(1, value.length() - 1))) {
            value = value.substring(1, value.length() - 1).trim();
        }
        return value;
    }

    private static boolean balanced(String text) {
        int depth = 0;
        boolean single = false;
        boolean quote = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (single) {
                if (c == '\'') {
                    single = false;
                }
                continue;
            }
            if (quote) {
                if (c == '"') {
                    quote = false;
                }
                continue;
            }
            if (c == '\'') {
                single = true;
            } else if (c == '"') {
                quote = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth < 0) {
                    return false;
                }
            }
        }
        return depth == 0;
    }

    private List<DBColumn> selectColumnsByQuery(String schema, String objectName, String dbName) {
        List<DBColumn> columns = new ArrayList<>();
        String sql = "SELECT * FROM " + CrateDBDdlUtil.qualified(schema, objectName) + " LIMIT 0";
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            ResultSetMetaData metaData = rs.getMetaData();
            for (int i = 1; i <= metaData.getColumnCount(); i++) {
                CrateDBColumn column = new CrateDBColumn();
                column.setDbName(dbName);
                column.setSchema(schema);
                column.setTableName(objectName);
                column.setName(metaData.getColumnLabel(i));
                column.setPosition(i);
                column.setType(ShellCrateDBColumnUtil.normalizeDriverType(metaData.getColumnTypeName(i)));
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
        String sql = "SELECT kcu.column_name FROM information_schema.table_constraints tc "
                + "JOIN information_schema.key_column_usage kcu "
                + "ON tc.constraint_name = kcu.constraint_name AND tc.table_schema = kcu.table_schema "
                + "AND tc.table_name = kcu.table_name "
                + "WHERE tc.constraint_type = 'PRIMARY KEY' AND tc.table_schema = ? AND tc.table_name = ? "
                + "ORDER BY kcu.ordinal_position";
        List<String> keys = new ArrayList<>();
        try (PreparedStatement ps = this.connection(null, schema).prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, object.getName());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    keys.add(rs.getString(1));
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read CrateDB primary keys failed: {}", ex.getMessage());
        }
        if (keys.isEmpty()) {
            String ddl = this.tryShowCreateTable(schema, object.getName());
            if (StringUtil.isNotBlank(ddl)) {
                for (String item : CrateDBDdlUtil.tableBodyItems(ddl)) {
                    if (item.trim().toUpperCase(Locale.ROOT).startsWith("PRIMARY KEY")) {
                        int open = item.indexOf('(');
                        int close = item.lastIndexOf(')');
                        if (open >= 0 && close > open) {
                            keys.addAll(CrateDBDdlUtil.parseIdentifierList(item.substring(open + 1, close)));
                        }
                    }
                }
            }
        }
        return keys;
    }

    @Override
    public <T extends DBIndex> List<T> selectIndexes(DBIndexSelectParam param) {
        String schema = this.scopeSchema(param);
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        List<String> tables = new ArrayList<>();
        if (StringUtil.isNotBlank(param.getTableName())) {
            tables.add(param.getTableName());
        } else {
            for (DBTable table : this.<DBTable>selectTablesSimple(dbName, schema)) {
                tables.add(table.getName());
            }
        }
        List<T> indexes = new ArrayList<>();
        for (String tableName : tables) {
            String ddl = this.tryShowCreateTable(schema, tableName);
            if (StringUtil.isBlank(ddl)) {
                continue;
            }
            for (CrateDBDdlUtil.ParsedIndex parsed : CrateDBDdlUtil.parseIndexes(ddl)) {
                if (StringUtil.isNotBlank(param.getIndexName())
                        && !StringUtil.equalsIgnoreCase(param.getIndexName(), parsed.name())) {
                    continue;
                }
                CrateDBIndex index = new CrateDBIndex(parsed.name());
                index.setDbName(dbName);
                index.setSchema(schema);
                index.setTableName(tableName);
                index.setMethod(parsed.method());
                index.setType(DBIndex.TYPE_NORMAL);
                index.setUnique(false);
                index.setWithClause(parsed.withClause());
                index.setDefinition(parsed.clause());
                List<DBIndexColumn> columns = new ArrayList<>();
                for (String column : parsed.columns()) {
                    columns.add(new DBIndexColumn(column));
                }
                index.setColumns(columns);
                indexes.add((T) index);
            }
        }
        indexes.sort((a, b) -> {
            int result = compareName(a.getTableName(), b.getTableName());
            return result != 0 ? result : compareName(a.getName(), b.getName());
        });
        return indexes;
    }

    private static int compareName(String left, String right) {
        return String.CASE_INSENSITIVE_ORDER.compare(StringUtil.blankToDefault(left, ""),
                StringUtil.blankToDefault(right, ""));
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return null;
        }
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        CrateDBIndex index = new CrateDBIndex(object.getName());
        index.setDbName(object.getDbName());
        index.setSchema(schema);
        index.setTableName(object.getTableName());
        index.setMethod(object.getMethod());
        index.setColumns(object.getColumns());
        if (object instanceof CrateDBIndex cratedbIndex) {
            index.setWithClause(cratedbIndex.getWithClause());
        }
        String table = object.getTableName();
        if (StringUtil.isBlank(table)) {
            // 按索引名反查所属表
            for (DBIndex found : this.<DBIndex>selectIndexes(new DBIndexSelectParam(object.getDbName(), schema, object.getName()))) {
                if (StringUtil.equalsIgnoreCase(found.getName(), object.getName())) {
                    table = found.getTableName();
                    index.setTableName(table);
                    index.setMethod(found.getMethod());
                    index.setColumns(found.getColumns());
                    if (found instanceof CrateDBIndex cratedbIndex) {
                        index.setWithClause(cratedbIndex.getWithClause());
                    }
                    break;
                }
            }
        }
        if (StringUtil.isBlank(table)) {
            return null;
        }
        String statement = CrateDBDdlUtil.indexStatement(index, schema, table);
        return StringUtil.isBlank(statement) ? null : statement;
    }

    @Override
    public String showCreateIndex(DBIndex index) {
        return this.selectIndexDefinition(index);
    }

    @Override
    public boolean existIndex(DBIndex index) {
        if (index == null || StringUtil.isBlank(index.getName())) {
            return false;
        }
        String schema = this.schemaName(index.getDbName(), index.getSchema());
        DBIndexSelectParam param = new DBIndexSelectParam(index.getDbName(), schema, index.getName());
        return !this.<DBIndex>selectIndexes(param).isEmpty();
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        this.checkWritable();
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        String defaultSchema = this.schemaName(database, schema);
        for (String sql : sqlList) {
            if (StringUtil.isBlank(sql)) {
                continue;
            }
            CrateDBDdlUtil.IndexStatement statement = CrateDBDdlUtil.parseIndexStatement(sql);
            if (statement == null) {
                throw new ShellException("Invalid CrateDB index definition, expected: CREATE INDEX \"name\" ON \"schema\".\"table\" USING FULLTEXT|PLAIN (\"column\"): " + sql.trim());
            }
            String targetSchema = StringUtil.blankToDefault(statement.schema(), defaultSchema);
            this.addOrReplaceIndex(targetSchema, statement.table(), statement);
        }
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.checkWritable();
        if (index == null || StringUtil.isBlank(index.getName())) {
            return;
        }
        String schema = this.schemaName(index.getDbName(), index.getSchema());
        String table = index.getTableName();
        if (StringUtil.isBlank(table)) {
            for (DBIndex found : this.<DBIndex>selectIndexes(new DBIndexSelectParam(index.getDbName(), schema, index.getName()))) {
                if (StringUtil.equalsIgnoreCase(found.getName(), index.getName())) {
                    table = found.getTableName();
                    break;
                }
            }
        }
        if (StringUtil.isBlank(table)) {
            return;
        }
        String ddl = this.tryShowCreateTable(schema, table);
        if (StringUtil.isBlank(ddl)) {
            return;
        }
        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(index.getDbName(), schema, table));
        List<DBCheck> checks = this.parseChecks(ddl, schema, table);
        List<DBIndex> indexes = new ArrayList<>();
        for (CrateDBDdlUtil.ParsedIndex parsed : CrateDBDdlUtil.parseIndexes(ddl)) {
            if (StringUtil.equalsIgnoreCase(parsed.name(), index.getName())) {
                continue;
            }
            indexes.add(this.toIndex(parsed, schema, table));
        }
        this.rebuildTable(schema, table, table, columns, checks, indexes, CrateDBDdlUtil.tableTail(ddl), Map.of(), Set.of());
    }

    @Override
    public void rebuildIndex(DBIndex index, String newName, String definition) {
        this.checkWritable();
        CrateDBDdlUtil.IndexStatement statement = CrateDBDdlUtil.parseIndexStatement(definition);
        String schema = this.schemaName(index.getDbName(), index.getSchema());
        String table = index.getTableName();
        String targetName = StringUtil.isNotBlank(newName) ? newName : (statement != null ? statement.name() : index.getName());
        if (statement != null) {
            schema = StringUtil.blankToDefault(statement.schema(), schema);
            table = StringUtil.blankToDefault(statement.table(), table);
        } else {
            // 定义不是完整设计语句时按对象属性重建
            CrateDBIndex updated = new CrateDBIndex();
            updated.setName(StringUtil.isNotBlank(newName) ? newName : index.getName());
            updated.setMethod(index.getMethod());
            updated.setColumns(index.getColumns());
            if (index instanceof CrateDBIndex cratedbIndex) {
                updated.setWithClause(cratedbIndex.getWithClause());
            }
            CrateDBDdlUtil.IndexStatement generated = new CrateDBDdlUtil.IndexStatement(updated.getName(), schema, table,
                    updated.getMethod(), updated.getColumns() == null ? List.of()
                    : updated.getColumns().stream().map(DBIndexColumn::getColumnName).toList(),
                    updated.getWithClause());
            statement = generated;
        }
        if (StringUtil.isBlank(table)) {
            for (DBIndex found : this.<DBIndex>selectIndexes(new DBIndexSelectParam(index.getDbName(), schema, index.getName()))) {
                if (StringUtil.equalsIgnoreCase(found.getName(), index.getName())) {
                    table = found.getTableName();
                    break;
                }
            }
        }
        if (StringUtil.isBlank(table)) {
            throw new ShellException("CrateDB index table is unknown: " + index.getName());
        }
        String ddl = this.tryShowCreateTable(schema, table);
        if (StringUtil.isBlank(ddl)) {
            throw new ShellException("CrateDB table does not exist: " + table);
        }
        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(index.getDbName(), schema, table));
        List<DBCheck> checks = this.parseChecks(ddl, schema, table);
        List<DBIndex> indexes = new ArrayList<>();
        boolean replaced = false;
        CrateDBIndex newIndex = this.toIndex(new CrateDBDdlUtil.ParsedIndex(statement.name(), statement.method(),
                statement.columns(), statement.withClause(), null), schema, table);
        newIndex.setName(targetName);
        for (CrateDBDdlUtil.ParsedIndex parsed : CrateDBDdlUtil.parseIndexes(ddl)) {
            if (StringUtil.equalsIgnoreCase(parsed.name(), index.getName())) {
                indexes.add(newIndex);
                replaced = true;
            } else {
                indexes.add(this.toIndex(parsed, schema, table));
            }
        }
        if (!replaced) {
            indexes.add(newIndex);
        }
        this.rebuildTable(schema, table, table, columns, checks, indexes, CrateDBDdlUtil.tableTail(ddl), Map.of(), Set.of());
    }

    private void addOrReplaceIndex(String schema, String table, CrateDBDdlUtil.IndexStatement statement) {
        String ddl = this.tryShowCreateTable(schema, table);
        if (StringUtil.isBlank(ddl)) {
            throw new ShellException("CrateDB table does not exist: " + table);
        }
        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(null, schema, table));
        List<DBCheck> checks = this.parseChecks(ddl, schema, table);
        List<DBIndex> indexes = new ArrayList<>();
        boolean replaced = false;
        CrateDBIndex newIndex = this.toIndex(new CrateDBDdlUtil.ParsedIndex(statement.name(), statement.method(),
                statement.columns(), statement.withClause(), null), schema, table);
        for (CrateDBDdlUtil.ParsedIndex parsed : CrateDBDdlUtil.parseIndexes(ddl)) {
            if (StringUtil.equalsIgnoreCase(parsed.name(), statement.name())) {
                indexes.add(newIndex);
                replaced = true;
            } else {
                indexes.add(this.toIndex(parsed, schema, table));
            }
        }
        if (!replaced) {
            indexes.add(newIndex);
        }
        this.rebuildTable(schema, table, table, columns, checks, indexes, CrateDBDdlUtil.tableTail(ddl), Map.of(), Set.of());
    }

    private CrateDBIndex toIndex(CrateDBDdlUtil.ParsedIndex parsed, String schema, String table) {
        CrateDBIndex index = new CrateDBIndex(parsed.name());
        index.setSchema(schema);
        index.setTableName(table);
        index.setMethod(parsed.method());
        index.setType(DBIndex.TYPE_NORMAL);
        index.setUnique(false);
        index.setWithClause(parsed.withClause());
        List<DBIndexColumn> columns = new ArrayList<>();
        for (String column : parsed.columns()) {
            columns.add(new DBIndexColumn(column));
        }
        index.setColumns(columns);
        if (StringUtil.isNotBlank(parsed.clause())) {
            index.setDefinition(parsed.clause());
        }
        return index;
    }

    private List<DBCheck> parseChecks(String ddl, String schema, String table) {
        List<DBCheck> checks = new ArrayList<>();
        for (CrateDBDdlUtil.ParsedCheck parsed : CrateDBDdlUtil.parseChecks(ddl)) {
            CrateDBCheck check = new CrateDBCheck(parsed.name());
            check.setSchema(schema);
            check.setTableName(table);
            check.setClause(parsed.clause());
            checks.add(check);
        }
        return checks;
    }

    @Override
    public <T extends DBCheck> List<T> selectChecks(DBCheckSelectParam param) {
        String schema = this.scopeSchema(param);
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        List<String> tables = new ArrayList<>();
        if (StringUtil.isNotBlank(param.getTableName())) {
            tables.add(param.getTableName());
        } else {
            for (DBTable table : this.<DBTable>selectTablesSimple(dbName, schema)) {
                tables.add(table.getName());
            }
        }
        List<T> checks = new ArrayList<>();
        for (String tableName : tables) {
            String ddl = this.tryShowCreateTable(schema, tableName);
            if (StringUtil.isBlank(ddl)) {
                continue;
            }
            for (CrateDBDdlUtil.ParsedCheck parsed : CrateDBDdlUtil.parseChecks(ddl)) {
                CrateDBCheck check = new CrateDBCheck(parsed.name());
                check.setDbName(dbName);
                check.setSchema(schema);
                check.setTableName(tableName);
                check.setClause(parsed.clause());
                checks.add((T) check);
            }
        }
        return checks;
    }

    @Override
    public <T extends DBForeignKey> List<T> selectForeignKeys(DBForeignKeySelectParam param) {
        return List.of();
    }

    // ===== 表结构变更 =====

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<? extends DBCheck> checks = param.hasCheck() ? param.getChecks() : null;
        List<DBIndex> indexes = new ArrayList<>();
        if (param.hasIndex() && param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && !index.isDeleted()) {
                    indexes.add(index);
                }
            }
        }
        String tail = param.getTable() instanceof CrateDBTable table ? table.tableOptionsTail() : null;
        String sql = CrateDBTableCreateSqlGenerator.createTable(schema, param.tableName(), param.getColumns(), checks, indexes, tail);
        this.executeSqlSimple(null, schema, sql);
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        DBTable table = param.getTable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String originalName = StringUtil.blankToDefault(table.originalName(), param.tableName());
        String tableName = StringUtil.blankToDefault(param.tableName(), table.getName());
        List<DBColumn> columns = CrateDBDdlUtil.effectiveColumns(param.getColumns());
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("CrateDB table requires at least one column");
        }
        boolean optionsChanged = table instanceof CrateDBTable crateTable && crateTable.isTableOptionsChanged();
        if (this.isAddOnly(param, originalName, tableName) && !optionsChanged) {
            List<String> statements = new ArrayList<>();
            for (DBColumn column : columns) {
                if (column.isCreated()) {
                    statements.add("ALTER TABLE " + CrateDBDdlUtil.qualified(schema, originalName)
                            + " ADD COLUMN " + CrateDBDdlUtil.columnDefinition(column));
                }
            }
            if (!statements.isEmpty()) {
                this.executeSqlSimple(null, schema, String.join(";\n", statements));
            }
            return;
        }
        String ddl = this.tryShowCreateTable(schema, originalName);
        List<DBCheck> checks = new ArrayList<>();
        if (param.hasCheck() && param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && !check.isDeleted()) {
                    checks.add(check);
                }
            }
        }
        List<DBIndex> indexes = new ArrayList<>();
        if (param.hasIndex() && param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && !index.isDeleted()) {
                    indexes.add(index);
                }
            }
        }
        Map<String, String> renameMap = new HashMap<>();
        Set<String> removed = new HashSet<>();
        for (DBColumn column : columns) {
            String oldName = StringUtil.blankToDefault(column.originalName(), column.getName());
            if (column.isNameChanged() && !StringUtil.equals(oldName, column.getName())) {
                renameMap.put(oldName, column.getName());
            }
        }
        if (param.hasColumns() && param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column != null && column.isDeleted()) {
                    removed.add(column.getName());
                }
            }
        }
        String tail;
        if (optionsChanged) {
            tail = ((CrateDBTable) table).tableOptionsTail();
        } else {
            tail = StringUtil.isBlank(ddl) ? "" : this.rewriteTail(CrateDBDdlUtil.tableTail(ddl), renameMap, removed);
        }
        this.rebuildTable(schema, originalName, tableName, columns, checks, indexes, tail, renameMap, removed);
    }

    private boolean isAddOnly(DBTableAlertParam<?> param, String originalName, String tableName) {
        if (param.getTable() instanceof CrateDBTable table && table.isTableOptionsChanged()) {
            return false;
        }
        if (!StringUtil.equals(originalName, tableName) || param.primaryKeyChanged()) {
            return false;
        }
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column == null) {
                    continue;
                }
                if (column.isDeleted()) {
                    return false;
                }
                if (column.isCreated()) {
                    if (column.isPrimaryKey()) {
                        return false;
                    }
                    continue;
                }
                if (column.isColumnChanged() || column.isNameChanged() || column.isPrimaryKeyChanged()) {
                    return false;
                }
            }
        }
        if (param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && (index.isDeleted() || index.isCreated() || index.isColumnsChanged()
                        || index.isNameChanged() || index.isMethodChanged())) {
                    return false;
                }
            }
        }
        if (param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && (check.isDeleted() || check.isCreated() || check.isClauseChanged() || check.isNameChanged())) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * 改写表尾：重命名/删除列时同步处理 CLUSTERED BY / PARTITIONED BY 中的列引用
     */
    private String rewriteTail(String tail, Map<String, String> renameMap, Set<String> removed) {
        if (StringUtil.isBlank(tail)) {
            return tail;
        }
        if (renameMap.isEmpty() && removed.isEmpty()) {
            return tail;
        }
        String result = tail;
        for (String keyword : List.of("CLUSTERED BY", "PARTITIONED BY")) {
            Matcher matcher = Pattern.compile("(?is)" + keyword + "\\s*\\(([^)]*)\\)").matcher(result);
            if (!matcher.find()) {
                continue;
            }
            List<String> columns = CrateDBDdlUtil.parseIdentifierList(matcher.group(1));
            List<String> mapped = new ArrayList<>();
            boolean anyRemoved = false;
            for (String column : columns) {
                if (removed.stream().anyMatch(item -> item.equalsIgnoreCase(column))) {
                    anyRemoved = true;
                    continue;
                }
                String renamed = null;
                for (Map.Entry<String, String> entry : renameMap.entrySet()) {
                    if (entry.getKey().equalsIgnoreCase(column)) {
                        renamed = entry.getValue();
                        break;
                    }
                }
                mapped.add(CrateDBDdlUtil.quote(renamed == null ? column : renamed));
            }
            String replacement;
            if (mapped.isEmpty() || (keyword.startsWith("CLUSTERED") && anyRemoved)) {
                replacement = "";
            } else {
                replacement = keyword + " (" + String.join(", ", mapped) + ")";
            }
            result = result.substring(0, matcher.start()) + replacement + result.substring(matcher.end());
        }
        return result.trim();
    }

    /**
     * 重建表：建临时表 -> 复制数据 -> 删除旧表 -> 临时表改名
     */
    private void rebuildTable(String schema, String originalName, String newName, List<DBColumn> columns,
                              List<? extends DBCheck> checks, List<? extends DBIndex> indexes, String tail,
                              Map<String, String> renameMap, Set<String> removed) {
        String staging = originalName + CrateDBTableAlertSqlGenerator.STAGING_SUFFIX;
        String stagingQualified = CrateDBDdlUtil.qualified(schema, staging);
        List<String> statements = new ArrayList<>();
        statements.add(CrateDBTableCreateSqlGenerator.createTable(schema, staging, columns, checks, indexes, tail));
        List<String> targetColumns = new ArrayList<>();
        List<String> sourceColumns = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column == null || column.isCreated() || column.isGenerated()) {
                continue;
            }
            String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
            if (sourceName.equalsIgnoreCase(column.getName()) && !column.isNameChanged()) {
                sourceName = column.getName();
            }
            // 原始类型发生变化的列按文本强转可能失败，这里保持原值直接复制
            targetColumns.add(CrateDBDdlUtil.quote(column.getName()));
            sourceColumns.add(CrateDBDdlUtil.quote(sourceName));
        }
        if (!targetColumns.isEmpty()) {
            statements.add("INSERT INTO " + stagingQualified + " (" + String.join(", ", targetColumns)
                    + ") SELECT " + String.join(", ", sourceColumns) + " FROM "
                    + CrateDBDdlUtil.qualified(schema, originalName));
        }
        statements.add("DROP TABLE " + CrateDBDdlUtil.qualified(schema, originalName));
        statements.add("ALTER TABLE " + stagingQualified + " RENAME TO " + CrateDBDdlUtil.quote(newName));
        boolean created = false;
        try {
            // 清理上次异常残留的临时表
            this.executeDdlQuietly(schema, "DROP TABLE IF EXISTS " + stagingQualified);
            this.executeDdl(schema, statements.getFirst());
            created = true;
            for (int i = 1; i < statements.size(); i++) {
                this.executeDdl(schema, statements.get(i));
            }
            if (!targetColumns.isEmpty()) {
                this.executeDdlQuietly(schema, "REFRESH TABLE " + CrateDBDdlUtil.qualified(schema, newName));
            }
        } catch (Exception ex) {
            if (created) {
                this.executeDdlQuietly(schema, "DROP TABLE IF EXISTS " + stagingQualified);
            }
            if (ex instanceof ShellException shellException) {
                throw shellException;
            }
            throw new ShellException(ex);
        }
    }

    /**
     * 查询依赖指定表的视图名称（按视图定义文本匹配表引用）
     *
     * @param schema    模式
     * @param tableName 表名称
     * @return 视图名称列表
     */
    public List<String> dependentViewNames(String schema, String tableName) {
        List<String> names = new ArrayList<>();
        if (StringUtil.isBlank(schema) || StringUtil.isBlank(tableName)) {
            return names;
        }
        for (DBView view : this.<DBView>selectViews(null, this.schemaName(schema))) {
            String definition = view.getDefinition();
            if (definition == null) {
                continue;
            }
            String lower = definition.toLowerCase(Locale.ROOT);
            String tableLower = tableName.toLowerCase(Locale.ROOT);
            boolean matched = definition.contains("\"" + tableName + "\"")
                    || definition.contains("." + "\"" + tableName + "\"")
                    || lower.matches("(?s).*\\b" + Pattern.quote(tableLower) + "\\b.*");
            if (matched) {
                names.add(view.getName());
            }
        }
        return names;
    }

    private void executeDdl(String schema, String sql) {
        this.printSql(sql);
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(null, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    private void executeDdlQuietly(String schema, String sql) {
        try {
            this.executeDdl(schema, sql);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        this.executeSqlSimple(null, schema, "ALTER TABLE " + CrateDBDdlUtil.qualified(schema, param.getName())
                + " RENAME TO " + CrateDBDdlUtil.quote(param.getNewName()));
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String ddl = this.tryShowCreateTable(schema, param.getName());
        if (StringUtil.isBlank(ddl)) {
            throw new ShellException("CrateDB table does not exist: " + param.getName());
        }
        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getName()));
        List<DBCheck> checks = this.parseChecks(ddl, schema, param.getNewName());
        List<DBIndex> indexes = new ArrayList<>();
        for (CrateDBDdlUtil.ParsedIndex parsed : CrateDBDdlUtil.parseIndexes(ddl)) {
            CrateDBIndex index = this.toIndex(parsed, schema, param.getNewName());
            index.setDbName(param.getDbName());
            indexes.add(index);
        }
        String createSql = CrateDBTableCreateSqlGenerator.createTable(schema, param.getNewName(), columns, checks, indexes,
                CrateDBDdlUtil.tableTail(ddl));
        this.executeSqlSimple(null, schema, createSql);
        if (param.isIncludeRecord()) {
            List<String> names = new ArrayList<>();
            for (DBColumn column : columns) {
                if (!column.isGenerated()) {
                    names.add(CrateDBDdlUtil.quote(column.getName()));
                }
            }
            if (!names.isEmpty()) {
                String list = String.join(", ", names);
                this.executeSqlSimple(null, schema, "INSERT INTO " + CrateDBDdlUtil.qualified(schema, param.getNewName())
                        + " (" + list + ") SELECT " + list + " FROM " + CrateDBDdlUtil.qualified(schema, param.getName()));
                this.executeSqlSimple(null, schema, "REFRESH TABLE " + CrateDBDdlUtil.qualified(schema, param.getNewName()));
            }
        }
        return param.getNewName();
    }

    @Override
    public void clearTable(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DELETE FROM " + CrateDBDdlUtil.qualified(schema, object.getName()));
        this.executeSqlSimple(null, schema, "REFRESH TABLE " + CrateDBDdlUtil.qualified(schema, object.getName()));
    }

    @Override
    public void truncateTable(DBTable object) {
        // CrateDB 不支持 TRUNCATE TABLE，使用 DELETE FROM 清空数据
        this.clearTable(object);
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DROP TABLE " + CrateDBDdlUtil.qualified(schema, object.getName()));
    }

    @Override
    public void dropTableIfExists(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DROP TABLE IF EXISTS " + CrateDBDdlUtil.qualified(schema, object.getName()));
    }

    // ===== 记录 CRUD =====

    private String tableOf(DBRecordSelectParam<?, ?> param) {
        return this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
    }

    @Override
    public List<CrateDBRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName())));
            param.columns(columns);
        }
        List<CrateDBRecord> records = new ArrayList<>();
        StringBuilder builder = new StringBuilder("SELECT * FROM ").append(this.tableOf(param));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            boolean paged = param.hasPageControl() && param.getLimit() != null && param.getLimit() >= 0;
            long start = param.hasPageControl() && param.getStart() != null ? Math.max(0L, param.getStart()) : 0L;
            long limit = paged ? param.getLimit() : -1L;
            if (paged) {
                builder.append(" LIMIT ").append(limit).append(" OFFSET ").append(start);
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = this.connection(null, schema).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                Map<String, Integer> indexes = resultColumnIndexes(rs);
                while (rs.next()) {
                    CrateDBRecord record = new CrateDBRecord(new DBColumns<>(columns), param.isReadonly());
                    for (DBColumn column : columns) {
                        Object value = this.resultValue(rs, indexes, column);
                        record.putValue(column, ShellCrateDBDataUtil.valueStandardization(value));
                    }
                    records.add(record);
                }
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public CrateDBRecord selectRecord(DBRecordSelectParam<?, ?> param) {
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
            try (PreparedStatement statement = this.connection(null, schema).prepareStatement(sql)) {
                if (useKey && keyValue != null) {
                    statement.setObject(1, keyValue);
                }
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    Map<String, Integer> indexes = resultColumnIndexes(rs);
                    CrateDBRecord record = new CrateDBRecord(new DBColumns<>(columns), param.isReadonly());
                    for (DBColumn column : columns) {
                        Object value = this.resultValue(rs, indexes, column);
                        record.putValue(column, ShellCrateDBDataUtil.valueStandardization(value));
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
            String schema = this.schemaName(param.getDbName(), param.getSchema());
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = this.connection(null, schema).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 按结果集真实列标签收集列索引。
     * <p>
     * 元数据中的 ordinal_position 不保证与 SELECT * 结果列序号一致
     * （对象子列、删除后新增的列都可能造成空洞或偏移），因此只能按实际结果列定位。
     *
     * @param rs 结果集
     * @return 列标签到列索引的映射
     */
    private static Map<String, Integer> resultColumnIndexes(ResultSet rs) throws Exception {
        Map<String, Integer> indexes = new HashMap<>();
        ResultSetMetaData metaData = rs.getMetaData();
        for (int i = 1; i <= metaData.getColumnCount(); i++) {
            String label = metaData.getColumnLabel(i);
            if (StringUtil.isBlank(label)) {
                label = metaData.getColumnName(i);
            }
            if (StringUtil.isBlank(label)) {
                continue;
            }
            indexes.put(label, i);
            indexes.putIfAbsent(label.toLowerCase(Locale.ROOT), i);
        }
        return indexes;
    }

    /**
     * 读取结果集中与字段对应的值。
     *
     * @param rs      结果集
     * @param indexes 列标签到列索引的映射
     * @param column  字段
     * @return 字段值，结果集不包含该字段时返回 null
     */
    private Object resultValue(ResultSet rs, Map<String, Integer> indexes, DBColumn column) throws Exception {
        String name = column.getName();
        if (name == null) {
            return null;
        }
        Integer index = indexes.get(name);
        if (index == null) {
            index = indexes.get(name.toLowerCase(Locale.ROOT));
        }
        return index == null ? null : rs.getObject(index);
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

    private record CrateDBColumnValue(String column, Object value, String type) {

        private CrateDBColumnValue(String column, Object value) {
            this(column, value, null);
        }
    }

    private List<CrateDBColumnValue> recordValues(DBRecordData recordData) {
        List<CrateDBColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                values.add(new CrateDBColumnValue(entry.getKey().getName(),
                        ShellCrateDBDataUtil.valueStandardization(entry.getValue()), entry.getKey().getType()));
            }
        }
        return values;
    }

    /**
     * 组装新增记录写入的字段值。
     * <p>
     * 生成列由数据库计算，不参与写入；CrateDB 主键列不允许为 NULL，
     * 未填写主键值时不能写入显式 NULL（会覆盖列默认值并触发主键非空错误），
     * 直接省略该列，由数据库使用默认值或在缺少默认值时提示字段必填。
     *
     * @param recordData 记录数据
     * @return 写入字段值
     */
    private List<CrateDBColumnValue> insertValues(DBRecordData recordData) {
        List<CrateDBColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                DBColumn column = entry.getKey();
                if (column == null || column.isGenerated()) {
                    continue;
                }
                Object value = ShellCrateDBDataUtil.valueStandardization(entry.getValue());
                if (value == null && column.isPrimaryKey()) {
                    continue;
                }
                values.add(new CrateDBColumnValue(column.getName(), value, column.getType()));
            }
        }
        return values;
    }

    /**
     * 提取驱动异常的首行信息，去掉服务端附带的调用栈。
     *
     * @param ex 异常
     * @return 精简后的错误信息
     */
    private static String cleanErrorMessage(Exception ex) {
        String message = ex.getMessage();
        if (StringUtil.isBlank(message)) {
            return ex.getClass().getSimpleName();
        }
        String normalized = message.replace("\r\n", "\n");
        int index = normalized.indexOf('\n');
        if (index > 0) {
            normalized = normalized.substring(0, index);
        }
        if (normalized.startsWith("ERROR: ")) {
            normalized = normalized.substring("ERROR: ".length());
        }
        return normalized.trim();
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        try {
            List<CrateDBColumnValue> values = this.insertValues(param.getRecord());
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
            try (PreparedStatement statement = this.connection(param.getDbName(), param.getSchema())
                    .prepareStatement(sql.toString())) {
                int index = 1;
                for (CrateDBColumnValue value : values) {
                    this.bindValue(statement, index++, value.value(), value.type());
                }
                if (returnKey) {
                    try (ResultSet rs = statement.executeQuery()) {
                        Object key = rs.next() ? rs.getObject(1) : null;
                        param.getPrimaryKey().setReturnData(key instanceof Number number ? number.longValue() : key);
                    }
                    this.refreshTable(param.getDbName(), param.getSchema(), param.getTableName());
                    return 1;
                }
                long count = statement.executeUpdate();
                if (count > 0) {
                    this.refreshTable(param.getDbName(), param.getSchema(), param.getTableName());
                }
                return count;
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getUpdateRecord())) {
            return 0;
        }
        List<CrateDBColumnValue> values = this.recordValues(param.getUpdateRecord());
        if (values.isEmpty()) {
            return 0;
        }
        List<CrateDBColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            DBColumn pkColumn = param.getPrimaryKey().getColumn();
            conditions.add(new CrateDBColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData(), pkColumn == null ? null : pkColumn.getType()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("CrateDB update condition is empty");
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
                for (CrateDBColumnValue value : values) {
                    this.bindValue(statement, index++, value.value(), value.type());
                }
                for (CrateDBColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        this.bindValue(statement, index++, condition.value(), condition.type());
                    }
                }
                long count = statement.executeUpdate();
                if (count > 0) {
                    this.refreshTable(param.getDbName(), param.getSchema(), param.getTableName());
                }
                return count;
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
        List<CrateDBColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            DBColumn pkColumn = param.getPrimaryKey().getColumn();
            conditions.add(new CrateDBColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData(), pkColumn == null ? null : pkColumn.getType()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("CrateDB delete condition is empty");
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
                for (CrateDBColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        this.bindValue(statement, index++, condition.value(), condition.type());
                    }
                }
                long count = statement.executeUpdate();
                if (count > 0) {
                    this.refreshTable(param.getDbName(), param.getSchema(), param.getTableName());
                }
                return count;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 绑定参数值（数组使用驱动 createArrayOf，对象转为 JSON 文本）
     * <p>
     * geo_shape 的 GeoJSON 文本不能按 varchar 绑定，需使用 {@link Types#OTHER} 交由数据库按目标类型解析。
     *
     * @param statement  语句
     * @param index      参数下标
     * @param value      原始值
     * @param columnType 字段类型，可为空
     * @throws Exception 异常
     */
    private void bindValue(PreparedStatement statement, int index, Object value, String columnType) throws Exception {
        Object jdbcValue = ShellCrateDBDataUtil.toJdbcValue(value, columnType);
        if (jdbcValue instanceof Object[] array) {
            statement.setArray(index, statement.getConnection().createArrayOf(this.arrayTypeName(array), array));
        } else if (jdbcValue instanceof CharSequence && this.bindAsUnknownType(columnType)) {
            statement.setObject(index, jdbcValue.toString(), Types.OTHER);
        } else {
            statement.setObject(index, jdbcValue);
        }
    }

    /**
     * 判断字段的 JSON 文本参数是否需按未知类型绑定
     * <p>
     * OBJECT 与 GEO_SHAPE（查询结果中驱动均返回 json 类型）的 JSON 文本按 varchar 绑定会被数据库拒绝，
     * 需使用 {@link Types#OTHER} 交由数据库按目标列类型解析。
     *
     * @param columnType 字段类型
     * @return 结果
     */
    private boolean bindAsUnknownType(String columnType) {
        String type = ShellCrateDBColumnUtil.normalizeType(columnType);
        return "OBJECT".equals(type) || ShellCrateDBColumnUtil.isGeoShapeType(type);
    }

    /**
     * 推断数组元素类型名
     *
     * @param array 数组
     * @return 类型名
     */
    private String arrayTypeName(Object[] array) {
        if (array == null || array.length == 0) {
            return "text";
        }
        boolean allInteger = true;
        boolean allNumber = true;
        boolean allBoolean = true;
        for (Object item : array) {
            if (item == null) {
                continue;
            }
            if (!(item instanceof Number)) {
                allInteger = false;
                allNumber = false;
            } else if (!(item instanceof Byte || item instanceof Short || item instanceof Integer || item instanceof Long)) {
                allInteger = false;
            }
            if (!(item instanceof Boolean)) {
                allBoolean = false;
            }
        }
        if (allBoolean) {
            return "boolean";
        }
        if (allInteger) {
            return "int8";
        }
        if (allNumber) {
            return "float8";
        }
        return "text";
    }

    /**
     * 去除标识符两侧引号
     *
     * @param value 标识符
     * @return 去除引号后的名称
     */
    private static String unquote(String value) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            return text.substring(1, text.length() - 1).replace("\"\"", "\"");
        }
        return text;
    }
    /**
     * 刷新表，使 CrateDB 写入的数据立即可见
     *
     * @param dbName 数据库
     * @param schema 模式
     * @param tableName 表
     */
    private void refreshTable(String dbName, String schema, String tableName) {
        try {
            String sql = "REFRESH TABLE " + this.tableQualified(dbName, schema, tableName);
            this.printSql(sql);
            try (Statement statement = this.connection(dbName, schema).createStatement()) {
                statement.execute(sql);
            }
        } catch (Exception ex) {
            JulLog.debug("Refresh CrateDB table failed: {}", ex.getMessage());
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
    public ShellCrateDBExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (DBQueryResult result : results.getResults()) {
            if (result instanceof ShellCrateDBExecuteResult cratedbResult) {
                return cratedbResult;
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
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.CRATEDB)
                        && !isTransactionControl(item)) {
                    return this.readonlyError(item);
                }
            }
        }
        this.printSql(sql);
        DBQueryResults<ShellCrateDBExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        boolean oldAutoCommit = true;
        boolean transactional = false;
        boolean failed = false;
        String failedSql = null;
        try {
            connection = this.connection(database, scope);
            oldAutoCommit = connection.getAutoCommit();
            boolean containsTx = sqlList.stream().anyMatch(ShellCrateDBClient::isTransactionControl);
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
                ShellCrateDBExecuteResult result = new ShellCrateDBExecuteResult();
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
                        // 每条 SQL 新建 Statement，避免语句异常后驱动关闭 Statement 影响下一条
                        try (Statement statement = connection.createStatement()) {
                            boolean hasResult = statement.execute(execSql);
                            if (hasResult) {
                                try (ResultSet rs = statement.getResultSet()) {
                                    result.parseResult(rs, connection, this.isReadonly());
                                    result.setFullColumn(new DBBaseSqlParser(execSql, this.getDialect()).isFullColumn(execSql));
                                    for (DBColumn column : result.getColumns()) {
                                        if (StringUtil.isBlank(column.getDbName())) {
                                            column.setDbName(DEFAULT_DB_NAME);
                                        }
                                        if (StringUtil.isBlank(column.getSchema())) {
                                            column.setSchema(scope);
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
        DBQueryResults<ShellCrateDBExecuteResult> results = new DBQueryResults<>();
        results.setErrMsg("CrateDB connection is read-only: " + sql.trim());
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
        boolean committed = false;
        Set<String> touchedTables = new LinkedHashSet<>();
        try {
            connection = this.connection(database, scope);
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                Matcher matcher = Pattern
                        .compile("(?i)^\\s*INSERT\\s+INTO\\s+([^\\s(]+)").matcher(sql);
                if (matcher.find()) {
                    touchedTables.add(matcher.group(1));
                }
                try (Statement statement = connection.createStatement()) {
                    count += Math.max(0, statement.executeUpdate(sql));
                }
            }
            connection.commit();
            committed = true;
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
            if (committed) {
                for (String table : touchedTables) {
                    String value = table.endsWith(";") ? table.substring(0, table.length() - 1) : table;
                    String tableSchema = scope;
                    String tableName = value;
                    int dot = value.lastIndexOf('.');
                    if (dot > 0) {
                        tableSchema = unquote(value.substring(0, dot));
                        tableName = unquote(value.substring(dot + 1));
                    } else {
                        tableName = unquote(value);
                    }
                    this.refreshTable(null, tableSchema, tableName);
                }
            }
        }
    }

    @Override
    public DBQueryResults<ShellCrateDBExecuteResult> explainSql(String dbName, String schema, String sql) {
        String scope = this.schemaName(dbName, schema);
        DBQueryResults<ShellCrateDBExecuteResult> results = new DBQueryResults<>();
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
                    if (result instanceof ShellCrateDBExecuteResult cratedbResult) {
                        results.addResult(cratedbResult);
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
            JulLog.debug("Restore CrateDB auto commit failed: {}", ex.getMessage());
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
        return "CrateDB";
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            Object cached = this.getProperty("version");
            return String.valueOf(cached);
        }
        String version;
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT version()")) {
            version = rs.next() ? rs.getString(1) : "CrateDB";
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        this.putProperty("version", version);
        return version;
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return feature == DBFeature.CHECK;
    }

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        // CrateDB 无会话级外键检查开关
    }

    @Override
    public String connectName() {
        return this.shellConnect.getName();
    }
}
