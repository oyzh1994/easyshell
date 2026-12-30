package cn.oyzh.easyshell.query.iris;

import java.util.Locale;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.util.iris.ShellIrisDataUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBExecuteResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.util.List;

/**
 * InterSystems IRIS查询结果
 *
 * @author oyzh
 * @since 2026-12-30
 */
public abstract class ShellIrisQueryResult extends DBExecuteResult<IrisColumn, IrisRecord> {

    @Override
    public DBColumns<IrisColumn> getColumns() {
        return (DBColumns<IrisColumn>) super.getColumns();
    }

    @Override
    public List<IrisRecord> getRecords() {
        return (List<IrisRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<IrisColumn> parseColumns(ResultSet resultSet) throws Exception {
        return ShellIrisHelper.parseColumns(resultSet);
    }

    @Override
    protected IrisRecord createRecord(DBColumns<IrisColumn> columns, boolean readonly) {
        return new IrisRecord(columns, readonly);
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema, String tableName) throws Exception {
        ShellIrisHelper.enrichColumnMetadata(connection, schema, tableName, this.getColumns());
    }

    @Override
    protected Object readValue(ResultSet resultSet, IrisColumn column, int index) throws Exception {
        String type = column.getType();
        if (type != null) {
            String t = type.toUpperCase(Locale.ROOT);
            if ("LONGVARBINARY".equals(t) || "VARBINARY".equals(t)) {
                byte[] b = resultSet.getBytes(index);
                return resultSet.wasNull() ? null : b;
            }
            if ("LONGVARCHAR".equals(t)) {
                String s = resultSet.getString(index);
                return resultSet.wasNull() ? null : s;
            }
        }
        return resultSet.getObject(index);
    }

    @Override
    protected Object normalizeValue(Connection connection, IrisColumn column, Object value) {
        return ShellIrisDataUtil.valueStandardization(column, value);
    }

    @Override
    protected String currentSchema(Connection connection) {
        try {
            String s = connection.getSchema();
            if (StringUtil.isNotBlank(s)) {
                return s;
            }
        } catch (Exception ignored) {
            return "SQLUser";
        }
        return "SQLUser";
    }
}
