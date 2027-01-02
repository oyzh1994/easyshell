package cn.oyzh.easyshell.trino.generator;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Trino DDL 工具。
 * <p>
 * 覆盖 Trino 专用建表/改表/视图语法：标准双引号标识符、catalog.schema.table 三段限定名、
 * 列注释与表注释（COMMENT）、ALTER TABLE ADD/DROP/RENAME COLUMN、ALTER COLUMN SET DATA TYPE、
 * RENAME TO；视图通过 {@code CREATE [OR REPLACE] VIEW ... AS} 创建与重建。
 * Trino 435 语法不支持列 DEFAULT 约束，生成器不输出 DEFAULT。
 * Trino 的 catalog 由服务端配置文件定义，SQL 层不支持 CREATE/DROP CATALOG。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class TrinoDdlUtil {

    private TrinoDdlUtil() {
    }

    /**
     * 包装标识符（双引号）
     *
     * @param name 名称
     * @return 包装后的名称
     */
    public static String quote(String name) {
        return ShellTrinoHelper.quote(name);
    }

    /**
     * 包装限定名（catalog.schema.name）
     *
     * @param catalog catalog
     * @param schema  模式
     * @param name    对象名
     * @return 限定名
     */
    public static String qualify(String catalog, String schema, String name) {
        return ShellTrinoHelper.qualify(catalog, schema, name);
    }

    /**
     * 包装限定名（database.name）
     *
     * @param database 数据库/catalog
     * @param name     对象名
     * @return 限定名
     */
    public static String qualify(String database, String name) {
        return ShellTrinoHelper.qualify(database, name);
    }

    /**
     * 字符串字面量
     *
     * @param value 字符串
     * @return 字面量
     */
    public static String literal(String value) {
        return ShellTrinoHelper.stringLiteral(value);
    }

    /**
     * 校验名称非空
     *
     * @param name 名称
     */
    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Trino object name is empty");
        }
    }

    /**
     * 去除定义尾部分号
     *
     * @param definition 定义
     * @return 处理后的定义
     */
    public static String stripSemicolon(String definition) {
        if (definition == null) {
            return null;
        }
        String value = definition.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }

    /**
     * 字段 DDL 类型
     *
     * @param column 字段
     * @return 类型名
     */
    public static String ddlType(DBColumn column) {
        return ShellTrinoColumnUtil.toDdlType(column);
    }

    /**
     * 字段定义
     *
     * @param column         字段
     * @param requireType    是否强制类型
     * @return 列定义
     */
    public static String columnDefinition(DBColumn column, boolean requireType) {
        if (column == null) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        builder.append(quote(column.getName())).append(' ').append(ddlType(column));
        if (StringUtil.isNotBlank(column.getComment())) {
            builder.append(" COMMENT ").append(literal(column.getComment()));
        }
        return builder.toString();
    }

    /**
     * 有效字段列表（过滤未选中的设计态列，保持顺序）
     *
     * @param columns 字段列表
     * @return 有效字段列表
     */
    public static List<DBColumn> effectiveColumns(Collection<? extends DBColumn> columns) {
        List<DBColumn> list = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null && StringUtil.isNotBlank(column.getName()) && !column.isDeleted()) {
                    list.add(column);
                }
            }
        }
        return list;
    }

    /**
     * 生成建表 SQL
     *
     * @param catalog  catalog
     * @param schema   模式
     * @param name     表名
     * @param table    表对象
     * @param columns  字段列表
     * @return 建表 SQL
     */
    public static String createTableSql(String catalog, String schema, String name,
                                        TrinoTable table, Collection<? extends DBColumn> columns) {
        requireName(name);
        List<DBColumn> columnList = effectiveColumns(columns);
        if (columnList.isEmpty()) {
            throw new IllegalArgumentException("Trino table requires at least one column");
        }
        StringBuilder builder = new StringBuilder("CREATE TABLE ");
        builder.append(qualify(catalog, schema, name)).append(" (");
        for (int i = 0; i < columnList.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(columnDefinition(columnList.get(i), true));
        }
        builder.append(')');
        if (table != null && StringUtil.isNotBlank(table.getComment())) {
            builder.append(" COMMENT ").append(literal(table.getComment()));
        }
        builder.append(';');
        return builder.toString();
    }

    /**
     * 生成建视图 SQL
     *
     * @param catalog    catalog
     * @param schema     模式
     * @param name       视图名
     * @param definition 查询定义
     * @return 建视图 SQL
     */
    public static String createViewSql(String catalog, String schema, String name, String definition) {
        requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Trino view definition is empty");
        }
        return "CREATE VIEW " + qualify(catalog, schema, name)
                + " AS " + stripSemicolon(definition) + ";";
    }

    /**
     * 生成建视图 SQL（包含字段别名）
     *
     * @param catalog    catalog
     * @param schema     模式
     * @param name       视图名
     * @param columns    字段列表
     * @param definition 查询定义
     * @return 建视图 SQL
     */
    public static String createViewSql(String catalog, String schema, String name,
                                       Collection<? extends DBColumn> columns, String definition) {
        requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Trino view definition is empty");
        }
        StringBuilder builder = new StringBuilder("CREATE VIEW ").append(qualify(catalog, schema, name));
        List<DBColumn> columnList = effectiveColumns(columns);
        if (!columnList.isEmpty()) {
            builder.append(" (");
            for (int i = 0; i < columnList.size(); i++) {
                if (i > 0) {
                    builder.append(", ");
                }
                builder.append(quote(columnList.get(i).getName()));
            }
            builder.append(')');
        }
        return builder.append(" AS ").append(stripSemicolon(definition)).append(';').toString();
    }

    /**
     * 生成替换视图 SQL（Trino 通过 CREATE OR REPLACE VIEW 重建视图）
     *
     * @param catalog    catalog
     * @param schema     模式
     * @param name       视图名
     * @param definition 查询定义
     * @return 替换视图 SQL
     */
    public static String replaceViewSql(String catalog, String schema, String name, String definition) {
        requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Trino view definition is empty");
        }
        return "CREATE OR REPLACE VIEW " + qualify(catalog, schema, name)
                + " AS " + stripSemicolon(definition) + ";";
    }

    /**
     * 生成替换视图 SQL（包含字段别名）
     *
     * @param catalog    catalog
     * @param schema     模式
     * @param name       视图名
     * @param columns    字段列表
     * @param definition 查询定义
     * @return 替换视图 SQL
     */
    public static String replaceViewSql(String catalog, String schema, String name,
                                        Collection<? extends DBColumn> columns, String definition) {
        requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Trino view definition is empty");
        }
        StringBuilder builder = new StringBuilder("CREATE OR REPLACE VIEW ").append(qualify(catalog, schema, name));
        List<DBColumn> columnList = effectiveColumns(columns);
        if (!columnList.isEmpty()) {
            builder.append(" (");
            for (int i = 0; i < columnList.size(); i++) {
                if (i > 0) {
                    builder.append(", ");
                }
                builder.append(quote(columnList.get(i).getName()));
            }
            builder.append(')');
        }
        return builder.append(" AS ").append(stripSemicolon(definition)).append(';').toString();
    }

    /**
     * 生成改表语句列表。
     * <p>
     * Trino 通过 ALTER TABLE ... RENAME TO / ADD COLUMN / DROP COLUMN / RENAME COLUMN /
     * ALTER COLUMN ... SET DATA TYPE 修改表结构，通过 COMMENT ON 修改表/列注释。
     * Connector 是否支持某一项由服务端实现决定（例如 memory connector 不支持列结构变更）。
     *
     * @param catalog         catalog
     * @param schema          模式
     * @param originalName    原表名
     * @param newName         新表名
     * @param originalTable   原表
     * @param newTable        新表
     * @param originalColumns 原字段
     * @param newColumns      新字段
     * @return 改表 SQL 列表
     */
    public static List<String> alterTableStatements(String catalog, String schema, String originalName, String newName,
                                                    TrinoTable originalTable, TrinoTable newTable,
                                                    Collection<? extends DBColumn> originalColumns,
                                                    Collection<? extends DBColumn> newColumns) {
        List<String> statements = new ArrayList<>();
        String targetName = StringUtil.isBlank(newName) ? originalName : newName;
        String oldQualified = qualify(catalog, schema, originalName);
        String newQualified = qualify(catalog, schema, targetName);
        if (StringUtil.isNotBlank(newName) && !newName.equals(originalName)) {
            statements.add("ALTER TABLE " + oldQualified + " RENAME TO " + newQualified + ";");
        }
        Map<String, DBColumn> oldMap = new LinkedHashMap<>();
        if (originalColumns != null) {
            for (DBColumn column : originalColumns) {
                if (column != null && StringUtil.isNotBlank(column.getName())) {
                    oldMap.put(column.getName().toLowerCase(), column);
                }
            }
        }
        // 以原始名称作为匹配键：已存在字段改名时仍能与原字段配对，从而生成 RENAME COLUMN 而不是 DROP + ADD
        Map<String, DBColumn> newMap = new LinkedHashMap<>();
        Map<String, DBColumn> newByCurrentName = new LinkedHashMap<>();
        for (DBColumn column : effectiveColumns(newColumns)) {
            String key = column.isCreated() || StringUtil.isBlank(column.originalName())
                    ? column.getName() : column.originalName();
            newMap.put(key.toLowerCase(), column);
            newByCurrentName.put(column.getName().toLowerCase(), column);
        }
        // 删除列
        for (Map.Entry<String, DBColumn> entry : oldMap.entrySet()) {
            if (!newMap.containsKey(entry.getKey())) {
                statements.add("ALTER TABLE " + newQualified + " DROP COLUMN " + quote(entry.getValue().getName()) + ";");
            }
        }
        // 新增列
        for (Map.Entry<String, DBColumn> entry : newMap.entrySet()) {
            DBColumn column = entry.getValue();
            if (!oldMap.containsKey(entry.getKey())) {
                StringBuilder sql = new StringBuilder("ALTER TABLE ").append(newQualified)
                        .append(" ADD COLUMN ").append(columnDefinition(column, true));
                statements.add(sql.append(';').toString());
            } else {
                DBColumn oldColumn = oldMap.get(entry.getKey());
                String oldType = normalizeCompareType(ddlType(oldColumn));
                String newType = normalizeCompareType(ddlType(column));
                if (!oldType.equals(newType)) {
                    statements.add("ALTER TABLE " + newQualified + " ALTER COLUMN " + quote(oldColumn.getName())
                            + " SET DATA TYPE " + ddlType(column) + ";");
                }
                if (!StringUtil.equals(oldColumn.getName(), column.getName())) {
                    statements.add("ALTER TABLE " + newQualified + " RENAME COLUMN " + quote(oldColumn.getName())
                            + " TO " + quote(column.getName()) + ";");
                }
                if (!StringUtil.equals(StringUtil.blankToDefault(oldColumn.getComment(), ""),
                        StringUtil.blankToDefault(column.getComment(), ""))) {
                    statements.add(commentColumnSql(newQualified, column.getName(), column.getComment()));
                }
            }
        }
        String oldComment = originalTable == null ? null : originalTable.getComment();
        String newComment = newTable == null ? null : newTable.getComment();
        if (!StringUtil.equals(StringUtil.blankToDefault(oldComment, ""), StringUtil.blankToDefault(newComment, ""))) {
            statements.add("COMMENT ON TABLE " + newQualified + " IS " + literal(StringUtil.blankToDefault(newComment, "")) + ";");
        }
        return statements;
    }

    /**
     * 生成列注释语句
     *
     * @param qualifiedTable 完整表名
     * @param columnName     列名
     * @param comment        注释
     * @return SQL
     */
    public static String commentColumnSql(String qualifiedTable, String columnName, String comment) {
        return "COMMENT ON COLUMN " + qualifiedTable + "." + quote(columnName) + " IS "
                + literal(StringUtil.blankToDefault(comment, "")) + ";";
    }

    /**
     * 规范化类型用于比较
     *
     * @param type 类型
     * @return 规范化类型
     */
    /**
     * 从字段对象的原始快照重建字段列表（用于改表前后对比）。
     * <p>
     * 新建字段不存在原始快照，不进入结果；已删除字段也跳过。
     *
     * @param columns 当前字段集合
     * @return 原始字段列表
     */
    public static List<TrinoColumn> snapshotColumns(Collection<? extends DBColumn> columns) {
        List<TrinoColumn> list = new ArrayList<>();
        if (columns == null) {
            return list;
        }
        for (DBColumn column : columns) {
            if (column == null || column.isDeleted() || column.isCreated()) {
                continue;
            }
            String originalType = column.originalType();
            if (StringUtil.isBlank(originalType)) {
                originalType = column.getType();
            }
            TrinoColumn snapshot = new TrinoColumn(StringUtil.blankToDefault(column.originalName(), column.getName()));
            snapshot.setType(originalType);
            Integer size = column.originalSize() != null ? column.originalSize() : column.getSize();
            if (size != null) {
                snapshot.setSize(size);
            }
            Integer digits = column.originalDigits() != null ? column.originalDigits() : column.getDigits();
            if (digits != null) {
                snapshot.setDigits(digits);
            }
            String fullType = column.originalData().get("fullType") instanceof String value ? value : null;
            if (StringUtil.isNotBlank(fullType)) {
                snapshot.setFullType(fullType);
            }
            snapshot.setComment(column.originalComment());
            list.add(snapshot);
        }
        return list;
    }

    private static String normalizeCompareType(String type) {
        if (type == null) {
            return "";
        }
        return type.trim().toLowerCase().replaceAll("\\s+", " ").replace(", ", ",");
    }

    /**
     * 规范化 SHOW CREATE TABLE 输出（补齐分号）
     *
     * @param showCreate SHOW CREATE TABLE 输出
     * @return 规范化 SQL
     */
    public static String normalizeShowCreateTable(String showCreate) {
        String sql = stripSemicolon(showCreate);
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        // Trino SHOW CREATE TABLE 的输出本身可直接执行，这里仅确保结尾有分号
        return sql + ";";
    }

    /**
     * 规范化 SHOW CREATE 结果列表
     *
     * @param sqlList SQL 列表
     * @return 规范化 SQL 列表
     */
    public static List<String> normalizeShowCreateStatements(List<String> sqlList) {
        List<String> result = new ArrayList<>();
        if (sqlList != null) {
            for (String sql : sqlList) {
                if (StringUtil.isNotBlank(sql)) {
                    result.add(normalizeShowCreateTable(sql));
                }
            }
        }
        return result;
    }

    /**
     * 解析 SHOW CREATE VIEW 输出中的查询定义。
     * <p>
     * Trino 返回形如 {@code CREATE VIEW memory.default.v SECURITY DEFINER AS\nSELECT ...}，
     * 提取 {@code AS} 之后的 SELECT 语句。
     *
     * @param showCreate SHOW CREATE VIEW 输出
     * @return 查询定义，无法解析返回 null
     */
    public static String extractViewQuery(String showCreate) {
        if (StringUtil.isBlank(showCreate)) {
            return null;
        }
        String sql = stripSemicolon(showCreate);
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?is)\\bAS\\s+(SELECT\\b.*)$")
                .matcher(sql);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    /**
     * 转换列类型文本
     *
     * @param column 字段
     * @return 类型文本
     */
    public static String columnType(TrinoColumn column) {
        return ShellTrinoColumnUtil.toDdlType(column);
    }

    /**
     * 将 SHOW CREATE TABLE 返回语句的表名改写为带双引号的三段限定名，便于脚本跨作用域重放。
     *
     * @param ddl     SHOW CREATE TABLE 语句
     * @param catalog catalog
     * @param schema  schema
     * @param table   表名
     * @return 改写后的 DDL
     */
    public static String qualifyShowCreateTable(String ddl, String catalog, String schema, String table) {
        if (StringUtil.isBlank(ddl)) {
            return ddl;
        }
        String upper = ddl.toUpperCase(Locale.ROOT);
        int createIndex = upper.indexOf("CREATE");
        if (createIndex < 0) {
            return ddl;
        }
        int pos = createIndex + "CREATE".length();
        while (pos < ddl.length() && Character.isWhitespace(ddl.charAt(pos))) {
            pos++;
        }
        if (upper.startsWith("TABLE", pos)) {
            pos += "TABLE".length();
        } else {
            return ddl;
        }
        int nameStart = pos;
        while (nameStart < ddl.length() && Character.isWhitespace(ddl.charAt(nameStart))) {
            nameStart++;
        }
        // SHOW CREATE TABLE 可能返回 IF NOT EXISTS
        if (upper.startsWith("IF NOT EXISTS", nameStart)) {
            nameStart += "IF NOT EXISTS".length();
            while (nameStart < ddl.length() && Character.isWhitespace(ddl.charAt(nameStart))) {
                nameStart++;
            }
        }
        int nameEnd = nameStart;
        char quote = 0;
        while (nameEnd < ddl.length()) {
            char ch = ddl.charAt(nameEnd);
            if (quote != 0) {
                if (ch == quote) {
                    if (nameEnd + 1 < ddl.length() && ddl.charAt(nameEnd + 1) == quote) {
                        nameEnd += 2;
                        continue;
                    }
                    quote = 0;
                }
            } else if (ch == '"') {
                quote = ch;
            } else if (Character.isWhitespace(ch) || ch == '(') {
                break;
            }
            nameEnd++;
        }
        if (nameEnd <= nameStart) {
            return ddl;
        }
        String qualified = ShellTrinoHelper.qualify(catalog, schema, table);
        return ddl.substring(0, nameStart) + qualified + ddl.substring(nameEnd);
    }
}
