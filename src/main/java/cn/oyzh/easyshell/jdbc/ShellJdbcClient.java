package cn.oyzh.easyshell.jdbc;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.easyshell.jdbc.object.JdbcDatabase;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDefaultValueUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBFunctionBase;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBProcedureBase;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.type.DBTypeBase;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.db.sql.DBBaseSqlParser;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.table.DBTableBase;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.view.DBViewBase;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.lang.reflect.UndeclaredThrowableException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 通用 JDBC 兼容模式客户端。
 * <p>
 * 仅使用标准 JDBC（{@link java.sql}）实现功能，不做任何方言级 SQL 差异处理：
 * <ul>
 *     <li>元数据全部来自 {@link DatabaseMetaData}；</li>
 *     <li>SQL 执行使用标准 {@link Statement}/{@link PreparedStatement}；</li>
 *     <li>标识符引号取自当前连接的 {@link DatabaseMetaData#getIdentifierQuoteString()}；</li>
 *     <li>不提供表设计、视图设计、例程设计等高级能力。</li>
 * </ul>
 * 作用域遵循标准 JDBC 的 catalog（库）与 schema（模式）维度：
 * 连接默认指向配置 URL 对应的库；访问其它库或模式时按「库+模式」维护作用域连接，
 * 跨库连接通过替换 URL 中的库名/参数建立，模式则通过 {@link Connection#setSchema(String)} 切换。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcClient implements ShellBaseClient, DBClient {

    /**
     * 构造ShellJdbcClient实例
     *
     * @param shellConnect shell 连接
     */
    public ShellJdbcClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.JDBC;
    }

    private final ShellConnect shellConnect;

    private ShellJdbcConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    /**
     * 标识符引号字符串（惰性读取）
     */
    private String identifierQuote;

    /**
     * 驱动是否提供库（catalog）层级（惰性探测）
     */
    private Boolean supportCatalogs;

    /**
     * 驱动是否提供模式（schema）层级（惰性探测）
     */
    private Boolean supportSchemas;

    /**
     * 驱动是否提供库（catalog）层级。
     * <p>
     * 标准 JDBC 元数据中库对应 catalog：以 {@link DatabaseMetaData#getCatalogs()} 能否实际列出库为准
     * （PostgreSQL 驱动的 {@code supportsCatalogsInTableDefinitions} 返回 false，但数据库确实存在，
     * 不能只信能力位）。
     *
     * @return 存在库层级返回 true
     */
    public boolean supportCatalogs() {
        if (this.supportCatalogs == null) {
            boolean supported = false;
            try {
                DatabaseMetaData metaData = this.connection().getMetaData();
                try (ResultSet resultSet = metaData.getCatalogs()) {
                    while (resultSet.next()) {
                        if (StringUtil.isNotBlank(getString(resultSet, "TABLE_CAT"))) {
                            supported = true;
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) {
                // 驱动不支持 getCatalogs 时视为无库层级
            }
            this.supportCatalogs = supported;
        }
        return this.supportCatalogs;
    }

    /**
     * 驱动是否提供模式（schema）层级。
     * <p>
     * 以驱动能力位与 {@link DatabaseMetaData#getSchemas()} 实际返回为准：
     * MySQL 类驱动没有独立模式层级，getSchemas 返回空且能力位为 false。
     *
     * @return 存在模式层级返回 true
     */
    public boolean supportSchemas() {
        if (this.supportSchemas == null) {
            boolean supported = false;
            try {
                Connection connection = this.connection();
                DatabaseMetaData metaData = connection.getMetaData();
                try {
                    supported = metaData.supportsSchemasInTableDefinitions();
                } catch (Throwable ignored) {
                }
                if (!supported) {
                    try (ResultSet resultSet = metaData.getSchemas()) {
                        while (resultSet.next()) {
                            if (StringUtil.isNotBlank(getString(resultSet, "TABLE_SCHEM"))) {
                                supported = true;
                                break;
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable ignored) {
                // 驱动不支持模式元数据时视为无模式层级
            }
            this.supportSchemas = supported;
        }
        return this.supportSchemas;
    }

    /**
     * 按库与模式获取连接。
     * <p>
     * 标准 JDBC 中库即 catalog、模式即 schema：
     * <ul>
     *     <li>目标库与当前库不同且驱动存在库层级时，按库建立独立连接（部分数据库一个连接只能访问一个库）；</li>
     *     <li>目标模式存在且驱动存在模式层级时，按模式建立独立连接并切换会话模式；</li>
     *     <li>两者都无差异或驱动无对应层级时，复用当前连接。</li>
     * </ul>
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 连接
     * @throws Exception 异常
     */
    @Override
    public Connection connection(String database, String schema) throws Exception {
        String db = StringUtil.isBlank(database) ? null : database;
        String sc = StringUtil.isBlank(schema) ? null : schema;
        if (db == null && sc == null) {
            return this.connection();
        }
        if (db != null && this.supportCatalogs()) {
            String currentCatalog = null;
            try {
                Connection base = this.connection();
                if (base != null) {
                    currentCatalog = base.getCatalog();
                }
            } catch (Exception ignored) {
            }
            if (!StringUtil.equalsIgnoreCase(db, currentCatalog)) {
                return sc == null
                        ? this.getConnManager().connection(db)
                        : this.getConnManager().connection(db, sc);
            }
        }
        if (sc != null && this.supportSchemas()) {
            return this.getConnManager().connection(null, sc);
        }
        return this.connection();
    }

    @Override
    public ShellJdbcConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellJdbcConnManager();
            this.connManager.setConfig(ShellJdbcHelper.connConfig(this.shellConnect));
        }
        return this.connManager;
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
                throw new ShellException("JDBC connection is invalid");
            }
            // 预热元数据（顺带校验驱动可用）
            this.identifierQuote = null;
            this.identifierQuote();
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
            JulLog.warn("JDBC client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("JDBC client close error", ex);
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

    /**
     * 注册状态监听
     */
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

    // ===== 元数据 =====

    /**
     * 获取当前连接的标识符引号字符串
     *
     * @return 引号字符串，不支持引号时返回空格
     */
    public String identifierQuote() {
        if (this.identifierQuote == null) {
            String quote = " ";
            try {
                Connection connection = this.connection();
                if (connection != null) {
                    String metaQuote = connection.getMetaData().getIdentifierQuoteString();
                    if (metaQuote != null && !metaQuote.isBlank()) {
                        quote = metaQuote;
                    }
                }
            } catch (Exception ignored) {
            }
            this.identifierQuote = quote;
        }
        return this.identifierQuote;
    }

    /**
     * 包装标识符
     *
     * @param name 名称
     * @return 包装后的名称
     */
    public String quote(String name) {
        if (name == null) {
            return null;
        }
        String quote = this.identifierQuote();
        if (" ".equals(quote)) {
            return name;
        }
        return quote + name.replace(quote, quote + quote) + quote;
    }

    /**
     * 构建限定对象名
     *
     * @param dbName    库名称
     * @param schema    模式名称
     * @param objectName 对象名称
     * @return 限定对象名
     */
    private String qualified(String dbName, String schema, String objectName) {
        List<String> parts = new ArrayList<>();
        if (StringUtil.isNotBlank(dbName)) {
            parts.add(this.quote(dbName));
        }
        if (StringUtil.isNotBlank(schema)) {
            parts.add(this.quote(schema));
        }
        if (StringUtil.isNotBlank(objectName)) {
            parts.add(this.quote(objectName));
        }
        return String.join(".", parts);
    }

    /**
     * 获取当前连接的 catalog
     *
     * @return catalog
     */
    public String currentCatalog() {
        try {
            Connection connection = this.connection();
            if (connection != null) {
                String catalog = connection.getCatalog();
                if (StringUtil.isNotBlank(catalog)) {
                    return catalog;
                }
            }
        } catch (Exception ignored) {
        }
        return StringUtil.isBlank(this.shellConnect.getDatabase()) ? null : this.shellConnect.getDatabase();
    }

    /**
     * 获取当前连接的 schema
     *
     * @return schema，驱动不支持时返回 null
     */
    public String currentSchema() {
        try {
            Connection connection = this.connection();
            if (connection != null) {
                String schema = connection.getSchema();
                if (StringUtil.isNotBlank(schema)) {
                    return schema;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Override
    public String defaultSchema(String database) {
        return this.currentSchema();
    }

    /**
     * 解析查询参数中的 catalog
     *
     * @param param 参数
     * @return catalog
     */
    private String scopeCatalog(cn.oyzh.fx.db.DBScope param) {
        if (param != null && StringUtil.isNotBlank(param.getDbName())) {
            return param.getDbName();
        }
        return this.currentCatalog();
    }

    /**
     * 解析查询参数中的 schema
     *
     * @param param 参数
     * @return schema
     */
    private String scopeSchema(cn.oyzh.fx.db.DBScope param) {
        if (param != null && StringUtil.isNotBlank(param.getSchema())) {
            return param.getSchema();
        }
        return this.currentSchema();
    }

    /**
     * 读取可空字符串列
     *
     * @param resultSet 结果集
     * @param column    列名
     * @return 值
     */
    private static String getString(ResultSet resultSet, String column) {
        try {
            return resultSet.getString(column);
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * 读取可空整型列
     *
     * @param resultSet 结果集
     * @param column    列名
     * @return 值
     */
    private static Integer getInt(ResultSet resultSet, String column) {
        try {
            int value = resultSet.getInt(column);
            return resultSet.wasNull() ? null : value;
        } catch (Exception ignored) {
            return null;
        }
    }

    @Override
    public <T extends DBDatabase> List<T> selectDatabases() {
        List<T> databases = new ArrayList<>();
        try {
            Connection connection = this.connection();
            DatabaseMetaData metaData = connection.getMetaData();
            try (ResultSet resultSet = metaData.getCatalogs()) {
                while (resultSet.next()) {
                    String name = getString(resultSet, "TABLE_CAT");
                    if (StringUtil.isNotBlank(name)) {
                        databases.add((T) new JdbcDatabase(name));
                    }
                }
            }
        } catch (Exception ignored) {
            // 部分驱动不支持 getCatalogs，退化为当前 catalog
        }
        if (databases.isEmpty()) {
            String catalog = this.currentCatalog();
            if (StringUtil.isNotBlank(catalog)) {
                databases.add((T) new JdbcDatabase(catalog));
            }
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
    public <T extends cn.oyzh.fx.db.DBSchema> List<T> selectSchemas(String database) {
        List<T> schemas = new ArrayList<>();
        try {
            String catalog = StringUtil.isBlank(database) ? this.currentCatalog() : database;
            Connection connection = this.connection(catalog, null);
            try (ResultSet resultSet = connection.getMetaData().getSchemas(catalog, "%")) {
                while (resultSet.next()) {
                    String name = getString(resultSet, "TABLE_SCHEM");
                    String dbName = getString(resultSet, "TABLE_CATALOG");
                    if (StringUtil.isNotBlank(name)) {
                        schemas.add((T) new JdbcSchema(StringUtil.isBlank(dbName) ? catalog : dbName, name));
                    }
                }
            }
        } catch (Exception ignored) {
            // 部分驱动不支持 getSchemas
        }
        return schemas;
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
        List<T> tables = new ArrayList<>();
        try {
            String catalog = this.scopeCatalog(param);
            String schema = this.scopeSchema(param);
            Connection connection = this.connection(catalog, schema);
            String pattern = StringUtil.isBlank(param.getTableName()) ? "%" : param.getTableName();
            try (ResultSet resultSet = connection.getMetaData().getTables(catalog, schema, pattern, null)) {
                while (resultSet.next()) {
                    String type = getString(resultSet, "TABLE_TYPE");
                    String upperType = type == null ? "" : type.toUpperCase(Locale.ROOT);
                    if (!upperType.contains("TABLE") || upperType.contains("SYSTEM")) {
                        continue;
                    }
                    DBTableBase table = new DBTableBase(DBDialect.JDBC);
                    table.setName(getString(resultSet, "TABLE_NAME"));
                    table.setDbName(getString(resultSet, "TABLE_CAT"));
                    table.setSchema(getString(resultSet, "TABLE_SCHEM"));
                    table.setComment(getString(resultSet, "REMARKS"));
                    tables.add((T) table);
                }
            }
            // 等元数据结果集关闭后再补充 DDL，避免部分驱动不允许同一连接多结果集并存
            if (param.isFull()) {
                for (T table : tables) {
                    if (table instanceof DBTableBase base) {
                        base.setCreateDefinition(this.tableCreateDdl(connection, catalog, schema, table.getName()));
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return tables;
    }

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
        try {
            String catalog = this.scopeCatalog(param);
            String schema = this.scopeSchema(param);
            Connection connection = this.connection(catalog, schema);
            String pattern = StringUtil.isBlank(param.getViewName()) ? "%" : param.getViewName();
            try (ResultSet resultSet = connection.getMetaData().getTables(catalog, schema, pattern, null)) {
                while (resultSet.next()) {
                    String type = getString(resultSet, "TABLE_TYPE");
                    String upperType = type == null ? "" : type.toUpperCase(Locale.ROOT);
                    if (!upperType.contains("VIEW") || upperType.contains("SYSTEM")) {
                        continue;
                    }
                    DBViewBase view = new DBViewBase(DBDialect.JDBC);
                    view.setName(getString(resultSet, "TABLE_NAME"));
                    view.setDbName(getString(resultSet, "TABLE_CAT"));
                    view.setSchema(getString(resultSet, "TABLE_SCHEM"));
                    view.setComment(getString(resultSet, "REMARKS"));
                    views.add((T) view);
                }
            }
            // 等元数据结果集关闭后再补充视图定义，避免部分驱动不允许同一连接多结果集并存
            if (param.isFull()) {
                for (T view : views) {
                    if (view instanceof DBViewBase base) {
                        this.fillViewDdl(connection, catalog, schema, base);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return views;
    }

    // ===== 表、视图 DDL =====

    /**
     * 获取数据库产品名称（小写）
     *
     * @param connection 连接
     * @return 产品名称
     */
    private static String productName(Connection connection) {
        try {
            String product = connection.getMetaData().getDatabaseProductName();
            return product == null ? "" : product.toLowerCase(Locale.ROOT);
        } catch (Exception ignored) {
            return "";
        }
    }

    /**
     * 判断产品名称是否匹配任一关键字
     *
     * @param product  产品名称（小写）
     * @param keywords 关键字
     * @return 是否匹配
     */
    private static boolean productMatches(String product, String... keywords) {
        for (String keyword : keywords) {
            if (product.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 执行 SHOW CREATE TABLE/VIEW 并取 DDL 列
     * <p>
     * MySQL 系返回第 2 列（Create Table/Create View），单列驱动（如 ClickHouse）取第 1 列。
     *
     * @param connection 连接
     * @param sql        SQL
     * @return DDL，不支持或失败时返回 null
     */
    private String queryShowCreate(Connection connection, String sql) {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                int count = resultSet.getMetaData().getColumnCount();
                if (count >= 2) {
                    String value = resultSet.getString(2);
                    if (StringUtil.isNotBlank(value)) {
                        return value;
                    }
                }
                if (count >= 1) {
                    String value = resultSet.getString(1);
                    if (StringUtil.isNotBlank(value)) {
                        return value;
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC SHOW CREATE unavailable: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 查询 SQLite 对象建表/建视图语句
     *
     * @param connection 连接
     * @param type       对象类型（table/view）
     * @param name       对象名称
     * @return SQL，失败时返回 null
     */
    private String sqliteObjectSql(Connection connection, String type, String name) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT sql FROM sqlite_master WHERE type = ? AND name = ?")) {
            statement.setString(1, type);
            statement.setString(2, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    String sql = getString(resultSet, "sql");
                    if (StringUtil.isNotBlank(sql)) {
                        return sql;
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC sqlite_master unavailable: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 查询表建表语句（DDL）
     * <p>
     * 优先使用数据库原生 SHOW CREATE TABLE（MySQL 系、ClickHouse）或 SQLite 系统表，
     * 否则按标准 JDBC 元数据合成 CREATE TABLE（字段、类型、默认值、非空、主键，并附加索引语句）。
     *
     * @param connection 连接
     * @param catalog    catalog
     * @param schema     schema
     * @param tableName  表名称
     * @return 建表语句，无法获取时返回 null
     */
    private String tableCreateDdl(Connection connection, String catalog, String schema, String tableName) {
        if (StringUtil.isBlank(tableName)) {
            return null;
        }
        try {
            String product = productName(connection);
            boolean mysqlLike = productMatches(product, "mysql", "mariadb", "tidb", "oceanbase",
                    "starrocks", "doris", "polardb");
            if (mysqlLike || product.contains("clickhouse")) {
                String ddl = this.queryShowCreate(connection,
                        "SHOW CREATE TABLE " + this.tableQualified(catalog, schema, tableName));
                if (StringUtil.isNotBlank(ddl)) {
                    return ddl;
                }
            }
            if (product.contains("sqlite")) {
                String ddl = this.sqliteObjectSql(connection, "table", tableName);
                if (StringUtil.isNotBlank(ddl)) {
                    return ddl;
                }
            }
            return this.buildTableDdl(catalog, schema, tableName, mysqlLike);
        } catch (Exception ex) {
            JulLog.debug("JDBC table DDL unavailable for {}: {}", tableName, ex.getMessage());
            return null;
        }
    }

    /**
     * 按标准 JDBC 元数据合成建表语句
     *
     * @param catalog   catalog
     * @param schema    schema
     * @param tableName 表名称
     * @param mysqlLike 是否 MySQL 系（用于 AUTO_INCREMENT 输出）
     * @return 建表语句，无字段时返回 null
     */
    private String buildTableDdl(String catalog, String schema, String tableName, boolean mysqlLike) {
        List<? extends DBColumn> columns;
        try {
            columns = this.selectColumns(new DBColumnSelectParam(catalog, schema, tableName));
        } catch (Exception ex) {
            JulLog.debug("JDBC synthesize table DDL failed: {}", ex.getMessage());
            return null;
        }
        if (CollectionUtil.isEmpty(columns)) {
            return null;
        }
        StringBuilder builder = new StringBuilder("CREATE TABLE ")
                .append(this.tableQualified(catalog, schema, tableName)).append(" (\n");
        List<String> primaryKeys = new ArrayList<>();
        for (int i = 0; i < columns.size(); i++) {
            DBColumn column = columns.get(i);
            if (i > 0) {
                builder.append(",\n");
            }
            builder.append("    ").append(this.quote(column.getName()))
                    .append(' ').append(this.ddlColumnType(column));
            if (!column.isNullable()) {
                builder.append(" NOT NULL");
            }
            Object defaultValue = column.getDefaultValue();
            if (defaultValue != null && StringUtil.isNotBlank(defaultValue.toString())) {
                builder.append(" DEFAULT ").append(defaultValue);
            }
            if (mysqlLike && column.isAutoIncrement()) {
                builder.append(" AUTO_INCREMENT");
            }
            if (column.isPrimaryKey()) {
                primaryKeys.add(column.getName());
            }
        }
        if (!primaryKeys.isEmpty()) {
            builder.append(",\n    PRIMARY KEY (");
            for (int i = 0; i < primaryKeys.size(); i++) {
                if (i > 0) {
                    builder.append(", ");
                }
                builder.append(this.quote(primaryKeys.get(i)));
            }
            builder.append(')');
        }
        builder.append("\n)");
        // 附加索引语句，使表 DDL 包含索引信息
        try {
            DBIndexSelectParam indexParam = new DBIndexSelectParam(catalog, schema, null);
            indexParam.setTableName(tableName);
            List<DBIndex> indexes = this.selectIndexes(indexParam);
            for (DBIndex index : indexes) {
                String indexDdl = this.selectIndexDefinition(index);
                if (StringUtil.isNotBlank(indexDdl)) {
                    builder.append(";\n").append(indexDdl);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC table DDL indexes unavailable: {}", ex.getMessage());
        }
        return builder.toString();
    }

    /**
     * 生成字段 DDL 类型（含长度与小数位）
     *
     * @param column 字段
     * @return 类型
     */
    private String ddlColumnType(DBColumn column) {
        String type = column.getType();
        if (StringUtil.isBlank(type)) {
            return "VARCHAR";
        }
        String upper = type.toUpperCase(Locale.ROOT);
        Integer size = column.getSize();
        Integer digits = column.getDigits();
        boolean sized = (upper.contains("CHAR") && !upper.contains("TEXT") && !upper.contains("CLOB"))
                || upper.equals("BINARY") || upper.equals("VARBINARY")
                || upper.equals("DECIMAL") || upper.equals("NUMERIC")
                || upper.equals("NUMBER") || upper.equals("DEC");
        if (!sized || size == null || size <= 0) {
            return type;
        }
        StringBuilder builder = new StringBuilder(type).append('(').append(size);
        boolean decimal = upper.equals("DECIMAL") || upper.equals("NUMERIC")
                || upper.equals("NUMBER") || upper.equals("DEC");
        if (decimal && digits != null && digits > 0) {
            builder.append(',').append(digits);
        }
        return builder.append(')').toString();
    }

    /**
     * 填充视图定义与建视图语句
     *
     * @param connection 连接
     * @param catalog    catalog
     * @param schema     schema
     * @param view       视图对象
     */
    private void fillViewDdl(Connection connection, String catalog, String schema, DBViewBase view) {
        try {
            String definition = this.viewSelectDefinition(connection, catalog, schema, view.getName());
            String createDefinition = this.viewCreateDdl(connection, catalog, schema, view.getName(), definition);
            view.setDefinition(definition);
            view.setCreateDefinition(createDefinition);
        } catch (Exception ex) {
            JulLog.debug("JDBC view DDL unavailable for {}: {}", view.getName(), ex.getMessage());
        }
    }

    /**
     * 查询视图定义文本（标准 SQL INFORMATION_SCHEMA.VIEWS，SQLite 回退 sqlite_master）
     *
     * @param connection 连接
     * @param catalog    catalog
     * @param schema     schema
     * @param viewName   视图名称
     * @return 视图定义文本，无法获取时返回 null
     */
    private String viewSelectDefinition(Connection connection, String catalog, String schema, String viewName) {
        if (StringUtil.isBlank(viewName)) {
            return null;
        }
        String scope = this.routineScope(catalog, schema);
        try {
            StringBuilder sql = new StringBuilder(
                    "SELECT VIEW_DEFINITION FROM INFORMATION_SCHEMA.VIEWS WHERE TABLE_NAME = ?");
            if (StringUtil.isNotBlank(scope)) {
                sql.append(" AND TABLE_SCHEMA = ?");
            }
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                statement.setString(1, viewName);
                if (StringUtil.isNotBlank(scope)) {
                    statement.setString(2, scope);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        String value = getString(resultSet, "VIEW_DEFINITION");
                        if (StringUtil.isNotBlank(value)) {
                            return value;
                        }
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC INFORMATION_SCHEMA.VIEWS unavailable: {}", ex.getMessage());
        }
        if (productName(connection).contains("sqlite")) {
            return this.sqliteObjectSql(connection, "view", viewName);
        }
        return null;
    }

    /**
     * 生成建视图语句
     * <p>
     * MySQL 系优先使用 SHOW CREATE VIEW（保留完整语法），其他数据库按视图定义合成
     * {@code CREATE OR REPLACE VIEW <限定名> AS <定义>}。
     *
     * @param connection 连接
     * @param catalog    catalog
     * @param schema     schema
     * @param viewName   视图名称
     * @param definition 视图定义文本
     * @return 建视图语句，无法获取时返回 null
     */
    private String viewCreateDdl(Connection connection, String catalog, String schema, String viewName,
                                 String definition) {
        String product = productName(connection);
        String qualified = this.tableQualified(catalog, schema, viewName);
        if (productMatches(product, "mysql", "mariadb", "tidb", "oceanbase",
                "starrocks", "doris", "polardb")) {
            String ddl = this.queryShowCreate(connection, "SHOW CREATE VIEW " + qualified);
            if (StringUtil.isNotBlank(ddl)) {
                return ddl;
            }
        }
        if (product.contains("sqlite")) {
            String ddl = this.sqliteObjectSql(connection, "view", viewName);
            if (StringUtil.isNotBlank(ddl)) {
                return ddl;
            }
        }
        if (StringUtil.isBlank(definition)) {
            return null;
        }
        String text = definition.trim();
        while (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        if (StringUtil.isBlank(text)) {
            return null;
        }
        if (text.toUpperCase(Locale.ROOT).startsWith("CREATE ")) {
            return text;
        }
        String prefix = productMatches(product, "sql server", "sqlserver")
                ? "CREATE VIEW " : "CREATE OR REPLACE VIEW ";
        return prefix + qualified + " AS\n" + text;
    }

    /**
     * 查询建视图语句
     *
     * @param view 视图
     * @return 建视图语句
     */
    @Override
    public String showCreateView(DBView view) {
        if (view == null) {
            return null;
        }
        try {
            DBViewSelectParam param = this.viewParam(view.getDbName(), view.getSchema(), view.getName());
            DBView full = this.selectView(param);
            if (full != null) {
                return StringUtil.blankToDefault(full.getCreateDefinition(), full.getDefinition());
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC showCreateView failed: {}", ex.getMessage());
        }
        return StringUtil.blankToDefault(view.getCreateDefinition(), view.getDefinition());
    }

    // ===== 字段 =====

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        List<T> columns = new ArrayList<>();
        String tableName = param.getTableName();
        if (StringUtil.isBlank(tableName)) {
            return columns;
        }
        try {
            String catalog = this.scopeCatalog(param);
            String schema = this.scopeSchema(param);
            Connection connection = this.connection(catalog, schema);
            DatabaseMetaData metaData = connection.getMetaData();
            Set<String> primaryKeys = new HashSet<>(this.selectPrimaryKeys(catalog, schema, tableName));
            try (ResultSet resultSet = metaData.getColumns(catalog, schema, tableName, "%")) {
                while (resultSet.next()) {
                    JdbcColumn column = new JdbcColumn();
                    String columnName = getString(resultSet, "COLUMN_NAME");
                    String typeName = getString(resultSet, "TYPE_NAME");
                    Integer dataType = getInt(resultSet, "DATA_TYPE");
                    if (StringUtil.isBlank(typeName) && dataType != null) {
                        typeName = ShellJdbcColumnUtil.normalizeJdbcType(dataType);
                    }
                    column.setName(columnName);
                    column.setType(ShellJdbcColumnUtil.normalizeType(typeName));
                    if (dataType != null) {
                        // 字段能力按 JDBC 标准类型码动态推导，不再按方言枚举类型名
                        column.setJdbcType(dataType);
                    }
                    Integer size = ShellJdbcColumnUtil.parseSize(typeName);
                    if (size == null) {
                        size = getInt(resultSet, "COLUMN_SIZE");
                    }
                    column.setSize(size);
                    Integer digits = getInt(resultSet, "DECIMAL_DIGITS");
                    if (digits != null && digits > 0) {
                        column.setDigits(digits);
                    }
                    Integer position = getInt(resultSet, "ORDINAL_POSITION");
                    if (position != null) {
                        column.setPosition(position);
                    }
                    column.setDbName(getString(resultSet, "TABLE_CAT"));
                    if (StringUtil.isBlank(column.getDbName())) {
                        column.setDbName(catalog);
                    }
                    column.setSchema(getString(resultSet, "TABLE_SCHEM"));
                    if (StringUtil.isBlank(column.getSchema())) {
                        column.setSchema(schema);
                    }
                    column.setTableName(getString(resultSet, "TABLE_NAME"));
                    if (StringUtil.isBlank(column.getTableName())) {
                        column.setTableName(tableName);
                    }
                    Integer nullable = getInt(resultSet, "NULLABLE");
                    column.setNullable(nullable == null || nullable != DatabaseMetaData.columnNoNulls);
                    column.setDefaultValue(getString(resultSet, "COLUMN_DEF"));
                    column.setComment(getString(resultSet, "REMARKS"));
                    column.setAutoIncrement("YES".equalsIgnoreCase(getString(resultSet, "IS_AUTOINCREMENT")));
                    column.setGenerated("YES".equalsIgnoreCase(getString(resultSet, "IS_GENERATEDCOLUMN")));
                    column.setPrimaryKey(containsIgnoreCase(primaryKeys, columnName));
                    columns.add((T) column);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return columns;
    }

    /**
     * 查询视图字段
     * <p>
     * 标准 JDBC 中视图与表共用 {@link DatabaseMetaData#getColumns}，
     * 直接复用 {@link #selectColumns(DBColumnSelectParam)}，
     * 避免落入 {@link DBClient#viewColumns(DBColumnSelectParam)} 的空列表默认实现，
     * 导致视图记录页字段为空、页面空白。
     *
     * @param param 字段查询参数
     * @return 字段列表
     */
    @Override
    public List<? extends DBColumn> viewColumns(DBColumnSelectParam param) {
        return this.selectColumns(param);
    }

    /**
     * 忽略大小写判断集合是否包含指定值
     *
     * @param values 集合
     * @param value  值
     * @return 结果
     */
    private static boolean containsIgnoreCase(Set<String> values, String value) {
        if (value == null) {
            return false;
        }
        for (String item : values) {
            if (StringUtil.equalsIgnoreCase(item, value)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        String dbName = StringUtil.isBlank(object.getDbName()) ? this.currentCatalog() : object.getDbName();
        String schema = StringUtil.isBlank(object.getSchema()) ? this.currentSchema() : object.getSchema();
        return this.selectPrimaryKeys(dbName, schema, object.getName());
    }

    /**
     * 查询主键列
     *
     * @param catalog    catalog
     * @param schema     schema
     * @param tableName  表名称
     * @return 主键列列表
     */
    private List<String> selectPrimaryKeys(String catalog, String schema, String tableName) {
        List<String> keys = new ArrayList<>();
        if (StringUtil.isBlank(tableName)) {
            return keys;
        }
        try {
            Connection connection = this.connection(catalog, schema);
            List<Map.Entry<Integer, String>> ordered = new ArrayList<>();
            try (ResultSet resultSet = connection.getMetaData().getPrimaryKeys(catalog, schema, tableName)) {
                while (resultSet.next()) {
                    String columnName = getString(resultSet, "COLUMN_NAME");
                    Integer keySeq = getInt(resultSet, "KEY_SEQ");
                    if (StringUtil.isNotBlank(columnName)) {
                        ordered.add(Map.entry(keySeq == null ? 0 : keySeq, columnName));
                    }
                }
            }
            ordered.sort(Map.Entry.comparingByKey());
            for (Map.Entry<Integer, String> entry : ordered) {
                keys.add(entry.getValue());
            }
        } catch (Exception ex) {
            JulLog.warn("JDBC selectPrimaryKeys failed: {}", ex.getMessage());
        }
        return keys;
    }

    // ===== 索引、外键、触发器 =====

    /**
     * 查询作用域下的表名
     *
     * @param metaData 元数据
     * @param catalog  catalog
     * @param schema   schema
     * @return 表名列表
     * @throws Exception 异常
     */
    private List<String> metadataTables(DatabaseMetaData metaData, String catalog, String schema) throws Exception {
        List<String> tables = new ArrayList<>();
        // 不按驱动返回的 TABLE_TYPE 固定值过滤：部分驱动使用 BASE TABLE 等非标准类型名，
        // 统一由 Java 侧按类型含义筛选。
        try (ResultSet resultSet = metaData.getTables(catalog, schema, "%", null)) {
            while (resultSet.next()) {
                String type = getString(resultSet, "TABLE_TYPE");
                String upperType = type == null ? "" : type.toUpperCase(Locale.ROOT);
                if (!upperType.contains("TABLE") || upperType.contains("SYSTEM") || upperType.contains("VIEW")) {
                    continue;
                }
                String name = getString(resultSet, "TABLE_NAME");
                if (StringUtil.isNotBlank(name)) {
                    tables.add(name);
                }
            }
        }
        return tables;
    }

    /**
     * 判断两个字段列表是否按顺序忽略大小写相等
     *
     * @param left  列表 1
     * @param right 列表 2
     * @return 是否相等
     */
    private static boolean sameColumnsOrdered(List<String> left, List<String> right) {
        if (left == null || right == null || left.isEmpty() || left.size() != right.size()) {
            return false;
        }
        for (int i = 0; i < left.size(); i++) {
            if (!StringUtil.equalsIgnoreCase(left.get(i), right.get(i))) {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBIndex> List<T> selectIndexes(DBIndexSelectParam param) {
        List<T> indexes = new ArrayList<>();
        if (param == null) {
            return indexes;
        }
        try {
            String catalog = this.scopeCatalog(param);
            String schema = this.scopeSchema(param);
            Connection connection = this.connection(catalog, schema);
            DatabaseMetaData metaData = connection.getMetaData();
            String indexNameFilter = param.getIndexName();
            List<String> tables = new ArrayList<>();
            if (StringUtil.isNotBlank(param.getTableName())) {
                tables.add(param.getTableName());
            } else {
                tables.addAll(this.metadataTables(metaData, catalog, schema));
            }
            for (String tableName : tables) {
                List<String> primaryKeys = this.selectPrimaryKeys(catalog, schema, tableName);
                Map<String, JdbcIndexData> indexMap = new LinkedHashMap<>();
                try (ResultSet resultSet = metaData.getIndexInfo(catalog, schema, tableName, false, false)) {
                    while (resultSet.next()) {
                        short type = resultSet.getShort("TYPE");
                        if (type == DatabaseMetaData.tableIndexStatistic) {
                            continue;
                        }
                        String indexName = getString(resultSet, "INDEX_NAME");
                        if (StringUtil.isBlank(indexName)) {
                            continue;
                        }
                        if (StringUtil.isNotBlank(indexNameFilter)
                                && !StringUtil.equalsIgnoreCase(indexName, indexNameFilter)) {
                            continue;
                        }
                        JdbcIndexData data = indexMap.computeIfAbsent(indexName, key -> new JdbcIndexData());
                        data.nonUnique = resultSet.getBoolean("NON_UNIQUE");
                        data.type = type;
                        data.filter = getString(resultSet, "FILTER_CONDITION");
                        String columnName = getString(resultSet, "COLUMN_NAME");
                        if (StringUtil.isNotBlank(columnName)) {
                            Integer ordinal = getInt(resultSet, "ORDINAL_POSITION");
                            data.columns.put(ordinal == null ? data.columns.size() + 1 : ordinal, columnName);
                        }
                    }
                }
                int seq = 0;
                for (Map.Entry<String, JdbcIndexData> entry : indexMap.entrySet()) {
                    String indexName = entry.getKey();
                    JdbcIndexData data = entry.getValue();
                    List<String> columnNames = new ArrayList<>(data.columns.values());
                    if (columnNames.isEmpty()) {
                        continue;
                    }
                    // 主键索引不重复归入索引分组（与方言实现一致，指定索引名查询时保留）
                    if (StringUtil.isBlank(indexNameFilter) && sameColumnsOrdered(primaryKeys, columnNames)) {
                        continue;
                    }
                    DBIndexBase index = new DBIndexBase(DBDialect.JDBC);
                    index.setName(indexName);
                    index.setDbName(catalog);
                    index.setSchema(schema);
                    index.setTableName(tableName);
                    index.setType(DBIndex.TYPE_NORMAL);
                    index.setUnique(!data.nonUnique);
                    if (data.type == DatabaseMetaData.tableIndexHashed) {
                        index.setMethod("HASH");
                    } else if (data.type == DatabaseMetaData.tableIndexClustered) {
                        index.setMethod("CLUSTERED");
                    }
                    if (StringUtil.isNotBlank(data.filter)) {
                        index.setWhere(data.filter);
                    }
                    List<DBIndexColumn> indexColumns = new ArrayList<>();
                    for (String columnName : columnNames) {
                        indexColumns.add(new DBIndexColumn(columnName));
                    }
                    index.setColumns(indexColumns);
                    index.setSeqIndex(seq++);
                    indexes.add((T) index);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return indexes;
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return null;
        }
        String catalog = StringUtil.isNotBlank(object.getDbName()) ? object.getDbName() : this.currentCatalog();
        String schema = StringUtil.isNotBlank(object.getSchema()) ? object.getSchema() : this.currentSchema();
        DBIndex index = object;
        if (StringUtil.isBlank(index.getTableName()) || CollectionUtil.isEmpty(index.getColumns())) {
            DBIndexSelectParam param = new DBIndexSelectParam(catalog, schema, object.getName());
            param.setTableName(object.getTableName());
            List<DBIndex> found = this.selectIndexes(param);
            for (DBIndex item : found) {
                if (StringUtil.equalsIgnoreCase(item.getName(), object.getName())) {
                    index = item;
                    break;
                }
            }
        }
        if (StringUtil.isBlank(index.getTableName()) || CollectionUtil.isEmpty(index.getColumns())) {
            return null;
        }
        StringBuilder builder = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            builder.append("UNIQUE ");
        }
        builder.append("INDEX ").append(this.quote(index.getName()))
                .append(" ON ").append(this.tableQualified(catalog, schema, index.getTableName()))
                .append(" (");
        List<DBIndexColumn> columns = index.getColumns();
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            String columnName = columns.get(i).getColumnName();
            // 简单标识符按驱动引号包装，函数表达式等原样保留
            if (columnName != null && columnName.matches("[A-Za-z_][A-Za-z0-9_$]*")) {
                builder.append(this.quote(columnName));
            } else {
                builder.append(columnName);
            }
        }
        builder.append(')');
        if (StringUtil.isNotBlank(index.getWhere())) {
            builder.append(" WHERE ").append(index.getWhere());
        }
        return builder.toString();
    }

    /**
     * 将 JDBC 外键规则转换为通用策略名称
     *
     * @param rule JDBC 规则常量
     * @return 策略名称
     */
    private static String foreignKeyRule(short rule) {
        return switch (rule) {
            case DatabaseMetaData.importedKeyCascade -> "CASCADE";
            case DatabaseMetaData.importedKeyRestrict -> "RESTRICT";
            case DatabaseMetaData.importedKeySetNull -> "SET NULL";
            case DatabaseMetaData.importedKeySetDefault -> "SET DEFAULT";
            case DatabaseMetaData.importedKeyNoAction -> "NO ACTION";
            default -> "NO ACTION";
        };
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBForeignKey> List<T> selectForeignKeys(DBForeignKeySelectParam param) {
        List<T> foreignKeys = new ArrayList<>();
        if (param == null) {
            return foreignKeys;
        }
        try {
            String catalog = this.scopeCatalog(param);
            String schema = this.scopeSchema(param);
            Connection connection = this.connection(catalog, schema);
            DatabaseMetaData metaData = connection.getMetaData();
            List<String> tables = new ArrayList<>();
            if (StringUtil.isNotBlank(param.getTableName())) {
                tables.add(param.getTableName());
            } else {
                tables.addAll(this.metadataTables(metaData, catalog, schema));
            }
            for (String tableName : tables) {
                Map<String, JdbcForeignKeyData> foreignKeyMap = new LinkedHashMap<>();
                try (ResultSet resultSet = metaData.getImportedKeys(catalog, schema, tableName)) {
                    while (resultSet.next()) {
                        String fkName = getString(resultSet, "FK_NAME");
                        String pkTable = getString(resultSet, "PKTABLE_NAME");
                        String fkColumn = getString(resultSet, "FKCOLUMN_NAME");
                        if (StringUtil.isBlank(fkName)) {
                            fkName = (StringUtil.isBlank(pkTable) ? "fk" : "fk_" + pkTable) + "_" + fkColumn;
                        }
                        String key = fkName;
                        JdbcForeignKeyData data = foreignKeyMap.get(key);
                        if (data == null) {
                            data = new JdbcForeignKeyData();
                            data.fkTable = getString(resultSet, "FKTABLE_NAME");
                            data.fkCatalog = getString(resultSet, "FKTABLE_CAT");
                            data.fkSchema = getString(resultSet, "FKTABLE_SCHEM");
                            data.pkTable = pkTable;
                            data.pkCatalog = getString(resultSet, "PKTABLE_CAT");
                            foreignKeyMap.put(key, data);
                        }
                        short updateRule = resultSet.getShort("UPDATE_RULE");
                        short deleteRule = resultSet.getShort("DELETE_RULE");
                        data.updateRule = updateRule;
                        data.deleteRule = deleteRule;
                        Integer seq = getInt(resultSet, "KEY_SEQ");
                        int position = seq == null ? data.columns.size() + 1 : seq;
                        if (StringUtil.isNotBlank(fkColumn)) {
                            data.columns.put(position, fkColumn);
                        }
                        String pkColumn = getString(resultSet, "PKCOLUMN_NAME");
                        if (StringUtil.isNotBlank(pkColumn)) {
                            data.referencedColumns.put(position, pkColumn);
                        }
                    }
                }
                for (Map.Entry<String, JdbcForeignKeyData> entry : foreignKeyMap.entrySet()) {
                    JdbcForeignKeyData data = entry.getValue();
                    List<String> columns = new ArrayList<>(data.columns.values());
                    List<String> referencedColumns = new ArrayList<>(data.referencedColumns.values());
                    if (columns.isEmpty()) {
                        continue;
                    }
                    DBForeignKeyBase foreignKey = new DBForeignKeyBase(DBDialect.JDBC);
                    foreignKey.setName(entry.getKey());
                    foreignKey.setTableName(StringUtil.isNotBlank(data.fkTable) ? data.fkTable : tableName);
                    foreignKey.setDbName(StringUtil.isNotBlank(data.fkCatalog) ? data.fkCatalog : catalog);
                    foreignKey.setSchema(StringUtil.isNotBlank(data.fkSchema) ? data.fkSchema : schema);
                    foreignKey.setReferencedTable(data.pkTable);
                    foreignKey.setReferencedDatabase(StringUtil.isNotBlank(data.pkCatalog) ? data.pkCatalog : catalog);
                    foreignKey.setColumns(columns);
                    foreignKey.setReferencedColumns(referencedColumns);
                    foreignKey.setUpdatePolicy(foreignKeyRule(data.updateRule));
                    foreignKey.setDeletePolicy(foreignKeyRule(data.deleteRule));
                    foreignKeys.add((T) foreignKey);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return foreignKeys;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBTrigger> List<T> selectTriggers(DBTriggerSelectParam param) {
        List<T> triggers = new ArrayList<>();
        if (param == null) {
            return triggers;
        }
        // 标准 JDBC 没有触发器元数据 API，尝试查询 SQL 标准的 INFORMATION_SCHEMA.TRIGGERS，
        // 不支持该视图的数据库静默返回空列表。
        String schema = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : param.getDbName();
        try {
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            StringBuilder sql = new StringBuilder("""
                    SELECT TRIGGER_NAME, TRIGGER_SCHEMA, EVENT_MANIPULATION, EVENT_OBJECT_TABLE, ACTION_STATEMENT, ACTION_TIMING
                    FROM INFORMATION_SCHEMA.TRIGGERS
                    WHERE 1 = 1""");
            List<Object> args = new ArrayList<>();
            if (StringUtil.isNotBlank(schema)) {
                sql.append(" AND TRIGGER_SCHEMA = ?");
                args.add(schema);
            }
            if (StringUtil.isNotBlank(param.getTableName())) {
                sql.append(" AND EVENT_OBJECT_TABLE = ?");
                args.add(param.getTableName());
            }
            if (StringUtil.isNotBlank(param.getTriggerName())) {
                sql.append(" AND TRIGGER_NAME = ?");
                args.add(param.getTriggerName());
            }
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < args.size(); i++) {
                    statement.setObject(i + 1, args.get(i));
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        DBTriggerBase trigger = new DBTriggerBase(DBDialect.JDBC);
                        trigger.setName(getString(resultSet, "TRIGGER_NAME"));
                        trigger.setTableName(getString(resultSet, "EVENT_OBJECT_TABLE"));
                        trigger.setDbName(param.getDbName());
                        String triggerSchema = getString(resultSet, "TRIGGER_SCHEMA");
                        trigger.setSchema(StringUtil.isNotBlank(triggerSchema) ? triggerSchema : param.getSchema());
                        String timing = getString(resultSet, "ACTION_TIMING");
                        String manipulation = getString(resultSet, "EVENT_MANIPULATION");
                        if (StringUtil.isNotBlank(timing) && StringUtil.isNotBlank(manipulation)) {
                            trigger.setPolicy(timing, manipulation);
                        }
                        trigger.setDefinition(getString(resultSet, "ACTION_STATEMENT"));
                        triggers.add((T) trigger);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC trigger metadata unavailable: {}", ex.getMessage());
        }
        return triggers;
    }

    // ===== 例程（函数、过程） =====

    /**
     * 例程 SQL 元数据行
     *
     * @param name         例程名称
     * @param specificName 具体名称
     * @param definition   例程定义
     */
    private record JdbcRoutineRow(String name, String specificName, String definition) {
    }

    /**
     * 构造例程查询作用域名称（模式优先，无模式层级时取库名）
     *
     * @param catalog 库名称
     * @param schema  模式名称
     * @return 作用域名称，无法确定时返回null
     */
    private String routineScope(String catalog, String schema) {
        if (StringUtil.isNotBlank(schema)) {
            return schema;
        }
        if (this.supportSchemas()) {
            String current = this.currentSchema();
            if (StringUtil.isNotBlank(current)) {
                return current;
            }
        }
        return catalog;
    }

    /**
     * 通过标准 SQL 查询例程清单与定义（INFORMATION_SCHEMA.ROUTINES）
     *
     * @param catalog     catalog
     * @param schema      schema
     * @param routineType 例程类型（FUNCTION/PROCEDURE）
     * @return 例程行列表
     */
    private List<JdbcRoutineRow> selectRoutineRows(String catalog, String schema, String routineType) {
        List<JdbcRoutineRow> rows = new ArrayList<>();
        try {
            Connection connection = this.connection(catalog, schema);
            StringBuilder sql = new StringBuilder("""
                    SELECT ROUTINE_NAME, SPECIFIC_NAME, ROUTINE_DEFINITION
                    FROM INFORMATION_SCHEMA.ROUTINES
                    WHERE ROUTINE_TYPE = ?""");
            List<Object> args = new ArrayList<>();
            args.add(routineType);
            String scope = this.routineScope(catalog, schema);
            if (StringUtil.isNotBlank(scope)) {
                sql.append(" AND ROUTINE_SCHEMA = ?");
                args.add(scope);
            }
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < args.size(); i++) {
                    statement.setObject(i + 1, args.get(i));
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String name = getString(resultSet, "ROUTINE_NAME");
                        if (StringUtil.isBlank(name)) {
                            continue;
                        }
                        rows.add(new JdbcRoutineRow(name,
                                getString(resultSet, "SPECIFIC_NAME"),
                                getString(resultSet, "ROUTINE_DEFINITION")));
                    }
                }
            }
        } catch (Exception ex) {
            // 不支持标准 INFORMATION_SCHEMA.ROUTINES 的驱动（如 SQLite）静默降级
            JulLog.debug("JDBC INFORMATION_SCHEMA.ROUTINES unavailable: {}", ex.getMessage());
        }
        return rows;
    }

    /**
     * 例程匹配键
     *
     * @param name         例程名称
     * @param specificName 具体名称
     * @return 匹配键
     */
    private static String routineKey(String name, String specificName) {
        return StringUtil.isNotBlank(specificName)
                ? "S:" + specificName
                : "N:" + (name == null ? "" : name.toLowerCase(Locale.ROOT));
    }

    /**
     * 在已收集的例程中查找与 SQL 元数据行匹配的对象
     *
     * @param values 已收集的例程
     * @param row    元数据行
     * @param <R>    例程类型
     * @return 匹配对象，未找到返回null
     */
    private static <R extends DBRoutine> R findRoutine(java.util.Collection<R> values, JdbcRoutineRow row) {
        String key = routineKey(row.name(), row.specificName());
        for (R item : values) {
            if (key.equals(routineKey(item.getName(), item.getSpecificName()))) {
                return item;
            }
        }
        if (StringUtil.isNotBlank(row.specificName())) {
            for (R item : values) {
                if (StringUtil.equalsIgnoreCase(item.getName(), row.name())
                        && StringUtil.equalsIgnoreCase(item.getSpecificName(), row.specificName())) {
                    return item;
                }
            }
        } else {
            for (R item : values) {
                if (StringUtil.equalsIgnoreCase(item.getName(), row.name())) {
                    return item;
                }
            }
        }
        return null;
    }

    /**
     * 判断例程名称/具体名称是否命中 SQL 元数据行
     *
     * @param rows         元数据行列表
     * @param name         例程名称
     * @param specificName 具体名称
     * @return 是否命中
     */
    private static boolean matchesRoutine(List<JdbcRoutineRow> rows, String name, String specificName) {
        for (JdbcRoutineRow row : rows) {
            if (StringUtil.isNotBlank(specificName) && StringUtil.isNotBlank(row.specificName())) {
                if (StringUtil.equalsIgnoreCase(specificName, row.specificName())) {
                    return true;
                }
            } else if (StringUtil.equalsIgnoreCase(name, row.name())) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBFunction> List<T> selectFunctions(DBFunctionSelectParam param) {
        List<DBFunction> functions = new ArrayList<>();
        if (param == null) {
            return (List<T>) functions;
        }
        String catalog = this.scopeCatalog(param);
        String schema = this.scopeSchema(param);
        String functionName = param.getFunctionName();
        String pattern = StringUtil.isBlank(functionName) ? "%" : functionName;
        List<JdbcRoutineRow> functionRows = this.selectRoutineRows(catalog, schema, "FUNCTION");
        List<JdbcRoutineRow> procedureRows = this.selectRoutineRows(catalog, schema, "PROCEDURE");
        Map<String, DBFunctionBase> map = new LinkedHashMap<>();
        try {
            Connection connection = this.connection(catalog, schema);
            try (ResultSet resultSet = connection.getMetaData().getFunctions(catalog, schema, pattern)) {
                while (resultSet.next()) {
                    String name = getString(resultSet, "FUNCTION_NAME");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(functionName) && !StringUtil.equalsIgnoreCase(name, functionName)) {
                        continue;
                    }
                    String specificName = getString(resultSet, "SPECIFIC_NAME");
                    // 部分驱动（如 MySQL）的 getFunctions 会混入过程，按标准 SQL 分类过滤
                    if (matchesRoutine(procedureRows, name, specificName)
                            && !matchesRoutine(functionRows, name, specificName)) {
                        continue;
                    }
                    DBFunctionBase function = new DBFunctionBase(DBDialect.JDBC);
                    function.setName(name);
                    String cat = getString(resultSet, "FUNCTION_CAT");
                    String sch = getString(resultSet, "FUNCTION_SCHEM");
                    function.setDbName(StringUtil.isNotBlank(cat) ? cat : catalog);
                    function.setSchema(StringUtil.isNotBlank(sch) ? sch : schema);
                    function.setComment(getString(resultSet, "REMARKS"));
                    function.setSpecificName(specificName);
                    map.put(routineKey(name, function.getSpecificName()), function);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC getFunctions failed: {}", ex.getMessage());
        }
        // 标准 SQL 补充：部分驱动（如 MySQL 旧版）未实现 getFunctions，或需要回读例程定义
        for (JdbcRoutineRow row : functionRows) {
            if (StringUtil.isNotBlank(functionName) && !StringUtil.equalsIgnoreCase(row.name(), functionName)) {
                continue;
            }
            DBFunctionBase function = findRoutine(map.values(), row);
            if (function == null) {
                function = new DBFunctionBase(DBDialect.JDBC);
                function.setName(row.name());
                function.setDbName(catalog);
                function.setSchema(schema);
                function.setSpecificName(row.specificName());
                map.put(routineKey(row.name(), row.specificName()), function);
            }
            if (StringUtil.isNotBlank(row.definition()) && StringUtil.isBlank(function.getDefinition())) {
                function.setDefinition(row.definition());
            }
        }
        for (DBFunctionBase function : map.values()) {
            if (StringUtil.isNotBlank(param.getSpecificName())
                    && !StringUtil.equalsIgnoreCase(param.getSpecificName(), function.getSpecificName())) {
                continue;
            }
            functions.add(function);
        }
        functions.sort(Comparator.comparing(DBFunction::getName, Comparator.nullsLast(String::compareToIgnoreCase)));
        return (List<T>) functions;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBFunction> T selectFunction(DBFunctionSelectParam param) {
        if (param == null) {
            return null;
        }
        List<T> functions = this.selectFunctions(param);
        if (CollectionUtil.isEmpty(functions)) {
            return null;
        }
        String specificName = param.getSpecificName();
        if (StringUtil.isNotBlank(specificName)) {
            for (T function : functions) {
                if (function instanceof DBRoutine routine
                        && StringUtil.equalsIgnoreCase(routine.getSpecificName(), specificName)) {
                    return function;
                }
            }
        }
        return functions.getFirst();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBProcedure> List<T> selectProcedures(DBProcedureSelectParam param) {
        List<DBProcedure> procedures = new ArrayList<>();
        if (param == null) {
            return (List<T>) procedures;
        }
        String catalog = this.scopeCatalog(param);
        String schema = this.scopeSchema(param);
        String procedureName = param.getProcedureName();
        String pattern = StringUtil.isBlank(procedureName) ? "%" : procedureName;
        List<JdbcRoutineRow> functionRows = this.selectRoutineRows(catalog, schema, "FUNCTION");
        List<JdbcRoutineRow> procedureRows = this.selectRoutineRows(catalog, schema, "PROCEDURE");
        Map<String, DBProcedureBase> map = new LinkedHashMap<>();
        try {
            Connection connection = this.connection(catalog, schema);
            try (ResultSet resultSet = connection.getMetaData().getProcedures(catalog, schema, pattern)) {
                while (resultSet.next()) {
                    String name = getString(resultSet, "PROCEDURE_NAME");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(procedureName) && !StringUtil.equalsIgnoreCase(name, procedureName)) {
                        continue;
                    }
                    String specificName = getString(resultSet, "SPECIFIC_NAME");
                    // 部分驱动（如 MySQL）的 getProcedures 会混入函数，按标准 SQL 分类过滤
                    if (matchesRoutine(functionRows, name, specificName)
                            && !matchesRoutine(procedureRows, name, specificName)) {
                        continue;
                    }
                    DBProcedureBase procedure = new DBProcedureBase(DBDialect.JDBC);
                    procedure.setName(name);
                    String cat = getString(resultSet, "PROCEDURE_CAT");
                    String sch = getString(resultSet, "PROCEDURE_SCHEM");
                    procedure.setDbName(StringUtil.isNotBlank(cat) ? cat : catalog);
                    procedure.setSchema(StringUtil.isNotBlank(sch) ? sch : schema);
                    procedure.setComment(getString(resultSet, "REMARKS"));
                    procedure.setSpecificName(specificName);
                    map.put(routineKey(name, procedure.getSpecificName()), procedure);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC getProcedures failed: {}", ex.getMessage());
        }
        for (JdbcRoutineRow row : procedureRows) {
            if (StringUtil.isNotBlank(procedureName) && !StringUtil.equalsIgnoreCase(row.name(), procedureName)) {
                continue;
            }
            DBProcedureBase procedure = findRoutine(map.values(), row);
            if (procedure == null) {
                procedure = new DBProcedureBase(DBDialect.JDBC);
                procedure.setName(row.name());
                procedure.setDbName(catalog);
                procedure.setSchema(schema);
                procedure.setSpecificName(row.specificName());
                map.put(routineKey(row.name(), row.specificName()), procedure);
            }
            if (StringUtil.isNotBlank(row.definition()) && StringUtil.isBlank(procedure.getDefinition())) {
                procedure.setDefinition(row.definition());
            }
        }
        for (DBProcedureBase procedure : map.values()) {
            if (StringUtil.isNotBlank(param.getSpecificName())
                    && !StringUtil.equalsIgnoreCase(param.getSpecificName(), procedure.getSpecificName())) {
                continue;
            }
            procedures.add(procedure);
        }
        procedures.sort(Comparator.comparing(DBProcedure::getName, Comparator.nullsLast(String::compareToIgnoreCase)));
        return (List<T>) procedures;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBProcedure> T selectProcedure(DBProcedureSelectParam param) {
        if (param == null) {
            return null;
        }
        List<T> procedures = this.selectProcedures(param);
        if (CollectionUtil.isEmpty(procedures)) {
            return null;
        }
        String specificName = param.getSpecificName();
        if (StringUtil.isNotBlank(specificName)) {
            for (T procedure : procedures) {
                if (procedure instanceof DBRoutine routine
                        && StringUtil.equalsIgnoreCase(routine.getSpecificName(), specificName)) {
                    return procedure;
                }
            }
        }
        return procedures.getFirst();
    }

    // ===== 类型 =====

    /**
     * 将 JDBC 类型代码映射为对象类型名称
     *
     * @param dataType JDBC 类型代码
     * @return 对象类型名称，未知返回null
     */
    private static String jdbcTypeObjectType(Integer dataType) {
        if (dataType == null) {
            return null;
        }
        return switch (dataType) {
            case Types.DISTINCT -> "DISTINCT";
            case Types.STRUCT -> "STRUCTURED";
            default -> null;
        };
    }

    /**
     * 按名称收集类型对象（已存在时仅补齐对象类型）
     *
     * @param map        类型集合
     * @param name       类型名称
     * @param catalog    库名称
     * @param schema     模式名称
     * @param objectType 对象类型
     * @return 类型对象
     */
    private static DBTypeBase collectType(Map<String, DBTypeBase> map, String name,
                                          String catalog, String schema, String objectType) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        String key = name.toLowerCase(Locale.ROOT);
        DBTypeBase existing = map.get(key);
        if (existing != null) {
            if (StringUtil.isBlank(existing.getObjectType()) && StringUtil.isNotBlank(objectType)) {
                existing.setObjectType(objectType);
            }
            return existing;
        }
        DBTypeBase type = new DBTypeBase(DBDialect.JDBC);
        type.setName(name);
        type.setDbName(catalog);
        type.setSchema(schema);
        if (StringUtil.isNotBlank(objectType)) {
            type.setObjectType(objectType);
        }
        map.put(key, type);
        return type;
    }

    /**
     * 查询作用域内表与视图名称（用于过滤表/视图自动生成的行类型）
     *
     * @param metaData 元数据
     * @param catalog  catalog
     * @param schema   schema
     * @return 表与视图名称集合
     */
    private Set<String> metadataTableOrViewNames(DatabaseMetaData metaData, String catalog, String schema) {
        Set<String> names = new HashSet<>();
        try (ResultSet resultSet = metaData.getTables(catalog, schema, "%", null)) {
            while (resultSet.next()) {
                String type = getString(resultSet, "TABLE_TYPE");
                String upperType = type == null ? "" : type.toUpperCase(Locale.ROOT);
                if (upperType.contains("SYSTEM")) {
                    continue;
                }
                if (upperType.contains("TABLE") || upperType.contains("VIEW")) {
                    String name = getString(resultSet, "TABLE_NAME");
                    if (StringUtil.isNotBlank(name)) {
                        names.add(name.toLowerCase(Locale.ROOT));
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return names;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBType> List<T> selectTypes(DBTypeSelectParam param) {
        List<DBType> types = new ArrayList<>();
        if (param == null) {
            return (List<T>) types;
        }
        String catalog = this.scopeCatalog(param);
        String schema = this.scopeSchema(param);
        String typeName = param.getTypeName();
        String scope = this.routineScope(catalog, schema);
        Map<String, DBTypeBase> map = new LinkedHashMap<>();
        // 1. 标准 JDBC 元数据：DatabaseMetaData#getUDTs
        try {
            Connection connection = this.connection(catalog, schema);
            DatabaseMetaData metaData = connection.getMetaData();
            Set<String> tableOrViewNames = this.metadataTableOrViewNames(metaData, catalog, schema);
            try (ResultSet resultSet = metaData.getUDTs(catalog, schema, "%", null)) {
                while (resultSet.next()) {
                    String name = getString(resultSet, "TYPE_NAME");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(typeName) && !StringUtil.equalsIgnoreCase(name, typeName)) {
                        continue;
                    }
                    // 部分驱动会把表/视图对应的行类型也作为 UDT 返回，过滤掉避免与表重名
                    if (tableOrViewNames.contains(name.toLowerCase(Locale.ROOT))) {
                        continue;
                    }
                    String cat = getString(resultSet, "TYPE_CAT");
                    String sch = getString(resultSet, "TYPE_SCHEM");
                    Integer dataType = getInt(resultSet, "DATA_TYPE");
                    collectType(map, name,
                            StringUtil.isNotBlank(cat) ? cat : catalog,
                            StringUtil.isNotBlank(sch) ? sch : schema,
                            jdbcTypeObjectType(dataType));
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC getUDTs failed: {}", ex.getMessage());
        }
        // 2. 标准 SQL 补充：INFORMATION_SCHEMA.USER_DEFINED_TYPES / DOMAINS / COLUMNS 中隐含的用户类型
        try {
            Connection connection = this.connection(catalog, schema);
            String scopeFilter = StringUtil.isNotBlank(scope) ? scope : null;
            // USER_DEFINED_TYPES（标准 SQL 视图，部分方言只包含结构化/区分类型）
            try {
                StringBuilder sql = new StringBuilder(
                        "SELECT USER_DEFINED_TYPE_NAME FROM INFORMATION_SCHEMA.USER_DEFINED_TYPES WHERE 1 = 1");
                List<Object> args = new ArrayList<>();
                if (scopeFilter != null) {
                    sql.append(" AND USER_DEFINED_TYPE_SCHEMA = ?");
                    args.add(scopeFilter);
                }
                if (StringUtil.isNotBlank(typeName)) {
                    sql.append(" AND USER_DEFINED_TYPE_NAME = ?");
                    args.add(typeName);
                }
                try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                    for (int i = 0; i < args.size(); i++) {
                        statement.setObject(i + 1, args.get(i));
                    }
                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            collectType(map, getString(resultSet, "USER_DEFINED_TYPE_NAME"), catalog, schema, null);
                        }
                    }
                }
            } catch (Exception ignored) {
                // 视图不存在或列名不同则跳过
            }
            // DOMAINS（标准 SQL 域）
            try {
                StringBuilder sql = new StringBuilder("""
                        SELECT DOMAIN_NAME, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, NUMERIC_PRECISION, NUMERIC_SCALE, DOMAIN_DEFAULT
                        FROM INFORMATION_SCHEMA.DOMAINS WHERE 1 = 1""");
                List<Object> args = new ArrayList<>();
                if (scopeFilter != null) {
                    sql.append(" AND DOMAIN_SCHEMA = ?");
                    args.add(scopeFilter);
                }
                if (StringUtil.isNotBlank(typeName)) {
                    sql.append(" AND DOMAIN_NAME = ?");
                    args.add(typeName);
                }
                try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                    for (int i = 0; i < args.size(); i++) {
                        statement.setObject(i + 1, args.get(i));
                    }
                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            String name = getString(resultSet, "DOMAIN_NAME");
                            DBTypeBase type = collectType(map, name, catalog, schema, "DOMAIN");
                            if (type == null) {
                                continue;
                            }
                            // 标准 JDBC 可能把域归类为 DISTINCT，标准 SQL 明确为 DOMAIN 时以标准 SQL 为准
                            type.setObjectType("DOMAIN");
                            if (StringUtil.isBlank(type.getCreateDefinition())) {
                                String definition = this.domainDefinition(name, schema,
                                        getString(resultSet, "DATA_TYPE"),
                                        getInt(resultSet, "CHARACTER_MAXIMUM_LENGTH"),
                                        getInt(resultSet, "NUMERIC_PRECISION"),
                                        getInt(resultSet, "NUMERIC_SCALE"),
                                        getString(resultSet, "DOMAIN_DEFAULT"));
                                if (definition != null) {
                                    type.setCreateDefinition(definition);
                                }
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
                // 视图不存在或列名不同则跳过
            }
            // COLUMNS 中引用的用户自定义类型（可发现标准 JDBC 未返回的枚举等类型）
            try {
                StringBuilder sql = new StringBuilder("""
                        SELECT DISTINCT UDT_NAME FROM INFORMATION_SCHEMA.COLUMNS
                        WHERE DATA_TYPE = 'USER-DEFINED' AND UDT_NAME IS NOT NULL""");
                List<Object> args = new ArrayList<>();
                if (scopeFilter != null) {
                    sql.append(" AND UDT_SCHEMA = ?");
                    args.add(scopeFilter);
                }
                if (StringUtil.isNotBlank(typeName)) {
                    sql.append(" AND UDT_NAME = ?");
                    args.add(typeName);
                }
                try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                    for (int i = 0; i < args.size(); i++) {
                        statement.setObject(i + 1, args.get(i));
                    }
                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            collectType(map, getString(resultSet, "UDT_NAME"), catalog, schema, null);
                        }
                    }
                }
            } catch (Exception ignored) {
                // 视图不存在或列名不同则跳过
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC INFORMATION_SCHEMA types unavailable: {}", ex.getMessage());
        }
        // 3. PostgreSQL 系（PostgreSQL/Kingbase/openGauss）目录补充：标准 SQL 未提供枚举定义与复合类型定义
        try {
            Connection connection = this.connection(catalog, schema);
            this.enrichTypesFromCatalog(connection, catalog, schema, scope, typeName, map);
        } catch (Exception ex) {
            JulLog.debug("JDBC catalog type enrichment unavailable: {}", ex.getMessage());
        }
        types.addAll(map.values());
        types.sort(Comparator.comparing(DBType::getName, Comparator.nullsLast(String::compareToIgnoreCase)));
        return (List<T>) types;
    }

    /**
     * 构建标准 SQL 域定义
     *
     * @param name            域名称
     * @param schema          模式名称
     * @param dataType        数据类型
     * @param charLength      字符长度
     * @param precision       数值精度
     * @param scale           数值小数位
     * @param domainDefault   默认值
     * @return 建域语句，无法构建时返回null
     */
    private String domainDefinition(String name, String schema, String dataType,
                                    Integer charLength, Integer precision, Integer scale,
                                    String domainDefault) {
        if (StringUtil.isBlank(name) || StringUtil.isBlank(dataType)) {
            return null;
        }
        StringBuilder builder = new StringBuilder("CREATE DOMAIN ").append(this.typeQualified(schema, name))
                .append(" AS ").append(dataType.trim());
        if (charLength != null) {
            builder.append('(').append(charLength).append(')');
        } else if (precision != null) {
            builder.append('(').append(precision);
            if (scale != null && scale > 0) {
                builder.append(", ").append(scale);
            }
            builder.append(')');
        }
        if (StringUtil.isNotBlank(domainDefault)) {
            builder.append(" DEFAULT ").append(domainDefault);
        }
        return builder.toString();
    }

    /**
     * 构建类型限定名称（模式优先，无模式时仅名称）
     *
     * @param schema 模式名称
     * @param name   类型名称
     * @return 限定名称
     */
    private String typeQualified(String schema, String name) {
        if (StringUtil.isNotBlank(schema)) {
            return this.qualified(null, schema, name);
        }
        return this.quote(name);
    }

    /**
     * 从 PostgreSQL 系目录补充类型对象类型与建类型语句
     * <p>
     * 标准 SQL 的 USER_DEFINED_TYPES/DOMAINS 不包含枚举定义，JDBC 的 getUDTs
     * 也无法完整返回复合类型定义。PostgreSQL 系具备 pg_catalog，可据此补全；
     * 其他数据库执行该查询失败后静默忽略。
     *
     * @param connection 连接
     * @param catalog    库名称
     * @param schema     模式名称
     * @param scope      作用域名（模式或库）
     * @param typeName   类型名称过滤条件
     * @param map        类型集合
     */
    private void enrichTypesFromCatalog(Connection connection, String catalog, String schema,
                                        String scope, String typeName, Map<String, DBTypeBase> map) {
        if (StringUtil.isBlank(scope)) {
            return;
        }
        String sql = """
                SELECT t.typname AS type_name,
                       CASE t.typtype
                           WHEN 'e' THEN 'ENUM'
                           WHEN 'd' THEN 'DOMAIN'
                           WHEN 'c' THEN 'STRUCTURED'
                           WHEN 'r' THEN 'RANGE'
                       END AS object_type,
                       CASE t.typtype
                           WHEN 'e' THEN
                               'CREATE TYPE ' || quote_ident(n.nspname) || '.' || quote_ident(t.typname) || ' AS ENUM (' ||
                               (SELECT string_agg(quote_literal(e.enumlabel), ', ' ORDER BY e.enumsortorder)
                                FROM pg_catalog.pg_enum e WHERE e.enumtypid = t.oid) || ')'
                           WHEN 'd' THEN
                               'CREATE DOMAIN ' || quote_ident(n.nspname) || '.' || quote_ident(t.typname) ||
                               ' AS ' || format_type(t.typbasetype, t.typtypmod)
                           WHEN 'c' THEN
                               'CREATE TYPE ' || quote_ident(n.nspname) || '.' || quote_ident(t.typname) || ' AS (' ||
                               (SELECT string_agg(quote_ident(a.attname) || ' ' || format_type(a.atttypid, a.atttypmod), ', '
                                                  ORDER BY a.attnum)
                                FROM pg_catalog.pg_attribute a
                                WHERE a.attrelid = t.typrelid AND a.attnum > 0 AND NOT a.attisdropped) || ')'
                       END AS create_definition
                FROM pg_catalog.pg_type t
                JOIN pg_catalog.pg_namespace n ON n.oid = t.typnamespace
                WHERE t.typtype IN ('e', 'd', 'c', 'r')
                  AND n.nspname = ?
                  AND NOT EXISTS (
                      SELECT 1 FROM pg_catalog.pg_class c
                      WHERE c.oid = t.typrelid AND c.relkind IN ('r', 'p', 'v', 'm', 'f')
                  )""";
        StringBuilder builder = new StringBuilder(sql);
        List<Object> args = new ArrayList<>();
        args.add(scope);
        if (StringUtil.isNotBlank(typeName)) {
            builder.append(" AND t.typname = ?");
            args.add(typeName);
        }
        try (PreparedStatement statement = connection.prepareStatement(builder.toString())) {
            for (int i = 0; i < args.size(); i++) {
                statement.setObject(i + 1, args.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String name = getString(resultSet, "type_name");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    String objectType = getString(resultSet, "object_type");
                    DBTypeBase type = collectType(map, name, catalog, schema, objectType);
                    if (type == null) {
                        continue;
                    }
                    // 目录类型信息比 JDBC getUDTs 的能力位更准确（如域被驱动归为 DISTINCT）
                    if (StringUtil.isNotBlank(objectType)) {
                        type.setObjectType(objectType);
                    }
                    String definition = getString(resultSet, "create_definition");
                    if (StringUtil.isNotBlank(definition)) {
                        type.setCreateDefinition(definition);
                    }
                }
            }
        } catch (Exception ignored) {
            // 非 PostgreSQL 系数据库无 pg_catalog，静默跳过
        }
    }

    // ===== 记录 =====

    /**
     * 构建筛选条件 SQL
     *
     * @param filters 筛选条件
     * @return 条件 SQL
     * @throws Exception 异常
     */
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

    /**
     * 获取表对象所属的限定名
     *
     * @param dbName    库名称
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 限定名
     */
    private String tableQualified(String dbName, String schema, String tableName) {
        String db = StringUtil.isBlank(dbName) ? this.currentCatalog() : dbName;
        String sc = StringUtil.isBlank(schema) ? null : schema;
        // 标准 JDBC 作用域：库=连接目标（catalog），模式=对象限定前缀；
        // PostgreSQL/Kingbase/openGauss 等库与模式分层，SQL 中不接受「库.模式.表」三段名，
        // 因此有模式时只用「模式.表」（库由连接决定），无模式时按「库.表」（MySQL 等）。
        if (sc != null) {
            return this.qualified(null, sc, tableName);
        }
        if (StringUtil.isNotBlank(db)) {
            return this.qualified(db, null, tableName);
        }
        return this.quote(tableName);
    }

    @Override
    public List<JdbcRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            DBColumnSelectParam columnParam = new DBColumnSelectParam(param.getDbName(), param.getSchema(), param.getTableName());
            columns = this.selectColumns(columnParam);
            param.columns(columns);
        }
        List<JdbcRecord> records = new ArrayList<>();
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            long start = param.hasPageControl() ? Math.max(0L, param.getStart() == null ? 0L : param.getStart()) : 0L;
            long limit = param.hasPageControl() && param.getLimit() != null ? param.getLimit() : -1L;
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                long index = 0;
                while (resultSet.next()) {
                    if (index < start) {
                        index++;
                        continue;
                    }
                    if (limit >= 0 && records.size() >= limit) {
                        break;
                    }
                    JdbcRecord record = new JdbcRecord(new cn.oyzh.fx.db.column.DBColumns<>(columns), param.isReadonly());
                    for (DBColumn column : columns) {
                        Object value = null;
                        try {
                            value = resultSet.getObject(column.getName());
                        } catch (Exception ex) {
                            // 列名大小写或重名列等情况退化为按序号读取
                            Integer position = column.getPosition();
                            if (position != null && position >= 1) {
                                value = resultSet.getObject(position);
                            }
                        }
                        record.putValue(column, ShellJdbcDataUtil.valueStandardization(value));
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
    public JdbcRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            DBColumnSelectParam columnParam = new DBColumnSelectParam(param.getDbName(), param.getSchema(), param.getTableName());
            columns = this.selectColumns(columnParam);
            param.columns(columns);
        }
        try {
            StringBuilder builder = new StringBuilder("SELECT * FROM ")
                    .append(this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName()))
                    .append(" WHERE ");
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
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (useKey && keyValue != null) {
                    statement.setObject(1, keyValue);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return null;
                    }
                    JdbcRecord record = new JdbcRecord(new cn.oyzh.fx.db.column.DBColumns<>(columns), param.isReadonly());
                    for (DBColumn column : columns) {
                        Object value = null;
                        try {
                            value = resultSet.getObject(column.getName());
                        } catch (Exception ex) {
                            Integer position = column.getPosition();
                            if (position != null && position >= 1) {
                                value = resultSet.getObject(position);
                            }
                        }
                        record.putValue(column, ShellJdbcDataUtil.valueStandardization(value));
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
                .append(this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                return resultSet.next() ? resultSet.getLong(1) : 0L;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 字段值条目
     *
     * @param column 字段
     * @param value  值
     */
    private record JdbcColumnValue(String column, Object value) {
    }

    /**
     * 索引聚合数据
     */
    private static final class JdbcIndexData {
        private boolean nonUnique;
        private short type;
        private String filter;
        private final Map<Integer, String> columns = new TreeMap<>();
    }

    /**
     * 外键聚合数据
     */
    private static final class JdbcForeignKeyData {
        private String fkTable;
        private String fkCatalog;
        private String fkSchema;
        private String pkTable;
        private String pkCatalog;
        private short updateRule;
        private short deleteRule;
        private final Map<Integer, String> columns = new TreeMap<>();
        private final Map<Integer, String> referencedColumns = new TreeMap<>();
    }

    /**
     * 将记录数据转换为字段值列表
     *
     * @param recordData 记录数据
     * @return 字段值列表
     */
    private List<JdbcColumnValue> recordValues(DBRecordData recordData) {
        List<JdbcColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                values.add(new JdbcColumnValue(entry.getKey().getName(), entry.getValue()));
            }
        }
        return values;
    }

    /**
     * 判断待插入字段值中是否包含指定字段。
     *
     * @param values 字段值列表
     * @param column 字段名称
     * @return 包含返回 true
     */
    private boolean hasColumnValue(List<JdbcColumnValue> values, String column) {
        if (CollectionUtil.isEmpty(values) || StringUtil.isBlank(column)) {
            return false;
        }
        for (JdbcColumnValue item : values) {
            if (StringUtil.equalsIgnoreCase(item.column(), column)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 回读序列默认值刚生成的当前值。
     * <p>
     * 字段默认值为 {@code nextval(...)} 时，插入语句省略该字段，主键由数据库序列生成；
     * 部分 JDBC 驱动（如 KingbaseES）既不支持 {@code RETURN_GENERATED_KEYS}
     * 也会破坏更新计数，但支持在同一连接上用 {@code currval(...)} 取回本会话刚分配的值。
     * 这里沿用元数据中的参数原文执行 {@code currval}，失败时再用同一会话的
     * {@code lastval()} 兜底，均失败则返回 null，不影响已成功插入的数据。
     *
     * @param connection 当前连接
     * @param column     主键字段（携带默认值定义）
     * @return 生成的当前序列值，无法取得时返回 null
     */
    private Object selectSequenceCurrentValue(Connection connection, DBColumn column) {
        if (connection == null || column == null) {
            return null;
        }
        String argument = ShellJdbcDefaultValueUtil.nextvalArgument(column.getDefaultValue());
        if (StringUtil.isBlank(argument)) {
            return null;
        }
        String sql = "SELECT currval(" + argument + ")";
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                Object value = resultSet.getObject(1);
                if (value != null) {
                    return value;
                }
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC currval failed for {}: {}", column.getName(), ex.getMessage());
        }
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT lastval()")) {
            if (resultSet.next()) {
                return resultSet.getObject(1);
            }
        } catch (Exception ex) {
            JulLog.debug("JDBC lastval failed for {}: {}", column.getName(), ex.getMessage());
        }
        return null;
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        try {
            List<JdbcColumnValue> values = this.recordValues(param.getRecord());
            String table = this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
            String sql;
            if (values.isEmpty()) {
                sql = "INSERT INTO " + table + " DEFAULT VALUES";
            } else {
                String columns = values.stream().map(item -> this.quote(item.column()))
                        .collect(Collectors.joining(", "));
                String placeholders = String.join(", ", Collections.nCopies(values.size(), "?"));
                sql = "INSERT INTO " + table + " (" + columns + ") VALUES (" + placeholders + ")";
            }
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            DBRecordPrimaryKey<?> primaryKey = param.getPrimaryKey();
            DBColumn primaryKeyColumn = primaryKey == null ? null : primaryKey.getColumn();
            String primaryKeyName = primaryKey == null ? null : primaryKey.getColumnName();
            // 主键字段未出现在 INSERT 字段里且尚无主键值时，需要回读数据库生成的主键
            boolean keyOmitted = primaryKey != null && StringUtil.isNotBlank(primaryKeyName)
                    && !this.hasColumnValue(values, primaryKeyName);
            boolean needKey = keyOmitted && primaryKey.data() == null;
            boolean sequenceDefault = needKey && primaryKeyColumn != null
                    && ShellJdbcDefaultValueUtil.isNextval(primaryKeyColumn.getDefaultValue());
            // 序列默认值不使用 RETURN_GENERATED_KEYS：部分驱动带该标记执行插入会返回错误的更新计数，
            // 且 getGeneratedKeys 不可用；改由插入后在同一连接上回读 currval。
            boolean returnGeneratedKeys = needKey && !sequenceDefault;
            try (PreparedStatement statement = returnGeneratedKeys
                    ? connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                    : connection.prepareStatement(sql)) {
                int index = 1;
                for (JdbcColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                int count = statement.executeUpdate();
                if (needKey) {
                    Object newId = null;
                    if (sequenceDefault) {
                        newId = this.selectSequenceCurrentValue(connection, primaryKeyColumn);
                    } else {
                        try {
                            newId = this.getGeneratedKeys(statement);
                        } catch (Exception ex) {
                            // 生成键读取失败不能影响已成功插入的数据，后续按主键刷新失败时仅保留原值。
                            JulLog.debug("JDBC getGeneratedKeys failed: {}", ex.getMessage());
                        }
                    }
                    if (newId != null) {
                        primaryKey.setReturnData(newId);
                    }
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
        List<JdbcColumnValue> values = this.recordValues(param.getUpdateRecord());
        if (values.isEmpty()) {
            return 0;
        }
        List<JdbcColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new JdbcColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("JDBC update condition is empty");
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
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (JdbcColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                for (JdbcColumnValue condition : conditions) {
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
        List<JdbcColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new JdbcColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("JDBC delete condition is empty");
        }
        try {
            String table = this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
            String where = conditions.stream().map(item -> this.quote(item.column())
                            + (item.value() == null ? " IS NULL" : " = ?"))
                    .collect(Collectors.joining(" AND "));
            String sql = "DELETE FROM " + table + " WHERE " + where;
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (JdbcColumnValue condition : conditions) {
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

    @Override
    public ShellJdbcExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellJdbcExecuteResult> results = (DBQueryResults<ShellJdbcExecuteResult>) this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (ShellJdbcExecuteResult result : results.getResults()) {
            if (result.isSuccess()) {
                return result;
            }
        }
        return results.getResults().getFirst();
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        DBQueryResults<ShellJdbcExecuteResult> results = new DBQueryResults<>();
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
                    && sqlList.stream().noneMatch(ShellJdbcClient::isTransactionControl);
            if (transactional) {
                transactional = this.beginTransaction(connection);
            }
            statement = connection.createStatement();
            for (String execSql : sqlList) {
                failedSql = execSql;
                ShellJdbcExecuteResult result = new ShellJdbcExecuteResult();
                result.setContent(execSql);
                long startTime = System.nanoTime();
                try {
                    boolean hasResult = statement.execute(execSql);
                    if (hasResult) {
                        try (ResultSet resultSet = statement.getResultSet()) {
                            result.parseResult(resultSet, connection, this.isReadonly());
                            result.setFullColumn(new DBBaseSqlParser(execSql, this.getDialect()).isFullColumn(execSql));
                        }
                    } else {
                        result.setUpdateCount(Math.max(0, statement.getUpdateCount()));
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
                    // 代理连接可能把驱动异常包装为 UndeclaredThrowableException，
                    // 回滚失败不能覆盖原始 SQL 错误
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
            IOUtil.close(statement);
            if (failed) {
                this.restoreAutoCommit(connection, true);
            } else if (transactional) {
                this.restoreAutoCommit(connection, oldAutoCommit);
            }
        }
        return results;
    }

    /**
     * 尝试开启事务；不支持事务控制的 JDBC 驱动（如 ClickHouse）按自动提交继续执行。
     *
     * @param connection 连接
     * @return 是否成功开启事务
     */
    private static boolean beginTransaction(Connection connection) throws SQLException {
        // Trino 驱动虽接受 setAutoCommit(false)，但 memory/tpch 等 catalog 只支持在
        // autocommit 模式下写入（"Catalog only supports writes using autocommit"），
        // 因此按产品名识别后直接走自动提交，避免建表/插入失败。
        if (isAutocommitOnlyProduct(connection)) {
            return false;
        }
        try {
            connection.setAutoCommit(false);
            return true;
        } catch (SQLException | UndeclaredThrowableException ex) {
            if (isAutoCommitUnsupported(ex)) {
                return false;
            }
            if (ex instanceof SQLException sqlException) {
                throw sqlException;
            }
            throw ex;
        }
    }

    /**
     * 是否为驱动不支持自动提交切换的异常（代理连接可能包装为 UndeclaredThrowableException）
     *
     * @param ex 异常
     * @return 是否不支持
     */
    private static boolean isAutoCommitUnsupported(Throwable ex) {
        for (Throwable item = ex; item != null; item = item.getCause()) {
            if (item instanceof SQLFeatureNotSupportedException) {
                return true;
            }
            if (item.getCause() == item) {
                break;
            }
        }
        return false;
    }

    /**
     * 是否为只支持 autocommit 写入的产品（如 Trino 的 memory/tpch catalog）。
     *
     * <p>这类驱动允许 setAutoCommit(false) 调用本身，但在非 autocommit 模式下执行
     * DDL/DML 会直接报错，无法用异常捕获自动提交切换的方式识别，只能按产品名判定。</p>
     *
     * @param connection 连接
     * @return 是否只支持 autocommit 写入
     */
    private static boolean isAutocommitOnlyProduct(Connection connection) {
        if (connection == null) {
            return false;
        }
        try {
            String product = connection.getMetaData().getDatabaseProductName();
            return product != null && product.toLowerCase(Locale.ROOT).contains("trino");
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 是否显式事务控制语句
     *
     * @param sql SQL
     * @return 结果
     */
    private static boolean isTransactionControl(String sql) {
        String value = sql == null ? "" : sql.trim().toUpperCase(Locale.ROOT);
        return value.startsWith("BEGIN") || value.startsWith("START TRANSACTION")
                || value.startsWith("COMMIT") || value.startsWith("ROLLBACK")
                || value.startsWith("END") || value.startsWith("SAVEPOINT")
                || value.startsWith("RELEASE") || value.startsWith("SET AUTOCOMMIT");
    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(database, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    @Override
    public DBQueryResults<ShellJdbcExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellJdbcExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String explain = statement.trim().toUpperCase(Locale.ROOT).startsWith("EXPLAIN")
                    ? statement : "EXPLAIN " + statement;
            DBQueryResults<ShellJdbcExecuteResult> one =
                    (DBQueryResults<ShellJdbcExecuteResult>) this.executeSql(dbName, schema, explain);
            if (one.getResults() != null) {
                for (ShellJdbcExecuteResult result : one.getResults()) {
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
     * 恢复自动提交属性
     *
     * @param connection 连接
     * @param autoCommit 是否自动提交
     */
    private void restoreAutoCommit(Connection connection, boolean autoCommit) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.setAutoCommit(autoCommit);
            }
        } catch (Exception ex) {
            if (!isAutoCommitUnsupported(ex)) {
                JulLog.warn("Restore JDBC auto commit failed", ex);
            }
        }
    }

    // ===== 元信息 =====

    @Override
    public String selectClientCharacter() {
        return null;
    }

    @Override
    public String selectProduct() {
        try {
            Connection connection = this.connection();
            if (connection != null) {
                DatabaseMetaData metaData = connection.getMetaData();
                String product = metaData.getDatabaseProductName();
                String version = metaData.getDatabaseProductVersion();
                if (StringUtil.isBlank(version)) {
                    return product;
                }
                return StringUtil.isBlank(product) ? version : product + " " + version;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public String selectVersion() {
        try {
            Connection connection = this.connection();
            if (connection != null) {
                return connection.getMetaData().getDatabaseProductVersion();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return false;
    }
}
