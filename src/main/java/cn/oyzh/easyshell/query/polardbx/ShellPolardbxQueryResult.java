package cn.oyzh.easyshell.query.polardbx;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.polardbx.ShellPolardbxHelper;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecord;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * PolarDB-X查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellPolardbxQueryResult
        extends DBExecuteResult<PolardbxColumn, PolardbxRecord> {

    @Override
    public DBColumns<PolardbxColumn> getColumns() {
        return (DBColumns<PolardbxColumn>) super.getColumns();
    }

    @Override
    public List<PolardbxRecord> getRecords() {
        return (List<PolardbxRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<PolardbxColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellPolardbxHelper.parseColumns(resultSet);
    }

    @Override
    protected PolardbxRecord createRecord(DBColumns<PolardbxColumn> columns, boolean readonly) {
        return new PolardbxRecord(columns, readonly);
    }

    @Override
    protected DBQuerySource readSource(ResultSetMetaData metaData) throws Exception {
        if (metaData.getColumnCount() == 0) {
            return new DBQuerySource(null, null);
        }
        return new DBQuerySource(metaData.getCatalogName(1), metaData.getTableName(1));
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema,
                                        String tableName) throws Exception {
        ShellPolardbxHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, PolardbxColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellPolardbxHelper.getGeometryString(connection, value);
        }
        return ShellPolardbxDataUtil.valueStandardization(column, value);
    }

    @Override
    protected String currentSchema(Connection connection) {
        try {
            return connection == null ? null : connection.getCatalog();
        } catch (Exception ignored) {
            return null;
        }
    }

    @Override
    protected boolean initPrimaryKeys(Connection connection, String schema,
                                      String tableName) throws Exception {
        if (connection == null || StringUtil.isBlank(schema)
                || StringUtil.isBlank(tableName)) {
            return false;
        }
        boolean found = false;
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet keys = metaData.getPrimaryKeys(schema, null, tableName)) {
            while (keys.next()) {
                PolardbxColumn column = this.getColumns().column(
                        keys.getString("COLUMN_NAME"));
                if (column != null) {
                    found = true;
                    column.setPrimaryKey(true);
                }
            }
        }
        return found;
    }
}
