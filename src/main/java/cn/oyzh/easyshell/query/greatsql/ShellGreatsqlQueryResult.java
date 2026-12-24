package cn.oyzh.easyshell.query.greatsql;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlHelper;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRecord;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * greatsql查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellGreatsqlQueryResult
        extends DBExecuteResult<GreatsqlColumn, GreatsqlRecord> {

    @Override
    public DBColumns<GreatsqlColumn> getColumns() {
        return (DBColumns<GreatsqlColumn>) super.getColumns();
    }

    @Override
    public List<GreatsqlRecord> getRecords() {
        return (List<GreatsqlRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<GreatsqlColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellGreatsqlHelper.parseColumns(resultSet);
    }

    @Override
    protected GreatsqlRecord createRecord(DBColumns<GreatsqlColumn> columns, boolean readonly) {
        return new GreatsqlRecord(columns, readonly);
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
        ShellGreatsqlHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, GreatsqlColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellGreatsqlHelper.getGeometryString(connection, value);
        }
        return ShellGreatsqlDataUtil.valueStandardization(column, value);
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
                GreatsqlColumn column = this.getColumns().column(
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
