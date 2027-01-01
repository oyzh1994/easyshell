package cn.oyzh.easyshell.util.cockroachdb;

import cn.oyzh.common.function.ExceptionConsumer;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecord;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRoutineParam;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordPrimaryKey;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.data.handler.DataHandler;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * CockroachDB工具类
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBUtil {
/**
 * 私有构造，禁止实例化
 */
private ShellCockroachDBUtil() {
}

//    public static boolean ENABLE_PRINT_METADATA = true;

    /**
     * INSERT目标表
     */
    private static final Pattern INSERT_TARGET_PATTERN = Pattern.compile(
            "(?is)^\\s*INSERT\\s+INTO\\s+"
                    + "(\"(?:\"\"|[^\"])++\"|[A-Za-z_][A-Za-z0-9_$]*)"
                    + "(?:\\s*\\.\\s*(\"(?:\"\"|[^\"])++\"|[A-Za-z_][A-Za-z0-9_$]*))?");

    /**
     * 解析INSERT目标表
     *
     * @param sql SQL
     * @return 索引0为模式，索引1为表名；无模式时索引0为null
     */
    public static String[] parseInsertTarget(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = INSERT_TARGET_PATTERN.matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        String first = unquoteIdentifier(matcher.group(1));
        String second = matcher.group(2);
        return second == null
                ? new String[]{null, first}
                : new String[]{first, unquoteIdentifier(second)};
    }

    /**
     * 为显式写入GENERATED ALWAYS AS IDENTITY列的INSERT补充OVERRIDING SYSTEM VALUE
     *
     * @param sql SQL
     * @return 处理后的SQL
     */
    public static String addOverridingSystemValue(String sql) {
        if (StringUtil.isBlank(sql)
                || Pattern.compile("(?i)\\bOVERRIDING\\s+(?:SYSTEM|USER)\\s+VALUE\\b").matcher(sql).find()) {
            return sql;
        }
        int valuesIndex = topLevelValuesIndex(sql);
        if (valuesIndex < 0) {
            return sql;
        }
        String prefix = sql.substring(0, valuesIndex).stripTrailing();
        if (prefix.toUpperCase(Locale.ROOT).endsWith("DEFAULT")) {
            return sql;
        }
        return sql.substring(0, valuesIndex) + "OVERRIDING SYSTEM VALUE " + sql.substring(valuesIndex);
    }

    /**
     * 构建将普通整型列转换为SERIAL语义所需的SQL
     *
     * @param schema       模式名称
     * @param tableName    表名称
     * @param columnName   字段名称
     * @param physicalType 物理整型
     * @return SQL列表
     */
    public static List<String> buildSerialColumnSql(String schema, String tableName,
                                                    String columnName, String physicalType) {
        String fullName = StringUtil.isBlank(schema)
                ? DBUtil.wrap(tableName, DBDialect.COCKROACHDB)
                : DBUtil.wrap(schema, tableName, DBDialect.COCKROACHDB);
        String sequenceName = tableName + "_" + columnName + "_seq";
        String sequence = StringUtil.isBlank(schema)
                ? DBUtil.wrap(sequenceName, DBDialect.COCKROACHDB)
                : DBUtil.wrap(schema, sequenceName, DBDialect.COCKROACHDB);
        String column = DBUtil.wrap(columnName, DBDialect.COCKROACHDB);
        String columnFullName = fullName + "." + column;
        String sequenceLiteral = String.valueOf(DBUtil.wrapData(sequence, DBDialect.COCKROACHDB));
        return List.of(
                "CREATE SEQUENCE IF NOT EXISTS " + sequence + " AS " + physicalType + ";",
                "ALTER SEQUENCE " + sequence + " AS " + physicalType + ";",
                "ALTER SEQUENCE " + sequence + " OWNED BY " + columnFullName + ";",
                "ALTER TABLE " + fullName + " ALTER COLUMN " + column
                        + " SET DEFAULT nextval(" + sequenceLiteral + "::regclass);",
                "SELECT setval(" + sequenceLiteral + "::regclass, "
                        + castSequenceValue("COALESCE(MAX(" + column + "), 1)")
                        + ", MAX(" + column + ") IS NOT NULL) FROM " + fullName + ";"
        );
    }

    /**
     * 将序列当前值表达式转换为 CockroachDB setval 入参类型。
     *
     * <p>CockroachDB 的 setval 签名为 {@code setval(regclass, int8[, boolean])}，
     * 将整数及 MAX/COALESCE 表达式统一转换为 INT8，与序列值类型保持一致。</p>
     *
     * @param valueExpression 序列值表达式
     * @return 带类型转换的 SQL 表达式
     */
    public static String castSequenceValue(String valueExpression) {
        return "(" + valueExpression + ")::INT8";
    }

    /**
     * 查找顶层VALUES关键字
     *
     * @param sql SQL
     * @return 索引，未找到返回-1
     */
    private static int topLevelValuesIndex(String sql) {
        boolean singleQuote = false;
        boolean doubleQuote = false;
        int depth = 0;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (singleQuote) {
                if (c == '\'' && (i + 1 >= sql.length() || sql.charAt(i + 1) != '\'')) {
                    singleQuote = false;
                } else if (c == '\'' && i + 1 < sql.length()) {
                    i++;
                }
                continue;
            }
            if (doubleQuote) {
                if (c == '"' && (i + 1 >= sql.length() || sql.charAt(i + 1) != '"')) {
                    doubleQuote = false;
                } else if (c == '"' && i + 1 < sql.length()) {
                    i++;
                }
                continue;
            }
            if (c == '\'') {
                singleQuote = true;
            } else if (c == '"') {
                doubleQuote = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth = Math.max(0, depth - 1);
            } else if (depth == 0 && (c == 'V' || c == 'v')
                    && sql.regionMatches(true, i, "VALUES", 0, 6)
                    && (i == 0 || !Character.isLetterOrDigit(sql.charAt(i - 1)))
                    && (i + 6 == sql.length() || !Character.isLetterOrDigit(sql.charAt(i + 6)))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 去除标识符引号
     *
     * @param identifier 标识符
     * @return 结果
     */
    private static String unquoteIdentifier(String identifier) {
        if (identifier != null && identifier.startsWith("\"") && identifier.endsWith("\"")) {
            return identifier.substring(1, identifier.length() - 1).replace("\"\"", "\"");
        }
        return identifier;
    }

    /**
     * 是否内部库
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public static boolean isInternalDatabase(String dbName) {
        if (StringUtil.isBlank(dbName)) {
            return false;
        }
        // 默认库、模板库及系统库
        if (StringUtil.equalsAnyIgnoreCase(dbName, "COCKROACHDB", "TEMPLATE0", "TEMPLATE1", "MASTER", "RESOURCE", "SECURITY", "TEMPDB")) {
            return true;
        }
        // 系统模式（CockroachDB 自带 sys 系列系统模式）
        if (StringUtil.equalsAnyIgnoreCase(dbName, "PG_CATALOG", "INFORMATION_SCHEMA", "PG_TOAST",
                "SYS", "SYS_CATALOG", "SYSAUDIT", "SYSMAC", "SRC_RESTRICT", "KDB_SCHEDULE", "PERF",
                "ANON", "DBMS_JOB", "DBMS_SCHEDULER", "SYS_HM", "XLOG_RECORD_READ", "PG_BITMAPINDEX")) {
            return true;
        }
        // 临时模式，如pg_temp_1、pg_toast_temp_1
        return StringUtil.startWithIgnoreCase(dbName, "PG_TEMP_")
                || StringUtil.startWithIgnoreCase(dbName, "PG_TOAST_TEMP_");
    }

//    /**
//     * 打印元数据
//     *
//     * @param resultSet 结果集
//     * @throws SQLException 异常
//     */
//    public static void printMetaData(ResultSet resultSet) throws SQLException {
//        if (ENABLE_PRINT_METADATA) {
//            // 获取结果集元数据
//            ResultSetMetaData metaData = resultSet.getMetaData();
//            // 获取列数
//            int columnCount = metaData.getColumnCount();
//            // 遍历结果集并输出列名
//            for (int i = 1; i <= columnCount; i++) {
//                // 获取列名
//                String columnName = metaData.getColumnName(i);
//                JulLog.info("Column Name: {}", columnName);
//            }
//            JulLog.info("printMetaData======================>");
//        }
//    }

//    /**
//     * 包装名称，CockroachDB使用双引号包裹标识符
//     *
//     * @param name    名称
//     * @param dialect 方言
//     * @return 结果
//     */
//    public static String wrap(String name, DBDialect dialect) {
//        if (name == null) {
//            return "";
//        }
//        StringBuilder builder = new StringBuilder();
//        if (dialect == DBDialect.COCKROACHDB) {
//            if (!name.startsWith("\"")) {
//                builder.append("\"");
//            }
//            builder.append(name);
//            if (!name.endsWith("\"")) {
//                builder.append("\"");
//            }
//        }
//        return builder.toString();
//    }

    /**
     * 生成删除函数/过程的SQL，必须带输入参数签名，避免重载时名称不唯一。
     *
     * @param schema    模式
     * @param name      名称
     * @param params    参数列表
     * @param procedure 是否为过程
     * @return SQL
     */
    public static String dropRoutineSql(String schema, String name, List<CockroachDBRoutineParam> params, boolean procedure) {
        List<String> args = new ArrayList<>();
        if (params != null) {
            for (CockroachDBRoutineParam param : params) {
                String mode = param.getMode();
                if (StringUtil.containsIgnoreCase(mode, "TABLE")) {
                    continue;
                }
                boolean variadic = StringUtil.containsIgnoreCase(mode, "VARIADIC");
                boolean input = StringUtil.isBlank(mode)
                        || StringUtil.containsIgnoreCase(mode, "IN")
                        || variadic;
                if (!input) {
                    continue;
                }
                String type = param.getType();
                if (StringUtil.isBlank(type)) {
                    continue;
                }
                args.add(variadic ? "VARIADIC " + type : type);
            }
        }
        return "DROP " + (procedure ? "PROCEDURE" : "FUNCTION") + " IF EXISTS "
                + DBUtil.wrap(schema, name, DBDialect.COCKROACHDB)
                + "(" + String.join(", ", args) + ");";
    }

    /**
     * 初始化主键
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 主键
     */
    public static CockroachDBRecordPrimaryKey initPrimaryKey(DBColumns<CockroachDBColumn> columns, CockroachDBRecord record) {
        if (CollectionUtil.isEmpty(columns)) {
            return null;
        }
        CockroachDBColumn column = CollectionUtil.getFirst(columns.primaryKeys());
        if (column == null) {
            return null;
        }
        CockroachDBRecordPrimaryKey pk = new CockroachDBRecordPrimaryKey();
        pk.init(column, record);
        return pk;
    }

    /**
     * 对表进行排序，被外键引用的父表排在前面，子表排在后面
     *
     * @param tables   表列表
     * @param dbClient CockroachDB客户端
     * @param handler  数据处理器
     * @throws InterruptedException 中断异常
     */
    public static void sortTablesInHandler(List<CockroachDBTable> tables, ShellCockroachDBClient dbClient, DataHandler handler) throws InterruptedException {
        if (CollectionUtil.isEmpty(tables)) {
            return;
        }
        // 表名 -> 表对象映射
        Map<String, CockroachDBTable> tableMap = tables.stream()
                .collect(Collectors.toMap(CockroachDBTable::getName, t -> t, (a, b) -> a));
        Set<String> tableNames = tableMap.keySet();
        Map<String, Integer> tableIndex = new HashMap<>();
        for (int i = 0; i < tables.size(); i++) {
            tableIndex.putIfAbsent(tables.get(i).getName(), i);
        }

        // 邻接表: 父表 -> 依赖它的子表集合
        Map<String, Set<String>> dependents = new HashMap<>();
        // 每个表的入度（被引用次数）
        Map<String, Integer> inDegree = new HashMap<>();
        for (CockroachDBTable table : tables) {
            inDegree.putIfAbsent(table.getName(), 0);
            dependents.putIfAbsent(table.getName(), new LinkedHashSet<>());
        }

        // 查询外键，构建依赖图：子表 -> 父表（子表依赖父表）
        // 查询有外键的表名称
        List<String> fTables = dbClient.selectForeignKeyTables(null, tables.getFirst().getSchema());
        for (CockroachDBTable table : tables) {
            if (!fTables.contains(table.getName())) {
                continue;
            }
            List<String> parentTables = dbClient.selectParentTables(dbClient.table(null, table.getSchema(), table.getName()));
            for (String parentTable : parentTables) {
                handler.checkInterrupt();
                // 仅处理属于当前表列表的引用
                if (parentTable != null && tableNames.contains(parentTable) && !parentTable.equals(table.getName())) {
                    Set<String> children = dependents.computeIfAbsent(parentTable, k -> new LinkedHashSet<>());
                    if (children.add(table.getName())) {
                        inDegree.merge(table.getName(), 1, Integer::sum);
                    }
                }
                // 更新状态
                handler.processed(0);
            }
        }

        // 拓扑排序（BFS / Kahn算法）
        Queue<String> queue = new PriorityQueue<>(Comparator.comparingInt(tableIndex::get));
        Set<String> queued = new LinkedHashSet<>();
        for (CockroachDBTable table : tables) {
            if (inDegree.get(table.getName()) == 0 && queued.add(table.getName())) {
                queue.add(table.getName());
            }
        }

        List<CockroachDBTable> sorted = new ArrayList<>(tables.size());
        while (!queue.isEmpty()) {
            String tableName = queue.poll();
            sorted.add(tableMap.get(tableName));
            for (String child : dependents.getOrDefault(tableName, Collections.emptySet())) {
                int newDegree = inDegree.merge(child, -1, Integer::sum);
                if (newDegree == 0 && queued.add(child)) {
                    queue.add(child);
                }
            }
        }

        // 存在循环依赖时，将剩余表追加到末尾
        if (sorted.size() < tables.size()) {
            Set<String> sortedNames = sorted.stream().map(CockroachDBTable::getName).collect(Collectors.toSet());
            for (CockroachDBTable table : tables) {
                if (!sortedNames.contains(table.getName())) {
                    sorted.add(table);
                }
            }
        }

        // 替换原列表内容
        tables.clear();
        tables.addAll(sorted);
    }

    /**
     * 执行表排序并回调，被外键引用的父表先回调，子表后回调
     *
     * @param dbClient 客户端
     * @param tables   传输表
     * @param callback 回调
     */
    public static void sortTablesByCallback(ShellCockroachDBClient dbClient, List<CockroachDBTable> tables, ExceptionConsumer<CockroachDBTable> callback) throws Exception {
        if (CollectionUtil.isEmpty(tables)) {
            return;
        }
        String schema = tables.getFirst().getSchema();
        // 有外键的表名称
        Set<String> fTables = new HashSet<>(dbClient.selectForeignKeyTables(null, schema));
        // 表名 -> 表对象映射
        Map<String, CockroachDBTable> tableMap = tables.stream()
                .collect(Collectors.toMap(CockroachDBTable::getName, t -> t, (a, b) -> a));
        // 已处理表名称
        Set<String> handles = new HashSet<>();
        doSortTablesByCallback(dbClient, schema, fTables, tableMap, tables, handles, callback);
    }

    /**
     * 执行表排序并回调
     *
     * @param dbClient 客户端
     * @param schema   模式
     * @param fTables  外键表
     * @param tableMap 表名 -> 表对象映射
     * @param tables   本次处理的表
     * @param handles  已处理表
     * @param callback 回调
     */
    private static void doSortTablesByCallback(ShellCockroachDBClient dbClient, String schema, Set<String> fTables, Map<String, CockroachDBTable> tableMap, List<CockroachDBTable> tables, Set<String> handles, ExceptionConsumer<CockroachDBTable> callback) throws Exception {
        for (CockroachDBTable table : tables) {
            String tName = table.getName();
            // 已处理或正在处理的表，跳过
            if (handles.contains(tName)) {
                continue;
            }
            // 必须在处理父表之前标记，否则自引用、循环外键会无限递归
            handles.add(tName);
            // 判断是否在外键表
            if (fTables.contains(tName)) {
                // 父表列表
                List<CockroachDBTable> parents = new ArrayList<>();
                for (String parent : dbClient.selectParentTables(dbClient.table(null, schema, tName))) {
                    CockroachDBTable parentTable = tableMap.get(parent);
                    if (parentTable != null && !StringUtil.equals(parent, tName)) {
                        parents.add(parentTable);
                    }
                }
                // 先处理父表
                doSortTablesByCallback(dbClient, schema, fTables, tableMap, parents, handles, callback);
            }
            // 再处理自身
            if (callback != null) {
                callback.accept(table);
            }
        }
    }

    /**
     * 将SQL中的源模式限定安全地替换为目标模式。
     * 只处理字符串、注释、双引号标识符之外的模式限定，避免改坏数据值。
     *
     * @param sql     SQL
     * @param source  源模式
     * @param target  目标模式
     * @return 替换后的SQL
     */
    public static String replaceSchema(String sql, String source, String target) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(source) || StringUtil.isBlank(target)
                || StringUtil.equalsIgnoreCase(source, target)) {
            return sql;
        }
        StringBuilder result = new StringBuilder(sql.length());
        int len = sql.length();
        int i = 0;
        while (i < len) {
            char c = sql.charAt(i);
            if (c == '\'') {
                int end = i + 1;
                while (end < len) {
                    if (sql.charAt(end) == '\'') {
                        if (end + 1 < len && sql.charAt(end + 1) == '\'') {
                            end += 2;
                            continue;
                        }
                        end++;
                        break;
                    }
                    end++;
                }
                if (end <= len && end > i + 1 && sql.charAt(end - 1) == '\''
                        && isRegclassLiteral(sql, end)) {
                    String literal = sql.substring(i + 1, end - 1);
                    result.append('\'').append(replaceSchema(literal, source, target)).append('\'');
                } else {
                    result.append(sql, i, Math.min(end, len));
                }
                i = Math.min(end, len);
            } else if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-') {
                int end = sql.indexOf('\n', i);
                if (end < 0) {
                    end = len;
                }
                result.append(sql, i, end);
                i = end;
            } else if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*') {
                int end = sql.indexOf("*/", i + 2);
                end = end < 0 ? len : end + 2;
                result.append(sql, i, end);
                i = end;
            } else if (c == '"') {
                int end = i + 1;
                while (end < len) {
                    if (sql.charAt(end) == '"') {
                        if (end + 1 < len && sql.charAt(end + 1) == '"') {
                            end += 2;
                            continue;
                        }
                        end++;
                        break;
                    }
                    end++;
                }
                String identifier = sql.substring(i + 1, Math.max(i + 1, Math.min(end - 1, len)));
                if (StringUtil.equals(identifier, source) && followedByDot(sql, end)) {
                    result.append('"').append(target).append('"');
                } else {
                    result.append(sql, i, Math.min(end, len));
                }
                i = Math.min(end, len);
            } else if (Character.isLetter(c) || c == '_') {
                int end = i + 1;
                while (end < len) {
                    char next = sql.charAt(end);
                    if (!Character.isLetterOrDigit(next) && next != '_' && next != '$') {
                        break;
                    }
                    end++;
                }
                String identifier = sql.substring(i, end);
                if (StringUtil.equalsIgnoreCase(identifier, source) && followedByDot(sql, end)) {
                    result.append('"').append(target).append('"');
                } else {
                    result.append(identifier);
                }
                i = end;
            } else {
                result.append(c);
                i++;
            }
        }
        return result.toString();
    }

    /**
     * 重写SQL中的数据库限定名，规则与模式重写一致（支持双引号标识符与 REGCLASS 字面量）。
     *
     * @param sql    SQL
     * @param source 源数据库
     * @param target 目标数据库
     * @return 替换后的SQL
     */
    public static String replaceDatabase(String sql, String source, String target) {
        return replaceSchema(sql, source, target);
    }

    /**
     * 判断指定字符串字面量之后是否紧跟 REGCLASS 类型转换。
     * CockroachDB 的 nextval 默认值以 'schema.sequence'::REGCLASS 存储，
     * 重写模式时字符串内部的对象限定同样需要转换。
     *
     * @param sql      SQL
     * @param afterEnd 单引号字面量结束位置
     * @return 是否 REGCLASS 字面量
     */
    private static boolean isRegclassLiteral(String sql, int afterEnd) {
        int len = sql.length();
        int i = afterEnd;
        while (i < len && Character.isWhitespace(sql.charAt(i))) {
            i++;
        }
        if (i + 1 >= len || sql.charAt(i) != ':' || sql.charAt(i + 1) != ':') {
            return false;
        }
        i += 2;
        while (i < len && Character.isWhitespace(sql.charAt(i))) {
            i++;
        }
        if (sql.regionMatches(true, i, "PG_CATALOG.", 0, 11)) {
            i += 11;
        }
        int start = i;
        while (i < len) {
            char c = sql.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_' && c != '$') {
                break;
            }
            i++;
        }
        return StringUtil.equalsIgnoreCase(sql.substring(start, i), "REGCLASS");
    }

    /**
     * 移除 CockroachDB 不支持的 DROP TYPE/DOMAIN ... CASCADE 中的 CASCADE 子句。
     * 仅处理 DROP TYPE/DOMAIN 语句，其他 SQL 原样返回。
     *
     * @param sql SQL
     * @return 处理后的 SQL
     */
    public static String removeTypeDropCascade(String sql) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        String stripped = sql.stripTrailing();
        boolean semicolon = stripped.endsWith(";");
        String body = semicolon ? stripped.substring(0, stripped.length() - 1).stripTrailing() : stripped;
        if (!Pattern.compile("(?is)^DROP\\s+(?:TYPE|DOMAIN)\\b").matcher(body).find()) {
            return sql;
        }
        if (!Pattern.compile("(?is)\\s+CASCADE\\s*$").matcher(body).find()) {
            return sql;
        }
        body = body.replaceFirst("(?is)\\s+CASCADE\\s*$", "");
        return body + (semicolon ? ";" : "");
    }

    /**
     * 判断指定位置之后是否是模式限定点（允许空白）
     *
     * @param sql   SQL
     * @param index 位置
     * @return 结果
     */
    private static boolean followedByDot(String sql, int index) {
        int i = index;
        while (i < sql.length() && Character.isWhitespace(sql.charAt(i))) {
            i++;
        }
        return i < sql.length() && sql.charAt(i) == '.';
    }

    /**
     * 移除 SQL 中指定模式名前缀，保留对象名。
     * 带双引号的形式严格按大小写匹配；不带引号的形式按 CockroachDB 的标识符折叠规则忽略大小写匹配。
     * 例如（schema = "a"）：
     *   CREATE TABLE "a"."t" (...)      -> CREATE TABLE "t" (...)
     *   ALTER TABLE "a"."c" ... REFERENCES "a"."p" -> ... REFERENCES "p"
     *   CREATE TABLE a.t (...)          -> CREATE TABLE t (...)   （无引号形式，大小写不敏感）
     * 而 "A"."t"、a1.t、x.a.t、列名 "a" 均不会被误伤。
     *
     * @param sql    原始 SQL
     * @param schema 模式名（不带引号，带引号的形式需与 DDL 中大小写完全一致，例如 a）
     * @return 处理后的 SQL
     */
    public static String removeSchema(String sql, String schema) {
        if (StringUtil.isEmpty(sql) || StringUtil.isEmpty(schema)) {
            return sql;
        }

        String q = Pattern.quote(schema);

        // 1) 带双引号："schema".
        String quoted = "\"" + q + "\"\\.";

        // 2) 不带引号：schema.（CockroachDB会把未加引号的标识符折叠为小写，因此忽略大小写匹配）
        //    - 前一个字符不能是标识符字符 / $ / 双引号 / 点（Unicode 感知，兼容中文标识符）
        //    - 后一个字符不能是标识符字符 / $（防止 a1. / ab. 误伤）
        String unquoted = "(?<![\\p{L}\\p{N}_$.])" + q + "(?![\\p{L}\\p{N}_$])\\.";

        String result = sql.replaceAll(quoted, "");
        result = Pattern.compile(unquoted, Pattern.CASE_INSENSITIVE).matcher(result).replaceAll("");
        return result;
    }
}
