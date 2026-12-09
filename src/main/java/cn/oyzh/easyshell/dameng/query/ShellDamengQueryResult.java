package cn.oyzh.easyshell.dameng.query;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.ShellDamengHelper;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.dameng.object.DamengRecord;
import cn.oyzh.easyshell.dameng.util.ShellDamengDataUtil;
import cn.oyzh.fx.db.query.DBExecuteResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * 达梦查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellDamengQueryResult
        extends DBExecuteResult<DamengColumn, DamengRecord> {

    @Override
    public DBColumns<DamengColumn> getColumns() {
        return (DBColumns<DamengColumn>) super.getColumns();
    }

    @Override
    public List<DamengRecord> getRecords() {
        return (List<DamengRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<DamengColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellDamengHelper.parseColumns(resultSet);
    }

    @Override
    protected DamengRecord createRecord(DBColumns<DamengColumn> columns, boolean readonly) {
        return new DamengRecord(columns, readonly);
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema,
                                        String tableName) throws Exception {
        ShellDamengHelper.enrichColumnMetadata(
                connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object normalizeValue(Connection connection, DamengColumn column,
                                    Object value) {
        return ShellDamengDataUtil.valueStandardization(column, value);
    }

    @Override
    protected String currentSchema(Connection connection) {
        String current = super.currentSchema(connection);
        if (StringUtil.isNotBlank(current)) {
            return current;
        }
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT SF_GET_SCHEMA_NAME_BY_ID(CURRENT_SCHID)")) {
            return resultSet.next() ? resultSet.getString(1) : null;
        } catch (SQLException ignored) {
            return null;
        }
    }
}
