package cn.oyzh.easyshell.influxdb;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbExecuteResult;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryResult;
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
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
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
 * InfluxDB 1.x 不使用 JDBC 驱动，本客户端直接通过 HTTP API 访问：
 * {@code /ping} 探活与读取版本、{@code /query} 执行 InfluxQL、{@code /write} 以行协议写入数据点。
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
     * shell 连接
     */
    private final ShellConnect shellConnect;

    /**
     * 连接管理器
     */
    protected volatile ShellInfluxdbConnManager connManager;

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
     * HTTP 客户端
     */
    private volatile HttpClient httpClient;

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
        ShellInfluxdbConnManager manager = this.connManager;
        if (manager == null) {
            manager = this.createConnManager();
            manager.setConfig(ShellInfluxdbHelper.connConfig(this.shellConnect));
            this.connManager = manager;
        }
        return manager;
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
            int status = this.ping();
            return status >= 200 && status < 300;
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
            int status = this.ping();
            if (status < 200 || status >= 300) {
                throw new ShellException("InfluxDB ping failed with HTTP " + status);
            }
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            this.httpClient = null;
            JulLog.warn("InfluxDB client start error", ex);
            throw ex instanceof ShellException ? ex : new ShellException(ex);
        }
    }

    @Override
    public synchronized void close() {
        try {
            this.connManager = null;
            this.httpClient = null;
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
        return null;
    }

    @Override
    public List<String> databaseNames() {
        List<String> names = new ArrayList<>();
        for (InfluxdbDatabase database : this.<InfluxdbDatabase>selectDatabases()) {
            names.add(database.getName());
        }
        return names;
    }

    // ===== HTTP 基础 =====

    /**
     * 获取 HTTP 客户端
     *
     * @return HTTP 客户端
     */
    private HttpClient httpClient() {
        if (this.httpClient == null) {
            synchronized (this) {
                if (this.httpClient == null) {
                    ShellInfluxdbConnConfig config = this.getConnManager().influxdbConfig();
                    int connectTimeout = Math.max(1, config.getConnectTimeout() <= 0
                            ? (int) (this.shellConnect.connectTimeOutMs() / 1000) : config.getConnectTimeout());
                    HttpClient.Builder builder = HttpClient.newBuilder()
                            .version(HttpClient.Version.HTTP_1_1)
                            .connectTimeout(Duration.ofSeconds(connectTimeout));
                    if (this.shellConnect.isEnableProxy()) {
                        String proxyHost = this.shellConnect.getProxyConfig() == null ? null
                                : this.shellConnect.getProxyConfig().getHost();
                        int proxyPort = this.shellConnect.getProxyConfig() == null ? 0
                                : this.shellConnect.getProxyConfig().getPort();
                        if (StringUtil.isNotBlank(proxyHost) && proxyPort > 0) {
                            builder.proxy(ProxySelector.of(new InetSocketAddress(proxyHost, proxyPort)));
                        }
                    }
                    this.httpClient = builder.build();
                }
            }
        }
        return this.httpClient;
    }

    /**
     * 构造请求基础地址
     *
     * @return 基础地址
     */
    private String baseUrl() {
        return ShellInfluxdbHelper.baseUrl(this.getConnManager().influxdbConfig());
    }

    /**
     * 请求超时时间
     *
     * @return 超时
     */
    private Duration requestTimeout() {
        ShellInfluxdbConnConfig config = this.getConnManager().influxdbConfig();
        int seconds = Math.max(5, config.getConnectTimeout() <= 0 ? 15 : config.getConnectTimeout() * 3);
        return Duration.ofSeconds(seconds);
    }

    /**
     * 附加认证头
     *
     * @param builder 请求构造器
     */
    private void applyAuth(HttpRequest.Builder builder) {
        ShellInfluxdbConnConfig config = this.getConnManager().influxdbConfig();
        String user = config.getUser();
        String password = config.getPassword();
        if (StringUtil.isNotBlank(user)) {
            String token = user + ":" + (password == null ? "" : password);
            String encoded = Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
            builder.header("Authorization", "Basic " + encoded);
        }
    }

    /**
     * 探活并读取版本
     *
     * @return HTTP 状态码
     * @throws Exception 异常
     */
    private int ping() throws Exception {
        URI uri = URI.create(this.baseUrl() + "/ping");
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(this.requestTimeout())
                .GET();
        this.applyAuth(builder);
        HttpResponse<String> response = this.httpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
        String serverVersion = response.headers().firstValue("X-Influxdb-Version").orElse(null);
        if (StringUtil.isNotBlank(serverVersion)) {
            this.version = serverVersion.trim();
        }
        return response.statusCode();
    }

    /**
     * URL 编码
     *
     * @param value 值
     * @return 编码结果
     */
    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    /**
     * 执行 InfluxQL 查询，返回 JSON 响应
     *
     * @param database 数据库名称
     * @param sql      InfluxQL
     * @return JSON 响应
     * @throws Exception 异常
     */
    private JSONObject queryJson(String database, String sql) throws Exception {
        String db = this.databaseName(database);
        if (StringUtil.isNotBlank(db) && this.connManager != null) {
            this.connManager.recordScope(db, null);
        }
        String url = this.baseUrl() + "/query?db=" + encode(db);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(this.requestTimeout())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("q=" + encode(sql), StandardCharsets.UTF_8));
        this.applyAuth(builder);
        HttpResponse<String> response = this.httpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
        String body = response.body();
        JSONObject json = null;
        if (StringUtil.isNotBlank(body)) {
            try {
                Object parsed = JSON.parse(body);
                if (parsed instanceof JSONObject object) {
                    json = object;
                }
            } catch (Exception ignored) {
            }
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String message = null;
            if (json != null && StringUtil.isNotBlank(json.getString("error"))) {
                message = json.getString("error");
            }
            if (StringUtil.isBlank(message)) {
                message = StringUtil.isNotBlank(body) ? body.trim() : "HTTP " + response.statusCode();
            }
            throw new ShellException(message);
        }
        if (json == null) {
            throw new ShellException("InfluxDB returned an invalid JSON response");
        }
        if (StringUtil.isNotBlank(json.getString("error"))) {
            throw new ShellException(json.getString("error"));
        }
        return json;
    }

    /**
     * 写入行协议文本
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
        String url = this.baseUrl() + "/write?db=" + encode(db) + "&precision=ns";
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(this.requestTimeout())
                .header("Content-Type", "text/plain; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(lines, StandardCharsets.UTF_8));
        this.applyAuth(builder);
        HttpResponse<String> response = this.httpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String body = response.body();
            String message = null;
            if (StringUtil.isNotBlank(body)) {
                try {
                    Object parsed = JSON.parse(body);
                    if (parsed instanceof JSONObject object) {
                        message = object.getString("error");
                    }
                } catch (Exception ignored) {
                    message = body.trim();
                }
            }
            if (StringUtil.isBlank(message)) {
                message = "HTTP " + response.statusCode();
            }
            throw new ShellException(message);
        }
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
            JSONObject json = this.queryJson(null, "SHOW DATABASES");
            for (JSONObject series : this.seriesOf(json)) {
                List<String> columns = this.columnsOfSeries(series);
                JSONArray values = series.getJSONArray("values");
                if (columns == null || values == null) {
                    continue;
                }
                int nameIndex = columns.indexOf("name");
                if (nameIndex < 0) {
                    nameIndex = 0;
                }
                for (int row = 0; row < values.size(); row++) {
                    JSONArray value = values.getJSONArray(row);
                    if (value == null || value.size() <= nameIndex || value.get(nameIndex) == null) {
                        continue;
                    }
                    String name = String.valueOf(value.get(nameIndex));
                    if (StringUtil.isNotBlank(name) && !"_internal".equalsIgnoreCase(name)) {
                        InfluxdbDatabase database = new InfluxdbDatabase(name);
                        database.setRetentionPolicy("autogen");
                        list.add((T) database);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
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
            JSONObject json = this.queryJson(db, "SHOW MEASUREMENTS");
            for (JSONObject series : this.seriesOf(json)) {
                List<String> columns = this.columnsOfSeries(series);
                JSONArray values = series.getJSONArray("values");
                if (columns == null || values == null) {
                    continue;
                }
                int nameIndex = columns.indexOf("name");
                if (nameIndex < 0) {
                    nameIndex = 0;
                }
                for (int row = 0; row < values.size(); row++) {
                    JSONArray value = values.getJSONArray(row);
                    if (value == null || value.size() <= nameIndex || value.get(nameIndex) == null) {
                        continue;
                    }
                    String name = String.valueOf(value.get(nameIndex));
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
            JSONObject measurements = this.queryJson(db, "SHOW MEASUREMENTS WITH MEASUREMENT = "
                    + ShellInfluxdbHelper.quote(tableName));
            boolean exists = false;
            for (JSONObject series : this.seriesOf(measurements)) {
                JSONArray values = series.getJSONArray("values");
                if (values != null && !values.isEmpty()) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                return (List<T>) list;
            }
            Map<String, String> tagTypes = new TreeMap<>();
            Map<String, String> fieldTypes = new TreeMap<>();
            JSONObject tagJson = this.queryJson(db, "SHOW TAG KEYS FROM " + ShellInfluxdbHelper.quote(tableName));
            for (JSONObject series : this.seriesOf(tagJson)) {
                List<String> columns = this.columnsOfSeries(series);
                JSONArray values = series.getJSONArray("values");
                int tagIndex = columns == null ? 0 : columns.indexOf("tagKey");
                if (tagIndex < 0) {
                    tagIndex = 0;
                }
                if (values != null) {
                    for (int row = 0; row < values.size(); row++) {
                        JSONArray value = values.getJSONArray(row);
                        if (value != null && value.size() > tagIndex && value.get(tagIndex) != null) {
                            tagTypes.put(String.valueOf(value.get(tagIndex)), "TAG");
                        }
                    }
                }
            }
            JSONObject fieldJson = this.queryJson(db, "SHOW FIELD KEYS FROM " + ShellInfluxdbHelper.quote(tableName));
            for (JSONObject series : this.seriesOf(fieldJson)) {
                List<String> columns = this.columnsOfSeries(series);
                JSONArray values = series.getJSONArray("values");
                int keyIndex = columns == null ? 0 : columns.indexOf("fieldKey");
                int typeIndex = columns == null ? 1 : columns.indexOf("fieldType");
                if (keyIndex < 0) {
                    keyIndex = 0;
                }
                if (typeIndex < 0) {
                    typeIndex = 1;
                }
                if (values != null) {
                    for (int row = 0; row < values.size(); row++) {
                        JSONArray value = values.getJSONArray(row);
                        if (value != null && value.size() > keyIndex && value.get(keyIndex) != null) {
                            String key = String.valueOf(value.get(keyIndex));
                            String fieldType = value.size() > typeIndex && value.get(typeIndex) != null
                                    ? String.valueOf(value.get(typeIndex)) : "string";
                            fieldTypes.put(key, ShellInfluxdbHelper.normalizeType(fieldType));
                        }
                    }
                }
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
     * 提取 results 中的 series 列表
     *
     * @param json 响应
     * @return series 列表
     */
    private List<JSONObject> seriesOf(JSONObject json) {
        List<JSONObject> list = new ArrayList<>();
        if (json == null) {
            return list;
        }
        JSONArray results = json.getJSONArray("results");
        if (results != null) {
            for (int i = 0; i < results.size(); i++) {
                JSONObject result = results.getJSONObject(i);
                if (result == null) {
                    continue;
                }
                JSONArray series = result.getJSONArray("series");
                if (series != null) {
                    for (int j = 0; j < series.size(); j++) {
                        JSONObject item = series.getJSONObject(j);
                        if (item != null) {
                            list.add(item);
                        }
                    }
                }
            }
        }
        JSONArray series = json.getJSONArray("series");
        if (series != null) {
            for (int j = 0; j < series.size(); j++) {
                JSONObject item = series.getJSONObject(j);
                if (item != null) {
                    list.add(item);
                }
            }
        }
        return list;
    }

    /**
     * 读取 series 的列名
     *
     * @param series series
     * @return 列名列表
     */
    private List<String> columnsOfSeries(JSONObject series) {
        List<String> columns = new ArrayList<>();
        JSONArray array = series.getJSONArray("columns");
        if (array != null) {
            for (int i = 0; i < array.size(); i++) {
                columns.add(array.getString(i));
            }
        }
        return columns;
    }

    /**
     * 解析查询结果
     *
     * @param json      响应
     * @param db        数据库名称
     * @param sql       执行的语句
     * @param usedNanos 执行耗时（纳秒）
     * @return 查询结果
     */
    private ShellInfluxdbQueryResult parseQueryResult(JSONObject json, String db, String sql, long usedNanos) {
        ShellInfluxdbQueryResult result = new ShellInfluxdbExecuteResult();
        result.setContent(sql);
        result.setUsed(usedNanos);
        result.setReadonly(this.isReadonly());
        JSONArray results = json.getJSONArray("results");
        String error = null;
        if (results == null) {
            results = new JSONArray();
            results.add(json);
        }
        Set<String> columnNames = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        String seriesName = null;
        Set<String> tagColumns = new LinkedHashSet<>();
        for (int i = 0; i < results.size(); i++) {
            JSONObject item = results.getJSONObject(i);
            if (item == null) {
                continue;
            }
            if (StringUtil.isNotBlank(item.getString("error"))) {
                error = item.getString("error");
                continue;
            }
            JSONArray series = item.getJSONArray("series");
            if (series == null) {
                continue;
            }
            for (int j = 0; j < series.size(); j++) {
                JSONObject seriesObject = series.getJSONObject(j);
                if (seriesObject == null) {
                    continue;
                }
                if (seriesName == null) {
                    seriesName = seriesObject.getString("name");
                }
                List<String> columns = this.columnsOfSeries(seriesObject);
                columnNames.addAll(columns);
                JSONObject tags = seriesObject.getJSONObject("tags");
                if (tags != null && !tags.isEmpty()) {
                    columnNames.addAll(tags.keySet());
                    tagColumns.addAll(tags.keySet());
                }
                JSONArray values = seriesObject.getJSONArray("values");
                if (values == null) {
                    continue;
                }
                for (int row = 0; row < values.size(); row++) {
                    JSONArray value = values.getJSONArray(row);
                    if (value == null) {
                        continue;
                    }
                    Map<String, Object> map = new LinkedHashMap<>();
                    if (tags != null) {
                        map.putAll(tags);
                    }
                    for (int c = 0; c < columns.size(); c++) {
                        map.put(columns.get(c), c < value.size() ? value.get(c) : null);
                    }
                    rows.add(map);
                }
            }
        }
        if (StringUtil.isNotBlank(error)) {
            result.setSuccess(false);
            result.setMsg(error);
            return result;
        }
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
        Map<String, String> schemaTypes = new LinkedHashMap<>();
        String typeTable = selectTable;
        if (StringUtil.isBlank(typeTable) && StringUtil.isNotBlank(seriesName)) {
            typeTable = seriesName;
        }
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
            if (type == null && tagColumns.contains(columnName)) {
                type = "TAG";
            }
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
                JSONObject json = this.queryJson(db, statement);
                ShellInfluxdbQueryResult queryResult = this.parseQueryResult(json, db, statement, System.nanoTime() - startTime);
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
            JSONObject json = this.queryJson(db, sql);
            List<Map<String, Object>> rows = new ArrayList<>();
            for (JSONObject series : this.seriesOf(json)) {
                List<String> seriesColumns = this.columnsOfSeries(series);
                JSONArray values = series.getJSONArray("values");
                JSONObject tags = series.getJSONObject("tags");
                if (values == null) {
                    continue;
                }
                for (int row = 0; row < values.size(); row++) {
                    JSONArray value = values.getJSONArray(row);
                    if (value == null) {
                        continue;
                    }
                    Map<String, Object> map = new LinkedHashMap<>();
                    if (tags != null) {
                        map.putAll(tags);
                    }
                    for (int c = 0; c < seriesColumns.size(); c++) {
                        map.put(seriesColumns.get(c), c < value.size() ? value.get(c) : null);
                    }
                    rows.add(map);
                }
            }
            for (Map<String, Object> row : rows) {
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
            JSONObject json = this.queryJson(db, builder.toString());
            for (JSONObject series : this.seriesOf(json)) {
                JSONArray values = series.getJSONArray("values");
                if (values == null || values.isEmpty()) {
                    continue;
                }
                JSONArray row = values.getJSONArray(0);
                if (row == null) {
                    continue;
                }
                for (int i = row.size() - 1; i >= 0; i--) {
                    Object value = row.get(i);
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
        String condition = this.buildIdentityCondition(original, param);
        if (StringUtil.isBlank(condition)) {
            throw new ShellException("InfluxDB update condition is empty");
        }
        // 合并原值与新值，删除旧点后按完整数据点重新写入
        Map<String, Object> merged = new LinkedHashMap<>();
        List<DBColumn> columnDefs = new ArrayList<>();
        Long timestamp = null;
        if (original != null) {
            for (Map.Entry<DBColumn, Object> entry : original.entrySet()) {
                DBColumn column = entry.getKey();
                if (column == null || StringUtil.isBlank(column.getName())) {
                    continue;
                }
                if (ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(column.getName())) {
                    timestamp = ShellInfluxdbHelper.timestampNanos(entry.getValue());
                } else {
                    merged.put(column.getName(), entry.getValue());
                }
                columnDefs.add(column);
            }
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
        String line = ShellInfluxdbHelper.lineProtocol(table, columnDefs, merged, timestamp);
        try {
            this.executeSqlSimple(db, null, "DELETE FROM " + ShellInfluxdbHelper.quote(table)
                    + " WHERE " + condition);
            this.printSql(line);
            this.writeLines(db, line);
            return 1;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getTableName())) {
            return 0;
        }
        String db = this.databaseName(param.getDbName());
        String condition = this.buildIdentityCondition(param.getRecord(), param);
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
                this.ping();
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
