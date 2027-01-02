package cn.oyzh.easyshell.influxdb;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordPrimaryKey;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbExecuteResult;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryResult;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbDataUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBScope;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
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
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLWarning;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * InfluxDB 专用客户端。
 * <p>
 * 基于外置 InfluxDB JDBC 驱动（{@code net.suteren.jdbc.influxdb.InfluxDbDriver}）建立 JDBC 连接，
 * 通过 {@code Connection}/{@code Statement}/{@code ResultSet} 执行 InfluxQL 并读取元数据；
 * 驱动未提供 JDBC 写入 API 时，复用该 JDBC 驱动连接内置的 InfluxDB 客户端完成行协议写入。
 * 与关系型方言的主要差异：
 * <ul>
 *     <li>作用域为数据库（InfluxDB database），表等价于 measurement，没有 schema 层级；</li>
 *     <li>measurement 没有显式建表/改表 DDL，列由写入的数据点隐式决定；</li>
 *     <li>列固定为 time（时间主键）、tag（带索引字符串标签）、field（强类型值）；</li>
 *     <li>不支持 INSERT/UPDATE、视图、索引、触发器、外键、检查约束、例程、序列、事件；</li>
 *     <li>记录新增/修改通过行协议写入，删除通过 InfluxQL {@code DELETE FROM ... WHERE ...}；</li>
 *     <li>重命名与克隆通过 {@code SELECT * INTO ... FROM ... GROUP BY *} 复制数据后删除原 measurement。</li>
 * </ul>
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbClient implements ShellBaseClient, DBClient {

    /**
     * 默认数据库名称
     */
    public static final String DEFAULT_DB_NAME = ShellInfluxdbHelper.DEFAULT_DATABASE;

    /**
     * SELECT 语句解析模式
     */
    private static final Pattern SELECT_PATTERN = Pattern.compile("(?is)^\\s*SELECT\\s+(.+?)\\s+FROM\\s+((?:\"[^\"]+\")|(?:[A-Za-z_][A-Za-z0-9_]*))(?:\\s|;|$)");

    /**
     * 含空白字符的双引号标识符
     */
    private static final Pattern QUOTED_SPACE_IDENTIFIER_PATTERN =
            Pattern.compile("\"(?:[^\"\\\\]|\\\\.)*\\s(?:[^\"\\\\]|\\\\.)*\"");

    /**
     * shell 连接
     */
    private final ShellConnect shellConnect;

    /**
     * 连接管理器
     */
    protected volatile ShellInfluxdbConnManager connManager;

    /**
     * 代理隧道
     */
    private ShellDBProxyTunnel proxyTunnel;

    /**
     * SSH 跳板机转发
     */
    private SSHJumpForwarder jumpForwarder;

    /**
     * 连接属性
     */
    private Map<String, Object> properties;

    /**
     * 连接状态
     */
    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    /**
     * 连接状态监听
     */
    private final ChangeListener<ShellConnState> stateListener =
            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    /**
     * 是否已注册状态监听
     */
    private boolean stateListenerRegistered;

    /**
     * 服务端版本
     */
    private volatile String version;

    /**
     * 构造 InfluxDB 客户端
     *
     * @param shellConnect shell 连接
     */
    public ShellInfluxdbClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.INFLUXDB;
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public synchronized ShellInfluxdbConnManager getConnManager() {
        if (this.connManager == null) {
            this.initClient();
        }
        return this.connManager;
    }

    /**
     * 初始化连接配置（代理隧道与跳板机转发均在建立物理连接前完成）。
     */
    protected synchronized void initClient() {
        if (this.connManager != null) {
            return;
        }
        String host = this.initHost();
        String ip = host.split(":")[0];
        int port = Integer.parseInt(host.split(":")[1]);
        ShellInfluxdbConnConfig connConfig = ShellInfluxdbHelper.connConfig(this.shellConnect);
        connConfig.setHost(ip);
        connConfig.setPort(port);
        if (this.shellConnect.isEnableProxy()) {
            ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
            try {
                if (this.proxyTunnel != null) {
                    this.proxyTunnel.close();
                }
                this.proxyTunnel = new ShellDBProxyTunnel(proxyConfig, ip, port,
                        this.shellConnect.connectTimeOutMs());
                int localPort = this.proxyTunnel.start();
                connConfig.setHost("127.0.0.1");
                connConfig.setPort(localPort);
            } catch (IOException ex) {
                throw new RuntimeException("Failed to start InfluxDB proxy tunnel", ex);
            }
        }
        ShellInfluxdbConnManager manager = this.createConnManager();
        manager.setConfig(connConfig);
        this.connManager = manager;
    }

    /**
     * 解析实际连接主机（跳板机转发时落到本地转发端口）
     *
     * @return 主机:端口
     */
    private String initHost() {
        String host;
        if (this.shellConnect.isEnableJump()) {
            if (this.jumpForwarder == null) {
                this.jumpForwarder = new SSHJumpForwarder();
            }
            List<ShellJumpConfig> jumpConfigs = this.shellConnect.getEnableJumpConfigs();
            SSHConnect target = new SSHConnect();
            target.setHost(this.shellConnect.hostIp());
            target.setPort(this.shellConnect.hostPort());
            int localPort = this.jumpForwarder.forward(jumpConfigs, target);
            host = "127.0.0.1:" + localPort;
        } else {
            if (this.jumpForwarder != null) {
                IOUtil.close(this.jumpForwarder);
                this.jumpForwarder = null;
            }
            host = this.shellConnect.hostIp() + ":" + this.shellConnect.hostPort();
        }
        return host;
    }

    /**
     * 创建连接管理器
     *
     * @return 连接管理器
     */
    protected ShellInfluxdbConnManager createConnManager() {
        return new ShellInfluxdbConnManager();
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
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.connection(this.currentDatabase(), null);
            return connection != null && !connection.isClosed()
                    && connection.isValid(Math.max(1, this.getConnManager().getConnectTimeout()));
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
            Connection connection = this.connection(this.currentDatabase(), null);
            if (connection == null || !connection.isValid(Math.max(1, timeout / 1000))) {
                throw new ShellException("InfluxDB JDBC connection is invalid");
            }
            try {
                String serverVersion = connection.getMetaData().getDatabaseProductVersion();
                if (StringUtil.isNotBlank(serverVersion)) {
                    this.version = serverVersion.trim();
                }
            } catch (Exception ex) {
                JulLog.debug("Failed to read InfluxDB version from metadata: {}", ex.getMessage());
            }
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            IOUtil.close(this.connManager);
            this.connManager = null;
            JulLog.warn("InfluxDB client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
            if (this.proxyTunnel != null) {
                this.proxyTunnel.close();
                this.proxyTunnel = null;
            }
            IOUtil.close(this.jumpForwarder);
            this.jumpForwarder = null;
            this.connManager = null;
            this.version = null;
        } catch (Exception ex) {
            JulLog.warn("InfluxDB client close error", ex);
        } finally {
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

    // ===== 作用域 =====

    /**
     * 解析实际数据库名称
     *
     * @param database 传入的数据库名称
     * @return 数据库名称
     */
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
        String configured = this.shellConnect == null ? null : this.shellConnect.getDatabase();
        if (StringUtil.isNotBlank(configured)) {
            return configured.trim();
        }
        return DEFAULT_DB_NAME;
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        return this.shellConnect == null ? null : this.shellConnect.getName();
    }

    public String scopeName() {
        return this.databaseName(null);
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
    public String currentSchema() {
        return null;
    }

    public String currentCatalog() {
        return this.databaseName(null);
    }

    @Override
    public String defaultSchema(String database) {
        return null;
    }

    @Override
    public void applyScope(DBScope param, String database, String schema) {
        param.setDbName(this.databaseName(database));
    }

    @Override
    public Connection connection(String database, String schema) {
        String db = this.databaseName(database);
        if (this.connManager != null) {
            this.connManager.recordScope(db, null);
        }
        try {
            return this.getConnManager().connection(db, null);
        } catch (Exception ex) {
            if (ex instanceof ShellException shellException) {
                throw shellException;
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public List<String> databaseNames() {
        List<String> names = new ArrayList<>();
        for (InfluxdbDatabase database : this.<InfluxdbDatabase>selectDatabases()) {
            names.add(database.getName());
        }
        return names;
    }

    // ===== JDBC 基础 =====

    /**
     * JDBC 查询结果数据
     */
    private static final class JdbcQueryData {

        /**
         * 列名（按出现顺序去重）
         */
        private final List<String> columns = new ArrayList<>();

        /**
         * 行数据
         */
        private final List<Map<String, Object>> rows = new ArrayList<>();
    }

    /**
     * 通过 JDBC 驱动执行 InfluxQL 并读取全部结果集（含分组产生的多 series）
     *
     * @param database 数据库名称
     * @param sql      InfluxQL
     * @return 查询结果数据
     * @throws Exception 异常
     */
    private JdbcQueryData queryData(String database, String sql) throws Exception {
        String db = this.databaseName(database);
        if (StringUtil.isNotBlank(db) && this.connManager != null) {
            this.connManager.recordScope(db, null);
        }
        Connection connection = this.connection(db, null);
        if (connection == null) {
            throw new ShellException("InfluxDB JDBC connection is unavailable");
        }
        if (this.requiresClientQuery(sql)) {
            return this.queryDataViaClient(connection, db, sql);
        }
        String executable = ShellInfluxdbHelper.jdbcCompatibleSql(sql);
        JdbcQueryData data = new JdbcQueryData();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(executable)) {
            boolean more = true;
            while (more) {
                // 驱动把分组查询的每个 series 放在相邻结果集中，切换到新结果时行游标停在 0，需先重置
                resultSet.beforeFirst();
                ResultSetMetaData metaData = resultSet.getMetaData();
                int columnCount = metaData.getColumnCount();
                List<String> seriesColumns = new ArrayList<>();
                for (int i = 1; i <= columnCount; i++) {
                    String label = metaData.getColumnLabel(i);
                    if (StringUtil.isBlank(label)) {
                        label = metaData.getColumnName(i);
                    }
                    if (StringUtil.isBlank(label)) {
                        label = "column_" + i;
                    }
                    seriesColumns.add(label);
                    if (!data.columns.contains(label)) {
                        data.columns.add(label);
                    }
                }
                while (resultSet.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 0; i < seriesColumns.size(); i++) {
                        row.put(seriesColumns.get(i), resultSet.getObject(i + 1));
                    }
                    data.rows.add(row);
                }
                SQLWarning warning = resultSet.getWarnings();
                if (warning != null && StringUtil.isNotBlank(warning.getMessage())
                        && !"java.sql.SQLWarning".equals(warning.getMessage())) {
                    throw new ShellException(warning.getMessage());
                }
                more = statement.getMoreResults();
            }
        } catch (ShellException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ShellException(this.jdbcErrorMessage(ex));
        }
        return data;
    }

    /**
     * 判断是否需要绕开驱动 SQL 改写缺陷直接经驱动内置客户端执行查询。
     * <p>
     * 驱动 0.2.6 的表别名正则以非空白字符匹配表名，双引号标识符内含空白时会被截断改写；
     * 这类 SELECT 交给同一 JDBC 连接内置客户端执行，结果仍按普通查询数据归一化。
     *
     * @param sql InfluxQL
     * @return 是否需要客户端查询
     */
    private boolean requiresClientQuery(String sql) {
        if (StringUtil.isBlank(sql)) {
            return false;
        }
        if (!sql.trim().toUpperCase(Locale.ROOT).startsWith("SELECT")) {
            return false;
        }
        return QUOTED_SPACE_IDENTIFIER_PATTERN.matcher(sql).find();
    }

    /**
     * 经 JDBC 连接内置客户端执行查询并归一化为查询数据
     *
     * @param connection JDBC 连接
     * @param database   数据库名称
     * @param sql        InfluxQL
     * @return 查询数据
     * @throws Exception 异常
     */
    @SuppressWarnings("unchecked")
    private JdbcQueryData queryDataViaClient(Connection connection, String database, String sql) throws Exception {
        JdbcQueryData data = new JdbcQueryData();
        try {
            Connection target = this.unwrapConnection(connection);
            Object client = target.getClass().getMethod("getClient").invoke(target);
            if (client == null) {
                throw new ShellException("InfluxDB JDBC connection does not expose a query client");
            }
            ClassLoader loader = client.getClass().getClassLoader();
            Class<?> queryClass = loader.loadClass("org.influxdb.dto.Query");
            Object query = queryClass.getConstructor(String.class, String.class).newInstance(sql, database);
            Object queryResult = client.getClass().getMethod("query", queryClass).invoke(client, query);
            Object resultsObject = queryResult.getClass().getMethod("getResults").invoke(queryResult);
            if (!(resultsObject instanceof List<?> results)) {
                return data;
            }
            for (Object result : results) {
                Object error = result.getClass().getMethod("getError").invoke(result);
                if (error != null && StringUtil.isNotBlank(String.valueOf(error))) {
                    throw new ShellException(String.valueOf(error));
                }
                Object seriesObject = result.getClass().getMethod("getSeries").invoke(result);
                if (!(seriesObject instanceof List<?> seriesList)) {
                    continue;
                }
                for (Object series : seriesList) {
                    Object columnsObject = series.getClass().getMethod("getColumns").invoke(series);
                    Object valuesObject = series.getClass().getMethod("getValues").invoke(series);
                    Object tagsObject = series.getClass().getMethod("getTags").invoke(series);
                    List<String> columns = columnsObject instanceof List<?> list
                            ? (List<String>) list : new ArrayList<>();
                    List<List<Object>> values = valuesObject instanceof List<?> list
                            ? (List<List<Object>>) list : new ArrayList<>();
                    Map<String, String> tags = tagsObject instanceof Map<?, ?> map
                            ? (Map<String, String>) map : new LinkedHashMap<>();
                    for (String column : columns) {
                        if (!data.columns.contains(column)) {
                            data.columns.add(column);
                        }
                    }
                    for (String tag : tags.keySet()) {
                        if (!data.columns.contains(tag)) {
                            data.columns.add(tag);
                        }
                    }
                    for (List<Object> value : values) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        if (tags != null) {
                            row.putAll(tags);
                        }
                        for (int i = 0; i < columns.size(); i++) {
                            row.put(columns.get(i), value != null && i < value.size() ? value.get(i) : null);
                        }
                        data.rows.add(row);
                    }
                }
            }
        } catch (ShellException ex) {
            throw ex;
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getTargetException() == null ? ex.getCause() : ex.getTargetException();
            String message = cause == null ? null : cause.getMessage();
            throw new ShellException(StringUtil.isBlank(message) ? "InfluxDB query failed" : message);
        } catch (Exception ex) {
            throw new ShellException(this.jdbcErrorMessage(ex));
        }
        return data;
    }

    /**
     * 提取 JDBC 异常信息（去除驱动包装语句前缀）
     *
     * @param ex 异常
     * @return 错误信息
     */
    private String jdbcErrorMessage(Throwable ex) {
        Throwable cause = ex;
        while (cause.getCause() != null && StringUtil.isBlank(cause.getMessage())) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        if (StringUtil.isBlank(message)) {
            message = cause.getClass().getSimpleName();
        }
        int index = message.indexOf("failed: ");
        if (index >= 0) {
            message = message.substring(index + "failed: ".length());
        }
        return message.trim();
    }

    /**
     * 写入行协议文本
     * <p>
     * JDBC 驱动 0.2.6 未实现 JDBC 写入接口，这里通过该 JDBC 连接内置的 InfluxDB 客户端
     * 完成行协议写入（底层仍由驱动自身维护连接与传输）。
     *
     * @param database 数据库名称
     * @param lines    行协议文本（多行以换行分隔）
     * @throws Exception 异常
     */
    private void writeLines(String database, String lines) throws Exception {
        this.checkWritable();
        if (StringUtil.isBlank(lines)) {
            return;
        }
        String db = this.databaseName(database);
        if (StringUtil.isNotBlank(db) && this.connManager != null) {
            this.connManager.recordScope(db, null);
        }
        List<String> points = new ArrayList<>();
        for (String raw : lines.split("\\R")) {
            String line = raw.trim();
            if (!line.isEmpty()) {
                points.add(line);
            }
        }
        if (points.isEmpty()) {
            return;
        }
        Connection connection = this.connection(db, null);
        if (connection == null) {
            throw new ShellException("InfluxDB JDBC connection is unavailable");
        }
        try {
            // JDBC 连接被驱动管理器包成带租约的连接代理，写客户端在代理后的真实驱动连接上
            Connection target = this.unwrapConnection(connection);
            Method getClient = target.getClass().getMethod("getClient");
            Object client = getClient.invoke(target);
            if (client == null) {
                throw new ShellException("InfluxDB JDBC connection does not expose a write client");
            }
            Method setDatabase = client.getClass().getMethod("setDatabase", String.class);
            setDatabase.invoke(client, db);
            Method write = client.getClass().getMethod("write", List.class);
            write.invoke(client, points);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getTargetException() == null ? ex.getCause() : ex.getTargetException();
            String message = cause == null ? null : cause.getMessage();
            if (StringUtil.isBlank(message)) {
                message = "InfluxDB line protocol write failed";
            }
            throw new ShellException(message);
        } catch (ShellException ex) {
            throw ex;
        } catch (Exception ex) {
            String message = this.jdbcErrorMessage(ex);
            if (StringUtil.isBlank(message)) {
                message = "InfluxDB line protocol write failed";
            }
            throw new ShellException(message);
        }
    }

    /**
     * 解包驱动管理器创建的 JDBC 连接代理，取得真实驱动连接
     *
     * @param connection 代理连接
     * @return 真实驱动连接
     */
    private Connection unwrapConnection(Connection connection) {
        Connection current = connection;
        for (int depth = 0; depth < 3 && current != null && Proxy.isProxyClass(current.getClass()); depth++) {
            InvocationHandler handler = Proxy.getInvocationHandler(current);
            Object delegate = this.proxyDelegate(handler);
            if (delegate instanceof Connection next) {
                current = next;
            } else {
                break;
            }
        }
        return current;
    }

    /**
     * 读取连接代理内部的真实连接
     *
     * @param handler 代理处理器
     * @return 真实连接，未找到返回 null
     */
    private Object proxyDelegate(InvocationHandler handler) {
        if (handler == null) {
            return null;
        }
        for (String fieldName : List.of("connection", "delegate")) {
            Class<?> type = handler.getClass();
            while (type != null && type != Object.class) {
                try {
                    Field field = type.getDeclaredField(fieldName);
                    field.setAccessible(true);
                    return field.get(handler);
                } catch (NoSuchFieldException ignored) {
                    type = type.getSuperclass();
                } catch (Exception ex) {
                    return null;
                }
            }
        }
        return null;
    }

    // ===== 库 =====

    @Override
    public DBDatabase newDatabase() {
        return new InfluxdbDatabase();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBDatabase> List<T> selectDatabases() {
        List<T> list = new ArrayList<>();
        try {
            JdbcQueryData data = this.queryData(null, "SHOW DATABASES");
            for (Map<String, Object> row : data.rows) {
                Object raw = row.containsKey("name") ? row.get("name") : this.firstValue(row);
                if (raw == null) {
                    continue;
                }
                String name = String.valueOf(raw);
                if (StringUtil.isNotBlank(name) && !"_internal".equalsIgnoreCase(name)) {
                    InfluxdbDatabase database = new InfluxdbDatabase(name);
                    database.setRetentionPolicy("autogen");
                    list.add((T) database);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    /**
     * 取行数据中的首个值
     *
     * @param row 行数据
     * @return 首个值
     */
    private Object firstValue(Map<String, Object> row) {
        if (row == null || row.isEmpty()) {
            return null;
        }
        return row.values().iterator().next();
    }

    @Override
    public void createDatabase(DBDatabase database) {
        this.checkWritable();
        if (database == null || StringUtil.isBlank(database.getName())) {
            throw new ShellException("InfluxDB database name is empty");
        }
        String name = database.getName().trim();
        if (this.existDatabase(name)) {
            throw new ShellException("InfluxDB database already exists: " + name);
        }
        this.executeSqlSimple(null, null, "CREATE DATABASE " + ShellInfluxdbHelper.quote(name));
    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        return false;
    }

    @Override
    public boolean dropDatabase(String database) {
        this.checkWritable();
        if (StringUtil.isBlank(database)) {
            return false;
        }
        String name = database.trim();
        if (!this.existDatabase(name)) {
            return false;
        }
        this.executeSqlSimple(null, null, "DROP DATABASE " + ShellInfluxdbHelper.quote(name));
        String current = this.getConnManager().currentDatabase();
        if (StringUtil.equalsIgnoreCase(current, name)) {
            this.getConnManager().clearCurrentScope();
        }
        return true;
    }

    // ===== 表（measurement） =====

    @Override
    public DBTable table(String database, String schema, String name) {
        InfluxdbTable table = new InfluxdbTable(name);
        table.setDbName(this.databaseName(database));
        return table;
    }

    @Override
    public <T extends DBTable> T selectTable(DBTableSelectParam param) {
        if (param == null || StringUtil.isBlank(param.getTableName())) {
            return null;
        }
        DBTableSelectParam selectParam = new DBTableSelectParam(param.getDbName(), param.getSchema());
        selectParam.setTableName(param.getTableName());
        selectParam.setFull(param.isFull());
        List<T> list = this.selectTables(selectParam);
        return list.isEmpty() ? null : list.getFirst();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBTable> List<T> selectTables(DBTableSelectParam param) {
        String db = this.databaseName(param == null ? null : param.getDbName());
        String tableName = param == null ? null : param.getTableName();
        List<T> list = new ArrayList<>();
        try {
            JdbcQueryData data = this.queryData(db, "SHOW MEASUREMENTS");
            for (Map<String, Object> row : data.rows) {
                Object raw = row.containsKey("name") ? row.get("name") : this.firstValue(row);
                if (raw == null) {
                    continue;
                }
                String name = String.valueOf(raw);
                if (StringUtil.isBlank(name)) {
                    continue;
                }
                if (StringUtil.isNotBlank(tableName) && !StringUtil.equals(name, tableName)) {
                    continue;
                }
                InfluxdbTable table = this.createTable(db, name);
                if (param != null && param.isFull()) {
                    table.setColumns(new DBColumns<>(this.selectColumns(new DBColumnSelectParam(db, null, name))));
                }
                list.add((T) table);
            }
            list.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getName(), b.getName()));
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    /**
     * 构造 measurement 元数据
     *
     * @param db   数据库名称
     * @param name measurement 名称
     * @return 表对象
     */
    private InfluxdbTable createTable(String db, String name) {
        InfluxdbTable table = new InfluxdbTable(name);
        table.setDbName(db);
        table.setType("measurement");
        return table;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        List<DBColumn> list = new ArrayList<>();
        if (param == null || StringUtil.isBlank(param.getTableName())) {
            return (List<T>) list;
        }
        String db = this.databaseName(param.getDbName());
        String tableName = param.getTableName();
        try {
            // 先确认 measurement 是否存在，避免对不存在的 measurement 返回只有 time 的伪结构
            JdbcQueryData measurements = this.queryData(db, "SHOW MEASUREMENTS WITH MEASUREMENT = "
                    + ShellInfluxdbHelper.quote(tableName));
            if (measurements.rows.isEmpty()) {
                return (List<T>) list;
            }
            Map<String, String> tagTypes = new TreeMap<>();
            Map<String, String> fieldTypes = new TreeMap<>();
            JdbcQueryData tagData = this.queryData(db, "SHOW TAG KEYS FROM " + ShellInfluxdbHelper.quote(tableName));
            for (Map<String, Object> row : tagData.rows) {
                Object raw = row.containsKey("tagKey") ? row.get("tagKey") : this.firstValue(row);
                if (raw != null) {
                    tagTypes.put(String.valueOf(raw), "TAG");
                }
            }
            JdbcQueryData fieldData = this.queryData(db, "SHOW FIELD KEYS FROM " + ShellInfluxdbHelper.quote(tableName));
            for (Map<String, Object> row : fieldData.rows) {
                Object keyRaw = row.containsKey("fieldKey") ? row.get("fieldKey") : this.firstValue(row);
                if (keyRaw == null) {
                    continue;
                }
                Object typeRaw = row.get("fieldType");
                if (typeRaw == null) {
                    List<Object> values = new ArrayList<>(row.values());
                    typeRaw = values.size() > 1 ? values.get(1) : "string";
                }
                fieldTypes.put(String.valueOf(keyRaw), ShellInfluxdbHelper.normalizeType(String.valueOf(typeRaw)));
            }
            int position = 0;
            InfluxdbColumn timeColumn = ShellInfluxdbQueryResult.timeColumn(tableName, db);
            timeColumn.setPosition(position++);
            list.add(timeColumn);
            Map<String, String> all = new TreeMap<>();
            all.putAll(tagTypes);
            all.putAll(fieldTypes);
            for (Map.Entry<String, String> entry : all.entrySet()) {
                if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(entry.getKey())) {
                    continue;
                }
                InfluxdbColumn column = ShellInfluxdbQueryResult.column(entry.getKey(), entry.getValue(),
                        tableName, db, position++);
                if ("TAG".equals(entry.getValue())) {
                    column.setTag(true);
                }
                list.add(column);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return (List<T>) list;
    }

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return List.of();
        }
        return List.of(ShellInfluxdbHelper.TIME_COLUMN);
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        throw this.unsupported("CREATE TABLE (measurements are created implicitly by writing points)");
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        throw this.unsupported("ALTER TABLE (measurement columns are defined by written points)");
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("InfluxDB table rename parameter is empty");
        }
        String oldName = param.getName();
        String newName = param.getNewName();
        if (!this.measurementExists(param.getDbName(), oldName)) {
            throw new ShellException("InfluxDB measurement not found: " + oldName);
        }
        if (this.measurementExists(param.getDbName(), newName)) {
            throw new ShellException("InfluxDB measurement already exists: " + newName);
        }
        // 通过 SELECT INTO 复制全部点和标签（GROUP BY * 保留 tag 语义），再删除原 measurement
        this.executeSqlSimple(param.getDbName(), null,
                "SELECT * INTO " + ShellInfluxdbHelper.quote(newName) + " FROM "
                        + ShellInfluxdbHelper.quote(oldName) + " GROUP BY *");
        this.executeSqlSimple(param.getDbName(), null,
                "DROP MEASUREMENT " + ShellInfluxdbHelper.quote(oldName));
    }

    /**
     * 判断 measurement 是否存在
     *
     * @param database 数据库名称
     * @param name     measurement 名称
     * @return 是否存在
     */
    public boolean measurementExists(String database, String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        DBTableSelectParam param = new DBTableSelectParam(this.databaseName(database), null);
        param.setTableName(name);
        return !this.selectTables(param).isEmpty();
    }

    @Override
    public void clearTable(DBTable object) {
        this.truncateTable(object);
    }

    @Override
    public void truncateTable(DBTable object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            throw new ShellException("InfluxDB table name is empty");
        }
        this.executeSqlSimple(object.getDbName(), null,
                "DELETE FROM " + ShellInfluxdbHelper.quote(object.getName()));
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            throw new ShellException("InfluxDB table name is empty");
        }
        this.executeSqlSimple(object.getDbName(), null,
                "DROP MEASUREMENT " + ShellInfluxdbHelper.quote(object.getName()));
    }

    @Override
    public String showCreateTable(DBTable table) {
        return null;
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("InfluxDB table clone parameter is empty");
        }
        String oldName = param.getName();
        String newName = param.getNewName();
        if (!this.measurementExists(param.getDbName(), oldName)) {
            throw new ShellException("InfluxDB measurement not found: " + oldName);
        }
        if (this.measurementExists(param.getDbName(), newName)) {
            throw new ShellException("InfluxDB measurement already exists: " + newName);
        }
        if (!param.isIncludeRecord()) {
            throw new ShellException("InfluxDB cannot clone a measurement without data");
        }
        this.executeSqlSimple(param.getDbName(), null,
                "SELECT * INTO " + ShellInfluxdbHelper.quote(newName) + " FROM "
                        + ShellInfluxdbHelper.quote(oldName) + " GROUP BY *");
        return newName;
    }

    /**
     * InfluxDB 只有数据库层级，没有可切换的目录（catalog）层级。
     *
     * @return 恒为 false
     */
    public boolean supportCatalogs() {
        return false;
    }

    /**
     * InfluxDB 没有模式（schema）层级，measurement 直接位于数据库下。
     *
     * @return 恒为 false
     */
    public boolean supportSchemas() {
        return false;
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return false;
    }

    // ===== 不支持的对象 =====

    @Override
    public <T extends DBSequence> List<T> selectSequences(DBSequenceSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBFunction> List<T> selectFunctions(DBFunctionSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBFunction> T selectFunction(DBFunctionSelectParam param) {
        return null;
    }

    @Override
    public <T extends DBProcedure> List<T> selectProcedures(DBProcedureSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBProcedure> T selectProcedure(DBProcedureSelectParam param) {
        return null;
    }

    @Override
    public <T extends DBType> List<T> selectTypes(DBTypeSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBTrigger> List<T> selectTriggers(DBTriggerSelectParam param) {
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
    public <T extends DBIndex> List<T> selectIndexes(DBIndexSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBView> T selectView(DBViewSelectParam param) {
        return null;
    }

    @Override
    public <T extends DBView> List<T> selectViews(DBViewSelectParam param) {
        return List.of();
    }

    @Override
    public String showCreateView(DBView view) {
        return null;
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        throw this.unsupported("CREATE VIEW");
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        throw this.unsupported("ALTER VIEW");
    }

    @Override
    public void renameView(DBRenameParam param) {
        throw this.unsupported("RENAME VIEW");
    }

    @Override
    public void cloneView(DBCloneParam param) {
        throw this.unsupported("CLONE VIEW");
    }

    @Override
    public void dropView(DBView view) {
        throw this.unsupported("DROP VIEW");
    }

    @Override
    public void dropViewIfExists(DBView object) {
        throw this.unsupported("DROP VIEW");
    }

    @Override
    public List<? extends DBColumn> viewColumns(DBColumnSelectParam param) {
        return List.of();
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        return null;
    }

    @Override
    public String showCreateIndex(DBIndex index) {
        return null;
    }

    @Override
    public void dropIndex(DBIndex index) {
        throw this.unsupported("DROP INDEX");
    }

    @Override
    public void dropIndexIfExists(DBIndex object) {
        throw this.unsupported("DROP INDEX");
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        throw this.unsupported("INDEX");
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        throw this.unsupported("DROP TRIGGER");
    }

    @Override
    public void dropTriggerIfExists(DBTrigger object) {
        throw this.unsupported("DROP TRIGGER");
    }

    @Override
    public void executeTriggerSql(String database, String schema, List<String> sqlList) {
        throw this.unsupported("TRIGGER");
    }

    @Override
    public void createType(DBType type) {
        throw this.unsupported("CREATE TYPE");
    }

    @Override
    public void alertType(DBType type) {
        throw this.unsupported("ALTER TYPE");
    }

    @Override
    public void renameType(DBRenameParam param) {
        throw this.unsupported("RENAME TYPE");
    }

    @Override
    public void cloneType(DBCloneParam param) {
        throw this.unsupported("CLONE TYPE");
    }

    @Override
    public void dropType(DBType type) {
        throw this.unsupported("DROP TYPE");
    }

    @Override
    public void dropTypeIfExists(DBType object) {
        throw this.unsupported("DROP TYPE");
    }

    @Override
    public void executeTypeSql(String database, String schema, List<String> sqlList) {
        throw this.unsupported("TYPE");
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        throw this.unsupported("CREATE SEQUENCE");
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        throw this.unsupported("ALTER SEQUENCE");
    }

    @Override
    public void renameSequence(DBRenameParam param) {
        throw this.unsupported("RENAME SEQUENCE");
    }

    @Override
    public void cloneSequence(DBCloneParam param) {
        throw this.unsupported("CLONE SEQUENCE");
    }

    @Override
    public void dropSequence(DBSequence sequence) {
        throw this.unsupported("DROP SEQUENCE");
    }

    @Override
    public void dropSequenceIfExists(DBSequence object) {
        throw this.unsupported("DROP SEQUENCE");
    }

    @Override
    public void restartSequence(DBSequenceRestartParam param) {
        throw this.unsupported("RESTART SEQUENCE");
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        throw this.unsupported("CREATE FUNCTION");
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        throw this.unsupported("CREATE PROCEDURE");
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        throw this.unsupported("ALTER FUNCTION");
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        throw this.unsupported("ALTER PROCEDURE");
    }

    @Override
    public void renameFunction(DBRenameParam param) {
        throw this.unsupported("RENAME FUNCTION");
    }

    @Override
    public void renameProcedure(DBRenameParam param) {
        throw this.unsupported("RENAME PROCEDURE");
    }

    @Override
    public void cloneFunction(DBRenameParam param) {
        throw this.unsupported("CLONE FUNCTION");
    }

    @Override
    public void cloneProcedure(DBRenameParam param) {
        throw this.unsupported("CLONE PROCEDURE");
    }

    @Override
    public void dropFunction(DBFunction function) {
        throw this.unsupported("DROP FUNCTION");
    }

    @Override
    public void dropFunctionIfExists(DBFunction object) {
        throw this.unsupported("DROP FUNCTION");
    }

    @Override
    public void dropProcedure(DBProcedure procedure) {
        throw this.unsupported("DROP PROCEDURE");
    }

    @Override
    public void dropProcedureIfExists(DBProcedure object) {
        throw this.unsupported("DROP PROCEDURE");
    }

    // ===== 结果解析 =====

    /**
     * 解析查询结果
     *
     * @param data       JDBC 查询数据
     * @param db        数据库名称
     * @param sql       执行的语句
     * @param usedNanos 执行耗时（纳秒）
     * @return 查询结果
     */
    private ShellInfluxdbQueryResult parseQueryResult(JdbcQueryData data, String db, String sql, long usedNanos) {
        ShellInfluxdbQueryResult result = new ShellInfluxdbExecuteResult();
        result.setContent(sql);
        result.setUsed(usedNanos);
        result.setReadonly(this.isReadonly());
        Set<String> columnNames = new LinkedHashSet<>(data.columns);
        List<Map<String, Object>> rows = data.rows;
        String selectTable = null;
        boolean fullColumn = false;
        if (StringUtil.isNotBlank(sql)) {
            Matcher matcher = SELECT_PATTERN.matcher(sql);
            if (matcher.find()) {
                String selectList = matcher.group(1) == null ? "" : matcher.group(1).trim();
                String table = matcher.group(2);
                if (table != null) {
                    if (table.startsWith("\"") && table.endsWith("\"") && table.length() >= 2) {
                        table = table.substring(1, table.length() - 1).replace("\\\"", "\"");
                    }
                    selectTable = table;
                    fullColumn = "*".equals(selectList.trim());
                }
            }
        }
        String seriesName = selectTable;
        Map<String, String> schemaTypes = new LinkedHashMap<>();
        String typeTable = selectTable;
        boolean showResult = sql != null && sql.trim().toUpperCase(Locale.ROOT).startsWith("SHOW");
        String tableForTypes = typeTable;
        if (!showResult && StringUtil.isNotBlank(tableForTypes)) {
            try {
                for (DBColumn column : this.<DBColumn>selectColumns(new DBColumnSelectParam(db, null, tableForTypes))) {
                    if (column != null && StringUtil.isNotBlank(column.getName())) {
                        schemaTypes.put(column.getName(), ShellInfluxdbHelper.normalizeType(column.getType()));
                    }
                }
            } catch (Exception ignored) {
            }
        }
        List<String> columnNameList = new ArrayList<>(columnNames);
        List<InfluxdbColumn> columns = new ArrayList<>();
        int position = 0;
        for (int i = 0; i < columnNameList.size(); i++) {
            String columnName = columnNameList.get(i);
            if (StringUtil.isBlank(columnName)) {
                continue;
            }
            String type = schemaTypes.get(columnName);
            if (type == null) {
                type = this.inferType(columnName, rows);
            }
            boolean primary = ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(columnName)
                    && !showResult && StringUtil.isNotBlank(tableForTypes);
            InfluxdbColumn column = new InfluxdbColumn(columnName, type, "TAG".equals(type), primary);
            column.setDbName(db);
            column.setSchema(db);
            if (!showResult && StringUtil.isNotBlank(tableForTypes)) {
                column.setTableName(tableForTypes);
            }
            column.setPosition(position++);
            columns.add(column);
        }
        if (!showResult && StringUtil.isNotBlank(selectTable)) {
            result.setUpdatableTable(fullColumn ? selectTable : null);
            result.setFullColumn(fullColumn);
        }
        result.setResultColumns(columns);
        List<InfluxdbRecord> records = new ArrayList<>();
        List<DBColumn> recordColumns = new ArrayList<>(columns);
        for (Map<String, Object> row : rows) {
            InfluxdbRecord record = new InfluxdbRecord(new DBColumns<DBColumn>(recordColumns), this.isReadonly());
            for (InfluxdbColumn column : columns) {
                Object raw = row.get(column.getName());
                Object value = ShellInfluxdbHelper.convertValue(column.getType(), raw);
                record.putValue(column, value);
            }
            records.add(record);
        }
        result.setResultRecords(records);
        result.setSeriesName(seriesName);
        result.setSuccess(true);
        return result;
    }

    /**
     * 根据结果值推断列类型
     *
     * @param columnName 列名
     * @param rows       行数据
     * @return 类型
     */
    private String inferType(String columnName, List<Map<String, Object>> rows) {
        boolean hasFloat = false;
        boolean hasInteger = false;
        boolean hasBoolean = false;
        boolean hasString = false;
        for (Map<String, Object> row : rows) {
            Object value = row.get(columnName);
            if (value == null) {
                continue;
            }
            if (value instanceof Boolean) {
                hasBoolean = true;
            } else if (value instanceof Double || value instanceof Float || value instanceof BigDecimal) {
                hasFloat = true;
            } else if (value instanceof Number) {
                hasInteger = true;
            } else {
                hasString = true;
            }
        }
        if (hasFloat) {
            return "FLOAT";
        }
        if (hasInteger) {
            return "INTEGER";
        }
        if (hasBoolean) {
            return "BOOLEAN";
        }
        if (hasString) {
            if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(columnName)) {
                return "TIMESTAMP";
            }
            return "STRING";
        }
        String lower = columnName == null ? "" : columnName.toLowerCase(Locale.ROOT);
        if (lower.contains("count") || lower.endsWith("_n") || "statement_id".equals(lower)) {
            return "INTEGER";
        }
        if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(columnName)) {
            return "TIMESTAMP";
        }
        return "STRING";
    }

    // ===== SQL 执行 =====

    @Override
    public ShellInfluxdbExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellInfluxdbExecuteResult> results =
                (DBQueryResults<ShellInfluxdbExecuteResult>) this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        List<ShellInfluxdbExecuteResult> list = results.getResults();
        return list == null || list.isEmpty() ? null : list.getLast();
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        List<String> sqlList;
        try {
            sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        } catch (Exception ex) {
            DBQueryResults<ShellInfluxdbExecuteResult> failed = new DBQueryResults<>();
            failed.setErrMsg(ex.getMessage());
            return failed;
        }
        if (sqlList.isEmpty() && StringUtil.isNotBlank(sql)) {
            sqlList = List.of(sql.trim());
        }
        if (this.isReadonly()) {
            for (String item : sqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.INFLUXDB)) {
                    DBQueryResults<ShellInfluxdbExecuteResult> readonlyResults = new DBQueryResults<>();
                    readonlyResults.setErrMsg("InfluxDB connection is read-only: " + item.trim());
                    return readonlyResults;
                }
            }
        }
        DBQueryResults<ShellInfluxdbExecuteResult> results = new DBQueryResults<>();
        String db = this.databaseName(database);
        String firstError = null;
        for (String item : sqlList) {
            if (StringUtil.isBlank(item)) {
                continue;
            }
            String statement = item.trim();
            this.printSql(statement);
            long startTime = System.nanoTime();
            ShellInfluxdbExecuteResult executeResult = new ShellInfluxdbExecuteResult();
            executeResult.setContent(statement);
            executeResult.setReadonly(this.isReadonly());
            try {
                JdbcQueryData data = this.queryData(db, statement);
                ShellInfluxdbQueryResult queryResult = this.parseQueryResult(data, db, statement, System.nanoTime() - startTime);
                if (queryResult instanceof ShellInfluxdbExecuteResult parsed) {
                    executeResult = parsed;
                } else {
                    executeResult.setSuccess(queryResult.isSuccess());
                    executeResult.setMsg(queryResult.getMsg());
                }
                if (!executeResult.isSuccess() && StringUtil.isNotBlank(executeResult.getMsg()) && firstError == null) {
                    firstError = executeResult.getMsg();
                }
            } catch (Exception ex) {
                executeResult.setUsed(System.nanoTime() - startTime);
                executeResult.setSuccess(false);
                String message = ex.getMessage();
                if (StringUtil.isBlank(message)) {
                    message = ex.getClass().getSimpleName();
                }
                executeResult.setMsg(message);
                if (firstError == null) {
                    firstError = message;
                }
            } finally {
                if (executeResult.getUsedMs() <= 0) {
                    executeResult.setUsed(System.nanoTime() - startTime);
                }
            }
            results.addResult(executeResult);
        }
        if (firstError != null) {
            results.setErrMsg(firstError);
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
    public DBQueryResults<ShellInfluxdbExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellInfluxdbExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String trimmed = statement.trim();
            String upper = trimmed.toUpperCase(Locale.ROOT);
            String explain = upper.startsWith("EXPLAIN") ? trimmed : "EXPLAIN " + trimmed;
            DBQueryResults<ShellInfluxdbExecuteResult> one =
                    (DBQueryResults<ShellInfluxdbExecuteResult>) this.executeSql(dbName, schema, explain);
            if (one.getResults() != null) {
                for (ShellInfluxdbExecuteResult result : one.getResults()) {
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

    @Override
    public void executeSqlList(String database, String schema, List<String> sqlList) {
        this.checkWritable();
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        for (String sql : sqlList) {
            if (StringUtil.isBlank(sql)) {
                continue;
            }
            this.executeSqlSimple(database, schema, sql);
        }
    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList) {
        return this.insertBatch(database, schema, sqlList, false);
    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        this.checkWritable();
        if (CollectionUtil.isEmpty(sqlList)) {
            return 0;
        }
        List<String> lines = new ArrayList<>();
        int count = 0;
        try {
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String value = sql.trim();
                String upper = value.toUpperCase(Locale.ROOT);
                if (value.startsWith("#")) {
                    continue;
                }
                if (upper.startsWith("INSERT ") || upper.startsWith("UPDATE ") || upper.startsWith("DELETE ")
                        || upper.startsWith("CREATE ") || upper.startsWith("DROP ") || upper.startsWith("ALTER ")
                        || upper.startsWith("SELECT ") || upper.startsWith("SHOW ") || upper.startsWith("GRANT ")
                        || upper.startsWith("REVOKE ")) {
                    // 执行 SQL 前先落盘已收集的行协议，保持混排文件的先后顺序
                    if (!lines.isEmpty()) {
                        this.writeLines(database, String.join("\n", lines));
                        count += lines.size();
                        lines.clear();
                    }
                    this.executeSqlSimple(database, schema, value);
                    count++;
                } else {
                    for (String part : value.split("\\R")) {
                        String line = part.trim();
                        if (StringUtil.isNotBlank(line) && !line.startsWith("#")) {
                            lines.add(line);
                        }
                    }
                }
            }
            if (!lines.isEmpty()) {
                this.writeLines(database, String.join("\n", lines));
                count += lines.size();
            }
        } catch (Exception ex) {
            if (ex instanceof ShellException shellException) {
                throw shellException;
            }
            throw new ShellException(ex);
        }
        return count;
    }

    // ===== 记录 =====

    /**
     * 记录字段值条目
     *
     * @param column 字段
     * @param name   字段名
     * @param value  值
     */
    private record ColumnValue(DBColumn column, String name, Object value) {
    }

    /**
     * 将记录数据转换为字段值列表
     *
     * @param recordData 记录数据
     * @return 字段值列表
     */
    private List<ColumnValue> recordValues(DBRecordData recordData) {
        List<ColumnValue> values = new ArrayList<>();
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                if (entry.getKey() == null || StringUtil.isBlank(entry.getKey().getName())) {
                    continue;
                }
                values.add(new ColumnValue(entry.getKey(), entry.getKey().getName(), entry.getValue()));
            }
        }
        return values;
    }

    /**
     * 补齐字段集合
     *
     * @param param 参数
     * @return 字段列表
     */
    private List<DBColumn> columnsOf(DBRecordSelectParam<?, ?> param) {
        List<DBColumn> columns = param.columns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), param.getSchema(), param.getTableName()));
            param.columns(columns);
        }
        return columns;
    }

    /**
     * 普通列名引用（time 不加引号，其余加双引号）
     *
     * @param name 列名
     * @return 引用后的列名
     */
    private String columnRef(String name) {
        if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(name)) {
            return ShellInfluxdbHelper.TIME_COLUMN;
        }
        return ShellInfluxdbHelper.quote(name);
    }

    /**
     * 构造过滤条件 InfluxQL
     *
     * @param filters 过滤条件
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
            builder.append(this.columnRef(filter.columnName())).append(' ').append(condition);
            nextJoin = filter.getJoinSymbol();
        }
        return builder.toString();
    }

    /**
     * 直接查询 measurement 并映射为记录
     *
     * @param db       数据库名称
     * @param sql      InfluxQL
     * @param columns  字段列表
     * @param readonly 是否只读
     * @return 记录列表
     */
    private List<InfluxdbRecord> queryRecords(String db, String sql, List<DBColumn> columns, boolean readonly) {
        List<InfluxdbRecord> records = new ArrayList<>();
        try {
            JdbcQueryData data = this.queryData(db, sql);
            for (Map<String, Object> row : data.rows) {
                InfluxdbRecord record = new InfluxdbRecord(new DBColumns<>(columns), readonly);
                for (DBColumn column : columns) {
                    if (column == null) {
                        continue;
                    }
                    Object raw = row.get(column.getName());
                    Object converted = ShellInfluxdbHelper.convertValue(column.getType(), raw);
                    record.putValue(column, converted);
                }
                records.add(record);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return records;
    }

    @Override
    public List<InfluxdbRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        List<DBColumn> columns = this.columnsOf(param);
        String db = this.databaseName(param.getDbName());
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(ShellInfluxdbHelper.quote(param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            if (param.hasPageControl()) {
                long start = Math.max(0L, param.getStart() == null ? 0L : param.getStart());
                long limit = param.getLimit() == null ? -1L : param.getLimit();
                if (limit >= 0) {
                    builder.append(" LIMIT ").append(limit);
                    if (start > 0) {
                        builder.append(" OFFSET ").append(start);
                    }
                }
            }
            String sql = builder.toString();
            this.printSql(sql);
            return this.queryRecords(db, sql, columns, param.isReadonly());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public InfluxdbRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        List<DBColumn> columns = this.columnsOf(param);
        String db = this.databaseName(param.getDbName());
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(ShellInfluxdbHelper.quote(param.getTableName()));
        try {
            boolean hasCondition = false;
            if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
                Object keyValue = param.getPrimaryKey().data();
                if (keyValue == null) {
                    keyValue = param.getPrimaryKey().originalData();
                }
                if (keyValue == null) {
                    throw new ShellException("InfluxDB record primary key value is empty");
                }
                builder.append(" WHERE ").append(this.columnRef(param.getPrimaryKey().getColumnName()))
                        .append(" = ").append(this.literal(keyValue, param.getPrimaryKey().getColumn()));
                hasCondition = true;
            } else {
                String filter = this.buildCondition(param.getFilters());
                if (StringUtil.isNotBlank(filter)) {
                    builder.append(" WHERE ").append(filter);
                    hasCondition = true;
                }
            }
            builder.append(" LIMIT 1");
            String sql = builder.toString();
            this.printSql(sql);
            List<InfluxdbRecord> records = this.queryRecords(db, sql, columns, param.isReadonly());
            return records.isEmpty() ? null : records.getFirst();
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> param) {
        String db = this.databaseName(param.getDbName());
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ")
                .append(ShellInfluxdbHelper.quote(param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            JdbcQueryData data = this.queryData(db, builder.toString());
            for (Map<String, Object> row : data.rows) {
                List<Object> values = new ArrayList<>(row.values());
                for (int i = values.size() - 1; i >= 0; i--) {
                    Object value = values.get(i);
                    if (value instanceof Number number) {
                        return number.longValue();
                    }
                }
            }
            return 0;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 判断字段是否标签或时间列
     *
     * @param column 字段
     * @return 结果
     */
    private boolean isIdentityColumn(DBColumn column) {
        return column instanceof InfluxdbColumn influxdbColumn
                && (influxdbColumn.isTag() || ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(column.getName()));
    }

    /**
     * 构造删除点条件
     * <p>
     * InfluxDB 的一个数据点由 measurement + tag 集合 + time 唯一确定，
     * 删除条件必须包含 time 与全部原始 tag 值，避免误删同一时间的其他序列。
     *
     * @param original 原记录
     * @param param    删除参数
     * @return 条件文本
     */
    private String buildIdentityCondition(DBRecordData original, DBRecordDeleteParam<?> param) {
        List<String> conditions = new ArrayList<>();
        if (original != null) {
            for (Map.Entry<DBColumn, Object> entry : original.entrySet()) {
                DBColumn column = entry.getKey();
                if (column == null || StringUtil.isBlank(column.getName())) {
                    continue;
                }
                if (this.isIdentityColumn(column)) {
                    Object value = entry.getValue();
                    if (value == null) {
                        if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(column.getName())) {
                            continue;
                        }
                        conditions.add(this.columnRef(column.getName()) + " = ''");
                    } else {
                        conditions.add(this.columnRef(column.getName()) + " = " + this.literal(value, column));
                    }
                }
            }
        }
        if (conditions.isEmpty() && param != null && param.getPrimaryKey() != null
                && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            Object keyValue = param.getPrimaryKey().originalData();
            if (keyValue == null) {
                keyValue = param.getPrimaryKey().data();
            }
            if (keyValue != null) {
                conditions.add(this.columnRef(param.getPrimaryKey().getColumnName()) + " = "
                        + this.literal(keyValue, param.getPrimaryKey().getColumn()));
            }
        }
        return String.join(" AND ", conditions);
    }

    /**
     * 构造删除点条件
     *
     * @param original 原记录
     * @param param    更新参数
     * @return 条件文本
     */
    private String buildIdentityCondition(DBRecordData original, DBRecordUpdateParam<?> param) {
        List<String> conditions = new ArrayList<>();
        if (original != null) {
            for (Map.Entry<DBColumn, Object> entry : original.entrySet()) {
                DBColumn column = entry.getKey();
                if (column == null || StringUtil.isBlank(column.getName())) {
                    continue;
                }
                if (this.isIdentityColumn(column)) {
                    Object value = entry.getValue();
                    if (value == null) {
                        if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(column.getName())) {
                            continue;
                        }
                        conditions.add(this.columnRef(column.getName()) + " = ''");
                    } else {
                        conditions.add(this.columnRef(column.getName()) + " = " + this.literal(value, column));
                    }
                }
            }
        }
        if (conditions.isEmpty() && param != null && param.getPrimaryKey() != null
                && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            Object keyValue = param.getPrimaryKey().originalData();
            if (keyValue == null) {
                keyValue = param.getPrimaryKey().data();
            }
            if (keyValue != null) {
                conditions.add(this.columnRef(param.getPrimaryKey().getColumnName()) + " = "
                        + this.literal(keyValue, param.getPrimaryKey().getColumn()));
            }
        }
        return String.join(" AND ", conditions);
    }

    /**
     * InfluxQL 字面量
     *
     * @param value  值
     * @param column 字段
     * @return 字面量
     */
    private String literal(Object value, DBColumn column) {
        String type = column == null ? null : ShellInfluxdbHelper.normalizeType(column.getType());
        if (value instanceof Number number && !(value instanceof BigDecimal) && !(value instanceof BigInteger)) {
            if ("TAG".equals(type) || "STRING".equals(type)) {
                return ShellInfluxdbHelper.quoteString(String.valueOf(number));
            }
        }
        return ShellInfluxdbDataUtil.literal(value, column);
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        List<ColumnValue> values = this.recordValues(param.getRecord());
        if (values.isEmpty()) {
            throw new ShellException("InfluxDB record insert requires at least one column");
        }
        List<DBColumn> columns = new ArrayList<>();
        Map<String, Object> map = new LinkedHashMap<>();
        Long timestamp = null;
        for (ColumnValue item : values) {
            DBColumn column = item.column();
            if (column == null) {
                column = new InfluxdbColumn(item.name());
            }
            columns.add(column);
            if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(item.name())) {
                timestamp = ShellInfluxdbHelper.timestampNanos(item.value());
            } else {
                map.put(item.name(), item.value());
            }
        }
        if (timestamp == null) {
            // 服务端自动分配时间时改为客户端生成并同步回填主键，便于写入后按时间回查新建的数据点
            Instant now = Instant.now();
            timestamp = ShellInfluxdbHelper.timestampNanos(now);
            if (param.getPrimaryKey() != null) {
                Timestamp time = ShellInfluxdbHelper.parseTime(now);
                param.getPrimaryKey().setData(time);
                param.getPrimaryKey().setOriginalData(time);
            }
        }
        String line = ShellInfluxdbHelper.lineProtocol(param.getTableName(), columns, map, timestamp);
        this.printSql(line);
        try {
            this.writeLines(param.getDbName(), line);
            return 1;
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
        String db = this.databaseName(param.getDbName());
        String table = param.getTableName();
        List<DBColumn> tableColumns = this.selectColumns(new DBColumnSelectParam(db, null, table));
        DBRecordData original = param.getRecord();
        if (original == null && param.getPrimaryKey() instanceof InfluxdbRecordPrimaryKey primaryKey) {
            original = primaryKey.getOriginalRecord();
            if (original == null && StringUtil.isNotBlank(primaryKey.getColumnName())) {
                // 未携带原记录时按主键回查完整数据点，避免只写变更列导致其余字段与标签丢失
                DBRecordSelectParam<DBColumn, InfluxdbRecordPrimaryKey> selectParam =
                        new DBRecordSelectParam<>(db, null, table);
                selectParam.setColumns(new ArrayList<>(tableColumns));
                selectParam.setPrimaryKey(primaryKey);
                selectParam.setReadonly(true);
                InfluxdbRecord current = this.selectRecord(selectParam);
                if (current != null) {
                    original = current.getOriginalRecordData();
                }
            }
        }
        if (original == null || original.isEmpty()) {
            throw new ShellException("InfluxDB update requires original record");
        }
        String condition = this.buildIdentityCondition(original, param);
        if (StringUtil.isBlank(condition)) {
            throw new ShellException("InfluxDB update condition is empty");
        }
        // 合并原值与新值，按完整数据点写入，避免部分字段覆盖后丢失其它列
        Map<String, Object> merged = new LinkedHashMap<>();
        Map<String, Object> originalValues = new LinkedHashMap<>();
        List<DBColumn> columnDefs = new ArrayList<>();
        Long originalTimestamp = null;
        Long timestamp = null;
        for (Map.Entry<DBColumn, Object> entry : original.entrySet()) {
            DBColumn column = entry.getKey();
            if (column == null || StringUtil.isBlank(column.getName())) {
                continue;
            }
            if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(column.getName())) {
                originalTimestamp = ShellInfluxdbHelper.timestampNanos(entry.getValue());
                timestamp = originalTimestamp;
            } else {
                originalValues.put(column.getName(), entry.getValue());
                merged.put(column.getName(), entry.getValue());
            }
            columnDefs.add(column);
        }
        for (Map.Entry<DBColumn, Object> entry : param.getUpdateRecord().entrySet()) {
            DBColumn column = entry.getKey();
            if (column == null || StringUtil.isBlank(column.getName())) {
                continue;
            }
            if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(column.getName())) {
                timestamp = ShellInfluxdbHelper.timestampNanos(entry.getValue());
            } else {
                merged.put(column.getName(), entry.getValue());
            }
            if (columnDefs.stream().noneMatch(item -> item.getName().equalsIgnoreCase(column.getName()))) {
                columnDefs.add(column);
            }
        }
        if (!tableColumns.isEmpty()) {
            columnDefs = tableColumns;
        }
        if (timestamp == null) {
            timestamp = originalTimestamp;
        }
        boolean identityChanged = originalTimestamp != null && !originalTimestamp.equals(timestamp);
        boolean fieldRemoved = false;
        for (DBColumn column : columnDefs) {
            if (column == null || StringUtil.isBlank(column.getName())
                    || ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(column.getName())) {
                continue;
            }
            String name = column.getName();
            if (column instanceof InfluxdbColumn influxdbColumn && influxdbColumn.isTag()) {
                String oldTag = normalizedTag(originalValues.get(name));
                String newTag = normalizedTag(merged.get(name));
                if (!oldTag.equals(newTag)) {
                    identityChanged = true;
                }
            } else if (originalValues.get(name) != null && merged.get(name) == null) {
                fieldRemoved = true;
            }
        }
        String line = ShellInfluxdbHelper.lineProtocol(table, columnDefs, merged, timestamp);
        String deleteSql = "DELETE FROM " + ShellInfluxdbHelper.quote(table) + " WHERE " + condition;
        try {
            if (identityChanged) {
                // 标签或时间变更后新点与旧点属于不同序列，先写新点再删旧点，避免写入失败时原数据已被删除
                this.printSql(line);
                this.writeLines(db, line);
                this.executeSqlSimple(db, null, deleteSql);
            } else if (fieldRemoved) {
                // 同一序列时间点写入会合并字段，清空字段需先删旧点再写不含该字段的新点
                this.executeSqlSimple(db, null, deleteSql);
                this.printSql(line);
                this.writeLines(db, line);
            } else {
                // 标识与字段集合不变时直接按相同序列+时间覆盖写入，InfluxDB 只更新同名域并保留其它字段
                this.printSql(line);
                this.writeLines(db, line);
            }
            return 1;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 规整标签值用于比较（空标签在行协议中不写入）
     *
     * @param value 标签值
     * @return 规整后的标签文本
     */
    private String normalizedTag(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getTableName())) {
            return 0;
        }
        String db = this.databaseName(param.getDbName());
        DBRecordData original = param.getRecord();
        if (original == null && param.getPrimaryKey() instanceof InfluxdbRecordPrimaryKey primaryKey) {
            original = primaryKey.getOriginalRecord();
        }
        String condition = this.buildIdentityCondition(original, param);
        if (StringUtil.isBlank(condition)) {
            throw new ShellException("InfluxDB delete condition is empty");
        }
        try {
            this.executeSqlSimple(db, null, "DELETE FROM " + ShellInfluxdbHelper.quote(param.getTableName())
                    + " WHERE " + condition);
            return 1;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 版本与能力 =====

    @Override
    public String selectClientCharacter() {
        return "UTF-8";
    }

    @Override
    public String selectProduct() {
        return "InfluxDB";
    }

    @Override
    public String selectVersion() {
        if (StringUtil.isBlank(this.version)) {
            try {
                Connection connection = this.connection(this.currentDatabase(), null);
                if (connection != null) {
                    String value = connection.getMetaData().getDatabaseProductVersion();
                    if (StringUtil.isNotBlank(value)) {
                        this.version = value.trim();
                    }
                }
            } catch (Exception ex) {
                JulLog.debug("Failed to read InfluxDB version: {}", ex.getMessage());
            }
        }
        return StringUtil.blankToDefault(this.version, "");
    }

    /**
     * 检查可写性
     */
    protected void checkWritable() {
        if (this.isReadonly()) {
            throw new ShellException("InfluxDB connection is read-only");
        }
    }

    /**
     * 构造不支持操作的异常
     *
     * @param operation 操作名称
     * @return 异常
     */
    protected ShellException unsupported(String operation) {
        return new ShellException("InfluxDB does not support " + operation);
    }
}
