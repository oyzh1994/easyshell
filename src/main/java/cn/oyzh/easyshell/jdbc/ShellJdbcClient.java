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
import cn.oyzh.easyshell.jdbc.object.JdbcDatabase;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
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

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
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
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return views;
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
                    DBColumnBase column = new DBColumnBase(DBDialect.JDBC);
                    String columnName = getString(resultSet, "COLUMN_NAME");
                    String typeName = getString(resultSet, "TYPE_NAME");
                    Integer dataType = getInt(resultSet, "DATA_TYPE");
                    if (StringUtil.isBlank(typeName) && dataType != null) {
                        typeName = ShellJdbcColumnUtil.normalizeJdbcType(dataType);
                    }
                    column.setName(columnName);
                    column.setType(ShellJdbcColumnUtil.normalizeType(typeName));
                    if (dataType != null) {
                        column.setTypeCode(String.valueOf(dataType));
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
        try (ResultSet resultSet = metaData.getTables(catalog, schema, "%", new String[]{"TABLE"})) {
            while (resultSet.next()) {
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
                    SELECT TRIGGER_NAME, EVENT_MANIPULATION, EVENT_OBJECT_TABLE, ACTION_STATEMENT, ACTION_TIMING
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
                        trigger.setSchema(param.getSchema());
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
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                int index = 1;
                for (JdbcColumnValue value : values) {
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
                connection.setAutoCommit(false);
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
        } catch (SQLException ex) {
            JulLog.warn("Restore JDBC auto commit failed", ex);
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
