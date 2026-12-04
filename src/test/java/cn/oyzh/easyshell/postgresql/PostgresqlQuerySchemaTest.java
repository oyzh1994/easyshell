package cn.oyzh.easyshell.postgresql;

import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlExecuteResult;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PostgresqlQuerySchemaTest {

    @Test
    public void fillsMissingColumnSchemaFromExecutingSchema() {
        PostgresqlColumn column = new PostgresqlColumn("id");
        DBColumns<PostgresqlColumn> columns = new DBColumns<PostgresqlColumn>();
        columns.add(column);

        ShellPostgresqlExecuteResult result = new ShellPostgresqlExecuteResult();
        result.setColumns(columns);
        result.fillSchema("demo");

        assertEquals("demo", result.schema());
    }

    @Test
    public void keepsSchemaReturnedByMetadata() {
        PostgresqlColumn column = new PostgresqlColumn("id");
        column.setSchema("source_schema");
        DBColumns<PostgresqlColumn> columns = new DBColumns<PostgresqlColumn>();
        columns.add(column);

        ShellPostgresqlExecuteResult result = new ShellPostgresqlExecuteResult();
        result.setColumns(columns);
        result.fillSchema("demo");

        assertEquals("source_schema", result.schema());
    }
}
