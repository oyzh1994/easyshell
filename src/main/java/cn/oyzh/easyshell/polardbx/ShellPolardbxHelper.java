package cn.oyzh.easyshell.polardbx;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellViewDefinitionUtil;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.util.access.ShellAccessViewUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * PolarDB-X工具类
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPolardbxHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellPolardbxHelper() {
    }

    //public static String getFunctionDefinition(Connection connection, String functionName) throws Exception {
    //    String sql = "SHOW CREATE FUNCTION " + DBUtil.wrap(functionName, DBDialect.POLARDBX);
    //    Statement statement = connection.createStatement();
    //    // 执行SQL查询并获取结果集
    //    ResultSet resultSet = statement.executeQuery(sql);
    //    String createDefinition = "";
    //    if (resultSet.next()) {
    //        createDefinition = resultSet.getString("Create Function");
    //    }
    //    DBUtil.close(resultSet);
    //    DBUtil.close(statement);
    //    return createDefinition;
    //}

    //public static List<PolardbxRoutineParam> listRoutineParam(Connection connection, String dbName, String routineName, String routineType) throws Exception {
    //    String sql = """
    //            SELECT
    //            	`DATA_TYPE`,
    //            	`COLLATION_NAME`,
    //            	`DTD_IDENTIFIER`,
    //            	`PARAMETER_MODE`,
    //            	`PARAMETER_NAME`,
    //            	`CHARACTER_SET_NAME`
    //            FROM
    //            	INFORMATION_SCHEMA.PARAMETERS
    //            WHERE
    //            	ROUTINE_TYPE = ?
    //            AND
    //                SPECIFIC_SCHEMA = ?
    //            AND
    //                SPECIFIC_NAME = ?
    //            """;
    //    List<PolardbxRoutineParam> params = new ArrayList<>();
    //    PreparedStatement statement = connection.prepareStatement(sql);
    //    statement.setString(1, routineType);
    //    statement.setString(2, dbName);
    //    statement.setString(3, routineName);
    //    // 执行SQL查询并获取结果集
    //    ResultSet resultSet = statement.executeQuery();
    //    while (resultSet.next()) {
    //        PolardbxRoutineParam param = new PolardbxRoutineParam();
    //        // param.setType(resultSet.getString("DATA_TYPE"));
    //        param.setName(resultSet.getString("PARAMETER_NAME"));
    //        param.setMode(resultSet.getString("PARAMETER_MODE"));
    //        param.setCollation(resultSet.getString("COLLATION_NAME"));
    //        param.setCharset(resultSet.getString("CHARACTER_SET_NAME"));
    //        param.setDtdIdentifier(resultSet.getString("DTD_IDENTIFIER"));
    //        params.add(param);
    //    }
    //    DBUtil.close(resultSet);
    //    DBUtil.close(statement);
    //    return params;
    //}
    //
    //public static List<PolardbxRoutineParam> listFunctionParam(Connection connection, String dbName, String functionName) throws Exception {
    //    return listRoutineParam(connection, dbName, functionName, "FUNCTION");
    //}
    //
    //public static List<PolardbxRoutineParam> listProcedureParam(Connection connection, String dbName, String procedureName) throws Exception {
    //    return listRoutineParam(connection, dbName, procedureName, "PROCEDURE");
    //}

    /**
     * 从视图定义识别可更新视图的基础表。
     * <p>
     * PolarDB-X 的 information_schema.VIEWS.IS_UPDATABLE 恒为 NO，不能作为可更新依据；
     * 对「单表 + 简单字段投影」的视图，按基础表判定为可更新，写入时改写到基础表。
     *
     * @param definition 视图定义
     * @return 基础表名；不可更新或无法识别时返回 null
     */
    public static String updatableViewBaseTable(String definition) {
        if (StringUtil.isBlank(definition)) {
            return null;
        }
        return ShellAccessViewUtil.updatableTable(definition);
    }

    /**
     * 从数据库查询视图定义并识别可更新视图的基础表
     *
     * @param connection 数据库连接
     * @param dbName     库名称
     * @param viewName   视图名称
     * @return 基础表名；不可更新或无法识别时返回 null
     * @throws Exception 异常
     */
    public static String updatableViewBaseTable(Connection connection, String dbName, String viewName) throws Exception {
        String sql = """
                SELECT
                    `VIEW_DEFINITION`
                FROM
                    information_schema.`VIEWS`
                WHERE
                    `TABLE_SCHEMA` = ?
                AND
                    `TABLE_NAME` = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, dbName);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return updatableViewBaseTable(resultSet.getString("VIEW_DEFINITION"));
                }
            }
        }
        return null;
    }

    /**
     * 视图是否可更新
     *
     * @param connection 数据库连接
     * @param dbName     库名称
     * @param viewName   视图名称
     * @return 结果
     * @throws Exception 异常
     */
    public static boolean isViewUpdatable(Connection connection, String dbName, String viewName) throws Exception {
        String sql = """
                SELECT
                    `IS_UPDATABLE`,
                    `VIEW_DEFINITION`
                FROM
                    information_schema.`VIEWS`
                WHERE
                    `TABLE_SCHEMA` = ?
                AND
                    `TABLE_NAME` = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, dbName);
            statement.setString(2, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    String isUpdatable = resultSet.getString("IS_UPDATABLE");
                    if (StringUtil.equalsIgnoreCase(isUpdatable, "YES")) {
                        return true;
                    }
                    // IS_UPDATABLE 恒为 NO 时按视图定义兜底
                    return updatableViewBaseTable(resultSet.getString("VIEW_DEFINITION")) != null;
                }
            }
        }
        return false;
    }

    /**
     * 创建过程/函数语句的对象名定位：CREATE [DEFINER = user@host] PROCEDURE|FUNCTION [库名.]对象名
     */
    private static final Pattern ROUTINE_NAME_PATTERN = Pattern.compile(
            "(?i)(\\bCREATE\\s+(?:DEFINER\\s*=\\s*\\S+\\s+)?(?:PROCEDURE|FUNCTION)\\s+)"
                    + "(?:`(?:``|[^`])++`|[A-Za-z0-9_$]+)\\s*\\.\\s*"
                    + "(`(?:``|[^`])++`|[A-Za-z0-9_$]+)");

    /**
     * 去掉创建过程/函数语句中对象名的库限定前缀。
     * <p>
     * PolarDB-X 的 SHOW CREATE PROCEDURE / SHOW CREATE FUNCTION 返回的对象名带库限定，
     * 例如 {@code CREATE PROCEDURE `demo`.`sp_noop` ()}。这种 DDL 直接写入转储文件或用于
     * 跨库传输时，执行后过程仍会落到源库（源库已存在同名过程时还会报 already exists），
     * 不会像表、视图那样落到执行时所在的库；因此去掉限定前缀，只保留对象名。
     *
     * @param ddl 创建过程/函数的 DDL
     * @return 去掉库限定前缀后的 DDL；无须处理时原样返回
     */
    public static String unqualifyRoutineDdl(String ddl) {
        if (StringUtil.isBlank(ddl)) {
            return ddl;
        }
        Matcher matcher = ROUTINE_NAME_PATTERN.matcher(ddl);
        if (!matcher.find()) {
            return ddl;
        }
        // 只保留对象名，丢弃关键字和对象名之间的「库名.」限定
        return ddl.substring(0, matcher.end(1)) + matcher.group(2) + ddl.substring(matcher.end(2));
    }

    /**
     * 判断两份过程/函数 DDL 是否为同一个定义。
     * <p>
     * PolarDB-X 的函数是实例级对象，SHOW CREATE FUNCTION 会按查询时所在库改写限定名，
     * 比较前需统一去掉库限定前缀，避免 `demo`.`fn` 与 `test2`.`fn` 这种同一对象被误判为不同定义。
     *
     * @param ddl1 第一份 DDL
     * @param ddl2 第二份 DDL
     * @return 是否为相同定义
     */
    public static boolean sameRoutineDdl(String ddl1, String ddl2) {
        if (StringUtil.isBlank(ddl1) || StringUtil.isBlank(ddl2)) {
            return false;
        }
        return unqualifyRoutineDdl(ddl1).trim().equalsIgnoreCase(unqualifyRoutineDdl(ddl2).trim());
    }

    //public static Map<String, String> getViewInfo(Connection connection, String dbName, String viewName) throws Exception {
    //    String sql = """
    //            SELECT
    //                `IS_UPDATABLE` AS `UPDATABLE`,
    //                `CHECK_OPTION` AS `CHECK_OPTION`,
    //                `VIEW_DEFINITION` AS `DEFINITION`,
    //                `SECURITY_TYPE` AS `SECURITY_TYPE`
    //            FROM
    //                information_schema.`VIEWS`
    //            WHERE
    //                `TABLE_SCHEMA` = ?
    //            AND
    //                `TABLE_NAME` = ?
    //            """;
    //    PreparedStatement statement = connection.prepareStatement(sql);
    //    statement.setString(1, dbName);
    //    statement.setString(2, viewName);
    //    // 执行SQL查询并获取结果集
    //    ResultSet resultSet = statement.executeQuery();
    //    Map<String, String> info = new HashMap<>();
    //    while (resultSet.next()) {
    //        info.put("UPDATABLE", resultSet.getString("UPDATABLE"));
    //        info.put("DEFINITION", resultSet.getString("DEFINITION"));
    //        info.put("CHECK_OPTION", resultSet.getString("CHECK_OPTION"));
    //        info.put("SECURITY_TYPE", resultSet.getString("SECURITY_TYPE"));
    //    }
    //    String createView = showCreateView(connection, DBUtil.wrap(dbName, viewName, DBDialect.POLARDBX));
    //    String[] arr = createView.split(" ");
    //    for (String string : arr) {
    //        if (StringUtil.startWithIgnoreCase(string, "DEFINER=")) {
    //            info.put("DEFINER", string.substring(8));
    //        }
    //        if (StringUtil.startWithIgnoreCase(string, "ALGORITHM=")) {
    //            info.put("ALGORITHM", string.substring(10));
    //        }
    //    }
    //    info.put("CREATE_VIEW", createView);
    //    DBUtil.close(resultSet);
    //    DBUtil.close(statement);
    //    return info;
    //}

    /**
     * 获取几何类型字符串值
     *
     * @param connection 数据库连接
     * @param val        几何值
     * @return 几何字符串值
     * @throws Exception 异常
     */
    public static String getGeometryString(Connection connection, Object val) throws Exception {
        String value = null;
        if (val != null) {
            String sql = "SELECT ST_AsText(?);";
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setObject(1, val);
            // 执行SQL查询并获取结果集
            ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                value = resultSet.getString(1);
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
        }
        return value;
    }

    /**
     * 还原 INFORMATION_SCHEMA.COLUMNS.GENERATION_EXPRESSION 中的 PolarDB-X 转义。
     *
     * <p>该字段返回的是经过 PolarDB-X 字符串转义的表达式文本，例如字符串常量
     * {@code _utf8mb4'a\\'b'} 会返回为 {@code _utf8mb4\\'a\\\\\\'b\\'}。
     * 生成 DDL 前必须按 PolarDB-X 的转义规则还原，不能只替换单引号。</p>
     *
     * @param expression 转义后的生成列表达式
     * @return 可直接用于 GENERATED ALWAYS AS 的表达式
     */
    public static String unescapeGenerationExpression(String expression) {
        if (StringUtil.isBlank(expression) || expression.indexOf('\\') < 0) {
            return expression;
        }
        StringBuilder builder = new StringBuilder(expression.length());
        for (int i = 0; i < expression.length(); i++) {
            char current = expression.charAt(i);
            if (current != '\\' || i + 1 >= expression.length()) {
                builder.append(current);
                continue;
            }
            char next = expression.charAt(++i);
            switch (next) {
                case '0' -> builder.append('\0');
                case 'b' -> builder.append('\b');
                case 'n' -> builder.append('\n');
                case 'r' -> builder.append('\r');
                case 't' -> builder.append('\t');
                case 'Z' -> builder.append((char) 26);
                case '\\', '\'', '"' -> builder.append(next);
                default -> builder.append(next);
            }
        }
        return builder.toString();
    }

//    public static Long lastInsertId(Connection connection) throws Exception {
//        String sql = "SELECT LAST_INSERT_ID();";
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

    /**
     * 解析字段列表
     *
     * @param resultSet 结果集
     * @return 字段列表
     * @throws SQLException 异常
     */
    public static DBColumns<PolardbxColumn> parseColumns(ResultSet resultSet) throws SQLException {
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
    public static DBColumns<PolardbxColumn> parseColumns(ResultSet resultSet, List<String> excludes) throws SQLException {
        ResultSetMetaData resultSetMetaData = resultSet.getMetaData();
        int columnCount = resultSetMetaData.getColumnCount();
        DBColumns<PolardbxColumn> columns = new DBColumns<>();
        // 遍历结果集并输出列名
        for (int i = 1; i <= columnCount; i++) {
            // 获取列名
            //            String columnName = resultSetMetaData.getColumnLabel(i);
            String columnLabel = resultSetMetaData.getColumnLabel(i);
            if (excludes.contains(columnLabel)) {
                continue;
            }
            //            int columnType = resultSetMetaData.getColumnType(i);
            String columnTypeName = resultSetMetaData.getColumnTypeName(i);
            int displaySize = resultSetMetaData.getColumnDisplaySize(i);
            //            boolean signed = resultSetMetaData.isSigned(i);
            //            boolean readOnly = resultSetMetaData.isReadOnly(i);
            //            boolean writable = resultSetMetaData.isWritable(i);
            //            boolean searchable = resultSetMetaData.isSearchable(i);
            //            int precision = resultSetMetaData.getPrecision(i);
            //            boolean caseSensitive = resultSetMetaData.isCaseSensitive(i);
            //            boolean currency = resultSetMetaData.isCurrency(i);
            boolean autoIncrement = resultSetMetaData.isAutoIncrement(i);
            //            boolean definitelyWritable = resultSetMetaData.isDefinitelyWritable(i);
            int nullable = resultSetMetaData.isNullable(i);
            int scale = resultSetMetaData.getScale(i);
            String tableName = resultSetMetaData.getTableName(i);
            String schemaName = resultSetMetaData.getSchemaName(i);
            String catalogName = resultSetMetaData.getCatalogName(i);
            //            String columnClassName = resultSetMetaData.getColumnClassName(i);

            //            System.out.println("columnType=" + columnType);
            //            System.out.println("columnTypeName=" + columnTypeName);
            //            System.out.println("columnName=" + columnName);
            //            System.out.println("columnLabel=" + columnLabel);
            //            System.out.println("displaySize=" + displaySize);
            //            System.out.println("signed=" + signed);
            //            System.out.println("readOnly=" + readOnly);
            //            System.out.println("writable=" + writable);
            //            System.out.println("searchable=" + searchable);
            //            System.out.println("precision=" + precision);
            //            System.out.println("caseSensitive=" + caseSensitive);
            //            System.out.println("currency=" + currency);
            //            System.out.println("autoIncrement=" + autoIncrement);
            //            System.out.println("definitelyWritable=" + definitelyWritable);
            //            System.out.println("nullable=" + nullable);
            //            System.out.println("scale=" + scale);
            //            System.out.println("tableName=" + tableName);
            //            System.out.println("schemaName=" + schemaName);
            //            System.out.println("catalogName=" + catalogName);
            //            System.out.println("columnClassName=" + columnClassName);
            //            System.out.println("---------------");

            PolardbxColumn dbColumn = new PolardbxColumn();
            dbColumn.setDigits(scale);
            dbColumn.setName(columnLabel);
            dbColumn.setSize(displaySize);
            dbColumn.setSchema(schemaName);
            dbColumn.setDbName(catalogName);
            dbColumn.setTableName(tableName);
            dbColumn.setType(columnTypeName);
            dbColumn.setAutoIncrement(autoIncrement);
            dbColumn.setNullable(nullable == ResultSetMetaData.columnNullable);

            columns.add(dbColumn);
        }
        return columns;
    }

    /**
     * 为查询结果补齐PolarDB-X生成列元数据。
     *
     * @param connection 数据库连接
     * @param dbName     数据库名称
     * @param tableName  表名称
     * @param columns    查询结果字段
     * @throws SQLException 异常
     */
    public static void enrichColumnMetadata(Connection connection, String dbName, String tableName,
                                            DBColumns<PolardbxColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(dbName)
                || StringUtil.isBlank(tableName) || CollectionUtil.isEmpty(columns)) {
            return;
        }
        String sql = """
                SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_KEY,
                       EXTRA, GENERATION_EXPRESSION
                FROM INFORMATION_SCHEMA.COLUMNS
                WHERE TABLE_SCHEMA = ?
                  AND TABLE_NAME = ?
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, dbName);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    PolardbxColumn column = columns.column(resultSet.getString("COLUMN_NAME"));
                    if (column == null) {
                        continue;
                    }
                    String columnType = resultSet.getString("COLUMN_TYPE");
                    if (StringUtil.isNotBlank(columnType)) {
                        column.setType(columnType);
                    }
                    column.setNullable(!"NO".equalsIgnoreCase(resultSet.getString("IS_NULLABLE")));
                    column.setDefaultValue(resultSet.getObject("COLUMN_DEFAULT"));
                    if ("PRI".equalsIgnoreCase(resultSet.getString("COLUMN_KEY"))) {
                        column.setPrimaryKey(true);
                    }
                    column.parseExtra(resultSet.getString("EXTRA"));
                    column.setGenerated(column.isGenerated());
                    column.setGeneratedStorage(column.getGeneratedStorage());
                    if (column.isGenerated()) {
                        String expression = resultSet.getString("GENERATION_EXPRESSION");
                        if (StringUtil.isNotBlank(expression)) {
                            column.setGeneratedExpression(unescapeGenerationExpression(expression));
                        }
                    }
                }
            }
        }
    }

    /**
     * 识别可更新视图的基表主键。
     * <p>
     * information_schema.COLUMNS 不会给视图列打主键标记，但可更新视图的写入
     * 最终落在基表上；这里把基表主键映射回对应的视图字段，记录页据此按主键
     * 精确定位，也不会再提示「缺少主键」。只处理「单表 + 单列主键 + 主键为
     * 简单字段投影」的视图，多表、复合主键和表达式列一律保持原状。
     *
     * @param connection 数据库连接
     * @param dbName     数据库名称
     * @param viewName   视图名称
     * @param columns    视图字段
     */
    public static void initViewPrimaryKey(Connection connection, String dbName, String viewName,
                                          List<? extends DBColumn> columns) {
        if (connection == null || StringUtil.isBlank(dbName)
                || StringUtil.isBlank(viewName) || CollectionUtil.isEmpty(columns)) {
            return;
        }
        try {
            String updatable;
            String definition;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT IS_UPDATABLE, VIEW_DEFINITION FROM INFORMATION_SCHEMA.VIEWS "
                            + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?")) {
                statement.setString(1, dbName);
                statement.setString(2, viewName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return;
                    }
                    updatable = resultSet.getString("IS_UPDATABLE");
                    definition = resultSet.getString("VIEW_DEFINITION");
                }
            }
            // 不可更新视图写不回基表，主键标记没有意义；PolarDB-X 的 IS_UPDATABLE 恒为 NO，按简单单表视图定义兜底
            if (StringUtil.isBlank(definition)
                    || (!StringUtil.equalsIgnoreCase(updatable, "YES")
                    && updatableViewBaseTable(definition) == null)) {
                return;
            }
            String[] source = viewSourceTable(connection, dbName, viewName, definition);
            if (source == null) {
                return;
            }
            List<String> primaryKeys = tablePrimaryKeys(connection, source[0], source[1]);
            // 记录页按单主键定位，复合主键视图保持不标记，避免误更新多行
            if (primaryKeys.size() != 1) {
                return;
            }
            String viewColumnName = viewPrimaryKeyAlias(definition, primaryKeys.get(0));
            if (StringUtil.isBlank(viewColumnName)) {
                return;
            }
            for (DBColumn column : columns) {
                if (StringUtil.equalsIgnoreCase(column.getName(), viewColumnName)) {
                    // 基表生成列由计算得出，不能作为定位条件
                    if (!column.isGenerated()) {
                        column.setPrimaryKey(true);
                    }
                    return;
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Init polardbx view primary key failed: {}", ex.getMessage());
        }
    }

    /**
     * 查询视图的基表，仅单表视图返回结果。
     * <p>
     * 优先用 VIEW_TABLE_USAGE；旧版本（以及 MariaDB）没有这张表，退化为解析视图定义。
     *
     * @param connection 数据库连接
     * @param dbName     数据库名称
     * @param viewName   视图名称
     * @param definition 视图定义
     * @return 数组为[库名, 表名]，非单表视图返回 null
     */
    private static String[] viewSourceTable(Connection connection, String dbName,
                                            String viewName, String definition) {
        try {
            String sql = "SELECT TABLE_SCHEMA, TABLE_NAME FROM INFORMATION_SCHEMA.VIEW_TABLE_USAGE "
                    + "WHERE VIEW_SCHEMA = ? AND VIEW_NAME = ?";
            List<String[]> tables = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, dbName);
                statement.setString(2, viewName);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        tables.add(new String[]{resultSet.getString("TABLE_SCHEMA"),
                                resultSet.getString("TABLE_NAME")});
                    }
                }
            }
            if (tables.size() == 1) {
                return tables.get(0);
            }
            if (tables.size() > 1) {
                return null;
            }
        } catch (Exception ex) {
            // 没有 VIEW_TABLE_USAGE，退化为解析视图定义
        }
        return ShellViewDefinitionUtil.sourceTable(definition, dbName);
    }

    /**
     * 查询表的主键字段。
     *
     * @param connection 数据库连接
     * @param dbName     数据库名称
     * @param tableName  表名称
     * @return 主键字段列表
     * @throws SQLException 异常
     */
    private static List<String> tablePrimaryKeys(Connection connection, String dbName,
                                                 String tableName) throws SQLException {
        String sql = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.STATISTICS "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND INDEX_NAME = 'PRIMARY' "
                + "ORDER BY SEQ_IN_INDEX";
        List<String> primaryKeys = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, dbName);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    primaryKeys.add(resultSet.getString("COLUMN_NAME"));
                }
            }
        }
        return primaryKeys;
    }

    /**
     * 从视图定义里找出基表主键对应的视图字段名。
     *
     * @param definition   视图定义
     * @param sourceColumn 基表主键字段
     * @return 视图字段名，无法确定时返回 null
     */
    private static String viewPrimaryKeyAlias(String definition, String sourceColumn) {
        return ShellViewDefinitionUtil.columnAlias(definition, sourceColumn);
    }

    /**
     * 查询视图创建语句
     *
     * @param connection 数据库连接
     * @param viewName   视图名称
     * @return 视图创建语句
     * @throws Exception 异常
     */
    public static String showCreateView(Connection connection, String viewName) throws Exception {
        String sql = "SHOW CREATE VIEW " + DBUtil.wrap(viewName, DBDialect.POLARDBX);
        Statement statement = connection.createStatement();
        // 执行SQL查询并获取结果集
        ResultSet resultSet = statement.executeQuery(sql);
        String createDefinition = "";
        if (resultSet.next()) {
            createDefinition = resultSet.getString("Create View");
        }
        IOUtil.close(resultSet);
        IOUtil.close(statement);
        return createDefinition;
    }

    /**
     * 默认环境变量
     */
    public static Map<String, Object> DEFAULT_ENVIRONMENT = new HashMap<>();

    static {
        DEFAULT_ENVIRONMENT.put("tcpNoDelay", "true");
        DEFAULT_ENVIRONMENT.put("tcpKeepAlive", "true");
        DEFAULT_ENVIRONMENT.put("autoReconnect", "true");
        DEFAULT_ENVIRONMENT.put("characterEncoding", "utf8");
        DEFAULT_ENVIRONMENT.put("allowPublicKeyRetrieval", "true");
        DEFAULT_ENVIRONMENT.put("zeroDateTimeBehavior", "convertToNull");
        DEFAULT_ENVIRONMENT.put("connectionTimeZone",
                TimeZone.getDefault().getID());
        DEFAULT_ENVIRONMENT.put("maxReconnects", 1);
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
