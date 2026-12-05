package cn.oyzh.easyshell.query.oracle;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.oracle.record.OracleRecord;
import cn.oyzh.easyshell.oracle.ShellOracleHelper;
import cn.oyzh.easyshell.util.oracle.ShellOracleComplexValueUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;
import cn.oyzh.fx.db.util.DBDataUtil;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Oracle查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellOracleQueryResult
        extends DBExecuteResult<OracleColumn, OracleRecord> {

    private static final Pattern FROM_SOURCE = Pattern.compile(
            "\\bFROM\\s+((?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)(?:\\s*\\.\\s*(?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*))?)",
            Pattern.CASE_INSENSITIVE);

    @Override
    public DBColumns<OracleColumn> getColumns() {
        return (DBColumns<OracleColumn>) super.getColumns();
    }

    @Override
    public List<OracleRecord> getRecords() {
        return (List<OracleRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<OracleColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellOracleHelper.parseColumns(resultSet);
    }

    @Override
    protected OracleRecord createRecord(DBColumns<OracleColumn> columns, boolean readonly) {
        return new OracleRecord(columns, readonly);
    }

    @Override
    protected Object normalizeValue(Connection connection, OracleColumn column,
                                    Object value) throws SQLException {
        if (column.supportJson() && value instanceof CharSequence sequence) {
            value = DBDataUtil.normalizeJson(sequence.toString());
        }
        if (column.isObjectType() || column.isCollectionType()) {
            return ShellOracleComplexValueUtil.toJsonValue(connection, value);
        }
        return ShellOracleDataUtil.valueStandardization(connection, value);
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
                    C.COLUMN_NAME,
                    C.DATA_TYPE,
                    C.DATA_TYPE_OWNER,
                    T.TYPECODE,
                    C.VIRTUAL_COLUMN,
                    C.DATA_DEFAULT
                FROM ALL_TAB_COLS C
                LEFT JOIN ALL_TYPES T
                  ON T.OWNER = C.DATA_TYPE_OWNER
                 AND T.TYPE_NAME = C.DATA_TYPE
                WHERE C.OWNER = ?
                  AND C.TABLE_NAME = ?
                  AND C.HIDDEN_COLUMN = 'NO'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    OracleColumn column = this.getColumns().column(
                            resultSet.getString("COLUMN_NAME"));
                    if (column == null) {
                        continue;
                    }
                    String dataType = resultSet.getString("DATA_TYPE");
                    if (StringUtil.isNotBlank(dataType)) {
                        column.setType(dataType);
                    }
                    String typeOwner = resultSet.getString("DATA_TYPE_OWNER");
                    String typeCode = resultSet.getString("TYPECODE");
                    if (StringUtil.isNotBlank(typeOwner)) {
                        column.setTypeOwner(typeOwner);
                    }
                    if (StringUtil.isNotBlank(typeCode)) {
                        column.setTypeCode(typeCode);
                    }
                    if (column.isObjectType() || column.isCollectionType()) {
                        if (StringUtil.isBlank(column.getTypeOwner())) {
                            column.setTypeOwner(schema);
                        }
                        column.setTypeMeta(ShellOracleComplexValueUtil.loadTypeMeta(
                                connection, column.getTypeOwner(), column.getType()));
                    }
                    String defaultValue = resultSet.getString("DATA_DEFAULT");
                    boolean virtual = "YES".equalsIgnoreCase(
                            resultSet.getString("VIRTUAL_COLUMN"));
                    column.setVirtual(virtual);
                    if (column.isGenerated()) {
                        column.setGeneratedExpression(defaultValue);
                        column.setDefaultValue(null);
                    } else {
                        column.setDefaultValue(defaultValue);
                    }
                }
            }
        }
    }

    @Override
    protected boolean initPrimaryKeys(Connection connection, String schema,
                                      String tableName) throws Exception {
        if (super.initPrimaryKeys(connection, schema, tableName)) {
            return true;
        }
        DatabaseMetaData metaData = connection.getMetaData();
        String dependencySql = """
                SELECT DISTINCT REFERENCED_OWNER, REFERENCED_NAME
                FROM ALL_DEPENDENCIES
                WHERE OWNER = ?
                  AND NAME = ?
                  AND REFERENCED_TYPE = 'TABLE'
                """;
        boolean found = false;
        try (PreparedStatement statement = connection.prepareStatement(dependencySql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet dependencies = statement.executeQuery()) {
                while (dependencies.next()) {
                    String owner = dependencies.getString(1);
                    String referencedTable = dependencies.getString(2);
                    if (StringUtil.isBlank(owner) || StringUtil.isBlank(referencedTable)) {
                        continue;
                    }
                    try (ResultSet keys = metaData.getPrimaryKeys(
                            null, owner, referencedTable)) {
                        while (keys.next()) {
                            found = true;
                            OracleColumn column = this.getColumns().column(
                                    keys.getString("COLUMN_NAME"));
                            if (column != null) {
                                column.setPrimaryKey(true);
                            }
                        }
                    }
                }
            }
        }
        return found;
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
             ResultSet resultSet = statement.executeQuery(
                     "SELECT SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA') FROM DUAL")) {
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
//    protected DBColumns<OracleColumn> columns;
//
//    /**
//     * 行列表
//     */
//    protected List<OracleRecord> records;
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
//            for (OracleColumn column : this.columns) {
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
//            for (OracleColumn column : this.columns) {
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
//    public OracleColumn getPrimaryKey() {
//        if (this.columns != null) {
//            for (OracleColumn column : this.columns) {
//                if (column.isPrimaryKey() && column.isAutoIncrement()) {
//                    return column;
//                }
//            }
//            for (OracleColumn column : this.columns) {
//                if (column.isPrimaryKey()) {
//                    return column;
//                }
//            }
//            for (OracleColumn column : this.columns) {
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
//    public List<OracleColumn> columnList() {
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
//    public DBColumns<OracleColumn> getColumns() {
//        return columns;
//    }
//
//    /**
//     * 设置字段列表
//     *
//     * @param columns 字段列表
//     */
//    public void setColumns(DBColumns<OracleColumn> columns) {
//        this.columns = columns;
//    }
//
//    /**
//     * 回填字段所属模式
//     * Oracle表达式、聚合等结果的元数据通常不返回模式，使用执行SQL时的当前模式补充
//     *
//     * @param schema 模式名称
//     */
//    public void fillSchema(String schema) {
//        if (StringUtil.isBlank(schema) || this.columns == null) {
//            return;
//        }
//        for (OracleColumn column : this.columns) {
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
//    public List<OracleRecord> getRecords() {
//        return records;
//    }
//
//    /**
//     * 设置行列表
//     *
//     * @param records 行列表
//     */
//    public void setRecords(List<OracleRecord> records) {
//        this.records = records;
//    }
}
