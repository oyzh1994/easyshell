package cn.oyzh.easyshell.opengauss;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.type.ShellTypeHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.opengauss.object.OpenGaussCheck;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.easyshell.opengauss.object.OpenGaussDatabase;
import cn.oyzh.easyshell.opengauss.object.OpenGaussForeignKey;
import cn.oyzh.easyshell.opengauss.object.OpenGaussFunction;
import cn.oyzh.easyshell.opengauss.generator.function.OpenGaussFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.function.OpenGaussFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.procedure.OpenGaussProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.procedure.OpenGaussProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.sequence.OpenGaussSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.sequence.OpenGaussSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.table.OpenGaussTableAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.table.OpenGaussTableCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.view.OpenGaussViewAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.view.OpenGaussViewCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.object.OpenGaussIndex;
import cn.oyzh.easyshell.opengauss.object.OpenGaussProcedure;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecord;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecordPrimaryKey;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRoutineParam;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSchema;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSequence;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTrigger;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTypeDefinition;
import cn.oyzh.easyshell.opengauss.object.OpenGaussView;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussExecuteResult;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussExplainResult;
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussDataUtil;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussDefaultValueUtil;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBObjectParam;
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
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBRoutine;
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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
 * OpenGauss数据库客户端封装，提供数据库连接、表/视图/函数/过程/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussClient implements ShellBaseClient, DBClient {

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

    // ===== 连接与属性 =====

    /**
     * 构造OpenGauss客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellOpenGaussClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.OPENGAUSS;
    }

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellOpenGaussConnManager();
        }
        return this.connManager;
    }

    /**
     * 获取配置的默认库名称
     * <p>
     * OpenGauss 一个连接对应一个库，配置中的库即为默认库。
     *
     * @return 库名称
     */
    public String defaultDatabase() {
        if (this.connManager instanceof ShellOpenGaussConnManager manager) {
            return manager.defaultDatabase();
        }
        String database = this.shellConnect == null ? null : this.shellConnect.getDatabase();
        return StringUtil.isBlank(database) ? "opengauss" : database;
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
            String sql;
            //            if (this.isDbaRole()) {
            //                sql = "SELECT TABLESPACE_NAME FROM DBA_TABLESPACES WHERE STATUS = 0";
            //            } else {
            sql = "SELECT SPCNAME FROM PG_CATALOG.PG_TABLESPACE ORDER BY SPCNAME";
            //            }
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                engines.add(resultSet.getString(1));
            }
            IOUtil.close(resultSet);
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
            JulLog.warn("OpenGauss client close error.", ex);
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
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "OPENGAUSS");
        connConfig.setHost(ip);
        connConfig.setPort(port);
        connConfig.setUser(this.shellConnect.getUser());
        connConfig.setPassword(this.shellConnect.getPassword());
        // 数据库名称
        connConfig.setDatabase(this.shellConnect.getDatabase());
        // SSL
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
            connConfig.setSocketFactory(ShellOpenGaussProxySocketFactory.class.getName());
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
            return this.getConnManager().isValid(connection);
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
            if (this.getConnManager().isValid(this.connection())) {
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
            JulLog.warn("OpenGauss client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<OpenGaussDatabase> selectDatabases() {
        List<OpenGaussDatabase> list = new ArrayList<>();
        try {
            String sql = """
                    SELECT
                        D.DATNAME AS "NAME",
                        PG_CATALOG.PG_GET_USERBYID(D.DATDBA) AS "OWNER",
                        PG_CATALOG.PG_ENCODING_TO_CHAR(D.ENCODING) AS "ENCODING",
                        D.DATCOLLATE AS "COLLATE",
                        D.DATCTYPE AS "CTYPE",
                        D.DATISTEMPLATE AS "TEMPLATE",
                        PG_CATALOG.OBJ_DESCRIPTION(D.OID, 'pg_database') AS "COMMENT"
                    FROM
                        PG_CATALOG.PG_DATABASE D
                    WHERE
                        NOT D.DATISTEMPLATE
                    AND
                        D.DATALLOWCONN
                    ORDER BY
                        D.DATNAME
                    """;
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            while (resultSet.next()) {
                OpenGaussDatabase database = new OpenGaussDatabase();
                database.setName(resultSet.getString("NAME"));
                database.setOwner(resultSet.getString("OWNER"));
                database.setEncoding(resultSet.getString("ENCODING"));
                database.setCollate(resultSet.getString("COLLATE"));
                database.setCtype(resultSet.getString("CTYPE"));
                database.setTemplate(resultSet.getBoolean("TEMPLATE"));
                database.setComment(resultSet.getString("COMMENT"));
                database.initStatus();
                // 记录原始快照，便于修改时做增量对比
                database.commitCurrentData();
                list.add(database);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(list);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return list;
    }

    @Override
    public List<OpenGaussSchema> selectSchemas(String database) {
        try {
            Statement statement = this.connection(database, null).createStatement();
            List<OpenGaussSchema> list = new ArrayList<>();
            String sql;
            //            if (this.isDbaRole()) {
            //                sql = "SELECT * FROM SYSOBJECTS WHERE TYPE$ = 'SCH'";
            //            } else {
            sql = """
                    SELECT
                        NSPNAME
                    FROM
                        PG_CATALOG.PG_NAMESPACE
                    WHERE
                        NSPNAME NOT IN ('pg_catalog', 'information_schema', 'blockchain', 'cstore', 'db4ai', 'dbe_perf', 'dbe_pldebugger', 'dbe_pldeveloper', 'dbe_sql_util', 'pkg_service', 'snapshot', 'sqladvisor')
                    AND
                        NSPNAME NOT LIKE 'pg_toast%'
                    AND
                        NSPNAME NOT LIKE 'pg_temp_%'
                    AND
                        NSPNAME NOT LIKE 'pg_toast_temp_%'
                    ORDER BY
                        NSPNAME
                    """;
            //                sql = "SELECT SF_GET_SCHEMA_NAME_BY_ID(CURRENT_SCHID);";
            //            }
            this.printSql(sql);
            ResultSet resultSet = statement.executeQuery(sql);
            while (resultSet.next()) {
                OpenGaussSchema schema = new OpenGaussSchema();
                String name = resultSet.getString(1);
                schema.setName(name);
                schema.setDbName(database);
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
    public OpenGaussDatabase database(String name) {
        OpenGaussDatabase database = new OpenGaussDatabase();
        database.setName(name);
        try {
            String sql = """
                    SELECT
                        PG_CATALOG.PG_GET_USERBYID(D.DATDBA) AS "OWNER",
                        PG_CATALOG.PG_ENCODING_TO_CHAR(D.ENCODING) AS "ENCODING",
                        D.DATCOLLATE AS "COLLATE",
                        D.DATCTYPE AS "CTYPE",
                        D.DATISTEMPLATE AS "TEMPLATE",
                        PG_CATALOG.OBJ_DESCRIPTION(D.OID, 'pg_database') AS "COMMENT"
                    FROM
                        PG_CATALOG.PG_DATABASE D
                    WHERE
                        D.DATNAME = ?
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection().prepareStatement(sql);
            statement.setString(1, name);
            ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                database.setOwner(resultSet.getString("OWNER"));
                database.setEncoding(resultSet.getString("ENCODING"));
                database.setCollate(resultSet.getString("COLLATE"));
                database.setCtype(resultSet.getString("CTYPE"));
                database.setTemplate(resultSet.getBoolean("TEMPLATE"));
                database.setComment(resultSet.getString("COMMENT"));
                database.initStatus();
                // 记录原始快照，便于修改时做增量对比
                database.commitCurrentData();
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return database;
    }

//    /**
//     * 查询模式信息
//     *
//     * @param schema 模式名称
//     * @return 模式对象
//     */
//    public OpenGaussSchema schema(String schema) {
//        return this.schema(null, schema);
//    }

    @Override
    public OpenGaussSchema schema(String database, String schema) {
        try {
            OpenGaussSchema dbSchema = new OpenGaussSchema();
            dbSchema.setName(schema);
            dbSchema.setDbName(database);
            return dbSchema;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existDatabase(String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        try {
            String sql = "SELECT 1 FROM PG_CATALOG.PG_DATABASE WHERE DATNAME = ?";
            this.printSql(sql);
            PreparedStatement statement = this.connection().prepareStatement(sql);
            statement.setString(1, name);
            ResultSet resultSet = statement.executeQuery();
            boolean exist = resultSet.next();
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return exist;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public DBDatabase newDatabase() {
        return new OpenGaussDatabase();
    }

    @Override
    public DBSchema newSchema() {
        return new OpenGaussSchema();
    }

    @Override
    public boolean supportDatabaseOwner() {
        return true;
    }

    @Override
    public boolean supportDatabaseEncoding() {
        return true;
    }

    @Override
    public boolean supportDatabaseComment() {
        return true;
    }

    @Override
    public boolean supportDatabaseCommentUpdate() {
        return true;
    }

    @Override
    public boolean supportSchemaRename() {
        return true;
    }

    @Override
    public void createDatabase(DBDatabase database) {
        OpenGaussDatabase db = (OpenGaussDatabase) database;
        Connection connection = null;
        Statement statement = null;
        try {
            StringBuilder sql = new StringBuilder("CREATE DATABASE ")
                    .append(DBUtil.wrap(db.getName(), this.getDialect()));
            if (StringUtil.isNotBlank(db.getOwner())) {
                sql.append(" OWNER ").append(DBUtil.wrap(db.getOwner(), this.getDialect()));
            }
            if (StringUtil.isNotBlank(db.getEncoding())) {
                sql.append(" ENCODING ").append(DBUtil.wrapString(db.getEncoding(), this.getDialect()));
            }
            this.printSql(sql.toString());
            connection = this.connection();
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            statement.executeUpdate(sql.toString());
            if (StringUtil.isNotBlank(db.getComment())) {
                String commentSql = "COMMENT ON DATABASE " + DBUtil.wrap(db.getName(), this.getDialect())
                        + " IS " + DBUtil.wrapString(db.getComment(), this.getDialect());
                this.printSql(commentSql);
                statement.executeUpdate(commentSql);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
        }
    }

    @Override
    public void createSchema(DBSchema schema) {
        try {
            StringBuilder builder = new StringBuilder("CREATE SCHEMA ");
            builder.append(DBUtil.wrap(schema.getName(), this.getDialect()));
            String sql = builder.toString();
            this.printSql(sql);
            // 作用域直接取自模式对象，不再保留 (database, schema) 的重载入口
            Statement statement = this.connection(schema.getDbName(), null).createStatement();
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // 旧实现：createSchema(String, DBSchema) 仅内部转发、且与契约入口作用相同，已并入 createSchema(DBSchema)，原文注释保留待清理
//    /**
//     * 创建模式（指定库）
//     *
//     * @param database 库名称
//     * @param schema   模式
//     */
//    public void createSchema(String database, DBSchema schema) {
//        try {
//            StringBuilder builder = new StringBuilder("CREATE SCHEMA ");
//            builder.append(DBUtil.wrap(schema.getName(), this.getDialect()));
//            String sql = builder.toString();
//            this.printSql(sql);
//            Statement statement = this.connection(database, null).createStatement();
//            statement.execute(sql);
//            IOUtil.close(statement);
//        } catch (Exception ex) {
//            ex.printStackTrace();
//            throw new ShellException(ex);
//        }
//    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        OpenGaussDatabase db = (OpenGaussDatabase) database;
        Connection connection = null;
        Statement statement = null;
        try {
            connection = this.connection();
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            // 重命名
            String originalName = db.originalName();
            if (StringUtil.isNotBlank(originalName) && !StringUtil.equals(originalName, db.getName())) {
                String sql = "ALTER DATABASE " + DBUtil.wrap(originalName, this.getDialect())
                        + " RENAME TO " + DBUtil.wrap(db.getName(), this.getDialect());
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            // 所有者
            if (StringUtil.isNotBlank(db.getOwner())) {
                String sql = "ALTER DATABASE " + DBUtil.wrap(db.getName(), this.getDialect())
                        + " OWNER TO " + DBUtil.wrap(db.getOwner(), this.getDialect());
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            // 注释
            if (db.hasOriginalData("comment")) {
                String sql = "COMMENT ON DATABASE " + DBUtil.wrap(db.getName(), this.getDialect())
                        + " IS " + (StringUtil.isBlank(db.getComment())
                        ? "NULL" : DBUtil.wrapString(db.getComment(), this.getDialect()));
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            db.commitCurrentData();
            return true;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
        }
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        try {
            String oldName = schema.originalName();
            String newName = schema.getName();
            // 名称变更时生成重命名语句
            if (StringUtil.isNotBlank(oldName) && StringUtil.isNotBlank(newName) && !oldName.equals(newName)) {
                String sql = "ALTER SCHEMA " + DBUtil.wrap(oldName, this.getDialect())
                        + " RENAME TO " + DBUtil.wrap(newName, this.getDialect());
                this.printSql(sql);
                // 作用域直接取自模式对象，不再保留 (database, schema) 的重载入口
                Statement statement = this.connection(schema.getDbName(), null).createStatement();
                try {
                    statement.executeUpdate(sql);
                } finally {
                    IOUtil.close(statement);
                }
            }
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // 旧实现：alterSchema(String, DBSchema) 仅内部转发、且与契约入口作用相同，已并入 alterSchema(DBSchema)，原文注释保留待清理
//    /**
//     * 修改模式（指定库）
//     *
//     * @param database 库名称
//     * @param schema   模式
//     * @return 修改成功返回true，否则返回false
//     */
//    public boolean alterSchema(String database, DBSchema schema) {
//        try {
//            String oldName = schema.originalName();
//            String newName = schema.getName();
//            // 名称变更时生成重命名语句
//            if (StringUtil.isNotBlank(oldName) && StringUtil.isNotBlank(newName) && !oldName.equals(newName)) {
//                String sql = "ALTER SCHEMA " + DBUtil.wrap(oldName, this.getDialect())
//                        + " RENAME TO " + DBUtil.wrap(newName, this.getDialect());
//                this.printSql(sql);
//                Statement statement = this.connection(database, null).createStatement();
//                try {
//                    statement.executeUpdate(sql);
//                } finally {
//                    IOUtil.close(statement);
//                }
//            }
//            return true;
//        } catch (Exception ex) {
//            throw new ShellException(ex);
//        }
//    }

    @Override
    public boolean dropDatabase(String name) {
        Statement statement = null;
        try {
            // 先释放该库的所有连接，避免库仍被连接占用
            this.closeDatabase(name);
            String sql = "DROP DATABASE " + DBUtil.wrap(name, this.getDialect());
            this.printSql(sql);
            statement = this.connection().createStatement();
            statement.executeUpdate(sql);
            return true;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
        }
    }

    /**
     * 关闭指定库的连接
     *
     * @param name 库名称
     */
    public void closeDatabase(String name) {
        if (this.connManager instanceof ShellOpenGaussConnManager manager) {
            manager.removeConnections(name);
        }
    }

    @Override
    public boolean dropSchema(String database, String schema) {
        try {
            String sql = "DROP SCHEMA " + DBUtil.wrap(schema, this.getDialect()) + " CASCADE";
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 表 =====

    //    /**
    //     * 查询表信息(简要信息)
    //     *
    //     * @param database  数据库名称
    //     * @param schema    模式名称
    //     * @param tableName 表名称
    //     * @return 表对象
    //     */
    //    public OpenGaussTable selectTableSimple(String database, String schema, String tableName) {
    //        DBTableSelectParam param = new DBTableSelectParam(database, schema);
    //        param.setFull(false);
    //        param.setDbName(database);
    //        param.setSchema(schema);
    //        param.setTableName(tableName);
    //        return this.selectTable(param);
    //    }

    @Override
    public OpenGaussTable selectTable(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String database = entry.getDbName();
            String tableName = entry.getTableName();
        try {
            OpenGaussTable table = new OpenGaussTable();
            table.setSchema(schema);
            table.setDbName(database);
            table.setName(tableName);
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        PG_CATALOG.OBJ_DESCRIPTION(C.OID, 'pg_class') AS "TABLE_COMMENT",
                        COALESCE(TS.SPCNAME, DTS.SPCNAME) AS "TABLE_SPACE"
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_TABLESPACE TS ON TS.OID = C.RELTABLESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_DATABASE PD ON PD.DATNAME = CURRENT_DATABASE()
                    LEFT JOIN
                        PG_CATALOG.PG_TABLESPACE DTS ON DTS.OID = PD.DATTABLESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        C.RELKIND IN ('r', 'p')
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
            // 表不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            // 完整信息才生成建表语句
            if (entry.isFull()) {
                table.setCreateDefinition(this.showCreateTable(this.table(database, schema, tableName)));
            }
            return table;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    //    public boolean isSupportEventFeature() {
    //        return this.isSupportFeature(DBFeature.EVENT);
    //    }

    //    /**
    //     * 查询表列表(简要信息)
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @return 表列表
    //     */
    //    public List<OpenGaussTable> selectTablesSimple(String database, String schema) {
    //        DBTableSelectParam param = new DBTableSelectParam(database, schema);
    //        param.setFull(false);
    //        param.setDbName(database);
    //        param.setSchema(schema);
    //        return this.selectTables(param);
    //    }

    @Override
    public List<OpenGaussTable> selectTables(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String database = entry.getDbName();
            String tableNameFilter = entry.getTableName();
        try {
            List<OpenGaussTable> tables = new ArrayList<>();
            Connection connection = this.connection(database, null);
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        C.RELNAME AS "TABLE_NAME",
                        PG_CATALOG.OBJ_DESCRIPTION(C.OID, 'pg_class') AS "TABLE_COMMENT",
                        COALESCE(TS.SPCNAME, DTS.SPCNAME) AS "TABLE_SPACE"
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_TABLESPACE TS ON TS.OID = C.RELTABLESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_DATABASE PD ON PD.DATNAME = CURRENT_DATABASE()
                    LEFT JOIN
                        PG_CATALOG.PG_TABLESPACE DTS ON DTS.OID = PD.DATTABLESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELKIND IN ('r', 'p')
                    """);
            // 表名按参数可选收窄
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql.append(" AND C.RELNAME = ?");
            }
            sql.append(" ORDER BY C.RELNAME");
            this.printSql(sql.toString());
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(2, tableNameFilter);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                OpenGaussTable table = new OpenGaussTable();
                String tableName = resultSet.getString("TABLE_NAME");
                String tableSpace = resultSet.getString("TABLE_SPACE");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                table.setSchema(schema);
                table.setDbName(database);
                table.setName(tableName);
                table.setComment(tableComment);
                table.setTableSpace(tableSpace);
                tables.add(table);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 完整信息才生成建表语句
            if (entry.isFull()) {
                for (OpenGaussTable table : tables) {
                    try {
                        table.setCreateDefinition(this.showCreateTable(this.table(database, schema, table.getName())));
                    } catch (Exception ex) {
                        JulLog.warn("showCreateTable error, table: {}", table.getName(), ex);
                    }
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
    public void createTable(DBTableCreateParam<?> p) {
        DBTableCreateParam<?> param = (DBTableCreateParam<?>) p;
        String database = param.dbName();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            connection = this.connection(database, null);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, OpenGaussTableCreateSqlGenerator.class);
            for (String sqlStr : sqlList) {
                this.printSql(sqlStr);
                statement.executeUpdate(sqlStr);
            }
            connection.commit();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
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
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        String database = param.dbName();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, OpenGaussTableAlertSqlGenerator.class);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            connection = this.connection(database, null);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                this.printSql(sql);
                // 序列同步会生成SELECT setval(...)，该语句有结果集，不能使用executeUpdate
                statement.execute(sql);
            }
            connection.commit();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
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
    }

    //    @Deprecated
    //    public boolean existTable(String schema, String tableName) {
    //        boolean result;
    //        try {
    //            String sql = "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ? AND TABLE_NAME = ?";
    //            PreparedStatement statement = this.connection(null, schema).prepareStatement(sql);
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

    @Override
    public void renameTable(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldTableName = entry.getName();
        String newTableName = entry.getNewName();
        try {
            String sql = "ALTER TABLE " + DBUtil.wrap(schema, oldTableName, this.getDialect())
                    + " RENAME TO " + DBUtil.wrap(newTableName, this.getDialect());
            Connection connection = this.connection(database, null);
            Statement statement = connection.createStatement();
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public String cloneTable(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        boolean includeRecord = entry.isIncludeRecord();
        String tableName = entry.getName();
        String newTableName = entry.getNewName();
        boolean created = false;
        try {
            Connection connection = this.connection(database, null);
            String sourceTable = DBUtil.wrap(schema, tableName, this.getDialect());
            String newTable = DBUtil.wrap(schema, newTableName, this.getDialect());
            // 克隆表结构（包含默认值、约束、索引、注释、IDENTITY、SERIAL默认表达式等）
            String sql = "CREATE TABLE " + newTable + " (LIKE " + sourceTable + " INCLUDING ALL)";
            this.printSql(sql);
            Statement statement = connection.createStatement();
            statement.execute(sql);
            created = true;
            // 克隆数据
            if (includeRecord) {
                // 生成列的值由表达式计算得出，不能显式写入；LIKE INCLUDING ALL 会连同
                // 生成列表达式一起复制，用 SELECT * 复制数据会报
                // "cannot insert a non-DEFAULT value into column"，因此按列清单跳过生成列。
                List<String> insertColumns = this.selectColumns(new DBColumnSelectParam(database, schema, newTableName))
                        .stream()
                        .filter(column -> !column.isGenerated())
                        .map(column -> DBUtil.wrap(column.getName(), this.getDialect()))
                        .toList();
                if (!insertColumns.isEmpty()) {
                    String columnSql = String.join(", ", insertColumns);
                    String insertSql = "INSERT INTO " + newTable + " (" + columnSql + ")";
                    // GENERATED ALWAYS AS IDENTITY列需要OVERRIDING SYSTEM VALUE才能写入
                    if (this.hasAlwaysIdentityColumn(database, schema, newTableName)) {
                        insertSql += " OVERRIDING SYSTEM VALUE";
                    }
                    insertSql += " SELECT " + columnSql + " FROM " + sourceTable;
                    this.printSql(insertSql);
                    statement.executeUpdate(insertSql);
                }
            }
            // LIKE INCLUDING ALL会复制SERIAL列的nextval默认值，但不会复制序列本身
            this.cloneSerialSequences(statement, schema, tableName, newTableName);
            IOUtil.close(statement);
        } catch (Exception ex) {
            // 克隆中途失败时库里已经留下了本次新建的表，这里清掉，
            // 避免用户看到报错后重试又撞上「表已存在」
            if (created) {
                try (Statement dropStmt = this.connection(database, null).createStatement()) {
                    String dropSql = "DROP TABLE IF EXISTS "
                            + DBUtil.wrap(schema, newTableName, this.getDialect()) + " CASCADE";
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

    /**
     * 为新克隆表中的SERIAL列同步/重建序列
     * <p>
     * openGauss 的 {@code LIKE INCLUDING ALL} 会为 SERIAL 列在新表上自动创建独立序列
     * （{@code <新表>_<列>_seq}，且已 OWNED BY 新列、默认值已指向新序列），此时不能
     * DROP DEFAULT 后重新 CREATE SEQUENCE，否则会报 relation already exists，
     * 只需把新序列当前值同步到克隆数据中的最大值。
     * 仅当源列默认值引用的是非从属序列（LIKE 不会生成新序列）时，才走重建序列流程。
     *
     * @param statement   语句
     * @param schema      模式
     * @param sourceTable 源表
     * @param targetTable 目标表
     * @throws Exception 异常
     */
    private void cloneSerialSequences(Statement statement, String schema,
                                      String sourceTable, String targetTable) throws Exception {
        DBColumnSelectParam param = new DBColumnSelectParam(null, schema, sourceTable);
        param.setSchema(schema);
        param.setTableName(sourceTable);
        List<OpenGaussColumn> columns = this.selectColumns(param);
        String targetFullName = DBUtil.wrap(schema, targetTable, this.getDialect());
        for (OpenGaussColumn column : columns) {
            String serialType = column.getSerialType();
            if (serialType == null) {
                continue;
            }
            String targetColumn = DBUtil.wrap(column.getName(), this.getDialect());
            String ownedSequence = this.ownedSerialSequence(statement.getConnection(), schema,
                    targetTable, column.getName());
            if (ownedSequence != null) {
                String sequenceLiteral = String.valueOf(DBUtil.wrapData(ownedSequence, this.getDialect()));
                String setval = "SELECT setval(" + sequenceLiteral + "::regclass, COALESCE(MAX("
                        + targetColumn + "), 1), MAX(" + targetColumn + ") IS NOT NULL) FROM "
                        + targetFullName + ";";
                this.printSql(setval);
                statement.execute(setval);
                continue;
            }
            String dropDefault = "ALTER TABLE " + targetFullName
                    + " ALTER COLUMN " + targetColumn + " DROP DEFAULT;";
            this.printSql(dropDefault);
            statement.execute(dropDefault);
            String physicalType = ShellOpenGaussColumnUtil.serialBaseType(serialType);
            for (String sql : ShellOpenGaussUtil.buildSerialColumnSql(
                    schema, targetTable, column.getName(), physicalType)) {
                this.printSql(sql);
                statement.execute(sql);
            }
        }
    }

    /**
     * 查询目标表指定列从属的序列（OWNED BY 该列的序列）
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表名称
     * @param columnName 列名称
     * @return 序列的全限定名，不存在返回null
     * @throws Exception 异常
     */
    private String ownedSerialSequence(Connection connection, String schema,
                                       String tableName, String columnName) throws Exception {
        String sql = """
                SELECT
                    seq_ns.nspname,
                    seq.relname
                FROM
                    PG_CATALOG.PG_CLASS seq
                JOIN PG_CATALOG.PG_NAMESPACE seq_ns ON seq_ns.oid = seq.relnamespace
                JOIN PG_CATALOG.PG_DEPEND dep ON dep.objid = seq.oid
                    AND dep.deptype = 'a'
                    AND dep.classid = 'pg_catalog.pg_class'::regclass
                JOIN PG_CATALOG.PG_CLASS tbl ON tbl.oid = dep.refobjid
                JOIN PG_CATALOG.PG_NAMESPACE tbl_ns ON tbl_ns.oid = tbl.relnamespace
                JOIN PG_CATALOG.PG_ATTRIBUTE att ON att.attrelid = tbl.oid
                    AND att.attnum = dep.refobjsubid
                WHERE
                    seq.relkind = 'S'
                AND
                    tbl_ns.nspname = ?
                AND
                    tbl.relname = ?
                AND
                    att.attname = ?
                LIMIT 1
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, tableName);
            ps.setString(3, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return DBUtil.wrap(rs.getString(1), rs.getString(2), this.getDialect());
                }
            }
        }
        return null;
    }

    /**
     * 判断表是否存在GENERATED ALWAYS AS IDENTITY字段
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @param database  库名称
     * @return 结果
     * @throws Exception 异常
     */
    private boolean hasAlwaysIdentityColumn(String database, String schema, String tableName) throws Exception {
        Connection connection = this.connection(database, null);
        String sql = """
                SELECT
                    COUNT(*)
                FROM
                    INFORMATION_SCHEMA.COLUMNS
                WHERE
                    TABLE_SCHEMA = ?
                AND
                    TABLE_NAME = ?
                AND
                    IS_IDENTITY = 'YES'
                AND
                    IDENTITY_GENERATION = 'ALWAYS'
                """;
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setString(1, schema);
        statement.setString(2, tableName);
        ResultSet resultSet = statement.executeQuery();
        boolean result = resultSet.next() && resultSet.getInt(1) > 0;
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return result;
    }

    @Override
    public void clearTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Statement statement = this.connection(database, null).createStatement();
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
        try (Statement statement = this.connection(database, null).createStatement()) {
            String table = DBUtil.wrap(schema, tableName, this.getDialect());
            String sql = "TRUNCATE TABLE " + table + " RESTART IDENTITY";
            try {
                this.printSql(sql);
                statement.executeUpdate(sql);
            } catch (Exception ex) {
                // openGauss 基于 PGXC 架构，不支持 RESTART IDENTITY，
                // 降级为普通 TRUNCATE，再手动把从属序列重置到起始值
                if (!this.isPgxcRestartIdentityUnsupported(ex)) {
                    throw ex;
                }
                sql = "TRUNCATE TABLE " + table;
                this.printSql(sql);
                statement.executeUpdate(sql);
                this.resetOwnedSequences(statement.getConnection(), schema, tableName);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 异常是否为 PGXC 不支持 RESTART IDENTITY
     *
     * @param throwable 异常
     * @return 是返回true，否则返回false
     */
    private boolean isPgxcRestartIdentityUnsupported(Throwable throwable) {
        Throwable cause = throwable;
        while (cause != null) {
            String message = cause.getMessage();
            if (message != null && message.contains("PGXC does not support RESTART IDENTITY")) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    /**
     * 将表列从属的序列（SERIAL/IDENTITY）重置到起始值，等价于 RESTART IDENTITY
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表名称
     */
    private void resetOwnedSequences(Connection connection, String schema, String tableName) {
        String sql = """
                SELECT
                    seq_ns.nspname AS SEQ_SCHEMA,
                    seq.relname AS SEQ_NAME,
                    (PG_CATALOG.PG_SEQUENCE_PARAMETERS(seq.oid)).START_VALUE AS START_VALUE
                FROM
                    PG_CATALOG.PG_CLASS seq
                JOIN PG_CATALOG.PG_NAMESPACE seq_ns ON seq_ns.oid = seq.relnamespace
                JOIN PG_CATALOG.PG_DEPEND dep ON dep.objid = seq.oid
                    AND dep.deptype IN ('a', 'i')
                    AND dep.classid = 'pg_catalog.pg_class'::regclass
                JOIN PG_CATALOG.PG_CLASS tbl ON tbl.oid = dep.refobjid
                JOIN PG_CATALOG.PG_NAMESPACE tbl_ns ON tbl_ns.oid = tbl.relnamespace
                WHERE
                    seq.relkind = 'S'
                AND
                    tbl_ns.nspname = ?
                AND
                    tbl.relname = ?
                """;
        List<String> setvalSqls = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String sequence = DBUtil.wrap(rs.getString("SEQ_SCHEMA"), rs.getString("SEQ_NAME"), this.getDialect());
                    String sequenceLiteral = String.valueOf(DBUtil.wrapData(sequence, this.getDialect()));
                    String startValue = rs.getString("START_VALUE");
                    if (StringUtil.isBlank(startValue)) {
                        startValue = "1";
                    }
                    // is_called=false 表示起始值由下一次 nextval 返回
                    setvalSqls.add("SELECT setval(" + sequenceLiteral + "::regclass, " + startValue + ", false)");
                }
            }
        } catch (Exception ex) {
            // 查询从属序列失败不影响截断结果
            JulLog.error("Exception caught", ex);
            return;
        }
        for (String setvalSql : setvalSqls) {
            try (Statement statement = connection.createStatement()) {
                this.printSql(setvalSql);
                statement.execute(setvalSql);
            } catch (Exception ex) {
                // 单个序列重置失败不影响截断结果
                JulLog.error("Exception caught", ex);
            }
        }
    }

    @Override
    public void dropTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Statement statement = this.connection(database, null).createStatement();
            String sql = "DROP TABLE IF EXISTS " + DBUtil.wrap(schema, tableName, this.getDialect()) + " CASCADE";
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 判断模式是否存在
     *
     * @param schema   模式名称
     * @param database 库名称
     * @return 存在返回true，否则返回false
     */
    public boolean existSchema(String database, String schema) {
        boolean result = false;
        try {
            String sql;
            //            if (this.isDbaRole()) {
            //                sql = "SELECT COUNT(*) FROM SYSOBJECTS WHERE TYPE$ = 'SCH' AND NAME = ?";
            //            } else {
            sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        PG_CATALOG.PG_NAMESPACE
                    WHERE
                        NSPNAME = ?
                    """;
            //            }
            this.printSql(sql);
            PreparedStatement statement = this.connection(database, null).prepareStatement(sql);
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

    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        try {
            Connection connection = this.connection(database, null);
            String fullName = DBUtil.wrap(schema, tableName, this.getDialect());
            List<String> definitions = new ArrayList<>();
            List<String> comments = new ArrayList<>();
            // 字段定义
            String sql = """
                    SELECT
                        A.ATTNAME AS "Field",
                        PG_CATALOG.FORMAT_TYPE(A.ATTTYPID, A.ATTTYPMOD) AS "Type",
                        PG_CATALOG.PG_GET_EXPR(AD.ADBIN, AD.ADRELID) AS "Default",
                        A.ATTNOTNULL AS "NotNull",
                        IC.IS_IDENTITY AS "IDENTITY",
                        IC.IDENTITY_GENERATION AS "IDENTITY_GENERATION",
                        IC.IS_GENERATED AS "GENERATED",
                        IC.GENERATION_EXPRESSION AS "GENERATION_EXPRESSION",
                        PG_CATALOG.PG_GET_SERIAL_SEQUENCE(
                            PG_CATALOG.QUOTE_IDENT(N.NSPNAME) || '.' || PG_CATALOG.QUOTE_IDENT(C.RELNAME),
                            A.ATTNAME
                        ) AS "SERIAL_SEQUENCE",
                        PG_CATALOG.COL_DESCRIPTION(A.ATTRELID, A.ATTNUM) AS "Comment"
                    FROM
                        PG_CATALOG.PG_ATTRIBUTE A
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_ATTRDEF AD ON AD.ADRELID = A.ATTRELID AND AD.ADNUM = A.ATTNUM
                    LEFT JOIN
                        INFORMATION_SCHEMA.COLUMNS IC ON IC.TABLE_SCHEMA = N.NSPNAME AND IC.TABLE_NAME = C.RELNAME AND IC.COLUMN_NAME = A.ATTNAME
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        A.ATTNUM > 0
                    AND
                        NOT A.ATTISDROPPED
                    ORDER BY
                        A.ATTNUM
                    """;
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                String field = resultSet.getString("Field");
                String type = resultSet.getString("Type");
                String defaultValue = resultSet.getString("Default");
                boolean notNull = resultSet.getBoolean("NotNull");
                String identity = resultSet.getString("IDENTITY");
                String identityGeneration = resultSet.getString("IDENTITY_GENERATION");
                String generated = resultSet.getString("GENERATED");
                String generationExpression = resultSet.getString("GENERATION_EXPRESSION");
                String serialSequence = resultSet.getString("SERIAL_SEQUENCE");
                String comment = resultSet.getString("Comment");
                // OpenGauss 5.x 不提供 pg_attribute.attgenerated/attidentity，统一从 information_schema.columns 读取
                boolean generatedColumn = "ALWAYS".equalsIgnoreCase(generated);
                String generatedValue = generatedColumn && StringUtil.isNotBlank(generationExpression)
                        ? generationExpression : defaultValue;
                String identityValue = "YES".equalsIgnoreCase(identity) ? identityGeneration : null;
                // 旧式serial列由物理整型和nextval默认值组成，导出时还原为SERIAL伪类型
                String serialType = !generatedColumn && StringUtil.isBlank(identityValue) && this.isNextValDefault(defaultValue)
                        && StringUtil.isNotBlank(serialSequence)
                        ? ShellOpenGaussColumnUtil.serialTypeFor(type)
                        : null;
                boolean serial = serialType != null;
                StringBuilder builder = new StringBuilder("  ");
                builder.append(DBUtil.wrap(field, this.getDialect()))
                        .append(" ").append(serial ? serialType : type);
                if (generatedColumn) {
                    builder.append(" GENERATED ALWAYS AS (").append(generatedValue).append(") ")
                            .append(this.generatedStorage(null));
                } else if (StringUtil.isNotBlank(defaultValue) && !serial) {
                    builder.append(" DEFAULT ").append(defaultValue);
                }
                if (notNull) {
                    builder.append(" NOT NULL");
                }
                if (!generatedColumn && !serial && StringUtil.equalsIgnoreCase(identityValue, "ALWAYS")) {
                    builder.append(" GENERATED ALWAYS AS IDENTITY");
                } else if (!generatedColumn && !serial && StringUtil.isNotBlank(identityValue)) {
                    builder.append(" GENERATED BY DEFAULT AS IDENTITY");
                }
                definitions.add(builder.toString());
                if (StringUtil.isNotBlank(comment)) {
                    comments.add("COMMENT ON COLUMN " + fullName + "."
                            + DBUtil.wrap(field, this.getDialect()) + " IS " + this.quoteLiteral(comment) + ";");
                }
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 主键定义
            String primaryKeySql = """
                    SELECT
                        CON.CONNAME AS "NAME",
                        A.ATTNAME AS "COLUMN_NAME"
                    FROM (
                        SELECT
                            C.*,
                            GENERATE_SERIES(1, ARRAY_LENGTH(C.CONKEY, 1)) AS "ORD"
                        FROM
                            PG_CATALOG.PG_CONSTRAINT C
                        WHERE
                            C.CONTYPE = 'p'
                    ) CON
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = CON.CONRELID AND A.ATTNUM = CON.CONKEY[CON."ORD"]::SMALLINT
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    ORDER BY
                        CON."ORD"
                    """;
            this.printSql(primaryKeySql);
            statement = connection.prepareStatement(primaryKeySql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            resultSet = statement.executeQuery();
            String primaryKeyName = null;
            List<String> primaryKeys = new ArrayList<>();
            while (resultSet.next()) {
                primaryKeyName = resultSet.getString("NAME");
                primaryKeys.add(resultSet.getString("COLUMN_NAME"));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (!primaryKeys.isEmpty()) {
                StringBuilder builder = new StringBuilder("  CONSTRAINT ");
                builder.append(DBUtil.wrap(primaryKeyName, this.getDialect())).append(" PRIMARY KEY (");
                for (String primaryKey : primaryKeys) {
                    builder.append(DBUtil.wrap(primaryKey, this.getDialect())).append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")");
                definitions.add(builder.toString());
            }
            // 唯一约束定义
            String uniqueSql = """
                    SELECT
                        CON.CONNAME AS "NAME",
                        A.ATTNAME AS "COLUMN_NAME"
                    FROM (
                        SELECT
                            C.*,
                            GENERATE_SERIES(1, ARRAY_LENGTH(C.CONKEY, 1)) AS "ORD"
                        FROM
                            PG_CATALOG.PG_CONSTRAINT C
                        WHERE
                            C.CONTYPE = 'u'
                    ) CON
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = CON.CONRELID AND A.ATTNUM = CON.CONKEY[CON."ORD"]::SMALLINT
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    ORDER BY
                        CON.CONNAME, CON."ORD"
                    """;
            this.printSql(uniqueSql);
            statement = connection.prepareStatement(uniqueSql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            resultSet = statement.executeQuery();
            Map<String, List<String>> uniqueConstraints = new LinkedHashMap<>();
            while (resultSet.next()) {
                String uniqueName = resultSet.getString("NAME");
                uniqueConstraints.computeIfAbsent(uniqueName, key -> new ArrayList<>())
                        .add(resultSet.getString("COLUMN_NAME"));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            for (Map.Entry<String, List<String>> entry : uniqueConstraints.entrySet()) {
                StringBuilder builder = new StringBuilder("  CONSTRAINT ");
                builder.append(DBUtil.wrap(entry.getKey(), this.getDialect())).append(" UNIQUE (");
                for (String column : entry.getValue()) {
                    builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")");
                definitions.add(builder.toString());
            }
            // 外键定义
            List<OpenGaussForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(database, schema, tableName));
            if (foreignKeys != null) {
                for (OpenGaussForeignKey foreignKey : foreignKeys) {
                    StringBuilder builder = new StringBuilder("  CONSTRAINT ");
                    builder.append(DBUtil.wrap(foreignKey.getName(), this.getDialect())).append(" FOREIGN KEY (");
                    for (String column : foreignKey.getColumns()) {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
                    }
                    StringUtil.deleteLast(builder, ",");
                    builder.append(") REFERENCES ")
                            .append(DBUtil.wrap(foreignKey.getReferencedDatabase(), foreignKey.getReferencedTable(), this.getDialect()))
                            .append(" (");
                    for (String column : foreignKey.getReferencedColumns()) {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
                    }
                    StringUtil.deleteLast(builder, ",");
                    builder.append(")");
                    if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())) {
                        builder.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
                    }
                    if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())) {
                        builder.append(" ON DELETE ").append(foreignKey.getDeletePolicy());
                    }
                    definitions.add(builder.toString());
                }
            }
            // 检查约束定义
            List<OpenGaussCheck> checks = this.selectChecks(new DBCheckSelectParam(database, schema, tableName));
            if (checks != null) {
                for (OpenGaussCheck check : checks) {
                    if (StringUtil.isBlank(check.getClause())) {
                        continue;
                    }
                    definitions.add("  CONSTRAINT " + DBUtil.wrap(check.getName(), this.getDialect())
                            + " CHECK (" + check.getClause() + ")");
                }
            }
            // 表定义
            StringBuilder builder = new StringBuilder("CREATE TABLE ").append(fullName).append(" (\n");
            for (int i = 0; i < definitions.size(); i++) {
                builder.append(definitions.get(i));
                if (i < definitions.size() - 1) {
                    builder.append(",");
                }
                builder.append("\n");
            }
            builder.append(");");
            // 表注释
            String tableComment = this.selectTableComment(database, schema, tableName);
            if (StringUtil.isNotBlank(tableComment)) {
                builder.append("\n\nCOMMENT ON TABLE ").append(fullName)
                        .append(" IS ").append(this.quoteLiteral(tableComment)).append(";");
            }
            for (String comment : comments) {
                builder.append("\n").append(comment);
            }
            // 索引定义
            List<OpenGaussIndex> indexes = this.selectIndexes(this.indexesParam(database, schema, tableName));
            if (indexes != null) {
                for (OpenGaussIndex index : indexes) {
                    if (index == null || CollectionUtil.isEmpty(index.getColumns())) {
                        continue;
                    }
                    builder.append("\n\nCREATE ");
                    if (index.isUnique()) {
                        builder.append("UNIQUE ");
                    }
                    builder.append("INDEX ").append(DBUtil.wrap(index.getName(), this.getDialect()))
                            .append(" ON ").append(fullName);
                    if (StringUtil.isNotBlank(index.getMethod())) {
                        builder.append(" USING ").append(index.getMethod());
                    }
                    builder.append(" (");
                    for (DBIndexColumn column : index.getColumns()) {
                        builder.append(DBUtil.wrap(column.getColumnName(), this.getDialect())).append(",");
                    }
                    StringUtil.deleteLast(builder, ",");
                    builder.append(");");
                }
            }
            return builder.toString();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 查询表注释
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 表注释
     * @throws Exception 异常
     */
    private String selectTableComment(String schema, String tableName) throws Exception {
        return this.selectTableComment(null, schema, tableName);
    }

    /**
     * 查询表注释
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @param database  库名称
     * @return 表注释
     * @throws Exception 异常
     */
    private String selectTableComment(String database, String schema, String tableName) throws Exception {
        Connection connection = this.connection(database, null);
        String sql = """
                SELECT
                    PG_CATALOG.OBJ_DESCRIPTION(C.OID, 'pg_class') AS "TABLE_COMMENT"
                FROM
                    PG_CATALOG.PG_CLASS C
                JOIN
                    PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                WHERE
                    N.NSPNAME = ?
                AND
                    C.RELNAME = ?
                """;
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setString(1, schema);
        statement.setString(2, tableName);
        ResultSet resultSet = statement.executeQuery();
        String comment = null;
        if (resultSet.next()) {
            comment = resultSet.getString("TABLE_COMMENT");
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return comment;
    }

    /**
     * 转换SQL字符串字面量
     *
     * @param value 值
     * @return 结果
     */
    private String quoteLiteral(String value) {
        return "'" + value.replace("'", "''") + "'";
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
        int size = 0;
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELKIND IN ('r', 'p')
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
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return size;
    }

    // ===== 视图 =====

//    /**
//     * 查询视图信息(简要信息)
//     *
//     * @param database 数据库名称
//     * @param schema   模式名称
//     * @param viewName 视图名称
//     * @return 视图对象
//     */
//    public OpenGaussView selectViewSimple(String database, String schema, String viewName) {
//        DBViewSelectParam param = new DBViewSelectParam(database, schema, viewName);
//        param.setFull(false);
//        param.setDbName(database);
//        param.setSchema(schema);
//        param.setViewName(viewName);
//        return this.selectView(param);
//    }

    @Override
    public OpenGaussView selectView(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String database = entry.getDbName();
            String viewName = entry.getViewName();
        try {
            String sql;
            sql = """
                    SELECT
                        C.RELNAME AS "VIEW_NAME",
                        CASE WHEN V.IS_UPDATABLE = 'YES' THEN 'N' ELSE 'Y' END AS "READ_ONLY",
                        PG_CATALOG.PG_GET_VIEWDEF(C.OID, TRUE) AS "DEFINITION",
                        (SELECT OPTION_VALUE FROM PG_CATALOG.PG_OPTIONS_TO_TABLE(C.RELOPTIONS) WHERE OPTION_NAME = 'security_invoker') AS "SECURITY_INVOKER",
                        PG_CATALOG.OBJ_DESCRIPTION(C.OID, 'pg_class') AS "TABLE_COMMENT"
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        INFORMATION_SCHEMA.VIEWS V ON V.TABLE_SCHEMA = N.NSPNAME AND V.TABLE_NAME = C.RELNAME
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        C.RELKIND = 'v'
                    """;
            this.printSql(sql);
            Connection connection = this.connection(database, null);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            OpenGaussView view = new OpenGaussView();
            while (resultSet.next()) {
                String name = resultSet.getString("VIEW_NAME");
                String readOnly = resultSet.getString("READ_ONLY");
                String definition = resultSet.getString("DEFINITION");
                String securityInvoker = resultSet.getString("SECURITY_INVOKER");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (readOnly == null) {
                    readOnly = ShellOpenGaussHelper.getViewReadOnly(connection, schema, viewName);
                }
                if (readOnly == null) {
                    // OpenGauss视图默认不可更新
                    readOnly = "Y";
                }
                view.setName(name);
                view.setSchema(schema);
                view.setDbName(database);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
                if (StringUtil.isBlank(securityInvoker)) {
                    view.setSecurityType("");
                } else {
                    view.setSecurityType(StringUtil.equalsIgnoreCase(securityInvoker, "true") ? "INVOKER" : "DEFINER");
                }
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 视图不存在时返回 null，避免上层把空对象当成已存在
            if (StringUtil.isBlank(view.getName())) {
                return null;
            }
            // 完整信息才生成建视图语句
            if (entry.isFull()) {
                view.setCreateDefinition(this.showCreateView(this.view(database, schema, view.getName())));
            }
            return view;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

//    /**
//     * 查询视图列表(简要信息)
//     *
//     * @param database 库名称
//     * @param schema   模式名称
//     * @return 视图列表
//     */
//    public List<OpenGaussView> selectViewsSimple(String database, String schema) {
//        DBViewSelectParam param = new DBViewSelectParam(database, schema, null);
//        param.setFull(false);
//        param.setDbName(database);
//        param.setSchema(schema);
//        return this.selectViews(param);
//    }

    @Override
    public List<OpenGaussView> selectViews(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String database = entry.getDbName();
            String viewName = entry.getViewName();
        try {
            List<OpenGaussView> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        C.RELNAME AS "VIEW_NAME",
                        CASE WHEN V.IS_UPDATABLE = 'YES' THEN 'N' ELSE 'Y' END AS "READ_ONLY",
                        PG_CATALOG.PG_GET_VIEWDEF(C.OID, TRUE) AS "DEFINITION",
                        (SELECT OPTION_VALUE FROM PG_CATALOG.PG_OPTIONS_TO_TABLE(C.RELOPTIONS) WHERE OPTION_NAME = 'security_invoker') AS "SECURITY_INVOKER",
                        PG_CATALOG.OBJ_DESCRIPTION(C.OID, 'pg_class') AS "TABLE_COMMENT"
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        INFORMATION_SCHEMA.VIEWS V ON V.TABLE_SCHEMA = N.NSPNAME AND V.TABLE_NAME = C.RELNAME
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELKIND = 'v'
                    """);
            // 视图名按参数可选收窄
            if (StringUtil.isNotBlank(viewName)) {
                sql.append(" AND C.RELNAME = ?");
            }
            sql.append(" ORDER BY C.RELNAME");
            this.printSql(sql.toString());
            Connection connection = this.connection(database, null);
            PreparedStatement statement = connection.prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(viewName)) {
                statement.setString(2, viewName);
            }
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                OpenGaussView view = new OpenGaussView();
                String name = resultSet.getString("VIEW_NAME");
                String readOnly = resultSet.getString("READ_ONLY");
                String definition = resultSet.getString("DEFINITION");
                String securityInvoker = resultSet.getString("SECURITY_INVOKER");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (readOnly == null) {
                    readOnly = ShellOpenGaussHelper.getViewReadOnly(connection, schema, name);
                }
                if (readOnly == null) {
                    // OpenGauss视图默认不可更新
                    readOnly = "Y";
                }
                view.setSchema(schema);
                view.setDbName(database);
                view.setName(name);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
                if (StringUtil.isBlank(securityInvoker)) {
                    view.setSecurityType("");
                } else {
                    view.setSecurityType(StringUtil.equalsIgnoreCase(securityInvoker, "true") ? "INVOKER" : "DEFINER");
                }
                list.add(view);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 完整信息才生成建视图语句
            if (entry.isFull()) {
                for (OpenGaussView view : list) {
                    try {
                        view.setCreateDefinition(this.showCreateView(this.view(database, schema, view.getName())));
                    } catch (Exception ex) {
                        JulLog.warn("showCreateView error, view: {}", view.getName(), ex);
                    }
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
    public List<OpenGaussColumn> viewColumns(DBColumnSelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String viewName = param.getTableName();
        try {
            DBColumns<OpenGaussColumn> columns = new DBColumns<>();
            String sql = """
                    SELECT
                        A.ATTNAME AS "Field",
                        PG_CATALOG.FORMAT_TYPE(A.ATTTYPID, A.ATTTYPMOD) AS "Type",
                        PG_CATALOG.COL_DESCRIPTION(A.ATTRELID, A.ATTNUM) AS "Comment",
                        A.ATTNUM AS "POSITION",
                        PG_CATALOG.PG_GET_EXPR(AD.ADBIN, AD.ADRELID) AS "Default",
                        A.ATTNOTNULL AS "NotNull",
                        CASE WHEN EXISTS (
                            SELECT 1
                            FROM PG_CATALOG.PG_INDEX I
                            WHERE I.INDRELID = A.ATTRELID
                            AND I.INDISPRIMARY
                            AND A.ATTNUM = ANY(CAST(I.INDKEY AS SMALLINT ARRAY))
                        ) THEN 'PRI' ELSE '' END AS "Key",
                        IC.IS_IDENTITY AS "IDENTITY",
                        IC.IS_GENERATED AS "GENERATED"
                    FROM
                        PG_CATALOG.PG_ATTRIBUTE A
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_ATTRDEF AD ON AD.ADRELID = A.ATTRELID AND AD.ADNUM = A.ATTNUM
                    LEFT JOIN
                        INFORMATION_SCHEMA.COLUMNS IC ON IC.TABLE_SCHEMA = N.NSPNAME AND IC.TABLE_NAME = C.RELNAME AND IC.COLUMN_NAME = A.ATTNAME
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        A.ATTNUM > 0
                    AND
                        NOT A.ATTISDROPPED
                    ORDER BY
                        A.ATTNUM
                    """;
            Connection connection = this.connection(database, null);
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
                boolean notNull = resultSet.getBoolean("NotNull");
                String comment = resultSet.getString("Comment");
                String identity = resultSet.getString("IDENTITY");
                String generated = resultSet.getString("GENERATED");
                boolean identityColumn = "YES".equalsIgnoreCase(identity);
                boolean generatedColumn = "ALWAYS".equalsIgnoreCase(generated);
                boolean nextValDefault = this.isNextValDefault(def == null ? null : def.toString());
                boolean autoIncrement = identityColumn || nextValDefault;
                String serialType = !identityColumn && nextValDefault
                        ? ShellOpenGaussColumnUtil.serialTypeFor(type)
                        : null;
                OpenGaussColumn column = new OpenGaussColumn();
                column.parseKey(key);
                column.setName(field);
                this.parseColumnType(column, type);
                column.setSchema(schema);
                column.setDbName(database);
                column.setComment(comment);
                column.setDefaultValue(def);
                column.setPosition(position);
                column.setTableName(viewName);
                column.setNullable(!notNull);
                column.setAutoIncrement(autoIncrement);
                column.setGenerated(generatedColumn);
                if (serialType != null) {
                    column.setAutoIncrementType(serialType);
                }
                columns.add(column);
            }
            IOUtil.close(resultSet);
            this.initViewGeneratedColumns(connection, schema, viewName, columns);
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, viewName, columns, true);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<OpenGaussRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        try {
            String database = param.getDbName();
            String schema = param.getSchema();
            String viewName = param.getTableName();
            Long start = param.getStart();
            Long limit = param.getLimit();
            List<? extends DBRecordFilter> filters = param.getFilters();
            List<? extends DBColumn> columns = param.getColumns();
            Connection connection = this.connection(database, null);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, viewName, this.getDialect()));
            String filterCondition = DBUtil.buildCondition(filters);
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            if (start != null && limit != null) {
                builder.append(" LIMIT ").append(limit).append(" OFFSET ").append(start);
            }
            String sql = builder.toString();
            this.printSql(sql);
            List<OpenGaussRecord> records = new ArrayList<>();
            boolean updatable = ShellOpenGaussHelper.isViewUpdatable(connection, schema, viewName);
            DBColumns<OpenGaussColumn> recordColumns = CollectionUtil.isEmpty(columns)
                    ? new DBColumns<>(this.viewColumns(new DBColumnSelectParam(database, schema, viewName)))
                    : DBColumns.of(columns);
            for (OpenGaussColumn column : recordColumns) {
                column.setTableName(viewName);
            }
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                DBUtil.printMetaData(resultSet);
                while (resultSet.next()) {
                    OpenGaussRecord record = new OpenGaussRecord(recordColumns, !updatable);
                    for (OpenGaussColumn column : recordColumns) {
                        Object data = resultSet.getObject(column.getName());
                        data = ShellOpenGaussDataUtil.valueStandardization(data);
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

    @Override
    public boolean existView(DBView object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String viewName = object.getName();
        boolean result;
        try {
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        C.RELKIND = 'v'
                    """;
            PreparedStatement statement = this.connection(database, null).prepareStatement(sql);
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

    @Override
    public void createView(DBViewCreateParam<?> param) {
        String database = param.getDbName();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            List<String> sqlList = DBViewCreateSqlGenerator.generateSql(param, OpenGaussViewCreateSqlGenerator.class);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            connection = this.connection(database, null);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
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
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        String database = param.getDbName();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            List<String> sqlList = DBViewAlertSqlGenerator.generateSql(param, OpenGaussViewAlertSqlGenerator.class);
            // 无变化
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            connection = this.connection(database, null);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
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
    }

    @Override
    public void renameView(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldViewName = entry.getName();
        String newViewName = entry.getNewName();
        try {
            String sql = "ALTER VIEW " + DBUtil.wrap(schema, oldViewName, this.getDialect())
                    + " RENAME TO " + DBUtil.wrap(newViewName, this.getDialect());
            Connection connection = this.connection(database, null);
            Statement statement = connection.createStatement();
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        String sql = this.showCreateView(this.view(database, schema, viewName));
        try {
            sql = sql.replace("VIEW " + DBUtil.wrap(viewName, this.getDialect()), "VIEW " + DBUtil.wrap(newViewName, this.getDialect()));
            sql = sql.replace("VIEW " + DBUtil.wrap(schema, viewName, this.getDialect()), "VIEW " + DBUtil.wrap(schema, newViewName, this.getDialect()));
            this.printSql(sql);
            Connection connection = this.connection(database, null);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropView(DBView p) {
        OpenGaussView view = (OpenGaussView) p;
        if (view == null || StringUtil.isBlank(view.getSchema()) || StringUtil.isBlank(view.getName())) {
            return;
        }
        String database = view.getDbName();
        try {
            String sql = "DROP VIEW IF EXISTS " + DBUtil.wrap(view.getSchema(), view.getName(), this.getDialect()) + " CASCADE";
            Statement statement = this.connection(database, null).createStatement();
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
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        PG_CATALOG.PG_GET_VIEWDEF(C.OID, TRUE) AS "DEFINITION",
                        V.CHECK_OPTION AS "CHECK_OPTION",
                        (SELECT OPTION_VALUE FROM PG_CATALOG.PG_OPTIONS_TO_TABLE(C.RELOPTIONS) WHERE OPTION_NAME = 'security_invoker') AS "SECURITY_INVOKER"
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        INFORMATION_SCHEMA.VIEWS V ON V.TABLE_SCHEMA = N.NSPNAME AND V.TABLE_NAME = C.RELNAME
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        C.RELKIND = 'v'
                    """;
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, schema);
            stmt.setString(2, viewName);
            ResultSet resultSet = stmt.executeQuery();
            String definition = null;
            String checkOption = null;
            String securityInvoker = null;
            if (resultSet.next()) {
                definition = resultSet.getString("DEFINITION");
                checkOption = resultSet.getString("CHECK_OPTION");
                securityInvoker = resultSet.getString("SECURITY_INVOKER");
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            if (StringUtil.isBlank(definition)) {
                return "";
            }
            StringBuilder builder = new StringBuilder("CREATE OR REPLACE VIEW ")
                    .append(DBUtil.wrap(schema, viewName, this.getDialect()));
            if (StringUtil.isNotBlank(securityInvoker)) {
                builder.append(" WITH (security_invoker = ").append(securityInvoker).append(")");
            }
            builder.append(" AS\n").append(definition);
            // CHECK OPTION
            if (StringUtil.isNotBlank(checkOption) && !StringUtil.equalsIgnoreCase(checkOption, "NONE")) {
                builder.append("\n WITH ").append(checkOption.toUpperCase(Locale.ROOT)).append(" CHECK OPTION");
            }
            return builder.toString();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 初始化视图生成列。
     * OpenGauss 视图列不会保留基表的 ATTGENERATED 标记，需要从视图列依赖中补充。
     *
     * @param connection 连接
     * @param schema     模式
     * @param viewName   视图名称
     * @param columns    视图字段列表
     * @throws SQLException 异常
     */
    private void initViewGeneratedColumns(Connection connection, String schema, String viewName,
                                          DBColumns<OpenGaussColumn> columns) throws SQLException {
        String sql = """
                SELECT DISTINCT
                    U.COLUMN_NAME AS "COLUMN_NAME"
                FROM
                    INFORMATION_SCHEMA.VIEW_COLUMN_USAGE U
                JOIN
                    INFORMATION_SCHEMA.COLUMNS IC ON IC.TABLE_SCHEMA = U.TABLE_SCHEMA AND IC.TABLE_NAME = U.TABLE_NAME AND IC.COLUMN_NAME = U.COLUMN_NAME
                WHERE
                    U.VIEW_SCHEMA = ?
                AND
                    U.VIEW_NAME = ?
                AND
                    IC.IS_GENERATED = 'ALWAYS'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    OpenGaussColumn column = columns.column(resultSet.getString("COLUMN_NAME"));
                    if (column != null) {
                        column.setGenerated(true);
                    }
                }
            }
        }
    }

    @Override
    public int viewSize(String database, String schema) {
        int size = 0;
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELKIND = 'v'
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
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return size;
    }

    // ===== 字段 =====

    //    public List<OpenGaussTable> selectTablesSimple(String schema) {
    //        try {
    //            List<OpenGaussTable> tables = new ArrayList<>();
    //            Connection connection = this.connection(null, schema);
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
    //                OpenGaussTable table = new OpenGaussTable();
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

    @Override
    public List<OpenGaussColumn> selectColumns(DBColumnSelectParam param) {
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String tableName = param.getTableName();
            DBColumns<OpenGaussColumn> columns = new DBColumns<>();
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
                        A.ATTNAME AS "Field",
                        PG_CATALOG.FORMAT_TYPE(A.ATTTYPID, A.ATTTYPMOD) AS "Type",
                        PG_CATALOG.COL_DESCRIPTION(A.ATTRELID, A.ATTNUM) AS "Comment",
                        A.ATTNUM AS "POSITION",
                        PG_CATALOG.PG_GET_EXPR(AD.ADBIN, AD.ADRELID) AS "Default",
                        A.ATTNOTNULL AS "NotNull",
                        CASE WHEN EXISTS (
                            SELECT 1
                            FROM PG_CATALOG.PG_INDEX I
                            WHERE I.INDRELID = A.ATTRELID
                            AND I.INDISPRIMARY
                            AND A.ATTNUM = ANY(CAST(I.INDKEY AS SMALLINT ARRAY))
                        ) THEN 'PRI' ELSE '' END AS "Key",
                        IC.IS_IDENTITY AS "IDENTITY",
                        IC.IDENTITY_GENERATION AS "IDENTITY_GENERATION",
                        IC.IS_GENERATED AS "GENERATED",
                        IC.GENERATION_EXPRESSION AS "GENERATION_EXPRESSION",
                        PG_CATALOG.PG_GET_SERIAL_SEQUENCE(
                            PG_CATALOG.QUOTE_IDENT(N.NSPNAME) || '.' || PG_CATALOG.QUOTE_IDENT(C.RELNAME),
                            A.ATTNAME
                        ) AS "SERIAL_SEQUENCE"
                    FROM
                        PG_CATALOG.PG_ATTRIBUTE A
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_ATTRDEF AD ON AD.ADRELID = A.ATTRELID AND AD.ADNUM = A.ATTNUM
                    LEFT JOIN
                        INFORMATION_SCHEMA.COLUMNS IC ON IC.TABLE_SCHEMA = N.NSPNAME AND IC.TABLE_NAME = C.RELNAME AND IC.COLUMN_NAME = A.ATTNAME
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        A.ATTNUM > 0
                    AND
                        NOT A.ATTISDROPPED
                    ORDER BY
                        A.ATTNUM
                    """;
            //            }
            Connection connection = this.connection(database, null);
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
                boolean notNull = resultSet.getBoolean("NotNull");
                String comment = resultSet.getString("Comment");
                String identity = resultSet.getString("IDENTITY");
                String identityGeneration = resultSet.getString("IDENTITY_GENERATION");
                String generated = resultSet.getString("GENERATED");
                String generationExpression = resultSet.getString("GENERATION_EXPRESSION");
                String serialSequence = resultSet.getString("SERIAL_SEQUENCE");
                // OpenGauss 5.x 不提供 pg_attribute.attgenerated/attidentity，统一从 information_schema.columns 读取
                boolean generatedColumn = "ALWAYS".equalsIgnoreCase(generated);
                String generatedExpression = generatedColumn && StringUtil.isNotBlank(generationExpression)
                        ? generationExpression : (generatedColumn && def != null ? def.toString() : null);
                boolean identityColumn = "YES".equalsIgnoreCase(identity);
                // 自动递增
                boolean nextValDefault = !generatedColumn && this.isNextValDefault(def == null ? null : def.toString());
                boolean autoIncrement = identityColumn || nextValDefault;
                String serialType = !identityColumn && nextValDefault
                        && StringUtil.isNotBlank(serialSequence)
                        ? ShellOpenGaussColumnUtil.serialTypeFor(type)
                        : null;
                OpenGaussColumn column = new OpenGaussColumn();
                column.parseKey(key);
                column.setName(field);
                // 解析类型中的长度和小数位
                this.parseColumnType(column, type);
                column.setSchema(schema);
                column.setDbName(database);
                column.setComment(comment);
                // 生成列的默认值槽位存放的是生成表达式，不能当作 DEFAULT 输出
                column.setDefaultValue(generatedColumn ? null : def);
                column.setPosition(position);
                column.setTableName(tableName);
                column.setNullable(!notNull);
                column.setAutoIncrement(autoIncrement);
                column.setGenerated(generatedColumn);
                if (generatedColumn) {
                    column.setGeneratedExpression(generatedExpression);
                    column.setGeneratedStorage(OpenGaussColumn.STORAGE_STORED);
                    // 补齐虚拟列标记并清理与生成列互斥的属性
                    column.normalizeGeneratedAttributes();
                }
                if (StringUtil.equalsIgnoreCase(identityGeneration, "ALWAYS")) {
                    column.setAutoIncrementType("GENERATED ALWAYS");
                } else if (serialType != null) {
                    column.setAutoIncrementType(serialType);
                } else if (identityColumn || autoIncrement) {
                    column.setAutoIncrementType("GENERATED BY DEFAULT");
                }
                columns.add(column);
            }
            IOUtil.close(resultSet);
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, tableName, columns, false);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 解析字段类型，提取类型名称、长度和小数位
     *
     * @param column     字段
     * @param columnType 完整类型，如character varying(255)、numeric(10,2)
     */
    private void parseColumnType(OpenGaussColumn column, String columnType) {
        if (StringUtil.isBlank(columnType)) {
            column.setSize(null);
            column.setDigits(null);
            return;
        }
        String type = columnType.trim();
        Integer size = null;
        Integer digits = null;
        // 只匹配由数字组成的类型修饰符，避免误解析geometry(Point,4326)等类型
        Matcher matcher = Pattern.compile("\\((\\d+)(?:\\s*,\\s*(\\d+))?\\)").matcher(type);
        if (matcher.find()) {
            String typeName = (type.substring(0, matcher.start()) + type.substring(matcher.end()))
                    .replaceAll("\\s+", " ")
                    .trim();
            // timestamp/time 的精度修饰符位于 WITH/WITHOUT TIME ZONE 之前，不能作为长度拼接
            if (StringUtil.containsIgnoreCase(typeName, "TIME ZONE")) {
                column.setType(type.replaceAll("\\s+", " ").trim());
                column.setSize(null);
                column.setDigits(null);
                return;
            }
            column.setType(typeName);
            size = Integer.parseInt(matcher.group(1));
            if (matcher.group(2) != null) {
                digits = Integer.parseInt(matcher.group(2));
            }
        } else {
            column.setType(type);
        }
        // 始终初始化长度/小数位的原始值，便于后续变更检测
        column.setSize(size);
        column.setDigits(digits);
    }

    /**
     * 默认值是否nextval序列
     *
     * @param defaultValue 默认值
     * @return 结果
     */
    private boolean isNextValDefault(String defaultValue) {
        return StringUtil.startWithIgnoreCase(defaultValue == null ? null : defaultValue.trim(), "nextval(");
    }

    /**
     * 解析生成列的存储方式。
     * <p>
     * openGauss 5.x 仅支持 STORED 生成列，保留 VIRTUAL 兼容判断。
     *
     * @param generated 元数据中的生成列标记
     * @return 存储方式
     */
    private String generatedStorage(String generated) {
        return StringUtil.equalsIgnoreCase(generated, "v")
                ? OpenGaussColumn.STORAGE_VIRTUAL
                : OpenGaussColumn.STORAGE_STORED;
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
    private void initAutoIncrement(Connection connection, String schema, String name, DBColumns<OpenGaussColumn> columns, boolean isView) throws SQLException {
        if (isView) {
            this.initViewAutoIncrement(connection, schema, name, columns);
            return;
        }
        String sql = """
                SELECT
                    A.ATTNAME AS "COLUMN_NAME",
                    IC.IS_IDENTITY AS "IDENTITY",
                    IC.IDENTITY_GENERATION AS "IDENTITY_GENERATION",
                    PG_CATALOG.PG_GET_EXPR(AD.ADBIN, AD.ADRELID) AS "DEFAULT_VALUE",
                    PG_CATALOG.PG_GET_SERIAL_SEQUENCE(
                        PG_CATALOG.QUOTE_IDENT(N.NSPNAME) || '.' || PG_CATALOG.QUOTE_IDENT(C.RELNAME),
                        A.ATTNAME
                    ) AS "SERIAL_SEQUENCE"
                FROM
                    PG_CATALOG.PG_ATTRIBUTE A
                JOIN
                    PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                JOIN
                    PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                LEFT JOIN
                    PG_CATALOG.PG_ATTRDEF AD ON AD.ADRELID = A.ATTRELID AND AD.ADNUM = A.ATTNUM
                LEFT JOIN
                    INFORMATION_SCHEMA.COLUMNS IC ON IC.TABLE_SCHEMA = N.NSPNAME AND IC.TABLE_NAME = C.RELNAME AND IC.COLUMN_NAME = A.ATTNAME
                WHERE
                    N.NSPNAME = ?
                AND
                    C.RELNAME = ?
                AND
                    A.ATTNUM > 0
                AND
                    NOT A.ATTISDROPPED
                """;
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setString(1, schema);
        statement.setString(2, name);
        ResultSet resultSet = statement.executeQuery();
        DBUtil.printMetaData(resultSet);
        while (resultSet.next()) {
            String columnName = resultSet.getString("COLUMN_NAME");
            String identity = resultSet.getString("IDENTITY");
            String identityGeneration = resultSet.getString("IDENTITY_GENERATION");
            String defaultValue = resultSet.getString("DEFAULT_VALUE");
            String serialSequence = resultSet.getString("SERIAL_SEQUENCE");
            boolean identityColumn = "YES".equalsIgnoreCase(identity);
            boolean autoIncrement = identityColumn
                    || this.isNextValDefault(defaultValue)
                    || StringUtil.isNotBlank(serialSequence);
            OpenGaussColumn column = columns.column(columnName);
            if (column != null && autoIncrement) {
                column.setAutoIncrement(true);
                if (!isView && StringUtil.isBlank(column.getAutoIncrementType())) {
                    if (StringUtil.equalsIgnoreCase(identityGeneration, "ALWAYS")) {
                        column.setAutoIncrementType("GENERATED ALWAYS");
                    } else if (StringUtil.isBlank(identity) && StringUtil.isNotBlank(serialSequence)) {
                        String serialType = ShellOpenGaussColumnUtil.serialTypeFor(column.getType());
                        column.setAutoIncrementType(serialType == null ? "GENERATED BY DEFAULT" : serialType);
                    } else {
                        column.setAutoIncrementType("GENERATED BY DEFAULT");
                    }
                }
            }
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
    }

    /**
     * 初始化视图自动递增字段
     * 视图自身不保留基表IDENTITY信息，需要从视图依赖的基表列中查找
     *
     * @param connection 连接
     * @param schema     模式
     * @param viewName   视图名称
     * @param columns    视图字段列表
     * @throws SQLException 异常
     */
    private void initViewAutoIncrement(Connection connection, String schema, String viewName, DBColumns<OpenGaussColumn> columns) throws SQLException {
        String sql = """
                SELECT DISTINCT
                    U.COLUMN_NAME AS "COLUMN_NAME"
                FROM
                    INFORMATION_SCHEMA.VIEW_COLUMN_USAGE U
                JOIN
                    PG_CATALOG.PG_CLASS C ON C.RELNAME = U.TABLE_NAME
                JOIN
                    PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE AND N.NSPNAME = U.TABLE_SCHEMA
                JOIN
                    PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = C.OID AND A.ATTNAME = U.COLUMN_NAME
                LEFT JOIN
                    PG_CATALOG.PG_ATTRDEF AD ON AD.ADRELID = A.ATTRELID AND AD.ADNUM = A.ATTNUM
                LEFT JOIN
                    INFORMATION_SCHEMA.COLUMNS IC ON IC.TABLE_SCHEMA = U.TABLE_SCHEMA AND IC.TABLE_NAME = U.TABLE_NAME AND IC.COLUMN_NAME = U.COLUMN_NAME
                WHERE
                    U.VIEW_SCHEMA = ?
                AND
                    U.VIEW_NAME = ?
                AND
                    (
                        IC.IS_IDENTITY = 'YES'
                        OR
                        PG_CATALOG.PG_GET_EXPR(AD.ADBIN, AD.ADRELID) LIKE 'nextval(%'
                    )
                """;
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setString(1, schema);
        statement.setString(2, viewName);
        ResultSet resultSet = statement.executeQuery();
        while (resultSet.next()) {
            OpenGaussColumn column = columns.column(resultSet.getString("COLUMN_NAME"));
            if (column != null) {
                column.setAutoIncrement(true);
            }
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
    }

    // ===== 约束与键 =====

    //    /**
    //     * 查询检查约束列表
    //     *
    //     * @param schema    模式名称
    //     * @param tableName 表名称
    //     * @return 检查约束列表
    //     */
    //    public List<OpenGaussCheck> selectChecks(String schema, String tableName) {
    //        return this.selectChecks(null, schema, tableName);
    //    }

    @Override
    public List<OpenGaussCheck> selectChecks(DBCheckSelectParam param) {
        if (!this.isSupportCheckFeature()) {
            return List.of();
        }
        try {
            String tableName = param.getTableName();
            String checkName = param.getCheckName();
            // 库 + 模式是必备条件；表名与检查名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        CON.CONNAME AS "NAME",
                        C.RELNAME AS "TABLE_NAME",
                        PG_CATALOG.PG_GET_CONSTRAINTDEF(CON.OID, TRUE) AS "CLAUSE"
                    FROM
                        PG_CATALOG.PG_CONSTRAINT CON
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        CON.CONTYPE = 'c'
                    AND
                        CON.CONISLOCAL
                    AND
                        N.NSPNAME = ?
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND C.RELNAME = ?");
            }
            if (StringUtil.isNotBlank(checkName)) {
                sql.append(" AND CON.CONNAME = ?");
            }
            sql.append(" ORDER BY CON.CONNAME");
            this.printSql(sql.toString());

            String scope = this.scopeOf(param);
            PreparedStatement statement = this.connection(param).prepareStatement(sql.toString());
            int index = 1;
            statement.setString(index++, scope);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(index++, tableName);
            }
            if (StringUtil.isNotBlank(checkName)) {
                statement.setString(index, checkName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            List<OpenGaussCheck> checks = new ArrayList<>();
            while (resultSet.next()) {
                OpenGaussCheck check = new OpenGaussCheck();
                String name = resultSet.getString("NAME");
                String clause = resultSet.getString("CLAUSE");
                // 去掉pg_get_constraintdef返回的CHECK包装
                if (StringUtil.startWithIgnoreCase(clause, "CHECK ")) {
                    clause = clause.substring("CHECK ".length()).trim();
                }
                if (StringUtil.endsWithIgnoreCase(clause, " NOT VALID")) {
                    clause = clause.substring(0, clause.length() - " NOT VALID".length()).trim();
                }
                check.setName(name);
                check.setClause(clause);
                check.setSchema(scope);
                check.setDbName(param.getDbName());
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
    //     * 查询有外键的表
    //     *
    //     * @param schema 模式
    //     * @return 结果
    //     */
    //    public List<String> selectForeignKeyTables(String schema) {
    //        return this.selectForeignKeyTables(null, schema);
    //    }

    @Override
    public List<String> selectForeignKeyTables(String database, String schema) {
        try {
            String sql = """
                    SELECT DISTINCT
                        TC.RELNAME AS "FKTABLE_NAME"
                    FROM
                        PG_CATALOG.PG_CONSTRAINT CON
                    JOIN
                        PG_CATALOG.PG_CLASS TC ON TC.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = TC.RELNAMESPACE
                    WHERE
                        CON.CONTYPE = 'f'
                    AND
                        N.NSPNAME = ?
                    ORDER BY
                        TC.RELNAME
                    """;
            this.printSql(sql);
            PreparedStatement statement = this.connection(database, null).prepareStatement(sql);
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
    public List<OpenGaussForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String tableName = param.getTableName();
        try {
            // 模式为必备条件；表名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        CON.CONNAME AS "FK_NAME",
                        TC.RELNAME AS "TABLE_NAME",
                        RT.RELNAME AS "PKTABLE_NAME",
                        RN.NSPNAME AS "PKTABLE_CAT",
                        A.ATTNAME AS "FKCOLUMN_NAME",
                        RA.ATTNAME AS "PKCOLUMN_NAME",
                        CON.CONFDELTYPE AS "DELETE_RULE",
                        CON.CONFUPDTYPE AS "UPDATE_RULE"
                    FROM
                        (
                            SELECT
                                C.*,
                                GENERATE_SERIES(1, ARRAY_LENGTH(C.CONKEY, 1)) AS "ORD"
                            FROM
                                PG_CATALOG.PG_CONSTRAINT C
                            WHERE
                                C.CONTYPE = 'f'
                        ) CON
                    JOIN
                        PG_CATALOG.PG_CLASS TC ON TC.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE TN ON TN.OID = TC.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_CLASS RT ON RT.OID = CON.CONFRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE RN ON RN.OID = RT.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = CON.CONRELID AND A.ATTNUM = CON.CONKEY[CON."ORD"]::SMALLINT
                    JOIN
                        PG_CATALOG.PG_ATTRIBUTE RA ON RA.ATTRELID = CON.CONFRELID AND RA.ATTNUM = CON.CONFKEY[CON."ORD"]::SMALLINT
                    WHERE
                        TN.NSPNAME = ?
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND TC.RELNAME = ?");
            }
            sql.append(" ORDER BY CON.CONNAME, CON.\"ORD\"");
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(2, tableName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, OpenGaussForeignKey> foreignKeyMap = new LinkedHashMap<>();
            while (resultSet.next()) {
                String fkName = resultSet.getString("FK_NAME");
                String fkTableName = resultSet.getString("TABLE_NAME");
                String fkColumnName = resultSet.getString("FKCOLUMN_NAME");
                String pkColumnName = resultSet.getString("PKCOLUMN_NAME");
                // 约束名在同一模式的不同表之间可以重复，需要带上表名作为键
                String mapKey = fkTableName + "." + fkName;
                OpenGaussForeignKey foreignKey = foreignKeyMap.get(mapKey);
                if (foreignKey == null) {
                    String pkTableName = resultSet.getString("PKTABLE_NAME");
                    String pkTableCat = resultSet.getString("PKTABLE_CAT");
                    String updateRule = this.foreignKeyPolicy(resultSet.getString("UPDATE_RULE"));
                    String deleteRule = this.foreignKeyPolicy(resultSet.getString("DELETE_RULE"));
                    foreignKey = new OpenGaussForeignKey();
                    foreignKey.setName(fkName);
                    foreignKey.setTableName(fkTableName);
                    foreignKey.setUpdatePolicy(updateRule);
                    foreignKey.setDeletePolicy(deleteRule);
                    foreignKey.setReferencedTable(pkTableName);
                    foreignKey.setReferencedDatabase(pkTableCat);
                    foreignKeyMap.put(mapKey, foreignKey);
                }
                foreignKey.addColumn(fkColumnName);
                foreignKey.addReferencedColumn(pkColumnName);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return new ArrayList<>(foreignKeyMap.values());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 解析外键策略
     *
     * @param code 策略标识
     * @return 策略
     */
    private String foreignKeyPolicy(String code) {
        if (code == null) {
            return null;
        }
        return switch (code.toLowerCase(Locale.ROOT)) {
            case "a" -> "NO ACTION";
            case "r" -> "RESTRICT";
            case "c" -> "CASCADE";
            case "n" -> "SET NULL";
            case "d" -> "SET DEFAULT";
            default -> code.toUpperCase(Locale.ROOT);
        };
    }

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        CON.CONNAME AS "CONSTRAINT_NAME"
                    FROM
                        PG_CATALOG.PG_CONSTRAINT CON
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        CON.CONTYPE = 'p'
                    AND
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    """;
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 索引 =====

    @Override
    public List<OpenGaussIndex> selectIndexes(DBIndexSelectParam param) {
        String database = param.getDbName();
        String schema = param.getScope();
        String indexName = param.getIndexName();
        String tableNameFilter = param.getTableName();
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        TC.RELNAME AS "Table_name",
                        IC.RELNAME AS "Key_name",
                        A.ATTNAME AS "Column_name",
                        IX."ORD" AS "Seq_in_index",
                        CASE WHEN IX.INDISUNIQUE THEN 0 ELSE 1 END AS "Non_unique",
                        AM.AMNAME AS "Index_type",
                        PG_CATALOG.PG_GET_EXPR(IX.INDPRED, IX.INDRELID) AS "Where_clause"
                    FROM
                        (
                            SELECT
                                I.INDRELID,
                                I.INDEXRELID,
                                I.INDISUNIQUE,
                                I.INDISPRIMARY,
                                I.INDISVALID,
                                I.INDPRED,
                                I.INDKEY,
                                GENERATE_SERIES(1, ARRAY_LENGTH(STRING_TO_ARRAY(I.INDKEY::TEXT, ' '), 1)) AS "ORD"
                            FROM
                                PG_CATALOG.PG_INDEX I
                        ) IX
                    JOIN
                        PG_CATALOG.PG_CLASS TC ON TC.OID = IX.INDRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = TC.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_CLASS IC ON IC.OID = IX.INDEXRELID
                    JOIN
                        PG_CATALOG.PG_AM AM ON AM.OID = IC.RELAM
                    LEFT JOIN
                        PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = IX.INDRELID
                        AND A.ATTNUM = (STRING_TO_ARRAY(IX.INDKEY::TEXT, ' '))[IX."ORD"]::SMALLINT
                    WHERE
                        N.NSPNAME = ?
                    """;
            // 表名与索引名均为可选条件，按 AND 组合
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql += " AND TC.RELNAME = ?";
            }
            if (StringUtil.isNotBlank(indexName)) {
                sql += " AND IC.RELNAME = ?";
            } else {
                sql += """
                         AND NOT IX.INDISPRIMARY
                         AND IX.INDISVALID
                         AND NOT EXISTS (
                             SELECT 1
                             FROM PG_CATALOG.PG_CONSTRAINT CON
                             WHERE CON.CONINDID = IX.INDEXRELID
                             AND CON.CONRELID = IX.INDRELID
                             AND CON.CONTYPE IN ('p', 'u', 'x')
                         )
                        """;
            }
            sql += " ORDER BY TC.RELNAME, IC.RELNAME, IX.\"ORD\"";
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            int paramIndex = 2;
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(paramIndex++, tableNameFilter);
            }
            if (StringUtil.isNotBlank(indexName)) {
                statement.setString(paramIndex, indexName);
            }
            ResultSet resultSet = statement.executeQuery();
            Map<String, OpenGaussIndex> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String tableName = resultSet.getString("Table_name");
                String keyName = resultSet.getString("Key_name");
                String columnName = resultSet.getString("Column_name");
                String mapKey = tableName + "." + keyName;
                OpenGaussIndex index = indexMap.get(mapKey);
                if (index == null) {
                    int noneUnique = resultSet.getInt("Non_unique");
                    int seqInIndex = resultSet.getInt("Seq_in_index");
                    String indexType = resultSet.getString("Index_type");
                    index = new OpenGaussIndex();
                    index.setName(keyName);
                    index.setTableName(tableName);
                    index.setSeqIndex(seqInIndex);
                    index.setType(noneUnique == 0 ? "UNIQUE" : "NORMAL");
                    index.setMethod(indexType == null ? null : indexType.toUpperCase(Locale.ROOT));
                    index.setWhere(resultSet.getString("Where_clause"));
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

    @Override
    public String selectIndexDefinition(DBIndex object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String indexName = object.getName();
        try {
            String sql = """
                    SELECT
                        PG_CATALOG.PG_GET_INDEXDEF(C.OID)
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        C.RELKIND = 'i'
                    """;
            this.printSql(sql);
            Connection connection = this.connection(database, null);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, indexName);
            ResultSet resultSet = statement.executeQuery();
            String definition = null;
            if (resultSet.next()) {
                definition = resultSet.getString(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return ShellIndexHelper.stripTerminator(definition);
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
        //            connection = this.connection(database, null);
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
        DBClient.super.executeIndexSql(database, null, list);
    }

    // ===== 触发器 =====

    //    /**
    //     * 查询触发器列表
    //     *
    //     * @param database  数据库
    //     * @param schema    模式
    //     * @param tableName 表
    //     * @return 触发器列表
    //     */
    //    public List<OpenGaussTrigger> selectTriggers(String database, String schema, String tableName) {
    //        DBTriggerSelectParam param = new DBTriggerSelectParam(database, schema, null);
    //        param.setFull(true);
    //        param.setDbName(database);
    //        param.setSchema(schema);
    //        param.setTableName(tableName);
    //        return this.selectTriggers(param);
    //    }

    //    /**
    //     * 查询触发器列表
    //     *
    //     * @param param 参数
    //     * @return 触发器列表
    //     */
    //    public List<OpenGaussTrigger> selectTriggers(DBTriggerSelectParam param) {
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
    //            PreparedStatement statement = this.connection(null, schema).prepareStatement(sql);
    //            statement.setString(1, schema);
    //            ResultSet resultSet = statement.executeQuery();
    //            List<OpenGaussTrigger> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                OpenGaussTrigger trigger = new OpenGaussTrigger();
    //                String name = resultSet.getString("TRIGGER_NAME");
    //                String type = resultSet.getString("TRIGGER_TYPE");
    //                String createDefinition = resultSet.getString("DLL");
    //                String definition = resultSet.getString("ACTION_STATEMENT");
    //                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
    //                String manipulation = resultSet.getString("EVENT_MANIPULATION");
    //                trigger.setName(name);
    //                trigger.setTableName(tableName);
    //                trigger.setCreateDefinition(createDefinition);
    //                trigger.setDefinition(ShellOpenGaussHelper.fixTiggerDefinition(definition));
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

    @Override
    public DBObjects<OpenGaussTrigger> selectTriggers(DBTriggerSelectParam param) {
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
            String database = param.getDbName();
            PreparedStatement statement;
            Connection connection = this.connection(database, null);
            // 模式为必备条件；表名、触发器名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        T.TGNAME AS "TRIGGER_NAME",
                        T.TGTYPE AS "TRIGGER_TYPE",
                        T.TGENABLED AS "TRIGGER_ENABLED",
                        C.RELNAME AS "EVENT_OBJECT_TABLE",
                        (PG_CATALOG.PG_GET_FUNCTIONDEF(T.TGFOID)).definition AS "FUNCTION_DEFINITION",
                        PG_CATALOG.PG_GET_TRIGGERDEF(T.OID, TRUE) AS "DLL"
                    FROM
                        PG_CATALOG.PG_TRIGGER T
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = T.TGRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        NOT T.TGISINTERNAL
                    """);
            if (StringUtil.isNotBlank(param.getTableName())) {
                sql.append(" AND C.RELNAME = ?");
            }
            if (StringUtil.isNotBlank(param.getTriggerName())) {
                sql.append(" AND T.TGNAME = ?");
            }
            sql.append(" ORDER BY T.TGNAME");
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
            DBObjects<OpenGaussTrigger> list = new DBObjects<>();
            while (resultSet.next()) {
                OpenGaussTrigger trigger = new OpenGaussTrigger();
                String name = resultSet.getString("TRIGGER_NAME");
                int type = resultSet.getInt("TRIGGER_TYPE");
                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
                String functionDefinition = resultSet.getString("FUNCTION_DEFINITION");
                String createDefinition = resultSet.getString("DLL");
                String triggerEnabled = resultSet.getString("TRIGGER_ENABLED");
                trigger.setName(name);
                trigger.setSchema(schema);
                trigger.setDbName(database);
                trigger.setTableName(tableName);
                // OpenGauss tgenabled = 'D' 表示禁用，其余（O/R/A）均为启用
                trigger.initEnabled(triggerEnabled == null || !"D".equalsIgnoreCase(triggerEnabled.trim()));
                trigger.setCreateDefinition(createDefinition);
                trigger.setFunctionDefinition(functionDefinition);
                String policy = this.triggerTiming(type) + " " + this.triggerManipulation(type);
                trigger.setPolicy(policy);
                trigger.setDefinition(ShellOpenGaussHelper.normalizeTriggerBody(
                        ShellOpenGaussHelper.fixTiggerDefinition(ShellOpenGaussHelper.parseFunctionBody(functionDefinition)),
                        policy));
                list.add(trigger);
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

    /**
     * 解析触发器执行时机
     *
     * @param tgtype 触发器类型标识
     * @return 执行时机
     */
    private String triggerTiming(int tgtype) {
        // 2: BEFORE，64: INSTEAD OF
        if ((tgtype & 2) != 0) {
            return "BEFORE";
        }
        if ((tgtype & 64) != 0) {
            return "INSTEAD OF";
        }
        return "AFTER";
    }

    /**
     * 解析触发器事件
     *
     * @param tgtype 触发器类型标识
     * @return 触发器事件
     */
    private String triggerManipulation(int tgtype) {
        List<String> events = new ArrayList<>();
        // 4: INSERT，8: DELETE，16: UPDATE，32: TRUNCATE
        if ((tgtype & 4) != 0) {
            events.add("INSERT");
        }
        if ((tgtype & 16) != 0) {
            events.add("UPDATE");
        }
        if ((tgtype & 8) != 0) {
            events.add("DELETE");
        }
        if ((tgtype & 32) != 0) {
            events.add("TRUNCATE");
        }
        return String.join(" OR ", events);
    }

    /**
     * 判断索引是否存在
     *
     * @param schema    模式名称
     * @param indexName 索引名称
     * @param database  库名称
     * @return 是否存在
     */
    /*
    public boolean existIndex(String database, String schema, String indexName) {
        try {
            String sql = """
                    SELECT
                        COUNT(1)
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        C.RELKIND = 'i'
                    """;
            this.printSql(sql);
            Connection connection = this.connection(database, null);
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

    //    /**
    //     * 删除索引
    //     *
    //     * @param schema    模式名称
    //     * @param indexName 索引名称
    //     * @param tableName 表名称
    //     */
    //    @Override
    //    public void dropIndex(String database, String schema, String indexName) {
    //        this.dropIndex(database, schema, indexName, null);
    //    }
    //
    //    /**
    //     * 删除索引（指定库）
    //     *
    //     * @param database  库名称
    //     * @param schema    模式名称
    //     * @param indexName 索引名称
    //     * @param tableName 表名称
    //     */
    //    public void dropIndex(String database, String schema, String indexName, String tableName) {
    //        String sql = "DROP INDEX " + DBUtil.wrap(schema, indexName, this.getDialect());
    //        this.executeIndexSql(database, schema, List.of(sql));
    //    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String scope = trigger.getSchema();
        String triggerName = trigger.getName();
        String tableName = trigger.getTableName();
        if (StringUtil.isBlank(tableName)) {
            DBTriggerSelectParam param = new DBTriggerSelectParam(scope, scope, triggerName);
            param.setDbName(database);
            for (OpenGaussTrigger found : this.selectTriggers(param)) {
                tableName = found.getTableName();
                break;
            }
        }
        String sql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(triggerName, this.getDialect())
                + " ON " + DBUtil.wrap(scope, tableName, this.getDialect());
        this.executeTriggerSql(database, scope, List.of(sql));
    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        PG_CATALOG.PG_GET_TRIGGERDEF(T.OID, TRUE) AS "DEFINITION"
                    FROM
                        PG_CATALOG.PG_TRIGGER T
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = T.TGRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        T.TGNAME = ?
                    AND
                        NOT T.TGISINTERNAL
                    ORDER BY
                        T.OID
                    LIMIT 1
                    """;
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, schema);
            stmt.setString(2, triggerName);
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("DEFINITION");
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            if (StringUtil.isNotBlank(createDefinition) && !createDefinition.trim().endsWith(";")) {
                createDefinition = createDefinition + ";";
            }
            return createDefinition;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 类型 =====

    @Override
    public List<OpenGaussTypeDefinition> selectTypes(DBTypeSelectParam param) {
        try {
            Connection connection = this.connection(param.getDbName(), null);
            String sql = """
                    SELECT
                        T.TYPNAME AS "NAME",
                        T.TYPTYPE AS "TYPE",
                        T.OID AS "TYPE_ID",
                        T.TYPRELID AS "RELID",
                        PG_CATALOG.FORMAT_TYPE(T.TYPBASETYPE, T.TYPTYPMOD) AS "BASE_TYPE",
                        T.TYPNOTNULL AS "NOT_NULL",
                        T.TYPDEFAULT AS "DEFAULT_VALUE",
                        C.RELKIND AS "RELKIND"
                    FROM
                        PG_CATALOG.PG_TYPE T
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = T.TYPNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = T.TYPRELID
                    WHERE
                        N.NSPNAME = ?
                    AND
                        (
                            T.TYPTYPE IN ('e', 'd', 'r')
                            OR
                            (T.TYPTYPE = 'c' AND C.RELKIND = 'c')
                        )
                    ORDER BY T.TYPNAME
                    """;
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, param.getScope());
            ResultSet resultSet = statement.executeQuery();
            List<OpenGaussTypeInfo> types = new ArrayList<>();
            while (resultSet.next()) {
                types.add(new OpenGaussTypeInfo(
                        resultSet.getString("NAME"),
                        resultSet.getString("TYPE"),
                        resultSet.getLong("TYPE_ID"),
                        resultSet.getLong("RELID"),
                        resultSet.getString("BASE_TYPE"),
                        resultSet.getBoolean("NOT_NULL"),
                        resultSet.getString("DEFAULT_VALUE"),
                        resultSet.getString("RELKIND")
                ));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);

            List<OpenGaussTypeDefinition> typeDefinitions = new ArrayList<>();
            for (OpenGaussTypeInfo type : types) {
                String fullName = DBUtil.wrap(param.getScope(), type.name(), this.getDialect());
                StringBuilder builder = new StringBuilder("CREATE ");
                String objectType;
                if (StringUtil.equalsIgnoreCase(type.type(), "e")) {
                    objectType = OpenGaussTypeDefinition.OBJECT_TYPE_ENUM;
                    builder.append("TYPE ").append(fullName).append(" AS ENUM (");
                    List<String> labels = this.selectEnumLabels(connection, type.typeId());
                    for (String label : labels) {
                        builder.append(this.quoteLiteral(label)).append(",");
                    }
                    StringUtil.deleteLast(builder, ",");
                    builder.append(")");
                } else if (StringUtil.equalsIgnoreCase(type.type(), "d")) {
                    objectType = OpenGaussTypeDefinition.OBJECT_TYPE_DOMAIN;
                    builder.append("DOMAIN ").append(fullName).append(" AS ").append(type.baseType());
                    if (StringUtil.isNotBlank(type.defaultValue())) {
                        builder.append(" DEFAULT ").append(type.defaultValue());
                    }
                    if (type.notNull()) {
                        builder.append(" NOT NULL");
                    }
                    List<OpenGaussTypeConstraint> constraints = this.selectDomainConstraints(connection, type.typeId());
                    for (OpenGaussTypeConstraint constraint : constraints) {
                        builder.append(" CONSTRAINT ")
                                .append(DBUtil.wrap(constraint.name(), this.getDialect()))
                                .append(" ").append(constraint.definition());
                    }
                } else if (StringUtil.equalsIgnoreCase(type.type(), "r")) {
                    objectType = OpenGaussTypeDefinition.OBJECT_TYPE_RANGE;
                    OpenGaussRangeInfo range = this.selectRangeInfo(connection, type.typeId());
                    builder.append("TYPE ").append(fullName).append(" AS RANGE (SUBTYPE = ")
                            .append(range.subtype());
                    if (StringUtil.isNotBlank(range.opclassName())) {
                        builder.append(", SUBTYPE_OPCLASS = ")
                                .append(DBUtil.wrap(range.opclassSchema(), range.opclassName(), this.getDialect()));
                    }
                    if (StringUtil.isNotBlank(range.collationName())) {
                        builder.append(", COLLATION = ")
                                .append(DBUtil.wrap(range.collationSchema(), range.collationName(), this.getDialect()));
                    }
                    if (StringUtil.isNotBlank(range.canonicalName())) {
                        builder.append(", CANONICAL = ")
                                .append(DBUtil.wrap(range.canonicalSchema(), range.canonicalName(), this.getDialect()));
                    }
                    if (StringUtil.isNotBlank(range.subtypeDiffName())) {
                        builder.append(", SUBTYPE_DIFF = ")
                                .append(DBUtil.wrap(range.subtypeDiffSchema(), range.subtypeDiffName(), this.getDialect()));
                    }
                    builder.append(")");
                } else {
                    objectType = OpenGaussTypeDefinition.OBJECT_TYPE_COMPOSITE;
                    builder.append("TYPE ").append(fullName).append(" AS (");
                    List<OpenGaussTypeAttribute> attributes = this.selectCompositeAttributes(connection, type.relId());
                    for (OpenGaussTypeAttribute attribute : attributes) {
                        builder.append(DBUtil.wrap(attribute.name(), this.getDialect()))
                                .append(" ").append(attribute.type());
                        if (attribute.notNull()) {
                            builder.append(" NOT NULL");
                        }
                        builder.append(",");
                    }
                    StringUtil.deleteLast(builder, ",");
                    builder.append(")");
                }
                OpenGaussTypeDefinition definition = new OpenGaussTypeDefinition();
                definition.setName(type.name());
                // 模式与库必须回填：dropType/existType 依赖定义对象自带的作用域
                definition.setDbName(param.getDbName());
                definition.setSchema(param.getScope());
                definition.setObjectType(objectType);
                definition.setCreateDefinition(builder.toString());
                typeDefinitions.add(definition);
            }
            this.collectTypeDependencies(typeDefinitions);
            String typeName = param.getTypeName();
            if (StringUtil.isNotBlank(typeName)) {
                return sortTypes(typeDefinitions).stream()
                        .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), typeName))
                        .toList();
            }
            return sortTypes(typeDefinitions);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existType(DBType object) {
        String database = object.getDbName();
        String scope = object.getSchema();
        String typeName = object.getName();
        DBTypeSelectParam param = new DBTypeSelectParam(scope, scope, typeName);
        param.setDbName(database);
        return !this.selectTypes(param).isEmpty();
    }

    @Override
    public void dropType(DBType definition) {
        // openGauss内核尚未支持 DROP DOMAIN（报 DOMAIN is not yet supported），
        // 而 DROP TYPE 可同时删除域、枚举、复合类型和范围类型
        String sql = "DROP TYPE " + DBUtil.wrap(definition.getSchema(), definition.getName(), this.getDialect());
        this.executeTypeSql(definition.getDbName(), definition.getSchema(), List.of(sql));
    }

    @Override
    public void dropTypeIfExists(DBType object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String typeName = object.getName();
        boolean cascade = object.isCascade();
        if (StringUtil.isBlank(typeName)) {
            return;
        }
        if (!this.existType(object)) {
            return;
        }
        if (!cascade) {
            this.dropType(object);
            return;
        }
        // openGauss不支持 DROP DOMAIN，统一使用 DROP TYPE 删除自定义类型
        String sql = "DROP TYPE IF EXISTS "
                + DBUtil.wrap(schema, typeName, this.getDialect()) + " CASCADE";
        this.executeTypeSql(database, schema, List.of(sql));
    }

    @Override
    public void dropObjectIfExists(DBObjectParam entry) throws Exception {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String objectName = entry.getName();
        String objectType = entry.getObjectType();
        boolean cascade = entry.isCascade();
        if (!cascade || StringUtil.isBlank(objectName) || StringUtil.isBlank(objectType)) {
            DBClient.super.dropObjectIfExists(new DBObjectParam(database, schema, objectName, objectType, cascade));
            return;
        }
        String type = objectType.toUpperCase(Locale.ROOT);
        if (!"TABLE".equals(type) && !"VIEW".equals(type) && !"SEQUENCE".equals(type)) {
            DBClient.super.dropObjectIfExists(new DBObjectParam(database, schema, objectName, objectType, cascade));
            return;
        }
        String sql = "DROP " + type + " IF EXISTS "
                + DBUtil.wrap(schema, objectName, this.getDialect()) + " CASCADE";
        this.executeSqlSimple(database, schema, sql);
    }

    @Override
    public void restartSequence(DBSequenceRestartParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String sequenceName = entry.getSequenceName();
        BigInteger nextValue = entry.getNextValue();
        if (StringUtil.isBlank(sequenceName) || nextValue == null) {
            return;
        }
        String sequence = DBUtil.wrap(schema, sequenceName, this.getDialect());
        String sequenceLiteral = DBUtil.wrapData(sequence, this.getDialect()).toString();
        // is_called=false 表示该值由下一次 nextval 返回
        this.executeSqlSimple(database, schema,
                "SELECT setval(" + sequenceLiteral + "::regclass, " + nextValue + ", false);");
    }

    @Override
    public String showCreateType(DBType object) {
        String database = object.getDbName();
        String scope = object.getSchema();
                String typeName = object.getName();
        // 复用已有的完整类型查询，避免重复拼装DDL
        DBTypeSelectParam param = new DBTypeSelectParam(database, scope, typeName);
        param.setDbName(database);
        for (OpenGaussTypeDefinition type : this.selectTypes(param)) {
            if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) {
                return ShellTypeHelper.stripTerminator(type.getCreateDefinition());
            }
        }
        return null;
    }

    // ===== 序列 =====

    @Override
    public OpenGaussSequence selectSequence(DBSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String sequenceName = param.getSequenceName();
            PreparedStatement statement;
            Connection connection = this.connection(param);
            String sql = """
                    SELECT
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).MINIMUM_VALUE AS MIN_VALUE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).MAXIMUM_VALUE AS MAX_VALUE,
                        (PG_CATALOG.PG_SEQUENCE_LAST_VALUE(C.OID)).CACHE_VALUE AS CACHE_SIZE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).CYCLE_OPTION AS CYCLE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).INCREMENT AS INCREMENT_BY,
                        (PG_CATALOG.PG_SEQUENCE_LAST_VALUE(C.OID)).LAST_VALUE AS CURRENT_VALUE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).START_VALUE AS START_VALUE
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        C.RELKIND = 'S'
                    """;
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, sequenceName);
            ResultSet resultSet = statement.executeQuery();
            OpenGaussSequence sequence = new OpenGaussSequence();
            sequence.setName(sequenceName);
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                BigInteger minValue = ShellSequenceUtil.getBigInteger(resultSet, "MIN_VALUE");
                BigInteger maxValue = ShellSequenceUtil.getBigInteger(resultSet, "MAX_VALUE");
                BigInteger cacheSize = ShellSequenceUtil.getBigInteger(resultSet, "CACHE_SIZE");
                boolean cycle = resultSet.getBoolean("CYCLE");
                BigInteger incrementBy = ShellSequenceUtil.getBigInteger(resultSet, "INCREMENT_BY");
                BigInteger currentValue = ShellSequenceUtil.getBigInteger(resultSet, "CURRENT_VALUE");
                sequence.setSchema(schema);
                sequence.setDbName(database);
                sequence.setMinVal(minValue);
                sequence.setMaxVal(maxValue);
                sequence.setCacheSize(cacheSize);
                sequence.setCurrentVal(this.currentSequenceValue(connection, schema, sequenceName, currentValue));
                sequence.setIncrementBy(incrementBy);
                sequence.setCycle(cycle);
                // OpenGauss序列不支持ORDER
                sequence.setOrder(false);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 序列不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            sequence.setCreateDefinition(this.showCreateSequence(this.sequence(database, schema, sequenceName)));
            return sequence;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 读取 OpenGauss 序列的真实当前值。
     *
     * <p>{@code PG_SEQUENCES.LAST_VALUE} 在序列尚未被 {@code NEXTVAL} 使用时为 NULL，
     * 执行 {@code ALTER SEQUENCE ... RESTART WITH} 后也不会立即更新；
     * 序列自身的 {@code LAST_VALUE} 才是当前值，直接读取不会消耗序列值。</p>
     *
     * @param connection   数据库连接
     * @param schema       模式名
     * @param sequenceName 序列名
     * @param fallback     读取失败时回退值
     * @return 当前值
     */
    private BigInteger currentSequenceValue(Connection connection, String schema, String sequenceName, BigInteger fallback) {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(sequenceName)) {
            return fallback;
        }
        String sql = "SELECT LAST_VALUE FROM " + DBUtil.wrap(schema, sequenceName, this.getDialect());
        this.printSql(sql);
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                BigInteger currentValue = ShellSequenceUtil.getBigInteger(resultSet, "LAST_VALUE");
                return currentValue == null ? fallback : currentValue;
            }
        } catch (Exception ex) {
            JulLog.warn("OpenGauss read sequence current value error, sequence: {}.{}", schema, sequenceName, ex);
        }
        return fallback;
    }

    @Override
    public DBObjects<OpenGaussSequence> selectSequences(DBSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String sequenceName = param.getSequenceName();
            PreparedStatement statement;
            Connection connection = this.connection(database, null);
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        N.NSPNAME AS "SEQUENCE_OWNER",
                        C.RELNAME AS "SEQUENCE_NAME",
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).MINIMUM_VALUE AS MIN_VALUE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).MAXIMUM_VALUE AS MAX_VALUE,
                        (PG_CATALOG.PG_SEQUENCE_LAST_VALUE(C.OID)).CACHE_VALUE AS CACHE_SIZE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).CYCLE_OPTION AS "CYCLE_FLAG",
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).INCREMENT AS INCREMENT_BY,
                        (PG_CATALOG.PG_SEQUENCE_LAST_VALUE(C.OID)).LAST_VALUE AS "CURRENT_VALUE",
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).START_VALUE AS START_VALUE
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        C.RELKIND = 'S'
                    AND
                        N.NSPNAME = ?
                    AND
                        NOT EXISTS (
                            SELECT 1
                            FROM PG_CATALOG.PG_DEPEND D
                            WHERE D.CLASSID = 'pg_class'::REGCLASS
                            AND D.OBJID = C.OID
                            AND D.REFCLASSID = 'pg_class'::REGCLASS
                            AND D.REFOBJSUBID > 0
                        )
                    """);
            // 序列名按参数可选收窄
            if (StringUtil.isNotBlank(sequenceName)) {
                sql.append(" AND C.RELNAME = ?");
            }
            sql.append(" ORDER BY C.RELNAME");
            this.printSql(sql.toString());
            statement = connection.prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(sequenceName)) {
                statement.setString(2, sequenceName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBObjects<OpenGaussSequence> list = new DBObjects<>();
            while (resultSet.next()) {
                OpenGaussSequence sequence = new OpenGaussSequence();
                BigInteger minVal = ShellSequenceUtil.getBigInteger(resultSet, "MIN_VALUE");
                BigInteger maxVal = ShellSequenceUtil.getBigInteger(resultSet, "MAX_VALUE");
                BigInteger cache = ShellSequenceUtil.getBigInteger(resultSet, "CACHE_SIZE");
                String name = resultSet.getString("SEQUENCE_NAME");
                boolean cycle = resultSet.getBoolean("CYCLE_FLAG");
                BigInteger increment = ShellSequenceUtil.getBigInteger(resultSet, "INCREMENT_BY");
                BigInteger currentVal = ShellSequenceUtil.getBigInteger(resultSet, "CURRENT_VALUE");
                sequence.setName(name);
                sequence.setSchema(schema);
                sequence.setDbName(database);
                sequence.setMinVal(minVal);
                sequence.setMaxVal(maxVal);
                sequence.setCacheSize(cache);
                sequence.setCurrentVal(this.currentSequenceValue(connection, schema, name, currentVal));
                sequence.setIncrementBy(increment);
                sequence.setCycle(cycle);
                // OpenGauss序列不支持ORDER
                sequence.setOrder(false);
                list.add(sequence);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 生成建序列语句
            for (OpenGaussSequence sequence : list) {
                sequence.setCreateDefinition(this.showCreateSequence(this.sequence(database, schema, sequence.getName())));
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
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Connection connection = this.connection(database, null);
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
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        PG_CATALOG.PG_ATTRIBUTE A
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_ATTRDEF AD ON AD.ADRELID = A.ATTRELID AND AD.ADNUM = A.ATTNUM
                    LEFT JOIN
                        INFORMATION_SCHEMA.COLUMNS IC ON IC.TABLE_SCHEMA = N.NSPNAME AND IC.TABLE_NAME = C.RELNAME AND IC.COLUMN_NAME = A.ATTNAME
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        A.ATTNUM > 0
                    AND
                        NOT A.ATTISDROPPED
                    AND
                        (IC.IS_IDENTITY = 'YES' OR PG_CATALOG.PG_GET_EXPR(AD.ADBIN, AD.ADRELID) LIKE 'nextval(%')
                    """;
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, schema);
            stmt.setString(2, tableName);
            ResultSet resultSet = stmt.executeQuery();
            DBUtil.printMetaData(resultSet);
            if (resultSet.next()) {
                exist = resultSet.getInt(1) > 0;
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            //            }
            return exist;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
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
    //                    Statement statement = this.connection().createStatement();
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

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        String database = param.getDbName();
        try {
            String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, OpenGaussSequenceCreateSqlGenerator.class);
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        String database = param.getDbName();
        Connection connection = null;
        try {
            this.prepareOriginalSequence(param);
            // 步长/最小值/循环无法通过 ALTER SEQUENCE 修改，只能重建序列并迁移依赖与当前值
            if (OpenGaussSequenceAlertSqlGenerator.requiresRebuild(param)) {
                connection = this.connection(database, null);
                boolean autoCommit = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try {
                    this.rebuildSequence(connection, param);
                    connection.commit();
                } catch (Exception ex) {
                    DBUtil.rollback(connection);
                    throw ex;
                } finally {
                    try {
                        connection.setAutoCommit(autoCommit);
                    } catch (SQLException ex) {
                        JulLog.warn("restore autocommit error", ex);
                    }
                }
                return;
            }
            List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, OpenGaussSequenceAlertSqlGenerator.class);
            if (sqlList.stream().allMatch(sql -> StringUtil.isBlank(sql))) {
                return;
            }
            connection = this.connection(database, null);
            boolean autoCommit = connection.getAutoCommit();
            // openGauss 不允许在事务块中执行 ALTER SEQUENCE ... MAXVALUE，必须保持自动提交逐条执行
            if (!autoCommit) {
                connection.setAutoCommit(true);
            }
            try (Statement statement = connection.createStatement()) {
                for (String sql : sqlList) {
                    if (StringUtil.isBlank(sql)) {
                        continue;
                    }
                    this.printSql(sql);
                    statement.execute(sql);
                }
            } finally {
                if (!autoCommit) {
                    try {
                        connection.setAutoCommit(false);
                    } catch (SQLException ex) {
                        JulLog.warn("restore autocommit error", ex);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 缺少原始序列时补查当前库中的序列快照，供修改差异比较使用
     *
     * @param param 修改序列参数
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private void prepareOriginalSequence(DBSequenceAlertParam<?> param) {
        if (param.getOriginalSequence() != null) {
            return;
        }
        DBSequence sequence = param.getSequence();
        if (sequence == null || StringUtil.isBlank(sequence.getName())) {
            return;
        }
        OpenGaussSequence original = this.selectSequence(new DBSequenceSelectParam(param.getDbName(),
                param.getSchema(), sequence.getName()));
        if (original != null) {
            ((DBSequenceAlertParam) param).setOriginalSequence(original);
        }
    }

    /**
     * 重建序列以修改 openGauss ALTER SEQUENCE 不支持的属性
     *
     * <p>openGauss 5.x 仅支持通过 ALTER SEQUENCE 修改 MAXVALUE 和 CACHE；步长、最小值、循环选项
     * 只能删除重建。重建时保留列默认值引用、OWNED BY 归属关系以及 last_value/is_called 状态。</p>
     *
     * @param connection 连接
     * @param param      修改序列参数
     * @throws Exception 异常
     */
    private void rebuildSequence(Connection connection, DBSequenceAlertParam<?> param) throws Exception {
        OpenGaussSequence sequence = (OpenGaussSequence) param.getSequence();
        String database = param.getDbName();
        String schema = sequence.getSchema();
        String name = sequence.getName();
        String fullName = DBUtil.wrap(schema, name, this.getDialect());
        long oid = this.querySequenceOid(connection, schema, name);
        if (oid < 0) {
            throw new ShellException("OpenGauss sequence does not exist: " + fullName);
        }
        // 视图、函数等其他对象依赖该序列时不能重建，避免破坏依赖
        String otherDepSql = """
                SELECT COUNT(*)
                FROM PG_CATALOG.PG_DEPEND DEP
                WHERE DEP.REFCLASSID = 'pg_catalog.pg_class'::regclass
                  AND DEP.REFOBJID::BIGINT = ?
                  AND NOT (DEP.DEPTYPE = 'n' AND DEP.CLASSID = 'pg_catalog.pg_attrdef'::regclass)
                  AND NOT (DEP.DEPTYPE = 'i' AND DEP.CLASSID = 'pg_catalog.pg_type'::regclass)
                """;
        try (PreparedStatement ps = connection.prepareStatement(otherDepSql)) {
            ps.setLong(1, oid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getLong(1) > 0) {
                    throw new ShellException("OpenGauss sequence is used by other objects, cannot rebuild: " + fullName);
                }
            }
        }
        // 引用该序列的列默认值
        List<OpenGaussSequenceDefault> defaults = new ArrayList<>();
        String defaultSql = """
                SELECT
                    N.NSPNAME AS TABLE_SCHEMA,
                    C.RELNAME AS TABLE_NAME,
                    A.ATTNAME AS COLUMN_NAME,
                    PG_CATALOG.PG_GET_EXPR(AD.ADBIN, AD.ADRELID) AS DEFAULT_EXPR
                FROM
                    PG_CATALOG.PG_DEPEND DEP
                JOIN PG_CATALOG.PG_ATTRDEF AD ON DEP.CLASSID = 'pg_catalog.pg_attrdef'::regclass AND AD.OID = DEP.OBJID
                JOIN PG_CATALOG.PG_CLASS C ON C.OID = AD.ADRELID
                JOIN PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                JOIN PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = AD.ADRELID AND A.ATTNUM = AD.ADNUM
                WHERE
                    DEP.REFCLASSID = 'pg_catalog.pg_class'::regclass
                AND
                    DEP.REFOBJID::BIGINT = ?
                AND
                    DEP.DEPTYPE = 'n'
                ORDER BY N.NSPNAME, C.RELNAME, A.ATTNUM
                """;
        try (PreparedStatement ps = connection.prepareStatement(defaultSql)) {
            ps.setLong(1, oid);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    defaults.add(new OpenGaussSequenceDefault(rs.getString(1), rs.getString(2),
                            rs.getString(3), rs.getString(4)));
                }
            }
        }
        // OWNED BY 归属列
        String ownedSchema = null;
        String ownedTable = null;
        String ownedColumn = null;
        String ownedSql = """
                SELECT N.NSPNAME, C.RELNAME, A.ATTNAME
                FROM PG_CATALOG.PG_DEPEND DEP
                JOIN PG_CATALOG.PG_CLASS C ON C.OID = DEP.REFOBJID
                JOIN PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                JOIN PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = C.OID AND A.ATTNUM = DEP.REFOBJSUBID
                WHERE
                    DEP.CLASSID = 'pg_catalog.pg_class'::regclass
                AND
                    DEP.OBJID::BIGINT = ?
                AND
                    DEP.REFCLASSID = 'pg_catalog.pg_class'::regclass
                AND
                    DEP.REFOBJSUBID > 0
                AND
                    DEP.DEPTYPE = 'a'
                """;
        try (PreparedStatement ps = connection.prepareStatement(ownedSql)) {
            ps.setLong(1, oid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ownedSchema = rs.getString(1);
                    ownedTable = rs.getString(2);
                    ownedColumn = rs.getString(3);
                }
            }
        }
        // 序列当前状态
        BigInteger lastValue = null;
        boolean isCalled = false;
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT LAST_VALUE, IS_CALLED FROM " + fullName)) {
            if (rs.next()) {
                lastValue = ShellSequenceUtil.getBigInteger(rs, "LAST_VALUE");
                isCalled = rs.getBoolean("IS_CALLED");
            }
        }
        List<String> sqlList = new ArrayList<>();
        for (OpenGaussSequenceDefault dep : defaults) {
            sqlList.add("ALTER TABLE " + DBUtil.wrap(dep.tableSchema(), dep.tableName(), this.getDialect())
                    + " ALTER COLUMN " + DBUtil.wrap(dep.columnName(), this.getDialect()) + " DROP DEFAULT;");
        }
        sqlList.add("DROP SEQUENCE " + fullName + ";");
        DBSequenceCreateParam<OpenGaussSequence> createParam = new DBSequenceCreateParam<>(database, schema);
        createParam.setSequence(sequence);
        sqlList.add(DBSequenceCreateSqlGenerator.generateSqlSingle(createParam, OpenGaussSequenceCreateSqlGenerator.class) + ";");
        for (OpenGaussSequenceDefault dep : defaults) {
            sqlList.add("ALTER TABLE " + DBUtil.wrap(dep.tableSchema(), dep.tableName(), this.getDialect())
                    + " ALTER COLUMN " + DBUtil.wrap(dep.columnName(), this.getDialect())
                    + " SET DEFAULT " + dep.defaultExpr() + ";");
        }
        if (ownedTable != null) {
            sqlList.add("ALTER SEQUENCE " + fullName + " OWNED BY "
                    + DBUtil.wrap(ownedSchema, ownedTable, this.getDialect()) + "."
                    + DBUtil.wrap(ownedColumn, this.getDialect()) + ";");
        }
        // 用户修改了当前值则按 RESTART 语义设为下一次 nextval 的返回值，否则原样恢复 last_value/is_called
        DBSequence original = param.originalSequence();
        boolean currentChanged = sequence.getCurrentVal() != null && original != null
                && !Objects.equals(sequence.getCurrentVal(), original.getCurrentVal());
        if (currentChanged) {
            sqlList.add(OpenGaussSequenceAlertSqlGenerator.setvalSql(fullName, sequence.getCurrentVal(), false));
        } else if (lastValue != null) {
            sqlList.add(OpenGaussSequenceAlertSqlGenerator.setvalSql(fullName, lastValue, isCalled));
        }
        try (Statement statement = connection.createStatement()) {
            for (String sql : sqlList) {
                this.printSql(sql);
                statement.execute(sql);
            }
        }
    }

    /**
     * 查询序列OID
     *
     * @param connection 连接
     * @param schema     模式
     * @param name       序列名
     * @return OID，不存在返回-1
     * @throws Exception 异常
     */
    private long querySequenceOid(Connection connection, String schema, String name) throws Exception {
        String sql = """
                SELECT C.OID
                FROM PG_CATALOG.PG_CLASS C
                JOIN PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                WHERE
                    N.NSPNAME = ?
                AND
                    C.RELNAME = ?
                AND
                    C.RELKIND = 'S'
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : -1;
            }
        }
    }

    /**
     * 序列重建时引用的列默认值
     */
    private record OpenGaussSequenceDefault(String tableSchema, String tableName,
                                            String columnName, String defaultExpr) {
    }

    @Override
    public void renameSequence(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldSequenceName = entry.getName();
        String newSequenceName = entry.getNewName();
        try {
            // openGauss 5.x 不支持ALTER SEQUENCE ... RENAME TO，改为按原参数重建并切换
            OpenGaussSequence sequence = this.selectSequence(
                    new DBSequenceSelectParam(database, schema, oldSequenceName));
            if (sequence == null) {
                return;
            }
            String oldFullName = DBUtil.wrap(schema, oldSequenceName, this.getDialect());
            String newFullName = DBUtil.wrap(schema, newSequenceName, this.getDialect());
            String createSql = this.showCreateSequence(sequence).replace(oldFullName, newFullName);
            Statement statement = this.connection(database, null).createStatement();
            this.printSql(createSql);
            statement.execute(createSql);
            BigInteger currentValue = sequence.getCurrentVal();
            if (currentValue != null) {
                String sequenceLiteral = String.valueOf(DBUtil.wrapData(newFullName, this.getDialect()));
                String setvalSql = "SELECT setval(" + sequenceLiteral + "::regclass, "
                        + currentValue + ", true);";
                this.printSql(setvalSql);
                statement.execute(setvalSql);
            }
            String dropSql = "DROP SEQUENCE " + oldFullName + ";";
            this.printSql(dropSql);
            statement.execute(dropSql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

//    @Override
//    public List<OpenGaussSequence> selectSequencesSimple(String database, String schema) {
//        DBSequenceSelectParam param = new DBSequenceSelectParam(database, schema, null);
//        param.setFull(false);
//        param.setDbName(database);
//        param.setSchema(schema);
//        return this.selectSequences(param);
//    }

    @Override
    public void cloneSequence(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String sequenceName = entry.getName();
        String newSequenceName = entry.getNewName();
        String sql = this.showCreateSequence(this.sequence(database, schema, sequenceName));
        try {
            sql = sql.replace("SEQUENCE " + DBUtil.wrap(sequenceName, this.getDialect()), "SEQUENCE " + DBUtil.wrap(newSequenceName, this.getDialect()));
            sql = sql.replace("SEQUENCE " + DBUtil.wrap(schema, sequenceName, this.getDialect()), "SEQUENCE " + DBUtil.wrap(schema, newSequenceName, this.getDialect()));
            this.printSql(sql);
            Connection connection = this.connection(database, null);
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
        if (sequence == null || StringUtil.isBlank(sequence.getSchema()) || StringUtil.isBlank(sequence.getName())) {
            return;
        }
        String database = sequence.getDbName();
        try {
            String sql = "DROP SEQUENCE IF EXISTS " + DBUtil.wrap(sequence.getSchema(), sequence.getName(), this.getDialect());
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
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
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).START_VALUE AS START_VALUE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).MINIMUM_VALUE AS MIN_VALUE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).MAXIMUM_VALUE AS MAX_VALUE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).INCREMENT AS INCREMENT_BY,
                        (PG_CATALOG.PG_SEQUENCE_LAST_VALUE(C.OID)).CACHE_VALUE AS CACHE_SIZE,
                        (PG_CATALOG.PG_SEQUENCE_PARAMETERS(C.OID)).CYCLE_OPTION AS CYCLE
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        C.RELKIND = 'S'
                    """;
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, schema);
            stmt.setString(2, sequenceName);
            ResultSet resultSet = stmt.executeQuery();
            StringBuilder builder = new StringBuilder();
            if (resultSet.next()) {
                BigInteger startValue = ShellSequenceUtil.getBigInteger(resultSet, "START_VALUE");
                BigInteger minValue = ShellSequenceUtil.getBigInteger(resultSet, "MIN_VALUE");
                BigInteger maxValue = ShellSequenceUtil.getBigInteger(resultSet, "MAX_VALUE");
                BigInteger incrementBy = ShellSequenceUtil.getBigInteger(resultSet, "INCREMENT_BY");
                BigInteger cacheSize = ShellSequenceUtil.getBigInteger(resultSet, "CACHE_SIZE");
                boolean cycle = resultSet.getBoolean("CYCLE");
                builder.append("CREATE SEQUENCE ")
                        .append(DBUtil.wrap(schema, sequenceName, this.getDialect()));
                if (incrementBy != null) {
                    builder.append("\n    INCREMENT BY ").append(incrementBy);
                }
                if (minValue != null) {
                    builder.append("\n    MINVALUE ").append(minValue);
                }
                if (maxValue != null) {
                    builder.append("\n    MAXVALUE ").append(maxValue);
                }
                if (startValue != null) {
                    builder.append("\n    START WITH ").append(startValue);
                }
                if (cacheSize != null) {
                    builder.append("\n    CACHE ").append(cacheSize);
                }
                builder.append(cycle ? "\n    CYCLE;" : "\n    NO CYCLE;");
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            return builder.toString();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

//    public int sequenceSize(String schema) {
//        return this.sequenceSize(null, schema);
//    }

    @Override
    public long sequenceSize(String database, String schema) {
        int size = 0;
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELKIND = 'S'
                    AND
                        NOT EXISTS (
                            SELECT 1
                            FROM PG_CATALOG.PG_DEPEND D
                            WHERE D.CLASSID = 'pg_class'::REGCLASS
                            AND D.OBJID = C.OID
                            AND D.REFCLASSID = 'pg_class'::REGCLASS
                            AND D.REFOBJSUBID > 0
                        )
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

    /**
     * 将重载标识解析为 pg_proc.oid。
     *
     * @param specificName 重载标识
     * @return OID，标识无效时返回 null
     */
    private Long routineOid(String specificName) {
        if (StringUtil.isBlank(specificName)) {
            return null;
        }
        try {
            return Long.parseLong(specificName.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    @Override
    public OpenGaussFunction selectFunction(DBFunctionSelectParam entry) {
        String schema = entry.getSchema();
        String database = entry.getDbName();
        String functionName = entry.getFunctionName();
        Long identity = this.routineOid(entry.getSpecificName());
        try {
            String sql = """
                    SELECT
                        P.OID AS "OID",
                        P.PROSECDef AS "SECURITY_DEFINER",
                        P.PROVOLATILE AS "VOLATILE",
                        P.PROISSTRICT AS "STRICT",
                        L.LANNAME AS "LANGUAGE",
                        P.PROSRC AS "DEFINITION",
                        (PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID)).definition AS "DLL"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_LANGUAGE L ON L.OID = P.PROLANG
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PRONAME = ?
                    AND
                        P.PROKIND = 'f'
                    """;
            // specificName 承载 pg_proc.oid，非空时精确定位到某个重载
            if (identity != null) {
                sql += " AND P.OID = ?";
            }
            sql += " ORDER BY P.OID LIMIT 1";
            this.printSql(sql);
            PreparedStatement statement = this.connection(database, null).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, functionName);
            if (identity != null) {
                statement.setLong(3, identity);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            OpenGaussFunction function = new OpenGaussFunction();
            function.setSchema(schema);
            function.setDbName(database);
            function.setName(functionName);
            // 遍历结果集
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                long oid = resultSet.getLong("OID");
                // 以目录 OID 为准回写重载标识，保证 DDL/参数/删除取同一对象
                function.setSpecificName(String.valueOf(oid));
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                String language = resultSet.getString("LANGUAGE");
                boolean securityDefiner = resultSet.getBoolean("SECURITY_DEFINER");
                boolean strict = resultSet.getBoolean("STRICT");
                String volatility = resultSet.getString("VOLATILE");
                String securityType = securityDefiner ? "DEFINER" : "INVOKER";
                StringBuilder characteristic = new StringBuilder();
                if (entry.isFull()) {
                    List<OpenGaussRoutineParam> params = this.listFunctionParam(oid);
                    function.setParams(params);
                }
                if (StringUtil.isBlank(definition)) {
                    definition = ShellOpenGaussHelper.parseFunctionBody(createDefinition);
                }
                if (strict) {
                    characteristic.append(",STRICT");
                }
                if (StringUtil.equalsIgnoreCase("i", volatility)) {
                    characteristic.append(",IMMUTABLE");
                } else if (StringUtil.equalsIgnoreCase("s", volatility)) {
                    characteristic.append(",STABLE");
                }
                if (!characteristic.isEmpty()) {
                    function.setCharacteristic(characteristic.substring(1));
                }
                function.setSchema(schema);
                function.setDbName(database);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setCreateDefinition(createDefinition);
                function.setLanguage(language);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 函数不存在时返回 null，避免上层把空对象当成已存在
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
    public List<OpenGaussFunction> selectFunctions(DBFunctionSelectParam entry) {
        String schema = entry.getSchema();
        String database = entry.getDbName();
        String functionName = entry.getFunctionName();
        Long identity = this.routineOid(entry.getSpecificName());
        try {
            List<OpenGaussFunction> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        P.OID AS "OID",
                        P.PRONAME AS "ROUTINE_NAME",
                        P.PROSECDef AS "SECURITY_DEFINER",
                        P.PROVOLATILE AS "VOLATILE",
                        P.PROISSTRICT AS "STRICT",
                        L.LANNAME AS "LANGUAGE",
                        P.PROSRC AS "DEFINITION",
                        (PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID)).definition AS "DLL"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_LANGUAGE L ON L.OID = P.PROLANG
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PROKIND = 'f'
                    AND
                        P.PRORETTYPE <> 'trigger'::REGTYPE
                    AND
                        NOT EXISTS (SELECT 1 FROM PG_CATALOG.PG_AGGREGATE A WHERE A.AGGFNOID = P.OID)
                    AND
                        NOT EXISTS (
                            SELECT 1
                            FROM PG_CATALOG.PG_DEPEND D
                            WHERE D.CLASSID = 'pg_proc'::REGCLASS
                            AND D.OBJID = P.OID
                            AND D.REFCLASSID = 'pg_type'::REGCLASS
                            AND D.DEPTYPE = 'i'
                        )
                    """);
            // 函数名按参数可选收窄
            if (StringUtil.isNotBlank(functionName)) {
                sql.append(" AND P.PRONAME = ?");
            }
            // 重载标识按 OID 精确定位
            if (identity != null) {
                sql.append(" AND P.OID = ?");
            }
            sql.append(" ORDER BY P.PRONAME, P.OID");
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, null).prepareStatement(sql.toString());
            int index = 1;
            statement.setString(index++, schema);
            if (StringUtil.isNotBlank(functionName)) {
                statement.setString(index++, functionName);
            }
            if (identity != null) {
                statement.setLong(index, identity);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                OpenGaussFunction function = new OpenGaussFunction();
                long oid = resultSet.getLong("OID");
                function.setSpecificName(String.valueOf(oid));
                String name = resultSet.getString("ROUTINE_NAME");
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                String language = resultSet.getString("LANGUAGE");
                boolean securityDefiner = resultSet.getBoolean("SECURITY_DEFINER");
                boolean strict = resultSet.getBoolean("STRICT");
                String volatility = resultSet.getString("VOLATILE");
                String securityType = securityDefiner ? "DEFINER" : "INVOKER";
                StringBuilder characteristic = new StringBuilder();
                if (entry.isFull()) {
                    List<OpenGaussRoutineParam> params = this.listFunctionParam(oid);
                    function.setParams(params);
                }
                if (StringUtil.isBlank(definition)) {
                    definition = ShellOpenGaussHelper.parseFunctionBody(createDefinition);
                }
                if (strict) {
                    characteristic.append(",STRICT");
                }
                if (StringUtil.equalsIgnoreCase("i", volatility)) {
                    characteristic.append(",IMMUTABLE");
                } else if (StringUtil.equalsIgnoreCase("s", volatility)) {
                    characteristic.append(",STABLE");
                }
                if (!characteristic.isEmpty()) {
                    function.setCharacteristic(characteristic.substring(1));
                }
                function.setName(name);
                function.setSchema(schema);
                function.setDbName(database);
                function.setDefinition(definition);
                function.setSecurityType(securityType);
                function.setCreateDefinition(createDefinition);
                function.setLanguage(language);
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
    public OpenGaussProcedure selectProcedure(DBProcedureSelectParam param) {
        Long identity = this.routineOid(param.getSpecificName());
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String produceName = param.getProcedureName();
            String sql = """
                    SELECT
                        P.OID AS "OID",
                        P.PROSECDef AS "SECURITY_DEFINER",
                        P.PROVOLATILE AS "VOLATILE",
                        P.PROISSTRICT AS "STRICT",
                        L.LANNAME AS "LANGUAGE",
                        P.PROSRC AS "DEFINITION",
                        (PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID)).definition AS "DLL"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_LANGUAGE L ON L.OID = P.PROLANG
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PRONAME = ?
                    AND
                        P.PROKIND = 'p'
                    """;
            // specificName 承载 pg_proc.oid，非空时精确定位到某个重载
            if (identity != null) {
                sql += " AND P.OID = ?";
            }
            sql += " ORDER BY P.OID LIMIT 1";
            this.printSql(sql);
            PreparedStatement statement = this.connection(database, null).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, produceName);
            if (identity != null) {
                statement.setLong(3, identity);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            OpenGaussProcedure procedure = new OpenGaussProcedure();
            procedure.setSchema(schema);
            procedure.setDbName(database);
            procedure.setName(produceName);
            // 遍历结果集
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                long oid = resultSet.getLong("OID");
                // 以目录 OID 为准回写重载标识，保证 DDL/参数/删除取同一对象
                procedure.setSpecificName(String.valueOf(oid));
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                String language = resultSet.getString("LANGUAGE");
                boolean securityDefiner = resultSet.getBoolean("SECURITY_DEFINER");
                boolean strict = resultSet.getBoolean("STRICT");
                String volatility = resultSet.getString("VOLATILE");
                String securityType = securityDefiner ? "DEFINER" : "INVOKER";
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<OpenGaussRoutineParam> params = this.listProcedureParam(oid);
                    procedure.setParams(params);
                }
                if (StringUtil.isBlank(definition)) {
                    definition = ShellOpenGaussHelper.parseFunctionBody(createDefinition);
                }
                if (strict) {
                    characteristic.append(",STRICT");
                }
                if (StringUtil.equalsIgnoreCase("i", volatility)) {
                    characteristic.append(",IMMUTABLE");
                } else if (StringUtil.equalsIgnoreCase("s", volatility)) {
                    characteristic.append(",STABLE");
                }
                if (!characteristic.isEmpty()) {
                    procedure.setCharacteristic(characteristic.substring(1));
                }
                procedure.setSchema(schema);
                procedure.setDbName(database);
                procedure.setDefinition(definition);
                procedure.setSecurityType(securityType);
                procedure.setCreateDefinition(createDefinition);
                procedure.setLanguage(language);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 过程不存在时返回 null，避免上层把空对象当成已存在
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
    public List<OpenGaussProcedure> selectProcedures(DBProcedureSelectParam param) {
        Long identity = this.routineOid(param.getSpecificName());
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String procedureName = param.getProcedureName();
            List<OpenGaussProcedure> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        P.OID AS "OID",
                        P.PRONAME AS "ROUTINE_NAME",
                        P.PROSECDef AS "SECURITY_DEFINER",
                        P.PROVOLATILE AS "VOLATILE",
                        P.PROISSTRICT AS "STRICT",
                        L.LANNAME AS "LANGUAGE",
                        P.PROSRC AS "DEFINITION",
                        (PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID)).definition AS "DLL"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_LANGUAGE L ON L.OID = P.PROLANG
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PROKIND = 'p'
                    """);
            // 过程名按参数可选收窄
            if (StringUtil.isNotBlank(procedureName)) {
                sql.append(" AND P.PRONAME = ?");
            }
            // 重载标识按 OID 精确定位
            if (identity != null) {
                sql.append(" AND P.OID = ?");
            }
            sql.append(" ORDER BY P.PRONAME, P.OID");
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, null).prepareStatement(sql.toString());
            int index = 1;
            statement.setString(index++, schema);
            if (StringUtil.isNotBlank(procedureName)) {
                statement.setString(index++, procedureName);
            }
            if (identity != null) {
                statement.setLong(index, identity);
            }
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集
            while (resultSet.next()) {
                OpenGaussProcedure procedure = new OpenGaussProcedure();
                long oid = resultSet.getLong("OID");
                procedure.setSpecificName(String.valueOf(oid));
                String name = resultSet.getString("ROUTINE_NAME");
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                String language = resultSet.getString("LANGUAGE");
                boolean securityDefiner = resultSet.getBoolean("SECURITY_DEFINER");
                boolean strict = resultSet.getBoolean("STRICT");
                String volatility = resultSet.getString("VOLATILE");
                String securityType = securityDefiner ? "DEFINER" : "INVOKER";
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<OpenGaussRoutineParam> params = this.listProcedureParam(oid);
                    procedure.setParams(params);
                }
                if (StringUtil.isBlank(definition)) {
                    definition = ShellOpenGaussHelper.parseFunctionBody(createDefinition);
                }
                if (strict) {
                    characteristic.append(",STRICT");
                }
                if (StringUtil.equalsIgnoreCase("i", volatility)) {
                    characteristic.append(",IMMUTABLE");
                } else if (StringUtil.equalsIgnoreCase("s", volatility)) {
                    characteristic.append(",STABLE");
                }
                if (!characteristic.isEmpty()) {
                    procedure.setCharacteristic(characteristic.substring(1));
                }
                procedure.setName(name);
                procedure.setSchema(schema);
                procedure.setDbName(database);
                procedure.setDefinition(definition);
                procedure.setSecurityType(securityType);
                procedure.setCreateDefinition(createDefinition);
                procedure.setLanguage(language);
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
    public List<OpenGaussRoutineParam> listRoutineParam(DBRoutineParamSelectParam entry) throws Exception {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String routineName = entry.getRoutineName();
        String routineType = entry.getRoutineType();
        Long identity = this.routineOid(entry.getSpecificName());
        try {
            Connection connection = this.connection(database, null);
            String prokind = StringUtil.equalsIgnoreCase(routineType, "PROCEDURE") ? "p" : "f";
            // 查询函数/过程oid及返回类型
            String procSql = """
                    SELECT
                        P.OID AS "OID",
                        PG_CATALOG.FORMAT_TYPE(P.PRORETTYPE, NULL) AS "RETURN_TYPE"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PRONAME = ?
                    AND
                        P.PROKIND = ?
                    """;
            if (identity != null) {
                procSql += " AND P.OID = ?";
            }
            procSql += " ORDER BY P.OID LIMIT 1";
            this.printSql(procSql);
            PreparedStatement procStatement = connection.prepareStatement(procSql);
            procStatement.setString(1, schema);
            procStatement.setString(2, routineName);
            procStatement.setString(3, prokind);
            if (identity != null) {
                procStatement.setLong(4, identity);
            }
            ResultSet procResultSet = procStatement.executeQuery();
            long oid = 0;
            String returnType = null;
            if (procResultSet.next()) {
                oid = procResultSet.getLong("OID");
                returnType = procResultSet.getString("RETURN_TYPE");
            }
            IOUtil.close(procResultSet);
            IOUtil.close(procStatement);
            if (oid == 0) {
                return Collections.emptyList();
            }
            // 查询参数（OpenGauss 5.x 不支持 LATERAL/WITH ORDINALITY，改用 GENERATE_SERIES 展开）
            String sql = """
                    SELECT
                        GS.I AS "POSITION",
                        PG_CATALOG.FORMAT_TYPE(T.OID, NULL) AS "DATA_TYPE",
                        GS.PROARGNAMES[GS.I] AS "PARAMETER_NAME",
                        COALESCE(GS.PROARGMODES[GS.I]::TEXT, 'i') AS "PARAMETER_MODE"
                    FROM (
                        SELECT
                            P.OID,
                            P.PROARGTYPES,
                            P.PROALLARGTYPES,
                            P.PROARGMODES,
                            P.PROARGNAMES,
                            GENERATE_SERIES(1, COALESCE(ARRAY_LENGTH(P.PROALLARGTYPES, 1), P.PRONARGS)) AS I
                        FROM
                            PG_CATALOG.PG_PROC P
                        WHERE
                            P.OID = ?
                    ) GS
                    JOIN
                        PG_CATALOG.PG_TYPE T ON T.OID = CASE
                            WHEN GS.PROALLARGTYPES IS NOT NULL THEN GS.PROALLARGTYPES[GS.I]
                            ELSE (STRING_TO_ARRAY(GS.PROARGTYPES::TEXT, ' '))[GS.I]::OID
                        END
                    ORDER BY
                        GS.I
                    """;
            this.printSql(sql);
            List<OpenGaussRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, oid);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                OpenGaussRoutineParam param = new OpenGaussRoutineParam();
                param.setPosition(resultSet.getInt("POSITION"));
                param.setType(resultSet.getString("DATA_TYPE"));
                param.setName(resultSet.getString("PARAMETER_NAME"));
                param.setMode(this.routineParamMode(resultSet.getString("PARAMETER_MODE")));
                param.setCharset(null);
                params.add(param);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 函数返回参数
            if (!StringUtil.equalsIgnoreCase(prokind, "p") && StringUtil.isNotBlank(returnType)) {
                OpenGaussRoutineParam returnParam = new OpenGaussRoutineParam();
                returnParam.setName("V_RET");
                returnParam.setMode("OUT");
                returnParam.setPosition(0);
                returnParam.setType(returnType);
                params.add(returnParam);
            }
            // 参数顺序必须保持系统目录中的顺序，不能按名称排序
            return params;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return Collections.emptyList();
    }

    /**
     * 按函数/过程OID查询参数，确保重载函数读取到各自正确的参数签名。
     *
     * @param oid         函数/过程OID
     * @param routineType 类型
     * @return 参数列表
     * @throws Exception 异常
     */
    public List<OpenGaussRoutineParam> listRoutineParamByOid(long oid, String routineType) throws Exception {
        try {
            Connection connection = this.connection();
            String prokind = StringUtil.equalsIgnoreCase(routineType, "PROCEDURE") ? "p" : "f";
            String returnSql = """
                    SELECT
                        PG_CATALOG.FORMAT_TYPE(P.PRORETTYPE, NULL) AS "RETURN_TYPE"
                    FROM
                        PG_CATALOG.PG_PROC P
                    WHERE
                        P.OID = ?
                    """;
            PreparedStatement returnStatement = connection.prepareStatement(returnSql);
            returnStatement.setLong(1, oid);
            ResultSet returnResult = returnStatement.executeQuery();
            String returnType = null;
            if (returnResult.next()) {
                returnType = returnResult.getString("RETURN_TYPE");
            }
            IOUtil.close(returnResult);
            IOUtil.close(returnStatement);
            if (returnType == null) {
                return Collections.emptyList();
            }
            String sql = """
                    SELECT
                        GS.I AS "POSITION",
                        PG_CATALOG.FORMAT_TYPE(T.OID, NULL) AS "DATA_TYPE",
                        GS.PROARGNAMES[GS.I] AS "PARAMETER_NAME",
                        COALESCE(GS.PROARGMODES[GS.I]::TEXT, 'i') AS "PARAMETER_MODE"
                    FROM (
                        SELECT
                            P.OID,
                            P.PROARGTYPES,
                            P.PROALLARGTYPES,
                            P.PROARGMODES,
                            P.PROARGNAMES,
                            GENERATE_SERIES(1, COALESCE(ARRAY_LENGTH(P.PROALLARGTYPES, 1), P.PRONARGS)) AS I
                        FROM
                            PG_CATALOG.PG_PROC P
                        WHERE
                            P.OID = ?
                    ) GS
                    JOIN
                        PG_CATALOG.PG_TYPE T ON T.OID = CASE
                            WHEN GS.PROALLARGTYPES IS NOT NULL THEN GS.PROALLARGTYPES[GS.I]
                            ELSE (STRING_TO_ARRAY(GS.PROARGTYPES::TEXT, ' '))[GS.I]::OID
                        END
                    ORDER BY
                        GS.I
                    """;
            this.printSql(sql);
            List<OpenGaussRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, oid);
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                OpenGaussRoutineParam param = new OpenGaussRoutineParam();
                param.setPosition(resultSet.getInt("POSITION"));
                param.setType(resultSet.getString("DATA_TYPE"));
                param.setName(resultSet.getString("PARAMETER_NAME"));
                param.setMode(this.routineParamMode(resultSet.getString("PARAMETER_MODE")));
                param.setCharset(null);
                params.add(param);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (!StringUtil.equalsIgnoreCase(prokind, "p") && StringUtil.isNotBlank(returnType)) {
                OpenGaussRoutineParam returnParam = new OpenGaussRoutineParam();
                returnParam.setName("V_RET");
                returnParam.setMode("OUT");
                returnParam.setPosition(0);
                returnParam.setType(returnType);
                params.add(returnParam);
            }
            return params;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            return Collections.emptyList();
        }
    }

    /**
     * 解析例程参数模式
     *
     * @param mode 模式标识
     * @return 参数模式
     */
    private String routineParamMode(String mode) {
        if (mode == null) {
            return "IN";
        }
        return switch (mode.toLowerCase(Locale.ROOT)) {
            case "o" -> "OUT";
            case "b" -> "INOUT";
            case "v" -> "VARIADIC";
            case "t" -> "TABLE";
            default -> "IN";
        };
    }

    /**
     * 按函数OID查询参数
     *
     * @param oid 函数OID
     * @return 参数列表
     * @throws Exception 异常
     */
    public List<OpenGaussRoutineParam> listFunctionParam(long oid) throws Exception {
        return this.listRoutineParamByOid(oid, "FUNCTION");
    }

    /**
     * 按过程OID查询参数
     *
     * @param oid 过程OID
     * @return 参数列表
     * @throws Exception 异常
     */
    public List<OpenGaussRoutineParam> listProcedureParam(long oid) throws Exception {
        return this.listRoutineParamByOid(oid, "PROCEDURE");
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        String database = param.getDbName();
        try {
            String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, OpenGaussFunctionCreateSqlGenerator.class);
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            // 回写新对象 OID，设计页据此精确定位刚创建的重载；回写失败不影响已完成的创建
            try {
                Long oid = this.queryLatestRoutineOid(database, param.getSchema(), param.getFunctionName(), "f");
                if (oid != null) {
                    param.setSpecificName(String.valueOf(oid));
                }
            } catch (Exception ex) {
                JulLog.warn("query function identity error", ex);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        String database = param.getDbName();
        try {
            String sql = DBProcedureCreateSqlGenerator.generateSqlSingle(param, OpenGaussProcedureCreateSqlGenerator.class);
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            // 回写新对象 OID，设计页据此精确定位刚创建的重载；回写失败不影响已完成的创建
            try {
                Long oid = this.queryLatestRoutineOid(database, param.getSchema(), param.getProcedureName(), "p");
                if (oid != null) {
                    param.setSpecificName(String.valueOf(oid));
                }
            } catch (Exception ex) {
                JulLog.warn("query procedure identity error", ex);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        String database = param.getDbName();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            this.prepareOriginalSignature(database, (DBRoutine) param.getFunction(), "f");
            // openGauss JDBC 不支持一次执行多条命令（cannot insert multiple commands
            // into a prepared statement），DROP 与 CREATE 需逐条执行
            List<String> sqlList = DBFunctionAlertSqlGenerator.generateSql(param, OpenGaussFunctionAlertSqlGenerator.class);
            connection = this.connection(database, null);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                this.printSql(sql);
                statement.execute(sql);
            }
            connection.commit();
            this.refreshSpecificName(database, (DBRoutine) param.getFunction(), "f");
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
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
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        String database = param.getDbName();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            this.prepareOriginalSignature(database, (DBRoutine) param.getProcedure(), "p");
            // 同 alertFunction：DROP 与 CREATE 分条执行，失败整体回滚
            List<String> sqlList = DBProcedureAlertSqlGenerator.generateSql(param, OpenGaussProcedureAlertSqlGenerator.class);
            connection = this.connection(database, null);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                this.printSql(sql);
                statement.execute(sql);
            }
            connection.commit();
            this.refreshSpecificName(database, (DBRoutine) param.getProcedure(), "p");
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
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
    }

    @Override
    public void renameFunction(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldFunctionName = entry.getName();
        String newFunctionName = entry.getNewName();
        try {
            String arguments = this.functionIdentityArguments(database, schema, oldFunctionName, "f", entry.getSpecificName());
            String sql = "ALTER FUNCTION " + DBUtil.wrap(schema, oldFunctionName, this.getDialect());
            if (arguments != null) {
                sql += "(" + arguments + ")";
            }
            sql += " RENAME TO " + DBUtil.wrap(newFunctionName, this.getDialect());
            Connection connection = this.connection(database, null);
            Statement statement = connection.createStatement();
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 重载例程修改前，按定位标识从系统目录回读原始输入签名，
     * 供 SQL 生成器精确删除旧对象，避免同名重载相互覆盖。
     */
    private void prepareOriginalSignature(String database, DBRoutine routine, String kind) throws Exception {
        if (routine == null || this.routineOid(routine.getSpecificName()) == null) {
            return;
        }
        String signature = this.functionIdentityArguments(database, routine.getSchema(), routine.getName(),
                kind, routine.getSpecificName());
        routine.setOriginalSignature(signature);
    }

    /**
     * 例程按旧签名重建后，回写系统目录中的新 OID。
     * OpenGauss 的 DROP + CREATE 会改变 OID，必须同步更新重载标识，
     * 否则后续按旧 OID 删除/修改会落空。
     */
    private void refreshSpecificName(String database, DBRoutine routine, String kind) {
        if (routine == null || StringUtil.isBlank(routine.getSpecificName())) {
            return;
        }
        // DDL 已提交，目录回写失败不能让调用方误判保存失败
        try {
            Long oid = this.queryLatestRoutineOid(database, routine.getSchema(), routine.getName(), kind);
            if (oid != null) {
                routine.setSpecificName(String.valueOf(oid));
            }
        } catch (Exception ex) {
            JulLog.warn("refresh routine identity error", ex);
        }
    }

    /**
     * 查询同名例程中最新创建的 OID。OpenGauss 的 OID 单调递增，
     * 刚创建/重建的对象即为最大 OID，可用于回写重载定位标识。
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param name     名称
     * @param kind     f:函数，p:过程
     * @return OID，未找到时返回 null
     * @throws Exception 异常
     */
    private Long queryLatestRoutineOid(String database, String schema, String name, String kind) throws Exception {
        Connection connection = this.connection(database, null);
        String sql = """
                SELECT
                    P.OID AS "OID"
                FROM
                    PG_CATALOG.PG_PROC P
                JOIN
                    PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                WHERE
                    N.NSPNAME = ?
                AND
                    P.PRONAME = ?
                AND
                    P.PROKIND = ?
                ORDER BY
                    P.OID DESC
                LIMIT 1
                """;
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setString(1, schema);
        statement.setString(2, name);
        statement.setString(3, kind);
        ResultSet resultSet = statement.executeQuery();
        Long oid = resultSet.next() ? resultSet.getLong("OID") : null;
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return oid;
    }

    /**
     * 查询函数/过程的参数标识
     *
     * @param database     库名称
     * @param schema       模式名称
     * @param name         名称
     * @param kind         f:函数，p:过程
     * @param specificName 重载标识（pg_proc.oid），为空时取第一个
     * @return 参数标识
     * @throws Exception 异常
     */
    private String functionIdentityArguments(String database, String schema, String name, String kind,
                                             String specificName) throws Exception {
        Connection connection = this.connection(database, null);
        Long identity = this.routineOid(specificName);
        String sql = """
                SELECT
                    PG_CATALOG.PG_GET_FUNCTION_IDENTITY_ARGUMENTS(P.OID) AS "ARGUMENTS"
                FROM
                    PG_CATALOG.PG_PROC P
                JOIN
                    PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                WHERE
                    N.NSPNAME = ?
                AND
                    P.PRONAME = ?
                AND
                    P.PROKIND = ?
                """;
        if (identity != null) {
            sql += " AND P.OID = ?";
        }
        sql += " ORDER BY P.OID LIMIT 1";
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setString(1, schema);
        statement.setString(2, name);
        statement.setString(3, kind);
        if (identity != null) {
            statement.setLong(4, identity);
        }
        ResultSet resultSet = statement.executeQuery();
        String arguments = null;
        if (resultSet.next()) {
            arguments = resultSet.getString("ARGUMENTS");
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return arguments;
    }

    @Override
    public void renameProcedure(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldProcedureName = entry.getName();
        String newProcedureName = entry.getNewName();
        try {
            String arguments = this.functionIdentityArguments(database, schema, oldProcedureName, "p", entry.getSpecificName());
            String sql = "ALTER PROCEDURE " + DBUtil.wrap(schema, oldProcedureName, this.getDialect());
            if (arguments != null) {
                sql += "(" + arguments + ")";
            }
            sql += " RENAME TO " + DBUtil.wrap(newProcedureName, this.getDialect());
            Connection connection = this.connection(database, null);
            Statement statement = connection.createStatement();
            this.printSql(sql);
            statement.execute(sql);
            IOUtil.close(statement);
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
        DBFunction function = this.function(database, schema, functionName);
        ((DBRoutine) function).setSpecificName(entry.getSpecificName());
        String sql = this.showCreateFunction(function);
        try {
            sql = this.replaceRoutineName(sql, "FUNCTION", schema, newFunctionName);
            this.printSql(sql);
            Connection connection = this.connection(database, null);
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
        DBProcedure procedure = this.procedure(database, schema, procedureName);
        ((DBRoutine) procedure).setSpecificName(entry.getSpecificName());
        String sql = this.showCreateProcedure(procedure);
        try {
            sql = this.replaceRoutineName(sql, "PROCEDURE", schema, newProcedureName);
            this.printSql(sql);
            Connection connection = this.connection(database, null);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 替换函数/过程定义中的名称
     *
     * @param definition 定义
     * @param keyword    FUNCTION或PROCEDURE
     * @param schema     模式名称
     * @param newName    新名称
     * @return 结果
     */
    private String replaceRoutineName(String definition, String keyword, String schema, String newName) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        int keywordIndex = definition.toUpperCase(Locale.ROOT).indexOf(keyword + " ");
        if (keywordIndex < 0) {
            return definition;
        }
        int start = keywordIndex + keyword.length() + 1;
        int end = definition.indexOf('(', start);
        if (end < 0) {
            return definition;
        }
        String replacement = DBUtil.wrap(schema, newName, this.getDialect());
        return definition.substring(0, start) + replacement + definition.substring(end);
    }

    @Override
    public void dropFunction(DBFunction function) throws Exception {
        if (function == null || StringUtil.isBlank(function.getSchema()) || StringUtil.isBlank(function.getName())) {
            return;
        }
        String database = function.getDbName();
        try {
            String arguments = this.dropArguments(database, function.getSchema(), function.getName(), "f",
                    ((DBRoutine) function).getSpecificName(), function.getParams());
            String sql = "DROP FUNCTION IF EXISTS "
                    + DBUtil.wrap(function.getSchema(), function.getName(), this.getDialect())
                    + (StringUtil.isBlank(arguments) ? "" : "(" + arguments + ")");
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropProcedure(DBProcedure routine) throws Exception {
        if (routine == null || StringUtil.isBlank(routine.getSchema()) || StringUtil.isBlank(routine.getName())) {
            return;
        }
        String database = routine.getDbName();
        try {
            String arguments = this.dropArguments(database, routine.getSchema(), routine.getName(), "p",
                    ((DBRoutine) routine).getSpecificName(), routine.getParams());
            String sql = "DROP PROCEDURE IF EXISTS "
                    + DBUtil.wrap(routine.getSchema(), routine.getName(), this.getDialect())
                    + (StringUtil.isBlank(arguments) ? "" : "(" + arguments + ")");
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 构造删除函数/过程时使用的身份参数。优先按重载标识从系统目录读取真实签名，
     * 避免同名重载下误删；目录未命中时回退用模型参数构造。
     *
     * @param database     库名称
     * @param schema       模式名称
     * @param name         名称
     * @param kind         f:函数，p:过程
     * @param specificName 重载标识（pg_proc.oid）
     * @param params       模型参数
     * @return 身份参数，无参数时返回 null
     * @throws Exception 异常
     */
    private String dropArguments(String database, String schema, String name, String kind,
                                 String specificName, List<OpenGaussRoutineParam> params) throws Exception {
        String arguments = this.functionIdentityArguments(database, schema, name, kind, specificName);
        if (StringUtil.isNotBlank(arguments)) {
            return arguments;
        }
        if (params == null) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (OpenGaussRoutineParam param : params) {
            if (param.isDeleted() || param.isCreated()) {
                continue;
            }
            String mode = param.getMode();
            String upper = StringUtil.isBlank(mode) ? "IN" : mode.trim().toUpperCase(Locale.ROOT);
            // OUT 参数不参与 OpenGauss 例程身份
            if (upper.contains("OUT") && !upper.contains("IN")) {
                continue;
            }
            String type = param.getType();
            if (StringUtil.isBlank(type)) {
                continue;
            }
            int index = type.indexOf('(');
            if (index > 0) {
                type = type.substring(0, index).trim();
            }
            if (builder.length() > 0) {
                builder.append(", ");
            }
            if (upper.contains("VARIADIC")) {
                builder.append("VARIADIC ");
            }
            builder.append(type);
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    @Override
    public String showCreateFunction(DBFunction function) {
        String database = function.getDbName();
        String schema = function.getSchema();
        String functionName = function.getName();
        Long identity = this.routineOid(((DBRoutine) function).getSpecificName());
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        (PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID)).definition AS "DEFINITION"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PRONAME = ?
                    AND
                        P.PROKIND = 'f'
                    AND
                        NOT EXISTS (SELECT 1 FROM PG_CATALOG.PG_AGGREGATE A WHERE A.AGGFNOID = P.OID)
                    """;
            if (identity != null) {
                sql += " AND P.OID = ?";
            }
            sql += " ORDER BY P.OID LIMIT 1";
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, schema);
            stmt.setString(2, functionName);
            if (identity != null) {
                stmt.setLong(3, identity);
            }
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("DEFINITION");
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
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
        Long identity = this.routineOid(((DBRoutine) procedure).getSpecificName());
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        (PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID)).definition AS "DEFINITION"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PRONAME = ?
                    AND
                        P.PROKIND = 'p'
                    """;
            if (identity != null) {
                sql += " AND P.OID = ?";
            }
            sql += " ORDER BY P.OID LIMIT 1";
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, schema);
            stmt.setString(2, procedureName);
            if (identity != null) {
                stmt.setLong(3, identity);
            }
            ResultSet resultSet = stmt.executeQuery();
            String createDefinition = "";
            if (resultSet.next()) {
                createDefinition = resultSet.getString("DEFINITION");
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            // openGauss的pg_get_functiondef会给过程定义追加gsql结束符"/"，JDBC执行前必须去掉
            if (StringUtil.isNotBlank(createDefinition)) {
                createDefinition = createDefinition.trim().replaceFirst("/\\s*$", "").trim();
            }
            return createDefinition;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public int functionSize(String database, String schema) {
        int size = 0;
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PROKIND = 'f'
                    AND
                        P.PRORETTYPE <> 'trigger'::REGTYPE
                    AND
                        NOT EXISTS (SELECT 1 FROM PG_CATALOG.PG_AGGREGATE A WHERE A.AGGFNOID = P.OID)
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

//    @Override
//    public int insertBatch(String schema, List<String> sqlList) {
//        return this.insertBatch(schema, sqlList, false);
//    }

    @Override
    public int procedureSize(String database, String schema) {
        int size = 0;
        try {
            Connection connection = this.connection(database, null);
            String sql = """
                    SELECT
                        COUNT(*)
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
                    WHERE
                        N.NSPNAME = ?
                    AND
                        P.PROKIND = 'p'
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

    // ===== 记录 =====

    @Override
    public OpenGaussRecord selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey> param =
                (DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey>) p;
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String tableName = param.getTableName();
            // 自定义类型（枚举/域）的类型名只在所属模式下解析，必须带上 search_path
            Connection connection = this.connection(database, schema);
            OpenGaussRecordPrimaryKey primaryKey = (OpenGaussRecordPrimaryKey) param.getPrimaryKey();
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, tableName, this.getDialect()))
                    .append(" WHERE ")
                    .append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect()))
                    .append(" = ?");
            String sql = builder.toString();
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setObject(1, primaryKey.data());
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            DBColumns<OpenGaussColumn> columns = ShellOpenGaussHelper.parseColumns(resultSet);
            OpenGaussRecord record = new OpenGaussRecord(columns);
            while (resultSet.next()) {
                for (OpenGaussColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    data = ShellOpenGaussDataUtil.valueStandardization(data);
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
        DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey> param = (DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey>) p;
        String database = param.getDbName();
        long count = 0;
        try {
            Connection connection = this.connection(database, param.getSchema());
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
    public List<OpenGaussRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey> param = (DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey>) p;
        String database = param.getDbName();
        try {
            Connection connection = this.connection(database, param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), this.getDialect()));
            String filterCondition = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            if (param.hasPageControl()) {
                builder.append(" LIMIT ")
                        .append(param.getLimit())
                        .append(" OFFSET ")
                        .append(param.getStart());
            }
            String sql = builder.toString();
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            List<OpenGaussRecord> records = new ArrayList<>();
            List<OpenGaussColumn> columns;
            if (param.getColumns() != null) {
                columns = param.getColumns();
            } else {
                columns = ShellOpenGaussHelper.parseColumns(resultSet);
            }
            while (resultSet.next()) {
                OpenGaussRecord record = new OpenGaussRecord(columns, param.isReadonly());
                for (OpenGaussColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    data = ShellOpenGaussDataUtil.valueStandardization(data);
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
        String database = param.getDbName();
        try {
            DBRecordData recordData = param.getRecord();
            String tableName = DBUtil.wrap(param.getSchema(), param.getTableName(), this.getDialect());
            // 需要插入的字段
            List<String> insertColumns = new ArrayList<>();
            for (String column : recordData.columns()) {
                if (this.skipInsertColumn(recordData, column)) {
                    continue;
                }
                insertColumns.add(column);
            }
            StringBuilder builder = new StringBuilder("INSERT INTO ").append(tableName);
            if (insertColumns.isEmpty()) {
                builder.append(" DEFAULT VALUES");
            } else {
                builder.append("(");
                for (String column : insertColumns) {
                    builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
                }
                StringUtil.deleteLast(builder);
                builder.append(")");
                // GENERATED ALWAYS AS IDENTITY列写入显式值时需要OVERRIDING SYSTEM VALUE
                if (this.hasAlwaysIdentityColumn(database, param.getSchema(), param.getTableName())) {
                    builder.append(" OVERRIDING SYSTEM VALUE");
                }
                builder.append(" VALUES(");
                for (String column : insertColumns) {
                    DBColumn dbColumn = recordData.column(column);
                    builder.append(ShellOpenGaussClient.valuePlaceholder(dbColumn)).append(",");
                }
                StringUtil.deleteLast(builder);
                builder.append(")");
            }
            OpenGaussRecordPrimaryKey primaryKey = (OpenGaussRecordPrimaryKey) param.getPrimaryKey();
            // OpenGauss使用RETURNING返回自增主键
            boolean returning = primaryKey != null && primaryKey.shouldReturnData()
                    && StringUtil.isNotBlank(primaryKey.getColumnName());
            if (returning) {
                builder.append(" RETURNING ").append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect()));
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(database, param.getSchema());
            PreparedStatement statement = connection.prepareStatement(sql);
            int index = 1;
            for (String column : insertColumns) {
                DBColumn dbColumn = recordData.column(column);
                this.setParameter(statement, dbColumn, recordData.value(column), index++);
            }
            int count;
            Object newId = null;
            if (returning) {
                ResultSet resultSet = statement.executeQuery();
                if (resultSet.next()) {
                    newId = resultSet.getLong(1);
                    if (resultSet.wasNull()) {
                        newId = null;
                    }
                }
                IOUtil.close(resultSet);
                count = newId == null ? 0 : 1;
            } else {
                count = statement.executeUpdate();
            }
            // 处理自动递增值
            if (primaryKey != null) {
                // 正常主键
                if (primaryKey.shouldReturnData()) {
                    if (newId == null) {
                        newId = this.getGeneratedKeys(statement);
                    }
                } else if (primaryKey.getColumn() != null && primaryKey.getColumn().isDefaultValueSequence()) {
                    // 处理序列值
                    newId = this.getSequenceCurrVal(statement, primaryKey.getColumn());
                    primaryKey.setData(newId);
                } else {
                    // 显式指定了主键值，直接使用
                    newId = primaryKey.data();
                }
                primaryKey.setReturnData(newId);
            }
            IOUtil.close(statement);
            return count;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 插入记录时是否跳过字段
     * 序列字段、自增字段未指定值时交由数据库生成
     *
     * @param recordData 记录数据
     * @param columnName 字段名称
     * @return 结果
     */
    private boolean skipInsertColumn(DBRecordData recordData, String columnName) {
        DBColumn column = recordData.column(columnName);
        if (column != null && column.isGenerated()) {
            return true;
        }
        if (column != null && recordData.value(columnName) == null
                && ShellOpenGaussDefaultValueUtil.isUnresolvedDefault(column.getDefaultValue())) {
            // 新建行未填值且默认值是函数/表达式/复合类型（如 now()、gen_random_uuid()）时，
            // 省略该列让数据库按 DEFAULT 计算，而不是写入显式 NULL 或把表达式原文当数据写入。
            return true;
        }
        if (column != null && (column.isAutoIncrement() || column.isDefaultValueSequence())) {
            Object value = recordData.value(columnName);
            if (value == null) {
                return true;
            }
            Object defaultValue = column.getDefaultValue();
            if (defaultValue != null && StringUtil.equals(String.valueOf(value), String.valueOf(defaultValue))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordUpdateParam<?> param = (DBRecordUpdateParam<?>) p;
        try {
            int updateCount;
            String schema = param.getSchema();
            String database = param.getDbName();
            String tableName = param.getTableName();
            DBRecordData recordData = param.getUpdateRecord();
            List<String> updateColumns = new ArrayList<>();
            for (String column : recordData.columns()) {
                DBColumn dbColumn = recordData.column(column);
                if (dbColumn == null || !dbColumn.isGenerated()) {
                    updateColumns.add(column);
                }
            }
            if (updateColumns.isEmpty()) {
                return 0;
            }
            StringBuilder builder = new StringBuilder();
            builder.append("UPDATE ")
                    .append(DBUtil.wrap(schema, tableName, this.getDialect()))
                    .append(" SET ");
            for (String column : updateColumns) {
                DBColumn dbColumn = recordData.column(column);
                builder.append(DBUtil.wrap(column, this.getDialect()))
                        .append(" = ").append(ShellOpenGaussClient.valuePlaceholder(dbColumn)).append(",");
            }
            builder.deleteCharAt(builder.length() - 1);
            builder.append(" WHERE ");
            Connection connection = this.connection(database, schema);
            if (param.getPrimaryKey() == null) {
                DBRecordData originalRecordData = param.getRecord();
                // 参数
                boolean first = true;
                for (String column : originalRecordData.columns()) {
                    if (first) {
                        first = false;
                    } else {
                        builder.append(" AND ");
                    }
                    Object value = originalRecordData.value(column);
                    if (value == null) {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(" IS NULL");
                    } else {
                        DBColumn dbColumn = originalRecordData.column(column);
                        builder.append(DBUtil.wrap(column, this.getDialect()))
                                .append(" = ").append(ShellOpenGaussClient.valuePlaceholder(dbColumn));
                    }
                }
                int index = 1;
                String sql = builder.toString();
                this.printSql(sql);
                PreparedStatement statement = connection.prepareStatement(sql);
                // 设置值
                for (String colName : updateColumns) {
                    DBColumn dbColumn = recordData.column(colName);
                    this.setParameter(statement, dbColumn, recordData.value(colName), index++);
                }
                // 设置参数
                for (String colName : originalRecordData.columns()) {
                    Object value = originalRecordData.value(colName);
                    if (value != null) {
                        DBColumn dbColumn = originalRecordData.column(colName);
                        this.setParameter(statement, dbColumn, value, index++);
                    }
                }
                updateCount = DBUtil.executeUpdate(statement);
                IOUtil.close(statement);
            } else {
                OpenGaussRecordPrimaryKey primaryKey = (OpenGaussRecordPrimaryKey) param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect())).append(" = ?");
                String sql = builder.toString();
                DBUtil.printInfo(sql, recordData);
                PreparedStatement statement = connection.prepareStatement(sql);
                int index = 1;
                // 设置值
                for (String colName : updateColumns) {
                    DBColumn dbColumn = recordData.column(colName);
                    this.setParameter(statement, dbColumn, recordData.value(colName), index++);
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

    /**
     * 获取参数占位符。
     * 所有 OpenGauss 参数都显式转换为列类型，避免 jsonpath、范围类型、枚举、
     * 域类型等被 JDBC 驱动当作 character varying 处理。
     *
     * @param column 字段
     * @return 占位符
     */
    static String valuePlaceholder(DBColumn column) {
        if (column == null) {
            return "?";
        }
        String type = column.getType();
        if (StringUtil.isBlank(type)) {
            return "?";
        }
        if (column.getSize() != null && !StringUtil.contains(type, "(")) {
            // OpenGauss 中不带长度的 character 等价于 character(1)，会静默截断为单个字符。
            // 元数据把 char(n) 拆成 type=character + size=n，拼占位符时必须补回 (n)，
            // 否则新增/编辑保存后 character(n) 列只剩首字符（查询加载的行不受影响）。
            if (StringUtil.equalsAnyIgnoreCase(type, "CHARACTER", "CHAR")) {
                return "?::character(" + column.getSize() + ")";
            }
            if (StringUtil.equalsAnyIgnoreCase(type, "BIT", "BIT VARYING", "VARBIT")) {
                return "?::" + type + "(" + column.getSize() + ")";
            }
        }
        return "?::" + type;
    }

    /**
     * 设置 OpenGauss 查询参数，JSON/JSONB 必须传递 JSON 文本。
     * OpenGauss JDBC 驱动会把 Map 类型的 setObject 参数解释为 hstore。
     *
     * @param statement 预处理语句
     * @param column    字段
     * @param value     值
     * @param index     参数索引
     * @throws SQLException 异常
     */
    private void setParameter(PreparedStatement statement, DBColumn column, Object value, int index) throws SQLException {
        if (column != null && isMoneyColumn(column) && value != null) {
            // OpenGauss 没有 double precision -> money 的 cast，数值必须按 money 的文本输入格式绑定；
            // 数据库回读的 "$12.34" 本身也是文本，同样可以直接绑定。
            statement.setString(index, value instanceof Number number
                    ? new BigDecimal(number.toString()).toPlainString() : value.toString());
        } else if (column != null && column.supportBit() && value != null) {
            statement.setString(index, ShellOpenGaussDataUtil.toBitText(column, value));
        } else if (column != null && column.supportJson() && value != null) {
            statement.setString(index, ShellOpenGaussDataUtil.toJsonText(value));
        } else {
            DBUtil.setVal(statement, value, index);
        }
    }

    /**
     * 是否为 OpenGauss money 类型。
     *
     * @param column 字段
     * @return money 类型返回 {@code true}
     */
    private static boolean isMoneyColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "MONEY");
    }

    /**
     * collectTypeDependencies
     *
     * @param types 参数
     */
    private void collectTypeDependencies(List<OpenGaussTypeDefinition> types) {
        for (OpenGaussTypeDefinition type : types) {
            for (OpenGaussTypeDefinition dependency : types) {
                if (type == dependency) {
                    continue;
                }
                String dependencyName = dependency.getName().toUpperCase(Locale.ROOT);
                if (containsTypeReference(type.getCreateDefinition(), dependency.getName())
                        && !type.getDependencies().contains(dependencyName)) {
                    type.getDependencies().add(dependencyName);
                }
            }
        }
    }

    /**
     * containsTypeReference
     *
     * @param definition 定义对象
     * @param typeName 类型名称
     * @return 是否包含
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
     * sortTypes
     *
     * @param types 参数
     * @return 类型
     */
    private static List<OpenGaussTypeDefinition> sortTypes(List<OpenGaussTypeDefinition> types) {
        Map<String, OpenGaussTypeDefinition> typeMap = new LinkedHashMap<>();
        for (OpenGaussTypeDefinition type : types) {
            typeMap.put(type.getName().toUpperCase(Locale.ROOT), type);
        }
        List<OpenGaussTypeDefinition> result = new ArrayList<>(types.size());
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (OpenGaussTypeDefinition type : types) {
            sortType(type, typeMap, visited, visiting, result);
        }
        return result;
    }

    /**
     * sortType
     *
     * @param type 类型
     * @param typeMap 参数
     * @param visited 参数
     * @param visiting 参数
     * @param result 参数
     */
    private static void sortType(OpenGaussTypeDefinition type, Map<String, OpenGaussTypeDefinition> typeMap,
                                 Set<String> visited, Set<String> visiting, List<OpenGaussTypeDefinition> result) {
        String name = type.getName().toUpperCase(Locale.ROOT);
        if (visited.contains(name) || visiting.contains(name)) {
            return;
        }
        visiting.add(name);
        for (String dependency : type.getDependencies()) {
            OpenGaussTypeDefinition referenced = typeMap.get(dependency);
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
     * 查询对象
     *
     * @param connection 连接
     * @param typeId 参数
     * @return 结果
     */
    private OpenGaussRangeInfo selectRangeInfo(Connection connection, long typeId) throws SQLException {
        String sql = """
                SELECT
                    PG_CATALOG.FORMAT_TYPE(R.RNGSUBTYPE, NULL) AS SUBTYPE,
                    CASE WHEN OPC.OPCDEFAULT THEN NULL ELSE OPC.OPCNAME END AS OPC_NAME,
                    CASE WHEN OPC.OPCDEFAULT THEN NULL ELSE ONSP.NSPNAME END AS OPC_SCHEMA,
                    COLL.COLLNAME AS COLLATION_NAME,
                    COLLNS.NSPNAME AS COLLATION_SCHEMA,
                    CANON.PRONAME AS CANONICAL_NAME,
                    CANONNS.NSPNAME AS CANONICAL_SCHEMA,
                    DIFF.PRONAME AS SUBTYPE_DIFF_NAME,
                    DIFFNS.NSPNAME AS SUBTYPE_DIFF_SCHEMA
                FROM
                    PG_CATALOG.PG_RANGE R
                JOIN
                    PG_CATALOG.PG_OPCLASS OPC ON OPC.OID = R.RNGSUBOPC
                JOIN
                    PG_CATALOG.PG_NAMESPACE ONSP ON ONSP.OID = OPC.OPCNAMESPACE
                LEFT JOIN
                    PG_CATALOG.PG_COLLATION COLL ON COLL.OID = R.RNGCOLLATION
                LEFT JOIN
                    PG_CATALOG.PG_NAMESPACE COLLNS ON COLLNS.OID = COLL.COLLNAMESPACE
                LEFT JOIN
                    PG_CATALOG.PG_PROC CANON ON CANON.OID = R.RNGCANONICAL
                LEFT JOIN
                    PG_CATALOG.PG_NAMESPACE CANONNS ON CANONNS.OID = CANON.PRONAMESPACE
                LEFT JOIN
                    PG_CATALOG.PG_PROC DIFF ON DIFF.OID = R.RNGSUBDIFF
                LEFT JOIN
                    PG_CATALOG.PG_NAMESPACE DIFFNS ON DIFFNS.OID = DIFF.PRONAMESPACE
                WHERE
                    R.RNGTYPID = ?
                """;
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setLong(1, typeId);
        ResultSet resultSet = statement.executeQuery();
        OpenGaussRangeInfo range = null;
        if (resultSet.next()) {
            range = new OpenGaussRangeInfo(
                    resultSet.getString("SUBTYPE"),
                    resultSet.getString("OPC_SCHEMA"),
                    resultSet.getString("OPC_NAME"),
                    resultSet.getString("COLLATION_SCHEMA"),
                    resultSet.getString("COLLATION_NAME"),
                    resultSet.getString("CANONICAL_SCHEMA"),
                    resultSet.getString("CANONICAL_NAME"),
                    resultSet.getString("SUBTYPE_DIFF_SCHEMA"),
                    resultSet.getString("SUBTYPE_DIFF_NAME")
            );
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        if (range == null) {
            throw new SQLException("Range type info not found: " + typeId);
        }
        return range;
    }

    /**
     * 查询对象
     *
     * @param connection 连接
     * @param typeId 参数
     * @return 结果
     */
    private List<String> selectEnumLabels(Connection connection, long typeId) throws SQLException {
        List<String> labels = new ArrayList<>();
        PreparedStatement statement = connection.prepareStatement(
                "SELECT ENUMLABEL FROM PG_CATALOG.PG_ENUM WHERE ENUMTYPID = ? ORDER BY ENUMSORTORDER");
        statement.setLong(1, typeId);
        ResultSet resultSet = statement.executeQuery();
        while (resultSet.next()) {
            labels.add(resultSet.getString(1));
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return labels;
    }

    /**
     * 查询对象
     *
     * @param connection 连接
     * @param typeId 参数
     * @return 结果
     */
    private List<OpenGaussTypeConstraint> selectDomainConstraints(Connection connection, long typeId) throws SQLException {
        List<OpenGaussTypeConstraint> constraints = new ArrayList<>();
        PreparedStatement statement = connection.prepareStatement("""
                SELECT CONNAME, PG_GET_CONSTRAINTDEF(OID)
                FROM PG_CATALOG.PG_CONSTRAINT
                WHERE CONTYPID = ?
                AND CONTYPE = 'c'
                ORDER BY CONNAME
                """);
        statement.setLong(1, typeId);
        ResultSet resultSet = statement.executeQuery();
        while (resultSet.next()) {
            constraints.add(new OpenGaussTypeConstraint(resultSet.getString(1), resultSet.getString(2)));
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return constraints;
    }

    /**
     * 查询对象
     *
     * @param connection 连接
     * @param typeId 参数
     * @return 结果
     */
    private List<OpenGaussTypeAttribute> selectCompositeAttributes(Connection connection, long typeId) throws SQLException {
        List<OpenGaussTypeAttribute> attributes = new ArrayList<>();
        PreparedStatement statement = connection.prepareStatement("""
                SELECT
                    A.ATTNAME,
                    PG_CATALOG.FORMAT_TYPE(A.ATTTYPID, A.ATTTYPMOD),
                    A.ATTNOTNULL
                FROM PG_CATALOG.PG_ATTRIBUTE A
                WHERE A.ATTRELID = ?
                AND A.ATTNUM > 0
                AND NOT A.ATTISDROPPED
                ORDER BY A.ATTNUM
                """);
        statement.setLong(1, typeId);
        ResultSet resultSet = statement.executeQuery();
        while (resultSet.next()) {
            attributes.add(new OpenGaussTypeAttribute(
                    resultSet.getString(1), resultSet.getString(2), resultSet.getBoolean(3)));
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return attributes;
    }

    /**
     * OpenGaussTypeInfo
     *
     * @param name 名称
     * @param type 类型
     * @param typeId 参数
     * @param relId 参数
     * @param baseType 参数
     * @param notNull 参数
     * @param defaultValue 参数
     * @param relKind 参数
     * @return 结果
     */
    private record OpenGaussTypeInfo(String name, String type, long typeId, long relId, String baseType,
                                      boolean notNull, String defaultValue, String relKind) {
    }

    /**
     * OpenGaussRangeInfo
     *
     * @param subtype 参数
     * @param opclassSchema 参数
     * @param opclassName 参数
     * @param collationSchema 参数
     * @param collationName 参数
     * @param canonicalSchema 参数
     * @param canonicalName 参数
     * @param subtypeDiffSchema 参数
     * @param subtypeDiffName 参数
     * @return 结果
     */
    private record OpenGaussRangeInfo(String subtype, String opclassSchema, String opclassName,
                                       String collationSchema, String collationName,
                                       String canonicalSchema, String canonicalName,
                                       String subtypeDiffSchema, String subtypeDiffName) {
    }

    /**
     * OpenGaussTypeConstraint
     *
     * @param name 名称
     * @param definition 定义对象
     * @return 结果
     */
    private record OpenGaussTypeConstraint(String name, String definition) {
    }

    /**
     * OpenGaussTypeAttribute
     *
     * @param name 名称
     * @param type 类型
     * @param notNull 参数
     * @return 结果
     */
    private record OpenGaussTypeAttribute(String name, String type, boolean notNull) {
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordDeleteParam<?> param = (DBRecordDeleteParam<?>) p;
        try {
            int updateCount;
            String schema = param.getSchema();
            String database = param.getDbName();
            String tableName = param.getTableName();
            Connection connection = this.connection(database, schema);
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
                    DBColumn dbColumn = recordData.column(colName);
                    this.setParameter(statement, dbColumn, recordData.value(colName), index++);
                }
                updateCount = DBUtil.executeUpdate(statement);
            } else {
                OpenGaussRecordPrimaryKey primaryKey = (OpenGaussRecordPrimaryKey) param.getPrimaryKey();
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
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        int result = 0;
        try {
            connection = newConnection ? this.getConnManager().newConnection(database, null) : this.connection(database, schema);
            if (newConnection && StringUtil.isNotBlank(schema)) {
                connection.setSchema(schema);
            }
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            Map<String, Boolean> identityCache = new HashMap<>();
            for (String sql : sqlList) {
                String[] target = ShellOpenGaussUtil.parseInsertTarget(sql);
                if (target != null) {
                    String targetSchema = StringUtil.isBlank(target[0]) ? schema : target[0];
                    String cacheKey = targetSchema + "." + target[1];
                    Boolean alwaysIdentity = identityCache.get(cacheKey);
                    if (alwaysIdentity == null) {
                        // 必须带上 database：导入目标库可能不是连接的默认库，
                        // 否则在默认库目录里查不到该表，误判为无 ALWAYS identity 列
                        alwaysIdentity = this.hasAlwaysIdentityColumn(database, targetSchema, target[1]);
                        identityCache.put(cacheKey, alwaysIdentity);
                    }
                    if (alwaysIdentity) {
                        sql = ShellOpenGaussUtil.addOverridingSystemValue(sql);
                    }
                }
                this.printSql(sql);
                statement.addBatch(sql);
            }
            int[] results = statement.executeBatch();
            connection.commit();
            for (int i : results) {
                result += i;
            }
        } catch (Exception ex) {
            JulLog.warn("sqlList:{}", sqlList);
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
            if (connection != null) {
                if (newConnection) {
                    IOUtil.close(connection);
                } else {
                    try {
                        connection.setAutoCommit(autoCommit);
                    } catch (SQLException ex) {
                        JulLog.warn("restore autocommit error", ex);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public ShellOpenGaussExecuteResult executeSingleSql(String database, String schema, String sql) {
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        ShellOpenGaussExecuteResult result = new ShellOpenGaussExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.OPENGAUSS);
            String execSql = parser.parseSingleSql();
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // 单条语句按自动提交语义执行，兼容 CREATE DATABASE / VACUUM 等不能运行在事务块中的语句
            connection.setAutoCommit(true);
            statement = connection.createStatement();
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
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            result.setMsg(ex.getMessage());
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
        return result;
    }

//    /**
//     * 执行SQL语句
//     *
//     * @param schema 模式名称
//     * @param sql    SQL语句
//     * @return 执行结果
//     */
//    public DBQueryResults<ShellOpenGaussExecuteResult> executeSql(String schema, String sql) {
//        return this.executeSql(null, schema, sql);
//    }

    @Override
    public DBQueryResults<ShellOpenGaussExecuteResult> executeSql(String database, String schema, String sql) {
        DBQueryResults<ShellOpenGaussExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.OPENGAUSS);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // OpenGauss 的 DDL/DML 都是事务性的。查询页按 psql 的自动提交语义逐条执行，
            // 避免关闭连接时回滚未提交的 DDL/DML；用户显式写 BEGIN/COMMIT/ROLLBACK 时仍按事务执行。
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            for (String execSql : list) {
                ShellOpenGaussExecuteResult result = new ShellOpenGaussExecuteResult();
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

//    /**
//     * 执行SQL语句
//     *
//     * @param sql SQL语句
//     * @return 执行结果
//     */
//    public DBQueryResults<ShellOpenGaussExecuteResult> executeSql(String sql) {
//        return this.executeSql(null, sql);
//    }

    @Override
    public DBRawQueryResults executeSqlRaw(String name, String sql) throws Exception {
        DBRawQueryResults results = new DBRawQueryResults();
        Connection connection;
        try {
            this.printSql(sql);
            List<String> sqlList = DBSqlParser.getParser(sql, this.getDialect()).parseSql();
            // OpenGauss一个连接对应一个数据库，name仅作为schema提示，SQL中已限定schema
            connection = this.connection();
            // 原始结果集需要保持可读，且执行 DML 时不能被关闭连接回滚，因此使用自动提交
            connection.setAutoCommit(true);
            for (String execSql : sqlList) {
                Statement statement = connection.createStatement();
                try {
                    boolean hasResult = statement.execute(execSql);
                    while (true) {
                        if (hasResult) {
                            results.add(statement, statement.getResultSet());
                        }
                        if (!statement.getMoreResults(Statement.KEEP_CURRENT_RESULT) && statement.getUpdateCount() == -1) {
                            break;
                        }
                        hasResult = statement.getResultSet() != null;
                    }
                } catch (Exception ex) {
                    try {
                        statement.close();
                    } catch (Exception ignored) {
                    }
                    throw ex;
                }
            }
            return results;
        } catch (Exception ex) {
            results.close();
            throw ex;
        }
    }

//    /**
//     * 简单执行SQL
//     *
//     * @param schema 模式名称
//     * @param sql    SQL语句
//     */
//    public void executeSqlSimple(String schema, String sql) {
//        this.executeSqlSimple(null, schema, sql);
//    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            this.printSql(sql);
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // 自动提交，兼容 CREATE DATABASE / VACUUM 等不能运行在事务块中的语句
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            statement.execute(sql);
        } catch (Exception ex) {
            JulLog.warn("sql:\n{}", sql);
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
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
    }

    @Override
    public DBQueryResults<ShellOpenGaussExplainResult> explainSql(String database, String schema, String sql) {
        DBQueryResults<ShellOpenGaussExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.OPENGAUSS);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellOpenGaussExplainResult result = new ShellOpenGaussExplainResult();
                try {
                    execSql = "EXPLAIN (FORMAT TEXT) " + execSql.stripLeading();
                    result.setContent(execSql);
                    long startTime = System.nanoTime();
                    ResultSet resultSet = statement.executeQuery(execSql);
                    result.parseResult(resultSet, connection);
                    result.fillSchema(schema);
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
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            results.parseError(ex);
        }
        return results;
    }

//    /**
//     * 是否支持检查约束特性
//     *
//     * @return 支持返回true，否则返回false
//     */
//    public boolean isSupportCheckFeature() {
//        return this.isSupportFeature(DBFeature.CHECK);
//    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        Long newId = null;
        ResultSet rs = null;
        try {
            rs = statement.getGeneratedKeys();
            if (rs != null && rs.next()) {
                newId = rs.getLong(1);
                if (rs.wasNull()) {
                    newId = null;
                }
            }
        } catch (Exception ex) {
            // OpenGauss部分场景不支持getGeneratedKeys，使用lastval()兜底
            JulLog.warn("getGeneratedKeys error", ex);
        } finally {
            IOUtil.close(rs);
        }
        if (newId == null) {
            Connection connection = statement.getConnection();
            IOUtil.close(statement);
            statement = connection.createStatement();
            try {
                ResultSet resultSet = statement.executeQuery("SELECT lastval()");
                if (resultSet.next()) {
                    newId = resultSet.getLong(1);
                }
                IOUtil.close(resultSet);
            } catch (Exception ex) {
                JulLog.warn("select lastval error", ex);
            }
        }
        IOUtil.close(statement);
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
        if (column == null || !column.isDefaultValueSequence()) {
            return null;
        }
        String sequenceName = column.getSequenceName();
        if (StringUtil.isBlank(sequenceName)) {
            return null;
        }
        // 序列名称可能是schema.seq形式
        String schema = column.getSchema();
        String name = sequenceName;
        if (StringUtil.contains(sequenceName, ".")) {
            String[] arr = sequenceName.split("\\.", 2);
            schema = arr[0];
            name = arr[1];
        }
        // 去除引号
        if (schema != null) {
            schema = schema.replace("\"", "");
        }
        name = name.replace("\"", "");
        String sql;
        if (StringUtil.isBlank(schema)) {
            sql = "SELECT last_value FROM " + DBUtil.wrap(name, this.getDialect());
        } else {
            sql = "SELECT last_value FROM " + DBUtil.wrap(schema, name, this.getDialect());
        }
        this.printSql(sql);
        Connection connection = statement.getConnection();
        IOUtil.close(statement);
        statement = connection.createStatement();
        ResultSet resultSet = statement.executeQuery(sql);
        Long value = null;
        if (resultSet.next()) {
            value = resultSet.getLong(1);
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return value;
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
            Connection conn = this.connection();
            Statement stmt = conn.createStatement();
            ResultSet resultSet = stmt.executeQuery("SELECT version()");
            if (resultSet.next()) {
                product = resultSet.getString(1);
                if (product != null) {
                    product = product.replaceAll("[\\r\\n]+", " ").trim();
                }
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
        } catch (Exception e) {
            JulLog.error("Exception caught", e);
        }
        this.putProperty("product", product);
        return product;
    }

    @Override
    public String selectVersion() {
        if (this.hasProperty("version")) {
            return this.getProperty("version");
        }
        String version = "";
        try {
            Statement stmt = this.connection().createStatement();
            ResultSet resultSet = stmt.executeQuery("SHOW server_version");
            if (resultSet.next()) {
                version = resultSet.getString(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
        } catch (Exception e) {
            // 兼容SHOW不可用的场景
            try {
                Statement stmt = this.connection().createStatement();
                ResultSet resultSet = stmt.executeQuery("SELECT current_setting('server_version')");
                if (resultSet.next()) {
                    version = resultSet.getString(1);
                }
                IOUtil.close(resultSet);
                IOUtil.close(stmt);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
        this.putProperty("version", version);
        return version;
    }

    // ===== 特性 =====

    //public void dropEvent(String schema, OpenGaussEvent event) {
    //    try {
    //        String sql = "DROP EVENT " + DBUtil.wrap(event.getschema(), event.getName(), this.getDialect());
    //        this.printSql(sql);
    //        Statement statement = this.connection(null, schema).createStatement();
    //        statement.executeUpdate(sql);
    //        IOUtil.close(statement);
    //    } catch (Exception ex) {
    //        ex.printStackTrace();
    //        throw new ShellException(ex);
    //    }
    //}

    //    public void createEvent(String schema, OpenGaussEvent event) {
    //        try {
    //            String sql = OpenGaussEventCreateSqlGenerator.generateSql(event);
    //            this.printSql(sql);
    //            Statement statement = this.connection(null, schema).createStatement();
    //            statement.executeUpdate(sql);
    //            IOUtil.close(statement);
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            throw new ShellException(ex);
    //        }
    //    }
    //
    //    public void alertEvent(String schema, OpenGaussEvent event) {
    //        try {
    //            String sql = EventAlertSqlGenerator.generateSql(event);
    //            this.printSql(sql);
    //            Statement statement = this.connection(null, schema).createStatement();
    //            statement.executeUpdate(sql);
    //            IOUtil.close(statement);
    //        } catch (Exception ex) {
    //            ex.printStackTrace();
    //            throw new ShellException(ex);
    //        }
    //    }

    //    public OpenGaussEvent selectEvent(String schema, String eventName) {
    //        try {
    //            Connection connection = this.functionConnection(schema, null);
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
    //            OpenGaussEvent event = new OpenGaussEvent();
    //            while (resultSet.next()) {
    //                String expr = resultSet.getString("EXPR");
    //                String status = resultSet.getString("STATUS");
    //                String action = resultSet.getString("ACTION");
    //                event.setName(eventName);
    //                event.setStatus("TRUE".equalsIgnoreCase(status) ? "ENABLE" : "DISABLE");
    //                OpenGaussHelper.parseJobExpr(expr, event);
    //                OpenGaussHelper.parseJobAction(action, event);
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
    //            Connection connection = this.functionConnection(schema, null);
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

    //    public List<OpenGaussEvent> events(String schema) {
    //        try {
    //            Connection connection = this.functionConnection(schema, null);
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
    //            List<OpenGaussEvent> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                String name = resultSet.getString("NAME");
    //                String expr = resultSet.getString("EXPR");
    //                String status = resultSet.getString("STATUS");
    //                String action = resultSet.getString("ACTION");
    //                OpenGaussEvent event = new OpenGaussEvent();
    //                event.setName(name);
    //                event.setStatus("TRUE".equalsIgnoreCase(status) ? "ENABLE" : "DISABLE");
    //                OpenGaussHelper.parseJobExpr(expr, event);
    //                OpenGaussHelper.parseJobAction(action, event);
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
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

}
