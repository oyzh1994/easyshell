package cn.oyzh.easyshell.oracle.query;

import cn.oyzh.easyshell.oracle.object.OracleColumn;

import java.sql.ResultSet;

/**
 * Oracle执行结果
 *
 * @author oyzh
 * @since 2026-11-18
 */
public class ShellOracleExecuteResult extends ShellOracleQueryResult {

    @Override
    protected Object readValue(ResultSet resultSet, OracleColumn column,
                               int index) throws Exception {
        if (column.isObjectType() || column.isCollectionType()) {
            return resultSet.getObject(index);
        }
        return column.supportJson()
                ? resultSet.getString(index) : resultSet.getObject(index);
    }
}
