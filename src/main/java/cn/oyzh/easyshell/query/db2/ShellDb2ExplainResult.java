package cn.oyzh.easyshell.query.db2;

import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;

import java.sql.Connection;

/**
 * Db2解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2ExplainResult extends ShellDb2QueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected Object normalizeValue(Connection connection, Db2Column column, Object value) {
        return ShellDb2DataUtil.valueStandardization(connection, value);
    }
}
