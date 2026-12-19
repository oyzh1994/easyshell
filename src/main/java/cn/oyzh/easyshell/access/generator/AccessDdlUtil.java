package cn.oyzh.easyshell.access.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.object.AccessCheck;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.table.DBTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Microsoft Access DDL 公共工具。
 * <p>
 * Access 单文件访问只认反引号标识符；类型系统为 Jet 类型集合（COUNTER/LONG/TEXT/MEMO/...）。
 * 本工具集中客户端与预览生成器共用的列定义、约束、索引与重建判定逻辑，避免两处漂移。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class AccessDdlUtil {

    /**
     * 构造 AccessDdlUtil 实例
     */
    private AccessDdlUtil() {
    }

    /**
     * 包装标识符
     *
     * @param name 名称
     * @return 包装后的名称
     */
    public static String quote(String name) {
        if (name == null) {
            return null;
        }
        return "`" + name.replace("`", "``") + "`";
    }

    /**
     * 校验对象名非空
     *
     * @param name 名称
     */
    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Access object name is empty");
        }
    }

    /**
     * 规整为不含分号的定义文本
     *
     * @param definition 定义
     * @return 结果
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
     *
     * @param type 类型
     * @return 长度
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
     * 取基础类型名
     *
     * @param column 字段
     * @return 基础类型名（大写）
     */
    public static String baseType(DBColumn column) {
        String rawType = column == null || column.getType() == null ? "" : column.getType().trim().toUpperCase(Locale.ROOT);
        int index = rawType.indexOf('(');
        return (index > 0 ? rawType.substring(0, index) : rawType).trim();
    }

    /**
     * 判断是否 COUNTER/自增
     *
     * @param column 字段
     * @return 结果
     */
    public static boolean isCounter(DBColumn column) {
        String type = baseType(column);
        return "COUNTER".equals(type) || "AUTOINCREMENT".equals(type)
                || "AUTO_INCREMENT".equals(type) || "IDENTITY".equals(type);
    }

    /**
     * 生成 Access 类型 SQL
     *
     * @param column 字段
     * @return 类型 SQL
     */
    public static String ddlType(DBColumn column) {
        String baseType = baseType(column);
        Integer size = column.getSize();
        if (size == null) {
            size = parseSize(column.getType());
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
     * 生成默认值字面量
     *
     * @param column 字段
     * @return 字面量
     */
    public static String defaultLiteral(DBColumn column) {
        if (column == null) {
            return null;
        }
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
     * 生成字段定义
     *
     * @param column        字段
     * @param inlinePrimary 是否行内输出主键
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column, boolean inlinePrimary) {
        requireName(column.getName());
        StringBuilder builder = new StringBuilder(quote(column.getName())).append(' ');
        boolean counter = isCounter(column) || column.isAutoIncrement();
        if (counter && inlinePrimary && column.isPrimaryKey()) {
            builder.append("COUNTER PRIMARY KEY");
        } else if (counter) {
            builder.append("COUNTER");
            if (inlinePrimary && column.isPrimaryKey()) {
                builder.append(" PRIMARY KEY");
            }
        } else {
            builder.append(ddlType(column));
            if (inlinePrimary && column.isPrimaryKey()) {
                builder.append(" PRIMARY KEY");
            } else if (!column.isNullable()) {
                builder.append(" NOT NULL");
            }
        }
        String defaultValue = defaultLiteral(column);
        if (defaultValue != null) {
            builder.append(" DEFAULT ").append(defaultValue);
        }
        return builder.toString();
    }

    /**
     * 生成字段定义（默认输出主键）
     *
     * @param column 字段
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column) {
        return columnDefinition(column, true);
    }

    /**
     * 生成检查约束定义
     *
     * @param check 检查约束
     * @return 约束 SQL
     */
    public static String checkDefinition(DBCheck check) {
        if (check == null || check.isDeleted() || StringUtil.isBlank(check.getClause())) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        if (StringUtil.isNotBlank(check.getName())) {
            builder.append("CONSTRAINT ").append(quote(check.getName())).append(' ');
        }
        builder.append("CHECK (").append(check.getClause().trim()).append(')');
        return builder.toString();
    }

    /**
     * 生成外键定义
     *
     * @param foreignKey 外键
     * @return 外键 SQL
     */
    public static String foreignKeyDefinition(DBForeignKey foreignKey) {
        if (!isValidForeignKey(foreignKey)) {
            return null;
        }
        List<String> columns = foreignKey.getColumns();
        StringBuilder builder = new StringBuilder();
        if (StringUtil.isNotBlank(foreignKey.getName())) {
            builder.append("CONSTRAINT ").append(quote(foreignKey.getName())).append(' ');
        }
        builder.append("FOREIGN KEY (")
                .append(columns.stream().map(AccessDdlUtil::quote).collect(Collectors.joining(", ")))
                .append(") REFERENCES ").append(quote(foreignKey.getReferencedTable()));
        List<String> referencedColumns = foreignKey.getReferencedColumns();
        if (CollectionUtil.isNotEmpty(referencedColumns)) {
            builder.append(" (").append(referencedColumns.stream().map(AccessDdlUtil::quote)
                    .collect(Collectors.joining(", "))).append(')');
        }
        appendPolicy(builder, "ON DELETE", foreignKey.getDeletePolicy());
        appendPolicy(builder, "ON UPDATE", foreignKey.getUpdatePolicy());
        return builder.toString();
    }

    /**
     * 外键是否有效
     *
     * @param foreignKey 外键
     * @return 结果
     */
    public static boolean isValidForeignKey(DBForeignKey foreignKey) {
        return foreignKey != null
                && !foreignKey.isDeleted()
                && StringUtil.isNotBlank(foreignKey.getName())
                && CollectionUtil.isNotEmpty(foreignKey.getColumns())
                && CollectionUtil.isNotEmpty(foreignKey.getReferencedColumns())
                && StringUtil.isNotBlank(foreignKey.getReferencedTable());
    }

    /**
     * 追加外键动作策略
     *
     * @param builder SQL 构建器
     * @param prefix  前缀
     * @param policy  策略
     */
    private static void appendPolicy(StringBuilder builder, String prefix, String policy) {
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
     * @param index           索引
     * @param defaultTableName 默认表名
     * @return 索引 SQL，无效时返回 null
     */
    public static String indexDefinition(DBIndex index, String defaultTableName) {
        if (index == null || index.isDeleted() || StringUtil.isBlank(index.getName())) {
            return null;
        }
        String tableName = StringUtil.isNotBlank(index.getTableName())
                ? index.getTableName() : defaultTableName;
        List<DBIndexColumn> columns = index.getColumns();
        if (StringUtil.isBlank(tableName) || CollectionUtil.isEmpty(columns)) {
            String definition = StringUtil.blankToDefault(index.getDefinition(), index.getCreateDefinition());
            return StringUtil.isNotBlank(definition) ? stripSemicolon(definition) : null;
        }
        StringBuilder builder = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            builder.append("UNIQUE ");
        }
        builder.append("INDEX ").append(quote(index.getName()))
                .append(" ON ").append(quote(tableName)).append(" (")
                .append(columns.stream()
                        .map(DBIndexColumn::getColumnName)
                        .map(name -> name != null && name.matches("[A-Za-z_][A-Za-z0-9_$]*") ? quote(name) : name)
                        .collect(Collectors.joining(", ")))
                .append(')');
        if (StringUtil.isNotBlank(index.getWhere())) {
            builder.append(" WHERE ").append(index.getWhere());
        }
        return builder.toString();
    }

    /**
     * 过滤有效字段（排除已删除）
     *
     * @param columns 字段集合
     * @return 有效字段
     */
    public static List<DBColumn> effectiveColumns(List<? extends DBColumn> columns) {
        List<DBColumn> effective = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null && !column.isDeleted()) {
                    effective.add(column);
                }
            }
        }
        return effective;
    }

    /**
     * 是否需要整表重建完成修改
     * <p>
     * 纯新增普通列可直接 {@code ALTER TABLE ADD COLUMN}；只要涉及删列、改列（名称/类型/可空/默认值）、
     * 主键或自增变化、索引/检查/外键增删改、表重命名，就通过临时表重建实现。
     *
     * @param param 修改表参数
     * @return 需要重建返回 true
     */
    public static boolean rebuildRequired(DBTableAlertParam<?> param) {
        if (param == null) {
            return false;
        }
        DBTable table = param.getTable();
        if (table != null) {
            String newName = StringUtil.blankToDefault(param.tableName(), table.getName());
            String originalName = StringUtil.blankToDefault(table.originalName(), newName);
            if (StringUtil.isNotBlank(newName) && StringUtil.isNotBlank(originalName)
                    && !StringUtil.equalsIgnoreCase(newName, originalName)) {
                return true;
            }
        }
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column == null) {
                    continue;
                }
                if (column.isDeleted() && !column.isCreated()) {
                    return true;
                }
                if (!column.isCreated() && column.isColumnChanged()) {
                    return true;
                }
                if (column.isCreated() && (column.isPrimaryKey() || column.isAutoIncrement() || isCounter(column))) {
                    return true;
                }
                if (column.isCreated() && StringUtil.isBlank(column.originalName())
                        && StringUtil.isNotBlank(column.getName())) {
                    // 普通新增列不触发重建
                    continue;
                }
            }
        }
        if (param.hasIndex() && param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && (index.isCreated() || index.isDeleted() || index.isChanged())) {
                    return true;
                }
            }
        }
        if (param.hasCheck() && param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && (check.isCreated() || check.isDeleted() || check.isChanged())) {
                    return true;
                }
            }
        }
        if (param.hasForeignKey() && param.getForeignKeys() != null) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey != null && (foreignKey.isCreated() || foreignKey.isDeleted() || foreignKey.isChanged())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 生成表级约束定义集合
     *
     * @param checks      检查约束集合
     * @param foreignKeys 外键集合
     * @return 约束定义列表
     */
    public static List<String> tableConstraints(List<? extends DBCheck> checks,
                                                List<? extends DBForeignKey> foreignKeys) {
        List<String> definitions = new ArrayList<>();
        if (checks != null) {
            for (DBCheck check : checks) {
                String definition = checkDefinition(check);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        if (foreignKeys != null) {
            for (DBForeignKey foreignKey : foreignKeys) {
                String definition = foreignKeyDefinition(foreignKey);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        return definitions;
    }
}
