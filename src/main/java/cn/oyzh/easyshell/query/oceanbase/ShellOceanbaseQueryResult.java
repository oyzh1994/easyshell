package cn.oyzh.easyshell.query.oceanbase;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseHelper;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecord;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * OceanBase查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellOceanbaseQueryResult
        extends DBExecuteResult<OceanbaseColumn, OceanbaseRecord> {

    @Override
    public DBColumns<OceanbaseColumn> getColumns() {
        return (DBColumns<OceanbaseColumn>) super.getColumns();
    }

    @Override
    public List<OceanbaseRecord> getRecords() {
        return (List<OceanbaseRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<OceanbaseColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellOceanbaseHelper.parseColumns(resultSet);
    }

    @Override
    protected OceanbaseRecord createRecord(DBColumns<OceanbaseColumn> columns, boolean readonly) {
        return new OceanbaseRecord(columns, readonly);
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
        ShellOceanbaseHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, OceanbaseColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellOceanbaseHelper.getGeometryString(connection, value);
        }
        return ShellOceanbaseDataUtil.valueStandardization(column, value);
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
                OceanbaseColumn column = this.getColumns().column(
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
