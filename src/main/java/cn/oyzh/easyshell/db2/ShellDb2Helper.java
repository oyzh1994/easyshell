package cn.oyzh.easyshell.db2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.sql.DBDb2Pagination;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Db2工具类
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2Helper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDb2Helper() {
    }

    private static final Pattern VIEW_READ_ONLY_PATTERN = Pattern.compile(
            "(?is)\\s+WITH\\s+READ\\s+ONLY\\s*;?\\s*$");

    private static final Pattern OBJECT_NOT_EXISTS_PATTERN = Pattern.compile(
            "SQL(0204|0601|0206)N|DB2 SQL error: SQLCODE=-204\\b", Pattern.CASE_INSENSITIVE);

    /**
     * DB2 例程签名/SPECIFIC 已不存在的判定（SQLCODE=-458 / SQLSTATE=42883）。
     */
    private static final Pattern ROUTINE_NOT_EXISTS_PATTERN = Pattern.compile(
            "SQLCODE=-458\\b|SQLSTATE=42883\\b", Pattern.CASE_INSENSITIVE);

    /**
     * DB2 对象被其他对象依赖、无法删除的判定（SQLCODE=-658 / SQLSTATE=42917）。
     */
    private static final Pattern DROP_DEPENDENCY_PATTERN = Pattern.compile(
            "SQLCODE=-658\\b|SQLSTATE=42917\\b", Pattern.CASE_INSENSITIVE);

    /**
     * DB2 随库自带的示例/系统函数，转储时应过滤：它们在目标库依赖系统表
     * （如 EXPLAIN_GET_MSGS 依赖 EXPLAIN_DIAGNOSTIC），还原会报 SQLCODE=-204。
     * 用精确名称匹配，避免误伤用户自定义函数。
     */
    private static final Set<String> DB2_SYSTEM_ROUTINE_NAMES = Set.of(
            "<", "<=", "<>", "=", ">", ">=", "VARCHAR");

    /**
     * SYSCAT.VIEWS.TEXT 中已经是完整 CREATE VIEW 语句的判定。
     * <p>
     * DB2 视图修改生成器输出的是 {@code CREATE OR REPLACE  VIEW}（两个空格），
     * 不能只按固定字符串匹配，否则会再包一层 CREATE VIEW 导致 SQLCODE=-104。
     */
    private static final Pattern CREATE_VIEW_PATTERN = Pattern.compile(
            "(?is)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?VIEW\\b");

    /**
     * CREATE 语句已带 OR REPLACE 的判定，避免修改例程时拼出 CREATE OR REPLACE OR REPLACE。
     */
    private static final Pattern CREATE_OR_REPLACE_PATTERN = Pattern.compile(
            "(?i)^\\s*CREATE\\s+OR\\s+REPLACE\\b");

    /**
     * SYSCAT.ROUTINES.TEXT 中 SQL PL 例程体的起始位置。
     * <p>含 OUT/INOUT 参数的编译型 SQL 标量函数必须使用 BEGIN...END（不能 BEGIN ATOMIC），
     * 因此同时匹配两种复合语句起始关键字。</p>
     */
    private static final Pattern ROUTINE_BODY_BEGIN_PATTERN = Pattern.compile(
            "(?is)\\bBEGIN(?:\\s+ATOMIC)?\\b");

    /**
     * 例程 DDL 中已有的 SPECIFIC 子句，用于替换前先剥离。
     */
    private static final Pattern ROUTINE_SPECIFIC_PATTERN = Pattern.compile(
            "(?is)\\s+SPECIFIC\\s+(\"[^\"]+\"|[^\\s]+)");

    /**
     * Java 例程体的 AS 起始位置（数据字典兜底 DDL 可能使用该写法）。
     */
    private static final Pattern ROUTINE_BODY_AS_PATTERN = Pattern.compile("(?is)\\bAS\\s+");

    /**
     * 无 BEGIN ATOMIC 的单语句 SQL 函数体。
     */
    private static final Pattern ROUTINE_BODY_RETURN_PATTERN = Pattern.compile("(?is)\\bRETURN\\b");

    /**
     * 创建索引语句匹配模式
     */
    private static final Pattern CREATE_INDEX_PATTERN = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:UNIQUE\\s+|BITMAP\\s+|CLUSTERED\\s+|NONCLUSTERED\\s+)*+"
                    + "INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([^\\s(]+)");

    /**
     * 删除索引语句匹配模式
     */
    private static final Pattern DROP_INDEX_PATTERN = Pattern.compile(
            "(?is)^\\s*DROP\\s+INDEX\\s+");

    /**
     * 从 SYSCAT.COLUMNS.TEXT 提取生成列表达式。
     *
     * @param value 目录值，例如 {@code AS (CONCAT("A","B"))}
     * @return 表达式，例如 {@code CONCAT("A","B")}
     */
    public static String generatedExpression(String value) {
        String expression = StringUtil.trim(value);
        if (StringUtil.isBlank(expression)) {
            return null;
        }
        if (StringUtil.startWithIgnoreCase(expression, "AS")) {
            expression = expression.substring(2).strip();
        }
        if (expression.startsWith("(") && expression.endsWith(")")) {
            expression = expression.substring(1, expression.length() - 1).strip();
        }
        return expression;
    }

    /**
     * 是否创建索引语句
     *
     * @param sql SQL语句
     * @return 是否创建索引语句
     */
    public static boolean isCreateIndexSql(String sql) {
        return sql != null && CREATE_INDEX_PATTERN.matcher(sql).find();
    }

    /**
     * 是否删除索引语句
     *
     * @param sql SQL语句
     * @return 是否删除索引语句
     */
    public static boolean isDropIndexSql(String sql) {
        return sql != null && DROP_INDEX_PATTERN.matcher(sql).find();
    }

    /**
     * 解析创建索引语句中的索引名称
     *
     * @param sql SQL语句
     * @return 索引名称，未解析到返回null
     */
    public static String parseIndexName(String sql) {
        if (sql == null) {
            return null;
        }
        Matcher matcher = CREATE_INDEX_PATTERN.matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        String name = matcher.group(1).strip();
        // 去掉模式前缀
        int offset = name.lastIndexOf('.');
        if (offset >= 0) {
            name = name.substring(offset + 1);
        }
        // 去掉标识符的包裹符
        return name.replace("\"", "").replace("`", "")
                .replace("[", "").replace("]", "").strip();
    }

    private static final Pattern TRIGGER_ALTER_SUFFIX_PATTERN = Pattern.compile(
            "(?is)\\s+ALTER\\s+TRIGGER\\s+.+?\\s+(?:ENABLE|DISABLE)\\s*;?\\s*$");

    //    public static String getFunctionDefinition(Connection connection, String functionName) throws Exception {
    //        String sql = "SELECT DBMS_METADATA.GET_DDL('FUNCTION', " + DBUtil.wrapData(functionName) + ") FROM DUAL";
    //        Statement statement = connection.createStatement();
    //        // 执行SQL查询并获取结果集
    //        ResultSet resultSet = statement.executeQuery(sql);
    //        String createDefinition = "";
    //        if (resultSet.next()) {
    //            createDefinition = resultSet.getString(1);
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(statement);
    //        return createDefinition;
    //    }
    //
    //    public static String showCreateProcedure(Connection connection, String procedureName) throws Exception {
    //        String sql = "SELECT DBMS_METADATA.GET_DDL('PROCEDURE', " + DBUtil.wrapData(procedureName) + ") FROM DUAL";
    //        Statement statement = connection.createStatement();
    //        // 执行SQL查询并获取结果集
    //        ResultSet resultSet = statement.executeQuery(sql);
    //        String createDefinition = "";
    //        if (resultSet.next()) {
    //            createDefinition = resultSet.getString(1);
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(statement);
    //        return createDefinition;
    //    }
    //
    //    public static String showCreateTrigger(Connection connection, String triggerName) throws Exception {
    //        String sql = "SELECT DBMS_METADATA.GET_DDL('TRIGGER', " + DBUtil.wrapData(triggerName) + ") FROM DUAL";
    //        Statement statement = connection.createStatement();
    //        // 执行SQL查询并获取结果集
    //        ResultSet resultSet = statement.executeQuery(sql);
    //        String createDefinition = "";
    //        if (resultSet.next()) {
    //            createDefinition = resultSet.getString(1);
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(statement);
    //        return createDefinition;
    //    }
    //
    //    public static String showCreateFunction(Connection connection, String functionName) throws Exception {
    //        String sql = "SELECT DBMS_METADATA.GET_DDL('FUNCTION', " + DBUtil.wrapData(functionName) + ") FROM DUAL";
    //        Statement statement = connection.createStatement();
    //        // 执行SQL查询并获取结果集
    //        ResultSet resultSet = statement.executeQuery(sql);
    //        String createDefinition = "";
    //        if (resultSet.next()) {
    //            createDefinition = resultSet.getString(1);
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(statement);
    //        return createDefinition;
    //    }

    //public static List<Db2RoutineParam> listRoutineParam(Connection connection, String dbName, String routineName, String routineType) throws Exception {
    //    String sql = """
    //            SELECT
    //            	a.POSITION,
    //            	a.DATA_TYPE,
    //            	a.DATA_LENGTH AS SIZE,
    //            	a.DATA_SCALE AS DIGITS,
    //            	a.IN_OUT AS PARAMETER_MODE,
    //            	a.ARGUMENT_NAME AS PARAMETER_NAME,
    //            	a.CHARACTER_SET_NAME
    //            FROM
    //            	ALL_ARGUMENTS a
    //            WHERE
    //            	a.OWNER = ?
    //            AND
    //            	a.OBJECT_NAME = ?
    //            AND
    //            	a.PACKAGE_NAME IS NULL
    //            """;
    //    List<Db2RoutineParam> params = new ArrayList<>();
    //    PreparedStatement statement = connection.prepareStatement(sql);
    //    statement.setString(1, dbName);
    //    statement.setString(2, routineName);
    //    // 执行SQL查询并获取结果集
    //    ResultSet resultSet = statement.executeQuery();
    //    while (resultSet.next()) {
    //        Db2RoutineParam param = new Db2RoutineParam();
    //        param.setSize(resultSet.getInt("SIZE"));
    //        param.setDigits(resultSet.getInt("DIGITS"));
    //        param.setPosition(resultSet.getInt("POSITION"));
    //        param.setType(resultSet.getString("DATA_TYPE"));
    //        param.setName(resultSet.getString("PARAMETER_NAME"));
    //        param.setMode(resultSet.getString("PARAMETER_MODE"));
    //        param.setCharset(resultSet.getString("CHARACTER_SET_NAME"));
    //        params.add(param);
    //    }
    //    DBUtil.close(resultSet);
    //    DBUtil.close(statement);
    //    return params;
    //}
    //
    //public static List<Db2RoutineParam> listFunctionParam(Connection connection, String dbName, String functionName) throws Exception {
    //    return listRoutineParam(connection, dbName, functionName, "FUNCTION");
    //}
    //
    //public static List<Db2RoutineParam> listProcedureParam(Connection connection, String dbName, String procedureName) throws Exception {
    //    return listRoutineParam(connection, dbName, procedureName, "PROCEDURE");
    //}

    //    public static String getProcedureDefiner(Connection connection, String procedureName) throws Exception {
    //        // Db2通过ALL_PROCEDURES查询定义者，而非SHOW CREATE PROCEDURE
    //        String sql = "SELECT OWNER FROM ALL_PROCEDURES WHERE OBJECT_NAME = ? AND OWNER = (SELECT USERNAME FROM USER_USERS)";
    //        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
    //            stmt.setString(1, procedureName);
    //            ResultSet rs = stmt.executeQuery();
    //            if (rs.next()) {
    //                return rs.getString(1);
    //            }
    //        }
    //        return null;
    //    }

    /**
     * 视图是否可更新
     *
     * @param connection 数据库连接
     * @param schema     模式名称
     * @param viewName   视图名称
     * @return 结果
     * @throws Exception 异常
     */
    public static boolean isViewUpdatable(Connection connection, String schema, String viewName) throws Exception {
        try {
            String sql = "SELECT READONLY FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ? AND VIEWNAME = ?";
            DBUtil.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            String readOnly = "Y";
            if (resultSet.next()) {
                readOnly = StringUtil.blankToDefault(resultSet.getString(1), "Y");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return StringUtil.equalsIgnoreCase(readOnly, "N");
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

    /**
     * 获取视图只读属性
     *
     * @param connection 数据库连接
     * @param schema     模式名称
     * @param viewName   视图名称
     * @return 结果
     * @throws Exception 异常
     */
    public static String getViewReadOnly(Connection connection, String schema, String viewName) throws Exception {
        try {
            String sql = "SELECT READONLY FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ? AND VIEWNAME = ?";
            DBUtil.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            String readOnly = null;
            if (resultSet.next()) {
                readOnly = StringUtil.blankToDefault(resultSet.getString(1), "Y");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return readOnly;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    //    public static Map<String, String> getViewInfo(Connection connection, String dbName, String viewName) throws Exception {
    //        String sql = """
    //                SELECT
    //                    NULL AS UPDATABLE,
    //                    NULL AS CHECK_OPTION,
    //                    TEXT AS DEFINITION,
    //                    NULL AS SECURITY_TYPE
    //                FROM
    //                    USER_VIEWS
    //                WHERE
    //                    VIEW_NAME = ?
    //                """;
    //        PreparedStatement statement = connection.prepareStatement(sql);
    //        statement.setString(1, viewName);
    //        // 执行SQL查询并获取结果集
    //        ResultSet resultSet = statement.executeQuery();
    //        Map<String, String> info = new HashMap<>();
    //        while (resultSet.next()) {
    //            info.put("UPDATABLE", resultSet.getString("UPDATABLE"));
    //            info.put("DEFINITION", resultSet.getString("DEFINITION"));
    //            info.put("CHECK_OPTION", resultSet.getString("CHECK_OPTION"));
    //            info.put("SECURITY_TYPE", resultSet.getString("SECURITY_TYPE"));
    //        }
    //        String createView = showCreateView(connection, viewName);
    //        String[] arr = createView.split(" ");
    //        for (String string : arr) {
    //            if (StringUtil.startWithIgnoreCase(string, "DEFINER=")) {
    //                info.put("DEFINER", string.substring(8));
    //            }
    //            if (StringUtil.startWithIgnoreCase(string, "ALGORITHM=")) {
    //                info.put("ALGORITHM", string.substring(10));
    //            }
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(statement);
    //        return info;
    //    }
    //
    //    public static String getGeometryString(Connection connection, Object val) throws Exception {
    //        String value = null;
    //        if (val != null) {
    //            String sql = "SELECT ST_AsText(?);";
    //            PreparedStatement statement = connection.prepareStatement(sql);
    //            statement.setObject(1, val);
    //            // 执行SQL查询并获取结果集
    //            ResultSet resultSet = statement.executeQuery();
    //            if (resultSet.next()) {
    //                value = resultSet.getString(1);
    //            }
    //            DBUtil.close(resultSet);
    //            DBUtil.close(statement);
    //        }
    //        return value;
    //    }
    //
    //    public static String showCreateTable(Connection connection, String tableName) throws Exception {
    //        String sql = "SELECT DBMS_METADATA.GET_DDL('TABLE', " + DBUtil.wrapData(tableName) + ") FROM DUAL";
    //        Statement stmt = connection.createStatement();
    //        ResultSet resultSet = stmt.executeQuery(sql);
    //        String definition = "";
    //        if (resultSet.next()) {
    //            definition = resultSet.getString(1);
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(stmt);
    //        return definition;
    //    }
    //
    //    public static boolean hasPrimaryKey(Connection connection, String dbName, String tableName) throws Exception {
    //        String sql = "SELECT COUNT(*) FROM ALL_CONSTRAINTS WHERE OWNER = ? AND TABLE_NAME = ? AND CONSTRAINT_TYPE = 'P'";
    //        PreparedStatement stmt = connection.prepareStatement(sql);
    //        stmt.setString(1, dbName);
    //        stmt.setString(2, tableName);
    //        ResultSet resultSet = stmt.executeQuery();
    //        Long count = null;
    //        if (resultSet.next()) {
    //            count = resultSet.getLong(1);
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(stmt);
    //        return count != null && count > 0;
    //    }
    //
    //    public static boolean isZeroFill(String showTableDefinition, String columnName) throws SQLException {
    //        // Db2 does not support ZEROFILL; always return false
    //        return false;
    //    }
    //
    //    public static Integer getKeySize(String showTableDefinition, String columnName) throws SQLException {
    //        if (StringUtil.isNotBlank(showTableDefinition)) {
    //            String[] arr = showTableDefinition.split("PRIMARY KEY ");
    //            if (arr.length < 2) {
    //                return null;
    //            }
    //            // Find the parenthesized column list after PRIMARY KEY
    //            int startIdx = arr[1].indexOf("(");
    //            if (startIdx < 0) {
    //                return null;
    //            }
    //            int endIdx = arr[1].indexOf(")", startIdx);
    //            if (endIdx < 0) {
    //                return null;
    //            }
    //            String pkColumns = arr[1].substring(startIdx + 1, endIdx);
    //            String[] colArr = pkColumns.split(",");
    //            for (String s : colArr) {
    //                s = s.trim();
    //                // Check against Db2 double-quoted identifier
    //                if (StringUtil.containsIgnoreCase(s, DBUtil.wrap(columnName))
    //                        || StringUtil.containsIgnoreCase(s, columnName)) {
    //                    // Check for key size like "COL"(32)
    //                    int idx = s.indexOf("(");
    //                    if (idx >= 0) {
    //                        return Integer.parseInt(s.substring(idx + 1, s.indexOf(")", idx)));
    //                    }
    //                    return null;
    //                }
    //            }
    //        }
    //        return null;
    //    }

//    public static Long lastInsertId(Connection connection) throws Exception {
//        //        String sql = "SELECT IDENTITY_VAL_LOCAL();";
//        String sql = "SELECT @@IDENTITY FROM DUAL";
//        Statement statement = connection.createStatement();
//        ResultSet resultSet = statement.executeQuery(sql);
//        Long insertId = null;
//        if (resultSet.next()) {
//            insertId = resultSet.getLong(1);
//        }
//        IOUtil.close(statement);
//        IOUtil.close(resultSet);
//        return insertId;
//    }

    //    public static String columnType(Connection connection, String dbName, String tableName, String columnName) throws Exception {
    //        String sql = "SELECT DATA_TYPE FROM ALL_TAB_COLUMNS WHERE OWNER = ? AND TABLE_NAME = ? AND COLUMN_NAME = ?";
    //        PreparedStatement stmt = connection.prepareStatement(sql);
    //        stmt.setString(1, dbName);
    //        stmt.setString(2, tableName);
    //        stmt.setString(3, columnName);
    //        ResultSet resultSet = stmt.executeQuery();
    //        String colType = null;
    //        if (resultSet.next()) {
    //            colType = resultSet.getString(1);
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(stmt);
    //        return colType;
    //    }

    /**
     * 解析字段列表
     *
     * @param resultSet 结果集
     * @return 字段列表
     * @throws SQLException 异常
     */
    public static DBColumns<Db2Column> parseColumns(ResultSet resultSet) throws SQLException {
        return parseColumns(resultSet, Collections.emptyList());
    }

    /**
     * 解析字段列表
     *
     * @param resultSet 结果集
     * @param excludes  排除的字段
     * @return 字段列表
     * @throws SQLException 异常
     */
    public static DBColumns<Db2Column> parseColumns(ResultSet resultSet, List<String> excludes) throws SQLException {
        ResultSetMetaData resultSetMetaData = resultSet.getMetaData();
        int columnCount = resultSetMetaData.getColumnCount();
        DBColumns<Db2Column> columns = new DBColumns<>();
        // 遍历结果集并输出列名
        for (int i = 1; i <= columnCount; i++) {
            // 获取列名
//            String columnName = resultSetMetaData.getColumnLabel(i);
            String columnLabel = resultSetMetaData.getColumnLabel(i);
            if (excludes.contains(columnLabel)
                    || DBDb2Pagination.ROW_NUMBER_ALIAS.equalsIgnoreCase(columnLabel)) {
                continue;
            }
            int columnType = resultSetMetaData.getColumnType(i);
            String columnTypeName = resultSetMetaData.getColumnTypeName(i);
            int displaySize = resultSetMetaData.getColumnDisplaySize(i);
            boolean autoIncrement = resultSetMetaData.isAutoIncrement(i);
            int nullable = resultSetMetaData.isNullable(i);
            int scale = resultSetMetaData.getScale(i);
            String tableName = resultSetMetaData.getTableName(i);
            String schemaName = resultSetMetaData.getSchemaName(i);
            Db2Column dbColumn = new Db2Column();
            dbColumn.setDigits(scale);
            dbColumn.setName(columnLabel);
            dbColumn.setSize(displaySize);
            dbColumn.setSchema(schemaName);
            dbColumn.setTableName(tableName);
            dbColumn.setType(columnTypeName);
            dbColumn.setJdbcType(columnType);
            dbColumn.setAutoIncrement(autoIncrement);
            dbColumn.setNullable(nullable == ResultSetMetaData.columnNullable);
            if ("ANYDATA".equalsIgnoreCase(columnTypeName)) {
                dbColumn.setTypeCode("ANYDATA");
                dbColumn.setTypeOwner(schemaName);
            } else if (!"XMLTYPE".equalsIgnoreCase(columnTypeName)
                    && columnType == Types.STRUCT) {
                dbColumn.setTypeCode("OBJECT");
                dbColumn.setTypeOwner(schemaName);
            } else if (columnType == Types.ARRAY) {
                dbColumn.setTypeCode("COLLECTION");
                dbColumn.setTypeOwner(schemaName);
            }

            columns.add(dbColumn);
        }
        return columns;
    }

    //    public static String showCreateView(Connection connection, String viewName) throws Exception {
    //        // Db2中 DBMS_METADATA.GET_DDL 可能因权限不足失败，直接从 USER_VIEWS 查询视图定义
    //        String sql = "SELECT TEXT FROM USER_VIEWS WHERE VIEW_NAME = ?";
    //        PreparedStatement statement = connection.prepareStatement(sql);
    //        statement.setString(1, viewName);
    //        ResultSet resultSet = statement.executeQuery();
    //        String createDefinition = "";
    //        if (resultSet.next()) {
    //            String text = resultSet.getString(1);
    //            createDefinition = "CREATE OR REPLACE VIEW " + viewName + " AS\n" + text;
    //        }
    //        DBUtil.close(resultSet);
    //        DBUtil.close(statement);
    //        return createDefinition;
    //    }

    /**
     * 修正触发器定义
     *
     * @param definition 定义
     * @return 结果
     */
    public static String fixTiggerDefinition(String definition) {
        return normalizeTriggerBody(definition);
    }

    /**
     * 将完整触发器DDL、PL/SQL块或裸PL/SQL语句统一为可嵌入触发器的主体。
     *
     * @param definition 参数
     */
    public static String normalizeTriggerBody(String definition) {
        if (StringUtil.isBlank(definition)) {
            return "NULL;";
        }
        String body = definition.strip();
        if (body.endsWith("/")) {
            body = body.substring(0, body.length() - 1).stripTrailing();
        }
        if (body.matches("(?is)^CREATE(\\s+OR\\s+REPLACE)?\\s+TRIGGER\\s+.*")) {
            int beginIndex = indexOfKeyword(body, "BEGIN");
            int declareIndex = indexOfKeyword(body, "DECLARE");
            int startIndex = Math.min(beginIndex < 0 ? Integer.MAX_VALUE : beginIndex,
                    declareIndex < 0 ? Integer.MAX_VALUE : declareIndex);
            if (startIndex == Integer.MAX_VALUE) {
                return "NULL;";
            }
            body = body.substring(startIndex);
        }
        if (!body.endsWith(";")) {
            body += ";";
        }
        if (body.matches("(?is)^BEGIN\\b.*") || body.matches("(?is)^DECLARE\\b.*")) {
            return body;
        }
        return "BEGIN " + body + " END;";
    }

    /**
     * 将触发器主体规范为 DB2 LUW 复合语句（BEGIN ATOMIC ... END）。
     * <p>
     * DB2 LUW 不使用 Oracle 的 PL/SQL 块，行列级触发器的过渡变量也不是 :NEW/:OLD，
     * 而是通过 REFERENCING 子句声明的别名（N/O），因此这里同步完成引用替换。
     *
     * @param definition 触发器定义（完整DDL或裸语句）
     * @return DB2 可执行的触发器主体
     */
    public static String normalizeDb2TriggerBody(String definition) {
        if (StringUtil.isBlank(definition)) {
            return "BEGIN ATOMIC END";
        }
        String body = definition.strip();
        if (body.endsWith("/")) {
            body = body.substring(0, body.length() - 1).stripTrailing();
        }
        // 完整DDL时只保留触发器主体
        if (body.matches("(?is)^CREATE\\s+(OR\\s+REPLACE\\s+)?TRIGGER\\b.*")) {
            int beginAtomicIndex = indexOfKeyword(body, "BEGIN ATOMIC");
            int beginIndex = indexOfKeyword(body, "BEGIN");
            int startIndex = beginAtomicIndex >= 0 ? beginAtomicIndex : beginIndex;
            if (startIndex < 0) {
                return "BEGIN ATOMIC END";
            }
            body = body.substring(startIndex).strip();
        }
        // 统一复合语句起始关键字
        if (body.matches("(?is)^DECLARE\\b.*")) {
            body = "BEGIN ATOMIC " + body;
            if (!body.matches("(?is).*\\bEND\\s*;?\\s*$")) {
                body += " END";
            }
        } else if (body.matches("(?is)^BEGIN\\s+ATOMIC\\b.*")) {
            // 已是 DB2 复合语句
        } else if (body.matches("(?is)^BEGIN\\b.*")) {
            body = "BEGIN ATOMIC" + body.substring("BEGIN".length());
        } else {
            body = "BEGIN ATOMIC " + body + " END";
        }
        // DB2 的复合语句以 END 结尾，END 之后不带分号；但 END 前的最后一条
        // 内部语句必须保留分号，否则会报 SQLSTATE 42601。
        body = terminateDb2AtomicBody(body);
        // 过渡变量别名：:NEW. -> N.，:OLD. -> O.
        body = body.replaceAll("(?i):NEW\\s*\\.", "N.");
        body = body.replaceAll("(?i):OLD\\s*\\.", "O.");
        // 未带冒号的 NEW./OLD. 引用（完整DDL场景）同样替换，但避开标识符中间位置
        body = body.replaceAll("(?i)(?<![A-Z0-9_$#:])NEW\\s*\\.", "N.");
        body = body.replaceAll("(?i)(?<![A-Z0-9_$#:])OLD\\s*\\.", "O.");
        return body;
    }

    /**
     * 确保 BEGIN ATOMIC 复合语句的最后一条内部语句以分号结束。
     *
     * @param body 复合语句
     * @return 规范后的复合语句
     */
    private static String terminateDb2AtomicBody(String body) {
        String result = body.strip();
        Matcher endMatcher = Pattern.compile(
                "(?is)^(.*)(?<!\\w)(END)\\s*;?\\s*$").matcher(result);
        if (endMatcher.matches()) {
            String beforeEnd = endMatcher.group(1).stripTrailing();
            // 空体：BEGIN ATOMIC END 或编译型输出参数函数的 BEGIN END，不能再补分号
            if (beforeEnd.matches("(?is).*\\bBEGIN(?:\\s+ATOMIC)?$")) {
                return beforeEnd + " END";
            }
            if (!beforeEnd.endsWith(";")) {
                beforeEnd += ";";
            }
            return beforeEnd + " END";
        }
        if (!result.endsWith(";")) {
            result += ";";
        }
        return result + " END";
    }

    /**
     * 构造 DB2 LUW 触发器DDL。DB2 不支持 CREATE OR REPLACE TRIGGER，
     * 变更触发器需要先 DROP 再 CREATE，并显式声明 REFERENCING 别名。
     *
     * @param schema       模式名称
     * @param triggerName  触发器名称
     * @param policy       触发策略，如 BEFORE INSERT
     * @param tableName    表名称
     * @param definition   触发器定义
     * @return 触发器DDL
     */
    public static String buildTriggerDdl(String schema, String triggerName, String policy,
                                        String tableName, String definition) {
        String policyText = StringUtil.blankToDefault(policy, "BEFORE INSERT").strip().toUpperCase(Locale.ROOT);
        String body = normalizeDb2TriggerBody(definition);
        if (policyText.startsWith("BEFORE ")) {
            // DB2 的 BEFORE 触发器若要修改其他表，必须使用 compiled compound
            // (BEGIN ... END)；BEGIN ATOMIC 会被拒绝并返回 SQLCODE=-797。
            body = body.replaceFirst("(?is)^BEGIN\\s+ATOMIC\\b", "BEGIN");
        }
        boolean hasNew = policyText.contains("INSERT") || policyText.contains("UPDATE");
        boolean hasOld = policyText.contains("UPDATE") || policyText.contains("DELETE");
        StringBuilder builder = new StringBuilder();
        builder.append("CREATE TRIGGER ")
                .append(DBUtil.wrap(schema, triggerName, DBDialect.DB2))
                .append("\n").append(policyText)
                .append(" ON ").append(DBUtil.wrap(schema, tableName, DBDialect.DB2));
        if (hasNew || hasOld) {
            builder.append("\nREFERENCING");
            if (hasOld) {
                builder.append(" OLD AS O");
            }
            if (hasNew) {
                builder.append(" NEW AS N");
            }
        }
        builder.append("\nFOR EACH ROW\n").append(body);
        return builder.toString();
    }

    /**
     * 重命名RoutineDefinition
     *
     * @param definition 参数
     * @param routineType routine类型
     * @param oldName 旧名称
     * @param newName new名称
     * @return 结果字符串
     */
    public static String renameRoutineDefinition(String definition, String routineType, String oldName, String newName) {
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Routine definition is empty");
        }
        if (StringUtil.isBlank(oldName) || StringUtil.isBlank(newName)) {
            throw new IllegalArgumentException("Routine name is empty");
        }

        String result = removeSqlPlusTerminator(definition);
        String identifier = "(?:\"(?:[^\"]|\"\")*+\"|[A-Za-z][A-Za-z0-9_$#]*)";
        Pattern pattern = Pattern.compile(
                "(?is)(\\bCREATE\\s+(?:OR\\s+REPLACE\\s+)?(?:(?:NON)?EDITIONABLE\\s+)?"
                        + Pattern.quote(routineType) + "\\s+)((?:" + identifier + "\\s*\\.\\s*)?)(" + identifier + ")");
        Matcher matcher = pattern.matcher(result);
        while (matcher.find()) {
            if (identifierEquals(matcher.group(3), oldName)) {
                String replacement = matcher.group(1) + matcher.group(2)
                        + DBUtil.wrap(newName, DBDialect.DB2);
                return result.substring(0, matcher.start()) + replacement + result.substring(matcher.end());
            }
        }
        throw new IllegalArgumentException("Unable to locate " + routineType.toLowerCase(Locale.ROOT)
                + " definition name: " + oldName);
    }

    /**
     * 删除SQLPlusTerminator
     *
     * @param definition 参数
     * @return 结果字符串
     */
    public static String removeSqlPlusTerminator(String definition) {
        String result = definition.strip();
        return result.endsWith("/") ? result.substring(0, result.length() - 1).stripTrailing() : result;
    }

    /**
     * 判断是否为 DB2 随库自带的示例/系统函数，转储时应跳过。
     *
     * @param name 例程名称
     * @return 是否系统函数
     */
    public static boolean isSystemRoutine(String name) {
        if (StringUtil.isBlank(name)) {
            return false;
        }
        String normalized = name.strip().toUpperCase(Locale.ROOT);
        return DB2_SYSTEM_ROUTINE_NAMES.contains(normalized)
                || normalized.startsWith("EXPLAIN_");
    }

    /**
     * 构造 DROP SPECIFIC 语句，用于同名重载例程的精确定位删除。
     *
     * @param routineType  例程类型（FUNCTION/PROCEDURE）
     * @param schema       模式
     * @param specificName 具体名称
     * @return DROP SPECIFIC 语句
     */
    public static String buildDropSpecificRoutineSql(String routineType, String schema, String specificName) {
        String type = routineType != null && routineType.toUpperCase(Locale.ROOT).startsWith("F")
                ? "FUNCTION" : "PROCEDURE";
        if (StringUtil.isBlank(schema)) {
            return buildDropSpecificRoutineSql(routineType, specificName);
        }
        return "DROP SPECIFIC " + type + " " + DBUtil.wrap(schema, specificName, DBDialect.DB2);
    }

    /**
     * 构造不带模式前缀的 DROP SPECIFIC 语句，供转储 SQL 在目标模式下执行。
     *
     * @param routineType  例程类型（FUNCTION/PROCEDURE）
     * @param specificName 具体名称
     * @return DROP SPECIFIC 语句
     */
    public static String buildDropSpecificRoutineSql(String routineType, String specificName) {
        String type = routineType != null && routineType.toUpperCase(Locale.ROOT).startsWith("F")
                ? "FUNCTION" : "PROCEDURE";
        return "DROP SPECIFIC " + type + " " + DBUtil.wrap(specificName, DBDialect.DB2);
    }

    /**
     * 在例程 DDL 中写入（或替换）SPECIFIC 子句。
     * <p>
     * DB2 的 CREATE FUNCTION/PROCEDURE 允许在 RETURNS 与 LANGUAGE SQL 之间插入
     * {@code SPECIFIC <名称>}；同名重载时必须显式指定，否则单靠名称无法定位。
     *
     * @param ddl          例程 DDL
     * @param specificName 具体名称
     * @return 带 SPECIFIC 子句的 DDL
     */
    public static String ensureSpecificClause(String ddl, String specificName) {
        if (StringUtil.isBlank(ddl) || StringUtil.isBlank(specificName)) {
            return ddl;
        }
        // SPECIFIC 子句只会出现在 CREATE 头部（LANGUAGE SQL 之前），只在头部区域处理，避免误伤函数体
        Matcher languageMatcher = Pattern.compile("(?i)\\s+LANGUAGE\\s+SQL\\b").matcher(ddl);
        if (!languageMatcher.find()) {
            return ddl;
        }
        int headEnd = languageMatcher.start();
        String head = ddl.substring(0, headEnd);
        String tail = ddl.substring(headEnd);
        // 已存在 SPECIFIC 子句时先移除，避免重复
        head = ROUTINE_SPECIFIC_PATTERN.matcher(head).replaceFirst("");
        String specificClause = "\nSPECIFIC " + DBUtil.wrap(specificName, DBDialect.DB2);
        return head + specificClause + tail;
    }

    /**
     * 判断 DB2 例程是否不存在，用于签名删除的幂等处理。
     *
     * @param ex 异常
     * @return 结果
     */
    public static boolean isRoutineMissing(Throwable ex) {
        if (ex == null) {
            return false;
        }
        StringBuilder message = new StringBuilder(StringUtil.blankToDefault(ex.getMessage(), ""));
        Throwable cause = ex.getCause();
        while (cause != null) {
            message.append(' ').append(StringUtil.blankToDefault(cause.getMessage(), ""));
            cause = cause.getCause();
        }
        return ROUTINE_NOT_EXISTS_PATTERN.matcher(message).find();
    }

    /**
     * 例程签名是否发生变化。
     * <p>
     * DB2 的 CREATE OR REPLACE 只能替换同一签名；参数个数、类型、长度/精度、模式或返回类型变化时，
     * 旧重载仍会保留，必须先 DROP 旧签名再 CREATE。
     *
     * @param params      当前参数列表
     * @param returnParam 返回参数，过程传 null
     * @return 结果
     */
    public static boolean routineSignatureChanged(List<Db2RoutineParam> params, Db2RoutineParam returnParam) {
        return !routineSignature(params, false).equals(routineSignature(params, true))
                || !routineTypeDefinition(returnParam, false).equals(routineTypeDefinition(returnParam, true));
    }

    /**
     * 构造按原签名删除例程的 SQL。SPECIFIC 名不可用时，只能靠原参数类型定位旧重载。
     *
     * @param routineType 例程类型
     * @param schema      模式
     * @param routineName 例程名
     * @param params      当前参数列表（保留原始值）
     * @return DROP 语句
     */
    public static String buildDropRoutineSqlBySignature(String routineType, String schema,
                                                         String routineName, List<Db2RoutineParam> params) {
        String type = routineType != null && routineType.toUpperCase(Locale.ROOT).startsWith("F")
                ? "FUNCTION" : "PROCEDURE";
        List<String> definitions = new ArrayList<>();
        if (params != null) {
            for (Db2RoutineParam param : params) {
                if (param == null || param.isCreated()) {
                    continue;
                }
                String definition = routineTypeDefinition(param, true);
                if (StringUtil.isNotBlank(definition)) {
                    definitions.add(definition);
                }
            }
        }
        return "DROP " + type + " " + DBUtil.wrap(schema, routineName, DBDialect.DB2)
                + " (" + String.join(", ", definitions) + ")";
    }

    /**
     * 拼接用于比较/删除的参数签名；原始签名包含已删除参数，当前签名排除已删除参数。
     */
    private static String routineSignature(List<Db2RoutineParam> params, boolean original) {
        StringBuilder builder = new StringBuilder();
        if (params == null) {
            return builder.toString();
        }
        for (Db2RoutineParam param : params) {
            if (param == null || (original ? param.isCreated() : param.isDeleted())) {
                continue;
            }
            String mode = original
                    ? StringUtil.blankToDefault(param.originalMode(), param.getMode())
                    : param.getMode();
            builder.append(StringUtil.blankToDefault(mode, ""))
                    .append(':')
                    .append(routineTypeDefinition(param, original))
                    .append(';');
        }
        return builder.toString();
    }

    /**
     * 取参数或返回值的类型定义，含长度/精度；DB2 会为字符类型补默认长度。
     */
    private static String routineTypeDefinition(Db2RoutineParam param, boolean original) {
        if (param == null) {
            return "";
        }
        String type = original
                ? StringUtil.blankToDefault(param.originalType(), param.getType())
                : param.getType();
        if (StringUtil.isBlank(type)) {
            return "";
        }
        Db2RoutineParam copy = new Db2RoutineParam();
        copy.setType(type);
        Integer size = original
                ? originalInteger(param.originalSize(), param.getSize())
                : param.getSize();
        Integer digits = original
                ? originalInteger(param.originalDigits(), param.getDigits())
                : param.getDigits();
        copy.setSize(size);
        copy.setDigits(digits);
        return copy.getTypeDefinition();
    }

    private static Integer originalInteger(Integer original, Integer current) {
        return original != null ? original : current;
    }

    /**
     * 移除例程 DDL 中的 SPECIFIC 子句，让 DB2 自动生成新的 SPECIFIC 名。
     * <p>
     * 克隆/新建场景必须移除：SPECIFIC 在模式内唯一，沿用源例程的 SPECIFIC 会报
     * SQLCODE=-456 / 42710。只在 CREATE 头部（LANGUAGE SQL 之前）处理，避免误伤函数体。
     *
     * @param ddl 例程 DDL
     * @return 移除 SPECIFIC 子句后的 DDL
     */
    public static String removeSpecificClause(String ddl) {
        if (StringUtil.isBlank(ddl)) {
            return ddl;
        }
        Matcher languageMatcher = Pattern.compile("(?i)\\s+LANGUAGE\\s+SQL\\b").matcher(ddl);
        int headEnd = languageMatcher.find() ? languageMatcher.start() : ddl.length();
        String head = ddl.substring(0, headEnd);
        String tail = ddl.substring(headEnd);
        head = ROUTINE_SPECIFIC_PATTERN.matcher(head).replaceFirst("");
        return head + tail;
    }

    /**
     * 判断是否identifierEquals
     *
     * @param value 值
     * @param expected 参数
     * @return 是否满足条件
     */
    private static boolean identifierEquals(String value, String expected) {
        String normalizedValue = unwrapIdentifier(value);
        String normalizedExpected = unwrapIdentifier(expected);
        return value.startsWith("\"") || expected.startsWith("\"")
                ? normalizedValue.equals(normalizedExpected)
                : normalizedValue.equalsIgnoreCase(normalizedExpected);
    }

    /**
     * 解包Identifier
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String unwrapIdentifier(String value) {
        String result = value.strip();
        if (result.length() > 1 && result.startsWith("\"") && result.endsWith("\"")) {
            return result.substring(1, result.length() - 1).replace("\"\"", "\"");
        }
        return result;
    }

    /**
     * 获取表Definition
     *
     * @param connection 连接
     * @param schema 参数
     * @param tableName 表名称
     * @return 获取到的表Definition
     * @throws SQLException 异常
     */
    public static String getTableDefinition(Connection connection, String schema, String tableName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "TABLE", tableName);
            return normalizeTableDefinition(connection, schema, tableName, StringUtil.isBlank(definition)
                    ? buildTableDefinition(connection, schema, tableName) : definition);
        } catch (SQLException ex) {
            return normalizeTableDefinition(connection, schema, tableName,
                    buildTableDefinition(connection, schema, tableName));
        }
    }

    /**
     * 去掉嵌套表列自动生成的隐藏列约束，数据字典生成的DDL不能直接引用这些隐藏列。
     *
     * @param connection 连接
     * @param schema 参数
     * @param tableName 表名称
     * @param definition 参数
     */
    private static String normalizeTableDefinition(Connection connection, String schema,
                                                   String tableName, String definition)
            throws SQLException {
        // DB2没有Oracle嵌套表/隐藏列，DDL直接来自SYSCAT构建结果
        return definition;
    }

    /**
     * 获取视图Definition
     *
     * @param connection 连接
     * @param schema 参数
     * @param viewName 视图名称
     * @return 获取到的视图Definition
     * @throws SQLException 异常
     */
    public static String getViewDefinition(Connection connection, String schema, String viewName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "VIEW", viewName);
            return StringUtil.isBlank(definition) ? buildViewDefinition(connection, schema, viewName) : definition;
        } catch (SQLException ex) {
            return buildViewDefinition(connection, schema, viewName);
        }
    }

    /**
     * 移除视图查询末尾的WITH READ ONLY子句。
     *
     * @param definition 视图查询
     * @return 不包含只读子句的查询
     */
    public static String stripViewReadOnlyClause(String definition) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        String result = definition.strip();
        Matcher matcher = VIEW_READ_ONLY_PATTERN.matcher(result);
        if (matcher.find()) {
            result = result.substring(0, matcher.start()).stripTrailing();
        }
        return result;
    }

    /**
     * 获取FunctionDefinition
     *
     * @param connection 连接
     * @param schema 参数
     * @param functionName function名称
     * @return 获取到的FunctionDefinition
     * @throws SQLException 异常
     */
    public static String getFunctionDefinition(Connection connection, String schema, String functionName) throws SQLException {
        return getFunctionDefinition(connection, schema, functionName, null);
    }

    /**
     * 获取函数定义，可按 SPECIFICNAME 精确定位某个重载。
     *
     * @param connection   连接
     * @param schema       模式名称
     * @param functionName 函数名称
     * @param specificName 具体名称，为空时回落字典序第一个重载
     * @return 获取到的FunctionDefinition
     * @throws SQLException 异常
     */
    public static String getFunctionDefinition(Connection connection, String schema,
                                               String functionName, String specificName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "FUNCTION", functionName);
            return StringUtil.isBlank(definition)
                    ? buildRoutineDefinition(connection, schema, functionName, "FUNCTION", specificName)
                    : definition;
        } catch (SQLException ex) {
            return buildRoutineDefinition(connection, schema, functionName, "FUNCTION", specificName);
        }
    }

    /**
     * 查询索引定义
     *
     * @param connection 连接
     * @param schema     模式名称
     * @param indexName  索引名称
     * @return 索引定义
     * @throws SQLException 异常
     */
    public static String getIndexDefinition(Connection connection, String schema, String indexName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "INDEX", indexName);
            // 元数据接口可能只返回一个终结符（";"），剥掉后才是真正的空定义，
            // 此时必须继续走数据字典兜底，否则调用方会执行空 SQL（DB2 报 -4462）
            String stripped = StringUtil.isBlank(definition) ? "" : stripDefinitionTerminator(definition);
            if (StringUtil.isNotBlank(stripped)) {
                return stripped;
            }
        } catch (SQLException ignored) {
            // 权限不足等场景，降级为从数据字典构建
        }
        return buildIndexDefinition(connection, schema, indexName);
    }

    /**
     * 根据数据字典构建索引定义
     *
     * @param connection 连接
     * @param schema     模式名称
     * @param indexName  索引名称
     * @return 索引定义
     * @throws SQLException 异常
     */
    private static String buildIndexDefinition(Connection connection, String schema, String indexName) throws SQLException {
        Db2Index index = new Db2Index();
        index.setSchema(schema);
        index.setName(indexName);
        String sql = """
                SELECT I.TABNAME,
                       CASE WHEN I.UNIQUERULE IN ('U', 'P') THEN 'UNIQUE' ELSE 'NONUNIQUE' END AS UNIQUENESS,
                       I.INDEXTYPE,
                       C.COLNAME
                FROM SYSCAT.INDEXES I
                JOIN SYSCAT.INDEXCOLUSE C
                  ON I.INDSCHEMA = C.INDSCHEMA
                 AND I.INDNAME = C.INDNAME
                WHERE I.INDSCHEMA = ?
                AND I.INDNAME = ?
                ORDER BY C.COLSEQ
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, indexName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    index.setTableName(resultSet.getString(1));
                    index.type(resultSet.getString(3), "UNIQUE".equals(resultSet.getString(2)) ? 0 : 1);
                    index.addColumn(resultSet.getString(4));
                }
            }
        }
        if (StringUtil.isBlank(index.getTableName()) || CollectionUtil.isEmpty(index.getColumns())) {
            return "";
        }
        return buildCreateIndexSql(schema, index);
    }

    /**
     * 按数据字典信息拼接创建索引语句
     * <p>
     * DBMS_METADATA不可用时（如权限不足）作为索引定义的兜底。
     *
     * @param schema 模式名称
     * @param index  索引
     * @return 创建索引语句
     */
    static String buildCreateIndexSql(String schema, Db2Index index) {
        StringBuilder definition = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            definition.append("UNIQUE ");
        }
        // 【已取代】CLUSTER 不能作为 CREATE 前缀（SQLCODE=-104）。
        // DB2 聚簇索引语法为 CREATE [UNIQUE] INDEX ... (cols) CLUSTER，见下方列列表之后的输出。
        // if (StringUtil.equalsAnyIgnoreCase(index.methodName(), "CLUS", "CLUSTER", "CLUSTERED")) {
        //     definition.append("CLUSTER ");
        // }
        definition.append("INDEX ");
        definition.append(DBUtil.wrap(schema, index.getName(), DBDialect.DB2));
        definition.append(" ON ");
        definition.append(DBUtil.wrap(schema, index.getTableName(), DBDialect.DB2));
        definition.append(" (");
        for (int i = 0; i < index.getColumns().size(); i++) {
            if (i > 0) {
                definition.append(",");
            }
            definition.append(DBUtil.wrap(index.getColumns().get(i).getColumnName(), DBDialect.DB2));
        }
        definition.append(")");
        // DB2 LUW 聚簇索引的 CLUSTER 是列列表之后的索引选项
        if (StringUtil.equalsAnyIgnoreCase(index.methodName(), "CLUS", "CLUSTER", "CLUSTERED")) {
            definition.append(" CLUSTER");
        }
        return definition.toString();
    }

    /**
     * 移除定义末尾的语句结束符
     *
     * @param definition 定义
     * @return 定义
     */
    private static String stripDefinitionTerminator(String definition) {
        String result = definition == null ? "" : definition.strip();
        while (result.endsWith(";")) {
            result = result.substring(0, result.length() - 1).stripTrailing();
        }
        return result;
    }

    /**
     * 获取ProcedureDefinition
     *
     * @param connection 连接
     * @param schema 参数
     * @param procedureName procedure名称
     * @return 获取到的ProcedureDefinition
     * @throws SQLException 异常
     */
    public static String getProcedureDefinition(Connection connection, String schema, String procedureName) throws SQLException {
        return getProcedureDefinition(connection, schema, procedureName, null);
    }

    /**
     * 获取过程定义，可按 SPECIFICNAME 精确定位某个重载。
     *
     * @param connection   连接
     * @param schema       模式
     * @param procedureName 过程名称
     * @param specificName 具体名称，为空时回落字典序第一个重载
     * @return 获取到的ProcedureDefinition
     * @throws SQLException 异常
     */
    public static String getProcedureDefinition(Connection connection, String schema,
                                                String procedureName, String specificName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "PROCEDURE", procedureName);
            return StringUtil.isBlank(definition)
                    ? buildRoutineDefinition(connection, schema, procedureName, "PROCEDURE", specificName)
                    : definition;
        } catch (SQLException ex) {
            return buildRoutineDefinition(connection, schema, procedureName, "PROCEDURE", specificName);
        }
    }

    /**
     * 获取TriggerDefinition
     *
     * @param connection 连接
     * @param schema 参数
     * @param triggerName trigger名称
     * @return 获取到的TriggerDefinition
     * @throws SQLException 异常
     */
    public static String getTriggerDefinition(Connection connection, String schema, String triggerName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "TRIGGER", triggerName);
            return StringUtil.isBlank(definition)
                    ? normalizeTriggerDefinition(buildTriggerDefinition(connection, schema, triggerName))
                    : normalizeTriggerDefinition(definition);
        } catch (SQLException ex) {
            return normalizeTriggerDefinition(buildTriggerDefinition(connection, schema, triggerName));
        }
    }

    /**
     * 获取SequenceDefinition
     *
     * @param connection 连接
     * @param schema 参数
     * @param sequenceName sequence名称
     * @return 获取到的SequenceDefinition
     * @throws SQLException 异常
     */
    public static String getSequenceDefinition(Connection connection, String schema, String sequenceName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "SEQUENCE", sequenceName);
            return StringUtil.isBlank(definition) ? buildSequenceDefinition(connection, schema, sequenceName) : definition;
        } catch (SQLException ex) {
            return buildSequenceDefinition(connection, schema, sequenceName);
        }
    }

    /**
     * 获取类型Definition
     *
     * @param connection 连接
     * @param schema 参数
     * @param typeName 类型名称
     * @return 获取到的类型Definition
     * @throws SQLException 异常
     */
    public static String getTypeDefinition(Connection connection, String schema, String typeName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "TYPE", typeName);
            return StringUtil.isBlank(definition)
                    ? buildTypeDefinition(connection, schema, typeName)
                    : definition;
        } catch (SQLException ex) {
            return buildTypeDefinition(connection, schema, typeName);
        }
    }

    /**
     * 获取类型内容Definition
     *
     * @param connection 连接
     * @param schema 参数
     * @param typeName 类型名称
     * @return 获取到的类型内容Definition
     * @throws SQLException 异常
     */
    public static String getTypeBodyDefinition(Connection connection, String schema, String typeName) throws SQLException {
        try {
            String definition = getMetadataDefinition(connection, schema, "TYPE BODY", typeName);
            return StringUtil.isBlank(definition)
                    ? buildTypeBodyDefinition(connection, schema, typeName)
                    : definition;
        } catch (SQLException ex) {
            return buildTypeBodyDefinition(connection, schema, typeName);
        }
    }

    /**
     * 基于SYSCAT.DATATYPES生成DB2 DISTINCT TYPE的DDL。
     *
     * @param connection 连接
     * @param schema 参数
     * @param typeName 类型名称
     */
    private static String buildTypeDefinition(Connection connection, String schema, String typeName)
            throws SQLException {
        // SYSCAT.DATATYPES 的来源类型列名是 SOURCENAME，没有 SOURCETYPENAME
        String sql = """
                SELECT METATYPE, SOURCENAME, LENGTH, SCALE
                FROM SYSCAT.DATATYPES
                WHERE TYPESCHEMA = ? AND TYPENAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, typeName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return "";
                }
                String metaType = StringUtil.trim(resultSet.getString(1));
                if (!StringUtil.equalsIgnoreCase(metaType, "T")) {
                    // DB2结构化类型已废弃，且没有Oracle对象类型对应语法
                    return "";
                }
                return buildDistinctTypeDefinition(schema, typeName,
                        StringUtil.trim(resultSet.getString(2)), resultSet.getInt(3), resultSet.getInt(4));
            }
        }
    }

    /**
     * 根据 SYSCAT.DATATYPES 的元数据生成 DISTINCT TYPE 定义。
     * <p>
     * DB2 的 DISTINCT TYPE 只能基于内置类型，CREATE TYPE 中不能给内置类型加模式前缀；
     * 目录里的 SOURCESCHEMA 虽然是 SYSIBM，生成 {@code AS "SYSIBM"."VARCHAR"(10)}
     * 会报 SQLCODE=-104。LENGTH 对 DECIMAL/NUMERIC 表示精度（不是字节数），不能减 2。
     *
     * @param schema     类型所在模式
     * @param typeName   类型名
     * @param sourceType 来源内置类型名
     * @param length     长度或精度
     * @param scale      小数位数
     * @return 可执行的 CREATE TYPE 语句
     */
    static String buildDistinctTypeDefinition(String schema, String typeName, String sourceType,
                                              int length, int scale) {
        String type = StringUtil.blankToDefault(sourceType, "");
        String upper = type.toUpperCase(Locale.ROOT);
        if (length > 0 && (upper.contains("CHAR") || upper.contains("BINARY"))) {
            type += "(" + length + ")";
        } else if (length > 0 && (upper.contains("DECIMAL") || upper.contains("NUMERIC"))) {
            type += "(" + length + "," + Math.max(0, scale) + ")";
        }
        return "CREATE TYPE " + DBUtil.wrap(schema, typeName, DBDialect.DB2) + " AS " + type;
    }

    /**
     * 获取类型值
     *
     * @param owner 参数
     * @param type 类型
     * @param length 长度
     * @param precision 参数
     * @param scale 参数
     * @param charUsed 字符Used
     * @return 结果字符串
     */
    private static String typeValue(String owner, String type, Object length, Object precision,
                                    Object scale, String charUsed) {
        String typeName = StringUtil.isBlank(owner)
                ? type : DBUtil.wrap(owner, type, DBDialect.DB2);
        if (StringUtil.isBlank(typeName) || typeName.contains("(")) {
            return typeName;
        }
        String upper = typeName.toUpperCase(Locale.ROOT);
        if ((upper.contains("CHAR") || upper.startsWith("RAW"))
                && length instanceof Number number && number.intValue() > 0) {
            return typeName + "(" + number.intValue()
                    + ("C".equalsIgnoreCase(charUsed) ? " CHAR" : "") + ")";
        }
        // DB2 LUW 的精确数值类型为 DECIMAL/NUMERIC，DECFLOAT 使用精度 16/34
        if (StringUtil.containsAnyIgnoreCase(upper, "DECIMAL", "NUMERIC", "DECFLOAT", "NUMBER")
                && precision instanceof Number p && p.intValue() > 0) {
            String result = typeName + "(" + p.intValue();
            if (scale instanceof Number s && s.intValue() >= 0) {
                result += "," + s.intValue();
            }
            return result + ")";
        }
        return typeName;
    }

    /**
     * 构建类型内容Definition
     *
     * @param connection 连接
     * @param schema 参数
     * @param typeName 类型名称
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static String buildTypeBodyDefinition(Connection connection, String schema, String typeName)
            throws SQLException {
        // DB2 DISTINCT TYPE没有类型体概念
        return "";
    }

    /**
     * 获取MetadataDefinition
     *
     * @param connection 连接
     * @param schema 参数
     * @param objectType 对象类型
     * @param objectName 对象名称
     * @return 获取到的MetadataDefinition
     * @throws SQLException 异常
     */
    private static String getMetadataDefinition(Connection connection, String schema, String objectType, String objectName) throws SQLException {
        // DB2 LUW没有Oracle DBMS_METADATA.GET_DDL，DDL统一从SYSCAT目录视图构建
        return "";
    }

    /**
     * 构建视图Definition
     *
     * @param connection 连接
     * @param schema 参数
     * @param viewName 视图名称
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static String buildViewDefinition(Connection connection, String schema, String viewName) throws SQLException {
        String sql = "SELECT TEXT FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ? AND VIEWNAME = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return "";
                }
                return normalizeViewDefinition(schema, viewName, resultSet.getString(1));
            }
        }
    }

    /**
     * 规范 SYSCAT.VIEWS.TEXT：已经是 CREATE VIEW 语句时直接返回，否则补上 CREATE VIEW 头部。
     *
     * @param schema   模式名
     * @param viewName 视图名
     * @param text     目录中的视图定义
     * @return 可执行的创建视图语句
     */
    static String normalizeViewDefinition(String schema, String viewName, String text) {
        String definition = stripDefinitionTerminator(text).strip();
        if (CREATE_VIEW_PATTERN.matcher(definition).find()) {
            return definition;
        }
        return "CREATE VIEW " + DBUtil.wrap(schema, viewName, DBDialect.DB2) + " AS\n" + definition;
    }

    /**
     * 构建RoutineDefinition
     *
     * @param connection 连接
     * @param schema 参数
     * @param routineName routine名称
     * @param routineType routine类型
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static String buildRoutineDefinition(Connection connection, String schema, String routineName, String routineType) throws SQLException {
        return buildRoutineDefinition(connection, schema, routineName, routineType, null);
    }

    /**
     * 按数据字典构建例程定义，可按 SPECIFICNAME 精确定位重载。
     *
     * @param connection   连接
     * @param schema       模式
     * @param routineName  例程名称
     * @param routineType  例程类型（FUNCTION/PROCEDURE）
     * @param specificName 具体名称，为空时取字典序第一个重载
     * @return 例程定义
     * @throws SQLException 异常
     */
    private static String buildRoutineDefinition(Connection connection, String schema, String routineName,
                                                 String routineType, String specificName) throws SQLException {
        // DB2 允许同名例程（重载），用第一个 SPECIFICNAME 精确定位，确保 DDL 与参数查询取同一重载
        String targetSpecificName = StringUtil.isNotBlank(specificName)
                ? specificName
                : firstRoutineSpecificName(connection, schema, routineName, routineType);
        if (StringUtil.isBlank(targetSpecificName)) {
            return "";
        }
        String sql = """
                SELECT TEXT
                FROM SYSCAT.ROUTINES
                WHERE ROUTINESCHEMA = ?
                AND ROUTINENAME = ?
                AND ROUTINETYPE = ?
                AND SPECIFICNAME = ?
                AND TEXT IS NOT NULL
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, routineName);
            statement.setString(3, routineType != null && routineType.toUpperCase(Locale.ROOT).startsWith("F") ? "F" : "P");
            statement.setString(4, targetSpecificName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return stripDefinitionTerminator(resultSet.getString(1));
                }
            }
        }
        // 传入的 SPECIFICNAME 在库中已不存在（如上次保存失败/重载被删除，树节点仍缓存旧值）：
        // 回退到按名称取实际存在的字典序第一个重载，避免克隆/查看因陈旧 specificName 直接失败。
        // specificName 本来为空时无需回退（targetSpecificName 已是 firstRoutineSpecificName 的结果）。
        if (StringUtil.isNotBlank(specificName)) {
            return buildRoutineDefinition(connection, schema, routineName, routineType, null);
        }
        return "";
    }

    /**
     * 取同名例程（重载）中字典序第一个 SPECIFICNAME。
     * <p>
     * DB2 允许同一模式下存在多个同名函数/过程，名称本身不能唯一定位；
     * DDL 构建与参数查询统一用这一口径，避免各取一个重载导致数据错位。
     *
     * @param connection  连接
     * @param schema      模式
     * @param routineName 例程名称
     * @param routineType 例程类型（FUNCTION/PROCEDURE）
     * @return 第一个 SPECIFICNAME，不存在时返回 null
     */
    public static String firstRoutineSpecificName(Connection connection, String schema,
                                                  String routineName, String routineType) throws SQLException {
        String sql = """
                SELECT SPECIFICNAME
                FROM SYSCAT.ROUTINES
                WHERE ROUTINESCHEMA = ?
                AND ROUTINENAME = ?
                AND ROUTINETYPE = ?
                AND TEXT IS NOT NULL
                ORDER BY SPECIFICNAME
                FETCH FIRST 1 ROW ONLY
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, routineName);
            statement.setString(3, routineType != null && routineType.toUpperCase(Locale.ROOT).startsWith("F") ? "F" : "P");
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    /**
     * 构建TriggerDefinition
     *
     * @param connection 连接
     * @param schema 参数
     * @param triggerName trigger名称
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static String buildTriggerDefinition(Connection connection, String schema, String triggerName) throws SQLException {
        String sql = "SELECT TEXT FROM SYSCAT.TRIGGERS WHERE TRIGSCHEMA = ? AND TRIGNAME = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, triggerName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return "";
                }
                String text = resultSet.getString(1);
                return StringUtil.isBlank(text) ? "" : stripDefinitionTerminator(text);
            }
        }
    }

    /**
     * 规范触发器 WHEN 条件，Db2 要求 WHEN 后的条件使用括号包裹。
     *
     * @param definition 触发器定义
     * @return 规范后的触发器定义
     */
    public static String normalizeTriggerDefinition(String definition) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        definition = TRIGGER_ALTER_SUFFIX_PATTERN.matcher(definition).replaceFirst("");
        int whenIndex = indexOfKeyword(definition, "WHEN");
        if (whenIndex < 0) {
            return definition;
        }
        int conditionStart = whenIndex + "WHEN".length();
        while (conditionStart < definition.length() && Character.isWhitespace(definition.charAt(conditionStart))) {
            conditionStart++;
        }
        if (conditionStart < definition.length() && definition.charAt(conditionStart) == '(') {
            return definition;
        }
        int beginIndex = indexOfKeyword(definition, "BEGIN", conditionStart);
        if (beginIndex < conditionStart) {
            return definition;
        }
        String condition = definition.substring(conditionStart, beginIndex).strip();
        if (condition.isEmpty()) {
            return definition;
        }
        return definition.substring(0, conditionStart)
                + "(" + condition + ") "
                + definition.substring(beginIndex);
    }

    /**
     * 判断定义文本是否为完整的 CREATE 语句。
     *
     * @param definition 定义文本
     * @return 结果
     */
    public static boolean isCreateDdl(String definition) {
        return StringUtil.isNotBlank(definition)
                && definition.strip().matches("(?is)^CREATE\\s+.*");
    }

    /**
     * 从 SYSCAT.ROUTINES.TEXT 的完整 CREATE 语句中取出例程体。
     * <p>
     * DB2 的例程定义没有 Oracle 那样的 AS 分隔，SQL PL 直接使用 BEGIN ATOMIC；
     * 若把完整 CREATE 语句当成例程体，设计页修改参数后生成的 DDL 仍会带着目录里的旧参数。
     *
     * @param createDefinition 目录中的完整定义或已经是例程体的文本
     * @return 例程体
     */
    public static String extractRoutineBody(String createDefinition) {
        if (StringUtil.isBlank(createDefinition)) {
            return "";
        }
        String definition = stripDefinitionTerminator(createDefinition);
        if (!isCreateDdl(definition)) {
            return definition;
        }
        Matcher matcher = ROUTINE_BODY_BEGIN_PATTERN.matcher(definition);
        if (matcher.find()) {
            return definition.substring(matcher.start()).strip();
        }
        matcher = ROUTINE_BODY_AS_PATTERN.matcher(definition);
        if (matcher.find()) {
            return definition.substring(matcher.end()).strip();
        }
        matcher = ROUTINE_BODY_RETURN_PATTERN.matcher(definition);
        if (matcher.find()) {
            return definition.substring(matcher.start()).strip();
        }
        return "";
    }

    /**
     * 为修改例程的 DDL 补上 OR REPLACE，已经是 CREATE OR REPLACE 时保持不变。
     *
     * @param ddl 例程 DDL
     * @return 带且仅带一处 OR REPLACE 的 DDL
     */
    public static String ensureCreateOrReplace(String ddl) {
        if (StringUtil.isBlank(ddl) || CREATE_OR_REPLACE_PATTERN.matcher(ddl).find()) {
            return ddl;
        }
        return ddl.replaceFirst("(?i)^\\s*CREATE\\s+", "CREATE OR REPLACE ");
    }

    /**
     * 将例程（函数/存储过程）主体规范为 DB2 LUW 可执行的 SQL PL 复合语句。
     * <p>
     * DB2 使用 BEGIN ATOMIC ... END 的复合语句，并且复合语句末尾不带分号。
     *
     * @param definition 例程定义
     * @return DB2 可执行的例程主体
     */
    public static String normalizeDb2RoutineBody(String definition) {
        return normalizeDb2RoutineBody(definition, true);
    }

    /**
     * 将例程（函数/存储过程）主体规范为 DB2 LUW 可执行的 SQL PL 复合语句。
     * <p>普通例程使用 BEGIN ATOMIC ... END；含 OUT/INOUT 参数的编译型 SQL 标量函数
     * 必须使用 BEGIN ... END（BEGIN ATOMIC 会被拒绝，报 SQLSTATE 42613/42703）。</p>
     *
     * @param definition 例程定义
     * @param atomic     是否使用 BEGIN ATOMIC
     * @return DB2 可执行的例程主体
     */
    public static String normalizeDb2RoutineBody(String definition, boolean atomic) {
        String beginKeyword = atomic ? "BEGIN ATOMIC" : "BEGIN";
        if (StringUtil.isBlank(definition)) {
            return beginKeyword + " END";
        }
        String body = definition.strip();
        while (body.endsWith("/") || body.endsWith(";")) {
            body = body.substring(0, body.length() - 1).stripTrailing();
        }
        if (body.matches("(?is)^BEGIN\\s+ATOMIC\\b.*")) {
            // 已包含复合语句关键字；编译型输出参数函数需要去掉 ATOMIC 统一为 BEGIN...END。
            if (!atomic) {
                body = "BEGIN" + body.substring("BEGIN ATOMIC".length());
            }
        } else if (body.matches("(?is)^BEGIN\\b.*")) {
            if (atomic) {
                body = "BEGIN ATOMIC" + body.substring("BEGIN".length());
            }
        } else if (body.matches("(?is)^DECLARE\\b.*")) {
            body = beginKeyword + " " + body;
            if (!body.matches("(?is).*\\bEND\\s*$")) {
                body += " END";
            }
        } else {
            body = beginKeyword + " " + body + " END";
        }
        return terminateDb2AtomicBody(body);
    }

    /**
     * 判断参数定义片段是否包含 OUT/INOUT 模式
     *
     * @param params 已拼接的参数定义
     * @return 存在输出参数时返回 true
     */
    private static boolean hasRoutineOutputParam(String params) {
        if (StringUtil.isBlank(params)) {
            return false;
        }
        return Pattern.compile("(?is)(?:^|,)\\s*(?:OUT|INOUT|IN\\s+OUT)\\b").matcher(params).find();
    }

    /**
     * 从 DB2 例程完整 CREATE 语句中解析参数模式（位置从 1 开始）。
     * <p>SYSCAT.ROUTINEPARMS 不记录参数方向，DB2 JCC 也不提供函数参数的方向元数据，
     * 因此函数参数的 OUT/INOUT 方向需从 SYSCAT.ROUTINES.TEXT 的 CREATE 语句参数列表解析。</p>
     *
     * @param createDefinition 例程完整 CREATE 语句
     * @return 参数位置到模式（IN/OUT/IN/OUT）的映射
     */
    public static Map<Integer, String> parseRoutineParamModes(String createDefinition) {
        Map<Integer, String> modes = new java.util.LinkedHashMap<>();
        if (StringUtil.isBlank(createDefinition)) {
            return modes;
        }
        int start = createDefinition.indexOf('(');
        if (start < 0) {
            return modes;
        }
        int depth = 0;
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        int end = -1;
        for (int i = start; i < createDefinition.length(); i++) {
            char ch = createDefinition.charAt(i);
            if (inSingleQuote) {
                if (ch == '\'') {
                    if (i + 1 < createDefinition.length() && createDefinition.charAt(i + 1) == '\'') {
                        i++;
                    } else {
                        inSingleQuote = false;
                    }
                }
            } else if (inDoubleQuote) {
                if (ch == '"') {
                    if (i + 1 < createDefinition.length() && createDefinition.charAt(i + 1) == '"') {
                        i++;
                    } else {
                        inDoubleQuote = false;
                    }
                }
            } else if (ch == '\'') {
                inSingleQuote = true;
            } else if (ch == '"') {
                inDoubleQuote = true;
            } else if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
                if (depth == 0) {
                    end = i;
                    break;
                }
            }
        }
        if (end < 0) {
            return modes;
        }
        String content = createDefinition.substring(start + 1, end);
        StringBuilder segment = new StringBuilder();
        depth = 0;
        inSingleQuote = false;
        inDoubleQuote = false;
        int position = 1;
        for (int i = 0; i <= content.length(); i++) {
            char ch = i < content.length() ? content.charAt(i) : ',';
            boolean separator = ch == ',' && depth == 0 && !inSingleQuote && !inDoubleQuote;
            if (separator) {
                String paramText = segment.toString().strip();
                if (!paramText.isEmpty()) {
                    String upper = paramText.toUpperCase(Locale.ROOT);
                    if (upper.matches("^IN\\s+OUT\\b.*") || upper.matches("^INOUT\\b.*")) {
                        modes.put(position++, "IN/OUT");
                    } else if (upper.matches("^OUT\\b.*")) {
                        modes.put(position++, "OUT");
                    } else {
                        modes.put(position++, "IN");
                    }
                }
                segment.setLength(0);
                continue;
            }
            if (inSingleQuote) {
                if (ch == '\'' && i + 1 < content.length() && content.charAt(i + 1) == '\'') {
                    segment.append(ch).append(ch);
                    i++;
                } else if (ch == '\'') {
                    inSingleQuote = false;
                    segment.append(ch);
                } else {
                    segment.append(ch);
                }
            } else if (inDoubleQuote) {
                if (ch == '"' && i + 1 < content.length() && content.charAt(i + 1) == '"') {
                    segment.append(ch).append(ch);
                    i++;
                } else if (ch == '"') {
                    inDoubleQuote = false;
                    segment.append(ch);
                } else {
                    segment.append(ch);
                }
            } else if (ch == '\'') {
                inSingleQuote = true;
                segment.append(ch);
            } else if (ch == '"') {
                inDoubleQuote = true;
                segment.append(ch);
            } else if (ch == '(') {
                depth++;
                segment.append(ch);
            } else if (ch == ')') {
                depth--;
                segment.append(ch);
            } else {
                segment.append(ch);
            }
        }
        return modes;
    }

    /**
     * 拼接例程参数定义，DB2 的参数直接写在括号内。
     *
     * @param params 参数列表
     * @return 参数字符串，无参数时返回 null
     */
    public static String buildRoutineParams(java.util.List<Db2RoutineParam> params) {
        if (CollectionUtil.isEmpty(params)) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (Db2RoutineParam routineParam : params) {
            if (routineParam.isDeleted()) {
                continue;
            }
            if (StringUtil.isNotEmpty(builder)) {
                builder.append(",\n");
            }
            builder.append(routineParam.getDefinition());
        }
        return builder.toString();
    }

    /**
     * 构造 DB2 LUW 的例程DDL。
     * <p>
     * DB2 使用 LANGUAGE SQL 声明例程语言，没有 Oracle 的 AUTHID / PARALLEL_ENABLE /
     * RESULT_CACHE / PIPELINED 等子句，因此这些特性不会输出。
     *
     * @param routineType  例程类型（FUNCTION / PROCEDURE）
     * @param schema       模式名称
     * @param routineName  例程名称
     * @param params       参数定义（已拼接好的括号内内容，可为空）
     * @param returnType   返回类型（函数使用，可为空）
     * @param characteristic 特性描述（用于判断 DETERMINISTIC）
     * @param definition   例程体
     * @return 例程DDL
     */
    public static String buildRoutineDdl(String routineType, String schema, String routineName,
                                         String params, String returnType, String characteristic,
                                         String definition) {
        return buildRoutineDdl(routineType, schema, routineName, params, returnType,
                characteristic, null, definition);
    }

    /**
     * 构造 DB2 LUW 的例程DDL。
     *
     * @param routineType    例程类型（FUNCTION / PROCEDURE）
     * @param schema         模式名称
     * @param routineName    例程名称
     * @param params         参数定义（已拼接好的括号内内容，可为空）
     * @param returnType     返回类型（函数使用，可为空）
     * @param characteristic 特性描述（用于判断 DETERMINISTIC）
     * @param securityType   Oracle 的 AUTHID 类型，DB2 不使用该子句，仅为兼容签名保留
     * @param definition     例程体
     * @return 例程DDL
     */
    public static String buildRoutineDdl(String routineType, String schema, String routineName,
                                         String params, String returnType, String characteristic,
                                         String securityType, String definition) {
        // 已是完整DDL时直接返回，避免重复拼接头部
        if (isCreateDdl(definition)) {
            String ddl = definition.strip();
            while (ddl.endsWith("/") || ddl.endsWith(";")) {
                ddl = ddl.substring(0, ddl.length() - 1).stripTrailing();
            }
            return ddl;
        }
        StringBuilder builder = new StringBuilder("CREATE ");
        builder.append(StringUtil.blankToDefault(routineType, "PROCEDURE").strip().toUpperCase(Locale.ROOT))
                .append(" ").append(DBUtil.wrap(schema, routineName, DBDialect.DB2));
        if (StringUtil.isNotBlank(params)) {
            builder.append(" (").append(params.strip()).append(")");
        } else {
            // DB2 LUW 的函数/过程即使没有参数也必须写出空参数列表 ()，
            // 否则 CREATE FUNCTION/PROCEDURE 会在限定名后直接报 SQLCODE=-104。
            builder.append(" ()");
        }
        if ("FUNCTION".equalsIgnoreCase(routineType) && StringUtil.isNotBlank(returnType)) {
            builder.append("\nRETURNS ").append(returnType.strip());
        }
        builder.append("\nLANGUAGE SQL");
        if (StringUtil.containsIgnoreCase(characteristic, "DETERMINISTIC")) {
            builder.append("\nDETERMINISTIC");
        }
        // 含 OUT/INOUT 的 DB2 SQL 标量函数必须使用编译型 BEGIN...END 体；
        // BEGIN ATOMIC 仅用于普通例程（实测 11.5 对输出模式函数报 SQLSTATE 42613/42703）。
        boolean outputFunction = "FUNCTION".equalsIgnoreCase(routineType) && hasRoutineOutputParam(params);
        builder.append("\n").append(normalizeDb2RoutineBody(definition, !outputFunction));
        return builder.toString();
    }

    /**
     * 构造可重复执行的 DB2 删除语句。对象不存在时忽略，其他错误继续抛出。
     *
     * @param objectType 对象类型
     * @param objectName 对象名称
     * @return 删除语句块
     */
    public static String buildDropIfExistsSql(String objectType, String objectName) {
        return buildDropIfExistsSql(objectType, objectName, "");
    }

    /**
     * 构造可重复执行的 Db2 删除语句。
     *
     * @param objectType 对象类型
     * @param objectName 对象名称
     * @param options    删除选项
     * @return 删除语句块
     */
    public static String buildDropIfExistsSql(String objectType, String objectName, String options) {
        String dropSql = "DROP " + objectType + " " + DBUtil.wrap(objectName, DBDialect.DB2);
        if (StringUtil.isNotBlank(options)) {
            String option = options.strip().replaceAll("\\s+", " ");
            // DB2 LUW 不支持 Oracle 的 FORCE / CASCADE CONSTRAINTS；
            // 实测 DB2 11.5 的 DROP TABLE 也不接受单独的 CASCADE，统一忽略这些选项。
            if (!StringUtil.equalsIgnoreCase(option, "FORCE")
                    && !StringUtil.equalsIgnoreCase(option, "CASCADE")
                    && !StringUtil.equalsIgnoreCase(option, "CASCADE CONSTRAINTS")) {
                dropSql += " " + option;
            }
        }
        // DB2 LUW 没有匿名 PL/SQL 块，也没有 DROP ... IF EXISTS，
        // 因此只生成单条 DROP 语句，由调用方通过 isObjectNotExists 忽略对象不存在的错误。
        return dropSql + ";";

        // 原Oracle实现：通过匿名块捕获对象不存在的异常，DB2 LUW 不支持该写法
        //        return """
        //                BEGIN
        //                    EXECUTE IMMEDIATE '%s';
        //                EXCEPTION
        //                    WHEN OTHERS THEN
        //                        IF SQLCODE NOT IN (-942, -2289, -4043, -4080, -32794) THEN
        //                            RAISE;
        //                        END IF;
        //                END;
        //                /
        //                """.formatted(dropSql.replace("'", "''"));
    }

    /**
     * 构造 DB2 重启 IDENTITY 计数器的语句。
     * <p>
     * DB2 LUW 不支持 Oracle 的 ALTER TABLE ... MODIFY (col GENERATED ... START WITH n)，
     * 必须使用 ALTER COLUMN ... RESTART WITH。
     *
     * @param tableName  表名
     * @param columnName 自增列名
     * @param nextValue  下一个自增值
     * @return 可执行的 DB2 语句
     */
    public static String buildIdentityRestartSql(String tableName, String columnName, BigDecimal nextValue) {
        return "ALTER TABLE " + DBUtil.wrap(tableName, DBDialect.DB2)
                + " ALTER COLUMN " + DBUtil.wrap(columnName, DBDialect.DB2)
                + " RESTART WITH " + nextValue.toPlainString() + ";";
    }

    /**
     * 判断异常是否为 Db2 对象不存在。
     *
     * @param throwable 异常
     * @return 结果
     */
    public static boolean isObjectNotExists(Throwable throwable) {
        Throwable cause = throwable;
        while (cause != null) {
            if (cause instanceof SQLException) {
                // DB2 LUW：-204/-219 对象不存在，-601 对象已存在，-530 约束冲突
                int errorCode = ((SQLException) cause).getErrorCode();
                if (errorCode == -204 || errorCode == -219 || errorCode == -601 || errorCode == -530) {
                    return true;
                }
            }
            String message = cause.getMessage();
            if (StringUtil.isNotBlank(message) && OBJECT_NOT_EXISTS_PATTERN.matcher(message).find()) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    /**
     * 判断是否为表空间不可用错误。
     *
     * @param throwable 异常
     * @return 结果
     */
    public static boolean isTablespaceUnavailable(Throwable throwable) {
        Throwable cause = throwable;
        while (cause != null) {
            if (cause instanceof SQLException) {
                // DB2 LUW：-290 表空间未分配，-964 表空间不可用
                int errorCode = ((SQLException) cause).getErrorCode();
                if (errorCode == -290 || errorCode == -964) {
                    return true;
                }
            }
            String message = cause.getMessage();
            if (StringUtil.isNotBlank(message)
                    && (message.contains("SQL0290N") || message.contains("SQL0964C"))) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    /**
     * 判断是否为可忽略的删除对象不存在错误。
     *
     * @param sql SQL语句
     * @param ex  异常
     * @return 结果
     */
    public static boolean isIgnorableDropError(String sql, Throwable ex) {
        if (StringUtil.isBlank(sql)
                || !StringUtil.startWithIgnoreCase(stripLeadingComments(sql), "DROP ")) {
            return false;
        }
        // -204/-219 对象不存在、-601 已存在、-530 约束冲突
        if (isObjectNotExists(ex)) {
            return true;
        }
        // -476(42725) 同名重载歧义、-658(42917) 对象被依赖：
        // 都是旧库残留对象删不掉，继续运行后续 CREATE 才是正确行为，不能中断整份 SQL
        if (isDropDependencyError(ex)) {
            return true;
        }
        Throwable cause = ex;
        while (cause != null) {
            if (cause instanceof SQLException sqlEx && sqlEx.getErrorCode() == -476) {
                return true;
            }
            String message = cause.getMessage();
            if (StringUtil.isNotBlank(message) && message.contains("SQLSTATE=42725")) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    /**
     * 判断异常是否为 DB2 对象被依赖而无法删除（-658 / 42917）。
     *
     * @param ex 异常
     * @return 结果
     */
    public static boolean isDropDependencyError(Throwable ex) {
        Throwable cause = ex;
        while (cause != null) {
            if (cause instanceof SQLException sqlEx && sqlEx.getErrorCode() == -658) {
                return true;
            }
            String message = cause.getMessage();
            if (StringUtil.isNotBlank(message) && DROP_DEPENDENCY_PATTERN.matcher(message).find()) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    /**
     * 去除SQL前导空白与注释。
     *
     * @param sql SQL语句
     * @return 去除后的SQL
     */
    public static String stripLeadingComments(String sql) {
        if (sql == null) {
            return "";
        }
        String result = sql.stripLeading();
        while (!result.isEmpty()) {
            if (result.startsWith("/*")) {
                int end = result.indexOf("*/", 2);
                if (end < 0) {
                    return result;
                }
                result = result.substring(end + 2).stripLeading();
            } else if (result.startsWith("--")) {
                int end = result.indexOf('\n');
                if (end < 0) {
                    return "";
                }
                result = result.substring(end + 1).stripLeading();
            } else {
                break;
            }
        }
        return result;
    }

    /**
     * 构建SequenceDefinition
     *
     * @param connection 连接
     * @param schema 参数
     * @param sequenceName sequence名称
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static String buildSequenceDefinition(Connection connection, String schema, String sequenceName) throws SQLException {
        // SYSCAT.SEQUENCES 只有 DATATYPEID，类型名称需要关联 SYSCAT.DATATYPES
        String sql = """
                SELECT S.MINVALUE, S.MAXVALUE, S.INCREMENT, S.START, S.CACHE, S.CYCLE, T.TYPENAME
                FROM SYSCAT.SEQUENCES S
                LEFT JOIN SYSCAT.DATATYPES T
                  ON T.TYPEID = S.DATATYPEID
                WHERE S.SEQSCHEMA = ?
                AND S.SEQNAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, sequenceName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return "";
                }
                BigDecimal minValue = resultSet.getBigDecimal(1);
                BigDecimal maxValue = resultSet.getBigDecimal(2);
                BigDecimal incrementBy = resultSet.getBigDecimal(3);
                BigDecimal start = resultSet.getBigDecimal(4);
                BigDecimal cacheSize = resultSet.getBigDecimal(5);
                boolean cycle = StringUtil.equalsIgnoreCase("Y", resultSet.getString(6));
                String dataType = StringUtil.trim(resultSet.getString(7));
                return "CREATE SEQUENCE " + DBUtil.wrap(schema, sequenceName, DBDialect.DB2)
                        + (StringUtil.isBlank(dataType) ? "" : " AS " + dataType)
                        + " START WITH " + decimal(start, BigDecimal.ONE)
                        + " INCREMENT BY " + decimal(incrementBy, BigDecimal.ONE)
                        + " MINVALUE " + decimal(minValue, BigDecimal.ONE)
                        + " MAXVALUE " + decimal(maxValue, new BigDecimal("9223372036854775807"))
                        + (cacheSize == null || cacheSize.signum() <= 0 ? " NO CACHE" : " CACHE " + cacheSize.toPlainString())
                        + (cycle ? " CYCLE" : " NO CYCLE");
            }
        }
    }

    /**
     * 构建表Definition
     *
     * @param connection 连接
     * @param schema 参数
     * @param tableName 表名称
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static String buildTableDefinition(Connection connection, String schema, String tableName) throws SQLException {
        // SYSCAT.COLUMNS 没有 IDENTITYSTART/IDENTITYINCREMENT，
        // 自增的起始值与步长存放在 SYSCAT.COLIDENTATTRIBUTES 中
        String columnSql = """
                SELECT C.COLNAME, C.TYPENAME, C.LENGTH, C.SCALE, C.NULLS, C.DEFAULT, C.GENERATED, C.IDENTITY,
                       IA.START AS "IDENTITY_START", IA.INCREMENT AS "IDENTITY_INCREMENT",
                       C.TEXT AS "GENERATED_EXPRESSION"
                FROM SYSCAT.COLUMNS C
                LEFT JOIN SYSCAT.COLIDENTATTRIBUTES IA
                  ON IA.TABSCHEMA = C.TABSCHEMA
                 AND IA.TABNAME = C.TABNAME
                 AND IA.COLNAME = C.COLNAME
                WHERE C.TABSCHEMA = ?
                AND C.TABNAME = ?
                AND C.HIDDEN <> 'Y'
                AND C.HIDDEN <> 'A'
                ORDER BY C.COLNO
                """;
        List<String> definitions = new ArrayList<>();
        // 生成列名称：DB2 不允许 CHECK 约束引用生成列（SQLCODE=-548），需要据此跳过这类冗余约束
        List<String> generatedColumns = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(columnSql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String name = DBUtil.wrap(StringUtil.trim(resultSet.getString(1)), DBDialect.DB2);
                    String dataType = StringUtil.trim(resultSet.getString(2));
                    int dataLength = resultSet.getInt(3);
                    int scale = resultSet.getInt(4);
                    boolean nullable = StringUtil.equalsIgnoreCase("Y", resultSet.getString(5));
                    String defaultValue = resultSet.getString(6);
                    boolean generated = StringUtil.equalsIgnoreCase("A", resultSet.getString(7));
                    boolean identity = StringUtil.equalsIgnoreCase("Y", resultSet.getString(8));
                    String generatedExpression = generatedExpression(
                            resultSet.getString("GENERATED_EXPRESSION"));
                    StringBuilder definition = new StringBuilder(name).append(' ')
                            .append(db2ColumnType(dataType, dataLength, scale));
                    if (identity) {
                        // DB2自增列；BY DEFAULT便于数据导入，GENERATED ALWAYS需OVERRIDING SYSTEM VALUE
                        definition.append(" GENERATED BY DEFAULT AS IDENTITY");
                        long start = resultSet.getLong("IDENTITY_START");
                        long increment = resultSet.getLong("IDENTITY_INCREMENT");
                        if (start != 1 || increment != 1) {
                            definition.append(" (START WITH ").append(start)
                                    .append(" INCREMENT BY ").append(increment).append(')');
                        }
                    } else if (generated && StringUtil.isNotBlank(generatedExpression)) {
                        definition.append(" GENERATED ALWAYS AS (")
                                .append(generatedExpression).append(')');
                        generatedColumns.add(StringUtil.trim(resultSet.getString(1)));
                    } else if (StringUtil.isNotBlank(defaultValue)) {
                        definition.append(" DEFAULT ").append(defaultValue.strip());
                    }
                    if (!nullable) {
                        definition.append(" NOT NULL");
                    }
                    definitions.add("  " + definition);
                }
            }
        }
        definitions.addAll(readTableConstraints(connection, schema, tableName));
        definitions.addAll(readCheckConstraints(connection, schema, tableName, generatedColumns));
        definitions.addAll(readForeignKeyConstraints(connection, schema, tableName));
        String tableNameDefinition = DBUtil.wrap(schema, tableName, DBDialect.DB2);
        String definition = "CREATE TABLE " + tableNameDefinition + " (\n" + String.join(",\n", definitions) + "\n)";
        String tableSpace = readTableSpace(connection, schema, tableName);
        return StringUtil.isBlank(tableSpace)
                ? definition
                : definition + "\nIN " + DBUtil.wrap(tableSpace, DBDialect.DB2);
    }

    /**
     * 读取表Space
     *
     * @param connection 连接
     * @param schema 参数
     * @param tableName 表名称
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static String readTableSpace(Connection connection, String schema, String tableName) throws SQLException {
        String sql = "SELECT TBSPACE FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TABNAME = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? StringUtil.trim(resultSet.getString(1)) : null;
            }
        }
    }

    /**
     * 读取表Constraints
     *
     * @param connection 连接
     * @param schema 参数
     * @param tableName 表名称
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static List<String> readTableConstraints(Connection connection, String schema, String tableName) throws SQLException {
        String sql = """
                SELECT TC.CONSTNAME, TC.TYPE AS CONSTRAINT_TYPE, KC.COLNAME
                FROM SYSCAT.TABCONST TC
                JOIN SYSCAT.KEYCOLUSE KC
                  ON KC.CONSTNAME = TC.CONSTNAME
                 AND KC.TABSCHEMA = TC.TABSCHEMA
                 AND KC.TABNAME = TC.TABNAME
                WHERE TC.TABSCHEMA = ?
                AND TC.TABNAME = ?
                AND TC.TYPE IN ('P', 'U')
                ORDER BY TC.CONSTNAME, KC.COLSEQ
                """;
        Map<String, StringBuilder> columns = new LinkedHashMap<>();
        Map<String, String> types = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String constraintName = StringUtil.trim(resultSet.getString(1));
                    String constraintType = StringUtil.trim(resultSet.getString(2));
                    String columnName = DBUtil.wrap(StringUtil.trim(resultSet.getString(3)), DBDialect.DB2);
                    types.put(constraintName, constraintType);
                    StringBuilder values = columns.computeIfAbsent(constraintName, key -> new StringBuilder());
                    if (!values.isEmpty()) {
                        values.append(", ");
                    }
                    values.append(columnName);
                }
            }
        }
        List<String> definitions = new ArrayList<>();
        columns.forEach((constraintName, columnNames) -> {
            String type = StringUtil.equalsIgnoreCase("P", types.get(constraintName)) ? "PRIMARY KEY" : "UNIQUE";
            definitions.add("  CONSTRAINT " + DBUtil.wrap(constraintName, DBDialect.DB2)
                    + " " + type + " (" + columnNames + ")");
        });
        return definitions;
    }

    /**
     * 读取表上的检查约束。
     *
     * <p>{@code SYSCAT.TABCONST} 里 {@code TYPE='K'} 的记录本身不含表达式，
     * 表达式在 {@code SYSCAT.CHECKS.TEXT}，因此必须单独查询，否则建表 DDL
     * 会丢掉全部 CHECK 约束（转储、传输、克隆都会静默丢约束）。</p>
     *
     * <p>DB2 不接受引用生成列的 CHECK 约束（{@code SQLCODE=-548} / {@code SQLSTATE=42621}，
     * CREATE TABLE 与 ALTER TABLE 均如此），而这类约束的语义已被生成表达式本身保证，
     * 因此按生成列排除，否则整张表在目标库都建不出来。</p>
     *
     * @param connection       连接
     * @param schema           模式
     * @param tableName        表名称
     * @param generatedColumns 生成列名称列表
     * @return 约束定义列表
     * @throws SQLException 异常
     */
    private static List<String> readCheckConstraints(Connection connection, String schema, String tableName,
                                                     List<String> generatedColumns) throws SQLException {
        String sql = """
                SELECT C.CONSTNAME, C.TEXT
                FROM SYSCAT.CHECKS C
                WHERE C.TABSCHEMA = ?
                AND C.TABNAME = ?
                AND C.CONSTNAME <> ''
                ORDER BY C.CONSTNAME
                """;
        List<String> definitions = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String constraintName = StringUtil.trim(resultSet.getString(1));
                    // SYSCAT.CHECKS.TEXT 可能带语句终结符，必须剥掉，否则 CHECK (...) 里会多出一个分号
                    String expression = StringUtil.trim(resultSet.getString(2));
                    if (StringUtil.isBlank(constraintName) || StringUtil.isBlank(expression)) {
                        continue;
                    }
                    while (expression.endsWith(";")) {
                        expression = StringUtil.trim(expression.substring(0, expression.length() - 1));
                    }
                    if (StringUtil.isBlank(expression) || referencesGeneratedColumn(expression, generatedColumns)) {
                        continue;
                    }
                    // 表达式由 DB2 以「已加引号的标识符」形式返回，已带括号时不再重复包裹
                    boolean wrapped = expression.startsWith("(") && expression.endsWith(")");
                    definitions.add("  CONSTRAINT " + DBUtil.wrap(constraintName, DBDialect.DB2)
                            + " CHECK " + (wrapped ? expression : "(" + expression + ")"));
                }
            }
        }
        return definitions;
    }

    /**
     * 判断检查约束的表达式是否引用了生成列。
     *
     * @param expression       约束表达式
     * @param generatedColumns 生成列名称列表
     * @return 是否引用生成列
     */
    private static boolean referencesGeneratedColumn(String expression, List<String> generatedColumns) {
        if (CollectionUtil.isEmpty(generatedColumns)) {
            return false;
        }
        for (String column : generatedColumns) {
            if (StringUtil.equals(column, "")) {
                continue;
            }
            if (expression.contains("\"" + column + "\"")) {
                return true;
            }
        }
        return false;
    }

    /**
     * 读取Foreign键Constraints
     *
     * @param connection 连接
     * @param schema 参数
     * @param tableName 表名称
     * @return 结果字符串
     * @throws SQLException 异常
     */
    private static List<String> readForeignKeyConstraints(Connection connection, String schema, String tableName) throws SQLException {
        String sql = """
                SELECT R.CONSTNAME, K.COLNAME, R.REFTABSCHEMA, R.REFTABNAME, RK.COLNAME, R.DELETERULE
                FROM SYSCAT.REFERENCES R
                JOIN SYSCAT.KEYCOLUSE K
                  ON K.CONSTNAME = R.CONSTNAME
                 AND K.TABSCHEMA = R.TABSCHEMA
                 AND K.TABNAME = R.TABNAME
                LEFT JOIN SYSCAT.KEYCOLUSE RK
                  ON RK.CONSTNAME = R.REFKEYNAME
                 AND RK.TABSCHEMA = R.REFTABSCHEMA
                 AND RK.TABNAME = R.REFTABNAME
                 AND RK.COLSEQ = K.COLSEQ
                WHERE R.TABSCHEMA = ?
                AND R.TABNAME = ?
                ORDER BY R.CONSTNAME, K.COLSEQ
                """;
        Map<String, ForeignKeyDefinition> constraints = new LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String constraintName = StringUtil.trim(resultSet.getString(1));
                    String columnName = DBUtil.wrap(StringUtil.trim(resultSet.getString(2)), DBDialect.DB2);
                    String referencedTable = DBUtil.wrap(StringUtil.trim(resultSet.getString(3)), StringUtil.trim(resultSet.getString(4)), DBDialect.DB2);
                    String referencedColumn = DBUtil.wrap(StringUtil.trim(resultSet.getString(5)), DBDialect.DB2);
                    String deleteRule = db2DeleteRule(StringUtil.trim(resultSet.getString(6)));
                    ForeignKeyDefinition definition = constraints.computeIfAbsent(
                            constraintName, key -> new ForeignKeyDefinition(referencedTable, deleteRule));
                    definition.columns.append(definition.columns.isEmpty() ? "" : ", ").append(columnName);
                    definition.referencedColumns.append(
                            definition.referencedColumns.isEmpty() ? "" : ", ").append(referencedColumn);
                }
            }
        }
        List<String> definitions = new ArrayList<>();
        constraints.forEach((constraintName, foreignKey) -> {
            StringBuilder definition = new StringBuilder("  CONSTRAINT ")
                    .append(DBUtil.wrap(constraintName, DBDialect.DB2))
                    .append(" FOREIGN KEY (").append(foreignKey.columns).append(")")
                    .append(" REFERENCES ").append(foreignKey.referencedTable)
                    .append(" (").append(foreignKey.referencedColumns).append(")");
            // DB2 LUW 的 RESTRICT 与 NO ACTION 是不同的规则（catalog 分别为 R / A），
            // 必须显式输出，否则 SHOW CREATE 回读后再建表会退化为 NO ACTION。
            if (StringUtil.equalsIgnoreCase("NO ACTION", foreignKey.deleteRule)
                    || StringUtil.isBlank(foreignKey.deleteRule)) {
                // 默认规则，省略
            } else {
                definition.append(" ON DELETE ").append(foreignKey.deleteRule);
            }
            definitions.add(definition.toString());
        });
        return definitions;
    }

    /**
     * 获取db2删除规则
     *
     * @param rule 规则
     * @return 结果字符串
     */
    private static String db2DeleteRule(String rule) {
        if (rule == null) {
            return null;
        }
        return switch (rule.toUpperCase(Locale.ROOT)) {
            case "C" -> "CASCADE";
            case "N" -> "SET NULL";
            case "A" -> "NO ACTION";
            case "R" -> "RESTRICT";
            case "S" -> "SET DEFAULT";
            default -> rule;
        };
    }

    private static final class ForeignKeyDefinition {
        private final String referencedTable;
        private final String deleteRule;
        private final StringBuilder columns = new StringBuilder();
        private final StringBuilder referencedColumns = new StringBuilder();

        /**
         * 构造ForeignKeyDefinition实例
         *
         * @param referencedTable referenced表
         * @param deleteRule 删除规则
         */
        private ForeignKeyDefinition(String referencedTable, String deleteRule) {
            this.referencedTable = referencedTable;
            this.deleteRule = deleteRule;
        }
    }

    /**
     * 按DB2类型规则拼接列类型。
     *
     * @param dataType   类型名
     * @param dataLength SYSCAT.COLUMNS中的LENGTH
     * @param scale      小数位
     * @return 类型定义
     */
    private static String db2ColumnType(String dataType, int dataLength, int scale) {
        String type = dataType == null ? "" : dataType.toUpperCase(Locale.ROOT);
        return switch (type) {
            case "CHARACTER", "VARCHAR", "CHAR", "GRAPHIC", "VARGRAPHIC", "BINARY", "VARBINARY",
                 "CLOB", "BLOB", "DBCLOB" -> dataType + "(" + dataLength + ")";
            case "DECIMAL", "NUMERIC" -> dataType + "(" + Math.max(1, dataLength) + "," + scale + ")";
            default -> dataType;
        };
    }

    /**
     * 获取列类型
     *
     * @param dataType 数据类型
     * @param dataLength 数据长度
     * @param precision 参数
     * @param scale 参数
     * @return 结果字符串
     */
    private static String columnType(String dataType, int dataLength, int precision, int scale) {
        String normalized = dataType.toUpperCase(Locale.ROOT);
        if (normalized.equals("DECIMAL") || normalized.equals("NUMERIC")
                || normalized.equals("NUMBER")) {
            if (precision > 0) {
                return normalized + "(" + precision
                        + (scale > 0 ? "," + scale : "") + ")";
            }
        }
        if (normalized.contains("CHAR") || normalized.equals("RAW")) {
            return dataType + "(" + dataLength + ")";
        }
        return dataType;
    }

    /**
     * 获取decimal
     *
     * @param value 值
     * @param defaultValue 默认值值
     * @return 结果字符串
     */
    private static String decimal(BigDecimal value, BigDecimal defaultValue) {
        return value == null ? defaultValue.toPlainString() : value.toPlainString();
    }

    /**
     * 获取索引Keyword
     *
     * @param value 值
     * @param keyword 参数
     * @return 处理结果
     */
    private static int indexOfKeyword(String value, String keyword) {
        return indexOfKeyword(value, keyword, 0);
    }

    /**
     * 获取索引Keyword
     *
     * @param value 值
     * @param keyword 参数
     * @param fromIndex from索引
     * @return 处理结果
     */
    private static int indexOfKeyword(String value, String keyword, int fromIndex) {
        Pattern pattern = Pattern.compile("\\b" + keyword + "\\b", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(value);
        return matcher.find(fromIndex) ? matcher.start() : -1;
    }

    //    public static void parseJobExpr(String expr, Db2Event event){
    //        if (StringUtil.isNotBlank(expr)) {
    //            String[] arr = expr.split(";");
    //            for (String s : arr) {
    //                if (StringUtil.startWithIgnoreCase(s, "FREQ")) {
    //                    event.setIntervalField(s.split("=")[1]);
    //                }else if (StringUtil.startWithIgnoreCase(s, "INTERVAL")) {
    //                    event.setIntervalValue(Integer.valueOf(s.split("=")[1]));
    //                }
    //            }
    //        }
    //    }

    //    public static void parseJobAction(String action, Db2Event event){
    //        if (StringUtil.isNotBlank(action)) {
    //        }
    //    }

//    /**
//     * 是否自增列错误
//     *
//     * @param err 错误
//     * @return 结果
//     */
//    public static boolean isIdentityError(Throwable err) {
//        if (ExceptionUtil.hasMessage(err, "不存在IDENTITY列")) {
//            return true;
//        }
//        if (ExceptionUtil.hasMessage(err, "[")
//                && ExceptionUtil.hasMessage(err, "]")
//                && ExceptionUtil.hasMessage(err, "IDENTITY")) {
//            return true;
//        }
//        return false;
//    }

    /**
     * 默认环境变量
     */
    public static Map<String, String> DEFAULT_ENVIRONMENT = new HashMap<>();

    static {
    }

    /**
     * 获取默认环境变量字符串
     *
     * @return 默认环境变量字符串
     */
    public static String defaultEnvironment() {
        StringBuilder sb = new StringBuilder();
        DEFAULT_ENVIRONMENT.forEach((key, value) -> {
            sb.append(key).append("=").append(value).append("\n");
        });
        return sb.toString();
    }
}
