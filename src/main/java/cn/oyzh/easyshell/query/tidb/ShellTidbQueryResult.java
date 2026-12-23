package cn.oyzh.easyshell.query.tidb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tidb.ShellTidbHelper;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.tidb.object.TidbRecord;
import cn.oyzh.easyshell.util.tidb.ShellTidbDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * tidb查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellTidbQueryResult
        extends DBExecuteResult<TidbColumn, TidbRecord> {

    @Override
    public DBColumns<TidbColumn> getColumns() {
        return (DBColumns<TidbColumn>) super.getColumns();
    }

    @Override
    public List<TidbRecord> getRecords() {
        return (List<TidbRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<TidbColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellTidbHelper.parseColumns(resultSet);
    }

    @Override
    protected TidbRecord createRecord(DBColumns<TidbColumn> columns, boolean readonly) {
        return new TidbRecord(columns, readonly);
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
        ShellTidbHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, TidbColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellTidbHelper.getGeometryString(connection, value);
        }
        return ShellTidbDataUtil.valueStandardization(column, value);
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
                TidbColumn column = this.getColumns().column(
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
