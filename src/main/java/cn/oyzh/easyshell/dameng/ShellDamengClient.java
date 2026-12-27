package cn.oyzh.easyshell.dameng;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.object.DamengCheck;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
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
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.easyshell.dameng.object.DamengRecord;
import cn.oyzh.easyshell.dameng.object.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.easyshell.dameng.object.DamengTypeDefinition;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.ShellDdlHelper;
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
import cn.oyzh.easyshell.query.dameng.ShellDamengExecuteResult;
import cn.oyzh.easyshell.util.dameng.ShellDamengDataUtil;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.param.DBTableIdentityParam;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBObjectParam;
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
 * 达梦数据库客户端封装，提供数据库连接、表/视图/函数/过程/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDamengClient implements ShellBaseClient, DBClient {

    // ===== 连接与属性 =====

    /**
     * 构造达梦客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellDamengClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    //    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.DAMENG;
    }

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
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    @Override
    public void setIdentityInsert(DBTableIdentityParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String table = entry.getTable();
        boolean enabled = entry.isEnabled();
        if (StringUtil.isBlank(table)) {
            return;
        }
        String sql = "SET IDENTITY_INSERT " + DBUtil.wrap(schema, table, this.getDialect())
                + (enabled ? " ON;" : " OFF;");
        this.executeSqlSimple(database, schema, sql);
    }

    @Override
    public List<String> tableSpaces() {
        try {
            List<String> engines = new ArrayList<>();
            String sql;
            sql = "SELECT NAME AS TABLESPACE_NAME FROM V$TABLESPACE WHERE STATUS$ = 0";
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
            this.closeProxyTunnel();
            IOUtil.close(this.jumpForwarder);
            this.state.set(ShellConnState.CLOSED);
            this.removeStateListener(this.stateListener);
            this.connManager = null;
            this.jumpForwarder = null;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("Dameng client close error.", ex);
        }
    }

    /**
     * 关闭代理隧道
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
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "DM");
        connConfig.setHost(ip);
        connConfig.setPort(port);
        connConfig.setUser(this.shellConnect.getUser());
        connConfig.setPassword(this.shellConnect.getPassword());
        // 环境参数
        connConfig.setEnv(this.shellConnect.getEnvironment());
        // 代理处理
        if (this.shellConnect.isEnableProxy()) {
            // 旧实现：把代理参数写入 DBConnConfig，但 ShellDamengConnManager 未消费这些字段，代理静默失效（实际直连）。
            // 现改为与 MySQL/MariaDB 一致的本地代理隧道：驱动连本地隧道端口，隧道按代理配置访问目标库。
            // ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
            // connConfig.setProxyHost(proxyConfig.getHost());
            // connConfig.setProxyPort(proxyConfig.getPort());
            // connConfig.setProxyType(proxyConfig.getProtocol());
            // if (proxyConfig.isPasswordAuth()) {
            //     connConfig.setProxyUser(proxyConfig.getUser());
            //     connConfig.setProxyPassword(proxyConfig.getPassword());
            // }
            ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
            this.closeProxyTunnel();
            try {
                this.proxyTunnel = new ShellDBProxyTunnel(proxyConfig, ip, port,
                        this.shellConnect.connectTimeOutMs());
                int localPort = this.proxyTunnel.start();
                connConfig.setHost("127.0.0.1");
                connConfig.setPort(localPort);
            } catch (IOException ex) {
                throw new RuntimeException("Failed to start Dameng proxy tunnel", ex);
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
            JulLog.warn("Dameng client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<DamengSchema> selectSchemas(String database) {
        try {
            Statement statement = this.connection(null, database).createStatement();
            // 查询当前用户有权限访问的schema：优先显示有对象的schema，也包含当前用户自己的schema

            List<DamengSchema> list = new ArrayList<>();
            String sql;
            sql = "SELECT DISTINCT OBJECT_NAME FROM ALL_OBJECTS WHERE OBJECT_TYPE = 'SCH'";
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public DamengSchema schema(String dbName, String schema) {
        try {
            DamengSchema dbSchema = new DamengSchema();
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
        return new DamengSchema();
    }

    @Override
    public void createSchema(DBSchema schema) {
        try {
            StringBuilder builder = new StringBuilder("CREATE SCHEMA ");
            builder.append(DBUtil.wrap(schema.getName(), this.getDialect()));
            String sql = builder.toString();
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
            statement.execute(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        // 达梦不支持 ALTER SCHEMA ... RENAME 语法，改名需重建模式，这里明确拒绝而不是假装成功
        throw new ShellException("Dameng does not support altering schemas; drop and recreate the object instead");
    }

    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("Dameng does not support dropping databases via a database connection");
    }

    /**
     * ssh端口转发器
     */
    private SSHJumpForwarder jumpForwarder;

    /**
     * 代理隧道
     */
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
    public boolean dropSchema(String dbName, String schema) {
        try {
            String scope = this.scopeOf(dbName, schema);
            String sql = "DROP SCHEMA " + DBUtil.wrap(scope, this.getDialect()) + " CASCADE";
            this.printSql(sql);
            Statement statement = this.connection().createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 表 =====

    @Override
    public DamengTable selectTable(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String tableName = entry.getTableName();
        try {
            Connection connection = this.connection(null, schema);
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
            DamengTable table = null;
            while (resultSet.next()) {
                table = new DamengTable();
                table.setSchema(schema);
                table.setName(tableName);
                table.setComment(resultSet.getString("TABLE_COMMENT"));
                table.setTableSpace(resultSet.getString("TABLE_SPACE"));
                table.setCreateDefinition(resultSet.getString("DLL"));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return table;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<DamengTable> selectTables(DBTableSelectParam entry) {
            String schema = entry.getSchema();
            String tableNameFilter = entry.getTableName();
        try {
            List<DamengTable> tables = new ArrayList<>();
            Connection connection = this.connection(null, schema);
            StringBuilder sql = new StringBuilder("""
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
                        AND T.TABLE_NAME NOT LIKE 'BM$%'
                    """);
            // 【修复】达梦位图索引内部辅助表名形如 BM$_<数字>（如 BM$_33565266），由
            // CREATE BITMAP INDEX 自动创建，存在于 ALL_TABLES 且 DBMS_METADATA.GET_DDL 能导出，
            // 但达梦禁止用户 CREATE TABLE（报「无效的表名[BM$_...]」）。旧实现不过滤，UI 表列表/
            // 导出/传输都把它们当普通表，回放转储 SQL 时建表失败并级联注释、插入失败。
            // 按系统保留前缀 BM$ 过滤；普通用户表不会使用该前缀。不能用 IOT_TYPE 过滤：
            // 达梦 ALL_TABLES 里连普通表也是 IOT_TYPE='IOT'。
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
            List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, DamengTableCreateSqlGenerator.class);
            connection.setAutoCommit(false);
            for (String sqlStr : sqlList) {
                this.printSql(sqlStr);
                statement.executeUpdate(sqlStr);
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
        // 达梦 DDL 隐式提交，事务 rollback 撤销不了已执行的 DROP INDEX。
        // 批次执行前先捕获将被删除/变更的索引旧定义；一旦 CREATE 失败（如生成了方言不支持的
        // 方法前缀），在 catch 里按旧定义重建，避免“DROP 成功 + CREATE 失败 = 索引丢失”。
        Map<String, String[]> indexBackup = ShellDdlHelper.captureDroppedIndexDefinitions(
                this, param.getIndexes());
        // 同理捕获将被删除/变更的外键原始定义：外键无法"先建后删"，一旦新 ADD 失败
        // 旧的 DROP 已隐式提交，用原始快照在 catch 里重建，避免外键丢失。
        // 表名必须用表级 param 的 dbName/schema/tableName，与生成器 foreignKeyHandle 一致；
        // 外键对象自身的 schema/tableName 可能为空，直接拿来构造补偿 SQL 会缺 schema 限定而补偿失败。
        Map<String, String[]> fkBackup = ShellDdlHelper.captureDroppedForeignKeys(
                param.getForeignKeys(), getDialect(), param.getDbName(), param.getSchema(), param.tableName());
        try {
            List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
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
                this.printSql(sql);
                statement.executeUpdate(sql);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            DBUtil.rollback(connection);
            // 补偿：重建批次里被 DROP 的索引，恢复保存前状态（恢复失败以 suppressed 附加）
            ShellDdlHelper.restoreIndexes(this, indexBackup, ex);
            // 补偿：重建批次里被 DROP 的外键，恢复保存前状态（恢复失败以 suppressed 附加）
            ShellDdlHelper.restoreForeignKeys(this, fkBackup, ex);
            throw new ShellException(ex);
        }
    }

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
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        boolean includeRecord = entry.isIncludeRecord();
        String tableName = entry.getName();
        String newTableName = entry.getNewName();
        schema = this.scopeOf(dbName, schema);
        // 全库统一克隆后缀：建表语句内嵌约束与对象列表必须改成同一个名字，
        // 否则约束重名，或建表已带约束又被 ALTER 再加一遍
        String cloneSuffix = DBUtil.genCloneName();
        Connection connection = null;
        boolean cloneCreated = false;
        // 查询检查
        List<DamengCheck> checks = this.selectChecks(new DBCheckSelectParam(dbName, schema, tableName));
        // 查询触发器
        List<DamengTrigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(null, schema, tableName));
        // 查询外键
        List<DamengForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(null, schema, tableName));
        if (checks != null) {
            for (DamengCheck check : checks) {
                check.setName(ShellDdlHelper.cloneObjectName(check.getName(), cloneSuffix));
                check.clearStatus();
                check.clearOriginalData();
                check.setCreated(true);
            }
        }
        if (triggers != null) {
            for (DamengTrigger trigger : triggers) {
                trigger.setName(ShellDdlHelper.cloneObjectName(trigger.getName(), cloneSuffix));
                trigger.clearStatus();
                trigger.clearOriginalData();
                trigger.setCreated(true);
            }
        }
        if (foreignKeys != null) {
            for (DamengForeignKey foreignKey : foreignKeys) {
                foreignKey.setName(ShellDdlHelper.cloneObjectName(foreignKey.getName(), cloneSuffix));
                foreignKey.clearStatus();
                foreignKey.clearOriginalData();
                foreignKey.setCreated(true);
            }
        }

        try {
            connection = this.connection(null, schema);
            // 建表语句里的自引用（外键、检查约束）与对象名称都要指向新表
            String definition = this.showCreateTable(this.table(dbName, schema, tableName));
            definition = ShellDdlHelper.renameQualifiedReferences(
                    definition, schema, tableName, newTableName, DBDialect.DAMENG);
            String sql = ShellDdlHelper.renameCreateDefinition(
                    definition, schema, newTableName, DBDialect.DAMENG);
            // GET_DDL 内嵌的命名约束也用同一后缀改名，避免撞源表同名约束
            sql = ShellDdlHelper.renameTableConstraints(sql, cloneSuffix, DBDialect.DAMENG);
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
            cloneCreated = true;
            DamengTable table = new DamengTable();
            table.setSchema(schema);
            table.setName(newTableName);

            // 克隆表结构的检查、外键、触发器
            DBTableAlertParam<DamengTable> alertTableParam = new DBTableAlertParam<>(table);
            alertTableParam.setTable(table);
            alertTableParam.setColumns(new DBColumns<>(this.selectColumns(new DBColumnSelectParam(null, schema, newTableName))));
            alertTableParam.setIndexes(DBIndexs.of(this.selectIndexes(this.indexesParam(null, schema, newTableName))));
            // 建表语句已内嵌的约束不再重复 ALTER 添加
            alertTableParam.setChecks(DBChecks.of(ShellDdlHelper.filterConstraintsAlreadyInTableSql(checks, sql)));
            alertTableParam.setTriggers(DBTriggers.of(triggers));
            alertTableParam.setForeignKeys(DBForeignKeys.of(ShellDdlHelper.filterConstraintsAlreadyInTableSql(foreignKeys, sql)));
            this.alertTable(alertTableParam);

            // 克隆数据
            if (includeRecord) {
                // 查询字段列表
                DBColumnSelectParam param = new DBColumnSelectParam(null, schema, newTableName);
                param.setSchema(schema);
                param.setTableName(newTableName);
                DBColumns<DamengColumn> columns = new DBColumns<>(this.selectColumns(param));
                // 虚拟列（生成列）的值由表达式计算得出，不能显式写入，
                // 否则达梦报虚拟列不可插入，因此数据复制要跳过这类列
                StringBuilder builder = new StringBuilder();
                for (DamengColumn column : columns) {
                    if (column.isGenerated()) {
                        continue;
                    }
                    builder.append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" ,");
                }
                StringUtil.deleteLast(builder, ",");

                // 处理数据：SET IDENTITY_INSERT 只对原生 IDENTITY 列有效；
                // MySQL 兼容的 AUTO_INCREMENT 列显式插入无需该开关，执行反而报「表不存在IDENTITY列」
                if (!builder.isEmpty()) {
                    boolean identity = columns.stream().anyMatch(DBColumn::isIdentityAutoIncrementType);
                    String qualifiedName = DBUtil.wrap(schema, newTableName, this.getDialect());
                    String sql1 = "SET IDENTITY_INSERT " + qualifiedName + " ON;";
                    String sql2 = "INSERT INTO " + qualifiedName
                            + "(" + builder + ")"
                            + " SELECT " + builder + " FROM " + DBUtil.wrap(schema, tableName, this.getDialect());
                    String sql3 = "SET IDENTITY_INSERT " + qualifiedName + " OFF;";
                    connection.setAutoCommit(false);
                    Statement statement = connection.createStatement();
                    if (identity) {
                        this.printSql(sql1);
                        statement.execute(sql1);
                    }
                    this.printSql(sql2);
                    statement.executeUpdate(sql2);
                    if (identity) {
                        this.printSql(sql3);
                        statement.execute(sql3);
                    }
                    connection.commit();
                    IOUtil.close(statement);
                }
            }
        } catch (Exception ex) {
            // 克隆中途失败时清理本次新建的表，避免留下半成品表导致下次重试撞「表已存在」
            if (cloneCreated && connection != null) {
                this.dropCloneTableQuietly(connection, schema, newTableName);
            }
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
        return newTableName;
    }

    /**
     * best-effort 删除克隆失败时新建的半成品表
     *
     * @param connection 克隆所用连接
     * @param schema     模式
     * @param tableName  新表名称
     */
    private void dropCloneTableQuietly(Connection connection, String schema, String tableName) {
        String sql = "DROP TABLE " + DBUtil.wrap(schema, tableName, this.getDialect());
        try (Statement statement = connection.createStatement()) {
            this.printSql(sql);
            statement.executeUpdate(sql);
        } catch (Exception ignored) {
        }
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
            String sql;
            sql = "SELECT COUNT(*) FROM ALL_OBJECTS WHERE OBJECT_TYPE = 'SCH' AND OBJECT_NAME = ?;";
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

    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        return this.showCreateDdl(new DBObjectParam(database, schema, tableName, "TABLE", false));
    }

    @Override
    public int tableSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        return this.count(database, owner,
                "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ?", owner);
    }

    // ===== 视图 =====

    /**
     * 解析视图的“只读模式”开关。
     * <p>
     * DM 的 {@code READ_ONLY} 同时包含显式 WITH READ ONLY 与视图定义本身不可更新两种情况；
     * 设计页的只读选项只控制建视图 SQL 是否带 WITH READ ONLY，因此优先按 DDL 中是否存在该子句判断。
     *
     * @param readOnly         数据字典 READ_ONLY
     * @param createDefinition 视图 DDL
     * @return 是否为非只读模式
     */
    static boolean resolveViewUpdatable(String readOnly, String createDefinition) {
        if (StringUtil.isNotBlank(createDefinition)) {
            return !StringUtil.containsIgnoreCase(createDefinition, "WITH READ ONLY");
        }
        return !StringUtil.equalsIgnoreCase("Y", readOnly);
    }

    @Override
    public DamengView selectView(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String viewName = entry.getViewName();
        try {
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
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            // 遍历结果集：视图不存在时返回 null，避免空对象被当成存在的视图
            DamengView view = null;
            while (resultSet.next()) {
                String name = resultSet.getString("VIEW_NAME");
                String readOnly = resultSet.getString("READ_ONLY");
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (readOnly == null) {
                    readOnly = ShellDamengHelper.getViewReadOnly(connection, schema, viewName);
                }
                view = new DamengView();
                view.setName(name);
                view.setSchema(schema);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setCreateDefinition(createDefinition);
                view.setUpdatable(ShellDamengClient.resolveViewUpdatable(readOnly, createDefinition));
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return view;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<DamengView> selectViews(DBViewSelectParam entry) {
            String schema = entry.getSchema();
            String viewName = entry.getViewName();
        try {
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
            // 视图名按参数可选收窄
            if (StringUtil.isNotBlank(viewName)) {
                sql += " AND V.VIEW_NAME = ?";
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
                DamengView view = new DamengView();
                String name = resultSet.getString("VIEW_NAME");
                String readOnly = resultSet.getString("READ_ONLY");
                String createDefinition = resultSet.getString("DLL");
                String definition = resultSet.getString("DEFINITION");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                if (readOnly == null) {
                    readOnly = ShellDamengHelper.getViewReadOnly(connection, schema, name);
                }
                view.setSchema(schema);
                view.setName(name);
                view.setComment(tableComment);
                view.setDefinition(definition);
                view.setCreateDefinition(createDefinition);
                view.setUpdatable(ShellDamengClient.resolveViewUpdatable(readOnly, createDefinition));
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
    public List<DamengColumn> viewColumns(DBColumnSelectParam param) {
        String database = param.getDbName();
        String schema = this.scopeOf(param.getDbName(), param.getSchema());
        String viewName = param.getTableName();
        try {
            DBColumns<DamengColumn> columns = new DBColumns<>();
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<DamengRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        try {
            Long start = param.getStart();
            Long limit = param.getLimit();
            String schema = param.getSchema();
            String viewName = param.getTableName();
            List<? extends DBColumn> columns = param.getColumns();
            List<? extends DBRecordFilter> filters = param.getFilters();
            Connection connection = this.connection(null, schema);
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(schema, viewName, this.getDialect()));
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
            DBColumns<DamengColumn> recordColumns = CollectionUtil.isEmpty(columns)
                    ? new DBColumns<>(this.viewColumns(new DBColumnSelectParam(param.getDbName(), schema, viewName)))
                    : DBColumns.of(columns);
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

    @Override
    public void createView(DBViewCreateParam<?> param) {
        Connection connection = null;
        try {
            List<String> sqlList = DBViewCreateSqlGenerator.generateSql(param, DamengViewCreateSqlGenerator.class);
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
    public void alertView(DBViewAlertParam<?> param) {
        Connection connection = null;
        try {
            List<String> sqlList = DBViewAlertSqlGenerator.generateSql(param, DamengViewAlertSqlGenerator.class);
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
    public void renameView(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldViewName = entry.getName();
        String newViewName = entry.getNewName();
        try {
            // 查询
            DamengView view = this.selectView(this.viewParam(database, schema, oldViewName));
            view.setName(newViewName);
            DBViewCreateParam<DamengView> param = new DBViewCreateParam<>(view);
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
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        String scope = this.scopeOf(dbName, schema);
        String sql = ShellDdlHelper.renameCreateDefinition(
                this.showCreateView(this.view(dbName, scope, viewName)), scope, newViewName, DBDialect.DAMENG);
        this.printSql(sql);
        this.executeSqlSimple(dbName, scope, sql);
    }

    @Override
    public void dropView(DBView view) {
        String sql = "DROP VIEW IF EXISTS " + DBUtil.wrap(view.getSchema(), view.getName(), this.getDialect());
        try {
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
        return this.showCreateDdl(new DBObjectParam(database, schema, viewName, "VIEW", false));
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
                                          DBColumns<DamengColumn> columns) {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(viewName)
                || CollectionUtil.isEmpty(columns)) {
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
                                        "(?is)\\b(?:FROM|JOIN)\\s+((?:\"(?:\"\"|[^\"])++\"|[A-Za-z0-9_$#]+)"
                                                + "(?:\\s*\\.\\s*(?:\"(?:\"\"|[^\"])++\"|[A-Za-z0-9_$#]+))?)")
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
            JulLog.error("Exception caught", ex);
        }
    }

    /**
     * unquoteDamengIdentifier
     *
     * @param value 值
     * @return 结果
     */
    private static String unquoteDamengIdentifier(String value) {
        String result = value == null ? "" : value.trim();
        if (result.length() >= 2 && result.startsWith("\"") && result.endsWith("\"")) {
            result = result.substring(1, result.length() - 1);
        }
        return result.replace("\"\"", "\"");
    }

    @Override
    public int viewSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        return this.count(database, owner,
                "SELECT COUNT(*) FROM ALL_VIEWS WHERE OWNER = ?", owner);
    }

    // ===== 字段 =====

    @Override
    public List<DamengColumn> selectColumns(DBColumnSelectParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DBColumns<DamengColumn> columns = new DBColumns<>();
            String sql;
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
            Connection connection = this.connection(null, schema);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, tableName);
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
                // 自动递增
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
                createSql = this.showCreateTable(this.table(null, schema, tableName));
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
    private void initAutoIncrement(Connection connection, String schema, String name, DBColumns<DamengColumn> columns, boolean isView) throws SQLException {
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
                column.typeProperty().set(typeName.toUpperCase(Locale.ROOT));
            }
            if (column != null && isIdentity) {
                column.setAutoIncrement(isIdentity);
                if (!isView) {
                    try {
                        String ddl = this.showCreateTable(this.table(null, schema, name));
                        if (ddl.toUpperCase(Locale.ROOT).contains("IDENTITY")) {
                            column.setAutoIncrementType("IDENTITY");
                        } else if (ddl.toUpperCase(Locale.ROOT).contains("AUTO_INCREMENT")) {
                            column.setAutoIncrementType("AUTO_INCREMENT");
                        }
                    } catch (Exception ex) {
                        JulLog.error("Exception caught", ex);
                    }
                }
            }
        }
        IOUtil.close(resultSet);
    }

    // ===== 约束与键 =====

    @Override
    public List<DamengCheck> selectChecks(DBCheckSelectParam param) {
        if (!this.isSupportCheckFeature()) {
            return List.of();
        }
        try {
            String tableName = param.getTableName();
            String checkName = param.getCheckName();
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
                        OWNER = ?
                    """);
            if (StringUtil.isNotBlank(tableName)) {
                sql.append(" AND TABLE_NAME = ?");
            }
            if (StringUtil.isNotBlank(checkName)) {
                sql.append(" AND CONSTRAINT_NAME = ?");
            }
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
            List<DamengCheck> checks = new ArrayList<>();
            while (resultSet.next()) {
                DamengCheck check = new DamengCheck();
                String name = resultSet.getString("NAME");
                String clause = resultSet.getString("CLAUSE");
                check.setName(name);
                check.setClause(clause);
                check.setSchema(scope);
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
    public List<DamengForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String tableName = param.getTableName();
        schema = this.scopeOf(database, schema);
        try {
            // 模式为必备条件；表名按参数可选收窄。
            // 策略不再取自 ALL_CONSTRAINTS：达梦该视图没有 UPDATE_RULE 列，且 DELETE_RULE
            // 会丢失语义（实测 SET DEFAULT 报 CASCADE、RESTRICT 报 NO ACTION），
            // 改用 DBMS_METADATA.GET_DDL 返回的建表 DDL 按约束名解析（见下方 resolveForeignKeyPolicies）。
            StringBuilder sql = new StringBuilder("""
                    SELECT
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
            this.printSql(sql.toString());
            PreparedStatement statement = this.connection(database, schema).prepareStatement(sql.toString());
            statement.setString(1, schema);
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(2, tableName);
            }
            ResultSet resultSet = statement.executeQuery();
            DBUtil.printMetaData(resultSet);
            Map<String, DamengForeignKey> foreignKeyMap = new LinkedHashMap<>();
            while (resultSet.next()) {
                String fkName = resultSet.getString("FK_NAME");
                String fkTableName = resultSet.getString("TABLE_NAME");
                String fkColumnName = resultSet.getString("FKCOLUMN_NAME");
                String pkColumnName = resultSet.getString("PKCOLUMN_NAME");
                String mapKey = fkTableName + "." + fkName;
                DamengForeignKey foreignKey = foreignKeyMap.get(mapKey);
                if (foreignKey == null) {
                    String pkTableName = resultSet.getString("PKTABLE_NAME");
                    String pkTableCat = resultSet.getString("PKTABLE_CAT");
                    foreignKey = new DamengForeignKey();
                    foreignKey.setName(fkName);
                    foreignKey.setTableName(fkTableName);
                    foreignKey.setReferencedTable(pkTableName);
                    foreignKey.setReferencedDatabase(pkTableCat);
                    foreignKeyMap.put(mapKey, foreignKey);
                }
                foreignKey.addColumn(fkColumnName);
                foreignKey.addReferencedColumn(pkColumnName);
            }
            IOUtil.close(resultSet);
            // 策略按建表 DDL 反查：一张表只取一次 DDL，避免逐外键重复查询。
            Map<String, String> tableDdlMap = new HashMap<>();
            String ddlSql = "SELECT DBMS_METADATA.GET_DDL('TABLE', ?, ?) FROM DUAL";
            for (DamengForeignKey fk : foreignKeyMap.values()) {
                String fkTableName = fk.getTableName();
                if (tableDdlMap.containsKey(fkTableName)) {
                    continue;
                }
                String ddl = null;
                try (PreparedStatement ddlStatement = this.connection(database, schema).prepareStatement(ddlSql)) {
                    ddlStatement.setString(1, fkTableName);
                    ddlStatement.setString(2, schema);
                    try (ResultSet ddlResult = ddlStatement.executeQuery()) {
                        ddl = ddlResult.next() ? ddlResult.getString(1) : null;
                    }
                } catch (Exception ignored) {
                    // DDL 取不到时保留 null，策略回退到 NO ACTION（不误报 CASCADE）
                }
                tableDdlMap.put(fkTableName, ddl);
            }
            for (DamengForeignKey fk : foreignKeyMap.values()) {
                String[] policies = resolveForeignKeyPolicies(tableDdlMap.get(fk.getTableName()), fk.getName());
                fk.setDeletePolicy(policies[0]);
                fk.setUpdatePolicy(policies[1]);
            }
            return new ArrayList<>(foreignKeyMap.values());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 从建表 DDL 中解析外键的真实删除/更新策略。
     *
     * <p>达梦的 {@code ALL_CONSTRAINTS} 视图没有 UPDATE_RULE 列，DELETE_RULE 列也会丢失
     * 语义（实测 SET DEFAULT 被报成 CASCADE、RESTRICT 被报成 NO ACTION）；而
     * {@code DBMS_METADATA.GET_DDL} 返回的建表语句完整保留了 ON DELETE / ON UPDATE 子句。
     * 因此按约束名在外键 DDL 片段内解析策略，解析不到（含 DDL 获取失败）时回退 NO ACTION，
     * 避免再误报 CASCADE。</p>
     *
     * @param ddl    表建表 DDL，允许为空
     * @param fkName 外键约束名
     * @return 长度为 2 的数组：{@code [删除策略, 更新策略]}
     */
    private String[] resolveForeignKeyPolicies(String ddl, String fkName) {
        String deletePolicy = "NO ACTION";
        String updatePolicy = "NO ACTION";
        if (StringUtil.isBlank(ddl) || StringUtil.isBlank(fkName)) {
            return new String[]{deletePolicy, updatePolicy};
        }
        // 定位外键约束片段：CONSTRAINT "name" FOREIGN KEY ... 到下一个约束或 STORAGE 子句
        Matcher startMatcher = Pattern.compile(
                "(?i)CONSTRAINT\\s+\"?" + Pattern.quote(fkName) + "\"?\\s+FOREIGN\\s+KEY\\b")
                .matcher(ddl);
        if (!startMatcher.find()) {
            return new String[]{deletePolicy, updatePolicy};
        }
        Matcher endMatcher = Pattern.compile("(?i)(?:,\\s*CONSTRAINT\\b|\\bSTORAGE\\s*\\(|\\)\\s*;)")
                .matcher(ddl);
        int end = endMatcher.find(startMatcher.end()) ? endMatcher.start() : ddl.length();
        String segment = ddl.substring(startMatcher.start(), end);
        Matcher deleteMatcher = Pattern.compile(
                "(?i)\\bON\\s+DELETE\\s+(CASCADE|SET\\s+NULL|SET\\s+DEFAULT|NO\\s+ACTION|RESTRICT)\\b")
                .matcher(segment);
        if (deleteMatcher.find()) {
            deletePolicy = normalizeFkPolicy(deleteMatcher.group(1));
        }
        Matcher updateMatcher = Pattern.compile(
                "(?i)\\bON\\s+UPDATE\\s+(CASCADE|SET\\s+NULL|SET\\s+DEFAULT|NO\\s+ACTION|RESTRICT)\\b")
                .matcher(segment);
        if (updateMatcher.find()) {
            updatePolicy = normalizeFkPolicy(updateMatcher.group(1));
        }
        return new String[]{deletePolicy, updatePolicy};
    }

    /**
     * 规范化外键策略文本：大写并合并空白。
     */
    private String normalizeFkPolicy(String policy) {
        return policy == null ? "NO ACTION" : policy.toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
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

    /**
     * 查询表上由主键、唯一约束自动创建的索引名称。
     * <p>
     * 这类索引随建表语句一起生成，且达梦不允许同一列列表存在两个索引，
     * 转储时若再单独写一次，目标库建索引会因「此列列表已索引」失败。
     *
     * @param database  库名称，可为空
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 约束索引名称列表
     */
    public List<String> selectConstraintIndexNames(String database, String schema, String tableName) {
        String owner = this.scopeOf(database, schema);
        try {
            Connection connection = this.connection(database, owner);
            String sql = "SELECT INDEX_NAME FROM ALL_CONSTRAINTS"
                    + " WHERE OWNER = ? AND TABLE_NAME = ?"
                    + " AND CONSTRAINT_TYPE IN ('P', 'U') AND INDEX_NAME IS NOT NULL";
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, owner);
            statement.setString(2, tableName);
            ResultSet resultSet = statement.executeQuery();
            List<String> names = new ArrayList<>();
            while (resultSet.next()) {
                names.add(resultSet.getString(1));
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return names;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public List<DamengIndex> selectIndexes(DBIndexSelectParam param) {
        String schema = param.getScope();
        String indexName = param.getIndexName();
        String tableNameFilter = param.getTableName();
        try {
            Connection connection = this.connection(null, schema);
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
                    """;
            // 表名与索引名均为可选条件，按 AND 组合
            if (StringUtil.isNotBlank(tableNameFilter)) {
                sql += " AND I.TABLE_NAME = ?";
            }
            if (StringUtil.isNotBlank(indexName)) {
                sql += " AND I.INDEX_NAME = ?";
            } else {
                sql += " AND I.INDEX_TYPE != 'PRIMARY'";
            }
            sql += " ORDER BY I.TABLE_NAME, I.INDEX_NAME, C.COLUMN_POSITION";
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

    @Override
    public String selectIndexDefinition(DBIndex object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String indexName = object.getName();
        schema = this.scopeOf(database, schema);
        // 优先使用数据字典获取原始定义
        try {
            String sql = "SELECT DBMS_METADATA.GET_DDL('INDEX', ?, ?) FROM DUAL";
            this.printSql(sql);
            Connection connection = this.connection(database, schema);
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
        List<DamengIndex> indexes = this.selectIndexes(new DBIndexSelectParam(null, schema, indexName));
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
                .append(DBUtil.wrap(index.getName(), this.getDialect()))
                .append(" ON ")
                .append(DBUtil.wrap(schema, index.getTableName(), this.getDialect()))
                .append(" (");
        for (DBIndexColumn column : index.getColumns()) {
            builder.append(DBUtil.wrap(column.getColumnName(), this.getDialect())).append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(")");
        return builder.toString();
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        List<String> list = new ArrayList<>();
        for (String sql : sqlList) {
            String execSql = ShellIndexHelper.stripTerminator(sql);
            list.add(execSql);
        }
        DBClient.super.executeIndexSql(database, schema, list);
    }

    // ===== 触发器 =====

    @Override
    public DBObjects<DamengTrigger> selectTriggers(DBTriggerSelectParam param) {
        try {
            String schema = param.getSchema();
            PreparedStatement statement;
            Connection connection = this.connection(null, schema);
            // 模式为必备条件；表名、触发器名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        A.TRIGGER_NAME,
                        A.TRIGGERING_TYPE AS TRIGGER_TYPE,
                        A.TABLE_NAME AS EVENT_OBJECT_TABLE,
                        A.TRIGGER_BODY AS ACTION_STATEMENT,
                        A.TRIGGERING_EVENT AS EVENT_MANIPULATION,
                        A.STATUS AS TRIGGER_STATUS,
                        DBMS_METADATA.GET_DDL('TRIGGER', A.TRIGGER_NAME, A.OWNER) AS DLL
                    FROM
                        ALL_TRIGGERS A
                    WHERE
                        A.OWNER = ?
                        AND A.TRIGGER_NAME NOT LIKE 'BM$%'
                    """);
            // 【修复】达梦位图索引内部触发器 BM$_TRG_<数字> 随位图索引自动生成，
            // 不能单独 CREATE/回放，按系统保留前缀 BM$ 过滤，避免转储/传输写出无效 DDL。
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
            DBObjects<DamengTrigger> list = new DBObjects<>();
            while (resultSet.next()) {
                DamengTrigger trigger = new DamengTrigger();
                String name = resultSet.getString("TRIGGER_NAME");
                String type = resultSet.getString("TRIGGER_TYPE");
                String createDefinition = resultSet.getString("ACTION_STATEMENT");
                String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
                String manipulation = resultSet.getString("EVENT_MANIPULATION");
                String status = resultSet.getString("TRIGGER_STATUS");
                trigger.setName(name);
                trigger.setSchema(schema);
                trigger.setTableName(tableName);
                trigger.initEnabled(isDamengTriggerEnabled(status));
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 判断达梦触发器是否启用。
     * <p>达梦 {@code ALL_TRIGGERS.STATUS} 实际返回 {@code Y/N}（禁用为 {@code N}），
     * 与 Oracle 的 {@code ENABLED/DISABLED} 不同；这里同时兼容两种取值。</p>
     *
     * @param status 状态值
     * @return 是否启用
     */
    private static boolean isDamengTriggerEnabled(String status) {
        if (status == null) {
            return true;
        }
        String value = status.trim();
        return !"DISABLED".equalsIgnoreCase(value) && !"N".equalsIgnoreCase(value);
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        String scope = this.scopeOf(database, schema);
        String sql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(scope, triggerName, this.getDialect());
        this.executeTriggerSql(database, scope, List.of(sql));
    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        return this.showCreateDdl(new DBObjectParam(database, schema, triggerName, "TRIGGER", false));
    }

    // ===== 类型 =====

    @Override
    public List<DamengTypeDefinition> selectTypes(DBTypeSelectParam param) {
        try {
            String scope = this.scopeOf(param.getDbName(), param.getScope());
            Connection connection = this.connection(null, scope);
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
                statement.setString(1, scope);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String name = resultSet.getString("OBJECT_NAME");
                        if (StringUtil.isBlank(name) || !names.add(name.toUpperCase(Locale.ROOT))) {
                            continue;
                        }
                        DamengTypeDefinition type = new DamengTypeDefinition();
                        type.setDbName(param.getDbName());
                        type.setSchema(scope);
                        type.setName(name);
                        type.setObjectType(resultSet.getString("OBJECT_TYPE"));
                        types.add(type);
                    }
                }
            }
            String typeName = param.getTypeName();
            if (StringUtil.isNotBlank(typeName)) {
                types = types.stream()
                        .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), typeName))
                        .toList();
            }
            // 回填建类型语句：类与对象类型都存放在 ALL_SOURCE；嵌套表、数组等再由
            // DBMS_METADATA 兜底，缺失定义会导致类型转储、传输与克隆静默跳过
            Map<String, String> definitions = this.selectTypeSource(connection, scope);
            for (DamengTypeDefinition type : types) {
                String definition = definitions.get(type.getName().toUpperCase(Locale.ROOT));
                if (StringUtil.isBlank(definition)) {
                    definition = this.selectTypeMetadata(connection, scope, type.getName());
                }
                type.setCreateDefinition(definition);
            }
            this.collectTypeDependencies(types);
            return sortTypes(types);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 查询模式内所有类型的创建语句
     *
     * @param connection 连接
     * @param scope      模式名称
     * @return 类型名称（大写）与创建语句的映射
     */
    private Map<String, String> selectTypeSource(Connection connection, String scope) {
        Map<String, String> definitions = new HashMap<>();
        String sql = """
                SELECT NAME, TEXT
                FROM ALL_SOURCE
                WHERE OWNER = ?
                  AND TYPE IN ('TYPE', 'CLASS')
                ORDER BY NAME
                """;
        this.printSql(sql);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, scope);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String name = resultSet.getString("NAME");
                    String text = resultSet.getString("TEXT");
                    if (StringUtil.isBlank(name) || StringUtil.isBlank(text)) {
                        continue;
                    }
                    definitions.merge(name.toUpperCase(Locale.ROOT), text, (oldText, newText) -> oldText + "\n" + newText);
                }
            }
        } catch (Exception ex) {
            // 权限不足等场景交由 DBMS_METADATA 兜底
            return Map.of();
        }
        return definitions;
    }

    /**
     * 通过数据字典查询单个类型的创建语句
     *
     * @param connection 连接
     * @param scope      模式名称
     * @param typeName   类型名称
     * @return 创建语句，查询不到返回null
     */
    private String selectTypeMetadata(Connection connection, String scope, String typeName) {
        String sql = "SELECT DBMS_METADATA.GET_DDL('TYPE', ?, ?) FROM DUAL";
        this.printSql(sql);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, typeName);
            statement.setString(2, scope);
            try (ResultSet resultSet = statement.executeQuery()) {
                String definition = resultSet.next() ? resultSet.getString(1) : null;
                return StringUtil.isBlank(definition) ? null : definition.strip();
            }
        } catch (Exception ex) {
            return null;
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
                String dependencyName = dependency.getName().toUpperCase(Locale.ROOT);
                if (containsTypeReference(definition, dependency.getName())
                        && !type.getDependencies().contains(dependencyName)) {
                    type.getDependencies().add(dependencyName);
                }
            }
        }
    }

    @Override
    public boolean existType(DBType object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String typeName = object.getName();
        return !this.selectTypes(new DBTypeSelectParam(database, schema, typeName)).isEmpty();
    }

    @Override
    public void dropType(DBType definition) {
        String scope = this.scopeOf(definition.getDbName(), definition.getSchema());
        // 达梦的类（CLASS）与对象类型（TYPE）使用不同的删除关键字
        String keyword = StringUtil.equalsIgnoreCase(definition.getObjectType(), "CLASS") ? "CLASS" : "TYPE";
        String sql = "DROP " + keyword + " " + DBUtil.wrap(scope, definition.getName(), this.getDialect());
        this.executeTypeSql(null, scope, List.of(sql));
    }

    @Override
    public String showCreateType(DBType object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String typeName = object.getName();
        // 旧实现：全量查询再逐个比对名称，触发全库类型的定义查询；原文注释保留待清理
        // for (DamengTypeDefinition type : this.selectTypes(new DBTypeSelectParam(database, schema))) {
        //     if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) { ... }
        // }
        // 只查目标类型，避免为单个类型拉全库定义
        DBTypeSelectParam param = new DBTypeSelectParam(database, schema, typeName);
        for (DamengTypeDefinition type : this.selectTypes(param)) {
            return ShellTypeHelper.stripTerminator(type.getCreateDefinition());
        }
        return null;
    }

    // ===== 序列 =====

    @Override
    public DamengSequence selectSequence(DBSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
            String sequenceName = param.getSequenceName();
            PreparedStatement statement;
            Connection connection = this.connection(param);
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
            DamengSequence sequence = null;
            while (resultSet.next()) {
                sequence = new DamengSequence();
                sequence.setDbName(param.getDbName());
                sequence.setName(sequenceName);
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public DBObjects<DamengSequence> selectSequences(DBSequenceSelectParam param) {
        try {
            String schema = param.getSchema();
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
                        DBMS_METADATA.GET_DDL('SEQUENCE', SEQUENCE_NAME, SEQUENCE_OWNER) AS DLL
                    FROM
                        ALL_SEQUENCES
                    WHERE
                        SEQUENCE_OWNER = ?
                    """;
            // 序列名按参数可选收窄
            String sequenceName = param.getSequenceName();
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existAutoIncrement(DBTable object) {
        String dbName = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        try {
            Connection connection = this.connection(dbName, schema);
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

    //    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        try {
            ShellSequenceUtil.validateSequence((DBSequence) param.getSequence());
            String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, DamengSequenceCreateSqlGenerator.class);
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
            ShellSequenceUtil.validateSequence((DBSequence) param.getSequence());
            List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, DamengSequenceAlertSqlGenerator.class);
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
    public void renameSequence(DBRenameParam entry) {
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        String oldSequenceName = entry.getName();
        String newSequenceName = entry.getNewName();
        try {
            String scope = this.scopeOf(dbName, schema);
            // 达梦没有 ALTER SEQUENCE ... RENAME，按「克隆新序列 + 删除旧序列」实现改名
            this.cloneSequence(new DBCloneParam(dbName, scope, oldSequenceName, newSequenceName, false));
            DamengSequence sequence = new DamengSequence();
            sequence.setDbName(dbName);
            sequence.setSchema(scope);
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
        String scope = this.scopeOf(database, schema);
        String sql = ShellDdlHelper.renameCreateDefinition(
                this.showCreateSequence(this.sequence(database, scope, sequenceName)), scope, newSequenceName, DBDialect.DAMENG);
        this.printSql(sql);
        this.executeSqlSimple(database, scope, sql);
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        String database = sequence.getDbName();
        String schema = sequence.getSchema();
        String sequenceName = sequence.getName();
        return this.showCreateDdl(new DBObjectParam(database, schema, sequenceName, "SEQUENCE", false));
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

    //    }

    @Override
    public DamengFunction selectFunction(DBFunctionSelectParam entry) {
            String schema = entry.getSchema();
            String dbName = entry.getDbName();
            String functionName = entry.getFunctionName();
        try {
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
            PreparedStatement statement = this.connection(null, schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, functionName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            DamengFunction function = null;
            // 遍历结果集：函数不存在时返回 null，避免空对象被当成存在的函数
            while (resultSet.next()) {
                function = new DamengFunction();
                function.setSchema(schema);
                function.setName(functionName);
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = resultSet.getString("DLL");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (entry.isFull()) {
                    List<DamengRoutineParam> params = (List<DamengRoutineParam>) this.listFunctionParam(new DBRoutineParamSelectParam(dbName, schema, functionName, "FUNCTION"));
                    // 达梦 PIPELINED 函数不在 ALL_ARGUMENTS 暴露参数，回退解析 DBMS_METADATA 的 DDL
                    if (CollectionUtil.isEmpty(params) && StringUtil.isNotBlank(createDefinition)) {
                        params = parseFunctionParamsFromDdl(createDefinition);
                    }
                    function.setParams(params);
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    //    }

    @Override
    public List<DamengFunction> selectFunctions(DBFunctionSelectParam entry) {
            String dbName = entry.getDbName();
            String schema = entry.getSchema();
            String functionName = entry.getFunctionName();
        try {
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
            // 函数名按参数可选收窄
            if (StringUtil.isNotBlank(functionName)) {
                sql += " AND O.OBJECT_NAME = ?";
            }
            this.printSql(sql);
            PreparedStatement statement = this.connection(dbName, schema).prepareStatement(sql);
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
                DamengFunction function = new DamengFunction();
                String name = resultSet.getString("ROUTINE_NAME");
                String createDefinition = resultSet.getString("DLL");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (entry.isFull()) {
                    List<DamengRoutineParam> params = (List<DamengRoutineParam>) this.listFunctionParam(new DBRoutineParamSelectParam(dbName, schema, name, "FUNCTION"));
                    function.setParams(params);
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

    //    }

    @Override
    public DamengProcedure selectProcedure(DBProcedureSelectParam param) {
        try {
            String schema = param.getSchema();
            String dbName = param.getDbName();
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
            PreparedStatement statement = this.connection(dbName, schema).prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, produceName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            DamengProcedure procedure = null;
            // 遍历结果集：过程不存在时返回 null，避免空对象被当成存在的过程
            while (resultSet.next()) {
                procedure = new DamengProcedure();
                procedure.setSchema(schema);
                procedure.setName(produceName);
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = resultSet.getString("DLL");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<DamengRoutineParam> params = (List<DamengRoutineParam>) this.listProcedureParam(new DBRoutineParamSelectParam(dbName, schema, produceName, "PROCEDURE"));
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
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    //    }

    @Override
    public List<DamengProcedure> selectProcedures(DBProcedureSelectParam param) {
        try {
            String dbName = param.getDbName();
            String schema = param.getSchema();
            String procedureName = param.getProcedureName();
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
            // 过程名按参数可选收窄
            if (StringUtil.isNotBlank(procedureName)) {
                sql += " AND O.OBJECT_NAME = ?";
            }
            this.printSql(sql);
            PreparedStatement statement = this.connection(dbName, schema).prepareStatement(sql);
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
                DamengProcedure procedure = new DamengProcedure();
                String name = resultSet.getString("ROUTINE_NAME");
                String aggregate = resultSet.getString("AGGREGATE");
                String pipelined = resultSet.getString("PIPELINED");
                String createDefinition = resultSet.getString("DLL");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String deterministic = resultSet.getString("DETERMINISTIC");
                StringBuilder characteristic = new StringBuilder();
                if (param.isFull()) {
                    List<DamengRoutineParam> params = (List<DamengRoutineParam>) this.listProcedureParam(new DBRoutineParamSelectParam(dbName, schema, name, "PROCEDURE"));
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

    @Override
    public List<DamengRoutineParam> listRoutineParam(DBRoutineParamSelectParam entry) throws Exception {
        String schema = entry.getSchema();
        String routineName = entry.getRoutineName();
        try {
            Connection connection = this.connection(null, schema);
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
                        (A.PACKAGE_NAME IS NULL OR A.PACKAGE_NAME = A.OBJECT_NAME)
                    AND
                        (A.OBJECT_ID IS NULL OR A.OBJECT_ID IN (
                            SELECT O.OBJECT_ID
                            FROM ALL_OBJECTS O
                            WHERE O.OWNER = A.OWNER
                            AND O.OBJECT_NAME = A.OBJECT_NAME
                            AND O.OBJECT_TYPE = ?
                        ))
                    """;
            List<DamengRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, routineName);
            statement.setString(3, entry.getRoutineType().toUpperCase(Locale.ROOT));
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
            JulLog.error("Exception caught", ex);
        }
        return Collections.emptyList();
    }

    /**
     * 从 DDL 解析函数参数与返回值。
     * <p>
     * 达梦的 PIPELINED 函数不在 ALL_ARGUMENTS 中登记参数和返回值，
     * 只能从 DBMS_METADATA.GET_DDL 的函数签名回读。
     *
     * @param ddl 函数 DDL
     * @return 参数列表，最后一项为返回值参数
     */
    static List<DamengRoutineParam> parseFunctionParamsFromDdl(String ddl) {
        List<DamengRoutineParam> params = new ArrayList<>();
        if (StringUtil.isBlank(ddl)) {
            return params;
        }
        String sql = ddl.trim();
        int open = sql.indexOf('(');
        if (open < 0) {
            return params;
        }
        int close = matchingParen(sql, open);
        if (close < 0) {
            return params;
        }
        Pattern paramPattern = Pattern.compile("^\"?([^\"\\s]+)\"?\\s*(IN\\s+OUT|IN|OUT)?\\s*(.+)$", Pattern.CASE_INSENSITIVE);
        for (String item : splitParams(sql.substring(open + 1, close))) {
            String definition = item.trim();
            if (definition.isEmpty()) {
                continue;
            }
            Matcher matcher = paramPattern.matcher(definition);
            if (!matcher.matches()) {
                continue;
            }
            DamengRoutineParam param = new DamengRoutineParam();
            param.setName(matcher.group(1));
            String mode = matcher.group(2);
            param.setMode(StringUtil.isBlank(mode) ? "IN" : mode.toUpperCase(Locale.ROOT).replaceAll("\\s+", " "));
            param.setType(matcher.group(3).trim());
            param.setPosition(params.size() + 1);
            params.add(param);
        }
        Pattern returnPattern = Pattern.compile("(?is)\\bRETURN\\s+(.+?)(?=\\r?\\n|\\b(?:PARALLEL_ENABLE|DETERMINISTIC|AUTHID|RESULT_CACHE|PIPELINED|AGGREGATE|AS|IS)\\b|$)");
        Matcher returnMatcher = returnPattern.matcher(sql.substring(close + 1));
        if (returnMatcher.find()) {
            DamengRoutineParam returnParam = new DamengRoutineParam();
            returnParam.setName("V_RET");
            returnParam.setMode("OUT");
            returnParam.setPosition(0);
            returnParam.setType(returnMatcher.group(1).trim());
            params.add(returnParam);
        }
        return params;
    }

    private static int matchingParen(String text, int open) {
        int depth = 0;
        boolean quoted = false;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && c == '(') {
                depth++;
            } else if (!quoted && c == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static List<String> splitParams(String text) {
        List<String> items = new ArrayList<>();
        int depth = 0;
        boolean quoted = false;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && c == '(') {
                depth++;
            } else if (!quoted && c == ')') {
                depth--;
            } else if (!quoted && c == ',' && depth == 0) {
                items.add(text.substring(start, i));
                start = i + 1;
            }
        }
        items.add(text.substring(start));
        return items;
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        DamengFunction function = (DamengFunction) param.getFunction();
        if (function == null || StringUtil.isBlank(function.getReturnType())) {
            throw new ShellException("Dameng function return type is required");
        }
        try {
            String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, DamengFunctionCreateSqlGenerator.class);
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
    public void createProcedure(DBProcedureCreateParam<?> param) {
        try {
            String sql = DBProcedureCreateSqlGenerator.generateSqlSingle(param, DamengProcedureCreateSqlGenerator.class);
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
        DamengFunction function = (DamengFunction) param.getFunction();
        // 编辑时若界面未带出返回类型，沿用库中原函数的返回类型；仍为空则拒绝保存
        if (function != null && StringUtil.isBlank(function.getReturnType())) {
            DamengFunction original = this.selectFunction(
                    this.functionParam(param.getDbName(), param.getSchema(), function.getName()));
            if (original != null && StringUtil.isNotBlank(original.getReturnType())) {
                function.setReturnParam(original.getReturnParam());
            }
        }
        if (function == null || StringUtil.isBlank(function.getReturnType())) {
            throw new ShellException("Dameng function return type is required");
        }
        try {
            Connection connection = this.connection(null, param.getSchema());
            Statement statement = connection.createStatement();
            String sql = DBFunctionAlertSqlGenerator.generateSqlSingle(param, DamengFunctionAlertSqlGenerator.class);
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        try {
            String sql = DBProcedureAlertSqlGenerator.generateSqlSingle(param, DamengProcedureAlertSqlGenerator.class);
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
            DamengFunction function = new DamengFunction();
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
            DamengProcedure procedure = new DamengProcedure();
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
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        String newFunctionName = entry.getNewName();
        String functionName = entry.getName();
        String scope = this.scopeOf(dbName, schema);
        String sql = ShellDdlHelper.renameCreateDefinition(
                this.showCreateFunction(this.function(dbName, scope, functionName)), scope, newFunctionName, DBDialect.DAMENG);
        this.printSql(sql);
        this.executeSqlSimple(dbName, scope, sql);
    }

    @Override
    public void cloneProcedure(DBRenameParam entry) {
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        String newProcedureName = entry.getNewName();
        String procedureName = entry.getName();
        String scope = this.scopeOf(dbName, schema);
        String sql = ShellDdlHelper.renameCreateDefinition(
                this.showCreateProcedure(this.procedure(dbName, scope, procedureName)), scope, newProcedureName, DBDialect.DAMENG);
        this.printSql(sql);
        this.executeSqlSimple(dbName, scope, sql);
    }

    @Override
    public String showCreateFunction(DBFunction function) {
        String database = function.getDbName();
        String schema = function.getSchema();
        String functionName = function.getName();
        return this.showCreateDdl(new DBObjectParam(database, schema, functionName, "FUNCTION", false));
    }

    @Override
    public String showCreateProcedure(DBProcedure procedure) {
        String database = procedure.getDbName();
        String schema = procedure.getSchema();
        String procedureName = procedure.getName();
        return this.showCreateDdl(new DBObjectParam(database, schema, procedureName, "PROCEDURE", false));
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
    public DamengRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.connection(null, schema);
            DamengRecordPrimaryKey primaryKey = (DamengRecordPrimaryKey) param.getPrimaryKey();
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
            DBColumns<DamengColumn> columns = ShellDamengHelper.parseColumns(resultSet);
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

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> param = (DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey>) p;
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
    public List<DamengRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> param = (DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey>) p;
        try {
            Connection connection = this.connection(null, param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT * FROM ");
            builder.append(DBUtil.wrap(param.getSchema(), param.getTableName(), this.getDialect()));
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
                    .append(DBUtil.wrap(param.getSchema(), param.getTableName(), this.getDialect()))
                    .append("(");
            List<String> columnNames = new ArrayList<>(param.getRecord().columns());
            for (String column : columnNames) {
                // 序列
                if (param.getRecord().isDefaultValueSequence(column)) {
                    continue;
                }
                builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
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
            Connection connection = this.connection(null, param.getSchema());
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            int index = 1;
            for (String column : columnNames) {
                // 序列
                if (param.getRecord().isDefaultValueSequence(column)
                        || complexLiteral(param.getRecord(), column) != null) {
                    continue;
                }
                ShellDamengDataUtil.setVal(statement, param.getRecord().value(column), index++);
            }
            int count = statement.executeUpdate();
            DamengRecordPrimaryKey primaryKey = (DamengRecordPrimaryKey) param.getPrimaryKey();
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
            String schema = param.getSchema();
            String tableName = param.getTableName();
            DBRecordData recordData = param.getUpdateRecord();
            List<String> updateColumns = new ArrayList<>(recordData.columns());
            StringBuilder builder = new StringBuilder();
            builder.append("UPDATE ")
                    .append(DBUtil.wrap(schema, tableName, this.getDialect()))
                    .append(" SET ");
            for (String column : updateColumns) {
                builder.append(DBUtil.wrap(column, this.getDialect())).append(" = ");
                String complexLiteral = complexLiteral(recordData, column);
                if (complexLiteral != null) {
                    builder.append(complexLiteral).append(",");
                } else {
                    builder.append("?,");
                }
            }
            builder.deleteCharAt(builder.length() - 1);
            builder.append(" WHERE ");
            Connection connection = this.connection(null, schema);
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
                        builder.append(DBUtil.wrap(column, this.getDialect()))
                                .append(" = ").append(complexLiteral);
                    } else if (value == null) {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(" IS NULL");
                    } else {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(" = ?");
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
                        ShellDamengDataUtil.setVal(statement, recordData.value(colName), index++);
                    }
                }
                // 设置参数
                for (String colName : originalColumns) {
                    Object value = originalRecordData.value(colName);
                    if (value != null && complexLiteral(originalRecordData, colName) == null) {
                        ShellDamengDataUtil.setVal(statement, value, index++);
                    }
                }
                updateCount = DBUtil.executeUpdate(statement);
                IOUtil.close(statement);
            } else {
                DamengRecordPrimaryKey primaryKey = (DamengRecordPrimaryKey) param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect())).append(" = ?");
                builder.append(" LIMIT 1");
                String sql = builder.toString();
                DBUtil.printInfo(sql, recordData);
                PreparedStatement statement = connection.prepareStatement(sql);
                int index = 1;
                // 设置值
                for (String colName : updateColumns) {
                    if (complexLiteral(recordData, colName) == null) {
                        ShellDamengDataUtil.setVal(statement, recordData.value(colName), index++);
                    }
                }
                // 设置参数
                ShellDamengDataUtil.setVal(statement, primaryKey.originalData(), index);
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
     * 是否使用达梦用户自定义类型构造表达式直接拼接 SQL。
     *
     * @param recordData 记录数据
     * @param columnName 字段名称
     * @return 结果
     */
    /**
     * 提取例程体
     * <p>
     * 达梦 {@code DBMS_METADATA} 对同一类对象可能返回两种 DDL 版式：
     * <ul>
     *     <li>{@code ... RETURN INT AS} 后换行写 {@code BEGIN...}（AS 在行尾）；</li>
     *     <li>{@code RETURN}\n{@code AS}\n{@code BEGIN...}（AS 独占一行）。</li>
     * </ul>
     * 旧实现只匹配独占一行的 AS/IS，遇到行尾 AS 时把整条 CREATE 语句当成函数体，
     * 保存时又被外层生成器包一层 CREATE，报「AS 附近 CREATE 语法分析出错」。
     *
     * @param createDefinition 建例程语句
     * @return 例程体
     */
    private static String routineBody(String createDefinition) {
        if (StringUtil.isBlank(createDefinition)) {
            return "";
        }
        int bodyStart = findRoutineBodyStart(createDefinition);
        return bodyStart < 0 ? createDefinition : createDefinition.substring(bodyStart).strip();
    }

    /**
     * 定位 AS/IS 例程体分隔符后的起始下标。
     * <p>
     * 跳过字符串、带引号标识符与注释，取第一个独立单词 AS/IS。
     *
     * @param sql 建例程语句
     * @return 例程体起始下标，未找到返回 -1
     */
    private static int findRoutineBodyStart(String sql) {
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        for (int i = 0; i < sql.length(); ) {
            char c = sql.charAt(i);
            if (inLineComment) {
                if (c == '\n' || c == '\r') {
                    inLineComment = false;
                }
                i++;
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && i + 1 < sql.length() && sql.charAt(i + 1) == '/') {
                    inBlockComment = false;
                    i += 2;
                } else {
                    i++;
                }
                continue;
            }
            if (inSingleQuote) {
                if (c == '\'') {
                    if (i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                        i += 2;
                        continue;
                    }
                    inSingleQuote = false;
                }
                i++;
                continue;
            }
            if (inDoubleQuote) {
                if (c == '"') {
                    if (i + 1 < sql.length() && sql.charAt(i + 1) == '"') {
                        i += 2;
                        continue;
                    }
                    inDoubleQuote = false;
                }
                i++;
                continue;
            }
            if (c == '-' && i + 1 < sql.length() && sql.charAt(i + 1) == '-') {
                inLineComment = true;
                i += 2;
                continue;
            }
            if (c == '/' && i + 1 < sql.length() && sql.charAt(i + 1) == '*') {
                inBlockComment = true;
                i += 2;
                continue;
            }
            if (c == '\'') {
                inSingleQuote = true;
                i++;
                continue;
            }
            if (c == '"') {
                inDoubleQuote = true;
                i++;
                continue;
            }
            if (!isIdentifierPart(c)) {
                i++;
                continue;
            }
            int start = i;
            while (i + 1 < sql.length() && isIdentifierPart(sql.charAt(i + 1))) {
                i++;
            }
            String word = sql.substring(start, i + 1);
            if (word.equalsIgnoreCase("AS") || word.equalsIgnoreCase("IS")) {
                return i + 1;
            }
            i++;
        }
        return -1;
    }

    /**
     * 标识符字符判定，避免把 p_is 中的 is 误判为 AS/IS 分隔符。
     *
     * @param c 字符
     * @return 是否为标识符字符
     */
    private static boolean isIdentifierPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    /**
     * complexLiteral
     *
     * @param recordData 参数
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
                    ShellDamengDataUtil.setVal(statement, recordData.value(colName), index++);
                }
                updateCount = DBUtil.executeUpdate(statement);
            } else {
                DamengRecordPrimaryKey primaryKey = (DamengRecordPrimaryKey) param.getPrimaryKey();
                builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect()))
                        .append(" = ?");
                String sql = builder.toString();
                this.printSql(sql);
                PreparedStatement statement = connection.prepareStatement(sql);
                ShellDamengDataUtil.setVal(statement, primaryKey.originalData(), 1);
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

    //    }

    @Override
    public ShellDamengExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        Connection connection = null;
        ShellDamengExecuteResult result = new ShellDamengExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DAMENG);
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
    public DBQueryResults<ShellDamengExecuteResult> executeSql(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        DBQueryResults<ShellDamengExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean autoCommit = true;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DAMENG);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            // 查询页按 psql 的自动提交语义逐条执行，避免关闭连接时回滚未提交的 DDL/DML；
            // 用户显式写 COMMIT/ROLLBACK 时仍由数据库按语句执行。
            connection.setAutoCommit(true);
            statement = connection.createStatement();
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
            typeMap.put(type.getName().toUpperCase(Locale.ROOT), type);
        }
        List<DamengTypeDefinition> result = new ArrayList<>(types.size());
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (DamengTypeDefinition type : types) {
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
    private static void sortType(DamengTypeDefinition type, Map<String, DamengTypeDefinition> typeMap,
                                 Set<String> visited, Set<String> visiting, List<DamengTypeDefinition> result) {
        String name = type.getName().toUpperCase(Locale.ROOT);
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

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.getDialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    //    }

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
            ResultSet resultSet = stmt.executeQuery("SELECT BANNER FROM V$VERSION;");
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
            Statement stmt = this.connection().createStatement();
            ResultSet resultSet = stmt.executeQuery("SELECT BUILD_VERSION FROM V$INSTANCE;");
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
        // 带定义重建时达梦禁止同一列组合重复建索引（此列列表已索引），仍需先删后建。
        // 表设计页的纯改名走 ALTER INDEX ... RENAME TO，不经过这里。
        ShellDdlHelper.rebuildIndexDropFirst(this, index, definition);
    }

}
