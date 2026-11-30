package cn.oyzh.easyshell.query.db2;

import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * Db2解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2ExplainResult extends ShellDb2QueryResult {

    @Override
    public void parseResult(ResultSet resultSet, Connection connection, boolean readonly) throws SQLException {
        this.columns = ShellDb2Helper.parseColumns(resultSet);
        this.records = new ArrayList<>();
        while (resultSet.next()) {
            int colIndex = 1;
            Db2Record record = new Db2Record(this.columns, readonly);
            for (Db2Column dbColumn : this.columns) {
                Object data = ShellDb2DataUtil.materialize(resultSet, dbColumn);
                data = ShellDb2DataUtil.valueStandardization(connection, data);
                colIndex++;
                record.putValue(dbColumn, data);
            }
            this.records.add(record);
        }
    }

}
