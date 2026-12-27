package cn.oyzh.easyshell.opengauss;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * OpenGauss工具类
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellOpenGaussHelper() {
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

    //public static List<OpenGaussRoutineParam> listRoutineParam(Connection connection, String dbName, String routineName, String routineType) throws Exception {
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
    //    List<OpenGaussRoutineParam> params = new ArrayList<>();
    //    PreparedStatement statement = connection.prepareStatement(sql);
    //    statement.setString(1, dbName);
    //    statement.setString(2, routineName);
    //    // 执行SQL查询并获取结果集
    //    ResultSet resultSet = statement.executeQuery();
    //    while (resultSet.next()) {
    //        OpenGaussRoutineParam param = new OpenGaussRoutineParam();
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
    //public static List<OpenGaussRoutineParam> listFunctionParam(Connection connection, String dbName, String functionName) throws Exception {
    //    return listRoutineParam(connection, dbName, functionName, "FUNCTION");
    //}
    //
    //public static List<OpenGaussRoutineParam> listProcedureParam(Connection connection, String dbName, String procedureName) throws Exception {
    //    return listRoutineParam(connection, dbName, procedureName, "PROCEDURE");
    //}

    //    public static String getProcedureDefiner(Connection connection, String procedureName) throws Exception {
    //        // OpenGauss通过ALL_PROCEDURES查询定义者，而非SHOW CREATE PROCEDURE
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
            String sql = """
                        SELECT
                            IS_UPDATABLE
                        FROM
                            INFORMATION_SCHEMA.VIEWS
                        WHERE
                            TABLE_SCHEMA = ?
                        AND
                            TABLE_NAME = ?
                    """;
            DBUtil.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            String isUpdatable = null;
            if (resultSet.next()) {
                isUpdatable = resultSet.getString("IS_UPDATABLE");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return StringUtil.equalsIgnoreCase(isUpdatable, "YES");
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
            String sql = """
                        SELECT
                            CASE WHEN IS_UPDATABLE = 'YES' THEN 'N' ELSE 'Y' END AS READ_ONLY
                        FROM
                            INFORMATION_SCHEMA.VIEWS
                        WHERE
                            TABLE_SCHEMA = ?
                        AND
                            TABLE_NAME = ?
                    """;
            DBUtil.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, schema);
            statement.setString(2, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            String readOnly = null;
            if (resultSet.next()) {
                readOnly = resultSet.getString("READ_ONLY");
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
    //        // OpenGauss does not support ZEROFILL; always return false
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
    //                // Check against OpenGauss double-quoted identifier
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
    public static DBColumns<OpenGaussColumn> parseColumns(ResultSet resultSet) throws SQLException {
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
    public static DBColumns<OpenGaussColumn> parseColumns(ResultSet resultSet, List<String> excludes) throws SQLException {
        ResultSetMetaData resultSetMetaData = resultSet.getMetaData();
        int columnCount = resultSetMetaData.getColumnCount();
        DBColumns<OpenGaussColumn> columns = new DBColumns<>();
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
            boolean serial = ShellOpenGaussColumnUtil.isSerialType(rawTypeName)
                    || ShellOpenGaussColumnUtil.isSerialType(columnTypeName);
            boolean autoIncrement = resultSetMetaData.isAutoIncrement(i) || serial;
            int nullable = resultSetMetaData.isNullable(i);
            String tableName = resultSetMetaData.getTableName(i);
            String schemaName = resultSetMetaData.getSchemaName(i);

            OpenGaussColumn dbColumn = new OpenGaussColumn();
            dbColumn.setDigits(scale);
            dbColumn.setName(columnLabel);
            // OpenGauss的text等类型displaySize会返回极大值，优先使用precision
            if (precision > 0) {
                dbColumn.setSize(precision);
            } else if (displaySize > 0 && displaySize < 1_000_000) {
                dbColumn.setSize(displaySize);
            }
            dbColumn.setSchema(schemaName);
            dbColumn.setTableName(tableName);
            dbColumn.setType(columnTypeName);
            dbColumn.setAutoIncrement(autoIncrement);
            if (serial) {
                dbColumn.setAutoIncrementType(columnTypeName);
            }
            dbColumn.setNullable(nullable == ResultSetMetaData.columnNullable);

            columns.add(dbColumn);
        }
        return columns;
    }

    /**
     * 使用来源表元数据补齐查询结果缺少的默认值、生成列和自增信息。
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表
     * @param columns    查询结果字段
     * @throws SQLException 异常
     */
    public static void enrichColumnMetadata(Connection connection, String schema, String tableName,
                                            DBColumns<OpenGaussColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(tableName)
                || CollectionUtil.isEmpty(columns)) {
            return;
        }
        String sql = """
                SELECT COLUMN_NAME, COLUMN_DEFAULT, IS_NULLABLE, IS_IDENTITY,
                       IDENTITY_GENERATION, IS_GENERATED, GENERATION_EXPRESSION
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = ?
                  AND TABLE_NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    OpenGaussColumn column = columns.column(resultSet.getString("COLUMN_NAME"));
                    if (column == null) {
                        continue;
                    }
                    Object defaultValue = resultSet.getObject("COLUMN_DEFAULT");
                    boolean serial = defaultValue instanceof CharSequence sequence
                            && StringUtil.containsIgnoreCase(sequence.toString(), "nextval(");
                    boolean identity = "YES".equalsIgnoreCase(resultSet.getString("IS_IDENTITY"));
                    boolean generated = "ALWAYS".equalsIgnoreCase(resultSet.getString("IS_GENERATED"));
                    String generationExpression = resultSet.getString("GENERATION_EXPRESSION");
                    column.setNullable(!"NO".equalsIgnoreCase(resultSet.getString("IS_NULLABLE")));
                    column.setDefaultValue(generated ? null : defaultValue);
                    column.setAutoIncrement(serial || identity);
                    column.setGenerated(generated);
                    if (generated) {
                        column.setGeneratedExpression(generationExpression);
                        if (StringUtil.isBlank(column.getGeneratedStorage())) {
                            column.setGeneratedStorage(OpenGaussColumn.STORAGE_STORED);
                        }
                        column.normalizeGeneratedAttributes();
                    }
                    if (identity) {
                        String generation = resultSet.getString("IDENTITY_GENERATION");
                        column.setAutoIncrementType("ALWAYS".equalsIgnoreCase(generation)
                                ? "GENERATED ALWAYS" : "GENERATED BY DEFAULT");
                    } else if (serial) {
                        String type = column.getType();
                        if (StringUtil.equalsIgnoreCase(type, "SMALLINT")) {
                            column.setAutoIncrementType("SMALLSERIAL");
                        } else if (StringUtil.equalsIgnoreCase(type, "BIGINT")) {
                            column.setAutoIncrementType("BIGSERIAL");
                        } else {
                            column.setAutoIncrementType("SERIAL");
                        }
                    }
                }
            }
        }
    }

    /**
     * 规范化OpenGauss字段类型名称
     *
     * @param typeName 类型名称
     * @return 规范化后的类型名称
     */
    private static String normalizeColumnType(String typeName) {
        if (typeName == null) {
            return null;
        }
        return switch (typeName.toLowerCase(Locale.ROOT)) {
            case "int2" -> "SMALLINT";
            case "int4" -> "INTEGER";
            case "int8" -> "BIGINT";
            case "smallserial", "serial2" -> "SMALLSERIAL";
            case "serial", "serial4" -> "SERIAL";
            case "bigserial", "serial8" -> "BIGSERIAL";
            case "float4" -> "REAL";
            case "float8" -> "DOUBLE PRECISION";
            case "bool" -> "BOOLEAN";
            case "bpchar" -> "CHAR";
            case "varchar" -> "VARCHAR";
            case "timestamptz" -> "TIMESTAMP WITH TIME ZONE";
            case "timetz" -> "TIME WITH TIME ZONE";
            case "timestamp" -> "TIMESTAMP";
            case "time" -> "TIME";
            case "numeric" -> "NUMERIC";
            case "decimal" -> "DECIMAL";
            // 未收录的类型保留数据库原始写法（如内部单字节类型 char），不再统一大写
            default -> typeName;
        };
    }

    //    public static String showCreateView(Connection connection, String viewName) throws Exception {
    //        // OpenGauss中 DBMS_METADATA.GET_DDL 可能因权限不足失败，直接从 USER_VIEWS 查询视图定义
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
        // OpenGauss触发器定义可能是完整的函数定义，优先截取函数体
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
     * 规范化OpenGauss触发器函数体，确保函数不会执行到末尾仍未返回
     *
     * @param definition 触发器定义
     * @param policy     触发器策略
     * @return 函数体
     */
    public static String normalizeTriggerBody(String definition, String policy) {
        String body = definition == null ? null : definition.trim();
        if (StringUtil.isBlank(body)) {
            return null;
        }
        String upper = body.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("BEGIN") && !upper.startsWith("DECLARE")) {
            if (!body.endsWith(";")) {
                body = body + ";";
            }
            body = "BEGIN " + body + " END;";
        } else if (!body.endsWith(";")) {
            body = body + ";";
        }
        // 避免 BEGIN 与后续语句粘连成 BEGINinsert 等非法标识符
        body = Pattern.compile("(?i)(^|[\\s;])BEGIN(?=\\S)")
                .matcher(body)
                .replaceAll("$1BEGIN ");
        int endIndex = body.toUpperCase(Locale.ROOT).lastIndexOf("END");
        if (endIndex < 0) {
            return body;
        }
        String beforeEnd = body.substring(0, endIndex).stripTrailing();
        // 最后一条语句不是RETURN时补充默认返回路径
        if (!Pattern.compile("(?is)RETURN\\s+[^;]*;\\s*$").matcher(beforeEnd).find()) {
            String returnValue = StringUtil.containsIgnoreCase(policy, "DELETE") ? "OLD" : "NEW";
            beforeEnd = beforeEnd + " RETURN " + returnValue + ";";
        }
        body = beforeEnd + " " + body.substring(endIndex);
        return body;
    }

    /**
     * 规范化函数默认模板
     * 含OUT/INOUT参数时，OpenGauss要求使用无参数RETURN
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
     * 解析函数实现语言。优先使用系统目录回读的语言，缺失时按函数体形态推断：
     * PL/pgSQL 块以 BEGIN/DECLARE/标签开头，其余以 SELECT 等查询开头的按 SQL 语言处理。
     * 避免把 SQL 语言函数体硬编码成 LANGUAGE plpgsql 后保存时报
     * syntax error at or near "SELECT"。
     *
     * @param language   目录中的实现语言，可为空
     * @param definition 函数定义（函数体或完整CREATE语句）
     * @return 实现语言
     */
    public static String resolveFunctionLanguage(String language, String definition) {
        if (StringUtil.isNotBlank(language)) {
            return language.trim().toLowerCase(Locale.ROOT);
        }
        String body = stripLeadingSqlComments(definition);
        if (StringUtil.isBlank(body)) {
            return "plpgsql";
        }
        String upper = body.toUpperCase(Locale.ROOT);
        if (upper.startsWith("CREATE ")) {
            Matcher matcher = Pattern.compile("(?i)\\bLANGUAGE\\s+([A-Za-z_][A-Za-z0-9_]*)").matcher(body);
            if (matcher.find()) {
                return matcher.group(1).toLowerCase(Locale.ROOT);
            }
            return "plpgsql";
        }
        if (upper.startsWith("BEGIN") || upper.startsWith("DECLARE") || upper.startsWith("<<")) {
            return "plpgsql";
        }
        if (upper.startsWith("SELECT") || upper.startsWith("WITH") || upper.startsWith("VALUES")
                || upper.startsWith("INSERT") || upper.startsWith("UPDATE") || upper.startsWith("DELETE")) {
            return "sql";
        }
        return "plpgsql";
    }

    /**
     * 去除SQL文本开头的空白与注释
     *
     * @param sql SQL文本
     * @return 去除后的文本
     */
    private static String stripLeadingSqlComments(String sql) {
        if (sql == null) {
            return null;
        }
        String text = sql;
        while (true) {
            String trimmed = text.stripLeading();
            if (trimmed.startsWith("--")) {
                int index = trimmed.indexOf('\n');
                if (index < 0) {
                    return "";
                }
                text = trimmed.substring(index + 1);
            } else if (trimmed.startsWith("/*")) {
                int index = trimmed.indexOf("*/");
                if (index < 0) {
                    return "";
                }
                text = trimmed.substring(index + 2);
            } else {
                return trimmed;
            }
        }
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
        Matcher matcher = Pattern
                .compile("(?is)\\bAS\\s+\\$([A-Za-z_][A-Za-z0-9_]*)\\$(.*?)\\$\\1\\$")
                .matcher(createDefinition);
        if (matcher.find()) {
            return matcher.group(2).trim();
        }
        // AS $$ ... $$
        matcher = Pattern
                .compile("(?is)\\bAS\\s+\\$\\$(.*?)\\$\\$")
                .matcher(createDefinition);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        // AS '...'
        matcher = Pattern
                .compile("(?is)\\bAS\\s+'((?:[^']|'')*+)'")
                .matcher(createDefinition);
        if (matcher.find()) {
            return matcher.group(1).replace("''", "'").trim();
        }
        return createDefinition;
    }

    //    public static void parseJobExpr(String expr, OpenGaussEvent event){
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

    //    public static void parseJobAction(String action, OpenGaussEvent event){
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
     * 从函数创建语句中解析函数名（保留模式限定与引号）。
     * <p>用于回读的外部触发器函数名不是「表_触发器_fn」约定命名时，
     * 重建/删除触发器需按真实函数名清理旧函数。</p>
     *
     * @param functionDefinition 函数创建语句（如 pg_get_functiondef 输出）
     * @return 函数名，无法解析时返回 null
     */
    public static String parseFunctionName(String functionDefinition) {
        if (StringUtil.isBlank(functionDefinition)) {
            return null;
        }
        Matcher matcher = Pattern
                .compile("(?is)\\bCREATE\\s+(?:OR\\s+REPLACE\\s+)?FUNCTION\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?(.+?)\\s*\\(")
                .matcher(functionDefinition);
        if (!matcher.find()) {
            return null;
        }
        String name = matcher.group(1).strip();
        return name.isEmpty() ? null : name;
    }

    /**
     * 构造仅在没有触发器依赖时才删除函数的 SQL。
     * <p>外部触发器的函数可能被多个触发器共用，直接 DROP FUNCTION 会因依赖报错；
     * 先删除当前触发器，再仅当函数已无其他触发器引用时清理，避免误删共享函数或残留孤立函数。</p>
     * <p>openGauss 没有 PostgreSQL 的 to_regprocedure，改为在 PL/pgSQL 中通过
     * pg_trigger → pg_proc → pg_namespace 关联函数名判断是否仍被触发器引用。</p>
     *
     * @param functionFullName 已限定模式的函数名（可含引号）
     * @return 条件删除函数 SQL
     */
    public static String dropFunctionIfUnusedSql(String functionFullName) {
        String escaped = functionFullName.replace("'", "''");
        List<String> parts = parseQualifiedName(functionFullName);
        String functionName = parts.get(parts.size() - 1).replace("'", "''");
        StringBuilder condition = new StringBuilder();
        condition.append("p.proname = '").append(functionName).append("'");
        // 触发器函数无入参，限定零参重载，避免被同名的带参函数干扰
        condition.append(" AND p.pronargs = 0");
        if (parts.size() >= 2) {
            String schemaName = parts.get(parts.size() - 2).replace("'", "''");
            condition.append(" AND n.nspname = '").append(schemaName).append("'");
        } else {
            // 未限定模式时与不带模式名的 DROP FUNCTION 保持一致，按 search_path 可见性判断
            condition.append(" AND pg_function_is_visible(p.oid)");
        }
        return "DO $easyshell$ BEGIN "
                + "IF NOT EXISTS (SELECT 1 FROM pg_trigger t "
                + "JOIN pg_proc p ON p.oid = t.tgfoid "
                + "JOIN pg_namespace n ON n.oid = p.pronamespace WHERE "
                + condition + ") THEN "
                + "EXECUTE 'DROP FUNCTION IF EXISTS " + escaped + "();'; "
                + "END IF; END $easyshell$;";
    }

    /**
     * 将（可能带双引号的）限定名拆分为标识符列表。
     * <p>未加引号的标识符按 openGauss 规则折叠为小写，双引号内的 "" 还原为 "。</p>
     *
     * @param qualifiedName 限定名，如 demo.fn_x、"demo"."FnX"
     * @return 标识符列表，如 [demo, fn_x]
     */
    private static List<String> parseQualifiedName(String qualifiedName) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        boolean partQuoted = false;
        for (int i = 0; i < qualifiedName.length(); i++) {
            char c = qualifiedName.charAt(i);
            if (quoted) {
                if (c == '"') {
                    // 双引号内的 "" 表示一个双引号字符
                    if (i + 1 < qualifiedName.length() && qualifiedName.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                quoted = true;
                partQuoted = true;
            } else if (c == '.') {
                parts.add(partQuoted ? current.toString() : current.toString().toLowerCase(Locale.ROOT));
                current.setLength(0);
                partQuoted = false;
            } else if (!Character.isWhitespace(c)) {
                current.append(c);
            }
        }
        parts.add(partQuoted ? current.toString() : current.toString().toLowerCase(Locale.ROOT));
        return parts;
    }

    /**
     * 默认环境变量
     */
    public static Map<String, String> DEFAULT_ENVIRONMENT = new HashMap<>();

    static {
        // 连接在 pg_stat_activity 中显示的名称
        DEFAULT_ENVIRONMENT.put("ApplicationName", "EasyShell");
        // TCP keepalive，减少长时间空闲连接被中间网络设备断开
        DEFAULT_ENVIRONMENT.put("tcpKeepAlive", "true");
        // 不设置 reWriteBatchedInserts：openGauss驱动默认 batchMode=AUTO，服务端 support_batch_bind=on 时
        // 会启用原生批量绑定；两者同时为 true 时 executeBatch 直接报
        // "batchMode and reWriteBatchedInserts can not both set true!"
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
