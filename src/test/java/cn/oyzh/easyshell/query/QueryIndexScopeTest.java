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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 查询索引作用域测试。
 * <p>
 * 补全索引仅加载当前「库+模式」作用域下的对象，不再加载其他库与模式的数据；
 * 三级结构仅展示模式列表，两层结构仅展示库列表或模式列表，两者不同时展示。
 *
 * @author oyzh
 * @since 2026-12-03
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
     * 统计片段出现次数
     *
     * @param text  源文本
     * @param token 片段
     * @return 出现次数
     */
    private int count(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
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
        assertTrue("PostgreSQL提示应展示模式列表",
                pgAnalyzer.contains("ShellPostgresqlQueryUtil.getSchemas(this.connectId())"));
        assertFalse("PostgreSQL提示不应展示库列表", pgAnalyzer.contains("getDatabases("));
        String sqlServerAnalyzer = this.source(QUERY_DIR.resolve("sqlserver/ShellSqlServerQueryTokenAnalyzer.java").toString());
        assertTrue("SqlServer提示应展示模式列表",
                sqlServerAnalyzer.contains("ShellSqlServerQueryUtil.getSchemas(this.connectId())"));
        assertFalse("SqlServer提示不应展示库列表", sqlServerAnalyzer.contains("getDatabases("));
        // 两层结构仅展示库列表
        String mysqlAnalyzer = this.source(QUERY_DIR.resolve("mysql/ShellMysqlQueryTokenAnalyzer.java").toString());
        assertTrue("MySQL提示应展示库列表",
                mysqlAnalyzer.contains("ShellMysqlQueryUtil.getDatabases(this.connectId())"));
        assertFalse("MySQL提示不应展示模式列表", mysqlAnalyzer.contains("getSchemas("));
    }

    /**
     * 查询页延迟激活索引，且编辑器的补全作用域与索引加载作用域一致
     *
     * @throws Exception 异常
     */
    @Test
    public void queryPageActivatesIndexScope() throws Exception {
        String controller = this.source("src/main/java/cn/oyzh/easyshell/tabs/db/query/ShellDBQueryMainTabController.java")
                .replaceAll("(?m)^\\s*//.*$", "");
        assertFalse("查询页不得预加载索引", controller.contains("target.activateIndex();"));
        String editor = this.source("src/main/java/cn/oyzh/easyshell/query/ShellQueryEditor.java");
        assertTrue("编辑器未在补全时激活索引", editor.contains("this.target.activateIndex();"));
        String targets = this.source("src/main/java/cn/oyzh/easyshell/db/query/ShellQueryTargets.java");
        assertTrue("查询目标缺少索引作用域设置", targets.contains(".index(() -> ShellPostgresqlQueryUtil.useScope("));
        assertTrue("查询目标缺少索引作用域设置", targets.contains(".index(() -> ShellSqlServerQueryUtil.useScope("));
        // 旧断言由 e60599dc9 的 bindCompletion 取代，原文注释保留待清理
        // assertTrue("编辑器补全作用域未使用补全索引作用域", targets.contains("editor.setScopeName(this.indexScope);"));
        assertTrue("编辑器补全作用域未使用补全索引作用域",
                targets.contains("editor.bindCompletion(this);")
                        && editor.contains("this.scopeName = target.indexScope();"));
        assertTrue("PostgreSQL 补全作用域与索引作用域不一致",
                targets.contains(".indexScope(PostgresqlDataAdapter.scopeName(item.dbName(), item.schema()))"));
        assertTrue("SqlServer 补全作用域与索引作用域不一致",
                targets.contains(".indexScope(SqlServerDataAdapter.scopeName(item.dbName(), item.schema()))"));
        assertTrue("H2 查询目标缺少索引激活", targets.contains(".index(() -> ShellH2QueryUtil.activateIndex(root.client()))"));
        assertTrue("SQLite 查询目标缺少索引激活", targets.contains(".index(() -> ShellSqliteQueryUtil.activateIndex(item.client()))"));
        assertEquals("全部方言查询目标都应等待索引就绪", 17, this.count(targets, ".indexReady(indexReady("));
    }

    /**
     * 所有方言的作用域加载必须用 CAS 占用防重入，且在 finally 释放。
     * <p>
     * 查询编辑器每次按键释放都触发补全激活，而索引加载是异步的：
     * 加载窗口期内 isLoaded 恒为 false，若仍用 {@code if (isLoaded()) return;}
     * 判重，每次按键都会再启动一个 loadScope 线程，每线程执行多类元数据查询，
     * 快速输入即可堆积几十个线程打满连接池并卡死输入。
     */
    @Test
    public void everyDialectUseScopeGuardsInFlightLoad() throws Exception {
        String[][] dialects = {
                {"postgresql/ShellPostgresqlQueryUtil.java", "tryBeginLoad()", "index.endLoad()"},
                {"sqlserver/ShellSqlServerQueryUtil.java", "tryBeginLoad()", "index.endLoad()"},
                {"mysql/ShellMysqlQueryUtil.java", "tryBeginLoad()", "scopeIndex.endLoad()"},
                {"mariadb/ShellMariadbQueryUtil.java", "tryBeginLoad()", "scopeIndex.endLoad()"},
                {"oracle/ShellOracleQueryUtil.java", "tryBeginLoad()", "scopeIndex.endLoad()"},
                {"dameng/ShellDamengQueryUtil.java", "tryBeginLoad()", "scopeIndex.endLoad()"},
                {"db2/ShellDb2QueryUtil.java", "tryBeginLoad()", "scopeIndex.endLoad()"},
        };
        for (String[] dialect : dialects) {
            String source = this.source(QUERY_DIR.resolve(dialect[0]).toString());
            String useScope = source.substring(source.indexOf("public static void useScope("),
                    source.indexOf("刷新查询索引", source.indexOf("public static void useScope(")));
            assertTrue(dialect[0] + " useScope 未用 CAS 占用加载任务", useScope.contains(dialect[1]));
            assertTrue(dialect[0] + " useScope 未在 finally 释放加载任务", useScope.contains("finally"));
            assertTrue(dialect[0] + " useScope 未释放加载标志", useScope.contains(dialect[2]));
        }
    }

    /**
     * 库/模式列表加载同样用 CAS 防重入（Oracle/Dameng/DB2/H2/SQLite 的激活路径）。
     */
    @Test
    public void databasesLoadGuardedAgainstRepeatedKeystrokes() throws Exception {
        String[][] dialects = {
                {"oracle/ShellOracleQueryUtil.java", "index.tryBeginDatabasesLoad()"},
                {"dameng/ShellDamengQueryUtil.java", "index.tryBeginDatabasesLoad()"},
                {"db2/ShellDb2QueryUtil.java", "index.tryBeginDatabasesLoad()"},
                {"h2/ShellH2QueryUtil.java", "index.tryBeginDatabasesLoad()"},
                {"sqlite/ShellSqliteQueryUtil.java", "index.tryBeginDatabasesLoad()"},
        };
        for (String[] dialect : dialects) {
            String source = this.source(QUERY_DIR.resolve(dialect[0]).toString());
            assertTrue(dialect[0] + " 库/模式列表加载未做 CAS 防重入", source.contains(dialect[1]));
        }
        // MySQL/MariaDB 库列表随作用域加载，由作用域 CAS 一并保护
        for (String file : new String[]{"mysql/ShellMysqlQueryUtil.java", "mariadb/ShellMariadbQueryUtil.java"}) {
            String source = this.source(QUERY_DIR.resolve(file).toString());
            assertTrue(file + " 库列表应随作用域加载", source.contains("index.isDatabasesLoaded() ? null : client.selectDatabases()"));
        }
    }

    /**
     * 索引容器本身提供 CAS 占用/释放原语（防重入的落点）
     */
    @Test
    public void indexExposesCasLoadPrimitives() throws Exception {
        String source = this.source("src/main/java/cn/oyzh/easyshell/db/query/ShellQueryIndex.java");
        assertTrue("索引缺少作用域加载 CAS 占用", source.contains("public boolean tryBeginLoad()"));
        assertTrue("索引缺少作用域加载释放", source.contains("public void endLoad()"));
        assertTrue("索引缺少库列表加载 CAS 占用", source.contains("public boolean tryBeginDatabasesLoad()"));
        assertTrue("索引缺少库列表加载释放", source.contains("public void endDatabasesLoad()"));
        assertTrue("索引缺少加载中判断（防回归用计数）", source.contains("public long loadCount()"));
    }
}
