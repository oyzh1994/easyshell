package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SqlServer工具类
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellSqlServerHelper {
    /**
     * 不可更新视图定义特征：聚合、分组、去重、集合运算、TOP/OFFSET、聚合函数
     */
    private static final Pattern NON_UPDATABLE_VIEW_DEFINITION = Pattern.compile(
            "(?is)\\b(DISTINCT|GROUP\\s+BY|HAVING|UNION|EXCEPT|INTERSECT|TOP|OFFSET)\\b"
                    + "|\\b(COUNT|SUM|AVG|MIN|MAX|STDEV|VAR)\\s*\\(");

    /**
     * 私有构造，禁止实例化
     */
    private ShellSqlServerHelper() {
    }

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

    //public static List<SqlServerRoutineParam> listRoutineParam(Connection connection, String dbName, String routineName, String routineType) throws Exception {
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
    //    List<SqlServerRoutineParam> params = new ArrayList<>();
    //    PreparedStatement statement = connection.prepareStatement(sql);
    //    statement.setString(1, dbName);
    //    statement.setString(2, routineName);
    //    // 执行SQL查询并获取结果集
    //    ResultSet resultSet = statement.executeQuery();
    //    while (resultSet.next()) {
    //        SqlServerRoutineParam param = new SqlServerRoutineParam();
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
    //public static List<SqlServerRoutineParam> listFunctionParam(Connection connection, String dbName, String functionName) throws Exception {
    //    return listRoutineParam(connection, dbName, functionName, "FUNCTION");
    //}
    //
    //public static List<SqlServerRoutineParam> listProcedureParam(Connection connection, String dbName, String procedureName) throws Exception {
    //    return listRoutineParam(connection, dbName, procedureName, "PROCEDURE");
    //}

    //    public static String getProcedureDefiner(Connection connection, String procedureName) throws Exception {
    //        // SqlServer通过ALL_PROCEDURES查询定义者，而非SHOW CREATE PROCEDURE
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
            String definition = getViewDefinition(connection, schema, viewName);
            return !updatableViewPrimaryKeys(connection, schema, viewName, definition).isEmpty();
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
            return isViewUpdatable(connection, schema, viewName) ? "N" : "Y";
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 获取简单可更新视图对应的基表主键列。
     *
     * @param connection 数据库连接
     * @param schema     视图模式
     * @param viewName   视图名称
     * @param definition 视图定义
     * @return 可更新时返回基表主键列，否则返回空集合
     * @throws Exception 异常
     */
    public static Set<String> updatableViewPrimaryKeys(Connection connection, String schema,
                                                       String viewName, String definition) throws Exception {
        if (!isUpdatableViewDefinition(definition)) {
            return Set.of();
        }
        String sql = """
                SELECT S.NAME AS TABLE_SCHEMA, T.NAME AS TABLE_NAME, C.NAME AS COLUMN_NAME
                FROM SYS.VIEWS V
                JOIN SYS.SCHEMAS VS ON VS.SCHEMA_ID = V.SCHEMA_ID
                JOIN SYS.SQL_EXPRESSION_DEPENDENCIES D ON D.REFERENCING_ID = V.OBJECT_ID
                JOIN SYS.OBJECTS T ON T.OBJECT_ID = D.REFERENCED_ID AND T.TYPE = 'U'
                JOIN SYS.SCHEMAS S ON S.SCHEMA_ID = T.SCHEMA_ID
                JOIN SYS.INDEXES I ON I.OBJECT_ID = T.OBJECT_ID AND I.IS_PRIMARY_KEY = 1
                JOIN SYS.INDEX_COLUMNS IC ON IC.OBJECT_ID = I.OBJECT_ID AND IC.INDEX_ID = I.INDEX_ID
                JOIN SYS.COLUMNS C ON C.OBJECT_ID = IC.OBJECT_ID AND C.COLUMN_ID = IC.COLUMN_ID
                WHERE VS.NAME = ? AND V.NAME = ?
                ORDER BY S.NAME, T.NAME, IC.KEY_ORDINAL
                """;
        DBUtil.printSql(sql);
        Map<String, Set<String>> tablePrimaryKeys = new LinkedHashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String table = resultSet.getString("TABLE_SCHEMA")
                            + "." + resultSet.getString("TABLE_NAME");
                    tablePrimaryKeys.computeIfAbsent(table, key -> new HashSet<>())
                            .add(resultSet.getString("COLUMN_NAME"));
                }
            }
        }
        if (tablePrimaryKeys.size() != 1) {
            return Set.of();
        }
        Set<String> primaryKeys = tablePrimaryKeys.values().iterator().next();
        if (primaryKeys.isEmpty()) {
            return Set.of();
        }
        String columnSql = """
                SELECT C.NAME
                FROM SYS.VIEWS V
                JOIN SYS.SCHEMAS S ON S.SCHEMA_ID = V.SCHEMA_ID
                JOIN SYS.COLUMNS C ON C.OBJECT_ID = V.OBJECT_ID
                WHERE S.NAME = ? AND V.NAME = ?
                """;
        Set<String> viewColumns = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(columnSql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    viewColumns.add(resultSet.getString(1));
                }
            }
        }
        return viewColumns.containsAll(primaryKeys) ? primaryKeys : Set.of();
    }

    /**
     * 判断视图定义是否可能可更新
     *
     * @param definition 视图定义
     * @return 结果
     */
    private static boolean isUpdatableViewDefinition(String definition) {
        return StringUtil.isNotBlank(definition)
                && !NON_UPDATABLE_VIEW_DEFINITION.matcher(definition).find();
    }

    /**
     * 批量获取模式下可更新的视图名称。
     * <p>
     * 视图列表加载与单视图回读必须采用同一可更新判定，否则树节点在列表加载后
     * 可更新标记恒为 false，记录页不会显示新增/保存按钮。</p>
     *
     * @param connection 数据库连接
     * @param schema     模式名称
     * @return 可更新视图名称集合
     * @throws Exception 异常
     */
    public static Set<String> updatableViewNames(Connection connection, String schema) throws Exception {
        Map<String, String> definitions = new LinkedHashMap<>();
        String definitionSql = """
                SELECT V.NAME AS "VIEW_NAME", M.DEFINITION AS "DEFINITION"
                FROM SYS.VIEWS V
                JOIN SYS.SCHEMAS S ON S.SCHEMA_ID = V.SCHEMA_ID
                JOIN SYS.SQL_MODULES M ON M.OBJECT_ID = V.OBJECT_ID
                WHERE S.NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(definitionSql)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    definitions.put(resultSet.getString("VIEW_NAME"), resultSet.getString("DEFINITION"));
                }
            }
        }
        if (definitions.isEmpty()) {
            return Set.of();
        }
        // 视图依赖的基表主键列
        Map<String, Map<String, Set<String>>> tablePrimaryKeys = new HashMap<>();
        String keySql = """
                SELECT V.NAME AS "VIEW_NAME", S.NAME + '.' + T.NAME AS "TABLE_NAME", C.NAME AS "COLUMN_NAME"
                FROM SYS.VIEWS V
                JOIN SYS.SCHEMAS VS ON VS.SCHEMA_ID = V.SCHEMA_ID
                JOIN SYS.SQL_EXPRESSION_DEPENDENCIES D ON D.REFERENCING_ID = V.OBJECT_ID
                JOIN SYS.OBJECTS T ON T.OBJECT_ID = D.REFERENCED_ID AND T.TYPE = 'U'
                JOIN SYS.SCHEMAS S ON S.SCHEMA_ID = T.SCHEMA_ID
                JOIN SYS.INDEXES I ON I.OBJECT_ID = T.OBJECT_ID AND I.IS_PRIMARY_KEY = 1
                JOIN SYS.INDEX_COLUMNS IC ON IC.OBJECT_ID = I.OBJECT_ID AND IC.INDEX_ID = I.INDEX_ID
                JOIN SYS.COLUMNS C ON C.OBJECT_ID = IC.OBJECT_ID AND C.COLUMN_ID = IC.COLUMN_ID
                WHERE VS.NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(keySql)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    tablePrimaryKeys
                            .computeIfAbsent(resultSet.getString("VIEW_NAME"), key -> new LinkedHashMap<>())
                            .computeIfAbsent(resultSet.getString("TABLE_NAME"), key -> new HashSet<>())
                            .add(resultSet.getString("COLUMN_NAME"));
                }
            }
        }
        // 视图字段集合
        Map<String, Set<String>> viewColumns = new HashMap<>();
        String columnSql = """
                SELECT V.NAME AS "VIEW_NAME", C.NAME AS "COLUMN_NAME"
                FROM SYS.VIEWS V
                JOIN SYS.SCHEMAS S ON S.SCHEMA_ID = V.SCHEMA_ID
                JOIN SYS.COLUMNS C ON C.OBJECT_ID = V.OBJECT_ID
                WHERE S.NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(columnSql)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    viewColumns
                            .computeIfAbsent(resultSet.getString("VIEW_NAME"), key -> new HashSet<>())
                            .add(resultSet.getString("COLUMN_NAME"));
                }
            }
        }
        Set<String> names = new HashSet<>();
        for (Map.Entry<String, String> entry : definitions.entrySet()) {
            String viewName = entry.getKey();
            if (!isUpdatableViewDefinition(entry.getValue())) {
                continue;
            }
            Map<String, Set<String>> tables = tablePrimaryKeys.get(viewName);
            if (tables == null || tables.size() != 1) {
                continue;
            }
            Set<String> primaryKeys = tables.values().iterator().next();
            if (primaryKeys.isEmpty()) {
                continue;
            }
            Set<String> columns = viewColumns.get(viewName);
            if (columns != null && columns.containsAll(primaryKeys)) {
                names.add(viewName);
            }
        }
        return names;
    }

    /**
     * 获取简单可更新视图对应的基表主键列。
     *
     * @param connection 数据库连接
     * @param schema     视图模式
     * @param viewName   视图名称
     * @return 可更新时返回基表主键列，否则返回空集合
     * @throws Exception 异常
     */
    public static Set<String> updatableViewPrimaryKeys(Connection connection, String schema,
                                                       String viewName) throws Exception {
        return updatableViewPrimaryKeys(connection, schema, viewName,
                getViewDefinition(connection, schema, viewName));
    }

    /**
     * 获取视图Definition
     *
     * @param connection 连接
     * @param schema 参数
     * @param viewName 视图名称
     * @return 获取到的视图Definition
     * @throws Exception 异常
     */
    private static String getViewDefinition(Connection connection, String schema, String viewName) throws Exception {
        String sql = """
                SELECT M.DEFINITION
                FROM SYS.VIEWS V
                JOIN SYS.SCHEMAS S ON S.SCHEMA_ID = V.SCHEMA_ID
                JOIN SYS.SQL_MODULES M ON M.OBJECT_ID = V.OBJECT_ID
                WHERE S.NAME = ? AND V.NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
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
    //        // SqlServer does not support ZEROFILL; always return false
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
    //                // Check against SqlServer double-quoted identifier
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
    public static DBColumns<SqlServerColumn> parseColumns(ResultSet resultSet) throws SQLException {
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
    public static DBColumns<SqlServerColumn> parseColumns(ResultSet resultSet, List<String> excludes) throws SQLException {
        ResultSetMetaData resultSetMetaData = resultSet.getMetaData();
        int columnCount = resultSetMetaData.getColumnCount();
        DBColumns<SqlServerColumn> columns = new DBColumns<>();
        // 遍历结果集并输出列名
        for (int i = 1; i <= columnCount; i++) {
            // 获取列名
            String columnLabel = resultSetMetaData.getColumnLabel(i);
            if (excludes.contains(columnLabel)) {
                continue;
            }
            String rawTypeName = resultSetMetaData.getColumnTypeName(i);
            String columnTypeName = normalizeColumnType(rawTypeName);
            int displaySize = resultSetMetaData.getColumnDisplaySize(i);
            int precision = resultSetMetaData.getPrecision(i);
            int scale = resultSetMetaData.getScale(i);
            boolean autoIncrement = resultSetMetaData.isAutoIncrement(i);
            int nullable = resultSetMetaData.isNullable(i);
            String tableName = resultSetMetaData.getTableName(i);
            String schemaName = resultSetMetaData.getSchemaName(i);

            SqlServerColumn dbColumn = new SqlServerColumn();
            dbColumn.setDigits(scale);
            dbColumn.setName(columnLabel);
            // SqlServer的text等类型displaySize会返回极大值，优先使用precision
            if (precision > 0) {
                dbColumn.setSize(precision);
            } else if (displaySize > 0 && displaySize < 1_000_000) {
                dbColumn.setSize(displaySize);
            }
            dbColumn.setSchema(schemaName);
            dbColumn.setTableName(tableName);
            dbColumn.setType(columnTypeName);
            dbColumn.setAutoIncrement(autoIncrement);
            dbColumn.setNullable(nullable == ResultSetMetaData.columnNullable);

            columns.add(dbColumn);
        }
        return columns;
    }

    /**
     * 规范化SqlServer字段类型名称
     *
     * @param typeName 类型名称
     * @return 规范化后的类型名称
     */
    private static String normalizeColumnType(String typeName) {
        if (typeName == null) {
            return null;
        }
        return switch (typeName.toLowerCase(Locale.ROOT)) {
            case "varchar" -> "VARCHAR";
            case "timestamp" -> "TIMESTAMP";
            case "time" -> "TIME";
            case "numeric" -> "NUMERIC";
            case "decimal" -> "DECIMAL";
            default -> typeName.toUpperCase(Locale.ROOT);
        };
    }

    /**
     * 按来源表补齐查询结果缺少的计算列和自增列元数据。
     *
     * @param connection 数据库连接
     * @param schema     模式名称
     * @param tableName  表名称
     * @param columns    查询结果字段
     * @throws SQLException 异常
     */
    public static void enrichColumnMetadata(Connection connection, String schema, String tableName,
                                            DBColumns<SqlServerColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(schema)
                || StringUtil.isBlank(tableName) || CollectionUtil.isEmpty(columns)) {
            return;
        }
        String sql = """
                SELECT
                    C.NAME AS COLUMN_NAME,
                    C.IS_NULLABLE,
                    C.IS_IDENTITY,
                    C.IS_COMPUTED,
                    DC.DEFINITION AS DEFAULT_VALUE,
                    CC.DEFINITION AS GENERATED_EXPRESSION,
                    CC.IS_PERSISTED AS GENERATED_PERSISTED
                FROM SYS.TABLES T
                JOIN SYS.SCHEMAS S ON S.SCHEMA_ID = T.SCHEMA_ID
                JOIN SYS.COLUMNS C ON C.OBJECT_ID = T.OBJECT_ID
                LEFT JOIN SYS.DEFAULT_CONSTRAINTS DC
                  ON DC.PARENT_OBJECT_ID = C.OBJECT_ID
                 AND DC.PARENT_COLUMN_ID = C.COLUMN_ID
                LEFT JOIN SYS.COMPUTED_COLUMNS CC
                  ON CC.OBJECT_ID = C.OBJECT_ID
                 AND CC.COLUMN_ID = C.COLUMN_ID
                WHERE S.NAME = ?
                  AND T.NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    SqlServerColumn column = columns.column(resultSet.getString("COLUMN_NAME"));
                    if (column == null) {
                        continue;
                    }
                    column.setNullable(resultSet.getBoolean("IS_NULLABLE"));
                    column.setDefaultValue(resultSet.getString("DEFAULT_VALUE"));
                    column.setAutoIncrement(resultSet.getBoolean("IS_IDENTITY"));
                    boolean generated = resultSet.getBoolean("IS_COMPUTED");
                    column.setGenerated(generated);
                    if (generated) {
                        column.setGeneratedExpression(resultSet.getString("GENERATED_EXPRESSION"));
                        column.setGeneratedStorage(resultSet.getBoolean("GENERATED_PERSISTED")
                                ? "PERSISTED" : "VIRTUAL");
                    }
                }
            }
        }
    }

    //    public static String showCreateView(Connection connection, String viewName) throws Exception {
    //        // SqlServer中 DBMS_METADATA.GET_DDL 可能因权限不足失败，直接从 USER_VIEWS 查询视图定义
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
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        // SqlServer触发器定义可能是完整的函数定义，优先截取函数体
        if (StringUtil.containsIgnoreCase(definition, "CREATE ")
                && StringUtil.containsIgnoreCase(definition, "FUNCTION ")) {
            String body = parseFunctionBody(definition);
            if (StringUtil.isNotBlank(body)) {
                definition = body;
            }
        }
        return definition.trim();
    }

    /**
     * 规范化SQL Server触发器主体。
     *
     * @param definition 触发器定义
     * @param policy     触发器策略
     * @return 触发器主体
     */
    public static String normalizeTriggerBody(String definition, String policy) {
        String body = definition == null ? null : definition.stripTrailing();
        if (StringUtil.isBlank(body)) {
            return null;
        }
        // 触发器的结束分号由本方法统一维护，避免历史定义或上层生成器重复追加
        body = body.replaceFirst(";+$", "");
        String upper = body.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("BEGIN") && !upper.startsWith("DECLARE")) {
            body = body + ";";
            body = "BEGIN " + body + " END;";
        } else {
            body = body + ";";
        }
        // 避免 BEGIN 与后续语句粘连成 BEGINinsert 等非法标识符
        body = Pattern.compile("(?i)(^|[\\s;])BEGIN(?=\\S)")
                .matcher(body)
                .replaceAll("$1BEGIN ");
        return body;
    }

    /**
     * 提取SQL Server视图的查询主体。
     *
     * @param definition 视图定义，可传完整CREATE/ALTER VIEW或查询主体
     * @return 去除视图头部的查询主体
     */
    public static String normalizeViewDefinition(String definition) {
        String body = definition == null ? "" : definition.trim();
        if (StringUtil.isBlank(body)) {
            return "";
        }
        Matcher matcher = Pattern.compile(
                "(?is)^\\s*(?:CREATE\\s+(?:OR\\s+ALTER\\s+)?|ALTER\\s+)VIEW\\b.*?\\bAS\\b\\s*(.*)$")
                .matcher(body);
        if (matcher.find()) {
            body = matcher.group(1).trim();
        }
        while (body.endsWith(";")) {
            body = body.substring(0, body.length() - 1).stripTrailing();
        }
        return body;
    }

    /**
     * 提取SQL Server函数主体，移除完整CREATE/ALTER FUNCTION头部。
     *
     * @param definition 函数定义
     * @return 函数主体
     */
    public static String normalizeFunctionDefinition(String definition) {
        String body = definition == null ? "" : definition.trim();
        if (StringUtil.isBlank(body)
                || !Pattern.compile("(?is)^\\s*(?:CREATE\\s+(?:OR\\s+ALTER\\s+)?|ALTER\\s+)FUNCTION\\b")
                        .matcher(body).find()) {
            return unwrapRedundantFunctionBlock(stripTrailingSemicolons(body));
        }
        Matcher matcher = Pattern.compile("(?is)\\bAS\\s+").matcher(body);
        while (matcher.find()) {
            String tail = body.substring(matcher.end()).stripLeading();
            if (Pattern.compile("(?is)^(?:BEGIN|RETURN|SELECT|DECLARE|SET|IF|WHILE|EXEC|INSERT|UPDATE|DELETE)\\b")
                    .matcher(tail).find()) {
                return unwrapRedundantFunctionBlock(stripTrailingSemicolons(tail));
            }
        }
        return unwrapRedundantFunctionBlock(stripTrailingSemicolons(body));
    }

    /**
     * 提取SQL Server存储过程主体，移除完整CREATE/ALTER PROCEDURE头部。
     *
     * @param definition 过程定义
     * @return 过程主体
     */
    public static String normalizeProcedureDefinition(String definition) {
        String body = definition == null ? "" : definition.trim();
        if (StringUtil.isBlank(body)
                || !Pattern.compile("(?is)^\\s*(?:CREATE\\s+(?:OR\\s+ALTER\\s+)?|ALTER\\s+)"
                        + "(?:PROCEDURE|PROC)\\b").matcher(body).find()) {
            return unwrapRedundantFunctionBlock(stripTrailingSemicolons(body));
        }
        Matcher matcher = Pattern.compile("(?is)\\bAS\\s+").matcher(body);
        while (matcher.find()) {
            String tail = body.substring(matcher.end()).stripLeading();
            if (Pattern.compile("(?is)^(?:BEGIN|RETURN|SELECT|DECLARE|SET|IF|WHILE|EXEC|INSERT|UPDATE|DELETE)\\b")
                    .matcher(tail).find()) {
                return unwrapRedundantFunctionBlock(stripTrailingSemicolons(tail));
            }
        }
        return unwrapRedundantFunctionBlock(stripTrailingSemicolons(body));
    }

    /**
     * 获取stripTrailingSemicolons
     *
     * @param body 内容
     * @return 结果字符串
     */
    private static String stripTrailingSemicolons(String body) {
        String value = body == null ? "" : body.stripTrailing();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).stripTrailing();
        }
        return value;
    }

    /**
     * 解包RedundantFunctionBlock
     *
     * @param body 内容
     * @return 结果字符串
     */
    private static String unwrapRedundantFunctionBlock(String body) {
        String value = body;
        while (StringUtil.startWithIgnoreCase(value, "BEGIN")) {
            Matcher endMatcher = Pattern.compile("(?is)\\bEND\\s*$").matcher(value);
            if (!endMatcher.find()) {
                break;
            }
            String inner = value.substring("BEGIN".length(), endMatcher.start()).trim();
            if (!StringUtil.startWithIgnoreCase(inner, "BEGIN")) {
                break;
            }
            value = stripTrailingSemicolons(inner);
        }
        return value;
    }

    /**
     * 规范化函数默认模板
     * 含OUT/INOUT参数时，SqlServer要求使用无参数RETURN
     *
     * @param definition     函数定义
     * @param hasOutputParam 是否存在输出参数
     * @return 函数定义
     */
    public static String normalizeFunctionBody(String definition, boolean hasOutputParam) {
        if (!hasOutputParam || StringUtil.isBlank(definition)
                || !definition.contains("-- Routine body goes here...")) {
            return definition;
        }
        return definition.replaceAll(
                "(?im)^([\\t ]*)RETURN[\\t ]+[^;]*;[\\t ]*$",
                "$1RETURN;");
    }

    /**
     * 解析函数定义中的函数体
     * 支持AS $$ ... $$、AS $tag$ ... $tag$以及AS '...'三种形式
     *
     * @param createDefinition 函数创建定义
     * @return 函数体
     */
    public static String parseFunctionBody(String createDefinition) {
        if (StringUtil.isBlank(createDefinition)) {
            return createDefinition;
        }
        // AS $tag$ ... $tag$
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?is)\\bAS\\s+\\$([A-Za-z_][A-Za-z0-9_]*)\\$(.*?)\\$\\1\\$")
                .matcher(createDefinition);
        if (matcher.find()) {
            return matcher.group(2).trim();
        }
        // AS $$ ... $$
        matcher = java.util.regex.Pattern
                .compile("(?is)\\bAS\\s+\\$\\$(.*?)\\$\\$")
                .matcher(createDefinition);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        // AS '...'
        matcher = java.util.regex.Pattern
                .compile("(?is)\\bAS\\s+'((?:[^']|'')*+)'")
                .matcher(createDefinition);
        if (matcher.find()) {
            return matcher.group(1).replace("''", "'").trim();
        }
        return createDefinition;
    }

    //    public static void parseJobExpr(String expr, SqlServerEvent event){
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

    //    public static void parseJobAction(String action, SqlServerEvent event){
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
        DEFAULT_ENVIRONMENT.put("applicationName", "EasyShell");
        DEFAULT_ENVIRONMENT.put("trustServerCertificate", "true");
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
