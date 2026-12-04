package cn.oyzh.easyshell.query.sqlserver;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerHelper;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecord;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerDataUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * SqlServer查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellSqlServerQueryResult
        extends DBExecuteResult<SqlServerColumn, SqlServerRecord> {

    @Override
    public DBColumns<SqlServerColumn> getColumns() {
        return (DBColumns<SqlServerColumn>) super.getColumns();
    }

    @Override
    public List<SqlServerRecord> getRecords() {
        return (List<SqlServerRecord>) super.getRecords();
    }

    /**
     * SQL Server 只有能安全定位来源表时才允许编辑。
     *
     * @return 是否可更新
     */
    @Override
    public boolean isUpdatable() {
        return StringUtil.isNotBlank(this.tableName()) && super.isUpdatable();
    }

    @Override
    protected DBColumns<SqlServerColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellSqlServerHelper.parseColumns(resultSet);
    }

    @Override
    protected SqlServerRecord createRecord(DBColumns<SqlServerColumn> columns, boolean readonly) {
        return new SqlServerRecord(columns, readonly);
    }

    @Override
    protected Object readValue(ResultSet resultSet, SqlServerColumn column,
                               int index) throws Exception {
        return this.getValue(resultSet, column, index);
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema,
                                        String tableName) throws Exception {
        ShellSqlServerHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, SqlServerColumn column,
                                    Object value) throws Exception {
        return this.parseValue(column, value);
    }

    @Override
    protected DBQuerySource resolveSourceName(String sql, String defaultSchema) {
        ShellSqlServerQuerySource source = ShellSqlServerQuerySource.parse(sql);
        return source == null ? null : new DBQuerySource(source.schema(), source.table());
    }

    /**
     * 回填查询结果所属表。
     */
    public void fillSource() {
        DBQuerySource source = this.resolveSourceName(this.content, this.schema());
        if (source != null) {
            this.fillColumnSource(source.schema(), source.name());
        }
    }

//    /**
//     * 字段列表
//     */
//    protected DBColumns<SqlServerColumn> columns;
//
//    /**
//     * 行列表
//     */
//    protected List<SqlServerRecord> records;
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
//            for (SqlServerColumn column : this.columns) {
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
//            for (SqlServerColumn column : this.columns) {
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
//    public SqlServerColumn getPrimaryKey() {
//        if (this.columns != null) {
//            for (SqlServerColumn column : this.columns) {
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
//        if (StringUtil.isBlank(this.tableName())) {
//            return false;
//        }
//        if (this.columns != null) {
//            for (SqlServerColumn column : this.columns) {
//                if (column.isAutoIncrement()) {
//                    return true;
//                }
//            }
//        }
//        return false;
//    }
//
//    /**
//     * 获取字段列表
//     *
//     * @return 字段列表
//     */
//    public List<SqlServerColumn> columnList() {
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
//    public DBColumns<SqlServerColumn> getColumns() {
//        return columns;
//    }
//
//    /**
//     * 设置字段列表
//     *
//     * @param columns 字段列表
//     */
//    public void setColumns(DBColumns<SqlServerColumn> columns) {
//        this.columns = columns;
//    }
//
//    /**
//     * 回填字段所属模式
//     * SqlServer的ResultSet元数据通常不返回schema，使用执行SQL时的当前模式补充
//     *
//     * @param schema 模式名称
//     */
//    public void fillSchema(String schema) {
//        if (StringUtil.isBlank(schema) || this.columns == null) {
//            return;
//        }
//        for (SqlServerColumn column : this.columns) {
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
//    public List<SqlServerRecord> getRecords() {
//        return records;
//    }
//
//    /**
//     * 设置行列表
//     *
//     * @param records 行列表
//     */
//    public void setRecords(List<SqlServerRecord> records) {
//        this.records = records;
//    }

    /**
     * 读取字段值
     * <p>
     * 带时区的时间类型通过字符串读取，避免丢失时区信息。
     *
     * @param resultSet 结果集
     * @param column    字段
     * @param index     索引
     * @return 字段值
     * @throws SQLException 异常
     */
    protected Object getValue(ResultSet resultSet, SqlServerColumn column, int index) throws SQLException {
        String type = column == null ? null : column.getType();
        if (StringUtil.equalsIgnoreCase(type, "DATETIMEOFFSET")) {
            return resultSet.getString(index);
        }
        return resultSet.getObject(index);
    }

    /**
     * 解析字段值，转换为便于界面展示的形式
     * <p>
     * 二进制值保留byte[]供编辑器识别；SQL Server CLR类型转换为可显示字符串。
     *
     * @param value 字段值
     * @return 解析后的字段值
     * @throws SQLException 异常
     */
    protected Object parseValue(Object value) throws SQLException {
        return this.parseValue(null, value);
    }

    /**
     * 解析字段值，转换为便于界面展示的形式。
     *
     * @param column 字段
     * @param value  字段值
     * @return 解析后的字段值
     * @throws SQLException 异常
     */
    protected Object parseValue(SqlServerColumn column, Object value) throws SQLException {
        if (value == null) {
            return null;
        }
        value = ShellSqlServerDataUtil.valueStandardization(column, value);
        if (value == null) {
            return null;
        }
        // hierarchyid、geometry、geography等SQL Server CLR类型统一显示为字符串
        String className = value.getClass().getName();
        if (className.startsWith("microsoft.sql.")
                || className.startsWith("com.microsoft.sqlserver.jdbc.")) {
            return value.toString();
        }
        return value;
    }

}
