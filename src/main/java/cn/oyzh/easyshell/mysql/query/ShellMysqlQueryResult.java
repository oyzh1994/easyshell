package cn.oyzh.easyshell.mysql.query;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mysql.ShellMysqlHelper;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.mysql.object.MysqlRecord;
import cn.oyzh.easyshell.mysql.util.ShellMysqlDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.List;

/**
 * mysql查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellMysqlQueryResult
        extends DBExecuteResult<MysqlColumn, MysqlRecord> {

    @Override
    public DBColumns<MysqlColumn> getColumns() {
        return (DBColumns<MysqlColumn>) super.getColumns();
    }

    @Override
    public List<MysqlRecord> getRecords() {
        return (List<MysqlRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<MysqlColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellMysqlHelper.parseColumns(resultSet);
    }

    @Override
    protected MysqlRecord createRecord(DBColumns<MysqlColumn> columns, boolean readonly) {
        return new MysqlRecord(columns, readonly);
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
        ShellMysqlHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, MysqlColumn column,
                                    Object value) throws Exception {
        if (column.supportGeometry()) {
            value = ShellMysqlHelper.getGeometryString(connection, value);
        }
        return ShellMysqlDataUtil.valueStandardization(column, value);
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
                MysqlColumn column = this.getColumns().column(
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
