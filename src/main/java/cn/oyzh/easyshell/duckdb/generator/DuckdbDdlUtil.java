package cn.oyzh.easyshell.duckdb.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * DuckDB DDL 公共工具。
 * <p>
 * DuckDB 标识符使用双引号；类型体系为原生 SQL 类型（INTEGER/BIGINT/VARCHAR/
 * DECIMAL/TIMESTAMP/TIMESTAMPTZ/BOOLEAN/BLOB/UUID/JSON...）；无 IDENTITY/SERIAL，
 * 自增通过序列 + {@code DEFAULT nextval('schema.seq')} 表达。
 * 客户端与设计页预览生成器共用本工具，避免两处 SQL 漂移。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public final class DuckdbDdlUtil {

    private DuckdbDdlUtil() {
    }

    /**
     * 包装标识符
     */
    public static String quote(String name) {
        if (name == null) {
            return null;
        }
        return "\"" + name.replace("\"", "\"\"") + "\"";
    }

    /**
     * 限定名（schema.object）
     */
    public static String qualified(String schema, String name) {
        if (StringUtil.isBlank(schema)) {
            return quote(name);
        }
        return quote(schema) + "." + quote(name);
    }

    /**
     * 字符串字面量
     */
    public static String literal(String value) {
        if (value == null) {
            return "NULL";
        }
        return "'" + value.replace("'", "''") + "'";
    }

    /**
     * 校验对象名非空
     */
    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("DuckDB object name is empty");
        }
    }

    /**
     * 去掉末尾分号
     */
    public static String stripSemicolon(String definition) {
        String text = StringUtil.blankToDefault(definition, "").trim();
        while (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        return text;
    }

    /**
     * 将普通建索引 DDL 转为幂等形式；已经包含 IF NOT EXISTS 时原样返回。
     *
     * @param definition 索引 DDL
     * @return 幂等索引 DDL
     */
    public static String withIndexIfNotExists(String definition) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        return definition.trim().replaceFirst(
                "(?i)^(CREATE\\s+(?:UNIQUE\\s+)?INDEX\\s+)(?!IF\\s+NOT\\s+EXISTS)",
                "$1IF NOT EXISTS ");
    }

    /**
     * 规范化 CHECK 表达式，用于差异比较和 DDL 生成。
     * <p>
     * DuckDB 回读的约束文本通常比用户输入多一层表达式括号，例如
     * {@code CHECK((id > 0))}。仅最外层括号成对包裹整个表达式时才移除，
     * 避免破坏 {@code (a > 0) OR (b > 0)} 这类括号只包裹局部子句的表达式。
     */
    public static String normalizeCheckExpression(String clause) {
        String text = stripSemicolon(clause).replaceAll("\\s+", " ").trim();
        while (text.length() >= 2 && text.charAt(0) == '(' && text.charAt(text.length() - 1) == ')'
                && outerParenthesesWrapAll(text)) {
            text = text.substring(1, text.length() - 1).trim();
        }
        return text;
    }

    private static boolean outerParenthesesWrapAll(String text) {
        int depth = 0;
        boolean inString = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\'') {
                // DuckDB/SQL 字符串中的两个单引号表示转义引号，不能按字符串结束处理。
                if (inString && i + 1 < text.length() && text.charAt(i + 1) == '\'') {
                    i++;
                } else {
                    inString = !inString;
                }
                continue;
            }
            if (inString) {
                continue;
            }
            if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
                if (depth == 0 && i != text.length() - 1) {
                    return false;
                }
                if (depth < 0) {
                    return false;
                }
            }
        }
        return !inString && depth == 0;
    }

    /**
     * 从 DuckDB 完整 CREATE TRIGGER 语句中提取触发动作主体。
     * <p>
     * DuckDB 触发器动作是单条 SQL，目录 SQL 形如：
     * {@code CREATE TRIGGER ... ON t [REFERENCING ...] FOR EACH STATEMENT INSERT ...;}。
     * 表设计器只编辑动作部分，因此按 FOR EACH 子句之后截取；无法识别时退回整段文本。
     *
     * @param createSql 完整触发器 SQL
     * @return 触发动作主体
     */
    public static String extractTriggerBody(String createSql) {
        String text = stripSemicolon(createSql);
        if (StringUtil.isBlank(text)) {
            return "";
        }
        java.util.regex.Matcher matcher = Pattern.compile(
                "(?is)\\bFOR\\s+EACH\\s+(?:ROW|STATEMENT)\\b\\s*(.*)$").matcher(text);
        if (matcher.find()) {
            return stripSemicolon(matcher.group(1));
        }
        return text;
    }

    /**
     * 生成 DuckDB 触发器 DDL。
     * <p>
     * DuckDB 2.0 不支持模式限定的触发器名称（表名可以限定），执行前由连接切换到对应 schema。
     * 表格设计器当前生成语句级触发器；从目录回读且未修改的行级触发器会保留原始 CREATE SQL。
     *
     * @param trigger   触发器
     * @param schema    模式
     * @param tableName 表名
     * @return DDL；信息不完整时返回 null
     */
    public static String triggerDefinition(DBTrigger trigger, String schema, String tableName) {
        if (trigger == null || StringUtil.isBlank(trigger.getName()) || StringUtil.isBlank(tableName)) {
            return null;
        }
        String body = StringUtil.blankToDefault(trigger.getDefinition(), "").trim();
        if (StringUtil.isBlank(body)) {
            return null;
        }
        // 高级编辑器/历史数据可能直接保存了完整 CREATE TRIGGER，避免再次包裹头部。
        if (body.regionMatches(true, 0, "CREATE", 0, 6)
                && Pattern.compile("(?is)^\\s*CREATE\\s+(?:OR\\s+REPLACE\\s+)?TRIGGER\\b").matcher(body).find()) {
            return stripSemicolon(body) + ";";
        }
        String policy = normalizeTriggerPolicy(trigger.getPolicy());
        String storedDefinition = trigger.getCreateDefinition();
        String orientation = extractTriggerOrientation(storedDefinition);
        String referencing = "";
        String updateColumns = "";
        // REFERENCING 过渡表和 UPDATE OF 列清单与触发事件绑定。用户切换事件后不能盲目沿用，
        // 例如 INSERT 触发器不能保留 OLD TABLE，DELETE 触发器也不能保留 NEW TABLE。
        if (StringUtil.isNotBlank(storedDefinition)
                && policy.equalsIgnoreCase(extractTriggerBasePolicy(storedDefinition))) {
            referencing = extractTriggerReferencing(storedDefinition);
            if ("UPDATE".equals(policy.substring(policy.lastIndexOf(' ') + 1))) {
                updateColumns = extractTriggerUpdateColumns(storedDefinition);
            }
        }
        StringBuilder sql = new StringBuilder()
                .append("CREATE TRIGGER ").append(quote(trigger.getName())).append('\n')
                .append(policy);
        if (StringUtil.isNotBlank(updateColumns)) {
            sql.append(' ').append(updateColumns);
        }
        sql.append(" ON ").append(qualified(schema, tableName));
        if (StringUtil.isNotBlank(referencing)) {
            sql.append('\n').append(referencing);
        }
        sql.append("\nFOR EACH ").append(orientation).append('\n')
                .append(stripSemicolon(body)).append(';');
        return sql.toString();
    }

    /**
     * 提取触发器 FOR EACH 粒度，无法识别时按语句级处理。
     */
    public static String extractTriggerOrientation(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return "STATEMENT";
        }
        java.util.regex.Matcher matcher = Pattern.compile(
                "(?is)\\bFOR\\s+EACH\\s+(ROW|STATEMENT)\\b").matcher(createSql);
        return matcher.find() ? matcher.group(1).toUpperCase(Locale.ROOT) : "STATEMENT";
    }

    /**
     * 提取 REFERENCING 过渡表声明（含 REFERENCING 关键字）。
     */
    public static String extractTriggerReferencing(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return "";
        }
        java.util.regex.Matcher matcher = Pattern.compile(
                "(?is)\\b(REFERENCING\\s+.*?)\\s+FOR\\s+EACH\\s+(?:ROW|STATEMENT)\\b").matcher(createSql);
        return matcher.find() ? normalizeHeaderFragment(matcher.group(1)) : "";
    }

    /**
     * 提取 UPDATE OF 列清单片段（含 OF 关键字）。
     */
    public static String extractTriggerUpdateColumns(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return "";
        }
        java.util.regex.Matcher matcher = Pattern.compile(
                "(?is)\\b(?:BEFORE|AFTER)\\s+UPDATE\\s+(OF\\s+.*?)\\s+ON\\b").matcher(createSql);
        return matcher.find() ? normalizeHeaderFragment(matcher.group(1)) : "";
    }

    /**
     * 提取原始触发器的“时机 + 基础事件”，忽略 UPDATE OF 列清单。
     */
    public static String extractTriggerBasePolicy(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return "";
        }
        java.util.regex.Matcher matcher = Pattern.compile(
                "(?is)^\\s*CREATE\\s+(?:OR\\s+REPLACE\\s+)?TRIGGER\\s+.*?"
                        + "\\b(BEFORE|AFTER)\\s+(INSERT|UPDATE|DELETE)\\b").matcher(createSql);
        return matcher.find()
                ? (matcher.group(1) + " " + matcher.group(2)).toUpperCase(Locale.ROOT)
                : "";
    }

    private static String normalizeHeaderFragment(String fragment) {
        return StringUtil.isBlank(fragment) ? "" : fragment.replaceAll("\\s+", " ").trim();
    }

    /**
     * 生成已存在表保存时的触发器增量 DDL。
     * <p>
     * DuckDB 不支持触发器重命名或在线替换定义，变更统一先 DROP IF EXISTS 再 CREATE。
     *
     * @param schema    schema
     * @param tableName 当前表名
     * @param triggers  设计页触发器集合
     * @return SQL 列表
     */
    public static List<String> triggerDiffStatements(String schema, String tableName,
                                                     List<? extends DBTrigger> triggers) {
        List<String> statements = new ArrayList<>();
        if (CollectionUtil.isEmpty(triggers)) {
            return statements;
        }
        for (DBTrigger trigger : triggers) {
            if (trigger == null) {
                continue;
            }
            String currentTable = StringUtil.blankToDefault(trigger.getTableName(), tableName);
            String oldName = StringUtil.blankToDefault(trigger.originalName(), trigger.getName());
            if (trigger.isDeleted()) {
                appendDropTrigger(statements, schema, currentTable, oldName);
                continue;
            }
            boolean changed = trigger.isCreated() || trigger.isNameChanged() || trigger.isPolicyChanged()
                    || trigger.isDefinitionChanged() || trigger.isTableNameChanged();
            if (!changed) {
                continue;
            }
            if (!trigger.isCreated()) {
                appendDropTrigger(statements, schema, currentTable, oldName);
            }
            trigger.setSchema(schema);
            trigger.setTableName(currentTable);
            String ddl = triggerDefinition(trigger, schema, currentTable);
            if (StringUtil.isNotBlank(ddl)) {
                statements.add(stripSemicolon(ddl));
            }
        }
        return statements;
    }

    /**
     * 生成整表重建后恢复全部未删除触发器的 DDL。
     */
    public static List<String> triggerCreateStatements(String schema, String tableName,
                                                       List<? extends DBTrigger> triggers) {
        List<String> statements = new ArrayList<>();
        if (CollectionUtil.isEmpty(triggers)) {
            return statements;
        }
        for (DBTrigger trigger : triggers) {
            if (trigger == null || trigger.isDeleted()) {
                continue;
            }
            trigger.setSchema(schema);
            trigger.setTableName(tableName);
            String ddl = triggerDefinition(trigger, schema, tableName);
            if (StringUtil.isNotBlank(ddl)) {
                statements.add(stripSemicolon(ddl));
            }
        }
        return statements;
    }

    /**
     * 追加删除触发器语句。DuckDB 触发器名不能带 schema，表名可以带 schema。
     */
    public static void appendDropTrigger(List<String> statements, String schema, String tableName,
                                         String triggerName) {
        if (statements == null || StringUtil.isBlank(triggerName) || StringUtil.isBlank(tableName)) {
            return;
        }
        statements.add("DROP TRIGGER IF EXISTS " + quote(triggerName)
                + " ON " + qualified(schema, tableName));
    }

    /**
     * 规范化触发器策略为 DuckDB 支持的“时机 + 事件”。
     *
     * @param policy 原始策略
     * @return 大写策略
     */
    public static String normalizeTriggerPolicy(String policy) {
        String value = StringUtil.blankToDefault(policy, "").trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        if (!value.matches("(BEFORE|AFTER) (INSERT|UPDATE|DELETE)")) {
            throw new IllegalArgumentException("DuckDB trigger policy is unsupported: " + policy);
        }
        return value;
    }

    /**
     * 解析类型长度
     */
    public static Integer parseSize(String type) {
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
     * 取基础类型名（大写）
     */
    public static String baseType(DBColumn column) {
        String rawType = column == null || column.getType() == null ? "VARCHAR" : column.getType().trim();
        int index = rawType.indexOf('(');
        return (index > 0 ? rawType.substring(0, index) : rawType).trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 是否自增列
     */
    public static boolean isCounter(DBColumn column) {
        return column != null && column.isAutoIncrement();
    }

    /**
     * DuckDB 类型 SQL
     */
    public static String ddlType(DBColumn column) {
        String raw = column.getType() == null ? "" : column.getType().trim();
        if (raw.isEmpty()) {
            return "VARCHAR";
        }
        String base = baseType(column);
        int start = raw.indexOf('(');
        String params = start >= 0 ? raw.substring(start).trim() : "";
        return switch (base) {
            case "INTEGER", "INT", "INT4", "MEDIUMINT" -> "INTEGER";
            case "BIGINT", "INT8", "LONG" -> "BIGINT";
            case "SMALLINT", "INT2" -> "SMALLINT";
            case "TINYINT", "BYTE" -> "TINYINT";
            case "HUGEINT", "UTINYINT", "USMALLINT", "UINTEGER", "UBIGINT", "UHUGEINT" -> base;
            case "DOUBLE", "DOUBLE PRECISION", "FLOAT8" -> "DOUBLE";
            case "REAL", "FLOAT", "FLOAT4", "SINGLE" -> "FLOAT";
            case "DECIMAL", "NUMERIC", "NUMBER", "DEC" -> {
                Integer size = column.getSize();
                Integer digits = column.getDigits();
                if (size != null && size > 0) {
                    int scale = digits != null && digits > 0 ? Math.min(digits, size) : 0;
                    yield "DECIMAL(" + size + "," + scale + ")";
                }
                if (params.matches("\\(\\s*\\d+\\s*(,\\s*\\d+\\s*)?\\)")) {
                    yield "DECIMAL" + params.replace(" ", "");
                }
                yield "DECIMAL(18,3)";
            }
            case "VARCHAR", "TEXT", "STRING", "CLOB", "MEMO", "LONGVARCHAR", "NVARCHAR", "CHARACTER VARYING" -> {
                if (params.matches("\\(\\s*\\d+\\s*\\)")) {
                    yield "VARCHAR" + params.replace(" ", "");
                }
                yield "VARCHAR";
            }
            case "CHAR", "NCHAR", "CHARACTER", "BPCHAR" -> "VARCHAR";
            case "BOOLEAN", "BOOL", "YESNO", "BIT" -> "BOOLEAN";
            case "DATETIME", "TIMESTAMP", "TIMESTAMP WITHOUT TIME ZONE" -> {
                yield params.matches("\\(\\s*\\d+\\s*\\)") ? "TIMESTAMP" + params.replace(" ", "") : "TIMESTAMP";
            }
            case "TIMESTAMP WITH TIME ZONE", "TIMESTAMPTZ" -> "TIMESTAMPTZ";
            case "DATE" -> "DATE";
            case "TIME", "TIME WITHOUT TIME ZONE" -> "TIME";
            case "BINARY", "VARBINARY", "BLOB", "BYTEA", "RAW", "OLE", "IMAGE", "LONGVARBINARY", "LONGBLOB" -> "BLOB";
            case "UUID" -> "UUID";
            case "JSON" -> "JSON";
            case "INTERVAL" -> "INTERVAL";
            default -> raw;
        };
    }

    /**
     * 默认值字面量
     */
    public static String defaultLiteral(DBColumn column) {
        if (column == null) {
            return null;
        }
        return defaultValueSql(column.getDefaultValue());
    }

    /**
     * 默认值文本转 SQL 字面量
     */
    public static String defaultValueSql(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        String text = value.toString().trim();
        if (text.isEmpty() || text.equalsIgnoreCase("NULL")) {
            return null;
        }
        String upper = text.toUpperCase(Locale.ROOT);
        if (upper.equals("TRUE") || upper.equals("FALSE")
                || text.matches("[-+]?\\d+(\\.\\d+)?")
                || (text.startsWith("'") && text.endsWith("'") && text.length() >= 2)
                || text.matches("(?i)^[A-Z_][A-Z0-9_]*\\(.*\\)$")
                || text.matches("(?i)^(CURRENT_DATE|CURRENT_TIMESTAMP|CURRENT_TIME|NOW\\(\\))$")) {
            return text;
        }
        return literal(text);
    }

    /**
     * 自增列对应的序列名
     */
    public static String sequenceName(DBColumn column, String tableName) {
        if (column instanceof DuckdbColumn duckdbColumn && StringUtil.isNotBlank(duckdbColumn.getAutoIncrementSequenceName())) {
            return duckdbColumn.getAutoIncrementSequenceName();
        }
        String base = tableName + "_" + column.getName() + "_seq";
        String sanitized = base.replaceAll("[^A-Za-z0-9_]", "_");
        if (sanitized.isEmpty() || Character.isDigit(sanitized.charAt(0))) {
            sanitized = "s_" + sanitized;
        }
        return sanitized.length() > 60 ? sanitized.substring(0, 60) : sanitized;
    }

    /**
     * 字段定义
     */
    public static String columnDefinition(DBColumn column, boolean inlinePrimary) {
        return columnDefinition(column, inlinePrimary, null, null);
    }

    /**
     * 字段定义
     */
    public static String columnDefinition(DBColumn column) {
        return columnDefinition(column, false, null, null);
    }

    /**
     * 字段定义（带模式与表名，用于 nextval 指向 schema.seq）
     */
    public static String columnDefinition(DBColumn column, boolean inlinePrimary, String schema, String tableName) {
        StringBuilder sql = new StringBuilder(quote(column.getName())).append(' ').append(ddlType(column));
        if (column.isGenerated()) {
            sql.append(" GENERATED ALWAYS AS (").append(StringUtil.blankToDefault(column.getGeneratedExpression(), "").trim())
                    .append(") VIRTUAL");
            return sql.toString();
        }
        if (column.isAutoIncrement()) {
            if (StringUtil.isBlank(tableName)) {
                sql.append(" DEFAULT nextval('").append(sequenceName(column, "tbl")).append("')");
            } else {
                String scope = StringUtil.isBlank(schema) ? "" : schema + ".";
                sql.append(" DEFAULT nextval('").append(scope)
                        .append(sequenceName(column, tableName)).append("')");
            }
        } else {
            String defaultSql = defaultLiteral(column);
            if (StringUtil.isNotBlank(defaultSql)) {
                sql.append(" DEFAULT ").append(defaultSql);
            }
        }
        boolean primary = inlinePrimary || column.isPrimaryKey();
        if (primary) {
            if (!sql.toString().toUpperCase(Locale.ROOT).contains(" NOT NULL")) {
                sql.append(" NOT NULL");
            }
        } else if (!column.isNullable()) {
            sql.append(" NOT NULL");
        }
        return sql.toString();
    }

    /**
     * 检查约束定义
     */
    public static String checkDefinition(DBCheck check) {
        if (check == null || StringUtil.isBlank(check.getClause())) {
            return null;
        }
        return "CHECK (" + normalizeCheckExpression(check.getClause()) + ")";
    }

    /**
     * 外键约束定义
     */
    public static String foreignKeyDefinition(DBForeignKey foreignKey) {
        return foreignKeyDefinition(foreignKey, null, null);
    }

    /**
     * 外键约束定义
     */
    public static String foreignKeyDefinition(DBForeignKey foreignKey, String defaultSchema, String defaultTable) {
        if (foreignKey == null) {
            return null;
        }
        List<String> columns = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(foreignKey.getColumns())) {
            columns.addAll(foreignKey.getColumns());
        }
        List<String> refColumns = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(foreignKey.getReferencedColumns())) {
            refColumns.addAll(foreignKey.getReferencedColumns());
        }
        String refTable = foreignKey.getReferencedTable();
        if (columns.isEmpty() || refColumns.isEmpty() || StringUtil.isBlank(refTable)) {
            return null;
        }
        String refSchema = StringUtil.blankToDefault(foreignKey.getReferencedDatabase(), defaultSchema);
        // 注意：DuckDB 2.0 会忽略外键 CONSTRAINT 名称，且不支持在线重命名/删除外键约束；
        // 因此这里不输出 CONSTRAINT 名称，避免界面误以为自定义名称可以落库。
        StringBuilder sql = new StringBuilder("FOREIGN KEY (");
        sql.append(String.join(", ", columns.stream().map(DuckdbDdlUtil::quote).toList()));
        sql.append(") REFERENCES ").append(qualified(refSchema, refTable))
                .append(" (").append(String.join(", ", refColumns.stream().map(DuckdbDdlUtil::quote).toList())).append(")");
        if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())) {
            sql.append(" ON DELETE ").append(foreignKey.getDeletePolicy());
        }
        if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())) {
            sql.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
        }
        return sql.toString();
    }

    /**
     * 外键是否有效
     */
    public static boolean isValidForeignKey(DBForeignKey foreignKey) {
        return foreignKeyDefinition(foreignKey) != null;
    }

    /**
     * 有效列（忽略删除项）
     */
    public static List<DBColumn> effectiveColumns(List<? extends DBColumn> columns) {
        List<DBColumn> list = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null && !column.isDeleted()) {
                    list.add(column);
                }
            }
        }
        return list;
    }

    /**
     * 索引定义
     */
    public static String indexDefinition(DBIndex index, String defaultTableName) {
        return indexDefinition(index, null, defaultTableName);
    }

    /**
     * 索引定义（schema 限定）
     */
    public static String indexDefinition(DBIndex index, String schema, String defaultTableName) {
        return indexDefinition(index, schema, defaultTableName, true);
    }

    /**
     * 按设计页当前的名称、唯一性和索引列重新生成定义，不使用从数据库回读的旧 DDL。
     * <p>
     * 表设计页改名/改列后，对象上的 {@code definition} 往往仍是旧索引名和旧列；
     * 若继续优先使用它，保存时会按旧名重建，表现为“改名不生效”。
     */
    public static String structuredIndexDefinition(DBIndex index, String schema, String defaultTableName) {
        return indexDefinition(index, schema, defaultTableName, false);
    }

    private static String indexDefinition(DBIndex index, String schema, String defaultTableName,
                                          boolean useStoredDefinition) {
        if (index == null || index.isDeleted()) {
            return null;
        }
        if (useStoredDefinition) {
            String definition = index.getDefinition();
            if (StringUtil.isNotBlank(definition)) {
                return withIndexIfNotExists(stripSemicolon(definition)) + ";";
            }
        }
        if (index.isInvalid()) {
            return null;
        }
        String table = StringUtil.blankToDefault(index.getTableName(), defaultTableName);
        if (StringUtil.isBlank(table)) {
            return null;
        }
        StringBuilder sql = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            sql.append("UNIQUE ");
        }
        sql.append("INDEX IF NOT EXISTS ").append(quote(index.getName())).append(" ON ")
                .append(qualified(schema, table)).append(" (");
        List<String> parts = new ArrayList<>();
        if (index.getColumns() != null) {
            for (DBIndexColumn column : index.getColumns()) {
                if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                    parts.add(indexExpression(column.getColumnName()));
                }
            }
        }
        sql.append(String.join(", ", parts)).append(");");
        return sql.toString();
    }

    /**
     * 规范化索引表达式：普通列名补双引号，复杂表达式保持原样。
     * <p>
     * DuckDB {@code duckdb_indexes().expressions} 中的普通列可能已经带引号；直接再次拼接
     * 会把引号作为列名的一部分，因此先解开整体引号再统一包装。
     */
    public static String indexExpression(String expression) {
        if (StringUtil.isBlank(expression)) {
            return expression;
        }
        String value = expression.trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        if (value.matches("[A-Za-z_][A-Za-z0-9_$]*")) {
            return quote(value);
        }
        return expression.trim();
    }

    /**
     * 判断唯一索引是否应输出为表级 UNIQUE 约束。
     * <p>
     * DuckDB 外键引用列必须具有主键或 UNIQUE 约束；仅创建唯一索引不能保证自引用外键建立成功，
     * 因此带列定义的唯一索引统一内联为 UNIQUE 约束。
     */
    public static boolean isUniqueConstraintIndex(DBIndex index) {
        return index != null && !index.isDeleted() && !index.isInvalid() && index.isUnique()
                && StringUtil.isNotBlank(index.getName())
                && CollectionUtil.isNotEmpty(index.getColumns())
                && index.getColumns().stream().allMatch(column -> column != null
                        && isSimpleColumnExpression(column.getColumnName()));
    }

    private static boolean isSimpleColumnExpression(String expression) {
        if (StringUtil.isBlank(expression)) {
            return false;
        }
        String value = expression.trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        return value.matches("[A-Za-z_][A-Za-z0-9_$]*");
    }

    /**
     * 唯一索引对应的表级 UNIQUE 约束定义。
     */
    public static String uniqueConstraintDefinition(DBIndex index) {
        if (!isUniqueConstraintIndex(index)) {
            return null;
        }
        List<String> columns = new ArrayList<>();
        for (DBIndexColumn column : index.getColumns()) {
            if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                columns.add(indexExpression(column.getColumnName()));
            }
        }
        if (columns.isEmpty()) {
            return null;
        }
        return "UNIQUE (" + String.join(", ", columns) + ")";
    }

    /**
     * 对原始表级约束按规范化文本去重，并忽略空值。
     *
     * @param constraints 约束文本
     * @return 去重后的约束
     */
    public static List<String> distinctConstraints(Collection<String> constraints) {
        List<String> definitions = new ArrayList<>();
        if (constraints == null) {
            return definitions;
        }
        for (String constraint : constraints) {
            if (StringUtil.isNotBlank(constraint)) {
                String normalized = constraint.trim();
                if (!containsConstraint(definitions, normalized)) {
                    definitions.add(normalized);
                }
            }
        }
        return definitions;
    }

    /**
     * 汇总唯一索引为表级 UNIQUE 约束，并按列清单去重。
     *
     * @param indexes 索引列表
     * @return UNIQUE 约束定义列表
     */
    public static List<String> uniqueConstraintDefinitions(Collection<? extends DBIndex> indexes) {
        List<String> definitions = new ArrayList<>();
        if (indexes == null) {
            return definitions;
        }
        for (DBIndex index : indexes) {
            String definition = uniqueConstraintDefinition(index);
            if (StringUtil.isNotBlank(definition) && !containsConstraint(definitions, definition)) {
                definitions.add(definition);
            }
        }
        return definitions;
    }

    private static boolean containsConstraint(List<String> definitions, String definition) {
        String normalized = normalizeConstraintDefinition(definition);
        for (String existing : definitions) {
            if (normalizeConstraintDefinition(existing).equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeConstraintDefinition(String definition) {
        return definition == null ? "" : definition.replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }

    /**
     * 自增序列创建语句（列默认值通过 nextval 引用，与建表语句配套生成）
     */
    public static List<String> autoIncrementSequenceStatements(String schema, String tableName,
                                                               List<? extends DBColumn> columns) {
        List<String> statements = new ArrayList<>();
        List<DBColumn> effective = effectiveColumns(columns);
        for (DBColumn column : effective) {
            if (column == null || !column.isAutoIncrement() || column.isGenerated()) {
                continue;
            }
            String seqName = sequenceName(column, tableName);
            if (column instanceof DuckdbColumn duckdbColumn) {
                duckdbColumn.setAutoIncrementSequenceName(seqName);
            }
            String seqSql = "CREATE SEQUENCE IF NOT EXISTS " + qualified(schema, seqName);
            if (column instanceof DuckdbColumn duckdbColumn) {
                if (StringUtil.isNotBlank(duckdbColumn.getSequenceStart())) {
                    seqSql += " START " + duckdbColumn.getSequenceStart();
                }
                if (StringUtil.isNotBlank(duckdbColumn.getSequenceIncrement())) {
                    seqSql += " INCREMENT BY " + duckdbColumn.getSequenceIncrement();
                }
                if (StringUtil.isNotBlank(duckdbColumn.getSequenceMin())) {
                    seqSql += " MINVALUE " + duckdbColumn.getSequenceMin();
                }
                if (StringUtil.isNotBlank(duckdbColumn.getSequenceMax())) {
                    seqSql += " MAXVALUE " + duckdbColumn.getSequenceMax();
                }
                if (duckdbColumn.isSequenceCycle()) {
                    seqSql += " CYCLE";
                }
            }
            if (!statements.contains(seqSql)) {
                statements.add(seqSql);
            }
        }
        return statements;
    }

    /**
     * 表创建语句：序列、建表
     */
    public static List<String> tableCreateStatements(String schema, String tableName,
                                                     List<? extends DBColumn> columns,
                                                     List<? extends DBCheck> checks,
                                                     List<? extends DBForeignKey> foreignKeys) {
        return tableCreateStatements(schema, tableName, columns, checks, foreignKeys, null);
    }

    /**
     * 表创建语句：序列、建表（可附加表级约束，如从数据库回读的 UNIQUE 约束）
     */
    public static List<String> tableCreateStatements(String schema, String tableName,
                                                     List<? extends DBColumn> columns,
                                                     List<? extends DBCheck> checks,
                                                     List<? extends DBForeignKey> foreignKeys,
                                                     List<String> tableConstraints) {
        requireName(tableName);
        List<DBColumn> effective = effectiveColumns(columns);
        if (effective.isEmpty()) {
            throw new IllegalArgumentException("DuckDB table requires at least one column");
        }
        List<String> statements = new ArrayList<>(autoIncrementSequenceStatements(schema, tableName, effective));
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : effective) {
            if (StringUtil.isBlank(column.getName())) {
                throw new IllegalArgumentException("DuckDB column name is empty");
            }
            if (column.isGenerated() && StringUtil.isBlank(column.getGeneratedExpression())) {
                throw new IllegalArgumentException("DuckDB generated column expression is empty: " + column.getName());
            }
            definitions.add(columnDefinition(column, false, schema, tableName));
        }
        List<String> pkColumns = new ArrayList<>();
        for (DBColumn column : effective) {
            if (column.isPrimaryKey()) {
                pkColumns.add(column.getName());
            }
        }
        if (!pkColumns.isEmpty()) {
            definitions.add("PRIMARY KEY (" + String.join(", ", pkColumns.stream().map(DuckdbDdlUtil::quote).toList()) + ")");
        }
        if (checks != null) {
            for (DBCheck check : checks) {
                if (check != null && !check.isDeleted() && !check.isInvalid()) {
                    String def = checkDefinition(check);
                    if (def != null) {
                        definitions.add(def);
                    }
                }
            }
        }
        if (tableConstraints != null) {
            for (String constraint : tableConstraints) {
                if (StringUtil.isNotBlank(constraint)) {
                    String normalized = constraint.trim();
                    if (definitions.stream().noneMatch(existing ->
                            normalizeConstraintDefinition(existing).equals(normalizeConstraintDefinition(normalized)))) {
                        definitions.add(normalized);
                    }
                }
            }
        }
        if (foreignKeys != null) {
            for (DBForeignKey fk : foreignKeys) {
                if (fk != null && !fk.isDeleted() && !fk.isInvalid()) {
                    String def = foreignKeyDefinition(fk, schema, tableName);
                    if (def != null) {
                        definitions.add(def);
                    }
                }
            }
        }
        statements.add("CREATE TABLE " + qualified(schema, tableName) + " (\n  "
                + String.join(",\n  ", definitions) + "\n);");
        return statements;
    }

    /**
     * 备注语句（表注释与列注释）
     */
    public static List<String> commentStatements(String schema, String tableName, String tableComment,
                                                 List<? extends DBColumn> columns) {
        List<String> statements = new ArrayList<>();
        if (StringUtil.isNotBlank(tableComment)) {
            statements.add("COMMENT ON TABLE " + qualified(schema, tableName) + " IS " + literal(tableComment));
        }
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column == null || column.isDeleted() || column.isGenerated()) {
                    continue;
                }
                if (StringUtil.isNotBlank(column.getComment())) {
                    statements.add("COMMENT ON COLUMN " + qualified(schema, tableName) + "." + quote(column.getName())
                            + " IS " + literal(column.getComment()));
                }
            }
        }
        return statements;
    }

    /**
     * 是否需要整表重建（DuckDB 不支持 ALTER ADD/DROP CONSTRAINT，约束/主键/列类型变化需重建）
     */
    public static boolean rebuildRequired(DBTableAlertParam<?> param) {
        if (param == null) {
            return false;
        }
        List<DBColumn> columns = effectiveColumns(param.getColumns());
        for (DBColumn column : columns) {
            if (column.isCreated() && (column.isPrimaryKey() || column.isAutoIncrement())) {
                return true;
            }
            if (!column.isCreated() && (column.isColumnChanged()
                    || column.isGeneratedChanged() || column.isGeneratedExpressionChanged()
                    || column.isAutoIncrementChanged() || column.isPrimaryKeyChanged())) {
                if (column.isTypeChanged() || column.isSizeChanged() || column.isDigitsChanged()
                        || column.isNullableChanged() || column.isDefaultValueChanged()
                        || column.isGeneratedChanged() || column.isGeneratedExpressionChanged()
                        || column.isAutoIncrementChanged() || column.isPrimaryKeyChanged()) {
                    return true;
                }
            }
        }
        if (param.hasCheck()) {
            for (DBCheck check : param.getChecks()) {
                // DuckDB 的 CHECK 名称由引擎自动生成且不能 RENAME，名称变化不触发重建；
                // 只有新增、删除或约束表达式变化才需要重建表。
                if (check != null && (check.isDeleted() || check.isCreated() || check.isClauseChanged())) {
                    return true;
                }
            }
        }
        if (param.hasForeignKey()) {
            for (DBForeignKey fk : param.getForeignKeys()) {
                if (fk != null && (fk.isDeleted() || fk.isChanged() || fk.isCreated())) {
                    return true;
                }
            }
        }
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && (index.isDeleted() || index.isCreated() || index.isChanged()
                        || index.isNameChanged() || index.isUniqueChanged()
                        || index.isColumnsChanged() || index.isDefinitionChanged())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 重命名列引用替换
     */
    public static String replaceColumnReferences(String sql, Map<String, String> renamedColumns) {
        if (sql == null || renamedColumns == null || renamedColumns.isEmpty()) {
            return sql;
        }
        String result = sql;
        for (Map.Entry<String, String> entry : renamedColumns.entrySet()) {
            result = result.replaceAll("(?i)(?<![A-Za-z0-9_\"])(?:\"" + Pattern.quote(entry.getKey())
                    + "\"|" + Pattern.quote(entry.getKey()) + ")(?![A-Za-z0-9_\"])", entry.getValue());
        }
        return result;
    }

    /**
     * 列重命名映射
     */
    public static Map<String, String> renamedColumns(List<? extends DBColumn> columns) {
        Map<String, String> result = new LinkedHashMap<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column == null) {
                    continue;
                }
                String original = StringUtil.blankToDefault(column.originalName(), column.getName());
                if (StringUtil.isNotBlank(original) && !StringUtil.equals(original, column.getName())) {
                    result.put(original, column.getName());
                }
            }
        }
        return result;
    }
}