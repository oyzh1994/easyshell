package cn.oyzh.easyshell.db2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.type.ShellTypeHelper;
import cn.oyzh.easyshell.db2.object.Db2Check;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Database;
import cn.oyzh.easyshell.db2.object.Db2ForeignKey;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.generator.function.Db2FunctionAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.function.Db2FunctionCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.procedure.Db2ProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.procedure.Db2ProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.sequence.Db2SequenceAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.sequence.Db2SequenceCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.table.Db2TableCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.view.Db2ViewAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.view.Db2ViewCreateSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.db2.object.Db2TypeDefinition;
import cn.oyzh.easyshell.db2.object.Db2CreateViewParam;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.easyshell.query.db2.ShellDb2ExplainResult;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ComplexValueUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
import cn.oyzh.easyshell.util.driver.ShellDriverReflectionUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.object.DBObjects;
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
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.sql.DBDb2Pagination;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.util.DBDataUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * Db2数据库客户端封装，提供数据库连接、表/视图/函数/过程/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2Client implements ShellBaseClient, DBClient {

    /**
     * DB2 LUW 的序列取下一值写法：NEXT VALUE FOR schema.seq
     */
    private static final Pattern DB2_NEXT_VALUE_FOR = Pattern.compile(
            "NEXT\\s+VALUE\\s+FOR\\s+"
                    + "((?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)"
                    + "(?:\\s*\\.\\s*(?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*))*)",
            Pattern.CASE_INSENSITIVE);

    /**
     * Oracle 风格的 schema.seq.NEXTVAL，用于兼容导入的历史脚本
     */
    private static final Pattern SEQUENCE_NEXTVAL = Pattern.compile(
            "((?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)(?:\\s*\\.\\s*(?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*))*"
                    + ")\\s*\\.\\s*NEXTVAL",
            Pattern.CASE_INSENSITIVE);

    /**
     * ssh端口转发器
     */
    private SSHJumpForwarder jumpForwarder;

    /**
     * db信息
     */
    protected ShellConnect shellConnect;

    /**
     * 数据库连接管理器
     */
    protected DBConnManager connManager;

    /**
     * 本客户端执行过 ALTER SEQUENCE ... RESTART WITH 后记住的当前值。
     *
     * <p>DB2 LUW 的 SYSCAT.SEQUENCES.START 是建序列时的起始值，RESTART WITH 不会更新它；
     * SYSIBM.SYSSEQUENCES.LASTASSIGNEDVAL 在序列首次 NEXT VALUE 前也为空，目录里没有
     * 任何列能立即反映 RESTART 后的当前值。设计页保存后需要马上回显刚设置的当前值，
     * 因此这里按会话记住本客户端写入过的值（key = scope + "." + sequenceName）。
     * 外部会话改动序列时本缓存不会感知，此时仍回退到目录的 START 值。</p>
     */
    private final Map<String, BigInteger> sequenceRestartValues = new ConcurrentHashMap<>();

    // ===== 连接与属性 =====

    /**
     * 构造Db2客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellDb2Client(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.DB2;
    }

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellDb2ConnManager();
        }
        return this.connManager;
    }

    /**
     * 属性列表
     */
    private Map<String, Object> properties;

    @Override
    public Map<String, Object> getProperties() {
        if (this.properties == null) {
            this.properties = new HashMap<>();
        }
        return this.properties;
    }

    /**
     * 连接状态
     */
    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    /**
     * 当前状态监听器
     */
    private final ChangeListener<ShellConnState> stateListener = (state1, state2, state3) -> ShellBaseClient.super.onStateChanged(state3);

    @Override
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    @Override
    public List<String> tableSpaces() {
        try {
            List<String> engines = new ArrayList<>();
            String sql = "SELECT TBSPACE AS TABLESPACE_NAME FROM SYSCAT.TABLESPACES ORDER BY TBSPACE";
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                engines.add(StringUtil.trim(resultSet.getString(1)));
            }
            IOUtil.close(statement);
            return engines;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void close() {
        try {
            IOUtil.close(this.connManager);
            IOUtil.close(this.jumpForwarder);
            this.state.set(ShellConnState.CLOSED);
            this.removeStateListener(this.stateListener);
            this.connManager = null;
            this.jumpForwarder = null;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("Db2 client close error.", ex);
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    /**
     * 初始化客户端
     */
    protected void initClient() {
        String host = this.initHost();
        // 连接地址
        int separator = host.lastIndexOf(':');
        String ip = host.substring(0, separator);
        int port = Integer.parseInt(host.substring(separator + 1));
        // 连接配置
        DBConnConfig connConfig = new DBConnConfig();
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "DB2");
        connConfig.setHost(ip);
        connConfig.setPort(port);
        connConfig.setDatabase(this.shellConnect.getDatabase());
        connConfig.setUser(this.shellConnect.getUser());
        connConfig.setPassword(this.shellConnect.getPassword());
        connConfig.setUseSSL(this.shellConnect.isSSLMode());
        // 环境参数
        connConfig.setEnv(this.shellConnect.getEnvironment());
        // 代理处理
        if (this.shellConnect.isEnableProxy()) {
            ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
            connConfig.setProxyHost(proxyConfig.getHost());
            connConfig.setProxyPort(proxyConfig.getPort());
            connConfig.setProxyType(proxyConfig.getProtocol());
            if (proxyConfig.isPasswordAuth()) {
                connConfig.setProxyUser(proxyConfig.getUser());
                connConfig.setProxyPassword(proxyConfig.getPassword());
            }
        }
        this.getConnManager().setConfig(connConfig);
    }

    /**
     * 初始化连接主机地址
     *
     * @return 主机地址
     */
    private String initHost() {
        // 连接地址
        String host;
        // 初始化跳板转发
        if (this.shellConnect.isEnableJump()) {
            if (this.jumpForwarder == null) {
                this.jumpForwarder = new SSHJumpForwarder();
            }
            // 初始化跳板配置
            List<ShellJumpConfig> jumpConfigs = this.shellConnect.getEnableJumpConfigs();
            // 转换为目标连接
            SSHConnect target = new SSHConnect();
            target.setHost(this.shellConnect.hostIp());
            target.setPort(this.shellConnect.hostPort());
            // 执行连接
            int localPort = this.jumpForwarder.forward(jumpConfigs, target);
            // 连接信息
            host = "127.0.0.1:" + localPort;
        } else {// 直连
            if (this.jumpForwarder != null) {
                IOUtil.close(this.jumpForwarder);
                this.jumpForwarder = null;
            }
            // 连接信息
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
            if (connection == null) {
                return false;
            }
            return !connection.isClosed() && connection.isValid(Math.max(1, this.getConnManager().getConnectTimeout()));
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

    @Override
    public void start(int timeout) throws Throwable {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        // 初始化客户端
        this.initClient();
        // 连接超时
        this.getConnManager().setConnectTimeout(Math.max(1, timeout / 1000));
        try {
            // 开始连接时间
            final AtomicLong starTime = new AtomicLong();
            // 开始连接时间
            starTime.set(System.currentTimeMillis());
            // 更新连接状态
            this.state.set(ShellConnState.CONNECTING);
            // 连接成功前阻塞线程
            if (this.connection().isValid(Math.max(1, timeout / 1000))) {
                // 更新连接状态
                this.state.set(ShellConnState.CONNECTED);
                // 添加到状态监听器队列
                ShellClientChecker.push(this);
            } else {// 连接未成功则关闭
                this.close();
                if (this.state.get() == ShellConnState.FAILED) {
                    this.state.set(null);
                } else {
                    this.state.set(ShellConnState.FAILED);
                }
            }
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            if (ex.getCause() != null) {
                ex = ex.getCause();
            }
            JulLog.warn("Db2 client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<Db2Database> selectDatabases() {
        List<Db2Database> list = new ArrayList<>();
        try {
            String name = this.currentDatabase();
            if (StringUtil.isNotBlank(name)) {
                list.add(this.database(name));
            }
            DBName.sortItems(list);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return list;
    }

    /**
     * 获取当前连接所在的库名称
     * <p>
     * 优先从数据库读取 CURRENT SERVER，读取失败时回退到连接配置中的库名称。
     *
     * @return 库名称
     */
    public String currentDatabase() {
        String name = null;
        try {
            String sql = "SELECT CURRENT SERVER FROM SYSIBM.SYSDUMMY1";
            this.printSql(sql);
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                if (resultSet.next()) {
                    name = resultSet.getString(1);
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        if (StringUtil.isBlank(name)) {
            DBConnConfig config = this.getConnManager().getConfig();
            name = config == null ? null : config.getDatabase();
            // 允许直接粘贴完整URL，此时取URL中最后一个路径段作为库名称
            if (name != null && name.regionMatches(true, 0, "jdbc:db2:", 0, 9)) {
                name = name.substring(name.lastIndexOf('/') + 1);
            }
        }
        return name;
    }

    @Override
    public List<Db2Schema> selectSchemas(String database) {
        try {
            Statement statement = this.connection(null, database).createStatement();
            List<Db2Schema> list = new ArrayList<>();
            // 全量返回，包含 SYSIBM/SYSCAT/SYSFUN 等系统模式与用户模式，
            // 与 Oracle 直接列出 ALL_USERS 的做法保持一致，不隐藏任何默认模式
            // 原实现曾按 SYS 前缀排除系统模式
            String sql = "SELECT SCHEMANAME AS SCHEMA_NAME FROM SYSCAT.SCHEMATA ORDER BY SCHEMANAME";
            this.printSql(sql);
            ResultSet resultSet = statement.executeQuery(sql);
            while (resultSet.next()) {
                Db2Schema schema = new Db2Schema();
                String name = resultSet.getString(1);
                schema.setName(name);
                list.add(schema);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public Db2Database database(String name) {
        Db2Database database = new Db2Database();
        database.setName(name);
        database.initStatus();
        // 记录原始快照，便于修改时做增量对比
        database.commitCurrentData();
        return database;
    }

    @Override
    public Db2Schema schema(String dbName,String schema) {
        try {
            Db2Schema dbSchema = new Db2Schema();
            dbSchema.setName(schema);
            dbSchema.setDbName(dbName);
            return dbSchema;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existDatabase(String name) {
        return StringUtil.isNotBlank(name) && StringUtil.equalsIgnoreCase(name, this.currentDatabase());
    }

    @Override
    public DBDatabase newDatabase() {
        return new Db2Database();
    }

    @Override
    public DBSchema newSchema() {
        return new Db2Schema();
    }

    @Override
    public boolean supportDatabaseComment() {
        return true;
    }

    @Override
    public boolean supportSchemaPassword() {
        return true;
    }

    @Override
    public void createDatabase(DBDatabase database) {
        throw new ShellException("DB2 does not support creating databases via a database connection; use the CREATE DATABASE command on the server");
    }

    @Override
    public void createSchema(DBSchema schema) {
        Connection connection = null;
        boolean autoCommit = true;
        try {
            // DB2的Schema与数据库用户解耦，密码字段不参与建Schema；认证由连接用户完成
            String sql = "CREATE SCHEMA " + DBUtil.wrap(schema.getName(), this.getDialect());
            this.printSql(sql);
            connection = this.connection();
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }
            connection.commit();
            connection.setAutoCommit(autoCommit);
        } catch (Exception ex) {
            this.rollbackQuietly(connection);
            this.restoreAutoCommitQuietly(connection, autoCommit);
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        throw new ShellException("DB2 does not support altering database properties via a database connection; use the command line on the server");
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        try {
            // DB2 LUW不支持Oracle风格的ALTER USER/重命名Schema，
            // Schema认证由数据库用户负责，这里只记录明确的不支持状态。
            JulLog.warn("DB2 does not support altering schema [{}] directly.", schema.getName());
            return false;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("DB2 does not support dropping databases via a database connection; use the DROP DATABASE command on the server");
    }

    /**
     * 关闭指定库的连接
     * <p>
     * DB2 一个连接只对应一个库，关闭库节点时只需要释放按库名缓存的连接，不影响当前会话。
     *
     * @param name 库名称
     */
    public void closeDatabase(String name) {
        if (this.connManager != null) {
            this.connManager.removeConnections(name);
        }
    }

    @Override
    public boolean dropSchema(String dbName, String schema) {
        Connection connection = null;
        boolean autoCommit = true;
        try {
            // DB2 的 DROP SCHEMA 仅支持 RESTRICT（实测 CASCADE 报 SQLCODE=-104），
            // 因此必须先清空模式内对象，否则含对象的模式报 SQLCODE=-478。
            this.clearSchemaForDrop(schema);
            String sql = "DROP SCHEMA " + DBUtil.wrap(schema, this.getDialect()) + " RESTRICT";
            this.printSql(sql);
            connection = this.connection();
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(sql);
            }
            connection.commit();
            connection.setAutoCommit(autoCommit);
            return true;
        } catch (Exception ex) {
            this.rollbackQuietly(connection);
            this.restoreAutoCommitQuietly(connection, autoCommit);
            throw new ShellException(ex);
        }
    }

    /**
     * 删除模式内的全部对象，使 DROP SCHEMA ... RESTRICT 可以成功。
     * <p>
     * DB2 的 DROP SCHEMA 不支持 CASCADE（实测 SQLCODE=-104），必须先清空模式。
     * 按依赖顺序删除：函数/过程 → 触发器 → 视图/别名/变量 → 表（含 EXPLAIN 生成的 ADVISE_*）→ 序列 → 类型。
     * 索引随表删除。单个对象删除失败不中断，交由最终 DROP SCHEMA 报错暴露真正残留。
     *
     * @param schema 模式名称
     */
    private void clearSchemaForDrop(String schema) {
        String quoted = DBUtil.wrap(schema, this.getDialect());
        // { 查询SQL, 删除语句模板 }，顺序即依赖删除顺序
        String[][] objects = {
                {"SELECT SPECIFICNAME, ROUTINETYPE FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = ?",
                        "DROP_SPECIFIC_ROUTINE"},
                {"SELECT TRIGNAME FROM SYSCAT.TRIGGERS WHERE TRIGSCHEMA = ?",
                        "DROP TRIGGER " + quoted + "."},
                {"SELECT VIEWNAME FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ?",
                        "DROP VIEW " + quoted + "."},
                {"SELECT TABNAME FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TYPE = 'A'",
                        "DROP ALIAS " + quoted + "."},
                {"SELECT VARNAME FROM SYSCAT.VARIABLES WHERE VARSCHEMA = ?",
                        "DROP VARIABLE " + quoted + "."},
                {"SELECT TABNAME FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TYPE = 'T'",
                        "DROP TABLE " + quoted + "."},
                {"SELECT SEQNAME FROM SYSCAT.SEQUENCES WHERE SEQSCHEMA = ?",
                        "DROP SEQUENCE " + quoted + "."},
                {"SELECT TYPENAME FROM SYSCAT.DATATYPES WHERE TYPESCHEMA = ? AND OWNERTYPE = 'U'",
                        "DROP TYPE " + quoted + "."}
        };
        for (String[] entry : objects) {
            String query = entry[0];
            String dropPrefix = entry[1];
            List<String> names = new ArrayList<>();
            try (PreparedStatement statement = this.connection(null, schema).prepareStatement(query)) {
                statement.setString(1, schema);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        String name = rs.getString(1);
                        if ("DROP_SPECIFIC_ROUTINE".equals(dropPrefix)) {
                            // 例程用 SPECIFIC NAME + 类型定位，避免同名重载歧义
                            String type = "P".equals(rs.getString(2)) ? "PROCEDURE" : "FUNCTION";
                            names.add("SPECIFIC " + type + " " + DBUtil.wrap(name, this.getDialect()));
                        } else {
                            names.add(DBUtil.wrap(name, this.getDialect()));
                        }
                    }
                }
            } catch (Exception ex) {
                JulLog.warn("query schema objects error on drop schema " + schema, ex);
                continue;
            }
            for (String name : names) {
                try (Statement statement = this.connection(null, schema).createStatement()) {
                    if ("DROP_SPECIFIC_ROUTINE".equals(dropPrefix)) {
                        statement.executeUpdate("DROP " + name);
                    } else {
                        statement.executeUpdate(dropPrefix + name);
                    }
                } catch (Exception ex) {
                    JulLog.warn("drop schema object " + name + " error", ex);
                }
            }
        }
    }

    /**
     * 生成兼容Db2 11g的用户密码标识符。
     *
     * @param password 密码
     */
    private static String db2Password(String password) {
        if (StringUtil.isBlank(password)) {
            throw new IllegalArgumentException("Db2 user password must not be blank");
        }
        String value = password.trim();
        if (value.length() > 30 || value.contains("\"")) {
            throw new IllegalArgumentException("Db2 user password must be 1-30 characters without a double quote");
        }
        return "\"" + value + "\"";
    }

    /**
     * 创建 DB2 解释表（EXPLAIN_* 系列）。
     * <p>
     * DB2 的 EXPLAIN PLAN FOR 需要解释表存在，首次使用时通过
     * SYSPROC.SYSINSTALLOBJECTS 创建；已存在或权限不足时忽略异常。
     * <p>
     * SYSINSTALLOBJECTS 的签名是
     * {@code (toolname, action, tablespace, objectschema)}；
     * DB2 11.5 的 EXPLAIN PLAN FOR 默认读取 SYSTOOLS 下的解释表，
     * 因此这里显式指定 SYSTOOLS，避免建到当前模式后仍然找不到。
     *
     * @param connection 连接
     */
    private void installExplainTables(Connection connection) {
        try (CallableStatement statement = connection.prepareCall(
                "CALL SYSPROC.SYSINSTALLOBJECTS('EXPLAIN', 'C', "
                        + "CAST(NULL AS VARCHAR(128)), 'SYSTOOLS')")) {
            statement.execute();
        } catch (Exception ex) {
            // 解释表已存在（SYSTOOLS.OBJECT_METRICS 同名对象）或权限不足时忽略，
            // 由调用方的重试语句给出最终结论
            JulLog.debug("install db2 explain tables failed: {}", ex.getMessage());
        }
    }

    /**
     * 定位解释数据实际写入的解释表所在模式。
     * <p>
     * DB2 11.5 默认使用 SYSTOOLS 模式下的解释表，而通过 SYSINSTALLOBJECTS 建表也可能落在
     * 当前模式，二者并不总是同一个模式，因此按最新 EXPLAIN_TIME 判断本次解释数据落在哪里。
     *
     * @param connection 连接
     * @param statement  语句对象
     * @param schema     当前模式
     * @return 解释表所在模式
     */
    private String findExplainSchema(Connection connection, Statement statement, String schema) {
        // DB2 11.5 默认使用 SYSTOOLS 下的解释表，优先作为候选
        List<String> candidates = new ArrayList<>();
        candidates.add("SYSTOOLS");
        if (StringUtil.isNotBlank(schema) && !candidates.contains(schema)) {
            candidates.add(schema);
        }
        try {
            String currentSchema = connection.getSchema();
            if (StringUtil.isNotBlank(currentSchema) && !candidates.contains(currentSchema)) {
                candidates.add(currentSchema);
            }
        } catch (Exception ignored) {
            // 驱动不支持 getSchema 时忽略
        }
        String matched = null;
        Timestamp latest = null;
        for (String candidate : candidates) {
            String querySql = "SELECT MAX(EXPLAIN_TIME) AS T FROM "
                    + DBUtil.wrap(candidate, this.getDialect()) + ".EXPLAIN_INSTANCE";
            try (ResultSet resultSet = statement.executeQuery(querySql)) {
                if (!resultSet.next()) {
                    continue;
                }
                Timestamp time = resultSet.getTimestamp("T");
                if (time != null && (latest == null || time.after(latest))) {
                    latest = time;
                    matched = candidate;
                }
            } catch (SQLException ignored) {
                // 该模式下没有解释表
            }
        }
        return matched == null ? candidates.get(0) : matched;
    }

    // ===== 表 =====

    @Override
    public Db2Table selectTable(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String tableName = entry.getTableName();
        try {
            Db2Table table = new Db2Table();
            table.setSchema(schema);
            table.setName(tableName);
            Connection connection = this.connection(null, schema);
            String sql = """
                    SELECT
                        T.REMARKS AS "TABLE_COMMENT",
                        T.TBSPACE AS "TABLE_SPACE",
                        NULL AS "DLL"
                    FROM
                        SYSCAT.TABLES T
                    WHERE
                        T.TABSCHEMA = ?
                    AND
                        T.TABNAME = ?
                    AND
                        T.TYPE = 'T'
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String tableSpace = resultSet.getString("TABLE_SPACE");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                table.setComment(tableComment);
                table.setTableSpace(tableSpace);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (entry.isFull()) {
                table.setCreateDefinition(ShellDb2Helper.getTableDefinition(connection, schema, tableName));
            }
            // 对象不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            return table;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<Db2Table> selectTables(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String tableNameFilter = entry.getTableName();
        try {
            List<Db2Table> tables = new ArrayList<>();
            Connection connection = this.connection(null, schema);
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        T.TABNAME AS TABLE_NAME,
                        T.REMARKS AS "TABLE_COMMENT",
                        T.TBSPACE AS "TABLE_SPACE",
                        NULL AS "DLL"
                    FROM
                        SYSCAT.TABLES T
                    WHERE
                        T.TABSCHEMA = ?
                    AND
                        T.TYPE = 'T'
                    """);
            // 表名按参数可选收窄
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql.append(" AND T.TABNAME = ?");
            }
            this.printSql(sql.toString());
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(2, tableNameFilter);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                Db2Table table = new Db2Table();
                String tableName = resultSet.getString("TABLE_NAME");
                String tableSpace = resultSet.getString("TABLE_SPACE");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                table.setSchema(schema);
                table.setName(tableName);
                table.setComment(tableComment);
                table.setTableSpace(tableSpace);
                tables.add(table);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (entry.isFull()) {
                for (Db2Table table : tables) {
                    table.setCreateDefinition(ShellDb2Helper.getTableDefinition(
                            connection, schema, table.getName()));
                }
            }
            DBName.sortItems(tables);
            return tables;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        Connection connection = null;
        try {
            String schema = param.schema();
            connection = this.connection(null, schema);
            Statement statement = connection.createStatement();
            param.setIdentitySupported(this.supportsIdentity());
            List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, Db2TableCreateSqlGenerator.class);
            connection.setAutoCommit(false);
            for (String sqlStr : sqlList) {
                String executableSql = this.stripStatementTerminator(sqlStr);
                this.printSql(executableSql);
                statement.executeUpdate(executableSql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        Connection connection = null;
        try {
            param.setIdentitySupported(this.supportsIdentity());
            List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, Db2TableAlertSqlGenerator.class);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            String schema = param.getSchema();
            connection = this.connection(null, schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                this.executeDdl(statement, executableSql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    /**
     * 执行 DDL 语句。SYSPROC.ADMIN_CMD 会返回结果集，必须用 execute 而非 executeUpdate。
     *
     * @param statement 语句
     * @param sql       待执行 SQL
     * @throws SQLException 执行失败
     */
    private void executeDdl(Statement statement, String sql) throws SQLException {
        if (StringUtil.startWithIgnoreCase(sql, "CALL ")) {
            statement.execute(sql);
            try (ResultSet ignored = statement.getResultSet()) {
                // 同一 Statement 执行下一条语句前需关闭 ADMIN_CMD 返回的结果集。
            }
        } else {
            statement.executeUpdate(sql);
        }
    }

    @Override
    public void renameTable(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldTableName = entry.getName();
        String newTableName = entry.getNewName();
        schema = this.scopeOf(database, schema);
        Connection connection = null;
        try {
            String sql = "RENAME TABLE " + DBUtil.wrap(schema, oldTableName, this.getDialect())
                    + " TO " + DBUtil.wrap(newTableName, this.getDialect());
            connection = this.connection(database, schema);
            Statement statement = connection.createStatement();
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            if (this.isTableRenameDependencyError(ex)) {
                this.rollbackQuietly(connection);
                this.renameTableWithDependencies(schema, oldTableName, newTableName);
                return;
            }
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * DB2 不允许直接重命名仍被触发器、视图、外键或检查约束引用的表。
     * 依赖对象先暂存并删除，完成重命名后再按原定义恢复。
     *
     * @param schema 参数
     * @param oldTableName 旧表名称
     * @param newTableName new表名称
     */
    private void renameTableWithDependencies(String schema, String oldTableName,
                                             String newTableName) {
        Connection connection = null;
        boolean autoCommit = true;
        try {
            connection = this.connection(null, schema);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            List<Db2View> dependentViews = this.dependentViewsForRename(schema, oldTableName);
            List<Db2Trigger> dependentTriggers = this.dependentTriggersForRename(
                    schema, oldTableName, dependentViews);
            List<Db2OwnedForeignKey> outboundForeignKeys = this.ownedForeignKeys(schema, oldTableName);
            List<Db2OwnedForeignKey> inboundForeignKeys = this.inboundForeignKeys(schema, oldTableName);
            List<Db2Check> checks = this.selectChecks(new DBCheckSelectParam(null, schema, oldTableName));

            try (Statement statement = connection.createStatement()) {
                for (Db2Trigger trigger : dependentTriggers) {
                    this.executeRenameDdl(statement, "DROP TRIGGER "
                            + DBUtil.wrap(schema, trigger.getName(), this.getDialect()));
                }
                for (int i = dependentViews.size() - 1; i >= 0; i--) {
                    this.executeRenameDdl(statement, "DROP VIEW "
                            + DBUtil.wrap(schema, dependentViews.get(i).getName(), this.getDialect()));
                }
                Set<String> droppedForeignKeys = new HashSet<>();
                for (Db2OwnedForeignKey owned : this.combineForeignKeys(
                        outboundForeignKeys, inboundForeignKeys)) {
                    String key = owned.tableName().toUpperCase(java.util.Locale.ROOT)
                            + "." + owned.foreignKey().getName().toUpperCase(java.util.Locale.ROOT);
                    if (droppedForeignKeys.add(key)) {
                        this.executeRenameDdl(statement, "ALTER TABLE "
                                + DBUtil.wrap(schema, owned.tableName(), this.getDialect())
                                + " DROP CONSTRAINT "
                                + DBUtil.wrap(owned.foreignKey().getName(), this.getDialect()));
                    }
                }
                if (checks != null) {
                    for (Db2Check check : checks) {
                        this.executeRenameDdl(statement, "ALTER TABLE "
                                + DBUtil.wrap(schema, oldTableName, this.getDialect())
                                + " DROP CONSTRAINT "
                                + DBUtil.wrap(check.getName(), this.getDialect()));
                    }
                }

                this.executeRenameDdl(statement, "RENAME TABLE "
                        + DBUtil.wrap(schema, oldTableName, this.getDialect())
                        + " TO " + DBUtil.wrap(newTableName, this.getDialect()));

                if (checks != null) {
                    for (Db2Check check : checks) {
                        this.executeRenameDdl(statement, "ALTER TABLE "
                                + DBUtil.wrap(schema, newTableName, this.getDialect())
                                + " ADD CONSTRAINT " + DBUtil.wrap(check.getName(), this.getDialect())
                                + " CHECK (" + check.getClause() + ")");
                    }
                }
                for (Db2OwnedForeignKey owned : outboundForeignKeys) {
                    this.executeRenameDdl(statement, this.buildRenameForeignKeySql(
                            schema, newTableName, owned.foreignKey(),
                            owned.foreignKey().getReferencedTable()));
                }
                for (Db2OwnedForeignKey owned : inboundForeignKeys) {
                    this.executeRenameDdl(statement, this.buildRenameForeignKeySql(
                            schema, owned.tableName(), owned.foreignKey(), newTableName));
                }
                for (Db2View view : dependentViews) {
                    String definition = this.replaceRenameTableReference(
                            view.getCreateDefinition(), schema, oldTableName, newTableName);
                    this.executeRenameDdl(statement, definition);
                    if (StringUtil.isNotBlank(view.getComment())) {
                        this.executeRenameDdl(statement, "COMMENT ON TABLE "
                                + DBUtil.wrap(schema, view.getName(), this.getDialect())
                                + " IS " + DBUtil.wrapData(view.getComment(), this.getDialect()));
                    }
                }
                for (Db2Trigger trigger : dependentTriggers) {
                    String definition = StringUtil.isNotBlank(trigger.getCreateDefinition())
                            ? trigger.getCreateDefinition()
                            : ShellDb2Helper.buildTriggerDdl(schema, trigger.getName(),
                            trigger.getPolicy(), trigger.getTableName(), trigger.getDefinition());
                    definition = this.replaceRenameTableReference(
                            definition, schema, oldTableName, newTableName);
                    this.executeRenameDdl(statement, definition);
                }
            }
            connection.commit();
            connection.setAutoCommit(autoCommit);
        } catch (Exception ex) {
            this.rollbackQuietly(connection);
            this.restoreAutoCommitQuietly(connection, autoCommit);
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 判断是否表
     *
     * @param throwable 参数
     * @return 是否成立
     */
    private boolean isTableRenameDependencyError(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SQLException sqlException && sqlException.getErrorCode() == -750) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * dependentViewsForRename
     *
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @return 视图
     */
    private List<Db2View> dependentViewsForRename(String schema, String tableName) {
        List<Db2View> allViews = this.selectViews(null, schema);
        List<Db2View> result = new ArrayList<>();
        Set<String> dependencyNames = new HashSet<>();
        dependencyNames.add(tableName.toUpperCase(java.util.Locale.ROOT));
        boolean changed;
        do {
            changed = false;
            for (Db2View view : allViews) {
                if (result.contains(view) || dependencyNames.contains(
                        view.getName().toUpperCase(java.util.Locale.ROOT))) {
                    continue;
                }
                String definition = StringUtil.blankToDefault(view.getCreateDefinition(), "");
                boolean dependent = dependencyNames.stream().anyMatch(name ->
                        this.referencesRenameObject(definition, schema, view.getName(), name));
                if (dependent) {
                    result.add(view);
                    dependencyNames.add(view.getName().toUpperCase(java.util.Locale.ROOT));
                    changed = true;
                }
            }
        } while (changed);
        return result;
    }

    /**
     * dependentTriggersForRename
     *
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @param dependentViews 参数
     * @return 触发器
     */
    private List<Db2Trigger> dependentTriggersForRename(String schema, String tableName,
                                                        List<Db2View> dependentViews) {
        Set<String> names = new HashSet<>();
        names.add(tableName.toUpperCase(java.util.Locale.ROOT));
        dependentViews.forEach(view -> names.add(
                view.getName().toUpperCase(java.util.Locale.ROOT)));
        List<Db2Trigger> result = new ArrayList<>();
        for (Db2Trigger trigger : this.<Db2Trigger>selectTriggers(DBTriggerSelectParam.of(null, schema, null))) {
            String definition = StringUtil.blankToDefault(trigger.getCreateDefinition(), "");
            boolean dependent = names.contains(
                    StringUtil.blankToDefault(trigger.getTableName(), "")
                            .toUpperCase(java.util.Locale.ROOT))
                    || names.stream().anyMatch(name ->
                    this.referencesRenameObject(definition, schema, trigger.getTableName(), name));
            if (dependent) {
                result.add(trigger);
            }
        }
        return result;
    }

    /**
     * referencesRenameObject
     *
     * @param definition 定义对象
     * @param schema 模式名称，可为空
     * @param ignoredName 参数
     * @param objectName 对象名称
     * @return 是否成功
     */
    private boolean referencesRenameObject(String definition, String schema,
                                           String ignoredName, String objectName) {
        if (StringUtil.isBlank(definition)) {
            return false;
        }
        String qualified = DBUtil.wrap(schema, objectName, this.getDialect());
        if (definition.contains(qualified)) {
            return true;
        }
        if (StringUtil.equalsIgnoreCase(ignoredName, objectName)) {
            return false;
        }
        Pattern pattern = Pattern.compile(
                "(?is)(?<![A-Z0-9_$#])(?:"
                        + Pattern.quote(schema) + "\\s*\\.\\s*)?"
                        + Pattern.quote(objectName) + "(?![A-Z0-9_$#])");
        return pattern.matcher(definition).find();
    }

    /**
     * replaceRenameTableReference
     *
     * @param definition 定义对象
     * @param schema 模式名称，可为空
     * @param oldTableName 原表名称
     * @param newTableName 新表名称
     * @return 结果
     */
    private String replaceRenameTableReference(String definition, String schema,
                                               String oldTableName, String newTableName) {
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Dependent object definition is empty");
        }
        return definition.replace(
                DBUtil.wrap(schema, oldTableName, this.getDialect()),
                DBUtil.wrap(schema, newTableName, this.getDialect()));
    }

    /**
     * ownedForeignKeys
     *
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @return 外键
     */
    private List<Db2OwnedForeignKey> ownedForeignKeys(String schema, String tableName) {
        return this.selectForeignKeys(new DBForeignKeySelectParam(null, schema, tableName)).stream()
                .map(foreignKey -> new Db2OwnedForeignKey(tableName, foreignKey))
                .toList();
    }

    /**
     * inboundForeignKeys
     *
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @return 外键
     */
    private List<Db2OwnedForeignKey> inboundForeignKeys(String schema, String tableName) {
        List<Db2OwnedForeignKey> result = new ArrayList<>();
        for (String childTable : this.selectForeignKeyTables(null, schema)) {
            for (Db2ForeignKey foreignKey : this.selectForeignKeys(new DBForeignKeySelectParam(null, schema, childTable))) {
                if (StringUtil.equalsIgnoreCase(foreignKey.getReferencedDatabase(), schema)
                        && StringUtil.equalsIgnoreCase(
                        foreignKey.getReferencedTable(), tableName)) {
                    result.add(new Db2OwnedForeignKey(childTable, foreignKey));
                }
            }
        }
        return result;
    }

    /**
     * combineForeignKeys
     *
     * @param first 参数
     * @param second 参数
     * @return 外键
     */
    private List<Db2OwnedForeignKey> combineForeignKeys(List<Db2OwnedForeignKey> first,
                                                        List<Db2OwnedForeignKey> second) {
        Map<String, Db2OwnedForeignKey> result = new LinkedHashMap<>();
        for (Db2OwnedForeignKey owned : first) {
            result.put(owned.tableName().toUpperCase(java.util.Locale.ROOT)
                    + "." + owned.foreignKey().getName().toUpperCase(java.util.Locale.ROOT), owned);
        }
        for (Db2OwnedForeignKey owned : second) {
            result.putIfAbsent(owned.tableName().toUpperCase(java.util.Locale.ROOT)
                    + "." + owned.foreignKey().getName().toUpperCase(java.util.Locale.ROOT), owned);
        }
        return new ArrayList<>(result.values());
    }

    /**
     * buildRenameForeignKeySql
     *
     * @param schema 模式名称，可为空
     * @param ownerTable 参数
     * @param foreignKey 参数
     * @param referencedTable 参数
     * @return SQL
     */
    private String buildRenameForeignKeySql(String schema, String ownerTable,
                                            Db2ForeignKey foreignKey,
                                            String referencedTable) {
        StringBuilder builder = new StringBuilder("ALTER TABLE ")
                .append(DBUtil.wrap(schema, ownerTable, this.getDialect()))
                .append(" ADD CONSTRAINT ")
                .append(DBUtil.wrap(foreignKey.getName(), this.getDialect()))
                .append(" FOREIGN KEY (");
        for (String column : foreignKey.getColumns()) {
            builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(") REFERENCES ")
                .append(DBUtil.wrap(schema, referencedTable, this.getDialect()))
                .append(" (");
        for (String column : foreignKey.getReferencedColumns()) {
            builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(")");
        // DB2 LUW 的 RESTRICT 与 NO ACTION 是不同的规则（catalog 分别为 R / A），
        // 不能并入默认省略，否则重命名表重建外键后 RESTRICT 会退化为 NO ACTION。
        if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())
                && !StringUtil.equalsIgnoreCase(foreignKey.getDeletePolicy(), "NO ACTION")) {
            builder.append(" ON DELETE ").append(foreignKey.getDeletePolicy());
        }
        if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())
                && !StringUtil.equalsIgnoreCase(foreignKey.getUpdatePolicy(), "NO ACTION")) {
            builder.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
        }
        return builder.toString();
    }

    /**
     * 执行对象
     *
     * @param statement 语句
     * @param sql SQL 语句
     */
    private void executeRenameDdl(Statement statement, String sql) throws SQLException {
        String executableSql = this.stripStatementTerminator(sql);
        this.printSql(executableSql);
        statement.executeUpdate(executableSql);
    }

    /**
     * Db2OwnedForeignKey
     *
     * @param tableName 表名称
     * @param foreignKey 参数
     * @return 结果
     */
    private record Db2OwnedForeignKey(String tableName, Db2ForeignKey foreignKey) {
    }

    @Override
    public String cloneTable(DBCloneParam entry) {
        String schema = entry.getSchema();
        boolean includeRecord = entry.isIncludeRecord();
        String tableName = entry.getName();
        String newTableName = entry.getNewName();
        // DB2 LUW 的对象名最大长度为 128 字符
        newTableName = cloneObjectName(newTableName, "", 128);
        String cloneSuffix = DBUtil.genCloneName();
        Connection connection = null;
        boolean cloneCreated = false;
        // 查询检查
        List<Db2Check> checks = this.selectChecks(new DBCheckSelectParam(null, schema, tableName));
        // 查询触发器
        List<Db2Trigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(null, schema, tableName));
        List<Db2Index> indexes = this.selectIndexes(this.indexesParam(null, schema, tableName));
        // 查询外键
        List<Db2ForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(null, schema, tableName));
        Db2Table sourceTable = this.selectTableSimple(this.tableParam(null, schema, tableName, false));
        DBColumns<Db2Column> sourceColumns = new DBColumns<>(this.selectColumns(
                new DBColumnSelectParam(schema, schema, tableName)));
        checks = ShellDb2Client.filterCloneChecksReferencingGeneratedColumns(
                schema, tableName, checks, sourceColumns);
        if (checks != null) {
            for (Db2Check check : checks) {
                check.setName(cloneConstraintName(check.getName(), cloneSuffix));
                check.clearStatus();
                check.clearOriginalData();
                check.setCreated(true);
            }
        }
        if (triggers != null) {
            for (Db2Trigger trigger : triggers) {
                trigger.setName(cloneConstraintName(trigger.getName(), cloneSuffix));
                trigger.clearStatus();
                trigger.clearOriginalData();
                trigger.setCreated(true);
            }
        }
        if (indexes != null) {
            for (Db2Index index : indexes) {
                index.setName(cloneConstraintName(index.getName(), cloneSuffix));
                index.clearStatus();
                index.clearOriginalData();
                index.setCreated(true);
            }
        }
        if (foreignKeys != null) {
            for (Db2ForeignKey foreignKey : foreignKeys) {
                foreignKey.setName(cloneConstraintName(foreignKey.getName(), cloneSuffix));
                foreignKey.clearStatus();
                foreignKey.clearOriginalData();
                foreignKey.setCreated(true);
            }
        }

        try {
            connection = this.connection(null, schema);
            // 克隆基本的表结构
            String sql = this.showCreateTable(this.table(null, schema, tableName));
            sql = sql.replace(DBUtil.wrap(schema, tableName, this.getDialect()), DBUtil.wrap(schema, newTableName, this.getDialect()));
            sql = renameNestedTableStores(sql, cloneSuffix, this.getDialect());
            sql = renameTableConstraints(sql, cloneSuffix, this.getDialect());
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
            cloneCreated = true;
            this.copyCloneComments(connection, schema, newTableName, sourceTable, sourceColumns);
            Db2Table table = new Db2Table();
            table.setSchema(schema);
            table.setName(newTableName);

            // 克隆表结构的检查、外键、触发器
            DBTableAlertParam<Db2Table> alertTableParam = new DBTableAlertParam<>(table);
            alertTableParam.setTable(table);
            alertTableParam.setColumns(new DBColumns<>(this.selectColumns(
                    new DBColumnSelectParam(schema, schema, newTableName))));
            alertTableParam.setChecks(DBChecks.of(filterConstraintsAlreadyInTableSql(checks, sql)));
            alertTableParam.setIndexes(DBIndexs.of(indexes));
            alertTableParam.setTriggers(DBTriggers.of(triggers));
            alertTableParam.setForeignKeys(DBForeignKeys.of(filterConstraintsAlreadyInTableSql(foreignKeys, sql)));

            // 克隆数据
            if (includeRecord) {
                // 查询字段列表
                DBColumnSelectParam param = new DBColumnSelectParam(null, schema, newTableName);
                param.setSchema(schema);
                param.setTableName(newTableName);
                DBColumns<Db2Column> columns = new DBColumns<>(this.selectColumns(param));
                // 虚拟列、BFILE、ANYDATA等不可直接写入的列不参与数据复制
                List<Db2Column> copyColumns = columns.stream()
                        .filter(Db2Column::isDmlWritable)
                        .toList();
                if (!copyColumns.isEmpty()) {
                    if (copyColumns.stream().anyMatch(this::isLongColumn)) {
                        this.copyTableRecordsWithLong(schema, tableName, newTableName, copyColumns);
                    } else {
                        this.copyTableRecordsDirectly(connection, schema, tableName,
                                newTableName, copyColumns);
                    }
                }
            }
            // 数据复制完成后再创建检查、外键和触发器，避免复制数据时触发源表上的业务触发器
            this.alertTable(alertTableParam);
        } catch (Exception ex) {
            this.rollbackQuietly(connection);
            if (cloneCreated) {
                this.dropCloneTableQuietly(connection, schema, newTableName);
            }
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return newTableName;
    }

    /**
     * DB2 不允许检查约束引用生成列。删除或转换列后可能留下这种历史约束，
     * 克隆时只跳过这些无法重建的约束，避免整张表克隆失败。
     *
     * @param schema 参数
     * @param tableName 表名称
     * @param checks 参数
     * @param columns 参数
     */
    static List<Db2Check> filterCloneChecksReferencingGeneratedColumns(
            String schema, String tableName, List<Db2Check> checks, DBColumns<Db2Column> columns) {
        if (CollectionUtil.isEmpty(checks) || CollectionUtil.isEmpty(columns)) {
            return checks;
        }
        List<String> generatedColumns = columns.stream()
                .filter(Db2Column::isGenerated)
                .map(Db2Column::getName)
                .toList();
        if (generatedColumns.isEmpty()) {
            return checks;
        }
        List<Db2Check> result = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (Db2Check check : checks) {
            boolean referencesGenerated = generatedColumns.stream()
                    .anyMatch(column -> ShellDb2Client.checkReferencesColumn(
                            check.getClause(), column));
            if (referencesGenerated) {
                skipped.add(check.getName());
            } else {
                result.add(check);
            }
        }
        if (!skipped.isEmpty()) {
            JulLog.warn("DB2 clone table {}.{} skipped check constraints that reference "
                    + "generated columns: {}", schema, tableName, skipped);
        }
        return result;
    }

    /**
     * checkReferencesColumn
     *
     * @param clause 参数
     * @param columnName 字段名称
     * @return 是否成功
     */
    private static boolean checkReferencesColumn(String clause, String columnName) {
        if (StringUtil.isBlank(clause) || StringUtil.isBlank(columnName)) {
            return false;
        }
        String quoted = "\"" + columnName.replace("\"", "\"\"") + "\"";
        if (clause.contains(quoted)) {
            return true;
        }
        Pattern pattern = Pattern.compile(
                "(?i)(?<![A-Z0-9_$#])" + Pattern.quote(columnName) + "(?![A-Z0-9_$#])");
        return pattern.matcher(clause).find();
    }

    /**
     * copyCloneComments
     *
     * @param connection 连接
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @param sourceTable 参数
     * @param sourceColumns 参数
     */
    private void copyCloneComments(Connection connection, String schema, String tableName,
                                   Db2Table sourceTable, DBColumns<Db2Column> sourceColumns)
            throws SQLException {
        try (Statement statement = connection.createStatement()) {
            if (sourceTable != null && StringUtil.isNotBlank(sourceTable.getComment())) {
                String tableComment = "COMMENT ON TABLE "
                        + DBUtil.wrap(schema, tableName, this.getDialect())
                        + " IS " + DBUtil.wrapData(sourceTable.getComment(), this.getDialect());
                this.printSql(tableComment);
                statement.executeUpdate(tableComment);
            }
            for (Db2Column column : sourceColumns) {
                if (StringUtil.isBlank(column.getComment())) {
                    continue;
                }
                String columnComment = "COMMENT ON COLUMN "
                        + DBUtil.wrap(schema, tableName, this.getDialect())
                        + "." + DBUtil.wrap(column.getName(), this.getDialect())
                        + " IS " + DBUtil.wrapData(column.getComment(), this.getDialect());
                this.printSql(columnComment);
                statement.executeUpdate(columnComment);
            }
        }
    }

    /**
     * 生成当前Db2版本可用的克隆表名称。
     *
     * @param tableName 表名称
     */
    public String cloneTableName(String tableName) {
        return cloneObjectName(tableName, DBUtil.genCloneName(),
                this.supportsDatabaseVersion(12) ? 128 : 30);
    }

    /**
     * 不含LONG列时使用单条INSERT SELECT复制数据。
     *
     * @param connection 连接
     * @param schema 参数
     * @param tableName 表名称
     * @param newTableName new表名称
     * @param copyColumns 复制Columns
     */
    private void copyTableRecordsDirectly(Connection connection, String schema, String tableName,
                                          String newTableName, List<Db2Column> copyColumns)
            throws SQLException {
        StringBuilder builder = new StringBuilder();
        for (Db2Column column : copyColumns) {
            builder.append(DBUtil.wrap(column.getName(), this.getDialect())).append(" ,");
        }
        StringUtil.deleteLast(builder, ",");

        String sql = "INSERT INTO " + DBUtil.wrap(schema, newTableName, this.getDialect())
                + "(" + builder + ")"
                + " SELECT " + builder + " FROM " + DBUtil.wrap(schema, tableName, this.getDialect());
        boolean autoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
            connection.setAutoCommit(autoCommit);
        } catch (SQLException ex) {
            this.rollbackQuietly(connection);
            this.restoreAutoCommitQuietly(connection, autoCommit);
            throw ex;
        }
    }

    /**
     * Db2不允许在INSERT SELECT中直接引用LONG列，
     * 因此通过真实记录查询和新增入口逐条复制。
     *
     * @param schema 参数
     * @param tableName 表名称
     * @param newTableName new表名称
     * @param copyColumns 复制Columns
     */
    private void copyTableRecordsWithLong(String schema, String tableName, String newTableName,
                                          List<Db2Column> copyColumns) {
        DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, schema);
        selectParam.setSchema(schema);
        selectParam.setTableName(tableName);
        selectParam.setColumns(copyColumns);
        selectParam.setReadonly(true);

        long recordCount = this.selectRecordCount(selectParam);
        if (recordCount == 0) {
            return;
        }
        int pageSize = 500;
        try {
            for (long start = 0; start < recordCount; start += pageSize) {
                selectParam.setStart(start);
                selectParam.setLimit((long) pageSize);
                List<Db2Record> records = this.selectRecords(selectParam);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                for (Db2Record record : records) {
                    DBRecordData data = new DBRecordData();
                    for (Db2Column column : copyColumns) {
                        data.put(column, record.getValue(column.getName()));
                    }
                    DBRecordInsertParam<?> insertParam = new DBRecordInsertParam<>(null, schema);
                    insertParam.setSchema(schema);
                    insertParam.setTableName(newTableName);
                    insertParam.setRecord(data);
                    this.insertRecord(insertParam);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * rollbackQuietly
     *
     * @param connection 连接
     */
    private void rollbackQuietly(Connection connection) {
        if (connection != null) {
            try {
                if (!connection.getAutoCommit()) {
                    connection.rollback();
                }
            } catch (SQLException ignored) {
            }
        }
    }

    /**
     * restoreAutoCommitQuietly
     *
     * @param connection 连接
     * @param autoCommit 参数
     */
    private void restoreAutoCommitQuietly(Connection connection, boolean autoCommit) {
        if (connection != null) {
            try {
                connection.setAutoCommit(autoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    /**
     * 删除表
     *
     * @param connection 连接
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     */
    void dropCloneTableQuietly(Connection connection, String schema, String tableName) {
        if (connection == null) {
            return;
        }
        String sql = "DROP TABLE " + DBUtil.wrap(schema, tableName, this.getDialect());
        try (Statement statement = connection.createStatement()) {
            this.printSql(sql);
            statement.executeUpdate(sql);
            if (!connection.getAutoCommit()) {
                connection.commit();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 重命名建表语句中已命名的约束，避免克隆表复用源表约束名。
     *
     * @param sql         建表语句
     * @param cloneSuffix 克隆名称后缀
     * @return 重命名后的建表语句
     */
    private static String renameTableConstraints(String sql, String cloneSuffix, DBDialect dialect) {
        java.util.regex.Matcher matcher = Pattern
                .compile("(\\bCONSTRAINT\\s+)(\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)",
                        Pattern.CASE_INSENSITIVE)
                .matcher(sql);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String oldName = matcher.group(2);
            String unwrappedName = oldName.startsWith("\"") && oldName.endsWith("\"")
                    ? oldName.substring(1, oldName.length() - 1)
                    : oldName;
            String replacement = matcher.group(1)
                    + DBUtil.wrap(cloneConstraintName(unwrappedName, cloneSuffix), dialect);
            matcher.appendReplacement(result, java.util.regex.Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * 重命名嵌套表存储对象，避免克隆表复用源表的 schema 级存储名称。
     *
     * @param sql         建表语句
     * @param cloneSuffix 克隆名称后缀
     * @return 重命名后的建表语句
     */
    private static String renameNestedTableStores(String sql, String cloneSuffix, DBDialect dialect) {
        java.util.regex.Matcher matcher = Pattern
                .compile("(?is)(NESTED\\s+TABLE\\s+(?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)"
                        + "\\s+STORE\\s+AS\\s+)(\"(?:[^\"]|\"\")*+\"|[A-Za-z][A-Za-z0-9_$#]*)")
                .matcher(sql);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String oldName = matcher.group(2);
            String unwrappedName = oldName.startsWith("\"") && oldName.endsWith("\"")
                    ? oldName.substring(1, oldName.length() - 1).replace("\"\"", "\"")
                    : oldName;
            String replacement = matcher.group(1)
                    + DBUtil.wrap(cloneConstraintName(unwrappedName, cloneSuffix), dialect);
            matcher.appendReplacement(result, java.util.regex.Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * 生成不超过 Db2 11g 标识符长度限制的克隆对象名称。
     *
     * @param name   原始名称
     * @param suffix 克隆后缀
     * @return 克隆后的名称
     */
    private static String cloneConstraintName(String name, String suffix) {
        return cloneObjectName(name, suffix, 30);
    }

    /**
     * 克隆对象
     *
     * @param name 名称
     * @param suffix 参数
     * @param maxLength 参数
     * @return 结果
     */
    private static String cloneObjectName(String name, String suffix, int maxLength) {
        String suffixPart = suffix.length() >= maxLength
                ? suffix.substring(suffix.length() - maxLength) : suffix;
        int prefixLength = maxLength - suffixPart.length();
        if (prefixLength <= 0) {
            return suffixPart;
        }
        if (StringUtil.isEmpty(name)) {
            return suffixPart;
        }
        if (name.length() <= prefixLength) {
            return name + suffixPart;
        }
        String hash = Integer.toHexString(name.hashCode());
        int hashLength = Math.min(hash.length(), Math.min(6, prefixLength));
        int availablePrefixLength = prefixLength - hashLength - (hashLength > 0 ? 1 : 0);
        if (availablePrefixLength < 0) {
            availablePrefixLength = 0;
        }
        return name.substring(0, availablePrefixLength)
                + (hashLength > 0 ? "_" + hash.substring(0, hashLength) : "")
                + suffixPart;
    }

    /**
     * 过滤建表语句中已经包含的检查、外键约束。
     *
     * @param constraints 约束列表
     * @param tableSql    建表语句
     * @param <T>         约束类型
     * @return 需要通过 ALTER TABLE 创建的约束列表
     */
    private static <T extends DBName> List<T> filterConstraintsAlreadyInTableSql(
            List<T> constraints, String tableSql) {
        if (CollectionUtil.isEmpty(constraints)) {
            return List.of();
        }
        List<T> result = new ArrayList<>();
        for (T constraint : constraints) {
            String constraintName = constraint.getName();
            if (StringUtil.isBlank(constraintName)) {
                result.add(constraint);
                continue;
            }
            Pattern pattern = Pattern.compile(
                    "\\bCONSTRAINT\\s+(?:\"" + Pattern.quote(constraintName) + "\"|"
                            + Pattern.quote(constraintName) + "\\b)",
                    Pattern.CASE_INSENSITIVE);
            if (!pattern.matcher(tableSql).find()) {
                result.add(constraint);
            }
        }
        return result;
    }

    @Override
    public void clearTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        schema = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "DELETE FROM " + DBUtil.wrap(schema, tableName, this.getDialect());
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void truncateTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        schema = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "TRUNCATE TABLE " + DBUtil.wrap(schema, tableName, this.getDialect())
                    + " IMMEDIATE";
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        schema = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "DROP TABLE " + DBUtil.wrap(schema, tableName, this.getDialect());
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existSchema(String database, String schema) {
        return this.existSchema(schema);
    }

    /**
     * 判断模式是否存在
     *
     * @param schema 模式名称
     * @return 存在返回true，否则返回false
     */
    public boolean existSchema(String schema) {
        boolean result = false;
        try {
            String sql = "SELECT COUNT(*) FROM SYSCAT.SCHEMATA WHERE SCHEMANAME = ?";
            this.printSql(sql);
            PreparedStatement statement = this.connection().prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                result = resultSet.getInt(1) > 0;
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return result;
    }

    /**
     * 移除指定模式的缓存连接。模式被删除重建、会话失效或权限变化后需要重新建立连接。
     *
     * @param schema 模式名称
     */
    public void resetSchemaConnection(String schema) {
        this.getConnManager().removeConnection(schema);
    }

    /**
     * 移除服务连接。连接用户被删除重建或会话失效后需要重新建立连接。
     */
    public void resetServerConnection() {
        this.getConnManager().removeServerConnection();
    }

    /**
     * 查询当前会话所在容器名称；非CDB环境或旧版本返回服务名。
     *
     * @return 容器或服务名
     */
    public String selectCurrentContainer() {
        // DB2一个连接对应一个数据库，直接取连接的 catalog 即数据库名
        try {
            Connection connection = this.connection();
            String catalog = connection.getCatalog();
            if (StringUtil.isNotBlank(catalog)) {
                return catalog.strip();
            }
            // 兜底：CURRENT SERVER 返回实例名，需要用 TRIM 去掉定长补白
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("VALUES TRIM(CURRENT SERVER)")) {
                return resultSet.next() ? resultSet.getString(1) : "";
            }
        } catch (Exception ignored) {
            return "";
        }
    }

    /**
     * 查询对象
     *
     * @param name 名称
     * @return 结果
     */
    private String selectUserEnv(String name) {
        try {
            // CURRENT SCHEMA 返回定长字符串，需要 TRIM 去掉尾部补白
            String sql = "VALUES TRIM(CURRENT SCHEMA)";
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                return resultSet.next() ? resultSet.getString(1) : "";
            }
        } catch (Exception ignored) {
            return "";
        }
    }

    /**
     * 判断当前会话是否具备创建类型的能力。
     *
     * @return 结果
     */
    public boolean hasCreateTypePrivilege() {
        try {
            // SYSCAT.SCHEMAAUTH 的建对象权限列名为 CREATEINAUTH，没有 CREATEAUTH
            String sql = "SELECT COUNT(*) FROM SYSCAT.SCHEMAAUTH"
                    + " WHERE GRANTEE IN ('PUBLIC', CURRENT USER) AND CREATEINAUTH = 'Y'"
                    + " AND SCHEMANAME = CURRENT SCHEMA";
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        } catch (Exception ignored) {
            return false;
        }
    }

    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            return ShellDb2Helper.getTableDefinition(connection, schema, tableName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public int tableSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        return this.count(database, owner,
                "SELECT COUNT(*) FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TYPE = 'T'", owner);
    }

    // ===== 视图 =====

    @Override
    public Db2View selectView(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String viewName = entry.getViewName();
            String definitionColumn = entry.isFull() ? "V.TEXT AS DEFINITION" : "NULL AS DEFINITION";
        try {
            String sql = """
                    SELECT
                        V.VIEWNAME AS VIEW_NAME,
                        V.READONLY AS "READONLY",
                        %s,
                        C.REMARKS AS TABLE_COMMENT,
                        NULL AS "DLL"
                    FROM
                        SYSCAT.VIEWS V
                    LEFT JOIN
                        SYSCAT.TABLES C
                    ON
                        V.VIEWSCHEMA = C.TABSCHEMA
                    AND
                        V.VIEWNAME = C.TABNAME
                    WHERE
                        V.VIEWSCHEMA = ?
                    AND
                        V.VIEWNAME = ?
                    """.formatted(definitionColumn);
            this.printSql(sql);
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            Db2View view = new Db2View();
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String name = resultSet.getString("VIEW_NAME");
                String definition = entry.isFull()
                        ? ShellDb2Helper.stripViewReadOnlyClause(resultSet.getString("DEFINITION"))
                        : "";
                definition = normalizeViewQueryDefinition(definition);
                String tableComment = resultSet.getString("TABLE_COMMENT");
                view.setName(name);
                view.setSchema(schema);
                view.setComment(tableComment);
                view.setDefinition(definition);
                // 可更新性以目录 READONLY 为准，full=false（树节点列表加载）也必须读取，
                // 否则只读视图被误判为可编辑，记录页会错误显示“缺少主键”警告与编辑按钮。
                String readOnly = StringUtil.blankToDefault(StringUtil.trim(resultSet.getString("READONLY")), "Y");
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (entry.isFull()) {
                String createDefinition = ShellDb2Helper.getViewDefinition(connection, schema, viewName);
                String readOnly = ShellDb2Helper.getViewReadOnly(connection, schema, viewName);
                if (readOnly == null) {
                    readOnly = StringUtil.containsIgnoreCase(createDefinition, "WITH READ ONLY") ? "Y" : "N";
                }
                view.setCreateDefinition(createDefinition);
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
            }
            // 对象不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            return view;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<Db2View> selectViews(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String viewName = entry.getViewName();
        try {
            List<Db2View> list = new ArrayList<>();
            String definitionColumn = entry.isFull() ? "V.TEXT AS DEFINITION" : "NULL AS DEFINITION";
            String sql = """
                    SELECT
                        V.VIEWNAME AS VIEW_NAME,
                        V.READONLY AS "READONLY",
                        %s,
                        C.REMARKS AS TABLE_COMMENT,
                        NULL AS "DLL"
                    FROM
                        SYSCAT.VIEWS V
                    LEFT JOIN
                        SYSCAT.TABLES C
                    ON
                        V.VIEWSCHEMA = C.TABSCHEMA
                    AND
                        V.VIEWNAME = C.TABNAME
                    WHERE
                        V.VIEWSCHEMA = ?
                    """.formatted(definitionColumn);
            // 视图名按参数可选收窄
            if (StringUtil.isNotBlank(viewName)) {
                sql += " AND V.VIEWNAME = ?";
            }
            this.printSql(sql);
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(viewName)) {
                statement.setString(2, viewName);
            }
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                Db2View view = new Db2View();
                String name = resultSet.getString("VIEW_NAME");
                String definition = entry.isFull()
                        ? ShellDb2Helper.stripViewReadOnlyClause(resultSet.getString("DEFINITION"))
                        : "";
                String tableComment = resultSet.getString("TABLE_COMMENT");
                view.setSchema(schema);
                view.setName(name);
                view.setComment(tableComment);
                view.setDefinition(definition);
                // 可更新性以目录 READONLY 为准，full=false（树节点列表加载）也必须读取，
                // 否则只读视图被误判为可编辑，记录页会错误显示“缺少主键”警告与编辑按钮。
                String readOnly = StringUtil.blankToDefault(StringUtil.trim(resultSet.getString("READONLY")), "Y");
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
                list.add(view);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (entry.isFull()) {
                for (Db2View view : list) {
                    String name = view.getName();
                    String createDefinition = ShellDb2Helper.getViewDefinition(connection, schema, name);
                    String readOnly = ShellDb2Helper.getViewReadOnly(connection, schema, name);
                    if (readOnly == null) {
                        readOnly = StringUtil.containsIgnoreCase(createDefinition, "WITH READ ONLY") ? "Y" : "N";
                    }
                    view.setCreateDefinition(createDefinition);
                    view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
                }
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<Db2Column> viewColumns(DBColumnSelectParam param) {
        try {
            DBColumns<Db2Column> columns = new DBColumns<>();
            String sql = """
                    SELECT
                        C.TYPENAME AS "Type",
                        C.TYPESCHEMA AS "TYPE_OWNER",
                        -- SYSCAT.COLUMNS 没有类型编码列，DB2 LUW 也没有对象/集合类型，这里给出空值
                        CAST(NULL AS VARCHAR(32)) AS "TYPE_CODE",
                        C.COLNAME AS "Field",
                        C.REMARKS AS "Comment",
                        C.COLNO + 1 AS "POSITION",
                        C.DEFAULT AS "Default",
                        C.TEXT AS "GENERATED_EXPRESSION",
                        C.SCALE AS "DATA_SCALE",
                        C.LENGTH AS "DATA_PRECISION",
                        C.LENGTH AS "DATA_LENGTH",
                        C.LENGTH AS "CHAR_LENGTH",
                        'B' AS "CHAR_USED",
                        CASE WHEN C.GENERATED = 'A' AND C.IDENTITY = 'N' THEN 'YES' ELSE 'NO' END AS "VIRTUAL",
                        CASE WHEN C.NULLS = 'Y' THEN 'YES' ELSE 'NO' END AS "Null",
                        CASE WHEN K.COLNAME IS NOT NULL THEN 'PRI' ELSE '' END AS "Key"
                    FROM
                        SYSCAT.COLUMNS C
                    LEFT JOIN (
                        SELECT KC.TABSCHEMA, KC.TABNAME, KC.COLNAME
                        FROM SYSCAT.KEYCOLUSE KC
                        JOIN SYSCAT.TABCONST TC
                          ON TC.CONSTNAME = KC.CONSTNAME
                         AND TC.TABSCHEMA = KC.TABSCHEMA
                         AND TC.TABNAME = KC.TABNAME
                        -- SYSCAT.TABCONST 的约束类型列名为 TYPE（P/U/K/C/F），并非 Oracle 的 CONSTTYPE
                        WHERE TC.TYPE = 'P'
                    ) K
                      ON K.TABSCHEMA = C.TABSCHEMA
                     AND K.TABNAME = C.TABNAME
                     AND K.COLNAME = C.COLNAME
                    WHERE
                        C.TABSCHEMA = ?
                    AND
                        C.TABNAME = ?
                    AND
                        -- 普通列的 HIDDEN 为空格，只有隐藏列是 'Y'，隐式隐藏列是 'A'
                        C.HIDDEN <> 'Y'
                    AND
                        C.HIDDEN <> 'A'
                    """;
            String schema = param.getSchema();
            String viewName = param.getTableName();
            Connection connection = this.connection(param);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                String key = resultSet.getString("Key");
                // 目录字段为定长 CHAR，驱动返回带尾部空白，需规范化后再参与判断
                String type = StringUtil.trim(resultSet.getString("Type"));
                String field = StringUtil.trim(resultSet.getString("Field"));
                Object def = ShellDb2DataUtil.catalogDefaultValue(
                        resultSet.getObject("Default"));
                int position = resultSet.getInt("POSITION");
                String nullable = resultSet.getString("Null");
                int dataScale = resultSet.getInt("DATA_SCALE");
                String comment = resultSet.getString("Comment");
                String generatedExpression = ShellDb2Helper.generatedExpression(
                        resultSet.getString("GENERATED_EXPRESSION"));
                int dataLength = resultSet.getInt("DATA_LENGTH");
                Db2Column column = new Db2Column();
                column.parseKey(key);
                column.setName(field);
                column.setSize(columnSize(type, dataLength, resultSet.getInt("DATA_PRECISION"),
                        resultSet.getInt("CHAR_LENGTH"), resultSet.getString("CHAR_USED")));
                column.setDigits(columnDigits(type, dataScale));
                column.setType(type);
                column.setTypeOwner(resultSet.getString("TYPE_OWNER"));
                column.setTypeCode(resultSet.getString("TYPE_CODE"));
                column.setSchema(schema);
                column.setComment(comment);
                column.setDefaultValue(def);
                column.setPosition(position);
                column.setTableName(viewName);
                column.setNullable("yes".equalsIgnoreCase(nullable));
                column.setVirtual(StringUtil.equalsIgnoreCase("YES", resultSet.getString("VIRTUAL")));
                if (column.isGenerated()) {
                    column.setGeneratedExpression(generatedExpression);
                    column.setDefaultValue(null);
                }
                columns.add(column);
            }
            IOUtil.close(resultSet);
            for (Db2Column column : columns) {
                if (column.isObjectType() || column.isCollectionType()) {
                    column.setTypeMeta(ShellDb2ComplexValueUtil.loadTypeMeta(
                            connection, column.getTypeOwner(), column.getType()));
                }
            }
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, viewName, columns, true);
            this.initViewDerivedMetadata(connection, schema, viewName, columns);
            for (Db2Column column : columns) {
                column.initStatus();
            }
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * DB2 目录不把基表的主键和生成列属性复制到视图列。
     * 对只依赖单张表的简单视图，按同名列补全只读和主键元数据。
     *
     * @param connection 连接
     * @param schema 参数
     * @param viewName 视图名称
     * @param columns 参数
     */
    private void initViewDerivedMetadata(Connection connection, String schema,
                                         String viewName, DBColumns<Db2Column> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(viewName)
                || CollectionUtil.isEmpty(columns)) {
            return;
        }
        String sql = """
                SELECT DISTINCT BSCHEMA, BNAME
                FROM SYSCAT.VIEWDEP
                WHERE VIEWSCHEMA = ?
                  AND VIEWNAME = ?
                  AND BTYPE = 'T'
                  AND BSCHEMA IS NOT NULL
                  AND BNAME IS NOT NULL
                """;
        Map<String, Db2ViewBaseTable> baseTables = new LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String baseSchema = StringUtil.trim(resultSet.getString(1));
                    String baseTable = StringUtil.trim(resultSet.getString(2));
                    if (StringUtil.isNotBlank(baseSchema) && StringUtil.isNotBlank(baseTable)) {
                        baseTables.put(baseSchema + "." + baseTable,
                                new Db2ViewBaseTable(baseSchema, baseTable));
                    }
                }
            }
        }
        if (baseTables.size() != 1) {
            return;
        }
        Db2ViewBaseTable base = baseTables.values().iterator().next();
        DBColumns<Db2Column> baseColumns = new DBColumns<>(this.selectColumns(
                new DBColumnSelectParam(base.schema(), base.schema(), base.name())));
        for (Db2Column column : columns) {
            Db2Column baseColumn = baseColumns.column(column.getName());
            if (baseColumn == null) {
                continue;
            }
            if (baseColumn.isGenerated()) {
                column.setVirtual(true);
                column.setGeneratedExpression(baseColumn.getGeneratedExpression());
                column.setDefaultValue(null);
            } else {
                column.setDefaultValue(baseColumn.getDefaultValue());
                column.setAutoIncrement(baseColumn.isAutoIncrement());
                column.setAutoIncrementType(baseColumn.getAutoIncrementType());
                column.setAutoIncrementTriggerName(baseColumn.getAutoIncrementTriggerName());
                column.setAutoIncrementSequenceName(baseColumn.getAutoIncrementSequenceName());
                column.setUpdateOnCurrentTimestamp(baseColumn.isUpdateOnCurrentTimestamp());
            }
            if (baseColumn.isPrimaryKey()) {
                column.setPrimaryKey(true);
            }
        }
    }

    /**
     * Db2ViewBaseTable
     *
     * @param schema 模式名称，可为空
     * @param name 名称
     * @return 结果
     */
    private record Db2ViewBaseTable(String schema, String name) {
    }

    @Override
    public List<Db2Record> viewRecords(DBRecordSelectParam<?, ?> param) {
        try {
            String schema = param.getSchema();
            String viewName = param.getTableName();
            Long start = param.getStart();
            Long limit = param.getLimit();
            List<? extends DBColumn> columns = param.getColumns();
            List<? extends DBRecordFilter> filters = param.getFilters();
            Connection connection = this.connection(null, schema);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, viewName, this.getDialect()));
            String filterCondition = DBUtil.buildCondition(filters);
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            String sql = builder.toString();
            boolean pageControl = start != null && limit != null;
            if (pageControl) {
                sql = DBDb2Pagination.paginateWithParameters(sql, this.selectVersion());
            }
            this.printSql(sql);
            List<Db2Record> records = new ArrayList<>();
            // Db2的LONG字段依赖结果集流。可更新性检查会执行另一条语句，
            // 必须放在主查询之前，否则同一连接上的结果集流会被关闭。
            boolean updatable = ShellDb2Helper.isViewUpdatable(connection, schema, viewName);
            DBColumns<Db2Column> recordColumns = CollectionUtil.isEmpty(columns)
                    ? DBColumns.of(this.viewColumns(new DBColumnSelectParam(param.getDbName(), schema, viewName)))
                    : DBColumns.of(columns);
            for (Db2Column column : recordColumns) {
                column.setTableName(viewName);
            }
            List<Object[]> rows = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (pageControl) {
                    Object[] values = DBDb2Pagination.supportsOffsetFetch(this.selectVersion())
                            ? DBDb2Pagination.parameterValues(start, limit)
                            : DBDb2Pagination.fallbackParameterValues(start, limit);
                    for (int i = 0; i < values.length; i++) {
                        statement.setLong(i + 1, ((Number) values[i]).longValue());
                    }
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    DBUtil.printMetaData(resultSet);
                    while (resultSet.next()) {
                        Object[] row = new Object[recordColumns.size()];
                        int index = 0;
                        for (Db2Column column : recordColumns) {
                            row[index++] = ShellDb2DataUtil.materialize(resultSet, column);
                        }
                        rows.add(row);
                    }
                }
            }
            // 对象和集合的转换会查询类型元数据，必须在结果集关闭后执行，
            // 避免再次中断同一连接上尚未读取完的LONG字段流。
            for (Object[] row : rows) {
                Db2Record record = new Db2Record(recordColumns, !updatable);
                int index = 0;
                for (Db2Column column : recordColumns) {
                    Object data = row[index++];
                    if (column.isObjectType() || column.isCollectionType()) {
                        data = ShellDb2ComplexValueUtil.toJsonValue(connection, data);
                    } else {
                        data = ShellDb2DataUtil.valueStandardization(connection, data);
                    }
                    if (column.supportJson() && data instanceof CharSequence sequence) {
                        data = DBDataUtil.normalizeJson(sequence.toString());
                    }
                    record.putValue(column, data);
                }
                records.add(record);
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existView(DBView object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String viewName = object.getName();
        boolean result;
        try {
            String sql = "SELECT COUNT(*) FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ? AND VIEWNAME = ?";
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            ResultSet resultSet = statement.executeQuery();
            result = resultSet.next() && resultSet.getInt(1) > 0;
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return result;
    }

    /**
     * 判断数据库对象是否存在
     *
     * @param schema     模式名称
     * @param objectName 对象名称
     * @param objectType 对象类型
     * @return 存在返回true，否则返回false
     */
    public boolean existObject(String schema, String objectName, String objectType) {
        boolean result;
        try {
            // DB2没有ALL_OBJECTS，按对象类别查询对应目录视图
            String type = StringUtil.blankToDefault(objectType, "").toUpperCase(Locale.ROOT);
            String sql;
            switch (type) {
                case "SEQUENCE" -> sql = "SELECT COUNT(*) FROM SYSCAT.SEQUENCES WHERE SEQSCHEMA = ? AND SEQNAME = ?";
                case "TRIGGER" -> sql = "SELECT COUNT(*) FROM SYSCAT.TRIGGERS WHERE TRIGSCHEMA = ? AND TRIGNAME = ?";
                case "FUNCTION" ->
                        // 与函数树筛选口径一致：隐式类型生成的系统函数（ORIGIN=S/T/R）不算用户函数
                        sql = "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = ? AND ROUTINENAME = ? AND ROUTINETYPE = 'F' AND ORIGIN IN ('A', 'E', 'Q', 'U')";
                case "PROCEDURE" ->
                        sql = "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = ? AND ROUTINENAME = ? AND ROUTINETYPE = 'P'";
                case "VIEW" -> sql = "SELECT COUNT(*) FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ? AND VIEWNAME = ?";
                default -> sql = "SELECT COUNT(*) FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TABNAME = ?";
            }
            PreparedStatement statement = this.connection(null, schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, objectName);
            ResultSet resultSet = statement.executeQuery();
            result = resultSet.next() && resultSet.getInt(1) > 0;
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return result;
    }

    /**
     * 查询当前连接用户的默认表空间和临时表空间。
     *
     * @param schema 模式名称
     * @return 表空间描述
     */
    public String describeUserTablespaces(String schema) {
        // DB2用户没有Oracle式的默认/临时表空间属性，返回当前授权ID
        String sql = "VALUES CURRENT USER";
        try (PreparedStatement statement = this.connection(null, schema).prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getString(1);
            }
        } catch (Exception ex) {
            JulLog.warn("query user tablespaces failed", ex);
        }
        return "";
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        Connection connection = null;
        try {
            List<String> sqlList = DBViewCreateSqlGenerator.generateSql(param, Db2ViewCreateSqlGenerator.class);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            String schema = param.getSchema();
            connection = this.connection(null, schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                this.executeDdl(statement, executableSql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        Connection connection = null;
        try {
            List<String> sqlList = DBViewAlertSqlGenerator.generateSql(param, Db2ViewAlertSqlGenerator.class);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            String schema = param.getSchema();
            connection = this.connection(null, schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                statement.executeUpdate(executableSql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    /**
     * stripStatementTerminator
     *
     * @param sql SQL 语句
     * @return 结果
     */
    private String stripStatementTerminator(String sql) {
        String result = sql.strip();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1).stripTrailing();
        }
        String executable = ShellDb2Helper.stripLeadingComments(result);
        if (this.isPlSqlStatement(executable)) {
            return result;
        }
        while (result.endsWith(";")) {
            result = result.substring(0, result.length() - 1).stripTrailing();
        }
        return result;
    }

    /**
     * 判断是否SQL
     *
     * @param sql SQL 语句
     * @return 是否成立
     */
    private boolean isPlSqlStatement(String sql) {
        String upper = sql.toUpperCase(java.util.Locale.ROOT);
        return upper.startsWith("BEGIN")
                || upper.startsWith("DECLARE")
                || upper.matches("(?s)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?"
                + "(?:(?:NON)?EDITIONABLE\\s+)?"
                + "(?:FUNCTION|PROCEDURE|TRIGGER|TYPE|PACKAGE(?:\\s+BODY)?)\\b.*");
    }

    /**
     * normalizeViewQueryDefinition
     *
     * @param definition 定义对象
     * @return 结果
     */
    private static String normalizeViewQueryDefinition(String definition) {
        String value = StringUtil.blankToDefault(definition, "").strip();
        if (!value.matches("(?is)^CREATE\\s+(OR\\s+REPLACE\\s+)?VIEW\\b.*")) {
            return value;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?is)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?VIEW\\b.*?\\bAS\\s+(.*)$")
                .matcher(value);
        return matcher.find() ? matcher.group(1).strip() : value;
    }

    @Override
    public void renameView(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldViewName = entry.getName();
        String newViewName = entry.getNewName();
        schema = this.scopeOf(database, schema);
        try {
            // 查询
            Db2View view = this.selectView(this.viewParam(null, schema, oldViewName));
            view.setName(newViewName);
            Db2CreateViewParam param = new Db2CreateViewParam(view);
            param.setSchema(schema);
            param.setView(view);
            // 创建新的
            this.createView(param);
            view.setName(oldViewName);
            // 删除旧的
            this.dropView(view);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        try {
            Db2View source = this.selectView(this.viewParam(null, schema, viewName));
            Db2View clone = new Db2View();
            clone.setSchema(schema);
            clone.setName(newViewName);
            clone.setDefinition(source.getDefinition());
            clone.setComment(source.getComment());
            Db2CreateViewParam param = new Db2CreateViewParam(clone);
            param.setSchema(schema);
            param.setView(clone);
            this.createView(param);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropView(DBView view) {
        String sql = "DROP VIEW " + DBUtil.wrap(view.getSchema(), view.getName(), this.getDialect());
        try {
            Statement statement = this.connection(view.getDbName(), view.getSchema()).createStatement();
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateView(DBView view) {
        String database = view.getDbName();
        String schema = view.getSchema();
        String viewName = view.getName();
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            return ShellDb2Helper.getViewDefinition(connection, schema, viewName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public int viewSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        return this.count(database, owner,
                "SELECT COUNT(*) FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ?", owner);
    }

    // ===== 字段 =====

    @Override
    public List<Db2Column> selectColumns(DBColumnSelectParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DBColumns<Db2Column> columns = new DBColumns<>();
            String sql = """
                    SELECT
                        C.TYPENAME AS "Type",
                        C.TYPESCHEMA AS "TYPE_OWNER",
                        -- SYSCAT.COLUMNS 没有类型编码列，DB2 LUW 也没有对象/集合类型，这里给出空值
                        CAST(NULL AS VARCHAR(32)) AS "TYPE_CODE",
                        C.COLNAME AS "Field",
                        C.REMARKS AS "Comment",
                        C.COLNO + 1 AS "POSITION",
                        C.DEFAULT AS "Default",
                        C.TEXT AS "GENERATED_EXPRESSION",
                        C.SCALE AS "DATA_SCALE",
                        C.LENGTH AS "DATA_PRECISION",
                        C.LENGTH AS "DATA_LENGTH",
                        C.LENGTH AS "CHAR_LENGTH",
                        'B' AS "CHAR_USED",
                        CASE WHEN C.GENERATED = 'A' AND C.IDENTITY = 'N' THEN 'YES' ELSE 'NO' END AS "VIRTUAL",
                        CASE WHEN C.NULLS = 'Y' THEN 'YES' ELSE 'NO' END AS "Null",
                        CASE WHEN K.COLNAME IS NOT NULL THEN 'PRI' ELSE '' END AS "Key"
                    FROM
                        SYSCAT.COLUMNS C
                    LEFT JOIN (
                        SELECT KC.TABSCHEMA, KC.TABNAME, KC.COLNAME
                        FROM SYSCAT.KEYCOLUSE KC
                        JOIN SYSCAT.TABCONST TC
                          ON TC.CONSTNAME = KC.CONSTNAME
                         AND TC.TABSCHEMA = KC.TABSCHEMA
                         AND TC.TABNAME = KC.TABNAME
                        -- SYSCAT.TABCONST 的约束类型列名为 TYPE（P/U/K/C/F），并非 Oracle 的 CONSTTYPE
                        WHERE TC.TYPE = 'P'
                    ) K
                      ON K.TABSCHEMA = C.TABSCHEMA
                     AND K.TABNAME = C.TABNAME
                     AND K.COLNAME = C.COLNAME
                    WHERE
                        C.TABSCHEMA = ?
                    AND
                        C.TABNAME = ?
                    AND
                        -- 普通列的 HIDDEN 为空格，只有隐藏列是 'Y'，隐式隐藏列是 'A'
                        C.HIDDEN <> 'Y'
                    AND
                        C.HIDDEN <> 'A'
                    """;
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                Object def = ShellDb2DataUtil.catalogDefaultValue(
                        resultSet.getObject("Default"));
                String key = resultSet.getString("Key");
                // 目录字段为定长 CHAR，驱动返回带尾部空白，需规范化后再参与判断
                String type = StringUtil.trim(resultSet.getString("Type"));
                String field = StringUtil.trim(resultSet.getString("Field"));
                int position = resultSet.getInt("POSITION");
                String nullable = resultSet.getString("Null");
                int dataScale = resultSet.getInt("DATA_SCALE");
                String comment = resultSet.getString("Comment");
                String generatedExpression = ShellDb2Helper.generatedExpression(
                        resultSet.getString("GENERATED_EXPRESSION"));
                int dataLength = resultSet.getInt("DATA_LENGTH");
                Db2Column column = new Db2Column();
                column.parseKey(key);
                column.setName(field);
                column.setSize(columnSize(type, dataLength, resultSet.getInt("DATA_PRECISION"),
                        resultSet.getInt("CHAR_LENGTH"), resultSet.getString("CHAR_USED")));
                column.setDigits(columnDigits(type, dataScale));
                column.setType(type);
                column.setTypeOwner(resultSet.getString("TYPE_OWNER"));
                column.setTypeCode(resultSet.getString("TYPE_CODE"));
                column.setSchema(schema);
                column.setComment(comment);
                column.setPosition(position);
                column.setTableName(tableName);
                column.setNullable("yes".equalsIgnoreCase(nullable));
                column.setVirtual(StringUtil.equalsIgnoreCase("YES", resultSet.getString("VIRTUAL")));
                if (column.isGenerated()) {
                    column.setGeneratedExpression(generatedExpression);
                    column.setDefaultValue(null);
                } else {
                    column.setDefaultValue(def);
                }
                columns.add(column);
            }
            IOUtil.close(resultSet);
            for (Db2Column column : columns) {
                if (column.isObjectType() || column.isCollectionType()) {
                    try {
                        column.setTypeMeta(ShellDb2ComplexValueUtil.loadTypeMeta(
                                connection, column.getTypeOwner(), column.getType()));
                    } catch (SQLException ex) {
                        JulLog.error("Exception caught", ex);
                    }
                }
            }
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, tableName, columns, false);
            // 记录普通列的自动递增初始状态，避免首次编辑时被误判为原始值。
            for (Db2Column column : columns) {
                column.initStatus();
            }
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 初始化自动递增
     *
     * @param connection 连接
     * @param schema     模式
     * @param name       名称
     * @param columns    字段列表
     * @param isView is视图
     * @throws SQLException 异常
     */
    private void initAutoIncrement(Connection connection, String schema, String name, DBColumns<Db2Column> columns, boolean isView) throws SQLException {
        // 判断自增
        DatabaseMetaData dbmd = connection.getMetaData();
        ResultSet resultSet = dbmd.getColumns(null, schema, name, null);
        DBUtil.printMetaData(resultSet);
        while (resultSet.next()) {
            String columnName = resultSet.getString("COLUMN_NAME");
            String isAutoIncrement = resultSet.getString("IS_AUTOINCREMENT");
            boolean isIdentity = StringUtil.equalsIgnoreCase(isAutoIncrement, "YES");
            Db2Column column = columns.column(columnName);
            if (column != null && isIdentity) {
                column.setAutoIncrement(isIdentity);
                column.setAutoIncrementType("IDENTITY");
            }
        }
        IOUtil.close(resultSet);
        if (isView) {
            return;
        }
        String triggerSql = "SELECT TRIGNAME AS TRIGGER_NAME, TEXT AS TRIGGER_BODY FROM SYSCAT.TRIGGERS WHERE TRIGSCHEMA = ? AND TABNAME = ?";
        try (PreparedStatement triggerStatement = connection.prepareStatement(triggerSql)) {
            triggerStatement.setString(1, schema);
            triggerStatement.setString(2, name);
            try (ResultSet triggerResultSet = triggerStatement.executeQuery()) {
                while (triggerResultSet.next()) {
                    String triggerName = triggerResultSet.getString("TRIGGER_NAME");
                    String triggerBody = StringUtil.blankToDefault(triggerResultSet.getString("TRIGGER_BODY"), "");
                    for (Db2Column column : columns) {
                        if (!column.isIdentityAutoIncrementType()
                                && assignsSequenceNextValue(triggerBody, column.getName())) {
                            column.setAutoIncrement(true);
                            column.setAutoIncrementType("SEQUENCE_TRIGGER");
                            column.setAutoIncrementTriggerName(triggerName);
                            column.setAutoIncrementSequenceName(sequenceName(triggerBody, column.getName()));
                        }
                    }
                }
            }
        }
    }

    /**
     * assignsSequenceNextValue
     *
     * @param triggerBody 参数
     * @param columnName 字段名称
     * @return 是否成功
     */
    private static boolean assignsSequenceNextValue(String triggerBody, String columnName) {
        return findSequenceNextValueStatement(triggerBody, columnName) != null;
    }

    /**
     * sequenceName
     *
     * @param triggerBody 参数
     * @param columnName 字段名称
     * @return 结果
     */
    private static String sequenceName(String triggerBody, String columnName) {
        String statement = findSequenceNextValueStatement(triggerBody, columnName);
        if (statement == null) {
            return null;
        }
        // 优先匹配 DB2 的 NEXT VALUE FOR，其次兼容 Oracle 风格的 .NEXTVAL
        java.util.regex.Matcher matcher = DB2_NEXT_VALUE_FOR.matcher(statement);
        if (!matcher.find()) {
            matcher = SEQUENCE_NEXTVAL.matcher(statement);
            if (!matcher.find()) {
                return null;
            }
        }
        String qualifiedName = matcher.group(1);
        int separator = qualifiedName.lastIndexOf('.');
        String sequenceName = separator >= 0 ? qualifiedName.substring(separator + 1) : qualifiedName;
        if (sequenceName.length() > 1 && sequenceName.startsWith("\"") && sequenceName.endsWith("\"")) {
            sequenceName = sequenceName.substring(1, sequenceName.length() - 1).replace("\"\"", "\"");
        }
        return sequenceName;
    }

    /**
     * findSequenceNextValueStatement
     *
     * @param triggerBody 参数
     * @param columnName 字段名称
     * @return 结果
     */
    private static String findSequenceNextValueStatement(String triggerBody, String columnName) {
        if (StringUtil.isBlank(triggerBody) || StringUtil.isBlank(columnName)) {
            return null;
        }
        String normalizedColumn = Pattern.quote(columnName.toUpperCase(Locale.ROOT));
        // DB2 触发器使用 REFERENCING NEW AS N，Oracle 使用 :NEW.
        Pattern target = Pattern.compile("(?::NEW\\s*\\.|(?<![A-Z0-9_$#])N\\s*\\.)\\s*\"?"
                + normalizedColumn + "\"?", Pattern.CASE_INSENSITIVE);
        for (String statement : triggerBody.split(";")) {
            String upper = statement.toUpperCase(Locale.ROOT);
            if ((upper.contains("NEXTVAL") || upper.contains("NEXT VALUE FOR"))
                    && target.matcher(statement).find()) {
                return statement;
            }
        }
        return null;
    }

    /**
     * 查询字段
     *
     * @param type 类型
     * @param dataLength 参数
     * @param precision 参数
     * @param charLength 参数
     * @param charUsed 参数
     * @return 数量
     */
    private static int columnSize(String type, int dataLength, int precision, int charLength, String charUsed) {
        if (StringUtil.equalsIgnoreCase(type, "DECFLOAT") && precision > 0) {
            // SYSCAT.COLUMNS.LENGTH 对 DECFLOAT 返回字节长度：
            // DECFLOAT(16) 为 8，DECFLOAT(34) 为 16。
            return precision == 8 ? 16 : precision == 16 ? 34 : precision;
        }
        if (StringUtil.containsAnyIgnoreCase(type,
                "DECIMAL", "NUMERIC", "FLOAT", "REAL", "DOUBLE")
                && precision > 0) {
            return precision;
        }
        return "C".equalsIgnoreCase(charUsed) && charLength > 0 ? charLength : dataLength;
    }

    /**
     * columnDigits
     *
     * @param type 类型
     * @param scale 参数
     * @return 结果
     */
    private static Integer columnDigits(String type, int scale) {
        return StringUtil.equalsAnyIgnoreCase(type, "DECIMAL", "NUMERIC") ? scale : null;
    }

    /**
     * sequenceNumber
     *
     * @param resultSet 结果集
     * @param column 字段
     * @return 序列
     */
    private static BigInteger sequenceNumber(ResultSet resultSet, String column) throws SQLException {
        return ShellSequenceUtil.getBigInteger(resultSet, column);
    }

    // ===== 约束与键 =====

    @Override
    public List<Db2Check> selectChecks(DBCheckSelectParam param) {
        String database = param.getDbName();
        String schema = this.scopeOf(database, param.getSchema());
        String tableName = param.getTableName();
        String checkName = param.getCheckName();
        if (!this.isSupportCheckFeature()) {
            return List.of();
        }
        try {
            // 模式为必备条件；表名与检查名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        TABSCHEMA AS "DB_NAME",
                        CONSTNAME AS "NAME",
                        TABNAME AS "TABLE_NAME",
                        TEXT AS "CLAUSE"
                    FROM
                        SYSCAT.CHECKS
                    WHERE
                        TABSCHEMA = ?
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND TABNAME = ?");
            }
            if (StringUtil.isNotBlank(checkName)) {
                sql.append(" AND CONSTNAME = ?");
            }
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql.toString());
            int index = 1;
            statement.setString(index++, schema);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(index++, tableName);
            }
            if (StringUtil.isNotBlank(checkName)) {
                statement.setString(index, checkName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<Db2Check> checks = new ArrayList<>();
            while (resultSet.next()) {
                Db2Check check = new Db2Check();
                String name = resultSet.getString("NAME");
                String clause = resultSet.getString("CLAUSE");
                check.setName(name);
                check.setClause(clause);
                check.setSchema(schema);
                check.setTableName(resultSet.getString("TABLE_NAME"));
                checks.add(check);
            }
            IOUtil.close(resultSet);
            DBName.sortItems(checks);
            return checks;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<String> selectForeignKeyTables(String database, String schema) {
        try {
            String sql = """
                    SELECT
                        TABNAME AS "FKTABLE_NAME"
                    FROM
                        SYSCAT.REFERENCES
                    WHERE
                        TABSCHEMA = ?
                    GROUP BY
                        TABNAME
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<String> tables = new ArrayList<>();
            while (resultSet.next()) {
                String fkTableName = resultSet.getString("FKTABLE_NAME");
                tables.add(fkTableName);
            }
            IOUtil.close(resultSet);
            return tables;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<Db2ForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String tableName = param.getTableName();
        schema = this.scopeOf(database, schema);
        try {
            // 模式为必备条件；表名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        CASE R.DELETERULE WHEN 'A' THEN 'NO ACTION' WHEN 'C' THEN 'CASCADE' WHEN 'N' THEN 'SET NULL'
                                          WHEN 'R' THEN 'RESTRICT' WHEN 'S' THEN 'SET DEFAULT' ELSE R.DELETERULE END AS "DELETE_RULE",
                        CASE R.UPDATERULE WHEN 'A' THEN 'NO ACTION' WHEN 'R' THEN 'RESTRICT' ELSE R.UPDATERULE END AS "UPDATE_RULE",
                        R.REFTABSCHEMA AS "PKTABLE_CAT",
                        R.CONSTNAME AS "FK_NAME",
                        R.TABNAME AS "TABLE_NAME",
                        R.REFTABNAME AS "PKTABLE_NAME",
                        K.COLNAME AS "FKCOLUMN_NAME",
                        RK.COLNAME AS "PKCOLUMN_NAME"
                    FROM
                        SYSCAT.REFERENCES R
                    JOIN
                        SYSCAT.KEYCOLUSE K
                    ON
                        R.CONSTNAME = K.CONSTNAME
                    AND
                        R.TABSCHEMA = K.TABSCHEMA
                    AND
                        R.TABNAME = K.TABNAME
                    LEFT JOIN
                        SYSCAT.KEYCOLUSE RK
                    ON
                        RK.CONSTNAME = R.REFKEYNAME
                    AND
                        RK.TABSCHEMA = R.REFTABSCHEMA
                    AND
                        RK.TABNAME = R.REFTABNAME
                    AND
                        RK.COLSEQ = K.COLSEQ
                    WHERE
                        R.TABSCHEMA = ?
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND R.TABNAME = ?");
            }
            sql.append(" ORDER BY R.CONSTNAME, K.COLSEQ");
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(2, tableName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, Db2ForeignKey> foreignKeyMap = new LinkedHashMap<>();
            while (resultSet.next()) {
                String fkName = StringUtil.trim(resultSet.getString("FK_NAME"));
                String fkTableName = StringUtil.trim(resultSet.getString("TABLE_NAME"));
                String fkColumnName = StringUtil.trim(resultSet.getString("FKCOLUMN_NAME"));
                String pkColumnName = StringUtil.trim(resultSet.getString("PKCOLUMN_NAME"));
                String mapKey = fkTableName + "." + fkName;
                Db2ForeignKey foreignKey = foreignKeyMap.get(mapKey);
                if (foreignKey == null) {
                    String pkTableName = StringUtil.trim(resultSet.getString("PKTABLE_NAME"));
                    String pkTableCat = StringUtil.trim(resultSet.getString("PKTABLE_CAT"));
                    String updateRule = resultSet.getString("UPDATE_RULE");
                    String deleteRule = resultSet.getString("DELETE_RULE");
                    foreignKey = new Db2ForeignKey();
                    foreignKey.setName(fkName);
                    foreignKey.setTableName(fkTableName);
                    foreignKey.setUpdatePolicy(updateRule == null ? null : updateRule.toUpperCase(Locale.ROOT));
                    foreignKey.setDeletePolicy(deleteRule == null ? null : deleteRule.toUpperCase(Locale.ROOT));
                    foreignKey.setReferencedTable(pkTableName);
                    foreignKey.setReferencedDatabase(pkTableCat);
                    foreignKeyMap.put(mapKey, foreignKey);
                }
                foreignKey.addColumn(fkColumnName);
                foreignKey.addReferencedColumn(pkColumnName);
            }
            IOUtil.close(resultSet);
            return new ArrayList<>(foreignKeyMap.values());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Connection connection = this.connection(null, schema);
            String sql = "SELECT CONSTNAME AS CONSTRAINT_NAME FROM SYSCAT.TABCONST"
                    + " WHERE TABSCHEMA = ? AND TABNAME = ? AND TYPE = 'P'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, schema);
            stmt.setString(2, tableName);
            ResultSet resultSet = stmt.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<String> primaryKeys = new ArrayList<>();
            while (resultSet.next()) {
                primaryKeys.add(StringUtil.trim(resultSet.getString("CONSTRAINT_NAME")));
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            return primaryKeys;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 索引 =====

    @Override
    public List<Db2Index> selectIndexes(DBIndexSelectParam param) {
        try {
            String schema = param.getScope();
            String tableNameFilter = param.getTableName();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        I.INDNAME AS "Key_name",
                        I.TABNAME AS "Table_name",
                        C.COLNAME AS "Column_name",
                        C.COLSEQ AS "Seq_in_index",
                        CASE WHEN I.UNIQUERULE IN ('U', 'P') THEN 0 ELSE 1 END AS "Non_unique",
                        CASE I.INDEXTYPE WHEN 'REG' THEN 'BTREE' WHEN 'CLUS' THEN 'CLUSTERED' ELSE I.INDEXTYPE END AS "Index_type"
                    FROM
                        SYSCAT.INDEXES I
                    JOIN
                        SYSCAT.INDEXCOLUSE C
                    ON
                        I.INDSCHEMA = C.INDSCHEMA
                    AND
                        I.INDNAME = C.INDNAME
                    WHERE
                        I.TABSCHEMA = ?
                    """);
            // 表名与索引名均为可选条件，按 AND 组合
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql.append(" AND I.TABNAME = ?");
            }
            if (StringUtil.isNotBlank(param.getIndexName())) {
                sql.append(" AND I.INDNAME = ?");
            } else {
                sql.append(" AND I.UNIQUERULE <> 'P' AND I.SYSTEM_REQUIRED = 0");
            }
            sql.append(" ORDER BY I.TABNAME, I.INDNAME, C.COLSEQ");
            this.printSql(sql.toString());
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            int paramIndex = 1;
            statement.setString(paramIndex++, schema);
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(paramIndex++, tableNameFilter);
            }
            if (StringUtil.isNotBlank(param.getIndexName())) {
                statement.setString(paramIndex++, param.getIndexName());
            }
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            Map<String, Db2Index> indexMap = new LinkedHashMap<>();
            while (resultSet.next()) {
                String indexName = StringUtil.trim(resultSet.getString("Key_name"));
                Db2Index index = indexMap.get(indexName);
                if (index == null) {
                    index = new Db2Index();
                    index.setSchema(schema);
                    index.setName(indexName);
                    index.setTableName(StringUtil.trim(resultSet.getString("Table_name")));
                    index.setSeqIndex(resultSet.getInt("Seq_in_index"));
                    index.type(StringUtil.trim(resultSet.getString("Index_type")), resultSet.getInt("Non_unique"));
                    indexMap.put(indexName, index);
                }
                String columnName = StringUtil.trim(resultSet.getString("Column_name"));
                if (StringUtil.isNotBlank(columnName)) {
                    index.addColumn(columnName);
                }
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return new ArrayList<>(indexMap.values());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /*
    @Override
    public boolean existIndex(String database, String schema, String indexName) {
        schema = this.scopeOf(database, schema);
        try {
            String sql = "SELECT COUNT(1) FROM SYSCAT.INDEXES WHERE INDSCHEMA = ? AND INDNAME = ?";
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, indexName);
            ResultSet resultSet = statement.executeQuery();
            boolean exist = false;
            if (resultSet.next()) {
                exist = resultSet.getInt(1) > 0;
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return exist;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }
    */
    @Override
    public String selectIndexDefinition(DBIndex object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String indexName = object.getName();
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            return ShellDb2Helper.getIndexDefinition(connection, schema, indexName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 查询表上的普通索引名称。
     *
     * <p>主键与唯一约束的支撑索引会由建表 DDL 里的约束子句自动创建，
     * 转储/传输时若再单独创建一次，DB2 会报「索引已存在」或「列列表已索引」，
     * 因此这里按约束名排除（DB2 默认用约束名命名支撑索引）。</p>
     *
     * @param database  库名称，DB2 忽略
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 普通索引名称列表
     */
    public List<String> selectPlainIndexNames(String database, String schema, String tableName) {
        String scope = this.scopeOf(database, schema);
        String sql = """
                SELECT DISTINCT I.INDNAME
                FROM SYSCAT.INDEXES I
                WHERE I.TABSCHEMA = ?
                  AND I.TABNAME = ?
                  AND I.UNIQUERULE <> 'P'
                  AND I.INDNAME NOT IN (
                      SELECT TC.CONSTNAME
                      FROM SYSCAT.TABCONST TC
                      WHERE TC.TABSCHEMA = I.TABSCHEMA
                        AND TC.TABNAME = I.TABNAME
                        AND TC.TYPE IN ('P', 'U'))
                ORDER BY I.INDNAME
                """;
        this.printSql(sql);
        try {
            Connection connection = this.connection(database, scope);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, scope);
                statement.setString(2, tableName);
                List<String> names = new ArrayList<>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String name = StringUtil.trim(resultSet.getString(1));
                        if (StringUtil.isNotBlank(name)) {
                            names.add(name);
                        }
                    }
                }
                return names;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        schema = this.scopeOf(database, schema);
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        Connection connection = null;
        boolean autoCommit = true;
        try {
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // DB2/JCC 对部分手动事务中的索引 DDL 执行 commit 后仍可能回滚。
            // 索引、触发器和类型 DDL 使用明确的自动提交边界执行。
            connection.setAutoCommit(true);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                statement.clearWarnings();
                // DB2/JCC 在手动事务中用 executeUpdate 执行 CREATE INDEX 可能返回成功
                // 却不真正创建对象；execute 可正确执行索引、触发器、类型等 DDL。
                statement.execute(executableSql);
                this.throwIfDb2DdlWarning(statement);
            }
            if (!autoCommit) {
                connection.setAutoCommit(false);
            }
            IOUtil.close(statement);
        } catch (Exception ex) {
            DBUtil.rollback(connection);
            this.restoreAutoCommitQuietly(connection, autoCommit);
            // 业务异常已带可读文案，不再套一层 ShellException，避免弹窗显示嵌套的类名。
            if (ex instanceof ShellException) {
                throw (ShellException) ex;
            }
            throw new ShellException(ex);
        }
    }

    /**
     * 将 DB2 未创建对象的 warning 转为业务异常，避免界面把未发生的 DDL 当成成功。
     *
     * @param statement 参数
     */
    private void throwIfDb2DdlWarning(Statement statement) throws SQLException {
        SQLWarning warning = statement.getWarnings();
        while (warning != null) {
            if (warning.getErrorCode() == 605
                    || StringUtil.equalsIgnoreCase(warning.getSQLState(), "01550")) {
                throw new ShellException(db2DdlWarningMessage(warning));
            }
            warning = warning.getNextWarning();
        }
    }

    /**
     * 把 SQL0605W/01550 转成可读提示，并从 SQLERRMC 中取出已存在的索引名。
     *
     * @param warning JDBC 警告
     * @return 提示文案
     */
    static String db2DdlWarningMessage(SQLWarning warning) {
        String message = warning == null ? "" : String.valueOf(warning.getMessage());
        Matcher matcher = Pattern.compile("SQLERRMC=([^,]+)", Pattern.CASE_INSENSITIVE).matcher(message);
        String index = matcher.find() ? matcher.group(1).trim() : "";
        return ShellI18nHelper.db2IndexDefinitionExists(index);
    }

    // ===== 触发器 =====

    @Override
    public DBObjects<Db2Trigger> selectTriggers(DBTriggerSelectParam param) {
        try {
            String schema = param.getSchema();
            PreparedStatement statement;
            Connection connection = this.connection(null, schema);
            String actionStatementColumn = param.isFull()
                    ? "A.TEXT AS ACTION_STATEMENT"
                    : "NULL AS ACTION_STATEMENT";
            // 模式为必备条件；表名、触发器名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        A.TRIGNAME AS TRIGGER_NAME,
                        CASE A.TRIGTIME WHEN 'B' THEN 'BEFORE' WHEN 'A' THEN 'AFTER' WHEN 'I' THEN 'INSTEAD OF' ELSE A.TRIGTIME END AS TRIGGER_TYPE,
                        A.TABNAME AS EVENT_OBJECT_TABLE,
                        %s,
                        CASE A.TRIGEVENT WHEN 'I' THEN 'INSERT' WHEN 'U' THEN 'UPDATE' WHEN 'D' THEN 'DELETE' ELSE A.TRIGEVENT END AS EVENT_MANIPULATION,
                        NULL AS DLL
                    FROM
                        SYSCAT.TRIGGERS A
                    WHERE
                        A.TRIGSCHEMA = ?
                    """.formatted(actionStatementColumn));
            if (StringUtil.isNotBlank(param.getTableName())) {
                sql.append(" AND A.TABNAME = ?");
            }
            if (StringUtil.isNotBlank(param.getTriggerName())) {
                sql.append(" AND A.TRIGNAME = ?");
            }
            this.printSql(sql.toString());
            statement = connection.prepareStatement(sql.toString());
            int index = 1;
            statement.setString(index++, schema);
            if (StringUtil.isNotBlank(param.getTableName())) {
                statement.setString(index++, param.getTableName());
            }
            if (StringUtil.isNotBlank(param.getTriggerName())) {
                statement.setString(index, param.getTriggerName());
            }
            ResultSet resultSet = statement.executeQuery();
            DBObjects<Db2Trigger> list = new DBObjects<>();
            while (resultSet.next()) {
                Db2Trigger trigger = new Db2Trigger();
                String name = resultSet.getString("TRIGGER_NAME");
                String type = resultSet.getString("TRIGGER_TYPE");
                String actionStatement = resultSet.getString("ACTION_STATEMENT");
                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
                String manipulation = resultSet.getString("EVENT_MANIPULATION");
                trigger.setName(name);
                trigger.setSchema(schema);
                trigger.setTableName(tableName);
                trigger.setDefinition(param.isFull()
                        ? ShellDb2Helper.fixTiggerDefinition(actionStatement) : "");
                trigger.setPolicy(type.contains("BEFORE") ? "BEFORE" : "AFTER", manipulation);
                list.add(trigger);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (param.isFull()) {
                for (Db2Trigger trigger : list) {
                    trigger.setCreateDefinition(ShellDb2Helper.getTriggerDefinition(connection, schema, trigger.getName()));
                }
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        String scope = this.scopeOf(database, schema);
        return !this.selectTriggers(new DBTriggerSelectParam(scope, scope, triggerName)).isEmpty();
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        String scope = this.scopeOf(database, schema);
        String sql = "DROP TRIGGER " + DBUtil.wrap(scope, triggerName, this.getDialect());
        this.executeTriggerSql(null, scope, List.of(sql));
    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            return ShellDb2Helper.getTriggerDefinition(connection, schema, triggerName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 类型 =====

    @Override
    public List<Db2TypeDefinition> selectTypes(DBTypeSelectParam param) {
        try {
            String scope = param.getScope();
            Connection connection = this.connection(null, scope);
            String sql = """
                    SELECT TYPENAME AS TYPE_NAME, METATYPE AS TYPECODE
                    FROM SYSCAT.DATATYPES
                    WHERE TYPESCHEMA = ?
                      AND METATYPE IN ('T', 'S')
                    ORDER BY TYPENAME
                    """;
            this.printSql(sql);
            List<Db2TypeDefinition> types = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, scope);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        Db2TypeDefinition type = new Db2TypeDefinition();
                        type.setName(resultSet.getString("TYPE_NAME"));
                        type.setSchema(scope);
                        type.setObjectType(resultSet.getString("TYPECODE"));
                        types.add(type);
                    }
                }
            }
            String typeName = param.getTypeName();
            List<Db2TypeDefinition> matched = types;
            if (StringUtil.isNotBlank(typeName)) {
                matched = types.stream()
                        .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), typeName))
                        .toList();
            }
            // 创建语句是类型设计、showCreateType 以及克隆/重命名的直接输入，必须在此补齐；
            // 只对匹配项查询，单个类型的 existType 不会付出全量代价
            for (Db2TypeDefinition type : matched) {
                type.setCreateDefinition(
                        ShellDb2Helper.getTypeDefinition(connection, scope, type.getName()));
            }
            return matched;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existType(DBType object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String typeName = object.getName();
        String scope = this.scopeOf(database, schema);
        return !this.selectTypes(new DBTypeSelectParam(scope, scope, typeName)).isEmpty();
    }

    @Override
    public void createType(DBType type) {
        this.executeTypeSql(type.getDbName(), type.getSchema(), List.of(type.getCreateDefinition()));
    }

    @Override
    public void alertType(DBType type) {
        if (type == null || StringUtil.isBlank(type.getCreateDefinition())) {
            throw new ShellException("Type definition is empty");
        }
        // DB2 的类型只有「模式.名称」两段名，拼三段名会得到 DROP TYPE null."SCHEMA"
        String scope = this.scopeOf(type.getDbName(), type.getSchema());
        this.executeTypeSql(type.getDbName(), scope, List.of(
                "DROP TYPE " + DBUtil.wrap(scope, type.getName(), this.getDialect()),
                type.getCreateDefinition()));
    }

    @Override
    public void renameType(DBRenameParam entry) {
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        String oldName = entry.getName();
        String newName = entry.getNewName();
        String definition = this.showCreateType(this.type(dbName, schema, oldName));
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Type definition not found: " + oldName);
        }
        String newDefinition = ShellTypeHelper.renameDefinition(definition, newName);
        try {
            this.executeTypeSql(dbName, schema, List.of(
                    "DROP TYPE " + DBUtil.wrap(this.scopeOf(dbName, schema), oldName, this.getDialect()),
                    newDefinition));
        } catch (Exception ex) {
            // DROP 与 CREATE 不在同一事务，创建失败时尽量恢复旧类型
            ShellException error = new ShellException(
                    "Rename type failed: " + oldName + " -> " + newName + ": " + ex.getMessage());
            error.initCause(ex);
            try {
                this.executeTypeSql(dbName, schema, List.of(definition));
            } catch (Exception restoreEx) {
                error.addSuppressed(restoreEx);
            }
            throw error;
        }
    }

    @Override
    public void cloneType(DBCloneParam entry) {
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        String newName = entry.getNewName();
        String oldName = entry.getName();
        String definition = this.showCreateType(this.type(dbName, schema, oldName));
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Type definition not found: " + oldName);
        }
        this.executeTypeSql(dbName, schema, List.of(
                ShellTypeHelper.renameDefinition(definition, newName)));
    }

    @Override
    public void dropType(DBType definition) {
        String scope = this.scopeOf(definition.getDbName(), definition.getSchema());
        String sql = "DROP TYPE " + DBUtil.wrap(scope, definition.getName(), this.getDialect());
        this.executeTypeSql(null, scope, List.of(sql));
    }

    @Override
    public String showCreateType(DBType object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String typeName = object.getName();
        // 旧实现：全量查询再逐个比对名称，触发全库类型的定义查询；原文注释保留待清理
        // for (Db2TypeDefinition type : this.selectTypes(new DBTypeSelectParam(database, schema))) {
        //     if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) { ... }
        // }
        // 只查目标类型，避免为单个类型拉全库定义
        DBTypeSelectParam param = new DBTypeSelectParam(database, schema, typeName);
        for (Db2TypeDefinition type : this.selectTypes(param)) {
            String definition = type.getCreateDefinition();
            String body = type.getBodyDefinition();
            if (StringUtil.isNotBlank(body)) {
                definition = definition + "\n" + body;
            }
            return ShellTypeHelper.stripTerminator(definition);
        }
        return null;
    }

    // ===== 序列 =====

    /**
     * 序列 RESTART 缓存键。
     *
     * @param schema       作用域
     * @param sequenceName 序列名
     * @return 缓存键
     */
    private static String sequenceRestartKey(String schema, String sequenceName) {
        return (schema == null ? "" : schema) + "." + (sequenceName == null ? "" : sequenceName);
    }

    /**
     * 读取序列当前值：本客户端 RESTART 过的值优先，否则用目录值（DB2 为 START）。
     *
     * @param dbName       库名
     * @param schema       模式
     * @param sequenceName 序列名
     * @param catalogValue 目录回读值
     * @return 当前值
     */
    private BigInteger sequenceCurrentValue(String dbName, String schema, String sequenceName, BigInteger catalogValue) {
        if (StringUtil.isBlank(sequenceName)) {
            return catalogValue;
        }
        String scope = this.scopeOf(dbName, schema);
        BigInteger restarted = this.sequenceRestartValues.get(sequenceRestartKey(scope, sequenceName));
        return restarted == null ? catalogValue : restarted;
    }

    @Override
    public Db2Sequence selectSequence(DBSequenceSelectParam param) {
        String schema = this.scopeOf(param.getDbName(), param.getSchema());
        String sequenceName = param.getSequenceName();
        try {
            PreparedStatement statement;
            Connection connection = this.connection(null, schema);
            String sql = """
                    SELECT
                        SEQSCHEMA AS SEQUENCE_OWNER,
                        MINVALUE AS MIN_VALUE,
                        MAXVALUE AS MAX_VALUE,
                        CACHE AS CACHE_SIZE,
                        CYCLE AS CYCLE_FLAG,
                        "ORDER" AS ORDER_FLAG,
                        INCREMENT AS INCREMENT_BY,
                        START AS CURRENT_VALUE,
                        NULL AS DLL
                    FROM
                        SYSCAT.SEQUENCES
                    WHERE
                        SEQSCHEMA = ?
                    AND
                        SEQNAME = ?
                    """;
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, sequenceName);
            ResultSet resultSet = statement.executeQuery();
            Db2Sequence sequence = new Db2Sequence();
            sequence.setName(sequenceName);
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String createDefinition = ShellDb2Helper.getSequenceDefinition(connection, schema, sequenceName);
                String cycleFlag = resultSet.getString("CYCLE_FLAG");
                String orderFlag = resultSet.getString("ORDER_FLAG");
                sequence.setSchema(schema);
                sequence.setMinVal(sequenceNumber(resultSet, "MIN_VALUE"));
                sequence.setMaxVal(sequenceNumber(resultSet, "MAX_VALUE"));
                sequence.setCacheSize(sequenceNumber(resultSet, "CACHE_SIZE"));
                sequence.setCurrentVal(this.sequenceCurrentValue(param.getDbName(), schema, sequenceName,
                        sequenceNumber(resultSet, "CURRENT_VALUE")));
                sequence.setIncrementBy(sequenceNumber(resultSet, "INCREMENT_BY"));
                sequence.setCreateDefinition(createDefinition);
                sequence.setCycle(StringUtil.equalsIgnoreCase("Y", cycleFlag));
                sequence.setOrder(StringUtil.equalsIgnoreCase("Y", orderFlag));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 对象不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            return sequence;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public DBObjects<Db2Sequence> selectSequences(DBSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
            PreparedStatement statement;
            Connection connection = this.connection(null, schema);
            String sql = """
                    SELECT
                        SEQSCHEMA AS SEQUENCE_OWNER,
                        SEQNAME AS SEQUENCE_NAME,
                        MINVALUE AS MIN_VALUE,
                        MAXVALUE AS MAX_VALUE,
                        CACHE AS CACHE_SIZE,
                        CYCLE AS CYCLE_FLAG,
                        "ORDER" AS ORDER_FLAG,
                        INCREMENT AS INCREMENT_BY,
                        START AS CURRENT_VALUE,
                        NULL AS DLL
                    FROM
                        SYSCAT.SEQUENCES
                    WHERE
                        SEQSCHEMA = ?
                    """;
            // 序列名按参数可选收窄
            String sequenceName = param.getSequenceName();
            if (StringUtil.isNotBlank(sequenceName)) {
                sql += " AND SEQNAME = ?";
            }
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(sequenceName)) {
                statement.setString(2, sequenceName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBObjects<Db2Sequence> list = new DBObjects<>();
            while (resultSet.next()) {
                Db2Sequence sequence = new Db2Sequence();
                String name = resultSet.getString("SEQUENCE_NAME");
                String cycleFlag = resultSet.getString("CYCLE_FLAG");
                String orderFlag = resultSet.getString("ORDER_FLAG");
                sequence.setName(name);
                sequence.setSchema(schema);
                sequence.setMinVal(sequenceNumber(resultSet, "MIN_VALUE"));
                sequence.setMaxVal(sequenceNumber(resultSet, "MAX_VALUE"));
                sequence.setCacheSize(sequenceNumber(resultSet, "CACHE_SIZE"));
                sequence.setCurrentVal(this.sequenceCurrentValue(param.getDbName(), schema, name,
                        sequenceNumber(resultSet, "CURRENT_VALUE")));
                sequence.setIncrementBy(sequenceNumber(resultSet, "INCREMENT_BY"));
                sequence.setCycle(StringUtil.equalsIgnoreCase("Y", cycleFlag));
                sequence.setOrder(StringUtil.equalsIgnoreCase("Y", orderFlag));
                list.add(sequence);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (param.isFull()) {
                for (Db2Sequence sequence : list) {
                    sequence.setCreateDefinition(ShellDb2Helper.getSequenceDefinition(
                            connection, schema, sequence.getName()));
                }
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existAutoIncrement(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Connection connection = this.connection(null, schema);
            boolean exist = false;
            String sql = "SELECT * FROM " + DBUtil.wrap(schema, tableName, this.getDialect()) + " WHERE 1=0";
            this.printSql(sql);
            Statement stmt = connection.createStatement();
            ResultSet resultSet = stmt.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            ResultSetMetaData rsmd = resultSet.getMetaData();
            for (int i = 1; i <= rsmd.getColumnCount(); i++) {
                if (rsmd.isAutoIncrement(i)) {
                    exist = true;
                    break;
                }
            }
            return exist;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        try {
            ShellSequenceUtil.validateSequence((DBSequence) param.getSequence());
            String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, Db2SequenceCreateSqlGenerator.class);
            this.printSql(sql);
            Statement statement = this.connection(null, param.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        ShellSequenceUtil.validateSequence((DBSequence) param.getSequence());
        DBSequenceAlertParam<Db2Sequence> p = new DBSequenceAlertParam<>(param.getDbName(), param.getSchema());
        p.setSequence((Db2Sequence) param.getSequence());
        if (p.getSequenceName() != null) {
            p.setOriginalSequence((Db2Sequence) this.selectSequence(
                    new DBSequenceSelectParam(param.getDbName(), param.getSchema(), p.getSequenceName())));
        }
        p.setRestartSupported(this.supportsSequenceRestart());
        this.alertSequenceInternal(p);
        // RESTART WITH 已落库，但 DB2 目录在序列首次 NEXT VALUE 前不会反映新值，
        // 记住本客户端写入的当前值供设计页保存后立即回显。
        BigInteger currentVal = p.getSequence().getCurrentVal();
        Db2Sequence original = p.getOriginalSequence();
        if (currentVal != null
                && (original == null || !Objects.equals(currentVal, original.getCurrentVal()))) {
            String scope = this.scopeOf(param.getDbName(), param.getSchema());
            this.sequenceRestartValues.put(sequenceRestartKey(scope, p.getSequenceName()), currentVal);
        }
    }

    /**
     * 修改序列
     *
     * @param param 参数
     */
    private void alertSequenceInternal(DBSequenceAlertParam<Db2Sequence> param) {
        Connection connection = null;
        try {
            String schema = param.getSchema();
            List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, Db2SequenceAlertSqlGenerator.class);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            connection = this.connection(null, schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                statement.executeUpdate(executableSql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    @Override
    public void renameSequence(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldSequenceName = entry.getName();
        String newSequenceName = entry.getNewName();
        schema = this.scopeOf(database, schema);
        try {
            this.cloneSequence(new DBCloneParam(database, schema, oldSequenceName, newSequenceName, false));
            Db2Sequence sequence = new Db2Sequence();
            sequence.setSchema(schema);
            sequence.setName(oldSequenceName);
            this.dropSequence(sequence);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneSequence(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String sequenceName = entry.getName();
        String newSequenceName = entry.getNewName();
        String sql = this.showCreateSequence(this.sequence(null, schema, sequenceName));
        try {
            sql = sql.replace("SEQUENCE " + DBUtil.wrap(sequenceName, this.getDialect()), "SEQUENCE " + DBUtil.wrap(newSequenceName, this.getDialect()));
            sql = sql.replace("SEQUENCE " + DBUtil.wrap(schema, sequenceName, this.getDialect()), "SEQUENCE " + DBUtil.wrap(schema, newSequenceName, this.getDialect()));
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropSequence(DBSequence sequence) throws SQLException {
            String sql = "DROP SEQUENCE " + DBUtil.wrap(sequence.getSchema(), sequence.getName(), this.getDialect());
        try {
            this.printSql(sql);
            Statement statement = this.getConnManager().getConnection(sequence.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            String scope = this.scopeOf(sequence.getDbName(), sequence.getSchema());
            this.sequenceRestartValues.remove(sequenceRestartKey(scope, sequence.getName()));
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        String database = sequence.getDbName();
        String schema = sequence.getSchema();
        String sequenceName = sequence.getName();
        try {
            Connection connection = this.connection(database, schema);
            return ShellDb2Helper.getSequenceDefinition(connection, schema, sequenceName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public long sequenceSize(String dbName, String schema) {
        int size = 0;
        try {
            Connection connection = this.connection(dbName, schema);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        SYSCAT.SEQUENCES
                    WHERE
                        SEQSCHEMA = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            if (resultSet.next()) {
                size = resultSet.getInt(1);
            }
            IOUtil.close(resultSet);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return size;
    }

    // ===== 例程（函数/过程） =====

    @Override
    public Db2Function selectFunction(DBFunctionSelectParam entry) {
            String schema = entry.getSchema();
            String functionName = entry.getFunctionName();
        String specificName = entry.getSpecificName();
        try {
            String sql = """
                    SELECT
                        -- DB2 LUW 的 SYSCAT.ROUTINES 没有 AGGREGATE/PIPELINED 列，也不支持此类例程特性
                        'NO' AS AGGREGATE,
                        'NO' AS PIPELINED,
                        CASE R.DETERMINISTIC WHEN 'Y' THEN 'YES' ELSE 'NO' END AS DETERMINISTIC,
                        NULL AS "SECURITY_TYPE",
                        R.SPECIFICNAME AS "SPECIFIC_NAME",
                        NULL AS DLL
                    FROM
                        SYSCAT.ROUTINES R
                    WHERE
                        R.ROUTINESCHEMA = ?
                    AND
                        R.ROUTINENAME = ?
                    AND
                        R.ROUTINETYPE = 'F'
                    AND
                        -- 过滤隐式类型自动生成的系统函数（ORIGIN=S/T/R，TEXT 为空），
                        -- 否则按名打开会拿到空定义；只保留用户定义函数
                        R.ORIGIN IN ('A', 'E', 'Q', 'U')
                    """;
            // 指定 SPECIFICNAME 时精确到一个重载，避免同名重载混淆
            if (StringUtil.isNotBlank(specificName)) {
                sql += " AND R.SPECIFICNAME = ?";
            }
            // 同名重载时取字典序第一个，与 DDL/参数查询口径一致
            sql += " ORDER BY R.SPECIFICNAME FETCH FIRST 1 ROW ONLY";
            this.printSql(sql);
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, functionName);
            if (StringUtil.isNotBlank(specificName)) {
                statement.setString(3, specificName);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            Db2Function function = new Db2Function();
            function.setSchema(schema);
            function.setName(functionName);
            // 遍历结果集
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                // 以目录中的 SPECIFICNAME 为准，保证 DDL、参数、删除取同一重载
                String specific = resultSet.getString("SPECIFIC_NAME");
                if (StringUtil.isBlank(specific)) {
                    specific = specificName;
                }
                function.setSpecificName(specific);
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = entry.isFull()
                        ? ShellDb2Helper.getFunctionDefinition(connection, schema, functionName, specific) : "";
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                String characteristic = "";
                if (entry.isFull()) {
                    DBRoutineParamSelectParam paramSelect = new DBRoutineParamSelectParam(null, schema, functionName, "FUNCTION");
                    paramSelect.setSpecificName(specific);
                    List<Db2RoutineParam> params = this.listRoutineParam(paramSelect);
                    function.setParams(params);
                }
                String definition = routineBody(createDefinition);
                characteristic = this.appendCharacteristicFromDefinition(characteristic, createDefinition, "PARALLEL_ENABLE");
                characteristic = this.appendCharacteristicFromDefinition(characteristic, createDefinition, "RESULT_CACHE");
                characteristic = this.appendCharacteristicFromDefinition(characteristic, createDefinition, "AGGREGATE");
                characteristic = this.appendCharacteristicFromDefinition(characteristic, createDefinition, "PIPELINED");
                characteristic = this.appendCharacteristicFromDefinition(characteristic, createDefinition, "DETERMINISTIC");
                if (StringUtil.equalsIgnoreCase("YES", aggregate)) {
                    characteristic = appendCharacteristicIfMissing(characteristic, "AGGREGATE");
                }
                if (StringUtil.equalsIgnoreCase("YES", pipelined)) {
                    characteristic = appendCharacteristicIfMissing(characteristic, "PIPELINED");
                }
                if (StringUtil.equalsIgnoreCase("YES", deterministic)) {
                    characteristic = appendCharacteristicIfMissing(characteristic, "DETERMINISTIC");
                }
                if (StringUtil.isNotBlank(characteristic)) {
                    function.setCharacteristic(characteristic);
                }
                // 【已取代】DB2 LUW 例程无 AUTHID / SQL SECURITY 子句，安全性控件已从高级面板移除；
                // 目录查询恒为 NULL，此回退解析永远得不到值，保留调用仅为兼容旧签名，见 parseSecurityType 注释。
                // if (StringUtil.isBlank(securityType) && entry.isFull()) {
                //     securityType = this.parseSecurityType(createDefinition);
                // }
                function.setSchema(schema);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setCreateDefinition(createDefinition);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 对象不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            return function;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<Db2Function> selectFunctions(DBFunctionSelectParam entry) {
            String schema = entry.getSchema();
            String functionName = entry.getFunctionName();
        try {
            List<Db2Function> list = new ArrayList<>();
            String sql = """
                    SELECT
                        -- DB2 LUW 的 SYSCAT.ROUTINES 没有 AGGREGATE/PIPELINED 列，也不支持此类例程特性
                        'NO' AS AGGREGATE,
                        'NO' AS PIPELINED,
                        CASE R.DETERMINISTIC WHEN 'Y' THEN 'YES' ELSE 'NO' END AS DETERMINISTIC,
                        NULL AS "SECURITY_TYPE",
                        R.ROUTINENAME AS "ROUTINE_NAME",
                        R.SPECIFICNAME AS "SPECIFIC_NAME",
                        NULL AS DLL
                    FROM
                        SYSCAT.ROUTINES R
                    WHERE
                        R.ROUTINESCHEMA = ?
                    AND
                        R.ROUTINETYPE = 'F'
                    AND
                        -- 过滤隐式类型自动生成的系统函数（ORIGIN=S/T/R，TEXT 为空），
                        -- 否则函数树会列出无法查看/克隆的伪函数，只保留用户定义函数
                        R.ORIGIN IN ('A', 'E', 'Q', 'U')
                    """;
            // 函数名按参数可选收窄
            if (StringUtil.isNotBlank(functionName)) {
                sql += " AND R.ROUTINENAME = ?";
            }
            this.printSql(sql);
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(functionName)) {
                statement.setString(2, functionName);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                Db2Function function = new Db2Function();
                String name = resultSet.getString("ROUTINE_NAME");
                function.setSpecificName(resultSet.getString("SPECIFIC_NAME"));
                String securityType = resultSet.getString("SECURITY_TYPE");
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (StringUtil.equalsIgnoreCase("YES", aggregate)) {
                    characteristic.append(",AGGREGATE");
                }
                if (StringUtil.equalsIgnoreCase("YES", pipelined)) {
                    characteristic.append(",PIPELINED");
                }
                if (StringUtil.equalsIgnoreCase("YES", deterministic)) {
                    characteristic.append(",DETERMINISTIC");
                }
                if (!characteristic.isEmpty()) {
                    function.setCharacteristic(characteristic.substring(1));
                }
                function.setName(name);
                function.setSchema(schema);
                function.setDefinition("");
                function.setSecurityType(securityType);
                list.add(function);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (entry.isFull()) {
                for (Db2Function function : list) {
                    String createDefinition = ShellDb2Helper.getFunctionDefinition(
                            connection, schema, function.getName(), function.getSpecificName());
                    DBRoutineParamSelectParam paramSelect = new DBRoutineParamSelectParam(null, schema, function.getName(), "FUNCTION");
                    paramSelect.setSpecificName(function.getSpecificName());
                    function.setParams(this.listRoutineParam(paramSelect));
                    function.setDefinition(routineBody(createDefinition));
                    function.setCreateDefinition(createDefinition);
                    String characteristic = function.getCharacteristic();
                    if (StringUtil.contains(createDefinition, "PARALLEL_ENABLE")) {
                        characteristic = appendCharacteristic(characteristic, "PARALLEL_ENABLE");
                    }
                    if (StringUtil.contains(createDefinition, "RESULT_CACHE")) {
                        characteristic = appendCharacteristic(characteristic, "RESULT_CACHE");
                    }
                    function.setCharacteristic(characteristic);
                }
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public Db2Procedure selectProcedure(DBProcedureSelectParam param) {
        String specificName = param.getSpecificName();
        try {
            String schema = param.getSchema();
            String produceName = param.getProcedureName();
            String sql = """
                    SELECT
                        -- DB2 LUW 的 SYSCAT.ROUTINES 没有 AGGREGATE/PIPELINED 列，也不支持此类例程特性
                        'NO' AS AGGREGATE,
                        'NO' AS PIPELINED,
                        CASE R.DETERMINISTIC WHEN 'Y' THEN 'YES' ELSE 'NO' END AS DETERMINISTIC,
                        NULL AS "SECURITY_TYPE",
                        R.SPECIFICNAME AS "SPECIFIC_NAME",
                        NULL AS DLL
                    FROM
                        SYSCAT.ROUTINES R
                    WHERE
                        R.ROUTINESCHEMA = ?
                    AND
                        R.ROUTINENAME = ?
                    AND
                        R.ROUTINETYPE = 'P'
                    """;
            if (StringUtil.isNotBlank(specificName)) {
                sql += " AND R.SPECIFICNAME = ?";
            }
            // 同名重载时取字典序第一个，与 DDL/参数查询口径一致
            sql += " ORDER BY R.SPECIFICNAME FETCH FIRST 1 ROW ONLY";
            this.printSql(sql);
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, produceName);
            if (StringUtil.isNotBlank(specificName)) {
                statement.setString(3, specificName);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            Db2Procedure procedure = new Db2Procedure();
            procedure.setSchema(schema);
            procedure.setName(produceName);
            // 遍历结果集
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String rowSpecificName = resultSet.getString("SPECIFIC_NAME");
                procedure.setSpecificName(rowSpecificName);
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = param.isFull()
                        ? ShellDb2Helper.getProcedureDefinition(connection, schema, produceName, rowSpecificName) : "";
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    DBRoutineParamSelectParam paramSelect = new DBRoutineParamSelectParam(null, schema, produceName, "PROCEDURE");
                    paramSelect.setSpecificName(rowSpecificName);
                    List<Db2RoutineParam> params = this.listRoutineParam(paramSelect);
                    procedure.setParams(params);
                }
                String definition = routineBody(createDefinition);
                if (StringUtil.contains(createDefinition, "PARALLEL_ENABLE")) {
                    characteristic.append(",PARALLEL_ENABLE");
                }
                if (StringUtil.contains(createDefinition, "RESULT_CACHE")) {
                    characteristic.append(",RESULT_CACHE");
                }
                if (StringUtil.equalsIgnoreCase("YES", aggregate)) {
                    characteristic.append(",AGGREGATE");
                }
                if (StringUtil.equalsIgnoreCase("YES", pipelined)) {
                    characteristic.append(",PIPELINED");
                }
                if (StringUtil.equalsIgnoreCase("YES", deterministic)) {
                    characteristic.append(",DETERMINISTIC");
                }
                if (!characteristic.isEmpty()) {
                    procedure.setCharacteristic(characteristic.substring(1));
                }
                procedure.setSchema(schema);
                procedure.setDefinition(definition);
                procedure.setSecurityType(securityType);
                procedure.setCreateDefinition(createDefinition);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 对象不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            return procedure;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<Db2Procedure> selectProcedures(DBProcedureSelectParam param) {
        try {
            String schema = param.getSchema();
            List<Db2Procedure> list = new ArrayList<>();
            String procedureName = param.getProcedureName();
            String sql = """
                    SELECT
                        -- DB2 LUW 的 SYSCAT.ROUTINES 没有 AGGREGATE/PIPELINED 列，也不支持此类例程特性
                        'NO' AS AGGREGATE,
                        'NO' AS PIPELINED,
                        CASE R.DETERMINISTIC WHEN 'Y' THEN 'YES' ELSE 'NO' END AS DETERMINISTIC,
                        NULL AS "SECURITY_TYPE",
                        R.ROUTINENAME AS "ROUTINE_NAME",
                        R.SPECIFICNAME AS "SPECIFIC_NAME",
                        NULL AS DLL
                    FROM
                        SYSCAT.ROUTINES R
                    WHERE
                        R.ROUTINESCHEMA = ?
                    AND
                        R.ROUTINETYPE = 'P'
                    """;
            // 过程名按参数可选收窄
            if (StringUtil.isNotBlank(procedureName)) {
                sql += " AND R.ROUTINENAME = ?";
            }
            this.printSql(sql);
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(procedureName)) {
                statement.setString(2, procedureName);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                Db2Procedure procedure = new Db2Procedure();
                String name = resultSet.getString("ROUTINE_NAME");
                procedure.setSpecificName(resultSet.getString("SPECIFIC_NAME"));
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (StringUtil.equalsIgnoreCase("YES", aggregate)) {
                    characteristic.append(",AGGREGATE");
                }
                if (StringUtil.equalsIgnoreCase("YES", pipelined)) {
                    characteristic.append(",PIPELINED");
                }
                if (StringUtil.equalsIgnoreCase("YES", deterministic)) {
                    characteristic.append(",DETERMINISTIC");
                }
                if (!characteristic.isEmpty()) {
                    procedure.setCharacteristic(characteristic.substring(1));
                }
                procedure.setName(name);
                procedure.setSchema(schema);
                procedure.setDefinition("");
                procedure.setSecurityType(securityType);
                list.add(procedure);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (param.isFull()) {
                for (Db2Procedure procedure : list) {
                    String createDefinition = ShellDb2Helper.getProcedureDefinition(
                            connection, schema, procedure.getName(), procedure.getSpecificName());
                    DBRoutineParamSelectParam paramSelect = new DBRoutineParamSelectParam(null, schema, procedure.getName(), "PROCEDURE");
                    paramSelect.setSpecificName(procedure.getSpecificName());
                    procedure.setParams(this.listRoutineParam(paramSelect));
                    procedure.setDefinition(routineBody(createDefinition));
                    procedure.setCreateDefinition(createDefinition);
                    String characteristic = procedure.getCharacteristic();
                    if (StringUtil.contains(createDefinition, "PARALLEL_ENABLE")) {
                        characteristic = appendCharacteristic(characteristic, "PARALLEL_ENABLE");
                    }
                    if (StringUtil.contains(createDefinition, "RESULT_CACHE")) {
                        characteristic = appendCharacteristic(characteristic, "RESULT_CACHE");
                    }
                    procedure.setCharacteristic(characteristic);
                }
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<Db2RoutineParam> listRoutineParam(DBRoutineParamSelectParam entry) throws Exception {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String routineName = entry.getRoutineName();
        String routineType = entry.getRoutineType();
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(null, schema);
            boolean function = routineType != null && routineType.toUpperCase(Locale.ROOT).startsWith("F");
            String routineKind = function ? "F" : "P";
            // DB2 允许同名例程（重载），SPECIFICNAME 才是同一模式下的唯一标识。
            // DDL 查询（ShellDb2Helper#buildRoutineDefinition）取字典序第一个 SPECIFICNAME，
            // 这里必须用同一个 SPECIFICNAME 取参数，否则会把所有重载的参数合并成一份，
            // 造成设计页回显重复、保存时报参数重名。
            String specificName = entry.getSpecificName();
            if (StringUtil.isBlank(specificName)) {
                specificName = ShellDb2Helper.firstRoutineSpecificName(connection, schema, routineName, routineKind);
            }
            if (StringUtil.isBlank(specificName)) {
                return Collections.emptyList();
            }
            // SYSCAT.ROUTINEPARMS 没有 Oracle 的 MODE、ROUTINETYPE 列：
            // 例程类型通过关联 SYSCAT.ROUTINES 的 ROUTINETYPE 过滤，
            // 参数方向（IN/OUT/IN OUT）改由驱动元数据提供。
            String sql = """
                    SELECT
                        P.ORDINAL AS POSITION,
                        P.ROWTYPE AS PARAM_ROWTYPE,
                        P.TYPENAME AS DATA_TYPE,
                        P.LENGTH AS DATA_SIZE,
                        P.SCALE AS DIGITS,
                        P.PARMNAME AS PARAMETER_NAME,
                        P.DEFAULT AS DEFAULT_VALUE,
                        NULL AS CHARACTER_SET_NAME
                    FROM
                        SYSCAT.ROUTINEPARMS P
                    JOIN
                        SYSCAT.ROUTINES R
                    ON
                        R.ROUTINESCHEMA = P.ROUTINESCHEMA
                    AND
                        R.ROUTINENAME = P.ROUTINENAME
                    AND
                        R.SPECIFICNAME = P.SPECIFICNAME
                    WHERE
                        P.ROUTINESCHEMA = ?
                    AND
                        P.ROUTINENAME = ?
                    AND
                        R.ROUTINETYPE = ?
                    AND
                        P.SPECIFICNAME = ?
                    AND
                        P.ORDINAL >= 0
                    ORDER BY
                        P.ORDINAL
                    """;
            List<Db2RoutineParam> params = new ArrayList<>();
            // DB2 JCC 不返回函数的参数方向元数据，函数参数方向改为解析 SYSCAT.ROUTINES.TEXT
            // 的 CREATE 语句参数列表（编译型 SQL 标量函数支持 OUT/INOUT）；
            // 过程仍优先读驱动元数据，元数据不可用时同样回退到 DDL 解析。
            Map<Integer, String> modes = this.routineParamModes(connection, schema, routineName);
            if (function) {
                String routineText = this.routineText(connection, schema, routineName, routineKind, specificName);
                Map<Integer, String> ddlModes = ShellDb2Helper.parseRoutineParamModes(routineText);
                if (!ddlModes.isEmpty()) {
                    modes = ddlModes;
                }
            }
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, routineName);
            statement.setString(3, routineKind);
            statement.setString(4, specificName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                int position = resultSet.getInt("POSITION");
                String rowType = resultSet.getString("PARAM_ROWTYPE");
                // DB2 把标量函数的返回值存成 ORDINAL=0 / ROWTYPE='C' 的一行，
                // 设计页需要它来回填 RETURNS；表函数 ORDINAL=0 的其它行只是行类型描述，
                // 过程则根本没有返回行，均不能当成入参或返回值。
                if (position == 0 && !(function && "C".equalsIgnoreCase(rowType))) {
                    continue;
                }
                Db2RoutineParam param = new Db2RoutineParam();
                param.setValue(resultSet.getString("DEFAULT_VALUE"));
                param.setSize(resultSet.getInt("DATA_SIZE"));
                param.setDigits(resultSet.getInt("DIGITS"));
                param.setPosition(position);
                param.setType(resultSet.getString("DATA_TYPE"));
                param.setName(resultSet.getString("PARAMETER_NAME"));
                // Db2Function#setParams 以 position=0 + OUT 识别返回值参数。
                param.setMode(position == 0 ? "OUT" : modes.getOrDefault(position, "IN"));
                param.setCharset(resultSet.getString("CHARACTER_SET_NAME"));
                params.add(param);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(params);
            return params;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return Collections.emptyList();
    }

    /**
     * 读取例程在 SYSCAT.ROUTINES.TEXT 中的完整 CREATE 语句。
     *
     * @param connection   连接
     * @param schema       模式名称
     * @param routineName  例程名称
     * @param routineKind  例程类型（F/P）
     * @param specificName 唯一名称
     * @return CREATE 语句，不存在或失败时返回空串
     */
    private String routineText(Connection connection, String schema, String routineName,
                               String routineKind, String specificName) {
        String sql = "SELECT TEXT FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = ? "
                + "AND ROUTINENAME = ? AND ROUTINETYPE = ? AND SPECIFICNAME = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, routineName);
            statement.setString(3, routineKind);
            statement.setString(4, specificName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return StringUtil.blankToDefault(resultSet.getString(1), "");
                }
            }
        } catch (Exception ex) {
            JulLog.debug("read db2 routine text failed: {}", ex.getMessage());
        }
        return "";
    }

    /**
     * 读取过程参数的方向（IN/OUT/IN OUT）。
     * <p>
     * DB2 的 SYSCAT.ROUTINEPARMS 不记录参数方向，只能通过驱动的
     * {@link DatabaseMetaData#getProcedureColumns} 获取；元数据不可用时
     * 统一按输入参数处理。
     *
     * @param connection  连接
     * @param schema      模式名称
     * @param routineName 过程名称
     * @return 参数序号与方向的映射
     */
    private Map<Integer, String> routineParamModes(Connection connection, String schema, String routineName) {
        Map<Integer, String> modes = new HashMap<>();
        try {
            DatabaseMetaData metaData = connection.getMetaData();
            try (ResultSet resultSet = metaData.getProcedureColumns(null, schema, routineName, null)) {
                while (resultSet.next()) {
                    int position = resultSet.getInt("ORDINAL_POSITION");
                    String mode = switch (resultSet.getInt("COLUMN_TYPE")) {
                        case DatabaseMetaData.procedureColumnIn -> "IN";
                        case DatabaseMetaData.procedureColumnOut -> "OUT";
                        // 与参数模式下拉选项保持一致，生成 DDL 时再转成 DB2 的 INOUT 关键字
                        case DatabaseMetaData.procedureColumnInOut -> "IN/OUT";
                        case DatabaseMetaData.procedureColumnReturn -> "OUT";
                        case DatabaseMetaData.procedureColumnResult -> null;
                        default -> null;
                    };
                    if (mode != null && position > 0) {
                        modes.putIfAbsent(position, mode);
                    }
                }
            }
        } catch (Exception ex) {
            // 驱动不支持或过程不存在时，保持默认的输入方向
            JulLog.debug("read db2 routine param modes failed: {}", ex.getMessage());
        }
        return modes;
    }

    /**
     * routineBody
     *
     * @param createDefinition 参数
     * @return 结果
     */
    private static String routineBody(String createDefinition) {
        return ShellDb2Helper.extractRoutineBody(createDefinition);
    }

    /**
     * appendCharacteristic
     *
     * @param characteristic 参数
     * @param value 值
     * @return 结果
     */
    private static String appendCharacteristic(String characteristic, String value) {
        return StringUtil.isBlank(characteristic) ? value : characteristic + "," + value;
    }

    /**
     * appendCharacteristicIfMissing
     *
     * @param characteristic 参数
     * @param value 值
     * @return 结果
     */
    private static String appendCharacteristicIfMissing(String characteristic, String value) {
        if (StringUtil.containsIgnoreCase(characteristic, value)) {
            return characteristic;
        }
        return appendCharacteristic(characteristic, value);
    }

    /**
     * appendCharacteristicFromDefinition
     *
     * @param characteristic 参数
     * @param definition 定义对象
     * @param value 值
     * @return 结果
     */
    private static String appendCharacteristicFromDefinition(String characteristic, String definition, String value) {
        if (StringUtil.containsIgnoreCase(definition, value)) {
            return appendCharacteristicIfMissing(characteristic, value);
        }
        return characteristic;
    }

    // 【已取代】DB2 LUW 的 CREATE FUNCTION/PROCEDURE 不接受 Oracle 的 AUTHID 或
    // ANSI 的 SQL SECURITY 子句（真库 11.5.8 实测均报 SQLCODE=-104），SYSCAT.ROUTINES
    // 也没有可写的安全属性列；安全性下拉框已从函数/过程高级面板移除，本解析再无调用方。
    // 整段保留仅作历史参考，见 tabs/db2/{function,procedure}/*AdvancedController。
    //    private static String parseSecurityType(String definition) {
    //        if (StringUtil.containsIgnoreCase(definition, "AUTHID")
    //                || StringUtil.containsIgnoreCase(definition, "BEQUEATH")) {
    //            if (StringUtil.containsIgnoreCase(definition, "CURRENT_USER")) {
    //                return "CURRENT_USER";
    //            }
    //            if (StringUtil.containsIgnoreCase(definition, "DEFINER")) {
    //                return "DEFINER";
    //            }
    //        }
    //        return null;
    //    }

    /**
     * assertFunctionValid
     *
     * @param connection 连接
     * @param schema 模式名称，可为空
     * @param functionName 函数名称
     */
    private void assertFunctionValid(Connection connection, String schema, String functionName) throws SQLException {
        String sql = """
                SELECT VALID
                FROM SYSCAT.ROUTINES
                WHERE ROUTINESCHEMA = ?
                AND ROUTINENAME = ?
                AND ROUTINETYPE = 'F'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, functionName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next() || !"Y".equalsIgnoreCase(resultSet.getString("VALID"))) {
                    throw new ShellException("Db2 function compilation failed: " + schema + "." + functionName);
                }
            }
        }
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        try {
            Db2Function function = (Db2Function) param.getFunction();
            if (function == null || StringUtil.isBlank(function.getReturnType())) {
                throw new ShellException("Db2 function return type is required");
            }
            String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, Db2FunctionCreateSqlGenerator.class);
            this.printSql(sql);
            Connection connection = this.connection(null, param.getSchema());
            Statement statement = connection.createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            this.assertFunctionValid(connection, param.getSchema(), function.getName());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        try {
            String sql = DBProcedureCreateSqlGenerator.generateSqlSingle(param, Db2ProcedureCreateSqlGenerator.class);
            this.printSql(sql);
            Statement statement = this.connection(null, param.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        try {
            Db2Function function = (Db2Function) param.getFunction();
            if (function != null && StringUtil.isBlank(function.getReturnType())) {
                DBFunctionSelectParam selectParam = this.functionParam(null, param.getSchema(), function.getName());
                selectParam.setSpecificName(function.getSpecificName());
                Db2Function original = this.selectFunction(selectParam);
                if (original != null && StringUtil.isNotBlank(original.getReturnType())) {
                    function.setReturnParam(original.getReturnParam());
                }
            }
            if (function == null || StringUtil.isBlank(function.getReturnType())) {
                throw new ShellException("Db2 function return type is required");
            }
            Connection connection = this.connection(null, param.getSchema());
            String sql = DBFunctionAlertSqlGenerator.generateSqlSingle(param, Db2FunctionAlertSqlGenerator.class);
            String dropSql = this.signatureChangeDropSql("FUNCTION", function.getSchema(),
                    function.getName(), function.getSpecificName(), function.getParams(), function.getReturnParam());
            if (dropSql == null) {
                Statement statement = connection.createStatement();
                this.printSql(sql);
                statement.executeUpdate(sql);
                IOUtil.close(statement);
            } else {
                // DB2 的 CREATE OR REPLACE 不会替换不同签名的旧重载，须先精确删旧再建新
                this.dropAndCreateRoutineInTransaction(param.getSchema(), dropSql, sql, "Alter function");
            }
            this.assertFunctionValid(connection, param.getSchema(), function.getName());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        try {
            Db2Procedure procedure = (Db2Procedure) param.getProcedure();
            String sql = DBProcedureAlertSqlGenerator.generateSqlSingle(param, Db2ProcedureAlertSqlGenerator.class);
            String dropSql = this.signatureChangeDropSql("PROCEDURE", procedure.getSchema(),
                    procedure.getName(), procedure.getSpecificName(), procedure.getParams(), null);
            if (dropSql == null) {
                this.printSql(sql);
                Statement statement = this.connection(null, param.getSchema()).createStatement();
                statement.executeUpdate(sql);
                IOUtil.close(statement);
            } else {
                // 与函数同理：过程签名变化时必须删掉旧重载，避免新旧签名并存
                this.dropAndCreateRoutineInTransaction(param.getSchema(), dropSql, sql, "Alter procedure");
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 例程签名变化时才需要删除旧对象。有 SPECIFIC NAME 时按 SPECIFIC 精确定位，否则按原参数签名定位。
     */
    private String signatureChangeDropSql(String routineType, String schema, String routineName,
                                          String specificName, List<Db2RoutineParam> params,
                                          Db2RoutineParam returnParam) {
        if (!ShellDb2Helper.routineSignatureChanged(params, returnParam)) {
            return null;
        }
        if (StringUtil.isNotBlank(specificName)) {
            return ShellDb2Helper.buildDropSpecificRoutineSql(routineType, schema, specificName);
        }
        return ShellDb2Helper.buildDropRoutineSqlBySignature(routineType, schema, routineName, params);
    }

    @Override
    public void renameFunction(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldFunctionName = entry.getName();
        String newFunctionName = entry.getNewName();
        String specificName = entry.getSpecificName();
        schema = this.scopeOf(database, schema);
        try {
            String sql = this.routineDefinitionForRename(schema, oldFunctionName, "FUNCTION", specificName);
            sql = ShellDb2Helper.renameRoutineDefinition(sql, "FUNCTION", oldFunctionName, newFunctionName);
            // 保留原 SPECIFICNAME，改名后仍是同一重载标识
            sql = ShellDb2Helper.ensureSpecificClause(sql, specificName);
            // SPECIFICNAME 在模式内唯一，新旧对象不能共存，无法「先建后删」；
            // 改为同一事务内 DROP + CREATE，任一失败整体回滚，原函数不会丢失
            String dropSql = this.routineDropSql(schema, oldFunctionName, "FUNCTION", specificName);
            this.renameRoutineInTransaction(schema, dropSql, sql);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void renameProcedure(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldProcedureName = entry.getName();
        String newProcedureName = entry.getNewName();
        String specificName = entry.getSpecificName();
        schema = this.scopeOf(database, schema);
        try {
            String sql = this.routineDefinitionForRename(schema, oldProcedureName, "PROCEDURE", specificName);
            sql = ShellDb2Helper.renameRoutineDefinition(sql, "PROCEDURE", oldProcedureName, newProcedureName);
            sql = ShellDb2Helper.ensureSpecificClause(sql, specificName);
            // 与函数同理：同一事务内 DROP + CREATE，失败整体回滚，原过程不会丢失
            String dropSql = this.routineDropSql(schema, oldProcedureName, "PROCEDURE", specificName);
            this.renameRoutineInTransaction(schema, dropSql, sql);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 读取用于重命名的例程 DDL，按 SPECIFICNAME 精确定位重载。
     */
    private String routineDefinitionForRename(String schema, String routineName,
                                              String routineType, String specificName) throws Exception {
        Connection connection = this.connection(null, schema);
        String sql = "FUNCTION".equalsIgnoreCase(routineType)
                ? ShellDb2Helper.getFunctionDefinition(connection, schema, routineName, specificName)
                : ShellDb2Helper.getProcedureDefinition(connection, schema, routineName, specificName);
        if (StringUtil.isBlank(sql)) {
            throw new ShellException(routineType.toLowerCase(Locale.ROOT) + " definition is empty");
        }
        return sql;
    }

    /**
     * 构造重命名时删除旧例程的 SQL：有 SPECIFICNAME 时按 SPECIFIC 精确删除，否则按名称删除。
     *
     * @return 删除语句
     */
    private String routineDropSql(String schema, String routineName,
                                  String routineType, String specificName) {
        if (StringUtil.isNotBlank(specificName)) {
            return ShellDb2Helper.buildDropSpecificRoutineSql(routineType, schema, specificName);
        }
        return "DROP " + routineType + " " + DBUtil.wrap(schema, routineName, this.getDialect());
    }

    /**
     * 在同一事务内完成「删旧 + 建新」。
     * <p>
     * DB2 的 SPECIFICNAME 在模式内唯一，重命名仍需沿用原 SPECIFIC，新旧对象无法共存，
     * 因此不能先建后删；用单事务保证原子性：CREATE 失败时 DROP 一并回滚，原对象保留。
     *
     * @param schema    模式
     * @param dropSql   删除旧对象语句
     * @param createSql 创建新对象语句
     */
    private void renameRoutineInTransaction(String schema, String dropSql, String createSql) throws Exception {
        this.dropAndCreateRoutineInTransaction(schema, dropSql, createSql, "Rename routine");
    }

    /**
     * 在同一事务内完成「删旧 + 建新」，CREATE 失败时 DROP 一并回滚。
     */
    private void dropAndCreateRoutineInTransaction(String schema, String dropSql, String createSql,
                                                   String operation) throws Exception {
        Connection connection = null;
        boolean autoCommit = true;
        try {
            connection = this.connection(null, schema);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                this.printSql(dropSql);
                try {
                    statement.executeUpdate(dropSql);
                } catch (SQLException ex) {
                    // 连续修改同一对象时，deleted 参数可能仍残留在对象上；旧签名已删则无需再删
                    if (!operation.startsWith("Alter") || !ShellDb2Helper.isRoutineMissing(ex)) {
                        throw ex;
                    }
                }
                this.printSql(createSql);
                statement.executeUpdate(createSql);
            }
            connection.commit();
        } catch (Exception ex) {
            this.rollbackQuietly(connection);
            throw new ShellException(operation + " failed; original object restored by rollback: "
                    + ex.getMessage(), ex);
        } finally {
            this.restoreAutoCommitQuietly(connection, autoCommit);
        }
    }

    @Override
    public void cloneFunction(DBRenameParam entry) {
        String schema = entry.getSchema();
        String newFunctionName = entry.getNewName();
        String functionName = entry.getName();
        String specificName = entry.getSpecificName();
        // 按 SPECIFICNAME 精确定位源重载；克隆出的新对象不保留原 SPECIFIC，交由 DB2 生成
        Db2Function source = new Db2Function();
        source.setSchema(schema);
        source.setName(functionName);
        source.setSpecificName(specificName);
        String sql = this.showCreateFunction(source);
        try {
            if (StringUtil.isBlank(sql)) {
                throw new ShellException("Function definition is empty");
            }
            sql = ShellDb2Helper.renameRoutineDefinition(sql, "FUNCTION", functionName, newFunctionName);
            // 克隆出新对象，必须移除源 DDL 的 SPECIFIC 子句，让 DB2 生成新的 SPECIFIC
            // （SPECIFIC 在模式内唯一，沿用源值会报 SQLCODE=-456 / 42710）
            sql = ShellDb2Helper.removeSpecificClause(sql);
            this.printSql(sql);
            Connection connection = this.connection(null, schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneProcedure(DBRenameParam entry) {
        String schema = entry.getSchema();
        String newProcedureName = entry.getNewName();
        String procedureName = entry.getName();
        String specificName = entry.getSpecificName();
        Db2Procedure source = new Db2Procedure();
        source.setSchema(schema);
        source.setName(procedureName);
        source.setSpecificName(specificName);
        String sql = this.showCreateProcedure(source);
        try {
            if (StringUtil.isBlank(sql)) {
                throw new ShellException("Procedure definition is empty");
            }
            sql = ShellDb2Helper.renameRoutineDefinition(sql, "PROCEDURE", procedureName, newProcedureName);
            // 克隆出新对象，移除源 DDL 的 SPECIFIC 子句，交给 DB2 生成新名（否则 -456 冲突）
            sql = ShellDb2Helper.removeSpecificClause(sql);
            this.printSql(sql);
            Connection connection = this.connection(null, schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropFunction(DBFunction function) throws Exception {
        this.dropFunction(function, false);
    }

    /**
     * 删除函数，可通过 quiet 抑制预期错误的堆栈输出。
     *
     * @param function 函数
     * @param quiet    是否静默
     * @throws Exception 异常
     */
    public void dropFunction(DBFunction function, boolean quiet) throws Exception {
        String sql;
        if (function instanceof DBRoutine routine && StringUtil.isNotBlank(routine.getSpecificName())) {
            sql = ShellDb2Helper.buildDropSpecificRoutineSql("FUNCTION", function.getSchema(), routine.getSpecificName());
        } else {
            sql = "DROP FUNCTION " + DBUtil.wrap(function.getSchema(), function.getName(), this.getDialect());
        }
        try {
            this.printSql(sql);
            Statement statement = this.connection(null, function.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            if (!quiet) {
                JulLog.error("Exception caught", ex);
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropProcedure(DBProcedure routine) throws Exception {
        this.dropProcedure(routine, false);
    }

    /**
     * 删除过程，可通过 quiet 抑制预期错误的堆栈输出。
     *
     * @param routine 过程
     * @param quiet   是否静默
     * @throws Exception 异常
     */
    public void dropProcedure(DBProcedure routine, boolean quiet) throws Exception {
        String sql;
        if (routine instanceof DBRoutine schema && StringUtil.isNotBlank(schema.getSpecificName())) {
            sql = ShellDb2Helper.buildDropSpecificRoutineSql("PROCEDURE", routine.getSchema(), schema.getSpecificName());
        } else {
            sql = "DROP PROCEDURE " + DBUtil.wrap(routine.getSchema(), routine.getName(), this.getDialect());
        }
        try {
            this.printSql(sql);
            Statement statement = this.connection(null, routine.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            if (!quiet) {
                JulLog.error("Exception caught", ex);
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateFunction(DBFunction function) {
        String database = function.getDbName();
        String schema = function.getSchema();
        String functionName = function.getName();
        String specificName = function instanceof DBRoutine routine ? routine.getSpecificName() : null;
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            return ShellDb2Helper.getFunctionDefinition(connection, schema, functionName, specificName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateProcedure(DBProcedure procedure) {
        String database = procedure.getDbName();
        String schema = procedure.getSchema();
        String procedureName = procedure.getName();
        String specificName = procedure instanceof DBRoutine routine ? routine.getSpecificName() : null;
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            return ShellDb2Helper.getProcedureDefinition(connection, schema, procedureName, specificName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public int functionSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        String sql = """
                SELECT
                    COUNT(*)
                FROM
                    SYSCAT.ROUTINES
                WHERE
                    ROUTINESCHEMA = ?
                AND
                    ROUTINETYPE = 'F'
                AND
                    ORIGIN IN ('A', 'E', 'Q', 'U')
                """;
        return this.count(database, owner, sql, owner);
    }

    @Override
    public int procedureSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        String sql = """
                SELECT
                    COUNT(*)
                FROM
                    SYSCAT.ROUTINES
                WHERE
                    ROUTINESCHEMA = ?
                AND
                    ROUTINETYPE = 'P'
                """;
        return this.count(database, owner, sql, owner);
    }

    // ===== 记录 =====

    @Override
    public Db2Record selectRecord(DBRecordSelectParam<?, ?> param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.connection(null, schema);
            Db2RecordPrimaryKey primaryKey = param.primaryKey();
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, tableName, this.getDialect()))
                    .append(" WHERE ")
                    .append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect()))
                    .append(" = ?");
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                this.bindValue(connection, statement, primaryKey.getColumn(),
                        primaryKey.data(), 1);
                try (ResultSet resultSet = statement.executeQuery()) {
                    DBUtil.printMetaData(resultSet);
                    DBColumns<Db2Column> columns = ShellDb2Helper.parseColumns(resultSet);
                    Db2Record record = new Db2Record(columns);
                    while (resultSet.next()) {
                        for (Db2Column column : columns) {
                            Object data = ShellDb2DataUtil.materialize(resultSet, column);
                            if (column.isObjectType() || column.isCollectionType()) {
                                data = ShellDb2ComplexValueUtil.toJsonValue(connection, data);
                            } else {
                                data = ShellDb2DataUtil.valueStandardization(connection, data);
                            }
                            record.putValue(column, data);
                        }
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
        long count = 0;
        try {
            Connection connection = this.connection(null, param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), this.getDialect()));
            String filterCondition = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            String sql = builder.toString();
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            if (resultSet.next()) {
                count = resultSet.getLong(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return count;
    }

    @Override
    public List<Db2Record> selectRecords(DBRecordSelectParam<?, ?> param) {
        try {
            Connection connection = this.connection(null, param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), this.getDialect()));
            String filterCondition = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            String sql = builder.toString();
            boolean pageControl = param.hasPageControl();
            if (pageControl) {
                sql = DBDb2Pagination.paginateWithParameters(sql, this.selectVersion());
            }
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            if (pageControl) {
                Object[] values = DBDb2Pagination.supportsOffsetFetch(this.selectVersion())
                        ? DBDb2Pagination.parameterValues(param.getStart(), param.getLimit())
                        : DBDb2Pagination.fallbackParameterValues(param.getStart(), param.getLimit());
                for (int i = 0; i < values.length; i++) {
                    statement.setLong(i + 1, ((Number) values[i]).longValue());
                }
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<Db2Record> records = new ArrayList<>();
            List<Db2Column> columns;
            if (param.getColumns() != null) {
                columns = DBColumns.of(param.getColumns());
            } else {
                columns = ShellDb2Helper.parseColumns(resultSet);
            }
            while (resultSet.next()) {
                Db2Record record = new Db2Record(columns, param.isReadonly());
                for (Db2Column column : columns) {
                    Object data;
                    if (column.isObjectType() || column.isCollectionType()) {
                        data = resultSet.getObject(column.getName());
                    } else {
                        data = ShellDb2DataUtil.materialize(resultSet, column);
                    }
                    if (column.supportJson() && data instanceof CharSequence sequence) {
                        data = DBDataUtil.normalizeJson(sequence.toString());
                    }
                    if (column.isObjectType() || column.isCollectionType()) {
                        data = ShellDb2ComplexValueUtil.toJsonValue(connection, data);
                    } else {
                        data = ShellDb2DataUtil.valueStandardization(connection, data);
                    }
                    record.putValue(column, data);
                }
                records.add(record);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        if (param == null || param.getRecord() == null) {
            return 0;
        }
        try {
            Db2RecordPrimaryKey primaryKey = (Db2RecordPrimaryKey) param.getPrimaryKey();
            DBRecordData recordData = param.getRecord();
            List<DBColumn> insertColumns = recordData.entries().stream()
                    .map(Map.Entry::getKey)
                    .filter(column -> !recordData.isDefaultValueSequence(column.getName()))
                    .toList();
            StringBuilder builder = new StringBuilder();
            builder.append("INSERT INTO ")
                    .append(DBUtil.wrap(param.getSchema(), param.getTableName(), this.getDialect()))
                    .append("(");
            for (DBColumn column : insertColumns) {
                builder.append(DBUtil.wrap(column.getName(), this.getDialect())).append(",");
            }
            StringUtil.deleteLast(builder);
            builder.append(")");
            builder.append(" VALUES(");
            for (DBColumn column : insertColumns) {
                builder.append(this.valuePlaceholder(column,
                        recordData.value(column.getName()))).append(",");
            }
            StringUtil.deleteLast(builder);
            builder.append(")");
            Connection connection = this.connection(null, param.getSchema());
            String insertSql = builder.toString();
            // 普通值与 LOB/复杂值统一走 PreparedStatement + GeneratedKeys。
            // DB2 不支持 Oracle 风格的 BEGIN INSERT ... RETURNING ... INTO ?; END;。
            return this.insertRecordDirect(connection, insertSql, insertColumns, recordData, primaryKey,
                    param.getSchema(), param.getTableName());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 新增记录
     *
     * @param connection 连接
     * @param insertSql 参数
     * @param insertColumns 参数
     * @param recordData 参数
     * @param primaryKey 参数
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @return 结果
     */
    private int insertRecordDirect(Connection connection, String insertSql, List<DBColumn> insertColumns,
                                   DBRecordData recordData, Db2RecordPrimaryKey primaryKey,
                                   String schema, String tableName) throws Exception {
        try {
            return this.insertRecordDirectOnce(connection, insertSql, insertColumns, recordData, primaryKey);
        } catch (SQLException ex) {
            if (ex.getErrorCode() != 22295 || !this.requiresSplitInsert(insertColumns)) {
                throw ex;
            }
            return this.insertRecordSplit(connection, insertColumns, recordData, primaryKey, schema, tableName);
        }
    }

    /**
     * 新增记录
     *
     * @param connection 连接
     * @param insertSql 参数
     * @param insertColumns 参数
     * @param recordData 参数
     * @param primaryKey 参数
     * @return 结果
     */
    private int insertRecordDirectOnce(Connection connection, String insertSql, List<DBColumn> insertColumns,
                                       DBRecordData recordData, Db2RecordPrimaryKey primaryKey) throws Exception {
        boolean returnGeneratedKey = this.shouldReturnGeneratedKey(primaryKey);
        this.printSql(insertSql);
        int count;
        Long generatedKey = null;
        // DB2 在触发器修改其他表时，prepareStatement(sql, generatedColumnNames)
        // 会让触发器内层语句失败（SQLCODE=-723 -> -746）。普通执行后读取
        // IDENTITY_VAL_LOCAL() 可返回最外层插入行的主键。
        try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
            this.bindInsertValues(statement, insertColumns, recordData);
            count = statement.executeUpdate();
        }
        if (returnGeneratedKey) {
            generatedKey = this.getInsertedKey(connection, primaryKey.getColumn());
        }
        if (generatedKey == null && primaryKey != null && primaryKey.getColumn().isDefaultValueSequence()) {
            generatedKey = this.getAutoIncrementCurrVal(connection, primaryKey.getColumn());
        }
        if (primaryKey != null && generatedKey != null) {
            primaryKey.setReturnData(generatedKey);
            if (primaryKey.getData() == null) {
                primaryKey.setData(generatedKey);
            }
        }
        return count;
    }

    /**
     * 获取对象
     *
     * @param connection 连接
     * @param column 字段
     * @return 结果
     */
    private Long getInsertedKey(Connection connection, Db2Column column) throws SQLException {
        if (column.isDefaultValueSequence()
                && (StringUtil.isNotBlank(column.getAutoIncrementSequenceName())
                || StringUtil.isNotBlank(column.getSequenceName()))) {
            return this.getAutoIncrementCurrVal(connection, column);
        }
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("VALUES IDENTITY_VAL_LOCAL()")) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        }
    }

    /**
     * Db2 11g不允许在同一条语句中同时绑定超过4000字节的LONG和LOB数据，
     * 此时先插入普通列和LONG列并返回ROWID，再按ROWID更新LOB列。
     *
     * @param connection 连接
     * @param insertColumns 插入Columns
     * @param recordData 记录数据
     * @param primaryKey primary键
     * @param schema 参数
     * @param tableName 表名称
     */
    private int insertRecordSplit(Connection connection, List<DBColumn> insertColumns,
                                  DBRecordData recordData, Db2RecordPrimaryKey primaryKey,
                                  String schema, String tableName) throws Exception {
        List<DBColumn> deferredColumns = insertColumns.stream()
                .filter(column -> this.isDeferredLobColumn(column) || this.isLongColumn(column))
                .toList();
        List<DBColumn> baseColumns = insertColumns.stream()
                .filter(column -> !this.isDeferredLobColumn(column) && !this.isLongColumn(column))
                .toList();
        boolean returnGeneratedKey = this.shouldReturnGeneratedKey(primaryKey);
        StringBuilder builder = new StringBuilder("BEGIN INSERT INTO ")
                .append(DBUtil.wrap(schema, tableName, this.getDialect()))
                .append("(");
        for (DBColumn column : baseColumns) {
            builder.append(DBUtil.wrap(column.getName(), this.getDialect())).append(",");
        }
        StringUtil.deleteLast(builder);
        builder.append(") VALUES(");
        for (DBColumn column : baseColumns) {
            builder.append(this.valuePlaceholder(
                    column, recordData.value(column.getName()))).append(",");
        }
        StringUtil.deleteLast(builder);
        builder.append(") RETURNING ROWID");
        if (returnGeneratedKey) {
            builder.append(", ").append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect()));
        }
        builder.append(" INTO ?");
        if (returnGeneratedKey) {
            builder.append(", ?");
        }
        builder.append("; END;");

        String sql = builder.toString();
        this.printSql(sql);
        String rowid;
        Long generatedKey = null;
        try (CallableStatement statement = connection.prepareCall(sql)) {
            int index = 1;
            for (DBColumn column : baseColumns) {
                index = this.bindInsertValue(
                        statement, column, recordData.value(column.getName()), index);
            }
            statement.registerOutParameter(index, Types.ROWID);
            int rowidIndex = index++;
            int keyIndex = 0;
            if (returnGeneratedKey) {
                statement.registerOutParameter(index, Types.NUMERIC);
                keyIndex = index;
            }
            statement.execute();
            rowid = statement.getString(rowidIndex);
            if (returnGeneratedKey) {
                generatedKey = statement.getLong(keyIndex);
            }
        }
        if (generatedKey == null && primaryKey != null && primaryKey.getColumn().isDefaultValueSequence()) {
            generatedKey = this.getAutoIncrementCurrVal(connection, primaryKey.getColumn());
        }
        if (primaryKey != null && generatedKey != null) {
            primaryKey.setReturnData(generatedKey);
            if (primaryKey.getData() == null) {
                primaryKey.setData(generatedKey);
            }
        }
        for (DBColumn column : deferredColumns) {
            StringBuilder update = new StringBuilder("UPDATE ")
                    .append(DBUtil.wrap(schema, tableName, this.getDialect()))
                    .append(" SET ")
                    .append(DBUtil.wrap(column.getName(), this.getDialect()))
                    .append("=")
                    .append(this.valuePlaceholder(
                            column, recordData.value(column.getName())))
                    .append(" WHERE ROWID=?");
            String updateSql = update.toString();
            this.printSql(updateSql);
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                int index = this.bindInsertValue(
                        statement, column, recordData.value(column.getName()), 1);
                statement.setString(index, rowid);
                statement.executeUpdate();
            }
        }
        return 1;
    }

    /**
     * bindInsertValues
     *
     * @param statement 语句
     * @param insertColumns 参数
     * @param recordData 参数
     */
    private void bindInsertValues(PreparedStatement statement, List<DBColumn> insertColumns,
                                  DBRecordData recordData) throws SQLException {
        int index = 1;
        for (DBColumn column : insertColumns) {
            index = this.bindInsertValue(
                    statement, column, recordData.value(column.getName()), index);
        }
    }

    /**
     * bindInsertValue
     *
     * @param statement 语句
     * @param column 字段
     * @param value 值
     * @param index 索引
     * @return 结果
     */
    private int bindInsertValue(PreparedStatement statement, DBColumn column, Object value, int index)
            throws SQLException {
        return this.bindValue(statement.getConnection(), statement, column, value, index);
    }

    /**
     * bindValue
     *
     * @param connection 连接
     * @param statement 语句
     * @param column 字段
     * @param value 值
     * @param index 索引
     * @return 结果
     */
    private int bindValue(Connection connection, PreparedStatement statement, DBColumn column, Object value,
                          int index) throws SQLException {
        if (this.useInlineComplexLiteral(column, value)) {
            return index;
        }
        value = ShellDb2DataUtil.materialize(value);
        this.validateExactNumericRange(column, value);
        if (value == null) {
            bindNullValue(statement, column, index);
        } else if (column == null) {
            DBUtil.setVal(statement, value, index);
        } else if (column instanceof Db2Column db2Column
                && (db2Column.isObjectType() || db2Column.isCollectionType())) {
            Object jdbcValue = ShellDb2ComplexValueUtil.toJdbcValue(connection, db2Column, value);
            if (jdbcValue == null) {
                ShellDb2ComplexValueUtil.setNull(statement, index, db2Column);
            } else if (ShellDriverReflectionUtil.isType(jdbcValue, "db2.sql.Datum")) {
                this.setDb2Object(statement, index, jdbcValue);
            } else {
                statement.setObject(index, jdbcValue,
                        db2Column.isCollectionType() ? Types.ARRAY : Types.STRUCT);
            }
        } else if (this.isXmlTypeColumn(column) && value instanceof CharSequence sequence) {
            String text = sequence.toString();
            if (text.isEmpty()) {
                bindNullValue(statement, column, index);
            } else {
                statement.setClob(index, new StringReader(text), text.length());
            }
        } else if (StringUtil.equalsIgnoreCase(column.getType(), "JSON")) {
            statement.setString(index, DBDataUtil.normalizeJson(value.toString()));
        } else if (StringUtil.equalsIgnoreCase(column.getType(), "VECTOR")) {
            statement.setString(index, value.toString());
        } else if (this.isTimestampTzColumn(column)) {
            this.bindTimestampTz(connection, statement, index, value);
        } else if (column.supportBoolean()) {
            if (value instanceof Boolean bool) {
                statement.setBoolean(index, bool);
            } else {
                String text = value.toString();
                statement.setBoolean(index, "1".equals(text) || "true".equalsIgnoreCase(text));
            }
        } else if (this.isClobColumn(column) && value instanceof CharSequence sequence) {
            String text = sequence.toString();
            statement.setCharacterStream(index, new StringReader(text), text.length());
        } else if (this.isNclobColumn(column) && value instanceof CharSequence sequence) {
            String text = sequence.toString();
            statement.setNCharacterStream(index, new StringReader(text), text.length());
        } else if (this.isFixedBinaryColumn(column) && value instanceof byte[] bytes) {
            statement.setBytes(index, this.normalizeFixedBinary(column, bytes));
        } else if (this.isBlobColumn(column) && value instanceof byte[] bytes) {
            statement.setBinaryStream(index, new ByteArrayInputStream(bytes), bytes.length);
        } else if (this.isIntervalYmColumn(column)) {
            statement.setString(index, this.normalizeIntervalYm(value));
        } else if (this.isIntervalDsColumn(column)) {
            statement.setString(index, this.normalizeIntervalDs(value));
        } else {
            DBUtil.setVal(statement, value, index);
        }
        return index + 1;
    }

    /**
     * 在 JDBC 转换前校验 DECIMAL/NUMERIC 的整数位容量，避免 JCC 返回
     * SQLCODE=-4220 以及不可读的 BigDecimal 溢出信息。
     *
     * @param column 列
     * @param value 值
     */
    private void validateExactNumericRange(DBColumn column, Object value) throws SQLException {
        if (column == null || value == null
                || !StringUtil.equalsAnyIgnoreCase(column.getType(), "DECIMAL", "NUMERIC")) {
            return;
        }
        Integer precision = column.getSize();
        if (precision == null || precision <= 0) {
            return;
        }
        int scale = column.getDigits() == null ? 0 : Math.max(0, column.getDigits());
        int maxIntegerDigits = precision - scale;
        BigDecimal decimal;
        try {
            if (value instanceof BigDecimal bigDecimal) {
                decimal = bigDecimal;
            } else if (value instanceof Number || value instanceof CharSequence) {
                decimal = new BigDecimal(value.toString().trim());
            } else {
                return;
            }
            decimal = decimal.setScale(scale, RoundingMode.HALF_UP);
        } catch (NumberFormatException | ArithmeticException ignored) {
            return;
        }
        int integerDigits = Math.max(1, decimal.precision() - decimal.scale());
        if (integerDigits > maxIntegerDigits) {
            throw new SQLException("Column " + column.getName() + " is "
                    + column.getType() + "(" + precision + "," + scale + "); value "
                    + value + " exceeds " + maxIntegerDigits + " integer digits");
        }
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isFixedBinaryColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "BINARY", "VARBINARY");
    }

    /**
     * 校验并规整定长二进制值。DB2 会自动为 BINARY 短值补零，但超长值不能在
     * 不丢失数据的前提下保存，因此在执行 SQL 前给出明确错误。
     *
     * @param column 字段
     * @param bytes  二进制值
     * @return 可绑定值
     * @throws SQLException 值超过字段限制
     */
    private byte[] normalizeFixedBinary(DBColumn column, byte[] bytes) throws SQLException {
        Integer size = column.getSize();
        if (size == null || size <= 0) {
            return bytes;
        }
        if (bytes.length > size) {
            throw new SQLException("Column " + column.getName() + " is "
                    + column.getType() + "(" + size + "), but the value contains "
                    + bytes.length + " bytes");
        }
        if (StringUtil.equalsIgnoreCase(column.getType(), "BINARY")
                && bytes.length < size) {
            return java.util.Arrays.copyOf(bytes, size);
        }
        return bytes;
    }

    /**
     * 绑定空值。DB2 JCC 不接受 {@link Types#NULL}，应使用字段真实 JDBC 类型；
     * 仅有 SYSCAT 元数据、没有 JDBC 类型时交给驱动按目标列推断。
     *
     * @param statement 预编译语句
     * @param column    字段
     * @param index     参数位置
     * @throws SQLException SQL异常
     */
    static void bindNullValue(PreparedStatement statement, DBColumn column, int index) throws SQLException {
        if (column instanceof Db2Column db2Column
                && (db2Column.isObjectType() || db2Column.isCollectionType())) {
            ShellDb2ComplexValueUtil.setNull(statement, index, db2Column);
            return;
        }
        if (column instanceof Db2Column db2Column
                && db2Column.getJdbcType() != null && db2Column.getJdbcType() != Types.NULL) {
            statement.setNull(index, db2Column.getJdbcType());
            return;
        }
        statement.setObject(index, null);
    }

    /**
     * valuePlaceholder
     *
     * @param column 字段
     * @param value 值
     * @return 结果
     */
    private String valuePlaceholder(DBColumn column, Object value) {
        if (this.useInlineComplexLiteral(column, value)) {
            return ShellDb2ComplexValueUtil.toSqlLiteral((Db2Column) column, value);
        }
        if (this.isXmlTypeColumn(column) && this.hasXmlContent(value)) {
            return "XMLPARSE(DOCUMENT CAST(? AS CLOB))";
        }
        if (value != null && StringUtil.equalsIgnoreCase(column.getType(), "JSON")) {
            return "JSON(?)";
        }
        if (value != null && StringUtil.equalsIgnoreCase(column.getType(), "VECTOR")) {
            return "TO_VECTOR(?)";
        }
        if (this.isIntervalYmColumn(column)) {
            return "TO_YMINTERVAL(?)";
        }
        if (this.isIntervalDsColumn(column)) {
            return "TO_DSINTERVAL(?)";
        }
        return "?";
    }

    /**
     * useInlineComplexLiteral
     *
     * @param column 字段
     * @param value 值
     * @return 是否成功
     */
    private boolean useInlineComplexLiteral(DBColumn column, Object value) {
        if (!(column instanceof Db2Column db2Column)
                || (!db2Column.isObjectType() && !db2Column.isCollectionType())) {
            return false;
        }
        // UDT空值使用SQL NULL字面量，避免DBMS_PICKLER生成超长内部标识符(ORA-01948)。
        return db2Column.isObjectType()
                || value == null
                || (value instanceof CharSequence sequence && StringUtil.isBlank(sequence.toString()));
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isIntervalYmColumn(DBColumn column) {
        String type = column.getType();
        return type != null && type.toUpperCase(Locale.ROOT).contains("INTERVAL YEAR");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isIntervalDsColumn(DBColumn column) {
        String type = column.getType();
        return type != null && type.toUpperCase(Locale.ROOT).contains("INTERVAL DAY");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isTimestampTzColumn(DBColumn column) {
        String type = column.getType();
        if (type == null) {
            return false;
        }
        String upper = type.toUpperCase(Locale.ROOT);
        return (upper.contains("TIMESTAMP") && upper.contains("WITH TIME ZONE")
                && !upper.contains("LOCAL TIME ZONE"))
                || "TIMESTAMPTZ".equals(upper);
    }

    /**
     * bindTimestampTz
     *
     * @param connection 连接
     * @param statement 语句
     * @param index 索引
     * @param value 值
     */
    private void bindTimestampTz(Connection connection, PreparedStatement statement,
                                 int index, Object value) throws SQLException {
        OffsetDateTime dateTime = this.toOffsetDateTime(value);
        if (dateTime != null) {
            Object timestampTz = this.newDb2Timestamptz(connection, dateTime);
            this.setDb2ObjectOrObject(statement, index, timestampTz);
        } else if (value instanceof CharSequence sequence) {
            // 兼容Db2原生TIMESTAMPTZ字符串格式。
            Object timestampTz = this.newDb2Timestamptz(connection, sequence.toString());
            this.setDb2ObjectOrObject(statement, index, timestampTz);
        } else {
            DBUtil.setVal(statement, value, index);
        }
    }

    /**
     * 设置对象
     *
     * @param statement 语句
     * @param index 索引
     * @param value 值
     */
    private void setDb2ObjectOrObject(PreparedStatement statement, int index, Object value)
            throws SQLException {
        try {
            ShellDriverReflectionUtil.invoke(statement, "setDb2Object", index, value);
        } catch (NoSuchMethodException ignored) {
            statement.setObject(index, value);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            throw new SQLException("Failed to bind Db2 JDBC value", ex);
        }
    }

    /**
     * 设置对象
     *
     * @param statement 语句
     * @param index 索引
     * @param value 值
     */
    private void setDb2Object(PreparedStatement statement, int index, Object value)
            throws SQLException {
        try {
            ShellDriverReflectionUtil.invoke(statement, "setDb2Object", index, value);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            throw new SQLException("Failed to bind Db2 JDBC object", ex);
        }
    }

    /**
     * 创建对象
     *
     * @param connection 连接
     * @param value 值
     * @return 结果
     */
    private Object newDb2Timestamptz(Connection connection, Object value) throws SQLException {
        ClassLoader loader = connection.getClass().getClassLoader();
        try {
            if (value instanceof OffsetDateTime dateTime) {
                return ShellDriverReflectionUtil.construct(loader, "db2.sql.TIMESTAMPTZ",
                        new Class<?>[]{OffsetDateTime.class}, dateTime);
            }
            return ShellDriverReflectionUtil.construct(loader, "db2.sql.TIMESTAMPTZ",
                    new Class<?>[]{Connection.class, String.class}, connection, value.toString());
        } catch (ReflectiveOperationException | RuntimeException ex) {
            throw new SQLException("Failed to create Db2 TIMESTAMPTZ value", ex);
        }
    }

    /**
     * toOffsetDateTime
     *
     * @param value 值
     * @return 结果
     */
    private OffsetDateTime toOffsetDateTime(Object value) {
        if (value instanceof OffsetDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof ZonedDateTime dateTime) {
            return dateTime.toOffsetDateTime();
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.atZone(ZoneId.systemDefault()).toOffsetDateTime();
        }
        if (value instanceof java.util.Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime();
        }
        if (value instanceof CharSequence sequence) {
            String text = sequence.toString().strip();
            try {
                return OffsetDateTime.parse(text);
            } catch (Exception ignored) {
                try {
                    return ZonedDateTime.parse(text).toOffsetDateTime();
                } catch (Exception ignoredAgain) {
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * normalizeIntervalYm
     *
     * @param value 值
     * @return 结果
     */
    private String normalizeIntervalYm(Object value) {
        String text = value == null ? null : value.toString().trim();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?is)INTERVAL\\s*'([^']+)'\\s*YEAR\\s+TO\\s+MONTH")
                .matcher(String.valueOf(text));
        if (matcher.find()) {
            return matcher.group(1);
        }
        return text;
    }

    /**
     * normalizeIntervalDs
     *
     * @param value 值
     * @return 结果
     */
    private String normalizeIntervalDs(Object value) {
        String text = value == null ? null : value.toString().trim();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?is)INTERVAL\\s*'([^']+)'\\s*DAY\\s+TO\\s+SECOND(?:\\s*\\(\\d+\\))?")
                .matcher(String.valueOf(text));
        if (matcher.find()) {
            return matcher.group(1);
        }
        return text;
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isLobColumn(DBColumn column) {
        return column.supportText() || column.supportBinary();
    }

    /**
     * 判断是否类型
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isComplexType(DBColumn column) {
        return column instanceof Db2Column db2Column
                && (db2Column.isObjectType() || db2Column.isCollectionType());
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isLongColumn(DBColumn column) {
        // DB2 LUW 的长字符串类型为 LONG VARCHAR
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "LONG VARCHAR", "LONG", "LONG RAW");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isActualLobColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(),
                "CLOB", "DBCLOB", "BLOB", "NCLOB");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isDeferredLobColumn(DBColumn column) {
        return this.isActualLobColumn(column) || this.isXmlTypeColumn(column);
    }

    /**
     * requiresSplitInsert
     *
     * @param insertColumns 参数
     * @return 是否成功
     */
    private boolean requiresSplitInsert(List<DBColumn> insertColumns) {
        return insertColumns.stream().anyMatch(this::isLongColumn)
                && insertColumns.stream().anyMatch(this::isActualLobColumn);
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isXmlTypeColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "XML", "XMLTYPE");
    }

    /**
     * hasXmlContent
     *
     * @param value 值
     * @return 是否包含
     */
    private boolean hasXmlContent(Object value) {
        return value instanceof CharSequence sequence && !sequence.isEmpty();
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isClobColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "CLOB", "DBCLOB", "LONG VARCHAR");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isNclobColumn(DBColumn column) {
        // DB2 LUW 用 DBCLOB 存储双字节大文本
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "DBCLOB", "NCLOB");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isBlobColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(),
                "BLOB", "BINARY", "VARBINARY");
    }

    /**
     * 获取对象
     *
     * @param connection 连接
     * @param column 字段
     * @return 结果
     */
    private Long getAutoIncrementCurrVal(Connection connection, Db2Column column) throws SQLException {
        String sequenceName = StringUtil.blankToDefault(
                column.getAutoIncrementSequenceName(), column.getSequenceName());
        if (StringUtil.isBlank(sequenceName)) {
            return null;
        }
        // 序列名可能来自触发器或DATA_DEFAULT，可能已经带模式名/引号
        String sql = "VALUES PREVIOUS VALUE FOR " + sequenceName;
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        } catch (SQLException ex) {
            // 尚未使用序列时DB2返回51035，回退到连接级IDENTITY值
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("VALUES IDENTITY_VAL_LOCAL()")) {
                return resultSet.next() ? resultSet.getLong(1) : null;
            }
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        try {
            int updateCount;
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DBRecordData recordData = param.getUpdateRecord();
            List<Map.Entry<DBColumn, Object>> setEntries = new ArrayList<>(recordData.entries());
            StringBuilder builder = new StringBuilder();
            builder.append("UPDATE ")
                    .append(DBUtil.wrap(schema, tableName, this.getDialect()))
                    .append(" SET ");
            for (Map.Entry<DBColumn, Object> entry : setEntries) {
                builder.append(DBUtil.wrap(entry.getKey().getName(), this.getDialect()))
                        .append(" = ").append(this.valuePlaceholder(
                                entry.getKey(), entry.getValue())).append(",");
            }
            builder.deleteCharAt(builder.length() - 1);
            builder.append(" WHERE ");
            Connection connection = this.connection(null, schema);
            if (this.requiresSplitUpdate(setEntries)) {
                return this.updateRecordSplit(connection, param, setEntries);
            }
            if (param.getPrimaryKey() == null) {
                DBRecordData originalRecordData = param.getRecord();
                List<Map.Entry<DBColumn, Object>> whereEntries = new ArrayList<>(originalRecordData.entries());
                // 参数
                boolean first = true;
                for (Map.Entry<DBColumn, Object> entry : whereEntries) {
                    if (first) {
                        first = false;
                    } else {
                        builder.append(" AND ");
                    }
                    String column = entry.getKey().getName();
                    Object value = entry.getValue();
                    if (value == null) {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(" IS NULL");
                    } else {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(" = ?");
                    }
                }
                int index = 1;
                String sql = builder.toString();
                this.printSql(sql);
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    // 设置值
                    for (Map.Entry<DBColumn, Object> entry : setEntries) {
                        index = this.bindValue(
                                connection, statement, entry.getKey(), entry.getValue(), index);
                    }
                    // 设置参数
                    for (Map.Entry<DBColumn, Object> entry : whereEntries) {
                        if (entry.getValue() != null) {
                            index = this.bindValue(
                                    connection, statement, entry.getKey(), entry.getValue(), index);
                        }
                    }
                    updateCount = DBUtil.executeUpdate(statement);
                }
            } else {
                Db2RecordPrimaryKey primaryKey = (Db2RecordPrimaryKey) param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect())).append(" = ?");
                String sql = builder.toString();
                DBUtil.printInfo(sql, recordData);
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    int index = 1;
                    // 设置值
                    for (Map.Entry<DBColumn, Object> entry : setEntries) {
                        index = this.bindValue(
                                connection, statement, entry.getKey(), entry.getValue(), index);
                    }
                    // 设置参数
                    this.bindValue(connection, statement, primaryKey.getColumn(),
                            primaryKey.originalData(), index);
                    updateCount = DBUtil.executeUpdate(statement);
                }
            }
            return updateCount;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * requiresSplitUpdate
     *
     * @param entries 参数
     * @return 是否成功
     */
    private boolean requiresSplitUpdate(List<Map.Entry<DBColumn, Object>> entries) {
        return entries.stream().anyMatch(entry -> this.isLongColumn(entry.getKey()))
                && entries.stream().anyMatch(entry -> this.isDeferredLobColumn(entry.getKey()));
    }

    /**
     * Db2 11g 同一 UPDATE 中不能同时绑定 LOB 和 LONG，按普通列、LOB 分组更新。
     *
     * @param connection 连接
     * @param param 参数
     * @param entries 参数
     */
    private long updateRecordSplit(Connection connection, DBRecordUpdateParam<?> param,
                                   List<Map.Entry<DBColumn, Object>> entries) {
        List<Map.Entry<DBColumn, Object>> baseEntries = entries.stream()
                .filter(entry -> !this.isLongColumn(entry.getKey())
                        && !this.isDeferredLobColumn(entry.getKey()))
                .toList();
        List<Map.Entry<DBColumn, Object>> deferredEntries = entries.stream()
                .filter(entry -> this.isLongColumn(entry.getKey())
                        || this.isDeferredLobColumn(entry.getKey()))
                .toList();
        int count = 0;
        if (!baseEntries.isEmpty()) {
            count += this.updateRecordEntries(connection, param, baseEntries);
        }
        for (Map.Entry<DBColumn, Object> entry : deferredEntries) {
            count += this.updateRecordEntries(connection, param, List.of(entry));
        }
        // 分组更新仍然只修改同一条逻辑记录。
        return count > 0 ? 1 : 0;
    }

    /**
     * 更新记录
     *
     * @param connection 连接
     * @param param 参数
     * @param entries 参数
     * @return 结果
     */
    private long updateRecordEntries(Connection connection, DBRecordUpdateParam<?> param,
                                     List<Map.Entry<DBColumn, Object>> entries) {
        DBRecordData data = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : entries) {
            data.put(entry.getKey(), entry.getValue());
        }
        param.setUpdateRecord(data);
        try {
            return this.updateRecord(param);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        try {
            int updateCount;
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.connection(null, schema);
            StringBuilder builder = new StringBuilder();
            builder.append("DELETE FROM ")
                    .append(DBUtil.wrap(schema, tableName, this.getDialect()))
                    .append(" WHERE ");
            if (param.getPrimaryKey() == null) {
                DBRecordData recordData = param.getRecord();
                boolean first = true;
                for (String colName : recordData.columns()) {
                    if (first) {
                        first = false;
                    } else {
                        builder.append(" AND ");
                    }
                    if (recordData.hasValue(colName)) {
                        builder.append(DBUtil.wrap(colName, this.getDialect()))
                                .append(" = ?");
                    } else {
                        builder.append(DBUtil.wrap(colName, this.getDialect()))
                                .append(" IS NULL");
                    }
                }
                String sql = builder.toString();
                this.printSql(sql);
                PreparedStatement statement = connection.prepareStatement(sql);
                int index = 1;
                // 设置参数
                for (String colName : recordData.notNullColumns()) {
                    DBUtil.setVal(statement, recordData.value(colName), index++);
                }
                updateCount = DBUtil.executeUpdate(statement);
            } else {
                Db2RecordPrimaryKey primaryKey = (Db2RecordPrimaryKey) param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect()))
                        .append(" = ?");
                String sql = builder.toString();
                this.printSql(sql);
                PreparedStatement statement = connection.prepareStatement(sql);
                DBUtil.setVal(statement, primaryKey.originalData(), 1);
                updateCount = DBUtil.executeUpdate(statement);
                IOUtil.close(statement);
            }
            return updateCount;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== SQL 执行 =====

    @Override
    public int insertBatch(String dbName, String schema, List<String> sqlList, boolean newConnection) {
        Connection connection = null;
        int result = 0;
        try {
            connection = newConnection ? this.newConnection(dbName, schema) : this.connection(null, schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                statement.addBatch(executableSql);
            }
            int[] results = statement.executeBatch();
            connection.commit();
            IOUtil.close(statement);
            for (int i : results) {
                result += i;
            }
        } catch (Exception ex) {
            JulLog.warn("sqlList:{}", sqlList);
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        } finally {
            if (newConnection) {
                IOUtil.close(connection);
            }
        }
        return result;
    }

    @Override
    public ShellDb2ExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        Connection connection = null;
        ShellDb2ExecuteResult result = new ShellDb2ExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DB2);
            String execSql = parser.parseSingleSql();
            connection = this.connection(null, schema);
            Statement statement = connection.createStatement();
            try {
                long startTime = System.nanoTime();
                boolean isQuery = statement.execute(execSql);
                if (isQuery) {
                    ResultSet resultSet = statement.getResultSet();
                    result.setFullColumn(parser.isFullColumn(sql));
                    result.parseResult(resultSet, connection, !parser.isSelect(sql));
                    result.fillSchema(schema);
                    IOUtil.close(resultSet);
                    result.setSuccess(true);
                } else {
                    connection.setAutoCommit(false);
                    int updateCount = statement.getUpdateCount();
                    connection.commit();
                    result.setUpdateCount(updateCount);
                    result.setSuccess(true);
                }
                long endTime = System.nanoTime();
                result.setUsed(endTime - startTime);
            } catch (SQLException ex) {
                result.setMsg(ex.getMessage());
            }
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
        }
        return result;
    }

    @Override
    public DBQueryResults<ShellDb2ExecuteResult> executeSql(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        DBQueryResults<ShellDb2ExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean autoCommit = true;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DB2);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // DB2 的 DDL/DML 都是事务性的。查询页按 psql/其他方言的自动提交语义逐条执行，
            // 避免 JCC 连接关闭时遗留活动事务（ERRORCODE=-4471）并锁住后续 DDL。
            // 用户显式写 COMMIT/ROLLBACK 时仍由数据库按语句执行。
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            for (String execSql : list) {
                ShellDb2ExecuteResult result = new ShellDb2ExecuteResult();
                result.setContent(execSql);
                try {
                    long startTime = System.nanoTime();
                    boolean isQuery = statement.execute(execSql);
                    if (isQuery) {
                        ResultSet resultSet = statement.getResultSet();
                        result.setFullColumn(parser.isFullColumn(sql));
                        result.parseResult(resultSet, connection, !parser.isSelect(sql));
                        result.fillSchema(schema);
                        IOUtil.close(resultSet);
                        result.setSuccess(true);
                    } else {
                        int updateCount = statement.getUpdateCount();
                        result.setUpdateCount(updateCount);
                        result.setSuccess(true);
                    }
                    long endTime = System.nanoTime();
                    result.setUsed(endTime - startTime);
                } catch (SQLException ex) {
                    result.setMsg(ex.toString());
                    results.setErrMsg(ex.toString());
                }
                results.addResult(result);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            results.parseError(ex);
        } finally {
            IOUtil.close(statement);
            if (connection != null) {
                try {
                    connection.setAutoCommit(autoCommit);
                } catch (SQLException ex) {
                    JulLog.warn("restore autocommit error", ex);
                }
            }
        }
        return results;
    }

    @Override
    public DBQueryResults<ShellDb2ExplainResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellDb2ExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DB2);
            List<String> list = parser.parseSql();
            connection = this.connection(null, schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellDb2ExplainResult result = new ShellDb2ExplainResult();
                try {
                    long startTime = System.nanoTime();
                    // DB2 LUW 使用 EXPLAIN PLAN FOR，不写 Oracle 的 PLAN_TABLE/STATEMENT_ID
                    String explainSql = "EXPLAIN PLAN FOR "
                            + execSql.stripLeading().replaceAll(";+\\s*$", "");
                    result.setContent(explainSql);
                    try {
                        statement.execute(explainSql);
                    } catch (SQLException ex) {
                        // 解释表不存在时自动创建后重试一次
                        if (!ShellDb2Helper.isObjectNotExists(ex)) {
                            throw ex;
                        }
                        this.installExplainTables(connection);
                        statement.execute(explainSql);
                    }
                    // DB2 11.5 默认把解释数据写入 SYSTOOLS 的解释表，而 SYSINSTALLOBJECTS 建表可能落在
                    // 当前模式，因此按最新 EXPLAIN_TIME 定位实际写入的解释表所在模式
                    String explainSchema = this.findExplainSchema(connection, statement, schema);
                    String planSql = """
                            SELECT OPERATOR_ID AS ID, OPERATOR_TYPE AS OPERATION,
                                   TOTAL_COST AS COST, ESTIMATED_CARDINALITY AS CARDINALITY
                            FROM %s.EXPLAIN_OPERATOR
                            WHERE EXPLAIN_TIME = (SELECT MAX(EXPLAIN_TIME) FROM %s.EXPLAIN_INSTANCE)
                            ORDER BY OPERATOR_ID
                            """.formatted(
                            DBUtil.wrap(explainSchema, this.getDialect()),
                            DBUtil.wrap(explainSchema, this.getDialect()));
                    try (ResultSet resultSet = statement.executeQuery(planSql)) {
                        result.parseResult(resultSet, connection);
                    }
                    result.fillSchema(schema);
                    result.setUsed(System.nanoTime() - startTime);
                    result.setSuccess(true);
                } catch (SQLException ex) {
                    result.setMsg(ex.toString());
                }
                results.addResult(result);
            }
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            results.parseError(ex);
        }
        return results;
    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        ResultSet rs = statement.getGeneratedKeys();
        Long newId = null;
        if (rs.next()) {
            newId = rs.getLong(1);
        }
        IOUtil.close(rs);
        return newId;
    }

    /**
     * 新增记录是否需要获取生成主键。
     * 查询结果不包含序列触发器元数据，因此主键为空时也需要RETURNING。
     *
     * @param primaryKey 主键参数
     * @return 结果
     */
    private boolean shouldReturnGeneratedKey(Db2RecordPrimaryKey primaryKey) {
        return primaryKey != null
                && (primaryKey.shouldReturnData() || primaryKey.data() == null);
    }

    /**
     * 获取序列当前值
     *
     * @param statement 语句块
     * @param column    字段
     * @return 结果
     * @throws Exception 异常
     */
    public Long getSequenceCurrVal(Statement statement, DBColumn column) throws Exception {
        if (column.isDefaultValueSequence()) {
            Connection connection = statement.getConnection();
            IOUtil.close(statement);
            String sequenceName = column.getSequenceName();
            // DB2使用PREVIOUS VALUE FOR获取当前会话最后一次序列值；未取过值时SQLSTATE=51035
            String sql = "VALUES PREVIOUS VALUE FOR " + sequenceName;
            statement = connection.createStatement();
            try (ResultSet resultSet = statement.executeQuery(sql)) {
                if (resultSet.next()) {
                    return resultSet.getLong(1);
                }
            } catch (SQLException ex) {
                JulLog.debug("DB2 sequence {} has no previous value in current session.", sequenceName);
                return null;
            }
        }
        return null;
    }

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.getDialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    // ===== 元信息 =====

    @Override
    public String selectProduct() {
        if (this.hasProperty("product")) {
            return this.getProperty("product");
        }
        String product = "";
        try {
            Connection connection = this.connection();
            product = connection.getMetaData().getDatabaseProductName();
            this.putProperty("product", product);
        } catch (Exception e) {
            JulLog.error("Exception caught", e);
        }
        return product;
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version = "";
        try {
            Connection connection = this.connection();
            version = connection.getMetaData().getDatabaseProductVersion();
            if (version != null) {
                version = version.replace("\n", " ");
            }
            this.putProperty("version", version);
        } catch (Exception e) {
            JulLog.error("Exception caught", e);
        }
        return version;
    }

    /**
     * 当前Db2版本是否支持列IDENTITY。
     * <p>
     * DB2 LUW 自 V9.7 起原生支持 IDENTITY 列，市面上受支持的版本均具备该能力，
     * 因此直接返回 true，无需按版本判断。
     *
     * @return 是否支持
     */
    public boolean supportsIdentity() {
        return true;
    }

    /**
     * 当前Db2版本是否支持ALTER SEQUENCE RESTART。
     * <p>
     * DB2 LUW 自 V9.5 起支持 ALTER SEQUENCE ... RESTART WITH，
     * 受支持的版本均具备该语法。
     *
     * @return 是否支持
     */
    public boolean supportsSequenceRestart() {
        return true;
    }

    /**
     * supportsDatabaseVersion
     *
     * @param minimumVersion 参数
     * @return 是否支持
     */
    private boolean supportsDatabaseVersion(int minimumVersion) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\d+")
                .matcher(this.selectVersion());
        if (!matcher.find()) {
            return false;
        }
        try {
            return Integer.parseInt(matcher.group()) >= minimumVersion;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    // ===== 特性 =====

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        try {
            if (feature == DBFeature.EVENT) {
                return false;
            }
            // 检查约束
            if (feature == DBFeature.CHECK) {
                return true;
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

    @Override
    public void rebuildIndex(DBIndex index, String newName, String definition) {
        // DB2 禁止同一列组合重复建索引（SQL0605W/01550），改名必须先删后建。
        ShellDdlHelper.rebuildIndexDropFirst(this, index, definition);
    }

}
