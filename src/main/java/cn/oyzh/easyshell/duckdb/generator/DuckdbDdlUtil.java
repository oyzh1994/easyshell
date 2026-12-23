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

import java.util.ArrayList;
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
        return "CHECK (" + stripSemicolon(check.getClause()) + ")";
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
        if (index == null || index.isDeleted()) {
            return null;
        }
        String definition = index.getDefinition();
        if (StringUtil.isNotBlank(definition)) {
            return stripSemicolon(definition) + ";";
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
        sql.append("INDEX ").append(quote(index.getName())).append(" ON ")
                .append(qualified(schema, table)).append(" (");
        List<String> parts = new ArrayList<>();
        if (index.getColumns() != null) {
            for (DBIndexColumn column : index.getColumns()) {
                if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                    parts.add(column.getColumnName());
                }
            }
        }
        sql.append(String.join(", ", parts)).append(");");
        return sql.toString();
    }

    /**
     * 唯一约束索引（DuckDB 通过唯一索引表达，不在建表时内联）
     */
    public static boolean isUniqueConstraintIndex(DBIndex index) {
        return false;
    }

    /**
     * 唯一约束定义
     */
    public static String uniqueConstraintDefinition(DBIndex index) {
        return indexDefinition(index, index == null ? null : index.getTableName());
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
            if (!column.isCreated() && column.isColumnChanged()) {
                if (column.isTypeChanged() || column.isSizeChanged() || column.isDigitsChanged()
                        || column.isNullableChanged() || column.isDefaultValueChanged()
                        || column.isGenerated()) {
                    return true;
                }
            }
        }
        if (param.hasCheck()) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && !check.isDeleted() && (check.isCreated() || check.isChanged())) {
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