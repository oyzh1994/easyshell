package cn.oyzh.easyshell.query.sqlserver;

import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;

import java.sql.Connection;

/**
 * SqlServer解释结果
 * <p>
 * SQL Server通过{@code SET SHOWPLAN_TEXT ON}输出执行计划，
 * 此处按行映射为字段与记录，保持解释结果界面的表格展示方式。
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellSqlServerExplainResult extends ShellSqlServerQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected Object normalizeValue(Connection connection, SqlServerColumn column,
                                    Object value) throws Exception {
        return this.parseValue(value);
    }
}
