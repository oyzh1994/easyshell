package cn.oyzh.easyshell.db2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.param.ShellColumnSelectParam;
import cn.oyzh.easyshell.db.param.ShellFunctionSelectParam;
import cn.oyzh.easyshell.db.param.ShellIndexSelectParam;
import cn.oyzh.easyshell.db.param.ShellProcedureSelectParam;
import cn.oyzh.easyshell.db.param.ShellRecordSelectParam;
import cn.oyzh.easyshell.db.param.ShellSequenceSelectParam;
import cn.oyzh.easyshell.db.param.ShellTableSelectParam;
import cn.oyzh.easyshell.db.param.ShellTriggerSelectParam;
import cn.oyzh.easyshell.db.param.ShellTypeSelectParam;
import cn.oyzh.easyshell.db.param.ShellViewSelectParam;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.db.type.ShellTypeHelper;
import cn.oyzh.easyshell.db2.check.Db2Check;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.column.Db2Columns;
import cn.oyzh.easyshell.db2.database.Db2Database;
import cn.oyzh.easyshell.db2.foreignKey.Db2ForeignKey;
import cn.oyzh.easyshell.db2.function.Db2AlertFunctionParam;
import cn.oyzh.easyshell.db2.function.Db2CreateFunctionParam;
import cn.oyzh.easyshell.db2.function.Db2Function;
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
import cn.oyzh.easyshell.db2.index.Db2Index;
import cn.oyzh.easyshell.db2.procedure.Db2AlertProcedureParam;
import cn.oyzh.easyshell.db2.procedure.Db2CreateProcedureParam;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.db2.record.Db2DeleteRecordParam;
import cn.oyzh.easyshell.db2.record.Db2InsertRecordParam;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2RecordFilter;
import cn.oyzh.easyshell.db2.record.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.record.Db2UpdateRecordParam;
import cn.oyzh.easyshell.db2.routine.Db2RoutineParam;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.db2.sequence.Db2AlertSequenceParam;
import cn.oyzh.easyshell.db2.sequence.Db2CreateSequenceParam;
import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
import cn.oyzh.easyshell.db2.table.Db2AlertTableParam;
import cn.oyzh.easyshell.db2.table.Db2CreateTableParam;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.trigger.Db2Trigger;
import cn.oyzh.easyshell.db2.type.Db2TypeDefinition;
import cn.oyzh.easyshell.db2.view.Db2AlertViewParam;
import cn.oyzh.easyshell.db2.view.Db2CreateViewParam;
import cn.oyzh.easyshell.db2.view.Db2View;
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
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ComplexValueUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
import cn.oyzh.easyshell.util.driver.ShellDriverReflectionUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBConnConfig;
import cn.oyzh.fx.db.DBConnManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.sql.DBDb2Pagination;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.util.DBDataUtil;
import cn.oyzh.fx.db.util.DBUtil;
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
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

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
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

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
            JulLog.warn("Db2 client start error", ex);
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
            JulLog.warn("Db2 client close error.", ex);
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
            String sql = "SELECT COUNT(*) FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TYPE = 'T'";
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
            String sql = "SELECT COUNT(*) FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ?";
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
    public DBQueryResults<ShellDb2ExecuteResult> executeSql(String schema, String sql) {
        DBQueryResults<ShellDb2ExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DB2);
            List<String> list = parser.parseSql();
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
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
    public DBQueryResults<ShellDb2ExecuteResult> executeSql(String sql) {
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
                        SYSCAT.ROUTINES
                    WHERE
                        ROUTINESCHEMA = ?
                    AND
                        ROUTINETYPE = 'P'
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
                        SYSCAT.ROUTINES
                    WHERE
                        ROUTINESCHEMA = ?
                    AND
                        ROUTINETYPE = 'F'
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
    public void alertFunction(Db2AlertFunctionParam param) {
        try {
            Db2Function function = param.getFunction();
            if (function != null && StringUtil.isBlank(function.getReturnType())) {
                Db2Function original = this.selectFunction(param.getSchema(), function.getName());
                if (original != null && StringUtil.isNotBlank(original.getReturnType())) {
                    function.setReturnParam(original.getReturnParam());
                }
            }
            if (function == null || StringUtil.isBlank(function.getReturnType())) {
                throw new ShellException("Db2 function return type is required");
            }
            Connection connection = this.getConnManager().connection(param.getSchema());
            Statement statement = connection.createStatement();
            String sql = Db2FunctionAlertSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            this.assertFunctionValid(connection, param.getSchema(), function.getName());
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
    public List<Db2Trigger> selectTriggers(String schema) {
        ShellTriggerSelectParam param = new ShellTriggerSelectParam();
        param.setFull(true);
        param.setSchema(schema);
        return this.selectTriggers(param);
    }

    /**
     * 查询触发器列表(简要信息)
     *
     * @param schema 模式
     * @return 触发器列表
     */
    public List<Db2Trigger> selectTriggersSimple(String schema) {
        ShellTriggerSelectParam param = new ShellTriggerSelectParam();
        param.setFull(false);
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
    public List<Db2Trigger> selectTriggers(String schema, String tableName) {
        ShellTriggerSelectParam param = new ShellTriggerSelectParam();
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
    //    public List<Db2Trigger> selectTriggers(ShellTriggerSelectParam param) {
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
    //            List<Db2Trigger> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                Db2Trigger trigger = new Db2Trigger();
    //                String name = resultSet.getString("TRIGGER_NAME");
    //                String type = resultSet.getString("TRIGGER_TYPE");
    //                String createDefinition = resultSet.getString("DLL");
    //                String definition = resultSet.getString("ACTION_STATEMENT");
    //                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
    //                String manipulation = resultSet.getString("EVENT_MANIPULATION");
    //                trigger.setName(name);
    //                trigger.setTableName(tableName);
    //                trigger.setCreateDefinition(createDefinition);
    //                trigger.setDefinition(ShellDb2Helper.fixTiggerDefinition(definition));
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
    public DBObjects<Db2Trigger> selectTriggers(ShellTriggerSelectParam param) {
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
            String actionStatementColumn = param.isFull()
                    ? "A.TEXT AS ACTION_STATEMENT"
                    : "NULL AS ACTION_STATEMENT";
            if (param.getTableName() == null) {
                String sql = """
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
                        """.formatted(actionStatementColumn);
                statement = connection.prepareStatement(sql);
                statement.setString(1, schema);
            } else {
                String sql = """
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
                        AND
                            A.TABNAME = ?
                        """.formatted(actionStatementColumn);
                this.printSql(sql);
                statement = connection.prepareStatement(sql);
                statement.setString(1, schema);
                statement.setString(2, param.getTableName());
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    public List<Db2Sequence> selectSequences(String schema) {
        ShellSequenceSelectParam param = new ShellSequenceSelectParam();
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
    public DBObjects<Db2Sequence> selectSequences(ShellSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
            PreparedStatement statement;
            Connection connection = this.getConnManager().connection(schema);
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
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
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
                sequence.setCurrentVal(sequenceNumber(resultSet, "CURRENT_VALUE"));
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    @Override
    public List<Db2TypeDefinition> selectTypes(String schema) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            List<Db2TypeDefinition> list = new ArrayList<>();
            // DB2没有Oracle的对象类型/集合类型，这里展示用户定义的DISTINCT/STRUCTURED类型
            String sql = """
                    SELECT TYPENAME AS TYPE_NAME, METATYPE AS TYPECODE
                    FROM SYSCAT.DATATYPES
                    WHERE TYPESCHEMA = ?
                      AND METATYPE IN ('T', 'S')
                    ORDER BY TYPENAME
                    """;
            this.printSql(sql);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        Db2TypeDefinition type = new Db2TypeDefinition();
                        type.setName(resultSet.getString("TYPE_NAME"));
                        type.setObjectType(resultSet.getString("TYPECODE"));
                        list.add(type);
                    }
                }
            }
            for (Db2TypeDefinition type : list) {
                type.setCreateDefinition(ShellDb2Helper.getTypeDefinition(connection, schema, type.getName()));
            }
            return sortTypes(list);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    private void collectTypeDependencies(Connection connection, String schema,
                                         Map<String, Db2TypeDefinition> typeMap, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Db2TypeDefinition type = typeMap.get(resultSet.getString(1).toUpperCase());
                    String referenced = resultSet.getString(2);
                    if (type == null || StringUtil.isBlank(referenced)) {
                        continue;
                    }
                    String dependency = referenced.toUpperCase();
                    if (typeMap.containsKey(dependency) && !type.getDependencies().contains(dependency)) {
                        type.getDependencies().add(dependency);
                    }
                }
            }
        }
    }

    private static List<Db2TypeDefinition> sortTypes(List<Db2TypeDefinition> types) {
        Map<String, Db2TypeDefinition> typeMap = new LinkedHashMap<>();
        for (Db2TypeDefinition type : types) {
            typeMap.put(type.getName().toUpperCase(), type);
        }
        List<Db2TypeDefinition> result = new ArrayList<>(types.size());
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (Db2TypeDefinition type : types) {
            sortType(type, typeMap, visited, visiting, result);
        }
        return result;
    }

    private static void sortType(Db2TypeDefinition type, Map<String, Db2TypeDefinition> typeMap,
                                 Set<String> visited, Set<String> visiting, List<Db2TypeDefinition> result) {
        String name = type.getName().toUpperCase();
        if (visited.contains(name) || visiting.contains(name)) {
            return;
        }
        visiting.add(name);
        for (String dependency : type.getDependencies()) {
            Db2TypeDefinition referenced = typeMap.get(dependency);
            if (referenced != null) {
                sortType(referenced, typeMap, visited, visiting, result);
            }
        }
        visiting.remove(name);
        if (visited.add(name)) {
            result.add(type);
        }
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version = "";
        try {
            Connection connection = this.getConnManager().connection();
            version = connection.getMetaData().getDatabaseProductVersion();
            if (version != null) {
                version = version.replace("\n", " ");
            }
            this.putProperty("version", version);
        } catch (Exception e) {
            e.printStackTrace();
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

    @Override
    public String selectProduct() {
        if (this.hasProperty("product")) {
            return this.getProperty("product");
        }
        String product = "";
        try {
            Connection connection = this.getConnManager().connection();
            product = connection.getMetaData().getDatabaseProductName();
            this.putProperty("product", product);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return product;
    }

    //public void dropEvent(String schema, Db2Event event) {
    //    try {
    //        String sql = "DROP EVENT " + DBUtil.wrap(event.getschema(), event.getName(), DBDialect.DB2);
    //        this.printSql(sql);
    //        Statement statement = this.getConnManager().connection(schema).createStatement();
    //        statement.executeUpdate(sql);
    //        IOUtil.close(statement);
    //    } catch (Exception ex) {
    //        ex.printStackTrace();
    //        throw new ShellException(ex);
    //    }
    //}

    //    public void createEvent(String schema, Db2Event event) {
    //        try {
    //            String sql = Db2EventCreateSqlGenerator.generateSql(event);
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
    //    public void alertEvent(String schema, Db2Event event) {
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

    //    public Db2Event selectEvent(String schema, String eventName) {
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
    //            Db2Event event = new Db2Event();
    //            while (resultSet.next()) {
    //                String expr = resultSet.getString("EXPR");
    //                String status = resultSet.getString("STATUS");
    //                String action = resultSet.getString("ACTION");
    //                event.setName(eventName);
    //                event.setStatus("TRUE".equalsIgnoreCase(status) ? "ENABLE" : "DISABLE");
    //                Db2Helper.parseJobExpr(expr, event);
    //                Db2Helper.parseJobAction(action, event);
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

    //    public List<Db2Event> events(String schema) {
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
    //            List<Db2Event> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                String name = resultSet.getString("NAME");
    //                String expr = resultSet.getString("EXPR");
    //                String status = resultSet.getString("STATUS");
    //                String action = resultSet.getString("ACTION");
    //                Db2Event event = new Db2Event();
    //                event.setName(name);
    //                event.setStatus("TRUE".equalsIgnoreCase(status) ? "ENABLE" : "DISABLE");
    //                Db2Helper.parseJobExpr(expr, event);
    //                Db2Helper.parseJobAction(action, event);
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

    //    public boolean isSupportEventFeature() {
    //        return this.isSupportFeature(DBFeature.EVENT);
    //    }

    /**
     * 查询表列表(完整信息)
     *
     * @param schema 模式名称
     * @return 表列表
     */
    public List<Db2Table> selectTables(String schema) {
        ShellTableSelectParam param = new ShellTableSelectParam();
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
    public List<Db2Table> selectTablesSimple(String schema) {
        ShellTableSelectParam param = new ShellTableSelectParam();
        param.setFull(false);
        param.setSchema(schema);
        return this.selectTables(param);
    }

    /**
     * 查询表列表
     *
     * @param param 查询参数
     * @return 表列表
     */
    public List<Db2Table> selectTables(ShellTableSelectParam param) {
        try {
            String schema = param.getSchema();
            List<Db2Table> tables = new ArrayList<>();
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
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
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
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
            if (param.isFull()) {
                for (Db2Table table : tables) {
                    table.setCreateDefinition(ShellDb2Helper.getTableDefinition(
                            connection, schema, table.getName()));
                }
            }
            DBName.sortItems(tables);
            return tables;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    //    public List<Db2Table> selectTablesSimple(String schema) {
    //        try {
    //            List<Db2Table> tables = new ArrayList<>();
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
    //                Db2Table table = new Db2Table();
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
    public List<Db2Column> selectColumns(ShellColumnSelectParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Db2Columns columns = new Db2Columns();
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
            Connection connection = this.getConnManager().connection(schema);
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
                        ex.printStackTrace();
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
    private void initAutoIncrement(Connection connection, String schema, String name, Db2Columns columns, boolean isView) throws SQLException {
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

    private static boolean assignsSequenceNextValue(String triggerBody, String columnName) {
        return findSequenceNextValueStatement(triggerBody, columnName) != null;
    }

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

    private static String findSequenceNextValueStatement(String triggerBody, String columnName) {
        if (StringUtil.isBlank(triggerBody) || StringUtil.isBlank(columnName)) {
            return null;
        }
        String normalizedColumn = Pattern.quote(columnName.toUpperCase());
        // DB2 触发器使用 REFERENCING NEW AS N，Oracle 使用 :NEW.
        Pattern target = Pattern.compile("(?::NEW\\s*\\.|(?<![A-Z0-9_$#])N\\s*\\.)\\s*\"?"
                + normalizedColumn + "\"?", Pattern.CASE_INSENSITIVE);
        for (String statement : triggerBody.split(";")) {
            String upper = statement.toUpperCase();
            if ((upper.contains("NEXTVAL") || upper.contains("NEXT VALUE FOR"))
                    && target.matcher(statement).find()) {
                return statement;
            }
        }
        return null;
    }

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

    private static Integer columnDigits(String type, int scale) {
        return StringUtil.equalsAnyIgnoreCase(type, "DECIMAL", "NUMERIC") ? scale : null;
    }

    private static BigInteger sequenceNumber(ResultSet resultSet, String column) throws SQLException {
        return ShellSequenceUtil.getBigInteger(resultSet, column);
    }

    /**
     * 查询记录列表
     *
     * @param param 查询参数
     * @return 记录列表
     */
    public List<Db2Record> selectRecords(ShellRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param) {
        try {
            Connection connection = this.getConnManager().connection(param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), DBDialect.DB2));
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
                columns = param.getColumns();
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

    /**
     * 查询记录总数
     *
     * @param param 查询参数
     * @return 记录总数
     */
    public long selectRecordCount(ShellRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param) {
        long count = 0;
        try {
            Connection connection = this.getConnManager().connection(param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), DBDialect.DB2));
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
    public int insertRecord(Db2InsertRecordParam param) {
        if (param == null || param.getRecord() == null) {
            return 0;
        }
        try {
            Db2RecordPrimaryKey primaryKey = param.getPrimaryKey();
            DBRecordData recordData = param.getRecord();
            List<DBColumn> insertColumns = recordData.entries().stream()
                    .map(Map.Entry::getKey)
                    .filter(column -> !recordData.isDefaultValueSequence(column.getName()))
                    .toList();
            StringBuilder builder = new StringBuilder();
            builder.append("INSERT INTO ")
                    .append(DBUtil.wrap(param.getSchema(), param.getTableName(), DBDialect.DB2))
                    .append("(");
            for (DBColumn column : insertColumns) {
                builder.append(DBUtil.wrap(column.getName(), DBDialect.DB2)).append(",");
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
            Connection connection = this.getConnManager().connection(param.getSchema());
            String insertSql = builder.toString();
            // 普通值与 LOB/复杂值统一走 PreparedStatement + GeneratedKeys。
            // DB2 不支持 Oracle 风格的 BEGIN INSERT ... RETURNING ... INTO ?; END;。
            return this.insertRecordDirect(connection, insertSql, insertColumns, recordData, primaryKey,
                    param.getSchema(), param.getTableName());
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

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
                .append(DBUtil.wrap(schema, tableName, DBDialect.DB2))
                .append("(");
        for (DBColumn column : baseColumns) {
            builder.append(DBUtil.wrap(column.getName(), DBDialect.DB2)).append(",");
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
            builder.append(", ").append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DB2));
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
                    .append(DBUtil.wrap(schema, tableName, DBDialect.DB2))
                    .append(" SET ")
                    .append(DBUtil.wrap(column.getName(), DBDialect.DB2))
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

    private void bindInsertValues(PreparedStatement statement, List<DBColumn> insertColumns,
                                  DBRecordData recordData) throws SQLException {
        int index = 1;
        for (DBColumn column : insertColumns) {
            index = this.bindInsertValue(
                    statement, column, recordData.value(column.getName()), index);
        }
    }

    private int bindInsertValue(PreparedStatement statement, DBColumn column, Object value, int index)
            throws SQLException {
        return this.bindValue(statement.getConnection(), statement, column, value, index);
    }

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

    private boolean isIntervalYmColumn(DBColumn column) {
        String type = column.getType();
        return type != null && type.toUpperCase().contains("INTERVAL YEAR");
    }

    private boolean isIntervalDsColumn(DBColumn column) {
        String type = column.getType();
        return type != null && type.toUpperCase().contains("INTERVAL DAY");
    }

    private boolean isTimestampTzColumn(DBColumn column) {
        String type = column.getType();
        if (type == null) {
            return false;
        }
        String upper = type.toUpperCase();
        return (upper.contains("TIMESTAMP") && upper.contains("WITH TIME ZONE")
                && !upper.contains("LOCAL TIME ZONE"))
                || "TIMESTAMPTZ".equals(upper);
    }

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

    private void setDb2Object(PreparedStatement statement, int index, Object value)
            throws SQLException {
        try {
            ShellDriverReflectionUtil.invoke(statement, "setDb2Object", index, value);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            throw new SQLException("Failed to bind Db2 JDBC object", ex);
        }
    }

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

    private boolean isLobColumn(DBColumn column) {
        return column.supportText() || column.supportBinary();
    }

    private boolean isComplexType(DBColumn column) {
        return column instanceof Db2Column db2Column
                && (db2Column.isObjectType() || db2Column.isCollectionType());
    }

    private boolean isLongColumn(DBColumn column) {
        // DB2 LUW 的长字符串类型为 LONG VARCHAR
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "LONG VARCHAR", "LONG", "LONG RAW");
    }

    private boolean isActualLobColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(),
                "CLOB", "DBCLOB", "BLOB", "NCLOB");
    }

    private boolean isDeferredLobColumn(DBColumn column) {
        return this.isActualLobColumn(column) || this.isXmlTypeColumn(column);
    }

    private boolean requiresSplitInsert(List<DBColumn> insertColumns) {
        return insertColumns.stream().anyMatch(this::isLongColumn)
                && insertColumns.stream().anyMatch(this::isActualLobColumn);
    }

    private boolean isXmlTypeColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "XML", "XMLTYPE");
    }

    private boolean hasXmlContent(Object value) {
        return value instanceof CharSequence sequence && !sequence.isEmpty();
    }

    private boolean isClobColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "CLOB", "DBCLOB", "LONG VARCHAR");
    }

    private boolean isNclobColumn(DBColumn column) {
        // DB2 LUW 用 DBCLOB 存储双字节大文本
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "DBCLOB", "NCLOB");
    }

    private boolean isBlobColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(),
                "BLOB", "BINARY", "VARBINARY");
    }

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

    /**
     * 删除记录
     *
     * @param param 删除参数
     * @return 受影响的行数
     */
    public int deleteRecord(Db2DeleteRecordParam param) {
        try {
            int updateCount;
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.getConnManager().connection(schema);
            StringBuilder builder = new StringBuilder();
            builder.append("DELETE FROM ")
                    .append(DBUtil.wrap(schema, tableName, DBDialect.DB2))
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
                        builder.append(DBUtil.wrap(colName, DBDialect.DB2))
                                .append(" = ?");
                    } else {
                        builder.append(DBUtil.wrap(colName, DBDialect.DB2))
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
                Db2RecordPrimaryKey primaryKey = param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DB2))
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
    public int updateRecord(Db2UpdateRecordParam param) {
        try {
            int updateCount;
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DBRecordData recordData = param.getUpdateRecord();
            List<Map.Entry<DBColumn, Object>> setEntries = new ArrayList<>(recordData.entries());
            StringBuilder builder = new StringBuilder();
            builder.append("UPDATE ")
                    .append(DBUtil.wrap(schema, tableName, DBDialect.DB2))
                    .append(" SET ");
            for (Map.Entry<DBColumn, Object> entry : setEntries) {
                builder.append(DBUtil.wrap(entry.getKey().getName(), DBDialect.DB2))
                        .append(" = ").append(this.valuePlaceholder(
                                entry.getKey(), entry.getValue())).append(",");
            }
            builder.deleteCharAt(builder.length() - 1);
            builder.append(" WHERE ");
            Connection connection = this.getConnManager().connection(schema);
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
                        builder.append(DBUtil.wrap(column, DBDialect.DB2)).append(" IS NULL");
                    } else {
                        builder.append(DBUtil.wrap(column, DBDialect.DB2)).append(" = ?");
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
                Db2RecordPrimaryKey primaryKey = param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DB2)).append(" = ?");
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    private boolean requiresSplitUpdate(List<Map.Entry<DBColumn, Object>> entries) {
        return entries.stream().anyMatch(entry -> this.isLongColumn(entry.getKey()))
                && entries.stream().anyMatch(entry -> this.isDeferredLobColumn(entry.getKey()));
    }

    /**
     * Db2 11g 同一 UPDATE 中不能同时绑定 LOB 和 LONG，按普通列、LOB 分组更新。
     */
    private int updateRecordSplit(Connection connection, Db2UpdateRecordParam param,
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

    private int updateRecordEntries(Connection connection, Db2UpdateRecordParam param,
                                    List<Map.Entry<DBColumn, Object>> entries) {
        DBRecordData data = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : entries) {
            data.put(entry.getKey(), entry.getValue());
        }
        Db2UpdateRecordParam subParam = new Db2UpdateRecordParam();
        subParam.setSchema(param.getSchema());
        subParam.setTableName(param.getTableName());
        subParam.setRecord(param.getRecord());
        subParam.setUpdateRecord(data);
        subParam.setPrimaryKey(param.getPrimaryKey());
        try {
            return this.updateRecord(subParam);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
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
            return ShellDb2Helper.getTableDefinition(connection, schema, tableName);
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
            return ShellDb2Helper.getViewDefinition(connection, schema, viewName);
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
            return ShellDb2Helper.getFunctionDefinition(connection, schema, functionName);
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
            return ShellDb2Helper.getSequenceDefinition(connection, schema, sequenceName);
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
            return ShellDb2Helper.getProcedureDefinition(connection, schema, procedureName);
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
            return ShellDb2Helper.getTriggerDefinition(connection, schema, triggerName);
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
            String sql = "SELECT TBSPACE AS TABLESPACE_NAME FROM SYSCAT.TABLESPACES ORDER BY TBSPACE";
            this.printSql(sql);
            Statement statement = this.getConnManager().connection().createStatement();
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

    // ===== 库操作 =====

    /**
     * 查询库列表
     * <p>
     * DB2 的 JDBC 连接在建立时即绑定到具体库，无法在连接内切换库，也无法枚举实例下的其它库，
     * 因此这里只返回当前连接所在的库，库层级仅作为树上的入口保留。
     *
     * @return 库列表
     */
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
            ex.printStackTrace();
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
            Connection connection = this.getConnManager().connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                if (resultSet.next()) {
                    name = resultSet.getString(1);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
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

    /**
     * 查询库信息
     *
     * @param name 库名称
     * @return 库对象
     */
    public Db2Database database(String name) {
        Db2Database database = new Db2Database();
        database.setName(name);
        database.initStatus();
        // 记录原始快照，便于修改时做增量对比
        database.commitCurrentData();
        return database;
    }

    /**
     * 库是否存在
     *
     * @param name 库名称
     * @return 是否存在
     */
    public boolean existDatabase(String name) {
        return StringUtil.isNotBlank(name) && StringUtil.equalsIgnoreCase(name, this.currentDatabase());
    }

    /**
     * 创建库
     * <p>
     * DB2 的 CREATE DATABASE 是实例级命令，只能通过命令行（或在实例附件状态下）执行，
     * JDBC 连接没有该能力，此处保留方法以维持三级入口的完整性。
     *
     * @param database 库对象
     */
    public void createDatabase(Db2Database database) {
        throw new ShellException("DB2不支持通过数据库连接创建数据库，请在服务器上使用 CREATE DATABASE 命令操作");
    }

    /**
     * 修改库
     * <p>
     * DB2 的库属性（页大小、排序规则、字符集等）在创建后不可修改，重命名与删除同样属于实例级操作，
     * JDBC 连接无法完成，此处保留方法以维持三级入口的完整性。
     *
     * @param database 库对象
     * @return 是否成功
     */
    public boolean alterDatabase(Db2Database database) {
        throw new ShellException("DB2不支持通过数据库连接修改数据库属性，请在服务器上使用命令行操作");
    }

    /**
     * 删除库
     * <p>
     * DB2 的 DROP DATABASE 是实例级命令，JDBC 连接无法完成，此处保留方法以维持三级入口的完整性。
     *
     * @param name 库名称
     * @return 是否成功
     */
    public boolean dropDatabase(String name) {
        throw new ShellException("DB2不支持通过数据库连接删除数据库，请在服务器上使用 DROP DATABASE 命令操作");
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
    public List<Db2Schema> selectSchemas() {
        try {
            Statement statement = this.getConnManager().connection().createStatement();
            // 查询当前用户有权限访问的schema：优先显示有对象的schema，也包含当前用户自己的schema
            //            String sql = """
            //                    SELECT DISTINCT OWNER FROM ALL_OBJECTS
            //                    UNION
            //                    SELECT USERNAME FROM ALL_USERS
            //                    ORDER BY 1
            //                    """;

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
    public Db2Schema schema(String schema) {
        try {
            Db2Schema dbSchema = new Db2Schema();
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
    public Db2Table selectTable(String schema, String tableName) {
        ShellTableSelectParam param = new ShellTableSelectParam();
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
    public Db2Table selectTableSimple(String schema, String tableName) {
        ShellTableSelectParam param = new ShellTableSelectParam();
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
    public Db2Table selectTable(ShellTableSelectParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Db2Table table = new Db2Table();
            table.setSchema(schema);
            table.setName(tableName);
            Connection connection = this.getConnManager().connection(schema);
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
            while (resultSet.next()) {
                String tableSpace = resultSet.getString("TABLE_SPACE");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                table.setComment(tableComment);
                table.setTableSpace(tableSpace);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (param.isFull()) {
                table.setCreateDefinition(ShellDb2Helper.getTableDefinition(connection, schema, tableName));
            }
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
    public Db2View selectView(String schema, String viewName) {
        ShellViewSelectParam param = new ShellViewSelectParam();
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
    public Db2View selectViewSimple(String schema, String viewName) {
        ShellViewSelectParam param = new ShellViewSelectParam();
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
    public Db2View selectView(ShellViewSelectParam param) {
        try {
            String schema = param.getSchema();
            String viewName = param.getViewName();
            String definitionColumn = param.isFull() ? "V.TEXT AS DEFINITION" : "NULL AS DEFINITION";
            String sql = """
                    SELECT
                        V.VIEWNAME AS VIEW_NAME,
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
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            Db2View view = new Db2View();
            while (resultSet.next()) {
                String name = resultSet.getString("VIEW_NAME");
                String definition = param.isFull()
                        ? ShellDb2Helper.stripViewReadOnlyClause(resultSet.getString("DEFINITION"))
                        : "";
                definition = normalizeViewQueryDefinition(definition);
                String tableComment = resultSet.getString("TABLE_COMMENT");
                view.setName(name);
                view.setSchema(schema);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setUpdatable(true);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (param.isFull()) {
                String createDefinition = ShellDb2Helper.getViewDefinition(connection, schema, viewName);
                String readOnly = ShellDb2Helper.getViewReadOnly(connection, schema, viewName);
                if (readOnly == null) {
                    readOnly = StringUtil.containsIgnoreCase(createDefinition, "WITH READ ONLY") ? "Y" : "N";
                }
                view.setCreateDefinition(createDefinition);
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
            }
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
    public List<Db2View> selectViews(String schema) {
        ShellViewSelectParam param = new ShellViewSelectParam();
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
    public List<Db2View> selectViewsSimple(String schema) {
        ShellViewSelectParam param = new ShellViewSelectParam();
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
    public List<Db2View> selectViews(ShellViewSelectParam param) {
        try {
            String schema = param.getSchema();
            List<Db2View> list = new ArrayList<>();
            String definitionColumn = param.isFull() ? "V.TEXT AS DEFINITION" : "NULL AS DEFINITION";
            String sql = """
                    SELECT
                        V.VIEWNAME AS VIEW_NAME,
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

            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                Db2View view = new Db2View();
                String name = resultSet.getString("VIEW_NAME");
                String definition = param.isFull()
                        ? ShellDb2Helper.stripViewReadOnlyClause(resultSet.getString("DEFINITION"))
                        : "";
                String tableComment = resultSet.getString("TABLE_COMMENT");
                view.setSchema(schema);
                view.setName(name);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setUpdatable(true);
                list.add(view);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (param.isFull()) {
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 删除视图
     *
     * @param view 视图
     */
    public void dropView(Db2View view) {
        try {
            String sql = "DROP VIEW " + DBUtil.wrap(view.getSchema(), view.getName(), DBDialect.DB2);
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
            String sql = "SELECT COUNT(*) FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ? AND VIEWNAME = ?";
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
            String type = StringUtil.blankToDefault(objectType, "").toUpperCase();
            String sql;
            switch (type) {
                case "SEQUENCE" -> sql = "SELECT COUNT(*) FROM SYSCAT.SEQUENCES WHERE SEQSCHEMA = ? AND SEQNAME = ?";
                case "TRIGGER" -> sql = "SELECT COUNT(*) FROM SYSCAT.TRIGGERS WHERE TRIGSCHEMA = ? AND TRIGNAME = ?";
                case "FUNCTION" ->
                        sql = "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = ? AND ROUTINENAME = ? AND ROUTINETYPE = 'F'";
                case "PROCEDURE" ->
                        sql = "SELECT COUNT(*) FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = ? AND ROUTINENAME = ? AND ROUTINETYPE = 'P'";
                case "VIEW" -> sql = "SELECT COUNT(*) FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ? AND VIEWNAME = ?";
                default -> sql = "SELECT COUNT(*) FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TABNAME = ?";
            }
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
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
        try (PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getString(1);
            }
        } catch (Exception ex) {
            JulLog.warn("query user tablespaces failed", ex);
        }
        return "";
    }

    /**
     * 创建视图
     *
     * @param param 参数
     */
    public void createView(Db2CreateViewParam param) {
        Connection connection = null;
        try {
            List<String> sqlList = Db2ViewCreateSqlGenerator.generateSql(param);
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
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                if (StringUtil.startWithIgnoreCase(executableSql, "CALL ")) {
                    // SYSPROC.ADMIN_CMD returns a result set; executeUpdate is not valid.
                    statement.execute(executableSql);
                } else {
                    statement.executeUpdate(executableSql);
                }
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
    public void alertView(Db2AlertViewParam param) {
        Connection connection = null;
        try {
            List<String> sqlList = Db2ViewAlertSqlGenerator.generateSql(param);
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
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                statement.executeUpdate(executableSql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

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

    private boolean isPlSqlStatement(String sql) {
        String upper = sql.toUpperCase(java.util.Locale.ROOT);
        return upper.startsWith("BEGIN")
                || upper.startsWith("DECLARE")
                || upper.matches("(?s)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?"
                + "(?:(?:NON)?EDITIONABLE\\s+)?"
                + "(?:FUNCTION|PROCEDURE|TRIGGER|TYPE|PACKAGE(?:\\s+BODY)?)\\b.*");
    }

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

    /**
     * 查询索引列表
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 索引列表
     */
    public List<Db2Index> indexes(String schema, String tableName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            String sql = """
                    SELECT
                        I.INDNAME AS "Key_name",
                        C.COLNAME AS "Column_name",
                        C.COLSEQ AS "Seq_in_index",
                        CASE WHEN I.UNIQUERULE IN ('U', 'P') THEN 0 ELSE 1 END AS "Non_unique",
                        CASE I.INDEXTYPE WHEN 'REG' THEN 'BTREE' WHEN 'CLUS' THEN 'CLUSTERED' ELSE I.INDEXTYPE END AS "Index_type"
                    FROM
                        SYSCAT.INDEXES I
                    JOIN
                        SYSCAT.INDEXCOLUSE C
                    ON
                        I.INDNAME = C.INDNAME
                    AND
                        I.INDSCHEMA = C.INDSCHEMA
                    WHERE
                        I.TABSCHEMA = ?
                    AND
                        I.TABNAME = ?
                    AND
                        I.UNIQUERULE <> 'P'
                    AND
                        I.SYSTEM_REQUIRED = 0
                    ORDER BY
                        I.INDNAME, C.COLSEQ
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            Map<String, Db2Index> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String keyName = StringUtil.trim(resultSet.getString("Key_name"));
                // 主键类型的跳过
                if ("Primary".equalsIgnoreCase(keyName)) {
                    continue;
                }
                Db2Index tableIndex = indexMap.get(keyName);
                String columnName = StringUtil.trim(resultSet.getString("Column_name"));
                if (tableIndex == null) {
                    int noneUnique = resultSet.getInt("Non_unique");
                    int seqInIndex = resultSet.getInt("Seq_in_index");
                    String indexType = StringUtil.trim(resultSet.getString("Index_type"));
                    tableIndex = new Db2Index();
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
     * 查询索引列表(模式级别，不包含主键、唯一约束、LOB、域索引以及函数索引)
     *
     * @param param 查询参数
     * @return 索引列表
     */
    @Override
    public List<Db2Index> selectSchemaIndexes(String schema) {
        return this.selectSchemaIndexes(new ShellIndexSelectParam(schema));
    }

    /**
     * 查询索引列表(模式级别，不包含主键、唯一约束、LOB、域索引以及函数索引)
     *
     * @param param 查询参数
     * @return 索引列表
     */
    public List<Db2Index> selectSchemaIndexes(ShellIndexSelectParam param) {
        try {
            String schema = param.getScope();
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
                    AND
                        I.UNIQUERULE <> 'P'
                    AND
                        I.SYSTEM_REQUIRED = 0
                    """);
            if (StringUtil.isNotBlank(param.getIndexName())) {
                sql.append(" AND I.INDNAME = ?");
            }
            sql.append(" ORDER BY I.TABNAME, I.INDNAME, C.COLSEQ");
            this.printSql(sql.toString());
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            int paramIndex = 1;
            statement.setString(paramIndex++, schema);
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

    /**
     * 查询索引信息
     *
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 索引
     */
    public Db2Index selectIndex(String schema, String indexName) {
        List<Db2Index> indexes = this.selectSchemaIndexes(new ShellIndexSelectParam(schema, indexName));
        return indexes.isEmpty() ? null : indexes.getFirst();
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
            String sql = "SELECT COUNT(1) FROM SYSCAT.INDEXES WHERE INDSCHEMA = ? AND INDNAME = ?";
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
     * 查询索引定义
     *
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 索引定义
     */
    public String selectIndexDefinition(String schema, String indexName) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            return ShellDb2Helper.getIndexDefinition(connection, schema, indexName);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 删除索引
     *
     * @param index 索引
     */
    public void dropIndex(Db2Index index) {
        String sql = "DROP INDEX " + DBUtil.wrap(index.getSchema(), index.getName(), DBDialect.DB2);
        this.executeIndexSql(index.getSchema(), Collections.singletonList(sql));
    }

    /**
     * 查询触发器列表（模式/数据库级别，包含所属表名称）
     *
     * @param param 查询参数
     * @return 触发器列表
     */
    @Override
    public List<Db2Trigger> selectSchemaTriggers(String scope) {
        return this.selectSchemaTriggers(new ShellTriggerSelectParam(scope));
    }

    /**
     * 查询触发器列表（模式/数据库级别，包含所属表名称）
     *
     * @param param 查询参数
     * @return 触发器列表
     */
    public List<Db2Trigger> selectSchemaTriggers(ShellTriggerSelectParam param) {
        ShellTriggerSelectParam selectParam = new ShellTriggerSelectParam();
        selectParam.setSchema(param.getScope());
        selectParam.setTriggerName(param.getTriggerName());
        // 树节点仅需要名称与所属表，不查询完整定义
        List<Db2Trigger> triggers = this.selectTriggers(selectParam);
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
        return !this.selectSchemaTriggers(new ShellTriggerSelectParam(scope, triggerName)).isEmpty();
    }

    /**
     * 删除触发器
     *
     * @param scope       模式/数据库名称
     * @param triggerName 触发器名称
     * @param tableName   所属表名称
     */
    public void dropTrigger(String scope, String triggerName, String tableName) {
        String sql = "DROP TRIGGER " + DBUtil.wrap(scope, triggerName, DBDialect.DB2);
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
    public List<Db2TypeDefinition> selectSchemaTypes(String scope) {
        return this.selectSchemaTypes(new ShellTypeSelectParam(scope));
    }

    /**
     * 查询类型列表（模式级别，仅名称与对象类型，不查询完整定义）
     *
     * @param param 查询参数
     * @return 类型列表
     */
    public List<Db2TypeDefinition> selectSchemaTypes(ShellTypeSelectParam param) {
        try {
            Connection connection = this.getConnManager().connection(param.getScope());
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
                statement.setString(1, param.getScope());
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        Db2TypeDefinition type = new Db2TypeDefinition();
                        type.setName(resultSet.getString("TYPE_NAME"));
                        type.setObjectType(resultSet.getString("TYPECODE"));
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
        for (Db2TypeDefinition type : this.selectTypes(scope)) {
            if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) {
                String definition = type.getCreateDefinition();
                String body = type.getBodyDefinition();
                if (StringUtil.isNotBlank(body)) {
                    definition = definition + "\n" + body;
                }
                return ShellTypeHelper.stripTerminator(definition);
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
        return !this.selectSchemaTypes(new ShellTypeSelectParam(scope, typeName)).isEmpty();
    }

    /**
     * 删除类型
     *
     * @param scope      模式名称
     * @param typeName   类型名称
     * @param objectType 对象类型
     */
    public void dropType(String scope, String typeName, String objectType) {
        String sql = "DROP TYPE " + DBUtil.wrap(scope, typeName, DBDialect.DB2);
        this.executeTypeSql(scope, List.of(sql));
    }

    /**
     * 创建类型。
     */
    public void createType(String scope, Db2TypeDefinition type) {
        if (type == null || StringUtil.isBlank(type.getCreateDefinition())) {
            throw new ShellException("Type definition is empty");
        }
        this.executeTypeSql(scope, List.of(type.getCreateDefinition()));
    }

    /**
     * 修改类型。DB2 没有通用的 ALTER TYPE 覆盖能力，按同一事务删除后重建。
     */
    public void alertType(String scope, String oldName, Db2TypeDefinition type) {
        if (type == null || StringUtil.isBlank(type.getCreateDefinition())) {
            throw new ShellException("Type definition is empty");
        }
        this.executeTypeSql(scope, List.of(
                "DROP TYPE " + DBUtil.wrap(scope, oldName, DBDialect.DB2),
                type.getCreateDefinition()));
    }

    /**
     * 克隆类型。
     */
    public void cloneType(String scope, String oldName, String newName) {
        String definition = this.selectTypeDefinition(scope, oldName);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Type definition not found: " + oldName);
        }
        this.executeTypeSql(scope, List.of(
                ShellTypeHelper.renameDefinition(definition, newName)));
    }

    /**
     * 重命名类型。
     */
    public void renameType(String scope, String oldName, String newName) {
        String definition = this.selectTypeDefinition(scope, oldName);
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Type definition not found: " + oldName);
        }
        String newDefinition = ShellTypeHelper.renameDefinition(definition, newName);
        try {
            this.executeTypeSql(scope, List.of(
                    "DROP TYPE " + DBUtil.wrap(scope, oldName, DBDialect.DB2),
                    newDefinition));
        } catch (Exception ex) {
            // DROP 与 CREATE 不在同一事务，创建失败时尽量恢复旧类型
            ShellException error = new ShellException(
                    "Rename type failed: " + oldName + " -> " + newName + ": " + ex.getMessage());
            error.initCause(ex);
            try {
                this.executeTypeSql(scope, List.of(definition));
            } catch (Exception restoreEx) {
                error.addSuppressed(restoreEx);
            }
            throw error;
        }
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
        boolean autoCommit = true;
        try {
            connection = this.getConnManager().connection(schema);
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
            this.restoreAutoCommitQuietly(connection, autoCommit);
            throw new ShellException(ex);
        }
    }

    /**
     * 将 DB2 未创建对象的 warning 转为业务异常，避免界面把未发生的 DDL 当成成功。
     */
    private void throwIfDb2DdlWarning(Statement statement) throws SQLException {
        SQLWarning warning = statement.getWarnings();
        while (warning != null) {
            if (warning.getErrorCode() == 605
                    || StringUtil.equalsIgnoreCase(warning.getSQLState(), "01550")) {
                throw new ShellException(warning);
            }
            warning = warning.getNextWarning();
        }
    }

    /**
     * 查询检查约束列表
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 检查约束列表
     */
    public List<Db2Check> selectChecks(String schema, String tableName) {
        if (!this.isSupportCheckFeature()) {
            return null;
        }
        try {
            String sql = """
                    SELECT
                        TABSCHEMA AS "DB_NAME",
                        CONSTNAME AS "NAME",
                        TABNAME AS "TABLE_NAME",
                        TEXT AS "CLAUSE"
                    FROM
                        SYSCAT.CHECKS
                    WHERE
                        TABSCHEMA = ?
                    AND
                        TABNAME = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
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
                        TABNAME AS "FKTABLE_NAME"
                    FROM
                        SYSCAT.REFERENCES
                    WHERE
                        TABSCHEMA = ?
                    GROUP BY
                        TABNAME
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
    public List<Db2ForeignKey> selectForeignKeys(String schema, String tableName) {
        try {
            String sql = """
                    SELECT
                        CASE R.DELETERULE WHEN 'A' THEN 'NO ACTION' WHEN 'C' THEN 'CASCADE' WHEN 'N' THEN 'SET NULL'
                                          WHEN 'R' THEN 'RESTRICT' WHEN 'S' THEN 'SET DEFAULT' ELSE R.DELETERULE END AS "DELETE_RULE",
                        CASE R.UPDATERULE WHEN 'A' THEN 'NO ACTION' WHEN 'R' THEN 'RESTRICT' ELSE R.UPDATERULE END AS "UPDATE_RULE",
                        R.REFTABSCHEMA AS "PKTABLE_CAT",
                        R.CONSTNAME AS "FK_NAME",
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
                    AND
                        R.TABNAME = ?
                    ORDER BY
                        R.CONSTNAME,
                        K.COLSEQ
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.getConnManager().connection(schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, Db2ForeignKey> foreignKeyMap = new LinkedHashMap<>();
            while (resultSet.next()) {
                String fkName = StringUtil.trim(resultSet.getString("FK_NAME"));
                String fkColumnName = StringUtil.trim(resultSet.getString("FKCOLUMN_NAME"));
                String pkColumnName = StringUtil.trim(resultSet.getString("PKCOLUMN_NAME"));
                Db2ForeignKey foreignKey = foreignKeyMap.get(fkName);
                if (foreignKey == null) {
                    String pkTableName = StringUtil.trim(resultSet.getString("PKTABLE_NAME"));
                    String pkTableCat = StringUtil.trim(resultSet.getString("PKTABLE_CAT"));
                    String updateRule = resultSet.getString("UPDATE_RULE");
                    String deleteRule = resultSet.getString("DELETE_RULE");
                    foreignKey = new Db2ForeignKey();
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
    public List<Db2Column> viewColumns(String schema, String viewName) {
        try {
            Db2Columns columns = new Db2Columns();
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
            Connection connection = this.getConnManager().connection(schema);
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * DB2 目录不把基表的主键和生成列属性复制到视图列。
     * 对只依赖单张表的简单视图，按同名列补全只读和主键元数据。
     */
    private void initViewDerivedMetadata(Connection connection, String schema,
                                         String viewName, Db2Columns columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(viewName)
                || columns == null || columns.isEmpty()) {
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
        Db2Columns baseColumns = new Db2Columns(this.selectColumns(
                new ShellColumnSelectParam(base.schema(), base.name())));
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

    private record Db2ViewBaseTable(String schema, String name) {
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
    public List<Db2Record> viewRecords(String schema, String viewName, Long start, Long limit, List<Db2RecordFilter> filters) {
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
    public List<Db2Record> viewRecords(String schema, String viewName, Long start, Long limit,
                                       List<Db2RecordFilter> filters, List<Db2Column> columns) {
        try {
            Connection connection = this.getConnManager().connection(schema);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, viewName, DBDialect.DB2));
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
            Db2Columns recordColumns = columns == null || columns.isEmpty()
                    ? new Db2Columns(this.viewColumns(schema, viewName))
                    : new Db2Columns(columns);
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

    /**
     * 创建表
     *
     * @param param 创建参数
     */
    public void createTable(Db2CreateTableParam param) {
        Connection connection = null;
        try {
            String schema = param.schema();
            connection = this.getConnManager().connection(schema);
            Statement statement = connection.createStatement();
            List<String> sqlList = Db2TableCreateSqlGenerator.generateSql(param, this.supportsIdentity());
            connection.setAutoCommit(false);
            for (String sqlStr : sqlList) {
                String executableSql = this.stripStatementTerminator(sqlStr);
                this.printSql(executableSql);
                statement.executeUpdate(executableSql);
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
    public void alertTable(Db2AlertTableParam param) {
        Connection connection = null;
        try {
            List<String> sqlList = Db2TableAlertSqlGenerator.generateSql(param, this.supportsIdentity());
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
                String executableSql = this.stripStatementTerminator(sql);
                this.printSql(executableSql);
                statement.executeUpdate(executableSql);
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
        Connection connection = null;
        try {
            String sql = "RENAME TABLE " + DBUtil.wrap(schema, oldTableName, DBDialect.DB2)
                    + " TO " + DBUtil.wrap(newTableName, DBDialect.DB2);
            connection = this.getConnManager().connection(schema);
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * DB2 不允许直接重命名仍被触发器、视图、外键或检查约束引用的表。
     * 依赖对象先暂存并删除，完成重命名后再按原定义恢复。
     */
    private void renameTableWithDependencies(String schema, String oldTableName,
                                             String newTableName) {
        Connection connection = null;
        boolean autoCommit = true;
        try {
            connection = this.getConnManager().connection(schema);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            List<Db2View> dependentViews = this.dependentViewsForRename(schema, oldTableName);
            List<Db2Trigger> dependentTriggers = this.dependentTriggersForRename(
                    schema, oldTableName, dependentViews);
            List<Db2OwnedForeignKey> outboundForeignKeys = this.ownedForeignKeys(schema, oldTableName);
            List<Db2OwnedForeignKey> inboundForeignKeys = this.inboundForeignKeys(schema, oldTableName);
            List<Db2Check> checks = this.selectChecks(schema, oldTableName);

            try (Statement statement = connection.createStatement()) {
                for (Db2Trigger trigger : dependentTriggers) {
                    this.executeRenameDdl(statement, "DROP TRIGGER "
                            + DBUtil.wrap(schema, trigger.getName(), DBDialect.DB2));
                }
                for (int i = dependentViews.size() - 1; i >= 0; i--) {
                    this.executeRenameDdl(statement, "DROP VIEW "
                            + DBUtil.wrap(schema, dependentViews.get(i).getName(), DBDialect.DB2));
                }
                Set<String> droppedForeignKeys = new HashSet<>();
                for (Db2OwnedForeignKey owned : this.combineForeignKeys(
                        outboundForeignKeys, inboundForeignKeys)) {
                    String key = owned.tableName().toUpperCase(java.util.Locale.ROOT)
                            + "." + owned.foreignKey().getName().toUpperCase(java.util.Locale.ROOT);
                    if (droppedForeignKeys.add(key)) {
                        this.executeRenameDdl(statement, "ALTER TABLE "
                                + DBUtil.wrap(schema, owned.tableName(), DBDialect.DB2)
                                + " DROP CONSTRAINT "
                                + DBUtil.wrap(owned.foreignKey().getName(), DBDialect.DB2));
                    }
                }
                if (checks != null) {
                    for (Db2Check check : checks) {
                        this.executeRenameDdl(statement, "ALTER TABLE "
                                + DBUtil.wrap(schema, oldTableName, DBDialect.DB2)
                                + " DROP CONSTRAINT "
                                + DBUtil.wrap(check.getName(), DBDialect.DB2));
                    }
                }

                this.executeRenameDdl(statement, "RENAME TABLE "
                        + DBUtil.wrap(schema, oldTableName, DBDialect.DB2)
                        + " TO " + DBUtil.wrap(newTableName, DBDialect.DB2));

                if (checks != null) {
                    for (Db2Check check : checks) {
                        this.executeRenameDdl(statement, "ALTER TABLE "
                                + DBUtil.wrap(schema, newTableName, DBDialect.DB2)
                                + " ADD CONSTRAINT " + DBUtil.wrap(check.getName(), DBDialect.DB2)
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
                                + DBUtil.wrap(schema, view.getName(), DBDialect.DB2)
                                + " IS " + DBUtil.wrapData(view.getComment(), DBDialect.DB2));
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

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

    private List<Db2View> dependentViewsForRename(String schema, String tableName) {
        List<Db2View> allViews = this.selectViews(schema);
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

    private List<Db2Trigger> dependentTriggersForRename(String schema, String tableName,
                                                        List<Db2View> dependentViews) {
        Set<String> names = new HashSet<>();
        names.add(tableName.toUpperCase(java.util.Locale.ROOT));
        dependentViews.forEach(view -> names.add(
                view.getName().toUpperCase(java.util.Locale.ROOT)));
        List<Db2Trigger> result = new ArrayList<>();
        for (Db2Trigger trigger : this.selectTriggers(schema)) {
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

    private boolean referencesRenameObject(String definition, String schema,
                                           String ignoredName, String objectName) {
        if (StringUtil.isBlank(definition)) {
            return false;
        }
        String qualified = DBUtil.wrap(schema, objectName, DBDialect.DB2);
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

    private String replaceRenameTableReference(String definition, String schema,
                                               String oldTableName, String newTableName) {
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Dependent object definition is empty");
        }
        return definition.replace(
                DBUtil.wrap(schema, oldTableName, DBDialect.DB2),
                DBUtil.wrap(schema, newTableName, DBDialect.DB2));
    }

    private List<Db2OwnedForeignKey> ownedForeignKeys(String schema, String tableName) {
        return this.selectForeignKeys(schema, tableName).stream()
                .map(foreignKey -> new Db2OwnedForeignKey(tableName, foreignKey))
                .toList();
    }

    private List<Db2OwnedForeignKey> inboundForeignKeys(String schema, String tableName) {
        List<Db2OwnedForeignKey> result = new ArrayList<>();
        for (String childTable : this.selectForeignKeyTables(schema)) {
            for (Db2ForeignKey foreignKey : this.selectForeignKeys(schema, childTable)) {
                if (StringUtil.equalsIgnoreCase(foreignKey.getReferencedDatabase(), schema)
                        && StringUtil.equalsIgnoreCase(
                        foreignKey.getReferencedTable(), tableName)) {
                    result.add(new Db2OwnedForeignKey(childTable, foreignKey));
                }
            }
        }
        return result;
    }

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

    private String buildRenameForeignKeySql(String schema, String ownerTable,
                                            Db2ForeignKey foreignKey,
                                            String referencedTable) {
        StringBuilder builder = new StringBuilder("ALTER TABLE ")
                .append(DBUtil.wrap(schema, ownerTable, DBDialect.DB2))
                .append(" ADD CONSTRAINT ")
                .append(DBUtil.wrap(foreignKey.getName(), DBDialect.DB2))
                .append(" FOREIGN KEY (");
        for (String column : foreignKey.getColumns()) {
            builder.append(DBUtil.wrap(column, DBDialect.DB2)).append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(") REFERENCES ")
                .append(DBUtil.wrap(schema, referencedTable, DBDialect.DB2))
                .append(" (");
        for (String column : foreignKey.getReferencedColumns()) {
            builder.append(DBUtil.wrap(column, DBDialect.DB2)).append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(")");
        if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())
                && !StringUtil.equalsAnyIgnoreCase(
                foreignKey.getDeletePolicy(), "NO ACTION", "RESTRICT")) {
            builder.append(" ON DELETE ").append(foreignKey.getDeletePolicy());
        }
        if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())
                && !StringUtil.equalsAnyIgnoreCase(
                foreignKey.getUpdatePolicy(), "NO ACTION", "RESTRICT")) {
            builder.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
        }
        return builder.toString();
    }

    private void executeRenameDdl(Statement statement, String sql) throws SQLException {
        String executableSql = this.stripStatementTerminator(sql);
        this.printSql(executableSql);
        statement.executeUpdate(executableSql);
    }

    private record Db2OwnedForeignKey(String tableName, Db2ForeignKey foreignKey) {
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
            Db2View view = this.selectView(schema, oldViewName);
            view.setName(newViewName);
            Db2CreateViewParam param = new Db2CreateViewParam();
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
        //String sql = "ALTER VIEW " + DBUtil.wrap(schema, oldViewName, DBDialect.DB2)
        //        + " RENAME TO " + DBUtil.wrap(schema, newViewName, DBDialect.DB2);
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
            Db2Function function = new Db2Function();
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
            Db2Procedure procedure = new Db2Procedure();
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
            String sql = "DELETE FROM " + DBUtil.wrap(schema, tableName, DBDialect.DB2);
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
            String sql = "TRUNCATE TABLE " + DBUtil.wrap(schema, tableName, DBDialect.DB2)
                    + " IMMEDIATE";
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
            String sql = "DROP TABLE " + DBUtil.wrap(schema, tableName, DBDialect.DB2);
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
            String sql = "SELECT COUNT(*) FROM SYSCAT.SCHEMATA WHERE SCHEMANAME = ?";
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
            Connection connection = this.getConnManager().connection();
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

    private String selectUserEnv(String name) {
        try {
            // CURRENT SCHEMA 返回定长字符串，需要 TRIM 去掉尾部补白
            String sql = "VALUES TRIM(CURRENT SCHEMA)";
            Connection connection = this.getConnManager().connection();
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
            Connection connection = this.getConnManager().connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 创建模式
     *
     * @param schema 模式
     */
    public void createSchema(Db2Schema schema) {
        Connection connection = null;
        boolean autoCommit = true;
        try {
            // DB2的Schema与数据库用户解耦，密码字段不参与建Schema；认证由连接用户完成
            String sql = "CREATE SCHEMA " + DBUtil.wrap(schema.getName(), DBDialect.DB2);
            this.printSql(sql);
            connection = this.getConnManager().connection();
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
    public boolean alterSchema(Db2Schema schema) {
        try {
            // DB2 LUW不支持Oracle风格的ALTER USER/重命名Schema，
            // Schema认证由数据库用户负责，这里只记录明确的不支持状态。
            JulLog.warn("DB2 does not support altering schema [{}] directly.", schema.getName());
            return false;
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
        Connection connection = null;
        boolean autoCommit = true;
        try {
            // RESTRICT避免误删Schema内对象；需先清空Schema
            String sql = "DROP SCHEMA " + DBUtil.wrap(schema, DBDialect.DB2) + " RESTRICT";
            this.printSql(sql);
            connection = this.getConnManager().connection();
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
     * 生成兼容Db2 11g的用户密码标识符。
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
                    + DBUtil.wrap(candidate, DBDialect.DB2) + ".EXPLAIN_INSTANCE";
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

    /**
     * 解释SQL
     *
     * @param schema 模式名称
     * @param sql    SQL语句
     * @return 执行计划结果
     */
    public DBQueryResults<ShellDb2ExplainResult> explainSql(String schema, String sql) {
        DBQueryResults<ShellDb2ExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DB2);
            List<String> list = parser.parseSql();
            connection = this.getConnManager().connection(schema);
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
                            DBUtil.wrap(explainSchema, DBDialect.DB2),
                            DBUtil.wrap(explainSchema, DBDialect.DB2));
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
    public ShellDb2ExecuteResult executeSingleSql(String schema, String sql) {
        Connection connection = null;
        ShellDb2ExecuteResult result = new ShellDb2ExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DB2);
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
            String executableSql = this.stripStatementTerminator(sql);
            this.printSql(executableSql);
            connection = this.getConnManager().connection(schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            statement.execute(executableSql);
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            if (!ShellDb2Helper.isIgnorableDropError(sql, ex)) {
                JulLog.warn("sql:\n{}", sql);
                ex.printStackTrace();
            }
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
        return DBDialect.DB2;
    }

    /**
     * 查询函数列表
     *
     * @param schema 模式名称
     * @return 函数列表
     */
    public List<Db2Function> selectFunctions(String schema) {
        ShellFunctionSelectParam param = new ShellFunctionSelectParam();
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
    public List<Db2Function> selectFunctionsSimple(String schema) {
        ShellFunctionSelectParam param = new ShellFunctionSelectParam();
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
    public List<Db2Function> selectFunctions(ShellFunctionSelectParam param) {
        try {
            String schema = param.getSchema();
            List<Db2Function> list = new ArrayList<>();
            String sql = """
                    SELECT
                        -- DB2 LUW 的 SYSCAT.ROUTINES 没有 AGGREGATE/PIPELINED 列，也不支持此类例程特性
                        'NO' AS AGGREGATE,
                        'NO' AS PIPELINED,
                        CASE R.DETERMINISTIC WHEN 'Y' THEN 'YES' ELSE 'NO' END AS DETERMINISTIC,
                        NULL AS "SECURITY_TYPE",
                        R.ROUTINENAME AS "ROUTINE_NAME",
                        NULL AS DLL
                    FROM
                        SYSCAT.ROUTINES R
                    WHERE
                        R.ROUTINESCHEMA = ?
                    AND
                        R.ROUTINETYPE = 'F'
                    """;
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                Db2Function function = new Db2Function();
                String name = resultSet.getString("ROUTINE_NAME");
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
            if (param.isFull()) {
                for (Db2Function function : list) {
                    String createDefinition = ShellDb2Helper.getFunctionDefinition(
                            connection, schema, function.getName());
                    function.setParams(this.listFunctionParam(schema, function.getName()));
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

    /**
     * 查询存储过程列表
     *
     * @param schema 模式名称
     * @return 存储过程列表
     */
    public List<Db2Procedure> selectProcedures(String schema) {
        ShellProcedureSelectParam param = new ShellProcedureSelectParam();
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
    public List<Db2Procedure> selectProceduresSimple(String schema) {
        ShellProcedureSelectParam param = new ShellProcedureSelectParam();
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
    public List<Db2Procedure> selectProcedures(ShellProcedureSelectParam param) {
        try {
            String schema = param.getSchema();
            List<Db2Procedure> list = new ArrayList<>();
            String sql = """
                    SELECT
                        -- DB2 LUW 的 SYSCAT.ROUTINES 没有 AGGREGATE/PIPELINED 列，也不支持此类例程特性
                        'NO' AS AGGREGATE,
                        'NO' AS PIPELINED,
                        CASE R.DETERMINISTIC WHEN 'Y' THEN 'YES' ELSE 'NO' END AS DETERMINISTIC,
                        NULL AS "SECURITY_TYPE",
                        R.ROUTINENAME AS "ROUTINE_NAME",
                        NULL AS DLL
                    FROM
                        SYSCAT.ROUTINES R
                    WHERE
                        R.ROUTINESCHEMA = ?
                    AND
                        R.ROUTINETYPE = 'P'
                    """;
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                Db2Procedure procedure = new Db2Procedure();
                String name = resultSet.getString("ROUTINE_NAME");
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
                            connection, schema, procedure.getName());
                    procedure.setParams(this.listProcedureParam(schema, procedure.getName()));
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

    /**
     * 查询存储过程信息(完整信息)
     *
     * @param schema        模式名称
     * @param procedureName 过程名称
     * @return 存储过程对象
     */
    public Db2Procedure selectProcedure(String schema, String procedureName) {
        ShellProcedureSelectParam param = new ShellProcedureSelectParam();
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
    public Db2Procedure selectProcedureSimple(String schema, String procedureName) {
        ShellProcedureSelectParam param = new ShellProcedureSelectParam();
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
    public Db2Procedure selectProcedure(ShellProcedureSelectParam param) {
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
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, produceName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            Db2Procedure procedure = new Db2Procedure();
            procedure.setSchema(schema);
            procedure.setName(produceName);
            // 遍历结果集
            while (resultSet.next()) {
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = param.isFull()
                        ? ShellDb2Helper.getProcedureDefinition(connection, schema, produceName) : "";
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<Db2RoutineParam> params = this.listProcedureParam(schema, produceName);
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
    public void dropProcedure(Db2Procedure routine) {
        try {
            String sql = "DROP PROCEDURE " + DBUtil.wrap(routine.getSchema(), routine.getName(), DBDialect.DB2);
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
    public void createProcedure(Db2CreateProcedureParam param) {
        try {
            String sql = Db2ProcedureCreateSqlGenerator.generateSqlSingle(param);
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
    public void alertProcedure(Db2AlertProcedureParam param) {
        try {
            String sql = Db2ProcedureAlertSqlGenerator.generateSqlSingle(param);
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
    public void dropFunction(Db2Function function) {
        try {
            String sql = "DROP FUNCTION " + DBUtil.wrap(function.getSchema(), function.getName(), DBDialect.DB2);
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
    public Db2Function selectFunction(String schema, String functionName) {
        ShellFunctionSelectParam param = new ShellFunctionSelectParam();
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
    public Db2Function selectFunctionSimple(String schema, String functionName) {
        ShellFunctionSelectParam param = new ShellFunctionSelectParam();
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
    public Db2Function selectFunction(ShellFunctionSelectParam param) {
        try {
            String schema = param.getSchema();
            String functionName = param.getFunctionName();
            String sql = """
                    SELECT
                        -- DB2 LUW 的 SYSCAT.ROUTINES 没有 AGGREGATE/PIPELINED 列，也不支持此类例程特性
                        'NO' AS AGGREGATE,
                        'NO' AS PIPELINED,
                        CASE R.DETERMINISTIC WHEN 'Y' THEN 'YES' ELSE 'NO' END AS DETERMINISTIC,
                        NULL AS "SECURITY_TYPE",
                        NULL AS DLL
                    FROM
                        SYSCAT.ROUTINES R
                    WHERE
                        R.ROUTINESCHEMA = ?
                    AND
                        R.ROUTINENAME = ?
                    AND
                        R.ROUTINETYPE = 'F'
                    """;
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, functionName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            Db2Function function = new Db2Function();
            function.setSchema(schema);
            function.setName(functionName);
            // 遍历结果集
            while (resultSet.next()) {
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = param.isFull()
                        ? ShellDb2Helper.getFunctionDefinition(connection, schema, functionName) : "";
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                String characteristic = "";
                if (param.isFull()) {
                    List<Db2RoutineParam> params = this.listFunctionParam(schema, functionName);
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
                if (StringUtil.isBlank(securityType) && param.isFull()) {
                    securityType = this.parseSecurityType(createDefinition);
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
    public void createFunction(Db2CreateFunctionParam param) {
        try {
            if (param.getFunction() == null || StringUtil.isBlank(param.getFunction().getReturnType())) {
                throw new ShellException("Db2 function return type is required");
            }
            String sql = Db2FunctionCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Connection connection = this.getConnManager().connection(param.getSchema());
            Statement statement = connection.createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            this.assertFunctionValid(connection, param.getSchema(), param.getFunction().getName());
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
    public Db2Record selectRecord(ShellRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.getConnManager().connection(schema);
            Db2RecordPrimaryKey primaryKey = param.getPrimaryKey();
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, tableName, DBDialect.DB2))
                    .append(" WHERE ")
                    .append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DB2))
                    .append(" = ?");
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                this.bindValue(connection, statement, primaryKey.getColumn(),
                        primaryKey.data(), 1);
                try (ResultSet resultSet = statement.executeQuery()) {
                    DBUtil.printMetaData(resultSet);
                    Db2Columns columns = ShellDb2Helper.parseColumns(resultSet);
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
            String sql = "SELECT * FROM " + DBUtil.wrap(schema, tableName, DBDialect.DB2) + " WHERE 1=0";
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
        // DB2 LUW 的对象名最大长度为 128 字符
        newTableName = cloneObjectName(newTableName, "", 128);
        String cloneSuffix = DBUtil.genCloneName();
        Connection connection = null;
        boolean cloneCreated = false;
        // 查询检查
        List<Db2Check> checks = this.selectChecks(schema, tableName);
        // 查询触发器
        List<Db2Trigger> triggers = this.selectTriggers(schema, tableName);
        List<Db2Index> indexes = this.indexes(schema, tableName);
        // 查询外键
        List<Db2ForeignKey> foreignKeys = this.selectForeignKeys(schema, tableName);
        Db2Table sourceTable = this.selectTableSimple(schema, tableName);
        Db2Columns sourceColumns = new Db2Columns(this.selectColumns(
                new ShellColumnSelectParam(schema, tableName)));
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
            connection = this.getConnManager().connection(schema);
            // 克隆基本的表结构
            //            String sql = "CREATE TABLE " + DBUtil.wrap(schema, newTableName, DBDialect.DB2);
            //            if (!includeRecord) {
            //                sql = sql + " AS SELECT * FROM " + DBUtil.wrap(schema, tableName, DBDialect.DB2);
            //                sql = sql + " WHERE 1 = 0";
            //            } else {
            //                sql = sql + " LIKE " + DBUtil.wrap(schema, tableName, DBDialect.DB2);
            //            }
            String sql = this.showCreateTable(schema, tableName);
            sql = sql.replace(DBUtil.wrap(schema, tableName, DBDialect.DB2), DBUtil.wrap(schema, newTableName, DBDialect.DB2));
            sql = renameNestedTableStores(sql, cloneSuffix);
            sql = renameTableConstraints(sql, cloneSuffix);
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
            Db2AlertTableParam alertTableParam = new Db2AlertTableParam();
            alertTableParam.setTable(table);
            alertTableParam.setColumns(new Db2Columns(this.selectColumns(
                    new ShellColumnSelectParam(schema, newTableName))));
            alertTableParam.setChecks(DBObjects.of(filterConstraintsAlreadyInTableSql(checks, sql)));
            alertTableParam.setIndexes(DBObjects.of(indexes));
            alertTableParam.setTriggers(DBObjects.of(triggers));
            alertTableParam.setForeignKeys(DBObjects.of(filterConstraintsAlreadyInTableSql(foreignKeys, sql)));

            // 克隆数据
            if (includeRecord) {
                // 查询字段列表
                ShellColumnSelectParam param = new ShellColumnSelectParam();
                param.setSchema(schema);
                param.setTableName(newTableName);
                Db2Columns columns = new Db2Columns(this.selectColumns(param));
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return newTableName;
    }

    /**
     * DB2 不允许检查约束引用生成列。删除或转换列后可能留下这种历史约束，
     * 克隆时只跳过这些无法重建的约束，避免整张表克隆失败。
     */
    static List<Db2Check> filterCloneChecksReferencingGeneratedColumns(
            String schema, String tableName, List<Db2Check> checks, Db2Columns columns) {
        if (CollectionUtil.isEmpty(checks) || columns == null || columns.isEmpty()) {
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

    private void copyCloneComments(Connection connection, String schema, String tableName,
                                   Db2Table sourceTable, Db2Columns sourceColumns)
            throws SQLException {
        try (Statement statement = connection.createStatement()) {
            if (sourceTable != null && StringUtil.isNotBlank(sourceTable.getComment())) {
                String tableComment = "COMMENT ON TABLE "
                        + DBUtil.wrap(schema, tableName, DBDialect.DB2)
                        + " IS " + DBUtil.wrapData(sourceTable.getComment(), DBDialect.DB2);
                this.printSql(tableComment);
                statement.executeUpdate(tableComment);
            }
            for (Db2Column column : sourceColumns) {
                if (StringUtil.isBlank(column.getComment())) {
                    continue;
                }
                String columnComment = "COMMENT ON COLUMN "
                        + DBUtil.wrap(schema, tableName, DBDialect.DB2)
                        + "." + DBUtil.wrap(column.getName(), DBDialect.DB2)
                        + " IS " + DBUtil.wrapData(column.getComment(), DBDialect.DB2);
                this.printSql(columnComment);
                statement.executeUpdate(columnComment);
            }
        }
    }

    /**
     * 生成当前Db2版本可用的克隆表名称。
     */
    public String cloneTableName(String tableName) {
        return cloneObjectName(tableName, DBUtil.genCloneName(),
                this.supportsDatabaseVersion(12) ? 128 : 30);
    }

    /**
     * 不含LONG列时使用单条INSERT SELECT复制数据。
     */
    private void copyTableRecordsDirectly(Connection connection, String schema, String tableName,
                                          String newTableName, List<Db2Column> copyColumns)
            throws SQLException {
        StringBuilder builder = new StringBuilder();
        for (Db2Column column : copyColumns) {
            builder.append(DBUtil.wrap(column.getName(), DBDialect.DB2)).append(" ,");
        }
        StringUtil.deleteLast(builder, ",");

        String sql = "INSERT INTO " + DBUtil.wrap(schema, newTableName, this.dialect())
                + "(" + builder + ")"
                + " SELECT " + builder + " FROM " + DBUtil.wrap(schema, tableName, this.dialect());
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
     */
    private void copyTableRecordsWithLong(String schema, String tableName, String newTableName,
                                          List<Db2Column> copyColumns) {
        ShellRecordSelectParam<Db2Column, Db2RecordPrimaryKey> selectParam = new ShellRecordSelectParam<>();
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
                    Db2InsertRecordParam insertParam = new Db2InsertRecordParam();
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

    private void restoreAutoCommitQuietly(Connection connection, boolean autoCommit) {
        if (connection != null) {
            try {
                connection.setAutoCommit(autoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    void dropCloneTableQuietly(Connection connection, String schema, String tableName) {
        if (connection == null) {
            return;
        }
        String sql = "DROP TABLE " + DBUtil.wrap(schema, tableName, DBDialect.DB2);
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
    private static String renameTableConstraints(String sql, String cloneSuffix) {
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
                    + DBUtil.wrap(cloneConstraintName(unwrappedName, cloneSuffix), DBDialect.DB2);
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
    private static String renameNestedTableStores(String sql, String cloneSuffix) {
        java.util.regex.Matcher matcher = Pattern
                .compile("(?is)(NESTED\\s+TABLE\\s+(?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)"
                        + "\\s+STORE\\s+AS\\s+)(\"(?:[^\"]|\"\")*\"|[A-Za-z][A-Za-z0-9_$#]*)")
                .matcher(sql);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String oldName = matcher.group(2);
            String unwrappedName = oldName.startsWith("\"") && oldName.endsWith("\"")
                    ? oldName.substring(1, oldName.length() - 1).replace("\"\"", "\"")
                    : oldName;
            String replacement = matcher.group(1)
                    + DBUtil.wrap(cloneConstraintName(unwrappedName, cloneSuffix), DBDialect.DB2);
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

    private static String cloneObjectName(String name, String suffix, int maxLength) {
        String suffixPart = suffix.length() >= maxLength
                ? suffix.substring(suffix.length() - maxLength) : suffix;
        int prefixLength = maxLength - suffixPart.length();
        if (prefixLength <= 0) {
            return suffixPart;
        }
        if (name == null || name.isEmpty()) {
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
        if (constraints == null || constraints.isEmpty()) {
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

    /**
     * 克隆视图
     *
     * @param schema      数据库
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     */
    public void cloneView(String schema, String viewName, String newViewName) {
        try {
            Db2View source = this.selectView(schema, viewName);
            Db2View clone = new Db2View();
            clone.setSchema(schema);
            clone.setName(newViewName);
            clone.setDefinition(source.getDefinition());
            clone.setComment(source.getComment());
            Db2CreateViewParam param = new Db2CreateViewParam();
            param.setSchema(schema);
            param.setView(clone);
            this.createView(param);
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
            if (StringUtil.isBlank(sql)) {
                throw new ShellException("Function definition is empty");
            }
            sql = ShellDb2Helper.renameRoutineDefinition(sql, "FUNCTION", functionName, newFunctionName);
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
            if (StringUtil.isBlank(sql)) {
                throw new ShellException("Procedure definition is empty");
            }
            sql = ShellDb2Helper.renameRoutineDefinition(sql, "PROCEDURE", procedureName, newProcedureName);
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
    public List<Db2RoutineParam> listRoutineParam(String schema, String routineName, String routineType) throws Exception {
        try {
            Connection connection = this.getConnManager().connection(schema);
            boolean function = routineType != null && routineType.toUpperCase().startsWith("F");
            // SYSCAT.ROUTINEPARMS 没有 Oracle 的 MODE、ROUTINETYPE 列：
            // 例程类型通过关联 SYSCAT.ROUTINES 的 ROUTINETYPE 过滤，
            // 参数方向（IN/OUT/IN OUT）改由驱动元数据提供。
            String sql = """
                    SELECT
                        P.ORDINAL AS POSITION,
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
                        P.ORDINAL > 0
                    ORDER BY
                        P.ORDINAL
                    """;
            List<Db2RoutineParam> params = new ArrayList<>();
            // DB2 函数的参数只有输入方向；过程参数方向从驱动元数据读取
            Map<Integer, String> modes = function
                    ? Map.of()
                    : this.routineParamModes(connection, schema, routineName);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, routineName);
            statement.setString(3, function ? "F" : "P");
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                Db2RoutineParam param = new Db2RoutineParam();
                param.setValue(resultSet.getString("DEFAULT_VALUE"));
                param.setSize(resultSet.getInt("DATA_SIZE"));
                param.setDigits(resultSet.getInt("DIGITS"));
                param.setPosition(resultSet.getInt("POSITION"));
                param.setType(resultSet.getString("DATA_TYPE"));
                param.setName(resultSet.getString("PARAMETER_NAME"));
                param.setMode(modes.getOrDefault(param.getPosition(), "IN"));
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
                        case DatabaseMetaData.procedureColumnInOut -> "IN OUT";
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
     * 查询函数参数列表
     *
     * @param schema       模式名称
     * @param functionName 函数名称
     * @return 参数列表
     * @throws Exception 异常
     */
    public List<Db2RoutineParam> listFunctionParam(String schema, String functionName) throws Exception {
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
    public List<Db2RoutineParam> listProcedureParam(String schema, String procedureName) throws Exception {
        return listRoutineParam(schema, procedureName, "PROCEDURE");
    }

    private static String routineBody(String createDefinition) {
        if (StringUtil.isBlank(createDefinition)) {
            return "";
        }
        String upper = createDefinition.toUpperCase();
        int start = -1;
        int markerLength = 0;
        for (String marker : new String[]{"\nAS\n", " AS\n", "\nAS ", " AS "}) {
            int index = upper.indexOf(marker);
            if (index >= 0 && (start < 0 || index < start)) {
                start = index;
                markerLength = marker.length();
            }
        }
        return start < 0 ? createDefinition : createDefinition.substring(start + markerLength).strip();
    }

    private static String appendCharacteristic(String characteristic, String value) {
        return StringUtil.isBlank(characteristic) ? value : characteristic + "," + value;
    }

    private static String appendCharacteristicIfMissing(String characteristic, String value) {
        if (StringUtil.containsIgnoreCase(characteristic, value)) {
            return characteristic;
        }
        return appendCharacteristic(characteristic, value);
    }

    private static String appendCharacteristicFromDefinition(String characteristic, String definition, String value) {
        if (StringUtil.containsIgnoreCase(definition, value)) {
            return appendCharacteristicIfMissing(characteristic, value);
        }
        return characteristic;
    }

    private static String parseSecurityType(String definition) {
        if (StringUtil.containsIgnoreCase(definition, "AUTHID")
                || StringUtil.containsIgnoreCase(definition, "BEQUEATH")) {
            if (StringUtil.containsIgnoreCase(definition, "CURRENT_USER")) {
                return "CURRENT_USER";
            }
            if (StringUtil.containsIgnoreCase(definition, "DEFINER")) {
                return "DEFINER";
            }
        }
        return null;
    }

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
        List<Db2ForeignKey> foreignKeys = this.selectForeignKeys(schema, table);
        for (Db2ForeignKey foreignKey : foreignKeys) {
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
    public void createSequence(Db2CreateSequenceParam param) {
        try {
            String sql = Db2SequenceCreateSqlGenerator.generateSqlSingle(param);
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return size;
    }

    public List<Db2Sequence> selectSequencesSimple(String schema) {
        ShellSequenceSelectParam param = new ShellSequenceSelectParam();
        param.setFull(false);
        param.setSchema(schema);
        return this.selectSequences(param);
    }

    public void cloneSequence(String schema, String sequenceName, String newSequenceName) {
        String sql = this.showCreateSequence(schema, sequenceName);
        try {
            sql = sql.replace("SEQUENCE " + DBUtil.wrap(sequenceName, DBDialect.DB2), "SEQUENCE " + DBUtil.wrap(newSequenceName, DBDialect.DB2));
            sql = sql.replace("SEQUENCE " + DBUtil.wrap(schema, sequenceName, DBDialect.DB2), "SEQUENCE " + DBUtil.wrap(schema, newSequenceName, DBDialect.DB2));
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

    public Db2Sequence selectSequence(String schema, String sequenceName) {
        try {
            PreparedStatement statement;
            Connection connection = this.getConnManager().connection(schema);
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
            while (resultSet.next()) {
                String createDefinition = ShellDb2Helper.getSequenceDefinition(connection, schema, sequenceName);
                String cycleFlag = resultSet.getString("CYCLE_FLAG");
                String orderFlag = resultSet.getString("ORDER_FLAG");
                sequence.setSchema(schema);
                sequence.setMinVal(sequenceNumber(resultSet, "MIN_VALUE"));
                sequence.setMaxVal(sequenceNumber(resultSet, "MAX_VALUE"));
                sequence.setCacheSize(sequenceNumber(resultSet, "CACHE_SIZE"));
                sequence.setCurrentVal(sequenceNumber(resultSet, "CURRENT_VALUE"));
                sequence.setIncrementBy(sequenceNumber(resultSet, "INCREMENT_BY"));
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

    public void dropSequence(Db2Sequence sequence) {
        try {
            String sql = "DROP SEQUENCE " + DBUtil.wrap(sequence.getSchema(), sequence.getName(), DBDialect.DB2);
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
            Db2Sequence sequence = new Db2Sequence();
            sequence.setSchema(schema);
            sequence.setName(oldSequenceName);
            this.dropSequence(sequence);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    public void alertSequence(Db2AlertSequenceParam param) {
        Connection connection = null;
        try {
            String schema = param.getSchema();
            param.setOriginalSequence(this.selectSequence(schema, param.getSequenceName()));
            List<String> sqlList = Db2SequenceAlertSqlGenerator.generateSql(
                    param, this.supportsSequenceRestart());
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            connection = this.getConnManager().connection(schema);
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
