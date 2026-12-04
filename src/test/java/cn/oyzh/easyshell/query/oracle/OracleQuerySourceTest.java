package cn.oyzh.easyshell.query.oracle;

import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBQuerySource;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class OracleQuerySourceTest {

    @Test
    public void resolvesAndFillsQualifiedQuerySource() {
        ShellOracleExecuteResult result = resultWithColumns();

        DBQuerySource source = result.resolveSourceName(
                "SELECT * FROM \"DEMO\".\"USERS\"", null);
        result.fillColumnSource(source.schema(), source.name());

        assertEquals("DEMO", result.schema());
        assertEquals("USERS", result.tableName());
    }

    @Test
    public void usesCurrentSchemaForUnqualifiedSource() {
        ShellOracleExecuteResult result = resultWithColumns();

        DBQuerySource source = result.resolveSourceName(
                "SELECT * FROM USERS", "DEMO");
        result.fillColumnSource(source.schema(), source.name());

        assertEquals("DEMO", result.schema());
        assertEquals("USERS", result.tableName());
    }

    private ShellOracleExecuteResult resultWithColumns() {
        DBColumns<OracleColumn> columns = new DBColumns<>();
        columns.add(new OracleColumn("ID"));
        columns.add(new OracleColumn("EMAIL"));

        ShellOracleExecuteResult result = new ShellOracleExecuteResult();
        result.setColumns(columns);
        return result;
    }
}
