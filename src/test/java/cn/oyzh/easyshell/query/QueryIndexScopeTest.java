package cn.oyzh.easyshell.query;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 查询索引作用域测试。
 * <p>
 * 补全索引仅加载当前「库+模式」作用域下的对象，不再加载其他库与模式的数据；
 * 三级结构仅展示模式列表，两层结构仅展示库列表或模式列表，两者不同时展示。
 */
public class QueryIndexScopeTest {

    /**
     * 查询工具类目录
     */
    private static final Path QUERY_DIR = Path.of("src/main/java/cn/oyzh/easyshell/query");

    /**
     * 读取源码
     *
     * @param path 路径
     */
    private String source(String path) throws Exception {
        return Files.readString(Path.of(path), StandardCharsets.UTF_8);
    }

    /**
     * 执行everyDialect索引Supports作用域处理
     *
     * @throws Exception 异常
     */
    @Test
    public void everyDialectIndexSupportsScope() throws Exception {
        String[][] dialects = {
                {"postgresql/ShellPostgresqlQueryUtil.java", "ShellPostgresqlClient"},
                {"sqlserver/ShellSqlServerQueryUtil.java", "ShellSqlServerClient"},
                {"mysql/ShellMysqlQueryUtil.java", "ShellMysqlClient"},
                {"mariadb/ShellMariadbQueryUtil.java", "ShellMariadbClient"},
                {"oracle/ShellOracleQueryUtil.java", "ShellOracleClient"},
                {"dameng/ShellDamengQueryUtil.java", "ShellDamengClient"},
                {"db2/ShellDb2QueryUtil.java", "ShellDb2Client"},
        };
        for (String[] dialect : dialects) {
            String source = this.source(QUERY_DIR.resolve(dialect[0]).toString());
            assertTrue(dialect[0] + " 缺少作用域切换方法", source.contains("public static void useScope(" + dialect[1]));
            assertTrue(dialect[0] + " 缺少作用域加载方法", source.contains("private static void loadScope("));
            assertTrue(dialect[0] + " 缺少作用域索引容器", source.contains("ShellQueryIndex<"));
            // 索引数据不再来自全部模式或全部库
            assertFalse(dialect[0] + " 仍按全部模式加载", source.contains("for (PostgresqlSchema schema : schemas)"));
            assertFalse(dialect[0] + " 仍按全部模式加载", source.contains("for (SqlServerSchema schema : schemas)"));
            assertFalse(dialect[0] + " 仍按全部模式加载", source.contains("for (OracleSchema schema : schemas)"));
            assertFalse(dialect[0] + " 仍按全部模式加载", source.contains("for (DamengSchema schema : schemas)"));
            assertFalse(dialect[0] + " 仍按全部模式加载", source.contains("for (Db2Schema schema : schemas)"));
            assertFalse(dialect[0] + " 仍按全部库加载", source.contains("for (MysqlDatabase database : databases)"));
            assertFalse(dialect[0] + " 仍按全部库加载", source.contains("for (MariadbDatabase database : databases)"));
        }
    }

    /**
     * 执行three级别DialectsUse数据库Schema作用域处理
     *
     * @throws Exception 异常
     */
    @Test
    public void threeLevelDialectsUseDatabaseAndSchemaScope() throws Exception {
        String pg = this.source(QUERY_DIR.resolve("postgresql/ShellPostgresqlQueryUtil.java").toString());
        assertTrue("PostgreSQL索引未按库+模式加载", pg.contains("PostgresqlDataAdapter.scopeDatabase(scope)")
                && pg.contains("PostgresqlDataAdapter.scopeSchema(scope)"));
        String sqlServer = this.source(QUERY_DIR.resolve("sqlserver/ShellSqlServerQueryUtil.java").toString());
        assertTrue("SqlServer索引未按库+模式加载", sqlServer.contains("SqlServerDataAdapter.scopeDatabase(scope)")
                && sqlServer.contains("SqlServerDataAdapter.scopeSchema(scope)"));
    }

    /**
     * 执行promptShowsSchemaOr数据库列表Only处理
     *
     * @throws Exception 异常
     */
    @Test
    public void promptShowsSchemaOrDatabaseListOnly() throws Exception {
        // 三级结构仅展示模式列表
        String pgAnalyzer = this.source(QUERY_DIR.resolve("postgresql/ShellPostgresqlQueryTokenAnalyzer.java").toString());
        assertTrue("PostgreSQL提示应展示模式列表", pgAnalyzer.contains("ShellPostgresqlQueryUtil.getSchemas()"));
        assertFalse("PostgreSQL提示不应展示库列表", pgAnalyzer.contains("getDatabases()"));
        String sqlServerAnalyzer = this.source(QUERY_DIR.resolve("sqlserver/ShellSqlServerQueryTokenAnalyzer.java").toString());
        assertTrue("SqlServer提示应展示模式列表", sqlServerAnalyzer.contains("ShellSqlServerQueryUtil.getSchemas()"));
        assertFalse("SqlServer提示不应展示库列表", sqlServerAnalyzer.contains("getDatabases()"));
        // 两层结构仅展示库列表
        String mysqlAnalyzer = this.source(QUERY_DIR.resolve("mysql/ShellMysqlQueryTokenAnalyzer.java").toString());
        assertTrue("MySQL提示应展示库列表", mysqlAnalyzer.contains("ShellMysqlQueryUtil.getDatabases()"));
        assertFalse("MySQL提示不应展示模式列表", mysqlAnalyzer.contains("getSchemas()"));
    }

    /**
     * 查询PageActivates索引作用域
     *
     * @throws Exception 异常
     */
    @Test
    public void queryPageActivatesIndexScope() throws Exception {
        String controller = this.source("src/main/java/cn/oyzh/easyshell/tabs/db/query/ShellDBQueryMainTabController.java");
        assertTrue("查询页未激活索引作用域", controller.contains("target.activateIndex();"));
        String targets = this.source("src/main/java/cn/oyzh/easyshell/db/query/ShellQueryTargets.java");
        assertTrue("查询目标缺少索引作用域设置", targets.contains(".index(() -> ShellPostgresqlQueryUtil.useScope("));
        assertTrue("查询目标缺少索引作用域设置", targets.contains(".index(() -> ShellSqlServerQueryUtil.useScope("));
    }
}
