package cn.oyzh.easyshell.query.tdsql;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tdsql.ShellTdsqlHelper;
import cn.oyzh.easyshell.tdsql.object.TdsqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.tdsql.object.TdsqlRecord;
import cn.oyzh.easyshell.util.tdsql.ShellTdsqlDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * tdsql查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellTdsqlQueryResult
        extends DBExecuteResult<TdsqlColumn, TdsqlRecord> {

    @Override
    public DBColumns<TdsqlColumn> getColumns() {
        return (DBColumns<TdsqlColumn>) super.getColumns();
    }

    @Override
    public List<TdsqlRecord> getRecords() {
        return (List<TdsqlRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<TdsqlColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellTdsqlHelper.parseColumns(resultSet);
    }

    @Override
    protected TdsqlRecord createRecord(DBColumns<TdsqlColumn> columns, boolean readonly) {
        return new TdsqlRecord(columns, readonly);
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
        ShellTdsqlHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, TdsqlColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellTdsqlHelper.getGeometryString(connection, value);
        }
        return ShellTdsqlDataUtil.valueStandardization(column, value);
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
                TdsqlColumn column = this.getColumns().column(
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
