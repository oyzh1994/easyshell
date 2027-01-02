package cn.oyzh.easyshell.trino;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.trino.ShellTrinoExecuteResult;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoDatabase;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.easyshell.trino.object.TrinoRecordPrimaryKey;
import cn.oyzh.easyshell.trino.object.TrinoSchema;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.easyshell.trino.object.TrinoViewUpdateMapping;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.easyshell.util.trino.ShellTrinoDataUtil;
import cn.oyzh.easyshell.util.trino.ShellTrinoViewUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBSchema;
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
 * Trino 专用协议客户端。
 * <p>
 * 独立于通用 JDBC 兼容模式：直接使用 Trino JDBC 驱动（{@code io.trino.jdbc.TrinoDriver}），
 * 采用 catalog + schema 两级作用域（连接 URL 为 {@code jdbc:trino://host:port/catalog/schema}），
 * 通过 SHOW CATALOGS / SHOW SCHEMAS / DESCRIBE / SHOW CREATE 与 JDBC 元数据读取对象信息。
 * Trino 不支持事务、行级 UPDATE/DELETE，记录页按 append-only 处理（新增可编辑，落库后只读）。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoClient implements ShellBaseClient, DBClient {

    private final ShellConnect shellConnect;

    protected volatile ShellTrinoConnManager connManager;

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
    public ShellTrinoClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.TRINO;
    }

    @Override
    public Connection connection(String database, String schema) throws Exception {
        String catalog = this.databaseName(database);
        String schemaName = this.schemaName(database, schema);
        // Trino JDBC 会把 schema 写入 X-Trino-Schema HTTP 请求头，非 ASCII 名称会被 HTTP 客户端拒绝；
        // 客户端 SQL 均显式使用 catalog.schema 限定名，此时连接层不携带该 schema 头。
        if (schemaName != null && !schemaName.chars().allMatch(ch -> ch >= 0x20 && ch <= 0x7e)) {
            schemaName = null;
        }
        return DBClient.super.connection(catalog, schemaName);
    }

    /**
     * 按 catalog 获取不带 schema 的连接（用于 catalog 级元数据查询）
     *
     * @param catalog catalog
     * @return 连接
     * @throws Exception 异常
     */
    private Connection catalogConnection(String catalog) throws Exception {
        return DBClient.super.connection(catalog, null);
    }

    @Override
    public synchronized ShellTrinoConnManager getConnManager() {
        ShellTrinoConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellTrinoHelper.connConfig(this.shellConnect));
            this.connManager = manager;
        }
        return manager;
    }

    /**
     * 创建连接管理器
     *
     * @return 连接管理器
     */
    protected ShellTrinoConnManager createConnManager() {
        return new ShellTrinoConnManager();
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
                throw new ShellException("Trino connection is invalid");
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
            JulLog.warn("Trino client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("Trino client close error", ex);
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
     * 解析 catalog 名称
     *
     * @param database 输入值（可为空/连接名/catalog/schema）
     * @return catalog 名称
     */
    public String databaseName(String database) {
        if (StringUtil.isNotBlank(database)) {
            String value = database.trim();
            if (!StringUtil.equalsIgnoreCase(value, this.connectName())) {
                String catalog = ShellTrinoHelper.catalogOf(value);
                if (StringUtil.isNotBlank(catalog)) {
                    return catalog;
                }
            }
        }
        String recorded = this.connManager == null ? null : this.connManager.recordedDatabase();
        if (StringUtil.isNotBlank(recorded)) {
            return recorded;
        }
        return ShellTrinoHelper.catalogName(this.shellConnect);
    }

    /**
     * 解析模式名称
     *
     * @param database 输入值（可为空/连接名/catalog/schema）
     * @param schema   模式名称（可为空）
     * @return 模式名称
     */
    public String schemaName(String database, String schema) {
        if (StringUtil.isNotBlank(schema)) {
            String value = schema.trim();
            // 通用层（如终端执行上下文）可能把 catalog/schema 作用域整体作为 schema 传入，
            // 这里按 / 拆出真正的 schema，避免编码后带 %2F 导致 Trino JDBC 拒绝 URL
            int index = value.lastIndexOf('/');
            if (index >= 0) {
                String parsed = value.substring(index + 1).trim();
                if (StringUtil.isNotBlank(parsed)) {
                    return parsed;
                }
            } else if (!StringUtil.equalsIgnoreCase(value, this.connectName())) {
                return value;
            }
        }
        if (StringUtil.isNotBlank(database)) {
            String value = database.trim();
            if (!StringUtil.equalsIgnoreCase(value, this.connectName())) {
                String parsed = ShellTrinoHelper.schemaOf(value);
                if (StringUtil.isNotBlank(parsed)) {
                    return parsed;
                }
            }
        }
        String recorded = this.connManager == null ? null : this.connManager.recordedSchema();
        if (StringUtil.isNotBlank(recorded)) {
            return recorded;
        }
        return ShellTrinoHelper.schemaName(this.shellConnect);
    }

    @Override
    public String scopeOf(String database, String schema) {
        return this.schemaName(database, schema);
    }

    @Override
    public String currentDatabase() {
        return this.databaseName(null);
    }

    @Override
    public String currentSchema() {
        return this.schemaName(null, null);
    }

    @Override
    public String defaultSchema(String database) {
        String catalog = this.databaseName(database);
        if (StringUtil.equalsIgnoreCase(catalog, ShellTrinoHelper.catalogName(this.shellConnect))) {
            return ShellTrinoHelper.schemaName(this.shellConnect);
        }
        return ShellTrinoHelper.DEFAULT_SCHEMA;
    }

    private static String quote(String name) {
        return ShellTrinoHelper.quote(name);
    }

    private String qualified(String database, String schema, String name) {
        return ShellTrinoHelper.qualify(this.databaseName(database), this.schemaName(database, schema), name);
    }

    private void checkWritable() {
        if (this.isReadonly()) {
            throw new ShellException("Trino connection is read-only");
        }
    }

    // ===== catalog（数据库层级） =====

    @Override
    public <T extends DBDatabase> List<T> selectDatabases() {
        List<T> databases = new ArrayList<>();
        try (Statement statement = this.connection(null, null).createStatement();
             ResultSet rs = statement.executeQuery("SHOW CATALOGS")) {
            while (rs.next()) {
                String name = rs.getString(1);
                if (StringUtil.isBlank(name)) {
                    continue;
                }
                TrinoDatabase database = new TrinoDatabase();
                database.setName(name.trim());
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

    @Override
    public TrinoDatabase database(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        for (TrinoDatabase database : this.<TrinoDatabase>selectDatabases()) {
            if (StringUtil.equalsIgnoreCase(database.getName(), name)) {
                return database;
            }
        }
        return null;
    }

    @Override
    public boolean existDatabase(String name) {
        return this.database(name) != null;
    }

    @Override
    public DBDatabase newDatabase() {
        return new TrinoDatabase();
    }

    @Override
    public DBSchema newSchema() {
        return new TrinoSchema();
    }

    @Override
    public boolean supportDatabaseComment() {
        return false;
    }

    @Override
    public boolean supportDatabaseCommentUpdate() {
        return false;
    }

    @Override
    public void createDatabase(DBDatabase database) {
        throw new ShellException("Trino catalogs are configured on the server and cannot be created via SQL");
    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        throw new ShellException("Trino catalogs are configured on the server and cannot be altered via SQL");
    }

    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("Trino catalogs are configured on the server and cannot be dropped via SQL");
    }

    // ===== 模式（schema） =====

    @Override
    public <T extends DBSchema> List<T> selectSchemas(String database) {
        String catalog = this.databaseName(database);
        List<T> schemas = new ArrayList<>();
        try (Statement statement = this.catalogConnection(catalog).createStatement();
             ResultSet rs = statement.executeQuery("SHOW SCHEMAS FROM " + quote(catalog))) {
            while (rs.next()) {
                String name = rs.getString(1);
                if (StringUtil.isBlank(name)) {
                    continue;
                }
                name = name.trim();
                if (isSystemSchema(name)) {
                    continue;
                }
                TrinoSchema schema = new TrinoSchema();
                schema.setName(name);
                schema.setDbName(catalog);
                schemas.add((T) schema);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return schemas;
    }

    private static boolean isSystemSchema(String name) {
        return ShellTrinoHelper.SYSTEM_SCHEMAS.stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, name));
    }

    @Override
    public boolean existSchema(String database, String schema) {
        if (StringUtil.isBlank(schema)) {
            return false;
        }
        for (TrinoSchema item : this.<TrinoSchema>selectSchemas(database)) {
            if (StringUtil.equalsIgnoreCase(item.getName(), schema)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void createSchema(DBSchema schema) {
        this.checkWritable();
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            throw new ShellException("Trino schema name is empty");
        }
        String catalog = this.databaseName(schema.getDbName());
        String sql = "CREATE SCHEMA " + ShellTrinoHelper.qualify(catalog, null, schema.getName());
        this.printSql(sql);
        try (Statement statement = this.catalogConnection(catalog).createStatement()) {
            statement.execute(sql);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        this.checkWritable();
        if (schema == null) {
            return false;
        }
        String oldName = StringUtil.blankToDefault(schema.originalName(), schema.getName());
        String newName = schema.getName();
        if (StringUtil.isBlank(oldName) || StringUtil.isBlank(newName) || StringUtil.equals(oldName, newName)) {
            return true;
        }
        String catalog = this.databaseName(schema.getDbName());
        // Trino 语法：ALTER SCHEMA <catalog>.<schema> RENAME TO <new_schema>（新名不带 catalog）
        String sql = "ALTER SCHEMA " + ShellTrinoHelper.qualify(catalog, oldName)
                + " RENAME TO " + ShellTrinoHelper.quote(newName);
        this.printSql(sql);
        try (Statement statement = this.catalogConnection(catalog).createStatement()) {
            statement.execute(sql);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean dropSchema(String database, String schema) {
        this.checkWritable();
        String catalog = this.databaseName(database);
        String sql = "DROP SCHEMA " + ShellTrinoHelper.qualify(catalog, null, schema) + " CASCADE";
        this.printSql(sql);
        try (Statement statement = this.catalogConnection(catalog).createStatement()) {
            statement.execute(sql);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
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
                    if (table instanceof TrinoTable trinoTable && (param == null || !param.isFull())) {
                        this.loadTableDetails(trinoTable);
                    }
                    return table;
                }
            }
        }
        T selected = tables.getFirst();
        if (selected instanceof TrinoTable trinoTable && (param == null || !param.isFull())) {
            this.loadTableDetails(trinoTable);
        }
        return selected;
    }

    @Override
    public <T extends DBTable> List<T> selectTables(DBTableSelectParam param) {
        String database = this.databaseName(param == null ? null : param.getDbName());
        String schema = this.schemaName(param == null ? null : param.getDbName(), param == null ? null : param.getSchema());
        String tableName = param == null ? null : param.getTableName();
        List<T> tables = new ArrayList<>();
        Map<String, String> comments = this.loadTableComments(database, schema);
        String sql = "SELECT table_name, table_type FROM " + ShellTrinoHelper.qualify(database, "information_schema", "tables")
                + " WHERE table_schema = ?";
        try (PreparedStatement statement = this.connection(database, schema).prepareStatement(sql)) {
            statement.setString(1, schema);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString(2);
                    String name = rs.getString(1);
                    if (StringUtil.isBlank(name) || StringUtil.equalsIgnoreCase(type, "VIEW")) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(tableName) && !StringUtil.equalsIgnoreCase(tableName, name)) {
                        continue;
                    }
                    TrinoTable table = new TrinoTable(name);
                    table.setDbName(database);
                    table.setSchema(schema);
                    String comment = comments.get(name.toLowerCase(Locale.ROOT));
                    if (StringUtil.isNotBlank(comment)) {
                        table.setComment(comment);
                    }
                    if (param != null && param.isFull()) {
                        this.loadTableDetails(table);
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
     * 读取指定 catalog/schema 下的表注释映射
     *
     * @param catalog catalog
     * @param schema  模式
     * @return 表名（小写）-> 注释
     */
    private Map<String, String> loadTableComments(String catalog, String schema) {
        Map<String, String> comments = new LinkedHashMap<>();
        String sql = "SELECT table_name, comment FROM \"system\".\"metadata\".\"table_comments\" "
                + "WHERE catalog_name = ? AND schema_name = ?";
        try (PreparedStatement statement = this.catalogConnection(catalog).prepareStatement(sql)) {
            statement.setString(1, catalog);
            statement.setString(2, schema);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString(1);
                    String comment = rs.getString(2);
                    if (StringUtil.isNotBlank(name) && StringUtil.isNotBlank(comment)) {
                        comments.put(name.toLowerCase(Locale.ROOT), comment);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load Trino table comments failed: {}", ex.getMessage());
        }
        return comments;
    }

    /**
     * 读取表的完整信息（DESCRIBE 字段 + 表注释）
     *
     * @param table 表
     */
    private void loadTableDetails(TrinoTable table) {
        String database = this.databaseName(table.getDbName());
        String schema = this.schemaName(table.getDbName(), table.getSchema());
        table.setDbName(database);
        table.setSchema(schema);
        List<TrinoColumn> columns = this.describe(database, schema, table.getName());
        table.setColumns(new DBColumns<>(columns));
        String comment = this.loadTableComments(database, schema).get(table.getName().toLowerCase(Locale.ROOT));
        if (StringUtil.isNotBlank(comment)) {
            table.setComment(comment);
        }
    }

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        String database = this.databaseName(param.getDbName());
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<TrinoColumn> columns = this.describe(database, schema, param.getTableName());
        return (List<T>) columns;
    }

    /**
     * 执行 DESCRIBE 并解析字段信息。
     * <p>
     * Trino DESCRIBE 返回列：Column、Type、Extra、Comment（不同版本可能只有前两列）。
     *
     * @param catalog catalog
     * @param schema  模式
     * @param name    表/视图名
     * @return 字段列表
     */
    private List<TrinoColumn> describe(String catalog, String schema, String name) {
        List<TrinoColumn> columns = new ArrayList<>();
        String sql = "DESCRIBE " + ShellTrinoHelper.qualify(catalog, schema, name);
        try (Statement statement = this.connection(catalog, schema).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            int count = rs.getMetaData().getColumnCount();
            int index = 0;
            while (rs.next()) {
                String columnName = ShellTrinoHelper.safeString(rs, 1, count);
                if (StringUtil.isBlank(columnName)) {
                    continue;
                }
                columnName = ShellTrinoHelper.stripQuotes(columnName);
                String typeName = ShellTrinoHelper.safeString(rs, 2, count);
                String comment = count >= 4 ? ShellTrinoHelper.safeString(rs, 4, count) : null;
                TrinoColumn column = new TrinoColumn(columnName);
                column.setDbName(catalog);
                column.setSchema(schema);
                column.setTableName(name);
                column.setPosition(++index);
                column.setNullable(true);
                if (StringUtil.isNotBlank(typeName)) {
                    ShellTrinoColumnUtil.applyType(column, typeName);
                }
                if (StringUtil.isNotBlank(comment)) {
                    column.setComment(comment);
                }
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
        String schema = this.schemaName(table.getDbName(), table.getSchema());
        String create = this.showCreate(database, schema, table.getName());
        if (StringUtil.isNotBlank(create)) {
            return TrinoDdlUtil.normalizeShowCreateTable(create);
        }
        List<TrinoColumn> columns = this.describe(database, schema, table.getName());
        TrinoTable trinoTable = table instanceof TrinoTable value ? value : null;
        return TrinoDdlUtil.createTableSql(database, schema, table.getName(), trinoTable, columns);
    }

    /**
     * 执行 SHOW CREATE TABLE / SHOW CREATE VIEW
     *
     * @param catalog catalog
     * @param schema  模式
     * @param name    对象名
     * @return 定义
     */
    private String showCreate(String catalog, String schema, String name) {
        String sql = "SHOW CREATE TABLE " + ShellTrinoHelper.qualify(catalog, schema, name);
        try (Statement statement = this.connection(catalog, schema).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            return rs.next() ? rs.getString(1) : null;
        } catch (Exception ex) {
            // 视图需使用 SHOW CREATE VIEW
            String viewSql = "SHOW CREATE VIEW " + ShellTrinoHelper.qualify(catalog, schema, name);
            try (Statement statement = this.connection(catalog, schema).createStatement();
                 ResultSet rs = statement.executeQuery(viewSql)) {
                return rs.next() ? rs.getString(1) : null;
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("Trino table create parameter is empty");
        }
        DBTable table = param.getTable();
        String database = this.databaseName(StringUtil.blankToDefault(param.dbName(), table.getDbName()));
        String schema = this.schemaName(StringUtil.blankToDefault(param.dbName(), table.getDbName()),
                StringUtil.blankToDefault(param.getSchema(), table.getSchema()));
        String tableName = StringUtil.blankToDefault(param.tableName(), table.getName());
        List<? extends DBColumn> columns = param.getColumns();
        if (columns == null && table instanceof TrinoTable trinoTable) {
            columns = trinoTable.getColumns();
        }
        TrinoTable trinoTable = table instanceof TrinoTable value ? value : null;
        String sql = TrinoDdlUtil.createTableSql(database, schema, tableName, trinoTable, columns);
        this.executeSqlSimple(database, schema, sql);
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("Trino table alter parameter is empty");
        }
        TrinoTable table = param.getTable() instanceof TrinoTable trinoTable ? trinoTable : null;
        if (table == null) {
            throw new ShellException("Trino table alter requires a Trino table model");
        }
        String database = this.databaseName(StringUtil.blankToDefault(param.dbName(), table.getDbName()));
        String schema = this.schemaName(StringUtil.blankToDefault(param.dbName(), table.getDbName()),
                StringUtil.blankToDefault(param.getSchema(), table.getSchema()));
        String originalName = StringUtil.blankToDefault(table.originalName(), table.getName());
        String newName = StringUtil.blankToDefault(param.tableName(), table.getName());
        List<? extends DBColumn> columns = param.getColumns();
        if (columns == null || columns.isEmpty()) {
            columns = table.getColumns();
        }
        TrinoTable original = originalOf(table);
        List<TrinoColumn> oldColumns = TrinoDdlUtil.snapshotColumns(table.getColumns());
        List<String> statements = TrinoDdlUtil.alterTableStatements(database, schema, originalName, newName,
                original, table, oldColumns, columns);
        if (!statements.isEmpty()) {
            this.executeSqlList(database, schema, statements);
        }
    }

    /**
     * 从表对象的原始数据快照还原原始模型
     *
     * @param table 表对象
     * @return 原始模型
     */
    private TrinoTable originalOf(TrinoTable table) {
        TrinoTable original = new TrinoTable();
        original.setName(StringUtil.blankToDefault(table.originalName(), table.getName()));
        original.setDbName(table.getDbName());
        original.setSchema(table.getSchema());
        original.setComment(table.originalComment());
        return original;
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        this.executeSqlSimple(database, schema, "ALTER TABLE "
                + ShellTrinoHelper.qualify(database, schema, param.getName())
                + " RENAME TO " + ShellTrinoHelper.qualify(database, schema, param.getNewName()));
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        DBTableSelectParam selectParam = new DBTableSelectParam(database, schema);
        selectParam.setTableName(param.getName());
        selectParam.setFull(false);
        TrinoTable source = this.selectTable(selectParam);
        if (source == null || CollectionUtil.isEmpty(source.getColumns())) {
            throw new ShellException("Trino table does not exist: " + param.getName());
        }
        TrinoTable clone = new TrinoTable(param.getNewName());
        clone.setComment(source.getComment());
        String sql = TrinoDdlUtil.createTableSql(database, schema, param.getNewName(), clone, source.getColumns());
        this.executeSqlSimple(database, schema, sql);
        if (param.isIncludeRecord()) {
            String insert = "INSERT INTO " + ShellTrinoHelper.qualify(database, schema, param.getNewName())
                    + " SELECT * FROM " + ShellTrinoHelper.qualify(database, schema, param.getName());
            this.executeSqlSimple(database, schema, insert);
        }
        return param.getNewName();
    }

    @Override
    public void clearTable(DBTable object) {
        throw new ShellException("Trino does not support deleting rows; use TRUNCATE TABLE instead");
    }

    @Override
    public void truncateTable(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(database, schema, "TRUNCATE TABLE " + ShellTrinoHelper.qualify(database, schema, object.getName()));
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(database, schema, "DROP TABLE " + ShellTrinoHelper.qualify(database, schema, object.getName()));
    }

    @Override
    public void dropTableIfExists(DBTable object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(database, schema, "DROP TABLE IF EXISTS " + ShellTrinoHelper.qualify(database, schema, object.getName()));
    }

    @Override
    public boolean existTable(DBTable object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return false;
        }
        String database = this.databaseName(object.getDbName());
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        return StringUtil.equalsIgnoreCase(this.objectType(database, schema, object.getName()), "TABLE");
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
        if (selected instanceof TrinoView trinoView && (param == null || !param.isFull())) {
            this.loadViewDetails(trinoView);
        }
        return selected;
    }

    @Override
    public <T extends DBView> List<T> selectViews(DBViewSelectParam param) {
        String database = this.databaseName(param == null ? null : param.getDbName());
        String schema = this.schemaName(param == null ? null : param.getDbName(), param == null ? null : param.getSchema());
        String viewName = param == null ? null : param.getViewName();
        List<T> views = new ArrayList<>();
        Map<String, String> comments = this.loadTableComments(database, schema);
        String sql = "SELECT table_name, table_type FROM " + ShellTrinoHelper.qualify(database, "information_schema", "tables")
                + " WHERE table_schema = ?";
        try (PreparedStatement statement = this.connection(database, schema).prepareStatement(sql)) {
            statement.setString(1, schema);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString(2);
                    String name = rs.getString(1);
                    if (StringUtil.isBlank(name) || !StringUtil.equalsIgnoreCase(type, "VIEW")) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(viewName) && !StringUtil.equalsIgnoreCase(viewName, name)) {
                        continue;
                    }
                    TrinoView view = new TrinoView(name);
                    view.setDbName(database);
                    view.setSchema(schema);
                    String comment = comments.get(name.toLowerCase(Locale.ROOT));
                    if (StringUtil.isNotBlank(comment)) {
                        view.setComment(comment);
                    }
                    if (param != null && param.isFull()) {
                        this.loadViewDetails(view);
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
     * 读取视图完整信息（字段、原始查询定义与写入映射）
     *
     * @param view 视图
     */
    private void loadViewDetails(TrinoView view) {
        String database = this.databaseName(view.getDbName());
        String schema = this.schemaName(view.getDbName(), view.getSchema());
        view.setDbName(database);
        view.setSchema(schema);
        List<TrinoColumn> columns = this.describe(database, schema, view.getName());
        DBColumns<TrinoColumn> columnSet = new DBColumns<>(columns);
        view.setColumns(columnSet);
        String create = this.showCreate(database, schema, view.getName());
        String definition = TrinoDdlUtil.extractViewQuery(create);
        if (StringUtil.isNotBlank(definition)) {
            view.setDefinition(definition);
        }
        view.setUpdateMapping(this.resolveViewUpdateMapping(database, schema, view.getDefinition(), columnSet));
    }

    /**
     * 解析视图到基表的更新映射
     *
     * @param dbName    catalog
     * @param schema    模式
     * @param viewName  视图名
     * @param columns   视图字段
     * @return 更新映射
     */
    public TrinoViewUpdateMapping viewUpdateMapping(String dbName, String schema, String viewName, DBColumns<?> columns) {
        try {
            String database = this.databaseName(dbName);
            String schemaName = this.schemaName(dbName, schema);
            String create = this.showCreate(database, schemaName, viewName);
            String definition = TrinoDdlUtil.extractViewQuery(create);
            return this.resolveViewUpdateMapping(database, schemaName, definition, columns);
        } catch (Exception ex) {
            JulLog.debug("Resolve Trino view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 解析视图到基表的更新映射（兼容旧签名）
     *
     * @param dbName   catalog
     * @param viewName 视图名
     * @param columns  视图字段
     * @return 更新映射
     */
    public TrinoViewUpdateMapping viewUpdateMapping(String dbName, String viewName, DBColumns<?> columns) {
        return this.viewUpdateMapping(dbName, null, viewName, columns);
    }

    private TrinoViewUpdateMapping resolveViewUpdateMapping(String database, String schema,
                                                            String definition, DBColumns<?> viewColumns) {
        if (StringUtil.isBlank(database) || StringUtil.isBlank(schema)
                || StringUtil.isBlank(definition) || CollectionUtil.isEmpty(viewColumns)) {
            return null;
        }
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView(definition);
        if (query == null || StringUtil.isBlank(query.table())) {
            return null;
        }
        String sourceCatalog = StringUtil.blankToDefault(query.catalog(), database);
        String sourceSchema = StringUtil.blankToDefault(query.schema(), schema);
        if (!StringUtil.equalsIgnoreCase(sourceCatalog, database)
                || !StringUtil.equalsIgnoreCase(sourceSchema, schema)) {
            return null;
        }
        if (!StringUtil.equalsIgnoreCase(this.objectType(database, schema, query.table()), "TABLE")) {
            return null;
        }
        List<TrinoColumn> sourceColumns = this.<TrinoColumn>selectColumns(
                new DBColumnSelectParam(database, schema, query.table()));
        if (CollectionUtil.isEmpty(sourceColumns)) {
            return null;
        }
        Map<String, String> mappings = new LinkedHashMap<>();
        List<String> projections = query.projections();
        if (projections.size() == 1 && ShellTrinoViewUtil.isWildcardProjection(projections.get(0))) {
            if (sourceColumns.size() != viewColumns.size()) {
                return null;
            }
            for (int i = 0; i < sourceColumns.size(); i++) {
                DBColumn viewColumn = viewColumns.get(i);
                TrinoColumn sourceColumn = sourceColumns.get(i);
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
                String sourceName = ShellTrinoViewUtil.projectionSourceColumn(projections.get(i));
                TrinoColumn sourceColumn = findColumn(sourceColumns, sourceName);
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
        return new TrinoViewUpdateMapping(query.table(), mappings);
    }

    private static TrinoColumn findColumn(List<TrinoColumn> columns, String name) {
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
        String schema = this.schemaName(view.getDbName(), view.getSchema());
        String create = this.showCreate(database, schema, view.getName());
        if (StringUtil.isNotBlank(create)) {
            return TrinoDdlUtil.normalizeShowCreateTable(create);
        }
        return StringUtil.isBlank(view.getDefinition()) ? null
                : TrinoDdlUtil.createViewSql(database, schema, view.getName(), view.getDefinition());
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        TrinoView view = param.getView() instanceof TrinoView trinoView ? trinoView : null;
        String inputDb = StringUtil.blankToDefault(param.getDbName(), view == null ? null : view.getDbName());
        String database = this.databaseName(inputDb);
        String schema = this.schemaName(inputDb, StringUtil.blankToDefault(param.getSchema(), view == null ? null : view.getSchema()));
        String name = StringUtil.blankToDefault(param.getViewName(), view == null ? null : view.getName());
        String definition = normalizeViewDefinition(view == null ? null : view.getDefinition());
        this.executeSqlSimple(database, schema, TrinoDdlUtil.createViewSql(database, schema, name, definition));
    }

    private static String normalizeViewDefinition(String definition) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        String extracted = TrinoDdlUtil.extractViewQuery(definition);
        return StringUtil.isNotBlank(extracted) ? extracted : TrinoDdlUtil.stripSemicolon(definition);
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        TrinoView view = param.getView() instanceof TrinoView trinoView ? trinoView : null;
        if (view == null) {
            throw new ShellException("Trino view is empty");
        }
        String inputDb = view.getDbName();
        String database = this.databaseName(inputDb);
        String schema = this.schemaName(inputDb, view.getSchema());
        String name = StringUtil.blankToDefault(view.getName(), view.originalName());
        String originalName = StringUtil.blankToDefault(view.originalName(), name);
        List<String> statements = new ArrayList<>();
        if (!StringUtil.equalsIgnoreCase(originalName, name)) {
            statements.add("ALTER VIEW " + ShellTrinoHelper.qualify(database, schema, originalName)
                    + " RENAME TO " + ShellTrinoHelper.qualify(database, schema, name));
        }
        statements.add(TrinoDdlUtil.replaceViewSql(database, schema, name, normalizeViewDefinition(view.getDefinition())));
        this.executeSqlList(database, schema, statements);
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        String database = this.databaseName(param.getDbName());
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        this.executeSqlSimple(database, schema, "ALTER VIEW "
                + ShellTrinoHelper.qualify(database, schema, param.getName())
                + " RENAME TO " + ShellTrinoHelper.qualify(database, schema, param.getNewName()));
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        String inputDb = param.getDbName();
        String database = this.databaseName(inputDb);
        String schema = this.schemaName(inputDb, param.getSchema());
        DBViewSelectParam selectParam = new DBViewSelectParam(database, schema, param.getName());
        selectParam.setFull(false);
        TrinoView source = this.selectView(selectParam);
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("Trino view does not exist: " + param.getName());
        }
        this.executeSqlSimple(database, schema,
                TrinoDdlUtil.createViewSql(database, schema, param.getNewName(), normalizeViewDefinition(source.getDefinition())));
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        String database = this.databaseName(view.getDbName());
        String schema = this.schemaName(view.getDbName(), view.getSchema());
        this.executeSqlSimple(database, schema, "DROP VIEW " + ShellTrinoHelper.qualify(database, schema, view.getName()));
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        String database = this.databaseName(object.getDbName());
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(database, schema, "DROP VIEW IF EXISTS " + ShellTrinoHelper.qualify(database, schema, object.getName()));
    }

    @Override
    public boolean existView(DBView object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return false;
        }
        String database = this.databaseName(object.getDbName());
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        return StringUtil.equalsIgnoreCase(this.objectType(database, schema, object.getName()), "VIEW");
    }

    /**
     * 查询对象类型（TABLE / VIEW / null）
     *
     * @param catalog catalog
     * @param schema  模式
     * @param name    名称
     * @return 对象类型
     */
    private String objectType(String catalog, String schema, String name) {
        String sql = "SELECT table_type FROM " + ShellTrinoHelper.qualify(catalog, "information_schema", "tables")
                + " WHERE table_schema = ? AND table_name = ?";
        try (PreparedStatement statement = this.connection(catalog, schema).prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, name);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    String type = rs.getString(1);
                    if (StringUtil.equalsIgnoreCase(type, "VIEW")) {
                        return "VIEW";
                    }
                    return "TABLE";
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Resolve Trino object type failed: {}", ex.getMessage());
        }
        return null;
    }

    // ===== 不支持的对象类型 =====

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        // Trino 无 CHECK 约束、事件调度器与触发器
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
    public List<TrinoRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        String inputDb = param.getDbName();
        String database = this.databaseName(inputDb);
        String schema = this.schemaName(inputDb, param.getSchema());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.<TrinoColumn>selectColumns(
                    new DBColumnSelectParam(database, schema, param.getTableName())));
            param.columns(columns);
        }
        List<TrinoRecord> records = new ArrayList<>();
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(ShellTrinoHelper.qualify(database, schema, param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            long start = param.hasPageControl() && param.getStart() != null ? Math.max(0L, param.getStart()) : 0L;
            long limit = param.hasPageControl() && param.getLimit() != null ? param.getLimit() : -1L;
            if ((limit >= 0 || start > 0) && !columns.isEmpty()) {
                List<String> orderColumns = new ArrayList<>();
                for (DBColumn column : columns) {
                    String base = ShellTrinoColumnUtil.normalizeType(column.getType());
                    if ("ARRAY".equals(base) || "MAP".equals(base) || "ROW".equals(base)) {
                        continue;
                    }
                    orderColumns.add(quote(column.getName()));
                }
                if (!orderColumns.isEmpty()) {
                    builder.append(" ORDER BY ").append(String.join(", ", orderColumns)).append(" ASC");
                }
            }
            if (limit >= 0) {
                // Trino 分页语法为 OFFSET 在 LIMIT 之前
                if (start > 0) {
                    builder.append(" OFFSET ").append(start);
                }
                builder.append(" LIMIT ").append(limit);
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = this.connection(database, schema).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                long index = 0;
                while (rs.next()) {
                    if (limit < 0 && index < start) {
                        index++;
                        continue;
                    }
                    TrinoRecord record = new TrinoRecord(new DBColumns<>(columns), true);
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

    private void fillRecord(TrinoRecord record, ResultSet rs, List<DBColumn> columns) throws Exception {
        for (int i = 0; i < columns.size(); i++) {
            DBColumn column = columns.get(i);
            Object value;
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
            record.putValue(column, ShellTrinoDataUtil.valueStandardization(value));
        }
    }

    @Override
    public TrinoRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        String inputDb = param.getDbName();
        String database = this.databaseName(inputDb);
        String schema = this.schemaName(inputDb, param.getSchema());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.<TrinoColumn>selectColumns(
                    new DBColumnSelectParam(database, schema, param.getTableName())));
            param.columns(columns);
        }
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isBlank(filter)) {
                return null;
            }
            String sql = "SELECT * FROM " + ShellTrinoHelper.qualify(database, schema, param.getTableName())
                    + " WHERE " + filter + " LIMIT 1";
            this.printSql(sql);
            try (Statement statement = this.connection(database, schema).createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                if (!rs.next()) {
                    return null;
                }
                TrinoRecord record = new TrinoRecord(new DBColumns<>(columns), true);
                this.fillRecord(record, rs, columns);
                return record;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> param) {
        String inputDb = param.getDbName();
        String database = this.databaseName(inputDb);
        String schema = this.schemaName(inputDb, param.getSchema());
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ")
                .append(ShellTrinoHelper.qualify(database, schema, param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = this.connection(database, schema).createStatement();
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
     *
     * @param result     查询结果
     * @param recordData 记录数据
     * @return 影响行数
     */
    public long insertQueryRecord(ShellTrinoExecuteResult result, DBRecordData recordData) {
        if (result == null || recordData == null) {
            throw new ShellException("Trino query result does not support inserting records");
        }
        String database = this.databaseName(result.dbName());
        String schema = this.schemaName(result.dbName(), result.schema());
        String tableName = result.getUpdatableTable();
        if (StringUtil.isBlank(tableName)) {
            throw new ShellException("Trino query result does not support inserting records");
        }
        DBRecordData data = recordData;
        TrinoViewUpdateMapping mapping = result.getUpdateMapping();
        if (mapping != null) {
            tableName = mapping.getTableName();
            List<TrinoColumn> sourceColumns = this.<TrinoColumn>selectColumns(
                    new DBColumnSelectParam(database, schema, tableName));
            data = new DBRecordData();
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                if (entry.getKey() == null) {
                    continue;
                }
                String sourceName = mapping.sourceColumn(entry.getKey().getName());
                if (StringUtil.isBlank(sourceName)) {
                    continue;
                }
                TrinoColumn sourceColumn = sourceColumns.stream()
                        .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                        .findFirst()
                        .orElse(null);
                if (sourceColumn != null) {
                    data.put(sourceColumn, entry.getValue());
                }
            }
        }
        DBRecordInsertParam<TrinoRecordPrimaryKey> param = new DBRecordInsertParam<>(database, schema);
        param.setRecord(data);
        param.setDbName(database);
        param.setSchema(schema);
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
            String inputDb = param.getDbName();
            String database = this.databaseName(inputDb);
            String schema = this.schemaName(inputDb, param.getSchema());
            String tableName = param.getTableName();
            List<String> columns = new ArrayList<>();
            List<String> values = new ArrayList<>();
            for (Map.Entry<DBColumn, Object> entry : param.getRecord().entrySet()) {
                DBColumn column = entry.getKey();
                if (column == null) {
                    continue;
                }
                Object value = ShellTrinoDataUtil.valueStandardization(entry.getValue());
                columns.add(quote(column.getName()));
                values.add(ShellTrinoDataUtil.literal(value, column));
            }
            if (columns.isEmpty()) {
                return 0;
            }
            String execSql = "INSERT INTO " + ShellTrinoHelper.qualify(database, schema, tableName)
                    + " (" + String.join(", ", columns) + ") VALUES (" + String.join(", ", values) + ")";
            this.printSql(execSql);
            try (Statement statement = this.connection(database, schema).createStatement()) {
                int count = statement.executeUpdate(execSql);
                return Math.max(count, 1);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        throw new ShellException("Trino does not support row-level UPDATE via JDBC");
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        throw new ShellException("Trino does not support row-level DELETE via JDBC");
    }

    // ===== SQL 执行 =====

    @Override
    public ShellTrinoExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (DBQueryResult result : results.getResults()) {
            if (result instanceof ShellTrinoExecuteResult trinoResult) {
                return trinoResult;
            }
        }
        return null;
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        String catalog = this.databaseName(database);
        String schemaName = this.schemaName(database, schema);
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        if (this.isReadonly()) {
            for (String item : sqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.TRINO)) {
                    DBQueryResults<ShellTrinoExecuteResult> results = new DBQueryResults<>();
                    results.setErrMsg("Trino connection is read-only: " + item.trim());
                    return results;
                }
            }
        }
        this.printSql(sql);
        DBQueryResults<ShellTrinoExecuteResult> results = new DBQueryResults<>();
        String failedSql = null;
        try {
            Connection connection = this.connection(catalog, schemaName);
            for (String item : sqlList) {
                if (StringUtil.isBlank(item)) {
                    continue;
                }
                String execSql = item.trim();
                failedSql = execSql;
                ShellTrinoExecuteResult result = new ShellTrinoExecuteResult();
                result.setContent(execSql);
                long startTime = System.nanoTime();
                try {
                    try (Statement statement = connection.createStatement()) {
                        boolean hasResult = statement.execute(execSql);
                        if (hasResult) {
                            try (ResultSet rs = statement.getResultSet()) {
                                result.parseResult(rs, connection, this.isReadonly());
                                result.setFullColumn(new DBBaseSqlParser(execSql, this.getDialect()).isFullColumn(execSql));
                                // DBQueryResult.fillColumnSource 会把 JDBC schema 同时写入 dbName；
                                // Trino 的 catalog/schema 是两层作用域，这里按执行作用域显式纠正。
                                for (DBColumn column : result.getColumns()) {
                                    column.setDbName(catalog);
                                    column.setSchema(schemaName);
                                }
                            }
                            this.resolveQueryWriteTarget(result, catalog, schemaName);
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
     *
     * @param result          查询结果
     * @param defaultCatalog  默认 catalog
     * @param defaultSchema   默认模式
     */
    private void resolveQueryWriteTarget(ShellTrinoExecuteResult result, String defaultCatalog, String defaultSchema) {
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
        String catalog = StringUtil.blankToDefault(defaultCatalog, result.dbName());
        String schema = StringUtil.blankToDefault(defaultSchema, result.schema());
        String type = this.objectType(catalog, schema, tableName);
        if (StringUtil.equalsIgnoreCase(type, "TABLE")) {
            List<String> tableColumns = this.queryColumnNames(catalog, schema, tableName);
            if (sameQueryColumns(columns, tableColumns)) {
                result.setUpdatableTarget(tableName, null);
            }
            return;
        }
        if (StringUtil.equalsIgnoreCase(type, "VIEW")) {
            TrinoViewUpdateMapping mapping = this.viewUpdateMapping(catalog, schema, tableName, result.getColumns());
            if (mapping != null) {
                result.setUpdatableTarget(mapping.getTableName(), mapping);
            }
        }
    }

    private List<String> queryColumnNames(String catalog, String schema, String tableName) {
        List<String> names = new ArrayList<>();
        for (TrinoColumn column : this.<TrinoColumn>selectColumns(new DBColumnSelectParam(catalog, schema, tableName))) {
            if (StringUtil.isNotBlank(column.getName())) {
                names.add(column.getName());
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
        String catalog = this.databaseName(database);
        String schemaName = this.schemaName(database, schema);
        int count = 0;
        try {
            Connection connection = this.connection(catalog, schemaName);
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String statementSql = TrinoDdlUtil.stripSemicolon(sql.trim());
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
    public DBQueryResults<ShellTrinoExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellTrinoExecuteResult> results = new DBQueryResults<>();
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
                    if (result instanceof ShellTrinoExecuteResult trinoResult) {
                        results.addResult(trinoResult);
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
        Connection connection;
        if (StringUtil.isBlank(name)) {
            connection = this.connection(null, null);
        } else if (name.contains("/") || name.contains(".")) {
            String catalog = ShellTrinoHelper.catalogOf(name.replace('.', '/'));
            String schema = ShellTrinoHelper.schemaOf(name.replace('.', '/'));
            connection = this.connection(catalog, schema);
        } else {
            connection = this.connection(null, name);
        }
        for (String execSql : sqlList) {
            if (StringUtil.isBlank(execSql)) {
                continue;
            }
            Statement statement = connection.createStatement();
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
        } catch (Exception ex) {
            return null;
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
            return StringUtil.blankToDefault(metaData.getDatabaseProductName(), "Trino");
        } catch (Exception ex) {
            return "Trino";
        }
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version;
        try {
            DatabaseMetaData metaData = this.connection(null, null).getMetaData();
            version = StringUtil.blankToDefault(metaData.getDatabaseProductVersion(), "Trino");
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        this.putProperty("version", version);
        return version;
    }

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        // Trino 无外键检查开关
    }

    @Override
    public String connectName() {
        return this.shellConnect.getName();
    }
}
