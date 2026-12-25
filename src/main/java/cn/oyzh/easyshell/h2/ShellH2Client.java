package cn.oyzh.easyshell.h2;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.h2.object.H2Check;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
import cn.oyzh.easyshell.h2.object.H2Database;
import cn.oyzh.easyshell.h2.object.H2ForeignKey;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.generator.sequence.H2SequenceSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.view.H2ViewAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.view.H2ViewCreateSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Record;
import cn.oyzh.easyshell.h2.object.H2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.h2.object.H2ViewUpdateMapping;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.h2.ShellH2ExecuteResult;
import cn.oyzh.easyshell.util.h2.ShellH2ColumnUtil;
import cn.oyzh.easyshell.util.h2.ShellH2DataUtil;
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
 * H2 数据库客户端。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellH2Client implements ShellBaseClient, DBClient {

    // ===== 连接与属性 =====

    /**
     * ShellH2Client
     *
     * @param shellConnect 参数
     */
    public ShellH2Client(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    @Override
    public String scopeOf(String database, String schema) {
        return this.schemaName(database, schema);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.H2;
    }

    @Override
    public ShellH2ConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellH2ConnManager();
            this.connManager.setConfig(ShellH2Helper.connConfig(this.shellConnect));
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
     * 获取 H2 连接配置。
     *
     * @return 连接配置
     */
    public ShellH2ConnConfig h2Config() {
        return this.getConnManager().h2Config();
    }

    /**
     * 获取当前默认数据库名称。H2 为单库：文件模式为文件名（不含 .mv.db 后缀），
     * 内存模式为库名，远程模式为 database 字段。
     *
     * @return 默认数据库名称
     */
    public String defaultDatabaseName() {
        ShellH2ConnConfig config = this.h2Config();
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
     * <p>H2 为单库，未显式指定时使用连接对应的默认库。</p>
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
            JulLog.warn("H2 client close error", ex);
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
        ShellH2ColumnUtil.init();
        this.registerStateListener();
        this.state.set(ShellConnState.CONNECTING);
        try {
            this.getConnManager().setConnectTimeout(Math.max(1, timeout / 1000));
            Connection connection = this.connection();
            if (connection == null || !connection.isValid(Math.max(1, timeout / 1000))) {
                throw new ShellException("H2 connection is invalid");
            }
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            IOUtil.close(this.connManager);
            this.connManager = null;
            JulLog.warn("H2 client start error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    // ===== 库与模式 =====

    @Override
    public List<H2Database> selectDatabases() {
        return List.of(this.database(this.defaultDatabaseName()));
    }

    /**
     * 查询指定模式。
     *
     * @param name 模式名称
     * @return 模式；不存在时返回 null
     */
    public H2Schema findSchema(String name) {
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return this.<H2Schema>selectSchemas(null).stream()
                .filter(schema -> StringUtil.equalsIgnoreCase(schema.getName(), name))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<H2Schema> selectSchemas(String database) {
        String sql = """
                SELECT SCHEMA_NAME, SCHEMA_OWNER
                FROM INFORMATION_SCHEMA.SCHEMATA
                ORDER BY SCHEMA_NAME
                """;
        List<H2Schema> schemas = new ArrayList<>();
        try {
            Connection connection = this.connection(database);
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    H2Schema schema = new H2Schema();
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
//     * 获取H2数据库与连接信息。
//     *
//     * @return 数据库信息
//     */
//    public H2Database database() {
//        return this.database(this.defaultDatabaseName());
//    }

    // 旧实现：databases() 与契约入口 selectDatabases() 完全重复，已并入 selectDatabases()，原文注释保留待清理
//    /**
//     * 查询数据库列表。H2 单库固定返回当前默认库。
//     *
//     * @return 数据库列表
//     */
//    public List<H2Database> databases() {
//        return List.of(this.database(this.defaultDatabaseName()));
//    }

    @Override
    public H2Database database(String dbName) {
        try {
            ShellH2ConnConfig config = this.h2Config();
            H2Database database = new H2Database();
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
                database.setFilePath((config.isUseSSL() ? "ssl://" : "tcp://") + host + "/" + config.getDatabase());
            }
            try {
                database.setIsolationLevel(this.queryString(
                        "SELECT ISOLATION_LEVEL FROM INFORMATION_SCHEMA.SESSIONS WHERE SESSION_ID = SESSION_ID()"));
            } catch (Exception ignored) {
                database.setIsolationLevel("READ COMMITTED");
            }
            return database;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 获取当前默认模式名称。
     * <p>H2 的对象归属模式层级，默认模式固定为 PUBLIC。</p>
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
    public H2Schema schema(String dbName, String schema) {
        return this.<H2Schema>selectSchemas(dbName).stream()
                .filter(s -> StringUtil.equalsIgnoreCase(s.getName(), schema))
                .findFirst()
                .orElse(null);
    }

    @Override
    public DBSchema newSchema() {
        return new H2Schema();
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
        return this.h2Config() == null ? null : this.h2Config().getUser();
    }

    @Override
    public boolean existSchema(String database, String schema) {
        return this.findSchema(schema) != null;
    }

    @Override
    public void createSchema(DBSchema schema) {
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            throw new IllegalArgumentException("H2 schema name is empty");
        }
        this.executeSqlSimple(null, this.schema(), "CREATE SCHEMA " + H2GeneratorUtil.quote(schema.getName().trim()));
    }

    // 旧实现：createSchema(String) 是契约入口的便捷重载（额外返回新对象），已降为私有辅助，调用方统一走 createSchema(DBSchema)
//    /**
//     * 创建模式。
//     *
//     * @param name 模式名称
//     * @return 新模式
//     */
//    public H2Schema createSchema(String name) {
//        if (StringUtil.isBlank(name)) {
//            throw new IllegalArgumentException("H2 schema name is empty");
//        }
//        this.executeSqlSimple("CREATE SCHEMA " + H2GeneratorUtil.quote(name.trim()));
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
            throw new IllegalArgumentException("H2 schema name is empty");
        }
        if (StringUtil.equalsIgnoreCase(originalName, targetName)) {
            return;
        }
        this.executeSqlSimple(null, this.schema(), "ALTER SCHEMA " + H2GeneratorUtil.quote(originalName)
                + " RENAME TO " + H2GeneratorUtil.quote(targetName.trim()));
    }

    /**
     * 修改模式。
     * <p>
     * 与其他方言保持同一入口：按 {@code originalName → name} 生成重命名语句；
     * 名称未变化时视为成功，不产生任何 SQL。
     *
     * @param schema 模式
     * @return 修改成功返回 true
     */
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
        throw new ShellException("H2 does not support dropping databases via a database connection");
    }

    private final ShellConnect shellConnect;

    private ShellH2ConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =

            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    @Override
    public boolean dropSchema(String dbName, String schema) {
        String name = this.schemaName(dbName, schema);
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("H2 schema name is empty");
        }
        this.executeSqlSimple(null, this.schema(), "DROP SCHEMA " + H2GeneratorUtil.quote(name) + " CASCADE");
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
//            throw new IllegalArgumentException("H2 schema name is empty");
//        }
//        this.executeSqlSimple("DROP SCHEMA " + H2GeneratorUtil.quote(name) + " CASCADE");
//    }

    /**
     * 查询数据库名称列表。H2 单库固定返回当前默认库。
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
    //    public H2Table selectTable(String tableName) {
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
    //    public H2Table selectTableSimple(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(null, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        param.setTableName(tableName);
    //        return this.selectTable(param);
    //    }

    @Override
    public H2Table selectTable(DBTableSelectParam entry) {
        DBTableSelectParam selectParam = new DBTableSelectParam(entry.getDbName(), entry.getSchema());
        selectParam.setTableName(entry.getTableName());
        selectParam.setFull(entry.isFull());
        List<H2Table> tables = this.selectTables(selectParam);
        H2Table table = tables.stream()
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
    //    public List<H2Table> selectTablesSimple(String database, String schema) {
    //        String dbName = this.scopeOf(database, schema);
    //        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
    //        param.setFull(false);
    //        param.setDbName(dbName);
    //        return this.selectTables(param);
    //    }

    @Override
    public List<H2Table> selectTables(DBTableSelectParam entry) {
        String schema = this.schemaName(entry.getDbName(), entry.getSchema());
        String sql = """
                SELECT
                    TABLE_NAME, REMARKS
                FROM
                    INFORMATION_SCHEMA.TABLES
                WHERE
                    UPPER(TABLE_SCHEMA) = UPPER(?)
                AND
                    TABLE_TYPE = 'BASE TABLE'
                ORDER BY
                    TABLE_NAME
                """;
        List<H2Table> tables = new ArrayList<>();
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
                        H2Table table = new H2Table();
                        table.setSchema(schema);
                        table.setName(tableName);
                        table.setComment(resultSet.getString("REMARKS"));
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
        DBTableCreateParam<H2Table> param = (DBTableCreateParam<H2Table>) p;
        H2Table table = param.getTable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        if (StringUtil.isBlank(table.getSchema())) {
            table.setSchema(schema);
        }
        List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, H2TableCreateSqlGenerator.class);
        for (String sql : sqlList) {
            this.executeSqlSimple(null, this.schema(), sql);
        }
        for (String commentSql : H2TableCreateSqlGenerator.commentSql(
                schema, table.getName(), table.getComment(), param.getColumns())) {
            this.executeSqlSimple(null, this.schema(), commentSql);
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        H2Table target = (H2Table) param.getTable();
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
        H2Table source = this.selectTable(this.tableParam(null, schema, originalName));
        if (source == null) {
            throw new IllegalArgumentException("H2 table does not exist: " + originalName);
        }
        // 生成器以源表对象承载原状、以参数承载目标状，此处按该契约组装。
        // 选项面板的「表级约束」也要随保存落库：先把库中现存约束写入原始快照，
        // 再写入界面目标值，生成器据此产出 DROP/ADD CONSTRAINT。
        String originalConstraints = this.tableConstraints(
                schema, originalName, target.getConstraints());
        source.originalData().put("constraints", StringUtil.blankToDefault(originalConstraints, null));
        source.setConstraints(target.getConstraints());
        DBTableAlertParam<H2Table> alertParam = new DBTableAlertParam<>(source);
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
        Map<String, H2View> savedViews = this.loadReferencedViews(schema, originalName);
        for (H2View view : savedViews.values()) {
            this.executeSqlSimple(null, this.schema(), "DROP VIEW IF EXISTS "
                    + H2GeneratorUtil.qualified(schema, view.getName()) + " CASCADE");
        }
        try {
            String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam, H2TableAlertSqlGenerator.class);
            if (StringUtil.isNotBlank(sql)) {
                this.executeSqlSimple(null, this.schema(), sql);
            }
        } catch (Exception ex) {
            this.restoreViews(schema, savedViews, originalName, target.getName(), new ArrayList<DBColumn>(param.getColumns()));
            throw new ShellException(ex);
        }
        this.restoreViews(schema, savedViews, originalName, target.getName(), new ArrayList<DBColumn>(param.getColumns()));
    }

    /**
     * 读取库中现存的选项面板表级约束，拼成原始约束文本快照。
     *
     * <p>选项面板在设计页加载时来自 {@link H2ColumnDefinitionParser#baseTableConstraints(String)}，
     * 其中包含 UNIQUE 等具名约束；原始快照必须与之一致，否则未改动的 UNIQUE 会被判为新增，
     * 生成器重复 ADD 触发 "Constraint already exists"（H2 为约束自动命名如 CONSTRAINT_35）。</p>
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
        String base = H2ColumnDefinitionParser.baseTableConstraints(createSql);
        if (StringUtil.isNotBlank(base)) {
            original.add(base.trim());
        }
        // 兼容「CHECK 约束直接写在选项面板」的场景：只回填目标文本里出现的 CHECK，
        // 避免把检查页签或列级 CHECK 当成表级约束重复 DROP。
        String upperTarget = targetConstraints.toUpperCase(Locale.ROOT);
        List<H2Check> checks = H2ColumnDefinitionParser.checks(createSql);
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
    private Map<String, H2View> loadReferencedViews(String schema, String tableName) {
        Map<String, H2View> result = new LinkedHashMap<>();
        for (H2View view : this.<H2View>selectViews(null, schema)) {
            if (view != null && StringUtil.isNotBlank(view.getDefinition())
                    && H2GeneratorUtil.referencesTable(view.getDefinition(), tableName)) {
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
    private void restoreViews(String schema, Map<String, H2View> savedViews,
                              String oldTableName, String newTableName,
                              List<? extends DBColumn> targetColumns) {
        if (savedViews.isEmpty()) {
            return;
        }
        Set<String> existing = this.<H2View>selectViewsSimple(null, schema).stream()
                .map(H2View::getName)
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
        List<H2View> pending = savedViews.entrySet().stream()
                .filter(entry -> !existing.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        for (H2View view : pending) {
            String definition = H2GeneratorUtil.replaceColumnReferences(
                    view.getDefinition(), columnRenames);
            view.setDefinition(H2GeneratorUtil.replaceTableReference(
                    definition, oldTableName, newTableName));
        }
        List<H2View> failed = pending;
        while (!failed.isEmpty()) {
            List<H2View> retry = new ArrayList<>();
            Exception firstError = null;
            for (H2View view : failed) {
                try {
                    this.executeSqlSimple(null, this.schema(), H2ViewCreateSqlGenerator.createView(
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
    //     * 重命名表。H2 的 ALTER TABLE RENAME TO 会自动维护索引等依赖。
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
        this.executeSqlSimple(null, this.schema(), "ALTER TABLE " + H2GeneratorUtil.qualified(schema, oldName)
                + " RENAME TO " + H2GeneratorUtil.quote(newName));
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
            throw new IllegalArgumentException("H2 table name is empty");
        }
        if (this.selectTable(this.tableParam(null, schema, targetName)) != null || this.selectView(this.viewParam(null, schema, targetName)) != null) {
            throw new IllegalArgumentException("H2 object already exists: " + targetName);
        }
        String createSql = this.showCreate(schema, sourceName);
        List<H2Column> tableColumns = this.selectColumns(new DBColumnSelectParam(null, schema, sourceName));
        List<String> constraints = new ArrayList<>();
        String baseConstraints = H2ColumnDefinitionParser.baseTableConstraints(createSql);
        if (StringUtil.isNotBlank(baseConstraints)) {
            constraints.add(H2ColumnDefinitionParser.withoutConstraintNames(baseConstraints));
        }
        List<H2ForeignKey> foreignKeys = H2ColumnDefinitionParser.foreignKeys(createSql);
        if (foreignKeys != null) {
            foreignKeys.stream()
                    .filter(item -> item != null && !item.isInvalid())
                    .map(item -> H2ColumnDefinitionParser.withoutConstraintName(item.toConstraintSql()))
                    .forEach(constraints::add);
        }
        List<H2Check> checks = H2ColumnDefinitionParser.checks(createSql);
        if (checks != null) {
            checks.stream()
                    .filter(item -> item != null && !item.isInvalid())
                    .map(item -> H2ColumnDefinitionParser.withoutConstraintName(item.toConstraintSql()))
                    .forEach(constraints::add);
        }
        StringBuilder script = new StringBuilder(H2TableCreateSqlGenerator.createTable(
                schema, targetName, tableColumns, String.join(",\n", constraints))).append('\n');
        if (includeRecords) {
            List<String> columns = tableColumns.stream()
                    .filter(column -> !column.isGenerated())
                    .map(column -> H2GeneratorUtil.quote(column.getName()))
                    .toList();
            if (!columns.isEmpty()) {
                String columnSql = String.join(", ", columns);
                script.append("INSERT INTO ").append(H2GeneratorUtil.qualified(schema, targetName))
                        .append(" (").append(columnSql).append(") SELECT ")
                        .append(columnSql).append(" FROM ")
                        .append(H2GeneratorUtil.qualified(schema, sourceName)).append(";\n");
            }
        }
        for (H2Index index : this.selectIndexes(this.indexesParam(null, schema, sourceName))) {
            if (index.isInvalid()) {
                continue;
            }
            String cloneName = index.getName() + DBUtil.genCloneName();
            String indexSql = H2GeneratorUtil.replaceCreateObjectName(index.getDefinition(), cloneName);
            indexSql = H2GeneratorUtil.replaceTableReference(indexSql, sourceName, targetName);
            // H2 单连接，索引名与所属表都必须限定模式，否则会落到默认模式
            indexSql = H2GeneratorUtil.qualifyCreateIndex(indexSql, schema);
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
    //        this.executeSqlSimple("ALTER TABLE " + H2GeneratorUtil.qualified(schema, oldName)
    //                + " RENAME TO " + H2GeneratorUtil.quote(newName));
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
    //        this.executeSqlSimple("DELETE FROM " + H2GeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void clearTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "DELETE FROM " + H2GeneratorUtil.qualified(schema, tableName));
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
    //        this.executeSqlSimple("TRUNCATE TABLE " + H2GeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void truncateTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "TRUNCATE TABLE " + H2GeneratorUtil.qualified(schema, tableName));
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
    //        this.executeSqlSimple("DROP TABLE " + H2GeneratorUtil.qualified(schema, tableName));
    //    }

    @Override
    public void dropTable(DBTable object) {
        String schema = object.getSchema();
        String tableName = object.getName();
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple(null, this.schema(), "DROP TABLE " + H2GeneratorUtil.qualified(schema, tableName));

    }

    @Override
    public String showCreateTable(DBTable table) {
        String database = table.getDbName();
        String schema = table.getSchema();
        String tableName = table.getName();
        H2Table full = this.selectTableSimple(this.tableParam(database, schema, tableName, false));
        if (full == null) {
            return null;
        }
        return H2TableCreateSqlGenerator.createTable(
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
    //    public H2View selectView(String viewName) {
    //        DBViewSelectParam param = new DBViewSelectParam(null, null, viewName);
    //        param.setFull(true);
    //        return this.selectView(param);
    //    }

//    @Override
//    public H2View selectViewSimple(String database, String schema, String viewName) {
//        DBViewSelectParam param = new DBViewSelectParam(database, schema, viewName);
//        param.setFull(false);
//        return this.selectView(param);
//    }

    @Override
    public H2View selectView(DBViewSelectParam entry) {
        DBViewSelectParam selectParam = new DBViewSelectParam(entry.getDbName(), entry.getSchema(),
                entry.getViewName());
        selectParam.setViewName(entry.getViewName());
        selectParam.setFull(entry.isFull());
        List<H2View> views = this.selectViews(selectParam);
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
    public H2ViewUpdateMapping viewUpdateMapping(String dbName, String schema, String viewName,
                                                 DBColumns<?> viewColumns) {
        try {
            schema = this.schemaName(dbName, schema);
            Connection connection = this.connection();
            return this.resolveViewUpdateMapping(connection, dbName, schema, viewName, viewColumns);
        } catch (Exception ex) {
            JulLog.debug("Resolve h2 view update mapping failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * applyViewUpdateMapping
     *
     * @param view 视图
     * @param mapping 参数
     */
    private void applyViewUpdateMapping(H2View view, H2ViewUpdateMapping mapping) {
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
    private void loadViewColumns(H2View view, String schema) {
        try {
            view.setColumns(this.selectColumns(
                    new DBColumnSelectParam(null, schema, view.getName())));
        } catch (Exception ex) {
            JulLog.warn("Load h2 columns for view [{}] failed: {}", view.getName(), ex.getMessage());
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
    //    private List<H2Index> loadIndexes(String schema) {
    //        List<H2Index> indexes = new ArrayList<>();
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
    //                    H2Index index = new H2Index();
    //                    index.setName(indexName);
    //                    index.setTableName(resultSet.getString("TABLE_NAME"));
    //                    index.setDefinition(this.buildIndexDefinition(schema, indexName,
    //                            index.getTableName(), resultSet.getString("INDEX_TYPE_NAME")));
    //                    indexes.add(index);
    //                }
    //            }
    //        } catch (Exception ex) {
    //            JulLog.warn("Load h2 indexes failed: {}", ex.getMessage());
    //        }
    //        return indexes;
    //    }

    /**
     * 是否主键等自动生成的索引。
     *
     * <p>H2 主键索引名为 PRIMARY_KEY_x（x 为全局递增序号，与表名无关），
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
    private List<H2Trigger> loadTriggers(String schema) {
        List<H2Trigger> triggers = new ArrayList<>();
        String sql = """
                SELECT
                    TRIGGER_NAME, EVENT_OBJECT_TABLE, ACTION_TIMING, EVENT_MANIPULATION, JAVA_CLASS
                FROM
                    INFORMATION_SCHEMA.TRIGGERS
                WHERE
                    UPPER(TRIGGER_SCHEMA) = UPPER(?)
                ORDER BY
                    TRIGGER_NAME
                """;
        try {
            Connection connection = this.connection();
            Map<String, String> scriptedDefinitions = this.scriptTriggerDefinitions(connection);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String triggerName = resultSet.getString("TRIGGER_NAME");
                        String tableName = resultSet.getString("EVENT_OBJECT_TABLE");
                        String timing = resultSet.getString("ACTION_TIMING");
                        String event = resultSet.getString("EVENT_MANIPULATION");
                        String javaClass = resultSet.getString("JAVA_CLASS");
                        String definition = scriptedDefinitions.get(schema + "." + triggerName);
                        if (StringUtil.isBlank(definition)) {
                            definition = scriptedDefinitions.get(triggerName);
                        }
                        if (StringUtil.isBlank(definition)) {
                            definition = this.buildTriggerDefinition(
                                    schema, triggerName, tableName, timing, event, javaClass);
                        }
                        H2Trigger trigger = H2Trigger.of(triggerName, tableName, definition);
                        trigger.setSchema(schema);
                        triggers.add(trigger);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Load h2 triggers failed: {}", ex.getMessage());
        }
        return triggers;
    }

    /**
     * 从 H2 SCRIPT 输出读取触发器完整定义，保留 AS 源码。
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
            for (String ddl : DBSqlParser.parseSql(script.toString(), DBDialect.H2)) {
                if (H2GeneratorUtil.keywordIndex(ddl, "TRIGGER", 0) < 0) {
                    continue;
                }
                Matcher matcher = namePattern.matcher(ddl);
                if (matcher.find()) {
                    // SCRIPT 输出为 "SCHEMA"."TRIGGER_NAME"，直接 unquote 整个限定名
                    // 会得到 SCHEMA"."TRIGGER_NAME，既匹配不到定义，也会让同名触发器跨模式串味。
                    String triggerSchema = matcher.group("schema");
                    String triggerName = H2GeneratorUtil.unquote(matcher.group("name"));
                    result.putIfAbsent(triggerName, ddl);
                    if (StringUtil.isNotBlank(triggerSchema)) {
                        result.put(H2GeneratorUtil.unquote(triggerSchema) + "." + triggerName, ddl);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load h2 trigger script failed: {}", ex.getMessage());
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
                    + H2GeneratorUtil.qualified(schema, indexName)
                    + " ON " + H2GeneratorUtil.qualified(schema, tableName) + " ("
                    + columns.stream().map(H2GeneratorUtil::quote).collect(Collectors.joining(", "))
                    + ");";
        } catch (Exception ex) {
            JulLog.debug("Build h2 index definition failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 根据元数据重建触发器定义
     * <p>
     * H2 连接是单连接（{@code DBConnectionScope.SINGLE}），会话模式不会随对象切换，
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
                                          String timing, String event, String javaClass) {
        if (StringUtil.isBlank(triggerName)) {
            return null;
        }
        // 动作主体无法从元数据还原；SCRIPT 定义缺失时宁可报“定义不存在”，
        // 也不要拼出缺少 FOR EACH ROW / AS 的半截 DDL 让克隆静默失败。
        if (StringUtil.isBlank(javaClass)) {
            return null;
        }
        StringBuilder builder = new StringBuilder("CREATE TRIGGER ")
                .append(H2GeneratorUtil.qualified(schema, triggerName));
        if (StringUtil.isNotBlank(timing)) {
            builder.append(' ').append(timing);
        }
        if (StringUtil.isNotBlank(event)) {
            builder.append(' ').append(event);
        }
        if (StringUtil.isNotBlank(tableName)) {
            builder.append(" ON ").append(H2GeneratorUtil.qualified(schema, tableName));
        }
        if (StringUtil.isNotBlank(javaClass)) {
            builder.append(" CALL \"").append(javaClass).append("\"");
        }
        return builder.append(';').toString();
    }

    @Override
    public List<H2View> selectViews(DBViewSelectParam entry) {
        String schema = this.schemaName(entry.getDbName(), entry.getSchema());
        String sql = """
                SELECT
                    TABLE_NAME, REMARKS
                FROM
                    INFORMATION_SCHEMA.TABLES
                WHERE
                    UPPER(TABLE_SCHEMA) = UPPER(?)
                AND
                    TABLE_TYPE = 'VIEW'
                ORDER BY
                    TABLE_NAME
                """;
        List<H2View> views = new ArrayList<>();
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
                        H2View view = new H2View();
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
    public List<H2Column> viewColumns(DBColumnSelectParam param) {
        return this.selectColumns(param);
    }

    /**
     * 查询对象定义。H2 2.x INFORMATION_SCHEMA 不提供对象 SQL 定义，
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
        H2Table table = this.selectTableSimple(this.tableParam(null, schema, objectName, false));
        if (table != null) {
            String scriptDefinition = this.scriptTableDefinition(schema, table.getName());
            if (StringUtil.isNotBlank(scriptDefinition)) {
                return scriptDefinition;
            }
            return H2TableCreateSqlGenerator.createTable(
                    table.getName(), this.selectColumns(new DBColumnSelectParam(database, schema, objectName)), null);
        }
        H2View view = this.selectViewSimple(this.viewParam(null, schema, objectName));
        if (view != null) {
            String definition = this.viewDefinition(schema, view.getName());
            return StringUtil.isBlank(definition)
                    ? null : H2ViewCreateSqlGenerator.createView(view.getName(), definition);
        }
        for (H2Index index : this.selectIndexes(this.indexesParam(null, schema, null))) {
            if (StringUtil.equalsIgnoreCase(index.getName(), objectName)) {
                return index.getDefinition();
            }
        }
        for (H2Trigger trigger : this.loadTriggers(schema)) {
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
     * 使用 H2 SCRIPT 读取表、字段和约束的真实定义。
     *
     * @param tableName 表名称
     * @param schema 参数
     * @return 合并后的 CREATE TABLE 定义，不可用时返回 null
     */
    private String scriptTableDefinition(String schema, String tableName) {
        String sql = "SCRIPT NODATA NOPASSWORDS NOSETTINGS TABLE "
                + H2GeneratorUtil.qualified(schema, tableName);
        String createTable = null;
        List<String> constraints = new ArrayList<>();
        try {
            Connection connection = this.connection();
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                while (resultSet.next()) {
                    String value = resultSet.getString(1);
                    if (StringUtil.isBlank(value)) {
                        continue;
                    }
                    String trimmed = value.strip();
                    String upper = trimmed.toUpperCase(Locale.ROOT);
                    if (createTable == null && upper.startsWith("CREATE ")
                            && upper.contains(" TABLE ")) {
                        createTable = stripStatementTerminator(trimmed);
                    } else if (upper.startsWith("ALTER TABLE ")
                            && upper.contains(" ADD CONSTRAINT ")) {
                        int index = upper.indexOf(" ADD ");
                        constraints.add(stripStatementTerminator(stripConstraintSchema(
                                trimmed.substring(index + " ADD ".length()))));
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load H2 table script failed: {}", ex.getMessage());
            return null;
        }
        if (createTable == null) {
            return null;
        }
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
        return this.queryLong(null, null, "SELECT COUNT(*) FROM " + ShellH2Helper.quote(this.canonicalObjectName(objectName)));
    }

    //    /**
    //     * 查询记录数量。
    //     *
    //     * @param objectName 对象名称
    //     * @param filter     过滤条件
    //     * @return 数量
    //     */
    //    public long selectRowCount(String objectName, String filter) {
    //        return this.queryLong(null, null, "SELECT COUNT(*) FROM " + ShellH2Helper.quote(this.canonicalObjectName(objectName))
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
    public List<H2Record> viewRecords(DBRecordSelectParam<?, ?> param) {
        DBRecordSelectParam<H2Column, H2RecordPrimaryKey> selectParam =
                (DBRecordSelectParam<H2Column, H2RecordPrimaryKey>) param;
        selectParam.setColumns(this.viewColumns(new DBColumnSelectParam(selectParam.getDbName(),
                selectParam.getSchema(), selectParam.getTableName())));
        selectParam.setReadonly(true);
        return this.selectRecords(selectParam);
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        // 视图定义里的非限定对象名按视图所属模式解析，不能固定在 PUBLIC 下执行，
        // 否则 DEMO.COMPLEX_TYPES 这类业务表会报 Table ... not found（42102）。旧调用原文注释保留待清理
        // this.executeSqlSimple(null, this.schema(), H2ViewCreateSqlGenerator.generateSqlSingle(param));
        String scope = this.schemaName(param.getView().getDbName(), param.getView().getSchema());
        this.executeSqlSimple(null, scope, DBViewCreateSqlGenerator.generateSqlSingle(param, H2ViewCreateSqlGenerator.class));
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        // 与 createView 同理：DROP+CREATE 必须切到视图所属模式，定义中的非限定表名才能解析。
        // 旧实现固定在 PUBLIC 下执行，原文注释保留待清理
        // String scope = StringUtil.blankToDefault(param.getView().getSchema(), param.getView().getDbName());
        String scope = this.schemaName(param.getView().getDbName(), param.getView().getSchema());
        String originalName = StringUtil.blankToDefault(
                param.getView().originalName(), param.getView().getName());
        H2View existing = this.selectView(this.viewParam(null, scope, originalName));
        String restoreDefinition = existing == null
                ? param.getView().originalDefinition() : existing.getDefinition();
        try {
            // this.executeSqlSimple(null, this.schema(), H2ViewAlertSqlGenerator.generateSqlSingle(param));
            this.executeSqlSimple(null, scope, DBViewAlertSqlGenerator.generateSqlSingle(param, H2ViewAlertSqlGenerator.class));
        } catch (Exception ex) {
            // H2 的 DROP VIEW 会隐式提交，新定义失败时旧视图不会自动回来，必须显式恢复。
            if (StringUtil.isNotBlank(restoreDefinition)) {
                try {
                    // this.executeSqlSimple(null, this.schema(), H2ViewCreateSqlGenerator.createView(
                    //         scope, originalName, restoreDefinition));
                    this.executeSqlSimple(null, scope, H2ViewCreateSqlGenerator.createView(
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
        this.executeSqlSimple(null, this.schema(), "ALTER TABLE " + H2GeneratorUtil.qualified(scope, oldName)
                + " RENAME TO " + H2GeneratorUtil.quote(newName));
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        String database = entry.getDbName();
        String schema = entry.getSchema();
        String viewName = entry.getName();
        String newViewName = entry.getNewName();
        String scope = this.schemaName(database, schema);
        H2View source = this.selectView(this.viewParam(null, scope, viewName));
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("H2 view definition is unavailable: " + viewName);
        }
        if (this.selectView(this.viewParam(null, scope, newViewName)) != null) {
            throw new IllegalArgumentException("H2 view already exists: " + newViewName);
        }
        this.executeSqlSimple(null, this.schema(), H2ViewCreateSqlGenerator.createView(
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
            throw new IllegalArgumentException("H2 " + type + " name is empty");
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
            throw new IllegalArgumentException("H2 " + type + " does not exist: " + name);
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
            throw new IllegalArgumentException("H2 object name is empty");
        }
        if (StringUtil.equalsIgnoreCase(name, currentName)) {
            return;
        }
        boolean exists = this.selectTablesSimple(null, schema).stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name))
                || this.selectViewsSimple(null, schema).stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), name));
        if (exists) {
            throw new IllegalArgumentException("H2 object already exists: " + name);
        }
    }

    @Override
    public void dropView(DBView view) {
        String schema = this.schemaName(view.getSchema());
        String viewName = this.requireExistingObject(schema, view.getName(), "view");
        this.executeSqlSimple(null, this.schema(), "DROP VIEW " + H2GeneratorUtil.qualified(schema, viewName));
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
//        this.executeSqlSimple(null, this.schema(), "DROP VIEW " + H2GeneratorUtil.qualified(schema, viewName));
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
    public List<H2Column> selectColumns(DBColumnSelectParam param) {
        String dbName = this.databaseName(param.getDbName());
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        String objectName = this.canonicalObjectName(schema, param.getTableName());
        String sql = """
                SELECT
                    COLUMN_NAME, ORDINAL_POSITION, COLUMN_DEFAULT, IS_NULLABLE, DATA_TYPE,
                    CHARACTER_MAXIMUM_LENGTH, NUMERIC_PRECISION, NUMERIC_SCALE,
                    IS_IDENTITY, IS_GENERATED, GENERATION_EXPRESSION, REMARKS
                FROM
                    INFORMATION_SCHEMA.COLUMNS
                WHERE
                    UPPER(TABLE_SCHEMA) = UPPER(?)
                AND
                    TABLE_NAME = ?
                ORDER BY
                    ORDINAL_POSITION
                """;
        List<H2Column> columns = new ArrayList<>();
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
                        H2Column column = new H2Column();
                        column.setName(resultSet.getString("COLUMN_NAME"));
                        column.setDbName(dbName);
                        column.setSchema(schema);
                        column.setTableName(objectName);
                        column.setType(resultSet.getString("DATA_TYPE"));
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
                            column.setGeneratedExpression(resultSet.getString("GENERATION_EXPRESSION"));
                        }
                        column.setComment(resultSet.getString("REMARKS"));
                        columns.add(column);
                    }
                }
            }
            // 列级 CHECK 只存在于表级约束中：把仅引用单个字段的约束回填到字段上
            H2ColumnDefinitionParser.enrichColumnChecks(columns,
                    this.selectChecks(new DBCheckSelectParam(null, schema, objectName)));
            return columns;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 约束与键 =====

    @Override
    public List<H2Check> selectChecks(DBCheckSelectParam param) {
        String database = param.getDbName();
        String schema = this.schemaName(database, param.getSchema());
        String dbName = this.databaseName(database);
        String checkName = param.getCheckName();
        String tableName = StringUtil.isBlank(param.getTableName()) ? null
                : this.canonicalObjectName(schema, param.getTableName());
        List<H2Check> checks = new ArrayList<>();
        // 库 + 模式是必备条件；表名与检查名按参数可选收窄。
        StringBuilder sql = new StringBuilder("""
                SELECT
                    TC.CONSTRAINT_NAME, TC.TABLE_NAME, CC.CHECK_CLAUSE
                FROM
                    INFORMATION_SCHEMA.TABLE_CONSTRAINTS TC
                JOIN
                    INFORMATION_SCHEMA.CHECK_CONSTRAINTS CC
                    ON TC.CONSTRAINT_NAME = CC.CONSTRAINT_NAME
                WHERE
                    UPPER(TC.TABLE_SCHEMA) = UPPER(?)
                AND
                    TC.CONSTRAINT_TYPE = 'CHECK'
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
                        H2Check check = new H2Check(resultSet.getString("CONSTRAINT_NAME"));
                        check.setClause(resultSet.getString("CHECK_CLAUSE"));
                        check.setDbName(dbName);
                        check.setTableName(resultSet.getString("TABLE_NAME"));
                        checks.add(check);
                    }
                }
            }
        } catch (Exception ex) {
            // 元数据不可用时保守返回空列表
            JulLog.debug("h2 check constraints is unavailable", ex);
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
    //    public List<H2Check> selectChecks(String dbName, String tableName) {
    //        return this.selectChecks(null, dbName, tableName);
    //    }

    @Override
    public List<H2ForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String database = param.getDbName();
        String schema = this.schemaName(database, param.getSchema());
        String tableName = param.getTableName();
        DBObjects<H2ForeignKey> foreignKeys = new DBObjects<>();
        // 表名为空时查询作用域下所有表的外键
        if (StringUtil.isBlank(tableName)) {
            for (DBTable table : this.<DBTable>selectTablesSimple(database, schema)) {
                foreignKeys.addAll(this.selectForeignKeys(
                        new DBForeignKeySelectParam(database, schema, table.getName())));
            }
            return foreignKeys;
        }
        String canonical = this.canonicalObjectName(schema, tableName);
        for (H2ForeignKey foreignKey : H2ColumnDefinitionParser.foreignKeys(this.showCreate(schema, canonical))) {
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
            JulLog.debug("h2 primary keys is unavailable", ex);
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
     * H2 视图没有主键约束。对简单单表投影视图，按源表主键和 SELECT 别名推断主键列。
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
        int selectIndex = H2GeneratorUtil.keywordIndex(definition, "SELECT", 0);
        int fromIndex = H2GeneratorUtil.keywordIndex(definition, "FROM", selectIndex + 6);
        if (selectIndex < 0 || fromIndex < 0) {
            return List.of();
        }
        String selectList = definition.substring(selectIndex + 6, fromIndex);
        String fromClause = definition.substring(fromIndex + 4).trim();
        String tableClause = fromClause;
        for (String keyword : List.of("WHERE", "ORDER BY", "LIMIT", "OFFSET", "FETCH")) {
            int index = H2GeneratorUtil.keywordIndex(tableClause, keyword, 0);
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
    private H2ViewUpdateMapping resolveViewUpdateMapping(Connection connection, String dbName, String schema,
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
        int selectIndex = H2GeneratorUtil.keywordIndex(definition, "SELECT", 0);
        int fromIndex = H2GeneratorUtil.keywordIndex(definition, "FROM", selectIndex + 6);
        if (selectIndex < 0 || fromIndex < 0) {
            return null;
        }
        String selectList = definition.substring(selectIndex + 6, fromIndex).trim();
        String fromClause = definition.substring(fromIndex + 4).trim();
        String tableClause = fromClause;
        for (String keyword : List.of("WHERE", "ORDER BY", "LIMIT", "OFFSET", "FETCH")) {
            int index = H2GeneratorUtil.keywordIndex(tableClause, keyword, 0);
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
        H2Table sourceTable = this.selectTableSimple(this.tableParam(null, schema, sourceTableName, false));
        if (sourceTable == null) {
            return null;
        }
        List<H2Column> sourceColumns = this.selectColumns(new DBColumnSelectParam(dbName, schema, sourceTable.getName()));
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
            H2Column sourceColumn = findColumn(new DBColumns<>(sourceColumns), sourceColumnName);
            if (sourceColumn != null) {
                String viewColumnName = StringUtil.blankToDefault(outputName, sourceColumn.getName());
                H2Column viewColumn = findColumn(viewColumns, viewColumnName);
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
                H2Column viewColumn = findColumn(viewColumns, viewColumnName);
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
                ? new H2ViewUpdateMapping(sourceTable.getName(), mappings, virtualColumns)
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
    private static H2Column findColumn(DBColumns<?> columns, String name) {
        if (columns == null || StringUtil.isBlank(name)) {
            return null;
        }
        return (H2Column) columns.stream()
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
        return H2GeneratorUtil.unquote(value.substring(start).trim());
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
    //    public List<H2Index> selectIndexes(String database, String schema, String tableName) {
    //        String dbName = this.scopeOf(database, schema);
    //        return this.loadIndexes(this.schemaName(dbName)).stream()
    //                .filter(item -> StringUtil.equalsIgnoreCase(item.getTableName(), tableName))
    //                .sorted(Comparator.comparing(H2Index::getName,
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
    //    public List<H2Index> indexes(String dbName, String tableName) {
    //        return this.selectIndexes(null, dbName, tableName);
    //    }

    @Override
    public List<H2Index> selectIndexes(DBIndexSelectParam param) {
        String idxName = param.getIndexName();
        String tableName = param.getTableName();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<H2Index> indexes = new ArrayList<>();
        // INFORMATION_SCHEMA.INDEXES 无定义列，定义由 DatabaseMetaData 按需构建；
        // IS_GENERATED=TRUE 标记主键等自动生成的索引，直接在查询中排除
        String sql = "SELECT INDEX_NAME, TABLE_NAME, INDEX_TYPE_NAME FROM INFORMATION_SCHEMA.INDEXES"
                + " WHERE UPPER(INDEX_SCHEMA) = UPPER(?) AND IS_GENERATED = FALSE ORDER BY INDEX_NAME";
        try (PreparedStatement statement = this.connection().prepareStatement(sql)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String indexName = resultSet.getString("INDEX_NAME");
                    if (this.isAutoIndex(indexName)) {
                        continue;
                    }
                    H2Index index = new H2Index();
                    index.setName(indexName);
                    index.setTableName(resultSet.getString("TABLE_NAME"));
                    index.setDefinition(this.buildIndexDefinition(schema, indexName,
                            index.getTableName(), resultSet.getString("INDEX_TYPE_NAME")));
                    indexes.add(index);
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Load h2 indexes failed: {}", ex.getMessage());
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

    /**
     * 查询索引的创建语句
     * <p>
     * 原 {@code showCreateIndex(String dbName, String indexName)} 未覆写 {@code DBClient} 契约，
     * 通过 {@code DBClient} 引用调用会落到默认实现，现改为按索引对象的统一入口。
     *
     * @param index 索引
     * @return 创建语句
     */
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
    //    public DBObjects<H2Trigger> selectTriggers(String dbName, String tableName) {
    //        return this.selectTriggers(null, dbName, tableName);
    //    }

    @Override
    public List<H2Trigger> selectTriggers(DBTriggerSelectParam param) {
        DBObjects<H2Trigger> triggers = new DBObjects<>();
        for (H2Trigger trigger : this.loadTriggers(this.schemaName(param.getDbName(), param.getSchema()))) {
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
                + H2GeneratorUtil.qualified(this.schemaName(database, schema), triggerName);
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
    public H2Sequence selectSequence(DBSequenceSelectParam param) {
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
    private H2Sequence createSequenceInternal(H2Sequence sequence) {
        this.executeSqlSimple(null, this.schema(), H2SequenceSqlGenerator.create(sequence));
        return this.selectSequenceInternal(sequence.getSchema(), sequence.getName());
    }

    @Override
    public List<H2Sequence> selectSequences(DBSequenceSelectParam param) {
        String sql = """
                SELECT
                    SEQUENCE_SCHEMA, SEQUENCE_NAME, BASE_VALUE, START_VALUE,
                    MINIMUM_VALUE, MAXIMUM_VALUE, INCREMENT, CACHE, CYCLE_OPTION
                FROM INFORMATION_SCHEMA.SEQUENCES
                WHERE UPPER(SEQUENCE_SCHEMA) = UPPER(?)
                ORDER BY SEQUENCE_NAME
                """;
        List<H2Sequence> sequences = new ArrayList<>();
        try {
            String schema = this.schemaName(param.getDbName(), param.getSchema());
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        H2Sequence sequence = new H2Sequence();
                        sequence.setSchema(resultSet.getString("SEQUENCE_SCHEMA"));
                        sequence.setName(resultSet.getString("SEQUENCE_NAME"));
                        sequence.setCurrentVal(BigInteger.valueOf(resultSet.getLong("BASE_VALUE")));
                        sequence.setMinVal(BigInteger.valueOf(resultSet.getLong("MINIMUM_VALUE")));
                        sequence.setMaxVal(BigInteger.valueOf(resultSet.getLong("MAXIMUM_VALUE")));
                        sequence.setIncrementBy(BigInteger.valueOf(resultSet.getLong("INCREMENT")));
                        sequence.setCacheSize(BigInteger.valueOf(resultSet.getLong("CACHE")));
                        sequence.setCycle(resultSet.getBoolean("CYCLE_OPTION"));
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
    private H2Sequence selectSequenceInternal(String schema, String sequenceName) {
        DBSequenceSelectParam param = new DBSequenceSelectParam(null, schema, sequenceName);
        return this.selectSequences(param).stream()
                .filter(sequence -> StringUtil.equalsIgnoreCase(sequence.getName(), sequenceName))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        H2Sequence sequence = param.sequence();
        sequence.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.createSequenceInternal(sequence);
    }

    // 旧实现：无原对象时私有回读，已由 DBClient 参数携带 originalSequence 取代，原文注释保留待清理
    //    private H2Sequence alterSequenceInternal(String originalName, H2Sequence sequence) {
    //        H2Sequence original = this.selectSequenceInternal(sequence.getSchema(), originalName);
    //        for (String sql : H2SequenceSqlGenerator.alter(originalName, original, sequence)) {
    //            this.executeSqlSimple(null, this.schema(), sql);
    //        }
    //        return this.selectSequenceInternal(sequence.getSchema(), sequence.getName());
    //    }

    @Override
    @SuppressWarnings("unchecked")
    public void alertSequence(DBSequenceAlertParam<?> param) {
        H2Sequence sequence = param.sequence();
        sequence.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        H2Sequence original = (H2Sequence) param.getOriginalSequence();
        if (original == null) {
            // 原序列必须随 DBSequenceAlertParam 经 DBClient 传入，禁止在 client 内部另走私有回读链路。
            throw new IllegalArgumentException("Original sequence is required for H2 alertSequence");
        }
        String originalName = original.getName();
        for (String sql : H2SequenceSqlGenerator.alter(originalName, original, sequence)) {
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
        this.executeSqlSimple(null, this.schema(), H2SequenceSqlGenerator.drop(schema, sequenceName));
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
        H2Sequence source = this.selectSequenceInternal(scope, sourceName);
        if (source == null) {
            throw new IllegalArgumentException("H2 sequence does not exist: " + sourceName);
        }
        if (this.selectSequenceInternal(scope, targetName) != null) {
            throw new IllegalArgumentException("H2 sequence already exists: " + targetName);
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
    private H2Sequence renameSequenceInternal(String schema, String originalName, String targetName) {
        H2Sequence source = this.selectSequenceInternal(schema, originalName);
        if (source == null) {
            throw new IllegalArgumentException("H2 sequence does not exist: " + originalName);
        }
        if (this.selectSequenceInternal(schema, targetName) != null) {
            throw new IllegalArgumentException("H2 sequence already exists: " + targetName);
        }
        source.setName(targetName);
        H2Sequence renamed = this.createSequenceInternal(source);
        this.dropSequenceInternal(schema, originalName);
        return renamed;
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        String database = sequence.getDbName();
        String schema = sequence.getSchema();
        String sequenceName = sequence.getName();
        H2Sequence full = this.selectSequence(new DBSequenceSelectParam(database, schema, sequenceName));
        return full == null ? null : ShellIndexHelper.stripTerminator(H2SequenceSqlGenerator.create(full));
    }

    /**
     * 重启序列。
     * <p>
     * H2 的 {@code BASE_VALUE} 即「下一次 nextval 返回值」，语义与
     * {@code RESTART WITH} 一致，因此直接使用传入值重启，不做增量偏移。
     *
     * @param entry 库名称，可为空；模式名称，可为空；序列名称；下一次 nextval 应返回的值
     */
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
                "ALTER SEQUENCE " + H2GeneratorUtil.qualified(schemaName, sequenceName)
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
     * 解析对象的规范名称。H2 未加引号的标识符统一按大写存储，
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
    public H2Routine selectFunction(DBFunctionSelectParam entry) {
        return this.selectFunctions(entry).stream().findFirst().orElse(null);
    }

    @Override
    public List<H2Routine> selectFunctions(DBFunctionSelectParam entry) {
        List<H2Routine> routines = this.selectRoutines(entry.getDbName(), entry.getSchema(), "FUNCTION");
        if (StringUtil.isNotBlank(entry.getFunctionName())) {
            routines = routines.stream()
                    .filter(function -> StringUtil.equalsIgnoreCase(function.getName(), entry.getFunctionName()))
                    .toList();
        }
        if (entry.isFull()) {
            for (H2Routine routine : routines) {
                routine.setCreateDefinition(H2RoutineSqlGenerator.create(routine));
            }
        }
        return routines;
    }

    @Override
    public H2Routine selectProcedure(DBProcedureSelectParam param) {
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
    private List<H2Routine> selectRoutines(String dbName, String schema, String routineType) {
        String sql = """
                SELECT
                    ROUTINE_SCHEMA, ROUTINE_NAME, ROUTINE_TYPE, DATA_TYPE,
                    ROUTINE_BODY, ROUTINE_DEFINITION, EXTERNAL_NAME,
                    IS_DETERMINISTIC
                FROM INFORMATION_SCHEMA.ROUTINES
                WHERE UPPER(ROUTINE_SCHEMA) = UPPER(?) AND ROUTINE_TYPE = ?
                ORDER BY ROUTINE_NAME
                """;
        List<H2Routine> routines = new ArrayList<>();
        try {
            schema = this.schemaName(dbName, schema);
            Connection connection = this.connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                statement.setString(2, routineType);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        H2Routine routine = new H2Routine();
                        routine.setSchema(resultSet.getString("ROUTINE_SCHEMA"));
                        routine.setName(resultSet.getString("ROUTINE_NAME"));
                        routine.setType(resultSet.getString("ROUTINE_TYPE"));
                        routine.setDataType(resultSet.getString("DATA_TYPE"));
                        routine.setBody(resultSet.getString("ROUTINE_BODY"));
                        routine.setDefinition(resultSet.getString("ROUTINE_DEFINITION"));
                        routine.setExternalName(resultSet.getString("EXTERNAL_NAME"));
                        routine.setDeterministic(resultSet.getBoolean("IS_DETERMINISTIC"));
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
    public H2Routine selectRoutine(String dbName, String schema, String name) {
        H2Routine routine = this.selectFunction(this.functionParam(dbName, schema, name));
        return routine != null ? routine : this.selectProcedure(this.procedureParam(dbName, schema, name));
    }

    @Override
    public List<H2Routine> selectProcedures(DBProcedureSelectParam param) {
        List<H2Routine> routines = this.selectRoutines(param.getDbName(), param.getSchema(), "PROCEDURE");
        if (StringUtil.isNotBlank(param.getProcedureName())) {
            routines = routines.stream()
                    .filter(procedure -> StringUtil.equalsIgnoreCase(procedure.getName(), param.getProcedureName()))
                    .toList();
        }
        if (param.isFull()) {
            for (H2Routine routine : routines) {
                routine.setCreateDefinition(H2RoutineSqlGenerator.create(routine));
            }
        }
        return routines;
    }

    /**
     * 新增函数（内部实现）。
     * <p>
     * 原 {@code createFunction(H2Routine)} 是契约入口的同名重载，会与
     * {@link #createFunction(DBFunctionCreateParam)} 形成两个公开入口，现降为私有辅助。
     *
     * @param function 函数
     * @return 已创建的函数
     */
    private H2Routine doCreateFunction(H2Routine function) {
        this.executeSqlSimple(null, this.schema(), H2RoutineSqlGenerator.create(function));
        return this.selectRoutine(null, function.getSchema(), function.getName());
    }

    /**
     * 创建函数（契约入口）。
     * <p>
     * 统一入口在 {@code DBClient}，方言必须覆写；否则参数入口会被默认空实现吞掉，
     * 表现为「调用成功但函数不存在」。
     *
     * @param param 创建参数
     */
    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        if (param == null || !(param.getFunction() instanceof H2Routine function)) {
            throw new IllegalArgumentException("H2 requires a routine to create a function");
        }
        this.doCreateFunction(function);
    }

    /**
     * 修改函数。H2 不支持 ALTER ALIAS，采用 DROP + CREATE。
     *
     * @param originalName 原函数名
     * @param function     新函数
     * @return 修改后的函数
     */
    private H2Routine alterFunction(String originalName, H2Routine function) {
        this.dropFunctionInternal(function.getSchema(), originalName);
        return this.doCreateFunction(function);
    }

    /**
     * 创建对象
     *
     * @param routine 参数
     * @return 结果
     */
    public H2Routine createRoutine(H2Routine routine) {
        return this.doCreateFunction(routine);
    }

    /**
     * 修改对象
     *
     * @param originalName 参数
     * @param routine 参数
     * @return 结果
     */
    public H2Routine alterRoutine(String originalName, H2Routine routine) {
        return this.alterFunction(originalName, routine);
    }

    /**
     * 删除函数。
     *
     * @param schema       模式
     * @param functionName 函数名称
     */
    private void dropFunctionInternal(String schema, String functionName) {
        this.executeSqlSimple(null, this.schema(), H2RoutineSqlGenerator.drop(schema, functionName));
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
        H2Routine function = (H2Routine) param.getFunction();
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
    private H2Routine cloneFunctionInternal(String schema, String sourceName, String targetName) {
        H2Routine source = this.selectRoutine(null, schema, sourceName);
        if (source == null) {
            throw new IllegalArgumentException("H2 function does not exist: " + sourceName);
        }
        if (this.selectRoutine(null, schema, targetName) != null) {
            throw new IllegalArgumentException("H2 function already exists: " + targetName);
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
        H2Routine source = this.selectProcedure(new DBProcedureSelectParam(null, scope, procedureName));
        if (source == null) {
            throw new IllegalArgumentException("H2 procedure does not exist: " + procedureName);
        }
        if (this.selectProcedure(new DBProcedureSelectParam(null, scope, newProcedureName)) != null) {
            throw new IllegalArgumentException("H2 procedure already exists: " + newProcedureName);
        }
        source.setName(newProcedureName);
        this.createRoutine(source);
    }

    @Override
    public void dropFunction(DBFunction function) throws Exception {
        this.dropFunctionInternal(function.getSchema(), function.getName());
    }

    /**
     * 查询建函数语句。
     * <p>
     * H2 2.x 不提供对象的原始 DDL，但 {@code INFORMATION_SCHEMA.ROUTINES}
     * 保留了别名函数的源码（{@code ROUTINE_DEFINITION}）或外部方法名
     * （{@code EXTERNAL_NAME}），据此可重建等价的 {@code CREATE ALIAS}。
     *
     * @param function 函数
     * @return 建函数语句，不存在时返回 {@code null}
     */
    @Override
    public String showCreateFunction(DBFunction function) {
        if (function == null || StringUtil.isBlank(function.getName())) {
            return null;
        }
        H2Routine routine = this.selectFunction(this.functionParam(function.getDbName(), function.getSchema(), function.getName()));
        if (routine == null) {
            return null;
        }
        return ShellIndexHelper.stripTerminator(H2RoutineSqlGenerator.create(routine));
    }

    /**
     * 查询建过程语句。
     * <p>
     * H2 的过程同样是 ALIAS，复用函数侧重建逻辑，信息页与函数页展示一致的可执行 DDL。
     *
     * @param procedure 过程
     * @return 建过程语句，不存在时返回 {@code null}
     */
    @Override
    public String showCreateProcedure(DBProcedure procedure) {
        if (procedure == null || StringUtil.isBlank(procedure.getName())) {
            return null;
        }
        H2Routine routine = this.selectProcedure(
                this.procedureParam(procedure.getDbName(), procedure.getSchema(), procedure.getName()));
        if (routine == null) {
            return null;
        }
        return ShellIndexHelper.stripTerminator(H2RoutineSqlGenerator.create(routine));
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
    private H2Routine renameFunctionInternal(String schema, String originalName, String targetName) {
        H2Routine source = this.selectRoutine(null, schema, originalName);
        if (source == null) {
            throw new IllegalArgumentException("H2 function does not exist: " + originalName);
        }
        if (this.selectRoutine(null, schema, targetName) != null) {
            throw new IllegalArgumentException("H2 function already exists: " + targetName);
        }
        source.setName(targetName);
        // 先按新名创建、成功后再删旧；建失败（例如重名）原函数不受影响，删旧失败补偿删新建
        this.rebuildCreateFirst("H2 function " + originalName,
                () -> this.doCreateFunction(source),
                () -> this.dropFunctionInternal(schema, originalName),
                () -> this.dropFunctionInternal(schema, targetName));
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
    public H2Record selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param =
                (DBRecordSelectParam<H2Column, H2RecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<H2Column> columns = param.getColumns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName()));
            param.setColumns(columns);
        }
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(H2GeneratorUtil.qualified(schema, param.getTableName()))
                .append(" WHERE ");
        try {
            Object value;
            if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
                value = param.getPrimaryKey().data();
                builder.append(H2GeneratorUtil.quote(param.getPrimaryKey().getColumnName()));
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
                    H2Record record = new H2Record(columns, param.isReadonly());
                    for (H2Column column : columns) {
                        Object data = resultSet.getObject(column.getName());
                        record.putValue(column, ShellH2DataUtil.valueStandardization(column, data));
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
        DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = (DBRecordSelectParam<H2Column, H2RecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ")
                .append(H2GeneratorUtil.qualified(schema,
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
    public List<Map<String, Object>> selectRecords(String objectName, List<H2Column> columns,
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
    public List<Map<String, Object>> selectRecords(String objectName, List<H2Column> columns,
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
                                                   List<H2Column> columns, long offset, int limit) {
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
                                                   List<H2Column> columns, long offset, int limit,
                                                   String filter) {
        if (CollectionUtil.isEmpty(columns)) {
            return List.of();
        }
        schema = this.schemaName(database, schema);
        objectName = this.canonicalObjectName(schema, objectName);
        String columnSql = columns.stream()
                .map(column -> ShellH2Helper.quote(column.getName()))
                .collect(java.util.stream.Collectors.joining(", "));
        String sql = "SELECT " + columnSql + " FROM " + H2GeneratorUtil.qualified(schema, objectName)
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
                            H2Column column = columns.get(index);
                            Object value = resultSet.getObject(index + 1);
                            record.put(column.getName(), ShellH2DataUtil.valueStandardization(column, value));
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
    public List<H2Record> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = (DBRecordSelectParam<H2Column, H2RecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        param.setTableName(this.canonicalObjectName(schema, param.getTableName()));
        List<H2Column> columns = param.getColumns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = this.selectColumns(new DBColumnSelectParam(param.getDbName(), schema, param.getTableName()));
            param.setColumns(columns);
        }
        StringBuilder builder = new StringBuilder("SELECT * FROM ")
                .append(H2GeneratorUtil.qualified(schema, param.getTableName()));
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
                    List<H2Record> records = new ArrayList<>();
                    while (resultSet.next()) {
                        H2Record record = new H2Record(columns, param.isReadonly());
                        for (H2Column column : columns) {
                            Object value = resultSet.getObject(column.getName());
                            record.putValue(column, ShellH2DataUtil.valueStandardization(column, value));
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
        String table = H2GeneratorUtil.qualified(schema, param.getTableName());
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
                builder.append(values.stream().map(item -> H2GeneratorUtil.quote(item.column()))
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
                .append(H2GeneratorUtil.qualified(schema, param.getTableName())).append(" SET ");
        builder.append(values.stream().map(item -> H2GeneratorUtil.quote(item.column()) + " = ?")
                .collect(java.util.stream.Collectors.joining(", ")));
        List<DBColumnValue> conditions = new ArrayList<>();
        if (param.getPrimaryKey() != null && StringUtil.isNotBlank(param.getPrimaryKey().getColumnName())) {
            conditions.add(new DBColumnValue(param.getPrimaryKey().getColumnName(),
                    param.getPrimaryKey().originalData()));
        } else if (param.getRecord() != null) {
            conditions.addAll(this.recordValues(param.getRecord()));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("H2 update condition is empty");
        }
        builder.append(" WHERE ");
        builder.append(conditions.stream().map(item -> H2GeneratorUtil.quote(item.column())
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
            throw new IllegalArgumentException("H2 delete condition is empty");
        }
        StringBuilder builder = new StringBuilder("DELETE FROM ")
                .append(H2GeneratorUtil.qualified(schema, param.getTableName())).append(" WHERE ");
        builder.append(conditions.stream().map(item -> H2GeneratorUtil.quote(item.column())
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
                    ShellH2DataUtil.jdbcValue(entry.getKey(), entry.getValue())));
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
                    ShellH2DataUtil.jdbcValue(entry.getKey(), entry.getValue())));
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
            JulLog.warn("Restore h2 schema failed: {}", ex.getMessage());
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
    public ShellH2ExecuteResult executeSingleSql(String sql) {
        DBQueryResults<ShellH2ExecuteResult> results =
                (DBQueryResults<ShellH2ExecuteResult>) this.executeSql(null, this.schema(), sql);
        return this.firstExecuteResult(results);
    }

    @Override
    public ShellH2ExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellH2ExecuteResult> results =
                (DBQueryResults<ShellH2ExecuteResult>) this.executeSql(dbName, schema, sql);
        return this.firstExecuteResult(results);
    }

    /**
     * firstExecuteResult
     *
     * @param results 参数
     * @return 结果
     */
    private ShellH2ExecuteResult firstExecuteResult(DBQueryResults<ShellH2ExecuteResult> results) {
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
        if (CollectionUtil.isEmpty(results.getResults())) {
            return null;
        }
        for (ShellH2ExecuteResult result : results.getResults()) {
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

    //    public DBQueryResults<ShellH2ExecuteResult> executeSql(String sql) {
    //        return this.executeSql(this.schema(), sql);
    //    }

    @Override
    public DBQueryResults<ShellH2ExecuteResult> executeSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellH2ExecuteResult> results = new DBQueryResults<>();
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
                    && sqlList.stream().noneMatch(ShellH2Helper::isTransactionControl);
            if (transactional) {
                connection.setAutoCommit(false);
            }
            statement = connection.createStatement();
            for (String execSql : sqlList) {
                failedSql = execSql;
                ShellH2ExecuteResult result = new ShellH2ExecuteResult();
                result.setContent(execSql);
                long startTime = System.nanoTime();
                try {
                    String transactionCommand = ShellH2Helper.transactionCommand(execSql);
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
                                for (H2Column column : result.getColumns()) {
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
    private void enrichExecuteResult(ShellH2ExecuteResult result, String sql, String schema) {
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
            List<H2Column> tableColumns = this.selectColumns(
                    new DBColumnSelectParam(schema, schema, tableName));
            result.enrichColumns(tableColumns);
        } catch (Exception ex) {
            JulLog.warn("Failed to enrich H2 query result columns: {}", ex.getMessage());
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
                    && sqlList.stream().noneMatch(ShellH2Helper::isTransactionControl);
            if (transactional) {
                connection.setAutoCommit(false);
            }
            for (String execSql : sqlList) {
                Statement statement = connection.createStatement();
                String transactionCommand = ShellH2Helper.transactionCommand(execSql);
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
//        DBQueryResults<ShellH2ExecuteResult> results =
//                (DBQueryResults<ShellH2ExecuteResult>) this.executeSql(null, this.schema(), sql);
//        if (!results.isSuccess()) {
//            throw new ShellException(results.getErrMsg());
//        }
//    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        DBQueryResults<ShellH2ExecuteResult> results =
                this.executeSql(database, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    @Override
    public DBQueryResults<ShellH2ExecuteResult> explainSql(String database, String schema, String sql) {
        String scope = this.schemaName(database, schema);
        DBQueryResults<ShellH2ExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String explain = statement.trim().toUpperCase(Locale.ROOT).startsWith("EXPLAIN")
                    ? statement : "EXPLAIN PLAN FOR " + statement;
            DBQueryResults<ShellH2ExecuteResult> one =
                    (DBQueryResults<ShellH2ExecuteResult>) this.executeSql(database, scope, explain);
            if (one.getResults() != null) {
                for (ShellH2ExecuteResult result : one.getResults()) {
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
            JulLog.warn("Restore h2 auto commit failed", ex);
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
        return "H2 " + this.selectVersion();
    }

    @Override
    public String selectVersion() {
        return this.queryString("SELECT H2VERSION()");
    }

    // ===== 特性 =====

    /**
     * 开启/关闭外键检查。
     * <p>
     * H2 用 {@code SET REFERENTIAL_INTEGRITY} 表达与 MySQL
     * {@code FOREIGN_KEY_CHECKS} 等价的会话级开关，传输期间依赖它绕过父子表顺序约束。
     *
     * @param database 库名称，可为空
     * @param enabled  是否启用
     */
    @Override
    public void setForeignKeyChecks(String database, boolean enabled) {
        this.executeSqlSimple(null, this.schema(), "SET REFERENTIAL_INTEGRITY " + (enabled ? "TRUE" : "FALSE") + ";");
    }

    /**
     * 创建存储过程。
     * <p>
     * H2 没有 SQL 标准存储过程，但无返回值的 {@code CREATE ALIAS} 会登记为
     * {@code ROUTINE_TYPE=PROCEDURE}，与过程设计页的契约一致。
     *
     * @param param 创建参数
     */
    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        if (param == null || !(param.getProcedure() instanceof H2Routine procedure)) {
            throw new IllegalArgumentException("H2 requires a routine to create a procedure");
        }
        procedure.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.doCreateFunction(procedure);
    }

    /**
     * 修改存储过程。H2 不支持 ALTER ALIAS，复用 DROP + CREATE。
     *
     * @param param 修改参数
     */
    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        if (param == null || !(param.getProcedure() instanceof H2Routine procedure)) {
            throw new IllegalArgumentException("H2 requires a routine to alter a procedure");
        }
        procedure.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.alterFunction(procedure.getName(), procedure);
    }

    /**
     * 重命名存储过程。别名例程改名沿用 DROP + CREATE 的事务式重建。
     *
     * @param entry 库名称；模式名称；原名称；新名称
     */
    @Override
    public void renameProcedure(DBRenameParam entry) {
        String scope = this.schemaName(entry.getDbName(), entry.getSchema());
        this.renameFunctionInternal(scope, entry.getName(), entry.getNewName());
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return feature == DBFeature.CHECK;
    }

}
