package cn.oyzh.easyshell.query.polardb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.polardb.ShellPolardbHelper;
import cn.oyzh.easyshell.polardb.object.PolardbColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.polardb.object.PolardbRecord;
import cn.oyzh.easyshell.util.polardb.ShellPolardbDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * PolarDB查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellPolardbQueryResult
        extends DBExecuteResult<PolardbColumn, PolardbRecord> {

    @Override
    public DBColumns<PolardbColumn> getColumns() {
        return (DBColumns<PolardbColumn>) super.getColumns();
    }

    @Override
    public List<PolardbRecord> getRecords() {
        return (List<PolardbRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<PolardbColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellPolardbHelper.parseColumns(resultSet);
    }

    @Override
    protected PolardbRecord createRecord(DBColumns<PolardbColumn> columns, boolean readonly) {
        return new PolardbRecord(columns, readonly);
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
        ShellPolardbHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, PolardbColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellPolardbHelper.getGeometryString(connection, value);
        }
        return ShellPolardbDataUtil.valueStandardization(column, value);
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
                PolardbColumn column = this.getColumns().column(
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
