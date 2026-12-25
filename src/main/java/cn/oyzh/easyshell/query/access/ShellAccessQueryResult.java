package cn.oyzh.easyshell.query.access;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.object.AccessRecord;
import cn.oyzh.easyshell.util.access.ShellAccessColumnUtil;
import cn.oyzh.easyshell.util.access.ShellAccessDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.List;

/**
 * Microsoft Access 查询结果。
 * <p>
 * 字段信息全部来自 {@link ResultSetMetaData}。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public abstract class ShellAccessQueryResult extends DBExecuteResult<DBColumn, AccessRecord> {

    @Override
    public DBColumns<DBColumn> getColumns() {
        return (DBColumns<DBColumn>) super.getColumns();
    }

    @Override
    public List<AccessRecord> getRecords() {
        return (List<AccessRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<DBColumn> parseColumns(ResultSet resultSet) throws Exception {
        DBColumns<DBColumn> columns = new DBColumns<>();
        ResultSetMetaData metaData = resultSet.getMetaData();
        for (int index = 1; index <= metaData.getColumnCount(); index++) {
            DBColumnBase column = new DBColumnBase(DBDialect.ACCESS);
            String label = metaData.getColumnLabel(index);
            if (StringUtil.isBlank(label)) {
                label = metaData.getColumnName(index);
            }
            String typeName = metaData.getColumnTypeName(index);
            int jdbcType = metaData.getColumnType(index);
            column.setName(label);
            if (StringUtil.isBlank(typeName)) {
                typeName = ShellAccessColumnUtil.normalizeJdbcType(jdbcType);
            }
            column.setType(ShellAccessColumnUtil.normalizeType(typeName));
            column.setTypeCode(String.valueOf(jdbcType));
            Integer size = ShellAccessColumnUtil.parseSize(typeName);
            if (size == null && metaData.getPrecision(index) > 0) {
                size = metaData.getPrecision(index);
            }
            column.setSize(size);
            int scale = metaData.getScale(index);
            if (scale > 0) {
                column.setDigits(scale);
            }
            column.setPosition(index);
            column.setDbName(metaData.getCatalogName(index));
            column.setTableName(metaData.getTableName(index));
            column.setSchema(metaData.getSchemaName(index));
            column.setNullable(metaData.isNullable(index) != ResultSetMetaData.columnNoNulls);
            column.setAutoIncrement(metaData.isAutoIncrement(index));
            if (jdbcType == Types.BLOB || jdbcType == Types.BINARY || jdbcType == Types.VARBINARY
                    || jdbcType == Types.LONGVARBINARY) {
                column.setSize(size);
            }
            columns.add(column);
        }
        return columns;
    }

    @Override
    protected DBQuerySource readSource(ResultSetMetaData metaData) throws Exception {
        if (metaData.getColumnCount() == 0) {
            return new DBQuerySource(null, null);
        }
        String catalog = metaData.getCatalogName(1);
        String tableName = metaData.getTableName(1);
        return new DBQuerySource(StringUtil.isBlank(catalog) ? null : catalog,
                StringUtil.isBlank(tableName) ? null : tableName);
    }

    @Override
    protected AccessRecord createRecord(DBColumns<DBColumn> columns, boolean readonly) {
        return new AccessRecord(columns, readonly);
    }

    /**
     * 初始化主键字段。
     * <p>
     * 默认实现固定按 (null, schema, table) 查询，MySQL 等以 catalog 作为库维度的驱动无法命中；
     * 这里依次尝试当前 catalog、来源 schema 与 catalog+schema 三种组合，任一命中即标记主键。
     */
    @Override
    protected boolean initPrimaryKeys(Connection connection, String schema, String tableName) throws Exception {
        if (connection == null || StringUtil.isBlank(tableName)) {
            return false;
        }
        DatabaseMetaData metaData = connection.getMetaData();
        String catalog = null;
        try {
            catalog = connection.getCatalog();
        } catch (Exception ignored) {
        }
        int found = this.markPrimaryKeys(metaData, catalog, null, tableName);
        if (found == 0 && StringUtil.isNotBlank(schema) && !StringUtil.equals(schema, catalog)) {
            // MySQL 等以 catalog 为库维度的驱动：结果来源里拿到的是 catalog，
            // DBExecuteResult 会把它当作 schema 传入，因此这里按 catalog 再试一次
            found = this.markPrimaryKeys(metaData, schema, null, tableName);
        }
        if (found == 0 && StringUtil.isNotBlank(schema) && !StringUtil.equals(schema, catalog)) {
            found = this.markPrimaryKeys(metaData, null, schema, tableName);
        }
        if (found == 0 && StringUtil.isNotBlank(catalog) && StringUtil.isNotBlank(schema)) {
            found = this.markPrimaryKeys(metaData, catalog, schema, tableName);
        }
        return found > 0;
    }

    /**
     * 按指定 catalog/schema 查询并标记主键字段
     *
     * @param metaData  元数据
     * @param catalog   catalog
     * @param schema    schema
     * @param tableName 表名称
     * @return 命中数量
     */
    private int markPrimaryKeys(DatabaseMetaData metaData, String catalog, String schema, String tableName) {
        int found = 0;
        try (ResultSet keys = metaData.getPrimaryKeys(catalog, schema, tableName)) {
            while (keys.next()) {
                String columnName = keys.getString("COLUMN_NAME");
                DBColumn column = this.getColumns() == null ? null : this.getColumns().column(columnName);
                if (column != null) {
                    column.setPrimaryKey(true);
                    found++;
                }
            }
        } catch (Exception ignored) {
        }
        return found;
    }

    @Override
    protected Object normalizeValue(java.sql.Connection connection, DBColumn column, Object value) {
        return ShellAccessDataUtil.valueStandardization(value);
    }
}
