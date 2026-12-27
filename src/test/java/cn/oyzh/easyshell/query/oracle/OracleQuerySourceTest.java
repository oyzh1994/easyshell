package cn.oyzh.easyshell.query.oracle;

import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBQuerySource;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * OracleQuerySourceTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-22
 */
public class OracleQuerySourceTest {

    /**
     * 执行resolvesFillsQualified查询来源处理
     */
    @Test
    public void resolvesAndFillsQualifiedQuerySource() {
        ShellOracleExecuteResult result = resultWithColumns();

        DBQuerySource source = result.resolveSourceName(
                "SELECT * FROM \"DEMO\".\"USERS\"", null);
        result.fillColumnSource(source.schema(), source.name());

        assertEquals("DEMO", result.schema());
        assertEquals("USERS", result.tableName());
    }

    /**
     * 执行uses当前SchemaForUnqualified来源处理
     */
    @Test
    public void usesCurrentSchemaForUnqualifiedSource() {
        ShellOracleExecuteResult result = resultWithColumns();

        DBQuerySource source = result.resolveSourceName(
                "SELECT * FROM USERS", "DEMO");
        result.fillColumnSource(source.schema(), source.name());

        assertEquals("DEMO", result.schema());
        assertEquals("USERS", result.tableName());
    }

    /**
     * 获取结果Columns
     *
     * @return 处理结果
     */
    private ShellOracleExecuteResult resultWithColumns() {
        DBColumns<OracleColumn> columns = new DBColumns<>();
        columns.add(new OracleColumn("ID"));
        columns.add(new OracleColumn("EMAIL"));

        ShellOracleExecuteResult result = new ShellOracleExecuteResult();
        result.setColumns(columns);
        return result;
    }
}
