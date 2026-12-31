package cn.oyzh.easyshell.questdb;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbExecuteResult;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbDataUtil;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbViewUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBScope;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.event.DBEvent;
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
import cn.oyzh.fx.db.sql.DBBaseSqlParser;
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
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * QuestDB 原生客户端。
 * <p>
 * 与 PostgreSQL/Firebird 一样作为独立原生协议实现（不继承通用 JDBC 兼容客户端），
 * 直接基于标准 JDBC 访问 QuestDB 的 PostgreSQL 线协议，并按实测能力收敛方言差异：
 * <ul>
 *     <li>单库单连接：库名仅作为连接 URL 的路径段，没有可切换的库/模式层级，对象名不加限定；</li>
 *     <li>simple 查询模式：QuestDB 的扩展协议参数绑定存在兼容问题（预编译查询返回空结果），
 *     连接 URL 固定 {@code preferQueryMode=simple}；</li>
 *     <li>标识符固定双引号（QuestDB 遵循 PostgreSQL 标识符规则，但比较大小写不敏感）；</li>
 *     <li>元数据来自 QuestDB 专有函数与命令：{@code tables()}、{@code views()}、{@code table_columns()}、
 *     {@code SHOW CREATE TABLE/VIEW}，驱动自带的 {@code DatabaseMetaData.getTables} 不可用；</li>
 *     <li>不支持行级 DELETE、PRIMARY KEY、FOREIGN KEY、CHECK、TRIGGER、SEQUENCE、例程与命名索引，
 *     对应读取返回空集、写入抛出明确的“不支持”异常；</li>
 *     <li>建表/改表在建表期属性（指定时间戳、分区、WAL、DEDUP、TTL）上落地 QuestDB 专有子句，
 *     改表仅支持增删列、重命名列、改列类型、切换 SYMBOL 索引、WAL 开关与表重命名。</li>
 * </ul>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbClient implements ShellBaseClient, DBClient {

    /**
     * 默认作用域名称（连接未填数据库时使用）
     */
    public static final String DEFAULT_DB_NAME = ShellQuestdbHelper.DEFAULT_DATABASE;

    /**
     * shell 连接
     */
    private final ShellConnect shellConnect;

    /**
     * 连接管理器
     */
    protected volatile ShellQuestdbConnManager connManager;

    /**
     * 跳板机转发器
     */
    private SSHJumpForwarder jumpForwarder;

    /**
     * 代理隧道
     */
    private ShellDBProxyTunnel proxyTunnel;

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
     * 构造 QuestDB 客户端
     *
     * @param shellConnect shell 连接
     */
    public ShellQuestdbClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.QUESTDB;
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public synchronized ShellQuestdbConnManager getConnManager() {
        if (this.connManager == null) {
            this.initClient();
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
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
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
        ShellQuestdbConnConfig connConfig = new ShellQuestdbConnConfig();
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "QUESTDB");
        connConfig.setHost(ip);
        connConfig.setPort(port);
        connConfig.setUser(this.shellConnect.getUser());
        connConfig.setPassword(this.shellConnect.getPassword());
        connConfig.setDatabase(this.shellConnect.getDatabase());
        connConfig.setEnv(this.shellConnect.getEnvironment());
        connConfig.setUseSSL(this.shellConnect.isSSLMode());
        connConfig.setConnectTimeout(Math.max(1, this.shellConnect.connectTimeOutMs() / 1000));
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
                throw new RuntimeException("Failed to start QuestDB proxy tunnel", ex);
            }
        }
        ShellQuestdbConnManager manager = new ShellQuestdbConnManager();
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

    @Override
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.connection();
            return connection != null && !connection.isClosed()
                    && connection.isValid(Math.max(1, this.getConnManager().getConnectTimeout()));
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public void start(int timeout) throws Throwable {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        this.getConnManager().setConnectTimeout(Math.max(1, timeout / 1000));
        try {
            this.state.set(ShellConnState.CONNECTING);
            Connection connection = this.connection();
            if (connection == null || !connection.isValid(Math.max(1, timeout / 1000))) {
                throw new ShellException("QuestDB connection is invalid");
            }
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            JulLog.warn("QuestDB client start error", cause);
            throw ex instanceof ShellException ? ex : new ShellException(cause);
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
            this.state.set(ShellConnState.CLOSED);
            ShellClientChecker.remove(this);
            this.removeStateListener(this.stateListener);
        } catch (Exception ex) {
            JulLog.warn("QuestDB client close error", ex);
        }
    }

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.getDialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    // ===== 标识符与作用域 =====

    public String identifierQuote() {
        return "\"";
    }

    public String quote(String name) {
        return ShellQuestdbHelper.quote(name);
    }

    /**
     * 存在库（catalog）层级：QuestDB 没有可切换的目录层级，库名只是连接目标。
     *
     * @return 恒为 false
     */
    public boolean supportCatalogs() {
        return false;
    }

    /**
     * 存在模式（schema）层级：QuestDB 不支持模式（对象都在隐式 public 下）。
     *
     * @return 恒为 false
     */
    public boolean supportSchemas() {
        return false;
    }

    @Override
    public Connection connection(String database, String schema) throws Exception {
        Connection connection = this.connection();
        if (connection == null) {
            throw new ShellException("QuestDB connection is unavailable");
        }
        if (this.getConnManager() != null) {
            this.getConnManager().recordScope(database, schema);
        }
        return connection;
    }

    public String currentCatalog() {
        String database = this.shellConnect == null ? null : this.shellConnect.getDatabase();
        return StringUtil.isBlank(database) ? DEFAULT_DB_NAME : database.trim();
    }

    /**
     * 当前作用域名称（QuestDB 没有模式层级，作用域即库名）
     *
     * @return 作用域名称
     */
    public String scopeName() {
        return this.currentCatalog();
    }

    @Override
    public String currentSchema() {
        return null;
    }

    @Override
    public String defaultSchema(String database) {
        return null;
    }

    /**
     * 解析查询参数中的 catalog（QuestDB 忽略库参数，恒返回当前库）
     *
     * @param param 参数
     * @return catalog
     */
    protected String scopeCatalog(DBScope param) {
        return this.currentCatalog();
    }

    /**
     * 解析查询参数中的 schema（QuestDB 无模式层级）
     *
     * @param param 参数
     * @return 恒为 null
     */
    protected String scopeSchema(DBScope param) {
        return null;
    }

    @Override
    public void applyScope(DBScope param, String database, String schema) {
        // QuestDB 单库单连接，作用域切换无需处理
    }

    /**
     * 构造对象名（QuestDB 不支持模式限定，表名直接用引号包装）
     *
     * @param dbName     库名（忽略）
     * @param schema     模式名（忽略）
     * @param tableName  表名
     * @return 限定表名
     */
    protected String tableQualified(String dbName, String schema, String tableName) {
        return this.quote(tableName);
    }

    /**
     * 查询当前连接使用的库
     *
     * @return 库名
     */
    public String currentDatabase() {
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("SELECT current_database()")) {
                String value = ShellQuestdbHelper.firstString(resultSet);
                if (StringUtil.isNotBlank(value)) {
                    return value.trim();
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Query QuestDB current_database failed: {}", ex.getMessage());
        }
        return this.currentCatalog();
    }

    // ===== 库/模式（QuestDB 单库单模式，均返回空集） =====

    @Override
    public List<String> databaseNames() {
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
    public boolean isSupportFeature(DBFeature feature) {
        if (feature == DBFeature.CHECK || feature == DBFeature.EVENT) {
            return false;
        }
        return false;
    }

    // ===== 表 =====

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

    @Override
    public <T extends DBTable> List<T> selectTables(DBTableSelectParam param) {
        String name = param == null ? null : param.getTableName();
        StringBuilder sql = new StringBuilder("SELECT table_name, designatedTimestamp, partitionBy, walEnabled, dedup, ")
                .append("ttlValue, ttlUnit, table_type, table_row_count, matView FROM tables() WHERE table_type = 'T'");
        if (StringUtil.isNotBlank(name)) {
            sql.append(" AND table_name = '").append(ShellQuestdbHelper.escapeLiteral(name)).append('\'');
        }
        sql.append(" ORDER BY table_name");
        List<T> list = new ArrayList<>();
        try (Statement statement = this.connection().createStatement();
             ResultSet resultSet = statement.executeQuery(sql.toString())) {
            while (resultSet.next()) {
                QuestdbTable table = new QuestdbTable(resultSet.getString("table_name"));
                table.setDbName(this.currentCatalog());
                table.setType(ShellQuestdbHelper.getString(resultSet, "table_type"));
                table.setDesignatedTimestamp(ShellQuestdbHelper.getString(resultSet, "designatedTimestamp"));
                table.setPartitionBy(ShellQuestdbHelper.getString(resultSet, "partitionBy"));
                Boolean walEnabled = ShellQuestdbHelper.getBoolean(resultSet, "walEnabled");
                table.setWalEnabled(Boolean.TRUE.equals(walEnabled));
                table.setDedup(Boolean.TRUE.equals(ShellQuestdbHelper.getBoolean(resultSet, "dedup")));
                table.setTtlValue(ShellQuestdbHelper.getLong(resultSet, "ttlValue"));
                table.setTtlUnit(ShellQuestdbHelper.getString(resultSet, "ttlUnit"));
                table.setRowCount(ShellQuestdbHelper.getLong(resultSet, "table_row_count"));
                table.setMatView(Boolean.TRUE.equals(ShellQuestdbHelper.getBoolean(resultSet, "matView")));
                if (param != null && param.isFull()) {
                    table.setColumns(new DBColumns<>(this.selectColumns(
                            new DBColumnSelectParam(this.currentCatalog(), null, table.getName()))));
                }
                list.add((T) table);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("QuestDB table create parameter is empty");
        }
        String tableName = param.tableName();
        if (StringUtil.isBlank(tableName)) {
            throw new ShellException("QuestDB table name is empty");
        }
        if (StringUtil.isNotBlank(param.getTable().getDefinition())) {
            // 用户在设计页直接给出的 DDL 优先执行
            this.executeSqlSimple(null, null, param.getTable().getDefinition());
            return;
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
            throw new ShellException("QuestDB table requires at least one column: " + tableName);
        }
        for (DBColumn column : columns) {
            if (StringUtil.isBlank(column.getName())) {
                throw new ShellException("QuestDB table column name is empty");
            }
        }
        QuestdbTable table = param.getTable() instanceof QuestdbTable questdbTable ? questdbTable : null;
        if (table != null) {
            this.validateDesignatedTimestamp(table, columns);
        }
        String sql = QuestdbDdlUtil.createTableSql(tableName, columns, table);
        this.executeSqlSimple(null, null, sql);
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("QuestDB table alert parameter is empty");
        }
        DBTable table = param.getTable();
        String newName = StringUtil.blankToDefault(param.tableName(), table.getName());
        String originalName = StringUtil.blankToDefault(table.originalName(), newName);
        if (StringUtil.isBlank(originalName)) {
            throw new ShellException("QuestDB table original name is empty");
        }
        DBTableSelectParam catalogSelect = new DBTableSelectParam(null, null);
        catalogSelect.setTableName(originalName);
        QuestdbTable catalogTable = this.selectTable(catalogSelect);
        // 直接执行用户给出的 DDL 定义
        if (StringUtil.isNotBlank(table.getDefinition()) && table.isDefinitionChanged()) {
            this.executeSqlSimple(null, null, table.getDefinition());
            return;
        }
        QuestdbTable current = table instanceof QuestdbTable questdbTable ? questdbTable : null;
        if (current != null && catalogTable != null) {
            this.validateTableOptionsUnchanged(current, catalogTable);
        }
        List<? extends DBColumn> columns = param.getColumns();
        if (columns == null) {
            columns = this.selectColumns(new DBColumnSelectParam(null, null, originalName));
        }
        if (current != null && catalogTable == null) {
            this.validateDesignatedTimestamp(current, columns);
        }
        List<String> statements = QuestdbDdlUtil.alterTableStatements(originalName, newName, columns, current, catalogTable);
        for (String statement : statements) {
            this.executeSqlSimple(null, null, statement);
        }
    }

    /**
     * 校验建表时的指定时间戳列必须是 TIMESTAMP 类型且存在
     *
     * @param table   表模型
     * @param columns 字段集合
     */
    private void validateDesignatedTimestamp(QuestdbTable table, List<? extends DBColumn> columns) {
        if (table == null || StringUtil.isBlank(table.getDesignatedTimestamp())) {
            return;
        }
        String designated = table.getDesignatedTimestamp().trim();
        DBColumn target = null;
        for (DBColumn column : columns) {
            if (column != null && !column.isDeleted() && designated.equalsIgnoreCase(column.getName())) {
                target = column;
                break;
            }
        }
        if (target == null) {
            throw new ShellException("QuestDB designated timestamp column not found: " + designated);
        }
        if (!"TIMESTAMP".equals(ShellQuestdbColumnUtil.normalizeType(target.getType()))) {
            throw new ShellException("QuestDB designated timestamp column must be TIMESTAMP: " + designated);
        }
    }

    /**
     * 校验改表时不可在线变更的时序属性（指定时间戳列与分区方式）
     *
     * @param current  本次表模型
     * @param original 目录中的原表模型
     */
    private void validateTableOptionsUnchanged(QuestdbTable current, QuestdbTable original) {
        String currentTimestamp = StringUtil.blankToDefault(current.getDesignatedTimestamp(), "");
        String originalTimestamp = StringUtil.blankToDefault(original.getDesignatedTimestamp(), "");
        if (!StringUtil.equalsIgnoreCase(currentTimestamp, originalTimestamp)) {
            throw this.unsupported("changing designated timestamp of an existing table");
        }
        String currentPartition = QuestdbDdlUtil.normalizePartitionBy(current.getPartitionBy());
        String originalPartition = QuestdbDdlUtil.normalizePartitionBy(original.getPartitionBy());
        if (!StringUtil.equalsIgnoreCase(currentPartition, originalPartition)) {
            throw this.unsupported("changing partition strategy of an existing table");
        }
        boolean currentDedup = current.isDedup();
        boolean originalDedup = original.isDedup();
        if (currentDedup != originalDedup) {
            throw this.unsupported("changing DEDUP UPSERT KEYS of an existing table");
        }
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("QuestDB table rename parameter is empty");
        }
        this.executeSqlSimple(null, null, "RENAME TABLE " + this.quote(param.getName())
                + " TO " + this.quote(param.getNewName()));
    }

    @Override
    public void clearTable(DBTable object) {
        this.truncateTable(object);
    }

    @Override
    public void truncateTable(DBTable object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            throw new ShellException("QuestDB table name is empty");
        }
        this.executeSqlSimple(null, null, "TRUNCATE TABLE " + this.quote(object.getName()));
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            throw new ShellException("QuestDB table name is empty");
        }
        this.executeSqlSimple(null, null, "DROP TABLE " + this.quote(object.getName()));
    }

    @Override
    public String showCreateTable(DBTable table) {
        if (table == null || StringUtil.isBlank(table.getName())) {
            return null;
        }
        return this.showCreate("TABLE", table.getName());
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("QuestDB table clone parameter is empty");
        }
        DBTableSelectParam selectParam = new DBTableSelectParam(null, null);
        selectParam.setTableName(param.getName());
        selectParam.setFull(true);
        QuestdbTable source = this.selectTable(selectParam);
        if (source == null) {
            throw new ShellException("QuestDB table not found: " + param.getName());
        }
        List<DBColumn> columns = new ArrayList<>();
        if (source.getColumns() != null) {
            for (QuestdbColumn column : source.getColumns()) {
                QuestdbColumn copy = new QuestdbColumn(column.getName());
                copy.copy(column);
                copy.setPosition(column.getPosition());
                columns.add(copy);
            }
        }
        QuestdbTable target = new QuestdbTable(param.getNewName());
        target.setDesignatedTimestamp(source.getDesignatedTimestamp());
        target.setPartitionBy(source.getPartitionBy());
        target.setWalEnabled(source.isWalEnabled());
        target.setDedup(source.isDedup());
        target.setTtlValue(source.getTtlValue());
        target.setTtlUnit(source.getTtlUnit());
        this.executeSqlSimple(null, null, QuestdbDdlUtil.createTableSql(param.getNewName(), columns, target));
        if (param.isIncludeRecord()) {
            List<String> columnNames = new ArrayList<>();
            for (DBColumn column : columns) {
                columnNames.add(this.quote(column.getName()));
            }
            String sql = "INSERT INTO " + this.quote(param.getNewName())
                    + " (" + String.join(", ", columnNames) + ") SELECT "
                    + String.join(", ", columnNames) + " FROM " + this.quote(param.getName());
            this.executeSqlSimple(null, null, sql);
        }
        return param.getNewName();
    }

    /**
     * 执行 SHOW CREATE TABLE / SHOW CREATE VIEW 并返回 DDL 文本
     *
     * @param objectType 对象类型（TABLE/VIEW）
     * @param name       对象名称
     * @return DDL 文本
     */
    private String showCreate(String objectType, String name) {
        List<String> sqlList = new ArrayList<>();
        sqlList.add("SHOW CREATE " + objectType + " " + this.quote(name));
        try (Statement statement = this.connection().createStatement();
             ResultSet resultSet = statement.executeQuery(sqlList.getFirst())) {
            String value = ShellQuestdbHelper.firstString(resultSet);
            return StringUtil.isBlank(value) ? null : QuestdbDdlUtil.stripSemicolon(value) + ";";
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    public List<String> dependentViewNames(String tableName) {
        List<String> names = new ArrayList<>();
        if (StringUtil.isBlank(tableName)) {
            return names;
        }
        try (Statement statement = this.connection().createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT view_name, view_sql FROM views()")) {
            while (resultSet.next()) {
                String viewName = ShellQuestdbHelper.getString(resultSet, "view_name");
                String viewSql = ShellQuestdbHelper.getString(resultSet, "view_sql");
                if (StringUtil.isBlank(viewName) || StringUtil.isBlank(viewSql)) {
                    continue;
                }
                String normalized = viewSql.toLowerCase(Locale.ROOT);
                String table = tableName.toLowerCase(Locale.ROOT);
                if (normalized.contains(" " + table) || normalized.contains("\"" + table + "\"")
                        || normalized.contains("," + table) || normalized.contains("(" + table)) {
                    names.add(viewName);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Query QuestDB dependent views failed: {}", ex.getMessage());
        }
        return names;
    }

    // ===== 视图 =====

    @Override
    public <T extends DBView> T selectView(DBViewSelectParam param) {
        if (param == null || StringUtil.isBlank(param.getViewName())) {
            return null;
        }
        DBViewSelectParam selectParam = new DBViewSelectParam(param.getDbName(), param.getSchema(), param.getViewName());
        selectParam.setFull(param.isFull());
        List<T> list = this.selectViews(selectParam);
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public <T extends DBView> List<T> selectViews(DBViewSelectParam param) {
        String name = param == null ? null : param.getViewName();
        StringBuilder sql = new StringBuilder("SELECT view_name, view_sql, view_status, invalidation_reason FROM views()");
        if (StringUtil.isNotBlank(name)) {
            sql.append(" WHERE view_name = '").append(ShellQuestdbHelper.escapeLiteral(name)).append('\'');
        }
        sql.append(" ORDER BY view_name");
        List<T> list = new ArrayList<>();
        try (Statement statement = this.connection().createStatement();
             ResultSet resultSet = statement.executeQuery(sql.toString())) {
            while (resultSet.next()) {
                QuestdbView view = new QuestdbView(resultSet.getString("view_name"));
                view.setDbName(this.currentCatalog());
                String definition = ShellQuestdbHelper.getString(resultSet, "view_sql");
                view.setDefinition(StringUtil.isBlank(definition) ? null : QuestdbDdlUtil.stripSemicolon(definition));
                // QuestDB 不支持直接修改视图，简单单表查询视图可映射回基础表写入，复杂查询保持只读
                view.setUpdatable(StringUtil.isNotBlank(view.getDefinition())
                        && StringUtil.isNotBlank(ShellQuestdbViewUtil.updatableTable(view.getDefinition())));
                if (param != null && param.isFull() && StringUtil.isNotBlank(view.getName())) {
                    view.setColumns(new DBColumns<>(this.selectColumns(
                            new DBColumnSelectParam(this.currentCatalog(), null, view.getName()))));
                }
                list.add((T) view);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    @Override
    public String showCreateView(DBView view) {
        if (view == null || StringUtil.isBlank(view.getName())) {
            return null;
        }
        return this.showCreate("VIEW", view.getName());
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getView() == null) {
            throw new ShellException("QuestDB view create parameter is empty");
        }
        String viewName = StringUtil.blankToDefault(param.getViewName(), param.getView().getName());
        String definition = param.getView().getDefinition();
        if (StringUtil.isBlank(viewName)) {
            throw new ShellException("QuestDB view name is empty");
        }
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("QuestDB view definition is empty: " + viewName);
        }
        this.executeSqlSimple(null, null, QuestdbDdlUtil.createViewSql(viewName, definition));
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getView() == null) {
            throw new ShellException("QuestDB view alert parameter is empty");
        }
        String viewName = param.getView().getName();
        String definition = param.getView().getDefinition();
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("QuestDB view definition is empty: " + viewName);
        }
        this.executeSqlSimple(null, null, QuestdbDdlUtil.replaceViewSql(viewName, definition));
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("QuestDB view rename parameter is empty");
        }
        DBViewSelectParam selectParam = new DBViewSelectParam(null, null, param.getName());
        QuestdbView view = this.selectView(selectParam);
        if (view == null) {
            throw new ShellException("QuestDB view not found: " + param.getName());
        }
        if (StringUtil.isBlank(view.getDefinition())) {
            throw new ShellException("QuestDB view definition is empty: " + param.getName());
        }
        // QuestDB 不支持 RENAME VIEW：按原定义重建新视图后删除旧视图
        this.executeSqlSimple(null, null, QuestdbDdlUtil.createViewSql(param.getNewName(), view.getDefinition()));
        this.dropView(view);
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("QuestDB view clone parameter is empty");
        }
        DBViewSelectParam selectParam = new DBViewSelectParam(null, null, param.getName());
        QuestdbView view = this.selectView(selectParam);
        if (view == null) {
            throw new ShellException("QuestDB view not found: " + param.getName());
        }
        if (StringUtil.isBlank(view.getDefinition())) {
            throw new ShellException("QuestDB view definition is empty: " + param.getName());
        }
        this.executeSqlSimple(null, null, QuestdbDdlUtil.createViewSql(param.getNewName(), view.getDefinition()));
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        if (view == null || StringUtil.isBlank(view.getName())) {
            throw new ShellException("QuestDB view name is empty");
        }
        this.executeSqlSimple(null, null, "DROP VIEW " + this.quote(view.getName()));
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        this.executeSqlSimple(null, null, "DROP VIEW IF EXISTS " + this.quote(object.getName()));
    }

    // ===== 字段 =====

    @Override
    public <T extends DBColumn> List<T> selectColumns(DBColumnSelectParam param) {
        List<T> columns = new ArrayList<>();
        if (param == null || StringUtil.isBlank(param.getTableName())) {
            return columns;
        }
        String sql = "SELECT \"column\", \"type\", indexed, indexType, designated, upsertKey, indexBlockCapacity "
                + "FROM table_columns('" + ShellQuestdbHelper.escapeLiteral(param.getTableName()) + "')";
        try (Statement statement = this.connection().createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            int position = 1;
            while (resultSet.next()) {
                QuestdbColumn column = new QuestdbColumn(resultSet.getString("column"));
                column.setDbName(this.currentCatalog());
                column.setTableName(param.getTableName());
                column.setPosition(position++);
                String type = ShellQuestdbHelper.getString(resultSet, "type");
                column.setType(ShellQuestdbColumnUtil.normalizeType(type));
                column.setNullable(true);
                column.setPrimaryKey(false);
                column.setAutoIncrement(false);
                column.setGenerated(false);
                if ("DECIMAL".equals(column.getType())) {
                    column.setSize(ShellQuestdbColumnUtil.parseSize(type));
                    column.setDigits(ShellQuestdbColumnUtil.parseDigits(type));
                } else if ("VARCHAR".equals(column.getType()) || "STRING".equals(column.getType())) {
                    column.setSize(ShellQuestdbColumnUtil.parseSize(type));
                }
                Boolean indexed = ShellQuestdbHelper.getBoolean(resultSet, "indexed");
                column.setIndexed(Boolean.TRUE.equals(indexed));
                column.setIndexType(ShellQuestdbHelper.getString(resultSet, "indexType"));
                column.setDesignated(Boolean.TRUE.equals(ShellQuestdbHelper.getBoolean(resultSet, "designated")));
                column.setUpsertKey(Boolean.TRUE.equals(ShellQuestdbHelper.getBoolean(resultSet, "upsertKey")));
                columns.add((T) column);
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

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        return List.of();
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        throw this.unsupported("named index definition");
    }

    @Override
    public String showCreateIndex(DBIndex index) {
        throw this.unsupported("named index");
    }

    @Override
    public void dropIndex(DBIndex index) {
        throw this.unsupported("named index");
    }

    @Override
    public void dropIndexIfExists(DBIndex object) {
        throw this.unsupported("named index");
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        throw this.unsupported("named index");
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        throw this.unsupported("TRIGGER");
    }

    @Override
    public void dropTriggerIfExists(DBTrigger trigger) {
        throw this.unsupported("TRIGGER");
    }

    @Override
    public void executeTriggerSql(String database, String schema, List<String> sqlList) {
        throw this.unsupported("TRIGGER");
    }

    @Override
    public void createType(DBType type) {
        throw this.unsupported("TYPE");
    }

    @Override
    public void alertType(DBType type) {
        throw this.unsupported("TYPE");
    }

    @Override
    public void renameType(DBRenameParam param) {
        throw this.unsupported("TYPE");
    }

    @Override
    public void cloneType(DBCloneParam param) {
        throw this.unsupported("TYPE");
    }

    @Override
    public void dropType(DBType type) {
        throw this.unsupported("TYPE");
    }

    @Override
    public void dropTypeIfExists(DBType object) {
        throw this.unsupported("TYPE");
    }

    @Override
    public void executeTypeSql(String database, String schema, List<String> sqlList) {
        throw this.unsupported("TYPE");
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        throw this.unsupported("SEQUENCE");
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        throw this.unsupported("SEQUENCE");
    }

    @Override
    public void renameSequence(DBRenameParam param) {
        throw this.unsupported("SEQUENCE");
    }

    @Override
    public void cloneSequence(DBCloneParam param) {
        throw this.unsupported("SEQUENCE");
    }

    @Override
    public void dropSequence(DBSequence sequence) throws SQLException {
        throw this.unsupported("SEQUENCE");
    }

    @Override
    public void dropSequenceIfExists(DBSequence object) throws SQLException {
        throw this.unsupported("SEQUENCE");
    }

    @Override
    public void restartSequence(DBSequenceRestartParam param) {
        throw this.unsupported("SEQUENCE");
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        throw this.unsupported("FUNCTION");
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        throw this.unsupported("PROCEDURE");
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        throw this.unsupported("FUNCTION");
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        throw this.unsupported("PROCEDURE");
    }

    @Override
    public void renameFunction(DBRenameParam param) {
        throw this.unsupported("FUNCTION");
    }

    @Override
    public void renameProcedure(DBRenameParam param) {
        throw this.unsupported("PROCEDURE");
    }

    @Override
    public void cloneFunction(DBRenameParam param) {
        throw this.unsupported("FUNCTION");
    }

    @Override
    public void cloneProcedure(DBRenameParam param) {
        throw this.unsupported("PROCEDURE");
    }

    @Override
    public void dropFunction(DBFunction function) throws Exception {
        throw this.unsupported("FUNCTION");
    }

    @Override
    public void dropFunctionIfExists(DBFunction object) throws Exception {
        throw this.unsupported("FUNCTION");
    }

    @Override
    public void dropProcedure(DBProcedure procedure) throws Exception {
        throw this.unsupported("PROCEDURE");
    }

    @Override
    public void dropProcedureIfExists(DBProcedure object) throws Exception {
        throw this.unsupported("PROCEDURE");
    }

    // ===== 记录 =====

    /**
     * 记录字段值条目
     *
     * @param column 字段名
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
     * 构造过滤条件 SQL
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
            builder.append(this.quote(filter.columnName())).append(' ').append(condition);
            nextJoin = filter.getJoinSymbol();
        }
        return builder.toString();
    }

    /**
     * 读取一条记录
     *
     * @param resultSet 结果集
     * @param columns   字段列表
     * @param readonly  是否只读
     * @return 记录
     * @throws Exception 异常
     */
    private QuestdbRecord readRecord(ResultSet resultSet, List<DBColumn> columns, boolean readonly) throws Exception {
        QuestdbRecord record = new QuestdbRecord(new DBColumns<>(columns), readonly);
        for (DBColumn column : columns) {
            Object value;
            try {
                value = resultSet.getObject(column.getName());
            } catch (Exception ex) {
                Integer position = column.getPosition();
                value = position != null && position >= 1 ? resultSet.getObject(position) : null;
            }
            Object standardized = ShellQuestdbDataUtil.valueStandardization(value);
            if (standardized instanceof Timestamp timestamp
                    && ShellQuestdbColumnUtil.isDateTimeType(column.getType())) {
                // QuestDB 的 TIMESTAMP 为 UTC 时间，pgjdbc 以无时区的原始字段返回；
                // 按 UTC 字段还原为真实时刻，避免记录页回读后按原值条件更新时带本地时区偏移而匹配不到行
                standardized = Timestamp.from(timestamp.toLocalDateTime().toInstant(ZoneOffset.UTC));
            }
            record.putValue(column, standardized);
        }
        return record;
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

    @Override
    public List<QuestdbRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        List<DBColumn> columns = this.columnsOf(param);
        List<QuestdbRecord> records = new ArrayList<>();
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName()));
        try {
            String filter = this.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            long start = param.hasPageControl() ? Math.max(0L, param.getStart() == null ? 0L : param.getStart()) : 0L;
            long limit = param.hasPageControl() && param.getLimit() != null ? param.getLimit() : -1L;
            if (limit >= 0) {
                // QuestDB 的 LIMIT a, b 表示 [a, b) 的半开区间
                builder.append(" LIMIT ").append(start).append(", ").append(start + limit);
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                while (resultSet.next()) {
                    records.add(this.readRecord(resultSet, columns, param.isReadonly()));
                }
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public QuestdbRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        List<DBColumn> columns = this.columnsOf(param);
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
            builder.append(" LIMIT 1");
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (useKey && keyValue != null) {
                    this.bindValue(statement, 1, null, keyValue);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return null;
                    }
                    return this.readRecord(resultSet, columns, param.isReadonly());
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> param) {
        StringBuilder builder = new StringBuilder("SELECT COUNT() FROM ")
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
                Long count = ShellQuestdbHelper.firstLong(resultSet);
                return count == null ? 0L : count;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        List<ColumnValue> values = this.recordValues(param.getRecord());
        if (values.isEmpty()) {
            throw new ShellException("QuestDB record insert requires at least one column");
        }
        this.fillDesignatedTimestamp(param.getDbName(), param.getSchema(), param.getTableName(),
                param.getRecord(), values);
        try {
            String table = this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
            String columns = values.stream().map(item -> this.quote(item.name()))
                    .reduce((a, b) -> a + ", " + b).orElse("");
            String placeholders = String.join(", ", Collections.nCopies(values.size(), "?"));
            String sql = "INSERT INTO " + table + " (" + columns + ") VALUES (" + placeholders + ")";
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (ColumnValue value : values) {
                    this.bindValue(statement, index++, value.column(), value.value());
                }
                return statement.executeUpdate();
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 补齐指定时间戳列。
     * <p>
     * QuestDB 要求指定时间戳列在写入时必须非空，记录页新增行未填该列时默认使用当前时间。
     *
     * @param dbName     库名
     * @param schema     模式名
     * @param tableName  表名
     * @param recordData 记录数据
     * @param values     字段值列表
     */
    private void fillDesignatedTimestamp(String dbName, String schema, String tableName,
                                         DBRecordData recordData, List<ColumnValue> values) {
        String designated = null;
        if (recordData != null) {
            for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
                if (entry.getKey() instanceof QuestdbColumn column && column.isDesignated()) {
                    designated = column.getName();
                    break;
                }
            }
        }
        if (StringUtil.isBlank(designated)) {
            DBTableSelectParam selectParam = new DBTableSelectParam(dbName, schema);
            selectParam.setTableName(tableName);
            DBTable catalog = this.selectTable(selectParam);
            if (catalog instanceof QuestdbTable table) {
                designated = table.getDesignatedTimestamp();
            }
        }
        if (StringUtil.isBlank(designated)) {
            return;
        }
        for (int i = 0; i < values.size(); i++) {
            ColumnValue value = values.get(i);
            if (value.name().equalsIgnoreCase(designated)) {
                if (value.value() == null) {
                    values.set(i, new ColumnValue(value.column(), value.name(), new Timestamp(System.currentTimeMillis())));
                }
                return;
            }
        }
        values.add(new ColumnValue(null, designated, new Timestamp(System.currentTimeMillis())));
    }

    /**
     * 绑定 JDBC 参数值。
     * <p>
     * 记录页时间控件返回 java.util.Date，数字控件返回 BigInteger/BigDecimal，
     * PG 驱动无法用 setObject 推断其 SQL 类型（QuestDB 会报 DECIMAL 无法转换为 LONG 等错误），
     * 因此按字段类型转换为对应的 JDBC 类型后再绑定。
     *
     * @param statement 语句
     * @param index     参数下标
     * @param column    字段（可为空）
     * @param value     值
     * @throws SQLException 异常
     */
    private void bindValue(PreparedStatement statement, int index, DBColumn column, Object value) throws SQLException {
        Object normalized = ShellQuestdbDataUtil.valueStandardization(value);
        if (normalized instanceof CharSequence text && StringUtil.isBlank(text.toString())
                && column != null && !ShellQuestdbColumnUtil.isTextType(column.getType())) {
            // 非文本列（数值/时间/布尔/UUID/LONG256/IPV4/BINARY 等）空白输入按 NULL 处理，
            // 避免 PG 驱动把空串作为 STRING 绑定后触发 inconvertible types 或 invalid IPv4 format
            normalized = null;
        }
        if (normalized == null) {
            statement.setObject(index, null);
            return;
        }
        if (this.bindTemporal(statement, index, normalized)) {
            return;
        }
        String type = column == null ? null : ShellQuestdbColumnUtil.normalizeType(column.getType());
        if (type != null && normalized instanceof Number number) {
            switch (type) {
                case "BYTE" -> {
                    statement.setByte(index, number.byteValue());
                    return;
                }
                case "SHORT" -> {
                    statement.setShort(index, number.shortValue());
                    return;
                }
                case "INT" -> {
                    statement.setInt(index, number.intValue());
                    return;
                }
                case "LONG" -> {
                    statement.setLong(index, number.longValue());
                    return;
                }
                case "FLOAT" -> {
                    statement.setFloat(index, number.floatValue());
                    return;
                }
                case "DOUBLE" -> {
                    statement.setDouble(index, number.doubleValue());
                    return;
                }
                case "DECIMAL", "NUMERIC" -> {
                    statement.setBigDecimal(index, number instanceof BigDecimal decimal
                            ? decimal : new BigDecimal(number.toString()));
                    return;
                }
                default -> {
                }
            }
        }
        if (type != null && "BOOLEAN".equals(type) && normalized instanceof Boolean bool) {
            statement.setBoolean(index, bool);
            return;
        }
        statement.setObject(index, normalized);
    }

    /**
     * 绑定时间类型参数。
     *
     * @param statement  语句
     * @param index      参数下标
     * @param normalized 标准化后的值
     * @return 是否为时间值
     * @throws SQLException 异常
     */
    private boolean bindTemporal(PreparedStatement statement, int index, Object normalized) throws SQLException {
        if (normalized instanceof Timestamp timestamp) {
            statement.setObject(index, timestamp);
        } else if (normalized instanceof Date date) {
            statement.setTimestamp(index, new Timestamp(date.getTime()));
        } else if (normalized instanceof LocalDateTime dateTime) {
            statement.setTimestamp(index, Timestamp.valueOf(dateTime));
        } else if (normalized instanceof LocalDate date) {
            statement.setTimestamp(index, Timestamp.valueOf(date.atStartOfDay()));
        } else if (normalized instanceof OffsetDateTime dateTime) {
            statement.setTimestamp(index, Timestamp.from(dateTime.toInstant()));
        } else if (normalized instanceof ZonedDateTime dateTime) {
            statement.setTimestamp(index, Timestamp.from(dateTime.toInstant()));
        } else if (normalized instanceof Instant instant) {
            statement.setTimestamp(index, Timestamp.from(instant));
        } else {
            return false;
        }
        return true;
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        this.checkWritable();
        if (param == null || CollectionUtil.isEmpty(param.getUpdateRecord())) {
            return 0;
        }
        List<ColumnValue> values = this.recordValues(param.getUpdateRecord());
        // QuestDB 不支持更新 LONG256 字段（包括更新为 NULL），即使界面已只读也在此兜底剔除
        values.removeIf(item -> item.column() != null
                && ShellQuestdbColumnUtil.isLong256Type(item.column().getType()));
        if (values.isEmpty()) {
            return 0;
        }
        List<ColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new ColumnValue(null, param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("QuestDB update condition is empty");
        }
        try {
            String table = this.tableQualified(param.getDbName(), param.getSchema(), param.getTableName());
            StringBuilder builder = new StringBuilder("UPDATE ").append(table).append(" SET ");
            builder.append(values.stream().map(item -> {
                        // QuestDB 对 BYTE 列直接赋值参数会报 INT/SHORT -> BYTE 不可转换，需显式 CAST
                        String placeholder = item.column() != null
                                && "BYTE".equals(ShellQuestdbColumnUtil.normalizeType(item.column().getType()))
                                ? "CAST(? AS BYTE)" : "?";
                        return this.quote(item.name()) + " = " + placeholder;
                    })
                    .reduce((a, b) -> a + ", " + b).orElse(""));
            builder.append(" WHERE ")
                    .append(conditions.stream().map(item -> this.quote(item.name())
                                    + (item.value() == null ? " IS NULL" : " = ?"))
                            .reduce((a, b) -> a + " AND " + b).orElse(""));
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), param.getSchema());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (ColumnValue value : values) {
                    this.bindValue(statement, index++, value.column(), value.value());
                }
                for (ColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        this.bindValue(statement, index++, condition.column(), condition.value());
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
        throw this.unsupported("row-level DELETE");
    }

    // ===== SQL 执行 =====

    @Override
    public ShellQuestdbExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellQuestdbExecuteResult> results =
                (DBQueryResults<ShellQuestdbExecuteResult>) this.executeSql(dbName, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        List<ShellQuestdbExecuteResult> list = results.getResults();
        return list == null || list.isEmpty() ? null : list.getLast();
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        if (this.isReadonly()) {
            for (String item : sqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.QUESTDB)) {
                    DBQueryResults<ShellQuestdbExecuteResult> readonlyResults = new DBQueryResults<>();
                    readonlyResults.setErrMsg("QuestDB connection is read-only: " + item.trim());
                    return readonlyResults;
                }
            }
        }
        this.printSql(sql);
        DBQueryResults<ShellQuestdbExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean oldAutoCommit = true;
        boolean transactional = true;
        boolean failed = false;
        String failedSql = null;
        try {
            connection = this.connection(database, schema);
            oldAutoCommit = connection.getAutoCommit();
            transactional = oldAutoCommit && sqlList.stream().noneMatch(ShellQuestdbClient::isTransactionControl);
            if (transactional) {
                transactional = this.beginTransaction(connection);
            }
            statement = connection.createStatement();
            for (String item : sqlList) {
                failedSql = item;
                ShellQuestdbExecuteResult result = new ShellQuestdbExecuteResult();
                result.setContent(item);
                long startTime = System.nanoTime();
                try {
                    boolean hasResult = statement.execute(item);
                    if (hasResult) {
                        try (ResultSet resultSet = statement.getResultSet()) {
                            result.parseResult(resultSet, connection, this.isReadonly());
                            result.setFullColumn(new DBBaseSqlParser(item, this.getDialect()).isFullColumn(item));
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
                    // 回滚失败不覆盖原始 SQL 错误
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
     * 尝试开启事务；驱动不支持事务控制时按自动提交继续执行。
     *
     * @param connection 连接
     * @return 是否成功开启事务
     */
    private boolean beginTransaction(Connection connection) throws SQLException {
        try {
            connection.setAutoCommit(false);
            return true;
        } catch (SQLException ex) {
            JulLog.debug("QuestDB does not support transactions: {}", ex.getMessage());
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

    /**
     * 恢复连接的自动提交状态
     *
     * @param connection 连接
     * @param autoCommit 自动提交
     */
    public void restoreAutoCommit(Connection connection, boolean autoCommit) {
        if (connection == null) {
            return;
        }
        try {
            if (connection.getAutoCommit() != autoCommit) {
                connection.setAutoCommit(autoCommit);
            }
        } catch (Exception ex) {
            JulLog.debug("Restore QuestDB auto commit failed: {}", ex.getMessage());
        }
    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.executeSql(database, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    @Override
    public DBQueryResults<ShellQuestdbExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellQuestdbExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String trimmed = statement.trim();
            String upper = trimmed.toUpperCase(Locale.ROOT);
            String explain = upper.startsWith("EXPLAIN") ? trimmed : "EXPLAIN " + trimmed;
            DBQueryResults<ShellQuestdbExecuteResult> one =
                    (DBQueryResults<ShellQuestdbExecuteResult>) this.executeSql(dbName, schema, explain);
            if (one.getResults() != null) {
                for (ShellQuestdbExecuteResult result : one.getResults()) {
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
        Connection connection = null;
        Statement statement = null;
        boolean oldAutoCommit = true;
        try {
            connection = this.connection(database, schema);
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                statement.addBatch(sql);
            }
            statement.executeBatch();
            connection.commit();
        } catch (Exception ex) {
            if (connection != null) {
                try {
                    connection.rollback();
                } catch (Exception ignored) {
                }
            }
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
            this.restoreAutoCommit(connection, oldAutoCommit);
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
        Connection connection = null;
        Statement statement = null;
        boolean oldAutoCommit = true;
        int count = 0;
        try {
            connection = newConnection ? this.newConnection(database, schema) : this.connection(database, schema);
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                statement.addBatch(sql);
            }
            int[] results = statement.executeBatch();
            for (int result : results) {
                if (result > 0) {
                    count += result;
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
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
            this.restoreAutoCommit(connection, oldAutoCommit);
            if (newConnection) {
                IOUtil.close(connection);
            }
        }
    }

    // ===== 版本与能力 =====

    @Override
    public String selectClientCharacter() {
        return "UTF-8";
    }

    @Override
    public String selectProduct() {
        try {
            String product = this.connection().getMetaData().getDatabaseProductName();
            if (StringUtil.isNotBlank(product)) {
                return product.trim();
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to read QuestDB product name", ex);
        }
        return "QuestDB";
    }

    @Override
    public String selectVersion() {
        try (Statement statement = this.connection().createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT version()")) {
            String value = ShellQuestdbHelper.firstString(resultSet);
            if (StringUtil.isNotBlank(value)) {
                return value.trim();
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to read QuestDB version", ex);
        }
        try {
            return this.connection().getMetaData().getDatabaseProductVersion();
        } catch (Exception ex) {
            return "";
        }
    }

    /**
     * 检查可写性
     */
    protected void checkWritable() {
        if (this.isReadonly()) {
            throw new ShellException("QuestDB connection is read-only");
        }
    }

    /**
     * 构造不支持操作的异常
     *
     * @param operation 操作名称
     * @return 异常
     */
    protected ShellException unsupported(String operation) {
        return new ShellException("QuestDB does not support " + operation);
    }
}
