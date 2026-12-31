package cn.oyzh.easyshell.query.derby;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.ShellDerbyHelper;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.derby.object.DerbyRecord;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;
import cn.oyzh.easyshell.util.derby.ShellDerbyDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Derby查询结果
 *
 * @author oyzh
 * @since 2026-11-04
 */
public abstract class ShellDerbyQueryResult
        extends DBExecuteResult<DerbyColumn, DerbyRecord> {

    @Override
    public DBColumns<DerbyColumn> getColumns() {
        return (DBColumns<DerbyColumn>) super.getColumns();
    }

    @Override
    public List<DerbyRecord> getRecords() {
        return (List<DerbyRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<DerbyColumn> parseColumns(ResultSet resultSet) throws Exception {
        DBColumns<DerbyColumn> columns = new DBColumns<>();
        ResultSetMetaData metaData = resultSet.getMetaData();
        for (int index = 1; index <= metaData.getColumnCount(); index++) {
            DerbyColumn column = new DerbyColumn();
            String typeName = metaData.getColumnTypeName(index);
            column.setName(metaData.getColumnLabel(index));
            column.setType(typeName);
            int precision = metaData.getPrecision(index);
            int scale = metaData.getScale(index);
            column.setSize(precision > 0
                    ? precision : ShellDerbyColumnUtil.normalizeJdbcSize(typeName));
            column.setDigits(scale > 0 ? scale : null);
            column.setPosition(index);
            String schemaName = metaData.getSchemaName(index);
            column.setDbName(StringUtil.isBlank(schemaName) ? null : schemaName);
            column.setTableName(metaData.getTableName(index));
            column.setNullable(metaData.isNullable(index)
                    != ResultSetMetaData.columnNoNulls);
            column.setAutoIncrement(metaData.isAutoIncrement(index));
            columns.add(column);
        }
        return columns;
    }

    @Override
    protected DerbyRecord createRecord(DBColumns<DerbyColumn> columns, boolean readonly) {
        return new DerbyRecord(columns, readonly);
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema,
                                        String tableName) throws Exception {
        ShellDerbyHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, DerbyColumn column,
                                    Object value) {
        return ShellDerbyDataUtil.valueStandardization(column, value);
    }

    @Override
    protected DBQuerySource resolveSourceName(String sql, String defaultSchema) {
        DBQuerySource source = super.resolveSourceName(sql, defaultSchema);
        if (source == null) {
            return null;
        }
        String schema = StringUtil.isBlank(source.schema())
                ? null : source.schema().toUpperCase(Locale.ROOT);
        return new DBQuerySource(schema, source.name().toUpperCase(Locale.ROOT));
    }

    /**
     * 根据表字段补充查询结果字段信息
     *
     * @param tableColumns 表字段列表
     */
    public void enrichColumns(List<DerbyColumn> tableColumns) {
        if (CollectionUtil.isEmpty(this.columns)
                || CollectionUtil.isEmpty(tableColumns)) {
            return;
        }
        Map<String, DerbyColumn> columnMap = new HashMap<>();
        for (DerbyColumn column : tableColumns) {
            columnMap.put(column.getName().toLowerCase(Locale.ROOT), column);
        }
        String dbName = this.dbName();
        String tableName = this.tableName();
        for (DerbyColumn column : this.getColumns()) {
            DerbyColumn tableColumn = columnMap.get(
                    column.getName().toLowerCase(Locale.ROOT));
            if (tableColumn == null) {
                continue;
            }
            String label = column.getName();
            String type = column.getType();
            Integer size = column.getSize();
            column.copy(tableColumn);
            column.setName(label);
            column.setType(type);
            column.setSize(size == null ? tableColumn.getSize() : size);
            if (StringUtil.isBlank(column.getDbName())) {
                column.setDbName(dbName);
            }
            if (StringUtil.isBlank(column.getTableName())) {
                column.setTableName(tableName);
            }
        }
    }

//    /**
//     * 字段列表
//     */
//    protected DBColumns<DerbyColumn> columns;
//
//    /**
//     * 行列表
//     */
//    protected List<DerbyRecord> records;
//
//
//    @Override
//    public int getCount() {
//        return this.records == null ? 0 : this.records.size();
//    }
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    public String dbName() {
//        if (this.columns != null) {
//            for (DerbyColumn column : this.columns) {
//                if (StringUtil.isNotBlank(column.getDbName())) {
//                    return column.getDbName();
//                }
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
//            for (DerbyColumn column : this.columns) {
//                if (StringUtil.isNotBlank(column.getTableName())) {
//                    return column.getTableName();
//                }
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
//    public DerbyColumn getPrimaryKey() {
//        if (this.columns != null) {
//            for (DerbyColumn column : this.columns) {
//                if (column.isPrimaryKey()) {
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
//        return !this.readonly && StringUtil.isNotBlank(this.tableName()) && this.getPrimaryKey() != null;
//    }
//
//    /**
//     * 获取字段列表
//     *
//     * @return 字段列表
//     */
//    public List<DerbyColumn> columnList() {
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
//    public DBColumns<DerbyColumn> getColumns() {
//        return this.columns == null ? new DBColumns<>() : this.columns;
//    }
//
//    /**
//     * 设置字段列表
//     *
//     * @param columns 字段列表
//     */
//    public void setColumns(DBColumns<DerbyColumn> columns) {
//        this.columns = columns;
//    }
//
//    /**
//     * 获取行列表
//     *
//     * @return 行列表
//     */
//    public List<DerbyRecord> getRecords() {
//        return this.records == null ? Collections.emptyList() : this.records;
//    }
//
//    /**
//     * 设置行列表
//     *
//     * @param records 行列表
//     */
//    public void setRecords(List<DerbyRecord> records) {
//        this.records = records;
//    }
//
}
