package cn.oyzh.easyshell.query.dolt;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dolt.ShellDoltHelper;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.dolt.object.DoltRecord;
import cn.oyzh.easyshell.util.dolt.ShellDoltDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * dolt查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellDoltQueryResult
        extends DBExecuteResult<DoltColumn, DoltRecord> {

    @Override
    public DBColumns<DoltColumn> getColumns() {
        return (DBColumns<DoltColumn>) super.getColumns();
    }

    @Override
    public List<DoltRecord> getRecords() {
        return (List<DoltRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<DoltColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellDoltHelper.parseColumns(resultSet);
    }

    @Override
    protected DoltRecord createRecord(DBColumns<DoltColumn> columns, boolean readonly) {
        return new DoltRecord(columns, readonly);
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
        ShellDoltHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, DoltColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellDoltHelper.getGeometryString(connection, value);
        }
        return ShellDoltDataUtil.valueStandardization(column, value);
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
                DoltColumn column = this.getColumns().column(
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
