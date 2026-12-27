package cn.oyzh.easyshell.postgresql;

import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlExecuteResult;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * PostgresqlQuerySchemaTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-12
 */
public class PostgresqlQuerySchemaTest {

    /**
     * 执行fillsMissing列SchemaFromExecutingSchema处理
     */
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

    /**
     * 执行keepsSchemaReturnedByMetadata处理
     */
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
