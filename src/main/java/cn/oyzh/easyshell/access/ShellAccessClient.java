package cn.oyzh.easyshell.access;

import cn.oyzh.common.db.SqlAnalyzer;
import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcConnConfig;
import cn.oyzh.easyshell.jdbc.ShellJdbcConnManager;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBScope;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.view.DBView;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Microsoft Access 客户端。
 * <p>
 * 复用通用 JDBC 兼容模式的标准元数据、记录 CRUD 与 SQL 执行实现，并按 UCanAccess
 * 实测能力收敛差异：
 * <ul>
 *     <li>单文件单连接：忽略库/模式作用域，始终访问连接对应的 {@code .accdb}/{@code .mdb}；</li>
 *     <li>标识符固定使用反引号（UCanAccess 不把双引号当标识符）；</li>
 *     <li>只读在客户端层强制（驱动不支持只读 URL 属性）；</li>
 *     <li>视图只读浏览；触发器、函数、过程、类型、序列、事件不存在，查询返回空、写入抛不支持异常；</li>
 *     <li>DDL 仅支持建表、加列、重命名表、删除表、清空表与建索引；列修改/删除、索引删除不支持；</li>
 *     <li>连接失效后由 {@link ShellAccessConnManager} 在下次取连接时重建。</li>
 * </ul>
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellAccessClient extends ShellJdbcClient {

    /**
     * 构造 Access 客户端
     *
     * @param shellConnect shell 连接
     */
    public ShellAccessClient(ShellConnect shellConnect) {
        super(shellConnect);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.ACCESS;
    }

    @Override
    protected ShellJdbcConnManager newConnManager() {
        return new ShellAccessConnManager();
    }

    @Override
    protected ShellJdbcConnConfig connConfig() {
        return ShellAccessHelper.connConfig(this.getShellConnect());
    }

    @Override
    public boolean supportCatalogs() {
        return false;
    }

    @Override
    public boolean supportSchemas() {
        return false;
    }

    @Override
    public String currentCatalog() {
        return null;
    }

    @Override
    public String currentSchema() {
        return null;
    }

    @Override
    public String identifierQuote() {
        return "`";
    }

    @Override
    public Connection connection(String database, String schema) throws Exception {
        return this.connection();
    }

    @Override
    protected String scopeCatalog(DBScope param) {
        return null;
    }

    @Override
    protected String scopeSchema(DBScope param) {
        return null;
    }

    @Override
    protected String tableQualified(String dbName, String schema, String tableName) {
        return this.quote(tableName);
    }

    @Override
    public void applyScope(DBScope param, String database, String schema) {
        if (param != null) {
            param.setDbName(null);
            param.setSchema(null);
        }
    }

    // ===== 只读控制 =====

    /**
     * 校验可写；Access 只读由客户端强制（驱动不识别只读 URL 属性）
     */
    protected void checkWritable() {
        if (this.isReadonly()) {
            throw new ShellException("Access connection is read-only");
        }
    }

    /**
     * 构建不支持操作异常
     *
     * @param operation 操作名称
     * @return 异常
     */
    protected ShellException unsupported(String operation) {
        return new ShellException("Access does not support: " + operation);
    }

    // ===== 不支持的对象类型（返回空列表） =====

    @Override
    public <T extends DBDatabase> List<T> selectDatabases() {
        return List.of();
    }

    @Override
    public List<String> databaseNames() {
        return List.of();
    }

    @Override
    public <T extends DBSchema> List<T> selectSchemas(String database) {
        return List.of();
    }

    @Override
    public <T extends DBTrigger> List<T> selectTriggers(DBTriggerSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBFunction> List<T> selectFunctions(DBFunctionSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBFunction> T selectFunction(DBFunctionSelectParam param) {
        return null;
    }

    @Override
    public <T extends DBProcedure> List<T> selectProcedures(DBProcedureSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBProcedure> T selectProcedure(DBProcedureSelectParam param) {
        return null;
    }

    @Override
    public <T extends DBType> List<T> selectTypes(DBTypeSelectParam param) {
        return List.of();
    }

    @Override
    public <T extends DBSequence> List<T> selectSequences(DBSequenceSelectParam param) {
        return List.of();
    }

    @Override
    public boolean isSupportFeature(cn.oyzh.fx.db.DBFeature feature) {
        return false;
    }

    // ===== SQL 执行 =====

    @Override
    public DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        if (this.isReadonly()) {
            List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
            for (String item : sqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.ACCESS)) {
                    DBQueryResults<ShellJdbcExecuteResult> results = new DBQueryResults<>();
                    results.setErrMsg("Access connection is read-only: " + item.trim());
                    return results;
                }
            }
        }
        return super.executeSql(database, schema, sql);
    }

    @Override
    public void executeSqlList(String database, String schema, List<String> sqlList) {
        if (this.isReadonly() && sqlList != null) {
            for (String item : sqlList) {
                if (StringUtil.isNotBlank(item) && !SqlAnalyzer.isQuery(item, SqlDatabase.ACCESS)) {
                    throw new ShellException("Access connection is read-only: " + item.trim());
                }
            }
        }
        super.executeSqlList(database, schema, sqlList);
    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList) {
        this.checkWritable();
        return super.insertBatch(database, schema, sqlList);
    }

    @Override
    public int insertBatch(String database, String schema, List<String> sqlList, boolean newConnection) {
        this.checkWritable();
        return super.insertBatch(database, schema, sqlList, newConnection);
    }

    @Override
    public DBQueryResults<ShellJdbcExecuteResult> explainSql(String dbName, String schema, String sql) {
        DBQueryResults<ShellJdbcExecuteResult> results = new DBQueryResults<>();
        List<String> sqlList = DBSqlParser.parseSql(sql, this.getDialect());
        for (String statement : sqlList) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            String trimmed = statement.trim();
            String upper = trimmed.toUpperCase(Locale.ROOT);
            String explain;
            if (upper.startsWith("EXPLAIN PLAN")) {
                explain = trimmed;
            } else if (upper.startsWith("EXPLAIN")) {
                explain = "EXPLAIN PLAN FOR " + trimmed.substring("EXPLAIN".length()).trim();
            } else {
                explain = "EXPLAIN PLAN FOR " + trimmed;
            }
            DBQueryResults<ShellJdbcExecuteResult> one =
                    (DBQueryResults<ShellJdbcExecuteResult>) this.executeSql(dbName, schema, explain);
            if (one.getResults() != null) {
                for (ShellJdbcExecuteResult result : one.getResults()) {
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

    // ===== 记录写操作 =====

    @Override
    public long insertRecord(DBRecordInsertParam<?> param) {
        this.checkWritable();
        return super.insertRecord(param);
    }

    /**
     * UCanAccess 5.1.3 的列元数据不报告自增属性（{@code IS_AUTOINCREMENT} 恒为 NO），
     * 因此插入时主键无数据即视为需要回填生成键，仍由驱动的 {@code getGeneratedKeys} 返回 COUNTER 值。
     */
    @Override
    protected boolean shouldReturnGeneratedKeys(DBRecordInsertParam<?> param) {
        if (param == null || param.getPrimaryKey() == null) {
            return false;
        }
        return param.getPrimaryKey().shouldReturnData() || param.getPrimaryKey().data() == null;
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> param) {
        this.checkWritable();
        return super.updateRecord(param);
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> param) {
        this.checkWritable();
        return super.deleteRecord(param);
    }

    // ===== 表 DDL =====

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("Access table create parameter is empty");
        }
        String tableName = param.tableName();
        if (StringUtil.isBlank(tableName)) {
            throw new ShellException("Access table name is empty");
        }
        List<DBColumn> columns = new ArrayList<>();
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column != null && !column.isDeleted()) {
                    columns.add(column);
                }
            }
        }
        if (columns.isEmpty()) {
            throw new ShellException("Access table requires at least one column: " + tableName);
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger != null && !trigger.isDeleted()) {
                    throw this.unsupported("TRIGGER");
                }
            }
        }
        for (DBColumn column : columns) {
            if (StringUtil.isBlank(column.getName())) {
                throw new ShellException("Access table column name is empty");
            }
        }
        List<String> primaryKeys = columns.stream()
                .filter(DBColumn::isPrimaryKey)
                .map(DBColumn::getName)
                .toList();
        boolean compositePrimaryKey = primaryKeys.size() > 1;
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : columns) {
            definitions.add(this.columnDefinition(column, !compositePrimaryKey));
        }
        if (compositePrimaryKey) {
            definitions.add("PRIMARY KEY (" + primaryKeys.stream().map(this::quote)
                    .collect(Collectors.joining(", ")) + ")");
        }
        if (param.hasCheck()) {
            for (DBCheck check : param.getChecks()) {
                if (check == null || check.isDeleted() || check.isInvalid()) {
                    continue;
                }
                StringBuilder builder = new StringBuilder();
                if (StringUtil.isNotBlank(check.getName())) {
                    builder.append("CONSTRAINT ").append(this.quote(check.getName())).append(' ');
                }
                builder.append("CHECK (").append(check.getClause().trim()).append(')');
                definitions.add(builder.toString());
            }
        }
        if (param.hasForeignKey()) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (!this.isValidForeignKey(foreignKey)) {
                    continue;
                }
                String definition = this.foreignKeyDefinition(foreignKey);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        StringBuilder sql = new StringBuilder("CREATE TABLE ").append(this.quote(tableName))
                .append(" (\n    ").append(String.join(",\n    ", definitions)).append("\n)");
        this.executeSqlSimple(null, null, sql.toString());
        // 索引需在建表后单独创建
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String indexSql = this.indexDefinition(index, tableName);
                if (StringUtil.isNotBlank(indexSql)) {
                    this.executeSqlSimple(null, null, indexSql);
                }
            }
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        this.checkWritable();
        if (param == null || param.getTable() == null) {
            throw new ShellException("Access table alert parameter is empty");
        }
        DBTable table = param.getTable();
        String newName = StringUtil.isBlank(param.tableName()) ? table.getName() : param.tableName();
        String originalName = StringUtil.isNotBlank(table.originalName()) ? table.originalName() : newName;
        if (StringUtil.isBlank(originalName)) {
            throw new ShellException("Access table original name is empty");
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger != null && !trigger.isDeleted()) {
                    throw this.unsupported("TRIGGER");
                }
            }
        }
        List<DBColumn> addColumns = new ArrayList<>();
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column == null) {
                    continue;
                }
                if (column.isDeleted()) {
                    if (!column.isCreated()) {
                        throw this.unsupported("DROP COLUMN " + column.getName());
                    }
                    continue;
                }
                if (column.isCreated()) {
                    addColumns.add(column);
                } else if (column.isColumnChanged()) {
                    throw this.unsupported("ALTER COLUMN " + column.getName());
                }
            }
        }
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && (index.isCreated() || index.isDeleted() || index.isChanged())) {
                    throw this.unsupported("ALTER INDEX " + index.getName());
                }
            }
        }
        if (param.hasCheck()) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && (check.isCreated() || check.isDeleted() || check.isChanged())) {
                    throw this.unsupported("ALTER CHECK " + check.getName());
                }
            }
        }
        if (param.hasForeignKey()) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey != null && (foreignKey.isCreated() || foreignKey.isDeleted() || foreignKey.isChanged())) {
                    throw this.unsupported("ALTER FOREIGN KEY " + foreignKey.getName());
                }
            }
        }
        if (!addColumns.isEmpty()) {
            long rowCount = this.selectRecordCount(new DBRecordSelectParam<>(null, null, originalName));
            for (DBColumn column : addColumns) {
                if (StringUtil.isBlank(column.getName())) {
                    throw new ShellException("Access table column name is empty");
                }
                if (column.isPrimaryKey() || column.isAutoIncrement()) {
                    throw this.unsupported("ALTER PRIMARY KEY " + column.getName());
                }
                if (!column.isNullable() && this.defaultLiteral(column) == null && rowCount > 0) {
                    throw new ShellException("Access requires a DEFAULT value when adding NOT NULL column "
                            + column.getName() + " to a non-empty table");
                }
            }
            for (DBColumn column : addColumns) {
                String sql = "ALTER TABLE " + this.quote(originalName)
                        + " ADD COLUMN " + this.columnDefinition(column);
                this.executeSqlSimple(null, null, sql);
            }
        }
        if (StringUtil.isNotBlank(newName) && !StringUtil.equalsIgnoreCase(newName, originalName)) {
            this.renameTable(new DBRenameParam(null, null, originalName, newName));
        }
    }

    @Override
    public void renameTable(DBRenameParam param) {
        this.checkWritable();
        if (param == null || StringUtil.isBlank(param.getName()) || StringUtil.isBlank(param.getNewName())) {
            throw new ShellException("Access table rename parameter is empty");
        }
        String sql = "ALTER TABLE " + this.quote(param.getName())
                + " RENAME TO " + this.quote(param.getNewName());
        this.executeSqlSimple(null, null, sql);
    }

    @Override
    public void clearTable(DBTable object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        this.executeSqlSimple(null, null, "DELETE FROM " + this.quote(object.getName()));
    }

    @Override
    public void truncateTable(DBTable object) {
        // Access 无 TRUNCATE，用 DELETE FROM 清空（不重置自增）
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        this.executeSqlSimple(null, null, "DELETE FROM " + this.quote(object.getName()));
    }

    @Override
    public void dropTable(DBTable object) {
        this.checkWritable();
        if (object == null || StringUtil.isBlank(object.getName())) {
            return;
        }
        this.executeSqlSimple(null, null, "DROP TABLE " + this.quote(object.getName()));
    }

    @Override
    public String showCreateIndex(DBIndex index) {
        return this.selectIndexDefinition(index);
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.checkWritable();
        throw this.unsupported("DROP INDEX");
    }

    @Override
    public void dropIndexIfExists(DBIndex object) {
        this.checkWritable();
        throw this.unsupported("DROP INDEX");
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE TABLE");
    }

    // ===== DDL 片段生成 =====

    /**
     * 生成字段定义
     *
     * @param column 字段
     * @return 字段定义
     */
    private String columnDefinition(DBColumn column) {
        return this.columnDefinition(column, true);
    }

    /**
     * 生成字段定义
     *
     * @param column        字段
     * @param inlinePrimary 是否在列定义中输出主键
     * @return 字段定义
     */
    private String columnDefinition(DBColumn column, boolean inlinePrimary) {
        StringBuilder builder = new StringBuilder(this.quote(column.getName())).append(' ');
        if (column.isAutoIncrement() && inlinePrimary && column.isPrimaryKey()) {
            builder.append("COUNTER PRIMARY KEY");
        } else if (column.isAutoIncrement()) {
            builder.append("COUNTER");
        } else {
            builder.append(this.ddlType(column));
            if (inlinePrimary && column.isPrimaryKey()) {
                builder.append(" PRIMARY KEY");
            } else if (!column.isNullable()) {
                builder.append(" NOT NULL");
            }
        }
        String defaultValue = this.defaultLiteral(column);
        if (defaultValue != null) {
            builder.append(" DEFAULT ").append(defaultValue);
        }
        return builder.toString();
    }

    /**
     * 映射字段类型为 Access DDL 可用类型
     *
     * @param column 字段
     * @return Access 类型
     */
    private String ddlType(DBColumn column) {
        String rawType = column.getType() == null ? "" : column.getType().trim().toUpperCase(Locale.ROOT);
        int index = rawType.indexOf('(');
        String baseType = (index > 0 ? rawType.substring(0, index) : rawType).trim();
        Integer size = column.getSize();
        if (size == null) {
            size = parseSize(rawType);
        }
        Integer digits = column.getDigits();
        return switch (baseType) {
            case "COUNTER", "AUTOINCREMENT", "AUTO_INCREMENT", "IDENTITY" -> "COUNTER";
            case "INTEGER", "INT", "INT4", "MEDIUMINT", "BIGINT", "INT8", "LONG" -> "LONG";
            case "SMALLINT", "INT2", "TINYINT", "BYTE" -> "SMALLINT";
            case "DOUBLE", "DOUBLE PRECISION", "FLOAT", "FLOAT8", "REAL", "SINGLE" -> "DOUBLE";
            case "DECIMAL", "NUMERIC", "NUMBER", "DEC" -> {
                int precision = size != null && size > 0 ? Math.min(size, 28) : 18;
                int scale = digits != null && digits > 0 ? Math.min(digits, precision) : 0;
                yield "DECIMAL(" + precision + "," + scale + ")";
            }
            case "CURRENCY" -> "CURRENCY";
            case "TEXT", "VARCHAR", "NVARCHAR", "CHAR", "NCHAR", "CHARACTER", "CHARACTER VARYING", "STRING" -> {
                if (size != null && size > 0 && size <= 255) {
                    yield "TEXT(" + size + ")";
                }
                yield "MEMO";
            }
            case "MEMO", "LONGVARCHAR", "LONGNVARCHAR", "CLOB", "NCLOB", "LONGTEXT", "MEDIUMTEXT" -> "MEMO";
            case "DATETIME", "TIMESTAMP", "TIMESTAMP WITHOUT TIME ZONE", "DATETIME2", "SMALLDATETIME" -> "DATETIME";
            case "DATE" -> "DATE";
            case "TIME", "TIME WITHOUT TIME ZONE" -> "TIME";
            case "BOOLEAN", "BOOL", "YESNO", "BIT" -> "YESNO";
            case "BINARY", "FIXED" -> "BINARY(" + (size != null && size > 0 ? Math.min(size, 255) : 255) + ")";
            case "VARBINARY", "VARBINARY2", "RAW", "BYTEA" -> "VARBINARY("
                    + (size != null && size > 0 ? Math.min(size, 4000) : 255) + ")";
            case "BLOB", "LONGVARBINARY", "OLE", "OLEOBJECT", "IMAGE", "LONGBLOB", "MEDIUMBLOB" -> "OLE";
            default -> baseType.isEmpty() ? "TEXT(255)" : baseType;
        };
    }

    /**
     * 从类型文本中解析长度
     *
     * @param type 类型文本
     * @return 长度，无法解析返回 null
     */
    private static Integer parseSize(String type) {
        if (StringUtil.isBlank(type)) {
            return null;
        }
        int start = type.indexOf('(');
        int end = type.indexOf(')');
        if (start < 0 || end <= start + 1) {
            return null;
        }
        String content = type.substring(start + 1, end).trim();
        int comma = content.indexOf(',');
        if (comma >= 0) {
            content = content.substring(0, comma).trim();
        }
        try {
            return Integer.parseInt(content);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 获取默认值字面量
     *
     * @param column 字段
     * @return 默认值表达式，无默认值时返回 null
     */
    private String defaultLiteral(DBColumn column) {
        Object value = column.getDefaultValue();
        if (value == null) {
            return null;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        String upper = text.toUpperCase(Locale.ROOT);
        if (upper.equals("NULL") || upper.equals("TRUE") || upper.equals("FALSE")
                || text.matches("[-+]?\\d+(\\.\\d+)?")
                || (text.startsWith("'") && text.endsWith("'") && text.length() >= 2)
                || (text.startsWith("#") && text.endsWith("#") && text.length() >= 2)
                || text.matches("(?i)^[A-Z_][A-Z0-9_]*\\(.*\\)$")) {
            return text;
        }
        return "'" + text.replace("'", "''") + "'";
    }

    /**
     * 判断外键定义是否可用于 Access 单文件库。
     * <p>Access 无引用库概念，不要求 referencedDatabase；引用字段与引用表仍为必需。</p>
     *
     * @param foreignKey 外键
     * @return 是否有效
     */
    private boolean isValidForeignKey(DBForeignKey foreignKey) {
        return foreignKey != null
                && !foreignKey.isDeleted()
                && StringUtil.isNotBlank(foreignKey.getName())
                && CollectionUtil.isNotEmpty(foreignKey.getColumns())
                && CollectionUtil.isNotEmpty(foreignKey.getReferencedColumns())
                && StringUtil.isNotBlank(foreignKey.getReferencedTable());
    }

    /**
     * 生成外键约束定义
     *
     * @param foreignKey 外键
     * @return 约束定义，无效时返回 null
     */
    private String foreignKeyDefinition(DBForeignKey foreignKey) {
        List<String> columns = foreignKey.getColumns();
        String referencedTable = foreignKey.getReferencedTable();
        if (CollectionUtil.isEmpty(columns) || StringUtil.isBlank(referencedTable)) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        if (StringUtil.isNotBlank(foreignKey.getName())) {
            builder.append("CONSTRAINT ").append(this.quote(foreignKey.getName())).append(' ');
        }
        builder.append("FOREIGN KEY (")
                .append(columns.stream().map(this::quote).collect(Collectors.joining(", ")))
                .append(") REFERENCES ").append(this.quote(referencedTable));
        List<String> referencedColumns = foreignKey.getReferencedColumns();
        if (CollectionUtil.isNotEmpty(referencedColumns)) {
            builder.append(" (")
                    .append(referencedColumns.stream().map(this::quote).collect(Collectors.joining(", ")))
                    .append(')');
        }
        this.appendPolicy(builder, "ON DELETE", foreignKey.getDeletePolicy());
        this.appendPolicy(builder, "ON UPDATE", foreignKey.getUpdatePolicy());
        return builder.toString();
    }

    /**
     * 追加外键策略子句
     *
     * @param builder 构建器
     * @param prefix  前缀
     * @param policy  策略
     */
    private void appendPolicy(StringBuilder builder, String prefix, String policy) {
        if (StringUtil.isBlank(policy)) {
            return;
        }
        String value = policy.trim().toUpperCase(Locale.ROOT);
        switch (value) {
            case "CASCADE", "SET NULL", "SET DEFAULT" ->
                    builder.append(' ').append(prefix).append(' ').append(value);
            default -> {
                // NO ACTION / RESTRICT 为默认语义，Access DDL 不输出
            }
        }
    }

    /**
     * 生成索引定义
     *
     * @param index            索引
     * @param defaultTableName 默认表名
     * @return 建索引语句，无法生成时返回 null
     */
    private String indexDefinition(DBIndex index, String defaultTableName) {
        if (index == null || StringUtil.isBlank(index.getName())) {
            return null;
        }
        String tableName = StringUtil.isNotBlank(index.getTableName())
                ? index.getTableName() : defaultTableName;
        List<DBIndexColumn> columns = index.getColumns();
        if (StringUtil.isBlank(tableName) || CollectionUtil.isEmpty(columns)) {
            String definition = StringUtil.blankToDefault(index.getDefinition(), index.getCreateDefinition());
            return StringUtil.isNotBlank(definition) ? definition.trim() : null;
        }
        StringBuilder builder = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            builder.append("UNIQUE ");
        }
        builder.append("INDEX ").append(this.quote(index.getName()))
                .append(" ON ").append(this.quote(tableName)).append(" (")
                .append(columns.stream()
                        .map(DBIndexColumn::getColumnName)
                        .map(this::quote)
                        .collect(Collectors.joining(", ")))
                .append(')');
        if (StringUtil.isNotBlank(index.getWhere())) {
            builder.append(" WHERE ").append(index.getWhere());
        }
        return builder.toString();
    }

    // ===== 不支持的对象 DDL / 写操作 =====

    @Override
    public void createView(DBViewCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE VIEW");
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER VIEW");
    }

    @Override
    public void renameView(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME VIEW");
    }

    @Override
    public void cloneView(DBCloneParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE VIEW");
    }

    @Override
    public void dropView(DBView view) {
        this.checkWritable();
        throw this.unsupported("DROP VIEW");
    }

    @Override
    public void dropViewIfExists(DBView object) {
        this.checkWritable();
        throw this.unsupported("DROP VIEW");
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.checkWritable();
        throw this.unsupported("DROP TRIGGER");
    }

    @Override
    public void dropTriggerIfExists(DBTrigger trigger) {
        this.checkWritable();
        throw this.unsupported("DROP TRIGGER");
    }

    @Override
    public void executeTriggerSql(String database, String schema, List<String> sqlList) {
        this.checkWritable();
        throw this.unsupported("TRIGGER");
    }

    @Override
    public void createType(DBType type) {
        this.checkWritable();
        throw this.unsupported("CREATE TYPE");
    }

    @Override
    public void alertType(DBType type) {
        this.checkWritable();
        throw this.unsupported("ALTER TYPE");
    }

    @Override
    public void renameType(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME TYPE");
    }

    @Override
    public void cloneType(DBCloneParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE TYPE");
    }

    @Override
    public void dropType(DBType type) {
        this.checkWritable();
        throw this.unsupported("DROP TYPE");
    }

    @Override
    public void dropTypeIfExists(DBType object) {
        this.checkWritable();
        throw this.unsupported("DROP TYPE");
    }

    @Override
    public void executeTypeSql(String database, String schema, List<String> sqlList) {
        this.checkWritable();
        throw this.unsupported("TYPE");
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE SEQUENCE");
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER SEQUENCE");
    }

    @Override
    public void renameSequence(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME SEQUENCE");
    }

    @Override
    public void cloneSequence(DBCloneParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE SEQUENCE");
    }

    @Override
    public void dropSequence(DBSequence sequence) throws SQLException {
        this.checkWritable();
        throw this.unsupported("DROP SEQUENCE");
    }

    @Override
    public void dropSequenceIfExists(DBSequence object) throws SQLException {
        this.checkWritable();
        throw this.unsupported("DROP SEQUENCE");
    }

    @Override
    public void restartSequence(DBSequenceRestartParam param) {
        this.checkWritable();
        throw this.unsupported("RESTART SEQUENCE");
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE FUNCTION");
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE PROCEDURE");
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER FUNCTION");
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER PROCEDURE");
    }

    @Override
    public void renameFunction(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME FUNCTION");
    }

    @Override
    public void renameProcedure(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME PROCEDURE");
    }

    @Override
    public void cloneFunction(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE FUNCTION");
    }

    @Override
    public void cloneProcedure(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE PROCEDURE");
    }

    @Override
    public void dropFunction(DBFunction function) throws Exception {
        this.checkWritable();
        throw this.unsupported("DROP FUNCTION");
    }

    @Override
    public void dropFunctionIfExists(DBFunction object) throws Exception {
        this.checkWritable();
        throw this.unsupported("DROP FUNCTION");
    }

    @Override
    public void dropProcedure(DBProcedure procedure) throws Exception {
        this.checkWritable();
        throw this.unsupported("DROP PROCEDURE");
    }

    @Override
    public void dropProcedureIfExists(DBProcedure object) throws Exception {
        this.checkWritable();
        throw this.unsupported("DROP PROCEDURE");
    }

    @Override
    public void createEvent(DBEventCreateParam<?> param) {
        this.checkWritable();
        throw this.unsupported("CREATE EVENT");
    }

    @Override
    public void alertEvent(DBEventAlertParam<?> param) {
        this.checkWritable();
        throw this.unsupported("ALTER EVENT");
    }

    @Override
    public void renameEvent(DBRenameParam param) {
        this.checkWritable();
        throw this.unsupported("RENAME EVENT");
    }

    @Override
    public void cloneEvent(DBCloneParam param) {
        this.checkWritable();
        throw this.unsupported("CLONE EVENT");
    }

    @Override
    public void dropEvent(DBEvent event) {
        this.checkWritable();
        throw this.unsupported("DROP EVENT");
    }

    @Override
    public void dropEventIfExists(DBEvent object) {
        this.checkWritable();
        throw this.unsupported("DROP EVENT");
    }
}
