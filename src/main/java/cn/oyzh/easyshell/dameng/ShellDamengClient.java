package cn.oyzh.easyshell.dameng;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.check.DamengCheck;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.dameng.column.DamengColumns;
import cn.oyzh.easyshell.dameng.column.DamengSelectColumnParam;
import cn.oyzh.easyshell.dameng.foreignKey.DamengForeignKey;
import cn.oyzh.easyshell.dameng.function.DamengAlertFunctionParam;
import cn.oyzh.easyshell.dameng.function.DamengCreateFunctionParam;
import cn.oyzh.easyshell.dameng.function.DamengFunction;
import cn.oyzh.easyshell.dameng.function.DamengSelectFunctionParam;
import cn.oyzh.easyshell.dameng.generator.function.DamengFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.function.DamengFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.procedure.DamengProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.procedure.DamengProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.sequence.DamengSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.sequence.DamengSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.table.DamengTableCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.view.DamengViewAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.view.DamengViewCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.index.DamengIndex;
import cn.oyzh.easyshell.dameng.procedure.DamengAlertProcedureParam;
import cn.oyzh.easyshell.dameng.procedure.DamengCreateProcedureParam;
import cn.oyzh.easyshell.dameng.procedure.DamengProcedure;
import cn.oyzh.easyshell.dameng.procedure.DamengSelectProcedureParam;
import cn.oyzh.easyshell.dameng.record.DamengDeleteRecordParam;
import cn.oyzh.easyshell.dameng.record.DamengInsertRecordParam;
import cn.oyzh.easyshell.dameng.record.DamengRecord;
import cn.oyzh.easyshell.dameng.record.DamengRecordFilter;
import cn.oyzh.easyshell.dameng.record.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.record.DamengSelectRecordParam;
import cn.oyzh.easyshell.dameng.record.DamengUpdateRecordParam;
import cn.oyzh.easyshell.dameng.routine.DamengRoutineParam;
import cn.oyzh.easyshell.dameng.schema.DamengSchema;
import cn.oyzh.easyshell.dameng.sequence.DamengAlertSequenceParam;
import cn.oyzh.easyshell.dameng.sequence.DamengCreateSequenceParam;
import cn.oyzh.easyshell.dameng.sequence.DamengSelectSequenceParam;
import cn.oyzh.easyshell.dameng.sequence.DamengSequence;
import cn.oyzh.easyshell.dameng.table.DamengAlertTableParam;
import cn.oyzh.easyshell.dameng.table.DamengCreateTableParam;
import cn.oyzh.easyshell.dameng.table.DamengSelectTableParam;
import cn.oyzh.easyshell.dameng.table.DamengTable;
import cn.oyzh.easyshell.dameng.trigger.DamengSelectTriggerParam;
import cn.oyzh.easyshell.dameng.trigger.DamengTrigger;
import cn.oyzh.easyshell.dameng.type.DamengTypeDefinition;
import cn.oyzh.easyshell.dameng.view.DamengAlertViewParam;
import cn.oyzh.easyshell.dameng.view.DamengCreateViewParam;
import cn.oyzh.easyshell.dameng.view.DamengSelectViewParam;
import cn.oyzh.easyshell.dameng.view.DamengView;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.index.ShellSelectIndexParam;
import cn.oyzh.easyshell.db.trigger.ShellSelectTriggerParam;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.db.type.ShellSelectTypeParam;
import cn.oyzh.easyshell.db.type.ShellTypeHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.dameng.ShellDamengExecuteResult;
import cn.oyzh.easyshell.query.dameng.ShellDamengExplainResult;
import cn.oyzh.easyshell.util.dameng.ShellDamengDataUtil;
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBConnConfig;
import cn.oyzh.fx.db.DBConnManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBIndexColumn;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 达梦数据库客户端封装，提供数据库连接、表/视图/函数/过程/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDamengClient implements ShellBaseClient, DBClient {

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

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellDamengConnManager();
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
     * 构造达梦客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellDamengClient(ShellConnect shellConnect) {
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
            JulLog.warn("Dameng client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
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
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "DM");
        connConfig.setHost(ip);
        connConfig.setPort(port);
        connConfig.setUser(this.shellConnect.getUser());
        connConfig.setPassword(this.shellConnect.getPassword());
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
            ex.printStackTrace();
            JulLog.warn("Dameng client close error.", ex);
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

    @Override
    public int tableSize(String schema) {
        int size = 0;
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ?";
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            if (resultSet.next()) {
                size = resultSet.getInt(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return size;
    }

    @Override
    public int viewSize(String schema) {
        int size = 0;
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT COUNT(*) FROM ALL_VIEWS WHERE OWNER = ?";
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            if (resultSet.next()) {
                size = resultSet.getInt(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return size;
    }

    /**
     * 执行SQL语句
     *
     * @param schema 模式名称
     * @param sql    SQL语句
     * @return 执行结果
     */
    public DBQueryResults<ShellDamengExecuteResult> executeSql(String schema, String sql) {
        DBQueryResults<ShellDamengExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DAMENG);
            List<String> list = parser.parseSql();
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellDamengExecuteResult result = new ShellDamengExecuteResult();
                result.setContent(execSql);
                try {
                    long startTime = System.nanoTime();
                    boolean isQuery = statement.execute(execSql);
                    if (isQuery) {
                        ResultSet resultSet = statement.getResultSet();
                        result.setFullColumn(parser.isFullColumn(sql));
                        result.parseResult(resultSet, connection, !parser.isSelect(sql));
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

    /**
     * 执行SQL语句
     *
     * @param sql SQL语句
     * @return 执行结果
     */
    public DBQueryResults<ShellDamengExecuteResult> executeSql(String sql) {
        return this.executeSql(null, sql);
    }

    @Override
    public int insertBatch(String schema, List<String> sqlList) {
        return this.insertBatch(schema, sqlList, false);
    }

    @Override
    public int procedureSize(String schema) {
        int size = 0;
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        ALL_OBJECTS
                    WHERE
                        OWNER = ?
                    AND
                        OBJECT_TYPE = 'PROCEDURE'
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return size;
    }

    @Override
    public int functionSize(String schema) {
        int size = 0;
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        ALL_OBJECTS
                    WHERE
                        OWNER = ?
                    AND
                        OBJECT_TYPE = 'FUNCTION'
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
    public void alertFunction(DamengAlertFunctionParam param) {
        try {
            Connection connection = this.getConnManager().connection(param.getSchema());
            Statement statement = connection.createStatement();
            String sql = DamengFunctionAlertSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询触发器列表
     *
     * @param schema 模式
     * @return 触发器列表
     */
    public List<DamengTrigger> selectTriggers(String schema) {
        DamengSelectTriggerParam param = new DamengSelectTriggerParam();
        param.setFull(true);
        param.setSchema(schema);
        return this.selectTriggers(param);
    }

    /**
     * 查询触发器列表
     *
     * @param schema    模式
     * @param tableName 表
     * @return 触发器列表
     */
    public List<DamengTrigger> selectTriggers(String schema, String tableName) {
        DamengSelectTriggerParam param = new DamengSelectTriggerParam();
        param.setFull(true);
        param.setSchema(schema);
        param.setTableName(tableName);
        return this.selectTriggers(param);
    }

    //    /**
    //     * 查询触发器列表
    //     *
    //     * @param param 参数
    //     * @return 触发器列表
    //     */
    //    public List<DamengTrigger> selectTriggers(DamengSelectTriggerParam param) {
    //        try {
    //            //            String sql = """
    //            //                        SELECT
    //            //                            a.TRIGGER_NAME, a.TRIGGERING_EVENT AS EVENT_MANIPULATION, a.TRIGGERING_TYPE AS TRIGGER_TYPE, a.TABLE_NAME AS EVENT_OBJECT_TABLE , dt.TRIGGER_BODY ACTION_STATEMENT
    //            //                        FROM
    //            //                            ALL_TRIGGERS a
    //            //                        LEFT JOIN
    //            //                            DBA_TRIGGERS dt
    //            //                        ON
    //            //                            dt.OWNER = a.OWNER
    //            //                        AND
    //            //                            dt.TABLE_NAME = a.TABLE_NAME
    //            //                        AND
    //            //                            dt.TRIGGER_NAME = a.TRIGGER_NAME
    //            //                        WHERE
    //            //                            A.OWNER = ?
    //            //                    """;
    //            String schema = param.getSchema();
    //            String sql = """
    //                        SELECT
    //                            A.TRIGGER_NAME,
    //                            A.TRIGGERING_TYPE AS TRIGGER_TYPE,
    //                            A.TABLE_NAME AS EVENT_OBJECT_TABLE,
    //                            A.TRIGGER_BODY AS ACTION_STATEMENT,
    //                            A.TRIGGERING_EVENT AS EVENT_MANIPULATION,
    //                            DBMS_METADATA.GET_DDL('TRIGGER', A.TRIGGER_NAME, A.OWNER) AS DLL
    //                        FROM
    //                            ALL_TRIGGERS A
    //                        WHERE
    //                            A.OWNER = ?
    //                    """;
    //            this.printSql(sql);
    //            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
    //            statement.setString(1, schema);
    //            ResultSet resultSet = statement.executeQuery();
    //            List<DamengTrigger> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                DamengTrigger trigger = new DamengTrigger();
    //                String name = resultSet.getString("TRIGGER_NAME");
    //                String type = resultSet.getString("TRIGGER_TYPE");
    //                String createDefinition = resultSet.getString("DLL");
    //                String definition = resultSet.getString("ACTION_STATEMENT");
    //                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
    //                String manipulation = resultSet.getString("EVENT_MANIPULATION");
    //                trigger.setName(name);
    //                trigger.setTableName(tableName);
    //                trigger.setCreateDefinition(createDefinition);
    //                trigger.setDefinition(ShellDamengHelper.fixTiggerDefinition(definition));
    //                trigger.setPolicy(type.contains("BEFORE") ? "BEFORE" : "AFTER", manipulation);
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
     * @param param 查询参数
     * @return 触发器列表
     */
    public DBObjects<DamengTrigger> selectTriggers(DamengSelectTriggerParam param) {
        try {
            //            String sql = """
            //                        SELECT
            //                            a.TRIGGER_NAME, a.TRIGGERING_EVENT AS EVENT_MANIPULATION, a.TRIGGERING_TYPE AS TRIGGER_TYPE, a.TABLE_NAME AS EVENT_OBJECT_TABLE , dt.TRIGGER_BODY ACTION_STATEMENT
            //                        FROM
            //                            ALL_TRIGGERS a
            //                        LEFT JOIN
            //                            DBA_TRIGGERS dt
            //                        ON
            //                            dt.OWNER = a.OWNER
            //                        AND
            //                            dt.TABLE_NAME = a.TABLE_NAME
            //                        AND
            //                            dt.TRIGGER_NAME = a.TRIGGER_NAME
            //                        WHERE
            //                            a.OWNER = ?
            //                        AND
            //                            a.TABLE_NAME = ?
            //                    """;
            String schema = param.getSchema();
            PreparedStatement statement;
            Connection connection = this.getConnManager().connection(schema);
            if (param.getTableName() == null) {
                String sql = """
                        SELECT
                            A.TRIGGER_NAME,
                            A.TRIGGERING_TYPE AS TRIGGER_TYPE,
                            A.TABLE_NAME AS EVENT_OBJECT_TABLE,
                            A.TRIGGER_BODY AS ACTION_STATEMENT,    
                            A.TRIGGERING_EVENT AS EVENT_MANIPULATION,
                            DBMS_METADATA.GET_DDL('TRIGGER', A.TRIGGER_NAME, A.OWNER) AS DLL
                        FROM
                            ALL_TRIGGERS A
                        WHERE
                            A.OWNER = ?
                        """;
                statement = connection.prepareStatement(sql);
                statement.setString(1, schema);
            } else {
                String sql = """
                        SELECT
                            A.TRIGGER_NAME, 
                            A.TRIGGERING_TYPE AS TRIGGER_TYPE, 
                            A.TABLE_NAME AS EVENT_OBJECT_TABLE,
                            A.TRIGGER_BODY AS ACTION_STATEMENT,   
                            A.TRIGGERING_EVENT AS EVENT_MANIPULATION, 
                            DBMS_METADATA.GET_DDL('TRIGGER', A.TRIGGER_NAME, A.OWNER) AS DLL
                        FROM
                            ALL_TRIGGERS A
                        WHERE
                            A.OWNER = ?
                        AND
                            A.TABLE_NAME = ?
                        """;
                this.printSql(sql);
                statement = connection.prepareStatement(sql);
                statement.setString(1, schema);
                statement.setString(2, param.getTableName());
            }
            ResultSet resultSet = statement.executeQuery();
            DBObjects<DamengTrigger> list = new DBObjects<>();
            while (resultSet.next()) {
                DamengTrigger trigger = new DamengTrigger();
                String name = resultSet.getString("TRIGGER_NAME");
                String type = resultSet.getString("TRIGGER_TYPE");
                String createDefinition = resultSet.getString("ACTION_STATEMENT");
                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
                String manipulation = resultSet.getString("EVENT_MANIPULATION");
                trigger.setName(name);
                trigger.setSchema(schema);
                trigger.setTableName(tableName);
                trigger.setCreateDefinition(createDefinition);
                trigger.setDefinition(ShellDamengHelper.fixTiggerDefinition(createDefinition));
                trigger.setPolicy(type.contains("BEFORE") ? "BEFORE" : "AFTER", manipulation);
                list.add(trigger);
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

    public List<DamengSequence> selectSequences(String schema) {
        DamengSelectSequenceParam param = new DamengSelectSequenceParam();
        param.setFull(true);
        param.setSchema(schema);
        return this.selectSequences(param);
    }

    /**
     * 查询序列列表
     *
     * @param param 查询参数
     * @return 触发器列表
     */
    public DBObjects<DamengSequence> selectSequences(DamengSelectSequenceParam param) {
        try {
            String schema = param.getSchema();
            PreparedStatement statement;
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                        SEQUENCE_OWNER,
                        SEQUENCE_NAME,
                        MIN_VALUE,
                        MAX_VALUE,
                        CACHE_SIZE,
                        CYCLE_FLAG,
                        ORDER_FLAG,
                        INCREMENT_BY,
                        LAST_NUMBER AS CURRENT_VALUE,
                        DBMS_METADATA.GET_DDL('SEQUENCE', SEQUENCE_NAME, SEQUENCE_OWNER) AS DLL
                    FROM
                        ALL_SEQUENCES
                    WHERE
                        SEQUENCE_OWNER = ?;
                    """;
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            DBObjects<DamengSequence> list = new DBObjects<>();
            while (resultSet.next()) {
                DamengSequence sequence = new DamengSequence();
                String name = resultSet.getString("SEQUENCE_NAME");
                String createDefinition = resultSet.getString("DLL");
                String cycleFlag = resultSet.getString("CYCLE_FLAG");
                String orderFlag = resultSet.getString("ORDER_FLAG");
                sequence.setName(name);
                sequence.setSchema(schema);
                sequence.setMinVal(ShellSequenceUtil.getBigInteger(resultSet, "MIN_VALUE"));
                sequence.setMaxVal(ShellSequenceUtil.getBigInteger(resultSet, "MAX_VALUE"));
                sequence.setCacheSize(ShellSequenceUtil.getBigInteger(resultSet, "CACHE_SIZE"));
                sequence.setCurrentVal(ShellSequenceUtil.getBigInteger(resultSet, "CURRENT_VALUE"));
                sequence.setIncrementBy(ShellSequenceUtil.getBigInteger(resultSet, "INCREMENT_BY"));
                sequence.setCreateDefinition(createDefinition);
                sequence.setCycle(StringUtil.equalsIgnoreCase("Y", cycleFlag));
                sequence.setOrder(StringUtil.equalsIgnoreCase("Y", orderFlag));
                list.add(sequence);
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
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version = "";
        try {
            Statement stmt = this.getConnManager().connection().createStatement();
            ResultSet resultSet = stmt.executeQuery("SELECT BUILD_VERSION FROM V$INSTANCE;");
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
            ResultSet resultSet = stmt.executeQuery("SELECT BANNER FROM V$VERSION;");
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

    //public void dropEvent(String schema, DamengEvent event) {
    //    try {
    //        String sql = "DROP EVENT " + DBUtil.wrap(event.getschema(), event.getName(), DBDialect.DAMENG);
    //        this.printSql(sql);
    //        Statement statement = this.getConnManager().connection(schema).createStatement();
    //        statement.executeUpdate(sql);
    //        IOUtil.close(statement);
    //    } catch (Exception ex) {
    //        ex.printStackTrace();
    //        throw new ShellException(ex);
    //    }
    //}

    //    public void createEvent(String schema, DamengEvent event) {
    //        try {
    //            String sql = DamengEventCreateSqlGenerator.generateSql(event);
    //            this.printSql(sql);
    //            Statement statement = this.getConnManager().connection(schema).createStatement();
    //            statement.executeUpdate(sql);
    //            IOUtil.close(statement);
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            throw new ShellException(ex);
    //        }
    //    }
    //
    //    public void alertEvent(String schema, DamengEvent event) {
    //        try {
    //            String sql = EventAlertSqlGenerator.generateSql(event);
    //            this.printSql(sql);
    //            Statement statement = this.getConnManager().connection(schema).createStatement();
    //            statement.executeUpdate(sql);
    //            IOUtil.close(statement);
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            throw new ShellException(ex);
    //        }
    //    }

    //    public DamengEvent selectEvent(String schema, String eventName) {
    //        try {
    //            Connection connection = this.connection(schema, null);
    //            String sql = """
    //                    SELECT
    //                        t1.ENABLED AS STATUS,
    //                        t1.JOB_ACTION AS ACTION,
    //                        t1.SCHEDULE_EXPR AS EXPR,
    //                    FROM
    //                        USER_SCHEDULER_JOBS t1
    //                    WHERE
    //                        t1.JOB_NAME = ?
    //                    """;
    //            this.printSql(sql);
    //            PreparedStatement statement = connection.prepareStatement(sql);
    //            statement.setString(1, eventName);
    //            ResultSet resultSet = statement.executeQuery();
    //            DBUtil.printMetaData(resultSet);
    //            DamengEvent event = new DamengEvent();
    //            while (resultSet.next()) {
    //                String expr = resultSet.getString("EXPR");
    //                String status = resultSet.getString("STATUS");
    //                String action = resultSet.getString("ACTION");
    //                event.setName(eventName);
    //                event.setStatus("TRUE".equalsIgnoreCase(status) ? "ENABLE" : "DISABLE");
    //                DamengHelper.parseJobExpr(expr, event);
    //                DamengHelper.parseJobAction(action, event);
    //            }
    //            IOUtil.close(resultSet);
    //            return event;
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            throw new ShellException(ex);
    //        }
    //    }

    //    public Integer eventSize(String schema) {
    //        int size = 0;
    //        try {
    //            Connection connection = this.connection(schema, null);
    //            String sql = """
    //                    SELECT
    //                        COUNT(*)
    //                    FROM
    //                        USER_SCHEDULER_JOBS
    //                    """;
    //            this.printSql(sql);
    //            PreparedStatement statement = connection.prepareStatement(sql);
    //            ResultSet resultSet = statement.executeQuery();
    //            DBUtil.printMetaData(resultSet);
    //            if (resultSet.next()) {
    //                size = resultSet.getInt(1);
    //            }
    //            IOUtil.close(resultSet);
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            throw new ShellException(ex);
    //        }
    //        return size;
    //    }

    //    public List<DamengEvent> events(String schema) {
    //        try {
    //            Connection connection = this.connection(schema, null);
    //            String sql = """
    //                    SELECT
    //                        t1.JOB_NAME AS NAME,
    //                        t1.ENABLED AS STATUS,
    //                        t1.JOB_ACTION AS ACTION,
    //                        t1.REPEAT_INTERVAL AS EXPR
    //                    FROM
    //                        USER_SCHEDULER_JOBS t1
    //                    """;
    //            this.printSql(sql);
    //            PreparedStatement statement = connection.prepareStatement(sql);
    //            ResultSet resultSet = statement.executeQuery();
    //            DBUtil.printMetaData(resultSet);
    //            List<DamengEvent> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                String name = resultSet.getString("NAME");
    //                String expr = resultSet.getString("EXPR");
    //                String status = resultSet.getString("STATUS");
    //                String action = resultSet.getString("ACTION");
    //                DamengEvent event = new DamengEvent();
    //                event.setName(name);
    //                event.setStatus("TRUE".equalsIgnoreCase(status) ? "ENABLE" : "DISABLE");
    //                DamengHelper.parseJobExpr(expr, event);
    //                DamengHelper.parseJobAction(action, event);
    //                list.add(event);
    //            }
    //            IOUtil.close(resultSet);
    //            return list;
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            throw new ShellException(ex);
    //        }
    //    }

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
            ex.printStackTrace();
        }
        return false;
    }

    /**
     * 是否支持检查约束特性
     *
     * @return 支持返回true，否则返回false
     */
    public boolean isSupportCheckFeature() {
        return this.isSupportFeature(DBFeature.CHECK);
    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        ResultSet rs = statement.getGeneratedKeys();
        Long newId = null;
        if (rs.next()) {
            newId = rs.getLong(1);
        } else {
            Connection connection = statement.getConnection();
            IOUtil.close(statement);
            String sql = "SELECT @@IDENTITY FROM DUAL";
            statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            if (resultSet.next()) {
                newId = resultSet.getLong(1);
            }
        }
        IOUtil.close(statement);
        IOUtil.close(rs);
        return newId;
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
            String sql = "SELECT $SEQ.CURRVAL FROM DUAL".replace("$SEQ", column.getSequenceName());
            statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            if (resultSet.next()) {
                return resultSet.getLong(1);
            }
        }
        return null;
    }

    //    public boolean isSupportEventFeature() {
    //        return this.isSupportFeature(DBFeature.EVENT);
    //    }

    /**
     * 查询表列表(完整信息)
     *
     * @param schema 模式名称
     * @return 表列表
     */
    public List<DamengTable> selectTables(String schema) {
        DamengSelectTableParam param = new DamengSelectTableParam();
        param.setFull(true);
        param.setSchema(schema);
        return this.selectTables(param);
    }

    /**
     * 查询表列表(简要信息)
     *
     * @param schema 模式名称
     * @return 表列表
     */
    public List<DamengTable> selectTablesSimple(String schema) {
        DamengSelectTableParam param = new DamengSelectTableParam();
        param.setFull(false);
        param.setSchema(schema);
        return this.selectTables(param);
    }

    @Override
    public List<DamengTypeDefinition> selectTypes(String schema) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            List<DamengTypeDefinition> types = new ArrayList<>();
            String sql = """
                    SELECT OBJECT_NAME, OBJECT_TYPE
                    FROM ALL_OBJECTS
                    WHERE OWNER = ?
                      AND OBJECT_TYPE IN ('CLASS', 'TYPE')
                    ORDER BY OBJECT_ID
                    """;
            this.printSql(sql);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    Set<String> names = new HashSet<>();
                    while (resultSet.next()) {
                        String name = resultSet.getString(1);
                        if (StringUtil.isBlank(name) || !names.add(name.toUpperCase())) {
                            continue;
                        }
                        DamengTypeDefinition type = new DamengTypeDefinition();
                        type.setName(name);
                        type.setObjectType(resultSet.getString(2));
                        types.add(type);
                    }
                }
            }
            for (DamengTypeDefinition type : types) {
                type.setCreateDefinition(this.showCreateType(connection, schema, type));
            }
            this.collectTypeDependencies(types);
            return sortTypes(types);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询创建类型语句
     *
     * @param connection 连接
     * @param schema     模式名称
     * @param type       类型
     * @return 创建语句
     */
    private String showCreateType(Connection connection, String schema, DamengTypeDefinition type) {
        try {
            String sql = "SELECT DBMS_METADATA.GET_DDL(?, ?, ?) FROM DUAL";
            this.printSql(sql);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, type.getObjectType());
                statement.setString(2, type.getName());
                statement.setString(3, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    String definition = resultSet.next() ? resultSet.getString(1) : "";
                    return StringUtil.isBlank(definition) ? "" : definition.strip();
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 收集类型之间的依赖关系
     *
     * @param types 类型列表
     */
    private void collectTypeDependencies(List<DamengTypeDefinition> types) {
        for (DamengTypeDefinition type : types) {
            String definition = type.getCreateDefinition();
            if (StringUtil.isBlank(definition)) {
                continue;
            }
            for (DamengTypeDefinition dependency : types) {
                if (type == dependency) {
                    continue;
                }
                String dependencyName = dependency.getName().toUpperCase();
                if (containsTypeReference(definition, dependency.getName())
                        && !type.getDependencies().contains(dependencyName)) {
                    type.getDependencies().add(dependencyName);
                }
            }
        }
    }

    /**
     * 判断定义中是否引用了指定类型
     *
     * @param definition 定义
     * @param typeName   类型名称
     * @return 结果
     */
    private static boolean containsTypeReference(String definition, String typeName) {
        if (StringUtil.isBlank(typeName)) {
            return false;
        }
        if (definition.contains("\"" + typeName + "\"")) {
            return true;
        }
        Pattern pattern = Pattern.compile("(?i)(?<![\\p{L}\\p{N}_$])"
                + Pattern.quote(typeName) + "(?![\\p{L}\\p{N}_$])");
        return pattern.matcher(definition).find();
    }

    /**
     * 按依赖顺序排列类型
     *
     * @param types 类型列表
     * @return 排序后的类型列表
     */
    private static List<DamengTypeDefinition> sortTypes(List<DamengTypeDefinition> types) {
        Map<String, DamengTypeDefinition> typeMap = new LinkedHashMap<>();
        for (DamengTypeDefinition type : types) {
            typeMap.put(type.getName().toUpperCase(), type);
        }
        List<DamengTypeDefinition> result = new ArrayList<>(types.size());
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (DamengTypeDefinition type : types) {
            sortType(type, typeMap, visited, visiting, result);
        }
        return result;
    }

    private static void sortType(DamengTypeDefinition type, Map<String, DamengTypeDefinition> typeMap,
                                 Set<String> visited, Set<String> visiting, List<DamengTypeDefinition> result) {
        String name = type.getName().toUpperCase();
        if (visited.contains(name) || visiting.contains(name)) {
            return;
        }
        visiting.add(name);
        for (String dependency : type.getDependencies()) {
            DamengTypeDefinition referenced = typeMap.get(dependency);
            if (referenced != null) {
                sortType(referenced, typeMap, visited, visiting, result);
            }
        }
        visiting.remove(name);
        if (visited.add(name)) {
            result.add(type);
        }
    }

    /**
     * 查询表列表
     *
     * @param param 查询参数
     * @return 表列表
     */
    public List<DamengTable> selectTables(DamengSelectTableParam param) {
        try {
            String schema = param.getSchema();
            List<DamengTable> tables = new ArrayList<>();
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT 
                        T.TABLE_NAME,
                        C.COMMENTS AS "TABLE_COMMENT",
                        T.TABLESPACE_NAME AS "TABLE_SPACE",
                        DBMS_METADATA.GET_DDL('TABLE', T.TABLE_NAME, T.OWNER) AS "DLL"
                    FROM 
                        ALL_TABLES T 
                    LEFT JOIN 
                        ALL_TAB_COMMENTS C 
                    ON 
                        T.OWNER = C.OWNER 
                    AND 
                        T.TABLE_NAME = C.TABLE_NAME 
                    WHERE 
                        T.OWNER = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                DamengTable table = new DamengTable();
                String tableName = resultSet.getString("TABLE_NAME");
                String createDefinition = resultSet.getString("DLL");
                String tableSpace = resultSet.getString("TABLE_SPACE");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                table.setSchema(schema);
                table.setName(tableName);
                table.setComment(tableComment);
                table.setTableSpace(tableSpace);
                table.setCreateDefinition(createDefinition);
                tables.add(table);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(tables);
            return tables;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    //    public List<DamengTable> selectTablesSimple(String schema) {
    //        try {
    //            List<DamengTable> tables = new ArrayList<>();
    //            Connection connection = this.getConnManager().connection(schema);
    //            String sql = """
    //                        SELECT
    //                            T.TABLE_NAME, T.TABLESPACE_NAME AS "TABLE_SPACE"
    //                        FROM
    //                            ALL_TABLES T
    //                        WHERE
    //                            T.OWNER = ?
    //                    """;
    //            this.printSql(sql);
    //            PreparedStatement statement = connection.prepareStatement(sql);
    //            statement.setString(1, schema);
    //            ResultSet resultSet = statement.executeQuery();
    //            DBUtil.printMetaData(resultSet);
    //            while (resultSet.next()) {
    //                DamengTable table = new DamengTable();
    //                String tableName = resultSet.getString("TABLE_NAME");
    //                String tableSpace = resultSet.getString("TABLE_SPACE");
    //                table.setschema(schema);
    //                table.setName(tableName);
    //                table.setTableSpace(tableSpace);
    //                tables.add(table);
    //            }
    //            IOUtil.close(resultSet);
    //            IOUtil.close(statement);
    //            return tables;
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            throw new ShellException(ex);
    //        }
    //    }

    /**
     * 查询字段列表
     *
     * @param param 查询参数
     * @return 字段列表
     */
    public List<DamengColumn> selectColumns(DamengSelectColumnParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DamengColumns columns = new DamengColumns();
            String sql;
            //            if (this.isDbaRole()) {
            //                sql = """
            //                        SELECT
            //                            C.COLUMN_ID AS "POSITION",
            //                            C.COLUMN_NAME AS "Field",
            //                            C.DATA_SCALE AS "DATA_SCALE",
            //                            C.DATA_LENGTH AS "DATA_LENGTH",
            //                            CASE WHEN C.NULLABLE='Y' THEN 'YES' ELSE 'NO' END AS "Null",
            //                            C.DATA_TYPE AS "Type",
            //                            CC.COMMENT$ AS "Comment",
            //                            C.DATA_DEFAULT AS "Default",
            //                            CASE WHEN CONS.COLUMN_NAME IS NOT NULL THEN 'PRI' ELSE '' END AS "Key"
            //                        FROM
            //                            ALL_TAB_COLUMNS C
            //                        LEFT JOIN
            //                            SYS.SYSCOLUMNCOMMENTS CC
            //                        ON
            //                            C.OWNER = CC.SCHNAME
            //                        AND
            //                            C.TABLE_NAME = CC.TVNAME
            //                        AND
            //                            C.COLUMN_NAME = CC.COLNAME
            //                        LEFT JOIN
            //                            ALL_CONS_COLUMNS CONS
            //                        ON
            //                            C.OWNER = CONS.OWNER
            //                        AND
            //                            C.TABLE_NAME = CONS.TABLE_NAME
            //                        AND
            //                            C.COLUMN_NAME = CONS.COLUMN_NAME
            //                        AND
            //                            EXISTS (SELECT 1 FROM ALL_CONSTRAINTS AC WHERE AC.OWNER=CONS.OWNER AND AC.CONSTRAINT_NAME=CONS.CONSTRAINT_NAME AND AC.CONSTRAINT_TYPE='P')
            //                        WHERE
            //                            C.OWNER = ?
            //                        AND
            //                            C.TABLE_NAME = ?
            //                        """;
            //            } else {
            sql = """
                    SELECT
                        C.DATA_TYPE AS "Type",
                        C.COLUMN_NAME AS "Field",
                        CC.COMMENTS AS "Comment",
                        C.COLUMN_ID AS "POSITION",
                        C.DATA_DEFAULT AS "Default",
                        C.DATA_SCALE AS "DATA_SCALE",
                        C.DATA_LENGTH AS "DATA_LENGTH",
                        CASE WHEN C.NULLABLE = 'Y' THEN 'YES' ELSE 'NO' END AS "Null",
                        CASE WHEN CONS.COLUMN_NAME IS NOT NULL THEN 'PRI' ELSE '' END AS "Key"
                    FROM
                        ALL_TAB_COLUMNS C
                    LEFT JOIN
                        ALL_COL_COMMENTS CC
                    ON
                        C.OWNER = CC.SCHEMA_NAME
                    AND
                        C.TABLE_NAME = CC.TABLE_NAME
                    AND
                        C.COLUMN_NAME = CC.COLUMN_NAME
                    LEFT JOIN
                        ALL_CONS_COLUMNS CONS
                    ON
                        C.OWNER = CONS.OWNER
                    AND
                        C.TABLE_NAME = CONS.TABLE_NAME
                    AND
                        C.COLUMN_NAME = CONS.COLUMN_NAME
                    AND
                        EXISTS (SELECT 1 FROM ALL_CONSTRAINTS AC WHERE AC.OWNER = CONS.OWNER AND AC.CONSTRAINT_NAME = CONS.CONSTRAINT_NAME AND AC.CONSTRAINT_TYPE = 'P')
                    WHERE
                        C.OWNER = ?
                    AND
                        C.TABLE_NAME = ?
                    """;
            //            }
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            //            DatabaseMetaData metaData = connection.getMetaData();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                String key = resultSet.getString("Key");
                String type = resultSet.getString("Type");
                String field = resultSet.getString("Field");
                Object def = resultSet.getObject("Default");
                int position = resultSet.getInt("POSITION");
                String nullable = resultSet.getString("Null");
                int dataScale = resultSet.getInt("DATA_SCALE");
                String comment = resultSet.getString("Comment");
                int dataLength = resultSet.getInt("DATA_LENGTH");
                // 自动递增
                //                Boolean autoIncrement = null;
                //                ResultSet rs = metaData.getColumns(null, schema, tableName, field);
                //                if (rs.next()) {
                //                    String is_autoincrement = rs.getString("IS_AUTOINCREMENT");
                //                    autoIncrement = StringUtil.equalsIgnoreCase("YES", is_autoincrement);
                //                }
                //                IOUtil.close(rs);
                DamengColumn column = new DamengColumn();
                column.parseKey(key);
                column.setName(field);
                column.setSize(dataLength);
                column.setDigits(dataScale);
                column.setType(type);
                column.setSchema(schema);
                column.setComment(comment);
                column.setDefaultValue(def);
                column.setPosition(position);
                column.setTableName(tableName);
                column.setNullable("yes".equalsIgnoreCase(nullable));
                columns.add(column);
            }
            IOUtil.close(resultSet);
            // 达梦字段字典不区分默认值表达式和虚列表达式，结合建表语句识别。
            String createSql = "";
            try {
                createSql = this.showCreateTable(schema, tableName);
            } catch (Exception ignored) {
                // 视图等对象没有表 DDL，不影响字段读取。
            }
            for (DamengColumn column : columns) {
                boolean generated = ShellDamengHelper.isGeneratedColumn(createSql, column.getName());
                column.setGenerated(generated);
                if (generated) {
                    String expression = column.getDefaultValueString();
                    if (StringUtil.isBlank(expression)) {
                        expression = ShellDamengHelper.extractGeneratedExpression(
                                createSql, column.getName());
                    }
                    column.setGeneratedExpression(expression);
                }
            }
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, tableName, columns, false);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            ex.printStackTrace();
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
     * @throws SQLException 异常
     */
    private void initAutoIncrement(Connection connection, String schema, String name, DamengColumns columns, boolean isView) throws SQLException {
        // 判断自增
        DatabaseMetaData dbmd = connection.getMetaData();
        ResultSet resultSet = dbmd.getColumns(null, schema, name, null);
        DBUtil.printMetaData(resultSet);
        while (resultSet.next()) {
            String columnName = resultSet.getString("COLUMN_NAME");
            String isNullable = resultSet.getString("IS_NULLABLE");
            String isAutoIncrement = resultSet.getString("IS_AUTOINCREMENT");
            String typeName = resultSet.getString("TYPE_NAME");
            boolean isIdentity = !StringUtil.equalsIgnoreCase(isNullable, "YES") && StringUtil.equalsIgnoreCase(isAutoIncrement, "YES");
            DamengColumn column = columns.column(columnName);
            if (column != null && StringUtil.startWithIgnoreCase(column.getType(), "CLASS")
                    && StringUtil.isNotBlank(typeName)) {
                // ALL_TAB_COLUMNS对用户自定义类型只返回内部CLASS编号。
                column.typeProperty().set(typeName.toUpperCase());
            }
            if (column != null && isIdentity) {
                column.setAutoIncrement(isIdentity);
                if (!isView) {
                    try {
                        String ddl = this.showCreateTable(schema, name);
                        if (ddl.toUpperCase().contains("IDENTITY")) {
                            column.setAutoIncrementType("IDENTITY");
                        } else if (ddl.toUpperCase().contains("AUTO_INCREMENT")) {
                            column.setAutoIncrementType("AUTO_INCREMENT");
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            }
        }
        IOUtil.close(resultSet);
    }

    /**
     * 查询记录列表
     *
     * @param param 查询参数
     * @return 记录列表
     */
    public List<DamengRecord> selectRecords(DamengSelectRecordParam param) {
        try {
            Connection connection = this.getConnManager().connection(param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), DBDialect.DAMENG));
            String filterCondition = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            if (param.hasPageControl()) {
                builder.append(" OFFSET ")
                        .append(param.getStart())
                        .append(" ROWS FETCH NEXT ")
                        .append(param.getLimit())
                        .append(" ROWS ONLY");
            }
            String sql = builder.toString();
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            List<DamengRecord> records = new ArrayList<>();
            List<DamengColumn> columns;
            if (param.getColumns() != null) {
                columns = param.getColumns();
            } else {
                columns = ShellDamengHelper.parseColumns(resultSet);
            }
            while (resultSet.next()) {
                DamengRecord record = new DamengRecord(columns, param.isReadonly());
                for (DamengColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    //                    // 获取几何值
                    //                    if (column.supportGeometry()) {
                    //                        data = DamengHelper.getGeometryString(connection, data);
                    //                    }
                    data = ShellDamengDataUtil.valueStandardization(column, data);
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
     * 查询记录总数
     *
     * @param param 查询参数
     * @return 记录总数
     */
    public long selectRecordCount(DamengSelectRecordParam param) {
        long count = 0;
        try {
            Connection connection = this.getConnManager().connection(param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), DBDialect.DAMENG));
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
     * 新增记录
     *
     * @param param 新增参数
     * @return 受影响的行数
     */
    public int insertRecord(DamengInsertRecordParam param) {
        if (param == null || param.getRecord() == null) {
            return 0;
        }
        try {
            StringBuilder builder = new StringBuilder();
            builder.append("INSERT INTO ")
                    .append(DBUtil.wrap(param.getSchema(), param.getTableName(), DBDialect.DAMENG))
                    .append("(");
            List<String> columnNames = new ArrayList<>(param.getRecord().columns());
            for (String column : columnNames) {
                // 序列
                if (param.getRecord().isDefaultValueSequence(column)) {
                    continue;
                }
                builder.append(DBUtil.wrap(column, DBDialect.DAMENG)).append(",");
            }
            StringUtil.deleteLast(builder);
            builder.append(")");
            builder.append(" VALUES(");
            for (String column : columnNames) {
                // 序列
                if (param.getRecord().isDefaultValueSequence(column)) {
                    continue;
                }
                String complexLiteral = complexLiteral(param.getRecord(), column);
                if (complexLiteral != null) {
                    builder.append(complexLiteral).append(",");
                } else {
                    builder.append("?,");
                }
            }
            StringUtil.deleteLast(builder);
            builder.append(")");
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(param.getSchema());
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            int index = 1;
            for (String column : columnNames) {
                // 序列
                if (param.getRecord().isDefaultValueSequence(column)
                        || complexLiteral(param.getRecord(), column) != null) {
                    continue;
                }
                DBUtil.setVal(statement, param.getRecord().value(column), index++);
            }
            int count = statement.executeUpdate();
            DamengRecordPrimaryKey primaryKey = param.getPrimaryKey();
            // 处理自动递增值
            if (primaryKey != null) {
                Long newId;
                // 正常主键
                if (primaryKey.shouldReturnData()) {
                    newId = this.getGeneratedKeys(statement);
                } else {// 处理序列值
                    newId = this.getSequenceCurrVal(statement, primaryKey.getColumn());
                    primaryKey.setData(newId);
                }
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
     * @param param 删除参数
     * @return 受影响的行数
     */
    public int deleteRecord(DamengDeleteRecordParam param) {
        try {
            int updateCount;
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.getConnManager().connection(schema);
            StringBuilder builder = new StringBuilder();
            builder.append("DELETE FROM ")
                    .append(DBUtil.wrap(schema, tableName, DBDialect.DAMENG))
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
                        builder.append(DBUtil.wrap(colName, DBDialect.DAMENG))
                                .append(" = ?");
                    } else {
                        builder.append(DBUtil.wrap(colName, DBDialect.DAMENG))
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
                DamengRecordPrimaryKey primaryKey = param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DAMENG))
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
     * 修改记录
     *
     * @param param 修改参数
     * @return 受影响的行数
     */
    public int updateRecord(DamengUpdateRecordParam param) {
        try {
            int updateCount;
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DBRecordData recordData = param.getUpdateRecord();
            List<String> updateColumns = new ArrayList<>(recordData.columns());
            StringBuilder builder = new StringBuilder();
            builder.append("UPDATE ")
                    .append(DBUtil.wrap(schema, tableName, DBDialect.DAMENG))
                    .append(" SET ");
            for (String column : updateColumns) {
                builder.append(DBUtil.wrap(column, DBDialect.DAMENG)).append(" = ");
                String complexLiteral = complexLiteral(recordData, column);
                if (complexLiteral != null) {
                    builder.append(complexLiteral).append(",");
                } else {
                    builder.append("?,");
                }
            }
            builder.deleteCharAt(builder.length() - 1);
            builder.append(" WHERE ");
            Connection connection = this.getConnManager().connection(schema);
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
                    Object value = originalRecordData.value(column);
                    String complexLiteral = complexLiteral(originalRecordData, column);
                    if (complexLiteral != null) {
                        builder.append(DBUtil.wrap(column, DBDialect.DAMENG))
                                .append(" = ").append(complexLiteral);
                    } else if (value == null) {
                        builder.append(DBUtil.wrap(column, DBDialect.DAMENG)).append(" IS NULL");
                    } else {
                        builder.append(DBUtil.wrap(column, DBDialect.DAMENG)).append(" = ?");
                    }
                }
                builder.append(" LIMIT 1");
                int index = 1;
                String sql = builder.toString();
                this.printSql(sql);
                PreparedStatement statement = connection.prepareStatement(sql);
                // 设置值
                for (String colName : updateColumns) {
                    if (complexLiteral(recordData, colName) == null) {
                        DBUtil.setVal(statement, recordData.value(colName), index++);
                    }
                }
                // 设置参数
                for (String colName : originalColumns) {
                    Object value = originalRecordData.value(colName);
                    if (value != null && complexLiteral(originalRecordData, colName) == null) {
                        DBUtil.setVal(statement, value, index++);
                    }
                }
                updateCount = DBUtil.executeUpdate(statement);
                IOUtil.close(statement);
            } else {
                DamengRecordPrimaryKey primaryKey = param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DAMENG)).append(" = ?");
                builder.append(" LIMIT 1");
                String sql = builder.toString();
                DBUtil.printInfo(sql, recordData);
                PreparedStatement statement = connection.prepareStatement(sql);
                int index = 1;
                // 设置值
                for (String colName : updateColumns) {
                    if (complexLiteral(recordData, colName) == null) {
                        DBUtil.setVal(statement, recordData.value(colName), index++);
                    }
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
     * 是否使用达梦用户自定义类型构造表达式直接拼接 SQL。
     *
     * @param recordData 记录数据
     * @param columnName 字段名称
     * @return 结果
     */
    private static String complexLiteral(DBRecordData recordData, String columnName) {
        DBColumn column = recordData.column(columnName);
        if (column instanceof DamengColumn damengColumn) {
            return ShellDamengDataUtil.complexLiteral(
                    damengColumn, recordData.value(columnName));
        }
        return null;
    }

    /**
     * 查询建表语句
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 建表语句
     */
    public String showCreateTable(String schema, String tableName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT DBMS_METADATA.GET_DDL('TABLE', ?) FROM DUAL";
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, tableName);
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString(1);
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
     * 查询建视图语句
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 建视图语句
     */
    public String showCreateView(String schema, String viewName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT DBMS_METADATA.GET_DDL('VIEW', ?) FROM DUAL";
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, viewName);
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString(1);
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
     * 查询建函数语句
     *
     * @param schema       模式名称
     * @param functionName 函数名称
     * @return 建函数语句
     */
    public String showCreateFunction(String schema, String functionName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT DBMS_METADATA.GET_DDL('FUNCTION', ?) FROM DUAL";
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, functionName);
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString(1);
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
     * 查询建序列语句
     *
     * @param schema       模式名称
     * @param sequenceName 序列名称
     * @return 建函数语句
     */
    public String showCreateSequence(String schema, String sequenceName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT DBMS_METADATA.GET_DDL('SEQUENCE', ?) FROM DUAL";
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, sequenceName);
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString(1);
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
     * 查询建过程语句
     *
     * @param schema        模式名称
     * @param procedureName 过程名称
     * @return 建过程语句
     */
    public String showCreateProcedure(String schema, String procedureName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT DBMS_METADATA.GET_DDL('PROCEDURE', ?) FROM DUAL";
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, procedureName);
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString(1);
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
     * 查询建触发器语句
     *
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @return 建触发器语句
     */
    public String showCreateTrigger(String schema, String triggerName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT DBMS_METADATA.GET_DDL('TRIGGER', ?) FROM DUAL";
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, triggerName);
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString(1);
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
     * 查询表空间列表
     *
     * @return 表空间列表
     */
    public List<String> tableSpaces() {
        try {
            List<String> engines = new ArrayList<>();
            String sql;
            //            if (this.isDbaRole()) {
            //                sql = "SELECT TABLESPACE_NAME FROM DBA_TABLESPACES WHERE STATUS = 0";
            //            } else {
            sql = "SELECT NAME AS TABLESPACE_NAME FROM V$TABLESPACE WHERE STATUS$ = 0";
            //            }
            this.printSql(sql);
            Statement statement = this.getConnManager().connection().createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                engines.add(resultSet.getString(1));
            }
            IOUtil.close(statement);
            return engines;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<DamengSchema> selectSchemas() {
        try {
            Statement statement = this.getConnManager().connection().createStatement();
            // 查询当前用户有权限访问的schema：优先显示有对象的schema，也包含当前用户自己的schema
            //            String sql = """
            //                    SELECT DISTINCT OWNER FROM ALL_OBJECTS
            //                    UNION
            //                    SELECT USERNAME FROM ALL_USERS
            //                    ORDER BY 1
            //                    """;

            List<DamengSchema> list = new ArrayList<>();
            String sql;
            //            if (this.isDbaRole()) {
            //                sql = "SELECT * FROM SYSOBJECTS WHERE TYPE$ = 'SCH'";
            //            } else {
            sql = "SELECT DISTINCT OBJECT_NAME FROM ALL_OBJECTS WHERE OBJECT_TYPE = 'SCH'";
            //                sql = "SELECT SF_GET_SCHEMA_NAME_BY_ID(CURRENT_SCHID);";
            //            }
            this.printSql(sql);
            ResultSet resultSet = statement.executeQuery(sql);
            while (resultSet.next()) {
                DamengSchema schema = new DamengSchema();
                String name = resultSet.getString(1);
                schema.setName(name);
                list.add(schema);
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
     * 查询模式信息
     *
     * @param schema 模式名称
     * @return 模式对象
     */
    public DamengSchema schema(String schema) {
        try {
            DamengSchema dbSchema = new DamengSchema();
            dbSchema.setName(schema);
            return dbSchema;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询表信息(完整信息)
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 表对象
     */
    public DamengTable selectTable(String schema, String tableName) {
        DamengSelectTableParam param = new DamengSelectTableParam();
        param.setFull(true);
        param.setSchema(schema);
        param.setTableName(tableName);
        return this.selectTable(param);
    }

    /**
     * 查询表信息(简要信息)
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 表对象
     */
    public DamengTable selectTableSimple(String schema, String tableName) {
        DamengSelectTableParam param = new DamengSelectTableParam();
        param.setFull(false);
        param.setSchema(schema);
        param.setTableName(tableName);
        return this.selectTable(param);
    }

    /**
     * 查询表信息
     *
     * @param param 查询参数
     * @return 表对象
     */
    public DamengTable selectTable(DamengSelectTableParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DamengTable table = new DamengTable();
            table.setSchema(schema);
            table.setName(tableName);
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT 
                        C.COMMENTS AS "TABLE_COMMENT",
                        T.TABLESPACE_NAME AS "TABLE_SPACE",
                        DBMS_METADATA.GET_DDL('TABLE', T.TABLE_NAME, T.OWNER) AS "DLL"
                    FROM 
                        ALL_TABLES T 
                    LEFT JOIN 
                        ALL_TAB_COMMENTS C
                    ON 
                        T.OWNER = C.OWNER 
                    AND 
                        T.TABLE_NAME = C.TABLE_NAME 
                    WHERE 
                        T.OWNER = ? 
                    AND 
                        T.TABLE_NAME = ?    
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                String createDefinition = resultSet.getString("DLL");
                String tableSpace = resultSet.getString("TABLE_SPACE");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                table.setComment(tableComment);
                table.setTableSpace(tableSpace);
                table.setCreateDefinition(createDefinition);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return table;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询视图信息(完整信息)
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 视图对象
     */
    public DamengView selectView(String schema, String viewName) {
        DamengSelectViewParam param = new DamengSelectViewParam();
        param.setFull(true);
        param.setSchema(schema);
        param.setViewName(viewName);
        return this.selectView(param);
    }

    /**
     * 查询视图信息(简要信息)
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 视图对象
     */
    public DamengView selectViewSimple(String schema, String viewName) {
        DamengSelectViewParam param = new DamengSelectViewParam();
        param.setFull(false);
        param.setSchema(schema);
        param.setViewName(viewName);
        return this.selectView(param);
    }

    /**
     * 查询视图信息
     *
     * @param param 查询参数
     * @return 视图对象
     */
    public DamengView selectView(DamengSelectViewParam param) {
        try {
            String schema = param.getSchema();
            String viewName = param.getViewName();
            String sql;
            sql = """
                    SELECT 
                        V.VIEW_NAME,
                        V.READ_ONLY,
                        V.TEXT AS DEFINITION,
                        C.COMMENTS AS TABLE_COMMENT,
                        DBMS_METADATA.GET_DDL('VIEW', V.VIEW_NAME, V.OWNER) AS "DLL"
                    FROM 
                        ALL_VIEWS V
                    LEFT JOIN 
                        ALL_TAB_COMMENTS C 
                    ON 
                        V.OWNER = C.OWNER
                    AND 
                        V.VIEW_NAME = C.TABLE_NAME 
                    WHERE 
                        V.OWNER = ?
                    AND
                        V.VIEW_NAME = ?
                    """;
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            DamengView view = new DamengView();
            while (resultSet.next()) {
                String name = resultSet.getString("VIEW_NAME");
                String readOnly = resultSet.getString("READ_ONLY");
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (readOnly == null) {
                    readOnly = ShellDamengHelper.getViewReadOnly(connection, schema, viewName);
                }
                if (readOnly == null) {
                    readOnly = StringUtil.containsIgnoreCase(createDefinition, "WITH READ ONLY;") ? "Y" : "N";
                }
                view.setName(name);
                view.setSchema(schema);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setCreateDefinition(createDefinition);
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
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
     * 查询视图列表(完整信息)
     *
     * @param schema 模式名称
     * @return 视图列表
     */
    public List<DamengView> selectViews(String schema) {
        DamengSelectViewParam param = new DamengSelectViewParam();
        param.setFull(true);
        param.setSchema(schema);
        return this.selectViews(param);
    }

    /**
     * 查询视图列表(简要信息)
     *
     * @param schema 模式名称
     * @return 视图列表
     */
    public List<DamengView> selectViewsSimple(String schema) {
        DamengSelectViewParam param = new DamengSelectViewParam();
        param.setFull(false);
        param.setSchema(schema);
        return this.selectViews(param);
    }

    /**
     * 查询视图列表
     *
     * @param param 查询参数
     * @return 视图列表
     */
    public List<DamengView> selectViews(DamengSelectViewParam param) {
        try {
            String schema = param.getSchema();
            List<DamengView> list = new ArrayList<>();
            String sql = """
                    SELECT 
                        V.VIEW_NAME, 
                        V.READ_ONLY, 
                        V.TEXT AS DEFINITION,
                        C.COMMENTS AS TABLE_COMMENT,
                        DBMS_METADATA.GET_DDL('VIEW', V.VIEW_NAME, V.OWNER) AS "DLL"
                    FROM 
                        ALL_VIEWS V
                    LEFT JOIN 
                        ALL_TAB_COMMENTS C 
                    ON 
                        V.OWNER = C.OWNER
                    AND 
                        V.VIEW_NAME = C.TABLE_NAME 
                    WHERE 
                        V.OWNER = ?
                    """;

            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                DamengView view = new DamengView();
                String name = resultSet.getString("VIEW_NAME");
                String readOnly = resultSet.getString("READ_ONLY");
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (readOnly == null) {
                    readOnly = ShellDamengHelper.getViewReadOnly(connection, schema, name);
                }
                if (readOnly == null) {
                    readOnly = StringUtil.containsIgnoreCase(createDefinition, "WITH READ ONLY;") ? "Y" : "N";
                }
                view.setSchema(schema);
                view.setName(name);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setCreateDefinition(createDefinition);
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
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
     * @param view 视图
     */
    public void dropView(DamengView view) {
        try {
            String sql = "DROP VIEW IF EXISTS " + DBUtil.wrap(view.getSchema(), view.getName(), DBDialect.DAMENG);
            Statement statement = this.getConnManager().connection(view.getSchema()).createStatement();
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 判断视图是否存在
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 存在返回true，否则返回false
     */
    public boolean existView(String schema, String viewName) {
        boolean result;
        try {
            String sql = "SELECT COUNT(*) FROM ALL_VIEWS WHERE OWNER = ? AND VIEW_NAME = ?";
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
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
     * 创建视图
     *
     * @param param 参数
     */
    public void createView(DamengCreateViewParam param) {
        Connection connection = null;
        try {
            List<String> sqlList = DamengViewCreateSqlGenerator.generateSql(param);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            String schema = param.getSchema();
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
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
     * 修改视图
     *
     * @param param 参数
     */
    public void alertView(DamengAlertViewParam param) {
        Connection connection = null;
        try {
            List<String> sqlList = DamengViewAlertSqlGenerator.generateSql(param);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            String schema = param.getSchema();
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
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
     * 查询索引列表
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 索引列表
     */
    public List<DamengIndex> indexes(String schema, String tableName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                        I.INDEX_NAME AS "Key_name",
                        C.COLUMN_NAME AS "Column_name",
                        C.COLUMN_POSITION AS "Seq_in_index",
                        CASE WHEN I.UNIQUENESS='UNIQUE' THEN 0 ELSE 1 END AS "Non_unique",
                        CASE WHEN I.INDEX_TYPE='NORMAL' THEN 'BTREE' ELSE I.INDEX_TYPE END AS "Index_type"
                    FROM 
                        ALL_INDEXES I
                    JOIN 
                        ALL_IND_COLUMNS C 
                    ON 
                        I.INDEX_NAME = C.INDEX_NAME 
                    AND 
                        I.OWNER = C.INDEX_OWNER
                    WHERE 
                        I.TABLE_OWNER = ? 
                    AND 
                        I.TABLE_NAME = ? 
                    AND 
                        I.INDEX_TYPE != 'PRIMARY'
                    ORDER BY 
                        I.INDEX_NAME, C.COLUMN_POSITION
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            Map<String, DamengIndex> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String keyName = resultSet.getString("Key_name");
                // 主键类型的跳过
                if ("Primary".equalsIgnoreCase(keyName)) {
                    continue;
                }
                DamengIndex tableIndex = indexMap.get(keyName);
                String columnName = resultSet.getString("Column_name");
                if (tableIndex == null) {
                    int noneUnique = resultSet.getInt("Non_unique");
                    int seqInIndex = resultSet.getInt("Seq_in_index");
                    String indexType = resultSet.getString("Index_type");
                    tableIndex = new DamengIndex();
                    tableIndex.setName(keyName);
                    tableIndex.setSeqIndex(seqInIndex);
                    tableIndex.type(indexType, noneUnique);
                    indexMap.put(keyName, tableIndex);
                }
                tableIndex.addColumn(columnName);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return new ArrayList<>(indexMap.values());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 查询索引列表（模式级别，包含所属表名称）
     *
     * @param param 查询参数，包含模式名称与索引名称
     * @return 索引列表
     */
    @Override
    public List<DamengIndex> selectSchemaIndexes(String schema) {
        return this.selectSchemaIndexes(new ShellSelectIndexParam(schema));
    }

    /**
     * 查询索引列表（模式级别，包含所属表名称）
     *
     * @param param 查询参数，包含模式名称与索引名称
     * @return 索引列表
     */
    public List<DamengIndex> selectSchemaIndexes(ShellSelectIndexParam param) {
        String schema = param.getScope();
        String indexName = param.getIndexName();
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                        I.TABLE_NAME AS "Table_name",
                        I.INDEX_NAME AS "Key_name",
                        C.COLUMN_NAME AS "Column_name",
                        C.COLUMN_POSITION AS "Seq_in_index",
                        CASE WHEN I.UNIQUENESS='UNIQUE' THEN 0 ELSE 1 END AS "Non_unique",
                        CASE WHEN I.INDEX_TYPE='NORMAL' THEN 'BTREE' ELSE I.INDEX_TYPE END AS "Index_type"
                    FROM
                        ALL_INDEXES I
                    JOIN
                        ALL_IND_COLUMNS C
                    ON
                        I.INDEX_NAME = C.INDEX_NAME
                    AND
                        I.OWNER = C.INDEX_OWNER
                    WHERE
                        I.TABLE_OWNER = ?
                    AND
                        I.INDEX_TYPE != 'PRIMARY'
                    """;
            if (StringUtil.isNotBlank(indexName)) {
                sql += " AND I.INDEX_NAME = ?";
            }
            sql += " ORDER BY I.TABLE_NAME, I.INDEX_NAME, C.COLUMN_POSITION";
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(indexName)) {
                statement.setString(2, indexName);
            }
            ResultSet resultSet = statement.executeQuery();
            Map<String, DamengIndex> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String tableName = resultSet.getString("Table_name");
                String keyName = resultSet.getString("Key_name");
                String columnName = resultSet.getString("Column_name");
                String mapKey = tableName + "." + keyName;
                DamengIndex index = indexMap.get(mapKey);
                if (index == null) {
                    index = new DamengIndex();
                    index.setName(keyName);
                    index.setTableName(tableName);
                    index.setSeqIndex(resultSet.getInt("Seq_in_index"));
                    index.type(resultSet.getString("Index_type"), resultSet.getInt("Non_unique"));
                    indexMap.put(mapKey, index);
                }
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

    /**
     * 查询索引定义
     *
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 索引定义
     */
    public String selectIndexDefinition(String schema, String indexName) {
        // 优先使用数据字典获取原始定义
        try {
            String sql = "SELECT DBMS_METADATA.GET_DDL('INDEX', ?, ?) FROM DUAL";
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, indexName);
            statement.setString(2, schema);
            ResultSet resultSet = statement.executeQuery();
            String definition = null;
            if (resultSet.next()) {
                definition = resultSet.getString(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (StringUtil.isNotBlank(definition)) {
                return ShellIndexHelper.stripTerminator(definition);
            }
        } catch (Exception ignored) {
            // 权限不足等场景，降级为从数据字典构建
        }
        return this.buildIndexDefinition(schema, indexName);
    }

    /**
     * 根据数据字典构建索引定义
     *
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 索引定义
     */
    private String buildIndexDefinition(String schema, String indexName) {
        List<DamengIndex> indexes = this.selectSchemaIndexes(new ShellSelectIndexParam(schema, indexName));
        if (CollectionUtil.isEmpty(indexes)) {
            return null;
        }
        DamengIndex index = indexes.getFirst();
        // 字段无法解析的场景，不使用构建的定义
        if (CollectionUtil.isEmpty(index.getColumns())) {
            return null;
        }
        StringBuilder builder = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            builder.append("UNIQUE ");
        }
        if (StringUtil.isNotBlank(index.methodPrefix())) {
            builder.append(index.methodPrefix()).append(" ");
        }
        builder.append("INDEX ")
                .append(DBUtil.wrap(index.getName(), DBDialect.DAMENG))
                .append(" ON ")
                .append(DBUtil.wrap(schema, index.getTableName(), DBDialect.DAMENG))
                .append(" (");
        for (DBIndexColumn column : index.getColumns()) {
            builder.append(DBUtil.wrap(column.getColumnName(), DBDialect.DAMENG)).append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(")");
        return builder.toString();
    }

    /**
     * 判断索引是否存在
     *
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 是否存在
     */
    public boolean existIndex(String schema, String indexName) {
        try {
            String sql = "SELECT COUNT(1) FROM ALL_INDEXES WHERE OWNER = ? AND INDEX_NAME = ?";
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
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

    /**
     * 删除索引
     *
     * @param schema    模式名称
     * @param indexName 索引名称
     * @param tableName 表名称
     */
    public void dropIndex(String schema, String indexName, String tableName) {
        String sql = "DROP INDEX " + DBUtil.wrap(schema, indexName, DBDialect.DAMENG);
        this.executeIndexSql(schema, List.of(sql));
    }

    /**
     * 查询触发器列表（模式/数据库级别，包含所属表名称）
     *
     * @param param 查询参数
     * @return 触发器列表
     */
    @Override
    public List<DamengTrigger> selectSchemaTriggers(String scope) {
        return this.selectSchemaTriggers(new ShellSelectTriggerParam(scope));
    }

    /**
     * 查询触发器列表（模式/数据库级别，包含所属表名称）
     *
     * @param param 查询参数
     * @return 触发器列表
     */
    public List<DamengTrigger> selectSchemaTriggers(ShellSelectTriggerParam param) {
        DamengSelectTriggerParam selectParam = new DamengSelectTriggerParam();
        selectParam.setSchema(param.getScope());
        selectParam.setTriggerName(param.getTriggerName());
        // 树节点仅需要名称与所属表，不查询完整定义
        List<DamengTrigger> triggers = this.selectTriggers(selectParam);
        String triggerName = param.getTriggerName();
        if (StringUtil.isNotBlank(triggerName)) {
            return triggers.stream()
                    .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), triggerName))
                    .toList();
        }
        return triggers;
    }

    /**
     * 查询触发器定义
     *
     * @param scope       模式/数据库名称
     * @param triggerName 触发器名称
     * @return 触发器定义
     */
    public String selectTriggerDefinition(String scope, String triggerName) {
        return ShellTriggerHelper.stripTerminator(this.showCreateTrigger(scope, triggerName));
    }

    /**
     * 判断触发器是否存在
     *
     * @param scope       模式/数据库名称
     * @param triggerName 触发器名称
     * @return 是否存在
     */
    public boolean existTrigger(String scope, String triggerName) {
        return !this.selectSchemaTriggers(new ShellSelectTriggerParam(scope, triggerName)).isEmpty();
    }

    /**
     * 删除触发器
     *
     * @param scope       模式/数据库名称
     * @param triggerName 触发器名称
     * @param tableName   所属表名称
     */
    public void dropTrigger(String scope, String triggerName, String tableName) {
        String sql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(scope, triggerName, DBDialect.DAMENG);
        this.executeTriggerSql(scope, List.of(sql));
    }

    /**
     * 执行触发器相关SQL
     *
     * @param scope   模式/数据库名称
     * @param sqlList SQL列表
     */
    public void executeTriggerSql(String scope, List<String> sqlList) {
        // 复用与索引一致的通用DDL执行逻辑
        this.executeIndexSql(scope, sqlList);
    }

    /**
     * 查询类型列表（模式级别，仅名称与对象类型，不查询完整定义）
     *
     * @param param 查询参数
     * @return 类型列表
     */
    @Override
    public List<DamengTypeDefinition> selectSchemaTypes(String scope) {
        return this.selectSchemaTypes(new ShellSelectTypeParam(scope));
    }

    /**
     * 查询类型列表（模式级别，仅名称与对象类型，不查询完整定义）
     *
     * @param param 查询参数
     * @return 类型列表
     */
    public List<DamengTypeDefinition> selectSchemaTypes(ShellSelectTypeParam param) {
        try {
            Connection connection = this.getConnManager().connection(param.getScope());
            String sql = """
                    SELECT OBJECT_NAME, OBJECT_TYPE
                    FROM ALL_OBJECTS
                    WHERE OWNER = ?
                      AND OBJECT_TYPE IN ('CLASS', 'TYPE')
                    ORDER BY OBJECT_ID
                    """;
            this.printSql(sql);
            List<DamengTypeDefinition> types = new ArrayList<>();
            Set<String> names = new HashSet<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, param.getScope());
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String name = resultSet.getString("OBJECT_NAME");
                        if (StringUtil.isBlank(name) || !names.add(name.toUpperCase())) {
                            continue;
                        }
                        DamengTypeDefinition type = new DamengTypeDefinition();
                        type.setName(name);
                        type.setObjectType(resultSet.getString("OBJECT_TYPE"));
                        types.add(type);
                    }
                }
            }
            String typeName = param.getTypeName();
            if (StringUtil.isNotBlank(typeName)) {
                return types.stream()
                        .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), typeName))
                        .toList();
            }
            return types;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 查询类型定义
     *
     * @param scope    模式名称
     * @param typeName 类型名称
     * @return 类型定义
     */
    public String selectTypeDefinition(String scope, String typeName) {
        // 复用已有的完整类型查询，避免重复拼装DDL
        for (DamengTypeDefinition type : this.selectTypes(scope)) {
            if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) {
                return ShellTypeHelper.stripTerminator(type.getCreateDefinition());
            }
        }
        return null;
    }

    /**
     * 判断类型是否存在
     *
     * @param scope    模式名称
     * @param typeName 类型名称
     * @return 是否存在
     */
    public boolean existType(String scope, String typeName) {
        return !this.selectSchemaTypes(new ShellSelectTypeParam(scope, typeName)).isEmpty();
    }

    /**
     * 删除类型
     *
     * @param scope      模式名称
     * @param typeName   类型名称
     * @param objectType 对象类型
     */
    public void dropType(String scope, String typeName, String objectType) {
        // 达梦的类（CLASS）与对象类型（TYPE）使用不同的删除关键字
        String keyword = StringUtil.equalsIgnoreCase(objectType, "CLASS") ? "CLASS" : "TYPE";
        String sql = "DROP " + keyword + " " + DBUtil.wrap(scope, typeName, DBDialect.DAMENG);
        this.executeTypeSql(scope, List.of(sql));
    }

    /**
     * 执行类型相关SQL
     *
     * @param scope   模式名称
     * @param sqlList SQL列表
     */
    public void executeTypeSql(String scope, List<String> sqlList) {
        // 复用与索引一致的通用DDL执行逻辑
        this.executeIndexSql(scope, sqlList);
    }

    /**
     * 执行索引相关SQL
     *
     * @param schema  模式名称
     * @param sqlList SQL列表
     */
    public void executeIndexSql(String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        Connection connection = null;
        try {
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                String execSql = ShellIndexHelper.stripTerminator(sql);
                this.printSql(execSql);
                statement.execute(execSql);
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
     * 查询检查约束列表
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 检查约束列表
     */
    public List<DamengCheck> selectChecks(String schema, String tableName) {
        if (!this.isSupportCheckFeature()) {
            return null;
        }
        try {
            String sql = """
                    SELECT
                        OWNER AS "DB_NAME",
                        CONSTRAINT_NAME AS "NAME",
                        TABLE_NAME AS "TABLE_NAME",
                        SEARCH_CONDITION AS "CLAUSE"
                    FROM 
                        ALL_CONSTRAINTS
                    WHERE 
                        CONSTRAINT_TYPE = 'C'
                    AND 
                        OWNER = ?
                    AND 
                        TABLE_NAME = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<DamengCheck> checks = new ArrayList<>();
            while (resultSet.next()) {
                DamengCheck check = new DamengCheck();
                String name = resultSet.getString("NAME");
                String clause = resultSet.getString("CLAUSE");
                check.setName(name);
                check.setClause(clause);
                check.setSchema(schema);
                check.setTableName(tableName);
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

    /**
     * 查询有外键的表
     *
     * @param schema 模式
     * @return 结果
     */
    public List<String> selectForeignKeyTables(String schema) {
        try {
            String sql = """
                    SELECT
                        AC.TABLE_NAME AS "FKTABLE_NAME"
                    FROM 
                        ALL_CONSTRAINTS AC
                    JOIN 
                        ALL_CONS_COLUMNS ACC 
                    ON 
                        AC.CONSTRAINT_NAME = ACC.CONSTRAINT_NAME 
                    AND 
                        AC.OWNER = ACC.OWNER
                    JOIN 
                        ALL_CONSTRAINTS ACR 
                    ON 
                        AC.R_OWNER = ACR.OWNER 
                    AND 
                        AC.R_CONSTRAINT_NAME = ACR.CONSTRAINT_NAME
                    JOIN 
                        ALL_CONS_COLUMNS ACCR 
                    ON 
                        ACR.CONSTRAINT_NAME = ACCR.CONSTRAINT_NAME 
                    AND 
                        ACR.OWNER = ACCR.OWNER 
                    AND 
                        ACC.POSITION = ACCR.POSITION
                    WHERE 
                        AC.CONSTRAINT_TYPE = 'R'
                    AND 
                        AC.OWNER = ?
                    GROUP BY 
                        AC.TABLE_NAME
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询外键列表
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 外键列表
     */
    public List<DamengForeignKey> selectForeignKeys(String schema, String tableName) {
        try {
            String sql = """
                    SELECT
                        AC.DELETE_RULE,
                        NULL AS "UPDATE_RULE",
                        ACR.OWNER AS "PKTABLE_CAT",
                        AC.CONSTRAINT_NAME AS "FK_NAME",
                        ACR.TABLE_NAME AS "PKTABLE_NAME",
                        acc.COLUMN_NAME AS "FKCOLUMN_NAME",
                        ACCR.COLUMN_NAME AS "PKCOLUMN_NAME"
                    FROM 
                        ALL_CONSTRAINTS AC
                    JOIN 
                        ALL_CONS_COLUMNS ACC 
                    ON 
                        AC.CONSTRAINT_NAME = ACC.CONSTRAINT_NAME 
                    AND 
                        AC.OWNER = ACC.OWNER
                    JOIN 
                        ALL_CONSTRAINTS ACR 
                    ON 
                        AC.R_OWNER = ACR.OWNER 
                    AND 
                        AC.R_CONSTRAINT_NAME = ACR.CONSTRAINT_NAME
                    JOIN 
                        ALL_CONS_COLUMNS ACCR 
                    ON 
                        ACR.CONSTRAINT_NAME = ACCR.CONSTRAINT_NAME 
                    AND 
                        ACR.OWNER = ACCR.OWNER 
                    AND 
                        ACC.POSITION = ACCR.POSITION
                    WHERE 
                        AC.CONSTRAINT_TYPE = 'R'
                    AND 
                        AC.OWNER = ?
                    AND 
                        AC.TABLE_NAME = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, DamengForeignKey> foreignKeyMap = new HashMap<>();
            while (resultSet.next()) {
                String fkName = resultSet.getString("FK_NAME");
                String fkColumnName = resultSet.getString("FKCOLUMN_NAME");
                String pkColumnName = resultSet.getString("PKCOLUMN_NAME");
                DamengForeignKey foreignKey = foreignKeyMap.get(fkName);
                if (foreignKey == null) {
                    String pkTableName = resultSet.getString("PKTABLE_NAME");
                    String pkTableCat = resultSet.getString("PKTABLE_CAT");
                    String updateRule = resultSet.getString("UPDATE_RULE");
                    String deleteRule = resultSet.getString("DELETE_RULE");
                    foreignKey = new DamengForeignKey();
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
     * 查询视图字段列表
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 字段列表
     */
    public List<DamengColumn> viewColumns(String schema, String viewName) {
        try {
            DamengColumns columns = new DamengColumns();
            String sql = """
                    SELECT
                        C.DATA_TYPE AS "Type",
                        C.COLUMN_NAME AS "Field",
                        CC.COMMENTS AS "Comment",
                        C.COLUMN_ID AS "POSITION",
                        C.DATA_DEFAULT AS "Default",
                        C.DATA_SCALE AS "DATA_SCALE",
                        C.DATA_LENGTH AS "DATA_LENGTH",
                        CASE WHEN C.NULLABLE = 'Y' THEN 'YES' ELSE 'NO' END AS "Null",
                        CASE WHEN CONS.COLUMN_NAME IS NOT NULL THEN 'PRI' ELSE '' END AS "Key"
                    FROM
                        ALL_TAB_COLUMNS C
                    LEFT JOIN
                        ALL_COL_COMMENTS CC
                    ON
                        C.OWNER = CC.SCHEMA_NAME
                    AND
                        C.TABLE_NAME = CC.TABLE_NAME
                    AND
                        C.COLUMN_NAME = CC.COLUMN_NAME
                    LEFT JOIN
                        ALL_CONS_COLUMNS CONS
                    ON
                        C.OWNER = CONS.OWNER
                    AND
                        C.TABLE_NAME = CONS.TABLE_NAME
                    AND
                        C.COLUMN_NAME = CONS.COLUMN_NAME
                    AND
                        EXISTS (SELECT 1 FROM ALL_CONSTRAINTS AC WHERE AC.OWNER = CONS.OWNER AND AC.CONSTRAINT_NAME = CONS.CONSTRAINT_NAME AND AC.CONSTRAINT_TYPE = 'P')
                    WHERE
                        C.OWNER = ?
                    AND
                        C.TABLE_NAME = ?
                    """;
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                String key = resultSet.getString("Key");
                String type = resultSet.getString("Type");
                String field = resultSet.getString("Field");
                Object def = resultSet.getObject("Default");
                int position = resultSet.getInt("POSITION");
                String nullable = resultSet.getString("Null");
                int dataScale = resultSet.getInt("DATA_SCALE");
                String comment = resultSet.getString("Comment");
                int dataLength = resultSet.getInt("DATA_LENGTH");
                DamengColumn column = new DamengColumn();
                column.parseKey(key);
                column.setName(field);
                column.setSize(dataLength);
                column.setDigits(dataScale);
                column.setType(type);
                column.setSchema(schema);
                column.setComment(comment);
                column.setDefaultValue(def);
                column.setPosition(position);
                column.setTableName(viewName);
                column.setNullable("yes".equalsIgnoreCase(nullable));
                columns.add(column);
            }
            IOUtil.close(resultSet);
            this.initViewGeneratedColumns(connection, schema, viewName, columns);
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, viewName, columns, true);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 初始化视图虚列。达梦视图列不会保留基表虚列标记，需要从依赖表 DDL 中补充。
     *
     * @param connection 连接
     * @param schema     模式名称
     * @param viewName   视图名称
     * @param columns    视图字段列表
     */
    private void initViewGeneratedColumns(Connection connection, String schema, String viewName,
                                          DamengColumns columns) {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(viewName)
                || columns == null || columns.isEmpty()) {
            return;
        }
        Set<String> baseTables = new LinkedHashSet<>();
        String dependencySql = """
                SELECT DISTINCT REFERENCED_OWNER, REFERENCED_NAME
                FROM ALL_DEPENDENCIES
                WHERE OWNER = ?
                  AND NAME = ?
                  AND REFERENCED_TYPE = 'TABLE'
                """;
        try (PreparedStatement dependencyStatement = connection.prepareStatement(dependencySql)) {
            dependencyStatement.setString(1, schema);
            dependencyStatement.setString(2, viewName);
            try (ResultSet resultSet = dependencyStatement.executeQuery()) {
                while (resultSet.next()) {
                    String owner = resultSet.getString(1);
                    String tableName = resultSet.getString(2);
                    if (StringUtil.isNotBlank(owner) && StringUtil.isNotBlank(tableName)) {
                        baseTables.add(owner + "\0" + tableName);
                    }
                }
            }
        } catch (Exception ex) {
            // 部分版本不提供 ALL_DEPENDENCIES，继续使用视图定义解析。
        }
        if (baseTables.isEmpty()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT TEXT FROM ALL_VIEWS WHERE OWNER = ? AND VIEW_NAME = ?")) {
                statement.setString(1, schema);
                statement.setString(2, viewName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    String definition = resultSet.next() ? resultSet.getString(1) : null;
                    if (StringUtil.isNotBlank(definition)) {
                        Matcher matcher = Pattern.compile(
                                        "(?is)\\b(?:FROM|JOIN)\\s+((?:\"(?:\"\"|[^\"])+\"|[A-Za-z0-9_$#]+)"
                                                + "(?:\\s*\\.\\s*(?:\"(?:\"\"|[^\"])+\"|[A-Za-z0-9_$#]+))?)")
                                .matcher(definition);
                        while (matcher.find()) {
                            String[] parts = matcher.group(1).split("\\s*\\.\\s*");
                            String tableName = unquoteDamengIdentifier(parts[parts.length - 1]);
                            String owner = parts.length > 1
                                    ? unquoteDamengIdentifier(parts[parts.length - 2]) : schema;
                            baseTables.add(owner + "\0" + tableName);
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        String ddlSql = "SELECT DBMS_METADATA.GET_DDL('TABLE', ?, ?) FROM DUAL";
        try (PreparedStatement ddlStatement = connection.prepareStatement(ddlSql)) {
            for (String baseTable : baseTables) {
                String[] parts = baseTable.split("\0", -1);
                String owner = parts[0];
                String tableName = parts[1];
                String createSql = null;
                try {
                    ddlStatement.setString(1, tableName);
                    ddlStatement.setString(2, owner);
                    try (ResultSet ddlResult = ddlStatement.executeQuery()) {
                        createSql = ddlResult.next() ? ddlResult.getString(1) : null;
                    }
                } catch (Exception ignored) {
                }
                try (ResultSet baseColumns = connection.getMetaData()
                        .getColumns(null, owner, tableName, null)) {
                    while (baseColumns.next()) {
                        if (!StringUtil.equalsIgnoreCase(
                                baseColumns.getString("IS_AUTOINCREMENT"), "YES")) {
                            continue;
                        }
                        DamengColumn column = columns.column(baseColumns.getString("COLUMN_NAME"));
                        if (column != null) {
                            column.setAutoIncrement(true);
                            column.setAutoIncrementType("IDENTITY");
                        }
                    }
                } catch (Exception ignored) {
                }
                if (StringUtil.isNotBlank(createSql)) {
                    for (DamengColumn column : columns) {
                        if (ShellDamengHelper.isGeneratedColumn(createSql, column.getName())) {
                            column.setGenerated(true);
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private static String unquoteDamengIdentifier(String value) {
        String result = value == null ? "" : value.trim();
        if (result.length() >= 2 && result.startsWith("\"") && result.endsWith("\"")) {
            result = result.substring(1, result.length() - 1);
        }
        return result.replace("\"\"", "\"");
    }

    /**
     * 查询视图记录列表
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @param start    起始位置
     * @param limit    查询条数
     * @param filters  过滤条件
     * @return 记录列表
     */
    public List<DamengRecord> viewRecords(String schema, String viewName, Long start, Long limit, List<DamengRecordFilter> filters) {
        return this.viewRecords(schema, viewName, start, limit, filters, null);
    }

    /**
     * 查询视图记录列表
     *
     * @param schema   模式名称
     * @param viewName 视图名称
     * @param start    起始位置
     * @param limit    查询条数
     * @param filters  过滤条件
     * @param columns  视图字段元数据
     * @return 记录列表
     */
    public List<DamengRecord> viewRecords(String schema, String viewName, Long start, Long limit,
                                          List<DamengRecordFilter> filters,
                                          List<DamengColumn> columns) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, viewName, DBDialect.DAMENG));
            String filterCondition = DBUtil.buildCondition(filters);
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            if (start != null && limit != null) {
                builder.append(" OFFSET ").append(start).append(" ROWS FETCH NEXT ").append(limit).append(" ROWS ONLY");
            }
            String sql = builder.toString();
            this.printSql(sql);
            List<DamengRecord> records = new ArrayList<>();
            boolean updatable = ShellDamengHelper.isViewUpdatable(connection, schema, viewName);
            DamengColumns recordColumns = columns == null || columns.isEmpty()
                    ? new DamengColumns(this.viewColumns(schema, viewName))
                    : new DamengColumns(columns);
            for (DamengColumn column : recordColumns) {
                column.setTableName(viewName);
            }
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                DBUtil.printMetaData(resultSet);
                while (resultSet.next()) {
                    DamengRecord record = new DamengRecord(recordColumns, !updatable);
                    for (DamengColumn column : recordColumns) {
                        Object data = resultSet.getObject(column.getName());
                        data = ShellDamengDataUtil.valueStandardization(column, data);
                        record.putValue(column, data);
                    }
                    records.add(record);
                }
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 创建表
     *
     * @param param 创建参数
     */
    public void createTable(DamengCreateTableParam param) {
        Connection connection = null;
        try {
            String schema = param.schema();
            connection = this.getConnManager().connection(schema);
            Statement statement = connection.createStatement();
            List<String> sqlList = DamengTableCreateSqlGenerator.generateSql(param);
            connection.setAutoCommit(false);
            for (String sqlStr : sqlList) {
                this.printSql(sqlStr);
                statement.executeUpdate(sqlStr);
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
     * @param param 修改参数
     */
    public void alertTable(DamengAlertTableParam param) {
        Connection connection = null;
        try {
            List<String> sqlList = DamengTableAlertSqlGenerator.generateSql(param);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            String schema = param.getSchema();
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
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

    //    @Deprecated
    //    public boolean existTable(String schema, String tableName) {
    //        boolean result;
    //        try {
    //            String sql = "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ? AND TABLE_NAME = ?";
    //            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
    //            statement.setString(1, schema);
    //            statement.setString(2, tableName);
    //            ResultSet resultSet = statement.executeQuery();
    //            DBUtil.printMetaData(resultSet);
    //            result = resultSet.next() && resultSet.getInt(1) > 0;
    //            IOUtil.close(resultSet);
    //            IOUtil.close(statement);
    //        } catch (Exception ex) {
    //            throw new ShellException(ex);
    //        }
    //        return result;
    //    }

    /**
     * 重命名表
     *
     * @param schema       模式名称
     * @param oldTableName 原表名称
     * @param newTableName 新表名称
     */
    public void renameTable(String schema, String oldTableName, String newTableName) {
        try {
            String sql = "ALTER TABLE " + DBUtil.wrap(schema, oldTableName, DBDialect.DAMENG)
                    + " RENAME TO " + DBUtil.wrap(newTableName, DBDialect.DAMENG);
            Connection connection = this.getConnManager().connection(schema);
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
     * @param schema      模式名称
     * @param oldViewName 原视图名称
     * @param newViewName 新视图名称
     */
    public void renameView(String schema, String oldViewName, String newViewName) {
        try {
            // 查询
            DamengView view = this.selectView(schema, oldViewName);
            view.setName(newViewName);
            DamengCreateViewParam param = new DamengCreateViewParam();
            param.setSchema(schema);
            param.setView(view);
            // 创建新的
            this.createView(param);
            view.setName(oldViewName);
            // 删除旧的
            this.dropView(view);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        //try {
        //String sql = "ALTER VIEW " + DBUtil.wrap(schema, oldViewName, DBDialect.DAMENG)
        //        + " RENAME TO " + DBUtil.wrap(schema, newViewName, DBDialect.DAMENG);
        //Connection connection = this.getConnManager().connection(schema);
        //Statement statement = connection.createStatement();
        //this.printSql(sql);
        //statement.execute(sql);
        //IOUtil.close(statement);
        //} catch (Exception ex) {
        //    ex.printStackTrace();
        //    throw new ShellException(ex);
        //}
    }

    /**
     * 重命名函数
     *
     * @param schema          库名称
     * @param oldFunctionName 函数名称
     * @param newFunctionName 新函数名称
     */
    public void renameFunction(String schema, String oldFunctionName, String newFunctionName) {
        try {
            this.cloneFunction(schema, oldFunctionName, newFunctionName);
            DamengFunction function = new DamengFunction();
            function.setSchema(schema);
            function.setName(oldFunctionName);
            this.dropFunction(function);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 重命名过程
     *
     * @param schema           库名称
     * @param oldProcedureName 过程名称
     * @param newProcedureName 新过程名称
     */
    public void renameProcedure(String schema, String oldProcedureName, String newProcedureName) {
        try {
            this.cloneProcedure(schema, oldProcedureName, newProcedureName);
            DamengProcedure procedure = new DamengProcedure();
            procedure.setSchema(schema);
            procedure.setName(oldProcedureName);
            this.dropProcedure(procedure);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 清空表数据
     *
     * @param schema    模式名称
     * @param tableName 表名称
     */
    public void clearTable(String schema, String tableName) {
        try {
            Statement statement = this.getConnManager().connection(schema).createStatement();
            String sql = "DELETE FROM " + DBUtil.wrap(schema, tableName, DBDialect.DAMENG);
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
     * @param schema    模式名称
     * @param tableName 表名称
     */
    public void truncateTable(String schema, String tableName) {
        try {
            Statement statement = this.getConnManager().connection(schema).createStatement();
            String sql = "TRUNCATE TABLE " + DBUtil.wrap(schema, tableName, DBDialect.DAMENG);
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
     * @param schema    模式名称
     * @param tableName 表名称
     */
    public void dropTable(String schema, String tableName) {
        try {
            Statement statement = this.getConnManager().connection(schema).createStatement();
            String sql = "DROP TABLE " + DBUtil.wrap(schema, tableName, DBDialect.DAMENG);
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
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
            String sql;
            //            if (this.isDbaRole()) {
            //                sql = "SELECT COUNT(*) FROM SYSOBJECTS WHERE TYPE$ = 'SCH' AND NAME = ?";
            //            } else {
            sql = "SELECT COUNT(*) FROM ALL_OBJECTS WHERE OBJECT_TYPE = 'SCH' AND OBJECT_NAME = ?;";
            //            }
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection().prepareStatement(sql);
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
     * 创建模式
     *
     * @param schema 模式
     */
    public void createSchema(DamengSchema schema) {
        try {
            StringBuilder builder = new StringBuilder("CREATE SCHEMA ");
            builder.append(DBUtil.wrap(schema.getName(), DBDialect.DAMENG));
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
     * 修改模式
     *
     * @param schema 模式
     * @return 修改成功返回true，否则返回false
     */
    public boolean alterSchema(DamengSchema schema) {
        try {
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 删除模式
     *
     * @param schema 模式名称
     * @return 删除成功返回true，否则返回false
     */
    public boolean dropSchema(String schema) {
        try {
            String sql = "DROP SCHEMA " + DBUtil.wrap(schema, DBDialect.DAMENG) + " CASCADE";
            this.printSql(sql);
            Statement statement = this.getConnManager().connection().createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 解释SQL
     *
     * @param schema 模式名称
     * @param sql    SQL语句
     * @return 执行计划结果
     */
    public DBQueryResults<ShellDamengExplainResult> explainSql(String schema, String sql) {
        DBQueryResults<ShellDamengExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DAMENG);
            List<String> list = parser.parseSql();
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellDamengExplainResult result = new ShellDamengExplainResult();
                try {
                    execSql = "EXPLAIN FOR " + execSql.stripLeading();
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
            results.parseError(ex);
        }
        return results;
    }

    /**
     * 执行单条SQL
     *
     * @param schema 模式名称
     * @param sql    SQL语句
     * @return 执行结果
     */
    public ShellDamengExecuteResult executeSingleSql(String schema, String sql) {
        Connection connection = null;
        ShellDamengExecuteResult result = new ShellDamengExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DAMENG);
            String execSql = parser.parseSingleSql();
            connection = this.getConnManager().connection(schema);
            Statement statement = connection.createStatement();
            try {
                long startTime = System.nanoTime();
                boolean isQuery = statement.execute(execSql);
                if (isQuery) {
                    ResultSet resultSet = statement.getResultSet();
                    result.setFullColumn(parser.isFullColumn(sql));
                    result.parseResult(resultSet, connection, !parser.isSelect(sql));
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
        }
        return result;
    }

    /**
     * 简单执行SQL
     *
     * @param schema 模式名称
     * @param sql    SQL语句
     */
    public void executeSqlSimple(String schema, String sql) {
        Connection connection = null;
        try {
            this.printSql(sql);
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            statement.execute(sql);
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.warn("sql:\n{}", sql);
            ex.printStackTrace();
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    /**
     * 批量插入
     *
     * @param schema        模式名称
     * @param sqlList       SQL列表
     * @param newConnection 是否使用新连接
     * @return 受影响的行数
     */
    public int insertBatch(String schema, List<String> sqlList, boolean newConnection) {
        Connection connection = null;
        int result = 0;
        try {
            connection = newConnection ? this.getConnManager().newConnection(schema) : this.getConnManager().connection(schema);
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
            JulLog.warn("sqlList:{}", sqlList);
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
        return DBDialect.DAMENG;
    }

    /**
     * 查询函数列表
     *
     * @param schema 模式名称
     * @return 函数列表
     */
    public List<DamengFunction> selectFunctions(String schema) {
        DamengSelectFunctionParam param = new DamengSelectFunctionParam();
        param.setFull(true);
        param.setSchema(schema);
        return this.selectFunctions(param);
    }

    /**
     * 查询函数列表(简要信息)
     *
     * @param schema 模式名称
     * @return 函数列表
     */
    public List<DamengFunction> selectFunctionsSimple(String schema) {
        DamengSelectFunctionParam param = new DamengSelectFunctionParam();
        param.setFull(false);
        param.setSchema(schema);
        return this.selectFunctions(param);
    }

    /**
     * 查询函数列表
     *
     * @param param 查询参数
     * @return 函数列表
     */
    public List<DamengFunction> selectFunctions(DamengSelectFunctionParam param) {
        try {
            String schema = param.getSchema();
            List<DamengFunction> list = new ArrayList<>();
            String sql = """
                    SELECT
                        P.AGGREGATE,
                        P.PIPELINED,
                        P.DETERMINISTIC,
                        P.AUTHID AS "SECURITY_TYPE",
                        O.OBJECT_NAME AS "ROUTINE_NAME",
                        DBMS_METADATA.GET_DDL('FUNCTION', O.OBJECT_NAME, O.OWNER) AS DLL
                    FROM 
                        ALL_OBJECTS O
                    LEFT JOIN 
                        ALL_PROCEDURES P 
                    ON 
                        O.OWNER = P.OWNER 
                    AND 
                        O.OBJECT_NAME = P.OBJECT_NAME
                    WHERE 
                        O.OWNER = ?
                    AND 
                        O.OBJECT_TYPE = 'FUNCTION'
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
            statement.setString(1, schema);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                DamengFunction function = new DamengFunction();
                String name = resultSet.getString("ROUTINE_NAME");
                String createDefinition = resultSet.getString("DLL");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<DamengRoutineParam> params = this.listFunctionParam(schema, name);
                    function.setParams(params);
                }
                String definition = createDefinition.substring(createDefinition.indexOf("\nAS\n") + 4);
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
                    function.setCharacteristic(characteristic.substring(1));
                }
                function.setName(name);
                function.setSchema(schema);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setCreateDefinition(createDefinition);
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
     * 查询存储过程列表
     *
     * @param schema 模式名称
     * @return 存储过程列表
     */
    public List<DamengProcedure> selectProcedures(String schema) {
        DamengSelectProcedureParam param = new DamengSelectProcedureParam();
        param.setFull(true);
        param.setSchema(schema);
        return this.selectProcedures(param);
    }

    /**
     * 查询存储过程列表(简要信息)
     *
     * @param schema 模式名称
     * @return 存储过程列表
     */
    public List<DamengProcedure> selectProceduresSimple(String schema) {
        DamengSelectProcedureParam param = new DamengSelectProcedureParam();
        param.setFull(false);
        param.setSchema(schema);
        return this.selectProcedures(param);
    }

    /**
     * 查询存储过程列表
     *
     * @param param 查询参数
     * @return 存储过程列表
     */
    public List<DamengProcedure> selectProcedures(DamengSelectProcedureParam param) {
        try {
            String schema = param.getSchema();
            List<DamengProcedure> list = new ArrayList<>();
            String sql = """
                    SELECT
                        P.AGGREGATE,
                        P.PIPELINED,
                        P.DETERMINISTIC,
                        P.AUTHID AS "SECURITY_TYPE",
                        O.OBJECT_NAME AS "ROUTINE_NAME",
                        DBMS_METADATA.GET_DDL('PROCEDURE', O.OBJECT_NAME, O.OWNER) AS DLL
                    FROM 
                        ALL_OBJECTS O
                    LEFT JOIN
                        ALL_PROCEDURES P ON O.OWNER = P.OWNER AND O.OBJECT_NAME = P.OBJECT_NAME
                    WHERE 
                        O.OWNER = ?
                    AND 
                        O.OBJECT_TYPE = 'PROCEDURE'
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
            statement.setString(1, schema);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                DamengProcedure procedure = new DamengProcedure();
                String name = resultSet.getString("ROUTINE_NAME");
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = resultSet.getString("DLL");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<DamengRoutineParam> params = this.listProcedureParam(schema, name);
                    procedure.setParams(params);
                }
                String definition = createDefinition.substring(createDefinition.indexOf("\nAS\n") + 4);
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
                procedure.setName(name);
                procedure.setSchema(schema);
                procedure.setDefinition(definition);
                procedure.setSecurityType(securityType);
                procedure.setCreateDefinition(createDefinition);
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
     * 查询存储过程信息(完整信息)
     *
     * @param schema        模式名称
     * @param procedureName 过程名称
     * @return 存储过程对象
     */
    public DamengProcedure selectProcedure(String schema, String procedureName) {
        DamengSelectProcedureParam param = new DamengSelectProcedureParam();
        param.setFull(true);
        param.setSchema(schema);
        param.setProcedureName(procedureName);
        return this.selectProcedure(param);
    }

    /**
     * 查询存储过程信息(简要信息)
     *
     * @param schema        模式名称
     * @param procedureName 过程名称
     * @return 存储过程对象
     */
    public DamengProcedure selectProcedureSimple(String schema, String procedureName) {
        DamengSelectProcedureParam param = new DamengSelectProcedureParam();
        param.setFull(false);
        param.setSchema(schema);
        param.setProcedureName(procedureName);
        return this.selectProcedure(param);
    }

    /**
     * 查询存储过程信息
     *
     * @param param 查询参数
     * @return 存储过程对象
     */
    public DamengProcedure selectProcedure(DamengSelectProcedureParam param) {
        try {
            String schema = param.getSchema();
            String produceName = param.getProcedureName();
            String sql = """
                    SELECT
                        P.AGGREGATE,
                        P.PIPELINED,
                        P.DETERMINISTIC,
                        P.AUTHID AS "SECURITY_TYPE",
                        DBMS_METADATA.GET_DDL('PROCEDURE', O.OBJECT_NAME, O.OWNER) AS DLL
                    FROM 
                        ALL_OBJECTS O
                    LEFT JOIN 
                        ALL_PROCEDURES P ON O.OWNER = P.OWNER AND O.OBJECT_NAME = P.OBJECT_NAME
                    WHERE 
                        O.OWNER = ?
                    AND 
                        O.OBJECT_NAME = ?
                    AND 
                        O.OBJECT_TYPE = 'PROCEDURE'
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, produceName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            DamengProcedure procedure = new DamengProcedure();
            procedure.setSchema(schema);
            procedure.setName(produceName);
            // 遍历结果集
            while (resultSet.next()) {
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = resultSet.getString("DLL");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<DamengRoutineParam> params = this.listProcedureParam(schema, produceName);
                    procedure.setParams(params);
                }
                String definition = createDefinition.substring(createDefinition.indexOf("\nAS\n") + 4);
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
            return procedure;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 删除存储过程
     *
     * @param routine 存储过程
     */
    public void dropProcedure(DamengProcedure routine) {
        try {
            String sql = "DROP PROCEDURE IF EXISTS " + DBUtil.wrap(routine.getSchema(), routine.getName(), DBDialect.DAMENG);
            this.printSql(sql);
            Statement statement = this.getConnManager().connection(routine.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 创建过程
     *
     * @param param 参数
     */
    public void createProcedure(DamengCreateProcedureParam param) {
        try {
            String sql = DamengProcedureCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.getConnManager().connection(param.getSchema()).createStatement();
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
    public void alertProcedure(DamengAlertProcedureParam param) {
        try {
            String sql = DamengProcedureAlertSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.getConnManager().connection(param.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 删除函数
     *
     * @param function 函数
     */
    public void dropFunction(DamengFunction function) {
        try {
            String sql = "DROP FUNCTION IF EXISTS " + DBUtil.wrap(function.getSchema(), function.getName(), DBDialect.DAMENG);
            this.printSql(sql);
            Statement statement = this.getConnManager().connection(function.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询函数信息(完整信息)
     *
     * @param schema       模式名称
     * @param functionName 函数名称
     * @return 函数对象
     */
    public DamengFunction selectFunction(String schema, String functionName) {
        DamengSelectFunctionParam param = new DamengSelectFunctionParam();
        param.setFull(true);
        param.setSchema(schema);
        param.setFunctionName(functionName);
        return this.selectFunction(param);
    }

    /**
     * 查询函数信息(简要信息)
     *
     * @param schema       模式名称
     * @param functionName 函数名称
     * @return 函数对象
     */
    public DamengFunction selectFunctionSimple(String schema, String functionName) {
        DamengSelectFunctionParam param = new DamengSelectFunctionParam();
        param.setFull(false);
        param.setSchema(schema);
        param.setFunctionName(functionName);
        return this.selectFunction(param);
    }

    /**
     * 查询函数
     *
     * @param param 参数
     * @return 结果
     */
    public DamengFunction selectFunction(DamengSelectFunctionParam param) {
        try {
            String schema = param.getSchema();
            String functionName = param.getFunctionName();
            String sql = """
                    SELECT
                        P.AGGREGATE,
                        P.PIPELINED,
                        P.DETERMINISTIC,
                        P.AUTHID AS "SECURITY_TYPE",
                        DBMS_METADATA.GET_DDL('FUNCTION', O.OBJECT_NAME, O.OWNER) AS DLL
                    FROM 
                        ALL_OBJECTS O
                    LEFT JOIN 
                        ALL_PROCEDURES P ON O.OWNER = P.OWNER AND O.OBJECT_NAME = P.OBJECT_NAME
                    WHERE 
                        O.OWNER = ?
                    AND 
                        O.OBJECT_NAME = ?
                    AND 
                        O.OBJECT_TYPE = 'FUNCTION'
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, functionName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            DamengFunction function = new DamengFunction();
            function.setSchema(schema);
            function.setName(functionName);
            // 遍历结果集
            while (resultSet.next()) {
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = resultSet.getString("DLL");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<DamengRoutineParam> params = this.listFunctionParam(schema, functionName);
                    function.setParams(params);
                }
                String definition = createDefinition.substring(createDefinition.indexOf("\nAS\n") + 4);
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
                    function.setCharacteristic(characteristic.substring(1));
                }
                function.setSchema(schema);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setCreateDefinition(createDefinition);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return function;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 创建函数
     *
     * @param param 参数
     */
    public void createFunction(DamengCreateFunctionParam param) {
        try {
            String sql = DamengFunctionCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.getConnManager().connection(param.getSchema()).createStatement();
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
     * @param param 查询参数
     * @return 记录对象
     */
    public DamengRecord selectRecord(DamengSelectRecordParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.getConnManager().connection(schema);
            DamengRecordPrimaryKey primaryKey = param.getPrimaryKey();
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, tableName, DBDialect.DAMENG))
                    .append(" WHERE ")
                    .append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DAMENG))
                    .append(" = ?");
            String sql = builder.toString();
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setObject(1, primaryKey.data());
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            DamengColumns columns = ShellDamengHelper.parseColumns(resultSet);
            DamengRecord record = new DamengRecord(columns);
            while (resultSet.next()) {
                for (DamengColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    data = ShellDamengDataUtil.valueStandardization(column, data);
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

    /**
     * 查询客户端字符集
     *
     * @return 字符集
     */
    public String selectClientCharacter() {
        // 达梦客户端字符集，返回默认值
        return "UTF-8";
    }

    /**
     * 判断表是否存在自增列
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 存在返回true，否则返回false
     */
    public boolean existAutoIncrement(String schema, String tableName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            boolean exist = false;
            //            if (this.isDbaRole()) {
            //                // String sql = "SELECT COUNT(*) FROM ALL_CONSTRAINTS WHERE OWNER = ? AND TABLE_NAME = ? AND CONSTRAINT_TYPE = 'P'";
            //                String sql = """
            //                        SELECT
            //                            COUNT(*)
            //                        FROM
            //                            SYSCOLUMNS C, SYSOBJECTS O
            //                        WHERE
            //                            C.ID = O.ID
            //                        AND
            //                            O.NAME = ?
            //                        AND
            //                            O.SCHID = (SELECT ID FROM SYSOBJECTS WHERE NAME = ? AND TYPE$ = 'SCH')
            //                        AND
            //                            C.INFO2 = 1;
            //                        """;
            //                this.printSql(sql);
            //                PreparedStatement stmt = connection.prepareStatement(sql);
            //                stmt.setString(1, tableName);
            //                stmt.setString(2, schema);
            //                ResultSet resultSet = stmt.executeQuery();
            //                DBUtil.printMetaData(resultSet);
            //                exist = resultSet.next() && resultSet.getInt(1) > 0;
            //                IOUtil.close(resultSet);
            //                IOUtil.close(stmt);
            //            } else {
            String sql = "SELECT * FROM " + DBUtil.wrap(schema, tableName, DBDialect.DAMENG) + " WHERE 1=0";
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
            //            }
            return exist;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询主键约束列表
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 主键约束名称列表
     */
    public List<String> selectePrimaryKeys(String schema, String tableName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = "SELECT *  FROM ALL_CONSTRAINTS WHERE OWNER = ? AND TABLE_NAME = ? AND CONSTRAINT_TYPE = 'P'";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, schema);
            stmt.setString(2, tableName);
            ResultSet resultSet = stmt.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<String> primaryKeys = new ArrayList<>();
            while (resultSet.next()) {
                primaryKeys.add(resultSet.getString("CONSTRAINT_NAME"));
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            return primaryKeys;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 克隆表
     *
     * @param schema        数据库
     * @param tableName     表名称
     * @param newTableName  新表名称
     * @param includeRecord 是否包含数据
     * @return 克隆表名称
     */
    public String cloneTable(String schema, String tableName, String newTableName, boolean includeRecord) {
        // 查询检查
        List<DamengCheck> checks = this.selectChecks(schema, tableName);
        // 查询触发器
        List<DamengTrigger> triggers = this.selectTriggers(schema, tableName);
        // 查询外键
        List<DamengForeignKey> foreignKeys = this.selectForeignKeys(schema, tableName);
        if (checks != null) {
            for (DamengCheck check : checks) {
                check.setName(check.getName() + DBUtil.genCloneName());
                check.clearStatus();
                check.clearOriginalData();
                check.setCreated(true);
            }
        }
        if (triggers != null) {
            for (DamengTrigger trigger : triggers) {
                trigger.setName(trigger.getName() + DBUtil.genCloneName());
                trigger.clearStatus();
                trigger.clearOriginalData();
                trigger.setCreated(true);
            }
        }
        //         if (indexes != null) {
        //             for (DamengIndex index : indexes) {
        //                 index.setName(index.getName() + DBUtil.genCloneName());
        //                 index.clearStatus();
        //                 index.clearOriginalData();
        //                 index.setCreated(true);
        //             }
        //         }
        if (foreignKeys != null) {
            for (DamengForeignKey foreignKey : foreignKeys) {
                foreignKey.setName(foreignKey.getName() + DBUtil.genCloneName());
                foreignKey.clearStatus();
                foreignKey.clearOriginalData();
                foreignKey.setCreated(true);
            }
        }

        try {
            Connection connection = this.getConnManager().connection(schema);
            // 克隆基本的表结构
            //            String sql = "CREATE TABLE " + DBUtil.wrap(schema, newTableName, DBDialect.DAMENG);
            //            if (!includeRecord) {
            //                sql = sql + " AS SELECT * FROM " + DBUtil.wrap(schema, tableName, DBDialect.DAMENG);
            //                sql = sql + " WHERE 1 = 0";
            //            } else {
            //                sql = sql + " LIKE " + DBUtil.wrap(schema, tableName, DBDialect.DAMENG);
            //            }
            String sql = this.showCreateTable(schema, tableName);
            sql = sql.replace(DBUtil.wrap(schema, tableName, DBDialect.DAMENG), DBUtil.wrap(schema, newTableName, DBDialect.DAMENG));
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
            DamengTable table = new DamengTable();
            table.setSchema(schema);
            table.setName(newTableName);

            // 克隆表结构的检查、外键、触发器
            DamengAlertTableParam alertTableParam = new DamengAlertTableParam();
            alertTableParam.setTable(table);
            alertTableParam.setChecks(DBObjects.of(checks));
            alertTableParam.setTriggers(DBObjects.of(triggers));
            alertTableParam.setForeignKeys(DBObjects.of(foreignKeys));
            this.alertTable(alertTableParam);

            // 克隆数据
            if (includeRecord) {
                // 查询字段列表
                DamengSelectColumnParam param = new DamengSelectColumnParam();
                param.setSchema(schema);
                param.setTableName(newTableName);
                DamengColumns columns = new DamengColumns(this.selectColumns(param));
                StringBuilder builder = new StringBuilder();
                for (DamengColumn column : columns) {
                    builder.append(DBUtil.wrap(column.getName(), DBDialect.DAMENG))
                            .append(" ,");
                }
                StringUtil.deleteLast(builder, ",");

                // 处理数据
                String sql1 = "SET IDENTITY_INSERT " + DBUtil.wrap(newTableName, DBDialect.DAMENG) + " ON;";
                String sql2 = "INSERT INTO " + DBUtil.wrap(schema, newTableName, this.dialect())
                        + "(" + builder + ")"
                        + " SELECT " + builder + " FROM " + DBUtil.wrap(schema, tableName, this.dialect());
                String sql3 = "SET IDENTITY_INSERT " + DBUtil.wrap(newTableName, DBDialect.DAMENG) + " OFF;";
                connection.setAutoCommit(false);
                Statement statement = connection.createStatement();
                this.printSql(sql1);
                statement.execute(sql1);
                this.printSql(sql2);
                statement.executeUpdate(sql2);
                this.printSql(sql3);
                statement.execute(sql3);
                connection.commit();
                IOUtil.close(statement);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return newTableName;
    }

    /**
     * 克隆视图
     *
     * @param schema      数据库
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     */
    public void cloneView(String schema, String viewName, String newViewName) {
        String sql = this.showCreateView(schema, viewName);
        try {
            sql = sql.replace("VIEW " + DBUtil.wrap(viewName, DBDialect.DAMENG), "VIEW " + DBUtil.wrap(newViewName, DBDialect.DAMENG));
            sql = sql.replace("VIEW " + DBUtil.wrap(schema, viewName, DBDialect.DAMENG), "VIEW " + DBUtil.wrap(schema, newViewName, DBDialect.DAMENG));
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 克隆函数
     *
     * @param schema          数据库
     * @param functionName    函数名称
     * @param newFunctionName 新函数名称
     */
    public void cloneFunction(String schema, String functionName, String newFunctionName) {
        String sql = this.showCreateFunction(schema, functionName);
        try {
            sql = sql.replace("FUNCTION " + DBUtil.wrap(functionName, DBDialect.DAMENG), "FUNCTION " + DBUtil.wrap(newFunctionName, DBDialect.DAMENG));
            sql = sql.replace("FUNCTION " + DBUtil.wrap(schema, functionName, DBDialect.DAMENG), "FUNCTION " + DBUtil.wrap(schema, newFunctionName, DBDialect.DAMENG));
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 克隆过程
     *
     * @param schema           数据库
     * @param procedureName    过程名称
     * @param newProcedureName 新过程名称
     */
    public void cloneProcedure(String schema, String procedureName, String newProcedureName) {
        String sql = this.showCreateProcedure(schema, procedureName);
        try {
            sql = sql.replace("PROCEDURE " + DBUtil.wrap(procedureName, DBDialect.DAMENG), "PROCEDURE " + DBUtil.wrap(newProcedureName, DBDialect.DAMENG));
            sql = sql.replace("PROCEDURE " + DBUtil.wrap(schema, procedureName, DBDialect.DAMENG), "PROCEDURE " + DBUtil.wrap(schema, newProcedureName, DBDialect.DAMENG));
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询例程参数列表
     *
     * @param schema      模式名称
     * @param routineName 例程名称
     * @param routineType 例程类型
     * @return 例程参数列表
     * @throws Exception 异常
     */
    public List<DamengRoutineParam> listRoutineParam(String schema, String routineName, String routineType) throws Exception {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                    	A.POSITION,
                    	A.DATA_TYPE,
                    	A.DATA_LENGTH AS SIZE,
                    	A.DATA_SCALE AS DIGITS,
                    	A.IN_OUT AS PARAMETER_MODE,
                    	A.ARGUMENT_NAME AS PARAMETER_NAME,
                    	A.CHARACTER_SET_NAME
                    FROM
                    	ALL_ARGUMENTS A
                    WHERE
                    	A.OWNER = ?
                    AND
                    	A.OBJECT_NAME = ?
                    AND
                    	A.PACKAGE_NAME IS NULL
                    """;
            List<DamengRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, routineName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                DamengRoutineParam param = new DamengRoutineParam();
                param.setSize(resultSet.getInt("SIZE"));
                param.setDigits(resultSet.getInt("DIGITS"));
                param.setPosition(resultSet.getInt("POSITION"));
                param.setType(resultSet.getString("DATA_TYPE"));
                param.setName(resultSet.getString("PARAMETER_NAME"));
                param.setMode(resultSet.getString("PARAMETER_MODE"));
                param.setCharset(resultSet.getString("CHARACTER_SET_NAME"));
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
     * 查询函数参数列表
     *
     * @param schema       模式名称
     * @param functionName 函数名称
     * @return 参数列表
     * @throws Exception 异常
     */
    public List<DamengRoutineParam> listFunctionParam(String schema, String functionName) throws Exception {
        return listRoutineParam(schema, functionName, "FUNCTION");
    }

    /**
     * 查询过程参数列表
     *
     * @param schema        模式名称
     * @param procedureName 过程名称
     * @return 参数列表
     * @throws Exception 异常
     */
    public List<DamengRoutineParam> listProcedureParam(String schema, String procedureName) throws Exception {
        return listRoutineParam(schema, procedureName, "PROCEDURE");
    }

    //    private Boolean dbaRole;
    //
    //    private final Object dbaRoleLock = new Object();
    //
    //    private boolean isDbaRole() {
    //        if (this.dbaRole == null) {
    //            synchronized (this.dbaRoleLock) {
    //                ResultSet resultSet = null;
    //                try {
    //                    Statement statement = this.getConnManager().connection().createStatement();
    //                    String sql = "SELECT COUNT(*) FROM SYSOBJECTS";
    //                    this.printSql(sql);
    //                    resultSet = statement.executeQuery(sql);
    //                    this.dbaRole = true;
    //                } catch (Exception ex) {
    //                    this.dbaRole = false;
    //                } finally {
    //                    IOUtil.close(resultSet);
    //                }
    //            }
    //        }
    //        return this.dbaRole;
    //    }

    /**
     * 查询父表
     *
     * @param schema 模式
     * @param table  表名称
     */
    public List<String> selectParentTables(String schema, String table) {
        List<String> parents = new ArrayList<>();
        List<DamengForeignKey> foreignKeys = this.selectForeignKeys(schema, table);
        for (DamengForeignKey foreignKey : foreignKeys) {
            String parentTable = foreignKey.getReferencedTable();
            parents.add(parentTable);
        }
        return parents;
    }

    /**
     * 创建序列
     *
     * @param param 参数
     */
    public void createSequence(DamengCreateSequenceParam param) {
        try {
            String sql = DamengSequenceCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.getConnManager().connection(param.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    public int sequenceSize(String schema) {
        int size = 0;
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        ALL_OBJECTS
                    WHERE
                        OWNER = ?
                    AND
                        OBJECT_TYPE = 'SEQUENCE'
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return size;
    }

    public List<DamengSequence> selectSequencesSimple(String schema) {
        DamengSelectSequenceParam param = new DamengSelectSequenceParam();
        param.setFull(false);
        param.setSchema(schema);
        return this.selectSequences(param);
    }

    public void cloneSequence(String schema, String sequenceName, String newSequenceName) {
        String sql = this.showCreateSequence(schema, sequenceName);
        try {
            sql = sql.replace("SEQUENCE " + DBUtil.wrap(sequenceName, DBDialect.DAMENG), "SEQUENCE " + DBUtil.wrap(newSequenceName, DBDialect.DAMENG));
            sql = sql.replace("SEQUENCE " + DBUtil.wrap(schema, sequenceName, DBDialect.DAMENG), "SEQUENCE " + DBUtil.wrap(schema, newSequenceName, DBDialect.DAMENG));
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    public DamengSequence selectSequence(String schema, String sequenceName) {
        try {
            PreparedStatement statement;
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                        SEQUENCE_OWNER,
                        MIN_VALUE,
                        MAX_VALUE,
                        CACHE_SIZE,
                        CYCLE_FLAG,
                        ORDER_FLAG,
                        INCREMENT_BY,
                        LAST_NUMBER AS CURRENT_VALUE,
                        DBMS_METADATA.GET_DDL('SEQUENCE', SEQUENCE_NAME, SEQUENCE_OWNER) AS DLL
                    FROM
                        ALL_SEQUENCES
                    WHERE
                        SEQUENCE_OWNER = ?
                    AND
                        SEQUENCE_NAME = ?;
                    """;
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, sequenceName);
            ResultSet resultSet = statement.executeQuery();
            DamengSequence sequence = new DamengSequence();
            sequence.setName(sequenceName);
            while (resultSet.next()) {
                String createDefinition = resultSet.getString("DLL");
                String cycleFlag = resultSet.getString("CYCLE_FLAG");
                String orderFlag = resultSet.getString("ORDER_FLAG");
                sequence.setSchema(schema);
                sequence.setMinVal(ShellSequenceUtil.getBigInteger(resultSet, "MIN_VALUE"));
                sequence.setMaxVal(ShellSequenceUtil.getBigInteger(resultSet, "MAX_VALUE"));
                sequence.setCacheSize(ShellSequenceUtil.getBigInteger(resultSet, "CACHE_SIZE"));
                sequence.setCurrentVal(ShellSequenceUtil.getBigInteger(resultSet, "CURRENT_VALUE"));
                sequence.setIncrementBy(ShellSequenceUtil.getBigInteger(resultSet, "INCREMENT_BY"));
                sequence.setCreateDefinition(createDefinition);
                sequence.setCycle(StringUtil.equalsIgnoreCase("Y", cycleFlag));
                sequence.setOrder(StringUtil.equalsIgnoreCase("Y", orderFlag));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return sequence;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    public void dropSequence(DamengSequence sequence) {
        try {
            String sql = "DROP Sequence IF EXISTS " + DBUtil.wrap(sequence.getSchema(), sequence.getName(), DBDialect.DAMENG);
            this.printSql(sql);
            Statement statement = this.getConnManager().getConnection(sequence.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    public void renameSequence(String schema, String oldSequenceName, String newSequenceName) {
        try {
            this.cloneSequence(schema, oldSequenceName, newSequenceName);
            DamengSequence sequence = new DamengSequence();
            sequence.setSchema(schema);
            sequence.setName(oldSequenceName);
            this.dropSequence(sequence);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    public void alertSequence(DamengAlertSequenceParam param) {
        Connection connection = null;
        try {
            String sql = DamengSequenceAlertSqlGenerator.generateSqlSingle(param);
            // 无变化
            if (StringUtil.isBlank(sql)) {
                return;
            }
            String schema = param.getSchema();
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            this.printSql(sql);
            statement.executeUpdate(sql);
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.dialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }
}
