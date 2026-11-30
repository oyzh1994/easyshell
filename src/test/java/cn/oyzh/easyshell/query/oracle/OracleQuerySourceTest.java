package cn.oyzh.easyshell.query.oracle;

import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.oracle.column.OracleColumns;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class OracleQuerySourceTest {

    @Test
    public void resolvesAndFillsQualifiedQuerySource() {
        ShellOracleExecuteResult result = resultWithColumns();

        ShellOracleExecuteResult.SourceName source = result.resolveSourceName(
                "SELECT * FROM \"DEMO\".\"USERS\"", null);
        result.fillColumnSource(source.schema(), source.name());

        assertEquals("DEMO", result.schema());
        assertEquals("USERS", result.tableName());
    }

    @Test
    public void usesCurrentSchemaForUnqualifiedSource() {
        ShellOracleExecuteResult result = resultWithColumns();

        ShellOracleExecuteResult.SourceName source = result.resolveSourceName(
                "SELECT * FROM USERS", "DEMO");
        result.fillColumnSource(source.schema(), source.name());

        assertEquals("DEMO", result.schema());
        assertEquals("USERS", result.tableName());
    }

    private ShellOracleExecuteResult resultWithColumns() {
        OracleColumns columns = new OracleColumns();
        columns.add(new OracleColumn("ID"));
        columns.add(new OracleColumn("EMAIL"));

        ShellOracleExecuteResult result = new ShellOracleExecuteResult();
        result.setColumns(columns);
        return result;
    }
}
