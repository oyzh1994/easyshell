package cn.oyzh.easyshell.data.duckdb;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.duckdb.object.DuckdbCheck;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecord;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecordPrimaryKey;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Duckdb 数据导入 / 转储 SQL 转换工具。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class ShellDuckdbDataSqlUtil {

    /**
     * 日期格式
     */
    private static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";

    private ShellDuckdbDataSqlUtil() {
    }

    /**
     * 转换为插入 SQL 列表
     *
     * @param tableName 表名称
     * @param columns   字段列表
     * @param records   记录列表
     * @return 插入 SQL 列表
     */
    public static List<String> toInsertSql(String tableName, List<? extends DBColumn> columns,
                                           List<Map<String, Object>> records) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Duckdb insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("Duckdb insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        for (Map<String, Object> record : records) {
            List<DBColumn> insertColumns = insertColumns(columns, record);
            if (insertColumns.isEmpty()) {
                sqlList.add("INSERT INTO " + DBUtil.wrap(tableName, DBDialect.DUCKDB) + " DEFAULT VALUES;");
                continue;
            }
            Map<String, Object> normalized = normalize(columns, record);
            StringBuilder sql = new StringBuilder("INSERT INTO ")
                    .append(DBUtil.wrap(tableName, DBDialect.DUCKDB)).append(" (");
            for (int index = 0; index < insertColumns.size(); index++) {
                if (index > 0) {
                    sql.append(", ");
                }
                sql.append(DBUtil.wrap(insertColumns.get(index).getName(), DBDialect.DUCKDB));
            }
            sql.append(") VALUES (");
            for (int index = 0; index < insertColumns.size(); index++) {
                if (index > 0) {
                    sql.append(", ");
                }
                DBColumn column = insertColumns.get(index);
                sql.append(literal(normalized.get(column.getName())));
            }
            sqlList.add(sql.append(");").toString());
        }
        return sqlList;
    }

    /**
     * 转换单条记录为插入 SQL
     *
     * @param tableName 表名称
     * @param columns   字段列表
     * @param record    记录
     * @return 插入 SQL
     */
    public static String toInsertSql(String tableName, List<? extends DBColumn> columns,
                                     Map<String, Object> record) {
        return toInsertSql(tableName, columns, List.of(record)).getFirst();
    }

    /**
     * 生成 SQL 字面量
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String literal(Object value) {
        value = ShellDuckdbDataUtil.valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof Date date) {
            return ShellDuckdbDataUtil.literal(DateUtil.format(date, DATE_FORMAT));
        }
        if (value instanceof LocalDateTime date) {
            return ShellDuckdbDataUtil.literal(DateUtil.format(date, DATE_FORMAT));
        }
        if (value instanceof OffsetDateTime date) {
            return ShellDuckdbDataUtil.literal(
                    DateTimeFormatter.ofPattern(DATE_FORMAT + "XXX", Locale.ROOT).format(date));
        }
        if (value instanceof Temporal temporal) {
            return ShellDuckdbDataUtil.literal(
                    DateTimeFormatter.ofPattern(DATE_FORMAT, Locale.ROOT).format(temporal));
        }
        return ShellDuckdbDataUtil.literal(value);
    }

    /**
     * 过滤需要插入的字段
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 字段列表
     */
    private static List<DBColumn> insertColumns(List<? extends DBColumn> columns, Map<String, Object> record) {
        return columns.stream()
                .filter(column -> !column.isGenerated())
                .filter(column -> record != null && record.containsKey(column.getName()))
                .map(column -> (DBColumn) column)
                .toList();
    }

    /**
     * 规范化记录中的值
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 规范化后的记录
     */
    private static Map<String, Object> normalize(List<? extends DBColumn> columns, Map<String, Object> record) {
        Map<String, Object> values = new HashMap<>(record);
        for (DBColumn column : columns) {
            if (column.isGenerated()) {
                values.remove(column.getName());
                continue;
            }
            if (values.containsKey(column.getName())) {
                values.put(column.getName(), normalizeValue(column, values.get(column.getName())));
            }
        }
        return values;
    }

    /**
     * 按字段类型规范化导入值
     *
     * @param column 列
     * @param value  值
     * @return 处理结果
     */
    public static Object normalizeValue(DBColumn column, Object value) {
        value = ShellDuckdbDataUtil.valueStandardization(value);
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof CharSequence text && text.isEmpty()) {
            return "";
        }
        String type = column == null || column.getType() == null
                ? "" : column.getType().trim().toUpperCase(Locale.ROOT);
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return "";
        }
        if (type.contains("COUNTER") || type.contains("INT") || type.equals("LONG")
                || type.equals("BYTE")) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (type.equals("CURRENCY") || type.contains("DECIMAL") || type.contains("NUMERIC")) {
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (type.equals("DOUBLE") || type.equals("FLOAT") || type.equals("REAL") || type.equals("SINGLE")) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (type.equals("BIT") || type.equals("BOOLEAN") || type.equals("YESNO") || type.equals("LOGICAL")) {
            if ("1".equalsIgnoreCase(text) || "true".equalsIgnoreCase(text)) {
                return Boolean.TRUE;
            }
            if ("0".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text)) {
                return Boolean.FALSE;
            }
            return value;
        }
        if (type.equals("BINARY") || type.equals("VARBINARY") || type.equals("LONGBINARY")
                || type.equals("OLE") || type.equals("IMAGE")) {
            byte[] bytes = parseBinary(text);
            return bytes == null ? value : bytes;
        }
        return value;
    }

    /**
     * 解析二进制字面量
     *
     * @param text 文本
     * @return 字节数组
     */
    private static byte[] parseBinary(String text) {
        String hex = null;
        if (text.length() >= 3 && (text.startsWith("X'") || text.startsWith("x'")) && text.endsWith("'")) {
            hex = text.substring(2, text.length() - 1);
        } else if (text.length() > 2 && (text.startsWith("0x") || text.startsWith("0X"))) {
            hex = text.substring(2);
        }
        if (hex == null || (hex.length() & 1) != 0 || !hex.matches("[0-9a-fA-F]*")) {
            return null;
        }
        try {
            return HexFormat.of().parseHex(hex);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /**
     * 将 DuckdbColumn 列表转换为 DBColumn 列表（避免泛型通配冲突）
     *
     * @param columns 字段列表
     * @return 字段列表
     */
    public static List<DBColumn> asDbColumns(List<? extends DuckdbColumn> columns) {
        return columns == null ? List.of() : new ArrayList<>(columns);
    }

    /**
     * 生成表结构 SQL（含主键、外键与唯一约束，不含普通索引）
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 建表 SQL
     */
    public static String tableCreateSql(ShellDuckdbClient client, String tableName) {
        return tableCreateSql(client, null, tableName);
    }

    /**
     * 生成表结构 SQL（含自增序列、主键、检查约束与外键，不含普通索引）
     * <p>
     * 对象名不限定 schema，供转储文件/传输在当前目标 schema 作用域执行。
     *
     * @param client    客户端
     * @param schema    源 schema
     * @param tableName 表名称
     * @return 建表 SQL（可能包含多条以分号分隔的语句）
     */
    public static String tableCreateSql(ShellDuckdbClient client, String schema, String tableName) {
        List<DuckdbColumn> columns = client.selectColumns(new DBColumnSelectParam(null, schema, tableName));
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Duckdb table does not exist or has no columns: " + tableName);
        }
        List<DuckdbCheck> checks = client.selectChecks(new DBCheckSelectParam(null, schema, tableName));
        List<DBForeignKey> foreignKeys = new ArrayList<>(
                client.selectForeignKeys(new DBForeignKeySelectParam(null, schema, tableName)));
        List<String> statements = DuckdbDdlUtil.tableCreateStatements(null, tableName, columns, checks, foreignKeys);
        return statements.stream()
                .map(DuckdbDdlUtil::stripSemicolon)
                .collect(java.util.stream.Collectors.joining(";\n"));
    }

    /**
     * 生成自增序列同步语句：把序列推进到表中当前最大值，避免恢复/传输后新增记录撞主键
     *
     * @param tableName 表名称
     * @param columns   字段列表
     * @return setval 语句列表
     */
    public static List<String> autoIncrementSequenceSyncSqls(String tableName, List<? extends DuckdbColumn> columns) {
        List<String> sqls = new ArrayList<>();
        if (CollectionUtil.isEmpty(columns)) {
            return sqls;
        }
        for (DuckdbColumn column : columns) {
            if (column == null || !column.isAutoIncrement() || column.isGenerated()) {
                continue;
            }
            String seqName = DuckdbDdlUtil.sequenceName(column, tableName);
            String sql = "SELECT setval(" + DuckdbDdlUtil.literal(seqName) + ", COALESCE((SELECT MAX("
                    + DuckdbDdlUtil.quote(column.getName()) + ") FROM " + DuckdbDdlUtil.quote(tableName) + "), 1))";
            if (!sqls.contains(sql)) {
                sqls.add(sql);
            }
        }
        return sqls;
    }

    /**
     * 查询表的普通索引定义（唯一索引已内联进表结构 UNIQUE 约束，不重复输出）
     *
     * @param client    客户端
     * @param tableName 表名称
     * @return 索引定义列表
     */
    public static List<String> plainIndexDefinitions(ShellDuckdbClient client, String tableName) {
        return plainIndexDefinitions(client, null, tableName);
    }

    public static List<String> plainIndexDefinitions(ShellDuckdbClient client, String schema, String tableName) {
        List<String> definitions = new ArrayList<>();
        for (DBIndex index : client.selectIndexes(client.indexesParam(null, schema, tableName))) {
            if (index == null || index.isDeleted() || DuckdbDdlUtil.isUniqueConstraintIndex(index)) {
                continue;
            }
            String definition = DuckdbDdlUtil.indexDefinition(index, tableName);
            if (StringUtil.isNotBlank(definition)) {
                definitions.add(definition);
            }
        }
        return definitions;
    }

    /**
     * 按外键依赖对表排序（被引用表在前），保证转储/运行 SQL 时外键引用目标已存在
     *
     * @param client     客户端
     * @param tableNames 表名列表
     * @return 排序后的表名列表
     */
    public static List<String> sortByForeignKey(ShellDuckdbClient client, List<String> tableNames) {
        return sortByForeignKey(client, null, tableNames);
    }

    public static List<String> sortByForeignKey(ShellDuckdbClient client, String schema, List<String> tableNames) {
        if (CollectionUtil.isEmpty(tableNames)) {
            return new ArrayList<>();
        }
        Map<String, String> canonical = new LinkedHashMap<>();
        for (String name : tableNames) {
            canonical.put(name.toLowerCase(Locale.ROOT), name);
        }
        Map<String, Set<String>> references = new HashMap<>();
        for (String tableName : tableNames) {
            Set<String> targets = new LinkedHashSet<>();
            try {
                for (DBForeignKey foreignKey : client.selectForeignKeys(
                        new DBForeignKeySelectParam(null, schema, tableName))) {
                    if (foreignKey == null || StringUtil.isBlank(foreignKey.getReferencedTable())) {
                        continue;
                    }
                    String target = canonical.get(foreignKey.getReferencedTable().toLowerCase(Locale.ROOT));
                    if (target != null && !StringUtil.equalsIgnoreCase(target, tableName)) {
                        targets.add(target);
                    }
                }
            } catch (Exception ignored) {
                // 外键元数据读取失败不影响排序，按原顺序输出
            }
            references.put(tableName, targets);
        }
        List<String> ordered = new ArrayList<>();
        Set<String> visiting = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        for (String tableName : tableNames) {
            visitTable(tableName, references, visiting, visited, ordered);
        }
        return ordered;
    }

    /**
     * 深度优先访问表依赖
     *
     * @param tableName  表名称
     * @param references 依赖关系
     * @param visiting   访问中集合
     * @param visited    已访问集合
     * @param ordered    输出顺序
     */
    private static void visitTable(String tableName, Map<String, Set<String>> references,
                                   Set<String> visiting, Set<String> visited, List<String> ordered) {
        if (visited.contains(tableName) || visiting.contains(tableName)) {
            return;
        }
        visiting.add(tableName);
        for (String target : references.getOrDefault(tableName, Set.of())) {
            visitTable(target, references, visiting, visited, ordered);
        }
        visiting.remove(tableName);
        visited.add(tableName);
        ordered.add(tableName);
    }

    /**
     * 分页读取表记录为值映射
     *
     * @param client    客户端
     * @param tableName 表名称
     * @param columns   字段列表
     * @param offset    起始位置
     * @param limit     返回数量
     * @return 记录值映射列表
     */
    public static List<Map<String, Object>> selectRecordValues(ShellDuckdbClient client, String tableName,
                                                               List<? extends DuckdbColumn> columns,
                                                               long offset, int limit) {
        return selectRecordValues(client, null, tableName, columns, offset, limit);
    }

    public static List<Map<String, Object>> selectRecordValues(ShellDuckdbClient client, String schema, String tableName,
                                                               List<? extends DuckdbColumn> columns,
                                                               long offset, int limit) {
        DBRecordSelectParam<DuckdbColumn, DuckdbRecordPrimaryKey> param =
                new DBRecordSelectParam<>(null, schema, tableName);
        param.setColumns(new ArrayList<>(columns));
        param.setStart(offset);
        param.setLimit((long) limit);
        param.setReadonly(true);
        List<Map<String, Object>> values = new ArrayList<>();
        for (DuckdbRecord record : client.selectRecords(param)) {
            values.add(record.getValues());
        }
        return values;
    }
}
