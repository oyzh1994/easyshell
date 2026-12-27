package cn.oyzh.easyshell.oracle;

import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.query.oracle.ShellOracleExecuteResult;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * OracleQuerySchemaTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-19
 */
public class OracleQuerySchemaTest {

    /**
     * 执行fillsMissing列SchemaFromExecutingSchema处理
     */
    @Test
    public void fillsMissingColumnSchemaFromExecutingSchema() {
        OracleColumn column = new OracleColumn("id");
        DBColumns<OracleColumn> columns = new DBColumns<OracleColumn>();
        columns.add(column);

        ShellOracleExecuteResult result = new ShellOracleExecuteResult();
        result.setColumns(columns);
        result.fillSchema("DEMO");

        assertEquals("DEMO", result.schema());
    }

    /**
     * 执行keepsSchemaReturnedByMetadata处理
     */
    @Test
    public void keepsSchemaReturnedByMetadata() {
        OracleColumn column = new OracleColumn("id");
        column.setSchema("SOURCE_SCHEMA");
        DBColumns<OracleColumn> columns = new DBColumns<OracleColumn>();
        columns.add(column);

        ShellOracleExecuteResult result = new ShellOracleExecuteResult();
        result.setColumns(columns);
        result.fillSchema("DEMO");

        assertEquals("SOURCE_SCHEMA", result.schema());
    }
}
