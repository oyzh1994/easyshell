package cn.oyzh.easyshell.access;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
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
import cn.oyzh.easyshell.access.generator.AccessDdlUtil;
import cn.oyzh.easyshell.access.generator.table.AccessTableCreateSqlGenerator;
import cn.oyzh.easyshell.access.generator.view.AccessViewCreateSqlGenerator;
import cn.oyzh.easyshell.access.jet.ShellAccessJetHelper;
import cn.oyzh.easyshell.access.object.AccessCheck;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessForeignKey;
import cn.oyzh.easyshell.access.object.AccessIndex;
import cn.oyzh.easyshell.access.object.AccessRecord;
import cn.oyzh.easyshell.access.object.AccessTable;
import cn.oyzh.easyshell.access.object.AccessView;
import cn.oyzh.easyshell.access.query.AccessExecuteResult;
import cn.oyzh.easyshell.util.access.ShellAccessColumnUtil;
import cn.oyzh.easyshell.util.access.ShellAccessDataUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBScope;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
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
import java.nio.file.Path;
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
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Microsoft Access 原生客户端。
 * <p>
 * 与 H2/SQLite 类似作为独立原生协议实现（不继承通用 JDBC 兼容客户端），
 * 直接基于标准 JDBC 访问 UCanAccess 驱动，并按 UCanAccess 实测能力收敛差异：
 * <ul>
 *     <li>单文件单连接：忽略库/模式作用域，始终访问连接对应的 {@code .accdb}/{@code .mdb}；</li>
 *     <li>标识符固定使用反引号（UCanAccess 不把双引号当标识符）；</li>
 *     <li>只读在客户端层强制（驱动不支持只读 URL 属性）；</li>
 *     <li>视图只读浏览；触发器、函数、过程、类型、序列、事件不存在，查询返回空、写入抛不支持异常；</li>
 *     <li>DDL 仅支持建表、加列、重命名表、删除表、清空表与建索引；列修改/删除、索引删除不支持；</li>
 *     <li>连接失效后由 {@link ShellAccessConnManager} 在下次取连接时重建。</li>
 * </ul>
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellAccessClient implements ShellBaseClient, DBClient {

    /**
     * 构造 Access 客户端
     *
     * @param shellConnect shell 连接
     */
    public ShellAccessClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.ACCESS;
    }

    private final ShellConnect shellConnect;

    protected ShellAccessConnManager connManager;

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
     * 是否存在库（catalog）层级；Access 为单文件库，无库层级。
     *
     * @return 恒为 false
     */
    public boolean supportCatalogs() {
        return false;
    }

    /**
     * 是否存在模式（schema）层级；Access 无模式层级。
     *
     * @return 恒为 false
     */
    public boolean supportSchemas() {
        return false;
    }

    /**
     * 按库与模式获取连接；Access 单文件连接忽略库/模式作用域，始终返回当前连接。
     *
     * @param database 库名称（忽略）
     * @param schema   模式名称（忽略）
     * @return 连接
     * @throws Exception 异常
     */
    @Override
    public Connection connection(String database, String schema) throws Exception {
        return this.connection();
    }

    @Override
    public ShellAccessConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellAccessConnManager();
            this.connManager.setConfig(ShellAccessHelper.connConfig(this.shellConnect));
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
                throw new ShellException("Access connection is invalid");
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
            JulLog.warn("Access client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("Access client close error", ex);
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
        return "`";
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
        return null;
    }

    /**
     * 获取当前连接的 schema
     *
     * @return schema，驱动不支持时返回 null
     */
    public String currentSchema() {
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
    protected String scopeCatalog(DBScope param) {
        return null;
    }

    /**
     * 解析查询参数中的 schema
     *
     * @param param 参数
     * @return schema
     */
    protected String scopeSchema(DBScope param) {
        return null;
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
        return List.of();
    }

    @Override
    public List<String> databaseNames() {
        return List.of();
    }

    @Override
    public <T extends DBSchema> List<T> selectSchemas(String database) {
        return List.of();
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
                    AccessTable table = new AccessTable();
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
                    if (table instanceof AccessTable accessTable) {
                        accessTable.setCreateDefinition(this.tableCreateDdl(connection, catalog, schema, table.getName()));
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
                    AccessView view = new AccessView();
                    view.setName(getString(resultSet, "TABLE_NAME"));
                    view.setDbName(getString(resultSet, "TABLE_CAT"));
                    view.setSchema(getString(resultSet, "TABLE_SCHEM"));
                    view.setComment(getString(resultSet, "REMARKS"));
                    views.add((T) view);
                }
            }
            // 等元数据结果集关闭后再从 Jet 文件补充视图定义。
            // UCanAccess 的 JDBC getTables 并不总是把 Access Query 暴露为 VIEW，
            // 因此以 Jet 查询对象为准合并视图名，保证设计/删除/克隆入口可见。
            Map<String, String> jetDefinitions = this.jetViewDefinitions(connection);
            Set<String> jdbcNames = new HashSet<>();
            for (T view : views) {
                if (view.getName() != null) {
                    jdbcNames.add(view.getName().toLowerCase(Locale.ROOT));
                }
            }
            for (Map.Entry<String, String> entry : jetDefinitions.entrySet()) {
                if (!jdbcNames.contains(entry.getKey())
                        && (StringUtil.isBlank(param.getViewName())
                        || StringUtil.equalsIgnoreCase(param.getViewName(), entry.getKey()))) {
                    AccessView view = new AccessView();
                    view.setName(entry.getKey());
                    view.setDefinition(entry.getValue());
                    view.setCreateDefinition(AccessViewCreateSqlGenerator.createView(entry.getKey(), entry.getValue()));
                    views.add((T) view);
                }
            }
            if (param.isFull()) {
                for (T view : views) {
                    if (view instanceof AccessView accessView) {
                        this.fillViewDdl(connection, catalog, schema, accessView, jetDefinitions);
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
    private void fillViewDdl(Connection connection, String catalog, String schema, AccessView view,
                             Map<String, String> jetDefinitions) {
        try {
            String definition = jetDefinitions.get(view.getName() == null ? ""
                    : view.getName().toLowerCase(Locale.ROOT));
            if (StringUtil.isNotBlank(definition)) {
                view.setDefinition(definition);
                view.setCreateDefinition(AccessViewCreateSqlGenerator.createView(view.getName(), definition));
                return;
            }
            definition = this.viewSelectDefinition(connection, catalog, schema, view.getName());
            if (StringUtil.isNotBlank(definition)) {
                view.setDefinition(definition);
                view.setCreateDefinition(AccessViewCreateSqlGenerator.createViewPreview(view.getName(), definition));
            }
        } catch (Exception ex) {
            JulLog.debug("Access view DDL unavailable for {}: {}", view.getName(), ex.getMessage());
        }
    }

    /**
     * 从 Jet 文件直接读取全部视图定义
     * <p>
     * UCanAccess 的 INFORMATION_SCHEMA.VIEWS 返回的是内部 HSQLDB 重写后的定义，
     * 原始 Access 查询 SQL 需直接从 MSysQueries 读取。
     *
     * @param connection 当前连接
     * @return 视图名称（小写）→ 定义
     */
    private Map<String, String> jetViewDefinitions(Connection connection) {
        Map<String, String> definitions = new LinkedHashMap<>();
        if (connection == null) {
            return definitions;
        }
        try {
            ClassLoader loader = ShellAccessJetHelper.driverClassLoader(connection);
            Path path = Path.of(ShellAccessHelper.filePath(this.shellConnect));
            for (ShellAccessJetHelper.ViewEntry entry : ShellAccessJetHelper.readViews(path, loader)) {
                if (StringUtil.isNotBlank(entry.name()) && StringUtil.isNotBlank(entry.definition())) {
                    definitions.put(entry.name().toLowerCase(Locale.ROOT), entry.definition());
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read Access Jet views failed: {}", ex.getMessage());
        }
        return definitions;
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
                String definition = StringUtil.blankToDefault(full.getDefinition(), full.getCreateDefinition());
                if (StringUtil.isNotBlank(definition)) {
                    return definition;
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Access showCreateView failed: {}", ex.getMessage());
        }
        if (StringUtil.isNotBlank(view.getDefinition())) {
            return AccessViewCreateSqlGenerator.createViewPreview(view.getName(), view.getDefinition());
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
                    AccessColumn column = new AccessColumn();
                    String columnName = getString(resultSet, "COLUMN_NAME");
                    String typeName = getString(resultSet, "TYPE_NAME");
                    Integer dataType = getInt(resultSet, "DATA_TYPE");
                    if (StringUtil.isBlank(typeName) && dataType != null) {
                        typeName = ShellAccessColumnUtil.normalizeJdbcType(dataType);
                    }
                    column.setName(columnName);
                    column.setType(ShellAccessColumnUtil.normalizeType(typeName));
                    if (dataType != null) {
                        column.setTypeCode(String.valueOf(dataType));
                    }
                    Integer size = ShellAccessColumnUtil.parseSize(typeName);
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
                Map<String, AccessIndexData> indexMap = new LinkedHashMap<>();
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
                        AccessIndexData data = indexMap.computeIfAbsent(indexName, key -> new AccessIndexData());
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
                for (Map.Entry<String, AccessIndexData> entry : indexMap.entrySet()) {
                    String indexName = entry.getKey();
                    AccessIndexData data = entry.getValue();
                    List<String> columnNames = new ArrayList<>(data.columns.values());
                    if (columnNames.isEmpty()) {
                        continue;
                    }
                    // 主键索引不重复归入索引分组（与方言实现一致，指定索引名查询时保留）
                    if (StringUtil.isBlank(indexNameFilter) && sameColumnsOrdered(primaryKeys, columnNames)) {
                        continue;
                    }
                    AccessIndex index = new AccessIndex();
                    index.setName(indexName);
                    index.setDbName(catalog);
                    index.setSchema(schema);
                    index.setTableName(tableName);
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
                Map<String, AccessForeignKeyData> foreignKeyMap = new LinkedHashMap<>();
                try (ResultSet resultSet = metaData.getImportedKeys(catalog, schema, tableName)) {
                    while (resultSet.next()) {
                        String fkName = getString(resultSet, "FK_NAME");
                        String pkTable = getString(resultSet, "PKTABLE_NAME");
                        String fkColumn = getString(resultSet, "FKCOLUMN_NAME");
                        if (StringUtil.isBlank(fkName)) {
                            fkName = (StringUtil.isBlank(pkTable) ? "fk" : "fk_" + pkTable) + "_" + fkColumn;
                        }
                        String key = fkName;
                        AccessForeignKeyData data = foreignKeyMap.get(key);
                        if (data == null) {
                            data = new AccessForeignKeyData();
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
                for (Map.Entry<String, AccessForeignKeyData> entry : foreignKeyMap.entrySet()) {
                    AccessForeignKeyData data = entry.getValue();
                    List<String> columns = new ArrayList<>(data.columns.values());
                    List<String> referencedColumns = new ArrayList<>(data.referencedColumns.values());
                    if (columns.isEmpty()) {
                        continue;
                    }
                    AccessForeignKey foreignKey = new AccessForeignKey();
                    foreignKey.setName(entry.getKey());
                    foreignKey.setTableName(StringUtil.isNotBlank(data.fkTable) ? data.fkTable : tableName);
                    foreignKey.setDbName(StringUtil.isNotBlank(data.fkCatalog) ? data.fkCatalog : catalog);
                    foreignKey.setSchema(StringUtil.isNotBlank(data.fkSchema) ? data.fkSchema : schema);
                    foreignKey.setReferencedTable(data.pkTable);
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
        return List.of();
    }

    /**
     * 查询检查约束
     * <p>
     * UCanAccess 将 Access 表级 CHECK 约束保存在内部 HSQLDB 的
     * {@code INFORMATION_SCHEMA.CHECK_CONSTRAINTS/TABLE_CONSTRAINTS}，
     * 校验条件带有 {@code 模式.表.} 限定前缀，返回给设计页前按表名剥离。
     */
    @Override
    public <T extends DBCheck> List<T> selectChecks(DBCheckSelectParam param) {
        List<T> checks = new ArrayList<>();
        try {
            Connection connection = this.connection();
            String sql = "SELECT TC.CONSTRAINT_NAME AS CONSTRAINT_NAME, TC.TABLE_NAME AS TABLE_NAME, "
                    + "TC.TABLE_SCHEMA AS TABLE_SCHEMA, CC.CHECK_CLAUSE AS CHECK_CLAUSE "
                    + "FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS TC, INFORMATION_SCHEMA.CHECK_CONSTRAINTS CC "
                    + "WHERE TC.CONSTRAINT_NAME = CC.CONSTRAINT_NAME "
                    + "AND TC.CONSTRAINT_SCHEMA = CC.CONSTRAINT_SCHEMA "
                    + "AND TC.CONSTRAINT_TYPE = 'CHECK'";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String constraintName = getString(resultSet, "CONSTRAINT_NAME");
                    String tableName = getString(resultSet, "TABLE_NAME");
                    String tableSchema = getString(resultSet, "TABLE_SCHEMA");
                    String clause = getString(resultSet, "CHECK_CLAUSE");
                    if (StringUtil.isBlank(constraintName) || StringUtil.isBlank(tableName)
                            || StringUtil.isBlank(clause)) {
                        continue;
                    }
                    String upperSchema = tableSchema == null ? "" : tableSchema.toUpperCase(Locale.ROOT);
                    if (upperSchema.startsWith("SYSTEM") || upperSchema.equals("UCA_METADATA")
                            || constraintName.toUpperCase(Locale.ROOT).startsWith("SYS_CT")
                            || tableName.toUpperCase(Locale.ROOT).startsWith("SYSTEM_")) {
                        continue;
                    }
                    if (param != null) {
                        if (StringUtil.isNotBlank(param.getTableName())
                                && !StringUtil.equalsIgnoreCase(param.getTableName(), tableName)) {
                            continue;
                        }
                        if (StringUtil.isNotBlank(param.getCheckName())
                                && !StringUtil.equalsIgnoreCase(param.getCheckName(), constraintName)) {
                            continue;
                        }
                    }
                    AccessCheck check = new AccessCheck();
                    check.setName(constraintName);
                    check.setTableName(tableName);
                    check.setSchema(tableSchema);
                    check.setClause(this.normalizeCheckClause(clause, tableSchema, tableName));
                    checks.add((T) check);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Access check constraint metadata unavailable: {}", ex.getMessage());
        }
        return checks;
    }

    /**
     * 剥离检查条件中的模式与表限定前缀
     *
     * @param clause     原始条件
     * @param schema     模式
     * @param tableName  表名称
     * @return 归一化条件
     */
    private String normalizeCheckClause(String clause, String schema, String tableName) {
        String value = StringUtil.blankToDefault(clause, "").trim();
        if (value.isEmpty()) {
            return value;
        }
        String quotedTable = Pattern.quote(tableName);
        if (StringUtil.isNotBlank(schema)) {
            value = value.replaceAll("(?i)(?<![A-Za-z0-9_`\"\\[\\]])"
                    + Pattern.quote(schema) + "\\s*\\.\\s*" + quotedTable + "\\s*\\.\\s*", "");
        }
        value = value.replaceAll("(?i)(?<![A-Za-z0-9_`\"\\[\\]])"
                + quotedTable + "\\s*\\.\\s*", "");
        return value.trim();
    }

    // ===== 例程（函数、过程） =====

    /**
     * 例程 SQL 元数据行
     *
     * @param name         例程名称
     * @param specificName 具体名称
     * @param definition   例程定义
     */
    private record AccessRoutineRow(String name, String specificName, String definition) {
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
    private List<AccessRoutineRow> selectRoutineRows(String catalog, String schema, String routineType) {
        List<AccessRoutineRow> rows = new ArrayList<>();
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
                        rows.add(new AccessRoutineRow(name,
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
    private static <R extends DBRoutine> R findRoutine(java.util.Collection<R> values, AccessRoutineRow row) {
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
    private static boolean matchesRoutine(List<AccessRoutineRow> rows, String name, String specificName) {
        for (AccessRoutineRow row : rows) {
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
        return List.of();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBFunction> T selectFunction(DBFunctionSelectParam param) {
        return null;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBProcedure> List<T> selectProcedures(DBProcedureSelectParam param) {
        return List.of();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBProcedure> T selectProcedure(DBProcedureSelectParam param) {
        return null;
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
        DBTypeBase type = new DBTypeBase(DBDialect.ACCESS);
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
        return List.of();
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
    protected String tableQualified(String dbName, String schema, String tableName) {
        return this.quote(tableName);
    }

    @Override
    public List<AccessRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            DBColumnSelectParam columnParam = new DBColumnSelectParam(param.getDbName(), param.getSchema(), param.getTableName());
            columns = this.selectColumns(columnParam);
            param.columns(columns);
        }
        List<AccessRecord> records = new ArrayList<>();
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
                    AccessRecord record = new AccessRecord(new cn.oyzh.fx.db.column.DBColumns<>(columns), param.isReadonly());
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
                        record.putValue(column, ShellAccessDataUtil.valueStandardization(value));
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
    public AccessRecord selectRecord(DBRecordSelectParam<?, ?> param) {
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
                    AccessRecord record = new AccessRecord(new cn.oyzh.fx.db.column.DBColumns<>(columns), param.isReadonly());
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
                        record.putValue(column, ShellAccessDataUtil.valueStandardization(value));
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
    private record AccessColumnValue(String column, Object value) {
    }

    /**
     * 索引聚合数据
     */
    private static final class AccessIndexData {
        private boolean nonUnique;
        private short type;
        private String filter;
        private final Map<Integer, String> columns = new TreeMap<>();
    }

    /**
     * 外键聚合数据
     */
    private static final class AccessForeignKeyData {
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
    private List<AccessColumnValue> recordValues(DBRecordData recordData) {
        List<AccessColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                values.add(new AccessColumnValue(entry.getKey().getName(), entry.getValue()));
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
            List<AccessColumnValue> values = this.recordValues(param.getRecord());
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
                for (AccessColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                int count = statement.executeUpdate();
                if (this.shouldReturnGeneratedKeys(param)) {
                    param.getPrimaryKey().setReturnData(this.getGeneratedKeys(statement));
                }
                return count;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 插入后是否需要读取并回填生成键
     *
     * @param param 插入参数
     * @return 需要回填返回 true
     */
    protected boolean shouldReturnGeneratedKeys(DBRecordInsertParam<?> param) {
        if (param == null || param.getPrimaryKey() == null) {
            return false;
        }
        return param.getPrimaryKey().shouldReturnData() || param.getPrimaryKey().data() == null;
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getUpdateRecord())) {
            return 0;
        }
        List<AccessColumnValue> values = this.recordValues(param.getUpdateRecord());
        if (values.isEmpty()) {
            return 0;
        }
        List<AccessColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new AccessColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("Access update condition is empty");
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
                for (AccessColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                for (AccessColumnValue condition : conditions) {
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
        List<AccessColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new AccessColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("Access delete condition is empty");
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
                for (AccessColumnValue condition : conditions) {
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
    public AccessExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<AccessExecuteResult> results = (DBQueryResults<AccessExecuteResult>) this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (AccessExecuteResult result : results.getResults()) {
            if (result.isSuccess()) {
                return result;
            }
        }
        return results.getResults().getFirst();
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        if (this.isReadonly()) {
            List<String> readonlySqlList = DBSqlParser.parseSql(sql, this.getDialect());
            for (String item : readonlySqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.ACCESS)) {
                    DBQueryResults<AccessExecuteResult> readonlyResults = new DBQueryResults<>();
                    readonlyResults.setErrMsg("Access connection is read-only: " + item.trim());
                    return readonlyResults;
                }
            }
        }
        DBQueryResults<AccessExecuteResult> results = new DBQueryResults<>();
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
                    && sqlList.stream().noneMatch(ShellAccessClient::isTransactionControl);
            if (transactional) {
                transactional = this.beginTransaction(connection);
            }
            statement = connection.createStatement();
            for (String execSql : sqlList) {
                failedSql = execSql;
                AccessExecuteResult result = new AccessExecuteResult();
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
    public DBQueryResults<AccessExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<AccessExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String trimmed = statement.trim();
            String upper = trimmed.toUpperCase(Locale.ROOT);
            String explain;
            if (upper.startsWith("EXPLAIN PLAN")) {
                explain = trimmed;
            } else if (upper.startsWith("EXPLAIN")) {
                explain = "EXPLAIN PLAN FOR " + trimmed.substring("EXPLAIN".length()).trim();
            } else {
                explain = "EXPLAIN PLAN FOR " + trimmed;
            }
            DBQueryResults<AccessExecuteResult> one =
                    (DBQueryResults<AccessExecuteResult>) this.executeSql(dbName, schema, explain);
            if (one.getResults() != null) {
                for (AccessExecuteResult result : one.getResults()) {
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
                JulLog.warn("Restore Access auto commit failed", ex);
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
    public boolean isSupportFeature(cn.oyzh.fx.db.DBFeature feature) {
        return feature == cn.oyzh.fx.db.DBFeature.CHECK;
    }

    @Override
    public void applyScope(DBScope param, String database, String schema) {
        if (param != null) {
            param.setDbName(null);
            param.setSchema(null);
        }
    }

    protected void checkWritable() {
        if (this.isReadonly()) {
            throw new ShellException("Access connection is read-only");
        }
    }

    protected ShellException unsupported(String operation) {
        return new ShellException("Access does not support: " + operation);
    }

    @Override
    public void executeSqlList(String database, String schema, List<String> sqlList) {
        if (this.isReadonly() && sqlList != null) {
            for (String item : sqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.ACCESS)) {
                    throw new ShellException("Access connection is read-only: " + item.trim());
                }
            }
        }
        DBClient.super.executeSqlList(database, schema, sqlList);
    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList) {
        this.checkWritable();
        return DBClient.super.insertBatch(database, schema, sqlList);
    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        this.checkWritable();
        return DBClient.super.insertBatch(database, schema, sqlList, newConnection);
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("Access table create parameter is empty");
        }
        String tableName = param.tableName();
        if (StringUtil.isBlank(tableName)) {
            throw new ShellException("Access table name is empty");
        }
        List<DBColumn> columns = new ArrayList<>();
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column != null && !column.isDeleted()) {
                    columns.add(column);
                }
            }
        }
        if (columns.isEmpty()) {
            throw new ShellException("Access table requires at least one column: " + tableName);
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger != null && !trigger.isDeleted()) {
                    throw this.unsupported("TRIGGER");
                }
            }
        }
        for (DBColumn column : columns) {
            if (StringUtil.isBlank(column.getName())) {
                throw new ShellException("Access table column name is empty");
            }
        }
        List<? extends DBCheck> checks = param.hasCheck() ? param.getChecks() : null;
        List<? extends DBForeignKey> foreignKeys = param.hasForeignKey() ? param.getForeignKeys() : null;
        String sql = AccessTableCreateSqlGenerator.createTable(tableName, columns, checks, foreignKeys);
        this.executeSqlSimple(null, null, sql);
        // 索引需在建表后单独创建
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String indexSql = AccessDdlUtil.indexDefinition(index, tableName);
                if (StringUtil.isNotBlank(indexSql)) {
                    this.executeSqlSimple(null, null, indexSql);
                }
            }
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("Access table alert parameter is empty");
        }
        DBTable table = param.getTable();
        String newName = StringUtil.isBlank(param.tableName()) ? table.getName() : param.tableName();
        String originalName = StringUtil.isNotBlank(table.originalName()) ? table.originalName() : newName;
        if (StringUtil.isBlank(originalName)) {
            throw new ShellException("Access table original name is empty");
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger != null && !trigger.isDeleted()) {
                    throw this.unsupported("TRIGGER");
                }
            }
        }
        boolean renamed = StringUtil.isNotBlank(newName) && !StringUtil.equalsIgnoreCase(newName, originalName);
        if (param.getColumns() == null) {
            // 仅索引/约束变更（无列变更）时，补齐现有列后走整表重建，保证变更真正落库。
            boolean structureChanged = this.hasStructureChange(param);
            if (!structureChanged) {
                if (renamed) {
                    this.renameTable(new DBRenameParam(null, null, originalName, newName));
                }
                return;
            }
            List<DBColumn> existing = this.selectColumns(new DBColumnSelectParam(null, null, originalName));
            if (existing.isEmpty()) {
                throw new ShellException("Access table requires at least one column: " + originalName);
            }
            param.setColumns(cn.oyzh.fx.db.column.DBColumns.of(existing));
        }
        List<DBColumn> retainedColumns = AccessDdlUtil.effectiveColumns(param.getColumns());
        if (retainedColumns.isEmpty()) {
            throw new ShellException("Access table requires at least one column: " + originalName);
        }
        for (DBColumn column : retainedColumns) {
            if (StringUtil.isBlank(column.getName())) {
                throw new ShellException("Access table column name is empty");
            }
        }
        // 仅新增普通列走 ALTER ADD COLUMN；其余结构变更（删列/改列/主键自增/索引/约束/重命名）整表重建。
        if (AccessDdlUtil.rebuildRequired(param)) {
            List<DBColumn> createdColumns = retainedColumns.stream().filter(DBColumn::isCreated).toList();
            if (!createdColumns.isEmpty()) {
                long rowCount = this.selectRecordCount(new DBRecordSelectParam<>(null, null, originalName));
                for (DBColumn column : createdColumns) {
                    if (!column.isNullable() && AccessDdlUtil.defaultLiteral(column) == null && rowCount > 0) {
                        throw new ShellException("Access requires a DEFAULT value when adding NOT NULL column "
                                + column.getName() + " to a non-empty table");
                    }
                }
            }
            this.rebuildTable(param, originalName, newName, retainedColumns);
            return;
        }
        List<DBColumn> addColumns = retainedColumns.stream().filter(DBColumn::isCreated).toList();
        if (!addColumns.isEmpty()) {
            long rowCount = this.selectRecordCount(new DBRecordSelectParam<>(null, null, originalName));
            for (DBColumn column : addColumns) {
                if (!column.isNullable() && AccessDdlUtil.defaultLiteral(column) == null && rowCount > 0) {
                    throw new ShellException("Access requires a DEFAULT value when adding NOT NULL column "
                            + column.getName() + " to a non-empty table");
                }
            }
            for (DBColumn column : addColumns) {
                String sql = "ALTER TABLE " + this.quote(originalName)
                        + " ADD COLUMN " + AccessDdlUtil.columnDefinition(column);
                this.executeSqlSimple(null, null, sql);
            }
        }
    }

    /**
     * 为整表重建复制 CHECK 约束并换成不与旧表冲突的临时名称。
     *
     * @param source  原始约束
     * @param prefix  临时表前缀
     * @return 重建用约束列表
     */
    private List<DBCheck> copyChecksForRebuild(List<? extends DBCheck> source, String prefix) {
        List<DBCheck> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (DBCheck check : source) {
            if (check == null || check.isDeleted() || StringUtil.isBlank(check.getClause())) {
                continue;
            }
            AccessCheck copy = new AccessCheck();
            if (check instanceof AccessCheck accessCheck) {
                copy.copy(accessCheck);
            } else {
                copy.setName(check.getName());
                copy.setTableName(check.getTableName());
                copy.setClause(check.getClause());
            }
            copy.setTableName(prefix);
            copy.setName(ShellAccessClient.scopedName(prefix, check.getName()));
            result.add(copy);
        }
        return result;
    }

    /**
     * 判断修改参数是否包含索引/检查/外键的结构变更（列列表为空时的入口判定）。
     *
     * @param param 修改表参数
     * @return 有结构变更返回 true
     */
    private boolean hasStructureChange(DBTableAlertParam<?> param) {
        if (param.hasIndex() && param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && (index.isCreated() || index.isDeleted() || index.isChanged())) {
                    return true;
                }
            }
        }
        if (param.hasCheck() && param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && (check.isCreated() || check.isDeleted() || check.isChanged())) {
                    return true;
                }
            }
        }
        if (param.hasForeignKey() && param.getForeignKeys() != null) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey != null && (foreignKey.isCreated() || foreignKey.isDeleted() || foreignKey.isChanged())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 通过临时表重建完成 Access 表结构修改
     * <p>
     * UCanAccess 不支持 ALTER COLUMN/DROP COLUMN/DROP CONSTRAINT/DROP INDEX，
     * 统一按「建临时表 → 复制数据 → 删旧表 → 改名 → 重建索引」完成，数据与自增值原样保留。
     *
     * @param param           修改表参数
     * @param originalName    原表名
     * @param targetName      目标表名
     * @param retainedColumns 保留字段（已过滤删除项）
     */
    private void rebuildTable(DBTableAlertParam<?> param, String originalName, String targetName,
                              List<DBColumn> retainedColumns) {
        List<? extends DBCheck> sourceChecks = param.hasCheck() ? param.getChecks()
                : this.selectChecks(new DBCheckSelectParam(null, null, originalName));
        List<? extends DBForeignKey> foreignKeys = param.hasForeignKey() ? param.getForeignKeys()
                : this.selectForeignKeys(new DBForeignKeySelectParam(null, null, originalName));
        String temporaryName = "__easyshell_new_" + UUID.randomUUID().toString().replace("-", "");
        // UCanAccess 的 CHECK 约束名全局唯一，DROP TABLE 不会释放旧名；重建时必须换成临时名避免撞名
        List<DBCheck> checks = this.copyChecksForRebuild(sourceChecks, temporaryName);
        String createSql = AccessTableCreateSqlGenerator.createTable(temporaryName,
                retainedColumns, checks, foreignKeys);
        this.executeSqlSimple(null, null, createSql);
        List<String> targetColumns = new ArrayList<>();
        List<String> sourceColumns = new ArrayList<>();
        for (DBColumn column : retainedColumns) {
            if (column.isCreated()) {
                continue;
            }
            String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
            targetColumns.add(this.quote(column.getName()));
            sourceColumns.add(this.quote(sourceName));
        }
        if (!targetColumns.isEmpty()) {
            String insertSql = "INSERT INTO " + this.quote(temporaryName)
                    + " (" + String.join(", ", targetColumns) + ") SELECT "
                    + String.join(", ", sourceColumns) + " FROM " + this.quote(originalName);
            this.executeSqlSimple(null, null, insertSql);
        }
        this.executeSqlSimple(null, null, "DROP TABLE " + this.quote(originalName));
        this.executeSqlSimple(null, null, "ALTER TABLE " + this.quote(temporaryName)
                + " RENAME TO " + this.quote(targetName));
        List<DBIndex> indexes;
        if (param.hasIndex()) {
            indexes = new ArrayList<>(param.getIndexes());
        } else {
            indexes = new ArrayList<>(this.selectIndexes(this.indexesParam(null, null, originalName)));
        }
        for (DBIndex index : indexes) {
            if (index == null || index.isDeleted()) {
                continue;
            }
            index.setTableName(targetName);
            String definition = AccessDdlUtil.indexDefinition(index, targetName);
            if (StringUtil.isNotBlank(definition)) {
                this.executeSqlSimple(null, null, definition);
            }
        }
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("Access table rename parameter is empty");
        }
        String sql = "ALTER TABLE " + this.quote(param.getName())
                + " RENAME TO " + this.quote(param.getNewName());
        this.executeSqlSimple(null, null, sql);
    }

    @Override
    public void clearTable(DBTable object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        this.executeSqlSimple(null, null, "DELETE FROM " + this.quote(object.getName()));
    }

    @Override
    public void truncateTable(DBTable object) {
        // Access 无 TRUNCATE，用 DELETE FROM 清空（不重置自增）
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        this.executeSqlSimple(null, null, "DELETE FROM " + this.quote(object.getName()));
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        this.executeSqlSimple(null, null, "DROP TABLE " + this.quote(object.getName()));
    }

    @Override
    public String showCreateIndex(DBIndex index) {
        return this.selectIndexDefinition(index);
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.checkWritable();
        if (index == null || StringUtil.isBlank(index.getName())) {
            throw new ShellException("Access index name is empty");
        }
        DBIndex target = this.resolveIndex(index);
        if (target == null || StringUtil.isBlank(target.getTableName())) {
            throw new ShellException("Access index does not exist: " + index.getName());
        }
        String tableName = target.getTableName();
        List<DBColumn> columns = new ArrayList<>(this.selectColumns(new DBColumnSelectParam(null, null, tableName)));
        if (columns.isEmpty()) {
            throw new ShellException("Access table does not exist: " + tableName);
        }
        List<? extends DBCheck> sourceChecks = this.selectChecks(new DBCheckSelectParam(null, null, tableName));
        List<? extends DBForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(null, null, tableName));
        List<DBIndex> remaining = new ArrayList<>();
        for (DBIndex item : this.selectIndexes(this.indexesParam(null, null, tableName))) {
            if (item != null && !StringUtil.equalsIgnoreCase(item.getName(), target.getName())) {
                remaining.add(item);
            }
        }
        String temporaryName = "__easyshell_new_" + UUID.randomUUID().toString().replace("-", "");
        List<DBCheck> checks = this.copyChecksForRebuild(sourceChecks, temporaryName);
        String createSql = AccessTableCreateSqlGenerator.createTable(temporaryName, columns, checks, foreignKeys);
        this.executeSqlSimple(null, null, createSql);
        List<String> copied = columns.stream()
                .filter(column -> StringUtil.isNotBlank(column.getName()))
                .map(column -> this.quote(column.getName()))
                .toList();
        if (!copied.isEmpty()) {
            String columnSql = String.join(", ", copied);
            this.executeSqlSimple(null, null, "INSERT INTO " + this.quote(temporaryName)
                    + " (" + columnSql + ") SELECT " + columnSql + " FROM " + this.quote(tableName));
        }
        this.executeSqlSimple(null, null, "DROP TABLE " + this.quote(tableName));
        this.executeSqlSimple(null, null, "ALTER TABLE " + this.quote(temporaryName)
                + " RENAME TO " + this.quote(tableName));
        for (DBIndex item : remaining) {
            item.setTableName(tableName);
            String definition = AccessDdlUtil.indexDefinition(item, tableName);
            if (StringUtil.isNotBlank(definition)) {
                this.executeSqlSimple(null, null, definition);
            }
        }
    }

    /**
     * 按名称解析索引（补齐所属表与字段）
     *
     * @param object 索引
     * @return 索引
     */
    private DBIndex resolveIndex(DBIndex object) {
        if (object == null) {
            return null;
        }
        if (StringUtil.isNotBlank(object.getTableName()) && CollectionUtil.isNotEmpty(object.getColumns())) {
            return object;
        }
        try {
            DBIndexSelectParam param = new DBIndexSelectParam(null, null, object.getName());
            param.setTableName(object.getTableName());
            List<? extends DBIndex> found = this.selectIndexes(param);
            for (DBIndex item : found) {
                if (StringUtil.equalsIgnoreCase(item.getName(), object.getName())) {
                    return item;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public void dropIndexIfExists(DBIndex object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        try {
            this.dropIndex(object);
        } catch (ShellException ex) {
            if (ex.getMessage() == null || !ex.getMessage().contains("does not exist")) {
                throw ex;
            }
        }
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("Access table clone parameter is empty");
        }
        String sourceName = param.getName();
        String targetName = param.getNewName();
        List<DBColumn> sourceColumns = new ArrayList<>(
                this.selectColumns(new DBColumnSelectParam(null, null, sourceName)));
        if (sourceColumns.isEmpty()) {
            throw new ShellException("Access table does not exist: " + sourceName);
        }
        if (this.selectTable(this.tableParam(null, null, targetName)) != null
                || this.clientSelectView(targetName) != null) {
            throw new ShellException("Access object already exists: " + targetName);
        }
        List<DBColumn> cloneColumns = new ArrayList<>();
        for (DBColumn column : sourceColumns) {
            AccessColumn copy = new AccessColumn();
            copy.copy((AccessColumn) column);
            copy.setTableName(targetName);
            copy.setDeleted(false);
            cloneColumns.add(copy);
        }
        List<AccessCheck> cloneChecks = new ArrayList<>();
        for (DBCheck check : this.selectChecks(new DBCheckSelectParam(null, null, sourceName))) {
            AccessCheck copy = new AccessCheck();
            copy.copy((AccessCheck) check);
            copy.setName(ShellAccessClient.scopedName(targetName, check.getName()));
            copy.setTableName(targetName);
            cloneChecks.add(copy);
        }
        List<AccessForeignKey> cloneForeignKeys = new ArrayList<>();
        for (DBForeignKey foreignKey : this.selectForeignKeys(new DBForeignKeySelectParam(null, null, sourceName))) {
            AccessForeignKey copy = new AccessForeignKey();
            copy.copy((AccessForeignKey) foreignKey);
            copy.setName(ShellAccessClient.scopedName(targetName, foreignKey.getName()));
            copy.setTableName(targetName);
            cloneForeignKeys.add(copy);
        }
        String createSql = AccessTableCreateSqlGenerator.createTable(targetName, cloneColumns,
                cloneChecks, cloneForeignKeys);
        this.executeSqlSimple(null, null, createSql);
        if (param.isIncludeRecord()) {
            List<String> columnNames = cloneColumns.stream()
                    .filter(column -> StringUtil.isNotBlank(column.getName()))
                    .map(column -> this.quote(column.getName()))
                    .toList();
            if (!columnNames.isEmpty()) {
                String columnSql = String.join(", ", columnNames);
                this.executeSqlSimple(null, null, "INSERT INTO " + this.quote(targetName)
                        + " (" + columnSql + ") SELECT " + columnSql + " FROM " + this.quote(sourceName));
            }
        }
        for (DBIndex index : this.selectIndexes(this.indexesParam(null, null, sourceName))) {
            if (index == null || index.isDeleted() || StringUtil.isBlank(index.getName())) {
                continue;
            }
            AccessIndex copy = new AccessIndex();
            copy.copy((AccessIndex) index);
            copy.setName(ShellAccessClient.scopedName(targetName, index.getName()));
            copy.setTableName(targetName);
            String definition = AccessDdlUtil.indexDefinition(copy, targetName);
            if (StringUtil.isNotBlank(definition)) {
                this.executeSqlSimple(null, null, definition);
            }
        }
        return targetName;
    }

    /**
     * 生成带表名前缀且不超长（Access 标识符上限 64）的对象名
     *
     * @param prefix 前缀
     * @param name   原名
     * @return 新名称
     */
    private static String scopedName(String prefix, String name) {
        String value = StringUtil.blankToDefault(prefix, "") + "_" + StringUtil.blankToDefault(name, "");
        return value.length() <= 60 ? value : value.substring(0, 60);
    }

    private String columnDefinition(DBColumn column) {
        return this.columnDefinition(column, true);
    }

    private String columnDefinition(DBColumn column, boolean inlinePrimary) {
        StringBuilder builder = new StringBuilder(this.quote(column.getName())).append(' ');
        if (column.isAutoIncrement() && inlinePrimary && column.isPrimaryKey()) {
            builder.append("COUNTER PRIMARY KEY");
        } else if (column.isAutoIncrement()) {
            builder.append("COUNTER");
        } else {
            builder.append(this.ddlType(column));
            if (inlinePrimary && column.isPrimaryKey()) {
                builder.append(" PRIMARY KEY");
            } else if (!column.isNullable()) {
                builder.append(" NOT NULL");
            }
        }
        String defaultValue = this.defaultLiteral(column);
        if (defaultValue != null) {
            builder.append(" DEFAULT ").append(defaultValue);
        }
        return builder.toString();
    }

    private String ddlType(DBColumn column) {
        String rawType = column.getType() == null ? "" : column.getType().trim().toUpperCase(Locale.ROOT);
        int index = rawType.indexOf('(');
        String baseType = (index > 0 ? rawType.substring(0, index) : rawType).trim();
        Integer size = column.getSize();
        if (size == null) {
            size = parseSize(rawType);
        }
        Integer digits = column.getDigits();
        return switch (baseType) {
            case "COUNTER", "AUTOINCREMENT", "AUTO_INCREMENT", "IDENTITY" -> "COUNTER";
            case "INTEGER", "INT", "INT4", "MEDIUMINT", "BIGINT", "INT8", "LONG" -> "LONG";
            case "SMALLINT", "INT2", "TINYINT", "BYTE" -> "SMALLINT";
            case "DOUBLE", "DOUBLE PRECISION", "FLOAT", "FLOAT8", "REAL", "SINGLE" -> "DOUBLE";
            case "DECIMAL", "NUMERIC", "NUMBER", "DEC" -> {
                int precision = size != null && size > 0 ? Math.min(size, 28) : 18;
                int scale = digits != null && digits > 0 ? Math.min(digits, precision) : 0;
                yield "DECIMAL(" + precision + "," + scale + ")";
            }
            case "CURRENCY" -> "CURRENCY";
            case "TEXT", "VARCHAR", "NVARCHAR", "CHAR", "NCHAR", "CHARACTER", "CHARACTER VARYING", "STRING" -> {
                if (size != null && size > 0 && size <= 255) {
                    yield "TEXT(" + size + ")";
                }
                yield "MEMO";
            }
            case "MEMO", "LONGVARCHAR", "LONGNVARCHAR", "CLOB", "NCLOB", "LONGTEXT", "MEDIUMTEXT" -> "MEMO";
            case "DATETIME", "TIMESTAMP", "TIMESTAMP WITHOUT TIME ZONE", "DATETIME2", "SMALLDATETIME" -> "DATETIME";
            case "DATE" -> "DATE";
            case "TIME", "TIME WITHOUT TIME ZONE" -> "TIME";
            case "BOOLEAN", "BOOL", "YESNO", "BIT" -> "YESNO";
            case "BINARY", "FIXED" -> "BINARY(" + (size != null && size > 0 ? Math.min(size, 255) : 255) + ")";
            case "VARBINARY", "VARBINARY2", "RAW", "BYTEA" -> "VARBINARY("
                    + (size != null && size > 0 ? Math.min(size, 4000) : 255) + ")";
            case "BLOB", "LONGVARBINARY", "OLE", "OLEOBJECT", "IMAGE", "LONGBLOB", "MEDIUMBLOB" -> "OLE";
            default -> baseType.isEmpty() ? "TEXT(255)" : baseType;
        };
    }

    private static Integer parseSize(String type) {
        if (StringUtil.isBlank(type)) {
            return null;
        }
        int start = type.indexOf('(');
        int end = type.indexOf(')');
        if (start < 0 || end <= start + 1) {
            return null;
        }
        String content = type.substring(start + 1, end).trim();
        int comma = content.indexOf(',');
        if (comma >= 0) {
            content = content.substring(0, comma).trim();
        }
        try {
            return Integer.parseInt(content);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String defaultLiteral(DBColumn column) {
        Object value = column.getDefaultValue();
        if (value == null) {
            return null;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        String upper = text.toUpperCase(Locale.ROOT);
        if (upper.equals("NULL") || upper.equals("TRUE") || upper.equals("FALSE")
                || text.matches("[-+]?\\d+(\\.\\d+)?")
                || (text.startsWith("'") && text.endsWith("'") && text.length() >= 2)
                || (text.startsWith("#") && text.endsWith("#") && text.length() >= 2)
                || text.matches("(?i)^[A-Z_][A-Z0-9_]*\\(.*\\)$")) {
            return text;
        }
        return "'" + text.replace("'", "''") + "'";
    }

    private boolean isValidForeignKey(DBForeignKey foreignKey) {
        return foreignKey != null
                && !foreignKey.isDeleted()
                && StringUtil.isNotBlank(foreignKey.getName())
                && CollectionUtil.isNotEmpty(foreignKey.getColumns())
                && CollectionUtil.isNotEmpty(foreignKey.getReferencedColumns())
                && StringUtil.isNotBlank(foreignKey.getReferencedTable());
    }

    private String foreignKeyDefinition(DBForeignKey foreignKey) {
        List<String> columns = foreignKey.getColumns();
        String referencedTable = foreignKey.getReferencedTable();
        if (CollectionUtil.isEmpty(columns) || StringUtil.isBlank(referencedTable)) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        if (StringUtil.isNotBlank(foreignKey.getName())) {
            builder.append("CONSTRAINT ").append(this.quote(foreignKey.getName())).append(' ');
        }
        builder.append("FOREIGN KEY (")
                .append(columns.stream().map(this::quote).collect(Collectors.joining(", ")))
                .append(") REFERENCES ").append(this.quote(referencedTable));
        List<String> referencedColumns = foreignKey.getReferencedColumns();
        if (CollectionUtil.isNotEmpty(referencedColumns)) {
            builder.append(" (")
                    .append(referencedColumns.stream().map(this::quote).collect(Collectors.joining(", ")))
                    .append(')');
        }
        this.appendPolicy(builder, "ON DELETE", foreignKey.getDeletePolicy());
        this.appendPolicy(builder, "ON UPDATE", foreignKey.getUpdatePolicy());
        return builder.toString();
    }

    private void appendPolicy(StringBuilder builder, String prefix, String policy) {
        if (StringUtil.isBlank(policy)) {
            return;
        }
        String value = policy.trim().toUpperCase(Locale.ROOT);
        switch (value) {
            case "CASCADE", "SET NULL", "SET DEFAULT" ->
                    builder.append(' ').append(prefix).append(' ').append(value);
            default -> {
                // NO ACTION / RESTRICT 为默认语义，Access DDL 不输出
            }
        }
    }

    private String indexDefinition(DBIndex index, String defaultTableName) {
        if (index == null || StringUtil.isBlank(index.getName())) {
            return null;
        }
        String tableName = StringUtil.isNotBlank(index.getTableName())
                ? index.getTableName() : defaultTableName;
        List<DBIndexColumn> columns = index.getColumns();
        if (StringUtil.isBlank(tableName) || CollectionUtil.isEmpty(columns)) {
            String definition = StringUtil.blankToDefault(index.getDefinition(), index.getCreateDefinition());
            return StringUtil.isNotBlank(definition) ? definition.trim() : null;
        }
        StringBuilder builder = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            builder.append("UNIQUE ");
        }
        builder.append("INDEX ").append(this.quote(index.getName()))
                .append(" ON ").append(this.quote(tableName)).append(" (")
                .append(columns.stream()
                        .map(DBIndexColumn::getColumnName)
                        .map(this::quote)
                        .collect(Collectors.joining(", ")))
                .append(')');
        if (StringUtil.isNotBlank(index.getWhere())) {
            builder.append(" WHERE ").append(index.getWhere());
        }
        return builder.toString();
    }

    // ===== Jet 原生写入辅助 =====

    /**
     * 获取 Access 文件路径
     *
     * @return 文件路径
     */
    private Path accessFilePath() {
        String path = ShellAccessHelper.filePath(this.shellConnect);
        if (StringUtil.isBlank(path)) {
            throw new ShellException("Access database file path is empty");
        }
        return Path.of(path).toAbsolutePath().normalize();
    }

    /**
     * 释放当前连接并获取驱动类加载器
     * <p>
     * Jackcess 写文件前必须先关闭 UCanAccess 连接，避免驱动关闭时用内存镜像覆盖外部写入；
     * 类加载器必须在关闭连接前从真实连接的类解析，供写入后的缓存清理复用。
     *
     * @return 驱动类加载器
     */
    private ClassLoader releaseForJetWrite() {
        ClassLoader loader = null;
        try {
            if (this.connManager != null) {
                Connection connection = this.connManager.connection();
                loader = ShellAccessJetHelper.driverClassLoader(connection);
            }
        } catch (Exception ignored) {
        }
        if (loader == null) {
            loader = Thread.currentThread().getContextClassLoader();
        }
        if (this.connManager != null) {
            try {
                this.connManager.close();
            } catch (Exception ignored) {
            }
            this.connManager = null;
        }
        return loader;
    }

    // ===== 视图 =====

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getView() == null) {
            throw new ShellException("Access view create parameter is empty");
        }
        String name = StringUtil.blankToDefault(param.getViewName(), param.getView().getName());
        if (StringUtil.isBlank(name)) {
            throw new ShellException("Access view name is empty");
        }
        String definition = param.getView().getDefinition();
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Access view definition is empty");
        }
        Path path = this.accessFilePath();
        ClassLoader loader = this.releaseForJetWrite();
        try {
            ShellAccessJetHelper.createView(path, loader, name, definition);
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getView() == null) {
            throw new ShellException("Access view alert parameter is empty");
        }
        DBView view = param.getView();
        String oldName = StringUtil.blankToDefault(view.originalName(), view.getName());
        if (StringUtil.isBlank(oldName)) {
            throw new ShellException("Access view name is empty");
        }
        String newName = StringUtil.blankToDefault(view.getName(), oldName);
        String definition = view.getDefinition();
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Access view definition is empty");
        }
        Path path = this.accessFilePath();
        ClassLoader loader = this.releaseForJetWrite();
        try {
            ShellAccessJetHelper.alertView(path, loader, oldName, newName, definition);
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("Access view rename parameter is empty");
        }
        Path path = this.accessFilePath();
        ClassLoader loader = this.releaseForJetWrite();
        try {
            ShellAccessJetHelper.renameView(path, loader, param.getName(), param.getNewName());
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("Access view clone parameter is empty");
        }
        String sourceName = param.getName();
        String newName = param.getNewName();
        DBView source = this.clientSelectView(sourceName);
        if (source == null) {
            throw new ShellException("Access view does not exist: " + sourceName);
        }
        if (StringUtil.isNotBlank(newName) && this.clientSelectView(newName) != null) {
            throw new ShellException("Access view already exists: " + newName);
        }
        String definition = source.getDefinition();
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Access view definition is empty: " + sourceName);
        }
        Path path = this.accessFilePath();
        ClassLoader loader = this.releaseForJetWrite();
        try {
            ShellAccessJetHelper.createView(path, loader, newName, definition);
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
    }

    /**
     * 按名称查询视图（不抛异常）
     *
     * @param viewName 视图名称
     * @return 视图对象
     */
    private DBView clientSelectView(String viewName) {
        if (StringUtil.isBlank(viewName)) {
            return null;
        }
        try {
            return this.selectView(this.viewParam(null, null, viewName));
        } catch (Exception ex) {
            return null;
        }
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        if (view == null || StringUtil.isBlank(view.getName())) {
            throw new ShellException("Access view name is empty");
        }
        Path path = this.accessFilePath();
        ClassLoader loader = this.releaseForJetWrite();
        try {
            ShellAccessJetHelper.dropView(path, loader, view.getName());
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        Path path = this.accessFilePath();
        ClassLoader loader = this.releaseForJetWrite();
        try {
            ShellAccessJetHelper.dropView(path, loader, object.getName());
        } catch (ShellException ex) {
            if (ex.getMessage() == null || !ex.getMessage().contains("does not exist")) {
                throw ex;
            }
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.checkWritable();
        throw this.unsupported("DROP TRIGGER");
    }

    @Override
    public void dropTriggerIfExists(DBTrigger trigger) {
        this.checkWritable();
        throw this.unsupported("DROP TRIGGER");
    }

    @Override
    public void executeTriggerSql(String database, String schema, List<String> sqlList) {
        this.checkWritable();
        throw this.unsupported("TRIGGER");
    }

    @Override
    public void createType(DBType type) {
        this.checkWritable();
        throw this.unsupported("CREATE TYPE");
    }

    @Override
    public void alertType(DBType type) {
        this.checkWritable();
        throw this.unsupported("ALTER TYPE");
    }

    @Override
    public void renameType(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME TYPE");
    }

    @Override
    public void cloneType(DBCloneParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE TYPE");
    }

    @Override
    public void dropType(DBType type) {
        this.checkWritable();
        throw this.unsupported("DROP TYPE");
    }

    @Override
    public void dropTypeIfExists(DBType object) {
        this.checkWritable();
        throw this.unsupported("DROP TYPE");
    }

    @Override
    public void executeTypeSql(String database, String schema, List<String> sqlList) {
        this.checkWritable();
        throw this.unsupported("TYPE");
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE SEQUENCE");
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER SEQUENCE");
    }

    @Override
    public void renameSequence(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME SEQUENCE");
    }

    @Override
    public void cloneSequence(DBCloneParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE SEQUENCE");
    }

    @Override
    public void dropSequence(DBSequence sequence) throws SQLException {
        this.checkWritable();
        throw this.unsupported("DROP SEQUENCE");
    }

    @Override
    public void dropSequenceIfExists(DBSequence object) throws SQLException {
        this.checkWritable();
        throw this.unsupported("DROP SEQUENCE");
    }

    @Override
    public void restartSequence(DBSequenceRestartParam param) {
        this.checkWritable();
        throw this.unsupported("RESTART SEQUENCE");
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE FUNCTION");
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE PROCEDURE");
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER FUNCTION");
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER PROCEDURE");
    }

    @Override
    public void renameFunction(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME FUNCTION");
    }

    @Override
    public void renameProcedure(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME PROCEDURE");
    }

    @Override
    public void cloneFunction(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE FUNCTION");
    }

    @Override
    public void cloneProcedure(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE PROCEDURE");
    }

    @Override
    public void dropFunction(DBFunction function) throws Exception {
        this.checkWritable();
        throw this.unsupported("DROP FUNCTION");
    }

    @Override
    public void dropFunctionIfExists(DBFunction object) throws Exception {
        this.checkWritable();
        throw this.unsupported("DROP FUNCTION");
    }

    @Override
    public void dropProcedure(DBProcedure procedure) throws Exception {
        this.checkWritable();
        throw this.unsupported("DROP PROCEDURE");
    }

    @Override
    public void dropProcedureIfExists(DBProcedure object) throws Exception {
        this.checkWritable();
        throw this.unsupported("DROP PROCEDURE");
    }

    @Override
    public void createEvent(DBEventCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE EVENT");
    }

    @Override
    public void alertEvent(DBEventAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER EVENT");
    }

    @Override
    public void renameEvent(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME EVENT");
    }

    @Override
    public void cloneEvent(DBCloneParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE EVENT");
    }

    @Override
    public void dropEvent(DBEvent event) {
        this.checkWritable();
        throw this.unsupported("DROP EVENT");
    }

    @Override
    public void dropEventIfExists(DBEvent object) {
        this.checkWritable();
        throw this.unsupported("DROP EVENT");
    }

    @Override
    public <T extends DBSequence> List<T> selectSequences(DBSequenceSelectParam param) {
        return List.of();
    }
}
