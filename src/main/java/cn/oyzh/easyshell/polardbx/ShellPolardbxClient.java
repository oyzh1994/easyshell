package cn.oyzh.easyshell.polardbx;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.polardbx.object.PolardbxEvent;
import cn.oyzh.easyshell.polardbx.generator.event.PolardbxEventAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.event.PolardbxEventCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.function.PolardbxFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.function.PolardbxFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.procedure.PolardbxProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.procedure.PolardbxProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.sequence.PolardbxSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.sequence.PolardbxSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.table.PolardbxTableAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.table.PolardbxTableCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.view.PolardbxViewAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.view.PolardbxViewCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.object.PolardbxCheck;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
import cn.oyzh.easyshell.polardbx.object.PolardbxForeignKey;
import cn.oyzh.easyshell.polardbx.object.PolardbxFunction;
import cn.oyzh.easyshell.polardbx.object.PolardbxIndex;
import cn.oyzh.easyshell.polardbx.object.PolardbxProcedure;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecord;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecordPrimaryKey;
import cn.oyzh.easyshell.polardbx.object.PolardbxRoutineParam;
import cn.oyzh.easyshell.polardbx.object.PolardbxSequence;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.polardbx.object.PolardbxTrigger;
import cn.oyzh.easyshell.polardbx.object.PolardbxView;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxExecuteResult;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxExplainResult;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.easyshell.util.db.ShellRoutineCharacteristicUtil;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxDataUtil;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBException;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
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
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.io.IOException;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import cn.oyzh.fx.db.generator.DBEventAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBEventCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * PolarDB-X数据库客户端封装，提供数据库连接、表/视图/函数/过程/事件/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPolardbxClient implements ShellBaseClient, DBClient {

    /**
     * ssh端口转发器
     */
    private SSHJumpForwarder jumpForwarder;

    private ShellDBProxyTunnel proxyTunnel;

    /**
     * db信息
     */
    protected ShellConnect shellConnect;

    /**
     * 数据库连接管理器
     */
    protected DBConnManager connManager;

    // ===== 连接与属性 =====

    /**
     * 构造PolarDB-X客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellPolardbxClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.POLARDBX;
    }

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellPolardbxConnManager();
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
    public void setForeignKeyChecks(String database, boolean enabled) {
        this.executeSqlSimple(database, null, "SET FOREIGN_KEY_CHECKS = " + (enabled ? 1 : 0) + ";");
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
            this.closeProxyTunnel();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("Polardbx client close error.", ex);
        }
    }

    /**
     * 关闭对象
     */
    private void closeProxyTunnel() {
        if (this.proxyTunnel != null) {
            this.proxyTunnel.close();
            this.proxyTunnel = null;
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
        String ip = host.split(":")[0];
        int port = Integer.parseInt(host.split(":")[1]);
        // 连接配置
        DBConnConfig connConfig = new DBConnConfig();
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "POLARDBX");
        connConfig.setHost(ip);
        connConfig.setPort(port);
        connConfig.setUser(this.shellConnect.getUser());
        connConfig.setPassword(this.shellConnect.getPassword());
        // 环境参数
        connConfig.setEnv(this.shellConnect.getEnvironment());
        // 代理处理
        if (this.shellConnect.isEnableProxy()) {
            ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
            this.closeProxyTunnel();
            try {
                this.proxyTunnel = new ShellDBProxyTunnel(proxyConfig, ip, port,
                        this.shellConnect.connectTimeOutMs());
                int localPort = this.proxyTunnel.start();
                connConfig.setHost("127.0.0.1");
                connConfig.setPort(localPort);
                if (this.jumpForwarder != null) {
                    connConfig.setHost(ip);
                }
            } catch (IOException ex) {
                throw new RuntimeException("Failed to start PolarDB-X proxy tunnel", ex);
            }
        }
        this.getConnManager().setConfig(connConfig);
    }

    /**
     * 初始化主机地址，开启跳板时通过SSH端口转发获取本地主机地址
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
            JulLog.warn("Polardbx client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    /**
     * 获取可直接绑定到 JDBC 参数的值。
     *
     * @param recordData 记录数据
     * @param columnName 字段名称
     * @return JDBC 参数值
     */
    private static Object valueForBinding(DBRecordData recordData, String columnName) {
        DBColumn column = recordData.column(columnName);
        if (column instanceof PolardbxColumn polardbxColumn) {
            return ShellPolardbxDataUtil.valueStandardization(polardbxColumn,
                    recordData.value(columnName));
        }
        return recordData.value(columnName);
    }

    // ===== 库与模式 =====

    @Override
    public List<PolardbxDatabase> selectDatabases() {
        try {
            Statement statement = this.connection().createStatement();
            ResultSet resultSet = statement.executeQuery("SHOW DATABASES");
            List<PolardbxDatabase> list = new ArrayList<>();
            while (resultSet.next()) {
                PolardbxDatabase databases = new PolardbxDatabase();
                String dbName = resultSet.getString(1);
                databases.setName(dbName);
                databases.setCharsetAndCollation(this.databaseCollation(dbName));
                list.add(databases);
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
    public PolardbxDatabase database(String dbName) {
        try {
            PolardbxDatabase database = new PolardbxDatabase();
            database.setName(dbName);
            database.setCharsetAndCollation(this.databaseCollation(dbName));
            return database;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existDatabase(String dbName) {
        boolean result = false;
        try {
            DatabaseMetaData metaData = this.connection().getMetaData();
            // 执行查询操作，检查数据库是否存在
            ResultSet resultSet = metaData.getCatalogs();
            while (resultSet.next()) {
                String catalogName = resultSet.getString("TABLE_CAT");
                if (catalogName.equals(dbName)) {
                    result = true;
                    break;
                }
            }
            IOUtil.close(resultSet);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return result;
    }

    /**
     * 建库后首次检查库是否已存在的延迟（毫秒）
     */
    private static final long CREATE_DATABASE_INITIAL_CHECK_DELAY = 100L;

    /**
     * 建库后检查库是否已存在的最大间隔（毫秒）
     */
    private static final long CREATE_DATABASE_MAX_CHECK_INTERVAL = 1000L;

    /**
     * 建库后并发检查库是否已存在的总时长上限（毫秒）
     */
    private static final long CREATE_DATABASE_CHECK_TIMEOUT = 15000L;

    @Override
    public DBDatabase newDatabase() {
        return new PolardbxDatabase();
    }

    @Override
    public boolean supportDatabaseCharset() {
        return true;
    }

    @Override
    public boolean supportDatabaseCollation() {
        return true;
    }

    @Override
    public List<String> collations(String charset) {
        return this.collation(charset);
    }

    @Override
    public void createDatabase(DBDatabase database) {
        PolardbxDatabase db = (PolardbxDatabase) database;
        String dbName = db.getName();
        try {
            StringBuilder builder = new StringBuilder("CREATE DATABASE ");
            builder.append(DBUtil.wrap(dbName, this.getDialect()));
            if (StringUtil.isNotBlank(db.getCharset())) {
                builder.append(" CHARACTER SET ").append(DBUtil.wrapData(db.getCharset(), this.getDialect()));
            }
            if (StringUtil.isNotBlank(db.getCollation())) {
                builder.append(" COLLATE ").append(DBUtil.wrapData(db.getCollation(), this.getDialect()));
            }
            String sql = builder.toString();
            this.printSql(sql);
            // 建库使用独立连接，避免耗时的 CREATE DATABASE 阻塞共享连接
            Connection createConn = this.getConnManager().newConnection(null);
            Statement createStatement = createConn.createStatement();
            // 状态：0-进行中，1-建库语句执行成功，2-建库失败，3-检查到库已存在
            AtomicInteger state = new AtomicInteger(0);
            Object lock = new Object();
            Exception[] error = new Exception[1];
            // PolarDB-X 建库时库元数据会很快可见，但客户端要等待所有物理分片库预热完成后才收到成功响应，这里并发检查库是否已存在
            Thread createThread = Thread.ofVirtual().name("polardbx-create-database").start(() -> {
                try {
                    createStatement.execute(sql);
                    if (state.compareAndSet(0, 1)) {
                        synchronized (lock) {
                            lock.notifyAll();
                        }
                    }
                } catch (Exception ex) {
                    synchronized (lock) {
                        if (state.compareAndSet(0, 2)) {
                            error[0] = ex;
                            lock.notifyAll();
                        }
                    }
                } finally {
                    IOUtil.close(createStatement);
                    IOUtil.close(createConn);
                }
            });
            Connection checkConnection = null;
            try {
                long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(CREATE_DATABASE_CHECK_TIMEOUT);
                long checkDelay = CREATE_DATABASE_INITIAL_CHECK_DELAY;
                while (state.get() == 0 && System.nanoTime() < deadline) {
                    long remainingMillis = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
                    long waitMillis = Math.max(1L, Math.min(checkDelay, remainingMillis));
                    synchronized (lock) {
                        if (state.get() == 0) {
                            lock.wait(waitMillis);
                        }
                    }
                    if (state.get() != 0) {
                        break;
                    }
                    try {
                        if (checkConnection == null) {
                            checkConnection = this.getConnManager().newConnection(null);
                        }
                        // 库已存在，直接视为成功，不再等待物理分片库预热完成
                        if (this.databaseExists(dbName, checkConnection)) {
                            state.compareAndSet(0, 3);
                            break;
                        }
                    } catch (Exception ex) {
                        IOUtil.close(checkConnection);
                        checkConnection = null;
                    }
                    // 首次检查尽快执行，未命中后按指数退避，兼顾快速返回与降低轮询开销
                    checkDelay = Math.min(checkDelay * 2, CREATE_DATABASE_MAX_CHECK_INTERVAL);
                }
                // 检查超时放弃后，继续等待建库线程的最终结果
                if (state.get() == 0) {
                    synchronized (lock) {
                        while (state.get() == 0) {
                            lock.wait();
                        }
                    }
                }
                int result = state.get();
                if (result == 3) {
                    this.cancelDatabaseCreate(createThread, createStatement, createConn);
                    return;
                }
                if (result == 2) {
                    throw error[0] != null ? error[0] : new ShellException("Create database failed");
                }
            } catch (Exception ex) {
                if (state.get() == 0) {
                    state.set(2);
                }
                throw ex;
            } finally {
                IOUtil.close(checkConnection);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 检查数据库是否存在（复用检查连接，避免每次轮询重新建连）
     *
     * @param dbName     数据库名称
     * @param connection 检查连接
     * @return 是否存在
     * @throws SQLException SQL异常
     */
    private boolean databaseExists(String dbName, Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SHOW DATABASES")) {
            while (resultSet.next()) {
                if (dbName.equals(resultSet.getString(1))) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * 尽量取消建库线程
     *
     * @param createThread    建库线程
     * @param createStatement 建库语句
     * @param createConn      建库连接
     */
    private void cancelDatabaseCreate(Thread createThread, Statement createStatement, Connection createConn) {
        Thread.ofVirtual().name("polardbx-create-database-cancel").start(() -> {
            try {
                createStatement.cancel();
            } catch (Exception ignored) {
            }
            try {
                createThread.join(500);
                if (createThread.isAlive()) {
                    createConn.abort(Runnable::run);
                }
            } catch (Exception ignored) {
            }
        });
    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        PolardbxDatabase db = (PolardbxDatabase) database;
        try {
            // 无变化
            if (db.getCharset() == null && db.getCollation() == null) {
                return true;
            }
            StringBuilder builder = new StringBuilder("ALTER DATABASE ").append(DBUtil.wrap(db.getName(), this.getDialect()));
            if (db.getCharset() != null) {
                builder.append(" CHARACTER SET ").append(DBUtil.wrapData(db.getCharset(), this.getDialect()));
            }
            if (db.getCollation() != null) {
                builder.append(" COLLATE ").append(DBUtil.wrapData(db.getCollation(), this.getDialect()));
            }
            String sql = builder.toString();
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
            statement.execute(sql);
            IOUtil.close(statement);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean dropDatabase(String dbName) {
        try {
            String sql = "DROP DATABASE IF EXISTS " + DBUtil.wrap(dbName, this.getDialect());
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 查询数据库名称列表
     *
     * @return 数据库名称列表
     */
    public List<String> databaseNames() {
        try {
            Statement statement = this.connection().createStatement();
            ResultSet resultSet = statement.executeQuery("SHOW DATABASES");
            List<String> list = new ArrayList<>();
            while (resultSet.next()) {
                String dbName = resultSet.getString(1);
                list.add(dbName);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return list;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 表 =====

    //    /**
    //     * 查询表(简要信息)
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @param tableName 表名称
    //     * @return 表
    //     */
    //    public PolardbxTable selectTableSimple(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        param.setTableName(tableName);
    //        return this.selectTable(param);
    //    }

    @Override
    public PolardbxTable selectTable(DBTableSelectParam entry) {
        String dbName = entry.getDbName();
        String tableName = entry.getTableName();
        try {
            PolardbxTable table = new PolardbxTable();
            table.setDbName(dbName);
            table.setName(tableName);
            Connection connection = this.connection(dbName, null);
            //            if (entry.isFull()) {
            String sql = """
                    SELECT
                        `AUTO_INCREMENT`, `ROW_FORMAT`, `TABLE_COLLATION`, `TABLE_COMMENT`, `ENGINE`
                    FROM
                        information_schema.TABLES
                    WHERE
                        `TABLE_SCHEMA` = ?
                    AND
                        `TABLE_NAME` = ?
                    AND
                        `TABLE_TYPE` != 'VIEW'
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, dbName);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String tableEngine = resultSet.getString("ENGINE");
                String rowFormat = resultSet.getString("ROW_FORMAT");
                Long autoIncrement = resultSet.getLong("AUTO_INCREMENT");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                String tableCollation = resultSet.getString("TABLE_COLLATION");
                table.setEngine(tableEngine);
                table.setRowFormat(rowFormat);
                table.setComment(tableComment);
                table.setAutoIncrement(autoIncrement);
                table.setCharsetAndCollation(tableCollation);
            }
            // 表不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            if (entry.isFull()) {
                String showCreateTable = this.showCreateTable(this.table(dbName, null, tableName));
                table.setCreateDefinition(showCreateTable);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            //            } else {
            //                DatabaseMetaData metaData = connection.getMetaData();
            //                ResultSet resultSet = metaData.getTables(null, null, tableName, TABLE_TYPES);
            //                while (resultSet.next()) {
            //                    if (ShellPolardbxUtil.checkTableType(resultSet, dbName)) {
            //                        String remarks = resultSet.getString("REMARKS");
            //                        table.setComment(remarks);
            //                    }
            //                }
            //                IOUtil.close(resultSet);
            //            }
            return table;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    //    /**
    //     * 查询表列表(简要信息)
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @return 表列表
    //     */
    //    public List<PolardbxTable> selectTablesSimple(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectTables(param);
    //    }

    @Override
    public List<PolardbxTable> selectTables(DBTableSelectParam entry) {
        String dbName = entry.getDbName();
        String tableNameFilter = entry.getTableName();
        try {
            List<PolardbxTable> tables = new ArrayList<>();
            Connection connection = this.connection(dbName, null);
            // 库是必备条件，表名按参数可选收窄（表设计页签按名称取单表时使用）。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        `AUTO_INCREMENT`, `ROW_FORMAT`, `TABLE_COLLATION`, `TABLE_NAME`, `TABLE_COMMENT`, `ENGINE`
                    FROM
                        information_schema.TABLES
                    WHERE
                        `TABLE_SCHEMA` = ?
                    AND
                        `TABLE_TYPE` != 'VIEW'
                    """);
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql.append(" AND `TABLE_NAME` = ?");
            }
            this.printSql(sql.toString());
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            statement.setString(1, dbName);
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(2, tableNameFilter);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                PolardbxTable table = new PolardbxTable();
                String tableEngine = resultSet.getString("ENGINE");
                String tableName = resultSet.getString("TABLE_NAME");
                String rowFormat = resultSet.getString("ROW_FORMAT");
                Long autoIncrement = resultSet.getLong("AUTO_INCREMENT");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                String tableCollation = resultSet.getString("TABLE_COLLATION");
                if (entry.isFull()) {
                    String showCreateTable = this.showCreateTable(this.table(dbName, null, tableName));
                    table.setCreateDefinition(showCreateTable);
                }
                table.setDbName(dbName);
                table.setName(tableName);
                table.setEngine(tableEngine);
                table.setRowFormat(rowFormat);
                table.setComment(tableComment);
                table.setAutoIncrement(autoIncrement);
                table.setCharsetAndCollation(tableCollation);
                tables.add(table);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            //} else {
            //    DatabaseMetaData metaData = connection.getMetaData();
            //    ResultSet resultSet = metaData.getTables(null, null, "%", TABLE_TYPES);
            //    while (resultSet.next()) {
            //        if (ShellPolardbxUtil.checkTableType(resultSet, dbName)) {
            //            PolardbxTable table = new PolardbxTable();
            //            table.setDbName(dbName);
            //            String remarks = resultSet.getString("REMARKS");
            //            String tableName = resultSet.getString("TABLE_NAME");
            //            table.setName(tableName);
            //            table.setComment(remarks);
            //            tables.add(table);
            //        }
            //    }
            //    IOUtil.close(resultSet);
            //}
            DBName.sortItems(tables);
            return tables;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void createTable(DBTableCreateParam<?> p) {
        DBTableCreateParam<?> param = (DBTableCreateParam<?>) p;
        Connection connection = null;
        try {
            String dbName = param.dbName();
            connection = this.connection(dbName, null);
            Statement statement = connection.createStatement();
            List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, PolardbxTableCreateSqlGenerator.class);
            connection.setAutoCommit(false);
            for (String sql : sqlList) {
                this.printSql(sql);
                statement.executeUpdate(sql);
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
        // MySQL/PolarDB-X 不支持 CREATE OR REPLACE TRIGGER，变更触发器被生成器拆成
        // 「DROP TRIGGER 旧 → CREATE TRIGGER 新」两条独立语句；DDL 隐式提交使 rollback
        // 无法撤销已执行的 DROP，一旦 CREATE 失败旧触发器永久丢失。
        // 同理，外键变更被拆成「DROP FOREIGN KEY 旧 → ADD CONSTRAINT 新」两条独立语句，
        // 后续任一语句失败都会让旧外键永久丢失（再次保存会报 Can't DROP FOREIGN KEY）。
        // 批次执行前按 originalName 捕获旧定义，catch 里重建。
        Map<String, String[]> triggerBackup = ShellDdlHelper.captureDroppedTriggers(
                this, param.getTriggers());
        Map<String, String[]> fkBackup = ShellDdlHelper.captureDroppedForeignKeys(
                param.getForeignKeys(), this.getDialect(),
                param.dbName(), param.getSchema(), param.tableName());
        try {
            List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, PolardbxTableAlertSqlGenerator.class);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            String dbName = param.getTable().getDbName();
            connection = this.connection(dbName, null);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            // 补偿：按快照重建批次里被 DROP 的外键/触发器，恢复保存前状态（恢复失败以 suppressed 附加）
            ShellDdlHelper.restoreForeignKeys(this, fkBackup, ex);
            ShellDdlHelper.restoreTriggers(this, triggerBackup, ex);
            throw new ShellException(ex);
        }
    }

    //@Deprecated
    //public boolean existTable(String dbName, String tableName) {
    //    boolean result;
    //    try {
    //        DatabaseMetaData metaData = this.connection(dbName, null).getMetaData();
    //        ResultSet resultSet = metaData.getTables(null, dbName, tableName, TABLE_TYPES);
    //        DBUtil.printMetaData(resultSet);
    //        result = resultSet.next();
    //        IOUtil.close(resultSet);
    //    } catch (Exception ex) {
    //        throw new ShellException(ex);
    //    }
    //    return result;
    //}

    @Override
    public void renameTable(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldTableName = entry.getName();
        String newTableName = entry.getNewName();
        String dbName = this.scopeOf(database, schema);
        try {
            StringBuilder builder = new StringBuilder("RENAME TABLE ");
            builder.append(DBUtil.wrap(dbName, oldTableName, this.getDialect()))
                    .append(" TO ")
                    .append(DBUtil.wrap(dbName, newTableName, this.getDialect()));
            String sql = builder.toString();
            Connection connection = this.connection(database, schema);
            Statement statement = connection.createStatement();
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // public ShellConnect getDbConnect() {
    //     return dbConnect;
    // }

    @Override
    public String cloneTable(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        boolean includeRecord = entry.isIncludeRecord();
        String tableName = entry.getName();
        String newTableName = entry.getNewName();
        String dbName = this.scopeOf(database, schema);
        // // 查询表
        // DBTableSelectParam selectTableParam = new DBTableSelectParam();
        // selectTableParam.setFull(true);
        // selectTableParam.setDbName(dbName);
        // selectTableParam.setTableName(tableName);
        // PolardbxTable table = this.selectTable(selectTableParam);
        // 查询检查
        List<PolardbxCheck> checks = this.selectChecks(new DBCheckSelectParam(dbName, null, tableName));
        // // 查询索引
        // DBObjects<PolardbxIndex> indexes = this.indexes(dbName, tableName);
        // 查询触发器
        List<PolardbxTrigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(dbName, null, tableName));
        // 查询外键
        List<PolardbxForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(dbName, null, tableName));
        // // 查询字段
        // DBColumnSelectParam selectColumnParam = new DBColumnSelectParam();
        // selectColumnParam.setDbName(dbName);
        // selectColumnParam.setTableName(tableName);
        // DBColumns<PolardbxColumn> columns = this.selectColumns(selectColumnParam);
        if (checks != null) {
            for (PolardbxCheck check : checks) {
                check.setName(check.getName() + DBUtil.genCloneName());
                check.clearStatus();
                check.clearOriginalData();
                check.setCreated(true);
            }
        }
        if (triggers != null) {
            for (PolardbxTrigger trigger : triggers) {
                trigger.setName(trigger.getName() + DBUtil.genCloneName());
                trigger.clearStatus();
                trigger.clearOriginalData();
                trigger.setCreated(true);
            }
        }
        // if (indexes != null) {
        //     for (PolardbxIndex index : indexes) {
        //         index.setName(index.getName() + ShellPolardbxUtil.genCloneName());
        //     }
        // }
        if (foreignKeys != null) {
            for (PolardbxForeignKey foreignKey : foreignKeys) {
                foreignKey.setName(foreignKey.getName() + DBUtil.genCloneName());
                foreignKey.clearStatus();
                foreignKey.clearOriginalData();
                foreignKey.setCreated(true);
            }
        }
        boolean created = false;
        try {
            Connection connection = this.connection(database, schema);

            // 克隆基本的表结构
            String sql = "CREATE TABLE " + DBUtil.wrap(dbName, newTableName, this.getDialect())
                    + " LIKE " + DBUtil.wrap(dbName, tableName, this.getDialect());
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            created = true;
            IOUtil.close(stmt);
            PolardbxTable table = new PolardbxTable();
            table.setDbName(dbName);
            table.setName(newTableName);

            // 克隆表结构的检查、外键、触发器
            List<PolardbxColumn> columns = this.selectColumns(new DBColumnSelectParam(dbName, null, newTableName));
            DBTableAlertParam<PolardbxTable> alertTableParam = new DBTableAlertParam<>(table);
            alertTableParam.setTable(table);
            alertTableParam.setColumns(new DBColumns<>(columns));
            alertTableParam.setIndexes(DBIndexs.of(this.selectIndexes(this.indexesParam(dbName, null, newTableName))));
            alertTableParam.setChecks(DBChecks.of(checks));
            alertTableParam.setTriggers(DBTriggers.of(triggers));
            alertTableParam.setForeignKeys(DBForeignKeys.of(foreignKeys));
            this.alertTable(alertTableParam);

            // 克隆数据
            if (includeRecord) {
                // 生成列（VIRTUAL/STORED）的值由表达式计算得出，不能显式写入，
                // 否则 PolarDB-X 报 "The value specified for generated column ... is not allowed"，
                // 因此这里按列清单复制，跳过所有生成列。
                List<String> insertColumns = columns.stream()
                        .filter(column -> !column.isGenerated())
                        .map(column -> DBUtil.wrap(column.getName(), this.getDialect()))
                        .toList();
                if (!insertColumns.isEmpty()) {
                    String columnSql = String.join(", ", insertColumns);
                    sql = "INSERT INTO " + DBUtil.wrap(dbName, newTableName, this.getDialect())
                            + " (" + columnSql + ")"
                            + " SELECT " + columnSql + " FROM " + DBUtil.wrap(dbName, tableName, this.getDialect());
                    this.printSql(sql);
                    stmt = connection.prepareStatement(sql);
                    stmt.execute();
                    IOUtil.close(stmt);
                }
            }
        } catch (Exception ex) {
            // 克隆中途失败时库里已经留下了本次新建的表，这里清掉，
            // 避免用户看到报错后重试又撞上「表已存在」
            if (created) {
                try (Statement dropStmt = this.connection(database, schema).createStatement()) {
                    String dropSql = "DROP TABLE IF EXISTS " + DBUtil.wrap(dbName, newTableName, this.getDialect());
                    this.printSql(dropSql);
                    dropStmt.execute(dropSql);
                } catch (Exception ignored) {
                }
            }
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return newTableName;
    }

    @Override
    public void clearTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        String dbName = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "DELETE FROM " + DBUtil.wrap(dbName, tableName, this.getDialect());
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
        String dbName = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "TRUNCATE TABLE " + DBUtil.wrap(dbName, tableName, this.getDialect());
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
        String dbName = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "DROP TABLE " + DBUtil.wrap(dbName, tableName, this.getDialect());
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE TABLE " + DBUtil.wrap(tableName, this.getDialect());
            this.printSql(sql);
            Statement stmt = connection.createStatement();
            ResultSet resultSet = stmt.executeQuery(sql);
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString(2);
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            return createDefinition;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    //    /**
    //     * db是否连接中
    //     *
    //     * @return 结果
    //     */
    //    public boolean isConnecting() {
    //        return this.getState() == ShellConnState.CONNECTING;
    //    }

    @Override
    public int tableSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        try {
            int size = 0;
            Connection connection = this.connection(database, schema);
            DatabaseMetaData metaData = connection.getMetaData();
            ResultSet resultSet = metaData.getTables(null, dbName, "%", TABLE_TYPES);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                if (ShellPolardbxUtil.checkTableType(resultSet, dbName)) {
                    size++;
                }
            }
            IOUtil.close(resultSet);
            return size;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        // int size = 0;
        // try {
        //     Connection connection = this.connection(dbName);
        //     String sql = """
        //             SELECT
        //                 COUNT(*)
        //             FROM
        //                 information_schema.TABLES
        //             WHERE
        //                 TABLE_SCHEMA = ?
        //             AND
        //                 TABLE_TYPE = 'BASE TABLE'
        //             OR
        //                 TABLE_TYPE = 'TABLE'
        //             OR
        //                 TABLE_TYPE = 'SYSTEM VIEW'
        //             OR
        //                 TABLE_TYPE = 'SYSTEM TABLE'
        //             """;
        //     DBUtil.printSql(sql);
        //     PreparedStatement statement = connection.prepareStatement(sql);
        //     statement.setString(1, dbName);
        //     ResultSet resultSet = statement.executeQuery();
        //     DBUtil.printMetaData(resultSet);
        //     if (resultSet.next()) {
        //         size = resultSet.getInt(1);
        //     }
        //     IOUtil.close(resultSet);
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     throw new ShellException(ex);
        // }
        // return size;
    }

    // ===== 视图 =====

    // public PolardbxTable selectFullTable(DBTableSelectParam param) {
    //     try {
    //         String dbName = param.getDbName();
    //         String tableName = param.getTableName();
    //         PolardbxTable table = new PolardbxTable();
    //         table.setDbName(dbName);
    //         table.setName(tableName);
    //         Connection connection = this.connection(dbName, null);
    //         String sql = """
    //                 SELECT
    //                     `AUTO_INCREMENT`, `ROW_FORMAT`, `TABLE_COLLATION`, `TABLE_COMMENT`, `ENGINE`
    //                 FROM
    //                     information_schema.TABLES
    //                 WHERE
    //                     `TABLE_SCHEMA` = ?
    //                 AND
    //                     `TABLE_NAME` = ?
    //                 AND
    //                     `TABLE_TYPE` != 'VIEW'
    //                 """;
    //         this.printSql(sql);
    //         PreparedStatement statement = connection.prepareStatement(sql);
    //         statement.setString(1, dbName);
    //         statement.setString(2, tableName);
    //         ResultSet resultSet = statement.executeQuery();
    //         DBUtil.printMetaData(resultSet);
    //         String showCreateTable = this.showCreateTable(dbName, null, tableName);
    //         while (resultSet.next()) {
    //             String tableEngine = resultSet.getString("ENGINE");
    //             String rowFormat = resultSet.getString("ROW_FORMAT");
    //             Long autoIncrement = resultSet.getLong("AUTO_INCREMENT");
    //             String tableComment = resultSet.getString("TABLE_COMMENT");
    //             String tableCollation = resultSet.getString("TABLE_COLLATION");
    //             table.setEngine(tableEngine);
    //             table.setRowFormat(rowFormat);
    //             table.setComment(tableComment);
    //             table.setAutoIncrement(autoIncrement);
    //             table.setCreateDefinition(showCreateTable);
    //             table.setCharsetAndCollation(tableCollation);
    //         }
    //         IOUtil.close(resultSet);
    //         IOUtil.close(statement);
    //         return table;
    //     } catch (Exception ex) {
    //         ex.printStackTrace();
    //         throw new ShellException(ex);
    //     }
    // }

    //    /**
    //     * 查询视图
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @param viewName 视图名称
    //     * @return 结果
    //     */
    //    public PolardbxView selectViewSimple(String database, String schema, String viewName) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBViewSelectParam param = new DBViewSelectParam(dbName, null, viewName);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        param.setViewName(viewName);
    //        return this.selectView(param);
    //    }

    @Override
    public PolardbxView selectView(DBViewSelectParam entry) {
        String dbName = entry.getDbName();
        String viewName = entry.getViewName();
        try {
            // PolarDB-X 的 information_schema.TABLES 不包含视图，必须以 VIEWS 为驱动表
            String sql = """
                    SELECT
                        v.`TABLE_NAME`,
                        v.`IS_UPDATABLE` AS `UPDATABLE`,
                        v.`CHECK_OPTION` AS `CHECK_OPTION`,
                        v.`VIEW_DEFINITION` AS `DEFINITION`,
                        v.`SECURITY_TYPE` AS `SECURITY_TYPE`
                    FROM
                        information_schema.`VIEWS` v
                    WHERE
                        v.`TABLE_SCHEMA` = ?
                    AND
                        v.`TABLE_NAME` = ?
                    """;
            this.printSql(sql);
            Connection connection = this.connection(dbName, null);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, dbName);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            PolardbxView view = new PolardbxView();
            view.setDbName(dbName);
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String name = resultSet.getString("TABLE_NAME");
                String updatable = resultSet.getString("UPDATABLE");
                String definition = resultSet.getString("DEFINITION");
                String checkOption = resultSet.getString("CHECK_OPTION");
                String securityType = resultSet.getString("SECURITY_TYPE");
                // MySQL/PolarDB-X 视图不支持注释，不再读取固定的 TABLE_COMMENT="VIEW"（原逻辑：String tableComment = resultSet.getString("TABLE_COMMENT");）
                if (entry.isFull()) {
                    //Map<String, String> info = ShellPolardbxHelper.getViewInfo(connection, dbName, tableName);
                    //view.setDefiner(info.get("DEFINER"));
                    //view.setAlgorithm(info.get("ALGORITHM"));
                    //view.setDefinition(info.get("DEFINITION"));
                    //view.setCheckOption(info.get("CHECK_OPTION"));
                    //view.setSecurityType(info.get("SECURITY_TYPE"));
                    //view.setCreateDefinition(info.get("CREATE_VIEW"));
                    //view.setUpdatable(StringUtil.equalsIgnoreCase("YES", info.get("UPDATABLE")));
                    String createView = this.showCreateView(this.view(dbName, null, name));
                    String[] arr = createView.split(" ");
                    for (String string : arr) {
                        if (StringUtil.startWithIgnoreCase(string, "DEFINER=")) {
                            view.setDefiner(string.substring(8));
                        }
                        if (StringUtil.startWithIgnoreCase(string, "ALGORITHM=")) {
                            view.setAlgorithm(string.substring(10));
                        }
                    }
                    view.setCreateDefinition(createView);
                }
                view.setName(name);
                // MySQL/PolarDB-X 视图不支持注释，TABLE_COMMENT 恒为 "VIEW"，不能作为视图注释回填（原逻辑：view.setComment(tableComment);）
                view.setDefinition(definition);
                view.setCheckOption(checkOption);
                view.setSecurityType(securityType);
                // PolarDB-X 的 IS_UPDATABLE 恒为 NO，按视图定义兜底判断可更新性
                view.setUpdatable(StringUtil.equalsIgnoreCase("YES", updatable)
                        || ShellPolardbxHelper.updatableViewBaseTable(definition) != null);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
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

    //    /**
    //     * 查询视图列表
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @return 结果
    //     */
    //    public List<PolardbxView> selectViewsSimple(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBViewSelectParam param = new DBViewSelectParam(dbName, null, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectViews(param);
    //    }

    @Override
    public List<PolardbxView> selectViews(DBViewSelectParam entry) {
        String dbName = entry.getDbName();
        String viewNameFilter = entry.getViewName();
        try {
            List<PolardbxView> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        v.`TABLE_NAME`,
                        v.`IS_UPDATABLE` AS `UPDATABLE`,
                        v.`CHECK_OPTION` AS `CHECK_OPTION`,
                        v.`VIEW_DEFINITION` AS `DEFINITION`,
                        v.`SECURITY_TYPE` AS `SECURITY_TYPE`
                    FROM
                        information_schema.`VIEWS` v
                    WHERE
                        v.`TABLE_SCHEMA` = ?
                    """);
            // 视图名按参数可选收窄
            if (StringUtil.isNotBlank(viewNameFilter)) {
                sql.append(" AND v.`TABLE_NAME` = ?");
            }
            this.printSql(sql.toString());
            Connection connection = this.connection(dbName, null);
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            statement.setString(1, dbName);
            if (StringUtil.isNotBlank(viewNameFilter)) {
                statement.setString(2, viewNameFilter);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                PolardbxView view = new PolardbxView();
                String name = resultSet.getString("TABLE_NAME");
                String updatable = resultSet.getString("UPDATABLE");
                String definition = resultSet.getString("DEFINITION");
                String checkOption = resultSet.getString("CHECK_OPTION");
                // MySQL/PolarDB-X 视图不支持注释，不再读取固定的 TABLE_COMMENT="VIEW"（原逻辑：String tableComment = resultSet.getString("TABLE_COMMENT");）
                String securityType = resultSet.getString("SECURITY_TYPE");
                if (entry.isFull()) {
                    //Map<String, String> info = ShellPolardbxHelper.getViewInfo(connection, dbName, tableName);
                    //view.setDefiner(info.get("DEFINER"));
                    //view.setAlgorithm(info.get("ALGORITHM"));
                    //view.setDefinition(info.get("DEFINITION"));
                    //view.setCheckOption(info.get("CHECK_OPTION"));
                    //view.setSecurityType(info.get("SECURITY_TYPE"));
                    //view.setCreateDefinition(info.get("CREATE_VIEW"));
                    //view.setUpdatable(StringUtil.equalsIgnoreCase("YES", info.get("UPDATABLE")));
                    String createView = this.showCreateView(this.view(dbName, null, name));
                    String[] arr = createView.split(" ");
                    for (String string : arr) {
                        if (StringUtil.startWithIgnoreCase(string, "DEFINER=")) {
                            view.setDefiner(string.substring(8));
                        }
                        if (StringUtil.startWithIgnoreCase(string, "ALGORITHM=")) {
                            view.setAlgorithm(string.substring(10));
                        }
                    }
                    view.setCreateDefinition(createView);
                }
                view.setName(name);
                view.setDbName(dbName);
                // MySQL/PolarDB-X 视图不支持注释，TABLE_COMMENT 恒为 "VIEW"，不能作为视图注释回填（原逻辑：view.setComment(tableComment);）
                view.setDefinition(definition);
                view.setCheckOption(checkOption);
                view.setSecurityType(securityType);
                // PolarDB-X 的 IS_UPDATABLE 恒为 NO，按视图定义兜底判断可更新性
                view.setUpdatable(StringUtil.equalsIgnoreCase("YES", updatable)
                        || ShellPolardbxHelper.updatableViewBaseTable(definition) != null);
                list.add(view);
            }
            // 关闭连接和释放资源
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
    public List<PolardbxColumn> viewColumns(DBColumnSelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String viewName = param.getTableName();
        String dbName = this.scopeOf(database, schema);
        //        try {
        //            if (StringUtil.isBlank(viewName)) {
        //                return Collections.emptyList();
        //            }
        //            String sql = """
        //                    SELECT
        //                        a.EXTRA as COLUMN_EXTRA,
        //                        a.COLUMN_KEY as COLUMN_KEY,
        //                        a.COLUMN_COMMENT as REMARKS,
        //                        a.COLUMN_TYPE as COLUMN_TYPE,
        //                        a.COLUMN_NAME as COLUMN_NAME,
        //                        a.IS_NULLABLE as IS_NULLABLE,
        //                        a.COLUMN_DEFAULT as COLUMN_DEF,
        //                        a.COLLATION_NAME as COLLATION_NAME,
        //                        a.CHARACTER_SET_NAME as CHARSET_NAME,
        //                        a.ORDINAL_POSITION as ORDINAL_POSITION
        //                    FROM
        //                        INFORMATION_SCHEMA.`COLUMNS` a
        //                    WHERE
        //                        a.TABLE_SCHEMA = ?
        //                    AND
        //                        a.TABLE_NAME = ?
        //                    """;
        //            this.printSql(sql);
        //            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql);
        //            statement.setString(1, dbName);
        //            statement.setString(2, viewName);
        //            ResultSet resultSet = statement.executeQuery();
        //            // 打印元数据
        //            DBUtil.printMetaData(resultSet);
        //            Map<String, PolardbxColumn> columns = new HashMap<>();
        //            while (resultSet.next()) {
        //                Object def = resultSet.getObject("COLUMN_DEF");
        //                String remarks = resultSet.getString("REMARKS");
        //                int position = resultSet.getInt("ORDINAL_POSITION");
        //                String nullable = resultSet.getString("IS_NULLABLE");
        //                // String columnKey = resultSet.getString("COLUMN_KEY");
        //                String columnType = resultSet.getString("COLUMN_TYPE");
        //                String columnName = resultSet.getString("COLUMN_NAME");
        //                String charsetName = resultSet.getString("CHARSET_NAME");
        //                String columnExtra = resultSet.getString("COLUMN_EXTRA");
        //                String collationName = resultSet.getString("COLLATION_NAME");
        //                PolardbxColumn column = new PolardbxColumn();
        //                column.initColumn(columnType, columnExtra);
        //                column.setDbName(dbName);
        //                column.setName(columnName);
        //                column.setComment(remarks);
        //                column.setDefaultValue(def);
        //                column.setPosition(position);
        //                column.setCharset(charsetName);
        //                column.setTableName(viewName);
        //                column.setCollation(collationName);
        //                column.setNullable("yes".equalsIgnoreCase(nullable));
        //                // column.setPrimaryKey("pri".equalsIgnoreCase(columnKey));
        //                columns.put(columnName, column);
        //            }
        //            IOUtil.close(resultSet);
        //            IOUtil.close(statement);
        //
        //            sql = "SELECT * FROM " + DBUtil.wrap(dbName, viewName, this.getDialect()) + " LIMIT 1";
        //            this.printSql(sql);
        //            PreparedStatement statement1 = this.connection(database, schema).prepareStatement(sql);
        //            ResultSet resultSet1 = statement1.executeQuery();
        //            DBUtil.printMetaData(resultSet1);
        //            DBColumns<PolardbxColumn> dbColumns = ShellPolardbxHelper.parseColumns(resultSet1);
        //            IOUtil.close(resultSet1);
        //            IOUtil.close(statement1);
        //
        //            // 初始化状态
        //            for (PolardbxColumn value : columns.values()) {
        //                PolardbxColumn dbColumn = dbColumns.column(value.getName());
        //                if (dbColumn != null) {
        //                    value.setNullable(dbColumn.isNullable());
        //                    value.setAutoIncrement(dbColumn.isAutoIncrement());
        //                }
        //                value.initStatus();
        //            }
        //            // 返回排序后的数据
        //            return CollectionUtil.sort(columns.values(), Comparator.comparingInt(PolardbxColumn::getPosition));
        //        } catch (Exception ex) {
        //            ex.printStackTrace();
        //            throw new ShellException(ex);
        //        }
        // PolarDB-X 的库与模式同义，统一折算成库名再查字段
        List<PolardbxColumn> columns = this.selectColumns(new DBColumnSelectParam(dbName, null, viewName));
        // PolarDB-X 的视图列在 SHOW FULL COLUMNS 中 Default 返回的是字符串 "NULL"，并非真实默认值，
        // 不清理会导致新增记录时把 "NULL" 当默认值写入所有列，报 Incorrect integer value
        for (PolardbxColumn column : columns) {
            if (column.getDefaultValue() instanceof String def && StringUtil.equalsIgnoreCase(def.trim(), "NULL")) {
                column.setDefaultValue(null);
            }
        }
        this.initViewGeneratedColumns(dbName, viewName, columns);
        // 视图列本身没有主键标记，可更新视图补回基表主键，记录页才能精确定位
        try {
            Connection connection = this.connection(dbName, null);
            ShellPolardbxHelper.initViewPrimaryKey(connection, dbName, viewName, columns);
            // 简单单表视图写回基础表时，沿用基础列的默认值/自增/可空信息，新增记录才能像操作基础表一样使用默认值
            String baseTable = ShellPolardbxHelper.updatableViewBaseTable(connection, dbName, viewName);
            if (StringUtil.isNotBlank(baseTable) && !StringUtil.equalsIgnoreCase(baseTable, viewName)) {
                List<PolardbxColumn> baseColumns = this.selectColumns(new DBColumnSelectParam(dbName, null, baseTable));
                for (PolardbxColumn column : columns) {
                    PolardbxColumn baseColumn = baseColumns.stream()
                            .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), column.getName()))
                            .findFirst().orElse(null);
                    if (baseColumn != null) {
                        column.setAutoIncrement(baseColumn.isAutoIncrement());
                        column.setNullable(baseColumn.isNullable());
                        if (baseColumn.getDefaultValue() != null) {
                            column.setDefaultValue(baseColumn.getDefaultValue());
                        }
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Init polardbx view primary key failed: {}", ex.getMessage());
        }
        return columns;
    }

    @Override
    public List<PolardbxRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        try {
            String dbName = this.scopeOf(param.getDbName(), param.getSchema());
            String viewName = param.getTableName();
            Long start = param.getStart();
            Long limit = param.getLimit();
            List<? extends DBRecordFilter> filters = param.getFilters();
            List<? extends DBColumn> columns = param.getColumns();
            Connection connection = this.connection(dbName, null);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(dbName, viewName, this.getDialect()));
            String filterCondition = DBUtil.buildCondition(filters);
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            if (start != null && limit != null) {
                builder.append(" LIMIT ").append(start).append(",").append(limit);
            }
            String sql = builder.toString();
            this.printSql(sql);
            List<PolardbxRecord> records = new ArrayList<>();
            boolean updatable = ShellPolardbxHelper.isViewUpdatable(connection, dbName, viewName);
            DBColumns<PolardbxColumn> recordColumns = CollectionUtil.isEmpty(columns)
                    ? new DBColumns<>(this.viewColumns(new DBColumnSelectParam(dbName, null, viewName)))
                    : DBColumns.of(columns);
            List<Object[]> rows = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                DBUtil.printMetaData(resultSet);
                while (resultSet.next()) {
                    Object[] row = new Object[recordColumns.size()];
                    int index = 0;
                    for (PolardbxColumn column : recordColumns) {
                        row[index++] = resultSet.getObject(column.getName());
                    }
                    rows.add(row);
                }
            }
            for (Object[] row : rows) {
                PolardbxRecord record = new PolardbxRecord(recordColumns, !updatable);
                int index = 0;
                for (PolardbxColumn column : recordColumns) {
                    Object data = row[index++];
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellPolardbxHelper.getGeometryString(connection, data);
                    }
                    data = ShellPolardbxDataUtil.valueStandardization(column, data);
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
        String dbName = this.scopeOf(database, schema);
        boolean result;
        try {
            DatabaseMetaData metaData = this.connection(database, schema).getMetaData();
            ResultSet resultSet = metaData.getTables(null, dbName, viewName, new String[]{"VIEW"});
            result = resultSet.next();
            IOUtil.close(resultSet);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return result;
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        try {
            Statement statement = this.connection(param.getDbName(), null).createStatement();
            String sql = DBViewCreateSqlGenerator.generateSqlSingle(param, PolardbxViewCreateSqlGenerator.class);
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        try {
            Statement statement = this.connection(param.getDbName(), null).createStatement();
            String sql = DBViewAlertSqlGenerator.generateSqlSingle(param, PolardbxViewAlertSqlGenerator.class);
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void renameView(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldViewName = entry.getName();
        String newViewName = entry.getNewName();
        String dbName = this.scopeOf(database, schema);
        if (this.isPolardbxServer()) {
            // PolarDB-X 不支持 RENAME TABLE 作用于视图（PXC-4642 Unknown table），按定义重建新视图后删除旧视图
            try {
                String sql = this.showCreateView(this.view(dbName, null, oldViewName));
                sql = sql.replace("VIEW " + DBUtil.wrap(oldViewName, this.getDialect()), "VIEW " + DBUtil.wrap(newViewName, this.getDialect()));
                sql = sql.replace("VIEW " + DBUtil.wrap(dbName, oldViewName, this.getDialect()), "VIEW " + DBUtil.wrap(dbName, newViewName, this.getDialect()));
                this.printSql(sql);
                try (Statement statement = this.connection(database, schema).createStatement()) {
                    statement.execute(sql);
                }
                this.dropView(this.view(dbName, null, oldViewName));
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                throw new ShellException(ex);
            }
            return;
        }
        this.renameTable(new DBRenameParam(dbName, null, oldViewName, newViewName));
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        String dbName = this.scopeOf(database, schema);
        String sql = this.showCreateView(this.view(dbName, null, viewName));
        try {
            sql = sql.replace("VIEW " + DBUtil.wrap(viewName, this.getDialect()), "VIEW " + DBUtil.wrap(newViewName, this.getDialect()));
            sql = sql.replace("VIEW " + DBUtil.wrap(dbName, viewName, this.getDialect()), "VIEW " + DBUtil.wrap(dbName, newViewName, this.getDialect()));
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
    public void dropView(DBView view) {
        String dbName = this.scopeOf(view.getDbName(), view.getSchema());
        String sql = "DROP VIEW IF EXISTS " + DBUtil.wrap(dbName, view.getName(), this.getDialect());
        this.executeSqlSimple(dbName, null, sql);
    }

    @Override
    public String showCreateView(DBView view) {
        String database = view.getDbName();
        String schema = view.getSchema();
        String viewName = view.getName();
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE VIEW " + DBUtil.wrap(viewName, this.getDialect());
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("Create View");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return createDefinition;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 初始化视图生成列。PolarDB-X 视图自身不保留基表的生成列标记。
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @param columns  视图字段列表
     */
    private void initViewGeneratedColumns(String dbName, String viewName, List<PolardbxColumn> columns) {
        String sql = """
                SELECT DISTINCT
                    C.COLUMN_NAME,
                    C.EXTRA,
                    C.GENERATION_EXPRESSION
                FROM INFORMATION_SCHEMA.VIEW_TABLE_USAGE V
                JOIN INFORMATION_SCHEMA.COLUMNS C
                  ON C.TABLE_SCHEMA = V.TABLE_SCHEMA
                 AND C.TABLE_NAME = V.TABLE_NAME
                WHERE V.VIEW_SCHEMA = ?
                  AND V.VIEW_NAME = ?
                  AND C.EXTRA LIKE '%GENERATED%'
                """;
        try (PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql)) {
            statement.setString(1, dbName);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String columnName = resultSet.getString("COLUMN_NAME");
                    PolardbxColumn column = columns.stream()
                            .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), columnName))
                            .findFirst().orElse(null);
                    if (column == null) {
                        continue;
                    }
                    column.setGenerated(true);
                    String extra = resultSet.getString("EXTRA");
                    column.setGeneratedStorage(StringUtil.containsIgnoreCase(extra, "STORED")
                            ? "STORED" : "VIRTUAL");
                    column.setGeneratedExpression(resultSet.getString("GENERATION_EXPRESSION"));
                }
            }
        } catch (Exception ex) {
            this.initViewGeneratedColumnsFromDefinition(dbName, viewName, columns);
        }
    }

    /**
     * 从视图定义提取基表并识别生成列，兼容不提供 VIEW_TABLE_USAGE 的 PolarDB-X。
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @param columns  视图字段列表
     */
    private void initViewGeneratedColumnsFromDefinition(String dbName, String viewName,
                                                        List<PolardbxColumn> columns) {
        try {
            String definition;
            try (PreparedStatement statement = this.connection(dbName, null).prepareStatement(
                    "SELECT VIEW_DEFINITION FROM INFORMATION_SCHEMA.VIEWS "
                            + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?")) {
                statement.setString(1, dbName);
                statement.setString(2, viewName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    definition = resultSet.next() ? resultSet.getString(1) : null;
                }
            }
            if (StringUtil.isBlank(definition)) {
                return;
            }
            Matcher matcher = Pattern.compile(
                            "(?is)\\b(?:FROM|JOIN)\\s+((?:`(?:``|[^`])++`|[A-Za-z0-9_$]+)"
                                    + "(?:\\s*\\.\\s*(?:`(?:``|[^`])++`|[A-Za-z0-9_$]+))?)")
                    .matcher(definition);
            Map<String, String> tableRefs = new LinkedHashMap<>();
            while (matcher.find()) {
                String[] parts = matcher.group(1).split("\\s*\\.\\s*");
                String tableName = unquoteIdentifier(parts[parts.length - 1]);
                String tableDb = parts.length > 1
                        ? unquoteIdentifier(parts[parts.length - 2]) : dbName;
                tableRefs.putIfAbsent(tableDb + "\0" + tableName, tableDb);
            }
            String columnSql = "SELECT COLUMN_NAME, EXTRA, GENERATION_EXPRESSION "
                    + "FROM INFORMATION_SCHEMA.COLUMNS "
                    + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND EXTRA LIKE '%GENERATED%'";
            try (PreparedStatement columnStatement = this.getConnManager()
                    .connection(dbName).prepareStatement(columnSql)) {
                for (Map.Entry<String, String> entry : tableRefs.entrySet()) {
                    String tableName = entry.getKey().substring(entry.getValue().length() + 1);
                    columnStatement.setString(1, entry.getValue());
                    columnStatement.setString(2, tableName);
                    try (ResultSet resultSet = columnStatement.executeQuery()) {
                        while (resultSet.next()) {
                            String columnName = resultSet.getString("COLUMN_NAME");
                            PolardbxColumn column = columns.stream()
                                    .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), columnName))
                                    .findFirst().orElse(null);
                            if (column != null) {
                                column.setGenerated(true);
                                String extra = resultSet.getString("EXTRA");
                                column.setGeneratedStorage(StringUtil.containsIgnoreCase(extra, "STORED")
                                        ? "STORED" : "VIRTUAL");
                                column.setGeneratedExpression(resultSet.getString("GENERATION_EXPRESSION"));
                            }
                        }
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    @Override
    public int viewSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        try {
            int size = 0;
            Connection connection = this.connection(database, schema);
            DatabaseMetaData metaData = connection.getMetaData();
            ResultSet resultSet = metaData.getTables(null, dbName, "%", VIEW_TYPES);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                if (ShellPolardbxUtil.checkViewType(resultSet, dbName)) {
                    size++;
                }
            }
            IOUtil.close(resultSet);
            return size;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 字段 =====

    @Override
    public List<PolardbxColumn> selectColumns(DBColumnSelectParam param) {
        try {
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            DBColumns<PolardbxColumn> columns = new DBColumns<>();
            Connection connection = this.connection(dbName, null);
            String sql = "SHOW FULL COLUMNS FROM " + DBUtil.wrap(dbName, tableName, this.getDialect());
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            // ordinal position 与 H2/PostgreSQL 对齐，从 1 开始（旧实现从 0 开始）。
            int position = 1;
            while (resultSet.next()) {
                String key = resultSet.getString("Key");
                String type = resultSet.getString("Type");
                String field = resultSet.getString("Field");
                Object def = resultSet.getObject("Default");
                String extra = resultSet.getString("Extra");
                String nullable = resultSet.getString("Null");
                String comment = resultSet.getString("Comment");
                String collation = resultSet.getString("COLLATION");

                PolardbxColumn column = new PolardbxColumn();
                column.parseKey(key);
                column.setType(type);
                column.parseExtra(extra);
                // 普通列没有生成列相关Extra，也要记录明确初始状态，供表设计判断类型切换。
                column.setGenerated(column.isGenerated());
                column.setGeneratedStorage(column.getGeneratedStorage());
                column.parseCollation(collation);

                column.setName(field);
                column.setDbName(dbName);
                column.setComment(comment);
                column.setDefaultValue(def);
                column.setPosition(position++);
                column.setTableName(tableName);
                column.setNullable("yes".equalsIgnoreCase(nullable));
                columns.add(column);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            String generationSql = """
                    SELECT COLUMN_NAME, GENERATION_EXPRESSION
                    FROM INFORMATION_SCHEMA.COLUMNS
                    WHERE TABLE_SCHEMA = ?
                    AND TABLE_NAME = ?
                    """;
            PreparedStatement generationStatement = connection.prepareStatement(generationSql);
            generationStatement.setString(1, dbName);
            generationStatement.setString(2, tableName);
            ResultSet generationResult = generationStatement.executeQuery();
            while (generationResult.next()) {
                PolardbxColumn column = columns.column(generationResult.getString("COLUMN_NAME"));
                if (column != null && column.isGenerated()) {
                    String expression = generationResult.getString("GENERATION_EXPRESSION");
                    if (StringUtil.isNotBlank(expression)) {
                        column.setGeneratedExpression(
                                ShellPolardbxHelper.unescapeGenerationExpression(expression));
                    }
                }
            }
            IOUtil.close(generationResult);
            IOUtil.close(generationStatement);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 约束与键 =====

    @Override
    public List<PolardbxCheck> selectChecks(DBCheckSelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String checkName = param.getCheckName();
        String tableName = param.getTableName();
        String dbName = this.scopeOf(database, schema);
        if (!this.isSupportCheckFeature()) {
            return List.of();
        }
        try {
            // String sql = """
            //         SELECT
            //             CHECK_CLAUSE AS 'CLAUSE',
            //             CONSTRAINT_NAME AS 'NAME',
            //             TABLE_NAME AS 'TABLE_NAME',
            //             CONSTRAINT_SCHEMA AS 'DB_NAME'
            //         FROM
            //             information_schema.CHECK_CONSTRAINTS
            //         WHERE
            //             CONSTRAINT_SCHEMA = ?
            //         AND
            //             TABLE_NAME = ?;
            //         """;
            String sql = """
                    SELECT
                        tc.CONSTRAINT_SCHEMA AS 'DB_NAME',
                        tc.CONSTRAINT_NAME AS 'NAME',
                        tc.TABLE_NAME AS 'TABLE_NAME',
                        cc.CHECK_CLAUSE as 'CLAUSE'
                    FROM
                        INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc
                    LEFT JOIN
                        INFORMATION_SCHEMA.CHECK_CONSTRAINTS cc
                    ON
                        tc.CONSTRAINT_SCHEMA = cc.CONSTRAINT_SCHEMA
                    AND
                        tc.CONSTRAINT_NAME = cc.CONSTRAINT_NAME
                    WHERE
                        tc.CONSTRAINT_TYPE = 'CHECK'
                    AND
                        tc.CONSTRAINT_SCHEMA = ?
                    """;
            // 表名与检查名均为可选条件，两者都为空时查询作用域下全部检查约束
            StringBuilder sqlBuilder = new StringBuilder(sql);
            if (StringUtil.isNotBlank(tableName)) {
                sqlBuilder.append(" AND tc.TABLE_NAME = ?");
            }
            if (StringUtil.isNotBlank(checkName)) {
                sqlBuilder.append(" AND tc.CONSTRAINT_NAME = ?");
            }
            sqlBuilder.append(" ORDER BY tc.TABLE_NAME, tc.CONSTRAINT_NAME");
            this.printSql(sqlBuilder.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sqlBuilder.toString());
            int index = 1;
            statement.setString(index++, dbName);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(index++, tableName);
            }
            if (StringUtil.isNotBlank(checkName)) {
                statement.setString(index, checkName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<PolardbxCheck> checks = new ArrayList<>();
            while (resultSet.next()) {
                PolardbxCheck check = new PolardbxCheck();
                String name = resultSet.getString("NAME");
                String clause = resultSet.getString("CLAUSE");
                check.setName(name);
                check.setClause(clause);
                check.setDbName(dbName);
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

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 查询检查
    //     *
    //     * @param dbName    数据库
    //     * @param tableName 表名称
    //     * @return 结果
    //     */
    //    public List<PolardbxCheck> selectChecks(String dbName, String tableName) {
    //        return this.selectChecks(dbName, null, tableName);
    //    }

    @Override
    public List<PolardbxForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String tableName = param.getTableName();
        String dbName = this.scopeOf(database, schema);
        try {
            // 查询外键
            String sql = """
                    SELECT
                        a.COLUMN_NAME AS 'FKCOLUMN_NAME',
                        a.REFERENCED_TABLE_SCHEMA AS 'PKTABLE_CAT',
                        a.REFERENCED_TABLE_NAME AS 'PKTABLE_NAME',
                        a.REFERENCED_COLUMN_NAME AS 'PKCOLUMN_NAME',
                        a.CONSTRAINT_NAME AS 'FK_NAME',
                        a1.UPDATE_RULE,
                        a1.DELETE_RULE
                    FROM
                        information_schema.KEY_COLUMN_USAGE a
                    JOIN
                        information_schema.REFERENTIAL_CONSTRAINTS a1
                    ON
                        a.CONSTRAINT_NAME = a1.CONSTRAINT_NAME
                    WHERE
                        a.REFERENCED_TABLE_SCHEMA = ?
                    AND
                        a.TABLE_NAME = ?
                    AND
                        a.REFERENCED_TABLE_NAME IS NOT NULL;
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql);
            statement.setString(1, dbName);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, PolardbxForeignKey> foreignKeyMap = new HashMap<>();
            while (resultSet.next()) {
                String fkName = resultSet.getString("FK_NAME");
                String fkColumnName = resultSet.getString("FKCOLUMN_NAME");
                String pkColumnName = resultSet.getString("PKCOLUMN_NAME");
                PolardbxForeignKey foreignKey = foreignKeyMap.get(fkName);
                if (foreignKey == null) {
                    String pkTableName = resultSet.getString("PKTABLE_NAME");
                    String pkTableCat = resultSet.getString("PKTABLE_CAT");
                    String updateRule = resultSet.getString("UPDATE_RULE");
                    String deleteRule = resultSet.getString("DELETE_RULE");
                    foreignKey = new PolardbxForeignKey();
                    foreignKey.setName(fkName);
                    foreignKey.setUpdatePolicy(updateRule == null ? null : updateRule.toUpperCase(Locale.ROOT));
                    foreignKey.setDeletePolicy(deleteRule == null ? null : deleteRule.toUpperCase(Locale.ROOT));
                    foreignKey.setReferencedTable(pkTableName);
                    foreignKey.setReferencedDatabase(pkTableCat);
                    foreignKeyMap.put(fkName, foreignKey);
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
    public boolean existPrimaryKey(DBTable object) {
        String dbName = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Connection connection = this.connection(dbName, schema);
            String sql = "SHOW INDEX FROM "
                    + DBUtil.wrap(dbName, tableName, this.getDialect())
                    + " WHERE Key_name = 'PRIMARY'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            ResultSet resultSet = stmt.executeQuery();
            DBUtil.printMetaData(resultSet);
            boolean exist = resultSet.next();
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            return exist;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 索引 =====

    //    /**
    //     * 查询索引
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @param tableName 表名称
    //     * @return 结果
    //     */
    //    public List<PolardbxIndex> selectIndexes(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        try {
    //            Connection connection = this.connection(database, schema);
    //            Statement statement = connection.createStatement();
    //            String sql = "SHOW INDEX FROM " + DBUtil.wrap(dbName, tableName, this.getDialect());
    //            this.printSql(sql);
    //            ResultSet resultSet = statement.executeQuery(sql);
    //            // 打印元数据
    //            DBUtil.printMetaData(resultSet);
    //            Map<String, PolardbxIndex> indexMap = new HashMap<>();
    //            while (resultSet.next()) {
    //                String keyName = resultSet.getString("Key_name");
    //                // 主键类型的跳过
    //                if ("Primary".equalsIgnoreCase(keyName)) {
    //                    continue;
    //                }
    //                PolardbxIndex tableIndex = indexMap.get(keyName);
    //                String columnName = resultSet.getString("Column_name");
    //                if (tableIndex == null) {
    //                    int noneUnique = resultSet.getInt("Non_unique");
    //                    int seqInIndex = resultSet.getInt("Seq_in_index");
    //                    String indexType = resultSet.getString("Index_type");
    //                    String indexComment = resultSet.getString("Index_comment");
    //                    tableIndex = new PolardbxIndex();
    //                    tableIndex.setName(keyName);
    //                    tableIndex.setSeqIndex(seqInIndex);
    //                    tableIndex.setComment(indexComment);
    //                    tableIndex.type(indexType, noneUnique);
    //                    indexMap.put(keyName, tableIndex);
    //                }
    //                int subPart = resultSet.getInt("Sub_Part");
    //                tableIndex.addColumn(columnName, subPart);
    //            }
    //            IOUtil.close(resultSet);
    //            IOUtil.close(statement);
    //            return new ArrayList<>(indexMap.values());
    //        } catch (Exception ex) {
    //            throw new ShellException(ex);
    //        }
    //    }

    //    /**
    //     * 查询索引列表（数据库级别，包含所属表名称）
    //     *
    //     * @param param 查询参数，包含数据库名称与索引名称
    //     * @return 索引列表
    //     */
    //    public List<PolardbxIndex> selectIndexes(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        return this.selectIndexes(this.indexesParam(dbName));
    //    }

    @Override
    public List<PolardbxIndex> selectIndexes(DBIndexSelectParam param) {
        String dbName = param.getScope();
        String indexName = param.getIndexName();
        String tableNameFilter = param.getTableName();
        try {
            String sql = """
                    SELECT
                        TABLE_NAME AS "Table_name",
                        INDEX_NAME AS "Key_name",
                        COLUMN_NAME AS "Column_name",
                        SEQ_IN_INDEX AS "Seq_in_index",
                        NON_UNIQUE AS "Non_unique",
                        INDEX_TYPE AS "Index_type",
                        SUB_PART AS "Sub_part",
                        INDEX_COMMENT AS "Index_comment"
                    FROM
                        information_schema.STATISTICS
                    WHERE
                        TABLE_SCHEMA = ?
                    """;
            // 表名与索引名均为可选条件，按 AND 组合；只给索引名时不排除主键索引
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql += " AND TABLE_NAME = ?";
            }
            if (StringUtil.isNotBlank(indexName)) {
                sql += " AND INDEX_NAME = ?";
            } else {
                sql += " AND INDEX_NAME <> 'PRIMARY'";
            }
            sql += " ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX";
            this.printSql(sql);
            Connection connection = this.connection(dbName, null);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, dbName);
            int paramIndex = 2;
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(paramIndex++, tableNameFilter);
            }
            if (StringUtil.isNotBlank(indexName)) {
                statement.setString(paramIndex, indexName);
            }
            ResultSet resultSet = statement.executeQuery();
            Map<String, PolardbxIndex> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String tableName = resultSet.getString("Table_name");
                String keyName = resultSet.getString("Key_name");
                String columnName = resultSet.getString("Column_name");
                String mapKey = tableName + "." + keyName;
                PolardbxIndex index = indexMap.get(mapKey);
                if (index == null) {
                    index = new PolardbxIndex();
                    index.setName(keyName);
                    index.setTableName(tableName);
                    index.setSeqIndex(resultSet.getInt("Seq_in_index"));
                    index.setComment(resultSet.getString("Index_comment"));
                    index.type(resultSet.getString("Index_type"), resultSet.getInt("Non_unique"));
                    indexMap.put(mapKey, index);
                }
                if (StringUtil.isNotBlank(columnName)) {
                    index.addColumn(columnName, resultSet.getInt("Sub_part"));
                }
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return new ArrayList<>(indexMap.values());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String indexName = object.getName();
        String dbName = this.scopeOf(database, schema);
        try {
            List<PolardbxIndex> indexes = this.selectIndexes(new DBIndexSelectParam(dbName, dbName, indexName));
            if (CollectionUtil.isEmpty(indexes)) {
                return null;
            }
            PolardbxIndex index = indexes.getFirst();
            // 函数索引等无法解析字段的场景，不使用构建的定义
            if (CollectionUtil.isEmpty(index.getColumns())) {
                return null;
            }
            StringBuilder builder = new StringBuilder("CREATE ");
            // 类型前缀
            if (index.isUnique()) {
                builder.append("UNIQUE ");
            }
            String typeName = index.typeName();
            if (typeName != null) {
                builder.append(typeName).append(" ");
            }
            builder.append("INDEX ")
                    .append(DBUtil.wrap(index.getName(), this.getDialect()))
                    .append(" ON ")
                    .append(DBUtil.wrap(dbName, index.getTableName(), this.getDialect()))
                    .append(" (");
            for (DBIndexColumn column : index.getColumns()) {
                builder.append(DBUtil.wrap(column.getColumnName(), this.getDialect()));
                if (column.getSubPart() != null && column.getSubPart() > 0) {
                    builder.append("(").append(column.getSubPart()).append(")");
                }
                builder.append(",");
            }
            StringUtil.deleteLast(builder, ",");
            builder.append(")");
            // 索引方式
            if (StringUtil.isNotBlank(index.methodName())) {
                builder.append(" USING ").append(index.methodName());
            }
            // 索引注释
            if (StringUtil.isNotBlank(index.getComment())) {
                builder.append(" COMMENT ").append(DBUtil.wrapData(index.getComment(), this.getDialect()));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        //        if (CollectionUtil.isEmpty(sqlList)) {
        //            return;
        //        }
        //        Connection connection = null;
        //        try {
        //            connection = this.connection(database, schema);
        //            connection.setAutoCommit(false);
        //            Statement statement = connection.createStatement();
        //            for (String sql : sqlList) {
        //                if (StringUtil.isBlank(sql)) {
        //                    continue;
        //                }
        //                String execSql = ShellIndexHelper.stripTerminator(sql);
        //                this.printSql(execSql);
        //                statement.execute(execSql);
        //            }
        //            connection.commit();
        //            IOUtil.close(statement);
        //        } catch (Exception ex) {
        //            ex.printStackTrace();
        //            DBUtil.rollback(connection);
        //            throw new ShellException(ex);
        //        }
        List<String> list = new ArrayList<>();
        for (String sql : sqlList) {
            String execSql = ShellIndexHelper.stripTerminator(sql);
            list.add(execSql);
        }
        DBClient.super.executeIndexSql(database, schema, list);
    }

    // ===== 触发器 =====

    //    /**
    //     * 查询触发器列表
    //     *
    //     * @param database  库名称
    //     * @param schema    模式名称
    //     * @param tableName 表名称
    //     * @return 结果
    //     */
    //    public DBObjects<PolardbxTrigger> selectTriggers(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTriggerSelectParam param = new DBTriggerSelectParam(dbName, null, null);
    //        param.setFull(true);
    //        param.setDbName(dbName);
    //        param.setTableName(tableName);
    //        return this.selectTriggers(param);
    //    }

    //    /**
    //     * 查询触发器列表
    //     *
    //     * @param dbName 数据库名称
    //     * @return 结果
    //     */
    //    public List<PolardbxTrigger> selectTriggers(String dbName) {
    //        try {
    //            String sql = """
    //                    SELECT
    //                        TRIGGER_NAME,
    //                        ACTION_TIMING,
    //                        ACTION_STATEMENT,
    //                        EVENT_MANIPULATION,
    //                        EVENT_OBJECT_TABLE
    //                    FROM
    //                        INFORMATION_SCHEMA.TRIGGERS
    //                    WHERE
    //                        TRIGGER_SCHEMA = ?
    //                    """;
    //            this.printSql(sql);
    //            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql);
    //            statement.setString(1, dbName);
    //            ResultSet resultSet = statement.executeQuery();
    //            List<PolardbxTrigger> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                PolardbxTrigger trigger = new PolardbxTrigger();
    //                String name = resultSet.getString("TRIGGER_NAME");
    //                String timing = resultSet.getString("ACTION_TIMING");
    //                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
    //                String manipulation = resultSet.getString("EVENT_MANIPULATION");
    //                String actionStatement = resultSet.getString("ACTION_STATEMENT");
    //                trigger.setName(name);
    //                trigger.setTableName(tableName);
    //                trigger.setDefinition(actionStatement);
    //                trigger.setPolicy(timing, manipulation);
    //                list.add(trigger);
    //            }
    //            IOUtil.close(resultSet);
    //            IOUtil.close(statement);
    //            return list;
    //        } catch (Exception ex) {
    //            throw new ShellException(ex);
    //        }
    //    }

    @Override
    public DBObjects<PolardbxTrigger> selectTriggers(DBTriggerSelectParam param) {
        try {
            String dbName = param.getDbName();
            String tableNameFilter = param.getTableName();
            String triggerName = param.getTriggerName();
            PreparedStatement statement;
            Connection connection = this.connection(dbName, null);
            // 表名与触发器名均为可选条件，按 AND 组合；都为空时查询库下全部触发器
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        TRIGGER_NAME,
                        ACTION_TIMING,
                        ACTION_STATEMENT,
                        EVENT_MANIPULATION,
                        EVENT_OBJECT_TABLE
                    FROM
                        INFORMATION_SCHEMA.TRIGGERS
                    WHERE
                        TRIGGER_SCHEMA = ?
                    """);
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql.append(" AND EVENT_OBJECT_TABLE = ?");
            }
            if (StringUtil.isNotBlank(triggerName)) {
                sql.append(" AND TRIGGER_NAME = ?");
            }
            this.printSql(sql.toString());
            statement = connection.prepareStatement(sql.toString());
            int paramIndex = 1;
            statement.setString(paramIndex++, dbName);
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(paramIndex++, tableNameFilter);
            }
            if (StringUtil.isNotBlank(triggerName)) {
                statement.setString(paramIndex, triggerName);
            }

            ResultSet resultSet = statement.executeQuery();
            DBObjects<PolardbxTrigger> list = new DBObjects<>();
            while (resultSet.next()) {
                PolardbxTrigger trigger = new PolardbxTrigger();
                String name = resultSet.getString("TRIGGER_NAME");
                String timing = resultSet.getString("ACTION_TIMING");
                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
                String manipulation = resultSet.getString("EVENT_MANIPULATION");
                String actionStatement = resultSet.getString("ACTION_STATEMENT");
                // 触发器在库级别命名，后续查询定义、删除都要靠这个库名，缺了会报 No database selected
                trigger.setDbName(dbName);
                trigger.setName(name);
                trigger.setTableName(tableName);
                trigger.setDefinition(actionStatement);
                trigger.setPolicy(timing, manipulation);
                if (param.isFull()) {
                    trigger.setCreateDefinition(this.showCreateTrigger(this.trigger(dbName, null, name)));
                }
                list.add(trigger);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return list;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 判断索引是否存在
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 是否存在
     */
    /*
    public boolean existIndex(String database, String schema, String indexName) {
        String dbName = this.scopeOf(database, schema);
        try {
            String sql = "SELECT COUNT(1) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = ? AND INDEX_NAME = ?";
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, dbName);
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
    public void dropTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        String scope = this.scopeOf(database, schema);
        String sql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(scope, triggerName, this.getDialect());
        this.executeTriggerSql(scope, null, List.of(sql));
    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            // 不带库名的 SHOW CREATE TRIGGER 依赖连接的默认库，连接没选库时直接报 No database selected
            //            String sql = StringUtil.isBlank(dbName)
            //                    ? "SHOW CREATE TRIGGER " + DBUtil.wrap(triggerName, this.getDialect())
            //                    : "SHOW CREATE TRIGGER " + DBUtil.wrap(dbName, triggerName, this.getDialect());
            String sql = "SHOW CREATE TRIGGER " + DBUtil.wrap(dbName, triggerName, this.getDialect());
            this.printSql(sql);
            Statement statement = connection.createStatement();
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery(sql);
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("Sql Original Statement");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return createDefinition;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 序列 =====

    @Override
    @SuppressWarnings("unchecked")
    public <T extends DBSequence> List<T> selectSequences(DBSequenceSelectParam param) {
        List<PolardbxSequence> list = new ArrayList<>();
        String dbName = this.scopeOf(param.getDbName(), param.getSchema());
        try {
            Connection connection = this.connection(dbName, null);
            String sql = "SHOW SEQUENCES";
            this.printSql(sql);
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                while (resultSet.next()) {
                    String schemaName = this.optionalString(resultSet, "SCHEMA_NAME");
                    if (StringUtil.isNotBlank(dbName) && StringUtil.isNotBlank(schemaName)
                            && !StringUtil.equalsIgnoreCase(schemaName, dbName)) {
                        continue;
                    }
                    String name = this.optionalString(resultSet, "NAME");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(param.getSequenceName())
                            && !StringUtil.equalsIgnoreCase(name, param.getSequenceName())) {
                        continue;
                    }
                    PolardbxSequence sequence = new PolardbxSequence();
                    sequence.setDbName(StringUtil.isNotBlank(schemaName) ? schemaName : dbName);
                    sequence.setSchema(StringUtil.isNotBlank(schemaName) ? schemaName : dbName);
                    sequence.setName(name);
                    sequence.setSequenceType(this.optionalString(resultSet, "TYPE"));
                    BigInteger startWith = this.optionalBigInteger(resultSet, "START_WITH");
                    if (startWith != null) {
                        sequence.setStartWith(startWith);
                    }
                    BigInteger incrementBy = this.optionalBigInteger(resultSet, "INCREMENT_BY");
                    if (incrementBy != null) {
                        sequence.setIncrementBy(incrementBy);
                    }
                    BigInteger maxVal = this.optionalBigInteger(resultSet, "MAX_VALUE");
                    if (maxVal != null) {
                        sequence.setMaxVal(maxVal);
                    }
                    sequence.setCycle(this.parseBooleanFlag(this.optionalString(resultSet, "CYCLE")));
                    // PolarDB-X 序列不支持 ORDER
                    sequence.setOrder(false);
                    // 定义重建优先使用 START_WITH；VALUE 是最近分配值，需在生成定义后再回填给表单。
                    sequence.setCreateDefinition(this.buildCreateSequenceSql(sequence));
                    BigInteger currentVal = this.optionalBigInteger(resultSet, "VALUE");
                    if (currentVal != null) {
                        sequence.setCurrentVal(currentVal);
                    }
                    list.add(sequence);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return (List<T>) (List<?>) list;
    }

    /**
     * 读取可空字符串列，列不存在或值为 N/A 时返回 null。
     */
    private String optionalString(ResultSet resultSet, String column) {
        try {
            String value = resultSet.getString(column);
            if (StringUtil.isBlank(value) || "N/A".equalsIgnoreCase(value.trim())) {
                return null;
            }
            return value.trim();
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 读取可空整数列，列不存在或值为 N/A 时返回 null。
     */
    private BigInteger optionalBigInteger(ResultSet resultSet, String column) {
        String value = this.optionalString(resultSet, column);
        if (StringUtil.isBlank(value)) {
            return null;
        }
        try {
            return new BigInteger(value);
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 解析 SHOW SEQUENCES 中的布尔标记（Y/N、1/0、TRUE/FALSE）。
     */
    private boolean parseBooleanFlag(String value) {
        if (StringUtil.isBlank(value)) {
            return false;
        }
        String flag = value.trim();
        if ("Y".equalsIgnoreCase(flag) || "YES".equalsIgnoreCase(flag) || "TRUE".equalsIgnoreCase(flag)) {
            return true;
        }
        try {
            return new BigInteger(flag).compareTo(BigInteger.ZERO) != 0;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 根据序列属性构造建序列语句，供 SHOW CREATE SEQUENCE 的等价展示使用。
     */
    private String buildCreateSequenceSql(DBSequence sequence) {
        if (sequence == null) {
            return null;
        }
        String dbName = this.scopeOf(sequence.getDbName(), sequence.getSchema());
        sequence.setDbName(dbName);
        sequence.setSchema(dbName);
        DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(dbName, dbName);
        param.setSequence(sequence);
        return DBSequenceCreateSqlGenerator.generateSqlSingle(param, PolardbxSequenceCreateSqlGenerator.class);
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        DBSequence sequence = param.getSequence() instanceof DBSequence item ? item : null;
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        String dbName = this.scopeOf(param.getDbName(), param.getSchema());
        if (StringUtil.isNotBlank(dbName)) {
            sequence.setDbName(dbName);
            sequence.setSchema(dbName);
        }
        String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, PolardbxSequenceCreateSqlGenerator.class);
        this.executeSequenceSql(dbName, sql);
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        DBSequence sequence = param.getSequence() instanceof DBSequence item ? item : null;
        if (sequence == null) {
            return;
        }
        String dbName = this.scopeOf(param.getDbName(), param.getSchema());
        if (StringUtil.isNotBlank(dbName)) {
            sequence.setDbName(dbName);
            sequence.setSchema(dbName);
        }
        List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, PolardbxSequenceAlertSqlGenerator.class);
        for (String sql : sqlList) {
            this.executeSequenceSql(dbName, sql);
        }
    }

    @Override
    public void renameSequence(DBRenameParam entry) {
        String dbName = this.scopeOf(entry.getDbName(), entry.getSchema());
        String oldName = entry.getName();
        String newName = entry.getNewName();
        DBSequence source = this.selectSequence(new DBSequenceSelectParam(entry.getDbName(), entry.getSchema(), oldName));
        if (source == null) {
            throw new ShellException("Sequence does not exist: " + oldName);
        }
        if (StringUtil.isNotBlank(newName)) {
            source.setName(newName);
        }
        source.setSchema(dbName);
        source.setDbName(dbName);
        DBSequenceCreateParam<DBSequence> createParam = new DBSequenceCreateParam<>(entry.getDbName(), entry.getSchema());
        createParam.setSequence(source);
        this.createSequence(createParam);
        // PolarDB-X 不支持 ALTER SEQUENCE ... RENAME TO，按「新建目标序列 + 删除旧序列」实现
        PolardbxSequence oldSequence = new PolardbxSequence();
        oldSequence.setDbName(dbName);
        oldSequence.setSchema(dbName);
        oldSequence.setName(oldName);
        try {
            this.dropSequence(oldSequence);
        } catch (SQLException ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneSequence(DBCloneParam entry) {
        String dbName = this.scopeOf(entry.getDbName(), entry.getSchema());
        String sourceName = entry.getName();
        String targetName = entry.getNewName();
        DBSequence source = this.selectSequence(new DBSequenceSelectParam(entry.getDbName(), entry.getSchema(), sourceName));
        if (source == null) {
            throw new ShellException("Sequence does not exist: " + sourceName);
        }
        source.setName(targetName);
        source.setSchema(dbName);
        source.setDbName(dbName);
        DBSequenceCreateParam<DBSequence> createParam = new DBSequenceCreateParam<>(entry.getDbName(), entry.getSchema());
        createParam.setSequence(source);
        this.createSequence(createParam);
    }

    @Override
    public void dropSequence(DBSequence sequence) throws SQLException {
        String dbName = this.scopeOf(sequence.getDbName(), sequence.getSchema());
        String name = sequence.getName();
        // PolarDB-X 2.4.2 的 DROP SEQUENCE 行为（容器内实测 A/B 对照）：
        // 1. `DROP SEQUENCE `db`.`name`` 与 `DROP SEQUENCE `name`` 都不报错，但序列不会被删除；
        //    只有 USE 目标库后使用裸标识符 `DROP SEQUENCE name` 才真正生效；
        // 2. 删除不存在的序列同样返回成功，且不支持 IF EXISTS（语法错误）。
        // 因此必须显式切库、用裸名删除，并在删除后回查确认，
        // 否则界面会“成功移除节点、刷新后又从 SHOW SEQUENCES 查回”。
        try (Statement statement = this.connection(dbName, null).createStatement()) {
            if (StringUtil.isNotBlank(dbName)) {
                statement.execute("USE " + DBUtil.wrap(dbName, DBDialect.POLARDBX));
            }
            statement.executeUpdate(buildDropSequenceSql(name));
        } catch (SQLException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        if (this.sequenceStillExists(dbName, name)) {
            throw new ShellException("Sequence deletion did not take effect: " + name
                    + " (PolarDB-X returned no error but the sequence still exists; verify the current database and retry)");
        }
    }

    /**
     * 删除后回查序列是否仍存在。
     * <p>
     * PolarDB-X 的 DROP SEQUENCE 对限定名/未命中对象均静默成功，不能只凭更新计数判断，
     * 这里通过 {@code SHOW SEQUENCES} 显式确认。回查本身异常时不阻断主流程（删除已执行）。
     *
     * @param dbName 数据库名
     * @param name   序列名
     * @return 仍存在返回 true
     */
    private boolean sequenceStillExists(String dbName, String name) {
        try {
            DBSequenceSelectParam param = new DBSequenceSelectParam(dbName, dbName, name);
            List<? extends DBSequence> sequences = this.selectSequences(param);
            return sequences != null && sequences.stream()
                    .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name));
        } catch (Exception ex) {
            JulLog.warn("verify sequence dropped failed: {}", name, ex);
            return false;
        }
    }

    /**
     * 构造删除序列 SQL。
     * <p>
     * PolarDB-X 2.4.2 的 {@code DROP SEQUENCE} 名称解析存在缺陷：引号标识符
     * （{@code `name`}）与库限定名（{@code `db`.`name`}）均返回成功但不实际删除，
     * 因此常规标识符必须使用裸名，由调用方先 {@code USE} 到目标库保证作用域。
     * 仅对含特殊字符、无法作为裸标识符的名称回退到引号形式（该形式可能仍不生效，
     * 由 {@link #sequenceStillExists} 删除后回查抛出明确异常）。
     *
     * @param sequenceName 序列名
     * @return DROP SEQUENCE 语句
     */
    static String buildDropSequenceSql(String sequenceName) {
        if (isBareDropSafeName(sequenceName)) {
            return "DROP SEQUENCE " + sequenceName;
        }
        return "DROP SEQUENCE " + DBUtil.wrap(sequenceName, DBDialect.POLARDBX);
    }

    /**
     * 是否可作为 DROP SEQUENCE 的裸标识符。
     * <p>
     * 仅允许字母/下划线开头，其余为字母、数字、下划线、{@code $}，避免裸名产生语法歧义。
     *
     * @param name 序列名
     * @return true 表示可直接拼接裸名
     */
    static boolean isBareDropSafeName(String name) {
        return StringUtil.isNotBlank(name) && name.matches("[A-Za-z_][A-Za-z0-9_$]*");
    }

    @Override
    public void restartSequence(DBSequenceRestartParam param) {
        String dbName = this.scopeOf(param.getDbName(), param.getSchema());
        if (param.getNextValue() == null || StringUtil.isBlank(param.getSequenceName())) {
            return;
        }
        String sql = "ALTER SEQUENCE " + DBUtil.wrap(dbName, param.getSequenceName(), this.getDialect())
                + " START WITH " + param.getNextValue();
        this.executeSequenceSql(dbName, sql);
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        if (sequence == null) {
            return null;
        }
        return this.buildCreateSequenceSql(sequence);
    }

    /**
     * 执行序列 DDL，使用当前库作用域连接。
     */
    private void executeSequenceSql(String dbName, String sql) {
        if (StringUtil.isBlank(sql)) {
            return;
        }
        this.printSql(sql);
        try (Statement statement = this.connection(dbName, null).createStatement()) {
            statement.executeUpdate(sql);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 例程（函数/过程） =====

    /**
     * PolarDB-X 的自定义函数是实例级的，统一存放在 mysql 库中，元数据里的名称为 mysql.函数名。
     * 这里去掉该前缀，得到界面上展示和 SQL 中使用的函数名。
     */
    private String normalizePolardbxFunctionName(String functionName) {
        if (StringUtil.isBlank(functionName)) {
            return functionName;
        }
        String name = functionName.trim();
        if (name.length() > 6 && name.regionMatches(true, 0, "mysql.", 0, 6)) {
            return name.substring(6);
        }
        return name;
    }

    /**
     * 将 PolarDB-X SHOW CREATE FUNCTION 返回的 CREATE FUNCTION mysql.函数名 改写为当前库的限定名，
     * 便于界面展示以及克隆/重命名时替换函数名。
     */
    private String normalizePolardbxFunctionDdl(String ddl, String dbName, String functionName) {
        if (StringUtil.isBlank(ddl) || StringUtil.isBlank(functionName)) {
            return ddl;
        }
        String name = this.normalizePolardbxFunctionName(functionName);
        String target = StringUtil.isNotBlank(dbName)
                ? DBUtil.wrap(dbName, name, this.getDialect())
                : DBUtil.wrap(name, this.getDialect());
        Pattern pattern = Pattern.compile("(?i)(CREATE\\s+FUNCTION\\s+)(?:`?mysql`?\\s*\\.\\s*)?`?" + Pattern.quote(name) + "`?");
        Matcher matcher = pattern.matcher(ddl);
        if (matcher.find()) {
            return ddl.substring(0, matcher.start()) + matcher.group(1) + target + ddl.substring(matcher.end());
        }
        return ddl;
    }

    @Override
    public PolardbxFunction selectFunction(DBFunctionSelectParam entry) {
        String dbName = entry.getDbName();
        boolean polardbx = this.isPolardbxServer();
        String functionName = polardbx ? this.normalizePolardbxFunctionName(entry.getFunctionName()) : entry.getFunctionName();
        try {
            String sql;
            if (polardbx) {
                sql = """
                        SELECT
                            `SECURITY_TYPE`,
                            `IS_DETERMINISTIC`,
                            `SQL_DATA_ACCESS`,
                            `ROUTINE_DEFINITION`,
                            `ROUTINE_COMMENT`
                        FROM
                            `INFORMATION_SCHEMA`.`ROUTINES`
                        WHERE
                            `ROUTINE_TYPE` = 'FUNCTION'
                        AND
                            (`ROUTINE_NAME` = ? OR `ROUTINE_NAME` = ?)
                        """;
            } else {
                sql = """
                        SELECT
                            `SECURITY_TYPE`,
                            `IS_DETERMINISTIC`,
                            `SQL_DATA_ACCESS`,
                            `ROUTINE_DEFINITION`,
                            `ROUTINE_COMMENT`
                        FROM
                            `INFORMATION_SCHEMA`.`ROUTINES`
                        WHERE
                            `ROUTINE_SCHEMA` = ?
                        AND
                            `ROUTINE_NAME` = ?
                        AND
                            `ROUTINE_TYPE` = 'FUNCTION'
                        """;
            }
            this.printSql(sql);
            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql);
            if (polardbx) {
                statement.setString(1, functionName);
                statement.setString(2, "mysql." + functionName);
            } else {
                statement.setString(1, dbName);
                statement.setString(2, functionName);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            PolardbxFunction function = new PolardbxFunction();
            function.setDbName(dbName);
            function.setName(functionName);
            // 遍历结果集
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                String isDeterministic = resultSet.getString("IS_DETERMINISTIC");
                if (entry.isFull()) {
                    List<PolardbxRoutineParam> params = (List<PolardbxRoutineParam>) this.listFunctionParam(new DBRoutineParamSelectParam(dbName, null, functionName, "FUNCTION"));
                    function.setParams(params);
                    String createDefinition = this.showCreateFunction(this.function(dbName, null, functionName));
                    function.setCreateDefinition(createDefinition);
                }
                function.setDbName(dbName);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setComment(resultSet.getString("ROUTINE_COMMENT"));
                function.setCharacteristic(ShellRoutineCharacteristicUtil.fromMetadata(sqlDataAccess, isDeterministic));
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
            throw new ShellException(ex);
        }
    }

    @Override
    public List<PolardbxFunction> selectFunctions(DBFunctionSelectParam entry) {
        String dbName = entry.getDbName();
        boolean polardbx = this.isPolardbxServer();
        String functionName = polardbx ? this.normalizePolardbxFunctionName(entry.getFunctionName()) : entry.getFunctionName();
        try {
            List<PolardbxFunction> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder();
            sql.append("""
                    SELECT
                        `ROUTINE_NAME`,
                        `SECURITY_TYPE`,
                        `IS_DETERMINISTIC`,
                        `SQL_DATA_ACCESS`,
                        `ROUTINE_DEFINITION`,
                        `ROUTINE_COMMENT`
                    FROM
                        `INFORMATION_SCHEMA`.`ROUTINES`
                    WHERE
                    """);
            if (polardbx) {
                // PolarDB-X 自定义函数为实例级，存放在 mysql 库，名称形如 mysql.函数名
                sql.append(" `ROUTINE_TYPE` = 'FUNCTION'");
            } else {
                sql.append(" `ROUTINE_SCHEMA` = ? AND `ROUTINE_TYPE` = 'FUNCTION'");
            }
            // 函数名按参数可选收窄
            if (StringUtil.isNotBlank(functionName)) {
                if (polardbx) {
                    sql.append(" AND (`ROUTINE_NAME` = ? OR `ROUTINE_NAME` = ?)");
                } else {
                    sql.append(" AND `ROUTINE_NAME` = ?");
                }
            }
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql.toString());
            int paramIndex = 1;
            if (!polardbx) {
                statement.setString(paramIndex++, dbName);
            }
            if (StringUtil.isNotBlank(functionName)) {
                statement.setString(paramIndex++, functionName);
                if (polardbx) {
                    statement.setString(paramIndex++, "mysql." + functionName);
                }
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                PolardbxFunction function = new PolardbxFunction();
                String rawName = resultSet.getString("ROUTINE_NAME");
                String name = polardbx ? this.normalizePolardbxFunctionName(rawName) : rawName;
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                String isDeterministic = resultSet.getString("IS_DETERMINISTIC");
                if (entry.isFull()) {
                    List<PolardbxRoutineParam> params = (List<PolardbxRoutineParam>) this.listFunctionParam(new DBRoutineParamSelectParam(dbName, null, name, "FUNCTION"));
                    function.setParams(params);
                    String createDefinition = this.showCreateFunction(this.function(dbName, null, name));
                    function.setCreateDefinition(createDefinition);
                }
                function.setName(name);
                function.setDbName(dbName);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setComment(resultSet.getString("ROUTINE_COMMENT"));
                function.setCharacteristic(ShellRoutineCharacteristicUtil.fromMetadata(sqlDataAccess, isDeterministic));
                list.add(function);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public PolardbxProcedure selectProcedure(DBProcedureSelectParam param) {
        try {
            String dbName = param.getDbName();
            String procedureName = param.getProcedureName();
            String sql = """
                    SELECT
                        `SECURITY_TYPE`,
                        `IS_DETERMINISTIC`,
                        `SQL_DATA_ACCESS`,
                        `ROUTINE_DEFINITION`,
                        `ROUTINE_COMMENT`
                    FROM
                        `INFORMATION_SCHEMA`.`ROUTINES`
                    WHERE
                        `ROUTINE_SCHEMA` = ?
                    AND
                        `ROUTINE_NAME` = ?
                    AND
                        `ROUTINE_TYPE` = 'PROCEDURE'
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql);
            statement.setString(1, dbName);
            statement.setString(2, procedureName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            PolardbxProcedure procedure = new PolardbxProcedure();
            procedure.setDbName(dbName);
            procedure.setName(procedureName);
            // 遍历结果集
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                String isDeterministic = resultSet.getString("IS_DETERMINISTIC");
                procedure.setDbName(dbName);
                if (param.isFull()) {
                    List<PolardbxRoutineParam> params = (List<PolardbxRoutineParam>) this.listProcedureParam(new DBRoutineParamSelectParam(dbName, null, procedureName, "PROCEDURE"));
                    procedure.setParams(params);
                    String createDefinition = this.showCreateProcedure(this.procedure(dbName, null, procedureName));
                    procedure.setCreateDefinition(createDefinition);
                }
                procedure.setDefinition(definition);
                procedure.setSecurityType(securityType);
                procedure.setComment(resultSet.getString("ROUTINE_COMMENT"));
                procedure.setCharacteristic(ShellRoutineCharacteristicUtil.fromMetadata(sqlDataAccess, isDeterministic));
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
    public List<PolardbxProcedure> selectProcedures(DBProcedureSelectParam param) {
        try {
            String dbName = param.getDbName();
            String procedureName = param.getProcedureName();
            List<PolardbxProcedure> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        `ROUTINE_NAME`,
                        `SECURITY_TYPE`,
                        `IS_DETERMINISTIC`,
                        `SQL_DATA_ACCESS`,
                        `ROUTINE_DEFINITION`,
                        `ROUTINE_COMMENT`
                    FROM
                        `INFORMATION_SCHEMA`.`ROUTINES`
                    WHERE
                        `ROUTINE_SCHEMA` = ?
                    AND
                        `ROUTINE_TYPE` = 'PROCEDURE'
                    """);
            // 过程名按参数可选收窄
            if (StringUtil.isNotBlank(procedureName)) {
                sql.append(" AND `ROUTINE_NAME` = ?");
            }
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql.toString());
            statement.setString(1, dbName);
            if (StringUtil.isNotBlank(procedureName)) {
                statement.setString(2, procedureName);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                PolardbxProcedure procedure = new PolardbxProcedure();
                String name = resultSet.getString("ROUTINE_NAME");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                String isDeterministic = resultSet.getString("IS_DETERMINISTIC");
                if (param.isFull()) {
                    List<PolardbxRoutineParam> params = (List<PolardbxRoutineParam>) this.listProcedureParam(new DBRoutineParamSelectParam(dbName, null, name, "PROCEDURE"));
                    procedure.setParams(params);
                    String createDefinition = this.showCreateProcedure(this.procedure(dbName, null, name));
                    procedure.setCreateDefinition(createDefinition);
                }
                procedure.setName(name);
                procedure.setDbName(dbName);
                procedure.setDefinition(definition);
                procedure.setSecurityType(securityType);
                procedure.setComment(resultSet.getString("ROUTINE_COMMENT"));
                procedure.setCharacteristic(ShellRoutineCharacteristicUtil.fromMetadata(sqlDataAccess, isDeterministic));
                list.add(procedure);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<PolardbxRoutineParam> listRoutineParam(DBRoutineParamSelectParam entry) throws Exception {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String routineName = entry.getRoutineName();
        String routineType = entry.getRoutineType();
        String dbName = this.scopeOf(database, schema);
        // PolarDB-X 自定义函数存放在 mysql 库，元数据名称带 mysql. 前缀，且参数列表包含序号 0 的返回值行
        boolean polardbxFunction = "FUNCTION".equalsIgnoreCase(routineType) && this.isPolardbxServer();
        String paramSchema = dbName;
        String paramRoutineName = routineName;
        if (polardbxFunction) {
            paramRoutineName = this.normalizePolardbxFunctionName(routineName);
            paramSchema = "mysql";
            paramRoutineName = "mysql." + paramRoutineName;
        }
        try {
            Connection connection = this.connection(database, schema);
            String sql = """
                    SELECT
                    	`DATA_TYPE`,
                    	`COLLATION_NAME`,
                    	`DTD_IDENTIFIER`,
                    	`PARAMETER_MODE`,
                    	`PARAMETER_NAME`,
                    	`CHARACTER_SET_NAME`
                    FROM
                    	INFORMATION_SCHEMA.PARAMETERS
                    WHERE
                    	ROUTINE_TYPE = ?
                    AND
                        SPECIFIC_SCHEMA = ?
                    AND
                        SPECIFIC_NAME = ?
                    """;
            List<PolardbxRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, routineType);
            statement.setString(2, paramSchema);
            statement.setString(3, paramRoutineName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            boolean functionRoutine = "FUNCTION".equalsIgnoreCase(routineType);
            while (resultSet.next()) {
                String paramName = resultSet.getString("PARAMETER_NAME");
                String paramMode = resultSet.getString("PARAMETER_MODE");
                // 函数序号 0 的返回值行 PARAMETER_NAME/PARAMETER_MODE 均为空：
                // 不能直接丢弃，否则 DBFunction.setParams 无法拆出返回参数，
                // 设计页返回类型不回显，保存时生成的 CREATE FUNCTION 缺少 RETURNS，
                // PolarDB-X 会报 PXC-4500 ERR_PARSER（expect RETURNS）。
                // 存储过程没有返回值行，空名行仍按非法入参跳过。
                if (StringUtil.isBlank(paramName) && !functionRoutine) {
                    continue;
                }
                PolardbxRoutineParam param = buildRoutineParam(paramName, paramMode,
                        resultSet.getString("DTD_IDENTIFIER"),
                        resultSet.getString("DATA_TYPE"),
                        resultSet.getString("CHARACTER_SET_NAME"),
                        resultSet.getString("COLLATION_NAME"));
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
     * 将 INFORMATION_SCHEMA.PARAMETERS 的一行映射为例程参数。
     * <p>
     * 函数返回值行的名称与模式均为空，类型优先取带长度/精度的 {@code DTD_IDENTIFIER}，
     * 其为空时回退到 {@code DATA_TYPE}，避免解析出空类型。
     *
     * @param name          参数名（返回值行为 null）
     * @param mode          参数模式（返回值行为 null）
     * @param dtdIdentifier 完整类型定义，如 {@code VARCHAR(32)}
     * @param dataType      数据类型名，如 {@code VARCHAR}
     * @param charset       字符集
     * @param collation     排序规则
     * @return 例程参数对象
     */
    static PolardbxRoutineParam buildRoutineParam(String name, String mode, String dtdIdentifier,
                                                 String dataType, String charset, String collation) {
        PolardbxRoutineParam param = new PolardbxRoutineParam();
        param.setName(name);
        param.setMode(mode);
        param.setCollation(collation);
        param.setCharset(charset);
        if (StringUtil.isNotBlank(dtdIdentifier)) {
            param.setDtdIdentifier(dtdIdentifier);
        } else if (StringUtil.isNotBlank(dataType)) {
            param.setType(dataType);
        }
        return param;
    }

    // public PolardbxFunction selectFunction(String dbName, String functionName) {
    //     try {
    //         String sql = """
    //                 SELECT
    //                     `SECURITY_TYPE`,
    //                     `SQL_DATA_ACCESS`,
    //                     `ROUTINE_DEFINITION`
    //                 FROM
    //                     `INFORMATION_SCHEMA`.`ROUTINES`
    //                 WHERE
    //                     `ROUTINE_SCHEMA` = ?
    //                 AND
    //                     `ROUTINE_NAME` = ?
    //                 AND
    //                     `ROUTINE_TYPE` = 'FUNCTION'
    //                 """;
    //         this.printSql(sql);
    //         PreparedStatement statement = this.connection().prepareStatement(sql);
    //         statement.setString(1, dbName);
    //         statement.setString(2, functionName);
    //         // 执行SQL查询并获取结果集
    //         ResultSet resultSet = statement.executeQuery();
    //         // 打印元数据
    //         DBUtil.printMetaData(resultSet);
    //         PolardbxFunction function = new PolardbxFunction();
    //         function.setDbName(dbName);
    //         function.setName(functionName);
    //         // 遍历结果集
    //         while (resultSet.next()) {
    //             String securityType = resultSet.getString("SECURITY_TYPE");
    //             String definition = resultSet.getString("ROUTINE_DEFINITION");
    //             String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
    //             List<PolardbxRoutineParam> params = ShellPolardbxHelper.listFunctionParam(this.connection(), dbName, functionName);
    //             String createDefinition = this.showCreateFunction(dbName, null, functionName);
    //             function.setDbName(dbName);
    //             function.setParams(params);
    //             function.setDefinition(definition);
    //             function.setSecurityType(securityType);
    //             function.setCharacteristic(sqlDataAccess);
    //             function.setCreateDefinition(createDefinition);
    //         }
    //         // 关闭连接和释放资源
    //         IOUtil.close(resultSet);
    //         IOUtil.close(statement);
    //         return function;
    //     } catch (Exception ex) {
    //         ex.printStackTrace();
    //         throw new ShellException(ex);
    //     }
    // }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        try {
            String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, PolardbxFunctionCreateSqlGenerator.class);
            this.printSql(sql);
            Statement statement = this.connection(param.getDbName(), null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        try {
            String sql = DBProcedureCreateSqlGenerator.generateSqlSingle(param, PolardbxProcedureCreateSqlGenerator.class);
            this.printSql(sql);
            Statement statement = this.connection(param.getDbName(), null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        Connection connection = null;
        try {
            connection = this.connection(param.getDbName(), null);
            connection.setAutoCommit(false);
            List<String> list = DBFunctionAlertSqlGenerator.generateSql(param, PolardbxFunctionAlertSqlGenerator.class);
            Statement statement = connection.createStatement();
            for (String sql : list) {
                this.printSql(sql);
                statement.executeUpdate(sql);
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
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        Connection connection = null;
        try {
            connection = this.connection(param.getDbName(), null);
            connection.setAutoCommit(false);
            List<String> list = DBProcedureAlertSqlGenerator.generateSql(param, PolardbxProcedureAlertSqlGenerator.class);
            Statement statement = connection.createStatement();
            for (String sql : list) {
                this.printSql(sql);
                statement.executeUpdate(sql);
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
    public void renameFunction(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldFunctionName = entry.getName();
        String newFunctionName = entry.getNewName();
        String dbName = this.scopeOf(database, schema);
        try {
            this.cloneFunction(new DBRenameParam(dbName, null, oldFunctionName, newFunctionName));
            PolardbxFunction polardbxFunction = new PolardbxFunction();
            polardbxFunction.setDbName(dbName);
            polardbxFunction.setName(oldFunctionName);
            this.dropFunction(polardbxFunction);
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
        String dbName = this.scopeOf(database, schema);
        try {
            this.cloneProcedure(new DBRenameParam(dbName, null, oldProcedureName, newProcedureName));
            PolardbxProcedure polardbxProcedure = new PolardbxProcedure();
            polardbxProcedure.setDbName(dbName);
            polardbxProcedure.setName(oldProcedureName);
            this.dropProcedure(polardbxProcedure);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneFunction(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String newFunctionName = entry.getNewName();
        String functionName = entry.getName();
        String dbName = this.scopeOf(database, schema);
        String sql = this.showCreateFunction(this.function(dbName, null, functionName));
        try {
            sql = sql.replace("FUNCTION " + DBUtil.wrap(functionName, this.getDialect()), "FUNCTION " + DBUtil.wrap(newFunctionName, this.getDialect()));
            sql = sql.replace("FUNCTION " + DBUtil.wrap(dbName, functionName, this.getDialect()), "FUNCTION " + DBUtil.wrap(dbName, newFunctionName, this.getDialect()));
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
    public void cloneProcedure(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String newProcedureName = entry.getNewName();
        String procedureName = entry.getName();
        String dbName = this.scopeOf(database, schema);
        String sql = this.showCreateProcedure(this.procedure(dbName, null, procedureName));
        try {
            sql = sql.replace("PROCEDURE " + DBUtil.wrap(procedureName, this.getDialect()), "PROCEDURE " + DBUtil.wrap(newProcedureName, this.getDialect()));
            sql = sql.replace("PROCEDURE " + DBUtil.wrap(dbName, procedureName, this.getDialect()), "PROCEDURE " + DBUtil.wrap(dbName, newProcedureName, this.getDialect()));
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
    public void dropFunction(DBFunction function) throws Exception {
        String dbName = this.scopeOf(function.getDbName(), function.getSchema());
        try {
            String sql;
            if (this.isPolardbxServer()) {
                // PolarDB-X 自定义函数为实例级，统一存于 mysql 库，必须按 mysql.函数名 删除
                String functionName = this.normalizePolardbxFunctionName(function.getName());
                sql = "DROP FUNCTION IF EXISTS " + DBUtil.wrap("mysql", functionName, this.getDialect());
            } else {
                sql = "DROP FUNCTION IF EXISTS " + DBUtil.wrap(dbName, function.getName(), this.getDialect());
            }
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropProcedure(DBProcedure procedure) throws Exception {
        String dbName = this.scopeOf(procedure.getDbName(), procedure.getSchema());
        try {
            String sql = "DROP PROCEDURE IF EXISTS " + DBUtil.wrap(dbName, procedure.getName(), this.getDialect());
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateFunction(DBFunction function) {
        String database = function.getDbName();
        String schema = function.getSchema();
        String functionName = function.getName();
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE FUNCTION " + DBUtil.wrap(functionName, this.getDialect());
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("Create Function");
            }
            if (this.isPolardbxServer()) {
                createDefinition = this.normalizePolardbxFunctionDdl(createDefinition, dbName, functionName);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return createDefinition;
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
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE PROCEDURE " + DBUtil.wrap(procedureName, this.getDialect());
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("Create Procedure");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return createDefinition;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public int functionSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        // int size = 0;
        // try {
        //     Connection connection = this.connection(dbName, schema);
        //     DatabaseMetaData metaData = connection.getMetaData();
        //     ResultSet resultSet = metaData.getFunctions(dbName, schema, "%");
        //     DBUtil.printMetaData(resultSet);
        //     if (resultSet.next()) {
        //         if (ShellPolardbxUtil.checkFunctionType(resultSet, dbName)) {
        //             size++;
        //         }
        //     }
        //     IOUtil.close(resultSet);
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     throw new ShellException(ex);
        // }
        // return size;
        int size = 0;
        boolean polardbx = this.isPolardbxServer();
        try {
            Connection connection = this.connection(database, schema);
            String sql;
            if (polardbx) {
                // PolarDB-X 自定义函数为实例级，元数据在 mysql 库中
                sql = """
                        SELECT
                            COUNT(*)
                        FROM
                            information_schema.ROUTINES
                        WHERE
                            ROUTINE_TYPE = 'FUNCTION';
                        """;
            } else {
                sql = """
                        SELECT
                            COUNT(*)
                        FROM
                            information_schema.ROUTINES
                        WHERE
                            ROUTINE_SCHEMA = ?
                        AND
                            ROUTINE_TYPE = 'FUNCTION';
                        """;
            }
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            if (!polardbx) {
                statement.setString(1, dbName);
            }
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

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 执行SQL语句
    //     *
    //     * @param dbName 数据库名称
    //     * @param sql    SQL语句
    //     * @return 执行结果
    //     */
    //    public DBQueryResults<ShellPolardbxExecuteResult> executeSql(String dbName, String sql) {
    //        return this.executeSql(dbName, null, sql);
    //    }

    //    /**
    //     * 执行SQL语句
    //     *
    //     * @param sql SQL语句
    //     * @return 执行结果
    //     */
    //    public DBQueryResults<ShellPolardbxExecuteResult> executeSql(String sql) {
    //        return this.executeSql(null, sql);
    //    }

    @Override
    public int procedureSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        // int size = 0;
        // try {
        //     Connection connection = this.connection(dbName, schema);
        //     DatabaseMetaData metaData = connection.getMetaData();
        //     ResultSet resultSet = metaData.getProcedures(dbName, schema, "%");
        //     DBUtil.printMetaData(resultSet);
        //     while (resultSet.next()) {
        //         if (ShellPolardbxUtil.checkProcedureType(resultSet, dbName)) {
        //             size++;
        //         }
        //     }
        //     IOUtil.close(resultSet);
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     throw new ShellException(ex);
        // }
        // return size;
        int size = 0;
        try {
            Connection connection = this.connection(database, schema);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        information_schema.ROUTINES
                    WHERE
                        ROUTINE_SCHEMA = ?
                    AND
                        ROUTINE_TYPE = 'PROCEDURE';
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, dbName);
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

    // ===== 记录 =====

    @Override
    public PolardbxRecord selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> param =
                (DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey>) p;
        try {

            String dbName = param.getDbName();
            String tableName = param.getTableName();
            Connection connection = this.connection(dbName, null);
            PolardbxRecordPrimaryKey primaryKey = (PolardbxRecordPrimaryKey) param.getPrimaryKey();
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(dbName, tableName, this.getDialect()))
                    .append(" WHERE ")
                    .append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect()))
                    .append(" = ?");
            String sql = builder.toString();
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setObject(1, primaryKey.data());
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            DBColumns<PolardbxColumn> columns = ShellPolardbxHelper.parseColumns(resultSet);
            PolardbxRecord record = new PolardbxRecord(columns);
            while (resultSet.next()) {
                for (PolardbxColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellPolardbxHelper.getGeometryString(connection, data);
                    }
                    data = ShellPolardbxDataUtil.valueStandardization(column, data);
                    record.putValue(column, data);
                }
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return record;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> param = (DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey>) p;
        long count = 0;
        try {
            Connection connection = this.connection(param.getDbName(), null);
            StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ");
            builder.append(DBUtil.wrap(param.getDbName(), param.getTableName(), this.getDialect()));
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
    public List<PolardbxRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> param = (DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey>) p;
        try {
            Connection connection = this.connection(param.getDbName(), null);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(param.getDbName(), param.getTableName(), this.getDialect()));
            String filterCondition = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            if (param.hasPageControl()) {
                builder.append(" LIMIT ")
                        .append(param.getStart())
                        .append(",")
                        .append(param.getLimit());
            }
            String sql = builder.toString();
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            List<PolardbxRecord> records = new ArrayList<>();
            List<PolardbxColumn> columns;
            if (param.getColumns() != null) {
                columns = param.getColumns();
            } else {
                columns = ShellPolardbxHelper.parseColumns(resultSet);
            }
            while (resultSet.next()) {
                PolardbxRecord record = new PolardbxRecord(columns, param.isReadonly());
                for (PolardbxColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellPolardbxHelper.getGeometryString(connection, data);
                    }
                    data = ShellPolardbxDataUtil.valueStandardization(column, data);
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
    public long insertRecord(DBRecordInsertParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordInsertParam<?> param = (DBRecordInsertParam<?>) p;
        if (param == null || param.getRecord() == null) {
            return 0;
        }
        try {
            StringBuilder builder = new StringBuilder();
            builder.append("INSERT INTO ")
                    .append(DBUtil.wrap(param.getDbName(), param.getTableName(), this.getDialect()))
                    .append("(");
            List<String> columnNames = new ArrayList<>(param.getRecord().columns());
            for (String column : columnNames) {
                builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
            }
            StringUtil.deleteLast(builder);
            builder.append(")");
            builder.append(" VALUES(");
            for (String column : columnNames) {
                if (param.getRecord().isTypeGeometry(column)) {
                    builder.append("ST_GeomFromText(?),");
                } else {
                    builder.append("?,");
                }
            }
            StringUtil.deleteLast(builder);
            builder.append(")");
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(param.getDbName(), null);
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            int index = 1;
            for (String colName : columnNames) {
                DBUtil.setVal(statement, valueForBinding(param.getRecord(), colName), index++);
            }
            int count = statement.executeUpdate();
            PolardbxRecordPrimaryKey primaryKey = (PolardbxRecordPrimaryKey) param.getPrimaryKey();
            // 处理自动递增值
            if (primaryKey != null && primaryKey.shouldReturnData()) {
                Long newId = this.getGeneratedKeys(statement);
                primaryKey.setReturnData(newId);
            }
            IOUtil.close(statement);
            return count;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordUpdateParam<?> param = (DBRecordUpdateParam<?>) p;
        try {
            int updateCount;
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            DBRecordData recordData = param.getUpdateRecord();
            List<String> updateColumns = new ArrayList<>(recordData.columns());
            StringBuilder builder = new StringBuilder();
            builder.append("UPDATE ")
                    .append(DBUtil.wrap(dbName, tableName, this.getDialect()))
                    .append(" SET ");
            for (String column : updateColumns) {
                if (recordData.isTypeGeometry(column)) {
                    builder.append(DBUtil.wrap(column, this.getDialect())).append(" = ST_GeomFromText(?),");
                } else {
                    builder.append(DBUtil.wrap(column, this.getDialect())).append(" = ?,");
                }
            }
            builder.deleteCharAt(builder.length() - 1);
            builder.append(" WHERE ");
            Connection connection = this.connection(dbName, null);
            if (param.getPrimaryKey() == null) {
                DBRecordData originalRecordData = param.getRecord();
                List<String> originalColumns = new ArrayList<>(originalRecordData.columns());
                // 参数
                boolean first = true;
                for (String column : originalColumns) {
                    if (first) {
                        first = false;
                    } else {
                        builder.append(" AND ");
                    }
                    builder.append(DBUtil.wrap(column, this.getDialect())).append(" = ?");
                }
                builder.append(" LIMIT 1");
                int index = 1;
                String sql = builder.toString();
                this.printSql(sql);
                PreparedStatement statement = connection.prepareStatement(sql);
                // 设置值
                for (String colName : updateColumns) {
                    DBUtil.setVal(statement, valueForBinding(recordData, colName), index++);
                }
                // 设置参数
                for (String colName : originalColumns) {
                    DBUtil.setVal(statement, valueForBinding(originalRecordData, colName), index++);
                }
                updateCount = DBUtil.executeUpdate(statement);
                IOUtil.close(statement);
            } else {
                PolardbxRecordPrimaryKey primaryKey = (PolardbxRecordPrimaryKey) param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect())).append(" = ?");
                builder.append(" LIMIT 1");
                String sql = builder.toString();
                this.printSql(sql);
                DBUtil.printData(recordData);
                PreparedStatement statement = connection.prepareStatement(sql);
                int index = 1;
                // 设置值
                for (String colName : updateColumns) {
                    DBUtil.setVal(statement, valueForBinding(recordData, colName), index++);
                }
                // 设置参数
                DBUtil.setVal(statement, primaryKey.originalData(), index);
                updateCount = DBUtil.executeUpdate(statement);
                IOUtil.close(statement);
            }
            return updateCount;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordDeleteParam<?> param = (DBRecordDeleteParam<?>) p;
        try {
            int updateCount;
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            Connection connection = this.connection(dbName, null);
            StringBuilder builder = new StringBuilder();
            builder.append("DELETE FROM ")
                    .append(DBUtil.wrap(dbName, tableName, this.getDialect()))
                    .append(" WHERE ");
            if (param.getPrimaryKey() == null) {
                DBRecordData recordData = param.getRecord();
                boolean first = true;
                for (String colName : recordData.notNullColumns()) {
                    if (first) {
                        first = false;
                    } else {
                        builder.append(" AND ");
                    }
                    builder.append(DBUtil.wrap(colName, this.getDialect()))
                            .append(" = ?");
                }
                builder.append(" LIMIT 1");
                String sql = builder.toString();
                this.printSql(sql);
                PreparedStatement statement = connection.prepareStatement(sql);
                int index = 1;
                // 设置参数
                for (String colName : recordData.notNullColumns()) {
                    DBUtil.setVal(statement, valueForBinding(recordData, colName), index++);
                }
                updateCount = DBUtil.executeUpdate(statement);
            } else {
                PolardbxRecordPrimaryKey primaryKey = (PolardbxRecordPrimaryKey) param.getPrimaryKey();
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

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 简单执行sql
    //     *
    //     * @param dbName 数据库名称
    //     * @param sql    sql
    //     */
    //    public void executeSqlSimple(String dbName, String sql) {
    //        this.executeSqlSimple(dbName, null, sql);
    //    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        String dbName = this.scopeOf(database, schema);
        Connection connection = null;
        int result = 0;
        try {
            connection = newConnection ? this.getConnManager().newConnection(dbName) : this.connection(dbName, null);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                this.printSql(sql);
                statement.addBatch(sql);
            }
            int[] results = statement.executeBatch();
            connection.commit();
            IOUtil.close(statement);
            for (int i : results) {
                result += i;
            }
        } catch (Exception ex) {
            JulLog.warn("sql:\n{}", sqlList);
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
    public ShellPolardbxExecuteResult executeSingleSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        Connection connection = null;
        ShellPolardbxExecuteResult result = new ShellPolardbxExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, this.getDialect());
            String execSql = parser.parseSingleSql();
            connection = this.connection(dbName, null);
            Statement statement = connection.createStatement();
            try {
                long startTime = System.nanoTime();
                boolean isQuery = statement.execute(execSql);
                if (isQuery) {
                    ResultSet resultSet = statement.getResultSet();
                    result.setFullColumn(parser.isFullColumn(execSql));
                    result.parseResult(resultSet, connection, !parser.isSelect(execSql));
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
            JulLog.warn("sql:\n{}", sql);
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
        }
        return result;
    }

    @Override
    public DBQueryResults<ShellPolardbxExecuteResult> executeSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        DBQueryResults<ShellPolardbxExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean autoCommit = true;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, this.getDialect());
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // 查询页按 psql 的自动提交语义逐条执行，避免关闭连接时回滚未提交的 DDL/DML；
            // 用户显式写 COMMIT/ROLLBACK 时仍由数据库按语句执行。
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            for (String execSql : list) {
                ShellPolardbxExecuteResult result = new ShellPolardbxExecuteResult();
                result.setContent(execSql);
                try {
                    long startTime = System.nanoTime();
                    boolean isQuery = statement.execute(execSql);
                    if (isQuery) {
                        ResultSet resultSet = statement.getResultSet();
                        result.setFullColumn(parser.isFullColumn(execSql));
                        result.parseResult(resultSet, connection, !parser.isSelect(execSql));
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
    public DBQueryResults<ShellPolardbxExplainResult> explainSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        DBQueryResults<ShellPolardbxExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, this.getDialect());
            List<String> list = parser.parseSql();
            connection = this.connection(dbName, null);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellPolardbxExplainResult result = new ShellPolardbxExplainResult();
                try {
                    execSql = "EXPLAIN " + execSql.stripLeading();
                    result.setContent(execSql);
                    long startTime = System.nanoTime();
                    ResultSet resultSet = statement.executeQuery(execSql);
                    result.parseResult(resultSet, connection);
                    result.setUsed(System.nanoTime() - startTime);
                    IOUtil.close(resultSet);
                    result.setSuccess(true);
                } catch (SQLException ex) {
                    result.setMsg(ex.toString());
                }
                results.addResult(result);
            }
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.warn("sql:\n{}", sql);
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            results.parseError(ex);
        }
        return results;
    }

    /**
     * unquoteIdentifier
     *
     * @param value 值
     * @return 结果
     */
    private static String unquoteIdentifier(String value) {
        String result = value == null ? "" : value.trim();
        if (result.length() >= 2 && result.startsWith("`") && result.endsWith("`")) {
            result = result.substring(1, result.length() - 1);
        }
        return result.replace("``", "`");
    }

    //    @Override
    //    public boolean isSupportCheckFeature() {
    //        return this.isSupportFeature(DBFeature.CHECK);
    //    }

    //    @Override
    //    public boolean isSupportEventFeature() {
    //        return this.isSupportFeature(DBFeature.EVENT);
    //    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        // 先持有连接引用：回退到 LAST_INSERT_ID() 时会关闭调用方传入的 statement，
        // 关闭后再调用 statement.getConnection() 会触发 "statement closed"。
        Connection connection = statement.getConnection();
        ResultSet rs = statement.getGeneratedKeys();
        Long newId = null;
        if (rs.next()) {
            newId = rs.getLong(1);
        } else {
            IOUtil.close(rs);
            IOUtil.close(statement);
            String sql = "SELECT LAST_INSERT_ID();";
            Statement lastInsertStatement = connection.createStatement();
            ResultSet resultSet = lastInsertStatement.executeQuery(sql);
            try {
                if (resultSet.next()) {
                    newId = resultSet.getLong(1);
                }
            } finally {
                IOUtil.close(resultSet);
                IOUtil.close(lastInsertStatement);
            }
            return newId;
        }
        IOUtil.close(rs);
        return newId;
    }

    /**
     * 表类型集合
     */
    public static final String[] TABLE_TYPES = new String[]{"TABLE", "SYSTEM TABLE", "SYSTEM VIEW", "GLOBAL TEMPORARY", "LOCAL TEMPORARY", "ALIAS", "SYNONYM"};

    /**
     * 视图类型集合
     */
    public static final String[] VIEW_TYPES = new String[]{"VIEW"};

    // 已下线：listRoutineParam(dbName, routineName, routineType)、listFunctionParam(dbName, functionName)、
    // listProcedureParam(dbName, procedureName)。统一使用 DBClient 提供的
    // listRoutineParam/listFunctionParam/listProcedureParam(database, schema, name[, type])。

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.getDialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    // ===== 事件 =====

    @Override
    public DBEvent newEvent() {
        return new PolardbxEvent();
    }

    // ===== 元信息 =====

    @Override
    public String selectClientCharacter() {
        String character = "";
        try {
            Connection conn = this.connection();
            Statement stmt = conn.createStatement();
            ResultSet resultSet = stmt.executeQuery("SHOW VARIABLES LIKE 'character_set_%'");
            while (resultSet.next()) {
                String name = resultSet.getString(1);
                if ("character_set_client".equalsIgnoreCase(name)) {
                    character = resultSet.getString(2);
                    break;
                }
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
        } catch (Exception e) {
            JulLog.error("Exception caught", e);
        }
        return character;
    }

    @Override
    public String selectProduct() {
        if (this.hasProperty("product")) {
            return this.getProperty("product");
        }
        String product = "";
        try {
            Connection conn = this.connection();
            Statement stmt = conn.createStatement();
            ResultSet resultSet = stmt.executeQuery("SELECT @@version_comment AS db_product");
            if (resultSet.next()) {
                product = resultSet.getString(1);
            }
            this.putProperty("product", product);
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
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
            Connection conn = this.connection();
            Statement stmt = conn.createStatement();
            ResultSet resultSet = stmt.executeQuery("SELECT VERSION()");
            if (resultSet.next()) {
                version = resultSet.getString(1);
            }
            this.putProperty("version", version);
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
        } catch (Exception e) {
            JulLog.error("Exception caught", e);
        }
        return version;
    }

    @Override
    public List<String> charsets() {
        if (this.hasProperty("charsets")) {
            return this.getProperty("charsets");
        }
        try {
            List<String> charsets = new ArrayList<>();
            Statement statement = this.connection().createStatement();
            String sql = """
                    SELECT
                        CHARACTER_SET_NAME
                    FROM
                        INFORMATION_SCHEMA.CHARACTER_SETS;
                    """;
            this.printSql(sql);
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                charsets.add(resultSet.getString(1));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            this.putProperty("charsets", charsets);
            return charsets;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 查询指定字符集支持的排序规则列表
     *
     * @param charset 字符集
     * @return 排序规则列表
     */
    public List<String> collation(String charset) {
        try {
            Map<String, List<String>> collations = this.getProperty("collation");
            if (collations == null) {
                collations = new HashMap<>();
                this.putProperty("collation", collations);
            }
            charset = charset.toUpperCase(Locale.ROOT);
            if (collations.containsKey(charset)) {
                return collations.get(charset.toUpperCase(Locale.ROOT));
            }
            String sql = """
                    SELECT
                        COLLATION_NAME
                    FROM
                        INFORMATION_SCHEMA.COLLATIONS
                    WHERE
                        CHARACTER_SET_NAME = ?;
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection().prepareStatement(sql);
            statement.setString(1, charset);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<String> list = new ArrayList<>();
            while (resultSet.next()) {
                list.add(resultSet.getString(1));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            collations.put(charset, list);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 查询数据库的默认排序规则
     *
     * @param dbName 数据库名称
     * @return 排序规则
     */
    public String databaseCollation(String dbName) {
        String collation = this.getProperty("collation_" + dbName);
        if (StringUtil.isNotBlank(collation)) {
            return collation;
        }
        try {
            String sql = """
                    SELECT
                        DEFAULT_COLLATION_NAME
                    FROM
                        information_schema.SCHEMATA
                    WHERE
                        SCHEMA_NAME = ?;
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection().prepareStatement(sql);
            statement.setString(1, dbName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                collation = resultSet.getString(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        } finally {
            this.putProperty("collation_" + dbName, collation);
        }
        return collation;
    }

    /**
     * 查询支持的存储引擎列表
     *
     * @return 存储引擎列表
     */
    public List<String> engines() {
        if (this.hasProperty("engines")) {
            return this.getProperty("engines");
        }
        try {
            List<String> engines = new ArrayList<>();
            String sql = """
                    SELECT
                        ENGINE
                    FROM
                        information_schema.ENGINES
                    WHERE
                        SUPPORT = 'YES'
                    OR
                        SUPPORT = 'DEFAULT'
                    """;
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                engines.add(resultSet.getString(1));
            }
            IOUtil.close(statement);
            this.putProperty("engines", engines);
            return engines;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 特性 =====

    /**
     * 是否为 PolarDB-X（开源版/分布式版）服务端。
     * 这类服务端的版本串形如 5.6.29-PXC-5.4.13-20220526，产品名为 Tddl Server (ALIBABA)，
     * 不完整支持事件、检查约束等 MySQL 8 特性。
     *
     * @return 结果
     */
    public boolean isPolardbxServer() {
        String version = this.selectVersion();
        if (StringUtil.containsIgnoreCase(version, "pxc") || StringUtil.containsIgnoreCase(version, "polardb-x")) {
            return true;
        }
        String product = this.selectProduct();
        return StringUtil.containsIgnoreCase(product, "tddl");
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        try {
            // PolarDB-X 不支持事件与检查约束（会报 ERR_NOT_SUPPORT 或破坏 SHOW CREATE TABLE）
            if (this.isPolardbxServer()) {
                return false;
            }
            if (feature == DBFeature.EVENT) {
                return true;
            }
            // 检查约束
            if (feature == DBFeature.CHECK) {
                String version = this.selectVersion();
                // polardb
                if (StringUtil.containsIgnoreCase(version, "polardb")) {
                    return true;
                }
                // 最低支持版本8.0.16
                String[] arr = version.split("\\.");
                if (Integer.parseInt(arr[0]) < 8) {
                    return false;
                }
                if (Integer.parseInt(arr[0]) > 8) {
                    return true;
                }
                if (Integer.parseInt(arr[0]) == 8 && arr.length >= 2) {
                    return Integer.parseInt(arr[1]) > 0;
                }
                if (Integer.parseInt(arr[0]) == 8 && arr.length >= 3) {
                    return Integer.parseInt(arr[2]) >= 16;
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

    // ===== 事件（MySQL/PolarDB-X 专属实现） =====
    @Override
    public <T extends DBEvent> T selectEvent(DBEventSelectParam param) {
        try {
            String dbName = param.getDbName();
            String eventName = param.getEventName();
            String sql = """
                    SELECT
                        *
                    FROM
                        `INFORMATION_SCHEMA`.`EVENTS`
                    WHERE
                        `EVENT_SCHEMA` = ?
                    AND
                        `EVENT_NAME` = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection(param.getDbName(), param.getSchema()).prepareStatement(sql);
            statement.setString(1, dbName);
            statement.setString(2, eventName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            // 未命中时必须返回 null：预建空对象会让改名/克隆/删除流程误判「事件仍存在」
            if (!resultSet.next()) {
                IOUtil.close(resultSet);
                IOUtil.close(statement);
                return null;
            }
            T event = this.newEventInstance();
            event.setDbName(dbName);
            event.setName(eventName);
            {
                event.setType(resultSet.getString("EVENT_TYPE"));
                event.setStarts(resultSet.getDate("STARTS"));
                event.setEnds(resultSet.getDate("ENDS"));
                event.setExecuteAt(resultSet.getDate("EXECUTE_AT"));
                event.setIntervalValue(resultSet.getInt("INTERVAL_VALUE"));
                event.setIntervalField(resultSet.getString("INTERVAL_FIELD"));
                event.setEventStatus(resultSet.getString("STATUS"));
                event.setOnCompletion(resultSet.getString("ON_COMPLETION"));
                event.setComment(resultSet.getString("EVENT_COMMENT"));
                event.setDefinition(resultSet.getString("EVENT_DEFINITION"));
                if (param.isFull()) {
                    event.setCreateDefinition(this.showCreateEvent(event));
                }
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return event;
        } catch (Exception ex) {
            throw new DBException(ex);
        }
    }

    @Override
    public <T extends DBEvent> List<T> selectEvents(DBEventSelectParam param) {
        List<T> list = new ArrayList<>();
        try {
            String dbName = param.getDbName();
            String sql = """
                    SELECT
                        *
                    FROM
                        `INFORMATION_SCHEMA`.`EVENTS`
                    WHERE
                        `EVENT_SCHEMA` = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection(param.getDbName(), param.getSchema()).prepareStatement(sql);
            statement.setString(1, dbName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                T event = this.newEventInstance();
                event.setDbName(dbName);
                event.setName(resultSet.getString("EVENT_NAME"));
                event.setType(resultSet.getString("EVENT_TYPE"));
                event.setStarts(resultSet.getDate("STARTS"));
                event.setEnds(resultSet.getDate("ENDS"));
                event.setExecuteAt(resultSet.getDate("EXECUTE_AT"));
                event.setIntervalValue(resultSet.getInt("INTERVAL_VALUE"));
                event.setIntervalField(resultSet.getString("INTERVAL_FIELD"));
                event.setEventStatus(resultSet.getString("STATUS"));
                event.setOnCompletion(resultSet.getString("ON_COMPLETION"));
                event.setComment(resultSet.getString("EVENT_COMMENT"));
                event.setDefinition(resultSet.getString("EVENT_DEFINITION"));
                if (param.isFull()) {
                    event.setCreateDefinition(this.showCreateEvent(event));
                }
                list.add(event);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new DBException(ex);
        }
    }

    @Override
    public String showCreateEvent(DBEvent event) {
        if (event == null) {
            return null;
        }
        try {
            String sql = "SHOW CREATE EVENT " + DBUtil.wrap(event.getName(), this.getDialect());
            this.printSql(sql);
            try (Statement statement = this.connection(event.getDbName(), event.getSchema()).createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                if (resultSet.next()) {
                    return resultSet.getString("Create Event");
                }
                return StringUtil.blankToDefault(event.getCreateDefinition(), event.getDefinition());
            }
        } catch (Exception ex) {
            throw new DBException(ex);
        }
    }

    @Override
    public int eventSize(String database, String schema) {
        try {
            String dbName = this.scopeOf(database, schema);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        `INFORMATION_SCHEMA`.`EVENTS`
                    WHERE
                        `EVENT_SCHEMA` = ?
                    """;
            this.printSql(sql);
            try (PreparedStatement statement = this.connection(database, schema).prepareStatement(sql)) {
                statement.setString(1, dbName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    DBUtil.printMetaData(resultSet);
                    return resultSet.next() ? resultSet.getInt(1) : 0;
                }
            }
        } catch (Exception ex) {
            throw new DBException(ex);
        }
    }

    // SQL 生成已移至事件 SQL 生成器；原文按项目约定保留待清理。
    //    @Override
    //    public String eventDefinitionSql(String action, DBEventCreateParam<?> param) {
    //        DBDialect dialect = this.getDialect();
    //        DBEvent event = param.event();
    //        String dbName = param.getDbName() == null ? event.getDbName() : param.getDbName();
    //        StringBuilder sql = new StringBuilder(action);
    //        if (StringUtil.isNotBlank(event.getDefiner())) {
    //            sql.append(" DEFINER = ").append(event.getDefiner());
    //        }
    //        sql.append(" EVENT ").append(DBUtil.wrap(dbName, event.getName(), dialect));
    //        sql.append("\nON SCHEDULE ");
    //        if (event.isOnTimeType()) {
    //            sql.append("AT ").append(event.executeAt(dialect));
    //            sql.append(this.eventIntervalClause(event.getIntervalValue(), event.getIntervalField()));
    //        } else {
    //            sql.append("\nEVERY '").append(event.getIntervalValue()).append("' ").append(event.getIntervalField());
    //            if (event.getStarts() != null) {
    //                sql.append(" STARTS ").append(event.starts(dialect));
    //                sql.append(this.eventIntervalClause(event.getStartIntervalValue(), event.getStartIntervalField()));
    //            }
    //            if (event.getEnds() != null) {
    //                sql.append(" ENDS ").append(event.ends(dialect));
    //                sql.append(this.eventIntervalClause(event.getEndIntervalValue(), event.getEndIntervalField()));
    //            }
    //        }
    //        if (event.getOnCompletion() != null) {
    //            sql.append(" \nON COMPLETION ").append(event.getOnCompletion());
    //        }
    //        String status = this.eventStatusClause(event);
    //        if (status != null) {
    //            sql.append(" \n").append(status);
    //        }
    //        if (event.getComment() != null) {
    //            sql.append(" \nCOMMENT ").append(DBUtil.wrapData(event.getComment(), dialect));
    //        }
    //        if (event.getDefinition() != null) {
    //            sql.append(" \nDO ").append(event.getDefinition());
    //        }
    //        return sql.toString();
    //    }

    // SQL 生成已移至事件 SQL 生成器；原文按项目约定保留待清理。
    //    @Override
    //    public String eventIntervalClause(Integer value, String field) {
    //        if (value == null || value <= 0 || StringUtil.isBlank(field)) {
    //            return "";
    //        }
    //        return " + INTERVAL '" + value + "' " + field;
    //    }

    // SQL 生成已移至事件 SQL 生成器；原文按项目约定保留待清理。
    //    @Override
    //    public String eventStatusClause(DBEvent event) {
    //        String status = event.getEventStatus();
    //        if (StringUtil.isBlank(status)) {
    //            return null;
    //        }
    //        if (StringUtil.equalsIgnoreCase(status, "ENABLED")) {
    //            return "ENABLE";
    //        }
    //        if (StringUtil.equalsIgnoreCase(status, "DISABLED")) {
    //            return "DISABLE";
    //        }
    //        if (StringUtil.containsIgnoreCase(status, "SLAVE")) {
    //            return "DISABLE ON SLAVE";
    //        }
    //        return status.toUpperCase();
    //    }

    // SQL 生成已移至事件 SQL 生成器；原文按项目约定保留待清理。
    //    @Override
    //    public String eventCreateSql(DBEventCreateParam<?> param) {
    //        return this.eventDefinitionSql("CREATE", param);
    //    }

    // SQL 生成已移至事件 SQL 生成器；原文按项目约定保留待清理。
    //    @Override
    //    public String eventAlertSql(DBEventAlertParam<?> param) {
    //        return this.eventDefinitionSql("ALTER", param);
    //    }

    @Override
    public void createEvent(DBEventCreateParam<?> param) {
        this.executeSqlSimple(param.getDbName(), param.getSchema(), DBEventCreateSqlGenerator.generateSqlSingle(param, PolardbxEventCreateSqlGenerator.class));
    }

    @Override
    public void alertEvent(DBEventAlertParam<?> param) {
        this.executeSqlSimple(param.getDbName(), param.getSchema(), DBEventAlertSqlGenerator.generateSqlSingle(param, PolardbxEventAlertSqlGenerator.class));
    }

    @Override
    public void renameEvent(DBRenameParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String oldEventName = param.getName();
        String newEventName = param.getNewName();
        String dbName = this.scopeOf(database, schema);
        String sql = PolardbxEventAlertSqlGenerator.generateRenameSql(dbName, oldEventName, newEventName);
        this.executeSqlSimple(database, schema, sql);
    }

    @Override
    public void cloneEvent(DBCloneParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String eventName = param.getName();
        String newEventName = param.getNewName();
        DBEvent sourceEvent = this.newEventInstance();
        sourceEvent.setDbName(database);
        sourceEvent.setSchema(schema);
        sourceEvent.setName(eventName);
        String createSql = this.showCreateEvent(sourceEvent);
        String dbName = this.scopeOf(database, schema);
        String sql = PolardbxEventCreateSqlGenerator.generateCloneSql(createSql, dbName, eventName, newEventName);
        this.executeSqlSimple(database, schema, sql);
    }

    @Override
    public void dropEvent(DBEvent event) {
        String sql = PolardbxEventAlertSqlGenerator.generateDropSql(event);
        this.executeSqlSimple(event.getDbName(), event.getSchema(), sql);
    }

}