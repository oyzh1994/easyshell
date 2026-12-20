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
import cn.oyzh.easyshell.util.access.ShellAccessViewUtil;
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
import java.util.Collection;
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
 *     <li>视图为 Jet 保存查询：经 Jackcess 写回 {@code MSysObjects/MSysQueries} 支持创建、设计、删除、重命名与克隆；简单单表查询可更新，复杂查询只读；触发器、函数、过程、类型、序列、事件不存在，查询返回空、写入抛不支持异常；</li>
 *     <li>DDL 支持建表、加列、重命名、删除/清空表，以及改/删列、主键/外键/唯一约束变更与建/改/删索引（列与索引变更走整表重建）；CHECK 不持久化恒不支持；</li>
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

    protected volatile ShellAccessConnManager connManager;

    /**
     * 驱动隔离类加载器缓存
     * <p>
     * releaseForJetWrite 会关闭并置空 connManager，之后若连续进行 Jackcess 写入，
     * 仍需要原驱动类加载器来加载 shaded Jackcess，不能退回上下文类加载器。
     */
    private ClassLoader jetDriverLoader;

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
        Connection connection = this.connection();
        if (connection == null) {
            throw new ShellException("Access connection is unavailable");
        }
        this.getConnManager().recordScope(database, schema);
        return connection;
    }

    @Override
    public synchronized ShellAccessConnManager getConnManager() {
        ShellAccessConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellAccessHelper.connConfig(this.shellConnect));
            // 配置完成后再发布到字段，避免并发线程看到未配置（config == null）的管理器：
            // DBConnManager.connection() 在 config == null 时返回 null，曾导致
            // selectColumns 偶发 "connection is null" 空指针。
            this.connManager = manager;
        }
        return manager;
    }

    /**
     * 创建 Access 连接管理器
     *
     * @return 连接管理器
     */
    protected ShellAccessConnManager createConnManager() {
        return new ShellAccessConnManager();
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
     * 默认作用域名称（连接名为空时使用，与 Access 树根节点 dbName 保持一致）
     */
    public static final String DEFAULT_DB_NAME = "access";

    /**
     * 获取当前连接的 catalog
     *
     * @return catalog
     */
    public String currentCatalog() {
        return null;
    }

    /**
     * 获取 Access 作用域名称
     * <p>
     * Access 为单文件库，没有库/模式层级，作用域取连接名；记录页按
     * 「作用域:表名」注册监听器，字段元数据必须回填同一作用域名称，
     * 否则单元格改完「应用」按钮一直是禁用状态。
     *
     * @return 作用域名称
     */
    public String scopeName() {
        String name = this.connectName();
        return StringUtil.isBlank(name) ? DEFAULT_DB_NAME : name;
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
            // 表说明保存在 Jet 表属性 Description 中，UCanAccess 元数据不读取；
            // 表设计页/克隆按表名读取或全量读取时补充回显，普通列表查询不额外打开文件
            if (!tables.isEmpty() && (param.isFull() || StringUtil.isNotBlank(param.getTableName()))) {
                List<String> tableNames = new ArrayList<>();
                for (T table : tables) {
                    tableNames.add(table.getName());
                }
                Map<String, String> descriptions = ShellAccessJetHelper.readTableDescriptions(
                        this.accessFilePath(), ShellAccessJetHelper.driverClassLoader(connection), tableNames);
                for (T table : tables) {
                    if (table instanceof AccessTable accessTable) {
                        accessTable.setDescription(descriptions.get(table.getName()));
                    }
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
            // 简单单表查询视图可经 UCanAccess 直接写入，复杂查询保持只读。
            for (T view : views) {
                if (view instanceof AccessView accessView) {
                    String definition = accessView.getDefinition();
                    if (StringUtil.isBlank(definition)) {
                        definition = jetDefinitions.get(accessView.getName() == null ? ""
                                : accessView.getName().toLowerCase(Locale.ROOT));
                    }
                    accessView.setUpdatable(StringUtil.isNotBlank(definition)
                            && StringUtil.isNotBlank(ShellAccessViewUtil.updatableTable(definition)));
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
                view.setUpdatable(StringUtil.isNotBlank(ShellAccessViewUtil.updatableTable(definition)));
                return;
            }
            definition = this.viewSelectDefinition(connection, catalog, schema, view.getName());
            if (StringUtil.isNotBlank(definition)) {
                view.setDefinition(definition);
                view.setCreateDefinition(AccessViewCreateSqlGenerator.createViewPreview(view.getName(), definition));
                view.setUpdatable(StringUtil.isNotBlank(ShellAccessViewUtil.updatableTable(definition)));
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
                    if (StringUtil.isBlank(column.getDbName())) {
                        // UCanAccess 的 TABLE_CAT 恒为 null，且 applyScope 会清空参数里的作用域；
                        // 记录页按「作用域:表名」查找变更监听器，这里统一回填连接作用域名。
                        column.setDbName(this.scopeName());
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
//        return this.selectColumnsWithQueryFallback(param);
        List<DBColumn> columns = this.selectColumnsWithQueryFallback(param);
        this.applyViewUpdateKeyColumns(param, columns);
        return columns;
    }

    /**
     * 为可更新视图回填基础表的主键/自增标记
     * <p>
     * UCanAccess 的查询结果集元数据不包含主键信息，可更新视图需要借助基础表元数据
     * 还原主键列，记录页才能按主键更新、删除并回填新增生成键。
     *
     * @param param   字段查询参数
     * @param columns 视图字段
     */
    private void applyViewUpdateKeyColumns(DBColumnSelectParam param, List<DBColumn> columns) {
        if (CollectionUtil.isEmpty(columns) || StringUtil.isBlank(param.getTableName())) {
            return;
        }
        try {
            String definition = this.accessViewDefinition(param.getTableName());
            String tableName = ShellAccessViewUtil.updatableTable(definition);
            if (StringUtil.isBlank(tableName)) {
                return;
            }
            List<DBColumn> baseColumns = this.selectColumns(new DBColumnSelectParam(null, null, tableName));
            for (DBColumn column : columns) {
                for (DBColumn baseColumn : baseColumns) {
                    if (StringUtil.equalsIgnoreCase(column.getName(), baseColumn.getName())) {
                        if (baseColumn.isPrimaryKey()) {
                            column.setPrimaryKey(true);
                        }
                        if (baseColumn.isAutoIncrement()) {
                            column.setAutoIncrement(true);
                        }
                        break;
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Apply Access view key columns failed: {}", ex.getMessage());
        }
    }

    /**
     * 读取视图定义文本
     *
     * @param viewName 视图名称
     * @return 视图定义，读取失败时返回 null
     */
    private String accessViewDefinition(String viewName) {
        if (StringUtil.isBlank(viewName)) {
            return null;
        }
        try {
            Connection connection = this.connection(null, null);
            Map<String, String> definitions = this.jetViewDefinitions(connection);
            return definitions.get(viewName.toLowerCase(Locale.ROOT));
        } catch (Exception ex) {
            JulLog.debug("Read Access view definition failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 查询字段，JDBC 元数据未返回时回退到查询语句的列元数据
     * <p>
     * UCanAccess 的 {@link DatabaseMetaData#getColumns} 不会暴露 Jet 查询对象（视图）的列，
     * 而 Access 视图记录页需要字段列表才能渲染表头与行数据，因此元数据为空时通过
     * {@code SELECT * FROM <view> WHERE 1 = 0} 的 {@link ResultSetMetaData} 反推列定义。
     *
     * @param param 字段查询参数
     * @return 字段列表
     */
    private List<DBColumn> selectColumnsWithQueryFallback(DBColumnSelectParam param) {
        List<DBColumn> columns = this.selectColumns(param);
        if (!columns.isEmpty()) {
            return columns;
        }
        return this.selectColumnsByQuery(param);
    }

    /**
     * 通过查询结果集元数据反推列定义
     *
     * @param param 字段查询参数
     * @return 字段列表
     */
    private List<DBColumn> selectColumnsByQuery(DBColumnSelectParam param) {
        List<DBColumn> columns = new ArrayList<>();
        String tableName = param.getTableName();
        if (StringUtil.isBlank(tableName)) {
            return columns;
        }
        try {
            String catalog = this.scopeCatalog(param);
            String schema = this.scopeSchema(param);
            Connection connection = this.connection(catalog, schema);
            String sql = "SELECT * FROM " + this.tableQualified(catalog, schema, tableName) + " WHERE 1 = 0";
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                ResultSetMetaData metaData = resultSet.getMetaData();
                for (int i = 1; i <= metaData.getColumnCount(); i++) {
                    String name = metaData.getColumnLabel(i);
                    if (StringUtil.isBlank(name)) {
                        name = metaData.getColumnName(i);
                    }
                    String typeName = metaData.getColumnTypeName(i);
                    int typeCode = metaData.getColumnType(i);
                    if (StringUtil.isBlank(typeName)) {
                        typeName = ShellAccessColumnUtil.normalizeJdbcType(typeCode);
                    }
                    AccessColumn column = new AccessColumn();
                    column.setName(name);
                    column.setType(ShellAccessColumnUtil.normalizeType(typeName));
                    column.setTypeCode(String.valueOf(typeCode));
                    int precision = metaData.getPrecision(i);
                    if (precision > 0) {
                        column.setSize(precision);
                    }
                    int scale = metaData.getScale(i);
                    if (scale > 0) {
                        column.setDigits(scale);
                    }
                    column.setPosition(i);
                    column.setDbName(this.scopeName());
                    column.setSchema(schema);
                    column.setTableName(tableName);
                    column.setNullable(metaData.isNullable(i) != ResultSetMetaData.columnNoNulls);
                    try {
                        column.setAutoIncrement(metaData.isAutoIncrement(i));
                    } catch (Exception ignored) {
                    }
                    columns.add(column);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return columns;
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
                Set<String> foreignKeyIndexNames = this.foreignKeyIndexNames(metaData, catalog, schema, tableName);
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
                    // 外键自动索引随外键约束维护，不归入普通索引分组（指定索引名查询时保留）
                    if (StringUtil.isBlank(indexNameFilter)
                            && foreignKeyIndexNames.contains(indexName.toLowerCase(Locale.ROOT))) {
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

    /**
     * 收集表由外键约束自动创建的索引名集合
     * <p>
     * Access/Jet 会为每个外键自动创建与外键同名的索引，UCanAccess 将其作为普通索引返回；
     * 这些索引由外键约束生命周期维护，不能当作普通索引展示、重建或删除。
     *
     * @param metaData  元数据
     * @param catalog   库
     * @param schema    模式
     * @param tableName 表名
     * @return 外键索引名集合（小写）
     */
    private Set<String> foreignKeyIndexNames(DatabaseMetaData metaData, String catalog, String schema,
                                             String tableName) {
        Set<String> names = new HashSet<>();
        try (ResultSet resultSet = metaData.getImportedKeys(catalog, schema, tableName)) {
            while (resultSet.next()) {
                String fkName = getString(resultSet, "FK_NAME");
                if (StringUtil.isNotBlank(fkName)) {
                    names.add(fkName.toLowerCase(Locale.ROOT));
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Access foreign key index metadata unavailable: {}", ex.getMessage());
        }
        return names;
    }

    /**
     * 判断索引是否由某个外键约束自动创建
     *
     * @param index       索引
     * @param foreignKeys 外键集合
     * @return 外键自动索引返回 true
     */
    private static boolean isForeignKeyIndex(DBIndex index, List<? extends DBForeignKey> foreignKeys) {
        if (index == null || foreignKeys == null || StringUtil.isBlank(index.getName())) {
            return false;
        }
        for (DBForeignKey foreignKey : foreignKeys) {
            if (foreignKey != null && StringUtil.equalsIgnoreCase(index.getName(), foreignKey.getName())) {
                return true;
            }
        }
        return false;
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
            // Access/Jet 关系只有级联标记，RESTRICT 与 NO ACTION 语义一致，统一回显为 NO ACTION
            case DatabaseMetaData.importedKeyRestrict -> "NO ACTION";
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
     * UCanAccess 将 CHECK 约束仅保存在内部 HSQLDB 内存镜像中，不会持久化到 Access 文件，
     * 关闭连接重新打开文件后约束即丢失，因此 Access 不支持 CHECK，恒返回空集合。
     */
    @Override
    public <T extends DBCheck> List<T> selectChecks(DBCheckSelectParam param) {
        return List.of();
        // 原实现从内存 HSQLDB 的 INFORMATION_SCHEMA.CHECK_CONSTRAINTS 读取，
        // 只能读到当前 JVM 会话内的临时约束，回显与落库不一致，故整段注释保留：
        // List<T> checks = new ArrayList<>();
        // try {
        //     Connection connection = this.connection();
        //     String sql = "SELECT TC.CONSTRAINT_NAME AS CONSTRAINT_NAME, TC.TABLE_NAME AS TABLE_NAME, "
        //             + "TC.TABLE_SCHEMA AS TABLE_SCHEMA, CC.CHECK_CLAUSE AS CHECK_CLAUSE "
        //             + "FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS TC, INFORMATION_SCHEMA.CHECK_CONSTRAINTS CC "
        //             + "WHERE TC.CONSTRAINT_NAME = CC.CONSTRAINT_NAME "
        //             + "AND TC.CONSTRAINT_SCHEMA = CC.CONSTRAINT_SCHEMA "
        //             + "AND TC.CONSTRAINT_TYPE = 'CHECK'";
        //     try (PreparedStatement statement = connection.prepareStatement(sql);
        //          ResultSet resultSet = statement.executeQuery()) {
        //         while (resultSet.next()) {
        //             String constraintName = getString(resultSet, "CONSTRAINT_NAME");
        //             String tableName = getString(resultSet, "TABLE_NAME");
        //             String tableSchema = getString(resultSet, "TABLE_SCHEMA");
        //             String clause = getString(resultSet, "CHECK_CLAUSE");
        //             if (StringUtil.isBlank(constraintName) || StringUtil.isBlank(tableName)
        //                     || StringUtil.isBlank(clause)) {
        //                 continue;
        //             }
        //             String upperSchema = tableSchema == null ? "" : tableSchema.toUpperCase(Locale.ROOT);
        //             if (upperSchema.startsWith("SYSTEM") || upperSchema.equals("UCA_METADATA")
        //                     || constraintName.toUpperCase(Locale.ROOT).startsWith("SYS_CT")
        //                     || tableName.toUpperCase(Locale.ROOT).startsWith("SYSTEM_")) {
        //                 continue;
        //             }
        //             if (param != null) {
        //                 if (StringUtil.isNotBlank(param.getTableName())
        //                         && !StringUtil.equalsIgnoreCase(param.getTableName(), tableName)) {
        //                     continue;
        //                 }
        //                 if (StringUtil.isNotBlank(param.getCheckName())
        //                         && !StringUtil.equalsIgnoreCase(param.getCheckName(), constraintName)) {
        //                     continue;
        //                 }
        //             }
        //             AccessCheck check = new AccessCheck();
        //             check.setName(constraintName);
        //             check.setTableName(tableName);
        //             check.setSchema(tableSchema);
        //             check.setClause(this.normalizeCheckClause(clause, tableSchema, tableName));
        //             checks.add((T) check);
        //         }
        //     }
        // } catch (Exception ex) {
        //     JulLog.debug("Access check constraint metadata unavailable: {}", ex.getMessage());
        // }
        // return checks;
    }

    /**
     * 剥离检查条件中的模式与表限定前缀
     * <p>
     * Access 不支持 CHECK，原回显归一化逻辑整段注释保留。
     *
     * @param clause     原始条件
     * @param schema     模式
     * @param tableName  表名称
     * @return 归一化条件
     */
    // private String normalizeCheckClause(String clause, String schema, String tableName) {
    //     String value = StringUtil.blankToDefault(clause, "").trim();
    //     if (value.isEmpty()) {
    //         return value;
    //     }
    //     String quotedTable = Pattern.quote(tableName);
    //     if (StringUtil.isNotBlank(schema)) {
    //         value = value.replaceAll("(?i)(?<![A-Za-z0-9_`\"\\[\\]])"
    //                 + Pattern.quote(schema) + "\\s*\\.\\s*" + quotedTable + "\\s*\\.\\s*", "");
    //     }
    //     value = value.replaceAll("(?i)(?<![A-Za-z0-9_`\"\\[\\]])"
    //             + quotedTable + "\\s*\\.\\s*", "");
    //     return value.trim();
    // }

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
            columns = this.selectColumnsWithQueryFallback(columnParam);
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
            columns = this.selectColumnsWithQueryFallback(columnParam);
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
        List<String> rawSqlList = DBSqlParser.parseSql(sql, this.getDialect());
        if (this.isReadonly()) {
            for (String item : rawSqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.ACCESS)) {
                    DBQueryResults<AccessExecuteResult> readonlyResults = new DBQueryResults<>();
                    readonlyResults.setErrMsg("Access connection is read-only: " + item.trim());
                    return readonlyResults;
                }
            }
        }
        // 规整 UCanAccess 无法直接解析的历史对象名/含单引号标识符
        List<String> sqlList = new ArrayList<>(rawSqlList.size());
        for (String item : rawSqlList) {
            sqlList.add(AccessSqlUtil.normalizeStatement(item));
        }
        this.printSql(sql);
        // CREATE VIEW/DROP VIEW 无法经 UCanAccess JDBC 执行，单独走 Jackcess 视图写入路径
        if (!this.isReadonly() && sqlList.stream().anyMatch(AccessSqlUtil::isViewStatement)) {
            return this.executeSqlWithViews(database, schema, sqlList);
        }
        // UCanAccess 删表后不会清理 Jet MSysRelationships 中该表的外键关系行，
        // 随后删除被引用表会报 Reference to missing table；删表前先释放连接并移除待删表的关系行
        List<String> dropTableNames = new ArrayList<>();
        for (String item : sqlList) {
            AccessSqlUtil.DropTableStatement dropTable = AccessSqlUtil.parseDropTable(item);
            // 仅处理显式 DROP TABLE IF EXISTS（转储脚本），普通 DROP TABLE 保持原执行路径，
            // 避免整表重建/删除时在语句间关闭连接影响 UCanAccess 内部的临时表状态
            if (dropTable != null && dropTable.ifExists()) {
                dropTableNames.add(dropTable.name());
            }
        }
        if (!this.isReadonly() && !dropTableNames.isEmpty()) {
            this.detachTableRelationshipsBeforeDrop(dropTableNames);
        }
        DBQueryResults<AccessExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean oldAutoCommit = true;
        boolean transactional = true;
        boolean failed = false;
        String failedSql = null;
        try {
            connection = this.connection(database, schema);
            oldAutoCommit = connection.getAutoCommit();
            transactional = oldAutoCommit
                    && sqlList.stream().noneMatch(ShellAccessClient::isTransactionControl);
            if (transactional) {
                transactional = this.beginTransaction(connection);
            }
            statement = connection.createStatement();
            for (String item : sqlList) {
                String execSql = item;
                failedSql = item;
                AccessExecuteResult result = new AccessExecuteResult();
                result.setContent(item);
                long startTime = System.nanoTime();
                try {
                    AccessSqlUtil.DropTableStatement dropTable = AccessSqlUtil.parseDropTable(item);
                    if (dropTable != null && dropTable.ifExists()
                            && !accessTableExists(connection, dropTable.name())) {
                        // 表不存在时 DROP TABLE IF EXISTS 直接按成功空操作处理
                        result.setUpdateCount(0);
                        result.setSuccess(true);
                    } else {
                        if (dropTable != null && dropTable.ifExists()) {
                            // UCanAccess 的 DROP TABLE IF EXISTS 只移除 HSQLDB 镜像，不更新底层 Jet 表清单，
                            // 同连接内随后重建同名表会报 object name already exists；表存在时改写为普通 DROP TABLE
                            execSql = "DROP TABLE " + AccessDdlUtil.quote(dropTable.name());
                            failedSql = execSql;
                        }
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
                    }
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
     * 执行包含视图 DDL 的语句列表。
     * <p>
     * Access 视图为 Jet 保存查询对象，UCanAccess 的 JDBC 不支持 CREATE VIEW/DROP VIEW，
     * 必须释放 JDBC 连接后通过 Jackcess 写入系统表；其余语句逐条交回常规执行路径，
     * 确保视图写入前后 UCanAccess 镜像与文件状态一致。
     *
     * @param database 库名称（忽略）
     * @param schema   模式名称（忽略）
     * @param sqlList  已规整的语句列表
     * @return 执行结果
     */
    private DBQueryResults<AccessExecuteResult> executeSqlWithViews(String database, String schema,
                                                                    List<String> sqlList) {
        DBQueryResults<AccessExecuteResult> results = new DBQueryResults<>();
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            long startTime = System.nanoTime();
            try {
                AccessSqlUtil.CreateViewStatement createView = AccessSqlUtil.parseCreateView(statement);
                AccessSqlUtil.DropViewStatement dropView = createView == null
                        ? AccessSqlUtil.parseDropView(statement) : null;
                AccessExecuteResult result = new AccessExecuteResult();
                result.setContent(statement);
                if (createView != null) {
                    if (createView.replace() && this.clientSelectView(createView.name()) != null) {
                        AccessView existing = new AccessView();
                        existing.setName(createView.name());
                        this.dropView(existing);
                    }
                    AccessView view = new AccessView();
                    view.setName(createView.name());
                    view.setDefinition(createView.definition());
                    this.createView(new DBViewCreateParam<>(view));
                } else if (dropView != null) {
                    AccessView view = new AccessView();
                    view.setName(dropView.name());
                    if (dropView.ifExists()) {
                        this.dropViewIfExists(view);
                    } else {
                        this.dropView(view);
                    }
                } else {
                    DBQueryResults<AccessExecuteResult> subResults =
                            (DBQueryResults<AccessExecuteResult>) this.executeSql(database, schema, statement);
                    if (!subResults.isSuccess()) {
                        results.setErrMsg(subResults.getErrMsg());
                        return results;
                    }
                    if (subResults.getResults() != null) {
                        for (AccessExecuteResult sub : subResults.getResults()) {
                            results.addResult(sub);
                        }
                    }
                    continue;
                }
                result.setUsed(System.nanoTime() - startTime);
                result.setSuccess(true);
                results.addResult(result);
            } catch (Exception ex) {
                String message = ex.getMessage();
                if (StringUtil.isBlank(message)) {
                    message = ex.getClass().getSimpleName();
                }
                results.parseError(new RuntimeException(message + " [SQL: " + statement + "]", ex));
                return results;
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
     * 判断 Access 数据库中是否存在指定表
     *
     * @param connection 连接
     * @param tableName  表名
     * @return 存在返回 true
     * @throws SQLException 异常
     */
    private static boolean accessTableExists(Connection connection, String tableName) throws SQLException {
        try (ResultSet resultSet = connection.getMetaData().getTables(null, null, "%", new String[]{"TABLE"})) {
            while (resultSet.next()) {
                String name = getString(resultSet, "TABLE_NAME");
                if (tableName.equalsIgnoreCase(name)) {
                    return true;
                }
            }
        }
        return false;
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
                if (ex instanceof UndeclaredThrowableException) {
                    // UCanAccess 会话因前序 SQL 失败被关闭后，恢复自动提交会经代理抛出
                    // UndeclaredThrowableException（message/cause 均为空）；原始错误已上报，这里仅记调试日志
                    JulLog.debug("Restore Access auto commit failed: {}", ex.getMessage());
                } else {
                    JulLog.warn("Restore Access auto commit failed", ex);
                }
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
        // UCanAccess 仅在内存 HSQLDB 镜像中保存 CHECK 约束，不会写回 .accdb 文件，
        // 关闭连接重新打开后检查约束会丢失，因此 Access 不声明支持 CHECK（设计页隐藏检查页签）
        return false;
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
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        List<String> normalized = new ArrayList<>(sqlList.size());
        for (String item : sqlList) {
            normalized.add(AccessSqlUtil.normalizeStatement(item));
        }
        // 视图 DDL 必须退出 JDBC 事务改走 Jackcess 写入，不能混在普通批量执行中
        if (normalized.stream().anyMatch(AccessSqlUtil::isViewStatement)) {
            for (String item : normalized) {
                if (StringUtil.isBlank(item)) {
                    continue;
                }
                DBQueryResults<? extends DBQueryResult> results = this.executeSql(database, schema, item);
                if (!results.isSuccess()) {
                    throw new cn.oyzh.fx.db.DBException(new ShellException(results.getErrMsg()));
                }
            }
            return;
        }
        DBClient.super.executeSqlList(database, schema, normalized);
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
        this.rejectUnsupportedChecks(checks);
        List<? extends DBForeignKey> foreignKeys = param.hasForeignKey() ? param.getForeignKeys() : null;
        this.validateForeignKeyTargets(foreignKeys, tableName, null, columns,
                param.hasIndex() ? param.getIndexes() : null);
        List<DBIndex> uniqueIndexes = new ArrayList<>();
        List<DBIndex> plainIndexes = new ArrayList<>();
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                if (AccessDdlUtil.isUniqueConstraintIndex(index)) {
                    uniqueIndexes.add(index);
                } else {
                    plainIndexes.add(index);
                }
            }
        }
        String sql = AccessTableCreateSqlGenerator.createTable(tableName, columns, checks, foreignKeys, uniqueIndexes);
        this.executeSqlSimple(null, null, sql);
        // 索引需在建表后单独创建（唯一索引已作为 UNIQUE 约束内联）
        for (DBIndex index : plainIndexes) {
            String indexSql = AccessDdlUtil.indexDefinition(index, tableName);
            if (StringUtil.isNotBlank(indexSql)) {
                this.executeSqlSimple(null, null, indexSql);
            }
        }
        // 新建表的说明写入 Jet 表属性 Description
        String description = this.tableDescription(param.getTable());
        if (description != null) {
            this.updateTableDescription(tableName, description);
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
        if (param.hasCheck()) {
            this.rejectUnsupportedChecks(param.getChecks());
        }
        boolean renamed = StringUtil.isNotBlank(newName) && !StringUtil.equalsIgnoreCase(newName, originalName);
        boolean updateDescription = this.shouldUpdateTableDescription(table);
        String existingDescription = this.readTableDescription(originalName);
        String desiredDescription = updateDescription ? this.tableDescription(table) : existingDescription;
        if (param.getColumns() == null) {
            // 仅索引/约束变更（无列变更）时，补齐现有列后走整表重建，保证变更真正落库。
            boolean structureChanged = this.hasStructureChange(param);
            if (!structureChanged) {
                if (renamed) {
                    this.renameTable(new DBRenameParam(null, null, originalName, newName));
                }
                if (updateDescription || (renamed && desiredDescription != null)) {
                    this.updateTableDescription(renamed ? newName : originalName, desiredDescription);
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
            if (param.hasForeignKey()) {
                this.validateForeignKeyTargets(param.getForeignKeys(), newName, originalName,
                        retainedColumns, param.hasIndex() ? param.getIndexes() : null);
            }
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
            if (updateDescription || desiredDescription != null) {
                this.updateTableDescription(newName, desiredDescription);
            }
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
        if (updateDescription || (!addColumns.isEmpty() && desiredDescription != null)) {
            this.updateTableDescription(newName, desiredDescription);
        }
    }

    /**
     * 读取表模型中的表说明（空白归一为 null）
     *
     * @param table 表对象
     * @return 表说明
     */
    private String tableDescription(DBTable table) {
        if (table instanceof AccessTable accessTable) {
            return normalizeDescription(accessTable.getDescription());
        }
        return null;
    }

    /**
     * 归一表说明：空白视为清除
     *
     * @param description 原始说明
     * @return 归一说明
     */
    private static String normalizeDescription(String description) {
        return StringUtil.isBlank(description) ? null : description.trim();
    }

    /**
     * 本次保存是否需要更新表说明
     * <p>
     * 从库中读出的表已建立原始快照，按快照比较；直接构造的 API 对象无快照，
     * 只要带非空说明就写入。
     *
     * @param table 表对象
     * @return 是否更新
     */
    private boolean shouldUpdateTableDescription(DBTable table) {
        if (!(table instanceof AccessTable accessTable)) {
            return false;
        }
        String desired = normalizeDescription(accessTable.getDescription());
        if (accessTable.hasOriginalData("description")) {
            return !java.util.Objects.equals(desired,
                    normalizeDescription(accessTable.getOriginalDataString("description")));
        }
        return desired != null;
    }

    /**
     * 读取指定表当前的表说明（Jet 表属性 Description）
     *
     * @param tableName 表名称
     * @return 表说明
     */
    private String readTableDescription(String tableName) {
        if (StringUtil.isBlank(tableName)) {
            return null;
        }
        try {
            Connection connection = this.connection();
            Map<String, String> descriptions = ShellAccessJetHelper.readTableDescriptions(
                    this.accessFilePath(), ShellAccessJetHelper.driverClassLoader(connection), List.of(tableName));
            return normalizeDescription(descriptions.get(tableName));
        } catch (Exception ex) {
            JulLog.debug("Read Access table description failed: table={}, {}", tableName, ex.getMessage());
            return null;
        }
    }

    /**
     * 写入表说明（Jet 表属性 Description）
     *
     * @param tableName   表名称
     * @param description 表说明（为空表示清除）
     */
    private void updateTableDescription(String tableName, String description) {
        Path path = this.accessFilePath();
        ClassLoader loader = this.releaseForJetWrite();
        try {
            ShellAccessJetHelper.writeTableDescription(path, loader, tableName, description);
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
    }

    /**
     * 拒绝 CHECK 约束变更
     * <p>
     * UCanAccess 仅把 CHECK 约束保存在内存 HSQLDB 镜像中，不会写回 Access 文件，
     * 关闭连接重新打开后会丢失，因此明确报不支持而不是静默丢失。
     *
     * @param checks 检查约束集合
     */
    private void rejectUnsupportedChecks(List<? extends DBCheck> checks) {
        if (checks == null) {
            return;
        }
        for (DBCheck check : checks) {
            if (check != null && !check.isDeleted() && StringUtil.isNotBlank(check.getClause())) {
                throw this.unsupported("CHECK");
            }
        }
    }

    /**
     * 校验外键引用目标列是否具备主键或唯一约束。
     * <p>
     * Access/Jet（UCanAccess/HSQLDB）要求外键引用的列必须是目标表的主键或唯一索引/唯一约束列，
     * 否则创建或重建表时抛出 {@code a UNIQUE constraint does not exist on referenced columns}；
     * 这里提前校验并给出可读提示。
     *
     * @param foreignKeys      外键集合
     * @param selfTableName    本次建表/修改后的表名（用于识别自引用外键）
     * @param selfOriginalName 修改前的原表名（新建表时可为空）
     * @param columns          本次目标列
     * @param indexes          本次目标索引
     */
    private void validateForeignKeyTargets(List<? extends DBForeignKey> foreignKeys,
                                           String selfTableName, String selfOriginalName,
                                           List<? extends DBColumn> columns,
                                           List<? extends DBIndex> indexes) {
        if (foreignKeys == null) {
            return;
        }
        for (DBForeignKey foreignKey : foreignKeys) {
            if (foreignKey == null || foreignKey.isDeleted() || !AccessDdlUtil.isValidForeignKey(foreignKey)) {
                continue;
            }
            String referencedTable = foreignKey.getReferencedTable();
            List<String> referencedColumns = foreignKey.getReferencedColumns();
            boolean selfReference = StringUtil.equalsIgnoreCase(referencedTable, selfTableName)
                    || (StringUtil.isNotBlank(selfOriginalName)
                    && StringUtil.equalsIgnoreCase(referencedTable, selfOriginalName));
            List<List<String>> uniqueSets = selfReference ? ShellAccessClient.selfUniqueColumnSets(columns, indexes)
                    : this.tableUniqueColumnSets(referencedTable);
            if (uniqueSets == null) {
                throw new ShellException("Access foreign key '" + foreignKey.getName()
                        + "' references missing table: " + referencedTable);
            }
            if (!ShellAccessClient.hasUniqueColumnSet(referencedColumns, uniqueSets)) {
                throw new ShellException("Access foreign key '" + foreignKey.getName()
                        + "' referenced columns " + referencedTable + "("
                        + String.join(", ", referencedColumns)
                        + ") must be a primary key or unique constraint");
            }
        }
    }

    /**
     * 查询表可用于外键引用的唯一列集合（主键 + UNIQUE 约束）。
     * <p>
     * UCanAccess（HSQLDB 后端）只把主键与 UNIQUE 约束作为外键引用目标；
     * 仅由 {@code CREATE UNIQUE INDEX} 建出的普通唯一索引不会被当作唯一约束，
     * 因此这里直接读取 TABLE_CONSTRAINTS/KEY_COLUMN_USAGE 中的 UNIQUE 约束。
     *
     * @param tableName 表名
     * @return 唯一列集合列表；表不存在返回 null
     */
    private List<List<String>> tableUniqueColumnSets(String tableName) {
        if (this.selectTable(this.tableParam(null, null, tableName)) == null) {
            return null;
        }
        List<List<String>> sets = new ArrayList<>();
        List<String> primaryKeys = this.selectPrimaryKeys(null, null, tableName);
        if (!primaryKeys.isEmpty()) {
            sets.add(primaryKeys);
        }
        sets.addAll(this.tableUniqueConstraintColumnSets(tableName));
        return sets;
    }

    /**
     * 查询表上 UNIQUE 约束的列集合
     *
     * @param tableName 表名
     * @return UNIQUE 约束列集合列表
     */
    private List<List<String>> tableUniqueConstraintColumnSets(String tableName) {
        List<List<String>> sets = new ArrayList<>();
        String sql = "SELECT TC.CONSTRAINT_NAME AS CONSTRAINT_NAME, KCU.TABLE_NAME AS TABLE_NAME, "
                + "KCU.COLUMN_NAME AS COLUMN_NAME, KCU.ORDINAL_POSITION AS ORDINAL_POSITION "
                + "FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS TC, INFORMATION_SCHEMA.KEY_COLUMN_USAGE KCU "
                + "WHERE TC.CONSTRAINT_NAME = KCU.CONSTRAINT_NAME "
                + "AND TC.CONSTRAINT_SCHEMA = KCU.CONSTRAINT_SCHEMA "
                + "AND TC.CONSTRAINT_TYPE = 'UNIQUE'";
        try {
            Connection connection = this.connection();
            Map<String, List<Map.Entry<Integer, String>>> grouped = new LinkedHashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String constraintName = getString(resultSet, "CONSTRAINT_NAME");
                    String rowTable = getString(resultSet, "TABLE_NAME");
                    String columnName = getString(resultSet, "COLUMN_NAME");
                    if (StringUtil.isBlank(constraintName) || StringUtil.isBlank(rowTable)
                            || StringUtil.isBlank(columnName)
                            || !StringUtil.equalsIgnoreCase(tableName, rowTable)) {
                        continue;
                    }
                    Integer position = getInt(resultSet, "ORDINAL_POSITION");
                    grouped.computeIfAbsent(constraintName, key -> new ArrayList<>())
                            .add(Map.entry(position == null ? 0 : position, columnName));
                }
            }
            for (List<Map.Entry<Integer, String>> entries : grouped.values()) {
                entries.sort(Map.Entry.comparingByKey());
                sets.add(entries.stream().map(Map.Entry::getValue).toList());
            }
        } catch (Exception ex) {
            JulLog.debug("Access unique constraint metadata unavailable: {}", ex.getMessage());
        }
        return sets;
    }

    /**
     * 按本次编辑的目标结构计算自引用外键可用的唯一列集合。
     *
     * @param columns 目标列
     * @param indexes 目标索引
     * @return 唯一列集合列表
     */
    private static List<List<String>> selfUniqueColumnSets(List<? extends DBColumn> columns,
                                                           List<? extends DBIndex> indexes) {
        List<List<String>> sets = new ArrayList<>();
        List<String> primaryKeys = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null && !column.isDeleted() && column.isPrimaryKey()
                        && StringUtil.isNotBlank(column.getName())) {
                    primaryKeys.add(column.getName());
                }
            }
        }
        if (!primaryKeys.isEmpty()) {
            sets.add(primaryKeys);
        }
        if (indexes != null) {
            for (DBIndex index : indexes) {
                if (index != null && !index.isDeleted() && index.isUnique()) {
                    List<String> columnNames = ShellAccessClient.indexColumnNames(index);
                    if (!columnNames.isEmpty()) {
                        sets.add(columnNames);
                    }
                }
            }
        }
        return sets;
    }

    /**
     * 取索引列名集合。
     *
     * @param index 索引
     * @return 列名列表
     */
    private static List<String> indexColumnNames(DBIndex index) {
        List<String> names = new ArrayList<>();
        if (index.getColumns() != null) {
            for (DBIndexColumn column : index.getColumns()) {
                if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                    names.add(column.getColumnName());
                }
            }
        }
        return names;
    }

    /**
     * 判断引用列是否与任一唯一列集合相等（无序、忽略大小写）。
     *
     * @param referencedColumns 引用列
     * @param uniqueSets        唯一列集合列表
     * @return 匹配返回 true
     */
    private static boolean hasUniqueColumnSet(List<String> referencedColumns, List<List<String>> uniqueSets) {
        if (referencedColumns == null || referencedColumns.isEmpty()) {
            return false;
        }
        for (List<String> unique : uniqueSets) {
            if (ShellAccessClient.sameColumnSet(unique, referencedColumns)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 比较两个列集合是否相等（忽略顺序与大小写）。
     *
     * @param left  列集合
     * @param right 列集合
     * @return 相等返回 true
     */
    private static boolean sameColumnSet(List<String> left, List<String> right) {
        if (left == null || right == null || left.size() != right.size()) {
            return false;
        }
        List<String> a = new ArrayList<>();
        for (String value : left) {
            a.add(StringUtil.blankToDefault(value, "").toUpperCase(Locale.ROOT));
        }
        List<String> b = new ArrayList<>();
        for (String value : right) {
            b.add(StringUtil.blankToDefault(value, "").toUpperCase(Locale.ROOT));
        }
        Collections.sort(a);
        Collections.sort(b);
        return a.equals(b);
    }

    /**
     * 为整表重建复制 CHECK 约束，名称由共享分配器统一生成。
     *
     * @param source 原始约束
     * @param names  临时约束名分配器
     * @return 重建用约束列表
     */
    private List<DBCheck> copyChecksForRebuild(List<? extends DBCheck> source, RebuildConstraintNames names) {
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
            copy.setTableName(names.tableName());
            copy.setName(names.next(check.getName()));
            result.add(copy);
        }
        return result;
    }

    /**
     * 为整表重建复制外键，名称由共享分配器统一生成。
     * <p>
     * Access/Jet 的外键约束名与 CHECK/UNIQUE 约束名一样在库内全局唯一，旧表 DROP 之前其约束仍占用原名；
     * 直接以原名创建临时表会报 {@code object name already exists}。
     *
     * @param source 原始外键
     * @param names  临时约束名分配器
     * @return 重建用外键列表
     */
    private List<DBForeignKey> copyForeignKeysForRebuild(List<? extends DBForeignKey> source, RebuildConstraintNames names) {
        List<DBForeignKey> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (DBForeignKey foreignKey : source) {
            if (foreignKey == null || foreignKey.isDeleted()) {
                continue;
            }
            AccessForeignKey copy = new AccessForeignKey();
            copy.copyForeignKey(foreignKey);
            copy.setTableName(names.tableName());
            copy.setName(names.next(foreignKey.getName()));
            result.add(copy);
        }
        return result;
    }

    /**
     * 重建临时约束名分配器（CHECK/外键/UNIQUE 约束共用同一序号，确保同表内绝不重名）。
     * <p>
     * Access 标识符上限 64 字符，约束名库内全局唯一且旧表 DROP 前原名仍被占用，
     * 因此以短随机前缀 + 全局递增序号 + 原名（剥离上次重建前缀并截断）构造可用且不冲突的临时名。
     * 共享序号可避免不同类别的约束在剥离残留临时前缀后得到相同基础名时生成同名约束。
     */
    private static final class RebuildConstraintNames {

        /**
         * 临时表名
         */
        private final String tableName;

        /**
         * 目标表名（用于剥离历史残留的表名前缀）
         */
        private final String originalTableName;

        /**
         * 临时名随机短标记
         */
        private final String token;

        /**
         * 已使用名称（大写）
         */
        private final Set<String> used = new HashSet<>();

        /**
         * 同一重建流程的全局约束序号
         */
        private int sequence;

        /**
         * 构造分配器
         *
         * @param temporaryTableName 临时表名
         * @param originalTableName  目标表名
         */
        private RebuildConstraintNames(String temporaryTableName, String originalTableName) {
            this.tableName = temporaryTableName;
            this.originalTableName = originalTableName;
            String value = StringUtil.blankToDefault(temporaryTableName, "");
            int marker = value.lastIndexOf('_');
            if (marker >= 0 && marker + 1 < value.length()) {
                value = value.substring(marker + 1);
            }
            if (value.length() > 12) {
                value = value.substring(value.length() - 12);
            }
            this.token = value;
        }

        /**
         * 临时表名
         *
         * @return 临时表名
         */
        private String tableName() {
            return this.tableName;
        }

        /**
         * 分配下一个不与同表约束冲突的临时约束名
         *
         * @param name 原约束名
         * @return 临时约束名
         */
        private String next(String name) {
            String original = StringUtil.blankToDefault(name, "constraint");
            String base = ShellAccessClient.constraintBaseName(original);
            // 仅当名称确实包含历史 __easyshell_new_ 临时标记时才顺带去掉残留表名前缀，避免误伤正常的用户命名
            if (original.matches("(?is).*_*z?__easyshell_new_[0-9a-f]+.*")) {
                String stripped = AccessDdlUtil.stripTablePrefix(this.originalTableName, base);
                if (!stripped.isEmpty()) {
                    base = stripped;
                }
            }
            while (true) {
                String head = "__es_" + this.token + "_" + (this.sequence++) + "_";
                int maxLength = Math.max(1, 60 - head.length());
                String trimmed = base.length() > maxLength ? base.substring(0, maxLength) : base;
                String candidate = head + trimmed;
                if (this.used.add(candidate.toUpperCase(Locale.ROOT))) {
                    return candidate;
                }
            }
        }
    }

    /**
     * 剥离约束名上残留的历次重建临时前缀。
     *
     * @param name 约束名
     * @return 基础名
     */
    private static String constraintBaseName(String name) {
        String base = StringUtil.blankToDefault(name, "constraint");
        String previous;
        do {
            previous = base;
            base = base.replaceFirst("(?i)^z?__es_[0-9a-f]+_\\d+_", "");
            base = base.replaceFirst("(?i)^z?__easyshell_new_[0-9a-f]+_", "");
            base = base.replaceAll("(?i)_*z?__easyshell_new_[0-9a-f]+", "");
        } while (!base.equals(previous));
        base = base.replaceFirst("^_+", "").replaceFirst("_+$", "");
        if (base.isEmpty()) {
            base = "constraint";
        }
        return base;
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
        List<? extends DBForeignKey> sourceForeignKeys = param.hasForeignKey() ? param.getForeignKeys()
                : this.selectForeignKeys(new DBForeignKeySelectParam(null, null, originalName));
        String temporaryName = "__easyshell_new_" + UUID.randomUUID().toString().replace("-", "");
        // UCanAccess 的 CHECK/外键/UNIQUE 约束名全局唯一，DROP TABLE 不会释放旧名；
        // 重建时必须换成临时名并统一分配序号，避免不同类别约束重名
        RebuildConstraintNames names = new RebuildConstraintNames(temporaryName, targetName);
        List<DBCheck> checks = this.copyChecksForRebuild(sourceChecks, names);
        List<DBForeignKey> foreignKeys = this.copyForeignKeysForRebuild(sourceForeignKeys, names);
        List<DBIndex> indexes;
        if (param.hasIndex()) {
            indexes = new ArrayList<>(param.getIndexes());
        } else {
            indexes = new ArrayList<>(this.selectIndexes(this.indexesParam(null, null, originalName)));
        }
        List<DBIndex> uniqueIndexes = new ArrayList<>();
        List<DBIndex> plainIndexes = new ArrayList<>();
        for (DBIndex index : indexes) {
            if (index == null || index.isDeleted()) {
                continue;
            }
            // 外键自动索引随外键约束重建，不当作普通索引重放（设计页可能携带旧外键同名索引）
            if (ShellAccessClient.isForeignKeyIndex(index, sourceForeignKeys)) {
                continue;
            }
            if (AccessDdlUtil.isUniqueConstraintIndex(index)) {
                AccessIndex copy = new AccessIndex();
                copy.copyIndex(index);
                copy.setName(names.next(index.getName()));
                copy.setDeleted(false);
                uniqueIndexes.add(copy);
            } else {
                plainIndexes.add(index);
            }
        }
        String createSql = AccessTableCreateSqlGenerator.createTable(temporaryName,
                retainedColumns, checks, foreignKeys, uniqueIndexes);
        Runnable rebuildAction = () -> {
            try {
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
                for (DBIndex index : plainIndexes) {
                    index.setTableName(targetName);
                    String definition = AccessDdlUtil.indexDefinition(index, targetName);
                    if (StringUtil.isNotBlank(definition)) {
                        this.executeSqlSimple(null, null, definition);
                    }
                }
            } catch (RuntimeException | Error ex) {
                this.dropTemporaryTableQuietly(temporaryName);
                throw ex;
            }
        };
        // 同表名重建时临时摘除依赖视图并原样恢复；改名场景视图仍引用旧表名，保持原有行为
        if (StringUtil.equalsIgnoreCase(originalName, targetName)) {
            this.runWithDetachedDependentViews(originalName, rebuildAction);
        } else {
            rebuildAction.run();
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
        // 实测 UCanAccess 5.4.0 的普通 DROP TABLE 已同步清理 MSysRelationships（含 szObject/szReferencedObject），
        // 且先清理再删表会在删表失败（如依赖视图/约束）时破坏关系元数据，因此仅显式 DROP TABLE IF EXISTS
        // 路径保留删除前清理（见 executeSql），普通 dropTable 直接执行
        this.executeSqlSimple(null, null, "DROP TABLE " + this.quote(object.getName()));
    }

    /**
     * 删除 Access 表前清理 Jet 系统表中该表持有的外键关系行
     * <p>
     * UCanAccess 删表后不会同步清理 MSysRelationships 行，残留关系会导致随后删除
     * 被引用表报 {@code Reference to missing table}。清理前必须释放并关闭 JDBC 连接，
     * 由 Jackcess 外部写入，写入后清理驱动对象缓存使后续连接重新读取文件。
     *
     * @param tableNames 待删除的表名集合
     */
    private void detachTableRelationshipsBeforeDrop(Collection<String> tableNames) {
        if (this.isReadonly() || tableNames == null || tableNames.isEmpty()) {
            return;
        }
        ClassLoader loader = this.releaseForJetWrite();
        Path path = this.accessFilePath();
        try {
            ShellAccessJetHelper.detachTableRelationships(path, loader, tableNames);
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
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
        String tableDescription = this.readTableDescription(tableName);
        List<? extends DBForeignKey> sourceForeignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(null, null, tableName));
        List<DBIndex> remaining = new ArrayList<>();
        for (DBIndex item : this.selectIndexes(this.indexesParam(null, null, tableName))) {
            if (item != null && !StringUtil.equalsIgnoreCase(item.getName(), target.getName())) {
                remaining.add(item);
            }
        }
        String temporaryName = "__easyshell_new_" + UUID.randomUUID().toString().replace("-", "");
        RebuildConstraintNames names = new RebuildConstraintNames(temporaryName, tableName);
        List<DBCheck> checks = this.copyChecksForRebuild(sourceChecks, names);
        List<DBForeignKey> foreignKeys = this.copyForeignKeysForRebuild(sourceForeignKeys, names);
        List<DBIndex> uniqueIndexes = new ArrayList<>();
        List<DBIndex> plainIndexes = new ArrayList<>();
        for (DBIndex item : remaining) {
            if (ShellAccessClient.isForeignKeyIndex(item, sourceForeignKeys)) {
                continue;
            }
            if (AccessDdlUtil.isUniqueConstraintIndex(item)) {
                AccessIndex copy = new AccessIndex();
                copy.copyIndex(item);
                copy.setName(names.next(item.getName()));
                copy.setDeleted(false);
                uniqueIndexes.add(copy);
            } else {
                plainIndexes.add(item);
            }
        }
        String createSql = AccessTableCreateSqlGenerator.createTable(temporaryName, columns, checks,
                foreignKeys, uniqueIndexes);
        this.runWithDetachedDependentViews(tableName, () -> {
            try {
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
                for (DBIndex item : plainIndexes) {
                    item.setTableName(tableName);
                    String definition = AccessDdlUtil.indexDefinition(item, tableName);
                    if (StringUtil.isNotBlank(definition)) {
                        this.executeSqlSimple(null, null, definition);
                    }
                }
            } catch (RuntimeException | Error ex) {
                this.dropTemporaryTableQuietly(temporaryName);
                throw ex;
            }
        });
        // 整表重建会丢失 Jet 表属性，重建完成后恢复表说明
        if (tableDescription != null) {
            this.updateTableDescription(tableName, tableDescription);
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
        // 克隆时一并复制源表说明（Jet 表属性 Description）
        String sourceDescription = this.tableDescription(this.selectTable(this.tableParam(null, null, sourceName)));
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
        List<DBIndex> cloneUniqueIndexes = new ArrayList<>();
        List<DBIndex> clonePlainIndexes = new ArrayList<>();
        for (DBIndex index : this.selectIndexes(this.indexesParam(null, null, sourceName))) {
            if (index == null || index.isDeleted() || StringUtil.isBlank(index.getName())) {
                continue;
            }
            AccessIndex copy = new AccessIndex();
            copy.copyIndex(index);
            copy.setName(ShellAccessClient.scopedName(targetName, index.getName()));
            copy.setTableName(targetName);
            copy.setDeleted(false);
            if (AccessDdlUtil.isUniqueConstraintIndex(copy)) {
                cloneUniqueIndexes.add(copy);
            } else {
                clonePlainIndexes.add(copy);
            }
        }
        String createSql = AccessTableCreateSqlGenerator.createTable(targetName, cloneColumns,
                cloneChecks, cloneForeignKeys, cloneUniqueIndexes);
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
        for (DBIndex index : clonePlainIndexes) {
            String definition = AccessDdlUtil.indexDefinition(index, targetName);
            if (StringUtil.isNotBlank(definition)) {
                this.executeSqlSimple(null, null, definition);
            }
        }
        if (sourceDescription != null) {
            this.updateTableDescription(targetName, sourceDescription);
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

    // 已废弃：外键定义统一走 AccessDdlUtil.foreignKeyDefinition（Access 仅输出 CASCADE，
    // 其余策略按 NO ACTION 省略子句），此处保留旧实现仅作对照，避免两份规则漂移。
    //private String foreignKeyDefinition(DBForeignKey foreignKey) {
    //    List<String> columns = foreignKey.getColumns();
    //    String referencedTable = foreignKey.getReferencedTable();
    //    if (CollectionUtil.isEmpty(columns) || StringUtil.isBlank(referencedTable)) {
    //        return null;
    //    }
    //    StringBuilder builder = new StringBuilder();
    //    if (StringUtil.isNotBlank(foreignKey.getName())) {
    //        builder.append("CONSTRAINT ").append(this.quote(foreignKey.getName())).append(' ');
    //    }
    //    builder.append("FOREIGN KEY (")
    //            .append(columns.stream().map(this::quote).collect(Collectors.joining(", ")))
    //            .append(") REFERENCES ").append(this.quote(referencedTable));
    //    List<String> referencedColumns = foreignKey.getReferencedColumns();
    //    if (CollectionUtil.isNotEmpty(referencedColumns)) {
    //        builder.append(" (")
    //                .append(referencedColumns.stream().map(this::quote).collect(Collectors.joining(", ")))
    //                .append(')');
    //    }
    //    this.appendPolicy(builder, "ON DELETE", foreignKey.getDeletePolicy());
    //    this.appendPolicy(builder, "ON UPDATE", foreignKey.getUpdatePolicy());
    //    return builder.toString();
    //}
    //
    //private void appendPolicy(StringBuilder builder, String prefix, String policy) {
    //    if (StringUtil.isBlank(policy)) {
    //        return;
    //    }
    //    String value = policy.trim().toUpperCase(Locale.ROOT);
    //    switch (value) {
    //        case "CASCADE", "SET NULL", "SET DEFAULT" ->
    //                builder.append(' ').append(prefix).append(' ').append(value);
    //        default -> {
    //            // NO ACTION / RESTRICT 为默认语义，Access DDL 不输出
    //        }
    //    }
    //}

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
    private synchronized ClassLoader releaseForJetWrite() {
        ClassLoader loader = this.currentDriverLoader();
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

    /**
     * 获取当前连接（或上次缓存）对应的驱动隔离类加载器
     *
     * @return 驱动类加载器，尚未建立过连接时返回 null
     */
    private ClassLoader currentDriverLoader() {
        if (this.connManager != null) {
            try {
                Connection connection = this.connManager.connection();
                ClassLoader loader = ShellAccessJetHelper.driverClassLoader(connection);
                if (loader != null) {
                    this.jetDriverLoader = loader;
                    return loader;
                }
            } catch (Exception ignored) {
            }
        }
        return this.jetDriverLoader;
    }

    /**
     * 重建失败时尽力清理临时表，避免留下孤儿表
     *
     * @param temporaryName 临时表名称
     */
    private void dropTemporaryTableQuietly(String temporaryName) {
        if (StringUtil.isBlank(temporaryName)) {
            return;
        }
        try {
            this.executeSqlSimple(null, null, "DROP TABLE " + this.quote(temporaryName));
        } catch (Exception ignored) {
        }
    }

    /**
     * 获取依赖指定表（含间接依赖）的 Access 保存查询名称
     * <p>
     * 返回顺序按依赖层级从底向上（直接引用表的查询在前，引用这些查询的其他查询在后），
     * 供单表转储先删视图、整表重建临时摘除查询复用。
     *
     * @param tableName 表名称
     * @return 依赖该表的查询名称列表
     */
    public List<String> dependentViewNames(String tableName) {
        if (StringUtil.isBlank(tableName)) {
            return List.of();
        }
        try {
            List<ShellAccessJetHelper.ViewEntry> views =
                    ShellAccessJetHelper.readViews(this.accessFilePath(), this.currentDriverLoader());
            return ShellAccessJetHelper.dependentViewNames(views, tableName);
        } catch (Exception ex) {
            JulLog.debug("Read Access dependent views failed: {}", ex.getMessage());
            return List.of();
        }
    }

    /**
     * 在整表重建期间临时摘除依赖该表的 Access 查询（视图），重建完成后按原始行恢复
     * <p>
     * UCanAccess/HSQLDB 在 DROP TABLE 时会校验依赖对象，表被任何保存查询引用时整表重建
     * 会失败；这里在关闭连接前通过 Jackcess 摘除依赖查询（含依赖这些查询的其他查询），
     * 重建完成后原样写回，避免视图定义重新解析带来的细节丢失。
     *
     * @param tableName 正在重建的表名称
     * @param action    重建动作
     */
    private void runWithDetachedDependentViews(String tableName, Runnable action) {
        Path path = this.accessFilePath();
        List<String> dependentViews = this.dependentViewNames(tableName);
        if (dependentViews.isEmpty()) {
            action.run();
            return;
        }
        List<String> detachOrder = new ArrayList<>(dependentViews);
        Collections.reverse(detachOrder);
        List<ShellAccessJetHelper.QuerySnapshot> snapshots;
        ClassLoader loader = this.releaseForJetWrite();
        try {
            snapshots = ShellAccessJetHelper.detachQueries(path, loader, detachOrder);
        } finally {
            ShellAccessJetHelper.invalidateRegistry(loader, path);
        }
        Throwable failure = null;
        try {
            action.run();
        } catch (Throwable ex) {
            failure = ex;
        }
        try {
            List<ShellAccessJetHelper.QuerySnapshot> restoreOrder = new ArrayList<>(snapshots);
            Collections.reverse(restoreOrder);
            ClassLoader restoreLoader = this.releaseForJetWrite();
            try {
                ShellAccessJetHelper.attachQueries(path, restoreLoader, restoreOrder);
            } finally {
                ShellAccessJetHelper.invalidateRegistry(restoreLoader, path);
            }
        } catch (Throwable restoreEx) {
            if (failure != null) {
                failure.addSuppressed(restoreEx);
            } else if (restoreEx instanceof RuntimeException runtime) {
                throw runtime;
            } else if (restoreEx instanceof Error error) {
                throw error;
            } else {
                throw new ShellException("Restore Access views failed: " + restoreEx.getMessage(), restoreEx);
            }
        }
        if (failure != null) {
            if (failure instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (failure instanceof Error error) {
                throw error;
            }
            throw new ShellException(failure.getMessage(), failure);
        }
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
