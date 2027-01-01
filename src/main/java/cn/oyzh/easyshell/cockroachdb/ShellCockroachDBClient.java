package cn.oyzh.easyshell.cockroachdb;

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
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBCheck;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBDatabase;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBForeignKey;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBFunction;
import cn.oyzh.easyshell.cockroachdb.generator.function.CockroachDBFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.function.CockroachDBFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.procedure.CockroachDBProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.procedure.CockroachDBProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.sequence.CockroachDBSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.sequence.CockroachDBSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.table.CockroachDBTableAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.table.CockroachDBTableCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.view.CockroachDBViewAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.view.CockroachDBViewCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBIndex;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBProcedure;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecord;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordPrimaryKey;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRoutineParam;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSchema;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSequence;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTrigger;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTypeDefinition;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBView;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBViewUpdateMapping;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBExecuteResult;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBExplainResult;
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBDataUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBDefaultValueUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBUtil;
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
 * CockroachDB数据库客户端封装，提供数据库连接、表/视图/函数/过程/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBClient implements ShellBaseClient, DBClient {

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
     * 构造CockroachDB客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellCockroachDBClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.COCKROACHDB;
    }

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellCockroachDBConnManager();
        }
        return this.connManager;
    }

    /**
     * 获取配置的默认库名称
     * <p>
     * CockroachDB 一个连接对应一个库，配置中的库即为默认库。
     *
     * @return 库名称
     */
    public String defaultDatabase() {
        if (this.connManager instanceof ShellCockroachDBConnManager manager) {
            return manager.defaultDatabase();
        }
        String database = this.shellConnect == null ? null : this.shellConnect.getDatabase();
        return StringUtil.isBlank(database) ? "defaultdb" : database;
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
            JulLog.warn("CockroachDB client close error.", ex);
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
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "COCKROACHDB");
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
            connConfig.setSocketFactory(ShellCockroachDBProxySocketFactory.class.getName());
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
            JulLog.warn("CockroachDB operation failed", ex);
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
            JulLog.warn("CockroachDB client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<CockroachDBDatabase> selectDatabases() {
        List<CockroachDBDatabase> list = new ArrayList<>();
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
                CockroachDBDatabase database = new CockroachDBDatabase();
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
            throw new ShellException(ex);
        }
        return list;
    }

    @Override
    public List<CockroachDBSchema> selectSchemas(String database) {
        try {
            Statement statement = this.connection(database, null).createStatement();
            List<CockroachDBSchema> list = new ArrayList<>();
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
                        NSPNAME NOT IN ('pg_catalog', 'information_schema', 'sys', 'sys_catalog', 'sysaudit', 'sysmac', 'src_restrict', 'kdb_schedule', 'perf', 'anon', 'dbms_job', 'dbms_scheduler', 'sys_hm', 'xlog_record_read', 'pg_bitmapindex')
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
                CockroachDBSchema schema = new CockroachDBSchema();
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
            throw new ShellException(ex);
        }
    }

    @Override
    public CockroachDBDatabase database(String name) {
        CockroachDBDatabase database = new CockroachDBDatabase();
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
//    public CockroachDBSchema schema(String schema) {
//        return this.schema(null, schema);
//    }

    @Override
    public CockroachDBSchema schema(String database, String schema) {
        try {
            CockroachDBSchema dbSchema = new CockroachDBSchema();
            dbSchema.setName(schema);
            dbSchema.setDbName(database);
            return dbSchema;
        } catch (Exception ex) {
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
            throw new ShellException(ex);
        }
    }

    @Override
    public DBDatabase newDatabase() {
        return new CockroachDBDatabase();
    }

    @Override
    public DBSchema newSchema() {
        return new CockroachDBSchema();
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
        CockroachDBDatabase db = (CockroachDBDatabase) database;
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
            connection = this.databaseDdlConnection();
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
        CockroachDBDatabase db = (CockroachDBDatabase) database;
        Connection connection = null;
        Statement statement = null;
        try {
            connection = this.databaseDdlConnection();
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
            statement = this.databaseDdlConnection().createStatement();
            statement.executeUpdate(sql);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
        }
    }

    /**
     * 获取库级 DDL 使用的连接。
     * CockroachDB 允许在任意数据库连接上执行 CREATE/ALTER/DROP DATABASE，直接复用当前连接即可。
     */
    private Connection databaseDdlConnection() throws Exception {
        return this.connection();
    }

    /**
     * 关闭指定库的连接
     *
     * @param name 库名称
     */
    public void closeDatabase(String name) {
        if (this.connManager instanceof ShellCockroachDBConnManager manager) {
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
    //    public CockroachDBTable selectTableSimple(String database, String schema, String tableName) {
    //        DBTableSelectParam param = new DBTableSelectParam(database, schema);
    //        param.setFull(false);
    //        param.setDbName(database);
    //        param.setSchema(schema);
    //        param.setTableName(tableName);
    //        return this.selectTable(param);
    //    }

    @Override
    public CockroachDBTable selectTable(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String database = entry.getDbName();
            String tableName = entry.getTableName();
        try {
            CockroachDBTable table = new CockroachDBTable();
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
    //    public List<CockroachDBTable> selectTablesSimple(String database, String schema) {
    //        DBTableSelectParam param = new DBTableSelectParam(database, schema);
    //        param.setFull(false);
    //        param.setDbName(database);
    //        param.setSchema(schema);
    //        return this.selectTables(param);
    //    }

    @Override
    public List<CockroachDBTable> selectTables(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String database = entry.getDbName();
            String tableNameFilter = entry.getTableName();
        try {
            List<CockroachDBTable> tables = new ArrayList<>();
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
                CockroachDBTable table = new CockroachDBTable();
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
                for (CockroachDBTable table : tables) {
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
            List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, CockroachDBTableCreateSqlGenerator.class);
            for (String sqlStr : sqlList) {
                this.printSql(sqlStr);
                statement.executeUpdate(sqlStr);
            }
            connection.commit();
        } catch (Exception ex) {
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
            List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, CockroachDBTableAlertSqlGenerator.class);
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
            throw new ShellException(ex);
        }
        return newTableName;
    }

    /**
     * 为新克隆表中的SERIAL列重建独立序列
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
        List<CockroachDBColumn> columns = this.selectColumns(param);
        for (CockroachDBColumn column : columns) {
            String serialType = column.getSerialType();
            if (serialType == null) {
                continue;
            }
            String targetColumn = DBUtil.wrap(column.getName(), this.getDialect());
            String targetFullName = DBUtil.wrap(schema, targetTable, this.getDialect());
            String dropDefault = "ALTER TABLE " + targetFullName
                    + " ALTER COLUMN " + targetColumn + " DROP DEFAULT;";
            this.printSql(dropDefault);
            statement.execute(dropDefault);
            String physicalType = ShellCockroachDBColumnUtil.serialBaseType(serialType);
            for (String sql : ShellCockroachDBUtil.buildSerialColumnSql(
                    schema, targetTable, column.getName(), physicalType)) {
                this.printSql(sql);
                statement.execute(sql);
            }
        }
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
                    PG_CATALOG.PG_ATTRIBUTE A
                JOIN
                    PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                JOIN
                    PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                WHERE
                    N.NSPNAME = ?
                AND
                    C.RELNAME = ?
                AND
                    A.ATTIDENTITY = 'a'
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
            throw new ShellException(ex);
        }
    }

    @Override
    public void truncateTable(DBTable object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Connection connection = this.connection(database, null);
            Statement statement = connection.createStatement();
            // CockroachDB 不支持 TRUNCATE ... RESTART IDENTITY，先截断再逐个重置身份列序列
            String sql = "TRUNCATE TABLE " + DBUtil.wrap(schema, tableName, this.getDialect());
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            this.resetIdentitySequences(connection, schema, tableName);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 重置表身份列的序列，等价于 PostgreSQL 的 TRUNCATE ... RESTART IDENTITY。
     *
     * @param connection 当前连接
     * @param schema     模式名称
     * @param tableName  表名称
     * @throws Exception 异常
     */
    private void resetIdentitySequences(Connection connection, String schema, String tableName) throws Exception {
        String qualifiedTable = DBUtil.wrap(schema, tableName, this.getDialect());
        String sql = """
                SELECT A.ATTNAME AS "Column_name"
                FROM PG_CATALOG.PG_ATTRIBUTE A
                JOIN PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                JOIN PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                WHERE N.NSPNAME = ?
                  AND C.RELNAME = ?
                  AND A.ATTNUM > 0
                  AND NOT A.ATTISDROPPED
                  AND A.ATTIDENTITY IN ('a', 'd')
                ORDER BY A.ATTNUM
                """;
        List<String> columns = new ArrayList<>();
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, schema);
            query.setString(2, tableName);
            try (ResultSet resultSet = query.executeQuery()) {
                while (resultSet.next()) {
                    columns.add(resultSet.getString("Column_name"));
                }
            }
        }
        for (String column : columns) {
            String resetSql = "SELECT SETVAL(PG_CATALOG.PG_GET_SERIAL_SEQUENCE(?, ?), 1, false)";
            try (PreparedStatement reset = connection.prepareStatement(resetSql)) {
                reset.setString(1, qualifiedTable);
                reset.setString(2, column);
                this.printSql(resetSql);
                reset.executeQuery();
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
                        A.ATTIDENTITY AS "IDENTITY",
                        A.ATTGENERATED AS "GENERATED",
                        PG_CATALOG.COL_DESCRIPTION(A.ATTRELID, A.ATTNUM) AS "Comment"
                    FROM
                        PG_CATALOG.PG_ATTRIBUTE A
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_ATTRDEF AD ON AD.ADRELID = A.ATTRELID AND AD.ADNUM = A.ATTNUM
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        A.ATTNUM > 0
                    AND
                        NOT A.ATTISDROPPED
                    AND
                        NOT A.ATTISHIDDEN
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
                String generated = resultSet.getString("GENERATED");
                String comment = resultSet.getString("Comment");
                boolean generatedColumn = StringUtil.isNotBlank(generated);
                boolean identityColumn = StringUtil.isNotBlank(identity);
                StringBuilder builder = new StringBuilder("  ");
                builder.append(DBUtil.wrap(field, this.getDialect()))
                        .append(" ").append(type);
                if (generatedColumn) {
                    builder.append(" GENERATED ALWAYS AS (").append(defaultValue).append(") ")
                            .append(this.generatedStorage(generated));
                } else if (StringUtil.isNotBlank(defaultValue) && !identityColumn) {
                    // CockroachDB exposes the backing nextval default on identity columns as well;
                    // emitting both DEFAULT and GENERATED AS IDENTITY makes CREATE TABLE fail.
                    builder.append(" DEFAULT ").append(defaultValue);
                }
                if (notNull) {
                    builder.append(" NOT NULL");
                }
                if (!generatedColumn && StringUtil.equalsIgnoreCase(identity, "a")) {
                    builder.append(" GENERATED ALWAYS AS IDENTITY");
                } else if (!generatedColumn && StringUtil.equalsIgnoreCase(identity, "d")) {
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
                    FROM
                        PG_CATALOG.PG_CONSTRAINT CON
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = CON.CONRELID AND A.ATTNUM = ANY(CON.CONKEY)
                        AND NOT A.ATTISHIDDEN
                    WHERE
                        CON.CONTYPE = 'p'
                    AND
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    ORDER BY
                        ARRAY_POSITION(CON.CONKEY, A.ATTNUM)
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
                    FROM
                        PG_CATALOG.PG_CONSTRAINT CON
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = CON.CONRELID AND A.ATTNUM = ANY(CON.CONKEY)
                    WHERE
                        CON.CONTYPE = 'u'
                    AND
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    ORDER BY
                        CON.CONNAME, ARRAY_POSITION(CON.CONKEY, A.ATTNUM)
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
            List<CockroachDBForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(database, schema, tableName));
            if (foreignKeys != null) {
                for (CockroachDBForeignKey foreignKey : foreignKeys) {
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
            List<CockroachDBCheck> checks = this.selectChecks(new DBCheckSelectParam(database, schema, tableName));
            if (checks != null) {
                for (CockroachDBCheck check : checks) {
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
            List<CockroachDBIndex> indexes = this.selectIndexes(this.indexesParam(database, schema, tableName));
            if (indexes != null) {
                for (CockroachDBIndex index : indexes) {
                    if (index == null || CollectionUtil.isEmpty(index.getColumns())) {
                        continue;
                    }
                    if (StringUtil.equalsIgnoreCase(index.getMethod(), "INVERTED")) {
                        builder.append("\n\nCREATE INVERTED INDEX ").append(DBUtil.wrap(index.getName(), this.getDialect()))
                                .append(" ON ").append(fullName);
                    } else {
                        builder.append("\n\nCREATE ");
                        if (index.isUnique()) {
                            builder.append("UNIQUE ");
                        }
                        builder.append("INDEX ").append(DBUtil.wrap(index.getName(), this.getDialect()))
                                .append(" ON ").append(fullName);
                        if (StringUtil.isNotBlank(index.getMethod())) {
                            builder.append(" USING ").append(index.getMethod());
                        }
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
//    public CockroachDBView selectViewSimple(String database, String schema, String viewName) {
//        DBViewSelectParam param = new DBViewSelectParam(database, schema, viewName);
//        param.setFull(false);
//        param.setDbName(database);
//        param.setSchema(schema);
//        param.setViewName(viewName);
//        return this.selectView(param);
//    }

    @Override
    public CockroachDBView selectView(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String database = entry.getDbName();
            String viewName = entry.getViewName();
        try {
            String sql;
            sql = """
                    SELECT
                        C.RELNAME AS "VIEW_NAME",
                        CASE WHEN PG_CATALOG.PG_RELATION_IS_UPDATABLE(C.OID, TRUE) <> 0 THEN 'N' ELSE 'Y' END AS "READ_ONLY",
                        V.VIEW_DEFINITION AS "DEFINITION",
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
            CockroachDBView view = new CockroachDBView();
            while (resultSet.next()) {
                String name = resultSet.getString("VIEW_NAME");
                String readOnly = resultSet.getString("READ_ONLY");
                String definition = resultSet.getString("DEFINITION");
                String securityInvoker = resultSet.getString("SECURITY_INVOKER");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (readOnly == null) {
                    readOnly = ShellCockroachDBHelper.getViewReadOnly(connection, schema, viewName);
                }
                if (readOnly == null) {
                    // CockroachDB视图默认不可更新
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
//    public List<CockroachDBView> selectViewsSimple(String database, String schema) {
//        DBViewSelectParam param = new DBViewSelectParam(database, schema, null);
//        param.setFull(false);
//        param.setDbName(database);
//        param.setSchema(schema);
//        return this.selectViews(param);
//    }

    @Override
    public List<CockroachDBView> selectViews(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String database = entry.getDbName();
            String viewName = entry.getViewName();
        try {
            List<CockroachDBView> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        C.RELNAME AS "VIEW_NAME",
                        CASE WHEN PG_CATALOG.PG_RELATION_IS_UPDATABLE(C.OID, TRUE) <> 0 THEN 'N' ELSE 'Y' END AS "READ_ONLY",
                        V.VIEW_DEFINITION AS "DEFINITION",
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
                CockroachDBView view = new CockroachDBView();
                String name = resultSet.getString("VIEW_NAME");
                String readOnly = resultSet.getString("READ_ONLY");
                String definition = resultSet.getString("DEFINITION");
                String securityInvoker = resultSet.getString("SECURITY_INVOKER");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (readOnly == null) {
                    readOnly = ShellCockroachDBHelper.getViewReadOnly(connection, schema, name);
                }
                if (readOnly == null) {
                    // CockroachDB视图默认不可更新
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
                for (CockroachDBView view : list) {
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
            throw new ShellException(ex);
        }
    }

    /**
     * 解析简单视图到基表的更新映射。
     * <p>
     * CockroachDB 视图不可直接执行 INSERT/UPDATE/DELETE，只有单个基表纯字段投影
     * 的简单视图可以映射到基表编辑；连接、聚合、去重、子查询、计算主键或跨模式
     * 引用的视图返回 null，记录页保持只读。
     *
     * @param dbName      库名
     * @param schema      模式
     * @param viewName    视图名
     * @param viewColumns 视图字段
     * @return 更新映射；非简单可更新视图返回 null
     */
    public CockroachDBViewUpdateMapping viewUpdateMapping(String dbName, String schema, String viewName, DBColumns<?> viewColumns) {
        try {
            String definition = this.selectViewDefinition(dbName, schema, viewName);
            return this.resolveViewUpdateMapping(dbName, schema, definition, viewColumns);
        } catch (Exception ex) {
            JulLog.debug("Resolve CockroachDB view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    private String selectViewDefinition(String dbName, String schema, String viewName) throws Exception {
        String sql = "SELECT view_definition FROM information_schema.views WHERE table_schema = ? AND table_name = ?";
        try (PreparedStatement ps = this.connection(dbName, null).prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, viewName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? StringUtil.blankToDefault(rs.getString(1), "").trim() : null;
            }
        }
    }

    private CockroachDBViewUpdateMapping resolveViewUpdateMapping(String dbName, String schema, String definition, DBColumns<?> viewColumns) {
        if (StringUtil.isBlank(schema) || StringUtil.isBlank(definition) || CollectionUtil.isEmpty(viewColumns)) {
            return null;
        }
        CockroachDBSqlUtil.ViewQuery query = CockroachDBSqlUtil.parseSimpleView(definition);
        if (query == null || StringUtil.isBlank(query.table())) {
            return null;
        }
        String sourceSchema = StringUtil.blankToDefault(query.schema(), schema);
        if (!StringUtil.equalsIgnoreCase(sourceSchema, schema)) {
            return null;
        }
        if (!this.isBaseTable(dbName, schema, query.table())) {
            return null;
        }
        List<CockroachDBColumn> sourceColumns = this.selectColumns(new DBColumnSelectParam(dbName, schema, query.table()));
        if (CollectionUtil.isEmpty(sourceColumns)) {
            return null;
        }
        List<CockroachDBColumn> primaryKeys = sourceColumns.stream()
                .filter(DBColumn::isPrimaryKey)
                .toList();
        // 当前记录编辑器按单主键定位，复合主键视图保持只读以避免误更新多行。
        if (primaryKeys.size() != 1 || primaryKeys.get(0).isGenerated()) {
            return null;
        }
        Map<String, String> mappings = new LinkedHashMap<>();
        Map<String, String> virtualColumns = new LinkedHashMap<>();
        List<String> expressions = query.projections();
        if (expressions.size() == 1 && CockroachDBSqlUtil.isWildcardProjection(expressions.get(0))) {
            if (sourceColumns.size() != viewColumns.size()) {
                return null;
            }
            for (int i = 0; i < sourceColumns.size(); i++) {
                DBColumn viewColumn = viewColumns.get(i);
                CockroachDBColumn sourceColumn = sourceColumns.get(i);
                if (!StringUtil.equalsIgnoreCase(viewColumn.getName(), sourceColumn.getName())) {
                    return null;
                }
                if (sourceColumn.isGenerated()) {
                    virtualColumns.put(viewColumn.getName(), StringUtil.blankToDefault(
                            sourceColumn.getGeneratedExpression(), sourceColumn.getName()));
                } else {
                    mappings.put(viewColumn.getName(), sourceColumn.getName());
                }
            }
        } else {
            if (expressions.size() != viewColumns.size()) {
                return null;
            }
            for (int i = 0; i < expressions.size(); i++) {
                DBColumn viewColumn = viewColumns.get(i);
                String expression = expressions.get(i).trim();
                String sourceName = CockroachDBSqlUtil.projectionSourceColumn(expression);
                CockroachDBColumn sourceColumn = findColumn(sourceColumns, sourceName);
                if (sourceColumn == null) {
                    if (containsKeyIgnoreCase(mappings, viewColumn.getName())
                            || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                        return null;
                    }
                    virtualColumns.put(viewColumn.getName(), expression);
                } else if (sourceColumn.isGenerated()) {
                    if (containsKeyIgnoreCase(mappings, viewColumn.getName())
                            || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                        return null;
                    }
                    virtualColumns.put(viewColumn.getName(), StringUtil.blankToDefault(
                            sourceColumn.getGeneratedExpression(), expression));
                } else if (containsKeyIgnoreCase(mappings, viewColumn.getName())
                        || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())
                        || containsValueIgnoreCase(mappings, sourceColumn.getName())) {
                    return null;
                } else {
                    mappings.put(viewColumn.getName(), sourceColumn.getName());
                }
            }
        }
        if (mappings.size() + virtualColumns.size() != viewColumns.size()) {
            return null;
        }
        if (!containsValueIgnoreCase(mappings, primaryKeys.get(0).getName())) {
            return null;
        }
        return new CockroachDBViewUpdateMapping(query.table(), mappings, virtualColumns, primaryKeys.get(0).getName());
    }

    private boolean isBaseTable(String dbName, String schema, String table) {
        String sql = "SELECT table_type FROM information_schema.tables WHERE table_schema = ? AND table_name = ?";
        try (PreparedStatement ps = this.connection(dbName, null).prepareStatement(sql)) {
            ps.setString(1, schema);
            ps.setString(2, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && "BASE TABLE".equalsIgnoreCase(rs.getString(1));
            }
        } catch (Exception ex) {
            return false;
        }
    }

    private static CockroachDBColumn findColumn(List<CockroachDBColumn> columns, String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return columns.stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), name))
                .findFirst()
                .orElse(null);
    }

    private static boolean containsKeyIgnoreCase(Map<String, String> values, String key) {
        if (StringUtil.isBlank(key)) {
            return false;
        }
        return values.keySet().stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, key));
    }

    private static boolean containsValueIgnoreCase(Map<String, String> values, String value) {
        if (StringUtil.isBlank(value)) {
            return false;
        }
        return values.values().stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, value));
    }

    @Override
    public List<CockroachDBColumn> viewColumns(DBColumnSelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String viewName = param.getTableName();
        try {
            DBColumns<CockroachDBColumn> columns = new DBColumns<>();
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
                        A.ATTIDENTITY AS "IDENTITY",
                        A.ATTGENERATED AS "GENERATED"
                    FROM
                        PG_CATALOG.PG_ATTRIBUTE A
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.OID = A.ATTRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    LEFT JOIN
                        PG_CATALOG.PG_ATTRDEF AD ON AD.ADRELID = A.ATTRELID AND AD.ADNUM = A.ATTNUM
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
                boolean nextValDefault = this.isNextValDefault(def == null ? null : def.toString());
                boolean autoIncrement = StringUtil.isNotBlank(identity) || nextValDefault;
                String serialType = StringUtil.isBlank(identity) && nextValDefault
                        ? ShellCockroachDBColumnUtil.serialTypeFor(type)
                        : null;
                CockroachDBColumn column = new CockroachDBColumn();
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
                column.setGenerated(StringUtil.isNotBlank(generated));
                if (serialType != null) {
                    column.setAutoIncrementType(serialType);
                }
                columns.add(column);
            }
            IOUtil.close(resultSet);
            // CockroachDB 的视图不支持 INSERT/UPDATE，不能继承基表主键与序列默认值，
            // 否则记录页会误判视图可编辑并生成必然失败的写入语句
            // this.initViewInheritedColumns(database, connection, schema, viewName, columns);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<CockroachDBRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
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
            List<CockroachDBRecord> records = new ArrayList<>();
            boolean updatable = ShellCockroachDBHelper.isViewUpdatable(connection, schema, viewName);
            DBColumns<CockroachDBColumn> recordColumns = CollectionUtil.isEmpty(columns)
                    ? new DBColumns<>(this.viewColumns(new DBColumnSelectParam(database, schema, viewName)))
                    : DBColumns.of(columns);
            for (CockroachDBColumn column : recordColumns) {
                column.setTableName(viewName);
            }
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                DBUtil.printMetaData(resultSet);
                while (resultSet.next()) {
                    CockroachDBRecord record = new CockroachDBRecord(recordColumns, !updatable);
                    for (CockroachDBColumn column : recordColumns) {
                        Object data = resultSet.getObject(column.getName());
                        data = ShellCockroachDBDataUtil.valueStandardization(data);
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
            List<String> sqlList = DBViewCreateSqlGenerator.generateSql(param, CockroachDBViewCreateSqlGenerator.class);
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
            List<String> sqlList = DBViewAlertSqlGenerator.generateSql(param, CockroachDBViewAlertSqlGenerator.class);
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
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropView(DBView p) {
        CockroachDBView view = (CockroachDBView) p;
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
                        V.VIEW_DEFINITION AS "DEFINITION",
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
            throw new ShellException(ex);
        }
    }

    /**
     * 从简单视图的唯一基表继承列元数据。
     * <p>
     * CockroachDB 视图自身没有主键、序列默认值和生成列定义，且视图不可自动更新；
     * 这里通过视图重写规则确认唯一基表，再按查询树中的输出列/基表列映射补齐列元数据。
     * </p>
     *
     * @param database    数据库名称
     * @param connection  当前连接
     * @param schema      模式名称
     * @param viewName    视图名称
     * @param viewColumns 视图字段列表
     */
    private void initViewInheritedColumns(String database, Connection connection, String schema, String viewName,
                                          DBColumns<CockroachDBColumn> viewColumns) {
        try {
            Long baseTableOid = this.findSingleViewBaseTableOid(connection, schema, viewName);
            if (baseTableOid == null) {
                return;
            }

            String baseSchema;
            String baseTableName;
            String baseTableSql = """
                    SELECT
                        N.NSPNAME AS "BASE_SCHEMA",
                        C.RELNAME AS "BASE_TABLE"
                    FROM
                        PG_CATALOG.PG_CLASS C
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE
                    WHERE
                        C.OID = ?
                    """;
            try (PreparedStatement statement = connection.prepareStatement(baseTableSql)) {
                statement.setLong(1, baseTableOid);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return;
                    }
                    baseSchema = resultSet.getString("BASE_SCHEMA");
                    baseTableName = resultSet.getString("BASE_TABLE");
                }
            }

            Map<Integer, Integer> columnMapping =
                    this.findViewBaseColumnMapping(connection, schema, viewName, baseTableOid);
            List<CockroachDBColumn> baseColumns =
                    this.selectColumns(new DBColumnSelectParam(database, baseSchema, baseTableName));
            Map<Integer, CockroachDBColumn> baseByPosition = new HashMap<>();
            Map<String, CockroachDBColumn> baseByName = new HashMap<>();
            for (CockroachDBColumn baseColumn : baseColumns) {
                if (baseColumn.getPosition() != null) {
                    baseByPosition.put(baseColumn.getPosition(), baseColumn);
                }
                if (StringUtil.isNotBlank(baseColumn.getName())) {
                    baseByName.put(baseColumn.getName().toLowerCase(Locale.ROOT), baseColumn);
                }
            }

            for (CockroachDBColumn viewColumn : viewColumns) {
                CockroachDBColumn baseColumn = null;
                Integer basePosition = columnMapping.get(viewColumn.getPosition());
                if (basePosition != null) {
                    baseColumn = baseByPosition.get(basePosition);
                }
                if (baseColumn == null && StringUtil.isNotBlank(viewColumn.getName())) {
                    baseColumn = baseByName.get(viewColumn.getName().toLowerCase(Locale.ROOT));
                }
                if (baseColumn == null) {
                    continue;
                }

                if (baseColumn.isPrimaryKey()) {
                    viewColumn.setPrimaryKey(true);
                }
                if (baseColumn.isAutoIncrement()) {
                    viewColumn.setAutoIncrement(true);
                    if (StringUtil.isNotBlank(baseColumn.getAutoIncrementType())) {
                        viewColumn.setAutoIncrementType(baseColumn.getAutoIncrementType());
                    }
                    if (StringUtil.isNotBlank(baseColumn.getAutoIncrementSequenceName())) {
                        viewColumn.setAutoIncrementSequenceName(baseColumn.getAutoIncrementSequenceName());
                    }
                }
                if (baseColumn.getDefaultValue() != null) {
                    viewColumn.setDefaultValue(baseColumn.getDefaultValue());
                }
                if (baseColumn.isGenerated()) {
                    viewColumn.setGenerated(true);
                    viewColumn.setGeneratedExpression(baseColumn.getGeneratedExpression());
                    viewColumn.setGeneratedStorage(baseColumn.getGeneratedStorage());
                }
            }
        } catch (Exception ex) {
            // 元数据继承失败不能阻断视图数据浏览；未识别的复杂视图保持原有行为。
            JulLog.warn("init CockroachDB view inherited columns error, view: {}.{}", schema, viewName, ex);
        }
    }

    /**
     * 查询简单视图依赖的唯一物理基表 OID。
     * JOIN、多表、聚合等无法唯一映射时返回 {@code null}。
     */
    private Long findSingleViewBaseTableOid(Connection connection, String schema, String viewName) throws SQLException {
        String sql = """
                SELECT DISTINCT
                    BT.OID AS "BASE_TABLE_OID"
                FROM
                    PG_CATALOG.PG_REWRITE R
                JOIN
                    PG_CATALOG.PG_CLASS V ON V.OID = R.EV_CLASS
                JOIN
                    PG_CATALOG.PG_NAMESPACE VN ON VN.OID = V.RELNAMESPACE
                JOIN
                    PG_CATALOG.PG_DEPEND D ON D.OBJID = R.OID
                JOIN
                    PG_CATALOG.PG_CLASS BT ON BT.OID = D.REFOBJID
                        AND BT.RELKIND IN ('r', 'p')
                WHERE
                    VN.NSPNAME = ?
                AND
                    V.RELNAME = ?
                AND
                    R.RULENAME = '_RETURN'
                AND
                    D.REFOBJSUBID > 0
                """;
        Set<Long> baseTableOids = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    baseTableOids.add(resultSet.getLong("BASE_TABLE_OID"));
                }
            }
        }
        return baseTableOids.size() == 1 ? baseTableOids.iterator().next() : null;
    }

    /**
     * 从视图重写查询树中解析输出列 attnum 到基表列 attnum 的映射。
     * 查询树中的 TARGETENTRY 保留了 {@code :resno}、{@code :resorigtbl} 和 {@code :resorigcol}，
     * 因此可以识别 {@code base_column AS view_alias} 形式的简单投影。
     */
    private Map<Integer, Integer> findViewBaseColumnMapping(Connection connection, String schema, String viewName,
                                                             Long baseTableOid) throws SQLException {
        String sql = """
                SELECT
                    R.EV_ACTION AS "EV_ACTION"
                FROM
                    PG_CATALOG.PG_REWRITE R
                JOIN
                    PG_CATALOG.PG_CLASS V ON V.OID = R.EV_CLASS
                JOIN
                    PG_CATALOG.PG_NAMESPACE N ON N.OID = V.RELNAMESPACE
                WHERE
                    N.NSPNAME = ?
                AND
                    V.RELNAME = ?
                AND
                    R.RULENAME = '_RETURN'
                LIMIT 1
                """;
        String action = null;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    action = resultSet.getString("EV_ACTION");
                }
            }
        }
        if (StringUtil.isBlank(action)) {
            return Map.of();
        }

        Map<Integer, Integer> mapping = new HashMap<>();
        int flags = Pattern.DOTALL | Pattern.CASE_INSENSITIVE;
        Pattern targetEntryPattern = Pattern.compile("\\{TARGETENTRY\\b(.*?):RESJUNK\\b", flags);
        Pattern resnoPattern = Pattern.compile(":RESNO\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
        Pattern originTablePattern = Pattern.compile(":RESORIGTBL\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
        Pattern originColumnPattern = Pattern.compile(":RESORIGCOL\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
        Matcher entries = targetEntryPattern.matcher(action);
        while (entries.find()) {
            String entry = entries.group(1);
            Integer resno = findFirstInt(entry, resnoPattern);
            Integer originTable = findFirstInt(entry, originTablePattern);
            Integer originColumn = findFirstInt(entry, originColumnPattern);
            if (resno != null && originTable != null && originColumn != null
                    && baseTableOid.longValue() == originTable.longValue() && originColumn > 0) {
                mapping.put(resno, originColumn);
            }
        }
        return mapping;
    }

    private Integer findFirstInt(String text, Pattern pattern) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : null;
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
            throw new ShellException(ex);
        }
        return size;
    }

    // ===== 字段 =====

    //    public List<CockroachDBTable> selectTablesSimple(String schema) {
    //        try {
    //            List<CockroachDBTable> tables = new ArrayList<>();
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
    //                CockroachDBTable table = new CockroachDBTable();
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
    public List<CockroachDBColumn> selectColumns(DBColumnSelectParam param) {
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String tableName = param.getTableName();
            DBColumns<CockroachDBColumn> columns = new DBColumns<>();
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
                        A.ATTIDENTITY AS "IDENTITY",
                        A.ATTGENERATED AS "GENERATED",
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
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        A.ATTNUM > 0
                    AND
                        NOT A.ATTISDROPPED
                    AND
                        NOT A.ATTISHIDDEN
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
                String generated = resultSet.getString("GENERATED");
                String serialSequence = resultSet.getString("SERIAL_SEQUENCE");
                // 生成列：pg_attribute.attgenerated 为 s（STORED）或 v（VIRTUAL），表达式存在 pg_attrdef 中
                boolean generatedColumn = StringUtil.isNotBlank(generated);
                String generatedExpression = generatedColumn && def != null ? def.toString() : null;
                // 自动递增
                boolean nextValDefault = !generatedColumn && this.isNextValDefault(def == null ? null : def.toString());
                boolean autoIncrement = StringUtil.isNotBlank(identity) || nextValDefault;
                String serialType = StringUtil.isBlank(identity) && nextValDefault
                        ? ShellCockroachDBColumnUtil.serialTypeFor(type)
                        : null;
                CockroachDBColumn column = new CockroachDBColumn();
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
                    column.setGeneratedStorage(this.generatedStorage(generated));
                    // 补齐虚拟列标记并清理与生成列互斥的属性
                    column.normalizeGeneratedAttributes();
                }
                if (StringUtil.equalsIgnoreCase(identity, "a")) {
                    column.setAutoIncrementType("GENERATED ALWAYS");
                } else if (serialType != null) {
                    column.setAutoIncrementType(serialType);
                } else if (StringUtil.isNotBlank(identity) || autoIncrement) {
                    column.setAutoIncrementType("GENERATED BY DEFAULT");
                }
                columns.add(column);
            }
            IOUtil.close(resultSet);
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, tableName, columns);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 解析字段类型，提取类型名称、长度和小数位
     *
     * @param column     字段
     * @param columnType 完整类型，如character varying(255)、numeric(10,2)
     */
    private void parseColumnType(CockroachDBColumn column, String columnType) {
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
        if (defaultValue == null) {
            return false;
        }
        String value = defaultValue.trim();
        // CockroachDB 的 SERIAL/SERIAL4/SERIAL8 列默认值为 unique_rowid()，由服务端生成递增主键
        return StringUtil.startWithIgnoreCase(value, "nextval(")
                || StringUtil.equalsIgnoreCase(value, "unique_rowid()");
    }

    /**
     * 解析生成列的存储方式。
     * <p>
     * {@code pg_attribute.attgenerated} 的取值：{@code s} 表示 STORED，{@code v} 表示 VIRTUAL（CockroachDB 18 起）。
     *
     * @param generated 元数据中的生成列标记
     * @return 存储方式
     */
    private String generatedStorage(String generated) {
        return StringUtil.equalsIgnoreCase(generated, "v")
                ? CockroachDBColumn.STORAGE_VIRTUAL
                : CockroachDBColumn.STORAGE_STORED;
    }

    /**
     * 初始化表字段自动递增信息。
     *
     * @param connection 连接
     * @param schema     模式
     * @param name       表名称
     * @param columns    字段列表
     * @throws SQLException 异常
     */
    private void initAutoIncrement(Connection connection, String schema, String name,
                                   DBColumns<CockroachDBColumn> columns) throws SQLException {
        String sql = """
                SELECT
                    A.ATTNAME AS "COLUMN_NAME",
                    A.ATTIDENTITY AS "IDENTITY",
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
            String defaultValue = resultSet.getString("DEFAULT_VALUE");
            String serialSequence = resultSet.getString("SERIAL_SEQUENCE");
            boolean autoIncrement = StringUtil.isNotBlank(identity)
                    || this.isNextValDefault(defaultValue)
                    || StringUtil.isNotBlank(serialSequence);
            CockroachDBColumn column = columns.column(columnName);
            if (column != null && autoIncrement) {
                column.setAutoIncrement(true);
                if (StringUtil.isBlank(column.getAutoIncrementType())) {
                    if (StringUtil.equalsIgnoreCase(identity, "a")) {
                        column.setAutoIncrementType("GENERATED ALWAYS");
                    } else if (StringUtil.isBlank(identity)) {
                        String serialType = ShellCockroachDBColumnUtil.serialTypeFor(column.getType());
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

    // ===== 约束与键 =====

    //    /**
    //     * 查询检查约束列表
    //     *
    //     * @param schema    模式名称
    //     * @param tableName 表名称
    //     * @return 检查约束列表
    //     */
    //    public List<CockroachDBCheck> selectChecks(String schema, String tableName) {
    //        return this.selectChecks(null, schema, tableName);
    //    }

    @Override
    public List<CockroachDBCheck> selectChecks(DBCheckSelectParam param) {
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
            List<CockroachDBCheck> checks = new ArrayList<>();
            while (resultSet.next()) {
                CockroachDBCheck check = new CockroachDBCheck();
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
            throw new ShellException(ex);
        }
    }

    @Override
    public List<CockroachDBForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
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
                        PG_CATALOG.PG_CONSTRAINT CON
                    JOIN
                        PG_CATALOG.PG_CLASS TC ON TC.OID = CON.CONRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE TN ON TN.OID = TC.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_CLASS RT ON RT.OID = CON.CONFRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE RN ON RN.OID = RT.RELNAMESPACE
                    JOIN LATERAL
                        UNNEST(CAST(CON.CONKEY AS SMALLINT ARRAY)) WITH ORDINALITY AS K(ATTNUM, ORD) ON TRUE
                    JOIN LATERAL
                        UNNEST(CAST(CON.CONFKEY AS SMALLINT ARRAY)) WITH ORDINALITY AS RK(ATTNUM, ORD) ON RK.ORD = K.ORD
                    JOIN
                        PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = CON.CONRELID AND A.ATTNUM = K.ATTNUM
                    JOIN
                        PG_CATALOG.PG_ATTRIBUTE RA ON RA.ATTRELID = CON.CONFRELID AND RA.ATTNUM = RK.ATTNUM
                    WHERE
                        CON.CONTYPE = 'f'
                    AND
                        TN.NSPNAME = ?
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND TC.RELNAME = ?");
            }
            sql.append(" ORDER BY CON.CONNAME, K.ORD");
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(2, tableName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, CockroachDBForeignKey> foreignKeyMap = new LinkedHashMap<>();
            while (resultSet.next()) {
                String fkName = resultSet.getString("FK_NAME");
                String fkTableName = resultSet.getString("TABLE_NAME");
                String fkColumnName = resultSet.getString("FKCOLUMN_NAME");
                String pkColumnName = resultSet.getString("PKCOLUMN_NAME");
                // 约束名在同一模式的不同表之间可以重复，需要带上表名作为键
                String mapKey = fkTableName + "." + fkName;
                CockroachDBForeignKey foreignKey = foreignKeyMap.get(mapKey);
                if (foreignKey == null) {
                    String pkTableName = resultSet.getString("PKTABLE_NAME");
                    String pkTableCat = resultSet.getString("PKTABLE_CAT");
                    String updateRule = this.foreignKeyPolicy(resultSet.getString("UPDATE_RULE"));
                    String deleteRule = this.foreignKeyPolicy(resultSet.getString("DELETE_RULE"));
                    foreignKey = new CockroachDBForeignKey();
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
            throw new ShellException(ex);
        }
    }

    // ===== 索引 =====

    @Override
    public List<CockroachDBIndex> selectIndexes(DBIndexSelectParam param) {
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
                        K.ORD AS "Seq_in_index",
                        CASE WHEN IX.INDISUNIQUE THEN 0 ELSE 1 END AS "Non_unique",
                        AM.AMNAME AS "Index_type",
                        PG_CATALOG.PG_GET_EXPR(IX.INDPRED, IX.INDRELID) AS "Where_clause"
                    FROM
                        PG_CATALOG.PG_INDEX IX
                    JOIN
                        PG_CATALOG.PG_CLASS TC ON TC.OID = IX.INDRELID
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = TC.RELNAMESPACE
                    JOIN
                        PG_CATALOG.PG_CLASS IC ON IC.OID = IX.INDEXRELID
                    JOIN
                        PG_CATALOG.PG_AM AM ON AM.OID = IC.RELAM
                    LEFT JOIN LATERAL
                        UNNEST(CAST(IX.INDKEY AS SMALLINT ARRAY)) WITH ORDINALITY AS K(ATTNUM, ORD) ON TRUE
                    LEFT JOIN
                        PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = IX.INDRELID AND A.ATTNUM = K.ATTNUM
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
            sql += " ORDER BY TC.RELNAME, IC.RELNAME, K.ORD";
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
            Map<String, CockroachDBIndex> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String tableName = resultSet.getString("Table_name");
                String keyName = resultSet.getString("Key_name");
                String columnName = resultSet.getString("Column_name");
                String mapKey = tableName + "." + keyName;
                CockroachDBIndex index = indexMap.get(mapKey);
                if (index == null) {
                    int noneUnique = resultSet.getInt("Non_unique");
                    int seqInIndex = resultSet.getInt("Seq_in_index");
                    String indexType = resultSet.getString("Index_type");
                    index = new CockroachDBIndex();
                    index.setDbName(database);
                    index.setSchema(schema);
                    index.setName(keyName);
                    index.setTableName(tableName);
                    index.setSeqIndex(seqInIndex);
                    index.setType(noneUnique == 0 ? "UNIQUE" : "NORMAL");
                    // CockroachDB 在 pg_am 中用内部名 prefix 表示默认 btree 索引，DDL 不识别 USING PREFIX
                    if (StringUtil.equalsIgnoreCase(indexType, "prefix")) {
                        index.setMethod("BTREE");
                    } else if (StringUtil.equalsIgnoreCase(indexType, "inverted")) {
                        index.setMethod("INVERTED");
                    } else {
                        index.setMethod(indexType == null ? null : indexType.toUpperCase(Locale.ROOT));
                    }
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
    //    public List<CockroachDBTrigger> selectTriggers(String database, String schema, String tableName) {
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
    //    public List<CockroachDBTrigger> selectTriggers(DBTriggerSelectParam param) {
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
    //            List<CockroachDBTrigger> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                CockroachDBTrigger trigger = new CockroachDBTrigger();
    //                String name = resultSet.getString("TRIGGER_NAME");
    //                String type = resultSet.getString("TRIGGER_TYPE");
    //                String createDefinition = resultSet.getString("DLL");
    //                String definition = resultSet.getString("ACTION_STATEMENT");
    //                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
    //                String manipulation = resultSet.getString("EVENT_MANIPULATION");
    //                trigger.setName(name);
    //                trigger.setTableName(tableName);
    //                trigger.setCreateDefinition(createDefinition);
    //                trigger.setDefinition(ShellCockroachDBHelper.fixTiggerDefinition(definition));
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
    public DBObjects<CockroachDBTrigger> selectTriggers(DBTriggerSelectParam param) {
        // CockroachDB 不支持触发器
        if (!this.isSupportTriggerFeature()) {
            return new DBObjects<>();
        }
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
                        PG_CATALOG.PG_GET_FUNCTIONDEF(T.TGFOID) AS "FUNCTION_DEFINITION",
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
            DBObjects<CockroachDBTrigger> list = new DBObjects<>();
            while (resultSet.next()) {
                CockroachDBTrigger trigger = new CockroachDBTrigger();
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
                // CockroachDB tgenabled = 'D' 表示禁用，其余（O/R/A）均为启用
                trigger.initEnabled(triggerEnabled == null || !"D".equalsIgnoreCase(triggerEnabled.trim()));
                trigger.setCreateDefinition(createDefinition);
                trigger.setFunctionDefinition(functionDefinition);
                String policy = this.triggerTiming(type) + " " + this.triggerManipulation(type);
                trigger.setPolicy(policy);
                trigger.setDefinition(ShellCockroachDBHelper.normalizeTriggerBody(
                        ShellCockroachDBHelper.fixTiggerDefinition(ShellCockroachDBHelper.parseFunctionBody(functionDefinition)),
                        policy));
                list.add(trigger);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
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
            for (CockroachDBTrigger found : this.selectTriggers(param)) {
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
            throw new ShellException(ex);
        }
    }

    // ===== 类型 =====

    @Override
    public List<CockroachDBTypeDefinition> selectTypes(DBTypeSelectParam param) {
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
            List<CockroachDBTypeInfo> types = new ArrayList<>();
            while (resultSet.next()) {
                types.add(new CockroachDBTypeInfo(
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

            List<CockroachDBTypeDefinition> typeDefinitions = new ArrayList<>();
            for (CockroachDBTypeInfo type : types) {
                String fullName = DBUtil.wrap(param.getScope(), type.name(), this.getDialect());
                StringBuilder builder = new StringBuilder("CREATE ");
                String objectType;
                if (StringUtil.equalsIgnoreCase(type.type(), "e")) {
                    objectType = CockroachDBTypeDefinition.OBJECT_TYPE_ENUM;
                    builder.append("TYPE ").append(fullName).append(" AS ENUM (");
                    List<String> labels = this.selectEnumLabels(connection, type.typeId());
                    for (String label : labels) {
                        builder.append(this.quoteLiteral(label)).append(",");
                    }
                    StringUtil.deleteLast(builder, ",");
                    builder.append(")");
                } else if (StringUtil.equalsIgnoreCase(type.type(), "d")) {
                    objectType = CockroachDBTypeDefinition.OBJECT_TYPE_DOMAIN;
                    builder.append("DOMAIN ").append(fullName).append(" AS ").append(type.baseType());
                    if (StringUtil.isNotBlank(type.defaultValue())) {
                        builder.append(" DEFAULT ").append(type.defaultValue());
                    }
                    if (type.notNull()) {
                        builder.append(" NOT NULL");
                    }
                    List<CockroachDBTypeConstraint> constraints = this.selectDomainConstraints(connection, type.typeId());
                    for (CockroachDBTypeConstraint constraint : constraints) {
                        builder.append(" CONSTRAINT ")
                                .append(DBUtil.wrap(constraint.name(), this.getDialect()))
                                .append(" ").append(constraint.definition());
                    }
                } else if (StringUtil.equalsIgnoreCase(type.type(), "r")) {
                    objectType = CockroachDBTypeDefinition.OBJECT_TYPE_RANGE;
                    CockroachDBRangeInfo range = this.selectRangeInfo(connection, type.typeId());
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
                    objectType = CockroachDBTypeDefinition.OBJECT_TYPE_COMPOSITE;
                    builder.append("TYPE ").append(fullName).append(" AS (");
                    List<CockroachDBTypeAttribute> attributes = this.selectCompositeAttributes(connection, type.relId());
                    for (CockroachDBTypeAttribute attribute : attributes) {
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
                CockroachDBTypeDefinition definition = new CockroachDBTypeDefinition();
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
        String keyword = StringUtil.equalsIgnoreCase(definition.getObjectType(), CockroachDBTypeDefinition.OBJECT_TYPE_DOMAIN) ? "DOMAIN" : "TYPE";
        String sql = "DROP " + keyword + " " + DBUtil.wrap(definition.getSchema(), definition.getName(), this.getDialect());
        this.executeTypeSql(definition.getDbName(), definition.getSchema(), List.of(sql));
    }

    @Override
    public void dropTypeIfExists(DBType object) {
        String typeName = object.getName();
        if (StringUtil.isBlank(typeName)) {
            return;
        }
        if (!this.existType(object)) {
            return;
        }
        // CockroachDB does not support DROP TYPE/DOMAIN ... CASCADE; drop without CASCADE.
        this.dropType(object);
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
        // is_called=false 表示该值由下一次 nextval 返回；CockroachDB setval 数值参数为 INT8
        this.executeSqlSimple(database, schema,
                "SELECT setval(" + sequenceLiteral + "::regclass, "
                        + ShellCockroachDBUtil.castSequenceValue(nextValue.toString()) + ", false);");
    }

    @Override
    public String showCreateType(DBType object) {
        String database = object.getDbName();
        String scope = object.getSchema();
                String typeName = object.getName();
        // 复用已有的完整类型查询，避免重复拼装DDL
        DBTypeSelectParam param = new DBTypeSelectParam(database, scope, typeName);
        param.setDbName(database);
        for (CockroachDBTypeDefinition type : this.selectTypes(param)) {
            if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) {
                return ShellTypeHelper.stripTerminator(type.getCreateDefinition());
            }
        }
        return null;
    }

    // ===== 序列 =====

    @Override
    public CockroachDBSequence selectSequence(DBSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String sequenceName = param.getSequenceName();
            PreparedStatement statement;
            Connection connection = this.connection(param);
            String sql = """
                    SELECT
                        MIN_VALUE,
                        MAX_VALUE,
                        CACHE_SIZE,
                        INCREMENT_BY,
                        LAST_VALUE AS CURRENT_VALUE,
                        START_VALUE
                    FROM
                        PG_CATALOG.PG_SEQUENCES
                    WHERE
                        SCHEMANAME = ?
                    AND
                        SEQUENCENAME = ?
                    """;
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, sequenceName);
            ResultSet resultSet = statement.executeQuery();
            CockroachDBSequence sequence = new CockroachDBSequence();
            sequence.setName(sequenceName);
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                BigInteger minValue = ShellSequenceUtil.getBigInteger(resultSet, "MIN_VALUE");
                BigInteger maxValue = ShellSequenceUtil.getBigInteger(resultSet, "MAX_VALUE");
                BigInteger cacheSize = ShellSequenceUtil.getBigInteger(resultSet, "CACHE_SIZE");
                BigInteger incrementBy = ShellSequenceUtil.getBigInteger(resultSet, "INCREMENT_BY");
                BigInteger currentValue = ShellSequenceUtil.getBigInteger(resultSet, "CURRENT_VALUE");
                sequence.setSchema(schema);
                sequence.setDbName(database);
                sequence.setMinVal(minValue);
                sequence.setMaxVal(maxValue);
                sequence.setCacheSize(cacheSize);
                sequence.setCurrentVal(this.currentSequenceValue(connection, schema, sequenceName, currentValue));
                sequence.setIncrementBy(incrementBy);
                // CockroachDB does not support the sequence CYCLE option.
                sequence.setCycle(false);
                // CockroachDB序列不支持ORDER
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
            throw new ShellException(ex);
        }
    }

    /**
     * 读取 CockroachDB 序列的真实当前值。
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
            JulLog.warn("CockroachDB read sequence current value error, sequence: {}.{}", schema, sequenceName, ex);
        }
        return fallback;
    }

    @Override
    public DBObjects<CockroachDBSequence> selectSequences(DBSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String sequenceName = param.getSequenceName();
            PreparedStatement statement;
            Connection connection = this.connection(database, null);
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        S.SCHEMANAME AS "SEQUENCE_OWNER",
                        S.SEQUENCENAME AS "SEQUENCE_NAME",
                        S.MIN_VALUE,
                        S.MAX_VALUE,
                        S.CACHE_SIZE,
                        S.INCREMENT_BY,
                        S.LAST_VALUE AS "CURRENT_VALUE",
                        S.START_VALUE
                    FROM
                        PG_CATALOG.PG_SEQUENCES S
                    JOIN
                        PG_CATALOG.PG_CLASS C ON C.RELNAME = S.SEQUENCENAME AND C.RELKIND = 'S'
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = C.RELNAMESPACE AND N.NSPNAME = S.SCHEMANAME
                    WHERE
                        S.SCHEMANAME = ?
                    AND
                        NOT EXISTS (
                            SELECT 1
                            FROM PG_CATALOG.PG_DEPEND D
                            JOIN PG_CATALOG.PG_ATTRIBUTE A ON A.ATTRELID = D.REFOBJID AND A.ATTNUM = D.REFOBJSUBID
                            WHERE D.CLASSID = 'pg_class'::REGCLASS
                            AND D.OBJID = C.OID
                            AND D.REFCLASSID = 'pg_class'::REGCLASS
                            AND D.REFOBJSUBID > 0
                            AND A.ATTIDENTITY IN ('a', 'd')
                        )
                    """);
            // 序列名按参数可选收窄
            if (StringUtil.isNotBlank(sequenceName)) {
                sql.append(" AND S.SEQUENCENAME = ?");
            }
            sql.append(" ORDER BY S.SEQUENCENAME");
            this.printSql(sql.toString());
            statement = connection.prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(sequenceName)) {
                statement.setString(2, sequenceName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBObjects<CockroachDBSequence> list = new DBObjects<>();
            while (resultSet.next()) {
                CockroachDBSequence sequence = new CockroachDBSequence();
                BigInteger minVal = ShellSequenceUtil.getBigInteger(resultSet, "MIN_VALUE");
                BigInteger maxVal = ShellSequenceUtil.getBigInteger(resultSet, "MAX_VALUE");
                BigInteger cache = ShellSequenceUtil.getBigInteger(resultSet, "CACHE_SIZE");
                String name = resultSet.getString("SEQUENCE_NAME");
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
                // CockroachDB does not support the sequence CYCLE option.
                sequence.setCycle(false);
                // CockroachDB序列不支持ORDER
                sequence.setOrder(false);
                list.add(sequence);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 生成建序列语句
            for (CockroachDBSequence sequence : list) {
                sequence.setCreateDefinition(this.showCreateSequence(this.sequence(database, schema, sequence.getName())));
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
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
                    WHERE
                        N.NSPNAME = ?
                    AND
                        C.RELNAME = ?
                    AND
                        A.ATTNUM > 0
                    AND
                        NOT A.ATTISDROPPED
                    AND
                        (A.ATTIDENTITY <> '' OR PG_CATALOG.PG_GET_EXPR(AD.ADBIN, AD.ADRELID) LIKE 'nextval(%')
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
            String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, CockroachDBSequenceCreateSqlGenerator.class);
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        String database = param.getDbName();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            String sql = DBSequenceAlertSqlGenerator.generateSqlSingle(param, CockroachDBSequenceAlertSqlGenerator.class);
            // 无变化
            if (StringUtil.isBlank(sql)) {
                return;
            }
            connection = this.connection(database, null);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            this.printSql(sql);
            statement.executeUpdate(sql);
            connection.commit();
        } catch (Exception ex) {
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
    public void renameSequence(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldSequenceName = entry.getName();
        String newSequenceName = entry.getNewName();
        try {
            String sql = "ALTER SEQUENCE " + DBUtil.wrap(schema, oldSequenceName, this.getDialect())
                    + " RENAME TO " + DBUtil.wrap(newSequenceName, this.getDialect());
            this.printSql(sql);
            Statement statement = this.connection(database, null).createStatement();
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

//    @Override
//    public List<CockroachDBSequence> selectSequencesSimple(String database, String schema) {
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
                        START_VALUE,
                        MIN_VALUE,
                        MAX_VALUE,
                        INCREMENT_BY,
                        CACHE_SIZE
                    FROM
                        PG_CATALOG.PG_SEQUENCES
                    WHERE
                        SCHEMANAME = ?
                    AND
                        SEQUENCENAME = ?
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
                // CockroachDB does not support CYCLE or ORDER.
                builder.append(";");
            }
            IOUtil.close(resultSet);
            IOUtil.close(stmt);
            return builder.toString();
        } catch (Exception ex) {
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
    public CockroachDBFunction selectFunction(DBFunctionSelectParam entry) {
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
                        P.PROSRC AS "DEFINITION",
                        PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID) AS "DLL"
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
            CockroachDBFunction function = new CockroachDBFunction();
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
                boolean strict = resultSet.getBoolean("STRICT");
                String volatility = resultSet.getString("VOLATILE");
                // CockroachDB 的 pg_proc.prosecdef 恒为 false，安全类型以创建定义中的 SECURITY 子句为准
                String securityType = ShellCockroachDBHelper.parseSecurityType(createDefinition,
                        resultSet.getBoolean("SECURITY_DEFINER"));
                StringBuilder characteristic = new StringBuilder();
                if (entry.isFull()) {
                    List<CockroachDBRoutineParam> params = this.listFunctionParam(oid);
                    function.setParams(params);
                }
                if (StringUtil.isBlank(definition)) {
                    definition = ShellCockroachDBHelper.parseFunctionBody(createDefinition);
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
            throw new ShellException(ex);
        }
    }

    @Override
    public List<CockroachDBFunction> selectFunctions(DBFunctionSelectParam entry) {
        String schema = entry.getSchema();
        String database = entry.getDbName();
        String functionName = entry.getFunctionName();
        Long identity = this.routineOid(entry.getSpecificName());
        try {
            List<CockroachDBFunction> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        P.OID AS "OID",
                        P.PRONAME AS "ROUTINE_NAME",
                        P.PROSECDef AS "SECURITY_DEFINER",
                        P.PROVOLATILE AS "VOLATILE",
                        P.PROISSTRICT AS "STRICT",
                        P.PROSRC AS "DEFINITION",
                        PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID) AS "DLL"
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
                CockroachDBFunction function = new CockroachDBFunction();
                long oid = resultSet.getLong("OID");
                function.setSpecificName(String.valueOf(oid));
                String name = resultSet.getString("ROUTINE_NAME");
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                boolean strict = resultSet.getBoolean("STRICT");
                String volatility = resultSet.getString("VOLATILE");
                // CockroachDB 的 pg_proc.prosecdef 恒为 false，安全类型以创建定义中的 SECURITY 子句为准
                String securityType = ShellCockroachDBHelper.parseSecurityType(createDefinition,
                        resultSet.getBoolean("SECURITY_DEFINER"));
                StringBuilder characteristic = new StringBuilder();
                if (entry.isFull()) {
                    List<CockroachDBRoutineParam> params = this.listFunctionParam(oid);
                    function.setParams(params);
                }
                if (StringUtil.isBlank(definition)) {
                    definition = ShellCockroachDBHelper.parseFunctionBody(createDefinition);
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
    public CockroachDBProcedure selectProcedure(DBProcedureSelectParam param) {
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
                        P.PROSRC AS "DEFINITION",
                        PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID) AS "DLL"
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
            CockroachDBProcedure procedure = new CockroachDBProcedure();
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
                boolean strict = resultSet.getBoolean("STRICT");
                String volatility = resultSet.getString("VOLATILE");
                // CockroachDB 的 pg_proc.prosecdef 恒为 false，安全类型以创建定义中的 SECURITY 子句为准
                String securityType = ShellCockroachDBHelper.parseSecurityType(createDefinition,
                        resultSet.getBoolean("SECURITY_DEFINER"));
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<CockroachDBRoutineParam> params = this.listProcedureParam(oid);
                    procedure.setParams(params);
                }
                if (StringUtil.isBlank(definition)) {
                    definition = ShellCockroachDBHelper.parseFunctionBody(createDefinition);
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
            throw new ShellException(ex);
        }
    }

    @Override
    public List<CockroachDBProcedure> selectProcedures(DBProcedureSelectParam param) {
        Long identity = this.routineOid(param.getSpecificName());
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String procedureName = param.getProcedureName();
            List<CockroachDBProcedure> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        P.OID AS "OID",
                        P.PRONAME AS "ROUTINE_NAME",
                        P.PROSECDef AS "SECURITY_DEFINER",
                        P.PROVOLATILE AS "VOLATILE",
                        P.PROISSTRICT AS "STRICT",
                        P.PROSRC AS "DEFINITION",
                        PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID) AS "DLL"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN
                        PG_CATALOG.PG_NAMESPACE N ON N.OID = P.PRONAMESPACE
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
                CockroachDBProcedure procedure = new CockroachDBProcedure();
                long oid = resultSet.getLong("OID");
                procedure.setSpecificName(String.valueOf(oid));
                String name = resultSet.getString("ROUTINE_NAME");
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                boolean strict = resultSet.getBoolean("STRICT");
                String volatility = resultSet.getString("VOLATILE");
                // CockroachDB 的 pg_proc.prosecdef 恒为 false，安全类型以创建定义中的 SECURITY 子句为准
                String securityType = ShellCockroachDBHelper.parseSecurityType(createDefinition,
                        resultSet.getBoolean("SECURITY_DEFINER"));
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<CockroachDBRoutineParam> params = this.listProcedureParam(oid);
                    procedure.setParams(params);
                }
                if (StringUtil.isBlank(definition)) {
                    definition = ShellCockroachDBHelper.parseFunctionBody(createDefinition);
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
    public List<CockroachDBRoutineParam> listRoutineParam(DBRoutineParamSelectParam entry) throws Exception {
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
            // 查询参数
            String sql = """
                    SELECT
                        K.ORD AS "POSITION",
                        PG_CATALOG.FORMAT_TYPE(T.OID, NULL) AS "DATA_TYPE",
                        PN.VAL AS "PARAMETER_NAME",
                        COALESCE(PM.VAL::TEXT, 'i') AS "PARAMETER_MODE"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN LATERAL
                        UNNEST(CAST(COALESCE(P.PROALLARGTYPES, P.PROARGTYPES) AS OID ARRAY)) WITH ORDINALITY AS K(TYPOID, ORD) ON TRUE
                    JOIN
                        PG_CATALOG.PG_TYPE T ON T.OID = K.TYPOID
                    LEFT JOIN LATERAL
                        UNNEST(P.PROARGNAMES) WITH ORDINALITY AS PN(VAL, ORD) ON PN.ORD = K.ORD
                    LEFT JOIN LATERAL
                        UNNEST(P.PROARGMODES) WITH ORDINALITY AS PM(VAL, ORD) ON PM.ORD = K.ORD
                    WHERE
                        P.OID = ?
                    ORDER BY
                        K.ORD
                    """;
            this.printSql(sql);
            List<CockroachDBRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, oid);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                CockroachDBRoutineParam param = new CockroachDBRoutineParam();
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
                CockroachDBRoutineParam returnParam = new CockroachDBRoutineParam();
                returnParam.setName("V_RET");
                returnParam.setMode("OUT");
                returnParam.setPosition(0);
                returnParam.setType(returnType);
                params.add(returnParam);
            }
            // 参数顺序必须保持系统目录中的顺序，不能按名称排序
            return params;
        } catch (Exception ex) {
            JulLog.warn("CockroachDB operation failed", ex);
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
    public List<CockroachDBRoutineParam> listRoutineParamByOid(long oid, String routineType) throws Exception {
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
                        K.ORD AS "POSITION",
                        PG_CATALOG.FORMAT_TYPE(T.OID, NULL) AS "DATA_TYPE",
                        PN.VAL AS "PARAMETER_NAME",
                        COALESCE(PM.VAL::TEXT, 'i') AS "PARAMETER_MODE"
                    FROM
                        PG_CATALOG.PG_PROC P
                    JOIN LATERAL
                        UNNEST(CAST(COALESCE(P.PROALLARGTYPES, P.PROARGTYPES) AS OID ARRAY)) WITH ORDINALITY AS K(TYPOID, ORD) ON TRUE
                    JOIN
                        PG_CATALOG.PG_TYPE T ON T.OID = K.TYPOID
                    LEFT JOIN LATERAL
                        UNNEST(P.PROARGNAMES) WITH ORDINALITY AS PN(VAL, ORD) ON PN.ORD = K.ORD
                    LEFT JOIN LATERAL
                        UNNEST(P.PROARGMODES) WITH ORDINALITY AS PM(VAL, ORD) ON PM.ORD = K.ORD
                    WHERE
                        P.OID = ?
                    ORDER BY
                        K.ORD
                    """;
            this.printSql(sql);
            List<CockroachDBRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setLong(1, oid);
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                CockroachDBRoutineParam param = new CockroachDBRoutineParam();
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
                CockroachDBRoutineParam returnParam = new CockroachDBRoutineParam();
                returnParam.setName("V_RET");
                returnParam.setMode("OUT");
                returnParam.setPosition(0);
                returnParam.setType(returnType);
                params.add(returnParam);
            }
            return params;
        } catch (Exception ex) {
            JulLog.warn("CockroachDB operation failed", ex);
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
    public List<CockroachDBRoutineParam> listFunctionParam(long oid) throws Exception {
        return this.listRoutineParamByOid(oid, "FUNCTION");
    }

    /**
     * 按过程OID查询参数
     *
     * @param oid 过程OID
     * @return 参数列表
     * @throws Exception 异常
     */
    public List<CockroachDBRoutineParam> listProcedureParam(long oid) throws Exception {
        return this.listRoutineParamByOid(oid, "PROCEDURE");
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        String database = param.getDbName();
        try {
            String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, CockroachDBFunctionCreateSqlGenerator.class);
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
            throw new ShellException(ex);
        }
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        String database = param.getDbName();
        try {
            String sql = DBProcedureCreateSqlGenerator.generateSqlSingle(param, CockroachDBProcedureCreateSqlGenerator.class);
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
            java.util.List<String> sqlList = DBFunctionAlertSqlGenerator.generateSql(param, CockroachDBFunctionAlertSqlGenerator.class);
            connection = this.connection(database, null);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
            this.refreshSpecificName(database, (DBRoutine) param.getFunction(), "f");
        } catch (Exception ex) {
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
        try {
            this.prepareOriginalSignature(database, (DBRoutine) param.getProcedure(), "p");
            java.util.List<String> sqlList = DBProcedureAlertSqlGenerator.generateSql(param, CockroachDBProcedureAlertSqlGenerator.class);
            Statement statement = this.connection(database, null).createStatement();
            for (String sql : sqlList) {
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            IOUtil.close(statement);
            this.refreshSpecificName(database, (DBRoutine) param.getProcedure(), "p");
        } catch (Exception ex) {
            throw new ShellException(ex);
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
     * CockroachDB 的 DROP + CREATE 会改变 OID，必须同步更新重载标识，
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
     * 查询同名例程中最新创建的 OID。CockroachDB 的 OID 单调递增，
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
                                 String specificName, List<CockroachDBRoutineParam> params) throws Exception {
        String arguments = this.functionIdentityArguments(database, schema, name, kind, specificName);
        if (StringUtil.isNotBlank(arguments)) {
            return arguments;
        }
        if (params == null) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (CockroachDBRoutineParam param : params) {
            if (param.isDeleted() || param.isCreated()) {
                continue;
            }
            String mode = param.getMode();
            String upper = StringUtil.isBlank(mode) ? "IN" : mode.trim().toUpperCase(Locale.ROOT);
            // OUT 参数不参与 CockroachDB 例程身份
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
                        PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID) AS "DEFINITION"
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
                        PG_CATALOG.PG_GET_FUNCTIONDEF(P.OID) AS "DEFINITION"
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
            return createDefinition;
        } catch (Exception ex) {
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
            throw new ShellException(ex);
        }
        return size;
    }

    // ===== 记录 =====

    @Override
    public CockroachDBRecord selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey> param =
                (DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey>) p;
        try {
            String schema = param.getSchema();
            String database = param.getDbName();
            String tableName = param.getTableName();
            // 自定义类型（枚举/域）的类型名只在所属模式下解析，必须带上 search_path
            Connection connection = this.connection(database, schema);
            CockroachDBRecordPrimaryKey primaryKey = (CockroachDBRecordPrimaryKey) param.getPrimaryKey();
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
            DBColumns<CockroachDBColumn> columns = ShellCockroachDBHelper.parseColumns(resultSet);
            CockroachDBRecord record = new CockroachDBRecord(columns);
            while (resultSet.next()) {
                for (CockroachDBColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    data = ShellCockroachDBDataUtil.valueStandardization(data);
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
        DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey> param = (DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey>) p;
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
            throw new ShellException(ex);
        }
        return count;
    }

    @Override
    public List<CockroachDBRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey> param = (DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey>) p;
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
            List<CockroachDBRecord> records = new ArrayList<>();
            List<CockroachDBColumn> columns;
            if (param.getColumns() != null) {
                columns = param.getColumns();
            } else {
                columns = ShellCockroachDBHelper.parseColumns(resultSet);
            }
            while (resultSet.next()) {
                CockroachDBRecord record = new CockroachDBRecord(columns, param.isReadonly());
                for (CockroachDBColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    data = ShellCockroachDBDataUtil.valueStandardization(data);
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
                    builder.append(ShellCockroachDBClient.valuePlaceholder(dbColumn)).append(",");
                }
                StringUtil.deleteLast(builder);
                builder.append(")");
            }
            CockroachDBRecordPrimaryKey primaryKey = (CockroachDBRecordPrimaryKey) param.getPrimaryKey();
            // CockroachDB使用RETURNING返回自增主键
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
                && ShellCockroachDBDefaultValueUtil.isUnresolvedDefault(column.getDefaultValue())) {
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
                        .append(" = ").append(ShellCockroachDBClient.valuePlaceholder(dbColumn)).append(",");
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
                                .append(" = ").append(ShellCockroachDBClient.valuePlaceholder(dbColumn));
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
                CockroachDBRecordPrimaryKey primaryKey = (CockroachDBRecordPrimaryKey) param.getPrimaryKey();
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
            throw new ShellException(ex);
        }
    }

    /**
     * 获取参数占位符。
     * 所有 CockroachDB 参数都显式转换为列类型，避免 jsonpath、范围类型、枚举、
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
            // CockroachDB 中不带长度的 character 默认长度为 1，会截断为单个字符。
            // 元数据把 char(n) 拆成 type=character + size=n，拼占位符时必须补回 (n)，
            // 否则新增/编辑保存后 character(n) 列只剩首字符（查询加载的行不受影响）。
            if (StringUtil.equalsAnyIgnoreCase(type, "CHARACTER", "CHAR", "CHARACTER VARYING",
                    "VARCHAR", "VARCHAR2", "NVARCHAR", "NVARCHAR2", "NATIONAL CHARACTER VARYING")) {
                return "?::" + type + "(" + column.getSize() + ")";
            }
            if (StringUtil.equalsAnyIgnoreCase(type, "NUMERIC", "DECIMAL", "DEC")) {
                if (column.getDigits() != null) {
                    return "?::" + type + "(" + column.getSize() + "," + column.getDigits() + ")";
                }
                return "?::" + type + "(" + column.getSize() + ")";
            }
            if (StringUtil.equalsAnyIgnoreCase(type, "BIT", "BIT VARYING", "VARBIT")) {
                return "?::" + type + "(" + column.getSize() + ")";
            }
        }
        return "?::" + type;
    }

    /**
     * 设置 CockroachDB 查询参数，JSON/JSONB 必须传递 JSON 文本。
     * CockroachDB JDBC 驱动会把 Map 类型的 setObject 参数解释为 hstore。
     *
     * @param statement 预处理语句
     * @param column    字段
     * @param value     值
     * @param index     参数索引
     * @throws SQLException 异常
     */
    private void setParameter(PreparedStatement statement, DBColumn column, Object value, int index) throws SQLException {
        if (column != null && isMoneyColumn(column) && value != null) {
            // CockroachDB 没有 double precision -> money 的 cast，数值必须按 money 的文本输入格式绑定；
            // 数据库回读的 "$12.34" 本身也是文本，同样可以直接绑定。
            statement.setString(index, value instanceof Number number
                    ? new BigDecimal(number.toString()).toPlainString() : value.toString());
        } else if (column != null && column.supportBit() && value != null) {
            statement.setString(index, ShellCockroachDBDataUtil.toBitText(column, value));
        } else if (column != null && column.supportJson() && value != null) {
            statement.setString(index, ShellCockroachDBDataUtil.toJsonText(value));
        } else {
            DBUtil.setVal(statement, value, index);
        }
    }

    /**
     * 是否为 CockroachDB money 类型。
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
    private void collectTypeDependencies(List<CockroachDBTypeDefinition> types) {
        for (CockroachDBTypeDefinition type : types) {
            for (CockroachDBTypeDefinition dependency : types) {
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
    private static List<CockroachDBTypeDefinition> sortTypes(List<CockroachDBTypeDefinition> types) {
        Map<String, CockroachDBTypeDefinition> typeMap = new LinkedHashMap<>();
        for (CockroachDBTypeDefinition type : types) {
            typeMap.put(type.getName().toUpperCase(Locale.ROOT), type);
        }
        List<CockroachDBTypeDefinition> result = new ArrayList<>(types.size());
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (CockroachDBTypeDefinition type : types) {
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
    private static void sortType(CockroachDBTypeDefinition type, Map<String, CockroachDBTypeDefinition> typeMap,
                                 Set<String> visited, Set<String> visiting, List<CockroachDBTypeDefinition> result) {
        String name = type.getName().toUpperCase(Locale.ROOT);
        if (visited.contains(name) || visiting.contains(name)) {
            return;
        }
        visiting.add(name);
        for (String dependency : type.getDependencies()) {
            CockroachDBTypeDefinition referenced = typeMap.get(dependency);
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
    private CockroachDBRangeInfo selectRangeInfo(Connection connection, long typeId) throws SQLException {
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
        CockroachDBRangeInfo range = null;
        if (resultSet.next()) {
            range = new CockroachDBRangeInfo(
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
    private List<CockroachDBTypeConstraint> selectDomainConstraints(Connection connection, long typeId) throws SQLException {
        List<CockroachDBTypeConstraint> constraints = new ArrayList<>();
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
            constraints.add(new CockroachDBTypeConstraint(resultSet.getString(1), resultSet.getString(2)));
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
    private List<CockroachDBTypeAttribute> selectCompositeAttributes(Connection connection, long typeId) throws SQLException {
        List<CockroachDBTypeAttribute> attributes = new ArrayList<>();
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
            attributes.add(new CockroachDBTypeAttribute(
                    resultSet.getString(1), resultSet.getString(2), resultSet.getBoolean(3)));
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return attributes;
    }

    /**
     * CockroachDBTypeInfo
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
    private record CockroachDBTypeInfo(String name, String type, long typeId, long relId, String baseType,
                                      boolean notNull, String defaultValue, String relKind) {
    }

    /**
     * CockroachDBRangeInfo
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
    private record CockroachDBRangeInfo(String subtype, String opclassSchema, String opclassName,
                                       String collationSchema, String collationName,
                                       String canonicalSchema, String canonicalName,
                                       String subtypeDiffSchema, String subtypeDiffName) {
    }

    /**
     * CockroachDBTypeConstraint
     *
     * @param name 名称
     * @param definition 定义对象
     * @return 结果
     */
    private record CockroachDBTypeConstraint(String name, String definition) {
    }

    /**
     * CockroachDBTypeAttribute
     *
     * @param name 名称
     * @param type 类型
     * @param notNull 参数
     * @return 结果
     */
    private record CockroachDBTypeAttribute(String name, String type, boolean notNull) {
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
                CockroachDBRecordPrimaryKey primaryKey = (CockroachDBRecordPrimaryKey) param.getPrimaryKey();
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
                String[] target = ShellCockroachDBUtil.parseInsertTarget(sql);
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
                        sql = ShellCockroachDBUtil.addOverridingSystemValue(sql);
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
    public ShellCockroachDBExecuteResult executeSingleSql(String database, String schema, String sql) {
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        ShellCockroachDBExecuteResult result = new ShellCockroachDBExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.COCKROACHDB);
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
            JulLog.warn("CockroachDB operation failed", ex);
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
//    public DBQueryResults<ShellCockroachDBExecuteResult> executeSql(String schema, String sql) {
//        return this.executeSql(null, schema, sql);
//    }

    @Override
    public DBQueryResults<ShellCockroachDBExecuteResult> executeSql(String database, String schema, String sql) {
        DBQueryResults<ShellCockroachDBExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        boolean autoCommit = true;
        Statement statement = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.COCKROACHDB);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // CockroachDB 的 DDL/DML 都是事务性的。查询页按 psql 的自动提交语义逐条执行，
            // 避免关闭连接时回滚未提交的 DDL/DML；用户显式写 BEGIN/COMMIT/ROLLBACK 时仍按事务执行。
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            for (String execSql : list) {
                ShellCockroachDBExecuteResult result = new ShellCockroachDBExecuteResult();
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
            JulLog.warn("CockroachDB operation failed", ex);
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
//    public DBQueryResults<ShellCockroachDBExecuteResult> executeSql(String sql) {
//        return this.executeSql(null, sql);
//    }

    @Override
    public DBRawQueryResults executeSqlRaw(String name, String sql) throws Exception {
        DBRawQueryResults results = new DBRawQueryResults();
        Connection connection;
        try {
            this.printSql(sql);
            List<String> sqlList = DBSqlParser.getParser(sql, this.getDialect()).parseSql();
            // CockroachDB 一个连接对应一个数据库，name 作为模式名称用于设置会话 search_path
            connection = StringUtil.isBlank(name) ? this.connection() : this.connection(name);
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
    public DBQueryResults<ShellCockroachDBExplainResult> explainSql(String database, String schema, String sql) {
        DBQueryResults<ShellCockroachDBExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.COCKROACHDB);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellCockroachDBExplainResult result = new ShellCockroachDBExplainResult();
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
            JulLog.warn("CockroachDB operation failed", ex);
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
            // CockroachDB部分场景不支持getGeneratedKeys，使用lastval()兜底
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
            JulLog.warn("CockroachDB operation failed", e);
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
                JulLog.warn("CockroachDB operation failed", ex);
            }
        }
        this.putProperty("version", version);
        return version;
    }

    // ===== 特性 =====

    //public void dropEvent(String schema, CockroachDBEvent event) {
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

    //    public void createEvent(String schema, CockroachDBEvent event) {
    //        try {
    //            String sql = CockroachDBEventCreateSqlGenerator.generateSql(event);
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
    //    public void alertEvent(String schema, CockroachDBEvent event) {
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

    //    public CockroachDBEvent selectEvent(String schema, String eventName) {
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
    //            CockroachDBEvent event = new CockroachDBEvent();
    //            while (resultSet.next()) {
    //                String expr = resultSet.getString("EXPR");
    //                String status = resultSet.getString("STATUS");
    //                String action = resultSet.getString("ACTION");
    //                event.setName(eventName);
    //                event.setStatus("TRUE".equalsIgnoreCase(status) ? "ENABLE" : "DISABLE");
    //                CockroachDBHelper.parseJobExpr(expr, event);
    //                CockroachDBHelper.parseJobAction(action, event);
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

    //    public List<CockroachDBEvent> events(String schema) {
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
    //            List<CockroachDBEvent> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                String name = resultSet.getString("NAME");
    //                String expr = resultSet.getString("EXPR");
    //                String status = resultSet.getString("STATUS");
    //                String action = resultSet.getString("ACTION");
    //                CockroachDBEvent event = new CockroachDBEvent();
    //                event.setName(name);
    //                event.setStatus("TRUE".equalsIgnoreCase(status) ? "ENABLE" : "DISABLE");
    //                CockroachDBHelper.parseJobExpr(expr, event);
    //                CockroachDBHelper.parseJobAction(action, event);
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
        // 仅支持检查约束；事件/调度器和触发器在 CockroachDB 中不存在
        return feature == DBFeature.CHECK;
    }

    @Override
    public boolean isSupportTriggerFeature() {
        // CockroachDB 不支持触发器
        return false;
    }

}
