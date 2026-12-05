package cn.oyzh.easyshell.h2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.h2.check.H2Check;
import cn.oyzh.easyshell.h2.column.H2Column;
import cn.oyzh.easyshell.h2.column.H2ColumnDefinitionParser;
import cn.oyzh.easyshell.h2.database.H2Database;
import cn.oyzh.easyshell.h2.foreignKey.H2ForeignKey;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.generator.function.H2FunctionSqlGenerator;
import cn.oyzh.easyshell.h2.generator.sequence.H2SequenceSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.view.H2ViewAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.view.H2ViewCreateSqlGenerator;
import cn.oyzh.easyshell.h2.index.H2Index;
import cn.oyzh.easyshell.h2.record.H2Record;
import cn.oyzh.easyshell.h2.record.H2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.routine.H2Routine;
import cn.oyzh.easyshell.h2.schema.H2Schema;
import cn.oyzh.easyshell.h2.sequence.H2Sequence;
import cn.oyzh.easyshell.h2.table.H2Table;
import cn.oyzh.easyshell.h2.trigger.H2Trigger;
import cn.oyzh.easyshell.h2.view.H2View;
import cn.oyzh.easyshell.h2.view.H2ViewUpdateMapping;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.h2.ShellH2ExecuteResult;
import cn.oyzh.easyshell.util.h2.ShellH2ColumnUtil;
import cn.oyzh.easyshell.util.h2.ShellH2DataUtil;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.DBSequence;
import cn.oyzh.fx.db.DBProcedure;
import cn.oyzh.fx.db.DBFunction;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.db.DBTriggers;
import cn.oyzh.fx.db.DBView;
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

/**
 * H2 数据库客户端。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellH2Client implements ShellBaseClient, DBClient {

    // ===== 连接与属性 =====

    /**
     * ShellH2Client
     *
     * @param shellConnect 参数
     * @return 结果
     */
    public ShellH2Client(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.registerStateListener();
    }

    /**
     * 把「库 + 模式」折算为当前方言的主作用域名称。
     * <p>
     * H2 是单库、模式级方言：库名只是连接标识（文件名），不参与作用域解析，
     * 因此主作用域恒为模式名。默认库名与 {@code main} 视为「未指定模式」，
     * 回退到连接的默认模式；其余非空库名按旧调用约定当作模式名处理。
     *
     * @param database 库名称
     * @param schema   模式名称
     * @return 模式名称
     */
    @Override
    public String scopeOf(String database, String schema) {
        return this.schemaName(database, schema);
    }

    /**
     * 获取方言
     *
     * @return 方言
     */
    @Override
    public DBDialect dialect() {
        return DBDialect.H2;
    }

    /**
     * 获取连接管理器
     *
     * @return 连接管理器
     */
    @Override
    public ShellH2ConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellH2ConnManager();
            this.connManager.setConfig(ShellH2Helper.connConfig(this.shellConnect));
        }
        return this.connManager;
    }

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
     * 判断是否只读
     *
     * @return 是否只读
     */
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

    /**
     * 关闭对象
     *
     * @return 结果
     */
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
            Connection connection = this.connManager.connection();
            return connection != null && !connection.isClosed() && connection.isValid(1);
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 启动对象
     *
     * @param timeout 参数
     * @return 结果
     */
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
            Connection connection = this.getConnManager().connection();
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
     * 查询数据库列表
     *
     * @return 数据库，不存在时返回 {@code null}
     */
    @Override
    public List<H2Database> selectDatabases() {
        return this.databases();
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

    /**
     * 查询模式列表
     *
     * @param database 库名称，可为空
     * @return 模式，不存在时返回 {@code null}
     */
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

    /**
     * 获取H2数据库与连接信息。
     *
     * @return 数据库信息
     */
    public H2Database database() {
        return this.database(this.defaultDatabaseName());
    }

    /**
     * 查询数据库列表。H2 单库固定返回当前默认库。
     *
     * @return 数据库列表
     */
    public List<H2Database> databases() {
        return List.of(this.database(this.defaultDatabaseName()));
    }

    /**
     * 查询数据库。
     *
     * @param dbName 数据库名称
     * @return 数据库
     */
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

    /**
     * 查询模式
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 模式，不存在时返回 {@code null}
     */
    @Override
    public H2Schema schema(String dbName, String schema) {
        return this.<H2Schema>selectSchemas(dbName).stream()
                .filter(s -> StringUtil.equalsIgnoreCase(s.getName(), schema))
                .findFirst()
                .orElse(null);
    }

    /**
     * 创建模式
     *
     * @param schema 模式名称，可为空
     */
    @Override
    public void createSchema(DBSchema schema) {
        this.createSchema(schema.getName());
    }

    /**
     * 创建模式。
     *
     * @param name 模式名称
     * @return 新模式
     */
    public H2Schema createSchema(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("H2 schema name is empty");
        }
        this.executeSqlSimple("CREATE SCHEMA " + H2GeneratorUtil.quote(name.trim()));
        return this.findSchema(name.trim());
    }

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
        this.executeSqlSimple("ALTER SCHEMA " + H2GeneratorUtil.quote(originalName)
                + " RENAME TO " + H2GeneratorUtil.quote(targetName.trim()));
    }

    /**
     * 删除数据库
     *
     * @param database 库名称，可为空
     * @return 是否成功
     */
    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("H2不支持通过数据库连接删除数据库");
    }

    private final ShellConnect shellConnect;

    private ShellH2ConnManager connManager;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener =

            (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    private boolean stateListenerRegistered;

    /**
     * 删除模式
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 是否成功
     */
    @Override
    public boolean dropSchema(String dbName, String schema) {
        this.dropSchema(this.schemaName(dbName, schema));
        return true;
    }

    /**
     * 删除模式及其对象。
     *
     * @param name 模式名称
     */
    public void dropSchema(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("H2 schema name is empty");
        }
        this.executeSqlSimple("DROP SCHEMA " + H2GeneratorUtil.quote(name) + " CASCADE");
    }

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

    /**
     * 查询表
     *
     * @param param 参数
     * @return 表，不存在时返回 {@code null}
     */
    @Override
    public H2Table selectTable(DBTableSelectParam param) {
        DBTableSelectParam selectParam = new DBTableSelectParam(param.getDbName(), param.getSchema());
        selectParam.setTableName(param.getTableName());
        selectParam.setFull(param.isFull());
        List<H2Table> tables = this.selectTables(selectParam);
        H2Table table = tables.stream()
                .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), param.getTableName()))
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

    /**
     * 查询表列表
     *
     * @param param 参数
     * @return 表列表
     */
    @Override
    public List<H2Table> selectTables(DBTableSelectParam param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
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
            Connection connection = this.getConnManager().connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String tableName = resultSet.getString("TABLE_NAME");
                        if (StringUtil.isNotBlank(param.getTableName())
                                && !StringUtil.equalsIgnoreCase(tableName, param.getTableName())) {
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

    /**
     * 创建表
     *
     * @param param 参数
     */
    @Override
    public void createTable(DBTableCreateParam<?> p) {
        DBTableCreateParam<H2Table> param = (DBTableCreateParam<H2Table>) p;
        H2Table table = param.getTable();
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        if (StringUtil.isBlank(table.getSchema())) {
            table.setSchema(schema);
        }
        List<String> sqlList = H2TableCreateSqlGenerator.generateSql(param);
        for (String sql : sqlList) {
            this.executeSqlSimple(sql);
        }
        for (String commentSql : H2TableCreateSqlGenerator.commentSql(
                schema, table.getName(), table.getComment(), param.getColumns())) {
            this.executeSqlSimple(commentSql);
        }
    }

    /**
     * 修改表。H2 支持标准 ALTER TABLE，使用 ALTER 序列更新。
     *
     * <p>H2 不允许修改被视图引用的表结构，因此先卸载依赖视图，执行完 ALTER 后按原定义恢复；
     * 失败时同样恢复视图，保证结构不被破坏。</p>
     *
     * @param param 参数
     */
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
        H2Table source = this.selectTable(null, schema, originalName);
        if (source == null) {
            throw new IllegalArgumentException("H2 table does not exist: " + originalName);
        }
        // 生成器以源表对象承载原状、以参数承载目标状，此处按该契约组装
        DBTableAlertParam<H2Table> alertParam = new DBTableAlertParam<>(source);
        alertParam.setTable(source);
        alertParam.setTableName(target.getName());
        alertParam.getTable().setComment(target.getComment());
        alertParam.setColumns(param.getColumns());
        // 未提供的元数据按库中现状补全，索引与触发器不参与 ALTER
        alertParam.setChecks(param.getChecks() == null
                ? DBChecks.of(this.selectChecks(null, schema, originalName)) : param.getChecks());
        alertParam.setForeignKeys(param.getForeignKeys() == null
                ? DBForeignKeys.of(this.selectForeignKeys(null, schema, originalName)) : param.getForeignKeys());
        alertParam.setIndexes(param.getIndexes() == null
                ? DBIndexs.of(this.selectIndexes(null, schema, originalName)) : param.getIndexes());
        alertParam.setTriggers(param.getTriggers() == null
                ? DBTriggers.of(this.selectTriggers(DBTriggerSelectParam.of(null, schema, originalName))) : param.getTriggers());
        Map<String, H2View> savedViews = this.loadReferencedViews(schema, originalName);
        for (H2View view : savedViews.values()) {
            this.executeSqlSimple("DROP VIEW IF EXISTS "
                    + H2GeneratorUtil.qualified(schema, view.getName()) + " CASCADE");
        }
        try {
            String sql = H2TableAlertSqlGenerator.generateSqlSingle(alertParam);
            if (StringUtil.isNotBlank(sql)) {
                this.executeSqlSimple(sql);
            }
        } catch (Exception ex) {
            this.restoreViews(schema, savedViews, originalName, target.getName(), new ArrayList<DBColumn>(param.getColumns()));
            throw new ShellException(ex);
        }
        this.restoreViews(schema, savedViews, originalName, target.getName(), new ArrayList<DBColumn>(param.getColumns()));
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
                    this.executeSqlSimple(H2ViewCreateSqlGenerator.createView(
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

    /**
     * 重命名表
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param oldName  原表名
     * @param newName  新表名
     */
    @Override
    public void renameTable(String database, String schema, String oldName, String newName) {
        //        this.renameTable(this.scopeOf(database, schema), oldName, newName);
        oldName = this.requireExistingObject(schema, oldName, "table");
        this.requireAvailableName(schema, newName, oldName);
        this.executeSqlSimple("ALTER TABLE " + H2GeneratorUtil.qualified(schema, oldName)
                + " RENAME TO " + H2GeneratorUtil.quote(newName));
    }

    /**
     * 克隆表。
     *
     * @param dbName         库名称
     * @param schema         模式名称
     * @param tableName      源表名
     * @param newTableName   目标表名
     * @param includeRecord  是否复制数据
     * @return 新表名
     */
    @Override
    public String cloneTable(String dbName, String schema, String tableName,
                             String newTableName, boolean includeRecord) {
        schema = this.schemaName(dbName, schema);
        String sourceName = this.requireExistingObject(schema, tableName, "table");
        String targetName = newTableName;
        boolean includeRecords = includeRecord;
        if (StringUtil.isBlank(targetName)) {
            throw new IllegalArgumentException("H2 table name is empty");
        }
        if (this.selectTable(null, schema, targetName) != null || this.selectView(null, schema, targetName) != null) {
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
        for (H2Index index : this.<H2Index>selectIndexes(null, schema, sourceName)) {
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
        this.executeSqlSimple(script.toString());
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

    /**
     * 清空表数据
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名
     */
    @Override
    public void clearTable(String database, String schema, String tableName) {
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple("DELETE FROM " + H2GeneratorUtil.qualified(schema, tableName));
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

    /**
     * 清空表数据并重置自增
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名
     */
    @Override
    public void truncateTable(String database, String schema, String tableName) {
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple("TRUNCATE TABLE " + H2GeneratorUtil.qualified(schema, tableName));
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

    /**
     * 删除表
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名
     */
    @Override
    public void dropTable(String database, String schema, String tableName) {
        tableName = this.requireExistingObject(schema, tableName, "table");
        this.executeSqlSimple("DROP TABLE " + H2GeneratorUtil.qualified(schema, tableName));

    }

    /**
     * 查询表的建表语句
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
        H2Table full = this.selectTableSimple(database, schema, tableName);
        if (full == null) {
            return null;
        }
        return H2TableCreateSqlGenerator.createTable(
                full.getName(), this.selectColumns(new DBColumnSelectParam(database, schema, tableName)), null);
    }

    /**
     * 查询表数量
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 数量
     */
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

    /**
     * 查询视图
     *
     * @param param 参数
     * @return 视图，不存在时返回 {@code null}
     */
    @Override
    public H2View selectView(DBViewSelectParam param) {
        DBViewSelectParam selectParam = new DBViewSelectParam(param.getDbName(), param.getSchema(),
                param.getViewName());
        selectParam.setViewName(param.getViewName());
        selectParam.setFull(param.isFull());
        List<H2View> views = this.selectViews(selectParam);
        return views.stream()
                .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), param.getViewName()))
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
            Connection connection = this.getConnManager().connection();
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
    //        try (PreparedStatement statement = this.getConnManager().connection().prepareStatement(sql)) {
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
            Connection connection = this.getConnManager().connection();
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
                        String definition = scriptedDefinitions.get(triggerName);
                        if (StringUtil.isBlank(definition)) {
                            definition = this.buildTriggerDefinition(
                                    triggerName, tableName, timing, event, javaClass);
                        }
                        triggers.add(H2Trigger.of(triggerName, tableName, definition));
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
                            + "(?:(?:\"[^\"]+\"|`[^`]+`|\\[[^]]+]|[^.\\s]+)\\s*\\.\\s*)?"
                            + "(\"[^\"]+\"|`[^`]+`|\\[[^]]+]|[^.\\s(]+)");
            for (String ddl : DBSqlParser.parseSql(script.toString(), DBDialect.H2)) {
                if (H2GeneratorUtil.keywordIndex(ddl, "TRIGGER", 0) < 0) {
                    continue;
                }
                Matcher matcher = namePattern.matcher(ddl);
                if (matcher.find()) {
                    result.put(H2GeneratorUtil.unquote(matcher.group(1)), ddl);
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
     * @return 索引定义，不可用时返回null
     */
    private String buildIndexDefinition(String schema, String indexName,
                                        String tableName, String indexType) {
        try {
            Connection connection = this.getConnManager().connection();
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
     * 根据元数据重建触发器定义。
     *
     * @param triggerName 触发器名称
     * @param tableName   所属表
     * @param timing      BEFORE/AFTER
     * @param event       INSERT/UPDATE/DELETE
     * @param javaClass   Java类名
     * @return 触发器定义
     */
    private String buildTriggerDefinition(String triggerName, String tableName,
                                          String timing, String event, String javaClass) {
        if (StringUtil.isBlank(triggerName)) {
            return null;
        }
        StringBuilder builder = new StringBuilder("CREATE TRIGGER ")
                .append(H2GeneratorUtil.quote(triggerName));
        if (StringUtil.isNotBlank(timing)) {
            builder.append(' ').append(timing);
        }
        if (StringUtil.isNotBlank(event)) {
            builder.append(' ').append(event);
        }
        if (StringUtil.isNotBlank(tableName)) {
            builder.append(" ON ").append(H2GeneratorUtil.quote(tableName));
        }
        if (StringUtil.isNotBlank(javaClass)) {
            builder.append(" CALL \"").append(javaClass).append("\"");
        }
        return builder.append(';').toString();
    }

    /**
     * 查询视图列表
     *
     * @param param 参数
     * @return 视图列表
     */
    @Override
    public List<H2View> selectViews(DBViewSelectParam param) {
        String schema = this.schemaName(param.getDbName(), param.getSchema());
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
            Connection connection = this.getConnManager().connection();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, schema);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        String viewName = resultSet.getString("TABLE_NAME");
                        if (StringUtil.isNotBlank(param.getViewName())
                                && !StringUtil.equalsIgnoreCase(viewName, param.getViewName())) {
                            continue;
                        }
                        H2View view = new H2View();
                        view.setSchema(schema);
                        view.setName(viewName);
                        view.setComment(resultSet.getString("REMARKS"));
                        // 视图 SQL 定义由设计器编辑保存，完整模式加载定义
                        if (param.isFull()) {
                            view.setDefinition(this.viewDefinition(schema, viewName));
                            this.loadViewColumns(view, schema);
                            this.applyViewUpdateMapping(view, this.resolveViewUpdateMapping(
                                    connection, param.getDbName(), schema, viewName, view.columns()));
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

    /**
     * 查询视图字段
     *
     * @param param 查询参数
     * @return 字段列表
     */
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
        H2Table table = this.selectTableSimple(null, schema, objectName);
        if (table != null) {
            String scriptDefinition = this.scriptTableDefinition(schema, table.getName());
            if (StringUtil.isNotBlank(scriptDefinition)) {
                return scriptDefinition;
            }
            return H2TableCreateSqlGenerator.createTable(
                    table.getName(), this.selectColumns(new DBColumnSelectParam(database, schema, objectName)), null);
        }
        H2View view = this.selectViewSimple(null, schema, objectName);
        if (view != null) {
            String definition = this.viewDefinition(schema, view.getName());
            return StringUtil.isBlank(definition)
                    ? null : H2ViewCreateSqlGenerator.createView(view.getName(), definition);
        }
        for (H2Index index : this.selectIndexes(new DBIndexSelectParam(null, schema, null))) {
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
     * @return 合并后的 CREATE TABLE 定义，不可用时返回 null
     */
    private String scriptTableDefinition(String schema, String tableName) {
        String sql = "SCRIPT NODATA NOPASSWORDS NOSETTINGS TABLE "
                + H2GeneratorUtil.qualified(schema, tableName);
        String createTable = null;
        List<String> constraints = new ArrayList<>();
        try {
            Connection connection = this.getConnManager().connection();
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

    /**
     * 查询视图记录
     *
     * @param dbName   数据库名称
     * @param viewName 视图名称
     * @param start    起始位置
     * @param limit    限制行数
     * @param filters  过滤条件
     * @return 记录列表
     */
    /**
     * 查询视图记录
     *
     * @param param 查询参数
     * @return 记录列表
     */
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

    /**
     * 创建视图
     *
     * @param param 参数
     */
    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.executeSqlSimple(H2ViewCreateSqlGenerator.generateSqlSingle(param));
    }

    /**
     * 修改视图
     *
     * @param param 参数
     */
    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.executeSqlSimple(H2ViewAlertSqlGenerator.generateSqlSingle(param));
    }

    /**
     * 重命名视图。
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param oldName  原视图名
     * @param newName  新视图名
     */
    @Override
    public void renameView(String database, String schema, String oldName, String newName) {
        String scope = this.schemaName(database, schema);
        oldName = this.requireExistingObject(scope, oldName, "view");
        this.executeSqlSimple("ALTER TABLE " + H2GeneratorUtil.qualified(scope, oldName)
                + " RENAME TO " + H2GeneratorUtil.quote(newName));
    }

    /**
     * 克隆视图
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param viewName 视图名称
     * @param newViewName 新视图名称
     */
    @Override
    public void cloneView(String database, String schema, String viewName, String newViewName) {
        String scope = this.schemaName(database, schema);
        H2View source = this.selectView(null, scope, viewName);
        if (source == null || StringUtil.isBlank(source.getDefinition())) {
            throw new IllegalArgumentException("H2 view definition is unavailable: " + viewName);
        }
        if (this.selectView(null, scope, newViewName) != null) {
            throw new IllegalArgumentException("H2 view already exists: " + newViewName);
        }
        this.executeSqlSimple(H2ViewCreateSqlGenerator.createView(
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
            case "index" -> this.selectIndexes(new DBIndexSelectParam(null, schema, null)).stream()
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

    /**
     * 删除视图。
     *
     * @param view 视图
     */
    @Override
    public void dropView(DBView view) {
        this.dropView(view.getSchema(), (H2View) view);
    }

    /**
     * 删除视图。
     *
     * @param schema 模式名称
     * @param view   视图
     */
    private void dropView(String schema, H2View view) {
        schema = this.schemaName(schema);
        String viewName = this.requireExistingObject(schema, view.getName(), "view");
        this.executeSqlSimple("DROP VIEW " + H2GeneratorUtil.qualified(schema, viewName));
    }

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

    /**
     * 查询视图的创建语句
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param viewName 视图名称
     * @return 创建语句
     */
    @Override
    public String showCreateView(DBView view) {
        String database = view.getDbName();
        String schema = view.getSchema();
        String viewName = view.getName();
        return this.showCreate(database, schema, viewName);
    }

    /**
     * 查询视图数量
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 数量
     */
    @Override
    public int viewSize(String database, String schema) {
        String sql = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE UPPER(TABLE_SCHEMA) = UPPER(?) AND TABLE_TYPE = 'VIEW'";
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    // ===== 字段 =====

    /**
     * 查询字段
     *
     * @param param 参数
     * @return 字段列表
     */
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
            Connection connection = this.getConnManager().connection(dbName, schema);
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
                    this.selectChecks(null, schema, objectName));
            return columns;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 约束与键 =====

    /**
     * 查询检查约束列表
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param tableName 表名称
     * @return 检查约束列表
     */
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 查询外键
     *
     * @param param 参数
     * @return 外键，不存在时返回 {@code null}
     */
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
                            "(?is)^(.*?)\\s+AS\\s+(\"(?:[^\"]|\"\")*\"|[^\\s]+)\\s*$")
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
     */
    private H2ViewUpdateMapping resolveViewUpdateMapping(Connection connection, String dbName, String schema,
                                                         String viewName, DBColumns<?> viewColumns) {
        if (viewColumns == null || viewColumns.isEmpty()) {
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
        H2Table sourceTable = this.selectTableSimple(null, schema, sourceTableName);
        if (sourceTable == null) {
            return null;
        }
        List<H2Column> sourceColumns = this.selectColumns(new DBColumnSelectParam(dbName, schema, sourceTable.getName()));
        List<String> sourcePrimaryKeys = this.selectPrimaryKeys(
                connection, schema, sourceTable.getName());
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
                            "(?is)^(.*?)\\s+AS\\s+(\"(?:[^\"]|\"\")*\"|[^\\s]+)\\s*$")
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
                "^(?:\"(?:[^\"]|\"\")*\"|`[^`]*`|\\[[^\\]]*\\]|[^\\s.]+)"
                        + "(?:\\s*\\.\\s*(?:\"(?:[^\"]|\"\")*\"|`[^`]*`|\\[[^\\]]*\\]|[^\\s.]+))*",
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
                        "^(?:\"(?:[^\"]|\"\")*\"|`[^`]*`|\\[[^\\]]*\\]|[A-Za-z0-9_$]+)"
                                + "(?:\\s*\\.\\s*(?:\"(?:[^\"]|\"\")*\"|`[^`]*`|\\[[^\\]]*\\]|[A-Za-z0-9_$]+))*$")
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

    /**
     * 查询索引列表（作用域级别，包含所属表名称）
     *
     * @param param 查询参数，包含作用域名称与索引名称
     * @return 索引列表
     */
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
        try (PreparedStatement statement = this.getConnManager().connection().prepareStatement(sql)) {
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

    /**
     * 查询索引定义
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 索引定义
     */
    @Override
    public String selectIndexDefinition(String database, String schema, String indexName) {
        return ShellIndexHelper.stripTerminator(
                this.showCreate(this.schemaName(database, schema), indexName));
    }

    /**
     * 查询索引的创建语句
     *
     * @param dbName    数据库名称
     * @param indexName 索引名称
     * @return 创建语句
     */
    public String showCreateIndex(String dbName, String indexName) {
        return this.showCreate(indexName);
    }

    /**
     * 执行索引相关SQL
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param sqlList  SQL列表
     */
    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        if (sqlList == null || sqlList.isEmpty()) {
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

    /**
     * 查询触发器列表
     *
     * @param param 参数
     * @return 触发器列表
     */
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
        String sql = "DROP TRIGGER IF EXISTS "
                + H2GeneratorUtil.qualified(this.schemaName(database, schema), triggerName);
        this.executeTriggerSql(database, schema, List.of(sql));
    }

    /**
     * 判断索引是否存在
     * <p>
     * 由 {@link DBClient#existIndex(String, String, String)} 模版统一实现：
     * 模版负责把库/模式写入参数，客户端只提供 {@link #selectIndexes(DBIndexSelectParam)}。
     *
     * @param database  库名称
     * @param schema    模式名称
     * @param indexName 索引名称
     * @return 是否存在
     */
    //    @Override
    //    public boolean existIndex(String database, String schema, String indexName) {
    //        return this.selectIndexes(new DBIndexSelectParam(database, schema, indexName)).stream()
    //                .anyMatch(item -> StringUtil.equalsIgnoreCase(item.getName(), indexName));
    //    }

    //    @Override
    //    public void dropIndex(String database, String schema, String indexName) {
    //        String sql = "DROP INDEX " + DBUtil.wrap(database, schema, indexName, this.dialect());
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

    /**
     * 查询建触发器语句
     * <p>
     * H2 无 SHOW CREATE TRIGGER，按元数据重建，复用 {@link #showCreate(String, String, String)}。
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
        return this.showCreate(null, this.schemaName(database, schema), triggerName);
    }

    // ===== 序列 =====

    /**
     * 查询序列
     *
     * @param param 参数
     * @return 序列，不存在时返回 {@code null}
     */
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
        this.executeSqlSimple(H2SequenceSqlGenerator.create(sequence));
        return this.selectSequenceInternal(sequence.getSchema(), sequence.getName());
    }

    /**
     * 查询指定模式中的序列。
     *
     * @param param 查询参数
     * @return 序列列表
     */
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 创建序列
     *
     * @param param 参数
     */
    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        H2Sequence sequence = param.sequence();
        sequence.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.createSequenceInternal(sequence);
    }

    /**
     * 修改序列
     *
     * @param originalName 参数
     * @param sequence 序列
     * @return 序列
     */
    private H2Sequence alterSequenceInternal(String originalName, H2Sequence sequence) {
        H2Sequence original = this.selectSequenceInternal(sequence.getSchema(), originalName);
        for (String sql : H2SequenceSqlGenerator.alter(originalName, original, sequence)) {
            this.executeSqlSimple(sql);
        }
        return this.selectSequenceInternal(sequence.getSchema(), sequence.getName());
    }

    /**
     * 修改序列
     *
     * @param param 参数
     */
    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        H2Sequence sequence = param.sequence();
        sequence.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.alterSequenceInternal(param.originalSequence().getName(), sequence);
    }

    /**
     * 删除序列
     *
     * @param schema 模式名称，可为空
     * @param sequenceName 序列名称
     */
    private void dropSequenceInternal(String schema, String sequenceName) {
        this.executeSqlSimple(H2SequenceSqlGenerator.drop(schema, sequenceName));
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
        this.renameSequenceInternal(this.schemaName(dbName, schema), oldSequenceName, newSequenceName);
    }

    /**
     * 克隆序列
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param sourceName 参数
     * @param targetName 参数
     */
    @Override
    public void cloneSequence(String database, String schema, String sourceName, String targetName) {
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

    /**
     * 删除序列
     *
     * @param sequence 序列
     */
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
        H2Sequence full = this.selectSequence(new DBSequenceSelectParam(database, schema, sequenceName));
        return full == null ? null : ShellIndexHelper.stripTerminator(H2SequenceSqlGenerator.create(full));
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
            Connection connection = this.getConnManager().connection();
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 查询序列数量
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 数量
     */
    @Override
    public long sequenceSize(String dbName, String schema) {
        return this.selectSequences(new DBSequenceSelectParam(dbName, schema, null)).size();
    }

    // ===== 例程（函数/过程） =====

    /**
     * 查询函数
     *
     * @param param 参数
     * @return 函数，不存在时返回 {@code null}
     */
    @Override
    public H2Routine selectFunction(DBFunctionSelectParam param) {
        return this.selectFunctions(param).stream().findFirst().orElse(null);
    }

    /**
     * 查询函数列表
     *
     * @param param 参数
     * @return 函数，不存在时返回 {@code null}
     */
    @Override
    public List<H2Routine> selectFunctions(DBFunctionSelectParam param) {
        List<H2Routine> routines = this.selectRoutines(param.getDbName(), param.getSchema(), "FUNCTION");
        if (StringUtil.isNotBlank(param.getFunctionName())) {
            routines = routines.stream()
                    .filter(function -> StringUtil.equalsIgnoreCase(function.getName(), param.getFunctionName()))
                    .toList();
        }
        return routines;
    }

    /**
     * 查询存储过程
     *
     * @param param 参数
     * @return 存储过程，不存在时返回 {@code null}
     */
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
            Connection connection = this.getConnManager().connection();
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
        H2Routine routine = this.selectFunction(dbName, schema, name);
        return routine != null ? routine : this.selectProcedure(dbName, schema, name);
    }

    /**
     * 查询存储过程列表
     *
     * @param param 参数
     * @return 存储过程，不存在时返回 {@code null}
     */
    @Override
    public List<H2Routine> selectProcedures(DBProcedureSelectParam param) {
        List<H2Routine> routines = this.selectRoutines(param.getDbName(), param.getSchema(), "PROCEDURE");
        if (StringUtil.isNotBlank(param.getProcedureName())) {
            routines = routines.stream()
                    .filter(procedure -> StringUtil.equalsIgnoreCase(procedure.getName(), param.getProcedureName()))
                    .toList();
        }
        return routines;
    }

    /**
     * 新增函数。
     *
     * @param function 函数
     * @return 已创建的函数
     */
    public H2Routine createFunction(H2Routine function) {
        this.executeSqlSimple(H2FunctionSqlGenerator.create(function));
        return this.selectRoutine(null, function.getSchema(), function.getName());
    }

    /**
     * 修改函数。H2 不支持 ALTER ALIAS，采用 DROP + CREATE。
     *
     * @param originalName 原函数名
     * @param function     新函数
     * @return 修改后的函数
     */
    public H2Routine alterFunction(String originalName, H2Routine function) {
        this.dropFunctionInternal(function.getSchema(), originalName);
        return this.createFunction(function);
    }

    /**
     * 创建对象
     *
     * @param routine 参数
     * @return 结果
     */
    public H2Routine createRoutine(H2Routine routine) {
        return this.createFunction(routine);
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
        this.executeSqlSimple(H2FunctionSqlGenerator.drop(schema, functionName));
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

    /**
     * 修改函数。
     *
     * @param param 参数
     */
    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        H2Routine function = (H2Routine) param.getFunction();
        function.setSchema(this.schemaName(param.getDbName(), param.getSchema()));
        this.alterFunction(function.getName(), function);
    }

    /**
     * 重命名函数。
     *
     * @param database        库名称
     * @param schema          模式名称
     * @param oldFunctionName 原函数名称
     * @param newFunctionName 新函数名称
     */
    @Override
    public void renameFunction(String database, String schema, String oldFunctionName, String newFunctionName) {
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
        return this.createFunction(source);
    }

    /**
     * 克隆函数
     *
     * @param database        库名称
     * @param schema          模式名称
     * @param functionName    原函数名称
     * @param newFunctionName 新函数名称
     */
    @Override
    public void cloneFunction(String database, String schema, String functionName, String newFunctionName) {
        this.cloneFunctionInternal(this.schemaName(database, schema), functionName, newFunctionName);
    }

    /**
     * 克隆存储过程
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param procedureName 存储过程名称
     * @param newProcedureName 新存储过程名称
     */
    @Override
    public void cloneProcedure(String database, String schema, String procedureName, String newProcedureName) {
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

    /**
     * 删除函数。
     *
     * @param function 函数
     */
    @Override
    public void dropFunction(DBFunction function) throws Exception {
        this.dropFunctionInternal(function.getSchema(), function.getName());
    }

    /**
     * 删除过程。H2 的函数与过程同为 ALIAS，共用删除逻辑。
     *
     * @param procedure 过程
     */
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
        this.dropFunctionInternal(schema, originalName);
        return this.createFunction(source);
    }

    /**
     * 查询函数数量
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 数量
     */
    @Override
    public int functionSize(String database, String schema) {
        String sql = """
                SELECT COUNT(*) FROM INFORMATION_SCHEMA.ROUTINES
                WHERE UPPER(ROUTINE_SCHEMA) = UPPER(?) AND ROUTINE_TYPE = 'FUNCTION'
                """;
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    /**
     * 查询存储过程数量
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @return 数量
     */
    @Override
    public int procedureSize(String database, String schema) {
        String sql = """
                SELECT COUNT(*) FROM INFORMATION_SCHEMA.ROUTINES
                WHERE UPPER(ROUTINE_SCHEMA) = UPPER(?) AND ROUTINE_TYPE = 'PROCEDURE'
                """;
        return this.count(database, schema, sql, this.schemaName(database, schema));
    }

    // ===== 记录 =====

    /**
     * 查询单条记录
     *
     * @param param 参数
     * @return 记录
     */
    @Override
    public H2Record selectRecord(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param =
                (DBRecordSelectParam<H2Column, H2RecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        List<H2Column> columns = param.getColumns();
        if (columns == null || columns.isEmpty()) {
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 查询记录数量
     *
     * @param param 参数
     * @return 记录数量
     */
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
            Connection connection = this.getConnManager().connection();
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
        if (columns == null || columns.isEmpty()) {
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 查询记录列表
     *
     * @param param 参数
     * @return 记录列表
     */
    @Override
    public List<H2Record> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = (DBRecordSelectParam<H2Column, H2RecordPrimaryKey>) p;
        String schema = this.schemaName(param.getDbName(), param.getSchema());
        param.setTableName(this.canonicalObjectName(schema, param.getTableName()));
        List<H2Column> columns = param.getColumns();
        if (columns == null || columns.isEmpty()) {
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 插入记录
     *
     * @param param 参数
     * @return 受影响行数
     */
    @Override
    public long insertRecord(DBRecordInsertParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordInsertParam<?> param = (DBRecordInsertParam<?>) p;
        if (param == null || param.getRecord() == null || param.getRecord().isEmpty()) {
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 更新记录
     *
     * @param param 参数
     * @return 受影响行数
     */
    @Override
    public long updateRecord(DBRecordUpdateParam<?> p) {
        @SuppressWarnings("unchecked")
        DBRecordUpdateParam<?> param = (DBRecordUpdateParam<?>) p;
        if (param == null || param.getUpdateRecord() == null || param.getUpdateRecord().isEmpty()) {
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 删除记录
     *
     * @param param 参数
     * @return 受影响行数
     */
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
            Connection connection = this.getConnManager().connection();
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

        int execute() throws Exception;

    }

    // ===== SQL 执行 =====

    /**
     * 新增批量 SQL
     *
     * @param database 库名称，可为空
     * @param schema 模式名称，可为空
     * @param sqlList SQL 列表
     * @param newConnection 参数
     * @return 结果
     */
    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        if (sqlList == null || sqlList.isEmpty()) {
            return 0;
        }
        Connection connection = null;
        Statement statement = null;
        String oldSchema = null;
        boolean oldAutoCommit = true;
        int result = 0;
        try {
            connection = this.getConnManager().connection();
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

    /**
     * 在指定模式中执行单条SQL
     *
     * @param dbName 模式名称
     * @param sql    SQL
     * @return 执行结果
     */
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
        if (results.getResults() == null || results.getResults().isEmpty()) {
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

    /**
     * 执行SQL
     *
     * @param dbName 库名称，可为空
     * @param schema 模式名称，可为空
     * @param sql SQL 语句
     * @return 执行结果
     */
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
            List<String> sqlList = DBSqlParser.parseSql(sql, this.dialect());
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
     */
    private void enrichExecuteResult(ShellH2ExecuteResult result, String sql, String schema) {
        result.setFullColumn(new DBBaseSqlParser(sql, this.dialect()).isFullColumn(sql));
        String tableName = result.tableName();
        if (StringUtil.isBlank(tableName)) {
            return;
        }
        try {
            // 只有真实表才允许按主键编辑，视图字段不参与可编辑判定。
            if (this.selectTableSimple(null, schema, tableName) == null) {
                return;
            }
            List<H2Column> tableColumns = this.selectColumns(
                    new DBColumnSelectParam(schema, schema, tableName));
            result.enrichColumns(tableColumns);
        } catch (Exception ex) {
            JulLog.warn("Failed to enrich H2 query result columns: {}", ex.getMessage());
        }
    }

    /**
     * 执行SQL
     *
     * @param name 名称
     * @param sql SQL 语句
     * @return SQL
     */
    @Override
    public DBRawQueryResults executeSqlRaw(String name, String sql) throws Exception {
        return this.executeSqlRaw(sql);
    }

    /**
     * 执行SQL
     *
     * @param sql SQL 语句
     * @return SQL
     */
    @Override
    public DBRawQueryResults executeSqlRaw(String sql) throws Exception {
        DBRawQueryResults results = new DBRawQueryResults();
        Connection connection = null;
        boolean oldAutoCommit = true;
        boolean transactional = true;
        boolean failed = false;
        try {
            this.printSql(sql);
            List<String> sqlList = DBSqlParser.parseSql(sql, this.dialect());
            connection = this.getConnManager().connection();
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

    /**
     * 执行单条或脚本 SQL，失败时抛出异常。
     *
     * @param sql SQL
     */
    public void executeSqlSimple(String sql) {
        DBQueryResults<ShellH2ExecuteResult> results =
                (DBQueryResults<ShellH2ExecuteResult>) this.executeSql(null, this.schema(), sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    /**
     * 在指定模式中执行单条或脚本 SQL，失败时抛出异常。
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param sql      SQL
     */
    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        DBQueryResults<ShellH2ExecuteResult> results =
                this.executeSql(database, schema, sql);
        if (!results.isSuccess()) {
            throw new ShellException(results.getErrMsg());
        }
    }

    /**
     * 执行 H2 查询计划分析。
     *
     * @param sql SQL
     * @return 分析结果
     */
    /**
     * 执行 H2 查询计划分析。
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param sql      SQL
     * @return 分析结果
     */
    @Override
    public DBQueryResults<ShellH2ExecuteResult> explainSql(String database, String schema, String sql) {
        String scope = this.schemaName(database, schema);
        DBQueryResults<ShellH2ExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.dialect());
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
            Connection connection = this.getConnManager().connection();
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

    /**
     * 获取对象
     *
     * @param statement 语句
     * @return 结果
     */
    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.getGeneratedKeys()) {
            return resultSet.next() ? resultSet.getLong(1) : null;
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

    // ===== 元信息 =====

    /**
     * 查询产品信息
     *
     * @return 结果
     */
    @Override
    public String selectProduct() {
        return "H2 " + this.selectVersion();
    }

    /**
     * 查询版本
     *
     * @return 结果
     */
    @Override
    public String selectVersion() {
        return this.queryString("SELECT H2VERSION()");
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
        return feature == DBFeature.CHECK;
    }

}
