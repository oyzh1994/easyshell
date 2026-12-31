package cn.oyzh.easyshell.tdengine;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineExecuteResult;
import cn.oyzh.easyshell.tdengine.generator.TdengineDdlUtil;
import cn.oyzh.easyshell.tdengine.generator.table.TdengineTableAlertSqlGenerator;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineDatabase;
import cn.oyzh.easyshell.tdengine.object.TdengineIndex;
import cn.oyzh.easyshell.tdengine.object.TdengineRecord;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineColumnUtil;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineDataUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.sql.DBBaseSqlParser;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.util.DBUtil;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TDengine 原生专用客户端。
 * <p>
 * 不经过通用 JDBC 兼容客户端：直接通过 taosAdapter WebSocket 驱动读取
 * {@code information_schema} 元数据并执行 TDengine SQL。
 * 作用域为数据库（无 schema 层级）；支持数据库、普通表/子表、超级表、标签索引与记录读写，
 * 不支持视图、触发器、外键、检查约束与序列。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineClient implements ShellBaseClient, DBClient {

    private final ShellConnect shellConnect;

    protected volatile ShellTdengineConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    public ShellTdengineClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.TDENGINE;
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

    private Connection serverConnection() throws Exception {
        Connection connection = this.getConnManager().connection();
        if (connection == null) {
            throw new ShellException("TDengine server connection is unavailable");
        }
        return connection;
    }

    private void executeServerSql(String sql) {
        try (Statement statement = this.serverConnection().createStatement()) {
            statement.execute(sql);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public synchronized ShellTdengineConnManager getConnManager() {
        ShellTdengineConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellTdengineHelper.connConfig(this.shellConnect));
            this.connManager = manager;
        }
        return manager;
    }

    protected ShellTdengineConnManager createConnManager() {
        return new ShellTdengineConnManager();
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
                throw new ShellException("TDengine connection is invalid");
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
            JulLog.warn("TDengine client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("TDengine client close error", ex);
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
        return ShellTdengineHelper.databaseName(this.shellConnect);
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
        return TdengineDdlUtil.quote(name);
    }

    private static String literal(Object value) {
        return ShellTdengineDataUtil.literal(value);
    }

    private String tableQualified(String database, String tableName) {
        return TdengineDdlUtil.qualified(this.databaseName(database), tableName);
    }

    private void checkWritable() {
        if (this.isReadonly()) {
            throw new ShellException("TDengine connection is read-only");
        }
    }

    private long queryCount(String database, String sql) {
        try {
            Connection connection = StringUtil.isBlank(database) ? this.serverConnection() : this.connection(database, null);
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 数据库 =====

    @Override
    public <T extends DBDatabase> List<T> selectDatabases() {
        List<T> databases = new ArrayList<>();
        String sql = "SELECT * FROM information_schema.ins_databases ORDER BY name";
        try (Statement statement = this.serverConnection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                TdengineDatabase database = new TdengineDatabase();
                String name = getString(rs, "name");
                database.setName(name);
                database.setCreateTime(getString(rs, "create_time"));
                database.setKeep(getString(rs, "keep"));
                database.setDuration(getString(rs, "duration"));
                database.setVgroups(getString(rs, "vgroups"));
                database.setReplica(getString(rs, "replica"));
                database.setPrecision(getString(rs, "precision"));
                database.setStatus(getString(rs, "status"));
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
    public TdengineDatabase database(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        for (DBDatabase database : this.selectDatabases()) {
            if (StringUtil.equals(database.getName(), name)) {
                return (TdengineDatabase) database;
            }
        }
        return null;
    }

    /**
     * 获取数据库排序规则（TDengine 无排序规则）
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
        List<TdengineColumn> columns = this.selectColumns(
                new DBColumnSelectParam(this.databaseName(table.getDbName()), null, table.getName()));
        for (DBColumn column : columns) {
            if (column.isPrimaryKey()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean existDatabase(String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        String sql = "SELECT count(*) FROM information_schema.ins_databases WHERE name = " + literal(name.trim());
        return this.queryCount(null, sql) > 0;
    }

    @Override
    public DBDatabase newDatabase() {
        return new TdengineDatabase();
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
        this.checkWritable();
        if (database == null || StringUtil.isBlank(database.getName())) {
            throw new IllegalArgumentException("TDengine database name is empty");
        }
        this.executeServerSql("CREATE DATABASE IF NOT EXISTS " + quote(database.getName().trim()));
    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        // TDengine 不支持数据库重命名，数据库参数变更不在当前模型内
        return false;
    }

    @Override
    public boolean dropDatabase(String database) {
        this.checkWritable();
        if (StringUtil.isBlank(database)) {
            throw new IllegalArgumentException("TDengine database name is empty");
        }
        String current = this.getConnManager().currentDatabase();
        this.executeServerSql("DROP DATABASE IF EXISTS " + quote(database));
        this.getConnManager().removeConnection(database);
        if (StringUtil.equalsIgnoreCase(current, database)) {
            this.getConnManager().clearCurrentScope();
        } else if (StringUtil.isNotBlank(current)) {
            this.getConnManager().recordScope(current, null);
        }
        return true;
    }

    // ===== 表 =====

    @Override
    public <T extends DBTable> T selectTable(DBTableSelectParam param) {
        List<T> tables = this.selectTables(param);
        if (CollectionUtil.isEmpty(tables)) {
            tables = this.selectStables(param);
        }
        if (CollectionUtil.isEmpty(tables)) {
            return null;
        }
        if (param != null && StringUtil.isNotBlank(param.getTableName())) {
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
        String sql = "SELECT table_name, type, stable_name, table_comment, columns FROM information_schema.ins_tables"
                + " WHERE db_name = " + literal(database)
                + " ORDER BY table_name";
        List<T> tables = new ArrayList<>();
        try (Statement statement = this.connection(database, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                TdengineTable table = this.readTable(rs, database, "table_name");
                if (param != null && StringUtil.isNotBlank(param.getTableName())
                        && !StringUtil.equalsIgnoreCase(param.getTableName(), table.getName())) {
                    continue;
                }
                tables.add((T) table);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        // 结果集关闭后再补取 DDL/字段，避免在遍历结果集期间复用同一连接执行查询
        for (T table : tables) {
            String definition = this.showCreateTable(table);
            if (StringUtil.isNotBlank(definition)) {
                table.setDefinition(TdengineDdlUtil.stripSemicolon(definition));
                table.setCreateDefinition(definition);
            }
            if (param != null && param.isFull()) {
                ((TdengineTable) table).setColumns(this.<TdengineColumn>selectColumns(
                        new DBColumnSelectParam(database, null, table.getName())));
            }
        }
        return tables;
    }

    /**
     * 查询超级表列表
     *
     * @param param 查询参数
     * @param <T>   类型
     * @return 超级表列表
     */
    public <T extends DBTable> List<T> selectStables(DBTableSelectParam param) {
        String database = this.databaseName(param == null ? null : param.getDbName());
        String sql = "SELECT stable_name, table_comment FROM information_schema.ins_stables"
                + " WHERE db_name = " + literal(database)
                + " ORDER BY stable_name";
        List<T> tables = new ArrayList<>();
        try (Statement statement = this.connection(database, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                TdengineTable table = new TdengineTable();
                table.setDbName(database);
                table.setName(getString(rs, "stable_name"));
                table.setType(TdengineTable.TYPE_STABLE);
                table.setComment(getString(rs, "table_comment"));
                if (param != null && StringUtil.isNotBlank(param.getTableName())
                        && !StringUtil.equalsIgnoreCase(param.getTableName(), table.getName())) {
                    continue;
                }
                tables.add((T) table);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        // 结果集关闭后再补取字段与 DDL，避免在遍历结果集期间复用同一连接执行查询
        for (T table : tables) {
            String definition = this.showCreateTable(table);
            if (StringUtil.isNotBlank(definition)) {
                table.setDefinition(TdengineDdlUtil.stripSemicolon(definition));
                table.setCreateDefinition(definition);
            }
            if (param != null && param.isFull()) {
                ((TdengineTable) table).setColumns(this.<TdengineColumn>selectColumns(
                        new DBColumnSelectParam(database, null, table.getName())));
            }
        }
        return tables;
    }

    private TdengineTable readTable(ResultSet rs, String database, String nameColumn) throws SQLException {
        TdengineTable table = new TdengineTable();
        table.setDbName(database);
        table.setName(getString(rs, nameColumn));
        table.setType(getString(rs, "type"));
        table.setStableName(getString(rs, "stable_name"));
        table.setComment(getString(rs, "table_comment"));
        return table;
    }

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        String database = this.databaseName(param.getDbName());
        String tableName = param.getTableName();
        List<T> columns = new ArrayList<>();
        String sql = "DESCRIBE " + TdengineDdlUtil.qualified(database, tableName);
        try (Statement statement = this.connection(database, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            int position = 1;
            while (rs.next()) {
                TdengineColumn column = new TdengineColumn();
                String name = rs.getString(1);
                String rawType = rs.getString(2);
                String length = null;
                String note = null;
                try {
                    length = rs.getString(3);
                } catch (Exception ignored) {
                }
                try {
                    note = rs.getString(4);
                } catch (Exception ignored) {
                }
                column.setDbName(database);
                column.setTableName(tableName);
                column.setName(name);
                int currentPosition = position++;
                column.setPosition(currentPosition);
                column.setType(ShellTdengineColumnUtil.normalizeType(rawType));
                String canonical = column.getType();
                if (parseInteger(length) != null && TdengineDdlUtil.supportsSize(canonical)) {
                    column.setSize(parseInteger(length));
                }
                boolean tag = StringUtil.isNotBlank(note) && note.trim().equalsIgnoreCase("TAG");
                // TDengine 首列必须是 TIMESTAMP 且隐式为主键，DESCRIBE 的 note 不返回主键标记
                boolean primaryKey = !tag && currentPosition == 1 && "TIMESTAMP".equals(canonical);
                column.setPrimaryKey(primaryKey);
                column.setTag(tag);
                column.setNullable(!primaryKey);
                columns.add((T) column);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return columns;
    }

    private static Integer parseInteger(String value) {
        if (StringUtil.isBlank(value)) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    @Override
    public String showCreateTable(DBTable table) {
        if (table == null) {
            return null;
        }
        String database = this.databaseName(table.getDbName());
        String qualified = TdengineDdlUtil.qualified(database, table.getName());
        boolean stable = table instanceof TdengineTable tdengineTable && tdengineTable.isStable();
        String definition = this.queryCreateDefinition(database, (stable ? "SHOW CREATE STABLE " : "SHOW CREATE TABLE ") + qualified);
        if (StringUtil.isBlank(definition) && !stable) {
            definition = this.queryCreateDefinition(database, "SHOW CREATE STABLE " + qualified);
        }
        if (StringUtil.isNotBlank(definition)) {
            return TdengineDdlUtil.stripSemicolon(definition) + ";";
        }
        List<TdengineColumn> columns = this.selectColumns(new DBColumnSelectParam(database, null, table.getName()));
        if (columns.isEmpty()) {
            return null;
        }
        TdengineTable model;
        if (table instanceof TdengineTable value) {
            model = value;
        } else {
            model = new TdengineTable(table.getName());
        }
        if (columns.stream().anyMatch(TdengineColumn::isTag)) {
            model.setType(TdengineTable.TYPE_STABLE);
        }
        return TdengineDdlUtil.tableDefinition(table.getName(), model, columns) + ";";
    }

    private String queryCreateDefinition(String database, String sql) {
        try (Statement statement = this.connection(database, null).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            if (rs.next()) {
                String definition = null;
                try {
                    definition = rs.getString("Create Table");
                } catch (Exception ignored) {
                }
                if (StringUtil.isBlank(definition)) {
                    try {
                        definition = rs.getString(2);
                    } catch (Exception ignored) {
                    }
                }
                return StringUtil.isBlank(definition) ? null : definition;
            }
        } catch (Exception ex) {
            JulLog.debug("Read TDengine table DDL failed: {}", ex.getMessage());
        }
        return null;
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("TDengine table create parameter is empty");
        }
        DBTable table = param.getTable();
        String database = this.databaseName(param.getDbName());
        String tableName = StringUtil.blankToDefault(param.tableName(), table.getName());
        TdengineTable tdengineTable = table instanceof TdengineTable value ? value : null;
        String definition = TdengineDdlUtil.createTableDefinition(tableName, tdengineTable, param.getColumns());
        if (param.hasIndex()) {
            TdengineDdlUtil.validateCreateIndexes(tdengineTable, param.getIndexes(), param.getColumns());
        }
        this.executeSqlSimple(database, null, definition);
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String indexSql = TdengineDdlUtil.addIndexDefinition(database, tableName, index);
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
            throw new ShellException("TDengine table alter parameter is empty");
        }
        String database = this.databaseName(param.getDbName());
        List<String> statements = DBTableAlertSqlGenerator.generateSql(param, TdengineTableAlertSqlGenerator.class);
        if (CollectionUtil.isEmpty(statements)) {
            return;
        }
        this.executeSqlList(database, null, statements);
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        if (param == null) {
            throw new ShellException("TDengine rename table parameter is empty");
        }
        String database = this.databaseName(param.getDbName());
        String sourceName = param.getName();
        String targetName = param.getNewName();
        if (StringUtil.isBlank(sourceName)) {
            throw new IllegalArgumentException("TDengine source table name is empty");
        }
        if (StringUtil.isBlank(targetName)) {
            throw new IllegalArgumentException("TDengine rename table name is empty");
        }
        if (StringUtil.equalsIgnoreCase(sourceName, targetName)) {
            return;
        }
        TdengineTable source = this.selectTable(this.tableParam(database, null, sourceName));
        if (source == null) {
            throw new IllegalArgumentException("TDengine table does not exist: " + sourceName);
        }
        List<TdengineCloneObject> createdObjects = new ArrayList<>();
        try {
            // TDengine 不支持原生表重命名，按业务层原地迁移：新建目标表/超级表并复制数据与索引，再删除源对象
            if (source.isStable()) {
                this.cloneStable(database, source, targetName, true, createdObjects);
            } else {
                this.cloneTableObject(database, source, targetName, true, createdObjects);
            }
        } catch (Exception ex) {
            this.dropCloneObjects(database, createdObjects);
            throw ex instanceof ShellException shellException ? shellException : new ShellException(ex);
        }
        try {
            String action = source.isStable() ? "DROP STABLE " : "DROP TABLE ";
            this.executeSqlSimple(database, null, action + TdengineDdlUtil.qualified(database, sourceName));
        } catch (Exception ex) {
            this.dropCloneObjects(database, createdObjects);
            throw ex instanceof ShellException shellException ? shellException : new ShellException(ex);
        }
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        if (param == null) {
            throw new ShellException("TDengine clone table parameter is empty");
        }
        String database = this.databaseName(param.getDbName());
        String sourceName = param.getName();
        String targetName = param.getNewName();
        if (StringUtil.isBlank(sourceName)) {
            throw new IllegalArgumentException("TDengine source table name is empty");
        }
        if (StringUtil.isBlank(targetName)) {
            throw new IllegalArgumentException("TDengine clone table name is empty");
        }
        TdengineTable source = this.selectTable(this.tableParam(database, null, sourceName));
        if (source == null) {
            throw new IllegalArgumentException("TDengine table does not exist: " + sourceName);
        }
        List<TdengineCloneObject> createdObjects = new ArrayList<>();
        try {
            if (source.isStable()) {
                this.cloneStable(database, source, targetName, param.isIncludeRecord(), createdObjects);
            } else {
                this.cloneTableObject(database, source, targetName, param.isIncludeRecord(), createdObjects);
            }
        } catch (Exception ex) {
            this.dropCloneObjects(database, createdObjects);
            throw ex instanceof ShellException shellException ? shellException : new ShellException(ex);
        }
        return targetName;
    }

    /**
     * 克隆普通表或子表：按原建表语句创建副本，并按需复制数据与索引。
     *
     * @param database      数据库
     * @param source        源表
     * @param targetName    目标表名
     * @param includeRecord 是否复制数据
     * @param createdObjects 已创建对象列表
     */
    private void cloneTableObject(String database, TdengineTable source, String targetName,
                                  boolean includeRecord, List<TdengineCloneObject> createdObjects) {
        String usingStable = source.isChild() ? source.getStableName() : null;
        String definition = this.cloneTableDefinition(database, source, targetName, usingStable);
        this.executeSqlSimple(database, null, definition);
        createdObjects.add(new TdengineCloneObject(targetName, TdengineCloneObject.KIND_TABLE));
        this.cloneIndexes(database, source.getName(), targetName, createdObjects);
        if (includeRecord) {
            this.copyTableRecords(database, source.getName(), targetName);
        }
    }

    /**
     * 克隆超级表：按原建表语句创建副本；包含数据时连同子表、标签值与数据一并复制。
     *
     * @param database       数据库
     * @param source         源超级表
     * @param targetName     目标超级表名
     * @param includeRecord  是否复制数据
     * @param createdObjects 已创建对象列表
     */
    private void cloneStable(String database, TdengineTable source, String targetName,
                             boolean includeRecord, List<TdengineCloneObject> createdObjects) {
        String definition = this.cloneTableDefinition(database, source, targetName, null);
        this.executeSqlSimple(database, null, definition);
        createdObjects.add(new TdengineCloneObject(targetName, TdengineCloneObject.KIND_STABLE));
        this.cloneIndexes(database, source.getName(), targetName, createdObjects);
        if (!includeRecord) {
            return;
        }
        List<TdengineTable> children = new ArrayList<>();
        for (TdengineTable table : this.<TdengineTable>selectTables(new DBTableSelectParam(database, null))) {
            if (StringUtil.equalsIgnoreCase(source.getName(), table.getStableName())) {
                children.add(table);
            }
        }
        for (TdengineTable child : children) {
            String childTargetName = ShellDdlHelper.cloneObjectName(targetName + "_" + child.getName(), "", this.getDialect());
            String childDefinition = this.cloneTableDefinition(database, child, childTargetName, targetName);
            this.executeSqlSimple(database, null, childDefinition);
            createdObjects.add(new TdengineCloneObject(childTargetName, TdengineCloneObject.KIND_TABLE));
            this.copyTableRecords(database, child.getName(), childTargetName);
        }
    }

    /**
     * 生成副本建表语句：只替换对象名与子表引用的超级表名，保留编码/压缩/注释/标签等原始定义。
     *
     * @param database         数据库
     * @param source           源表
     * @param targetName       目标表名
     * @param targetStableName 目标超级表名（子表克隆时使用）
     * @return 副本建表语句
     */
    private String cloneTableDefinition(String database, TdengineTable source, String targetName, String targetStableName) {
        String definition = this.showCreateTable(source);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("TDengine table definition is empty: " + source.getName());
        }
        String cloneDefinition = TdengineDdlUtil.replaceCreateObjectName(definition,
                TdengineDdlUtil.qualified(database, targetName));
        if (StringUtil.isNotBlank(targetStableName)) {
            cloneDefinition = TdengineDdlUtil.replaceUsingStableName(cloneDefinition,
                    TdengineDdlUtil.qualified(database, targetStableName));
        }
        return cloneDefinition;
    }

    /**
     * 复制表数据（跳过标签列，时间戳与普通字段按列名从源表写入目标表）。
     *
     * @param database    数据库
     * @param sourceName  源表名
     * @param targetName  目标表名
     */
    private void copyTableRecords(String database, String sourceName, String targetName) {
        List<TdengineColumn> columns = this.selectColumns(new DBColumnSelectParam(database, null, sourceName));
        List<String> names = new ArrayList<>();
        for (TdengineColumn column : columns) {
            if (column == null || column.isTag() || StringUtil.isBlank(column.getName())) {
                continue;
            }
            names.add(quote(column.getName()));
        }
        if (names.isEmpty()) {
            return;
        }
        String columnSql = String.join(", ", names);
        String sql = "INSERT INTO " + TdengineDdlUtil.qualified(database, targetName)
                + " (" + columnSql + ") SELECT " + columnSql
                + " FROM " + TdengineDdlUtil.qualified(database, sourceName);
        this.executeSqlSimple(database, null, sql);
    }

    /**
     * 复制表索引，索引名按方言长度限制重新生成。
     *
     * @param database       数据库
     * @param sourceName     源表名
     * @param targetName     目标表名
     * @param createdObjects 已创建对象列表
     */
    private void cloneIndexes(String database, String sourceName, String targetName, List<TdengineCloneObject> createdObjects) {
        DBIndexSelectParam param = new DBIndexSelectParam(database, null, null);
        param.setTableName(sourceName);
        List<TdengineIndex> indexes = this.selectIndexes(param);
        if (CollectionUtil.isEmpty(indexes)) {
            return;
        }
        DBIndexSelectParam targetParam = new DBIndexSelectParam(database, null, null);
        targetParam.setTableName(targetName);
        List<TdengineIndex> targetIndexes = this.selectIndexes(targetParam);
        for (TdengineIndex index : indexes) {
            if (index == null || StringUtil.isBlank(index.getName()) || CollectionUtil.isEmpty(index.getColumns())) {
                continue;
            }
            String columnName = index.getColumns().getFirst().getColumnName();
            if (StringUtil.isBlank(columnName)) {
                continue;
            }
            // TDengine 建超级表时会为第一个标签列自动建索引，目标列已有索引时跳过，避免重复创建报错
            if (hasIndexColumn(targetIndexes, columnName)) {
                continue;
            }
            String indexName = ShellDdlHelper.cloneObjectName(index.getName(), DBUtil.genCloneName(), this.getDialect());
            String sql = TdengineDdlUtil.addIndexDefinition(database, targetName,
                    TdengineDdlUtil.newIndex(indexName, columnName));
            if (StringUtil.isBlank(sql)) {
                continue;
            }
            this.executeSqlSimple(database, null, sql);
            createdObjects.add(new TdengineCloneObject(indexName, TdengineCloneObject.KIND_INDEX));
        }
    }

    private static boolean hasIndexColumn(List<TdengineIndex> indexes, String columnName) {
        if (CollectionUtil.isEmpty(indexes)) {
            return false;
        }
        for (TdengineIndex index : indexes) {
            if (index == null || CollectionUtil.isEmpty(index.getColumns())) {
                continue;
            }
            String existingColumn = index.getColumns().getFirst().getColumnName();
            if (StringUtil.equalsIgnoreCase(existingColumn, columnName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 回滚清理克隆过程中已创建的对象（按创建逆序执行）。
     *
     * @param database       数据库
     * @param createdObjects 已创建对象列表
     */
    private void dropCloneObjects(String database, List<TdengineCloneObject> createdObjects) {
        if (CollectionUtil.isEmpty(createdObjects)) {
            return;
        }
        for (int i = createdObjects.size() - 1; i >= 0; i--) {
            TdengineCloneObject object = createdObjects.get(i);
            try {
                String action;
                if (TdengineCloneObject.KIND_INDEX.equals(object.kind())) {
                    action = "DROP INDEX IF EXISTS ";
                } else if (TdengineCloneObject.KIND_STABLE.equals(object.kind())) {
                    action = "DROP STABLE IF EXISTS ";
                } else {
                    action = "DROP TABLE IF EXISTS ";
                }
                this.executeSqlSimple(database, null,
                        action + TdengineDdlUtil.qualified(database, object.name()));
            } catch (Exception ex) {
                JulLog.warn("Drop cloned TDengine object failed: {}", object.name(), ex);
            }
        }
    }

    /**
     * 克隆过程中创建的对象。
     *
     * @param name 对象名
     * @param kind 对象类型
     */
    private record TdengineCloneObject(String name, String kind) {

        private static final String KIND_TABLE = "TABLE";
        private static final String KIND_STABLE = "STABLE";
        private static final String KIND_INDEX = "INDEX";
    }

    @Override
    public void clearTable(DBTable object) {
        throw new ShellException("TDengine does not support clearing tables");
    }

    @Override
    public void truncateTable(DBTable object) {
        throw new ShellException("TDengine does not support truncating tables");
    }

    @Override
    public void dropTable(DBTable object) {
        this.dropTable(object, false);
    }

    @Override
    public void dropTableIfExists(DBTable object) {
        this.dropTable(object, true);
    }

    private void dropTable(DBTable object, boolean ifExists) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        String database = this.databaseName(object.getDbName());
        boolean stable = object instanceof TdengineTable tdengineTable && tdengineTable.isStable();
        String sql = "DROP " + (stable ? "STABLE " : "TABLE ") + (ifExists ? "IF EXISTS " : "")
                + TdengineDdlUtil.qualified(database, object.getName());
        this.executeSqlSimple(database, null, sql);
    }

    @Override
    public boolean existTable(DBTable object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return false;
        }
        String database = this.databaseName(object.getDbName());
        boolean stable = object instanceof TdengineTable tdengineTable && tdengineTable.isStable();
        String sql = "SELECT count(*) FROM information_schema." + (stable ? "ins_stables WHERE stable_name = " : "ins_tables WHERE table_name = ")
                + literal(object.getName()) + " AND db_name = " + literal(database);
        return this.queryCount(database, sql) > 0;
    }

    // ===== 索引 =====

    @Override
    public <T extends DBIndex> List<T> selectIndexes(DBIndexSelectParam param) {
        String database = this.databaseName(param == null ? null : param.getDbName());
        StringBuilder sql = new StringBuilder("SELECT index_name, table_name, column_name, index_type"
                + " FROM information_schema.ins_indexes WHERE db_name = ").append(literal(database));
        if (param != null && StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND table_name = ").append(literal(param.getTableName()));
        }
        sql.append(" ORDER BY index_name");
        List<T> indexes = new ArrayList<>();
        try (Statement statement = this.connection(database, null).createStatement();
             ResultSet rs = statement.executeQuery(sql.toString())) {
            while (rs.next()) {
                String name = getString(rs, "index_name");
                if (param != null && StringUtil.isNotBlank(param.getIndexName())
                        && !StringUtil.equalsIgnoreCase(name, param.getIndexName())) {
                    continue;
                }
                TdengineIndex index = new TdengineIndex(name);
                index.setDbName(database);
                index.setTableName(getString(rs, "table_name"));
                index.setIndexType(getString(rs, "index_type"));
                String columnName = getString(rs, "column_name");
                if (StringUtil.isNotBlank(columnName)) {
                    index.addColumn(columnName);
                }
                indexes.add((T) index);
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
        DBIndex target = object;
        if (target.getColumns() == null || target.getColumns().isEmpty()) {
            DBIndexSelectParam param = new DBIndexSelectParam(database, null, null);
            param.setTableName(target.getTableName());
            for (DBIndex item : this.<DBIndex>selectIndexes(param)) {
                if (StringUtil.equalsIgnoreCase(item.getName(), object.getName())) {
                    target = item;
                    break;
                }
            }
        }
        return TdengineDdlUtil.addIndexDefinition(database, target.getTableName(), target);
    }

    @Override
    public String showCreateIndex(DBIndex index) {
        String definition = this.selectIndexDefinition(index);
        return StringUtil.isBlank(definition) ? null : definition + ";";
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.dropIndex(index, false);
    }

    @Override
    public void dropIndexIfExists(DBIndex object) {
        this.dropIndex(object, true);
    }

    private void dropIndex(DBIndex index, boolean ifExists) {
        this.checkWritable();
        if (index == null || StringUtil.isBlank(index.getName())) {
            return;
        }
        String database = this.databaseName(index.getDbName());
        String sql = "DROP INDEX " + (ifExists ? "IF EXISTS " : "")
                + TdengineDdlUtil.qualified(database, index.getName());
        this.executeSqlSimple(database, null, sql);
    }

    @Override
    public boolean existIndex(DBIndex index) {
        if (index == null || StringUtil.isBlank(index.getName())) {
            return false;
        }
        String database = this.databaseName(index.getDbName());
        String sql = "SELECT count(*) FROM information_schema.ins_indexes WHERE index_name = "
                + literal(index.getName()) + " AND db_name = " + literal(database);
        return this.queryCount(database, sql) > 0;
    }

    @Override
    public void rebuildIndex(DBIndex index, String newName, String definition) {
        if (index == null || StringUtil.isBlank(newName)) {
            throw new ShellException("TDengine index definition is invalid");
        }
        List<String> newSqlList = this.parseDdlList(definition);
        if (CollectionUtil.isEmpty(newSqlList)) {
            throw new ShellException("Invalid index definition: " + index.getName());
        }
        String oldDefinition = this.selectIndexDefinition(index);
        String database = this.databaseName(index.getDbName());
        // TDengine 同一标签列仅允许一个索引：重建/改名都必须先删除旧索引再创建，
        // 创建失败时尝试按旧定义恢复，避免残留旧索引或丢失定义。
        this.dropIndex(index);
        try {
            this.executeIndexSql(database, null, newSqlList);
        } catch (Exception ex) {
            if (StringUtil.isNotBlank(oldDefinition)) {
                try {
                    this.executeIndexSql(database, null, this.parseDdlList(oldDefinition));
                } catch (Exception restoreEx) {
                    ex.addSuppressed(restoreEx);
                }
            }
            throw new ShellException("Create new index " + newName + " failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        this.executeSqlList(this.databaseName(database), null, sqlList);
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return false;
    }

    // ===== 记录 CRUD =====

    @Override
    public List<TdengineRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        String database = this.databaseName(param.getDbName());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.<TdengineColumn>selectColumns(
                    new DBColumnSelectParam(database, null, param.getTableName())));
            param.columns(columns);
        }
        String filter = this.buildCondition(param.getFilters());
        StringBuilder sql = new StringBuilder("SELECT * FROM ").append(this.tableQualified(database, param.getTableName()));
        if (StringUtil.isNotBlank(filter)) {
            sql.append(" WHERE ").append(filter);
        }
        String orderColumn = this.timestampColumn(columns);
        if (StringUtil.isNotBlank(orderColumn)) {
            sql.append(" ORDER BY ").append(quote(orderColumn));
        }
        long start = param.hasPageControl() && param.getStart() != null ? Math.max(0L, param.getStart()) : 0L;
        long limit = param.hasPageControl() && param.getLimit() != null ? param.getLimit() : -1L;
        if (limit >= 0) {
            sql.append(" LIMIT ").append(limit);
            if (start > 0) {
                sql.append(" OFFSET ").append(start);
            }
        }
        List<TdengineRecord> records = new ArrayList<>();
        try {
            String query = sql.toString();
            this.printSql(query);
            try (Statement statement = this.connection(database, null).createStatement();
                 ResultSet rs = statement.executeQuery(query)) {
                while (rs.next()) {
                    TdengineRecord record = new TdengineRecord(new DBColumns<>(columns), param.isReadonly());
                    this.fillRecord(record, rs, columns);
                    records.add(record);
                }
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private void fillRecord(TdengineRecord record, ResultSet rs, List<DBColumn> columns) throws SQLException {
        for (DBColumn column : columns) {
            Object value = null;
            Integer position = column.getPosition();
            try {
                if (position != null && position >= 1) {
                    value = rs.getObject(position);
                } else {
                    value = rs.getObject(column.getName());
                }
            } catch (Exception ex) {
                try {
                    value = rs.getObject(column.getName());
                } catch (Exception ignored) {
                }
            }
            record.putValue(column, ShellTdengineDataUtil.valueStandardization(column, value));
        }
    }

    @Override
    public TdengineRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        String database = this.databaseName(param.getDbName());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.<TdengineColumn>selectColumns(
                    new DBColumnSelectParam(database, null, param.getTableName())));
            param.columns(columns);
        }
        StringBuilder sql = new StringBuilder("SELECT * FROM ").append(this.tableQualified(database, param.getTableName())).append(" WHERE ");
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            Object keyValue = param.getPrimaryKey().data();
            keyValue = ShellTdengineDataUtil.valueStandardization(param.getPrimaryKey().getColumn(), keyValue);
            sql.append(quote(param.getPrimaryKey().getColumnName()))
                    .append(keyValue == null ? " IS NULL" : " = " + literal(keyValue));
        } else {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isBlank(filter)) {
                return null;
            }
            sql.append(filter);
        }
        sql.append(" LIMIT 1");
        try {
            String query = sql.toString();
            this.printSql(query);
            try (Statement statement = this.connection(database, null).createStatement();
                 ResultSet rs = statement.executeQuery(query)) {
                if (!rs.next()) {
                    return null;
                }
                TdengineRecord record = new TdengineRecord(new DBColumns<>(columns), param.isReadonly());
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
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM ")
                .append(this.tableQualified(database, param.getTableName()));
        String filter = this.buildCondition(param.getFilters());
        if (StringUtil.isNotBlank(filter)) {
            sql.append(" WHERE ").append(filter);
        }
        return this.queryCount(database, sql.toString());
    }

    private String buildCondition(List<? extends DBRecordFilter> filters) {
        if (CollectionUtil.isEmpty(filters)) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        String nextJoin = null;
        for (DBRecordFilter filter : filters) {
            Object condition;
            try {
                condition = filter.condition();
            } catch (Exception ex) {
                throw new ShellException(ex);
            }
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

    private record TdengineColumnValue(String column, Object value) {
    }

    private List<TdengineColumnValue> recordValues(DBRecordData recordData) {
        List<TdengineColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                DBColumn column = entry.getKey();
                if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                    continue;
                }
                values.add(new TdengineColumnValue(column.getName(),
                        ShellTdengineDataUtil.valueStandardization(column, entry.getValue())));
            }
        }
        return values;
    }

    private static boolean isTimestampColumn(DBColumn column) {
        if (column == null || StringUtil.isBlank(column.getType())) {
            return false;
        }
        return "TIMESTAMP".equalsIgnoreCase(ShellTdengineColumnUtil.normalizeType(column.getType()));
    }

    private static String timestampColumn(List<? extends DBColumn> columns) {
        if (columns == null) {
            return null;
        }
        for (DBColumn column : columns) {
            if (column != null && column.isPrimaryKey() && isTimestampColumn(column)) {
                return column.getName();
            }
        }
        for (DBColumn column : columns) {
            if (isTimestampColumn(column)) {
                return column.getName();
            }
        }
        return null;
    }

    private void deleteByTimestamp(String database, String tableName, String columnName, Object value) {
        if (StringUtil.isBlank(columnName) || value == null) {
            throw new ShellException("TDengine delete requires a timestamp condition");
        }
        String sql = "DELETE FROM " + this.tableQualified(database, tableName)
                + " WHERE " + quote(columnName) + " = " + literal(value);
        this.executeSqlSimple(database, null, sql);
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        List<TdengineColumnValue> values = this.recordValues(param.getRecord());
        if (values.isEmpty()) {
            return 0;
        }
        String database = this.databaseName(param.getDbName());
        StringBuilder sql = new StringBuilder("INSERT INTO ")
                .append(this.tableQualified(database, param.getTableName())).append(" (");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append(quote(values.get(i).column()));
        }
        sql.append(") VALUES (");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append(literal(values.get(i).value()));
        }
        sql.append(")");
        this.executeSqlSimple(database, null, sql.toString());
        return 1;
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        this.checkWritable();
        if (param == null) {
            return 0;
        }
        Map<String, DBColumn> columns = new LinkedHashMap<>();
        Map<String, Object> values = new LinkedHashMap<>();
        if (param.getRecord() != null) {
            for (Map.Entry<DBColumn, Object> entry : param.getRecord().entrySet()) {
                DBColumn column = entry.getKey();
                if (column == null || column.getName() == null) {
                    continue;
                }
                if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                    continue;
                }
                columns.put(column.getName(), column);
                values.put(column.getName(), ShellTdengineDataUtil.valueStandardization(column, entry.getValue()));
            }
        }
        if (param.getUpdateRecord() != null) {
            for (Map.Entry<DBColumn, Object> entry : param.getUpdateRecord().entrySet()) {
                DBColumn column = entry.getKey();
                if (column == null || column.getName() == null) {
                    continue;
                }
                if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                    continue;
                }
                columns.put(column.getName(), column);
                values.put(column.getName(), ShellTdengineDataUtil.valueStandardization(column, entry.getValue()));
            }
        }
        if (values.isEmpty()) {
            return 0;
        }
        DBColumn primaryColumn = param.getPrimaryKey() == null ? null : param.getPrimaryKey().getColumn();
        String timestampName = timestampColumn(new ArrayList<>(columns.values()));
        if (timestampName == null && isTimestampColumn(primaryColumn)) {
            timestampName = primaryColumn.getName();
            columns.putIfAbsent(timestampName, primaryColumn);
        }
        if (StringUtil.isBlank(timestampName)) {
            throw new ShellException("TDengine update requires a timestamp column");
        }
        Object originalTimestamp = null;
        if (isTimestampColumn(primaryColumn) && primaryColumn.getName().equals(timestampName)) {
            originalTimestamp = ShellTdengineDataUtil.valueStandardization(primaryColumn, param.getPrimaryKey().originalData());
            if (originalTimestamp == null) {
                originalTimestamp = ShellTdengineDataUtil.valueStandardization(primaryColumn, param.getPrimaryKey().data());
            }
        }
        if (originalTimestamp == null) {
            originalTimestamp = values.get(timestampName);
        }
        if (originalTimestamp != null && !values.containsKey(timestampName)) {
            values.put(timestampName, originalTimestamp);
        }
        Object updatedTimestamp = values.get(timestampName);
        if (updatedTimestamp == null) {
            values.put(timestampName, originalTimestamp);
            updatedTimestamp = originalTimestamp;
        }
        if (updatedTimestamp == null) {
            throw new ShellException("TDengine update requires a timestamp value");
        }
        String database = this.databaseName(param.getDbName());
        if (originalTimestamp != null && !String.valueOf(originalTimestamp).equals(String.valueOf(updatedTimestamp))) {
            this.deleteByTimestamp(database, param.getTableName(), timestampName, originalTimestamp);
        }
        StringBuilder sql = new StringBuilder("INSERT INTO ")
                .append(this.tableQualified(database, param.getTableName())).append(" (");
        int index = 0;
        for (String columnName : values.keySet()) {
            if (index++ > 0) {
                sql.append(", ");
            }
            sql.append(quote(columnName));
        }
        sql.append(") VALUES (");
        index = 0;
        for (Object value : values.values()) {
            if (index++ > 0) {
                sql.append(", ");
            }
            sql.append(literal(value));
        }
        sql.append(")");
        this.executeSqlSimple(database, null, sql.toString());
        return 1;
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        this.checkWritable();
        if (param == null) {
            return 0;
        }
        String timestampName = null;
        Object timestampValue = null;
        if (param.getPrimaryKey() != null && isTimestampColumn(param.getPrimaryKey().getColumn())) {
            timestampName = param.getPrimaryKey().getColumnName();
            DBColumn keyColumn = param.getPrimaryKey().getColumn();
            timestampValue = ShellTdengineDataUtil.valueStandardization(keyColumn, param.getPrimaryKey().originalData());
            if (timestampValue == null) {
                timestampValue = ShellTdengineDataUtil.valueStandardization(keyColumn, param.getPrimaryKey().data());
            }
        }
        if (timestampName == null && param.getRecord() != null) {
            for (Map.Entry<DBColumn, Object> entry : param.getRecord().entrySet()) {
                if (isTimestampColumn(entry.getKey())) {
                    timestampName = entry.getKey().getName();
                    timestampValue = ShellTdengineDataUtil.valueStandardization(entry.getKey(), entry.getValue());
                    break;
                }
            }
        }
        if (StringUtil.isBlank(timestampName) || timestampValue == null) {
            throw new ShellException("TDengine delete requires a timestamp condition");
        }
        String database = this.databaseName(param.getDbName());
        this.deleteByTimestamp(database, param.getTableName(), timestampName, timestampValue);
        return 1;
    }

    // ===== SQL 执行 =====

    @Override
    public ShellTdengineExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (DBQueryResult result : results.getResults()) {
            if (result instanceof ShellTdengineExecuteResult tdengineResult) {
                return tdengineResult;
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
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.TDENGINE)) {
                    DBQueryResults<ShellTdengineExecuteResult> results = new DBQueryResults<>();
                    results.setErrMsg("TDengine connection is read-only: " + item.trim());
                    return results;
                }
            }
        }
        this.printSql(sql);
        DBQueryResults<ShellTdengineExecuteResult> results = new DBQueryResults<>();
        String failedSql = null;
        try {
            Connection connection = this.connection(db, null);
            for (String item : sqlList) {
                if (StringUtil.isBlank(item)) {
                    continue;
                }
                String execSql = item.trim();
                failedSql = execSql;
                ShellTdengineExecuteResult result = new ShellTdengineExecuteResult();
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
    public DBQueryResults<ShellTdengineExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellTdengineExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String trimmed = statement.trim();
            String explain = trimmed.toUpperCase().startsWith("EXPLAIN")
                    ? trimmed : "EXPLAIN " + trimmed;
            DBQueryResults<? extends DBQueryResult> one = this.executeSql(dbName, schema, explain);
            if (one.getResults() != null) {
                for (DBQueryResult result : one.getResults()) {
                    result.setContent(statement);
                    if (result instanceof ShellTdengineExecuteResult tdengineResult) {
                        results.addResult(tdengineResult);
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
            Statement statement = this.connection(name, null).createStatement();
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
            DatabaseMetaData metaData = this.serverConnection().getMetaData();
            String product = metaData.getDatabaseProductName();
            return StringUtil.blankToDefault(product, "TDengine");
        } catch (Exception ex) {
            return "TDengine";
        }
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version;
        try (Statement statement = this.serverConnection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT server_version()")) {
            version = rs.next() ? rs.getString(1) : "TDengine";
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        this.putProperty("version", version);
        return version;
    }

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        // TDengine 无外键检查开关
    }

    @Override
    public String connectName() {
        return this.shellConnect.getName();
    }

    private static String getString(ResultSet resultSet, String column) {
        try {
            return resultSet.getString(column);
        } catch (Exception ignored) {
            return null;
        }
    }
}
