package cn.oyzh.easyshell.db.data;

import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * SqlServer数据工作流作用域解析测试。
 * <p>
 * SQL Server 一个连接只对应一个库，数据工作流用「库.模式」字符串同时表达库与模式，
 * 组合与拆分必须严格互逆，否则会落到连接默认库。
 */
public class SqlServerDataScopeTest {

    @Test
    public void scopeNameCombinesDatabaseAndSchema() {
        assertEquals("easyshell.dbo", SqlServerDataAdapter.scopeName("easyshell", "dbo"));
    }

    @Test
    public void scopeNameFallsBackToSchemaWithoutDatabase() {
        assertEquals("dbo", SqlServerDataAdapter.scopeName(null, "dbo"));
        assertEquals("dbo", SqlServerDataAdapter.scopeName("", "dbo"));
    }

    @Test
    public void scopeDatabaseExtractsDatabase() {
        assertEquals("easyshell", SqlServerDataAdapter.scopeDatabase("easyshell.dbo"));
    }

    @Test
    public void scopeDatabaseReturnsNullWithoutDatabasePart() {
        assertNull(SqlServerDataAdapter.scopeDatabase("dbo"));
        assertNull(SqlServerDataAdapter.scopeDatabase(null));
    }

    @Test
    public void scopeSchemaExtractsSchema() {
        assertEquals("dbo", SqlServerDataAdapter.scopeSchema("easyshell.dbo"));
    }

    @Test
    public void scopeSchemaKeepsPlainSchema() {
        assertEquals("dbo", SqlServerDataAdapter.scopeSchema("dbo"));
        assertNull(SqlServerDataAdapter.scopeSchema(null));
    }

    @Test
    public void scopeRoundTripIsStable() {
        String scope = SqlServerDataAdapter.scopeName("easyshell", "sales");
        assertEquals("easyshell", SqlServerDataAdapter.scopeDatabase(scope));
        assertEquals("sales", SqlServerDataAdapter.scopeSchema(scope));
        assertEquals(scope, SqlServerDataAdapter.scopeName(
                SqlServerDataAdapter.scopeDatabase(scope),
                SqlServerDataAdapter.scopeSchema(scope)));
    }
}
