package cn.oyzh.easyshell.util.firebird;

import cn.oyzh.common.function.ExceptionConsumer;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordPrimaryKey;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.fx.db.data.handler.DataHandler;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import cn.oyzh.easyshell.firebird.object.FirebirdForeignKey;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;

/**
 * db工具类
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdUtil {
/**
 * 私有构造，禁止实例化
 */
private ShellFirebirdUtil() {
}

//    public static boolean ENABLE_PRINT_METADATA = true;

    /**
     * 是否内部库
     *
     * @param dbName 数据库名称
     * @return 结果
     */
    public static boolean isInternalDatabase(String dbName) {
        return StringUtil.equalsAnyIgnoreCase(dbName, "SYS", "SYSDBA", "SYSSSO", "SYSAUDITOR", "CTISYS");
    }

//    /**
//     * 检查表类型
//     *
//     * @param resultSet 结果集
//     * @param dbName    数据库名称
//     * @return 结果
//     * @throws SQLException 异常
//     */
//    public static boolean checkTableType(ResultSet resultSet, String dbName) throws SQLException {
//        String tableCat = resultSet.getString("TABLE_CAT");
//        String tableType = resultSet.getString("TABLE_TYPE");
//        return StringUtil.equalsIgnoreCase(tableCat, dbName) && !StringUtil.equalsIgnoreCase("VIEW", tableType);
//    }
//
//    /**
//     * 检查视图类型
//     *
//     * @param resultSet 结果集
//     * @param dbName    数据库名称
//     * @return 结果
//     * @throws SQLException 异常
//     */
//    public static boolean checkViewType(ResultSet resultSet, String dbName) throws SQLException {
//        String tableCat = resultSet.getString("TABLE_CAT");
//        String tableType = resultSet.getString("TABLE_TYPE");
//        return StringUtil.equalsIgnoreCase(tableCat, dbName) && StringUtil.equalsIgnoreCase("VIEW", tableType);
//    }
//
//    /**
//     * 检查数据库是否相同
//     *
//     * @param resultSet 结果集
//     * @param dbName    数据库名称
//     * @return 结果
//     * @throws SQLException 异常
//     */
//    public static boolean checkTableCat(ResultSet resultSet, String dbName, String tableName) throws SQLException {
//        String tableCat = resultSet.getString("TABLE_CAT");
//        String tableName1 = resultSet.getString("TABLE_NAME");
//        return Objects.equals(tableCat, dbName) && Objects.equals(tableName1, tableName);
//    }

//    /**
//     * 检查数据库是否相同
//     *
//     * @param resultSet 结果集
//     * @param dbName    数据库名称
//     * @return 结果
//     * @throws SQLException 异常
//     */
//    @Deprecated
//    public static boolean checkProcedureType(ResultSet resultSet, String dbName) throws SQLException {
//        String tableCat = resultSet.getString("PROCEDURE_CAT");
//        String type = resultSet.getString("PROCEDURE_TYPE");
//        return StringUtil.equals(tableCat, dbName) && "1".equals(type);
//    }
//
//    /**
//     * 检查数据库是否相同
//     *
//     * @param resultSet 结果集
//     * @param dbName    数据库名称
//     * @return 结果
//     * @throws SQLException 异常
//     */
//    @Deprecated
//    public static boolean checkFunctionType(ResultSet resultSet, String dbName) throws SQLException {
//        String functionCat = resultSet.getString("FUNCTION_CAT");
//        String type = resultSet.getString("FUNCTION_TYPE");
//        return StringUtil.equalsIgnoreCase(functionCat, dbName) && "1".equals(type);
//    }
//
//    /**
//     * 检查数据库是否相同
//     *
//     * @param resultSet 结果集
//     * @param dbName    数据库名称
//     * @return 结果
//     * @throws SQLException 异常
//     */
//    public static boolean checkFunctionType(ResultSet resultSet, String dbName, String schema) throws SQLException {
//        String functionCat = resultSet.getString("FUNCTION_CAT");
//        if (!StringUtil.equalsIgnoreCase(functionCat, dbName)) {
//            return false;
//        }
//        if (schema == null) {
//            return true;
//        }
//        String functionSchem = resultSet.getString("FUNCTION_SCHEM");
//        if (functionSchem != null) {
//            return StringUtil.equalsIgnoreCase(functionSchem, schema);
//        }
//        return true;
//    }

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
//     * 打印sql
//     *
//     * @param sql sql语句
//     */
//    public static void printSql(String sql) {
//        JulLog.info("\n" + sql);
//        // JulLog.info("printSql======================>");
//    }
//
//    /**
//     * 打印sql
//     *
//     * @param sqlList sql列表
//     */
//    public static void printSql(List<String> sqlList) {
//        JulLog.info("\n" + Arrays.toString(sqlList.toArray()));
//        // JulLog.info("printSql======================>");
//    }

//    /**
//     * 打印数据
//     *
//     * @param data 数据
//     */
//    public static void printData(DBRecordData data) {
//        if (data != null) {
//            for (Map.Entry<FirebirdColumn, Object> entry : data.entries()) {
//                JulLog.info(entry.getKey().getName() + "=" + entry.getValue());
//            }
//            JulLog.info("printData======================>");
//        }
//    }
//
//    /**
//     * 打印信息
//     *
//     * @param sql  sql
//     * @param data 数据
//     */
//    public static void printInfo(String sql, DBRecordData data) {
//        DBUtil.printSql(sql);
//        printData(data);
//    }

    // @Deprecated
    // public static String wrap(String name) {
    //     if (name == null) {
    //         return "";
    //     }
    //     StringBuilder builder = new StringBuilder();
    //     if (!name.startsWith("`")) {
    //         builder.append("`");
    //     }
    //     builder.append(name);
    //     if (!name.endsWith("`")) {
    //         builder.append("`");
    //     }
    //     return builder.toString();
    // }

//    public static String wrap(String name, DBDialect dialect) {
//        StringBuilder builder = new StringBuilder();
//        if (dialect == DBDialect.FIREBIRD) {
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

//    public static String wrap(String dbName, String tableName, DBDialect dialect) {
//        return wrap(dbName, dialect) + "." + wrap(tableName, dialect);
//    }
//
//    public static Object wrapData(Object val,DBDialect dialect) {
//        if (val == null) {
//            return null;
//        }
//        if (val instanceof Number) {
//            return val;
//        }
//        if(dialect==DBDialect.FIREBIRD) {
//
//            if (val instanceof CharSequence v) {
//                String v1 = v.toString();
//                if (v1.isEmpty()) {
//                    return "''";
//                }
//                if (!v1.startsWith("'") && !v1.startsWith("\"")) {
//                    v1 = "'" + v1;
//                }
//                if (!v1.endsWith("'") && !v1.endsWith("\"")) {
//                    v1 = v1 + "'";
//                }
//                return v1;
//            }
//            if (val instanceof LocalDateTime) {
//                return "'" + val + "'";
//            }
//        }
//        return val;
//    }
//
//    public static Object unwrapData(Object val,DBDialect dialect) {
//        if (val == null) {
//            return null;
//        }
//        if(dialect==DBDialect.FIREBIRD) {
//            if (val instanceof CharSequence v) {
//                String v1 = v.toString();
//                if (v1.isEmpty()) {
//                    return null;
//                }
//                if (v1.startsWith("'") || v1.startsWith("\"")) {
//                    v1 = v1.substring(1);
//                }
//                if (v1.endsWith("'") || v1.endsWith("\"")) {
//                    v1 = v1.substring(0, v1.length() - 1);
//                }
//                return v1;
//            }
//        }
//        return val;
//    }

//    public static void setVal(PreparedStatement statement, Object val, int index) throws SQLException {
//        if (val == null) {
//            statement.setNull(index, Types.NULL);
//            //            statement.setObject(index, null);
//        } else if (val instanceof byte[] x) {
//            statement.setBytes(index, x);
//        } else if (val instanceof Boolean x) {
//            statement.setBoolean(index, x);
//        } else if (val instanceof Byte x) {
//            statement.setByte(index, x);
//        } else if (val instanceof Short x) {
//            statement.setShort(index, x);
//        } else if (val instanceof Integer x) {
//            statement.setInt(index, x);
//        } else if (val instanceof Long x) {
//            statement.setLong(index, x);
//        } else if (val instanceof Float x) {
//            statement.setFloat(index, x);
//        } else if (val instanceof Double x) {
//            statement.setDouble(index, x);
//        } else if (val instanceof CharSequence x) {
//            statement.setString(index, x.toString());
//        } else if (val instanceof Date x) {
//            statement.setDate(index, x);
//        } else if (val instanceof Timestamp x) {
//            statement.setTimestamp(index, x);
//        } else if (val instanceof java.util.Date x) {
//            statement.setDate(index, new Date(x.getTime()));
//        } else if (val instanceof LocalDate x) {
//            statement.setDate(index, Date.valueOf(x));
//        } else if (val instanceof LocalDateTime x) {
//            statement.setTimestamp(index, Timestamp.valueOf(x));
//        } else if (val instanceof Object x) {
//            statement.setObject(index, x);
//        }
//    }
//
//    public static boolean isSameVal(Object val, Object nVal) {
//        if (val == nVal) {
//            return true;
//        }
//        if (Objects.equals(val, nVal)) {
//            return true;
//        }
//        if (val instanceof Number n1 && nVal instanceof Number n2) {
//            if (n1.doubleValue() == n2.doubleValue()) {
//                return true;
//            }
//        }
//        if (val instanceof byte[] b1 && nVal instanceof byte[] b2) {
//            if (StringUtil.equals(new String(b1), new String(b2))) {
//                return true;
//            }
//        }
//        return false;
//    }
//
//    public static void rollback(Connection connection) {
//        try {
//            if (connection != null && !connection.getAutoCommit()) {
//                connection.rollback();
//            }
//        } catch (SQLException ex) {
//            throw new DBException(ex);
//        }
//    }
//
//    public static int executeUpdate(PreparedStatement statement) throws SQLException {
//        int result = statement.executeUpdate();
//        statement.close();
//        return result;
//    }
//
//    public static void close(AutoCloseable o) throws Exception {
//        if (o instanceof ResultSet resultSet) {
//            resultSet.close();
//        } else if (o instanceof Statement statement) {
//            statement.close();
//        } else if (o instanceof Connection connection) {
//            connection.close();
//        } else if (o != null) {
//            o.close();
//        }
//    }
//
//    /**
//     * 生成索引名称
//     *
//     * @return 索引名称
//     */
//    public static String genIndexName() {
//        return "index_" + UUIDUtil.uuidSimple().substring(0, 5);
//    }
//
//    /**
//     * 生成检查名称
//     *
//     * @return 检查名称
//     */
//    public static String genCheckName() {
//        return "check_" + UUIDUtil.uuidSimple().substring(0, 5);
//    }
//
//    /**
//     * 生成触发器名称
//     *
//     * @return 触发器名称
//     */
//    public static String genTriggerName() {
//        return "trigger_" + UUIDUtil.uuidSimple().substring(0, 5);
//    }
//
//    /**
//     * 生成外键名称
//     *
//     * @return 外键名称
//     */
//    public static String genForeignKeyName() {
//        return "fk_" + UUIDUtil.uuidSimple().substring(0, 5);
//    }
//
//    /**
//     * 生成复制名称
//     *
//     * @return 复制名称
//     */
//    public static String genCopyName() {
//        return "_copy_" + UUIDUtil.uuidSimple().substring(0, 5);
//    }
//
//    /**
//     * 生成克隆名称
//     *
//     * @return 复制名称
//     */
//    public static String genCloneName() {
//        return "_clone_" + UUIDUtil.uuidSimple().substring(0, 5);
//    }

//    /**
//     * 转换为插入参数
//     *
//     * @param columns 字段列表
//     * @param record  记录
//     */
//    public static DBRecordInsertParam<?> toInsertRecordParam(DBColumns<FirebirdColumn> columns, FirebirdRecord record) {
//        FirebirdColumn column = columns.getFirst();
//        FirebirdRecordData recordData = record.getRecordData();
//        FirebirdRecordPrimaryKey primaryKey = initPrimaryKey(columns, record);
//        DBRecordInsertParam<?> insertRecordParam = new DBRecordInsertParam<>();
//        insertRecordParam.setRecord(recordData);
//        insertRecordParam.setPrimaryKey(primaryKey);
//        insertRecordParam.setDbName(column.getDbName());
//        insertRecordParam.setTableName(column.getTableName());
//        return insertRecordParam;
//    }

    /**
     * 初始化主键
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 主键
     */
    public static FirebirdRecordPrimaryKey initPrimaryKey(DBColumns<FirebirdColumn> columns, FirebirdRecord record) {
        if (CollectionUtil.isEmpty(columns)) {
            return null;
        }
        FirebirdColumn column = CollectionUtil.getFirst(columns.primaryKeys());
        if (column == null) {
            return null;
        }
        FirebirdRecordPrimaryKey pk = new FirebirdRecordPrimaryKey();
        pk.init(column, record);
        return pk;
    }

    ///**
    // * 移除注释
    // *
    // * @param sql sql
    // * @return 结果
    // */
    //public static String removeComment(String sql) {
    //    StringBuilder builder = new StringBuilder();
    //    AtomicBoolean commentFlag = new AtomicBoolean(false);
    //    sql.lines().forEach(line -> {
    //        // 单行注释1
    //        if (line.stripLeading().startsWith("-- ")) {
    //            return;
    //        }
    //        // 单行注释2
    //        if (line.stripLeading().startsWith("#")) {
    //            return;
    //        }
    //        // 多行注释开始
    //        if (line.stripLeading().startsWith("/*")) {
    //            commentFlag.set(true);
    //        }
    //        // 多行注释结束
    //        if (line.stripTrailing().endsWith("*/")) {
    //            commentFlag.set(false);
    //            return;
    //        }
    //        // 正常行
    //        if (!commentFlag.get() && StringUtil.isNotBlank(line)) {
    //            builder.append(line).append("\n");
    //        }
    //    });
    //    return builder.toString();
    //}

    ///**
    // * 是否查询全部字段
    // *
    // * @param sql sql
    // * @return 结果
    // */
    //public static boolean isFullColumn(String sql) {
    //    sql = removeComment(sql);
    //    // druid无法解析这些语句，直接返回
    //    if (StringUtil.startWithAnyIgnoreCase(sql,
    //            "SHOW VARIABLES LIKE",
    //            "SHOW CREATE EVENT"
    //    )) {
    //        return false;
    //    }
    //    DbType dbType = DbType.dm;
    //    List<SQLStatement> sqlStatements = SQLUtils.parseStatements(sql, dbType, SQLParserFeature.SkipComments);
    //    SQLStatement statement = sqlStatements.getFirst();
    //    SchemaStatVisitor visitor = new SchemaStatVisitor(dbType);
    //    statement.accept(visitor);
    //    Collection<TableStat.Column> columns = visitor.getColumns();
    //    if (CollectionUtil.isNotEmpty(columns)) {
    //        for (TableStat.Column column : columns) {
    //            if (StringUtil.equals("*", column.getName())) {
    //                return true;
    //            }
    //        }
    //    }
    //    return false;
    //}

    /**
     * 对表进行排序，被外键引用的父表排在前面，子表排在后面
     *
     * @param tables   表列表
     * @param dbClient 达梦客户端
     * @param handler  数据处理器
     * @throws InterruptedException 中断异常
     */
    public static void sortTablesInHandler(List<FirebirdTable> tables, ShellFirebirdClient dbClient, DataHandler handler) throws InterruptedException {
        if (CollectionUtil.isEmpty(tables)) {
            return;
        }
        // 表名 -> 表对象映射
        Map<String, FirebirdTable> tableMap = tables.stream()
                .collect(Collectors.toMap(FirebirdTable::getName, t -> t, (a, b) -> a));
        Set<String> tableNames = tableMap.keySet();
        Map<String, Integer> tableIndex = new HashMap<>();
        for (int i = 0; i < tables.size(); i++) {
            tableIndex.putIfAbsent(tables.get(i).getName(), i);
        }

        // 邻接表: 父表 -> 依赖它的子表集合
        Map<String, Set<String>> dependents = new HashMap<>();
        // 每个表的入度（被引用次数）
        Map<String, Integer> inDegree = new HashMap<>();
        for (FirebirdTable table : tables) {
            inDegree.putIfAbsent(table.getName(), 0);
            dependents.putIfAbsent(table.getName(), new LinkedHashSet<>());
        }

        // 查询外键，构建依赖图：子表 -> 父表（子表依赖父表）
        // 查询有外键的表名称
        // 修复：selectForeignKeyTables 签名为 (database, schema)，达梦实现只消费第二个参数 schema
        //（connection(null, schema) + setString(1, schema)）。旧调用把 schema 传给 database、schema 传 null，
        // 导致按 OWNER = NULL 查不到任何外键表，fTables 恒空、拓扑排序失效，转储文件退回原始字典序，
        // 子表（如 object_test/orders）先于父表（如 t1/users）建表，运行转储 SQL 时报「被引用表不存在」。
        // 与 sortTablesByCallback、DB2/PG/SQLServer 同路径保持一致：库名传 null、模式名传第二个参数。
        // List<String> fTables = dbClient.selectForeignKeyTables(tables.getFirst().getSchema(), null);
        List<String> fTables = dbClient.selectForeignKeyTables(null, tables.getFirst().getSchema());
        for (FirebirdTable table : tables) {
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
        for (FirebirdTable table : tables) {
            if (inDegree.get(table.getName()) == 0 && queued.add(table.getName())) {
                queue.add(table.getName());
            }
        }

        List<FirebirdTable> sorted = new ArrayList<>(tables.size());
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
            Set<String> sortedNames = sorted.stream().map(FirebirdTable::getName).collect(Collectors.toSet());
            for (FirebirdTable table : tables) {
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
    public static void sortTablesByCallback(ShellFirebirdClient dbClient, List<FirebirdTable> tables, ExceptionConsumer<FirebirdTable> callback) throws Exception {
        if (CollectionUtil.isEmpty(tables)) {
            return;
        }
        String schema = tables.getFirst().getSchema();
        // 有外键的表名称
        Set<String> fTables = new HashSet<>(dbClient.selectForeignKeyTables(null, schema));
        // 表名 -> 表对象映射
        Map<String, FirebirdTable> tableMap = tables.stream()
                .collect(Collectors.toMap(FirebirdTable::getName, t -> t, (a, b) -> a));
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
    private static void doSortTablesByCallback(ShellFirebirdClient dbClient, String schema, Set<String> fTables, Map<String, FirebirdTable> tableMap, List<FirebirdTable> tables, Set<String> handles, ExceptionConsumer<FirebirdTable> callback) throws Exception {
        for (FirebirdTable table : tables) {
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
                List<FirebirdTable> parents = new ArrayList<>();
                for (String parent : dbClient.selectParentTables(dbClient.table(null, schema, tName))) {
                    FirebirdTable parentTable = tableMap.get(parent);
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
     * 移除 SQL 中指定模式名前缀，保留对象名。
     * 严格大小写、不容忍空白字符。
     * 例如（schema = "a"）：
     *   CREATE TABLE "a"."t" (...)      -> CREATE TABLE "t" (...)
     *   ALTER TABLE "a"."c" ... REFERENCES "a"."p" -> ... REFERENCES "p"
     *   CREATE TABLE a.t (...)          -> CREATE TABLE t (...)   （无引号形式）
     * 而 "A"."t"、a1.t、x.a.t、列名 "a" 均不会被误伤。
     *
     * @param sql    原始 SQL
     * @param schema 模式名（不带引号，大小写需与 DDL 中完全一致，例如 a）
     * @return 处理后的 SQL
     */
    /**
     * 归一化达梦序列 CREATE DDL，使边界与当前值一致，避免导入/传输时报
     * {@code -3605 MINVALUE 不能大于当前值/MAXVALUE不能小于当前值}。
     *
     * <p>达梦用内部已发放值校验 MIN/MAX，而 DBMS_METADATA.GET_DDL 回读的
     * {@code START WITH} 是定义初值；当序列被 ALTER CURRENT VALUE、CYCLE 回绕或
     * CACHE 预取后，初值可能落在 {@code [MINVALUE, MAXVALUE]} 之外或与边界相等，
     * 原样回放即失败（与达梦 dexp/dimp 已知问题同类）。本方法只调整冲突的边界：
     * START WITH 小于等于 MINVALUE 时把 MINVALUE 降到 START WITH - 1，大于等于
     * MAXVALUE 时把 MAXVALUE 升到 START WITH + 1，保证严格间隔；其余选项
     * （CYCLE/CACHE/ORDER/INCREMENT 等）原样保留。无 START WITH 或无法解析关键数字
     * 时原样返回，交由数据库给出原始错误。</p>
     *
     * @param ddl 原始 CREATE SEQUENCE SQL
     * @return 边界与当前值一致的 SQL
     */
    public static String normalizeSequenceCreateDdl(String ddl) {
        if (StringUtil.isEmpty(ddl)) {
            return ddl;
        }
        String startWith = readSequenceOption(ddl, "(?i)\\bSTART\\s+WITH\\s+(-?\\d+)");
        if (startWith == null) {
            return ddl;
        }
        BigInteger start;
        try {
            start = new BigInteger(startWith);
        } catch (NumberFormatException ex) {
            return ddl;
        }
        String result = ddl;
        String minValue = readSequenceOption(result, "(?i)\\bMINVALUE\\s+(-?\\d+)");
        if (minValue != null) {
            BigInteger min = parseSequenceBounds(minValue);
            if (min != null && start.compareTo(min) <= 0) {
                result = replaceSequenceOption(result, "(?i)(\\bMINVALUE\\s+)(-?\\d+)",
                        start.subtract(BigInteger.ONE).toString());
            }
        }
        String maxValue = readSequenceOption(result, "(?i)\\bMAXVALUE\\s+(-?\\d+)");
        if (maxValue != null) {
            BigInteger max = parseSequenceBounds(maxValue);
            if (max != null && start.compareTo(max) >= 0) {
                result = replaceSequenceOption(result, "(?i)(\\bMAXVALUE\\s+)(-?\\d+)",
                        start.add(BigInteger.ONE).toString());
            }
        }
        return result;
    }

    /**
     * 读取序列 DDL 中某个数值选项的值
     *
     * @param ddl     DDL
     * @param pattern 匹配模式（第一个捕获组为数值）
     * @return 数值文本，未匹配返回 null
     */
    private static String readSequenceOption(String ddl, String pattern) {
        Matcher matcher = Pattern.compile(pattern).matcher(ddl);
        return matcher.find() ? matcher.group(1) : null;
    }

    /**
     * 安全解析序列边界数字
     *
     * @param value 数值文本
     * @return BigInteger，无法解析返回 null
     */
    private static BigInteger parseSequenceBounds(String value) {
        try {
            return new BigInteger(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 替换序列 DDL 中某个数值选项的值，保留选项关键字与空白
     *
     * @param ddl         DDL
     * @param pattern     匹配模式（第一组为关键字、第二组为数值）
     * @param replacement 新数值
     * @return 替换后的 DDL
     */
    private static String replaceSequenceOption(String ddl, String pattern, String replacement) {
        Matcher matcher = Pattern.compile(pattern).matcher(ddl);
        if (!matcher.find()) {
            return ddl;
        }
        return ddl.substring(0, matcher.start(2)) + replacement + ddl.substring(matcher.end(2));
    }

    /**
     * 判定达梦索引名是否由系统为约束自动生成。
     *
     * <p>达梦为主键/唯一/外键约束自动创建的索引统一命名为 {@code INDEX} + 数字序号
     * （如 {@code INDEX33564036}，对应 {@code ALL_INDEXES.GENERATED='Y'} 或约束 INDEX_NAME）。
     * 这类索引随建表语句一并生成，且名字在每次建表时重新分配；达梦禁止用户按系统名
     * DROP / CREATE OR REPLACE（报「试图删除系统索引」「无效的索引名」）。整库/单表转储
     * 若把它们当作普通索引写出，运行转储 SQL 必然失败，还会与用户显式索引产生
     * 「此列列表已索引」冲突。因此转储时必须跳过。</p>
     *
     * @param name 索引名
     * @return 系统自动生成索引返回 true
     */
    public static boolean isSystemGeneratedIndexName(String name) {
        if (StringUtil.isEmpty(name)) {
            return false;
        }
        return Pattern.matches("INDEX\\d+", name);
    }

    /**
     * 查询表的自引用外键约束名（外键引用的目标表就是本表）。
     *
     * <p>达梦为自引用外键生成语句级内部触发器 {@code SREF_CON_TRIG..._AS}，批量插入按
     * 逐条 INSERT 执行时，若子行先于其引用父行落盘，会报 -2672「违反引用约束」。
     * 达梦 {@code SELECT *} 无 ORDER BY 时按索引顺序返回，无法保证父行在前，因此传输/
     * 运行数据前需临时禁用这类约束，待数据全部落盘后再启用（数据完整时启用校验通过）。
     * 非自引用外键由表级依赖排序保证父表先传，不在此列。</p>
     *
     * @param client    客户端
     * @param schema    模式
     * @param tableName 表名
     * @return 自引用外键约束名列表（可能为空，永不为 null）
     */
    public static List<String> selectSelfReferenceConstraintNames(ShellFirebirdClient client, String schema, String tableName) {
        List<String> names = new ArrayList<>();
        if (client == null || StringUtil.isEmpty(schema) || StringUtil.isEmpty(tableName)) {
            return names;
        }
        List<FirebirdForeignKey> foreignKeys = client.selectForeignKeys(
                new DBForeignKeySelectParam(null, schema, tableName));
        if (CollectionUtil.isEmpty(foreignKeys)) {
            return names;
        }
        for (FirebirdForeignKey fk : foreignKeys) {
            String refTable = fk.getReferencedTable();
            String name = fk.getName();
            if (StringUtil.isNotEmpty(name) && StringUtil.equalsIgnoreCase(refTable, tableName)) {
                names.add(name);
            }
        }
        return names;
    }

    /**
     * 从 INSERT 语句解析目标表名（用于运行 SQL 文件时按表禁用自引用约束）。
     *
     * <p>转储 INSERT 形如 {@code INSERT INTO "T" (...) VALUES (...);}；也兼容无引号、
     * 以及 {@code "SCHEMA"."T"} 限定形式（取最后一段表名）。非 INSERT 语句返回 null。</p>
     *
     * @param sql SQL 语句
     * @return 表名，无法解析返回 null
     */
    public static String extractInsertTableName(String sql) {
        if (StringUtil.isEmpty(sql)) {
            return null;
        }
        Matcher matcher = Pattern.compile("(?i)^\\s*INSERT\\s+INTO\\s+((?:\"[^\"]+\"|[\\w$]+)(?:\\.(?:\"[^\"]+\"|[\\w$]+))?)").matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        String qualified = matcher.group(1);
        int dot = qualified.lastIndexOf('.');
        String name = dot >= 0 ? qualified.substring(dot + 1) : qualified;
        if (name.length() >= 2 && name.startsWith("\"") && name.endsWith("\"")) {
            name = name.substring(1, name.length() - 1);
        }
        return name.isEmpty() ? null : name;
    }

    /**
     * 判定达梦对象名是否为位图索引内部对象（辅助表 {@code BM$_<数字>} 或触发器
     * {@code BM$_TRG_<数字>}），这类对象由 CREATE BITMAP INDEX 自动生成，达梦禁止
     * 用户单独 CREATE，且随位图索引存在无需导出/传输。Java 侧判定与 SQL 的
     * {@code NOT LIKE 'BM$%'} 对齐，供解析第三方/旧转储文件时容错。
     *
     * @param name 对象名
     * @return 内部对象返回 true
     */
    public static boolean isBitmapInternalObjectName(String name) {
        if (StringUtil.isEmpty(name)) {
            return false;
        }
        return Pattern.matches("(?i)BM\\$_(TRG_)?\\d+", name.trim());
    }

    /**
     * 判断一条 SQL 文本是否引用了达梦位图索引内部对象（形如 {@code "BM$_33565266"}）。
     * 用于运行旧转储文件时跳过这类无效 DDL（达梦禁止用户单独 CREATE/INSERT 内部辅助表）。
     *
     * @param sql SQL 语句
     * @return 引用了内部对象返回 true
     */
    public static boolean containsBitmapInternalObject(String sql) {
        if (StringUtil.isEmpty(sql)) {
            return false;
        }
        return Pattern.compile("\"BM\\$_(TRG_)?\\d+\"").matcher(sql).find();
    }

    /**
     * 查询表的自引用外键约束。
     *
     * @param client    客户端
     * @param schema    模式
     * @param tableName 表名
     * @return 自引用外键列表
     */
    public static List<FirebirdForeignKey> selectSelfReferenceConstraints(ShellFirebirdClient client, String schema, String tableName) {
        List<FirebirdForeignKey> result = new ArrayList<>();
        if (client == null || StringUtil.isEmpty(schema) || StringUtil.isEmpty(tableName)) {
            return result;
        }
        List<FirebirdForeignKey> foreignKeys = client.selectForeignKeys(
                new DBForeignKeySelectParam(null, schema, tableName));
        if (CollectionUtil.isEmpty(foreignKeys)) {
            return result;
        }
        for (FirebirdForeignKey fk : foreignKeys) {
            if (StringUtil.isNotEmpty(fk.getName()) && StringUtil.equalsIgnoreCase(fk.getReferencedTable(), tableName)) {
                result.add(fk);
            }
        }
        return result;
    }

    /**
     * 生成删除自引用外键约束的语句。
     *
     * @param schema      模式
     * @param tableName   表名
     * @param constraints 自引用外键列表
     * @return DDL 语句列表
     */
    public static List<String> dropForeignKeysDdl(String schema, String tableName, List<FirebirdForeignKey> constraints) {
        List<String> sqlList = new ArrayList<>();
        if (CollectionUtil.isEmpty(constraints)) {
            return sqlList;
        }
        String table = DBUtil.wrap(tableName, DBDialect.FIREBIRD);
        for (FirebirdForeignKey fk : constraints) {
            sqlList.add("ALTER TABLE " + table + " DROP CONSTRAINT " + DBUtil.wrap(fk.getName(), DBDialect.FIREBIRD));
        }
        return sqlList;
    }

    /**
     * 生成恢复自引用外键约束的语句。
     *
     * @param schema      模式
     * @param tableName   表名
     * @param constraints 自引用外键列表
     * @return DDL 语句列表
     */
    public static List<String> addForeignKeysDdl(String schema, String tableName, List<FirebirdForeignKey> constraints) {
        List<String> sqlList = new ArrayList<>();
        if (CollectionUtil.isEmpty(constraints)) {
            return sqlList;
        }
        String table = DBUtil.wrap(tableName, DBDialect.FIREBIRD);
        for (FirebirdForeignKey fk : constraints) {
            StringBuilder builder = new StringBuilder("ALTER TABLE ").append(table)
                    .append(" ADD CONSTRAINT ").append(DBUtil.wrap(fk.getName(), DBDialect.FIREBIRD))
                    .append(" FOREIGN KEY (");
            builder.append(String.join(", ", fk.getColumns().stream().map(c -> DBUtil.wrap(c, DBDialect.FIREBIRD)).toList()));
            builder.append(") REFERENCES ").append(DBUtil.wrap(fk.getReferencedTable(), DBDialect.FIREBIRD)).append(" (");
            builder.append(String.join(", ", fk.getReferencedColumns().stream().map(c -> DBUtil.wrap(c, DBDialect.FIREBIRD)).toList()));
            builder.append(")");
            if (StringUtil.isNotBlank(fk.getDeletePolicy()) && !StringUtil.equalsIgnoreCase(fk.getDeletePolicy(), "NO ACTION")) {
                builder.append(" ON DELETE ").append(fk.getDeletePolicy());
            }
            if (StringUtil.isNotBlank(fk.getUpdatePolicy()) && !StringUtil.equalsIgnoreCase(fk.getUpdatePolicy(), "NO ACTION")) {
                builder.append(" ON UPDATE ").append(fk.getUpdatePolicy());
            }
            sqlList.add(builder.toString());
        }
        return sqlList;
    }
    /**
     * 移除模式。
     *
     * @param sql SQL。
     * @param schema 模式。
     * @return 处理结果。
     */
    public static String removeSchema(String sql, String schema) {
        if (StringUtil.isEmpty(sql) || StringUtil.isEmpty(schema)) {
            return sql;
        }

        String q = Pattern.quote(schema);

        // 1) 带双引号："schema".
        String quoted = "\"" + q + "\"\\.";

        // 2) 不带引号：schema.
        //    - 前一个字符不能是标识符字符 / $ / 双引号 / 点（Unicode 感知，兼容中文标识符）
        //    - 后一个字符不能是标识符字符 / $（防止 a1. / ab. 误伤）
        String unquoted = "(?<![\\p{L}\\p{N}_$.])" + q + "(?![\\p{L}\\p{N}_$])\\.";

        String result = sql.replaceAll(quoted, "");
        result = result.replaceAll(unquoted, "");
        return result;
    }
}
