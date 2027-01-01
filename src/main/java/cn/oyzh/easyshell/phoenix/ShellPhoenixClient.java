package cn.oyzh.easyshell.phoenix;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.ReflectUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.easyshell.phoenix.generator.table.PhoenixTableAlertSqlGenerator;
import cn.oyzh.easyshell.phoenix.generator.table.PhoenixTableCreateSqlGenerator;
import cn.oyzh.easyshell.phoenix.generator.view.PhoenixViewCreateSqlGenerator;
import cn.oyzh.easyshell.phoenix.object.PhoenixCheck;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixIndex;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecord;
import cn.oyzh.easyshell.phoenix.object.PhoenixSchema;
import cn.oyzh.easyshell.phoenix.object.PhoenixSequence;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.phoenix.object.PhoenixView;
import cn.oyzh.easyshell.phoenix.object.PhoenixViewUpdateMapping;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixExecuteResult;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixDataUtil;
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
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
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
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.math.BigDecimal;
import java.math.BigInteger;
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
 * Phoenix 专用客户端。
 * <p>
 * 独立协议实现（不走通用 JDBC 兼容客户端）：通过 phoenix-queryserver-client 瘦客户端连接
 * Phoenix Query Server（Avatica 协议），单 catalog 多模式。元数据读取 {@code SYSTEM.CATALOG}、
 * {@code SYSTEM."SEQUENCE"} 系统表；DML 使用 {@code UPSERT INTO} 与 {@code DELETE}；
 * 索引通过 {@code CREATE INDEX}/{@code DROP INDEX} 独立维护；序列通过
 * {@code CREATE SEQUENCE}/{@code DROP SEQUENCE} 维护。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellPhoenixClient implements ShellBaseClient, DBClient {

    /**
     * 默认模式
     */
    public static final String DEFAULT_SCHEMA = ShellPhoenixHelper.DEFAULT_SCHEMA;

    /**
     * 目录名称
     */
    public static final String DEFAULT_DB_NAME = ShellPhoenixHelper.DEFAULT_DATABASE;

    /**
     * 索引设计语句（CREATE INDEX ... ON table USING ...）
     */
    private static final Pattern INDEX_DESIGN = Pattern.compile(
            "(?is)^CREATE\\s+INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?(\"(?:[^\"]|\"\")*\"|\\S+)\\s+ON\\s+((?:\"(?:[^\"]|\"\")*\"|\\S+)(?:\\.(?:\"(?:[^\"]|\"\")*\"|\\S+))?)\\s+"
                    + "(?:USING\\s+(FULLTEXT|PLAIN)\\s*)?\\((.*?)\\)\\s*(WITH\\s*\\(.*\\))?$");

    /**
     * Phoenix 服务端错误信息格式（ERROR 错误码 (SQLState): 描述）
     */
    private static final Pattern SERVER_ERROR = Pattern.compile("ERROR \\d+ \\([^)]+\\):");

    /**
     * 异常类名前缀（用于剥离服务端调用栈首行的包装异常类名）
     */
    private static final Pattern EXCEPTION_PREFIX = Pattern.compile("^(?:[A-Za-z_$][\\w.$]*(?:Exception|Error):\\s*)+");

    private final ShellConnect shellConnect;

    protected volatile ShellPhoenixConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    public ShellPhoenixClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    // ===== 连接与属性 =====

    @Override
    public DBDialect getDialect() {
        return DBDialect.PHOENIX;
    }

    @Override
    public Connection connection(String database, String schema) throws Exception {
        String scope = this.schemaName(database, schema);
        Connection connection = this.connection();
        if (connection == null) {
            throw new ShellException("Phoenix connection is unavailable");
        }
        boolean defaultSchema = PhoenixDdlUtil.isDefaultSchema(scope);
        String currentSchema = null;
        try {
            currentSchema = connection.getSchema();
        } catch (Exception ignored) {
        }
        if (defaultSchema) {
            // Phoenix 瘦客户端的 setSchema(null/"") 不会清理已设置的模式，切回默认模式时重建连接
            if (StringUtil.isNotBlank(currentSchema)) {
                this.getConnManager().removeServerConnection();
                connection = this.connection();
                if (connection == null) {
                    throw new ShellException("Phoenix connection is unavailable");
                }
            }
        } else if (!scope.equals(currentSchema)) {
            try {
                connection.setSchema(scope);
            } catch (Exception ex) {
                JulLog.debug("Switch Phoenix schema failed: {}", ex.getMessage());
            }
        }
        this.getConnManager().recordScope(this.currentCatalog(), scope);
        return connection;
    }

    @Override
    public synchronized ShellPhoenixConnManager getConnManager() {
        ShellPhoenixConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellPhoenixHelper.connConfig(this.shellConnect));
            this.connManager = manager;
        }
        return manager;
    }

    /**
     * 创建连接管理器。
     *
     * @return 连接管理器
     */
    protected ShellPhoenixConnManager createConnManager() {
        return new ShellPhoenixConnManager();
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
                throw new ShellException("Phoenix connection is invalid");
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
            JulLog.warn("Phoenix client start error", ex);
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("Phoenix client close error", ex);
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
        return PhoenixDdlUtil.qualified(this.schemaName(dbName, schema), tableName);
    }

    private static String quote(String name) {
        return PhoenixDdlUtil.quote(name);
    }

    private static String qualified(String schema, String name) {
        return PhoenixDdlUtil.qualified(schema, name);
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
        return new ShellException("Phoenix does not support " + operation);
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
     * 将用户输入或文件名推导的未限定对象名解析为当前模式中的实际对象名
     *
     * @param objectName 对象名称
     * @return 数据库中实际存储的名称；不存在时原样返回
     */
    public String canonicalObjectName(String objectName) {
        return this.canonicalObjectName(this.schema(), objectName);
    }

    /**
     * 在指定模式中解析对象规范名称，兼容未加引号标识符按大写匹配的场景
     *
     * @param dbName     模式名称
     * @param objectName 对象名称
     * @return 数据库中实际存储的名称；不存在时原样返回
     */
    public String canonicalObjectName(String dbName, String objectName) {
        if (StringUtil.isBlank(objectName)) {
            return objectName;
        }
        String schema = this.schemaName(dbName);
        String sql = "SELECT TABLE_NAME FROM SYSTEM.CATALOG WHERE " + schemaCondition("TABLE_SCHEM", schema)
                + " AND UPPER(TABLE_NAME) = ? AND COLUMN_NAME IS NULL AND TABLE_TYPE IN ('u', 'v')";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            int index = bindSchema(ps, 1, schema);
            ps.setString(index, objectName.trim().toUpperCase(Locale.ROOT));
            String candidate = null;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString(1);
                    if (objectName.equals(name)) {
                        return name;
                    }
                    if (candidate == null) {
                        candidate = name;
                    }
                }
            }
            return candidate == null ? objectName : candidate;
        } catch (Exception ignore) {
            return objectName;
        }
    }

    /**
     * 查询模式列表
     *
     * @return 处理结果
     */
    public List<PhoenixSchema> selectSchemas() {
        List<PhoenixSchema> schemas = new ArrayList<>();
        for (DBSchema schema : this.selectSchemas(this.currentCatalog())) {
            if (schema instanceof PhoenixSchema phoenixSchema) {
                schemas.add(phoenixSchema);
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
    public PhoenixSchema findSchema(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        for (PhoenixSchema schema : this.selectSchemas()) {
            if (StringUtil.equalsIgnoreCase(schema.getName(), name.trim())) {
                return schema;
            }
        }
        return null;
    }

    @Override
    public boolean existSchema(String database, String schema) {
        return this.findSchema(schema) != null;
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
        LinkedHashSet<String> names = new LinkedHashSet<>();
        names.add(DEFAULT_SCHEMA);
        String sql = "SELECT DISTINCT TABLE_SCHEM FROM SYSTEM.CATALOG WHERE TABLE_SCHEM IS NOT NULL ORDER BY TABLE_SCHEM";
        try (Statement statement = this.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                String name = rs.getString(1);
                if (StringUtil.isNotBlank(name) && !PhoenixDdlUtil.isSystemSchema(name)) {
                    names.add(name);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
        for (String name : names) {
            PhoenixSchema schema = new PhoenixSchema();
            schema.setDbName(this.currentCatalog());
            schema.setName(name);
            schemas.add((T) schema);
        }
        return schemas;
    }

    @Override
    public DBSchema newSchema() {
        return new PhoenixSchema();
    }

    @Override
    public boolean supportSchemaRename() {
        return false;
    }

    @Override
    public void createSchema(DBSchema schema) {
        this.checkWritable();
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            throw new IllegalArgumentException("Phoenix schema name is empty");
        }
        String name = schema.getName().trim().toUpperCase(Locale.ROOT);
        this.executeSqlSimple(null, DEFAULT_SCHEMA, "CREATE SCHEMA " + this.quote(name));
        schema.setName(name);
    }

    @Override
    public boolean dropSchema(String database, String schema) {
        this.checkWritable();
        if (StringUtil.isBlank(schema)) {
            throw new IllegalArgumentException("Phoenix schema name is empty");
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
        throw new ShellException("Phoenix does not support renaming schemas; create a new schema and migrate objects instead");
    }

    /**
     * 构造模式条件片段
     *
     * @param column 列名
     * @param schema 模式
     * @return 条件片段
     */
    private static String schemaCondition(String column, String schema) {
        return PhoenixDdlUtil.isDefaultSchema(schema) ? column + " IS NULL" : column + " = ?";
    }

    /**
     * 绑定模式参数
     *
     * @param statement 语句
     * @param index     参数下标
     * @param schema    模式
     * @return 下一个参数下标
     * @throws SQLException 异常
     */
    private static int bindSchema(PreparedStatement statement, int index, String schema) throws SQLException {
        if (!PhoenixDdlUtil.isDefaultSchema(schema)) {
            statement.setString(index++, schema);
        }
        return index;
    }

    /**
     * 构造建表 DDL
     *
     * @param schema  模式
     * @param name    表名
     * @param columns 字段
     * @param tail    表选项
     * @return DDL
     */
    private static String buildTableDefinition(String schema, String name, List<? extends DBColumn> columns, String tail) {
        String sql = PhoenixTableCreateSqlGenerator.createTable(schema, name, columns, null, null, tail);
        return PhoenixDdlUtil.stripSemicolon(sql) + ";";
    }

    /**
     * 读取单张表的元数据
     *
     * @param schema 模式
     * @param name   表名
     * @return 表对象，不存在返回 null
     */
    private PhoenixTable loadTableMeta(String schema, String name) {
        String sql = "SELECT TABLE_NAME, IMMUTABLE_ROWS, SALT_BUCKETS, DEFAULT_COLUMN_FAMILY, DISABLE_WAL, UPDATE_CACHE_FREQUENCY "
                + "FROM SYSTEM.CATALOG WHERE " + schemaCondition("TABLE_SCHEM", schema)
                + " AND TABLE_NAME = ? AND TABLE_TYPE = 'u' AND COLUMN_NAME IS NULL";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            int index = bindSchema(ps, 1, schema);
            ps.setString(index, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return this.readTableMeta(schema, rs);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
        return null;
    }

    /**
     * 从结果集读取表元数据
     *
     * @param schema 模式
     * @param rs     结果集
     * @return 表对象
     * @throws SQLException 异常
     */
    private PhoenixTable readTableMeta(String schema, ResultSet rs) throws SQLException {
        PhoenixTable table = new PhoenixTable();
        table.setDbName(this.currentCatalog());
        table.setSchema(schema);
        table.setName(rs.getString("TABLE_NAME"));
        Object immutable = rs.getObject("IMMUTABLE_ROWS");
        table.setImmutableRows(immutable == null ? null : immutable.toString().toLowerCase(Locale.ROOT));
        Object salt = rs.getObject("SALT_BUCKETS");
        table.setSaltBuckets(salt == null ? null : salt.toString());
        table.setDefaultColumnFamily(rs.getString("DEFAULT_COLUMN_FAMILY"));
        Object disableWal = rs.getObject("DISABLE_WAL");
        table.setDisableWal(disableWal == null ? null : disableWal.toString().toLowerCase(Locale.ROOT));
        Object cache = rs.getObject("UPDATE_CACHE_FREQUENCY");
        table.setUpdateCacheFrequency(cache == null ? null : cache.toString());
        return table;
    }

    /**
     * 读取表选项尾部
     *
     * @param schema 模式
     * @param name   表名
     * @return 尾部文本
     */
    private String loadTableTail(String schema, String name) {
        PhoenixTable table = this.loadTableMeta(schema, name);
        if (table == null) {
            return "";
        }
        return StringUtil.blankToDefault(table.tableOptionsTail(), "");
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
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        StringBuilder sql = new StringBuilder("SELECT TABLE_NAME, IMMUTABLE_ROWS, SALT_BUCKETS, DEFAULT_COLUMN_FAMILY, "
                + "DISABLE_WAL, UPDATE_CACHE_FREQUENCY FROM SYSTEM.CATALOG WHERE ")
                .append(schemaCondition("TABLE_SCHEM", schema))
                .append(" AND TABLE_TYPE = 'u' AND COLUMN_NAME IS NULL");
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND TABLE_NAME = ?");
        }
        sql.append(" ORDER BY TABLE_NAME");
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = bindSchema(ps, 1, schema);
            if (StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(index, param.getTableName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhoenixTable table = this.readTableMeta(schema, rs);
                    table.setDbName(dbName);
                    if (param.isFull()) {
                        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(dbName, schema, table.getName()));
                        table.setColumns(new DBColumns<>((List) columns));
                        String tail = StringUtil.blankToDefault(table.tableOptionsTail(), "");
                        table.setDefinition(buildTableDefinition(schema, table.getName(), columns, tail));
                        table.setDefinition(table.getDefinition());
                    }
                    tables.add((T) table);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
        return tables;
    }

    @Override
    public String showCreateTable(DBTable table) {
        if (table == null || StringUtil.isBlank(table.getName())) {
            return null;
        }
        String schema = this.schemaName(table.getDbName(), table.getSchema());
        PhoenixTable meta = this.loadTableMeta(schema, table.getName());
        if (meta == null) {
            return null;
        }
        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(table.getDbName(), schema, table.getName()));
        return buildTableDefinition(schema, table.getName(), columns, meta.tableOptionsTail());
    }

    @Override
    public String showCreateDdl(DBObjectParam param) {
        String type = param.getObjectType() == null ? "" : param.getObjectType().toUpperCase(Locale.ROOT);
        if (type.equals("TABLE")) {
            PhoenixTable table = new PhoenixTable();
            table.setDbName(param.getDbName());
            table.setSchema(param.getSchema());
            table.setName(param.getName());
            return this.showCreateTable(table);
        }
        if (type.equals("VIEW")) {
            PhoenixView view = new PhoenixView();
            view.setDbName(param.getDbName());
            view.setSchema(param.getSchema());
            view.setName(param.getName());
            return this.showCreateView(view);
        }
        if (type.equals("INDEX")) {
            DBIndexSelectParam indexParam = new DBIndexSelectParam(param.getDbName(), param.getSchema(), param.getName());
            List<DBIndex> indexes = this.selectIndexes(indexParam);
            for (DBIndex index : indexes) {
                if (StringUtil.equalsIgnoreCase(index.getName(), param.getName())) {
                    return this.showCreateIndex(index);
                }
            }
            return null;
        }
        if (type.equals("SEQUENCE")) {
            PhoenixSequence sequence = new PhoenixSequence();
            sequence.setDbName(param.getDbName());
            sequence.setSchema(param.getSchema());
            sequence.setName(param.getName());
            return this.showCreateSequence(sequence);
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
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        StringBuilder sql = new StringBuilder("SELECT TABLE_NAME, VIEW_STATEMENT FROM SYSTEM.CATALOG WHERE ")
                .append(schemaCondition("TABLE_SCHEM", schema))
                .append(" AND TABLE_TYPE = 'v' AND COLUMN_NAME IS NULL");
        if (StringUtil.isNotBlank(param.getViewName())) {
            sql.append(" AND TABLE_NAME = ?");
        }
        sql.append(" ORDER BY TABLE_NAME");
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = bindSchema(ps, 1, schema);
            if (StringUtil.isNotBlank(param.getViewName())) {
                ps.setString(index, param.getViewName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME");
                    String definition = StringUtil.blankToDefault(rs.getString("VIEW_STATEMENT"), "").trim();
                    String definitionSchema = schema;
                    if (StringUtil.isBlank(definition)) {
                        String[] base = this.resolveViewBase(schema, name);
                        if (base != null && StringUtil.isNotBlank(base[1])) {
                            definition = "SELECT * FROM " + PhoenixDdlUtil.qualified(base[0], base[1]);
                            definitionSchema = base[0];
                        } else {
                            definition = "";
                        }
                    }
                    PhoenixView view = new PhoenixView();
                    view.setDbName(dbName);
                    view.setSchema(schema);
                    view.setName(name);
                    view.setDefinition(definition);
                    view.setCreateDefinition(PhoenixViewCreateSqlGenerator.createViewPreview(schema, name, definition, definitionSchema));
                    view.setUpdatable(false);
                    if (param.isFull()) {
                        try {
                            List<PhoenixColumn> columns = this.selectColumns(new DBColumnSelectParam(dbName, schema, name));
                            DBColumns<PhoenixColumn> columnSet = new DBColumns<>(columns);
                            this.applyViewUpdateMapping(view, definition, columnSet);
                            view.setColumns(columnSet);
                        } catch (Exception ex) {
                            JulLog.warn("Load Phoenix view columns failed: {}", ex.getMessage());
                        }
                    }
                    views.add((T) view);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
        return views;
    }

    /**
     * 查询对象表类型（u=表、v=视图）
     *
     * @param schema  模式
     * @param name    对象名
     * @return 表类型，未找到返回 null
     */
    private String objectTableType(String schema, String name) {
        String sql = "SELECT TABLE_TYPE FROM SYSTEM.CATALOG WHERE " + schemaCondition("TABLE_SCHEM", schema)
                + " AND TABLE_NAME = ? AND COLUMN_NAME IS NULL AND TABLE_TYPE IN ('u', 'v')";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            int index = bindSchema(ps, 1, schema);
            ps.setString(index, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 查询视图基表（schema/table 数组）
     *
     * @param schema 视图模式
     * @param name   视图名
     * @return 基表数组 [schema, table]，未找到返回 null
     */
    private String[] resolveViewBase(String schema, String name) {
        String sql = "SELECT COLUMN_FAMILY FROM SYSTEM.CATALOG WHERE " + schemaCondition("TABLE_SCHEM", schema)
                + " AND TABLE_NAME = ? AND COLUMN_NAME IS NULL AND COLUMN_FAMILY IS NOT NULL";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            int index = bindSchema(ps, 1, schema);
            ps.setString(index, name);
            List<String[]> candidates = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String value = rs.getString(1);
                    if (StringUtil.isBlank(value) || "0".equals(value.trim())) {
                        continue;
                    }
                    String text = value.trim();
                    int dot = text.lastIndexOf(':');
                    if (dot < 0) {
                        dot = text.lastIndexOf('.');
                    }
                    if (dot > 0) {
                        String baseSchema = PhoenixDdlUtil.unquote(text.substring(0, dot).trim());
                        String baseTable = PhoenixDdlUtil.unquote(text.substring(dot + 1).trim());
                        candidates.add(new String[]{baseSchema, baseTable});
                    } else {
                        // 未限定模式名的基表位于默认模式，不能沿用视图所在模式
                        candidates.add(new String[]{DEFAULT_SCHEMA, PhoenixDdlUtil.unquote(text)});
                    }
                }
            }
            // 视图嵌套视图时链接列会同时保留直接基视图与底层物理表，优先取直接基视图
            for (String[] candidate : candidates) {
                if ("v".equals(this.objectTableType(candidate[0], candidate[1]))) {
                    return candidate;
                }
            }
            return candidates.isEmpty() ? null : candidates.getFirst();
        } catch (Exception ex) {
            JulLog.debug("Resolve Phoenix view base table failed: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 解析简单视图到基表的更新映射。
     * <p>
     * Phoenix 视图不支持直接执行 INSERT/UPDATE/DELETE，只有单个基表纯字段投影
     * 的简单视图可以映射到基表编辑；连接、聚合、去重、子查询、计算主键或跨模式
     * 引用的视图返回 null，记录页保持只读。
     *
     * @param dbName      库名
     * @param schema      模式
     * @param viewName    视图名
     * @param viewColumns 视图字段
     * @return 更新映射；非简单可更新视图返回 null
     */
    public PhoenixViewUpdateMapping viewUpdateMapping(String dbName, String schema, String viewName, DBColumns<?> viewColumns) {
        try {
            String resolvedSchema = this.schemaName(dbName, schema);
            String definition = this.selectViewDefinition(resolvedSchema, viewName);
            return this.resolveViewUpdateMapping(resolvedSchema, definition, viewColumns);
        } catch (Exception ex) {
            JulLog.debug("Resolve Phoenix view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    private String selectViewDefinition(String schema, String viewName) {
        if (StringUtil.isBlank(schema) || StringUtil.isBlank(viewName)) {
            return null;
        }
        DBViewSelectParam param = new DBViewSelectParam(null, schema, viewName);
        param.setFull(false);
        DBView view = this.selectView(param);
        return view == null ? null : view.getDefinition();
    }

    private void applyViewUpdateMapping(PhoenixView view, String definition, DBColumns<PhoenixColumn> columns) {
        try {
            PhoenixViewUpdateMapping mapping = this.resolveViewUpdateMapping(view.getSchema(), definition, columns);
            view.setUpdateMapping(mapping);
            if (mapping != null) {
                mapping.applyTo(columns);
            }
        } catch (Exception ex) {
            view.setUpdateMapping(null);
            JulLog.debug("Resolve Phoenix view update mapping failed: {}", ex.getMessage());
        }
    }

    private PhoenixViewUpdateMapping resolveViewUpdateMapping(String schema, String definition, DBColumns<?> viewColumns) {
        if (StringUtil.isBlank(schema) || StringUtil.isBlank(definition) || CollectionUtil.isEmpty(viewColumns)) {
            return null;
        }
        PhoenixSqlUtil.ViewQuery query = PhoenixSqlUtil.parseSimpleView(definition);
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
        List<PhoenixColumn> sourceColumns = this.selectColumns(new DBColumnSelectParam(null, schema, query.table()));
        if (CollectionUtil.isEmpty(sourceColumns)) {
            return null;
        }
        List<PhoenixColumn> primaryKeys = sourceColumns.stream()
                .filter(DBColumn::isPrimaryKey)
                .toList();
        // 当前记录编辑器按单主键定位，复合主键视图保持只读以避免误更新多行。
        if (primaryKeys.size() != 1 || primaryKeys.get(0).isGenerated()) {
            return null;
        }
        Map<String, String> mappings = new LinkedHashMap<>();
        Map<String, String> virtualColumns = new LinkedHashMap<>();
        List<String> expressions = query.projections();
        if (expressions.size() == 1 && PhoenixSqlUtil.isWildcardProjection(expressions.get(0))) {
            if (sourceColumns.size() != viewColumns.size()) {
                return null;
            }
            for (int i = 0; i < sourceColumns.size(); i++) {
                DBColumn viewColumn = viewColumns.get(i);
                PhoenixColumn sourceColumn = sourceColumns.get(i);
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
                String sourceName = PhoenixSqlUtil.projectionSourceColumn(expression);
                PhoenixColumn sourceColumn = findColumn(sourceColumns, sourceName);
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
        return new PhoenixViewUpdateMapping(query.table(), mappings, virtualColumns, primaryKeys.get(0).getName());
    }

    private boolean isBaseTable(String schema, String table) {
        return "u".equalsIgnoreCase(this.objectTableType(schema, table));
    }

    private static PhoenixColumn findColumn(List<PhoenixColumn> columns, String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return columns.stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), name))
                .findFirst()
                .orElse(null);
    }

    private static boolean containsKeyIgnoreCase(Map<String, ?> values, String key) {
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
            definition = this.selectViewDefinition(schema, view.getName());
        }
        if (StringUtil.isBlank(definition)) {
            return null;
        }
        String definitionSchema = this.viewDefinitionSchema(schema, view.getName());
        return PhoenixViewCreateSqlGenerator.createViewPreview(schema, view.getName(), definition, definitionSchema);
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        DBView view = param.getView();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String sql = PhoenixViewCreateSqlGenerator.createView(schema, view.getName(), view.getDefinition());
        this.executeSqlSimple(null, schema, sql);
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        DBView view = param.getView();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String oldName = StringUtil.blankToDefault(view.originalName(), view.getName());
        String oldDefinition = this.selectViewDefinition(schema, oldName);
        String definitionSchema = this.viewDefinitionSchema(schema, oldName);
        this.executeSqlSimple(null, schema, "DROP VIEW " + PhoenixDdlUtil.qualified(schema, oldName));
        try {
            String sql = PhoenixViewCreateSqlGenerator.createView(schema, view.getName(), view.getDefinition(), definitionSchema);
            this.executeSqlSimple(null, definitionSchema, sql);
        } catch (Exception ex) {
            if (StringUtil.isNotBlank(oldDefinition)) {
                try {
                    String restore = PhoenixViewCreateSqlGenerator.createView(schema, oldName, oldDefinition, definitionSchema);
                    this.executeSqlSimple(null, definitionSchema, restore);
                } catch (Exception ignored) {
                }
            }
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String definition = this.selectViewDefinition(schema, param.getName());
        if (StringUtil.isBlank(definition)) {
            throw this.viewDefinitionMissing(schema, param.getName());
        }
        String definitionSchema = this.viewDefinitionSchema(schema, param.getName());
        String sql = PhoenixViewCreateSqlGenerator.createView(schema, param.getNewName(), definition, definitionSchema);
        this.executeSqlSimple(null, definitionSchema, sql);
        try {
            this.executeSqlSimple(null, schema, "DROP VIEW " + PhoenixDdlUtil.qualified(schema, param.getName()));
        } catch (Exception ex) {
            try {
                this.executeSqlSimple(null, schema, "DROP VIEW " + PhoenixDdlUtil.qualified(schema, param.getNewName()));
            } catch (Exception ignored) {
            }
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String definition = this.selectViewDefinition(schema, param.getName());
        if (StringUtil.isBlank(definition)) {
            throw this.viewDefinitionMissing(schema, param.getName());
        }
        String definitionSchema = this.viewDefinitionSchema(schema, param.getName());
        String sql = PhoenixViewCreateSqlGenerator.createView(schema, param.getNewName(), definition, definitionSchema);
        this.executeSqlSimple(null, definitionSchema, sql);
    }

    /**
     * 解析视图定义中未限定表引用的模式
     * <p>
     * 基表位于默认模式时，视图定义中的未限定表引用必须在默认模式上下文执行与解析，
     * 不能套用视图自身所在模式，否则会解析成不存在的「视图模式.基表」。
     *
     * @param schema   视图所属模式
     * @param viewName 视图名称
     * @return 定义解析模式
     */
    private String viewDefinitionSchema(String schema, String viewName) {
        String[] base = this.resolveViewBase(schema, viewName);
        if (base != null && PhoenixDdlUtil.isDefaultSchema(base[0])) {
            return DEFAULT_SCHEMA;
        }
        return schema;
    }

    /**
     * 构造视图定义缺失异常（区分视图已不存在与定义无法解析）
     *
     * @param schema 模式
     * @param name   视图名称
     * @return 异常
     */
    private ShellException viewDefinitionMissing(String schema, String name) {
        String type = this.objectTableType(schema, name);
        String displayName = PhoenixDdlUtil.qualified(schema, name);
        if ("v".equals(type)) {
            return new ShellException("Phoenix view definition is unavailable: " + displayName);
        }
        return new ShellException("Phoenix view does not exist: " + displayName + " (refresh the view list and try again)");
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        String schema = this.schemaName(view.getDbName(), view.getSchema());
        this.executeSqlSimple(null, schema, "DROP VIEW " + PhoenixDdlUtil.qualified(schema, view.getName()));
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DROP VIEW IF EXISTS " + PhoenixDdlUtil.qualified(schema, object.getName()));
    }

    // ===== 列元数据 =====

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        String schema = this.scopeSchema(param);
        String objectName = param.getTableName();
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        if (StringUtil.isBlank(objectName)) {
            return new ArrayList<>();
        }
        String columnSchema = schema;
        String columnTable = objectName;
        String tableType = this.objectTableType(schema, objectName);
        if ("v".equalsIgnoreCase(tableType)) {
            String[] base = this.resolveViewBase(schema, objectName);
            if (base != null && StringUtil.isNotBlank(base[1])) {
                columnSchema = base[0];
                columnTable = base[1];
            }
        }
        String sql = "SELECT COLUMN_NAME, COLUMN_FAMILY, DATA_TYPE, TYPE_NAME, COLUMN_SIZE, DECIMAL_DIGITS, "
                + "NULLABLE, ORDINAL_POSITION, KEY_SEQ, COLUMN_DEF, PK_NAME FROM SYSTEM.CATALOG WHERE "
                + schemaCondition("TABLE_SCHEM", columnSchema)
                + " AND TABLE_NAME = ? AND COLUMN_NAME IS NOT NULL ORDER BY ORDINAL_POSITION, COLUMN_NAME";
        List<T> columns = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            int index = bindSchema(ps, 1, columnSchema);
            ps.setString(index, columnTable);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhoenixColumn column = new PhoenixColumn();
                    String name = rs.getString("COLUMN_NAME");
                    column.setDbName(dbName);
                    column.setSchema(schema);
                    column.setTableName(objectName);
                    column.setName(name);
                    Integer position = getInt(rs, "ORDINAL_POSITION");
                    column.setPosition(position == null ? columns.size() + 1 : position);
                    Integer dataType = getInt(rs, "DATA_TYPE");
                    String typeName = rs.getString("TYPE_NAME");
                    Integer size = getInt(rs, "COLUMN_SIZE");
                    Integer digits = getInt(rs, "DECIMAL_DIGITS");
                    String displayType = PhoenixDdlUtil.displayType(dataType, typeName, size,
                            "DECIMAL".equalsIgnoreCase(typeName) || "NUMERIC".equalsIgnoreCase(typeName) ? size : null,
                            digits);
                    column.setType(displayType);
                    if (size != null && size > 0 && (displayType.startsWith("VARCHAR") || displayType.startsWith("CHAR")
                            || displayType.startsWith("BINARY") || displayType.startsWith("VARBINARY"))) {
                        column.setSize(size);
                    }
                    if (digits != null && (displayType.startsWith("DECIMAL") || displayType.startsWith("NUMERIC"))) {
                        column.setDigits(digits);
                        if (size != null) {
                            column.setSize(size);
                        }
                    }
                    Integer nullable = getInt(rs, "NULLABLE");
                    column.setNullable(nullable == null || nullable != 0);
                    Integer keySeq = getInt(rs, "KEY_SEQ");
                    column.setPrimaryKey(keySeq != null);
                    column.setDefaultValue(rs.getString("COLUMN_DEF"));
                    column.setGenerated(false);
                    column.setAutoIncrement(false);
                    columns.add((T) column);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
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
        String table = object.getName();
        String tableType = this.objectTableType(schema, table);
        if ("v".equalsIgnoreCase(tableType)) {
            String[] base = this.resolveViewBase(schema, table);
            if (base != null && StringUtil.isNotBlank(base[1])) {
                List<String> keys = this.selectTablePrimaryKeys(base[0], base[1]);
                if (!keys.isEmpty()) {
                    return keys;
                }
            }
        }
        return this.selectTablePrimaryKeys(schema, table);
    }

    /**
     * 查询表主键列
     *
     * @param schema 模式
     * @param table  表名
     * @return 主键列表
     */
    private List<String> selectTablePrimaryKeys(String schema, String table) {
        String sql = "SELECT COLUMN_NAME FROM SYSTEM.CATALOG WHERE " + schemaCondition("TABLE_SCHEM", schema)
                + " AND TABLE_NAME = ? AND COLUMN_NAME IS NOT NULL AND KEY_SEQ IS NOT NULL ORDER BY KEY_SEQ";
        List<String> keys = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            int index = bindSchema(ps, 1, schema);
            ps.setString(index, table);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    keys.add(rs.getString(1));
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read Phoenix primary keys failed: {}", ex.getMessage());
        }
        return keys;
    }

    @Override
    public <T extends DBIndex> List<T> selectIndexes(DBIndexSelectParam param) {
        String schema = this.scopeSchema(param);
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        StringBuilder sql = new StringBuilder("SELECT TABLE_NAME, DATA_TABLE_NAME, INDEX_TYPE, INDEX_STATE "
                + "FROM SYSTEM.CATALOG WHERE " + schemaCondition("TABLE_SCHEM", schema)
                + " AND TABLE_TYPE = 'i' AND DATA_TABLE_NAME IS NOT NULL AND INDEX_TYPE IS NOT NULL");
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND DATA_TABLE_NAME = ?");
        }
        if (StringUtil.isNotBlank(param.getIndexName())) {
            sql.append(" AND TABLE_NAME = ?");
        }
        sql.append(" ORDER BY TABLE_NAME");
        List<T> indexes = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = bindSchema(ps, 1, schema);
            if (StringUtil.isNotBlank(param.getTableName())) {
                ps.setString(index++, param.getTableName());
            }
            if (StringUtil.isNotBlank(param.getIndexName())) {
                ps.setString(index, param.getIndexName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String indexName = rs.getString("TABLE_NAME");
                    String tableName = rs.getString("DATA_TABLE_NAME");
                    Integer indexType = getInt(rs, "INDEX_TYPE");
                    String state = rs.getString("INDEX_STATE");
                    PhoenixIndex idx = new PhoenixIndex(indexName);
                    idx.setDbName(dbName);
                    idx.setSchema(schema);
                    idx.setTableName(tableName);
                    idx.setType(DBIndex.TYPE_NORMAL);
                    idx.setUnique(false);
                    idx.setIndexState(state);
                    idx.setDataTableName(tableName);
                    boolean local = indexType != null && indexType == 2;
                    boolean async = state != null && state.equalsIgnoreCase("b");
                    String method = (local ? "LOCAL" : "GLOBAL") + (async ? " ASYNC" : "");
                    idx.setMethod(method);
                    List<DBIndexColumn> keyColumns = new ArrayList<>();
                    List<String> includeColumns = new ArrayList<>();
                    List<String> rawColumns = this.selectIndexColumns(schema, indexName);
                    for (String raw : rawColumns) {
                        if (raw.startsWith(":") || raw.equalsIgnoreCase("_INDEX_ID")) {
                            continue;
                        }
                        boolean include = raw.startsWith("0:");
                        String columnName = include ? raw.substring(2) : raw;
                        if (StringUtil.isBlank(columnName)) {
                            continue;
                        }
                        if (include) {
                            includeColumns.add(columnName);
                        } else {
                            keyColumns.add(new DBIndexColumn(columnName));
                        }
                    }
                    idx.setColumns(keyColumns);
                    idx.setIncludeColumns(includeColumns.isEmpty() ? null : includeColumns);
                    idx.setWhere(null);
                    idx.setDefinition(PhoenixDdlUtil.indexStatement(idx, schema, tableName));
                    indexes.add((T) idx);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
        return indexes;
    }

    /**
     * 查询索引列名列表（含前缀）
     *
     * @param schema    模式
     * @param indexName 索引名
     * @return 原始列名列表
     */
    private List<String> selectIndexColumns(String schema, String indexName) {
        List<String> columns = new ArrayList<>();
        String sql = "SELECT COLUMN_NAME, COLUMN_FAMILY FROM SYSTEM.CATALOG WHERE " + schemaCondition("TABLE_SCHEM", schema)
                + " AND TABLE_NAME = ? AND COLUMN_NAME IS NOT NULL ORDER BY ORDINAL_POSITION, COLUMN_NAME";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            int index = bindSchema(ps, 1, schema);
            ps.setString(index, indexName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String rawName = rs.getString("COLUMN_NAME");
                    if (StringUtil.isBlank(rawName)) {
                        continue;
                    }
                    String family = rs.getString("COLUMN_FAMILY");
                    if (!rawName.startsWith(":")) {
                        if (rawName.startsWith("0:")) {
                            String column = PhoenixDdlUtil.unquote(rawName.substring(2).trim());
                            if ("0".equals(family)) {
                                columns.add("0:" + column);
                            } else {
                                columns.add(column);
                            }
                        } else if (!rawName.equalsIgnoreCase("_INDEX_ID")) {
                            columns.add(PhoenixDdlUtil.unquote(rawName));
                        }
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read Phoenix index columns failed: {}", ex.getMessage());
        }
        return columns;
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return null;
        }
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        String table = object.getTableName();
        DBIndex source = object;
        if (StringUtil.isBlank(table) || CollectionUtil.isEmpty(object.getColumns())) {
            DBIndexSelectParam param = new DBIndexSelectParam(object.getDbName(), schema, object.getName());
            for (DBIndex found : this.<DBIndex>selectIndexes(param)) {
                if (StringUtil.equalsIgnoreCase(found.getName(), object.getName())) {
                    source = found;
                    table = found.getTableName();
                    break;
                }
            }
        }
        if (StringUtil.isBlank(table)) {
            return null;
        }
        if (StringUtil.isNotBlank(object.getDefinition()) && source == object
                && StringUtil.isNotBlank(table) && CollectionUtil.isNotEmpty(object.getColumns())) {
            // 优先使用元数据重新生成的规范语句
        }
        PhoenixIndex index = new PhoenixIndex(source.getName());
        index.setDbName(object.getDbName());
        index.setSchema(schema);
        index.setTableName(table);
        index.setMethod(source.getMethod());
        index.setColumns(source.getColumns());
        index.setWhere(source.getWhere());
        if (source instanceof PhoenixIndex phoenixIndex) {
            index.setIncludeColumns(phoenixIndex.getIncludeColumns());
            index.setIndexState(phoenixIndex.getIndexState());
        }
        return PhoenixDdlUtil.indexStatement(index, schema, table);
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

    /**
     * 生成 CREATE INDEX 语句
     *
     * @param name      索引名
     * @param schema    模式
     * @param table     表名
     * @param statement 解析结果
     * @return SQL
     */
    private static String createIndexSql(String name, String schema, String table, PhoenixDdlUtil.IndexStatement statement) {
        PhoenixIndex index = new PhoenixIndex(name);
        index.setTableName(table);
        index.setMethod(statement.method());
        index.setColumns(statement.columns().stream().map(DBIndexColumn::new).collect(Collectors.toList()));
        index.setIncludeColumns(statement.includeColumns() == null || statement.includeColumns().isEmpty()
                ? null : statement.includeColumns());
        index.setWhere(statement.where());
        return PhoenixDdlUtil.indexStatement(index, schema, table);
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
            PhoenixDdlUtil.IndexStatement statement = PhoenixDdlUtil.parseIndexStatement(sql);
            if (statement == null) {
                throw new ShellException("Invalid Phoenix index definition, expected: CREATE [LOCAL] INDEX \"name\" ON \"schema\".\"table\" (\"column\") [INCLUDE (...)] [ASYNC] [WHERE ...]: " + sql.trim());
            }
            String targetSchema = StringUtil.blankToDefault(statement.schema(), defaultSchema);
            String createSql = createIndexSql(statement.name(), targetSchema, statement.table(), statement);
            this.executeSqlSimple(database, targetSchema, createSql);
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
            DBIndexSelectParam param = new DBIndexSelectParam(index.getDbName(), schema, index.getName());
            for (DBIndex found : this.<DBIndex>selectIndexes(param)) {
                if (StringUtil.equalsIgnoreCase(found.getName(), index.getName())) {
                    table = found.getTableName();
                    break;
                }
            }
        }
        if (StringUtil.isBlank(table)) {
            throw new ShellException("Phoenix index table is unknown: " + index.getName());
        }
        this.executeSqlSimple(index.getDbName(), schema, "DROP INDEX " + this.quote(index.getName())
                + " ON " + PhoenixDdlUtil.qualified(schema, table));
    }

    @Override
    public void rebuildIndex(DBIndex index, String newName, String definition) {
        this.checkWritable();
        String schema = this.schemaName(index.getDbName(), index.getSchema());
        String table = index.getTableName();
        PhoenixDdlUtil.IndexStatement statement = PhoenixDdlUtil.parseIndexStatement(definition);
        String targetName = StringUtil.isNotBlank(newName) ? newName : (statement != null ? statement.name() : index.getName());
        if (statement != null) {
            schema = StringUtil.blankToDefault(statement.schema(), schema);
            table = StringUtil.blankToDefault(statement.table(), table);
        } else {
            PhoenixIndex updated = new PhoenixIndex(targetName);
            updated.setTableName(table);
            updated.setMethod(index.getMethod());
            updated.setColumns(index.getColumns());
            updated.setWhere(index.getWhere());
            if (index instanceof PhoenixIndex phoenixIndex) {
                updated.setIncludeColumns(phoenixIndex.getIncludeColumns());
            }
            String generated = PhoenixDdlUtil.indexStatement(updated, schema, table);
            statement = PhoenixDdlUtil.parseIndexStatement(generated);
        }
        if (statement == null) {
            throw new ShellException("Invalid Phoenix index definition: " + definition);
        }
        if (StringUtil.isBlank(table)) {
            DBIndexSelectParam param = new DBIndexSelectParam(index.getDbName(), schema, index.getName());
            for (DBIndex found : this.<DBIndex>selectIndexes(param)) {
                if (StringUtil.equalsIgnoreCase(found.getName(), index.getName())) {
                    table = found.getTableName();
                    break;
                }
            }
        }
        if (StringUtil.isBlank(table)) {
            throw new ShellException("Phoenix index table is unknown: " + index.getName());
        }
        String oldSql = this.selectIndexDefinition(index);
        String oldTable = table;
        this.executeSqlSimple(index.getDbName(), schema, "DROP INDEX " + this.quote(index.getName())
                + " ON " + PhoenixDdlUtil.qualified(schema, oldTable));
        try {
            String createSql = createIndexSql(targetName, schema, table, statement);
            this.executeSqlSimple(index.getDbName(), schema, createSql);
        } catch (Exception ex) {
            if (StringUtil.isNotBlank(oldSql)) {
                try {
                    this.executeSqlSimple(index.getDbName(), schema, oldSql);
                } catch (Exception ignored) {
                }
            }
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    @Override
    public <T extends DBCheck> List<T> selectChecks(DBCheckSelectParam param) {
        return new ArrayList<>();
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
        String tail = param.getTable() instanceof PhoenixTable table ? table.tableOptionsTail() : null;
        String sql = PhoenixTableCreateSqlGenerator.createTable(schema, param.tableName(), param.getColumns(), null, null, tail);
        StringBuilder script = new StringBuilder(sql).append(';');
        if (param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String indexSql = PhoenixDdlUtil.indexStatement(index, schema, param.tableName());
                if (StringUtil.isNotBlank(indexSql)) {
                    script.append("\n").append(indexSql);
                }
            }
        }
        this.executeSqlSimple(null, schema, script.toString());
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String sql = PhoenixTableAlertSqlGenerator.generateSqlSingle(param, PhoenixTableAlertSqlGenerator.class);
        if (StringUtil.isBlank(sql)) {
            return;
        }
        this.executeSqlSimple(null, schema, sql);
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        if (param == null) {
            throw new ShellException("Phoenix rename table parameter is empty");
        }
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String sourceName = param.getName();
        String targetName = param.getNewName();
        if (StringUtil.isBlank(sourceName)) {
            throw new IllegalArgumentException("Phoenix source table name is empty");
        }
        if (StringUtil.isBlank(targetName)) {
            throw new IllegalArgumentException("Phoenix rename table name is empty");
        }
        if (StringUtil.equalsIgnoreCase(sourceName, targetName)) {
            return;
        }
        PhoenixTable meta = this.loadTableMeta(schema, sourceName);
        if (meta == null) {
            throw new ShellException("Phoenix table does not exist: " + sourceName);
        }
        if (this.loadTableMeta(schema, targetName) != null || StringUtil.isNotBlank(this.objectTableType(schema, targetName))) {
            throw new ShellException("Phoenix object already exists: " + targetName);
        }
        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, sourceName));
        if (CollectionUtil.isEmpty(columns)) {
            throw new ShellException("Phoenix table columns are empty: " + sourceName);
        }
        DBIndexSelectParam indexParam = new DBIndexSelectParam(param.getDbName(), schema, null);
        indexParam.setTableName(sourceName);
        List<PhoenixIndex> movedIndexes = new ArrayList<>();
        for (PhoenixIndex index : this.<PhoenixIndex>selectIndexes(indexParam)) {
            if (index == null || StringUtil.isBlank(index.getName())) {
                continue;
            }
            if (StringUtil.isBlank(PhoenixDdlUtil.indexStatement(index, schema, targetName))) {
                continue;
            }
            movedIndexes.add(index);
        }
        List<PhoenixView> dependentViews = this.dependentViews(param.getDbName(), schema, sourceName, targetName);
        boolean targetCreated = false;
        boolean sourceDropped = false;
        List<PhoenixIndex> droppedIndexes = new ArrayList<>();
        List<PhoenixIndex> createdIndexes = new ArrayList<>();
        List<PhoenixView> droppedViews = new ArrayList<>();
        try {
            // Phoenix 不支持原生表重命名，按业务层重建表：新建目标表并复制数据、迁移索引与视图，再删除源表
            String createSql = buildTableDefinition(schema, targetName, columns, meta.tableOptionsTail());
            this.executeSqlSimple(null, schema, createSql);
            targetCreated = true;
            this.copyTableRecords(schema, sourceName, targetName, columns);
            for (PhoenixIndex index : movedIndexes) {
                this.executeSqlSimple(null, schema, "DROP INDEX " + PhoenixDdlUtil.quote(index.getName())
                        + " ON " + PhoenixDdlUtil.qualified(schema, sourceName));
                droppedIndexes.add(index);
            }
            for (PhoenixIndex index : movedIndexes) {
                String indexSql = PhoenixDdlUtil.indexStatement(index, schema, targetName);
                this.executeSqlSimple(null, schema, indexSql);
                createdIndexes.add(index);
            }
            for (PhoenixView view : dependentViews) {
                this.executeSqlSimple(null, schema, "DROP VIEW " + PhoenixDdlUtil.qualified(schema, view.getName()));
                droppedViews.add(view);
            }
            this.executeSqlSimple(null, schema, "DROP TABLE " + PhoenixDdlUtil.qualified(schema, sourceName) + " CASCADE");
            sourceDropped = true;
            for (PhoenixView view : dependentViews) {
                String definition = PhoenixSqlUtil.replaceTableReference(view.getDefinition(), schema, sourceName, targetName);
                String viewSql = PhoenixViewCreateSqlGenerator.createView(schema, view.getName(), definition);
                this.executeSqlSimple(null, schema, viewSql);
            }
        } catch (Exception ex) {
            this.rollbackTableRename(schema, sourceName, targetName, targetCreated, sourceDropped,
                    droppedIndexes, createdIndexes, droppedViews);
            if (ex instanceof ShellException shellException) {
                throw shellException;
            }
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    /**
     * 复制表数据到目标表
     *
     * @param schema     模式
     * @param sourceName 源表名
     * @param targetName 目标表名
     * @param columns    表字段
     */
    private void copyTableRecords(String schema, String sourceName, String targetName, List<DBColumn> columns) {
        List<String> names = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column != null && !column.isGenerated() && StringUtil.isNotBlank(column.getName())) {
                names.add(PhoenixDdlUtil.quote(column.getName()));
            }
        }
        if (names.isEmpty()) {
            return;
        }
        String list = String.join(", ", names);
        this.executeSqlSimple(null, schema, "UPSERT INTO " + PhoenixDdlUtil.qualified(schema, targetName)
                + " (" + list + ") SELECT " + list + " FROM " + PhoenixDdlUtil.qualified(schema, sourceName));
    }

    /**
     * 查询依赖指定表的可迁移视图
     *
     * @param dbName     库名
     * @param schema     模式
     * @param sourceName 源表名
     * @param targetName 目标表名
     * @return 视图列表
     */
    private List<PhoenixView> dependentViews(String dbName, String schema, String sourceName, String targetName) {
        List<PhoenixView> views = new ArrayList<>();
        DBViewSelectParam viewParam = new DBViewSelectParam(dbName, schema, null);
        for (PhoenixView view : this.<PhoenixView>selectViews(viewParam)) {
            if (view == null || StringUtil.isBlank(view.getName()) || StringUtil.isBlank(view.getDefinition())) {
                continue;
            }
            String rewritten = PhoenixSqlUtil.replaceTableReference(view.getDefinition(), schema, sourceName, targetName);
            if (!StringUtil.equals(rewritten, view.getDefinition())) {
                views.add(view);
            }
        }
        return views;
    }

    /**
     * 回滚表重命名过程中已创建的索引、目标表与已迁移视图
     *
     * @param schema         模式
     * @param sourceName     源表名
     * @param targetName     目标表名
     * @param targetCreated  目标表是否已创建
     * @param sourceDropped  源表是否已删除
     * @param droppedIndexes 已删除的源表索引
     * @param createdIndexes 已创建的目标表索引
     * @param droppedViews   已删除的源表视图
     */
    private void rollbackTableRename(String schema, String sourceName, String targetName, boolean targetCreated,
                                     boolean sourceDropped, List<PhoenixIndex> droppedIndexes,
                                     List<PhoenixIndex> createdIndexes, List<PhoenixView> droppedViews) {
        if (sourceDropped) {
            return;
        }
        for (int i = createdIndexes.size() - 1; i >= 0; i--) {
            PhoenixIndex index = createdIndexes.get(i);
            try {
                this.executeSqlSimple(null, schema, "DROP INDEX " + PhoenixDdlUtil.quote(index.getName())
                        + " ON " + PhoenixDdlUtil.qualified(schema, targetName));
            } catch (Exception ex) {
                JulLog.warn("Drop Phoenix renamed index failed: {}", index.getName(), ex);
            }
        }
        if (targetCreated) {
            try {
                this.executeSqlSimple(null, schema, "DROP TABLE IF EXISTS "
                        + PhoenixDdlUtil.qualified(schema, targetName) + " CASCADE");
            } catch (Exception ex) {
                JulLog.warn("Drop Phoenix renamed table failed: {}", targetName, ex);
            }
        }
        for (int i = droppedIndexes.size() - 1; i >= 0; i--) {
            PhoenixIndex index = droppedIndexes.get(i);
            try {
                String indexSql = PhoenixDdlUtil.indexStatement(index, schema, sourceName);
                if (StringUtil.isNotBlank(indexSql)) {
                    this.executeSqlSimple(null, schema, indexSql);
                }
            } catch (Exception ex) {
                JulLog.warn("Restore Phoenix source index failed: {}", index.getName(), ex);
            }
        }
        for (int i = droppedViews.size() - 1; i >= 0; i--) {
            PhoenixView view = droppedViews.get(i);
            try {
                String viewSql = PhoenixViewCreateSqlGenerator.createView(schema, view.getName(), view.getDefinition());
                this.executeSqlSimple(null, schema, viewSql);
            } catch (Exception ex) {
                JulLog.warn("Restore Phoenix source view failed: {}", view.getName(), ex);
            }
        }
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        PhoenixTable meta = this.loadTableMeta(schema, param.getName());
        if (meta == null) {
            throw new ShellException("Phoenix table does not exist: " + param.getName());
        }
        List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getName()));
        String createSql = buildTableDefinition(schema, param.getNewName(), columns, meta.tableOptionsTail());
        this.executeSqlSimple(null, schema, createSql);
        if (param.isIncludeRecord()) {
            List<String> names = new ArrayList<>();
            for (DBColumn column : columns) {
                if (!column.isGenerated()) {
                    names.add(PhoenixDdlUtil.quote(column.getName()));
                }
            }
            if (!names.isEmpty()) {
                String list = String.join(", ", names);
                this.executeSqlSimple(null, schema, "UPSERT INTO " + PhoenixDdlUtil.qualified(schema, param.getNewName())
                        + " (" + list + ") SELECT " + list + " FROM " + PhoenixDdlUtil.qualified(schema, param.getName()));
            }
        }
        return param.getNewName();
    }

    @Override
    public void clearTable(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DELETE FROM " + PhoenixDdlUtil.qualified(schema, object.getName()));
    }

    @Override
    public void truncateTable(DBTable object) {
        this.clearTable(object);
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DROP TABLE " + PhoenixDdlUtil.qualified(schema, object.getName()) + " CASCADE");
    }

    @Override
    public void dropTableIfExists(DBTable object) {
        this.checkWritable();
        String schema = this.schemaName(object.getDbName(), object.getSchema());
        this.executeSqlSimple(null, schema, "DROP TABLE IF EXISTS " + PhoenixDdlUtil.qualified(schema, object.getName()) + " CASCADE");
    }

    // ===== 记录 CRUD =====

    private String tableOf(DBRecordSelectParam<?, ?> param) {
        return this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
    }

    @Override
    public List<PhoenixRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName())));
            param.columns(columns);
        }
        List<PhoenixRecord> records = new ArrayList<>();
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
                    PhoenixRecord record = new PhoenixRecord(new DBColumns<>(columns), param.isReadonly());
                    for (DBColumn column : columns) {
                        Object value = this.resultValue(rs, indexes, column);
                        record.putValue(column, ShellPhoenixDataUtil.valueStandardization(value));
                    }
                    records.add(record);
                }
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    @Override
    public PhoenixRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = new ArrayList<>(this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName())));
            param.columns(columns);
        }
        try {
            StringBuilder builder = new StringBuilder("SELECT * FROM ").append(this.tableOf(param));
            Object keyValue = null;
            DBColumn keyColumn = null;
            boolean useKey = param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName());
            if (useKey) {
                String keyColumnName = param.getPrimaryKey().getColumnName();
                keyColumn = param.getPrimaryKey().getColumn();
                if (keyColumn == null) {
                    for (DBColumn column : columns) {
                        if (column != null && StringUtil.equalsIgnoreCase(column.getName(), keyColumnName)) {
                            keyColumn = column;
                            break;
                        }
                    }
                }
                keyValue = param.getPrimaryKey().data();
                builder.append(" WHERE ").append(this.quote(keyColumnName))
                        .append(keyValue == null ? " IS NULL" : " = ?");
            } else {
                String filter = this.buildCondition(param.getFilters());
                if (StringUtil.isNotBlank(filter)) {
                    builder.append(" WHERE ").append(filter);
                }
            }
            builder.append(" LIMIT 1");
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(null, schema).prepareStatement(sql)) {
                if (useKey && keyValue != null) {
                    // Avatica 不支持 setObject(BigInteger)，按主键列类型转换为驱动可序列化的类型
                    this.bindValue(statement, 1, keyValue, keyColumn == null ? null : keyColumn.getType());
                }
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    Map<String, Integer> indexes = resultColumnIndexes(rs);
                    PhoenixRecord record = new PhoenixRecord(new DBColumns<>(columns), param.isReadonly());
                    for (DBColumn column : columns) {
                        Object value = this.resultValue(rs, indexes, column);
                        record.putValue(column, ShellPhoenixDataUtil.valueStandardization(value));
                    }
                    return record;
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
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
            throw new ShellException(cleanErrorMessage(ex), ex);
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

    private record PhoenixColumnValue(String column, Object value, String type) {

        private PhoenixColumnValue(String column, Object value) {
            this(column, value, null);
        }
    }

    private List<PhoenixColumnValue> recordValues(DBRecordData recordData) {
        List<PhoenixColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                values.add(new PhoenixColumnValue(entry.getKey().getName(),
                        ShellPhoenixDataUtil.valueStandardization(entry.getValue()), entry.getKey().getType()));
            }
        }
        return values;
    }

    /**
     * 组装新增记录写入的字段值。
     * <p>
     * 生成列由数据库计算，不参与写入；Phoenix 主键列不允许为 NULL，
     * 未填写主键值时不能写入显式 NULL（会覆盖列默认值并触发主键非空错误），
     * 直接省略该列，由数据库使用默认值或在缺少默认值时提示字段必填。
     *
     * @param recordData 记录数据
     * @return 写入字段值
     */
    private List<PhoenixColumnValue> insertValues(DBRecordData recordData) {
        List<PhoenixColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                DBColumn column = entry.getKey();
                if (column == null || column.isGenerated()) {
                    continue;
                }
                Object value = ShellPhoenixDataUtil.valueStandardization(entry.getValue());
                if (value == null && column.isPrimaryKey()) {
                    continue;
                }
                values.add(new PhoenixColumnValue(column.getName(), value, column.getType()));
            }
        }
        return values;
    }

    /**
     * 提取驱动异常的可读信息，去掉服务端附带的调用栈。
     * <p>
     * Avatica 瘦客户端在预编译失败时只返回 “Error -1 (00000) : while preparing SQL: ...” 这类通用信息，
     * 真正的 Phoenix 服务端错误（如约束冲突、语法错误、表不存在）仅存在于 {@code getStackTraces()}
     * 返回的服务端调用栈中，需要从这里提取根因后再展示给用户。
     *
     * @param ex 异常
     * @return 精简后的错误信息
     */
    private static String cleanErrorMessage(Throwable ex) {
        String serverMessage = serverErrorMessage(ex);
        if (StringUtil.isNotBlank(serverMessage)) {
            return serverMessage;
        }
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

    /**
     * 从 Avatica 异常携带的服务端调用栈中提取 Phoenix 服务端根因信息。
     *
     * @param ex 异常
     * @return 服务端错误信息，无法提取时返回 null
     */
    private static String serverErrorMessage(Throwable ex) {
        if (ex == null) {
            return null;
        }
        Object value;
        try {
            Method method = ReflectUtil.getMethodAuto(ex.getClass(), "getStackTraces");
            if (method == null) {
                return null;
            }
            value = ReflectUtil.invokeOnly(ex, method);
        } catch (Exception ignored) {
            return null;
        }
        if (!(value instanceof List<?> traces)) {
            return null;
        }
        for (Object trace : traces) {
            if (trace == null) {
                continue;
            }
            String text = String.valueOf(trace).replace("\r\n", "\n").replace('\r', '\n');
            Matcher matcher = SERVER_ERROR.matcher(text);
            if (matcher.find()) {
                String message = text.substring(matcher.start());
                int frame = message.indexOf("\n\tat ");
                if (frame > 0) {
                    message = message.substring(0, frame);
                }
                int causedBy = message.indexOf("\nCaused by:");
                if (causedBy > 0) {
                    message = message.substring(0, causedBy);
                }
                message = message.replaceAll("\\s+", " ").trim();
                if (StringUtil.isNotBlank(message)) {
                    return message;
                }
            }
            int lineEnd = text.indexOf('\n');
            String firstLine = lineEnd > 0 ? text.substring(0, lineEnd) : text;
            String stripped = EXCEPTION_PREFIX.matcher(firstLine.trim()).replaceFirst("").trim();
            if (StringUtil.isNotBlank(stripped) && !stripped.startsWith("(")) {
                return stripped;
            }
        }
        return null;
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        try {
            List<PhoenixColumnValue> values = this.insertValues(param.getRecord());
            if (values.isEmpty()) {
                throw new IllegalArgumentException("Phoenix UPSERT requires at least one column value");
            }
            String table = this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
            String sql = "UPSERT INTO " + table + " (" + values.stream().map(item -> this.quote(item.column()))
                    .collect(Collectors.joining(", ")) + ") VALUES ("
                    + String.join(", ", Collections.nCopies(values.size(), "?")) + ")";
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(param.getDbName(), param.getSchema()).prepareStatement(sql)) {
                int index = 1;
                for (PhoenixColumnValue value : values) {
                    this.bindValue(statement, index++, value.value(), value.type());
                }
                long count = statement.executeUpdate();
                this.commitIfNeeded(statement.getConnection());
                if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
                    for (PhoenixColumnValue value : values) {
                        if (StringUtil.equalsIgnoreCase(value.column(), param.getPrimaryKey().getColumnName())) {
                            Object key = value.value();
                            param.getPrimaryKey().setReturnData(key instanceof Number number ? number.longValue() : key);
                            break;
                        }
                    }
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
        List<PhoenixColumnValue> updates = this.recordValues(param.getUpdateRecord());
        if (updates.isEmpty()) {
            return 0;
        }
        List<PhoenixColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            DBColumn pkColumn = param.getPrimaryKey().getColumn();
            conditions.add(new PhoenixColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData(), pkColumn == null ? null : pkColumn.getType()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("Phoenix update condition is empty");
        }
        try {
            String schema = this.schemaName(param.getDbName(), param.getSchema());
            String table = this.tableQualified(param.getDbName(), schema, param.getTableName());
            String conditionSql = conditions.stream().map(item -> this.quote(item.column())
                    + (item.value() == null ? " IS NULL" : " = ?")).collect(Collectors.joining(" AND "));
            List<DBColumn> columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName()));
            if (columns.isEmpty()) {
                columns = new ArrayList<>(param.getRecord() == null ? List.of() : param.getRecord().keySet());
            }
            Map<String, Object> merged = new LinkedHashMap<>();
            String selectSql = "SELECT * FROM " + table + " WHERE " + conditionSql;
            this.printSql(selectSql);
            try (PreparedStatement select = this.connection(param.getDbName(), schema).prepareStatement(selectSql)) {
                int index = 1;
                for (PhoenixColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        this.bindValue(select, index++, condition.value(), condition.type());
                    }
                }
                try (ResultSet rs = select.executeQuery()) {
                    if (!rs.next()) {
                        return 0;
                    }
                    for (DBColumn column : columns) {
                        merged.put(column.getName(), ShellPhoenixDataUtil.valueStandardization(rs.getObject(column.getName())));
                    }
                }
            }
            for (PhoenixColumnValue update : updates) {
                merged.put(update.column(), update.value());
            }
            List<DBColumn> effectiveColumns = new ArrayList<>();
            List<String> names = new ArrayList<>();
            List<Object> values = new ArrayList<>();
            List<String> types = new ArrayList<>();
            for (DBColumn column : columns) {
                if (column == null || column.isGenerated()) {
                    continue;
                }
                String name = column.getName();
                if (!containsKeyIgnoreCase(merged, name)) {
                    merged.put(name, null);
                }
                effectiveColumns.add(column);
                names.add(this.quote(name));
                values.add(merged.get(name));
                types.add(column.getType());
            }
            String sql = "UPSERT INTO " + table + " (" + String.join(", ", names) + ") VALUES ("
                    + String.join(", ", Collections.nCopies(names.size(), "?")) + ")";
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(param.getDbName(), schema).prepareStatement(sql)) {
                int index = 1;
                for (int i = 0; i < values.size(); i++) {
                    this.bindValue(statement, index++, values.get(i), types.get(i));
                }
                long count = statement.executeUpdate();
                this.commitIfNeeded(statement.getConnection());
                return count;
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        this.checkWritable();
        if (param == null) {
            return 0;
        }
        List<PhoenixColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            DBColumn pkColumn = param.getPrimaryKey().getColumn();
            conditions.add(new PhoenixColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData(), pkColumn == null ? null : pkColumn.getType()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("Phoenix delete condition is empty");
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
                for (PhoenixColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        this.bindValue(statement, index++, condition.value(), condition.type());
                    }
                }
                long count = statement.executeUpdate();
                this.commitIfNeeded(statement.getConnection());
                return count;
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    /**
     * 按目标列类型绑定参数（Avatica 不支持 setObject BigDecimal，全部使用强类型 setter）
     *
     * @param statement  语句
     * @param index      参数下标
     * @param value      原始值
     * @param columnType 字段类型，可为空
     * @throws Exception 异常
     */
    private void bindValue(PreparedStatement statement, int index, Object value, String columnType) throws Exception {
        Object jdbcValue = ShellPhoenixDataUtil.toJdbcValue(value, columnType);
        String type = ShellPhoenixColumnUtil.normalizeType(columnType);
        if (jdbcValue instanceof Object[] array) {
            String elementType = this.arrayTypeName(array, columnType);
            Object[] elements = new Object[array.length];
            for (int i = 0; i < array.length; i++) {
                elements[i] = ShellPhoenixDataUtil.toJdbcElement(array[i], elementType);
            }
            statement.setArray(index, statement.getConnection().createArrayOf(elementType, elements));
            return;
        }
        if (jdbcValue == null) {
            statement.setNull(index, jdbcType(type));
            return;
        }
        if (jdbcValue instanceof Boolean bool) {
            statement.setBoolean(index, bool);
        } else if (jdbcValue instanceof Byte number) {
            statement.setByte(index, number);
        } else if (jdbcValue instanceof Short number) {
            statement.setShort(index, number);
        } else if (jdbcValue instanceof Integer number) {
            statement.setInt(index, number);
        } else if (jdbcValue instanceof Long number) {
            statement.setLong(index, number);
        } else if (jdbcValue instanceof Float number) {
            statement.setFloat(index, number);
        } else if (jdbcValue instanceof Double number) {
            statement.setDouble(index, number);
        } else if (jdbcValue instanceof BigDecimal number) {
            statement.setBigDecimal(index, number);
        } else if (jdbcValue instanceof BigInteger number) {
            statement.setBigDecimal(index, new BigDecimal(number));
        } else if (jdbcValue instanceof byte[] bytes) {
            statement.setBytes(index, bytes);
        } else if (jdbcValue instanceof Date date) {
            statement.setDate(index, date);
        } else if (jdbcValue instanceof Timestamp timestamp) {
            statement.setTimestamp(index, timestamp);
        } else if (jdbcValue instanceof Time time) {
            statement.setTime(index, time);
        } else if (jdbcValue instanceof String text) {
            statement.setString(index, text);
        } else {
            statement.setObject(index, jdbcValue);
        }
    }

    private static int jdbcType(String type) {
        return switch (type) {
            case "BOOLEAN", "BOOL" -> Types.BOOLEAN;
            case "TINYINT", "BYTE" -> Types.TINYINT;
            case "SMALLINT" -> Types.SMALLINT;
            case "INTEGER", "INT" -> Types.INTEGER;
            case "BIGINT", "LONG" -> Types.BIGINT;
            case "FLOAT", "REAL" -> Types.FLOAT;
            case "DOUBLE", "DOUBLE PRECISION" -> Types.DOUBLE;
            case "DECIMAL", "NUMERIC" -> Types.DECIMAL;
            case "DATE" -> Types.DATE;
            case "TIME" -> Types.TIME;
            case "TIMESTAMP" -> Types.TIMESTAMP;
            case "TIMESTAMP WITH TIME ZONE" -> Types.TIMESTAMP_WITH_TIMEZONE;
            case "VARBINARY", "BINARY" -> Types.VARBINARY;
            default -> Types.VARCHAR;
        };
    }

    /**
     * 推断数组元素类型名
     *
     * @param array 数组
     * @return 类型名
     */
    private String arrayTypeName(Object[] array, String columnType) {
        String base = ShellPhoenixColumnUtil.arrayBaseType(columnType);
        if (StringUtil.isNotBlank(base)) {
            return switch (base) {
                case "CHARACTER" -> "CHAR";
                case "BOOLEAN" -> "BOOLEAN";
                case "DOUBLE" -> "DOUBLE";
                case "FLOAT" -> "FLOAT";
                case "REAL" -> "FLOAT";
                case "TINYINT" -> "TINYINT";
                case "SMALLINT" -> "SMALLINT";
                case "INTEGER" -> "INTEGER";
                case "BIGINT" -> "BIGINT";
                case "DECIMAL" -> "DECIMAL";
                case "VARCHAR" -> "VARCHAR";
                case "DATE" -> "DATE";
                case "TIMESTAMP" -> "TIMESTAMP";
                default -> base;
            };
        }
        String type = ShellPhoenixColumnUtil.normalizeType(columnType);
        if (type.endsWith(" ARRAY")) {
            return type.substring(0, type.length() - " ARRAY".length()).trim();
        }
        if (array != null) {
            for (Object item : array) {
                if (item instanceof Boolean) {
                    return "BOOLEAN";
                }
                if (item instanceof Integer || item instanceof Short || item instanceof Byte) {
                    return "INTEGER";
                }
                if (item instanceof Long) {
                    return "BIGINT";
                }
                if (item instanceof Double || item instanceof Float || item instanceof BigDecimal) {
                    return "DOUBLE";
                }
                if (item instanceof byte[] || item instanceof Byte[]) {
                    return "VARBINARY";
                }
                if (item.getClass().getSimpleName().contains("Timestamp") || item.getClass().getSimpleName().contains("Date")) {
                    return "TIMESTAMP";
                }
            }
        }
        return "VARCHAR";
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
    public ShellPhoenixExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (DBQueryResult result : results.getResults()) {
            if (result instanceof ShellPhoenixExecuteResult phoenixResult) {
                return phoenixResult;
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
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.PHOENIX)
                        && !isTransactionControl(item)) {
                    return this.readonlyError(item);
                }
            }
        }
        this.printSql(sql);
        DBQueryResults<ShellPhoenixExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        boolean oldAutoCommit = true;
        boolean transactional = false;
        boolean containsTx = false;
        boolean failed = false;
        String failedSql = null;
        try {
            connection = this.connection(database, scope);
            oldAutoCommit = connection.getAutoCommit();
            containsTx = sqlList.stream().anyMatch(ShellPhoenixClient::isTransactionControl);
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
                ShellPhoenixExecuteResult result = new ShellPhoenixExecuteResult();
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
                        if (!containsTx) {
                            // Phoenix Query Server 瘦客户端默认 autoCommit=false；
                            // 且脚本内部分 DDL（如 CREATE INDEX / CREATE VIEW）会使当前未提交写入丢失，
                            // 因此无显式事务控制时按语句提交，避免后续 DDL 丢弃前面 UPSERT 的数据
                            this.commitIfNeeded(connection);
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
            failed = true;
            if (connection != null && (!containsTx || transactional)) {
                try {
                    connection.rollback();
                } catch (Exception ignored) {
                }
            }
            String message = cleanErrorMessage(ex);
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
        DBQueryResults<ShellPhoenixExecuteResult> results = new DBQueryResults<>();
        results.setErrMsg("Phoenix connection is read-only: " + sql.trim());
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
            for (String item : sqlList) {
                if (StringUtil.isBlank(item)) {
                    continue;
                }
                String sql = item.trim();
                while (sql.endsWith(";")) {
                    sql = sql.substring(0, sql.length() - 1).trim();
                }
                if (sql.isEmpty()) {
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
            throw new ShellException(cleanErrorMessage(ex), ex);
        } finally {
            this.restoreAutoCommit(connection, oldAutoCommit);
        }
    }

    @Override
    public DBQueryResults<ShellPhoenixExecuteResult> explainSql(String dbName, String schema, String sql) {
        String scope = this.schemaName(dbName, schema);
        DBQueryResults<ShellPhoenixExecuteResult> results = new DBQueryResults<>();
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
                    if (result instanceof ShellPhoenixExecuteResult phoenixResult) {
                        results.addResult(phoenixResult);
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

    private void commitIfNeeded(Connection connection) throws SQLException {
        if (connection != null && !connection.getAutoCommit()) {
            connection.commit();
        }
    }

    private void restoreAutoCommit(Connection connection, boolean autoCommit) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.setAutoCommit(autoCommit);
            }
        } catch (Exception ex) {
            JulLog.debug("Restore Phoenix auto commit failed: {}", ex.getMessage());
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
        return "Phoenix";
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            Object cached = this.getProperty("version");
            return String.valueOf(cached);
        }
        String version = "Phoenix";
        try {
            DatabaseMetaData metaData = this.connection().getMetaData();
            String productVersion = metaData.getDatabaseProductVersion();
            if (StringUtil.isNotBlank(productVersion) && !productVersion.toLowerCase(Locale.ROOT).contains("unknown")) {
                version = productVersion;
            } else {
                // Phoenix Query Server 的 DatabaseMetaData 版本字段可能返回 unknown version，
                // 此时回退到当前连接选定的客户端驱动版本（与 PQS 服务端版本匹配）。
                Object driverVersion = this.shellConnect.getExtra(ShellDBProviderConfig.EXTRA_DRIVER_VERSION);
                if (driverVersion != null && StringUtil.isNotBlank(driverVersion.toString())) {
                    version = driverVersion.toString();
                } else {
                    String metaDriverVersion = metaData.getDriverVersion();
                    if (StringUtil.isNotBlank(metaDriverVersion)
                            && !metaDriverVersion.toLowerCase(Locale.ROOT).contains("unknown")) {
                        version = metaDriverVersion;
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
        this.putProperty("version", version);
        return version;
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return false;
    }

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        // Phoenix 无会话级外键检查开关
    }

    @Override
    public String connectName() {
        return this.shellConnect.getName();
    }

    /**
     * 查询依赖指定表的视图名称列表
     *
     * @param schema 模式
     * @param table  表名
     * @return 视图名称列表
     */
    public List<String> dependentViewNames(String schema, String table) {
        List<String> names = new ArrayList<>();
        String scope = this.schemaName(null, schema);
        DBViewSelectParam param = new DBViewSelectParam(null, scope, null);
        param.setFull(false);
        for (DBView view : this.<DBView>selectViews(param)) {
            String definition = StringUtil.blankToDefault(view.getDefinition(), "");
            String pattern = "(?i)(?:^|[^A-Za-z0-9_$])" + Pattern.quote(table) + "(?:$|[^A-Za-z0-9_$])";
            if (Pattern.compile(pattern).matcher(definition).find()) {
                names.add(view.getName());
            }
        }
        return names;
    }

    // ===== 序列 =====

    @Override
    public <T extends DBSequence> List<T> selectSequences(DBSequenceSelectParam param) {
        String schema = this.scopeSchema(param);
        String dbName = StringUtil.blankToDefault(param.getDbName(), this.currentCatalog());
        StringBuilder sql = new StringBuilder("SELECT SEQUENCE_SCHEMA, SEQUENCE_NAME, START_WITH, CURRENT_VALUE, "
                + "INCREMENT_BY, CACHE_SIZE, MIN_VALUE, MAX_VALUE, CYCLE_FLAG FROM \"SYSTEM\".\"SEQUENCE\" WHERE ")
                .append(schemaCondition("SEQUENCE_SCHEMA", schema));
        if (StringUtil.isNotBlank(param.getSequenceName())) {
            sql.append(" AND SEQUENCE_NAME = ?");
        }
        sql.append(" ORDER BY SEQUENCE_NAME");
        List<T> sequences = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql.toString())) {
            int index = bindSchema(ps, 1, schema);
            if (StringUtil.isNotBlank(param.getSequenceName())) {
                ps.setString(index, param.getSequenceName());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhoenixSequence sequence = new PhoenixSequence();
                    String seqSchema = rs.getString("SEQUENCE_SCHEMA");
                    sequence.setDbName(dbName);
                    sequence.setSchema(StringUtil.isBlank(seqSchema) ? DEFAULT_SCHEMA : seqSchema);
                    sequence.setName(rs.getString("SEQUENCE_NAME"));
                    sequence.setCurrentVal(toBigInteger(rs.getObject("CURRENT_VALUE")));
                    sequence.setIncrementBy(toBigInteger(rs.getObject("INCREMENT_BY")));
                    sequence.setCacheSize(toBigInteger(rs.getObject("CACHE_SIZE")));
                    sequence.setMinVal(toBigInteger(rs.getObject("MIN_VALUE")));
                    sequence.setMaxVal(toBigInteger(rs.getObject("MAX_VALUE")));
                    Object cycle = rs.getObject("CYCLE_FLAG");
                    sequence.setCycle(cycle != null && Boolean.parseBoolean(cycle.toString()));
                    sequence.setOrder(false);
                    sequence.setCreateDefinition(sequenceCreateSql(schema, sequence));
                    sequences.add((T) sequence);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
        return sequences;
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        DBSequence sequence = param.sequence();
        if (sequence == null || StringUtil.isBlank(sequence.getName())) {
            throw new IllegalArgumentException("Phoenix sequence name is empty");
        }
        String sql = sequenceCreateSql(schema, sequence);
        this.executeSqlSimple(null, schema, sql);
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        DBSequence sequence = param.sequence();
        if (sequence == null || StringUtil.isBlank(sequence.getName())) {
            throw new IllegalArgumentException("Phoenix sequence name is empty");
        }
        DBSequence original = param.getOriginalSequence();
        if (original == null) {
            original = sequence;
        }
        String oldName = StringUtil.blankToDefault(original.getName(), sequence.getName());
        String oldSql = sequenceCreateSql(schema, original);
        this.executeSqlSimple(null, schema, "DROP SEQUENCE " + PhoenixDdlUtil.qualified(schema, oldName));
        try {
            this.executeSqlSimple(null, schema, sequenceCreateSql(schema, sequence));
        } catch (Exception ex) {
            try {
                this.executeSqlSimple(null, schema, oldSql);
            } catch (Exception ignored) {
            }
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(cleanErrorMessage(ex), ex);
        }
    }

    @Override
    public void dropSequence(DBSequence sequence) {
        this.checkWritable();
        String schema = this.schemaName(sequence.getDbName(), sequence.getSchema());
        this.executeSqlSimple(null, schema, "DROP SEQUENCE " + PhoenixDdlUtil.qualified(schema, sequence.getName()));
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        if (sequence == null || StringUtil.isBlank(sequence.getName())) {
            return null;
        }
        String schema = this.schemaName(sequence.getDbName(), sequence.getSchema());
        DBSequence full = sequence;
        DBSequence selected = this.selectSequence(new DBSequenceSelectParam(sequence.getDbName(), schema, sequence.getName()));
        if (selected != null) {
            full = selected;
        }
        return sequenceCreateSql(schema, full);
    }

    @Override
    public void cloneSequence(DBCloneParam param) {
        this.checkWritable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        DBSequence source = this.selectSequence(new DBSequenceSelectParam(param.getDbName(), schema, param.getName()));
        if (source == null) {
            throw new ShellException("Phoenix sequence does not exist: " + param.getName());
        }
        PhoenixSequence clone = new PhoenixSequence(param.getNewName());
        clone.setDbName(param.getDbName());
        clone.setSchema(schema);
        clone.setCurrentVal(source.getCurrentVal());
        clone.setIncrementBy(source.getIncrementBy());
        clone.setMinVal(source.getMinVal());
        clone.setMaxVal(source.getMaxVal());
        clone.setCacheSize(source.getCacheSize());
        clone.setCycle(source.isCycle());
        this.executeSqlSimple(null, schema, sequenceCreateSql(schema, clone));
    }

    @Override
    public void renameSequence(DBRenameParam param) {
        this.checkWritable();
        this.cloneSequence(new DBCloneParam(param.getDbName(), param.getSchema(), param.getName(), param.getNewName(), false));
        PhoenixSequence old = new PhoenixSequence(param.getName());
        old.setDbName(param.getDbName());
        old.setSchema(param.getSchema());
        this.dropSequence(old);
    }

    /**
     * 构造 Phoenix 创建序列语句
     *
     * @param schema   模式
     * @param sequence 序列
     * @return SQL
     */
    private static String sequenceCreateSql(String schema, DBSequence sequence) {
        StringBuilder sql = new StringBuilder("CREATE SEQUENCE ").append(PhoenixDdlUtil.qualified(schema, sequence.getName()));
        if (sequence.getCurrentVal() != null) {
            sql.append(" START WITH ").append(sequence.getCurrentVal());
        }
        if (sequence.getIncrementBy() != null) {
            sql.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        if (sequence.getMinVal() != null) {
            sql.append(" MINVALUE ").append(sequence.getMinVal());
        }
        if (sequence.getMaxVal() != null) {
            sql.append(" MAXVALUE ").append(sequence.getMaxVal());
        }
        if (sequence.isCycle()) {
            sql.append(" CYCLE");
        }
        if (sequence.getCacheSize() != null) {
            sql.append(" CACHE ").append(sequence.getCacheSize());
        }
        return sql.append(';').toString();
    }

    /**
     * 转为 BigInteger
     *
     * @param value 值
     * @return BigInteger
     */
    private static BigInteger toBigInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigInteger bigInteger) {
            return bigInteger;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.toBigInteger();
        }
        if (value instanceof Number number) {
            return BigInteger.valueOf(number.longValue());
        }
        try {
            return new BigInteger(value.toString().trim());
        } catch (Exception ex) {
            return null;
        }
    }
}
