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
            builder.append("CONSTRAINT ").append(quote(normalizeConstraintName(foreignKey.getName()))).append(' ');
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
        // Access/Jet 关系只持久化级联标记（CASCADE）；RESTRICT/SET NULL/SET DEFAULT
        // UCanAccess 镜像虽可接受，但写回 Access 文件后重连都会退化为 NO ACTION，
        // 因此这里只输出 CASCADE，其余动作按 NO ACTION（不输出子句）处理，避免回显不一致。
        if ("CASCADE".equals(value)) {
            builder.append(' ').append(prefix).append(" CASCADE");
        }
    }

    /**
     * 剥离名称开头重复出现的表名前缀（忽略大小写）。
     * <p>
     * 历史版本整表重建时会反复给索引/约束名追加 {@code 表名_} 前缀，
     * 多次保存后名称超出 Access 标识符 64 字符上限并导致重建失败。
     *
     * @param tableName 表名
     * @param name      名称
     * @return 去除重复表前缀后的名称
     */
    public static String stripTablePrefix(String tableName, String name) {
        String value = StringUtil.blankToDefault(name, "");
        if (StringUtil.isBlank(tableName)) {
            return value;
        }
        String prefix = tableName + "_";
        while (value.length() > prefix.length()
                && value.regionMatches(true, 0, prefix, 0, prefix.length())) {
            value = value.substring(prefix.length());
        }
        return value;
    }

    /**
     * 规整索引名：剥离重复表名前缀并限制在 Access 标识符长度上限内。
     *
     * @param tableName 索引所属表名
     * @param name      索引名
     * @return 规整后的索引名
     */
    public static String normalizeIndexName(String tableName, String name) {
        String original = StringUtil.blankToDefault(name, "");
        String value = original;
        int prefixCount = 0;
        if (StringUtil.isNotBlank(tableName)) {
            String prefix = tableName + "_";
            while (value.length() > prefix.length()
                    && value.regionMatches(true, 0, prefix, 0, prefix.length())) {
                value = value.substring(prefix.length());
                prefixCount++;
            }
        }
        // 仅清除历史版本反复叠加的重复表前缀（2 次及以上）；单次前缀可能是克隆表等场景刻意生成的全局唯一名
        if (prefixCount < 2) {
            value = original;
        }
        // Access/Jet 与 UCanAccess 标识符上限 64 字符，留出余量截断到 60
        if (value.length() > 60) {
            value = value.substring(0, 60);
        }
        return value.isEmpty() ? original : value;
    }

    /**
     * 规整约束名：剥离历史重建残留的临时标记并限制在 Access 标识符长度上限内。
     * <p>
     * 历史版本整表重建会把 {@code __easyshell_new_<hex>} 临时标记写进外键/唯一约束名，
     * 多次叠加后超过 64 字符，UCanAccess 建表时会报
     * {@code index name is longer than max length of 64}。这里只剥离该历史标记，
     * 保留当前重建使用的 {@code __es_<token>_<seq>_} 短前缀（避免破坏重建期重名防护）。
     *
     * @param name 约束名
     * @return 规整后的约束名
     */
    public static String normalizeConstraintName(String name) {
        String original = StringUtil.blankToDefault(name, "");
        String value = original.replaceAll("(?i)_*z?__easyshell_new_[0-9a-f]+", "");
        if (value.isEmpty()) {
            value = original;
        }
        if (value.length() > 60) {
            String hash = Integer.toHexString(original.toLowerCase(Locale.ROOT).hashCode());
            int keep = Math.max(1, 60 - 1 - hash.length());
            String trimmed = value.substring(0, Math.min(keep, value.length()));
            value = trimmed + "_" + hash;
            if (value.length() > 60) {
                value = value.substring(0, 60);
            }
        }
        return value;
    }

    /**
     * 判断唯一索引是否可输出为表级 UNIQUE 约束。
     * <p>
     * UCanAccess（HSQLDB 后端）要求外键引用列必须是主键或 UNIQUE 约束；
     * 仅用 {@code CREATE UNIQUE INDEX} 建出的普通唯一索引不能作为外键引用目标。
     * Access 本身把唯一约束与唯一索引统一为唯一索引，因此带列定义的唯一索引统一输出为
     * 表级 UNIQUE 约束，使其在 Access 文件与驱动镜像中都可被外键引用。
     *
     * @param index 索引
     * @return 可输出为 UNIQUE 约束返回 true
     */
    public static boolean isUniqueConstraintIndex(DBIndex index) {
        return index != null && !index.isDeleted() && index.isUnique()
                && StringUtil.isNotBlank(index.getName())
                && CollectionUtil.isNotEmpty(index.getColumns());
    }

    /**
     * 生成唯一索引对应的表级 UNIQUE 约束定义
     *
     * @param index 索引
     * @return 约束 SQL，无效时返回 null
     */
    public static String uniqueConstraintDefinition(DBIndex index) {
        if (!isUniqueConstraintIndex(index)) {
            return null;
        }
        List<DBIndexColumn> columns = index.getColumns();
        return "CONSTRAINT " + quote(normalizeConstraintName(
                normalizeIndexName(index.getTableName(), index.getName()))) + " UNIQUE ("
                + columns.stream()
                .map(DBIndexColumn::getColumnName)
                .map(name -> name != null && name.matches("[A-Za-z_][A-Za-z0-9_$]*") ? quote(name) : name)
                .collect(Collectors.joining(", "))
                + ")";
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
        builder.append("INDEX ").append(quote(normalizeIndexName(tableName, index.getName())))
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
