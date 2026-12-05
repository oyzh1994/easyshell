package cn.oyzh.easyshell.dameng;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.check.DamengCheck;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.dameng.foreignKey.DamengForeignKey;
import cn.oyzh.easyshell.dameng.function.DamengFunction;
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
import cn.oyzh.easyshell.dameng.procedure.DamengProcedure;
import cn.oyzh.easyshell.dameng.record.DamengRecord;
import cn.oyzh.easyshell.dameng.record.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.routine.DamengRoutineParam;
import cn.oyzh.easyshell.dameng.schema.DamengSchema;
import cn.oyzh.easyshell.dameng.sequence.DamengSequence;
import cn.oyzh.easyshell.dameng.table.DamengTable;
import cn.oyzh.easyshell.dameng.trigger.DamengTrigger;
import cn.oyzh.easyshell.dameng.type.DamengTypeDefinition;
import cn.oyzh.easyshell.dameng.view.DamengView;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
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
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.db.DBFunction;
import cn.oyzh.fx.db.DBProcedure;
import cn.oyzh.fx.db.DBSequence;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBIndexColumn;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBTriggers;
import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.fx.db.DBView;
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
     * 建例程语句中的 AS/IS 分隔行
     */
    private static final Pattern ROUTINE_BODY_PATTERN = Pattern.compile(
            "(?im)^\\s*(?:AS|IS)\\s*$");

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

    /**
     * 获取方言
     *
     * @return 方言
     */
    @Override
    public DBDialect dialect() {
        return DBDialect.DAMENG;
    }

    /**
     * 获取连接管理器
     *
     * @return 连接管理器
     */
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

    /**
     * 获取属性列表
     *
     * @return 结果映射
     */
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

    /**
     * 判断是否只读
     *
     * @return 是否只读
     */
    @Override
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    /**
     * 开启/关闭自增列显式插入
     *
     * @param database 库名称，可为空
     * @param schema   模式名称
     * @param table    表名称
     * @param enabled  是否启用
     */
    @Override
    public void setIdentityInsert(String database, String schema, String table, boolean enabled) {
        if (StringUtil.isBlank(table)) {
            return;
        }
        String sql = "SET IDENTITY_INSERT " + DBUtil.wrap(schema, table, DBDialect.DAMENG)
                + (enabled ? " ON;" : " OFF;");
        this.executeSqlSimple(database, schema, sql);
    }

    /**
     * 查询表空间列表
     *
     * @return 表空间
     */
    @Override
    public List<String> tableSpaces() {
        try {
            List<String> engines = new ArrayList<>();
            String sql;
            sql = "SELECT NAME AS TABLESPACE_NAME FROM V$TABLESPACE WHERE STATUS$ = 0";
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

    /**
     * 关闭对象
     */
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

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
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

    /**
     * 判断是否已连接
     *
     * @return 是否已连接
     */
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

    /**
     * 启动对象
     *
     * @param timeout 参数
     */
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

    /**
     * 状态属性
     *
     * @return 属性
     */
    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    /**
     * 查询模式列表
     *
     * @param database 库名称，可为空
     * @return 模式，不存在时返回 {@code null}
     */
    @Override
    public List<DamengSchema> selectSchemas(String database) {
        try {
            Statement statement = this.getConnManager().connection(database).createStatement();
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询模式
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 模式，不存在时返回 {@code null}
     */
    @Override
    public DamengSchema schema(String dbName, String schema) {
        try {
            DamengSchema dbSchema = new DamengSchema();
            dbSchema.setName(schema);
            dbSchema.setDbName(dbName);
            return dbSchema;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 创建模式
     *
     * @param schema 模式名称，可为空
     */
    @Override
    public void createSchema(DBSchema schema) {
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
     * @param schema 模式名称，可为空
     * @return 是否成功
     */
    @Override
    public boolean alterSchema(DBSchema schema) {
        // 达梦不支持 ALTER SCHEMA ... RENAME 语法，改名需重建模式，这里明确拒绝而不是假装成功
        throw new ShellException("达梦不支持修改模式，请删除后重建");
    }

    /**
     * 删除数据库
     *
     * @param database 库名称，可为空
     * @return 是否成功
     */
    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("达梦不支持通过数据库连接删除数据库");
    }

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
     * 删除模式
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 是否成功
     */
    @Override
    public boolean dropSchema(String dbName, String schema) {
        try {
            String scope = this.scopeOf(dbName, schema);
            String sql = "DROP SCHEMA " + DBUtil.wrap(scope, DBDialect.DAMENG) + " CASCADE";
            this.printSql(sql);
            Statement statement = this.getConnManager().connection().createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 表 =====

    /**
     * 查询表信息
     *
     * @param param 查询参数
     * @return 表对象
     */
    @Override
    public DamengTable selectTable(DBTableSelectParam param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询表列表
     *
     * @param param 查询参数
     * @return 表列表
     */
    @Override
    public List<DamengTable> selectTables(DBTableSelectParam param) {
        try {
            String schema = param.getSchema();
            String tableNameFilter = param.getTableName();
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

    /**
     * 创建表
     *
     * @param param 参数
     */
    @Override
    public void createTable(DBTableCreateParam<?> param) {
        Connection connection = null;
        try {
            String schema = param.schema();
            connection = this.connection(null, schema);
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
     * @param param 参数
     */
    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        Connection connection = null;
        try {
            List<String> sqlList = DamengTableAlertSqlGenerator.generateSql(param);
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    /**
     * 重命名表
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param oldTableName 原表名称
     * @param newTableName 新表名称
     */
    @Override
    public void renameTable(String database, String schema, String oldTableName, String newTableName) {
        schema = this.scopeOf(database, schema);
        try {
            String sql = "ALTER TABLE " + DBUtil.wrap(schema, oldTableName, DBDialect.DAMENG)
                    + " RENAME TO " + DBUtil.wrap(newTableName, DBDialect.DAMENG);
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
     * 克隆表
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @param newTableName 新表名称
     * @param includeRecord 参数
     * @return 结果
     */
    @Override
    public String cloneTable(String dbName, String schema, String tableName, String newTableName, boolean includeRecord) {
        schema = this.scopeOf(dbName, schema);
        // 查询检查
        List<DamengCheck> checks = this.selectChecks(dbName, schema, tableName);
        // 查询触发器
        List<DamengTrigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(null, schema, tableName));
        // 查询外键
        List<DamengForeignKey> foreignKeys = this.selectForeignKeys(null, schema, tableName);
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
        if (foreignKeys != null) {
            for (DamengForeignKey foreignKey : foreignKeys) {
                foreignKey.setName(foreignKey.getName() + DBUtil.genCloneName());
                foreignKey.clearStatus();
                foreignKey.clearOriginalData();
                foreignKey.setCreated(true);
            }
        }

        try {
            Connection connection = this.connection(null, schema);
            // 建表语句里的自引用（外键、检查约束）与对象名称都要指向新表
            String definition = this.showCreateTable(dbName, schema, tableName);
            definition = ShellDdlHelper.renameQualifiedReferences(
                    definition, schema, tableName, newTableName, DBDialect.DAMENG);
            String sql = ShellDdlHelper.renameCreateDefinition(
                    definition, schema, newTableName, DBDialect.DAMENG);
            this.printSql(sql);
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.execute();
            IOUtil.close(stmt);
            DamengTable table = new DamengTable();
            table.setSchema(schema);
            table.setName(newTableName);

            // 克隆表结构的检查、外键、触发器
            DBTableAlertParam<DamengTable> alertTableParam = new DBTableAlertParam<>(table);
            alertTableParam.setTable(table);
            alertTableParam.setColumns(new DBColumns<>(this.selectColumns(new DBColumnSelectParam(null, schema, newTableName))));
            alertTableParam.setIndexes(DBIndexs.of(this.selectIndexes(new DBIndexSelectParam(null, schema, newTableName))));
            alertTableParam.setChecks(DBChecks.of(checks));
            alertTableParam.setTriggers(DBTriggers.of(triggers));
            alertTableParam.setForeignKeys(DBForeignKeys.of(foreignKeys));
            this.alertTable(alertTableParam);

            // 克隆数据
            if (includeRecord) {
                // 查询字段列表
                DBColumnSelectParam param = new DBColumnSelectParam(null, schema, newTableName);
                param.setSchema(schema);
                param.setTableName(newTableName);
                DBColumns<DamengColumn> columns = new DBColumns<>(this.selectColumns(param));
                StringBuilder builder = new StringBuilder();
                for (DamengColumn column : columns) {
                    builder.append(DBUtil.wrap(column.getName(), DBDialect.DAMENG))
                            .append(" ,");
                }
                StringUtil.deleteLast(builder, ",");

                // 处理数据：只有自增列存在时才需要开关 IDENTITY_INSERT，
                // 普通表执行该语句会直接报语法错误
                boolean identity = columns.stream().anyMatch(DBColumn::isAutoIncrement);
                String qualifiedName = DBUtil.wrap(schema, newTableName, this.dialect());
                String sql1 = "SET IDENTITY_INSERT " + qualifiedName + " ON;";
                String sql2 = "INSERT INTO " + qualifiedName
                        + "(" + builder + ")"
                        + " SELECT " + builder + " FROM " + DBUtil.wrap(schema, tableName, this.dialect());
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
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return newTableName;
    }

    /**
     * 清空表
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     */
    @Override
    public void clearTable(String database, String schema, String tableName) {
        schema = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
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
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     */
    @Override
    public void truncateTable(String database, String schema, String tableName) {
        schema = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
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
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     */
    @Override
    public void dropTable(String database, String schema, String tableName) {
        schema = this.scopeOf(database, schema);
        try {
            Statement statement = this.connection(database, schema).createStatement();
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
            sql = "SELECT COUNT(*) FROM ALL_OBJECTS WHERE OBJECT_TYPE = 'SCH' AND OBJECT_NAME = ?;";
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
     * 查询建表语句
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 建表语句
     */
    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        return this.showCreateDdl(database, schema, "TABLE", tableName);
    }

    /**
     * 获取表数量
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 表数量
     */
    @Override
    public int tableSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        return this.count(database, owner,
                "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = ?", owner);
    }

    // ===== 视图 =====

    /**
     * 查询视图信息
     *
     * @param param 查询参数
     * @return 视图对象
     */
    @Override
    public DamengView selectView(DBViewSelectParam param) {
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
                if (readOnly == null) {
                    readOnly = StringUtil.containsIgnoreCase(createDefinition, "WITH READ ONLY;") ? "Y" : "N";
                }
                view = new DamengView();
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
     * 查询视图列表
     *
     * @param param 查询参数
     * @return 视图列表
     */
    @Override
    public List<DamengView> selectViews(DBViewSelectParam param) {
        try {
            String schema = param.getSchema();
            String viewName = param.getViewName();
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
     * 查询视图字段列表
     *
     * @param param 查询参数
     * @return 字段列表
     */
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询视图记录列表
     *
     * @param param 参数
     * @return 记录
     */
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
            DBColumns<DamengColumn> recordColumns = columns == null || columns.isEmpty()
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

    /**
     * 判断是否存在视图
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param viewName 视图名称
     * @return 是否存在
     */
    @Override
    public boolean existView(String database, String schema, String viewName) {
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
     * 创建视图
     *
     * @param param 参数
     */
    @Override
    public void createView(DBViewCreateParam<?> param) {
        Connection connection = null;
        try {
            List<String> sqlList = DamengViewCreateSqlGenerator.generateSql(param);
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
    @Override
    public void alertView(DBViewAlertParam<?> param) {
        Connection connection = null;
        try {
            List<String> sqlList = DamengViewAlertSqlGenerator.generateSql(param);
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    /**
     * 重命名视图
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param oldViewName 原视图名称
     * @param newViewName 新视图名称
     */
    @Override
    public void renameView(String database, String schema, String oldViewName, String newViewName) {
        try {
            // 查询
            DamengView view = this.selectView(database, schema, oldViewName);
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 克隆视图
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param viewName 视图名称
     * @param newViewName 新视图名称
     */
    @Override
    public void cloneView(String dbName, String schema, String viewName, String newViewName) {
        String scope = this.scopeOf(dbName, schema);
        String sql = ShellDdlHelper.renameCreateDefinition(
                this.showCreateView(dbName, scope, viewName), scope, newViewName, DBDialect.DAMENG);
        this.printSql(sql);
        this.executeSqlSimple(dbName, scope, sql);
    }

    /**
     * 删除视图
     *
     * @param view 视图
     */
    @Override
    public void dropView(DBView view) {
        try {
            String sql = "DROP VIEW IF EXISTS " + DBUtil.wrap(view.getSchema(), view.getName(), DBDialect.DAMENG);
            Statement statement = this.connection(null, view.getSchema()).createStatement();
            this.printSql(sql);
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询建视图语句
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 建视图语句
     */
    @Override
    public String showCreateView(DBView view) {
        String database = view.getDbName();
        String schema = view.getSchema();
        String viewName = view.getName();
        return this.showCreateDdl(database, schema, "VIEW", viewName);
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

    /**
     * 获取视图数量
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 视图数量
     */
    @Override
    public int viewSize(String database, String schema) {
        String owner = this.scopeOf(database, schema);
        return this.count(database, owner,
                "SELECT COUNT(*) FROM ALL_VIEWS WHERE OWNER = ?", owner);
    }

    // ===== 字段 =====

    /**
     * 查询字段列表
     *
     * @param param 查询参数
     * @return 字段列表
     */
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
                createSql = this.showCreateTable(null, schema, tableName);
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
                column.typeProperty().set(typeName.toUpperCase());
            }
            if (column != null && isIdentity) {
                column.setAutoIncrement(isIdentity);
                if (!isView) {
                    try {
                        String ddl = this.showCreateTable(null, schema, name);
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

    // ===== 约束与键 =====

    /**
     * 查询检查约束
     *
     * @param param 参数
     * @return 检查约束，不存在时返回 {@code null}
     */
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询表列表
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 表，不存在时返回 {@code null}
     */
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询外键
     *
     * @param param 参数
     * @return 外键，不存在时返回 {@code null}
     */
    @Override
    public List<DamengForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String tableName = param.getTableName();
        schema = this.scopeOf(database, schema);
        try {
            // 模式为必备条件；表名按参数可选收窄。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        AC.DELETE_RULE,
                        NULL AS "UPDATE_RULE",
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
                    String updateRule = resultSet.getString("UPDATE_RULE");
                    String deleteRule = resultSet.getString("DELETE_RULE");
                    foreignKey = new DamengForeignKey();
                    foreignKey.setName(fkName);
                    foreignKey.setTableName(fkTableName);
                    foreignKey.setUpdatePolicy(updateRule == null ? null : updateRule.toUpperCase());
                    foreignKey.setDeletePolicy(deleteRule == null ? null : deleteRule.toUpperCase());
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询主键
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @return 主键，不存在时返回 {@code null}
     */
    @Override
    public List<String> selectPrimaryKeys(String dbName, String schema, String tableName) {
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    // ===== 索引 =====

    /**
     * 查询索引列表
     *
     * @param param 参数
     * @return 索引，不存在时返回 {@code null}
     */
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

    /**
     * 查询索引
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param indexName 索引名称
     * @return 结果
     */
    @Override
    public String selectIndexDefinition(String database, String schema, String indexName) {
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
     * 执行索引
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param sqlList SQL 列表
     */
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

    /**
     * 查询触发器列表
     *
     * @param param 查询参数
     * @return 触发器列表
     */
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
                        DBMS_METADATA.GET_DDL('TRIGGER', A.TRIGGER_NAME, A.OWNER) AS DLL
                    FROM
                        ALL_TRIGGERS A
                    WHERE
                        A.OWNER = ?
                    """);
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

    /**
     * 判断索引是否存在
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 是否存在
     */

    /**
     * 删除触发器
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @param tableName   所属表名称
     */
    @Override
    public void dropTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        String tableName = trigger.getTableName();
        String scope = this.scopeOf(database, schema);
        String sql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(scope, triggerName, DBDialect.DAMENG);
        this.executeTriggerSql(database, scope, List.of(sql));
    }

    /**
     * 查询建触发器语句
     *
     * @param database    库名称
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @return 建触发器语句
     */
    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        return this.showCreateDdl(database, schema, "TRIGGER", triggerName);
    }

    // ===== 类型 =====

    /**
     * 查询类型列表
     *
     * @param param 参数
     * @return 类型，不存在时返回 {@code null}
     */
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
                        if (StringUtil.isBlank(name) || !names.add(name.toUpperCase())) {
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
                String definition = definitions.get(type.getName().toUpperCase());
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
                    definitions.merge(name.toUpperCase(), text, (oldText, newText) -> oldText + "\n" + newText);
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
                String dependencyName = dependency.getName().toUpperCase();
                if (containsTypeReference(definition, dependency.getName())
                        && !type.getDependencies().contains(dependencyName)) {
                    type.getDependencies().add(dependencyName);
                }
            }
        }
    }

    /**
     * 判断是否存在类型
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param typeName 类型名称
     * @return 是否存在
     */
    @Override
    public boolean existType(String database, String schema, String typeName) {
        return !this.selectTypes(new DBTypeSelectParam(database, schema, typeName)).isEmpty();
    }

    /**
     * 删除类型
     *
     * @param definition 定义对象
     */
    @Override
    public void dropType(DBTypeDefinition definition) {
        String scope = this.scopeOf(definition.getDbName(), definition.getSchema());
        // 达梦的类（CLASS）与对象类型（TYPE）使用不同的删除关键字
        String keyword = StringUtil.equalsIgnoreCase(definition.getObjectType(), "CLASS") ? "CLASS" : "TYPE";
        String sql = "DROP " + keyword + " " + DBUtil.wrap(scope, definition.getName(), DBDialect.DAMENG);
        this.executeTypeSql(null, scope, List.of(sql));
    }

    /**
     * 查询创建语句类型
     *
     * @return 创建语句，不存在时返回 {@code null}
     */
    @Override
    public String showCreateType(String database, String schema, String typeName) {
        // 复用已有的完整类型查询，避免重复拼装DDL
        for (DamengTypeDefinition type : this.selectTypes(new DBTypeSelectParam(database, schema))) {
            if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) {
                return ShellTypeHelper.stripTerminator(type.getCreateDefinition());
            }
        }
        return null;
    }

    // ===== 序列 =====

    /**
     * 查询序列
     *
     * @param param 参数
     * @return 序列，不存在时返回 {@code null}
     */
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 查询序列列表
     *
     * @param param 查询参数
     * @return 触发器列表
     */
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 判断是否存在对象
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param tableName 表名称
     * @return 是否存在
     */
    @Override
    public boolean existAutoIncrement(String dbName, String schema, String tableName) {
        try {
            Connection connection = this.connection(dbName, schema);
            boolean exist = false;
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
            return exist;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    //    }

    /**
     * 创建序列
     *
     * @param param 参数
     */
    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        try {
            String sql = DamengSequenceCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.connection(null, param.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 修改序列
     *
     * @param param 参数
     */
    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        Connection connection = null;
        try {
            String sql = DamengSequenceAlertSqlGenerator.generateSqlSingle(param);
            // 无变化
            if (StringUtil.isBlank(sql)) {
                return;
            }
            String schema = param.getSchema();
            connection = this.connection(null, schema);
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

    /**
     * 重命名序列
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param oldSequenceName 原序列名称
     * @param newSequenceName 新序列名称
     */
    @Override
    public void renameSequence(String dbName, String schema, String oldSequenceName, String newSequenceName) {
        try {
            String scope = this.scopeOf(dbName, schema);
            // 达梦没有 ALTER SEQUENCE ... RENAME，按「克隆新序列 + 删除旧序列」实现改名
            this.cloneSequence(dbName, scope, oldSequenceName, newSequenceName);
            DamengSequence sequence = new DamengSequence();
            sequence.setDbName(dbName);
            sequence.setSchema(scope);
            sequence.setName(oldSequenceName);
            this.dropSequence(sequence);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 克隆序列
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param sequenceName 序列名称
     * @param newSequenceName 新序列名称
     */
    @Override
    public void cloneSequence(String database, String schema, String sequenceName, String newSequenceName) {
        String scope = this.scopeOf(database, schema);
        String sql = ShellDdlHelper.renameCreateDefinition(
                this.showCreateSequence(database, scope, sequenceName), scope, newSequenceName, DBDialect.DAMENG);
        this.printSql(sql);
        this.executeSqlSimple(database, scope, sql);
    }

    /**
     * 查询创建语句序列
     *
     * @return 创建语句，不存在时返回 {@code null}
     */
    @Override
    public String showCreateSequence(DBSequence sequence) {
        String database = sequence.getDbName();
        String schema = sequence.getSchema();
        String sequenceName = sequence.getName();
        return this.showCreateDdl(database, schema, "SEQUENCE", sequenceName);
    }

    /**
     * 查询序列数量
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 数量
     */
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
        return size;
    }

    // ===== 例程（函数/过程） =====

    //    }

    /**
     * 查询函数
     *
     * @param param 参数
     * @return 函数，不存在时返回 {@code null}
     */
    @Override
    public DamengFunction selectFunction(DBFunctionSelectParam param) {
        try {
            String schema = param.getSchema();
            String dbName = param.getDbName();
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
                if (param.isFull()) {
                    List<DamengRoutineParam> params = (List<DamengRoutineParam>) this.listFunctionParam(dbName, schema, functionName);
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
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    //    }

    /**
     * 查询函数列表
     *
     * @param param 参数
     * @return 函数，不存在时返回 {@code null}
     */
    @Override
    public List<DamengFunction> selectFunctions(DBFunctionSelectParam param) {
        try {
            String dbName = param.getDbName();
            String schema = param.getSchema();
            String functionName = param.getFunctionName();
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
                if (param.isFull()) {
                    List<DamengRoutineParam> params = (List<DamengRoutineParam>) this.listFunctionParam(dbName, schema, name);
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

    /**
     * 查询存储过程
     *
     * @param param 参数
     * @return 存储过程，不存在时返回 {@code null}
     */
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
                    List<DamengRoutineParam> params = (List<DamengRoutineParam>) this.listProcedureParam(dbName, schema, produceName);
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

    //    }

    /**
     * 查询存储过程列表
     *
     * @param param 参数
     * @return 存储过程，不存在时返回 {@code null}
     */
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
                    List<DamengRoutineParam> params = (List<DamengRoutineParam>) this.listProcedureParam(dbName, schema, name);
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

    /**
     * 查询例程参数
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param routineName 参数
     * @param routineType 参数
     * @return 例程参数
     */
    @Override
    public List<DamengRoutineParam> listRoutineParam(String dbName, String schema, String routineName, String routineType) throws Exception {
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
     * 创建函数
     *
     * @param param 参数
     */
    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        try {
            String sql = DamengFunctionCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.connection(null, param.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 创建存储过程
     *
     * @param param 参数
     */
    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        try {
            String sql = DamengProcedureCreateSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.connection(null, param.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 修改函数
     *
     * @param param 参数
     */
    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        try {
            Connection connection = this.connection(null, param.getSchema());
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
     * 修改存储过程
     *
     * @param param 参数
     */
    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        try {
            String sql = DamengProcedureAlertSqlGenerator.generateSqlSingle(param);
            this.printSql(sql);
            Statement statement = this.connection(null, param.getSchema()).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new ShellException(ex);
        }
    }

    /**
     * 重命名函数
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param oldFunctionName 原函数名称
     * @param newFunctionName 新函数名称
     */
    @Override
    public void renameFunction(String database, String schema, String oldFunctionName, String newFunctionName) {
        schema = this.scopeOf(database, schema);
        try {
            this.cloneFunction(database, schema, oldFunctionName, newFunctionName);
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
     * 重命名存储过程
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param oldProcedureName 原存储过程名称
     * @param newProcedureName 新存储过程名称
     */
    @Override
    public void renameProcedure(String database, String schema, String oldProcedureName, String newProcedureName) {
        schema = this.scopeOf(database, schema);
        try {
            this.cloneProcedure(database, schema, oldProcedureName, newProcedureName);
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
     * 克隆函数
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param functionName 函数名称
     * @param newFunctionName 新函数名称
     */
    @Override
    public void cloneFunction(String dbName, String schema, String functionName, String newFunctionName) {
        String scope = this.scopeOf(dbName, schema);
        String sql = ShellDdlHelper.renameCreateDefinition(
                this.showCreateFunction(dbName, scope, functionName), scope, newFunctionName, DBDialect.DAMENG);
        this.printSql(sql);
        this.executeSqlSimple(dbName, scope, sql);
    }

    /**
     * 克隆存储过程
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param procedureName 存储过程名称
     * @param newProcedureName 新存储过程名称
     */
    @Override
    public void cloneProcedure(String dbName, String schema, String procedureName, String newProcedureName) {
        String scope = this.scopeOf(dbName, schema);
        String sql = ShellDdlHelper.renameCreateDefinition(
                this.showCreateProcedure(dbName, scope, procedureName), scope, newProcedureName, DBDialect.DAMENG);
        this.printSql(sql);
        this.executeSqlSimple(dbName, scope, sql);
    }

    /**
     * 查询建函数语句
     *
     * @param database     库名称
     * @param schema       模式名称
     * @param functionName 函数名称
     * @return 建函数语句
     */
    @Override
    public String showCreateFunction(DBFunction function) {
        String database = function.getDbName();
        String schema = function.getSchema();
        String functionName = function.getName();
        return this.showCreateDdl(database, schema, "FUNCTION", functionName);
    }

    /**
     * 查询建过程语句
     *
     * @param database      库名称
     * @param schema        模式名称
     * @param procedureName 过程名称
     * @return 建过程语句
     */
    @Override
    public String showCreateProcedure(DBProcedure procedure) {
        String database = procedure.getDbName();
        String schema = procedure.getSchema();
        String procedureName = procedure.getName();
        return this.showCreateDdl(database, schema, "PROCEDURE", procedureName);
    }

    /**
     * 获取函数数量
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 函数数量
     */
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

    /**
     * 获取存储过程数量
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 存储过程数量
     */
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

    /**
     * 查询记录
     *
     * @param param 参数
     * @return 记录，不存在时返回 {@code null}
     */
    @Override
    public DamengRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        try {
            String schema = param.getSchema();
            String tableName = param.getTableName();
            Connection connection = this.connection(null, schema);
            DamengRecordPrimaryKey primaryKey = (DamengRecordPrimaryKey) param.getPrimaryKey();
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

    /**
     * 查询记录总数
     *
     * @param param 查询参数
     * @return 记录总数
     */
    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> param = (DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey>) p;
        long count = 0;
        try {
            Connection connection = this.connection(null, param.getSchema());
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
     * 查询记录列表
     *
     * @param param 查询参数
     * @return 记录列表
     */
    @Override
    public List<DamengRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> param = (DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey>) p;
        try {
            Connection connection = this.connection(null, param.getSchema());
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
     * 新增记录
     *
     * @param param 新增参数
     * @return 受影响的行数
     */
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
            Connection connection = this.connection(null, param.getSchema());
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
                DamengRecordPrimaryKey primaryKey = (DamengRecordPrimaryKey) param.getPrimaryKey();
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
    /**
     * 提取例程体
     * <p>
     * 达梦的 {@code DBMS_METADATA} 只在部分版本为函数/过程 DDL 插入 {@code AS} 分隔行，
     * 直接按下标截取会越界或截到错误位置。
     *
     * @param createDefinition 建例程语句
     * @return 例程体
     */
    private static String routineBody(String createDefinition) {
        if (StringUtil.isBlank(createDefinition)) {
            return "";
        }
        Matcher matcher = ROUTINE_BODY_PATTERN.matcher(createDefinition);
        return matcher.find() ? createDefinition.substring(matcher.end()) : createDefinition;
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

    /**
     * 删除记录
     *
     * @param param 删除参数
     * @return 受影响的行数
     */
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
                DamengRecordPrimaryKey primaryKey = (DamengRecordPrimaryKey) param.getPrimaryKey();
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

    // ===== SQL 执行 =====

    //    }

    /**
     * 执行SQL
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param sql SQL 语句
     * @return SQL
     */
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
            ex.printStackTrace();
            DBUtil.rollback(connection);
        }
        return result;
    }

    /**
     * 执行SQL
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param sql SQL 语句
     * @return 执行结果
     */
    @Override
    public DBQueryResults<ShellDamengExecuteResult> executeSql(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        DBQueryResults<ShellDamengExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.DAMENG);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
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
     * 获取对象
     *
     * @param statement 语句
     * @return 结果
     */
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
     * 打印 SQL
     *
     * @param sql SQL 语句
     */
    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.dialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    //    }

    // ===== 元信息 =====

    /**
     * 查询产品信息
     *
     * @return 结果
     */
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

    /**
     * 查询版本
     *
     * @return 结果
     */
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

    // ===== 特性 =====

    /**
     * 判断是否端口
     *
     * @param feature 参数
     * @return 是否成立
     */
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

}
