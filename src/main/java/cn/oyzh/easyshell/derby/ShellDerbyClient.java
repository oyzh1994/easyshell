package cn.oyzh.easyshell.derby;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.DBException;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.derby.object.DerbyCheck;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyColumnDefinitionParser;
import cn.oyzh.easyshell.derby.object.DerbyDatabase;
import cn.oyzh.easyshell.derby.object.DerbyForeignKey;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.generator.routine.DerbyRoutineSqlGenerator;
import cn.oyzh.easyshell.derby.generator.sequence.DerbySequenceSqlGenerator;
import cn.oyzh.easyshell.derby.generator.table.DerbyTableAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.table.DerbyTableCreateSqlGenerator;
import cn.oyzh.easyshell.derby.generator.view.DerbyViewAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.view.DerbyViewCreateSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbyRecord;
import cn.oyzh.easyshell.derby.object.DerbyRecordPrimaryKey;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.easyshell.derby.object.DerbySchema;
import cn.oyzh.easyshell.derby.object.DerbySequence;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.derby.object.DerbyView;
import cn.oyzh.easyshell.derby.object.DerbyViewUpdateMapping;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.derby.ShellDerbyExecuteResult;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;
import cn.oyzh.easyshell.util.derby.ShellDerbyDataUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.sql.DBBaseSqlParser;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.util.DBUtil;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * Derby 数据库客户端。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDerbyClient implements ShellBaseClient, DBClient {

    // ===== 连接与属性 =====

    /**
     * ShellDerbyClient
     *
     * @param shellConnect 参数
     */
    public ShellDerbyClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public String scopeOf(String database, String schema) {
        return this.schemaName(database, schema);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.DERBY;
    }

    @Override
    public ShellDerbyConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellDerbyConnManager();
            this.connManager.setConfig(ShellDerbyHelper.connConfig(this.shellConnect));
        }
        return this.connManager;
    }

    @Override
    public Map<String, Object> getProperties() {
        if (this.properties == null) {
            this.properties = new HashMap<>();
        }
        return this.properties;
    }

    @Override
    public boolean isReadonly() {
        return this.shellConnect.isReadonly();
    }

    /**
     * 获取 Derby 连接配置。
     *
     * @return 连接配置
     */
    public ShellDerbyConnConfig derbyConfig() {
        return this.getConnManager().derbyConfig();
    }

    /**
     * 获取当前默认数据库名称。Derby 为单库：文件模式为文件名（不含 .mv.db 后缀），
     * 内存模式为库名，远程模式为 database 字段。
     *
     * @return 默认数据库名称
     */
    public String defaultDatabaseName() {
        ShellDerbyConnConfig config = this.derbyConfig();
        if (config.isTcpMode()) {
            return StringUtil.blankToDefault(config.getDatabase(), "derby");
        }
        if (config.isMemMode()) {
            return StringUtil.blankToDefault(config.getHost(), "memory");
        }
        Path file = config.resolveFilePath();
        Path fileName = file.getFileName();
        return fileName == null ? file.toString() : fileName.toString();
    }

    /**
     * 获取数据库名称。
     * <p>Derby 为单库，未显式指定时使用连接对应的默认库。</p>
     *
     * @param dbName 库名称，可为空
     * @return 库名称
     */
    public String databaseName(String dbName) {
        return StringUtil.blankToDefault(dbName, this.defaultDatabaseName());
    }

    @Override
    public synchronized void close() {
        try {
            IOUtil.close(this.connManager);
        } catch (Exception ex) {
            JulLog.warn("Derby client close error", ex);
        } finally {
            this.connManager = null;
            this.state.set(ShellConnState.CLOSED);
            ShellClientChecker.remove(this);
            this.removeStateListener(this.stateListener);
            this.stateListenerRegistered = false;
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.connManager.connection();
            return connection != null && !connection.isClosed() && connection.isValid(1);
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public synchronized void start(int timeout) throws Throwable {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        ShellDerbyColumnUtil.init();
        this.registerStateListener();
        this.state.set(ShellConnState.CONNECTING);
        try {
            this.getConnManager().setConnectTimeout(Math.max(1, timeout / 1000));
            Connection connection = this.connection();
            if (connection == null || !connection.isValid(Math.max(1, timeout / 1000))) {
                throw new ShellException("Derby connection is invalid");
            }
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            IOUtil.close(this.connManager);
            this.connManager = null;
            JulLog.warn("Derby client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<DerbyDatabase> selectDatabases() {
        return List.of(this.database(this.defaultDatabaseName()));
    }

    /**
     * 查询指定模式。
     *
     * @param name 模式名称
     * @return 模式；不存在时返回 null
     */
    public DerbySchema findSchema(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return this.<DerbySchema>selectSchemas(null).stream()
                .filter(schema -> StringUtil.equalsIgnoreCase(schema.getName(), name))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<DerbySchema> selectSchemas(String database) {
        String sql = """
                SELECT S.SCHEMANAME, S.AUTHORIZATIONID
                FROM SYS.SYSSCHEMAS S
                WHERE S.SCHEMANAME NOT IN ('SYS','SYSCAT','SYSFUN','SYSIBM','SYSPROC',
                                           'SYSSTAT','NULLID','SQLJ','SYSCS_DIAG','SYSCS_UTIL')
                ORDER BY CASE WHEN S.SCHEMANAME = 'APP' THEN 0 ELSE 1 END, S.SCHEMANAME
                """;
        List<DerbySchema> schemas = new ArrayList<>();
        try {
            Connection connection = this.connection(database);
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    DerbySchema schema = new DerbySchema();
                    schema.setName(resultSet.getString(1));
                    schema.setOwner(resultSet.getString(2));
                    schemas.add(schema);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return schemas;
    }

    // 旧实现：database() 只是 database(defaultDatabaseName()) 的便捷重载，已删除，调用方统一走契约方法 database(String)
//    /**
//     * 获取Derby数据库与连接信息。
//     *
//     * @return 数据库信息
//     */
//    public DerbyDatabase database() {
//        return this.database(this.defaultDatabaseName());
//    }

    // 旧实现：databases() 与契约入口 selectDatabases() 完全重复，已并入 selectDatabases()，原文注释保留待清理
//    /**
//     * 查询数据库列表。Derby 单库固定返回当前默认库。
//     *
//     * @return 数据库列表
//     */
//    public List<DerbyDatabase> databases() {
//        return List.of(this.database(this.defaultDatabaseName()));
//    }

    @Override
    public DerbyDatabase database(String dbName) {
        try {
            ShellDerbyConnConfig config = this.derbyConfig();
            DerbyDatabase database = new DerbyDatabase();
            database.setName(StringUtil.blankToDefault(dbName, this.defaultDatabaseName()));
            database.setVersion(this.selectVersion());
            database.setProduct(this.selectProduct());
            database.setUser(StringUtil.blankToDefault(config.getUser(), "APP"));
            database.setSchema(this.schema());
            database.setReadOnly(this.isReadonly() || config.isReadOnly());
            if (config.isFileMode()) {
                Path actual = config.actualFilePath();
                database.setFilePath(actual.toString());
                database.setFileSize(directorySize(actual));
            } else if (config.isMemMode()) {
                database.setFilePath("memory:" + config.getHost());
            } else {
                String host = config.getHost() + (config.getPort() != null ? ":" + config.getPort() : "");
                database.setFilePath("jdbc:derby://" + host + "/" + config.getDatabase());
            }
            try {
                database.setIsolationLevel(this.queryString(
                        "VALUES SYSCS_UTIL.SYSCS_GET_DATABASE_PROPERTY('derby.database.isolationLevel')"));
            } catch (Exception ignored) {
            }
            if (StringUtil.isBlank(database.getIsolationLevel())) {
                try {
                    database.setIsolationLevel(this.isolationLevelName(
                            this.connection().getTransactionIsolation()));
                } catch (Exception ignored) {
                    database.setIsolationLevel("READ COMMITTED");
                }
            }
            return database;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 获取当前默认模式名称。
     * <p>Derby 的对象归属模式层级，未指定模式时使用当前用户的模式；
     * 默认用户为 APP，因此默认模式为 APP。</p>
     *
     * @return 默认模式名称
     */
    public String schema() {
        ShellDerbyConnConfig config = this.derbyConfig();
        String user = config == null ? null : config.getUser();
        return StringUtil.blankToDefault(user, "APP").trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 获取目录总大小。
     *
     * @param directory 目录
     * @return 字节数
     */
    private static long directorySize(Path directory) {
        if (directory == null || !Files.exists(directory)) {
            return 0L;
        }
        if (Files.isRegularFile(directory)) {
            try {
                return Files.size(directory);
            } catch (Exception ex) {
                return 0L;
            }
        }
        try (var stream = Files.walk(directory)) {
            return stream.filter(Files::isRegularFile)
                    .mapToLong(path -> {
                        try {
                            return Files.size(path);
                        } catch (Exception ex) {
                            return 0L;
                        }
                    })
                    .sum();
        } catch (Exception ex) {
            return 0L;
        }
    }

    /**
     * 事务隔离级别名称。
     *
     * @param level JDBC 隔离级别
     * @return 名称
     */
    private String isolationLevelName(int level) {
        return switch (level) {
            case Connection.TRANSACTION_READ_UNCOMMITTED -> "READ UNCOMMITTED";
            case Connection.TRANSACTION_READ_COMMITTED -> "READ COMMITTED";
            case Connection.TRANSACTION_REPEATABLE_READ -> "REPEATABLE READ";
            case Connection.TRANSACTION_SERIALIZABLE -> "SERIALIZABLE";
            default -> "READ COMMITTED";
        };
    }

    /**
     * 解析对象归属的模式名称。
     * <p>模式优先；模式缺失时兼容旧调用把库名/模式名混在 dbName 中的写法，
     * 均缺省时回退默认模式 PUBLIC。库名本身（默认库、main）不视为模式。</p>
     *
     * @param dbName 库名称
     * @param schema 模式名称
     * @return 模式名称
     */
    public String schemaName(String dbName, String schema) {
        String value = StringUtil.blankToDefault(schema, "").trim();
        if (value.isEmpty()) {
            String fallback = StringUtil.blankToDefault(dbName, "").trim();
            if (!fallback.isEmpty()
                    && !"main".equalsIgnoreCase(fallback)
                    && !fallback.equalsIgnoreCase(this.defaultDatabaseName())) {
                value = fallback;
            }
        }
        return value.isEmpty() ? this.schema() : value;
    }

    /**
     * 解析对象归属的模式名称。
     * <p>兼容旧调用：入参可能是模式名，也可能是默认库名或 main，后两者均视为默认模式。</p>
     *
     * @param scope 作用域名称
     * @return 模式名称
     */
    public String schemaName(String scope) {
        String value = StringUtil.blankToDefault(scope, "").trim();
        if (value.isEmpty()
                || "main".equalsIgnoreCase(value)
                || value.equalsIgnoreCase(this.defaultDatabaseName())) {
            return this.schema();
        }
        return value;
    }

    @Override
    public DerbySchema schema(String dbName, String schema) {
        return this.<DerbySchema>selectSchemas(dbName).stream()
                .filter(s -> StringUtil.equalsIgnoreCase(s.getName(), schema))
                .findFirst()
                .orElse(null);
    }

    @Override
    public DBSchema newSchema() {
        return new DerbySchema();
    }

    @Override
    public boolean supportSchemaOwner() {
        return true;
    }

    @Override
    public boolean supportSchemaRename() {
        return true;
    }

    @Override
    public String schemaDefaultOwner() {
        return this.derbyConfig() == null ? null : this.derbyConfig().getUser();
    }

    @Override
    public boolean existSchema(String database, String schema) {
        return this.findSchema(schema) != null;
    }

    @Override
    public void createSchema(DBSchema schema) {
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            throw new IllegalArgumentException("Derby schema name is empty");
        }
        this.executeSqlSimple(null, this.schema(), "CREATE SCHEMA " + DerbyGeneratorUtil.quote(schema.getName().trim()));
    }

    // 旧实现：createSchema(String) 是契约入口的便捷重载（额外返回新对象），已降为私有辅助，调用方统一走 createSchema(DBSchema)
//    /**
//     * 创建模式。
//     *
//     * @param name 模式名称
//     * @return 新模式
//     */
//    public DerbySchema createSchema(String name) {
//        if (StringUtil.isBlank(name)) {
//            throw new IllegalArgumentException("Derby schema name is empty");
//        }
//        this.executeSqlSimple("CREATE SCHEMA " + DerbyGeneratorUtil.quote(name.trim()));
//        return this.findSchema(name.trim());
//    }

    /**
     * 重命名模式。
     *
     * @param originalName 原名称
     * @param targetName   新名称
     */
    public void renameSchema(String originalName, String targetName) {
        if (StringUtil.isBlank(originalName) || StringUtil.isBlank(targetName)) {
            throw new IllegalArgumentException("Derby schema name is empty");
        }
        if (StringUtil.equalsIgnoreCase(originalName, targetName)) {
            return;
        }
        // Derby 不支持 ALTER SCHEMA 重命名；对象无法跨模式迁移，因此明确拒绝而不是生成非法 SQL
        throw new ShellException("Derby does not support renaming schemas: " + originalName + " -> " + targetName);
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        if (schema == null) {
            return false;
        }
        String oldName = schema.originalName();
        String newName = schema.getName();
        if (StringUtil.isBlank(newName)) {
            return false;
        }
        if (StringUtil.isBlank(oldName) || StringUtil.equalsIgnoreCase(oldName, newName)) {
            return true;
        }
        this.renameSchema(oldName, newName);
        return true;
    }

    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("Derby does not support dropping databases via a database connection");
    }

    private final ShellConnect shellConnect;

    private ShellDerbyConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =

            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    private final Map<String, java.sql.Savepoint> savepoints = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 执行 Derby JDBC 保存点操作（Derby 不支持 SQL 层 SAVEPOINT 语法）。
     *
     * @param connection 连接
     * @param command    命令类型 SAVEPOINT/ROLLBACK_TO/RELEASE
     * @param sql        SQL 语句
     * @throws SQLException 异常
     */
    private void handleSavepoint(Connection connection, String command, String sql) throws SQLException {
        String name = ShellDerbyHelper.savepointName(sql);
        if (name == null) {
            throw new SQLException("Derby savepoint name is empty: " + sql);
        }
        String key = name.toUpperCase(Locale.ROOT);
        if ("SAVEPOINT".equals(command)) {
            this.savepoints.put(key, connection.setSavepoint(name));
        } else if ("ROLLBACK_TO".equals(command)) {
            java.sql.Savepoint savepoint = this.savepoints.get(key);
            if (savepoint == null) {
                throw new SQLException("Derby savepoint not found: " + name);
            }
            connection.rollback(savepoint);
        } else if ("RELEASE".equals(command)) {
            java.sql.Savepoint savepoint = this.savepoints.remove(key);
            if (savepoint != null) {
                connection.releaseSavepoint(savepoint);
            }
        }
    }

    @Override
    public boolean dropSchema(String dbName, String schema) {
        String name = this.schemaName(dbName, schema);
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Derby schema name is empty");
        }
        this.executeSqlSimple(null, this.schema(), "DROP SCHEMA " + DerbyGeneratorUtil.quote(name) + " RESTRICT");
        return true;
    }

    // 旧实现：dropSchema(String) 是契约入口的便捷重载，已并入 dropSchema(dbName, schema)，原文注释保留待清理
//    /**
//     * 删除模式及其对象。
//     *
//     * @param name 模式名称
//     */
//    public void dropSchema(String name) {
//        if (StringUtil.isBlank(name)) {
//            throw new IllegalArgumentException("Derby schema name is empty");
//        }
//        this.executeSqlSimple("DROP SCHEMA " + DerbyGeneratorUtil.quote(name) + " CASCADE");
//    }

    /**
     * 查询数据库名称列表。Derby 单库固定返回当前默认库。
     *
     * @return 数据库名称列表
     */
    public List<String> databaseNames() {
        return List.of(this.defaultDatabaseName());
    }

    // ===== 表 =====

    //    /**
    //     * 查询指定表。
    //     *
    //     * @param tableName 表名称
    //     * @return 表定义
    //     */
    //    public DerbyTable selectTable(String tableName) {
    //        DBTableSelectParam param = new DBTableSelectParam(null, null);
    //        param.setFull(true);
    //        param.setTableName(tableName);
    //        return this.selectTable(param);
    //    }

    //    /**
    //     * 查询指定表(简要信息)
    //     *
    //     * @param database  库名称
    //     * @param schema    模式名称
    //     * @param tableName 表名称
    //     * @return 表定义
    //     */
    //    public DerbyTable selectTableSimple(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(null, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        param.setTableName(tableName);
    //        return this.selectTable(param);
    //    }

    @Override
    public DerbyTable selectTable(DBTableSelectParam entry) {
        DBTableSelectParam selectParam = new DBTableSelectParam(entry.getDbName(), entry.getSchema());
        selectParam.setTableName(entry.getTableName());
        selectParam.setFull(entry.isFull());
        List<DerbyTable> tables = this.selectTables(selectParam);
        DerbyTable table = tables.stream()
                .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), entry.getTableName()))
                .findFirst()
                .orElse(null);
        return table;
    }

    //    /**
    //     * 查询表列表(简要信息)
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @return 表列表
    //     */
    //    public List<DerbyTable> selectTablesSimple(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectTables(param);
    //    }

    @Override
    public List<DerbyTable> selectTables(DBTableSelectParam entry) {
        String schema = this.schemaName(entry.getDbName(), entry.getSchema());
        String sql = """
                SELECT T.TABLENAME
                FROM SYS.SYSTABLES T
                JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND T.TABLETYPE = 'T'
                ORDER BY T.TABLENAME
                """;
        List<DerbyTable> tables = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String tableName = resultSet.getString(1);
                        if (StringUtil.isNotBlank(entry.getTableName())
                                && !StringUtil.equalsIgnoreCase(tableName, entry.getTableName())) {
                            continue;
                        }
                        DerbyTable table = new DerbyTable();
                        table.setSchema(schema);
                        table.setName(tableName);
                        tables.add(table);
                    }
                }
            }
            return tables;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void createTable(DBTableCreateParam<?> p) {
        DBTableCreateParam<DerbyTable> param = (DBTableCreateParam<DerbyTable>) p;
        DerbyTable table = param.getTable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        if (StringUtil.isBlank(table.getSchema())) {
            table.setSchema(schema);
        }
        List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, DerbyTableCreateSqlGenerator.class);
        for (String sql : sqlList) {
            this.executeSqlSimple(null, this.schema(), sql);
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        DerbyTable target = (DerbyTable) param.getTable();
        String schema = this.schemaName(target.getDbName(), target.getSchema());
        String originalName = target.originalName();
        // 无原始名称视为新建
        if (StringUtil.isBlank(originalName)) {
            DBTableCreateParam<DBTable> createParam = new DBTableCreateParam<>(target);
            createParam.setTable(target);
            createParam.setColumns(param.getColumns());
            createParam.setChecks(param.getChecks());
            createParam.setForeignKeys(param.getForeignKeys());
            this.createTable(createParam);
            return;
        }
        DerbyTable source = this.selectTable(this.tableParam(null, schema, originalName));
        if (source == null) {
            throw new IllegalArgumentException("Derby table does not exist: " + originalName);
        }
        // 生成器以源表对象承载原状、以参数承载目标状，此处按该契约组装。
        // 选项面板的「表级约束」也要随保存落库：先把库中现存约束写入原始快照，
        // 再写入界面目标值，生成器据此产出 DROP/ADD CONSTRAINT。
        String originalConstraints = this.tableConstraints(
                schema, originalName, target.getConstraints());
        source.originalData().put("constraints", StringUtil.blankToDefault(originalConstraints, null));
        source.setConstraints(target.getConstraints());
        DBTableAlertParam<DerbyTable> alertParam = new DBTableAlertParam<>(source);
        alertParam.setTable(source);
        alertParam.setTableName(target.getName());
        alertParam.getTable().setComment(target.getComment());
        alertParam.setColumns(param.getColumns());
        // 未提供的元数据按库中现状补全，索引与触发器不参与 ALTER
        alertParam.setChecks(param.getChecks() == null
                ? DBChecks.of(this.loadTableChecks(schema, originalName, param.getColumns())) : param.getChecks());
        alertParam.setForeignKeys(param.getForeignKeys() == null
                ? DBForeignKeys.of(this.selectForeignKeys(new DBForeignKeySelectParam(null, schema, originalName))) : param.getForeignKeys());
        alertParam.setIndexes(param.getIndexes() == null
                ? DBIndexs.of(this.selectIndexes(this.indexesParam(null, schema, originalName))) : param.getIndexes());
        alertParam.setTriggers(param.getTriggers() == null
                ? DBTriggers.of(this.selectTriggers(DBTriggerSelectParam.of(null, schema, originalName))) : param.getTriggers());
        Map<String, DerbyView> savedViews = this.loadReferencedViews(schema, originalName);
        for (DerbyView view : savedViews.values()) {
            this.executeSqlSimple(null, this.schema(), "DROP VIEW "
                    + DerbyGeneratorUtil.qualified(schema, view.getName()));
        }
        boolean renamedTable = !StringUtil.equalsIgnoreCase(originalName, target.getName());
        List<InboundForeignKey> inboundForeignKeys = renamedTable
                ? this.loadInboundForeignKeys(schema, originalName) : List.of();
        try {
            String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam, DerbyTableAlertSqlGenerator.class);
            StringBuilder script = new StringBuilder();
            // 入站外键（其他表引用当前表）会阻止 RENAME TABLE，先删后按新表名重建
            for (InboundForeignKey inbound : inboundForeignKeys) {
                script.append("ALTER TABLE ").append(DerbyGeneratorUtil.qualified(inbound.schema(), inbound.table()))
                        .append(" DROP CONSTRAINT ").append(DerbyGeneratorUtil.quote(inbound.constraintName()))
                        .append(";\n");
            }
            if (StringUtil.isNotBlank(sql)) {
                script.append(sql);
                if (!sql.trim().endsWith(";")) {
                    script.append(';');
                }
                script.append('\n');
            }
            for (InboundForeignKey inbound : inboundForeignKeys) {
                String table = StringUtil.equalsIgnoreCase(inbound.table(), originalName)
                        ? target.getName() : inbound.table();
                String constraintSql = DerbyGeneratorUtil.replaceTableReference(
                        inbound.constraintSql(), originalName, target.getName());
                script.append("ALTER TABLE ").append(DerbyGeneratorUtil.qualified(inbound.schema(), table))
                        .append(" ADD ").append(constraintSql).append(";\n");
            }
            if (script.length() > 0) {
                this.executeSqlSimple(null, this.schema(), script.toString());
            }
        } catch (Exception ex) {
            this.restoreViews(schema, savedViews, originalName, target.getName(), new ArrayList<DBColumn>(param.getColumns()));
            throw new ShellException(ex);
        }
        this.restoreViews(schema, savedViews, originalName, target.getName(), new ArrayList<DBColumn>(param.getColumns()));
    }

    /**
     * 读取表级检查约束，排除已回填到字段模型的自动命名单列检查。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @param columns   字段集合
     * @return 表级检查约束列表
     */
    private List<DerbyCheck> loadTableChecks(String schema, String tableName, List<? extends DBColumn> columns) {
        List<DerbyCheck> checks = this.selectChecks(new DBCheckSelectParam(null, schema, tableName));
        if (CollectionUtil.isEmpty(checks) || CollectionUtil.isEmpty(columns)) {
            return checks;
        }
        Set<String> columnCheckNames = new HashSet<>();
        for (DBColumn column : columns) {
            if (column instanceof DerbyColumn derbyColumn && StringUtil.isNotBlank(derbyColumn.getCheckName())) {
                columnCheckNames.add(derbyColumn.getCheckName().toUpperCase(Locale.ROOT));
            }
        }
        if (columnCheckNames.isEmpty()) {
            return checks;
        }
        return checks.stream()
                .filter(check -> check == null || StringUtil.isBlank(check.getName())
                        || !columnCheckNames.contains(check.getName().toUpperCase(Locale.ROOT)))
                .toList();
    }

    /**
     * 加载引用指定表的入站外键（其他表或本表自引用）。
     *
     * @param schema    被引用表所在模式
     * @param tableName 被引用表名称
     * @return 入站外键列表
     */
    private List<InboundForeignKey> loadInboundForeignKeys(String schema, String tableName) {
        List<InboundForeignKey> result = new ArrayList<>();
        List<DerbySchema> schemas;
        try {
            schemas = this.selectSchemas(null);
        } catch (Exception ex) {
            schemas = List.of();
        }
        for (DerbySchema item : schemas) {
            String childSchema = item.getName();
            List<DerbyTable> tables;
            try {
                tables = this.selectTables(this.tableParam(null, childSchema, null));
            } catch (Exception ex) {
                continue;
            }
            for (DerbyTable child : tables) {
                List<DerbyForeignKey> foreignKeys;
                try {
                    foreignKeys = this.selectForeignKeys(new DBForeignKeySelectParam(
                            null, childSchema, child.getName()));
                } catch (Exception ex) {
                    continue;
                }
                for (DerbyForeignKey foreignKey : foreignKeys) {
                    String referencedSchema = StringUtil.blankToDefault(
                            foreignKey.explicitReferencedSchema(), childSchema);
                    if (StringUtil.equalsIgnoreCase(foreignKey.getReferencedTable(), tableName)
                            && StringUtil.equalsIgnoreCase(referencedSchema, schema)
                            && StringUtil.isNotBlank(foreignKey.getName())) {
                        result.add(new InboundForeignKey(childSchema, child.getName(),
                                foreignKey.getName(), ((DerbyForeignKey) foreignKey).toConstraintSql()));
                    }
                }
            }
        }
        return result;
    }

    /**
     * 入站外键快照。
     *
     * @param schema          子表所在模式
     * @param table           子表名称
     * @param constraintName  约束名称
     * @param constraintSql   约束定义
     */
    private record InboundForeignKey(String schema, String table, String constraintName, String constraintSql) {
    }

    /**
     * 读取库中现存的选项面板表级约束，拼成原始约束文本快照。
     *
     * <p>选项面板在设计页加载时来自 {@link DerbyColumnDefinitionParser#baseTableConstraints(String)}，
     * 其中包含 UNIQUE 等具名约束；原始快照必须与之一致，否则未改动的 UNIQUE 会被判为新增，
     * 生成器重复 ADD 触发 "Constraint already exists"（Derby 为约束自动命名如 CONSTRAINT_35）。</p>
     */
    private String tableConstraints(String schema, String tableName, String targetConstraints) {
        if (StringUtil.isBlank(targetConstraints)) {
            return null;
        }
        String createSql = this.showCreate(schema, tableName);
        if (StringUtil.isBlank(createSql)) {
            return null;
        }
        List<String> original = new ArrayList<>();
        // 设计页选项面板的加载源即 baseTableConstraints，原始快照必须同源，
        // 才能保证「未改动的 UNIQUE 约束」在快照与目标中逐字一致，不产生 DROP/ADD。
        String base = DerbyColumnDefinitionParser.baseTableConstraints(createSql);
        if (StringUtil.isNotBlank(base)) {
            original.add(base.trim());
        }
        // 兼容「CHECK 约束直接写在选项面板」的场景：只回填目标文本里出现的 CHECK，
        // 避免把检查页签或列级 CHECK 当成表级约束重复 DROP。
        String upperTarget = targetConstraints.toUpperCase(Locale.ROOT);
        List<DerbyCheck> checks = DerbyColumnDefinitionParser.checks(createSql);
        if (checks != null && !checks.isEmpty()) {
            original.addAll(checks.stream()
                    .filter(check -> check != null && StringUtil.isNotBlank(check.getName())
                            && StringUtil.isNotBlank(check.getClause())
                            && upperTarget.contains(check.getName().toUpperCase(Locale.ROOT)))
                    .map(check -> "CONSTRAINT " + check.getName() + " CHECK (" + check.getClause() + ")")
                    .toList());
        }
        return original.isEmpty() ? null : String.join(",\n", original);
    }

    /**
     * 加载引用指定表的视图。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 视图名称与视图
     */
    private Map<String, DerbyView> loadReferencedViews(String schema, String tableName) {
        Map<String, DerbyView> result = new LinkedHashMap<>();
        for (DerbyView view : this.<DerbyView>selectViews(null, schema)) {
            if (view != null && StringUtil.isNotBlank(view.getDefinition())
                    && DerbyGeneratorUtil.referencesTable(view.getDefinition(), tableName)) {
                result.put(view.getName(), view);
            }
        }
        return result;
    }

    /**
     * 恢复依赖视图。列改名与表改名都会反映到视图定义中。
     *
     * @param schema        模式名称
     * @param savedViews    视图集合
     * @param oldTableName  原表名称
     * @param newTableName  新表名称
     * @param targetColumns 目标字段集合
     */
    private void restoreViews(String schema, Map<String, DerbyView> savedViews,
                              String oldTableName, String newTableName,
                              List<? extends DBColumn> targetColumns) {
        if (savedViews.isEmpty()) {
            return;
        }
        Set<String> existing = this.<DerbyView>selectViewsSimple(null, schema).stream()
                .map(DerbyView::getName)
                .collect(Collectors.toSet());
        Map<String, String> columnRenames = new LinkedHashMap<>();
        if (targetColumns != null) {
            for (DBColumn column : targetColumns) {
                String original = StringUtil.blankToDefault(column.originalName(), column.getName());
                if (StringUtil.isNotBlank(original)
                        && !StringUtil.equals(original, column.getName())) {
                    columnRenames.put(original, column.getName());
                }
            }
        }
        List<DerbyView> pending = savedViews.entrySet().stream()
                .filter(entry -> !existing.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        for (DerbyView view : pending) {
            String definition = DerbyGeneratorUtil.replaceColumnReferences(
                    view.getDefinition(), columnRenames);
            view.setDefinition(DerbyGeneratorUtil.replaceTableReference(
                    definition, oldTableName, newTableName));
        }
        List<DerbyView> failed = pending;
        while (!failed.isEmpty()) {
            List<DerbyView> retry = new ArrayList<>();
            Exception firstError = null;
            for (DerbyView view : failed) {
                try {
                    this.executeSqlSimple(null, this.schema(), DerbyViewCreateSqlGenerator.createView(
                            schema, view.getName(), view.getDefinition()));
                } catch (Exception ex) {
                    retry.add(view);
                    if (firstError == null) {
                        firstError = ex;
                    }
                }
            }
            if (retry.size() == failed.size()) {
                if (firstError != null) {
                    throw new ShellException(firstError);
                }
                return;
            }
            failed = retry;
        }
    }

    //    /**
    //     * 重命名表。Derby 的 ALTER TABLE RENAME TO 会自动维护索引等依赖。
    //     *
    //     * @param oldName 原表名
    //     * @param newName 新表名
    //     */
    //    public void renameTable(String oldName, String newName) {
    //        this.renameTable(null, this.schema(), oldName, newName);
    //    }

    @Override
    public void renameTable(DBRenameParam entry) {
        String schema = this.schemaName(entry.getDbName(), entry.getSchema());
        String oldName = entry.getName();
        String newName = entry.getNewName();
        oldName = this.requireExistingObject(schema, oldName, "table");
        this.requireAvailableName(schema, newName, oldName);
        if (StringUtil.equalsIgnoreCase(oldName, newName)) {
            return;
        }
        // Derby 的 RENAME TABLE 在表存在约束（包括自引用外键）时会直接拒绝，无法通过 SQL 语法完成；
        // 按业务语义重建：先创建新表并复制数据、约束、索引，再删除旧表并迁移依赖对象。
        String createSql = this.showCreate(schema, oldName);
        List<DerbyColumn> tableColumns = this.selectColumns(new DBColumnSelectParam(null, schema, oldName));
        Map<String, Long> identityNextValues = this.identityNextValues(schema, oldName, tableColumns);
        List<DerbyTrigger> triggers = this.selectTriggers(DBTriggerSelectParam.of(null, schema, oldName));
        Map<String, DerbyView> savedViews = this.loadDependentViews(schema, oldName);
        String sourceTableName = oldName;
        List<InboundForeignKey> inboundForeignKeys = this.loadInboundForeignKeys(schema, sourceTableName).stream()
                .filter(item -> !(StringUtil.equalsIgnoreCase(item.schema(), schema)
                        && StringUtil.equalsIgnoreCase(item.table(), sourceTableName)))
                .toList();
        List<DerbyIndex> indexes = this.selectIndexes(this.indexesParam(null, schema, oldName));

        StringBuilder createScript = new StringBuilder(this.tableCopyScript(
                schema, oldName, newName, createSql, tableColumns, true, true));
        for (Map.Entry<String, Long> identity : identityNextValues.entrySet()) {
            createScript.append("ALTER TABLE ").append(DerbyGeneratorUtil.qualified(schema, newName))
                    .append(" ALTER COLUMN ").append(DerbyGeneratorUtil.quote(identity.getKey()))
                    .append(" RESTART WITH ").append(identity.getValue()).append(";\n");
        }
        List<TempIndex> tempIndexes = new ArrayList<>();
        if (indexes != null) {
            for (DerbyIndex index : indexes) {
                if (index == null || index.isInvalid()) {
                    continue;
                }
                String tempName = index.getName() + DBUtil.genCloneName();
                String tempSql = DerbyGeneratorUtil.replaceCreateObjectName(index.getDefinition(), tempName);
                tempSql = DerbyGeneratorUtil.replaceTableReference(tempSql, oldName, newName, true);
                tempSql = DerbyGeneratorUtil.qualifyCreateIndex(tempSql, schema);
                createScript.append(tempSql).append(";\n");
                tempIndexes.add(new TempIndex(tempName, index.getName(), tempSql, index.getDefinition()));
            }
        }

        // 第一阶段：只创建新表并复制数据，失败则清理新表，旧表保持不变。
        try {
            this.executeSqlSimple(null, this.schema(), createScript.toString());
        } catch (Exception ex) {
            this.dropTableQuietly(schema, newName);
            throw new ShellException(ex);
        }

        List<DerbyView> droppedViews = new ArrayList<>();
        List<InboundForeignKey> droppedForeignKeys = new ArrayList<>();
        try {
            // 视图与入站外键会阻塞 DROP TABLE，需先临时移除。
            this.dropDependentViews(schema, savedViews.values(), droppedViews);
            for (InboundForeignKey inbound : inboundForeignKeys) {
                this.executeSqlSimple(null, this.schema(),
                        "ALTER TABLE " + DerbyGeneratorUtil.qualified(inbound.schema(), inbound.table())
                                + " DROP CONSTRAINT " + DerbyGeneratorUtil.quote(inbound.constraintName()));
                droppedForeignKeys.add(inbound);
            }
            this.executeSqlSimple(null, this.schema(),
                    "DROP TABLE " + DerbyGeneratorUtil.qualified(schema, oldName));
        } catch (Exception ex) {
            // 旧表仍存在：恢复已移除的依赖并清理新表。
            for (InboundForeignKey inbound : droppedForeignKeys) {
                try {
                    this.executeSqlSimple(null, this.schema(),
                            "ALTER TABLE " + DerbyGeneratorUtil.qualified(inbound.schema(), inbound.table())
                                    + " ADD " + inbound.constraintSql());
                } catch (Exception restoreEx) {
                    JulLog.warn("Restore derby foreign key failed: {}", restoreEx.getMessage());
                }
            }
            if (!droppedViews.isEmpty()) {
                try {
                    this.createViewsWithRetry(schema, droppedViews);
                } catch (Exception restoreEx) {
                    JulLog.warn("Restore derby views failed: {}", restoreEx.getMessage());
                }
            }
            this.dropTableQuietly(schema, newName);
            throw new ShellException(ex);
        }

        // 第二阶段：旧表已删除，把依赖对象切换到新表，并恢复原始索引名。
        try {
            for (InboundForeignKey inbound : inboundForeignKeys) {
                String constraintSql = DerbyGeneratorUtil.replaceTableReference(
                        inbound.constraintSql(), oldName, newName, true);
                this.executeSqlSimple(null, this.schema(),
                        "ALTER TABLE " + DerbyGeneratorUtil.qualified(inbound.schema(), inbound.table())
                                + " ADD " + constraintSql);
            }
            for (TempIndex index : tempIndexes) {
                String originalSql = DerbyGeneratorUtil.replaceTableReference(
                        index.originalDefinition(), oldName, newName, true);
                originalSql = DerbyGeneratorUtil.qualifyCreateIndex(originalSql, schema);
                // Derby 会把同表同列索引静默合并到先创建的索引，必须先删临时索引再建原名索引
                this.executeSqlSimple(null, this.schema(),
                        "DROP INDEX " + DerbyGeneratorUtil.qualified(schema, index.tempName()));
                try {
                    this.executeSqlSimple(null, this.schema(), originalSql);
                } catch (Exception ex) {
                    try {
                        this.executeSqlSimple(null, this.schema(), index.tempDefinition());
                    } catch (Exception restoreEx) {
                        JulLog.warn("Restore derby temp index failed: {}", restoreEx.getMessage());
                    }
                    throw ex;
                }
            }
            for (DerbyTrigger trigger : triggers) {
                if (trigger == null || trigger.isInvalid()) {
                    continue;
                }
                String triggerSql = trigger.toCreateSql(newName);
                triggerSql = DerbyGeneratorUtil.replaceTableReference(triggerSql, oldName, newName, true);
                this.executeSqlSimple(null, this.schema(), triggerSql);
            }
            if (!savedViews.isEmpty()) {
                for (DerbyView view : savedViews.values()) {
                    view.setDefinition(DerbyGeneratorUtil.replaceTableReference(
                            view.getDefinition(), oldName, newName, true));
                }
                this.createViewsWithRetry(schema, savedViews.values());
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 临时索引记录。
     *
     * @param tempName           临时索引名
     * @param originalName       原索引名
     * @param originalDefinition 原索引定义
     */

    private record TempIndex(String tempName, String originalName,
                             String tempDefinition, String originalDefinition) {
    }

    /**
     * 构造复制表的建表与数据复制 SQL。
     *
     * @param schema            模式名称
     * @param sourceName        源表名称
     * @param targetName        目标表名称
     * @param createSql         源表建表 SQL
     * @param tableColumns      源表字段
     * @param includeRecords    是否复制数据
     * @param remapSelfReference 是否把自引用外键改指向目标表
     * @return SQL 脚本
     */
    private String tableCopyScript(String schema, String sourceName, String targetName, String createSql,
                                   List<DerbyColumn> tableColumns, boolean includeRecords,
                                   boolean remapSelfReference) {
        List<String> constraints = new ArrayList<>();
        String baseConstraints = DerbyColumnDefinitionParser.baseTableConstraints(createSql);
        if (StringUtil.isNotBlank(baseConstraints)) {
            // 单列唯一约束已由字段内联 UNIQUE 输出，不能再重复拼表级 UNIQUE (col)
            baseConstraints = DerbyColumnDefinitionParser.withoutConstraintNames(baseConstraints);
            baseConstraints = DerbyColumnDefinitionParser.withoutColumnUniqueConstraints(baseConstraints, tableColumns);
            if (StringUtil.isNotBlank(baseConstraints)) {
                constraints.add(baseConstraints);
            }
        }
        List<DerbyForeignKey> foreignKeys = DerbyColumnDefinitionParser.foreignKeys(createSql);
        if (foreignKeys != null) {
            for (DerbyForeignKey item : foreignKeys) {
                if (item == null || item.isInvalid()) {
                    continue;
                }
                String constraintSql = item.toConstraintSql();
                String refSchema = item.explicitReferencedSchema();
                if (remapSelfReference
                        && StringUtil.equalsIgnoreCase(item.getReferencedTable(), sourceName)
                        && (StringUtil.isBlank(refSchema) || StringUtil.equalsIgnoreCase(refSchema, schema))) {
                    constraintSql = DerbyGeneratorUtil.replaceTableReference(
                            constraintSql, sourceName, targetName, true);
                }
                constraints.add(DerbyColumnDefinitionParser.withoutConstraintName(constraintSql));
            }
        }
        // 已回填到字段的列级 CHECK 由字段定义内联输出，表级检查跳过它们避免重复
        List<DerbyCheck> checks = DerbyColumnDefinitionParser.checksExcludingColumns(createSql, tableColumns);
        if (checks != null) {
            for (DerbyCheck item : checks) {
                if (item == null || item.isInvalid()) {
                    continue;
                }
                constraints.add(DerbyColumnDefinitionParser.withoutConstraintName(item.toConstraintSql()));
            }
        }
        StringBuilder script = new StringBuilder(DerbyTableCreateSqlGenerator.createTable(
                schema, targetName, tableColumns, String.join(",\n", constraints))).append('\n');
        if (includeRecords) {
            List<String> columns = tableColumns.stream()
                    .filter(column -> !column.isGenerated())
                    .map(column -> DerbyGeneratorUtil.quote(column.getName()))
                    .toList();
            if (!columns.isEmpty()) {
                String columnSql = String.join(", ", columns);
                script.append("INSERT INTO ").append(DerbyGeneratorUtil.qualified(schema, targetName))
                        .append(" (").append(columnSql).append(") SELECT ")
                        .append(columnSql).append(" FROM ")
                        .append(DerbyGeneratorUtil.qualified(schema, sourceName)).append(";\n");
            }
        }
        return script.toString();
    }

    /**
     * 获取自增列重命名后的下一个可用值。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @param columns   字段集合
     * @return 字段名与下一个值
     */
    public Map<String, Long> identityNextValues(String schema, String tableName, List<DerbyColumn> columns) {
        Map<String, Long> result = new LinkedHashMap<>();
        if (columns == null) {
            return result;
        }
        for (DerbyColumn column : columns) {
            if (column == null || !column.isAutoIncrement()) {
                continue;
            }
            Long next = this.peekIdentity(schema, tableName);
            if (next == null) {
                Long start = column.getIdentityStart();
                Long max = this.maxColumnValue(schema, tableName, column.getName());
                if (max != null) {
                    long increment = column.getIdentityIncrement() == null ? 1L : column.getIdentityIncrement();
                    next = max + increment;
                } else {
                    next = start == null ? 1L : start;
                }
            }
            result.put(column.getName(), next);
        }
        return result;
    }

    /**
     * 读取自增列下一个待生成值。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 下一个值，读取失败返回 null
     */
    private Long peekIdentity(String schema, String tableName) {
        try (PreparedStatement statement = this.connection().prepareStatement(
                "VALUES SYSCS_UTIL.SYSCS_PEEK_AT_IDENTITY(?, ?)")) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    long value = resultSet.getLong(1);
                    return resultSet.wasNull() ? null : value;
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Peek derby identity failed: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 查询列最大值。
     *
     * @param schema     模式名称
     * @param tableName  表名称
     * @param columnName 列名称
     * @return 最大值，失败或空表返回 null
     */
    private Long maxColumnValue(String schema, String tableName, String columnName) {
        String sql = "SELECT MAX(" + DerbyGeneratorUtil.quote(columnName) + ") FROM "
                + DerbyGeneratorUtil.qualified(schema, tableName);
        try (Statement statement = this.connection().createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                long value = resultSet.getLong(1);
                return resultSet.wasNull() ? null : value;
            }
        } catch (Exception ex) {
            JulLog.debug("Query derby identity max failed: {}", ex.getMessage());
        }
        return null;
    }

    /**
     * 加载直接或间接依赖指定表的视图。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 视图名称与视图对象
     */
    private Map<String, DerbyView> loadDependentViews(String schema, String tableName) {
        Map<String, DerbyView> result = new LinkedHashMap<>();
        List<DerbyView> views = this.<DerbyView>selectViews(null, schema);
        if (views == null || views.isEmpty()) {
            return result;
        }
        for (DerbyView view : views) {
            if (view != null && StringUtil.isNotBlank(view.getDefinition())
                    && DerbyGeneratorUtil.referencesTable(view.getDefinition(), tableName)) {
                result.put(view.getName(), view);
            }
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            for (DerbyView view : views) {
                if (view == null || StringUtil.isBlank(view.getName())
                        || result.containsKey(view.getName())
                        || StringUtil.isBlank(view.getDefinition())) {
                    continue;
                }
                for (String name : result.keySet()) {
                    if (DerbyGeneratorUtil.referencesTable(view.getDefinition(), name)) {
                        result.put(view.getName(), view);
                        changed = true;
                        break;
                    }
                }
            }
        }
        return result;
    }

    /**
     * 按依赖顺序删除视图（被依赖视图先删，失败重试）。
     *
     * @param schema      模式名称
     * @param views       待删除视图
     * @param droppedViews 已删除视图记录
     */
    private void dropDependentViews(String schema, Collection<DerbyView> views, List<DerbyView> droppedViews) {
        if (views == null || views.isEmpty()) {
            return;
        }
        List<DerbyView> pending = new ArrayList<>(views);
        while (!pending.isEmpty()) {
            boolean progress = false;
            Exception firstError = null;
            for (DerbyView view : new ArrayList<>(pending)) {
                try {
                    String viewSchema = StringUtil.blankToDefault(view.getSchema(), schema);
                    this.executeSqlSimple(null, this.schema(),
                            "DROP VIEW " + DerbyGeneratorUtil.qualified(viewSchema, view.getName()));
                    droppedViews.add(view);
                    pending.remove(view);
                    progress = true;
                } catch (Exception ex) {
                    if (firstError == null) {
                        firstError = ex;
                    }
                }
            }
            if (!progress) {
                throw new ShellException(firstError);
            }
        }
    }

    /**
     * 重建视图，自动处理视图间依赖顺序。
     *
     * @param schema 模式名称
     * @param views  视图集合
     */
    private void createViewsWithRetry(String schema, Collection<DerbyView> views) {
        if (views == null || views.isEmpty()) {
            return;
        }
        List<DerbyView> pending = new ArrayList<>(views);
        while (!pending.isEmpty()) {
            boolean progress = false;
            Exception firstError = null;
            for (DerbyView view : new ArrayList<>(pending)) {
                try {
                    String viewSchema = StringUtil.blankToDefault(view.getSchema(), schema);
                    this.executeSqlSimple(null, this.schema(), DerbyViewCreateSqlGenerator.createView(
                            viewSchema, view.getName(), view.getDefinition()));
                    pending.remove(view);
                    progress = true;
                } catch (Exception ex) {
                    if (firstError == null) {
                        firstError = ex;
                    }
                }
            }
            if (!progress) {
                throw new ShellException(firstError);
            }
        }
    }

    /**
     * 静默删除新表，用于失败回滚。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     */
    private void dropTableQuietly(String schema, String tableName) {
        try {
            if (this.selectTable(this.tableParam(null, schema, tableName)) != null) {
                this.executeSqlSimple(null, this.schema(),
                        "DROP TABLE " + DerbyGeneratorUtil.qualified(schema, tableName));
            }
        } catch (Exception ex) {
            JulLog.warn("Drop derby table failed: {}", ex.getMessage());
        }
    }

    @Override
    public String cloneTable(DBCloneParam entry) {
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        boolean includeRecord = entry.isIncludeRecord();
        String tableName = entry.getName();
        String newTableName = entry.getNewName();
        schema = this.schemaName(dbName, schema);
        String sourceName = this.requireExistingObject(schema, tableName, "table");
        String targetName = newTableName;
        boolean includeRecords = includeRecord;
        if (StringUtil.isBlank(targetName)) {
            throw new IllegalArgumentException("Derby table name is empty");
        }
        if (this.selectTable(this.tableParam(null, schema, targetName)) != null || this.selectView(this.viewParam(null, schema, targetName)) != null) {
            throw new IllegalArgumentException("Derby object already exists: " + targetName);
        }
        String createSql = this.showCreate(schema, sourceName);
        List<DerbyColumn> tableColumns = this.selectColumns(new DBColumnSelectParam(null, schema, sourceName));
        StringBuilder script = new StringBuilder(this.tableCopyScript(
                schema, sourceName, targetName, createSql, tableColumns, includeRecords, false));
        for (DerbyIndex index : this.selectIndexes(this.indexesParam(null, schema, sourceName))) {
            if (index.isInvalid()) {
                continue;
            }
            String cloneName = index.getName() + DBUtil.genCloneName();
            String indexSql = DerbyGeneratorUtil.replaceCreateObjectName(index.getDefinition(), cloneName);
            indexSql = DerbyGeneratorUtil.replaceTableReference(indexSql, sourceName, targetName);
            // Derby 单连接，索引名与所属表都必须限定模式，否则会落到默认模式
            indexSql = DerbyGeneratorUtil.qualifyCreateIndex(indexSql, schema);
            script.append(indexSql).append(";\n");
        }
        this.executeSqlSimple(null, this.schema(), script.toString());
        return targetName;
    }

    //    @Override
    //    public void renameTable(String dbName, String oldName, String newName) {
    //        String schema = this.schemaName(dbName);
    //        oldName = this.requireExistingObject(schema, oldName, "table");
    //        this.requireAvailableName(schema, newName, oldName);
    //        this.executeSqlSimple("ALTER TABLE " + DerbyGeneratorUtil.qualified(schema, oldName)
    //                + " RENAME TO " + DerbyGeneratorUtil.quote(newName));
    //    }

    //    /**
    //     * 清空表数据。
    //     *
    //     * @param tableName 表名
    //     */
    //    public void clearTable(String tableName) {
    //        this.clearTable(null, this.schema(), tableName);
    //    }

    //    /**
    //     * 清空表数据。
    //     *
    //     * @param dbName    库名称
    //     * @param tableName 表名
    //     */
    //    public void clearTable(String dbName, String tableName) {
    //        String schema = this.schemaName(dbName);
    //        tableName = this.requireExistingObject(schema, tableName, "table");
    //        this.executeSqlSimple("DELETE FROM " + DerbyGeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void clearTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "DELETE FROM " + DerbyGeneratorUtil.qualified(schema, tableName));
    }

    //    /**
    //     * 清空表数据。
    //     *
    //     * @param tableName 表名
    //     */
    //    public void truncateTable(String tableName) {
    //        this.truncateTable(null, this.schema(), tableName);
    //    }

    //    /**
    //     * 清空表数据。
    //     *
    //     * @param dbName    库名称
    //     * @param tableName 表名
    //     */
    //    public void truncateTable(String dbName, String tableName) {
    //        String schema = this.schemaName(dbName);
    //        tableName = this.requireExistingObject(schema, tableName, "table");
    //        this.executeSqlSimple("TRUNCATE TABLE " + DerbyGeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void truncateTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "TRUNCATE TABLE " + DerbyGeneratorUtil.qualified(schema, tableName));
    }

    //    /**
    //     * 删除表。
    //     *
    //     * @param tableName 表名
    //     */
    //    public void dropTable(String tableName) {
    //        this.dropTable(null, this.schema(), tableName);
    //    }

    //    /**
    //     * 删除表。
    //     *
    //     * @param dbName    库名称
    //     * @param tableName 表名
    //     */
    //    public void dropTable(String dbName, String tableName) {
    //        String schema = this.schemaName(dbName);
    //        tableName = this.requireExistingObject(schema, tableName, "table");
    //        this.executeSqlSimple("DROP TABLE " + DerbyGeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void dropTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "DROP TABLE " + DerbyGeneratorUtil.qualified(schema, tableName));

    }

    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        DerbyTable full = this.selectTableSimple(this.tableParam(database, schema, tableName, false));
        if (full == null) {
            return null;
        }
        return this.buildTableCreateSql(this.schemaName(database, schema), full.getName());
    }

    @Override
    public int tableSize(String database, String schema) {
        String sql = "SELECT COUNT(*) FROM SYS.SYSTABLES T JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND T.TABLETYPE = 'T'";
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    // ===== 视图 =====

    //    /**
    //     * 查询指定视图。
    //     *
    //     * @param viewName 视图名称
    //     * @return 视图定义
    //     */
    //    public DerbyView selectView(String viewName) {
    //        DBViewSelectParam param = new DBViewSelectParam(null, null, viewName);
    //        param.setFull(true);
    //        return this.selectView(param);
    //    }

//    @Override
//    public DerbyView selectViewSimple(String database, String schema, String viewName) {
//        DBViewSelectParam param = new DBViewSelectParam(database, schema, viewName);
//        param.setFull(false);
//        return this.selectView(param);
//    }

    @Override
    public DerbyView selectView(DBViewSelectParam entry) {
        DBViewSelectParam selectParam = new DBViewSelectParam(entry.getDbName(), entry.getSchema(),
                entry.getViewName());
        selectParam.setViewName(entry.getViewName());
        selectParam.setFull(entry.isFull());
        List<DerbyView> views = this.selectViews(selectParam);
        return views.stream()
                .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), entry.getViewName()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 解析简单视图到基表的更新映射。
     *
     * @param dbName      库名称
     * @param schema      模式名称
     * @param viewName    视图名称
     * @param viewColumns 视图字段
     * @return 更新映射，复杂视图返回 null
     */
    public DerbyViewUpdateMapping viewUpdateMapping(String dbName, String schema, String viewName,
                                                 DBColumns<?> viewColumns) {
        try {
            schema = this.schemaName(dbName, schema);
            Connection connection = this.connection();
            return this.resolveViewUpdateMapping(connection, dbName, schema, viewName, viewColumns);
        } catch (Exception ex) {
            JulLog.debug("Resolve derby view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * applyViewUpdateMapping
     *
     * @param view 视图
     * @param mapping 参数
     */
    private void applyViewUpdateMapping(DerbyView view, DerbyViewUpdateMapping mapping) {
        view.setUpdateMapping(mapping);
        if (mapping != null) {
            mapping.applyTo(view.getColumns());
        }
    }

    /**
     * 加载视图字段。视图依赖的表不存在时仍保留视图定义，供设计器修正 SQL。
     *
     * @param view   视图
     * @param schema 模式名称
     */
    private void loadViewColumns(DerbyView view, String schema) {
        try {
            view.setColumns(this.selectColumns(
                    new DBColumnSelectParam(null, schema, view.getName())));
        } catch (Exception ex) {
            JulLog.warn("Load derby columns for view [{}] failed: {}", view.getName(), ex.getMessage());
        }
    }

    //    private static int findColumn(ResultSetMetaData metadata, String label) throws SQLException {
    //        for (int index = 1; index <= metadata.getColumnCount(); index++) {
    //            if (label.equalsIgnoreCase(metadata.getColumnLabel(index))) {
    //                return index;
    //            }
    //        }
    //        return -1;
    //    }

    //    /**
    //     * 加载指定模式中的索引。
    //     *
    //     * @param schema 模式名称
    //     * @return 索引列表
    //     */
    //    private List<DerbyIndex> loadIndexes(String schema) {
    //        List<DerbyIndex> indexes = new ArrayList<>();
    //        // INFORMATION_SCHEMA.INDEXES 无定义列，定义由 DatabaseMetaData 按需构建；
    //        // IS_GENERATED=TRUE 标记主键等自动生成的索引，直接在查询中排除
    //        String sql = "SELECT INDEX_NAME, TABLE_NAME, INDEX_TYPE_NAME FROM INFORMATION_SCHEMA.INDEXES"
    //                + " WHERE INDEX_SCHEMA = ? AND IS_GENERATED = FALSE ORDER BY INDEX_NAME";
    //        try (PreparedStatement statement = this.connection().prepareStatement(sql)) {
    //            statement.setString(1, schema);
    //            try (ResultSet resultSet = statement.executeQuery()) {
    //                while (resultSet.next()) {
    //                    String indexName = resultSet.getString("INDEX_NAME");
    //                    if (this.isAutoIndex(indexName)) {
    //                        continue;
    //                    }
    //                    DerbyIndex index = new DerbyIndex();
    //                    index.setName(indexName);
    //                    index.setTableName(resultSet.getString("TABLE_NAME"));
    //                    index.setDefinition(this.buildIndexDefinition(schema, indexName,
    //                            index.getTableName(), resultSet.getString("INDEX_TYPE_NAME")));
    //                    indexes.add(index);
    //                }
    //            }
    //        } catch (Exception ex) {
    //            JulLog.warn("Load derby indexes failed: {}", ex.getMessage());
    //        }
    //        return indexes;
    //    }

    /**
     * 是否主键等自动生成的索引。
     *
     * <p>Derby 主键索引名为 PRIMARY_KEY_x（x 为全局递增序号，与表名无关），
     * 作为 IS_GENERATED 过滤的兜底判断。</p>
     *
     * @param indexName 索引名称
     * @return 是否自动索引
     */
    private boolean isAutoIndex(String indexName) {
        if (indexName == null) {
            return false;
        }
        String prefix = "PRIMARY_KEY_";
        if (!indexName.startsWith(prefix) || indexName.length() <= prefix.length()) {
            return false;
        }
        for (int index = prefix.length(); index < indexName.length(); index++) {
            if (!Character.isDigit(indexName.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 加载指定模式中的触发器。
     *
     * @param schema 模式名称
     * @return 触发器列表
     */
    private List<DerbyTrigger> loadTriggers(String schema) {
        List<DerbyTrigger> triggers = new ArrayList<>();
        String sql = """
                SELECT
                    TR.TRIGGERNAME, TB.TABLENAME, TR.EVENT, TR.FIRINGTIME, TR.TYPE,
                    TR.REFERENCINGOLD, TR.REFERENCINGNEW, TR.OLDREFERENCINGNAME,
                    TR.NEWREFERENCINGNAME, TR.WHENCLAUSETEXT, TR.TRIGGERDEFINITION
                FROM
                    SYS.SYSTRIGGERS TR
                JOIN SYS.SYSTABLES TB ON TR.TABLEID = TB.TABLEID
                JOIN SYS.SYSSCHEMAS S ON TR.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?)
                ORDER BY TR.TRIGGERNAME
                """;
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String triggerName = resultSet.getString(1);
                        String tableName = resultSet.getString(2);
                        String definition = this.buildTriggerDefinition(schema, triggerName, tableName,
                                resultSet.getString(4), resultSet.getString(3),
                                resultSet.getBoolean(6), resultSet.getBoolean(7),
                                resultSet.getString(8), resultSet.getString(9),
                                resultSet.getString(10), resultSet.getString(11));
                        if (StringUtil.isBlank(definition)) {
                            continue;
                        }
                        DerbyTrigger trigger = DerbyTrigger.of(triggerName, tableName, definition);
                        trigger.setSchema(schema);
                        triggers.add(trigger);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Load derby triggers failed: {}", ex.getMessage());
        }
        return triggers;
    }

    /**
     * 从 Derby SCRIPT 输出读取触发器完整定义，保留 AS 源码。
     *
     * @param connection 连接
     * @return 触发器名称与 DDL
     */
    private Map<String, String> scriptTriggerDefinitions(Connection connection) {
        Map<String, String> result = new HashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SCRIPT NODATA NOPASSWORDS NOSETTINGS")) {
            StringBuilder script = new StringBuilder();
            while (resultSet.next()) {
                script.append(resultSet.getString(1)).append('\n');
            }
            Pattern namePattern = Pattern.compile(
                    "(?is)^\\s*CREATE\\s+(?:FORCE\\s+)?TRIGGER\\s+"
                            + "(?:IF\\s+NOT\\s+EXISTS\\s+)?"
                            + "(?:(?<schema>\"[^\"]+\"|`[^`]+`|\\[[^]]+]|[^.\\s]+)\\s*\\.\\s*)?"
                            + "(?<name>\"[^\"]+\"|`[^`]+`|\\[[^]]+]|[^.\\s(]+)");
            for (String ddl : DBSqlParser.parseSql(script.toString(), DBDialect.DERBY)) {
                if (DerbyGeneratorUtil.keywordIndex(ddl, "TRIGGER", 0) < 0) {
                    continue;
                }
                Matcher matcher = namePattern.matcher(ddl);
                if (matcher.find()) {
                    // SCRIPT 输出为 "SCHEMA"."TRIGGER_NAME"，直接 unquote 整个限定名
                    // 会得到 SCHEMA"."TRIGGER_NAME，既匹配不到定义，也会让同名触发器跨模式串味。
                    String triggerSchema = matcher.group("schema");
                    String triggerName = DerbyGeneratorUtil.unquote(matcher.group("name"));
                    result.putIfAbsent(triggerName, ddl);
                    if (StringUtil.isNotBlank(triggerSchema)) {
                        result.put(DerbyGeneratorUtil.unquote(triggerSchema) + "." + triggerName, ddl);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load derby trigger script failed: {}", ex.getMessage());
        }
        return result;
    }

    /**
     * 根据元数据重建索引定义。
     *
     * @param indexName 索引名称
     * @param tableName 表名称
     * @param schema 参数
     * @param indexType 索引类型
     * @return 索引定义，不可用时返回null
     */
    private String buildIndexDefinition(String schema, String indexName,
                                        String tableName, String indexType) {
        try {
            Connection connection = this.connection();
            List<String> columns = new ArrayList<>();
            boolean unique = false;
            try (ResultSet resultSet = connection.getMetaData()
                    .getIndexInfo(null, schema, tableName, false, false)) {
                while (resultSet.next()) {
                    String name = resultSet.getString("INDEX_NAME");
                    if (!StringUtil.equalsIgnoreCase(name, indexName)) {
                        continue;
                    }
                    unique = !resultSet.getBoolean("NON_UNIQUE");
                    String column = resultSet.getString("COLUMN_NAME");
                    if (StringUtil.isNotBlank(column) && !columns.contains(column)) {
                        columns.add(column);
                    }
                }
            }
            if (columns.isEmpty()) {
                return null;
            }
            String type = StringUtil.blankToDefault(indexType, "").toUpperCase(Locale.ROOT);
            String typePrefix = type.contains("HASH") ? "HASH "
                    : type.contains("SPATIAL") ? "SPATIAL " : "";
            return "CREATE " + (unique && !typePrefix.equals("SPATIAL ")
                    ? "UNIQUE " : "") + typePrefix + "INDEX "
                    + DerbyGeneratorUtil.qualified(schema, indexName)
                    + " ON " + DerbyGeneratorUtil.qualified(schema, tableName) + " ("
                    + columns.stream().map(DerbyGeneratorUtil::quote).collect(Collectors.joining(", "))
                    + ");";
        } catch (Exception ex) {
            JulLog.debug("Build derby index definition failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 根据元数据重建触发器定义
     * <p>
     * Derby 连接是单连接（{@code DBConnectionScope.SINGLE}），会话模式不会随对象切换，
     * 未限定的 {@code CREATE TRIGGER} 会落到会话默认模式，因此名称与所属表都必须带上模式。
     *
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @param tableName   所属表
     * @param timing      BEFORE/AFTER
     * @param event       INSERT/UPDATE/DELETE
     * @param javaClass   Java类名
     * @return 触发器定义
     */
    private String buildTriggerDefinition(String schema, String triggerName, String tableName,
                                          String firingTime, String event, boolean refOld, boolean refNew,
                                          String oldName, String newName, String whenClause, String body) {
        if (StringUtil.isBlank(triggerName) || StringUtil.isBlank(body)) {
            return null;
        }
        StringBuilder builder = new StringBuilder("CREATE TRIGGER ")
                .append(DerbyGeneratorUtil.qualified(schema, triggerName));
        String timing = "B".equalsIgnoreCase(firingTime) ? "NO CASCADE BEFORE" : "AFTER";
        String eventName = switch (StringUtil.blankToDefault(event, "I").toUpperCase(Locale.ROOT)) {
            case "U" -> "UPDATE";
            case "D" -> "DELETE";
            default -> "INSERT";
        };
        builder.append(' ').append(timing).append(' ').append(eventName);
        if (StringUtil.isNotBlank(tableName)) {
            builder.append(" ON ").append(DerbyGeneratorUtil.qualified(schema, tableName));
        }
        if (refOld || refNew) {
            builder.append(" REFERENCING");
            if (refOld) {
                builder.append(" OLD AS ").append(StringUtil.blankToDefault(oldName, "OLDROW"));
            }
            if (refNew) {
                builder.append(" NEW AS ").append(StringUtil.blankToDefault(newName, "NEWROW"));
            }
        }
        builder.append(" FOR EACH ROW");
        if (StringUtil.isNotBlank(whenClause)) {
            String when = stripOuterParens(whenClause.trim());
            if (StringUtil.isNotBlank(when)) {
                builder.append(" WHEN (").append(when).append(')');
            }
        }
        return builder.append(' ').append(stripStatementTerminator(body)).toString();
    }

    /**
     * 占位方法，保证触发器默认按行触发。
     *
     * @return 类型标记
     */
    private static String resultTypePlaceholder() {
        return "R";
    }

    @Override
    public List<DerbyView> selectViews(DBViewSelectParam entry) {
        String schema = this.schemaName(entry.getDbName(), entry.getSchema());
        String sql = """
                SELECT T.TABLENAME
                FROM SYS.SYSTABLES T
                JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND T.TABLETYPE = 'V'
                ORDER BY T.TABLENAME
                """;
        List<DerbyView> views = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String viewName = resultSet.getString(1);
                        if (StringUtil.isNotBlank(entry.getViewName())
                                && !StringUtil.equalsIgnoreCase(viewName, entry.getViewName())) {
                            continue;
                        }
                        DerbyView view = new DerbyView();
                        view.setSchema(schema);
                        view.setName(viewName);
                        if (entry.isFull()) {
                            view.setDefinition(this.viewDefinition(schema, viewName));
                            this.loadViewColumns(view, schema);
                            this.applyViewUpdateMapping(view, this.resolveViewUpdateMapping(
                                    connection, entry.getDbName(), schema, viewName, view.columns()));
                        }
                        views.add(view);
                    }
                }
            }
            return views;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<DerbyColumn> viewColumns(DBColumnSelectParam param) {
        return this.selectColumns(param);
    }

    /**
     * 查询对象定义。Derby 2.x INFORMATION_SCHEMA 不提供对象 SQL 定义，
     * 表/视图按字段元数据重建 DDL，索引/触发器按元数据重建，均不可用时返回null。
     *
     * @param objectName 对象名称
     * @return SQL定义
     */
    public String showCreate(String objectName) {
        return this.showCreate(this.schema(), objectName);
    }

    /**
     * 查询指定模式中的对象定义。
     *
     * @param database   库名称
     * @param schema     模式名称
     * @param objectName 对象名称
     * @return SQL 定义
     */
    public String showCreate(String database, String schema, String objectName) {
        schema = this.schemaName(database, schema);
        objectName = this.canonicalObjectName(schema, objectName);
        DerbyTable table = this.selectTableSimple(this.tableParam(null, schema, objectName, false));
        if (table != null) {
            return this.buildTableCreateSql(schema, table.getName());
        }
        DerbyView view = this.selectViewSimple(this.viewParam(null, schema, objectName));
        if (view != null) {
            String definition = this.viewDefinition(schema, view.getName());
            return StringUtil.isBlank(definition)
                    ? null : DerbyViewCreateSqlGenerator.createView(schema, view.getName(), definition);
        }
        for (DerbyIndex index : this.selectIndexes(this.indexesParam(null, schema, null))) {
            if (StringUtil.equalsIgnoreCase(index.getName(), objectName)) {
                return index.getDefinition();
            }
        }
        for (DerbyTrigger trigger : this.loadTriggers(schema)) {
            if (StringUtil.equalsIgnoreCase(trigger.getName(), objectName)) {
                // definition 仅是触发动作主体，对象 DDL 必须是完整 CREATE TRIGGER
                String definition = trigger.getCreateDefinition();
                return StringUtil.isBlank(definition) ? trigger.getDefinition() : definition;
            }
        }
        return null;
    }

    /**
     * 单作用域入口，按方言归属到库或模式。
     * 查询指定模式中的对象定义。
     *
     * @param dbName     模式名称
     * @param objectName 对象名称
     * @return SQL 定义
     */
    public String showCreate(String dbName, String objectName) {
        return this.showCreate(null, dbName, objectName);
    }

    /**
     * 使用 Derby SCRIPT 读取表、字段和约束的真实定义。
     *
     * @param tableName 表名称
     * @param schema 参数
     * @return 合并后的 CREATE TABLE 定义，不可用时返回 null
     */
    private String scriptTableDefinition(String schema, String tableName) {
        // Derby 不提供 SCRIPT 语句，表定义统一由系统目录重建。
        return null;
    }

    /**
     * stripStatementTerminator
     *
     * @param sql SQL 语句
     * @return 结果
     */
    private static String stripStatementTerminator(String sql) {
        String value = sql.strip();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).stripTrailing();
        }
        return value;
    }

    /**
     * SCRIPT 生成的约束名可能带 schema 前缀，CREATE TABLE 内部约束名不能带前缀。
     *
     * @param constraint CONSTRAINT 定义
     * @return 去除约束名 schema 前缀后的定义
     */
    private static String stripConstraintSchema(String constraint) {
        String prefix = "CONSTRAINT ";
        if (!constraint.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return constraint;
        }
        int start = prefix.length();
        int end = start;
        char quote = 0;
        while (end < constraint.length()) {
            char value = constraint.charAt(end);
            if (quote == 0) {
                if (Character.isWhitespace(value)) {
                    break;
                }
                if (value == '"' || value == '`' || value == '[') {
                    quote = value == '[' ? ']' : value;
                }
            } else if (value == quote) {
                if (value != ']' && end + 1 < constraint.length()
                        && constraint.charAt(end + 1) == quote) {
                    end++;
                } else {
                    quote = 0;
                }
            }
            end++;
        }
        String qualifiedName = constraint.substring(start, end);
        String name = lastQualifiedIdentifier(qualifiedName);
        return prefix + name + constraint.substring(end);
    }

    /**
     * lastQualifiedIdentifier
     *
     * @param value 值
     * @return 结果
     */
    private static String lastQualifiedIdentifier(String value) {
        List<String> identifiers = new ArrayList<>();
        int start = 0;
        char quote = 0;
        for (int index = 0; index <= value.length(); index++) {
            char current = index < value.length() ? value.charAt(index) : '.';
            if (quote == 0) {
                if (current == '"' || current == '`' || current == '[') {
                    quote = current == '[' ? ']' : current;
                } else if (current == '.') {
                    identifiers.add(value.substring(start, index).trim());
                    start = index + 1;
                }
            } else if (current == quote) {
                if (current != ']' && index + 1 < value.length()
                        && value.charAt(index + 1) == quote) {
                    index++;
                } else {
                    quote = 0;
                }
            }
        }
        return identifiers.isEmpty()
                ? value : identifiers.getLast();
    }

    /**
     * 查询记录数量。
     *
     * @param objectName 对象名称
     * @return 数量
     */
    public long selectRowCount(String objectName) {
        String schema = this.schema();
        String name = objectName;
        // 兼容「模式.表」限定名，避免整体加引号后变成不存在的对象名
        if (StringUtil.isNotBlank(objectName)) {
            int index = objectName.indexOf('.');
            if (index > 0 && index < objectName.length() - 1) {
                schema = DerbyGeneratorUtil.unquote(objectName.substring(0, index).trim());
                name = DerbyGeneratorUtil.unquote(objectName.substring(index + 1).trim());
            }
        }
        String canonical = this.canonicalObjectName(schema, name);
        return this.queryLong(null, schema,
                "SELECT COUNT(*) FROM " + DerbyGeneratorUtil.qualified(schema, canonical));
    }

    //    /**
    //     * 查询记录数量。
    //     *
    //     * @param objectName 对象名称
    //     * @param filter     过滤条件
    //     * @return 数量
    //     */
    //    public long selectRowCount(String objectName, String filter) {
    //        return this.queryLong(null, null, "SELECT COUNT(*) FROM " + ShellDerbyHelper.quote(this.canonicalObjectName(objectName))
    //                + whereSql(filter));
    //    }

    /**
     * whereSql
     *
     * @param filter 过滤条件
     * @return SQL
     */
    private static String whereSql(String filter) {
        return StringUtil.isBlank(filter) ? "" : " WHERE (" + filter.trim() + ")";
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<DerbyRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> selectParam =
                (DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey>) param;
        selectParam.setColumns(this.viewColumns(new DBColumnSelectParam(selectParam.getDbName(),
                selectParam.getSchema(), selectParam.getTableName())));
        selectParam.setReadonly(true);
        return this.selectRecords(selectParam);
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        // 视图定义里的非限定对象名按视图所属模式解析，不能固定在 PUBLIC 下执行，
        // 否则 DEMO.COMPLEX_TYPES 这类业务表会报 Table ... not found（42102）。旧调用原文注释保留待清理
        // this.executeSqlSimple(null, this.schema(), DerbyViewCreateSqlGenerator.generateSqlSingle(param));
        String scope = this.schemaName(param.getView().getDbName(), param.getView().getSchema());
        this.executeSqlSimple(null, scope, DBViewCreateSqlGenerator.generateSqlSingle(param, DerbyViewCreateSqlGenerator.class));
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        // 与 createView 同理：DROP+CREATE 必须切到视图所属模式，定义中的非限定表名才能解析。
        // 旧实现固定在 PUBLIC 下执行，原文注释保留待清理
        // String scope = StringUtil.blankToDefault(param.getView().getSchema(), param.getView().getDbName());
        String scope = this.schemaName(param.getView().getDbName(), param.getView().getSchema());
        String originalName = StringUtil.blankToDefault(
                param.getView().originalName(), param.getView().getName());
        DerbyView existing = this.selectView(this.viewParam(null, scope, originalName));
        String restoreDefinition = existing == null
                ? param.getView().originalDefinition() : existing.getDefinition();
        try {
            // this.executeSqlSimple(null, this.schema(), DerbyViewAlertSqlGenerator.generateSqlSingle(param));
            this.executeSqlSimple(null, scope, DBViewAlertSqlGenerator.generateSqlSingle(param, DerbyViewAlertSqlGenerator.class));
        } catch (Exception ex) {
            // Derby 的 DROP VIEW 会隐式提交，新定义失败时旧视图不会自动回来，必须显式恢复。
            if (StringUtil.isNotBlank(restoreDefinition)) {
                try {
                    // this.executeSqlSimple(null, this.schema(), DerbyViewCreateSqlGenerator.createView(
                    //         scope, originalName, restoreDefinition));
                    this.executeSqlSimple(null, scope, DerbyViewCreateSqlGenerator.createView(
                            scope, originalName, restoreDefinition));
                } catch (Exception restoreEx) {
                    ex.addSuppressed(restoreEx);
                }
            }
            throw ex instanceof ShellException shell ? shell : new ShellException(ex);
        }
    }

    @Override
    public void renameView(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldName = entry.getName();
        String newName = entry.getNewName();
        String scope = this.schemaName(database, schema);
        oldName = this.requireExistingObject(scope, oldName, "view");
        this.requireAvailableName(scope, newName, oldName);
        DerbyView existing = this.selectView(this.viewParam(null, scope, oldName));
        String definition = existing == null ? null : existing.getDefinition();
        if (StringUtil.isBlank(definition)) {
            definition = this.viewDefinition(scope, oldName);
        }
        if (StringUtil.isBlank(definition)) {
            throw new ShellException("Derby view definition is unavailable: " + oldName);
        }
        // Derby 不支持重命名视图（RENAME TABLE 对视图报 42Y62），按新名称重建视图后再删除旧视图；
        // 旧视图被其它视图依赖导致删除失败时，补偿删除刚创建的新视图并抛出原始错误
        String createSql = DerbyViewCreateSqlGenerator.createView(scope, newName, definition);
        String oldViewName = oldName;
        String newViewName = newName;
        DerbyView oldView = new DerbyView();
        oldView.setSchema(scope);
        oldView.setName(oldViewName);
        DerbyView newView = new DerbyView();
        newView.setSchema(scope);
        newView.setName(newViewName);
        this.rebuildCreateFirst("Derby view " + oldViewName,
                () -> this.executeSqlSimple(null, scope, createSql),
                () -> this.dropView(oldView),
                () -> this.dropView(newView));
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        String scope = this.schemaName(database, schema);
        DerbyView source = this.selectView(this.viewParam(null, scope, viewName));
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("Derby view definition is unavailable: " + viewName);
        }
        if (this.selectView(this.viewParam(null, scope, newViewName)) != null) {
            throw new IllegalArgumentException("Derby view already exists: " + newViewName);
        }
        this.executeSqlSimple(null, scope, DerbyViewCreateSqlGenerator.createView(
                scope, newViewName, source.getDefinition()));
    }

    /**
     * requireExistingObject
     *
     * @param schema 模式名称，可为空
     * @param name 名称
     * @param type 类型
     * @return 结果
     */
    private String requireExistingObject(String schema, String name, String type) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Derby " + type + " name is empty");
        }
        boolean exists = switch (type) {
            case "table" -> this.selectTablesSimple(null, schema).stream()
                    .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name));
            case "view" -> this.selectViewsSimple(null, schema).stream()
                    .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name));
            case "index" -> this.selectIndexes(this.indexesParam(null, schema, null)).stream()
                    .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name));
            case "trigger" -> this.loadTriggers(schema).stream()
                    .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name));
            default -> false;
        };
        if (!exists) {
            throw new IllegalArgumentException("Derby " + type + " does not exist: " + name);
        }
        return this.canonicalObjectName(schema, name);
    }

    /**
     * requireAvailableName
     *
     * @param schema 模式名称，可为空
     * @param name 名称
     * @param currentName 参数
     */
    private void requireAvailableName(String schema, String name, String currentName) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Derby object name is empty");
        }
        if (StringUtil.equalsIgnoreCase(name, currentName)) {
            return;
        }
        boolean exists = this.selectTablesSimple(null, schema).stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name))
                || this.selectViewsSimple(null, schema).stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name));
        if (exists) {
            throw new IllegalArgumentException("Derby object already exists: " + name);
        }
    }

    @Override
    public void dropView(DBView view) {
        String schema = this.schemaName(view.getSchema());
        String viewName = this.requireExistingObject(schema, view.getName(), "view");
        this.executeSqlSimple(null, this.schema(), "DROP VIEW " + DerbyGeneratorUtil.qualified(schema, viewName));
    }

    // 旧实现：dropView(String, DBView) 仅内部转发、且与契约入口作用相同，已并入 dropView(DBView)，原文注释保留待清理
//    /**
//     * 删除视图。
//     *
//     * @param schema 模式名称
//     * @param view   视图
//     */
//    private void dropView(String schema, DBView view) {
//        schema = this.schemaName(schema);
//        String viewName = this.requireExistingObject(schema, view.getName(), "view");
//        this.executeSqlSimple(null, this.schema(), "DROP VIEW " + DerbyGeneratorUtil.qualified(schema, viewName));
//    }

    //    /**
    //     * 查询视图的创建语句
    //     *
    //     * @param dbName   数据库名称
    //     * @param viewName 视图名称
    //     * @return 创建语句
    //     */
    //    public String showCreateView(String dbName, String viewName) {
    //        return this.showCreate(viewName);
    //    }

    @Override
    public String showCreateView(DBView view) {
        String database = view.getDbName();
        String schema = view.getSchema();
        String viewName = view.getName();
        return this.showCreate(database, schema, viewName);
    }

    @Override
    public int viewSize(String database, String schema) {
        String sql = "SELECT COUNT(*) FROM SYS.SYSTABLES T JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND T.TABLETYPE = 'V'";
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    // ===== 字段 =====

    @Override
    public List<DerbyColumn> selectColumns(DBColumnSelectParam param) {
        String dbName = this.databaseName(param.getDbName());
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String objectName = this.canonicalObjectName(schema, param.getTableName());
        String sql = """
                SELECT C.COLUMNNAME, C.COLUMNNUMBER, C.COLUMNDATATYPE, C.COLUMNDEFAULT,
                       C.AUTOINCREMENTSTART, C.AUTOINCREMENTINC
                FROM SYS.SYSCOLUMNS C
                JOIN SYS.SYSTABLES T ON C.REFERENCEID = T.TABLEID
                JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND UPPER(T.TABLENAME) = UPPER(?)
                ORDER BY C.COLUMNNUMBER
                """;
        List<DerbyColumn> columns = new ArrayList<>();
        try {
            Connection connection = this.connection(dbName, schema);
            List<String> primaryKeys = this.selectPrimaryKeys(connection, schema, objectName);
            if (primaryKeys.isEmpty() && this.isView(connection, schema, objectName)) {
                primaryKeys = this.inferViewPrimaryKeys(connection, schema, objectName);
            }
            List<String> uniqueColumns = this.singleColumnUniqueKeys(connection, schema, objectName);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                statement.setString(2, objectName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        DerbyColumn column = new DerbyColumn();
                        column.setName(resultSet.getString(1));
                        column.setDbName(dbName);
                        column.setSchema(schema);
                        column.setTableName(objectName);
                        column.setPosition(resultSet.getInt(2));
                        ShellDerbyHelper.applyColumnDataType(column, resultSet.getString(3));
                        Object identityStart = resultSet.getObject(5);
                        ShellDerbyHelper.applyColumnDefault(column, resultSet.getString(4),
                                identityStart != null);
                        if (identityStart instanceof Number number) {
                            column.setIdentityStart(number.longValue());
                        }
                        Object identityIncrement = resultSet.getObject(6);
                        if (identityIncrement instanceof Number number) {
                            column.setIdentityIncrement(number.longValue());
                        }
                        column.setPrimaryKey(primaryKeys.stream()
                                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, column.getName())));
                        column.setUnique(uniqueColumns.stream()
                                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, column.getName())));
                        columns.add(column);
                    }
                }
            }
            DerbyColumnDefinitionParser.enrichColumnChecks(columns,
                    this.selectChecks(new DBCheckSelectParam(null, schema, objectName)));
            return columns;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 约束与键 =====

    @Override
    public List<DerbyCheck> selectChecks(DBCheckSelectParam param) {
        String database = param.getDbName();
        String schema = this.schemaName(database, param.getSchema());
        String dbName = this.databaseName(database);
        String checkName = param.getCheckName();
        String tableName = StringUtil.isBlank(param.getTableName()) ? null
                : this.canonicalObjectName(schema, param.getTableName());
        List<DerbyCheck> checks = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT
                    C.CONSTRAINTNAME, CB.TABLENAME, CK.CHECKDEFINITION
                FROM
                    SYS.SYSCONSTRAINTS C
                JOIN
                    SYS.SYSTABLES CB ON C.TABLEID = CB.TABLEID
                JOIN
                    SYS.SYSSCHEMAS S ON CB.SCHEMAID = S.SCHEMAID
                JOIN
                    SYS.SYSCHECKS CK ON CK.CONSTRAINTID = C.CONSTRAINTID
                WHERE
                    UPPER(S.SCHEMANAME) = UPPER(?)
                AND
                    C.TYPE = 'C'
                """);
        if (tableName != null) {
            sql.append(" AND UPPER(CB.TABLENAME) = UPPER(?)");
        }
        if (StringUtil.isNotBlank(checkName)) {
            sql.append(" AND UPPER(C.CONSTRAINTNAME) = UPPER(?)");
        }
        sql.append(" ORDER BY C.CONSTRAINTNAME");
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                int index = 1;
                statement.setString(index++, schema);
                if (tableName != null) {
                    statement.setString(index++, tableName);
                }
                if (StringUtil.isNotBlank(checkName)) {
                    statement.setString(index, checkName);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        DerbyCheck check = new DerbyCheck(resultSet.getString(1));
                        check.setClause(stripOuterParens(resultSet.getString(3)));
                        check.setDbName(dbName);
                        check.setTableName(resultSet.getString(2));
                        checks.add(check);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("derby check constraints is unavailable", ex);
        }
        return checks;
    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 查询检查约束列表
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 检查约束列表
    //     */
    //    public List<DerbyCheck> selectChecks(String dbName, String tableName) {
    //        return this.selectChecks(null, dbName, tableName);
    //    }

    @Override
    public List<DerbyForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = this.schemaName(database, param.getSchema());
        String tableName = param.getTableName();
        DBObjects<DerbyForeignKey> foreignKeys = new DBObjects<>();
        // 表名为空时查询作用域下所有表的外键
        if (StringUtil.isBlank(tableName)) {
            for (DBTable table : this.<DBTable>selectTablesSimple(database, schema)) {
                foreignKeys.addAll(this.selectForeignKeys(
                        new DBForeignKeySelectParam(database, schema, table.getName())));
            }
            return foreignKeys;
        }
        String canonical = this.canonicalObjectName(schema, tableName);
        for (DerbyForeignKey foreignKey : DerbyColumnDefinitionParser.foreignKeys(this.showCreate(schema, canonical))) {
            foreignKey.setDbName(schema);
            // SHOW CREATE 中未写模式的引用表（历史 DDL 都是这种形式）按当前表所在模式解释；
            // 已写模式的跨模式外键保留解析结果，不能被覆盖。
            if (StringUtil.isBlank(foreignKey.explicitReferencedSchema())) {
                foreignKey.setReferencedDatabase(schema);
            }
            foreignKey.setTableName(canonical);
            foreignKeys.add(foreignKey);
        }
        return foreignKeys;
    }

    /**
     * 查询表的主键字段名称。
     *
     * @param connection 连接
     * @param tableName  表名称
     * @param schema 参数
     * @return 主键字段列表
     */
    private List<String> selectPrimaryKeys(Connection connection, String schema, String tableName) {
        return this.keyColumns(connection, schema, tableName, "P");
    }

    /**
     * 查询指定类型约束的字段列表。
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表名
     * @param type       约束类型 P/U
     * @return 字段名列表
     */
    private List<String> keyColumns(Connection connection, String schema, String tableName, String type) {
        String tableId = this.tableId(schema, tableName);
        if (StringUtil.isBlank(tableId)) {
            return new ArrayList<>();
        }
        Map<Integer, String> columnNumbers = this.columnNumbers(tableId);
        String sql = """
                SELECT CG.DESCRIPTOR
                FROM SYS.SYSCONSTRAINTS C
                JOIN SYS.SYSKEYS K ON K.CONSTRAINTID = C.CONSTRAINTID
                JOIN SYS.SYSCONGLOMERATES CG ON CG.CONGLOMERATEID = K.CONGLOMERATEID
                WHERE C.TABLEID = ? AND C.TYPE = ?
                """;
        List<String> columns = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableId);
            statement.setString(2, type);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    columns.addAll(descriptorColumns(resultSet.getString(1), columnNumbers));
                }
            }
        } catch (Exception ex) {
            JulLog.debug("derby key columns is unavailable: {}", ex.getMessage());
        }
        return columns;
    }

    /**
     * 查询单列唯一约束的字段列表。
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表名
     * @return 字段名列表
     */
    private List<String> singleColumnUniqueKeys(Connection connection, String schema, String tableName) {
        String tableId = this.tableId(schema, tableName);
        if (StringUtil.isBlank(tableId)) {
            return new ArrayList<>();
        }
        Map<Integer, String> columnNumbers = this.columnNumbers(tableId);
        String sql = """
                SELECT CG.DESCRIPTOR
                FROM SYS.SYSCONSTRAINTS C
                JOIN SYS.SYSKEYS K ON K.CONSTRAINTID = C.CONSTRAINTID
                JOIN SYS.SYSCONGLOMERATES CG ON CG.CONGLOMERATEID = K.CONGLOMERATEID
                WHERE C.TABLEID = ? AND C.TYPE = 'U'
                """;
        List<String> columns = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    List<String> cols = descriptorColumns(resultSet.getString(1), columnNumbers);
                    if (cols.size() == 1) {
                        columns.add(cols.get(0));
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("derby unique keys is unavailable: {}", ex.getMessage());
        }
        return columns;
    }

    /**
     * 判断对象是否为视图。
     *
     * @param connection 连接
     * @param schema 参数
     * @param objectName 对象名称
     */
    private boolean isView(Connection connection, String schema, String objectName) {
        String sql = """
                SELECT T.TABLETYPE FROM SYS.SYSTABLES T
                JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND UPPER(T.TABLENAME) = UPPER(?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, objectName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && "V".equalsIgnoreCase(resultSet.getString(1));
            }
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * Derby 视图没有主键约束。对简单单表投影视图，按源表主键和 SELECT 别名推断主键列。
     *
     * <p>JOIN、聚合等复杂视图不做推断，避免把非唯一结果误标为主键。
     * 单表纯投影视图后续会依据该信息映射并写回基表。</p>
     *
     * @param connection 连接
     * @param schema 参数
     * @param viewName 视图名称
     */
    private List<String> inferViewPrimaryKeys(Connection connection, String schema, String viewName) {
        String definition = this.viewDefinition(schema, viewName);
        if (StringUtil.isBlank(definition)
                || Pattern.compile("(?i)\\b(JOIN|UNION|INTERSECT|EXCEPT|GROUP\\s+BY|HAVING|DISTINCT)\\b")
                .matcher(definition).find()) {
            return List.of();
        }
        int selectIndex = DerbyGeneratorUtil.keywordIndex(definition, "SELECT", 0);
        int fromIndex = DerbyGeneratorUtil.keywordIndex(definition, "FROM", selectIndex + 6);
        if (selectIndex < 0 || fromIndex < 0) {
            return List.of();
        }
        String selectList = definition.substring(selectIndex + 6, fromIndex);
        String fromClause = definition.substring(fromIndex + 4).trim();
        String tableClause = fromClause;
        for (String keyword : List.of("WHERE", "ORDER BY", "LIMIT", "OFFSET", "FETCH")) {
            int index = DerbyGeneratorUtil.keywordIndex(tableClause, keyword, 0);
            if (index >= 0) {
                tableClause = tableClause.substring(0, index).trim();
            }
        }
        if (tableClause.contains(",")) {
            return List.of();
        }
        String tableName = viewSourceTable(tableClause);
        if (StringUtil.isBlank(tableName)) {
            return List.of();
        }
        List<String> sourcePrimaryKeys = this.selectPrimaryKeys(connection, schema, tableName);
        if (sourcePrimaryKeys.isEmpty()) {
            return List.of();
        }
        List<String> viewPrimaryKeys = new ArrayList<>();
        for (String expression : splitTopLevel(selectList, ',')) {
            String sourceExpression = expression.trim();
            String outputName = null;
            Matcher aliasMatcher = Pattern.compile(
                            "(?is)^(.*?)\\s+AS\\s+(\"(?:[^\"]|\"\")*+\"|[^\\s]+)\\s*$")
                    .matcher(sourceExpression);
            if (aliasMatcher.matches()) {
                sourceExpression = aliasMatcher.group(1).trim();
                outputName = lastIdentifier(aliasMatcher.group(2));
            }
            String sourceColumn = simpleColumnName(sourceExpression);
            if (sourceColumn == null || sourcePrimaryKeys.stream()
                    .noneMatch(item -> StringUtil.equalsIgnoreCase(item, sourceColumn))) {
                continue;
            }
            if (outputName == null) {
                outputName = sourceColumn;
            }
            if (StringUtil.isNotBlank(outputName) && !viewPrimaryKeys.contains(outputName)) {
                viewPrimaryKeys.add(outputName);
            }
        }
        return viewPrimaryKeys;
    }

    /**
     * 解析单表、纯字段投影视图到基表的字段映射。
     * 只有完整映射且包含基表主键的视图才允许写回。
     *
     * @param connection 连接
     * @param dbName 数据库名称
     * @param schema 参数
     * @param viewName 视图名称
     * @param viewColumns 视图Columns
     */
    private DerbyViewUpdateMapping resolveViewUpdateMapping(Connection connection, String dbName, String schema,
                                                         String viewName, DBColumns<?> viewColumns) {
        if (CollectionUtil.isEmpty(viewColumns)) {
            return null;
        }
        String definition = this.viewDefinition(schema, viewName);
        if (StringUtil.isBlank(definition)
                || Pattern.compile("(?i)\\b(JOIN|UNION|INTERSECT|EXCEPT|GROUP\\s+BY|HAVING|DISTINCT)\\b")
                .matcher(definition).find()) {
            return null;
        }
        int selectIndex = DerbyGeneratorUtil.keywordIndex(definition, "SELECT", 0);
        int fromIndex = DerbyGeneratorUtil.keywordIndex(definition, "FROM", selectIndex + 6);
        if (selectIndex < 0 || fromIndex < 0) {
            return null;
        }
        String selectList = definition.substring(selectIndex + 6, fromIndex).trim();
        String fromClause = definition.substring(fromIndex + 4).trim();
        String tableClause = fromClause;
        for (String keyword : List.of("WHERE", "ORDER BY", "LIMIT", "OFFSET", "FETCH")) {
            int index = DerbyGeneratorUtil.keywordIndex(tableClause, keyword, 0);
            if (index >= 0) {
                tableClause = tableClause.substring(0, index).trim();
            }
        }
        if (tableClause.contains(",")) {
            return null;
        }
        String sourceTableName = viewSourceTable(tableClause);
        if (StringUtil.isBlank(sourceTableName)) {
            return null;
        }
        DerbyTable sourceTable = this.selectTableSimple(this.tableParam(null, schema, sourceTableName, false));
        if (sourceTable == null) {
            return null;
        }
        List<DerbyColumn> sourceColumns = this.selectColumns(new DBColumnSelectParam(dbName, schema, sourceTable.getName()));
        List<String> sourcePrimaryKeys = this.selectPrimaryKeys(connection, schema, sourceTable.getName());
        // 当前记录编辑器按单主键定位，复合主键视图保持只读以避免误更新多行。
        if (sourcePrimaryKeys.size() != 1) {
            return null;
        }
        Map<String, String> mappings = new LinkedHashMap<>();
        Map<String, String> virtualColumns = new LinkedHashMap<>();
        List<String> expressions = splitTopLevel(selectList, ',');
        if (expressions.size() != viewColumns.size()) {
            return null;
        }
        for (int expressionIndex = 0; expressionIndex < expressions.size(); expressionIndex++) {
            String expression = expressions.get(expressionIndex);
            String sourceExpression = expression.trim();
            String outputName = null;
            Matcher aliasMatcher = Pattern.compile(
                            "(?is)^(.*?)\\s+AS\\s+(\"(?:[^\"]|\"\")*+\"|[^\\s]+)\\s*$")
                    .matcher(sourceExpression);
            if (aliasMatcher.matches()) {
                sourceExpression = aliasMatcher.group(1).trim();
                outputName = lastIdentifier(aliasMatcher.group(2));
            }
            String sourceColumnName = simpleColumnName(sourceExpression);
            DerbyColumn sourceColumn = findColumn(new DBColumns<>(sourceColumns), sourceColumnName);
            if (sourceColumn != null) {
                String viewColumnName = StringUtil.blankToDefault(outputName, sourceColumn.getName());
                DerbyColumn viewColumn = findColumn(viewColumns, viewColumnName);
                if (viewColumn == null || containsKeyIgnoreCase(mappings, viewColumn.getName())
                        || containsKeyIgnoreCase(virtualColumns, viewColumn.getName())) {
                    return null;
                }
                if (sourceColumn.isGenerated()) {
                    // 基表生成列虽然以简单字段形式投影，仍然不可写。
                    virtualColumns.put(viewColumn.getName(),
                            sourceColumn.getGeneratedExpression());
                } else if (containsValueIgnoreCase(mappings, sourceColumn.getName())) {
                    return null;
                } else {
                    mappings.put(viewColumn.getName(), sourceColumn.getName());
                }
            } else {
                // 表达式列保留展示，但不参与写回。
                String viewColumnName = StringUtil.blankToDefault(
                        outputName, viewColumns.get(expressionIndex).getName());
                DerbyColumn viewColumn = findColumn(viewColumns, viewColumnName);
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
        boolean mappedPrimaryKey = sourcePrimaryKeys.stream().allMatch(primaryKey ->
                containsValueIgnoreCase(mappings, primaryKey));
        return mappedPrimaryKey
                ? new DerbyViewUpdateMapping(sourceTable.getName(), mappings, virtualColumns)
                : null;
    }

    /**
     * containsKeyIgnoreCase
     *
     * @param values 参数
     * @param key 键
     * @return 是否包含
     */
    private static boolean containsKeyIgnoreCase(Map<String, String> values, String key) {
        return values.keySet().stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, key));
    }

    /**
     * containsValueIgnoreCase
     *
     * @param values 参数
     * @param value 值
     * @return 是否包含
     */
    private static boolean containsValueIgnoreCase(Map<String, String> values, String value) {
        return values.values().stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, value));
    }

    /**
     * findColumn
     *
     * @param columns 字段列表
     * @param name 名称
     * @return 字段
     */
    private static DerbyColumn findColumn(DBColumns<?> columns, String name) {
        if (columns == null || StringUtil.isBlank(name)) {
            return null;
        }
        return (DerbyColumn) columns.stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), name))
                .findFirst()
                .orElse(null);
    }

    /**
     * viewSourceTable
     *
     * @param fromClause 参数
     * @return 结果
     */
    private static String viewSourceTable(String fromClause) {
        Matcher matcher = Pattern.compile(
                "^(?:\"(?:[^\"]|\"\")*+\"|`[^`]*`|\\[[^\\]]*\\]|[^\\s.]+)"
                        + "(?:\\s*\\.\\s*(?:\"(?:[^\"]|\"\")*+\"|`[^`]*`|\\[[^\\]]*\\]|[^\\s.]+))*+",
                Pattern.CASE_INSENSITIVE).matcher(fromClause);
        return matcher.find() ? lastIdentifier(matcher.group()) : null;
    }

    /**
     * simpleColumnName
     *
     * @param expression 参数
     * @return 结果
     */
    private static String simpleColumnName(String expression) {
        Matcher matcher = Pattern.compile(
                        "^(?:\"(?:[^\"]|\"\")*+\"|`[^`]*`|\\[[^\\]]*\\]|[A-Za-z0-9_$]+)"
                                + "(?:\\s*\\.\\s*(?:\"(?:[^\"]|\"\")*+\"|`[^`]*`|\\[[^\\]]*\\]|[A-Za-z0-9_$]+))*+$")
                .matcher(expression.trim());
        return matcher.matches() ? lastIdentifier(matcher.group()) : null;
    }

    /**
     * lastIdentifier
     *
     * @param value 值
     * @return 结果
     */
    private static String lastIdentifier(String value) {
        int start = 0;
        char quote = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (quote == 0) {
                if (current == '"' || current == '`' || current == '[') {
                    quote = current == '[' ? ']' : current;
                } else if (current == '.') {
                    start = index + 1;
                }
            } else if (current == quote) {
                if (current != ']' && index + 1 < value.length()
                        && value.charAt(index + 1) == quote) {
                    index++;
                } else {
                    quote = 0;
                }
            }
        }
        return DerbyGeneratorUtil.unquote(value.substring(start).trim());
    }

    /**
     * splitTopLevel
     *
     * @param value 值
     * @param separator 参数
     * @return 结果
     */
    private static List<String> splitTopLevel(String value, char separator) {
        List<String> result = new ArrayList<>();
        int start = 0;
        int depth = 0;
        char quote = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (quote != 0) {
                if (current == quote) {
                    if (current != ']' && index + 1 < value.length()
                            && value.charAt(index + 1) == quote) {
                        index++;
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (current == '\'' || current == '"' || current == '`') {
                quote = current;
            } else if (current == '[') {
                quote = ']';
            } else if (current == '(') {
                depth++;
            } else if (current == ')') {
                depth--;
            } else if (current == separator && depth == 0) {
                result.add(value.substring(start, index).trim());
                start = index + 1;
            }
        }
        result.add(value.substring(start).trim());
        return result;
    }

    //    /**
    //     * 查询触发器的创建语句
    //     *
    //     * @param dbName      数据库名称
    //     * @param triggerName 触发器名称
    //     * @return 创建语句
    //     */
    //    public String showCreateTrigger(String dbName, String triggerName) {
    //        return this.showCreate(triggerName);
    //    }

    //    /**
    //     * 判断视图是否存在
    //     *
    //     * @param dbName   数据库名称
    //     * @param viewName 视图名称
    //     * @return 是否存在
    //     */
    //    public boolean existView(String dbName, String viewName) {
    //        return this.selectViewsSimple(dbName).stream()
    //                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), viewName));
    //    }

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        String dbName = object.getDbName();
        String schema = object.getSchema();
        String tableName = object.getName();
        return this.selectColumns(new DBColumnSelectParam(dbName, schema, tableName)).stream()
                .filter(DBColumn::isPrimaryKey)
                .map(DBColumn::getName)
                .toList();
    }

    // ===== 索引 =====

    //    /**
    //     * 查询索引列表
    //     *
    //     * @param database 库名称
    //     * @param schema   模式名称
    //     * @param tableName 表名称
    //     * @return 索引列表
    //     */
    //    public List<DerbyIndex> selectIndexes(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        return this.loadIndexes(this.schemaName(dbName)).stream()
    //                .filter(item -> StringUtil.equalsIgnoreCase(item.getTableName(), tableName))
    //                .sorted(Comparator.comparing(DerbyIndex::getName,
    //                        String.CASE_INSENSITIVE_ORDER))
    //                .toList();
    //    }

    //    /**
    //     * 查询索引列表
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 索引列表
    //     */
    //    public List<DerbyIndex> indexes(String dbName, String tableName) {
    //        return this.selectIndexes(null, dbName, tableName);
    //    }

    @Override
    public List<DerbyIndex> selectIndexes(DBIndexSelectParam param) {
        String idxName = param.getIndexName();
        String tableName = param.getTableName();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<DerbyIndex> indexes = new ArrayList<>();
        String sql = """
                SELECT C.CONGLOMERATENAME, C.DESCRIPTOR, T.TABLENAME
                FROM SYS.SYSCONGLOMERATES C
                JOIN SYS.SYSTABLES T ON C.TABLEID = T.TABLEID
                JOIN SYS.SYSSCHEMAS S ON C.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?)
                  AND C.ISINDEX = TRUE
                  AND C.ISCONSTRAINT = FALSE
                ORDER BY C.CONGLOMERATENAME
                """;
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String indexName = resultSet.getString(1);
                        String descriptor = resultSet.getString(2);
                        String table = resultSet.getString(3);
                        if (StringUtil.isBlank(indexName) || indexName.startsWith("SQL0")) {
                            continue;
                        }
                        Map<Integer, String> columnNumbers = this.columnNumbers(this.tableId(schema, table));
                        List<String> columns = descriptorColumns(descriptor, columnNumbers);
                        if (columns.isEmpty()) {
                            continue;
                        }
                        boolean unique = descriptor != null
                                && descriptor.toUpperCase(Locale.ROOT).startsWith("UNIQUE");
                        DerbyIndex index = new DerbyIndex();
                        index.setSchema(schema);
                        index.setName(indexName);
                        index.setTableName(table);
                        index.setDefinition("CREATE " + (unique ? "UNIQUE " : "") + "INDEX "
                                + DerbyGeneratorUtil.qualified(schema, indexName)
                                + " ON " + DerbyGeneratorUtil.qualified(schema, table) + " ("
                                + columns.stream().map(DerbyGeneratorUtil::quote)
                                .collect(Collectors.joining(", ")) + ")");
                        indexes.add(index);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Load derby indexes failed: {}", ex.getMessage());
        }
        return indexes.stream()
                .filter(item -> StringUtil.isBlank(tableName)
                        || StringUtil.equalsIgnoreCase(item.getTableName(), tableName))
                .filter(item -> StringUtil.isBlank(idxName)
                        || StringUtil.equalsIgnoreCase(item.getName(), idxName))
                .toList();
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        String database = object.getDbName();
        String schema = object.getSchema();
        String indexName = object.getName();
        return ShellIndexHelper.stripTerminator(
                this.showCreate(this.schemaName(database, schema), indexName));
    }

    @Override
    public String showCreateIndex(DBIndex index) {
        return this.showCreate(index.getDbName(), index.getSchema(), index.getName());
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        this.executeSqlSimple(database, schema, String.join(";\n", sqlList));
    }

    /**
     * 安全重建索引。
     * <p>
     * Derby 对同表同列同唯一性的重复索引会静默合并（目录只保留先创建的那个），
     * 因此改名时不能沿用通用的“先建新索引再删旧索引”：新索引会被旧索引合并，
     * 随后删除旧索引会让两个名称都消失。这里统一采用“先删旧、再建新”，
     * 建新失败时按旧定义恢复旧索引。
     *
     * @param index      原索引对象
     * @param newName    新索引名称
     * @param definition 新定义文本
     */
    @Override
    public void rebuildIndex(DBIndex index, String newName, String definition) {
        List<String> newSqlList = this.parseDdlList(definition);
        if (newSqlList.isEmpty()) {
            throw new DBException("Invalid index definition: " + index.getName());
        }
        String oldName = index.getName();
        String database = index.getDbName();
        String schema = index.getSchema();
        String oldDefinition = this.selectIndexDefinition(index);
        List<String> oldSqlList = StringUtil.isBlank(oldDefinition)
                ? List.of() : this.parseDdlList(oldDefinition);
        // Derby 无 ALTER INDEX RENAME，且同表同列同唯一性的索引会被合并，
        // 无论改名还是同名重建都必须先删旧索引；建新失败时用旧定义恢复
        this.rebuildDropFirst("index " + oldName,
                () -> this.dropIndex(index),
                () -> this.executeIndexSql(database, schema, newSqlList),
                oldSqlList.isEmpty() ? null
                        : () -> this.executeIndexSql(database, schema, oldSqlList));
    }

    // ===== 触发器 =====

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 执行索引相关SQL
    //     *
    //     * @param dbName  数据库名称
    //     * @param sqlList SQL列表
    //     */
    //    public void executeIndexSql(String dbName, List<String> sqlList) {
    //        this.executeIndexSql(null, dbName, sqlList);
    //    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 查询触发器列表
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 触发器列表
    //     */
    //    public DBObjects<DerbyTrigger> selectTriggers(String dbName, String tableName) {
    //        return this.selectTriggers(null, dbName, tableName);
    //    }

    @Override
    public List<DerbyTrigger> selectTriggers(DBTriggerSelectParam param) {
        DBObjects<DerbyTrigger> triggers = new DBObjects<>();
        for (DerbyTrigger trigger : this.loadTriggers(this.schemaName(param.getDbName(), param.getSchema()))) {
            if (StringUtil.isNotBlank(param.getTableName())
                    && !StringUtil.equalsIgnoreCase(trigger.getTableName(), param.getTableName())) {
                continue;
            }
            if (StringUtil.isNotBlank(param.getTriggerName())
                    && !StringUtil.equalsIgnoreCase(trigger.getName(), param.getTriggerName())) {
                continue;
            }
            if (!param.isFull()) {
                trigger.setDefinition(null);
                trigger.setOriginalDefinition(null);
                trigger.setCreateDefinition(null);
            }
            triggers.add(trigger);
        }
        return triggers;
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        String sql = "DROP TRIGGER "
                + DerbyGeneratorUtil.qualified(this.schemaName(database, schema), triggerName);
        this.executeTriggerSql(database, schema, List.of(sql));
    }

    ///**
    // * 判断索引是否存在
    // * <p>
    // * 由 {@link DBClient#existIndex(String, String, String)} 模版统一实现：
    // * 模版负责把库/模式写入参数，客户端只提供 {@link #selectIndexes(DBIndexSelectParam)}。
    // *
    // * @param database  库名称
    // * @param schema    模式名称
    // * @param indexName 索引名称
    // * @return 是否存在
    // */
    //    @Override
    //    public boolean existIndex(String database, String schema, String indexName) {
    //        return this.selectIndexes(new DBIndexSelectParam(database, schema, indexName)).stream()
    //                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), indexName));
    //    }

    //    @Override
    //    public void dropIndex(String database, String schema, String indexName) {
    //        String sql = "DROP INDEX " + DBUtil.wrap(database, schema, indexName, this.getDialect());
    //        this.executeIndexSql(database, schema, List.of(sql));
    //    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 删除索引
    //     *
    //     * @param dbName    数据库名称
    //     * @param indexName 索引名称
    //     * @param tableName 表名称
    //     */
    //    public void dropIndex(String dbName, String indexName, String tableName) {
    //        this.dropIndex(null, dbName, indexName, tableName);
    //    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        String database = trigger.getDbName();
        String schema = trigger.getSchema();
        String triggerName = trigger.getName();
        return this.showCreate(null, this.schemaName(database, schema), triggerName);
    }

    // ===== 序列 =====

    @Override
    public DerbySequence selectSequence(DBSequenceSelectParam param) {
        return this.selectSequences(param).stream()
                .filter(sequence -> StringUtil.equalsIgnoreCase(sequence.getName(), param.getSequenceName()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 创建序列
     *
     * @param sequence 序列
     * @return 序列
     */
    private DerbySequence createSequenceInternal(DerbySequence sequence) {
        this.executeSqlSimple(null, this.schema(), DerbySequenceSqlGenerator.create(sequence));
        return this.selectSequenceInternal(sequence.getSchema(), sequence.getName());
    }

    @Override
    public List<DerbySequence> selectSequences(DBSequenceSelectParam param) {
        String sql = """
                SELECT
                    S.SCHEMANAME, SS.SEQUENCENAME, SS.CURRENTVALUE, SS.STARTVALUE,
                    SS.MINIMUMVALUE, SS.MAXIMUMVALUE, SS.INCREMENT, SS.CYCLEOPTION
                FROM SYS.SYSSEQUENCES SS
                JOIN SYS.SYSSCHEMAS S ON SS.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?)
                  AND SS.SEQUENCENAME NOT LIKE 'U________X%'
                ORDER BY SS.SEQUENCENAME
                """;
        List<DerbySequence> sequences = new ArrayList<>();
        try {
            String schema = this.schemaName(param.getDbName(), param.getSchema());
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        DerbySequence sequence = new DerbySequence();
                        sequence.setSchema(resultSet.getString(1));
                        sequence.setName(resultSet.getString(2));
                        sequence.setCurrentVal(BigInteger.valueOf(resultSet.getLong(3)));
                        sequence.setMinVal(BigInteger.valueOf(resultSet.getLong(5)));
                        sequence.setMaxVal(BigInteger.valueOf(resultSet.getLong(6)));
                        sequence.setIncrementBy(BigInteger.valueOf(resultSet.getLong(7)));
                        sequence.setCycle("Y".equalsIgnoreCase(resultSet.getString(8)));
                        sequences.add(sequence);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        String sequenceName = param.getSequenceName();
        return sequences.stream()
                .filter(sequence -> StringUtil.isBlank(sequenceName)
                        || StringUtil.equalsIgnoreCase(sequence.getName(), sequenceName))
                .toList();
    }

    /**
     * 查询序列
     *
     * @param schema 模式名称，可为空
     * @param sequenceName 序列名称
     * @return 序列，不存在时返回 {@code null}
     */
    private DerbySequence selectSequenceInternal(String schema, String sequenceName) {
        DBSequenceSelectParam param = new DBSequenceSelectParam(null, schema, sequenceName);
        return this.selectSequences(param).stream()
                .filter(sequence -> StringUtil.equalsIgnoreCase(sequence.getName(), sequenceName))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        DerbySequence sequence = param.sequence();
        sequence.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.createSequenceInternal(sequence);
    }

    // 旧实现：无原对象时私有回读，已由 DBClient 参数携带 originalSequence 取代，原文注释保留待清理
    //    private DerbySequence alterSequenceInternal(String originalName, DerbySequence sequence) {
    //        DerbySequence original = this.selectSequenceInternal(sequence.getSchema(), originalName);
    //        for (String sql : DerbySequenceSqlGenerator.alter(originalName, original, sequence)) {
    //            this.executeSqlSimple(null, this.schema(), sql);
    //        }
    //        return this.selectSequenceInternal(sequence.getSchema(), sequence.getName());
    //    }

    @Override
    @SuppressWarnings("unchecked")
    public void alertSequence(DBSequenceAlertParam<?> param) {
        DerbySequence sequence = param.sequence();
        sequence.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        DerbySequence original = (DerbySequence) param.getOriginalSequence();
        if (original == null) {
            // 原序列必须随 DBSequenceAlertParam 经 DBClient 传入，禁止在 client 内部另走私有回读链路。
            throw new IllegalArgumentException("Original sequence is required for Derby alertSequence");
        }
        String originalName = original.getName();
        for (String sql : DerbySequenceSqlGenerator.alter(originalName, original, sequence)) {
            this.executeSqlSimple(null, this.schema(), sql);
        }
    }

    /**
     * 删除序列
     *
     * @param schema 模式名称，可为空
     * @param sequenceName 序列名称
     */
    private void dropSequenceInternal(String schema, String sequenceName) {
        this.executeSqlSimple(null, this.schema(), DerbySequenceSqlGenerator.drop(schema, sequenceName));
    }

    @Override
    public void renameSequence(DBRenameParam entry) {
        String dbName = entry.getDbName();
        String schema = entry.getSchema();
        String oldSequenceName = entry.getName();
        String newSequenceName = entry.getNewName();
        this.renameSequenceInternal(this.schemaName(dbName, schema), oldSequenceName, newSequenceName);
    }

    @Override
    public void cloneSequence(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String sourceName = entry.getName();
        String targetName = entry.getNewName();
        String scope = this.schemaName(database, schema);
        DerbySequence source = this.selectSequenceInternal(scope, sourceName);
        if (source == null) {
            throw new IllegalArgumentException("Derby sequence does not exist: " + sourceName);
        }
        if (this.selectSequenceInternal(scope, targetName) != null) {
            throw new IllegalArgumentException("Derby sequence already exists: " + targetName);
        }
        source.setName(targetName);
        this.createSequenceInternal(source);
    }

    @Override
    public void dropSequence(DBSequence sequence) throws SQLException {
        this.dropSequenceInternal(sequence.getSchema(), sequence.getName());
    }

    /**
     * 重命名序列
     *
     * @param schema 模式名称，可为空
     * @param originalName 参数
     * @param targetName 参数
     * @return 序列
     */
    private DerbySequence renameSequenceInternal(String schema, String originalName, String targetName) {
        DerbySequence source = this.selectSequenceInternal(schema, originalName);
        if (source == null) {
            throw new IllegalArgumentException("Derby sequence does not exist: " + originalName);
        }
        if (this.selectSequenceInternal(schema, targetName) != null) {
            throw new IllegalArgumentException("Derby sequence already exists: " + targetName);
        }
        source.setName(targetName);
        DerbySequence renamed = this.createSequenceInternal(source);
        this.dropSequenceInternal(schema, originalName);
        return renamed;
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        String database = sequence.getDbName();
        String schema = sequence.getSchema();
        String sequenceName = sequence.getName();
        DerbySequence full = this.selectSequence(new DBSequenceSelectParam(database, schema, sequenceName));
        return full == null ? null : ShellIndexHelper.stripTerminator(DerbySequenceSqlGenerator.create(full));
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
        String schemaName = this.schemaName(database, schema);
        DerbySequence original = this.selectSequenceInternal(schemaName, sequenceName);
        if (original == null) {
            throw new IllegalArgumentException("Derby sequence does not exist: " + sequenceName);
        }
        DerbySequence target = new DerbySequence();
        target.setSchema(schemaName);
        target.setName(sequenceName);
        target.setIncrementBy(original.getIncrementBy());
        target.setMinVal(original.getMinVal());
        target.setMaxVal(original.getMaxVal());
        target.setCycle(original.isCycle());
        target.setCurrentVal(nextValue);
        for (String sql : DerbySequenceSqlGenerator.alter(sequenceName, original, target)) {
            this.executeSqlSimple(database, schemaName, sql);
        }
    }

    /**
     * 查询视图 SELECT 定义（来自 INFORMATION_SCHEMA.VIEWS.VIEW_DEFINITION）。
     *
     * @param viewName 视图名称
     * @return 定义内容，不存在时返回 null
     */
    public String viewDefinition(String viewName) {
        return this.viewDefinition(this.schema(), viewName);
    }

    /**
     * 查询指定模式中的视图 SELECT 定义。
     *
     * @param dbName   模式名称
     * @param viewName 视图名称
     * @return 定义内容，不存在时返回 null
     */
    public String viewDefinition(String dbName, String viewName) {
        String schema = this.schemaName(dbName);
        String canonical = this.canonicalObjectName(schema, viewName);
        String sql = """
                SELECT V.VIEWDEFINITION
                FROM SYS.SYSVIEWS V
                JOIN SYS.SYSTABLES T ON V.TABLEID = T.TABLEID
                JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND UPPER(T.TABLENAME) = UPPER(?)
                """;
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                statement.setString(2, canonical);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        String full = resultSet.getString(1);
                        return StringUtil.isBlank(full) ? null
                                : DerbyViewCreateSqlGenerator.viewDefinition(full);
                    }
                }
            }
        } catch (Exception ignore) {
        }
        return null;
    }

    /**
     * 解析对象的规范名称。Derby 未加引号的标识符统一按大写存储，
     * 用户输入小写名称时元数据查询与引号化 SQL 需使用实际存储名。
     *
     * @param objectName 用户输入的对象名
     * @return 数据库中实际存储的名称；不存在时原样返回
     */
    public String canonicalObjectName(String objectName) {
        return this.canonicalObjectName(this.schema(), objectName);
    }

    /**
     * 在指定模式中解析对象规范名称。
     *
     * @param dbName     模式名称
     * @param objectName 用户输入的对象名
     * @return 数据库中实际存储的名称
     */
    public String canonicalObjectName(String dbName, String objectName) {
        if (StringUtil.isBlank(objectName)) {
            return objectName;
        }
        String schema = this.schemaName(dbName);
        String sql = """
                SELECT T.TABLENAME FROM SYS.SYSTABLES T
                JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND UPPER(T.TABLENAME) = ?
                """;
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                statement.setString(2, objectName.trim().toUpperCase(Locale.ROOT));
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        return resultSet.getString(1);
                    }
                }
            }
        } catch (Exception ignore) {
        }
        return objectName;
    }

    @Override
    public long sequenceSize(String dbName, String schema) {
        return this.selectSequences(new DBSequenceSelectParam(dbName, schema, null)).size();
    }

    // ===== 例程（函数/过程） =====

    @Override
    public DerbyRoutine selectFunction(DBFunctionSelectParam entry) {
        return this.selectFunctions(entry).stream().findFirst().orElse(null);
    }

    @Override
    public List<DerbyRoutine> selectFunctions(DBFunctionSelectParam entry) {
        List<DerbyRoutine> routines = this.selectRoutines(entry.getDbName(), entry.getSchema(), "FUNCTION");
        if (StringUtil.isNotBlank(entry.getFunctionName())) {
            routines = routines.stream()
                    .filter(function -> StringUtil.equalsIgnoreCase(function.getName(), entry.getFunctionName()))
                    .toList();
        }
        if (entry.isFull()) {
            for (DerbyRoutine routine : routines) {
                routine.setCreateDefinition(DerbyRoutineSqlGenerator.create(routine));
            }
        }
        return routines;
    }

    @Override
    public DerbyRoutine selectProcedure(DBProcedureSelectParam param) {
        return this.selectProcedures(param).stream().findFirst().orElse(null);
    }

    /**
     * 查询对象
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param routineType 参数
     * @return 结果
     */
    private List<DerbyRoutine> selectRoutines(String dbName, String schema, String routineType) {
        boolean function = "FUNCTION".equalsIgnoreCase(routineType);
        String sql = """
                SELECT S.SCHEMANAME, A.ALIAS, A.JAVACLASSNAME, A.ALIASINFO
                FROM SYS.SYSALIASES A
                JOIN SYS.SYSSCHEMAS S ON A.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND A.ALIASTYPE = ?
                  AND A.SYSTEMALIAS = FALSE
                ORDER BY A.ALIAS
                """;
        List<DerbyRoutine> routines = new ArrayList<>();
        try {
            String scope = this.schemaName(dbName, schema);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, scope);
                statement.setString(2, function ? "F" : "P");
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        DerbyRoutine routine = new DerbyRoutine();
                        routine.setSchema(resultSet.getString(1));
                        routine.setName(resultSet.getString(2));
                        routine.setDbName(this.databaseName(dbName));
                        routine.setType(function ? "FUNCTION" : "PROCEDURE");
                        String javaClass = resultSet.getString(3);
                        String aliasInfo = resultSet.getString(4);
                        String methodName = DerbyRoutineSqlGenerator.parseMethodName(aliasInfo);
                        routine.setExternalName(StringUtil.isBlank(javaClass) ? methodName
                                : javaClass + (StringUtil.isBlank(methodName) ? "" : "." + methodName));
                        routine.setExternalMethodMode(true);
                        routine.setParams(DerbyRoutineSqlGenerator.parseParams(aliasInfo, function));
                        routine.setDeterministic(DerbyRoutineSqlGenerator.parseDeterministic(aliasInfo));
                        routine.setSqlDataAccess(DerbyRoutineSqlGenerator.parseSqlDataAccess(aliasInfo));
                        routine.setDataType(DerbyRoutineSqlGenerator.parseReturnType(aliasInfo));
                        // Derby 的 SPECIFICNAME 是系统生成的内部标识（SQL000...），
                        // 不是用户可辨识的重载名；写入模型会让树节点显示内部哈希后缀。
                        routine.setCreateDefinition(DerbyRoutineSqlGenerator.create(routine));
                        routines.add(routine);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return routines;
    }

    /**
     * 查询函数或过程。
     *
     * @param dbName 库名称
     * @param schema 模式名称
     * @param name   名称
     * @return 例程
     */
    public DerbyRoutine selectRoutine(String dbName, String schema, String name) {
        DerbyRoutine routine = this.selectFunction(this.functionParam(dbName, schema, name));
        return routine != null ? routine : this.selectProcedure(this.procedureParam(dbName, schema, name));
    }

    @Override
    public List<DerbyRoutine> selectProcedures(DBProcedureSelectParam param) {
        List<DerbyRoutine> routines = this.selectRoutines(param.getDbName(), param.getSchema(), "PROCEDURE");
        if (StringUtil.isNotBlank(param.getProcedureName())) {
            routines = routines.stream()
                    .filter(procedure -> StringUtil.equalsIgnoreCase(procedure.getName(), param.getProcedureName()))
                    .toList();
        }
        if (param.isFull()) {
            for (DerbyRoutine routine : routines) {
                routine.setCreateDefinition(DerbyRoutineSqlGenerator.create(routine));
            }
        }
        return routines;
    }

    /**
     * 新增函数（内部实现）。
     * <p>
     * 原 {@code createFunction(DerbyRoutine)} 是契约入口的同名重载，会与
     * {@link #createFunction(DBFunctionCreateParam)} 形成两个公开入口，现降为私有辅助。
     *
     * @param function 函数
     * @return 已创建的函数
     */
    private DerbyRoutine doCreateFunction(DerbyRoutine function) {
        this.executeSqlSimple(null, this.schema(), DerbyRoutineSqlGenerator.create(function));
        return this.selectRoutine(null, function.getSchema(), function.getName());
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        if (param == null || !(param.getFunction() instanceof DerbyRoutine function)) {
            throw new IllegalArgumentException("Derby requires a routine to create a function");
        }
        this.doCreateFunction(function);
    }

    /**
     * 修改函数。Derby 不支持 ALTER ALIAS，采用 DROP + CREATE。
     *
     * @param originalName 原函数名
     * @param function     新函数
     * @return 修改后的函数
     */
    private DerbyRoutine alterFunction(String originalName, DerbyRoutine function) {
        this.dropFunctionInternal(function.getSchema(), originalName);
        return this.doCreateFunction(function);
    }

    /**
     * 创建对象
     *
     * @param routine 参数
     * @return 结果
     */
    public DerbyRoutine createRoutine(DerbyRoutine routine) {
        return this.doCreateFunction(routine);
    }

    /**
     * 修改对象
     *
     * @param originalName 参数
     * @param routine 参数
     * @return 结果
     */
    public DerbyRoutine alterRoutine(String originalName, DerbyRoutine routine) {
        return this.alterFunction(originalName, routine);
    }

    /**
     * 删除函数。
     *
     * @param schema       模式
     * @param functionName 函数名称
     */
    private void dropFunctionInternal(String schema, String functionName) {
        boolean function = this.routineIsFunction(schema, functionName);
        this.executeSqlSimple(null, this.schema(),
                DerbyRoutineSqlGenerator.drop(schema, functionName, function));
    }

    /**
     * 判断例程类型。
     *
     * @param schema 模式
     * @param name   名称
     * @return 是否函数
     */
    private boolean routineIsFunction(String schema, String name) {
        String sql = """
                SELECT A.ALIASTYPE FROM SYS.SYSALIASES A
                JOIN SYS.SYSSCHEMAS S ON A.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND UPPER(A.ALIAS) = UPPER(?)
                """;
        try (PreparedStatement statement = this.connection().prepareStatement(sql)) {
            statement.setString(1, this.schemaName(schema));
            statement.setString(2, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return !"P".equalsIgnoreCase(resultSet.getString(1));
                }
            }
        } catch (Exception ignore) {
        }
        return true;
    }

    //    /**
    //     * 是否存在主键
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 是否存在
    //     */
    //    public boolean existPrimaryKey(String dbName,String schema, String tableName) {
    //        return !this.selectPrimaryKeys(dbName, tableName).isEmpty();
    //    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        DerbyRoutine function = (DerbyRoutine) param.getFunction();
        function.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.alterFunction(function.getName(), function);
    }

    @Override
    public void renameFunction(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String oldFunctionName = entry.getName();
        String newFunctionName = entry.getNewName();
        this.renameFunctionInternal(this.schemaName(database, schema), oldFunctionName, newFunctionName);
    }

    /**
     * 克隆函数。
     *
     * @param schema     模式
     * @param sourceName 原函数名
     * @param targetName 新函数名
     * @return 新函数
     */
    private DerbyRoutine cloneFunctionInternal(String schema, String sourceName, String targetName) {
        DerbyRoutine source = this.selectRoutine(null, schema, sourceName);
        if (source == null) {
            throw new IllegalArgumentException("Derby function does not exist: " + sourceName);
        }
        if (this.selectRoutine(null, schema, targetName) != null) {
            throw new IllegalArgumentException("Derby function already exists: " + targetName);
        }
        source.setName(targetName);
        return this.doCreateFunction(source);
    }

    @Override
    public void cloneFunction(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String newFunctionName = entry.getNewName();
        String functionName = entry.getName();
        this.cloneFunctionInternal(this.schemaName(database, schema), functionName, newFunctionName);
    }

    @Override
    public void cloneProcedure(DBRenameParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String newProcedureName = entry.getNewName();
        String procedureName = entry.getName();
        String scope = this.schemaName(database, schema);
        DerbyRoutine source = this.selectProcedure(new DBProcedureSelectParam(null, scope, procedureName));
        if (source == null) {
            throw new IllegalArgumentException("Derby procedure does not exist: " + procedureName);
        }
        if (this.selectProcedure(new DBProcedureSelectParam(null, scope, newProcedureName)) != null) {
            throw new IllegalArgumentException("Derby procedure already exists: " + newProcedureName);
        }
        source.setName(newProcedureName);
        this.createRoutine(source);
    }

    @Override
    public void dropFunction(DBFunction function) throws Exception {
        this.dropFunctionInternal(function.getSchema(), function.getName());
    }

    @Override
    public String showCreateFunction(DBFunction function) {
        if (function == null || StringUtil.isBlank(function.getName())) {
            return null;
        }
        DerbyRoutine routine = this.selectFunction(this.functionParam(function.getDbName(), function.getSchema(), function.getName()));
        if (routine == null) {
            return null;
        }
        return ShellIndexHelper.stripTerminator(DerbyRoutineSqlGenerator.create(routine));
    }

    @Override
    public String showCreateProcedure(DBProcedure procedure) {
        if (procedure == null || StringUtil.isBlank(procedure.getName())) {
            return null;
        }
        DerbyRoutine routine = this.selectProcedure(
                this.procedureParam(procedure.getDbName(), procedure.getSchema(), procedure.getName()));
        if (routine == null) {
            return null;
        }
        return ShellIndexHelper.stripTerminator(DerbyRoutineSqlGenerator.create(routine));
    }

    @Override
    public void dropProcedure(DBProcedure procedure) throws Exception {
        this.dropFunctionInternal(procedure.getSchema(), procedure.getName());
    }

    /**
     * 重命名函数。
     *
     * @param schema       模式
     * @param originalName 原函数名
     * @param targetName   新函数名
     * @return 新函数
     */
    private DerbyRoutine renameFunctionInternal(String schema, String originalName, String targetName) {
        DerbyRoutine source = this.selectRoutine(null, schema, originalName);
        if (source == null) {
            throw new IllegalArgumentException("Derby function does not exist: " + originalName);
        }
        if (this.selectRoutine(null, schema, targetName) != null) {
            throw new IllegalArgumentException("Derby function already exists: " + targetName);
        }
        source.setName(targetName);
        // 先按新名创建、成功后再删旧；建失败（例如重名）原函数不受影响，删旧失败补偿删新建
        this.rebuildCreateFirst("Derby function " + originalName,
                () -> this.doCreateFunction(source),
                () -> this.dropFunctionInternal(schema, originalName),
                () -> this.dropFunctionInternal(schema, targetName));
        return source;
    }

    @Override
    public int functionSize(String database, String schema) {
        String sql = """
                SELECT COUNT(*) FROM SYS.SYSALIASES A
                JOIN SYS.SYSSCHEMAS S ON A.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND A.ALIASTYPE = 'F' AND A.SYSTEMALIAS = FALSE
                """;
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    @Override
    public int procedureSize(String database, String schema) {
        String sql = """
                SELECT COUNT(*) FROM SYS.SYSALIASES A
                JOIN SYS.SYSSCHEMAS S ON A.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND A.ALIASTYPE = 'P' AND A.SYSTEMALIAS = FALSE
                """;
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    // ===== 记录 =====

    @Override
    public DerbyRecord selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> param =
                (DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<DerbyColumn> columns = param.getColumns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName()));
            param.setColumns(columns);
        }
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(DerbyGeneratorUtil.qualified(schema, param.getTableName()))
                .append(" WHERE ");
        try {
            Object value;
            if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
                value = param.getPrimaryKey().data();
                builder.append(DerbyGeneratorUtil.quote(param.getPrimaryKey().getColumnName()));
                builder.append(value == null ? " IS NULL" : " = ?");
            } else {
                String filter = DBUtil.buildCondition(param.getFilters());
                if (StringUtil.isBlank(filter)) {
                    return null;
                }
                builder.append(filter);
                value = null;
            }
            builder.append(" FETCH FIRST 1 ROWS ONLY");
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (value != null) {
                    statement.setObject(1, value);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return null;
                    }
                    DerbyRecord record = new DerbyRecord(columns, param.isReadonly());
                    for (DerbyColumn column : columns) {
                        Object data = resultSet.getObject(column.getName());
                        record.putValue(column, ShellDerbyDataUtil.valueStandardization(column, data));
                    }
                    return record;
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> param = (DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ")
                .append(DerbyGeneratorUtil.qualified(schema,
                        this.canonicalObjectName(schema, param.getTableName())));
        try {
            String filter = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                return resultSet.next() ? resultSet.getLong(1) : 0L;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 分页查询记录。
     *
     * @param objectName 表或视图名称
     * @param columns    字段列表
     * @param offset     起始位置
     * @param limit      数量限制
     * @return 记录列表
     */
    public List<Map<String, Object>> selectRecords(String objectName, List<DerbyColumn> columns,
                                                   long offset, int limit) {
        return this.selectRecords(null, this.schema(), objectName, columns, offset, limit, null);
    }

    /**
     * 分页查询记录。
     *
     * @param objectName 表或视图名称
     * @param columns    字段列表
     * @param offset     起始位置
     * @param limit      数量限制
     * @param filter     过滤条件
     * @return 记录列表
     */
    public List<Map<String, Object>> selectRecords(String objectName, List<DerbyColumn> columns,
                                                   long offset, int limit, String filter) {
        return this.selectRecords(null, this.schema(), objectName, columns, offset, limit, filter);
    }

    /**
     * 分页查询指定模式中的记录。
     *
     * @param database   库名称
     * @param schema     模式名称
     * @param objectName 表或视图名称
     * @param columns    字段列表
     * @param offset     起始位置
     * @param limit      数量限制
     * @return 记录列表
     */
    public List<Map<String, Object>> selectRecords(String database, String schema, String objectName,
                                                   List<DerbyColumn> columns, long offset, int limit) {
        return this.selectRecords(database, schema, objectName, columns, offset, limit, null);
    }

    /**
     * 分页查询指定模式中的记录。
     *
     * @param database   库名称
     * @param schema     模式名称
     * @param objectName 表或视图名称
     * @param columns    字段列表
     * @param offset     起始位置
     * @param limit      数量限制
     * @param filter     过滤条件
     * @return 记录列表
     */
    public List<Map<String, Object>> selectRecords(String database, String schema, String objectName,
                                                   List<DerbyColumn> columns, long offset, int limit,
                                                   String filter) {
        if (CollectionUtil.isEmpty(columns)) {
            return List.of();
        }
        schema = this.schemaName(database, schema);
        objectName = this.canonicalObjectName(schema, objectName);
        String columnSql = columns.stream()
                .map(column -> ShellDerbyHelper.quote(column.getName()))
                .collect(java.util.stream.Collectors.joining(", "));
        String sql = "SELECT " + columnSql + " FROM " + DerbyGeneratorUtil.qualified(schema, objectName)
                + whereSql(filter) + " OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        List<Map<String, Object>> records = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (java.sql.PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, Math.max(0L, offset));
                statement.setInt(2, Math.max(0, limit));
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        Map<String, Object> record = new HashMap<>();
                        for (int index = 0; index < columns.size(); index++) {
                            DerbyColumn column = columns.get(index);
                            Object value = resultSet.getObject(index + 1);
                            record.put(column.getName(), ShellDerbyDataUtil.valueStandardization(column, value));
                        }
                        records.add(record);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return records;
    }

    @Override
    public List<DerbyRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> param = (DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        param.setTableName(this.canonicalObjectName(schema, param.getTableName()));
        List<DerbyColumn> columns = param.getColumns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName()));
            param.setColumns(columns);
        }
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(DerbyGeneratorUtil.qualified(schema, param.getTableName()));
        try {
            String filter = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            if (param.hasPageControl()) {
                builder.append(" OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                if (param.hasPageControl()) {
                    statement.setLong(index++, Math.max(0L, param.getStart()));
                    statement.setLong(index, Math.max(0L, param.getLimit()));
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    List<DerbyRecord> records = new ArrayList<>();
                    while (resultSet.next()) {
                        DerbyRecord record = new DerbyRecord(columns, param.isReadonly());
                        for (DerbyColumn column : columns) {
                            Object value = resultSet.getObject(column.getName());
                            record.putValue(column, ShellDerbyDataUtil.valueStandardization(column, value));
                        }
                        records.add(record);
                    }
                    return records;
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordInsertParam<?> param = (DBRecordInsertParam<?>) p;
        if (param == null || CollectionUtil.isEmpty(param.getRecord())) {
            return 0;
        }
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        param.setTableName(this.canonicalObjectName(schema, param.getTableName()));
        String table = DerbyGeneratorUtil.qualified(schema, param.getTableName());
        StringBuilder builder = new StringBuilder("INSERT INTO ")
                .append(table)
                .append(" (");
        try {
            List<DBColumnValue> values = this.insertRecordValues(param.getRecord());
            if (values.isEmpty()) {
                builder = new StringBuilder("INSERT INTO ")
                        .append(table)
                        .append(" DEFAULT VALUES");
            } else {
                builder.append(values.stream().map(item -> DerbyGeneratorUtil.quote(item.column()))
                        .collect(Collectors.joining(", ")));
                builder.append(") VALUES (");
                builder.append(String.join(", ", Collections.nCopies(values.size(), "?")));
                builder.append(')');
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                int index = 1;
                for (DBColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                return this.executeWriteTransaction(connection, () -> {
                    int count = statement.executeUpdate();
                    if (param.getPrimaryKey() != null && param.getPrimaryKey().shouldReturnData()) {
                        param.getPrimaryKey().setReturnData(this.getGeneratedKeys(statement));
                    }
                    return count;
                });
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordUpdateParam<?> param = (DBRecordUpdateParam<?>) p;
        if (param == null || CollectionUtil.isEmpty(param.getUpdateRecord())) {
            return 0;
        }
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        param.setTableName(this.canonicalObjectName(schema, param.getTableName()));
        List<DBColumnValue> values = this.recordValues(param.getUpdateRecord());
        if (values.isEmpty()) {
            return 0;
        }
        StringBuilder builder = new StringBuilder("UPDATE ")
                .append(DerbyGeneratorUtil.qualified(schema, param.getTableName())).append(" SET ");
        builder.append(values.stream().map(item -> DerbyGeneratorUtil.quote(item.column()) + " = ?")
                .collect(java.util.stream.Collectors.joining(", ")));
        List<DBColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new DBColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("Derby update condition is empty");
        }
        builder.append(" WHERE ");
        builder.append(conditions.stream().map(item -> DerbyGeneratorUtil.quote(item.column())
                        + (item.value() == null ? " IS NULL" : " = ?"))
                .collect(Collectors.joining(" AND ")));
        String sql = builder.toString();
        this.printSql(sql);
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (DBColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                for (DBColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        statement.setObject(index++, condition.value());
                    }
                }
                return this.executeWriteTransaction(connection, statement::executeUpdate);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordDeleteParam<?> param = (DBRecordDeleteParam<?>) p;
        if (param == null) {
            return 0;
        }
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        param.setTableName(this.canonicalObjectName(schema, param.getTableName()));
        List<DBColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new DBColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("Derby delete condition is empty");
        }
        StringBuilder builder = new StringBuilder("DELETE FROM ")
                .append(DerbyGeneratorUtil.qualified(schema, param.getTableName())).append(" WHERE ");
        builder.append(conditions.stream().map(item -> DerbyGeneratorUtil.quote(item.column())
                        + (item.value() == null ? " IS NULL" : " = ?"))
                .collect(java.util.stream.Collectors.joining(" AND ")));
        String sql = builder.toString();
        this.printSql(sql);
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (DBColumnValue condition : conditions) {
                    if (condition.value() != null) {
                        statement.setObject(index++, condition.value());
                    }
                }
                return this.executeWriteTransaction(connection, statement::executeUpdate);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * recordValues
     *
     * @param recordData 参数
     * @return 记录
     */
    private List<DBColumnValue> recordValues(DBRecordData recordData) {
        List<DBColumnValue> values = new ArrayList<>();
        for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
            values.add(new DBColumnValue(entry.getKey().getName(),
                    ShellDerbyDataUtil.jdbcValue(entry.getKey(), entry.getValue())));
        }
        return values;
    }

    /**
     * 新增记录
     *
     * @param recordData 参数
     * @return 记录
     */
    private List<DBColumnValue> insertRecordValues(DBRecordData recordData) {
        List<DBColumnValue> values = new ArrayList<>();
        for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
            if (entry.getValue() == null || entry.getKey().isGenerated()) {
                continue;
            }
            values.add(new DBColumnValue(entry.getKey().getName(),
                    ShellDerbyDataUtil.jdbcValue(entry.getKey(), entry.getValue())));
        }
        return values;
    }

    /**
     * DBColumnValue
     *
     * @param column 字段
     * @param value 值
     * @return 结果
     */
    private record DBColumnValue(String column, Object value) {
    }

    /**
     * 在事务中执行记录写入。触发器内部不允许提交，外层提交必须等触发器返回后执行。
     *
     * @param connection 连接
     * @param operation  写入操作
     * @return 受影响行数
     * @throws SQLException SQL异常
     */
    private int executeWriteTransaction(Connection connection, SqlWriteOperation operation)
            throws Exception {
        boolean autoCommit = connection.getAutoCommit();
        if (autoCommit) {
            connection.setAutoCommit(false);
        }
        try {
            int result = operation.execute();
            if (autoCommit) {
                connection.commit();
            }
            return result;
        } catch (Exception ex) {
            if (autoCommit) {
                connection.rollback();
            }
            throw ex;
        } finally {
            if (autoCommit) {
                connection.setAutoCommit(true);
            }
        }
    }

    @FunctionalInterface
    private interface SqlWriteOperation {

        /**
         * 执行
         *
         * @return 处理结果
         * @throws Exception 异常
         */
        int execute() throws Exception;

    }

    // ===== SQL 执行 =====

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return 0;
        }
        Connection connection = null;
        Statement statement = null;
        String oldSchema = null;
        boolean oldAutoCommit = true;
        int result = 0;
        try {
            connection = this.connection();
            oldSchema = connection.getSchema();
            String scope = this.schemaName(database, schema);
            if (!StringUtil.equalsIgnoreCase(oldSchema, scope)) {
                connection.setSchema(scope);
            }
            oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            statement = connection.createStatement();
            for (String sql : sqlList) {
                // Derby JDBC 不接受语句末尾分号，生成器默认带分号，批量执行前统一清理
                result += statement.executeUpdate(DerbyGeneratorUtil.stripSemicolon(sql));
            }
            connection.commit();
            return result;
        } catch (Exception ex) {
            if (connection != null) {
                try {
                    connection.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw new ShellException(ex);
        } finally {
            IOUtil.close(statement);
            this.restoreAutoCommit(connection, oldAutoCommit);
            this.restoreSchema(connection, oldSchema);
        }
    }

    /**
     * 恢复连接当前模式。
     *
     * @param connection 连接
     * @param schema     模式
     */
    private void restoreSchema(Connection connection, String schema) {
        if (connection == null || StringUtil.isBlank(schema)) {
            return;
        }
        try {
            if (!StringUtil.equalsIgnoreCase(connection.getSchema(), schema)) {
                connection.setSchema(schema);
            }
        } catch (SQLException ex) {
            JulLog.warn("Restore derby schema failed: {}", ex.getMessage());
        }
    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 在指定模式中执行单条或脚本 SQL，失败时抛出异常。
    //     *
    //     * @param dbName 模式名称
    //     * @param sql    SQL
    //     */
    //    public void executeSqlSimple(String dbName, String sql) {
    //        this.executeSqlSimple(null, dbName, sql);
    //    }

    /**
     * 执行单条SQL
     *
     * @param sql SQL
     * @return 执行结果
     */
    public ShellDerbyExecuteResult executeSingleSql(String sql) {
        DBQueryResults<ShellDerbyExecuteResult> results =
                (DBQueryResults<ShellDerbyExecuteResult>) this.executeSql(null, this.schema(), sql);
        return this.firstExecuteResult(results);
    }

    @Override
    public ShellDerbyExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellDerbyExecuteResult> results =
                (DBQueryResults<ShellDerbyExecuteResult>) this.executeSql(dbName, schema, sql);
        return this.firstExecuteResult(results);
    }

    /**
     * firstExecuteResult
     *
     * @param results 参数
     * @return 结果
     */
    private ShellDerbyExecuteResult firstExecuteResult(DBQueryResults<ShellDerbyExecuteResult> results) {
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (ShellDerbyExecuteResult result : results.getResults()) {
            if (result.isSuccess()) {
                return result;
            }
        }
        return results.getResults().getFirst();
    }

    /**
     * intIfInRange
     *
     * @param value 值
     * @return 结果
     */
    private static Integer intIfInRange(Object value) {
        if (!(value instanceof Number number)) {
            return null;
        }
        long result = number.longValue();
        return result < Integer.MIN_VALUE || result > Integer.MAX_VALUE
                ? null : (int) result;
    }

    //    public DBQueryResults<ShellDerbyExecuteResult> executeSql(String sql) {
    //        return this.executeSql(this.schema(), sql);
    //    }

    @Override
    public DBQueryResults<ShellDerbyExecuteResult> executeSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellDerbyExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        String oldSchema = null;
        boolean oldAutoCommit = true;
        boolean transactional = true;
        boolean failed = false;
        String failedSql = null;
        try {
            this.printSql(sql);
            List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
            schema = this.schemaName(dbName, schema);
            connection = this.connection(dbName, schema);
            oldSchema = connection.getSchema();
            if (!StringUtil.equalsIgnoreCase(oldSchema, schema)) {
                connection.setSchema(schema);
            }
            oldAutoCommit = connection.getAutoCommit();
            transactional = oldAutoCommit
                    && sqlList.stream().noneMatch(ShellDerbyHelper::isTransactionControl);
            if (transactional) {
                connection.setAutoCommit(false);
            }
            statement = connection.createStatement();
            for (String execSql : sqlList) {
                failedSql = execSql;
                ShellDerbyExecuteResult result = new ShellDerbyExecuteResult();
                result.setContent(execSql);
                long startTime = System.nanoTime();
                try {
                    String transactionCommand = ShellDerbyHelper.transactionCommand(execSql);
                    if ("BEGIN".equals(transactionCommand)) {
                        connection.setAutoCommit(false);
                    } else if ("COMMIT".equals(transactionCommand) || "END".equals(transactionCommand)) {
                        connection.commit();
                        connection.setAutoCommit(true);
                        this.savepoints.clear();
                    } else if ("ROLLBACK".equals(transactionCommand)) {
                        connection.rollback();
                        connection.setAutoCommit(true);
                        this.savepoints.clear();
                    } else if ("SAVEPOINT".equals(transactionCommand)
                            || "ROLLBACK_TO".equals(transactionCommand)
                            || "RELEASE".equals(transactionCommand)) {
                        if (connection.getAutoCommit()) {
                            connection.setAutoCommit(false);
                        }
                        this.handleSavepoint(connection, transactionCommand, execSql);
                    } else {
                        boolean hasResult = statement.execute(execSql);
                        if (hasResult) {
                            try (ResultSet resultSet = statement.getResultSet()) {
                                result.parseResult(resultSet, connection, this.isReadonly());
                                for (DerbyColumn column : result.getColumns()) {
                                    if (StringUtil.isBlank(column.getDbName())) {
                                        column.setDbName(schema);
                                    }
                                }
                                this.enrichExecuteResult(result, execSql, schema);
                            }
                        } else {
                            result.setUpdateCount(Math.max(0, statement.getUpdateCount()));
                        }
                    }
                    result.setSuccess(true);
                } finally {
                    result.setUsed(System.nanoTime() - startTime);
                }
                results.addResult(result);
                failedSql = null;
            }
            if (transactional) {
                connection.commit();
            }
        } catch (Exception ex) {
            failed = true;
            try {
                if (connection != null && !connection.getAutoCommit()) {
                    connection.rollback();
                }
            } catch (SQLException ignored) {
            }
            String message = ex.getMessage();
            if (failedSql != null) {
                message = message + " [SQL: " + failedSql + "]";
            }
            results.parseError(new RuntimeException(message, ex));
        } finally {
            IOUtil.close(statement);
            if (failed) {
                this.restoreAutoCommit(connection, true);
            } else if (transactional) {
                this.restoreAutoCommit(connection, oldAutoCommit);
            }
            this.restoreSchema(connection, oldSchema);
        }
        return results;
    }

    /**
     * 补充查询结果的可编辑信息
     *
     * @param result 查询结果
     * @param sql    SQL
     * @param schema 参数
     */
    private void enrichExecuteResult(ShellDerbyExecuteResult result, String sql, String schema) {
        result.setFullColumn(new DBBaseSqlParser(sql, this.getDialect()).isFullColumn(sql));
        String tableName = result.tableName();
        if (StringUtil.isBlank(tableName)) {
            return;
        }
        try {
            // 只有真实表才允许按主键编辑，视图字段不参与可编辑判定。
            if (this.selectTableSimple(this.tableParam(null, schema, tableName, false)) == null) {
                return;
            }
            List<DerbyColumn> tableColumns = this.selectColumns(
                    new DBColumnSelectParam(null, schema, tableName));
            result.enrichColumns(tableColumns);
        } catch (Exception ex) {
            JulLog.warn("Failed to enrich Derby query result columns: {}", ex.getMessage());
        }
    }

    @Override
    public DBRawQueryResults executeSqlRaw(String name, String sql) throws Exception {
        return this.executeSqlRaw(sql);
    }

    @Override
    public DBRawQueryResults executeSqlRaw(String sql) throws Exception {
        DBRawQueryResults results = new DBRawQueryResults();
        Connection connection = null;
        boolean oldAutoCommit = true;
        boolean transactional = true;
        boolean failed = false;
        try {
            this.printSql(sql);
            List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
            connection = this.connection();
            oldAutoCommit = connection.getAutoCommit();
            transactional = oldAutoCommit
                    && sqlList.stream().noneMatch(ShellDerbyHelper::isTransactionControl);
            if (transactional) {
                connection.setAutoCommit(false);
            }
            for (String execSql : sqlList) {
                Statement statement = connection.createStatement();
                String transactionCommand = ShellDerbyHelper.transactionCommand(execSql);
                if ("BEGIN".equals(transactionCommand)) {
                    connection.setAutoCommit(false);
                    statement.close();
                } else if ("COMMIT".equals(transactionCommand) || "END".equals(transactionCommand)) {
                    connection.commit();
                    connection.setAutoCommit(true);
                    this.savepoints.clear();
                    statement.close();
                } else if ("ROLLBACK".equals(transactionCommand)) {
                    connection.rollback();
                    connection.setAutoCommit(true);
                    this.savepoints.clear();
                    statement.close();
                } else if ("SAVEPOINT".equals(transactionCommand)
                        || "ROLLBACK_TO".equals(transactionCommand)
                        || "RELEASE".equals(transactionCommand)) {
                    if (connection.getAutoCommit()) {
                        connection.setAutoCommit(false);
                    }
                    this.handleSavepoint(connection, transactionCommand, execSql);
                    statement.close();
                } else {
                    boolean hasResult = statement.execute(execSql);
                    results.add(statement, hasResult ? statement.getResultSet() : null);
                }
            }
            if (transactional) {
                connection.commit();
            }
            return results;
        } catch (Exception ex) {
            failed = true;
            results.close();
            if (connection != null && !connection.getAutoCommit()) {
                connection.rollback();
            }
            throw ex;
        } finally {
            if (failed) {
                this.restoreAutoCommit(connection, true);
            } else if (transactional) {
                this.restoreAutoCommit(connection, oldAutoCommit);
            }
        }
    }

    // 旧实现：executeSqlSimple(String) 是契约入口 executeSqlSimple(database, schema, sql) 的便捷重载，已删除，
    // 内部调用统一显式传入 (null, this.schema())，原文注释保留待清理
//    /**
//     * 执行单条或脚本 SQL，失败时抛出异常。
//     *
//     * @param sql SQL
//     */
//    public void executeSqlSimple(String sql) {
//        DBQueryResults<ShellDerbyExecuteResult> results =
//                (DBQueryResults<ShellDerbyExecuteResult>) this.executeSql(null, this.schema(), sql);
//        if (!results.isSuccess()) {
//            throw new ShellException(results.getErrMsg());
//        }
//    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        DBQueryResults<ShellDerbyExecuteResult> results =
                this.executeSql(database, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    @Override
    public DBQueryResults<ShellDerbyExecuteResult> explainSql(String database, String schema, String sql) {
        String scope = this.schemaName(database, schema);
        DBQueryResults<ShellDerbyExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            // Derby 不支持 EXPLAIN PLAN FOR，使用运行时统计获取执行计划
            String target = statement.trim()
                    .replaceFirst("(?is)^EXPLAIN\\s+PLAN\\s+FOR\\s+", "")
                    .replaceFirst("(?is)^EXPLAIN\\s+", "");
            ShellDerbyExecuteResult result = new ShellDerbyExecuteResult();
            result.setContent(statement);
            long startTime = System.nanoTime();
            try {
                String plan = this.runtimeStatistics(scope, target);
                DerbyColumn column = new DerbyColumn("RUNTIMESTATISTICS");
                column.setType("VARCHAR");
                column.setSize(32672);
                column.setPosition(1);
                column.setDbName(scope);
                DBColumns<DerbyColumn> columns = new DBColumns<>();
                columns.add(column);
                DerbyRecord record = new DerbyRecord(columns, true);
                record.putValue(column, plan);
                result.setColumns(columns);
                List<DerbyRecord> records = new ArrayList<>();
                records.add(record);
                result.setRecords(records);
                result.setSuccess(true);
                results.addResult(result);
            } catch (Exception ex) {
                result.setSuccess(false);
                result.setMsg(ex.getMessage());
                result.setUsed(System.nanoTime() - startTime);
                results.parseError(ex);
                break;
            } finally {
                result.setUsed(System.nanoTime() - startTime);
            }
        }
        return results;
    }

    /**
     * 通过 Derby 运行时统计获取语句执行计划。
     *
     * @param schema 模式
     * @param sql    需要分析的语句
     * @return 执行计划文本
     * @throws Exception 异常
     */
    private String runtimeStatistics(String schema, String sql) throws Exception {
        Connection connection = this.connection();
        String oldSchema = null;
        try {
            oldSchema = connection.getSchema();
            if (StringUtil.isNotBlank(schema) && !StringUtil.equalsIgnoreCase(oldSchema, schema)) {
                connection.setSchema(schema);
            }
            try (Statement statement = connection.createStatement()) {
                statement.execute("CALL SYSCS_UTIL.SYSCS_SET_RUNTIMESTATISTICS(1)");
                try {
                    try (Statement targetStatement = connection.createStatement()) {
                        boolean hasResult = targetStatement.execute(sql);
                        if (hasResult) {
                            try (ResultSet resultSet = targetStatement.getResultSet()) {
                                while (resultSet.next()) {
                                    // 消费结果集，确保语句完整执行
                                }
                            }
                        }
                    }
                    try (Statement statStatement = connection.createStatement();
                         ResultSet resultSet = statStatement.executeQuery(
                                 "VALUES SYSCS_UTIL.SYSCS_GET_RUNTIMESTATISTICS()")) {
                        return resultSet.next() ? resultSet.getString(1) : null;
                    }
                } finally {
                    try {
                        statement.execute("CALL SYSCS_UTIL.SYSCS_SET_RUNTIMESTATISTICS(0)");
                    } catch (Exception ignore) {
                        // 关闭统计开关失败不影响已获取的执行计划
                    }
                }
            }
        } finally {
            this.restoreSchema(connection, oldSchema);
        }
    }

    /**
     * 查询对象
     *
     * @param sql SQL 语句
     * @return 结果
     */
    private String queryString(String sql) {
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * restoreAutoCommit
     *
     * @param connection 连接
     * @param autoCommit 参数
     */
    private void restoreAutoCommit(Connection connection, boolean autoCommit) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException ex) {
            JulLog.warn("Restore derby auto commit failed", ex);
        }
    }

    /**
     * registerStateListener
     */
    private void registerStateListener() {
        if (!this.stateListenerRegistered) {
            this.addStateListener(this.stateListener);
            this.stateListenerRegistered = true;
        }
    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        }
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
        try {
            return this.connection().getMetaData().getDatabaseProductName();
        } catch (Exception ex) {
            return "Apache Derby";
        }
    }

    @Override
    public String selectVersion() {
        try {
            return this.connection().getMetaData().getDatabaseProductVersion();
        } catch (Exception ex) {
            return this.queryString("VALUES SYSCS_UTIL.SYSCS_GET_DATABASE_PROPERTY('derby.database.version')");
        }
    }

    // ===== 特性 =====

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        // Derby 不支持会话级外键检查开关，外键约束始终生效。
        JulLog.debug("Derby does not support toggling foreign key checks, requested enabled={}", enabled);
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        if (param == null || !(param.getProcedure() instanceof DerbyRoutine procedure)) {
            throw new IllegalArgumentException("Derby requires a routine to create a procedure");
        }
        procedure.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.doCreateFunction(procedure);
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        if (param == null || !(param.getProcedure() instanceof DerbyRoutine procedure)) {
            throw new IllegalArgumentException("Derby requires a routine to alter a procedure");
        }
        procedure.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.alterFunction(procedure.getName(), procedure);
    }

    @Override
    public void renameProcedure(DBRenameParam entry) {
        String scope = this.schemaName(entry.getDbName(), entry.getSchema());
        this.renameFunctionInternal(scope, entry.getName(), entry.getNewName());
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return feature == DBFeature.CHECK;
    }


    /**
     * 查询表的 TABLEID。
     *
     * @param schema 模式
     * @param tableName 表名
     * @return 表ID
     */
    private String tableId(String schema, String tableName) {
        if (StringUtil.isBlank(tableName)) {
            return null;
        }
        String sql = """
                SELECT T.TABLEID FROM SYS.SYSTABLES T
                JOIN SYS.SYSSCHEMAS S ON T.SCHEMAID = S.SCHEMAID
                WHERE UPPER(S.SCHEMANAME) = UPPER(?) AND UPPER(T.TABLENAME) = UPPER(?)
                """;
        try (PreparedStatement statement = this.connection().prepareStatement(sql)) {
            statement.setString(1, this.schemaName(schema));
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        } catch (Exception ex) {
            JulLog.debug("Load derby table id failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 查询表字段序号与名称映射。
     *
     * @param tableId 表ID
     * @return 序号到字段名映射
     */
    private Map<Integer, String> columnNumbers(String tableId) {
        Map<Integer, String> columns = new LinkedHashMap<>();
        if (StringUtil.isBlank(tableId)) {
            return columns;
        }
        String sql = "SELECT COLUMNNUMBER, COLUMNNAME FROM SYS.SYSCOLUMNS WHERE REFERENCEID = ? ORDER BY COLUMNNUMBER";
        try (PreparedStatement statement = this.connection().prepareStatement(sql)) {
            statement.setString(1, tableId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    columns.put(resultSet.getInt(1), resultSet.getString(2));
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load derby column numbers failed: {}", ex.getMessage());
        }
        return columns;
    }

    /**
     * 解析索引/键描述符中的字段序号。
     *
     * @param descriptor    描述符，形如 UNIQUE BTREE (1, 2)
     * @param columnNumbers 序号与字段映射
     * @return 字段名列表
     */
    private static List<String> descriptorColumns(String descriptor, Map<Integer, String> columnNumbers) {
        List<String> columns = new ArrayList<>();
        if (StringUtil.isBlank(descriptor)) {
            return columns;
        }
        int left = descriptor.lastIndexOf('(');
        int right = descriptor.lastIndexOf(')');
        if (left < 0 || right <= left) {
            return columns;
        }
        String content = descriptor.substring(left + 1, right);
        for (String item : content.split(",")) {
            String value = item.trim();
            int end = 0;
            while (end < value.length() && Character.isDigit(value.charAt(end))) {
                end++;
            }
            if (end == 0) {
                continue;
            }
            try {
                int number = Integer.parseInt(value.substring(0, end));
                String name = columnNumbers.get(number);
                if (StringUtil.isNotBlank(name)) {
                    columns.add(name);
                }
            } catch (NumberFormatException ignore) {
            }
        }
        return columns;
    }

    /**
     * 判断是否为 Derby 自动生成的系统约束名（形如 SQL0000000081-xxxx）。
     *
     * @param name 约束名
     * @return 是否系统约束名
     */
    private static boolean isSystemConstraintName(String name) {
        return StringUtil.isBlank(name)
                || name.toUpperCase(Locale.ROOT).matches("SQL\\d+-[0-9A-F-]+")
                || name.toUpperCase(Locale.ROOT).matches("CONSTRAINT_[0-9A-F]+");
    }

    /**
     * 去除最外层成对括号。
     *
     * @param value 文本
     * @return 结果
     */
    private static String stripOuterParens(String value) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        while (text.startsWith("(") && text.endsWith(")") && text.length() > 1) {
            int depth = 0;
            boolean wrapped = true;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                    if (depth == 0 && i < text.length() - 1) {
                        wrapped = false;
                        break;
                    }
                }
            }
            if (!wrapped || depth != 0) {
                break;
            }
            text = text.substring(1, text.length() - 1).trim();
        }
        return text;
    }

    /**
     * 根据系统目录重建 CREATE TABLE 定义。
     *
     * @param schema    模式
     * @param tableName 表名
     * @return 建表SQL
     */
    private String buildTableCreateSql(String schema, String tableName) {
        String tableId = this.tableId(schema, tableName);
        if (tableId == null) {
            return null;
        }
        List<DerbyColumn> columns = this.selectColumns(new DBColumnSelectParam(null, schema, tableName));
        List<String> definitions = new ArrayList<>();
        for (DerbyColumn column : columns) {
            DerbyColumn copy = new DerbyColumn();
            copy.setName(column.getName());
            copy.setType(column.getType());
            copy.setSize(column.getSize());
            copy.setDigits(column.getDigits());
            copy.setNullable(column.isNullable());
            copy.setDefaultValue(column.getDefaultValue());
            copy.setAutoIncrement(column.isAutoIncrement());
            copy.setIdentityStart(column.getIdentityStart());
            copy.setIdentityIncrement(column.getIdentityIncrement());
            copy.setGenerated(column.isGenerated());
            copy.setGeneratedExpression(column.getGeneratedExpression());
            copy.normalizeGeneratedAttributes();
            definitions.add("  " + DerbyTableCreateSqlGenerator.columnDefinition(copy));
        }
        definitions.addAll(this.catalogConstraints(tableId, columns));
        StringBuilder sql = new StringBuilder("CREATE TABLE ")
                .append(DerbyGeneratorUtil.qualified(schema, tableName)).append(" (\n")
                .append(String.join(",\n", definitions)).append("\n)");
        return sql.toString();
    }

    /**
     * 从系统目录读取表约束定义。
     *
     * @param tableId 表ID
     * @param columns 字段列表
     * @return 约束定义列表
     */
    private List<String> catalogConstraints(String tableId, List<DerbyColumn> columns) {
        List<String> definitions = new ArrayList<>();
        Map<Integer, String> columnNumbers = this.columnNumbers(tableId);
        try {
            Connection connection = this.connection();
            // 主键与唯一约束
            String keySql = """
                    SELECT C.CONSTRAINTNAME, C.TYPE, CG.DESCRIPTOR
                    FROM SYS.SYSCONSTRAINTS C
                    JOIN SYS.SYSKEYS K ON K.CONSTRAINTID = C.CONSTRAINTID
                    JOIN SYS.SYSCONGLOMERATES CG ON CG.CONGLOMERATEID = K.CONGLOMERATEID
                    WHERE C.TABLEID = ? AND C.TYPE IN ('P','U')
                    ORDER BY C.TYPE, C.CONSTRAINTNAME
                    """;
            try (PreparedStatement statement = connection.prepareStatement(keySql)) {
                statement.setString(1, tableId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        List<String> cols = descriptorColumns(resultSet.getString(3), columnNumbers);
                        if (cols.isEmpty()) {
                            continue;
                        }
                        String keyword = "P".equalsIgnoreCase(resultSet.getString(2))
                                ? "PRIMARY KEY" : "UNIQUE";
                        String constraintName = resultSet.getString(1);
                        definitions.add((isSystemConstraintName(constraintName) ? ""
                                : "CONSTRAINT " + DerbyGeneratorUtil.quote(constraintName) + " ")
                                + keyword + " (" + quoteJoin(cols) + ")");
                    }
                }
            }
            // 检查约束
            String checkSql = """
                    SELECT C.CONSTRAINTNAME, CK.CHECKDEFINITION
                    FROM SYS.SYSCONSTRAINTS C
                    JOIN SYS.SYSCHECKS CK ON CK.CONSTRAINTID = C.CONSTRAINTID
                    WHERE C.TABLEID = ? AND C.TYPE = 'C'
                    ORDER BY C.CONSTRAINTNAME
                    """;
            try (PreparedStatement statement = connection.prepareStatement(checkSql)) {
                statement.setString(1, tableId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String checkName = resultSet.getString(1);
                        definitions.add((isSystemConstraintName(checkName) ? ""
                                : "CONSTRAINT " + DerbyGeneratorUtil.quote(checkName) + " ")
                                + "CHECK (" + stripOuterParens(resultSet.getString(2)) + ")");
                    }
                }
            }
            // 外键约束
            String fkSql = """
                    SELECT C.CONSTRAINTNAME, FK.DELETERULE, FK.UPDATERULE,
                           FKG.DESCRIPTOR, PT.TABLENAME, PS.SCHEMANAME, PT.TABLEID, PKG.DESCRIPTOR
                    FROM SYS.SYSCONSTRAINTS C
                    JOIN SYS.SYSFOREIGNKEYS FK ON FK.CONSTRAINTID = C.CONSTRAINTID
                    JOIN SYS.SYSCONGLOMERATES FKG ON FKG.CONGLOMERATEID = FK.CONGLOMERATEID
                    JOIN SYS.SYSCONSTRAINTS PKC ON PKC.CONSTRAINTID = FK.KEYCONSTRAINTID
                    JOIN SYS.SYSTABLES PT ON PT.TABLEID = PKC.TABLEID
                    JOIN SYS.SYSSCHEMAS PS ON PT.SCHEMAID = PS.SCHEMAID
                    JOIN SYS.SYSKEYS PK ON PK.CONSTRAINTID = PKC.CONSTRAINTID
                    JOIN SYS.SYSCONGLOMERATES PKG ON PKG.CONGLOMERATEID = PK.CONGLOMERATEID
                    WHERE C.TABLEID = ? AND C.TYPE = 'F'
                    ORDER BY C.CONSTRAINTNAME
                    """;
            Map<String, Map<Integer, String>> refColumns = new HashMap<>();
            try (PreparedStatement statement = connection.prepareStatement(fkSql)) {
                statement.setString(1, tableId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        List<String> cols = descriptorColumns(resultSet.getString(4), columnNumbers);
                        String refTableId = resultSet.getString(7);
                        Map<Integer, String> refMap = refColumns.computeIfAbsent(refTableId,
                                this::columnNumbers);
                        List<String> refCols = descriptorColumns(resultSet.getString(8), refMap);
                        if (cols.isEmpty()) {
                            continue;
                        }
                        StringBuilder def = new StringBuilder("CONSTRAINT ")
                                .append(DerbyGeneratorUtil.quote(resultSet.getString(1)))
                                .append(" FOREIGN KEY (").append(quoteJoin(cols)).append(") REFERENCES ")
                                .append(DerbyGeneratorUtil.qualified(resultSet.getString(6), resultSet.getString(5)))
                                .append(" (").append(quoteJoin(refCols)).append(")");
                        String deleteRule = foreignKeyRule(resultSet.getString(2));
                        if (deleteRule != null) {
                            def.append(" ON DELETE ").append(deleteRule);
                        }
                        String updateRule = foreignKeyRule(resultSet.getString(3));
                        if (updateRule != null) {
                            def.append(" ON UPDATE ").append(updateRule);
                        }
                        definitions.add(def.toString());
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load derby constraints failed: {}", ex.getMessage());
        }
        return definitions;
    }

    /**
     * 拼接带引号的字段列表。
     *
     * @param columns 字段名
     * @return SQL片段
     */
    private static String quoteJoin(List<String> columns) {
        return columns.stream().map(DerbyGeneratorUtil::quote).collect(Collectors.joining(", "));
    }

    /**
     * 外键规则码转换为 SQL 关键字。
     *
     * @param code 规则码 R/C/S/U
     * @return 规则，默认规则返回 null
     */
    private static String foreignKeyRule(String code) {
        if (StringUtil.isBlank(code)) {
            return null;
        }
        return switch (code.trim().toUpperCase(Locale.ROOT)) {
            case "C" -> "CASCADE";
            case "S" -> "RESTRICT";
            case "U" -> "SET NULL";
            default -> null;
        };
    }

}
