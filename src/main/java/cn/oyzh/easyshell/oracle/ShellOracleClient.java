package cn.oyzh.easyshell.oracle;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.type.ShellTypeHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.oracle.object.OracleCheck;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleForeignKey;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.generator.function.OracleFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.function.OracleFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.procedure.OracleProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.procedure.OracleProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.sequence.OracleSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.sequence.OracleSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.view.OracleViewAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.view.OracleViewCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.oracle.object.OracleProcedure;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.oracle.object.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.oracle.object.OracleSchema;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.oracle.object.OracleTypeDefinition;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.easyshell.query.oracle.ShellOracleExecuteResult;
import cn.oyzh.easyshell.query.oracle.ShellOracleExplainResult;
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.easyshell.util.driver.ShellDriverReflectionUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleComplexValueUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleDataUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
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
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.sql.DBOraclePagination;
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
import java.math.BigInteger;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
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
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import cn.oyzh.fx.db.index.DBIndex;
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
 * Oracle数据库客户端封装，提供数据库连接、表/视图/函数/过程/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellOracleClient implements ShellBaseClient, DBClient {

    // ===== 连接与属性 =====

    /**
     * 构造Oracle客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellOracleClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.ORACLE;
    }

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellOracleConnManager();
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
            String sql = "SELECT TABLESPACE_NAME FROM USER_TABLESPACES ORDER BY TABLESPACE_NAME";
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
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
            JulLog.warn("Oracle client close error.", ex);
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
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "ORACLE");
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
            JulLog.warn("Oracle client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<OracleSchema> selectSchemas(String database) {
        try {
            Statement statement = this.connection(null, database).createStatement();
            List<OracleSchema> list = new ArrayList<>();
            String sql = "SELECT USERNAME AS SCHEMA_NAME FROM ALL_USERS ORDER BY USERNAME";
            this.printSql(sql);
            ResultSet resultSet = statement.executeQuery(sql);
            while (resultSet.next()) {
                OracleSchema schema = new OracleSchema();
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
    public OracleSchema schema(String dbName, String schema) {
        try {
            OracleSchema dbSchema = new OracleSchema();
            dbSchema.setName(schema);
            dbSchema.setDbName(dbName);
            return dbSchema;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public DBSchema newSchema() {
        return new OracleSchema();
    }

    @Override
    public boolean supportSchemaPassword() {
        return true;
    }

    @Override
    public void createSchema(DBSchema schema) {
        try {
            OracleSchema oracleSchema = (OracleSchema) schema;
            String user = DBUtil.wrap(schema.getName(), this.getDialect());
            String password = oraclePassword(oracleSchema.getPassword());
            String[] sqlList = {
                    "CREATE USER " + user + " IDENTIFIED BY " + password,
                    "GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE, CREATE PROCEDURE, CREATE TRIGGER, CREATE TYPE TO " + user,
                    "GRANT UNLIMITED TABLESPACE TO " + user
            };
            for (String sql : sqlList) {
                this.printSql(sql);
                try (Statement statement = this.connection().createStatement()) {
                    statement.execute(sql);
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        try {
            OracleSchema oracleSchema = (OracleSchema) schema;
            if (StringUtil.isNotBlank(oracleSchema.getPassword())) {
                String sql = "ALTER USER " + DBUtil.wrap(schema.getName(), this.getDialect())
                        + " IDENTIFIED BY " + oraclePassword(oracleSchema.getPassword());
                this.printSql(sql);
                try (Statement statement = this.connection().createStatement()) {
                    statement.execute(sql);
                }
            }
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("Oracle does not support dropping databases via a database connection");
    }

    private static final Pattern SEQUENCE_NEXTVAL = Pattern.compile(

            "((?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)(?:\\s*\\.\\s*(?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*))*)"
                    + "\\s*\\.\\s*NEXTVAL",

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
    public boolean dropSchema(String dbName, String schema) {
        try {
            String sql = "DROP USER " + DBUtil.wrap(schema, this.getDialect()) + " CASCADE";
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
     * 生成兼容Oracle 11g的用户密码标识符。
     *
     * @param password 密码
     */
    private static String oraclePassword(String password) {
        if (StringUtil.isBlank(password)) {
            throw new IllegalArgumentException("Oracle user password must not be blank");
        }
        String value = password.trim();
        if (value.length() > 30 || value.contains("\"")) {
            throw new IllegalArgumentException("Oracle user password must be 1-30 characters without a double quote");
        }
        return "\"" + value + "\"";
    }

    // ===== 表 =====

    @Override
    public OracleTable selectTable(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String tableName = entry.getTableName();
        try {
            OracleTable table = new OracleTable();
            table.setSchema(schema);
            table.setName(tableName);
            Connection connection = this.connection(null, schema);
            String sql = """
                    SELECT
                        C.COMMENTS AS "TABLE_COMMENT",
                        T.TABLESPACE_NAME AS "TABLE_SPACE",
                        NULL AS "DLL"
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
                table.setCreateDefinition(ShellOracleHelper.getTableDefinition(connection, schema, tableName));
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

    //    public boolean isSupportEventFeature() {
    //        return this.isSupportFeature(DBFeature.EVENT);
    //    }

    @Override
    public List<OracleTable> selectTables(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String tableNameFilter = entry.getTableName();
        try {
            List<OracleTable> tables = new ArrayList<>();
            Connection connection = this.connection(null, schema);
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        T.TABLE_NAME,
                        C.COMMENTS AS "TABLE_COMMENT",
                        T.TABLESPACE_NAME AS "TABLE_SPACE",
                        NULL AS "DLL"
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
                        NVL(T.NESTED, 'NO') = 'NO'
                    """);
            // 表名按参数可选收窄
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql.append(" AND T.TABLE_NAME = ?");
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
                OracleTable table = new OracleTable();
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
                for (OracleTable table : tables) {
                    table.setCreateDefinition(ShellOracleHelper.getTableDefinition(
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
    public void createTable(DBTableCreateParam<?> p) {
        DBTableCreateParam<?> param = (DBTableCreateParam<?>) p;
        Connection connection = null;
        try {
            String schema = param.schema();
            connection = this.connection(null, schema);
            Statement statement = connection.createStatement();
            param.setIdentitySupported(this.supportsIdentity());
            List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, OracleTableCreateSqlGenerator.class);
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
        // Oracle DDL 隐式提交，事务 rollback 撤销不了已执行的 DROP INDEX / DROP CONSTRAINT。
        // 生成器对「变更索引」沿用 DROP 旧 → CREATE 新（Oracle 同列组合禁止并重索引，无法像达梦
        // 那样 CREATE OR REPLACE INDEX）。一旦 CREATE / ADD 失败（如改唯一索引遇重复数据、方法不被
        // 支持），旧对象已被隐式提交的 DROP 删除 → 索引/外键永久丢失。
        // 与达梦 ShellDamengClient.alertTable 对齐：批次执行前捕获旧定义快照，catch 里按快照重建。
        // 表名用表级 param 的 dbName/schema/tableName，与生成器 foreignKeyHandle 一致（对象自身
        // 的 schema/tableName 可能为空，直接拿来构造补偿 SQL 会缺限定而补偿失败）。
        Map<String, String[]> indexBackup = ShellDdlHelper.captureDroppedIndexDefinitions(
                this, param.getIndexes());
        Map<String, String[]> fkBackup = ShellDdlHelper.captureDroppedForeignKeys(
                param.getForeignKeys(), getDialect(), param.getDbName(), param.getSchema(), param.tableName());
        try {
            param.setIdentitySupported(this.supportsIdentity());
            List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, OracleTableAlertSqlGenerator.class);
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
            // 补偿：按快照重建批次里被 DROP 的索引/外键，恢复保存前状态（恢复失败以 suppressed 附加）
            ShellDdlHelper.restoreIndexes(this, indexBackup, ex);
            ShellDdlHelper.restoreForeignKeys(this, fkBackup, ex);
            throw new ShellException(ex);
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
        schema = this.scopeOf(database, schema);
        try {
            String sql = "ALTER TABLE " + DBUtil.wrap(schema, oldTableName, this.getDialect())
                    + " RENAME TO " + DBUtil.wrap(newTableName, this.getDialect());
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

    @Override
    public String cloneTable(DBCloneParam entry) {
        String schema = entry.getSchema();
        boolean includeRecord = entry.isIncludeRecord();
        String tableName = entry.getName();
        String newTableName = entry.getNewName();
        newTableName = cloneObjectName(newTableName, "",
                this.supportsDatabaseVersion(12) ? 128 : 30);
        String cloneSuffix = DBUtil.genCloneName();
        Connection connection = null;
        boolean cloneCreated = false;
        // 查询检查
        List<OracleCheck> checks = this.selectChecks(new DBCheckSelectParam(null, schema, tableName));
        // 查询触发器
        List<OracleTrigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(null, schema, tableName));
        // 查询外键
        List<OracleForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(null, schema, tableName));
        if (checks != null) {
            for (OracleCheck check : checks) {
                check.setName(cloneConstraintName(check.getName(), cloneSuffix));
                check.clearStatus();
                check.clearOriginalData();
                check.setCreated(true);
            }
        }
        if (triggers != null) {
            for (OracleTrigger trigger : triggers) {
                trigger.setName(cloneConstraintName(trigger.getName(), cloneSuffix));
                trigger.clearStatus();
                trigger.clearOriginalData();
                trigger.setCreated(true);
            }
        }
        //         if (indexes != null) {
        //             for (OracleIndex index : indexes) {
        //                 index.setName(index.getName() + DBUtil.genCloneName());
        //                 index.clearStatus();
        //                 index.clearOriginalData();
        //                 index.setCreated(true);
        //             }
        //         }
        if (foreignKeys != null) {
            for (OracleForeignKey foreignKey : foreignKeys) {
                foreignKey.setName(cloneConstraintName(foreignKey.getName(), cloneSuffix));
                foreignKey.clearStatus();
                foreignKey.clearOriginalData();
                foreignKey.setCreated(true);
            }
        }

        try {
            connection = this.connection(null, schema);
            // 克隆基本的表结构
            //            String sql = "CREATE TABLE " + DBUtil.wrap(schema, newTableName, this.getDialect());
            //            if (!includeRecord) {
            //                sql = sql + " AS SELECT * FROM " + DBUtil.wrap(schema, tableName, this.getDialect());
            //                sql = sql + " WHERE 1 = 0";
            //            } else {
            //                sql = sql + " LIKE " + DBUtil.wrap(schema, tableName, this.getDialect());
            //            }
            String sql = this.showCreateTable(this.table(null, schema, tableName));
            sql = sql.replace(DBUtil.wrap(schema, tableName, this.getDialect()), DBUtil.wrap(schema, newTableName, this.getDialect()));
            sql = renameNestedTableStores(sql, cloneSuffix, this.getDialect());
            sql = renameTableConstraints(sql, cloneSuffix, this.getDialect());
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
            cloneCreated = true;
            OracleTable table = new OracleTable();
            table.setSchema(schema);
            table.setName(newTableName);

            // 克隆表结构的检查、外键、触发器
            DBTableAlertParam<OracleTable> alertTableParam = new DBTableAlertParam<>(table);
            alertTableParam.setTable(table);
            alertTableParam.setColumns(new DBColumns<>(this.selectColumns(new DBColumnSelectParam(schema, schema, newTableName))));
            alertTableParam.setIndexes(DBIndexs.of(this.selectIndexes(this.indexesParam(schema, schema, newTableName))));
            alertTableParam.setChecks(DBChecks.of(filterConstraintsAlreadyInTableSql(checks, sql)));
            alertTableParam.setTriggers(DBTriggers.of(triggers));
            alertTableParam.setForeignKeys(DBForeignKeys.of(filterConstraintsAlreadyInTableSql(foreignKeys, sql)));

            // 克隆数据
            if (includeRecord) {
                // 查询字段列表
                DBColumnSelectParam param = new DBColumnSelectParam(null, schema, newTableName);
                param.setSchema(schema);
                param.setTableName(newTableName);
                DBColumns<OracleColumn> columns = new DBColumns<>(this.selectColumns(param));
                // 虚拟列、BFILE、ANYDATA等不可直接写入的列不参与数据复制
                List<OracleColumn> copyColumns = columns.stream()
                        .filter(OracleColumn::isDmlWritable)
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
     * 生成当前Oracle版本可用的克隆表名称。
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
                                          String newTableName, List<OracleColumn> copyColumns)
            throws SQLException {
        StringBuilder builder = new StringBuilder();
        for (OracleColumn column : copyColumns) {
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
     * Oracle不允许在INSERT SELECT中直接引用LONG列，
     * 因此通过真实记录查询和新增入口逐条复制。
     *
     * @param schema 参数
     * @param tableName 表名称
     * @param newTableName new表名称
     * @param copyColumns 复制Columns
     */
    private void copyTableRecordsWithLong(String schema, String tableName, String newTableName,
                                          List<OracleColumn> copyColumns) {
        DBRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, schema);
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
                List<OracleRecord> records = this.selectRecords(selectParam);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                for (OracleRecord record : records) {
                    DBRecordData data = new DBRecordData();
                    for (OracleColumn column : copyColumns) {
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
    private void dropCloneTableQuietly(Connection connection, String schema, String tableName) {
        if (connection == null) {
            return;
        }
        String sql = "DROP TABLE " + DBUtil.wrap(schema, tableName, this.getDialect())
                + " CASCADE CONSTRAINTS PURGE";
        try (Statement statement = connection.createStatement()) {
            this.printSql(sql);
            statement.executeUpdate(sql);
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
     * 生成不超过 Oracle 11g 标识符长度限制的克隆对象名称。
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
            String sql = "TRUNCATE TABLE " + DBUtil.wrap(schema, tableName, this.getDialect());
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
            String sql = "SELECT COUNT(*) FROM ALL_USERS WHERE USERNAME = ?";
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
        String container = this.selectUserEnv("CON_NAME");
        if (StringUtil.isNotBlank(container)) {
            return container;
        }
        return this.selectUserEnv("SERVICE_NAME");
    }

    /**
     * 查询对象
     *
     * @param name 名称
     * @return 结果
     */
    private String selectUserEnv(String name) {
        try {
            String sql = "SELECT SYS_CONTEXT('USERENV', '" + name + "') FROM DUAL";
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
            String sql = "SELECT COUNT(*) FROM SESSION_PRIVS"
                    + " WHERE PRIVILEGE IN ('CREATE TYPE', 'CREATE ANY TYPE')";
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
            return ShellOracleHelper.getTableDefinition(connection, schema, tableName);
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
        String owner = this.scopeOf(database, schema);
        String sql = "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ? AND NVL(NESTED, 'NO') = 'NO'";
        return this.count(database, owner, sql, owner);
    }

    // ===== 视图 =====

//    /**
//     * 查询视图信息(简要信息)
//     *
//     * @param database 库名称
//     * @param schema   模式名称
//     * @param viewName 视图名称
//     * @return 视图对象
//     */
//    public OracleView selectViewSimple(String database, String schema, String viewName) {
//        schema = this.scopeOf(database, schema);
//        DBViewSelectParam param = new DBViewSelectParam(null, schema, viewName);
//        param.setFull(false);
//        param.setSchema(schema);
//        param.setViewName(viewName);
//        return this.selectView(param);
//    }

    @Override
    public OracleView selectView(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String viewName = entry.getViewName();
            String definitionColumn = entry.isFull() ? "V.TEXT AS DEFINITION" : "NULL AS DEFINITION";
        try {
            String securityTypeColumn = this.supportsBequeath()
                    ? "V.BEQUEATH AS SECURITY_TYPE"
                    : "NULL AS SECURITY_TYPE";
            String sql = """
                    SELECT
                        V.VIEW_NAME,
                        V.READ_ONLY,
                        %s,
                        %s,
                        C.COMMENTS AS TABLE_COMMENT,
                        NULL AS "DLL"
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
                    """.formatted(definitionColumn, securityTypeColumn);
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
            OracleView view = new OracleView();
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String name = resultSet.getString("VIEW_NAME");
                String definition = entry.isFull()
                        ? ShellOracleHelper.stripViewReadOnlyClause(resultSet.getString("DEFINITION"))
                        : "";
                String tableComment = resultSet.getString("TABLE_COMMENT");
                view.setName(name);
                view.setSchema(schema);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setSecurityType(resultSet.getString("SECURITY_TYPE"));
                String readOnly = resultSet.getString("READ_ONLY");
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (entry.isFull()) {
                String createDefinition = ShellOracleHelper.getViewDefinition(connection, schema, viewName);
                String readOnly = ShellOracleHelper.getViewReadOnly(connection, schema, viewName);
                if (readOnly == null) {
                    readOnly = ShellOracleHelper.isViewReadOnly(createDefinition) ? "Y" : "N";
                }
                view.setCreateDefinition(createDefinition);
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
                if (StringUtil.isBlank(view.getSecurityType())) {
                    view.setSecurityType(parseSecurityType(createDefinition));
                }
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

//    /**
//     * 查询视图列表(简要信息)
//     *
//     * @param database 库名称
//     * @param schema   模式名称
//     * @return 视图列表
//     */
//    public List<OracleView> selectViewsSimple(String database, String schema) {
//        schema = this.scopeOf(database, schema);
//        DBViewSelectParam param = new DBViewSelectParam(null, schema, null);
//        param.setFull(false);
//        param.setSchema(schema);
//        return this.selectViews(param);
//    }

    @Override
    public List<OracleView> selectViews(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String viewName = entry.getViewName();
        try {
            List<OracleView> list = new ArrayList<>();
            String definitionColumn = entry.isFull() ? "V.TEXT AS DEFINITION" : "NULL AS DEFINITION";
            String securityTypeColumn = this.supportsBequeath()
                    ? "V.BEQUEATH AS SECURITY_TYPE"
                    : "NULL AS SECURITY_TYPE";
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        V.VIEW_NAME,
                        V.READ_ONLY,
                        %s,
                        %s,
                        C.COMMENTS AS TABLE_COMMENT,
                        NULL AS "DLL"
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
                    """.formatted(definitionColumn, securityTypeColumn));
            // 视图名按参数可选收窄
            if (StringUtil.isNotBlank(viewName)) {
                sql.append(" AND V.VIEW_NAME = ?");
            }
            this.printSql(sql.toString());
            Connection connection = this.connection(null, schema);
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
                OracleView view = new OracleView();
                String name = resultSet.getString("VIEW_NAME");
                String definition = entry.isFull()
                        ? ShellOracleHelper.stripViewReadOnlyClause(resultSet.getString("DEFINITION"))
                        : "";
                String tableComment = resultSet.getString("TABLE_COMMENT");
                view.setSchema(schema);
                view.setName(name);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setSecurityType(resultSet.getString("SECURITY_TYPE"));
                String readOnly = resultSet.getString("READ_ONLY");
                view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
                list.add(view);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (entry.isFull()) {
                for (OracleView view : list) {
                    String name = view.getName();
                    String createDefinition = ShellOracleHelper.getViewDefinition(connection, schema, name);
                    String readOnly = ShellOracleHelper.getViewReadOnly(connection, schema, name);
                    if (readOnly == null) {
                        readOnly = ShellOracleHelper.isViewReadOnly(createDefinition) ? "Y" : "N";
                    }
                    view.setCreateDefinition(createDefinition);
                    view.setUpdatable(!StringUtil.equalsIgnoreCase("Y", readOnly));
                    if (StringUtil.isBlank(view.getSecurityType())) {
                        view.setSecurityType(parseSecurityType(createDefinition));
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
    public List<OracleColumn> viewColumns(DBColumnSelectParam param) {
        String database = param.getDbName();
        String schema = this.scopeOf(param.getDbName(), param.getSchema());
        String viewName = param.getTableName();
        try {
            DBColumns<OracleColumn> columns = new DBColumns<>();
            String sql = """
                    SELECT
                        C.DATA_TYPE AS "Type",
                        C.DATA_TYPE_OWNER AS "TYPE_OWNER",
                        T.TYPECODE AS "TYPE_CODE",
                        C.COLUMN_NAME AS "Field",
                        CC.COMMENTS AS "Comment",
                        C.COLUMN_ID AS "POSITION",
                        C.DATA_DEFAULT AS "Default",
                        C.DATA_SCALE AS "DATA_SCALE",
                        C.DATA_PRECISION AS "DATA_PRECISION",
                        C.DATA_LENGTH AS "DATA_LENGTH",
                        C.CHAR_LENGTH AS "CHAR_LENGTH",
                        C.CHAR_USED AS "CHAR_USED",
                        C.VIRTUAL_COLUMN AS "VIRTUAL",
                        CASE WHEN C.NULLABLE = 'Y' THEN 'YES' ELSE 'NO' END AS "Null",
                        CASE WHEN CONS.COLUMN_NAME IS NOT NULL THEN 'PRI' ELSE '' END AS "Key"
                    FROM
                        ALL_TAB_COLS C
                    LEFT JOIN
                        ALL_COL_COMMENTS CC
                    ON
                        C.OWNER = CC.OWNER
                    AND
                        C.TABLE_NAME = CC.TABLE_NAME
                    AND
                        C.COLUMN_NAME = CC.COLUMN_NAME
                    LEFT JOIN
                        ALL_TYPES T
                    ON
                        T.OWNER = C.DATA_TYPE_OWNER
                    AND
                        T.TYPE_NAME = C.DATA_TYPE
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
                    AND
                        C.HIDDEN_COLUMN = 'NO'
                    """;
            Connection connection = this.connection(database, schema);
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
                OracleColumn column = new OracleColumn();
                column.parseKey(key);
                column.setName(field);
                column.setSize(columnSize(type, dataLength, resultSet.getInt("DATA_PRECISION"),
                        resultSet.getInt("CHAR_LENGTH"), resultSet.getString("CHAR_USED")));
                column.setDigits(dataScale);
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
                columns.add(column);
            }
            IOUtil.close(resultSet);
            for (OracleColumn column : columns) {
                if (column.isObjectType() || column.isCollectionType()) {
                    column.setTypeMeta(ShellOracleComplexValueUtil.loadTypeMeta(
                            connection, column.getTypeOwner(), column.getType()));
                }
            }
            this.initViewGeneratedColumns(connection, schema, viewName, columns);
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, viewName, columns, true);
            this.initViewPrimaryKeys(connection, schema, viewName, columns);
            // 返回排序后的数据
            return new ArrayList<>(columns.sortOfPosition());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<OracleRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        try {
            String schema = this.scopeOf(param.getDbName(), param.getSchema());
            String viewName = param.getTableName();
            Long start = param.getStart();
            Long limit = param.getLimit();
            List<? extends DBRecordFilter> filters = param.getFilters();
            List<? extends DBColumn> columns = param.getColumns();
            Connection connection = this.connection(null, schema);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, viewName, this.getDialect()));
            String filterCondition = DBUtil.buildCondition(filters);
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            String sql = builder.toString();
            if (start != null && limit != null) {
                sql = DBOraclePagination.paginate(sql, start, limit, this.selectVersion());
            }
            this.printSql(sql);
            List<OracleRecord> records = new ArrayList<>();
            // Oracle的LONG字段依赖结果集流。可更新性检查会执行另一条语句，
            // 必须放在主查询之前，否则同一连接上的结果集流会被关闭。
            boolean updatable = ShellOracleHelper.isViewUpdatable(connection, schema, viewName);
            DBColumns<OracleColumn> recordColumns = CollectionUtil.isEmpty(columns)
                    ? new DBColumns<>(this.viewColumns(new DBColumnSelectParam(param.getDbName(), schema, viewName)))
                    : DBColumns.of(columns);
            for (OracleColumn column : recordColumns) {
                column.setTableName(viewName);
            }
            List<Object[]> rows = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                DBUtil.printMetaData(resultSet);
                while (resultSet.next()) {
                    Object[] row = new Object[recordColumns.size()];
                    int index = 0;
                    for (OracleColumn column : recordColumns) {
                        row[index++] = resultSet.getObject(column.getName());
                    }
                    rows.add(row);
                }
            }
            // 对象和集合的转换会查询类型元数据，必须在结果集关闭后执行，
            // 避免再次中断同一连接上尚未读取完的LONG字段流。
            for (Object[] row : rows) {
                OracleRecord record = new OracleRecord(recordColumns, !updatable);
                int index = 0;
                for (OracleColumn column : recordColumns) {
                    Object data = row[index++];
                    if (column.isObjectType() || column.isCollectionType()) {
                        data = ShellOracleComplexValueUtil.toJsonValue(connection, data);
                    } else {
                        data = ShellOracleDataUtil.valueStandardization(connection, data);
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
        schema = this.scopeOf(database, schema);
        boolean result;
        try {
            String sql = "SELECT COUNT(*) FROM ALL_VIEWS WHERE OWNER = ? AND VIEW_NAME = ?";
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
            String sql = "SELECT COUNT(*) FROM ALL_OBJECTS WHERE OWNER = ? AND OBJECT_NAME = ? AND OBJECT_TYPE = ?";
            PreparedStatement statement = this.connection(null, schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, objectName);
            statement.setString(3, objectType);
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
        String sql = "SELECT USERNAME, DEFAULT_TABLESPACE, TEMPORARY_TABLESPACE FROM USER_USERS";
        try (PreparedStatement statement = this.connection(null, schema).prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getString(1)
                        + " (default=" + resultSet.getString(2)
                        + ", temporary=" + resultSet.getString(3) + ")";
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
            param.setIncludeSecurityType(this.supportsBequeath());
            List<String> sqlList = DBViewCreateSqlGenerator.generateSql(param, OracleViewCreateSqlGenerator.class);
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

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        Connection connection = null;
        try {
            param.setIncludeSecurityType(this.supportsBequeath());
            List<String> sqlList = DBViewAlertSqlGenerator.generateSql(param, OracleViewAlertSqlGenerator.class);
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
        String executable = ShellOracleHelper.stripLeadingComments(result);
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
     * supportsBequeath
     *
     * @return 是否支持
     */
    private boolean supportsBequeath() {
        return DBOraclePagination.supportsOffsetFetch(this.selectVersion());
    }

    /**
     * 查询索引列表
     *
     * @param database  库名称，Oracle 不使用
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 索引列表
     */
    public List<OracleIndex> indexes(String database, String schema, String tableName) {
        try {
            Connection connection = this.connection(null, schema);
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
                    LEFT JOIN
                        ALL_CONSTRAINTS P
                    ON
                        P.OWNER = I.OWNER
                    AND
                        P.INDEX_NAME = I.INDEX_NAME
                    AND
                        P.CONSTRAINT_TYPE = 'P'
                    WHERE
                        I.TABLE_OWNER = ?
                    AND
                        I.TABLE_NAME = ?
                    AND
                        P.OWNER IS NULL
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
            Map<String, OracleIndex> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String keyName = resultSet.getString("Key_name");
                // 主键类型的跳过
                if ("Primary".equalsIgnoreCase(keyName)) {
                    continue;
                }
                OracleIndex tableIndex = indexMap.get(keyName);
                String columnName = resultSet.getString("Column_name");
                if (tableIndex == null) {
                    int noneUnique = resultSet.getInt("Non_unique");
                    int seqInIndex = resultSet.getInt("Seq_in_index");
                    String indexType = resultSet.getString("Index_type");
                    tableIndex = new OracleIndex();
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

    @Override
    public void renameView(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldViewName = entry.getName();
        String newViewName = entry.getNewName();
        schema = this.scopeOf(database, schema);
        try {
            // 查询
            OracleView view = this.selectView(this.viewParam(database, schema, oldViewName));
            view.setName(newViewName);
            DBViewCreateParam<OracleView> param = new DBViewCreateParam<>(view);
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
        //try {
        //String sql = "ALTER VIEW " + DBUtil.wrap(schema, oldViewName, this.getDialect())
        //        + " RENAME TO " + DBUtil.wrap(schema, newViewName, this.getDialect());
        //Connection connection = this.connection(database, schema);
        //Statement statement = connection.createStatement();
        //this.printSql(sql);
        //statement.execute(sql);
        //IOUtil.close(statement);
        //} catch (Exception ex) {
        //    ex.printStackTrace();
        //    throw new ShellException(ex);
        //}
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        schema = this.scopeOf(database, schema);
        String definition = this.showCreateView(this.view(null, schema, viewName));
        try {
            String sql = ShellOracleHelper.renameCreateDefinition(definition, schema, newViewName);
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
    public void dropView(DBView p) {
        OracleView view = (OracleView) p;
        try {
            String sql = "DROP VIEW " + DBUtil.wrap(view.getSchema(), view.getName(), this.getDialect());
            Statement statement = this.connection(null, view.getSchema()).createStatement();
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
            return ShellOracleHelper.getViewDefinition(connection, schema, viewName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 初始化生成列列表
     *
     * @param connection 连接
     * @param schema 模式名称，可为空
     * @param viewName 视图名称
     * @param columns 字段列表
     */
    private void initViewGeneratedColumns(Connection connection, String schema, String viewName,
                                          DBColumns<OracleColumn> columns) throws SQLException {
        String sql = """
                SELECT DISTINCT C.COLUMN_NAME
                FROM ALL_DEPENDENCIES D
                JOIN ALL_TAB_COLS C
                  ON C.OWNER = D.REFERENCED_OWNER
                 AND C.TABLE_NAME = D.REFERENCED_NAME
                WHERE D.OWNER = ?
                  AND D.NAME = ?
                  AND D.REFERENCED_TYPE = 'TABLE'
                  AND C.VIRTUAL_COLUMN = 'YES'
                """;
        Set<String> generatedColumns = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    generatedColumns.add(resultSet.getString(1).toUpperCase(java.util.Locale.ROOT));
                }
            }
        }
        if (generatedColumns.isEmpty()) {
            return;
        }
        for (OracleColumn column : columns) {
            if (generatedColumns.contains(column.getName().toUpperCase(java.util.Locale.ROOT))) {
                column.setVirtual(true);
            }
        }
    }

    /**
     * 初始化主键
     *
     * @param connection 连接
     * @param schema 模式名称，可为空
     * @param viewName 视图名称
     * @param columns 字段列表
     */
    private void initViewPrimaryKeys(Connection connection, String schema, String viewName,
                                     DBColumns<OracleColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(viewName)
                || CollectionUtil.isEmpty(columns)) {
            return;
        }
        Set<String> primaryKeys = new HashSet<>();
        String dependencySql = """
                SELECT DISTINCT REFERENCED_OWNER, REFERENCED_NAME
                FROM ALL_DEPENDENCIES
                WHERE OWNER = ?
                  AND NAME = ?
                  AND REFERENCED_TYPE = 'TABLE'
                """;
        try (PreparedStatement statement = connection.prepareStatement(dependencySql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String owner = resultSet.getString(1);
                    String tableName = resultSet.getString(2);
                    if (StringUtil.isBlank(owner) || StringUtil.isBlank(tableName)) {
                        continue;
                    }
                    try (ResultSet keys = connection.getMetaData().getPrimaryKeys(null, owner, tableName)) {
                        while (keys.next()) {
                            primaryKeys.add(keys.getString("COLUMN_NAME"));
                        }
                    }
                }
            }
        }
        if (primaryKeys.isEmpty()) {
            return;
        }
        for (OracleColumn column : columns) {
            if (primaryKeys.contains(column.getName())) {
                column.setPrimaryKey(true);
            }
        }
    }

    @Override
    public int viewSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        String sql = "SELECT COUNT(*) FROM ALL_VIEWS WHERE OWNER = ?";
        return this.count(database, owner, sql, owner);
    }

    // ===== 字段 =====

    @Override
    public List<OracleColumn> selectColumns(DBColumnSelectParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DBColumns<OracleColumn> columns = new DBColumns<>();
            String sql = """
                    SELECT
                        C.DATA_TYPE AS "Type",
                        C.DATA_TYPE_OWNER AS "TYPE_OWNER",
                        T.TYPECODE AS "TYPE_CODE",
                        C.COLUMN_NAME AS "Field",
                        CC.COMMENTS AS "Comment",
                        C.COLUMN_ID AS "POSITION",
                        C.DATA_DEFAULT AS "Default",
                        C.DATA_SCALE AS "DATA_SCALE",
                        C.DATA_PRECISION AS "DATA_PRECISION",
                        C.DATA_LENGTH AS "DATA_LENGTH",
                        C.CHAR_LENGTH AS "CHAR_LENGTH",
                        C.CHAR_USED AS "CHAR_USED",
                        C.VIRTUAL_COLUMN AS "VIRTUAL",
                        CASE WHEN C.NULLABLE = 'Y' THEN 'YES' ELSE 'NO' END AS "Null",
                        CASE WHEN CONS.COLUMN_NAME IS NOT NULL THEN 'PRI' ELSE '' END AS "Key"
                    FROM
                        ALL_TAB_COLS C
                    LEFT JOIN
                        ALL_COL_COMMENTS CC
                    ON
                        C.OWNER = CC.OWNER
                    AND
                        C.TABLE_NAME = CC.TABLE_NAME
                    AND
                        C.COLUMN_NAME = CC.COLUMN_NAME
                    LEFT JOIN
                        ALL_TYPES T
                    ON
                        T.OWNER = C.DATA_TYPE_OWNER
                    AND
                        T.TYPE_NAME = C.DATA_TYPE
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
                    AND
                        C.HIDDEN_COLUMN = 'NO'
                    """;
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                Object def = resultSet.getObject("Default");
                if (def instanceof CharSequence sequence) {
                    def = sequence.toString().strip();
                }
                String key = resultSet.getString("Key");
                String type = resultSet.getString("Type");
                String field = resultSet.getString("Field");
                int position = resultSet.getInt("POSITION");
                String nullable = resultSet.getString("Null");
                int dataScale = resultSet.getInt("DATA_SCALE");
                String comment = resultSet.getString("Comment");
                int dataLength = resultSet.getInt("DATA_LENGTH");
                OracleColumn column = new OracleColumn();
                column.parseKey(key);
                column.setName(field);
                column.setSize(columnSize(type, dataLength, resultSet.getInt("DATA_PRECISION"),
                        resultSet.getInt("CHAR_LENGTH"), resultSet.getString("CHAR_USED")));
                column.setDigits(dataScale);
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
                    column.setGeneratedExpression(def instanceof CharSequence sequence
                            ? sequence.toString().strip() : null);
                    column.setDefaultValue(null);
                } else {
                    column.setDefaultValue(def);
                }
                columns.add(column);
            }
            IOUtil.close(resultSet);
            for (OracleColumn column : columns) {
                if (column.isObjectType() || column.isCollectionType()) {
                    try {
                        column.setTypeMeta(ShellOracleComplexValueUtil.loadTypeMeta(
                                connection, column.getTypeOwner(), column.getType()));
                    } catch (SQLException ex) {
                        JulLog.error("Exception caught", ex);
                    }
                }
            }
            // 初始化自动递增
            this.initAutoIncrement(connection, schema, tableName, columns, false);
            // 记录普通列的自动递增初始状态，避免首次编辑时被误判为原始值。
            for (OracleColumn column : columns) {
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
    private void initAutoIncrement(Connection connection, String schema, String name, DBColumns<OracleColumn> columns, boolean isView) throws SQLException {
        // 判断自增
        DatabaseMetaData dbmd = connection.getMetaData();
        ResultSet resultSet = dbmd.getColumns(null, schema, name, null);
        DBUtil.printMetaData(resultSet);
        while (resultSet.next()) {
            String columnName = resultSet.getString("COLUMN_NAME");
            String isAutoIncrement = resultSet.getString("IS_AUTOINCREMENT");
            boolean isIdentity = StringUtil.equalsIgnoreCase(isAutoIncrement, "YES");
            OracleColumn column = columns.column(columnName);
            if (column != null && isIdentity) {
                column.setAutoIncrement(isIdentity);
                column.setAutoIncrementType("IDENTITY");
            }
        }
        IOUtil.close(resultSet);
        if (isView) {
            return;
        }
        String triggerSql = "SELECT TRIGGER_NAME, TRIGGER_BODY FROM ALL_TRIGGERS WHERE OWNER = ? AND TABLE_NAME = ?";
        try (PreparedStatement triggerStatement = connection.prepareStatement(triggerSql)) {
            triggerStatement.setString(1, schema);
            triggerStatement.setString(2, name);
            try (ResultSet triggerResultSet = triggerStatement.executeQuery()) {
                while (triggerResultSet.next()) {
                    String triggerName = triggerResultSet.getString("TRIGGER_NAME");
                    String triggerBody = StringUtil.blankToDefault(triggerResultSet.getString("TRIGGER_BODY"), "");
                    for (OracleColumn column : columns) {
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
        java.util.regex.Matcher matcher = SEQUENCE_NEXTVAL.matcher(statement);
        if (!matcher.find()) {
            return null;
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
        Pattern target = Pattern.compile(":NEW\\s*\\.\\s*\"?" + normalizedColumn + "\"?", Pattern.CASE_INSENSITIVE);
        for (String statement : triggerBody.split(";")) {
            if (statement.toUpperCase(Locale.ROOT).contains("NEXTVAL") && target.matcher(statement).find()) {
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
        if (StringUtil.containsAnyIgnoreCase(type, "NUMBER", "DECIMAL", "NUMERIC", "FLOAT", "REAL", "DOUBLE PRECISION")
                && precision > 0) {
            return precision;
        }
        return "C".equalsIgnoreCase(charUsed) && charLength > 0 ? charLength : dataLength;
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
    public List<OracleCheck> selectChecks(DBCheckSelectParam param) {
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
                        OWNER AS "DB_NAME",
                        CONSTRAINT_NAME AS "NAME",
                        TABLE_NAME AS "TABLE_NAME",
                        SEARCH_CONDITION AS "CLAUSE"
                    FROM
                        ALL_CONSTRAINTS
                    WHERE
                        CONSTRAINT_TYPE = 'C'
                    AND
                        GENERATED = 'USER NAME'
                    AND
                        OWNER = ?
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND TABLE_NAME = ?");
            }
            if (StringUtil.isNotBlank(checkName)) {
                sql.append(" AND CONSTRAINT_NAME = ?");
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
            List<OracleCheck> checks = new ArrayList<>();
            while (resultSet.next()) {
                OracleCheck check = new OracleCheck();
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

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 查询检查约束列表
    //     *
    //     * @param schema    模式名称
    //     * @param tableName 表名称
    //     * @return 检查约束列表
    //     */
    //    public List<OracleCheck> selectChecks(String schema, String tableName) {
    //        return this.selectChecks(null, schema, tableName);
    //    }

    @Override
    public List<String> selectForeignKeyTables(String dbName, String schema) {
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
            PreparedStatement statement = this.connection(null, schema).prepareStatement(sql);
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
    public List<OracleForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String tableName = param.getTableName();
        schema = this.scopeOf(database, schema);
        try {
            // 模式为必备条件；表名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        AC.DELETE_RULE,
                        'NO ACTION' AS "UPDATE_RULE",
                        ACR.OWNER AS "PKTABLE_CAT",
                        AC.CONSTRAINT_NAME AS "FK_NAME",
                        AC.TABLE_NAME AS "TABLE_NAME",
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
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND AC.TABLE_NAME = ?");
            }
            sql.append(" ORDER BY AC.CONSTRAINT_NAME, ACC.POSITION");
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(2, tableName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, OracleForeignKey> foreignKeyMap = new LinkedHashMap<>();
            while (resultSet.next()) {
                String fkName = resultSet.getString("FK_NAME");
                String fkTableName = resultSet.getString("TABLE_NAME");
                String fkColumnName = resultSet.getString("FKCOLUMN_NAME");
                String pkColumnName = resultSet.getString("PKCOLUMN_NAME");
                String mapKey = fkTableName + "." + fkName;
                OracleForeignKey foreignKey = foreignKeyMap.get(mapKey);
                if (foreignKey == null) {
                    String pkTableName = resultSet.getString("PKTABLE_NAME");
                    String pkTableCat = resultSet.getString("PKTABLE_CAT");
                    String updateRule = resultSet.getString("UPDATE_RULE");
                    String deleteRule = resultSet.getString("DELETE_RULE");
                    foreignKey = new OracleForeignKey();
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
        // Oracle 单库实例，库参数仅用于连接定位
        try {
            Connection connection = this.connection(null, schema);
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 索引 =====

    @Override
    public List<OracleIndex> selectIndexes(DBIndexSelectParam param) {
        try {
            String schema = param.getScope();
            String tableNameFilter = param.getTableName();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        I.INDEX_NAME AS "Key_name",
                        I.TABLE_NAME AS "Table_name",
                        C.COLUMN_NAME AS "Column_name",
                        C.COLUMN_POSITION AS "Seq_in_index",
                        CASE WHEN I.UNIQUENESS = 'UNIQUE' THEN 0 ELSE 1 END AS "Non_unique",
                        I.INDEX_TYPE AS "Index_type"
                    FROM
                        ALL_INDEXES I
                    JOIN
                        ALL_IND_COLUMNS C
                    ON
                        I.OWNER = C.INDEX_OWNER
                    AND
                        I.INDEX_NAME = C.INDEX_NAME
                    LEFT JOIN
                        ALL_CONSTRAINTS P
                    ON
                        P.OWNER = I.OWNER
                    AND
                        P.INDEX_NAME = I.INDEX_NAME
                    AND
                        P.CONSTRAINT_TYPE IN ('P', 'U')
                    WHERE
                        I.TABLE_OWNER = ?
                    """);
            // 表名与索引名均为可选条件，按 AND 组合
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql.append(" AND I.TABLE_NAME = ?");
            }
            if (StringUtil.isNotBlank(param.getIndexName())) {
                sql.append(" AND I.INDEX_NAME = ?");
            } else {
                // 相关子查询写法会让 11g 在全模式索引列表上退化到数十秒；
                // 等价 LEFT JOIN + IS NULL 由优化器一次扫描完成，行集完全一致。
                sql.append("""
                         AND I.INDEX_TYPE NOT IN ('LOB', 'DOMAIN')
                         AND I.INDEX_TYPE NOT LIKE 'FUNCTION-BASED%'
                         AND P.OWNER IS NULL
                        """);
            }
            sql.append(" ORDER BY I.TABLE_NAME, I.INDEX_NAME, C.COLUMN_POSITION");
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
            Map<String, OracleIndex> indexMap = new LinkedHashMap<>();
            while (resultSet.next()) {
                String indexName = resultSet.getString("Key_name");
                OracleIndex index = indexMap.get(indexName);
                if (index == null) {
                    index = new OracleIndex();
                    index.setSchema(schema);
                    index.setName(indexName);
                    index.setTableName(resultSet.getString("Table_name"));
                    index.setSeqIndex(resultSet.getInt("Seq_in_index"));
                    index.type(resultSet.getString("Index_type"), resultSet.getInt("Non_unique"));
                    indexMap.put(indexName, index);
                }
                String columnName = resultSet.getString("Column_name");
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
     * @param database  库名称，Oracle 不使用
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 索引
     */
    public OracleIndex selectIndex(String database, String schema, String indexName) {
        List<OracleIndex> indexes = this.selectIndexes(new DBIndexSelectParam(database, schema, indexName));
        return indexes.isEmpty() ? null : indexes.getFirst();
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
        schema = this.scopeOf(database, schema);
        try {
            String sql = "SELECT COUNT(1) FROM ALL_INDEXES WHERE OWNER = ? AND INDEX_NAME = ?";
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
            return ShellOracleHelper.getIndexDefinition(connection, schema, indexName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        //        schema = this.scopeOf(database, schema);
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
        //                String executableSql = this.stripStatementTerminator(sql);
        //                this.printSql(executableSql);
        //                statement.executeUpdate(executableSql);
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
            String execSql = this.stripStatementTerminator(sql);
            list.add(execSql);
        }
        DBClient.super.executeIndexSql(database, schema, list);
    }

    // ===== 触发器 =====

    @Override
    public DBObjects<OracleTrigger> selectTriggers(DBTriggerSelectParam param) {
        try {
            String schema = param.getSchema();
            PreparedStatement statement;
            Connection connection = this.connection(null, schema);
            String actionStatementColumn = param.isFull()
                    ? "A.TRIGGER_BODY AS ACTION_STATEMENT"
                    : "NULL AS ACTION_STATEMENT";
            // 模式为必备条件；表名、触发器名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        A.TRIGGER_NAME,
                        A.TRIGGER_TYPE AS TRIGGER_TYPE,
                        A.TABLE_NAME AS EVENT_OBJECT_TABLE,
                        %s,
                        A.TRIGGERING_EVENT AS EVENT_MANIPULATION,
                        A.STATUS AS TRIGGER_STATUS,
                        NULL AS DLL
                    FROM
                        ALL_TRIGGERS A
                    WHERE
                        A.OWNER = ?
                    """.formatted(actionStatementColumn));
            if (StringUtil.isNotBlank(param.getTableName())) {
                sql.append(" AND A.TABLE_NAME = ?");
            }
            if (StringUtil.isNotBlank(param.getTriggerName())) {
                sql.append(" AND A.TRIGGER_NAME = ?");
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
            DBObjects<OracleTrigger> list = new DBObjects<>();
            while (resultSet.next()) {
                OracleTrigger trigger = new OracleTrigger();
                String name = resultSet.getString("TRIGGER_NAME");
                String type = resultSet.getString("TRIGGER_TYPE");
                String actionStatement = resultSet.getString("ACTION_STATEMENT");
                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
                String manipulation = resultSet.getString("EVENT_MANIPULATION");
                String status = resultSet.getString("TRIGGER_STATUS");
                trigger.setName(name);
                trigger.setSchema(schema);
                trigger.setTableName(tableName);
                trigger.initEnabled(status == null || !"DISABLED".equalsIgnoreCase(status.trim()));
                trigger.setDefinition(param.isFull()
                        ? ShellOracleHelper.fixTiggerDefinition(actionStatement) : "");
                trigger.setPolicy(type.contains("BEFORE") ? "BEFORE" : "AFTER", manipulation);
                list.add(trigger);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (param.isFull()) {
                for (OracleTrigger trigger : list) {
                    trigger.setCreateDefinition(ShellOracleHelper.getTriggerDefinition(connection, schema, trigger.getName()));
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
            return ShellOracleHelper.getTriggerDefinition(connection, schema, triggerName);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    // ===== 类型 =====

    @Override
    public void executeTypeSql(String database, String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        for (String sql : sqlList) {
            if (StringUtil.isBlank(sql)) {
                continue;
            }
            DBQueryResults<?> results = this.executeSql(database, schema, sql);
            String error = this.typeSqlError(results);
            if (error != null) {
                throw new ShellException("Type SQL failed: " + sql + " -> " + error);
            }
        }
    }

    /**
     * Oracle 的 executeSql 把服务端错误记录在结果对象里而不抛异常；
     * 类型重建必须识别这种失败，否则「先删后建」会丢掉旧对象。
     */
    private String typeSqlError(DBQueryResults<?> results) {
        if (results == null) {
            return "empty result";
        }
        if (!results.isSuccess()) {
            return StringUtil.blankToDefault(results.getErrMsg(), "outer failure");
        }
        if (results.getResults() == null || results.getResults().isEmpty()) {
            return "no statement result";
        }
        StringBuilder message = new StringBuilder();
        for (DBQueryResult result : results.getResults()) {
            if (!result.isSuccess() || StringUtil.isNotBlank(result.getMsg())) {
                message.append(StringUtil.blankToDefault(result.getMsg(), "statement failed")).append(';');
            }
        }
        return message.length() == 0 ? null : message.toString();
    }

    @Override
    public List<OracleTypeDefinition> selectTypes(DBTypeSelectParam param) {
        try {
            String scope = param.getScope();
            Connection connection = this.connection(null, scope);
            String sql = """
                    SELECT TYPE_NAME, TYPECODE
                    FROM ALL_TYPES
                    WHERE OWNER = ?
                      AND PREDEFINED = 'NO'
                      AND TYPECODE IN ('OBJECT', 'COLLECTION')
                    ORDER BY TYPE_NAME
                    """;
            this.printSql(sql);
            List<OracleTypeDefinition> types = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, scope);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        OracleTypeDefinition type = new OracleTypeDefinition();
                        type.setName(resultSet.getString("TYPE_NAME"));
                        type.setSchema(scope);
                        type.setObjectType(resultSet.getString("TYPECODE"));
                        types.add(type);
                    }
                }
            }
            String typeName = param.getTypeName();
            List<OracleTypeDefinition> matched = types;
            if (StringUtil.isNotBlank(typeName)) {
                matched = types.stream()
                        .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), typeName))
                        .toList();
            }
            if (matched.isEmpty()) {
                return matched;
            }
            // 创建语句、类型体是类型设计、showCreateType 与跨模式传输的直接输入，
            // 必须在此补齐；依赖关系用于决定建类型的先后顺序（被依赖的类型在前）。
            Map<String, OracleTypeDefinition> typeMap = new LinkedHashMap<>();
            for (OracleTypeDefinition type : types) {
                typeMap.put(type.getName().toUpperCase(Locale.ROOT), type);
            }
            this.collectTypeDependencies(connection, scope, typeMap, """
                    SELECT TYPE_NAME, ATTR_TYPE_NAME AS REFERENCED_NAME
                    FROM ALL_TYPE_ATTRS
                    WHERE OWNER = ? AND ATTR_TYPE_OWNER = ?
                    """);
            this.collectTypeDependencies(connection, scope, typeMap, """
                    SELECT TYPE_NAME, ELEM_TYPE_NAME AS REFERENCED_NAME
                    FROM ALL_COLL_TYPES
                    WHERE OWNER = ? AND ELEM_TYPE_OWNER = ?
                    """);
            this.collectTypeDependencies(connection, scope, typeMap, """
                    SELECT TYPE_NAME, SUPERTYPE_NAME AS REFERENCED_NAME
                    FROM ALL_TYPES
                    WHERE OWNER = ? AND SUPERTYPE_OWNER = ?
                    """);
            Set<String> typeBodies = new HashSet<>();
            String bodySql = "SELECT OBJECT_NAME FROM ALL_OBJECTS WHERE OWNER = ? AND OBJECT_TYPE = 'TYPE BODY'";
            try (PreparedStatement statement = connection.prepareStatement(bodySql)) {
                statement.setString(1, scope);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        typeBodies.add(resultSet.getString(1).toUpperCase(Locale.ROOT));
                    }
                }
            }
            for (OracleTypeDefinition type : matched) {
                type.setCreateDefinition(ShellOracleHelper.getTypeDefinition(connection, scope, type.getName()));
                if (typeBodies.contains(type.getName().toUpperCase(Locale.ROOT))) {
                    type.setBodyDefinition(ShellOracleHelper.getTypeBodyDefinition(connection, scope, type.getName()));
                }
            }
            return sortTypes(matched);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 采集类型之间的引用关系，用于按依赖顺序创建类型。
     *
     * @param connection 连接
     * @param schema     模式名称
     * @param typeMap    当前模式内的类型
     * @param sql        依赖查询语句，首列为类型名称，次列为被引用名称
     * @throws SQLException 异常
     */
    private void collectTypeDependencies(Connection connection, String schema,
                                         Map<String, OracleTypeDefinition> typeMap, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    OracleTypeDefinition type = typeMap.get(resultSet.getString(1).toUpperCase(Locale.ROOT));
                    String referenced = resultSet.getString(2);
                    if (type == null || StringUtil.isBlank(referenced)) {
                        continue;
                    }
                    String dependency = referenced.toUpperCase(Locale.ROOT);
                    if (typeMap.containsKey(dependency) && !type.getDependencies().contains(dependency)) {
                        type.getDependencies().add(dependency);
                    }
                }
            }
        }
    }

    /**
     * 按依赖关系排序类型，被依赖的类型排在前面。
     *
     * @param types 类型列表
     * @return 排序后的类型列表
     */
    private static List<OracleTypeDefinition> sortTypes(List<OracleTypeDefinition> types) {
        Map<String, OracleTypeDefinition> typeMap = new LinkedHashMap<>();
        for (OracleTypeDefinition type : types) {
            typeMap.put(type.getName().toUpperCase(Locale.ROOT), type);
        }
        List<OracleTypeDefinition> result = new ArrayList<>(types.size());
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (OracleTypeDefinition type : types) {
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
    private static void sortType(OracleTypeDefinition type, Map<String, OracleTypeDefinition> typeMap,
                                 Set<String> visited, Set<String> visiting, List<OracleTypeDefinition> result) {
        String name = type.getName().toUpperCase(Locale.ROOT);
        if (visited.contains(name) || visiting.contains(name)) {
            return;
        }
        visiting.add(name);
        for (String dependency : type.getDependencies()) {
            OracleTypeDefinition referenced = typeMap.get(dependency);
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
    public boolean existType(DBType object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String typeName = object.getName();
        String scope = this.scopeOf(database, schema);
        return !this.selectTypes(new DBTypeSelectParam(scope, scope, typeName)).isEmpty();
    }

    @Override
    public void dropType(DBType definition) {
        String scope = this.scopeOf(definition.getDbName(), definition.getSchema());
        String sql = "DROP TYPE " + DBUtil.wrap(scope, definition.getName(), this.getDialect()) + " FORCE";
        this.executeTypeSql(null, scope, List.of(sql));
    }

    @Override
    public String showCreateType(DBType object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String typeName = object.getName();
        // 旧实现：全量查询再逐个比对名称，触发全库类型的 DBMS_METADATA.GET_DDL；
        // 类型越多越慢，反复克隆场景下高频 GET_DDL 会放大会话游标压力，原文注释保留待清理
        // for (OracleTypeDefinition type : this.selectTypes(new DBTypeSelectParam(database, schema))) {
        //     if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) {
        //         ...
        //     }
        // }
        // 只查目标类型：selectTypes 仅对匹配项调用 getTypeDefinition，避免全库 DDL 拉取
        DBTypeSelectParam param = new DBTypeSelectParam(database, schema, typeName);
        for (OracleTypeDefinition type : this.selectTypes(param)) {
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

    @Override
    public OracleSequence selectSequence(DBSequenceSelectParam param) {
        String schema = this.scopeOf(param.getDbName(), param.getSchema());
        String sequenceName = param.getSequenceName();
        try {
            PreparedStatement statement;
            Connection connection = this.connection(null, schema);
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
                        NULL AS DLL
                    FROM
                        ALL_SEQUENCES
                    WHERE
                        SEQUENCE_OWNER = ?
                    AND
                        SEQUENCE_NAME = ?
                    """;
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, sequenceName);
            ResultSet resultSet = statement.executeQuery();
            OracleSequence sequence = new OracleSequence();
            sequence.setName(sequenceName);
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String createDefinition = ShellOracleHelper.getSequenceDefinition(connection, schema, sequenceName);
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
    public DBObjects<OracleSequence> selectSequences(DBSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
            String sequenceName = param.getSequenceName();
            PreparedStatement statement;
            Connection connection = this.connection(null, schema);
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
                        NULL AS DLL
                    FROM
                        ALL_SEQUENCES
                    WHERE
                        SEQUENCE_OWNER = ?
                    """;
            // 序列名按参数可选收窄
            if (StringUtil.isNotBlank(sequenceName)) {
                sql += " AND SEQUENCE_NAME = ?";
            }
            this.printSql(sql);
            statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(sequenceName)) {
                statement.setString(2, sequenceName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBObjects<OracleSequence> list = new DBObjects<>();
            while (resultSet.next()) {
                OracleSequence sequence = new OracleSequence();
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
                for (OracleSequence sequence : list) {
                    sequence.setCreateDefinition(ShellOracleHelper.getSequenceDefinition(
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
        // Oracle 单库实例，库参数仅用于连接定位
        try {
            Connection connection = this.connection(null, schema);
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
        try {
            String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, OracleSequenceCreateSqlGenerator.class);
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
        Connection connection = null;
        try {
            String schema = param.getSchema();
            param.originalSequence(this.selectSequence(new DBSequenceSelectParam(null, schema, param.getSequenceName())));
            param.setRestartSupported(this.supportsSequenceRestart());
            List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, OracleSequenceAlertSqlGenerator.class);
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
        String scope = this.scopeOf(database, schema);
        try {
            this.cloneSequence(new DBCloneParam(database, scope, oldSequenceName, newSequenceName, false));
            OracleSequence sequence = new OracleSequence();
            sequence.setSchema(scope);
            sequence.setName(oldSequenceName);
            this.dropSequence(sequence);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    //    @Override
    //    public List<OracleSequence> selectSequencesSimple(String database, String schema) {
    //        DBSequenceSelectParam param = new DBSequenceSelectParam(database, schema, null);
    //        param.setFull(false);
    //        param.setSchema(schema);
    //        param.setDbName(database);
    //        return this.selectSequences(param);
    //    }

    @Override
    public void cloneSequence(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String sequenceName = entry.getName();
        String newSequenceName = entry.getNewName();
        schema = this.scopeOf(database, schema);
        String definition = this.showCreateSequence(this.sequence(null, schema, sequenceName));
        try {
            String sql = ShellOracleHelper.renameCreateDefinition(definition, schema, newSequenceName);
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
    public void dropSequence(DBSequence sequence) throws SQLException {
            String sql = "DROP SEQUENCE " + DBUtil.wrap(sequence.getSchema(), sequence.getName(), this.getDialect());
        try {
            this.printSql(sql);
            Statement statement = this.getConnManager().getConnection(sequence.getSchema()).createStatement();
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
            Connection connection = this.connection(database, schema);
            return ShellOracleHelper.getSequenceDefinition(connection, schema, sequenceName);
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return size;
    }

    // ===== 例程（函数/过程） =====

    //    /**
    //     * 查询函数信息(简要信息)
    //     *
    //     * @param schema       模式名称
    //     * @param functionName 函数名称
    //     * @return 函数对象
    //     */
    //    public OracleFunction selectFunctionSimple(String schema, String functionName) {
    //        DBFunctionSelectParam param = new DBFunctionSelectParam(null, schema, functionName);
    //        param.setFull(false);
    //        param.setSchema(schema);
    //        param.setFunctionName(functionName);
    //        return this.selectFunction(param);
    //    }

    @Override
    public OracleFunction selectFunction(DBFunctionSelectParam entry) {
            String schema = entry.getSchema();
            String functionName = entry.getFunctionName();
        try {
            String sql = """
                    SELECT
                        P.AGGREGATE,
                        P.PIPELINED,
                        P.DETERMINISTIC,
                        P.AUTHID AS "SECURITY_TYPE",
                        NULL AS DLL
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
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, functionName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            OracleFunction function = new OracleFunction();
            function.setSchema(schema);
            function.setName(functionName);
            // 遍历结果集
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = entry.isFull()
                        ? ShellOracleHelper.getFunctionDefinition(connection, schema, functionName) : "";
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                String characteristic = "";
                if (entry.isFull()) {
                    List<OracleRoutineParam> params = this.listRoutineParam(new DBRoutineParamSelectParam(null, schema, functionName, "FUNCTION"));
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
                if (StringUtil.isBlank(securityType) && entry.isFull()) {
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

    //    /**
    //     * 查询函数列表(简要信息)
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @return 函数列表
    //     */
    //    public List<OracleFunction> selectFunctionsSimple(String database, String schema) {
    //        schema = this.scopeOf(database, schema);
    //        DBFunctionSelectParam param = new DBFunctionSelectParam(null, schema, null);
    //        param.setFull(false);
    //        param.setSchema(schema);
    //        return this.selectFunctions(param);
    //    }

    @Override
    public List<OracleFunction> selectFunctions(DBFunctionSelectParam entry) {
            String schema = entry.getSchema();
            String functionName = entry.getFunctionName();
        try {
            List<OracleFunction> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        P.AGGREGATE,
                        P.PIPELINED,
                        P.DETERMINISTIC,
                        P.AUTHID AS "SECURITY_TYPE",
                        O.OBJECT_NAME AS "ROUTINE_NAME",
                        NULL AS DLL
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
                    """);
            // 函数名按参数可选收窄
            if (StringUtil.isNotBlank(functionName)) {
                sql.append(" AND O.OBJECT_NAME = ?");
            }
            this.printSql(sql.toString());
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql.toString());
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
                OracleFunction function = new OracleFunction();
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
            if (entry.isFull()) {
                for (OracleFunction function : list) {
                    String createDefinition = ShellOracleHelper.getFunctionDefinition(
                            connection, schema, function.getName());
                    function.setParams(this.listRoutineParam(new DBRoutineParamSelectParam(null, schema, function.getName(), "FUNCTION")));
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

    //    /**
    //     * 查询存储过程信息(简要信息)
    //     *
    //     * @param schema        模式名称
    //     * @param procedureName 过程名称
    //     * @return 存储过程对象
    //     */
    //    public OracleProcedure selectProcedureSimple(String schema, String procedureName) {
    //        DBProcedureSelectParam param = new DBProcedureSelectParam(null, schema, procedureName);
    //        param.setFull(false);
    //        param.setSchema(schema);
    //        param.setProcedureName(procedureName);
    //        return this.selectProcedure(param);
    //    }

    @Override
    public OracleProcedure selectProcedure(DBProcedureSelectParam param) {
        try {
            String schema = param.getSchema();
            String produceName = param.getProcedureName();
            String sql = """
                    SELECT
                        P.AGGREGATE,
                        P.PIPELINED,
                        P.DETERMINISTIC,
                        P.AUTHID AS "SECURITY_TYPE",
                        NULL AS DLL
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
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, produceName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            OracleProcedure procedure = new OracleProcedure();
            procedure.setSchema(schema);
            procedure.setName(produceName);
            // 遍历结果集
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = param.isFull()
                        ? ShellOracleHelper.getProcedureDefinition(connection, schema, produceName) : "";
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<OracleRoutineParam> params = this.listRoutineParam(new DBRoutineParamSelectParam(null, schema, produceName, "PROCEDURE"));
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
    public List<OracleProcedure> selectProcedures(DBProcedureSelectParam param) {
        try {
            String schema = param.getSchema();
            String procedureName = param.getProcedureName();
            List<OracleProcedure> list = new ArrayList<>();
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        P.AGGREGATE,
                        P.PIPELINED,
                        P.DETERMINISTIC,
                        P.AUTHID AS "SECURITY_TYPE",
                        O.OBJECT_NAME AS "ROUTINE_NAME",
                        NULL AS DLL
                    FROM
                        ALL_OBJECTS O
                    LEFT JOIN
                        ALL_PROCEDURES P ON O.OWNER = P.OWNER AND O.OBJECT_NAME = P.OBJECT_NAME
                    WHERE
                        O.OWNER = ?
                    AND
                        O.OBJECT_TYPE = 'PROCEDURE'
                    """);
            // 过程名按参数可选收窄
            if (StringUtil.isNotBlank(procedureName)) {
                sql.append(" AND O.OBJECT_NAME = ?");
            }
            this.printSql(sql.toString());
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql.toString());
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
                OracleProcedure procedure = new OracleProcedure();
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
                for (OracleProcedure procedure : list) {
                    String createDefinition = ShellOracleHelper.getProcedureDefinition(
                            connection, schema, procedure.getName());
                    procedure.setParams(this.listRoutineParam(new DBRoutineParamSelectParam(null, schema, procedure.getName(), "PROCEDURE")));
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
    public List<OracleRoutineParam> listRoutineParam(DBRoutineParamSelectParam entry) throws Exception {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String routineName = entry.getRoutineName();
        String routineType = entry.getRoutineType();
        String scope = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, scope);
            String sql = """
                    SELECT
                    	A.POSITION,
                    	NVL(A.TYPE_NAME, A.DATA_TYPE) AS DATA_TYPE,
                    	COALESCE(NULLIF(A.DATA_PRECISION, 0), NULLIF(A.CHAR_LENGTH, 0), A.DATA_LENGTH) AS DATA_SIZE,
                    	A.DATA_SCALE AS DIGITS,
                    	A.IN_OUT AS PARAMETER_MODE,
                    	A.ARGUMENT_NAME AS PARAMETER_NAME,
                    	A.DEFAULT_VALUE,
                    	A.CHARACTER_SET_NAME
                    FROM
                    	ALL_ARGUMENTS A
                    WHERE
                    	A.OWNER = ?
                    AND
                    	A.OBJECT_NAME = ?
                    AND
                    	A.PACKAGE_NAME IS NULL
                    	AND A.OBJECT_ID = (
                    		SELECT O.OBJECT_ID
                    		FROM ALL_OBJECTS O
                    		WHERE O.OWNER = A.OWNER
                    		AND O.OBJECT_NAME = A.OBJECT_NAME
                    		AND O.OBJECT_TYPE = ?
                    	)
                    """;
            List<OracleRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, routineName);
            statement.setString(3, routineType.toUpperCase(Locale.ROOT));
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                OracleRoutineParam param = new OracleRoutineParam();
                param.setValue(resultSet.getString("DEFAULT_VALUE"));
                param.setSize(resultSet.getInt("DATA_SIZE"));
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
            JulLog.error("Exception caught", ex);
        }
        return Collections.emptyList();
    }

    /**
     * routineBody
     *
     * @param createDefinition 参数
     * @return 结果
     */
    private static String routineBody(String createDefinition) {
        if (StringUtil.isBlank(createDefinition)) {
            return "";
        }
        String upper = createDefinition.toUpperCase(Locale.ROOT);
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

    /**
     * parseSecurityType
     *
     * @param definition 定义对象
     * @return 结果
     */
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

    /**
     * assertFunctionValid
     *
     * @param connection 连接
     * @param schema 模式名称，可为空
     * @param functionName 函数名称
     */
    private void assertFunctionValid(Connection connection, String schema, String functionName) throws SQLException {
        String sql = """
                SELECT STATUS
                FROM ALL_OBJECTS
                WHERE OWNER = ?
                AND OBJECT_NAME = ?
                AND OBJECT_TYPE = 'FUNCTION'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, functionName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next() || !"VALID".equalsIgnoreCase(resultSet.getString("STATUS"))) {
                    StringBuilder detail = new StringBuilder("Oracle function compilation failed: ")
                            .append(schema).append('.').append(functionName);
                    String errorSql = """
                            SELECT LINE, POSITION, TEXT
                            FROM ALL_ERRORS
                            WHERE OWNER = ?
                            AND NAME = ?
                            AND TYPE = 'FUNCTION'
                            ORDER BY SEQUENCE
                            """;
                    try (PreparedStatement errorStatement = connection.prepareStatement(errorSql)) {
                        errorStatement.setString(1, schema);
                        errorStatement.setString(2, functionName);
                        try (ResultSet errors = errorStatement.executeQuery()) {
                            while (errors.next()) {
                                detail.append("\nLINE ").append(errors.getInt("LINE"))
                                        .append(", POSITION ").append(errors.getInt("POSITION"))
                                        .append(": ").append(errors.getString("TEXT"));
                            }
                        }
                    }
                    throw new ShellException(detail.toString());
                }
            }
        }
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        OracleFunction function = (OracleFunction) param.getFunction();
        try {
            if (function == null || StringUtil.isBlank(function.getReturnType())) {
                throw new ShellException("Oracle function return type is required");
            }
            Connection connection = this.connection(null, param.getSchema());
            // Oracle 会拒绝标量返回 + PIPELINED、PIPELINED + RESULT_CACHE、OUT 参数 + RESULT_CACHE。
            // 设计页复选框彼此独立，保存时按真库元数据归一化，避免生成必然编译失败的 DDL。
            OracleFunctionCharacteristicHelper.normalizeForSave(function, connection, param.getSchema());
            String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, OracleFunctionCreateSqlGenerator.class);
            this.printSql(sql);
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
            String sql = DBProcedureCreateSqlGenerator.generateSqlSingle(param, OracleProcedureCreateSqlGenerator.class);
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
            OracleFunction function = (OracleFunction) param.getFunction();
            if (function != null && StringUtil.isBlank(function.getReturnType())) {
                OracleFunction original = (OracleFunction) this.selectFunction(this.functionParam(param.getDbName(), param.getSchema(), function.getName()));
                if (original != null && StringUtil.isNotBlank(original.getReturnType())) {
                    function.setReturnParam(original.getReturnParam());
                }
            }
            if (function == null || StringUtil.isBlank(function.getReturnType())) {
                throw new ShellException("Oracle function return type is required");
            }
            Connection connection = this.connection(null, param.getSchema());
            // 与新建路径一致：修改保存同样归一化互不兼容的函数特征。
            OracleFunctionCharacteristicHelper.normalizeForSave(function, connection, param.getSchema());
            Statement statement = connection.createStatement();
            String sql = DBFunctionAlertSqlGenerator.generateSqlSingle(param, OracleFunctionAlertSqlGenerator.class);
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            this.assertFunctionValid(connection, param.getSchema(), function.getName());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        try {
            String sql = DBProcedureAlertSqlGenerator.generateSqlSingle(param, OracleProcedureAlertSqlGenerator.class);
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
    public void renameFunction(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldFunctionName = entry.getName();
        String newFunctionName = entry.getNewName();
        schema = this.scopeOf(database, schema);
        try {
            this.cloneFunction(new DBRenameParam(database, schema, oldFunctionName, newFunctionName));
            OracleFunction function = new OracleFunction();
            function.setSchema(schema);
            function.setName(oldFunctionName);
            this.dropFunction(function);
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
        schema = this.scopeOf(database, schema);
        try {
            this.cloneProcedure(new DBRenameParam(database, schema, oldProcedureName, newProcedureName));
            OracleProcedure procedure = new OracleProcedure();
            procedure.setSchema(schema);
            procedure.setName(oldProcedureName);
            this.dropProcedure(procedure);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneFunction(DBRenameParam entry) {
        String schema = entry.getSchema();
        String newFunctionName = entry.getNewName();
        String functionName = entry.getName();
        String sql = this.showCreateFunction(this.function(null, schema, functionName));
        try {
            if (StringUtil.isBlank(sql)) {
                throw new ShellException("Function definition is empty");
            }
            sql = ShellOracleHelper.renameRoutineDefinition(sql, "FUNCTION", functionName, newFunctionName);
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
        String sql = this.showCreateProcedure(this.procedure(null, schema, procedureName));
        try {
            if (StringUtil.isBlank(sql)) {
                throw new ShellException("Procedure definition is empty");
            }
            sql = ShellOracleHelper.renameRoutineDefinition(sql, "PROCEDURE", procedureName, newProcedureName);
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
            String sql = "DROP FUNCTION " + DBUtil.wrap(function.getSchema(), function.getName(), this.getDialect());
        try {
            this.printSql(sql);
            Statement statement = this.connection(null, function.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropProcedure(DBProcedure routine) throws Exception {
            String sql = "DROP PROCEDURE " + DBUtil.wrap(routine.getSchema(), routine.getName(), this.getDialect());
        try {
            this.printSql(sql);
            Statement statement = this.connection(null, routine.getSchema()).createStatement();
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
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            return ShellOracleHelper.getFunctionDefinition(connection, schema, functionName);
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
        schema = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, schema);
            return ShellOracleHelper.getProcedureDefinition(connection, schema, procedureName);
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
                    ALL_OBJECTS
                WHERE
                    OWNER = ?
                AND
                    OBJECT_TYPE = 'FUNCTION'
                """;
        return this.count(database, owner, sql, owner);
    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 执行SQL语句
    //     *
    //     * @param schema 模式名称
    //     * @param sql    SQL语句
    //     * @return 执行结果
    //     */
    //    public DBQueryResults<ShellOracleExecuteResult> executeSql(String schema, String sql) {
    //        return this.executeSql(null, schema, sql);
    //    }

    //    /**
    //     * 执行SQL语句
    //     *
    //     * @param sql SQL语句
    //     * @return 执行结果
    //     */
    //    public DBQueryResults<ShellOracleExecuteResult> executeSql(String sql) {
    //        return this.executeSql(null, sql);
    //    }

    // 已下线：单作用域批量插入入口，统一使用 insertBatch(database, schema, sqlList)

    @Override
    public int procedureSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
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
        return this.count(database, owner, sql, owner);
    }

    // ===== 记录 =====

    @Override
    public OracleRecord selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> param =
                (DBRecordSelectParam<OracleColumn, OracleRecordPrimaryKey>) p;
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.connection(null, schema);
            OracleRecordPrimaryKey primaryKey = (OracleRecordPrimaryKey) param.getPrimaryKey();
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
            DBColumns<OracleColumn> columns = ShellOracleHelper.parseColumns(resultSet);
            OracleRecord record = new OracleRecord(columns);
            while (resultSet.next()) {
                for (OracleColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    if (column.isObjectType() || column.isCollectionType()) {
                        data = ShellOracleComplexValueUtil.toJsonValue(connection, data);
                    } else {
                        data = ShellOracleDataUtil.valueStandardization(connection, data);
                    }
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
    public List<OracleRecord> selectRecords(DBRecordSelectParam<?, ?> param) {
        try {
            Connection connection = this.connection(null, param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), this.getDialect()));
            String filterCondition = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            String sql = builder.toString();
            if (param.hasPageControl()) {
                sql = DBOraclePagination.paginate(sql, param.getStart(), param.getLimit(), this.selectVersion());
            }
            this.printSql(sql);
            Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            DBUtil.printMetaData(resultSet);
            List<OracleRecord> records = new ArrayList<>();
            List<OracleColumn> columns;
            if (param.getColumns() != null) {
                columns = param.columns();
            } else {
                columns = ShellOracleHelper.parseColumns(resultSet);
            }
            while (resultSet.next()) {
                OracleRecord record = new OracleRecord(columns, param.isReadonly());
                for (OracleColumn column : columns) {
                    Object data;
                    if (column.isObjectType() || column.isCollectionType()) {
                        data = resultSet.getObject(column.getName());
                    } else {
                        data = column.supportJson()
                                ? resultSet.getString(column.getName())
                                : resultSet.getObject(column.getName());
                    }
                    if (column.supportJson() && data instanceof CharSequence sequence) {
                        data = DBDataUtil.normalizeJson(sequence.toString());
                    }
                    if (column.isObjectType() || column.isCollectionType()) {
                        data = ShellOracleComplexValueUtil.toJsonValue(connection, data);
                    } else {
                        data = ShellOracleDataUtil.valueStandardization(connection, data);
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
    public long insertRecord(DBRecordInsertParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordInsertParam<?> param = (DBRecordInsertParam<?>) p;
        if (param == null || param.getRecord() == null) {
            return 0;
        }
        try {
            OracleRecordPrimaryKey primaryKey = (OracleRecordPrimaryKey) param.getPrimaryKey();
            boolean returnGeneratedKey = this.shouldReturnGeneratedKey(primaryKey);
            DBRecordData recordData = param.getRecord();
            List<DBColumn> insertColumns = recordData.entries().stream()
                    .map(Map.Entry::getKey)
                    // 序列/IDENTITY 列只有在未赋值时才交给数据库生成；显式值必须进入 INSERT，
                    // 否则 GENERATED BY DEFAULT AS IDENTITY 与序列默认值列会静默吞掉用户输入。
                    .filter(column -> !recordData.isDefaultValueSequence(column.getName())
                            || recordData.value(column.getName()) != null)
                    .toList();
            boolean directLobInsert = insertColumns.stream()
                    .anyMatch(column -> this.isLobColumn(column) || this.isComplexType(column));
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
            if (directLobInsert) {
                return this.insertRecordDirect(connection, insertSql, insertColumns, recordData, primaryKey,
                        param.getSchema(), param.getTableName());
            }
            String sql = insertSql;
            if (returnGeneratedKey) {
                sql = "BEGIN " + sql + " RETURNING "
                        + DBUtil.wrap(primaryKey.getColumnName(), this.getDialect())
                        + " INTO ?; END;";
            }
            this.printSql(sql);
            CallableStatement statement = connection.prepareCall(sql);
            int index = 1;
            for (DBColumn column : insertColumns) {
                index = this.bindInsertValue(statement, column,
                        recordData.value(column.getName()), index);
            }
            if (returnGeneratedKey) {
                statement.registerOutParameter(index, java.sql.Types.NUMERIC);
            }
            int count;
            if (returnGeneratedKey) {
                statement.execute();
                count = 1;
            } else {
                count = statement.executeUpdate();
            }
            // 处理自动递增值
            if (primaryKey != null) {
                Long explicitKey = this.explicitInsertKey(recordData, primaryKey);
                Long newId;
                // 显式主键值直接回写；此时本会话未调用 NEXTVAL，不能查 CURRVAL。
                if (explicitKey != null) {
                    newId = explicitKey;
                } else if (returnGeneratedKey) {
                    newId = statement.getLong(index);
                } else {// 处理序列值
                    newId = this.getSequenceCurrVal(statement, primaryKey.getColumn());
                    primaryKey.setData(newId);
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
                                   DBRecordData recordData, OracleRecordPrimaryKey primaryKey,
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
                                       DBRecordData recordData, OracleRecordPrimaryKey primaryKey) throws Exception {
        boolean returnGeneratedKey = this.shouldReturnGeneratedKey(primaryKey);
        this.printSql(insertSql);
        int count;
        Long generatedKey = null;
        if (returnGeneratedKey) {
            try (PreparedStatement statement = connection.prepareStatement(
                    insertSql, new String[]{primaryKey.getColumnName()})) {
                this.bindInsertValues(statement, insertColumns, recordData);
                count = statement.executeUpdate();
                try (ResultSet resultSet = statement.getGeneratedKeys()) {
                    if (resultSet.next()) {
                        generatedKey = resultSet.getLong(1);
                    }
                }
            }
        } else {
            try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                this.bindInsertValues(statement, insertColumns, recordData);
                count = statement.executeUpdate();
            }
            if (returnGeneratedKey) {
                generatedKey = this.getAutoIncrementCurrVal(connection, primaryKey.getColumn());
            }
        }
        if (generatedKey == null && primaryKey != null && primaryKey.getColumn().isDefaultValueSequence()) {
            Long explicitKey = this.explicitInsertKey(recordData, primaryKey);
            generatedKey = explicitKey != null
                    ? explicitKey
                    : this.getAutoIncrementCurrVal(connection, primaryKey.getColumn());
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
     * Oracle 11g不允许在同一条语句中同时绑定超过4000字节的LONG和LOB数据，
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
                                  DBRecordData recordData, OracleRecordPrimaryKey primaryKey,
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
            Long explicitKey = this.explicitInsertKey(recordData, primaryKey);
            generatedKey = explicitKey != null
                    ? explicitKey
                    : this.getAutoIncrementCurrVal(connection, primaryKey.getColumn());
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
        if (value == null) {
            if (column instanceof OracleColumn oracleColumn
                    && (oracleColumn.isObjectType() || oracleColumn.isCollectionType())) {
                ShellOracleComplexValueUtil.setNull(statement, index, oracleColumn);
            } else {
                statement.setNull(index, Types.NULL);
            }
        } else if (column == null) {
            DBUtil.setVal(statement, value, index);
        } else if (column instanceof OracleColumn oracleColumn
                && (oracleColumn.isObjectType() || oracleColumn.isCollectionType())) {
            Object jdbcValue = ShellOracleComplexValueUtil.toJdbcValue(connection, oracleColumn, value);
            if (jdbcValue == null) {
                ShellOracleComplexValueUtil.setNull(statement, index, oracleColumn);
            } else if (ShellDriverReflectionUtil.isType(jdbcValue, "oracle.sql.Datum")) {
                this.setOracleObject(statement, index, jdbcValue);
            } else {
                statement.setObject(index, jdbcValue,
                        oracleColumn.isCollectionType() ? Types.ARRAY : Types.STRUCT);
            }
        } else if (this.isXmlTypeColumn(column) && value instanceof CharSequence sequence) {
            String text = sequence.toString();
            if (text.isEmpty()) {
                statement.setNull(index, Types.NULL);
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
     * valuePlaceholder
     *
     * @param column 字段
     * @param value 值
     * @return 结果
     */
    private String valuePlaceholder(DBColumn column, Object value) {
        if (this.useInlineComplexLiteral(column, value)) {
            return ShellOracleComplexValueUtil.toSqlLiteral((OracleColumn) column, value);
        }
        if (this.isXmlTypeColumn(column) && this.hasXmlContent(value)) {
            return "XMLTYPE(?)";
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
        if (!(column instanceof OracleColumn oracleColumn)
                || (!oracleColumn.isObjectType() && !oracleColumn.isCollectionType())) {
            return false;
        }
        // UDT空值使用SQL NULL字面量，避免DBMS_PICKLER生成超长内部标识符(ORA-01948)。
        return oracleColumn.isObjectType()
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
     * 绑定 TIMESTAMP WITH TIME ZONE 参数
     * <p>
     * ojdbc8 起原生支持 {@code setObject(index, OffsetDateTime)}，11g/23c 实例实测均可用；
     * 早期实现走反射构造 {@code oracle.sql.TIMESTAMPTZ} 再调 {@code setOracleObject}，
     * 连接池的 {@code OraclePreparedStatementWrapper} 并不暴露该方法，会退化成
     * {@code ORA-17004: 列类型无效}。
     *
     * @param connection 连接
     * @param statement  语句
     * @param index      参数位置
     * @param value      值
     * @throws SQLException 异常
     */
    private void bindTimestampTz(Connection connection, PreparedStatement statement,
                                 int index, Object value) throws SQLException {
        OffsetDateTime dateTime = this.toOffsetDateTime(value);
        if (dateTime != null) {
            statement.setObject(index, dateTime);
        } else if (value instanceof CharSequence sequence) {
            // 非 ISO 文本交由 Oracle 隐式转换
            statement.setString(index, sequence.toString());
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
    private void setOracleObject(PreparedStatement statement, int index, Object value)
            throws SQLException {
        try {
            ShellDriverReflectionUtil.invoke(statement, "setOracleObject", index, value);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            throw new SQLException("Failed to bind Oracle JDBC object", ex);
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
        return column instanceof OracleColumn oracleColumn
                && (oracleColumn.isObjectType() || oracleColumn.isCollectionType());
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isLongColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "LONG", "LONG RAW");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isActualLobColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "CLOB", "NCLOB", "BLOB");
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
        return StringUtil.equalsIgnoreCase(column.getType(), "XMLTYPE");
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
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "CLOB", "LONG");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isNclobColumn(DBColumn column) {
        return StringUtil.equalsIgnoreCase(column.getType(), "NCLOB");
    }

    /**
     * 判断是否字段
     *
     * @param column 字段
     * @return 是否成立
     */
    private boolean isBlobColumn(DBColumn column) {
        return StringUtil.equalsAnyIgnoreCase(column.getType(), "BLOB", "LONG RAW");
    }

    /**
     * 读取 INSERT 中显式给出的主键值。
     *
     * <p>显式给序列/IDENTITY 列赋值时本会话未调用 NEXTVAL，此时查 CURRVAL 会 ORA-08002；
     * 应直接把用户输入作为生成键回写。</p>
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 显式主键值，未显式给出时返回 null
     */
    private Long explicitInsertKey(DBRecordData recordData, OracleRecordPrimaryKey primaryKey) {
        if (recordData == null || primaryKey == null) {
            return null;
        }
        Object value = recordData.value(primaryKey.getColumnName());
        if (value == null) {
            return null;
        }
        try {
            return new java.math.BigDecimal(value.toString()).longValue();
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 获取对象
     *
     * @param connection 连接
     * @param column 字段
     * @return 结果
     */
    private Long getAutoIncrementCurrVal(Connection connection, OracleColumn column) throws SQLException {
        String sequenceName = StringUtil.blankToDefault(
                column.getAutoIncrementSequenceName(), column.getSequenceName());
        if (StringUtil.isBlank(sequenceName)) {
            return null;
        }
        // 序列名可能来自触发器或DATA_DEFAULT，可能已经带模式名/引号
        String sql = "SELECT " + sequenceName + ".CURRVAL FROM DUAL";
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordUpdateParam<?> param = (DBRecordUpdateParam<?>) p;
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
                OracleRecordPrimaryKey primaryKey = (OracleRecordPrimaryKey) param.getPrimaryKey();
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
     * Oracle 11g 同一 UPDATE 中不能同时绑定 LOB 和 LONG，按普通列、LOB 分组更新。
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
        long count = 0;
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
        DBRecordUpdateParam<OracleRecordPrimaryKey> subParam = new DBRecordUpdateParam<>(null, param.getSchema());
        subParam.setSchema(param.getSchema());
        subParam.setTableName(param.getTableName());
        subParam.setRecord(param.getRecord());
        subParam.setUpdateRecord(data);
        subParam.setPrimaryKey((OracleRecordPrimaryKey) param.getPrimaryKey());
        try {
            return this.updateRecord(subParam);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordDeleteParam<?> param = (DBRecordDeleteParam<?>) p;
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
                OracleRecordPrimaryKey primaryKey = (OracleRecordPrimaryKey) param.getPrimaryKey();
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
    //     * 简单执行SQL
    //     *
    //     * @param schema 模式名称
    //     * @param sql    SQL语句
    //     */
    //    public void executeSqlSimple(String schema, String sql) {
    //        this.executeSqlSimple(null, schema, sql);
    //    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        String scope = this.scopeOf(database, schema);
        Connection connection = null;
        int result = 0;
        try {
            connection = newConnection ? this.getConnManager().newConnection(scope) : this.connection(database, scope);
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
    public ShellOracleExecuteResult executeSingleSql(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        Connection connection = null;
        ShellOracleExecuteResult result = new ShellOracleExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.ORACLE);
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
    public DBQueryResults<ShellOracleExecuteResult> executeSql(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        DBQueryResults<ShellOracleExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean autoCommit = true;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.ORACLE);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // 查询页按 psql 的自动提交语义逐条执行，避免关闭连接时回滚未提交的 DDL/DML；
            // 用户显式写 COMMIT/ROLLBACK 时仍由数据库按语句执行。
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            for (String execSql : list) {
                ShellOracleExecuteResult result = new ShellOracleExecuteResult();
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

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        Connection connection = null;
        try {
            String executableSql = this.stripStatementTerminator(sql);
            this.printSql(executableSql);
            connection = this.connection(database, schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            statement.execute(executableSql);
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            if (!ShellOracleHelper.isIgnorableDropError(sql, ex)) {
                JulLog.warn("sql:\n{}", sql);
                JulLog.error("Exception caught", ex);
            }
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    @Override
    public DBQueryResults<ShellOracleExplainResult> explainSql(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        DBQueryResults<ShellOracleExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.ORACLE);
            List<String> list = parser.parseSql();
            connection = this.connection(null, schema);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellOracleExplainResult result = new ShellOracleExplainResult();
                try {
                    String statementId = "EASYSHELL_" + System.nanoTime();
                    String explainSql = "EXPLAIN PLAN SET STATEMENT_ID = '" + statementId + "' FOR " + execSql.stripLeading();
                    result.setContent(explainSql);
                    long startTime = System.nanoTime();
                    statement.executeUpdate(explainSql);
                    String planSql = """
                            SELECT ID, PARENT_ID, OPERATION, OPTIONS, OBJECT_NAME, COST, CARDINALITY
                            FROM PLAN_TABLE
                            WHERE STATEMENT_ID = '""" + statementId + "' ORDER BY ID";
                    ResultSet resultSet = statement.executeQuery(planSql);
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
        ResultSet rs = statement.getGeneratedKeys();
        Long newId = null;
        if (rs.next()) {
            // Oracle 的 RETURN_GENERATED_KEYS 可能返回 ROWID 而非数值主键，
            // 直接 getLong 会抛 ORA-17004；非数值结果按“无可解析生成键”处理。
            Object value = rs.getObject(1);
            if (value instanceof Number number) {
                newId = number.longValue();
            } else if (value != null) {
                String text = value.toString().trim();
                try {
                    newId = Long.parseLong(text);
                } catch (NumberFormatException ignored) {
                    newId = null;
                }
            }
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
    private boolean shouldReturnGeneratedKey(OracleRecordPrimaryKey primaryKey) {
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
            // DATA_DEFAULT中的序列引用已经带有必要的模式名和引号，不能再整体包装
            String sql = "SELECT " + sequenceName + ".CURRVAL FROM DUAL";
            statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql);
            if (resultSet.next()) {
                return resultSet.getLong(1);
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
     * 当前Oracle版本是否支持列IDENTITY。
     *
     * @return 是否支持
     */
    public boolean supportsIdentity() {
        return this.supportsDatabaseVersion(12);
    }

    /**
     * 当前Oracle版本是否支持ALTER SEQUENCE RESTART。
     *
     * @return 是否支持
     */
    public boolean supportsSequenceRestart() {
        return this.supportsDatabaseVersion(18);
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
        // Oracle 禁止同一列组合重复建索引（ORA-01408），改名必须先删后建。
        ShellDdlHelper.rebuildIndexDropFirst(this, index, definition);
    }

}
