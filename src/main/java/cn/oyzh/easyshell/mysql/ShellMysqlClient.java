package cn.oyzh.easyshell.mysql;

import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBTriggers;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.mysql.check.MysqlCheck;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.easyshell.mysql.event.MysqlEvent;
import cn.oyzh.easyshell.mysql.foreignKey.MysqlForeignKey;
import cn.oyzh.easyshell.mysql.function.MysqlFunction;
import cn.oyzh.easyshell.mysql.generator.event.MysqlEventAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.event.MysqlEventCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.function.MysqlFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.function.MysqlFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.procedure.MysqlProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.procedure.MysqlProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.view.MysqlViewAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.view.MysqlViewCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.index.MysqlIndex;
import cn.oyzh.easyshell.mysql.procedure.MysqlProcedure;
import cn.oyzh.easyshell.mysql.record.MysqlRecord;
import cn.oyzh.easyshell.mysql.record.MysqlRecordFilter;
import cn.oyzh.easyshell.mysql.record.MysqlRecordPrimaryKey;
import cn.oyzh.easyshell.mysql.routine.MysqlRoutineParam;
import cn.oyzh.easyshell.mysql.table.MysqlTable;
import cn.oyzh.easyshell.mysql.trigger.MysqlTrigger;
import cn.oyzh.easyshell.mysql.view.MysqlView;
import cn.oyzh.easyshell.query.mysql.ShellMysqlExecuteResult;
import cn.oyzh.easyshell.query.mysql.ShellMysqlExplainResult;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.easyshell.util.mysql.ShellMysqlDataUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFunction;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBIndexColumn;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBProcedure;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBView;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.ShellColumnSelectParam;
import cn.oyzh.fx.db.param.ShellEventSelectParam;
import cn.oyzh.fx.db.param.ShellFunctionAlertParam;
import cn.oyzh.fx.db.param.ShellFunctionCreateParam;
import cn.oyzh.fx.db.param.ShellFunctionSelectParam;
import cn.oyzh.fx.db.param.ShellIndexSelectParam;
import cn.oyzh.fx.db.param.ShellProcedureAlertParam;
import cn.oyzh.fx.db.param.ShellProcedureCreateParam;
import cn.oyzh.fx.db.param.ShellProcedureSelectParam;
import cn.oyzh.fx.db.param.ShellRecordDeleteParam;
import cn.oyzh.fx.db.param.ShellRecordInsertParam;
import cn.oyzh.fx.db.param.ShellRecordSelectParam;
import cn.oyzh.fx.db.param.ShellRecordUpdateParam;
import cn.oyzh.fx.db.param.ShellSequenceAlertParam;
import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.fx.db.param.ShellTableSelectParam;
import cn.oyzh.fx.db.param.ShellTriggerSelectParam;
import cn.oyzh.fx.db.param.ShellViewAlertParam;
import cn.oyzh.fx.db.param.ShellViewCreateParam;
import cn.oyzh.fx.db.param.ShellViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MySQL数据库客户端封装，提供数据库连接、表/视图/函数/过程/事件/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlClient implements ShellBaseClient, DBClient {

    static {
        // 禁用mysql主动清理线程
        System.setProperty("com.mysql.cj.disableAbandonedConnectionCleanup", "true");
    }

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

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellMysqlConnManager();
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
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    /**
     * 构造MySQL客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellMysqlClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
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
            if (this.getConnManager().connection().isValid(Math.max(1, timeout / 1000))) {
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
            JulLog.warn("Mysql client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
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
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "MYSQL");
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
                throw new RuntimeException("Failed to start MySQL proxy tunnel", ex);
            }
        }
        this.getConnManager().setConfig(connConfig);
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
            ex.printStackTrace();
            JulLog.warn("Mysql client close error.", ex);
        }
    }

    private void closeProxyTunnel() {
        if (this.proxyTunnel != null) {
            this.proxyTunnel.close();
            this.proxyTunnel = null;
        }
    }

    @Override
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.getConnManager().connection();
            if (connection == null) {
                return false;
            }
            return !connection.isClosed() && connection.isValid(Math.max(1, this.getConnManager().getConnectTimeout()));
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return false;
    }

    //    /**
    //     * db是否连接中
    //     *
    //     * @return 结果
    //     */
    //    public boolean isConnecting() {
    //        return this.getState() == ShellConnState.CONNECTING;
    //    }

    public int tableSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        try {
            int size = 0;
            Connection connection = this.connection(database, schema);
            DatabaseMetaData metaData = connection.getMetaData();
            ResultSet resultSet = metaData.getTables(null, dbName, "%", TABLE_TYPES);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                if (ShellMysqlUtil.checkTableType(resultSet, dbName)) {
                    size++;
                }
            }
            IOUtil.close(resultSet);
            return size;
        } catch (Exception ex) {
            ex.printStackTrace();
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

    public int viewSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        try {
            int size = 0;
            Connection connection = this.connection(database, schema);
            DatabaseMetaData metaData = connection.getMetaData();
            ResultSet resultSet = metaData.getTables(null, dbName, "%", VIEW_TYPES);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                if (ShellMysqlUtil.checkViewType(resultSet, dbName)) {
                    size++;
                }
            }
            IOUtil.close(resultSet);
            return size;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 执行SQL语句
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param sql      SQL语句
     * @return 执行结果
     */
    public DBQueryResults<ShellMysqlExecuteResult> executeSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        DBQueryResults<ShellMysqlExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, this.dialect());
            List<String> list = parser.parseSql();
            if (StringUtil.isNotBlank(dbName)) {
                connection = this.connection(database, schema);
            } else {
                connection = this.getConnManager().connection();
            }
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellMysqlExecuteResult result = new ShellMysqlExecuteResult();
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
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            DBUtil.rollback(connection);
            results.parseError(ex);
        }
        return results;
    }

//    /**
//     * 单作用域入口，按方言归属到库或模式。
//     * 执行SQL语句
//     *
//     * @param dbName 数据库名称
//     * @param sql    SQL语句
//     * @return 执行结果
//     */
//    public DBQueryResults<ShellMysqlExecuteResult> executeSql(String dbName, String sql) {
//        return this.executeSql(dbName, null, sql);
//    }


//    /**
//     * 执行SQL语句
//     *
//     * @param sql SQL语句
//     * @return 执行结果
//     */
//    public DBQueryResults<ShellMysqlExecuteResult> executeSql(String sql) {
//        return this.executeSql(null, sql);
//    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList) {
        String dbName = this.scopeOf(database, schema);
        return this.insertBatch(dbName, sqlList, false);
    }

//    public int insertBatch(String dbName, List<String> sqlList) {
//        return this.insertBatch(dbName, null, sqlList);
//    }

    public int procedureSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        // int size = 0;
        // try {
        //     Connection connection = this.connection(dbName, schema);
        //     DatabaseMetaData metaData = connection.getMetaData();
        //     ResultSet resultSet = metaData.getProcedures(dbName, schema, "%");
        //     DBUtil.printMetaData(resultSet);
        //     while (resultSet.next()) {
        //         if (ShellMysqlUtil.checkProcedureType(resultSet, dbName)) {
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return size;
    }

    public int functionSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        // int size = 0;
        // try {
        //     Connection connection = this.connection(dbName, schema);
        //     DatabaseMetaData metaData = connection.getMetaData();
        //     ResultSet resultSet = metaData.getFunctions(dbName, schema, "%");
        //     DBUtil.printMetaData(resultSet);
        //     if (resultSet.next()) {
        //         if (ShellMysqlUtil.checkFunctionType(resultSet, dbName)) {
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
                        ROUTINE_TYPE = 'FUNCTION';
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return size;
    }

    /**
     * 修改函数
     *
     * @param param 参数
     */
    public void alertFunction(ShellFunctionAlertParam<?> param) {
        Connection connection = null;
        try {
            connection = this.connection(param.getDbName(), null);
            connection.setAutoCommit(false);
            List<String> list = MysqlFunctionAlertSqlGenerator.generateSql(param);
            Statement statement = connection.createStatement();
            for (String sql : list) {
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    /**
     * 查询触发器列表
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 结果
     */
    public DBObjects<MysqlTrigger> selectTriggers(String database, String schema, String tableName) {
        String dbName = this.scopeOf(database, schema);
        ShellTriggerSelectParam param = new ShellTriggerSelectParam(dbName, null, null);
        param.setFull(true);
        param.setDbName(dbName);
        param.setTableName(tableName);
        return this.selectTriggers(param);
    }

    //    /**
    //     * 查询触发器列表
    //     *
    //     * @param dbName 数据库名称
    //     * @return 结果
    //     */
    //    public List<MysqlTrigger> selectTriggers(String dbName) {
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
    //            List<MysqlTrigger> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                MysqlTrigger trigger = new MysqlTrigger();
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

    /**
     * 查询触发器列表
     *
     * @param param 参数
     * @return 结果
     */
    public DBObjects<MysqlTrigger> selectTriggers(ShellTriggerSelectParam param) {
        try {
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            String triggerName = param.getTriggerName();
            Connection connection = this.connection(dbName, null);
            // 库为主作用域；表名、触发器名按参数可选收窄。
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
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND EVENT_OBJECT_TABLE = ?");
            }
            if (StringUtil.isNotBlank(triggerName)) {
                sql.append(" AND TRIGGER_NAME = ?");
            }
            this.printSql(sql.toString());
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            int index = 1;
            statement.setString(index++, dbName);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(index++, tableName);
            }
            if (StringUtil.isNotBlank(triggerName)) {
                statement.setString(index, triggerName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBObjects<MysqlTrigger> list = new DBObjects<>();
            while (resultSet.next()) {
                MysqlTrigger trigger = new MysqlTrigger();
                String name = resultSet.getString("TRIGGER_NAME");
                String timing = resultSet.getString("ACTION_TIMING");
                String eventTable = resultSet.getString("EVENT_OBJECT_TABLE");
                String manipulation = resultSet.getString("EVENT_MANIPULATION");
                String actionStatement = resultSet.getString("ACTION_STATEMENT");
                trigger.setName(name);
                trigger.setTableName(eventTable);
                trigger.setDefinition(actionStatement);
                trigger.setPolicy(timing, manipulation);
                if (param.isFull()) {
                    trigger.setCreateDefinition(this.showCreateTrigger(dbName, null, name));
                }
                list.add(trigger);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return list;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version = "";
        try {
            Connection conn = this.getConnManager().connection();
            Statement stmt = conn.createStatement();
            ResultSet resultSet = stmt.executeQuery("SELECT VERSION()");
            if (resultSet.next()) {
                version = resultSet.getString(1);
            }
            this.putProperty("version", version);
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return version;
    }

    @Override
    public String selectProduct() {
        if (this.hasProperty("product")) {
            return this.getProperty("product");
        }
        String product = "";
        try {
            Connection conn = this.getConnManager().connection();
            Statement stmt = conn.createStatement();
            ResultSet resultSet = stmt.executeQuery("SELECT @@version_comment AS db_product");
            if (resultSet.next()) {
                product = resultSet.getString(1);
            }
            this.putProperty("product", product);
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return product;
    }

    /**
     * 删除事件
     *
     * @param dbName 数据库名称
     * @param event  事件
     */
    public void dropEvent(String dbName, MysqlEvent event) {
        try {
            String sql = "DROP EVENT " + DBUtil.wrap(event.getDbName(), event.getName(), this.dialect());
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 创建事件
     *
     * @param dbName 数据库名称
     * @param event  事件
     */
    public void createEvent(String dbName, MysqlEvent event) {
        try {
            String sql = MysqlEventCreateSqlGenerator.generateSql(event);
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 修改事件
     *
     * @param dbName 数据库名称
     * @param event  事件
     */
    public void alertEvent(String dbName, MysqlEvent event) {
        try {
            String sql = MysqlEventAlertSqlGenerator.generateSql(event);
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询事件数量
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 事件数量
     */
    public Integer eventSize(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        int count = 0;
        try {
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        `INFORMATION_SCHEMA`.`EVENTS`
                    WHERE
                        `EVENT_SCHEMA` = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql);
            statement.setString(1, dbName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                count = resultSet.getInt(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return count;
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询事件数量
     *
     * @param dbName 数据库名称
     * @return 事件数量
     */
    public Integer eventSize(String dbName) {
        return this.eventSize(dbName, null);
    }


    /**
     * 查询事件
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param eventName 事件名
     * @return 结果
     */
    public MysqlEvent selectEvent(String database, String schema, String eventName) {
        String dbName = this.scopeOf(database, schema);
        ShellEventSelectParam param = new ShellEventSelectParam(dbName, null, eventName);
        param.setFull(true);
        param.setDbName(dbName);
        param.setEventName(eventName);
        return this.selectEvent(param);
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询事件
     *
     * @param dbName    数据库
     * @param eventName 事件名
     * @return 结果
     */
    public MysqlEvent selectEvent(String dbName, String eventName) {
        return this.selectEvent(dbName, null, eventName);
    }


    /**
     * 查询事件
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param eventName 事件名
     * @return 结果
     */
    public MysqlEvent selectEventSimple(String database, String schema, String eventName) {
        String dbName = this.scopeOf(database, schema);
        ShellEventSelectParam param = new ShellEventSelectParam(dbName, null, eventName);
        param.setFull(false);
        param.setDbName(dbName);
        param.setEventName(eventName);
        return this.selectEvent(param);
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询事件
     *
     * @param dbName    数据库
     * @param eventName 事件名
     * @return 结果
     */
    public MysqlEvent selectEventSimple(String dbName, String eventName) {
        return this.selectEventSimple(dbName, null, eventName);
    }


    /**
     * 查询事件
     *
     * @param param 参数
     * @return 结果
     */
    public MysqlEvent selectEvent(ShellEventSelectParam param) {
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
            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql);
            statement.setString(1, dbName);
            statement.setString(2, eventName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            MysqlEvent event = new MysqlEvent();
            event.setName(eventName);
            event.setDbName(dbName);
            while (resultSet.next()) {
                Date ends = resultSet.getDate("ENDS");
                Date starts = resultSet.getDate("STARTS");
                String status = resultSet.getString("STATUS");
                String type = resultSet.getString("EVENT_TYPE");
                Date executeAt = resultSet.getDate("EXECUTE_AT");
                String comment = resultSet.getString("EVENT_COMMENT");
                int intervalValue = resultSet.getInt("INTERVAL_VALUE");
                String onCompletion = resultSet.getString("ON_COMPLETION");
                String definition = resultSet.getString("EVENT_DEFINITION");
                String intervalField = resultSet.getString("INTERVAL_FIELD");
                if (param.isFull()) {
                    String createDefinition = this.showCreateEvent(dbName, eventName);
                    event.setCreateDefinition(createDefinition);
                }
                event.setType(type);
                event.setEnds(ends);
                event.setStarts(starts);
                event.setComment(comment);
                event.setEventStatus(status);
                event.setDefinition(definition);
                event.setExecuteAt(executeAt);
                event.setOnCompletion(onCompletion);
                event.setIntervalValue(intervalValue);
                event.setIntervalField(intervalField);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return event;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询事件列表
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 结果
     */
    public List<MysqlEvent> selectEvents(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        ShellEventSelectParam param = new ShellEventSelectParam(dbName, null, null);
        param.setFull(true);
        param.setDbName(dbName);
        return this.selectEvents(param);
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询事件列表
     *
     * @param dbName 数据库
     * @return 结果
     */
    public List<MysqlEvent> selectEvents(String dbName) {
        return this.selectEvents(dbName, null);
    }


    /**
     * 查询事件列表
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 结果
     */
    public List<MysqlEvent> selectEventsSimple(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        ShellEventSelectParam param = new ShellEventSelectParam(dbName, null, null);
        param.setFull(false);
        param.setDbName(dbName);
        return this.selectEvents(param);
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询事件列表
     *
     * @param dbName 数据库
     * @return 结果
     */
    public List<MysqlEvent> selectEventsSimple(String dbName) {
        return this.selectEventsSimple(dbName, null);
    }


    /**
     * 查询事件列表
     *
     * @param param 参数
     * @return 结果
     */
    public List<MysqlEvent> selectEvents(ShellEventSelectParam param) {
        List<MysqlEvent> list = new ArrayList<>();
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
            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql);
            statement.setString(1, dbName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                MysqlEvent event = new MysqlEvent();
                Date ends = resultSet.getDate("ENDS");
                Date starts = resultSet.getDate("STARTS");
                String status = resultSet.getString("STATUS");
                String name = resultSet.getString("EVENT_NAME");
                String type = resultSet.getString("EVENT_TYPE");
                Date executeAt = resultSet.getDate("EXECUTE_AT");
                String comment = resultSet.getString("EVENT_COMMENT");
                int intervalValue = resultSet.getInt("INTERVAL_VALUE");
                String onCompletion = resultSet.getString("ON_COMPLETION");
                String definition = resultSet.getString("EVENT_DEFINITION");
                String intervalField = resultSet.getString("INTERVAL_FIELD");
                if (param.isFull()) {
                    String createDefinition = this.showCreateEvent(dbName, name);
                    event.setCreateDefinition(createDefinition);
                }
                event.setName(name);
                event.setType(type);
                event.setEnds(ends);
                event.setStarts(starts);
                event.setDbName(dbName);
                event.setComment(comment);
                event.setEventStatus(status);
                event.setExecuteAt(executeAt);
                event.setDefinition(definition);
                event.setOnCompletion(onCompletion);
                event.setIntervalValue(intervalValue);
                event.setIntervalField(intervalField);
                list.add(event);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        try {
            if (feature == DBFeature.EVENT) {
                return true;
            }
            // 检查约束
            if (feature == DBFeature.CHECK) {
                String version = this.selectVersion();
                // mariadb
                if (StringUtil.containsIgnoreCase(version, "mariadb")) {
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
            ex.printStackTrace();
        }
        return false;
    }

//    @Override
//    public boolean isSupportCheckFeature() {
//        return this.isSupportFeature(DBFeature.CHECK);
//    }
//
//    @Override
//    public boolean isSupportEventFeature() {
//        return this.isSupportFeature(DBFeature.EVENT);
//    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        ResultSet rs = statement.getGeneratedKeys();
        Long newId = null;
        if (rs.next()) {
            newId = rs.getLong(1);
        } else {
            IOUtil.close(statement);
            String sql = "SELECT LAST_INSERT_ID();";
            statement = statement.getConnection().createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            if (resultSet.next()) {
                newId = resultSet.getLong(1);
            }
            IOUtil.close(statement);
            IOUtil.close(resultSet);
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

//    /**
//     * 查询表列表(简要信息)
//     *
//     * @param database 库名称
//     * @param schema   模式名称
//     * @return 表列表
//     */
//    public List<MysqlTable> selectTablesSimple(String database, String schema) {
//        String dbName = this.scopeOf(database, schema);
//        ShellTableSelectParam param = new ShellTableSelectParam(dbName, null);
//        param.setFull(false);
//        param.setDbName(dbName);
//        return this.selectTables(param);
//    }

    /**
     * 查询表列表
     *
     * @param param 参数
     * @return 表列表
     */
    public List<MysqlTable> selectTables(ShellTableSelectParam param) {
        try {
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            List<MysqlTable> tables = new ArrayList<>();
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
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND `TABLE_NAME` = ?");
            }
            this.printSql(sql.toString());
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            statement.setString(1, dbName);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(2, tableName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                MysqlTable table = new MysqlTable();
                String tableEngine = resultSet.getString("ENGINE");
                String name = resultSet.getString("TABLE_NAME");
                String rowFormat = resultSet.getString("ROW_FORMAT");
                Long autoIncrement = resultSet.getLong("AUTO_INCREMENT");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                String tableCollation = resultSet.getString("TABLE_COLLATION");
                if (param.isFull()) {
                    String showCreateTable = this.showCreateTable(dbName, null, name);
                    table.setCreateDefinition(showCreateTable);
                }
                table.setDbName(dbName);
                table.setName(name);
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
            //        if (ShellMysqlUtil.checkTableType(resultSet, dbName)) {
            //            MysqlTable table = new MysqlTable();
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询字段
     *
     * @param param 参数
     * @return 结果
     */
    public List<MysqlColumn> selectColumns(ShellColumnSelectParam param) {
        try {
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            DBColumns<MysqlColumn> columns = new DBColumns<>();
            Connection connection = this.connection(dbName, null);
            String sql = "SHOW FULL COLUMNS FROM " + DBUtil.wrap(dbName, tableName, this.dialect());
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            int position = 0;
            while (resultSet.next()) {
                String key = resultSet.getString("Key");
                String type = resultSet.getString("Type");
                String field = resultSet.getString("Field");
                Object def = resultSet.getObject("Default");
                String extra = resultSet.getString("Extra");
                String nullable = resultSet.getString("Null");
                String comment = resultSet.getString("Comment");
                String collation = resultSet.getString("COLLATION");

                MysqlColumn column = new MysqlColumn();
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
                MysqlColumn column = columns.column(generationResult.getString("COLUMN_NAME"));
                if (column != null && column.isGenerated()) {
                    String expression = generationResult.getString("GENERATION_EXPRESSION");
                    if (StringUtil.isNotBlank(expression)) {
                        column.setGeneratedExpression(
                                ShellMysqlHelper.unescapeGenerationExpression(expression));
                    }
                }
            }
            IOUtil.close(generationResult);
            IOUtil.close(generationStatement);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询记录列表
     *
     * @param param 参数
     * @return 记录列表
     */
    public List<MysqlRecord> selectRecords(ShellRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        ShellRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> param = (ShellRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey>) p;
        try {
            Connection connection = this.connection(param.getDbName(), null);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(param.getDbName(), param.getTableName(), this.dialect()));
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
            List<MysqlRecord> records = new ArrayList<>();
            List<MysqlColumn> columns;
            if (param.getColumns() != null) {
                columns = param.getColumns();
            } else {
                columns = ShellMysqlHelper.parseColumns(resultSet);
            }
            while (resultSet.next()) {
                MysqlRecord record = new MysqlRecord(columns, param.isReadonly());
                for (MysqlColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellMysqlHelper.getGeometryString(connection, data);
                    }
                    data = ShellMysqlDataUtil.valueStandardization(column, data);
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

    /**
     * 查询记录数量
     *
     * @param param 参数
     * @return 记录数量
     */
    public long selectRecordCount(ShellRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        ShellRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> param = (ShellRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey>) p;
        long count = 0;
        try {
            Connection connection = this.connection(param.getDbName(), null);
            StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ");
            builder.append(DBUtil.wrap(param.getDbName(), param.getTableName(), this.dialect()));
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return count;
    }

    /**
     * 插入记录
     *
     * @param param 参数
     * @return 受影响行数
     */
    public long insertRecord(ShellRecordInsertParam<?> p) {
        @SuppressWarnings("unchecked")
        ShellRecordInsertParam<?> param = (ShellRecordInsertParam<?>) p;
        if (param == null || param.getRecord() == null) {
            return 0;
        }
        try {
            StringBuilder builder = new StringBuilder();
            builder.append("INSERT INTO ")
                    .append(DBUtil.wrap(param.getDbName(), param.getTableName(), this.dialect()))
                    .append("(");
            List<String> columnNames = new ArrayList<>(param.getRecord().columns());
            for (String column : columnNames) {
                builder.append(DBUtil.wrap(column, this.dialect())).append(",");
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
            MysqlRecordPrimaryKey primaryKey = (MysqlRecordPrimaryKey) param.getPrimaryKey();
            // 处理自动递增值
            if (primaryKey != null && primaryKey.shouldReturnData()) {
                Long newId = this.getGeneratedKeys(statement);
                primaryKey.setReturnData(newId);
            }
            IOUtil.close(statement);
            return count;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 删除记录
     *
     * @param param 参数
     * @return 受影响行数
     */
    public long deleteRecord(ShellRecordDeleteParam<?> p) {
        @SuppressWarnings("unchecked")
        ShellRecordDeleteParam<?> param = (ShellRecordDeleteParam<?>) p;
        try {
            int updateCount;
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            Connection connection = this.connection(dbName, null);
            StringBuilder builder = new StringBuilder();
            builder.append("DELETE FROM ")
                    .append(DBUtil.wrap(dbName, tableName, this.dialect()))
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
                        builder.append(DBUtil.wrap(colName, this.dialect()))
                                .append(" = ?");
                    } else {
                        builder.append(DBUtil.wrap(colName, this.dialect()))
                                .append(" IS NULL");
                    }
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
                MysqlRecordPrimaryKey primaryKey = (MysqlRecordPrimaryKey) param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.dialect()))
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 更新记录
     *
     * @param param 参数
     * @return 受影响行数
     */
    public long updateRecord(ShellRecordUpdateParam<?> p) {
        @SuppressWarnings("unchecked")
        ShellRecordUpdateParam<?> param = (ShellRecordUpdateParam<?>) p;
        try {
            int updateCount;
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            DBRecordData recordData = param.getUpdateRecord();
            List<String> updateColumns = new ArrayList<>(recordData.columns());
            StringBuilder builder = new StringBuilder();
            builder.append("UPDATE ")
                    .append(DBUtil.wrap(dbName, tableName, this.dialect()))
                    .append(" SET ");
            for (String column : updateColumns) {
                if (recordData.isTypeGeometry(column)) {
                    builder.append(DBUtil.wrap(column, this.dialect())).append(" = ST_GeomFromText(?),");
                } else {
                    builder.append(DBUtil.wrap(column, this.dialect())).append(" = ?,");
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
                    builder.append(DBUtil.wrap(column, this.dialect())).append(" = ?");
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
                MysqlRecordPrimaryKey primaryKey = (MysqlRecordPrimaryKey) param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.dialect())).append(" = ?");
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 获取可直接绑定到 JDBC 参数的值。
     *
     * @param recordData 记录数据
     * @param columnName 字段名称
     * @return JDBC 参数值
     */
    private static Object valueForBinding(DBRecordData recordData, String columnName) {
        var column = recordData.column(columnName);
        if (column instanceof MysqlColumn mysqlColumn) {
            return ShellMysqlDataUtil.valueStandardization(mysqlColumn,
                    recordData.value(columnName));
        }
        return recordData.value(columnName);
    }

    /**
     * 查询表的建表语句
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 建表语句
     */
    public String showCreateTable(String database, String schema, String tableName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE TABLE " + DBUtil.wrap(tableName, this.dialect());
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询视图的建视图语句
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 建视图语句
     */
    public String showCreateView(String database, String schema, String viewName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE VIEW " + DBUtil.wrap(viewName, this.dialect());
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询函数的建函数语句
     *
     * @param database     库名称
     * @param schema       模式名称
     * @param functionName 函数名称
     * @return 建函数语句
     */
    public String showCreateFunction(String database, String schema, String functionName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE FUNCTION " + DBUtil.wrap(functionName, this.dialect());
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("Create Function");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return createDefinition;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询过程的建过程语句
     *
     * @param database      库名称
     * @param schema        模式名称
     * @param procedureName 过程名称
     * @return 建过程语句
     */
    public String showCreateProcedure(String database, String schema, String procedureName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE PROCEDURE " + DBUtil.wrap(procedureName, this.dialect());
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询触发器的建触发器语句
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @return 建触发器语句
     */
    public String showCreateTrigger(String database, String schema, String triggerName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE TRIGGER " + DBUtil.wrap(triggerName, this.dialect());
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询事件的建事件语句
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param eventName 事件名称
     * @return 建事件语句
     */
    public String showCreateEvent(String database, String schema, String eventName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            String sql = "SHOW CREATE EVENT " + DBUtil.wrap(eventName, this.dialect());
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("Create Event");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return createDefinition;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询事件的建事件语句
     *
     * @param dbName    数据库名称
     * @param eventName 事件名称
     * @return 建事件语句
     */
    public String showCreateEvent(String dbName, String eventName) {
        return this.showCreateEvent(dbName, null, eventName);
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
            Statement statement = this.getConnManager().connection().createStatement();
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

    @Override
    public List<MysqlDatabase> selectDatabases() {
        try {
            Statement statement = this.getConnManager().connection().createStatement();
            ResultSet resultSet = statement.executeQuery("SHOW DATABASES");
            List<MysqlDatabase> list = new ArrayList<>();
            while (resultSet.next()) {
                MysqlDatabase databases = new MysqlDatabase();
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
            ex.printStackTrace();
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
            Statement statement = this.getConnManager().connection().createStatement();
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询数据库
     *
     * @param dbName 数据库名称
     * @return 数据库
     */
    public MysqlDatabase database(String dbName) {
        try {
            MysqlDatabase database = new MysqlDatabase();
            database.setName(dbName);
            database.setCharsetAndCollation(this.databaseCollation(dbName));
            return database;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

//    /**
//     * 查询表(简要信息)
//     *
//     * @param database  库名称
//     * @param schema    模式名称
//     * @param tableName 表名称
//     * @return 表
//     */
//    public MysqlTable selectTableSimple(String database, String schema, String tableName) {
//        String dbName = this.scopeOf(database, schema);
//        ShellTableSelectParam param = new ShellTableSelectParam(dbName, null);
//        param.setFull(false);
//        param.setDbName(dbName);
//        param.setTableName(tableName);
//        return this.selectTable(param);
//    }

    /**
     * 查询表
     *
     * @param param 参数
     * @return 表
     */
    public MysqlTable selectTable(ShellTableSelectParam param) {
        try {
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            MysqlTable table = new MysqlTable();
            table.setDbName(dbName);
            table.setName(tableName);
            Connection connection = this.connection(dbName, null);
            //            if (param.isFull()) {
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
            while (resultSet.next()) {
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
            if (param.isFull()) {
                String showCreateTable = this.showCreateTable(dbName, null, tableName);
                table.setCreateDefinition(showCreateTable);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            //            } else {
            //                DatabaseMetaData metaData = connection.getMetaData();
            //                ResultSet resultSet = metaData.getTables(null, null, tableName, TABLE_TYPES);
            //                while (resultSet.next()) {
            //                    if (ShellMysqlUtil.checkTableType(resultSet, dbName)) {
            //                        String remarks = resultSet.getString("REMARKS");
            //                        table.setComment(remarks);
            //                    }
            //                }
            //                IOUtil.close(resultSet);
            //            }
            return table;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    // public MysqlTable selectFullTable(ShellTableSelectParam param) {
    //     try {
    //         String dbName = param.getDbName();
    //         String tableName = param.getTableName();
    //         MysqlTable table = new MysqlTable();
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

    /**
     * 查询视图
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 结果
     */
    public MysqlView selectViewSimple(String database, String schema, String viewName) {
        String dbName = this.scopeOf(database, schema);
        ShellViewSelectParam param = new ShellViewSelectParam(dbName, null, viewName);
        param.setFull(false);
        param.setDbName(dbName);
        param.setViewName(viewName);
        return this.selectView(param);
    }

    /**
     * 查询视图
     *
     * @param param 参数
     * @return 结果
     */
    public MysqlView selectView(ShellViewSelectParam param) {
        try {
            String dbName = param.getDbName();
            String viewName = param.getViewName();
            String sql = """
                    SELECT
                        t.`TABLE_NAME`,
                        t.`TABLE_COMMENT`,
                        v.`IS_UPDATABLE` AS `UPDATABLE`,
                        v.`CHECK_OPTION` AS `CHECK_OPTION`,
                        v.`VIEW_DEFINITION` AS `DEFINITION`,
                        v.`SECURITY_TYPE` AS `SECURITY_TYPE`
                    FROM
                        information_schema.`TABLES` t
                    LEFT JOIN
                        information_schema.`VIEWS` v
                    ON
                        t.`TABLE_NAME` = v.`TABLE_NAME`
                    WHERE
                        t.`TABLE_TYPE` = 'VIEW'
                    AND
                        t.`TABLE_SCHEMA` = ?
                    AND
                        t.`TABLE_NAME` = ?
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
            MysqlView view = new MysqlView();
            view.setDbName(dbName);
            while (resultSet.next()) {
                String name = resultSet.getString("TABLE_NAME");
                String updatable = resultSet.getString("UPDATABLE");
                String definition = resultSet.getString("DEFINITION");
                String checkOption = resultSet.getString("CHECK_OPTION");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (param.isFull()) {
                    //Map<String, String> info = ShellMysqlHelper.getViewInfo(connection, dbName, tableName);
                    //view.setDefiner(info.get("DEFINER"));
                    //view.setAlgorithm(info.get("ALGORITHM"));
                    //view.setDefinition(info.get("DEFINITION"));
                    //view.setCheckOption(info.get("CHECK_OPTION"));
                    //view.setSecurityType(info.get("SECURITY_TYPE"));
                    //view.setCreateDefinition(info.get("CREATE_VIEW"));
                    //view.setUpdatable(StringUtil.equalsIgnoreCase("YES", info.get("UPDATABLE")));
                    String createView = this.showCreateView(dbName, null, name);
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
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setCheckOption(checkOption);
                view.setSecurityType(securityType);
                view.setUpdatable(StringUtil.equalsIgnoreCase("YES", updatable));
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return view;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询视图列表
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 结果
     */
    public List<MysqlView> selectViewsSimple(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        ShellViewSelectParam param = new ShellViewSelectParam(dbName, null, null);
        param.setFull(false);
        param.setDbName(dbName);
        return this.selectViews(param);
    }

    /**
     * 查询视图列表
     *
     * @param param 参数
     * @return 结果
     */
    public List<MysqlView> selectViews(ShellViewSelectParam param) {
        try {
            String dbName = param.getDbName();
            String viewName = param.getViewName();
            List<MysqlView> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        t.`TABLE_NAME`,
                        t.`TABLE_COMMENT`,
                        v.`IS_UPDATABLE` AS `UPDATABLE`,
                        v.`CHECK_OPTION` AS `CHECK_OPTION`,
                        v.`VIEW_DEFINITION` AS `DEFINITION`,
                        v.`SECURITY_TYPE` AS `SECURITY_TYPE`
                    FROM
                        information_schema.`TABLES` t
                    LEFT JOIN
                        information_schema.`VIEWS` v
                    ON
                        t.`TABLE_NAME` = v.`TABLE_NAME`
                    AND
                        t.`TABLE_SCHEMA` = v.`TABLE_SCHEMA`
                    WHERE
                        t.`TABLE_TYPE` = 'VIEW'
                    AND
                        t.`TABLE_SCHEMA` = ?
                    """);
            // 视图名按参数可选收窄
            if (StringUtil.isNotBlank(viewName)) {
                sql.append(" AND t.`TABLE_NAME` = ?");
            }
            this.printSql(sql.toString());
            Connection connection = this.connection(dbName, null);
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            statement.setString(1, dbName);
            if (StringUtil.isNotBlank(viewName)) {
                statement.setString(2, viewName);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                MysqlView view = new MysqlView();
                String name = resultSet.getString("TABLE_NAME");
                String updatable = resultSet.getString("UPDATABLE");
                String definition = resultSet.getString("DEFINITION");
                String checkOption = resultSet.getString("CHECK_OPTION");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                String securityType = resultSet.getString("SECURITY_TYPE");
                if (param.isFull()) {
                    //Map<String, String> info = ShellMysqlHelper.getViewInfo(connection, dbName, tableName);
                    //view.setDefiner(info.get("DEFINER"));
                    //view.setAlgorithm(info.get("ALGORITHM"));
                    //view.setDefinition(info.get("DEFINITION"));
                    //view.setCheckOption(info.get("CHECK_OPTION"));
                    //view.setSecurityType(info.get("SECURITY_TYPE"));
                    //view.setCreateDefinition(info.get("CREATE_VIEW"));
                    //view.setUpdatable(StringUtil.equalsIgnoreCase("YES", info.get("UPDATABLE")));
                    String createView = this.showCreateView(dbName, null, name);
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
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setCheckOption(checkOption);
                view.setSecurityType(securityType);
                view.setUpdatable(StringUtil.equalsIgnoreCase("YES", updatable));
                list.add(view);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 删除视图
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param view     视图
     */
    public void dropView(String database, String schema, MysqlView view) {
        String dbName = this.scopeOf(database, schema);
        try {
            String sql = "DROP VIEW IF EXISTS " + DBUtil.wrap(view.getDbName(), view.getName(), this.dialect());
            Statement statement = this.connection(database, schema).createStatement();
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 删除视图
     *
     * @param dbName 数据库名称
     * @param view   视图
     */
    /**
     * 删除视图。
     *
     * @param view 视图
     */
    @Override
    public void dropView(DBView view) {
        this.dropView(view.getDbName(), (MysqlView) view);
    }

    public void dropView(String dbName, MysqlView view) {
        this.dropView(dbName, null, view);
    }


    /**
     * 判断视图是否存在
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 是否存在
     */
    public boolean existView(String database, String schema, String viewName) {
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

    /**
     * 创建视图
     *
     * @param param 参数
     */
    @Override
    public void createView(ShellViewCreateParam<?> param) {
        try {
            Statement statement = this.connection(param.getDbName(), null).createStatement();
            String sql = MysqlViewCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 修改视图
     *
     * @param param 参数
     */
    @Override
    public void alertView(ShellViewAlertParam<?> param) {
        try {
            Statement statement = this.connection(param.getDbName(), null).createStatement();
            String sql = MysqlViewAlertSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    //    /**
    //     * 查询索引
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @param tableName 表名称
    //     * @return 结果
    //     */
    //    public List<MysqlIndex> selectIndexes(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        try {
    //            Connection connection = this.connection(database, schema);
    //            Statement statement = connection.createStatement();
    //            String sql = "SHOW INDEX FROM " + DBUtil.wrap(dbName, tableName, this.dialect());
    //            this.printSql(sql);
    //            ResultSet resultSet = statement.executeQuery(sql);
    //            // 打印元数据
    //            DBUtil.printMetaData(resultSet);
    //            Map<String, MysqlIndex> indexMap = new HashMap<>();
    //            while (resultSet.next()) {
    //                String keyName = resultSet.getString("Key_name");
    //                // 主键类型的跳过
    //                if ("Primary".equalsIgnoreCase(keyName)) {
    //                    continue;
    //                }
    //                MysqlIndex tableIndex = indexMap.get(keyName);
    //                String columnName = resultSet.getString("Column_name");
    //                if (tableIndex == null) {
    //                    int noneUnique = resultSet.getInt("Non_unique");
    //                    int seqInIndex = resultSet.getInt("Seq_in_index");
    //                    String indexType = resultSet.getString("Index_type");
    //                    String indexComment = resultSet.getString("Index_comment");
    //                    tableIndex = new MysqlIndex();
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
    //
    //    /**
    //     * 查询索引列表（数据库级别，包含所属表名称）
    //     *
    //     * @param param 查询参数，包含数据库名称与索引名称
    //     * @return 索引列表
    //     */
    //    public List<MysqlIndex> selectIndexes(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        return this.selectIndexes(new ShellIndexSelectParam(dbName));
    //    }

    @Override
    public List<MysqlIndex> selectIndexes(ShellIndexSelectParam param) {
        String dbName = param.getScope();
        String indexName = param.getIndexName();
        String tableNameFilter = param.getTableName();
        try {
            StringBuilder sql = new StringBuilder("""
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
                    """);
            // 表名、索引名按参数可选收窄；未指定索引名时排除主键索引。
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql.append(" AND TABLE_NAME = ?");
            }
            if (StringUtil.isNotBlank(indexName)) {
                sql.append(" AND INDEX_NAME = ?");
            } else {
                sql.append(" AND INDEX_NAME <> 'PRIMARY'");
            }
            sql.append(" ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX");
            this.printSql(sql.toString());
            Connection connection = this.connection(dbName, null);
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            int paramIndex = 1;
            statement.setString(paramIndex++, dbName);
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(paramIndex++, tableNameFilter);
            }
            if (StringUtil.isNotBlank(indexName)) {
                statement.setString(paramIndex, indexName);
            }
            ResultSet resultSet = statement.executeQuery();
            Map<String, MysqlIndex> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String tableName = resultSet.getString("Table_name");
                String keyName = resultSet.getString("Key_name");
                String columnName = resultSet.getString("Column_name");
                String mapKey = tableName + "." + keyName;
                MysqlIndex index = indexMap.get(mapKey);
                if (index == null) {
                    index = new MysqlIndex();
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

    /**
     * 查询索引定义
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 索引定义
     */
    public String selectIndexDefinition(String database, String schema, String indexName) {
        String dbName = this.scopeOf(database, schema);
        try {
            List<MysqlIndex> indexes = this.selectIndexes(new ShellIndexSelectParam(dbName, dbName, indexName));
            if (CollectionUtil.isEmpty(indexes)) {
                return null;
            }
            MysqlIndex index = indexes.getFirst();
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
                    .append(DBUtil.wrap(index.getName(), DBDialect.MYSQL))
                    .append(" ON ")
                    .append(DBUtil.wrap(dbName, index.getTableName(), DBDialect.MYSQL))
                    .append(" (");
            for (DBIndexColumn column : index.getColumns()) {
                builder.append(DBUtil.wrap(column.getColumnName(), DBDialect.MYSQL));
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
                builder.append(" COMMENT ").append(DBUtil.wrapData(index.getComment(), DBDialect.MYSQL));
            }
            return builder.toString();
        } catch (Exception ex) {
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

//    /**
//     * 删除索引
//     *
//     * @param database  库名称
//     * @param schema    模式名称
//     * @param indexName 索引名称
//     * @param tableName 表名称
//     */
//    public void dropIndex(String database, String schema, String indexName, String tableName) {
//        String dbName = this.scopeOf(database, schema);
//        String sql = "DROP INDEX " + DBUtil.wrap(indexName, DBDialect.MYSQL)
//                + " ON " + DBUtil.wrap(dbName, tableName, DBDialect.MYSQL);
//        this.executeIndexSql(dbName, null, List.of(sql));
//    }

//    /**
//     * 单作用域入口，按方言归属到库或模式。
//     * 删除索引
//     *
//     * @param dbName    数据库名称
//     * @param indexName 索引名称
//     * @param tableName 表名称
//     */
//    @Override
//    public void dropIndex(String database, String schema, String indexName) {
//        ShellIndexSelectParam indexParam = new ShellIndexSelectParam(database, schema, null);
//        this.applyScope(indexParam, database, schema);
//        String tableName = this.<MysqlIndex>selectIndexes(indexParam).stream()
//                .filter(index -> StringUtil.equalsIgnoreCase(index.getName(), indexName))
//                .map(DBIndex::getTableName)
//                .findFirst()
//                .orElse(null);
//        if (tableName != null) {
//            this.dropIndex(database, schema, indexName, tableName);
//        }
//    }


    /**
     * 查询触发器定义
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @return 触发器定义
     */
    public String selectTriggerDefinition(String database, String schema, String triggerName) {
        String scope = this.scopeOf(database, schema);
        return ShellTriggerHelper.stripTerminator(this.showCreateTrigger(scope, null, triggerName));
    }

    /**
     * 判断触发器是否存在
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @return 是否存在
     */
    public boolean existTrigger(String database, String schema, String triggerName) {
        String scope = this.scopeOf(database, schema);
        return !this.selectTriggers(new ShellTriggerSelectParam(scope, scope, triggerName)).isEmpty();
    }

    /**
     * 删除触发器
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @param tableName   所属表名称
     */
    public void dropTrigger(String database, String schema, String triggerName, String tableName) {
        String scope = this.scopeOf(database, schema);
        String sql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(scope, triggerName, DBDialect.MYSQL);
        this.executeTriggerSql(scope, null, List.of(sql));
    }

    /**
     * 执行索引相关SQL
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param sqlList  SQL列表
     */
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

    @Override
    public List<MysqlCheck> selectChecks(DBCheckSelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String checkName = param.getCheckName();
        String tableName = param.getTableName();
        String dbName = this.scopeOf(database, schema);
        if (!this.isSupportCheckFeature()) {
            return List.of();
        }
        try {
            // 库 + 模式是必备条件；表名与检查名按参数可选收窄，
            // 两者都为空时查询该作用域下所有检查约束。
            StringBuilder sql = new StringBuilder("""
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
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND tc.TABLE_NAME = ?");
            }
            if (StringUtil.isNotBlank(checkName)) {
                sql.append(" AND tc.CONSTRAINT_NAME = ?");
            }
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql.toString());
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
            List<MysqlCheck> checks = new ArrayList<>();
            while (resultSet.next()) {
                MysqlCheck check = new MysqlCheck();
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
            ex.printStackTrace();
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
    //    public List<MysqlCheck> selectChecks(String dbName, String tableName) {
    //        return this.selectChecks(dbName, null, tableName);
    //    }


    /**
     * 查询外键
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 结果
     */
    @Override
    public List<MysqlForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String tableName = param.getTableName();
        String dbName = this.scopeOf(database, schema);
        try {
            // 查询外键；库为必备条件，表名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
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
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND a.TABLE_NAME = ?");
            }
            sql.append(" AND a.REFERENCED_TABLE_NAME IS NOT NULL");
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql.toString());
            statement.setString(1, dbName);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(2, tableName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, MysqlForeignKey> foreignKeyMap = new HashMap<>();
            while (resultSet.next()) {
                String fkName = resultSet.getString("FK_NAME");
                String fkColumnName = resultSet.getString("FKCOLUMN_NAME");
                String pkColumnName = resultSet.getString("PKCOLUMN_NAME");
                MysqlForeignKey foreignKey = foreignKeyMap.get(fkName);
                if (foreignKey == null) {
                    String pkTableName = resultSet.getString("PKTABLE_NAME");
                    String pkTableCat = resultSet.getString("PKTABLE_CAT");
                    String updateRule = resultSet.getString("UPDATE_RULE");
                    String deleteRule = resultSet.getString("DELETE_RULE");
                    foreignKey = new MysqlForeignKey();
                    foreignKey.setName(fkName);
                    foreignKey.setUpdatePolicy(updateRule == null ? null : updateRule.toUpperCase());
                    foreignKey.setDeletePolicy(deleteRule == null ? null : deleteRule.toUpperCase());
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询视图字段
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 字段列表
     */
    public List<MysqlColumn> viewColumns(String database, String schema, String viewName) {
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
        //            Map<String, MysqlColumn> columns = new HashMap<>();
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
        //                MysqlColumn column = new MysqlColumn();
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
        //            sql = "SELECT * FROM " + DBUtil.wrap(dbName, viewName, this.dialect()) + " LIMIT 1";
        //            this.printSql(sql);
        //            PreparedStatement statement1 = this.connection(database, schema).prepareStatement(sql);
        //            ResultSet resultSet1 = statement1.executeQuery();
        //            DBUtil.printMetaData(resultSet1);
        //            DBColumns<MysqlColumn> dbColumns = ShellMysqlHelper.parseColumns(resultSet1);
        //            IOUtil.close(resultSet1);
        //            IOUtil.close(statement1);
        //
        //            // 初始化状态
        //            for (MysqlColumn value : columns.values()) {
        //                MysqlColumn dbColumn = dbColumns.column(value.getName());
        //                if (dbColumn != null) {
        //                    value.setNullable(dbColumn.isNullable());
        //                    value.setAutoIncrement(dbColumn.isAutoIncrement());
        //                }
        //                value.initStatus();
        //            }
        //            // 返回排序后的数据
        //            return CollectionUtil.sort(columns.values(), Comparator.comparingInt(MysqlColumn::getPosition));
        //        } catch (Exception ex) {
        //            ex.printStackTrace();
        //            throw new ShellException(ex);
        //        }
        ShellColumnSelectParam param = new ShellColumnSelectParam(dbName, null, viewName);
        param.setDbName(dbName);
        param.setTableName(viewName);
        List<MysqlColumn> columns = this.selectColumns(param);
        this.initViewGeneratedColumns(dbName, viewName, columns);
        return columns;
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询视图字段
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @return 字段列表
     */
        /**
     * 初始化视图生成列。MySQL 视图自身不保留基表的生成列标记。
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @param columns  视图字段列表
     */
    private void initViewGeneratedColumns(String dbName, String viewName, List<MysqlColumn> columns) {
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
                    MysqlColumn column = columns.stream()
                            .filter(item -> StringUtil.equalsIgnoreCase(
                                    item.getName(), columnName))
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
     * 从视图定义提取基表并识别生成列，兼容不提供 VIEW_TABLE_USAGE 的 MySQL 版本。
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @param columns  视图字段列表
     */
    private void initViewGeneratedColumnsFromDefinition(String dbName, String viewName,
                                                        List<MysqlColumn> columns) {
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
                            "(?is)\\b(?:FROM|JOIN)\\s+((?:`(?:``|[^`])+`|[A-Za-z0-9_$]+)"
                                    + "(?:\\s*\\.\\s*(?:`(?:``|[^`])+`|[A-Za-z0-9_$]+))?)")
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
                            MysqlColumn column = columns.stream()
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
            ex.printStackTrace();
        }
    }

    private static String unquoteIdentifier(String value) {
        String result = value == null ? "" : value.trim();
        if (result.length() >= 2 && result.startsWith("`") && result.endsWith("`")) {
            result = result.substring(1, result.length() - 1);
        }
        return result.replace("``", "`");
    }

    /**
     * 查询视图记录
     *
     * @param param 查询参数
     * @return 记录列表
     */
    @Override
    public List<MysqlRecord> viewRecords(ShellRecordSelectParam<?, ?> param) {
        try {
            String dbName = this.scopeOf(param.getDbName(), param.getSchema());
            String viewName = param.getTableName();
            Long start = param.getStart();
            Long limit = param.getLimit();
            List<? extends DBRecordFilter> filters = param.getFilters();
            List<? extends DBColumn> columns = param.getColumns();
            Connection connection = this.connection(dbName, null);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(dbName, viewName, this.dialect()));
            String filterCondition = DBUtil.buildCondition(filters);
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            if (start != null && limit != null) {
                builder.append(" LIMIT ").append(start).append(",").append(limit);
            }
            String sql = builder.toString();
            this.printSql(sql);
            List<MysqlRecord> records = new ArrayList<>();
            boolean updatable = ShellMysqlHelper.isViewUpdatable(connection, dbName, viewName);
            DBColumns<MysqlColumn> recordColumns = columns == null || columns.isEmpty()
                    ? new DBColumns<>(this.viewColumns(dbName, null, viewName))
                    : DBColumns.of(columns);
            List<Object[]> rows = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                DBUtil.printMetaData(resultSet);
                while (resultSet.next()) {
                    Object[] row = new Object[recordColumns.size()];
                    int index = 0;
                    for (MysqlColumn column : recordColumns) {
                        row[index++] = resultSet.getObject(column.getName());
                    }
                    rows.add(row);
                }
            }
            for (Object[] row : rows) {
                MysqlRecord record = new MysqlRecord(recordColumns, !updatable);
                int index = 0;
                for (MysqlColumn column : recordColumns) {
                    Object data = row[index++];
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellMysqlHelper.getGeometryString(connection, data);
                    }
                    data = ShellMysqlDataUtil.valueStandardization(column, data);
                    record.putValue(column, data);
                }
                records.add(record);
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }
    /**
     * 创建表
     *
     * @param param 参数
     */
    @Override
    public void createTable(ShellTableCreateParam<?> p) {
        ShellTableCreateParam<?> param = (ShellTableCreateParam<?>) p;
        Connection connection = null;
        try {
            String dbName = param.dbName();
            connection = this.connection(dbName, null);
            Statement statement = connection.createStatement();
            List<String> sqlList = MysqlTableCreateSqlGenerator.generateSql(param);
            connection.setAutoCommit(false);
            for (String sql : sqlList) {
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    /**
     * 修改表
     *
     * @param param 参数
     */
    public void alertTable(ShellTableAlertParam<?> param) {
        Connection connection = null;
        try {
            List<String> sqlList = MysqlTableAlertSqlGenerator.generateSql(param);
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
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

    /**
     * 重命名表
     *
     * @param database     库名称
     * @param schema       模式名称
     * @param oldTableName 原表名称
     * @param newTableName 新表名称
     */
    public void renameTable(String database, String schema, String oldTableName, String newTableName) {
        String dbName = this.scopeOf(database, schema);
        try {
            StringBuilder builder = new StringBuilder("RENAME TABLE ");
            builder.append(DBUtil.wrap(dbName, oldTableName, this.dialect()))
                    .append(" TO ")
                    .append(DBUtil.wrap(dbName, newTableName, this.dialect()));
            String sql = builder.toString();
            Connection connection = this.connection(database, schema);
            Statement statement = connection.createStatement();
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 重命名视图
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param oldViewName 原视图名称
     * @param newViewName 新视图名称
     */
    @Override
    public void renameView(String database, String schema, String oldViewName, String newViewName) {
        String dbName = this.scopeOf(database, schema);
        this.renameTable(dbName, null, oldViewName, newViewName);
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 重命名视图
     *
     * @param dbName      数据库名称
     * @param oldViewName 原视图名称
     * @param newViewName 新视图名称
     */
        /**
     * 重命名事件
     *
     * @param database     库名称
     * @param schema       模式名称
     * @param oldEventName 事件名称
     * @param newEventName 新事件名称
     */
    public void renameEvent(String database, String schema, String oldEventName, String newEventName) {
        String dbName = this.scopeOf(database, schema);
        try {
            StringBuilder builder = new StringBuilder("ALTER EVENT ");
            builder.append(DBUtil.wrap(dbName, oldEventName, this.dialect()))
                    .append(" RENAME TO ")
                    .append(DBUtil.wrap(dbName, newEventName, this.dialect()));
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
            Statement statement = connection.createStatement();
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 重命名事件
     *
     * @param dbName       库名称
     * @param oldEventName 事件名称
     * @param newEventName 新事件名称
     */
    public void renameEvent(String dbName, String oldEventName, String newEventName) {
        this.renameEvent(dbName, null, oldEventName, newEventName);
    }


    /**
     * 重命名函数
     *
     * @param database        库名称
     * @param schema          模式名称
     * @param oldFunctionName 函数名称
     * @param newFunctionName 新函数名称
     */
    @Override
    public void renameFunction(String database, String schema, String oldFunctionName, String newFunctionName) {
        String dbName = this.scopeOf(database, schema);
        try {
            this.cloneFunction(dbName, null, oldFunctionName, newFunctionName);
            MysqlFunction mysqlFunction = new MysqlFunction();
            mysqlFunction.setDbName(dbName);
            mysqlFunction.setName(oldFunctionName);
            this.dropFunction(mysqlFunction);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 重命名函数
     *
     * @param dbName          库名称
     * @param oldFunctionName 函数名称
     * @param newFunctionName 新函数名称
     */
        /**
     * 重命名过程
     *
     * @param database         库名称
     * @param schema           模式名称
     * @param oldProcedureName 过程名称
     * @param newProcedureName 新过程名称
     */
    @Override
    public void renameProcedure(String database, String schema, String oldProcedureName, String newProcedureName) {
        String dbName = this.scopeOf(database, schema);
        try {
            this.cloneProcedure(dbName, null, oldProcedureName, newProcedureName);
            MysqlProcedure mysqlProcedure = new MysqlProcedure();
            mysqlProcedure.setDbName(dbName);
            mysqlProcedure.setName(oldProcedureName);
            this.dropProcedure(mysqlProcedure);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 重命名过程
     *
     * @param dbName           库名称
     * @param oldProcedureName 过程名称
     * @param newProcedureName 新过程名称
     */
        /**
     * 清空表数据
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名称
     */
    public void clearTable(String database, String schema, String tableName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "DELETE FROM " + DBUtil.wrap(dbName, tableName, this.dialect());
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 截断表
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名称
     */
    public void truncateTable(String database, String schema, String tableName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "TRUNCATE TABLE " + DBUtil.wrap(dbName, tableName, this.dialect());
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 删除表
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名称
     */
    public void dropTable(String database, String schema, String tableName) {
        String dbName = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
            String sql = "DROP TABLE " + DBUtil.wrap(dbName, tableName, this.dialect());
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询支持的字符集列表
     *
     * @return 字符集列表
     */
    public List<String> charsets() {
        if (this.hasProperty("charsets")) {
            return this.getProperty("charsets");
        }
        try {
            List<String> charsets = new ArrayList<>();
            Statement statement = this.getConnManager().connection().createStatement();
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
            charset = charset.toUpperCase();
            if (collations.containsKey(charset)) {
                return collations.get(charset.toUpperCase());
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
            PreparedStatement statement = this.getConnManager().connection().prepareStatement(sql);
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
     * 判断数据库是否存在
     *
     * @param dbName 数据库名称
     * @return 是否存在
     */
    public boolean existDatabase(String dbName) {
        boolean result = false;
        try {
            DatabaseMetaData metaData = this.getConnManager().connection().getMetaData();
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
     * 创建模式
     * <p>
     * MySQL 中 SCHEMA 与 DATABASE 同义，这里是 {@code CREATE DATABASE} 的同义词，
     * 字符集/排序规则请使用 {@link #createDatabase(MysqlDatabase)} 指定。
     *
     * @param schema 模式
     */
    @Override
    public void createSchema(DBSchema schema) {
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            return;
        }
        this.executeSqlSimple(null, null,
                "CREATE DATABASE " + DBUtil.wrap(schema.getName(), this.dialect()));
    }

    /**
     * 修改模式
     * <p>
     * MySQL 的「模式」没有独立属性（字符集与排序规则属于库），
     * 且 {@link DBSchema} 不承载这些属性，因此不提供修改能力；
     * 库字符集修改请使用 {@link #alterDatabase(MysqlDatabase)}。
     *
     * @param schema 模式
     * @return 始终返回 false
     */
    @Override
    public boolean alterSchema(DBSchema schema) {
        return false;
    }

    /**
     * 删除模式
     * <p>
     * 等价于 {@code DROP DATABASE}，复用库删除逻辑。
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 是否成功
     */
    @Override
    public boolean dropSchema(String database, String schema) {
        String name = this.scopeOf(database, schema);
        return StringUtil.isNotBlank(name) && this.dropDatabase(name);
    }

    /**
     * 创建数据库
     *
     * @param database 数据库
     */
    public void createDatabase(MysqlDatabase database) {
        try {
            StringBuilder builder = new StringBuilder("CREATE DATABASE ");
            builder.append(DBUtil.wrap(database.getName(), this.dialect()));
            if (StringUtil.isNotBlank(database.getCharset())) {
                builder.append(" CHARACTER SET ").append(DBUtil.wrapData(database.getCharset(), DBDialect.MYSQL));
            }
            if (StringUtil.isNotBlank(database.getCollation())) {
                builder.append(" COLLATE ").append(DBUtil.wrapData(database.getCollation(), DBDialect.MYSQL));
            }
            String sql = builder.toString();
            this.printSql(sql);
            Statement statement = this.getConnManager().connection().createStatement();
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 修改数据库
     *
     * @param database 数据库
     * @return 是否修改成功
     */
    public boolean alterDatabase(MysqlDatabase database) {
        try {
            // 无变化
            if (database.getCharset() == null && database.getCollation() == null) {
                return true;
            }
            StringBuilder builder = new StringBuilder("ALTER DATABASE ").append(DBUtil.wrap(database.getName(), this.dialect()));
            if (database.getCharset() != null) {
                builder.append(" CHARACTER SET ").append(DBUtil.wrapData(database.getCharset(), DBDialect.MYSQL));
            }
            if (database.getCollation() != null) {
                builder.append(" COLLATE ").append(DBUtil.wrapData(database.getCollation(), DBDialect.MYSQL));
            }
            String sql = builder.toString();
            this.printSql(sql);
            Statement statement = this.getConnManager().connection().createStatement();
            statement.execute(sql);
            IOUtil.close(statement);
            return true;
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
            PreparedStatement statement = this.getConnManager().connection().prepareStatement(sql);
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
     * 删除数据库
     *
     * @param dbName 数据库名称
     * @return 是否删除成功
     */
    public boolean dropDatabase(String dbName) {
        try {
            String sql = "DROP DATABASE " + DBUtil.wrap(dbName, this.dialect());
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 执行计划sql
     *
     * @param dbName 数据库
     * @param sql    sql
     * @return 结果
     */
    @Override
    public DBQueryResults<ShellMysqlExplainResult> explainSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        DBQueryResults<ShellMysqlExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, this.dialect());
            List<String> list = parser.parseSql();
            connection = this.connection(dbName, null);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellMysqlExplainResult result = new ShellMysqlExplainResult();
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
            results.parseError(ex);
        }
        return results;
    }

    /**
     * 执行单个sql
     *
     * @param dbName 数据库名称
     * @param sql    sql
     * @return 结果
     */
    @Override
    public ShellMysqlExecuteResult executeSingleSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        Connection connection = null;
        ShellMysqlExecuteResult result = new ShellMysqlExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, this.dialect());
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
        }
        return result;
    }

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


    /**
     * 批量插入
     *
     * @param dbName        数据库名称
     * @param sqlList       sql列表
     * @param newConnection 是否使用新连接
     * @return 结果
     */
    public int insertBatch(String dbName, List<String> sqlList, boolean newConnection) {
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
            ex.printStackTrace();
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
    public DBDialect dialect() {
        return DBDialect.MYSQL;
    }

    /**
     * 查询函数
     *
     * @param database     库名称
     * @param schema       模式名称
     * @param functionName 函数名
     * @return 结果
     */
    public MysqlFunction selectFunctionSimple(String database, String schema, String functionName) {
        String dbName = this.scopeOf(database, schema);
        ShellFunctionSelectParam param = new ShellFunctionSelectParam(dbName, null, functionName);
        param.setFull(false);
        param.setDbName(dbName);
        param.setFunctionName(functionName);
        return this.selectFunction(param);
    }

    /**
     * 查询函数
     *
     * @param param 参数
     * @return 结果
     */
    public MysqlFunction selectFunction(ShellFunctionSelectParam param) {
        try {
            String dbName = param.getDbName();
            String functionName = param.getFunctionName();
            String sql = """
                    SELECT
                        `SECURITY_TYPE`,
                        `SQL_DATA_ACCESS`,
                        `ROUTINE_DEFINITION`
                    FROM
                        `INFORMATION_SCHEMA`.`ROUTINES`
                    WHERE
                        `ROUTINE_SCHEMA` = ?
                    AND
                        `ROUTINE_NAME` = ?
                    AND
                        `ROUTINE_TYPE` = 'FUNCTION'
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql);
            statement.setString(1, dbName);
            statement.setString(2, functionName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            MysqlFunction function = new MysqlFunction();
            function.setDbName(dbName);
            function.setName(functionName);
            // 遍历结果集
            while (resultSet.next()) {
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                if (param.isFull()) {
                    List<MysqlRoutineParam> params = this.listFunctionParam(dbName, functionName);
                    function.setParams(params);
                    String createDefinition = this.showCreateFunction(dbName, null, functionName);
                    function.setCreateDefinition(createDefinition);
                }
                function.setDbName(dbName);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setCharacteristic(sqlDataAccess);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return function;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 查询函数列表
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 结果
     */
    public List<MysqlFunction> selectFunctionsSimple(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        ShellFunctionSelectParam param = new ShellFunctionSelectParam(dbName, null, null);
        param.setFull(false);
        param.setDbName(dbName);
        return this.selectFunctions(param);
    }

    /**
     * 查询函数列表
     *
     * @param param 参数
     * @return 结果
     */
    public List<MysqlFunction> selectFunctions(ShellFunctionSelectParam param) {
        try {
            String dbName = param.getDbName();
            String functionName = param.getFunctionName();
            List<MysqlFunction> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        `ROUTINE_NAME`,
                        `SECURITY_TYPE`,
                        `SQL_DATA_ACCESS`,
                        `ROUTINE_DEFINITION`
                    FROM
                        `INFORMATION_SCHEMA`.`ROUTINES`
                    WHERE
                        `ROUTINE_SCHEMA` = ?
                    AND
                        `ROUTINE_TYPE` = 'FUNCTION'
                    """);
            // 函数名按参数可选收窄
            if (StringUtil.isNotBlank(functionName)) {
                sql.append(" AND `ROUTINE_NAME` = ?");
            }
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(dbName, null).prepareStatement(sql.toString());
            statement.setString(1, dbName);
            if (StringUtil.isNotBlank(functionName)) {
                statement.setString(2, functionName);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                MysqlFunction function = new MysqlFunction();
                String name = resultSet.getString("ROUTINE_NAME");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                if (param.isFull()) {
                    List<MysqlRoutineParam> params = this.listFunctionParam(dbName, name);
                    function.setParams(params);
                    String createDefinition = this.showCreateFunction(dbName, null, name);
                    function.setCreateDefinition(createDefinition);
                }
                function.setName(name);
                function.setDbName(dbName);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setCharacteristic(sqlDataAccess);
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

    /**
     * 查询过程
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param produceName 过程名
     * @return 结果
     */
    public MysqlProcedure selectProcedureSimple(String database, String schema, String produceName) {
        String dbName = this.scopeOf(database, schema);
        ShellProcedureSelectParam param = new ShellProcedureSelectParam(dbName, null, produceName);
        param.setFull(false);
        param.setDbName(dbName);
        param.setProcedureName(produceName);
        return this.selectProcedure(param);
    }

    /**
     * 查询过程
     *
     * @param param 参数
     * @return 结果
     */
    public MysqlProcedure selectProcedure(ShellProcedureSelectParam param) {
        try {
            String dbName = param.getDbName();
            String procedureName = param.getProcedureName();
            String sql = """
                    SELECT
                        `SECURITY_TYPE`,
                        `SQL_DATA_ACCESS`,
                        `ROUTINE_DEFINITION`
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
            MysqlProcedure procedure = new MysqlProcedure();
            procedure.setDbName(dbName);
            procedure.setName(procedureName);
            // 遍历结果集
            while (resultSet.next()) {
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                procedure.setDbName(dbName);
                if (param.isFull()) {
                    List<MysqlRoutineParam> params = this.listProcedureParam(dbName, procedureName);
                    procedure.setParams(params);
                    String createDefinition = this.showCreateProcedure(dbName, null, procedureName);
                    procedure.setCreateDefinition(createDefinition);
                }
                procedure.setDefinition(definition);
                procedure.setSecurityType(securityType);
                procedure.setCharacteristic(sqlDataAccess);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return procedure;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询过程列表
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 结果
     */
    public List<MysqlProcedure> selectProceduresSimple(String database, String schema) {
        String dbName = this.scopeOf(database, schema);
        ShellProcedureSelectParam param = new ShellProcedureSelectParam(dbName, null, null);
        param.setFull(false);
        param.setDbName(dbName);
        return this.selectProcedures(param);
    }

    /**
     * 查询过程列表
     *
     * @param param 参数
     * @return 结果
     */
    public List<MysqlProcedure> selectProcedures(ShellProcedureSelectParam param) {
        try {
            String dbName = param.getDbName();
            String procedureName = param.getProcedureName();
            List<MysqlProcedure> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        `ROUTINE_NAME`,
                        `SECURITY_TYPE`,
                        `SQL_DATA_ACCESS`,
                        `ROUTINE_DEFINITION`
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
                MysqlProcedure procedure = new MysqlProcedure();
                String name = resultSet.getString("ROUTINE_NAME");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                if (param.isFull()) {
                    List<MysqlRoutineParam> params = this.listProcedureParam(dbName, name);
                    procedure.setParams(params);
                    String createDefinition = this.showCreateProcedure(dbName, null, name);
                    procedure.setCreateDefinition(createDefinition);
                }
                procedure.setName(name);
                procedure.setDbName(dbName);
                procedure.setDefinition(definition);
                procedure.setSecurityType(securityType);
                procedure.setCharacteristic(sqlDataAccess);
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

    /**
     * 删除过程
     *
     * @param procedure 过程
     */
    @Override
    public void dropProcedure(DBProcedure procedure) throws Exception {
        String dbName = this.scopeOf(procedure.getDbName(), procedure.getSchema());
        try {
            String sql = "DROP PROCEDURE IF EXISTS " + DBUtil.wrap(dbName, procedure.getName(), this.dialect());
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 删除过程
     *
     * @param dbName  数据库名称
     * @param routine 过程
     */
        /**
     * 创建过程
     *
     * @param param 参数
     */
    @Override
    public void createProcedure(ShellProcedureCreateParam<?> param) {
        try {
            String sql = MysqlProcedureCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.connection(param.getDbName(), null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 修改过程
     *
     * @param param 参数
     */
    @Override
    public void alertProcedure(ShellProcedureAlertParam<?> param) {
        Connection connection = null;
        try {
            connection = this.connection(param.getDbName(), null);
            connection.setAutoCommit(false);
            List<String> list = MysqlProcedureAlertSqlGenerator.generateSql(param);
            Statement statement = connection.createStatement();
            for (String sql : list) {
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    /**
     * 删除函数
     *
     * @param function 函数
     */
    @Override
    public void dropFunction(DBFunction function) throws Exception {
        String dbName = this.scopeOf(function.getDbName(), function.getSchema());
        try {
            String sql = "DROP FUNCTION IF EXISTS " + DBUtil.wrap(dbName, function.getName(), this.dialect());
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 删除函数
     *
     * @param dbName   数据库名称
     * @param function 函数
     */
        // public MysqlFunction selectFunction(String dbName, String functionName) {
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
    //         PreparedStatement statement = this.getConnManager().connection().prepareStatement(sql);
    //         statement.setString(1, dbName);
    //         statement.setString(2, functionName);
    //         // 执行SQL查询并获取结果集
    //         ResultSet resultSet = statement.executeQuery();
    //         // 打印元数据
    //         DBUtil.printMetaData(resultSet);
    //         MysqlFunction function = new MysqlFunction();
    //         function.setDbName(dbName);
    //         function.setName(functionName);
    //         // 遍历结果集
    //         while (resultSet.next()) {
    //             String securityType = resultSet.getString("SECURITY_TYPE");
    //             String definition = resultSet.getString("ROUTINE_DEFINITION");
    //             String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
    //             List<MysqlRoutineParam> params = ShellMysqlHelper.listFunctionParam(this.getConnManager().connection(), dbName, functionName);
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

    /**
     * 创建函数
     *
     * @param param 参数
     */
    @Override
    public void createFunction(ShellFunctionCreateParam<?> param) {
        try {
            String sql = MysqlFunctionCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.connection(param.getDbName(), null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询单条记录
     *
     * @param param 参数
     * @return 记录
     */
    public MysqlRecord selectRecord(ShellRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        ShellRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> param =
                (ShellRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey>) p;
        try {

            String dbName = param.getDbName();
            String tableName = param.getTableName();
            Connection connection = this.connection(dbName, null);
            MysqlRecordPrimaryKey primaryKey = (MysqlRecordPrimaryKey) param.getPrimaryKey();
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(dbName, tableName, this.dialect()))
                    .append(" WHERE ")
                    .append(DBUtil.wrap(primaryKey.getColumnName(), this.dialect()))
                    .append(" = ?");
            String sql = builder.toString();
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setObject(1, primaryKey.data());
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            DBColumns<MysqlColumn> columns = ShellMysqlHelper.parseColumns(resultSet);
            MysqlRecord record = new MysqlRecord(columns);
            while (resultSet.next()) {
                for (MysqlColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellMysqlHelper.getGeometryString(connection, data);
                    }
                    data = ShellMysqlDataUtil.valueStandardization(column, data);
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
    public String selectClientCharacter() {
        String character = "";
        try {
            Connection conn = this.getConnManager().connection();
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
            e.printStackTrace();
        }
        return character;
    }

    @Override
    public boolean existPrimaryKey(String dbName, String schema, String tableName) {
        try {
            Connection connection = this.connection(dbName, schema);
            String sql = "SHOW INDEX FROM "
                    + DBUtil.wrap(dbName, tableName, this.dialect())
                    + " WHERE Key_name = 'PRIMARY'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            ResultSet resultSet = stmt.executeQuery();
            DBUtil.printMetaData(resultSet);
            boolean exist = resultSet.next();
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            return exist;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    // public ShellConnect getDbConnect() {
    //     return dbConnect;
    // }

    /**
     * 克隆表
     *
     * @param database      库名称
     * @param schema        模式名称
     * @param tableName     表名称
     * @param newTableName  新表名称
     * @param includeRecord 是否包含数据
     */
    public String cloneTable(String database, String schema, String tableName, String newTableName, boolean includeRecord) {
        String dbName = this.scopeOf(database, schema);
        // // 查询表
        // ShellTableSelectParam selectTableParam = new ShellTableSelectParam();
        // selectTableParam.setFull(true);
        // selectTableParam.setDbName(dbName);
        // selectTableParam.setTableName(tableName);
        // MysqlTable table = this.selectTable(selectTableParam);
        // 查询检查
        List<MysqlCheck> checks = this.selectChecks(dbName, null, tableName);
        // // 查询索引
        // DBObjects<MysqlIndex> indexes = this.indexes(dbName, tableName);
        // 查询触发器
        List<MysqlTrigger> triggers = this.selectTriggers(dbName, null, tableName);
        // 查询外键
        List<MysqlForeignKey> foreignKeys = this.selectForeignKeys(dbName, null, tableName);
        // // 查询字段
        // ShellColumnSelectParam selectColumnParam = new ShellColumnSelectParam();
        // selectColumnParam.setDbName(dbName);
        // selectColumnParam.setTableName(tableName);
        // DBColumns<MysqlColumn> columns = this.selectColumns(selectColumnParam);
        if (checks != null) {
            for (MysqlCheck check : checks) {
                check.setName(check.getName() + DBUtil.genCloneName());
                check.clearStatus();
                check.clearOriginalData();
                check.setCreated(true);
            }
        }
        if (triggers != null) {
            for (MysqlTrigger trigger : triggers) {
                trigger.setName(trigger.getName() + DBUtil.genCloneName());
                trigger.clearStatus();
                trigger.clearOriginalData();
                trigger.setCreated(true);
            }
        }
        // if (indexes != null) {
        //     for (MysqlIndex index : indexes) {
        //         index.setName(index.getName() + ShellMysqlUtil.genCloneName());
        //     }
        // }
        if (foreignKeys != null) {
            for (MysqlForeignKey foreignKey : foreignKeys) {
                foreignKey.setName(foreignKey.getName() + DBUtil.genCloneName());
                foreignKey.clearStatus();
                foreignKey.clearOriginalData();
                foreignKey.setCreated(true);
            }
        }
        try {
            Connection connection = this.connection(database, schema);

            // 克隆基本的表结构
            String sql = "CREATE TABLE " + DBUtil.wrap(dbName, newTableName, this.dialect())
                    + " LIKE " + DBUtil.wrap(dbName, tableName, this.dialect());
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
            MysqlTable table = new MysqlTable();
            table.setDbName(dbName);
            table.setName(newTableName);

            // 克隆表结构的检查、外键、触发器
            ShellTableAlertParam<MysqlTable> alertTableParam = new ShellTableAlertParam<>(table);
            alertTableParam.setTable(table);
            alertTableParam.setColumns(new DBColumns<>(this.selectColumns(new ShellColumnSelectParam(schema, schema, newTableName))));
            alertTableParam.setIndexes(DBIndexs.of(this.selectIndexes(new ShellIndexSelectParam(schema, schema, newTableName))));
            alertTableParam.setChecks(DBChecks.of(checks));
            alertTableParam.setTriggers(DBTriggers.of(triggers));
            alertTableParam.setForeignKeys(DBForeignKeys.of(foreignKeys));
            this.alertTable(alertTableParam);

            // 克隆数据
            if (includeRecord) {
                sql = "INSERT INTO " + DBUtil.wrap(dbName, newTableName, this.dialect())
                        + " SELECT * FROM " + DBUtil.wrap(dbName, tableName, this.dialect());
                this.printSql(sql);
                stmt = connection.prepareStatement(sql);
                stmt.execute();
                IOUtil.close(stmt);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return newTableName;
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 克隆表
     *
     * @param dbName        数据库
     * @param tableName     表名称
     * @param newTableName  新表名称
     * @param includeRecord 是否包含数据
     */
        /**
     * 克隆视图
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     */
    @Override
    public void cloneView(String database, String schema, String viewName, String newViewName) {
        String dbName = this.scopeOf(database, schema);
        String sql = this.showCreateView(dbName, null, viewName);
        try {
            sql = sql.replace("VIEW " + DBUtil.wrap(viewName, DBDialect.MYSQL), "VIEW " + DBUtil.wrap(newViewName, DBDialect.MYSQL));
            sql = sql.replace("VIEW " + DBUtil.wrap(dbName, viewName, DBDialect.MYSQL), "VIEW " + DBUtil.wrap(dbName, newViewName, DBDialect.MYSQL));
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 克隆视图
     *
     * @param dbName      数据库
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     */
        /**
     * 克隆函数
     *
     * @param database        库名称
     * @param schema          模式名称
     * @param functionName    函数名称
     * @param newFunctionName 新函数名称
     */
    @Override
    public void cloneFunction(String database, String schema, String functionName, String newFunctionName) {
        String dbName = this.scopeOf(database, schema);
        String sql = this.showCreateFunction(dbName, null, functionName);
        try {
            sql = sql.replace("FUNCTION " + DBUtil.wrap(functionName, DBDialect.MYSQL), "FUNCTION " + DBUtil.wrap(newFunctionName, DBDialect.MYSQL));
            sql = sql.replace("FUNCTION " + DBUtil.wrap(dbName, functionName, DBDialect.MYSQL), "FUNCTION " + DBUtil.wrap(dbName, newFunctionName, DBDialect.MYSQL));
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 克隆函数
     *
     * @param dbName          数据库
     * @param functionName    函数名称
     * @param newFunctionName 新函数名称
     */
        /**
     * 克隆过程
     *
     * @param database         库名称
     * @param schema           模式名称
     * @param procedureName    过程名称
     * @param newProcedureName 新过程名称
     */
    @Override
    public void cloneProcedure(String database, String schema, String procedureName, String newProcedureName) {
        String dbName = this.scopeOf(database, schema);
        String sql = this.showCreateProcedure(dbName, null, procedureName);
        try {
            sql = sql.replace("PROCEDURE " + DBUtil.wrap(procedureName, DBDialect.MYSQL), "PROCEDURE " + DBUtil.wrap(newProcedureName, DBDialect.MYSQL));
            sql = sql.replace("PROCEDURE " + DBUtil.wrap(dbName, procedureName, DBDialect.MYSQL), "PROCEDURE " + DBUtil.wrap(dbName, newProcedureName, DBDialect.MYSQL));
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 克隆过程
     *
     * @param dbName           数据库
     * @param procedureName    过程名称
     * @param newProcedureName 新过程名称
     */
        /**
     * 克隆事件
     *
     * @param database     库名称
     * @param schema       模式名称
     * @param eventName    事件名称
     * @param newEventName 新事件名称
     */
    public void cloneEvent(String database, String schema, String eventName, String newEventName) {
        String dbName = this.scopeOf(database, schema);
        String sql = this.showCreateEvent(dbName, eventName);
        try {
            sql = sql.replace("EVENT " + DBUtil.wrap(eventName, DBDialect.MYSQL), "EVENT " + DBUtil.wrap(newEventName, DBDialect.MYSQL));
            sql = sql.replace("EVENT " + DBUtil.wrap(dbName, eventName, DBDialect.MYSQL), "EVENT " + DBUtil.wrap(dbName, newEventName, DBDialect.MYSQL));
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 克隆事件
     *
     * @param dbName       数据库
     * @param eventName    事件名称
     * @param newEventName 新事件名称
     */
    public void cloneEvent(String dbName, String eventName, String newEventName) {
        this.cloneEvent(dbName, null, eventName, newEventName);
    }


    /**
     * 查询例程参数列表
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param routineName 例程名称
     * @param routineType 例程类型
     * @return 例程参数列表
     * @throws Exception 查询异常
     */
    public List<MysqlRoutineParam> listRoutineParam(String database, String schema, String routineName, String routineType) throws Exception {
        String dbName = this.scopeOf(database, schema);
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
            List<MysqlRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, routineType);
            statement.setString(2, dbName);
            statement.setString(3, routineName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                MysqlRoutineParam param = new MysqlRoutineParam();
                // param.setType(resultSet.getString("DATA_TYPE"));
                param.setName(resultSet.getString("PARAMETER_NAME"));
                param.setMode(resultSet.getString("PARAMETER_MODE"));
                param.setCollation(resultSet.getString("COLLATION_NAME"));
                param.setCharset(resultSet.getString("CHARACTER_SET_NAME"));
                param.setDtdIdentifier(resultSet.getString("DTD_IDENTIFIER"));
                params.add(param);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(params);
            return params;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return Collections.emptyList();
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询例程参数列表
     *
     * @param dbName      数据库名称
     * @param routineName 例程名称
     * @param routineType 例程类型
     * @return 例程参数列表
     * @throws Exception 查询异常
     */
    public List<MysqlRoutineParam> listRoutineParam(String dbName, String routineName,
                                                    String routineType) throws Exception {
        return this.listRoutineParam(dbName, null, routineName, routineType);
    }


    /**
     * 查询函数参数列表
     *
     * @param dbName       数据库名称
     * @param functionName 函数名称
     * @return 函数参数列表
     * @throws Exception 查询异常
     */
    public List<MysqlRoutineParam> listFunctionParam(String dbName, String functionName) throws Exception {
        return listRoutineParam(dbName, functionName, "FUNCTION");
    }

    /**
     * 查询过程参数列表
     *
     * @param dbName        数据库名称
     * @param procedureName 过程名称
     * @return 过程参数列表
     * @throws Exception 查询异常
     */
    public List<MysqlRoutineParam> listProcedureParam(String dbName, String procedureName) throws Exception {
        return listRoutineParam(dbName, procedureName, "PROCEDURE");
    }

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.dialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    @Override
    public void alertSequence(ShellSequenceAlertParam<?> param) {
        // 该方言不提供序列修改能力
    }

}
