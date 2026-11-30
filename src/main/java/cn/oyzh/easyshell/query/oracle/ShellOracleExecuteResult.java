package cn.oyzh.easyshell.query.oracle;

import cn.oyzh.easyshell.oracle.column.OracleColumn;

import java.sql.ResultSet;

/**
 * Oracle执行结果
 *
 * @author oyzh
 * @since 2025-11-06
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
