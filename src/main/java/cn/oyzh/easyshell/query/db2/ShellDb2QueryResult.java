package cn.oyzh.easyshell.query.db2;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.util.db2.ShellDb2ComplexValueUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;
import cn.oyzh.fx.db.util.DBDataUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Db2查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellDb2QueryResult
        extends DBExecuteResult<Db2Column, Db2Record> {

    private static final Pattern FROM_SOURCE = Pattern.compile(
            "\\bFROM\\s+((?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)(?:\\s*\\.\\s*(?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*))?)",
            Pattern.CASE_INSENSITIVE);

    @Override
    public DBColumns<Db2Column> getColumns() {
        return (DBColumns<Db2Column>) super.getColumns();
    }

    @Override
    public List<Db2Record> getRecords() {
        return (List<Db2Record>) super.getRecords();
    }

    @Override
    protected DBColumns<Db2Column> parseColumns(ResultSet resultSet) throws Exception {
        return ShellDb2Helper.parseColumns(resultSet);
    }

    @Override
    protected Db2Record createRecord(DBColumns<Db2Column> columns, boolean readonly) {
        return new Db2Record(columns, readonly);
    }

    @Override
    protected Object readValue(ResultSet resultSet, Db2Column column,
                               int index) throws Exception {
        return ShellDb2DataUtil.materialize(resultSet, column);
    }

    @Override
    protected Object normalizeValue(Connection connection, Db2Column column,
                                    Object value) throws Exception {
        if (column.supportJson() && value instanceof CharSequence sequence) {
            value = DBDataUtil.normalizeJson(sequence.toString());
        }
        if (column.isObjectType() || column.isCollectionType()) {
            return ShellDb2ComplexValueUtil.toJsonValue(connection, value);
        }
        return ShellDb2DataUtil.valueStandardization(connection, value);
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema,
                                        String tableName) throws SQLException {
        if (connection == null || this.columns == null
                || schema == null || schema.isBlank()
                || tableName == null || tableName.isBlank()) {
            return;
        }
        String sql = """
                SELECT
                    C.COLNAME AS COLUMN_NAME,
                    C.TYPENAME AS DATA_TYPE,
                    C.TYPESCHEMA AS DATA_TYPE_OWNER,
                    C.GENERATED,
                    C.IDENTITY,
                    C.DEFAULT AS DATA_DEFAULT,
                    C.TEXT AS GENERATED_EXPRESSION
                FROM SYSCAT.COLUMNS C
                WHERE C.TABSCHEMA = ?
                  AND C.TABNAME = ?
                  AND C.HIDDEN <> 'Y'
                  AND C.HIDDEN <> 'A'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Db2Column column = this.getColumns().column(
                            resultSet.getString("COLUMN_NAME"));
                    if (column == null) {
                        continue;
                    }
                    String dataType = resultSet.getString("DATA_TYPE");
                    if (StringUtil.isNotBlank(dataType)) {
                        column.setType(dataType);
                    }
                    String typeOwner = resultSet.getString("DATA_TYPE_OWNER");
                    if (StringUtil.isNotBlank(typeOwner)) {
                        column.setTypeOwner(typeOwner);
                    }
                    String defaultValue = resultSet.getString("DATA_DEFAULT");
                    String generatedExpression = ShellDb2Helper.generatedExpression(
                            resultSet.getString("GENERATED_EXPRESSION"));
                    boolean virtual = StringUtil.equalsIgnoreCase(
                            "A", resultSet.getString("GENERATED"))
                            && !StringUtil.equalsIgnoreCase(
                            "Y", resultSet.getString("IDENTITY"));
                    column.setVirtual(virtual);
                    if (column.isGenerated()) {
                        column.setGeneratedExpression(generatedExpression);
                        column.setDefaultValue(null);
                    } else {
                        column.setDefaultValue(defaultValue);
                    }
                }
            }
        }
    }

    @Override
    protected DBQuerySource resolveSourceName(String sql, String defaultSchema) {
        DBQuerySource source = this.findSourceName(sql);
        if (source == null) {
            return null;
        }
        String schema = StringUtil.isBlank(source.schema())
                ? defaultSchema : source.schema();
        return new DBQuerySource(schema, source.name());
    }

    /**
     * 查找来源名称
     *
     * @param sql SQL
     * @return 处理结果
     */
    private DBQuerySource findSourceName(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = FROM_SOURCE.matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        String source = matcher.group(1).trim();
        int dot = source.lastIndexOf('.');
        if (dot < 0) {
            return new DBQuerySource(null, unquote(source));
        }
        return new DBQuerySource(
                unquote(source.substring(0, dot)),
                unquote(source.substring(dot + 1)));
    }

    @Override
    protected String currentSchema(Connection connection) {
        String current = super.currentSchema(connection);
        if (StringUtil.isNotBlank(current)) {
            return current;
        }
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("VALUES CURRENT SCHEMA")) {
            return resultSet.next() ? resultSet.getString(1) : null;
        } catch (SQLException ignored) {
            return null;
        }
    }

    /**
     * 去除引号
     *
     * @param value 值
     * @return 结果字符串
     */
    private String unquote(String value) {
        String result = value.trim();
        if (result.length() >= 2
                && result.startsWith("\"") && result.endsWith("\"")) {
            result = result.substring(1, result.length() - 1);
        }
        return result.toUpperCase(Locale.ROOT);
    }

//    /**
//     * 字段列表
//     */
//    protected DBColumns<Db2Column> columns;
//
//    /**
//     * 行列表
//     */
//    protected List<Db2Record> records;
//
//    @Override
//    public int getCount() {
//        return this.records == null ? 0 : this.records.size();
//    }
//
//    /**
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        if (this.columns != null) {
//            for (Db2Column column : this.columns) {
//                return column.getSchema();
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取表名称
//     *
//     * @return 表名称
//     */
//    public String tableName() {
//        if (this.columns != null) {
//            for (Db2Column column : this.columns) {
//                return column.getTableName();
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取主键
//     *
//     * @return 主键
//     */
//    public Db2Column getPrimaryKey() {
//        if (this.columns != null) {
//            for (Db2Column column : this.columns) {
//                if (column.isPrimaryKey() && column.isAutoIncrement()) {
//                    return column;
//                }
//            }
//            for (Db2Column column : this.columns) {
//                if (column.isPrimaryKey()) {
//                    return column;
//                }
//            }
//            for (Db2Column column : this.columns) {
//                if (column.isAutoIncrement()) {
//                    return column;
//                }
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 是否可更新
//     *
//     * @return 结果
//     */
//    public boolean isUpdatable() {
//        return this.getPrimaryKey() != null;
//    }
//
//    /**
//     * 获取字段列表
//     *
//     * @return 字段列表
//     */
//    public List<Db2Column> columnList() {
//        if (this.columns == null) {
//            return Collections.emptyList();
//        }
//        return this.columns;
//    }
//
//    /**
//     * 获取字段列表
//     *
//     * @return 字段列表
//     */
//    public DBColumns<Db2Column> getColumns() {
//        return columns;
//    }
//
//    /**
//     * 设置字段列表
//     *
//     * @param columns 字段列表
//     */
//    public void setColumns(DBColumns<Db2Column> columns) {
//        this.columns = columns;
//    }

//    /**
//     * 回填字段所属模式
//     * Db2表达式、聚合等结果的元数据通常不返回模式，使用执行SQL时的当前模式补充
//     *
//     * @param schema 模式名称
//     */
//    public void fillSchema(String schema) {
//        if (StringUtil.isBlank(schema) || this.columns == null) {
//            return;
//        }
//        for (DBColumn column : this.getColumns()) {
//            if (StringUtil.isBlank(column.getSchema())) {
//                column.setSchema(schema);
//            }
//        }
//    }
//
//    /**
//     * 获取行列表
//     *
//     * @return 行列表
//     */
//    public List<Db2Record> getRecords() {
//        return records;
//    }
//
//    /**
//     * 设置行列表
//     *
//     * @param records 行列表
//     */
//    public void setRecords(List<Db2Record> records) {
//        this.records = records;
//    }
}
