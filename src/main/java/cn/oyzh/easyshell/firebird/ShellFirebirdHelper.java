package cn.oyzh.easyshell.firebird;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Firebird工具类
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdHelper {

    /**
     * 私有构造，禁止实例化
     */
    private ShellFirebirdHelper() {
    }

    /**
     * 判断字段是否为虚列（Firebird 4 计算列）。
     *
     * @param createSql  建表语句
     * @param columnName 字段名称
     * @return 结果
     */
    public static boolean isGeneratedColumn(String createSql, String columnName) {
        return false;
    }

    /**
     * 从建表语句中提取虚列表达式。
     *
     * @param createSql  建表语句
     * @param columnName 字段名称
     * @return 表达式，未找到时返回 null
     */
    public static String extractGeneratedExpression(String createSql, String columnName) {
        return null;
    }

    /**
     * 判断视图是否可更新。
     *
     * @param connection 连接
     * @param schema     模式（Firebird 不使用）
     * @param viewName   视图名称
     * @return 是否可更新
     * @throws Exception 异常
     */
    public static boolean isViewUpdatable(Connection connection, String schema, String viewName) throws Exception {
        return !"Y".equalsIgnoreCase(getViewReadOnly(connection, schema, viewName));
    }

    /**
     * 获取视图只读标记（Y 只读 / N 可更新）。
     * Firebird 视图是否可更新由定义决定，这里按定义中的聚合、去重、分组、连接等特征判断。
     *
     * @param connection 连接
     * @param schema     模式（Firebird 不使用）
     * @param viewName   视图名称
     * @return Y/N
     * @throws Exception 异常
     */
    public static String getViewReadOnly(Connection connection, String schema, String viewName) throws Exception {
        String sql = "SELECT RDB$VIEW_SOURCE FROM RDB$RELATIONS WHERE RDB$RELATION_NAME = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, viewName);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    String source = resultSet.getString(1);
                    return isViewSourceUpdatable(source) ? "N" : "Y";
                }
            }
        }
        return "N";
    }

    /**
     * 判断视图定义是否为可更新视图。
     *
     * @param source 视图定义
     * @return 结果
     */
    public static boolean isViewSourceUpdatable(String source) {
        if (StringUtil.isBlank(source)) {
            return false;
        }
        String upper = source.toUpperCase(Locale.ROOT);
        if (upper.contains(" DISTINCT ") || upper.contains("\nDISTINCT ") || upper.startsWith("DISTINCT ")
                || upper.contains("GROUP BY") || upper.contains(" UNION ") || upper.contains(" HAVING ")
                || upper.contains(" COUNT(") || upper.contains(" SUM(") || upper.contains(" AVG(")
                || upper.contains(" MIN(") || upper.contains(" MAX(")) {
            return false;
        }
        // 多表连接视图在 Firebird 中默认不可更新
        int fromIndex = upper.indexOf(" FROM ");
        String tail = fromIndex >= 0 ? upper.substring(fromIndex) : upper;
        return !tail.contains(" JOIN ") && tail.indexOf(',') < 0;
    }

    /**
     * 解析字段列表
     *
     * @param resultSet 结果集
     * @return 字段列表
     * @throws SQLException 异常
     */
    public static DBColumns<FirebirdColumn> parseColumns(ResultSet resultSet) throws SQLException {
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
    public static DBColumns<FirebirdColumn> parseColumns(ResultSet resultSet, List<String> excludes) throws SQLException {
        ResultSetMetaData resultSetMetaData = resultSet.getMetaData();
        int columnCount = resultSetMetaData.getColumnCount();
        DBColumns<FirebirdColumn> columns = new DBColumns<>();
        for (int i = 1; i <= columnCount; i++) {
            String columnLabel = resultSetMetaData.getColumnLabel(i);
            if (excludes.contains(columnLabel)) {
                continue;
            }
            String columnTypeName = resultSetMetaData.getColumnTypeName(i);
            int displaySize = resultSetMetaData.getColumnDisplaySize(i);
            int nullable = resultSetMetaData.isNullable(i);
            int scale = resultSetMetaData.getScale(i);
            String tableName = resultSetMetaData.getTableName(i);
            boolean autoIncrement = resultSetMetaData.isAutoIncrement(i);
            FirebirdColumn dbColumn = new FirebirdColumn();
            dbColumn.parseKey("");
            dbColumn.setDigits(scale);
            dbColumn.setName(columnLabel);
            dbColumn.setSize(displaySize);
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
     * @param schema     模式（Firebird 不使用）
     * @param tableName  表
     * @param columns    查询结果字段
     * @throws SQLException 异常
     */
    public static void enrichColumnMetadata(Connection connection, String schema, String tableName,
                                            DBColumns<FirebirdColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(tableName) || CollectionUtil.isEmpty(columns)) {
            return;
        }
        String sql = "SELECT RF.RDB$FIELD_NAME AS FIELD_NAME, RF.RDB$NULL_FLAG AS NULL_FLAG, "
                + "RF.RDB$DEFAULT_SOURCE AS DEFAULT_SOURCE, F.RDB$FIELD_TYPE AS FIELD_TYPE, "
                + "F.RDB$FIELD_SUB_TYPE AS FIELD_SUB_TYPE, F.RDB$FIELD_LENGTH AS FIELD_LENGTH, "
                + "F.RDB$FIELD_PRECISION AS FIELD_PRECISION, F.RDB$FIELD_SCALE AS FIELD_SCALE, "
                + "F.RDB$CHARACTER_LENGTH AS CHAR_LEN, RF.RDB$IDENTITY_TYPE AS IDENTITY_TYPE "
                + "FROM RDB$RELATION_FIELDS RF JOIN RDB$FIELDS F ON RF.RDB$FIELD_SOURCE = F.RDB$FIELD_NAME "
                + "WHERE RF.RDB$RELATION_NAME = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String columnName = trim(resultSet.getString("FIELD_NAME"));
                    FirebirdColumn column = columns.column(columnName);
                    if (column == null) {
                        continue;
                    }
                    String type = typeName(resultSet);
                    if (StringUtil.isNotBlank(type)) {
                        column.setType(type);
                    }
                    column.setSize(typeSize(resultSet));
                    column.setDigits(typeDigits(resultSet));
                    column.setNullable(resultSet.getObject("NULL_FLAG") == null);
                    column.setDefaultValue(resultSet.getString("DEFAULT_SOURCE"));
                    boolean identity = resultSet.getObject("IDENTITY_TYPE") != null;
                    column.setAutoIncrement(identity);
                    if (identity) {
                        column.setAutoIncrementType("IDENTITY");
                    }
                }
            }
        }
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet resultSet = metaData.getColumns(null, null, tableName, null)) {
            while (resultSet.next()) {
                FirebirdColumn column = columns.column(resultSet.getString("COLUMN_NAME"));
                if (column != null) {
                    column.setAutoIncrement("YES".equalsIgnoreCase(resultSet.getString("IS_AUTOINCREMENT")));
                    if (column.isAutoIncrement()) {
                        column.setAutoIncrementType("IDENTITY");
                    }
                }
            }
        }
    }

    /**
     * 判断 Firebird 字段类型是否为字符类型。
     *
     * @param fieldType RDB$FIELDS.RDB$FIELD_TYPE
     * @return 是否字符类型
     */
    public static boolean isCharacterType(int fieldType) {
        return fieldType == 14 || fieldType == 15 || fieldType == 37 || fieldType == 38 || fieldType == 261;
    }

    /**
     * 转换 RDB$FIELDS 字段类型为展示类型。
     *
     * @param resultSet 结果集
     * @return 类型名称
     * @throws SQLException 异常
     */
    public static String typeName(ResultSet resultSet) throws SQLException {
        int type = resultSet.getInt("FIELD_TYPE");
        int subType = resultSet.getInt("FIELD_SUB_TYPE");
        int scale = Math.abs(resultSet.getInt("FIELD_SCALE"));
        int precision = resultSet.getInt("FIELD_PRECISION");
        return switch (type) {
            case 7 -> scale > 0 ? "NUMERIC(" + (precision > 0 ? precision : 4) + "," + scale + ")" : "SMALLINT";
            case 8 -> scale > 0 ? "NUMERIC(" + (precision > 0 ? precision : 9) + "," + scale + ")" : "INTEGER";
            case 16 -> scale > 0 ? "DECIMAL(" + (precision > 0 ? precision : 18) + "," + scale + ")" : "BIGINT";
            case 26 -> "INT128";
            case 23 -> "BOOLEAN";
            case 24 -> "DECFLOAT(16)";
            case 25 -> "DECFLOAT(34)";
            case 10 -> "FLOAT";
            case 11, 27 -> "DOUBLE PRECISION";
            case 12 -> "DATE";
            case 13 -> "TIME";
            case 28 -> "TIME WITH TIME ZONE";
            case 35 -> "TIMESTAMP";
            case 29 -> "TIMESTAMP WITH TIME ZONE";
            case 14, 15 -> "CHAR(" + typeSize(resultSet) + ")";
            case 37, 38 -> "VARCHAR(" + typeSize(resultSet) + ")";
            case 261 -> subType == 1 ? "BLOB SUB_TYPE TEXT" : "BLOB";
            default -> "VARCHAR(" + typeSize(resultSet) + ")";
        };
    }

    /**
     * 计算字段长度。
     *
     * @param resultSet 结果集
     * @return 长度
     * @throws SQLException 异常
     */
    private static int typeSize(ResultSet resultSet) throws SQLException {
        int charLength = resultSet.getInt("CHAR_LEN");
        if (charLength > 0) {
            return charLength;
        }
        return resultSet.getInt("FIELD_LENGTH");
    }

    /**
     * 计算字段小数位。
     *
     * @param resultSet 结果集
     * @return 小数位
     * @throws SQLException 异常
     */
    private static int typeDigits(ResultSet resultSet) throws SQLException {
        int scale = resultSet.getInt("FIELD_SCALE");
        return Math.abs(scale);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    /**
     * 规范化触发器定义，Firebird 触发器体仅保留 PSQL 主体。
     *
     * @param definition 原始定义
     * @return 规范化后的定义
     */
    public static String fixTiggerDefinition(String definition) {
        return normalizeTriggerBody(definition);
    }

    /**
     * 规范化触发器体：去掉完整 CREATE TRIGGER 头部，仅保留触发体。
     *
     * @param definition 原始定义
     * @return 触发器体
     */
    public static String normalizeTriggerBody(String definition) {
        if (StringUtil.isBlank(definition)) {
            return "";
        }
        String text = definition.trim();
        Matcher matcher = Pattern.compile("(?is)^\\s*CREATE\\s+(?:OR\\s+ALTER\\s+)?TRIGGER\\b.*?\\bAS\\b\\s*(.+)$")
                .matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        // Firebird 系统表回读的 RDB$TRIGGER_SOURCE 自带 AS 前缀
        Matcher asMatcher = Pattern.compile("(?is)^AS\\b\\s*").matcher(text);
        if (asMatcher.find()) {
            return text.substring(asMatcher.end()).trim();
        }
        return text;
    }

    /**
     * 提取可拼接的触发器主体（不含 AS 前缀），必要时补齐 PSQL 块
     *
     * @param definition 原始定义
     * @return 触发器主体
     */
    public static String triggerBody(String definition) {
        String body = normalizeTriggerBody(definition);
        if (StringUtil.isBlank(body)) {
            return "";
        }
        if (!StringUtil.startWithIgnoreCase(body, "BEGIN")
                && !StringUtil.startWithIgnoreCase(body, "DECLARE")) {
            body = "BEGIN " + body + " END";
        }
        return body;
    }

    /**
     * 默认环境参数
     *
     * @return 结果
     */
    public static String defaultEnvironment() {
        return "charSet=UTF8";
    }

    /**
     * Firebird类型SQL
     *
     * @param column 字段
     * @return 类型SQL
     */
    public static String columnType(DBColumn column) {
        String type = column.getType();
        if (StringUtil.isBlank(type)) {
            return type;
        }
        type = type.trim();
        if (type.contains("(")) {
            return type;
        }
        if (column.supportSize() && column.getSize() != null) {
            StringBuilder builder = new StringBuilder(type).append("(").append(column.getSize());
            if (column.supportDigits() && column.getDigits() != null) {
                builder.append(",").append(column.getDigits());
            }
            return builder.append(")").toString();
        }
        if (column.supportValue() && column.getValue() != null) {
            return type + "(" + column.getValue() + ")";
        }
        return type;
    }

    /**
     * 字段默认值SQL（不含 DEFAULT 关键字）
     *
     * @param column 字段
     * @return 默认值表达式
     */
    public static String defaultValueSql(DBColumn column) {
        Object value = column.getDefaultValueFix();
        if (value == null) {
            return null;
        }
        String text = value.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        if (StringUtil.startWithIgnoreCase(text, "DEFAULT ")) {
            return text.substring(8).trim();
        }
        if (text.startsWith("'") || text.startsWith("(")
                || text.equalsIgnoreCase("NULL") || text.equalsIgnoreCase("CURRENT_TIMESTAMP")
                || text.equalsIgnoreCase("CURRENT_DATE") || text.equalsIgnoreCase("CURRENT_TIME")
                || text.equalsIgnoreCase("TRUE") || text.equalsIgnoreCase("FALSE")) {
            return text;
        }
        if (column.supportBoolean()) {
            if (text.equalsIgnoreCase("1") || text.equalsIgnoreCase("true")) {
                return "TRUE";
            }
            if (text.equalsIgnoreCase("0") || text.equalsIgnoreCase("false")) {
                return "FALSE";
            }
        }
        if (column.supportString() || column.supportText()) {
            return DBUtil.wrapData(text, DBDialect.FIREBIRD).toString();
        }
        return text;
    }

    /**
     * 生成建字段定义
     *
     * @param column          字段
     * @param includeIdentity 是否包含自增
     * @param includeDefault  是否包含默认值
     * @return 定义SQL
     */
    public static String columnDefinition(DBColumn column, boolean includeIdentity, boolean includeDefault) {
        StringBuilder builder = new StringBuilder();
        builder.append(DBUtil.wrap(column.getName(), DBDialect.FIREBIRD))
                .append(" ").append(columnType(column));
        if (includeDefault) {
            String defaultValue = defaultValueSql(column);
            if (defaultValue != null) {
                builder.append(" DEFAULT ").append(defaultValue);
            }
        }
        if (includeIdentity && column.supportAutoIncrement() && column.isAutoIncrement()) {
            if (StringUtil.equalsIgnoreCase("SEQUENCE_TRIGGER", column.getAutoIncrementType())) {
                // 序列触发器模式由独立序列和触发器实现
            } else if (StringUtil.containsIgnoreCase(column.getAutoIncrementType(), "ALWAYS")) {
                builder.append(" GENERATED ALWAYS AS IDENTITY");
            } else {
                builder.append(" GENERATED BY DEFAULT AS IDENTITY");
            }
        }
        if (!column.isNullable()) {
            builder.append(" NOT NULL");
        }
        return builder.toString();
    }

    /**
     * 生成序列触发器方式的自动递增附加SQL
     *
     * @param tableName 表名
     * @param column    字段
     * @return SQL列表
     */
    public static java.util.List<String> sequenceTriggerSql(String tableName, DBColumn column) {
        if (!column.supportAutoIncrement() || !column.isAutoIncrement()
                || !StringUtil.equalsIgnoreCase("SEQUENCE_TRIGGER", column.getAutoIncrementType())) {
            return java.util.List.of();
        }
        String sequenceName = shorten(tableName + "_" + column.getName() + "_SEQ", 63);
        String triggerName = shorten("BI_" + tableName + "_" + column.getName(), 63);
        String wrapSeq = DBUtil.wrap(sequenceName, DBDialect.FIREBIRD);
        String wrapTable = DBUtil.wrap(tableName, DBDialect.FIREBIRD);
        String wrapColumn = DBUtil.wrap(column.getName(), DBDialect.FIREBIRD);
        String sql = "CREATE OR ALTER TRIGGER " + DBUtil.wrap(triggerName, DBDialect.FIREBIRD)
                + " FOR " + wrapTable + " ACTIVE BEFORE INSERT POSITION 0 AS BEGIN "
                + "IF (NEW." + wrapColumn + " IS NULL) THEN NEW." + wrapColumn
                + " = NEXT VALUE FOR " + wrapSeq + "; END";
        return java.util.List.of("CREATE SEQUENCE " + wrapSeq + " START WITH 1 INCREMENT BY 1", sql);
    }

    /**
     * 生成触发器创建SQL
     *
     * @param trigger   触发器
     * @param tableName 表名
     * @return SQL
     */
    public static String triggerCreateSql(DBTrigger trigger, String tableName) {
        String policy = StringUtil.blankToDefault(trigger.getPolicy(), "BEFORE INSERT").trim();
        policy = policy.replaceAll("\\s+", " ");
        String body = triggerBody(trigger.getDefinition());
        if (StringUtil.isBlank(body)) {
            return "";
        }
        return "CREATE OR ALTER TRIGGER " + DBUtil.wrap(trigger.getName(), DBDialect.FIREBIRD)
                + " FOR " + DBUtil.wrap(tableName, DBDialect.FIREBIRD)
                + " ACTIVE " + policy + " POSITION 0 AS " + body;
    }

    /**
     * 超长名称截断
     *
     * @param name 名称
     * @param max  最大长度
     * @return 结果
     */
    public static String shorten(String name, int max) {
        return name.length() <= max ? name : name.substring(0, max);
    }

    /**
     * 例程参数类型SQL
     *
     * @param param 参数
     * @return 类型SQL
     */
    public static String routineType(DBRoutineParam param) {
        String type = param.getType();
        if (StringUtil.isBlank(type)) {
            return "";
        }
        type = type.trim();
        if (type.contains("(")) {
            return type;
        }
        // 与建表列一致：字符串/二进制类型未填长度时回退推荐长度，
        // 否则会生成 Firebird 不接受的 VARCHAR/CHAR（无长度）参数定义。
        Integer size = param.getSize();
        if (size == null && DBColumnFieldManager.supportSize(DBDialect.FIREBIRD, type)
                && (DBColumnFieldManager.supportString(DBDialect.FIREBIRD, type)
                || DBColumnFieldManager.supportBinary(DBDialect.FIREBIRD, type))) {
            size = DBColumnFieldManager.suggestSize(DBDialect.FIREBIRD, type);
        }
        if (DBColumnFieldManager.supportSize(DBDialect.FIREBIRD, type) && size != null) {
            StringBuilder builder = new StringBuilder(type).append("(").append(size);
            if (DBColumnFieldManager.supportDigits(DBDialect.FIREBIRD, type) && param.getDigits() != null) {
                builder.append(",").append(param.getDigits());
            }
            return builder.append(")").toString();
        }
        if (DBColumnFieldManager.supportValue(DBDialect.FIREBIRD, type) && param.getValue() != null) {
            return type + "(" + param.getValue() + ")";
        }
        return type;
    }

    /**
     * 包装例程体为PSQL块
     *
     * @param body 主体
     * @return PSQL块
     */
    public static String routineBody(String body) {
        if (StringUtil.isBlank(body)) {
            return "BEGIN END";
        }
        String text = body.trim();
        // Firebird DSQL 直接执行完整例程语句，末尾不允许多余的语句分隔分号
        while (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        if (StringUtil.startWithIgnoreCase(text, "BEGIN")) {
            return text;
        }
        return "BEGIN " + text + " END";
    }

    public static String columnDefinition(DBColumn column) {
        return columnDefinition(column, true, true);
    }

    public static String sqlLiteral(String value) {
        if (value == null) {
            return "NULL";
        }
        return "'" + value.replace("'", "''") + "'";
    }

    public static String tableCreateSql(String tableName, List<FirebirdColumn> columns,
                                        List<String> pkColumns, List<List<String>> uniqueColumnLists) {
        List<String> parts = new ArrayList<>();
        if (columns != null) {
            for (FirebirdColumn column : columns) {
                parts.add("    " + columnDefinition(column));
            }
        }
        if (pkColumns != null && !pkColumns.isEmpty()) {
            parts.add("    PRIMARY KEY ("
                    + String.join(", ", pkColumns.stream().map(c -> DBUtil.wrap(c, DBDialect.FIREBIRD)).toList())
                    + ")");
        }
        if (uniqueColumnLists != null) {
            for (List<String> uniqueColumns : uniqueColumnLists) {
                if (uniqueColumns != null && !uniqueColumns.isEmpty()) {
                    parts.add("    UNIQUE ("
                            + String.join(", ", uniqueColumns.stream().map(c -> DBUtil.wrap(c, DBDialect.FIREBIRD)).toList())
                            + ")");
                }
            }
        }
        return "CREATE TABLE " + DBUtil.wrap(tableName, DBDialect.FIREBIRD) + " (\n"
                + String.join(",\n", parts) + "\n)";
    }
}
