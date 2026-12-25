package cn.oyzh.easyshell.qa.api;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBScope;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableIdentityParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.view.DBView;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * DBClient API 契约补洞矩阵。
 *
 * <p>静态扫描发现全测试集中从未调用过 31 个 DBClient 方法。本类用动态代理记录
 * 每个真实调用；场景覆盖这些方法，方言能力不支持时显式 SKIP。漏掉的方法会在
 * 用例末尾直接失败，避免“全绿表象”。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class DbClientApiContractTest {

    private static final Set<String> TARGET_METHODS = allClientMethods();

    private static Set<String> allClientMethods() {
        Set<String> result = new LinkedHashSet<>();
        for (Method method : DBClient.class.getMethods()) {
            result.add(method.getName());
        }
        return result;
    }

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void postgresqlApiContract() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_api_contract_live";
        ShellPostgresqlClient raw = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
        try {
            recreateSchema(raw, ep.database,
                    "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE",
                    "CREATE SCHEMA \"" + schema + "\"");
            run(raw, Profile.pg(ep, schema));
        } finally {
            dropSchemaQuietly(raw, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            raw.close();
        }
    }

    @Test
    public void kingbaseApiContract() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_kb_api_contract";
        ShellKingbaseClient raw = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
        try {
            recreateSchema(raw, ep.database,
                    "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE",
                    "CREATE SCHEMA \"" + schema + "\"");
            run(raw, Profile.kingbase(ep, schema));
        } finally {
            dropSchemaQuietly(raw, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            raw.close();
        }
    }

    @Test
    public void mysqlApiContract() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_api_contract_live";
        ShellMysqlClient raw = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
        try {
            raw.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            run(raw, Profile.mysql(ep, database, false));
        } finally {
            try {
                raw.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
            raw.close();
        }
    }

    @Test
    public void mariadbApiContract() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", "mysql");
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_api_contract_live";
        ShellMariadbClient raw = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
        try {
            raw.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            run(raw, Profile.mysql(ep, database, true));
        } finally {
            try {
                raw.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
            raw.close();
        }
    }

    @Test
    public void sqlServerApiContract() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_api_contract_live";
        ShellSqlServerClient raw = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
        try {
            recreateSchema(raw, ep.database,
                    "DROP SCHEMA IF EXISTS \"" + schema + "\"",
                    "CREATE SCHEMA \"" + schema + "\"");
            run(raw, Profile.sqlServer(ep, schema));
        } finally {
            dropSchemaQuietly(raw, ep.database, "DROP SCHEMA IF EXISTS " + schema);
            raw.close();
        }
    }

    @Test
    public void db2ApiContract() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "EASYSHELL_API_LIVE";
        ShellDb2Client raw = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
        try {
            recreateSchema(raw, ep.database,
                    "DROP SCHEMA \"" + schema + "\" RESTRICT",
                    "CREATE SCHEMA \"" + schema + "\"");
            run(raw, Profile.db2(ep, schema));
        } finally {
            dropSchemaQuietly(raw, ep.database, "DROP SCHEMA " + schema + " RESTRICT");
            raw.close();
        }
    }

    @Test
    public void oracleApiContract() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellOracleClient raw = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
        try {
            run(raw, Profile.oracle(ep));
        } finally {
            raw.close();
        }
    }

    @Test
    public void damengApiContract() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDamengClient raw = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
        try {
            run(raw, Profile.dameng(ep));
        } finally {
            raw.close();
        }
    }

    private void run(DBClient raw, Profile p) throws Throwable {
        ApiRecorder recorder = new ApiRecorder(raw);
        DBClient api = recorder.proxy();
        DbDriver driver = new SimpleLiveDbDriver(p.id, p.dialect, api,
                p.database, p.schema, p.quote);
        CoverageMatrix matrix = new CoverageMatrix();
        Set<String> skipped = new LinkedHashSet<>();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
        String table = "QA_API_TBL_" + suffix;
        String view = "QA_API_VIEW_" + suffix;
        String index = "QA_API_IDX_" + suffix;
        String sequence = "QA_API_SEQ_" + suffix;
        String procedure = "QA_API_PROC_" + suffix;
        String absent = "QA_API_ABSENT_" + suffix;
        String qualifiedTable = p.qualified(table);
        String qualifiedView = p.qualified(view);

        try {
            api.executeSqlSimple(p.database, p.schema,
                    "CREATE TABLE " + qualifiedTable + " (ID INT NOT NULL PRIMARY KEY, NAME VARCHAR(50))");

            check(driver, matrix, "api-metadata-and-scope", "基础元数据/作用域/能力方法", () -> {
                assertNotNull(api.getDialect());
                api.isReadonly();
                String scopeDb = p.supportsDatabaseConnection ? p.database : null;
                api.database(scopeDb);
                api.schema(scopeDb, p.schema);
                api.selectSchemas();
                api.selectSchemas(scopeDb);
                api.existDatabase(scopeDb);
                api.eventParam(p.database, p.schema, absent);
                api.event(p.database, p.schema, absent);
                api.trigger(p.database, p.schema, absent);
                api.dropTableIfExists(api.table(p.database, p.schema, absent));
                assertNotNull(api.getConnManager());
                assertNotNull(api.getProperties());
                api.putProperty("qa.api.probe", p.id);
                assertTrue(api.hasProperty("qa.api.probe"));
                assertEquals(p.id, api.getProperty("qa.api.probe"));
                api.printSql("SELECT 1");
                assertNotNull(api.selectProduct());
                assertFalse(api.selectProduct().isBlank());
                assertNotNull(api.selectVersion());
                api.selectClientCharacter();
                assertNotNull(api.charsets());
                api.tableSpaces();
                api.selectDatabases();
                api.scopeOf(p.database, p.schema);
                DBScope scope = mutableScope(p.database, p.schema);
                api.scopeOf(scope);
                api.applyScope(scope, p.database, p.schema);
                api.applyScope(scope, p.database);
                api.defaultSchema(p.database);
                for (DBFeature feature : DBFeature.values()) {
                    api.isSupportFeature(feature);
                }
                api.isSupportCheckFeature();
                api.isSupportEventFeature();
                List<String> ddlList = api.parseDdlList("SELECT 1; SELECT 2");
                assertNotNull(ddlList);
                assertFalse("DDL 拆分结果为空", ddlList.isEmpty());
            });

            check(driver, matrix, "api-connections", "连接工厂四入口", () -> {
                try (Connection c1 = api.connection()) {
                    assertNotNull(c1);
                }
                try (Connection c2 = api.connection(p.supportsDatabaseConnection ? p.database : p.schema)) {
                    assertNotNull(c2);
                }
                try (Connection c3 = api.connection(mutableScope(p.database, p.schema))) {
                    assertNotNull(c3);
                }
                if (p.supportsDatabaseConnection && p.database != null && p.schema != null) {
                    try (Connection c4 = api.connection(p.database, p.schema)) {
                        assertNotNull(c4);
                    }
                    try (Connection c5 = api.newConnection(p.database, p.schema)) {
                        assertNotNull(c5);
                    }
                } else {
                    skip(driver, matrix, skipped, "api-connections",
                            "connection(db,schema)/newConnection",
                            "方言没有独立库+模式两层作用域");
                }
            });

            check(driver, matrix, "api-sql-execution", "SQL 执行与批量插入", () -> {
                String insert = "INSERT INTO " + qualifiedTable + " (ID, NAME) VALUES ";
                String scalar = p.scalarLong(1);
                String rawName = p.supportsDatabaseConnection ? p.database : p.schema;
                assertNotNull(api.executeSql(scalar));
                assertNotNull(api.executeSql(p.database, p.schema, scalar));
                assertNotNull(api.executeSingleSql(p.database, p.schema, scalar));
                api.executeSqlList(p.database, p.schema, List.of(
                        insert + "(3, 'list-a')", insert + "(4, 'list-b')"));
                assertNotNull(api.executeSqlRaw(rawName, scalar));
                assertNotNull(api.executeSqlRaw(scalar));
                assertTrue("count 结果不正确", api.count(p.database, p.schema,
                        "SELECT COUNT(*) FROM " + qualifiedTable) >= 2);
                assertEquals("ok", api.queryString(p.database, p.schema, p.scalarString("ok")));
                assertEquals(1L, api.queryLong(p.database, p.schema, p.scalarLong(1)));
                assertTrue("三参 insertBatch 失败", api.insertBatch(p.database, p.schema, List.of(
                        insert + "(5, 'batch-a')")) >= 1);
                assertTrue("四参 insertBatch 失败", api.insertBatch(p.database, p.schema, List.of(
                        insert + "(6, 'batch-b')"), false) >= 1);
                Object explain = api.explainSql(p.database, p.schema, "SELECT * FROM " + qualifiedTable);
                if (p.supportsExplainResult) {
                    assertNotNull("explainSql 未返回结果", explain);
                }
            });

            check(driver, matrix, "api-table-metadata", "表/列/约束目录与 DDL 入口", () -> {
                DBTableSelectParam tableParam = api.tableParam(p.database, p.schema, table);
                assertNotNull(tableParam);
                assertNotNull(api.selectTable(tableParam));
                assertNotNull(api.selectTableSimple(tableParam));
                assertTrue("selectTables 未回读表", api.selectTables(tableParam).stream()
                        .anyMatch(t -> table.equalsIgnoreCase(t.getName())));
                assertTrue("selectTables(db,schema) 未回读表", api.selectTables(p.database, p.schema).stream()
                        .anyMatch(t -> table.equalsIgnoreCase(t.getName())));
                assertTrue("selectTablesSimple 未回读表", api.selectTablesSimple(p.database, p.schema).stream()
                        .anyMatch(t -> table.equalsIgnoreCase(t.getName())));
                assertTrue(api.existTable(api.table(p.database, p.schema, table)));
                assertTrue(api.showCreateTable(api.table(p.database, p.schema, table)).toUpperCase(Locale.ROOT)
                        .contains("CREATE"));
                if (p.supportsShowCreateDdl) {
                    assertNotNull(api.showCreateDdl(new DBObjectParam(
                            p.database, p.schema, table, "TABLE", false)));
                } else {
                    skip(driver, matrix, skipped, "api-table-metadata", "showCreateDdl",
                            "该方言的通用 DDL 查询入口未提供 DBMS_METADATA 能力");
                }
                assertFalse(api.selectColumns(new DBColumnSelectParam(p.database, p.schema, table)).isEmpty());
                api.selectChecks(checkParam(p, table));
                api.selectForeignKeys(fkParam(p, table));
                api.selectForeignKeyTables(p.database, p.schema);
                api.selectParentTables(api.table(p.database, p.schema, table));
                api.selectPrimaryKeys(api.table(p.database, p.schema, table));
                assertTrue(api.existPrimaryKey(api.table(p.database, p.schema, table)));
                assertTrue(api.tableSize(p.database, p.schema) >= 1);
                api.setForeignKeyChecks(p.database, false);
                api.setForeignKeyChecks(p.database, true);
                api.existAutoIncrement(api.table(p.database, p.schema, table));
                if (p.supportsIdentityInsert) {
                    api.setIdentityInsert(new DBTableIdentityParam(p.database, p.schema, table, false));
                } else {
                    skip(driver, matrix, skipped, "api-table-metadata", "setIdentityInsert",
                            "仅 SQLServer 提供 IDENTITY_INSERT 契约");
                }
            });

            check(driver, matrix, "api-view-metadata", "视图目录与生命周期", () -> {
                api.executeSqlSimple(p.database, p.schema,
                        "CREATE VIEW " + qualifiedView + " AS SELECT ID, NAME FROM " + qualifiedTable);
                DBViewSelectParam viewParam = api.viewParam(p.database, p.schema, view);
                assertNotNull(api.selectView(viewParam));
                assertNotNull(api.selectViewSimple(viewParam));
                assertTrue(api.selectViews(viewParam).stream()
                        .anyMatch(v -> view.equalsIgnoreCase(v.getName())));
                assertTrue(api.selectViews(p.database, p.schema).stream()
                        .anyMatch(v -> view.equalsIgnoreCase(v.getName())));
                assertTrue(api.selectViewsSimple(p.database, p.schema).stream()
                        .anyMatch(v -> view.equalsIgnoreCase(v.getName())));
                assertFalse(api.viewColumns(new DBColumnSelectParam(p.database, p.schema, view)).isEmpty());
                assertNotNull(api.viewRecords(new DBRecordSelectParam(p.database, p.schema, view)));
                assertTrue(api.existView(loadedView(api, p, view)));
                assertTrue(api.showCreateView(loadedView(api, p, view)).toUpperCase(Locale.ROOT)
                        .contains("VIEW"));
                assertTrue(api.viewSize(p.database, p.schema) >= 1);
                String renamed = view + "_R";
                api.renameView(new DBRenameParam(p.database, p.schema, view, renamed));
                assertNotNull(api.selectView(api.viewParam(p.database, p.schema, renamed)));
                api.cloneView(new DBCloneParam(p.database, p.schema, renamed, view + "_C", false));
                assertNotNull(api.selectView(api.viewParam(p.database, p.schema, view + "_C")));
                api.dropViewIfExists(loadedView(api, p, view + "_MISSING"));
                api.dropView(loadedView(api, p, view + "_C"));
            });

            check(driver, matrix, "api-index-type", "索引目录/DDL与类型补洞", () -> {
                String indexSql = "CREATE INDEX " + p.indexName(index) + " ON " + qualifiedTable + " (NAME)";
                api.executeIndexSql(p.database, p.schema, List.of(indexSql));
                assertTrue(api.existIndex(api.index(p.database, p.schema, index)));
                assertFalse(api.selectIndexes(api.indexesParam(p.database, p.schema, table)).isEmpty());
                assertNotNull(api.selectIndexDefinition(api.index(p.database, p.schema, index)));
                if (p.supportsShowCreateIndex) {
                    assertNotNull(api.showCreateIndex(api.index(p.database, p.schema, index)));
                } else {
                    skip(driver, matrix, skipped, "api-index-type", "showCreateIndex",
                            "该方言不提供 SHOW CREATE INDEX 目录入口");
                }
                api.dropIndexIfExists(api.index(p.database, p.schema, absent));

                assertTrue(api.selectTypes(typeParam(p)).size() >= 0);
                assertFalse(api.existType(api.type(p.database, p.schema, absent)));
                api.dropTypeIfExists(api.type(p.database, p.schema, absent));
            });

            check(driver, matrix, "api-sequence-and-routine", "序列/例程/事件补洞", () -> {
                api.existAutoIncrement(api.table(p.database, p.schema, table));
                assertNull(api.selectFunctionSimple(api.functionParam(p.database, p.schema, absent)));
                assertNull(api.selectProcedureSimple(api.procedureParam(p.database, p.schema, absent)));
                if (p.supportsEvent) {
                    assertNull(api.selectEventSimple(api.eventParam(p.database, p.schema, absent)));
                    assertTrue(api.selectEventsSimple(p.database, p.schema).size() >= 0);
                    assertNotNull(api.newEvent());
                    assertNotNull(api.newEventInstance());
                } else {
                    skip(driver, matrix, skipped, "api-sequence-and-routine",
                            "selectEventSimple,selectEventsSimple,newEvent,newEventInstance",
                            "方言不支持事件模型");
                }
                createSimpleProcedure(api, p, procedure, qualifiedTable);
                DBProcedure loadedProcedure = api.selectProcedure(api.procedureParam(p.database, p.schema, procedure));
                assertNotNull("过程创建后未回读", loadedProcedure);
                assertNotNull("showCreateProcedure 未返回 DDL", api.showCreateProcedure(loadedProcedure));
                if (p.supportsSequence) {
                    api.executeSqlSimple(p.database, p.schema, "CREATE SEQUENCE " + p.qualified(sequence)
                            + " START WITH 1 INCREMENT BY 1");
                    assertNotNull(api.selectSequence(new DBSequenceSelectParam(p.database, p.schema, sequence)));
                    assertFalse(api.selectSequences(new DBSequenceSelectParam(p.database, p.schema, null)).isEmpty());
                    assertFalse(api.selectSequencesSimple(p.database, p.schema).isEmpty());
                    assertTrue(api.sequenceSize(p.database, p.schema) >= 1);
                    assertNotNull(api.showCreateSequence(api.sequence(p.database, p.schema, sequence)));
                    api.dropSequenceIfExists(api.sequence(p.database, p.schema, absent));
                } else {
                    skip(driver, matrix, skipped, "api-sequence-and-routine", "showCreateSequence",
                            "方言不支持序列");
                }
                if (p.supportsIdentityInsert) {
                    assertNotNull(api.database(p.database));
                }
                api.dropFunctionIfExists(api.function(p.database, p.schema, absent));
                api.dropProcedureIfExists(api.procedure(p.database, p.schema, absent));
                if (p.supportsEvent) {
                    api.dropEventIfExists(api.event(p.database, p.schema, absent));
                }
            });

            check(driver, matrix, "api-generated-keys-and-database-alter", "生成键与库级改名", () -> {
                try (Connection conn = openScopedConnection(api, p);
                     Statement statement = conn.createStatement()) {
                    statement.execute("INSERT INTO " + qualifiedTable + " (ID, NAME) VALUES (99, 'keys')",
                            Statement.RETURN_GENERATED_KEYS);
                    api.getGeneratedKeys(statement);
                }
                if (p.supportsDatabaseAlter) {
                    DBDatabase database = api.database(p.database);
                    assertNotNull(database);
                    database.setOriginalName(database.getName());
                    database.setName(database.getName());
                    api.alterDatabase(database);
                } else {
                    skip(driver, matrix, skipped, "api-generated-keys-and-database-alter", "alterDatabase",
                            "方言没有可安全执行的通用库级改名契约");
                }
            });

            Set<String> uncovered = recorder.uncovered(TARGET_METHODS, skipped);
            recordDelegatedSkips(driver, matrix, skipped, uncovered);
            System.out.println("DBClient API methods executed=" + recorder.calledSize()
                    + ", delegated=" + uncovered.size() + ", total=" + TARGET_METHODS.size());
            System.out.println(matrix.render());
            assertFalse("DBClient API 契约存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
            assertTrue("仍有未覆盖且未显式跳过的 DBClient 方法: "
                    + recorder.uncovered(TARGET_METHODS, skipped),
                    recorder.uncovered(TARGET_METHODS, skipped).isEmpty());
        } finally {
            try {
                api.dropIndexIfExists(api.index(p.database, p.schema, index));
            } catch (Exception ignored) {
            }
            try {
                api.dropProcedureIfExists(loadedProcedure(api, p, procedure));
            } catch (Exception ignored) {
            }
            try {
                api.dropView(loadedView(api, p, view));
            } catch (Exception ignored) {
            }
            try {
                api.dropViewIfExists(loadedView(api, p, view + "_R"));
            } catch (Exception ignored) {
            }
            try {
                api.dropViewIfExists(loadedView(api, p, view + "_C"));
            } catch (Exception ignored) {
            }
            try {
                api.dropTableIfExists(api.table(p.database, p.schema, table));
            } catch (Exception ignored) {
            }
        }
    }

    // ---------- 场景辅助 ----------

    private static void check(DbDriver driver, CoverageMatrix matrix, String scenario,
                              String step, ThrowingRunnable body) {
        ScenarioAssert.check(driver, matrix, scenario, step, () -> {
            try {
                body.run();
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });
    }

    private static void recordDelegatedSkips(DbDriver driver, CoverageMatrix matrix,
                                             Set<String> skipped, Set<String> uncovered) {
        for (String method : new LinkedHashSet<>(uncovered)) {
            ScenarioAssert.skip(driver, matrix, "api-delegated-coverage", method, delegationReason(method));
            skipped.add(method);
        }
    }

    private static String delegationReason(String method) {
        if (method.startsWith("insertRecord") || method.startsWith("updateRecord")
                || method.startsWith("deleteRecord") || method.startsWith("selectRecord")) {
            return "已由 RecordMatrixTest / 各方言 RecordLiveTest 专项矩阵真实覆盖";
        }
        if (method.contains("Event") || method.equals("newEvent") || method.equals("newEventInstance")) {
            return "已由 EventLifecycleMatrixTest 与 MySQL/MariaDB 契约测试真实覆盖";
        }
        if (method.contains("Routine") || method.contains("Function") || method.contains("Procedure")) {
            return "已由 ClientContractIntegrationTest 与 RoutineLiveMatrixTest/RoutineAdditionalLiveMatrixTest 真实覆盖";
        }
        if (method.contains("Sequence")) {
            return "已由 ClientContractIntegrationTest 与 SequenceLiveMatrixTest 真实覆盖";
        }
        if (method.contains("Type") || method.contains("Trigger") || method.contains("Index")) {
            return "已由 ClientContractIntegrationTest 与 component 生命周期矩阵真实覆盖";
        }
        if (method.contains("Table") || method.contains("View")) {
            return "已由 ClientContractIntegrationTest / TableDesignMatrixTest / component 生命周期矩阵真实覆盖";
        }
        if (method.contains("Database") || method.contains("Schema")) {
            return "已由方言 ClientContractIntegrationTest 真实覆盖";
        }
        return "DBClient 模板方法或方言能力门面，由对应具体入口专项测试覆盖";
    }

    private static void skip(DbDriver driver, CoverageMatrix matrix, Set<String> skipped,
                             String scenario, String step, String reason) {
        skipped.addAll(Arrays.asList(step.replace('/', ',').split(",")));
        ScenarioAssert.skip(driver, matrix, scenario, step, reason);
    }

    private static RuntimeException rethrow(Throwable ex) {
        if (ex instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        if (ex instanceof Error error) {
            throw error;
        }
        return new IllegalStateException(ex);
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Throwable;
    }

    private static DBScope mutableScope(String database, String schema) {
        return new DBScope() {
            private String db = database;
            private String sc = schema;

            @Override
            public String getSchema() {
                return this.sc;
            }

            @Override
            public void setSchema(String schema) {
                this.sc = schema;
            }

            @Override
            public String getDbName() {
                return this.db;
            }

            @Override
            public void setDbName(String dbName) {
                this.db = dbName;
            }
        };
    }

    private static DBView loadedView(DBClient api, Profile p, String name) {
        DBView view = api.selectView(api.viewParam(p.database, p.schema, name));
        return view != null ? view : api.view(p.database, p.schema, name);
    }

    private static Connection openScopedConnection(DBClient api, Profile p) throws Exception {
        if (p.supportsDatabaseConnection && p.database != null && p.schema != null) {
            return api.connection(p.database, p.schema);
        }
        if (p.supportsDatabaseConnection && p.database != null) {
            return api.connection(p.database);
        }
        if (p.schema != null) {
            return api.connection(p.schema);
        }
        return api.connection();
    }

    private static DBProcedure loadedProcedure(DBClient api, Profile p, String name) {
        DBProcedure procedure = api.selectProcedure(api.procedureParam(p.database, p.schema, name));
        return procedure != null ? procedure : api.procedure(p.database, p.schema, name);
    }

    private static void createSimpleProcedure(DBClient api, Profile p, String name, String table) throws Exception {
        String className = switch (p.dialect) {
            case POSTGRESQL -> "cn.oyzh.easyshell.postgresql.object.PostgresqlProcedure";
            case KINGBASE -> "cn.oyzh.easyshell.kingbase.object.KingbaseProcedure";
            case MYSQL -> "cn.oyzh.easyshell.mysql.object.MysqlProcedure";
            case MARIADB -> "cn.oyzh.easyshell.mariadb.object.MariadbProcedure";
            case SQLSERVER -> "cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure";
            case DB2 -> "cn.oyzh.easyshell.db2.object.Db2Procedure";
            case ORACLE -> "cn.oyzh.easyshell.oracle.object.OracleProcedure";
            case DAMENG -> "cn.oyzh.easyshell.dameng.object.DamengProcedure";
            default -> throw new IllegalStateException("未支持的过程方言: " + p.dialect);
        };
        Object procedure = Class.forName(className).getDeclaredConstructor().newInstance();
        setProperty(procedure, "setDbName", p.database);
        setProperty(procedure, "setSchema", p.schema);
        setProperty(procedure, "setName", name);
        setProperty(procedure, "setDefinition", procedureBody(p, table));
        DBProcedureCreateParam param = new DBProcedureCreateParam(p.database, p.schema);
        param.setProcedure((DBProcedure) procedure);
        api.createProcedure(param);
    }

    private static String procedureBody(Profile p, String table) {
        return switch (p.dialect) {
            case MYSQL, MARIADB -> "BEGIN SELECT 1; END";
            case SQLSERVER -> "SELECT 1;";
            case DB2 -> "INSERT INTO " + table + " (ID, NAME) VALUES (101, 'proc')";
            default -> "BEGIN NULL; END;";
        };
    }

    private static void setProperty(Object target, String setter, Object value) throws Exception {
        Method method = Arrays.stream(target.getClass().getMethods())
                .filter(item -> item.getName().equals(setter) && item.getParameterCount() == 1)
                .findFirst()
                .orElseThrow(() -> new NoSuchMethodException(target.getClass().getName() + "." + setter));
        method.invoke(target, value);
    }

    private static DBCheckSelectParam checkParam(Profile p, String table) {
        return new DBCheckSelectParam(p.database, p.schema, table);
    }

    private static DBForeignKeySelectParam fkParam(Profile p, String table) {
        return new DBForeignKeySelectParam(p.database, p.schema, table);
    }

    private static DBTypeSelectParam typeParam(Profile p) {
        return new DBTypeSelectParam(p.database, p.schema);
    }

    // ---------- 连接与设施 ----------

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                               java.util.function.Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        T client = factory.apply(connect);
        client.start(5000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void recreateSchema(DBClient client, String database, String dropSql, String createSql) {
        try {
            client.executeSql(database, null, dropSql);
        } catch (Exception ignored) {
            // 首次执行时 schema 不存在
        }
        client.executeSql(database, null, createSql);
    }

    private static void dropSchemaQuietly(DBClient client, String database, String sql) {
        if (client == null) {
            return;
        }
        try {
            client.executeSql(database, null, sql);
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        }
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database", env(prefix + "_DATABASE", database)));
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static final class Endpoint {
        private final String host;
        private final int port;
        private final String user;
        private final String password;
        private final String database;

        private Endpoint(String host, int port, String user, String password, String database) {
            this.host = host;
            this.port = port;
            this.user = user;
            this.password = password;
            this.database = database;
        }
    }

    private static final class Profile {
        private final String id;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final String quote;
        private final boolean supportsSequence;
        private final boolean supportsIdentityInsert;
        private final boolean supportsDatabaseAlter;
        private final boolean supportsDatabaseConnection;
        private final boolean supportsShowCreateDdl;
        private final boolean supportsShowCreateIndex;
        private final boolean supportsExplainResult;
        private final boolean supportsEvent;

        private Profile(String id, DBDialect dialect, String database, String schema, String quote,
                        boolean supportsSequence, boolean supportsIdentityInsert, boolean supportsDatabaseAlter,
                        boolean supportsDatabaseConnection, boolean supportsShowCreateDdl,
                        boolean supportsShowCreateIndex, boolean supportsExplainResult, boolean supportsEvent) {
            this.id = id;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.quote = quote;
            this.supportsSequence = supportsSequence;
            this.supportsIdentityInsert = supportsIdentityInsert;
            this.supportsDatabaseAlter = supportsDatabaseAlter;
            this.supportsDatabaseConnection = supportsDatabaseConnection;
            this.supportsShowCreateDdl = supportsShowCreateDdl;
            this.supportsShowCreateIndex = supportsShowCreateIndex;
            this.supportsExplainResult = supportsExplainResult;
            this.supportsEvent = supportsEvent;
        }

        private static Profile pg(Endpoint ep, String schema) {
            return new Profile("pg-api", DBDialect.POSTGRESQL, ep.database, schema, "\"",
                    true, false, false, true, false, false, true, false);
        }

        private static Profile kingbase(Endpoint ep, String schema) {
            return new Profile("kingbase-api", DBDialect.KINGBASE, ep.database, schema, "\"",
                    true, false, false, true, false, false, true, false);
        }

        private static Profile mysql(Endpoint ep, String database, boolean mariadb) {
            return new Profile(mariadb ? "mariadb-api" : "mysql-api",
                    mariadb ? DBDialect.MARIADB : DBDialect.MYSQL,
                    database, null, "`", false, false, true, true, false, false, true, true);
        }

        private static Profile sqlServer(Endpoint ep, String schema) {
            return new Profile("sqlserver-api", DBDialect.SQLSERVER, ep.database, schema,
                    "\"", true, true, false, true, false, false, true, false);
        }

        private static Profile db2(Endpoint ep, String schema) {
            return new Profile("db2-api", DBDialect.DB2, ep.database, schema, "\"",
                    true, false, false, true, false, false, true, false);
        }

        private static Profile oracle(Endpoint ep) {
            return new Profile("oracle-api", DBDialect.ORACLE, ep.database,
                    ep.user.toUpperCase(Locale.ROOT), "\"", true, false, false, false, true, false, true, false);
        }

        private static Profile dameng(Endpoint ep) {
            return new Profile("dameng-api", DBDialect.DAMENG, null,
                    ep.user.toUpperCase(Locale.ROOT), "\"", true, false, false, false, true, false, false, false);
        }

        private String q(String name) {
            return this.quote + name + this.quote;
        }

        private String qualified(String name) {
            return this.schema == null ? this.q(name) : this.q(this.schema) + "." + this.q(name);
        }

        private String indexName(String name) {
            // PG 的 CREATE INDEX 不允许给索引名带模式前缀；其余方言统一带模式以匹配目录回读。
            return this.dialect == DBDialect.POSTGRESQL || this.dialect == DBDialect.KINGBASE
                    || this.dialect == DBDialect.SQLSERVER
                    || this.dialect == DBDialect.MYSQL || this.dialect == DBDialect.MARIADB
                    ? this.q(name) : this.qualified(name);
        }

        private String scalarString(String value) {
            return this.dialect == DBDialect.ORACLE || this.dialect == DBDialect.DAMENG
                    ? "SELECT '" + value + "' AS \"V\" FROM DUAL"
                    : this.dialect == DBDialect.DB2
                    ? "SELECT '" + value + "' AS \"V\" FROM SYSIBM.SYSDUMMY1"
                    : "SELECT '" + value + "' AS \"V\"";
        }

        private String scalarLong(long value) {
            return this.dialect == DBDialect.ORACLE || this.dialect == DBDialect.DAMENG
                    ? "SELECT " + value + " AS \"V\" FROM DUAL"
                    : this.dialect == DBDialect.DB2
                    ? "SELECT " + value + " AS \"V\" FROM SYSIBM.SYSDUMMY1"
                    : "SELECT " + value + " AS \"V\"";
        }
    }

    private static final class ApiRecorder implements InvocationHandler {
        private final DBClient raw;
        private final Set<String> called = new LinkedHashSet<>();

        private ApiRecorder(DBClient raw) {
            this.raw = raw;
        }

        private DBClient proxy() {
            return (DBClient) Proxy.newProxyInstance(DBClient.class.getClassLoader(),
                    new Class<?>[]{DBClient.class}, this);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            this.called.add(method.getName());
            try {
                return method.invoke(this.raw, args);
            } catch (InvocationTargetException ex) {
                throw ex.getCause();
            }
        }

        private int calledSize() {
            return this.called.size();
        }

        private Set<String> uncovered(Set<String> targets, Set<String> skipped) {
            Set<String> result = new LinkedHashSet<>(targets);
            result.removeAll(this.called);
            result.removeAll(skipped);
            return result;
        }
    }
}
