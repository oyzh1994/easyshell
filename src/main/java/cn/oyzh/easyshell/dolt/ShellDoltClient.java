package cn.oyzh.easyshell.dolt;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.ShellViewDefinitionUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.dolt.object.DoltEvent;
import cn.oyzh.easyshell.dolt.generator.event.DoltEventAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.event.DoltEventCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.function.DoltFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.function.DoltFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.procedure.DoltProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.procedure.DoltProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.table.DoltTableAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.table.DoltTableCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.view.DoltViewAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.view.DoltViewCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.object.DoltCheck;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.dolt.object.DoltDatabase;
import cn.oyzh.easyshell.dolt.object.DoltForeignKey;
import cn.oyzh.easyshell.dolt.object.DoltFunction;
import cn.oyzh.easyshell.dolt.object.DoltIndex;
import cn.oyzh.easyshell.dolt.object.DoltProcedure;
import cn.oyzh.easyshell.dolt.object.DoltRecord;
import cn.oyzh.easyshell.dolt.object.DoltRecordPrimaryKey;
import cn.oyzh.easyshell.dolt.object.DoltRoutineParam;
import cn.oyzh.easyshell.dolt.object.DoltTable;
import cn.oyzh.easyshell.dolt.object.DoltTrigger;
import cn.oyzh.easyshell.dolt.object.DoltView;
import cn.oyzh.easyshell.dolt.object.DoltViewUpdateMapping;
import cn.oyzh.easyshell.query.dolt.ShellDoltExecuteResult;
import cn.oyzh.easyshell.query.dolt.ShellDoltExplainResult;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.easyshell.util.db.ShellRoutineCharacteristicUtil;
import cn.oyzh.easyshell.util.dolt.ShellDoltDataUtil;
import cn.oyzh.easyshell.util.dolt.ShellDoltUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBException;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.event.DBEvent;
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
import java.sql.Connection;
import java.sql.DatabaseMetaData;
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
 * Dolt数据库客户端封装，提供数据库连接、表/视图/函数/过程/事件/触发器等对象的CRUD操作，
 * 以及SQL执行、记录管理、索引/外键/检查约束管理等功能
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDoltClient implements ShellBaseClient, DBClient {

    static {
        // 禁用驱动的主动清理线程（Dolt 复用 MySQL 协议驱动）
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

    // ===== 连接与属性 =====

    /**
     * 构造Dolt客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellDoltClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.DOLT;
    }

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellDoltConnManager();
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
            JulLog.warn("Dolt client close error.", ex);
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
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "DOLT");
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
                throw new RuntimeException("Failed to start Dolt proxy tunnel", ex);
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
            JulLog.warn("Dolt client start error", ex);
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
        if (column instanceof DoltColumn doltColumn) {
            return ShellDoltDataUtil.valueStandardization(doltColumn,
                    recordData.value(columnName));
        }
        return recordData.value(columnName);
    }

    // ===== 库与模式 =====

    @Override
    public List<DoltDatabase> selectDatabases() {
        try {
            Statement statement = this.connection().createStatement();
            ResultSet resultSet = statement.executeQuery("SHOW DATABASES");
            List<DoltDatabase> list = new ArrayList<>();
            while (resultSet.next()) {
                DoltDatabase databases = new DoltDatabase();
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
    public DoltDatabase database(String dbName) {
        try {
            DoltDatabase database = new DoltDatabase();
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

    @Override
    public DBDatabase newDatabase() {
        return new DoltDatabase();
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
        DoltDatabase db = (DoltDatabase) database;
        try {
            StringBuilder builder = new StringBuilder("CREATE DATABASE ");
            builder.append(DBUtil.wrap(db.getName(), this.getDialect()));
            if (StringUtil.isNotBlank(db.getCharset())) {
                builder.append(" CHARACTER SET ").append(DBUtil.wrapData(db.getCharset(), this.getDialect()));
            }
            if (StringUtil.isNotBlank(db.getCollation())) {
                builder.append(" COLLATE ").append(DBUtil.wrapData(db.getCollation(), this.getDialect()));
            }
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
    public void createSchema(DBSchema schema) {
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            return;
        }
        this.executeSqlSimple(null, null,
                "CREATE DATABASE " + DBUtil.wrap(schema.getName(), this.getDialect()));
    }

    @Override
    public boolean alterDatabase(DBDatabase database) {
        DoltDatabase db = (DoltDatabase) database;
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
    public boolean alterSchema(DBSchema schema) {
        return false;
    }

    @Override
    public boolean dropDatabase(String dbName) {
        try {
            String sql = "DROP DATABASE " + DBUtil.wrap(dbName, this.getDialect());
            this.printSql(sql);
            Statement statement = this.connection(dbName, null).createStatement();
            statement.executeUpdate(sql);
            IOUtil.close(statement);
            return true;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean dropSchema(String database, String schema) {
        String name = this.scopeOf(database, schema);
        return StringUtil.isNotBlank(name) && this.dropDatabase(name);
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

    /**
     * 关闭会话的 information_schema 统计缓存。
     *
     * <p>Dolt 8 默认把 information_schema.TABLES 的统计信息（含 AUTO_INCREMENT）
     * 缓存 86400 秒，刚执行完 `ALTER TABLE ... AUTO_INCREMENT = n` 再查仍是旧值，
     * 表现就是保存后回显没变（`SHOW CREATE TABLE` 已经是新值）。
     * 把会话变量设为 0 让后续查询都取实时统计；Dolt 5.x 没有这个变量，忽略即可。</p>
     *
     * @param connection 连接
     */
    private void disableStatisticsCache(Connection connection) {
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION information_schema_stats_expiry = 0");
        } catch (Exception ignored) {
            // Dolt 5.x 不支持该变量，保持默认行为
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
    //    public DoltTable selectTableSimple(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        param.setTableName(tableName);
    //        return this.selectTable(param);
    //    }

    @Override
    public DoltTable selectTable(DBTableSelectParam entry) {
        String dbName = entry.getDbName();
        String tableName = entry.getTableName();
        try {
            DoltTable table = new DoltTable();
            table.setDbName(dbName);
            table.setName(tableName);
            Connection connection = this.connection(dbName, null);
            this.disableStatisticsCache(connection);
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
                        `TABLE_TYPE` = 'BASE TABLE'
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
            //                    if (ShellDoltUtil.checkTableType(resultSet, dbName)) {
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
    //    public List<DoltTable> selectTablesSimple(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectTables(param);
    //    }

    @Override
    public List<DoltTable> selectTables(DBTableSelectParam param) {
        String dbName = param.getDbName();
        String tableName = param.getTableName();
        try {
            List<DoltTable> tables = new ArrayList<>();
            Connection connection = this.connection(dbName, null);
            this.disableStatisticsCache(connection);
            // 库是必备条件，表名按参数可选收窄（表设计页签按名称取单表时使用）。
            StringBuilder sql = new StringBuilder("""
                    SELECT
                        `AUTO_INCREMENT`, `ROW_FORMAT`, `TABLE_COLLATION`, `TABLE_NAME`, `TABLE_COMMENT`, `ENGINE`
                    FROM
                        information_schema.TABLES
                    WHERE
                        `TABLE_SCHEMA` = ?
                    AND
                        `TABLE_TYPE` = 'BASE TABLE'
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
                DoltTable table = new DoltTable();
                String tableEngine = resultSet.getString("ENGINE");
                String name = resultSet.getString("TABLE_NAME");
                String rowFormat = resultSet.getString("ROW_FORMAT");
                Long autoIncrement = resultSet.getLong("AUTO_INCREMENT");
                String tableComment = resultSet.getString("TABLE_COMMENT");
                String tableCollation = resultSet.getString("TABLE_COLLATION");
                if (param.isFull()) {
                    String showCreateTable = this.showCreateTable(this.table(dbName, null, name));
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
            //        if (ShellDoltUtil.checkTableType(resultSet, dbName)) {
            //            DoltTable table = new DoltTable();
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
    public void createTable(DBTableCreateParam<?> param) {
        Connection connection = null;
        try {
            String dbName = param.dbName();
            connection = this.connection(dbName, null);
            Statement statement = connection.createStatement();
            List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, DoltTableCreateSqlGenerator.class);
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
        // Dolt/MariaDB 不支持 CREATE OR REPLACE TRIGGER，变更触发器被生成器拆成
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
            List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DoltTableAlertSqlGenerator.class);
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
        // DoltTable table = this.selectTable(selectTableParam);
        // 查询检查
        List<DoltCheck> checks = this.selectChecks(new DBCheckSelectParam(dbName, null, tableName));
        // // 查询索引
        // DBObjects<DoltIndex> indexes = this.indexes(dbName, tableName);
        // 查询触发器
        List<DoltTrigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(dbName, null, tableName));
        // 查询外键
        List<DoltForeignKey> foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(dbName, null, tableName));
        // // 查询字段
        // DBColumnSelectParam selectColumnParam = new DBColumnSelectParam();
        // selectColumnParam.setDbName(dbName);
        // selectColumnParam.setTableName(tableName);
        // DBColumns<DoltColumn> columns = this.selectColumns(selectColumnParam);
        if (checks != null) {
            for (DoltCheck check : checks) {
                check.setName(check.getName() + DBUtil.genCloneName());
                check.clearStatus();
                check.clearOriginalData();
                check.setCreated(true);
            }
        }
        if (triggers != null) {
            for (DoltTrigger trigger : triggers) {
                trigger.setName(trigger.getName() + DBUtil.genCloneName());
                trigger.clearStatus();
                trigger.clearOriginalData();
                trigger.setCreated(true);
            }
        }
        // if (indexes != null) {
        //     for (DoltIndex index : indexes) {
        //         index.setName(index.getName() + ShellDoltUtil.genCloneName());
        //     }
        // }
        if (foreignKeys != null) {
            for (DoltForeignKey foreignKey : foreignKeys) {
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
            DoltTable table = new DoltTable();
            table.setDbName(dbName);
            table.setName(newTableName);

            // 克隆表结构的检查、外键、触发器
            List<DoltColumn> columns = this.selectColumns(new DBColumnSelectParam(dbName, null, newTableName));
            DBTableAlertParam<DoltTable> alertTableParam = new DBTableAlertParam<>(table);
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
                // 否则 Dolt 报 "The value specified for generated column ... is not allowed"，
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
                try {
                    // 克隆中断时一并清掉本次建出的克隆触发器，避免留下孤儿触发器
                    this.dropTableTriggers(database, schema, dbName, newTableName);
                } catch (Exception ignored) {
                }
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
            // Dolt 在部分克隆/异常删除链路下会遗留 dolt_schemas 中的孤儿触发器，
            // 导致 INFORMATION_SCHEMA.TRIGGERS 整体报 1146；删除表前显式清理其触发器。
            this.dropTableTriggers(database, schema, dbName, tableName);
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

    /**
     * 删除指定表的全部触发器（直接按 dolt_schemas 匹配宿主表，避免其他孤儿触发器拖垮元数据查询）
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param dbName    实际库名
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dropTableTriggers(String database, String schema, String dbName, String tableName) throws Exception {
        Connection connection = this.connection(database, schema);
        String querySql = "SELECT `name`, `fragment` FROM " + DBUtil.wrap(dbName, this.getDialect())
                + ".`dolt_schemas` WHERE `type` = 'trigger'";
        List<String> triggerNames = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(querySql)) {
            while (resultSet.next()) {
                String name = resultSet.getString("name");
                String fragment = resultSet.getString("fragment");
                DoltTrigger trigger = parseTriggerFragment(name, fragment);
                if (trigger != null && tableName.equalsIgnoreCase(trigger.getTableName())) {
                    triggerNames.add(name);
                }
            }
        }
        for (String triggerName : triggerNames) {
            String dropSql = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(dbName, triggerName, this.getDialect());
            this.printSql(dropSql);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(dropSql);
            }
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
                if (ShellDoltUtil.checkTableType(resultSet, dbName)) {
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

    // public DoltTable selectFullTable(DBTableSelectParam param) {
    //     try {
    //         String dbName = param.getDbName();
    //         String tableName = param.getTableName();
    //         DoltTable table = new DoltTable();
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
    //    public DoltView selectViewSimple(String database, String schema, String viewName) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBViewSelectParam param = new DBViewSelectParam(dbName, null, viewName);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        param.setViewName(viewName);
    //        return this.selectView(param);
    //    }

    @Override
    public DoltView selectView(DBViewSelectParam entry) {
        String dbName = entry.getDbName();
        String viewName = entry.getViewName();
        try {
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
            DoltView view = new DoltView();
            view.setDbName(dbName);
            boolean found = false;
            while (resultSet.next()) {
                found = true;
                String name = resultSet.getString("TABLE_NAME");
                String updatable = resultSet.getString("UPDATABLE");
                String definition = resultSet.getString("DEFINITION");
                String checkOption = resultSet.getString("CHECK_OPTION");
                String securityType = resultSet.getString("SECURITY_TYPE");
                // Dolt/MariaDB 视图不支持注释，不再读取固定的 TABLE_COMMENT="VIEW"（原逻辑：String tableComment = resultSet.getString("TABLE_COMMENT");）
                if (entry.isFull()) {
                    //Map<String, String> info = ShellDoltHelper.getViewInfo(connection, dbName, tableName);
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
                // Dolt/MariaDB 视图不支持注释，TABLE_COMMENT 恒为 "VIEW"，不能作为视图注释回填（原逻辑：view.setComment(tableComment);）
                view.setDefinition(definition);
                view.setCheckOption(checkOption);
                view.setSecurityType(securityType);
                view.setUpdatable(StringUtil.equalsIgnoreCase("YES", updatable));
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            // 对象不存在时返回 null，避免上层把空对象当成已存在
            if (!found) {
                return null;
            }
            if (entry.isFull()) {
                this.applyViewUpdateMapping(view, connection);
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
    //    public List<DoltView> selectViewsSimple(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBViewSelectParam param = new DBViewSelectParam(dbName, null, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectViews(param);
    //    }

    @Override
    public List<DoltView> selectViews(DBViewSelectParam entry) {
        String dbName = entry.getDbName();
        String viewName = entry.getViewName();
        try {
            List<DoltView> list = new ArrayList<>();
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
                DoltView view = new DoltView();
                String name = resultSet.getString("TABLE_NAME");
                String updatable = resultSet.getString("UPDATABLE");
                String definition = resultSet.getString("DEFINITION");
                String checkOption = resultSet.getString("CHECK_OPTION");
                // Dolt/MariaDB 视图不支持注释，不再读取固定的 TABLE_COMMENT="VIEW"（原逻辑：String tableComment = resultSet.getString("TABLE_COMMENT");）
                String securityType = resultSet.getString("SECURITY_TYPE");
                if (entry.isFull()) {
                    //Map<String, String> info = ShellDoltHelper.getViewInfo(connection, dbName, tableName);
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
                // Dolt/MariaDB 视图不支持注释，TABLE_COMMENT 恒为 "VIEW"，不能作为视图注释回填（原逻辑：view.setComment(tableComment);）
                view.setDefinition(definition);
                view.setCheckOption(checkOption);
                view.setSecurityType(securityType);
                view.setUpdatable(StringUtil.equalsIgnoreCase("YES", updatable));
                list.add(view);
            }
            // 关闭连接和释放资源
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            if (entry.isFull()) {
                for (DoltView view : list) {
                    this.applyViewUpdateMapping(view, connection);
                }
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            throw new ShellException(ex);
        }
    }

    /**
     * 解析简单视图到基表的更新映射。
     * <p>
     * Dolt 的视图 IS_UPDATABLE 恒为 NO 且不支持直接对视图执行 DML。
     * 仅单表、单 SELECT、纯字段投影（表达式列只读）且基表具备单列主键的
     * 视图允许写回基表，其余复杂视图保持只读。
     *
     * @param dbName      数据库名称
     * @param viewName    视图名称
     * @param viewColumns 视图字段
     * @return 更新映射；复杂视图或解析失败返回 null
     */
    public DoltViewUpdateMapping viewUpdateMapping(String dbName, String viewName,
                                                   DBColumns<?> viewColumns) {
        try {
            return this.resolveViewUpdateMapping(this.connection(dbName, null),
                    dbName, viewName, viewColumns);
        } catch (Exception ex) {
            JulLog.debug("Resolve dolt view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 应用视图更新映射并标记虚拟只读字段。
     *
     * @param view       视图
     * @param connection 数据库连接
     */
    private void applyViewUpdateMapping(DoltView view, Connection connection) {
        try {
            DBColumns<DoltColumn> columns = DBColumns.of(
                    this.viewColumns(new DBColumnSelectParam(view.getDbName(), null, view.getName())));
            view.setColumns(columns);
            DoltViewUpdateMapping mapping = this.resolveViewUpdateMapping(
                    connection, view.getDbName(), view.getName(), columns);
            if (mapping != null) {
                view.setUpdateMapping(mapping);
                mapping.applyTo(columns);
            }
            // Dolt 视图本身不可直接写入，只有解析出基表映射的简单视图才允许通过基表编辑
            view.setUpdatable(mapping != null);
        } catch (Exception ex) {
            JulLog.debug("Apply dolt view update mapping failed: {}", ex.getMessage());
        }
    }

    /**
     * 解析单表纯字段投影视图到基表的字段映射。
     *
     * @param connection  数据库连接
     * @param dbName      数据库名称
     * @param viewName    视图名称
     * @param viewColumns 视图字段
     * @return 更新映射；不满足条件时返回 null
     * @throws Exception 查询元数据异常
     */
    private DoltViewUpdateMapping resolveViewUpdateMapping(Connection connection, String dbName,
                                                           String viewName, DBColumns<?> viewColumns)
            throws Exception {
        if (connection == null || StringUtil.isBlank(dbName) || StringUtil.isBlank(viewName)
                || CollectionUtil.isEmpty(viewColumns)) {
            return null;
        }
        String definition;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT VIEW_DEFINITION FROM INFORMATION_SCHEMA.VIEWS "
                        + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?")) {
            statement.setString(1, dbName);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                definition = resultSet.getString(1);
            }
        }
        if (StringUtil.isBlank(definition)) {
            return null;
        }
        String[] source = ShellDoltHelper.viewSourceTable(connection, dbName, viewName, definition);
        if (source == null || StringUtil.isBlank(source[0]) || StringUtil.isBlank(source[1])) {
            return null;
        }
        String sourceDb = source[0];
        String sourceTable = source[1];
        // 记录页写入仍使用当前库名，跨库简单视图保守保持只读，避免写错目标
        if (!StringUtil.equalsIgnoreCase(sourceDb, dbName)) {
            return null;
        }
        List<String> primaryKeys = ShellDoltHelper.tablePrimaryKeys(connection, sourceDb, sourceTable);
        // 记录编辑页按单列主键定位，复合主键/无主键视图保持只读
        if (primaryKeys.size() != 1) {
            return null;
        }
        List<DoltColumn> sourceColumns = this.selectColumns(
                new DBColumnSelectParam(sourceDb, null, sourceTable));
        List<String> rawExpressions = ShellViewDefinitionUtil.selectExpressions(definition);
        List<String> expressions = new ArrayList<>();
        for (String expression : rawExpressions) {
            if (ShellViewDefinitionUtil.isWildcardProjection(expression)) {
                // SELECT * / alias.* 是合法的简单投影，展开为基表字段顺序后参与映射
                for (DoltColumn sourceColumn : sourceColumns) {
                    expressions.add(sourceColumn.getName());
                }
            } else {
                expressions.add(expression);
            }
        }
        if (expressions.size() != viewColumns.size()) {
            return null;
        }
        Map<String, String> mappings = new LinkedHashMap<>();
        Map<String, String> virtualColumns = new LinkedHashMap<>();
        Pattern aliasPattern = Pattern.compile(
                "(?is)^(.*?)\\s+AS\\s+(`(?:[^`]|``)+`|[^\\s]+)\\s*$");
        for (int index = 0; index < expressions.size(); index++) {
            String expression = expressions.get(index).trim();
            String sourceExpression = expression;
            String outputName = null;
            Matcher aliasMatcher = aliasPattern.matcher(expression);
            if (aliasMatcher.matches()) {
                sourceExpression = aliasMatcher.group(1).trim();
                outputName = lastIdentifier(aliasMatcher.group(2));
            }
            String sourceColumnName = simpleColumnName(sourceExpression);
            DoltColumn sourceColumn = findColumn(sourceColumns, sourceColumnName);
            if (sourceColumn != null) {
                String viewColumnName = StringUtil.blankToDefault(outputName, sourceColumn.getName());
                DoltColumn viewColumn = findColumn(viewColumns, viewColumnName);
                if (viewColumn == null || containsKeyIgnoreCase(mappings, viewColumn.getName())
                        || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                    return null;
                }
                if (sourceColumn.isGenerated()) {
                    // 基表生成列在视图中仍不可写，按虚拟只读列处理
                    virtualColumns.put(viewColumn.getName(),
                            StringUtil.blankToDefault(sourceColumn.getGeneratedExpression(), sourceExpression));
                } else if (containsValueIgnoreCase(mappings, sourceColumn.getName())) {
                    return null;
                } else {
                    mappings.put(viewColumn.getName(), sourceColumn.getName());
                }
            } else {
                // 表达式列保留展示，但不参与写回
                String viewColumnName = StringUtil.blankToDefault(outputName,
                        index < viewColumns.size() ? viewColumns.get(index).getName() : null);
                DoltColumn viewColumn = findColumn(viewColumns, viewColumnName);
                if (viewColumn == null || containsKeyIgnoreCase(mappings, viewColumn.getName())
                        || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                    return null;
                }
                virtualColumns.put(viewColumn.getName(), sourceExpression);
            }
        }
        if (mappings.size() + virtualColumns.size() != viewColumns.size()) {
            return null;
        }
        boolean mappedPrimaryKey = primaryKeys.stream()
                .allMatch(primaryKey -> containsValueIgnoreCase(mappings, primaryKey));
        if (!mappedPrimaryKey) {
            return null;
        }
        return new DoltViewUpdateMapping(sourceTable, mappings, virtualColumns);
    }

    /**
     * 判断字段名映射中是否包含指定键（忽略大小写）。
     *
     * @param values 映射
     * @param key    键
     * @return 是否包含
     */
    private static boolean containsKeyIgnoreCase(Map<String, String> values, String key) {
        return values.keySet().stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, key));
    }

    /**
     * 判断字段名映射中是否包含指定值（忽略大小写）。
     *
     * @param values 映射
     * @param value  值
     * @return 是否包含
     */
    private static boolean containsValueIgnoreCase(Map<String, String> values, String value) {
        return values.values().stream().anyMatch(item -> StringUtil.equalsIgnoreCase(item, value));
    }

    /**
     * 在字段列表中按名称查找字段。
     *
     * @param columns 字段列表
     * @param name    字段名
     * @return 字段
     */
    private static DoltColumn findColumn(List<? extends DBColumn> columns, String name) {
        if (columns == null || StringUtil.isBlank(name)) {
            return null;
        }
        return (DoltColumn) columns.stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), name))
                .findFirst().orElse(null);
    }

    /**
     * 解析简单字段引用，仅接受 `col`、`t`.`col`、`db`.`t`.`col` 形式。
     *
     * @param expression 表达式
     * @return 字段名；非简单字段返回 null
     */
    private static String simpleColumnName(String expression) {
        if (StringUtil.isBlank(expression)) {
            return null;
        }
        Matcher matcher = Pattern.compile(
                "^(?:`(?:``|[^`])++`|[A-Za-z0-9_$]+)"
                        + "(?:\\s*\\.\\s*(?:`(?:``|[^`])++`|[A-Za-z0-9_$]+))*+$")
                .matcher(expression.trim());
        return matcher.matches() ? lastIdentifier(matcher.group()) : null;
    }

    /**
     * 获取标识符路径的最后一段并去掉反引号。
     *
     * @param value 标识符
     * @return 结果
     */
    private static String lastIdentifier(String value) {
        int start = 0;
        boolean quoted = false;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current == '`') {
                if (quoted && index + 1 < value.length() && value.charAt(index + 1) == '`') {
                    index++;
                } else {
                    quoted = !quoted;
                }
            } else if (current == '.' && !quoted) {
                start = index + 1;
            }
        }
        return unquoteIdentifier(value.substring(start).trim());
    }

    @Override
    public List<DoltColumn> viewColumns(DBColumnSelectParam param) {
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
        //            Map<String, DoltColumn> columns = new HashMap<>();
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
        //                DoltColumn column = new DoltColumn();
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
        //            DBColumns<DoltColumn> dbColumns = ShellDoltHelper.parseColumns(resultSet1);
        //            IOUtil.close(resultSet1);
        //            IOUtil.close(statement1);
        //
        //            // 初始化状态
        //            for (DoltColumn value : columns.values()) {
        //                DoltColumn dbColumn = dbColumns.column(value.getName());
        //                if (dbColumn != null) {
        //                    value.setNullable(dbColumn.isNullable());
        //                    value.setAutoIncrement(dbColumn.isAutoIncrement());
        //                }
        //                value.initStatus();
        //            }
        //            // 返回排序后的数据
        //            return CollectionUtil.sort(columns.values(), Comparator.comparingInt(DoltColumn::getPosition));
        //        } catch (Exception ex) {
        //            ex.printStackTrace();
        //            throw new ShellException(ex);
        //        }
        // Dolt 的库与模式同义，统一折算成库名再查字段
        List<DoltColumn> columns = this.selectColumns(new DBColumnSelectParam(dbName, null, viewName));
        this.initViewGeneratedColumns(dbName, viewName, columns);
        // 视图列本身没有主键标记，可更新视图补回基表主键，记录页才能精确定位
        try {
            ShellDoltHelper.initViewPrimaryKey(this.connection(dbName, null), dbName, viewName, columns);
        } catch (Exception ex) {
            JulLog.debug("Init dolt view primary key failed: {}", ex.getMessage());
        }
        return columns;
    }

    @Override
    public List<DoltRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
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
            List<DoltRecord> records = new ArrayList<>();
            boolean updatable = ShellDoltHelper.isViewUpdatable(connection, dbName, viewName);
            DBColumns<DoltColumn> recordColumns = CollectionUtil.isEmpty(columns)
                    ? new DBColumns<>(this.viewColumns(new DBColumnSelectParam(dbName, null, viewName)))
                    : DBColumns.of(columns);
            List<Object[]> rows = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                DBUtil.printMetaData(resultSet);
                while (resultSet.next()) {
                    Object[] row = new Object[recordColumns.size()];
                    int index = 0;
                    for (DoltColumn column : recordColumns) {
                        row[index++] = resultSet.getObject(column.getName());
                    }
                    rows.add(row);
                }
            }
            for (Object[] row : rows) {
                DoltRecord record = new DoltRecord(recordColumns, !updatable);
                int index = 0;
                for (DoltColumn column : recordColumns) {
                    Object data = row[index++];
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellDoltHelper.getGeometryString(connection, data);
                    }
                    data = ShellDoltDataUtil.valueStandardization(column, data);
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
            String sql = DBViewCreateSqlGenerator.generateSqlSingle(param, DoltViewCreateSqlGenerator.class);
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
            String sql = DBViewAlertSqlGenerator.generateSqlSingle(param, DoltViewAlertSqlGenerator.class);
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
     * 初始化视图生成列。Dolt 视图自身不保留基表的生成列标记。
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @param columns  视图字段列表
     */
    private void initViewGeneratedColumns(String dbName, String viewName, List<DoltColumn> columns) {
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
                    DoltColumn column = columns.stream()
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
     * 从视图定义提取基表并识别生成列，兼容不提供 VIEW_TABLE_USAGE 的 Dolt 版本。
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @param columns  视图字段列表
     */
    private void initViewGeneratedColumnsFromDefinition(String dbName, String viewName,
                                                        List<DoltColumn> columns) {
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
                            DoltColumn column = columns.stream()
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
                if (ShellDoltUtil.checkViewType(resultSet, dbName)) {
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
    public List<DoltColumn> selectColumns(DBColumnSelectParam param) {
        try {
            String dbName = param.getDbName();
            String tableName = param.getTableName();
            DBColumns<DoltColumn> columns = new DBColumns<>();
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
                // Dolt 的 SHOW FULL COLUMNS 会在 Type 后追加 COLLATE 子句（如 varchar(32) COLLATE utf8mb4_0900_ai_ci），
                // 排序规则由 COLLATION 列单独返回，解析类型前需剥离该后缀。
                if (type != null) {
                    type = type.replaceFirst("(?i)\\s+COLLATE\\s+\\S+\\s*$", "");
                }
                String field = resultSet.getString("Field");
                Object def = resultSet.getObject("Default");
                String extra = resultSet.getString("Extra");
                String nullable = resultSet.getString("Null");
                String comment = resultSet.getString("Comment");
                String collation = resultSet.getString("COLLATION");

                DoltColumn column = new DoltColumn();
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
                DoltColumn column = columns.column(generationResult.getString("COLUMN_NAME"));
                if (column != null && column.isGenerated()) {
                    String expression = generationResult.getString("GENERATION_EXPRESSION");
                    if (StringUtil.isNotBlank(expression)) {
                        column.setGeneratedExpression(
                                ShellDoltHelper.unescapeGenerationExpression(expression));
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
    public List<DoltCheck> selectChecks(DBCheckSelectParam param) {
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
            List<DoltCheck> checks = new ArrayList<>();
            while (resultSet.next()) {
                DoltCheck check = new DoltCheck();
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
    //    public List<DoltCheck> selectChecks(String dbName, String tableName) {
    //        return this.selectChecks(dbName, null, tableName);
    //    }

    @Override
    public List<DoltForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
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
            Map<String, DoltForeignKey> foreignKeyMap = new HashMap<>();
            while (resultSet.next()) {
                String fkName = resultSet.getString("FK_NAME");
                String fkColumnName = resultSet.getString("FKCOLUMN_NAME");
                String pkColumnName = resultSet.getString("PKCOLUMN_NAME");
                DoltForeignKey foreignKey = foreignKeyMap.get(fkName);
                if (foreignKey == null) {
                    String pkTableName = resultSet.getString("PKTABLE_NAME");
                    String pkTableCat = resultSet.getString("PKTABLE_CAT");
                    String updateRule = resultSet.getString("UPDATE_RULE");
                    String deleteRule = resultSet.getString("DELETE_RULE");
                    foreignKey = new DoltForeignKey();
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
    //    public List<DoltIndex> selectIndexes(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        try {
    //            Connection connection = this.connection(database, schema);
    //            Statement statement = connection.createStatement();
    //            String sql = "SHOW INDEX FROM " + DBUtil.wrap(dbName, tableName, this.getDialect());
    //            this.printSql(sql);
    //            ResultSet resultSet = statement.executeQuery(sql);
    //            // 打印元数据
    //            DBUtil.printMetaData(resultSet);
    //            Map<String, DoltIndex> indexMap = new HashMap<>();
    //            while (resultSet.next()) {
    //                String keyName = resultSet.getString("Key_name");
    //                // 主键类型的跳过
    //                if ("Primary".equalsIgnoreCase(keyName)) {
    //                    continue;
    //                }
    //                DoltIndex tableIndex = indexMap.get(keyName);
    //                String columnName = resultSet.getString("Column_name");
    //                if (tableIndex == null) {
    //                    int noneUnique = resultSet.getInt("Non_unique");
    //                    int seqInIndex = resultSet.getInt("Seq_in_index");
    //                    String indexType = resultSet.getString("Index_type");
    //                    String indexComment = resultSet.getString("Index_comment");
    //                    tableIndex = new DoltIndex();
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
    //    public List<DoltIndex> selectIndexes(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        return this.selectIndexes(this.indexesParam(dbName));
    //    }

    @Override
    public List<DoltIndex> selectIndexes(DBIndexSelectParam param) {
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
            Map<String, DoltIndex> indexMap = new HashMap<>();
            while (resultSet.next()) {
                String tableName = resultSet.getString("Table_name");
                String keyName = resultSet.getString("Key_name");
                String columnName = resultSet.getString("Column_name");
                String mapKey = tableName + "." + keyName;
                DoltIndex index = indexMap.get(mapKey);
                if (index == null) {
                    index = new DoltIndex();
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
            List<DoltIndex> indexes = this.selectIndexes(new DBIndexSelectParam(dbName, dbName, indexName));
            if (CollectionUtil.isEmpty(indexes)) {
                return null;
            }
            DoltIndex index = indexes.getFirst();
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
    //    public DBObjects<DoltTrigger> selectTriggers(String database, String schema, String tableName) {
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
    //    public List<DoltTrigger> selectTriggers(String dbName) {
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
    //            List<DoltTrigger> list = new ArrayList<>();
    //            while (resultSet.next()) {
    //                DoltTrigger trigger = new DoltTrigger();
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
    public DBObjects<DoltTrigger> selectTriggers(DBTriggerSelectParam param) {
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
            ResultSet resultSet;
            try {
                resultSet = statement.executeQuery();
            } catch (SQLException ex) {
                IOUtil.close(statement);
                // Dolt 删除表偶发未清理 dolt_schemas 中旧触发器，INFORMATION_SCHEMA.TRIGGERS / SHOW TRIGGERS 会因孤儿触发器整体报 1146；
                // 此时改读 Dolt 原生 dolt_schemas，并按现存表过滤孤儿触发器，避免打开其他表设计页被无关残留拖垮。
                if (this.isOrphanTriggerMetadataError(ex)) {
                    JulLog.warn("Dolt trigger metadata contains orphan triggers, falling back to dolt_schemas", ex);
                    try {
                        return this.selectTriggersFromDoltSchemas(param, connection);
                    } catch (Exception fallbackEx) {
                        ex.addSuppressed(fallbackEx);
                        throw ex;
                    }
                }
                throw ex;
            }
            DBObjects<DoltTrigger> list = new DBObjects<>();
            while (resultSet.next()) {
                DoltTrigger trigger = new DoltTrigger();
                String name = resultSet.getString("TRIGGER_NAME");
                String timing = resultSet.getString("ACTION_TIMING");
                String eventTable = resultSet.getString("EVENT_OBJECT_TABLE");
                String manipulation = resultSet.getString("EVENT_MANIPULATION");
                String actionStatement = resultSet.getString("ACTION_STATEMENT");
                // 触发器在库级别命名，后续查询定义、删除都要靠这个库名，缺了会报 No database selected
                trigger.setDbName(dbName);
                trigger.setName(name);
                trigger.setTableName(eventTable);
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

    //    /**
    //     * 判断索引是否存在
    //     *
    //     * @param database  库名称
    //     * @param schema    模式名称
    //     * @param indexName 索引名称
    //     * @return 是否存在
    //     */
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
    /**
     * 是否 Dolt 触发器元数据中孤儿触发器导致的 1146 错误
     *
     * @param ex 异常
     * @return 是否
     */
    private boolean isOrphanTriggerMetadataError(SQLException ex) {
        SQLException current = ex;
        while (current != null) {
            String message = current.getMessage();
            if (current.getErrorCode() == 1146
                    || (message != null && (message.contains("table not found") || message.contains("error in trigger")))) {
                return true;
            }
            current = current.getNextException();
        }
        return false;
    }

    /**
     * 从 Dolt 原生 dolt_schemas 读取触发器，并过滤掉宿主表已不存在的孤儿触发器
     *
     * @param param      查询参数
     * @param connection 数据库连接
     * @return 触发器列表
     * @throws Exception 异常
     */
    private DBObjects<DoltTrigger> selectTriggersFromDoltSchemas(DBTriggerSelectParam param, Connection connection) throws Exception {
        String dbName = param.getDbName();
        String tableName = param.getTableName();
        String triggerName = param.getTriggerName();
        Set<String> existingTables = new HashSet<>();
        String tableSql = "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ?";
        this.printSql(tableSql);
        try (PreparedStatement statement = connection.prepareStatement(tableSql)) {
            statement.setString(1, dbName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String name = resultSet.getString(1);
                    if (name != null) {
                        existingTables.add(name.toLowerCase(Locale.ROOT));
                    }
                }
            }
        }
        String sql = "SELECT `name`, `fragment` FROM " + DBUtil.wrap(dbName, this.getDialect())
                + ".`dolt_schemas` WHERE `type` = 'trigger'";
        this.printSql(sql);
        DBObjects<DoltTrigger> list = new DBObjects<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            while (resultSet.next()) {
                String name = resultSet.getString("name");
                String fragment = resultSet.getString("fragment");
                DoltTrigger trigger = parseTriggerFragment(name, fragment);
                if (trigger == null) {
                    continue;
                }
                String eventTable = trigger.getTableName();
                if (!existingTables.contains(eventTable.toLowerCase(Locale.ROOT))) {
                    continue;
                }
                if (StringUtil.isNotBlank(tableName) && !tableName.equalsIgnoreCase(eventTable)) {
                    continue;
                }
                if (StringUtil.isNotBlank(triggerName) && !triggerName.equalsIgnoreCase(name)) {
                    continue;
                }
                trigger.setDbName(dbName);
                if (param.isFull()) {
                    trigger.setCreateDefinition(this.showCreateTrigger(this.trigger(dbName, null, name)));
                }
                list.add(trigger);
            }
        }
        return list;
    }

    /**
     * 从 dolt_schemas.fragment 的 CREATE TRIGGER 语句解析触发器
     *
     * @param name     触发器名称
     * @param fragment DDL 片段
     * @return 触发器，无法解析时返回 null
     */
    static DoltTrigger parseTriggerFragment(String name, String fragment) {
        if (StringUtil.isBlank(name) || StringUtil.isBlank(fragment)) {
            return null;
        }
        Pattern pattern = Pattern.compile("(?is)^\\s*CREATE\\s+(?:OR\\s+REPLACE\\s+)?(?:DEFINER\\s*=\\s*\\S+\\s+)?TRIGGER\\s+"
                + "(`(?:[^`]|``)+`|\\S+)\\s+(BEFORE|AFTER)\\s+(INSERT|UPDATE|DELETE)\\s+ON\\s+"
                + "(`(?:[^`]|``)+`|\\S+)\\s+FOR\\s+EACH\\s+ROW\\s*(.*)$");
        Matcher matcher = pattern.matcher(fragment);
        if (!matcher.find()) {
            return null;
        }
        DoltTrigger trigger = new DoltTrigger();
        trigger.setName(name);
        trigger.setTableName(unquoteIdentifier(matcher.group(4)));
        trigger.setPolicy(matcher.group(2), matcher.group(3));
        trigger.setDefinition(matcher.group(5).trim());
        return trigger;
    }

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

    // ===== 例程（函数/过程） =====

    @Override
    public DoltFunction selectFunction(DBFunctionSelectParam entry) {
        String dbName = entry.getDbName();
        String functionName = entry.getFunctionName();
        try {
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
            DoltFunction function = new DoltFunction();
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
                    @SuppressWarnings("unchecked")
                    List<DoltRoutineParam> params =
                            (List<DoltRoutineParam>) this.listFunctionParam(new DBRoutineParamSelectParam(dbName, null, functionName, "FUNCTION"));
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
    public List<DoltFunction> selectFunctions(DBFunctionSelectParam entry) {
        String dbName = entry.getDbName();
        String functionName = entry.getFunctionName();
        try {
            List<DoltFunction> list = new ArrayList<>();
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
                DoltFunction function = new DoltFunction();
                String name = resultSet.getString("ROUTINE_NAME");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                String isDeterministic = resultSet.getString("IS_DETERMINISTIC");
                if (entry.isFull()) {
                    @SuppressWarnings("unchecked")
                    List<DoltRoutineParam> params =
                            (List<DoltRoutineParam>) this.listFunctionParam(new DBRoutineParamSelectParam(dbName, null, name, "FUNCTION"));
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
    public DoltProcedure selectProcedure(DBProcedureSelectParam param) {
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
            DoltProcedure procedure = new DoltProcedure();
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
                    @SuppressWarnings("unchecked")
                    List<DoltRoutineParam> params =
                            (List<DoltRoutineParam>) this.listProcedureParam(new DBRoutineParamSelectParam(dbName, null, procedureName, "PROCEDURE"));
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
    public List<DoltProcedure> selectProcedures(DBProcedureSelectParam param) {
        try {
            String dbName = param.getDbName();
            String procedureName = param.getProcedureName();
            List<DoltProcedure> list = new ArrayList<>();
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
                DoltProcedure procedure = new DoltProcedure();
                String name = resultSet.getString("ROUTINE_NAME");
                String securityType = resultSet.getString("SECURITY_TYPE");
                String definition = resultSet.getString("ROUTINE_DEFINITION");
                String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
                String isDeterministic = resultSet.getString("IS_DETERMINISTIC");
                if (param.isFull()) {
                    @SuppressWarnings("unchecked")
                    List<DoltRoutineParam> params =
                            (List<DoltRoutineParam>) this.listProcedureParam(new DBRoutineParamSelectParam(dbName, null, name, "PROCEDURE"));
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
    public List<DoltRoutineParam> listRoutineParam(DBRoutineParamSelectParam entry) throws Exception {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String routineName = entry.getRoutineName();
        String routineType = entry.getRoutineType();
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
            List<DoltRoutineParam> params = new ArrayList<>();
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, routineType);
            statement.setString(2, dbName);
            statement.setString(3, routineName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                DoltRoutineParam param = new DoltRoutineParam();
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
            JulLog.error("Exception caught", ex);
        }
        return Collections.emptyList();
    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 删除函数
    //     *
    //     * @param dbName   数据库名称
    //     * @param function 函数
    //     */
    // public DoltFunction selectFunction(String dbName, String functionName) {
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
    //         DoltFunction function = new DoltFunction();
    //         function.setDbName(dbName);
    //         function.setName(functionName);
    //         // 遍历结果集
    //         while (resultSet.next()) {
    //             String securityType = resultSet.getString("SECURITY_TYPE");
    //             String definition = resultSet.getString("ROUTINE_DEFINITION");
    //             String sqlDataAccess = resultSet.getString("SQL_DATA_ACCESS");
    //             List<DoltRoutineParam> params = ShellDoltHelper.listFunctionParam(this.connection(), dbName, functionName);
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
            String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, DoltFunctionCreateSqlGenerator.class);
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
            String sql = DBProcedureCreateSqlGenerator.generateSqlSingle(param, DoltProcedureCreateSqlGenerator.class);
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
            List<String> list = DBFunctionAlertSqlGenerator.generateSql(param, DoltFunctionAlertSqlGenerator.class);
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
            List<String> list = DBProcedureAlertSqlGenerator.generateSql(param, DoltProcedureAlertSqlGenerator.class);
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
            DoltFunction doltFunction = new DoltFunction();
            doltFunction.setDbName(dbName);
            doltFunction.setName(oldFunctionName);
            this.dropFunction(doltFunction);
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
            DoltProcedure doltProcedure = new DoltProcedure();
            doltProcedure.setDbName(dbName);
            doltProcedure.setName(oldProcedureName);
            this.dropProcedure(doltProcedure);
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
            sql = this.renameCreateRoutine(sql, "FUNCTION", newFunctionName);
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
            sql = this.renameCreateRoutine(sql, "PROCEDURE", newProcedureName);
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

    /**
     * 将 SHOW CREATE FUNCTION/PROCEDURE 结果中的例程声明名替换为新名称。
     *
     * <p>Dolt 返回的 DDL 声明不加反引号且可能不带库名（如 {@code CREATE FUNCTION fn_add(...)}），
     * 不能沿用 MySQL 只替换反引号名称的方式，否则克隆时仍以原名执行。</p>
     *
     * @param sql 原始 DDL
     * @param routineType 例程类型（FUNCTION/PROCEDURE）
     * @param newName 新例程名称
     * @return 替换声明名后的 DDL
     */
    private String renameCreateRoutine(String sql, String routineType, String newName) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        Pattern pattern = Pattern.compile("(?is)(\\b" + routineType + "\\s+)"
                + "((?:(?:`(?:``|[^`])+`|[A-Za-z0-9_$]+)\\s*\\.\\s*)?)"
                + "(`(?:``|[^`])+`|[A-Za-z0-9_$]+)(\\s*\\()");
        Matcher matcher = pattern.matcher(sql);
        if (!matcher.find()) {
            return sql;
        }
        String wrappedNewName = DBUtil.wrap(newName, this.getDialect());
        StringBuilder builder = new StringBuilder();
        matcher.appendReplacement(builder, Matcher.quoteReplacement(
                matcher.group(1) + matcher.group(2) + wrappedNewName + matcher.group(4)));
        matcher.appendTail(builder);
        return builder.toString();
    }

    @Override
    public void dropFunction(DBFunction function) throws Exception {
        String dbName = this.scopeOf(function.getDbName(), function.getSchema());
        try {
            String sql = "DROP FUNCTION IF EXISTS " + DBUtil.wrap(dbName, function.getName(), this.getDialect());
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
        //         if (ShellDoltUtil.checkFunctionType(resultSet, dbName)) {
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
    //    public DBQueryResults<ShellDoltExecuteResult> executeSql(String dbName, String sql) {
    //        return this.executeSql(dbName, null, sql);
    //    }

    //    /**
    //     * 执行SQL语句
    //     *
    //     * @param sql SQL语句
    //     * @return 执行结果
    //     */
    //    public DBQueryResults<ShellDoltExecuteResult> executeSql(String sql) {
    //        return this.executeSql(null, sql);
    //    }

    //    public int insertBatch(String dbName, List<String> sqlList) {
    //        return this.insertBatch(dbName, null, sqlList);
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
        //         if (ShellDoltUtil.checkProcedureType(resultSet, dbName)) {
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
    public DoltRecord selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey> param =
                (DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey>) p;
        try {

            String dbName = param.getDbName();
            String tableName = param.getTableName();
            Connection connection = this.connection(dbName, null);
            DoltRecordPrimaryKey primaryKey = (DoltRecordPrimaryKey) param.getPrimaryKey();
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
            DBColumns<DoltColumn> columns = ShellDoltHelper.parseColumns(resultSet);
            DoltRecord record = new DoltRecord(columns);
            while (resultSet.next()) {
                for (DoltColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellDoltHelper.getGeometryString(connection, data);
                    }
                    data = ShellDoltDataUtil.valueStandardization(column, data);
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
        DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey> param = (DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey>) p;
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
    public List<DoltRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey> param = (DBRecordSelectParam<DoltColumn, DoltRecordPrimaryKey>) p;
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
            List<DoltRecord> records = new ArrayList<>();
            List<DoltColumn> columns;
            if (param.getColumns() != null) {
                columns = param.getColumns();
            } else {
                columns = ShellDoltHelper.parseColumns(resultSet);
            }
            while (resultSet.next()) {
                DoltRecord record = new DoltRecord(columns, param.isReadonly());
                for (DoltColumn column : columns) {
                    Object data = resultSet.getObject(column.getName());
                    // 获取几何值
                    if (column.supportGeometry()) {
                        data = ShellDoltHelper.getGeometryString(connection, data);
                    }
                    data = ShellDoltDataUtil.valueStandardization(column, data);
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
            DoltRecordPrimaryKey primaryKey = (DoltRecordPrimaryKey) param.getPrimaryKey();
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
                DoltRecordPrimaryKey primaryKey = (DoltRecordPrimaryKey) param.getPrimaryKey();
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
                DoltRecordPrimaryKey primaryKey = (DoltRecordPrimaryKey) param.getPrimaryKey();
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
    public ShellDoltExecuteResult executeSingleSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        Connection connection = null;
        ShellDoltExecuteResult result = new ShellDoltExecuteResult();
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
    public DBQueryResults<ShellDoltExecuteResult> executeSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        DBQueryResults<ShellDoltExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean autoCommit = true;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, this.getDialect());
            List<String> list = parser.parseSql();
            if (StringUtil.isNotBlank(dbName)) {
                connection = this.connection(database, schema);
            } else {
                connection = this.connection();
            }
            autoCommit = connection.getAutoCommit();
            // 查询页按 psql 的自动提交语义逐条执行，避免关闭连接时回滚未提交的 DDL/DML；
            // 用户显式写 COMMIT/ROLLBACK 时仍由数据库按语句执行。
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            for (String execSql : list) {
                ShellDoltExecuteResult result = new ShellDoltExecuteResult();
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
    public DBQueryResults<ShellDoltExplainResult> explainSql(String database, String schema, String sql) {
        String dbName = this.scopeOf(database, schema);
        DBQueryResults<ShellDoltExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, this.getDialect());
            List<String> list = parser.parseSql();
            connection = this.connection(dbName, null);
            connection.setAutoCommit(false);
            Statement statement = connection.createStatement();
            for (String execSql : list) {
                ShellDoltExplainResult result = new ShellDoltExplainResult();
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
    //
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
        return new DoltEvent();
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

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        // Dolt 兼容 MySQL 8.0 语义，支持事件调度与 CHECK 约束（实测均生效）
        return feature == DBFeature.EVENT || feature == DBFeature.CHECK;
    }

    // ===== 事件（Dolt/MariaDB 专属实现） =====
    @Override
    public <T extends DBEvent> T selectEvent(DBEventSelectParam param) {
        try {
            List<T> events = this.selectDoltEvents(param.getDbName(), param.getSchema(),
                    param.getEventName(), param.isFull());
            return events.isEmpty() ? null : events.get(0);
        } catch (Exception ex) {
            throw new DBException(ex);
        }
    }

    @Override
    public <T extends DBEvent> List<T> selectEvents(DBEventSelectParam param) {
        try {
            List<T> list = this.selectDoltEvents(param.getDbName(), param.getSchema(),
                    null, param.isFull());
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new DBException(ex);
        }
    }

    /**
     * 查询 Dolt 事件列表。
     * <p>
     * Dolt 的 INFORMATION_SCHEMA.EVENTS 查询会在当前会话库解析所有库的事件体（跨库时引用未限定表报 1146），
     * 且仅对当前库实现 SHOW EVENTS / SHOW CREATE EVENT，因此改为先切库再使用 SHOW EVENTS。
     *
     * @param database  数据库名称
     * @param schema    模式名称
     * @param eventName 事件名称，为空表示不过滤
     * @param full      是否包含创建语句
     * @param <T>       事件类型
     * @return 事件列表
     * @throws Exception 查询异常
     */
    private <T extends DBEvent> List<T> selectDoltEvents(String database, String schema,
                                                        String eventName, boolean full) throws Exception {
        List<T> list = new ArrayList<>();
        String dbName = this.scopeOf(database, schema);
        if (StringUtil.isBlank(dbName)) {
            return list;
        }
        Connection connection = this.connection(database, schema);
        this.switchDatabase(connection, dbName);
        String sql = "SHOW EVENTS";
        this.printSql(sql);
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            DBUtil.printMetaData(resultSet);
            while (resultSet.next()) {
                String name = resultSet.getString("Name");
                if (StringUtil.isNotBlank(eventName) && !StringUtil.equalsIgnoreCase(eventName, name)) {
                    continue;
                }
                T event = this.newEventInstance();
                event.setDbName(dbName);
                event.setName(name);
                event.setType(resultSet.getString("Type"));
                event.setStarts(resultSet.getObject("Starts"));
                event.setEnds(resultSet.getObject("Ends"));
                event.setExecuteAt(resultSet.getObject("Execute At"));
                Object intervalValue = resultSet.getObject("Interval Value");
                if (intervalValue instanceof Number number) {
                    event.setIntervalValue(number.intValue());
                } else if (intervalValue != null) {
                    event.setIntervalValue(Integer.valueOf(intervalValue.toString()));
                }
                event.setIntervalField(resultSet.getString("Interval Field"));
                event.setEventStatus(resultSet.getString("Status"));
                event.setDefiner(resultSet.getString("Definer"));
                list.add(event);
            }
        }
        for (T event : list) {
            String createSql = null;
            try {
                createSql = this.showCreateEvent(event);
            } catch (Exception ex) {
                JulLog.debug("Read dolt event definition failed: {}", ex.getMessage());
            }
            if (StringUtil.isBlank(createSql)) {
                continue;
            }
            if (full) {
                event.setCreateDefinition(createSql);
            }
            event.setDefinition(this.eventDefinition(createSql));
            event.setComment(this.eventComment(createSql));
            event.setOnCompletion(StringUtil.containsIgnoreCase(createSql, "ON COMPLETION PRESERVE")
                    ? "PRESERVE" : "NOT PRESERVE");
        }
        return list;
    }

    /**
     * 从事件创建语句中提取 DO 之后的事件体。
     *
     * @param createSql 创建语句
     * @return 事件体
     */
    private String eventDefinition(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return "";
        }
        Matcher matcher = Pattern.compile("(?is)\\bDO\\b\\s+(.*)$").matcher(createSql);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    /**
     * 从事件创建语句中提取 COMMENT 内容。
     *
     * @param createSql 创建语句
     * @return 注释
     */
    private String eventComment(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return "";
        }
        Matcher matcher = Pattern.compile("(?is)\\bCOMMENT\\s+'((?:''|\\\\'|[^'])*)'").matcher(createSql);
        if (!matcher.find()) {
            return "";
        }
        return matcher.group(1).replace("''", "'").replace("\\'", "'");
    }

    /**
     * 切换连接的当前数据库。
     *
     * @param connection 数据库连接
     * @param dbName     数据库名称
     * @throws Exception 执行异常
     */
    private void switchDatabase(Connection connection, String dbName) throws Exception {
        if (connection == null || StringUtil.isBlank(dbName)) {
            return;
        }
        String sql = "USE " + DBUtil.wrap(dbName, this.getDialect());
        this.printSql(sql);
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    @Override
    public String showCreateEvent(DBEvent event) {
        if (event == null) {
            return null;
        }
        try {
            String dbName = StringUtil.blankToDefault(event.getDbName(), event.getSchema());
            Connection connection = this.connection(dbName, event.getSchema());
            this.switchDatabase(connection, dbName);
            String sql = "SHOW CREATE EVENT " + DBUtil.wrap(event.getName(), this.getDialect());
            this.printSql(sql);
            try (Statement statement = connection.createStatement();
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
            if (StringUtil.isBlank(dbName)) {
                return 0;
            }
            Connection connection = this.connection(database, schema);
            this.switchDatabase(connection, dbName);
            String sql = "SHOW EVENTS";
            this.printSql(sql);
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                DBUtil.printMetaData(resultSet);
                int size = 0;
                while (resultSet.next()) {
                    size++;
                }
                return size;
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
        this.executeSqlSimple(param.getDbName(), param.getSchema(), DBEventCreateSqlGenerator.generateSqlSingle(param, DoltEventCreateSqlGenerator.class));
    }

    @Override
    public void alertEvent(DBEventAlertParam<?> param) {
        this.executeSqlSimple(param.getDbName(), param.getSchema(), DBEventAlertSqlGenerator.generateSqlSingle(param, DoltEventAlertSqlGenerator.class));
    }

    @Override
    public void renameEvent(DBRenameParam param) {
        String database = param.getDbName();
        String schema = param.getSchema();
        String oldEventName = param.getName();
        String newEventName = param.getNewName();
        String dbName = this.scopeOf(database, schema);
        String sql = DoltEventAlertSqlGenerator.generateRenameSql(dbName, oldEventName, newEventName);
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
        String sql = DoltEventCreateSqlGenerator.generateCloneSql(createSql, dbName, eventName, newEventName);
        this.executeSqlSimple(database, schema, sql);
    }

    @Override
    public void dropEvent(DBEvent event) {
        String sql = DoltEventAlertSqlGenerator.generateDropSql(event);
        this.executeSqlSimple(event.getDbName(), event.getSchema(), sql);
    }
}
