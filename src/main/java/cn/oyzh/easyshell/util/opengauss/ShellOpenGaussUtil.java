package cn.oyzh.easyshell.util.opengauss;

import cn.oyzh.common.function.ExceptionConsumer;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecord;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRoutineParam;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecordPrimaryKey;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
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
 * OpenGauss工具类
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussUtil {
/**
 * 私有构造，禁止实例化
 */
private ShellOpenGaussUtil() {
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
     * 存储过程定义（跳过前导空白与注释）
     */
    private static final Pattern PROCEDURE_DEFINITION_PATTERN = Pattern.compile(
            "(?is)^(?:\\s|--[^\\r\\n]*(?:\\r?\\n|$)|/\\*.*?\\*/)*CREATE\\s+(?:OR\\s+REPLACE\\s+)?PROCEDURE\\b");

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
                ? DBUtil.wrap(tableName, DBDialect.OPENGAUSS)
                : DBUtil.wrap(schema, tableName, DBDialect.OPENGAUSS);
        String sequenceName = tableName + "_" + columnName + "_seq";
        String sequence = StringUtil.isBlank(schema)
                ? DBUtil.wrap(sequenceName, DBDialect.OPENGAUSS)
                : DBUtil.wrap(schema, sequenceName, DBDialect.OPENGAUSS);
        String column = DBUtil.wrap(columnName, DBDialect.OPENGAUSS);
        String columnFullName = fullName + "." + column;
        String sequenceLiteral = String.valueOf(DBUtil.wrapData(sequence, DBDialect.OPENGAUSS));
        return List.of(
                "CREATE SEQUENCE " + sequence + ";",
                "ALTER SEQUENCE " + sequence + " OWNED BY " + columnFullName + ";",
                "ALTER TABLE " + fullName + " ALTER COLUMN " + column
                        + " SET DEFAULT nextval(" + sequenceLiteral + "::regclass);",
                "SELECT setval(" + sequenceLiteral + "::regclass, COALESCE(MAX("
                        + column + "), 1), MAX(" + column + ") IS NOT NULL) FROM " + fullName + ";"
        );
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
        // 模板库及默认库
        if (StringUtil.equalsAnyIgnoreCase(dbName, "POSTGRES", "TEMPLATE0", "TEMPLATE1")) {
            return true;
        }
        // 系统模式
        if (StringUtil.equalsAnyIgnoreCase(dbName, "PG_CATALOG", "INFORMATION_SCHEMA", "PG_TOAST",
                "BLOCKCHAIN", "CSTORE", "DB4AI", "DBE_PERF", "DBE_PLDEBUGGER", "DBE_PLDEVELOPER",
                "DBE_SQL_UTIL", "PKG_SERVICE", "SNAPSHOT", "SQLADVISOR")) {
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
//     * 包装名称，OpenGauss使用双引号包裹标识符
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
//        if (dialect == DBDialect.OPENGAUSS) {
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
    public static String dropRoutineSql(String schema, String name, List<OpenGaussRoutineParam> params, boolean procedure) {
        List<String> args = new ArrayList<>();
        if (params != null) {
            for (OpenGaussRoutineParam param : params) {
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
                + DBUtil.wrap(schema, name, DBDialect.OPENGAUSS)
                + "(" + String.join(", ", args) + ");";
    }

    /**
     * 初始化主键
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 主键
     */
    public static OpenGaussRecordPrimaryKey initPrimaryKey(DBColumns<OpenGaussColumn> columns, OpenGaussRecord record) {
        if (CollectionUtil.isEmpty(columns)) {
            return null;
        }
        OpenGaussColumn column = CollectionUtil.getFirst(columns.primaryKeys());
        if (column == null) {
            return null;
        }
        OpenGaussRecordPrimaryKey pk = new OpenGaussRecordPrimaryKey();
        pk.init(column, record);
        return pk;
    }

    /**
     * 对表进行排序，被外键引用的父表排在前面，子表排在后面
     *
     * @param tables   表列表
     * @param dbClient OpenGauss客户端
     * @param handler  数据处理器
     * @throws InterruptedException 中断异常
     */
    public static void sortTablesInHandler(List<OpenGaussTable> tables, ShellOpenGaussClient dbClient, DataHandler handler) throws InterruptedException {
        if (CollectionUtil.isEmpty(tables)) {
            return;
        }
        // 表名 -> 表对象映射
        Map<String, OpenGaussTable> tableMap = tables.stream()
                .collect(Collectors.toMap(OpenGaussTable::getName, t -> t, (a, b) -> a));
        Set<String> tableNames = tableMap.keySet();
        Map<String, Integer> tableIndex = new HashMap<>();
        for (int i = 0; i < tables.size(); i++) {
            tableIndex.putIfAbsent(tables.get(i).getName(), i);
        }

        // 邻接表: 父表 -> 依赖它的子表集合
        Map<String, Set<String>> dependents = new HashMap<>();
        // 每个表的入度（被引用次数）
        Map<String, Integer> inDegree = new HashMap<>();
        for (OpenGaussTable table : tables) {
            inDegree.putIfAbsent(table.getName(), 0);
            dependents.putIfAbsent(table.getName(), new LinkedHashSet<>());
        }

        // 查询外键，构建依赖图：子表 -> 父表（子表依赖父表）
        // 查询有外键的表名称
        List<String> fTables = dbClient.selectForeignKeyTables(null, tables.getFirst().getSchema());
        for (OpenGaussTable table : tables) {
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
        for (OpenGaussTable table : tables) {
            if (inDegree.get(table.getName()) == 0 && queued.add(table.getName())) {
                queue.add(table.getName());
            }
        }

        List<OpenGaussTable> sorted = new ArrayList<>(tables.size());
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
            Set<String> sortedNames = sorted.stream().map(OpenGaussTable::getName).collect(Collectors.toSet());
            for (OpenGaussTable table : tables) {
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
    public static void sortTablesByCallback(ShellOpenGaussClient dbClient, List<OpenGaussTable> tables, ExceptionConsumer<OpenGaussTable> callback) throws Exception {
        if (CollectionUtil.isEmpty(tables)) {
            return;
        }
        String schema = tables.getFirst().getSchema();
        // 有外键的表名称
        Set<String> fTables = new HashSet<>(dbClient.selectForeignKeyTables(null, schema));
        // 表名 -> 表对象映射
        Map<String, OpenGaussTable> tableMap = tables.stream()
                .collect(Collectors.toMap(OpenGaussTable::getName, t -> t, (a, b) -> a));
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
    private static void doSortTablesByCallback(ShellOpenGaussClient dbClient, String schema, Set<String> fTables, Map<String, OpenGaussTable> tableMap, List<OpenGaussTable> tables, Set<String> handles, ExceptionConsumer<OpenGaussTable> callback) throws Exception {
        for (OpenGaussTable table : tables) {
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
                List<OpenGaussTable> parents = new ArrayList<>();
                for (String parent : dbClient.selectParentTables(dbClient.table(null, schema, tName))) {
                    OpenGaussTable parentTable = tableMap.get(parent);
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
     * 只处理字符串、注释、双引号标识符之外的模式限定，避免改坏数据值；
     * 额外的，{@code 'demo.seq'::regclass} 这类列默认值中的字符串字面量会按 regclass 引用重写模式。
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
                int literalEnd = Math.min(end, len);
                if (literalEnd > i + 1 && sql.charAt(literalEnd - 1) == '\'' && followedByRegclassCast(sql, literalEnd)) {
                    String literal = sql.substring(i + 1, literalEnd - 1);
                    String rewritten = rewriteRegclassLiteral(literal, source, target);
                    result.append('\'').append(rewritten).append('\'');
                } else {
                    result.append(sql, i, literalEnd);
                }
                i = literalEnd;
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
     * 判断指定位置之后是否是 regclass 类型转换（{@code ::regclass} 或 {@code ::pg_catalog.regclass}）
     *
     * @param sql   SQL
     * @param index 位置
     * @return 结果
     */
    private static boolean followedByRegclassCast(String sql, int index) {
        int i = index;
        while (i < sql.length() && Character.isWhitespace(sql.charAt(i))) {
            i++;
        }
        if (i + 1 >= sql.length() || sql.charAt(i) != ':' || sql.charAt(i + 1) != ':') {
            return false;
        }
        i += 2;
        while (i < sql.length() && Character.isWhitespace(sql.charAt(i))) {
            i++;
        }
        int start = i;
        while (i < sql.length()) {
            char c = sql.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_' && c != '.') {
                break;
            }
            i++;
        }
        String type = sql.substring(start, i);
        return "regclass".equalsIgnoreCase(type) || "pg_catalog.regclass".equalsIgnoreCase(type);
    }

    /**
     * 重写 regclass 字面量中的模式限定，例如 {@code demo.seq_demo}、{@code "demo".seq_demo}。
     * 模式名不匹配时原样返回。
     *
     * @param literal 字面量内容（不含外层单引号）
     * @param source  源模式
     * @param target  目标模式
     * @return 重写后的字面量内容
     */
    private static String rewriteRegclassLiteral(String literal, String source, String target) {
        int len = literal.length();
        int i = 0;
        while (i < len && Character.isWhitespace(literal.charAt(i))) {
            i++;
        }
        if (i >= len) {
            return literal;
        }
        String quotedTarget = "\"" + target.replace("\"", "\"\"") + "\"";
        int end;
        if (literal.charAt(i) == '"') {
            StringBuilder name = new StringBuilder();
            end = i + 1;
            boolean closed = false;
            while (end < len) {
                char c = literal.charAt(end);
                if (c == '"') {
                    if (end + 1 < len && literal.charAt(end + 1) == '"') {
                        name.append('"');
                        end += 2;
                        continue;
                    }
                    end++;
                    closed = true;
                    break;
                }
                name.append(c);
                end++;
            }
            if (!closed || !name.toString().equals(source)) {
                return literal;
            }
        } else {
            end = i;
            while (end < len) {
                char c = literal.charAt(end);
                if (!Character.isLetterOrDigit(c) && c != '_' && c != '$') {
                    break;
                }
                end++;
            }
            if (end == i || !literal.substring(i, end).equalsIgnoreCase(source)) {
                return literal;
            }
        }
        int dot = end;
        while (dot < len && Character.isWhitespace(literal.charAt(dot))) {
            dot++;
        }
        if (dot >= len || literal.charAt(dot) != '.') {
            return literal;
        }
        return literal.substring(0, i) + quotedTarget + literal.substring(dot);
    }

    /**
     * 判断SQL语句是否为存储过程（PROCEDURE）定义，忽略前导空白与注释。
     *
     * @param sql SQL
     * @return 是否为过程定义
     */
    public static boolean isProcedureDefinition(CharSequence sql) {
        if (sql == null || sql.length() == 0) {
            return false;
        }
        return PROCEDURE_DEFINITION_PATTERN.matcher(sql).lookingAt();
    }

    /**
     * 查找SQL语句结束符位置。
     *
     * <p>普通语句以顶层分号结束；扫描时忽略字符串、双引号标识符、行注释、块注释以及
     * {@code $$}（或 {@code $tag$}）引用内容。</p>
     * <p>openGauss 存储过程（PROCEDURE）的过程体通常不使用 {@code $$} 引用，
     * 过程体内分号不能作为语句结束符，需以单独一行的 {@code /} 作为结束；若过程体使用
     * {@code $$} 引用，则仍在顶层分号处结束。</p>
     *
     * @param sql SQL
     * @return 结束符位置，未结束返回-1
     */
    public static int indexOfStatementEnd(CharSequence sql) {
        if (sql == null) {
            return -1;
        }
        int len = sql.length();
        boolean procedure = isProcedureDefinition(sql);
        int state = 0; // 0普通 1单引号 2双引号 3$$引用 4行注释 5块注释
        String dollarTag = null;
        boolean quotedBodyClosed = false;
        for (int i = 0; i < len; ) {
            char c = sql.charAt(i);
            switch (state) {
                case 0 -> {
                    if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-') {
                        state = 4;
                        i += 2;
                    } else if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*') {
                        state = 5;
                        i += 2;
                    } else if (procedure && c == '/' && isSlashTerminatorLine(sql, i)) {
                        return i;
                    } else if (c == '\'') {
                        state = 1;
                        i++;
                    } else if (c == '"') {
                        state = 2;
                        i++;
                    } else if (c == '$') {
                        dollarTag = readDollarTag(sql, i);
                        if (dollarTag == null) {
                            i++;
                        } else {
                            state = 3;
                            i += dollarTag.length();
                        }
                    } else if (c == ';') {
                        if (!procedure || quotedBodyClosed) {
                            return i;
                        }
                        i++;
                    } else {
                        i++;
                    }
                }
                case 1 -> {
                    if (c == '\'') {
                        if (i + 1 < len && sql.charAt(i + 1) == '\'') {
                            i += 2;
                        } else {
                            state = 0;
                            i++;
                        }
                    } else {
                        i++;
                    }
                }
                case 2 -> {
                    if (c == '"') {
                        if (i + 1 < len && sql.charAt(i + 1) == '"') {
                            i += 2;
                        } else {
                            state = 0;
                            i++;
                        }
                    } else {
                        i++;
                    }
                }
                case 3 -> {
                    if (sql.charAt(i) == '$' && startsWith(sql, dollarTag, i)) {
                        i += dollarTag.length();
                        dollarTag = null;
                        state = 0;
                        quotedBodyClosed = true;
                    } else {
                        i++;
                    }
                }
                case 4 -> {
                    if (c == '\n') {
                        state = 0;
                    }
                    i++;
                }
                case 5 -> {
                    if (c == '*' && i + 1 < len && sql.charAt(i + 1) == '/') {
                        state = 0;
                        i += 2;
                    } else {
                        i++;
                    }
                }
            }
        }
        return -1;
    }

    /**
     * 判断指定位置是否是一行中唯一的语句结束符 {@code /}（允许前后空白）。
     *
     * @param sql   SQL
     * @param index 位置
     * @return 结果
     */
    public static boolean isSlashTerminatorLine(CharSequence sql, int index) {
        int len = sql.length();
        if (index < 0 || index >= len || sql.charAt(index) != '/') {
            return false;
        }
        int i = index - 1;
        while (i >= 0 && (sql.charAt(i) == ' ' || sql.charAt(i) == '\t' || sql.charAt(i) == '\r')) {
            i--;
        }
        if (i >= 0 && sql.charAt(i) != '\n') {
            return false;
        }
        int j = index + 1;
        while (j < len && (sql.charAt(j) == ' ' || sql.charAt(j) == '\t' || sql.charAt(j) == '\r')) {
            j++;
        }
        // 兼容旧版本EasyShell转储生成的“/;”形式
        if (j < len && sql.charAt(j) == ';') {
            j++;
            while (j < len && (sql.charAt(j) == ' ' || sql.charAt(j) == '\t' || sql.charAt(j) == '\r')) {
                j++;
            }
        }
        return j >= len || sql.charAt(j) == '\n';
    }

    /**
     * 查找过程定义结束的单独一行 {@code /} 的位置。
     *
     * @param sql  SQL
     * @param from 起始位置
     * @return 位置，未找到返回-1
     */
    public static int indexOfProcedureTerminator(CharSequence sql, int from) {
        int len = sql.length();
        int state = 0; // 同 indexOfStatementEnd
        String dollarTag = null;
        for (int i = Math.max(from, 0); i < len; ) {
            char c = sql.charAt(i);
            switch (state) {
                case 0 -> {
                    if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-') {
                        state = 4;
                        i += 2;
                    } else if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*') {
                        state = 5;
                        i += 2;
                    } else if (c == '/' && isSlashTerminatorLine(sql, i)) {
                        return i;
                    } else if (c == '\'') {
                        state = 1;
                        i++;
                    } else if (c == '"') {
                        state = 2;
                        i++;
                    } else if (c == '$') {
                        dollarTag = readDollarTag(sql, i);
                        if (dollarTag == null) {
                            i++;
                        } else {
                            state = 3;
                            i += dollarTag.length();
                        }
                    } else {
                        i++;
                    }
                }
                case 1 -> {
                    if (c == '\'') {
                        if (i + 1 < len && sql.charAt(i + 1) == '\'') {
                            i += 2;
                        } else {
                            state = 0;
                            i++;
                        }
                    } else {
                        i++;
                    }
                }
                case 2 -> {
                    if (c == '"') {
                        if (i + 1 < len && sql.charAt(i + 1) == '"') {
                            i += 2;
                        } else {
                            state = 0;
                            i++;
                        }
                    } else {
                        i++;
                    }
                }
                case 3 -> {
                    if (sql.charAt(i) == '$' && startsWith(sql, dollarTag, i)) {
                        i += dollarTag.length();
                        dollarTag = null;
                        state = 0;
                    } else {
                        i++;
                    }
                }
                case 4 -> {
                    if (c == '\n') {
                        state = 0;
                    }
                    i++;
                }
                case 5 -> {
                    if (c == '*' && i + 1 < len && sql.charAt(i + 1) == '/') {
                        state = 0;
                        i += 2;
                    } else {
                        i++;
                    }
                }
            }
        }
        return -1;
    }

    /**
     * 读取$$引用标签
     *
     * @param sql   sql内容
     * @param index 起始位置
     * @return 标签，非$$引用返回null
     */
    private static String readDollarTag(CharSequence sql, int index) {
        int next = -1;
        for (int i = index + 1; i < sql.length(); i++) {
            if (sql.charAt(i) == '$') {
                next = i;
                break;
            }
        }
        if (next < 0) {
            return null;
        }
        String tag = sql.subSequence(index, next + 1).toString();
        if (tag.length() == 2) {
            return tag;
        }
        String name = tag.substring(1, tag.length() - 1);
        return name.matches("[A-Za-z_][A-Za-z0-9_]*") ? tag : null;
    }

    /**
     * 判断字符串指定位置是否以目标内容开头
     *
     * @param sql    sql内容
     * @param target 目标内容
     * @param index  起始位置
     * @return 结果
     */
    private static boolean startsWith(CharSequence sql, String target, int index) {
        if (target == null || index + target.length() > sql.length()) {
            return false;
        }
        for (int i = 0; i < target.length(); i++) {
            if (sql.charAt(index + i) != target.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 移除 SQL 中指定模式名前缀，保留对象名。
     * 带双引号的形式严格按大小写匹配；不带引号的形式按 OpenGauss 的标识符折叠规则忽略大小写匹配。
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

        // 2) 不带引号：schema.（OpenGauss会把未加引号的标识符折叠为小写，因此忽略大小写匹配）
        //    - 前一个字符不能是标识符字符 / $ / 双引号 / 点（Unicode 感知，兼容中文标识符）
        //    - 后一个字符不能是标识符字符 / $（防止 a1. / ab. 误伤）
        String unquoted = "(?<![\\p{L}\\p{N}_$.])" + q + "(?![\\p{L}\\p{N}_$])\\.";

        String result = sql.replaceAll(quoted, "");
        result = Pattern.compile(unquoted, Pattern.CASE_INSENSITIVE).matcher(result).replaceAll("");
        return result;
    }
}
