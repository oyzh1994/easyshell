package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.hsqldb.object.HsqldbCheck;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumnDefinitionParser;
import cn.oyzh.easyshell.hsqldb.object.HsqldbDatabase;
import cn.oyzh.easyshell.hsqldb.object.HsqldbForeignKey;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.generator.routine.HsqldbRoutineSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.sequence.HsqldbSequenceSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.table.HsqldbTableAlertSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.table.HsqldbTableCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.view.HsqldbViewAlertSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.view.HsqldbViewCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbIndex;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecordPrimaryKey;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutineParam;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSchema;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.easyshell.hsqldb.object.HsqldbViewUpdateMapping;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbExecuteResult;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbColumnUtil;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbDataUtil;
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
 * Hsqldb 数据库客户端。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbClient implements ShellBaseClient, DBClient {

    // ===== 连接与属性 =====

    /**
     * ShellHsqldbClient
     *
     * @param shellConnect 参数
     */
    public ShellHsqldbClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public String scopeOf(String database, String schema) {
        return this.schemaName(database, schema);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.HSQLDB;
    }

    @Override
    public ShellHsqldbConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellHsqldbConnManager();
            this.connManager.setConfig(ShellHsqldbHelper.connConfig(this.shellConnect));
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
     * 获取 Hsqldb 连接配置。
     *
     * @return 连接配置
     */
    public ShellHsqldbConnConfig hsqldbConfig() {
        return this.getConnManager().hsqldbConfig();
    }

    /**
     * 获取当前默认数据库名称。HSQLDB 为单库：文件模式为文件名（不含 .script 后缀），
     * 内存模式为库名，远程模式为 database 字段。
     *
     * @return 默认数据库名称
     */
    public String defaultDatabaseName() {
        ShellHsqldbConnConfig config = this.hsqldbConfig();
        if (config.isTcpMode()) {
            return StringUtil.blankToDefault(config.getDatabase(), "PUBLIC");
        }
        if (config.isMemMode()) {
            return StringUtil.blankToDefault(config.getHost(), "mem");
        }
        Path file = config.resolveFilePath();
        return file.getFileName().toString();
    }

    /**
     * 获取数据库名称。
     * <p>Hsqldb 为单库，未显式指定时使用连接对应的默认库。</p>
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
            JulLog.warn("Hsqldb client close error", ex);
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
        ShellHsqldbColumnUtil.init();
        this.registerStateListener();
        this.state.set(ShellConnState.CONNECTING);
        try {
            this.getConnManager().setConnectTimeout(Math.max(1, timeout / 1000));
            Connection connection = this.connection();
            if (connection == null || !connection.isValid(Math.max(1, timeout / 1000))) {
                throw new ShellException("Hsqldb connection is invalid");
            }
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            IOUtil.close(this.connManager);
            this.connManager = null;
            JulLog.warn("Hsqldb client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<HsqldbDatabase> selectDatabases() {
        return List.of(this.database(this.defaultDatabaseName()));
    }

    /**
     * 查询指定模式。
     *
     * @param name 模式名称
     * @return 模式；不存在时返回 null
     */
    public HsqldbSchema findSchema(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return this.<HsqldbSchema>selectSchemas(null).stream()
                .filter(schema -> StringUtil.equalsIgnoreCase(schema.getName(), name))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<HsqldbSchema> selectSchemas(String database) {
        String sql = """
                SELECT SCHEMA_NAME, SCHEMA_OWNER
                FROM INFORMATION_SCHEMA.SCHEMATA
                ORDER BY SCHEMA_NAME
                """;
        List<HsqldbSchema> schemas = new ArrayList<>();
        try {
            Connection connection = this.connection(database);
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    HsqldbSchema schema = new HsqldbSchema();
                    schema.setName(resultSet.getString("SCHEMA_NAME"));
                    schema.setOwner(resultSet.getString("SCHEMA_OWNER"));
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
//     * 获取Hsqldb数据库与连接信息。
//     *
//     * @return 数据库信息
//     */
//    public HsqldbDatabase database() {
//        return this.database(this.defaultDatabaseName());
//    }

    // 旧实现：databases() 与契约入口 selectDatabases() 完全重复，已并入 selectDatabases()，原文注释保留待清理
//    /**
//     * 查询数据库列表。Hsqldb 单库固定返回当前默认库。
//     *
//     * @return 数据库列表
//     */
//    public List<HsqldbDatabase> databases() {
//        return List.of(this.database(this.defaultDatabaseName()));
//    }

    @Override
    public HsqldbDatabase database(String dbName) {
        try {
            ShellHsqldbConnConfig config = this.hsqldbConfig();
            HsqldbDatabase database = new HsqldbDatabase();
            database.setName(StringUtil.blankToDefault(dbName, this.defaultDatabaseName()));
            database.setVersion(this.selectVersion());
            database.setProduct(this.selectProduct());
            database.setUser(StringUtil.blankToDefault(config.getUser(), "SA"));
            database.setSchema(this.schema());
            database.setReadOnly(this.isReadonly() || config.isReadOnly());
            if (config.isFileMode()) {
                Path actual = config.actualFilePath();
                database.setFilePath(actual.toString());
                database.setFileSize(Files.exists(actual) ? Files.size(actual) : 0L);
            } else if (config.isMemMode()) {
                database.setFilePath("mem:" + config.getHost());
            } else {
                String host = config.getHost() + (config.getPort() != null ? ":" + config.getPort() : "");
                database.setFilePath((config.isUseSSL() ? "hsqls://" : "hsql://") + host + "/" + config.getDatabase());
            }
            try {
                database.setIsolationLevel(this.isolationLevelName(this.connection()));
            } catch (Exception ignored) {
                database.setIsolationLevel("READ COMMITTED");
            }
            return database;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 将 JDBC 事务隔离级别转换为名称。
     *
     * @param connection 连接
     * @return 隔离级别名称
     */
    private String isolationLevelName(Connection connection) {
        try {
            int level = connection.getTransactionIsolation();
            return switch (level) {
                case Connection.TRANSACTION_READ_UNCOMMITTED -> "READ UNCOMMITTED";
                case Connection.TRANSACTION_READ_COMMITTED -> "READ COMMITTED";
                case Connection.TRANSACTION_REPEATABLE_READ -> "REPEATABLE READ";
                case Connection.TRANSACTION_SERIALIZABLE -> "SERIALIZABLE";
                default -> "READ COMMITTED";
            };
        } catch (Exception ex) {
            return "READ COMMITTED";
        }
    }

    /**
     * 获取当前默认模式名称。
     * <p>Hsqldb 的对象归属模式层级，默认模式固定为 PUBLIC。</p>
     *
     * @return 默认模式名称
     */
    public String schema() {
        return "PUBLIC";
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
    public HsqldbSchema schema(String dbName, String schema) {
        return this.<HsqldbSchema>selectSchemas(dbName).stream()
                .filter(s -> StringUtil.equalsIgnoreCase(s.getName(), schema))
                .findFirst()
                .orElse(null);
    }

    @Override
    public DBSchema newSchema() {
        return new HsqldbSchema();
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
        return this.hsqldbConfig() == null ? null : this.hsqldbConfig().getUser();
    }

    @Override
    public boolean existSchema(String database, String schema) {
        return this.findSchema(schema) != null;
    }

    @Override
    public void createSchema(DBSchema schema) {
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            throw new IllegalArgumentException("Hsqldb schema name is empty");
        }
        this.executeSqlSimple(null, this.schema(), "CREATE SCHEMA " + HsqldbGeneratorUtil.quote(schema.getName().trim()));
    }

    // 旧实现：createSchema(String) 是契约入口的便捷重载（额外返回新对象），已降为私有辅助，调用方统一走 createSchema(DBSchema)
//    /**
//     * 创建模式。
//     *
//     * @param name 模式名称
//     * @return 新模式
//     */
//    public HsqldbSchema createSchema(String name) {
//        if (StringUtil.isBlank(name)) {
//            throw new IllegalArgumentException("Hsqldb schema name is empty");
//        }
//        this.executeSqlSimple("CREATE SCHEMA " + HsqldbGeneratorUtil.quote(name.trim()));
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
            throw new IllegalArgumentException("Hsqldb schema name is empty");
        }
        if (StringUtil.equalsIgnoreCase(originalName, targetName)) {
            return;
        }
        this.executeSqlSimple(null, this.schema(), "ALTER SCHEMA " + HsqldbGeneratorUtil.quote(originalName)
                + " RENAME TO " + HsqldbGeneratorUtil.quote(targetName.trim()));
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
        throw new ShellException("Hsqldb does not support dropping databases via a database connection");
    }

    private final ShellConnect shellConnect;

    private ShellHsqldbConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =

            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    @Override
    public boolean dropSchema(String dbName, String schema) {
        String name = this.schemaName(dbName, schema);
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Hsqldb schema name is empty");
        }
        this.executeSqlSimple(null, this.schema(), "DROP SCHEMA " + HsqldbGeneratorUtil.quote(name) + " CASCADE");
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
//            throw new IllegalArgumentException("Hsqldb schema name is empty");
//        }
//        this.executeSqlSimple("DROP SCHEMA " + HsqldbGeneratorUtil.quote(name) + " CASCADE");
//    }

    /**
     * 查询数据库名称列表。Hsqldb 单库固定返回当前默认库。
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
    //    public HsqldbTable selectTable(String tableName) {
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
    //    public HsqldbTable selectTableSimple(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(null, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        param.setTableName(tableName);
    //        return this.selectTable(param);
    //    }

    @Override
    public HsqldbTable selectTable(DBTableSelectParam entry) {
        DBTableSelectParam selectParam = new DBTableSelectParam(entry.getDbName(), entry.getSchema());
        selectParam.setTableName(entry.getTableName());
        selectParam.setFull(entry.isFull());
        List<HsqldbTable> tables = this.selectTables(selectParam);
        HsqldbTable table = tables.stream()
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
    //    public List<HsqldbTable> selectTablesSimple(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectTables(param);
    //    }

    @Override
    public List<HsqldbTable> selectTables(DBTableSelectParam entry) {
        String schema = this.schemaName(entry.getDbName(), entry.getSchema());
        String sql = """
                SELECT
                    T.TABLE_NAME, ST.REMARKS
                FROM
                    INFORMATION_SCHEMA.TABLES T
                LEFT JOIN
                    INFORMATION_SCHEMA.SYSTEM_TABLES ST
                    ON ST.TABLE_SCHEM = T.TABLE_SCHEMA AND ST.TABLE_NAME = T.TABLE_NAME
                WHERE
                    UPPER(T.TABLE_SCHEMA) = UPPER(?)
                AND
                    T.TABLE_TYPE = 'BASE TABLE'
                ORDER BY
                    T.TABLE_NAME
                """;
        List<HsqldbTable> tables = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String tableName = resultSet.getString("TABLE_NAME");
                        if (StringUtil.isNotBlank(entry.getTableName())
                                && !StringUtil.equalsIgnoreCase(tableName, entry.getTableName())) {
                            continue;
                        }
                        HsqldbTable table = new HsqldbTable();
                        table.setSchema(schema);
                        table.setName(tableName);
                        table.setComment(StringUtil.blankToDefault(resultSet.getString("REMARKS"), null));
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
        DBTableCreateParam<HsqldbTable> param = (DBTableCreateParam<HsqldbTable>) p;
        HsqldbTable table = param.getTable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        if (StringUtil.isBlank(table.getSchema())) {
            table.setSchema(schema);
        }
        List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, HsqldbTableCreateSqlGenerator.class);
        for (String sql : sqlList) {
            this.executeSqlSimple(null, this.schema(), sql);
        }
        for (String commentSql : HsqldbTableCreateSqlGenerator.commentSql(
                schema, table.getName(), table.getComment(), param.getColumns())) {
            this.executeSqlSimple(null, this.schema(), commentSql);
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        HsqldbTable target = (HsqldbTable) param.getTable();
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
        HsqldbTable source = this.selectTable(this.tableParam(null, schema, originalName));
        if (source == null) {
            throw new IllegalArgumentException("Hsqldb table does not exist: " + originalName);
        }
        // 生成器以源表对象承载原状、以参数承载目标状，此处按该契约组装。
        // 选项面板的「表级约束」也要随保存落库：先把库中现存约束写入原始快照，
        // 再写入界面目标值，生成器据此产出 DROP/ADD CONSTRAINT。
        String originalConstraints = this.tableConstraints(
                schema, originalName, target.getConstraints());
        source.originalData().put("constraints", StringUtil.blankToDefault(originalConstraints, null));
        source.setConstraints(target.getConstraints());
        DBTableAlertParam<HsqldbTable> alertParam = new DBTableAlertParam<>(source);
        alertParam.setTable(source);
        alertParam.setTableName(target.getName());
        alertParam.getTable().setComment(target.getComment());
        alertParam.setColumns(param.getColumns());
        // 未提供的元数据按库中现状补全，索引与触发器不参与 ALTER
        alertParam.setChecks(param.getChecks() == null
                ? DBChecks.of(this.selectChecks(new DBCheckSelectParam(null, schema, originalName))) : param.getChecks());
        alertParam.setForeignKeys(param.getForeignKeys() == null
                ? DBForeignKeys.of(this.selectForeignKeys(new DBForeignKeySelectParam(null, schema, originalName))) : param.getForeignKeys());
        alertParam.setIndexes(param.getIndexes() == null
                ? DBIndexs.of(this.selectIndexes(this.indexesParam(null, schema, originalName))) : param.getIndexes());
        alertParam.setTriggers(param.getTriggers() == null
                ? DBTriggers.of(this.selectTriggers(DBTriggerSelectParam.of(null, schema, originalName))) : param.getTriggers());
        boolean columnRenamed = hasColumnRename(param.getColumns());
        Map<String, HsqldbView> savedViews = this.loadReferencedViews(schema, originalName);
        Map<String, HsqldbTrigger> savedTriggers = new LinkedHashMap<>();
        Map<String, HsqldbRoutine> savedRoutines = new LinkedHashMap<>();
        Exception failure = null;
        try {
            for (HsqldbView view : savedViews.values()) {
                this.executeSqlSimple(null, this.schema(), "DROP VIEW IF EXISTS "
                        + HsqldbGeneratorUtil.qualified(schema, view.getName()) + " CASCADE");
            }
            if (columnRenamed) {
                // Hsqldb 重命名列前会校验表是否被引用，且拒绝存在 SQL 触发器的表；
                // 未在本次保存中删除/改写的触发器与引用该表的例程需要先临时移除，保存后再恢复。
                savedTriggers = this.loadUntouchedTriggers(alertParam, schema, originalName);
                savedRoutines = this.loadReferencedRoutines(schema, originalName);
                for (HsqldbTrigger trigger : savedTriggers.values()) {
                    this.executeSqlSimple(null, this.schema(), "DROP TRIGGER IF EXISTS "
                            + HsqldbGeneratorUtil.qualified(schema, trigger.getName()));
                }
                this.dropRoutines(schema, savedRoutines);
            }
            String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam, HsqldbTableAlertSqlGenerator.class);
            if (StringUtil.isNotBlank(sql)) {
                this.executeSqlSimple(null, this.schema(), sql);
            }
        } catch (Exception ex) {
            failure = ex;
        }
        Map<String, String> columnRenames = renamedColumns(param.getColumns());
        this.restoreTableDependents(schema, savedViews, savedRoutines, savedTriggers,
                originalName, target.getName(), param.getColumns(), columnRenames, failure);
        if (failure != null) {
            if (failure instanceof ShellException shellException) {
                throw shellException;
            }
            throw new ShellException(failure);
        }
    }

    /**
     * 判断本次表保存是否包含列重命名。
     *
     * @param columns 目标字段集合
     * @return 存在列重命名时返回 true
     */
    private static boolean hasColumnRename(List<? extends DBColumn> columns) {
        if (CollectionUtil.isEmpty(columns)) {
            return false;
        }
        for (DBColumn column : columns) {
            if (column == null || column.isDeleted() || column.isCreated()) {
                continue;
            }
            String original = StringUtil.blankToDefault(column.originalName(), column.getName());
            if (StringUtil.isNotBlank(original) && !StringUtil.equals(original, column.getName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 收集列重命名产生的字段名称映射。
     *
     * @param columns 目标字段集合
     * @return 原字段名到新字段名的映射
     */
    private static Map<String, String> renamedColumns(List<? extends DBColumn> columns) {
        Map<String, String> result = new LinkedHashMap<>();
        if (CollectionUtil.isEmpty(columns)) {
            return result;
        }
        for (DBColumn column : columns) {
            if (column == null || column.isDeleted() || column.isCreated()) {
                continue;
            }
            String original = StringUtil.blankToDefault(column.originalName(), column.getName());
            if (StringUtil.isNotBlank(original) && StringUtil.isNotBlank(column.getName())
                    && !StringUtil.equals(original, column.getName())) {
                result.put(original, column.getName());
            }
        }
        return result;
    }

    /**
     * 收集列重命名时需要临时移除的未变更触发器。
     * <p>
     * 本次保存中删除或改写定义的触发器由改表 SQL 自行处理，其余仍留在表上的 SQL 触发器
     * 会阻止 Hsqldb 重命名列，必须提前临时移除并在保存后恢复。
     *
     * @param param     改表参数
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 触发器名称与触发器
     */
    private Map<String, HsqldbTrigger> loadUntouchedTriggers(DBTableAlertParam<?> param,
                                                             String schema, String tableName) {
        Map<String, HsqldbTrigger> result = new LinkedHashMap<>();
        for (HsqldbTrigger trigger : this.loadTriggers(schema)) {
            if (trigger == null || StringUtil.isBlank(trigger.getName())
                    || !StringUtil.equalsIgnoreCase(trigger.getTableName(), tableName)) {
                continue;
            }
            if (isTriggerManagedByAlert(trigger.getName(), param.getTriggers())) {
                continue;
            }
            result.put(trigger.getName().toUpperCase(Locale.ROOT), trigger);
        }
        return result;
    }

    /**
     * 判断触发器是否已由改表 SQL 负责删除/重建。
     *
     * @param triggerName 触发器名称
     * @param triggers    改表参数中的触发器集合
     * @return 由改表 SQL 处理时返回 true
     */
    private static boolean isTriggerManagedByAlert(String triggerName, List<? extends DBTrigger> triggers) {
        if (CollectionUtil.isEmpty(triggers)) {
            return false;
        }
        for (DBTrigger trigger : triggers) {
            if (trigger == null || trigger.isCreated()) {
                continue;
            }
            String original = StringUtil.blankToDefault(trigger.originalName(), trigger.getName());
            if (StringUtil.equalsIgnoreCase(original, triggerName)
                    && (trigger.isDeleted() || trigger.isChangedDefinition())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 加载引用指定表的例程（函数/存储过程）。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 例程标识与例程
     */
    private Map<String, HsqldbRoutine> loadReferencedRoutines(String schema, String tableName) {
        Map<String, HsqldbRoutine> result = new LinkedHashMap<>();
        for (HsqldbSchema item : this.selectSchemas(null)) {
            if (item == null || StringUtil.isBlank(item.getName())
                    || "INFORMATION_SCHEMA".equalsIgnoreCase(item.getName())
                    || "SYSTEM_LOBS".equalsIgnoreCase(item.getName())) {
                continue;
            }
            for (String type : List.of("PROCEDURE", "FUNCTION")) {
                for (HsqldbRoutine routine : this.selectRoutines(null, item.getName(), type, false)) {
                    if (routine == null) {
                        continue;
                    }
                    String body = StringUtil.blankToDefault(routine.getBody(), routine.getDefinition());
                    if (StringUtil.isNotBlank(body) && HsqldbGeneratorUtil.referencesTable(body, tableName)) {
                        result.put(routineKey(routine), routine);
                    }
                }
            }
        }
        return result;
    }

    /**
     * 例程唯一标识（类型 + 名称）。
     *
     * @param routine 例程
     * @return 标识
     */
    private static String routineKey(HsqldbRoutine routine) {
        String kind = routine.isProcedure() ? "PROCEDURE" : "FUNCTION";
        return kind + ":" + StringUtil.blankToDefault(routine.getName(), "").toUpperCase(Locale.ROOT);
    }

    /**
     * 按依赖顺序临时删除例程。
     * <p>
     * Hsqldb 不允许删除仍被其他例程引用的过程/函数；被引用的例程先删会失败，
     * 因此逐轮重试，直到全部删除或一轮内没有任何进展。
     *
     * @param schema   模式名称
     * @param routines 例程集合
     */
    private void dropRoutines(String schema, Map<String, HsqldbRoutine> routines) {
        if (routines == null || routines.isEmpty()) {
            return;
        }
        List<HsqldbRoutine> pending = new ArrayList<>(routines.values());
        while (!pending.isEmpty()) {
            List<HsqldbRoutine> retry = new ArrayList<>();
            Exception firstError = null;
            for (HsqldbRoutine routine : pending) {
                try {
                    this.executeSqlSimple(null, this.schema(),
                            HsqldbRoutineSqlGenerator.drop(schema, routine.getName(),
                                    routine.isProcedure() ? "PROCEDURE" : "FUNCTION"));
                } catch (Exception ex) {
                    retry.add(routine);
                    if (firstError == null) {
                        firstError = ex;
                    }
                }
            }
            if (retry.size() == pending.size()) {
                if (firstError != null) {
                    throw new ShellException(firstError);
                }
                return;
            }
            pending = retry;
        }
    }

    /**
     * 恢复改表期间临时移除的视图、例程与触发器。
     *
     * @param schema        模式名称
     * @param savedViews    视图快照
     * @param savedRoutines 例程快照
     * @param savedTriggers 触发器快照
     * @param oldTableName  原表名称
     * @param newTableName  新表名称
     * @param targetColumns 目标字段集合
     * @param columnRenames 列重命名映射
     * @param primaryFailure 导致改表失败的原始异常，成功时为 null
     */
    private void restoreTableDependents(String schema, Map<String, HsqldbView> savedViews,
                                        Map<String, HsqldbRoutine> savedRoutines,
                                        Map<String, HsqldbTrigger> savedTriggers,
                                        String oldTableName, String newTableName,
                                        List<? extends DBColumn> targetColumns,
                                        Map<String, String> columnRenames, Throwable primaryFailure) {
        if (savedRoutines != null && !savedRoutines.isEmpty()) {
            this.restoreRoutines(schema, savedRoutines, oldTableName, newTableName, columnRenames, primaryFailure);
        }
        if (savedViews != null && !savedViews.isEmpty()) {
            try {
                this.restoreViews(schema, savedViews, oldTableName, newTableName,
                        targetColumns == null ? List.of() : new ArrayList<>(targetColumns));
            } catch (Exception ex) {
                if (primaryFailure != null) {
                    primaryFailure.addSuppressed(ex);
                } else {
                    throw ex;
                }
            }
        }
        if (savedTriggers != null && !savedTriggers.isEmpty()) {
            this.restoreTriggers(schema, savedTriggers, oldTableName, newTableName, columnRenames, primaryFailure);
        }
    }

    /**
     * 恢复改表期间临时移除的例程，列改名时按新列名重写失败的原始定义。
     *
     * @param schema         模式名称
     * @param saved          例程快照
     * @param oldTableName   原表名称
     * @param newTableName   新表名称
     * @param columnRenames  列重命名映射
     * @param primaryFailure 导致改表失败的原始异常，成功时为 null
     */
    private void restoreRoutines(String schema, Map<String, HsqldbRoutine> saved,
                                 String oldTableName, String newTableName,
                                 Map<String, String> columnRenames, Throwable primaryFailure) {
        Set<String> existing = new HashSet<>();
        try {
            for (String type : List.of("PROCEDURE", "FUNCTION")) {
                for (HsqldbRoutine routine : this.selectRoutines(null, schema, type, false)) {
                    if (routine != null) {
                        existing.add(routineKey(routine));
                    }
                }
            }
        } catch (Exception ex) {
            if (primaryFailure != null) {
                primaryFailure.addSuppressed(ex);
                return;
            }
            throw ex;
        }
        List<HsqldbRoutine> pending = new ArrayList<>();
        for (Map.Entry<String, HsqldbRoutine> entry : saved.entrySet()) {
            if (!existing.contains(entry.getKey())) {
                pending.add(entry.getValue());
            }
        }
        while (!pending.isEmpty()) {
            List<HsqldbRoutine> retry = new ArrayList<>();
            Exception firstError = null;
            for (HsqldbRoutine routine : pending) {
                try {
                    this.createRoutineWithRenameFallback(routine, oldTableName, newTableName, columnRenames);
                } catch (Exception ex) {
                    retry.add(routine);
                    if (firstError == null) {
                        firstError = ex;
                    }
                }
            }
            if (retry.size() == pending.size()) {
                if (firstError != null) {
                    if (primaryFailure != null) {
                        primaryFailure.addSuppressed(firstError);
                    } else {
                        throw new ShellException(firstError);
                    }
                }
                return;
            }
            pending = retry;
        }
    }

    /**
     * 创建例程；列改名导致原始定义无法创建时，改用重写列引用后的定义重试。
     *
     * @param routine       例程
     * @param oldTableName  原表名称
     * @param newTableName  新表名称
     * @param columnRenames 列重命名映射
     */
    private void createRoutineWithRenameFallback(HsqldbRoutine routine, String oldTableName, String newTableName,
                                                 Map<String, String> columnRenames) {
        String sql = HsqldbRoutineSqlGenerator.create(routine);
        sql = HsqldbGeneratorUtil.replaceTableReference(sql, oldTableName, newTableName);
        try {
            this.executeSqlSimple(null, this.schema(), sql);
        } catch (RuntimeException originalError) {
            if (columnRenames == null || columnRenames.isEmpty()) {
                throw originalError;
            }
            String rewritten = HsqldbGeneratorUtil.replaceColumnReferences(sql, columnRenames);
            if (StringUtil.equals(rewritten, sql)) {
                throw originalError;
            }
            try {
                this.executeSqlSimple(null, this.schema(), rewritten);
            } catch (RuntimeException rewrittenError) {
                rewrittenError.addSuppressed(originalError);
                throw rewrittenError;
            }
        }
    }

    /**
     * 恢复改表期间临时移除的触发器，列改名时按新列名重写失败的原始定义。
     *
     * @param schema         模式名称
     * @param saved          触发器快照
     * @param oldTableName   原表名称
     * @param newTableName   新表名称
     * @param columnRenames  列重命名映射
     * @param primaryFailure 导致改表失败的原始异常，成功时为 null
     */
    private void restoreTriggers(String schema, Map<String, HsqldbTrigger> saved,
                                 String oldTableName, String newTableName,
                                 Map<String, String> columnRenames, Throwable primaryFailure) {
        Set<String> existing = new HashSet<>();
        for (HsqldbTrigger trigger : this.loadTriggers(schema)) {
            if (trigger != null && StringUtil.isNotBlank(trigger.getName())
                    && StringUtil.equalsIgnoreCase(trigger.getTableName(), newTableName)) {
                existing.add(trigger.getName().toUpperCase(Locale.ROOT));
            }
        }
        Exception firstError = null;
        for (Map.Entry<String, HsqldbTrigger> entry : saved.entrySet()) {
            if (existing.contains(entry.getKey())) {
                continue;
            }
            try {
                this.createTriggerWithRenameFallback(entry.getValue(), schema, oldTableName, newTableName, columnRenames);
            } catch (Exception ex) {
                if (firstError == null) {
                    firstError = ex;
                }
            }
        }
        if (firstError != null) {
            if (primaryFailure != null) {
                primaryFailure.addSuppressed(firstError);
            } else {
                throw new ShellException(firstError);
            }
        }
    }

    /**
     * 创建触发器；列改名导致原始定义无法创建时，改用重写列引用后的定义重试。
     *
     * @param trigger       触发器
     * @param schema        模式名称
     * @param oldTableName  原表名称
     * @param newTableName  新表名称
     * @param columnRenames 列重命名映射
     */
    private void createTriggerWithRenameFallback(HsqldbTrigger trigger, String schema,
                                                 String oldTableName, String newTableName,
                                                 Map<String, String> columnRenames) {
        String definition = trigger.normalizedDefinition(oldTableName, newTableName);
        definition = HsqldbGeneratorUtil.replaceTableReference(definition, oldTableName, newTableName);
        definition = HsqldbGeneratorUtil.stripSemicolon(
                HsqldbGeneratorUtil.qualifyCreateTrigger(definition, schema));
        try {
            this.executeSqlSimple(null, this.schema(), definition);
        } catch (RuntimeException originalError) {
            if (columnRenames == null || columnRenames.isEmpty()) {
                throw originalError;
            }
            String rewritten = HsqldbGeneratorUtil.replaceColumnReferences(definition, columnRenames);
            if (StringUtil.equals(rewritten, definition)) {
                throw originalError;
            }
            try {
                this.executeSqlSimple(null, this.schema(), rewritten);
            } catch (RuntimeException rewrittenError) {
                rewrittenError.addSuppressed(originalError);
                throw rewrittenError;
            }
        }
    }

    /**
     * 读取库中现存的选项面板表级约束，拼成原始约束文本快照。
     *
     * <p>选项面板在设计页加载时来自 {@link HsqldbColumnDefinitionParser#baseTableConstraints(String)}，
     * 其中包含 UNIQUE 等具名约束；原始快照必须与之一致，否则未改动的 UNIQUE 会被判为新增，
     * 生成器重复 ADD 触发 "Constraint already exists"（HSQLDB 为约束自动命名如 SYS_CT_xxx）。</p>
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
        String base = HsqldbColumnDefinitionParser.baseTableConstraints(createSql);
        if (StringUtil.isNotBlank(base)) {
            original.add(base.trim());
        }
        // 兼容「CHECK 约束直接写在选项面板」的场景：只回填目标文本里出现的 CHECK，
        // 避免把检查页签或列级 CHECK 当成表级约束重复 DROP。
        String upperTarget = targetConstraints.toUpperCase(Locale.ROOT);
        List<HsqldbCheck> checks = HsqldbColumnDefinitionParser.checks(createSql);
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
    private Map<String, HsqldbView> loadReferencedViews(String schema, String tableName) {
        Map<String, HsqldbView> result = new LinkedHashMap<>();
        for (HsqldbView view : this.<HsqldbView>selectViews(null, schema)) {
            if (view != null && StringUtil.isNotBlank(view.getDefinition())
                    && HsqldbGeneratorUtil.referencesTable(view.getDefinition(), tableName)) {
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
    private void restoreViews(String schema, Map<String, HsqldbView> savedViews,
                              String oldTableName, String newTableName,
                              List<? extends DBColumn> targetColumns) {
        if (savedViews.isEmpty()) {
            return;
        }
        Set<String> existing = this.<HsqldbView>selectViewsSimple(null, schema).stream()
                .map(HsqldbView::getName)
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
        List<HsqldbView> pending = savedViews.entrySet().stream()
                .filter(entry -> !existing.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        for (HsqldbView view : pending) {
            String definition = HsqldbGeneratorUtil.replaceColumnReferences(
                    view.getDefinition(), columnRenames);
            view.setDefinition(HsqldbGeneratorUtil.replaceTableReference(
                    definition, oldTableName, newTableName));
        }
        List<HsqldbView> failed = pending;
        while (!failed.isEmpty()) {
            List<HsqldbView> retry = new ArrayList<>();
            Exception firstError = null;
            for (HsqldbView view : failed) {
                try {
                    this.executeSqlSimple(null, this.schema(), HsqldbViewCreateSqlGenerator.createView(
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
    //     * 重命名表。Hsqldb 的 ALTER TABLE RENAME TO 会自动维护索引等依赖。
    //     *
    //     * @param oldName 原表名
    //     * @param newName 新表名
    //     */
    //    public void renameTable(String oldName, String newName) {
    //        this.renameTable(null, this.schema(), oldName, newName);
    //    }

    @Override
    public void renameTable(DBRenameParam entry) {
        String schema = entry.getSchema();
        String oldName = entry.getName();
        String newName = entry.getNewName();
        //        this.renameTable(this.scopeOf(database, schema), oldName, newName);
        oldName = this.requireExistingObject(schema, oldName, "table");
        this.requireAvailableName(schema, newName, oldName);
        this.executeSqlSimple(null, this.schema(), "ALTER TABLE " + HsqldbGeneratorUtil.qualified(schema, oldName)
                + " RENAME TO " + HsqldbGeneratorUtil.quote(newName));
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
            throw new IllegalArgumentException("Hsqldb table name is empty");
        }
        if (this.selectTable(this.tableParam(null, schema, targetName)) != null || this.selectView(this.viewParam(null, schema, targetName)) != null) {
            throw new IllegalArgumentException("Hsqldb object already exists: " + targetName);
        }
        String createSql = this.showCreate(schema, sourceName);
        List<HsqldbColumn> tableColumns = this.selectColumns(new DBColumnSelectParam(null, schema, sourceName));
        List<String> constraints = new ArrayList<>();
        String baseConstraints = HsqldbColumnDefinitionParser.baseTableConstraints(createSql);
        if (StringUtil.isNotBlank(baseConstraints)) {
            constraints.add(HsqldbColumnDefinitionParser.withoutConstraintNames(baseConstraints));
        }
        List<HsqldbForeignKey> foreignKeys = HsqldbColumnDefinitionParser.foreignKeys(createSql);
        if (foreignKeys != null) {
            foreignKeys.stream()
                    .filter(item -> item != null && !item.isInvalid())
                    .map(item -> HsqldbColumnDefinitionParser.withoutConstraintName(item.toConstraintSql()))
                    .forEach(constraints::add);
        }
        List<HsqldbCheck> checks = HsqldbColumnDefinitionParser.checks(createSql);
        if (checks != null) {
            checks.stream()
                    .filter(item -> item != null && !item.isInvalid())
                    .map(item -> HsqldbColumnDefinitionParser.withoutConstraintName(item.toConstraintSql()))
                    .forEach(constraints::add);
        }
        StringBuilder script = new StringBuilder(HsqldbTableCreateSqlGenerator.createTable(
                schema, targetName, tableColumns, String.join(",\n", constraints))).append('\n');
        if (includeRecords) {
            List<String> columns = tableColumns.stream()
                    .filter(column -> !column.isGenerated())
                    .map(column -> HsqldbGeneratorUtil.quote(column.getName()))
                    .toList();
            if (!columns.isEmpty()) {
                String columnSql = String.join(", ", columns);
                script.append("INSERT INTO ").append(HsqldbGeneratorUtil.qualified(schema, targetName))
                        .append(" (").append(columnSql).append(") SELECT ")
                        .append(columnSql).append(" FROM ")
                        .append(HsqldbGeneratorUtil.qualified(schema, sourceName)).append(";\n");
            }
        }
        for (HsqldbIndex index : this.selectIndexes(this.indexesParam(null, schema, sourceName))) {
            if (index.isInvalid()) {
                continue;
            }
            String cloneName = index.getName() + DBUtil.genCloneName();
            String indexSql = HsqldbGeneratorUtil.replaceCreateObjectName(index.getDefinition(), cloneName);
            indexSql = HsqldbGeneratorUtil.replaceTableReference(indexSql, sourceName, targetName);
            // Hsqldb 单连接，索引名与所属表都必须限定模式，否则会落到默认模式
            indexSql = HsqldbGeneratorUtil.qualifyCreateIndex(indexSql, schema);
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
    //        this.executeSqlSimple("ALTER TABLE " + HsqldbGeneratorUtil.qualified(schema, oldName)
    //                + " RENAME TO " + HsqldbGeneratorUtil.quote(newName));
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
    //        this.executeSqlSimple("DELETE FROM " + HsqldbGeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void clearTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "DELETE FROM " + HsqldbGeneratorUtil.qualified(schema, tableName));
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
    //        this.executeSqlSimple("TRUNCATE TABLE " + HsqldbGeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void truncateTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "TRUNCATE TABLE " + HsqldbGeneratorUtil.qualified(schema, tableName));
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
    //        this.executeSqlSimple("DROP TABLE " + HsqldbGeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void dropTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "DROP TABLE " + HsqldbGeneratorUtil.qualified(schema, tableName));

    }

    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        HsqldbTable full = this.selectTableSimple(this.tableParam(database, schema, tableName, false));
        if (full == null) {
            return null;
        }
        String definition = this.showCreate(schema, tableName);
        if (StringUtil.isNotBlank(definition)) {
            return definition;
        }
        return HsqldbTableCreateSqlGenerator.createTable(
                full.getName(), this.selectColumns(new DBColumnSelectParam(database, schema, tableName)), null);
    }

    @Override
    public int tableSize(String database, String schema) {
        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE UPPER(TABLE_SCHEMA) = UPPER(?) AND TABLE_TYPE = 'BASE TABLE'";
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    // ===== 视图 =====

    //    /**
    //     * 查询指定视图。
    //     *
    //     * @param viewName 视图名称
    //     * @return 视图定义
    //     */
    //    public HsqldbView selectView(String viewName) {
    //        DBViewSelectParam param = new DBViewSelectParam(null, null, viewName);
    //        param.setFull(true);
    //        return this.selectView(param);
    //    }

//    @Override
//    public HsqldbView selectViewSimple(String database, String schema, String viewName) {
//        DBViewSelectParam param = new DBViewSelectParam(database, schema, viewName);
//        param.setFull(false);
//        return this.selectView(param);
//    }

    @Override
    public HsqldbView selectView(DBViewSelectParam entry) {
        DBViewSelectParam selectParam = new DBViewSelectParam(entry.getDbName(), entry.getSchema(),
                entry.getViewName());
        selectParam.setViewName(entry.getViewName());
        selectParam.setFull(entry.isFull());
        List<HsqldbView> views = this.selectViews(selectParam);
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
    public HsqldbViewUpdateMapping viewUpdateMapping(String dbName, String schema, String viewName,
                                                 DBColumns<?> viewColumns) {
        try {
            schema = this.schemaName(dbName, schema);
            Connection connection = this.connection();
            return this.resolveViewUpdateMapping(connection, dbName, schema, viewName, viewColumns);
        } catch (Exception ex) {
            JulLog.debug("Resolve hsqldb view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * applyViewUpdateMapping
     *
     * @param view 视图
     * @param mapping 参数
     */
    private void applyViewUpdateMapping(HsqldbView view, HsqldbViewUpdateMapping mapping) {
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
    private void loadViewColumns(HsqldbView view, String schema) {
        try {
            view.setColumns(this.selectColumns(
                    new DBColumnSelectParam(null, schema, view.getName())));
        } catch (Exception ex) {
            JulLog.warn("Load hsqldb columns for view [{}] failed: {}", view.getName(), ex.getMessage());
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
    //    private List<HsqldbIndex> loadIndexes(String schema) {
    //        List<HsqldbIndex> indexes = new ArrayList<>();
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
    //                    HsqldbIndex index = new HsqldbIndex();
    //                    index.setName(indexName);
    //                    index.setTableName(resultSet.getString("TABLE_NAME"));
    //                    index.setDefinition(this.buildIndexDefinition(schema, indexName,
    //                            index.getTableName(), resultSet.getString("INDEX_TYPE_NAME")));
    //                    indexes.add(index);
    //                }
    //            }
    //        } catch (Exception ex) {
    //            JulLog.warn("Load hsqldb indexes failed: {}", ex.getMessage());
    //        }
    //        return indexes;
    //    }

    /**
     * 是否主键等自动生成的索引。
     *
     * <p>HSQLDB 系统索引名以 SYS_PK_、SYS_IDX_ 开头，约束自动索引与约束同名，
     * 在 selectIndexes 查询中已通过 TABLE_CONSTRAINTS 排除。</p>
     *
     * @param indexName 索引名称
     * @return 是否自动索引
     */
    private boolean isAutoIndex(String indexName) {
        if (indexName == null) {
            return false;
        }
        String upper = indexName.toUpperCase(Locale.ROOT);
        return upper.startsWith("SYS_PK_") || upper.startsWith("SYS_IDX_");
    }

    /**
     * 加载指定模式中的触发器。
     *
     * @param schema 模式名称
     * @return 触发器列表
     */
    private List<HsqldbTrigger> loadTriggers(String schema) {
        List<HsqldbTrigger> triggers = new ArrayList<>();
        String sql = """
                SELECT
                    TRIGGER_NAME, EVENT_OBJECT_TABLE, ACTION_TIMING, EVENT_MANIPULATION,
                    ACTION_ORIENTATION, ACTION_STATEMENT,
                    ACTION_REFERENCE_OLD_ROW, ACTION_REFERENCE_NEW_ROW
                FROM
                    INFORMATION_SCHEMA.TRIGGERS
                WHERE
                    UPPER(TRIGGER_SCHEMA) = UPPER(?)
                ORDER BY
                    TRIGGER_NAME
                """;
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String triggerName = resultSet.getString("TRIGGER_NAME");
                        String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
                        String timing = resultSet.getString("ACTION_TIMING");
                        String event = resultSet.getString("EVENT_MANIPULATION");
                        String orientation = resultSet.getString("ACTION_ORIENTATION");
                        String action = resultSet.getString("ACTION_STATEMENT");
                        String oldAlias = resultSet.getString("ACTION_REFERENCE_OLD_ROW");
                        String newAlias = resultSet.getString("ACTION_REFERENCE_NEW_ROW");
                        String definition = this.buildTriggerDefinition(
                                schema, triggerName, tableName, timing, event, orientation,
                                action, oldAlias, newAlias);
                        HsqldbTrigger trigger = HsqldbTrigger.of(triggerName, tableName, definition);
                        if (StringUtil.isNotBlank(orientation)) {
                            trigger.setOrientation(orientation.toUpperCase(Locale.ROOT));
                        }
                        trigger.setSchema(schema);
                        triggers.add(trigger);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Load hsqldb triggers failed: {}", ex.getMessage());
        }
        return triggers;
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
                    + HsqldbGeneratorUtil.qualified(schema, indexName)
                    + " ON " + HsqldbGeneratorUtil.qualified(schema, tableName) + " ("
                    + columns.stream().map(HsqldbGeneratorUtil::quote).collect(Collectors.joining(", "))
                    + ");";
        } catch (Exception ex) {
            JulLog.debug("Build hsqldb index definition failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 根据元数据重建触发器定义
     * <p>
     * HSQLDB 2.x 使用 SQL/PSM 触发器（BEGIN ATOMIC ... END），不支持 H2 的 Java 类/源码触发器。
     * 元数据 ACTION_STATEMENT 即完整动作主体，可直接拼回 CREATE TRIGGER。
     * Hsqldb 连接是单连接（{@code DBConnectionScope.SINGLE}），会话模式不会随对象切换，
     * 未限定的 {@code CREATE TRIGGER} 会落到会话默认模式，因此名称与所属表都必须带上模式。
     *
     * @param schema      模式名称
     * @param triggerName 触发器名称
     * @param tableName   所属表
     * @param timing      BEFORE/AFTER
     * @param event       INSERT/UPDATE/DELETE
     * @param orientation ROW/STATEMENT
     * @param action      触发器动作 SQL
     * @param oldRowAlias OLD 行引用别名
     * @param newRowAlias NEW 行引用别名
     * @return 触发器定义
     */
    private String buildTriggerDefinition(String schema, String triggerName, String tableName,
                                          String timing, String event, String orientation,
                                          String action, String oldRowAlias, String newRowAlias) {
        if (StringUtil.isBlank(triggerName)) {
            return null;
        }
        StringBuilder builder = new StringBuilder("CREATE TRIGGER ")
                .append(HsqldbGeneratorUtil.qualified(schema, triggerName));
        if (StringUtil.isNotBlank(timing)) {
            builder.append(' ').append(timing.trim());
        }
        if (StringUtil.isNotBlank(event)) {
            builder.append(' ').append(event.trim());
        }
        if (StringUtil.isNotBlank(tableName)) {
            builder.append(" ON ").append(HsqldbGeneratorUtil.qualified(schema, tableName));
        }
        if (StringUtil.isNotBlank(oldRowAlias) || StringUtil.isNotBlank(newRowAlias)) {
            builder.append(" REFERENCING");
            if (StringUtil.isNotBlank(oldRowAlias)) {
                builder.append(" OLD AS ").append(oldRowAlias.trim());
            }
            if (StringUtil.isNotBlank(newRowAlias)) {
                builder.append(" NEW AS ").append(newRowAlias.trim());
            }
        }
        builder.append(" FOR EACH ")
                .append(StringUtil.isBlank(orientation) ? "STATEMENT" : orientation.trim().toUpperCase(Locale.ROOT));
        if (StringUtil.isNotBlank(action)) {
            builder.append(' ').append(action.trim());
        }
        return builder.append(';').toString();
    }

    @Override
    public List<HsqldbView> selectViews(DBViewSelectParam entry) {
        String schema = this.schemaName(entry.getDbName(), entry.getSchema());
        String sql = """
                SELECT
                    T.TABLE_NAME, ST.REMARKS
                FROM
                    INFORMATION_SCHEMA.TABLES T
                LEFT JOIN
                    INFORMATION_SCHEMA.SYSTEM_TABLES ST
                    ON ST.TABLE_SCHEM = T.TABLE_SCHEMA AND ST.TABLE_NAME = T.TABLE_NAME
                WHERE
                    UPPER(T.TABLE_SCHEMA) = UPPER(?)
                AND
                    T.TABLE_TYPE = 'VIEW'
                ORDER BY
                    T.TABLE_NAME
                """;
        List<HsqldbView> views = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String viewName = resultSet.getString("TABLE_NAME");
                        if (StringUtil.isNotBlank(entry.getViewName())
                                && !StringUtil.equalsIgnoreCase(viewName, entry.getViewName())) {
                            continue;
                        }
                        HsqldbView view = new HsqldbView();
                        view.setSchema(schema);
                        view.setName(viewName);
                        view.setComment(resultSet.getString("REMARKS"));
                        // 视图 SQL 定义由设计器编辑保存，完整模式加载定义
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
    public List<HsqldbColumn> viewColumns(DBColumnSelectParam param) {
        return this.selectColumns(param);
    }

    /**
     * 查询对象定义。Hsqldb 2.x INFORMATION_SCHEMA 不提供对象 SQL 定义，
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
        HsqldbTable table = this.selectTableSimple(this.tableParam(null, schema, objectName, false));
        if (table != null) {
            String scriptDefinition = this.scriptTableDefinition(schema, table.getName());
            if (StringUtil.isNotBlank(scriptDefinition)) {
                return scriptDefinition;
            }
            return HsqldbTableCreateSqlGenerator.createTable(
                    table.getName(), this.selectColumns(new DBColumnSelectParam(database, schema, objectName)), null);
        }
        HsqldbView view = this.selectViewSimple(this.viewParam(null, schema, objectName));
        if (view != null) {
            String definition = this.viewDefinition(schema, view.getName());
            return StringUtil.isBlank(definition)
                    ? null : HsqldbViewCreateSqlGenerator.createView(schema, view.getName(), definition);
        }
        for (HsqldbIndex index : this.selectIndexes(this.indexesParam(null, schema, null))) {
            if (StringUtil.equalsIgnoreCase(index.getName(), objectName)) {
                return index.getDefinition();
            }
        }
        for (HsqldbTrigger trigger : this.loadTriggers(schema)) {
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
     * 使用 Hsqldb SCRIPT 读取表、字段和约束的真实定义。
     *
     * @param tableName 表名称
     * @param schema 参数
     * @return 合并后的 CREATE TABLE 定义，不可用时返回 null
     */
    private String scriptTableDefinition(String schema, String tableName) {
        String createTable = null;
        List<String> constraints = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("SCRIPT")) {
                while (resultSet.next()) {
                    String value = resultSet.getString(1);
                    if (StringUtil.isBlank(value)) {
                        continue;
                    }
                    String trimmed = stripStatementTerminator(value.strip());
                    String upper = trimmed.toUpperCase(Locale.ROOT);
                    Matcher createMatcher = SCRIPT_CREATE_TABLE.matcher(trimmed);
                    if (createTable == null && createMatcher.find()
                            && sameQualifiedName(createMatcher.group(1), schema, tableName)) {
                        createTable = trimmed;
                        continue;
                    }
                    Matcher alterMatcher = SCRIPT_ALTER_TABLE.matcher(trimmed);
                    if (alterMatcher.find()
                            && sameQualifiedName(alterMatcher.group(1), schema, tableName)) {
                        String action = alterMatcher.group(2).trim();
                        String actionUpper = action.toUpperCase(Locale.ROOT);
                        if (actionUpper.startsWith("ADD ")
                                && (actionUpper.contains("CONSTRAINT ")
                                || actionUpper.contains("PRIMARY KEY")
                                || actionUpper.contains("FOREIGN KEY")
                                || actionUpper.contains("UNIQUE")
                                || actionUpper.contains("CHECK"))) {
                            constraints.add(stripCheckQualifier(stripConstraintSchema(
                                    action.substring("ADD ".length()).trim()), schema, tableName));
                        }
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load hsqldb table script failed: {}", ex.getMessage());
            return null;
        }
        if (createTable == null) {
            return null;
        }
        createTable = stripCheckQualifier(createTable, schema, tableName);
        if (constraints.isEmpty()) {
            return createTable;
        }
        int bodyEnd = createTable.lastIndexOf(')');
        if (bodyEnd < 0) {
            return createTable;
        }
        String indentation = "\n    ";
        return createTable.substring(0, bodyEnd).stripTrailing()
                + ","
                + indentation
                + String.join("," + indentation, constraints)
                + createTable.substring(bodyEnd);
    }

    private static final Pattern SCRIPT_CREATE_TABLE = Pattern.compile(
            "(?is)^CREATE\\s+(?:MEMORY\\s+|CACHED\\s+|TEXT\\s+)?TABLE\\s+"
                    + "(\"[^\"]+\"|[\\w$]+(?:\\s*\\.\\s*(?:\"[^\"]+\"|[\\w$]+))?)\\s*\\(");

    private static final Pattern SCRIPT_ALTER_TABLE = Pattern.compile(
            "(?is)^ALTER\\s+TABLE\\s+"
                    + "(\"[^\"]+\"|[\\w$]+(?:\\s*\\.\\s*(?:\"[^\"]+\"|[\\w$]+))?)\\s+(.+)$");

    /**
     * SCRIPT 回读的 CHECK 子句带 schema.table. 前缀，重建表时同一语句内不能引用尚未建好的表。
     *
     * @param sql SQL 文本
     * @param schema 模式名
     * @param tableName 表名
     * @return 去除 CHECK 限定前缀后的 SQL
     */
    private static String stripCheckQualifier(String sql, String schema, String tableName) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(schema) || StringUtil.isBlank(tableName)) {
            return sql;
        }
        String schemaName = Pattern.quote(HsqldbGeneratorUtil.unquote(schema));
        String table = Pattern.quote(HsqldbGeneratorUtil.unquote(tableName));
        return Pattern.compile("(?i)(?:\"" + schemaName + "\"|" + schemaName + ")\\s*\\.\\s*"
                + "(?:\"" + table + "\"|" + table + ")\\s*\\.\\s*")
                .matcher(sql).replaceAll("");
    }

    private static boolean sameQualifiedName(String qualified, String schema, String name) {
        if (StringUtil.isBlank(qualified) || StringUtil.isBlank(name)) {
            return false;
        }
        String[] parts = qualified.trim().split("\\.");
        String last = HsqldbGeneratorUtil.unquote(parts[parts.length - 1].trim());
        if (!StringUtil.equalsIgnoreCase(last, HsqldbGeneratorUtil.unquote(name))) {
            return false;
        }
        if (parts.length >= 2 && StringUtil.isNotBlank(schema)) {
            String tableSchema = HsqldbGeneratorUtil.unquote(parts[0].trim());
            return StringUtil.equalsIgnoreCase(tableSchema, HsqldbGeneratorUtil.unquote(schema));
        }
        return true;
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
        return this.queryLong(null, null, "SELECT COUNT(*) FROM " + ShellHsqldbHelper.quote(this.canonicalObjectName(objectName)));
    }

    //    /**
    //     * 查询记录数量。
    //     *
    //     * @param objectName 对象名称
    //     * @param filter     过滤条件
    //     * @return 数量
    //     */
    //    public long selectRowCount(String objectName, String filter) {
    //        return this.queryLong(null, null, "SELECT COUNT(*) FROM " + ShellHsqldbHelper.quote(this.canonicalObjectName(objectName))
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
    public List<HsqldbRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey> selectParam =
                (DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey>) param;
        selectParam.setColumns(this.viewColumns(new DBColumnSelectParam(selectParam.getDbName(),
                selectParam.getSchema(), selectParam.getTableName())));
        selectParam.setReadonly(true);
        return this.selectRecords(selectParam);
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        // 视图定义里的非限定对象名按视图所属模式解析，不能固定在 PUBLIC 下执行，
        // 否则 DEMO.COMPLEX_TYPES 这类业务表会报 Table ... not found（42102）。旧调用原文注释保留待清理
        // this.executeSqlSimple(null, this.schema(), HsqldbViewCreateSqlGenerator.generateSqlSingle(param));
        String scope = this.schemaName(param.getView().getDbName(), param.getView().getSchema());
        this.executeSqlSimple(null, scope, DBViewCreateSqlGenerator.generateSqlSingle(param, HsqldbViewCreateSqlGenerator.class));
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        // 与 createView 同理：DROP+CREATE 必须切到视图所属模式，定义中的非限定表名才能解析。
        // 旧实现固定在 PUBLIC 下执行，原文注释保留待清理
        // String scope = StringUtil.blankToDefault(param.getView().getSchema(), param.getView().getDbName());
        String scope = this.schemaName(param.getView().getDbName(), param.getView().getSchema());
        String originalName = StringUtil.blankToDefault(
                param.getView().originalName(), param.getView().getName());
        HsqldbView existing = this.selectView(this.viewParam(null, scope, originalName));
        String restoreDefinition = existing == null
                ? param.getView().originalDefinition() : existing.getDefinition();
        try {
            // this.executeSqlSimple(null, this.schema(), HsqldbViewAlertSqlGenerator.generateSqlSingle(param));
            this.executeSqlSimple(null, scope, DBViewAlertSqlGenerator.generateSqlSingle(param, HsqldbViewAlertSqlGenerator.class));
        } catch (Exception ex) {
            // Hsqldb 的 DROP VIEW 会隐式提交，新定义失败时旧视图不会自动回来，必须显式恢复。
            if (StringUtil.isNotBlank(restoreDefinition)) {
                try {
                    // this.executeSqlSimple(null, this.schema(), HsqldbViewCreateSqlGenerator.createView(
                    //         scope, originalName, restoreDefinition));
                    this.executeSqlSimple(null, scope, HsqldbViewCreateSqlGenerator.createView(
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
        this.executeSqlSimple(null, this.schema(), "ALTER TABLE " + HsqldbGeneratorUtil.qualified(scope, oldName)
                + " RENAME TO " + HsqldbGeneratorUtil.quote(newName));
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        String scope = this.schemaName(database, schema);
        HsqldbView source = this.selectView(this.viewParam(null, scope, viewName));
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("Hsqldb view definition is unavailable: " + viewName);
        }
        if (this.selectView(this.viewParam(null, scope, newViewName)) != null) {
            throw new IllegalArgumentException("Hsqldb view already exists: " + newViewName);
        }
        this.executeSqlSimple(null, this.schema(), HsqldbViewCreateSqlGenerator.createView(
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
            throw new IllegalArgumentException("Hsqldb " + type + " name is empty");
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
            throw new IllegalArgumentException("Hsqldb " + type + " does not exist: " + name);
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
            throw new IllegalArgumentException("Hsqldb object name is empty");
        }
        if (StringUtil.equalsIgnoreCase(name, currentName)) {
            return;
        }
        boolean exists = this.selectTablesSimple(null, schema).stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name))
                || this.selectViewsSimple(null, schema).stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name));
        if (exists) {
            throw new IllegalArgumentException("Hsqldb object already exists: " + name);
        }
    }

    @Override
    public void dropView(DBView view) {
        String schema = this.schemaName(view.getSchema());
        String viewName = this.requireExistingObject(schema, view.getName(), "view");
        this.executeSqlSimple(null, this.schema(), "DROP VIEW " + HsqldbGeneratorUtil.qualified(schema, viewName));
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
//        this.executeSqlSimple(null, this.schema(), "DROP VIEW " + HsqldbGeneratorUtil.qualified(schema, viewName));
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
        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE UPPER(TABLE_SCHEMA) = UPPER(?) AND TABLE_TYPE = 'VIEW'";
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    // ===== 字段 =====

    @Override
    public List<HsqldbColumn> selectColumns(DBColumnSelectParam param) {
        String dbName = this.databaseName(param.getDbName());
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String objectName = this.canonicalObjectName(schema, param.getTableName());
        String sql = """
                SELECT
                    C.COLUMN_NAME, C.ORDINAL_POSITION, C.COLUMN_DEFAULT, C.IS_NULLABLE,
                    C.DATA_TYPE, C.DTD_IDENTIFIER, C.DECLARED_DATA_TYPE,
                    C.CHARACTER_MAXIMUM_LENGTH, C.NUMERIC_PRECISION, C.NUMERIC_SCALE,
                    C.IS_IDENTITY, C.IS_GENERATED, C.GENERATION_EXPRESSION, SC.REMARKS
                FROM
                    INFORMATION_SCHEMA.COLUMNS C
                LEFT JOIN
                    INFORMATION_SCHEMA.SYSTEM_COLUMNS SC
                    ON SC.TABLE_SCHEM = C.TABLE_SCHEMA
                    AND SC.TABLE_NAME = C.TABLE_NAME
                    AND SC.COLUMN_NAME = C.COLUMN_NAME
                WHERE
                    UPPER(C.TABLE_SCHEMA) = UPPER(?)
                AND
                    C.TABLE_NAME = ?
                ORDER BY
                    C.ORDINAL_POSITION
                """;
        List<HsqldbColumn> columns = new ArrayList<>();
        try {
            Connection connection = this.connection(dbName, schema);
            List<String> primaryKeys = this.selectPrimaryKeys(connection, schema, objectName);
            if (primaryKeys.isEmpty() && this.isView(connection, schema, objectName)) {
                primaryKeys = this.inferViewPrimaryKeys(connection, schema, objectName);
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                statement.setString(2, objectName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        HsqldbColumn column = new HsqldbColumn();
                        column.setName(resultSet.getString("COLUMN_NAME"));
                        column.setDbName(dbName);
                        column.setSchema(schema);
                        column.setTableName(objectName);
                        column.setType(this.columnType(resultSet));
                        Integer size = intIfInRange(resultSet.getObject("CHARACTER_MAXIMUM_LENGTH"));
                        if (size == null) {
                            size = intIfInRange(resultSet.getObject("NUMERIC_PRECISION"));
                        }
                        column.setSize(size);
                        column.setDigits(intIfInRange(resultSet.getObject("NUMERIC_SCALE")));
                        column.setPosition(resultSet.getInt("ORDINAL_POSITION"));
                        column.setNullable("YES".equalsIgnoreCase(resultSet.getString("IS_NULLABLE")));
                        column.setDefaultValue(resultSet.getString("COLUMN_DEFAULT"));
                        column.setPrimaryKey(primaryKeys.stream()
                                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, column.getName())));
                        column.setAutoIncrement("YES".equalsIgnoreCase(resultSet.getString("IS_IDENTITY")));
                        boolean generated = "ALWAYS".equalsIgnoreCase(resultSet.getString("IS_GENERATED"));
                        column.setGenerated(generated);
                        if (generated) {
                            column.setGeneratedExpression(HsqldbGeneratorUtil.stripSchemaTablePrefix(
                                    resultSet.getString("GENERATION_EXPRESSION")));
                        }
                        column.setComment(StringUtil.blankToDefault(resultSet.getString("REMARKS"), null));
                        columns.add(column);
                    }
                }
            }
            HsqldbColumnDefinitionParser.enrichColumnChecks(columns,
                    this.selectChecks(new DBCheckSelectParam(null, schema, objectName)));
            return columns;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 约束与键 =====

    @Override
    public List<HsqldbCheck> selectChecks(DBCheckSelectParam param) {
        String database = param.getDbName();
        String schema = this.schemaName(database, param.getSchema());
        String dbName = this.databaseName(database);
        String checkName = param.getCheckName();
        String tableName = StringUtil.isBlank(param.getTableName()) ? null
                : this.canonicalObjectName(schema, param.getTableName());
        List<HsqldbCheck> checks = new ArrayList<>();
        // 库 + 模式是必备条件；表名与检查名按参数可选收窄。
        StringBuilder sql = new StringBuilder("""
                SELECT
                    TC.CONSTRAINT_NAME, TC.TABLE_NAME, CC.CHECK_CLAUSE
                FROM
                    INFORMATION_SCHEMA.TABLE_CONSTRAINTS TC
                JOIN
                    INFORMATION_SCHEMA.CHECK_CONSTRAINTS CC
                    ON TC.CONSTRAINT_NAME = CC.CONSTRAINT_NAME
                    AND TC.CONSTRAINT_SCHEMA = CC.CONSTRAINT_SCHEMA
                WHERE
                    UPPER(TC.TABLE_SCHEMA) = UPPER(?)
                AND
                    TC.CONSTRAINT_TYPE = 'CHECK'
                AND
                    NOT (TC.CONSTRAINT_NAME LIKE 'SYS_CT_%'
                        AND UPPER(CC.CHECK_CLAUSE) LIKE '% IS NOT NULL')
                """);
        if (tableName != null) {
            sql.append(" AND TC.TABLE_NAME = ?");
        }
        if (StringUtil.isNotBlank(checkName)) {
            sql.append(" AND UPPER(TC.CONSTRAINT_NAME) = UPPER(?)");
        }
        sql.append(" ORDER BY TC.CONSTRAINT_NAME");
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
                        HsqldbCheck check = new HsqldbCheck(resultSet.getString("CONSTRAINT_NAME"));
                        check.setClause(HsqldbGeneratorUtil.stripSchemaTablePrefix(
                                resultSet.getString("CHECK_CLAUSE")));
                        check.setDbName(dbName);
                        check.setTableName(resultSet.getString("TABLE_NAME"));
                        checks.add(check);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.warn("hsqldb check constraints query failed", ex);
        }
        return checks;
    }

    private String columnType(ResultSet resultSet) throws SQLException {
        String dtd = resultSet.getString("DTD_IDENTIFIER");
        if (dtd != null && dtd.regionMatches(true, 0, "VARCHAR_IGNORECASE", 0, 18)) {
            return "VARCHAR_IGNORECASE";
        }
        String dataType = resultSet.getString("DATA_TYPE");
        if (StringUtil.isNotBlank(dataType)) {
            return dataType;
        }
        return "CHARACTER VARYING";
    }

    //    /**
    //     * 单作用域入口，按方言归属到库或模式。
    //     * 查询检查约束列表
    //     *
    //     * @param dbName    数据库名称
    //     * @param tableName 表名称
    //     * @return 检查约束列表
    //     */
    //    public List<HsqldbCheck> selectChecks(String dbName, String tableName) {
    //        return this.selectChecks(null, dbName, tableName);
    //    }

    @Override
    public List<HsqldbForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = this.schemaName(database, param.getSchema());
        String tableName = param.getTableName();
        DBObjects<HsqldbForeignKey> foreignKeys = new DBObjects<>();
        // 表名为空时查询作用域下所有表的外键
        if (StringUtil.isBlank(tableName)) {
            for (DBTable table : this.<DBTable>selectTablesSimple(database, schema)) {
                foreignKeys.addAll(this.selectForeignKeys(
                        new DBForeignKeySelectParam(database, schema, table.getName())));
            }
            return foreignKeys;
        }
        String canonical = this.canonicalObjectName(schema, tableName);
        for (HsqldbForeignKey foreignKey : HsqldbColumnDefinitionParser.foreignKeys(this.showCreate(schema, canonical))) {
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
        tableName = this.canonicalObjectName(schema, tableName);
        String sql = """
                SELECT
                    KCU.COLUMN_NAME
                FROM
                    INFORMATION_SCHEMA.KEY_COLUMN_USAGE KCU
                WHERE
                    UPPER(KCU.TABLE_SCHEMA) = UPPER(?)
                AND
                    KCU.TABLE_NAME = ?
                AND
                    KCU.CONSTRAINT_NAME IN (
                        SELECT CONSTRAINT_NAME
                        FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
                        WHERE UPPER(TABLE_SCHEMA) = UPPER(?)
                        AND TABLE_NAME = ?
                        AND CONSTRAINT_TYPE = 'PRIMARY KEY'
                    )
                ORDER BY
                    KCU.ORDINAL_POSITION
                """;
        List<String> primaryKeys = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            statement.setString(3, schema);
            statement.setString(4, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    primaryKeys.add(resultSet.getString("COLUMN_NAME"));
                }
            }
        } catch (Exception ex) {
            // 主键元数据不可用时保守返回空列表
            JulLog.debug("hsqldb primary keys is unavailable", ex);
        }
        return primaryKeys;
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
                SELECT TABLE_TYPE FROM INFORMATION_SCHEMA.TABLES
                WHERE UPPER(TABLE_SCHEMA) = UPPER(?) AND TABLE_NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, objectName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        && "VIEW".equalsIgnoreCase(resultSet.getString(1));
            }
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * Hsqldb 视图没有主键约束。对简单单表投影视图，按源表主键和 SELECT 别名推断主键列。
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
        int selectIndex = HsqldbGeneratorUtil.keywordIndex(definition, "SELECT", 0);
        int fromIndex = HsqldbGeneratorUtil.keywordIndex(definition, "FROM", selectIndex + 6);
        if (selectIndex < 0 || fromIndex < 0) {
            return List.of();
        }
        String selectList = definition.substring(selectIndex + 6, fromIndex);
        String fromClause = definition.substring(fromIndex + 4).trim();
        String tableClause = fromClause;
        for (String keyword : List.of("WHERE", "ORDER BY", "LIMIT", "OFFSET", "FETCH")) {
            int index = HsqldbGeneratorUtil.keywordIndex(tableClause, keyword, 0);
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
    private HsqldbViewUpdateMapping resolveViewUpdateMapping(Connection connection, String dbName, String schema,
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
        int selectIndex = HsqldbGeneratorUtil.keywordIndex(definition, "SELECT", 0);
        int fromIndex = HsqldbGeneratorUtil.keywordIndex(definition, "FROM", selectIndex + 6);
        if (selectIndex < 0 || fromIndex < 0) {
            return null;
        }
        String selectList = definition.substring(selectIndex + 6, fromIndex).trim();
        String fromClause = definition.substring(fromIndex + 4).trim();
        String tableClause = fromClause;
        for (String keyword : List.of("WHERE", "ORDER BY", "LIMIT", "OFFSET", "FETCH")) {
            int index = HsqldbGeneratorUtil.keywordIndex(tableClause, keyword, 0);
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
        HsqldbTable sourceTable = this.selectTableSimple(this.tableParam(null, schema, sourceTableName, false));
        if (sourceTable == null) {
            return null;
        }
        List<HsqldbColumn> sourceColumns = this.selectColumns(new DBColumnSelectParam(dbName, schema, sourceTable.getName()));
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
            HsqldbColumn sourceColumn = findColumn(new DBColumns<>(sourceColumns), sourceColumnName);
            if (sourceColumn != null) {
                String viewColumnName = StringUtil.blankToDefault(outputName, sourceColumn.getName());
                HsqldbColumn viewColumn = findColumn(viewColumns, viewColumnName);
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
                HsqldbColumn viewColumn = findColumn(viewColumns, viewColumnName);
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
                ? new HsqldbViewUpdateMapping(sourceTable.getName(), mappings, virtualColumns)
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
    private static HsqldbColumn findColumn(DBColumns<?> columns, String name) {
        if (columns == null || StringUtil.isBlank(name)) {
            return null;
        }
        return (HsqldbColumn) columns.stream()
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
        return HsqldbGeneratorUtil.unquote(value.substring(start).trim());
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
    //    public List<HsqldbIndex> selectIndexes(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        return this.loadIndexes(this.schemaName(dbName)).stream()
    //                .filter(item -> StringUtil.equalsIgnoreCase(item.getTableName(), tableName))
    //                .sorted(Comparator.comparing(HsqldbIndex::getName,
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
    //    public List<HsqldbIndex> indexes(String dbName, String tableName) {
    //        return this.selectIndexes(null, dbName, tableName);
    //    }

    @Override
    public List<HsqldbIndex> selectIndexes(DBIndexSelectParam param) {
        String idxName = param.getIndexName();
        String tableName = param.getTableName();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<HsqldbIndex> indexes = new ArrayList<>();
        // HSQLDB 2.x 无 INFORMATION_SCHEMA.INDEXES，索引信息在 SYSTEM_INDEXINFO；
        // 主键/唯一/外键约束自动生成的索引与约束同名，通过 NOT EXISTS 排除。
        String sql = """
                SELECT DISTINCT
                    I.INDEX_NAME, I.TABLE_NAME, I.NON_UNIQUE
                FROM
                    INFORMATION_SCHEMA.SYSTEM_INDEXINFO I
                JOIN
                    INFORMATION_SCHEMA.TABLES T
                    ON T.TABLE_SCHEMA = I.TABLE_SCHEM AND T.TABLE_NAME = I.TABLE_NAME
                WHERE
                    UPPER(I.TABLE_SCHEM) = UPPER(?)
                AND
                    T.TABLE_TYPE = 'BASE TABLE'
                AND
                    I.INDEX_NAME NOT LIKE 'SYS_%'
                AND
                    NOT EXISTS (
                        SELECT 1 FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS C
                        WHERE C.TABLE_SCHEMA = I.TABLE_SCHEM
                          AND C.TABLE_NAME = I.TABLE_NAME
                          AND C.CONSTRAINT_NAME = I.INDEX_NAME
                    )
                ORDER BY
                    I.INDEX_NAME
                """;
        try (PreparedStatement statement = this.connection().prepareStatement(sql)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String indexName = resultSet.getString("INDEX_NAME");
                    if (this.isAutoIndex(indexName)) {
                        continue;
                    }
                    HsqldbIndex index = new HsqldbIndex();
                    index.setName(indexName);
                    index.setTableName(resultSet.getString("TABLE_NAME"));
                    index.setDefinition(this.buildIndexDefinition(schema, indexName,
                            index.getTableName(), "BTREE"));
                    indexes.add(index);
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Load hsqldb indexes failed: {}", ex.getMessage());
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
        return this.showCreate(index.getName());
    }

    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        this.executeSqlSimple(database, schema, String.join(";\n", sqlList));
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
    //    public DBObjects<HsqldbTrigger> selectTriggers(String dbName, String tableName) {
    //        return this.selectTriggers(null, dbName, tableName);
    //    }

    @Override
    public List<HsqldbTrigger> selectTriggers(DBTriggerSelectParam param) {
        DBObjects<HsqldbTrigger> triggers = new DBObjects<>();
        for (HsqldbTrigger trigger : this.loadTriggers(this.schemaName(param.getDbName(), param.getSchema()))) {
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
        String sql = "DROP TRIGGER IF EXISTS "
                + HsqldbGeneratorUtil.qualified(this.schemaName(database, schema), triggerName);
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
    public HsqldbSequence selectSequence(DBSequenceSelectParam param) {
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
    private HsqldbSequence createSequenceInternal(HsqldbSequence sequence) {
        this.executeSqlSimple(null, this.schema(), HsqldbSequenceSqlGenerator.create(sequence));
        return this.selectSequenceInternal(sequence.getSchema(), sequence.getName());
    }

    @Override
    public List<HsqldbSequence> selectSequences(DBSequenceSelectParam param) {
        String sql = """
                SELECT
                    SEQUENCE_SCHEMA, SEQUENCE_NAME, START_WITH, NEXT_VALUE,
                    MINIMUM_VALUE, MAXIMUM_VALUE, INCREMENT, CYCLE_OPTION
                FROM INFORMATION_SCHEMA.SEQUENCES
                WHERE UPPER(SEQUENCE_SCHEMA) = UPPER(?)
                ORDER BY SEQUENCE_NAME
                """;
        List<HsqldbSequence> sequences = new ArrayList<>();
        try {
            String schema = this.schemaName(param.getDbName(), param.getSchema());
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        HsqldbSequence sequence = new HsqldbSequence();
                        sequence.setSchema(resultSet.getString("SEQUENCE_SCHEMA"));
                        sequence.setName(resultSet.getString("SEQUENCE_NAME"));
                        Object nextValue = resultSet.getObject("NEXT_VALUE");
                        Object startWith = resultSet.getObject("START_WITH");
                        if (nextValue != null) {
                            sequence.setCurrentVal(new BigInteger(nextValue.toString()));
                        } else if (startWith != null) {
                            sequence.setCurrentVal(new BigInteger(startWith.toString()));
                        }
                        Object minimum = resultSet.getObject("MINIMUM_VALUE");
                        if (minimum != null) {
                            sequence.setMinVal(new BigInteger(minimum.toString()));
                        }
                        Object maximum = resultSet.getObject("MAXIMUM_VALUE");
                        if (maximum != null) {
                            sequence.setMaxVal(new BigInteger(maximum.toString()));
                        }
                        Object increment = resultSet.getObject("INCREMENT");
                        if (increment != null) {
                            sequence.setIncrementBy(new BigInteger(increment.toString()));
                        }
                        sequence.setCycle("YES".equalsIgnoreCase(resultSet.getString("CYCLE_OPTION")));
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
    private HsqldbSequence selectSequenceInternal(String schema, String sequenceName) {
        DBSequenceSelectParam param = new DBSequenceSelectParam(null, schema, sequenceName);
        return this.selectSequences(param).stream()
                .filter(sequence -> StringUtil.equalsIgnoreCase(sequence.getName(), sequenceName))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        HsqldbSequence sequence = param.sequence();
        sequence.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.createSequenceInternal(sequence);
    }

    // 旧实现：无原对象时私有回读，已由 DBClient 参数携带 originalSequence 取代，原文注释保留待清理
    //    private HsqldbSequence alterSequenceInternal(String originalName, HsqldbSequence sequence) {
    //        HsqldbSequence original = this.selectSequenceInternal(sequence.getSchema(), originalName);
    //        for (String sql : HsqldbSequenceSqlGenerator.alter(originalName, original, sequence)) {
    //            this.executeSqlSimple(null, this.schema(), sql);
    //        }
    //        return this.selectSequenceInternal(sequence.getSchema(), sequence.getName());
    //    }

    @Override
    @SuppressWarnings("unchecked")
    public void alertSequence(DBSequenceAlertParam<?> param) {
        HsqldbSequence sequence = param.sequence();
        sequence.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        HsqldbSequence original = (HsqldbSequence) param.getOriginalSequence();
        if (original == null) {
            // 原序列必须随 DBSequenceAlertParam 经 DBClient 传入，禁止在 client 内部另走私有回读链路。
            throw new IllegalArgumentException("Original sequence is required for Hsqldb alertSequence");
        }
        String originalName = original.getName();
        for (String sql : HsqldbSequenceSqlGenerator.alter(originalName, original, sequence)) {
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
        this.executeSqlSimple(null, this.schema(), HsqldbSequenceSqlGenerator.drop(schema, sequenceName));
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
        HsqldbSequence source = this.selectSequenceInternal(scope, sourceName);
        if (source == null) {
            throw new IllegalArgumentException("Hsqldb sequence does not exist: " + sourceName);
        }
        if (this.selectSequenceInternal(scope, targetName) != null) {
            throw new IllegalArgumentException("Hsqldb sequence already exists: " + targetName);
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
    private HsqldbSequence renameSequenceInternal(String schema, String originalName, String targetName) {
        HsqldbSequence source = this.selectSequenceInternal(schema, originalName);
        if (source == null) {
            throw new IllegalArgumentException("Hsqldb sequence does not exist: " + originalName);
        }
        if (this.selectSequenceInternal(schema, targetName) != null) {
            throw new IllegalArgumentException("Hsqldb sequence already exists: " + targetName);
        }
        this.executeSqlSimple(null, this.schema(), "ALTER SEQUENCE "
                + HsqldbGeneratorUtil.qualified(schema, originalName)
                + " RENAME TO " + HsqldbGeneratorUtil.quote(targetName));
        return this.selectSequenceInternal(schema, targetName);
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        String database = sequence.getDbName();
        String schema = sequence.getSchema();
        String sequenceName = sequence.getName();
        HsqldbSequence full = this.selectSequence(new DBSequenceSelectParam(database, schema, sequenceName));
        return full == null ? null : ShellIndexHelper.stripTerminator(HsqldbSequenceSqlGenerator.create(full));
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
        this.executeSqlSimple(database, schemaName,
                "ALTER SEQUENCE " + HsqldbGeneratorUtil.qualified(schemaName, sequenceName)
                        + " RESTART WITH " + nextValue);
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
        viewName = this.canonicalObjectName(schema, viewName);
        String sql = """
                SELECT VIEW_DEFINITION FROM INFORMATION_SCHEMA.VIEWS
                WHERE UPPER(TABLE_SCHEMA) = UPPER(?) AND TABLE_NAME = ?
                """;
        try {
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                statement.setString(2, viewName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        return resultSet.getString(1);
                    }
                }
            }
        } catch (Exception ignore) {
            // 元数据不可用时返回 null
        }
        return null;
    }

    /**
     * 解析对象的规范名称。Hsqldb 未加引号的标识符统一按大写存储，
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
                SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES
                WHERE UPPER(TABLE_SCHEMA) = UPPER(?) AND UPPER(TABLE_NAME) = ?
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
            // 解析失败时按原名称处理
        }
        return objectName;
    }

    @Override
    public long sequenceSize(String dbName, String schema) {
        return this.selectSequences(new DBSequenceSelectParam(dbName, schema, null)).size();
    }

    // ===== 例程（函数/过程） =====

    @Override
    public HsqldbRoutine selectFunction(DBFunctionSelectParam entry) {
        return this.selectFunctions(entry).stream().findFirst().orElse(null);
    }

    @Override
    public List<HsqldbRoutine> selectFunctions(DBFunctionSelectParam entry) {
        List<HsqldbRoutine> routines = this.selectRoutines(entry.getDbName(), entry.getSchema(), "FUNCTION");
        if (StringUtil.isNotBlank(entry.getFunctionName())) {
            routines = routines.stream()
                    .filter(function -> StringUtil.equalsIgnoreCase(function.getName(), entry.getFunctionName()))
                    .toList();
        }
        if (entry.isFull()) {
            for (HsqldbRoutine routine : routines) {
                routine.setCreateDefinition(HsqldbRoutineSqlGenerator.create(routine));
            }
        }
        return routines;
    }

    @Override
    public HsqldbRoutine selectProcedure(DBProcedureSelectParam param) {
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
    private List<HsqldbRoutine> selectRoutines(String dbName, String schema, String routineType) {
        return this.selectRoutines(dbName, schema, routineType, true);
    }

    /**
     * 查询对象
     *
     * @param dbName      库名称，可为空
     * @param schema      模式名称，可为空
     * @param routineType 参数
     * @param bindClient  是否把例程参数绑定到界面控件
     * @return 结果
     */
    private List<HsqldbRoutine> selectRoutines(String dbName, String schema, String routineType,
                                               boolean bindClient) {
        String sql = """
                SELECT
                    ROUTINE_SCHEMA, ROUTINE_NAME, SPECIFIC_NAME, ROUTINE_TYPE, DATA_TYPE,
                    DTD_IDENTIFIER, SQL_DATA_ACCESS, ROUTINE_DEFINITION, IS_DETERMINISTIC
                FROM INFORMATION_SCHEMA.ROUTINES
                WHERE UPPER(ROUTINE_SCHEMA) = UPPER(?) AND ROUTINE_TYPE = ?
                ORDER BY ROUTINE_NAME
                """;
        List<HsqldbRoutine> routines = new ArrayList<>();
        try {
            schema = this.schemaName(dbName, schema);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                statement.setString(2, routineType);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        HsqldbRoutine routine = new HsqldbRoutine();
                        routine.setSchema(resultSet.getString("ROUTINE_SCHEMA"));
                        routine.setName(resultSet.getString("ROUTINE_NAME"));
                        routine.setSpecificName(resultSet.getString("SPECIFIC_NAME"));
                        routine.setType(resultSet.getString("ROUTINE_TYPE"));
                        routine.setDataType(resultSet.getString("DATA_TYPE"));
                        routine.setDataAccess(resultSet.getString("SQL_DATA_ACCESS"));
                        String definition = resultSet.getString("ROUTINE_DEFINITION");
                        routine.setDefinition(HsqldbRoutineSqlGenerator.extractBody(definition));
                        routine.setBody(definition);
                        routine.setDeterministic("YES".equalsIgnoreCase(resultSet.getString("IS_DETERMINISTIC")));
                        if (routine.isFunction()) {
                            HsqldbRoutineParam returnParam = new HsqldbRoutineParam();
                            returnParam.setReturnParam(true);
                            returnParam.setFunctionParam(true);
                            if (bindClient) {
                                returnParam.setDbClient(this);
                            }
                            String typeIdentifier = resultSet.getString("DTD_IDENTIFIER");
                            if (StringUtil.isBlank(typeIdentifier)) {
                                typeIdentifier = resultSet.getString("DATA_TYPE");
                            }
                            if (StringUtil.isNotBlank(typeIdentifier)) {
                                returnParam.setDtdIdentifier(typeIdentifier);
                            }
                            routine.setReturnParam(returnParam);
                            routine.setDataType(returnParam.getType());
                        }
                        this.loadRoutineParams(connection, routine, bindClient);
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
     * 查询例程参数信息。
     *
     * @param connection 连接
     * @param routine    例程
     */
    private void loadRoutineParams(Connection connection, HsqldbRoutine routine) throws SQLException {
        this.loadRoutineParams(connection, routine, true);
    }

    /**
     * 查询例程参数信息。
     *
     * @param connection 连接
     * @param routine    例程
     * @param bindClient 是否把参数绑定到界面控件
     */
    private void loadRoutineParams(Connection connection, HsqldbRoutine routine,
                                   boolean bindClient) throws SQLException {
        String sql = """
                SELECT
                    PARAMETER_NAME, PARAMETER_MODE, DTD_IDENTIFIER, DATA_TYPE, ORDINAL_POSITION
                FROM INFORMATION_SCHEMA.PARAMETERS
                WHERE UPPER(SPECIFIC_SCHEMA) = UPPER(?) AND SPECIFIC_NAME = ?
                AND IS_RESULT = 'NO'
                ORDER BY ORDINAL_POSITION
                """;
        List<HsqldbRoutineParam> params = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, routine.getSchema());
            statement.setString(2, routine.getSpecificName());
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    HsqldbRoutineParam param = new HsqldbRoutineParam();
                    if (bindClient) {
                        param.setDbClient(this);
                    }
                    String parameterName = resultSet.getString("PARAMETER_NAME");
                    if (StringUtil.isNotBlank(parameterName)) {
                        param.setName(parameterName);
                    }
                    String mode = resultSet.getString("PARAMETER_MODE");
                    param.setMode(StringUtil.isBlank(mode) ? "IN" : mode);
                    param.setFunctionParam(routine.isFunction());
                    param.setPosition(resultSet.getInt("ORDINAL_POSITION"));
                    String typeIdentifier = resultSet.getString("DTD_IDENTIFIER");
                    if (StringUtil.isBlank(typeIdentifier)) {
                        typeIdentifier = resultSet.getString("DATA_TYPE");
                    }
                    if (StringUtil.isNotBlank(typeIdentifier)) {
                        param.setDtdIdentifier(typeIdentifier);
                    }
                    params.add(param);
                }
            }
        }
        routine.setParams(params);
    }

    /**
     * 查询函数或过程。
     *
     * @param dbName 库名称
     * @param schema 模式名称
     * @param name   名称
     * @return 例程
     */
    public HsqldbRoutine selectRoutine(String dbName, String schema, String name) {
        HsqldbRoutine routine = this.selectFunction(this.functionParam(dbName, schema, name));
        return routine != null ? routine : this.selectProcedure(this.procedureParam(dbName, schema, name));
    }

    @Override
    public List<HsqldbRoutine> selectProcedures(DBProcedureSelectParam param) {
        List<HsqldbRoutine> routines = this.selectRoutines(param.getDbName(), param.getSchema(), "PROCEDURE");
        if (StringUtil.isNotBlank(param.getProcedureName())) {
            routines = routines.stream()
                    .filter(procedure -> StringUtil.equalsIgnoreCase(procedure.getName(), param.getProcedureName()))
                    .toList();
        }
        if (param.isFull()) {
            for (HsqldbRoutine routine : routines) {
                routine.setCreateDefinition(HsqldbRoutineSqlGenerator.create(routine));
            }
        }
        return routines;
    }

    /**
     * 新增函数（内部实现）。
     * <p>
     * 原 {@code createFunction(HsqldbRoutine)} 是契约入口的同名重载，会与
     * {@link #createFunction(DBFunctionCreateParam)} 形成两个公开入口，现降为私有辅助。
     *
     * @param function 函数
     * @return 已创建的函数
     */
    private HsqldbRoutine doCreateRoutine(HsqldbRoutine routine) {
        if (routine == null) {
            throw new IllegalArgumentException("Hsqldb routine is required");
        }
        if (StringUtil.isBlank(routine.getType())) {
            routine.setType("FUNCTION");
        }
        this.executeSqlSimple(null, this.schema(), HsqldbRoutineSqlGenerator.create(routine));
        if (routine.isProcedure()) {
            return this.selectProcedure(this.procedureParam(null, routine.getSchema(), routine.getName()));
        }
        return this.selectFunction(this.functionParam(null, routine.getSchema(), routine.getName()));
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        if (param == null || !(param.getFunction() instanceof HsqldbRoutine function)) {
            throw new IllegalArgumentException("Hsqldb requires a routine to create a function");
        }
        function.setType("FUNCTION");
        function.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.doCreateRoutine(function);
    }

    /**
     * 修改函数。HSQLDB 2.x 不支持 ALTER FUNCTION，采用 DROP FUNCTION + CREATE FUNCTION。
     *
     * @param originalName 原函数名
     * @param function     新函数
     * @return 修改后的函数
     */
    private HsqldbRoutine alterFunction(String originalName, HsqldbRoutine function) {
        function.setType("FUNCTION");
        this.dropFunctionInternal(function.getSchema(), originalName);
        return this.doCreateRoutine(function);
    }

    /**
     * 创建对象
     *
     * @param routine 参数
     * @return 结果
     */
    public HsqldbRoutine createRoutine(HsqldbRoutine routine) {
        return this.doCreateRoutine(routine);
    }

    /**
     * 修改对象
     *
     * @param originalName 参数
     * @param routine 参数
     * @return 结果
     */
    public HsqldbRoutine alterRoutine(String originalName, HsqldbRoutine routine) {
        if (routine.isProcedure()) {
            this.dropProcedureInternal(routine.getSchema(), originalName);
        } else {
            routine.setType("FUNCTION");
            this.dropFunctionInternal(routine.getSchema(), originalName);
        }
        return this.doCreateRoutine(routine);
    }

    /**
     * 删除函数。
     *
     * @param schema       模式
     * @param functionName 函数名称
     */
    private void dropFunctionInternal(String schema, String functionName) {
        this.executeSqlSimple(null, this.schema(),
                HsqldbRoutineSqlGenerator.drop(schema, functionName, "FUNCTION"));
    }

    /**
     * 删除过程。
     *
     * @param schema        模式
     * @param procedureName 过程名称
     */
    private void dropProcedureInternal(String schema, String procedureName) {
        this.executeSqlSimple(null, this.schema(),
                HsqldbRoutineSqlGenerator.drop(schema, procedureName, "PROCEDURE"));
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
        HsqldbRoutine function = (HsqldbRoutine) param.getFunction();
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
    private HsqldbRoutine cloneFunctionInternal(String schema, String sourceName, String targetName) {
        HsqldbRoutine source = this.selectFunction(this.functionParam(null, schema, sourceName));
        if (source == null) {
            throw new IllegalArgumentException("Hsqldb function does not exist: " + sourceName);
        }
        if (this.selectFunction(this.functionParam(null, schema, targetName)) != null) {
            throw new IllegalArgumentException("Hsqldb function already exists: " + targetName);
        }
        source.setName(targetName);
        source.setSpecificName(null);
        return this.doCreateRoutine(source);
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
        HsqldbRoutine source = this.selectProcedure(new DBProcedureSelectParam(null, scope, procedureName));
        if (source == null) {
            throw new IllegalArgumentException("Hsqldb procedure does not exist: " + procedureName);
        }
        if (this.selectProcedure(new DBProcedureSelectParam(null, scope, newProcedureName)) != null) {
            throw new IllegalArgumentException("Hsqldb procedure already exists: " + newProcedureName);
        }
        source.setName(newProcedureName);
        source.setSpecificName(null);
        this.doCreateRoutine(source);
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
        HsqldbRoutine routine = this.selectFunction(this.functionParam(function.getDbName(), function.getSchema(), function.getName()));
        if (routine == null) {
            return null;
        }
        return ShellIndexHelper.stripTerminator(HsqldbRoutineSqlGenerator.create(routine));
    }

    @Override
    public String showCreateProcedure(DBProcedure procedure) {
        if (procedure == null || StringUtil.isBlank(procedure.getName())) {
            return null;
        }
        HsqldbRoutine routine = this.selectProcedure(
                this.procedureParam(procedure.getDbName(), procedure.getSchema(), procedure.getName()));
        if (routine == null) {
            return null;
        }
        return ShellIndexHelper.stripTerminator(HsqldbRoutineSqlGenerator.create(routine));
    }

    @Override
    public void dropProcedure(DBProcedure procedure) throws Exception {
        this.dropProcedureInternal(procedure.getSchema(), procedure.getName());
    }

    /**
     * 重命名函数。
     *
     * @param schema       模式
     * @param originalName 原函数名
     * @param targetName   新函数名
     * @return 新函数
     */
    private HsqldbRoutine renameFunctionInternal(String schema, String originalName, String targetName) {
        HsqldbRoutine source = this.selectFunction(this.functionParam(null, schema, originalName));
        if (source == null) {
            throw new IllegalArgumentException("Hsqldb function does not exist: " + originalName);
        }
        if (this.selectRoutine(null, schema, targetName) != null) {
            throw new IllegalArgumentException("Hsqldb function already exists: " + targetName);
        }
        source.setName(targetName);
        source.setSpecificName(null);
        // 先按新名创建、成功后再删旧；建失败（例如重名）原函数不受影响，删旧失败补偿删新建
        this.rebuildCreateFirst("Hsqldb function " + originalName,
                () -> this.doCreateRoutine(source),
                () -> this.dropFunctionInternal(schema, originalName),
                () -> this.dropFunctionInternal(schema, targetName));
        return source;
    }

    /**
     * 重命名过程。
     *
     * @param schema       模式
     * @param originalName 原过程名
     * @param targetName   新过程名
     * @return 新过程
     */
    private HsqldbRoutine renameProcedureInternal(String schema, String originalName, String targetName) {
        HsqldbRoutine source = this.selectProcedure(this.procedureParam(null, schema, originalName));
        if (source == null) {
            throw new IllegalArgumentException("Hsqldb procedure does not exist: " + originalName);
        }
        if (this.selectRoutine(null, schema, targetName) != null) {
            throw new IllegalArgumentException("Hsqldb procedure already exists: " + targetName);
        }
        source.setName(targetName);
        source.setSpecificName(null);
        this.rebuildCreateFirst("Hsqldb procedure " + originalName,
                () -> this.doCreateRoutine(source),
                () -> this.dropProcedureInternal(schema, originalName),
                () -> this.dropProcedureInternal(schema, targetName));
        return source;
    }

    @Override
    public int functionSize(String database, String schema) {
        String sql = """
                SELECT COUNT(*) FROM INFORMATION_SCHEMA.ROUTINES
                WHERE UPPER(ROUTINE_SCHEMA) = UPPER(?) AND ROUTINE_TYPE = 'FUNCTION'
                """;
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    @Override
    public int procedureSize(String database, String schema) {
        String sql = """
                SELECT COUNT(*) FROM INFORMATION_SCHEMA.ROUTINES
                WHERE UPPER(ROUTINE_SCHEMA) = UPPER(?) AND ROUTINE_TYPE = 'PROCEDURE'
                """;
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    // ===== 记录 =====

    @Override
    public HsqldbRecord selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey> param =
                (DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<HsqldbColumn> columns = param.getColumns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName()));
            param.setColumns(columns);
        }
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(HsqldbGeneratorUtil.qualified(schema, param.getTableName()))
                .append(" WHERE ");
        try {
            Object value;
            if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
                value = param.getPrimaryKey().data();
                builder.append(HsqldbGeneratorUtil.quote(param.getPrimaryKey().getColumnName()));
                builder.append(value == null ? " IS NULL" : " = ?");
            } else {
                String filter = DBUtil.buildCondition(param.getFilters());
                if (StringUtil.isBlank(filter)) {
                    return null;
                }
                builder.append(filter);
                value = null;
            }
            builder.append(" LIMIT 1");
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
                    HsqldbRecord record = new HsqldbRecord(columns, param.isReadonly());
                    for (HsqldbColumn column : columns) {
                        Object data = resultSet.getObject(column.getName());
                        record.putValue(column, ShellHsqldbDataUtil.valueStandardization(column, data));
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
        DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey> param = (DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ")
                .append(HsqldbGeneratorUtil.qualified(schema,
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
    public List<Map<String, Object>> selectRecords(String objectName, List<HsqldbColumn> columns,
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
    public List<Map<String, Object>> selectRecords(String objectName, List<HsqldbColumn> columns,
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
                                                   List<HsqldbColumn> columns, long offset, int limit) {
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
                                                   List<HsqldbColumn> columns, long offset, int limit,
                                                   String filter) {
        if (CollectionUtil.isEmpty(columns)) {
            return List.of();
        }
        schema = this.schemaName(database, schema);
        objectName = this.canonicalObjectName(schema, objectName);
        String columnSql = columns.stream()
                .map(column -> ShellHsqldbHelper.quote(column.getName()))
                .collect(java.util.stream.Collectors.joining(", "));
        String sql = "SELECT " + columnSql + " FROM " + HsqldbGeneratorUtil.qualified(schema, objectName)
                + whereSql(filter) + " LIMIT ? OFFSET ?";
        List<Map<String, Object>> records = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (java.sql.PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, Math.max(0, limit));
                statement.setLong(2, Math.max(0L, offset));
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        Map<String, Object> record = new HashMap<>();
                        for (int index = 0; index < columns.size(); index++) {
                            HsqldbColumn column = columns.get(index);
                            Object value = resultSet.getObject(index + 1);
                            record.put(column.getName(), ShellHsqldbDataUtil.valueStandardization(column, value));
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
    public List<HsqldbRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey> param = (DBRecordSelectParam<HsqldbColumn, HsqldbRecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        param.setTableName(this.canonicalObjectName(schema, param.getTableName()));
        List<HsqldbColumn> columns = param.getColumns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName()));
            param.setColumns(columns);
        }
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(HsqldbGeneratorUtil.qualified(schema, param.getTableName()));
        try {
            String filter = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filter)) {
                builder.append(" WHERE ").append(filter);
            }
            if (param.hasPageControl()) {
                builder.append(" LIMIT ? OFFSET ?");
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                if (param.hasPageControl()) {
                    statement.setLong(index++, Math.max(0L, param.getLimit()));
                    statement.setLong(index, Math.max(0L, param.getStart()));
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    List<HsqldbRecord> records = new ArrayList<>();
                    while (resultSet.next()) {
                        HsqldbRecord record = new HsqldbRecord(columns, param.isReadonly());
                        for (HsqldbColumn column : columns) {
                            Object value = resultSet.getObject(column.getName());
                            record.putValue(column, ShellHsqldbDataUtil.valueStandardization(column, value));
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
        String table = HsqldbGeneratorUtil.qualified(schema, param.getTableName());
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
                builder.append(values.stream().map(item -> HsqldbGeneratorUtil.quote(item.column()))
                        .collect(Collectors.joining(", ")));
                builder.append(") VALUES (");
                builder.append(String.join(", ", Collections.nCopies(values.size(), "?")));
                builder.append(')');
            }
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection();
            String keyColumn = param.getPrimaryKey() != null
                    && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())
                    ? param.getPrimaryKey().getColumnName() : null;
            boolean returnGenerated = param.getPrimaryKey() != null && param.getPrimaryKey().shouldReturnData();
            try (PreparedStatement statement = keyColumn == null
                    ? connection.prepareStatement(sql)
                    : connection.prepareStatement(sql, new String[]{keyColumn})) {
                int index = 1;
                for (DBColumnValue value : values) {
                    statement.setObject(index++, value.value());
                }
                return this.executeWriteTransaction(connection, () -> {
                    int count = statement.executeUpdate();
                    if (returnGenerated) {
                        Long generated = null;
                        if (keyColumn != null) {
                            generated = this.getGeneratedKeys(statement);
                        }
                        if (generated == null || generated == 0L) {
                            generated = this.currentIdentity(connection);
                        }
                        param.getPrimaryKey().setReturnData(generated);
                    }
                    return count;
                });
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 读取当前连接最近一次插入生成的自增主键值。
     *
     * @param connection 连接
     * @return 自增主键值，不可用时返回 null
     */
    private Long currentIdentity(Connection connection) {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("CALL IDENTITY()")) {
            return resultSet.next() ? resultSet.getLong(1) : null;
        } catch (Exception ex) {
            JulLog.debug("Read hsqldb identity failed: {}", ex.getMessage());
            return null;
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
                .append(HsqldbGeneratorUtil.qualified(schema, param.getTableName())).append(" SET ");
        builder.append(values.stream().map(item -> HsqldbGeneratorUtil.quote(item.column()) + " = ?")
                .collect(java.util.stream.Collectors.joining(", ")));
        List<DBColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new DBColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("Hsqldb update condition is empty");
        }
        builder.append(" WHERE ");
        builder.append(conditions.stream().map(item -> HsqldbGeneratorUtil.quote(item.column())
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
            throw new IllegalArgumentException("Hsqldb delete condition is empty");
        }
        StringBuilder builder = new StringBuilder("DELETE FROM ")
                .append(HsqldbGeneratorUtil.qualified(schema, param.getTableName())).append(" WHERE ");
        builder.append(conditions.stream().map(item -> HsqldbGeneratorUtil.quote(item.column())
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
                    ShellHsqldbDataUtil.jdbcValue(entry.getKey(), entry.getValue())));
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
            DBColumn column = entry.getKey();
            if (column.isGenerated()) {
                continue;
            }
            Object value = ShellHsqldbDataUtil.jdbcValue(column, entry.getValue());
            if (value == null || ShellRecordUtil.isUnresolvedDefaultExpression(column, value)) {
                continue;
            }
            values.add(new DBColumnValue(column.getName(), value));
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
                result += statement.executeUpdate(sql);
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
            JulLog.warn("Restore hsqldb schema failed: {}", ex.getMessage());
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
    public ShellHsqldbExecuteResult executeSingleSql(String sql) {
        DBQueryResults<ShellHsqldbExecuteResult> results =
                (DBQueryResults<ShellHsqldbExecuteResult>) this.executeSql(null, this.schema(), sql);
        return this.firstExecuteResult(results);
    }

    @Override
    public ShellHsqldbExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellHsqldbExecuteResult> results =
                (DBQueryResults<ShellHsqldbExecuteResult>) this.executeSql(dbName, schema, sql);
        return this.firstExecuteResult(results);
    }

    /**
     * firstExecuteResult
     *
     * @param results 参数
     * @return 结果
     */
    private ShellHsqldbExecuteResult firstExecuteResult(DBQueryResults<ShellHsqldbExecuteResult> results) {
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (ShellHsqldbExecuteResult result : results.getResults()) {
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

    //    public DBQueryResults<ShellHsqldbExecuteResult> executeSql(String sql) {
    //        return this.executeSql(this.schema(), sql);
    //    }

    @Override
    public DBQueryResults<ShellHsqldbExecuteResult> executeSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellHsqldbExecuteResult> results = new DBQueryResults<>();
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
                    && sqlList.stream().noneMatch(ShellHsqldbHelper::isTransactionControl);
            if (transactional) {
                connection.setAutoCommit(false);
            }
            statement = connection.createStatement();
            for (String execSql : sqlList) {
                failedSql = execSql;
                ShellHsqldbExecuteResult result = new ShellHsqldbExecuteResult();
                result.setContent(execSql);
                long startTime = System.nanoTime();
                try {
                    String transactionCommand = ShellHsqldbHelper.transactionCommand(execSql);
                    if ("BEGIN".equals(transactionCommand)) {
                        connection.setAutoCommit(false);
                    } else if ("COMMIT".equals(transactionCommand) || "END".equals(transactionCommand)) {
                        connection.commit();
                        connection.setAutoCommit(true);
                    } else if ("ROLLBACK".equals(transactionCommand)) {
                        connection.rollback();
                        connection.setAutoCommit(true);
                    } else {
                        if ("SAVEPOINT".equals(transactionCommand) && connection.getAutoCommit()) {
                            connection.setAutoCommit(false);
                        }
                        boolean hasResult = statement.execute(execSql);
                        if (hasResult) {
                            try (ResultSet resultSet = statement.getResultSet()) {
                                result.parseResult(resultSet, connection, this.isReadonly());
                                for (HsqldbColumn column : result.getColumns()) {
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
    private void enrichExecuteResult(ShellHsqldbExecuteResult result, String sql, String schema) {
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
            List<HsqldbColumn> tableColumns = this.selectColumns(
                    new DBColumnSelectParam(schema, schema, tableName));
            result.enrichColumns(tableColumns);
        } catch (Exception ex) {
            JulLog.warn("Failed to enrich Hsqldb query result columns: {}", ex.getMessage());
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
                    && sqlList.stream().noneMatch(ShellHsqldbHelper::isTransactionControl);
            if (transactional) {
                connection.setAutoCommit(false);
            }
            for (String execSql : sqlList) {
                Statement statement = connection.createStatement();
                String transactionCommand = ShellHsqldbHelper.transactionCommand(execSql);
                if ("BEGIN".equals(transactionCommand)) {
                    connection.setAutoCommit(false);
                    statement.close();
                } else if ("COMMIT".equals(transactionCommand) || "END".equals(transactionCommand)) {
                    connection.commit();
                    connection.setAutoCommit(true);
                    statement.close();
                } else if ("ROLLBACK".equals(transactionCommand)) {
                    connection.rollback();
                    connection.setAutoCommit(true);
                    statement.close();
                } else {
                    if ("SAVEPOINT".equals(transactionCommand) && connection.getAutoCommit()) {
                        connection.setAutoCommit(false);
                    }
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
//        DBQueryResults<ShellHsqldbExecuteResult> results =
//                (DBQueryResults<ShellHsqldbExecuteResult>) this.executeSql(null, this.schema(), sql);
//        if (!results.isSuccess()) {
//            throw new ShellException(results.getErrMsg());
//        }
//    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        DBQueryResults<ShellHsqldbExecuteResult> results =
                this.executeSql(database, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    @Override
    public DBQueryResults<ShellHsqldbExecuteResult> explainSql(String database, String schema, String sql) {
        String scope = this.schemaName(database, schema);
        DBQueryResults<ShellHsqldbExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String explain = statement.trim().toUpperCase(Locale.ROOT).startsWith("EXPLAIN")
                    ? statement : "EXPLAIN PLAN FOR " + statement;
            DBQueryResults<ShellHsqldbExecuteResult> one =
                    (DBQueryResults<ShellHsqldbExecuteResult>) this.executeSql(database, scope, explain);
            if (one.getResults() != null) {
                for (ShellHsqldbExecuteResult result : one.getResults()) {
                    result.setContent(statement);
                    results.addResult(result);
                }
            }
            if (!one.isSuccess()) {
                results.setErrMsg(one.getErrMsg());
                break;
            }
        }
        return results;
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
            JulLog.warn("Restore hsqldb auto commit failed", ex);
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
            if (resultSet.next()) {
                long value = resultSet.getLong(1);
                if (value != 0L) {
                    return value;
                }
            }
        }
        // HSQLDB 不带列名时 Statement.getGeneratedKeys 可能返回 0，回退同连接 IDENTITY()
        return this.currentIdentity(statement.getConnection());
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
        return "HSQLDB " + this.selectVersion();
    }

    @Override
    public String selectVersion() {
        try {
            String version = this.queryString("VALUES DATABASE_VERSION()");
            if (StringUtil.isNotBlank(version)) {
                return version.trim();
            }
        } catch (Exception ex) {
            JulLog.debug("Query hsqldb version failed: {}", ex.getMessage());
        }
        try {
            return this.connection().getMetaData().getDatabaseProductVersion();
        } catch (Exception ex) {
            return "";
        }
    }

    // ===== 特性 =====

    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        this.executeSqlSimple(null, this.schema(),
                "SET DATABASE REFERENTIAL INTEGRITY " + (enabled ? "TRUE" : "FALSE"));
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        if (param == null || !(param.getProcedure() instanceof HsqldbRoutine procedure)) {
            throw new IllegalArgumentException("Hsqldb requires a routine to create a procedure");
        }
        procedure.setType("PROCEDURE");
        procedure.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.doCreateRoutine(procedure);
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        if (param == null || !(param.getProcedure() instanceof HsqldbRoutine procedure)) {
            throw new IllegalArgumentException("Hsqldb requires a routine to alter a procedure");
        }
        procedure.setType("PROCEDURE");
        procedure.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.dropProcedureInternal(procedure.getSchema(), procedure.getName());
        this.doCreateRoutine(procedure);
    }

    @Override
    public void renameProcedure(DBRenameParam entry) {
        String scope = this.schemaName(entry.getDbName(), entry.getSchema());
        this.renameProcedureInternal(scope, entry.getName(), entry.getNewName());
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return feature == DBFeature.CHECK;
    }

}
