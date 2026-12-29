package cn.oyzh.easyshell.query.firebird;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdHelper;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

/**
 * 达梦查询结果
 *
 * @author oyzh
 * @since 2026-12-29
 */
public abstract class ShellFirebirdQueryResult
        extends DBExecuteResult<FirebirdColumn, FirebirdRecord> {

    @Override
    public DBColumns<FirebirdColumn> getColumns() {
        return (DBColumns<FirebirdColumn>) super.getColumns();
    }

    @Override
    public List<FirebirdRecord> getRecords() {
        return (List<FirebirdRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<FirebirdColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellFirebirdHelper.parseColumns(resultSet);
    }

    @Override
    protected FirebirdRecord createRecord(DBColumns<FirebirdColumn> columns, boolean readonly) {
        return new FirebirdRecord(columns, readonly);
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema,
                                        String tableName) throws Exception {
        ShellFirebirdHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, FirebirdColumn column,
                                    Object value) {
        return ShellFirebirdDataUtil.valueStandardization(column, value);
    }

    @Override
    protected String currentSchema(Connection connection) {
        try {
            String current = super.currentSchema(connection);
            if (StringUtil.isNotBlank(current)) {
                return current;
            }
        } catch (Exception ignored) {
        }
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT CURRENT_USER FROM RDB$DATABASE")) {
            return resultSet.next() ? resultSet.getString(1) : null;
        } catch (Exception ignored) {
            return null;
        }
    }
}
