package cn.oyzh.easyshell.dameng;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 达梦工具类
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDamengHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDamengHelper() {
    }

    /**
     * 判断字段是否为虚列。
     *
     * @param createSql  建表语句
     * @param columnName 字段名称
     * @return 结果
     */
    public static boolean isGeneratedColumn(String createSql, String columnName) {
        String line = findColumnDefinitionLine(createSql, columnName);
        return line != null && line.toUpperCase(Locale.ROOT).contains("GENERATED ALWAYS AS");
    }

    /**
     * 从建表语句中提取虚列表达式。
     *
     * @param createSql  建表语句
     * @param columnName 字段名称
     * @return 表达式，未找到时返回 null
     */
    public static String extractGeneratedExpression(String createSql, String columnName) {
        String line = findColumnDefinitionLine(createSql, columnName);
        if (line == null) {
            return null;
        }
        String upper = line.toUpperCase(Locale.ROOT);
        int start = upper.indexOf("GENERATED ALWAYS AS");
        if (start < 0) {
            return null;
        }
        start = line.indexOf('(', start);
        if (start < 0) {
            return null;
        }
        int depth = 1;
        char quote = 0;
        for (int i = start + 1; i < line.length(); i++) {
            char current = line.charAt(i);
            if (quote != 0) {
                if (current == quote) {
                    if (i + 1 < line.length() && line.charAt(i + 1) == quote) {
                        i++;
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (current == '\'' || current == '"') {
                quote = current;
            } else if (current == '(') {
                depth++;
            } else if (current == ')' && --depth == 0) {
                return line.substring(start + 1, i);
            }
        }
        return null;
    }

    /**
     * 查找字段定义行。
     *
     * @param createSql  建表语句
     * @param columnName 字段名称
     * @return 字段定义行
     */
    private static String findColumnDefinitionLine(String createSql, String columnName) {
        if (StringUtil.isBlank(createSql) || StringUtil.isBlank(columnName)) {
            return null;
        }
        String quotedName = DBUtil.wrap(columnName, DBDialect.DAMENG);
        int start = createSql.indexOf(quotedName + " ");
        if (start < 0) {
            start = createSql.indexOf(quotedName);
        }
        if (start < 0) {
            return null;
        }
        int lineStart = createSql.lastIndexOf('\n', start);
        int lineEnd = createSql.indexOf('\n', start);
        if (lineStart < 0) {
            lineStart = 0;
        }
        if (lineEnd < 0) {
            lineEnd = createSql.length();
        }
        return createSql.substring(lineStart, lineEnd);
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

    //public static List<DamengRoutineParam> listRoutineParam(Connection connection, String dbName, String routineName, String routineType) throws Exception {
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
    //    List<DamengRoutineParam> params = new ArrayList<>();
    //    PreparedStatement statement = connection.prepareStatement(sql);
    //    statement.setString(1, dbName);
    //    statement.setString(2, routineName);
    //    // 执行SQL查询并获取结果集
    //    ResultSet resultSet = statement.executeQuery();
    //    while (resultSet.next()) {
    //        DamengRoutineParam param = new DamengRoutineParam();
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
    //public static List<DamengRoutineParam> listFunctionParam(Connection connection, String dbName, String functionName) throws Exception {
    //    return listRoutineParam(connection, dbName, functionName, "FUNCTION");
    //}
    //
    //public static List<DamengRoutineParam> listProcedureParam(Connection connection, String dbName, String procedureName) throws Exception {
    //    return listRoutineParam(connection, dbName, procedureName, "PROCEDURE");
    //}

    //    public static String getProcedureDefiner(Connection connection, String procedureName) throws Exception {
    //        // 达梦通过ALL_PROCEDURES查询定义者，而非SHOW CREATE PROCEDURE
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
                            READ_ONLY AS IS_UPDATABLE
                        FROM 
                            USER_VIEWS
                        WHERE 
                            VIEW_NAME = ?
                    """;
            DBUtil.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            String isUpdatable = "";
            if (resultSet.next()) {
                isUpdatable = resultSet.getString("IS_UPDATABLE");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return isUpdatable == null || StringUtil.equalsIgnoreCase(isUpdatable, "N");
        } catch (Exception ex) {
            ex.printStackTrace();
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
                            READ_ONLY
                        FROM 
                            USER_VIEWS
                        WHERE 
                            VIEW_NAME = ?
                    """;
            DBUtil.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, viewName);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            // 打印元数据
            DBUtil.printMetaData(resultSet);
            String readOnly = "";
            if (resultSet.next()) {
                readOnly = resultSet.getString("READ_ONLY");
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return readOnly;
        } catch (Exception ex) {
            ex.printStackTrace();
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
    //        // Dameng does not support ZEROFILL; always return false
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
    //                // Check against Dameng double-quoted identifier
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
    public static DBColumns<DamengColumn> parseColumns(ResultSet resultSet) throws SQLException {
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
    public static DBColumns<DamengColumn> parseColumns(ResultSet resultSet, List<String> excludes) throws SQLException {
        ResultSetMetaData resultSetMetaData = resultSet.getMetaData();
        int columnCount = resultSetMetaData.getColumnCount();
        DBColumns<DamengColumn> columns = new DBColumns<>();
        // 遍历结果集并输出列名
        for (int i = 1; i <= columnCount; i++) {
            // 获取列名
//            String columnName = resultSetMetaData.getColumnLabel(i);
            String columnLabel = resultSetMetaData.getColumnLabel(i);
            if (excludes.contains(columnLabel)) {
                continue;
            }
            int columnType = resultSetMetaData.getColumnType(i);
            String columnTypeName = resultSetMetaData.getColumnTypeName(i);
            int displaySize = resultSetMetaData.getColumnDisplaySize(i);
            boolean signed = resultSetMetaData.isSigned(i);
            boolean readOnly = resultSetMetaData.isReadOnly(i);
            boolean writable = resultSetMetaData.isWritable(i);
            boolean searchable = resultSetMetaData.isSearchable(i);
            int precision = resultSetMetaData.getPrecision(i);
            boolean caseSensitive = resultSetMetaData.isCaseSensitive(i);
            boolean currency = resultSetMetaData.isCurrency(i);
            boolean autoIncrement = resultSetMetaData.isAutoIncrement(i);
            boolean definitelyWritable = resultSetMetaData.isDefinitelyWritable(i);
            int nullable = resultSetMetaData.isNullable(i);
            int scale = resultSetMetaData.getScale(i);
            String tableName = resultSetMetaData.getTableName(i);
            String schemaName = resultSetMetaData.getSchemaName(i);
            String catalogName = resultSetMetaData.getCatalogName(i);
            String columnClassName = resultSetMetaData.getColumnClassName(i);

            System.out.println("columnType=" + columnType);
            System.out.println("columnTypeName=" + columnTypeName);
//            System.out.println("columnName=" + columnName);
            System.out.println("columnLabel=" + columnLabel);
            System.out.println("displaySize=" + displaySize);
            System.out.println("signed=" + signed);
            System.out.println("readOnly=" + readOnly);
            System.out.println("writable=" + writable);
            System.out.println("searchable=" + searchable);
            System.out.println("precision=" + precision);
            System.out.println("caseSensitive=" + caseSensitive);
            System.out.println("currency=" + currency);
            System.out.println("autoIncrement=" + autoIncrement);
            System.out.println("definitelyWritable=" + definitelyWritable);
            System.out.println("nullable=" + nullable);
            System.out.println("scale=" + scale);
            System.out.println("tableName=" + tableName);
            System.out.println("schemaName=" + schemaName);
            System.out.println("catalogName=" + catalogName);
            System.out.println("columnClassName=" + columnClassName);
            System.out.println("---------------");

            DamengColumn dbColumn = new DamengColumn();
            dbColumn.setDigits(scale);
            dbColumn.setName(columnLabel);
            dbColumn.setSize(displaySize);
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
     * 使用来源表元数据补齐查询结果字段信息。
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表
     * @param columns    查询结果字段
     * @throws SQLException 异常
     */
    public static void enrichColumnMetadata(Connection connection, String schema, String tableName,
                                            DBColumns<DamengColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(schema) || StringUtil.isBlank(tableName)
                || CollectionUtil.isEmpty(columns)) {
            return;
        }
        String sql = """
                SELECT COLUMN_NAME, DATA_TYPE, DATA_LENGTH, DATA_SCALE, DATA_DEFAULT, NULLABLE
                FROM ALL_TAB_COLUMNS
                WHERE OWNER = ?
                  AND TABLE_NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    DamengColumn column = columns.column(resultSet.getString("COLUMN_NAME"));
                    if (column == null) {
                        continue;
                    }
                    String type = resultSet.getString("DATA_TYPE");
                    if (StringUtil.isNotBlank(type) && !StringUtil.startWithIgnoreCase(type, "CLASS")) {
                        column.setType(type);
                    }
                    column.setSize(resultSet.getInt("DATA_LENGTH"));
                    column.setDigits(resultSet.getInt("DATA_SCALE"));
                    column.setDefaultValue(resultSet.getObject("DATA_DEFAULT"));
                    column.setNullable("Y".equalsIgnoreCase(resultSet.getString("NULLABLE")));
                }
            }
        }
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet resultSet = metaData.getColumns(null, schema, tableName, null)) {
            while (resultSet.next()) {
                DamengColumn column = columns.column(resultSet.getString("COLUMN_NAME"));
                if (column == null) {
                    continue;
                }
                column.setAutoIncrement("YES".equalsIgnoreCase(
                        resultSet.getString("IS_AUTOINCREMENT")));
            }
        }
    }

    //    public static String showCreateView(Connection connection, String viewName) throws Exception {
    //        // 达梦中 DBMS_METADATA.GET_DDL 可能因权限不足失败，直接从 USER_VIEWS 查询视图定义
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
     * 完整触发器 DDL 匹配模式（达梦 ALL_TRIGGERS.TRIGGER_BODY 回读的是完整 CREATE 语句）。
     */
    private static final Pattern CREATE_TRIGGER_PATTERN = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(OR\\s+REPLACE\\s+)?TRIGGER\\s+.*");

    /**
     * 修正触发器定义。
     *
     * <p>旧实现仅当同时出现 {@code " ROW BEGIN "} 与 {@code "END;"} 时才截取主体：
     * <pre>{@code
     * if (StringUtil.contains(definition, " ROW BEGIN ") && StringUtil.contains(definition, "END;")) {
     *     definition = definition.substring(definition.indexOf(" ROW BEGIN ") + 11, definition.lastIndexOf("END;"));
     * }
     * return definition;
     * }</pre>
     * 达梦通过克隆生成的触发器，GET_DDL/TRIGGER_BODY 结尾为 {@code END}（无分号），
     * 且换行/空白不固定，导致截取失效、完整 DDL 被当成主体回显，保存时再次包装成
     * {@code BEGIN CREATE OR REPLACE TRIGGER ... END} 双重嵌套，报「TRIGGER 附近语法出错」。
     * 改为与 Oracle/DB2 一致的健壮主体提取，见 {@link #normalizeTriggerBody(String)}。</p>
     *
     * @param definition 定义
     * @return 结果
     */
    public static String fixTiggerDefinition(String definition) {
        return normalizeTriggerBody(definition);
    }

    /**
     * 将完整触发器 DDL、PL/SQL 块或裸语句统一为可嵌入触发器的主体。
     *
     * <p>达梦生成器的主体约定是纯 SQL 语句（不带最外层 BEGIN/END，由生成器补
     * {@code FOR EACH ROW BEGIN ... END}），因此这里提取的是 BEGIN 之后的语句序列。
     * 当输入已是纯主体时原样去空白返回；输入为完整 DDL 时截取 BEGIN 之后的内容。
     * 结尾分号的有无、换行与大小写差异皆不影响提取。</p>
     *
     * @param definition 触发器定义
     * @return 可嵌入触发器的主体
     */
    public static String normalizeTriggerBody(String definition) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        String body = definition.strip();
        // SQL*Plus 结束符，回读 DDL 偶尔带 "/"
        if (body.endsWith("/")) {
            body = body.substring(0, body.length() - 1).stripTrailing();
        }
        // 仅完整 CREATE TRIGGER DDL 需要剥离头部与最外层 BEGIN/END。
        // 贪婪取到结尾 END，避免把嵌套的 END IF / END CASE 误当成最外层。
        if (CREATE_TRIGGER_PATTERN.matcher(body).matches()) {
            Matcher matcher = TRIGGER_BODY_PATTERN.matcher(body);
            if (!matcher.matches()) {
                // 完整 DDL 却无 BEGIN...END：无可嵌入主体，返回空交由调用方判定无效
                return "";
            }
            body = matcher.group(1).strip();
        }
        return body;
    }

    /**
     * 完整 DDL 主体提取模式：取首个 BEGIN 与末尾 END 之间的语句序列。
     * 末尾 END 可带可选触发器名与分号；{@code .*} 贪婪保证命中最外层 END。
     */
    private static final Pattern TRIGGER_BODY_PATTERN = Pattern.compile(
            "(?is)^.*?\\bBEGIN\\b(.*)\\bEND\\b(?:\\s+[\\w\"]+)?\\s*;?\\s*$");

    //    public static void parseJobExpr(String expr, DamengEvent event){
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

    //    public static void parseJobAction(String action, DamengEvent event){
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
