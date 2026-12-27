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
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class SqlServerDataScopeTest {

    /**
     * 执行作用域名称Combines数据库Schema处理
     */
    @Test
    public void scopeNameCombinesDatabaseAndSchema() {
        assertEquals("easyshell.dbo", SqlServerDataAdapter.scopeName("easyshell", "dbo"));
    }

    /**
     * 将作用域名称FallsBack转换为SchemaWithout数据库
     */
    @Test
    public void scopeNameFallsBackToSchemaWithoutDatabase() {
        assertEquals("dbo", SqlServerDataAdapter.scopeName(null, "dbo"));
        assertEquals("dbo", SqlServerDataAdapter.scopeName("", "dbo"));
    }

    /**
     * 执行作用域数据库Extracts数据库处理
     */
    @Test
    public void scopeDatabaseExtractsDatabase() {
        assertEquals("easyshell", SqlServerDataAdapter.scopeDatabase("easyshell.dbo"));
    }

    /**
     * 执行作用域数据库ReturnsNullWithout数据库Part处理
     */
    @Test
    public void scopeDatabaseReturnsNullWithoutDatabasePart() {
        assertNull(SqlServerDataAdapter.scopeDatabase("dbo"));
        assertNull(SqlServerDataAdapter.scopeDatabase(null));
    }

    /**
     * 执行作用域SchemaExtractsSchema处理
     */
    @Test
    public void scopeSchemaExtractsSchema() {
        assertEquals("dbo", SqlServerDataAdapter.scopeSchema("easyshell.dbo"));
    }

    /**
     * 执行作用域SchemaKeepsPlainSchema处理
     */
    @Test
    public void scopeSchemaKeepsPlainSchema() {
        assertEquals("dbo", SqlServerDataAdapter.scopeSchema("dbo"));
        assertNull(SqlServerDataAdapter.scopeSchema(null));
    }

    /**
     * 执行作用域RoundTripIsStable处理
     */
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
