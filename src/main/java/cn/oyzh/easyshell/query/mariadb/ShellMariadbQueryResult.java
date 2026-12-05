package cn.oyzh.easyshell.query.mariadb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbHelper;
import cn.oyzh.easyshell.mariadb.column.MariadbColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.mariadb.record.MariadbRecord;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * MariaDB查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellMariadbQueryResult
        extends DBExecuteResult<MariadbColumn, MariadbRecord> {

    @Override
    public DBColumns<MariadbColumn> getColumns() {
        return (DBColumns<MariadbColumn>) super.getColumns();
    }

    @Override
    public List<MariadbRecord> getRecords() {
        return (List<MariadbRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<MariadbColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellMariadbHelper.parseColumns(resultSet);
    }

    @Override
    protected MariadbRecord createRecord(DBColumns<MariadbColumn> columns, boolean readonly) {
        return new MariadbRecord(columns, readonly);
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
        ShellMariadbHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, MariadbColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellMariadbHelper.getGeometryString(connection, value);
        }
        return ShellMariadbDataUtil.valueStandardization(column, value);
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
                MariadbColumn column = this.getColumns().column(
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
